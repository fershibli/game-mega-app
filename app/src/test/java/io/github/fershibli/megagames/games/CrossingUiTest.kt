package io.github.fershibli.megagames.games

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.crossing.Crossing
import io.github.fershibli.megagames.games.crossing.CrossingState
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Hops across the crossing of the lesson (its cars leave the middle column free) with the arrow
 * cross, stepping the test clock by hand so the traffic only moves when the test says so.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class CrossingUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    private fun saved(store: SaveStore, until: (CrossingState) -> Boolean): CrossingState? {
        var s: CrossingState? = null
        for (attempt in 0 until 100) {
            store.flush()
            s = store.load()?.let { AppJson.decodeFromJsonElement(CrossingState.serializer(), it.state) }
            if (s != null && until(s)) break
            Thread.sleep(20)
        }
        return s
    }

    private fun press(node: SemanticsNodeInteraction) {
        node.performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    private fun open(store: SaveStore) {
        val start = Crossing.newGame(Difficulty.EASY, 1).copy(lesson = true)
        val host = GameHost(GameId.CROSSING, Difficulty.EASY, AppJson.encodeToJsonElement(CrossingState.serializer(), start), store, GameId.CROSSING.variant("bunny")) {}
        rule.mainClock.autoAdvance = false
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.CROSSING, host) } }
        repeat(100) { if (rule.onAllNodes(hasTestTag("crossing-board")).fetchSemanticsNodes().isEmpty()) rule.mainClock.advanceTimeBy(100) }
        rule.waitForIdle()
    }

    @Test
    fun theArrowsStartTheGameAndTheAnimalRidesTheLogAfterTheGrass() {
        val store = SaveStore(app).apply { clear() }
        open(store)
        rule.onNodeWithText("Ready when you are").assertExists()
        rule.onNodeWithContentDescription("Hearts: 5 of 5").assertExists()

        // Up onto the road (the middle column is free), up onto the grass, up onto the log.
        repeat(3) { press(rule.onNodeWithTag("crossing-up")) }
        val onTheGrass = saved(store) { it.safeRow == 2 }!!
        assertEquals(2, onTheGrass.safeRow)
        assertEquals(5, onTheGrass.hearts)
        rule.onNodeWithContentDescription("Hearts: 5 of 5").assertExists()

        // The first hop started the game: Pause stops it again.
        press(rule.onNodeWithText("Pause"))
        rule.onNodeWithText("Paused. Take your time.").assertExists()
        store.clear()
    }

    @Test
    fun aCarGivesAFrightAndTheAnimalGoesBackToTheGrass() {
        val store = SaveStore(app).apply { clear() }
        open(store)
        // Up onto the road, then right three times: the third hop lands on a car.
        press(rule.onNodeWithTag("crossing-up"))
        repeat(3) { press(rule.onNodeWithTag("crossing-right")) }
        rule.onNodeWithText("Oops, a fright! Back to the grass.").assertExists()
        rule.onNodeWithContentDescription("Hearts: 4 of 5").assertExists()
        val after = saved(store) { it.hearts == 4 }!!
        assertEquals(4, after.hearts)
        assertFalse(after.over)
        // After the short fright, the game goes on from the meadow.
        rule.mainClock.advanceTimeBy(3_000)
        rule.waitForIdle()
        press(rule.onNodeWithText("Pause"))
        assertEquals(0, saved(store) { true }!!.safeRow)
        store.clear()
    }
}
