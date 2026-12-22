package com.example.engine

/**
 * Third Empathy game: "Radar del Tono" (tone-radar).
 * Unlike "Laboratorio Relazionale" (which asks what *you* should reply),
 * this game trains decoding the hidden emotional tone and real underlying need
 * behind everyday messages across work, friendship, family, and daily life.
 */
data class ToneOption(
    val id: String,
    val labelIt: String,
    val shortNeedIt: String
)

data class ToneScenario(
    val id: String,
    val contextIt: String,
    val messageIt: String,
    val channelIt: String,
    val options: List<ToneOption>,
    val correctIndex: Int,
    val insightIt: String,
    val minLevel: Int = 1
)

object ToneRadarEngine {

    private val scenarios: List<ToneScenario> = listOf(
        ToneScenario(
            id = "tr_work_ok_fine",
            contextIt = "Un collega che di solito propone alternative scrive dopo la call.",
            messageIt = "\"Tranquillo, ci penso io anche a questa parte stasera.\"",
            channelIt = "Chat di lavoro",
            options = listOf(
                ToneOption("overload", "Sovraccarico silenzioso", "Bisogno di aiuto"),
                ToneOption("pride", "Orgoglio personale", "Bisogno di visibilità"),
                ToneOption("relief", "Sollievo genuino", "Bisogno di leggerezza"),
                ToneOption("impatience", "Semplice fretta", "Bisogno di chiudere")
            ),
            correctIndex = 0,
            insightIt = "Quando una persona si carica spontaneamente lavoro extra a fine giornata senza dettagli, spesso sta mascherando fatica o timore di rallentare il team.",
            minLevel = 1
        ),
        ToneScenario(
            id = "tr_friend_cancel",
            contextIt = "Un'amica cancella la cena all'ultimo minuto per la seconda volta.",
            messageIt = "\"Scusa davvero, mi sento uno straccio oggi. Prometto che recupero.\"",
            channelIt = "Messaggio privato",
            options = listOf(
                ToneOption("guilt", "Senso di colpa e stanchezza", "Bisogno di comprensione"),
                ToneOption("anger", "Fastidio nascosto", "Bisogno di distanza"),
                ToneOption("boredom", "Scarso interesse", "Bisogno di novità"),
                ToneOption("irony", "Ironia pungente", "Bisogno di controllo")
            ),
            correctIndex = 0,
            insightIt = "La doppia scusa unita alla promessa di recupero indica desiderio di mantenere il legame unito a esaurimento di energie, non disinteresse.",
            minLevel = 1
        ),
        ToneScenario(
            id = "tr_family_short",
            contextIt = "Un genitore risponde mentre stai raccontando un cambio di progetto.",
            messageIt = "\"Mah, basta che tu sappia quello che fai.\"",
            channelIt = "Chiamata veloce",
            options = listOf(
                ToneOption("worry", "Preoccupazione protettiva", "Bisogno di rassicurazione"),
                ToneOption("indifference", "Indifferenza totale", "Bisogno di autonomia"),
                ToneOption("envy", "Invidia", "Bisogno di rivalsa"),
                ToneOption("cheer", "Fiducia piena", "Bisogno di entusiasmo")
            ),
            correctIndex = 0,
            insightIt = "Frasi caute e sbrigative in famiglia nascondono spesso ansia per la tua sicurezza, espressa in modo indiretto per non sembrare invadenti.",
            minLevel = 1
        ),
        ToneScenario(
            id = "tr_partner_fine",
            contextIt = "A casa, dopo una giornata intensa, chiedi se c'è qualcosa che non va.",
            messageIt = "\"Niente, è tutto a posto. Pensavo solo a un po' di cose.\"",
            channelIt = "Di persona",
            options = listOf(
                ToneOption("withdrawal", "Chiusura per elaborare", "Spazio senza pressioni"),
                ToneOption("joy", "Serenità completa", "Condivisione festosa"),
                ToneOption("competition", "Spirito competitivo", "Confronto diretto"),
                ToneOption("mockery", "Sarcasmo leggero", "Alleggerire la tensione")
            ),
            correctIndex = 0,
            insightIt = "Dire «pensavo solo a un po' di cose» è un segnale di bisogno di tempo: forzare subito una risposta spesso fa chiudere ulteriormente l'altro.",
            minLevel = 1
        ),
        ToneScenario(
            id = "tr_team_credit",
            contextIt = "Dopo una presentazione andata bene, una collega sorride poco.",
            messageIt = "\"Beh, l'importante è che il cliente sia contento del risultato.\"",
            channelIt = "Riunione",
            options = listOf(
                ToneOption("recognition", "Mancato riconoscimento", "Essere valorizzata"),
                ToneOption("fear", "Paura del giudizio", "Sicurezza operativa"),
                ToneOption("rush", "Voler cambiare argomento", "Chiudere in fretta"),
                ToneOption("confidence", "Sicurezza assoluta", "Nuove sfide")
            ),
            correctIndex = 0,
            insightIt = "Spostare l'attenzione solo sul risultato esterno, abbassando il tono, può segnalare che la persona sente poco riconosciuto il proprio contributo.",
            minLevel = 1
        ),
        ToneScenario(
            id = "tr_new_hire_hesitation",
            contextIt = "Un nuovo arrivato in team risponde a una tua consegna.",
            messageIt = "\"Credo di aver capito… magari ti mando una bozza prima di sera.\"",
            channelIt = "Email interna",
            options = listOf(
                ToneOption("uncertainty", "Esitazione e timore di sbagliare", "Chiarezza sulle priorità"),
                ToneOption("stubborn", "Ostinazione", "Totale libertà"),
                ToneOption("criticism", "Critica implicita", "Rifare la consegna"),
                ToneOption("excite", "Entusiasmo sfrenato", "Più responsabilità")
            ),
            correctIndex = 0,
            insightIt = "I puntini di sospensione e l'offerta anticipata di una bozza mostrano ricerca di conferma su cosa sia davvero prioritario.",
            minLevel = 2
        ),
        ToneScenario(
            id = "tr_group_joke",
            contextIt = "In un gruppo di amici qualcuno viene preso in giro bonariamente per un ritardo.",
            messageIt = "\"Haha sì certo, sono sempre il solito disastro.\"",
            channelIt = "Gruppo chat",
            options = listOf(
                ToneOption("embarrassment", "Imbarazzo mascherato da ironia", "Essere alleggerito"),
                ToneOption("anger_open", "Rabbia esplosiva", "Interrompere il gruppo"),
                ToneOption("apathy", "Totale apatia", "Cambiare chat"),
                ToneOption("brag", "Autocompiacimento", "Attenzione centrale")
            ),
            correctIndex = 0,
            insightIt = "L'autoironia rigida («sempre il solito») spesso copre un disagio reale quando le battute si ripetono davanti agli altri.",
            minLevel = 2
        ),
        ToneScenario(
            id = "tr_manager_delay",
            contextIt = "Chiedi un aggiornamento su un'approvazione ferma da giorni.",
            messageIt = "\"Sì, l'ho vista. Ti faccio sapere appena riesco.\"",
            channelIt = "Chat di lavoro",
            options = listOf(
                ToneOption("overwhelm", "Priorità compresse / rinvio", "Una scelta semplice"),
                ToneOption("rejection", "Rifiuto definitivo", "Chiudere il progetto"),
                ToneOption("delight", "Ottimo riscontro", "Avvio immediato"),
                ToneOption("suspicion", "Sospetto personale", "Difesa formale")
            ),
            correctIndex = 0,
            insightIt = "Riconoscere di aver visto il messaggio senza sbilanciarsi indica spesso sovraccarico decisionale: proporre un «sì/no» rapido aiuta entrambi.",
            minLevel = 2
        ),
        ToneScenario(
            id = "tr_friend_news",
            contextIt = "Racconti un piccolo successo personale a un amico in un periodo complicato.",
            messageIt = "\"Grande, davvero contento per te! Io invece qui solite rogne.\"",
            channelIt = "Nota vocale",
            options = listOf(
                ToneOption("mixed", "Gioia sincera ma fatica personale", "Ascolto reciproco"),
                ToneOption("hostile", "Ostilità aperta", "Prendere le distanze"),
                ToneOption("bored", "Noia profonda", "Cambiare discorso"),
                ToneOption("detached", "Freddezza calcolata", "Silenzio")
            ),
            correctIndex = 0,
            insightIt = "Riconoscere il successo dell'altro e poi abbassare il tono sul proprio vissuto è un invito discreto a condividere anche un po' della sua fatica.",
            minLevel = 2
        ),
        ToneScenario(
            id = "tr_neighbor_note",
            contextIt = "Il vicino incrocia te e la tua bici nell'androne.",
            messageIt = "\"Certo che con tutte queste cose qui passare diventa un'impresa.\"",
            channelIt = "Di persona",
            options = listOf(
                ToneOption("boundary", "Fastidio per uno spazio condiviso", "Rispetto e accordo"),
                ToneOption("joke_light", "Battuta complice", "Ridere insieme"),
                ToneOption("gratitude", "Gratitudine", "Aiuto reciproco"),
                ToneOption("shyness", "Timidezza", "Evitare il contatto")
            ),
            correctIndex = 0,
            insightIt = "Anche quando è espressa in modo indiretto, la frase segnala un confine pratico superato: riconoscerlo subito evita escalation inutili.",
            minLevel = 2
        ),
        ToneScenario(
            id = "tr_client_budget",
            contextIt = "Un cliente riceve la proposta economica rivista.",
            messageIt = "\"Interessante, però dobbiamo capire bene cosa entra davvero subito.\"",
            channelIt = "Videochiamata",
            options = listOf(
                ToneOption("prudence", "Cautela sul rischio/valore", "Priorità chiare e graduali"),
                ToneOption("fury", "Contrarietà totale", "Annullare l'accordo"),
                ToneOption("disinterest", "Scarsa attenzione", "Rimandare tutto"),
                ToneOption("flattery", "Compiacenza", "Conferma immediata")
            ),
            correctIndex = 0,
            insightIt = "Chiedere «cosa entra subito» raramente è un rifiuto: esprime il bisogno di ridurre l'incertezza procedendo per fasi verificabili.",
            minLevel = 3
        ),
        ToneScenario(
            id = "tr_sibling_help",
            contextIt = "Proponi a un fratello una soluzione per un impegno familiare.",
            messageIt = "\"Fai sempre finta che sia tutto semplice per gli altri.\"",
            channelIt = "Messaggio",
            options = listOf(
                ToneOption("unheard", "Sentirsi sminuito nello sforzo", "Validazione della fatica"),
                ToneOption("playful", "Tono scherzoso", "Sdrammatizzare"),
                ToneOption("grateful", "Ringraziamento cauto", "Delega immediata"),
                ToneOption("calm", "Equilibrio sereno", "Pianificazione tecnica")
            ),
            correctIndex = 0,
            insightIt = "Quando una risposta colpisce sul piano personale, il bisogno sottostante è quasi sempre veder riconosciuta la difficoltà reale che si sta affrontando.",
            minLevel = 3
        ),
        ToneScenario(
            id = "tr_mentor_feedback",
            contextIt = "Un collega esperto commenta il tuo lavoro prima della consegna.",
            messageIt = "\"La direzione è buona, ma qui ti fidi troppo che leggano tutto.\"",
            channelIt = "Revisione scritta",
            options = listOf(
                ToneOption("constructive", "Cura costruttiva per l'efficacia", "Sintesi più leggibile"),
                ToneOption("sabotage", "Svalutazione personale", "Abbandonare il testo"),
                ToneOption("envy_alt", "Rivalità accesa", "Scontro aperto"),
                ToneOption("fluff", "Commento superficiale", "Nessuna modifica")
            ),
            correctIndex = 0,
            insightIt = "Validare la direzione e indicare un rischio concreto dal punto di vista del lettore è una critica tecnica orientata al tuo successo.",
            minLevel = 3
        ),
        ToneScenario(
            id = "tr_team_silence",
            contextIt = "Hai appena cambiato una scadenza e un membro del team risponde con un solo pollice in su.",
            messageIt = "\"👍\"",
            channelIt = "Chat di gruppo",
            options = listOf(
                ToneOption("resigned", "Accettazione fredda o rassegnata", "Verifica reale dell'impatto"),
                ToneOption("celebrate", "Entusiasmo pieno", "Nuove responsabilità"),
                ToneOption("confused", "Totale incomprensione", "Ripetere tutto"),
                ToneOption("grateful_big", "Gratitudine esplicita", "Premio")
            ),
            correctIndex = 0,
            insightIt = "Di fronte a un cambio di programma scomodo, una reazione minima spesso segnala rassegnazione o timore di esprimere disaccordo in pubblico.",
            minLevel = 3
        ),
        ToneScenario(
            id = "tr_friend_thanks",
            contextIt = "Dopo aver ascoltato un amico per un'ora senza interromperlo.",
            messageIt = "\"Non so come ringraziarti, mi sento già molto meno solo.\"",
            channelIt = "Messaggio serale",
            options = listOf(
                ToneOption("relief_bond", "Sollievo emotivo e fiducia", "Presenza e vicinanza"),
                ToneOption("formal", "Cortesia distante", "Chiudere la conversazione"),
                ToneOption("sarcasm", "Ironia amara", "Evitare il tema"),
                ToneOption("impatience_alt", "Impazienza", "Soluzioni rapide")
            ),
            correctIndex = 0,
            insightIt = "Quando qualcuno nomina il sentirsi «meno solo», la vera efficacia è arrivata dalla presenza e dall'ascolto, non da consigli pratici.",
            minLevel = 1
        ),
        ToneScenario(
            id = "tr_colleague_idea",
            contextIt = "Durante un brainstorming qualcuno abbassa lo sguardo mentre espone un'idea.",
            messageIt = "\"Forse è una sciocchezza, lasciate perdere…\"",
            channelIt = "Riunione",
            options = listOf(
                ToneOption("vulnerability", "Vulnerabilità creativa", "Incoraggiamento sicuro"),
                ToneOption("manipulation", "Manipolazione fredda", "Controllo del gruppo"),
                ToneOption("disdain", "Disprezzo verso il team", "Abbandonare il tavolo"),
                ToneOption("boredom_alt", "Stanchezza da riunione", "Pausa caffè")
            ),
            correctIndex = 0,
            insightIt = "Minimizzare la propria idea prima ancora di finirla nasce spesso dal timore di essere giudicati: accoglierla con curiosità sblocca il contributo.",
            minLevel = 2
        )
    )

    fun allScenarios(): List<ToneScenario> = scenarios

    fun selectRounds(level: Int, seed: Int, count: Int = 5): List<ToneScenario> {
        val safeCount = count.coerceIn(1, scenarios.size)
        val rng = Mulberry32(seed)
        val eligible = scenarios.filter { it.minLevel <= level.coerceIn(1, 3) }
            .ifEmpty { scenarios }
        val pool = (if (eligible.size >= safeCount) eligible else scenarios).toMutableList()

        // Deterministic Fisher-Yates shuffle
        for (i in pool.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = pool[i]
            pool[i] = pool[j]
            pool[j] = tmp
        }

        // Also deterministically shuffle options inside each scenario while tracking correctIndex
        return pool.take(safeCount).map { scenario ->
            val indexed = scenario.options.mapIndexed { idx, opt -> idx to opt }.toMutableList()
            for (i in indexed.lastIndex downTo 1) {
                val j = rng.nextInt(i + 1)
                val tmp = indexed[i]
                indexed[i] = indexed[j]
                indexed[j] = tmp
            }
            val newCorrectIndex = indexed.indexOfFirst { it.first == scenario.correctIndex }
            scenario.copy(
                options = indexed.map { it.second },
                correctIndex = newCorrectIndex
            )
        }
    }

    fun calculateScore(
        correctCount: Int,
        totalCount: Int,
        avgReactionMs: Int,
        level: Int
    ): Int {
        if (totalCount <= 0 || correctCount <= 0) return 0
        val accuracyRatio = correctCount.toFloat() / totalCount.toFloat()
        // Empathy values thoughtful reading over rushing: ~90% accuracy, ~10% gentle pace & level bonus.
        val base = accuracyRatio * 900f
        val speedBonus = when {
            avgReactionMs <= 4500 -> 60f
            avgReactionMs <= 9000 -> 45f
            avgReactionMs <= 15000 -> 30f
            else -> 15f
        }
        val levelBonus = (level.coerceIn(1, 5) - 1) * 10f
        return (base + speedBonus + levelBonus).toInt().coerceIn(0, 1000)
    }
}
