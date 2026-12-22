package io.github.fershibli.megagames

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.ui.components.ZoomState
import io.github.fershibli.megagames.ui.components.ZoomableBoard
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A board larger than its viewport may be dragged a little past its edges when the game asks for
 * it (the farm), so what lies at an edge can always come out from under the button in the corner.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class ZoomableBoardOverscrollTest {
    @get:Rule val rule = createComposeRule()

    /** A 300 dp viewport (600 px) over a 900 px board. */
    private fun show(zoom: ZoomState, overscroll: Dp, board: IntSize = IntSize(900, 900)) {
        rule.setContent {
            MegaGamesTheme(Settings()) {
                ZoomableBoard(Modifier.size(300.dp).testTag("board"), zoom, panWithOneFinger = true, board = board, overscroll = overscroll) {
                    Box(Modifier.fillMaxSize())
                }
            }
        }
        rule.waitForIdle()
    }

    /** Drags one finger by [step] a few times, far enough to reach the board's limit. */
    private fun dragFar(step: Offset) {
        repeat(4) {
            rule.onNodeWithTag("board").performTouchInput {
                down(center)
                repeat(8) { moveTo(center + step * ((it + 1) / 8f)) }
                up()
            }
            rule.waitForIdle()
        }
    }

    @Test
    fun withoutOverscrollTheBoardStopsAtItsEdges() {
        val zoom = ZoomState()
        show(zoom, 0.dp)
        dragFar(Offset(-250f, -250f))
        assertEquals(Offset(-300f, -300f), zoom.offset)
        dragFar(Offset(250f, 250f))
        assertEquals(Offset.Zero, zoom.offset)
    }

    @Test
    fun withOverscrollTheBoardGoesPastEveryEdgeByMoreThanTheButton() {
        val zoom = ZoomState()
        show(zoom, 40.dp)
        dragFar(Offset(-250f, -250f))
        val button = rule.onNodeWithTag("zoom-home").fetchSemanticsNode().boundsInRoot.height
        // Past the right and bottom edges: at least the button's height (with its padding) more than without.
        assertTrue("${zoom.offset} button $button", zoom.offset.x < -300f - button - 16f && zoom.offset.y < -300f - button - 16f)
        // ...and not without end.
        assertTrue("${zoom.offset}", zoom.offset.x > -300f - 400f && zoom.offset.y > -300f - 400f)
        dragFar(Offset(250f, 250f))
        assertTrue("${zoom.offset}", zoom.offset.x > button + 16f && zoom.offset.y > button + 16f)
        assertTrue("${zoom.offset}", zoom.offset.x < 400f && zoom.offset.y < 400f)
    }

    @Test
    fun aBoardThatFitsAndIsNotZoomedStillDoesNotMove() {
        val zoom = ZoomState()
        show(zoom, 40.dp, board = IntSize(600, 600))
        dragFar(Offset(-250f, -250f))
        assertEquals(Offset.Zero, zoom.offset)
    }
}
