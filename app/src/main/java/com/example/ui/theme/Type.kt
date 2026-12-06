package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// The bundled TTFs contain a single (Regular) weight. They are declared ONCE as Normal so Compose
// synthesises Medium/SemiBold/Bold/ExtraBold. Declaring the same file as "Bold" (as before)
// disabled synthesis, so every "bold" title actually rendered in the regular weight.
val SpaceGroteskFontFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))

val PlusJakartaSansFontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))

val JetBrainsMonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    line: Int,
    tracking: Double = 0.0
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

/**
 * Material 3 Expressive type scale: Space Grotesk for display/headline (character), Plus Jakarta
 * Sans for titles, body and labels (legibility). Labels no longer use a monospace font, which made
 * navigation and chips look like code; JetBrains Mono stays available for numeric read-outs.
 * Each role also has an *Emphasized* variant (heavier weight) used for hero moments.
 */
val AllenaMenteTypography = Typography(
    displayLarge = style(SpaceGroteskFontFamily, FontWeight.Bold, 57, 64, -0.25),
    displayMedium = style(SpaceGroteskFontFamily, FontWeight.Bold, 45, 52),
    displaySmall = style(SpaceGroteskFontFamily, FontWeight.Bold, 36, 44),
    headlineLarge = style(SpaceGroteskFontFamily, FontWeight.Bold, 32, 40, -0.3),
    headlineMedium = style(SpaceGroteskFontFamily, FontWeight.Bold, 28, 36, -0.2),
    headlineSmall = style(SpaceGroteskFontFamily, FontWeight.SemiBold, 24, 32),
    titleLarge = style(SpaceGroteskFontFamily, FontWeight.SemiBold, 22, 28),
    titleMedium = style(PlusJakartaSansFontFamily, FontWeight.SemiBold, 16, 24, 0.1),
    titleSmall = style(PlusJakartaSansFontFamily, FontWeight.SemiBold, 14, 20, 0.1),
    bodyLarge = style(PlusJakartaSansFontFamily, FontWeight.Normal, 16, 24, 0.2),
    bodyMedium = style(PlusJakartaSansFontFamily, FontWeight.Normal, 14, 20, 0.15),
    bodySmall = style(PlusJakartaSansFontFamily, FontWeight.Normal, 12, 16, 0.2),
    labelLarge = style(PlusJakartaSansFontFamily, FontWeight.SemiBold, 14, 20, 0.1),
    labelMedium = style(PlusJakartaSansFontFamily, FontWeight.SemiBold, 12, 16, 0.4),
    labelSmall = style(PlusJakartaSansFontFamily, FontWeight.SemiBold, 11, 16, 0.4),
    displayLargeEmphasized = style(SpaceGroteskFontFamily, FontWeight.ExtraBold, 57, 64, -0.25),
    displayMediumEmphasized = style(SpaceGroteskFontFamily, FontWeight.ExtraBold, 45, 52),
    displaySmallEmphasized = style(SpaceGroteskFontFamily, FontWeight.ExtraBold, 36, 44),
    headlineLargeEmphasized = style(SpaceGroteskFontFamily, FontWeight.ExtraBold, 32, 40, -0.3),
    headlineMediumEmphasized = style(SpaceGroteskFontFamily, FontWeight.ExtraBold, 28, 36, -0.2),
    headlineSmallEmphasized = style(SpaceGroteskFontFamily, FontWeight.Bold, 24, 32),
    titleLargeEmphasized = style(SpaceGroteskFontFamily, FontWeight.Bold, 22, 28),
    titleMediumEmphasized = style(PlusJakartaSansFontFamily, FontWeight.Bold, 16, 24, 0.1),
    titleSmallEmphasized = style(PlusJakartaSansFontFamily, FontWeight.Bold, 14, 20, 0.1),
    bodyLargeEmphasized = style(PlusJakartaSansFontFamily, FontWeight.Medium, 16, 24, 0.2),
    bodyMediumEmphasized = style(PlusJakartaSansFontFamily, FontWeight.Medium, 14, 20, 0.15),
    bodySmallEmphasized = style(PlusJakartaSansFontFamily, FontWeight.Medium, 12, 16, 0.2),
    labelLargeEmphasized = style(PlusJakartaSansFontFamily, FontWeight.Bold, 14, 20, 0.1),
    labelMediumEmphasized = style(PlusJakartaSansFontFamily, FontWeight.Bold, 12, 16, 0.4),
    labelSmallEmphasized = style(PlusJakartaSansFontFamily, FontWeight.Bold, 11, 16, 0.4)
)

/** Generational preset scaling (Senior +16%) applied to every role, emphasized ones included. */
fun scaledAllenaMenteTypography(scale: Float): Typography {
    if (scale == 1.0f) return AllenaMenteTypography
    fun TextStyle.scaled(): TextStyle = copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)
    val t = AllenaMenteTypography
    return Typography(
        displayLarge = t.displayLarge.scaled(), displayMedium = t.displayMedium.scaled(),
        displaySmall = t.displaySmall.scaled(), headlineLarge = t.headlineLarge.scaled(),
        headlineMedium = t.headlineMedium.scaled(), headlineSmall = t.headlineSmall.scaled(),
        titleLarge = t.titleLarge.scaled(), titleMedium = t.titleMedium.scaled(),
        titleSmall = t.titleSmall.scaled(), bodyLarge = t.bodyLarge.scaled(),
        bodyMedium = t.bodyMedium.scaled(), bodySmall = t.bodySmall.scaled(),
        labelLarge = t.labelLarge.scaled(), labelMedium = t.labelMedium.scaled(),
        labelSmall = t.labelSmall.scaled(),
        displayLargeEmphasized = t.displayLargeEmphasized.scaled(),
        displayMediumEmphasized = t.displayMediumEmphasized.scaled(),
        displaySmallEmphasized = t.displaySmallEmphasized.scaled(),
        headlineLargeEmphasized = t.headlineLargeEmphasized.scaled(),
        headlineMediumEmphasized = t.headlineMediumEmphasized.scaled(),
        headlineSmallEmphasized = t.headlineSmallEmphasized.scaled(),
        titleLargeEmphasized = t.titleLargeEmphasized.scaled(),
        titleMediumEmphasized = t.titleMediumEmphasized.scaled(),
        titleSmallEmphasized = t.titleSmallEmphasized.scaled(),
        bodyLargeEmphasized = t.bodyLargeEmphasized.scaled(),
        bodyMediumEmphasized = t.bodyMediumEmphasized.scaled(),
        bodySmallEmphasized = t.bodySmallEmphasized.scaled(),
        labelLargeEmphasized = t.labelLargeEmphasized.scaled(),
        labelMediumEmphasized = t.labelMediumEmphasized.scaled(),
        labelSmallEmphasized = t.labelSmallEmphasized.scaled()
    )
}
