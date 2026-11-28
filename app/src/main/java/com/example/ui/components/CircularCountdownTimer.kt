package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CycleType
import com.example.ui.theme.AccentElectricCyan
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.Terracotta

@Composable
fun CircularCountdownTimer(
    resetTimeMs: Long,
    currentTimeMs: Long,
    cycleType: CycleType,
    isUsed: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 100.dp,
    strokeWidth: Dp = 8.dp
) {
    val totalCycleDurationMs = when (cycleType) {
        CycleType.DAILY -> 24 * 60 * 60 * 1000L
        CycleType.WEEKLY -> 7 * 24 * 60 * 60 * 1000L
        CycleType.MONTHLY -> 30 * 24 * 60 * 60 * 1000L
    }

    val remainingMs = (resetTimeMs - currentTimeMs).coerceAtLeast(0L)
    val rawProgress = (remainingMs.toFloat() / totalCycleDurationMs.toFloat()).coerceIn(0f, 1f)
    
    val animatedProgress by animateFloatAsState(
        targetValue = if (isUsed) 1.0f else rawProgress,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "circular_timer_progress"
    )

    // Format remaining time text
    val timeText = formatCountdown(remainingMs)

    val activeGradient = if (isUsed) {
        listOf(SuccessGreen, SuccessGreen.copy(alpha = 0.7f))
    } else {
        listOf(AccentElectricCyan, AccentPurple)
    }

    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidthPx = strokeWidth.toPx()
            val arcSize = Size(size.toPx() - strokeWidthPx, size.toPx() - strokeWidthPx)
            val topLeft = Offset(strokeWidthPx / 2, strokeWidthPx / 2)

            // Draw Background Track Ring
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )

            // Draw Glowing Progress Arc
            val sweepAngle = 360f * animatedProgress
            drawArc(
                brush = Brush.linearGradient(activeGradient),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isUsed) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Quota Used",
                    tint = SuccessGreen,
                    modifier = Modifier.size(size / 3.5f)
                )
                Text(
                    text = "USED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (size.value * 0.11f).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = SuccessGreen
                )
            } else {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = (size.value * 0.15f).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "RESET",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (size.value * 0.10f).sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatCountdown(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours >= 24) {
        val days = hours / 24
        val remHours = hours % 24
        "${days}d ${remHours}h"
    } else if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
