package com.example.engine

import kotlin.math.abs

/**
 * Practical Everyday Brain Games ("Calcolo Lampo" & "Bussola Lessicale").
 * Pure deterministic procedural engines backed by Mulberry32.
 * Expanded to 42 curated Italian verbal agility items with difficulty tiering.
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
    val tipIt: String,
    val advancedTier: Boolean = false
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

    // 42 Curated Italian Verbal Agility Bank (14 Synonyms + 14 Odd-One-Out + 14 Analogies)
    private val verbalBank: List<VerbalChallenge> = listOf(
        // --- SINONIMI PRECISI (14) ---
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
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "SOBRIO",
            options = listOf("Misurato", "Eccessivo", "Chiassoso", "Sfarzoso"),
            correctIndex = 0,
            tipIt = "Sobrio indica equilibrio, misura ed essenzialità."
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "CONCISO",
            options = listOf("Sintetico", "Prolisso", "Vago", "Ripetitivo"),
            correctIndex = 0,
            tipIt = "Un discorso conciso esprime l'essenziale in poche parole chiare."
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "DUTTILE",
            options = listOf("Flessibile", "Fragile", "Inflessibile", "Statico"),
            correctIndex = 0,
            tipIt = "Duttile indica capacità di adattarsi e modellarsi con facilità."
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "IMPARZIALE",
            options = listOf("Equo", "Di parte", "Severo", "Indifferente"),
            correctIndex = 0,
            tipIt = "Chi è imparziale giudica con equità, senza favoritismi."
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "LUNGIMIRANTE",
            options = listOf("Previdente", "Impulsivo", "Miope", "Affrettato"),
            correctIndex = 0,
            tipIt = "Lungimirante significa guardare lontano e anticipare gli effetti futuri.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "ELOQUENTE",
            options = listOf("Espressivo", "Esitante", "Sbrigativo", "Taciturno"),
            correctIndex = 0,
            tipIt = "Eloquente descrive chi parla o comunica con forza, chiarezza ed espressività.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "METICOLOSO",
            options = listOf("Scrupoloso", "Sbrigativo", "Approssimativo", "Distaccato"),
            correctIndex = 0,
            tipIt = "Meticoloso indica cura scrupolosa per ogni minimo particolare.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "EQUANIME",
            options = listOf("Sereno", "Agitato", "Rancoroso", "Inquieto"),
            correctIndex = 0,
            tipIt = "Equanime indica padronanza di sé e serenità anche nelle situazioni difficili.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Sinonimo Preciso",
            promptIt = "Quale parola è il sinonimo più preciso di:",
            focusWordIt = "PERENTORIO",
            options = listOf("Categorico", "Dubbioso", "Facoltativo", "Morbido"),
            correctIndex = 0,
            tipIt = "Perentorio significa categorico, definitivo e non negoziabile.",
            advancedTier = true
        ),

        // --- TROVA L'INTRUSO (14) ---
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
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Violino", "Violoncello", "Viola", "Flauto"),
            correctIndex = 3,
            tipIt = "Violino, violoncello e viola sono strumenti ad arco; il flauto è a fiato."
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Mercurio", "Venere", "Marte", "Sirio"),
            correctIndex = 3,
            tipIt = "Mercurio, Venere e Marte sono pianeti; Sirio è una stella."
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Acquerello", "Affresco", "Tempera", "Scultura"),
            correctIndex = 3,
            tipIt = "Acquerello, affresco e tempera sono tecniche pittoriche; la scultura è arte plastica tridimensionale."
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Timo", "Rosmarino", "Salvia", "Zenzero"),
            correctIndex = 3,
            tipIt = "Timo, rosmarino e salvia sono erbe aromatiche a foglia; lo zenzero è una radice (rizoma)."
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Metafora", "Similitudine", "Iperbole", "Sillogismo"),
            correctIndex = 3,
            tipIt = "Metafora, similitudine e iperbole sono figure retoriche; il sillogismo è una forma di ragionamento logico.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Tundra", "Savana", "Taiga", "Faglia"),
            correctIndex = 3,
            tipIt = "Tundra, savana e taiga sono biomi terrestri; la faglia è una frattura geologica.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Barocco", "Gotico", "Rinascimento", "Esametro"),
            correctIndex = 3,
            tipIt = "Barocco, Gotico e Rinascimento sono stili artistici/architettonici; l'esametro è un verso poetico.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Deduzione", "Induzione", "Abduzione", "Allitterazione"),
            correctIndex = 3,
            tipIt = "Deduzione, induzione e abduzione sono inferenze logiche; l'allitterazione è una figura sonora.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Sinapsi", "Assone", "Dendrite", "Alveolo"),
            correctIndex = 3,
            tipIt = "Sinapsi, assone e dendrite appartengono ai neuroni; l'alveolo appartiene ai polmoni.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Trova l'Intruso",
            promptIt = "Individua la parola che NON appartiene allo stesso campo semantico:",
            focusWordIt = "SCARTO SEMANTICO",
            options = listOf("Grecale", "Maestrale", "Scirocco", "Marea"),
            correctIndex = 3,
            tipIt = "Grecale, Maestrale e Scirocco sono venti del Mediterraneo; la marea è un moto del mare."
        ),

        // --- ANALOGIE VERBALI (14) ---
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
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "SCALPELLO : SCULTORE = PENNELLO : ?",
            options = listOf("Pittore", "Tela", "Museo", "Cornice"),
            correctIndex = 0,
            tipIt = "Relazione strumento → artigiano: scalpello per lo scultore, pennello per il pittore."
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "PROLOGO : INIZIO = EPILOGO : ?",
            options = listOf("Fine", "Trama", "Capitolo", "Indice"),
            correctIndex = 0,
            tipIt = "Il prologo introduce l'opera, l'epilogo ne segna la conclusione."
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "FARO : NAVE = SEMAFORO : ?",
            options = listOf("Automobile", "Porto", "Asfalto", "Motore"),
            correctIndex = 0,
            tipIt = "Il faro guida e regola la rotta delle navi come il semaforo regola il transito delle auto."
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "CHIRURGO : BISTURI = DIRETTORE D'ORCHESTRA : ?",
            options = listOf("Bacchetta", "Platea", "Sipario", "Biglietteria"),
            correctIndex = 0,
            tipIt = "Relazione professionista → strumento di precisione caratteristico."
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "SEME : RACCOLTO = CAUSA : ?",
            options = listOf("Effetto", "Terreno", "Pioggia", "Stagione"),
            correctIndex = 0,
            tipIt = "Il seme genera il raccolto così come la causa genera l'effetto."
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "ATLANTE : MAPPE = ANTOLOGIA : ?",
            options = listOf("Brani", "Bussola", "Pianeti", "Numeri"),
            correctIndex = 0,
            tipIt = "L'atlante raccoglie mappe, l'antologia raccoglie testi o brani scelti.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "IPOTESI : ESPERIMENTO = BOZZA : ?",
            options = listOf("Revisione", "Conclusione", "Copertina", "Archivio"),
            correctIndex = 0,
            tipIt = "L'ipotesi si verifica con l'esperimento così come la bozza si affina con la revisione.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "CATALIZZATORE : REAZIONE = STIMOLO : ?",
            options = listOf("Risposta", "Ostacolo", "Pausa", "Silenzio"),
            correctIndex = 0,
            tipIt = "Il catalizzatore accelera una reazione così come lo stimolo innesca una risposta.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "PRISMA : LUCE = FILTRO : ?",
            options = listOf("Liquido", "Ombra", "Specchio", "Suono"),
            correctIndex = 0,
            tipIt = "Il prisma separa le componenti della luce, il filtro separa le impurità di un liquido.",
            advancedTier = true
        ),
        VerbalChallenge(
            categoryIt = "Analogia Verbale",
            promptIt = "Completa l'analogia logica:",
            focusWordIt = "MEMORIA : OBLIO = ATTENZIONE : ?",
            options = listOf("Distrazione", "Calma", "Concentrazione", "Curiosità"),
            correctIndex = 0,
            tipIt = "Coppia di opposti cognitivi: memoria/oblio come attenzione/distrazione."
        )
    )

    val totalVerbalBankSize: Int get() = verbalBank.size

    fun generateVerbalRound(level: Int, seed: Int, roundCount: Int = 5): List<VerbalChallenge> {
        val rng = Mulberry32(seed xor (level * 6133))
        val pool = if (level <= 3) {
            verbalBank.filter { !it.advancedTier }
        } else {
            verbalBank
        }
        val selected = rng.shuffled(pool).take(roundCount.coerceIn(1, pool.size))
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
