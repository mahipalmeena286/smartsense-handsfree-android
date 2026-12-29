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
import com.smartsense.handsfree.data.model.AppLanguage
import com.smartsense.handsfree.data.model.AppSettings
import com.smartsense.handsfree.data.model.AppThemeMode
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.PermissionStatusCard
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.components.StatusRow
import com.smartsense.handsfree.ui.components.SubScreenTopBar
import com.smartsense.handsfree.ui.i18n.LocalStrings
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
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = s.calibrateTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = s.calibrateSubtitle,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NavTileCard(
            icon = Icons.Rounded.Fingerprint,
            iconTint = if (state.settings.eye.isEnrolled) SmartSenseColors.NeonGreen else SmartSenseColors.ElectricBlue,
            title = s.trainEyeTitle,
            subtitle = if (state.settings.eye.isEnrolled) s.trainEyeDoneSub else s.trainEyePendingSub,
            onClick = onOpenEyeEnroll
        )

        NavTileCard(
            icon = Icons.Rounded.Fingerprint,
            iconTint = if (state.settings.hand.isEnrolled) SmartSenseColors.NeonGreen else SmartSenseColors.VioletBright,
            title = s.trainHandTitle,
            subtitle = if (state.settings.hand.isEnrolled) {
                "${s.verifiedBadge} • ${state.settings.hand.enrolledTemplates.size} ${s.trainHandDoneSubSuffix}"
            } else {
                s.trainHandPendingSub
            },
            onClick = onOpenHandEnroll
        )

        NavTileCard(
            icon = Icons.Rounded.RemoveRedEye,
            iconTint = SmartSenseColors.ElectricBlue,
            title = s.eyeSettingsTileTitle,
            subtitle = if (state.settings.eye.isCalibrated) s.eyeSettingsTileCalSub else s.eyeSettingsTileUncalSub,
            onClick = onOpenEyeCalibration
        )

        NavTileCard(
            icon = Icons.Rounded.BackHand,
            iconTint = SmartSenseColors.VioletBright,
            title = s.handSettingsTileTitle,
            subtitle = if (state.settings.hand.isCalibrated) s.handSettingsTileCalSub else s.handSettingsTileUncalSub,
            onClick = onOpenHandCalibration
        )

        NavTileCard(
            icon = Icons.Rounded.Headphones,
            iconTint = SmartSenseColors.EmeraldMid,
            title = s.earphoneTesterTitle,
            subtitle = "${state.earphoneState.connectionType} • ${state.earphoneState.detectedButtons.size} ${s.btnDetectedSuffix}",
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
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = s.settingsTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        SectionCard(title = s.languageSectionTitle) {
            Text(
                text = s.languageSectionHint,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = state.settings.language == lang,
                        onClick = { onUpdateSettings { it.copy(language = lang) } },
                        label = { Text(lang.label, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }
        }

        SectionCard(title = s.appearanceTitle) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.settings.themeMode == mode,
                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                        label = { Text(s.themeMode(mode)) }
                    )
                }
            }
        }

        SectionCard(title = s.experienceTitle) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.floatingIndicatorTitle, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(s.floatingIndicatorSub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text(s.hapticFeedbackTitle, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(s.hapticFeedbackSub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = state.settings.priority.hapticFeedback,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(priority = it.priority.copy(hapticFeedback = v)) } }
                )
            }
        }

        NavTileCard(Icons.Rounded.Apps, SmartSenseColors.CyanGlow, s.targetAppsTitle, s.targetAppsSubtitle, onOpenTargetApps)
        NavTileCard(Icons.Rounded.Speed, SmartSenseColors.ElectricBlue, s.scrollSettingsTitle, s.scrollSettingsSub, onOpenScrollSettings)
        NavTileCard(Icons.Rounded.Tune, SmartSenseColors.VioletBright, s.gestureCustomTitle, s.gestureCustomSub, onOpenGestureCustomization)
        NavTileCard(Icons.Rounded.Headphones, SmartSenseColors.EmeraldMid, s.earphoneConfigTitle, s.earphoneConfigSub, onOpenEarphoneConfig)
        NavTileCard(Icons.Rounded.Security, SmartSenseColors.AmberWarn, s.permissionsSetupTitle, s.permissionsSetupSub, onOpenPermissions)
        NavTileCard(Icons.Rounded.Lock, SmartSenseColors.NeonGreen, s.privacyDataTitle, s.privacyDataSub, onOpenPrivacy)
        NavTileCard(Icons.Rounded.Info, SmartSenseColors.CyanGlow, s.aboutTitle, s.aboutSub, onOpenAbout)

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
    val s = LocalStrings.current

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = s.permissionsTitle,
            subtitle = s.permissionsSub,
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
                title = s.permAccTitle,
                description = s.permAccDesc,
                granted = p.accessibilityEnabled,
                required = true,
                buttonLabel = s.permAccBtn,
                onRequest = onRequestAccessibility
            )

            PermissionStatusCard(
                title = s.permCamTitle,
                description = s.permCamDesc,
                granted = p.cameraGranted,
                required = true,
                buttonLabel = s.permCamBtn,
                onRequest = onRequestCamera
            )

            PermissionStatusCard(
                title = s.permNotifTitle,
                description = s.permNotifDesc,
                granted = p.notificationsGranted,
                required = false,
                buttonLabel = s.permNotifBtn,
                onRequest = onRequestNotifications
            )

            PermissionStatusCard(
                title = s.permBtTitle,
                description = s.permBtDesc,
                granted = p.bluetoothGranted,
                required = false,
                buttonLabel = s.permBtBtn,
                onRequest = onRequestBluetooth
            )

            PermissionStatusCard(
                title = s.permOverlayTitle,
                description = s.permOverlayDesc,
                granted = p.overlayGranted,
                required = false,
                buttonLabel = s.permOverlayBtn,
                onRequest = onRequestOverlay
            )

            PermissionStatusCard(
                title = s.permBatteryTitle,
                description = s.permBatteryDesc,
                granted = p.batteryOptimizationIgnored,
                required = false,
                buttonLabel = s.permBatteryBtn,
                onRequest = onRequestBatteryExemption
            )

            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.BatterySaver, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.refreshPermBtn)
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
    val s = LocalStrings.current
    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = s.privacyTitle,
            subtitle = s.privacySub,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = s.privacyGuaranteeTitle) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SmartSenseColors.NeonGreen, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = s.privacyHeadline,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    s.privacyBullets,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }

            SectionCard(title = s.liveSensorStatus) {
                StatusRow(
                    s.cameraActiveLabel,
                    if (state.cameraActive) s.yesOnDevice else s.noReleased,
                    if (state.cameraActive) SmartSenseColors.AmberWarn else SmartSenseColors.NeonGreen
                )
                StatusRow(
                    s.floatingIndicatorLabel,
                    if (state.floatingIndicatorActive) s.visible else s.hidden,
                    MaterialTheme.colorScheme.onSurface
                )
            }

            SectionCard(title = s.localDataControls) {
                OutlinedButton(
                    onClick = onResetCalibration,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.resetCalBtn)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onResetAllData,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.CoralError)
                ) {
                    Text(s.resetAllBtn, color = Color.White)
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
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = s.aboutHeading,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        SectionCard(title = "SmartSense – ${s.appSubtitle}") {
            StatusRow(s.versionLabel, BuildConfig.VERSION_NAME, SmartSenseColors.NeonGreen)
            StatusRow(s.packageLabel, BuildConfig.APPLICATION_ID, MaterialTheme.colorScheme.onSurface)
            StatusRow(s.aiRuntimeLabel, "MediaPipe Tasks Vision (On-Device)", SmartSenseColors.CyanGlow)
            StatusRow(s.modelsBundledLabel, "face_landmarker.task + hand_landmarker.task", MaterialTheme.colorScheme.onSurface)
            StatusRow(s.archLabel, "Kotlin • Compose • CameraX • Accessibility", MaterialTheme.colorScheme.onSurface)
        }

        SectionCard(title = s.threeSystemsTitle) {
            Text(
                s.threeSystemsBody,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 19.sp
            )
        }

        SectionCard(title = s.compatLimitsTitle) {
            Text(
                s.compatLimitsBody,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onOpenPermissions, modifier = Modifier.weight(1f)) {
                Text(s.permissionsTitle)
            }
            OutlinedButton(onClick = onOpenPrivacy, modifier = Modifier.weight(1f)) {
                Text(s.privacyTitle)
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
