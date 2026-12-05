package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AppTheme

@Immutable
data class AllenaMenteStyleTokens(
    val theme: AppTheme,
    val themeMode: ThemeMode,
    val isDark: Boolean,
    val cardCornerRadius: Dp,
    val cardBorderWidth: Dp,
    val nightCalmAudio: Boolean,
    val preset: GenerationalPreset
)

val LocalPillarColors = staticCompositionLocalOf { LightPillarColors }
val LocalStyleTokens = staticCompositionLocalOf {
    AllenaMenteStyleTokens(
        theme = AppTheme.ZEN_PEBBLE,
        themeMode = ThemeMode.SYSTEM,
        isDark = false,
        cardCornerRadius = 22.dp,
        cardBorderWidth = 1.dp,
        nightCalmAudio = false,
        preset = GenerationalPreset.STANDARD
    )
}
val LocalThemeManager = staticCompositionLocalOf<GlobalThemeManager?> { null }

@Composable
fun AllenaMenteTheme(
    appTheme: AppTheme = AppTheme.ZEN_PEBBLE,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    preset: GenerationalPreset = GenerationalPreset.STANDARD,
    themeManager: GlobalThemeManager? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val targetScheme = colorSchemeFor(appTheme, isDark)
    val colorSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 340)
    val animPrimary by animateColorAsState(targetScheme.primary, colorSpec, label = "theme_primary")
    val animOnPrimary by animateColorAsState(targetScheme.onPrimary, colorSpec, label = "theme_onPrimary")
    val animPrimaryContainer by animateColorAsState(targetScheme.primaryContainer, colorSpec, label = "theme_primaryContainer")
    val animOnPrimaryContainer by animateColorAsState(targetScheme.onPrimaryContainer, colorSpec, label = "theme_onPrimaryContainer")
    val animSecondary by animateColorAsState(targetScheme.secondary, colorSpec, label = "theme_secondary")
    val animSecondaryContainer by animateColorAsState(targetScheme.secondaryContainer, colorSpec, label = "theme_secondaryContainer")
    val animTertiary by animateColorAsState(targetScheme.tertiary, colorSpec, label = "theme_tertiary")
    val animBackground by animateColorAsState(targetScheme.background, colorSpec, label = "theme_background")
    val animOnBackground by animateColorAsState(targetScheme.onBackground, colorSpec, label = "theme_onBackground")
    val animSurface by animateColorAsState(targetScheme.surface, colorSpec, label = "theme_surface")
    val animOnSurface by animateColorAsState(targetScheme.onSurface, colorSpec, label = "theme_onSurface")
    val animSurfaceVariant by animateColorAsState(targetScheme.surfaceVariant, colorSpec, label = "theme_surfaceVariant")
    val animOnSurfaceVariant by animateColorAsState(targetScheme.onSurfaceVariant, colorSpec, label = "theme_onSurfaceVariant")
    val animOutline by animateColorAsState(targetScheme.outline, colorSpec, label = "theme_outline")
    val animOutlineVariant by animateColorAsState(targetScheme.outlineVariant, colorSpec, label = "theme_outlineVariant")

    val colorScheme = targetScheme.copy(
        primary = animPrimary,
        onPrimary = animOnPrimary,
        primaryContainer = animPrimaryContainer,
        onPrimaryContainer = animOnPrimaryContainer,
        secondary = animSecondary,
        secondaryContainer = animSecondaryContainer,
        tertiary = animTertiary,
        background = animBackground,
        onBackground = animOnBackground,
        surface = animSurface,
        onSurface = animOnSurface,
        surfaceVariant = animSurfaceVariant,
        onSurfaceVariant = animOnSurfaceVariant,
        outline = animOutline,
        outlineVariant = animOutlineVariant
    )
    val pillarColors = if (isDark) DarkPillarColors else LightPillarColors

    val baseCorner = when (appTheme) {
        AppTheme.ZEN_PEBBLE -> 22.dp
        AppTheme.WARM_GLASS -> 24.dp
        AppTheme.NEO_BRUTALIST -> 10.dp
        AppTheme.OBSIDIAN_DARK -> 22.dp
    }
    val baseBorder = if (appTheme == AppTheme.NEO_BRUTALIST || preset.highContrastBorders) 2.dp else 1.dp

    val styleTokens = AllenaMenteStyleTokens(
        theme = appTheme,
        themeMode = themeMode,
        isDark = isDark,
        cardCornerRadius = baseCorner,
        cardBorderWidth = baseBorder,
        nightCalmAudio = isDark || appTheme == AppTheme.OBSIDIAN_DARK,
        preset = preset
    )

    val shapes = Shapes(
        small = RoundedCornerShape(if (appTheme == AppTheme.NEO_BRUTALIST) 6.dp else 12.dp),
        medium = RoundedCornerShape(styleTokens.cardCornerRadius),
        large = RoundedCornerShape(if (appTheme == AppTheme.NEO_BRUTALIST) 12.dp else 28.dp)
    )

    val typography = remember(preset.fontScale) {
        scaledAllenaMenteTypography(preset.fontScale)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalPillarColors provides pillarColors,
        LocalStyleTokens provides styleTokens,
        LocalThemeManager provides themeManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
