package io.github.fershibli.megagames

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.ui.screens.GameChoices
import io.github.fershibli.megagames.ui.screens.StartScreen
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every game offers the three standard levels; a game that opts in adds Very hard after them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class LevelsTest {
    @get:Rule val rule = createComposeRule()
    private val english = Settings(language = AppLanguage.ENGLISH)

    @Test
    fun everyGameOffersTheStandardLevels() {
        assertEquals(listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD), Difficulty.STANDARD)
        for (game in GameId.entries) assertEquals(game.name, Difficulty.STANDARD, game.levels.take(3))
    }

    @Test
    fun onlyTheBlockPuzzleOffersVeryHard() {
        for (game in GameId.entries) assertEquals(game.name, game == GameId.BLOCKS, Difficulty.VERY_HARD in game.levels)
        assertEquals(Difficulty.entries, GameId.BLOCKS.levels)
    }

    @Test
    fun theBlockPuzzleStartPageOffersVeryHardAfterHard() {
        var heard: Difficulty? = null
        rule.setContent {
            MegaGamesTheme(english) { StartScreen(GameId.BLOCKS, GameChoices(difficulty = Difficulty.HARD), { heard = it.difficulty }, {}, {}, {}) }
        }
        rule.onNodeWithText("Very hard").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("start-play").performClick()
        rule.waitForIdle()
        assertEquals(Difficulty.VERY_HARD, heard)
    }

    @Test
    fun otherGamesDoNotShowVeryHard() {
        var heard: Difficulty? = null
        rule.setContent {
            // A level this game does not offer starts on the closest one below it.
            MegaGamesTheme(english) { StartScreen(GameId.SUDOKU, GameChoices(difficulty = Difficulty.VERY_HARD), { heard = it.difficulty }, {}, {}, {}) }
        }
        rule.onNodeWithText("Hard").assertExists()
        assertTrue(rule.onAllNodesWithText("Very hard").fetchSemanticsNodes().isEmpty())
        rule.onNodeWithTag("start-play").performClick()
        rule.waitForIdle()
        assertEquals(Difficulty.HARD, heard)
    }
}
