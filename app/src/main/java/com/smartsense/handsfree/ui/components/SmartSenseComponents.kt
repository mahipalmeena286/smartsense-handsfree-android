package com.smartsense.handsfree.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.NormalizedPoint
import com.smartsense.handsfree.ui.i18n.LocalStrings
import com.smartsense.handsfree.ui.theme.SmartSenseColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SubScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = s.back,
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ModeControlCard(
    title: String,
    statusText: String,
    detectionText: String,
    permissionText: String,
    permissionOk: Boolean,
    enabled: Boolean,
    icon: ImageVector,
    gradientStart: Color,
    gradientEnd: Color,
    onToggle: (Boolean) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.45f)
            !permissionOk -> SmartSenseColors.AmberWarn
            else -> SmartSenseColors.NeonGreen
        },
        label = "statusDot"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = if (enabled) {
                        listOf(gradientStart, gradientEnd)
                    } else {
                        listOf(gradientStart.copy(alpha = 0.62f), gradientEnd.copy(alpha = 0.62f))
                    }
                )
            )
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable { onSettingsClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$detectionText • $permissionText",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SmartSenseColors.NeonGreen,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.Black.copy(alpha = 0.30f),
                        uncheckedBorderColor = Color.Transparent
                    )
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.24f))
                        .clickable { onSettingsClick() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val s = LocalStrings.current
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = s.settings,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = s.settings,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun SpeedGauge(
    speedFactor: Float,
    label: String,
    modifier: Modifier = Modifier
) {
    val animatedFactor by animateFloatAsState(
        targetValue = speedFactor.coerceIn(0.05f, 1.0f),
        animationSpec = tween(durationMillis = 380),
        label = "speedGauge"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(width = 108.dp, height = 64.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.size(width = 102.dp, height = 58.dp)) {
                val strokeWidth = 10.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, (size.height - strokeWidth) * 2f)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                // Background arc
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Active gradient arc
                drawArc(
                    brush = Brush.horizontalGradient(
                        listOf(
                            SmartSenseColors.NeonGreen,
                            SmartSenseColors.CyanGlow,
                            SmartSenseColors.ElectricBlue
                        )
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f * animatedFactor,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Needle
                val cx = size.width / 2f
                val cy = size.height - strokeWidth * 0.25f
                val angleRad = PI * (1.0 - animatedFactor.toDouble())
                val needleLen = size.width * 0.36f
                val nx = cx + (cos(angleRad) * needleLen).toFloat()
                val ny = cy - (sin(angleRad) * needleLen).toFloat()

                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy),
                    end = Offset(nx, ny),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = SmartSenseColors.NeonGreen,
                    radius = 4.5.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
        val s = LocalStrings.current
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${s.speedLabel}: $label",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
fun StatusRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
fun ActionMappingRow(
    label: String,
    subtitle: String? = null,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    selectedAction: ControlAction,
    onActionSelected: (ControlAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val s = LocalStrings.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SmartSenseColors.EmeraldMid
            )
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = s.controlAction(selectedAction),
                    fontSize = 12.sp,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                ControlAction.entries.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(s.controlAction(action)) },
                        onClick = {
                            expanded = false
                            onActionSelected(action)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionStatusCard(
    title: String,
    description: String,
    granted: Boolean,
    required: Boolean,
    buttonLabel: String,
    onRequest: () -> Unit
) {
    val s = LocalStrings.current
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (granted) SmartSenseColors.NeonGreen else if (required) SmartSenseColors.AmberWarn else SmartSenseColors.CyanGlow,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (required) s.required else s.recommended,
                        fontSize = 10.sp,
                        color = if (required) SmartSenseColors.AmberWarn else SmartSenseColors.CyanGlow,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!granted) {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onRequest,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.ElectricBlue)
            ) {
                Text(text = buttonLabel, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Text(
                text = s.grantedAndReady,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = SmartSenseColors.NeonGreen
            )
        }
    }
}

@Composable
fun HandSkeletonOverlay(
    landmarks: List<NormalizedPoint>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (landmarks.size < 21) return@Canvas
        val connections = listOf(
            0 to 1, 1 to 2, 2 to 3, 3 to 4,
            0 to 5, 5 to 6, 6 to 7, 7 to 8,
            5 to 9, 9 to 10, 10 to 11, 11 to 12,
            9 to 13, 13 to 14, 14 to 15, 15 to 16,
            13 to 17, 17 to 18, 18 to 19, 19 to 20, 0 to 17
        )
        connections.forEach { (a, b) ->
            val p1 = Offset(landmarks[a].x * size.width, landmarks[a].y * size.height)
            val p2 = Offset(landmarks[b].x * size.width, landmarks[b].y * size.height)
            drawLine(
                color = SmartSenseColors.NeonGreen,
                start = p1,
                end = p2,
                strokeWidth = 3.dp.toPx()
            )
        }
        landmarks.forEachIndexed { idx, pt ->
            val isTip = idx == 4 || idx == 8 || idx == 12 || idx == 16 || idx == 20
            drawCircle(
                color = if (isTip) SmartSenseColors.CyanGlow else Color.White,
                radius = if (isTip) 6.dp.toPx() else 3.5.dp.toPx(),
                center = Offset(pt.x * size.width, pt.y * size.height)
            )
        }
    }
}

@Composable
fun EyeLandmarkOverlay(
    leftEye: List<NormalizedPoint>,
    rightEye: List<NormalizedPoint>,
    leftClosed: Boolean,
    rightClosed: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val leftColor = if (leftClosed) SmartSenseColors.AmberWarn else SmartSenseColors.NeonGreen
        val rightColor = if (rightClosed) SmartSenseColors.AmberWarn else SmartSenseColors.CyanGlow

        drawEyeContour(leftEye, leftColor, size.width, size.height)
        drawEyeContour(rightEye, rightColor, size.width, size.height)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEyeContour(
    pts: List<NormalizedPoint>,
    color: Color,
    w: Float,
    h: Float
) {
    if (pts.size < 6) return
    for (i in pts.indices) {
        val a = pts[i]
        val b = pts[(i + 1) % pts.size]
        drawLine(
            color = color,
            start = Offset(a.x * w, a.y * h),
            end = Offset(b.x * w, b.y * h),
            strokeWidth = 2.5.dp.toPx()
        )
        drawCircle(
            color = Color.White,
            radius = 3.dp.toPx(),
            center = Offset(a.x * w, a.y * h)
        )
    }
}
