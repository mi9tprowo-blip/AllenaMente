# AllenaMente — Analisi completa dei problemi

> Analisi del repository `mi9tprowo-blip/AllenaMente` (commit `37bf6da`), app Android Jetpack Compose + Firebase,
> ~22.000 righe Kotlin in 60 file. Ogni voce indica **dove** si trova il problema, **perché** è un problema
> e la **correzione** prevista. Legenda gravità: 🔴 critico · 🟠 alto · 🟡 medio · 🔵 basso / miglioria.
>
> Lo stato di ciascuna voce dopo l'intervento è riportato nella sezione finale «Stato delle correzioni».

---

## 1. Problemi di codice e logica

### 1.1 Dati, progressi e sincronizzazione

| # | Gravità | Problema | Dove | Dettaglio |
|---|---|---|---|---|
| C1 | 🔴 | **La schermata risultati non appare offline** | `AllenaMenteViewModel.finishActiveGame`, `AllenaMenteRepository.recordSessionAndProgress` | Il risultato viene mostrato solo dopo `set().await()` / `update().await()` su Firestore. I `Task` di scrittura Firestore si completano solo con la conferma del server: senza rete la partita resta bloccata sulla schermata di gioco. L'app si presenta come «offline-first» ma non lo è. |
| C2 | 🔴 | **Serie (streak) sbagliata in modalità locale** | `AllenaMenteViewModel.recordProvisionalSession` e `projectPostSessionState` | La serie viene incrementata con `currentStreak + 1` anche se l'ultimo allenamento è di 10 giorni prima: non c'è il controllo del distacco in giorni né del «Ghiaccio della Serie». La logica è diversa da quella del repository cloud, quindi badge e banner calcolati in locale divergono dal dato salvato. |
| C3 | 🟠 | **Logica di progressione triplicata** | ViewModel (2 copie) + Repository | Calcolo di serie, sblocco livello, blend dei pilastri, Indice di Velocità e statistiche giornaliere è copiato tre volte con piccole differenze. Ogni modifica futura rischia nuove incoerenze. |
| C4 | 🟠 | **Scritture non atomiche** | `recordSessionAndProgress` | Sessione, statistica giornaliera e profilo sono scritti con tre chiamate separate (più una lettura). Se una fallisce a metà i dati restano incoerenti (es. sessione salvata ma livello non sbloccato). Nessun uso di `WriteBatch`/`FieldValue.increment`. |
| C5 | 🟠 | **Modalità provvisoria: tutti i dati persi alla chiusura** | `AllenaMenteViewModel` (`localProfile`, `localSessions`…) | I progressi locali vivono solo in memoria: basta che Android chiuda il processo per perdere tutto. |
| C6 | 🟠 | **Cambio di giorno non gestito** | `AllenaMenteViewModel.todayDateKey` | `todayDateKey` è un `val` calcolato alla creazione del ViewModel: se l'app resta aperta oltre la mezzanotte le sessioni vengono registrate sul giorno precedente e gli anelli non si azzerano. |
| C7 | 🟡 | **Calcolo dei giorni errato con l'ora legale** | `AllenaMenteRepository.daysBetween` | `TimeUnit.MILLISECONDS.toDays` tronca: nel giorno del cambio d'ora (23 h) la distanza risulta 0 giorni, e un buco di 2 giorni può valere 1. |
| C8 | 🟡 | **Ogni partita è registrata come «duello» nelle statistiche** | `GameSessionScreen` (`duelSeed = launch.seed`) | `SessionResult.duelSeed` viene sempre valorizzato, quindi `logGameEnd(isDuel = duelSeed != null)` è sempre `true` e su Firestore ogni sessione ha un `duelSeed`. |
| C9 | 🟡 | **Torneo settimanale non equo** | `GameSessionScreen` → «Nuovo Schema» | Nel torneo (seed comune a tutti) il pulsante «Nuovo Schema» rigioca con `seed + 101` mantenendo il `tournamentSpec`: il punteggio entra in classifica pur essendo ottenuto su uno schema diverso. Stesso problema nei duelli. |
| C10 | 🟡 | **Sfida 1v1 dal catalogo con punteggio inventato** | `MainActivity` (`onShareDuelChallenge`) | Il messaggio condiviso dichiara `750 pt, 85%, 680 ms` scritti nel codice: l'amico riceve un «record da battere» falso. |
| C11 | 🟡 | **Evento «circuito completato» sbagliato** | `logFinishedGameAnalytics` | Viene inviato solo se `stage == 3`, ma il circuito può avere 2–5 tappe (dipende dal check-in energia) e i circuiti personalizzati hanno lunghezze diverse. |
| C12 | 🟡 | **Widget con dati falsi o vecchi** | `MainActivity`, `AllenaMenteMicroSparkWidget` | Dopo una partita il widget mostra `anelli + 1` anche se il pilastro era già completato. Lo snapshot non ha data: il giorno dopo mostra ancora «4/4». |
| C13 | 🟡 | **Export GDPR fragile** | `MainActivity.onExportGdprJson` | Il JSON (fino a 200 sessioni + statistiche) viene passato come `EXTRA_TEXT` in un Intent: oltre ~500 KB va in `TransactionTooLargeException` (crash). Inoltre i `Timestamp` Firestore vengono scritti come `"Timestamp(seconds=…)"`. |
| C14 | 🟡 | **Cancellazione dati lenta e incompleta** | `deleteAllUserData` | Un documento alla volta con `await()` (centinaia di round-trip); l'account Firebase Auth non viene eliminato; preferenze locali (preferiti, obiettivo settimanale, percorso 14 giorni, promemoria, widget) restano sul dispositivo nonostante il messaggio «dati cloud e locali eliminati». |
| C15 | 🔵 | **Stato `!!` e cast ripetuti** | `MainActivity` (`activeGame!!`, `snackbarMsg!!`, `profileUi as …`) | Smart-cast mancati su delegati di stato; funzionano ma sono fragili. |

### 1.2 Navigazione, ciclo di vita, stabilità

| # | Gravità | Problema | Dove | Dettaglio |
|---|---|---|---|---|
| C16 | 🟠 | **Il tasto Indietro durante una partita la abbandona senza conferma** | `GameSessionScreen` (`BackHandler { onExit() }`) | Uno swipe involontario fa perdere la partita in corso. |
| C17 | 🟡 | **Stato UI perso con rotazione / cambio tema** | `MainActivity` (`selectedTab`, dialog) | Tutto usa `remember` e nessun `rememberSaveable`: ruotando il telefono si torna sempre alla Home. |
| C18 | 🟡 | **Privacy Policy senza gestione del Back** | `ShellDestination.Privacy` | Dentro l'app autenticata il tasto Indietro chiude l'app invece di tornare alla Home. |
| C19 | 🟡 | **`MainActivity` con `launchMode` standard** | `AndroidManifest.xml` | Widget e notifiche con `CLEAR_TOP` ricreano l'Activity (flash, stato perso) invece di consegnare il nuovo Intent a quella esistente. |
| C20 | 🟡 | **Selezionare un percorso cambia silenziosamente l'aspetto dell'app** | `MainActivity.onSelectProgram` | Scegliere il programma «Over 65» applica il preset Senior (testo +16 %, bordi spessi) a tutta l'app senza avvisare. |
| C21 | 🔵 | **Fase di gioco come stringa** | `GameSessionScreen` (`"tutorial"`, `"countdown"`…) | Nessun controllo del compilatore sugli stati; meglio un `enum`. |

### 1.3 Sicurezza, privacy, conformità

| # | Gravità | Problema | Dove | Dettaglio |
|---|---|---|---|---|
| S1 | 🟠 | **PIN «0000» finto, mostrato in chiaro** | `AuthScreen`, `strings.xml` | Il «codice di accesso» è scritto nel testo dell'interfaccia: non protegge nulla e confonde l'utente. |
| S2 | 🟠 | **Dati personali inviati al modello AI** | `AiCoachService` | Il prompt include il nome dell'utente, che non serve al consiglio: viola la minimizzazione dichiarata nell'informativa. |
| S3 | 🟡 | **Regole di backup vuote** | `backup_rules.xml`, `data_extraction_rules.xml` | Viene salvato tutto, incluso il segreto di debug di App Check e la cache Firestore di un altro account. |
| S4 | 🟡 | **Release senza offuscamento/riduzione** | `app/build.gradle.kts` (`isMinifyEnabled = false`) | APK più grande e codice facilmente leggibile. |
| S5 | 🟡 | **`google-services.json` non ignorato da git** | `.gitignore` | Facile fare commit per errore della configurazione Firebase. |
| S6 | 🔵 | **App Check su Android con reCAPTCHA** | `AppCheckSetup.kt` | Per le app Android il provider consigliato è Play Integrity (reCAPTCHA è pensato per il web). |
| S7 | 🔵 | **Modello AI potenzialmente inesistente** | `AiCoachService.modelFallbackChain` | `gemini-3.8-flash` va verificato sulla console Firebase; ogni chiamata fallita costa fino a 35 s prima del fallback. |

### 1.4 Build e infrastruttura

| # | Gravità | Problema | Dettaglio |
|---|---|---|---|
| B1 | 🟠 | **Manca il Gradle Wrapper** (`gradlew`, `gradle-wrapper.jar`) | Il progetto non si compila «così com'è» né da Android Studio senza configurazione manuale; la CI deve installare Gradle a parte. |
| B2 | 🟠 | **Compose BOM 2024.09 (Material 3 1.3)** | Mancano tutti i componenti Material 3 Expressive (MotionScheme, MaterialShapes, LoadingIndicator, ShortNavigationBar, indicatori «wavy», bottoni con morph). |
| B3 | 🟡 | **CI: test ignorati** | La pipeline esegue solo una classe di test e con `continue-on-error: true`: un test rotto non blocca mai la build. |
| B4 | 🔵 | **Font statici a peso singolo** | `space_grotesk.ttf`, `plus_jakarta_sans.ttf` sono solo «Regular» ma vengono dichiarati anche come Medium/SemiBold/Bold → il grassetto è sintetizzato (meno nitido). |
| B5 | 🔵 | **Dipendenze commentate e inutilizzate** nel version catalog (Room, Retrofit, CameraX, Moshi, Location…). |

---

## 2. Problemi di UI / UX

### 2.1 Sistema visivo

| # | Gravità | Problema | Dettaglio |
|---|---|---|---|
| U1 | 🟠 | **Colori Material 3 incompleti → componenti viola «di default»** | Gli schemi colore definiscono solo i ruoli base: `surfaceContainer*`, `surfaceBright/Dim`, `inverse*`, `scrim` restano quelli del tema base Material (lavanda). Barra di navigazione, bottom sheet, dialog, menu e chip mostrano tinte viola che non c'entrano con il tema scelto (salvia, ambra, blu…). |
| U2 | 🟠 | **Nessuna adozione di Material 3 Expressive** | Niente MotionScheme a molle, niente forme espressive/morph, niente indicatori di caricamento espressivi; le animazioni sono `tween` con easing standard e scale-fade generici. |
| U3 | 🟡 | **Animazione del tema parziale** | Solo 15 colori su ~35 vengono animati al cambio tema: gli altri «scattano», creando un passaggio disallineato. |
| U4 | 🟡 | **Animazioni infinite sempre attive** | Aura ambientale (16 s in loop) e riflesso del pulsante principale girano sempre, anche con «Rimuovi animazioni» attivo nelle impostazioni di sistema: consumo batteria e problema di accessibilità (vestibolare). |
| U5 | 🟡 | **Etichette in font monospace** | `labelMedium`/`labelSmall` usano JetBrains Mono: le etichette della barra di navigazione e dei chip sembrano codice. |
| U6 | 🟡 | **Flash bianco all'avvio in tema scuro** | Il tema XML è `DeviceDefault` senza colore di sfondo né splash screen. |
| U7 | 🔵 | Forme incoerenti: angoli 10/12/13/14/16/22/24/28 dp scritti a mano ovunque invece di usare la scala di forme del tema. |

### 2.2 Home

| # | Gravità | Problema | Dettaglio |
|---|---|---|---|
| U8 | 🟠 | **Home sovraccarica** | 9 blocchi con 20+ elementi interattivi, 3 icone nell'header (tema, guida, impostazioni) — il tema è duplicato anche in Impostazioni. Gerarchia visiva debole: il pulsante principale arriva solo dopo chip, anelli e toggle. |
| U9 | 🟡 | **Anelli che mostrano un falso progresso** | Un pilastro non completato disegna comunque un arco di 54°, che sembra un 15 % di avanzamento. |
| U10 | 🟡 | **Contatore «x/1 protetto»** | Il denominatore «1» è fisso anche se i cristalli possono arrivare a 10. |
| U11 | 🟡 | **Contatore «x/4» con circuiti a 2–5 tappe** | L'anello «x/4» è indipendente dalla durata del rituale scelto. |
| U12 | 🟡 | **Colori dei pilastri sbagliati nelle scorciatoie** | «Circuito Sinaptico» (Logica) usa il colore Memoria; «Bussola Empatica» (Empatia) usa il colore Riflessi. |
| U13 | 🟡 | **Gergo tecnico per l'utente finale** | «BFS 90°», «Director», «Fair-Seed», «DLPFC», «seed #123456» nei testi visibili. |
| U14 | 🟡 | **Pulsante «Dopo» non accessibile** | Nel banner del duello è una `Surface` cliccabile senza ruolo «pulsante» e con area di tocco < 48 dp. |

### 2.3 Gioco e risultati

| # | Gravità | Problema | Dettaglio |
|---|---|---|---|
| U15 | 🟡 | Conto alla rovescia piatto: numero che scala, nessuna forma o ritmo; il tocco non è sincronizzato con la vibrazione. |
| U16 | 🟡 | Schermata risultati lunga, con 4–6 pulsanti dello stesso peso visivo; il pulsante principale non risalta. |
| U17 | 🟡 | «Micro-Scintilla 60s» e il widget promettono 45/60 secondi, ma non esiste alcun limite di tempo reale. |
| U18 | 🔵 | Feedback corretto/errato affidato soprattutto al colore (verde/rosso): poco leggibile per daltonici. |

### 2.4 Catalogo, impostazioni, onboarding

| # | Gravità | Problema | Dettaglio |
|---|---|---|---|
| U19 | 🟡 | Etichetta «bonus premium» in un'app dichiarata 100 % gratuita: suggerisce contenuti a pagamento. |
| U20 | 🟡 | Due dialog di consenso consecutivi al primo avvio (termini + statistiche): il consenso statistiche è già nel primo. |
| U21 | 🟡 | Caricamenti con `CircularProgressIndicator` generico e testo «Sincronizzazione profilo…» anche in locale. |
| U22 | 🔵 | Testi quasi tutti scritti nel codice Kotlin invece che in `strings.xml`: impossibile tradurre l'app. |

---

## 3. Altri problemi (prodotto, contenuti, qualità)

| # | Gravità | Problema |
|---|---|---|
| A1 | 🟡 | Punteggi su scale diverse a seconda del gioco (es. Matrici max ~1010, Luce max ~1000, altri fino a migliaia): media, record e «Indice di Velocità» confrontano grandezze diverse. |
| A2 | 🟡 | Empatia ha solo 2 giochi contro i 6 di Logica: il «bilanciamento a 4 pilastri» spinge sempre gli stessi 2 esercizi. |
| A3 | 🔵 | Il catalogo dice «18 giochi» in `metadata.json`, il dispatcher dice «17». |
| A4 | 🔵 | Test: nessun test sulla logica di serie/sblocco/freeze (la parte più delicata), che è proprio quella che contiene il bug C2. |
| A5 | 🔵 | I timer dei giochi continuano a girare con l'app in background (nessuna pausa su `ON_PAUSE`). |

---

## 4. Nuove funzionalità proposte

| # | Funzionalità | Valore |
|---|---|---|
| F1 | **Pausa automatica** della partita quando l'app va in background, con ripresa e conto alla rovescia. | Risultati equi, niente partite «rovinate». |
| F2 | **Riepilogo settimanale con notifica la domenica** (usa già `WeeklyStoryEngine`). | Retention senza dark pattern. |
| F3 | **Sync locale→cloud**: quando un utente in modalità offline accede con Google, proporre di importare i progressi locali. | Nessuna perdita di dati al passaggio. |
| F4 | **Scorciatoie dinamiche (App Shortcuts)**: «Rituale di oggi», «Lampo», «Torneo» dal long-press sull'icona. | Accesso in 1 tocco. |
| F5 | **Tema dinamico Material You** (colori dallo sfondo, Android 12+) come quinta palette. | Coerenza col sistema. |
| F6 | **Normalizzazione dei punteggi 0–1000** per tutti i giochi + grafico per gioco. | Confronti sensati (risolve A1). |
| F7 | **Nuovi giochi Empatia** (riconoscimento emozioni da micro-espressioni stilizzate, prosodia di frasi). | Bilancia i pilastri (A2). |
| F8 | **Modalità alto contrasto / daltonici** con icone ✓/✗ oltre al colore. | Accessibilità (U18). |
| F9 | **Widget «Glance»** ridimensionabile con anelli disegnati e tema dinamico. | Widget moderno. |
| F10 | **Localizzazione inglese** dopo l'estrazione delle stringhe (U22). | Mercato più ampio. |
| F11 | **Haptics espressive** sincronizzate col conto alla rovescia e con le risposte. | Feedback tattile coerente con M3 Expressive. |
| F12 | **Backup/ripristino locale** (export/import JSON) anche in modalità offline. | Portabilità dei dati. |

---

## 5. Piano di intervento

1. **Build**: Gradle Wrapper, Compose BOM 2026.11 (Material 3 1.5 con API Expressive), minify release, CI con tutti i test.
2. **Logica**: nuovo motore puro `ProgressionCalculator` (unica fonte per serie/freeze/sblocchi/statistiche) usato da cloud e locale; scritture atomiche `WriteBatch` non bloccanti; risultato mostrato subito; persistenza della modalità offline; data dinamica.
3. **Correttezza**: duelli/tornei equi, analytics corrette, widget datato, export su file, cancellazione completa.
4. **UX**: conferma uscita dal gioco, Back gestito ovunque, stato salvato su rotazione, nessun cambio di tema implicito, PIN rimosso.
5. **Design Material 3 Expressive**: `MaterialExpressiveTheme` + `MotionScheme.expressive()`, schema colori completo, scala di forme espressiva, `MaterialShapes` con **morph** (navigazione, icone dei pilastri, conto alla rovescia, badge risultato, avatar), `LoadingIndicator` espressivo, indicatori **wavy** per anelli e progressi, bottoni con morph alla pressione, rispetto di «Rimuovi animazioni».

---

## 6. Stato delle correzioni

Tutte le correzioni precedenti sono state committate e pushate su `origin/main` (build CI verde con APK debug).

### Riepilogo per commit
- **Baseline locale → `c8b317e`** (qualità, correttezza e polish M3E):
  - **Progressione unica e testata (`C2`, `C3`, `C7`, `A4`)**: `engine/ProgressionCalculator.kt` unifica streak, Ghiaccio, sblocco livelli, rating e aggregati giornalieri; `daysBetween` regge i cambi d'ora legale.
  - **Modalità offline persistente (`C1`, `C5`, `C6`)**: `LocalProgressStore` salva profilo, sessioni, statistiche e badge su dispositivo; `dateKey`/`monthKey`/`formatUtcIso` centralizzati.
  - **Firestore & GDPR (`C4`, `C13`, `C14`)**: scritture e cancellazioni in `WriteBatch`, export GDPR JSON via `FileProvider` (allineato anche offline), pulizia dati locali al logout/cancellazione.
  - **Sessione di gioco e equità (`C8`, `C9`, `C10`, `C11`, `C16`, `C21`, `A5`, `F1`)**: `GamePhase` enum, pausa automatica su `ON_PAUSE` + pausa manuale con ripresa, `duelSeed` valorizzato solo in modalità competitiva, gestione esplicita del duello «aperto» (score 0), replay equo per duelli e tornei, conferma uscita.
  - **Navigazione, stato e UI/UX (`C17`, `C18`, `C19`, `U1`–`U16`, `U20`, `U21`)**: `MaterialExpressiveTheme` + `MotionScheme.expressive()`, morph `MaterialShapes`, `ShortNavigationBar` / `WideNavigationRail`, contrasto `onAccent` in tema scuro, pulizia gergo tecnico, `asUiStateFlow` deduplicato nel ViewModel.
  - **Build e privacy (`B1`, `B2`, `B3`, `B4`, `S1`, `S2`, `S3`, `S4`, `S5`)**: Gradle Wrapper, Compose BOM 2026.11 (Material 3 1.5, compileSdk 37), R8 in release, CI con test bloccanti, rimosso PIN finto e nome dal prompt AI, `.gitignore` per `google-services.json`, regole di backup esplicite.
- **`aff79c7`** (6 miglioramenti ad alto impatto):
  - **Sync locale → cloud (`F3`)**: dialogo e importazione `importLocalProgress` quando un utente offline accede con Google.
  - **Sfida lampo con timer reale 60s (`U17`)**: countdown effettivo per la modalità micro-sessione.
  - **Normalizzazione punteggi 0–1000 (`A1`, `F6`)**: `ScoreNormalizer` su tutti i 17 giochi (`A3` riallineato).
  - **Sicurezza Firestore (`firestore.rules`)**: regole rafforzate con validazione campi/range (7/7 test emulatore superati).
  - **Coach AI & App Check (`S6`, `S7`)**: modelli aggiornati (`gemini-3.8-flash`, `gemini-3.5-flash-lite`, timeout 15s) e nota di configurazione Play Integrity.
  - **Localizzazione inglese (`U22`, `F10`)**: aggiunta base `values-en/strings.xml`.
- **`bf56bb3`** (spiegazioni puzzle a ritmo utente):
  - Scheda condivisa `ExplanationFeedbackCard` con pulsante «Continua» / «Vedi risultati» in *Matrici Astratte*, *Sequenze Nascoste*, *Piegamento 3D* e *Bussola Empatica*.
- **Batch `ec95ed2`** (launcher Android, tema dinamico e riepilogo domenicale):
  - **App Shortcuts (`F4`, implementazione statica XML)**: scorciatoie statiche `xml/shortcuts.xml` (*Rituale di oggi*, *Sfida lampo*, *Torneo*) collegate a `MainActivity` (al posto di shortcut dinamiche a runtime, poiché le 3 voci sono stabili).
  - **Tema dinamico Material You (`F5`)**: toggle Android 12+ (`useDynamicColor`) in `GlobalThemeManager`, `Theme.kt` e `ProfileScreen.kt` (locale al dispositivo, compatibile con le regole Firestore).
  - **Widget modernizzato con colori dinamici (`F9`, `C12`, deviazione intenzionale da Glance)**: implementato con `AppWidgetProvider` + `RemoteViews` XML e palette `values-v31` / `values-night-v31` (evita dipendenze Glance alpha) + fallback chiaro/scuro, CTA pill, indicatori `●`/`○` e `ProgressBar` degli anelli.
  - **Riepilogo settimanale domenicale (`F2`)**: `WeeklyStoryWorker` via WorkManager (domenica ore 18:00) basato su `WeeklyStoryEngine`, sincronizzato con le preferenze promemoria e apertura diretta del tab *Progressi*.
- **Batch post-audit** (fix da `2026-12-21_AUDIT_REPORT.md`):
  - **Intent & rotazione (`MainActivity.kt`)**: pulizia degli extra consumati con `removeExtra(...)` e `rememberSaveable` per `showWeeklyTournamentSheet`.
  - **Worker settimanale cloud-ready (`ReminderHelper.kt`)**: canale di notifica dedicato `WEEKLY_CHANNEL_ID`, snapshot leggero sincronizzato da `MainActivity` (funziona anche per utenti Google Cloud), skip silenzioso se `sessionsThisWeek == 0`, `withContext(Dispatchers.IO)` in `WeeklyStoryWorker`, singola chiamata `dateKey()` e `ExistingPeriodicWorkPolicy.KEEP` per non resettare la domenica quando si cambia l'ora del promemoria giornaliero.
  - **Tema & Compose (`GlobalThemeManager.kt`, `Theme.kt`, `ProfileScreen.kt`)**: disattivazione atomica di `useDynamicColor` dentro `setAppTheme`, `styleTokens` memoizzato con `remember`, aggiornamento `reduceMotion` su `ON_RESUME`, `AnimatedVisibility` sul `Check` del tema selezionato e semantica `Role.Switch` + `stateDescription` su `ToggleRow`.
  - **Widget a11y, preview & i18n**: `importantForAccessibility="no"` sui simboli `●`/`○` e sulla `ProgressBar`, CTA con `minHeight="40dp"`, `android:previewLayout`, contrasto dark `system_neutral2_600` per `widget_dot_idle` e stringhe del widget localizzate in IT/EN.
- **Batch Expressive Bento (`0751fdd` → `758c2bd`)**:
  - Nuovo logo vettoriale a 4 pilastri (adaptive + monochrome Android 13+), bottom bar flottante a pillola, `BentoTokens.kt` e `DESIGN.md` estesi a *Oggi*, *Allenati*, *Progressi*, *Profilo*, *Risultati* e dialoghi (`U7` risolto).
- **Batch pulizia pre-release**:
  - **Residuo `S1` (`GoogleSignInHelper.kt`)**: rimosse le ultime due stringhe di errore che citavano `PIN 0000`, sostituite con testo coerente alla modalità offline.
  - **Deprecazione Compose (`TrainScreen.kt`)**: migrato `rememberModalBottomSheetState` a `rememberBottomSheetState(initialValue = SheetValue.Hidden, ...)`.
  - **Pulizia version catalog (`B5`, `gradle/libs.versions.toml`)**: rimosse voci inutilizzate (`room`, `retrofit`, `converter-moshi`, `moshi`, `play-services-location`).
  - **Riallineamento voci già chiuse nel codice**: spuntate esplicitamente **`C15`** (nessun `activeGame!!` / `snackbarMsg!!`), **`C20`** (`onSelectProgram` avvisa esplicitamente quando attiva la modalità senza timer) e **`U7`** (consolidato in `BentoTokens.kt`).
  - **Skill locali**: aggiunte le 6 skill essenziali in `.agents/skills/`.
- **Batch Empatia + Accessibilità (`A2`/`F7`, `U18`/`F8`) + Shortcut Icons**:
  - **3° gioco di Empatia (`A2`/`F7`)**: aggiunto **`tone-radar` (*Radar del Tono*)** (`ToneRadarEngine.kt`, `ToneRadarBoard.kt`, test in `ToneRadarEngineTest.kt`) — 16 micro-scenari di decodifica sottotesto/bisogno con shuffle deterministico, `ScoreNormalizer`, `WeeklyTournamentEngine` e `GAMES_CATALOG` portato a **18 giochi** (3 Empatia).
  - **Accessibilità daltonici / alto contrasto (`U18`/`F8`)**: badge **✓ / ✗** con icone `CheckCircle`/`Cancel`, testi brevi e `contentDescription` TalkBack aggiunti a `ExplanationFeedbackCard` (condivisa tra *Matrici*, *Sequenze*, *Piegamento 3D*, *Bussola Empatica*), `SocialEmpathyBoard`, `ToneRadarBoard`, *Calcolo Lampo* e *Bussola Lessicale*.
  - **Icone dedicate App Shortcuts**: create `ic_shortcut_daily.xml`, `ic_shortcut_spark.xml` e `ic_shortcut_tournament.xml` e collegate in `shortcuts.xml`.

- **Batch post-focus group** (dalle 3 azioni prioritarie):
  - **Ritmo vs riflessione**: aggiunto toggle opzionale **`Avanzamento automatico`** (default OFF) in *Profilo > Allenamento* (`TrainingPreferencesStore`) integrato in `ExplanationFeedbackCard`, e ribilanciato `ToneRadarEngine.calculateScore` a **~90% accuratezza / ~10% ritmo** per premiare la riflessione empatica.
  - **Import backup offline (`F12`)**: aggiunto `LocalProgressStore.parseOfflineBackupJson`, `AllenaMenteViewModel.importOfflineBackupJson` e la voce *Importa backup locale* in *Profilo > Privacy* (con selettore file `OpenDocument` e test di round-trip).
  - **Localizzazione inglese (`U22`/`F10`)**: aggiunte stringhe IT/EN per preferenze, allenamento, privacy, notifiche, auto-avanzamento e import offline.

### Verifica
- Test unitari JUnit + Robolectric (`./gradlew :app:testDebugUnitTest`) e build debug (`./gradlew :app:assembleDebug`) eseguiti e verdi in CI (GitHub Actions `AllenaMente-Debug-APK`).
- Regole Firestore validate sull'emulatore (7/7 test passati in `aff79c7`).

### Ancora aperto / Miglioramenti futuri
- **Verifiche con credenziali reali**: test end-to-end su dispositivo fisico di Google Sign-In, sync Firestore, Coach AI e App Check Play Integrity (richiedono il vero `google-services.json` non tracciato in git).
- **Localizzazione completa (`U22`, `F10`)**: completare l'estrazione delle stringhe residue dei testi narrativi lunghi dei giochi e di `WeeklyStoryEngine.kt` in `strings.xml`.
