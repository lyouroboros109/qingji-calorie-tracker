package com.jlsw.calorietracker.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jlsw.calorietracker.core.calc.EquivalentFood
import com.jlsw.calorietracker.core.calc.FoodEquivalents
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import kotlin.math.floor

@Composable
fun EquivalentFoodStackBar(
    eatenKcal: Int,
    equivalentFood: EquivalentFood,
    equivalentText: String,
    onCycleFood: () -> Unit,
    modifier: Modifier = Modifier
) {
    val count = FoodEquivalents.convert(eatenKcal, equivalentFood)
    val maxSlots = 8
    val fullTotal = floor(count).toInt().coerceAtLeast(0)
    val fractional = count - fullTotal
    val hasPartial = fractional >= 0.15
    val visibleFull = fullTotal.coerceAtMost(maxSlots)
    val showPartial = hasPartial && visibleFull < maxSlots
    val overflow = (fullTotal - maxSlots).coerceAtLeast(0)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onCycleFood),
        shape = RoundedCornerShape(14.dp),
        color = CalorieTrackerColors.Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = equivalentText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = CalorieTrackerColors.TextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "切换参照",
                        fontSize = 11.sp,
                        color = CalorieTrackerColors.TextHint
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        Icons.Rounded.SwapHoriz,
                        contentDescription = "切换等效食物",
                        tint = CalorieTrackerColors.TextHint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (visibleFull == 0 && !showPartial) {
                    FoodMiniIcon(food = equivalentFood, fillFraction = 0.25f, ghost = true)
                    Text(
                        text = "今天还未记录热量",
                        fontSize = 11.sp,
                        color = CalorieTrackerColors.TextHint
                    )
                } else {
                    repeat(visibleFull) {
                        FoodMiniIcon(food = equivalentFood, fillFraction = 1f, ghost = false)
                    }
                    if (showPartial) {
                        FoodMiniIcon(
                            food = equivalentFood,
                            fillFraction = fractional.toFloat().coerceIn(0.25f, 0.85f),
                            ghost = false
                        )
                    }
                    if (overflow > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CalorieTrackerColors.PrimaryGreenSoft
                        ) {
                            Text(
                                text = "+$overflow",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CalorieTrackerColors.PrimaryGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodMiniIcon(
    food: EquivalentFood,
    fillFraction: Float,
    ghost: Boolean
) {
    val bowlAccent = CalorieTrackerColors.Primary
    val bowlFoot = if (CalorieTrackerColors.IsDark) Color(0xFF7060DB) else Color(0xFF5644C9)
    val riceHighlight = if (CalorieTrackerColors.IsDark) Color(0xFFEDECE8) else Color(0xFFFFFFFF)

    Canvas(modifier = Modifier.size(22.dp)) {
        if (ghost) {
            drawEquivalentGlyph(food, alpha = 0.28f, bowlAccent, bowlFoot, riceHighlight)
        } else if (fillFraction >= 0.99f) {
            drawEquivalentGlyph(food, alpha = 1f, bowlAccent, bowlFoot, riceHighlight)
        } else {
            // Faint silhouette + clipped filled left portion for intuitive partial food icon
            drawEquivalentGlyph(food, alpha = 0.22f, bowlAccent, bowlFoot, riceHighlight)
            clipRect(right = size.width * fillFraction) {
                drawEquivalentGlyph(food, alpha = 1f, bowlAccent, bowlFoot, riceHighlight)
            }
        }
    }
}

private fun DrawScope.drawEquivalentGlyph(
    food: EquivalentFood,
    alpha: Float,
    bowlAccent: Color,
    bowlFoot: Color,
    riceHighlight: Color
) {
    val w = size.width
    val h = size.height
    when (food) {
        EquivalentFood.RICE_BOWL -> {
            // Fluffy white rice dome
            drawArc(
                color = riceHighlight.copy(alpha = alpha),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.14f, h * 0.16f),
                size = Size(w * 0.72f, h * 0.56f)
            )
            drawArc(
                color = Color(0xFFDAD5CC).copy(alpha = alpha),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.14f, h * 0.16f),
                size = Size(w * 0.72f, h * 0.56f),
                style = Stroke(width = w * 0.06f)
            )
            // Soft violet ceramic bowl matching new theme
            drawArc(
                color = bowlAccent.copy(alpha = alpha),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.08f, h * 0.24f),
                size = Size(w * 0.84f, h * 0.66f)
            )
            // Base foot
            drawRoundRect(
                color = bowlFoot.copy(alpha = alpha),
                topLeft = Offset(w * 0.30f, h * 0.84f),
                size = Size(w * 0.40f, h * 0.10f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        EquivalentFood.MILK_TEA -> {
            // Straw
            drawLine(
                color = Color(0xFF6B736E).copy(alpha = alpha),
                start = Offset(w * 0.56f, h * 0.04f),
                end = Offset(w * 0.50f, h * 0.30f),
                strokeWidth = w * 0.10f,
                cap = StrokeCap.Round
            )
            // Cup body trapezoid
            val cupPath = Path().apply {
                moveTo(w * 0.20f, h * 0.28f)
                lineTo(w * 0.80f, h * 0.28f)
                lineTo(w * 0.72f, h * 0.92f)
                lineTo(w * 0.28f, h * 0.92f)
                close()
            }
            drawPath(cupPath, color = Color(0xFFE7BA8C).copy(alpha = alpha))
            // Lid
            drawRoundRect(
                color = Color(0xFFFFF4E6).copy(alpha = alpha),
                topLeft = Offset(w * 0.16f, h * 0.22f),
                size = Size(w * 0.68f, h * 0.12f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Boba pearls at bottom
            val pearlColor = Color(0xFF4A3222).copy(alpha = alpha)
            drawCircle(pearlColor, radius = w * 0.065f, center = Offset(w * 0.39f, h * 0.82f))
            drawCircle(pearlColor, radius = w * 0.065f, center = Offset(w * 0.52f, h * 0.84f))
            drawCircle(pearlColor, radius = w * 0.065f, center = Offset(w * 0.63f, h * 0.80f))
        }

        EquivalentFood.BURGER -> {
            // Top bun
            drawArc(
                color = Color(0xFFF2A649).copy(alpha = alpha),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.10f, h * 0.14f),
                size = Size(w * 0.80f, h * 0.54f)
            )
            // Lettuce strip
            drawRoundRect(
                color = Color(0xFF43C579).copy(alpha = alpha),
                topLeft = Offset(w * 0.08f, h * 0.44f),
                size = Size(w * 0.84f, h * 0.12f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Patty
            drawRoundRect(
                color = Color(0xFF7C4426).copy(alpha = alpha),
                topLeft = Offset(w * 0.10f, h * 0.56f),
                size = Size(w * 0.80f, h * 0.15f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Bottom bun
            drawRoundRect(
                color = Color(0xFFE5983D).copy(alpha = alpha),
                topLeft = Offset(w * 0.12f, h * 0.72f),
                size = Size(w * 0.76f, h * 0.16f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }

        EquivalentFood.STEAMED_BUN -> {
            // Fluffy steamed bun dome
            drawArc(
                color = Color(0xFFF6EFE4).copy(alpha = alpha),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.08f, h * 0.20f),
                size = Size(w * 0.84f, h * 0.92f)
            )
            drawRoundRect(
                color = Color(0xFFEDE2D1).copy(alpha = alpha),
                topLeft = Offset(w * 0.10f, h * 0.66f),
                size = Size(w * 0.80f, h * 0.18f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawArc(
                color = Color(0xFFD5C7B2).copy(alpha = alpha),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.08f, h * 0.20f),
                size = Size(w * 0.84f, h * 0.92f),
                style = Stroke(width = w * 0.06f)
            )
        }
    }
}
