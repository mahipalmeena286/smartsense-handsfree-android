package com.smartsense.handsfree.vision

import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.HandSettings
import com.smartsense.handsfree.data.model.NormalizedPoint
import kotlin.math.abs
import kotlin.math.hypot

data class HandStepResult(
    val currentPose: HandGesture?,
    val confidence: Float,
    val holdProgress: Float,
    val triggeredGesture: HandGesture?
)

/**
 * Pure Kotlin classifier for MediaPipe's 21 hand landmarks.
 * Supports all 8 static poses + 4 dynamic finger swipe gestures with hold activation delay
 * and anti-accidental cooldown filtering.
 */
class HandGestureClassifier {

    private var candidateGesture: HandGesture? = null
    private var candidateStartMs: Long = 0L
    private var candidateFired = false
    private var lastTriggerTimeMs: Long = 0L

    private data class TrailSample(val timestampMs: Long, val x: Float, val y: Float)
    private val indexTrail = ArrayDeque<TrailSample>()

    fun reset() {
        candidateGesture = null
        candidateStartMs = 0L
        candidateFired = false
        lastTriggerTimeMs = 0L
        indexTrail.clear()
    }

    fun process(
        landmarks: List<NormalizedPoint>,
        handedness: String,
        modelConfidence: Float,
        timestampMs: Long,
        settings: HandSettings
    ): HandStepResult {
        if (landmarks.size < 21) {
            resetTransientState()
            return HandStepResult(null, 0f, 0f, null)
        }

        // Filter by left/right hand preference
        val isLeft = handedness.equals("Left", ignoreCase = true)
        val isRight = handedness.equals("Right", ignoreCase = true)
        if ((isLeft && !settings.detectLeftHand) || (isRight && !settings.detectRightHand)) {
            resetTransientState()
            return HandStepResult(null, 0f, 0f, null)
        }

        if (modelConfidence < settings.minConfidence) {
            resetTransientState()
            return HandStepResult(null, modelConfidence, 0f, null)
        }

        // 1. Check dynamic swipe movement of the index fingertip
        val indexTip = landmarks[8]
        val swipe = detectSwipe(indexTip, timestampMs, settings)
        if (swipe != null && settings.enabledGestures.contains(swipe) && canFire(timestampMs, settings.gestureCooldownMs)) {
            lastTriggerTimeMs = timestampMs
            indexTrail.clear()
            candidateGesture = null
            candidateFired = false
            return HandStepResult(
                currentPose = swipe,
                confidence = modelConfidence.coerceIn(0f, 1f),
                holdProgress = 1f,
                triggeredGesture = swipe
            )
        }

        // 2. Classify static hand pose
        val (pose, poseConfidence) = classifyPose(landmarks, settings.sensitivity)
        val combinedConfidence = (modelConfidence * 0.45f + poseConfidence * 0.55f).coerceIn(0f, 1f)

        if (pose == null || !settings.enabledGestures.contains(pose)) {
            candidateGesture = null
            candidateFired = false
            return HandStepResult(pose, combinedConfidence, 0f, null)
        }

        // 3. Apply hold activation delay to prevent accidental flickers
        val effectiveDelayMs = if (settings.antiAccidentalEnabled) {
            settings.activationDelayMs.coerceAtLeast(180L)
        } else {
            (settings.activationDelayMs * 0.5f).toLong().coerceAtLeast(80L)
        }

        if (candidateGesture != pose) {
            candidateGesture = pose
            candidateStartMs = timestampMs
            candidateFired = false
        }

        val elapsed = (timestampMs - candidateStartMs).coerceAtLeast(0L)
        val progress = (elapsed.toFloat() / effectiveDelayMs.toFloat()).coerceIn(0f, 1f)

        var triggered: HandGesture? = null
        if (elapsed >= effectiveDelayMs && !candidateFired && canFire(timestampMs, settings.gestureCooldownMs)) {
            candidateFired = true
            lastTriggerTimeMs = timestampMs
            triggered = pose
        }

        return HandStepResult(
            currentPose = pose,
            confidence = combinedConfidence,
            holdProgress = progress,
            triggeredGesture = triggered
        )
    }

    private fun detectSwipe(
        indexTip: NormalizedPoint,
        timestampMs: Long,
        settings: HandSettings
    ): HandGesture? {
        indexTrail.addLast(TrailSample(timestampMs, indexTip.x, indexTip.y))
        val windowMs = 420L
        while (indexTrail.isNotEmpty() && timestampMs - indexTrail.first().timestampMs > windowMs) {
            indexTrail.removeFirst()
        }
        if (indexTrail.size < 4) return null

        val first = indexTrail.first()
        val last = indexTrail.last()
        val dt = last.timestampMs - first.timestampMs
        if (dt < 110L) return null

        val dx = last.x - first.x
        val dy = last.y - first.y
        val threshold = (settings.swipeThreshold * (1.25f - settings.sensitivity * 0.45f))
            .coerceIn(0.07f, 0.25f)

        return when {
            abs(dy) >= abs(dx) * 1.35f && abs(dy) >= threshold -> {
                if (dy < 0f) HandGesture.SWIPE_UP else HandGesture.SWIPE_DOWN
            }
            abs(dx) >= abs(dy) * 1.35f && abs(dx) >= threshold -> {
                if (dx < 0f) HandGesture.SWIPE_LEFT else HandGesture.SWIPE_RIGHT
            }
            else -> null
        }
    }

    private fun classifyPose(
        lm: List<NormalizedPoint>,
        sensitivity: Float
    ): Pair<HandGesture?, Float> {
        val wrist = lm[0]
        val palmScale = dist(wrist, lm[9]).coerceAtLeast(0.05f)
        val extMargin = 0.14f - sensitivity * 0.06f // Higher sensitivity -> slightly easier extension detection

        val indexExtended = isFingerExtended(wrist, lm[6], lm[8], palmScale, extMargin)
        val middleExtended = isFingerExtended(wrist, lm[10], lm[12], palmScale, extMargin)
        val ringExtended = isFingerExtended(wrist, lm[14], lm[16], palmScale, extMargin)
        val pinkyExtended = isFingerExtended(wrist, lm[18], lm[20], palmScale, extMargin)

        val thumbTip = lm[4]
        val thumbMcp = lm[2]
        val thumbIp = lm[3]
        val indexMcp = lm[5]
        val thumbExtended = dist(thumbTip, indexMcp) > palmScale * (0.58f - sensitivity * 0.08f) &&
            dist(thumbTip, wrist) > dist(thumbIp, wrist) * 1.05f

        val extendedNonThumb = listOf(indexExtended, middleExtended, ringExtended, pinkyExtended).count { it }

        // Open Palm: all 5 fingers extended
        if (extendedNonThumb == 4 && thumbExtended) {
            return HandGesture.OPEN_PALM to 0.94f
        }

        // Closed Fist: no fingers extended
        if (extendedNonThumb == 0 && !thumbExtended) {
            val curled = dist(lm[8], wrist) < palmScale * 1.25f &&
                dist(lm[12], wrist) < palmScale * 1.25f &&
                dist(lm[16], wrist) < palmScale * 1.20f
            return if (curled) HandGesture.CLOSED_FIST to 0.92f else null to 0f
        }

        // Thumb Up / Thumb Down
        if (extendedNonThumb == 0 && thumbExtended) {
            val thumbDy = thumbTip.y - thumbMcp.y
            val thumbDx = thumbTip.x - thumbMcp.x
            if (abs(thumbDy) > abs(thumbDx) * 1.15f && abs(thumbDy) > palmScale * 0.30f) {
                return if (thumbDy < 0f) {
                    HandGesture.THUMB_UP to 0.91f
                } else {
                    HandGesture.THUMB_DOWN to 0.91f
                }
            }
        }

        // Index finger only: up or down
        if (indexExtended && !middleExtended && !ringExtended && !pinkyExtended) {
            val dx = lm[8].x - lm[5].x
            val dy = lm[8].y - lm[5].y
            if (abs(dy) > abs(dx) * 1.15f) {
                return if (dy < 0f) {
                    HandGesture.INDEX_UP to 0.90f
                } else {
                    HandGesture.INDEX_DOWN to 0.90f
                }
            }
        }

        // Two fingers (index + middle): up or sideways
        if (indexExtended && middleExtended && !ringExtended && !pinkyExtended) {
            val idxDx = lm[8].x - lm[5].x
            val idxDy = lm[8].y - lm[5].y
            val midDx = lm[12].x - lm[9].x
            val midDy = lm[12].y - lm[9].y
            val avgDx = (idxDx + midDx) * 0.5f
            val avgDy = (idxDy + midDy) * 0.5f
            return if (abs(avgDx) > abs(avgDy) * 1.25f) {
                HandGesture.TWO_FINGERS_SIDEWAYS to 0.86f
            } else if (avgDy < 0f) {
                HandGesture.TWO_FINGERS_UP to 0.88f
            } else {
                null to 0f
            }
        }

        return null to 0f
    }

    private fun isFingerExtended(
        wrist: NormalizedPoint,
        pip: NormalizedPoint,
        tip: NormalizedPoint,
        palmScale: Float,
        margin: Float
    ): Boolean {
        val tipDist = dist(wrist, tip)
        val pipDist = dist(wrist, pip)
        return tipDist > pipDist + palmScale * margin
    }

    private fun resetTransientState() {
        candidateGesture = null
        candidateFired = false
        indexTrail.clear()
    }

    private fun canFire(now: Long, cooldownMs: Long): Boolean {
        return lastTriggerTimeMs == 0L || (now - lastTriggerTimeMs) >= cooldownMs
    }

    companion object {
        fun dist(a: NormalizedPoint, b: NormalizedPoint): Float {
            return hypot(abs(a.x - b.x), abs(a.y - b.y))
        }

        fun computePalmScale(landmarks: List<NormalizedPoint>): Float {
            if (landmarks.size < 10) return 1f
            return dist(landmarks[0], landmarks[9]).coerceAtLeast(0.05f)
        }
    }
}
