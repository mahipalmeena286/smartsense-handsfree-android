package com.smartsense.handsfree.data.model

enum class ControlMode(val label: String) {
    EYE("Eye Control"),
    EARPHONE("Earphone Control"),
    FINGER("Finger Control")
}

enum class ControlAction(val label: String, val description: String) {
    NONE("Disabled", "No action"),
    SCROLL_DOWN("Scroll Down", "Scroll current view down"),
    SCROLL_UP("Scroll Up", "Scroll current view up"),
    STOP_SCROLL("Stop Scrolling", "Stop continuous scrolling"),
    PAUSE_RESUME_SCROLL("Pause / Resume", "Toggle scrolling pause"),
    PLAY_PAUSE("Play / Pause", "Toggle media playback"),
    NEXT("Next", "Next track, video, or page"),
    PREVIOUS("Previous", "Previous track, video, or page"),
    BACK("Back", "Navigate back"),
    VOLUME_UP("Volume +", "Increase media volume"),
    VOLUME_DOWN("Volume -", "Decrease media volume"),
    HOME("Home", "Go to Home screen"),
    RECENTS("Recents", "Open Recent apps"),
    NOTIFICATIONS("Notifications", "Pull down notifications")
}

enum class EyeGesture(
    val label: String,
    val defaultAction: ControlAction,
    val description: String
) {
    SINGLE_BLINK("Single Blink", ControlAction.SCROLL_DOWN, "One deliberate blink"),
    DOUBLE_BLINK("Double Blink", ControlAction.SCROLL_UP, "Two deliberate blinks"),
    LONG_CLOSURE("Long Eye Closure", ControlAction.PAUSE_RESUME_SCROLL, "Hold both eyes closed"),
    LONG_BLINK("Long Blink", ControlAction.PLAY_PAUSE, "Configurable long blink"),
    LEFT_WINK("Left Eye Wink", ControlAction.PREVIOUS, "Close left eye only"),
    RIGHT_WINK("Right Eye Wink", ControlAction.NEXT, "Close right eye only")
}

enum class HandGesture(
    val label: String,
    val defaultAction: ControlAction,
    val isDynamic: Boolean = false
) {
    INDEX_UP("Index Pointing Up", ControlAction.SCROLL_UP),
    INDEX_DOWN("Index Pointing Down", ControlAction.SCROLL_DOWN),
    TWO_FINGERS_UP("Two Fingers Up", ControlAction.NEXT),
    TWO_FINGERS_SIDEWAYS("Two Fingers Sideways", ControlAction.PREVIOUS),
    OPEN_PALM("Open Palm", ControlAction.STOP_SCROLL),
    CLOSED_FIST("Closed Fist", ControlAction.PAUSE_RESUME_SCROLL),
    THUMB_UP("Thumb Up", ControlAction.PLAY_PAUSE),
    THUMB_DOWN("Thumb Down", ControlAction.BACK),
    SWIPE_UP("Finger Move Up", ControlAction.SCROLL_UP, isDynamic = true),
    SWIPE_DOWN("Finger Move Down", ControlAction.SCROLL_DOWN, isDynamic = true),
    SWIPE_LEFT("Finger Move Left", ControlAction.PREVIOUS, isDynamic = true),
    SWIPE_RIGHT("Finger Move Right", ControlAction.NEXT, isDynamic = true)
}

enum class EarphoneButton(
    val label: String,
    val defaultAction: ControlAction,
    val hardwareNote: String
) {
    SINGLE_PRESS("Single Press", ControlAction.PLAY_PAUSE, "Widely supported on wired & BT"),
    DOUBLE_PRESS("Double Press", ControlAction.NEXT, "Depends on headset & OEM"),
    TRIPLE_PRESS("Triple Press", ControlAction.PREVIOUS, "May be intercepted by TWS firmware"),
    LONG_PRESS("Long Press", ControlAction.BACK, "Often mapped to voice assistant on BT"),
    VOLUME_UP("Volume +", ControlAction.VOLUME_UP, "System volume key; monitored via AudioManager"),
    VOLUME_DOWN("Volume -", ControlAction.VOLUME_DOWN, "System volume key; monitored via AudioManager")
}

enum class ScrollSpeedPreset(
    val label: String,
    val speedFactor: Float,
    val intervalMs: Long,
    val distanceDp: Float
) {
    VERY_SLOW("Very Slow", 0.2f, 1600L, 120f),
    SLOW("Slow", 0.4f, 1100L, 180f),
    MEDIUM("Medium", 0.6f, 750L, 260f),
    FAST("Fast", 0.8f, 480L, 340f),
    VERY_FAST("Very Fast", 1.0f, 300L, 420f);

    companion object {
        fun fromFactor(factor: Float): ScrollSpeedPreset {
            return when {
                factor < 0.3f -> VERY_SLOW
                factor < 0.5f -> SLOW
                factor < 0.7f -> MEDIUM
                factor < 0.9f -> FAST
                else -> VERY_FAST
            }
        }
    }
}

enum class ScrollDirection(val label: String) {
    DOWN("Down"),
    UP("Up")
}

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class AppLanguage(val label: String, val tag: String) {
    SYSTEM("System", ""),
    ENGLISH("English", "en"),
    HINDI("हिन्दी", "hi")
}

enum class ScrollState(val label: String) {
    IDLE("Ready"),
    WAITING_FOR_APP("Waiting for App"),
    SCROLLING("Scrolling"),
    PAUSED("Paused"),
    STOPPED("Stopped")
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class NormalizedPoint(val x: Float, val y: Float)

data class EyeSettings(
    val enabled: Boolean = false,
    val sensitivity: Float = 0.40f,            // 0.1 (strict) .. 1.0 (sensitive)
    val minBlinkMs: Long = 240L,               // Reject natural involuntary blinks (100-220ms)
    val intentionalBlinkMaxMs: Long = 550L,    // Intentional single/double blink max duration
    val doubleBlinkWindowMs: Long = 580L,      // Gap between 1st and 2nd blink
    val longBlinkMs: Long = 800L,              // Configurable long blink threshold
    val longClosureMs: Long = 1900L,           // Pause/resume long eye closure
    val gestureCooldownMs: Long = 1300L,       // Delay between eye gestures (prevents scroll spam)
    val antiFalseBlinkEnabled: Boolean = true,
    val calibratedOpenEar: Float = 0.31f,
    val calibratedClosedEar: Float = 0.14f,
    val calibratedOpenBlendshape: Float = 0.10f,
    val calibratedClosedBlendshape: Float = 0.78f,
    val isCalibrated: Boolean = false,
    val isEnrolled: Boolean = false,           // Must complete fingerprint-style enrollment + verification to enable
    val enabledGestures: Set<EyeGesture> = EyeGesture.entries.toSet(),
    val actionMap: Map<EyeGesture, ControlAction> = EyeGesture.entries.associateWith { it.defaultAction }
)

data class HandSettings(
    val enabled: Boolean = false,
    val sensitivity: Float = 0.55f,            // 0.1 .. 1.0
    val minConfidence: Float = 0.60f,          // MediaPipe detection confidence
    val activationDelayMs: Long = 420L,        // Hold duration before static gesture fires
    val gestureCooldownMs: Long = 1000L,       // Delay between triggers
    val swipeThreshold: Float = 0.15f,         // Normalized displacement for swipe
    val detectLeftHand: Boolean = true,
    val detectRightHand: Boolean = true,
    val antiAccidentalEnabled: Boolean = true,
    val isCalibrated: Boolean = false,
    val isEnrolled: Boolean = false,           // Must complete fingerprint-style enrollment + verification to enable
    val calibratedScale: Float = 1.0f,
    val templateMatchThreshold: Float = 0.87f,
    val enrolledTemplates: Map<ControlAction, List<Float>> = emptyMap(),
    val enabledGestures: Set<HandGesture> = HandGesture.entries.toSet(),
    val actionMap: Map<HandGesture, ControlAction> = HandGesture.entries.associateWith { it.defaultAction }
)

data class EarphoneSettings(
    val enabled: Boolean = false,
    val multiTapWindowMs: Long = 450L,
    val longPressMs: Long = 650L,
    val trackVolumeKeys: Boolean = true,
    val keepButtonFocus: Boolean = true,       // Hold MediaSession/AudioFocus so BT TWS buttons route here
    val enabledButtons: Set<EarphoneButton> = EarphoneButton.entries.toSet(),
    val actionMap: Map<EarphoneButton, ControlAction> = EarphoneButton.entries.associateWith { it.defaultAction }
)

data class PerAppScrollProfile(
    val packageName: String,
    val appName: String,
    val speedFactor: Float,
    val enabled: Boolean = true
) {
    companion object {
        val defaultAllowedPackages: Set<String> = setOf(
            "com.google.android.youtube",
            "com.instagram.android",
            "com.facebook.katana",
            "com.android.chrome",
            "org.mozilla.firefox",
            "com.microsoft.emmx",
            "com.adobe.reader"
        )

        val defaults: List<PerAppScrollProfile> = listOf(
            PerAppScrollProfile("com.google.android.youtube", "YouTube", 0.55f),
            PerAppScrollProfile("com.instagram.android", "Instagram", 0.60f),
            PerAppScrollProfile("com.facebook.katana", "Facebook", 0.55f),
            PerAppScrollProfile("com.android.chrome", "Chrome", 0.45f),
            PerAppScrollProfile("org.mozilla.firefox", "Firefox", 0.45f),
            PerAppScrollProfile("com.adobe.reader", "Adobe PDF Reader", 0.30f)
        )
    }
}

data class ScrollSettings(
    val continuousEnabled: Boolean = false,
    val speedFactor: Float = 0.50f,            // 0.1 .. 1.0
    val smoothAcceleration: Boolean = true,
    val direction: ScrollDirection = ScrollDirection.DOWN,
    val restrictToSelectedApps: Boolean = true,
    val allowedPackages: Set<String> = PerAppScrollProfile.defaultAllowedPackages,
    val maxAutoScrollMinutes: Int = 5,
    val pauseOnScreenOff: Boolean = true,
    val perAppProfiles: List<PerAppScrollProfile> = PerAppScrollProfile.defaults
) {
    val speedPreset: ScrollSpeedPreset
        get() = ScrollSpeedPreset.fromFactor(speedFactor)

    fun isPackageAllowed(
        packageName: String?,
        ownPackageName: String,
        homePackages: Set<String> = emptySet()
    ): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (packageName == ownPackageName) return false
        if (homePackages.contains(packageName)) return false
        // Never auto-scroll system UI, lockscreen, or settings
        if (packageName == "com.android.systemui" || packageName == "com.android.settings") return false
        return if (restrictToSelectedApps) {
            allowedPackages.contains(packageName)
        } else {
            true
        }
    }
}

data class PrioritySettings(
    val order: List<ControlMode> = listOf(ControlMode.EARPHONE, ControlMode.FINGER, ControlMode.EYE),
    val conflictGuardMs: Long = 500L,
    val showFloatingIndicator: Boolean = true,
    val hapticFeedback: Boolean = true
)

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val eye: EyeSettings = EyeSettings(),
    val hand: HandSettings = HandSettings(),
    val earphone: EarphoneSettings = EarphoneSettings(),
    val scroll: ScrollSettings = ScrollSettings(),
    val priority: PrioritySettings = PrioritySettings()
)

data class EarphoneConnectionState(
    val isConnected: Boolean = false,
    val deviceName: String = "No earphone connected",
    val connectionType: String = "Disconnected",
    val isBluetooth: Boolean = false,
    val isWired: Boolean = false,
    val mediaFocusActive: Boolean = false,
    val lastButtonLabel: String = "None",
    val lastRawKeyEvent: String = "No hardware key received yet",
    val recentRawEvents: List<String> = emptyList(),
    val lastButtonTimestampMs: Long = 0L,
    val detectedButtons: Set<EarphoneButton> = emptySet()
)

data class EyeTelemetry(
    val faceDetected: Boolean = false,
    val leftEar: Float = 0f,
    val rightEar: Float = 0f,
    val leftBlinkScore: Float = 0f,
    val rightBlinkScore: Float = 0f,
    val isLeftClosed: Boolean = false,
    val isRightClosed: Boolean = false,
    val lastGesture: EyeGesture? = null,
    val statusText: String = "Idle",
    val eyePointsLeft: List<NormalizedPoint> = emptyList(),
    val eyePointsRight: List<NormalizedPoint> = emptyList(),
    val fps: Float = 0f,
    val falseBlinksFiltered: Int = 0
)

data class HandTelemetry(
    val handDetected: Boolean = false,
    val handedness: String = "None",
    val currentGesture: HandGesture? = null,
    val matchedAction: ControlAction? = null,
    val templateSimilarity: Float = 0f,
    val confidence: Float = 0f,
    val holdProgress: Float = 0f,
    val lastGesture: HandGesture? = null,
    val statusText: String = "Idle",
    val landmarks: List<NormalizedPoint> = emptyList(),
    val fps: Float = 0f
)

data class ActionEvent(
    val timestampMs: Long = System.currentTimeMillis(),
    val source: ControlMode,
    val triggerLabel: String,
    val action: ControlAction,
    val suppressed: Boolean = false,
    val reason: String = ""
)

data class PermissionStatus(
    val accessibilityEnabled: Boolean = false,
    val cameraGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val bluetoothGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false
) {
    val allCoreGranted: Boolean
        get() = accessibilityEnabled && cameraGranted
}

data class SmartSenseUiState(
    val settings: AppSettings = AppSettings(),
    val permissions: PermissionStatus = PermissionStatus(),
    val serviceRunning: Boolean = false,
    val cameraActive: Boolean = false,
    val cameraError: String? = null,
    val inCalibrationMode: Boolean = false,
    val screenOn: Boolean = true,
    val scrollState: ScrollState = ScrollState.IDLE,
    val activePackage: String? = null,
    val activeAppName: String? = null,
    val isCurrentAppAllowed: Boolean = false,
    val activeAppSpeedFactor: Float = 0.50f,
    val earphoneState: EarphoneConnectionState = EarphoneConnectionState(),
    val eyeTelemetry: EyeTelemetry = EyeTelemetry(),
    val handTelemetry: HandTelemetry = HandTelemetry(),
    val recentEvents: List<ActionEvent> = emptyList(),
    val floatingIndicatorActive: Boolean = false
)
