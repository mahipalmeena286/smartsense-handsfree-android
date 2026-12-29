package com.smartsense.handsfree.vision

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.EyeSettings
import com.smartsense.handsfree.data.model.EyeTelemetry
import com.smartsense.handsfree.data.model.NormalizedPoint

/**
 * On-device MediaPipe FaceLandmarker wrapper.
 * Loads assets/face_landmarker.task and computes both blendshape blink scores
 * and 6-point Eye Aspect Ratio (EAR) entirely on device. No frames are stored or uploaded.
 */
class EyeBlinkDetector(
    private val context: Context,
    private val onTelemetry: (EyeTelemetry) -> Unit,
    private val onGesture: (EyeGesture) -> Unit
) {
    private var faceLandmarker: FaceLandmarker? = null
    private val stateMachine = EyeBlinkStateMachine()
    private var lastFrameTimeMs = 0L
    private var emaFps = 0f

    fun initialize(): Result<Unit> = runCatching {
        if (faceLandmarker != null) return@runCatching
        val baseOptions = BaseOptions.builder()
            .setDelegate(Delegate.CPU)
            .setModelAssetPath(MODEL_ASSET)
            .build()
        val options = FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.VIDEO)
            .setNumFaces(1)
            .setMinFaceDetectionConfidence(0.55f)
            .setMinFacePresenceConfidence(0.55f)
            .setMinTrackingConfidence(0.50f)
            .setOutputFaceBlendshapes(true)
            .build()
        faceLandmarker = FaceLandmarker.createFromOptions(context, options)
        Log.i(TAG, "MediaPipe FaceLandmarker initialized on-device")
    }

    fun processFrame(bitmap: Bitmap, timestampMs: Long, settings: EyeSettings) {
        val landmarker = faceLandmarker ?: return
        val dt = (timestampMs - lastFrameTimeMs).coerceAtLeast(1L)
        if (lastFrameTimeMs > 0L) {
            val instantFps = 1000f / dt.toFloat()
            emaFps = if (emaFps == 0f) instantFps else emaFps * 0.85f + instantFps * 0.15f
        }
        lastFrameTimeMs = timestampMs

        val result: FaceLandmarkerResult = try {
            val mpImage = BitmapImageBuilder(bitmap).build()
            landmarker.detectForVideo(mpImage, timestampMs)
        } catch (t: Throwable) {
            Log.w(TAG, "Face detection frame skipped: ${t.message}")
            return
        }

        val faces = result.faceLandmarks()
        if (faces.isNullOrEmpty()) {
            onTelemetry(
                EyeTelemetry(
                    faceDetected = false,
                    statusText = "No face in view",
                    fps = emaFps,
                    falseBlinksFiltered = stateMachine.falseBlinksFilteredCount
                )
            )
            return
        }

        val landmarks = faces[0]
        // Indices in front-camera mirrored bitmap coordinates:
        // MediaPipe 33/160/158/133/153/144 corresponds to user's eye on viewer's left side.
        val leftEyePts = LEFT_EYE_INDICES.map { i ->
            NormalizedPoint(landmarks[i].x(), landmarks[i].y())
        }
        val rightEyePts = RIGHT_EYE_INDICES.map { i ->
            NormalizedPoint(landmarks[i].x(), landmarks[i].y())
        }

        val leftEar = EyeBlinkStateMachine.computeEar(leftEyePts)
        val rightEar = EyeBlinkStateMachine.computeEar(rightEyePts)

        var leftBlinkScore = 0f
        var rightBlinkScore = 0f
        val blendshapesOpt = result.faceBlendshapes()
        if (blendshapesOpt.isPresent && blendshapesOpt.get().isNotEmpty()) {
            for (category in blendshapesOpt.get()[0]) {
                when (category.categoryName()) {
                    "eyeBlinkLeft" -> leftBlinkScore = category.score()
                    "eyeBlinkRight" -> rightBlinkScore = category.score()
                }
            }
        }

        val step = stateMachine.process(
            sample = EyeFrameSample(
                timestampMs = timestampMs,
                leftEar = leftEar,
                rightEar = rightEar,
                leftBlinkScore = leftBlinkScore,
                rightBlinkScore = rightBlinkScore
            ),
            settings = settings
        )

        val detected = step.detectedGesture?.takeIf { settings.enabledGestures.contains(it) }
        if (detected != null) {
            onGesture(detected)
        }

        val status = when {
            detected != null -> "Detected: ${detected.label}"
            step.isLeftClosed && step.isRightClosed -> "Eyes closed"
            step.isLeftClosed -> "Left eye closed"
            step.isRightClosed -> "Right eye closed"
            else -> "Tracking eyes"
        }

        onTelemetry(
            EyeTelemetry(
                faceDetected = true,
                leftEar = leftEar,
                rightEar = rightEar,
                leftBlinkScore = leftBlinkScore,
                rightBlinkScore = rightBlinkScore,
                isLeftClosed = step.isLeftClosed,
                isRightClosed = step.isRightClosed,
                lastGesture = detected,
                statusText = status,
                eyePointsLeft = leftEyePts,
                eyePointsRight = rightEyePts,
                fps = emaFps,
                falseBlinksFiltered = stateMachine.falseBlinksFilteredCount
            )
        )
    }

    fun resetState() {
        stateMachine.reset()
    }

    fun close() {
        try {
            faceLandmarker?.close()
        } catch (t: Throwable) {
            Log.w(TAG, "Error closing FaceLandmarker: ${t.message}")
        } finally {
            faceLandmarker = null
            stateMachine.reset()
        }
    }

    companion object {
        private const val TAG = "EyeBlinkDetector"
        private const val MODEL_ASSET = "face_landmarker.task"

        private val LEFT_EYE_INDICES = intArrayOf(33, 160, 158, 133, 153, 144)
        private val RIGHT_EYE_INDICES = intArrayOf(362, 385, 387, 263, 373, 380)
    }
}
