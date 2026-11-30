package com.payent.delivery.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalIsDarkTheme = staticCompositionLocalOf { true }

val ColorScheme.isDark: Boolean
    get() = this.background == DarkBackground || this.surface == DarkSurface

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryWhite,
    onPrimary = PrimaryBlack,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = TextPrimaryDark,
    secondary = TextSecondaryDark,
    onSecondary = PrimaryBlack,
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = DarkBorder,
    outlineVariant = DarkBorderSubtle,
    error = StatusError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlack,
    onPrimary = PrimaryWhite,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = TextPrimaryLight,
    secondary = TextSecondaryLight,
    onSecondary = PrimaryWhite,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightBorder,
    outlineVariant = LightBorderSubtle,
    error = StatusError,
    onError = Color.White
)

@Composable
fun PayentDeliveryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val payentColors = if (darkTheme) DarkPayentColors else LightPayentColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        androidx.compose.runtime.LaunchedEffect(darkTheme) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalPayentColors provides payentColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}

data class PayentColors(
    val isDark: Boolean,
    val screenBackground: Color,
    val cardBackground: Color,
    val subtleSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val borderSubtle: Color,
    val error: Color,
    val primaryActionBg: Color,
    val primaryActionFg: Color,
    val disabledActionBg: Color,
    val disabledActionFg: Color,
    val accentGreen: Color,
    val accentGreenBg: Color,
    val accentGreenBorder: Color,
    val accentError: Color,
    val accentErrorBg: Color,
    val accentErrorBorder: Color
)

val DarkPayentColors = PayentColors(
    isDark = true,
    screenBackground = DarkBackground,
    cardBackground = DarkSurface,
    subtleSurface = DarkSurfaceVariant,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    border = DarkBorder,
    borderSubtle = DarkBorderSubtle,
    error = StatusError,
    primaryActionBg = PrimaryWhite,
    primaryActionFg = PrimaryBlack,
    disabledActionBg = DarkBorder,
    disabledActionFg = TextMutedDark,
    accentGreen = OnlineGreen,
    accentGreenBg = Color(0xFF0D2818),
    accentGreenBorder = Color(0xFF1B4D2E),
    accentError = StatusError,
    accentErrorBg = Color(0xFF2D1214),
    accentErrorBorder = Color(0xFF5C1D24)
)

val LightPayentColors = PayentColors(
    isDark = false,
    screenBackground = LightBackground,
    cardBackground = LightSurface,
    subtleSurface = LightSurfaceVariant,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    border = LightBorder,
    borderSubtle = LightBorderSubtle,
    error = StatusError,
    primaryActionBg = PrimaryBlack,
    primaryActionFg = PrimaryWhite,
    disabledActionBg = LightBorder,
    disabledActionFg = TextMutedLight,
    accentGreen = OnlineGreen,
    accentGreenBg = Color(0xFFE8F5E9),
    accentGreenBorder = Color(0xFFC8E6C9),
    accentError = StatusError,
    accentErrorBg = Color(0xFFFFEBEE),
    accentErrorBorder = Color(0xFFFFCDD2)
)

val LocalPayentColors = staticCompositionLocalOf { DarkPayentColors }
