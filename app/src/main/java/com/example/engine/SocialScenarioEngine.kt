package com.example.engine

/**
 * Idea #1: Real-life Empathy & Social Intelligence micro-scenarios engine.
 * Covers Negotiation, Team Conflict, Message Subtext, and Active Listening under stress.
 */
data class SocialOption(
    val text: String,
    val score: Int, // 100 = optimal empathic + constructive, 60 = partial, 20 = friction/avoidant
    val feedbackIt: String
)

data class SocialScenario(
    val id: String,
    val categoryIt: String,
    val contextIt: String,
    val quoteIt: String,
    val options: List<SocialOption>,
    val bestIndex: Int,
    val insightIt: String
)

object SocialScenarioEngine {

    private val scenarios: List<SocialScenario> = listOf(
        SocialScenario(
            id = "subtext_late_reply",
            categoryIt = "Sottotesto nei Messaggi",
            contextIt = "Un collega che di solito è molto espansivo risponde alla tua proposta con un secco: \"Va bene, fai pure come credi.\"",
            quoteIt = "\"Va bene, fai pure come credi.\"",
            options = listOf(
                SocialOption(
                    text = "Chiedi con calma: \"Sento che c'è qualcosa che non ti convince del tutto: vuoi dirmi il tuo punto di vista?\"",
                    score = 100,
                    feedbackIt = "Apre uno spazio sicuro senza mettersi sulla difensiva e riconosce il sottotesto emotivo."
                ),
                SocialOption(
                    text = "Rispondi \"Perfetto, allora procedo subito!\" e ignori il tono.",
                    score = 35,
                    feedbackIt = "Evita il confronto immediato ma lascia accumulare risentimento nascosto."
                ),
                SocialOption(
                    text = "Scrivi \"Perché rispondi così male? Se hai un problema dillo.\"",
                    score = 15,
                    feedbackIt = "Alza immediatamente il conflitto mettendo l'altra persona sulla difensiva."
                ),
                SocialOption(
                    text = "Non rispondi per tutto il giorno finché non si fa sentire lui.",
                    score = 20,
                    feedbackIt = "Il silenzio punitivo amplifica l'incomprensione anziché chiarirla."
                )
            ),
            bestIndex = 0,
            insightIt = "Quando il tono di un messaggio cambia bruscamente, validare la percezione con curiosità disinnesca il conflitto passivo-aggressivo."
        ),
        SocialScenario(
            id = "team_interruption",
            categoryIt = "Conflitto in Team",
            contextIt = "Durante una riunione, un collega interrompe per la terza volta una persona più timida del gruppo.",
            quoteIt = "\"Sì sì ho capito, ma sentite la mia idea che facciamo prima...\"",
            options = listOf(
                SocialOption(
                    text = "Intervieni con tono sereno: \"Interessante, ci arriviamo subito! Prima lasciamo finire il ragionamento di Marta.\"",
                    score = 100,
                    feedbackIt = "Protegge chi parla senza umiliare chi ha interrotto, mantenendo l'equilibrio del gruppo."
                ),
                SocialOption(
                    text = "Lo zittisci bruscamente davanti a tutti: \"Smettila di parlare sopra agli altri!\"",
                    score = 30,
                    feedbackIt = "Ferma l'interruzione ma crea imbarazzo collettivo e tensione."
                ),
                SocialOption(
                    text = "Resti in silenzio per evitare tensioni e mandi un messaggio a Marta dopo.",
                    score = 55,
                    feedbackIt = "Gentile privatamente, ma lascia che la dinamica squilibrata continui in riunione."
                ),
                SocialOption(
                    text = "Cambi argomento rapidamente per superare il momento.",
                    score = 20,
                    feedbackIt = "Invalida indirettamente il contributo di chi stava parlando."
                )
            ),
            bestIndex = 0,
            insightIt = "La leadership empatica integra fermezza e rispetto: riconosce l'entusiasmo di chi interrompe e restituisce parola a chi è stato tagliato fuori."
        ),
        SocialScenario(
            id = "negotiation_deadline",
            categoryIt = "Negoziazione",
            contextIt = "Il tuo responsabile ti chiede alle 17:30 un lavoro urgente per domattina, ma hai già due consegne critiche.",
            quoteIt = "\"Mi serve assolutamente entro le 9:00 di domani, ce la fai vero?\"",
            options = listOf(
                SocialOption(
                    text = "Esponi le priorità in modo trasparente: \"Posso consegnarlo entro le 9:00 se spostiamo una delle due consegne in corso: quale preferisci prioritizzare?\"",
                    score = 100,
                    feedbackIt = "Mostra collaborazione concreta e rende visibile il compromesso senza dire un no sterile."
                ),
                SocialOption(
                    text = "Dici \"Sì certo\" e lavori fino a mezzanotte pur di non deluderlo.",
                    score = 35,
                    feedbackIt = "Nel breve periodo evita l'attrito, ma porta a esaurimento e qualità più bassa."
                ),
                SocialOption(
                    text = "Rispondi \"Impossibile, chiedi a qualcun altro.\"",
                    score = 20,
                    feedbackIt = "Chiusura netta che non offre alternative e irrigidisce il rapporto."
                ),
                SocialOption(
                    text = "Accetti senza confermare l'orario e speri che non controlli alle 9:00.",
                    score = 15,
                    feedbackIt = "Mancanza di chiarezza che danneggia la fiducia reciproca."
                )
            ),
            bestIndex = 0,
            insightIt = "Negoziare con assertività significa trasformare un 'no' in una scelta condivisa sulle priorità."
        ),
        SocialScenario(
            id = "listening_friend_stress",
            categoryIt = "Ascolto Attivo",
            contextIt = "Un amico ti racconta sfinito di aver sbagliato una presentazione importante e si sente incapace.",
            quoteIt = "\"Ho fatto una figuraccia tremenda, non sono proprio portato per queste cose.\"",
            options = listOf(
                SocialOption(
                    text = "Validi lo stato emotivo prima di dare consigli: \"Capisco quanto ti bruci adesso dopo tutto l'impegno che ci avevi messo. Vuoi sfogarti un po' o rivediamo insieme com'è andata?\"",
                    score = 100,
                    feedbackIt = "Riconosce il dolore del momento e lascia all'amico il controllo sul tipo di supporto desiderato."
                ),
                SocialOption(
                    text = "Minim subito: \"Ma dai, non è successo niente, domani non se lo ricorda nessuno!\"",
                    score = 40,
                    feedbackIt = "Intenzione buona, ma spesso fa sentire l'altro incompreso o sminuito."
                ),
                SocialOption(
                    text = "Passi subito alle soluzioni: \"Avresti dovuto preparare meno slide e fare prove allo specchio.\"",
                    score = 25,
                    feedbackIt = "Consigli non richiesti a caldo suonano come un giudizio ulteriore."
                ),
                SocialOption(
                    text = "Racconti una tua esperienza peggiore per tirarlo su.",
                    score = 45,
                    feedbackIt = "Sposta il riflettore su di te proprio quando l'altro ha bisogno di essere ascoltato."
                )
            ),
            bestIndex = 0,
            insightIt = "Nell'ascolto attivo, la validazione emotiva viene sempre prima del problem-solving."
        ),
        SocialScenario(
            id = "family_unsolicited_advice",
            categoryIt = "Confini & Famiglia",
            contextIt = "A pranzo in famiglia un parente critica ancora una volta le tue scelte lavorative davanti a tutti.",
            quoteIt = "\"Alla tua età io avevo già un posto fisso, secondo me stai perdendo tempo.\"",
            options = listOf(
                SocialOption(
                    text = "Riconosci l'intenzione ma poni un confine calmo: \"So che lo dici perché tieni a me, però su questo percorso sono sereno e preferisco goderci il pranzo.\"",
                    score = 100,
                    feedbackIt = "Disarma l'attacco riconoscendo la preoccupazione di fondo e chiude il tema con eleganza."
                ),
                SocialOption(
                    text = "Rispondi a tono criticando le sue scelte di vita.",
                    score = 15,
                    feedbackIt = "Trasforma il pranzo in una guerra di difese reciproche."
                ),
                SocialOption(
                    text = "Ti giustifichi per venti minuti elencando tutti i tuoi risultati.",
                    score = 45,
                    feedbackIt = "Entri nel ruolo di chi deve ottenere approvazione, alimentando il dibattito."
                ),
                SocialOption(
                    text = "Fai finta di niente ma poi resti cupo per tutto il pomeriggio.",
                    score = 30,
                    feedbackIt = "Assorbi la frustrazione senza esprimere un confine sano."
                )
            ),
            bestIndex = 0,
            insightIt = "Un confine sano non ha bisogno di rabbia: unisce gratitudine per l'intenzione e chiarezza sul proprio spazio."
        ),
        SocialScenario(
            id = "feedback_defensive_peer",
            categoryIt = "Feedback Costruttivo",
            contextIt = "Devi segnalare a un compagno di progetto che la sua parte contiene diversi errori prima della consegna.",
            quoteIt = "\"Ho appena caricato la versione finale, per me è pronta!\"",
            options = listOf(
                SocialOption(
                    text = "Parti dai punti solidi e offri supporto mirato: \"Ottima struttura generale! Ho notato 3 dettagli nei dati che rischiano di confondere: li sistemiamo insieme in 10 minuti?\"",
                    score = 100,
                    feedbackIt = "Separa la persona dall'errore e trasforma la correzione in lavoro di squadra."
                ),
                SocialOption(
                    text = "Scrivi in chat di gruppo: \"Ci sono troppi errori, così non si può consegnare.\"",
                    score = 15,
                    feedbackIt = "Esporre l'errore in pubblico genera vergogna e chiusura difensiva."
                ),
                SocialOption(
                    text = "Rifai tutta la sua parte di nascosto senza dirgli nulla.",
                    score = 35,
                    feedbackIt = "Salva la consegna ma toglie fiducia e non aiuta l'altro a crescere."
                ),
                SocialOption(
                    text = "Consegni tutto così com'è per non creare imbarazzo.",
                    score = 20,
                    feedbackIt = "Evita il disagio breve ma danneggia il risultato comune."
                )
            ),
            bestIndex = 0,
            insightIt = "Un feedback efficace si concentra sui fatti specifici, si dà in privato e usa il 'noi' per orientarsi alla soluzione."
        ),
        SocialScenario(
            id = "study_group_overload",
            categoryIt = "Negoziazione",
            contextIt = "In un gruppo di studio, due persone si stanno defilando e quasi tutto il lavoro sta ricadendo su di te.",
            quoteIt = "\"Scusa questa settimana siamo pienissimi, riesci ad andare avanti tu?\"",
            options = listOf(
                SocialOption(
                    text = "Proponi una divisione chiara e sostenibile: \"Capisco il periodo intenso; io posso curare la parte 1 entro giovedì, voi quale sezione riuscite a prendere entro sabato?\"",
                    score = 100,
                    feedbackIt = "Riconosce il vincolo altrui ma rimette la responsabilità condivisa sul tavolo con scadenze concrete."
                ),
                SocialOption(
                    text = "Accetti tutto e poi ti lamenti con il docente all'ultimo momento.",
                    score = 20,
                    feedbackIt = "Manca comunicazione diretta e rompe la fiducia del gruppo."
                ),
                SocialOption(
                    text = "Abbandoni la chat senza avvisare.",
                    score = 15,
                    feedbackIt = "Reazione impulsiva che blocca il progetto anche per te."
                ),
                SocialOption(
                    text = "Fai metà lavoro in fretta sperando che qualcuno intervenga.",
                    score = 35,
                    feedbackIt = "Senza accordi espliciti ognuno suppone che se ne occupi qualcun altro."
                )
            ),
            bestIndex = 0,
            insightIt = "Nelle collaborazioni sbilanciate, definire compiti piccoli e scadenze esplicite riattiva la responsabilità reciproca."
        ),
        SocialScenario(
            id = "subtext_overwhelmed_partner",
            categoryIt = "Sottotesto Emotivo",
            contextIt = "Una persona a te vicina rientra a casa stanca e reagisce in modo brusco solo perché hai lasciato una tazza sul tavolo.",
            quoteIt = "\"Possibile che debba sempre pensare a tutto io in questa casa?!\"",
            options = listOf(
                SocialOption(
                    text = "Leggi oltre la tazza e accogli la stanchezza: \"Sistemo subito. Mi sembri davvero a pezzi stasera, è stata una giornata pesante?\"",
                    score = 100,
                    feedbackIt = "Riconosce che la reazione è legata al carico accumulato e abbassa immediatamente la tensione."
                ),
                SocialOption(
                    text = "Ribatti punto per punto: \"È solo una tazza, ieri ho lavato io tutti i piatti!\"",
                    score = 25,
                    feedbackIt = "La contabilità dei torti sposta il focus dal bisogno reale alla gara di chi ha ragione."
                ),
                SocialOption(
                    text = "Alzi gli occhi al cielo e te ne vai nell'altra stanza.",
                    score = 15,
                    feedbackIt = "Il disprezzo non verbale è uno dei segnali che più danneggiano la connessione."
                ),
                SocialOption(
                    text = "Chiedi scusa meccanicamente ma resti freddo per tutta la sera.",
                    score = 40,
                    feedbackIt = "Spegne la discussione superficialmente ma lascia distanza emotiva."
                )
            ),
            bestIndex = 0,
            insightIt = "Quando una reazione è sproporzionata al dettaglio, quasi sempre segnala un sovraccarico emotivo precedente."
        ),
        SocialScenario(
            id = "apology_genuine",
            categoryIt = "Riparazione Relazionale",
            contextIt = "Ti accorgi di aver dimenticato un appuntamento importante con un amico che ti ha aspettato mezz'ora.",
            quoteIt = "\"Ti ho aspettato 30 minuti fuori al freddo, poi sono tornato a casa.\"",
            options = listOf(
                SocialOption(
                    text = "Assumi piena responsabilità senza scuse: \"Mi dispiace davvero tanto, hai ragione a essere arrabbiato. Ho gestito male l'orario: posso farmi perdonare offrendoti il prossimo caffè quando preferisci?\"",
                    score = 100,
                    feedbackIt = "Scusa autentica: valida il disagio dell'altro, evita giustificazioni e propone una riparazione concreta."
                ),
                SocialOption(
                    text = "Ti difendi subito: \"Eh ma avevo mille cose da fare, potevi chiamarmi anche tu!\"",
                    score = 15,
                    feedbackIt = "Ribaltare la colpa su chi ha subito il torto distrugge la fiducia."
                ),
                SocialOption(
                    text = "Scherzi per sdrammatizzare: \"Dai così hai fatto due passi all'aria aperta!\"",
                    score = 20,
                    feedbackIt = "L'ironia fuori luogo fa sentire l'altro non rispettato."
                ),
                SocialOption(
                    text = "Scrivi solo \"Scusa\" e sparisci per una settimana per l'imbarazzo.",
                    score = 40,
                    feedbackIt = "L'evitamento prolunga la frattura invece di ripararla."
                )
            ),
            bestIndex = 0,
            insightIt = "Una scusa riparatrice ha tre elementi: riconoscimento dell'impatto, assunzione di responsabilità e gesto concreto di recupero."
        ),
        SocialScenario(
            id = "senior_digital_patience",
            categoryIt = "Empatia Intergenerazionale",
            contextIt = "Un familiare più anziano si sente in imbarazzo perché ti chiede per la terza volta come inviare una foto dallo smartphone.",
            quoteIt = "\"Scusa se ti disturbo sempre, sono proprio negato con questi telefoni.\"",
            options = listOf(
                SocialOption(
                    text = "Normalizzi la difficoltà e valorizzi l'autonomia: \"Nessun disturbo, queste icone cambiano di continuo! Facciamolo insieme pian piano così provi tu direttamente.\"",
                    score = 100,
                    feedbackIt = "Rimuove il senso di colpa e trasforma l'aiuto in un momento di autonomia e fiducia."
                ),
                SocialOption(
                    text = "Prendi il telefono di mano e lo fai tu in 2 secondi senza spiegare.",
                    score = 40,
                    feedbackIt = "Risolve il singolo invio ma rafforza l'idea di non esserne capace."
                ),
                SocialOption(
                    text = "Sospiri: \"Te l'ho già fatto vedere ieri, basta premere la graffetta!\"",
                    score = 15,
                    feedbackIt = "L'impazienza genera vergogna e frena la voglia di imparare."
                ),
                SocialOption(
                    text = "Dici \"Lascia stare, mandamela un'altra volta.\"",
                    score = 20,
                    feedbackIt = "Blocca la condivisione e fa sentire l'altra persona un peso."
                )
            ),
            bestIndex = 0,
            insightIt = "L'empatia didattica protegge la dignità di chi impara: sposta la colpa sull'interfaccia complessa, mai sulla persona."
        )
    )

    fun selectRoundScenarios(level: Int, seed: Int, count: Int = 4): List<SocialScenario> {
        val rng = Mulberry32(seed xor (level * 7919))
        val shuffled = rng.shuffled(scenarios)
        return shuffled.take(count.coerceIn(1, shuffled.size)).map { sc ->
            val indexed = sc.options.mapIndexed { idx, opt -> idx to opt }
            val reordered = rng.shuffled(indexed)
            val newBest = reordered.indexOfFirst { it.first == sc.bestIndex }.coerceAtLeast(0)
            sc.copy(
                options = reordered.map { it.second },
                bestIndex = newBest
            )
        }
    }
}
