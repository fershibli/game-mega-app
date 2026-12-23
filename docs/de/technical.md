# Technischer Aufbau

🌐 [English](../en/technical.md) · [Português](../pt-BR/technical.md) · [Español](../es/technical.md) · [Français](../fr/technical.md) · [Italiano](../it/technical.md) · **Deutsch** · [Русский](../ru/technical.md) · [日本語](../ja/technical.md) · [中文](../zh-CN/technical.md) · [العربية](../ar/technical.md)

## Inhalt

1. [Wahl der Technologie](#wahl-der-technologie)
2. [Architektur](#architektur)
3. [Projektstruktur](#projektstruktur)
4. [Navigation, Ersteinrichtung und Einstellungen](#navigation-ersteinrichtung-und-einstellungen)
5. [Speichern: angefangene Partien und dauerhafte Welten](#speichern-angefangene-partien-und-dauerhafte-welten)
6. [Wartezeit, Animationen und Vibration](#wartezeit-animationen-und-vibration)
7. [Zoom und Einhand-Gesten](#zoom-und-einhand-gesten)
8. [Grafik ohne Bilder](#grafik-ohne-bilder)
9. [So wird gespielt und die Lektionen](#so-wird-gespielt-und-die-lektionen)
10. [Abwechselnd an einem Telefon spielen](#abwechselnd-an-einem-telefon-spielen)
11. [Rätselgeneratoren](#rätselgeneratoren)
12. [Computergegner](#computergegner)
13. [Internationalisierung](#internationalisierung)
14. [Tests](#tests)

## Wahl der Technologie

Die Vorgabe lautete: „React Native, wenn möglich, aber nimm das, was bei Größe, RAM und CPU am leichtesten ist; nur Android“. Die Optionen wurden verglichen:

| | React Native (Hermes) | Flutter | **Kotlin + Jetpack Compose** |
|---|---|---|---|
| Release-APK dieser App | ~15–25 MB (JS-Engine + RN-Kern pro ABI) | ~8–12 MB (Engine pro ABI) | **~4,5 MB** mit allen 57 Spielen (gemessen) |
| Zusätzliche Laufzeitumgebung im Speicher | JS-Engine + Bridge | Dart-VM + Skia/Impeller | keine (läuft auf ART) |
| Spielfelder zeichnen / Zoomen mit zwei Fingern | braucht zusätzliche Bibliotheken (Skia, Gesture Handler, Reanimated) | eingebaut | eingebaut (`Canvas`, Zeigereingabe) |
| Native Android-Barrierefreiheit (TalkBack, Schriftgröße) | über eine Bridge | eigene Implementierung | direkt |

*Die Größen für React Native und Flutter sind typische Werte für kleine Apps; nur die Compose-Größe wurde an diesem Projekt gemessen. Die erste Version mit 11 Spielen war etwa 1,3 MB groß.*

**Entscheidung:** natives **Kotlin + Jetpack Compose**, eine einzige Activity, keine Spiel-Engine, keine Bilddateien. Compose gehört zu den Plattformbibliotheken von Android (AndroidX), deshalb enthält die APK nach dem Verkleinern mit R8 nur die Teile, die wirklich benutzt werden.

Weitere Entscheidungen, die die App klein und überprüfbar halten:

- Keine Navigationsbibliothek: Die Navigation ist ein kleines Sealed Interface (`Screen`).
- Kein DataStore/Room: Einstellungen und gemerkte Auswahlen nutzen `SharedPreferences`; jede angefangene Partie und jede dauerhafte Welt ist eine JSON-Datei, die atomar geschrieben wird.
- Keine Icon-Schriften/Bilder: Symbole und die gesamte Grafik der Spiele werden in `DrawScope` gezeichnet, auch die Pixel-Art-Szenen.
- Keine Berechtigungen und kein Internet: Die App kann nichts irgendwohin senden.
- Mindestens Android 7.0 (API 24), damit auch ältere Telefone laufen, die ältere Menschen oft von anderen übernehmen.

## Architektur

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

Jedes Spiel ist aufgeteilt in:

- eine **Engine** (`<Game>Engine.kt`): reines Kotlin ohne Android-Abhängigkeit, unveränderlicher `@Serializable`-Zustand, deterministisch und vollständig mit Unit-Tests abgedeckt;
- einen **Bildschirm** (`<Game>Game.kt`): Compose-Oberfläche, die den Zustand auf ein `Canvas` zeichnet und Tippen in Aufrufe der Engine umsetzt;
- oft seine **Grafik** (`<Game>Art.kt`): der Zeichencode, getrennt vom Bildschirm.

Die Computergegner und die aufwendigen Generatoren laufen auf `Dispatchers.Default`, damit die Oberfläche nie einfriert, und der Computer zeigt seine Züge Schritt für Schritt.

## Projektstruktur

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

Gemeinsame Teile: `cards/` (Kartenspiel, Zeichnen der Karten, Plätze um einen Tisch, Hilfsfunktionen für Patiencen), `tricks/` (Stichspiele: Sueca, Bisca, Herzen), `words/` (`WordKit`: Wörterbücher und Tastaturen der Wortspiele), `numbers/` (Zahlenfeld und die Summenlogik von Kakuro und Summen-Sudoku), `arcade/` (Start und Pause der Bewegungsspiele und der Rekord jeder Stufe) und `eastern/` (eine Engine für Chinesisches Schach, Koreanisches Schach und Shogi).

## Navigation, Ersteinrichtung und Einstellungen

- Die **Navigation** ist ein `sealed interface Screen`. Vom Menü bis zum Spiel gibt es eine einzige Seite, `Start` (`StartScreen`): So wird gespielt und alle Fragen, die das Spiel hat (die Regeln, mit dem Computer oder abwechselnd, der Schwierigkeitsgrad, wie viele am Tisch, die Länge des Matches und das Zeitlimit), jede als Reihe großer Optionen mit den letzten Antworten schon ausgewählt (`ChoiceStore`, der auch die Stufe jedes Spiels speichert), sodass **Spielen** das Spiel startet. Ein Spiel zeigt nur die Fragen, die es hat. Die Zurück-Taste des Telefons führt zurück zur Liste und schaltet innerhalb eines Spiels die Spieleinstellungen ein und aus, damit niemand ein Spiel versehentlich verlässt.
- **Ersteinrichtung**: Nach einer Neuinstallation stellt `SetupScreen` ein paar Fragen, eine pro Bildschirm (Schriftgröße, Hand, wie die Spiele aufgelistet werden, hell oder dunkel, Schwierigkeitsgrad). Jede Antwort wird sofort als Einstellung gespeichert. `skipSetupForExistingUser` läuft ein einziges Mal: Wer von einer Version ohne Ersteinrichtung aktualisiert (eine gespeicherte Einstellung, eine angefangene Partie oder eine Welt ist schon auf dem Telefon), sieht sie nie.
- **Einstellungen** sind eine unveränderliche `data class`, die bei jeder Änderung in `SharedPreferences` gespeichert und der ganzen Oberfläche über `CompositionLocal`s bereitgestellt wird. Unbekannte Werte fallen auf den Standard zurück, sodass alte Einstellungsdateien weiter geladen werden.
- **Gemerkte Auswahlen** (`ChoiceStore`) sind keine Einstellungen: die Regeln, die Spielweise, die Plätze, die Länge des Matches und das Zeitlimit, die beim letzten Mal für jedes Spiel gewählt wurden (vorausgewählt, damit ein Tippen das Spiel startet), die Sprache, die für ein Spiel gewählt wurde, das es in der App-Sprache nicht gibt, wie oft jeder Zoom-Hinweis gezeigt wurde, und die Reihenfolge auf dem Startbildschirm („das zuletzt gespielte zuerst“, getrennt für die Liste in Gruppen und für die einzige Liste gespeichert).
- **Matches und Uhr**: `PlaySetup` enthält `bestOf` (1, 3 oder 5) für Spiele gegen den Computer, mit den bisherigen Siegen und Niederlagen, und `minutes` (0, 5, 10, 20 oder 30) für Spiele, die man allein mit Stufen spielt. `GameHost.ready` meldet, wann ein Spiel aufgebaut ist und auf dem Bildschirm steht: Erst dann startet die Uhr, denn der Aufbau eines großen Rätsels kann einen Moment dauern.
- Die Activity behandelt Konfigurationsänderungen selbst (`android:configChanges`), deshalb wird der Bildschirm beim Drehen, Zusammenklappen oder Umschalten des dunklen Modus nie neu erzeugt und kein Zustand geht verloren.

## Speichern: angefangene Partien und dauerhafte Welten

- **Eine angefangene Partie pro Spiel** (`SaveStore`): Jedes Spiel wird in `files/saves/<key>.json` gespeichert, deshalb geht nichts verloren, wenn man ein Sudoku für eine Patience verlässt. Ein Spielstand enthält den Schlüssel des Spiels, die Stufe, die Regeln, `PlaySetup`, die Sprache eines Spiels, das an eine Sprache gebunden ist, die verbleibenden Sekunden auf der Uhr und den eigenen Zustand des Spiels als JSON. Eine kleine Datei `last` sagt, welches Spiel zuletzt gespeichert wurde.
- **Automatisches Speichern**: `LoadGame` packt den Zustand eines Spiels in einen `MutableState` und beobachtet ihn mit `snapshotFlow`; jeder neue Zustand geht über `GameHost.save` an `SaveStore`, das auf einem einzigen Hintergrund-Thread schreibt, *der neueste Schreibvorgang gewinnt* (ein älterer, noch wartender Schreibvorgang tritt zurück), über eine temporäre Datei + Umbenennen, sodass ein Absturz nie eine halbe Datei hinterlässt. `GameHost.finish()` löscht den Spielstand, damit beendete Spiele nicht wieder angeboten werden; `GameHost.discard()` löscht ihn endgültig, und kein verspäteter Zug und kein Ticken der Uhr kann ihn zurückholen.
- **Alte Spielstände**: JSON wird mit `ignoreUnknownKeys` gelesen, neue Felder haben immer Standardwerte, und gespeicherte Schlüssel (`GameId.key`, Enum-Namen, Variantenschlüssel) ändern sich nie. Bis Version 2.0 hatte die App eine einzige `current_game.json`; beim ersten Start einer neueren Version wird sie zum Spielstand dieses Spiels. Ein Spielstand, der sich nicht dekodieren lässt, wird ignoriert, und ein neues Spiel wird erzeugt.
- **„Weiterspielen?“**: Beim Kaltstart öffnet `MegaGamesApp` nur dann das zuletzt gespeicherte Spiel mit der Frage, wenn die Einstellung `openLastGame` eingeschaltet ist (standardmäßig aus); sonst öffnet die App den Startbildschirm, wo jedes Spiel mit Spielstand ein Zeichen ▶ trägt und fragt: „weiterspielen oder neues Spiel?“.
- **Dauerhafte Welten** (`WorldStore`, `files/worlds/<key>.json`): Tierfreund, Bauernhof und Reise halten ihre Welt getrennt von den angefangenen Partien, damit ein neues Sudoku nie das Tier löscht, und mehrere andere Spiele (Schlange, Blockpuzzle, Zahlen vereinen, Paare finden…) speichern dort auch ihren Rekord pro Stufe. Die Welt des Bauernhofs hat eine `version`, und `FarmRules.migrate` bringt ältere Bauernhöfe auf den neuesten Stand.
- Ein Spielstand ist ein paar Kilobyte Text (`SaveSizeTest`).

## Wartezeit, Animationen und Vibration

- Die **Wartezeit** (`Pace`: Schnell ×0,6, Normal ×1, Ruhig ×2) skaliert jede Pause: die Züge des Computers, die Pause, bevor die Sachen des nächsten Spielers erscheinen, wie lange eine Meldung stehen bleibt. Der Code ruft nie ein festes `delay` auf; er liest `currentPace` in der Komposition und ruft `pace.wait(ms)` in Effekten auf.
- **Animationen** (`Motion`: Aus, Sanft, Voll) skalieren jede Bewegung: `motion.spec(ms)` liefert ein sofortiges `snap()`, wenn Animationen aus sind, und ein langsameres Tween bei Sanft; `motion.swing(x)` verkleinert Hüpfer und Wackler.
- **Vibration** (`Haptics`) hat drei Gruppen, die sich getrennt ausschalten lassen (Züge auf einem Spielfeld, Tasten, Ende eines Spiels). Sie nutzt das haptische Feedback der View, das keine Berechtigung braucht und der eigenen Einstellung „Bei Berührung vibrieren“ des Telefons folgt.

## Zoom und Einhand-Gesten

`ZoomableBoard` umschließt jedes Spielfeld. Es lauscht im **Initial**-Durchlauf der Zeigerereignisse, bevor das Spiel die Ereignisse sieht:

- Zwei oder mehr Finger (wenn *Mit zwei Fingern zoomen* eingeschaltet ist) → Zoom um den Schwerpunkt der Finger und Verschieben, bis 4×; diese Ereignisse werden verbraucht, damit das Spiel nie ein versehentliches Tippen sieht.
- Ein Finger → wird unverändert durchgereicht; die Spiele nutzen normale lokale Koordinaten, weil das Spielfeld mit `graphicsLayer` transformiert wird (Compose rechnet die Berührungskoordinaten automatisch zurück).
- Einhand-*Doppeltippen*: Das zweite Tippen eines Doppeltippens wird verbraucht; Tippen = eine Zoomstufe (1× → 2× → 3× → 1×), Tippen und Ziehen = Verschieben.
- Einhand-*Drücken und kreisen*: Nach der Zeit für langes Drücken (mit haptischem Feedback) steuert der Winkel des Fingers um den Druckpunkt einen exponentiellen Zoom (im Uhrzeigersinn = vergrößern). Doppeltippen setzt zurück, Doppeltippen und Ziehen verschiebt.
- **Verschieben mit einem Finger** (`OneFingerPan`): Spiele, die nur mit Tippen gespielt werden (Kakuro, Summen-Sudoku, Mahjong), lassen einen Finger ein vergrößertes Spielfeld verschieben; das Nonogramm, bei dem Ziehen ausmalt, verschiebt das Spielfeld nur mit einem Ziehen, das außerhalb seines Spielbereichs beginnt.
- **Vergrößert öffnen**: Liegt die *Größe von Spielsteinen und Tasten* über 100 %, öffnen sich diese vier Spiele schon vergrößert und schauen auf die beste Stelle zum Anfangen (`ZoomAnchor`). Bei den ersten 3 Malen, in denen eines davon so öffnet, dunkelt `ZoomHint` das Spielfeld ab, und eine kleine Hand zeigt das Ziehen, mit dem es sich verschieben lässt.

Die Verschiebung ist begrenzt, sodass das Spielfeld nie aus dem Blickfeld gezogen werden kann, und solange vergrößert ist, erscheint eine Taste zum Zurücksetzen.

## Grafik ohne Bilder

Die gesamte Grafik wird zur Laufzeit mit Compose-`DrawScope` gezeichnet, deshalb ist sie bei jedem Zoom scharf und färbt sich für jede der sechs Paletten selbst um:

- **Tiefe**: `raisedBlock()` zeichnet übereinanderliegende Seitenschichten von hell nach dunkel plus eine Fläche mit Verlauf (Mahjong-Steine, Würfel); `glossyDisc()` zeichnet einen Schatten, einen radialen Verlauf, einen Rand und einen Glanzpunkt (Dame-Steine, Reversi-Scheiben, Punkte); Karten bekommen einen weichen, mehrschichtigen Schatten.
- **Karten**: Die Farbsymbole sind Vektorpfade; die Werte stehen groß in beiden oberen Ecken, damit überlappende Karten lesbar bleiben; Bildkarten bekommen eine Krone; die Palette für Farbenblinde verwendet ein Kartenspiel in vier Farben; auf Französisch stehen R/D/V für König/Dame/Bube.
- **Mahjong**: Kreise, Bambus (mit dem traditionellen Vogel auf der 1), Zeichen (chinesische Zahlzeichen + 萬), Winde, Drachen, Blumen und Jahreszeiten, dazu ein westlicher Index in der Ecke.
- **Pixel-Art** (`ui/art/PixelArt.kt`): Bauernhof, Lebensweg, Parkplatz, Reise, Tierfreund und der Flippertisch sind kleine Bilder, die im Code als Zeichenreihen geschrieben, in ein `IntArray` aus Läufen (Spalte, Zeile, Länge, Farbe) gepackt und auf ganzen Pixeln gezeichnet werden. Ein isometrisches 2:1-Raster platziert die Felder des Bauernhofs, und `PixelColors` passt die gemeinsamen gemütlichen Farben an jede Palette an.
- **Vorschaubilder auf dem Startbildschirm**: Das Bild jedes Spiels auf dem Startbildschirm wird von `Thumbnails.kt` gezeichnet, mit einem gesprochenen Namen für TalkBack.
- **Paletten**: Normal, Hoher Kontrast und Für Farbenblinde (Okabe–Ito), jeweils hell und dunkel. In den barrierefreien Paletten trägt jedes farbige Teil zusätzlich eine Form (`drawSymbol`).

## So wird gespielt und die Lektionen

- **So wird gespielt** zeigt die Seite des Spiels aus der Dokumentation: Der Gradle-Task `HowToPages` kopiert `docs/<lang>/games/<game>.md` in die Assets der App, sodass die Seite in der App und die Seite auf GitHub dieselbe Datei sind. `HowTo.clean` lässt die Sprachleiste, die Bilder und die HTML-Hüllen weg, und `Markdown.kt` zeichnet die kleine Teilmenge, die die Seiten verwenden (Überschriften, Absätze, Listen, Tabellen, Fettdruck). Eine Sprache ohne die Seite fällt auf Englisch zurück.
- **Lektionen** (`Tutorial`): eine für die Lektion vorbereitete Stellung plus ein paar Schritte, von denen jeder eine Sache über eine Stelle des Spielfelds sagt. Ein Schritt ist `READ` (zeigt nur darauf), `SHOW` (eine Hand spielt den Zug) oder `TRY` (nur diese Stelle reagiert auf Berührung). Das Spiel sagt der Lektion über `TutorialGuide`, wo seine Stellen sind und wie man sie spielt, sodass die Lektion auf dem eigenen Bildschirm des Spiels läuft. Spiele mit einer Lektion: Solitär, Sudoku, Buraco, Mahjong und die Reise (`games/Tutorials.kt`); jedes neue Spiel bekommt eine.

## Abwechselnd an einem Telefon spielen

- Ein Spiel mit `takeTurns` fügt dem Bildschirm für die Spielweise „Abwechselnd an diesem Telefon“ hinzu; `tables` listet die Platzzahlen, mit denen es gespielt werden kann (`TableSize`, mit einer Anzahl von Teams, sodass dieselben 4 oder 6 Plätze in Paaren, zu dritt oder jeder für sich angeboten werden können).
- `Handoff` verdeckt den Bildschirm zwischen den Zügen. Solange seine Phase nicht `PLAYING` ist, blendet das Spiel alles aus, was einem Spieler privat gehört (Karten auf der Hand, Schiffe, ein Bänkchen). Die Abdeckung zeigt, wer als Nächstes spielt; ein Tippen dunkelt die Szene ab, wechselt auf die Tischseite dieses Spielers, wartet (gemäß der Wartezeit) und zeigt dann seine Sachen. Das Spielfeld dreht sich nie.
- Ein Spiel, das von Menschen gespielt wird, endet mit `GameOutcome(shared = true)`: Niemand hat gegen das Telefon gewonnen, also steht am Ende „Ende der Partie“ und wer gewonnen hat.

## Rätselgeneratoren

| Spiel | Methode | Garantie (getestet) |
|---|---|---|
| Sudoku | Zufälliges volles Gitter per Backtracking; Vorgaben werden in zufälliger Reihenfolge entfernt, und jede Entfernung bleibt nur, wenn ein Lösungszähler (Backtracking über das am stärksten eingeschränkte Feld, hört bei 2 auf) weiterhin genau eine Lösung findet. | Eindeutige Lösung; Anzahl der Vorgaben pro Stufe |
| Summen-Sudoku | Ein zufälliges volles Sudoku, zufällige Käfige, die Feld für Feld wachsen; ein Löser, der wie ein Mensch denkt (mit den Techniken der Stufe), teilt den Käfig dort, wo er nicht weiterkommt, und versucht es erneut. | Allein mit Logik lösbar, also genau eine Lösung |
| Kakuro | Ein zufälliges symmetrisches Layout mit Reihen von 2 bis zum Maximum der Stufe, eine zufällige Füllung (Backtracking), daraus abgelesene Summen; solange die Logik nicht jedes Feld bestimmen kann, wird eine unbestimmte Ziffer geändert. | Allein mit Logik lösbar, also genau eine Lösung |
| Nonogramm | Handgemachte Bilder (oder ein zufälliges symmetrisches Muster), die nur behalten werden, wenn der Blick auf eine einzelne Zeile immer genügt, um ein weiteres Feld zu finden. | Eindeutiges Bild, nie muss geraten werden |
| Mahjong | Feste Layouts (Turm 48, Festung 96, Schildkröte 144 hochkant gedreht). Die Bilder werden *durch Rückwärtssimulation des Spiels* verteilt: Wiederholt werden zwei gerade freie Positionen entfernt und bekommen ein passendes Paar. Mischen wiederholt das mit den übrigen Steinen. | Jede Verteilung und jedes Mischen ist lösbar |
| Freie Zellen | Zufällige Verteilungen, geprüft von einem Best-First-Löser: Leicht ist mit zwei freien Zellen zu gewinnen, Mittel braucht drei, Schwer alle vier. Derselbe Löser liefert die Tipps. | Jede Verteilung ist zu gewinnen |
| Kistenschieber | Die Kisten beginnen auf ihren Zielfeldern und werden durch zufällige Rückwärtszüge weggezogen; ein Breitensuche-Löser findet die wenigsten Schübe. | Jeder Raum ist lösbar |
| Parkplatz | Zufällige Fahrzeuge um das rote Auto; von allen Anordnungen, die sie erreichen können, ist der Start eine, deren kleinste Zahl von Zügen bis zur Ausfahrt im Bereich der Stufe liegt. | Lösbar, mit bekannter kleinster Zugzahl |
| Farbflaschen | Die Farben der Stufe werden in volle Flaschen gemischt, dazu zwei leere; ein Tiefensuche-Löser (der sich die Zustände des Regals merkt) behält nur Regale, die er sortieren kann, und verwirft Flaschen, die einfarbig oder mit einer langen Folge beginnen. Derselbe Löser gibt die Tipps. Danach spielt ein Spieler, der gießt, ohne vorauszudenken, das Regal 16-mal, immer mit denselben Startwerten: Leicht behält Regale, die er 7- bis 12-mal gewinnt, Mittel 2- bis 6-mal und Schwer höchstens einmal, sodass jede Stufe mehr Planung verlangt. Höhere Flaschen (mittlere und hohe Röhrchen mit bis zu 12 Schichten) haben weniger Farben, damit die Suche schnell bleibt. | Jedes Regal ist lösbar |
| Lichter löschen | Zufälliges Tippen ausgehend von einem dunklen Spielfeld; der Löser behandelt das Gitter als Gleichungssystem (Gauß-Elimination). | Lösbar; der Tipp folgt der kürzesten Lösung |
| Labyrinth | Ein perfektes Labyrinth, gegraben durch eine Tiefensuche (Recursive Backtracker). | Jedes Feld erreichbar; ein einziger Weg zum Haus |
| Rohre | Zufälliger Spannbaum, der von der zentralen Quelle aus wächst (randomisierter Prim, ohne Kreuzungen in 4 Richtungen), dann wird jedes Teil zufällig gedreht. | Zusammenhängend, ohne Kreise, lösbar; nie schon gelöst |
| Farben verbinden | Ein Hamiltonpfad (Schlangenlinie), durch Tausende „Backbite“-Züge zufällig verändert, dann in farbige Abschnitte von ≥3 Feldern geschnitten, deren Enden nicht benachbart sind. | Lösbar mit vollständig gefülltem Spielfeld |
| Kreuzworträtsel | Wörter, die zur Stufe passen und in den letzten Spielen nicht vorkamen (zuerst ein zufälliges langes Wort, dann eine größtenteils gemischte Reihenfolge), werden nur dort gesetzt, wo sie vorhandene Buchstaben kreuzen, ohne andere Wörter seitlich zu berühren; der beste von bis zu 60 Versuchen; nummeriert wie ein gedrucktes Kreuzworträtsel. | Keine Buchstabenkonflikte; Zielzahl an Wörtern pro Stufe |
| Punkte | Zufällige Farben; Auffüllen nach dem Nachfallen; das Spielfeld wird neu gemischt, wenn kein Zug möglich ist. | Es gibt immer einen Zug |
| Kartenspiele | Faires Mischen von einem oder zwei Kartenspielen (`kotlin.random`). | — |

## Computergegner

Wie gewünscht wurde zuerst eine fertige Engine geprüft:

- **GNU Backgammon** ist die maßgebliche Open-Source-Engine für Backgammon, aber sie ist in C unter der GPL geschrieben und müsste mit dem NDK für jeden CPU-Typ kompiliert werden, was Megabytes hinzufügen und die ganze App unter die GPL zwingen würde.
- Für **Buraco** gibt es keine etablierte Open-Source-Engine (nur Hobbyprojekte und Forendiskussionen).

Deshalb sind die Gegner eigens für diese App geschrieben, in reinem Kotlin. **Der Computer schaut nie auf verdeckte Informationen**: In Kartenspielen sieht er nur seine eigene Hand und das, was auf dem Tisch gespielt wurde, und wenn er raten muss, stellt er sich mögliche Verteilungen der Karten vor, die er nicht gesehen hat.

**Reversi**: Minimax mit Alpha-Beta-Beschneidung. Bewertung: eine Tabelle mit Positionsgewichten (Ecken +100, die Felder neben den Ecken −20/−50), Beweglichkeit und gegen Ende die Zahl der Scheiben. Leicht: Tiefe 1 mit 35 % zufälligen Zügen. Mittel: Tiefe 3 (8 im Endspiel). Schwer: Tiefe 6 und eine vollständige Suche über die letzten 12 leeren Felder (perfektes Endspiel).

**Backgammon**: vollständige Zuggenerierung (Einwürfeln von der Bar, Schlagen, Hinauswürfeln mit der Regel des höheren Würfels, Regel „beide Würfel nutzen / den größeren Würfel“) auf einer Sicht relativ zur Spielerseite. Bewertung: Differenz der Augenzahl (Pip-Count), besetzte Felder nach Wichtigkeit gewichtet, Länge der Blockade (Prime), Anker, Gefährdung der Blots, geschätzt aus der Zahl der 36 Würfe, die jeden Blot treffen, Steine auf der Bar und eine eigene Bewertung des Wettlaufs, sobald kein Kontakt mehr besteht. Leicht: spielt in 45 % der Fälle zufällig. Mittel: die beste Bewertung nach dem eigenen Zug. Schwer: nimmt die 5 besten Kandidaten und schaut einen Wurf voraus, wobei die beste Antwort des Gegners über alle 21 möglichen Würfe gemittelt wird (Expectimax).

**Buraco**: heuristischer Spieler: entscheidet, ob er den Ablagestapel nimmt (oberste Karte sofort verwendbar, Wert des ganzen Stapels), legt zuerst natürliche Folgen aus, legt Karten an vorhandene Folgen an, setzt Joker je nach Stufe ein (Schwer hält reine Canastas rein) und legt die Karte mit dem niedrigsten „Behaltewert“ ab (Nachbarn auf der Hand, Passung zu eigenen Folgen) plus einem „Gefahren“-Aufschlag für Karten, die deine Folgen verlängern würden oder zu Karten passen, die du aufgenommen hast.

Die anderen Gegner in Kürze:

| Spiele | Methode |
|---|---|
| Schach; Chinesisches Schach, Koreanisches Schach, Shogi (`eastern/`) | Alpha-Beta (Negamax) mit iterativer Vertiefung innerhalb eines Zeitbudgets, Schlagzüge zuerst (wertvollstes Opfer, am wenigsten wertvoller Angreifer), Killerzüge und eine Ruhesuche über Schlagzüge. Leicht schaut einen Zug voraus, mit etwas Zufall; Mittel ein paar Züge; Schwer so tief, wie die Zeit erlaubt. |
| Dame, Mühle, Mancala, Vier in einer Reihe | Negamax mit Alpha-Beta und iterativer Vertiefung; Vier in einer Reihe nutzt Bitboards und eine Transpositionstabelle. |
| Gomoku | Jedes Fenster aus fünf Feldern wird inkrementell bewertet; Vierer werden immer vollendet oder blockiert; Mittel und Schwer suchen mit Alpha-Beta über die vielversprechendsten Felder, und Schwer sucht zusätzlich einen Sieg durch eine Folge von Vierern. |
| Go | Leicht spielt fast zufällig, schlägt aber Steine im Atari; Mittel und Schwer führen eine leichte Monte-Carlo-Baumsuche (UCT) innerhalb eines Zeitbudgets aus. Keine Stufe füllt ihre eigenen Augen. |
| Ludo | Jede Stufe nimmt einen Gewinnzug; danach spielt Leicht zufällig, Mittel gierig (greedy), Schwer schaut einen Wurf voraus (Expectimax). |
| Truco | Stellt sich viele Verteilungen der ungesehenen Karten vor, spielt sie mit einer vernünftigen Strategie durch und zählt seine „Gewinnchance“; danach ruft er Truco, nimmt an, erhöht und blufft manchmal. |
| Sueca, Bisca, Herzen, Escova, Cacheta | Von Hand geschriebenes Kartengespür (Punkte billig holen, einen sicheren Stich des Partners anreichern, Trümpfe und Asse behalten); bei Sueca und Bisca probiert die Stufe Schwer zusätzlich jede Karte gegen vorgestellte Verteilungen aus. |
| Schiffe versenken | Leicht trifft Schiffe nur zufällig; Mittel sucht zufällig und versenkt dann ein getroffenes Schiff; Schwer zielt zusätzlich dorthin, wo die noch schwimmenden Schiffe am besten hinpassen. |

### Benchmarks

Computer gegen Computer, erzeugt von `AiBenchmarkTest` (auf Wunsch):

| Spiel | Schwer gegen Leicht | Mittel gegen Leicht | Schwer gegen Mittel |
|---|---|---|---|
| Buraco (100 Spiele) | 92 % Siege, im Schnitt +903 Punkte | 92 %, +925 Punkte | 52 %, +77 Punkte |
| Backgammon (60 Spiele) | 98 % | 100 % | 48 % |
| Reversi (20 Spiele) | 100 % | 95 % | 95 % |

Mittel und Schwer liegen nah beieinander, wenn zwei Computer Backgammon oder Buraco spielen; beide sind weit stärker als Leicht. Gegen Menschen zählt das zusätzliche Wissen von Schwer (Vorausschauen beim Backgammon, Erinnerung an deine aufgenommenen Karten und defensives Ablegen beim Buraco) mehr als gegen ein anderes Programm. `EasternBenchmarkTest` macht dasselbe für Chinesisches Schach, Koreanisches Schach und Shogi.

## Internationalisierung

- **10 Sprachen**: Die Texte der Oberfläche liegen in `res/values/strings.xml` (Englisch) und in `values-pt`, `values-es`, `values-fr`, `values-it`, `values-de`, `values-ru`, `values-ja`, `values-zh` und `values-ar`. Lint schlägt bei einer fehlenden Übersetzung fehl, und `TranslationsTest` prüft die Platzhalter.
- Die Sprachwahl in der App packt den Compose-Baum in einen Kontext, der mit `createConfigurationContext` erzeugt wird, deshalb funktioniert sie auf jeder Android-Version ohne AppCompat. Ab Android 13 werden die Sprachen auch in den Systemeinstellungen für die Sprache pro App aufgeführt (`locales_config.xml`).
- Nur diese zehn Sprachen werden mitgeliefert (`localeFilters`), und die Aufteilung nach Sprache ist für App Bundles abgeschaltet, sodass ein Sprachwechsel nie einen Download braucht.
- **Arabisch** liest sich von rechts nach links: Die Bildschirme werden gespiegelt, die Spielfelder behalten aber ihre eigene Anordnung. Eine Reihe mit physischen Seiten (die Flipperhebel) wird auf links nach rechts festgelegt.
- **Spiele, die auf manche Sprachen beschränkt sind**: Ein Spiel listet seine `languages` auf (das Kryptogramm braucht ein Alphabet, deshalb gibt es es nicht auf Chinesisch oder Japanisch). Es erscheint trotzdem auf dem Startbildschirm; in einer anderen Sprache fragt `GameLanguages`, in welcher Sprache gespielt werden soll, merkt sich die Wahl und bindet das gespeicherte Spiel an sie.
- **Wortspiele** teilen sich `WordKit`: Wörterbücher in `assets/crossword/<lang>.txt` (`ANSWER|clue|level`, mehr als tausend Wörter pro Sprache, geprüft von `scripts/check_dictionary.py` und `DictionarySizeTest`) und die Tastaturen (QWERTY, Spanisch mit Ñ, AZERTY, QWERTZ, ЙЦУКЕН). Antworten werden normalisiert (Großbuchstaben, Akzente entfernt, spanisches Ñ und russisches Й bleiben, Œ → OE, deutsches Ä Ö Ü ß → AE OE UE SS, russisches Ё → Е; Japanisch wird zu Katakana, kleine Kana werden in voller Größe geschrieben); Arabisch lässt die Harakat weg und schreibt أ إ آ als ا, und sein Gitter wird gespiegelt angezeigt, damit waagerechte Wörter von rechts nach links gelesen werden; auf Chinesisch und Japanisch ist jedes Zeichen ein Feld, und die Buchstaben werden aus einer Auswahl genommen.

## Tests

Mehr als 1.200 Tests in etwa 130 Testklassen, ausgeführt bei jedem Pull Request mit `./gradlew lintDebug testDebugUnitTest` (Lint behandelt Warnungen als Fehler).

| Tests | Was sie abdecken |
|---|---|
| `<Game>Test` (einer oder mehrere pro Spiel: `SudokuEngineTest`, `ChessTest`, `FarmTest`, `PinballTest`…) und `PuzzleGeneratorsTest` | Regeln, Garantien der Generatoren (eindeutig oder immer lösbar), Geschwindigkeit und Korrektheit der KI, Kompatibilität der Spielstände |
| `<Game>UiTest` (Robolectric) | Der Bildschirm jedes Spiels: Tippen, Züge, Dialoge, die Züge des Computers, abwechselndes Spielen |
| `AppFlowTest`, `SetupTest`, `OpenLastGameTest`, `DeleteSaveTest`, `MatchAndClockTest`, `ClockAndRestartUiTest` | Automatisches Speichern und Wiederherstellen, beschädigter Spielstand, Speicherung der Einstellungen, die Ersteinrichtung, „Weiterspielen?“, Matches und Uhr |
| `ZoomableBoardPanTest`, `OneFingerPanUiTest`, `ZoomOpeningUiTest` | Zoomen mit zwei Fingern, Einhand-Zoom, Verschieben mit einem Finger und Spielfelder, die sich vergrößert öffnen |
| `TutorialTest`, `HowToTest` | Jede Lektion läuft bis zum Ende; jede Seite von So wird gespielt existiert in den 10 Sprachen |
| `TranslationsTest`, `DictionarySizeTest`, `GameLanguagesTest`, `LanguageFallbackTest` | Jeder Schlüssel übersetzt, identische Platzhalter, Größe der Wörterbücher, Spiele, die auf manche Sprachen beschränkt sind |
| `SaveSizeTest`, `PixelArtTest`, `CatalogTest` | Größe der Spielstände, Pixelbilder, die Liste der Spiele |
| `ScreenshotTest` (auf Wunsch: `./gradlew screenshots`) | Rendert jeden Bildschirm und jedes Spiel nach `docs/screenshots` |
| `AiBenchmarkTest`, `EasternBenchmarkTest` (auf Wunsch) | Die Benchmark-Tabellen oben |
| `PlayAssetsTest` (auf Wunsch) | Die Grafiken für Google Play |
