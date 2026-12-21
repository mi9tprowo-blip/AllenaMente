package com.example.ui.theme

import android.app.Activity
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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

/** Outline for cards in styles that use borders; `null` (tonal surface only) otherwise. */
fun AllenaMenteStyleTokens.border(color: Color): BorderStroke? =
    if (cardBorderWidth > 0.dp) BorderStroke(cardBorderWidth, color) else null

val LocalPillarColors = staticCompositionLocalOf { LightPillarColors }
val LocalStyleTokens = staticCompositionLocalOf {
    AllenaMenteStyleTokens(
        theme = AppTheme.ZEN_PEBBLE,
        themeMode = ThemeMode.SYSTEM,
        isDark = false,
        cardCornerRadius = 28.dp,
        cardBorderWidth = 0.dp,
        nightCalmAudio = false,
        preset = GenerationalPreset.STANDARD
    )
}
val LocalThemeManager = staticCompositionLocalOf<GlobalThemeManager?> { null }

/**
 * True when the user disabled animations in Android settings ("Rimuovi animazioni" /
 * animator duration scale = 0). Decorative infinite animations must stop in that case.
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** Material 3 Expressive shape scale (corner sizes from the M3E spec, tighter for Neo-Brutalist). */
fun expressiveShapes(appTheme: AppTheme): Shapes {
    val brutal = appTheme == AppTheme.NEO_BRUTALIST
    return Shapes(
        extraSmall = RoundedCornerShape(if (brutal) 4.dp else 8.dp),
        small = RoundedCornerShape(if (brutal) 6.dp else 12.dp),
        medium = RoundedCornerShape(if (brutal) 10.dp else 20.dp),
        large = RoundedCornerShape(if (brutal) 12.dp else 28.dp),
        largeIncreased = RoundedCornerShape(if (brutal) 14.dp else 32.dp),
        extraLarge = RoundedCornerShape(if (brutal) 16.dp else 40.dp),
        extraLargeIncreased = RoundedCornerShape(if (brutal) 18.dp else 48.dp),
        extraExtraLarge = RoundedCornerShape(if (brutal) 20.dp else 56.dp)
    )
}

@Composable
private fun animateScheme(target: ColorScheme, spec: AnimationSpec<Color>): ColorScheme {
    @Composable
    fun Color.anim(label: String): Color = animateColorAsState(this, spec, label = label).value
    // Every role is animated so a theme switch cross-fades uniformly (before, only 15 of ~36
    // roles were animated and the rest snapped).
    return target.copy(
        primary = target.primary.anim("primary"),
        onPrimary = target.onPrimary.anim("onPrimary"),
        primaryContainer = target.primaryContainer.anim("primaryContainer"),
        onPrimaryContainer = target.onPrimaryContainer.anim("onPrimaryContainer"),
        inversePrimary = target.inversePrimary.anim("inversePrimary"),
        secondary = target.secondary.anim("secondary"),
        onSecondary = target.onSecondary.anim("onSecondary"),
        secondaryContainer = target.secondaryContainer.anim("secondaryContainer"),
        onSecondaryContainer = target.onSecondaryContainer.anim("onSecondaryContainer"),
        tertiary = target.tertiary.anim("tertiary"),
        onTertiary = target.onTertiary.anim("onTertiary"),
        tertiaryContainer = target.tertiaryContainer.anim("tertiaryContainer"),
        onTertiaryContainer = target.onTertiaryContainer.anim("onTertiaryContainer"),
        background = target.background.anim("background"),
        onBackground = target.onBackground.anim("onBackground"),
        surface = target.surface.anim("surface"),
        onSurface = target.onSurface.anim("onSurface"),
        surfaceVariant = target.surfaceVariant.anim("surfaceVariant"),
        onSurfaceVariant = target.onSurfaceVariant.anim("onSurfaceVariant"),
        surfaceTint = target.surfaceTint.anim("surfaceTint"),
        inverseSurface = target.inverseSurface.anim("inverseSurface"),
        inverseOnSurface = target.inverseOnSurface.anim("inverseOnSurface"),
        error = target.error.anim("error"),
        onError = target.onError.anim("onError"),
        errorContainer = target.errorContainer.anim("errorContainer"),
        onErrorContainer = target.onErrorContainer.anim("onErrorContainer"),
        outline = target.outline.anim("outline"),
        outlineVariant = target.outlineVariant.anim("outlineVariant"),
        surfaceBright = target.surfaceBright.anim("surfaceBright"),
        surfaceDim = target.surfaceDim.anim("surfaceDim"),
        surfaceContainer = target.surfaceContainer.anim("surfaceContainer"),
        surfaceContainerHigh = target.surfaceContainerHigh.anim("surfaceContainerHigh"),
        surfaceContainerHighest = target.surfaceContainerHighest.anim("surfaceContainerHighest"),
        surfaceContainerLow = target.surfaceContainerLow.anim("surfaceContainerLow"),
        surfaceContainerLowest = target.surfaceContainerLowest.anim("surfaceContainerLowest")
    )
}

@Composable
fun AllenaMenteTheme(
    appTheme: AppTheme = AppTheme.ZEN_PEBBLE,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    preset: GenerationalPreset = GenerationalPreset.STANDARD,
    useDynamicColor: Boolean = false,
    themeManager: GlobalThemeManager? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val reduceMotionState = remember(context) {
        androidx.compose.runtime.mutableStateOf(
            runCatching {
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
            }.getOrDefault(false)
        )
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                reduceMotionState.value = runCatching {
                    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                }.getOrDefault(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val reduceMotion = reduceMotionState.value

    // Expressive motion = spring physics with overshoot; standard (no bounce) when motion is reduced.
    val motionScheme = if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive()
    val targetScheme = remember(appTheme, isDark, useDynamicColor, context) {
        if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            colorSchemeFor(appTheme, isDark)
        }
    }
    val colorScheme = animateScheme(targetScheme, motionScheme.slowEffectsSpec())
    val pillarColors = if (isDark) DarkPillarColors else LightPillarColors

    val brutal = appTheme == AppTheme.NEO_BRUTALIST
    val styleTokens = remember(appTheme, themeMode, isDark, preset, brutal) {
        AllenaMenteStyleTokens(
            theme = appTheme,
            themeMode = themeMode,
            isDark = isDark,
            cardCornerRadius = if (brutal) 12.dp else 28.dp,
            // Expressive surfaces rely on tonal containers, not outlines. Borders stay only where
            // they carry meaning: Neo-Brutalist style and the high-contrast Senior preset.
            cardBorderWidth = if (brutal || preset.highContrastBorders) 2.dp else 0.dp,
            nightCalmAudio = isDark || appTheme == AppTheme.OBSIDIAN_DARK,
            preset = preset
        )
    }

    val typography = remember(preset.fontScale) { scaledAllenaMenteTypography(preset.fontScale) }
    val shapes = remember(appTheme) { expressiveShapes(appTheme) }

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
        LocalThemeManager provides themeManager,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = shapes,
            typography = typography,
            content = content
        )
    }
}
