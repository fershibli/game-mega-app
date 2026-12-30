package io.github.fershibli.megagames

import io.github.fershibli.megagames.R
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.res.stringResource
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.pet.PET_WORLD_KEY
import io.github.fershibli.megagames.games.pet.PetRules
import io.github.fershibli.megagames.games.pet.PetWorld
import io.github.fershibli.megagames.games.pet.Species
import org.robolectric.RuntimeEnvironment
import io.github.fershibli.megagames.ui.components.TopBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fershibli.megagames.games.journey.Friend as JourneyFriend
import io.github.fershibli.megagames.games.journey.Region as JourneyRegion
import io.github.fershibli.megagames.games.journey.Status as JourneyStatus
import androidx.compose.ui.test.onNodeWithTag

import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.performTextReplacement
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.ui.screens.GameChoices
import io.github.fershibli.megagames.ui.screens.GameScreen
import io.github.fershibli.megagames.ui.screens.HomeScreen
import io.github.fershibli.megagames.ui.screens.InGameActions
import io.github.fershibli.megagames.ui.screens.SettingsScreen
import io.github.fershibli.megagames.ui.screens.StartScreen
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders screens to PNG files under docs/screenshots. Opt-in: ./gradlew :app:testDebugUnitTest -Pscreenshots=true
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()

    @Before
    fun onlyWhenRequested() = Assume.assumeTrue(System.getProperty("screenshots") == "true")

    private fun shot(name: String, settings: Settings = Settings(), content: @Composable () -> Unit) {
        rule.setContent {
            MegaGamesTheme(settings) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) { content() }
            }
        }
        rule.waitForIdle()
        save(name)
    }

    private val trucoChoices = GameChoices(variant = GameId.TRUCO.variants.first(), table = GameId.TRUCO.tables[1])

    /** A game's start page with [choices] chosen, scrolled to the question tagged [scrollTo] if given. */
    private fun startShot(name: String, game: GameId, choices: GameChoices, settings: Settings = Settings(), scrollTo: String? = null, toEnd: Boolean = false) {
        rule.setContent {
            MegaGamesTheme(settings) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) { StartScreen(game, choices, {}, {}, {}, {}) }
            }
        }
        rule.waitForIdle()
        if (scrollTo != null) {
            rule.onNodeWithTag(scrollTo).performScrollTo()
            rule.waitForIdle()
        }
        if (toEnd) {
            // All the way down, where the sign that the page goes on is gone.
            repeat(6) { rule.onNodeWithTag("start-page").performTouchInput { swipeUp() } }
            rule.waitForIdle()
        }
        save(name)
    }

    private fun gameShot(name: String, game: GameId, difficulty: Difficulty = Difficulty.EASY, settings: Settings = Settings(), variant: String? = null, tab: String? = null) {
        rule.setContent {
            MegaGamesTheme(settings) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(game.title), {})
                    Box(Modifier.weight(1f)) { GameContent(game, GameHost(game, difficulty, null, null, game.variant(variant)) {}) }
                }
            }
        }
        // Wait until the puzzle is generated (the loading spinner is gone), whatever the language.
        rule.waitUntil(60_000) { rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).fetchSemanticsNodes().isEmpty() }
        rule.waitForIdle()
        if (tab != null) {
            // The farm's windows open from their buildings: the truck the orders, the house the awards, the barn itself.
            rule.onNodeWithTag(mapOf("orders" to "farm-orders-truck", "achievements" to "farm-house").getOrDefault(tab, "farm-$tab")).performClick()
            rule.waitForIdle()
        }
        save(name)
    }

    private fun save(name: String) {
        val dir = File(System.getProperty("screenshotDir") ?: "build/screenshots").apply { mkdirs() }
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun home() = shot("home") { HomeScreen({}, {}) }
    @Test fun homeDark() = shot("home_dark", Settings(darkMode = true)) { HomeScreen({}, {}) }
    @Test fun homeHighContrast() = shot("home_high_contrast", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST)) { HomeScreen({}, {}) }
    @Test fun homeColorblindDark() = shot("home_colorblind_dark", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND, darkMode = true)) { HomeScreen({}, {}) }
    @Test fun homeOneHand() = shot("home_one_hand", Settings(oneHand = true)) { HomeScreen({}, {}) }
    @Test fun homeChinese() = shot("home_zh", Settings(language = io.github.fershibli.megagames.core.AppLanguage.CHINESE)) { HomeScreen({}, {}) }
    @Test fun homeArabic() = shot("home_ar", Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC)) { HomeScreen({}, {}) }
    @Test fun settingsArabic() = shot("settings_ar", Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC)) { SettingsScreen(Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC), {}, {}, null) }
    /** The new "open the last game" switch, off as it comes, at the end of the game list options. */
    @Test fun settingsOpenLastGamePt() {
        val pt = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)
        rule.setContent {
            MegaGamesTheme(pt) { Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) { SettingsScreen(pt, {}, {}, null) } }
        }
        rule.onNodeWithText("Abrir no último jogo").performScrollTo()
        rule.waitForIdle()
        save("settings_resume_pt")
    }
    /** "Show game names", on as it comes, and the choice of when long names scroll. */
    @Test fun settingsGameNamesPt() {
        val pt = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)
        rule.setContent {
            MegaGamesTheme(pt) { Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) { SettingsScreen(pt, {}, {}, null) } }
        }
        rule.onNodeWithText("Sempre").performScrollTo()
        rule.waitForIdle()
        save("settings_game_names_pt")
    }
    @Test fun sudokuArabic() = gameShot("game_sudoku_ar", GameId.SUDOKU, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC))
    @Test fun crosswordArabic() = gameShot("game_crossword_ar", GameId.CROSSWORD, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC))
    @Test fun homeJapanese() = shot("home_ja", Settings(language = io.github.fershibli.megagames.core.AppLanguage.JAPANESE)) { HomeScreen({}, {}) }
    @Test fun languageFallbackJapanese() = shot("language_fallback_ja", Settings(language = io.github.fershibli.megagames.core.AppLanguage.JAPANESE)) {
        HomeScreen({}, {})
        io.github.fershibli.megagames.ui.screens.LanguageFallbackDialog(GameId.CROSSWORD, listOf(io.github.fershibli.megagames.core.AppLanguage.SPANISH, io.github.fershibli.megagames.core.AppLanguage.ENGLISH, io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), {}, {})
    }
    @Test fun buracoPt() = gameShot("game_buraco_pt", GameId.BURACO, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun sudokuFrLeftHanded() = gameShot("game_sudoku_fr_left", GameId.SUDOKU, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.FRENCH, leftHanded = true))
    @Test fun solitaireBigText() = gameShot("game_solitaire_big_text", GameId.SOLITAIRE, settings = Settings(fontScale = 1.4f, pieceScale = 1.4f))
    @Test fun startMahjong() = startShot("start_mahjong", GameId.MAHJONG, GameChoices(difficulty = Difficulty.MEDIUM))
    @Test fun startReversiTogetherPt() = startShot("start_reversi_together_pt", GameId.REVERSI, GameChoices(together = true), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun handoffPt() = shot("handoff_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
        val handoff = androidx.compose.runtime.remember { io.github.fershibli.megagames.ui.components.Handoff().apply { passTo(io.github.fershibli.megagames.ui.components.Seat("Jogador 2", androidx.compose.ui.graphics.Color(0xFFD9534F))) } }
        io.github.fershibli.megagames.ui.components.HandoffOverlay(handoff) {}
    }
    @Test fun tutorialSolitairePt() {
        rule.mainClock.autoAdvance = false
        val guide = io.github.fershibli.megagames.ui.components.TutorialGuide()
        rule.setContent {
            MegaGamesTheme(Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    io.github.fershibli.megagames.ui.screens.TutorialScreen(GameId.SOLITAIRE, io.github.fershibli.megagames.games.solitaire.solitaireTutorial, {}, {}, {}, guide = guide)
                }
            }
        }
        fun until(condition: () -> Boolean) { repeat(300) { if (!condition()) rule.mainClock.advanceTimeBy(100) } }
        // The ace is shown, then the two is asked; two touches elsewhere bring the hand.
        rule.onNodeWithText("Próximo").performClick()
        rule.mainClock.advanceTimeByFrame()
        until { rule.onAllNodes(androidx.compose.ui.test.hasText("Próximo") and androidx.compose.ui.test.isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Próximo").performClick()
        rule.mainClock.advanceTimeByFrame()
        until { guide.expected == "column:2:2" }
        val other = guide.rect("column:6:1")!!
        repeat(2) { rule.onRoot().performTouchInput { click(other.center) } }
        rule.mainClock.advanceTimeBy(1600)
        save("tutorial_solitaire_pt")
    }
    @Test fun setupWelcomePt() = shot("setup_welcome_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
        io.github.fershibli.megagames.ui.screens.SetupScreen(Settings(), {}, {})
    }
    @Test fun setupHandPt() = shot("setup_hand_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, leftHanded = true)) {
        io.github.fershibli.megagames.ui.screens.SetupScreen(Settings(leftHanded = true), {}, {}, startAt = 2)
    }
    @Test fun setupListPt() = shot("setup_list_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
        io.github.fershibli.megagames.ui.screens.SetupScreen(Settings(), {}, {}, startAt = 3)
    }
    @Test fun setupTextBigPt() = shot("setup_text_big_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = 1.4f)) {
        io.github.fershibli.megagames.ui.screens.SetupScreen(Settings(fontScale = 1.4f), {}, {}, startAt = 1)
    }
    @Test fun homeInProgressPt() = shot("home_in_progress_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
        HomeScreen({}, {}, inProgress = setOf(GameId.SOLITAIRE, GameId.BURACO))
    }
    // The start page of a game: a simple one (Sudoku), the fullest one (Truco) and one with no questions (Pet).
    @Test fun startSudokuPt() = startShot("start_sudoku_pt", GameId.SUDOKU, GameChoices(minutes = 10), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun startSudokuDarkPt() = startShot("start_sudoku_dark_pt", GameId.SUDOKU, GameChoices(minutes = 10), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    @Test fun startTrucoPt() = startShot("start_truco_pt", GameId.TRUCO, trucoChoices, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun startTrucoDarkPt() = startShot("start_truco_dark_pt", GameId.TRUCO, trucoChoices, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    @Test fun startTrucoHighContrastPt() = startShot("start_truco_high_contrast_pt", GameId.TRUCO, trucoChoices, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST))
    @Test fun startTrucoBigTextPt() = startShot("start_truco_big_text_pt", GameId.TRUCO, trucoChoices, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = 1.4f))
    /** The same page with big text, scrolled to its last question. */
    @Test fun startTrucoBigTextEndPt() = startShot("start_truco_big_text_end_pt", GameId.TRUCO, trucoChoices, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = 1.4f), toEnd = true)
    @Test fun startBuracoPt() = startShot("start_buraco_pt", GameId.BURACO, GameChoices(table = GameId.BURACO.tables[2]), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), scrollTo = "start-table")
    @Test fun startPetPt() = startShot("start_pet_pt", GameId.PET, GameChoices(), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun howToSolitairePt() = shot("howto_solitaire_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
        io.github.fershibli.megagames.ui.screens.HowToScreen(GameId.SOLITAIRE, onBack = {}, onSettings = {})
    }
    @Test fun settings() = shot("settings") { SettingsScreen(Settings(), {}, {}, null) }
    @Test fun settingsInGamePt() = shot("settings_in_game_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
        SettingsScreen(Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), {}, {}, InGameActions(onResume = {}, onNewGame = {}, onNewOptions = {}, onLearn = {}, onMainMenu = {}))
    }
    @Test fun missionPt() = shot("mission_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { io.github.fershibli.megagames.ui.screens.MissionDialog {} }
    @Test fun resumeDialog() = shot("resume_dialog") {
        val store = SaveStore(org.robolectric.RuntimeEnvironment.getApplication())
        GameScreen(GameId.SUDOKU, Difficulty.EASY, null, store, Settings(), {}, askResume = true, onResumeAnswered = {}, onExit = {})
    }
    @Test fun sudoku() = gameShot("game_sudoku", GameId.SUDOKU)
    @Test fun solitaire() = gameShot("game_solitaire", GameId.SOLITAIRE)
    @Test fun lightsPt() = gameShot("game_lights_pt", GameId.LIGHTS, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun boxesPt() = gameShot("game_boxes_pt", GameId.BOXES, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun mergePt() = gameShot("game_merge_pt", GameId.MERGE, Difficulty.EASY, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun tangramPt() = gameShot("game_tangram_pt", GameId.TANGRAM, Difficulty.EASY, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun solitaireSideways() = gameShot("game_solitaire_sideways", GameId.SOLITAIRE, settings = Settings(solitaireSideways = true))
    @Test fun solitaireColorblind() = gameShot("game_solitaire_colorblind", GameId.SOLITAIRE, settings = Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND))
    @Test fun reversi() = gameShot("game_reversi", GameId.REVERSI)
    @Test fun mahjongEasy() = gameShot("game_mahjong_easy", GameId.MAHJONG)
    @Test fun mahjongHard() = gameShot("game_mahjong_hard", GameId.MAHJONG, Difficulty.HARD)
    @Test fun mahjongDark() = gameShot("game_mahjong_dark", GameId.MAHJONG, Difficulty.MEDIUM, Settings(darkMode = true))
    @Test fun pipes() = gameShot("game_pipes", GameId.PIPES, Difficulty.MEDIUM)
    @Test fun connect() = gameShot("game_connect", GameId.CONNECT, Difficulty.MEDIUM)
    @Test fun connectColorblind() = gameShot("game_connect_colorblind", GameId.CONNECT, Difficulty.MEDIUM, Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND))
    @Test fun dots() = gameShot("game_dots", GameId.DOTS)
    @Test fun cube3() = gameShot("game_cube", GameId.CUBE, Difficulty.MEDIUM, variant = "3")
    @Test fun cube5Colorblind() = gameShot("game_cube_5_colorblind", GameId.CUBE, Difficulty.HARD, Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND), variant = "5")
    @Test fun dotsHighContrastDark() = gameShot("game_dots_hc_dark", GameId.DOTS, settings = Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST, darkMode = true))
    /** Free play in Portuguese, with points on the bar and two stars waiting on the board. */
    @Test fun dotsFreePt() {
        val start = io.github.fershibli.megagames.games.dots.Dots.newGame(Difficulty.EASY, kotlin.random.Random(3), free = true)
        val state = start.copy(grid = start.grid.mapIndexed { i, c -> if (i == 14 || i == 27) io.github.fershibli.megagames.games.dots.Dots.BURST else c }, score = 186)
        val saved = io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.dots.DotsState.serializer(), state)
        val pt = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)
        shot("game_dots_free_pt", pt) {
            Column(Modifier.fillMaxSize()) {
                TopBar(stringResource(GameId.DOTS.title), {})
                Box(Modifier.weight(1f)) { GameContent(GameId.DOTS, GameHost(GameId.DOTS, Difficulty.EASY, saved, null, GameId.DOTS.variant("free")) {}) }
            }
        }
    }
    @Test fun crosswordEasy() = gameShot("game_crossword_easy", GameId.CROSSWORD)
    @Test fun crosswordEasyPt() = gameShot("game_crossword_easy_pt", GameId.CROSSWORD, Difficulty.EASY, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun xiangqi() = gameShot("game_xiangqi", GameId.XIANGQI)
    @Test fun janggiDark() = gameShot("game_janggi_dark", GameId.JANGGI, settings = Settings(darkMode = true))
    @Test fun shogiJapanese() = gameShot("game_shogi_ja", GameId.SHOGI, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.JAPANESE))
    @Test fun crosswordHard() = gameShot("game_crossword_hard", GameId.CROSSWORD, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun crosswordChinese() = gameShot("game_crossword_zh", GameId.CROSSWORD, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.CHINESE))
    @Test fun crosswordJapanese() = gameShot("game_crossword_ja", GameId.CROSSWORD, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.JAPANESE))
    @Test fun crosswordRussian() = gameShot("game_crossword_ru", GameId.CROSSWORD, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.RUSSIAN))
    @Test fun crosswordGerman() = gameShot("game_crossword_de", GameId.CROSSWORD, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.GERMAN))
    @Test fun backgammon() = gameShot("game_backgammon", GameId.BACKGAMMON)
    @Test fun backgammonDark() = gameShot("game_backgammon_dark", GameId.BACKGAMMON, settings = Settings(darkMode = true))
    @Test fun backgammonUpright() = gameShot("game_backgammon_upright", GameId.BACKGAMMON, settings = Settings(backgammonUpright = true))
    @Test fun buraco() = gameShot("game_buraco", GameId.BURACO)
    @Test fun sudokuDark() = gameShot("game_sudoku_dark", GameId.SUDOKU, settings = Settings(darkMode = true))
    @Test fun checkers() = gameShot("game_checkers", GameId.CHECKERS)
    @Test fun chess() = gameShot("game_chess", GameId.CHESS)
    @Test fun petChoose() = gameShot("game_pet_choose", GameId.PET)
    @Test fun petRoom() {
        // A cat already living in the room.
        WorldStore(RuntimeEnvironment.getApplication()).run {
            save(PET_WORLD_KEY, PetWorld.serializer(), PetRules.adopt(PetWorld(), Species.CAT, "Sunny", System.currentTimeMillis()))
            flush()
        }
        gameShot("game_pet", GameId.PET)
    }
    @Test fun farm() {
        seedFarm()
        gameShot("game_farm", GameId.FARM)
    }
    @Test fun farmPt() {
        seedFarm(full = true)
        gameShot("game_farm_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    }
    @Test fun farmDark() {
        seedFarm(full = true, stars = 16, mill = workingMill(), lake = lakeWithNet())
        gameShot("game_farm_dark", GameId.FARM, settings = Settings(darkMode = true))
    }
    @Test fun farmBigText() {
        seedFarm(full = true)
        gameShot("game_farm_big_text", GameId.FARM, settings = Settings(fontScale = Settings.SCALE_MAX))
    }
    @Test fun farmHighContrast() {
        seedFarm(full = true, stars = 16, mill = workingMill(), lake = lakeWithNet())
        gameShot("game_farm_high_contrast", GameId.FARM, settings = Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST))
    }
    /** The big buttons with their prices (the bigger the farm, the dearer), in light, dark and the largest text. */
    @Test fun farmPaidPt() {
        seedFarm(full = true)
        gameShot("game_farm_paid_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    }
    @Test fun farmPaidDarkPt() {
        seedFarm(full = true)
        gameShot("game_farm_paid_dark_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    }
    @Test fun farmPaidBigTextPt() {
        seedFarm(full = true)
        gameShot("game_farm_paid_big_text_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
    }
    /** Not enough coins: the buttons rest and a line says one by one is free. */
    @Test fun farmPaidShortPt() {
        seedFarm(full = true, coins = 3)
        gameShot("game_farm_paid_short_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    }
    @Test fun farmPaidShortBigTextPt() {
        seedFarm(full = true, coins = 3)
        gameShot("game_farm_paid_short_big_text_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
    }
    @Test fun farmNewBedPt() {
        seedFarm()
        gameShot("game_farm_new_bed_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-buy-plot").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-plot-picture").assertExists()
        rule.mainClock.autoAdvance = false
        // The picture goes through its stages: stop on the harvest.
        rule.mainClock.advanceTimeBy(2_800)
        save("game_farm_new_bed_pt")
    }
    @Test fun farmInfoCardPt() {
        seedFarm(full = true)
        gameShot("game_farm_card_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        // A bed still growing says so on a card over the map, which stays where it was.
        rule.onNodeWithTag("farm-plot-2").performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithTag("farm-note").assertExists()
        save("game_farm_card_pt")
    }
    /** A tap on an animal that is very fond of the farm: five hearts float up above it as it hops. */
    @Test fun farmHeartsPt() {
        seedFarm(full = true, pats = 4 * io.github.fershibli.megagames.games.farm.FarmRules.POINTS_PER_HEART - 1)
        gameShot("game_farm_hearts_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-pen-1").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(350)
        rule.onNodeWithTag("farm-hearts").assertExists()
        save("game_farm_hearts_pt")
    }
    @Test fun farmHeartsDark() {
        seedFarm(full = true, pats = 2 * io.github.fershibli.megagames.games.farm.FarmRules.POINTS_PER_HEART - 1)
        gameShot("game_farm_hearts_dark", GameId.FARM, settings = Settings(darkMode = true))
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-pen-2").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(350)
        rule.onNodeWithTag("farm-hearts").assertExists()
        save("game_farm_hearts_dark")
    }
    @Test fun farmSowPrices() {
        // Every crop open (the pumpkin's stars), so every price shows.
        seedFarm(stars = io.github.fershibli.megagames.games.farm.Crop.PUMPKIN.stars)
        gameShot("game_farm_sow_prices", GameId.FARM)
        // Every seed shows its price with the coin picture.
        rule.onNodeWithTag("farm-plot-4").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("What shall we sow?").assertExists()
        save("game_farm_sow_prices")
    }
    @Test fun farmSowPricesBigText() {
        seedFarm(stars = io.github.fershibli.megagames.games.farm.Crop.PUMPKIN.stars)
        gameShot("game_farm_sow_big_text", GameId.FARM, settings = Settings(fontScale = Settings.SCALE_MAX, darkMode = true))
        rule.onNodeWithTag("farm-plot-4").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("What shall we sow?").assertExists()
        save("game_farm_sow_big_text")
    }
    @Test fun farmBuildPt() {
        // Four stars: the mill is on the list, faded, with the stars still missing.
        seedFarm(stars = 4, coins = 200)
        gameShot("game_farm_build_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-build").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-build-mill").assertExists()
        save("game_farm_build_pt")
    }
    @Test fun farmBuildBigTextPt() {
        // Three buttons in the second row at the largest text size: the labels must still fit.
        seedFarm(stars = 4, coins = 200)
        gameShot("game_farm_build_big_text_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
    }
    @Test fun farmMillPt() {
        // The mill at work with its sails turning, and a sack ready to collect in its bubble.
        val m = 60_000L
        val now = System.currentTimeMillis()
        val jobs = listOf(
            io.github.fershibli.megagames.games.farm.MillJob("cornmeal", now - 14 * m),
            io.github.fershibli.megagames.games.farm.MillJob("flour", now - 4 * m),
            io.github.fershibli.megagames.games.farm.MillJob("cornmeal", now + 8 * m),
        )
        seedFarm(mill = io.github.fershibli.megagames.games.farm.Mill(jobs), barn = mapOf("egg" to 3, "wheat" to 4, "corn" to 5), wheat = true)
        gameShot("game_farm_mill_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(1_700)
        save("game_farm_mill_pt")
    }
    @Test fun farmMillCardPt() {
        val m = 60_000L
        val now = System.currentTimeMillis()
        val jobs = listOf(io.github.fershibli.megagames.games.farm.MillJob("cornmeal", now - 4 * m))
        seedFarm(mill = io.github.fershibli.megagames.games.farm.Mill(jobs), barn = mapOf("egg" to 3, "wheat" to 1, "corn" to 5))
        gameShot("game_farm_mill_card_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill-card").assertExists()
        save("game_farm_mill_card_pt")
    }
    /** Feeding the animals (backlog item 24): hungry animals ask for their food in a bubble, and a tap says what is missing. */
    @Test fun farmHungryPt() = hungryShot("game_farm_hungry_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmHungryDarkPt() = hungryShot("game_farm_hungry_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    private fun hungryShot(name: String, settings: Settings) {
        seedFarm(full = true, stars = 60, hungry = setOf(0, 1, 4), barn = mapOf("egg" to 3, "carrot" to 2))
        gameShot(name, GameId.FARM, settings = settings)
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-note").assertExists()
        save(name)
    }
    /** A tap on a hungry hen with lettuce in the barn: she eats and says when she eats next. */
    @Test fun farmFedPt() {
        seedFarm(full = true, stars = 60, hungry = setOf(0, 1), barn = mapOf("lettuce" to 3, "corn" to 1))
        gameShot("game_farm_fed_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-note").assertExists()
        save("game_farm_fed_pt")
    }
    /** Trying a mix in the mill: the barn's items as big buttons, two of them chosen. */
    @Test fun farmMixPt() = mixShot("game_farm_mix_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmMixDarkPt() = mixShot("game_farm_mix_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    private fun mixShot(name: String, settings: Settings, grind: Boolean = false) {
        seedFarm(
            stars = 130, mill = io.github.fershibli.megagames.games.farm.Mill(), millLevel = 1, discovered = listOf("cheese"),
            barn = mapOf("egg" to 4, "milk" to 2, "corn" to 3, "wheat" to 2, "carrot" to 2, "flour" to 1),
        )
        gameShot(name, GameId.FARM, settings = settings)
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill-mix").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mix-egg").performClick()
        rule.onNodeWithTag("farm-mix-milk").performClick()
        rule.waitForIdle()
        if (grind) {
            rule.onNodeWithTag("farm-mix-grind").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("farm-mix-result").assertExists()
        }
        save(name)
    }
    /** The right mix: "Discovery! New recipe: Pudding". */
    @Test fun farmDiscoveredPt() = mixShot("game_farm_discovered_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), grind = true)
    /** The mill's card with the feed and a secret recipe found, listed with its ingredients. */
    @Test fun farmRecipesPt() {
        seedFarm(
            stars = 130, mill = io.github.fershibli.megagames.games.farm.Mill(), millLevel = 1, discovered = listOf("cheese"),
            barn = mapOf("egg" to 4, "milk" to 2, "corn" to 3, "wheat" to 2, "carrot" to 2),
        )
        gameShot("game_farm_recipes_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-recipe-cheese").performScrollTo()
        rule.waitForIdle()
        save("game_farm_recipes_pt")
    }
    /** The wood-fired oven next to the mill (backlog item 32), its fire glowing while a pudding bakes and the sails turning for the flour. */
    @Test fun farmOvenPt() = ovenShot("game_farm_oven_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmOvenDarkPt() = ovenShot("game_farm_oven_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    private fun ovenShot(name: String, settings: Settings) {
        val m = 60_000L
        val now = System.currentTimeMillis()
        seedFarm(
            stars = 130, millLevel = 1, upgrades = io.github.fershibli.megagames.games.farm.FarmUpgrades(oven = 1), discovered = listOf("cheese", "pudding"),
            mill = io.github.fershibli.megagames.games.farm.Mill(listOf(io.github.fershibli.megagames.games.farm.MillJob("pudding", now - 6 * m), io.github.fershibli.megagames.games.farm.MillJob("flour", now - 3 * m))),
            barn = mapOf("egg" to 4, "milk" to 2, "corn" to 3, "wheat" to 2),
        )
        gameShot(name, GameId.FARM, settings = settings)
    }
    /** The mill's card before the oven: the pudding found waits for it ("Precisa do forno a lenha"), and the oven is the card's last upgrade. */
    @Test fun farmOvenNeededPt() = ovenCardShot("game_farm_oven_needed_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), oven = false)
    @Test fun farmOvenNeededDarkPt() = ovenCardShot("game_farm_oven_needed_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), oven = false)
    /** With the oven, the pudding's button says "Assar". */
    @Test fun farmOvenBakePt() = ovenCardShot("game_farm_oven_bake_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), oven = true)
    private fun ovenCardShot(name: String, settings: Settings, oven: Boolean) {
        seedFarm(
            stars = 130, coins = 3_400, mill = io.github.fershibli.megagames.games.farm.Mill(), millLevel = 1, discovered = listOf("cheese", "pudding"),
            upgrades = io.github.fershibli.megagames.games.farm.FarmUpgrades(oven = if (oven) 1 else 0),
            barn = mapOf("egg" to 4, "milk" to 2, "corn" to 3, "wheat" to 2, "carrot" to 2),
        )
        gameShot(name, GameId.FARM, settings = settings)
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(if (oven) "farm-recipe-pudding" else "farm-upgrade-oven").performScrollTo()
        rule.waitForIdle()
        save(name)
    }
    /** The automatic feeder in the paddock's back corner, heaped with food, with its pin. */
    @Test fun farmFeederPt() = feederShot("game_farm_feeder_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), card = false)
    @Test fun farmFeederDarkPt() = feederShot("game_farm_feeder_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), card = false)
    /** Its window: how full it is, and the foods of the hen, the cow and the sheep with Take 1, Put 1 and Put all. */
    @Test fun farmFeederCardPt() = feederShot("game_farm_feeder_card_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), card = true)
    @Test fun farmFeederCardDarkPt() = feederShot("game_farm_feeder_card_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), card = true)
    @Test fun farmFeederCard() = feederShot("game_farm_feeder_card", Settings(), card = true)
    private fun feederShot(name: String, settings: Settings, card: Boolean) {
        seedFarm(
            stars = 130, coins = 2_400, upgrades = io.github.fershibli.megagames.games.farm.FarmUpgrades(feeder = 1),
            barn = mapOf("lettuce" to 6, "corn" to 4, "carrot" to 3, "chickenfeed" to 2, "egg" to 3, "milk" to 1),
            feeder = mapOf("lettuce" to 5, "corn" to 3, "cowfeed" to 2),
        )
        gameShot(name, GameId.FARM, settings = settings)
        if (card) {
            rule.onNodeWithTag("farm-feeder").performClick()
            rule.waitForIdle()
            save(name)
        }
    }
    @Test fun farmOrders() {
        seedFarm()
        gameShot("game_farm_orders", GameId.FARM, tab = "orders")
    }

    /** Early mid-game (20 stars, no mill yet): the first crops, hens and the cow are open; the rest is still faded with its stars. */
    @Test fun farmAchievementsPt() {
        seedFarm(full = true, stars = 20)
        gameShot("game_farm_achievements_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), tab = "achievements")
    }
    @Test fun farmAchievementsDark() {
        seedFarm(full = true, stars = 20)
        gameShot("game_farm_achievements_dark", GameId.FARM, settings = Settings(darkMode = true), tab = "achievements")
    }
    @Test fun farmAchievementsHighContrast() {
        seedFarm(full = true, stars = 20)
        gameShot("game_farm_achievements_high_contrast", GameId.FARM, settings = Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST), tab = "achievements")
    }
    @Test fun farmAchievementsBigTextPt() {
        seedFarm(full = true, stars = 4)
        gameShot("game_farm_achievements_big_text_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX), tab = "achievements")
    }

    /** The awards of the mill's upgrades (issue #111), at the end of the list: a mill with two steps has recipes of up to 3 ingredients. */
    private fun millAwardsShot(name: String, settings: Settings) {
        seedFarm(stars = 130, mill = io.github.fershibli.megagames.games.farm.Mill(), millLevel = 2)
        gameShot(name, GameId.FARM, settings = settings, tab = "achievements")
        rule.onNodeWithTag("farm-achievement-mill-recipes-5").performScrollTo()
        rule.waitForIdle()
        save(name)
    }
    @Test fun farmMillAwardsPt() = millAwardsShot("game_farm_mill_awards_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmMillAwardsDarkPt() = millAwardsShot("game_farm_mill_awards_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    @Test fun farmMillAwardsBigTextPt() = millAwardsShot("game_farm_mill_awards_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))

    /** A grown farm: a pin over each building, with a number where something waits (a deliverable order, sacks, fish). */
    private fun pinsShot(name: String, settings: Settings) {
        seedUpgradedFarm(coins = 1_250, upgrades = someUpgrades)
        farmOnClock(settings)
        rule.onNodeWithTag("farm-pin-mill", useUnmergedTree = true).assertExists()
        save(name)
    }
    @Test fun farmPinsPt() = pinsShot("game_farm_pins_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmPinsDarkPt() = pinsShot("game_farm_pins_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    /** At the largest text the labels stack instead of covering each other. */
    @Test fun farmPinsBigTextPt() = pinsShot("game_farm_pins_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))

    /** Drags the farm with one finger by [step], a few times: far enough to reach where it stops. */
    private fun dragFarmFar(step: androidx.compose.ui.geometry.Offset) {
        repeat(6) {
            rule.onNodeWithTag("zoom-board").performTouchInput {
                down(center)
                repeat(8) { moveTo(center + step * ((it + 1) / 8f)) }
                up()
            }
            rule.waitForIdle()
        }
    }

    /**
     * The paddock after buying a hen, a hen, a cow and a cow, dragged into view: every animal stands
     * inside the fence, the third (the first cow) too. With three, the paddock before it grew.
     */
    @Test fun farmPaddockThreePt() = paddockShot("game_farm_paddock_three_pt", listOf("chicken", "chicken", "cow"), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmPaddockFourPt() = paddockShot("game_farm_paddock_four_pt", listOf("chicken", "chicken", "cow", "cow"), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmPaddockFourDarkPt() = paddockShot("game_farm_paddock_four_dark_pt", listOf("chicken", "chicken", "cow", "cow"), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    private fun paddockShot(name: String, animals: List<String>, settings: Settings) {
        seedFarm(stars = 26, coins = 151, animals = animals)
        gameShot(name, GameId.FARM, settings = settings)
        // The paddock is at the front left: drag the farm to the right and up to see it whole.
        if (animals.size > 3) dragFarmFar(androidx.compose.ui.geometry.Offset(300f, -300f))
        save(name)
    }

    /** A farm larger than the screen dragged as far as it goes to its front right: its last tiles come out above the button that brings it back. */
    @Test fun farmDraggedPastTheEdgePt() {
        seedFarm(full = true, stars = 60, animals = listOf("chicken", "chicken", "cow", "cow"))
        gameShot("game_farm_dragged_past_the_edge_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        dragFarmFar(androidx.compose.ui.geometry.Offset(-300f, -300f))
        rule.onNodeWithTag("zoom-home").assertExists()
        save("game_farm_dragged_past_the_edge_pt")
    }

    /** The "Buy" menu: the new bed, an animal and the build list, behind one button of the bar. */
    private fun shopShot(name: String, settings: Settings) {
        seedFarm()
        gameShot(name, GameId.FARM, settings = settings)
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-shop-menu").assertExists()
        save(name)
    }
    @Test fun farmShopPt() = shopShot("game_farm_shop_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmShopDarkPt() = shopShot("game_farm_shop_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))

    /** The orders as a window over the dimmed scene, with the purse in sight and the way back at the bottom. */
    @Test fun farmOrdersPanelPt() {
        seedFarm()
        gameShot("game_farm_orders_panel_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), tab = "orders")
    }
    @Test fun farmOrdersPanelDarkPt() {
        seedFarm()
        gameShot("game_farm_orders_panel_dark_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), tab = "orders")
    }
    /**
     * A farm saved by an older version (no save version) with 8 stars: brought up to date on
     * opening, its cows and sheep (not earned yet under the new stars) come as special orders,
     * in cards of another colour above the usual three.
     */
    @Test fun farmSpecialOrdersPt() {
        seedFarm(full = true, pats = 5, version = 0)
        gameShot("game_farm_special_orders_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), tab = "orders")
    }
    @Test fun farmSpecialOrdersDarkPt() {
        seedFarm(full = true, pats = 5, version = 0)
        gameShot("game_farm_special_orders_dark_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), tab = "orders")
    }
    /**
     * The harder orders (backlog item 28) of a rich farm: a hen with three hearts, what a secret
     * recipe makes and bigger amounts, with one "Another order" charge left and the next one on its way.
     */
    @Test fun farmHarderOrdersPt() {
        seedHarderOrders()
        gameShot("game_farm_harder_orders_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), tab = "orders")
    }
    @Test fun farmHarderOrdersDarkPt() {
        seedHarderOrders()
        gameShot("game_farm_harder_orders_dark_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), tab = "orders")
    }
    /**
     * A delivered order (issue: the next order used to appear in the same card at once): its card
     * shows the "Delivered" stamp for a moment, then slides away while the new order opens its
     * place at the end. [at] is how long after the tap the picture is taken.
     */
    private fun orderDoneShot(name: String, settings: Settings, at: Long) {
        seedOrderToDeliver()
        gameShot(name, GameId.FARM, settings = settings, tab = "orders")
        rule.onNodeWithTag("farm-deliver-1").performScrollTo()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-deliver-1").performClick()
        rule.mainClock.advanceTimeBy(at)
        save(name)
    }
    @Test fun farmOrderDone() = orderDoneShot("game_farm_order_done", Settings(), ORDER_STAMP_AT)
    @Test fun farmOrderDonePt() = orderDoneShot("game_farm_order_done_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), ORDER_STAMP_AT)
    @Test fun farmOrderDoneDarkPt() = orderDoneShot("game_farm_order_done_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), ORDER_STAMP_AT)
    @Test fun farmOrderDoneHighContrast() = orderDoneShot("game_farm_order_done_high_contrast", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST), ORDER_STAMP_AT)
    @Test fun farmOrderDoneColorblindPt() = orderDoneShot("game_farm_order_done_colorblind_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND), ORDER_STAMP_AT)
    /** Half way: the delivered card slides away and fades while the new order opens its place at the end. */
    @Test fun farmOrderSwapPt() = orderDoneShot("game_farm_order_swap_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), ORDER_SWAP_AT)
    /** The order in the middle can go: the barn has its cheese, eggs and tomatoes. */
    private fun seedOrderToDeliver() {
        seedHarderOrders()
        val store = WorldStore(RuntimeEnvironment.getApplication())
        store.flush()
        val world = store.load(io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY, io.github.fershibli.megagames.games.farm.FarmWorld.serializer())!!
        store.save(io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY, io.github.fershibli.megagames.games.farm.FarmWorld.serializer(), world.copy(barn = mapOf("cheese" to 2, "egg" to 6, "tomato" to 7, "milk" to 1)))
        store.flush()
    }
    private fun seedHarderOrders() {
        val now = System.currentTimeMillis()
        val m = 60_000L
        val pens = listOf(
            io.github.fershibli.megagames.games.farm.Pen("chicken", now - 4 * m, adopted = now - 5 * m, pats = 25, fedUntil = now + 3 * 60 * m),
            io.github.fershibli.megagames.games.farm.Pen("chicken", now - 7 * m, adopted = now - 5 * m, pats = 6, fedUntil = now + 3 * 60 * m),
            io.github.fershibli.megagames.games.farm.Pen("cow", now - 12 * m, adopted = now - 5 * m, pats = 12, fedUntil = now + 3 * 60 * m),
        )
        val orders = listOf(
            io.github.fershibli.megagames.games.farm.Order(emptyMap(), io.github.fershibli.megagames.games.farm.FarmOrderBands.animalCoins(io.github.fershibli.megagames.games.farm.Animal.CHICKEN, 1, 3), animal = "chicken", count = 1, hearts = 3),
            io.github.fershibli.megagames.games.farm.Order(mapOf("cheese" to 2, "egg" to 5, "tomato" to 6), 308),
            io.github.fershibli.megagames.games.farm.Order(mapOf("flour" to 3, "milk" to 4), 254),
        )
        val world = io.github.fershibli.megagames.games.farm.FarmWorld(
            coins = 6_400, stars = 140, plots = List(6) { io.github.fershibli.megagames.games.farm.Plot() }, pens = pens,
            barn = mapOf("cheese" to 2, "egg" to 3, "tomato" to 6, "milk" to 1), orders = orders, orderSerial = 40,
            mill = io.github.fershibli.megagames.games.farm.Mill(), version = io.github.fershibli.megagames.games.farm.FarmRules.SAVE_VERSION,
            discovered = listOf("cheese"), skips = 1, skipSince = now - 20 * m,
        )
        WorldStore(RuntimeEnvironment.getApplication()).run {
            save(io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY, io.github.fershibli.megagames.games.farm.FarmWorld.serializer(), world)
            flush()
        }
    }
    @Test fun farmLakePt() {
        // The lake beside the paddock with its net and two fish waiting, and the mill at work.
        seedFarm(stars = 16, mill = workingMill(), lake = lakeWithNet())
        gameShot("game_farm_lake_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(1_700)
        save("game_farm_lake_pt")
    }
    @Test fun farmBuildLakePt() {
        // The lake's stars and the mill built: the lake can be built, the net is still faded.
        seedFarm(stars = io.github.fershibli.megagames.games.farm.Building.LAKE.stars + 2, coins = 260, mill = io.github.fershibli.megagames.games.farm.Mill())
        gameShot("game_farm_build_lake_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-build").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-build-net").assertExists()
        save("game_farm_build_lake_pt")
    }
    @Test fun farmFishingPt() {
        // The line in the water, waiting for a bite.
        fishingShot("game_farm_fishing_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-fishing-line-0").performClick()
        rule.waitForIdle()
        save("game_farm_fishing_pt")
    }
    @Test fun farmFishingBitePt() {
        // A fish bites: the float dips with a bright ring round it, and the scene's frame lights up (a tap pulls).
        fishingShot("game_farm_fishing_bite_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-fishing-line-0").performClick()
        waitForTheBite()
        save("game_farm_fishing_bite_pt")
    }
    @Test fun farmFishCaughtPt() {
        fishingShot("game_farm_fish_caught_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-fishing-line-0").performClick()
        waitForTheBite()
        rule.onNodeWithTag("farm-fishing-line-0").performClick()
        rule.waitForIdle()
        save("game_farm_fish_caught_pt")
    }
    @Test fun farmFishingBigTextPt() {
        // The fishing card at the largest text, in the dark, with the net fishing too.
        fishingShot("game_farm_fishing_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX, darkMode = true))
        save("game_farm_fishing_big_text_pt")
    }

    private val farmClock = object : io.github.fershibli.megagames.games.farm.FarmClock {
        var time = System.currentTimeMillis()
        override fun now() = time
    }

    /** The farm with a lake, on the test clock and a fixed luck, with the fishing card open. */
    private fun fishingShot(name: String, settings: Settings) {
        seedFarm(stars = 16, mill = workingMill(), lake = lakeWithNet().copy(baits = 3, net = farmClock.time - 12 * 60_000L))
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                io.github.fershibli.megagames.games.farm.LocalFarmClock provides farmClock,
                io.github.fershibli.megagames.games.farm.LocalFarmRandom provides kotlin.random.Random(4),
            ) {
                MegaGamesTheme(settings) {
                    Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                        TopBar(stringResource(GameId.FARM.title), {})
                        Box(Modifier.weight(1f)) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("farm-lake").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-lake-fish").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-fishing-card").assertExists()
    }

    /** Moves the farm's clock until a fish bites. */
    private fun waitForTheBite() {
        repeat(40) {
            if (rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("o peixe mordeu", substring = true)).fetchSemanticsNodes().isNotEmpty()) return
            farmClock.time += 500
            rule.mainClock.advanceTimeBy(300)
            rule.waitForIdle()
        }
        rule.onNode(androidx.compose.ui.test.hasContentDescription("o peixe mordeu", substring = true)).assertExists()
    }

    /** A lake with three baits and a net with two fish waiting. */
    private fun lakeWithNet() = io.github.fershibli.megagames.games.farm.Lake(3, System.currentTimeMillis() - 4 * 60_000L, net = System.currentTimeMillis() - 45 * 60_000L)

    /** A mill grinding one thing, with a sack ready and another job waiting. */
    private fun workingMill(): io.github.fershibli.megagames.games.farm.Mill {
        val now = System.currentTimeMillis()
        val m = 60_000L
        return io.github.fershibli.megagames.games.farm.Mill(
            listOf(
                io.github.fershibli.megagames.games.farm.MillJob("cornmeal", now - 14 * m),
                io.github.fershibli.megagames.games.farm.MillJob("flour", now - 4 * m),
            ),
        )
    }

    /** A farm a few days old: beds at every stage, three animals and some things in the barn. */
    private fun seedFarm(
        full: Boolean = false,
        stars: Int = 8,
        coins: Int = 86,
        barn: Map<String, Int> = mapOf("egg" to 3, "carrot" to 2, "milk" to 1),
        mill: io.github.fershibli.megagames.games.farm.Mill? = null,
        wheat: Boolean = false,
        lake: io.github.fershibli.megagames.games.farm.Lake? = null,
        pats: Int = 0,
        version: Int = io.github.fershibli.megagames.games.farm.FarmRules.SAVE_VERSION,
        upgrades: io.github.fershibli.megagames.games.farm.FarmUpgrades = io.github.fershibli.megagames.games.farm.FarmUpgrades(),
        /** The animals (by index) whose meal ran out half an hour ago; the others are fed for hours. */
        hungry: Set<Int> = emptySet(),
        millLevel: Int = 0,
        discovered: List<String> = emptyList(),
        /** The animals, in the order they were bought, in place of the usual ones. */
        animals: List<String>? = null,
        /** What is in the automatic feeder, by item key. */
        feeder: Map<String, Int> = emptyMap(),
    ) {
        val now = System.currentTimeMillis()
        val m = 60_000L
        val first = listOf(
            io.github.fershibli.megagames.games.farm.Plot("tomato", now - 25 * m),
            io.github.fershibli.megagames.games.farm.Plot("carrot", now - 3 * m, now - m),
            io.github.fershibli.megagames.games.farm.Plot("corn", now - 2 * m),
            io.github.fershibli.megagames.games.farm.Plot("strawberry", now - 45 * m),
            if (wheat) io.github.fershibli.megagames.games.farm.Plot("wheat", now - 8 * m) else io.github.fershibli.megagames.games.farm.Plot(),
            if (wheat) io.github.fershibli.megagames.games.farm.Plot("wheat", now - 20 * m) else io.github.fershibli.megagames.games.farm.Plot("lettuce", now - 3 * m),
        )
        val more = listOf(
            io.github.fershibli.megagames.games.farm.Plot("pumpkin", now - 200 * m),
            io.github.fershibli.megagames.games.farm.Plot("lettuce", now - m),
            io.github.fershibli.megagames.games.farm.Plot("tomato", now - 8 * m),
            io.github.fershibli.megagames.games.farm.Plot(),
            io.github.fershibli.megagames.games.farm.Plot("carrot", now - 9 * m),
            io.github.fershibli.megagames.games.farm.Plot("corn", now - 30 * m),
        )
        val pens = animals?.mapIndexed { i, kind -> io.github.fershibli.megagames.games.farm.Pen(kind, now - (5 + 7 * i) * m) } ?: listOf(
            io.github.fershibli.megagames.games.farm.Pen("chicken", now - 22 * m),
            io.github.fershibli.megagames.games.farm.Pen("cow", now - 12 * m),
            io.github.fershibli.megagames.games.farm.Pen("sheep", now - 70 * m),
        ) + if (full) listOf(
            io.github.fershibli.megagames.games.farm.Pen("chicken", now - 3 * m),
            io.github.fershibli.megagames.games.farm.Pen("sheep", now - 10 * m),
            io.github.fershibli.megagames.games.farm.Pen("cow", now - 40 * m),
        ) else emptyList()
        val fond = pens.mapIndexed { i, pen ->
            val fed = if (hungry.isEmpty()) null else if (i in hungry) now - 30 * m else now + 3 * 60 * m
            pen.copy(adopted = now - 5 * m, pats = pats, lastPat = now - 3 * 60 * m, fedUntil = fed)
        }
        val world = io.github.fershibli.megagames.games.farm.FarmRules.fillOrders(
            io.github.fershibli.megagames.games.farm.FarmWorld(
                coins = coins, stars = stars, plots = if (full) first + more else first, pens = fond, barn = barn, orderSerial = 11, mill = mill, lake = lake, version = version,
                upgrades = if (millLevel > 0) upgrades.copy(mill = millLevel) else upgrades, discovered = discovered, feeder = feeder,
            ),
        )
        WorldStore(RuntimeEnvironment.getApplication()).run {
            save(io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY, io.github.fershibli.megagames.games.farm.FarmWorld.serializer(), world)
            flush()
        }
    }
    /** Every upgrade bought up to the look level [tier]: the farm as it looks when all its buildings have grown that far. */
    private fun upgradesAt(tier: Int): io.github.fershibli.megagames.games.farm.FarmUpgrades =
        io.github.fershibli.megagames.games.farm.UpgradeTrack.entries.fold(io.github.fershibli.megagames.games.farm.FarmUpgrades()) { u, t ->
            t.steps.take((0..t.steps.size).first { it * io.github.fershibli.megagames.games.farm.FarmUpgradeValues.TIERS / t.steps.size >= tier }).fold(u) { acc, step -> acc.with(step) }
        }

    /** The buildings grow with the upgrades (item 27): a farm at the first level of every upgrade, and one with everything bought, light and dark. */
    @Test fun farmLookLowPt() {
        seedFarm(full = true, stars = 16, mill = workingMill(), lake = lakeWithNet(), upgrades = upgradesAt(1))
        gameShot("game_farm_look_low_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    }
    @Test fun farmLookLowDarkPt() {
        seedFarm(full = true, stars = 16, mill = workingMill(), lake = lakeWithNet(), upgrades = upgradesAt(1))
        gameShot("game_farm_look_low_dark_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    }
    @Test fun farmLookMaxPt() {
        seedFarm(full = true, stars = 16, mill = workingMill(), lake = lakeWithNet(), upgrades = upgradesAt(io.github.fershibli.megagames.games.farm.FarmUpgradeValues.TIERS))
        gameShot("game_farm_look_max_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    }
    @Test fun farmLookMaxDarkPt() {
        seedFarm(full = true, stars = 16, mill = workingMill(), lake = lakeWithNet(), upgrades = upgradesAt(io.github.fershibli.megagames.games.farm.FarmUpgradeValues.TIERS))
        gameShot("game_farm_look_max_dark_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    }
    @Test fun pinball() = pinballShot("game_pinball", Settings())
    @Test fun pinballPt() = pinballShot("game_pinball_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun pinballDark() = pinballShot("game_pinball_dark", Settings(darkMode = true), launch = false)
    /** A score in the millions with the trophy and the double points: the panel keeps its size. */
    @Test fun pinballHighScorePt() = pinballShot(
        "game_pinball_high_score_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), launch = false,
        restored = io.github.fershibli.megagames.games.pinball.PinballState(Difficulty.EASY, score = 9_876_543, balls = 3, recordToBeat = 9_000_000, multiplier = 2, served = 1),
    )

    /** The fair table with the ball launched and rolling (or waiting on the plunger). */
    private fun pinballShot(name: String, settings: Settings, launch: Boolean = true, restored: io.github.fershibli.megagames.games.pinball.PinballState? = null) {
        val json = restored?.let { io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.pinball.PinballState.serializer(), it) }
        rule.setContent {
            MegaGamesTheme(settings) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.PINBALL.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.PINBALL, GameHost(GameId.PINBALL, Difficulty.EASY, json, null) {}) }
                }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("pinball-serve").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("pinball-serve").performClick()
        rule.waitForIdle()
        if (launch) {
            rule.onNodeWithTag("pinball-launch").performClick()
            rule.mainClock.autoAdvance = false
            rule.mainClock.advanceTimeBy(2_600)
        }
        save(name)
        rule.mainClock.autoAdvance = true
    }

    @Test fun trail() = shot("game_trail") { GameContent(GameId.TRAIL, trailHost()) }
    @Test fun trailPt() = shot("game_trail_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.TRAIL, trailHost(choice = true)) }
    @Test fun trailDark() = shot("game_trail_dark", Settings(darkMode = true)) { GameContent(GameId.TRAIL, trailHost(choice = true)) }
    @Test fun trailHighContrast() = shot("game_trail_high_contrast", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST)) { GameContent(GameId.TRAIL, trailHost()) }

    @Test fun trailComputer() = shot("game_trail_computer") { GameContent(GameId.TRAIL, trailHost(computer = true)) }
    @Test fun trailComputerPt() = shot("game_trail_computer_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.TRAIL, trailHost(computer = true)) }
    @Test fun trailBigTextPt() = shot("game_trail_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX)) { GameContent(GameId.TRAIL, trailHost(choice = true)) }
    /** A short screen with the largest text: the card's words scroll and its pixel scrollbar shows. */
    @org.robolectric.annotation.Config(sdk = [35], qualifiers = "w400dp-h300dp-xhdpi")
    @Test fun trailScrollBigTextPt() = shot("game_trail_scroll_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX)) { GameContent(GameId.TRAIL, trailHost(choice = true)) }
    @Test fun trailComputerBigText() = shot("game_trail_computer_big_text", Settings(fontScale = Settings.SCALE_MAX)) { GameContent(GameId.TRAIL, trailHost(computer = true)) }

    /**
     * Four pawns along the way, with a story (or a crossroads) waiting for you, or the card of the
     * computer's crossroads with the way it chose.
     */
    private fun trailHost(choice: Boolean = false, computer: Boolean = false): GameHost {
        val s = io.github.fershibli.megagames.games.trail.TrailState(
            seats = 4, positions = listOf(if (choice) 12 else 10, if (computer) 12 else 7, 13, 4), hearts = listOf(6, 4, 7, 3), die = 3,
            turn = if (computer) 1 else 0, lastSeat = if (computer) 1 else 0,
            pending = when {
                computer -> io.github.fershibli.megagames.games.trail.Pending(1, choiceStage = 1, stays = false)
                choice -> io.github.fershibli.megagames.games.trail.Pending(0, choiceStage = 1)
                else -> io.github.fershibli.megagames.games.trail.Pending(0, story = io.github.fershibli.megagames.games.trail.Story.FRIEND.ordinal)
            },
        )
        return GameHost(GameId.TRAIL, Difficulty.MEDIUM, io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.trail.TrailState.serializer(), s), null, null, io.github.fershibli.megagames.core.PlaySetup(seats = 4)) {}
    }
    @Test fun journeyCreate() {
        seedJourney(null)
        gameShot("game_journey_create", GameId.JOURNEY)
    }
    @Test fun journeyMap() {
        seedJourney(io.github.fershibli.megagames.games.journey.Journey.start("Rosa", io.github.fershibli.megagames.games.journey.HeroClass.HEALER).copy(cleared = setOf(0, 1, 2), gold = 46))
        gameShot("game_journey_map", GameId.JOURNEY)
    }
    @Test fun journey() {
        seedJourney(journeyBattle())
        gameShot("game_journey", GameId.JOURNEY)
    }
    @Test fun journeyPt() {
        seedJourney(journeyBattle())
        gameShot("game_journey_pt", GameId.JOURNEY, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    }
    @Test fun journeyDark() {
        seedJourney(journeyBattle())
        gameShot("game_journey_dark", GameId.JOURNEY, settings = Settings(darkMode = true))
    }

    @Test fun journeyRiver() {
        val j = io.github.fershibli.megagames.games.journey.Journey
        val forest = io.github.fershibli.megagames.games.journey.Region.FOREST.spots.indices.map { io.github.fershibli.megagames.games.journey.Regions.id(io.github.fershibli.megagames.games.journey.Region.FOREST, it) }.toSet()
        val river = (0..2).map { io.github.fershibli.megagames.games.journey.Regions.id(io.github.fershibli.megagames.games.journey.Region.RIVER, it) }.toSet()
        seedJourney(j.start("Rosa", io.github.fershibli.megagames.games.journey.HeroClass.HEALER).copy(cleared = forest + river, region = io.github.fershibli.megagames.games.journey.Region.RIVER, gold = 210, party = listOf(io.github.fershibli.megagames.games.journey.Friend.BENTO, io.github.fershibli.megagames.games.journey.Friend.LIA)))
        gameShot("game_journey_river", GameId.JOURNEY)
    }
    @Test fun journeyShop() {
        seedJourney(io.github.fershibli.megagames.games.journey.Journey.start("Rosa", io.github.fershibli.megagames.games.journey.HeroClass.KNIGHT).copy(gold = 260, owned = setOf(io.github.fershibli.megagames.games.journey.Gear.IRON_SWORD, io.github.fershibli.megagames.games.journey.Gear.LEATHER), worn = setOf(io.github.fershibli.megagames.games.journey.Gear.IRON_SWORD, io.github.fershibli.megagames.games.journey.Gear.LEATHER)))
        gameShot("game_journey_shop", GameId.JOURNEY, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.onNodeWithTag("journey-shop").performClick()
        rule.waitForIdle()
        save("game_journey_shop")
    }
    @Test fun journeyTavern() {
        seedJourney(io.github.fershibli.megagames.games.journey.Journey.start("Rosa", io.github.fershibli.megagames.games.journey.HeroClass.KNIGHT).copy(party = listOf(JourneyFriend.BENTO, JourneyFriend.IARA, JourneyFriend.ZECA), reserve = listOf(JourneyFriend.LIA, JourneyFriend.TITO, JourneyFriend.DORA)))
        gameShot("game_journey_tavern", GameId.JOURNEY)
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.onNodeWithTag("journey-tavern").performClick()
        rule.waitForIdle()
        save("game_journey_tavern")
    }
    @Test fun journeyStory() {
        seedJourney(io.github.fershibli.megagames.games.journey.Journey.start("Rosa", io.github.fershibli.megagames.games.journey.HeroClass.HEALER), story = true)
        gameShot("game_journey_story", GameId.JOURNEY)
    }
    @Test fun journeyStoryPt() {
        val all = JourneyRegion.entries.flatMap { reg -> reg.spots.indices.map { io.github.fershibli.megagames.games.journey.Regions.id(reg, it) } }.toSet()
        seedJourney(io.github.fershibli.megagames.games.journey.Journey.start("Rosa", io.github.fershibli.megagames.games.journey.HeroClass.HEALER).copy(cleared = all, seen = setOf("prologue")), story = true)
        gameShot("game_journey_story_pt", GameId.JOURNEY, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    }
    @Test fun tutorialJourneyPt() {
        rule.mainClock.autoAdvance = false
        val guide = io.github.fershibli.megagames.ui.components.TutorialGuide()
        rule.setContent {
            MegaGamesTheme(Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    io.github.fershibli.megagames.ui.screens.TutorialScreen(GameId.JOURNEY, io.github.fershibli.megagames.games.journey.journeyTutorial, {}, {}, {}, guide = guide)
                }
            }
        }
        fun until(condition: () -> Boolean) { repeat(300) { if (!condition()) rule.mainClock.advanceTimeBy(100) } }
        fun next() {
            until { rule.onAllNodes(androidx.compose.ui.test.hasText("Próximo") and androidx.compose.ui.test.isEnabled()).fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText("Próximo").performClick()
            rule.mainClock.advanceTimeByFrame()
        }
        fun touch(place: String) {
            until { guide.expected == place }
            val r = guide.rect(place)!!
            rule.onRoot().performTouchInput { click(r.center) }
            rule.mainClock.advanceTimeBy(200)
        }
        // Read the turns, open Magic and pick Spark: the lesson now asks for the first slime.
        next()
        touch("magic")
        next()
        touch("spell:spark")
        next()
        until { guide.expected == "target:foe0" }
        rule.mainClock.advanceTimeBy(1600)
        save("tutorial_journey_pt")
    }
    @Test fun journeyCastle() {
        seedJourney(journeyCastleBattle())
        gameShot("game_journey_castle", GameId.JOURNEY)
    }
    @Test fun journeyCastlePt() {
        seedJourney(journeyCastleBattle())
        gameShot("game_journey_castle_pt", GameId.JOURNEY, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    }

    /** Late in the journey: the healer, Dora, Tito and Iara at the castle tower, with states on the enemies. */
    private fun journeyCastleBattle(): io.github.fershibli.megagames.games.journey.JourneyWorld {
        val j = io.github.fershibli.megagames.games.journey.Journey
        val all = JourneyRegion.entries.flatMap { reg -> reg.spots.indices.map { io.github.fershibli.megagames.games.journey.Regions.id(reg, it) } }.toSet()
        val tower = io.github.fershibli.megagames.games.journey.Regions.id(JourneyRegion.CASTLE, 5)
        var w = j.start("Rosa", io.github.fershibli.megagames.games.journey.HeroClass.HEALER).copy(cleared = all - tower - io.github.fershibli.megagames.games.journey.Regions.id(JourneyRegion.CASTLE, 6), region = JourneyRegion.CASTLE, party = listOf(JourneyFriend.DORA, JourneyFriend.TITO, JourneyFriend.IARA), reserve = listOf(JourneyFriend.BENTO, JourneyFriend.LIA, JourneyFriend.ZECA), known = io.github.fershibli.megagames.games.journey.Foe.entries.toSet())
        w = j.gainXp(w, 2400).copy(levelUps = 0)
        w = j.visit(w, tower)
        var b = w.battle!!
        // Courage for the group, an enemy asleep and one soaked: then it is the hero's turn.
        b = b.copy(fighters = b.fighters.mapIndexed { i, x ->
            when {
                x.ally -> x.copy(effects = mapOf(JourneyStatus.COURAGE to 2))
                x.foe == io.github.fershibli.megagames.games.journey.Foe.DARK_KNIGHT -> x.copy(effects = mapOf(JourneyStatus.SLEEP to 1), hp = x.hp * 2 / 3)
                x.foe == io.github.fershibli.megagames.games.journey.Foe.IMP -> x.copy(effects = mapOf(JourneyStatus.WET to 2))
                else -> x
            }
        })
        val hero = b.fighters.indexOfFirst { it.id == "hero" }
        b = b.copy(queue = listOf(hero) + b.queue.filter { it != hero })
        return w.copy(battle = b)
    }

    /** The knight, Bento and Lia in the thicket, the wolf's weak spot already found, after a hit on it. */
    private fun journeyBattle(): io.github.fershibli.megagames.games.journey.JourneyWorld {
        val j = io.github.fershibli.megagames.games.journey.Journey
        var w = j.start("Rosa", io.github.fershibli.megagames.games.journey.HeroClass.KNIGHT).copy(cleared = setOf(0, 1, 2, 3, 4), known = setOf(io.github.fershibli.megagames.games.journey.Foe.WOLF))
        w = j.gainXp(w, 60).copy(levelUps = 0)
        w = w.copy(party = w.party + io.github.fershibli.megagames.games.journey.Friend.LIA)
        w = j.visit(w, 5)
        var b = w.battle!!
        // Play until it is the hero's turn again after one hit landed.
        var turns = 0
        while (turns < 12 && (b.events.none { it.kind == io.github.fershibli.megagames.games.journey.EventKind.DAMAGE && it.weak } || !b.fighters[b.current].ally)) {
            b = if (b.fighters[b.current].ally) j.act(b, j.bestAction(b, w.known)) else j.enemyTurn(b)
            turns++
        }
        return w.copy(battle = b)
    }

    /** Later in the river: the knight at level 5 with a sword, a chain mail and a charm, and Bento, Lia and Iara. */
    private fun journeySheetWorld(): io.github.fershibli.megagames.games.journey.JourneyWorld {
        val j = io.github.fershibli.megagames.games.journey.Journey
        val forest = JourneyRegion.FOREST.spots.indices.map { io.github.fershibli.megagames.games.journey.Regions.id(JourneyRegion.FOREST, it) }.toSet()
        val river = (0..4).map { io.github.fershibli.megagames.games.journey.Regions.id(JourneyRegion.RIVER, it) }.toSet()
        val gear = setOf(io.github.fershibli.megagames.games.journey.Gear.IRON_SWORD, io.github.fershibli.megagames.games.journey.Gear.CHAIN_MAIL, io.github.fershibli.megagames.games.journey.Gear.MOON_CHARM)
        val w = j.gainXp(j.start("Rosa", io.github.fershibli.megagames.games.journey.HeroClass.KNIGHT), 200).copy(levelUps = 0)
        return w.copy(
            hero = w.hero!!.copy(spells = w.hero!!.spells + io.github.fershibli.megagames.games.journey.Spell.RADIANCE),
            cleared = forest + river, region = JourneyRegion.RIVER, gold = 140, party = listOf(JourneyFriend.BENTO, JourneyFriend.LIA, JourneyFriend.IARA),
            owned = gear, worn = gear,
        )
    }

    /** The character sheet of [member] ("hero" or a friend), opened from the group under the map; scrolled to [scrollTo] if given. */
    /** The sheet of [member]; with [toTheEnd], scrolled down to its last line (Close stays in sight either way). */
    private fun journeySheetShot(name: String, member: String, settings: Settings, toTheEnd: Boolean = false) {
        seedJourney(journeySheetWorld())
        gameShot(name, GameId.JOURNEY, settings = settings)
        rule.onNodeWithTag("journey-member-$member").performClick()
        rule.waitForIdle()
        if (toTheEnd) {
            repeat(6) { rule.onNodeWithTag("journey-sheet-scroll").performTouchInput { swipeUp() } }
            rule.waitForIdle()
        }
        save(name)
    }
    @Test fun journeySheetPt() = journeySheetShot("game_journey_sheet_pt", "hero", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun journeySheetDarkPt() = journeySheetShot("game_journey_sheet_dark_pt", "hero", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), toTheEnd = true)
    @Test fun journeySheetFriendPt() = journeySheetShot("game_journey_sheet_friend_pt", "iara", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun journeySheetAr() = journeySheetShot("game_journey_sheet_ar", "hero", Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC))
    @Test fun journeySheetBigTextPt() = journeySheetShot("game_journey_sheet_big_text_pt", "hero", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
    @Test fun journeySheetHighContrast() = journeySheetShot("game_journey_sheet_high_contrast", "hero", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST), toTheEnd = true)

    /** The shop with the knight's gear on: each piece says how the numbers would change ("Ataque: 15 → 18 ▲"). */
    @Test fun journeyShopChangePt() = journeyShopChangeShot("game_journey_shop_change_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun journeyShopChangeColorblind() = journeyShopChangeShot("game_journey_shop_change_colorblind", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND))
    private fun journeyShopChangeShot(name: String, settings: Settings) {
        seedJourney(journeySheetWorld().copy(gold = 260))
        gameShot(name, GameId.JOURNEY, settings = settings)
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.onNodeWithTag("journey-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-gear-plate").performScrollTo()
        rule.waitForIdle()
        save(name)
    }

    // ---- The classic mode (item 36). ----
    private val journeyPt get() = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)

    /** Classic mode in the river: the knight Helena at level 6 with gear, points spent, two talents, a bag with potions and ethers. */
    private fun journeyClassicWorld(): io.github.fershibli.megagames.games.journey.JourneyWorld {
        val j = io.github.fershibli.megagames.games.journey.Journey
        val w = journeySheetWorld().let { it.copy(hero = it.hero!!.copy(name = "Helena")) }
        val lifted = j.gainXp(w.copy(hero = w.hero!!.copy(level = 5, xp = 0)), j.xpFor(5)).copy(levelUps = 0)
        return lifted.copy(
            mode = io.github.fershibli.megagames.games.journey.JourneyMode.CLASSIC, grown = 6, potions = 5, ethers = 2,
            hero = lifted.hero!!.copy(
                points = io.github.fershibli.megagames.games.journey.Points(hp = 3, atk = 4, def = 1),
                talents = listOf(io.github.fershibli.megagames.games.journey.Talent.KNIGHT_GUARD_1, io.github.fershibli.megagames.games.journey.Talent.KNIGHT_BLADE_1),
            ),
        )
    }

    /** The making of the hero with Classic chosen. */
    @Test fun journeyCreateClassicPt() {
        seedJourney(null)
        gameShot("game_journey_create_classic_pt", GameId.JOURNEY, settings = journeyPt)
        rule.onNodeWithTag("journey-name").performTextReplacement("Helena")
        rule.onNodeWithTag("journey-mode-classic").performScrollTo().performClick()
        rule.onNodeWithTag("journey-start").performScrollTo()
        rule.waitForIdle()
        save("game_journey_create_classic_pt")
    }

    /** The village with the mode row under the enemies' strength, right after the switch to Classic. */
    private fun journeyInnModeShot(name: String, settings: Settings) {
        seedJourney(journeyClassicWorld().copy(mode = io.github.fershibli.megagames.games.journey.JourneyMode.SIMPLE))
        gameShot(name, GameId.JOURNEY, settings = settings)
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-inn-mode-classic").performScrollTo().performClick()
        rule.waitForIdle()
        save(name)
    }
    @Test fun journeyInnModePt() = journeyInnModeShot("game_journey_inn_mode_pt", journeyPt)

    /** The growth card on a new level: one point on attack, one left (the note above Done says it can wait), a talent chosen. */
    private fun journeyGrowShot(name: String, settings: Settings) {
        val w = journeyClassicWorld()
        seedJourney(w.copy(grown = 5))
        gameShot(name, GameId.JOURNEY, settings = settings)
        rule.onNodeWithTag("journey-point-atk").performScrollTo().performClick()
        rule.onNodeWithTag("journey-talent-knight_banner_1").performScrollTo().performClick()
        rule.onNodeWithTag("journey-grow-scroll").performTouchInput { swipeDown() }
        rule.waitForIdle()
        save(name)
    }
    @Test fun journeyGrow() = journeyGrowShot("game_journey_grow", Settings())
    @Test fun journeyGrowPt() = journeyGrowShot("game_journey_grow_pt", journeyPt)
    @Test fun journeyGrowDarkPt() = journeyGrowShot("game_journey_grow_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    @Test fun journeyGrowBigTextPt() = journeyGrowShot("game_journey_grow_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
    @Test fun journeyGrowAr() = journeyGrowShot("game_journey_grow_ar", Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC))

    /** The hero's classic sheet, scrolled to [to] (a tag inside it), or at the top. */
    private fun journeyClassicSheetShot(name: String, settings: Settings, to: String? = null) {
        seedJourney(journeyClassicWorld())
        gameShot(name, GameId.JOURNEY, settings = settings)
        rule.onNodeWithTag("journey-member-hero").performClick()
        rule.waitForIdle()
        if (to != null) {
            rule.onNodeWithTag(to).performScrollTo()
            rule.waitForIdle()
        }
        // The bag is the last section: shown whole, at the end of the sheet.
        if (to == "journey-sheet-bag") {
            repeat(3) { rule.onNodeWithTag("journey-sheet-scroll").performTouchInput { swipeUp() } }
            rule.waitForIdle()
        }
        save(name)
    }
    @Test fun journeyClassicSheet() = journeyClassicSheetShot("game_journey_classic_sheet", Settings(), "journey-sheet-spd")
    @Test fun journeyClassicSheetPt() = journeyClassicSheetShot("game_journey_classic_sheet_pt", journeyPt, "journey-sheet-spd")
    @Test fun journeyClassicSheetBattlePt() = journeyClassicSheetShot("game_journey_classic_sheet_battle_pt", journeyPt, "journey-sheet-branch-knight_guard")
    @Test fun journeyClassicSheetTalentsColorblind() = journeyClassicSheetShot("game_journey_classic_sheet_talents_colorblind", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND), "journey-sheet-branch-knight_banner")
    @Test fun journeyClassicSheetBagDarkPt() = journeyClassicSheetShot("game_journey_classic_sheet_bag_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), "journey-sheet-bag")
    @Test fun journeyClassicSheetHighContrast() = journeyClassicSheetShot("game_journey_classic_sheet_high_contrast", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST), "journey-sheet-branch-knight_guard")
    @Test fun journeyClassicSheetAr() = journeyClassicSheetShot("game_journey_classic_sheet_ar", Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC), "journey-sheet-branch-knight_guard")

    /** The shop in Classic with the bag full: the message asks to use something first. */
    @Test fun journeyBagFullPt() {
        seedJourney(journeyClassicWorld().copy(potions = 8, ethers = 2, gold = 260))
        gameShot("game_journey_bag_full_pt", GameId.JOURNEY, settings = journeyPt)
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.onNodeWithTag("journey-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-buy-potion").performClick()
        rule.waitForIdle()
        save("game_journey_bag_full_pt")
    }

    /** The forest as a map to walk (the advanced mode): the hero on the path, in front of the boars, with the fisher and the herb gatherer near. */
    private fun journeyWalkWorld(x: Int = 9, y: Int = 12): io.github.fershibli.megagames.games.journey.JourneyWorld =
        io.github.fershibli.megagames.games.journey.Journey.start("Helena", io.github.fershibli.megagames.games.journey.HeroClass.KNIGHT, mode = io.github.fershibli.megagames.games.journey.JourneyMode.ADVANCED)
            .copy(cleared = setOf(0, 1, 2), gold = 46, walk = io.github.fershibli.megagames.games.journey.Walk(x, y))

    private fun journeyWalkShot(name: String, settings: Settings, x: Int = 9, y: Int = 12, then: () -> Unit = {}) {
        seedJourney(journeyWalkWorld(x, y))
        gameShot(name, GameId.JOURNEY, settings = settings)
        then()
        rule.waitForIdle()
        save(name)
    }
    @Test fun journeyWalkPt() = journeyWalkShot("game_journey_walk_pt", journeyPt)
    @Test fun journeyWalkDarkPt() = journeyWalkShot("game_journey_walk_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    @Test fun journeyWalkHighContrast() = journeyWalkShot("game_journey_walk_high_contrast", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST))
    @Test fun journeyWalkColorblind() = journeyWalkShot("game_journey_walk_colorblind", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND))
    @Test fun journeyWalkBigTextPt() = journeyWalkShot("game_journey_walk_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
    @Test fun journeyWalkAr() = journeyWalkShot("game_journey_walk_ar", Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC))
    @Test fun journeyWalkLeftPt() = journeyWalkShot("game_journey_walk_left_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, leftHanded = true))

    /** Walking into the boars: the question before the battle. */
    @Test fun journeyWalkFightPt() = journeyWalkShot("game_journey_walk_fight_pt", journeyPt) { rule.onNodeWithTag("journey-walk-up").performClick() }

    /** A word with the young fisher. */
    @Test fun journeyWalkTalkPt() = journeyWalkShot("game_journey_walk_talk_pt", journeyPt, x = 10) { rule.onNodeWithTag("journey-walk-right").performClick() }

    /** The little chest by the stream, just opened. */
    @Test fun journeyWalkChestPt() = journeyWalkShot("game_journey_walk_chest_pt", journeyPt, x = 10, y = 15) { rule.onNodeWithTag("journey-walk-right").performClick() }

    /** "Where am I?": what is near, the way to it and a Go button each. */
    @Test fun journeyWalkWherePt() = journeyWalkShot("game_journey_walk_where_pt", journeyPt) { rule.onNodeWithTag("journey-walk-where").performClick() }
    @Test fun journeyWalkWhereBigTextPt() = journeyWalkShot("game_journey_walk_where_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX)) { rule.onNodeWithTag("journey-walk-where").performClick() }

    /** The making of the hero with Advanced chosen: the three modes, one under the other. */
    @Test fun journeyCreateAdvancedPt() {
        seedJourney(null)
        gameShot("game_journey_create_advanced_pt", GameId.JOURNEY, settings = journeyPt)
        rule.onNodeWithTag("journey-name").performTextReplacement("Helena")
        rule.onNodeWithTag("journey-mode-advanced").performScrollTo().performClick()
        rule.waitForIdle()
        save("game_journey_create_advanced_pt")
    }

    /** Saves the world of a shot; the story is already told unless [story] (so no scene covers the screen). */
    private fun seedJourney(world: io.github.fershibli.megagames.games.journey.JourneyWorld?, story: Boolean = false) {
        val told = if (story || world == null) world else world.copy(seen = io.github.fershibli.megagames.games.journey.Story.ALL.map { it.id }.toSet())
        WorldStore(RuntimeEnvironment.getApplication()).run {
            save(io.github.fershibli.megagames.games.journey.JOURNEY_WORLD_KEY, io.github.fershibli.megagames.games.journey.JourneyWorld.serializer(), told ?: io.github.fershibli.megagames.games.journey.JourneyWorld())
            flush()
        }
    }
    @Test fun parking() = gameShot("game_parking", GameId.PARKING, Difficulty.MEDIUM)
    @Test fun parkingPt() = gameShot("game_parking_pt", GameId.PARKING, Difficulty.EASY, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun parkingDark() = gameShot("game_parking_dark", GameId.PARKING, Difficulty.HARD, Settings(darkMode = true))

    /** "Restart" in a game against the clock (or without one): the question, with a car already moved. */
    private fun restartShot(name: String, settings: Settings, minutes: Int, restart: String) {
        val store = SaveStore(org.robolectric.RuntimeEnvironment.getApplication()).apply { clear() }
        val lot = io.github.fershibli.megagames.games.parking.ParkingState(
            listOf(io.github.fershibli.megagames.games.parking.Vehicle(true, 2, 2), io.github.fershibli.megagames.games.parking.Vehicle(false, 4, 3)), listOf(0, 1), par = 2,
        ).let { io.github.fershibli.megagames.games.parking.Parking.move(it, 1, 2) }
        val saved = io.github.fershibli.megagames.core.SavedGame(GameId.PARKING.key, Difficulty.EASY, io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.parking.ParkingState.serializer(), lot))
        rule.setContent {
            MegaGamesTheme(settings) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    GameScreen(GameId.PARKING, Difficulty.EASY, saved, store, settings, {}, askResume = false, onResumeAnswered = {}, onExit = {}, setup = io.github.fershibli.megagames.core.PlaySetup(minutes = minutes))
                }
            }
        }
        rule.waitUntil(60_000) { rule.onAllNodes(hasText(restart)).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(restart).performClick()
        rule.waitForIdle()
        save(name)
        store.clear()
    }
    @Test fun parkingRestartPt() = restartShot("game_parking_restart_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), 5, "Recomeçar")
    @Test fun parkingRestartDark() = restartShot("game_parking_restart_dark", Settings(darkMode = true), 5, "Restart")
    @Test fun parkingRestartNoClock() = restartShot("game_parking_restart_no_clock", Settings(), 0, "Restart")
    @Test fun battleship() = shot("game_battleship") { GameContent(GameId.BATTLESHIP, battleshipHost()) }
    @Test fun battleshipPt() = shot("game_battleship_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.BATTLESHIP, battleshipHost()) }
    @Test fun battleshipDark() = shot("game_battleship_dark", Settings(darkMode = true)) { GameContent(GameId.BATTLESHIP, battleshipHost()) }
    @Test fun battleshipArrange() = shot("game_battleship_arrange") { GameContent(GameId.BATTLESHIP, battleshipArrangeHost()) }
    @Test fun battleshipArrangePt() = shot("game_battleship_arrange_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.BATTLESHIP, battleshipArrangeHost()) }

    /** Before the first shot against the computer: your fleet, ready to be dragged and turned. */
    private fun battleshipArrangeHost(): GameHost {
        val s = io.github.fershibli.megagames.games.battleship.Battleship.newGame(Difficulty.MEDIUM, kotlin.random.Random(4), together = false)
        return GameHost(GameId.BATTLESHIP, Difficulty.MEDIUM, io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.battleship.BattleshipState.serializer(), s), null, null) {}
    }

    @Test fun battleshipLandingHit() = battleshipLanding("game_battleship_landing_hit", hit = true)
    @Test fun battleshipLandingMiss() = battleshipLanding("game_battleship_landing_miss", hit = false, millis = 480)
    @Test fun battleshipLandingHitDark() = battleshipLanding("game_battleship_landing_hit_dark", hit = true, Settings(darkMode = true))
    @Test fun battleshipLandingMissHighContrast() = battleshipLanding("game_battleship_landing_miss_high_contrast", hit = false, Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST), millis = 480)
    /** After your shot has been seen: the computer's sight closing in on a square of your sea. */
    @Test fun battleshipAim() = battleshipLanding("game_battleship_aim", hit = false, millis = 2_200)

    /**
     * The game of [battleshipHost] a moment ([millis]) after you fire at a square of the other sea:
     * a ship's square ([hit]) for the little flame, or water for the splash.
     */
    private fun battleshipLanding(name: String, hit: Boolean, settings: Settings = Settings(), millis: Long = 380) {
        val s = battleshipState()
        val shipCells = s.fleets[1].flatMap { it.cells }.toSet()
        // A square near the middle of the sea, where the picture is easy to see.
        val cell = (0 until 100).filter { it !in s.shots[0] && (it in shipCells) == hit }.minBy { kotlin.math.abs(it / 10 - 4.5f) + kotlin.math.abs(it % 10 - 4.5f) }
        rule.setContent {
            MegaGamesTheme(settings) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) { GameContent(GameId.BATTLESHIP, battleshipHost()) }
            }
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("battleship-target").performTouchInput { click(io.github.fershibli.megagames.games.battleship.SeaGrid(width.toFloat(), 10).center(cell)) }
        // Frame by frame until the shot is taken, then on to the moment wanted.
        repeat(30) {
            if (rule.onAllNodes(androidx.compose.ui.test.hasText("You:", substring = true)).fetchSemanticsNodes().isEmpty()) {
                rule.waitForIdle()
                rule.mainClock.advanceTimeByFrame()
            }
        }
        repeat((millis / 16).toInt()) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
        save(name)
    }

    /** A game well under way: a few splashes, a hit and a sunk ship on each side. */
    private fun battleshipHost(): GameHost =
        GameHost(GameId.BATTLESHIP, Difficulty.MEDIUM, io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.battleship.BattleshipState.serializer(), battleshipState()), null, null) {}

    private fun battleshipState(): io.github.fershibli.megagames.games.battleship.BattleshipState {
        val r = kotlin.random.Random(4)
        val mine = io.github.fershibli.megagames.games.battleship.Battleship.arrange(10, io.github.fershibli.megagames.games.battleship.Battleship.fleet(Difficulty.MEDIUM), r)
        val theirs = io.github.fershibli.megagames.games.battleship.Battleship.arrange(10, io.github.fershibli.megagames.games.battleship.Battleship.fleet(Difficulty.MEDIUM), r)
        val sunk = theirs.last().cells
        val myShots = listOf(0, 11, 22, 33, 44, 55, 66, 77, 88, 99, 9, 90) + sunk + theirs[0].cells.take(2)
        val theirShots = listOf(5, 15, 25, 35, 45, 54, 63) + mine[1].cells.take(1)
        return io.github.fershibli.megagames.games.battleship.BattleshipState(10, listOf(mine, theirs), listOf(myShots.distinct(), theirShots.distinct()), turn = 0, placing = 2, lastSeat = 1, lastCell = theirShots.last(), lastResult = io.github.fershibli.megagames.games.battleship.Shot.HIT)
    }
    @Test fun cacheta() = CachetaUiTest.screenshotHost().let { host -> shot("game_cacheta") { GameContent(GameId.CACHETA, host) } }
    @Test fun trucoPt() = TrucoUiTest.screenshotHost().let { host -> shot("game_truco_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.TRUCO, host) } }
    @Test fun buracoTriosPt() = BuracoUiTest.trioHost().let { host -> shot("game_buraco_trios_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.BURACO, host) } }
    @Test fun buracoFour() = BuracoUiTest.fourHost().let { host -> shot("game_buraco_four") { GameContent(GameId.BURACO, host) } }
    @Test fun takeTurnsBuracoHandoff() = BuracoUiTest.handoffHost().let { host -> shot("take_turns_buraco_handoff", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.BURACO, host) } }
    @Test fun blocks() = gameShot("game_blocks", GameId.BLOCKS)
    /** Very hard, mid-game: three of the pieces only it deals (big square, diagonal cross, stairs) and a combo next to the score. */
    @Test fun blocksNewPiecesVeryHard() = blocksShot("game_blocks_new_pieces", Difficulty.VERY_HARD, listOf(18, 28, 22))
    /** Hard in Portuguese and dark mode: T, long hook and S pieces, with the combo in the status. */
    @Test fun blocksNewPiecesPtDark() = blocksShot(
        "game_blocks_new_pieces_pt_dark", Difficulty.HARD, listOf(12, 25, 14),
        Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true),
    )

    /** The block puzzle's start page, the only one with a fourth level, on Very hard. */
    @Test fun blocksLevels() = startShot("start_blocks_very_hard", GameId.BLOCKS, GameChoices(difficulty = Difficulty.VERY_HARD))

    private fun blocksShot(name: String, difficulty: Difficulty, shapes: List<Int>, settings: Settings = Settings()) {
        val rows = listOf(
            "..........",
            "..........",
            "...11.....",
            "..2222....",
            "......3...",
            "4.....33..",
            "44....5...",
            "445..5555.",
            "4455.55555",
            "4455555.55",
        )
        // Very hard's board is two rows and columns bigger: the same blocks, with room above and to the right.
        val n = io.github.fershibli.megagames.games.blocks.Blocks.sizeFor(difficulty)
        val padded = List(n - rows.size) { ".".repeat(n) } + rows.map { it.padEnd(n, '.') }
        val board = padded.joinToString("").map { if (it == '.') 0 else it.digitToInt() }
        val tray = shapes.mapIndexed { i, shape -> io.github.fershibli.megagames.games.blocks.BlocksPiece(shape, i % 2, (i * 2 + 1) % io.github.fershibli.megagames.games.blocks.Blocks.COLORS) }
        val state = io.github.fershibli.megagames.games.blocks.BlocksState(
            size = n, difficulty = difficulty, board = board, tray = tray,
            score = 148, lines = 9, seed = 7, dealt = 23, round = 23, combo = 2, recordToBeat = 210,
        )
        val restored = io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.blocks.BlocksState.serializer(), state)
        rule.setContent {
            MegaGamesTheme(settings) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.BLOCKS.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.BLOCKS, GameHost(GameId.BLOCKS, difficulty, restored, null) {}) }
                }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("blocks-board").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        save(name)
    }
    @Test fun pairs() = gameShot("game_pairs", GameId.PAIRS)
    @Test fun pairsColorblindHard() = gameShot("game_pairs_colorblind", GameId.PAIRS, Difficulty.HARD, Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND))
    @Test fun snake() = gameShot("game_snake", GameId.SNAKE, Difficulty.HARD)
    @Test fun pegs() = gameShot("game_pegs", GameId.PEGS)
    @Test fun memoryFruits() = memoryShot("game_memory_fruits", "fruits", Difficulty.HARD)
    @Test fun memoryAnimalsDark() = memoryShot("game_memory_animals_dark", "animals", Difficulty.MEDIUM, Settings(darkMode = true))
    @Test fun memoryCardsColorblind() = memoryShot("game_memory_cards_colorblind", "cards", Difficulty.EASY, Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND))
    @Test fun sequence() = gameShot("game_sequence", GameId.SEQUENCE)

    /** A memory game halfway through: some pairs found and a miss on show. */
    private fun memoryShot(name: String, variant: String, difficulty: Difficulty, settings: Settings = Settings()) {
        val start = io.github.fershibli.megagames.games.memory.Memory.newGame(variant, difficulty, kotlin.random.Random(5))
        val byPair = start.faces.indices.groupBy { start.faces[it] / 2 }.values.toList()
        val found = byPair.take(start.pairs / 2).flatten().toSet()
        val state = start.copy(matched = start.faces.indices.map { it in found }, open = listOf(byPair[start.pairs / 2][0], byPair[start.pairs - 1][0]), moves = start.pairs)
        val saved = io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.memory.MemoryState.serializer(), state)
        shot(name, settings) {
            Column(Modifier.fillMaxSize()) {
                TopBar(stringResource(GameId.MEMORY.title), {})
                Box(Modifier.weight(1f)) { GameContent(GameId.MEMORY, GameHost(GameId.MEMORY, difficulty, saved, null, GameId.MEMORY.variant(variant)) {}) }
            }
        }
    }
    @Test fun nonogram() = gameShot("game_nonogram", GameId.NONOGRAM, Difficulty.MEDIUM)
    @Test fun kakuro() = gameShot("game_kakuro", GameId.KAKURO, Difficulty.MEDIUM)
    @Test fun killerDark() = gameShot("game_killer_dark", GameId.KILLER, settings = Settings(darkMode = true))
    @Test fun spider() = gameShot("game_spider", GameId.SPIDER)
    @Test fun freecell() = gameShot("game_freecell", GameId.FREECELL)
    @Test fun pyramid() = gameShot("game_pyramid", GameId.PYRAMID)
    @Test fun pyramidLeftHandedBig() = gameShot("game_pyramid_left_big", GameId.PYRAMID, settings = Settings(leftHanded = true, pieceScale = 1.4f))
    @Test fun wordSearch() = gameShot("game_wordsearch", GameId.WORDSEARCH, Difficulty.MEDIUM)
    @Test fun wordSearchArabicColorblind() = gameShot("game_wordsearch_ar_colorblind", GameId.WORDSEARCH, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC, colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND))
    @Test fun anagramJapanese() = gameShot("game_anagram_ja", GameId.ANAGRAM, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.JAPANESE))
    @Test fun dayWord() = gameShot("game_dayword", GameId.DAYWORD)
    @Test fun dayWordArabic() = gameShot("game_dayword_ar", GameId.DAYWORD, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC))
    @Test fun go() = gameShot("game_go", GameId.GO)
    @Test fun gomoku() = gameShot("game_gomoku", GameId.GOMOKU)
    @Test fun fourInRow() = gameShot("game_fourinrow", GameId.FOURINROW)
    @Test fun fourInRowColorblindDark() = gameShot("game_fourinrow_colorblind_dark", GameId.FOURINROW, settings = Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND, darkMode = true))
    @Test fun ludo() = gameShot("game_ludo", GameId.LUDO)
    @Test fun morris() = gameShot("game_morris", GameId.MORRIS)
    @Test fun mancala() = gameShot("game_mancala", GameId.MANCALA, settings = Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND, darkMode = true))
    @Test fun takeTurnsChess() = shot("take_turns_chess") {
        // White and Black are both people: after three moves it is Black's turn on the same board.
        val restored = io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.chess.ChessState.serializer(), io.github.fershibli.megagames.games.chess.ChessState(listOf("e2e4", "e7e5", "g1f3")))
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(GameId.CHESS.title), {})
            Box(Modifier.weight(1f)) { GameContent(GameId.CHESS, GameHost(GameId.CHESS, Difficulty.EASY, restored, null, GameId.CHESS.variant("standard"), io.github.fershibli.megagames.core.PlaySetup(together = true)) {}) }
        }
    }
    @Test fun startLudoTogether() = startShot("start_ludo_together", GameId.LUDO, GameChoices(variant = GameId.LUDO.variants.first(), together = true, table = GameId.LUDO.tables[1]), scrollTo = "start-table")
    @Test fun guessWord() = gameShot("game_guessword", GameId.GUESSWORD)
    @Test fun cryptogram() = gameShot("game_cryptogram", GameId.CRYPTOGRAM, Difficulty.MEDIUM)
    @Test fun cryptogramArabic() = gameShot("game_cryptogram_ar", GameId.CRYPTOGRAM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC))
    @Test fun maze() = gameShot("game_maze", GameId.MAZE, Difficulty.MEDIUM)
    @Test fun suecaPt() = TrickCardsUiTest.suecaScreenshotHost().let { host -> shot("game_sueca_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.SUECA, host) } }
    @Test fun biscaPairs() = TrickCardsUiTest.biscaScreenshotHost().let { host -> shot("game_bisca") { GameContent(GameId.BISCA, host) } }
    @Test fun heartsBig() = TrickCardsUiTest.heartsScreenshotHost().let { host -> shot("game_hearts_big", Settings(pieceScale = 1.4f)) { GameContent(GameId.HEARTS, host) } }
    @Test fun escova() = TrickCardsUiTest.escovaScreenshotHost().let { host -> shot("game_escova") { GameContent(GameId.ESCOVA, host) } }

    /** A game opened zoomed in by a bigger piece size, in Portuguese. */
    private val zoomedPt = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, pieceScale = 1.6f)

    /** Runs [shot] as if the hint of [key] had already been shown as often as it ever is. */
    private fun withoutHint(key: String, shot: () -> Unit) {
        val store = io.github.fershibli.megagames.core.ChoiceStore(RuntimeEnvironment.getApplication())
        repeat(io.github.fershibli.megagames.ui.components.ZOOM_HINT_STARTS) { store.countZoomHint(key) }
        shot()
    }

    @Test fun nonogramZoomedPt() = withoutHint("nonogram") { gameShot("game_nonogram_zoomed_pt", GameId.NONOGRAM, Difficulty.MEDIUM, zoomedPt) }
    @Test fun kakuroZoomedPt() = withoutHint("kakuro") { gameShot("game_kakuro_zoomed_pt", GameId.KAKURO, Difficulty.MEDIUM, zoomedPt) }
    @Test fun killerZoomedPt() = withoutHint("killer") { gameShot("game_killer_zoomed_pt", GameId.KILLER, Difficulty.MEDIUM, zoomedPt) }

    /** The hint over a board that opened zoomed in, a moment after it started (the hand halfway along its path). */
    private fun zoomHintShot(name: String, game: GameId, settings: Settings) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MegaGamesTheme(settings) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(game.title), {})
                    Box(Modifier.weight(1f)) { GameContent(game, GameHost(game, Difficulty.MEDIUM, null, null, game.variant(null)) {}) }
                }
            }
        }
        val end = System.currentTimeMillis() + 60_000
        while (rule.onAllNodesWithTag("zoom-hint").fetchSemanticsNodes().isEmpty()) {
            check(System.currentTimeMillis() < end) { "the hint never showed up" }
            rule.mainClock.advanceTimeBy(16)
            Thread.sleep(10)
        }
        rule.mainClock.advanceTimeBy(900)
        rule.waitForIdle()
        save(name)
    }

    @Test fun zoomHintPt() = zoomHintShot("zoom_hint_pt", GameId.NONOGRAM, zoomedPt)
    @Test fun zoomHintDarkPt() = zoomHintShot("zoom_hint_dark_pt", GameId.NONOGRAM, zoomedPt.copy(darkMode = true))

    // Decision 17.6: the symbols fill more of the tile when the piece size is above 100 %.
    @Test fun mahjongHardPt() = gameShot("game_mahjong_hard_pt", GameId.MAHJONG, Difficulty.HARD, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun mahjongBigSymbolsPt() = withoutHint("mahjong") { gameShot("game_mahjong_big_symbols_pt", GameId.MAHJONG, Difficulty.HARD, zoomedPt) }
    @Test fun mahjongBigSymbolsDarkPt() = withoutHint("mahjong") { gameShot("game_mahjong_big_symbols_dark_pt", GameId.MAHJONG, Difficulty.HARD, zoomedPt.copy(darkMode = true)) }
    /** One-hand mode (pinch zoom off): the Nonogram's hand drags one finger over the clue numbers, which stay bright. */
    @Test fun zoomHintOneHandPt() = zoomHintShot("zoom_hint_onehand_pt", GameId.NONOGRAM, zoomedPt.copy(pinchZoom = false))

    /** A game played by taps: one finger moves the board, so the hand has one finger and the text says so. */
    @Test fun zoomHintOneFingerPt() = zoomHintShot("zoom_hint_one_finger_pt", GameId.KAKURO, zoomedPt)

    /** A farm with its upgrades (backlog item 26), every building and some upgrades bought, written straight to the store. */
    private fun seedUpgradedFarm(coins: Int, upgrades: io.github.fershibli.megagames.games.farm.FarmUpgrades, full: Boolean = false) {
        val now = farmClock.time
        val m = 60_000L
        val crops = listOf("pumpkin", "strawberry", "tomato", "corn", "carrot", "wheat", "lettuce")
        val beds = if (full) io.github.fershibli.megagames.games.farm.FarmRules.MAX_PLOTS + 6 else 12
        val plots = List(beds) { i -> io.github.fershibli.megagames.games.farm.Plot(crops[i % crops.size], now - (i * 13 % 120) * m, if (i % 3 == 0) now - m else null) }
        val kinds = listOf("chicken", "cow", "sheep")
        val animals = if (full) 9 else 6
        val pens = List(animals) { i -> io.github.fershibli.megagames.games.farm.Pen(kinds[i % 3], now - (i * 17 % 70) * m, adopted = now - 6 * 24 * 60 * m, pats = 20 + i) }
        val jobs = List(if (full) 4 else 2) { i -> io.github.fershibli.megagames.games.farm.MillJob(if (i % 2 == 0) "cornmeal" else "flour", now - (2 + i) * m) }
        val world = io.github.fershibli.megagames.games.farm.FarmRules.fillOrders(
            io.github.fershibli.megagames.games.farm.FarmWorld(
                coins = coins, stars = io.github.fershibli.megagames.games.farm.Building.NET.stars + 12, plots = plots, pens = pens,
                barn = mapOf("egg" to 6, "corn" to 8, "wheat" to 6), orderSerial = 30,
                mill = io.github.fershibli.megagames.games.farm.Mill(jobs),
                lake = io.github.fershibli.megagames.games.farm.Lake(9, now - 3 * m, net = now - 50 * m),
                version = io.github.fershibli.megagames.games.farm.FarmRules.SAVE_VERSION, upgrades = upgrades,
            ),
        )
        WorldStore(RuntimeEnvironment.getApplication()).run {
            save(io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY, io.github.fershibli.megagames.games.farm.FarmWorld.serializer(), world)
            flush()
        }
    }

    /** The farm on the test clock and a fixed luck. */
    private fun farmOnClock(settings: Settings) {
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                io.github.fershibli.megagames.games.farm.LocalFarmClock provides farmClock,
                io.github.fershibli.megagames.games.farm.LocalFarmRandom provides kotlin.random.Random(4),
            ) {
                MegaGamesTheme(settings) {
                    Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                        TopBar(stringResource(GameId.FARM.title), {})
                        Box(Modifier.weight(1f)) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
                    }
                }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("farm-plot-0").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    /** Some upgrades bought along the way: the soil once, the mill twice, the lake's first step, the pasture once. */
    private val someUpgrades = io.github.fershibli.megagames.games.farm.FarmUpgrades(soil = 1, mill = 2, baitSpeed = 4, baitTin = 2, pasture = 1)

    /** The upgrade list (the button says "Melhorias" once everything is built): what each one does now and next, its price and whether the coins cover it. */
    private fun upgradesShot(name: String, settings: Settings) {
        seedUpgradedFarm(coins = 1_250, upgrades = someUpgrades)
        farmOnClock(settings)
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-build").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-upgrade-soil").assertExists()
        save(name)
    }
    @Test fun farmUpgradesPt() = upgradesShot("game_farm_upgrades_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmUpgradesDarkPt() = upgradesShot("game_farm_upgrades_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    /** At the largest text, everything built: the "Buy" menu now says Melhorias and everything still fits. */
    @Test fun farmUpgradesBigTextPt() {
        seedUpgradedFarm(coins = 1_250, upgrades = someUpgrades)
        farmOnClock(Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-build").assertExists()
        save("game_farm_upgrades_big_text_pt")
    }

    /** The mill's card with its own upgrade at the end, grinding two at once. */
    @Test fun farmMillUpgradePt() {
        seedUpgradedFarm(coins = 1_250, upgrades = someUpgrades.copy(mill = 1))
        farmOnClock(Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-upgrade-mill").performScrollTo()
        rule.waitForIdle()
        save("game_farm_mill_upgrade_pt")
    }

    /**
     * A farm with every upgrade: eighteen beds, nine animals, the mill grinding four at once and fish in the net. It is
     * larger than the screen (backlog item 29): it opens centered, and [scrolled] shows its front left, with
     * the button that brings it back.
     */
    private fun upgradedShot(name: String, settings: Settings, scrolled: Boolean = false) {
        seedUpgradedFarm(
            coins = 4_850, full = true,
            upgrades = io.github.fershibli.megagames.games.farm.FarmUpgrades(mill = 4, soil = 4, beds = 3, pasture = 3, pens = 3, baitSpeed = 25, baitTin = 25, lines = 3, netSpeed = 3, netSize = 1),
        )
        farmOnClock(settings)
        rule.onNodeWithTag("farm-plot-17").assertExists()
        rule.onNodeWithTag("farm-pen-8").assertExists()
        if (scrolled) {
            rule.onNodeWithTag("farm-scene").performTouchInput {
                val from = androidx.compose.ui.geometry.Offset(300f, 500f)
                down(from)
                repeat(10) { moveTo(from + androidx.compose.ui.geometry.Offset(500f, -400f) * ((it + 1) / 10f)) }
                up()
            }
            rule.waitForIdle()
            rule.onNodeWithTag("zoom-home").assertExists()
        }
        save(name)
    }
    @Test fun farmUpgradedPt() = upgradedShot("game_farm_upgraded_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmUpgradedDarkPt() = upgradedShot("game_farm_upgraded_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    @Test fun farmScrolledPt() = upgradedShot("game_farm_scrolled_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), scrolled = true)
    @Test fun farmScrolledAr() = upgradedShot("game_farm_scrolled_ar", Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC), scrolled = true)
    @Test fun farmUpgradedAr() = upgradedShot("game_farm_upgraded_ar", Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC))
    /** The small farm (six beds, three animals) with the mill and the lake behind the house: it fits the screen without scrolling. */
    @Test fun farmSmallPt() {
        seedFarm(stars = 16, mill = workingMill(), lake = lakeWithNet())
        gameShot("game_farm_small_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    }
    @Test fun farmSmallDarkPt() {
        seedFarm(stars = 16, mill = workingMill(), lake = lakeWithNet())
        gameShot("game_farm_small_dark_pt", GameId.FARM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    }

    /** Several rods: each scene is its own button; the second rod waits for a bite. Two side by side, three as one on top and two below, four in a 2 × 2 grid. */
    private fun rodsShot(name: String, settings: Settings, upgrades: io.github.fershibli.megagames.games.farm.FarmUpgrades) {
        seedUpgradedFarm(coins = 400, upgrades = upgrades)
        farmOnClock(settings)
        // The lake's own pin: with the biggest lake, the house's label stands over part of the water.
        rule.onNodeWithTag("farm-pin-lake", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-lake-fish").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-fishing-line-1").performClick()
        rule.waitForIdle()
        save(name)
    }
    private val twoRods = io.github.fershibli.megagames.games.farm.FarmUpgrades(baitSpeed = 8, baitTin = 5, lines = 1)
    private val threeRods = io.github.fershibli.megagames.games.farm.FarmUpgrades(baitSpeed = 17, baitTin = 14, lines = 2)
    private val fourRods = io.github.fershibli.megagames.games.farm.FarmUpgrades(baitSpeed = 23, baitTin = 23, lines = 3)
    @Test fun farmFishingTwoRodsPt() = rodsShot("game_farm_fishing_rods2_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), twoRods)
    @Test fun farmFishingThreeRodsPt() = rodsShot("game_farm_fishing_rods3_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), threeRods)
    @Test fun farmFishingFourRodsPt() = rodsShot("game_farm_fishing_rods_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), fourRods)
    @Test fun farmFishingFourRodsDarkPt() = rodsShot("game_farm_fishing_rods_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), fourRods)

    /** What a tap on the lake opens: Fish (with the baits), the net with its fish, the lake's upgrades and Close. */
    private fun lakeMenuShot(name: String, settings: Settings) {
        seedUpgradedFarm(coins = 1_250, upgrades = someUpgrades)
        farmOnClock(settings)
        rule.onNodeWithTag("farm-lake").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-lake-menu").assertExists()
        save(name)
    }
    @Test fun farmLakeMenuPt() = lakeMenuShot("game_farm_lake_menu_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun farmLakeMenuDarkPt() = lakeMenuShot("game_farm_lake_menu_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))

    /** The lake's upgrades from its menu: the lake's 2nd step (faster bait, more baits and a second rod) and the net's. */
    @Test fun farmLakeUpgradesPt() {
        seedUpgradedFarm(coins = 1_250, upgrades = someUpgrades)
        farmOnClock(Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
        rule.onNodeWithTag("farm-lake").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-lake-upgrades").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-upgrade-lake").assertExists()
        save("game_farm_lake_upgrades_pt")
    }

    /** A lesson in Portuguese at its first "your turn" step ([tryStep], counted from 0), with the ring on the place to touch. */
    private fun lessonShot(name: String, game: GameId, lesson: io.github.fershibli.megagames.core.Tutorial, tryStep: Int) {
        rule.mainClock.autoAdvance = false
        val guide = io.github.fershibli.megagames.ui.components.TutorialGuide()
        rule.setContent {
            MegaGamesTheme(Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    io.github.fershibli.megagames.ui.screens.TutorialScreen(game, lesson, {}, {}, {}, guide = guide)
                }
            }
        }
        fun until(condition: () -> Boolean) { repeat(300) { if (!condition()) rule.mainClock.advanceTimeBy(100) } }
        repeat(tryStep) {
            until { rule.onAllNodes(androidx.compose.ui.test.hasText("Próximo") and androidx.compose.ui.test.isEnabled()).fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText("Próximo").performClick()
            rule.mainClock.advanceTimeByFrame()
        }
        until { guide.expected == lesson.steps[tryStep].target }
        rule.mainClock.advanceTimeBy(1600)
        save(name)
    }
    @Test fun tutorialBuracoPt() = lessonShot("tutorial_buraco_pt", GameId.BURACO, io.github.fershibli.megagames.games.buraco.buracoTutorial, tryStep = 3)
    @Test fun tutorialSudokuPt() = lessonShot("tutorial_sudoku_pt", GameId.SUDOKU, io.github.fershibli.megagames.games.sudoku.sudokuTutorial, tryStep = 4)
    @Test fun tutorialMahjongPt() = lessonShot("tutorial_mahjong_pt", GameId.MAHJONG, io.github.fershibli.megagames.games.mahjong.mahjongTutorial, tryStep = 4)
    @Test fun tutorialCheckersPt() = lessonShot("tutorial_checkers_pt", GameId.CHECKERS, io.github.fershibli.megagames.games.checkers.checkersTutorial, tryStep = 5)
    @Test fun tutorialCrosswordPt() = lessonShot("tutorial_crossword_pt", GameId.CROSSWORD, io.github.fershibli.megagames.games.crossword.crosswordTutorial, tryStep = 3)
    @Test fun tutorialBottlesPt() = lessonShot("tutorial_bottles_pt", GameId.BOTTLES, io.github.fershibli.megagames.games.bottles.bottlesTutorial, tryStep = 4)
    /** The "start over" question at the biggest text size, in German (long words); a long button label scrolls. */
    @Composable
    private fun RestartQuestion() {
        io.github.fershibli.megagames.ui.components.BigDialog(
            title = stringResource(R.string.restart_title),
            message = stringResource(R.string.restart_message_timed),
            onDismiss = {},
            buttons = listOf(
                stringResource(R.string.restart_positions_time) to {},
                stringResource(R.string.restart_positions) to {},
                stringResource(R.string.back) to {},
            ),
            primaryIndex = 1,
        )
    }
    @Test fun dialogBigText() = shot("dialog_big_text", Settings(language = io.github.fershibli.megagames.core.AppLanguage.GERMAN, fontScale = Settings.SCALE_MAX)) { RestartQuestion() }
    @Test fun dialogBigTextDark() = shot("dialog_big_text_dark", Settings(language = io.github.fershibli.megagames.core.AppLanguage.GERMAN, fontScale = Settings.SCALE_MAX, darkMode = true)) { RestartQuestion() }
    @Test fun dialogNormalText() = shot("dialog_normal_text", Settings(language = io.github.fershibli.megagames.core.AppLanguage.GERMAN)) { RestartQuestion() }
    @Test fun buracoScores() = shot("game_buraco_scores") { GameContent(GameId.BURACO, BuracoUiTest.scoringHost()) }
    @Test fun buracoScoresPt() = shot("game_buraco_scores_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
        GameContent(GameId.BURACO, BuracoUiTest.scoringHost())
    }
    @Test fun buracoFullTablePt() = BuracoUiTest.tableHost(6, 3).let { host ->
        shot("game_buraco_full_table_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.BURACO, host) }
    }
    @Test fun buracoFourAlonePt() = BuracoUiTest.tableHost(4, 4).let { host ->
        shot("game_buraco_four_alone_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.BURACO, host) }
    }
    @Test fun bottles() = gameShot("game_bottles", GameId.BOTTLES, Difficulty.MEDIUM)
    @Test fun bottlesPt() = gameShot("game_bottles_pt", GameId.BOTTLES, Difficulty.EASY, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun bottlesDark() = gameShot("game_bottles_dark", GameId.BOTTLES, Difficulty.HARD, Settings(darkMode = true))
    @Test fun bottlesColorblind() = gameShot("game_bottles_colorblind", GameId.BOTTLES, Difficulty.EASY, Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND))
    @Test fun bottlesHighContrast() = gameShot("game_bottles_high_contrast", GameId.BOTTLES, Difficulty.MEDIUM, Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST))

    /** A pour caught halfway, in Portuguese: the bottle tipped over the other one, the liquid running. */
    @Test fun bottlesPouringPt() = pourShot("game_bottles_pouring_pt", 0.55f)
    @Test fun bottlesTippingPt() = pourShot("game_bottles_tipping_pt", 0.36f)

    /** The three sizes of bottle: small (above), medium and the tall tubes with their sponge. */
    @Test fun bottlesMediumPt() = gameShot("game_bottles_medium_pt", GameId.BOTTLES, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), variant = "medium")
    @Test fun bottlesLargePt() = gameShot("game_bottles_large_pt", GameId.BOTTLES, Difficulty.MEDIUM, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), variant = "large")
    @Test fun bottlesLargeDark() = gameShot("game_bottles_large_dark", GameId.BOTTLES, Difficulty.HARD, Settings(darkMode = true), variant = "large")
    @Test fun bottlesLargeColorblind() = gameShot("game_bottles_large_colorblind", GameId.BOTTLES, Difficulty.EASY, Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND), variant = "large")

    /** The sponge caught drinking from one tube, then squeezed over the other, in Portuguese. */
    @Test fun bottlesSpongeDrinkingPt() = spongeShot("game_bottles_sponge_drinking_pt", 0.3f)
    @Test fun bottlesSpongeSqueezingPt() = spongeShot("game_bottles_sponge_squeezing_pt", 0.62f)

    /** No pour left, in Portuguese: Undo offered with how many are left (Medium), then none left (Hard). */
    @Test fun bottlesNoMovesPt() = noMovesShot("game_bottles_no_moves_pt", Difficulty.MEDIUM, 0, "Você ainda pode desfazer")
    @Test fun bottlesNoUndoPt() = noMovesShot("game_bottles_no_undo_pt", Difficulty.HARD, 2, "não pode mais desfazer")
    // The dexterity group (Snake and Pinball) at the top of the home screen.
    private val dexterityFirst = io.github.fershibli.megagames.ui.screens.HomeOrder.Default.let { d ->
        d.copy(categories = listOf(io.github.fershibli.megagames.core.GameCategory.CALM_ACTION) + d.categories.filter { it != io.github.fershibli.megagames.core.GameCategory.CALM_ACTION })
    }
    @Test fun homeDexterity() = shot("home_dexterity") { HomeScreen({}, {}, order = dexterityFirst) }
    @Test fun homeDexterityPt() = shot("home_dexterity_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { HomeScreen({}, {}, order = dexterityFirst) }

    // One plain picture (English, light, with the title bar) for the games that only had one in another language,
    // theme or size, so the README can show every game the same way.
    private fun hostShot(name: String, game: GameId, host: GameHost) = shot(name) {
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(game.title), {})
            Box(Modifier.weight(1f)) { GameContent(game, host) }
        }
    }
    @Test fun truco() = hostShot("game_truco", GameId.TRUCO, TrucoUiTest.screenshotHost())
    @Test fun sueca() = hostShot("game_sueca", GameId.SUECA, TrickCardsUiTest.suecaScreenshotHost())
    @Test fun hearts() = hostShot("game_hearts", GameId.HEARTS, TrickCardsUiTest.heartsScreenshotHost())
    @Test fun janggi() = gameShot("game_janggi", GameId.JANGGI)
    @Test fun shogi() = gameShot("game_shogi", GameId.SHOGI)
    @Test fun killer() = gameShot("game_killer", GameId.KILLER)
    @Test fun anagram() = gameShot("game_anagram", GameId.ANAGRAM, Difficulty.MEDIUM)
    @Test fun lights() = gameShot("game_lights", GameId.LIGHTS, Difficulty.MEDIUM)
    @Test fun boxes() = gameShot("game_boxes", GameId.BOXES, Difficulty.MEDIUM)
    @Test fun merge() = gameShot("game_merge", GameId.MERGE)
    @Test fun tangram() = gameShot("game_tangram", GameId.TANGRAM)
    @Test fun mancalaPlain() = gameShot("game_mancala_plain", GameId.MANCALA)

    private fun noMovesShot(name: String, difficulty: Difficulty, undos: Int, waitText: String) {
        val store = SaveStore(org.robolectric.RuntimeEnvironment.getApplication()).apply { clear() }
        // Blue was just poured into the last empty bottle: nothing goes anywhere now.
        val s = io.github.fershibli.megagames.games.bottles.BottlesState(
            4,
            start = listOf(listOf(0, 4, 2, 3), listOf(2, 4, 1, 4), emptyList(), listOf(1, 0, 1, 3), listOf(2, 3, 0, 3), listOf(4, 0, 1, 2)),
            bottles = listOf(listOf(0, 4, 2, 3), listOf(2, 4, 1, 4), listOf(2), listOf(1, 0, 1, 3), listOf(2, 3, 0, 3), listOf(4, 0, 1)),
            moves = 1,
            history = listOf(io.github.fershibli.megagames.games.bottles.Bottles.encode(io.github.fershibli.megagames.games.bottles.Pour(5, 2, 2, 1))),
            undos = undos,
        ).let { it.copy(par = io.github.fershibli.megagames.games.bottles.Bottles.estimateMoves(it.start, it.capacity)) }
        val saved = io.github.fershibli.megagames.core.SavedGame(GameId.BOTTLES.key, difficulty, io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.bottles.BottlesState.serializer(), s))
        val settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)
        rule.setContent {
            MegaGamesTheme(settings) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    GameScreen(GameId.BOTTLES, difficulty, saved, store, settings, {}, askResume = false, onResumeAnswered = {}, onExit = {}, onNewOptions = {})
                }
            }
        }
        rule.waitUntil(60_000) { rule.onAllNodes(hasText(waitText, substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        save(name)
        store.clear()
    }

    private fun spongeShot(name: String, at: Float) {
        rule.mainClock.autoAdvance = false
        val large = io.github.fershibli.megagames.games.bottles.Bottles.LARGE
        val s = io.github.fershibli.megagames.games.bottles.BottlesState(
            8,
            listOf(
                listOf(0, 3, 1, 1, 0, 2, 2, 2), listOf(3, 0, 1, 2, 3, 0, 1, 1), listOf(2, 1, 3, 0, 0, 3, 3, 2),
                listOf(1, 2, 0, 3), listOf(1, 0, 3, 2), emptyList(),
            ),
            size = large,
        ).let { it.copy(par = io.github.fershibli.megagames.games.bottles.Bottles.estimateMoves(it.start, it.capacity)) }
        val host = GameHost(GameId.BOTTLES, Difficulty.EASY, io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.bottles.BottlesState.serializer(), s), null, GameId.BOTTLES.variant("large")) {}
        rule.setContent {
            MegaGamesTheme(Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.BOTTLES.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.BOTTLES, host) }
                }
            }
        }
        repeat(100) { if (rule.onAllNodes(androidx.compose.ui.test.hasTestTag("bottles-board")).fetchSemanticsNodes().isEmpty()) rule.mainClock.advanceTimeBy(100) }
        val board = rule.onNodeWithTag("bottles-board")
        fun tap(i: Int) = board.performTouchInput {
            click(io.github.fershibli.megagames.games.bottles.BottlesPainter().view(6, 8, width.toFloat(), height.toFloat(), large).area(i).center)
        }
        tap(0)
        rule.mainClock.advanceTimeBy(600)
        tap(5)
        // The three doses on top go into the empty tube.
        rule.mainClock.advanceTimeBy((io.github.fershibli.megagames.games.bottles.pourMillis(large, 3) * at).toLong())
        save(name)
    }

    private fun pourShot(name: String, at: Float) {
        rule.mainClock.autoAdvance = false
        val s = io.github.fershibli.megagames.games.bottles.BottlesState(
            4, listOf(listOf(0, 3, 1, 1), listOf(0, 3, 0, 1), listOf(1, 3, 3, 0), listOf(1), emptyList()),
        ).let { it.copy(par = io.github.fershibli.megagames.games.bottles.Bottles.estimateMoves(it.start, it.capacity)) }
        val host = GameHost(GameId.BOTTLES, Difficulty.EASY, io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.bottles.BottlesState.serializer(), s), null) {}
        rule.setContent {
            MegaGamesTheme(Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.BOTTLES.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.BOTTLES, host) }
                }
            }
        }
        repeat(100) { if (rule.onAllNodes(androidx.compose.ui.test.hasTestTag("bottles-board")).fetchSemanticsNodes().isEmpty()) rule.mainClock.advanceTimeBy(100) }
        val board = rule.onNodeWithTag("bottles-board")
        fun tap(i: Int) = board.performTouchInput {
            click(io.github.fershibli.megagames.games.bottles.BottlesPainter().view(5, 4, width.toFloat(), height.toFloat()).area(i).center)
        }
        tap(0)
        rule.mainClock.advanceTimeBy(400)
        tap(3)
        // The pour of two doses.
        rule.mainClock.advanceTimeBy((io.github.fershibli.megagames.games.bottles.pourMillis(io.github.fershibli.megagames.games.bottles.Bottles.SMALL, 2) * at).toLong())
        save(name)
    }

    /** A lived-in aquarium: every fish, most decorations and a few green spots on the glass. */
    private fun seedAquarium() {
        val aq = io.github.fershibli.megagames.games.aquarium.AquariumRules
        val now = System.currentTimeMillis()
        var w = aq.start(now).copy(pearls = 500)
        for (kind in io.github.fershibli.megagames.games.aquarium.FishKind.entries) w = aq.buy(w, kind)
        for (d in listOf(io.github.fershibli.megagames.games.aquarium.Decoration.ROCKS, io.github.fershibli.megagames.games.aquarium.Decoration.SHELL, io.github.fershibli.megagames.games.aquarium.Decoration.CHEST, io.github.fershibli.megagames.games.aquarium.Decoration.CASTLE)) w = aq.buy(w, d)
        w = aq.feed(w, now).copy(pearls = 23, cleanAt = now - 18 * 3_600_000L)
        WorldStore(RuntimeEnvironment.getApplication()).run {
            save(io.github.fershibli.megagames.games.aquarium.AQUARIUM_WORLD_KEY, io.github.fershibli.megagames.games.aquarium.AquariumWorld.serializer(), w)
            flush()
        }
    }
    @Test fun aquarium() {
        seedAquarium()
        gameShot("game_aquarium", GameId.AQUARIUM)
    }
    @Test fun aquariumDark() {
        seedAquarium()
        gameShot("game_aquarium_dark", GameId.AQUARIUM, settings = Settings(darkMode = true))
    }
    @Test fun aquariumBigTextPt() {
        seedAquarium()
        gameShot("game_aquarium_big_text_pt", GameId.AQUARIUM, settings = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
    }
    /** The shop of decorations: prices in pearls for what is not bought yet, and what is shown. */
    @Test fun aquariumDecoratePt() {
        seedAquarium()
        val pt = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)
        rule.setContent {
            MegaGamesTheme(pt) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.AQUARIUM.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.AQUARIUM, GameHost(GameId.AQUARIUM, Difficulty.EASY, null, null) {}) }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("aquarium-decorate").performClick()
        rule.waitForIdle()
        save("game_aquarium_decorate_pt")
    }

    // Crossing roads: the lesson's crossing (a road, two rivers, two more roads), at a moment of play.
    @Test fun crossing() = crossingShot("game_crossing", Settings(), "bunny", 5, listOf("up"), 700)
    @Test fun crossingPt() = crossingShot("game_crossing_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), "chick", 2, listOf("up"), 900)
    @Test fun crossingDark() = crossingShot("game_crossing_dark", Settings(darkMode = true), "turtle", 2, listOf("up"), 600)
    @Test fun crossingHighContrast() = crossingShot("game_crossing_high_contrast", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST), "hedgehog", 5, listOf("up"), 700)
    @Test fun crossingColorblind() = crossingShot("game_crossing_colorblind", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND), "bunny", 2, listOf("up"), 700)
    @Test fun crossingBigTextPt() = crossingShot("game_crossing_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX), "chick", 5, listOf("up"), 700)
    @Test fun crossingFrightPt() = crossingShot("game_crossing_fright_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), "bunny", 0, listOf("up", "right", "right", "right"), 420)
    @Test fun crossingSplashPt() = crossingShot("game_crossing_splash_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), "hedgehog", 2, listOf("up", "left", "left"), 480)
    @Test fun crossingHomePt() = crossingShot("game_crossing_home_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), "turtle", 8, listOf("up"), 600)
    @Test fun crossingReady() = gameShot("game_crossing_ready", GameId.CROSSING, Difficulty.EASY, variant = "chick")
    @Test fun tutorialCrossingPt() = lessonShot("tutorial_crossing_pt", GameId.CROSSING, io.github.fershibli.megagames.games.crossing.crossingTutorial, tryStep = 4)

    /** The lesson's crossing in a game, the animal on the grass of [safeRow], after the [hops] and [millis] of play. */
    private fun crossingShot(name: String, settings: Settings, animal: String, safeRow: Int, hops: List<String>, millis: Long) {
        val start = io.github.fershibli.megagames.games.crossing.Crossing.newGame(Difficulty.EASY, 1)
            .copy(lesson = true, safeRow = safeRow, crossed = 2, crossing = 2, hearts = 4, recordToBeat = 5)
        val json = io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.crossing.CrossingState.serializer(), start)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MegaGamesTheme(settings) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.CROSSING.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.CROSSING, GameHost(GameId.CROSSING, Difficulty.EASY, json, null, GameId.CROSSING.variant(animal)) {}) }
                }
            }
        }
        repeat(100) { if (rule.onAllNodes(androidx.compose.ui.test.hasTestTag("crossing-board")).fetchSemanticsNodes().isEmpty()) rule.mainClock.advanceTimeBy(100) }
        for (hop in hops) {
            rule.onNodeWithTag("crossing-$hop").performClick()
            rule.mainClock.advanceTimeByFrame()
        }
        rule.mainClock.advanceTimeBy(millis)
        save(name)
        rule.mainClock.autoAdvance = true
    }
    /** Solitaire: the style of play (turn 1 or 3 cards) sits with the level, which now says how winnable the deal is. */
    private fun solitaireStartShot(name: String, settings: Settings) =
        startShot(name, GameId.SOLITAIRE, GameChoices(variant = GameId.SOLITAIRE.variants.first()), settings)
    @Test fun startSolitairePt() = solitaireStartShot("start_solitaire_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun startSolitaireDarkPt() = solitaireStartShot("start_solitaire_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    @Test fun startSolitaireBigTextPt() = solitaireStartShot("start_solitaire_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
    @Test fun startSolitaireEnglish() = solitaireStartShot("start_solitaire", Settings())
    /** An Easy deal turning three cards. */
    @Test fun solitaireDraw3EasyPt() = gameShot("game_solitaire_draw3_easy_pt", GameId.SOLITAIRE, Difficulty.EASY, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), variant = "draw3")
    /** A Hard pyramid (one pass through the deck), now always a deal that can be cleared with that one pass. */
    @Test fun pyramidHardPt() = gameShot("game_pyramid_hard_pt", GameId.PYRAMID, Difficulty.HARD, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun pyramidHardDarkPt() = gameShot("game_pyramid_hard_dark_pt", GameId.PYRAMID, Difficulty.HARD, Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true))
    // Water rings: a Medium tank with two rings on a peg, while a pump is held (or a moment after it is let go).
    private fun waterRingsShot(name: String, settings: Settings, difficulty: Difficulty = Difficulty.MEDIUM, placed: Int = 2, hold: Long = 1_300, after: Long = 0, side: String = "left", variant: String? = null, tilt: Float? = null, settle: Long = 0) {
        // The phone turned by [tilt] (radians, right side down) in the [variant] mode, for [settle] ms before the picture.
        io.github.fershibli.megagames.games.waterrings.WaterRingsTiltOverride.angle = tilt
        try { waterRingsShotTaken(name, settings, difficulty, placed, hold, after, side, variant, settle) } finally {
            io.github.fershibli.megagames.games.waterrings.WaterRingsTiltOverride.angle = null
        }
    }

    private fun waterRingsShotTaken(name: String, settings: Settings, difficulty: Difficulty, placed: Int, hold: Long, after: Long, side: String, variant: String?, settle: Long) {
        val wr = io.github.fershibli.megagames.games.waterrings.WaterRings
        val fresh = wr.newGame(difficulty, 7L)
        // Rings already home, from the left peg on, and an earlier best game to beat once the tank has started.
        val state = fresh.copy(onPeg = fresh.onPeg.mapIndexed { i, _ -> if (i < placed) i / 2 else -1 }, pumps = if (hold > 0) 14 else 0)
            .let { if (hold > 0) it.copy(bestPoints = it.maxPoints - 3, bestPumps = 31) else it }
        val json = io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.waterrings.WaterRingsState.serializer(), state)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MegaGamesTheme(settings) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.WATER_RINGS.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.WATER_RINGS, GameHost(GameId.WATER_RINGS, difficulty, json, null, GameId.WATER_RINGS.variant(variant)) {}) }
                }
            }
        }
        repeat(100) { if (rule.onAllNodesWithTag("waterrings-left").fetchSemanticsNodes().isEmpty()) rule.mainClock.advanceTimeBy(100) }
        if (settle > 0) {
            rule.onNodeWithTag("waterrings-go").performClick()
            rule.waitForIdle()
            rule.mainClock.advanceTimeBy(settle)
            rule.waitForIdle()
        }
        if (hold > 0) {
            // The picture is taken while the pump is still held: the jet, its bubbles and rings on their way up.
            rule.onNodeWithTag("waterrings-$side").performTouchInput { down(center) }
            rule.waitForIdle()
            rule.mainClock.advanceTimeBy(hold)
            rule.waitForIdle()
            if (after > 0) {
                rule.onNodeWithTag("waterrings-$side").performTouchInput { up() }
                rule.mainClock.advanceTimeBy(after)
            }
            save(name)
            if (after == 0L) rule.onNodeWithTag("waterrings-$side").performTouchInput { up() }
        } else {
            rule.mainClock.advanceTimeBy(300)
            save(name)
        }
    }
    @Test fun waterRings() = waterRingsShot("game_waterrings", Settings())
    @Test fun waterRingsPt() = waterRingsShot("game_waterrings_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), hold = 1_800, after = 1_500)
    @Test fun waterRingsDark() = waterRingsShot("game_waterrings_dark", Settings(darkMode = true), side = "right")
    @Test fun waterRingsHighContrast() = waterRingsShot("game_waterrings_high_contrast", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST))
    @Test fun waterRingsColorblind() = waterRingsShot("game_waterrings_colorblind", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND), side = "right")
    @Test fun waterRingsBigTextPt() = waterRingsShot("game_waterrings_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX))
    @Test fun waterRingsHardPt() = waterRingsShot("game_waterrings_hard_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), Difficulty.HARD, placed = 5, side = "right")
    @Test fun waterRingsReadyPt() = waterRingsShot("game_waterrings_ready_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), Difficulty.EASY, placed = 0, hold = 0)
    @Test fun waterRingsTiltTotalPt() = waterRingsShot("game_waterrings_tilt_total_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), placed = 3, side = "right", variant = "tilt_total", tilt = 2.5f, settle = 9_000)
    @Test fun waterRingsTiltSwingPt() = waterRingsShot("game_waterrings_tilt_swing_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), placed = 2, variant = "tilt_limited", tilt = 0.7f, settle = 150, hold = 0)
    @Test fun waterRingsTiltLimited() = waterRingsShot("game_waterrings_tilt_limited", Settings(), placed = 2, variant = "tilt_limited", tilt = 0.9f, settle = 9_000)
    @Test fun waterRingsStartPt() = startShot("start_waterrings_pt", GameId.WATER_RINGS, GameChoices(variant = GameId.WATER_RINGS.variant("tilt_partial")), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun tutorialWaterRingsPt() = lessonShot("tutorial_waterrings_pt", GameId.WATER_RINGS, io.github.fershibli.megagames.games.waterrings.waterRingsTutorial, tryStep = 2)

    // Platforms: a stage of the game (or the lesson's, with its pond and flag), the cat walking with the right arm held.
    private fun platformsShot(
        name: String, settings: Settings, difficulty: Difficulty = Difficulty.MEDIUM, lesson: Boolean = false, stage: Int = 4,
        flag: Int = 0, walk: Long = 1_200, jumpAt: Long = -1, after: Long = 0,
        // The flag to stand at, chosen from the stage (its column), instead of [flag]; and the cats already found.
        pickFlag: ((io.github.fershibli.megagames.games.platforms.Stage) -> Int)? = null,
        cats: io.github.fershibli.megagames.games.platforms.PlatformsCats? = null,
    ) {
        val pf = io.github.fershibli.megagames.games.platforms.Platforms
        if (cats != null) WorldStore(RuntimeEnvironment.getApplication()).run {
            save("platforms_cats", io.github.fershibli.megagames.games.platforms.PlatformsCats.serializer(), cats)
            flush()
        }
        val fresh = pf.newGame(difficulty, 5L).copy(lesson = lesson, stage = if (lesson) 0 else stage, cleared = if (lesson) 2 else stage, recordToBeat = 6, hearts = pf.heartsFor(difficulty) - 1)
        // [flag] is which flag of the stage the cat stands at (-1: the start); in the lesson, any flag is its only one.
        val checkpoint = when {
            pickFlag != null -> pickFlag(pf.stageOf(fresh))
            flag < 0 -> 0
            lesson -> pf.LESSON_FLAG
            else -> pf.stageOf(fresh).flags.getOrElse(flag) { 0 }
        }
        val state = fresh.copy(checkpoint = checkpoint)
        val json = io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.platforms.PlatformsState.serializer(), state)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MegaGamesTheme(settings) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.PLATFORMS.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.PLATFORMS, GameHost(GameId.PLATFORMS, difficulty, json, null) {}) }
                }
            }
        }
        repeat(100) { if (rule.onAllNodesWithTag("platforms-board").fetchSemanticsNodes().isEmpty()) rule.mainClock.advanceTimeBy(100) }
        rule.waitForIdle()
        if (walk <= 0) {
            rule.mainClock.advanceTimeBy(300)
            save(name)
            return
        }
        // The picture is taken while the right arm is still held, so it shows pressed into the plastic.
        rule.onNodeWithTag("platforms-right").performTouchInput { down(center) }
        rule.waitForIdle()
        if (jumpAt >= 0) {
            rule.mainClock.advanceTimeBy(jumpAt)
            rule.waitForIdle()
            rule.onNodeWithTag("platforms-jump").performTouchInput { down(1, center) }
            rule.waitForIdle()
            rule.mainClock.advanceTimeBy(walk)
            rule.waitForIdle()
            save(name)
            rule.onNodeWithTag("platforms-jump").performTouchInput { up(1) }
        } else {
            rule.mainClock.advanceTimeBy(walk)
            rule.waitForIdle()
            if (after > 0) {
                rule.onNodeWithTag("platforms-right").performTouchInput { up() }
                rule.mainClock.advanceTimeBy(after)
                rule.waitForIdle()
            }
            save(name)
        }
        if (after == 0L) rule.onNodeWithTag("platforms-right").performTouchInput { up() }
    }
    @Test fun platforms() = platformsShot("game_platforms", Settings())
    @Test fun platformsJumpPt() = platformsShot("game_platforms_jump_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), Difficulty.EASY, lesson = true, flag = -1, walk = 480, jumpAt = 2_200)
    @Test fun platformsPt() = platformsShot("game_platforms_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), stage = 7, flag = 1, walk = 1_800)
    @Test fun platformsDark() = platformsShot("game_platforms_dark", Settings(darkMode = true), stage = 5)
    @Test fun platformsHighContrast() = platformsShot("game_platforms_high_contrast", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST), Difficulty.HARD, stage = 3)
    @Test fun platformsColorblind() = platformsShot("game_platforms_colorblind", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND), stage = 6, flag = 1)
    @Test fun platformsBigTextPt() = platformsShot("game_platforms_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX), Difficulty.EASY, stage = 2)
    @Test fun platformsSplashPt() = platformsShot("game_platforms_splash_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), Difficulty.EASY, lesson = true, flag = -1, walk = 3_300, after = 300)
    @Test fun platformsSnailPt() = platformsShot("game_platforms_snail_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), Difficulty.EASY, lesson = true, flag = 1, walk = 2_400, after = 400)
    @Test fun platformsReadyPt() = platformsShot("game_platforms_ready_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), Difficulty.EASY, stage = 0, flag = -1, walk = 0)
    // One stage of each scenery, the cat standing at its first flag: spring, summer, autumn, snow, rocks, cave.
    @Test fun platformsSpringPt() = platformsShot("game_platforms_spring_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), stage = 0, walk = 0)
    @Test fun platformsSummerPt() = platformsShot("game_platforms_summer_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), stage = 1, walk = 0)
    @Test fun platformsAutumnPt() = platformsShot("game_platforms_autumn_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), stage = 2, walk = 0)
    @Test fun platformsSnowPt() = platformsShot("game_platforms_snow_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), stage = 3, walk = 0)
    @Test fun platformsRocksPt() = platformsShot("game_platforms_rocks_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), stage = 4, walk = 0)
    @Test fun platformsCavePt() = platformsShot("game_platforms_cave_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), stage = 5, walk = 0)
    // The second batch: a power-up and its stretch, the toy wand, a mountain, a lost cat and the choice of cat.
    private fun flagBefore(x: Float): (io.github.fershibli.megagames.games.platforms.Stage) -> Int = { st -> st.flags.filter { it < x }.maxOrNull() ?: 0 }
    private val pt = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)
    // At the wall with the climbing paws, a jump up it: the cat holds on, sliding down slowly.
    @Test fun platformsClimbPt() = platformsShot("game_platforms_climb_pt", pt, stage = 1, walk = 900, jumpAt = 2_300,
        pickFlag = { st -> flagBefore(st.pickups.first { it.kind == 0 }.x)(st) })
    @Test fun platformsDoublePt() = platformsShot("game_platforms_double_pt", pt, stage = 2, walk = 1_400,
        pickFlag = { st -> flagBefore(st.pickups.first { it.kind == 1 }.x)(st) })
    @Test fun platformsStompPt() = platformsShot("game_platforms_stomp_pt", pt, stage = 3, walk = 1_400,
        pickFlag = { st -> flagBefore(st.pickups.first { it.kind == 2 }.x)(st) })
    // Walks to the bank, then waits there while the feathers swing over to it.
    @Test fun platformsWandPt() = platformsShot("game_platforms_wand_pt", pt, stage = 2, walk = 900, after = 2_300,
        pickFlag = { st -> flagBefore(st.swings.first().pivotX)(st) })
    @Test fun platformsMountainPt() = platformsShot("game_platforms_mountain_pt", pt, stage = 10, flag = 1, walk = 0)
    @Test fun platformsLostCatPt() {
        val pf = io.github.fershibli.megagames.games.platforms.Platforms
        val n = (1..30).first { pf.layout(Difficulty.MEDIUM, 5L, it).lostBreed >= 0 }
        platformsShot("game_platforms_lost_cat_pt", pt, stage = n, walk = 300,
            pickFlag = { st -> flagBefore(st.pickups.first { it.kind == 3 }.x)(st) })
    }
    @Test fun platformsCatsPt() = platformsShot("game_platforms_cats_pt", pt, stage = 0, flag = -1, walk = 0,
        cats = io.github.fershibli.megagames.games.platforms.PlatformsCats(listOf(0, 1, 2, 3, 4, 5, 6, 7), 5))
    @Test fun platformsStartPt() = startShot("start_platforms_pt", GameId.PLATFORMS, GameChoices(), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE))
    @Test fun tutorialPlatformsPt() = lessonShot("tutorial_platforms_pt", GameId.PLATFORMS, io.github.fershibli.megagames.games.platforms.platformsTutorial, tryStep = 4)

    /**
     * Dominoes: a hand played by the computers from a seeded deal until the line has [lineAtLeast]
     * tiles and it is your turn (with a tile that fits both ends, chosen, when [both]); or played to
     * its end when [handOver].
     */
    private fun dominoState(seats: Int, lineAtLeast: Int, both: Boolean, handOver: Boolean = false): io.github.fershibli.megagames.games.domino.DominoState {
        val d = io.github.fershibli.megagames.games.domino.Domino
        val ai = io.github.fershibli.megagames.games.domino.DominoAi
        for (seed in 0 until 500) {
            val random = kotlin.random.Random(seed)
            var st = d.newGame(seats, random).copy(scores = listOf(18, 12))
            while (!st.handOver) {
                if (handOver) {
                    st = ai.step(st, Difficulty.MEDIUM, random)
                    continue
                }
                val ready = st.turn == 0 && st.line.size >= lineAtLeast && st.hands.drop(1).all { it.size >= 3 } &&
                    (!both || st.hands[0].any { d.endsFor(st, it).size == 2 })
                if (ready) return st
                st = ai.step(st, Difficulty.MEDIUM, random)
            }
            if (handOver && st.result?.outSeat == 0) return st
        }
        error("no sample")
    }

    private fun dominoShot(name: String, settings: Settings, state: io.github.fershibli.megagames.games.domino.DominoState, choose: Boolean = false) {
        val json = io.github.fershibli.megagames.core.AppJson.encodeToJsonElement(io.github.fershibli.megagames.games.domino.DominoState.serializer(), state)
        val host = GameHost(GameId.DOMINO, Difficulty.MEDIUM, json, null, null, io.github.fershibli.megagames.core.PlaySetup(seats = state.seats)) {}
        rule.setContent {
            MegaGamesTheme(settings) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.DOMINO.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.DOMINO, host) }
                }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("domino-line").fetchSemanticsNodes().isNotEmpty() }
        if (choose) {
            val tile = state.hands[0].first { io.github.fershibli.megagames.games.domino.Domino.endsFor(state, it).size == 2 }
            rule.onNodeWithTag("domino-tile-$tile").performClick()
        }
        rule.waitForIdle()
        save(name)
    }
    @Test fun domino() = dominoShot("game_domino", Settings(), dominoState(2, 9, both = true), choose = true)
    @Test fun dominoPt() = dominoShot("game_domino_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), dominoState(2, 9, both = true), choose = true)
    @Test fun dominoPairsPt() = dominoShot("game_domino_pairs_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), dominoState(4, 15, both = false))
    @Test fun dominoPairsDark() = dominoShot("game_domino_pairs_dark", Settings(darkMode = true), dominoState(4, 15, both = false))
    @Test fun dominoHighContrast() = dominoShot("game_domino_high_contrast", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST), dominoState(2, 12, both = false))
    @Test fun dominoBigTextPt() = dominoShot("game_domino_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX), dominoState(2, 6, both = false))
    @Test fun dominoHandOverPt() = dominoShot("game_domino_hand_over_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), dominoState(4, 0, both = false, handOver = true))
    @Test fun dominoHandOverTwoDarkPt() = dominoShot("game_domino_hand_over_two_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true), dominoState(2, 0, both = false, handOver = true))
    @Test fun dominoStartPt() = startShot("start_domino_pt", GameId.DOMINO, GameChoices(table = GameId.DOMINO.tables[1]), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), scrollTo = "start-table")
    @Test fun tutorialDominoPt() = lessonShot("tutorial_domino_pt", GameId.DOMINO, io.github.fershibli.megagames.games.domino.dominoTutorial, tryStep = 5)

    @Test fun tranca() = TrancaUiTest.twoHost().let { host -> shot("game_tranca") { GameContent(GameId.TRANCA, host) } }
    @Test fun trancaPt() = TrancaUiTest.twoHost().let { host -> shot("game_tranca_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.TRANCA, host) } }
    @Test fun trancaPairsDarkPt() = TrancaUiTest.fourHost().let { host -> shot("game_tranca_pairs_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true)) { GameContent(GameId.TRANCA, host) } }
    @Test fun trancaPairsColorblind() = TrancaUiTest.fourHost().let { host -> shot("game_tranca_pairs_colorblind", Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND)) { GameContent(GameId.TRANCA, host) } }
    @Test fun trancaLockedHighContrastPt() = TrancaUiTest.lockedHost().let { host -> shot("game_tranca_locked_high_contrast_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST)) { GameContent(GameId.TRANCA, host) } }
    @Test fun trancaBigTextPt() = TrancaUiTest.twoHost().let { host -> shot("game_tranca_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX)) { GameContent(GameId.TRANCA, host) } }
    @Test fun trancaStartPt() = startShot("start_tranca_pt", GameId.TRANCA, GameChoices(table = GameId.TRANCA.tables[1]), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), scrollTo = "start-table")
    @Test fun tutorialTrancaPt() = lessonShot("tutorial_tranca_pt", GameId.TRANCA, io.github.fershibli.megagames.games.tranca.trancaTutorial, tryStep = 3)

    @Test fun canastra() = CanastraUiTest.brazilianHost().let { host -> shot("game_canastra") { GameContent(GameId.CANASTRA, host) } }
    @Test fun canastraPt() = CanastraUiTest.brazilianHost().let { host -> shot("game_canastra_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.CANASTRA, host) } }
    @Test fun canastraPairsDarkPt() = CanastraUiTest.brazilianPairsHost().let { host -> shot("game_canastra_pairs_dark_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, darkMode = true)) { GameContent(GameId.CANASTRA, host) } }
    @Test fun canastraLockedHighContrastPt() = CanastraUiTest.brazilianLockedHost().let { host -> shot("game_canastra_locked_high_contrast_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST)) { GameContent(GameId.CANASTRA, host) } }
    @Test fun canastraClassic() = CanastraUiTest.classicHost().let { host -> shot("game_canastra_classic") { GameContent(GameId.CANASTRA, host) } }
    @Test fun canastraClassicPt() = CanastraUiTest.classicHost().let { host -> shot("game_canastra_classic_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)) { GameContent(GameId.CANASTRA, host) } }
    @Test fun canastraClassicFrozenColorblindPt() = CanastraUiTest.classicFrozenHost().let { host -> shot("game_canastra_classic_frozen_colorblind_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND)) { GameContent(GameId.CANASTRA, host) } }
    @Test fun canastraBigTextPt() = CanastraUiTest.brazilianHost().let { host -> shot("game_canastra_big_text_pt", Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE, fontScale = Settings.SCALE_MAX)) { GameContent(GameId.CANASTRA, host) } }
    @Test fun canastraClassicAr() = CanastraUiTest.classicHost().let { host -> shot("game_canastra_classic_ar", Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC)) { GameContent(GameId.CANASTRA, host) } }
    @Test fun canastraStartPt() = startShot("start_canastra_pt", GameId.CANASTRA, GameChoices(variant = GameId.CANASTRA.variant(null), table = GameId.CANASTRA.tables[0]), Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE), scrollTo = "start-rules")
    @Test fun tutorialCanastraPt() = lessonShot("tutorial_canastra_pt", GameId.CANASTRA, io.github.fershibli.megagames.games.canastra.canastraTutorial, tryStep = 2)

    /** The flag quiz restored at a chosen moment ([state]), with the title bar as in the app. */
    private fun flagsShot(name: String, state: io.github.fershibli.megagames.games.flags.FlagsState, difficulty: Difficulty, settings: Settings = Settings()) {
        val host = FlagsUiTest.host(state, null, difficulty)
        rule.setContent {
            MegaGamesTheme(settings) {
                Column(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                    TopBar(stringResource(GameId.FLAGS.title), {})
                    Box(Modifier.weight(1f)) { GameContent(GameId.FLAGS, host) }
                }
            }
        }
        rule.waitUntil(60_000) { rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).fetchSemanticsNodes().isEmpty() }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        save(name)
    }
    private val flagsPt = Settings(language = io.github.fershibli.megagames.core.AppLanguage.PORTUGUESE)
    @Test fun flags() = flagsShot("game_flags", FlagsUiTest.chile(), Difficulty.MEDIUM)
    @Test fun flagsPt() = flagsShot("game_flags_pt", FlagsUiTest.kenya(), Difficulty.EASY, flagsPt)
    @Test fun flagsHintPt() = flagsShot("game_flags_hint_pt", FlagsUiTest.chile(), Difficulty.MEDIUM, flagsPt)
    @Test fun flagsWrongPt() = flagsShot("game_flags_wrong_pt", FlagsUiTest.mexico(), Difficulty.HARD, flagsPt)
    @Test fun flagsNepalDarkPt() = flagsShot("game_flags_nepal_dark_pt", FlagsUiTest.nepal(), Difficulty.MEDIUM, flagsPt.copy(darkMode = true))
    @Test fun flagsBigTextPt() = flagsShot("game_flags_big_text_pt", FlagsUiTest.longNames(), Difficulty.HARD, flagsPt.copy(fontScale = Settings.SCALE_MAX))
    @Test fun flagsHighContrastPt() = flagsShot("game_flags_high_contrast_pt", FlagsUiTest.chile(), Difficulty.MEDIUM, flagsPt.copy(colorMode = io.github.fershibli.megagames.core.ColorMode.HIGH_CONTRAST))
    @Test fun flagsColorblind() = flagsShot("game_flags_colorblind", FlagsUiTest.mexico(), Difficulty.HARD, Settings(colorMode = io.github.fershibli.megagames.core.ColorMode.COLORBLIND))
    @Test fun flagsAr() = flagsShot("game_flags_ar", FlagsUiTest.kenya(), Difficulty.EASY, Settings(language = io.github.fershibli.megagames.core.AppLanguage.ARABIC))
    @Test fun flagsStartPt() = startShot("start_flags_pt", GameId.FLAGS, GameChoices(), flagsPt)
    @Test fun tutorialFlagsPt() = lessonShot("tutorial_flags_pt", GameId.FLAGS, io.github.fershibli.megagames.games.flags.flagsTutorial, tryStep = 4)
}

/** When the pictures of a delivered order are taken: the stamp has landed, and half way out. */
private const val ORDER_STAMP_AT = 500L
private const val ORDER_SWAP_AT = 1_050L
