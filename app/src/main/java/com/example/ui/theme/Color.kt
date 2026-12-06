package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.model.AppTheme

// 4 Cognitive Pillar Signature Accents (WCAG AA >= 4.5:1 on light surfaces)
val PillarLogicAmber = Color(0xFFB45309)
val PillarLogicAmberLight = Color(0xFFF59E0B)
val PillarMemoryTeal = Color(0xFF0F766E)
val PillarMemoryTealLight = Color(0xFF14B8A6)
val PillarReflexRose = Color(0xFFBE123C)
val PillarReflexRoseLight = Color(0xFFF43F5E)
val PillarEmpathyIndigo = Color(0xFF4338CA)
val PillarEmpathyIndigoLight = Color(0xFF6366F1)

@Immutable
data class PillarColors(
    val logic: Color,
    val memory: Color,
    val reflex: Color,
    val empathy: Color,
    val streakIce: Color,
    val streakFlame: Color,
    val success: Color,
    val warning: Color
)

val LightPillarColors = PillarColors(
    logic = PillarLogicAmber,
    memory = PillarMemoryTeal,
    reflex = PillarReflexRose,
    empathy = PillarEmpathyIndigo,
    streakIce = Color(0xFF0369A1),
    streakFlame = Color(0xFFC2410C),
    success = Color(0xFF15803D),
    warning = Color(0xFFB45309)
)

val DarkPillarColors = PillarColors(
    logic = Color(0xFFFBBF24),
    memory = Color(0xFF2DD4BF),
    reflex = Color(0xFFFB7185),
    empathy = Color(0xFF818CF8),
    streakIce = Color(0xFF38BDF8),
    streakFlame = Color(0xFFFB923C),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24)
)

// Theme 1: Zen Garden Pebble — Light & Dark
val ZenPebbleColorScheme = lightColorScheme(
    primary = Color(0xFF1E5E53),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDECE4),
    onPrimaryContainer = Color(0xFF062C25),
    secondary = Color(0xFF4F5D57),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE5DF),
    onSecondaryContainer = Color(0xFF18241F),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFDE6C4),
    onTertiaryContainer = Color(0xFF3B1900),
    background = Color(0xFFF5F3EE),
    onBackground = Color(0xFF161C19),
    surface = Color(0xFFFCFBF8),
    onSurface = Color(0xFF161C19),
    surfaceVariant = Color(0xFFE8E4DC),
    onSurfaceVariant = Color(0xFF3E4541),
    outline = Color(0xFF767067),
    outlineVariant = Color(0xFFD1CBC0),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF)
)

val ZenPebbleDarkColorScheme = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFA7B8B0),
    onSecondary = Color(0xFF13221C),
    secondaryContainer = Color(0xFF263830),
    onSecondaryContainer = Color(0xFFDCE7E1),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF422006),
    tertiaryContainer = Color(0xFF713F12),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0E1513),
    onBackground = Color(0xFFECF2EF),
    surface = Color(0xFF151F1C),
    onSurface = Color(0xFFECF2EF),
    surfaceVariant = Color(0xFF212E2A),
    onSurfaceVariant = Color(0xFFC2CFC9),
    outline = Color(0xFF4A5D56),
    outlineVariant = Color(0xFF293833),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

// Theme 2: Warm Liquid Glass — Light & Dark
val WarmGlassColorScheme = lightColorScheme(
    primary = Color(0xFFC2410C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE4D6),
    onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFF4338CA),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF042F2E),
    background = Color(0xFFFFF8F3),
    onBackground = Color(0xFF1F1612),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F1612),
    surfaceVariant = Color(0xFFF5E6DC),
    onSurfaceVariant = Color(0xFF574238),
    outline = Color(0xFF9C7E6D),
    outlineVariant = Color(0xFFE7D0C1),
    error = Color(0xFFBE123C),
    onError = Color(0xFFFFFFFF)
)

val WarmGlassDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFB923C),
    onPrimary = Color(0xFF431407),
    primaryContainer = Color(0xFF7C2D12),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFA5B4FC),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF17110F),
    onBackground = Color(0xFFF9EFEA),
    surface = Color(0xFF221A16),
    onSurface = Color(0xFFF9EFEA),
    surfaceVariant = Color(0xFF312520),
    onSurfaceVariant = Color(0xFFD7C3B8),
    outline = Color(0xFF6B5347),
    outlineVariant = Color(0xFF3E2F28),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519)
)

// Theme 3: Neo-Brutalist Raw — Light & Dark
val NeoBrutalistColorScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0F172A),
    secondary = Color(0xFF0F172A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEF08A),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFFBE185D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFCE7F3),
    onTertiaryContainer = Color(0xFF500724),
    background = Color(0xFFFAF9F2),
    onBackground = Color(0xFF0A0A0A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0A0A0A),
    surfaceVariant = Color(0xFFECEAE0),
    onSurfaceVariant = Color(0xFF262626),
    outline = Color(0xFF0A0A0A),
    outlineVariant = Color(0xFF262626),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

val NeoBrutalistDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0A1628),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFFDE047),
    onSecondary = Color(0xFF0A0A0A),
    secondaryContainer = Color(0xFF423A0C),
    onSecondaryContainer = Color(0xFFFEF9C3),
    tertiary = Color(0xFFF472B6),
    onTertiary = Color(0xFF4A0724),
    tertiaryContainer = Color(0xFF831843),
    onTertiaryContainer = Color(0xFFFCE7F3),
    background = Color(0xFF0A0A0A),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF141414),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF222222),
    onSurfaceVariant = Color(0xFFD4D4D4),
    outline = Color(0xFFE5E5E5),
    outlineVariant = Color(0xFF525252),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

// Theme 4: Obsidian Slate — Light & Dark
val ObsidianLightColorScheme = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF4338CA),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

val ObsidianDarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131C31),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF263347),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

fun colorSchemeFor(appTheme: AppTheme, isDark: Boolean): ColorScheme = when (appTheme) {
    AppTheme.ZEN_PEBBLE -> if (isDark) ZenPebbleDarkColorScheme else ZenPebbleColorScheme
    AppTheme.WARM_GLASS -> if (isDark) WarmGlassDarkColorScheme else WarmGlassColorScheme
    AppTheme.NEO_BRUTALIST -> if (isDark) NeoBrutalistDarkColorScheme else NeoBrutalistColorScheme
    AppTheme.OBSIDIAN_DARK -> if (isDark) ObsidianDarkColorScheme else ObsidianLightColorScheme
}.withDerivedRoles(isDark)

/**
 * The hand-made palettes only define the base roles. Material 3 components (navigation bars,
 * sheets, dialogs, menus, chips, cards…) read the `surfaceContainer*`, `surfaceDim/Bright`,
 * `inverse*` and `errorContainer` roles, which otherwise fall back to the baseline *purple*
 * Material palette. Here they are derived as tonal steps of the theme's own background tinted
 * with its primary colour, so every component matches the selected palette.
 */
fun ColorScheme.withDerivedRoles(isDark: Boolean): ColorScheme {
    fun mix(a: Color, b: Color, t: Float) = lerp(a, b, t)
    return if (isDark) {
        copy(
            surfaceTint = primary,
            surfaceDim = background,
            surfaceBright = mix(background, onSurface, 0.13f),
            surfaceContainerLowest = mix(background, Color.Black, 0.35f),
            surfaceContainerLow = mix(background, primary, 0.04f),
            surfaceContainer = mix(background, primary, 0.07f),
            surfaceContainerHigh = mix(mix(background, onSurface, 0.05f), primary, 0.08f),
            surfaceContainerHighest = mix(mix(background, onSurface, 0.09f), primary, 0.10f),
            inverseSurface = onSurface,
            inverseOnSurface = background,
            inversePrimary = mix(primary, Color.Black, 0.45f),
            errorContainer = mix(error, Color.Black, 0.62f),
            onErrorContainer = mix(error, Color.White, 0.72f),
            scrim = Color.Black
        )
    } else {
        copy(
            surfaceTint = primary,
            surfaceDim = mix(background, onSurface, 0.08f),
            surfaceBright = surface,
            surfaceContainerLowest = mix(surface, Color.White, 0.6f),
            surfaceContainerLow = mix(background, primary, 0.025f),
            surfaceContainer = mix(background, primary, 0.05f),
            surfaceContainerHigh = mix(mix(background, onSurface, 0.02f), primary, 0.07f),
            surfaceContainerHighest = mix(mix(background, onSurface, 0.04f), primary, 0.10f),
            inverseSurface = mix(onSurface, primary, 0.08f),
            inverseOnSurface = background,
            inversePrimary = mix(primary, Color.White, 0.5f),
            errorContainer = mix(error, Color.White, 0.84f),
            onErrorContainer = mix(error, Color.Black, 0.55f),
            scrim = Color.Black
        )
    }
}
