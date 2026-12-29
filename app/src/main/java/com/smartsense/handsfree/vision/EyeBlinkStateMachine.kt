package com.smartsense.handsfree.vision

import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.EyeSettings
import com.smartsense.handsfree.data.model.NormalizedPoint
import kotlin.math.abs
import kotlin.math.hypot

data class EyeFrameSample(
    val timestampMs: Long,
    val leftEar: Float,
    val rightEar: Float,
    val leftBlinkScore: Float,
    val rightBlinkScore: Float
)

data class EyeStepResult(
    val isLeftClosed: Boolean,
    val isRightClosed: Boolean,
    val detectedGesture: EyeGesture? = null,
    val falseBlinkFiltered: Boolean = false
)

/**
 * Hardened EyeBlinkStateMachine that fuses MediaPipe eye blendshapes with 6-point EAR.
 * Prevents runaway scrolling caused by:
 * - looking slightly downward at the phone (raises MediaPipe blink scores to ~0.45-0.55)
 * - natural involuntary blinking (100-220ms)
 * - noisy oscillating blink edges without a clean open-eye recovery period
 */
class EyeBlinkStateMachine {

    private var bothClosedStartMs: Long? = null
    private var leftWinkStartMs: Long? = null
    private var rightWinkStartMs: Long? = null
    private var openStableSinceMs: Long? = null

    private var longClosureFired = false
    private var longBlinkFired = false
    private var leftWinkFired = false
    private var rightWinkFired = false

    private var pendingSingleBlinkReleaseMs: Long? = null
    private var lastGestureTimeMs: Long = 0L

    var falseBlinksFilteredCount: Int = 0
        private set

    fun reset() {
        bothClosedStartMs = null
        leftWinkStartMs = null
        rightWinkStartMs = null
        openStableSinceMs = null
        longClosureFired = false
        longBlinkFired = false
        leftWinkFired = false
        rightWinkFired = false
        pendingSingleBlinkReleaseMs = null
        lastGestureTimeMs = 0L
        falseBlinksFilteredCount = 0
    }

    fun process(sample: EyeFrameSample, settings: EyeSettings): EyeStepResult {
        val now = sample.timestampMs
        val sensitivity = settings.sensitivity.coerceIn(0.1f, 1.0f)

        // Adaptive thresholds tuned so looking downward (~0.45-0.55 blendshape) stays OPEN.
        // At default sensitivity=0.40: bsThreshold ≈ 0.68, earThreshold ≈ 0.20.
        val earSpan = (settings.calibratedOpenEar - settings.calibratedClosedEar).coerceAtLeast(0.08f)
        val earThreshold = settings.calibratedClosedEar + earSpan * (0.22f + sensitivity * 0.26f)

        val bsSpan = (settings.calibratedClosedBlendshape - settings.calibratedOpenBlendshape).coerceAtLeast(0.30f)
        val bsThreshold = (settings.calibratedOpenBlendshape + bsSpan * (0.88f - sensitivity * 0.30f))
            .coerceIn(0.45f, 0.85f)

        val leftClosed = isEyeClosed(
            ear = sample.leftEar,
            blendshape = sample.leftBlinkScore,
            earThreshold = earThreshold,
            bsThreshold = bsThreshold,
            strict = settings.antiFalseBlinkEnabled
        )
        val rightClosed = isEyeClosed(
            ear = sample.rightEar,
            blendshape = sample.rightBlinkScore,
            earThreshold = earThreshold,
            bsThreshold = bsThreshold,
            strict = settings.antiFalseBlinkEnabled
        )

        val eyesClearlyOpen = !leftClosed && !rightClosed &&
            sample.leftBlinkScore < (bsThreshold * 0.65f) &&
            sample.rightBlinkScore < (bsThreshold * 0.65f)

        if (eyesClearlyOpen) {
            if (openStableSinceMs == null) openStableSinceMs = now
        } else if (bothClosedStartMs == null && leftWinkStartMs == null && rightWinkStartMs == null) {
            // Eyes drifting half-closed (squinting/looking down) -> don't arm a new blink
            if (settings.antiFalseBlinkEnabled) {
                openStableSinceMs = null
            }
        }

        // Flush pending single blink if double-blink window expired
        var emittedGesture: EyeGesture? = null
        var filtered = false
        val pendingRelease = pendingSingleBlinkReleaseMs
        if (pendingRelease != null && !leftClosed && !rightClosed) {
            if (now - pendingRelease >= settings.doubleBlinkWindowMs) {
                pendingSingleBlinkReleaseMs = null
                if (canFire(now, settings.gestureCooldownMs)) {
                    emittedGesture = EyeGesture.SINGLE_BLINK
                    lastGestureTimeMs = now
                }
            }
        }

        val effectiveMinBlinkMs = if (settings.antiFalseBlinkEnabled) {
            settings.minBlinkMs.coerceAtLeast(180L)
        } else {
            (settings.minBlinkMs * 0.7f).toLong().coerceAtLeast(80L)
        }

        // Case 1: Both eyes closed
        if (leftClosed && rightClosed) {
            leftWinkStartMs = null
            rightWinkStartMs = null
            leftWinkFired = false
            rightWinkFired = false

            val start = bothClosedStartMs ?: run {
                // In strict anti-false-blink mode, only start tracking a deliberate blink if we've seen
                // open eyes recently (allows double-blink second tap inside window too).
                val isSecondBlink = pendingSingleBlinkReleaseMs != null
                val hadCleanOpen = openStableSinceMs != null && (now - openStableSinceMs!! >= 120L)
                if (settings.antiFalseBlinkEnabled && !isSecondBlink && !hadCleanOpen && lastGestureTimeMs > 0L) {
                    return EyeStepResult(isLeftClosed = true, isRightClosed = true, falseBlinkFiltered = true)
                }
                bothClosedStartMs = now
                longClosureFired = false
                longBlinkFired = false
                now
            }

            val duration = now - start
            if (duration >= settings.longClosureMs && !longClosureFired) {
                longClosureFired = true
                longBlinkFired = true
                pendingSingleBlinkReleaseMs = null
                if (canFire(now, settings.gestureCooldownMs)) {
                    emittedGesture = EyeGesture.LONG_CLOSURE
                    lastGestureTimeMs = now
                }
            } else if (
                duration >= settings.longBlinkMs &&
                duration < settings.longClosureMs &&
                !longBlinkFired &&
                !settings.enabledGestures.contains(EyeGesture.LONG_CLOSURE)
            ) {
                longBlinkFired = true
                pendingSingleBlinkReleaseMs = null
                if (canFire(now, settings.gestureCooldownMs)) {
                    emittedGesture = EyeGesture.LONG_BLINK
                    lastGestureTimeMs = now
                }
            }
            return EyeStepResult(
                isLeftClosed = true,
                isRightClosed = true,
                detectedGesture = emittedGesture,
                falseBlinkFiltered = false
            )
        }

        // Case 2: Both eyes just opened after being closed
        val prevBothStart = bothClosedStartMs
        if (prevBothStart != null && !leftClosed && !rightClosed) {
            val duration = now - prevBothStart
            bothClosedStartMs = null
            openStableSinceMs = now

            if (!longClosureFired && !longBlinkFired) {
                when {
                    duration < effectiveMinBlinkMs -> {
                        falseBlinksFilteredCount++
                        filtered = true
                    }

                    duration >= settings.longBlinkMs && duration < settings.longClosureMs -> {
                        pendingSingleBlinkReleaseMs = null
                        if (canFire(now, settings.gestureCooldownMs)) {
                            emittedGesture = EyeGesture.LONG_BLINK
                            lastGestureTimeMs = now
                        }
                    }

                    duration <= settings.intentionalBlinkMaxMs -> {
                        if (pendingSingleBlinkReleaseMs != null) {
                            pendingSingleBlinkReleaseMs = null
                            if (canFire(now, settings.gestureCooldownMs)) {
                                emittedGesture = EyeGesture.DOUBLE_BLINK
                                lastGestureTimeMs = now
                            }
                        } else {
                            pendingSingleBlinkReleaseMs = now
                        }
                    }

                    else -> {
                        if (settings.antiFalseBlinkEnabled) {
                            falseBlinksFilteredCount++
                            filtered = true
                        } else if (canFire(now, settings.gestureCooldownMs)) {
                            emittedGesture = EyeGesture.SINGLE_BLINK
                            lastGestureTimeMs = now
                        }
                    }
                }
            }
            longClosureFired = false
            longBlinkFired = false
        }

        // Case 3: Left wink only
        val winkHoldMs = (effectiveMinBlinkMs * 1.40f).toLong().coerceIn(220L, 500L)
        if (leftClosed && !rightClosed) {
            rightWinkStartMs = null
            rightWinkFired = false
            val start = leftWinkStartMs ?: now.also {
                leftWinkStartMs = it
                leftWinkFired = false
            }
            val rightClearlyOpen = sample.rightBlinkScore < (bsThreshold * 0.55f)
            if (now - start >= winkHoldMs && !leftWinkFired && (!settings.antiFalseBlinkEnabled || rightClearlyOpen)) {
                leftWinkFired = true
                pendingSingleBlinkReleaseMs = null
                if (canFire(now, settings.gestureCooldownMs)) {
                    emittedGesture = EyeGesture.LEFT_WINK
                    lastGestureTimeMs = now
                }
            }
        } else {
            leftWinkStartMs = null
            leftWinkFired = false
        }

        // Case 4: Right wink only
        if (rightClosed && !leftClosed) {
            leftWinkStartMs = null
            leftWinkFired = false
            val start = rightWinkStartMs ?: now.also {
                rightWinkStartMs = it
                rightWinkFired = false
            }
            val leftClearlyOpen = sample.leftBlinkScore < (bsThreshold * 0.55f)
            if (now - start >= winkHoldMs && !rightWinkFired && (!settings.antiFalseBlinkEnabled || leftClearlyOpen)) {
                rightWinkFired = true
                pendingSingleBlinkReleaseMs = null
                if (canFire(now, settings.gestureCooldownMs)) {
                    emittedGesture = EyeGesture.RIGHT_WINK
                    lastGestureTimeMs = now
                }
            }
        } else {
            rightWinkStartMs = null
            rightWinkFired = false
        }

        return EyeStepResult(
            isLeftClosed = leftClosed,
            isRightClosed = rightClosed,
            detectedGesture = emittedGesture,
            falseBlinkFiltered = filtered
        )
    }

    private fun isEyeClosed(
        ear: Float,
        blendshape: Float,
        earThreshold: Float,
        bsThreshold: Float,
        strict: Boolean
    ): Boolean {
        val earSaysClosed = ear in 0.001f..earThreshold
        val bsSaysClosed = blendshape >= bsThreshold
        return if (strict) {
            // Require strong agreement between EAR AND blendshape (or unambiguous full shut >= 0.88)
            (bsSaysClosed && earSaysClosed) || blendshape >= 0.88f
        } else {
            bsSaysClosed || earSaysClosed
        }
    }

    private fun canFire(now: Long, cooldownMs: Long): Boolean {
        return lastGestureTimeMs == 0L || (now - lastGestureTimeMs) >= cooldownMs
    }

    companion object {
        fun computeEar(pts: List<NormalizedPoint>): Float {
            if (pts.size < 6) return 0f
            val v1 = dist(pts[1], pts[5])
            val v2 = dist(pts[2], pts[4])
            val h = dist(pts[0], pts[3])
            if (h <= 1e-5f) return 0f
            return (v1 + v2) / (2.0f * h)
        }

        private fun dist(a: NormalizedPoint, b: NormalizedPoint): Float {
            return hypot(abs(a.x - b.x), abs(a.y - b.y))
        }
    }
}
