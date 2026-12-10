package com.jlsw.calorietracker.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WarmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color = CalorieTrackerColors.Card,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(22.dp)
    val cardModifier = if (onClick != null) {
        modifier
            .clip(cardShape)
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = cardModifier,
        shape = cardShape,
        color = backgroundColor,
        border = BorderStroke(1.dp, CalorieTrackerColors.CardBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Precision open-bottom tick-mark arc gauge combining Macro Tracker's radial ticks
 * with Zumo's airy display typography slot.
 */
@Composable
fun TickArcGauge(
    progress: Float,
    ringColor: Color,
    trackColor: Color = CalorieTrackerColors.SurfaceMuted,
    size: Dp = 212.dp,
    strokeWidth: Dp = 12.dp,
    tickCount: Int = 36,
    modifier: Modifier = Modifier,
    centerContent: @Composable BoxScope.() -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 520),
        label = "tick_arc_progress"
    )
    val tickActiveColor = ringColor.copy(alpha = 0.85f)
    val tickInactiveColor = CalorieTrackerColors.TextHint.copy(alpha = 0.28f)
    val softGlowColor = ringColor.copy(alpha = if (CalorieTrackerColors.IsDark) 0.22f else 0.14f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val startAngle = 145f
            val sweepTotal = 250f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.minDimension / 2f - 4f
            val tickInnerRadius = outerRadius - 7.dp.toPx()

            // Outer fine radial tick marks
            val safeTicks = tickCount.coerceAtLeast(12)
            for (i in 0..safeTicks) {
                val frac = i.toFloat() / safeTicks.toFloat()
                val angleDeg = startAngle + sweepTotal * frac
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 6 == 0
                val innerR = if (isMajor) tickInnerRadius - 2.dp.toPx() else tickInnerRadius
                val startPt = Offset(
                    x = center.x + (innerR * cos(rad)).toFloat(),
                    y = center.y + (innerR * sin(rad)).toFloat()
                )
                val endPt = Offset(
                    x = center.x + (outerRadius * cos(rad)).toFloat(),
                    y = center.y + (outerRadius * sin(rad)).toFloat()
                )
                val active = frac <= animatedProgress && animatedProgress > 0.005f
                drawLine(
                    color = if (active) tickActiveColor else tickInactiveColor,
                    start = startPt,
                    end = endPt,
                    strokeWidth = if (isMajor) 2.2f else 1.4f,
                    cap = StrokeCap.Round
                )
            }

            // Inner smooth arc gauge
            val strokePx = strokeWidth.toPx()
            val arcInset = 18.dp.toPx() + strokePx / 2f
            val arcSize = Size(
                width = (this.size.width - arcInset * 2f).coerceAtLeast(1f),
                height = (this.size.height - arcInset * 2f).coerceAtLeast(1f)
            )
            val topLeft = Offset(arcInset, arcInset)

            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedProgress > 0.005f) {
                val filledSweep = sweepTotal * animatedProgress
                // Subtle ambient glow
                drawArc(
                    color = softGlowColor,
                    startAngle = startAngle,
                    sweepAngle = filledSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx + 8f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = startAngle,
                    sweepAngle = filledSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

@Composable
fun CircularProgressRing(
    progress: Float,
    ringColor: Color,
    trackColor: Color = CalorieTrackerColors.SurfaceMuted,
    size: Dp = 176.dp,
    strokeWidth: Dp = 14.dp,
    modifier: Modifier = Modifier,
    centerContent: @Composable BoxScope.() -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "ring_progress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedProgress > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

@Composable
fun MacroMiniCard(
    label: String,
    currentG: Double,
    targetG: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val ratio = if (targetG > 0) (currentG / targetG.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CalorieTrackerColors.Background,
        border = BorderStroke(1.dp, CalorieTrackerColors.CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = CalorieTrackerColors.TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${currentG.toInt()}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CalorieTrackerColors.TextPrimary
                )
                Text(
                    text = "/${targetG}g",
                    fontSize = 10.sp,
                    color = CalorieTrackerColors.TextHint,
                    modifier = Modifier.padding(bottom = 1.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(CalorieTrackerColors.SurfaceMuted)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    currentG: Double,
    targetG: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val ratio = if (targetG > 0) (currentG / targetG.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = CalorieTrackerColors.TextSecondary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${currentG.toInt()}/${targetG}g",
                fontSize = 12.sp,
                color = CalorieTrackerColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(CalorieTrackerColors.SurfaceMuted)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun SelectablePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    accentColor: Color = CalorieTrackerColors.Primary,
    accentSoft: Color = CalorieTrackerColors.PrimarySoft,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentSoft else CalorieTrackerColors.SurfaceMuted,
        border = if (selected) BorderStroke(1.5.dp, accentColor) else null
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) accentColor else CalorieTrackerColors.TextPrimary
        )
    }
}
