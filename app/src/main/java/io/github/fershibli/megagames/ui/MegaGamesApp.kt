package io.github.fershibli.megagames.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.ChoiceStore
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.GameLanguages
import io.github.fershibli.megagames.core.GameVariant
import io.github.fershibli.megagames.core.PlaySetup
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.SavedGame
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.SettingsStore
import io.github.fershibli.megagames.core.offersMatches
import io.github.fershibli.megagames.core.offersTimeLimit
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.core.rememberChoiceStore
import io.github.fershibli.megagames.core.rememberWorldStore
import io.github.fershibli.megagames.games.tutorialOf
import io.github.fershibli.megagames.ui.components.BigDialog
import io.github.fershibli.megagames.ui.screens.GameChoices
import io.github.fershibli.megagames.ui.screens.GameScreen
import io.github.fershibli.megagames.ui.screens.HomeOrder
import io.github.fershibli.megagames.ui.screens.HomeScreen
import io.github.fershibli.megagames.ui.screens.HowToScreen
import io.github.fershibli.megagames.ui.screens.LanguageFallbackDialog
import io.github.fershibli.megagames.ui.screens.levelFor
import io.github.fershibli.megagames.ui.screens.offersMode
import io.github.fershibli.megagames.ui.screens.SettingsScreen
import io.github.fershibli.megagames.ui.screens.SetupScreen
import io.github.fershibli.megagames.ui.screens.StartScreen
import io.github.fershibli.megagames.ui.screens.TutorialScreen
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme

/**
 * Screens of the app. Navigation is a tiny state machine: no navigation library is needed.
 * [language] is the language a game is pinned to (see [GameLanguages]); `null` follows the app.
 *
 * From the menu to a game there is one page, [Start]: the game's picture, "Learn to play" and
 * every question the game has (rules, who plays, level, table, match, time limit), with the last
 * answers chosen, so "Play" starts it.
 */
sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    /** The questions of the first time the app opens (also opened again from the settings). */
    data object Setup : Screen
    data class Start(val game: GameId, val language: AppLanguage? = null) : Screen
    data class HowTo(val game: GameId, val language: AppLanguage?, val back: Screen) : Screen
    /** The lesson played on the game's board, for the games that have one. */
    data class Tutorial(val game: GameId, val language: AppLanguage?, val back: Screen) : Screen
    data class Playing(val game: GameId, val difficulty: Difficulty, val variant: GameVariant?, val setup: PlaySetup, val saved: SavedGame?, val language: AppLanguage? = null) : Screen
}

@Composable
fun MegaGamesApp(
    settingsStore: SettingsStore,
    saveStore: SaveStore,
    offerResume: Boolean,
    onDarkMode: (Boolean) -> Unit = {},
    choiceStore: ChoiceStore = rememberChoiceStore(),
    // Languages of each game; tests replace it to try a game limited to a few languages.
    languagesOf: (GameId) -> Set<AppLanguage>? = { it.languages },
    // The first time the app opens it asks a few questions before showing the games.
    firstRun: Boolean = false,
    worldStore: WorldStore = rememberWorldStore(),
) {
    var settings by remember { mutableStateOf(settingsStore.load()) }
    LaunchedEffect(settings.darkMode) { onDarkMode(settings.darkMode) }
    val updateSettings: (Settings) -> Unit = {
        settings = it
        settingsStore.save(it)
    }
    // With "open the last game" on (off by default), a saved game found at cold start goes straight
    // to the game screen, which asks "continue or go back to the menu?". Off, the app opens on the
    // menu; the game stays saved and can be continued from the list.
    val initial = remember {
        // The setup is for fresh installs only: someone updating from an older version skips it.
        if (firstRun) settingsStore.skipSetupForExistingUser(saveStore, worldStore)
        val saved = if (offerResume && settings.openLastGame) saveStore.load() else null
        val game = saved?.let { GameId.fromKey(it.game) }
        if (saved != null && game != null) {
            // A game keeps the language it was started in.
            val language = GameLanguages.restored(languagesOf(game), settings.language, GameLanguages.fromName(saved.language))
            Screen.Playing(game, saved.difficulty, game.variant(saved.variant), saved.setup, saved, language)
        } else if (firstRun && !settingsStore.setupDone) {
            // A game waiting to be continued comes first: the questions wait for the next start.
            Screen.Setup
        } else {
            Screen.Home
        }
    }
    var screen by remember { mutableStateOf(initial) }
    var askResume by rememberSaveable { mutableStateOf(initial is Screen.Playing) }
    // A game not available in the app language asks which language to play in first.
    var askLanguage by remember { mutableStateOf<Pair<GameId, List<AppLanguage>>?>(null) }

    // A game with a game in progress asks first: continue it, or start a new one?
    var askContinue by remember { mutableStateOf<SavedGame?>(null) }

    // Back to a game in progress, in the language it was started in.
    fun resume(saved: SavedGame) {
        val game = GameId.fromKey(saved.game) ?: return
        val language = GameLanguages.restored(languagesOf(game), settings.language, GameLanguages.fromName(saved.language))
        choiceStore.recordPlayed(game)
        screen = Screen.Playing(game, saved.difficulty, game.variant(saved.variant), saved.setup, saved, language)
    }

    // The answers of a game's start page, from what was chosen the last time it was played.
    fun lastChoices(game: GameId): GameChoices {
        val variant = game.variant(choiceStore.lastVariant(game))
        val seats = choiceStore.lastSeats(game)
        val teams = choiceStore.lastTeams(game)
        val table = if (game.tables.size > 1) {
            game.tables.firstOrNull { it.seats == seats && it.teams == teams } ?: game.tables.firstOrNull { it.seats == seats } ?: game.tables.first()
        } else {
            game.tables.firstOrNull()
        }
        return GameChoices(
            variant = variant,
            together = game.offersMode(variant) && choiceStore.lastTogether(game),
            // A game never played starts on the default level of the settings.
            difficulty = game.levelFor(choiceStore.lastDifficulty(game) ?: settings.defaultDifficulty),
            table = table,
            bestOf = choiceStore.lastBestOf(game),
            minutes = choiceStore.lastMinutes(game),
        )
    }

    // A new game with the answers of its start page, which are remembered for next time.
    fun start(game: GameId, choices: GameChoices, language: AppLanguage?) {
        val together = choices.together && game.offersMode(choices.variant)
        // People taking turns need no level: the computer doesn't play.
        val vsComputer = game.hasDifficulty && !together
        val difficulty = if (vsComputer) game.levelFor(choices.difficulty) else settings.defaultDifficulty
        val table = choices.table?.takeIf { it in game.tables } ?: game.tables.firstOrNull()
        val setup = PlaySetup(
            together = together,
            seats = table?.seats ?: 0,
            teams = table?.teams ?: 0,
            bestOf = if (game.offersMatches && !together) choices.bestOf else 1,
            minutes = if (game.offersTimeLimit) choices.minutes else 0,
        )
        choices.variant?.let { choiceStore.rememberVariant(game, it) }
        if (vsComputer) choiceStore.rememberDifficulty(game, difficulty)
        choiceStore.recordPlayed(game)
        choiceStore.rememberSetup(game, setup)
        // Pastimes (a pet, a farm) keep their own lasting world and leave the game in progress alone.
        if (game.hasDifficulty) saveStore.clear(game)
        screen = Screen.Playing(game, difficulty, choices.variant, setup, null, language)
    }

    fun open(game: GameId, language: AppLanguage?) {
        screen = Screen.Start(game, language)
    }

    // A new game of [game]: one not available in the app language asks which language to play in first.
    fun openNew(game: GameId) {
        val languages = languagesOf(game)
        val choices = GameLanguages.fallbackChoices(languages, settings.language, choiceStore.lastLanguage(game))
        if (choices == null) open(game, GameLanguages.opening(languages, settings.language)) else askLanguage = game to choices
    }

    MegaGamesTheme(settings) {
        Box(
            Modifier
                .fillMaxSize()
                .background(LocalPalette.current.background)
                .safeDrawingPadding(),
        ) {
            when (val s = screen) {
                Screen.Home -> HomeScreen(
                    onGame = { game ->
                        val saved = saveStore.load(game)
                        if (saved != null) askContinue = saved else openNew(game)
                    },
                    onSettings = { screen = Screen.Settings },
                    // Read every time the home screen shows, so the game just played is already first.
                    order = HomeOrder.of(settings, choiceStore),
                    inProgress = remember { saveStore.inProgress() },
                )
                Screen.Settings -> {
                    BackHandler { screen = Screen.Home }
                    SettingsScreen(settings, updateSettings, onClose = { screen = Screen.Home }, inGame = null, onSetup = { screen = Screen.Setup })
                }
                Screen.Setup -> SetupScreen(settings, updateSettings, onDone = {
                    settingsStore.setupDone = true
                    screen = Screen.Home
                })
                is Screen.Start -> {
                    BackHandler { screen = Screen.Home }
                    StartScreen(
                        game = s.game,
                        initial = remember(s.game) { lastChoices(s.game) },
                        onPlay = { start(s.game, it, s.language) },
                        // A game with a lesson teaches on its board first; the page of rules is one tap away from there.
                        onLearn = { screen = if (tutorialOf(s.game) != null) Screen.Tutorial(s.game, s.language, s) else Screen.HowTo(s.game, s.language, s) },
                        onBack = { screen = Screen.Home },
                        onSettings = { screen = Screen.Settings },
                        language = s.language,
                    )
                }
                is Screen.HowTo -> {
                    BackHandler { screen = s.back }
                    HowToScreen(s.game, onBack = { screen = s.back }, onSettings = { screen = Screen.Settings }, language = s.language)
                }
                is Screen.Tutorial -> {
                    BackHandler { screen = s.back }
                    TutorialScreen(
                        game = s.game,
                        lesson = tutorialOf(s.game)!!,
                        onExit = { screen = s.back },
                        onRules = { screen = Screen.HowTo(s.game, s.language, s.back) },
                        onSettings = { screen = Screen.Settings },
                        language = s.language,
                    )
                }
                is Screen.Playing -> GameScreen(
                    game = s.game,
                    difficulty = s.difficulty,
                    variant = s.variant,
                    setup = s.setup,
                    language = s.language,
                    saved = s.saved,
                    saveStore = saveStore,
                    settings = settings,
                    onSettingsChange = updateSettings,
                    askResume = askResume,
                    onResumeAnswered = { keepPlaying ->
                        askResume = false
                        // The game stays saved: it can be continued from the list of games.
                        if (!keepPlaying) screen = Screen.Home
                    },
                    // Leaving keeps the game in progress (a finished game has already been forgotten).
                    onExit = { screen = Screen.Home },
                    // Back to the start page of the same game, the last choices chosen.
                    onNewOptions = {
                        saveStore.clear(s.game)
                        screen = Screen.Start(s.game, s.language)
                    }.takeIf { s.game.hasDifficulty || s.game.variants.isNotEmpty() },
                )
            }
            askContinue?.let { saved ->
                val game = GameId.fromKey(saved.game)!!
                BigDialog(
                    title = stringResource(game.title),
                    message = stringResource(R.string.saved_game_message, stringResource(game.title)),
                    onDismiss = { askContinue = null },
                    buttons = listOf(
                        stringResource(R.string.resume_continue) to {
                            askContinue = null
                            resume(saved)
                        },
                        // The game in progress is only forgotten when the new one really starts.
                        stringResource(R.string.new_game) to {
                            askContinue = null
                            openNew(game)
                        },
                        stringResource(R.string.cancel) to { askContinue = null },
                    ),
                )
            }
            askLanguage?.let { (game, choices) ->
                LanguageFallbackDialog(
                    game, choices,
                    onChoose = { language ->
                        askLanguage = null
                        choiceStore.rememberLanguage(game, language)
                        open(game, language)
                    },
                    onCancel = { askLanguage = null },
                )
            }
        }
    }
}
