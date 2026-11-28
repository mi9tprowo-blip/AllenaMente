package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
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

    val colorScheme = colorSchemeFor(appTheme, isDark)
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
