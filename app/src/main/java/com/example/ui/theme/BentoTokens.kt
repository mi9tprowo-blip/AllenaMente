package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Shared design tokens for the AllenaMente "Expressive Bento" visual language.
 * Keeps corner radii, spacing, borders, press-scale motion, and bottom-bar safe padding
 * strictly consistent across Oggi, Allenati, and Progressi in both Light/Dark and Material You.
 */
object BentoTokens {
    val TileCornerRadius = 26.dp
    val HeroCornerRadius = 28.dp
    val StatCornerRadius = 22.dp
    val GridSpacing = 12.dp
    val TileBorderWidth = 1.2.dp
    val FloatingBarElevation = 10.dp
    val FloatingBarTonalElevation = 6.dp
    val BottomBarSafePadding = 36.dp
    val SubScreenBottomSafePadding = 40.dp

    const val TilePressScale = 0.96f
    const val RowPressScale = 0.98f

    const val LightTileFillAlpha = 0.14f
    const val DarkTileFillAlpha = 0.20f
    const val TileBorderIdleAlpha = 0.24f
    const val TileBorderActiveAlpha = 0.55f
    const val WatermarkLightAlpha = 0.18f
    const val WatermarkDarkAlpha = 0.22f

    fun tileFill(accent: Color, isDark: Boolean): Color =
        accent.copy(alpha = if (isDark) DarkTileFillAlpha else LightTileFillAlpha)

    fun tileBorder(accent: Color, active: Boolean = false): Color =
        accent.copy(alpha = if (active) TileBorderActiveAlpha else TileBorderIdleAlpha)

    fun watermarkFill(accent: Color, isDark: Boolean): Color =
        accent.copy(alpha = if (isDark) WatermarkDarkAlpha else WatermarkLightAlpha)

    /** Deep botanical emerald surface reserved for high-emphasis hero CTAs in Oggi/Allenati/Progressi. */
    @Composable
    fun heroGradientColors(): List<Color> = listOf(
        Color(0xFF0E3D36),
        Color(0xFF175C50)
    )
}
