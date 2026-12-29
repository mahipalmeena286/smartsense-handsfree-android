package com.smartsense.handsfree.vision

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.HandSettings
import com.smartsense.handsfree.data.model.HandTelemetry
import com.smartsense.handsfree.data.model.NormalizedPoint

/**
 * On-device MediaPipe HandLandmarker wrapper.
 * Loads assets/hand_landmarker.task and tracks 21 3D hand landmarks + handedness entirely on device.
 *
 * Fingerprint-style matching:
 * When the user has enrolled personalized gesture templates (isEnrolled && enrolledTemplates.isNotEmpty()),
 * live hands are matched strictly against THEIR OWN recorded 42-D landmark signatures first!
 */
class HandGestureDetector(
    private val context: Context,
    private val onTelemetry: (HandTelemetry) -> Unit,
    private val onGesture: (HandGesture) -> Unit,
    private val onEnrolledAction: ((ControlAction, Float) -> Unit)? = null
) {
    private var handLandmarker: HandLandmarker? = null
    private val classifier = HandGestureClassifier()
    private var lastFrameTimeMs = 0L
    private var emaFps = 0f

    // Hold/cooldown state for enrolled personalized template matching
    private var enrolledCandidate: ControlAction? = null
    private var enrolledCandidateStartMs = 0L
    private var enrolledCandidateFired = false
    private var enrolledLastTriggerMs = 0L

    fun initialize(): Result<Unit> = runCatching {
        if (handLandmarker != null) return@runCatching
        val baseOptions = BaseOptions.builder()
            .setDelegate(Delegate.CPU)
            .setModelAssetPath(MODEL_ASSET)
            .build()
        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.VIDEO)
            .setNumHands(1)
            .setMinHandDetectionConfidence(0.55f)
            .setMinHandPresenceConfidence(0.55f)
            .setMinTrackingConfidence(0.50f)
            .build()
        handLandmarker = HandLandmarker.createFromOptions(context, options)
        Log.i(TAG, "MediaPipe HandLandmarker initialized on-device")
    }

    fun processFrame(bitmap: Bitmap, timestampMs: Long, settings: HandSettings) {
        val landmarker = handLandmarker ?: return
        val dt = (timestampMs - lastFrameTimeMs).coerceAtLeast(1L)
        if (lastFrameTimeMs > 0L) {
            val instantFps = 1000f / dt.toFloat()
            emaFps = if (emaFps == 0f) instantFps else emaFps * 0.85f + instantFps * 0.15f
        }
        lastFrameTimeMs = timestampMs

        val result: HandLandmarkerResult = try {
            val mpImage = BitmapImageBuilder(bitmap).build()
            landmarker.detectForVideo(mpImage, timestampMs)
        } catch (t: Throwable) {
            Log.w(TAG, "Hand detection frame skipped: ${t.message}")
            return
        }

        val hands = result.landmarks()
        if (hands.isNullOrEmpty()) {
            resetEnrolledTransient()
            onTelemetry(
                HandTelemetry(
                    handDetected = false,
                    statusText = "Show hand to camera",
                    fps = emaFps
                )
            )
            return
        }

        val lm = hands[0].map { NormalizedPoint(it.x(), it.y()) }
        val category = result.handedness().firstOrNull()?.firstOrNull()
        val rawHandedness = category?.categoryName() ?: "Unknown"
        val confidence = category?.score() ?: 0f

        // 1. Fingerprint-style personalized template matching takes priority when enrolled!
        if (settings.enrolledTemplates.isNotEmpty() && onEnrolledAction != null) {
            val sig = GestureTemplateMatcher.normalizeHandSignature(lm)
            val match = GestureTemplateMatcher.matchHandTemplates(
                liveSignature = sig,
                templates = settings.enrolledTemplates,
                threshold = settings.templateMatchThreshold.coerceIn(0.78f, 0.96f),
                minMargin = 0.03f
            )

            var holdProgress = 0f
            var firedAction: ControlAction? = null
            if (match.action != null) {
                if (enrolledCandidate != match.action) {
                    enrolledCandidate = match.action
                    enrolledCandidateStartMs = timestampMs
                    enrolledCandidateFired = false
                }
                val holdMs = settings.activationDelayMs.coerceIn(200L, 1200L)
                val elapsed = (timestampMs - enrolledCandidateStartMs).coerceAtLeast(0L)
                holdProgress = (elapsed.toFloat() / holdMs.toFloat()).coerceIn(0f, 1f)
                val cooldownOk = enrolledLastTriggerMs == 0L || (timestampMs - enrolledLastTriggerMs) >= settings.gestureCooldownMs
                if (elapsed >= holdMs && !enrolledCandidateFired && cooldownOk) {
                    enrolledCandidateFired = true
                    enrolledLastTriggerMs = timestampMs
                    firedAction = match.action
                    onEnrolledAction.invoke(match.action, match.similarity)
                }
            } else {
                resetEnrolledTransient()
            }

            val status = when {
                firedAction != null -> "Matched: ${firedAction.label} (${(match.similarity * 100).toInt()}%)"
                match.action != null -> "Holding ${match.action.label} (${(match.similarity * 100).toInt()}%)"
                else -> "Best match: ${(match.similarity * 100).toInt()}% (show enrolled pose)"
            }

            onTelemetry(
                HandTelemetry(
                    handDetected = true,
                    handedness = rawHandedness,
                    matchedAction = match.action,
                    templateSimilarity = match.similarity,
                    confidence = confidence,
                    holdProgress = holdProgress,
                    statusText = status,
                    landmarks = lm,
                    fps = emaFps
                )
            )
            return
        }

        // 2. Fallback classifier (used during enrollment preview or before custom templates exist)
        val step = classifier.process(
            landmarks = lm,
            handedness = rawHandedness,
            modelConfidence = confidence,
            timestampMs = timestampMs,
            settings = settings
        )

        if (step.triggeredGesture != null) {
            onGesture(step.triggeredGesture)
        }

        val status = when {
            step.triggeredGesture != null -> "Action: ${step.triggeredGesture.label}"
            step.currentPose != null -> "${step.currentPose.label} (${(step.confidence * 100).toInt()}%)"
            else -> "$rawHandedness hand tracked"
        }

        onTelemetry(
            HandTelemetry(
                handDetected = true,
                handedness = rawHandedness,
                currentGesture = step.currentPose,
                confidence = step.confidence,
                holdProgress = step.holdProgress,
                lastGesture = step.triggeredGesture,
                statusText = status,
                landmarks = lm,
                fps = emaFps
            )
        )
    }

    private fun resetEnrolledTransient() {
        enrolledCandidate = null
        enrolledCandidateFired = false
    }

    fun resetState() {
        classifier.reset()
        resetEnrolledTransient()
        enrolledLastTriggerMs = 0L
    }

    fun close() {
        try {
            handLandmarker?.close()
        } catch (t: Throwable) {
            Log.w(TAG, "Error closing HandLandmarker: ${t.message}")
        } finally {
            handLandmarker = null
            resetState()
        }
    }

    companion object {
        private const val TAG = "HandGestureDetector"
        private const val MODEL_ASSET = "hand_landmarker.task"
    }
}
