package io.github.fershibli.megagames

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.ui.components.HintKind
import io.github.fershibli.megagames.ui.components.OneFingerPan
import io.github.fershibli.megagames.ui.components.ZoomState
import io.github.fershibli.megagames.ui.components.ZoomableBoard
import io.github.fershibli.megagames.ui.components.rememberZoomState
import io.github.fershibli.megagames.ui.components.zoomBoard
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** One-finger panning of a zoomed board is opt-in: other games drag pieces and cards with one finger. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class ZoomableBoardPanTest {
    @get:Rule val rule = createComposeRule()

    /** Drags one finger across a board that starts zoomed in. [seen] collects how far the game under it saw the drag go. */
    private fun dragOneFinger(zoom: ZoomState, panWithOneFinger: Boolean, seen: FloatArray): Offset {
        rule.setContent {
            MegaGamesTheme(Settings()) {
                ZoomableBoard(Modifier.size(300.dp).testTag("board"), zoom, panWithOneFinger = panWithOneFinger) {
                    Box(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            detectDragGestures { _, drag -> seen[0] += drag.x }
                        },
                    )
                }
            }
        }
        rule.waitForIdle()
        val before = zoom.offset
        rule.onNodeWithTag("board").performTouchInput {
            down(center)
            repeat(8) { moveTo(center + Offset(-(it + 1) * 10f, 0f)) }
            up()
        }
        rule.waitForIdle()
        return before
    }

    @Test
    fun byDefaultOneFingerDragsReachTheGameAndDoNotMoveTheBoard() {
        val zoom = ZoomState(2f)
        val seen = FloatArray(1)
        val before = dragOneFinger(zoom, panWithOneFinger = false, seen = seen)
        assertTrue(zoom.isZoomed)
        assertTrue("the game gets the drag", seen[0] < -1f)
        assertEquals(before, zoom.offset)
    }

    @Test
    fun whenAskedAZoomedBoardFollowsOneFingerAndTheGameDoesNotSeeIt() {
        val zoom = ZoomState(2f)
        val seen = FloatArray(1)
        val before = dragOneFinger(zoom, panWithOneFinger = true, seen = seen)
        // Dragging left shows more of the right side, so the offset goes further negative.
        assertTrue("the board moved", zoom.offset.x < before.x - 40f)
        assertEquals(before.y, zoom.offset.y, 0.001f)
        assertEquals(0f, seen[0], 0.001f)
    }

    @Test
    fun atNormalSizeOneFingerDragsStayWithTheGameEvenWhenPanIsOn() {
        val zoom = ZoomState()
        val seen = FloatArray(1)
        val before = dragOneFinger(zoom, panWithOneFinger = true, seen = seen)
        assertEquals(before, zoom.offset)
        assertTrue("the game gets the drag", seen[0] < -1f)
    }

    // ---- OneFingerPan.OUTSIDE: a drag that starts outside the play area moves the board

    private var lastZoom: ZoomState? = null

    /** A 300 dp board whose play area is everything but its upper left third; a drag there belongs to the game. */
    private fun dragFrom(start: Offset, seen: FloatArray, tapped: IntArray = IntArray(1)): Offset {
        val zoom = ZoomState(2f, onePan = OneFingerPan.OUTSIDE)
        rule.setContent {
            MegaGamesTheme(Settings()) {
                ZoomableBoard(Modifier.size(300.dp).testTag("board"), zoom) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .zoomBoard(zoom) { size ->
                                Rect(size.width / 3f, size.height / 3f, size.width.toFloat(), size.height.toFloat())
                            }
                            .pointerInput(Unit) { detectDragGestures { _, drag -> seen[0] += drag.x } }
                            .pointerInput(Unit) { detectTapGestures { tapped[0]++ } },
                    )
                }
            }
        }
        rule.waitForIdle()
        val before = zoom.offset
        rule.onNodeWithTag("board").performTouchInput {
            down(start)
            repeat(8) { moveTo(start + Offset(-(it + 1) * 10f, 0f)) }
            up()
        }
        rule.waitForIdle()
        lastZoom = zoom
        return before
    }

    @Test
    fun aDragStartingOutsideThePlayAreaMovesTheBoardAndTheGameDoesNotSeeIt() {
        val seen = FloatArray(1)
        val tapped = IntArray(1)
        // Zoomed 2x about the top left of the viewport, the board's upper left third is its top left 200 px.
        val before = dragFrom(Offset(70f, 70f), seen, tapped)
        val zoom = lastZoom!!
        assertTrue("the board moved", zoom.offset.x < before.x - 40f)
        assertEquals(0f, seen[0], 0.001f)
        assertEquals("a drag never also taps", 0, tapped[0])
    }

    @Test
    fun aDragStartingInThePlayAreaStaysWithTheGame() {
        val seen = FloatArray(1)
        val before = dragFrom(Offset(280f, 280f), seen)
        assertEquals(before, lastZoom!!.offset)
        assertTrue("the game gets the drag", seen[0] < -1f)
    }

    @Test
    fun aTapOutsideThePlayAreaStillReachesTheGame() {
        val tapped = IntArray(1)
        val zoom = ZoomState(2f, onePan = OneFingerPan.OUTSIDE)
        rule.setContent {
            MegaGamesTheme(Settings()) {
                ZoomableBoard(Modifier.size(300.dp).testTag("board"), zoom) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .zoomBoard(zoom) { size -> Rect(size.width / 3f, size.height / 3f, size.width.toFloat(), size.height.toFloat()) }
                            .pointerInput(Unit) { detectTapGestures { tapped[0]++ } },
                    )
                }
            }
        }
        rule.waitForIdle()
        val before = zoom.offset
        rule.onNodeWithTag("board").performTouchInput { click(Offset(70f, 70f)) }
        rule.waitForIdle()
        assertEquals(1, tapped[0])
        assertEquals(before, zoom.offset)
    }

    @Test
    fun withoutAPlayAreaOutsideNeverMovesTheBoard() {
        val zoom = ZoomState(2f, onePan = OneFingerPan.OUTSIDE)
        val seen = FloatArray(1)
        rule.setContent {
            MegaGamesTheme(Settings()) {
                ZoomableBoard(Modifier.size(300.dp).testTag("board"), zoom) {
                    Box(Modifier.fillMaxSize().zoomBoard(zoom).pointerInput(Unit) { detectDragGestures { _, d -> seen[0] += d.x } })
                }
            }
        }
        rule.waitForIdle()
        val before = zoom.offset
        rule.onNodeWithTag("board").performTouchInput {
            down(center)
            repeat(8) { moveTo(center + Offset(-(it + 1) * 10f, 0f)) }
            up()
        }
        rule.waitForIdle()
        assertEquals(before, zoom.offset)
        assertTrue(seen[0] < -1f)
    }

    // ---- which gesture the hint shows

    private fun kindFor(pinch: Boolean, pan: OneFingerPan): Pair<HintKind, Boolean> {
        lateinit var zoom: ZoomState
        rule.setContent {
            MegaGamesTheme(Settings(pinchZoom = pinch)) {
                zoom = rememberZoomState(2f, hintKey = "pan-test", onePan = pan)
                ZoomableBoard(Modifier.size(200.dp), zoom) { Box(Modifier.fillMaxSize()) }
            }
        }
        rule.waitForIdle()
        return zoom.hintKind to zoom.hintVisible
    }

    @Test
    fun gamesPlayedByTapsHintOneFingerWithPinchZoomOn() {
        assertEquals(HintKind.ONE_FINGER to true, kindFor(pinch = true, OneFingerPan.ANYWHERE))
    }

    @Test
    fun gamesPlayedByTapsHintOneFingerInOneHandMode() {
        assertEquals(HintKind.ONE_FINGER to true, kindFor(pinch = false, OneFingerPan.ANYWHERE))
    }

    @Test
    fun theNonogramHintsTwoFingersWithPinchZoom() {
        assertEquals(HintKind.TWO_FINGERS to true, kindFor(pinch = true, OneFingerPan.OUTSIDE))
    }

    @Test
    fun theNonogramHintsTheCluesInOneHandMode() {
        assertEquals(HintKind.CLUES to true, kindFor(pinch = false, OneFingerPan.OUTSIDE))
    }

    @Test
    fun aGameWithoutOneFingerPanHintsTwoFingersWithPinchZoom() {
        assertEquals(HintKind.TWO_FINGERS to true, kindFor(pinch = true, OneFingerPan.OFF))
    }

    @Test
    fun aGameWithoutOneFingerPanHasNothingToHintWhenPinchZoomIsOff() {
        assertEquals(false, kindFor(pinch = false, OneFingerPan.OFF).second)
    }
}
