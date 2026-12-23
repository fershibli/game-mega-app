package io.github.fershibli.megagames

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.PlaySetup
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.SavedGame
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.offersMatches
import io.github.fershibli.megagames.core.offersTimeLimit
import io.github.fershibli.megagames.games.sudoku.SudokuState
import io.github.fershibli.megagames.games.sudoku.newSudoku
import io.github.fershibli.megagames.ui.screens.GameChoices
import io.github.fershibli.megagames.ui.screens.GameScreen
import io.github.fershibli.megagames.ui.screens.StartScreen
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Matches of 3 or 5 against the computer, and games against the clock. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class MatchAndClockTest {
    @get:Rule val rule = createComposeRule()
    private val english = Settings(language = AppLanguage.ENGLISH)

    @Test
    fun matchesAreForOpponentsAndTheClockForGamesPlayedAlone() {
        assertTrue(GameId.BACKGAMMON.offersMatches)
        assertFalse(GameId.BACKGAMMON.offersTimeLimit)
        assertTrue(GameId.SUDOKU.offersTimeLimit)
        assertFalse(GameId.SUDOKU.offersMatches)
        assertFalse(GameId.PET.offersTimeLimit)
    }

    @Test
    fun aMatchEndsWhenOneSideHasWonMostOfItsGames() {
        val three = PlaySetup(bestOf = 3)
        assertEquals(2, three.toWin)
        assertFalse(three.copy(wins = 1, losses = 1).matchOver)
        assertTrue(three.copy(wins = 2, losses = 1).matchOver)
        assertTrue(PlaySetup(bestOf = 5, losses = 3).matchOver)
        assertTrue(PlaySetup().copy(wins = 1).matchOver)
    }

    @Test
    fun theStartPageOffersTheMatchLengthAndHearsIt() {
        var heard = 0 to 0
        rule.setContent {
            MegaGamesTheme(english) {
                StartScreen(GameId.BACKGAMMON, GameChoices(), { heard = it.bestOf to it.minutes }, {}, {}, {})
            }
        }
        rule.onNodeWithText("Single game").assertExists()
        // A game against someone has no time limit.
        assertTrue(rule.onAllNodesWithText("No limit").fetchSemanticsNodes().isEmpty())
        rule.onNodeWithText("Best of 3").performScrollTo().performClick()
        rule.onNodeWithTag("start-play").performClick()
        assertEquals(3 to 0, heard)
    }

    @Test
    fun theStartPageOffersATimeLimitForGamesPlayedAlone() {
        var heard = 0 to 0
        rule.setContent {
            MegaGamesTheme(english) {
                StartScreen(GameId.SUDOKU, GameChoices(), { heard = it.bestOf to it.minutes }, {}, {}, {})
            }
        }
        rule.onNodeWithText("No limit").assertExists()
        // A game played alone is no match.
        assertTrue(rule.onAllNodesWithText("Single game").fetchSemanticsNodes().isEmpty())
        rule.onNodeWithText("10 min").performScrollTo().performClick()
        rule.onNodeWithTag("start-play").performClick()
        assertEquals(1 to 10, heard)
    }

    @Test
    fun whenTheTimeRunsOutTheGameIsLost() {
        val store = SaveStore(ApplicationProvider.getApplicationContext()).apply { clear() }
        // A puzzle made up front and handed over as a save: the game loads it at once instead of
        // generating one on a background thread, whose timing depends on how busy the machine is.
        val setup = PlaySetup(minutes = 5)
        val puzzle = newSudoku(Difficulty.EASY, Random(7))
        val saved = SavedGame(GameId.SUDOKU.key, Difficulty.EASY, AppJson.encodeToJsonElement(SudokuState.serializer(), puzzle), setup = setup)
        rule.setContent {
            MegaGamesTheme(english) {
                GameScreen(
                    GameId.SUDOKU, Difficulty.EASY, saved, store, english, {}, askResume = false, onResumeAnswered = {}, onExit = {},
                    setup = setup,
                )
            }
        }
        // The clock only starts once the game has loaded, which saves it for the first time.
        rule.waitUntil(10_000) { GameId.SUDOKU in store.inProgress() }
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(2_000)
        rule.onNodeWithText("⏱", substring = true).assertExists()
        repeat(320) { rule.mainClock.advanceTimeBy(1_000) }
        rule.onNodeWithText("Time is up!", substring = true).assertExists()
        store.clear()
    }
}
