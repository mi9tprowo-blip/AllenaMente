package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.CorePuzzleGenerators
import com.example.engine.RavenFill
import com.example.engine.RavenOption
import com.example.engine.RavenShape
import com.example.engine.SoundSynthEngine
import com.example.ui.theme.LocalPillarColors
import kotlinx.coroutines.delay

/**
 * Dispatcher routing every one of the 18 curated human-first games to its playable Compose board.
 */
@Composable
fun GameBoardDispatcher(
    gameId: String,
    level: Int,
    seed: Int,
    zenMode: Boolean,
    soundEnabled: Boolean,
    nightCalm: Boolean,
    onCompleted: (score: Int, accuracy: Int, avgReactionMs: Int) -> Unit
) {
    when (gameId) {
        "neural-circuit" -> NeuralCircuitBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "perspective-compass" -> PerspectiveCompassBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "social-empathy-lab" -> SocialEmpathyBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "tone-radar" -> ToneRadarBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "quick-math" -> QuickMathBoard(level, seed, soundEnabled, nightCalm, onCompleted = onCompleted)
        "verbal-compass" -> VerbalCompassBoard(level, seed, soundEnabled, nightCalm, onCompleted = onCompleted)
        "raven-matrix" -> RavenMatrixBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "abstract-sequences" -> SequenceBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "pattern-folding" -> PatternFoldingBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "subitizing" -> SubitizingBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "light-matrix" -> LightMatrixBoard(level, seed, zenMode, soundEnabled, nightCalm, onCompleted)
        "n-back" -> DualNBackBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "digit-span" -> DigitSpanBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "hippocampus-maze" -> MazeMemoryBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "impulse-inhibition" -> ImpulseInhibitionBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "dynamic-stroop" -> DynamicStroopBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "multi-tracking" -> MultiTrackingBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        "trail-making" -> TrailMakingBoard(level, seed, soundEnabled, nightCalm, onCompleted)
        else -> QuickMathBoard(level, seed, soundEnabled, nightCalm, onCompleted = onCompleted)
    }
}

/**
 * Readable, user-paced explanation banner shared across puzzle boards that teach a rule.
 * Replaces rushed 1–1.5s auto-advance delays so players can read the explanation at their own pace.
 */
@Composable
internal fun ExplanationFeedbackCard(
    text: String,
    isCorrect: Boolean,
    isLastRound: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillars = LocalPillarColors.current
    val accent = if (isCorrect) pillars.success else MaterialTheme.colorScheme.error
    val autoAdvance by com.example.engine.TrainingPreferencesStore.autoAdvance.collectAsState()
    LaunchedEffect(text, isCorrect, autoAdvance) {
        if (autoAdvance) {
            delay(2200L)
            onContinue()
        }
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = CircleShape, color = accent) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = if (isCorrect) "Corretto" else "Errato",
                        tint = com.example.ui.components.onAccent(accent),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isCorrect) "✓ Corretto" else "✗ Da rivedere",
                        style = MaterialTheme.typography.labelMedium,
                        color = com.example.ui.components.onAccent(accent),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onContinue,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(stringResource(if (isLastRound) R.string.game_feedback_finish else R.string.game_feedback_next))
            }
        }
    }
}

@Composable
private fun RavenMatrixBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val rounds = 4
    var idx by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var rtSum by remember { mutableLongStateOf(0L) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pickedOpt by remember { mutableStateOf<Int?>(null) }
    val round = remember(level, seed, idx) { CorePuzzleGenerators.generateRavenMatrix(level, seed + idx * 131) }

    val advance: () -> Unit = {
        if (idx + 1 >= rounds) {
            onDone(correct * 230 + 90, (correct * 100) / rounds, (rtSum / rounds).toInt())
        } else {
            idx++
            pickedOpt = null
            startMs = System.currentTimeMillis()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Matrice ${idx + 1}/$rounds — Trova il tassello mancante", style = MaterialTheme.typography.titleSmall, color = pillars.logic)
        Column(modifier = Modifier.fillMaxWidth(0.84f).aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0..2) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..2) {
                        val cell = round.grid[r * 3 + c]
                        val revealAnswer = cell == null && pickedOpt != null
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                revealAnswer -> pillars.success.copy(alpha = 0.18f)
                                cell == null -> pillars.logic.copy(alpha = 0.14f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                if (cell == null) 1.5.dp else 1.dp,
                                when {
                                    revealAnswer -> pillars.success
                                    cell == null -> pillars.logic
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.weight(1f).fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when {
                                    cell != null -> RavenGlyph(cell, pillars.logic)
                                    revealAnswer -> RavenGlyph(round.options[round.correctIndex], pillars.success)
                                    else -> Text("?", style = MaterialTheme.typography.headlineMedium, color = pillars.logic)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pickedOpt != null) {
            val isOk = pickedOpt == round.correctIndex
            ExplanationFeedbackCard(
                text = (if (isOk) "✓ Esatto! " else "✗ Regola: ") + round.ruleLabelIt,
                isCorrect = isOk,
                isLastRound = idx + 1 >= rounds,
                onContinue = advance
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            round.options.forEachIndexed { optIdx, opt ->
                val revealed = pickedOpt != null
                val isCorrect = optIdx == round.correctIndex
                val isSelected = pickedOpt == optIdx
                val borderColor = when {
                    revealed && isCorrect -> pillars.success
                    revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                }
                val bgColor = when {
                    revealed && isCorrect -> pillars.success.copy(alpha = 0.16f)
                    revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.surface
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    border = BorderStroke(if (revealed && (isCorrect || isSelected)) 2.dp else 1.5.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(72.dp)
                        .clickable(enabled = pickedOpt == null) {
                            rtSum += (System.currentTimeMillis() - startMs).coerceIn(250L, 15000L)
                            pickedOpt = optIdx
                            if (optIdx == round.correctIndex) {
                                correct++
                                SoundSynthEngine.playCorrect(sound, night)
                            } else {
                                SoundSynthEngine.playError(sound, night)
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        RavenGlyph(opt, if (revealed && isCorrect) pillars.success else MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun RavenGlyph(opt: RavenOption, accent: Color) {
    Canvas(modifier = Modifier.size(54.dp)) {
        val w = size.width
        val h = size.height
        val positions: List<Pair<Offset, Float>> = when (opt.count) {
            1 -> listOf(Offset(w / 2f, h / 2f) to (size.minDimension * 0.34f))
            2 -> listOf(
                Offset(w * 0.30f, h / 2f) to (size.minDimension * 0.21f),
                Offset(w * 0.70f, h / 2f) to (size.minDimension * 0.21f)
            )
            else -> listOf(
                Offset(w * 0.50f, h * 0.27f) to (size.minDimension * 0.18f),
                Offset(w * 0.27f, h * 0.71f) to (size.minDimension * 0.18f),
                Offset(w * 0.73f, h * 0.71f) to (size.minDimension * 0.18f)
            )
        }
        positions.forEach { (center, radius) ->
            drawDirectionalRavenShape(opt.shape, opt.fill, center, radius, opt.rotationDeg, accent)
        }
    }
}

private fun DrawScope.drawDirectionalRavenShape(
    shape: RavenShape,
    fill: RavenFill,
    center: Offset,
    r: Float,
    rotationDeg: Float,
    accent: Color
) {
    val cx = center.x
    val cy = center.y
    val stroke = Stroke(width = (r * 0.20f).coerceIn(2.2f, 5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    rotate(rotationDeg, pivot = center) {
        val path = when (shape) {
            RavenShape.ARROW -> Path().apply {
                // Crisp upward arrow (100% asymmetric under 90° rotations)
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.85f, cy - r * 0.05f)
                lineTo(cx + r * 0.34f, cy - r * 0.05f)
                lineTo(cx + r * 0.34f, cy + r * 0.92f)
                lineTo(cx - r * 0.34f, cy + r * 0.92f)
                lineTo(cx - r * 0.34f, cy - r * 0.05f)
                lineTo(cx - r * 0.85f, cy - r * 0.05f)
                close()
            }
            RavenShape.TRIANGLE -> Path().apply {
                // Tall acute isosceles pointer triangle
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.86f, cy + r * 0.82f)
                lineTo(cx - r * 0.86f, cy + r * 0.82f)
                close()
            }
            RavenShape.FLAG -> Path().apply {
                // Asymmetric L-flag pointing right & up
                moveTo(cx - r * 0.65f, cy - r * 0.92f)
                lineTo(cx + r * 0.85f, cy - r * 0.38f)
                lineTo(cx - r * 0.22f, cy + r * 0.18f)
                lineTo(cx - r * 0.22f, cy + r * 0.92f)
                lineTo(cx - r * 0.65f, cy + r * 0.92f)
                close()
            }
            RavenShape.SEMICIRCLE -> Path().apply {
                // Half-moon dome facing up (unmistakably directional)
                arcTo(
                    rect = androidx.compose.ui.geometry.Rect(cx - r, cy - r * 0.65f, cx + r, cy + r * 1.35f),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = true
                )
                close()
            }
        }
        when (fill) {
            RavenFill.SOLID -> drawPath(path, accent)
            RavenFill.OUTLINE -> drawPath(path, accent, style = stroke)
            RavenFill.DOUBLE_DOT -> {
                drawPath(path, accent.copy(alpha = 0.24f))
                drawPath(path, accent, style = stroke)
                drawCircle(accent, radius = (r * 0.22f).coerceAtLeast(2.5f), center = Offset(cx, cy + r * 0.12f))
            }
        }
    }
}

@Composable
private fun SequenceBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val rounds = 6
    var idx by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var rtSum by remember { mutableLongStateOf(0L) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pickedIdx by remember { mutableStateOf<Int?>(null) }
    val round = remember(level, seed, idx) { CorePuzzleGenerators.generateSequence(level, seed + idx * 313) }

    val advance: () -> Unit = {
        if (idx + 1 >= rounds) {
            onDone(correct * 170 + 80, (correct * 100) / rounds, (rtSum / rounds).toInt())
        } else {
            idx++
            pickedIdx = null
            startMs = System.currentTimeMillis()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Sequenza ${idx + 1}/$rounds", style = MaterialTheme.typography.titleSmall, color = pillars.logic)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            round.items.forEach { n ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.weight(1f)) {
                    Text(n, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 18.dp))
                }
            }
            val revealedAnswer = if (pickedIdx != null) round.options[round.correctIndex] else "?"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = (if (pickedIdx != null) pillars.success else pillars.logic).copy(alpha = 0.22f),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    revealedAnswer,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (pickedIdx != null) pillars.success else pillars.logic,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            }
        }

        if (pickedIdx != null) {
            val isOk = pickedIdx == round.correctIndex
            ExplanationFeedbackCard(
                text = (if (isOk) "✓ Esatto! " else "✗ Regola: ") + round.hintIt,
                isCorrect = isOk,
                isLastRound = idx + 1 >= rounds,
                onContinue = advance
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            round.options.forEachIndexed { oIdx, opt ->
                val revealed = pickedIdx != null
                val isCorrect = oIdx == round.correctIndex
                val isSelected = pickedIdx == oIdx
                Button(
                    onClick = {
                        if (pickedIdx == null) {
                            rtSum += (System.currentTimeMillis() - startMs).coerceIn(250L, 12000L)
                            pickedIdx = oIdx
                            if (oIdx == round.correctIndex) {
                                correct++
                                SoundSynthEngine.playCorrect(sound, night)
                            } else {
                                SoundSynthEngine.playError(sound, night)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            revealed && isCorrect -> pillars.success
                            revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        }
                    ),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) { Text(opt, style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

@Composable
private fun PatternFoldingBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val rounds = 5
    var idx by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var rtSum by remember { mutableLongStateOf(0L) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pickedOpt by remember { mutableStateOf<String?>(null) }
    val round = remember(level, seed, idx) { CorePuzzleGenerators.generatePatternFolding(level, seed + idx * 419) }

    val advance: () -> Unit = {
        if (idx + 1 >= rounds) {
            onDone(correct * 200 + 80, (correct * 100) / rounds, (rtSum / rounds).toInt())
        } else {
            idx++
            pickedOpt = null
            startMs = System.currentTimeMillis()
        }
    }

    val tileMap = remember(round) { round.tiles.associateBy { it.row to it.col } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Turno ${idx + 1}/$rounds • ${round.netNameIt}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Chiudendo il cubo, quale faccia è OPPOSTA a ${round.askFace}?",
            style = MaterialTheme.typography.titleMedium,
            color = pillars.logic,
            textAlign = TextAlign.Center
        )

        // Dynamic rotated 2D cube net grid (5 distinct hexomino nets x 4 rotations!)
        val cellSize = if (maxOf(round.rows, round.cols) >= 4) 50.dp else 56.dp
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0 until round.rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (c in 0 until round.cols) {
                        val tile = tileMap[r to c]
                        if (tile != null) {
                            val isAsk = tile.symbol == round.askFace
                            val isRevealOpp = pickedOpt != null && tile.symbol == round.correctOpposite
                            CubeNetCell(
                                symbol = tile.symbol,
                                highlighted = isAsk,
                                revealedOpposite = isRevealOpp,
                                accent = pillars.logic,
                                successColor = pillars.success,
                                sizeDp = cellSize
                            )
                        } else {
                            Spacer(modifier = Modifier.size(cellSize))
                        }
                    }
                }
            }
        }

        if (pickedOpt != null) {
            val ok = pickedOpt == round.correctOpposite
            ExplanationFeedbackCard(
                text = if (ok) "✓ Esatto! La faccia opposta a ${round.askFace} è ${round.correctOpposite}."
                else "✗ La faccia opposta a ${round.askFace} è ${round.correctOpposite} (evidenziata in verde).",
                isCorrect = ok,
                isLastRound = idx + 1 >= rounds,
                onContinue = advance
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            round.options.forEach { opt ->
                val revealed = pickedOpt != null
                val isCorrect = opt == round.correctOpposite
                val isSelected = opt == pickedOpt
                Button(
                    onClick = {
                        if (pickedOpt == null) {
                            rtSum += (System.currentTimeMillis() - startMs).coerceIn(250L, 14000L)
                            pickedOpt = opt
                            if (opt == round.correctOpposite) {
                                correct++
                                SoundSynthEngine.playCorrect(sound, night)
                            } else {
                                SoundSynthEngine.playError(sound, night)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            revealed && isCorrect -> pillars.success
                            revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        }
                    ),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) { Text(opt, style = MaterialTheme.typography.headlineSmall) }
            }
        }
    }
}

@Composable
private fun CubeNetCell(
    symbol: String,
    highlighted: Boolean,
    revealedOpposite: Boolean,
    accent: Color,
    successColor: Color,
    sizeDp: androidx.compose.ui.unit.Dp
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            revealedOpposite -> successColor.copy(alpha = 0.28f)
            highlighted -> accent.copy(alpha = 0.24f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (highlighted || revealedOpposite) 2.dp else 1.dp,
            color = when {
                revealedOpposite -> successColor
                highlighted -> accent
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.size(sizeDp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.titleLarge,
                color = when {
                    revealedOpposite -> successColor
                    highlighted -> accent
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun SubitizingBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val rounds = 6
    var idx by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var rtSum by remember { mutableLongStateOf(0L) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var visible by remember { mutableStateOf(true) }
    var pickedOpt by remember { mutableStateOf<Int?>(null) }
    val round = remember(level, seed, idx) { CorePuzzleGenerators.generateSubitizing(level, seed + idx * 601) }

    LaunchedEffect(idx) {
        visible = true
        pickedOpt = null
        startMs = System.currentTimeMillis()
        delay((1150L - level * 6L).coerceIn(550L, 1150L))
        if (pickedOpt == null) visible = false
    }

    LaunchedEffect(pickedOpt) {
        if (pickedOpt != null) {
            visible = true
            delay(700)
            if (idx + 1 >= rounds) onDone(correct * 170 + 70, (correct * 100) / rounds, (rtSum / rounds).toInt())
            else idx++
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Colpo d'Occhio ${idx + 1}/$rounds — Quanti punti erano?", style = MaterialTheme.typography.titleSmall, color = pillars.logic)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (visible) {
                Canvas(Modifier.fillMaxSize()) {
                    round.dots.forEach { (fx, fy) ->
                        drawCircle(pillars.logic, radius = 12.dp.toPx(), center = Offset(size.width * fx, size.height * fy))
                    }
                }
            } else {
                Text("Quanti punti hai visto?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            round.options.forEach { opt ->
                val revealed = pickedOpt != null
                Button(
                    onClick = {
                        if (pickedOpt == null) {
                            rtSum += (System.currentTimeMillis() - startMs).coerceIn(200L, 8000L)
                            pickedOpt = opt
                            if (opt == round.count) { correct++; SoundSynthEngine.playCorrect(sound, night) }
                            else SoundSynthEngine.playError(sound, night)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            revealed && opt == round.count -> pillars.success
                            revealed && opt == pickedOpt -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        }
                    ),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) { Text("$opt", style = MaterialTheme.typography.titleLarge) }
            }
        }
    }
}

@Composable
private fun LightMatrixBoard(level: Int, seed: Int, zenMode: Boolean, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val rounds = 3
    var idx by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var totalTargets by remember { mutableIntStateOf(0) }
    var showing by remember { mutableStateOf(true) }
    var revealing by remember { mutableStateOf(false) }
    var tapped by remember { mutableStateOf(setOf<Int>()) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val round = remember(level, seed, idx) { CorePuzzleGenerators.generateLightMatrix(level, seed + idx * 719, zenMode) }

    LaunchedEffect(idx) {
        showing = true
        revealing = false
        tapped = emptySet()
        delay(round.previewMs)
        showing = false
        startMs = System.currentTimeMillis()
    }

    LaunchedEffect(revealing) {
        if (revealing) {
            delay(750)
            if (idx + 1 >= rounds) {
                val acc = ((hits * 100) / totalTargets.coerceAtLeast(1)).coerceIn(0, 100)
                onDone(acc * 9 + 100, acc, (System.currentTimeMillis() - startMs).toInt().coerceIn(300, 5000))
            } else {
                idx++
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = when {
                showing -> "Memorizza la costellazione (${idx + 1}/$rounds)…"
                revealing -> "Verifica schema…"
                else -> "Tocca le ${round.litCells.size} celle illuminate (${tapped.size}/${round.litCells.size})"
            },
            style = MaterialTheme.typography.titleSmall,
            color = pillars.memory
        )
        Column(Modifier.fillMaxWidth(0.88f).aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until round.gridSize) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until round.gridSize) {
                        val cellIdx = r * round.gridSize + c
                        val isTarget = cellIdx in round.litCells
                        val isTapped = cellIdx in tapped
                        val cellColor = when {
                            showing && isTarget -> pillars.memory
                            revealing && isTarget && isTapped -> pillars.success
                            revealing && !isTarget && isTapped -> MaterialTheme.colorScheme.error
                            revealing && isTarget && !isTapped -> pillars.memory.copy(alpha = 0.45f)
                            !showing && isTapped -> pillars.memory
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(cellColor)
                                .clickable(enabled = !showing && !revealing && !isTapped) {
                                    SoundSynthEngine.playTap(sound, night)
                                    val next = tapped + cellIdx
                                    tapped = next
                                    if (next.size >= round.litCells.size) {
                                        val m = next.intersect(round.litCells).size
                                        hits += m
                                        totalTargets += round.litCells.size
                                        if (m == round.litCells.size) SoundSynthEngine.playCorrect(sound, night)
                                        else SoundSynthEngine.playError(sound, night)
                                        revealing = true
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitSpanBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val rounds = 3
    var idx by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var showing by remember { mutableStateOf(true) }
    var feedbackOk by remember { mutableStateOf<Boolean?>(null) }
    var entered by remember { mutableStateOf("") }
    val round = remember(level, seed, idx) { CorePuzzleGenerators.generateDigitSpan(level, seed + idx * 887) }
    val expected = if (round.reverseOrder) round.digits.reversed().joinToString("") else round.digits.joinToString("")

    LaunchedEffect(idx) {
        showing = true
        feedbackOk = null
        entered = ""
        delay((1800L + round.digits.size * 240L).coerceAtMost(3600L))
        showing = false
    }

    LaunchedEffect(feedbackOk) {
        if (feedbackOk != null) {
            delay(850)
            if (idx + 1 >= rounds) onDone(correct * 300 + 90, (correct * 100) / rounds, 850)
            else idx++
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (round.reverseOrder) "Eco Inverso (${idx + 1}/$rounds): inserisci AL CONTRARIO" else "Eco Diretto (${idx + 1}/$rounds): ripeti in ordine",
            style = MaterialTheme.typography.titleSmall,
            color = pillars.memory
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = when (feedbackOk) {
                true -> pillars.success.copy(alpha = 0.18f)
                false -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                null -> MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = when {
                    showing -> round.digits.joinToString("  ")
                    feedbackOk == false -> "Corretta: ${expected.toList().joinToString(" ")}"
                    else -> entered.ifEmpty { "• ".repeat(round.digits.size).trim() }
                },
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 20.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { d ->
                        Button(
                            onClick = {
                                if (!showing && feedbackOk == null && entered.length < expected.length) {
                                    SoundSynthEngine.playTap(sound, night)
                                    val next = entered + d
                                    entered = next
                                    if (next.length == expected.length) {
                                        val isOk = next == expected
                                        feedbackOk = isOk
                                        if (isOk) { correct++; SoundSynthEngine.playCorrect(sound, night) }
                                        else SoundSynthEngine.playError(sound, night)
                                    }
                                }
                            },
                            enabled = !showing && feedbackOk == null,
                            modifier = Modifier.weight(1f).height(52.dp)
                        ) { Text("$d", style = MaterialTheme.typography.titleLarge) }
                    }
                }
            }
            if (!showing && feedbackOk == null && entered.isNotEmpty()) {
                OutlinedButton(
                    onClick = { entered = entered.dropLast(1) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Cancella ultima cifra (⌫)") }
            }
        }
    }
}

@Composable
private fun MazeMemoryBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val totalRounds = 3
    var roundIdx by remember { mutableIntStateOf(0) }
    var totalSteps by remember { mutableIntStateOf(0) }
    var totalMistakes by remember { mutableIntStateOf(0) }
    val round = remember(level, seed, roundIdx) {
        CorePuzzleGenerators.generateMazePath(level + roundIdx * 2, seed + roundIdx * 617)
    }
    var showing by remember { mutableStateOf(true) }
    var step by remember { mutableIntStateOf(0) }

    LaunchedEffect(roundIdx, round) {
        showing = true
        step = 0
        delay((2000L + round.path.size * 180L).coerceAtMost(3400L))
        showing = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (showing) "Percorso ${roundIdx + 1}/$totalRounds — Memorizza (1 → ${round.path.size})"
            else "Percorso ${roundIdx + 1}/$totalRounds — Tocca la tappa ${step + 1}/${round.path.size}",
            style = MaterialTheme.typography.titleSmall,
            color = pillars.memory
        )
        Column(Modifier.fillMaxWidth(0.88f).aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until round.gridSize) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until round.gridSize) {
                        val idx = r * round.gridSize + c
                        val pathPos = round.path.indexOf(idx)
                        val revealed = (showing && pathPos >= 0) || (!showing && pathPos in 0 until step)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        !showing && pathPos in 0 until step -> pillars.success
                                        revealed -> pillars.memory
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .clickable(enabled = !showing) {
                                    if (idx == round.path[step]) {
                                        SoundSynthEngine.playTap(sound, night)
                                        val next = step + 1
                                        step = next
                                        if (next >= round.path.size) {
                                            SoundSynthEngine.playCorrect(sound, night)
                                            totalSteps += round.path.size
                                            if (roundIdx + 1 >= totalRounds) {
                                                val acc = (100 - (totalMistakes * 100) / (totalSteps + totalMistakes).coerceAtLeast(1)).coerceIn(30, 100)
                                                onDone(acc * 9 + 90, acc, 740)
                                            } else {
                                                roundIdx++
                                            }
                                        }
                                    } else {
                                        totalMistakes++
                                        SoundSynthEngine.playError(sound, night)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (revealed) {
                                Text(
                                    "${pathPos + 1}",
                                    color = com.example.ui.components.onAccent(pillars.memory),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
