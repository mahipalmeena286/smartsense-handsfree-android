package com.smartsense.handsfree.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smartsense.handsfree.data.model.AppSettings
import com.smartsense.handsfree.data.model.AppThemeMode
import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.ControlMode
import com.smartsense.handsfree.data.model.EarphoneButton
import com.smartsense.handsfree.data.model.EarphoneSettings
import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.EyeSettings
import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.HandSettings
import com.smartsense.handsfree.data.model.PerAppScrollProfile
import com.smartsense.handsfree.data.model.PrioritySettings
import com.smartsense.handsfree.data.model.ScrollDirection
import com.smartsense.handsfree.data.model.ScrollSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smartsense_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")

        // Eye
        val EYE_ENABLED = booleanPreferencesKey("eye_enabled")
        val EYE_SENSITIVITY = floatPreferencesKey("eye_sensitivity")
        val EYE_MIN_BLINK_MS = longPreferencesKey("eye_min_blink_ms")
        val EYE_INTENTIONAL_MAX_MS = longPreferencesKey("eye_intentional_max_ms")
        val EYE_DOUBLE_WINDOW_MS = longPreferencesKey("eye_double_window_ms")
        val EYE_LONG_BLINK_MS = longPreferencesKey("eye_long_blink_ms")
        val EYE_LONG_CLOSURE_MS = longPreferencesKey("eye_long_closure_ms")
        val EYE_COOLDOWN_MS = longPreferencesKey("eye_cooldown_ms")
        val EYE_ANTI_FALSE = booleanPreferencesKey("eye_anti_false")
        val EYE_CAL_OPEN_EAR = floatPreferencesKey("eye_cal_open_ear")
        val EYE_CAL_CLOSED_EAR = floatPreferencesKey("eye_cal_closed_ear")
        val EYE_CAL_OPEN_BS = floatPreferencesKey("eye_cal_open_bs")
        val EYE_CAL_CLOSED_BS = floatPreferencesKey("eye_cal_closed_bs")
        val EYE_CALIBRATED = booleanPreferencesKey("eye_calibrated")
        val EYE_ENABLED_GESTURES = stringPreferencesKey("eye_enabled_gestures")
        val EYE_ACTION_MAP = stringPreferencesKey("eye_action_map")

        // Hand
        val HAND_ENABLED = booleanPreferencesKey("hand_enabled")
        val HAND_SENSITIVITY = floatPreferencesKey("hand_sensitivity")
        val HAND_MIN_CONFIDENCE = floatPreferencesKey("hand_min_confidence")
        val HAND_ACTIVATION_DELAY_MS = longPreferencesKey("hand_activation_delay_ms")
        val HAND_COOLDOWN_MS = longPreferencesKey("hand_cooldown_ms")
        val HAND_SWIPE_THRESHOLD = floatPreferencesKey("hand_swipe_threshold")
        val HAND_DETECT_LEFT = booleanPreferencesKey("hand_detect_left")
        val HAND_DETECT_RIGHT = booleanPreferencesKey("hand_detect_right")
        val HAND_ANTI_ACCIDENTAL = booleanPreferencesKey("hand_anti_accidental")
        val HAND_CALIBRATED = booleanPreferencesKey("hand_calibrated")
        val HAND_CAL_SCALE = floatPreferencesKey("hand_cal_scale")
        val HAND_ENABLED_GESTURES = stringPreferencesKey("hand_enabled_gestures")
        val HAND_ACTION_MAP = stringPreferencesKey("hand_action_map")

        // Earphone
        val EAR_ENABLED = booleanPreferencesKey("ear_enabled")
        val EAR_MULTITAP_MS = longPreferencesKey("ear_multitap_ms")
        val EAR_LONG_PRESS_MS = longPreferencesKey("ear_long_press_ms")
        val EAR_TRACK_VOLUME = booleanPreferencesKey("ear_track_volume")
        val EAR_ENABLED_BUTTONS = stringPreferencesKey("ear_enabled_buttons")
        val EAR_ACTION_MAP = stringPreferencesKey("ear_action_map")

        // Scroll
        val SCROLL_CONTINUOUS = booleanPreferencesKey("scroll_continuous")
        val SCROLL_SPEED_FACTOR = floatPreferencesKey("scroll_speed_factor")
        val SCROLL_SMOOTH_ACCEL = booleanPreferencesKey("scroll_smooth_accel")
        val SCROLL_DIRECTION = stringPreferencesKey("scroll_direction")
        val SCROLL_PER_APP = stringPreferencesKey("scroll_per_app")

        // Priority & UX
        val PRIORITY_ORDER = stringPreferencesKey("priority_order")
        val CONFLICT_GUARD_MS = longPreferencesKey("conflict_guard_ms")
        val SHOW_FLOATING_INDICATOR = booleanPreferencesKey("show_floating_indicator")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw e
            }
        }
        .map { p ->
            val eyeEnabledGestures = p[Keys.EYE_ENABLED_GESTURES]
                ?.split(",")
                ?.mapNotNull { runCatching { EyeGesture.valueOf(it) }.getOrNull() }
                ?.toSet()
                ?: EyeGesture.entries.toSet()

            val handEnabledGestures = p[Keys.HAND_ENABLED_GESTURES]
                ?.split(",")
                ?.mapNotNull { runCatching { HandGesture.valueOf(it) }.getOrNull() }
                ?.toSet()
                ?: HandGesture.entries.toSet()

            val earEnabledButtons = p[Keys.EAR_ENABLED_BUTTONS]
                ?.split(",")
                ?.mapNotNull { runCatching { EarphoneButton.valueOf(it) }.getOrNull() }
                ?.toSet()
                ?: EarphoneButton.entries.toSet()

            val priorityOrder = p[Keys.PRIORITY_ORDER]
                ?.split(",")
                ?.mapNotNull { runCatching { ControlMode.valueOf(it) }.getOrNull() }
                ?.takeIf { it.size == ControlMode.entries.size }
                ?: listOf(ControlMode.EARPHONE, ControlMode.FINGER, ControlMode.EYE)

            AppSettings(
                themeMode = p[Keys.THEME_MODE]
                    ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                    ?: AppThemeMode.DARK,
                eye = EyeSettings(
                    enabled = p[Keys.EYE_ENABLED] ?: false,
                    sensitivity = p[Keys.EYE_SENSITIVITY] ?: 0.55f,
                    minBlinkMs = p[Keys.EYE_MIN_BLINK_MS] ?: 130L,
                    intentionalBlinkMaxMs = p[Keys.EYE_INTENTIONAL_MAX_MS] ?: 450L,
                    doubleBlinkWindowMs = p[Keys.EYE_DOUBLE_WINDOW_MS] ?: 520L,
                    longBlinkMs = p[Keys.EYE_LONG_BLINK_MS] ?: 650L,
                    longClosureMs = p[Keys.EYE_LONG_CLOSURE_MS] ?: 1400L,
                    gestureCooldownMs = p[Keys.EYE_COOLDOWN_MS] ?: 650L,
                    antiFalseBlinkEnabled = p[Keys.EYE_ANTI_FALSE] ?: true,
                    calibratedOpenEar = p[Keys.EYE_CAL_OPEN_EAR] ?: 0.31f,
                    calibratedClosedEar = p[Keys.EYE_CAL_CLOSED_EAR] ?: 0.14f,
                    calibratedOpenBlendshape = p[Keys.EYE_CAL_OPEN_BS] ?: 0.10f,
                    calibratedClosedBlendshape = p[Keys.EYE_CAL_CLOSED_BS] ?: 0.72f,
                    isCalibrated = p[Keys.EYE_CALIBRATED] ?: false,
                    enabledGestures = eyeEnabledGestures,
                    actionMap = decodeEnumMap(p[Keys.EYE_ACTION_MAP], EyeGesture.entries) { it.defaultAction }
                ),
                hand = HandSettings(
                    enabled = p[Keys.HAND_ENABLED] ?: false,
                    sensitivity = p[Keys.HAND_SENSITIVITY] ?: 0.6f,
                    minConfidence = p[Keys.HAND_MIN_CONFIDENCE] ?: 0.60f,
                    activationDelayMs = p[Keys.HAND_ACTIVATION_DELAY_MS] ?: 380L,
                    gestureCooldownMs = p[Keys.HAND_COOLDOWN_MS] ?: 700L,
                    swipeThreshold = p[Keys.HAND_SWIPE_THRESHOLD] ?: 0.13f,
                    detectLeftHand = p[Keys.HAND_DETECT_LEFT] ?: true,
                    detectRightHand = p[Keys.HAND_DETECT_RIGHT] ?: true,
                    antiAccidentalEnabled = p[Keys.HAND_ANTI_ACCIDENTAL] ?: true,
                    isCalibrated = p[Keys.HAND_CALIBRATED] ?: false,
                    calibratedScale = p[Keys.HAND_CAL_SCALE] ?: 1.0f,
                    enabledGestures = handEnabledGestures,
                    actionMap = decodeEnumMap(p[Keys.HAND_ACTION_MAP], HandGesture.entries) { it.defaultAction }
                ),
                earphone = EarphoneSettings(
                    enabled = p[Keys.EAR_ENABLED] ?: false,
                    multiTapWindowMs = p[Keys.EAR_MULTITAP_MS] ?: 420L,
                    longPressMs = p[Keys.EAR_LONG_PRESS_MS] ?: 650L,
                    trackVolumeKeys = p[Keys.EAR_TRACK_VOLUME] ?: true,
                    enabledButtons = earEnabledButtons,
                    actionMap = decodeEnumMap(p[Keys.EAR_ACTION_MAP], EarphoneButton.entries) { it.defaultAction }
                ),
                scroll = ScrollSettings(
                    continuousEnabled = p[Keys.SCROLL_CONTINUOUS] ?: false,
                    speedFactor = p[Keys.SCROLL_SPEED_FACTOR] ?: 0.60f,
                    smoothAcceleration = p[Keys.SCROLL_SMOOTH_ACCEL] ?: true,
                    direction = p[Keys.SCROLL_DIRECTION]
                        ?.let { runCatching { ScrollDirection.valueOf(it) }.getOrNull() }
                        ?: ScrollDirection.DOWN,
                    perAppProfiles = decodePerAppProfiles(p[Keys.SCROLL_PER_APP])
                ),
                priority = PrioritySettings(
                    order = priorityOrder,
                    conflictGuardMs = p[Keys.CONFLICT_GUARD_MS] ?: 450L,
                    showFloatingIndicator = p[Keys.SHOW_FLOATING_INDICATOR] ?: true,
                    hapticFeedback = p[Keys.HAPTIC_FEEDBACK] ?: true
                )
            )
        }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p ->
            val current = decodeSnapshot(p)
            val next = transform(current)
            writeSnapshot(p, next)
        }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun resetCalibration() {
        update { s ->
            s.copy(
                eye = s.eye.copy(
                    isCalibrated = false,
                    calibratedOpenEar = 0.31f,
                    calibratedClosedEar = 0.14f,
                    calibratedOpenBlendshape = 0.10f,
                    calibratedClosedBlendshape = 0.72f
                ),
                hand = s.hand.copy(
                    isCalibrated = false,
                    calibratedScale = 1.0f
                )
            )
        }
    }

    private fun decodeSnapshot(p: Preferences): AppSettings {
        val eyeEnabledGestures = p[Keys.EYE_ENABLED_GESTURES]
            ?.split(",")
            ?.mapNotNull { runCatching { EyeGesture.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?: EyeGesture.entries.toSet()

        val handEnabledGestures = p[Keys.HAND_ENABLED_GESTURES]
            ?.split(",")
            ?.mapNotNull { runCatching { HandGesture.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?: HandGesture.entries.toSet()

        val earEnabledButtons = p[Keys.EAR_ENABLED_BUTTONS]
            ?.split(",")
            ?.mapNotNull { runCatching { EarphoneButton.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?: EarphoneButton.entries.toSet()

        val priorityOrder = p[Keys.PRIORITY_ORDER]
            ?.split(",")
            ?.mapNotNull { runCatching { ControlMode.valueOf(it) }.getOrNull() }
            ?.takeIf { it.size == ControlMode.entries.size }
            ?: listOf(ControlMode.EARPHONE, ControlMode.FINGER, ControlMode.EYE)

        return AppSettings(
            themeMode = p[Keys.THEME_MODE]
                ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.DARK,
            eye = EyeSettings(
                enabled = p[Keys.EYE_ENABLED] ?: false,
                sensitivity = p[Keys.EYE_SENSITIVITY] ?: 0.55f,
                minBlinkMs = p[Keys.EYE_MIN_BLINK_MS] ?: 130L,
                intentionalBlinkMaxMs = p[Keys.EYE_INTENTIONAL_MAX_MS] ?: 450L,
                doubleBlinkWindowMs = p[Keys.EYE_DOUBLE_WINDOW_MS] ?: 520L,
                longBlinkMs = p[Keys.EYE_LONG_BLINK_MS] ?: 650L,
                longClosureMs = p[Keys.EYE_LONG_CLOSURE_MS] ?: 1400L,
                gestureCooldownMs = p[Keys.EYE_COOLDOWN_MS] ?: 650L,
                antiFalseBlinkEnabled = p[Keys.EYE_ANTI_FALSE] ?: true,
                calibratedOpenEar = p[Keys.EYE_CAL_OPEN_EAR] ?: 0.31f,
                calibratedClosedEar = p[Keys.EYE_CAL_CLOSED_EAR] ?: 0.14f,
                calibratedOpenBlendshape = p[Keys.EYE_CAL_OPEN_BS] ?: 0.10f,
                calibratedClosedBlendshape = p[Keys.EYE_CAL_CLOSED_BS] ?: 0.72f,
                isCalibrated = p[Keys.EYE_CALIBRATED] ?: false,
                enabledGestures = eyeEnabledGestures,
                actionMap = decodeEnumMap(p[Keys.EYE_ACTION_MAP], EyeGesture.entries) { it.defaultAction }
            ),
            hand = HandSettings(
                enabled = p[Keys.HAND_ENABLED] ?: false,
                sensitivity = p[Keys.HAND_SENSITIVITY] ?: 0.6f,
                minConfidence = p[Keys.HAND_MIN_CONFIDENCE] ?: 0.60f,
                activationDelayMs = p[Keys.HAND_ACTIVATION_DELAY_MS] ?: 380L,
                gestureCooldownMs = p[Keys.HAND_COOLDOWN_MS] ?: 700L,
                swipeThreshold = p[Keys.HAND_SWIPE_THRESHOLD] ?: 0.13f,
                detectLeftHand = p[Keys.HAND_DETECT_LEFT] ?: true,
                detectRightHand = p[Keys.HAND_DETECT_RIGHT] ?: true,
                antiAccidentalEnabled = p[Keys.HAND_ANTI_ACCIDENTAL] ?: true,
                isCalibrated = p[Keys.HAND_CALIBRATED] ?: false,
                calibratedScale = p[Keys.HAND_CAL_SCALE] ?: 1.0f,
                enabledGestures = handEnabledGestures,
                actionMap = decodeEnumMap(p[Keys.HAND_ACTION_MAP], HandGesture.entries) { it.defaultAction }
            ),
            earphone = EarphoneSettings(
                enabled = p[Keys.EAR_ENABLED] ?: false,
                multiTapWindowMs = p[Keys.EAR_MULTITAP_MS] ?: 420L,
                longPressMs = p[Keys.EAR_LONG_PRESS_MS] ?: 650L,
                trackVolumeKeys = p[Keys.EAR_TRACK_VOLUME] ?: true,
                enabledButtons = earEnabledButtons,
                actionMap = decodeEnumMap(p[Keys.EAR_ACTION_MAP], EarphoneButton.entries) { it.defaultAction }
            ),
            scroll = ScrollSettings(
                continuousEnabled = p[Keys.SCROLL_CONTINUOUS] ?: false,
                speedFactor = p[Keys.SCROLL_SPEED_FACTOR] ?: 0.60f,
                smoothAcceleration = p[Keys.SCROLL_SMOOTH_ACCEL] ?: true,
                direction = p[Keys.SCROLL_DIRECTION]
                    ?.let { runCatching { ScrollDirection.valueOf(it) }.getOrNull() }
                    ?: ScrollDirection.DOWN,
                perAppProfiles = decodePerAppProfiles(p[Keys.SCROLL_PER_APP])
            ),
            priority = PrioritySettings(
                order = priorityOrder,
                conflictGuardMs = p[Keys.CONFLICT_GUARD_MS] ?: 450L,
                showFloatingIndicator = p[Keys.SHOW_FLOATING_INDICATOR] ?: true,
                hapticFeedback = p[Keys.HAPTIC_FEEDBACK] ?: true
            )
        )
    }

    private fun writeSnapshot(
        p: androidx.datastore.preferences.core.MutablePreferences,
        s: AppSettings
    ) {
        p[Keys.THEME_MODE] = s.themeMode.name

        p[Keys.EYE_ENABLED] = s.eye.enabled
        p[Keys.EYE_SENSITIVITY] = s.eye.sensitivity
        p[Keys.EYE_MIN_BLINK_MS] = s.eye.minBlinkMs
        p[Keys.EYE_INTENTIONAL_MAX_MS] = s.eye.intentionalBlinkMaxMs
        p[Keys.EYE_DOUBLE_WINDOW_MS] = s.eye.doubleBlinkWindowMs
        p[Keys.EYE_LONG_BLINK_MS] = s.eye.longBlinkMs
        p[Keys.EYE_LONG_CLOSURE_MS] = s.eye.longClosureMs
        p[Keys.EYE_COOLDOWN_MS] = s.eye.gestureCooldownMs
        p[Keys.EYE_ANTI_FALSE] = s.eye.antiFalseBlinkEnabled
        p[Keys.EYE_CAL_OPEN_EAR] = s.eye.calibratedOpenEar
        p[Keys.EYE_CAL_CLOSED_EAR] = s.eye.calibratedClosedEar
        p[Keys.EYE_CAL_OPEN_BS] = s.eye.calibratedOpenBlendshape
        p[Keys.EYE_CAL_CLOSED_BS] = s.eye.calibratedClosedBlendshape
        p[Keys.EYE_CALIBRATED] = s.eye.isCalibrated
        p[Keys.EYE_ENABLED_GESTURES] = s.eye.enabledGestures.joinToString(",") { it.name }
        p[Keys.EYE_ACTION_MAP] = encodeEnumMap(s.eye.actionMap)

        p[Keys.HAND_ENABLED] = s.hand.enabled
        p[Keys.HAND_SENSITIVITY] = s.hand.sensitivity
        p[Keys.HAND_MIN_CONFIDENCE] = s.hand.minConfidence
        p[Keys.HAND_ACTIVATION_DELAY_MS] = s.hand.activationDelayMs
        p[Keys.HAND_COOLDOWN_MS] = s.hand.gestureCooldownMs
        p[Keys.HAND_SWIPE_THRESHOLD] = s.hand.swipeThreshold
        p[Keys.HAND_DETECT_LEFT] = s.hand.detectLeftHand
        p[Keys.HAND_DETECT_RIGHT] = s.hand.detectRightHand
        p[Keys.HAND_ANTI_ACCIDENTAL] = s.hand.antiAccidentalEnabled
        p[Keys.HAND_CALIBRATED] = s.hand.isCalibrated
        p[Keys.HAND_CAL_SCALE] = s.hand.calibratedScale
        p[Keys.HAND_ENABLED_GESTURES] = s.hand.enabledGestures.joinToString(",") { it.name }
        p[Keys.HAND_ACTION_MAP] = encodeEnumMap(s.hand.actionMap)

        p[Keys.EAR_ENABLED] = s.earphone.enabled
        p[Keys.EAR_MULTITAP_MS] = s.earphone.multiTapWindowMs
        p[Keys.EAR_LONG_PRESS_MS] = s.earphone.longPressMs
        p[Keys.EAR_TRACK_VOLUME] = s.earphone.trackVolumeKeys
        p[Keys.EAR_ENABLED_BUTTONS] = s.earphone.enabledButtons.joinToString(",") { it.name }
        p[Keys.EAR_ACTION_MAP] = encodeEnumMap(s.earphone.actionMap)

        p[Keys.SCROLL_CONTINUOUS] = s.scroll.continuousEnabled
        p[Keys.SCROLL_SPEED_FACTOR] = s.scroll.speedFactor
        p[Keys.SCROLL_SMOOTH_ACCEL] = s.scroll.smoothAcceleration
        p[Keys.SCROLL_DIRECTION] = s.scroll.direction.name
        p[Keys.SCROLL_PER_APP] = encodePerAppProfiles(s.scroll.perAppProfiles)

        p[Keys.PRIORITY_ORDER] = s.priority.order.joinToString(",") { it.name }
        p[Keys.CONFLICT_GUARD_MS] = s.priority.conflictGuardMs
        p[Keys.SHOW_FLOATING_INDICATOR] = s.priority.showFloatingIndicator
        p[Keys.HAPTIC_FEEDBACK] = s.priority.hapticFeedback
    }

    private fun <K : Enum<K>> encodeEnumMap(map: Map<K, ControlAction>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k.name, v.name) }
        return obj.toString()
    }

    private fun <K : Enum<K>> decodeEnumMap(
        raw: String?,
        entries: List<K>,
        defaultAction: (K) -> ControlAction
    ): Map<K, ControlAction> {
        val result = entries.associateWith(defaultAction).toMutableMap()
        if (raw.isNullOrBlank()) return result
        runCatching {
            val obj = JSONObject(raw)
            entries.forEach { key ->
                if (obj.has(key.name)) {
                    val actionName = obj.getString(key.name)
                    runCatching { ControlAction.valueOf(actionName) }.getOrNull()?.let {
                        result[key] = it
                    }
                }
            }
        }
        return result
    }

    private fun encodePerAppProfiles(list: List<PerAppScrollProfile>): String {
        val arr = JSONArray()
        list.forEach { profile ->
            arr.put(JSONObject().apply {
                put("pkg", profile.packageName)
                put("name", profile.appName)
                put("speed", profile.speedFactor.toDouble())
                put("enabled", profile.enabled)
            })
        }
        return arr.toString()
    }

    private fun decodePerAppProfiles(raw: String?): List<PerAppScrollProfile> {
        if (raw.isNullOrBlank()) return PerAppScrollProfile.defaults
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        PerAppScrollProfile(
                            packageName = o.getString("pkg"),
                            appName = o.getString("name"),
                            speedFactor = o.getDouble("speed").toFloat().coerceIn(0.1f, 1.0f),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }.ifEmpty { PerAppScrollProfile.defaults }
        }.getOrDefault(PerAppScrollProfile.defaults)
    }
}
