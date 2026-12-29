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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.EyeTelemetry
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.ActionMappingRow
import com.smartsense.handsfree.ui.components.EyeLandmarkOverlay
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.components.StatusRow
import com.smartsense.handsfree.ui.components.SubScreenTopBar
import com.smartsense.handsfree.ui.theme.SmartSenseColors
import com.smartsense.handsfree.vision.CameraTrackingManager
import kotlinx.coroutines.delay

@Composable
fun EyeCalibrationScreen(
    state: SmartSenseUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onLocalEyeTelemetry: (EyeTelemetry) -> Unit,
    onCalibrationModeChanged: (Boolean) -> Unit,
    onRequestCameraPermission: () -> Unit,
    onOpenEnroll: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val eyeSettings = state.settings.eye

    var calibrationStep by remember { mutableIntStateOf(0) } // 0=idle, 1=open eyes, 2=closed eyes, 3=done
    var stepSecondsLeft by remember { mutableIntStateOf(0) }
    val openEarSamples = remember { mutableStateListOf<Float>() }
    val openBsSamples = remember { mutableStateListOf<Float>() }
    val closedEarSamples = remember { mutableStateListOf<Float>() }
    val closedBsSamples = remember { mutableStateListOf<Float>() }

    var liveTelemetry by remember { mutableStateOf(state.eyeTelemetry) }
    var lastDetectedLabel by remember { mutableStateOf("None yet") }
    var localCameraError by remember { mutableStateOf<String?>(null) }

    // Dedicated in-screen PreviewView + real MediaPipe FaceLandmarker when camera permission is granted
    val localCameraManager = remember {
        CameraTrackingManager(
            context = context,
            eyeSettingsProvider = { state.settings.eye },
            handSettingsProvider = { state.settings.hand },
            onEyeTelemetry = { t ->
                liveTelemetry = t
                onLocalEyeTelemetry(t)
            },
            onHandTelemetry = {},
            onEyeGesture = { g -> lastDetectedLabel = g.label },
            onHandGesture = {},
            onCameraStateChanged = { _, err -> localCameraError = err }
        )
    }

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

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
                needEye = true,
                needHand = false,
                calibrationPreview = pv
            )
        }
    }

    // Collect real frames during calibration steps
    LaunchedEffect(calibrationStep, liveTelemetry.faceDetected, liveTelemetry.leftEar, liveTelemetry.rightEar) {
        if (!liveTelemetry.faceDetected) return@LaunchedEffect
        val avgEar = (liveTelemetry.leftEar + liveTelemetry.rightEar) * 0.5f
        val avgBs = (liveTelemetry.leftBlinkScore + liveTelemetry.rightBlinkScore) * 0.5f
        when (calibrationStep) {
            1 -> if (avgEar > 0.05f) {
                openEarSamples.add(avgEar)
                openBsSamples.add(avgBs)
            }
            2 -> if (avgEar > 0.01f) {
                closedEarSamples.add(avgEar)
                closedBsSamples.add(avgBs)
            }
        }
    }

    LaunchedEffect(calibrationStep) {
        if (calibrationStep == 1 || calibrationStep == 2) {
            for (sec in 3 downTo 1) {
                stepSecondsLeft = sec
                delay(1000L)
            }
            if (calibrationStep == 1) {
                calibrationStep = 2
            } else {
                val openEar = openEarSamples.average().toFloat().takeIf { !it.isNaN() && it > 0.12f } ?: 0.31f
                val closedEar = closedEarSamples.average().toFloat().takeIf { !it.isNaN() && it < openEar } ?: (openEar * 0.45f)
                val openBs = openBsSamples.average().toFloat().takeIf { !it.isNaN() } ?: 0.10f
                val closedBs = closedBsSamples.average().toFloat().takeIf { !it.isNaN() && it > openBs + 0.15f } ?: 0.72f
                onUpdateSettings { s ->
                    s.copy(
                        eye = s.eye.copy(
                            calibratedOpenEar = openEar,
                            calibratedClosedEar = closedEar,
                            calibratedOpenBlendshape = openBs,
                            calibratedClosedBlendshape = closedBs,
                            isCalibrated = true
                        )
                    )
                }
                calibrationStep = 3
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Eye Calibration",
            subtitle = "MediaPipe Face Landmarker • 100% On-Device",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Camera Preview + Real Eye Contour Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black)
                    .border(
                        2.dp,
                        if (liveTelemetry.faceDetected) SmartSenseColors.NeonGreen else SmartSenseColors.ElectricBlue,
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
                    EyeLandmarkOverlay(
                        leftEye = liveTelemetry.eyePointsLeft,
                        rightEye = liveTelemetry.eyePointsRight,
                        leftClosed = liveTelemetry.isLeftClosed,
                        rightClosed = liveTelemetry.isRightClosed,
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
                            color = if (liveTelemetry.faceDetected) SmartSenseColors.NeonGreen else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Front camera permission is required for live eye tracking & calibration.",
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
                Text(
                    text = localCameraError!!,
                    color = SmartSenseColors.CoralError,
                    fontSize = 12.sp
                )
            }

            // Fingerprint-Style Eye Enrollment Card
            SectionCard(title = "Fingerprint-Style Setup") {
                Text(
                    text = if (eyeSettings.isEnrolled) {
                        "Verified ✓ — SmartSense remembers your personalized blink timing & thresholds."
                    } else {
                        "Required before Eye Control can turn ON. Complete the 4-step camera scan to record & verify your blink."
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onOpenEnroll,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (eyeSettings.isEnrolled) SmartSenseColors.EmeraldMid else SmartSenseColors.ElectricBlue
                    )
                ) {
                    Text(
                        text = if (eyeSettings.isEnrolled) "Re-Record Blink Profile" else "Enroll / Train Blink Now",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Live Eye Metrics Card
            SectionCard(title = "Live Eye Telemetry") {
                StatusRow(
                    "Face Detected",
                    if (liveTelemetry.faceDetected) "Yes" else "No",
                    if (liveTelemetry.faceDetected) SmartSenseColors.NeonGreen else SmartSenseColors.AmberWarn
                )
                StatusRow("Left Eye EAR / Score", "${"%.3f".format(liveTelemetry.leftEar)} / ${"%.2f".format(liveTelemetry.leftBlinkScore)}", SmartSenseColors.CyanGlow)
                StatusRow("Right Eye EAR / Score", "${"%.3f".format(liveTelemetry.rightEar)} / ${"%.2f".format(liveTelemetry.rightBlinkScore)}", SmartSenseColors.CyanGlow)
                StatusRow("Last Gesture", lastDetectedLabel, SmartSenseColors.NeonGreen)
                StatusRow("Natural Blinks Filtered", "${liveTelemetry.falseBlinksFiltered}", MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text("Left Blink Strength", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(
                    progress = { liveTelemetry.leftBlinkScore.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (liveTelemetry.isLeftClosed) SmartSenseColors.AmberWarn else SmartSenseColors.NeonGreen
                )
                Spacer(Modifier.height(6.dp))
                Text("Right Blink Strength", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(
                    progress = { liveTelemetry.rightBlinkScore.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (liveTelemetry.isRightClosed) SmartSenseColors.AmberWarn else SmartSenseColors.CyanGlow
                )
            }

            // Guided Eye Calibration Card
            SectionCard(title = "Guided Eye Calibration") {
                val msg = when (calibrationStep) {
                    1 -> "Step 1/2: Keep both eyes relaxed & OPEN ($stepSecondsLeft s)"
                    2 -> "Step 2/2: Close both eyes gently ($stepSecondsLeft s)"
                    3 -> "Calibration saved! Open EAR=${"%.3f".format(eyeSettings.calibratedOpenEar)}, Closed EAR=${"%.3f".format(eyeSettings.calibratedClosedEar)}"
                    else -> if (eyeSettings.isCalibrated) {
                        "Calibrated (Open EAR ${"%.3f".format(eyeSettings.calibratedOpenEar)} • Closed ${"%.3f".format(eyeSettings.calibratedClosedEar)})"
                    } else {
                        "Run a quick 6-second calibration to personalize blink thresholds and prevent false triggers."
                    }
                }
                Text(text = msg, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            openEarSamples.clear()
                            openBsSamples.clear()
                            closedEarSamples.clear()
                            closedBsSamples.clear()
                            calibrationStep = 1
                        },
                        enabled = state.permissions.cameraGranted && calibrationStep != 1 && calibrationStep != 2,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.ElectricBlue)
                    ) {
                        Text("Start Calibration", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            localCameraManager.resetEyeCalibrationState()
                            calibrationStep = 0
                            onUpdateSettings { s ->
                                s.copy(
                                    eye = s.eye.copy(
                                        isCalibrated = false,
                                        calibratedOpenEar = 0.31f,
                                        calibratedClosedEar = 0.14f,
                                        calibratedOpenBlendshape = 0.10f,
                                        calibratedClosedBlendshape = 0.72f
                                    )
                                )
                            }
                        }
                    ) {
                        Text("Reset")
                    }
                }
            }

            // Sensitivity & Timing Sliders
            SectionCard(title = "Blink Sensitivity & Timing") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Anti-False-Blink Filter", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Switch(
                        checked = eyeSettings.antiFalseBlinkEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(eye = it.eye.copy(antiFalseBlinkEnabled = v)) } }
                    )
                }

                SliderRow(
                    title = "Blink Sensitivity",
                    valueLabel = "${(eyeSettings.sensitivity * 100).toInt()}%",
                    value = eyeSettings.sensitivity,
                    range = 0.1f..1.0f
                ) { v -> onUpdateSettings { it.copy(eye = it.eye.copy(sensitivity = v)) } }

                SliderRow(
                    title = "Min Intentional Blink Time",
                    valueLabel = "${eyeSettings.minBlinkMs} ms",
                    value = eyeSettings.minBlinkMs.toFloat(),
                    range = 80f..350f
                ) { v -> onUpdateSettings { it.copy(eye = it.eye.copy(minBlinkMs = v.toLong())) } }

                SliderRow(
                    title = "Long Closure (Pause/Resume)",
                    valueLabel = "${eyeSettings.longClosureMs} ms",
                    value = eyeSettings.longClosureMs.toFloat(),
                    range = 900f..2800f
                ) { v -> onUpdateSettings { it.copy(eye = it.eye.copy(longClosureMs = v.toLong())) } }

                SliderRow(
                    title = "Delay Between Gestures",
                    valueLabel = "${eyeSettings.gestureCooldownMs} ms",
                    value = eyeSettings.gestureCooldownMs.toFloat(),
                    range = 300f..1800f
                ) { v -> onUpdateSettings { it.copy(eye = it.eye.copy(gestureCooldownMs = v.toLong())) } }
            }

            // Individual Eye Gestures
            SectionCard(title = "Eye Gesture Actions") {
                EyeGesture.entries.forEach { gesture ->
                    ActionMappingRow(
                        label = gesture.label,
                        subtitle = gesture.description,
                        enabled = eyeSettings.enabledGestures.contains(gesture),
                        onToggle = { enabled ->
                            onUpdateSettings { s ->
                                val next = if (enabled) s.eye.enabledGestures + gesture else s.eye.enabledGestures - gesture
                                s.copy(eye = s.eye.copy(enabledGestures = next))
                            }
                        },
                        selectedAction = eyeSettings.actionMap[gesture] ?: gesture.defaultAction,
                        onActionSelected = { action ->
                            onUpdateSettings { s ->
                                s.copy(eye = s.eye.copy(actionMap = s.eye.actionMap + (gesture to action)))
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(valueLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SmartSenseColors.NeonGreen)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
