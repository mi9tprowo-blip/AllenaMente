package com.example.engine

/**
 * Normalizes raw per-game scores onto a unified 0..1000 scale across all 17 games.
 * Previously each game emitted scores on a different range (e.g. Pattern Folding max 880,
 * Dynamic Stroop max 1300, Quick Math / Verbal Compass max 1600), skewing averages,
 * personal records, and the Speed Index.
 */
object ScoreNormalizer {

    data class ScoreRange(val minRaw: Int, val maxRaw: Int)

    private val rangesByGame: Map<String, ScoreRange> = mapOf(
        // Logic
        "raven-matrix" to ScoreRange(90, 1010),
        "abstract-sequences" to ScoreRange(80, 930),
        "pattern-folding" to ScoreRange(80, 880),
        "subitizing" to ScoreRange(70, 920),
        "neural-circuit" to ScoreRange(300, 1200),
        "quick-math" to ScoreRange(100, 1600),
        // Memory
        "light-matrix" to ScoreRange(100, 1000),
        "n-back" to ScoreRange(100, 1135),
        "digit-span" to ScoreRange(90, 990),
        "hippocampus-maze" to ScoreRange(90, 990),
        "verbal-compass" to ScoreRange(100, 1600),
        // Reflex
        "impulse-inhibition" to ScoreRange(110, 1010),
        "dynamic-stroop" to ScoreRange(100, 1300),
        "multi-tracking" to ScoreRange(100, 1000),
        "trail-making" to ScoreRange(100, 1000),
        // Empathy
        "perspective-compass" to ScoreRange(100, 1100),
        "social-empathy-lab" to ScoreRange(200, 1200),
        "tone-radar" to ScoreRange(0, 1000)
    )

    private val defaultRange = ScoreRange(0, 1000)

    fun rangeFor(gameId: String): ScoreRange = rangesByGame[gameId] ?: defaultRange

    fun normalize(gameId: String, rawScore: Int): Int {
        if (rawScore <= 0) return 0
        val range = rangeFor(gameId)
        val span = (range.maxRaw - range.minRaw).coerceAtLeast(1)
        val clamped = rawScore.coerceIn(range.minRaw, range.maxRaw)
        val normalized = ((clamped - range.minRaw).toFloat() / span.toFloat()) * 1000f
        return Math.round(normalized).coerceIn(0, 1000)
    }

    fun supportedGameIds(): Set<String> = rangesByGame.keys
}
