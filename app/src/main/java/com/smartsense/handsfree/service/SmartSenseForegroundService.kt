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
import com.smartsense.handsfree.data.model.ScrollState
import com.smartsense.handsfree.vision.CameraTrackingManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground Service hosting the on-device CameraX + MediaPipe pipeline,
 * EarphoneController MediaSession, screen-state safety listener, and Smart Scrolling Engine.
 */
class SmartSenseForegroundService : LifecycleService() {

    private var cameraManager: CameraTrackingManager? = null
    private var isStartedForeground = false
    private var lastNeedEye = false
    private var lastNeedHand = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val orchestrator = SmartSenseApp.instance.orchestrator
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    orchestrator.onScreenStateChanged(false)
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    orchestrator.onScreenStateChanged(true)
                }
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
            onCameraStateChanged = { active, error ->
                orchestrator.setCameraState(active, error)
                updateNotification()
            }
        )

        lifecycleScope.launch {
            orchestrator.uiState.collectLatest { state ->
                if (!isStartedForeground) return@collectLatest
                val hasCameraPerm = ContextCompat.checkSelfPermission(
                    this@SmartSenseForegroundService,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                // Yield camera completely when calibration screen is open or screen is off!
                val allowBgCamera = hasCameraPerm && state.screenOn && !state.inCalibrationMode
                val needEye = state.settings.eye.enabled && allowBgCamera
                val needHand = state.settings.hand.enabled && allowBgCamera

                if (needEye != lastNeedEye || needHand != lastNeedHand) {
                    lastNeedEye = needEye
                    lastNeedHand = needHand
                    cameraManager?.updateRequirements(
                        lifecycleOwner = this@SmartSenseForegroundService,
                        needEye = needEye,
                        needHand = needHand
                    )
                }

                if (state.settings.earphone.enabled) {
                    orchestrator.earphoneController.start()
                } else {
                    orchestrator.earphoneController.stop()
                }

                updateNotification()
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
                orchestrator.setServiceRunning(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_SCROLL -> {
                orchestrator.scrollEngine.toggleStartPauseFromButton()
            }

            ACTION_MEDIA_BUTTON -> {
                orchestrator.earphoneController.start()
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

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                var types = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                val s = SmartSenseApp.instance.orchestrator.uiState.value.settings
                if (hasCameraPerm && (s.eye.enabled || s.hand.enabled)) {
                    types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                }
                startForeground(NOTIFICATION_ID, notification, types)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isStartedForeground = true
        } catch (t: Throwable) {
            Log.e(TAG, "startForeground failed, retrying mediaPlayback only: ${t.message}")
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

        if (s.earphone.enabled) {
            orchestrator.earphoneController.start()
        } else {
            orchestrator.earphoneController.stop()
        }

        val allowBgCamera = hasCameraPerm && state.screenOn && !state.inCalibrationMode
        val needEye = s.eye.enabled && allowBgCamera
        val needHand = s.hand.enabled && allowBgCamera
        lastNeedEye = needEye
        lastNeedHand = needHand

        cameraManager?.updateRequirements(
            lifecycleOwner = this,
            needEye = needEye,
            needHand = needHand
        )
        updateNotification()
    }

    private fun updateNotification() {
        if (!isStartedForeground) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val state = SmartSenseApp.instance.orchestrator.uiState.value
        val activeModes = buildList {
            if (state.settings.eye.enabled) add("Eye")
            if (state.settings.earphone.enabled) add("Earphone")
            if (state.settings.hand.enabled) add("Finger")
        }
        val title = when {
            state.scrollState == ScrollState.SCROLLING -> "SmartSense • Scrolling ${state.activeAppName ?: "app"}"
            state.scrollState == ScrollState.WAITING_FOR_APP -> "SmartSense • Open a selected app"
            state.cameraActive -> "SmartSense • Camera Active (On-Device)"
            else -> "SmartSense Hands-Free Active"
        }
        val text = buildString {
            append(if (activeModes.isEmpty()) "Standby" else activeModes.joinToString(" + "))
            append(" • Scroll: ")
            append(state.scrollState.label)
        }

        val openAppIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getService(
            this, 1,
            Intent(this, SmartSenseForegroundService::class.java).apply { action = ACTION_TOGGLE_SCROLL },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, SmartSenseForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleLabel = if (state.scrollState == ScrollState.SCROLLING || state.scrollState == ScrollState.WAITING_FOR_APP) {
            "Pause"
        } else {
            "Scroll"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_smartsense)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, toggleLabel, toggleIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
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
        runCatching { unregisterReceiver(screenReceiver) }
        cameraManager?.release()
        cameraManager = null
        lastNeedEye = false
        lastNeedHand = false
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
