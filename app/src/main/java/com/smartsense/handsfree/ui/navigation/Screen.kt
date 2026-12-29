package com.smartsense.handsfree.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String) {
    data object Dashboard : Screen("dashboard", "Home")
    data object TargetApps : Screen("target_apps", "Apps")
    data object CalibrateHub : Screen("calibrate", "Calibrate")
    data object SettingsHub : Screen("settings", "Settings")
    data object About : Screen("about", "About")

    data object EyeEnroll : Screen("eye_enroll", "Enroll Eye Control")
    data object HandEnroll : Screen("hand_enroll", "Enroll Hand Control")
    data object EyeCalibration : Screen("eye_calibration", "Eye Calibration")
    data object HandCalibration : Screen("hand_calibration", "Hand Calibration")
    data object EarphoneConfig : Screen("earphone_config", "Earphone Control")
    data object ScrollSettings : Screen("scroll_settings", "Scroll Settings")
    data object GestureCustomization : Screen("gesture_customization", "Gesture Customization")
    data object Permissions : Screen("permissions", "Permissions")
    data object Privacy : Screen("privacy", "Privacy")
}

data class BottomNavItem(val screen: Screen, val icon: ImageVector)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Dashboard, Icons.Rounded.Home),
    BottomNavItem(Screen.TargetApps, Icons.Rounded.Apps),
    BottomNavItem(Screen.CalibrateHub, Icons.Rounded.TrackChanges),
    BottomNavItem(Screen.SettingsHub, Icons.Rounded.Settings)
)

fun Screen.localizedLabel(s: com.smartsense.handsfree.ui.i18n.AppStrings): String = when (this) {
    Screen.Dashboard -> s.navHome
    Screen.TargetApps -> s.navApps
    Screen.CalibrateHub -> s.navCalibrate
    Screen.SettingsHub -> s.navSettings
    else -> label
}
