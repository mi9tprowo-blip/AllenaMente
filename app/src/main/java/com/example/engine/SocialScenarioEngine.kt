package com.example.engine

/**
 * Real-life Empathy & Social Intelligence micro-scenarios engine.
 * 24 curated Italian scenarios with balanced option lengths and realistic nuance
 * (no obvious "longest polite answer" tell).
 */
data class SocialOption(
    val text: String,
    val score: Int, // 100 = optimal empathic + constructive, 55 = partial, 15..35 = friction/avoidant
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
            contextIt = "Un collega di solito espansivo risponde alla tua proposta con un secco messaggio.",
            quoteIt = "\"Va bene, fai pure come credi.\"",
            options = listOf(
                SocialOption(
                    text = "Gli scrivi: \"Ho l'impressione che qualcosa non ti convinca del tutto: vuoi dirmi il tuo punto di vista?\"",
                    score = 100,
                    feedbackIt = "Apre uno spazio sicuro senza mettersi sulla difensiva e riconosce il sottotesto emotivo."
                ),
                SocialOption(
                    text = "Gli rispondi con entusiasmo: \"Perfetto, grazie per il via libera! Procedo subito come avevo proposto.\"",
                    score = 35,
                    feedbackIt = "Ignora il cambio di tono e lascia accumulare un disaccordo che riemergerà dopo."
                ),
                SocialOption(
                    text = "Gli chiedi direttamente: \"Perché rispondi con questo tono freddo? Se c'è un problema dimmelo chiaro.\"",
                    score = 20,
                    feedbackIt = "Accusa sul tono e mette l'altra persona immediatamente sulla difensiva."
                ),
                SocialOption(
                    text = "Metti in pausa la chat fino a domani sperando che nel frattempo cambi idea o si spieghi da solo.",
                    score = 25,
                    feedbackIt = "Il silenzio prolungato alimenta l'incomprensione invece di chiarirla."
                )
            ),
            bestIndex = 0,
            insightIt = "Quando il tono di un messaggio cambia bruscamente, nominare la percezione con curiosità disinnesca il conflitto."
        ),
        SocialScenario(
            id = "team_interruption",
            categoryIt = "Conflitto in Team",
            contextIt = "Durante una riunione, un collega interrompe per la terza volta una persona più riservata del gruppo.",
            quoteIt = "\"Sì sì ho capito, ma sentite la mia idea che facciamo prima...\"",
            options = listOf(
                SocialOption(
                    text = "Intervieni con calma: \"Interessante, ci arriviamo subito! Prima lasciamo concludere il punto di Marta.\"",
                    score = 100,
                    feedbackIt = "Protegge chi parla senza umiliare chi ha interrotto, mantenendo l'equilibrio del gruppo."
                ),
                SocialOption(
                    text = "Lo fermi secco davanti a tutti: \"Scusa ma la stai interrompendo di continuo, lascia parlare anche gli altri.\"",
                    score = 30,
                    feedbackIt = "Ferma l'interruzione ma genera imbarazzo collettivo e irrigidisce la riunione."
                ),
                SocialOption(
                    text = "Lasci correre durante la riunione per non creare attrito e scrivi a Marta in privato subito dopo.",
                    score = 55,
                    feedbackIt = "Gentile privatamente, ma lascia che la dinamica squilibrata continui indisturbata."
                ),
                SocialOption(
                    text = "Sposti il discorso sul punto successivo dell'ordine del giorno così da chiudere velocemente il dibattito.",
                    score = 20,
                    feedbackIt = "Invalida indirettamente il contributo di chi stava cercando di esprimersi."
                )
            ),
            bestIndex = 0,
            insightIt = "La leadership empatica unisce fermezza e rispetto: riconosce l'entusiasmo ma restituisce parola a chi è stato tagliato fuori."
        ),
        SocialScenario(
            id = "negotiation_deadline",
            categoryIt = "Negoziazione",
            contextIt = "Il responsabile ti chiede alle 17:30 un lavoro urgente per domattina, ma hai già due consegne critiche.",
            quoteIt = "\"Mi serve assolutamente entro le 9:00 di domani, ce la fai vero?\"",
            options = listOf(
                SocialOption(
                    text = "Rispondi: \"Posso chiuderlo per le 9:00 se spostiamo una delle due consegne in corso: quale prioritizziamo?\"",
                    score = 100,
                    feedbackIt = "Mostra collaborazione concreta e rende visibile il compromesso senza un rifiuto sterile."
                ),
                SocialOption(
                    text = "Accetti subito: \"Sì, nessun problema, mi organizzo stasera così riesco a consegnarti tutto entro domattina.\"",
                    score = 35,
                    feedbackIt = "Evita l'attrito oggi ma normalizza il sovraccarico e abbassa la qualità del lavoro."
                ),
                SocialOption(
                    text = "Rispondi deciso: \"A quest'ora è impossibile rispettare domani alle 9:00, dovresti assegnarlo a qualcun altro.\"",
                    score = 25,
                    feedbackIt = "Chiusura netta che non offre alternative operative e irrigidisce il rapporto."
                ),
                SocialOption(
                    text = "Gli dici che ci proverai senza confermare un orario, sperando che la mattina seguente ci sia margine.",
                    score = 20,
                    feedbackIt = "La vaghezza crea aspettative disallineate e mina la fiducia reciproca."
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
                    text = "Gli dici: \"Capisco quanto ti bruci dopo tutto quell'impegno. Vuoi sfogarti un po' o rivediamo com'è andata?\"",
                    score = 100,
                    feedbackIt = "Valida l'emozione del momento e lascia all'amico la scelta sul tipo di supporto desiderato."
                ),
                SocialOption(
                    text = "Lo rassicuri subito: \"Ma dai, stai esagerando! Capita a tutti e domani nessuno se ne ricorderà più.\"",
                    score = 40,
                    feedbackIt = "Intenzione buona, ma minimizzare a caldo fa sentire l'altro incompreso."
                ),
                SocialOption(
                    text = "Lo aiuti subito sul pratico: \"La prossima volta prepara meno slide e prova il discorso ad alta voce.\"",
                    score = 30,
                    feedbackIt = "I consigli tecnici non richiesti durante lo sconforto suonano come un giudizio."
                ),
                SocialOption(
                    text = "Gli racconti una tua vecchia figuraccia peggiore sul lavoro per mostrargli che non è l'unico.",
                    score = 45,
                    feedbackIt = "Sposta il riflettore su di te proprio mentre l'altro ha bisogno di essere ascoltato."
                )
            ),
            bestIndex = 0,
            insightIt = "Nell'ascolto attivo, la validazione emotiva viene sempre prima del problem-solving."
        ),
        SocialScenario(
            id = "family_unsolicited_advice",
            categoryIt = "Confini & Famiglia",
            contextIt = "A pranzo in famiglia un parente critica di nuovo le tue scelte professionali davanti a tutti.",
            quoteIt = "\"Alla tua età io avevo già un posto fisso, secondo me stai perdendo tempo.\"",
            options = listOf(
                SocialOption(
                    text = "Rispondi calmo: \"So che lo dici perché tieni a me, ma su questa strada sono sereno: godiamoci il pranzo.\"",
                    score = 100,
                    feedbackIt = "Riconosce l'intenzione di fondo e chiude il tema con un confine fermo ma elegante."
                ),
                SocialOption(
                    text = "Ribatti a tono: \"Erano altri tempi e onestamente nemmeno il tuo percorso è stato sempre lineare.\"",
                    score = 15,
                    feedbackIt = "Trasforma la tavola in una gara di difese reciproche."
                ),
                SocialOption(
                    text = "Ti metti a spiegare per venti minuti tutti i tuoi progetti e numeri per dimostrargli che hai ragione.",
                    score = 45,
                    feedbackIt = "Ti mette nel ruolo di chi deve ottenere approvazione, alimentando il dibattito."
                ),
                SocialOption(
                    text = "Annuisci in silenzio senza rispondere nulla, ma poi resti chiuso e irritato per tutto il pomeriggio.",
                    score = 30,
                    feedbackIt = "Evita la discussione ma ti fa assorbire frustrazione senza porre un confine sano."
                )
            ),
            bestIndex = 0,
            insightIt = "Un confine sano non ha bisogno di rabbia: unisce riconoscimento dell'intenzione e chiarezza sul proprio spazio."
        ),
        SocialScenario(
            id = "feedback_defensive_peer",
            categoryIt = "Feedback Costruttivo",
            contextIt = "Devi segnalare a un compagno di progetto che la sua parte contiene diversi errori prima della consegna.",
            quoteIt = "\"Ho appena caricato la versione finale, per me è pronta!\"",
            options = listOf(
                SocialOption(
                    text = "Gli scrivi in privato: \"Ottima struttura! Ho visto 3 dettagli nei dati da allineare: li sistemiamo insieme?\"",
                    score = 100,
                    feedbackIt = "Separa la persona dall'errore e trasforma la correzione in collaborazione."
                ),
                SocialOption(
                    text = "Segnali nel gruppo comune: \"Attenzione, ci sono diversi errori nei calcoli, così non possiamo consegnare.\"",
                    score = 15,
                    feedbackIt = "Esporre l'errore in pubblico genera vergogna e chiusura difensiva."
                ),
                SocialOption(
                    text = "Correggi di nascosto tutte le parti sbagliate prima di caricare il file finale per evitare imbarazzi.",
                    score = 35,
                    feedbackIt = "Salva la consegna ma toglie fiducia e impedisce all'altro di imparare."
                ),
                SocialOption(
                    text = "Lasci la versione così com'è per non rovinare il clima del gruppo prima della scadenza.",
                    score = 20,
                    feedbackIt = "Evita un piccolo disagio immediato ma danneggia il risultato comune."
                )
            ),
            bestIndex = 0,
            insightIt = "Un feedback efficace parte dai fatti specifici, si dà in privato e usa il 'noi' verso la soluzione."
        ),
        SocialScenario(
            id = "study_group_overload",
            categoryIt = "Negoziazione",
            contextIt = "In un gruppo di studio, due persone si defilano spesso e quasi tutto il lavoro sta ricadendo su di te.",
            quoteIt = "\"Scusa questa settimana siamo pienissimi, riesci ad andare avanti tu?\"",
            options = listOf(
                SocialOption(
                    text = "Proponi chiaro: \"Capisco la settimana piena; io chiudo la parte 1 entro giovedì, voi quale sezione prendete entro sabato?\"",
                    score = 100,
                    feedbackIt = "Accoglie il vincolo altrui ma rimette accordi concreti e responsabilità condivisa sul tavolo."
                ),
                SocialOption(
                    text = "Accetti di coprire anche questa parte, poi segnali il problema al docente solo il giorno dell'esame.",
                    score = 20,
                    feedbackIt = "Manca comunicazione diretta nel momento utile e rompe la fiducia del gruppo."
                ),
                SocialOption(
                    text = "Rispondi secco che sei stufo di lavorare per tutti e proponi di sciogliere subito il gruppo.",
                    score = 20,
                    feedbackIt = "Reazione impulsiva che blocca il progetto prima di provare a rinegoziare i ruoli."
                ),
                SocialOption(
                    text = "Fai solo una piccola parte senza dire nulla, sperando che vedendo il documento incompleto si attivino.",
                    score = 35,
                    feedbackIt = "Senza accordi espliciti ognuno presume che se ne occuperà qualcun altro."
                )
            ),
            bestIndex = 0,
            insightIt = "Nelle collaborazioni sbilanciate, definire compiti circoscritti e scadenze esplicite riattiva la responsabilità."
        ),
        SocialScenario(
            id = "subtext_overwhelmed_partner",
            categoryIt = "Sottotesto Emotivo",
            contextIt = "Una persona a te vicina rientra stanca e reagisce bruscamente per una tazza lasciata sul tavolo.",
            quoteIt = "\"Possibile che debba sempre pensare a tutto io in questa casa?!\"",
            options = listOf(
                SocialOption(
                    text = "Rispondi sereno: \"Sistemo subito. Mi sembri davvero a pezzi stasera, è stata una giornata pesante?\"",
                    score = 100,
                    feedbackIt = "Legge il sovraccarico dietro il dettaglio e abbassa subito la tensione."
                ),
                SocialOption(
                    text = "Ribatti sui fatti: \"Guarda che è solo una tazza, ieri sera ho lavato io tutti i piatti e riordinato la cucina.\"",
                    score = 25,
                    feedbackIt = "La contabilità dei torti trasforma un bisogno di supporto in una gara di chi ha ragione."
                ),
                SocialOption(
                    text = "Sposti la tazza senza dire una parola, alzi gli occhi al cielo e ti chiudi nell'altra stanza.",
                    score = 15,
                    feedbackIt = "Il disprezzo non verbale è uno dei segnali che più danneggiano la connessione."
                ),
                SocialOption(
                    text = "Chiedi scusa velocemente per chiudere la scena, ma mantieni un atteggiamento freddo tutta la sera.",
                    score = 40,
                    feedbackIt = "Spegne lo scontro in superficie ma lascia distanza emotiva."
                )
            ),
            bestIndex = 0,
            insightIt = "Quando una reazione è sproporzionata al dettaglio, segnala quasi sempre un carico accumulato prima."
        ),
        SocialScenario(
            id = "apology_genuine",
            categoryIt = "Riparazione Relazionale",
            contextIt = "Hai dimenticato un appuntamento importante con un amico che ti ha aspettato mezz'ora fuori.",
            quoteIt = "\"Ti ho aspettato 30 minuti al freddo, poi sono tornato a casa.\"",
            options = listOf(
                SocialOption(
                    text = "Gli scrivi: \"Mi dispiace davvero tanto, hai ragione a essere arrabbiato. Ho gestito male l'orario: rimedio offrendoti il prossimo pranzo.\"",
                    score = 100,
                    feedbackIt = "Valida il disagio, assume piena responsabilità senza scuse e propone una riparazione concreta."
                ),
                SocialOption(
                    text = "Ti giustifichi subito: \"Ho avuto una giornata folle con mille imprevisti, però potevi anche farmi uno squillo!\"",
                    score = 15,
                    feedbackIt = "Ribaltare parte della colpa su chi ha subito il torto distrugge la fiducia."
                ),
                SocialOption(
                    text = "Provi a sdrammatizzare: \"Dai almeno hai preso un po' d'aria fresca! La prossima volta aspetto io te.\"",
                    score = 20,
                    feedbackIt = "L'ironia fuori luogo fa sentire l'altra persona non presa sul serio."
                ),
                SocialOption(
                    text = "Rispondi \"Scusami tanto\" e per imbarazzo eviti di farti sentire per una settimana intera.",
                    score = 40,
                    feedbackIt = "L'evitamento prolunga la frattura anziché ricucirla."
                )
            ),
            bestIndex = 0,
            insightIt = "Una scusa riparatrice unisce tre passi: riconoscimento dell'impatto, responsabilità piena e gesto di recupero."
        ),
        SocialScenario(
            id = "senior_digital_patience",
            categoryIt = "Empatia Intergenerazionale",
            contextIt = "Un familiare anziano si sente in imbarazzo perché ti chiede di nuovo come inviare una foto dal telefono.",
            quoteIt = "\"Scusa se ti disturbo sempre, sono proprio negato con questi telefoni.\"",
            options = listOf(
                SocialOption(
                    text = "Gli rispondi: \"Nessun disturbo, queste icone cambiano sempre! Facciamolo pian piano così provi tu direttamente.\"",
                    score = 100,
                    feedbackIt = "Rimuove il senso di colpa e trasforma l'aiuto in autonomia e fiducia."
                ),
                SocialOption(
                    text = "Gli dici \"Dammi qua che faccio in un attimo\" e invii la foto tu in due secondi per risparmiare tempo.",
                    score = 40,
                    feedbackIt = "Risolve il singolo invio ma rafforza la sensazione di non esserne capace."
                ),
                SocialOption(
                    text = "Gli ricordi pazientemente ma con un sospiro: \"Te l'ho mostrato ieri, basta premere l'icona della graffetta.\"",
                    score = 20,
                    feedbackIt = "L'impazienza percepita genera vergogna e frena la voglia di chiedere aiuto."
                ),
                SocialOption(
                    text = "Gli dici di lasciar perdere per oggi e che ve la manderete con calma quando vi rivedrete di persona.",
                    score = 25,
                    feedbackIt = "Spegne l'entusiasmo della condivisione e fa sentire l'altro un peso."
                )
            ),
            bestIndex = 0,
            insightIt = "L'empatia didattica protegge la dignità di chi impara: sposta la difficoltà sullo strumento, mai sulla persona."
        ),
        SocialScenario(
            id = "credit_stolen_meeting",
            categoryIt = "Assertività sul Lavoro",
            contextIt = "Un collega presenta al manager un'idea nata dal tuo documento senza citare il tuo contributo.",
            quoteIt = "\"Ho messo a punto questa proposta per velocizzare il flusso clienti.\"",
            options = listOf(
                SocialOption(
                    text = "Ti inserisci costruttivo: \"Sì, sono felice che lo schema che abbiamo impostato insieme piaccia: aggiungo i dati che ho raccolto.\"",
                    score = 100,
                    feedbackIt = "Riprende visibilità e merito in modo elegante, professionale e orientato al risultato."
                ),
                SocialOption(
                    text = "Lo interrompi davanti al manager: \"Veramente l'ho scritta io da zero, tu l'hai solo letta stamattina.\"",
                    score = 25,
                    feedbackIt = "Anche se hai ragione sui fatti, lo scontro frontale mette in imbarazzo tutta la stanza."
                ),
                SocialOption(
                    text = "Resti in silenzio per tutta la riunione e decidi che d'ora in poi non condividerai più le tue bozze.",
                    score = 30,
                    feedbackIt = "Ti protegge a breve ma lascia il merito attribuito male e avvelena la collaborazione."
                ),
                SocialOption(
                    text = "Scherzi con tono pungente: \"Vedo che le mie nottate di lavoro hanno avuto grande successo oggi!\"",
                    score = 35,
                    feedbackIt = "Il sarcasmo in riunione crea tensione senza chiarire davvero i ruoli."
                )
            ),
            bestIndex = 0,
            insightIt = "Rivendicare il proprio contributo con calma e competenza nei fatti funziona molto meglio dello scontro o del silenzio."
        ),
        SocialScenario(
            id = "friend_cancels_last_minute",
            categoryIt = "Amicizia & Confini",
            contextIt = "Un amico disdice per la terza volta all'ultimo minuto una cena che avevi organizzato da giorni.",
            quoteIt = "\"Scusami tantissimo, sono incasinato, facciamo un'altra volta?\"",
            options = listOf(
                SocialOption(
                    text = "Rispondi onesto: \"Capisco il periodo intenso; però organizzandomi ci resto male all'ultimo. Sentiamoci quando sai di essere libero.\"",
                    score = 100,
                    feedbackIt = "Esprime il proprio bisogno con sincerità e rispetto, senza aggressività né finta indifferenza."
                ),
                SocialOption(
                    text = "Rispondi subito: \"Tranquillo, nessun problema davvero! Ci organizziamo appena puoi, figurati.\"",
                    score = 40,
                    feedbackIt = "Fingere che non ti pesi alimenta risentimento silenzioso e ripete lo schema."
                ),
                SocialOption(
                    text = "Gli rispondi secco: \"Lo fai ogni volta, è chiaro che per te non sono una priorità.\"",
                    score = 20,
                    feedbackIt = "Attacca le intenzioni dell'altro trasformando un bisogno legittimo in un processo."
                ),
                SocialOption(
                    text = "Visualizzi il messaggio e non rispondi per giorni così capisce da solo che ti sei offeso.",
                    score = 20,
                    feedbackIt = "La punizione silenziosa lascia l'altro nell'incertezza invece di chiarire il confine."
                )
            ),
            bestIndex = 0,
            insightIt = "Dire come ci si sente usando il messaggio-io ('ci resto male') tutela la relazione molto più del finto 'tutto bene'."
        ),
        SocialScenario(
            id = "group_chat_misunderstanding",
            categoryIt = "Sottotesto Digitale",
            contextIt = "In una chat di gruppo un messaggio ironico che hai scritto è stato frainteso e una persona risponde piccata.",
            quoteIt = "\"Se hai qualcosa da dirmi sul mio lavoro potevi dirmelo in faccia invece di fare battute qui.\"",
            options = listOf(
                SocialOption(
                    text = "Chiarisci subito: \"Hai ragione, rileggendolo poteva suonare male: era una battuta infelice e non era contro il tuo lavoro. Ti chiamo due minuti?\"",
                    score = 100,
                    feedbackIt = "Riconosce l'impatto oltre l'intenzione e sposta il chiarimento fuori dal testo scritto."
                ),
                SocialOption(
                    text = "Rispondi in chat: \"Dai era chiaramente una battuta, non te la prendere sempre per ogni parola!\"",
                    score = 20,
                    feedbackIt = "Sposta la colpa sulla sensibilità altrui e amplifica lo scontro pubblico."
                ),
                SocialOption(
                    text = "Cancelli subito il messaggio dalla chat senza aggiungere commenti così la discussione si chiude.",
                    score = 25,
                    feedbackIt = "Cancellare senza spiegare fa sembrare l'episodio ancora più ambiguo."
                ),
                SocialOption(
                    text = "Scrivi un lungo messaggio spiegando nel dettaglio tutte le ragioni per cui la frase non era offensiva.",
                    score = 40,
                    feedbackIt = "Difendersi sul piano logico raramente scioglie una ferita emotiva in chat."
                )
            ),
            bestIndex = 0,
            insightIt = "Nel testo scritto manca il tono di voce: quando nasce un attrito, riconoscere l'impatto e passare alla voce risolve subito."
        ),
        SocialScenario(
            id = "colleague_burnout_signal",
            categoryIt = "Ascolto & Supporto",
            contextIt = "Un collega di solito preciso ha mancato due piccole scadenze e appare stanco e silenzioso in pausa.",
            quoteIt = "\"Tutto bene, devo solo smettere di distrarmi e fare più tardi la sera.\"",
            options = listOf(
                SocialOption(
                    text = "Gli chiedi con discrezione: \"Ti vedo davvero tirato in questi giorni: c'è una parte del carico che posso alleggerirti oggi?\"",
                    score = 100,
                    feedbackIt = "Coglie il segnale di sovraccarico e offre un aiuto concreto senza invadere."
                ),
                SocialOption(
                    text = "Gli suggerisci subito: \"Secondo me dovresti usare un'app di gestione attività, a me aiuta tantissimo.\"",
                    score = 35,
                    feedbackIt = "Dà un consiglio organizzativo quando la persona sta segnalando esaurimento."
                ),
                SocialOption(
                    text = "Gli rispondi incoraggiante: \"Dai tieni duro, questa settimana passa in fretta e poi c'è il weekend!\"",
                    score = 45,
                    feedbackIt = "Cordiale ma superficiale: non apre uno spazio reale di ascolto."
                ),
                SocialOption(
                    text = "Avvisi direttamente il responsabile che il collega sta facendo errori per tutelare la consegna.",
                    score = 20,
                    feedbackIt = "Scavalcare la persona senza parlarle prima incrina la fiducia nel team."
                )
            ),
            bestIndex = 0,
            insightIt = "Quando qualcuno minimizza la propria stanchezza, un'offerta di supporto specifica vale più di mille frasi fatte."
        ),
        SocialScenario(
            id = "neighbor_noise_conflict",
            categoryIt = "De-escalation",
            contextIt = "Il vicino del piano di sopra ha tenuto musica alta tardi due sere di fila e lo incroci sulle scale.",
            quoteIt = "\"Buongiorno! Tutto bene?\"",
            options = listOf(
                SocialOption(
                    text = "Gli parli sereno: \"Buongiorno! Ne approfitto un secondo: nelle ultime due sere la musica passava molto dopo le 23, riusciresti ad abbassarla?\"",
                    score = 100,
                    feedbackIt = "Chiaro, diretto e cortese: espone il bisogno concreto senza aggressività."
                ),
                SocialOption(
                    text = "Rispondi freddo: \"Insomma, con la discoteca sopra la testa fino a mezzanotte è difficile dormire.\"",
                    score = 25,
                    feedbackIt = "L'ironia ostile mette subito il vicino sulla difensiva."
                ),
                SocialOption(
                    text = "Gli dici \"Tutto bene grazie\" e scrivi poi un biglietto anonimo di protesta in bacheca.",
                    score = 30,
                    feedbackIt = "I messaggi anonimi creano sospetto e raramente producono collaborazione."
                ),
                SocialOption(
                    text = "Non dici niente oggi ma decidi che la prossima volta chiamerai direttamente l'amministratore.",
                    score = 35,
                    feedbackIt = "Saltare il dialogo diretto trasforma un problema risolvibile in una guerra di condominio."
                )
            ),
            bestIndex = 0,
            insightIt = "Affrontare un piccolo disagio di persona, con tono calmo e richiesta chiara, evita quasi sempre l'escalation."
        ),
        SocialScenario(
            id = "client_angry_delay",
            categoryIt = "Gestione Tensione",
            contextIt = "Un cliente chiama molto irritato perché una consegna ha un giorno di ritardo per un imprevisto esterno.",
            quoteIt = "\"È inaccettabile! Avevo programmato tutto per oggi e voi mi fate perdere tempo!\"",
            options = listOf(
                SocialOption(
                    text = "Rispondi pacato: \"Capisco perfettamente il disagio che questo ritardo le crea sui suoi piani. Ecco cosa sto facendo per consegnare domattina.\"",
                    score = 100,
                    feedbackIt = "Disinnesca la rabbia validando l'impatto e sposta subito il focus sulla soluzione."
                ),
                SocialOption(
                    text = "Spieghi subito: \"Guardi che la colpa è del corriere esterno, noi avevamo spedito tutto puntualmente ieri.\"",
                    score = 30,
                    feedbackIt = "Scaricare la responsabilità su terzi aumenta la frustrazione di chi vuole solo una soluzione."
                ),
                SocialOption(
                    text = "Gli chiedi fermo: \"La prego di abbassare i toni, altrimenti non riusciamo a gestire la sua pratica.\"",
                    score = 25,
                    feedbackIt = "Chiedere a una persona agitata di calmarsi spesso ottiene l'effetto opposto."
                ),
                SocialOption(
                    text = "Rispondi conciso: \"Verifico con il magazzino e le mando un'email entro stasera con gli aggiornamenti.\"",
                    score = 45,
                    feedbackIt = "Corretto sul piano tecnico, ma troppo freddo rispetto all'urgenza emotiva del cliente."
                )
            ),
            bestIndex = 0,
            insightIt = "Davanti alla rabbia altrui, la sequenza efficace è: accogliere l'impatto -> assumersi la guida -> proporre il passo successivo."
        ),
        SocialScenario(
            id = "new_hire_shy_onboarding",
            categoryIt = "Inclusione",
            contextIt = "Una persona appena entrata in azienda resta in disparte in pausa pranzo guardando il telefono.",
            quoteIt = "\"Scusa non volevo disturbare, finivo solo di rileggere un documento.\"",
            options = listOf(
                SocialOption(
                    text = "La accogli con naturalezza: \"Nessun disturbo! Se ti va di staccare dieci minuti ti presento due colleghi, altrimenti ci vediamo dopo.\"",
                    score = 100,
                    feedbackIt = "Offre inclusione calorosa lasciando piena libertà senza mettere pressione."
                ),
                SocialOption(
                    text = "Insisti entusiasta: \"Dai metti via il telefono e vieni subito con noi, non puoi mangiare da solo la prima settimana!\"",
                    score = 45,
                    feedbackIt = "Buona intenzione, ma l'insistenza può mettere a disagio chi ha bisogno di un momento di tregua."
                ),
                SocialOption(
                    text = "Le sorridi veloce e la lasci lì pensando che preferisca sicuramente stare per conto suo.",
                    score = 40,
                    feedbackIt = "Spesso chi è nuovo resta in disparte per timidezza, non per desiderio di isolamento."
                ),
                SocialOption(
                    text = "Le chiedi come mai non si sia ancora presentata al resto del reparto durante la mattina.",
                    score = 20,
                    feedbackIt = "Suona come un rimprovero implicito nei primi giorni di inserimento."
                )
            ),
            bestIndex = 0,
            insightIt = "La vera inclusione apre una porta con calore e lascia sempre una via d'uscita serena."
        ),
        SocialScenario(
            id = "partner_different_decision",
            categoryIt = "Decisioni Condivise",
            contextIt = "Con il partner o un coinquilino avete idee opposte su come organizzare un weekend atteso da entrambi.",
            quoteIt = "\"Io ho davvero bisogno di staccare nel silenzio, non di fare altri chilometri in auto.\"",
            options = listOf(
                SocialOption(
                    text = "Proponi di integrare i bisogni: \"Capisco il tuo bisogno di riposo; io vorrei cambiare aria. Cerchiamo un posto vicino dove rilassarci?\"",
                    score = 100,
                    feedbackIt = "Cerca l'interesse profondo dietro le due posizioni e costruisce una terza via."
                ),
                SocialOption(
                    text = "Cedi subito: \"Va bene, allora restiamo a casa come vuoi tu, non voglio discutere anche nel weekend.\"",
                    score = 40,
                    feedbackIt = "Evita la discussione ma lascia insoddisfazione che pesa sul clima del fine settimana."
                ),
                SocialOption(
                    text = "Insisti sul tuo piano: \"L'ultima volta abbiamo fatto come dicevi tu, stavolta tocca scegliere a me.\"",
                    score = 25,
                    feedbackIt = "Trasforma il tempo insieme in uno scambio a punteggio anziché in un piacere condiviso."
                ),
                SocialOption(
                    text = "Proponi di fare programmi completamente separati così ognuno fa ciò che preferisce senza compromessi.",
                    score = 45,
                    feedbackIt = "Può funzionare a volte, ma salta la possibilità di trovare un punto d'incontro."
                )
            ),
            bestIndex = 0,
            insightIt = "Passare dalle posizioni rigide ('mare vs casa') ai bisogni reali ('riposo + novità') apre soluzioni creative."
        ),
        SocialScenario(
            id = "saying_no_to_favor",
            categoryIt = "Confini Sani",
            contextIt = "Un conoscente ti chiede all'ultimo di aiutarlo a traslocare domenica, il tuo unico giorno libero da settimane.",
            quoteIt = "\"Mi salveresti la vita domenica mattina, hai una macchina grande!\"",
            options = listOf(
                SocialOption(
                    text = "Rispondi gentile e fermo: \"Vorrei aiutarti ma questa domenica ho bisogno di ricaricare le energie. Posso darti una mano giovedì sera a fare scatoloni?\"",
                    score = 100,
                    feedbackIt = "Protegge il proprio riposo senza sensi di colpa e offre un'alternativa sostenibile."
                ),
                SocialOption(
                    text = "Inventi un impegno falso: \"Purtroppo domenica sono fuori città con parenti, mi spiace tantissimo!\"",
                    score = 45,
                    feedbackIt = "Funziona sul momento ma crea ansia da incoerenza e abitua a non legittimare i propri limiti."
                ),
                SocialOption(
                    text = "Accetti controvoglia pensando che dire di no ti farebbe sembrare egoista davanti agli altri.",
                    score = 30,
                    feedbackIt = "Dire sì per senso di colpa logora sia te sia la spontaneità del rapporto."
                ),
                SocialOption(
                    text = "Rispondi secco: \"Con questo preavviso è impossibile, avresti dovuto organizzarti prima con una ditta.\"",
                    score = 20,
                    feedbackIt = "Aggiunge giudizio non richiesto a un rifiuto già legittimo di per sé."
                )
            ),
            bestIndex = 0,
            insightIt = "Un 'no' chiaro e rispettoso non ha bisogno di bugie né di durezza: protegge la tua energia e resta onesto."
        ),
        SocialScenario(
            id = "receiving_harsh_criticism",
            categoryIt = "Regolazione Emotiva",
            contextIt = "Un collega critica in modo un po' brusco una scelta che hai fatto in un progetto comune.",
            quoteIt = "\"Questa soluzione è troppo macchinosa, così complichiamo solo la vita a tutti.\"",
            options = listOf(
                SocialOption(
                    text = "Resti curioso: \"Vedo che ti preoccupa la complessità: quale passaggio specifico ti sembra più macchinoso da semplificare?\"",
                    score = 100,
                    feedbackIt = "Disinnesca il tono brusco estraendo l'informazione utile senza entrare in guerra."
                ),
                SocialOption(
                    text = "Difendi subito il tuo lavoro: \"Se l'avessi studiata bene capiresti che era l'unica strada tecnicamente valida.\"",
                    score = 20,
                    feedbackIt = "Trasforma il confronto tecnico in una sfida d'ego."
                ),
                SocialOption(
                    text = "Accetti tutto subito: \"Hai ragione, allora rifaccio tutto da capo come preferisci tu.\"",
                    score = 35,
                    feedbackIt = "Rinuncia al confronto costruttivo senza nemmeno capire dove sia il vero nodo."
                ),
                SocialOption(
                    text = "Gli fai notare subito: \"Prima di giudicare il mio lavoro potresti almeno usare un tono più educato.\"",
                    score = 40,
                    feedbackIt = "Comprensibile sul piano emotivo, ma sposta la conversazione sul tono bloccando la soluzione."
                )
            ),
            bestIndex = 0,
            insightIt = "Rispondere a una critica brusca con una domanda specifica trasforma un attacco in un confronto professionale."
        ),
        SocialScenario(
            id = "teen_or_young_closed_up",
            categoryIt = "Ascolto senza Giudizio",
            contextIt = "Un fratello o figlio più giovane torna a casa deluso dopo una verifica andata male e si chiude in camera.",
            quoteIt = "\"Tanto è inutile che studio, vado sempre male lo stesso.\"",
            options = listOf(
                SocialOption(
                    text = "Ti siedi vicino con calma: \"È proprio frustrante impegnarsi e non vedere il risultato. Quando ti va, mi racconti com'è andata?\"",
                    score = 100,
                    feedbackIt = "Accoglie la delusione senza prediche e lascia una porta aperta alla fiducia."
                ),
                SocialOption(
                    text = "Gli ricordi subito: \"Se ti fossi organizzato tre giorni prima invece di ridurti all'ultimo sarebbe andata meglio.\"",
                    score = 15,
                    feedbackIt = "La predica nel momento della sconfitta aumenta vergogna e chiusura."
                ),
                SocialOption(
                    text = "Minimizza per rincuorarlo: \"È solo un voto, non ha nessuna importanza, non pensarci più!\"",
                    score = 40,
                    feedbackIt = "Riduce un vissuto che per lui in quel momento è reale e pesante."
                ),
                SocialOption(
                    text = "Gli proponi subito un piano rigido: \"Da domani studiamo due ore ogni pomeriggio insieme così recuperi.\"",
                    score = 35,
                    feedbackIt = "Imporre un piano a caldo toglie autonomia e suona come una punizione."
                )
            ),
            bestIndex = 0,
            insightIt = "Prima di correggere un metodo, chi è deluso ha bisogno di sentirsi visto nella fatica che ha già fatto."
        ),
        SocialScenario(
            id = "friend_good_news_envy",
            categoryIt = "Empatia Positiva",
            contextIt = "Un amico ti annuncia di aver ottenuto la promozione che speravi di raggiungere anche tu quest'anno.",
            quoteIt = "\"Non ci credo ancora, mi hanno appena confermato il nuovo ruolo!\"",
            options = listOf(
                SocialOption(
                    text = "Festeggi sincero: \"Che notizia splendida, te la sei proprio guadagnata! Raccontami come l'hai saputo, brindiamo presto!\"",
                    score = 100,
                    feedbackIt = "La gioia condivisa (risposta attivo-costruttiva) è uno dei pilastri delle relazioni solide."
                ),
                SocialOption(
                    text = "Gli rispondi tiepido: \"Bravo! Però preparati perché ora avrai un sacco di stress e responsabilità in più.\"",
                    score = 25,
                    feedbackIt = "Spegne l'entusiasmo dell'altro proiettando la propria fatica o invidia."
                ),
                SocialOption(
                    text = "Sposti il tema su di te: \"Beato te, nella mia azienda invece non si muove mai nulla nonostante lavori il doppio.\"",
                    score = 20,
                    feedbackIt = "Sottrae spazio al momento di festa dell'amico trasformandolo in uno sfogo."
                ),
                SocialOption(
                    text = "Rispondi educato ma breve: \"Complimenti! Poi magari mi spieghi chi hai sentito per ottenerla.\"",
                    score = 45,
                    feedbackIt = "Corretto ma un po' utilitaristico: manca partecipazione emotiva genuina."
                )
            ),
            bestIndex = 0,
            insightIt = "L'empatia non si vede solo nel dolore: saper gioire autenticamente per il successo altrui nutre i legami profondi."
        ),
        SocialScenario(
            id = "split_bill_awkwardness",
            categoryIt = "Chiarezza Sociale",
            contextIt = "A cena tra amici alcuni hanno ordinato piatti costosi e vino pregiato, mentre tu hai preso solo un piatto semplice.",
            quoteIt = "\"Facciamo alla romana così facciamo prima, sono 48 euro a testa!\"",
            options = listOf(
                SocialOption(
                    text = "Lo dici sereno e diretto: \"Ragazzi io ho preso solo un piatto e acqua, preferisco pagare la mia parte così stiamo tutti comodi!\"",
                    score = 100,
                    feedbackIt = "Pone un confine pratico con leggerezza, senza imbarazzo né accuse."
                ),
                SocialOption(
                    text = "Paghi i 48 euro senza dire nulla ma resti infastidito per il resto della serata con il gruppo.",
                    score = 35,
                    feedbackIt = "Evita un piccolo momento di chiarezza a prezzo di un risentimento evitabile."
                ),
                SocialOption(
                    text = "Commenti pungente: \"Certo, comodo fare alla romana quando avete bevuto tre bottiglie di vino!\"",
                    score = 20,
                    feedbackIt = "Attacca il gruppo rovinando il clima della serata."
                ),
                SocialOption(
                    text = "Ti alzi prima alla cassa e paghi solo il tuo senza avvisare il tavolo, lasciando gli altri a fare i conti.",
                    score = 30,
                    feedbackIt = "Crea confusione al tavolo invece di chiarire in due secondi con sorriso."
                )
            ),
            bestIndex = 0,
            insightIt = "Le piccole richieste pratiche dette con tono naturale e senza colpevolizzare vengono accolte con molta più serenità di quanto temiamo."
        ),
        SocialScenario(
            id = "silent_teammate_idea",
            categoryIt = "Intelligenza di Gruppo",
            contextIt = "In una call di progetto, tutti parlano animatamente tranne un collega esperto che annuisce in silenzio.",
            quoteIt = "(Il collega ha il microfono spento e sembra riflettere su un dettaglio critico.)",
            options = listOf(
                SocialOption(
                    text = "Gli apri spazio con garbo: \"Prima di decidere, Luca, mi piacerebbe sentire la tua prospettiva tecnica: vedi rischi che ci sfuggono?\"",
                    score = 100,
                    feedbackIt = "Valorizza la competenza silenziosa e migliora la qualità della decisione di gruppo."
                ),
                SocialOption(
                    text = "Continui con la maggioranza pensando che se avesse obiezioni avrebbe già alzato la mano da solo.",
                    score = 35,
                    feedbackIt = "Nelle call veloci le persone riflessive spesso non trovano lo spazio per inserirsi."
                ),
                SocialOption(
                    text = "Lo metti alla prova: \"Luca sei stato zitto tutta la riunione, sei d'accordo con noi o no?\"",
                    score = 20,
                    feedbackIt = "Il tono inquisitorio mette a disagio anziché incoraggiare un contributo autentico."
                ),
                SocialOption(
                    text = "Chiudi la decisione subito e gli mandi un riepilogo via mail chiedendogli se va tutto bene.",
                    score = 45,
                    feedbackIt = "Chiedere parere dopo che la decisione è già presa riduce l'ascolto reale."
                )
            ),
            bestIndex = 0,
            insightIt = "Notare chi non ha ancora parlato e invitarlo con rispetto spesso fa emergere l'intuizione più lucida della stanza."
        )
    )

    val totalScenariosCount: Int get() = scenarios.size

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
