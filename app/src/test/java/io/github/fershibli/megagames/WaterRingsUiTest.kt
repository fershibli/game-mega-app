package io.github.fershibli.megagames

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.waterrings.WaterRings
import io.github.fershibli.megagames.games.waterrings.WaterRingsBest
import io.github.fershibli.megagames.games.waterrings.WaterRingsRecords
import io.github.fershibli.megagames.games.waterrings.WaterRingsState
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The water rings open paused, a pump starts them and counts the press, and a full tank ends the game. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class WaterRingsUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    private fun shown(text: String) = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theTankWaitsAndAPumpStartsItAndCountsThePress() {
        val store = SaveStore(app).apply { clear() }
        val host = GameHost(GameId.WATER_RINGS, Difficulty.EASY, null, store) {}
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.WATER_RINGS, host) } }
        rule.waitUntil(20_000) { shown("Rings: 0/4") }
        rule.onNodeWithTag("waterrings-go").assertExists()
        assertTrue(shown("Presses: 0"))
        // Holding the left pump starts the water and counts one press.
        rule.onNodeWithTag("waterrings-left").performTouchInput { down(center) }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(800)
        // While held, the round button shows pushed in.
        rule.onNodeWithTag("waterrings-left").assertIsSelected()
        rule.onNodeWithTag("waterrings-left").performTouchInput { up() }
        rule.waitForIdle()
        rule.waitUntil(5_000) { shown("Presses: 1") }
        assertTrue(rule.onAllNodes(hasText("Start")).fetchSemanticsNodes().isEmpty())
        // The press is saved with the game.
        store.flush()
        val saved = store.load(GameId.WATER_RINGS)
        assertNotNull(saved)
        val state = AppJson.decodeFromJsonElement(WaterRingsState.serializer(), saved!!.state)
        assertEquals(1, state.pumps)
        assertEquals(WaterRings.pegs(Difficulty.EASY), state.pegs.size)
        store.clear()
    }

    @Test
    fun theRightHalfOfTheTankWorksTheRightPump() {
        val host = GameHost(GameId.WATER_RINGS, Difficulty.MEDIUM, null, null) {}
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.WATER_RINGS, host) } }
        rule.waitUntil(20_000) { shown("Rings: 0/6") }
        rule.onNodeWithTag("waterrings-go").performClick()
        rule.onNodeWithTag("waterrings-tank").performTouchInput {
            down(centerRight.copy(x = width * 0.8f))
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag("waterrings-tank").performTouchInput { up() }
        rule.waitUntil(5_000) { shown("Presses: 1") }
    }

    @Test
    fun aTankWithEveryRingOnAPegEndsTheGameAndKeepsTheBestScore() {
        val world = WorldStore(app)
        val fresh = WaterRings.newGame(Difficulty.EASY, 4L)
        // Easy pegs are worth 1 and 3: two rings on each make 8 of the 10 points possible.
        val done = fresh.copy(onPeg = listOf(0, 0, 1, 1), pumps = 9, bestPoints = 6, bestPumps = 5)
        val json = AppJson.encodeToJsonElement(WaterRingsState.serializer(), done)
        var outcome: GameOutcome? = null
        rule.setContent {
            MegaGamesTheme(Settings()) { GameContent(GameId.WATER_RINGS, GameHost(GameId.WATER_RINGS, Difficulty.EASY, json, null) { outcome = it }) }
        }
        rule.waitUntil(20_000) { outcome != null }
        val result = checkNotNull(outcome)
        assertTrue(result.won)
        val detail = result.detail.orEmpty()
        assertTrue(detail, detail.contains("8 of 10 points, with 9 presses"))
        assertTrue(detail.contains("Best score so far!"))
        world.flush()
        assertEquals(WaterRingsBest(8, 9), world.load("waterrings_best", WaterRingsRecords.serializer())?.best?.get(Difficulty.EASY.name))
    }
}
