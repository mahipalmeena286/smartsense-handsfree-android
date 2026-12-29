package com.smartsense.handsfree

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartsense.handsfree.data.model.AppLanguage
import com.smartsense.handsfree.data.model.ControlMode
import com.smartsense.handsfree.ui.i18n.LocalStrings
import com.smartsense.handsfree.ui.i18n.stringsFor
import com.smartsense.handsfree.ui.navigation.Screen
import com.smartsense.handsfree.ui.navigation.bottomNavItems
import com.smartsense.handsfree.ui.navigation.localizedLabel
import com.smartsense.handsfree.ui.screens.AboutScreen
import com.smartsense.handsfree.ui.screens.CalibrateHubScreen
import com.smartsense.handsfree.ui.screens.DashboardScreen
import com.smartsense.handsfree.ui.screens.EarphoneConfigScreen
import com.smartsense.handsfree.ui.screens.EyeCalibrationScreen
import com.smartsense.handsfree.ui.screens.EyeEnrollmentScreen
import com.smartsense.handsfree.ui.screens.GestureCustomizationScreen
import com.smartsense.handsfree.ui.screens.HandCalibrationScreen
import com.smartsense.handsfree.ui.screens.HandEnrollmentScreen
import com.smartsense.handsfree.ui.screens.PermissionsScreen
import com.smartsense.handsfree.ui.screens.PrivacyScreen
import com.smartsense.handsfree.ui.screens.ScrollSettingsScreen
import com.smartsense.handsfree.ui.screens.SettingsHubScreen
import com.smartsense.handsfree.ui.screens.TargetAppsScreen
import com.smartsense.handsfree.ui.theme.SmartSenseColors
import com.smartsense.handsfree.ui.theme.SmartSenseTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val cameraPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        SmartSenseApp.instance.orchestrator.refreshPermissions()
        SmartSenseApp.instance.orchestrator.syncServiceState()
    }

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        SmartSenseApp.instance.orchestrator.refreshPermissions()
    }

    private val bluetoothPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        SmartSenseApp.instance.orchestrator.refreshPermissions()
        SmartSenseApp.instance.orchestrator.earphoneController.refreshConnectedDevices()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val orchestrator = SmartSenseApp.instance.orchestrator
        orchestrator.earphoneController.refreshConnectedDevices()

        setContent {
            val state by orchestrator.uiState.collectAsState()
            val navController = rememberNavController()
            val scope = rememberCoroutineScope()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            val appStrings = stringsFor(state.settings.language)

            LaunchedEffect(state.settings.language) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val localeManager = getSystemService(android.app.LocaleManager::class.java)
                    val desired = when (state.settings.language) {
                        AppLanguage.SYSTEM -> android.os.LocaleList.getEmptyLocaleList()
                        AppLanguage.ENGLISH -> android.os.LocaleList.forLanguageTags("en")
                        AppLanguage.HINDI -> android.os.LocaleList.forLanguageTags("hi")
                    }
                    if (localeManager != null && localeManager.applicationLocales != desired) {
                        localeManager.applicationLocales = desired
                    }
                }
            }

            val showBottomBar = bottomNavItems.any { it.screen.route == currentRoute }

            CompositionLocalProvider(LocalStrings provides appStrings) {
            SmartSenseTheme(themeMode = state.settings.themeMode) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                bottomNavItems.forEach { item ->
                                    val selected = currentRoute == item.screen.route
                                    val navLabel = item.screen.localizedLabel(appStrings)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(item.screen.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = navLabel
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = navLabel,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = SmartSenseColors.NeonGreen,
                                            selectedTextColor = SmartSenseColors.NeonGreen,
                                            indicatorColor = SmartSenseColors.NeonGreen.copy(alpha = 0.14f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Dashboard.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Dashboard.route) {
                            DashboardScreen(
                                state = state,
                                onToggleMode = { mode, enabled ->
                                    if (enabled && (mode == ControlMode.EYE || mode == ControlMode.FINGER) && !state.permissions.cameraGranted) {
                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                    if (enabled && mode == ControlMode.EARPHONE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !state.permissions.bluetoothGranted) {
                                        bluetoothPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                    }
                                    val allowed = orchestrator.setModeEnabled(mode, enabled)
                                    if (!allowed && enabled) {
                                        when (mode) {
                                            ControlMode.EYE -> navController.navigate(Screen.EyeEnroll.route)
                                            ControlMode.FINGER -> navController.navigate(Screen.HandEnroll.route)
                                            else -> Unit
                                        }
                                    }
                                },
                                onToggleScroll = { orchestrator.toggleAiControl() },
                                onStopAll = { orchestrator.stopAll() },
                                onToggleLanguage = {
                                    val next = if (appStrings.isHindi) AppLanguage.ENGLISH else AppLanguage.HINDI
                                    orchestrator.updateSettings { it.copy(language = next) }
                                },
                                onOpenEyeSettings = { navController.navigate(Screen.EyeCalibration.route) },
                                onOpenEarphoneSettings = { navController.navigate(Screen.EarphoneConfig.route) },
                                onOpenHandSettings = { navController.navigate(Screen.HandCalibration.route) },
                                onOpenScrollSettings = { navController.navigate(Screen.ScrollSettings.route) },
                                onOpenTargetApps = {
                                    navController.navigate(Screen.TargetApps.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenSettings = {
                                    navController.navigate(Screen.SettingsHub.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenPermissions = { navController.navigate(Screen.Permissions.route) }
                            )
                        }

                        composable(Screen.TargetApps.route) {
                            TargetAppsScreen(
                                state = state,
                                onUpdateSettings = { orchestrator.updateSettings(it) },
                                onToggleApp = { pkg, enabled -> orchestrator.toggleTargetApp(pkg, enabled) },
                                onLaunchAndScroll = { pkg -> orchestrator.launchAndArmApp(pkg) }
                            )
                        }

                        composable(Screen.CalibrateHub.route) {
                            CalibrateHubScreen(
                                state = state,
                                onOpenEyeEnroll = {
                                    if (!state.permissions.cameraGranted) {
                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                    navController.navigate(Screen.EyeEnroll.route)
                                },
                                onOpenHandEnroll = {
                                    if (!state.permissions.cameraGranted) {
                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                    navController.navigate(Screen.HandEnroll.route)
                                },
                                onOpenEyeCalibration = { navController.navigate(Screen.EyeCalibration.route) },
                                onOpenHandCalibration = { navController.navigate(Screen.HandCalibration.route) },
                                onOpenEarphoneConfig = { navController.navigate(Screen.EarphoneConfig.route) }
                            )
                        }

                        composable(Screen.SettingsHub.route) {
                            SettingsHubScreen(
                                state = state,
                                onUpdateSettings = { orchestrator.updateSettings(it) },
                                onOpenTargetApps = {
                                    navController.navigate(Screen.TargetApps.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenScrollSettings = { navController.navigate(Screen.ScrollSettings.route) },
                                onOpenGestureCustomization = { navController.navigate(Screen.GestureCustomization.route) },
                                onOpenEarphoneConfig = { navController.navigate(Screen.EarphoneConfig.route) },
                                onOpenPermissions = { navController.navigate(Screen.Permissions.route) },
                                onOpenPrivacy = { navController.navigate(Screen.Privacy.route) },
                                onOpenAbout = { navController.navigate(Screen.About.route) }
                            )
                        }

                        composable(Screen.About.route) {
                            AboutScreen(
                                onOpenPrivacy = { navController.navigate(Screen.Privacy.route) },
                                onOpenPermissions = { navController.navigate(Screen.Permissions.route) }
                            )
                        }

                        composable(Screen.EyeEnroll.route) {
                            EyeEnrollmentScreen(
                                state = state,
                                onCalibrationModeChanged = { orchestrator.setCalibrationMode(it) },
                                onRequestCameraPermission = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                                onEnrollmentCompleted = { result -> orchestrator.completeEyeEnrollment(result) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.HandEnroll.route) {
                            HandEnrollmentScreen(
                                state = state,
                                onCalibrationModeChanged = { orchestrator.setCalibrationMode(it) },
                                onRequestCameraPermission = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                                onEnrollmentCompleted = { templates, scale ->
                                    orchestrator.completeHandEnrollment(templates, scale)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.EyeCalibration.route) {
                            EyeCalibrationScreen(
                                state = state,
                                onUpdateSettings = { orchestrator.updateSettings(it) },
                                onLocalEyeTelemetry = { orchestrator.onEyeTelemetry(it) },
                                onCalibrationModeChanged = { orchestrator.setCalibrationMode(it) },
                                onRequestCameraPermission = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                                onOpenEnroll = {
                                    if (!state.permissions.cameraGranted) {
                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                    navController.navigate(Screen.EyeEnroll.route)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.HandCalibration.route) {
                            HandCalibrationScreen(
                                state = state,
                                onUpdateSettings = { orchestrator.updateSettings(it) },
                                onLocalHandTelemetry = { orchestrator.onHandTelemetry(it) },
                                onCalibrationModeChanged = { orchestrator.setCalibrationMode(it) },
                                onRequestCameraPermission = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                                onOpenEnroll = {
                                    if (!state.permissions.cameraGranted) {
                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                    navController.navigate(Screen.HandEnroll.route)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.EarphoneConfig.route) {
                            EarphoneConfigScreen(
                                state = state,
                                onUpdateSettings = { orchestrator.updateSettings(it) },
                                onRefreshDevices = { orchestrator.earphoneController.refreshConnectedDevices() },
                                onAcquireBtFocus = {
                                    orchestrator.setModeEnabled(ControlMode.EARPHONE, true)
                                    orchestrator.earphoneController.start()
                                    orchestrator.earphoneController.acquireButtonFocus()
                                },
                                onTriggerFallbackButton = { btn -> orchestrator.earphoneController.triggerFallbackButton(btn) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.ScrollSettings.route) {
                            ScrollSettingsScreen(
                                state = state,
                                onUpdateSettings = { orchestrator.updateSettings(it) },
                                onStartScroll = { orchestrator.startScrolling() },
                                onPauseScroll = { orchestrator.pauseScrolling() },
                                onStopScroll = { orchestrator.stopScrolling() },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.GestureCustomization.route) {
                            GestureCustomizationScreen(
                                state = state,
                                onUpdateSettings = { orchestrator.updateSettings(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.Permissions.route) {
                            PermissionsScreen(
                                state = state,
                                onRequestAccessibility = {
                                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                },
                                onRequestCamera = {
                                    cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                },
                                onRequestNotifications = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onRequestBluetooth = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        bluetoothPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                    }
                                },
                                onRequestOverlay = {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:$packageName")
                                    )
                                    startActivity(intent)
                                },
                                onRequestBatteryExemption = { openBatteryExemptionSettings() },
                                onRefresh = { orchestrator.refreshPermissions() },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.Privacy.route) {
                            PrivacyScreen(
                                state = state,
                                onResetCalibration = {
                                    scope.launch { orchestrator.settingsRepository.resetCalibration() }
                                },
                                onResetAllData = {
                                    scope.launch { orchestrator.settingsRepository.resetAll() }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val orchestrator = SmartSenseApp.instance.orchestrator
        orchestrator.onForegroundPackageChanged(packageName)
        orchestrator.refreshPermissions()
        orchestrator.earphoneController.refreshConnectedDevices()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val orchestrator = SmartSenseApp.instance.orchestrator
        if (orchestrator.uiState.value.settings.earphone.enabled) {
            if (orchestrator.earphoneController.handleKeyEvent(event, sourceTag = "Activity")) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    @SuppressLint("BatteryLife")
    private fun openBatteryExemptionSettings() {
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                )
            )
        }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
    }
}
