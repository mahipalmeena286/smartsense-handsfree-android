package com.smartsense.handsfree.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsense.handsfree.data.model.AppSettings
import com.smartsense.handsfree.data.model.EarphoneButton
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.ActionMappingRow
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.components.StatusRow
import com.smartsense.handsfree.ui.components.SubScreenTopBar
import com.smartsense.handsfree.ui.i18n.LocalStrings
import com.smartsense.handsfree.ui.theme.SmartSenseColors

@Composable
fun EarphoneConfigScreen(
    state: SmartSenseUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRefreshDevices: () -> Unit,
    onAcquireBtFocus: () -> Unit,
    onTriggerFallbackButton: (EarphoneButton) -> Unit,
    onBack: () -> Unit
) {
    val str = LocalStrings.current
    val ear = state.settings.earphone
    val conn = state.earphoneState

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = str.earphoneControl,
            subtitle = str.earphoneSub,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Connection status & live Bluetooth diagnostics
            SectionCard(title = str.connDiagnosticsTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (conn.isBluetooth) Icons.Rounded.BluetoothAudio else Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = if (conn.isConnected) SmartSenseColors.NeonGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conn.deviceName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = conn.connectionType,
                            fontSize = 12.sp,
                            color = if (conn.isConnected) SmartSenseColors.NeonGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onRefreshDevices) {
                        Icon(Icons.Rounded.Refresh, contentDescription = str.rescanEarphonesBtn)
                    }
                }
                Spacer(Modifier.height(8.dp))
                StatusRow(
                    str.accKeyHookLabel,
                    if (state.permissions.accessibilityEnabled) str.active else str.inactive,
                    if (state.permissions.accessibilityEnabled) SmartSenseColors.NeonGreen else SmartSenseColors.CoralError
                )
                StatusRow(
                    str.serviceRunningLabel,
                    if (state.serviceRunning) str.yes else str.no,
                    if (state.serviceRunning) SmartSenseColors.NeonGreen else SmartSenseColors.AmberWarn
                )
                StatusRow(
                    str.btFocusLabel,
                    if (conn.mediaFocusActive) str.active else str.inactive,
                    if (conn.mediaFocusActive) SmartSenseColors.NeonGreen else SmartSenseColors.AmberWarn
                )
                StatusRow(str.lastBtnClassified, conn.lastButtonLabel, SmartSenseColors.CyanGlow)
                StatusRow(str.lastRawSignal, conn.lastRawKeyEvent, MaterialTheme.colorScheme.onSurface)
                StatusRow(
                    str.detectedOnHardware,
                    if (conn.detectedButtons.isEmpty()) str.pressHeadsetToDetect else "${conn.detectedButtons.size} / ${EarphoneButton.entries.size}",
                    if (conn.detectedButtons.isNotEmpty()) SmartSenseColors.NeonGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (conn.recentRawEvents.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = str.recentHardwareEvents,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    conn.recentRawEvents.take(5).forEach { entry ->
                        Text(
                            text = entry,
                            fontSize = 11.sp,
                            color = SmartSenseColors.CyanGlow
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onAcquireBtFocus,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.ElectricBlue)
                ) {
                    Text(str.acquireBtFocusBtn, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Hardware Detection Matrix & Timing
            SectionCard(title = str.buttonDetectionTimingTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(str.holdBtFocusTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(str.holdBtFocusSub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = ear.keepButtonFocus,
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(earphone = it.earphone.copy(keepButtonFocus = v)) }
                            if (v) onAcquireBtFocus()
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(str.monitorVolumeKeys, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = ear.trackVolumeKeys,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(earphone = it.earphone.copy(trackVolumeKeys = v)) } }
                    )
                }

                SliderRow(
                    title = str.multiPressWindow,
                    valueLabel = "${ear.multiTapWindowMs} ms",
                    value = ear.multiTapWindowMs.toFloat(),
                    range = 250f..700f
                ) { v -> onUpdateSettings { it.copy(earphone = it.earphone.copy(multiTapWindowMs = v.toLong())) } }

                SliderRow(
                    title = str.longPressThreshold,
                    valueLabel = "${ear.longPressMs} ms",
                    value = ear.longPressMs.toFloat(),
                    range = 400f..1200f
                ) { v -> onUpdateSettings { it.copy(earphone = it.earphone.copy(longPressMs = v.toLong())) } }
            }

            // Custom Button Mapping
            SectionCard(title = str.customButtonMapping) {
                EarphoneButton.entries.forEach { btn ->
                    val detected = conn.detectedButtons.contains(btn)
                    ActionMappingRow(
                        label = str.earphoneButton(btn) + if (detected) " ✓" else "",
                        subtitle = str.earphoneNote(btn),
                        enabled = ear.enabledButtons.contains(btn),
                        onToggle = { enabled ->
                            onUpdateSettings { s ->
                                val next = if (enabled) s.earphone.enabledButtons + btn else s.earphone.enabledButtons - btn
                                s.copy(earphone = s.earphone.copy(enabledButtons = next))
                            }
                        },
                        selectedAction = ear.actionMap[btn] ?: btn.defaultAction,
                        onActionSelected = { action ->
                            onUpdateSettings { s ->
                                s.copy(earphone = s.earphone.copy(actionMap = s.earphone.actionMap + (btn to action)))
                            }
                        }
                    )
                }
            }

            // Fallback Controls Pad (for headsets with restricted firmware)
            SectionCard(title = str.fallbackControlsTitle) {
                Text(
                    str.fallbackControlsDesc,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EarphoneButton.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { btn ->
                                OutlinedButton(
                                    onClick = { onTriggerFallbackButton(btn) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(str.earphoneButton(btn), fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Android / Hardware Restrictions Notice
            SectionCard(title = str.hardwareLimitsTitle) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = SmartSenseColors.CyanGlow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = str.hardwareLimitsDesc,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onRefreshDevices,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.EmeraldMid)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(str.rescanEarphonesBtn, color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
