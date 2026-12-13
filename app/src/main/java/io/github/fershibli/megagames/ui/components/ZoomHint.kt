package io.github.fershibli.megagames.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.rememberChoiceStore
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.pixelArt
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.spec
import io.github.fershibli.megagames.ui.theme.wait
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/** A board that opens zoomed in by itself shows its hint this many times per game, then stops. */
const val ZOOM_HINT_STARTS = 3

/** How long the hint stays when nobody touches the screen (stretched or shortened by the pace). */
const val ZOOM_HINT_MILLIS = 7_000L

/** One slide of the hand across the board, and the rest before it starts again. */
private const val SLIDE_MILLIS = 1_600
private const val REST_MILLIS = 600L

/** A hand and the column of its fingertip (the middle of the fingers), which is what lands on the path. */
private class Hand(val art: PixelArt, val tipColumn: Float)

/** One finger (the index), the way a board is moved where one finger is enough. */
private val oneFinger = Hand(
    pixelArt(
        "o=2B2622 s=FFE3C2 d=E3B98F",
        "..ooo........",
        ".ossso.......",
        ".ossso.......",
        ".ossso.......",
        ".ossso.......",
        ".ossso.......",
        "ooossssssssso",
        "ossdsssdsssso",
        "osssssssssso.",
        ".ossssssssso.",
        ".ossssssssso.",
        "..osssssssso.",
        "..ossssssso..",
        "..ooooooooo..",
    ),
    tipColumn = 3.5f,
)

/** Two fingers (index and middle) held together, the way the board is moved. */
private val twoFingers = Hand(pixelArt(
    "o=2B2622 s=FFE3C2 d=E3B98F",
    "..ooo.ooo....",
    ".osssosssso..",
    ".osssosssso..",
    ".osssosssso..",
    ".osssosssso..",
    ".osssosssso..",
    "ooossssssssso",
    "ossdsssdsssso",
    "osssssssssso.",
    ".ossssssssso.",
    ".ossssssssso.",
    "..osssssssso.",
    "..ossssssso..",
    "..ooooooooo..",
), tipColumn = 6.5f)

/**
 * Dims the board and shows a small hand dragging across it, with a line saying so: two fingers, one
 * finger, or (where the game itself reads one-finger drags) one finger on the clue numbers, which
 * are left undimmed because they are what that finger grabs. It
 * is shown when the board opened zoomed in by itself, so the person knows the rest is one drag
 * away. A touch anywhere (or moving the board) puts it away, and so does the time running out; the
 * touch that puts it away does not reach the game.
 */
@Composable
internal fun BoxScope.ZoomHint(state: ZoomState) {
    val motion = currentMotion
    val pace = currentPace
    val store = rememberChoiceStore()
    val slide = remember { Animatable(0.5f) }

    LaunchedEffect(Unit) {
        state.hintKey?.let { store.countZoomHint(it) }
        pace.wait(ZOOM_HINT_MILLIS)
        state.dismissHint()
    }
    // Moving or zooming the board by hand is also an answer.
    LaunchedEffect(state) {
        // The first view to count is the one after the board moved its corner into place.
        snapshotFlow { if (state.cornerPending) null else state.scale to state.offset }.filterNotNull().drop(1).first()
        state.dismissHint()
    }
    // With movement off the hand stays still, halfway along its path.
    if (motion != Motion.NONE) {
        LaunchedEffect(motion) {
            val cycle = SLIDE_MILLIS * motion.duration + REST_MILLIS
            repeat((ZOOM_HINT_MILLIS / cycle).roundToInt() + 1) {
                slide.snapTo(0f)
                slide.animateTo(1f, motion.spec(SLIDE_MILLIS, LinearEasing))
                pace.wait(REST_MILLIS)
            }
        }
    }

    Box(
        Modifier
            .matchParentSize()
            .testTag("zoom-hint")
            .pointerInput(Unit) {
                awaitEachGesture {
                    // Takes the touch that dismisses it, but only before the board's own gestures
                    // look at it from above (pinch and pan still work through the dimming).
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                    down.consume()
                    state.dismissHint()
                }
            },
    ) {
        val kind = state.hintKind
        Canvas(Modifier.fillMaxSize()) {
            // Read here so the picture follows the board when it moves its corner into place.
            state.offset
            state.scale
            val dim = Color.Black.copy(alpha = 0.6f)
            val play = if (kind == HintKind.CLUES) state.playAreaInViewport() else null
            // The play area is the part that stays dimmed, so what the finger grabs stays in view.
            if (play != null) clipRect(play.left, play.top, play.right, play.bottom) { drawRect(dim) } else drawRect(dim)
            // The path runs from the lower right to the upper left: dragging that way brings the
            // right and the bottom of a zoomed-in board into view.
            var from = Offset(size.width * 0.66f, size.height * 0.52f)
            var to = Offset(size.width * 0.34f, size.height * 0.30f)
            if (play != null && play.top > 40.dp.toPx()) {
                // Along the clues above the grid, a little upwards (the corner moves the same way).
                val y = play.top * 0.55f
                from = Offset(size.width * 0.66f, y)
                to = Offset(size.width * 0.34f, y - play.top * 0.15f)
            }
            val hand = if (kind == HintKind.TWO_FINGERS) twoFingers else oneFinger
            val px = 5.dp.toPx()
            val dot = px * 1.2f
            for (i in 0..6) {
                val at = from + (to - from) * (i / 6f)
                drawRect(Color.White.copy(alpha = 0.55f), Offset(at.x - dot / 2, at.y - dot / 2), Size(dot, dot))
            }
            val t = slide.value
            val at = from + (to - from) * t
            // Pixels land on whole squares, so the hand never blurs.
            val left = (at.x / px).roundToInt() * px - hand.tipColumn * px
            val top = (at.y / px).roundToInt() * px
            hand.art.draw(this, left, top, px)
        }
        StatusPill(
            stringResource(
                when (kind) {
                    HintKind.TWO_FINGERS -> R.string.zoom_hint
                    HintKind.ONE_FINGER -> R.string.zoom_hint_one
                    HintKind.CLUES -> R.string.zoom_hint_clues
                },
            ),
            Modifier
                .align(Alignment.BottomCenter)
                // Clear of the reset button in the corner.
                .padding(start = 16.dp, end = 16.dp, bottom = 72.dp)
                // Read out when it appears, without interrupting what is being said.
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        )
    }
}
