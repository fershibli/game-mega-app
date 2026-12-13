package io.github.fershibli.megagames.games

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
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
import io.github.fershibli.megagames.games.blocks.Blocks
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

/** Very hard's 12 × 12 board: a tap reaches its last row and column, and clears a full line of 12. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class BlocksVeryHardUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun tapsReachTheCornerOfTheBiggerBoard() {
        val store = SaveStore(app).apply { clear() }
        val n = Blocks.sizeFor(Difficulty.VERY_HARD)
        assertEquals(12, n)
        // The last row is full except its last cell.
        val board = List(n * n) { if (it in n * (n - 1) until n * n - 1) 2 else 0 }
        val single = BlocksPiece(0, 0, 0)
        val start = BlocksState(n, Difficulty.VERY_HARD, board, listOf(single, single, single), seed = 4, round = 1)
        val host = GameHost(GameId.BLOCKS, Difficulty.VERY_HARD, AppJson.encodeToJsonElement(BlocksState.serializer(), start), store) {}
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.BLOCKS, host) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("blocks-board").fetchSemanticsNodes().isNotEmpty() }

        val node = rule.onNodeWithTag("blocks-board")
        node.performTouchInput { click(Offset(0.5f * width / 3f, height - width * 0.34f / 2)) }
        rule.waitForIdle()
        node.performTouchInput { val cell = width / 12f; click(Offset(11.5f * cell, 11.5f * cell)) }
        rule.waitForIdle()

        rule.waitUntil(10_000) {
            store.flush()
            store.load()?.let { AppJson.decodeFromJsonElement(BlocksState.serializer(), it.state).lines == 1 } == true
        }
        val saved = AppJson.decodeFromJsonElement(BlocksState.serializer(), store.load()!!.state)
        assertEquals(12, saved.size)
        assertEquals(0, saved.board.count { it != 0 }) // the row of 12 was cleared
        assertEquals(1 + 10, saved.score)
        store.clear()
    }
}
