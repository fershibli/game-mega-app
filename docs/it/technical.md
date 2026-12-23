# Progetto tecnico

🌐 [English](../en/technical.md) · [Português](../pt-BR/technical.md) · [Español](../es/technical.md) · [Français](../fr/technical.md) · **Italiano** · [Deutsch](../de/technical.md) · [Русский](../ru/technical.md) · [日本語](../ja/technical.md) · [中文](../zh-CN/technical.md) · [العربية](../ar/technical.md)

## Indice

1. [Scelta della tecnologia](#scelta-della-tecnologia)
2. [Architettura](#architettura)
3. [Struttura del progetto](#struttura-del-progetto)
4. [Navigazione, configurazione iniziale e impostazioni](#navigazione-configurazione-iniziale-e-impostazioni)
5. [Salvataggio: partite in corso e mondi permanenti](#salvataggio-partite-in-corso-e-mondi-permanenti)
6. [Tempo di attesa, animazioni e vibrazione](#tempo-di-attesa-animazioni-e-vibrazione)
7. [Zoom e gesti con una mano](#zoom-e-gesti-con-una-mano)
8. [Grafica senza immagini](#grafica-senza-immagini)
9. [Impara a giocare e le lezioni](#impara-a-giocare-e-le-lezioni)
10. [Giocare a turno su un solo telefono](#giocare-a-turno-su-un-solo-telefono)
11. [Generatori di rompicapi](#generatori-di-rompicapi)
12. [Avversari al computer](#avversari-al-computer)
13. [Internazionalizzazione](#internazionalizzazione)
14. [Test](#test)

## Scelta della tecnologia

La richiesta era “React Native se possibile, ma scegli quello che pesa meno in dimensioni, RAM e CPU; solo Android”. Le opzioni sono state confrontate:

| | React Native (Hermes) | Flutter | **Kotlin + Jetpack Compose** |
|---|---|---|---|
| APK di release per questa app | ~15–25 MB (motore JS + core di RN per ABI) | ~8–12 MB (motore per ABI) | **~4,5 MB** con tutti i 57 giochi (misurato) |
| Runtime aggiuntivo in memoria | motore JS + bridge | Dart VM + Skia/Impeller | nessuno (gira su ART) |
| Disegno dei tabelloni / zoom con due dita | servono librerie in più (Skia, gesture handler, reanimated) | integrato | integrato (`Canvas`, input del puntatore) |
| Accessibilità nativa di Android (TalkBack, dimensione del carattere) | attraverso un bridge | implementazione propria | diretta |

*Le dimensioni di React Native e Flutter sono valori tipici per app piccole; solo la dimensione con Compose è stata misurata su questo progetto. La prima versione, con 11 giochi, pesava circa 1,3 MB.*

**Decisione:** **Kotlin + Jetpack Compose** nativi, una sola activity, nessun motore di gioco, nessuna immagine tra le risorse. Compose fa parte delle librerie della piattaforma Android (AndroidX), quindi l’APK contiene solo le parti effettivamente usate dopo la riduzione con R8.

Altre scelte che mantengono l’app piccola e verificabile:

- Nessuna libreria di navigazione: la navigazione è una piccola sealed interface (`Screen`).
- Niente DataStore/Room: le impostazioni e le scelte ricordate usano `SharedPreferences`; ogni partita in corso e ogni mondo permanente è un file JSON scritto in modo atomico.
- Niente font di icone né immagini: le icone e tutta la grafica dei giochi sono disegnate in `DrawScope`, comprese le scene in pixel art.
- Nessuna autorizzazione e niente internet: l’app non può inviare niente da nessuna parte.
- Android 7.0 (API 24) come minimo, per supportare i telefoni più vecchi che spesso le persone anziane ricevono da altri.

## Architettura

```
MainActivity
 └─ MegaGamesApp (state machine, see "Navigation")
     ├─ MegaGamesTheme ── palette (6 variants), language, text and piece size, settings as CompositionLocals
     ├─ SetupScreen (first run) / HomeScreen / SettingsScreen
     ├─ IntroScreen → VariantScreen → ModeScreen → DifficultyScreen → TableScreen
     ├─ HowToScreen (Learn to play page) / TutorialScreen (lesson on the game's own board)
     └─ GameScreen ── TopBar + gear, in-game settings, "continue?", restart and end-of-game dialogs
          └─ GameContent(game) ── one composable per game
               └─ LoadGame(host, serializer, create)   ← restores or generates the state, autosaves every change
                    └─ GameLayout(status, ZoomableBoard(board), controls)
```

Ogni gioco è diviso in:

- un **motore** (`<Game>Engine.kt`): Kotlin puro, senza dipendenze da Android, stato `@Serializable` immutabile, deterministico e coperto per intero dai test unitari;
- una **schermata** (`<Game>Game.kt`): interfaccia Compose che disegna lo stato su un `Canvas` e trasforma i tocchi in chiamate al motore;
- spesso la sua **grafica** (`<Game>Art.kt`): il codice di disegno, tenuto separato dalla schermata.

Gli avversari al computer e i generatori più pesanti girano su `Dispatchers.Default`, così l’interfaccia non si blocca mai, e il computer mostra le sue mosse passo per passo.

## Struttura del progetto

```
app/src/main/java/io/github/fershibli/megagames/
├── MainActivity.kt
├── core/
│   ├── Model.kt          GameId (every game, its category, variants, tables, levels), Difficulty, PlaySetup
│   ├── Settings.kt       Settings, SettingsStore, ChoiceStore (remembered choices, home order), AppLanguage
│   ├── SaveStore.kt      SavedGame, SaveStore (one game in progress per game), GameHost
│   ├── WorldStore.kt     lasting state of the pastimes and the best scores
│   ├── Tutorial.kt       the lesson model;  HowTo.kt  the Learn to play pages
│   └── GameLanguages.kt  games that cannot be played in every language
├── ui/
│   ├── MegaGamesApp.kt   navigation
│   ├── theme/            Palette.kt (6 palettes), Theme.kt, Pacing.kt (waits and animations), Haptics.kt
│   ├── components/       buttons, top bar, gear, ZoomableBoard, zoom hint, GameLayout, Handoff, TutorialGuide, Markdown
│   ├── art/              cards, suits, mahjong tiles, 3D blocks, glossy discs, PixelArt.kt, home thumbnails
│   └── screens/          Setup, Home, Intro, Variant, Mode, Difficulty, Table, HowTo, Tutorial, Settings, Game
└── games/
    ├── GameContent.kt    GameId → screen;  Tutorials.kt  GameId → lesson
    ├── <game>/           one folder per game (57)
    └── cards/ tricks/ words/ numbers/ arcade/ eastern/   pieces shared by several games
app/src/main/assets/
├── crossword/   <lang>.txt for the 10 languages   (ANSWER|clue|level)
├── cryptogram/  <lang>.txt for the 8 languages with an alphabet
└── chess/       famous.pgn   (the famous games replayed in Chess)
app/src/main/res/values*/        strings in 10 languages
docs/<lang>/games/<game>.md       the Learn to play pages (copied into the app at build time)
app/src/test/                     unit, UI-flow, translation, screenshot and benchmark tests
```

Parti condivise: `cards/` (mazzo, disegno delle carte, posti intorno al tavolo, funzioni di supporto per i solitari), `tricks/` (giochi a prese: Sueca, Bisca, Cuori), `words/` (`WordKit`: dizionari e tastiere dei giochi di parole), `numbers/` (tastierino numerico e logica delle somme di Kakuro e Sudoku delle somme), `arcade/` (avvio e pausa dei giochi in movimento, e il record di ogni livello) ed `eastern/` (un solo motore per Scacchi cinesi, Scacchi coreani e Shogi).

## Navigazione, configurazione iniziale e impostazioni

- La **navigazione** è una `sealed interface Screen`. Dal menu a un gioco c’è una sola pagina, `Start` (`StartScreen`): Impara a giocare e tutte le domande che il gioco ha (le regole, con il computer o a turno, la difficoltà, quanti al tavolo, la durata della sfida e il limite di tempo), ognuna come una fila di grandi opzioni con le ultime risposte già scelte (`ChoiceStore`, che conserva anche il livello di ogni gioco), così **Gioca** avvia la partita. Un gioco mostra solo le domande che ha. Il pulsante Indietro del telefono torna all’elenco e, dentro un gioco, apre e chiude le impostazioni di gioco, così nessuno esce da una partita per errore.
- **Configurazione iniziale**: dopo una nuova installazione `SetupScreen` fa poche domande, una per schermata (dimensione del testo, mano, come sono elencati i giochi, chiaro o scuro, difficoltà). Ogni risposta viene salvata subito come impostazione. `skipSetupForExistingUser` viene eseguito una sola volta: chi aggiorna da una versione senza la configurazione (un’impostazione salvata, una partita in corso o un mondo già presente sul telefono) non la vede mai.
- Le **impostazioni** sono una `data class` immutabile, salvata in `SharedPreferences` a ogni modifica e fornita a tutta l’interfaccia tramite `CompositionLocal`. I valori sconosciuti tornano al valore predefinito, così i vecchi file delle impostazioni continuano a caricarsi.
- Le **scelte ricordate** (`ChoiceStore`) non sono impostazioni: le regole, il modo di giocare, i posti, la durata della sfida e il limite di tempo scelti l’ultima volta per ogni gioco (già selezionati, così un tocco avvia il gioco), la lingua scelta per un gioco che non è disponibile nella lingua dell’app, quante volte è stato mostrato ogni avviso di zoom e l’ordine della schermata iniziale (“prima l’ultimo giocato”, conservato sia per l’elenco a gruppi sia per l’elenco unico).
- **Sfide e orologio**: `PlaySetup` contiene `bestOf` (1, 3 o 5) per le partite contro il computer, con le vittorie e le sconfitte fin lì, e `minutes` (0, 5, 10, 20 o 30) per i giochi da soli con livelli. `GameHost.ready` indica quando un gioco è costruito e sullo schermo: solo allora parte l’orologio, perché costruire un rompicapo grande può richiedere un momento.
- L’activity gestisce da sé i cambi di configurazione (`android:configChanges`), così ruotare, piegare o passare alla modalità scura non ricrea mai la schermata e non perde lo stato.

## Salvataggio: partite in corso e mondi permanenti

- **Una partita in corso per gioco** (`SaveStore`): ogni gioco viene salvato in `files/saves/<key>.json`, così lasciare un sudoku per un solitario non fa perdere niente. Un salvataggio contiene la chiave del gioco, il livello, le regole, `PlaySetup`, la lingua di un gioco fissato a una lingua, i secondi rimasti sull’orologio e lo stato proprio del gioco in JSON. Un piccolo file `last` indica quale gioco è stato salvato per ultimo.
- **Salvataggio automatico**: `LoadGame` avvolge lo stato di un gioco in un `MutableState` e lo osserva con `snapshotFlow`; ogni nuovo stato passa da `GameHost.save` a `SaveStore`, che scrive su un unico thread in background, *vince la scrittura più recente* (una scrittura più vecchia ancora in coda cede il passo), attraverso un file temporaneo + rinomina, così un crash non lascia mai un file a metà. `GameHost.finish()` elimina il salvataggio, così le partite finite non vengono riproposte; `GameHost.discard()` lo elimina definitivamente, e nessuna mossa in ritardo o scatto dell’orologio può riportarlo indietro.
- **Vecchi salvataggi**: il JSON viene letto con `ignoreUnknownKeys`, i nuovi campi hanno sempre un valore predefinito e le chiavi salvate (`GameId.key`, nomi delle enum, chiavi delle varianti) non cambiano mai. Fino alla versione 2.0 l’app teneva un unico `current_game.json`; al primo avvio di una versione più recente diventa il salvataggio di quel gioco. Un salvataggio che non si riesce a decodificare viene ignorato e si genera una nuova partita.
- **“Continuare?”**: all’avvio a freddo, solo quando l’impostazione `openLastGame` è attiva (disattivata per impostazione predefinita), `MegaGamesApp` apre con la domanda il gioco salvato per ultimo; altrimenti si apre sulla schermata iniziale, dove ogni gioco con un salvataggio ha un segno ▶ e chiede “continuare o nuova partita?”.
- **Mondi permanenti** (`WorldStore`, `files/worlds/<key>.json`): il Cucciolo, la Fattoria e il Viaggio tengono il loro mondo separato dalle partite in corso, così un nuovo sudoku non cancella mai il cucciolo, e anche diversi altri giochi (Serpente, Puzzle di blocchi, Unisci numeri, Trova le coppie…) vi conservano il record di ogni livello. Il mondo della Fattoria ha una `version` e `FarmRules.migrate` aggiorna le fattorie più vecchie.
- Un salvataggio è qualche kilobyte di testo (`SaveSizeTest`).

## Tempo di attesa, animazioni e vibrazione

- Il **tempo di attesa** (`Pace`: Veloce ×0,6, Normale ×1, Calmo ×2) scala ogni pausa: i turni del computer, la pausa prima che compaiano le cose del giocatore successivo, quanto resta visibile un messaggio. Il codice non chiama mai un `delay` fisso; legge `currentPace` nella composizione e chiama `pace.wait(ms)` negli effetti.
- Le **animazioni** (`Motion`: Disattivate, Delicate, Complete) scalano ogni movimento: `motion.spec(ms)` restituisce uno `snap()` istantaneo quando le animazioni sono disattivate e un tween più lento quando sono delicate; `motion.swing(x)` riduce rimbalzi e scosse.
- La **vibrazione** (`Haptics`) ha tre gruppi che si possono disattivare separatamente (mosse su un tabellone, pulsanti, fine di una partita). Usa il feedback aptico della view, che non richiede autorizzazioni e segue l’impostazione “vibrazione al tocco” del telefono.

## Zoom e gesti con una mano

`ZoomableBoard` avvolge ogni tabellone. Ascolta nel passaggio **Initial** del puntatore, prima che il gioco veda gli eventi:

- Due o più dita (quando *Zoom con due dita* è attivo) → zoom intorno al baricentro delle dita e spostamento, fino a 4×; questi eventi vengono consumati, così il gioco non vede mai un tocco involontario.
- Un dito → passa senza modifiche; i giochi usano normali coordinate locali perché il tabellone viene trasformato con `graphicsLayer` (Compose riconverte automaticamente le coordinate del tocco).
- *Doppio tocco* con una mano: il secondo tocco di un doppio tocco viene consumato; tocco = un passo di zoom (1× → 2× → 3× → 1×), tocco e trascinamento = spostamento.
- *Premi e gira* con una mano: dopo il tempo della pressione prolungata (con feedback aptico) l’angolo del dito intorno al punto premuto comanda uno zoom esponenziale (senso orario = ingrandisce). Il doppio tocco ripristina, doppio tocco e trascinamento sposta.
- **Spostamento con un dito** (`OneFingerPan`): i giochi che si giocano solo con i tocchi (Kakuro, Sudoku delle somme, Mahjong) permettono a un dito di spostare un tabellone ingrandito; il Nonogramma, dove trascinare colora, sposta il tabellone solo con un trascinamento che parte fuori dalla sua area di gioco.
- **Apertura già ingrandita**: con *Dimensione di pezzi e pulsanti* sopra il 100 %, questi quattro giochi si aprono già ingranditi, guardando il punto migliore da cui cominciare (`ZoomAnchor`). Le prime 3 volte che ciascuno lo fa, `ZoomHint` oscura il tabellone e una manina mostra il trascinamento che lo sposta.

Gli spostamenti sono limitati in modo che il tabellone non possa mai essere trascinato fuori dalla vista, e mentre lo zoom è attivo compare un pulsante per ripristinarlo.

## Grafica senza immagini

Tutta la grafica è disegnata in fase di esecuzione con `DrawScope` di Compose, così è nitida a qualsiasi zoom e si ricolora da sola per ciascuna delle sei palette:

- **Profondità**: `raisedBlock()` disegna strati laterali sovrapposti dal chiaro allo scuro più una faccia sfumata (tessere del mahjong, dadi); `glossyDisc()` disegna un’ombra, una sfumatura radiale, un bordo in rilievo e un riflesso (pedine della dama, dischi del reversi, puntini); le carte hanno un’ombra morbida a più strati.
- **Carte**: i simboli dei semi sono tracciati vettoriali; i valori sono grandi in entrambi gli angoli in alto, così le carte sovrapposte restano leggibili; le figure hanno una corona; la palette per daltonici usa un mazzo a quattro colori; in francese si usano R/D/V per Re/Regina/Fante.
- **Mahjong**: cerchi, bambù (con il tradizionale uccello sull’1), caratteri (numeri cinesi + 萬), venti, draghi, fiori e stagioni, più un indice occidentale nell’angolo.
- **Pixel art** (`ui/art/PixelArt.kt`): la Fattoria, il Sentiero della vita, il Parcheggio, il Viaggio, il Cucciolo e il tavolo del Flipper sono piccole immagini scritte nel codice come righe di caratteri, compresse in un `IntArray` di sequenze (colonna, riga, lunghezza, colore) e disegnate su pixel interi. Una griglia isometrica 2:1 posiziona le caselle della fattoria, e `PixelColors` adatta a ogni palette i colori accoglienti condivisi.
- **Miniature della schermata iniziale**: l’immagine di ogni gioco nella schermata iniziale è disegnata da `Thumbnails.kt`, con un nome letto ad alta voce per TalkBack.
- **Palette**: Normale, Alto contrasto e Adatto ai daltonici (Okabe–Ito), ognuna chiara e scura. Nelle palette accessibili ogni pezzo colorato ha anche una forma (`drawSymbol`).

## Impara a giocare e le lezioni

- **Impara a giocare** mostra la pagina del gioco presa dalla documentazione: il task Gradle `HowToPages` copia `docs/<lang>/games/<game>.md` negli asset dell’app, così la pagina nell’app e la pagina su GitHub sono lo stesso file. `HowTo.clean` toglie la barra delle lingue, le immagini e i contenitori HTML, e `Markdown.kt` disegna il piccolo sottoinsieme che le pagine usano (titoli, paragrafi, elenchi, tabelle, grassetto). Una lingua senza la pagina ripiega sull’inglese.
- **Lezioni** (`Tutorial`): una posizione preparata per la lezione più pochi passaggi, ognuno dei quali dice una cosa su un punto del tabellone. Un passaggio è `READ` (lo indica soltanto), `SHOW` (una mano gioca la mossa) o `TRY` (solo quel punto risponde al tocco). Il gioco dice alla lezione dove sono i suoi punti e come giocarli tramite `TutorialGuide`, così la lezione si svolge sulla schermata stessa del gioco. Giochi con una lezione: Solitario, Sudoku, Buraco, Mahjong e il Viaggio (`games/Tutorials.kt`); ogni nuovo gioco ne ha una.

## Giocare a turno su un solo telefono

- Un gioco con `takeTurns` aggiunge “A turno su questo telefono” alla schermata della modalità; `tables` elenca con quanti posti si può giocare (`TableSize`, con un numero di squadre, così gli stessi 4 o 6 posti si possono offrire in coppie, in terzetti o ognuno per sé).
- `Handoff` copre lo schermo tra un turno e l’altro. Finché la sua fase non è `PLAYING`, il gioco nasconde tutto ciò che è privato di un giocatore (carte in mano, navi, un leggio). La copertura mostra chi gioca dopo; un tocco oscura la scena, passa al lato del tavolo di quel giocatore, aspetta (seguendo il tempo di attesa) e poi mostra le sue cose. Il tabellone non si gira mai.
- Una partita giocata da persone finisce con `GameOutcome(shared = true)`: nessuno ha vinto contro il telefono, quindi la fine dice “Fine della partita” e chi ha vinto.

## Generatori di rompicapi

| Gioco | Metodo | Garanzia (testata) |
|---|---|---|
| Sudoku | Griglia completa casuale con backtracking; si tolgono gli indizi in ordine casuale, tenendo ogni rimozione solo se un contatore di soluzioni (backtracking sulla casella più vincolata, si ferma a 2) trova ancora esattamente una soluzione. | Soluzione unica; numero di indizi per livello |
| Sudoku delle somme | Un sudoku completo casuale, gabbie casuali fatte crescere casella per casella; un risolutore che ragiona come una persona (con le tecniche del livello) divide la gabbia dove si blocca e riprova. | Si risolve con la sola logica, quindi esattamente una soluzione |
| Kakuro | Uno schema simmetrico casuale con sequenze da 2 fino al massimo del livello, un riempimento casuale (backtracking), somme lette da esso; finché la logica non riesce a determinare ogni casella, si cambia una cifra non determinata. | Si risolve con la sola logica, quindi esattamente una soluzione |
| Nonogramma | Immagini fatte a mano (o uno schema simmetrico casuale), tenute solo quando guardare una riga alla volta basta sempre a trovare un’altra casella. | Immagine unica, non serve mai tirare a indovinare |
| Mahjong | Schemi fissi (torre 48, fortezza 96, tartaruga 144 messa in verticale). Le facce vengono assegnate *simulando la partita al contrario*: si tolgono ripetutamente due posizioni libere in quel momento e si dà loro una coppia corrispondente. Mescola ripete questo procedimento sulle tessere rimaste. | Ogni distribuzione e ogni rimescolata è risolvibile |
| Celle libere | Distribuzioni casuali controllate da un risolutore best-first: Facile si vince con due celle libere, Medio ne richiede tre, Difficile tutte e quattro. Lo stesso risolutore fornisce i suggerimenti. | Ogni distribuzione si può vincere |
| Spingi casse | Le casse partono sui loro bersagli e vengono tirate via con mosse casuali all’indietro; un risolutore in ampiezza trova il minor numero di spinte. | Ogni stanza si può risolvere |
| Parcheggio | Veicoli casuali intorno all’auto rossa; tra tutte le disposizioni che possono raggiungere, la partenza è una il cui minor numero di mosse per uscire rientra nell’intervallo del livello. | Risolvibile, con un numero minimo di mosse noto |
| Bottiglie colorate | I colori del livello vengono mescolati in bottiglie piene, più due vuote; un risolutore in profondità (che ricorda gli stati della mensola) tiene solo le mensole che sa ordinare e scarta le bottiglie che iniziano con un solo colore o una lunga serie. Lo stesso risolutore dà i suggerimenti. Poi un giocatore che versa senza pensare in anticipo gioca la mensola 16 volte, sempre con gli stessi semi: Facile tiene le mensole che quel giocatore vince da 7 a 12 volte, Medio da 2 a 6 e Difficile al massimo una, così ogni livello chiede più pianificazione. Le bottiglie più alte (medie, e provette alte fino a 12 strati) usano meno colori perché la ricerca resti veloce. | Ogni mensola si può ordinare |
| Spegni le luci | Tocchi casuali a partire da un tabellone spento; il risolutore tratta la griglia come un sistema di equazioni (eliminazione di Gauss). | Risolvibile; il suggerimento segue la soluzione più breve |
| Labirinto | Un labirinto perfetto scavato con una visita in profondità (recursive backtracker). | Ogni casella è raggiungibile; una sola strada fino alla casa |
| Tubi | Albero di copertura casuale fatto crescere dalla sorgente centrale (Prim randomizzato, evitando gli incroci a 4 vie), poi ogni pezzo viene ruotato a caso. | Connesso, senza cicli, risolvibile; mai già risolto |
| Unisci i colori | Un cammino hamiltoniano (a serpentina) reso casuale con migliaia di mosse “backbite”, poi tagliato in segmenti colorati di ≥3 caselle le cui estremità non sono adiacenti. | Risolvibile riempiendo tutto il tabellone |
| Cruciverba | Parole adatte al livello e non usate nelle ultime partite (prima una parola lunga casuale, poi un ordine in gran parte mescolato), messe solo dove incrociano lettere già presenti, senza mai toccare altre parole di lato; il migliore di fino a 60 tentativi; numerato come un cruciverba stampato. | Nessuno scontro di lettere; numero di parole previsto per livello |
| Puntini | Colori casuali; riempimento dopo la caduta; il tabellone viene rimescolato se non esiste nessuna mossa. | Esiste sempre una mossa |
| Giochi di carte | Mescolata equa di uno o due mazzi (`kotlin.random`). | — |

## Avversari al computer

Come richiesto, prima si è valutato un motore già pronto:

- **GNU Backgammon** è il motore open source di riferimento per il backgammon, ma è scritto in C sotto licenza GPL e andrebbe compilato con l’NDK per ogni tipo di CPU, aggiungendo megabyte e costringendo tutta l’app sotto la GPL.
- Per il **Buraco** non esiste nessun motore open source affermato (solo progetti amatoriali e discussioni nei forum).

Per questo gli avversari sono scritti apposta per questa app, in Kotlin puro. **Il computer non guarda mai le informazioni nascoste**: nei giochi di carte vede solo la propria mano e quello che è stato giocato sul tavolo, e quando deve indovinare immagina possibili distribuzioni delle carte che non ha visto.

**Reversi**: minimax con potatura alfa-beta. Valutazione: una tabella di pesi posizionali (angoli +100, le caselle vicino agli angoli −20/−50), mobilità e numero di dischi verso la fine. Facile: profondità 1 con il 35 % di mosse casuali. Medio: profondità 3 (8 nel finale). Difficile: profondità 6 e una ricerca completa delle ultime 12 caselle vuote (finale perfetto).

**Backgammon**: generazione completa delle mosse (rientro dalla barra, colpi, uscita con la regola del dado più alto, regola “usa entrambi i dadi / il dado più grande”) su una vista relativa al giocatore. Valutazione: differenza nel conteggio dei punti (pip count), punte occupate pesate per importanza, lunghezza del blocco (prime), ancore, esposizione delle pedine scoperte stimata dal numero dei 36 lanci che colpiscono ciascuna, pedine sulla barra e una valutazione separata della corsa quando il contatto è finito. Facile: gioca a caso il 45 % delle volte. Medio: la migliore valutazione dopo la propria mossa. Difficile: prende le 5 candidate migliori e guarda un lancio avanti, facendo la media della migliore risposta dell’avversario su tutti i 21 lanci possibili (expectimax).

**Buraco**: giocatore euristico: decide se prendere il pozzo degli scarti (carta in cima subito utilizzabile, valore di tutto il pozzo), cala prima le scale naturali, aggiunge carte alle scale esistenti, piazza i jolly secondo il livello (Difficile mantiene pulite le canaste pulite) e scarta la carta con il “valore di tenuta” più basso (vicine in mano, compatibilità con le proprie scale) più un costo di “pericolo” per le carte che allungherebbero le tue scale o corrispondono a carte che hai raccolto.

Gli altri avversari, in breve:

| Giochi | Metodo |
|---|---|
| Scacchi; Scacchi cinesi, Scacchi coreani, Shogi (`eastern/`) | Alfa-beta (negamax) con approfondimento iterativo entro un budget di tempo, prima le catture (vittima più preziosa, attaccante meno prezioso), killer move e una ricerca di quiescenza sulle catture. Facile guarda una mossa avanti con un po’ di rumore; Medio poche mosse; Difficile quanto più a fondo il tempo permette. |
| Dama, Mulino, Mancala, Quattro in fila | Negamax con alfa-beta e approfondimento iterativo; Quattro in fila usa bitboard e una tabella di trasposizione. |
| Gomoku | Ogni finestra di cinque caselle ha un punteggio aggiornato in modo incrementale; i quattro vengono sempre completati o bloccati; Medio e Difficile cercano con alfa-beta tra le caselle più promettenti, e Difficile cerca anche una vittoria con una serie di quattro. |
| Go | Facile gioca quasi a caso ma cattura le pietre in atari; Medio e Difficile eseguono una leggera ricerca ad albero Monte Carlo (UCT) entro un budget di tempo. Nessun livello riempie i propri occhi. |
| Ludo | Ogni livello prende una mossa vincente; poi Facile gioca a caso, Medio in modo greedy, Difficile guarda un lancio avanti (expectimax). |
| Truco | Immagina molte distribuzioni delle carte non viste, le gioca fino in fondo con una strategia sensata e conta la sua “probabilità di vittoria”; in base a questa chiama truco, accetta, rilancia e a volte bluffa. |
| Sueca, Bisca, Cuori, Scopa a 15, Cacheta | Senso delle carte scritto a mano (prendere punti spendendo poco, caricare la presa sicura del compagno, tenere briscole e assi); Sueca e Bisca a livello Difficile provano anche ogni carta contro distribuzioni immaginate. |
| Battaglia navale | Facile colpisce le navi solo per caso; Medio caccia a caso e poi finisce una nave colpita; Difficile mira anche dove le navi ancora a galla stanno meglio. |

### Benchmark

Computer contro computer, prodotti da `AiBenchmarkTest` (su richiesta):

| Gioco | Difficile vs Facile | Medio vs Facile | Difficile vs Medio |
|---|---|---|---|
| Buraco (100 partite) | 92 % di vittorie, +903 punti in media | 92 %, +925 punti | 52 %, +77 punti |
| Backgammon (60 partite) | 98 % | 100 % | 48 % |
| Reversi (20 partite) | 100 % | 95 % | 95 % |

Medio e Difficile sono vicini quando due computer giocano a Backgammon o a Buraco; entrambi sono molto più forti di Facile. Contro le persone, la conoscenza in più di Difficile (guardare avanti nel Backgammon, ricordare le tue prese dal pozzo e scartare in difesa nel Buraco) conta più che contro un altro programma. `EasternBenchmarkTest` fa lo stesso per Scacchi cinesi, Scacchi coreani e Shogi.

## Internazionalizzazione

- **10 lingue**: i testi dell’interfaccia stanno in `res/values/strings.xml` (inglese) e in `values-pt`, `values-es`, `values-fr`, `values-it`, `values-de`, `values-ru`, `values-ja`, `values-zh` e `values-ar`. Lint fallisce se manca una traduzione, e `TranslationsTest` controlla i segnaposto.
- La scelta della lingua dentro l’app avvolge l’albero Compose in un contesto creato con `createConfigurationContext`, così funziona su ogni versione di Android senza AppCompat. Android 13+ elenca anche le lingue nelle impostazioni di sistema della lingua per app (`locales_config.xml`).
- Vengono incluse solo queste dieci lingue (`localeFilters`), e la suddivisione per lingua è disattivata negli app bundle, così cambiare lingua non richiede mai un download.
- L’**arabo** si legge da destra a sinistra: le schermate sono specchiate, mentre i tabelloni dei giochi mantengono la loro disposizione. Una fila con lati fisici (le palette del Flipper) è forzata da sinistra a destra.
- **Giochi limitati ad alcune lingue**: un gioco elenca le sue `languages` (il Crittogramma ha bisogno di un alfabeto, quindi non c’è in cinese né in giapponese). Compare comunque nella schermata iniziale; in un’altra lingua `GameLanguages` chiede in quale lingua giocare, ricorda la scelta e fissa a quella lingua la partita salvata.
- I **giochi di parole** condividono `WordKit`: i dizionari in `assets/crossword/<lang>.txt` (`ANSWER|clue|level`, più di mille parole per lingua, controllati da `scripts/check_dictionary.py` e `DictionarySizeTest`) e le tastiere (QWERTY, spagnola con Ñ, AZERTY, QWERTZ, ЙЦУКЕН). Le risposte vengono normalizzate (maiuscole, accenti tolti, Ñ spagnola e Й russa mantenute, Œ → OE, Ä Ö Ü ß tedesche → AE OE UE SS, Ё russa → Е; il giapponese diventa katakana con i kana piccoli scritti a grandezza piena); l’arabo toglie le harakat e scrive أ إ آ come ا, e la sua griglia è mostrata specchiata così le parole orizzontali si leggono da destra a sinistra; in cinese e in giapponese ogni carattere occupa una casella e le lettere si scelgono da un insieme.

## Test

Più di 1.200 test in circa 130 classi di test, eseguiti a ogni pull request con `./gradlew lintDebug testDebugUnitTest` (lint tratta gli avvisi come errori).

| Test | Che cosa coprono |
|---|---|
| `<Game>Test` (uno o più per gioco: `SudokuEngineTest`, `ChessTest`, `FarmTest`, `PinballTest`…) e `PuzzleGeneratorsTest` | Regole, garanzie dei generatori (soluzione unica o sempre risolvibile), velocità e correttezza dell’IA, compatibilità dei salvataggi |
| `<Game>UiTest` (Robolectric) | La schermata di ogni gioco: tocchi, turni, finestre di dialogo, le mosse del computer, il gioco a turno |
| `AppFlowTest`, `SetupTest`, `OpenLastGameTest`, `DeleteSaveTest`, `MatchAndClockTest`, `ClockAndRestartUiTest` | Salvataggio automatico andata e ritorno, salvataggio danneggiato, conservazione delle impostazioni, la configurazione iniziale, “continuare?”, sfide e orologio |
| `ZoomableBoardPanTest`, `OneFingerPanUiTest`, `ZoomOpeningUiTest` | Zoom con due dita, zoom con una mano, spostamento con un dito e tabelloni che si aprono già ingranditi |
| `TutorialTest`, `HowToTest` | Ogni lezione arriva fino in fondo; ogni pagina di Impara a giocare esiste nelle 10 lingue |
| `TranslationsTest`, `DictionarySizeTest`, `GameLanguagesTest`, `LanguageFallbackTest` | Ogni chiave tradotta, segnaposto identici, dimensioni dei dizionari, giochi limitati ad alcune lingue |
| `SaveSizeTest`, `PixelArtTest`, `CatalogTest` | Dimensioni dei salvataggi, immagini in pixel, l’elenco dei giochi |
| `ScreenshotTest` (su richiesta: `./gradlew screenshots`) | Genera l’immagine di ogni schermata e di ogni gioco in `docs/screenshots` |
| `AiBenchmarkTest`, `EasternBenchmarkTest` (su richiesta) | Le tabelle dei benchmark qui sopra |
| `PlayAssetsTest` (su richiesta) | La grafica per Google Play |
