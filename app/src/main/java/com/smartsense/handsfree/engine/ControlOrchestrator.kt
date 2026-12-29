package com.smartsense.handsfree.engine

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.smartsense.handsfree.data.SettingsRepository
import com.smartsense.handsfree.data.model.ActionEvent
import com.smartsense.handsfree.data.model.AppSettings
import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.ControlMode
import com.smartsense.handsfree.data.model.EarphoneButton
import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.EyeTelemetry
import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.HandTelemetry
import com.smartsense.handsfree.data.model.PermissionStatus
import com.smartsense.handsfree.data.model.ScrollDirection
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.service.FloatingIndicatorManager
import com.smartsense.handsfree.service.SmartSenseAccessibilityService
import com.smartsense.handsfree.service.SmartSenseForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Central orchestrator connecting Eye Control, Earphone Control, Finger Control,
 * GesturePriorityEngine, ScrollEngine, AccessibilityService, ForegroundService, and FloatingIndicator.
 */
class ControlOrchestrator(
    private val context: Context,
    val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(SmartSenseUiState())
    val uiState: StateFlow<SmartSenseUiState> = _uiState.asStateFlow()

    val priorityEngine = GesturePriorityEngine()
    val floatingIndicator = FloatingIndicatorManager(context) {
        scrollEngine.togglePauseResume()
    }

    val scrollEngine = ScrollEngine(
        scope = scope,
        settingsProvider = { _uiState.value.settings.scroll },
        activePackageProvider = { _uiState.value.activePackage },
        performScrollStep = { dir, ratio, durationMs ->
            val service = SmartSenseAccessibilityService.instance
            if (service != null) {
                service.performSmoothScroll(dir, ratio, durationMs)
            }
        }
    )

    val earphoneController = EarphoneController(
        context = context,
        settingsProvider = { _uiState.value.settings.earphone },
        onButtonEvent = { button -> handleEarphoneButton(button) }
    )

    init {
        scope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.update { state ->
                    val appSpeed = scrollEngine.effectiveSpeedFactor(state.activePackage)
                    state.copy(
                        settings = settings,
                        activeAppSpeedFactor = appSpeed
                    )
                }
                syncFloatingIndicator()
            }
        }
        scope.launch {
            scrollEngine.scrollState.collect { scrollState ->
                _uiState.update { it.copy(scrollState = scrollState) }
                syncFloatingIndicator()
            }
        }
        scope.launch {
            earphoneController.connectionState.collect { conn ->
                _uiState.update { it.copy(earphoneState = conn) }
            }
        }
        refreshPermissions()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        scope.launch {
            settingsRepository.update(transform)
            syncServiceState()
        }
    }

    fun setModeEnabled(mode: ControlMode, enabled: Boolean) {
        scope.launch {
            settingsRepository.update { s ->
                when (mode) {
                    ControlMode.EYE -> s.copy(eye = s.eye.copy(enabled = enabled))
                    ControlMode.EARPHONE -> s.copy(earphone = s.earphone.copy(enabled = enabled))
                    ControlMode.FINGER -> s.copy(hand = s.hand.copy(enabled = enabled))
                }
            }
            refreshPermissions()
            syncServiceState()
        }
    }

    fun startScrolling() {
        refreshPermissions()
        scrollEngine.startContinuous()
        ensureForegroundServiceRunning()
    }

    fun stopScrolling() {
        scrollEngine.stop()
        syncServiceState()
    }

    fun toggleScrolling() {
        if (_uiState.value.scrollState == com.smartsense.handsfree.data.model.ScrollState.SCROLLING) {
            stopScrolling()
        } else {
            startScrolling()
        }
    }

    fun setServiceRunning(running: Boolean) {
        _uiState.update { it.copy(serviceRunning = running) }
        syncFloatingIndicator()
    }

    fun setCameraState(active: Boolean, error: String?) {
        _uiState.update { it.copy(cameraActive = active, cameraError = error) }
        syncFloatingIndicator()
    }

    fun onForegroundPackageChanged(packageName: String?) {
        _uiState.update { state ->
            state.copy(
                activePackage = packageName,
                activeAppSpeedFactor = scrollEngine.effectiveSpeedFactor(packageName)
            )
        }
    }

    fun onEyeTelemetry(telemetry: EyeTelemetry) {
        _uiState.update { it.copy(eyeTelemetry = telemetry) }
        floatingIndicator.updateStatus(buildIndicatorText())
    }

    fun onHandTelemetry(telemetry: HandTelemetry) {
        _uiState.update { it.copy(handTelemetry = telemetry) }
    }

    fun onEyeGesture(gesture: EyeGesture) {
        val eye = _uiState.value.settings.eye
        if (!eye.enabled || !eye.enabledGestures.contains(gesture)) return
        val action = eye.actionMap[gesture] ?: gesture.defaultAction
        dispatchAction(ControlMode.EYE, gesture.label, action)
    }

    fun onHandGesture(gesture: HandGesture) {
        val hand = _uiState.value.settings.hand
        if (!hand.enabled || !hand.enabledGestures.contains(gesture)) return
        val action = hand.actionMap[gesture] ?: gesture.defaultAction
        dispatchAction(ControlMode.FINGER, gesture.label, action)
    }

    private fun handleEarphoneButton(button: EarphoneButton) {
        val ear = _uiState.value.settings.earphone
        if (!ear.enabled || !ear.enabledButtons.contains(button)) return
        val action = ear.actionMap[button] ?: button.defaultAction
        dispatchAction(ControlMode.EARPHONE, button.label, action)
    }

    fun dispatchAction(source: ControlMode, triggerLabel: String, action: ControlAction) {
        val event = priorityEngine.evaluate(
            source = source,
            triggerLabel = triggerLabel,
            action = action,
            settings = _uiState.value.settings.priority
        )
        appendEvent(event)
        if (event.suppressed) {
            Log.d(TAG, "Suppressed action from $source ($triggerLabel -> $action): ${event.reason}")
            return
        }

        if (_uiState.value.settings.priority.hapticFeedback) {
            triggerLightHaptic()
        }

        val acc = SmartSenseAccessibilityService.instance
        when (action) {
            ControlAction.NONE -> Unit
            ControlAction.SCROLL_DOWN -> scrollEngine.scrollOnce(ScrollDirection.DOWN)
            ControlAction.SCROLL_UP -> scrollEngine.scrollOnce(ScrollDirection.UP)
            ControlAction.STOP_SCROLL -> scrollEngine.stop()
            ControlAction.PAUSE_RESUME_SCROLL -> scrollEngine.togglePauseResume()
            ControlAction.PLAY_PAUSE -> earphoneController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            ControlAction.NEXT -> earphoneController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            ControlAction.PREVIOUS -> earphoneController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            ControlAction.BACK -> acc?.performGlobalActionBack()
            ControlAction.HOME -> acc?.performGlobalActionHome()
            ControlAction.RECENTS -> acc?.performGlobalActionRecents()
            ControlAction.NOTIFICATIONS -> acc?.performGlobalActionNotifications()
            ControlAction.VOLUME_UP -> earphoneController.adjustVolume(AudioManager.ADJUST_RAISE)
            ControlAction.VOLUME_DOWN -> earphoneController.adjustVolume(AudioManager.ADJUST_LOWER)
        }
    }

    fun refreshPermissions() {
        val accessibility = SmartSenseAccessibilityService.isEnabled(context)
        val camera = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        val bluetooth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        val overlay = Settings.canDrawOverlays(context)
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryIgnored = pm.isIgnoringBatteryOptimizations(context.packageName)

        _uiState.update {
            it.copy(
                permissions = PermissionStatus(
                    accessibilityEnabled = accessibility,
                    cameraGranted = camera,
                    notificationsGranted = notifications,
                    bluetoothGranted = bluetooth,
                    overlayGranted = overlay,
                    batteryOptimizationIgnored = batteryIgnored
                )
            )
        }
    }

    fun syncServiceState() {
        val s = _uiState.value.settings
        val needsService = s.eye.enabled || s.hand.enabled || s.earphone.enabled ||
            _uiState.value.scrollState == com.smartsense.handsfree.data.model.ScrollState.SCROLLING
        if (needsService) {
            ensureForegroundServiceRunning()
        } else {
            stopForegroundService()
        }
    }

    fun ensureForegroundServiceRunning() {
        val intent = Intent(context, SmartSenseForegroundService::class.java).apply {
            action = SmartSenseForegroundService.ACTION_SYNC
        }
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (t: Throwable) {
            Log.e(TAG, "Unable to start foreground service: ${t.message}")
        }
    }

    fun stopForegroundService() {
        val intent = Intent(context, SmartSenseForegroundService::class.java).apply {
            action = SmartSenseForegroundService.ACTION_STOP
        }
        runCatching { context.startService(intent) }
        floatingIndicator.hide()
        _uiState.update { it.copy(serviceRunning = false, cameraActive = false, floatingIndicatorActive = false) }
    }

    fun syncFloatingIndicator() {
        val s = _uiState.value
        val shouldShow = s.settings.priority.showFloatingIndicator &&
            s.permissions.overlayGranted &&
            (s.cameraActive || s.scrollState == com.smartsense.handsfree.data.model.ScrollState.SCROLLING)
        if (shouldShow) {
            floatingIndicator.show(buildIndicatorText())
        } else {
            floatingIndicator.hide()
        }
        if (s.floatingIndicatorActive != shouldShow) {
            _uiState.update { it.copy(floatingIndicatorActive = shouldShow) }
        }
    }

    private fun buildIndicatorText(): String {
        val s = _uiState.value
        return buildString {
            if (s.settings.eye.enabled && s.cameraActive) append("EYE")
            if (s.settings.hand.enabled && s.cameraActive) {
                if (isNotEmpty()) append(" • ")
                append("HAND")
            }
            if (s.scrollState == com.smartsense.handsfree.data.model.ScrollState.SCROLLING) {
                if (isNotEmpty()) append(" • ")
                append("SCROLL")
            }
            if (isEmpty()) append("SMARTSENSE")
        }
    }

    private fun appendEvent(event: ActionEvent) {
        _uiState.update { state ->
            state.copy(recentEvents = (listOf(event) + state.recentEvents).take(25))
        }
    }

    private fun triggerLightHaptic() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    companion object {
        private const val TAG = "ControlOrchestrator"
    }
}
