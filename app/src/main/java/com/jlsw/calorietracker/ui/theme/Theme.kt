package com.jlsw.calorietracker.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.jlsw.calorietracker.data.local.AppThemeMode

@Immutable
data class AppColorPalette(
    val isDark: Boolean,
    val background: Color,
    val headerGlow: Color,
    val card: Color,
    val cardBorder: Color,
    val surfaceMuted: Color,
    val primary: Color,
    val primarySoft: Color,
    val success: Color,
    val successSoft: Color,
    val accentOrange: Color,
    val accentOrangeSoft: Color,
    val overBudgetRed: Color,
    val overBudgetRedSoft: Color,
    val waterBlue: Color,
    val waterBlueSoft: Color,
    val fastingPurple: Color,
    val fastingPurpleSoft: Color,
    val carbAmber: Color,
    val proteinAccent: Color,
    val fatCoral: Color,
    val dockBackground: Color,
    val dockContent: Color,
    val dockActivePill: Color,
    val dockActiveContent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textHint: Color
)

val LightAppColors = AppColorPalette(
    isDark = false,
    background = Color(0xFFF4F4EF),       // Zumo warm stone off-white (zero green background)
    headerGlow = Color(0xFFEBE5FC),       // Macro Tracker soft lavender top wash
    card = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFEAE8E1),
    surfaceMuted = Color(0xFFECEAE3),
    primary = Color(0xFF6F5CE6),          // Soft refined violet accent
    primarySoft = Color(0xFFEFEBFD),
    success = Color(0xFF22A876),          // Subtle positive badge only
    successSoft = Color(0xFFE7F7F0),
    accentOrange = Color(0xFFF0913A),     // Warm amber-orange for activity & carbs
    accentOrangeSoft = Color(0xFFFFF2E6),
    overBudgetRed = Color(0xFFE35D6A),    // Soft coral-red for over-budget / fat
    overBudgetRedSoft = Color(0xFFFFEEF0),
    waterBlue = Color(0xFF2E96F5),        // Clear sky blue for hydration vessel
    waterBlueSoft = Color(0xFFE9F4FF),
    fastingPurple = Color(0xFF6F5CE6),
    fastingPurpleSoft = Color(0xFFEFEBFD),
    carbAmber = Color(0xFFF0913A),
    proteinAccent = Color(0xFF6F5CE6),
    fatCoral = Color(0xFFE35D6A),
    dockBackground = Color(0xFF181918),   // Zumo signature floating dark charcoal dock
    dockContent = Color(0xFF9EA29D),
    dockActivePill = Color(0xFF2D2C3A),
    dockActiveContent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF181918),
    textSecondary = Color(0xFF666963),
    textHint = Color(0xFF9A9D96)
)

val DarkAppColors = AppColorPalette(
    isDark = true,
    background = Color(0xFF111211),       // Zumo deep matte obsidian
    headerGlow = Color(0xFF1F1B33),       // Subtle nocturnal violet wash
    card = Color(0xFF1C1E1C),
    cardBorder = Color(0xFF2B2E2B),
    surfaceMuted = Color(0xFF272A27),
    primary = Color(0xFF9384FF),          // Luminous soft violet for dark mode
    primarySoft = Color(0xFF2A2447),
    success = Color(0xFF3BD19A),
    successSoft = Color(0xFF183329),
    accentOrange = Color(0xFFFFAA5B),
    accentOrangeSoft = Color(0xFF36281A),
    overBudgetRed = Color(0xFFF27984),
    overBudgetRedSoft = Color(0xFF3A1F23),
    waterBlue = Color(0xFF57AEFF),
    waterBlueSoft = Color(0xFF182C3F),
    fastingPurple = Color(0xFF9384FF),
    fastingPurpleSoft = Color(0xFF2A2447),
    carbAmber = Color(0xFFFFAA5B),
    proteinAccent = Color(0xFF9384FF),
    fatCoral = Color(0xFFF27984),
    dockBackground = Color(0xFF242624),
    dockContent = Color(0xFF9EA29D),
    dockActivePill = Color(0xFF373255),
    dockActiveContent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFF5F5F2),
    textSecondary = Color(0xFFA4A8A1),
    textHint = Color(0xFF747871)
)

val LocalAppColorPalette = staticCompositionLocalOf { LightAppColors }

/**
 * Theme-reactive color tokens. Keeps existing property names (including PrimaryGreen alias)
 * mapped cleanly to the new Zumo + Soft Violet palette in both Light and Dark modes.
 */
object CalorieTrackerColors {
    val IsDark: Boolean @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.isDark
    val Background: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.background
    val HeaderGlow: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.headerGlow
    val Card: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.card
    val CardBorder: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.cardBorder
    val SurfaceMuted: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.surfaceMuted

    val Primary: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.primary
    val PrimarySoft: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.primarySoft
    val PrimaryGreen: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.primary
    val PrimaryGreenSoft: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.primarySoft

    val Success: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.success
    val SuccessSoft: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.successSoft
    val AccentOrange: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.accentOrange
    val AccentOrangeSoft: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.accentOrangeSoft
    val OverBudgetRed: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.overBudgetRed
    val OverBudgetRedSoft: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.overBudgetRedSoft
    val WaterBlue: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.waterBlue
    val WaterBlueSoft: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.waterBlueSoft
    val FastingPurple: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.fastingPurple
    val FastingPurpleSoft: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.fastingPurpleSoft

    val CarbAmber: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.carbAmber
    val ProteinGreen: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.proteinAccent
    val FatCoral: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.fatCoral

    val DockBackground: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.dockBackground
    val DockContent: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.dockContent
    val DockActivePill: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.dockActivePill
    val DockActiveContent: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.dockActiveContent

    val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.textPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.textSecondary
    val TextHint: Color @Composable @ReadOnlyComposable get() = LocalAppColorPalette.current.textHint
}

private fun buildMaterialColorScheme(palette: AppColorPalette) = if (palette.isDark) {
    darkColorScheme(
        primary = palette.primary,
        onPrimary = Color.White,
        primaryContainer = palette.primarySoft,
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.accentOrange,
        onSecondary = Color.White,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.card,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceMuted,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.cardBorder,
        error = palette.overBudgetRed,
        onError = Color.White
    )
} else {
    lightColorScheme(
        primary = palette.primary,
        onPrimary = Color.White,
        primaryContainer = palette.primarySoft,
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.accentOrange,
        onSecondary = Color.White,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.card,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceMuted,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.cardBorder,
        error = palette.overBudgetRed,
        onError = Color.White
    )
}

private fun buildTypography(palette: AppColorPalette) = Typography(
    displayLarge = TextStyle(
        fontSize = 44.sp,
        fontWeight = FontWeight.Light,
        color = palette.textPrimary,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.Light,
        color = palette.textPrimary,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        color = palette.textPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        color = palette.textSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = palette.textSecondary,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun CalorieTrackerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val palette = if (useDark) DarkAppColors else LightAppColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = palette.background.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = palette.background.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalAppColorPalette provides palette) {
        MaterialTheme(
            colorScheme = buildMaterialColorScheme(palette),
            typography = buildTypography(palette),
            content = content
        )
    }
}
