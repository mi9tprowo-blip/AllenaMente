package com.example.engine

import java.util.ArrayDeque

// ============================================================================
// 1. CIRCUITO SINAPTICO (Neural Circuit — Spanning Tree + Real BFS Solver)
// ============================================================================

enum class PipeKind { SOURCE, TARGET, STRAIGHT, ELBOW, TEE, CROSS, EMPTY }

// Bitmask directions: N=1, E=2, S=4, W=8
const val DIR_N = 1
const val DIR_E = 2
const val DIR_S = 4
const val DIR_W = 8

data class CircuitNode(
    val row: Int,
    val col: Int,
    val kind: PipeKind,
    val rotation: Int, // 0..3 clockwise 90deg steps
    val locked: Boolean = false,
    val powered: Boolean = false
) {
    fun connections(): Int {
        val base = when (kind) {
            PipeKind.SOURCE, PipeKind.TARGET -> DIR_N or DIR_E or DIR_S or DIR_W
            PipeKind.STRAIGHT -> DIR_N or DIR_S
            PipeKind.ELBOW -> DIR_N or DIR_E
            PipeKind.TEE -> DIR_N or DIR_E or DIR_W
            PipeKind.CROSS -> DIR_N or DIR_E or DIR_S or DIR_W
            PipeKind.EMPTY -> 0
        }
        return rotateMask(base, rotation)
    }

    companion object {
        fun rotateMask(mask: Int, steps: Int): Int {
            var m = mask
            repeat(((steps % 4) + 4) % 4) {
                var next = 0
                if ((m and DIR_N) != 0) next = next or DIR_E
                if ((m and DIR_E) != 0) next = next or DIR_S
                if ((m and DIR_S) != 0) next = next or DIR_W
                if ((m and DIR_W) != 0) next = next or DIR_N
                m = next
            }
            return m
        }
    }
}

data class CircuitPuzzle(
    val size: Int,
    val nodes: List<CircuitNode>,
    val parMoves: Int
)

object CircuitGenerator {
    fun generate(level: Int, seed: Int): CircuitPuzzle {
        val rng = Mulberry32(seed)
        val size = when {
            level <= 8 -> 3
            level <= 35 -> 4
            else -> 5
        }
        val targetCount = when {
            level <= 10 -> 1
            level <= 40 -> 2
            else -> 3
        }

        // Build guaranteed-solvable spanning tree from (0, 0) using randomized DFS
        val edgeMasks = IntArray(size * size)
        val visited = BooleanArray(size * size)
        val stack = ArrayList<Pair<Int, Int>>()
        visited[0] = true
        stack.add(0 to 0)

        val dirs = listOf(
            Triple(-1, 0, DIR_N to DIR_S),
            Triple(0, 1, DIR_E to DIR_W),
            Triple(1, 0, DIR_S to DIR_N),
            Triple(0, -1, DIR_W to DIR_E)
        )

        while (stack.isNotEmpty()) {
            val (r, c) = stack.last()
            val neighbors = rng.shuffled(dirs).filter { (dr, dc, _) ->
                val nr = r + dr
                val nc = c + dc
                nr in 0 until size && nc in 0 until size && !visited[nr * size + nc]
            }
            if (neighbors.isEmpty()) {
                stack.removeAt(stack.lastIndex)
            } else {
                val (dr, dc, bits) = neighbors.first()
                val nr = r + dr
                val nc = c + dc
                edgeMasks[r * size + c] = edgeMasks[r * size + c] or bits.first
                edgeMasks[nr * size + nc] = edgeMasks[nr * size + nc] or bits.second
                visited[nr * size + nc] = true
                stack.add(nr to nc)
            }
        }

        // Pick targets far from source (0,0)
        val candidates = (1 until size * size)
            .sortedByDescending { idx -> (idx / size) + (idx % size) }
            .take((targetCount + 3).coerceAtMost(size * size - 1))
        val targetIndices = rng.shuffled(candidates).take(targetCount).toSet()

        // Find active cells along paths from source (0,0) to all targets
        val activeIndices = mutableSetOf(0)
        for (target in targetIndices) {
            val parent = IntArray(size * size) { -1 }
            val q = ArrayDeque<Int>()
            q.add(0)
            parent[0] = 0
            while (q.isNotEmpty()) {
                val cur = q.removeFirst()
                if (cur == target) break
                val r = cur / size
                val c = cur % size
                val m = edgeMasks[cur]
                for ((dr, dc, bits) in dirs) {
                    if ((m and bits.first) != 0) {
                        val nr = r + dr
                        val nc = c + dc
                        val nIdx = nr * size + nc
                        if (parent[nIdx] == -1) {
                            parent[nIdx] = cur
                            q.add(nIdx)
                        }
                    }
                }
            }
            var cur = target
            while (cur != -1 && cur != 0) {
                activeIndices.add(cur)
                cur = parent[cur]
            }
        }

        // Keep only edges between active cells so puzzle is crisp and readable
        val prunedMasks = IntArray(size * size)
        for (idx in activeIndices) {
            val r = idx / size
            val c = idx % size
            for ((dr, dc, bits) in dirs) {
                val nr = r + dr
                val nc = c + dc
                if (nr in 0 until size && nc in 0 until size) {
                    val nIdx = nr * size + nc
                    if (nIdx in activeIndices && (edgeMasks[idx] and bits.first) != 0) {
                        prunedMasks[idx] = prunedMasks[idx] or bits.first
                    }
                }
            }
        }

        var parMoves = 0
        val rawNodes = (0 until size * size).map { idx ->
            val r = idx / size
            val c = idx % size
            when {
                idx == 0 -> CircuitNode(r, c, PipeKind.SOURCE, 0, locked = true)
                idx in targetIndices -> CircuitNode(r, c, PipeKind.TARGET, 0, locked = true)
                idx !in activeIndices -> {
                    // Add decorative rotatable distractor pipes on higher levels
                    if (level >= 5 && rng.nextFloat() < 0.55f) {
                        val kind = if (rng.nextFloat() < 0.5f) PipeKind.ELBOW else PipeKind.STRAIGHT
                        CircuitNode(r, c, kind, rng.nextInt(4), locked = false)
                    } else {
                        CircuitNode(r, c, PipeKind.EMPTY, 0, locked = true)
                    }
                }
                else -> {
                    val (kind, solvedRot) = maskToPipe(prunedMasks[idx])
                    val lockChance = if (level >= 18) 0.18f else 0f
                    val isLocked = rng.nextFloat() < lockChance
                    val scramble = if (isLocked || kind == PipeKind.CROSS) {
                        0
                    } else {
                        val maxRot = if (kind == PipeKind.STRAIGHT) 2 else 4
                        val offset = 1 + rng.nextInt((maxRot - 1).coerceAtLeast(1))
                        val turnsNeeded = (maxRot - offset) % maxRot
                        parMoves += turnsNeeded
                        offset
                    }
                    CircuitNode(r, c, kind, (solvedRot + scramble) % 4, locked = isLocked)
                }
            }
        }

        val evaluated = evaluatePower(size, rawNodes)
        return CircuitPuzzle(size = size, nodes = evaluated, parMoves = parMoves.coerceAtLeast(2))
    }

    private fun maskToPipe(mask: Int): Pair<PipeKind, Int> {
        val count = Integer.bitCount(mask)
        if (count >= 4) return PipeKind.CROSS to 0
        if (count == 3) {
            for (rot in 0..3) {
                if (CircuitNode.rotateMask(DIR_N or DIR_E or DIR_W, rot) == mask) return PipeKind.TEE to rot
            }
        }
        if (count == 2) {
            if (mask == (DIR_N or DIR_S)) return PipeKind.STRAIGHT to 0
            if (mask == (DIR_E or DIR_W)) return PipeKind.STRAIGHT to 1
            for (rot in 0..3) {
                if (CircuitNode.rotateMask(DIR_N or DIR_E, rot) == mask) return PipeKind.ELBOW to rot
            }
        }
        return PipeKind.STRAIGHT to 0
    }

    fun evaluatePower(size: Int, nodes: List<CircuitNode>): List<CircuitNode> {
        val powered = BooleanArray(size * size)
        val queue = ArrayDeque<Int>()
        val sourceIdx = nodes.indexOfFirst { it.kind == PipeKind.SOURCE }
        if (sourceIdx >= 0) {
            powered[sourceIdx] = true
            queue.add(sourceIdx)
        }
        val dirs = listOf(
            Triple(-1, 0, DIR_N to DIR_S),
            Triple(0, 1, DIR_E to DIR_W),
            Triple(1, 0, DIR_S to DIR_N),
            Triple(0, -1, DIR_W to DIR_E)
        )
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val r = cur / size
            val c = cur % size
            val curMask = nodes[cur].connections()
            for ((dr, dc, bits) in dirs) {
                if ((curMask and bits.first) == 0) continue
                val nr = r + dr
                val nc = c + dc
                if (nr in 0 until size && nc in 0 until size) {
                    val nIdx = nr * size + nc
                    if (!powered[nIdx] && (nodes[nIdx].connections() and bits.second) != 0) {
                        powered[nIdx] = true
                        queue.add(nIdx)
                    }
                }
            }
        }
        return nodes.mapIndexed { idx, node -> node.copy(powered = powered[idx]) }
    }

    fun isSolved(nodes: List<CircuitNode>): Boolean =
        nodes.filter { it.kind == PipeKind.TARGET }.all { it.powered }
}

// ============================================================================
// 2. BUSSOLA EMPATICA (Perspective Compass — Director Task + Occlusion Shields)
// ============================================================================

enum class CompassDirection(val labelIt: String) {
    NORTH("Nord (in alto)"),
    SOUTH("Sud (in basso)"),
    EAST("Est (a destra)"),
    WEST("Ovest (a sinistra)")
}

enum class PerspectiveShape(val labelIt: String, val symbol: String) {
    CIRCLE("Cerchio", "●"),
    TRIANGLE("Triangolo", "▲"),
    DIAMOND("Rombo", "◆"),
    STAR("Stella", "★")
}

data class PerspectiveCell(
    val row: Int,
    val col: Int,
    val shape: PerspectiveShape?,
    val occludedForDirector: Boolean
)

data class PerspectiveRound(
    val directorSide: CompassDirection,
    val cells: List<PerspectiveCell>,
    val instructionIt: String,
    val targetRow: Int,
    val targetCol: Int,
    val explanationIt: String
)

object PerspectiveGenerator {
    /**
     * Converts board (row, col) into the Director's local coordinate system:
     * returns Pair(rightness, farness) from the Director's point of view!
     */
    fun toDirectorCoords(row: Int, col: Int, directorSide: CompassDirection): Pair<Int, Int> {
        return when (directorSide) {
            // Director sits at TOP looking SOUTH: director's right is player's LEFT (2-col), far is row
            CompassDirection.NORTH -> (2 - col) to row
            // Director sits at BOTTOM looking NORTH: director's right is player's RIGHT (col), far is 2-row
            CompassDirection.SOUTH -> col to (2 - row)
            // Director sits at RIGHT looking WEST: director's right is TOP (2-row), far is 2-col
            CompassDirection.EAST -> (2 - row) to (2 - col)
            // Director sits at LEFT looking EAST: director's right is BOTTOM (row), far is col
            CompassDirection.WEST -> row to col
        }
    }

    fun generateRound(level: Int, seed: Int): PerspectiveRound {
        val rng = Mulberry32(seed)
        val sides = if (level <= 6) {
            listOf(CompassDirection.NORTH, CompassDirection.SOUTH)
        } else {
            CompassDirection.entries
        }
        val directorSide = rng.pick(sides)
        val targetShape = rng.pick(PerspectiveShape.entries)
        val distractorShapes = PerspectiveShape.entries.filter { it != targetShape }

        val allCoords = (0 until 9).map { it / 3 to it % 3 }
        val shuffled = rng.shuffled(allCoords)

        // Place 3 instances of targetShape: 2 visible to director, 1 hidden behind frosted occlusion shield!
        val visibleTargetA = shuffled[0]
        val visibleTargetB = shuffled[1]
        val occludedTarget = shuffled[2]
        val extraOccluded = shuffled[3]
        val distractor1 = shuffled[4]
        val distractor2 = shuffled[5]

        val queryAxisRight = rng.nextFloat() < 0.5f
        val pickMax = rng.nextFloat() < 0.5f

        val visibleTargets = listOf(visibleTargetA, visibleTargetB)
        val sortedByDirector = visibleTargets.sortedBy { (r, c) ->
            val (rightness, farness) = toDirectorCoords(r, c, directorSide)
            if (queryAxisRight) rightness * 10 + farness else farness * 10 + rightness
        }
        val chosen = if (pickMax) sortedByDirector.last() else sortedByDirector.first()

        val relationPhrase = when {
            queryAxisRight && pickMax -> "più a DESTRA"
            queryAxisRight && !pickMax -> "più a SINISTRA"
            !queryAxisRight && pickMax -> "più LONTANO"
            else -> "più VICINO"
        }

        val cells = allCoords.map { (r, c) ->
            when (r to c) {
                visibleTargetA, visibleTargetB -> PerspectiveCell(r, c, targetShape, occludedForDirector = false)
                occludedTarget -> PerspectiveCell(r, c, targetShape, occludedForDirector = true)
                extraOccluded -> PerspectiveCell(r, c, rng.pick(distractorShapes), occludedForDirector = true)
                distractor1 -> PerspectiveCell(r, c, distractorShapes[0], occludedForDirector = false)
                distractor2 -> PerspectiveCell(r, c, distractorShapes[1], occludedForDirector = false)
                else -> PerspectiveCell(r, c, null, occludedForDirector = false)
            }
        }

        val instruction = "Tocca il ${targetShape.labelIt} $relationPhrase dal punto di vista del Direttore (${directorSide.labelIt})."
        val explanation = "Dal lato ${directorSide.labelIt}, gli oggetti con schermo opaco sono invisibili al Direttore. Tra quelli visibili, la cella (${chosen.first + 1}, ${chosen.second + 1}) è $relationPhrase."

        return PerspectiveRound(
            directorSide = directorSide,
            cells = cells,
            instructionIt = instruction,
            targetRow = chosen.first,
            targetCol = chosen.second,
            explanationIt = explanation
        )
    }
}

// ============================================================================
// 3. CORE PUZZLES GENERATORS (Logic, Memory, Reflex — Human-First Calibrated)
// ============================================================================

/**
 * All Raven shapes are strictly directionally asymmetric so 90° rotations are
 * 100% visually unambiguous to human eyes (never rotates a circle!).
 */
enum class RavenShape { ARROW, TRIANGLE, FLAG, SEMICIRCLE }
enum class RavenFill { SOLID, OUTLINE, DOUBLE_DOT }

data class RavenOption(
    val shape: RavenShape,
    val fill: RavenFill,
    val count: Int,
    val rotationDeg: Float
) {
    fun canonical(): RavenOption = copy(rotationDeg = ((rotationDeg % 360f) + 360f) % 360f)
}

data class RavenRound(
    val grid: List<RavenOption?>, // 9 cells, index 8 is null (missing)
    val options: List<RavenOption>,
    val correctIndex: Int,
    val ruleLabelIt: String
)

data class CubeNetTile(val row: Int, val col: Int, val symbol: String)

data class FoldingRound(
    val rows: Int,
    val cols: Int,
    val tiles: List<CubeNetTile>,
    val askFace: String,
    val correctOpposite: String,
    val options: List<String>,
    val netNameIt: String
)

data class DualNBackStep(val cellIndex: Int, val symbol: String)
data class DualNBackRound(val nBack: Int, val steps: List<DualNBackStep>)

object CorePuzzleGenerators {

    fun generateRavenMatrix(level: Int, seed: Int): RavenRound {
        val rng = Mulberry32(seed)
        val availableRules = if (level < 4) listOf(0, 1, 2) else listOf(0, 1, 2, 3)
        val rule = availableRules[rng.nextInt(availableRules.size)]

        val shapes = rng.shuffled(RavenShape.entries).take(3)
        val fills = rng.shuffled(RavenFill.entries)
        val baseRot = rng.nextInt(4) * 90f

        val (cells, ruleLabel) = when (rule) {
            0 -> {
                // Rule 0: Classic Mensa Latin Square (every row & column has all 3 shapes and all 3 fills)
                val grid = (0 until 9).map { idx ->
                    val r = idx / 3
                    val c = idx % 3
                    RavenOption(
                        shape = shapes[(r + c) % 3],
                        fill = fills[(r + c * 2) % 3],
                        count = 1,
                        rotationDeg = baseRot
                    ).canonical()
                }
                grid to "Distribuzione Latina: ogni riga e colonna contiene tutte e 3 le forme e i 3 stili."
            }
            1 -> {
                // Rule 1: Clean +90° directional rotation across columns, distinct shape per row
                val rotDir = if (rng.nextInt(2) == 0) 90f else 270f
                val grid = (0 until 9).map { idx ->
                    val r = idx / 3
                    val c = idx % 3
                    RavenOption(
                        shape = shapes[r],
                        fill = fills[c],
                        count = 1,
                        rotationDeg = baseRot + c * rotDir + r * 90f
                    ).canonical()
                }
                val dirWord = if (rotDir == 90f) "oraria (+90°)" else "antioraria (−90°)"
                grid to "Rotazione $dirWord da sinistra a destra e stile coerente per colonna."
            }
            2 -> {
                // Rule 2: Count progression (1 -> 2 -> 3) across columns + Latin shape per row
                val grid = (0 until 9).map { idx ->
                    val r = idx / 3
                    val c = idx % 3
                    RavenOption(
                        shape = shapes[(r + c) % 3],
                        fill = fills[r],
                        count = 1 + c,
                        rotationDeg = 0f
                    ).canonical()
                }
                grid to "Quantità crescente (1 → 2 → 3) lungo le righe e forma distribuita per colonna."
            }
            else -> {
                // Rule 3: Combined Latin shape + 90° column rotation + row fill
                val grid = (0 until 9).map { idx ->
                    val r = idx / 3
                    val c = idx % 3
                    RavenOption(
                        shape = shapes[(r + c) % 3],
                        fill = fills[r],
                        count = 1,
                        rotationDeg = baseRot + c * 90f
                    ).canonical()
                }
                grid to "Doppia regola: forma in quadrato latino + rotazione +90° lungo la riga."
            }
        }

        val answer = cells[8]
        val distractors = linkedSetOf<RavenOption>()

        // Build plausible, visually distinct distractors that change 1-2 active attributes
        val candidatePool = mutableListOf<RavenOption>()
        for (s in shapes) {
            for (f in fills) {
                val rots = if (rule == 1 || rule == 3) listOf(0f, 90f, 180f, 270f) else listOf(answer.rotationDeg)
                val counts = if (rule == 2) listOf(1, 2, 3) else listOf(1)
                for (rot in rots) {
                    for (cnt in counts) {
                        val cand = RavenOption(s, f, cnt, rot).canonical()
                        if (cand != answer) candidatePool.add(cand)
                    }
                }
            }
        }
        // Prefer near-miss distractors (differing in 1-2 features) so the human genuinely reasons
        val nearMiss = rng.shuffled(candidatePool.filter { c ->
            val diffCount = (if (c.shape != answer.shape) 1 else 0) +
                (if (c.fill != answer.fill) 1 else 0) +
                (if (c.count != answer.count) 1 else 0) +
                (if (c.rotationDeg != answer.rotationDeg) 1 else 0)
            diffCount in 1..2
        })
        for (cand in nearMiss) {
            distractors.add(cand)
            if (distractors.size == 3) break
        }
        for (cand in rng.shuffled(candidatePool)) {
            if (distractors.size == 3) break
            distractors.add(cand)
        }

        val allOptions = rng.shuffled(distractors.toList() + answer)
        return RavenRound(
            grid = cells.take(8) + null,
            options = allOptions,
            correctIndex = allOptions.indexOf(answer),
            ruleLabelIt = ruleLabel
        )
    }

    data class SequenceRound(val items: List<String>, val options: List<String>, val correctIndex: Int, val hintIt: String)

    fun generateSequence(level: Int, seed: Int): SequenceRound {
        val rng = Mulberry32(seed)
        val families = if (level < 4) listOf(0, 1, 2) else listOf(0, 1, 2, 3, 4)
        val family = families[rng.nextInt(families.size)]

        val (seq, hint) = when (family) {
            0 -> {
                // Constant arithmetic step (ascending or descending)
                val ascending = rng.nextInt(3) != 0
                val step = rng.nextInt(3, 7 + (level / 6).coerceAtMost(9))
                val start = if (ascending) rng.nextInt(4, 24 + level) else rng.nextInt(40 + step * 5, 85 + step * 5)
                val list = (0..4).map { i -> if (ascending) start + step * i else start - step * i }
                list to if (ascending) "Passo costante +$step" else "Passo costante −$step"
            }
            1 -> {
                // Increasing differences (+d, +(d+inc), +(d+2*inc)...)
                val start = rng.nextInt(2, 14 + level / 2)
                val baseStep = rng.nextInt(2, 6)
                val inc = rng.nextInt(1, 4)
                val list = mutableListOf(start)
                var cur = start
                for (i in 0..3) {
                    cur += baseStep + i * inc
                    list.add(cur)
                }
                list to "Differenze crescenti (+$baseStep, +${baseStep + inc}, +${baseStep + 2 * inc}…)"
            }
            2 -> {
                // Alternating two-step rule (+a, -b, +a, -b)
                val add = rng.nextInt(5, 13 + (level / 8).coerceAtMost(8))
                val sub = rng.nextInt(2, (add - 2).coerceAtLeast(3))
                val start = rng.nextInt(6, 25)
                val list = mutableListOf(start)
                var cur = start
                for (i in 0..3) {
                    cur += if (i % 2 == 0) add else -sub
                    list.add(cur)
                }
                list to "Regola alternata: +$add, poi −$sub"
            }
            3 -> {
                // Multiplicative / Affine (x2 or x2 + k)
                val start = rng.nextInt(2, 6)
                val offset = rng.nextInt(0, 4)
                val list = mutableListOf(start)
                var cur = start
                repeat(4) {
                    cur = cur * 2 + offset
                    list.add(cur)
                }
                val ruleStr = if (offset == 0) "Raddoppio costante (×2)" else "Raddoppio con scarto (×2 + $offset)"
                list to ruleStr
            }
            else -> {
                // Fibonacci-like sum of previous two terms
                val a = rng.nextInt(2, 8)
                val b = rng.nextInt(3, 10)
                val list = mutableListOf(a, b)
                repeat(3) {
                    list.add(list[list.lastIndex] + list[list.lastIndex - 1])
                }
                list to "Somma dei due numeri precedenti (stile Fibonacci)"
            }
        }

        val answer = seq.last()
        val shown = seq.dropLast(1).map { it.toString() }
        val distractorSet = linkedSetOf<Int>()
        val deltaCandidates = rng.shuffled(listOf(-6, -4, -3, -2, -1, 1, 2, 3, 4, 6, 8, -8))
        for (d in deltaCandidates) {
            val cand = answer + d
            if (cand != answer && cand > 0) distractorSet.add(cand)
            if (distractorSet.size == 3) break
        }
        var fallback = 1
        while (distractorSet.size < 3) {
            val cand = answer + fallback
            if (cand != answer) distractorSet.add(cand)
            fallback++
        }
        val opts = rng.shuffled(distractorSet.toList() + answer).map { it.toString() }
        return SequenceRound(
            items = shown,
            options = opts,
            correctIndex = opts.indexOf(answer.toString()),
            hintIt = hint
        )
    }

    private data class CubeNetTemplate(
        val nameIt: String,
        val coords: List<Pair<Int, Int>>, // 6 (row, col) cells
        val oppositePairs: List<Pair<Int, Int>> // 3 mathematically verified opposite face index pairs
    )

    // 5 geometrically distinct 3D-verified cube hexomino nets
    private val cubeNetTemplates = listOf(
        CubeNetTemplate(
            nameIt = "Croce (1-4-1)",
            coords = listOf(0 to 1, 1 to 0, 1 to 1, 1 to 2, 2 to 1, 3 to 1),
            oppositePairs = listOf(0 to 4, 1 to 3, 2 to 5)
        ),
        CubeNetTemplate(
            nameIt = "T-Sfalsata",
            coords = listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2, 1 to 3, 2 to 2),
            oppositePairs = listOf(0 to 5, 1 to 3, 2 to 4)
        ),
        CubeNetTemplate(
            nameIt = "Scala Z (1-3-2)",
            coords = listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2, 2 to 2, 2 to 3),
            oppositePairs = listOf(0 to 4, 1 to 3, 2 to 5)
        ),
        CubeNetTemplate(
            nameIt = "Serpentina (2-2-2)",
            coords = listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2, 2 to 2, 2 to 3),
            oppositePairs = listOf(0 to 3, 1 to 4, 2 to 5)
        ),
        CubeNetTemplate(
            nameIt = "Doppia Ala (2-3-1)",
            coords = listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2, 1 to 3, 2 to 1),
            oppositePairs = listOf(0 to 3, 1 to 5, 2 to 4)
        )
    )

    fun generatePatternFolding(level: Int, seed: Int): FoldingRound {
        val rng = Mulberry32(seed)
        val symbolPool = listOf("▲", "●", "◆", "★", "■", "✚", "❖", "⬟")
        val faces = rng.shuffled(symbolPool).take(6)

        val templatePool = if (level <= 2) cubeNetTemplates.take(3) else cubeNetTemplates
        val template = rng.pick(templatePool)

        // Apply random 0/90/180/270° 2D rotation to the entire net (preserves 3D opposites!)
        val quarterTurns = rng.nextInt(4)
        var rotated = template.coords
        repeat(quarterTurns) {
            rotated = rotated.map { (r, c) -> c to -r }
        }
        val minR = rotated.minOf { it.first }
        val minC = rotated.minOf { it.second }
        val normalized = rotated.map { (r, c) -> (r - minR) to (c - minC) }
        val rows = normalized.maxOf { it.first } + 1
        val cols = normalized.maxOf { it.second } + 1

        val tiles = normalized.mapIndexed { idx, (r, c) -> CubeNetTile(r, c, faces[idx]) }

        val chosenPair = rng.pick(template.oppositePairs)
        val flip = rng.nextInt(2) == 0
        val askIdx = if (flip) chosenPair.first else chosenPair.second
        val oppIdx = if (flip) chosenPair.second else chosenPair.first
        val askFace = faces[askIdx]
        val oppFace = faces[oppIdx]
        val distractors = rng.shuffled(faces.filter { it != askFace && it != oppFace }).take(3)

        return FoldingRound(
            rows = rows,
            cols = cols,
            tiles = tiles,
            askFace = askFace,
            correctOpposite = oppFace,
            options = rng.shuffled(distractors + oppFace),
            netNameIt = template.nameIt
        )
    }

    fun generateDualNBack(level: Int, seed: Int): DualNBackRound {
        val rng = Mulberry32(seed)
        val nBack = when {
            level <= 3 -> 1
            level <= 24 -> 2
            else -> 3
        }
        val symbols = listOf("▲", "●", "◆", "★", "■", "✚")
        val totalSteps = 12 + nBack
        val steps = mutableListOf<DualNBackStep>()
        repeat(totalSteps) { i ->
            val pos = if (i >= nBack && rng.nextFloat() < 0.34f) {
                steps[i - nBack].cellIndex
            } else {
                rng.nextInt(9)
            }
            val sym = if (i >= nBack && rng.nextFloat() < 0.34f) {
                steps[i - nBack].symbol
            } else {
                rng.pick(symbols)
            }
            steps.add(DualNBackStep(pos, sym))
        }
        return DualNBackRound(nBack = nBack, steps = steps)
    }

    data class SubitizingRound(val dots: List<Pair<Float, Float>>, val count: Int, val options: List<Int>)

    fun generateSubitizing(level: Int, seed: Int): SubitizingRound {
        val rng = Mulberry32(seed)
        val maxDots = (6 + level / 6).coerceIn(6, 13)
        val minDots = (3 + level / 12).coerceIn(3, maxDots - 2)
        val count = rng.nextInt(minDots, maxDots)
        val pts = mutableListOf<Pair<Float, Float>>()
        var tries = 0
        while (pts.size < count && tries < 250) {
            tries++
            val x = 0.14f + rng.nextFloat() * 0.72f
            val y = 0.14f + rng.nextFloat() * 0.72f
            if (pts.none { (px, py) -> (px - x) * (px - x) + (py - y) * (py - y) < 0.022f }) {
                pts.add(x to y)
            }
        }
        val actualCount = pts.size
        val opts = rng.shuffled(
            listOf(actualCount, actualCount + 1, (actualCount - 1).coerceAtLeast(2), actualCount + 2).distinct()
        )
        return SubitizingRound(dots = pts, count = actualCount, options = opts)
    }

    data class LightMatrixRound(val gridSize: Int, val litCells: Set<Int>, val previewMs: Long)

    fun generateLightMatrix(level: Int, seed: Int, zenMode: Boolean): LightMatrixRound {
        val rng = Mulberry32(seed)
        val size = if (level <= 12) 3 else if (level <= 40) 4 else 5
        val count = (3 + level / 5).coerceIn(3, size * size - 2)
        val all = (0 until size * size).toList()
        val chosen = rng.shuffled(all).take(count).toSet()
        val preview = if (zenMode) 2600L else (2100L - level * 12L).coerceIn(1000L, 2100L)
        return LightMatrixRound(size, chosen, preview)
    }

    data class DigitSpanRound(val digits: List<Int>, val reverseOrder: Boolean)

    fun generateDigitSpan(level: Int, seed: Int): DigitSpanRound {
        val rng = Mulberry32(seed)
        val len = (4 + level / 8).coerceIn(4, 9)
        val digits = List(len) { rng.nextInt(1, 9) }
        val reverse = level >= 6 && rng.nextFloat() < 0.5f
        return DigitSpanRound(digits, reverse)
    }

    data class MazeRound(val gridSize: Int, val path: List<Int>)

    fun generateMazePath(level: Int, seed: Int): MazeRound {
        val rng = Mulberry32(seed)
        val size = if (level <= 15) 4 else 5
        val length = (4 + level / 6).coerceIn(4, 9)
        val path = mutableListOf(rng.nextInt(size * size))
        val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        repeat(length - 1) {
            val cur = path.last()
            val r = cur / size
            val c = cur % size
            val cands = dirs.mapNotNull { (dr, dc) ->
                val nr = r + dr
                val nc = c + dc
                if (nr in 0 until size && nc in 0 until size) {
                    val idx = nr * size + nc
                    if (idx !in path) idx else null
                } else null
            }
            if (cands.isNotEmpty()) path.add(rng.pick(cands))
        }
        return MazeRound(size, path)
    }

    data class StroopRound(val wordIt: String, val inkColorIndex: Int) // 0=Rosso, 1=Blu, 2=Verde, 3=Ambra

    fun generateStroop(seed: Int): StroopRound {
        val rng = Mulberry32(seed)
        val words = listOf("ROSSO", "BLU", "VERDE", "AMBRA")
        val wordIdx = rng.nextInt(4)
        val inkIdx = if (rng.nextFloat() < 0.78f) {
            (wordIdx + 1 + rng.nextInt(3)) % 4
        } else wordIdx
        return StroopRound(words[wordIdx], inkIdx)
    }

    data class TrailNode(val label: String, val orderIndex: Int, val xFrac: Float, val yFrac: Float)

    fun generateTrailMaking(level: Int, seed: Int): List<TrailNode> {
        val rng = Mulberry32(seed)
        val pairs = (4 + level / 10).coerceIn(4, 7)
        val labels = mutableListOf<String>()
        for (i in 1..pairs) {
            labels.add(i.toString())
            labels.add(('A' + (i - 1)).toString())
        }
        val nodes = mutableListOf<TrailNode>()
        labels.forEachIndexed { idx, label ->
            var x = 0.5f
            var y = 0.5f
            var tries = 0
            while (tries < 120) {
                tries++
                x = 0.14f + rng.nextFloat() * 0.72f
                y = 0.14f + rng.nextFloat() * 0.72f
                if (nodes.none { (it.xFrac - x) * (it.xFrac - x) + (it.yFrac - y) * (it.yFrac - y) < 0.036f }) break
            }
            nodes.add(TrailNode(label, idx, x, y))
        }
        return nodes
    }
}

