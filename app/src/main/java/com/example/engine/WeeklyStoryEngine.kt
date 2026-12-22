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
        balanceIndex: Int,
        isEnglish: Boolean = false
    ): WeeklyStorySummary {
        val recentDates = dailyStats.take(7).map { it.dateKey }.toSet()
        val weekSessions = if (recentDates.isNotEmpty()) {
            sessions.filter { it.dateKey in recentDates }.ifEmpty { sessions.take(14) }
        } else {
            sessions.take(14)
        }

        if (weekSessions.isEmpty()) {
            val lowest = lowestPillar(profile)
            val pillarName = pillarDisplayName(lowest, isEnglish)
            return if (isEnglish) {
                WeeklyStorySummary(
                    headlineIt = "Your weekly story is ready to start",
                    narrativeIt = "Complete 2 or 3 sessions over the next few days: I'll highlight your best time of day, your standout game, and the pillar to focus on next week.",
                    peakTimeWindowIt = "Discovering",
                    standoutGameTitleIt = "Daily Circuit",
                    blindSpotPillarIt = pillarName,
                    sessionsThisWeek = 0,
                    avgAccuracyThisWeek = 0
                )
            } else {
                WeeklyStorySummary(
                    headlineIt = "La tua storia settimanale è pronta a iniziare",
                    narrativeIt = "Completa 2 o 3 sessioni nei prossimi giorni: analizzerò in quale fascia oraria rendi meglio, il tuo gioco in crescita e il pilastro su cui puntare la prossima settimana.",
                    peakTimeWindowIt = "In scoperta",
                    standoutGameTitleIt = "Circuito del Giorno",
                    blindSpotPillarIt = pillarName,
                    sessionsThisWeek = 0,
                    avgAccuracyThisWeek = 0
                )
            }
        }

        val avgAcc = weekSessions.map { it.accuracyPercent }.average().toInt().coerceIn(0, 100)

        // Peak time-of-day window from actual session timestamps
        val morningLabel = if (isEnglish) "Morning (05-12)" else "Mattina (05-12)"
        val afternoonLabel = if (isEnglish) "Afternoon (12-18)" else "Pomeriggio (12-18)"
        val eveningLabel = if (isEnglish) "Evening (18-05)" else "Sera (18-05)"
        val bucketScores = mutableMapOf(
            morningLabel to mutableListOf<Int>(),
            afternoonLabel to mutableListOf<Int>(),
            eveningLabel to mutableListOf<Int>()
        )
        val cal = Calendar.getInstance()
        for (s in weekSessions) {
            val date = s.createdAt?.toDate()
            if (date != null) {
                cal.time = date
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                val bucket = when (hour) {
                    in 5..11 -> morningLabel
                    in 12..17 -> afternoonLabel
                    else -> eveningLabel
                }
                bucketScores[bucket]?.add(s.accuracyPercent)
            }
        }
        val peakWindow = bucketScores.entries
            .filter { it.value.isNotEmpty() }
            .maxByOrNull { it.value.average() }
            ?.key ?: if (isEnglish) "Flexible pace" else "Ritmo flessibile"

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
        val blindSpotName = pillarDisplayName(blindSpot, isEnglish)

        val headline = if (isEnglish) {
            when {
                avgAcc >= 85 -> "Strong week: $avgAcc% accuracy"
                profile.currentStreak >= 5 -> "Steady streak: ${profile.currentStreak} days in a row"
                else -> "${weekSessions.size} sessions completed • Balance at $balanceIndex%"
            }
        } else {
            when {
                avgAcc >= 85 -> "Settimana brillante: precisione al $avgAcc%"
                profile.currentStreak >= 5 -> "Costanza da manuale: ${profile.currentStreak} giorni di fila"
                else -> "${weekSessions.size} sessioni completate • Armonia al $balanceIndex%"
            }
        }

        val narrative = if (isEnglish) {
            "Over the past few days you completed ${weekSessions.size} exercises with an average accuracy of $avgAcc%. " +
                "Your strongest window was $peakWindow and you stood out in $standoutGame. " +
                "Next week, a light focus on $blindSpotName will keep your profile even more balanced."
        } else {
            "Negli ultimi giorni hai completato ${weekSessions.size} esercizi con una precisione media del $avgAcc%. " +
                "Il tuo momento migliore è stato nella fascia $peakWindow e hai brillato soprattutto in $standoutGame. " +
                "Per la prossima settimana, un piccolo focus su $blindSpotName renderà il tuo profilo ancora più equilibrato."
        }

        return WeeklyStorySummary(
            headlineIt = headline,
            narrativeIt = narrative,
            peakTimeWindowIt = peakWindow,
            standoutGameTitleIt = standoutGame,
            blindSpotPillarIt = blindSpotName,
            sessionsThisWeek = weekSessions.size,
            avgAccuracyThisWeek = avgAcc
        )
    }

    private fun pillarDisplayName(pillar: CognitivePillar, isEnglish: Boolean): String {
        if (!isEnglish) return pillar.titleIt
        return when (pillar) {
            CognitivePillar.LOGIC -> "Logic"
            CognitivePillar.MEMORY -> "Memory"
            CognitivePillar.REFLEX -> "Reflexes"
            CognitivePillar.EMPATHY -> "Empathy"
        }
    }

    private fun lowestPillar(profile: UserProfile): CognitivePillar = listOf(
        CognitivePillar.LOGIC to profile.logicScore,
        CognitivePillar.MEMORY to profile.memoryScore,
        CognitivePillar.REFLEX to profile.reflexScore,
        CognitivePillar.EMPATHY to profile.empathyScore
    ).minBy { it.second }.first
}
