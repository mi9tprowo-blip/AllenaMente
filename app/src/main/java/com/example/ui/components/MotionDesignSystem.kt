package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalPillarColors
import com.example.ui.theme.LocalStyleTokens
import com.example.ui.theme.LocalReduceMotion
import androidx.compose.animation.scaleIn
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile spring-physics press squish inspired by Apple Design Award / Duolingo / Elevate apps.
 * Attach alongside a clickable/Card interactionSource for responsive physical depth.
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "tactile_press_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Staggered entrance animation (subtle slide-up + fade) that makes cards flow into view smoothly.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    stepDelayMs: Int = 45,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) {
        val wait = (index.coerceIn(0, 8) * stepDelayMs).toLong()
        if (wait > 0L) delay(wait)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
            slideInVertically(
                initialOffsetY = { (it * 0.12f).toInt().coerceIn(16, 56) },
                animationSpec = MaterialTheme.motionScheme.slowSpatialSpec()
            ) +
            scaleIn(initialScale = 0.94f, animationSpec = MaterialTheme.motionScheme.slowSpatialSpec())
    ) {
        content()
    }
}

/**
 * Smooth rolling numeric counter (like Oura / Apple Fitness / Duolingo XP counters).
 */
@Composable
fun AnimatedCounterText(
    targetValue: Int,
    suffix: String = "",
    prefix: String = "",
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight? = null,
    modifier: Modifier = Modifier
) {
    val animated by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "animated_counter"
    )
    Text(
        text = "$prefix$animated$suffix",
        style = style,
        color = color,
        fontWeight = fontWeight,
        modifier = modifier
    )
}

/**
 * Ultra-lightweight living ambient gradient aura backdrop (GPU-cheap radial glows drifting slowly).
 * Adapts automatically to Light & Dark themes and the user's selected color palette.
 */
@Composable
fun AmbientAuraBackdrop(
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val pillars = LocalPillarColors.current
    val isDark = LocalStyleTokens.current.isDark
    val reduceMotion = LocalReduceMotion.current

    val infiniteTransition = rememberInfiniteTransition(label = "ambient_aura")
    val animatedPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_phase"
    )
    // Decorative motion stops when the user disabled animations in system settings.
    val phase = if (reduceMotion) 0.8f else animatedPhase

    val alphaBoost = if (isDark) 0.14f else 0.09f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension.coerceAtLeast(1f)

        val orb1Center = Offset(
            x = w * (0.84f + 0.07f * cos(phase)),
            y = h * (0.12f + 0.04f * sin(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = alphaBoost), Color.Transparent),
                center = orb1Center,
                radius = minDim * 0.62f
            ),
            radius = minDim * 0.62f,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = w * (0.14f + 0.06f * sin(phase * 0.8f)),
            y = h * (0.48f + 0.05f * cos(phase * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = alphaBoost * 0.85f), Color.Transparent),
                center = orb2Center,
                radius = minDim * 0.52f
            ),
            radius = minDim * 0.52f,
            center = orb2Center
        )

        val orb3Center = Offset(
            x = w * (0.76f - 0.05f * cos(phase * 0.6f)),
            y = h * (0.86f + 0.04f * sin(phase * 0.6f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pillars.empathy.copy(alpha = alphaBoost * 0.75f), Color.Transparent),
                center = orb3Center,
                radius = minDim * 0.56f
            ),
            radius = minDim * 0.56f,
            center = orb3Center
        )
    }
}

/**
 * Primary CTA in Material 3 Expressive style: the container morphs from a full pill to a rounder
 * square while pressed ([ButtonDefaults.shapes]), scales with the theme's spatial spring and shows
 * an occasional light sheen. [shape] is kept for API compatibility and used as resting shape only
 * for the Neo-Brutalist style; no sheen when motion is reduced.
 */
@Composable
fun ShimmerPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val reduceMotion = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val brutal = LocalStyleTokens.current.theme == com.example.data.model.AppTheme.NEO_BRUTALIST
    val infiniteTransition = rememberInfiniteTransition(label = "cta_sheen")
    val sheenProgress by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 2.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cta_sheen_progress"
    )
    val shapes = if (brutal) {
        ButtonDefaults.shapes(shape = shape, pressedShape = RoundedCornerShape(4.dp))
    } else {
        ButtonDefaults.shapes()
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        shapes = shapes,
        interactionSource = interactionSource,
        contentPadding = contentPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.97f)
            .drawWithContent {
                drawContent()
                if (enabled && !reduceMotion && !pressed && sheenProgress in -0.3f..1.3f) {
                    val sheenWidth = size.width * 0.3f
                    val startX = sheenProgress * size.width
                    // Clip to the resting outline so the sheen never bleeds past the corners.
                    val radius = if (brutal) 16.dp.toPx() else size.height / 2f
                    val outline = Path().apply {
                        addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius)))
                    }
                    clipPath(outline) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent),
                                start = Offset(startX - sheenWidth, 0f),
                                end = Offset(startX + sheenWidth, size.height)
                            )
                        )
                    }
                }
            },
        content = content
    )
}
