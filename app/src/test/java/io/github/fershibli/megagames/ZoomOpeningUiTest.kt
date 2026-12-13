package io.github.fershibli.megagames

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import io.github.fershibli.megagames.core.ChoiceStore
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.ui.components.HintKind
import io.github.fershibli.megagames.ui.components.OneFingerPan
import io.github.fershibli.megagames.ui.components.ZOOM_HINT_MILLIS
import io.github.fershibli.megagames.ui.components.ZOOM_HINT_STARTS
import io.github.fershibli.megagames.ui.components.ZoomHint
import io.github.fershibli.megagames.ui.components.ZoomState
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Kakuro, Killer sudoku, Nonogram and Mahjong open at the piece size from Settings, each looking
 * at its own place on the board, and say so with a hint when the zoom came by itself.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class ZoomOpeningUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val twoFingersText get() = app.getString(R.string.zoom_hint)
    private val oneFingerText get() = app.getString(R.string.zoom_hint_one)
    private val cluesText get() = app.getString(R.string.zoom_hint_clues)
    private val resetLabel get() = app.getString(R.string.zoom_reset)

    private val big = Settings(pieceScale = 1.6f)

    /** The zoom viewport and the board in it, in pixels: top-left corner, then size. */
    private class Frame(val vx: Float, val vy: Float, val vw: Float, val vh: Float, val bx: Float, val by: Float, val bw: Float, val bh: Float) {
        val viewCenterX get() = vx + vw / 2
        val viewCenterY get() = vy + vh / 2
    }

    /** Opens [game]; with [freeze] the clock stands still from the start, so the hint is still there to look at. */
    private fun open(game: GameId, settings: Settings, freeze: Boolean = false, difficulty: Difficulty = Difficulty.MEDIUM) {
        if (freeze) rule.mainClock.autoAdvance = false
        rule.setContent {
            MegaGamesTheme(settings) {
                Box(Modifier.fillMaxSize()) { GameContent(game, GameHost(game, difficulty, null, null) {}) }
            }
        }
        // LoadGame builds the game off the main thread: wait for the board to be on screen.
        if (freeze) {
            val end = System.currentTimeMillis() + 30_000
            while (rule.onAllNodesWithTag("zoom-board").fetchSemanticsNodes().isEmpty()) {
                check(System.currentTimeMillis() < end) { "the board never showed up" }
                rule.mainClock.advanceTimeBy(16)
                Thread.sleep(10)
            }
            advance(100)
        } else {
            rule.waitUntil(30_000) { rule.onAllNodesWithTag("zoom-board").fetchSemanticsNodes().isNotEmpty() }
            rule.waitForIdle()
        }
    }

    private fun frame(boardTag: String): Frame {
        val view = rule.onNodeWithTag("zoom-board").fetchSemanticsNode()
        val board = rule.onNodeWithTag(boardTag).fetchSemanticsNode()
        return Frame(
            view.positionInRoot.x, view.positionInRoot.y, view.size.width.toFloat(), view.size.height.toFloat(),
            board.positionInRoot.x, board.positionInRoot.y, board.size.width.toFloat(), board.size.height.toFloat(),
        )
    }

    private fun zoomed() = rule.onAllNodesWithContentDescription(resetLabel).fetchSemanticsNodes().isNotEmpty()

    private fun hintShown() = rule.onAllNodesWithTag("zoom-hint").fetchSemanticsNodes().isNotEmpty()

    private fun advance(ms: Long) {
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
    }

    private fun openFrozen(game: GameId, settings: Settings) = open(game, settings, freeze = true)

    private fun hintPixels(): IntArray {
        val bitmap = rule.onNodeWithTag("zoom-hint").captureToImage().asAndroidBitmap()
        return IntArray(bitmap.width * bitmap.height).also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }
    }

    // ---- the default size changes nothing

    private fun opensWhole(game: GameId, boardTag: String) {
        open(game, Settings())
        assertFalse("zoomed", zoomed())
        assertFalse("hint", hintShown())
        val f = frame(boardTag)
        assertTrue(
            "the whole board is in view",
            f.bx >= f.vx - 1f && f.bx + f.bw <= f.vx + f.vw + 1f && f.by >= f.vy - 1f && f.by + f.bh <= f.vy + f.vh + 1f,
        )
    }

    @Test fun nonogramOpensWholeWithTheDefaultSize() = opensWhole(GameId.NONOGRAM, "nonogram-board")

    @Test fun kakuroOpensWholeWithTheDefaultSize() = opensWhole(GameId.KAKURO, "kakuro-board")

    @Test fun killerOpensWholeWithTheDefaultSize() = opensWhole(GameId.KILLER, "killer-board")

    @Test fun mahjongOpensWholeWithTheDefaultSize() {
        open(GameId.MAHJONG, Settings())
        assertFalse(zoomed())
        assertFalse(hintShown())
    }

    // ---- bigger pieces: zoomed in, at each game's own place

    /** The board's top-left corner, where the clues begin, sits at the corner of the view and the rest runs past the edges. */
    private fun opensAtTheTopLeft(game: GameId, boardTag: String) {
        open(game, big)
        assertTrue("zoomed", zoomed())
        val f = frame(boardTag)
        // 4 dp in from the viewport's corner (the test screen has two pixels to the dp), not in the
        // empty space a tall screen leaves above a squarish board.
        assertEquals("left edge", f.vx, f.bx, 24f)
        assertEquals("top edge", f.vy, f.by, 24f)
        assertTrue("the right side is out of view", f.bx + f.bw * 1.6f > f.vx + f.vw)
    }

    @Test fun nonogramOpensZoomedAtTheTopLeftWhereTheCluesAre() = opensAtTheTopLeft(GameId.NONOGRAM, "nonogram-board")

    @Test fun kakuroOpensZoomedAtTheTopLeftWhereTheCluesAre() = opensAtTheTopLeft(GameId.KAKURO, "kakuro-board")

    @Test fun killerOpensZoomedAtTheCenter() {
        open(GameId.KILLER, big)
        assertTrue(zoomed())
        val f = frame("killer-board")
        // Zoomed about the middle, so the middle of the board is still the middle of the view
        // (the board's size is the one it has before the zoom, hence the 1.6).
        assertEquals(f.viewCenterX, f.bx + f.bw * 1.6f / 2, f.vw * 0.05f)
        assertEquals(f.viewCenterY, f.by + f.bh * 1.6f / 2, f.vh * 0.05f)
        assertTrue("the left side is out of view", f.bx < f.vx)
    }

    @Test fun mahjongOpensZoomed() {
        open(GameId.MAHJONG, big)
        assertTrue(zoomed())
    }

    // ---- the hint

    @Test fun theHintShowsWhenTheZoomCameByItselfAndATapPutsItAway() {
        openFrozen(GameId.KAKURO, big)
        assertTrue(hintShown())
        rule.onNodeWithText(oneFingerText).assertExists()
        rule.onNodeWithTag("zoom-hint").performTouchInput { click(center) }
        advance(50)
        assertFalse("a tap puts it away", hintShown())
        assertTrue("and the board stays zoomed in", zoomed())
    }

    @Test fun theHintGoesAwayByItselfAfterAFewSeconds() {
        openFrozen(GameId.NONOGRAM, big)
        assertTrue(hintShown())
        advance(ZOOM_HINT_MILLIS / 2)
        assertTrue(hintShown())
        advance(ZOOM_HINT_MILLIS * 3)
        assertFalse(hintShown())
    }

    @Test fun mahjongShowsTheHintToo() {
        openFrozen(GameId.MAHJONG, big)
        assertTrue(hintShown())
    }

    @Test fun noHintWhenTheBoardIsNotZoomed() {
        openFrozen(GameId.KAKURO, Settings())
        assertFalse(hintShown())
    }

    // ---- the hint says what works: one finger, the clue numbers, or two fingers

    private val oneHandBig = Settings(pieceScale = 1.6f, pinchZoom = false)

    @Test fun killerSaysOneFingerWithPinchZoomOn() {
        openFrozen(GameId.KILLER, big)
        assertTrue(hintShown())
        rule.onNodeWithText(oneFingerText).assertExists()
        rule.onNodeWithText(twoFingersText).assertDoesNotExist()
    }

    @Test fun mahjongSaysOneFingerWithPinchZoomOn() {
        openFrozen(GameId.MAHJONG, big)
        assertTrue(hintShown())
        rule.onNodeWithText(oneFingerText).assertExists()
    }

    @Test fun theNonogramKeepsTwoFingersWithPinchZoomOn() {
        openFrozen(GameId.NONOGRAM, big)
        assertTrue(hintShown())
        rule.onNodeWithText(twoFingersText).assertExists()
    }

    @Test fun oneHandModeAlsoShowsTheHintForKakuroWithOneFinger() {
        openFrozen(GameId.KAKURO, oneHandBig)
        assertTrue(hintShown())
        rule.onNodeWithText(oneFingerText).assertExists()
    }

    @Test fun oneHandModeAlsoShowsTheHintForKillerWithOneFinger() {
        openFrozen(GameId.KILLER, oneHandBig)
        assertTrue(hintShown())
        rule.onNodeWithText(oneFingerText).assertExists()
    }

    @Test fun oneHandModeAlsoShowsTheHintForMahjongWithOneFinger() {
        openFrozen(GameId.MAHJONG, oneHandBig)
        assertTrue(hintShown())
        rule.onNodeWithText(oneFingerText).assertExists()
    }

    @Test fun oneHandModeNonogramHintSaysToDragTheNumbers() {
        openFrozen(GameId.NONOGRAM, oneHandBig)
        assertTrue(hintShown())
        rule.onNodeWithText(cluesText).assertExists()
        rule.onNodeWithText(twoFingersText).assertDoesNotExist()
        rule.onNodeWithText(oneFingerText).assertDoesNotExist()
    }

    @Test fun oneHandModeHintStillGoesAwayWithATapAndIsCounted() {
        val store = ChoiceStore(app)
        openFrozen(GameId.NONOGRAM, oneHandBig)
        assertEquals(1, store.zoomHintsShown("nonogram"))
        rule.onNodeWithTag("zoom-hint").performTouchInput { click(center) }
        advance(50)
        assertFalse(hintShown())
        assertTrue(zoomed())
    }

    /** The hand in the hint, alone on a dimmed screen: how many of its pixels are skin, for each gesture. */
    private fun skinPixels(kinds: List<HintKind>): List<Int> {
        var state by mutableStateOf(ZoomState(2f, hint = true, onePan = OneFingerPan.OFF, hintKind = kinds.first()))
        rule.setContent {
            MegaGamesTheme(Settings(motion = Motion.NONE)) { Box(Modifier.fillMaxSize()) { ZoomHint(state) } }
        }
        val skin = 0xFFFFE3C2.toInt()
        return kinds.map { kind ->
            state = ZoomState(2f, hint = true, onePan = OneFingerPan.OFF, hintKind = kind)
            rule.waitForIdle()
            hintPixels().count { it == skin }
        }
    }

    @Test fun theHandHasOneFingerOrTwoAccordingToTheGesture() {
        val (one, clues, two) = skinPixels(listOf(HintKind.ONE_FINGER, HintKind.CLUES, HintKind.TWO_FINGERS))
        assertTrue("a hand was drawn", one > 100)
        assertEquals("the clues gesture is also one finger", one, clues)
        assertTrue("two fingers show more hand than one ($one, $two)", two > one)
    }

    @Test fun theHintIsShownOnlyTheFirstFewTimesAGameOpensZoomed() {
        val store = ChoiceStore(app)
        repeat(ZOOM_HINT_STARTS - 1) { store.countZoomHint("killer") }
        openFrozen(GameId.KILLER, big)
        assertTrue("the last of its times", hintShown())
        assertEquals(ZOOM_HINT_STARTS, store.zoomHintsShown("killer"))
    }

    @Test fun afterThoseTimesTheBoardStillOpensZoomedButWithoutTheHint() {
        val store = ChoiceStore(app)
        repeat(ZOOM_HINT_STARTS) { store.countZoomHint("killer") }
        openFrozen(GameId.KILLER, big)
        assertFalse(hintShown())
        assertTrue(zoomed())
        // Another game keeps its own count.
        assertEquals(0, store.zoomHintsShown("kakuro"))
    }

    @Test fun theHintTextIsReadOutPolitely() {
        openFrozen(GameId.KAKURO, big)
        val node = rule.onNodeWithText(oneFingerText).fetchSemanticsNode()
        assertEquals(
            androidx.compose.ui.semantics.LiveRegionMode.Polite,
            node.config[androidx.compose.ui.semantics.SemanticsProperties.LiveRegion],
        )
    }

    @Test fun theHandMovesAcrossTheBoardUnlessMovementIsOff() {
        openFrozen(GameId.KAKURO, big.copy(motion = Motion.FULL))
        val before = hintPixels()
        advance(700)
        assertFalse("the hand moved", before.contentEquals(hintPixels()))
    }

    @Test fun withMovementOffTheHandStaysStill() {
        openFrozen(GameId.KAKURO, big.copy(motion = Motion.NONE))
        assertTrue(hintShown())
        rule.onNodeWithText(oneFingerText).assertExists()
        val before = hintPixels()
        advance(700)
        assertTrue("the hand did not move", before.contentEquals(hintPixels()))
    }
}
