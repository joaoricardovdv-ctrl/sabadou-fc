package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode(val label: String, val subtitle: String) {
    CLASSIC_SABADOU("Clássico Sabadou", "Azul Marinho & Vermelho Clube"),
    DARK_GRAPHITE("Modo Escuro", "Grafite Profissional"),
    LIGHT("Modo Claro", "Cinza Gelo & Marinho")
}

@Immutable
data class SabadouExtendedColors(
    val themeMode: AppThemeMode,
    val isDarkAppearance: Boolean,
    val screenBg: Color,
    val headerBg: Color,
    val cardBg: Color,
    val cardElevatedBg: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentRed: Color,
    val positiveGreen: Color,
    val drawAmber: Color,
    val starGold: Color,
    val highlightRowBg: Color,
    val avatarBg: Color,
    val avatarBorder: Color
)

val LocalSabadouColors = staticCompositionLocalOf {
    SabadouExtendedColors(
        themeMode = AppThemeMode.CLASSIC_SABADOU,
        isDarkAppearance = true,
        screenBg = SabadouNavyDeep,
        headerBg = SabadouNavyPrimary,
        cardBg = SabadouNavyCard,
        cardElevatedBg = SabadouNavyCardElevated,
        borderSubtle = SabadouNavyBorder,
        textPrimary = SabadouPureWhite,
        textSecondary = SabadouIceBlue,
        accentRed = SabadouRed,
        positiveGreen = SportEmerald,
        drawAmber = SportAmber,
        starGold = SportGold,
        highlightRowBg = Color(0xFF233882),
        avatarBg = SabadouNavyPrimary,
        avatarBorder = SabadouIceBlue
    )
}

private val ClassicColorScheme = darkColorScheme(
    primary = SabadouRed,
    onPrimary = SabadouPureWhite,
    primaryContainer = SabadouNavyCardElevated,
    onPrimaryContainer = SabadouPureWhite,
    secondary = SabadouIceBlue,
    onSecondary = SabadouNavyDeep,
    secondaryContainer = SabadouNavyCard,
    onSecondaryContainer = SabadouPureWhite,
    tertiary = SportGold,
    onTertiary = SabadouNavyDeep,
    background = SabadouNavyDeep,
    onBackground = SabadouPureWhite,
    surface = SabadouNavyCard,
    onSurface = SabadouPureWhite,
    surfaceVariant = SabadouNavyPrimary,
    onSurfaceVariant = SabadouIceBlue,
    outline = SabadouNavyBorder,
    error = SabadouRed,
    onError = SabadouPureWhite
)

private val GraphiteColorScheme = darkColorScheme(
    primary = SabadouRed,
    onPrimary = SabadouPureWhite,
    primaryContainer = GraphiteCardElevated,
    onPrimaryContainer = SabadouPureWhite,
    secondary = SabadouIceBlue,
    onSecondary = GraphiteBg,
    secondaryContainer = GraphiteCard,
    onSecondaryContainer = SabadouPureWhite,
    tertiary = SportGold,
    onTertiary = GraphiteBg,
    background = GraphiteBg,
    onBackground = SabadouPureWhite,
    surface = GraphiteCard,
    onSurface = SabadouPureWhite,
    surfaceVariant = GraphiteCardElevated,
    onSurfaceVariant = SabadouIceBlue,
    outline = GraphiteBorder,
    error = SabadouRed,
    onError = SabadouPureWhite
)

private val LightThemeColorScheme = lightColorScheme(
    primary = SabadouRed,
    onPrimary = SabadouPureWhite,
    primaryContainer = LightCardElevated,
    onPrimaryContainer = SabadouNavyPrimary,
    secondary = SabadouNavyPrimary,
    onSecondary = SabadouPureWhite,
    secondaryContainer = LightCard,
    onSecondaryContainer = SabadouNavyPrimary,
    tertiary = SportAmber,
    onTertiary = SabadouPureWhite,
    background = LightBg,
    onBackground = SabadouNavyPrimary,
    surface = LightCard,
    onSurface = SabadouNavyPrimary,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder,
    error = SabadouRed,
    onError = SabadouPureWhite
)

val SabadouShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SabadouTheme(
    themeMode: AppThemeMode = AppThemeMode.CLASSIC_SABADOU,
    content: @Composable () -> Unit
) {
    val extendedColors = when (themeMode) {
        AppThemeMode.CLASSIC_SABADOU -> SabadouExtendedColors(
            themeMode = themeMode,
            isDarkAppearance = true,
            screenBg = SabadouNavyDeep,
            headerBg = SabadouNavyPrimary,
            cardBg = SabadouNavyCard,
            cardElevatedBg = SabadouNavyCardElevated,
            borderSubtle = SabadouNavyBorder,
            textPrimary = SabadouPureWhite,
            textSecondary = SabadouIceBlue,
            accentRed = SabadouRed,
            positiveGreen = SportEmerald,
            drawAmber = SportAmber,
            starGold = SportGold,
            highlightRowBg = Color(0xFF263E91),
            avatarBg = SabadouNavyPrimary,
            avatarBorder = SabadouIceBlue
        )
        AppThemeMode.DARK_GRAPHITE -> SabadouExtendedColors(
            themeMode = themeMode,
            isDarkAppearance = true,
            screenBg = GraphiteBg,
            headerBg = GraphiteCard,
            cardBg = GraphiteCard,
            cardElevatedBg = GraphiteCardElevated,
            borderSubtle = GraphiteBorder,
            textPrimary = SabadouPureWhite,
            textSecondary = SabadouIceBlue,
            accentRed = SabadouRed,
            positiveGreen = SportEmerald,
            drawAmber = SportAmber,
            starGold = SportGold,
            highlightRowBg = Color(0xFF272D38),
            avatarBg = SabadouNavyPrimary,
            avatarBorder = SabadouIceBlue
        )
        AppThemeMode.LIGHT -> SabadouExtendedColors(
            themeMode = themeMode,
            isDarkAppearance = false,
            screenBg = LightBg,
            headerBg = SabadouNavyPrimary,
            cardBg = LightCard,
            cardElevatedBg = LightCardElevated,
            borderSubtle = LightBorder,
            textPrimary = SabadouNavyPrimary,
            textSecondary = LightSecondaryText,
            accentRed = SabadouRed,
            positiveGreen = SportEmeraldDark,
            drawAmber = SportAmber,
            starGold = SportAmber,
            highlightRowBg = Color(0xFFE4EBF8),
            avatarBg = SabadouNavyPrimary,
            avatarBorder = SabadouNavyBorder
        )
    }

    val colorScheme = when (themeMode) {
        AppThemeMode.CLASSIC_SABADOU -> ClassicColorScheme
        AppThemeMode.DARK_GRAPHITE -> GraphiteColorScheme
        AppThemeMode.LIGHT -> LightThemeColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                    themeMode == AppThemeMode.LIGHT
            }
        }
    }

    CompositionLocalProvider(LocalSabadouColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SabadouTypography,
            shapes = SabadouShapes,
            content = content
        )
    }
}
