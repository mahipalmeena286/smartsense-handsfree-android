package com.smartsense.handsfree.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.smartsense.handsfree.data.model.AppLanguage
import com.smartsense.handsfree.data.model.AppThemeMode
import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.ControlMode
import com.smartsense.handsfree.data.model.EarphoneButton
import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.ScrollDirection
import com.smartsense.handsfree.data.model.ScrollSpeedPreset
import com.smartsense.handsfree.data.model.ScrollState
import com.smartsense.handsfree.vision.EyeEnrollStep
import com.smartsense.handsfree.vision.HandEnrollStep
import java.util.Locale

abstract class AppStrings {
    abstract val isHindi: Boolean
    // Brand & Bottom Nav
    abstract val appSubtitle: String
    abstract val navHome: String
    abstract val navApps: String
    abstract val navCalibrate: String
    abstract val navSettings: String
    // Common
    abstract val back: String
    abstract val settings: String
    abstract val ready: String
    abstract val setup: String
    abstract val enabled: String
    abstract val disabled: String
    abstract val active: String
    abstract val inactive: String
    abstract val yes: String
    abstract val no: String
    abstract val reset: String
    abstract val restart: String
    abstract val start: String
    abstract val pause: String
    abstract val stop: String
    abstract val open: String
    abstract val fixArrow: String
    abstract val selectArrow: String
    abstract val required: String
    abstract val recommended: String
    abstract val grantedAndReady: String
    abstract val speedLabel: String
    // Dashboard
    abstract val setupRequiredTitle: String
    abstract val neededForHandsFree: String
    abstract val eyeControl: String
    abstract val earphoneControl: String
    abstract val fingerControl: String
    abstract val setupRequiredTapTrain: String
    abstract val disabledVerified: String
    abstract val camPermNeeded: String
    abstract val waitingForFace: String
    abstract val matchingEnrolledPoses: String
    abstract val eyeDetected: String
    abstract val enrollReq: String
    abstract val verifiedBadge: String
    abstract val camOk: String
    abstract val noCam: String
    abstract val btOk: String
    abstract val btReq: String
    abstract val readyNoHeadset: String
    abstract val connectedPrefix: String
    abstract val btnDetectedSuffix: String
    abstract val targetAppsCardTitle: String
    abstract val allAppsEnabledNote: String
    abstract val selectedAutoStopSuffix: String
    abstract val liveStatus: String
    abstract val cameraLabel: String
    abstract val earphoneLabel: String
    abstract val timerScrollLabel: String
    abstract val modesLabel: String
    abstract val standby: String
    abstract val activeOnDevice: String
    abstract val connected: String
    abstract val disconnected: String
    abstract val autoTimerOn: String
    abstract val timerWaiting: String
    abstract val offAiOnly: String
    abstract val noneActive: String
    abstract val speedShort: String
    abstract val stopTimerScroll: String
    abstract val aiControlActive: String
    abstract val startAiControl: String
    abstract val lastPrefix: String
    abstract val filteredTag: String
    abstract val handSuffix: String
    // Target Apps
    abstract val targetAppsTitle: String
    abstract val targetAppsSubtitle: String
    abstract val onlyWorkSelectedApps: String
    abstract val safeModeOnPrefix: String
    abstract val activeInAllAppsNote: String
    abstract val searchAppsHint: String
    abstract val tabAll: String
    abstract val tabSelected: String
    abstract val tabPopular: String
    abstract val noSelectedAppsInstalled: String
    abstract val noMatchingApps: String
    abstract val scrollSpeedPrefix: String
    // Calibrate Hub
    abstract val calibrateTitle: String
    abstract val calibrateSubtitle: String
    abstract val trainEyeTitle: String
    abstract val trainEyeDoneSub: String
    abstract val trainEyePendingSub: String
    abstract val trainHandTitle: String
    abstract val trainHandDoneSubSuffix: String
    abstract val trainHandPendingSub: String
    abstract val eyeSettingsTileTitle: String
    abstract val eyeSettingsTileCalSub: String
    abstract val eyeSettingsTileUncalSub: String
    abstract val handSettingsTileTitle: String
    abstract val handSettingsTileCalSub: String
    abstract val handSettingsTileUncalSub: String
    abstract val earphoneTesterTitle: String
    // Settings Hub
    abstract val settingsTitle: String
    abstract val languageSectionTitle: String
    abstract val languageSectionHint: String
    abstract val appearanceTitle: String
    abstract val experienceTitle: String
    abstract val floatingIndicatorTitle: String
    abstract val floatingIndicatorSub: String
    abstract val hapticFeedbackTitle: String
    abstract val hapticFeedbackSub: String
    abstract val scrollSettingsTitle: String
    abstract val scrollSettingsSub: String
    abstract val gestureCustomTitle: String
    abstract val gestureCustomSub: String
    abstract val earphoneConfigTitle: String
    abstract val earphoneConfigSub: String
    abstract val permissionsSetupTitle: String
    abstract val permissionsSetupSub: String
    abstract val privacyDataTitle: String
    abstract val privacyDataSub: String
    abstract val aboutTitle: String
    abstract val aboutSub: String
    // Enrollment
    abstract val setupHandTitle: String
    abstract val setupHandSub: String
    abstract val setupEyeTitle: String
    abstract val setupEyeSub: String
    abstract val camPermNeededEnroll: String
    abstract val grantCamera: String
    abstract val doneStartUsing: String
    abstract val complete100First: String
    abstract val enrollPrivacyNote: String
    abstract val lookClearlyAtCam: String
    // Eye & Hand Calibration
    abstract val eyeCalTitle: String
    abstract val eyeCalSub: String
    abstract val handCalTitle: String
    abstract val handCalSub: String
    abstract val fingerprintSetupTitle: String
    abstract val eyeEnrolledDesc: String
    abstract val eyeNotEnrolledDesc: String
    abstract val handEnrolledPrefix: String
    abstract val handEnrolledSuffix: String
    abstract val handNotEnrolledDesc: String
    abstract val reRecordBlinkBtn: String
    abstract val enrollBlinkBtn: String
    abstract val reRecordHandBtn: String
    abstract val enrollHandBtn: String
    abstract val liveEyeTelemetry: String
    abstract val liveHandTelemetry: String
    abstract val faceDetectedLabel: String
    abstract val handDetectedLabel: String
    abstract val noneLabel: String
    abstract val noneYetLabel: String
    abstract val lastGestureLabel: String
    abstract val activePoseLabel: String
    abstract val lastTriggeredLabel: String
    abstract val falseBlinksFiltered: String
    abstract val leftBlinkStrength: String
    abstract val rightBlinkStrength: String
    abstract val guidedEyeCalTitle: String
    abstract val startCalibration: String
    abstract val blinkSensTimingTitle: String
    abstract val antiFalseBlinkTitle: String
    abstract val blinkSensTitle: String
    abstract val minBlinkTimeTitle: String
    abstract val longClosureTitle: String
    abstract val delayBetweenGesturesTitle: String
    abstract val eyeGestureActionsTitle: String
    abstract val recognitionConfidence: String
    abstract val holdActivationProgress: String
    abstract val calibrateCurrentHand: String
    abstract val detectSensTitle: String
    abstract val detectLeftHand: String
    abstract val detectRightHand: String
    abstract val antiAccidentalHold: String
    abstract val gestureSensitivity: String
    abstract val minConfidence: String
    abstract val activationHoldDelay: String
    abstract val gestureCooldown: String
    abstract val all12HandGesturesTitle: String
    abstract val dynamicMovement: String
    abstract val staticPose: String
    abstract val camPermReqEye: String
    abstract val camPermReqHand: String
    // Earphone
    abstract val earphoneSub: String
    abstract val connDiagnosticsTitle: String
    abstract val accKeyHookLabel: String
    abstract val serviceRunningLabel: String
    abstract val btFocusLabel: String
    abstract val lastBtnClassified: String
    abstract val lastRawSignal: String
    abstract val detectedOnHardware: String
    abstract val pressHeadsetToDetect: String
    abstract val recentHardwareEvents: String
    abstract val acquireBtFocusBtn: String
    abstract val buttonDetectionTimingTitle: String
    abstract val holdBtFocusTitle: String
    abstract val holdBtFocusSub: String
    abstract val monitorVolumeKeys: String
    abstract val multiPressWindow: String
    abstract val longPressThreshold: String
    abstract val customButtonMapping: String
    abstract val fallbackControlsTitle: String
    abstract val fallbackControlsDesc: String
    abstract val hardwareLimitsTitle: String
    abstract val hardwareLimitsDesc: String
    abstract val rescanEarphonesBtn: String
    // Scroll Settings
    abstract val scrollSub: String
    abstract val optionalAutoTimerTitle: String
    abstract val optionalAutoTimerNote: String
    abstract val statusPrefix: String
    abstract val lastAppPrefix: String
    abstract val activeProfilePrefix: String
    abstract val globalSpeedDirTitle: String
    abstract val fineSpeed: String
    abstract val defaultScrollDir: String
    abstract val scrollDirPrefix: String
    abstract val smoothAccelTitle: String
    abstract val smoothAccelSub: String
    abstract val safetyControlsTitle: String
    abstract val onlyScrollSelected: String
    abstract val pauseScreenOffTitle: String
    abstract val pauseScreenOffSub: String
    abstract val autoStopTimer: String
    abstract val perAppSpeedsTitle: String
    abstract val perAppSpeedsDesc: String
    // Gesture Customization
    abstract val gestureCustomSubHeader: String
    abstract val priorityOrderTitle: String
    abstract val priorityOrderDesc: String
    abstract val conflictGuardTitle: String
    abstract val eyeGesturesTitle: String
    abstract val handFingerGesturesTitle: String
    abstract val recentEventLogTitle: String
    abstract val noEventsYet: String
    // Permissions
    abstract val permissionsTitle: String
    abstract val permissionsSub: String
    abstract val permAccTitle: String
    abstract val permAccDesc: String
    abstract val permAccBtn: String
    abstract val permCamTitle: String
    abstract val permCamDesc: String
    abstract val permCamBtn: String
    abstract val permNotifTitle: String
    abstract val permNotifDesc: String
    abstract val permNotifBtn: String
    abstract val permBtTitle: String
    abstract val permBtDesc: String
    abstract val permBtBtn: String
    abstract val permOverlayTitle: String
    abstract val permOverlayDesc: String
    abstract val permOverlayBtn: String
    abstract val permBatteryTitle: String
    abstract val permBatteryDesc: String
    abstract val permBatteryBtn: String
    abstract val refreshPermBtn: String
    // Privacy
    abstract val privacyTitle: String
    abstract val privacySub: String
    abstract val privacyGuaranteeTitle: String
    abstract val privacyHeadline: String
    abstract val privacyBullets: String
    abstract val liveSensorStatus: String
    abstract val cameraActiveLabel: String
    abstract val floatingIndicatorLabel: String
    abstract val localDataControls: String
    abstract val resetCalBtn: String
    abstract val resetAllBtn: String
    abstract val yesOnDevice: String
    abstract val noReleased: String
    abstract val visible: String
    abstract val hidden: String
    // About
    abstract val aboutHeading: String
    abstract val versionLabel: String
    abstract val packageLabel: String
    abstract val aiRuntimeLabel: String
    abstract val modelsBundledLabel: String
    abstract val archLabel: String
    abstract val threeSystemsTitle: String
    abstract val threeSystemsBody: String
    abstract val compatLimitsTitle: String
    abstract val compatLimitsBody: String

    fun controlMode(mode: ControlMode): String = if (isHindi) {
        when (mode) {
            ControlMode.EYE -> "आँख नियंत्रण (Eye)"
            ControlMode.EARPHONE -> "ईयरफोन नियंत्रण"
            ControlMode.FINGER -> "उंगली व हाथ नियंत्रण"
        }
    } else mode.label

    fun controlAction(action: ControlAction): String = if (isHindi) {
        when (action) {
            ControlAction.NONE -> "बंद (Disabled)"
            ControlAction.SCROLL_DOWN -> "नीचे स्क्रॉल"
            ControlAction.SCROLL_UP -> "ऊपर स्क्रॉल"
            ControlAction.STOP_SCROLL -> "स्क्रॉल बंद"
            ControlAction.PAUSE_RESUME_SCROLL -> "रोकें / फिर चलाएँ"
            ControlAction.PLAY_PAUSE -> "प्ले / पॉज़"
            ControlAction.NEXT -> "अगला (Next)"
            ControlAction.PREVIOUS -> "पिछला (Previous)"
            ControlAction.BACK -> "पीछे (Back)"
            ControlAction.VOLUME_UP -> "आवाज़ +"
            ControlAction.VOLUME_DOWN -> "आवाज़ -"
            ControlAction.HOME -> "होम (Home)"
            ControlAction.RECENTS -> "हाल के ऐप्स"
            ControlAction.NOTIFICATIONS -> "नोटिफिकेशन"
        }
    } else action.label

    fun eyeGesture(g: EyeGesture): String = if (isHindi) {
        when (g) {
            EyeGesture.SINGLE_BLINK -> "एक पलक झपकाना"
            EyeGesture.DOUBLE_BLINK -> "दो बार पलक झपकाना"
            EyeGesture.LONG_CLOSURE -> "आँखें देर तक बंद"
            EyeGesture.LONG_BLINK -> "लंबी पलक"
            EyeGesture.LEFT_WINK -> "बाईं आँख दबाना"
            EyeGesture.RIGHT_WINK -> "दाईं आँख दबाना"
        }
    } else g.label

    fun eyeGestureDesc(g: EyeGesture): String = if (isHindi) {
        when (g) {
            EyeGesture.SINGLE_BLINK -> "एक जानबूझकर पलक झपकाएँ"
            EyeGesture.DOUBLE_BLINK -> "दो बार जानबूझकर पलक झपकाएँ"
            EyeGesture.LONG_CLOSURE -> "दोनों आँखें थोड़ी देर बंद रखें"
            EyeGesture.LONG_BLINK -> "कस्टमाइज़ेबल लंबी पलक"
            EyeGesture.LEFT_WINK -> "सिर्फ बाईं आँख बंद करें"
            EyeGesture.RIGHT_WINK -> "सिर्फ दाईं आँख बंद करें"
        }
    } else g.description

    fun handGesture(g: HandGesture): String = if (isHindi) {
        when (g) {
            HandGesture.INDEX_UP -> "उंगली ऊपर"
            HandGesture.INDEX_DOWN -> "उंगली नीचे"
            HandGesture.TWO_FINGERS_UP -> "दो उंगलियाँ ऊपर"
            HandGesture.TWO_FINGERS_SIDEWAYS -> "दो उंगलियाँ साइड में"
            HandGesture.OPEN_PALM -> "खुली हथेली"
            HandGesture.CLOSED_FIST -> "बंद मुट्ठी"
            HandGesture.THUMB_UP -> "अंगूठा ऊपर"
            HandGesture.THUMB_DOWN -> "अंगूठा नीचे"
            HandGesture.SWIPE_UP -> "उंगली ऊपर घुमाएँ"
            HandGesture.SWIPE_DOWN -> "उंगली नीचे घुमाएँ"
            HandGesture.SWIPE_LEFT -> "उंगली बाएँ घुमाएँ"
            HandGesture.SWIPE_RIGHT -> "उंगली दाएँ घुमाएँ"
        }
    } else g.label

    fun earphoneButton(b: EarphoneButton): String = if (isHindi) {
        when (b) {
            EarphoneButton.SINGLE_PRESS -> "एक बार दबाएँ"
            EarphoneButton.DOUBLE_PRESS -> "दो बार दबाएँ"
            EarphoneButton.TRIPLE_PRESS -> "तीन बार दबाएँ"
            EarphoneButton.LONG_PRESS -> "देर तक दबाएँ"
            EarphoneButton.VOLUME_UP -> "आवाज़ +"
            EarphoneButton.VOLUME_DOWN -> "आवाज़ -"
        }
    } else b.label

    fun earphoneNote(b: EarphoneButton): String = if (isHindi) {
        when (b) {
            EarphoneButton.SINGLE_PRESS -> "वायर्ड व ब्लूटूथ दोनों पर चलता है"
            EarphoneButton.DOUBLE_PRESS -> "हेडसेट व फोन मॉडल पर निर्भर"
            EarphoneButton.TRIPLE_PRESS -> "कुछ TWS ईयरबड्स इसे खुद रोक लेते हैं"
            EarphoneButton.LONG_PRESS -> "अक्सर वॉइस असिस्टेंट के लिए रिज़र्व होता है"
            EarphoneButton.VOLUME_UP -> "सिस्टम वॉल्यूम बटन"
            EarphoneButton.VOLUME_DOWN -> "सिस्टम वॉल्यूम बटन"
        }
    } else b.hardwareNote

    fun scrollPreset(p: ScrollSpeedPreset): String = if (isHindi) {
        when (p) {
            ScrollSpeedPreset.VERY_SLOW -> "बहुत धीमी"
            ScrollSpeedPreset.SLOW -> "धीमी"
            ScrollSpeedPreset.MEDIUM -> "मध्यम"
            ScrollSpeedPreset.FAST -> "तेज़"
            ScrollSpeedPreset.VERY_FAST -> "बहुत तेज़"
        }
    } else p.label

    fun scrollDirection(d: ScrollDirection): String = if (isHindi) {
        when (d) {
            ScrollDirection.DOWN -> "नीचे"
            ScrollDirection.UP -> "ऊपर"
        }
    } else d.label

    fun themeMode(m: AppThemeMode): String = if (isHindi) {
        when (m) {
            AppThemeMode.DARK -> "डार्क"
            AppThemeMode.LIGHT -> "लाइट"
            AppThemeMode.SYSTEM -> "सिस्टम"
        }
    } else m.label

    fun scrollState(st: ScrollState): String = if (isHindi) {
        when (st) {
            ScrollState.IDLE -> "तैयार"
            ScrollState.WAITING_FOR_APP -> "ऐप का इंतज़ार"
            ScrollState.SCROLLING -> "स्क्रॉल हो रहा है"
            ScrollState.PAUSED -> "रुका हुआ"
            ScrollState.STOPPED -> "बंद"
        }
    } else st.label

    fun handEnrollTitle(step: HandEnrollStep): String = if (isHindi) {
        when (step) {
            HandEnrollStep.SCROLL_DOWN -> "चरण 1/4: नीचे स्क्रॉल (Scroll Down)"
            HandEnrollStep.SCROLL_UP -> "चरण 2/4: ऊपर स्क्रॉल (Scroll Up)"
            HandEnrollStep.STOP_SCROLL -> "चरण 3/4: रोकें / बंद करें (Stop)"
            HandEnrollStep.VERIFY -> "चरण 4/4: Scroll Down की पुष्टि करें"
            HandEnrollStep.DONE -> "सेव और वेरिफाई हो गया! ✓"
        }
    } else step.title

    fun handEnrollInstruction(step: HandEnrollStep): String = if (isHindi) {
        when (step) {
            HandEnrollStep.SCROLL_DOWN -> "नीचे स्क्रॉल के लिए जो हाथ/उंगली का पोज़ रखना है उसे कैमरे के सामने स्थिर रखें।"
            HandEnrollStep.SCROLL_UP -> "ऊपर स्क्रॉल के लिए एक अलग पोज़ कैमरे के सामने स्थिर रखें।"
            HandEnrollStep.STOP_SCROLL -> "रोकने (Stop/Pause) के लिए अलग पोज़ (जैसे खुली हथेली) दिखाएँ।"
            HandEnrollStep.VERIFY -> "पक्का करने के लिए अपना वही SCROLL DOWN पोज़ फिर से दिखाएँ!"
            HandEnrollStep.DONE -> "शानदार! SmartSense ने आपके पोज़ याद कर लिए हैं। अब Finger Control अनलॉक है।"
        }
    } else step.instruction

    fun eyeEnrollTitle(step: EyeEnrollStep): String = if (isHindi) {
        when (step) {
            EyeEnrollStep.OPEN_NEUTRAL -> "चरण 1/4: खुली आँखें"
            EyeEnrollStep.SINGLE_BLINK -> "चरण 2/4: Scroll Down पलक"
            EyeEnrollStep.DOUBLE_BLINK -> "चरण 3/4: डबल पलक (Double Blink)"
            EyeEnrollStep.VERIFY -> "चरण 4/4: वेरिफाई व अनलॉक"
            EyeEnrollStep.DONE -> "सेव और वेरिफाई हो गया! ✓"
        }
    } else step.title

    fun eyeEnrollInstruction(step: EyeEnrollStep): String = if (isHindi) {
        when (step) {
            EyeEnrollStep.OPEN_NEUTRAL -> "दोनों आँखें सामान्य और खुली रखकर सीधे स्क्रीन की तरफ देखें।"
            EyeEnrollStep.SINGLE_BLINK -> "जानबूझकर 3 बार पलक झपकाएँ (लगभग 0.3 सेकंड बंद रखें)।"
            EyeEnrollStep.DOUBLE_BLINK -> "2 बार साफ डबल ब्लिंक (बंद-खोलें-बंद-खोलें) करें।"
            EyeEnrollStep.VERIFY -> "पक्का करने के लिए अब 1 बार जानबूझकर Scroll Down पलक झपकाएँ!"
            EyeEnrollStep.DONE -> "शानदार! Eye Control ने आपकी पलक पहचान ली है और अब यह अनलॉक है।"
        }
    } else step.instruction
}

object EnglishStrings : AppStrings() {
    override val isHindi = false
    override val appSubtitle = "AI Hands-Free Control"
    override val navHome = "Home"
    override val navApps = "Apps"
    override val navCalibrate = "Calibrate"
    override val navSettings = "Settings"
    override val back = "Back"
    override val settings = "Settings"
    override val ready = "READY"
    override val setup = "SETUP"
    override val enabled = "Enabled"
    override val disabled = "Disabled"
    override val active = "Active"
    override val inactive = "Inactive"
    override val yes = "Yes"
    override val no = "No"
    override val reset = "Reset"
    override val restart = "Restart"
    override val start = "Start"
    override val pause = "Pause"
    override val stop = "Stop"
    override val open = "Open"
    override val fixArrow = "Fix →"
    override val selectArrow = "Select →"
    override val required = "Required"
    override val recommended = "Recommended"
    override val grantedAndReady = "Granted & ready"
    override val speedLabel = "Speed"
    override val setupRequiredTitle = "Setup Required"
    override val neededForHandsFree = "needed for hands-free control."
    override val eyeControl = "Eye Control"
    override val earphoneControl = "Earphone Control"
    override val fingerControl = "Finger Control"
    override val setupRequiredTapTrain = "Setup required — tap switch to train"
    override val disabledVerified = "Disabled (Verified ✓)"
    override val camPermNeeded = "Camera permission needed"
    override val waitingForFace = "Waiting for face..."
    override val matchingEnrolledPoses = "Matching enrolled poses..."
    override val eyeDetected = "Eye Detected"
    override val enrollReq = "Enroll Req"
    override val verifiedBadge = "Verified ✓"
    override val camOk = "Cam OK"
    override val noCam = "No Cam"
    override val btOk = "BT OK"
    override val btReq = "BT Req"
    override val readyNoHeadset = "Ready (no headset)"
    override val connectedPrefix = "Connected: "
    override val btnDetectedSuffix = "btn detected"
    override val targetAppsCardTitle = "Target Apps (YouTube, Instagram...)"
    override val allAppsEnabledNote = "All apps enabled (except SmartSense & Lockscreen)"
    override val selectedAutoStopSuffix = "selected • Auto-stops in other apps"
    override val liveStatus = "Live Status"
    override val cameraLabel = "Camera:"
    override val earphoneLabel = "Earphone:"
    override val timerScrollLabel = "Timer Scroll:"
    override val modesLabel = "Modes:"
    override val standby = "Standby"
    override val activeOnDevice = "Active (On-Device)"
    override val connected = "Connected"
    override val disconnected = "Disconnected"
    override val autoTimerOn = "AUTO TIMER ON"
    override val timerWaiting = "Timer Waiting"
    override val offAiOnly = "Off (AI Only)"
    override val noneActive = "None active"
    override val speedShort = "Speed"
    override val stopTimerScroll = "Stop Timer Scroll"
    override val aiControlActive = "AI Control Active"
    override val startAiControl = "Start AI Control"
    override val lastPrefix = "Last:"
    override val filteredTag = "(filtered)"
    override val handSuffix = "Hand"
    override val targetAppsTitle = "Target Apps"
    override val targetAppsSubtitle = "Choose exactly which apps SmartSense can scroll (Instagram, YouTube, Chrome, etc.)."
    override val onlyWorkSelectedApps = "Only Work in Selected Apps"
    override val safeModeOnPrefix = "Safe mode ON:"
    override val activeInAllAppsNote = "Active in all apps except SmartSense, Settings & Lockscreen."
    override val searchAppsHint = "Search installed apps..."
    override val tabAll = "All"
    override val tabSelected = "Selected"
    override val tabPopular = "Popular"
    override val noSelectedAppsInstalled = "No selected apps installed. Switch to 'All' to pick apps."
    override val noMatchingApps = "No matching apps found."
    override val scrollSpeedPrefix = "Scroll speed:"
    override val calibrateTitle = "Calibrate & Train"
    override val calibrateSubtitle = "Train your exact eye blinks & hand poses (fingerprint-style) before enabling control."
    override val trainEyeTitle = "Train Eye Blink (Required)"
    override val trainEyeDoneSub = "Verified ✓ • Tap to re-record your blink"
    override val trainEyePendingSub = "Not enrolled • Complete 4-step scan to unlock"
    override val trainHandTitle = "Train Hand Poses (Required)"
    override val trainHandDoneSubSuffix = "poses remembered"
    override val trainHandPendingSub = "Not enrolled • Complete 4-step scan to unlock"
    override val eyeSettingsTileTitle = "Eye Sensitivity & Settings"
    override val eyeSettingsTileCalSub = "Calibrated • EAR baseline saved"
    override val eyeSettingsTileUncalSub = "Fine-tune blink sensitivity & mappings"
    override val handSettingsTileTitle = "Hand Gesture Settings"
    override val handSettingsTileCalSub = "Calibrated • Template + 12 gestures"
    override val handSettingsTileUncalSub = "Inspect skeleton & gesture thresholds"
    override val earphoneTesterTitle = "Earphone Button Tester"
    override val settingsTitle = "Settings"
    override val languageSectionTitle = "Language / भाषा"
    override val languageSectionHint = "Choose app language (changes instantly)"
    override val appearanceTitle = "Appearance"
    override val experienceTitle = "Experience"
    override val floatingIndicatorTitle = "Floating Status Indicator"
    override val floatingIndicatorSub = "Show compact pill with Pause & Stop buttons over other apps"
    override val hapticFeedbackTitle = "Haptic Feedback"
    override val hapticFeedbackSub = "Subtle vibration when a gesture triggers an action"
    override val scrollSettingsTitle = "Scroll Settings"
    override val scrollSettingsSub = "Speed presets, safety timer & screen-off pause"
    override val gestureCustomTitle = "Gesture Customization"
    override val gestureCustomSub = "Priority order, conflict guard & remapping"
    override val earphoneConfigTitle = "Earphone Configuration"
    override val earphoneConfigSub = "Headset detection & custom button mapping"
    override val permissionsSetupTitle = "Permissions Setup"
    override val permissionsSetupSub = "Accessibility, Camera, Bluetooth & Battery"
    override val privacyDataTitle = "Privacy & Data"
    override val privacyDataSub = "100% on-device processing controls"
    override val aboutTitle = "About SmartSense"
    override val aboutSub = "Version, AI architecture & limitations"
    override val setupHandTitle = "Setup Hand Control"
    override val setupHandSub = "Fingerprint-Style Gesture Training"
    override val setupEyeTitle = "Setup Eye Control"
    override val setupEyeSub = "Fingerprint-Style Blink Training"
    override val camPermNeededEnroll = "Camera permission needed to enroll"
    override val grantCamera = "Grant Camera"
    override val doneStartUsing = "Done — Start Using ✓"
    override val complete100First = "Complete 100% First"
    override val enrollPrivacyNote = "100% On-Device: Only compact numeric landmark vectors are remembered. NO video or photos are saved or uploaded."
    override val lookClearlyAtCam = "Look clearly at the front camera (good light)"
    override val eyeCalTitle = "Eye Calibration"
    override val eyeCalSub = "MediaPipe Face Landmarker • 100% On-Device"
    override val handCalTitle = "Hand Gesture Calibration"
    override val handCalSub = "MediaPipe Hand Landmarker • 21 Landmarks"
    override val fingerprintSetupTitle = "Fingerprint-Style Setup"
    override val eyeEnrolledDesc = "Verified ✓ — SmartSense remembers your personalized blink timing & thresholds."
    override val eyeNotEnrolledDesc = "Required before Eye Control can turn ON. Complete the 4-step camera scan to record & verify your blink."
    override val handEnrolledPrefix = "Verified ✓ — "
    override val handEnrolledSuffix = " custom hand pose templates remembered on-device."
    override val handNotEnrolledDesc = "Required before Finger Control can turn ON. Complete the 4-step scan to record & verify your exact poses."
    override val reRecordBlinkBtn = "Re-Record Blink Profile"
    override val enrollBlinkBtn = "Enroll / Train Blink Now"
    override val reRecordHandBtn = "Re-Record Hand Poses"
    override val enrollHandBtn = "Enroll / Train Hand Poses Now"
    override val liveEyeTelemetry = "Live Eye Telemetry"
    override val liveHandTelemetry = "Live Hand Telemetry"
    override val faceDetectedLabel = "Face Detected"
    override val handDetectedLabel = "Hand Detected"
    override val noneLabel = "None"
    override val noneYetLabel = "None yet"
    override val lastGestureLabel = "Last Gesture"
    override val activePoseLabel = "Active Pose"
    override val lastTriggeredLabel = "Last Triggered"
    override val falseBlinksFiltered = "Natural Blinks Filtered"
    override val leftBlinkStrength = "Left Blink Strength"
    override val rightBlinkStrength = "Right Blink Strength"
    override val guidedEyeCalTitle = "Guided Eye Calibration"
    override val startCalibration = "Start Calibration"
    override val blinkSensTimingTitle = "Blink Sensitivity & Timing"
    override val antiFalseBlinkTitle = "Anti-False-Blink Filter"
    override val blinkSensTitle = "Blink Sensitivity"
    override val minBlinkTimeTitle = "Min Intentional Blink Time"
    override val longClosureTitle = "Long Closure (Pause/Resume)"
    override val delayBetweenGesturesTitle = "Delay Between Gestures"
    override val eyeGestureActionsTitle = "Eye Gesture Actions"
    override val recognitionConfidence = "Recognition Confidence:"
    override val holdActivationProgress = "Hold Activation Progress"
    override val calibrateCurrentHand = "Calibrate Current Hand"
    override val detectSensTitle = "Detection & Sensitivity"
    override val detectLeftHand = "Detect Left Hand"
    override val detectRightHand = "Detect Right Hand"
    override val antiAccidentalHold = "Anti-Accidental Hold Delay"
    override val gestureSensitivity = "Gesture Sensitivity"
    override val minConfidence = "Minimum Confidence"
    override val activationHoldDelay = "Activation Hold Delay"
    override val gestureCooldown = "Gesture Cooldown"
    override val all12HandGesturesTitle = "All 12 Hand Gestures"
    override val dynamicMovement = "Dynamic finger movement"
    override val staticPose = "Static hand pose"
    override val camPermReqEye = "Front camera permission is required for live eye tracking & calibration."
    override val camPermReqHand = "Front camera permission is required for live hand gesture tracking."
    override val earphoneSub = "Wired, USB-C, Bluetooth & TWS MediaSession"
    override val connDiagnosticsTitle = "Connection & Live Signal Diagnostics"
    override val accKeyHookLabel = "Accessibility Key Hook"
    override val serviceRunningLabel = "Service Running"
    override val btFocusLabel = "BT Button Focus"
    override val lastBtnClassified = "Last Button Classified"
    override val lastRawSignal = "Last Raw Hardware Signal"
    override val detectedOnHardware = "Detected On This Hardware"
    override val pressHeadsetToDetect = "Press headset buttons to detect"
    override val recentHardwareEvents = "Recent Hardware Events:"
    override val acquireBtFocusBtn = "Acquire Bluetooth Button Focus"
    override val buttonDetectionTimingTitle = "Button Detection & Timing"
    override val holdBtFocusTitle = "Hold Bluetooth Button Focus"
    override val holdBtFocusSub = "Keeps MediaSession active so TWS earbuds route taps here"
    override val monitorVolumeKeys = "Monitor Volume + / - Keys"
    override val multiPressWindow = "Multi-Press Window (Double/Triple)"
    override val longPressThreshold = "Long-Press Threshold"
    override val customButtonMapping = "Custom Button Mapping"
    override val fallbackControlsTitle = "Fallback Controls (Direct Trigger)"
    override val fallbackControlsDesc = "If your earphone firmware blocks double, triple, or long presses, trigger any mapped action directly here or test your mapping:"
    override val hardwareLimitsTitle = "Hardware & Android Limitations"
    override val hardwareLimitsDesc = "Android and earphone manufacturers (especially TWS earbuds) may reserve triple-press or long-press for voice assistants, ANC switching, or vendor apps. When another media app holds audio focus, Android may route media buttons to that app instead. Buttons actually received from your headset appear with a checkmark above."
    override val rescanEarphonesBtn = "Re-Scan Connected Earphones"
    override val scrollSub = "Smart Scrolling Engine & Per-App Speeds"
    override val optionalAutoTimerTitle = "Optional Auto-Scroll Timer (No Camera)"
    override val optionalAutoTimerNote = "Note: This runs a timer that scrolls automatically regardless of the camera. Keep OFF if you want Eye/Hand/Earphone-only scrolling."
    override val statusPrefix = "Status:"
    override val lastAppPrefix = "Last app:"
    override val activeProfilePrefix = "Active speed profile:"
    override val globalSpeedDirTitle = "Global Speed & Direction"
    override val fineSpeed = "Fine Speed"
    override val defaultScrollDir = "Default Scroll Direction"
    override val scrollDirPrefix = "Scroll"
    override val smoothAccelTitle = "Smooth Acceleration Ramp"
    override val smoothAccelSub = "Gently ramps up speed when starting continuous scrolling"
    override val safetyControlsTitle = "Safety Controls (Prevent Runaway Scroll)"
    override val onlyScrollSelected = "Only Scroll Selected Apps"
    override val pauseScreenOffTitle = "Pause When Screen Turns Off"
    override val pauseScreenOffSub = "Stops scrolling immediately when you lock your phone"
    override val autoStopTimer = "Auto-Stop Safety Timer"
    override val perAppSpeedsTitle = "Per-App Scrolling Speeds"
    override val perAppSpeedsDesc = "Detected via AccessibilityService when you switch apps so PDFs scroll gently while feeds scroll smoothly."
    override val gestureCustomSubHeader = "Priority Arbitration & Action Mapping"
    override val priorityOrderTitle = "Multi-Mode Priority Order"
    override val priorityOrderDesc = "When multiple control systems trigger at the same time, higher-priority modes win to prevent conflicting commands."
    override val conflictGuardTitle = "Cross-Mode Conflict Guard"
    override val eyeGesturesTitle = "Eye Gestures"
    override val handFingerGesturesTitle = "Hand & Finger Gestures"
    override val recentEventLogTitle = "Recent Multi-Mode Event Log"
    override val noEventsYet = "No gestures or button events triggered yet."
    override val permissionsTitle = "Permissions"
    override val permissionsSub = "System access required for hands-free control"
    override val permAccTitle = "Accessibility Service"
    override val permAccDesc = "Performs smooth scrolling and global navigation (Back, Home, Recents) in compatible apps."
    override val permAccBtn = "Open Accessibility Settings"
    override val permCamTitle = "Camera Permission"
    override val permCamDesc = "Used exclusively on-device by MediaPipe for real-time eye blink and hand gesture detection."
    override val permCamBtn = "Allow Camera"
    override val permNotifTitle = "Notifications (Android 13+)"
    override val permNotifDesc = "Displays the persistent SmartSense active service status with quick Pause and Stop buttons."
    override val permNotifBtn = "Allow Notifications"
    override val permBtTitle = "Bluetooth Connect (Android 12+)"
    override val permBtDesc = "Detects connected Bluetooth earphones and TWS earbuds for hardware status display."
    override val permBtBtn = "Allow Bluetooth"
    override val permOverlayTitle = "Display Over Other Apps"
    override val permOverlayDesc = "Shows the small floating eye/hand tracking status indicator while using other apps."
    override val permOverlayBtn = "Grant Overlay Permission"
    override val permBatteryTitle = "Battery Optimization Guidance"
    override val permBatteryDesc = "Excluding SmartSense from aggressive battery killing improves background stability for eye tracking & scrolling."
    override val permBatteryBtn = "Open Battery Exemption"
    override val refreshPermBtn = "Refresh Permission Status"
    override val privacyTitle = "Privacy"
    override val privacySub = "100% On-Device Computer Vision"
    override val privacyGuaranteeTitle = "On-Device Privacy Guarantee"
    override val privacyHeadline = "Your camera never leaves your phone."
    override val privacyBullets = "• Camera frames are analyzed in memory using bundled MediaPipe Face & Hand Landmarker models.\n" +
        "• SmartSense does NOT request INTERNET permission for inference and uploads zero video or photos.\n" +
        "• Facial images and biometric photos are never written to disk.\n" +
        "• Android cloud backup is disabled so local settings stay on your device.\n" +
        "• Camera processing stops completely whenever Eye Control and Finger Control are turned off."
    override val liveSensorStatus = "Live Sensor Status"
    override val cameraActiveLabel = "Camera Active"
    override val floatingIndicatorLabel = "Floating Indicator"
    override val localDataControls = "Local Data Controls"
    override val resetCalBtn = "Reset Eye & Hand Calibration"
    override val resetAllBtn = "Reset All Local Settings"
    override val yesOnDevice = "Yes (on-device)"
    override val noReleased = "No (released)"
    override val visible = "Visible"
    override val hidden = "Hidden"
    override val aboutHeading = "About SmartSense"
    override val versionLabel = "Version"
    override val packageLabel = "Package"
    override val aiRuntimeLabel = "AI Runtime"
    override val modelsBundledLabel = "Models Bundled"
    override val archLabel = "Architecture"
    override val threeSystemsTitle = "Three Independent Control Systems"
    override val threeSystemsBody = "1. Eye & Eyelid Gesture Control — Real-time Face Landmarker fusing eye blendshapes and Eye Aspect Ratio (EAR) with anti-false-blink filtering.\n\n" +
        "2. Earphone & Headphone Control — MediaSession & AudioDeviceCallback supporting wired, USB-C, Bluetooth, and compatible TWS media buttons.\n\n" +
        "3. AI Finger & Hand Gesture Control — Real-time 21-point Hand Landmarker supporting 8 static poses and 4 dynamic directional swipes."
    override val compatLimitsTitle = "Compatibility & Limitations"
    override val compatLimitsBody = "• Compatible with standard scrollable Android apps (YouTube, Instagram, Facebook, Chrome, Firefox, PDF readers) when AccessibilityService is enabled.\n" +
        "• Some secure apps (e.g. banking/DRM screens) block accessibility gestures for security.\n" +
        "• Certain Bluetooth/TWS earbuds intercept triple-press, long-press, or volume keys in firmware.\n" +
        "• Low lighting, thick glare on glasses, or extreme camera angles can reduce AI landmark confidence."
}

object HindiStrings : AppStrings() {
    override val isHindi = true
    override val appSubtitle = "AI हैंड्स-फ्री कंट्रोल"
    override val navHome = "होम"
    override val navApps = "ऐप्स"
    override val navCalibrate = "ट्रेनिंग"
    override val navSettings = "सेटिंग्स"
    override val back = "पीछे"
    override val settings = "सेटिंग्स"
    override val ready = "तैयार"
    override val setup = "सेटअप"
    override val enabled = "चालू"
    override val disabled = "बंद"
    override val active = "सक्रिय"
    override val inactive = "बंद"
    override val yes = "हाँ"
    override val no = "नहीं"
    override val reset = "रीसेट"
    override val restart = "फिर से शुरू"
    override val start = "शुरू"
    override val pause = "रोकें"
    override val stop = "बंद करें"
    override val open = "खोलें"
    override val fixArrow = "ठीक करें →"
    override val selectArrow = "चुनें →"
    override val required = "ज़रूरी"
    override val recommended = "सुझाया गया"
    override val grantedAndReady = "अनुमति चालू है"
    override val speedLabel = "गति"
    override val setupRequiredTitle = "सेटअप ज़रूरी है"
    override val neededForHandsFree = "की अनुमति ज़रूरी है।"
    override val eyeControl = "आँख नियंत्रण (Eye)"
    override val earphoneControl = "ईयरफोन नियंत्रण"
    override val fingerControl = "उंगली व हाथ नियंत्रण"
    override val setupRequiredTapTrain = "सेटअप बाकी है — ट्रेन करने के लिए स्विच दबाएँ"
    override val disabledVerified = "बंद (वेरिफाइड ✓)"
    override val camPermNeeded = "कैमरा अनुमति ज़रूरी है"
    override val waitingForFace = "चेहरे का इंतज़ार..."
    override val matchingEnrolledPoses = "सेव किए गए पोज़ खोज रहा है..."
    override val eyeDetected = "आँखें मिलीं"
    override val enrollReq = "ट्रेनिंग बाकी"
    override val verifiedBadge = "वेरिफाइड ✓"
    override val camOk = "कैमरा OK"
    override val noCam = "कैमरा बंद"
    override val btOk = "BT OK"
    override val btReq = "BT अनुमति"
    override val readyNoHeadset = "तैयार (हेडसेट नहीं जुड़ा)"
    override val connectedPrefix = "जुड़ा है: "
    override val btnDetectedSuffix = "बटन मिला"
    override val targetAppsCardTitle = "टारगेट ऐप्स (YouTube, Instagram...)"
    override val allAppsEnabledNote = "सभी ऐप्स चालू (SmartSense और लॉकस्क्रीन को छोड़कर)"
    override val selectedAutoStopSuffix = "चुने गए • बाकी ऐप्स में अपने-आप बंद"
    override val liveStatus = "लाइव स्थिति"
    override val cameraLabel = "कैमरा:"
    override val earphoneLabel = "ईयरफोन:"
    override val timerScrollLabel = "टाइमर स्क्रॉल:"
    override val modesLabel = "मोड:"
    override val standby = "स्टैंडबाय"
    override val activeOnDevice = "सक्रिय (फोन पर)"
    override val connected = "जुड़ा है"
    override val disconnected = "कटा हुआ"
    override val autoTimerOn = "ऑटो टाइमर चालू"
    override val timerWaiting = "टाइमर इंतज़ार में"
    override val offAiOnly = "बंद (सिर्फ AI)"
    override val noneActive = "कोई सक्रिय नहीं"
    override val speedShort = "गति"
    override val stopTimerScroll = "टाइमर बंद करें"
    override val aiControlActive = "AI कंट्रोल चालू है"
    override val startAiControl = "AI कंट्रोल शुरू करें"
    override val lastPrefix = "आखिरी:"
    override val filteredTag = "(रोका गया)"
    override val handSuffix = "हाथ"
    override val targetAppsTitle = "टारगेट ऐप्स"
    override val targetAppsSubtitle = "चुनें कि SmartSense किन ऐप्स में काम करे (Instagram, YouTube, Chrome आदि)।"
    override val onlyWorkSelectedApps = "सिर्फ चुने गए ऐप्स में काम करे"
    override val safeModeOnPrefix = "सेफ मोड चालू:"
    override val activeInAllAppsNote = "SmartSense, सेटिंग्स व लॉकस्क्रीन छोड़कर सभी ऐप्स में सक्रिय।"
    override val searchAppsHint = "इंस्टॉल किए गए ऐप खोजें..."
    override val tabAll = "सभी"
    override val tabSelected = "चुने हुए"
    override val tabPopular = "लोकप्रिय"
    override val noSelectedAppsInstalled = "कोई चुना हुआ ऐप इंस्टॉल नहीं है। 'सभी' से चुनें।"
    override val noMatchingApps = "कोई मिलता-जुलता ऐप नहीं मिला।"
    override val scrollSpeedPrefix = "स्क्रॉल गति:"
    override val calibrateTitle = "कैलिब्रेट और ट्रेनिंग"
    override val calibrateSubtitle = "कंट्रोल चालू करने से पहले फिंगरप्रिंट की तरह अपनी पलक और हाथ के पोज़ सेट करें।"
    override val trainEyeTitle = "आँख की पलक ट्रेन करें (ज़रूरी)"
    override val trainEyeDoneSub = "वेरिफाइड ✓ • दोबारा रिकॉर्ड करने के लिए टैप करें"
    override val trainEyePendingSub = "सेटअप बाकी • अनलॉक के लिए 4-स्टेप स्कैन पूरा करें"
    override val trainHandTitle = "हाथ के पोज़ ट्रेन करें (ज़रूरी)"
    override val trainHandDoneSubSuffix = "पोज़ याद किए गए"
    override val trainHandPendingSub = "सेटअप बाकी • अनलॉक के लिए 4-स्टेप स्कैन पूरा करें"
    override val eyeSettingsTileTitle = "आँख संवेदनशीलता व सेटिंग्स"
    override val eyeSettingsTileCalSub = "कैलिब्रेटेड • EAR बेसलाइन सेव है"
    override val eyeSettingsTileUncalSub = "पलक टाइमिंग और एक्शन बदलें"
    override val handSettingsTileTitle = "हाथ जेस्चर सेटिंग्स"
    override val handSettingsTileCalSub = "कैलिब्रेटेड • टेम्पलेट + 12 जेस्चर"
    override val handSettingsTileUncalSub = "स्केलेटन और संवेदनशीलता जाँचें"
    override val earphoneTesterTitle = "ईयरफोन बटन टेस्टर"
    override val settingsTitle = "सेटिंग्स"
    override val languageSectionTitle = "भाषा / Language"
    override val languageSectionHint = "ऐप की भाषा चुनें (तुरंत बदल जाएगी)"
    override val appearanceTitle = "दिखावट (Theme)"
    override val experienceTitle = "अनुभव"
    override val floatingIndicatorTitle = "फ्लोटिंग स्टेटस इंडिकेटर"
    override val floatingIndicatorSub = "दूसरे ऐप्स के ऊपर पॉज़ व स्टॉप बटन वाला छोटा बार दिखाएँ"
    override val hapticFeedbackTitle = "वाइब्रेशन फीडबैक"
    override val hapticFeedbackSub = "जेस्चर काम करने पर हल्का वाइब्रेशन"
    override val scrollSettingsTitle = "स्क्रॉल सेटिंग्स"
    override val scrollSettingsSub = "गति प्रीसेट, सेफ्टी टाइमर व स्क्रीन-ऑफ पॉज़"
    override val gestureCustomTitle = "जेस्चर कस्टमाइज़ेशन"
    override val gestureCustomSub = "प्राथमिकता क्रम और एक्शन बदलना"
    override val earphoneConfigTitle = "ईयरफोन कॉन्फ़िगरेशन"
    override val earphoneConfigSub = "हेडसेट पहचान व बटन मैपिंग"
    override val permissionsSetupTitle = "अनुमतियाँ (Permissions)"
    override val permissionsSetupSub = "एक्सेसिबिलिटी, कैमरा, ब्लूटूथ व बैटरी"
    override val privacyDataTitle = "प्राइवेसी और डेटा"
    override val privacyDataSub = "100% फोन के अंदर सुरक्षित प्रोसेसिंग"
    override val aboutTitle = "SmartSense के बारे में"
    override val aboutSub = "वर्ज़न, AI तकनीक और सीमाएँ"
    override val setupHandTitle = "हैंड कंट्रोल सेटअप"
    override val setupHandSub = "फिंगरप्रिंट-स्टाइल जेस्चर ट्रेनिंग"
    override val setupEyeTitle = "आई कंट्रोल सेटअप"
    override val setupEyeSub = "फिंगरप्रिंट-स्टाइल पलक ट्रेनिंग"
    override val camPermNeededEnroll = "ट्रेनिंग के लिए कैमरा अनुमति ज़रूरी है"
    override val grantCamera = "कैमरा अनुमति दें"
    override val doneStartUsing = "पूरा हुआ — इस्तेमाल शुरू करें ✓"
    override val complete100First = "पहले 100% पूरा करें"
    override val enrollPrivacyNote = "100% फोन के अंदर: सिर्फ छोटे नंबर वेक्टर याद रखे जाते हैं। कोई फोटो या वीडियो सेव या अपलोड नहीं होता।"
    override val lookClearlyAtCam = "अच्छी रोशनी में फ्रंट कैमरे की तरफ साफ देखें"
    override val eyeCalTitle = "आई कैलिब्रेशन"
    override val eyeCalSub = "MediaPipe Face Landmarker • 100% ऑन-डिवाइस"
    override val handCalTitle = "हैंड जेस्चर कैलिब्रेशन"
    override val handCalSub = "MediaPipe Hand Landmarker • 21 पॉइंट्स"
    override val fingerprintSetupTitle = "फिंगरप्रिंट-स्टाइल सेटअप"
    override val eyeEnrolledDesc = "वेरिफाइड ✓ — SmartSense आपकी व्यक्तिगत पलक टाइमिंग और थ्रेशोल्ड याद रखता है।"
    override val eyeNotEnrolledDesc = "Eye Control चालू करने से पहले ज़रूरी। अपनी पलक रिकॉर्ड व वेरिफाई करने के लिए 4-स्टेप स्कैन पूरा करें।"
    override val handEnrolledPrefix = "वेरिफाइड ✓ — "
    override val handEnrolledSuffix = " कस्टम हाथ पोज़ फोन में याद हैं।"
    override val handNotEnrolledDesc = "Finger Control चालू करने से पहले ज़रूरी। अपने पोज़ रिकॉर्ड व वेरिफाई करने के लिए 4-स्टेप स्कैन पूरा करें।"
    override val reRecordBlinkBtn = "पलक प्रोफाइल दोबारा रिकॉर्ड करें"
    override val enrollBlinkBtn = "अभी पलक ट्रेन करें"
    override val reRecordHandBtn = "हाथ के पोज़ दोबारा रिकॉर्ड करें"
    override val enrollHandBtn = "अभी हाथ के पोज़ ट्रेन करें"
    override val liveEyeTelemetry = "लाइव आँख जानकारी"
    override val liveHandTelemetry = "लाइव हाथ जानकारी"
    override val faceDetectedLabel = "चेहरा मिला"
    override val handDetectedLabel = "हाथ मिला"
    override val noneLabel = "कोई नहीं"
    override val noneYetLabel = "अभी तक नहीं"
    override val lastGestureLabel = "आखिरी जेस्चर"
    override val activePoseLabel = "सक्रिय पोज़"
    override val lastTriggeredLabel = "आखिरी ट्रिगर"
    override val falseBlinksFiltered = "सामान्य पलकें रोकी गईं"
    override val leftBlinkStrength = "बाईं पलक की तीव्रता"
    override val rightBlinkStrength = "दाईं पलक की तीव्रता"
    override val guidedEyeCalTitle = "गाइडेड आँख कैलिब्रेशन"
    override val startCalibration = "कैलिब्रेशन शुरू करें"
    override val blinkSensTimingTitle = "पलक संवेदनशीलता व टाइमिंग"
    override val antiFalseBlinkTitle = "गलत-पलक रोधक फ़िल्टर"
    override val blinkSensTitle = "पलक संवेदनशीलता"
    override val minBlinkTimeTitle = "न्यूनतम पलक समय"
    override val longClosureTitle = "लंबा बंद समय (पॉज़/चालू)"
    override val delayBetweenGesturesTitle = "दो जेस्चर के बीच गैप"
    override val eyeGestureActionsTitle = "आँख जेस्चर एक्शन"
    override val recognitionConfidence = "पहचान विश्वास (Confidence):"
    override val holdActivationProgress = "होल्ड एक्टिवेशन प्रगति"
    override val calibrateCurrentHand = "वर्तमान हाथ कैलिब्रेट करें"
    override val detectSensTitle = "पहचान व संवेदनशीलता"
    override val detectLeftHand = "बायाँ हाथ पहचानें"
    override val detectRightHand = "दायाँ हाथ पहचानें"
    override val antiAccidentalHold = "गलत ट्रिगर रोकने का होल्ड समय"
    override val gestureSensitivity = "जेस्चर संवेदनशीलता"
    override val minConfidence = "न्यूनतम विश्वास"
    override val activationHoldDelay = "एक्टिवेशन होल्ड समय"
    override val gestureCooldown = "जेस्चर कूलडाउन"
    override val all12HandGesturesTitle = "सभी 12 हाथ जेस्चर"
    override val dynamicMovement = "हाथ हिलाने वाला जेस्चर"
    override val staticPose = "स्थिर हाथ पोज़"
    override val camPermReqEye = "लाइव आई ट्रैकिंग और कैलिब्रेशन के लिए फ्रंट कैमरा अनुमति ज़रूरी है।"
    override val camPermReqHand = "लाइव हैंड ट्रैकिंग के लिए फ्रंट कैमरा अनुमति ज़रूरी है।"
    override val earphoneSub = "वायर्ड, USB-C, ब्लूटूथ व TWS MediaSession"
    override val connDiagnosticsTitle = "कनेक्शन और लाइव सिग्नल जाँच"
    override val accKeyHookLabel = "एक्सेसिबिलिटी की हुक"
    override val serviceRunningLabel = "सर्विस चालू है"
    override val btFocusLabel = "BT बटन फोकस"
    override val lastBtnClassified = "आखिरी पहचाना बटन"
    override val lastRawSignal = "आखिरी हार्डवेयर सिग्नल"
    override val detectedOnHardware = "इस हेडसेट पर मिले बटन"
    override val pressHeadsetToDetect = "जाँचने के लिए हेडसेट बटन दबाएँ"
    override val recentHardwareEvents = "हाल के हार्डवेयर सिग्नल:"
    override val acquireBtFocusBtn = "ब्लूटूथ बटन फोकस सक्रिय करें"
    override val buttonDetectionTimingTitle = "बटन पहचान और टाइमिंग"
    override val holdBtFocusTitle = "ब्लूटूथ बटन फोकस बनाए रखें"
    override val holdBtFocusSub = "MediaSession चालू रखता है ताकि TWS बटन यहीं काम करें"
    override val monitorVolumeKeys = "वॉल्यूम + / - बटन मॉनिटर करें"
    override val multiPressWindow = "मल्टी-प्रेस समय (डबल/ट्रिपल)"
    override val longPressThreshold = "लॉन्ग-प्रेस समय"
    override val customButtonMapping = "कस्टम बटन मैपिंग"
    override val fallbackControlsTitle = "फॉलबैक कंट्रोल (सीधा ट्रिगर)"
    override val fallbackControlsDesc = "अगर आपका ईयरफोन डबल, ट्रिपल या लॉन्ग प्रेस रोकता है तो यहाँ से सीधे टेस्ट/कंट्रोल करें:"
    override val hardwareLimitsTitle = "हार्डवेयर व Android सीमाएँ"
    override val hardwareLimitsDesc = "कई TWS ईयरबड्स ट्रिपल या लॉन्ग प्रेस को वॉइस असिस्टेंट/ANC के लिए रिज़र्व रखते हैं। जो बटन आपके हेडसेट से सच में आते हैं उन पर ऊपर टिक (✓) दिखता है।"
    override val rescanEarphonesBtn = "जुड़े ईयरफोन दोबारा खोजें"
    override val scrollSub = "स्मार्ट स्क्रॉलिंग इंजन व हर ऐप की गति"
    override val optionalAutoTimerTitle = "वैकल्पिक ऑटो-स्क्रॉल टाइमर (बिना कैमरा)"
    override val optionalAutoTimerNote = "ध्यान दें: यह टाइमर कैमरे के बिना अपने-आप स्क्रॉल करता है। केवल आँख/हाथ/ईयरफोन से स्क्रॉल करने के लिए इसे बंद रखें।"
    override val statusPrefix = "स्थिति:"
    override val lastAppPrefix = "आखिरी ऐप:"
    override val activeProfilePrefix = "सक्रिय गति प्रोफाइल:"
    override val globalSpeedDirTitle = "मुख्य गति और दिशा"
    override val fineSpeed = "सटीक गति"
    override val defaultScrollDir = "डिफ़ॉल्ट स्क्रॉल दिशा"
    override val scrollDirPrefix = "स्क्रॉल"
    override val smoothAccelTitle = "स्मूद गति बढ़ोतरी"
    override val smoothAccelSub = "लगातार स्क्रॉल शुरू होने पर धीरे-धीरे गति बढ़ाता है"
    override val safetyControlsTitle = "सुरक्षा कंट्रोल (अपने-आप स्क्रॉल रोकने के लिए)"
    override val onlyScrollSelected = "सिर्फ चुने हुए ऐप्स में स्क्रॉल"
    override val pauseScreenOffTitle = "स्क्रीन बंद होते ही रुक जाए"
    override val pauseScreenOffSub = "फोन लॉक करते ही स्क्रॉलिंग तुरंत बंद"
    override val autoStopTimer = "ऑटो-स्टॉप सुरक्षा टाइमर"
    override val perAppSpeedsTitle = "हर ऐप के लिए अलग स्क्रॉल गति"
    override val perAppSpeedsDesc = "PDF के लिए धीमी और Instagram/YouTube के लिए स्मूद गति सेट करें।"
    override val gestureCustomSubHeader = "प्राथमिकता क्रम और एक्शन मैपिंग"
    override val priorityOrderTitle = "मल्टी-मोड प्राथमिकता क्रम"
    override val priorityOrderDesc = "अगर एक साथ कई कंट्रोल सिग्नल आएँ तो ऊपर वाला मोड माना जाएगा।"
    override val conflictGuardTitle = "क्रॉस-मोड टकराव रोकथाम"
    override val eyeGesturesTitle = "आँख जेस्चर"
    override val handFingerGesturesTitle = "हाथ और उंगली जेस्चर"
    override val recentEventLogTitle = "हाल के मल्टी-मोड इवेंट"
    override val noEventsYet = "अभी तक कोई जेस्चर या बटन इवेंट नहीं आया।"
    override val permissionsTitle = "अनुमतियाँ (Permissions)"
    override val permissionsSub = "हैंड्स-फ्री कंट्रोल के लिए ज़रूरी सिस्टम अनुमतियाँ"
    override val permAccTitle = "एक्सेसिबिलिटी सर्विस"
    override val permAccDesc = "दूसरे ऐप्स में स्मूद स्क्रॉलिंग व Back/Home/Recents एक्शन करने के लिए ज़रूरी।"
    override val permAccBtn = "एक्सेसिबिलिटी सेटिंग्स खोलें"
    override val permCamTitle = "कैमरा अनुमति"
    override val permCamDesc = "MediaPipe से फोन पर ही पलक और हाथ पहचानने के लिए उपयोग।"
    override val permCamBtn = "कैमरा अनुमति दें"
    override val permNotifTitle = "नोटिफिकेशन (Android 13+)"
    override val permNotifDesc = "एक्टिव सर्विस स्टेटस और तुरंत Pause/Stop बटन दिखाता है।"
    override val permNotifBtn = "नोटिफिकेशन अनुमति दें"
    override val permBtTitle = "ब्लूटूथ कनेक्ट (Android 12+)"
    override val permBtDesc = "जुड़े हुए ब्लूटूथ ईयरफोन और TWS की स्थिति दिखाने के लिए।"
    override val permBtBtn = "ब्लूटूथ अनुमति दें"
    override val permOverlayTitle = "दूसरे ऐप्स के ऊपर दिखाएँ"
    override val permOverlayDesc = "दूसरे ऐप्स चलाते समय छोटा फ्लोटिंग इंडिकेटर दिखाता है।"
    override val permOverlayBtn = "ओवरले अनुमति दें"
    override val permBatteryTitle = "बैटरी ऑप्टिमाइज़ेशन छूट"
    override val permBatteryDesc = "SmartSense को बैकग्राउंड में बंद होने से रोकने के लिए छूट दें।"
    override val permBatteryBtn = "बैटरी सेटिंग्स खोलें"
    override val refreshPermBtn = "स्थिति रीफ्रेश करें"
    override val privacyTitle = "प्राइवेसी"
    override val privacySub = "100% फोन के अंदर सुरक्षित AI प्रोसेसिंग"
    override val privacyGuaranteeTitle = "ऑन-डिवाइस प्राइवेसी गारंटी"
    override val privacyHeadline = "आपका कैमरा डेटा कभी फोन से बाहर नहीं जाता।"
    override val privacyBullets = "• कैमरा फ्रेम सिर्फ मेमोरी में MediaPipe मॉडल से जाँचे जाते हैं।\n" +
        "• ऐप INTERNET अनुमति नहीं मांगता और कोई फोटो/वीडियो अपलोड नहीं करता।\n" +
        "• चेहरे की कोई फोटो या वीडियो फोन में सेव नहीं होती।\n" +
        "• क्लाउड बैकअप बंद है ताकि आपकी सेटिंग्स सिर्फ आपके फोन पर रहें।\n" +
        "• Eye और Finger Control बंद करते ही कैमरा पूरी तरह बंद हो जाता है।"
    override val liveSensorStatus = "लाइव सेंसर स्थिति"
    override val cameraActiveLabel = "कैमरा सक्रिय"
    override val floatingIndicatorLabel = "फ्लोटिंग इंडिकेटर"
    override val localDataControls = "लोकल डेटा कंट्रोल"
    override val resetCalBtn = "आँख व हाथ ट्रेनिंग रीसेट करें"
    override val resetAllBtn = "सभी लोकल सेटिंग्स रीसेट करें"
    override val yesOnDevice = "हाँ (ऑन-डिवाइस)"
    override val noReleased = "नहीं (बंद)"
    override val visible = "दिख रहा है"
    override val hidden = "छिपा है"
    override val aboutHeading = "SmartSense के बारे में"
    override val versionLabel = "वर्ज़न"
    override val packageLabel = "पैकेज"
    override val aiRuntimeLabel = "AI रनटाइम"
    override val modelsBundledLabel = "शामिल मॉडल"
    override val archLabel = "तकनीक"
    override val threeSystemsTitle = "तीन स्वतंत्र कंट्रोल सिस्टम"
    override val threeSystemsBody = "1. आँख व पलक कंट्रोल — रियल-टाइम Face Landmarker, गलत पलक फ़िल्टर व फिंगरप्रिंट-स्टाइल ट्रेनिंग।\n\n" +
        "2. ईयरफोन व हेडफोन कंट्रोल — वायर्ड, USB-C, ब्लूटूथ और TWS बटन के लिए MediaSession सपोर्ट।\n\n" +
        "3. AI हाथ व उंगली कंट्रोल — 21-पॉइंट Hand Landmarker व आपके सेव किए गए पोज़ की सटीक पहचान।"
    override val compatLimitsTitle = "संगतता व सीमाएँ"
    override val compatLimitsBody = "• YouTube, Instagram, Facebook, Chrome, Firefox, PDF रीडर जैसे सामान्य ऐप्स में काम करता है।\n" +
        "• कुछ सुरक्षित ऐप्स (बैंकिंग/DRM) सुरक्षा के कारण एक्सेसिबिलिटी स्क्रॉल रोकते हैं।\n" +
        "• कुछ TWS ईयरबड्स ट्रिपल/लॉन्ग प्रेस खुद रोक लेते हैं।\n" +
        "• कम रोशनी या चश्मे की चमक से AI पहचान की सटीकता कम हो सकती है।"
}

val LocalStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }

fun resolveIsHindi(language: AppLanguage, systemLanguageTag: String = Locale.getDefault().language): Boolean {
    return when (language) {
        AppLanguage.HINDI -> true
        AppLanguage.ENGLISH -> false
        AppLanguage.SYSTEM -> systemLanguageTag.equals("hi", ignoreCase = true)
    }
}

fun stringsFor(language: AppLanguage, systemLanguageTag: String = Locale.getDefault().language): AppStrings {
    return if (resolveIsHindi(language, systemLanguageTag)) HindiStrings else EnglishStrings
}
