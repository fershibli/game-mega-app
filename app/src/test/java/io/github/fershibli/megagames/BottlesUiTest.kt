package io.github.fershibli.megagames

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.bottles.Bottles
import io.github.fershibli.megagames.games.bottles.BottlesPainter
import io.github.fershibli.megagames.games.bottles.BottlesState
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The bottles with a finger: pick one up, pour, undo, and sort them all. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class BottlesUiTest {
    @get:Rule val rule = createComposeRule()

    private fun waitFor(text: String) =
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun tapAndPourUntilEveryColorIsSorted() {
        var outcome: GameOutcome? = null
        // Red under blue, blue under red, and an empty bottle: three pours sort them.
        val s = BottlesState(2, listOf(listOf(0, 1), listOf(1, 0), emptyList()))
        val host = GameHost(GameId.BOTTLES, Difficulty.EASY, AppJson.encodeToJsonElement(BottlesState.serializer(), s), null) { outcome = it }
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.BOTTLES, host) } }
        waitFor("Moves: 0")
        val board = rule.onNodeWithTag("bottles-board")
        fun tap(i: Int) = board.performTouchInput {
            val v = BottlesPainter().view(3, 2, width.toFloat(), height.toFloat())
            click(v.area(i).center)
        }
        fun at(i: Int, w: Float, h: Float): Offset = BottlesPainter().view(3, 2, w, h).area(i).center
        // Blue onto red is refused, and nothing is counted.
        tap(0)
        waitFor("Now tap the bottle to pour into")
        tap(1)
        waitFor("cannot take this color")
        waitFor("Moves: 0")
        // Blue into the empty bottle, then back with Undo.
        tap(0)
        tap(2)
        waitFor("Moves: 1")
        rule.onNodeWithTag("bottles-undo").performClick()
        waitFor("Moves: 0")
        // A touch during a pour ends it on screen and is answered at once.
        board.performTouchInput { click(at(0, width.toFloat(), height.toFloat())) }
        board.performTouchInput { click(at(2, width.toFloat(), height.toFloat())) }
        board.performTouchInput { click(at(1, width.toFloat(), height.toFloat())) }
        board.performTouchInput { click(at(0, width.toFloat(), height.toFloat())) }
        waitFor("Moves: 2")
        tap(1)
        tap(2)
        waitFor("Every color is sorted!")
        rule.mainClock.advanceTimeBy(4_000)
        rule.waitUntil(10_000) { outcome != null }
        assertTrue(outcome!!.won)
        assertTrue(outcome.detail!!.contains("Sorted with moves: 3"))
    }

    /** A shelf with no pour left, reached by pouring blue from the third bottle onto red. */
    private fun stuck(undos: Int) = BottlesState(
        2, listOf(listOf(0), listOf(1, 0), listOf(2, 1)), bottles = listOf(listOf(0, 1), listOf(1, 0), listOf(2)),
        moves = 1, history = listOf(Bottles.encode(io.github.fershibli.megagames.games.bottles.Pour(2, 0, 1, 1))), undos = undos,
    )

    @Test
    fun withNoPourLeftUndoIsOfferedWithHowManyAreLeft() {
        val host = GameHost(GameId.BOTTLES, Difficulty.MEDIUM, AppJson.encodeToJsonElement(BottlesState.serializer(), stuck(0)), null) {}
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.BOTTLES, host) } }
        waitFor("No moves left")
        waitFor("You can still undo 3 times.")
        rule.onAllNodes(hasText("Undo (3)"))[0].performClick()
        waitFor("Moves: 0")
        waitFor("Undo (2)")
    }

    @Test
    fun withNoPourAndNoUndoLeftTheShelfCanStartOver() {
        val host = GameHost(GameId.BOTTLES, Difficulty.HARD, AppJson.encodeToJsonElement(BottlesState.serializer(), stuck(2)), null) {}
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.BOTTLES, host) } }
        waitFor("you cannot undo any more")
        waitFor("Moves: 1")
        waitFor("Undo (0)")
        rule.onAllNodes(hasText("Restart"))[1].performClick()
        waitFor("Moves: 0")
        waitFor("Undo (2)")
    }

    @Test
    fun theSpongeCarriesTheLiquidOfTheTallTubesUntilTheyAreSorted() {
        var outcome: GameOutcome? = null
        // Tall tubes: the same three pours, done by the sponge while the tubes stay on the shelf.
        val s = BottlesState(4, listOf(listOf(0, 0, 1, 1), listOf(1, 1, 0, 0), emptyList()), size = Bottles.LARGE)
        val host = GameHost(GameId.BOTTLES, Difficulty.EASY, AppJson.encodeToJsonElement(BottlesState.serializer(), s), null, GameId.BOTTLES.variant("large")) { outcome = it }
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.BOTTLES, host) } }
        waitFor("Moves: 0")
        val board = rule.onNodeWithTag("bottles-board")
        fun tap(i: Int) = board.performTouchInput {
            click(BottlesPainter().view(3, 4, width.toFloat(), height.toFloat(), Bottles.LARGE).area(i).center)
        }
        tap(0)
        waitFor("Now tap the bottle to pour into")
        tap(2)
        waitFor("Moves: 1")
        // Halfway through, the sponge is still on its way: the next touch ends the pour at once.
        rule.mainClock.advanceTimeBy(600)
        tap(1)
        tap(0)
        waitFor("Moves: 2")
        tap(1)
        tap(2)
        waitFor("Every color is sorted!")
        rule.mainClock.advanceTimeBy(5_000)
        rule.waitUntil(10_000) { outcome != null }
        assertTrue(outcome!!.won)
        assertTrue(outcome.detail!!.contains("Sorted with moves: 3"))
    }
}
