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
    val ear = state.settings.earphone
    val conn = state.earphoneState

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Earphone Control",
            subtitle = "Wired, USB-C, Bluetooth & TWS MediaSession",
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
            SectionCard(title = "Connection & Live Signal Diagnostics") {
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
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh devices")
                    }
                }
                Spacer(Modifier.height(8.dp))
                StatusRow(
                    "Accessibility Key Hook",
                    if (state.permissions.accessibilityEnabled) "Active" else "OFF (Enable in Permissions)",
                    if (state.permissions.accessibilityEnabled) SmartSenseColors.NeonGreen else SmartSenseColors.CoralError
                )
                StatusRow(
                    "Service Running",
                    if (state.serviceRunning) "Yes" else "No (Tap Acquire below)",
                    if (state.serviceRunning) SmartSenseColors.NeonGreen else SmartSenseColors.AmberWarn
                )
                StatusRow(
                    "BT Button Focus",
                    if (conn.mediaFocusActive) "Active (Ready)" else "Inactive — tap Acquire",
                    if (conn.mediaFocusActive) SmartSenseColors.NeonGreen else SmartSenseColors.AmberWarn
                )
                StatusRow("Last Button Classified", conn.lastButtonLabel, SmartSenseColors.CyanGlow)
                StatusRow("Last Raw Hardware Signal", conn.lastRawKeyEvent, MaterialTheme.colorScheme.onSurface)
                StatusRow(
                    "Detected On This Hardware",
                    if (conn.detectedButtons.isEmpty()) "Press headset buttons to detect" else "${conn.detectedButtons.size} / ${EarphoneButton.entries.size}",
                    if (conn.detectedButtons.isNotEmpty()) SmartSenseColors.NeonGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (conn.recentRawEvents.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Recent Hardware Events:",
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
                    Text("Acquire Bluetooth Button Focus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Hardware Detection Matrix & Timing
            SectionCard(title = "Button Detection & Timing") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hold Bluetooth Button Focus", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Keeps MediaSession active so TWS earbuds route taps here", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text("Monitor Volume + / - Keys", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = ear.trackVolumeKeys,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(earphone = it.earphone.copy(trackVolumeKeys = v)) } }
                    )
                }

                SliderRow(
                    title = "Multi-Press Window (Double/Triple)",
                    valueLabel = "${ear.multiTapWindowMs} ms",
                    value = ear.multiTapWindowMs.toFloat(),
                    range = 250f..700f
                ) { v -> onUpdateSettings { it.copy(earphone = it.earphone.copy(multiTapWindowMs = v.toLong())) } }

                SliderRow(
                    title = "Long-Press Threshold",
                    valueLabel = "${ear.longPressMs} ms",
                    value = ear.longPressMs.toFloat(),
                    range = 400f..1200f
                ) { v -> onUpdateSettings { it.copy(earphone = it.earphone.copy(longPressMs = v.toLong())) } }
            }

            // Custom Button Mapping
            SectionCard(title = "Custom Button Mapping") {
                EarphoneButton.entries.forEach { btn ->
                    val detected = conn.detectedButtons.contains(btn)
                    ActionMappingRow(
                        label = btn.label + if (detected) " ✓" else "",
                        subtitle = btn.hardwareNote,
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
            SectionCard(title = "Fallback Controls (Direct Trigger)") {
                Text(
                    "If your earphone firmware blocks double, triple, or long presses, trigger any mapped action directly here or test your mapping:",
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
                                    Text(btn.label, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Android / Hardware Restrictions Notice
            SectionCard(title = "Hardware & Android Limitations") {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = SmartSenseColors.CyanGlow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Android and earphone manufacturers (especially TWS earbuds) may reserve triple-press or long-press for voice assistants, ANC switching, or vendor apps. When another media app holds audio focus, Android may route media buttons to that app instead. Buttons actually received from your headset appear with a checkmark above.",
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
                Text("Re-Scan Connected Earphones", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
