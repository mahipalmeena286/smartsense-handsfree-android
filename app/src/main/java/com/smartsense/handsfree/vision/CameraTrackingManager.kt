package com.smartsense.handsfree.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.EyeSettings
import com.smartsense.handsfree.data.model.EyeTelemetry
import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.HandSettings
import com.smartsense.handsfree.data.model.HandTelemetry
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages the front CameraX pipeline shared by EyeBlinkDetector and HandGestureDetector.
 * Keeps CPU, memory, and battery overhead low by:
 * - using STRATEGY_KEEP_ONLY_LATEST
 * - targeting 480x360 analysis frames
 * - running both models only when their respective control mode is enabled
 * - releasing the camera completely when neither mode is active
 * - never storing or uploading any camera frame
 */
class CameraTrackingManager(
    private val context: Context,
    private val eyeSettingsProvider: () -> EyeSettings,
    private val handSettingsProvider: () -> HandSettings,
    private val onEyeTelemetry: (EyeTelemetry) -> Unit,
    private val onHandTelemetry: (HandTelemetry) -> Unit,
    private val onEyeGesture: (EyeGesture) -> Unit,
    private val onHandGesture: (HandGesture) -> Unit,
    private val onHandEnrolledAction: ((ControlAction, Float) -> Unit)? = null,
    private val onCameraStateChanged: (active: Boolean, error: String?) -> Unit
) {
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val eyeDetector = EyeBlinkDetector(context, onEyeTelemetry, onEyeGesture)
    private val handDetector = HandGestureDetector(context, onHandTelemetry, onHandGesture, onHandEnrolledAction)

    private var cameraProvider: ProcessCameraProvider? = null
    private var previewUseCase: Preview? = null
    private var previewView: PreviewView? = null
    private var currentLifecycleOwner: LifecycleOwner? = null
    private var isBound = false
    private val isProcessingFrame = AtomicBoolean(false)

    @Volatile
    private var trackEye = false

    @Volatile
    private var trackHand = false

    @Volatile
    private var previewSurfaceRequested = false

    private var lastMonotonicTimestamp = 0L

    fun updateRequirements(
        lifecycleOwner: LifecycleOwner,
        needEye: Boolean,
        needHand: Boolean,
        calibrationPreview: PreviewView? = previewView
    ) {
        trackEye = needEye
        trackHand = needHand
        previewView = calibrationPreview
        previewSurfaceRequested = calibrationPreview != null
        currentLifecycleOwner = lifecycleOwner

        val needCamera = needEye || needHand || previewSurfaceRequested
        if (!needCamera) {
            stop()
            return
        }

        // Lazy-initialize models on the analysis thread
        analysisExecutor.execute {
            if (needEye) {
                eyeDetector.initialize().onFailure { e ->
                    Log.e(TAG, "Failed to init FaceLandmarker", e)
                    onCameraStateChanged(false, "Eye model init failed: ${e.message}")
                }
            }
            if (needHand) {
                handDetector.initialize().onFailure { e ->
                    Log.e(TAG, "Failed to init HandLandmarker", e)
                    onCameraStateChanged(false, "Hand model init failed: ${e.message}")
                }
            }
        }

        ContextCompat.getMainExecutor(context).execute {
            bindCamera(lifecycleOwner, calibrationPreview)
        }
    }

    fun attachPreview(previewView: PreviewView?, lifecycleOwner: LifecycleOwner) {
        this.previewView = previewView
        this.previewSurfaceRequested = previewView != null
        this.currentLifecycleOwner = lifecycleOwner
        if (previewView != null || trackEye || trackHand) {
            ContextCompat.getMainExecutor(context).execute {
                bindCamera(lifecycleOwner, previewView)
            }
        } else {
            stop()
        }
    }

    fun detachPreview(target: PreviewView) {
        if (previewView === target) {
            previewView = null
            previewSurfaceRequested = false
            val owner = currentLifecycleOwner
            if (!trackEye && !trackHand) {
                stop()
            } else if (owner != null) {
                ContextCompat.getMainExecutor(context).execute {
                    bindCamera(owner, null)
                }
            }
        }
    }

    fun resetEyeCalibrationState() = eyeDetector.resetState()
    fun resetHandCalibrationState() = handDetector.resetState()

    private fun bindCamera(lifecycleOwner: LifecycleOwner, targetPreview: PreviewView?) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider
                provider.unbindAll()

                val selector = CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                    .build()

                if (!provider.hasCamera(selector)) {
                    isBound = false
                    onCameraStateChanged(false, "No front camera available on this device")
                    return@addListener
                }

                val useCases = mutableListOf<androidx.camera.core.UseCase>()

                if (targetPreview != null) {
                    val preview = Preview.Builder()
                        .build()
                        .also { it.setSurfaceProvider(targetPreview.surfaceProvider) }
                    previewUseCase = preview
                    useCases.add(preview)
                } else {
                    previewUseCase = null
                }

                if (trackEye || trackHand) {
                    @Suppress("DEPRECATION")
                    val analysis = ImageAnalysis.Builder()
                        .setTargetResolution(Size(480, 360))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                        .build()
                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        analyzeImageProxy(imageProxy)
                    }
                    useCases.add(analysis)
                }

                if (useCases.isEmpty()) {
                    isBound = false
                    onCameraStateChanged(false, null)
                    return@addListener
                }

                provider.bindToLifecycle(lifecycleOwner, selector, *useCases.toTypedArray())
                isBound = true
                onCameraStateChanged(true, null)
                Log.i(TAG, "CameraX front pipeline bound (eye=$trackEye, hand=$trackHand, preview=${targetPreview != null})")
            } catch (t: Throwable) {
                isBound = false
                Log.e(TAG, "Failed to bind CameraX", t)
                onCameraStateChanged(false, "Camera error: ${t.message}")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun analyzeImageProxy(imageProxy: ImageProxy) {
        if (!isProcessingFrame.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }
        var bitmap: Bitmap? = null
        var transformed: Bitmap? = null
        try {
            if (!trackEye && !trackHand) return

            bitmap = imageProxy.toBitmap()
            val matrix = Matrix().apply {
                val rotation = imageProxy.imageInfo.rotationDegrees.toFloat()
                if (rotation != 0f) {
                    postRotate(rotation)
                }
                // Mirror front camera so landmarks match user's visual left/right
                postScale(-1f, 1f)
            }
            transformed = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, matrix, false
            )

            // Guarantee strictly monotonic timestamp for MediaPipe VIDEO mode
            val now = SystemClock.uptimeMillis()
            val ts = if (now <= lastMonotonicTimestamp) lastMonotonicTimestamp + 1L else now
            lastMonotonicTimestamp = ts

            if (trackEye) {
                eyeDetector.processFrame(transformed, ts, eyeSettingsProvider())
            }
            if (trackHand) {
                handDetector.processFrame(transformed, ts, handSettingsProvider())
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Frame processing error: ${t.message}")
        } finally {
            if (transformed != null && transformed !== bitmap) {
                transformed.recycle()
            }
            bitmap?.recycle()
            imageProxy.close()
            isProcessingFrame.set(false)
        }
    }

    fun stop() {
        ContextCompat.getMainExecutor(context).execute {
            try {
                cameraProvider?.unbindAll()
            } catch (t: Throwable) {
                Log.w(TAG, "Error unbinding camera: ${t.message}")
            }
            isBound = false
            previewUseCase = null
            onCameraStateChanged(false, null)
        }
    }

    fun release() {
        stop()
        analysisExecutor.execute {
            eyeDetector.close()
            handDetector.close()
        }
        analysisExecutor.shutdown()
    }

    companion object {
        private const val TAG = "CameraTrackingManager"
    }
}
