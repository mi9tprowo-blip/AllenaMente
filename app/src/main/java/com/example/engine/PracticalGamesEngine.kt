package com.example.engine

import kotlin.math.abs

/**
 * Feature #5: Practical Everyday Brain Games ("Calcolo Lampo" & "Bussola Lessicale").
 * Pure deterministic procedural engines backed by Mulberry32.
 */
data class QuickMathQuestion(
    val categoryIt: String,
    val promptIt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationIt: String
)

data class VerbalChallenge(
    val categoryIt: String, // "Sinonimo Preciso", "Trova l'Intruso", "Analogia Verbale"
    val promptIt: String,
    val focusWordIt: String,
    val options: List<String>,
    val correctIndex: Int,
    val tipIt: String
)

object PracticalGamesEngine {

    fun generateQuickMathRound(level: Int, seed: Int, roundCount: Int = 6): List<QuickMathQuestion> {
        val rng = Mulberry32(seed xor (level * 3571))
        val safeLevel = level.coerceIn(1, 100)
        return List(roundCount.coerceIn(1, 10)) { idx ->
            when ((idx + rng.nextInt(3)) % 3) {
                0 -> buildArithmeticChain(safeLevel, rng)
                1 -> buildPracticalDiscountOrEstimate(safeLevel, rng)
                else -> buildQuickComparison(safeLevel, rng)
            }
        }
    }

    private fun buildArithmeticChain(level: Int, rng: Mulberry32): QuickMathQuestion {
        val maxBase = (18 + level * 2).coerceAtMost(95)
        val a = rng.nextInt(8, maxBase)
        val b = rng.nextInt(5, (15 + level).coerceAtMost(45))
        val c = rng.nextInt(2, (12 + level / 2).coerceAtMost(30))
        val addThenSub = rng.nextInt(2) == 0
        val answer = if (addThenSub) a + b - c else a - b + c
        val prompt = if (addThenSub) "$a + $b − $c = ?" else "$a − $b + $c = ?"
        val distractors = buildNumericDistractors(answer, rng)
        val all = rng.shuffled(listOf(answer) + distractors)
        return QuickMathQuestion(
            categoryIt = "Catena Mentale",
            promptIt = prompt,
            options = all.map { it.toString() },
            correctIndex = all.indexOf(answer),
            explanationIt = "$prompt → $answer"
        )
    }

    private fun buildPracticalDiscountOrEstimate(level: Int, rng: Mulberry32): QuickMathQuestion {
        val percentages = if (level < 6) listOf(10, 20, 25, 50) else listOf(10, 15, 20, 25, 30)
        val pct = percentages[rng.nextInt(percentages.size)]
        val baseMultipliers = listOf(20, 40, 60, 80, 100, 120, 160, 200)
        val price = baseMultipliers[rng.nextInt(baseMultipliers.size)]
        val discount = (price * pct) / 100
        val finalPrice = price - discount
        val askFinal = rng.nextInt(2) == 0
        val answer = if (askFinal) finalPrice else discount
        val prompt = if (askFinal) {
            "Prezzo ${price}€ con sconto del $pct%: quanto paghi?"
        } else {
            "Quanto vale il $pct% di $price?"
        }
        val distractors = buildNumericDistractors(answer, rng, stepChoices = listOf(2, 4, 5, 10, -2, -4, -5, -10))
        val all = rng.shuffled(listOf(answer) + distractors)
        val suffix = if (askFinal) "€" else ""
        return QuickMathQuestion(
            categoryIt = "Sconti & Percentuali",
            promptIt = prompt,
            options = all.map { "$it$suffix" },
            correctIndex = all.indexOf(answer),
            explanationIt = "Il $pct% di $price è $discount${if (askFinal) ", quindi $price − $discount = ${finalPrice}€" else ""}."
        )
    }

    private fun buildQuickComparison(level: Int, rng: Mulberry32): QuickMathQuestion {
        val leftA = rng.nextInt(3, 8 + (level / 6).coerceAtMost(6))
        val leftB = rng.nextInt(4, 11 + (level / 8).coerceAtMost(5))
        val leftVal = leftA * leftB
        val rightA = rng.nextInt(12, 45)
        val offset = listOf(-7, -5, -3, 3, 5, 7)[rng.nextInt(6)]
        val rightB = (leftVal - rightA + offset).coerceAtLeast(4)
        val rightVal = rightA + rightB

        val prompt = "Quale espressione vale di PIÙ?"
        val leftLabel = "$leftA × $leftB"
        val rightLabel = "$rightA + $rightB"
        val options = listOf(leftLabel, rightLabel, "Sono uguali")
        val correctIdx = when {
            leftVal > rightVal -> 0
            rightVal > leftVal -> 1
            else -> 2
        }
        return QuickMathQuestion(
            categoryIt = "Stima Rapida",
            promptIt = prompt,
            options = options,
            correctIndex = correctIdx,
            explanationIt = "$leftLabel = $leftVal • $rightLabel = $rightVal"
        )
    }

    private fun buildNumericDistractors(
        answer: Int,
        rng: Mulberry32,
        stepChoices: List<Int> = listOf(-10, -4, -3, -2, -1, 1, 2, 3, 4, 10)
    ): List<Int> {
        val picked = linkedSetOf<Int>()
        val shuffledSteps = rng.shuffled(stepChoices)
        for (step in shuffledSteps) {
            val candidate = answer + step
            if (candidate != answer && candidate >= 0) {
                picked.add(candidate)
            }
            if (picked.size == 3) break
        }
        var fallback = 1
        while (picked.size < 3) {
            val c = abs(answer) + fallback
            if (c != answer) picked.add(c)
            fallback += 1
        }
        return picked.toList()
    }

    // Curated Italian Verbal Agility Bank (Synonyms, Odd-One-Out, Analogies)
    private val verbalBank: List<VerbalChallenge> = listOf(
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "EFFIMERO",
            options = listOf("Fugace", "Eterno", "Robusto", "Rigido"),
            correctIndex = 0,
            tipIt = "Effimero indica qualcosa di breve durata, passeggero o fugace."
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "PERSPICACE",
            options = listOf("Acuto", "Distratto", "Indeciso", "Silenzioso"),
            correctIndex = 0,
            tipIt = "Una mente perspicace coglie al volo dettagli e collegamenti sottili."
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "PRAGMATICO",
            options = listOf("Concreto", "Sognatore", "Astratto", "Esitante"),
            correctIndex = 0,
            tipIt = "Chi è pragmatico punta a soluzioni concrete e verificabili."
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "LUCIDO",
            options = listOf("Chiaro", "Confuso", "Opaco", "Smarrito"),
            correctIndex = 0,
            tipIt = "La lucidità mentale esprime chiarezza di analisi e calma."
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "TENACE",
            options = listOf("Perseverante", "Arrendevole", "Volubile", "Pigro"),
            correctIndex = 0,
            tipIt = "Tenacia significa costanza e perseveranza davanti agli ostacoli."
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Bussola", "Sestante", "Mappa", "Sinfonia"),
            correctIndex = 3,
            tipIt = "Bussola, sestante e mappa sono strumenti di orientamento; sinfonia appartiene alla musica."
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Sonetto", "Haiku", "Ode", "Teorema"),
            correctIndex = 3,
            tipIt = "Sonetto, haiku e ode sono forme poetiche; il teorema appartiene alla matematica."
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Empatia", "Ascolto", "Sintonizzazione", "Monologo"),
            correctIndex = 3,
            tipIt = "Empatia, ascolto e sintonizzazione implicano reciprocità; il monologo è a senso unico."
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Quercia", "Cipresso", "Betulla", "Granito"),
            correctIndex = 3,
            tipIt = "Quercia, cipresso e betulla sono alberi; il granito è una roccia."
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "ARCHITETTO : PROGETTO = REGISTA : ?",
            options = listOf("Film", "Martello", "Spettatore", "Biglietto"),
            correctIndex = 0,
            tipIt = "L'architetto concepisce il progetto così come il regista dirige e crea il film."
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "RADICE : ALBERO = FONDAMENTA : ?",
            options = listOf("Edificio", "Nuvola", "Finestra", "Strada"),
            correctIndex = 0,
            tipIt = "Le radici sostengono l'albero come le fondamenta sostengono l'edificio."
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "TERMOMETRO : TEMPERATURA = BAROMETRO : ?",
            options = listOf("Pressione", "Distanza", "Peso", "Velocità"),
            correctIndex = 0,
            tipIt = "Il barometro misura la pressione atmosferica."
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "SILENZIO : RUMORE = QUIETE : ?",
            options = listOf("Frenesia", "Calma", "Riposo", "Armonia"),
            correctIndex = 0,
            tipIt = "È una coppia di opposti: silenzio/rumore come quiete/frenesia."
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "SOBRIO",
            options = listOf("Misurato", "Eccessivo", "Chiassoso", "Sfarzoso"),
            correctIndex = 0,
            tipIt = "Sobrio indica equilibrio, misura ed essenzialità."
        )
    )

    fun generateVerbalRound(level: Int, seed: Int, roundCount: Int = 5): List<VerbalChallenge> {
        val rng = Mulberry32(seed xor (level * 6133))
        val selected = rng.shuffled(verbalBank).take(roundCount.coerceIn(1, verbalBank.size))
        return selected.map { ch ->
            val indexed = ch.options.mapIndexed { idx, txt -> idx to txt }
            val reordered = rng.shuffled(indexed)
            val newCorrect = reordered.indexOfFirst { it.first == ch.correctIndex }.coerceAtLeast(0)
            ch.copy(
                options = reordered.map { it.second },
                correctIndex = newCorrect
            )
        }
    }
}
