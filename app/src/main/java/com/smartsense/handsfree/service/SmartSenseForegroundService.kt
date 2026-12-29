package com.smartsense.handsfree.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.smartsense.handsfree.MainActivity
import com.smartsense.handsfree.R
import com.smartsense.handsfree.SmartSenseApp
import com.smartsense.handsfree.data.model.EyeTelemetry
import com.smartsense.handsfree.data.model.HandTelemetry
import com.smartsense.handsfree.data.model.ScrollState
import com.smartsense.handsfree.vision.CameraTrackingManager
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Foreground Service hosting the on-device CameraX + MediaPipe pipeline,
 * EarphoneController MediaSession, screen-state safety listener, and Smart Scrolling Engine.
 *
 * CRITICAL FIX (v1.0.3): Uses distinctUntilChanged() on control-state snapshots so per-frame
 * camera telemetry (15-30 FPS) never hammers start(), AudioFocus, AudioTrack, or nm.notify().
 */
class SmartSenseForegroundService : LifecycleService() {

    private data class ServiceSnapshot(
        val eyeEnabled: Boolean,
        val handEnabled: Boolean,
        val earphoneEnabled: Boolean,
        val screenOn: Boolean,
        val inCalibrationMode: Boolean,
        val hasCameraPerm: Boolean,
        val scrollState: ScrollState,
        val activeAppName: String?,
        val cameraActive: Boolean
    )

    private var cameraManager: CameraTrackingManager? = null
    private var isStartedForeground = false
    private var foregroundHasCameraType = false
    private var lastNeedEye = false
    private var lastNeedHand = false
    private var lastEarphoneEnabled = false
    private var lastNotifTitle = ""
    private var lastNotifText = ""

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val orchestrator = SmartSenseApp.instance.orchestrator
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> orchestrator.onScreenStateChanged(false)
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> orchestrator.onScreenStateChanged(true)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val orchestrator = SmartSenseApp.instance.orchestrator

        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, screenFilter, ContextCompat.RECEIVER_NOT_EXPORTED)

        cameraManager = CameraTrackingManager(
            context = this,
            eyeSettingsProvider = { orchestrator.uiState.value.settings.eye },
            handSettingsProvider = { orchestrator.uiState.value.settings.hand },
            onEyeTelemetry = { orchestrator.onEyeTelemetry(it) },
            onHandTelemetry = { orchestrator.onHandTelemetry(it) },
            onEyeGesture = { orchestrator.onEyeGesture(it) },
            onHandGesture = { orchestrator.onHandGesture(it) },
            onHandEnrolledAction = { action, sim -> orchestrator.onHandEnrolledAction(action, sim) },
            onCameraStateChanged = { active, error ->
                orchestrator.setCameraState(active, error)
                if (!active) {
                    orchestrator.onEyeTelemetry(EyeTelemetry(statusText = error ?: "Camera off"))
                    orchestrator.onHandTelemetry(HandTelemetry(statusText = error ?: "Camera off"))
                }
                updateNotificationIfChanged()
            }
        )

        lifecycleScope.launch {
            orchestrator.uiState
                .map { state ->
                    val hasCameraPerm = ContextCompat.checkSelfPermission(
                        this@SmartSenseForegroundService,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    ServiceSnapshot(
                        eyeEnabled = state.settings.eye.enabled,
                        handEnabled = state.settings.hand.enabled,
                        earphoneEnabled = state.settings.earphone.enabled,
                        screenOn = state.screenOn,
                        inCalibrationMode = state.inCalibrationMode,
                        hasCameraPerm = hasCameraPerm,
                        scrollState = state.scrollState,
                        activeAppName = state.activeAppName,
                        cameraActive = state.cameraActive
                    )
                }
                .distinctUntilChanged()
                .collect { snap ->
                    if (!isStartedForeground) return@collect

                    val allowBgCamera = snap.hasCameraPerm && snap.screenOn && !snap.inCalibrationMode
                    val needEye = snap.eyeEnabled && allowBgCamera
                    val needHand = snap.handEnabled && allowBgCamera

                    // Promote FGS type to include CAMERA if permission was just granted or Eye/Hand just enabled
                    if ((needEye || needHand) && !foregroundHasCameraType) {
                        promoteToForeground()
                    }

                    if (needEye != lastNeedEye || needHand != lastNeedHand) {
                        lastNeedEye = needEye
                        lastNeedHand = needHand
                        cameraManager?.updateRequirements(
                            lifecycleOwner = this@SmartSenseForegroundService,
                            needEye = needEye,
                            needHand = needHand
                        )
                    }

                    if (snap.earphoneEnabled != lastEarphoneEnabled) {
                        lastEarphoneEnabled = snap.earphoneEnabled
                        if (snap.earphoneEnabled) {
                            orchestrator.earphoneController.start()
                        } else {
                            orchestrator.earphoneController.stop()
                        }
                    }

                    updateNotificationIfChanged()
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val orchestrator = SmartSenseApp.instance.orchestrator

        when (intent?.action) {
            ACTION_STOP -> {
                orchestrator.scrollEngine.stop()
                orchestrator.earphoneController.stop()
                cameraManager?.stop()
                lastNeedEye = false
                lastNeedHand = false
                lastEarphoneEnabled = false
                orchestrator.setServiceRunning(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_SCROLL -> {
                orchestrator.scrollEngine.toggleStartPauseFromButton()
            }

            ACTION_MEDIA_BUTTON -> {
                if (!lastEarphoneEnabled) {
                    lastEarphoneEnabled = true
                    orchestrator.earphoneController.start()
                }
                val mediaIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                orchestrator.earphoneController.handleMediaButtonIntent(mediaIntent)
            }
        }

        promoteToForeground()
        orchestrator.setServiceRunning(true)
        syncSubsystems()
        return START_STICKY
    }

    private fun promoteToForeground() {
        val notification = buildNotification()
        val hasCameraPerm = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val s = SmartSenseApp.instance.orchestrator.uiState.value.settings
        val wantCameraType = hasCameraPerm && (s.eye.enabled || s.hand.enabled)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                var types = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                if (wantCameraType) {
                    types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                }
                startForeground(NOTIFICATION_ID, notification, types)
                foregroundHasCameraType = wantCameraType
            } else {
                startForeground(NOTIFICATION_ID, notification)
                foregroundHasCameraType = wantCameraType
            }
            isStartedForeground = true
        } catch (t: Throwable) {
            Log.e(TAG, "startForeground failed, retrying mediaPlayback only: ${t.message}")
            foregroundHasCameraType = false
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                isStartedForeground = true
            } catch (inner: Throwable) {
                Log.e(TAG, "Fallback startForeground failed: ${inner.message}")
            }
        }
    }

    private fun syncSubsystems() {
        val orchestrator = SmartSenseApp.instance.orchestrator
        val state = orchestrator.uiState.value
        val s = state.settings
        val hasCameraPerm = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (s.earphone.enabled != lastEarphoneEnabled) {
            lastEarphoneEnabled = s.earphone.enabled
            if (s.earphone.enabled) {
                orchestrator.earphoneController.start()
            } else {
                orchestrator.earphoneController.stop()
            }
        } else if (s.earphone.enabled) {
            // Only refresh connected device list; do NOT hammer AudioFocus/AudioTrack!
            orchestrator.earphoneController.refreshConnectedDevices()
        }

        val allowBgCamera = hasCameraPerm && state.screenOn && !state.inCalibrationMode
        val needEye = s.eye.enabled && allowBgCamera
        val needHand = s.hand.enabled && allowBgCamera
        if (needEye != lastNeedEye || needHand != lastNeedHand) {
            lastNeedEye = needEye
            lastNeedHand = needHand
            cameraManager?.updateRequirements(
                lifecycleOwner = this,
                needEye = needEye,
                needHand = needHand
            )
        }
        updateNotificationIfChanged()
    }

    private fun updateNotificationIfChanged() {
        if (!isStartedForeground) return
        val (title, text) = computeNotificationStrings()
        if (title == lastNotifTitle && text == lastNotifText) return
        lastNotifTitle = title
        lastNotifText = text
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(title, text))
    }

    private fun computeNotificationStrings(): Pair<String, String> {
        val state = SmartSenseApp.instance.orchestrator.uiState.value
        val activeModes = buildList {
            if (state.settings.eye.enabled) add("Eye")
            if (state.settings.earphone.enabled) add("Earphone")
            if (state.settings.hand.enabled) add("Finger")
        }
        val title = when {
            state.scrollState == ScrollState.SCROLLING -> "Auto-Scrolling ${state.activeAppName ?: "app"} (Timer)"
            state.scrollState == ScrollState.WAITING_FOR_APP -> "Timer Auto-Scroll waiting for app"
            state.cameraActive -> "SmartSense • AI Camera Active"
            else -> "SmartSense Hands-Free Active"
        }
        val text = buildString {
            append(if (activeModes.isEmpty()) "Standby" else activeModes.joinToString(" + "))
            append(" • Timer Scroll: ")
            append(state.scrollState.label)
        }
        return title to text
    }

    private fun buildNotification(
        titleOverride: String? = null,
        textOverride: String? = null
    ): Notification {
        val (computedTitle, computedText) = computeNotificationStrings()
        val title = titleOverride ?: computedTitle
        val text = textOverride ?: computedText
        lastNotifTitle = title
        lastNotifText = text

        val state = SmartSenseApp.instance.orchestrator.uiState.value
        val openAppIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, SmartSenseForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_smartsense)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Stop All", stopIntent)

        if (state.scrollState == ScrollState.SCROLLING || state.scrollState == ScrollState.WAITING_FOR_APP) {
            val toggleIntent = PendingIntent.getService(
                this, 1,
                Intent(this, SmartSenseForegroundService::class.java).apply { action = ACTION_TOGGLE_SCROLL },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(0, "Pause Timer", toggleIntent)
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        isStartedForeground = false
        foregroundHasCameraType = false
        runCatching { unregisterReceiver(screenReceiver) }
        cameraManager?.release()
        cameraManager = null
        lastNeedEye = false
        lastNeedHand = false
        lastEarphoneEnabled = false
        runCatching {
            val orchestrator = SmartSenseApp.instance.orchestrator
            orchestrator.earphoneController.stop()
            orchestrator.setServiceRunning(false)
            orchestrator.setCameraState(false, null)
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "SmartSenseFGService"
        private const val CHANNEL_ID = "smartsense_control_channel"
        private const val NOTIFICATION_ID = 4101

        const val ACTION_SYNC = "com.smartsense.handsfree.ACTION_SYNC"
        const val ACTION_STOP = "com.smartsense.handsfree.ACTION_STOP"
        const val ACTION_TOGGLE_SCROLL = "com.smartsense.handsfree.ACTION_TOGGLE_SCROLL"
        const val ACTION_MEDIA_BUTTON = "com.smartsense.handsfree.ACTION_MEDIA_BUTTON"
    }
}
