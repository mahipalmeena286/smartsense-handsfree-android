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
 * Pure Kotlin state machine that fuses MediaPipe eye blendshapes with Eye Aspect Ratio (EAR)
 * and applies anti-false-blink filtering to distinguish natural blinks from intentional gestures.
 */
class EyeBlinkStateMachine {

    private var bothClosedStartMs: Long? = null
    private var leftWinkStartMs: Long? = null
    private var rightWinkStartMs: Long? = null

    private var longClosureFired = false
    private var longBlinkFired = false
    private var leftWinkFired = false
    private var rightWinkFired = false

    private var pendingSingleBlinkReleaseMs: Long? = null
    private var lastGestureTimeMs: Long = 0L

    // Moving EMA baseline for slight head/lighting drift
    private var smoothedLeftOpenEar: Float? = null
    private var smoothedRightOpenEar: Float? = null

    var falseBlinksFilteredCount: Int = 0
        private set

    fun reset() {
        bothClosedStartMs = null
        leftWinkStartMs = null
        rightWinkStartMs = null
        longClosureFired = false
        longBlinkFired = false
        leftWinkFired = false
        rightWinkFired = false
        pendingSingleBlinkReleaseMs = null
        lastGestureTimeMs = 0L
        smoothedLeftOpenEar = null
        smoothedRightOpenEar = null
        falseBlinksFilteredCount = 0
    }

    fun process(sample: EyeFrameSample, settings: EyeSettings): EyeStepResult {
        val now = sample.timestampMs
        val sensitivity = settings.sensitivity.coerceIn(0.1f, 1.0f)

        // Compute adaptive thresholds from calibration + sensitivity slider.
        // Higher sensitivity -> easier to trigger (higher EAR threshold, lower blendshape threshold).
        val earSpan = (settings.calibratedOpenEar - settings.calibratedClosedEar).coerceAtLeast(0.08f)
        val earThreshold = settings.calibratedClosedEar + earSpan * (0.30f + sensitivity * 0.32f)

        val bsSpan = (settings.calibratedClosedBlendshape - settings.calibratedOpenBlendshape).coerceAtLeast(0.25f)
        val bsThreshold = settings.calibratedOpenBlendshape + bsSpan * (0.76f - sensitivity * 0.36f)

        // Determine per-eye closed state by fusing blendshape score & EAR.
        // Anti-false-blink requires stronger agreement when enabled.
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

        // Slowly adapt open-eye EAR baseline when both eyes are clearly open
        if (!leftClosed && !rightClosed && sample.leftEar > earThreshold * 1.15f && sample.rightEar > earThreshold * 1.15f) {
            smoothedLeftOpenEar = smoothedLeftOpenEar?.let { it * 0.96f + sample.leftEar * 0.04f } ?: sample.leftEar
            smoothedRightOpenEar = smoothedRightOpenEar?.let { it * 0.96f + sample.rightEar * 0.04f } ?: sample.rightEar
        }

        // Flush a pending single blink if the double-blink window expired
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
            settings.minBlinkMs.coerceAtLeast(110L)
        } else {
            (settings.minBlinkMs * 0.7f).toLong().coerceAtLeast(60L)
        }

        // Case 1: Both eyes closed
        if (leftClosed && rightClosed) {
            // Reset single-eye wink trackers
            leftWinkStartMs = null
            rightWinkStartMs = null
            leftWinkFired = false
            rightWinkFired = false

            val start = bothClosedStartMs ?: now.also {
                bothClosedStartMs = it
                longClosureFired = false
                longBlinkFired = false
            }
            val duration = now - start

            // Long eye closure (pause/resume scrolling)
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
                // Only fire LONG_BLINK mid-closure if LONG_CLOSURE isn't waiting for release differentiation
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

            if (!longClosureFired && !longBlinkFired) {
                when {
                    duration < effectiveMinBlinkMs -> {
                        // Too brief -> natural involuntary blink or noise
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
                            // Second intentional blink inside window -> DOUBLE_BLINK
                            pendingSingleBlinkReleaseMs = null
                            if (canFire(now, settings.gestureCooldownMs)) {
                                emittedGesture = EyeGesture.DOUBLE_BLINK
                                lastGestureTimeMs = now
                            }
                        } else {
                            // Wait for double-blink window before firing single blink
                            pendingSingleBlinkReleaseMs = now
                        }
                    }

                    else -> {
                        // Ambiguous mid-length closure between intentionalBlinkMaxMs and longBlinkMs
                        // Treat as natural/slow blink if anti-false-blink is enabled, otherwise single blink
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

        // Case 3: Left wink only (left closed, right clearly open)
        val winkHoldMs = (effectiveMinBlinkMs * 1.45f).toLong().coerceIn(180L, 420L)
        if (leftClosed && !rightClosed) {
            rightWinkStartMs = null
            rightWinkFired = false
            val start = leftWinkStartMs ?: now.also {
                leftWinkStartMs = it
                leftWinkFired = false
            }
            val rightClearlyOpen = sample.rightBlinkScore < (bsThreshold * 0.65f)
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

        // Case 4: Right wink only (right closed, left clearly open)
        if (rightClosed && !leftClosed) {
            leftWinkStartMs = null
            leftWinkFired = false
            val start = rightWinkStartMs ?: now.also {
                rightWinkStartMs = it
                rightWinkFired = false
            }
            val leftClearlyOpen = sample.leftBlinkScore < (bsThreshold * 0.65f)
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
            // Require blendshape confidence OR clear agreement of both signals
            bsSaysClosed && (earSaysClosed || blendshape >= (bsThreshold + 0.14f).coerceAtMost(0.92f))
        } else {
            bsSaysClosed || earSaysClosed
        }
    }

    private fun canFire(now: Long, cooldownMs: Long): Boolean {
        return lastGestureTimeMs == 0L || (now - lastGestureTimeMs) >= cooldownMs
    }

    companion object {
        /**
         * Standard 6-point Eye Aspect Ratio (Soukupová & Čech):
         * p0 = outer corner, p1 = upper-outer, p2 = upper-inner,
         * p3 = inner corner, p4 = lower-inner, p5 = lower-outer
         */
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
