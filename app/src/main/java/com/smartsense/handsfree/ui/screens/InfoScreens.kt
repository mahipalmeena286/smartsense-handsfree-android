package com.smartsense.handsfree.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsense.handsfree.BuildConfig
import com.smartsense.handsfree.data.model.AppSettings
import com.smartsense.handsfree.data.model.AppThemeMode
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.PermissionStatusCard
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.components.StatusRow
import com.smartsense.handsfree.ui.components.SubScreenTopBar
import com.smartsense.handsfree.ui.theme.SmartSenseColors

@Composable
fun CalibrateHubScreen(
    state: SmartSenseUiState,
    onOpenEyeEnroll: () -> Unit,
    onOpenHandEnroll: () -> Unit,
    onOpenEyeCalibration: () -> Unit,
    onOpenHandCalibration: () -> Unit,
    onOpenEarphoneConfig: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Calibrate & Train",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Train your exact eye blinks & hand poses (fingerprint-style) before enabling control.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NavTileCard(
            icon = Icons.Rounded.Fingerprint,
            iconTint = if (state.settings.eye.isEnrolled) SmartSenseColors.NeonGreen else SmartSenseColors.ElectricBlue,
            title = "Train Eye Blink (Required)",
            subtitle = if (state.settings.eye.isEnrolled) "Verified ✓ • Tap to re-record your blink" else "Not enrolled • Complete 4-step scan to unlock",
            onClick = onOpenEyeEnroll
        )

        NavTileCard(
            icon = Icons.Rounded.Fingerprint,
            iconTint = if (state.settings.hand.isEnrolled) SmartSenseColors.NeonGreen else SmartSenseColors.VioletBright,
            title = "Train Hand Poses (Required)",
            subtitle = if (state.settings.hand.isEnrolled) {
                "Verified ✓ • ${state.settings.hand.enrolledTemplates.size} poses remembered"
            } else {
                "Not enrolled • Complete 4-step scan to unlock"
            },
            onClick = onOpenHandEnroll
        )

        NavTileCard(
            icon = Icons.Rounded.RemoveRedEye,
            iconTint = SmartSenseColors.ElectricBlue,
            title = "Eye Sensitivity & Settings",
            subtitle = if (state.settings.eye.isCalibrated) "Calibrated • EAR baseline saved" else "Fine-tune blink sensitivity & mappings",
            onClick = onOpenEyeCalibration
        )

        NavTileCard(
            icon = Icons.Rounded.BackHand,
            iconTint = SmartSenseColors.VioletBright,
            title = "Hand Gesture Settings",
            subtitle = if (state.settings.hand.isCalibrated) "Calibrated • Template + 12 gestures" else "Inspect skeleton & gesture thresholds",
            onClick = onOpenHandCalibration
        )

        NavTileCard(
            icon = Icons.Rounded.Headphones,
            iconTint = SmartSenseColors.EmeraldMid,
            title = "Earphone Button Tester",
            subtitle = "${state.earphoneState.connectionType} • ${state.earphoneState.detectedButtons.size} button(s) detected",
            onClick = onOpenEarphoneConfig
        )

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun SettingsHubScreen(
    state: SmartSenseUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenTargetApps: () -> Unit,
    onOpenScrollSettings: () -> Unit,
    onOpenGestureCustomization: () -> Unit,
    onOpenEarphoneConfig: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        SectionCard(title = "Appearance") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.settings.themeMode == mode,
                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                        label = { Text(mode.label) }
                    )
                }
            }
        }

        SectionCard(title = "Experience") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Floating Status Indicator", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Show compact pill with Pause & Stop buttons over other apps", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = state.settings.priority.showFloatingIndicator,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(priority = it.priority.copy(showFloatingIndicator = v)) } }
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Haptic Feedback", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Subtle vibration when a gesture triggers an action", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = state.settings.priority.hapticFeedback,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(priority = it.priority.copy(hapticFeedback = v)) } }
                )
            }
        }

        NavTileCard(Icons.Rounded.Apps, SmartSenseColors.CyanGlow, "Target Apps", "Select Instagram, YouTube, Chrome & more", onOpenTargetApps)
        NavTileCard(Icons.Rounded.Speed, SmartSenseColors.ElectricBlue, "Scroll Settings", "Speed presets, safety timer & screen-off pause", onOpenScrollSettings)
        NavTileCard(Icons.Rounded.Tune, SmartSenseColors.VioletBright, "Gesture Customization", "Priority order, conflict guard & remapping", onOpenGestureCustomization)
        NavTileCard(Icons.Rounded.Headphones, SmartSenseColors.EmeraldMid, "Earphone Configuration", "Headset detection & custom button mapping", onOpenEarphoneConfig)
        NavTileCard(Icons.Rounded.Security, SmartSenseColors.AmberWarn, "Permissions Setup", "Accessibility, Camera, Bluetooth & Battery", onOpenPermissions)
        NavTileCard(Icons.Rounded.Lock, SmartSenseColors.NeonGreen, "Privacy & Data", "100% on-device processing controls", onOpenPrivacy)
        NavTileCard(Icons.Rounded.Info, SmartSenseColors.CyanGlow, "About SmartSense", "Version, AI architecture & limitations", onOpenAbout)

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun PermissionsScreen(
    state: SmartSenseUiState,
    onRequestAccessibility: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestBluetooth: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val p = state.permissions

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Permissions",
            subtitle = "System access required for hands-free control",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PermissionStatusCard(
                title = "Accessibility Service",
                description = "Performs smooth scrolling and global navigation (Back, Home, Recents) in compatible apps.",
                granted = p.accessibilityEnabled,
                required = true,
                buttonLabel = "Open Accessibility Settings",
                onRequest = onRequestAccessibility
            )

            PermissionStatusCard(
                title = "Camera Permission",
                description = "Used exclusively on-device by MediaPipe for real-time eye blink and hand gesture detection.",
                granted = p.cameraGranted,
                required = true,
                buttonLabel = "Allow Camera",
                onRequest = onRequestCamera
            )

            PermissionStatusCard(
                title = "Notifications (Android 13+)",
                description = "Displays the persistent SmartSense active service status with quick Pause and Stop buttons.",
                granted = p.notificationsGranted,
                required = false,
                buttonLabel = "Allow Notifications",
                onRequest = onRequestNotifications
            )

            PermissionStatusCard(
                title = "Bluetooth Connect (Android 12+)",
                description = "Detects connected Bluetooth earphones and TWS earbuds for hardware status display.",
                granted = p.bluetoothGranted,
                required = false,
                buttonLabel = "Allow Bluetooth",
                onRequest = onRequestBluetooth
            )

            PermissionStatusCard(
                title = "Display Over Other Apps",
                description = "Shows the small floating eye/hand tracking status indicator while using other apps.",
                granted = p.overlayGranted,
                required = false,
                buttonLabel = "Grant Overlay Permission",
                onRequest = onRequestOverlay
            )

            PermissionStatusCard(
                title = "Battery Optimization Guidance",
                description = "Excluding SmartSense from aggressive battery killing improves background stability for eye tracking & scrolling.",
                granted = p.batteryOptimizationIgnored,
                required = false,
                buttonLabel = "Open Battery Exemption",
                onRequest = onRequestBatteryExemption
            )

            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.BatterySaver, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Refresh Permission Status")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun PrivacyScreen(
    state: SmartSenseUiState,
    onResetCalibration: () -> Unit,
    onResetAllData: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Privacy",
            subtitle = "100% On-Device Computer Vision",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = "On-Device Privacy Guarantee") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SmartSenseColors.NeonGreen, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Your camera never leaves your phone.",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "• Camera frames are analyzed in memory using bundled MediaPipe Face & Hand Landmarker models.\n" +
                        "• SmartSense does NOT request INTERNET permission for inference and uploads zero video or photos.\n" +
                        "• Facial images and biometric photos are never written to disk.\n" +
                        "• Android cloud backup is disabled so local settings stay on your device.\n" +
                        "• Camera processing stops completely whenever Eye Control and Finger Control are turned off.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }

            SectionCard(title = "Live Sensor Status") {
                StatusRow(
                    "Camera Active",
                    if (state.cameraActive) "Yes (on-device)" else "No (released)",
                    if (state.cameraActive) SmartSenseColors.AmberWarn else SmartSenseColors.NeonGreen
                )
                StatusRow(
                    "Floating Indicator",
                    if (state.floatingIndicatorActive) "Visible" else "Hidden",
                    MaterialTheme.colorScheme.onSurface
                )
            }

            SectionCard(title = "Local Data Controls") {
                OutlinedButton(
                    onClick = onResetCalibration,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Eye & Hand Calibration")
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onResetAllData,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.CoralError)
                ) {
                    Text("Reset All Local Settings", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun AboutScreen(
    onOpenPrivacy: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "About SmartSense",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        SectionCard(title = "SmartSense – AI Hands-Free Control") {
            StatusRow("Version", BuildConfig.VERSION_NAME, SmartSenseColors.NeonGreen)
            StatusRow("Package", BuildConfig.APPLICATION_ID, MaterialTheme.colorScheme.onSurface)
            StatusRow("AI Runtime", "MediaPipe Tasks Vision (On-Device)", SmartSenseColors.CyanGlow)
            StatusRow("Models Bundled", "face_landmarker.task + hand_landmarker.task", MaterialTheme.colorScheme.onSurface)
            StatusRow("Architecture", "Kotlin • Compose • CameraX • Accessibility", MaterialTheme.colorScheme.onSurface)
        }

        SectionCard(title = "Three Independent Control Systems") {
            Text(
                "1. Eye & Eyelid Gesture Control — Real-time Face Landmarker fusing eye blendshapes and Eye Aspect Ratio (EAR) with anti-false-blink filtering.\n\n" +
                    "2. Earphone & Headphone Control — MediaSession & AudioDeviceCallback supporting wired, USB-C, Bluetooth, and compatible TWS media buttons.\n\n" +
                    "3. AI Finger & Hand Gesture Control — Real-time 21-point Hand Landmarker supporting 8 static poses and 4 dynamic directional swipes.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 19.sp
            )
        }

        SectionCard(title = "Compatibility & Limitations") {
            Text(
                "• Compatible with standard scrollable Android apps (YouTube, Instagram, Facebook, Chrome, Firefox, PDF readers) when AccessibilityService is enabled.\n" +
                    "• Some secure apps (e.g. banking/DRM screens) block accessibility gestures for security.\n" +
                    "• Certain Bluetooth/TWS earbuds intercept triple-press, long-press, or volume keys in firmware.\n" +
                    "• Low lighting, thick glare on glasses, or extreme camera angles can reduce AI landmark confidence.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onOpenPermissions, modifier = Modifier.weight(1f)) {
                Text("Permissions")
            }
            OutlinedButton(onClick = onOpenPrivacy, modifier = Modifier.weight(1f)) {
                Text("Privacy")
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun NavTileCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    SectionCard(modifier = Modifier.clickable { onClick() }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
