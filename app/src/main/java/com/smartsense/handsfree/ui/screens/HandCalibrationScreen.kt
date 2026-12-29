package com.smartsense.handsfree.ui.screens

import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.smartsense.handsfree.data.model.AppSettings
import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.HandTelemetry
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.ActionMappingRow
import com.smartsense.handsfree.ui.components.HandSkeletonOverlay
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.components.StatusRow
import com.smartsense.handsfree.ui.components.SubScreenTopBar
import com.smartsense.handsfree.ui.theme.SmartSenseColors
import com.smartsense.handsfree.vision.CameraTrackingManager
import com.smartsense.handsfree.vision.HandGestureClassifier

@Composable
fun HandCalibrationScreen(
    state: SmartSenseUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onLocalHandTelemetry: (HandTelemetry) -> Unit,
    onCalibrationModeChanged: (Boolean) -> Unit,
    onRequestCameraPermission: () -> Unit,
    onOpenEnroll: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val handSettings = state.settings.hand

    var liveTelemetry by remember { mutableStateOf(state.handTelemetry) }
    var lastTriggered by remember { mutableStateOf("None yet") }
    var localCameraError by remember { mutableStateOf<String?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val localCameraManager = remember {
        CameraTrackingManager(
            context = context,
            eyeSettingsProvider = { state.settings.eye },
            handSettingsProvider = { state.settings.hand },
            onEyeTelemetry = {},
            onHandTelemetry = { t ->
                liveTelemetry = t
                onLocalHandTelemetry(t)
            },
            onEyeGesture = {},
            onHandGesture = { g -> lastTriggered = g.label },
            onCameraStateChanged = { _, err -> localCameraError = err }
        )
    }

    DisposableEffect(Unit) {
        onCalibrationModeChanged(true)
        onDispose {
            localCameraManager.release()
            onCalibrationModeChanged(false)
        }
    }

    LaunchedEffect(state.permissions.cameraGranted, previewViewRef) {
        val pv = previewViewRef
        if (state.permissions.cameraGranted && pv != null) {
            localCameraManager.updateRequirements(
                lifecycleOwner = lifecycleOwner,
                needEye = false,
                needHand = true,
                calibrationPreview = pv
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Hand Gesture Calibration",
            subtitle = "MediaPipe Hand Landmarker • 21 Landmarks",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Camera Preview + 21-point Hand Skeleton
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black)
                    .border(
                        2.dp,
                        if (liveTelemetry.handDetected) SmartSenseColors.NeonGreen else SmartSenseColors.VioletBright,
                        RoundedCornerShape(22.dp)
                    )
            ) {
                if (state.permissions.cameraGranted) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                previewViewRef = this
                            }
                        }
                    )
                    HandSkeletonOverlay(
                        landmarks = liveTelemetry.landmarks,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${liveTelemetry.statusText} • ${"%.1f".format(liveTelemetry.fps)} FPS",
                            color = if (liveTelemetry.handDetected) SmartSenseColors.NeonGreen else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Front camera permission is required for live hand gesture tracking.",
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onRequestCameraPermission) {
                            Text("Grant Camera Permission")
                        }
                    }
                }
            }

            if (!localCameraError.isNullOrBlank()) {
                Text(localCameraError!!, color = SmartSenseColors.CoralError, fontSize = 12.sp)
            }

            // Fingerprint-Style Hand Enrollment Card
            SectionCard(title = "Fingerprint-Style Setup") {
                Text(
                    text = if (handSettings.isEnrolled) {
                        "Verified ✓ — ${handSettings.enrolledTemplates.size} custom hand pose templates remembered on-device."
                    } else {
                        "Required before Finger Control can turn ON. Complete the 4-step scan to record & verify your exact poses."
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onOpenEnroll,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (handSettings.isEnrolled) SmartSenseColors.EmeraldMid else SmartSenseColors.VioletBright
                    )
                ) {
                    Text(
                        text = if (handSettings.isEnrolled) "Re-Record Hand Poses" else "Enroll / Train Hand Poses Now",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Live Hand Telemetry
            SectionCard(title = "Live Hand Telemetry") {
                StatusRow(
                    "Hand Detected",
                    if (liveTelemetry.handDetected) liveTelemetry.handedness else "None",
                    if (liveTelemetry.handDetected) SmartSenseColors.NeonGreen else SmartSenseColors.AmberWarn
                )
                StatusRow(
                    "Active Pose",
                    liveTelemetry.currentGesture?.label ?: "—",
                    SmartSenseColors.CyanGlow
                )
                StatusRow(
                    "Last Triggered",
                    lastTriggered,
                    SmartSenseColors.NeonGreen
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Recognition Confidence: ${(liveTelemetry.confidence * 100).toInt()}%",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { liveTelemetry.confidence.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = SmartSenseColors.VioletBright
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Hold Activation Progress",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { liveTelemetry.holdProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = SmartSenseColors.NeonGreen
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val scale = HandGestureClassifier.computePalmScale(liveTelemetry.landmarks)
                            onUpdateSettings { s ->
                                s.copy(hand = s.hand.copy(isCalibrated = true, calibratedScale = scale))
                            }
                        },
                        enabled = liveTelemetry.handDetected,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.VioletBright)
                    ) {
                        Text("Calibrate Current Hand", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            localCameraManager.resetHandCalibrationState()
                            onUpdateSettings { s ->
                                s.copy(hand = s.hand.copy(isCalibrated = false, calibratedScale = 1.0f))
                            }
                        }
                    ) {
                        Text("Reset")
                    }
                }
            }

            // Detection & Anti-Accidental Settings
            SectionCard(title = "Detection & Sensitivity") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Detect Left Hand", fontSize = 14.sp)
                    Switch(
                        checked = handSettings.detectLeftHand,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hand = it.hand.copy(detectLeftHand = v)) } }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Detect Right Hand", fontSize = 14.sp)
                    Switch(
                        checked = handSettings.detectRightHand,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hand = it.hand.copy(detectRightHand = v)) } }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Anti-Accidental Hold Delay", fontSize = 14.sp)
                    Switch(
                        checked = handSettings.antiAccidentalEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hand = it.hand.copy(antiAccidentalEnabled = v)) } }
                    )
                }

                SliderRow(
                    title = "Gesture Sensitivity",
                    valueLabel = "${(handSettings.sensitivity * 100).toInt()}%",
                    value = handSettings.sensitivity,
                    range = 0.1f..1.0f
                ) { v -> onUpdateSettings { it.copy(hand = it.hand.copy(sensitivity = v)) } }

                SliderRow(
                    title = "Minimum Confidence",
                    valueLabel = "${(handSettings.minConfidence * 100).toInt()}%",
                    value = handSettings.minConfidence,
                    range = 0.4f..0.95f
                ) { v -> onUpdateSettings { it.copy(hand = it.hand.copy(minConfidence = v)) } }

                SliderRow(
                    title = "Activation Hold Delay",
                    valueLabel = "${handSettings.activationDelayMs} ms",
                    value = handSettings.activationDelayMs.toFloat(),
                    range = 150f..1000f
                ) { v -> onUpdateSettings { it.copy(hand = it.hand.copy(activationDelayMs = v.toLong())) } }

                SliderRow(
                    title = "Gesture Cooldown",
                    valueLabel = "${handSettings.gestureCooldownMs} ms",
                    value = handSettings.gestureCooldownMs.toFloat(),
                    range = 300f..1800f
                ) { v -> onUpdateSettings { it.copy(hand = it.hand.copy(gestureCooldownMs = v.toLong())) } }
            }

            // All 12 Gestures Customization
            SectionCard(title = "All 12 Hand Gestures") {
                HandGesture.entries.forEach { gesture ->
                    ActionMappingRow(
                        label = gesture.label,
                        subtitle = if (gesture.isDynamic) "Dynamic finger movement" else "Static hand pose",
                        enabled = handSettings.enabledGestures.contains(gesture),
                        onToggle = { enabled ->
                            onUpdateSettings { s ->
                                val next = if (enabled) s.hand.enabledGestures + gesture else s.hand.enabledGestures - gesture
                                s.copy(hand = s.hand.copy(enabledGestures = next))
                            }
                        },
                        selectedAction = handSettings.actionMap[gesture] ?: gesture.defaultAction,
                        onActionSelected = { action ->
                            onUpdateSettings { s ->
                                s.copy(hand = s.hand.copy(actionMap = s.hand.actionMap + (gesture to action)))
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
