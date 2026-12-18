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
}
