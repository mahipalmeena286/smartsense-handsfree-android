package com.smartsense.handsfree.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsense.handsfree.data.model.AppSettings
import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.ActionMappingRow
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.components.SubScreenTopBar
import com.smartsense.handsfree.ui.theme.SmartSenseColors

@Composable
fun GestureCustomizationScreen(
    state: SmartSenseUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit
) {
    val priority = state.settings.priority

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Gesture Customization",
            subtitle = "Priority Arbitration & Action Mapping",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = "Multi-Mode Priority Order") {
                Text(
                    "When multiple control systems trigger at the same time, higher-priority modes win to prevent conflicting commands.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                priority.order.forEachIndexed { index, mode ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${index + 1}",
                            fontWeight = FontWeight.ExtraBold,
                            color = SmartSenseColors.NeonGreen,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Text(
                            text = mode.label,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = index > 0,
                            onClick = {
                                onUpdateSettings { s ->
                                    val list = s.priority.order.toMutableList()
                                    val tmp = list[index - 1]
                                    list[index - 1] = list[index]
                                    list[index] = tmp
                                    s.copy(priority = s.priority.copy(order = list))
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                        }
                        IconButton(
                            enabled = index < priority.order.lastIndex,
                            onClick = {
                                onUpdateSettings { s ->
                                    val list = s.priority.order.toMutableList()
                                    val tmp = list[index + 1]
                                    list[index + 1] = list[index]
                                    list[index] = tmp
                                    s.copy(priority = s.priority.copy(order = list))
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                        }
                    }
                }

                SliderRow(
                    title = "Cross-Mode Conflict Guard",
                    valueLabel = "${priority.conflictGuardMs} ms",
                    value = priority.conflictGuardMs.toFloat(),
                    range = 150f..1200f
                ) { v ->
                    onUpdateSettings { s ->
                        s.copy(priority = s.priority.copy(conflictGuardMs = v.toLong()))
                    }
                }
            }

            SectionCard(title = "Eye Gestures") {
                EyeGesture.entries.forEach { gesture ->
                    ActionMappingRow(
                        label = gesture.label,
                        subtitle = gesture.description,
                        enabled = state.settings.eye.enabledGestures.contains(gesture),
                        onToggle = { enabled ->
                            onUpdateSettings { s ->
                                val next = if (enabled) s.eye.enabledGestures + gesture else s.eye.enabledGestures - gesture
                                s.copy(eye = s.eye.copy(enabledGestures = next))
                            }
                        },
                        selectedAction = state.settings.eye.actionMap[gesture] ?: gesture.defaultAction,
                        onActionSelected = { action ->
                            onUpdateSettings { s ->
                                s.copy(eye = s.eye.copy(actionMap = s.eye.actionMap + (gesture to action)))
                            }
                        }
                    )
                }
            }

            SectionCard(title = "Hand & Finger Gestures") {
                HandGesture.entries.forEach { gesture ->
                    ActionMappingRow(
                        label = gesture.label,
                        subtitle = if (gesture.isDynamic) "Dynamic movement" else "Static pose",
                        enabled = state.settings.hand.enabledGestures.contains(gesture),
                        onToggle = { enabled ->
                            onUpdateSettings { s ->
                                val next = if (enabled) s.hand.enabledGestures + gesture else s.hand.enabledGestures - gesture
                                s.copy(hand = s.hand.copy(enabledGestures = next))
                            }
                        },
                        selectedAction = state.settings.hand.actionMap[gesture] ?: gesture.defaultAction,
                        onActionSelected = { action ->
                            onUpdateSettings { s ->
                                s.copy(hand = s.hand.copy(actionMap = s.hand.actionMap + (gesture to action)))
                            }
                        }
                    )
                }
            }

            SectionCard(title = "Recent Multi-Mode Event Log") {
                if (state.recentEvents.isEmpty()) {
                    Text(
                        "No gestures or button events triggered yet.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.recentEvents.take(12).forEach { ev ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${ev.source.label}: ${ev.triggerLabel}",
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (ev.suppressed) "Filtered" else ev.action.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (ev.suppressed) SmartSenseColors.AmberWarn else SmartSenseColors.NeonGreen
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
