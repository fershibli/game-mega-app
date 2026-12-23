# Technical design

🌐 **English** · [Português](../pt-BR/technical.md) · [Español](../es/technical.md) · [Français](../fr/technical.md) · [Italiano](../it/technical.md) · [Deutsch](../de/technical.md) · [Русский](../ru/technical.md) · [日本語](../ja/technical.md) · [中文](../zh-CN/technical.md) · [العربية](../ar/technical.md)

## Contents

1. [Technology choice](#technology-choice)
2. [Architecture](#architecture)
3. [Project structure](#project-structure)
4. [Navigation, first-run setup and settings](#navigation-first-run-setup-and-settings)
5. [Saving: games in progress and lasting worlds](#saving-games-in-progress-and-lasting-worlds)
6. [Waiting time, animations and vibration](#waiting-time-animations-and-vibration)
7. [Zoom and one-hand gestures](#zoom-and-one-hand-gestures)
8. [Art without images](#art-without-images)
9. [Learn to play and the lessons](#learn-to-play-and-the-lessons)
10. [Taking turns on one phone](#taking-turns-on-one-phone)
11. [Puzzle generators](#puzzle-generators)
12. [Computer opponents](#computer-opponents)
13. [Internationalization](#internationalization)
14. [Testing](#testing)

## Technology choice

The request was "React Native if possible, but choose whatever is lightest in size, RAM and CPU; Android only". The options were compared:

| | React Native (Hermes) | Flutter | **Kotlin + Jetpack Compose** |
|---|---|---|---|
| Release APK for this app | ~15–25 MB (JS engine + RN core per ABI) | ~8–12 MB (engine per ABI) | **~4.5 MB** with all 57 games (measured) |
| Extra runtime in memory | JS engine + bridge | Dart VM + Skia/Impeller | none (runs on ART) |
| Drawing boards / pinch zoom | needs extra libraries (Skia, gesture handler, reanimated) | built in | built in (`Canvas`, pointer input) |
| Native Android accessibility (TalkBack, font scale) | through a bridge | own implementation | direct |

*Sizes for React Native and Flutter are typical figures for small apps; only the Compose size was measured on this project. The first version, with 11 games, was about 1.3 MB.*

**Decision:** native **Kotlin + Jetpack Compose**, single activity, no game engine, no image assets. Compose is part of the Android platform libraries (AndroidX), so the APK only contains the parts actually used after R8 shrinking.

Other choices that keep the app small and auditable:

- No navigation library: navigation is a small sealed interface (`Screen`).
- No DataStore/Room: settings and remembered choices use `SharedPreferences`; each game in progress and each lasting world is one JSON file written atomically.
- No icon fonts/images: icons and all game art are drawn in `DrawScope`, including the pixel art scenes.
- No permissions and no internet: the app cannot send anything anywhere.
- Minimum Android 7.0 (API 24) to support older phones that older adults often inherit.

## Architecture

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

Each game is split into:

- an **engine** (`<Game>Engine.kt`) — plain Kotlin, no Android dependency, immutable `@Serializable` state, deterministic and fully unit-tested;
- a **screen** (`<Game>Game.kt`) — Compose UI that draws the state on a `Canvas` and turns taps into engine calls;
- often its **art** (`<Game>Art.kt`) — the drawing code, kept apart from the screen.

The computer opponents and the heavy generators run on `Dispatchers.Default` so the UI never freezes, and the computer shows its moves step by step.

## Project structure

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

Shared pieces: `cards/` (deck, card drawing, seats around a table, solitaire helpers), `tricks/` (trick-taking games: Sueca, Bisca, Hearts), `words/` (`WordKit`: dictionaries and keyboards of the word games), `numbers/` (number pad and the sum logic of Kakuro and Killer sudoku), `arcade/` (start and pause of the moving games, and the best score of each level) and `eastern/` (one engine for Chinese chess, Korean chess and Shogi).

## Navigation, first-run setup and settings

- **Navigation** is a `sealed interface Screen`. From the menu to a game there is one page, `Start` (`StartScreen`): Learn to play and every question the game has (the rules, with the computer or taking turns, the difficulty, how many at the table, the match length and the time limit), each a row of big options with the last answers chosen (`ChoiceStore`, which also keeps the level of each game), so **Play** starts the game. A game only shows the questions it has. The phone's Back button goes back to the list, and inside a game it toggles the in-game settings, so a game is never left by accident.
- **First-run setup**: on a fresh install `SetupScreen` asks a few questions, one per screen (text size, hand, how the games are listed, light or dark, difficulty). Each answer is saved as a setting at once. `skipSetupForExistingUser` runs once: someone updating from a version without the setup (a stored setting, a game in progress or a world already on the phone) never sees it.
- **Settings** are an immutable `data class` saved to `SharedPreferences` on every change and provided to the whole UI through `CompositionLocal`s. Unknown values fall back to the default, so old settings files keep loading.
- **Remembered choices** (`ChoiceStore`) are not settings: the rules, the way of playing, the seats, the match length and the time limit picked last time for each game (preselected, so one tap starts the game), the language picked for a game that is not available in the app language, how many times each zoom hint was shown, and the order of the home screen ("recently played first", kept both for the grouped list and for the single list).
- **Matches and the clock**: `PlaySetup` carries `bestOf` (1, 3 or 5) for games against the computer, with the wins and losses so far, and `minutes` (0, 5, 10, 20 or 30) for games played alone with levels. `GameHost.ready` says when a game is built and on screen: the clock only starts then, because building a big puzzle can take a moment.
- The activity handles configuration changes itself (`android:configChanges`), so rotating, folding or switching dark mode never recreates the screen or loses state.

## Saving: games in progress and lasting worlds

- **One game in progress per game** (`SaveStore`): each game is saved in `files/saves/<key>.json`, so leaving a sudoku for a solitaire loses nothing. A save holds the game key, level, rules, `PlaySetup`, the language of a game pinned to one, the seconds left on the clock and the game's own state as JSON. A small `last` file says which game was saved last.
- **Autosave**: `LoadGame` wraps a game's state in a `MutableState` and observes it with `snapshotFlow`; every new state goes through `GameHost.save` to `SaveStore`, which writes on a single background thread, *newest write wins* (an older write still queued gives way), through a temporary file + rename, so a crash never leaves half a file. `GameHost.finish()` deletes the save, so finished games are not offered again; `GameHost.discard()` deletes it for good, and no late move or clock tick can bring it back.
- **Old saves**: JSON is read with `ignoreUnknownKeys`, new fields always have defaults, and saved keys (`GameId.key`, enum names, variant keys) never change. Until version 2.0 the app kept a single `current_game.json`; on the first start of a newer version it becomes that game's save. A save that cannot be decoded is ignored and a new game is generated.
- **"Continue?"**: on a cold start, only when the `openLastGame` setting is on (off by default), `MegaGamesApp` opens the game saved last with the prompt; otherwise it opens on the home screen, where every game with a save carries a ▶ mark and asks "continue or new game?".
- **Lasting worlds** (`WorldStore`, `files/worlds/<key>.json`): Pet friend, the Farm and the Journey keep their world apart from the games in progress, so a new sudoku never erases the pet, and several other games (Snake, Block puzzle, Number merge, Find the pairs…) keep their best score per level there too. The Farm's world carries a `version` and `FarmRules.migrate` brings older farms up to date.
- A save is a few kilobytes of text (`SaveSizeTest`).

## Waiting time, animations and vibration

- **Waiting time** (`Pace`: Quick ×0.6, Normal ×1, Calm ×2) scales every pause: the computer's turns, the pause before the next player's things appear, how long a message stays. Code never calls a fixed `delay`; it reads `currentPace` in composition and calls `pace.wait(ms)` in effects.
- **Animations** (`Motion`: Off, Gentle, Full) scale every movement: `motion.spec(ms)` gives an instant `snap()` when animations are off and a slower tween when gentle; `motion.swing(x)` shrinks bounces and shakes.
- **Pours in Color bottles** follow simple fluid mechanics (`BottlesFlow.kt`), worked out from the animation's progress so a frame keeps no state and allocates nothing: the bottle turns at an even pace and whatever stands over the lip runs out, leaving by the weir law (flow ∝ head^3/2, at the critical speed); the stream falls on a parabola and thins by continuity (width ∝ √(flow / speed)); each surface sloshes as a damped oscillator at the frequency of its first wave mode (ω² = g·k·tanh(k·depth)), pushed by the bottle's acceleration and by the stream landing. The sponge's stream uses the same falls and ends in drops.
- **Vibration** (`Haptics`) has three groups that can be turned off separately (moves on a board, buttons, end of a game). It uses the view's haptic feedback, which needs no permission and follows the phone's own "vibrate on touch".

## Zoom and one-hand gestures

`ZoomableBoard` wraps every board. It listens on the **Initial** pointer pass, before the game sees the events:

- Two or more fingers (when *pinch to zoom* is on) → zoom around the fingers' centroid and pan, up to 4×; those events are consumed so the game never sees a stray tap.
- One finger → passed through untouched; games use ordinary local coordinates because the board is transformed with `graphicsLayer` (Compose maps the touch coordinates back automatically).
- One-hand *double tap*: the second tap of a double tap is consumed; tap = zoom step (1× → 2× → 3× → 1×), tap-and-drag = pan.
- One-hand *press and rotate*: after the long-press timeout (with haptic feedback) the angle of the finger around the press point drives an exponential zoom (clockwise = in). Double tap resets, double-tap-and-drag pans.
- **One-finger pan** (`OneFingerPan`): games played only by taps (Kakuro, Killer sudoku, Mahjong) let one finger move a zoomed-in board; the Nonogram, where a drag paints, moves the board only with a drag that starts outside its play area.
- **Opening zoomed in**: with *piece and button size* above 100 %, those four games open already zoomed in, looking at the best place to start (`ZoomAnchor`). The first 3 times each one does so, `ZoomHint` dims the board and a small hand shows the drag that moves it.

Offsets are clamped so the board can never be dragged out of view, and a reset button appears while zoomed.

## Art without images

All art is drawn at runtime with Compose `DrawScope`, so it is sharp at any zoom and recolors itself for each of the six palettes:

- **Depth**: `raisedBlock()` draws stacked side layers from light to dark plus a gradient face (mahjong tiles, dice); `glossyDisc()` draws a shadow, a radial gradient, a ridge and a highlight (checkers, reversi discs, dots); cards get a soft multi-layer shadow.
- **Cards**: suit symbols are vector paths; ranks are large in both top corners so overlapped cards stay readable; face cards get a crown; the color-blind palette uses a four-color deck; French uses R/D/V for King/Queen/Jack.
- **Mahjong**: dots, bamboo (with the traditional bird on the 1), characters (Chinese numerals + 萬), winds, dragons, flowers and seasons, plus a Western index in the corner.
- **Pixel art** (`ui/art/PixelArt.kt`): the Farm, Life trail, the Parking lot, the Journey, Pet friend and the Pinball table are small pictures written as rows of characters in the code, packed into an `IntArray` of runs (column, row, length, color) and drawn on whole pixels. A 2:1 isometric grid places the farm tiles, and `PixelColors` adapts the shared cozy colors to every palette.
- **Home thumbnails**: each game's picture on the home screen is drawn by `Thumbnails.kt`, with a spoken name for TalkBack.
- **Palettes**: Normal, High contrast and Color-blind (Okabe–Ito), each light and dark. In the accessible palettes every colored piece also carries a shape (`drawSymbol`).

## Learn to play and the lessons

- **Learn to play** shows the game's page from the docs: the Gradle task `HowToPages` copies `docs/<lang>/games/<game>.md` into the app's assets, so the page in the app and the page on GitHub are the same file. `HowTo.clean` leaves out the language bar, the images and the HTML wrappers, and `Markdown.kt` draws the small subset the pages use (headings, paragraphs, lists, tables, bold). A language without the page falls back to English.
- **Lessons** (`Tutorial`): a position prepared for the lesson plus a few steps, each saying one thing about one place of the board. A step is `READ` (only points it out), `SHOW` (a hand plays the move) or `TRY` (only that place answers the touch). The game tells the lesson where its places are and how to play them through `TutorialGuide`, so the lesson runs on the game's own screen. Games with a lesson: Solitaire, Sudoku, Buraco, Mahjong and the Journey (`games/Tutorials.kt`); every new game comes with one.

## Taking turns on one phone

- A game with `takeTurns` adds "take turns on this phone" to the mode screen; `tables` lists the seats it can be played with (`TableSize`, with a number of teams, so the same 4 or 6 seats can be offered in pairs, trios or each for themselves).
- `Handoff` covers the screen between turns. While its phase is not `PLAYING`, the game hides everything private to a player (cards in hand, ships, a rack). The cover shows who plays next; a tap dims the scene, switches to that player's side of the table, waits (following the waiting time) and then shows their things. The board never turns around.
- A game played by people ends with `GameOutcome(shared = true)`: nobody won against the phone, so the end says "End of the game" and who won.

## Puzzle generators

| Game | Method | Guarantee (tested) |
|---|---|---|
| Sudoku | Random full grid by backtracking; remove clues in random order, keeping each removal only if a solution counter (most-constrained-cell backtracking, stops at 2) still finds exactly one solution. | Unique solution; clue count per level |
| Killer sudoku | A random full sudoku, random cages grown cell by cell; a solver that reasons like a person (with the techniques of the level) splits the cage where it gets stuck and tries again. | Solved by logic alone, so exactly one solution |
| Kakuro | A random symmetric layout with runs of 2 to the level's maximum, a random filling (backtracking), sums read from it; while logic cannot settle every square, one unsettled digit is changed. | Solved by logic alone, so exactly one solution |
| Nonogram | Hand-made pictures (or a random symmetric pattern), kept only when looking at one line at a time is always enough to find another square. | Unique picture, never needs a guess |
| Mahjong | Fixed layouts (tower 48, fortress 96, turtle 144 turned upright). Faces are assigned by *simulating the game backwards*: repeatedly remove two currently free positions and give them a matching pair. Shuffle re-runs this on the remaining tiles. | Every deal and every reshuffle is solvable |
| Free Cells | Random deals checked by a best-first solver: Easy is won with two free cells, Medium needs three, Hard all four. The same solver gives hints. | Every deal can be won |
| Box pusher | Boxes start on their spots and are pulled away by random backwards moves; a breadth-first solver finds the fewest pushes. | Every room can be solved |
| Parking lot | Random vehicles around the red car; of every arrangement they can reach, the start is one whose fewest moves out falls in the level's range. | Solvable, with a known fewest number of moves |
| Color bottles | The level's colors are shuffled into full bottles, plus two empty ones; a depth-first solver (with the shelf's states remembered) keeps only shelves it can sort, and rejects bottles that start with one color or a long run. Every shelf must have at least two ways out (ways that start with different pours). Hint keeps the whole way it found (from the beam search below, or the solver) in the state and moves along it while the player pours its steps, so following every Hint always ends the shelf; any other pour drops it and the next Hint works out a new one. Then a player who pours without thinking ahead plays it 16 times, always with the same seeds: Easy keeps shelves that player wins 7 to 12 times, Medium 2 to 6, Hard at most once, so each level asks for more planning. Taller bottles (medium, and tall tubes of up to 12 layers) use fewer colors so the search stays quick. The minimum shown beside the moves is a beam search that keeps, after each pour, the 120 arrangements with the fewest runs of color and stops at the first sorted one; it is an estimate (never more than the solver's way), so a player can beat it and set a record. | Every shelf can be sorted |
| Switch off the lights | Random taps from a dark board; the solver treats the grid as a system of equations (Gaussian elimination). | Solvable; the hint follows the shortest solution |
| Maze | A perfect maze carved by a depth-first walk (recursive backtracker). | Every cell reachable; one way to the house |
| Pipes | Random spanning tree grown from the central source (randomized Prim, avoiding 4-way crosses), then every piece rotated randomly. | Connected, loop-free, solvable; never already solved |
| Connect | A Hamiltonian path (serpentine) randomized by thousands of "backbite" moves, then cut into colored segments of ≥3 cells whose ends are not adjacent. | Solvable with the whole board filled |
| Crossword | Words that suit the level and weren't used in the last games (a random long word first, then a mostly shuffled order) placed only where they cross existing letters, never touching other words sideways; best of up to 60 attempts; numbered like a printed crossword. | No letter clashes; target word count per level |
| Dots | Random colors; refill after gravity; the board is reshuffled if no move exists. | A move always exists |
| Card games | Fair shuffle of one or two decks (`kotlin.random`). | — |

## Computer opponents

A ready-made engine was considered first, as requested:

- **GNU Backgammon** is the reference open-source backgammon engine, but it is written in C under the GPL and would have to be compiled with the NDK for every CPU type, adding megabytes and forcing the whole app under the GPL.
- For **Buraco**, no established open-source engine exists (only hobby projects and forum discussions).

So the opponents are written specifically for this app, in plain Kotlin. **The computer never looks at hidden information**: in card games it sees only its own hand and what was played on the table, and when it needs to guess it imagines possible deals of the cards it has not seen.

**Reversi** — minimax with alpha-beta pruning. Evaluation: a positional weight table (corners +100, the squares next to corners −20/−50), mobility, and disc count near the end. Easy: depth 1 with 35 % random moves. Medium: depth 3 (8 in the endgame). Hard: depth 6, and a full search of the last 12 empty squares (perfect endgame).

**Backgammon** — complete move generation (enter from the bar, hitting, bearing off with the higher-die rule, "use both dice / the larger die" rule) on a side-relative view. Evaluation: pip-count difference, made points weighted by importance, prime length, anchors, blot exposure estimated from the number of the 36 rolls that hit each blot, checkers on the bar, and a separate race evaluation once contact is broken. Easy: random play 45 % of the time. Medium: best evaluation after its own move. Hard: takes the 5 best candidates and looks one roll ahead, averaging the opponent's best reply over all 21 possible rolls (expectimax).

**Buraco** — heuristic player: decides whether to take the discard pile (top card immediately usable, value of the whole pile), lays down natural sequences first, adds cards to existing sequences, places wild cards according to level (Hard keeps clean canastas clean), and discards the card with the lowest "keep value" (neighbours in hand, fit with own sequences) plus a "danger" cost for cards that would extend your sequences or match cards you picked up.

The other opponents, in short:

| Games | Method |
|---|---|
| Chess; Chinese chess, Korean chess, Shogi (`eastern/`) | Alpha-beta (negamax) with iterative deepening inside a time budget, captures first (most valuable victim, least valuable attacker), killer moves and a quiescence search on captures. Easy looks one move ahead with noise; Medium a few moves; Hard as deep as the time allows. |
| Checkers, Nine Men’s Morris, Mancala, Four in a row | Negamax with alpha-beta and iterative deepening; Four in a row uses bitboards and a transposition table. |
| Gomoku | Every window of five cells scored incrementally; fours are always finished or blocked; Medium and Hard search with alpha-beta over the best-looking cells, and Hard also looks for a win by a series of fours. |
| Go | Easy plays almost at random but takes stones in atari; Medium and Hard run a light Monte Carlo tree search (UCT) within a time budget. No level fills its own eyes. |
| Ludo | Every level takes a winning move; Easy then plays at random, Medium greedily, Hard looks one roll ahead (expectimax). |
| Truco | Imagines many deals of the unseen cards, plays them out with a sensible policy and counts its "win chance"; asks for truco, accepts, raises and sometimes bluffs from it. |
| Sueca, Bisca, Hearts, Escova, Cacheta | Hand-written card sense (take points cheaply, load a partner's sure trick, keep trumps and aces); the Hard Sueca and Bisca also try each card against imagined deals. |
| Battleship | Easy hits ships only by chance; Medium hunts at random and then finishes a ship it hit; Hard also aims where the ships still afloat fit best. |

### Benchmarks

Computer vs. computer, produced by `AiBenchmarkTest` (opt-in):

| Game | Hard vs Easy | Medium vs Easy | Hard vs Medium |
|---|---|---|---|
| Buraco (100 games) | 92 % wins, +903 pts avg | 92 %, +925 pts | 52 %, +77 pts |
| Backgammon (60 games) | 98 % | 100 % | 48 % |
| Reversi (20 games) | 100 % | 95 % | 95 % |

Medium and Hard are close when two computers play Backgammon or Buraco — both are far stronger than Easy. Against people, Hard's extra knowledge (look-ahead in Backgammon, memory of your pickups and defensive discards in Buraco) matters more than against another program. `EasternBenchmarkTest` does the same for Chinese chess, Korean chess and Shogi.

## Internationalization

- **10 languages**: UI strings live in `res/values/strings.xml` (English) and `values-pt`, `values-es`, `values-fr`, `values-it`, `values-de`, `values-ru`, `values-ja`, `values-zh` and `values-ar`. Lint fails on a missing translation, and `TranslationsTest` checks the placeholders.
- The in-app language override wraps the Compose tree in a context created with `createConfigurationContext`, so it works on every Android version without AppCompat. Android 13+ also lists the languages in the system's per-app language settings (`locales_config.xml`).
- Only these ten languages are packaged (`localeFilters`), and language splits are disabled for app bundles so switching never needs a download.
- **Arabic** reads right to left: screens are mirrored, while game boards keep their own layout. A row with physical sides (the Pinball flippers) is forced to left-to-right.
- **Games limited to some languages**: a game lists its `languages` (the Cryptogram needs an alphabet, so it has no Chinese or Japanese). It still appears on the home screen; in another language `GameLanguages` asks which language to play in, remembers the choice and pins the saved game to it.
- **Word games** share `WordKit`: dictionaries in `assets/crossword/<lang>.txt` (`ANSWER|clue|level`, more than a thousand words per language, checked by `scripts/check_dictionary.py` and `DictionarySizeTest`) and the keyboards (QWERTY, Spanish with Ñ, AZERTY, QWERTZ, ЙЦУКЕН). Answers are normalized (upper case, accents removed, Spanish Ñ and Russian Й kept, Œ → OE, German Ä Ö Ü ß → AE OE UE SS, Russian Ё → Е; Japanese becomes katakana with small kana written full size); Arabic drops harakat and writes أ إ آ as ا, and its grid is shown mirrored so across words read right to left; in Chinese and Japanese every character is one square and the letters are picked from a bank.

## Testing

More than 1,200 tests in about 130 test classes, run on every pull request with `./gradlew lintDebug testDebugUnitTest` (lint treats warnings as errors).

| Tests | What they cover |
|---|---|
| `<Game>Test` (one or more per game: `SudokuEngineTest`, `ChessTest`, `FarmTest`, `PinballTest`…) and `PuzzleGeneratorsTest` | Rules, generator guarantees (unique or always solvable), AI speed and correctness, save compatibility |
| `<Game>UiTest` (Robolectric) | Each game's screen: taps, turns, dialogs, the computer's moves, taking turns |
| `AppFlowTest`, `SetupTest`, `OpenLastGameTest`, `DeleteSaveTest`, `MatchAndClockTest`, `ClockAndRestartUiTest` | Autosave round trip, corrupted save, settings persistence, the first-run setup, "continue?", matches and the clock |
| `ZoomableBoardPanTest`, `OneFingerPanUiTest`, `ZoomOpeningUiTest` | Pinch, one-hand zoom, one-finger pan and boards that open zoomed in |
| `TutorialTest`, `HowToTest` | Every lesson plays to the end; every Learn to play page exists in the 10 languages |
| `TranslationsTest`, `DictionarySizeTest`, `GameLanguagesTest`, `LanguageFallbackTest` | Every key translated, identical placeholders, dictionary sizes, games limited to some languages |
| `SaveSizeTest`, `PixelArtTest`, `CatalogTest` | Save sizes, pixel pictures, the list of games |
| `ScreenshotTest` (opt-in: `./gradlew screenshots`) | Renders every screen and game to `docs/screenshots` |
| `AiBenchmarkTest`, `EasternBenchmarkTest` (opt-in) | The benchmark tables above |
| `PlayAssetsTest` (opt-in) | The Google Play graphics |
