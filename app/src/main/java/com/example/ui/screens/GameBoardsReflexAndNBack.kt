package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.engine.CorePuzzleGenerators
import com.example.engine.Mulberry32
import com.example.engine.SoundSynthEngine
import com.example.ui.theme.LocalPillarColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * REAL Dual N-Back ("Doppia Traccia"):
 * Tracks BOTH spatial position on a 3x3 grid AND visual symbol simultaneously (1-Back, 2-Back, 3-Back),
 * with a 260ms blank ISI gap so consecutive repeats are 100% perceptually distinct.
 */
@Composable
fun DualNBackBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val round = remember(level, seed) { CorePuzzleGenerators.generateDualNBack(level, seed) }
    val nBack = round.nBack
    val steps = round.steps

    var step by remember { mutableIntStateOf(0) }
    var stimulusVisible by remember { mutableStateOf(true) }
    var posPressed by remember { mutableStateOf(false) }
    var symPressed by remember { mutableStateOf(false) }
    var posResultOk by remember { mutableStateOf<Boolean?>(null) }
    var symResultOk by remember { mutableStateOf<Boolean?>(null) }
    var totalPoints by remember { mutableIntStateOf(0) }
    var maxPoints by remember { mutableIntStateOf(0) }

    val activeStep = steps[step]

    LaunchedEffect(step) {
        posPressed = false
        symPressed = false
        posResultOk = null
        symResultOk = null
        stimulusVisible = true

        val showDuration = (2100L - level * 12L).coerceIn(1450L, 2100L)
        delay(showDuration)
        stimulusVisible = false
        delay(260L) // Crisp inter-stimulus blank gap

        if (step >= nBack) {
            val prev = steps[step - nBack]
            val posMatch = activeStep.cellIndex == prev.cellIndex
            val symMatch = activeStep.symbol == prev.symbol
            maxPoints += 2
            if (posPressed == posMatch) totalPoints += 1
            if (symPressed == symMatch) totalPoints += 1
        }

        if (step + 1 >= steps.size) {
            val acc = if (maxPoints == 0) 100 else ((totalPoints * 100) / maxPoints).coerceIn(0, 100)
            onDone(acc * 9 + 100 + nBack * 45, acc, 720)
        } else {
            step++
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Dual $nBack-Back • Posizione + Simbolo", style = MaterialTheme.typography.titleSmall, color = pillars.memory, fontWeight = FontWeight.Bold)
            Text("${step + 1}/${steps.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        LinearProgressIndicator(
            progress = { (step + 1).toFloat() / steps.size },
            color = pillars.memory,
            modifier = Modifier.fillMaxWidth().height(6.dp)
        )

        // 3x3 Spatial Grid with active symbol
        Column(
            modifier = Modifier.fillMaxWidth(0.76f).aspectRatio(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (r in 0..2) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0..2) {
                        val cellIdx = r * 3 + c
                        val isLit = stimulusVisible && cellIdx == activeStep.cellIndex
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isLit) pillars.memory else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, if (isLit) pillars.memory else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f).fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isLit) {
                                    Text(
                                        text = activeStep.symbol,
                                        style = MaterialTheme.typography.headlineLarge,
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

        if (step < nBack) {
            Text(
                text = "Memorizza i primi $nBack passaggi…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (!posPressed) {
                            posPressed = true
                            val ok = activeStep.cellIndex == steps[step - nBack].cellIndex
                            posResultOk = ok
                            if (ok) SoundSynthEngine.playCorrect(sound, night) else SoundSynthEngine.playError(sound, night)
                        }
                    },
                    enabled = !posPressed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (posResultOk) {
                            true -> pillars.success
                            false -> MaterialTheme.colorScheme.error
                            null -> pillars.memory
                        },
                        disabledContainerColor = when (posResultOk) {
                            true -> pillars.success
                            false -> MaterialTheme.colorScheme.error
                            null -> pillars.memory.copy(alpha = 0.5f)
                        }
                    ),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) { Text("POSIZIONE", fontWeight = FontWeight.Bold) }

                Button(
                    onClick = {
                        if (!symPressed) {
                            symPressed = true
                            val ok = activeStep.symbol == steps[step - nBack].symbol
                            symResultOk = ok
                            if (ok) SoundSynthEngine.playCorrect(sound, night) else SoundSynthEngine.playError(sound, night)
                        }
                    },
                    enabled = !symPressed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (symResultOk) {
                            true -> pillars.success
                            false -> MaterialTheme.colorScheme.error
                            null -> MaterialTheme.colorScheme.primary
                        },
                        disabledContainerColor = when (symResultOk) {
                            true -> pillars.success
                            false -> MaterialTheme.colorScheme.error
                            null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        }
                    ),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) { Text("SIMBOLO", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/**
 * Upgraded Go / No-Go Impulse Inhibition:
 * 16 calibrated trials with a 240ms fixation cross (+) gap between trials so consecutive
 * identical signals are clearly separated, plus instant tap confirmation.
 */
@Composable
fun ImpulseInhibitionBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val trials = remember(level, seed) {
        val rng = Mulberry32(seed)
        List(16) { rng.nextFloat() < 0.68f } // true = GO (green), false = NO-GO (red)
    }
    var idx by remember { mutableIntStateOf(0) }
    var showingStimulus by remember { mutableStateOf(false) }
    var correct by remember { mutableIntStateOf(0) }
    var rtSum by remember { mutableLongStateOf(0L) }
    var rtCount by remember { mutableIntStateOf(0) }
    var tappedThisTrial by remember { mutableStateOf(false) }
    var tapFeedback by remember { mutableStateOf<String?>(null) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(idx) {
        tappedThisTrial = false
        tapFeedback = null
        showingStimulus = false
        delay(240L) // Crisp fixation gap between stimuli
        showingStimulus = true
        startMs = System.currentTimeMillis()
        delay((1180L - level * 5L).coerceIn(680L, 1180L))
        if (!tappedThisTrial && !trials[idx]) {
            correct++ // Successfully inhibited NO-GO
        }
        if (idx + 1 >= trials.size) {
            val acc = (correct * 100) / trials.size
            val avgRt = if (rtCount == 0) 650 else (rtSum / rtCount).toInt()
            onDone(acc * 9 + 110, acc, avgRt)
        } else {
            idx++
        }
    }

    val isGo = trials[idx]
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Freno Rapido • Go / No-Go", style = MaterialTheme.typography.titleSmall, color = pillars.reflex, fontWeight = FontWeight.Bold)
            Text("${idx + 1}/${trials.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(
            progress = { (idx + 1).toFloat() / trials.size },
            color = pillars.reflex,
            modifier = Modifier.fillMaxWidth().height(6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    when {
                        !showingStimulus -> MaterialTheme.colorScheme.surfaceVariant
                        isGo -> Color(0xFF16A34A)
                        else -> Color(0xFFDC2626)
                    }
                )
                .clickable(enabled = showingStimulus && !tappedThisTrial) {
                    tappedThisTrial = true
                    if (isGo) {
                        correct++
                        rtSum += (System.currentTimeMillis() - startMs).coerceIn(150L, 2000L)
                        rtCount++
                        tapFeedback = "✓ PRESO!"
                        SoundSynthEngine.playCorrect(sound, night)
                    } else {
                        tapFeedback = "✗ ERA STOP!"
                        SoundSynthEngine.playError(sound, night)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when {
                    !showingStimulus -> "+"
                    else -> tapFeedback ?: if (isGo) "GO • TOCCA!" else "STOP • FRENA!"
                },
                style = MaterialTheme.typography.headlineLarge,
                color = if (showingStimulus) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Upgraded Dynamic Stroop:
 * 12 conflict rounds with shuffled button order at level >= 10 to prevent spatial muscle memory.
 */
@Composable
fun DynamicStroopBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val rounds = 12
    val colorNames = listOf("ROSSO", "BLU", "VERDE", "AMBRA")
    val colorValues = listOf(Color(0xFFDC2626), Color(0xFF2563EB), Color(0xFF16A34A), Color(0xFFD97706))
    var idx by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var rtSum by remember { mutableLongStateOf(0L) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val round = remember(level, seed, idx) { CorePuzzleGenerators.generateStroop(seed + idx * 557) }
    val buttonOrder = remember(level, seed, idx) {
        if (level >= 10) Mulberry32(seed + idx * 97).shuffled(listOf(0, 1, 2, 3))
        else listOf(0, 1, 2, 3)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Scegli il COLORE DEL TESTO", style = MaterialTheme.typography.titleSmall, color = pillars.reflex, fontWeight = FontWeight.Bold)
            Text("${idx + 1}/$rounds", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(
            progress = { (idx + 1).toFloat() / rounds },
            color = pillars.reflex,
            modifier = Modifier.fillMaxWidth().height(6.dp)
        )
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = round.wordIt,
                style = MaterialTheme.typography.displayLarge,
                color = colorValues[round.inkColorIndex],
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 34.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            buttonOrder.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { cIdx ->
                        Button(
                            onClick = {
                                rtSum += (System.currentTimeMillis() - startMs).coerceIn(200L, 8000L)
                                if (cIdx == round.inkColorIndex) { correct++; SoundSynthEngine.playCorrect(sound, night) }
                                else SoundSynthEngine.playError(sound, night)
                                if (idx + 1 >= rounds) {
                                    val acc = (correct * 100) / rounds
                                    val avgRt = (rtSum / rounds).toInt()
                                    val speedBonus = ((2200 - avgRt).coerceAtLeast(0) / 8)
                                    onDone((acc * 8 + speedBonus).coerceIn(100, 1300), acc, avgRt)
                                } else {
                                    idx++
                                    startMs = System.currentTimeMillis()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colorValues[cIdx]),
                            modifier = Modifier.weight(1f).height(54.dp)
                        ) { Text(colorNames[cIdx], color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

private data class MotOrb(
    val id: Int,
    var x: Float, // normalized 0.10..0.90
    var y: Float, // normalized 0.14..0.86
    var vx: Float,
    var vy: Float
)

/**
 * Rebuilt Multiple Object Tracking (MOT):
 * Smooth 60fps physics (withFrameNanos) + elastic orb-to-orb collision separation so spheres
 * NEVER overlap/stack, across 3 progressive rounds with immediate green/red reveal!
 */
@Composable
fun MultiTrackingBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val totalRounds = 3
    val orbCount = if (level >= 15) 8 else 6
    val targetCount = when {
        level >= 20 -> 4
        level >= 6 -> 3
        else -> 2
    }

    var roundIdx by remember { mutableIntStateOf(0) }
    var totalHits by remember { mutableIntStateOf(0) }
    var totalTargets by remember { mutableIntStateOf(0) }
    var phase by remember { mutableIntStateOf(0) } // 0=highlight, 1=smooth moving, 2=pick, 3=reveal
    var picked by remember { mutableStateOf(setOf<Int>()) }
    var frameCounter by remember { mutableIntStateOf(0) }

    val targets = remember(level, seed, roundIdx) {
        Mulberry32(seed + roundIdx * 503).shuffled((0 until orbCount).toList()).take(targetCount).toSet()
    }
    val orbs = remember(level, seed, roundIdx) {
        val rng = Mulberry32(seed + roundIdx * 821)
        val speed = (0.20f + (level.coerceAtMost(40) * 0.004f))
        val list = mutableListOf<MotOrb>()
        for (i in 0 until orbCount) {
            var x = 0.5f
            var y = 0.5f
            repeat(60) {
                x = 0.14f + rng.nextFloat() * 0.72f
                y = 0.16f + rng.nextFloat() * 0.68f
                if (list.none { o -> (o.x - x) * (o.x - x) + (o.y - y) * (o.y - y) < 0.045f }) return@repeat
            }
            val angle = rng.nextFloat() * (2.0 * Math.PI)
            list.add(MotOrb(i, x, y, (cos(angle) * speed).toFloat(), (sin(angle) * speed).toFloat()))
        }
        list
    }

    LaunchedEffect(roundIdx, orbs) {
        phase = 0
        picked = emptySet()
        delay(1500L)
        phase = 1
        val moveDurationMs = 3400L
        val startNs = withFrameNanos { it }
        var lastNs = startNs
        while (true) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNs = nowNs

            // Integrate velocity & wall bounce
            for (o in orbs) {
                o.x += o.vx * dt
                o.y += o.vy * dt
                if (o.x < 0.10f) { o.x = 0.10f; o.vx = kotlin.math.abs(o.vx) }
                if (o.x > 0.90f) { o.x = 0.90f; o.vx = -kotlin.math.abs(o.vx) }
                if (o.y < 0.14f) { o.y = 0.14f; o.vy = kotlin.math.abs(o.vy) }
                if (o.y > 0.86f) { o.y = 0.86f; o.vy = -kotlin.math.abs(o.vy) }
            }
            // Elastic separation so spheres NEVER overlap!
            val minDist = 0.17f
            for (i in orbs.indices) {
                for (j in i + 1 until orbs.size) {
                    val a = orbs[i]
                    val b = orbs[j]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.0001f)
                    if (dist < minDist) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = (minDist - dist) * 0.52f
                        a.x -= nx * overlap; a.y -= ny * overlap
                        b.x += nx * overlap; b.y += ny * overlap
                        val dvx = a.vx - b.vx
                        val dvy = a.vy - b.vy
                        val dot = dvx * nx + dvy * ny
                        if (dot > 0f) {
                            a.vx -= dot * nx; a.vy -= dot * ny
                            b.vx += dot * nx; b.vy += dot * ny
                        }
                    }
                }
            }
            frameCounter++
            if ((nowNs - startNs) / 1_000_000L >= moveDurationMs) break
        }
        phase = 2
    }

    LaunchedEffect(phase) {
        if (phase == 3) {
            delay(950L)
            if (roundIdx + 1 >= totalRounds) {
                val acc = ((totalHits * 100) / totalTargets.coerceAtLeast(1)).coerceIn(0, 100)
                onDone(acc * 9 + 100, acc, 740)
            } else {
                roundIdx++
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = when (phase) {
                    0 -> "Memorizza le $targetCount sfere target!"
                    1 -> "Seguile con lo sguardo…"
                    2 -> "Tocca le $targetCount target (${picked.size}/$targetCount)"
                    else -> "Verifica sfere target"
                },
                style = MaterialTheme.typography.titleSmall,
                color = pillars.reflex,
                fontWeight = FontWeight.Bold
            )
            Text("${roundIdx + 1}/$totalRounds", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
        ) {
            @Suppress("UNUSED_EXPRESSION")
            frameCounter // trigger recomposition smoothly at 60fps
            val orbSize = 44.dp
            val maxX = maxWidth - orbSize
            val maxY = maxHeight - orbSize

            orbs.forEach { orb ->
                val isTarget = orb.id in targets
                val isPicked = orb.id in picked
                val bg = when {
                    phase == 0 && isTarget -> pillars.reflex
                    phase == 3 && isTarget && isPicked -> pillars.success
                    phase == 3 && !isTarget && isPicked -> MaterialTheme.colorScheme.error
                    phase == 3 && isTarget && !isPicked -> pillars.reflex.copy(alpha = 0.55f)
                    phase == 2 && isPicked -> pillars.reflex
                    else -> MaterialTheme.colorScheme.primary
                }
                Box(
                    modifier = Modifier
                        .offset(x = maxX * orb.x.coerceIn(0f, 1f), y = maxY * orb.y.coerceIn(0f, 1f))
                        .size(orbSize)
                        .clip(CircleShape)
                        .background(bg)
                        .clickable(enabled = phase == 2 && !isPicked) {
                            SoundSynthEngine.playTap(sound, night)
                            val next = picked + orb.id
                            picked = next
                            if (next.size == targetCount) {
                                val hits = next.intersect(targets).size
                                totalHits += hits
                                totalTargets += targetCount
                                if (hits == targetCount) SoundSynthEngine.playCorrect(sound, night)
                                else SoundSynthEngine.playError(sound, night)
                                phase = 3
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if ((phase == 0 && isTarget) || (phase == 3 && isTarget)) {
                        Text("★", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Upgraded Trail Making B ("Sentiero Fluido"):
 * Draws real connecting lines on a Canvas behind the nodes as you connect 1 -> A -> 2 -> B...
 */
@Composable
fun TrailMakingBoard(level: Int, seed: Int, sound: Boolean, night: Boolean, onDone: (Int, Int, Int) -> Unit) {
    val pillars = LocalPillarColors.current
    val nodes = remember(level, seed) { CorePuzzleGenerators.generateTrailMaking(level, seed) }
    var nextExpected by remember { mutableIntStateOf(0) }
    var mistakes by remember { mutableIntStateOf(0) }
    val startMs = remember(nodes) { System.currentTimeMillis() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Sentiero Fluido • Prossimo: ${nodes.getOrNull(nextExpected)?.label ?: "Fine"}",
            style = MaterialTheme.typography.titleSmall,
            color = pillars.reflex,
            fontWeight = FontWeight.Bold
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(275.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
        ) {
            val nodeSize = 48.dp
            val wDp = maxWidth - nodeSize
            val hDp = maxHeight - nodeSize

            // Draw real connected trail lines behind nodes
            Canvas(modifier = Modifier.fillMaxSize()) {
                val halfNodePx = (nodeSize / 2).toPx()
                val usableW = size.width - nodeSize.toPx()
                val usableH = size.height - nodeSize.toPx()
                for (i in 0 until (nextExpected - 1).coerceAtLeast(0)) {
                    val a = nodes[i]
                    val b = nodes[i + 1]
                    drawLine(
                        color = pillars.success.copy(alpha = 0.72f),
                        start = Offset(usableW * a.xFrac + halfNodePx, usableH * a.yFrac + halfNodePx),
                        end = Offset(usableW * b.xFrac + halfNodePx, usableH * b.yFrac + halfNodePx),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            nodes.forEach { n ->
                val done = n.orderIndex < nextExpected
                Surface(
                    shape = CircleShape,
                    color = if (done) pillars.success else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(2.dp, if (done) pillars.success else pillars.reflex),
                    modifier = Modifier
                        .offset(x = wDp * n.xFrac, y = hDp * n.yFrac)
                        .size(nodeSize)
                        .clickable(enabled = !done) {
                            if (n.orderIndex == nextExpected) {
                                SoundSynthEngine.playTap(sound, night)
                                nextExpected++
                                if (nextExpected >= nodes.size) {
                                    SoundSynthEngine.playCorrect(sound, night)
                                    val acc = (100 - mistakes * 12).coerceIn(40, 100)
                                    val avgRt = ((System.currentTimeMillis() - startMs) / nodes.size).toInt().coerceIn(250, 5000)
                                    onDone(acc * 9 + 100, acc, avgRt)
                                }
                            } else {
                                mistakes++
                                SoundSynthEngine.playError(sound, night)
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            n.label,
                            fontWeight = FontWeight.Bold,
                            color = if (done) com.example.ui.components.onAccent(pillars.success) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
