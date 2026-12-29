package com.smartsense.handsfree.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsense.handsfree.data.model.ControlMode
import androidx.compose.material.icons.rounded.Apps
import com.smartsense.handsfree.data.model.ScrollSpeedPreset
import com.smartsense.handsfree.data.model.ScrollState
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.ModeControlCard
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.components.SpeedGauge
import com.smartsense.handsfree.ui.theme.SmartSenseColors

@Composable
fun DashboardScreen(
    state: SmartSenseUiState,
    onToggleMode: (ControlMode, Boolean) -> Unit,
    onToggleScroll: () -> Unit,
    onStopAll: () -> Unit,
    onOpenEyeSettings: () -> Unit,
    onOpenEarphoneSettings: () -> Unit,
    onOpenHandSettings: () -> Unit,
    onOpenScrollSettings: () -> Unit,
    onOpenTargetApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    val isScrolling = state.scrollState == ScrollState.SCROLLING
    val isWaitingForApp = state.scrollState == ScrollState.WAITING_FOR_APP
    val isScrollArmed = isScrolling || isWaitingForApp
    val scrollPreset = ScrollSpeedPreset.fromFactor(state.activeAppSpeedFactor)

    val activeModes = buildList {
        if (state.settings.eye.enabled) add("Eye")
        if (state.settings.earphone.enabled) add("Earphone")
        if (state.settings.hand.enabled) add("Finger")
    }

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isScrolling) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top brand bar matching SmartSense mockup
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold)) {
                            append("Smart")
                        }
                        withStyle(SpanStyle(color = SmartSenseColors.NeonGreen, fontWeight = FontWeight.ExtraBold)) {
                            append("Sense")
                        }
                    },
                    fontSize = 26.sp,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "AI Hands-Free Control",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (state.permissions.allCoreGranted) {
                            SmartSenseColors.NeonGreen.copy(alpha = 0.16f)
                        } else {
                            SmartSenseColors.AmberWarn.copy(alpha = 0.18f)
                        }
                    )
                    .border(
                        1.dp,
                        if (state.permissions.allCoreGranted) SmartSenseColors.NeonGreen else SmartSenseColors.AmberWarn,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onOpenPermissions() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (state.permissions.allCoreGranted) "READY" else "SETUP",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (state.permissions.allCoreGranted) SmartSenseColors.NeonGreen else SmartSenseColors.AmberWarn
                )
            }
        }

        // Permission warning banner if core permissions missing
        if (!state.permissions.allCoreGranted) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SmartSenseColors.AmberWarn.copy(alpha = 0.14f))
                    .border(1.dp, SmartSenseColors.AmberWarn.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .clickable { onOpenPermissions() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = SmartSenseColors.AmberWarn,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Setup Required",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildList {
                            if (!state.permissions.cameraGranted) add("Camera")
                            if (!state.permissions.accessibilityEnabled) add("Accessibility")
                        }.joinToString(" & ") + " needed for hands-free control.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Fix →",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SmartSenseColors.AmberWarn
                )
            }
        }

        // 1. Eye Control Card (Electric Blue)
        ModeControlCard(
            title = "Eye Control",
            statusText = when {
                !state.settings.eye.isEnrolled -> "Setup required — tap switch to train"
                !state.settings.eye.enabled -> "Disabled (Verified ✓)"
                !state.permissions.cameraGranted -> "Camera permission needed"
                state.eyeTelemetry.faceDetected -> state.eyeTelemetry.statusText
                else -> "Waiting for face..."
            },
            detectionText = when {
                !state.settings.eye.isEnrolled -> "Enroll Req"
                state.settings.eye.enabled && state.eyeTelemetry.faceDetected -> "Eye Detected"
                else -> "Verified ✓"
            },
            permissionText = if (state.permissions.cameraGranted) "Cam OK" else "No Cam",
            permissionOk = state.permissions.cameraGranted,
            enabled = state.settings.eye.enabled,
            icon = Icons.Rounded.RemoveRedEye,
            gradientStart = SmartSenseColors.ElectricBlue,
            gradientEnd = SmartSenseColors.DeepBlue,
            onToggle = { onToggleMode(ControlMode.EYE, it) },
            onSettingsClick = onOpenEyeSettings
        )

        // 2. Earphone Control Card (Emerald Green)
        ModeControlCard(
            title = "Earphone Control",
            statusText = when {
                !state.settings.earphone.enabled -> "Disabled"
                state.earphoneState.isConnected -> "Connected: ${state.earphoneState.deviceName}"
                else -> "Ready (no headset)"
            },
            detectionText = if (state.earphoneState.detectedButtons.isNotEmpty()) {
                "${state.earphoneState.detectedButtons.size} btn detected"
            } else {
                state.earphoneState.connectionType
            },
            permissionText = if (state.permissions.bluetoothGranted) "BT OK" else "BT Req",
            permissionOk = state.permissions.bluetoothGranted,
            enabled = state.settings.earphone.enabled,
            icon = Icons.Rounded.Headphones,
            gradientStart = SmartSenseColors.EmeraldMid,
            gradientEnd = SmartSenseColors.EmeraldDark,
            onToggle = { onToggleMode(ControlMode.EARPHONE, it) },
            onSettingsClick = onOpenEarphoneSettings
        )

        // 3. Finger Control Card (Royal Violet)
        ModeControlCard(
            title = "Finger Control",
            statusText = when {
                !state.settings.hand.isEnrolled -> "Setup required — tap switch to train"
                !state.settings.hand.enabled -> "Disabled (Verified ✓)"
                !state.permissions.cameraGranted -> "Camera permission needed"
                state.handTelemetry.handDetected -> state.handTelemetry.statusText
                else -> "Matching enrolled poses..."
            },
            detectionText = when {
                !state.settings.hand.isEnrolled -> "Enroll Req"
                state.settings.hand.enabled && state.handTelemetry.handDetected -> "${state.handTelemetry.handedness} Hand"
                else -> "Verified ✓"
            },
            permissionText = if (state.permissions.cameraGranted) "Cam OK" else "No Cam",
            permissionOk = state.permissions.cameraGranted,
            enabled = state.settings.hand.enabled,
            icon = Icons.Rounded.BackHand,
            gradientStart = SmartSenseColors.VioletBright,
            gradientEnd = SmartSenseColors.VioletDeep,
            onToggle = { onToggleMode(ControlMode.FINGER, it) },
            onSettingsClick = onOpenHandSettings
        )

        // Quick Target Apps selector card (Instagram, YouTube, etc.)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, SmartSenseColors.CyanGlow.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .clickable { onOpenTargetApps() }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = "Target Apps",
                tint = SmartSenseColors.CyanGlow,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Target Apps (YouTube, Instagram...)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (state.settings.scroll.restrictToSelectedApps) {
                        "${state.settings.scroll.allowedPackages.size} selected • Auto-stops in other apps"
                    } else {
                        "All apps enabled (except SmartSense & Lockscreen)"
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Select →",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SmartSenseColors.CyanGlow
            )
        }

        // Live Status Card with Speed Gauge
        SectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = SmartSenseColors.NeonGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Live Status",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    LiveMetricRow(
                        icon = Icons.Rounded.Videocam,
                        label = "Camera:",
                        value = if (state.cameraActive) {
                            val fps = maxOf(state.eyeTelemetry.fps, state.handTelemetry.fps)
                            if (fps > 0.1f) "Active (${"%.0f".format(fps)} FPS)" else "Active (On-Device)"
                        } else "Standby",
                        valueColor = if (state.cameraActive) SmartSenseColors.NeonGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(5.dp))
                    LiveMetricRow(
                        icon = Icons.Rounded.Headphones,
                        label = "Earphone:",
                        value = if (state.earphoneState.isConnected) "Connected" else "Disconnected",
                        valueColor = if (state.earphoneState.isConnected) SmartSenseColors.NeonGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(5.dp))
                    LiveMetricRow(
                        icon = Icons.Rounded.SwapVert,
                        label = "Timer Scroll:",
                        value = when (state.scrollState) {
                            ScrollState.SCROLLING -> "AUTO TIMER ON"
                            ScrollState.WAITING_FOR_APP -> "Timer Waiting"
                            else -> "Off (AI Only)"
                        },
                        valueColor = when (state.scrollState) {
                            ScrollState.SCROLLING, ScrollState.WAITING_FOR_APP -> SmartSenseColors.AmberWarn
                            else -> SmartSenseColors.CyanGlow
                        }
                    )
                    Spacer(Modifier.height(5.dp))
                    LiveMetricRow(
                        icon = Icons.Rounded.Equalizer,
                        label = "Modes:",
                        value = if (activeModes.isEmpty()) "None active" else activeModes.joinToString(" + "),
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(Modifier.width(8.dp))

                SpeedGauge(
                    speedFactor = state.activeAppSpeedFactor,
                    label = scrollPreset.label,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenScrollSettings() }
                        .padding(4.dp)
                )
            }

            if (!state.cameraError.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.cameraError,
                    color = SmartSenseColors.CoralError,
                    fontSize = 11.sp
                )
            }
        }

        // Quick Start / Stop Controls
        val isAiActive = state.serviceRunning || isScrollArmed
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { onOpenScrollSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = "Scroll Speed",
                        tint = SmartSenseColors.CyanGlow,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Speed",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .scale(pulseScale)
                        .shadow(16.dp, CircleShape, ambientColor = SmartSenseColors.NeonGreen, spotColor = SmartSenseColors.NeonGreen)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = when {
                                    isScrollArmed -> listOf(SmartSenseColors.AmberWarn, Color(0xFFD98200))
                                    state.serviceRunning -> listOf(SmartSenseColors.ElectricBlue, SmartSenseColors.DeepBlue)
                                    else -> listOf(SmartSenseColors.NeonGreen, SmartSenseColors.EmeraldDark)
                                }
                            )
                        )
                        .border(3.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                        .clickable { onToggleScroll() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isAiActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isAiActive) "Stop" else "Start AI Control",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        isScrolling -> "Stop Timer Scroll"
                        isWaitingForApp -> "Timer Waiting"
                        state.serviceRunning -> "AI Control Active"
                        else -> "Start AI Control"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { onStopAll() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Stop All",
                        tint = SmartSenseColors.CoralError,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Stop",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Recent live event preview
        state.recentEvents.firstOrNull()?.let { latest ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (latest.suppressed) SmartSenseColors.AmberWarn else SmartSenseColors.NeonGreen)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Last: ${latest.source.label} • ${latest.triggerLabel} → ${latest.action.label}" +
                        if (latest.suppressed) " (filtered)" else "",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun LiveMetricRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueColor: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
    }
}
