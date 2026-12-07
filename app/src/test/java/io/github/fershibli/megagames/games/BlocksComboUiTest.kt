package io.github.fershibli.megagames.games

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.blocks.BlocksPiece
import io.github.fershibli.megagames.games.blocks.BlocksState
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Two clears in a row, played with taps, show the combo next to the score and keep it in the save. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class BlocksComboUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun twoClearsInARowShowTheCombo() {
        val store = SaveStore(app).apply { clear() }
        val n = 10
        // Rows 0 and 1 are full except their last cell; the tray holds three single blocks.
        val board = List(n * n) { if (it % n != 9 && it < 2 * n) 4 else 0 }
        val single = BlocksPiece(0, 0, 0)
        val start = BlocksState(n, Difficulty.MEDIUM, board, listOf(single, single, single), seed = 5)
        val host = GameHost(GameId.BLOCKS, Difficulty.MEDIUM, AppJson.encodeToJsonElement(BlocksState.serializer(), start), store) {}
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.BLOCKS, host) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("blocks-board").fetchSemanticsNodes().isNotEmpty() }

        val node = rule.onNodeWithTag("blocks-board")
        fun placeSingle(slot: Int, row: Int) {
            node.performTouchInput { click(Offset((slot + 0.5f) * width / 3f, height - width * 0.34f / 2)) }
            rule.waitForIdle()
            node.performTouchInput { val cell = width / 10f; click(Offset(9.5f * cell, (row + 0.5f) * cell)) }
            rule.waitForIdle()
        }
        placeSingle(0, 0)
        placeSingle(1, 1)

        // "Score: 32 · Best: 32 · Combo ×2": 11 for the first clear, 21 for the second (10 + the combo's 10).
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("Combo ×2", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        store.flush()
        val saved = AppJson.decodeFromJsonElement(BlocksState.serializer(), store.load()!!.state)
        assertEquals(2, saved.combo)
        assertEquals(2, saved.lines)
        assertEquals(1 + 10 + 1 + 10 + 10, saved.score)
        store.clear()
    }
}
