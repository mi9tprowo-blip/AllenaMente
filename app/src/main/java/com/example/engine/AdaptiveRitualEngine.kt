package com.example.engine

import com.example.data.model.CognitivePillar
import java.util.Calendar

/**
 * Idea #2: 3-second Energy & Time-of-Day Check-In engine.
 * Adapts daily circuit pillar ordering, length, and automatic Zen Flow without punishing timers.
 */
enum class EnergyCheckIn(
    val labelIt: String,
    val shortLabelIt: String,
    val subtitleIt: String,
    val durationLabelIt: String,
    val preferZen: Boolean,
    val stageCount: Int,
    val pillarOrder: List<CognitivePillar>,
    val gameIdByPillar: Map<CognitivePillar, String>
) {
    MORNING_FRESH(
        labelIt = "Appena sveglio",
        shortLabelIt = "Mattina",
        subtitleIt = "Attivazione rapida: riflessi + logica brillante",
        durationLabelIt = "~3 min • Attivo",
        preferZen = false,
        stageCount = 4,
        pillarOrder = listOf(
            CognitivePillar.REFLEX,
            CognitivePillar.LOGIC,
            CognitivePillar.MEMORY,
            CognitivePillar.EMPATHY
        ),
        gameIdByPillar = mapOf(
            CognitivePillar.REFLEX to "impulse-inhibition",
            CognitivePillar.LOGIC to "subitizing",
            CognitivePillar.MEMORY to "light-matrix",
            CognitivePillar.EMPATHY to "social-empathy-lab"
        )
    ),
    WORK_BREAK(
        labelIt = "Pausa lavoro",
        shortLabelIt = "Pausa",
        subtitleIt = "Reset mentale lampo anti-stress (2 pilastri)",
        durationLabelIt = "~2 min • Lampo",
        preferZen = false,
        stageCount = 2,
        pillarOrder = listOf(
            CognitivePillar.EMPATHY,
            CognitivePillar.MEMORY,
            CognitivePillar.LOGIC,
            CognitivePillar.REFLEX
        ),
        gameIdByPillar = mapOf(
            CognitivePillar.EMPATHY to "social-empathy-lab",
            CognitivePillar.MEMORY to "light-matrix",
            CognitivePillar.LOGIC to "neural-circuit",
            CognitivePillar.REFLEX to "trail-making"
        )
    ),
    PRE_STUDY(
        labelIt = "Prima di studiare",
        shortLabelIt = "Studio",
        subtitleIt = "Riscaldamento profondo su logica e memoria di lavoro",
        durationLabelIt = "~4 min • Focus",
        preferZen = false,
        stageCount = 4,
        pillarOrder = listOf(
            CognitivePillar.LOGIC,
            CognitivePillar.MEMORY,
            CognitivePillar.REFLEX,
            CognitivePillar.EMPATHY
        ),
        gameIdByPillar = mapOf(
            CognitivePillar.LOGIC to "raven-matrix",
            CognitivePillar.MEMORY to "digit-span",
            CognitivePillar.REFLEX to "dynamic-stroop",
            CognitivePillar.EMPATHY to "perspective-compass"
        )
    ),
    EVENING_TIRED(
        labelIt = "Sera scarico",
        shortLabelIt = "Sera Zen",
        subtitleIt = "Flusso Zen automatico: zero timer, calma e ascolto",
        durationLabelIt = "~2 min • Zen",
        preferZen = true,
        stageCount = 2,
        pillarOrder = listOf(
            CognitivePillar.EMPATHY,
            CognitivePillar.LOGIC,
            CognitivePillar.MEMORY,
            CognitivePillar.REFLEX
        ),
        gameIdByPillar = mapOf(
            CognitivePillar.EMPATHY to "social-empathy-lab",
            CognitivePillar.LOGIC to "neural-circuit",
            CognitivePillar.MEMORY to "hippocampus-maze",
            CognitivePillar.REFLEX to "trail-making"
        )
    );

    fun circuitGameIds(): List<String> =
        pillarOrder.take(stageCount).map { pillar ->
            gameIdByPillar[pillar] ?: "neural-circuit"
        }

    companion object {
        fun suggestedForHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): EnergyCheckIn =
            when (hourOfDay) {
                in 5..10 -> MORNING_FRESH
                in 11..15 -> WORK_BREAK
                in 16..19 -> PRE_STUDY
                else -> EVENING_TIRED
            }

        fun fromRaw(raw: String?): EnergyCheckIn =
            entries.firstOrNull { it.name == raw } ?: suggestedForHour()
    }
}
