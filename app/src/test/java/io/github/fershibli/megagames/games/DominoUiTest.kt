package io.github.fershibli.megagames.games

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.PlaySetup
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.domino.DominoState
import io.github.fershibli.megagames.games.domino.Placed
import io.github.fershibli.megagames.games.domino.Tile
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Dominoes played by tapping the tiles and the ends of the line, as a person would. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class DominoUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    private fun start(state: DominoState, store: SaveStore, setup: PlaySetup = PlaySetup()) {
        val host = GameHost(GameId.DOMINO, Difficulty.EASY, AppJson.encodeToJsonElement(DominoState.serializer(), state), store, null, setup) {}
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.ENGLISH)) { GameContent(GameId.DOMINO, host) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("domino-line").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun awaitSaved(store: SaveStore, done: (DominoState) -> Boolean): DominoState {
        var saved: DominoState? = null
        repeat(200) {
            rule.mainClock.advanceTimeBy(500)
            rule.waitForIdle()
            store.flush()
            saved = store.load()?.let { AppJson.decodeFromJsonElement(DominoState.serializer(), it.state) }
            if (saved != null && done(saved!!)) return saved!!
            Thread.sleep(20)
        }
        throw AssertionError("Never saved as expected: $saved")
    }

    private fun t(a: Int, b: Int) = Tile(a, b)

    @Test
    fun aTileThatFitsBothEndsAsksWhereItGoes() {
        val store = SaveStore(app).apply { clear() }
        val st = DominoState(
            seats = 2, hands = listOf(listOf(t(2, 4), t(0, 1), t(5, 5)), listOf(t(1, 1), t(3, 3), t(0, 6))),
            line = listOf(Placed(2, 3), Placed(3, 4)), stock = listOf(t(6, 6)), lacks = listOf(0, 0), round = 1,
        )
        start(st, store)
        rule.onNodeWithText("Your turn: tap a tile that fits").assertIsDisplayed()
        rule.onNodeWithContentDescription("Line of tiles. Open ends: 2, 4").assertIsDisplayed()
        rule.onNodeWithTag("domino-tile-2-4").performClick()
        rule.onNodeWithText("It fits both ends: tap the one where it goes").assertIsDisplayed()
        rule.onNodeWithText("On the 2").assertIsDisplayed()
        rule.onNodeWithText("On the 4").performClick()
        val saved = awaitSaved(store) { it.line.size >= 3 }
        assertEquals(Placed(4, 2), saved.line[2])
        assertTrue(t(2, 4) !in saved.hands[0])
    }

    @Test
    fun aTileThatFitsOneEndIsPlayedWithASecondTap() {
        val store = SaveStore(app).apply { clear() }
        val st = DominoState(
            seats = 2, hands = listOf(listOf(t(4, 6), t(0, 1)), listOf(t(1, 1), t(3, 3))),
            line = listOf(Placed(2, 4)), stock = listOf(t(6, 6)), lacks = listOf(0, 0), round = 1,
        )
        start(st, store)
        rule.onNodeWithTag("domino-tile-4-6").performClick()
        rule.onNodeWithText("Tap the tile again (or Play) to play it").assertIsDisplayed()
        rule.onNodeWithTag("domino-tile-4-6").performClick()
        val saved = awaitSaved(store) { it.line.size >= 2 }
        assertEquals(listOf(Placed(2, 4), Placed(4, 6)), saved.line.take(2))
    }

    @Test
    fun withNothingToPlayYouBuyFromTheStock() {
        val store = SaveStore(app).apply { clear() }
        val st = DominoState(
            seats = 2, hands = listOf(listOf(t(0, 1)), listOf(t(1, 1), t(3, 3))),
            line = listOf(Placed(5, 6)), stock = listOf(t(2, 2), t(2, 5)), lacks = listOf(0, 0), round = 1,
        )
        start(st, store)
        rule.onNodeWithText("No tile fits: tap Buy to take one from the stock").assertIsDisplayed()
        rule.onNodeWithText("Buy").performClick()
        rule.onNodeWithText("Buy").performClick()
        val saved = awaitSaved(store) { it.hands[0].size == 3 }
        assertEquals(setOf(t(0, 1), t(2, 2), t(2, 5)), saved.hands[0].toSet())
        rule.onNodeWithTag("domino-tile-2-5").assertIsDisplayed()
    }

    @Test
    fun takingTurnsCoversTheTilesBetweenPlayers() {
        val store = SaveStore(app).apply { clear() }
        val st = DominoState(
            seats = 2, hands = listOf(listOf(t(4, 6), t(0, 1)), listOf(t(1, 1), t(3, 3))),
            line = listOf(Placed(2, 4)), stock = listOf(t(6, 6)), lacks = listOf(0, 0), round = 1,
        )
        start(st, store, PlaySetup(together = true, seats = 2))
        // A restored game starts covered: nobody's tiles show until the first player is ready.
        rule.onNodeWithText("Pass to the next player").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithTag("domino-tile-4-6").fetchSemanticsNodes().size)
        rule.onNodeWithContentDescription("Ready, it is my turn").performClick()
        rule.waitUntil(10_000) { rule.mainClock.advanceTimeBy(200); rule.onAllNodesWithTag("handoff").fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("Player 1: Your turn: tap a tile that fits").assertIsDisplayed()
        rule.onNodeWithTag("domino-tile-4-6").performClick()
        rule.onNodeWithTag("domino-tile-4-6").performClick()
        rule.waitForIdle()
        // Player 1's tiles are hidden at once and the phone goes to player 2.
        rule.onNodeWithText("Pass to the next player").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithTag("domino-tile-0-1").fetchSemanticsNodes().size)
    }
}
