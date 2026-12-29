package com.smartsense.handsfree.ui.screens

import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.EyeTelemetry
import com.smartsense.handsfree.data.model.HandTelemetry
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.EyeLandmarkOverlay
import com.smartsense.handsfree.ui.components.HandSkeletonOverlay
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.components.SubScreenTopBar
import com.smartsense.handsfree.ui.i18n.LocalStrings
import com.smartsense.handsfree.ui.theme.SmartSenseColors
import com.smartsense.handsfree.vision.CameraTrackingManager
import com.smartsense.handsfree.vision.EyeEnrollResult
import com.smartsense.handsfree.vision.EyeEnrollStep
import com.smartsense.handsfree.vision.EyeEnrollmentSession
import com.smartsense.handsfree.vision.EyeFrameSample
import com.smartsense.handsfree.vision.HandEnrollStep
import com.smartsense.handsfree.vision.HandEnrollmentSession

@Composable
fun HandEnrollmentScreen(
    state: SmartSenseUiState,
    onCalibrationModeChanged: (Boolean) -> Unit,
    onRequestCameraPermission: () -> Unit,
    onEnrollmentCompleted: (templates: Map<ControlAction, List<Float>>, scale: Float) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    val session = remember { HandEnrollmentSession() }
    var currentStep by remember { mutableStateOf(HandEnrollStep.SCROLL_DOWN) }
    var totalProgress by remember { mutableFloatStateOf(0f) }
    var hint by remember { mutableStateOf(s.handEnrollInstruction(HandEnrollStep.SCROLL_DOWN)) }
    var sampleRejected by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var lastStepSeen by remember { mutableStateOf(HandEnrollStep.SCROLL_DOWN) }
    var liveTelemetry by remember { mutableStateOf(HandTelemetry()) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val cameraManager = remember {
        CameraTrackingManager(
            context = context,
            eyeSettingsProvider = { state.settings.eye },
            handSettingsProvider = { state.settings.hand },
            onEyeTelemetry = {},
            onHandTelemetry = { telemetry ->
                liveTelemetry = telemetry
                if (!completed) {
                    val update = session.processHandFrame(telemetry.landmarks, telemetry.confidence)
                    currentStep = update.step
                    totalProgress = update.totalProgress
                    hint = update.hint
                    sampleRejected = update.sampleRejected
                    if (update.step != lastStepSeen) {
                        lastStepSeen = update.step
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    if (update.completed && !completed) {
                        completed = true
                        onEnrollmentCompleted(update.enrolledTemplates, update.calibratedScale)
                    }
                }
            },
            onEyeGesture = {},
            onHandGesture = {},
            onCameraStateChanged = { _, _ -> }
        )
    }

    DisposableEffect(Unit) {
        onCalibrationModeChanged(true)
        onDispose {
            cameraManager.release()
            onCalibrationModeChanged(false)
        }
    }

    LaunchedEffect(state.permissions.cameraGranted, previewViewRef) {
        val pv = previewViewRef
        if (state.permissions.cameraGranted && pv != null) {
            cameraManager.updateRequirements(
                lifecycleOwner = lifecycleOwner,
                needEye = false,
                needHand = true,
                calibrationPreview = pv
            )
        }
    }

    EnrollmentScaffold(
        title = s.setupHandTitle,
        subtitle = s.setupHandSub,
        stepIndex = currentStep.ordinal.coerceAtMost(3),
        totalSteps = 4,
        stepTitle = s.handEnrollTitle(currentStep),
        instruction = s.handEnrollInstruction(currentStep),
        hint = hint,
        progress = totalProgress,
        sampleRejected = sampleRejected,
        completed = completed,
        cameraGranted = state.permissions.cameraGranted,
        accentColor = SmartSenseColors.VioletBright,
        onRequestCameraPermission = onRequestCameraPermission,
        onReset = {
            session.reset()
            currentStep = HandEnrollStep.SCROLL_DOWN
            lastStepSeen = HandEnrollStep.SCROLL_DOWN
            totalProgress = 0f
            hint = s.handEnrollInstruction(HandEnrollStep.SCROLL_DOWN)
            sampleRejected = false
            completed = false
        },
        onBack = onBack,
        previewContent = {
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
        }
    )
}

@Composable
fun EyeEnrollmentScreen(
    state: SmartSenseUiState,
    onCalibrationModeChanged: (Boolean) -> Unit,
    onRequestCameraPermission: () -> Unit,
    onEnrollmentCompleted: (EyeEnrollResult) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    val session = remember { EyeEnrollmentSession() }
    var currentStep by remember { mutableStateOf(EyeEnrollStep.OPEN_NEUTRAL) }
    var totalProgress by remember { mutableFloatStateOf(0f) }
    var hint by remember { mutableStateOf(s.eyeEnrollInstruction(EyeEnrollStep.OPEN_NEUTRAL)) }
    var sampleRejected by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var lastStepSeen by remember { mutableStateOf(EyeEnrollStep.OPEN_NEUTRAL) }
    var liveTelemetry by remember { mutableStateOf(EyeTelemetry()) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val cameraManager = remember {
        CameraTrackingManager(
            context = context,
            eyeSettingsProvider = { state.settings.eye },
            handSettingsProvider = { state.settings.hand },
            onEyeTelemetry = { telemetry ->
                liveTelemetry = telemetry
                if (!completed && telemetry.faceDetected) {
                    val sample = EyeFrameSample(
                        timestampMs = android.os.SystemClock.uptimeMillis(),
                        leftEar = telemetry.leftEar,
                        rightEar = telemetry.rightEar,
                        leftBlinkScore = telemetry.leftBlinkScore,
                        rightBlinkScore = telemetry.rightBlinkScore
                    )
                    val update = session.processEyeSample(sample)
                    currentStep = update.step
                    totalProgress = update.totalProgress
                    hint = update.hint
                    sampleRejected = update.sampleRejected
                    if (update.step != lastStepSeen) {
                        lastStepSeen = update.step
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    if (update.completed && !completed && update.result != null) {
                        completed = true
                        onEnrollmentCompleted(update.result)
                    }
                } else if (!completed) {
                    hint = s.lookClearlyAtCam
                    sampleRejected = true
                }
            },
            onHandTelemetry = {},
            onEyeGesture = {},
            onHandGesture = {},
            onCameraStateChanged = { _, _ -> }
        )
    }

    DisposableEffect(Unit) {
        onCalibrationModeChanged(true)
        onDispose {
            cameraManager.release()
            onCalibrationModeChanged(false)
        }
    }

    LaunchedEffect(state.permissions.cameraGranted, previewViewRef) {
        val pv = previewViewRef
        if (state.permissions.cameraGranted && pv != null) {
            cameraManager.updateRequirements(
                lifecycleOwner = lifecycleOwner,
                needEye = true,
                needHand = false,
                calibrationPreview = pv
            )
        }
    }

    EnrollmentScaffold(
        title = s.setupEyeTitle,
        subtitle = s.setupEyeSub,
        stepIndex = currentStep.ordinal.coerceAtMost(3),
        totalSteps = 4,
        stepTitle = s.eyeEnrollTitle(currentStep),
        instruction = s.eyeEnrollInstruction(currentStep),
        hint = hint,
        progress = totalProgress,
        sampleRejected = sampleRejected,
        completed = completed,
        cameraGranted = state.permissions.cameraGranted,
        accentColor = SmartSenseColors.ElectricBlue,
        onRequestCameraPermission = onRequestCameraPermission,
        onReset = {
            session.reset()
            currentStep = EyeEnrollStep.OPEN_NEUTRAL
            lastStepSeen = EyeEnrollStep.OPEN_NEUTRAL
            totalProgress = 0f
            hint = s.eyeEnrollInstruction(EyeEnrollStep.OPEN_NEUTRAL)
            sampleRejected = false
            completed = false
        },
        onBack = onBack,
        previewContent = {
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
        }
    )
}

@Composable
private fun EnrollmentScaffold(
    title: String,
    subtitle: String,
    stepIndex: Int,
    totalSteps: Int,
    stepTitle: String,
    instruction: String,
    hint: String,
    progress: Float,
    sampleRejected: Boolean,
    completed: Boolean,
    cameraGranted: Boolean,
    accentColor: Color,
    onRequestCameraPermission: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
    previewContent: @Composable () -> Unit
) {
    val s = LocalStrings.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(250),
        label = "enrollProgress"
    )
    val ringColor by animateColorAsState(
        targetValue = when {
            completed -> SmartSenseColors.NeonGreen
            sampleRejected -> SmartSenseColors.AmberWarn
            else -> accentColor
        },
        label = "ringColor"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(title = title, subtitle = subtitle, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Step indicator dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(totalSteps) { idx ->
                    val done = completed || idx < stepIndex
                    val active = !completed && idx == stepIndex
                    Box(
                        modifier = Modifier
                            .size(if (active) 12.dp else 9.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    done -> SmartSenseColors.NeonGreen
                                    active -> accentColor
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            )
                    )
                }
            }

            // Large circular camera feed inside animated fingerprint-style progress ring
            Box(
                modifier = Modifier.size(280.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 12.dp.toPx()
                    val pad = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(ringColor, SmartSenseColors.NeonGreen, ringColor)),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(242.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(2.dp, ringColor.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (cameraGranted) {
                        previewContent()
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(s.camPermNeededEnroll, color = Color.White, textAlign = TextAlign.Center, fontSize = 13.sp)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = onRequestCameraPermission) {
                                Text(s.grantCamera)
                            }
                        }
                    }

                    if (completed) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = s.verifiedBadge,
                                tint = SmartSenseColors.NeonGreen,
                                modifier = Modifier.size(84.dp)
                            )
                        }
                    }
                }
            }

            // Progress percentage
            Text(
                text = "${(animatedProgress * 100).toInt()}%",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (completed) SmartSenseColors.NeonGreen else MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = stepTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = instruction,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Live coaching pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            completed -> SmartSenseColors.NeonGreen.copy(alpha = 0.16f)
                            sampleRejected -> SmartSenseColors.AmberWarn.copy(alpha = 0.16f)
                            else -> accentColor.copy(alpha = 0.16f)
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = hint,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        completed -> SmartSenseColors.NeonGreen
                        sampleRejected -> SmartSenseColors.AmberWarn
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Privacy reassurance
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = SmartSenseColors.NeonGreen, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = s.enrollPrivacyNote,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.restart)
                }

                Button(
                    onClick = onBack,
                    enabled = completed,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.EmeraldMid)
                ) {
                    Text(
                        text = if (completed) s.doneStartUsing else s.complete100First,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
