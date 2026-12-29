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
import com.smartsense.handsfree.data.InstalledAppsLoader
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
import com.smartsense.handsfree.data.model.ScrollState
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
 * Target-App Allowlist gating, GesturePriorityEngine, ScrollEngine, AccessibilityService,
 * ForegroundService, and FloatingIndicator.
 */
class ControlOrchestrator(
    private val context: Context,
    val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(SmartSenseUiState())
    val uiState: StateFlow<SmartSenseUiState> = _uiState.asStateFlow()

    val priorityEngine = GesturePriorityEngine()
    private val homePackages: Set<String> = InstalledAppsLoader.loadHomePackages(context)

    val floatingIndicator = FloatingIndicatorManager(
        context = context,
        onTapTogglePause = { scrollEngine.toggleStartPauseFromButton() },
        onTapStop = {
            // Stop scrolling immediately; if already not continuous-scrolling (eye/hand triggered), stop all modes
            if (_uiState.value.scrollState == ScrollState.SCROLLING || _uiState.value.scrollState == ScrollState.WAITING_FOR_APP) {
                stopScrolling()
            } else {
                stopAll()
            }
        }
    )

    val scrollEngine = ScrollEngine(
        scope = scope,
        settingsProvider = { _uiState.value.settings.scroll },
        activePackageProvider = { _uiState.value.activePackage },
        canScrollNow = { isScrollAllowedNow() },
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
                    val allowed = settings.scroll.isPackageAllowed(state.activePackage, context.packageName, homePackages)
                    val appSpeed = scrollEngine.effectiveSpeedFactor(state.activePackage)
                    state.copy(
                        settings = settings,
                        isCurrentAppAllowed = allowed,
                        activeAppSpeedFactor = appSpeed
                    )
                }
                scrollEngine.onEnvironmentChanged()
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

    fun isScrollAllowedNow(): Boolean {
        val state = _uiState.value
        if (!state.screenOn) return false
        if (state.inCalibrationMode) return false
        return state.settings.scroll.isPackageAllowed(state.activePackage, context.packageName, homePackages)
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        scope.launch {
            settingsRepository.update(transform)
            scrollEngine.onEnvironmentChanged()
            syncServiceState()
        }
    }

    fun setModeEnabled(mode: ControlMode, enabled: Boolean): Boolean {
        val current = _uiState.value.settings
        if (enabled && mode == ControlMode.EYE && !current.eye.isEnrolled) {
            return false // Caller should navigate straight to Eye Enrollment!
        }
        if (enabled && mode == ControlMode.FINGER && !current.hand.isEnrolled) {
            return false // Caller should navigate straight to Hand Enrollment!
        }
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
        return true
    }

    fun completeEyeEnrollment(result: com.smartsense.handsfree.vision.EyeEnrollResult) {
        scope.launch {
            settingsRepository.update { s ->
                s.copy(
                    eye = s.eye.copy(
                        enabled = true,
                        isCalibrated = true,
                        isEnrolled = true,
                        calibratedOpenEar = result.openEar,
                        calibratedClosedEar = result.closedEar,
                        calibratedOpenBlendshape = result.openBlendshape,
                        calibratedClosedBlendshape = result.closedBlendshape,
                        minBlinkMs = result.minBlinkMs,
                        intentionalBlinkMaxMs = result.intentionalBlinkMaxMs
                    )
                )
            }
            refreshPermissions()
            syncServiceState()
        }
    }

    fun completeHandEnrollment(templates: Map<ControlAction, List<Float>>, scale: Float) {
        scope.launch {
            settingsRepository.update { s ->
                s.copy(
                    hand = s.hand.copy(
                        enabled = true,
                        isCalibrated = true,
                        isEnrolled = true,
                        calibratedScale = scale,
                        enrolledTemplates = templates
                    )
                )
            }
            refreshPermissions()
            syncServiceState()
        }
    }

    fun toggleTargetApp(packageName: String, enabled: Boolean) {
        updateSettings { s ->
            val next = if (enabled) {
                s.scroll.allowedPackages + packageName
            } else {
                s.scroll.allowedPackages - packageName
            }
            s.copy(scroll = s.scroll.copy(allowedPackages = next))
        }
    }

    fun launchAndArmApp(packageName: String): Boolean {
        // Enable app in target list, start AI service (Eye/Hand/Earphone), and open app.
        // CRITICAL: Never start blind continuous timer scrolling automatically!
        updateSettings { s ->
            s.copy(
                scroll = s.scroll.copy(
                    allowedPackages = s.scroll.allowedPackages + packageName
                )
            )
        }
        scrollEngine.stop()
        onForegroundPackageChanged(packageName)
        syncServiceState()
        return InstalledAppsLoader.launchApp(context, packageName)
    }

    fun setCalibrationMode(active: Boolean) {
        _uiState.update { it.copy(inCalibrationMode = active) }
        scrollEngine.onEnvironmentChanged()
        if (!active) {
            syncServiceState()
        }
    }

    fun onScreenStateChanged(isOn: Boolean) {
        _uiState.update { it.copy(screenOn = isOn) }
        if (!isOn) {
            scrollEngine.onScreenOff()
        } else {
            scrollEngine.onEnvironmentChanged()
        }
        syncFloatingIndicator()
    }

    fun startScrolling() {
        refreshPermissions()
        ensureForegroundServiceRunning()
        scrollEngine.startContinuous()
        syncFloatingIndicator()
    }

    fun pauseScrolling() {
        scrollEngine.pause()
        syncFloatingIndicator()
    }

    fun stopScrolling() {
        scrollEngine.stop()
        syncFloatingIndicator()
        syncServiceState()
    }

    fun stopAll() {
        scrollEngine.stop()
        scope.launch {
            settingsRepository.update { s ->
                s.copy(
                    eye = s.eye.copy(enabled = false),
                    hand = s.hand.copy(enabled = false),
                    earphone = s.earphone.copy(enabled = false)
                )
            }
            stopForegroundService()
        }
    }

    /**
     * Dashboard primary button: starts/stops the AI Foreground Service (Eye/Hand/Earphone)
     * WITHOUT ever triggering blind timer auto-scrolling!
     */
    fun toggleAiControl() {
        refreshPermissions()
        val s = _uiState.value
        val isAutoTimerRunning = s.scrollState == ScrollState.SCROLLING || s.scrollState == ScrollState.WAITING_FOR_APP
        if (isAutoTimerRunning) {
            stopScrolling()
            return
        }
        if (s.serviceRunning) {
            stopAll()
        } else {
            // If user hasn't toggled any mode yet, leave modes explicit and start service cleanly
            val hasAnyMode = s.settings.eye.enabled || s.settings.hand.enabled || s.settings.earphone.enabled
            if (hasAnyMode) {
                ensureForegroundServiceRunning()
            } else {
                // Default to safe Earphone Control if camera modes aren't enabled yet
                setModeEnabled(ControlMode.EARPHONE, true)
            }
        }
    }

    fun toggleScrolling() {
        val current = _uiState.value.scrollState
        if (current == ScrollState.SCROLLING || current == ScrollState.WAITING_FOR_APP) {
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
        val label = InstalledAppsLoader.getAppLabel(context, packageName)
        _uiState.update { state ->
            val allowed = state.settings.scroll.isPackageAllowed(packageName, context.packageName, homePackages)
            state.copy(
                activePackage = packageName,
                activeAppName = label,
                isCurrentAppAllowed = allowed,
                activeAppSpeedFactor = scrollEngine.effectiveSpeedFactor(packageName)
            )
        }
        scrollEngine.onEnvironmentChanged()
        syncFloatingIndicator()
    }

    fun onEyeTelemetry(telemetry: EyeTelemetry) {
        _uiState.update { it.copy(eyeTelemetry = telemetry) }
    }

    fun onHandTelemetry(telemetry: HandTelemetry) {
        _uiState.update { it.copy(handTelemetry = telemetry) }
    }

    fun onEyeGesture(gesture: EyeGesture) {
        val s = _uiState.value
        if (!s.settings.eye.enabled || !s.settings.eye.enabledGestures.contains(gesture)) return
        if (!s.screenOn || s.inCalibrationMode) return
        val action = s.settings.eye.actionMap[gesture] ?: gesture.defaultAction
        dispatchAction(ControlMode.EYE, gesture.label, action)
    }

    fun onHandGesture(gesture: HandGesture) {
        val s = _uiState.value
        if (!s.settings.hand.enabled || !s.settings.hand.enabledGestures.contains(gesture)) return
        if (!s.screenOn || s.inCalibrationMode) return
        val action = s.settings.hand.actionMap[gesture] ?: gesture.defaultAction
        dispatchAction(ControlMode.FINGER, gesture.label, action)
    }

    fun onHandEnrolledAction(action: ControlAction, similarity: Float) {
        val s = _uiState.value
        if (!s.settings.hand.enabled || !s.settings.hand.isEnrolled) return
        if (!s.screenOn || s.inCalibrationMode) return
        dispatchAction(ControlMode.FINGER, "Enrolled (${(similarity * 100).toInt()}%)", action)
    }

    private fun handleEarphoneButton(button: EarphoneButton) {
        val ear = _uiState.value.settings.earphone
        if (!ear.enabled || !ear.enabledButtons.contains(button)) return
        val action = ear.actionMap[button] ?: button.defaultAction
        dispatchAction(ControlMode.EARPHONE, button.label, action)
    }

    fun dispatchAction(source: ControlMode, triggerLabel: String, action: ControlAction) {
        // Never allow eye/hand gestures to scroll SmartSense itself or unselected apps
        val isScrollAction = action == ControlAction.SCROLL_DOWN || action == ControlAction.SCROLL_UP
        if (isScrollAction && !isScrollAllowedNow()) {
            appendEvent(
                ActionEvent(
                    source = source,
                    triggerLabel = triggerLabel,
                    action = action,
                    suppressed = true,
                    reason = "App not in selected target apps"
                )
            )
            return
        }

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
            ControlAction.PAUSE_RESUME_SCROLL -> scrollEngine.togglePauseResumeSafe()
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
        val s = _uiState.value
        val needsService = s.settings.eye.enabled || s.settings.hand.enabled || s.settings.earphone.enabled ||
            s.scrollState == ScrollState.SCROLLING || s.scrollState == ScrollState.WAITING_FOR_APP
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
        val isAutoActive = s.scrollState == ScrollState.SCROLLING || s.scrollState == ScrollState.WAITING_FOR_APP
        val shouldShow = s.settings.priority.showFloatingIndicator &&
            s.permissions.overlayGranted &&
            s.screenOn &&
            !s.inCalibrationMode &&
            (s.cameraActive || isAutoActive)
        if (shouldShow) {
            floatingIndicator.show(buildIndicatorText(), isScrolling = s.scrollState == ScrollState.SCROLLING)
        } else {
            floatingIndicator.hide()
        }
        if (s.floatingIndicatorActive != shouldShow) {
            _uiState.update { it.copy(floatingIndicatorActive = shouldShow) }
        }
    }

    private fun buildIndicatorText(): String {
        val s = _uiState.value
        return when (s.scrollState) {
            ScrollState.SCROLLING -> {
                val app = s.activeAppName?.take(10) ?: "Scrolling"
                "$app"
            }
            ScrollState.WAITING_FOR_APP -> "Open app"
            else -> buildString {
                if (s.settings.eye.enabled && s.cameraActive) append("EYE")
                if (s.settings.hand.enabled && s.cameraActive) {
                    if (isNotEmpty()) append("•")
                    append("HAND")
                }
                if (isEmpty()) append("ON")
            }
        }
    }

    private fun appendEvent(event: ActionEvent) {
        _uiState.update { state ->
            state.copy(recentEvents = (listOf(event) + state.recentEvents).take(30))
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
            vibrator.vibrate(VibrationEffect.createOneShot(20L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    companion object {
        private const val TAG = "ControlOrchestrator"
    }
}
