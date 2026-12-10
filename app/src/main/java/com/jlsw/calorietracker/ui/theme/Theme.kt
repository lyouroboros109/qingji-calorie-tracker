package com.jlsw.calorietracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object CalorieTrackerColors {
    val Background = Color(0xFFFAF8F5)
    val Card = Color(0xFFFFFFFF)
    val CardBorder = Color(0xFFEFECE6)
    val SurfaceMuted = Color(0xFFF3F0EA)

    val PrimaryGreen = Color(0xFF2DBE7E)
    val PrimaryGreenSoft = Color(0xFFE9F9F1)
    val AccentOrange = Color(0xFFFF8A3D)
    val AccentOrangeSoft = Color(0xFFFFF2E8)
    val OverBudgetRed = Color(0xFFE85D5D)
    val OverBudgetRedSoft = Color(0xFFFFEFEF)
    val WaterBlue = Color(0xFF3B9EFF)
    val WaterBlueSoft = Color(0xFFEAF4FF)
    val FastingPurple = Color(0xFF8B6CE8)
    val FastingPurpleSoft = Color(0xFFF2EEFF)

    val CarbAmber = Color(0xFFF4A236)
    val ProteinGreen = Color(0xFF2DBE7E)
    val FatCoral = Color(0xFFEC6B6B)

    val TextPrimary = Color(0xFF1F2421)
    val TextSecondary = Color(0xFF6B736E)
    val TextHint = Color(0xFF9BA39E)
}

private val LightColors = lightColorScheme(
    primary = CalorieTrackerColors.PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = CalorieTrackerColors.PrimaryGreenSoft,
    onPrimaryContainer = CalorieTrackerColors.TextPrimary,
    secondary = CalorieTrackerColors.AccentOrange,
    onSecondary = Color.White,
    background = CalorieTrackerColors.Background,
    onBackground = CalorieTrackerColors.TextPrimary,
    surface = CalorieTrackerColors.Card,
    onSurface = CalorieTrackerColors.TextPrimary,
    surfaceVariant = CalorieTrackerColors.SurfaceMuted,
    onSurfaceVariant = CalorieTrackerColors.TextSecondary,
    outline = CalorieTrackerColors.CardBorder,
    error = CalorieTrackerColors.OverBudgetRed,
    onError = Color.White
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        color = CalorieTrackerColors.TextPrimary,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = CalorieTrackerColors.TextPrimary,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = CalorieTrackerColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        color = CalorieTrackerColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        color = CalorieTrackerColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = CalorieTrackerColors.TextSecondary,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun CalorieTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        content = content
    )
}
