package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CircularUpgraderWheel(
    chancePercent: Double,
    isSpinning: Boolean,
    spinTargetAngle: Float,
    onSpinFinished: () -> Unit,
    modifier: Modifier = Modifier,
    rotationOverride: Float? = null
) {
    // Smooth angle animation when spinning is triggered
    val rotationAngle = remember { Animatable(0f) }
    var hadActiveSpin by remember { mutableStateOf(false) }

    LaunchedEffect(isSpinning) {
        if (rotationOverride != null) return@LaunchedEffect
        if (isSpinning) {
            hadActiveSpin = true
            // Spin multiple times and land exactly on target angle
            rotationAngle.animateTo(
                targetValue = spinTargetAngle,
                animationSpec = tween(
                    durationMillis = 3500,
                    easing = CubicBezierEasing(0.1f, 0.8f, 0.15f, 1.0f) // decelerate nicely
                )
            )
            onSpinFinished()
        } else if (hadActiveSpin && rotationAngle.value != 0f) {
            hadActiveSpin = false
            val normalized = ((rotationAngle.value % 360f) + 360f) % 360f
            val shortestTarget = if (normalized > 180f) 360f else 0f
            rotationAngle.snapTo(normalized)
            rotationAngle.animateTo(
                targetValue = shortestTarget,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
            rotationAngle.snapTo(0f)
        } else if (rotationAngle.value != 0f) {
            rotationAngle.snapTo(0f)
        }
    }
    val currentRotation = rotationOverride ?: rotationAngle.value

    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.width / 2 - 20.dp.toPx()
            val strokeWidth = 16.dp.toPx()

            // 1. Draw outer glowing ring
            drawCircle(
                color = Color(0x15FFFFFF),
                radius = radius + 10.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )

            // 2. Draw Success sector (starting from top: -90 degrees)
            val successSweep = (chancePercent / 100.0 * 360.0).toFloat()
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(primaryColor, Color(0xFF4CAF50), primaryColor)
                ),
                startAngle = -90f,
                sweepAngle = successSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                size = Size(radius * 2, radius * 2),
                topLeft = Offset(center.x - radius, center.y - radius)
            )

            // 3. Draw Failure sector (8% white track)
            val failSweep = 360f - successSweep
            if (failSweep > 0f) {
                drawArc(
                    color = Color.White.copy(alpha = 0.08f),
                    startAngle = -90f + successSweep,
                    sweepAngle = failSweep,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    size = Size(radius * 2, radius * 2),
                    topLeft = Offset(center.x - radius, center.y - radius)
                )
            }

            // 4. Draw spinning arrow indicator
            // Rotate canvas for pointing arrow
            rotate(currentRotation, center) {
                // Draw arrow at the top pointing inwards
                val arrowTipY = center.y - radius - (strokeWidth / 2) - 4.dp.toPx()
                val arrowWidth = 14.dp.toPx()
                val arrowHeight = 16.dp.toPx()

                // Draw arrow triangle
                val p1 = Offset(center.x, arrowTipY)
                val p2 = Offset(center.x - arrowWidth, arrowTipY - arrowHeight)
                val p3 = Offset(center.x + arrowWidth, arrowTipY - arrowHeight)

                drawCircle(
                    color = primaryColor,
                    radius = 4.dp.toPx(),
                    center = Offset(center.x, arrowTipY - arrowHeight - 6.dp.toPx())
                )

                drawLine(
                    color = primaryColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 2.dp.toPx()
                )
                drawLine(
                    color = primaryColor,
                    start = p1,
                    end = p3,
                    strokeWidth = 2.dp.toPx()
                )
                drawLine(
                    color = primaryColor,
                    start = p2,
                    end = p3,
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        // Inner stats
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = String.format("%.2f%%", chancePercent),
                color = if (chancePercent >= 50.0) Color(0xFF4CAF50) else Color(0xFFFF9800),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (chancePercent >= 50.0) "высокий шанс" else "высокий риск",
                color = Color.Gray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}
