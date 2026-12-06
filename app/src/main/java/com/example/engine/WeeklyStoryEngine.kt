package com.example.engine

import com.example.data.model.CognitivePillar
import com.example.data.model.DailyStat
import com.example.data.model.TrainingSession
import com.example.data.model.UserProfile
import com.example.data.model.gameById
import java.util.Calendar

/**
 * Idea #7: 20-second readable Weekly Progress Story ("Storia della Settimana").
 * Turns raw session telemetry into an encouraging human narrative highlighting peak time window,
 * standout game, blind spot for next week, and weekly consistency.
 */
data class WeeklyStorySummary(
    val headlineIt: String,
    val narrativeIt: String,
    val peakTimeWindowIt: String,
    val standoutGameTitleIt: String,
    val blindSpotPillarIt: String,
    val sessionsThisWeek: Int,
    val avgAccuracyThisWeek: Int
)

object WeeklyStoryEngine {

    fun generate(
        profile: UserProfile,
        sessions: List<TrainingSession>,
        dailyStats: List<DailyStat>,
        balanceIndex: Int
    ): WeeklyStorySummary {
        val recentDates = dailyStats.take(7).map { it.dateKey }.toSet()
        val weekSessions = if (recentDates.isNotEmpty()) {
            sessions.filter { it.dateKey in recentDates }.ifEmpty { sessions.take(14) }
        } else {
            sessions.take(14)
        }

        if (weekSessions.isEmpty()) {
            val lowest = lowestPillar(profile)
            return WeeklyStorySummary(
                headlineIt = "La tua storia settimanale è pronta a iniziare",
                narrativeIt = "Completa 2 o 3 sessioni nei prossimi giorni: analizzerò in quale fascia oraria rendi meglio, il tuo gioco in crescita e il pilastro su cui puntare la prossima settimana.",
                peakTimeWindowIt = "In scoperta",
                standoutGameTitleIt = "Circuito del Giorno",
                blindSpotPillarIt = lowest.titleIt,
                sessionsThisWeek = 0,
                avgAccuracyThisWeek = 0
            )
        }

        val avgAcc = weekSessions.map { it.accuracyPercent }.average().toInt().coerceIn(0, 100)

        // Peak time-of-day window from actual session timestamps
        val bucketScores = mutableMapOf("Mattina (05-12)" to mutableListOf<Int>(), "Pomeriggio (12-18)" to mutableListOf<Int>(), "Sera (18-05)" to mutableListOf<Int>())
        val cal = Calendar.getInstance()
        for (s in weekSessions) {
            val date = s.createdAt?.toDate()
            if (date != null) {
                cal.time = date
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                val bucket = when (hour) {
                    in 5..11 -> "Mattina (05-12)"
                    in 12..17 -> "Pomeriggio (12-18)"
                    else -> "Sera (18-05)"
                }
                bucketScores[bucket]?.add(s.accuracyPercent)
            }
        }
        val peakWindow = bucketScores.entries
            .filter { it.value.isNotEmpty() }
            .maxByOrNull { it.value.average() }
            ?.key ?: "Ritmo flessibile"

        // Standout game (highest average accuracy / score combo)
        val bestGameId = weekSessions
            .groupBy { it.gameId }
            .maxByOrNull { (_, list) -> list.map { it.accuracyPercent * 5 + it.score / 2 }.average() }
            ?.key ?: weekSessions.first().gameId
        val standoutGame = gameById(bestGameId).titleIt

        // Blind spot: pillar with fewest sessions this week, tie-broken by lowest profile score
        val pillarCounts = CognitivePillar.entries.associateWith { p ->
            weekSessions.count { it.pillar == p.name }
        }
        val scoresByPillar = mapOf(
            CognitivePillar.LOGIC to profile.logicScore,
            CognitivePillar.MEMORY to profile.memoryScore,
            CognitivePillar.REFLEX to profile.reflexScore,
            CognitivePillar.EMPATHY to profile.empathyScore
        )
        val blindSpot = CognitivePillar.entries
            .minWith(compareBy<CognitivePillar> { pillarCounts[it] ?: 0 }.thenBy { scoresByPillar[it] ?: 50 })

        val headline = when {
            avgAcc >= 85 -> "Settimana brillante: precisione al $avgAcc%"
            profile.currentStreak >= 5 -> "Costanza da manuale: ${profile.currentStreak} giorni di fila"
            else -> "${weekSessions.size} sessioni completate • Armonia al $balanceIndex%"
        }

        val narrative = "Negli ultimi giorni hai completato ${weekSessions.size} esercizi con una precisione media del $avgAcc%. " +
            "Il tuo momento migliore è stato nella fascia $peakWindow e hai brillato soprattutto in $standoutGame. " +
            "Per la prossima settimana, un piccolo focus su ${blindSpot.titleIt} renderà il tuo profilo ancora più equilibrato."

        return WeeklyStorySummary(
            headlineIt = headline,
            narrativeIt = narrative,
            peakTimeWindowIt = peakWindow,
            standoutGameTitleIt = standoutGame,
            blindSpotPillarIt = blindSpot.titleIt,
            sessionsThisWeek = weekSessions.size,
            avgAccuracyThisWeek = avgAcc
        )
    }

    private fun lowestPillar(profile: UserProfile): CognitivePillar = listOf(
        CognitivePillar.LOGIC to profile.logicScore,
        CognitivePillar.MEMORY to profile.memoryScore,
        CognitivePillar.REFLEX to profile.reflexScore,
        CognitivePillar.EMPATHY to profile.empathyScore
    ).minBy { it.second }.first
}
