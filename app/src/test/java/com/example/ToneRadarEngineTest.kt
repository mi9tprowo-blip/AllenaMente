package com.example

import com.example.data.model.CognitivePillar
import com.example.data.model.GAMES_CATALOG
import com.example.engine.ScoreNormalizer
import com.example.engine.ToneRadarEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneRadarEngineTest {

    @Test
    fun `catalog contains 3 distinct Empathy games including tone-radar`() {
        val empathyGames = GAMES_CATALOG.filter { it.pillar == CognitivePillar.EMPATHY }
        assertEquals(3, empathyGames.size)
        assertTrue(empathyGames.any { it.id == "tone-radar" })
        assertTrue(ScoreNormalizer.supportedGameIds().contains("tone-radar"))
    }

    @Test
    fun `selectRounds is deterministic for same seed and level and returns unique scenarios`() {
        val a = ToneRadarEngine.selectRounds(level = 2, seed = 4242, count = 5)
        val b = ToneRadarEngine.selectRounds(level = 2, seed = 4242, count = 5)
        assertEquals(5, a.size)
        assertEquals(a.map { it.id }, b.map { it.id })
        assertEquals(a.map { it.correctIndex }, b.map { it.correctIndex })
        assertEquals(5, a.map { it.id }.toSet().size)

        a.forEach { scenario ->
            assertEquals(4, scenario.options.size)
            assertTrue(scenario.correctIndex in 0..3)
            assertTrue(scenario.insightIt.isNotBlank())
        }
    }

    @Test
    fun `selectRounds shuffles option positions consistently across seeds`() {
        val seeds = (1..20).toList()
        val positions = seeds.flatMap { seed ->
            ToneRadarEngine.selectRounds(level = 1, seed = seed, count = 3).map { it.correctIndex }
        }.toSet()
        assertTrue("Expected shuffled option positions across seeds, got $positions", positions.size >= 3)
    }

    @Test
    fun `calculateScore stays within 0 to 1000 and scales with accuracy and speed`() {
        assertEquals(0, ToneRadarEngine.calculateScore(0, 5, 2000, 1))
        val perfectFast = ToneRadarEngine.calculateScore(5, 5, 2500, 3)
        val perfectSlow = ToneRadarEngine.calculateScore(5, 5, 14000, 1)
        val partial = ToneRadarEngine.calculateScore(2, 5, 4000, 1)

        assertTrue(perfectFast in 900..1000)
        assertTrue(perfectSlow < perfectFast)
        assertTrue(partial in 1..perfectSlow)
    }
}
