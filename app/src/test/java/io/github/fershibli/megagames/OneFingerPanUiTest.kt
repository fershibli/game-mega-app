package io.github.fershibli.megagames

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.ChoiceStore
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.kakuro.KakuroState
import io.github.fershibli.megagames.games.kakuro.newKakuro
import io.github.fershibli.megagames.games.killer.KillerState
import io.github.fershibli.megagames.games.killer.newKiller
import io.github.fershibli.megagames.games.mahjong.MahjongState
import io.github.fershibli.megagames.games.mahjong.newMahjong
import io.github.fershibli.megagames.games.nonogram.Nonogram
import io.github.fershibli.megagames.games.nonogram.NonogramPictures
import io.github.fershibli.megagames.games.nonogram.NonogramState
import io.github.fershibli.megagames.ui.components.ZOOM_HINT_STARTS
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

/**
 * Moving a zoomed-in board with one finger in Kakuro, Killer sudoku, Mahjong and Nonogram. The first
 * three are played by taps only, so a drag anywhere moves the board. The Nonogram is painted by
 * dragging, so there only a drag that starts on the clue numbers or around the grid moves it. Either
 * way a drag never changes the game and a tap still plays.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class OneFingerPanUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    private fun settings(pinch: Boolean) = Settings(language = AppLanguage.ENGLISH, pieceScale = 1.6f, pinchZoom = pinch)

    private fun <T> open(game: GameId, serializer: KSerializer<T>, initial: T, store: SaveStore, pinch: Boolean = true, key: String) {
        // The hint would take the first touch: these tests are about the board, so it was seen already.
        ChoiceStore(app).also { repeat(ZOOM_HINT_STARTS) { _ -> it.countZoomHint(key) } }
        val host = GameHost(game, Difficulty.EASY, AppJson.encodeToJsonElement(serializer, initial) as JsonElement, store) {}
        rule.setContent { MegaGamesTheme(settings(pinch)) { GameContent(game, host) } }
        rule.waitUntil(30_000) { rule.onAllNodesWithTag("zoom-board").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        // The board has moved its corner into place by now.
        rule.mainClock.advanceTimeBy(200)
        rule.waitForIdle()
    }

    private fun <T> saved(store: SaveStore, serializer: KSerializer<T>): T? {
        rule.waitForIdle()
        store.flush()
        return store.load()?.let { AppJson.decodeFromJsonElement(serializer, it.state) }
    }

    private fun <T> waitFor(store: SaveStore, serializer: KSerializer<T>, done: (T) -> Boolean): T? {
        var now: T? = null
        repeat(100) {
            Thread.sleep(20)
            now = saved(store, serializer)
            if (now != null && done(now!!)) return now
        }
        return now
    }

    private fun viewport(): Rect = rule.onNodeWithTag("zoom-board").fetchSemanticsNode().boundsInRoot
    /** The board where it really is: its corner moves with the zoom, but its layout size does not (and bounds are clipped to the view). */
    private fun board(tag: String): Rect {
        val node = rule.onNodeWithTag(tag).fetchSemanticsNode()
        val at = node.positionInRoot
        return Rect(at, androidx.compose.ui.geometry.Size(node.size.width * ZOOM, node.size.height * ZOOM))
    }

    private val ZOOM = 1.6f

    /** Root coordinates to the zoom viewport's own, where the touches are injected. */
    private fun inViewport(p: Offset) = p - viewport().topLeft

    private fun touch(block: TouchInjectionScope.() -> Unit) {
        rule.onNodeWithTag("zoom-board").performTouchInput(block)
        rule.waitForIdle()
    }

    private fun drag(from: Offset, by: Offset) = touch {
        down(from)
        val steps = 8
        repeat(steps) { moveTo(from + by * ((it + 1) / steps.toFloat())) }
        up()
    }

    private fun tap(at: Offset) = touch {
        down(at)
        up()
    }

    /** True when [p] (root coordinates) is well inside the viewport, away from the edges. */
    private fun visible(p: Offset): Boolean {
        val v = viewport().deflate(60f)
        return v.contains(p)
    }

    private fun assertMoved(before: Rect, after: Rect, dx: Float, dy: Float) {
        assertEquals("moved across", dx, after.left - before.left, 4f)
        assertEquals("moved down", dy, after.top - before.top, 4f)
    }

    // ---- Kakuro

    private fun kakuroCell(puzzle: KakuroState, i: Int): Offset {
        val b = board("kakuro-board")
        return b.topLeft + Offset((i % puzzle.width + 0.5f) * b.width / puzzle.width, (i / puzzle.width + 0.5f) * b.height / puzzle.height)
    }

    @Test
    fun kakuroOneFingerMovesTheBoardAndNeverPlays() {
        val store = SaveStore(app).apply { clear() }
        val puzzle = newKakuro(Difficulty.EASY, Random(3))
        open(GameId.KAKURO, KakuroState.serializer(), puzzle, store, key = "kakuro")
        val white = puzzle.solution.indices.first { puzzle.solution[it] != 0 && visible(kakuroCell(puzzle, it)) }
        val before = board("kakuro-board")
        // Starting right on a white square, which a tap would select.
        drag(inViewport(kakuroCell(puzzle, white)), Offset(-60f, -40f))
        assertMoved(before, board("kakuro-board"), -60f, -40f)
        val after = saved(store, KakuroState.serializer())
        assertTrue("a drag is never also a tap", after == null || after.selected == puzzle.selected)
        assertTrue(after == null || after.values == puzzle.values)
    }

    @Test
    fun kakuroTapsStillPlayBeforeAndAfterMovingTheBoard() {
        val store = SaveStore(app).apply { clear() }
        val puzzle = newKakuro(Difficulty.EASY, Random(3))
        open(GameId.KAKURO, KakuroState.serializer(), puzzle, store, key = "kakuro")
        val whites = puzzle.solution.indices.filter { puzzle.solution[it] != 0 && visible(kakuroCell(puzzle, it)) }
        tap(inViewport(kakuroCell(puzzle, whites[0])))
        assertEquals(whites[0], waitFor(store, KakuroState.serializer()) { it.selected == whites[0] }?.selected)
        drag(inViewport(kakuroCell(puzzle, whites[0])), Offset(-50f, -30f))
        val moved = board("kakuro-board")
        val next = puzzle.solution.indices.first { puzzle.solution[it] != 0 && it != whites[0] && visible(kakuroCell(puzzle, it)) }
        tap(inViewport(kakuroCell(puzzle, next)))
        assertEquals(next, waitFor(store, KakuroState.serializer()) { it.selected == next }?.selected)
        assertEquals("a tap moves nothing", moved, board("kakuro-board"))
    }

    @Test
    fun kakuroWorksTheSameInOneHandMode() {
        val store = SaveStore(app).apply { clear() }
        val puzzle = newKakuro(Difficulty.EASY, Random(3))
        open(GameId.KAKURO, KakuroState.serializer(), puzzle, store, pinch = false, key = "kakuro")
        val before = board("kakuro-board")
        drag(inViewport(before.topLeft + Offset(200f, 200f)), Offset(-60f, -40f))
        assertMoved(before, board("kakuro-board"), -60f, -40f)
    }

    // ---- Killer sudoku

    private fun killerCell(i: Int): Offset {
        val b = board("killer-board")
        return b.topLeft + Offset((i % 9 + 0.5f) * b.width / 9f, (i / 9 + 0.5f) * b.height / 9f)
    }

    @Test
    fun killerOneFingerMovesTheBoardAndNeverPlays() {
        val store = SaveStore(app).apply { clear() }
        val puzzle = newKiller(Difficulty.EASY, Random(7))
        open(GameId.KILLER, KillerState.serializer(), puzzle, store, key = "killer")
        val cell = (0 until 81).first { visible(killerCell(it)) }
        val before = board("killer-board")
        drag(inViewport(killerCell(cell)), Offset(-60f, -40f))
        assertMoved(before, board("killer-board"), -60f, -40f)
        val after = saved(store, KillerState.serializer())
        assertTrue("a drag is never also a tap", after == null || after.selected == puzzle.selected)
    }

    @Test
    fun killerTapsStillPlayAfterMovingTheBoard() {
        val store = SaveStore(app).apply { clear() }
        val puzzle = newKiller(Difficulty.EASY, Random(7))
        open(GameId.KILLER, KillerState.serializer(), puzzle, store, key = "killer")
        drag(inViewport(viewport().center), Offset(-50f, -30f))
        val moved = board("killer-board")
        val cell = (0 until 81).first { visible(killerCell(it)) && it != puzzle.selected }
        tap(inViewport(killerCell(cell)))
        assertEquals(cell, waitFor(store, KillerState.serializer()) { it.selected == cell }?.selected)
        assertEquals("a tap moves nothing", moved, board("killer-board"))
    }

    // ---- Mahjong

    @Test
    fun mahjongOneFingerMovesTheBoardAndNeverPicksATile() {
        val store = SaveStore(app).apply { clear() }
        val game = newMahjong(Difficulty.EASY, Random(5))
        open(GameId.MAHJONG, MahjongState.serializer(), game, store, key = "mahjong")
        // Starting on the middle of the pile, where tiles are.
        val before = board("mahjong-board")
        drag(inViewport(viewport().center), Offset(-60f, -40f))
        assertMoved(before, board("mahjong-board"), -60f, -40f)
        val after = saved(store, MahjongState.serializer())
        assertTrue("a drag is never also a tap", after == null || (after.selected == -1 && after.tiles.size == game.tiles.size))
    }

    @Test
    fun mahjongTapsStillPickATile() {
        val store = SaveStore(app).apply { clear() }
        val game = newMahjong(Difficulty.EASY, Random(5))
        open(GameId.MAHJONG, MahjongState.serializer(), game, store, key = "mahjong")
        drag(inViewport(viewport().center), Offset(-40f, -30f))
        // Some square on a grid of taps lands on a free tile: it gets picked.
        val v = viewport()
        var picked: MahjongState? = null
        loop@ for (fy in listOf(0.5f, 0.4f, 0.6f, 0.3f, 0.7f, 0.2f, 0.8f)) for (fx in listOf(0.5f, 0.35f, 0.65f, 0.2f, 0.8f, 0.1f, 0.9f)) {
            tap(Offset(v.width * fx, v.height * fy))
            picked = saved(store, MahjongState.serializer())
            if (picked != null && picked.selected != -1) break@loop
        }
        assertNotEquals("a tap picked a tile", -1, picked?.selected ?: -1)
    }

    // ---- Nonogram: the grid is painted by dragging, so only the clues and the margins move the board

    private val heartPuzzle: NonogramState = NonogramPictures.forSize(5).first { it.key == "heart" }.let {
        NonogramState(5, 5, it.key, it.colors, List(25) { Nonogram.EMPTY })
    }

    /** The geometry of the heart: the clue band's size and one square's size, in root pixels. */
    private class Heart(val board: Rect, val clueCols: Float, val clueRows: Float, val cell: Float) {
        val gridLeft get() = board.left + clueCols * 0.8f * cell
        val gridTop get() = board.top + clueRows * 0.8f * cell
        fun cell(i: Int) = Offset(gridLeft + (i % 5 + 0.5f) * cell, gridTop + (i / 5 + 0.5f) * cell)
        val leftClues get() = Offset(board.left + clueCols * 0.8f * cell / 2, gridTop + 2.5f * cell)
        val topClues get() = Offset(gridLeft + 1.5f * cell, board.top + clueRows * 0.8f * cell / 2)
    }

    private fun heart(): Heart {
        val clueCols = Nonogram.rowClues(5, 5, heartPuzzle.solution).maxOf { it.size }
        val clueRows = Nonogram.columnClues(5, 5, heartPuzzle.solution).maxOf { it.size }
        val b = board("nonogram-board")
        return Heart(b, clueCols.toFloat(), clueRows.toFloat(), b.width / (5 + clueCols * 0.8f))
    }

    private fun openNonogram(store: SaveStore, pinch: Boolean = true) =
        open(GameId.NONOGRAM, NonogramState.serializer(), heartPuzzle, store, pinch, key = "nonogram")

    @Test
    fun nonogramDragOnTheGridStillPaintsAndDoesNotMoveTheBoard() {
        val store = SaveStore(app).apply { clear() }
        openNonogram(store)
        val h = heart()
        drag(inViewport(h.cell(10)), h.cell(14) - h.cell(10))
        val s = waitFor(store, NonogramState.serializer()) { m -> (10..14).all { m.marks[it] == Nonogram.FILLED } }!!
        assertTrue("the whole row is painted", (10..14).all { s.marks[it] == Nonogram.FILLED })
        assertEquals("the board stayed", h.board, board("nonogram-board"))
    }

    @Test
    fun nonogramDragStartingOnTheLeftCluesMovesTheBoardAndPaintsNothing() {
        val store = SaveStore(app).apply { clear() }
        openNonogram(store)
        val h = heart()
        // The finger goes over the grid on its way, which must not paint it.
        drag(inViewport(h.leftClues), Offset(-60f, -40f))
        assertMoved(h.board, board("nonogram-board"), -60f, -40f)
        val s = saved(store, NonogramState.serializer())
        assertTrue("nothing painted", s == null || s.marks.all { it == Nonogram.EMPTY })
    }

    @Test
    fun nonogramDragStartingOnTheTopCluesMovesTheBoardToo() {
        val store = SaveStore(app).apply { clear() }
        openNonogram(store)
        val h = heart()
        drag(inViewport(h.topClues), Offset(-60f, -30f))
        assertMoved(h.board, board("nonogram-board"), -60f, -30f)
        val s = saved(store, NonogramState.serializer())
        assertTrue("nothing painted", s == null || s.marks.all { it == Nonogram.EMPTY })
    }

    @Test
    fun nonogramDragStartingOutsideTheBoardMovesItToo() {
        val store = SaveStore(app).apply { clear() }
        openNonogram(store)
        val h = heart()
        // Below the board, in the empty space a tall screen leaves (the view is zoomed in, so look for it).
        val v = viewport()
        val spot = Offset(v.center.x, (h.board.bottom + v.bottom) / 2)
        if (v.contains(spot) && spot.y > h.board.bottom + 20f) {
            drag(inViewport(spot), Offset(-60f, -40f))
            assertTrue("moved", board("nonogram-board") != h.board)
        }
        val s = saved(store, NonogramState.serializer())
        assertTrue("nothing painted", s == null || s.marks.all { it == Nonogram.EMPTY })
    }

    @Test
    fun nonogramTapsStillPaintAfterMovingTheBoardByTheClues() {
        val store = SaveStore(app).apply { clear() }
        openNonogram(store)
        drag(inViewport(heart().leftClues), Offset(-30f, -20f))
        val h = heart()
        tap(inViewport(h.cell(6)))
        val s = waitFor(store, NonogramState.serializer()) { it.marks[6] == Nonogram.FILLED }!!
        assertEquals(Nonogram.FILLED, s.marks[6])
        assertEquals("a tap moves nothing", h.board, board("nonogram-board"))
    }

    @Test
    fun nonogramTapOnAClueDoesNothing() {
        val store = SaveStore(app).apply { clear() }
        openNonogram(store)
        val h = heart()
        tap(inViewport(h.leftClues))
        val s = saved(store, NonogramState.serializer())
        assertTrue(s == null || s.marks.all { it == Nonogram.EMPTY })
        assertEquals(h.board, board("nonogram-board"))
    }

    @Test
    fun nonogramWorksTheSameInOneHandMode() {
        val store = SaveStore(app).apply { clear() }
        openNonogram(store, pinch = false)
        val h = heart()
        drag(inViewport(h.topClues), Offset(-60f, -30f))
        assertMoved(h.board, board("nonogram-board"), -60f, -30f)
        val again = heart()
        drag(inViewport(again.cell(5)), again.cell(9) - again.cell(5))
        val s = waitFor(store, NonogramState.serializer()) { m -> (5..9).all { m.marks[it] == Nonogram.FILLED } }!!
        assertTrue((5..9).all { s.marks[it] == Nonogram.FILLED })
        assertEquals("painting moved nothing", again.board, board("nonogram-board"))
    }
}
