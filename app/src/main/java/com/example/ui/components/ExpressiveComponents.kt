package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.example.data.model.CognitivePillar
import com.example.ui.theme.LocalPillarColors
import com.example.ui.theme.LocalReduceMotion

/**
 * A [Shape] that renders a [Morph] between two Material 3 Expressive [RoundedPolygon]s at the given
 * [progress] (0 = start shape, 1 = end shape). Polygons from [MaterialShapes] are normalised to a
 * unit square, so the outline is simply scaled to the layout size. Optional [rotation] (degrees)
 * spins the shape around its centre, the signature "morph + rotate" motion of M3 Expressive.
 */
class MorphShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotation: Float = 0f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        var first = true
        for (cubic in morph.asCubics(progress)) {
            if (first) {
                path.moveTo(cubic.anchor0X, cubic.anchor0Y)
                first = false
            }
            path.cubicTo(
                cubic.control0X, cubic.control0Y,
                cubic.control1X, cubic.control1Y,
                cubic.anchor1X, cubic.anchor1Y
            )
        }
        path.close()
        val matrix = Matrix()
        matrix.scale(size.width, size.height)
        if (rotation != 0f) {
            matrix.translate(0.5f, 0.5f)
            matrix.rotateZ(rotation)
            matrix.translate(-0.5f, -0.5f)
        }
        path.transform(matrix)
        return Outline.Generic(path)
    }
}

/** Signature expressive shape of each cognitive pillar (used for icons, badges, rings). */
fun pillarShape(pillar: CognitivePillar): RoundedPolygon = when (pillar) {
    CognitivePillar.LOGIC -> MaterialShapes.Cookie4Sided
    CognitivePillar.MEMORY -> MaterialShapes.Flower
    CognitivePillar.REFLEX -> MaterialShapes.SoftBurst
    CognitivePillar.EMPATHY -> MaterialShapes.Heart
}

@Composable
fun pillarColor(pillar: CognitivePillar): Color {
    val p = LocalPillarColors.current
    return when (pillar) {
        CognitivePillar.LOGIC -> p.logic
        CognitivePillar.MEMORY -> p.memory
        CognitivePillar.REFLEX -> p.reflex
        CognitivePillar.EMPATHY -> p.empathy
    }
}

/**
 * Icon on a container that morphs from [restShape] to [activeShape] when [active] changes (with a
 * twist that settles back upright), driven by the theme's expressive spatial spring. Also morphs while pressed when an
 * [interactionSource] is supplied.
 */
@Composable
fun MorphingIconContainer(
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    restShape: RoundedPolygon = MaterialShapes.Circle,
    activeShape: RoundedPolygon = MaterialShapes.Cookie9Sided,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    contentDescription: String? = null,
    interactionSource: MutableInteractionSource? = null
) {
    val pressed = interactionSource?.collectIsPressedAsState()?.value ?: false
    val target = if (active xor pressed) 1f else 0f
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "icon_morph"
    )
    val morph = remember(restShape, activeShape) { Morph(restShape, activeShape) }
    Box(
        modifier = modifier
            .size(size)
            // Rotation peaks mid-morph and returns to 0, so asymmetric end shapes (Heart) finish upright.
            .clip(MorphShape(morph, progress, rotation = 45f * kotlin.math.sin(Math.PI.toFloat() * progress)))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = contentColor, modifier = Modifier.size(iconSize))
    }
}

/**
 * Container that keeps cycling through a list of expressive shapes (morph + slow rotation).
 * Used for hero artwork and celebratory badges. Static when the user reduced motion.
 */
@Composable
fun ShapeShiftingContainer(
    shapes: List<RoundedPolygon>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primaryContainer,
    periodMs: Int = 2400,
    content: @Composable () -> Unit = {}
) {
    val reduceMotion = LocalReduceMotion.current
    val morphs = remember(shapes) {
        shapes.indices.map { i -> Morph(shapes[i], shapes[(i + 1) % shapes.size]) }
    }
    val transition = rememberInfiniteTransition(label = "shape_shift")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = shapes.size.toFloat(),
        animationSpec = infiniteRepeatable(tween(periodMs * shapes.size, easing = LinearEasing), RepeatMode.Restart),
        label = "shape_shift_t"
    )
    val phase = if (reduceMotion) 0f else t
    val index = phase.toInt().coerceIn(0, morphs.lastIndex)
    // Each segment: hold the shape, then morph quickly (expressive "pop" rather than linear blend).
    val local = (phase - index).coerceIn(0f, 1f)
    val morphProgress = ((local - 0.55f) / 0.45f).coerceIn(0f, 1f).let { x -> x * x * (3 - 2 * x) }
    Box(
        modifier = modifier
            .clip(MorphShape(morphs[index], morphProgress, rotation = if (reduceMotion) 0f else phase * 45f))
            .background(color),
        contentAlignment = Alignment.Center
    ) { content() }
}

/**
 * Pop-in morph: when [key] changes the container morphs from [from] into [to] with an overshooting
 * spring (used by the countdown and the result trophy).
 */
@Composable
fun MorphPop(
    key: Any,
    from: RoundedPolygon,
    to: RoundedPolygon,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primaryContainer,
    content: @Composable () -> Unit
) {
    val anim = remember(key) { Animatable(0f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(key) { anim.animateTo(1f, spec) }
    val morph = remember(from, to) { Morph(from, to) }
    val p = anim.value
    Box(
        modifier = modifier
            .graphicsLayer {
                val s = 0.6f + 0.4f * p
                scaleX = s
                scaleY = s
            }
            .clip(MorphShape(morph, p.coerceIn(0f, 1f), rotation = -60f * (1f - p)))
            .background(color),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** Full-area expressive loading state (M3E LoadingIndicator = morphing polygon sequence). */
@Composable
fun ExpressiveLoading(label: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LoadingIndicator(modifier = Modifier.size(72.dp))
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
