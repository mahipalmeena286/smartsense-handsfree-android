package com.smartsense.handsfree.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import com.smartsense.handsfree.data.model.ScrollDirection
import com.smartsense.handsfree.data.model.ScrollSpeedPreset
import com.smartsense.handsfree.data.model.ScrollState
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.components.SpeedGauge
import com.smartsense.handsfree.ui.components.SubScreenTopBar
import com.smartsense.handsfree.ui.i18n.LocalStrings
import com.smartsense.handsfree.ui.theme.SmartSenseColors

@Composable
fun ScrollSettingsScreen(
    state: SmartSenseUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onStartScroll: () -> Unit,
    onPauseScroll: () -> Unit,
    onStopScroll: () -> Unit,
    onBack: () -> Unit
) {
    val str = LocalStrings.current
    val scroll = state.settings.scroll
    val preset = ScrollSpeedPreset.fromFactor(scroll.speedFactor)

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = str.scrollSettingsTitle,
            subtitle = str.scrollSub,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = str.optionalAutoTimerTitle) {
                Text(
                    str.optionalAutoTimerNote,
                    fontSize = 11.sp,
                    color = SmartSenseColors.AmberWarn
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${str.statusPrefix} ${str.scrollState(state.scrollState)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (state.scrollState == ScrollState.SCROLLING) SmartSenseColors.NeonGreen else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (!state.activePackage.isNullOrBlank()) {
                                "${str.lastAppPrefix} ${state.activePackage}"
                            } else {
                                "${str.activeProfilePrefix} ${str.scrollPreset(preset)}"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SpeedGauge(speedFactor = scroll.speedFactor, label = str.scrollPreset(preset))
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onStartScroll,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.EmeraldMid)
                    ) { Text(str.start, color = Color.White) }
                    OutlinedButton(onClick = onPauseScroll, modifier = Modifier.weight(1f)) { Text(str.pause) }
                    OutlinedButton(onClick = onStopScroll, modifier = Modifier.weight(1f)) { Text(str.stop) }
                }
            }

            SectionCard(title = str.globalSpeedDirTitle) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScrollSpeedPreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = { onUpdateSettings { s -> s.copy(scroll = s.scroll.copy(speedFactor = p.speedFactor)) } },
                            label = { Text(str.scrollPreset(p), fontSize = 12.sp) }
                        )
                    }
                }

                SliderRow(
                    title = str.fineSpeed,
                    valueLabel = "${(scroll.speedFactor * 100).toInt()}% (${str.scrollPreset(preset)})",
                    value = scroll.speedFactor,
                    range = 0.1f..1.0f
                ) { v -> onUpdateSettings { s -> s.copy(scroll = s.scroll.copy(speedFactor = v)) } }

                Spacer(Modifier.height(4.dp))
                Text(str.defaultScrollDir, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScrollDirection.entries.forEach { dir ->
                        FilterChip(
                            selected = scroll.direction == dir,
                            onClick = { onUpdateSettings { s -> s.copy(scroll = s.scroll.copy(direction = dir)) } },
                            label = { Text("${str.scrollDirPrefix} ${str.scrollDirection(dir)}") }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(str.smoothAccelTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(str.smoothAccelSub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = scroll.smoothAcceleration,
                        onCheckedChange = { v -> onUpdateSettings { s -> s.copy(scroll = s.scroll.copy(smoothAcceleration = v)) } }
                    )
                }
            }

            SectionCard(title = str.safetyControlsTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(str.onlyScrollSelected, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${scroll.allowedPackages.size} ${str.selectedAutoStopSuffix}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = scroll.restrictToSelectedApps,
                        onCheckedChange = { v -> onUpdateSettings { s -> s.copy(scroll = s.scroll.copy(restrictToSelectedApps = v)) } }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(str.pauseScreenOffTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(str.pauseScreenOffSub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = scroll.pauseOnScreenOff,
                        onCheckedChange = { v -> onUpdateSettings { s -> s.copy(scroll = s.scroll.copy(pauseOnScreenOff = v)) } }
                    )
                }
                SliderRow(
                    title = str.autoStopTimer,
                    valueLabel = "${scroll.maxAutoScrollMinutes} min",
                    value = scroll.maxAutoScrollMinutes.toFloat(),
                    range = 1f..60f
                ) { v ->
                    onUpdateSettings { s -> s.copy(scroll = s.scroll.copy(maxAutoScrollMinutes = v.toInt().coerceIn(1, 60))) }
                }
            }

            SectionCard(title = str.perAppSpeedsTitle) {
                Text(
                    str.perAppSpeedsDesc,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                scroll.perAppProfiles.forEachIndexed { idx, profile ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.appName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    "${profile.packageName} • ${str.scrollPreset(ScrollSpeedPreset.fromFactor(profile.speedFactor))}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = profile.enabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { s ->
                                        val updated = s.scroll.perAppProfiles.toMutableList()
                                        updated[idx] = profile.copy(enabled = enabled)
                                        s.copy(scroll = s.scroll.copy(perAppProfiles = updated))
                                    }
                                }
                            )
                        }
                        if (profile.enabled) {
                            Slider(
                                value = profile.speedFactor,
                                valueRange = 0.1f..1.0f,
                                onValueChange = { speed ->
                                    onUpdateSettings { s ->
                                        val updated = s.scroll.perAppProfiles.toMutableList()
                                        updated[idx] = profile.copy(speedFactor = speed)
                                        s.copy(scroll = s.scroll.copy(perAppProfiles = updated))
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
