package io.github.fershibli.megagames.ui.components

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.OneHandZoom
import io.github.fershibli.megagames.core.rememberChoiceStore
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.ui.theme.currentHaptics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Where a board that opens zoomed in is looking: the point of the viewport that stays put when the
 * zoom is applied, as a fraction of its width and height.
 */
enum class ZoomAnchor(internal val x: Float, internal val y: Float) {
    /** The middle of the board (the default). */
    CENTER(0.5f, 0.5f),

    /** The top-left corner, for boards that keep their clues along the top and the left. */
    TOP_LEFT(0f, 0f),
}

/** Whether, and where, one finger moves a zoomed-in board. */
enum class OneFingerPan {
    /** Never: the game uses one-finger drags, and the board moves with two fingers. */
    OFF,

    /** Anywhere on the board: the game is played by taps only. */
    ANYWHERE,

    /**
     * Only a drag that starts outside the game's play area (see [Modifier.zoomBoard]): the clue
     * numbers or the margins. A drag that starts on the play area still belongs to the game.
     */
    OUTSIDE,
}

/** What the "drag to see the rest" hint says and shows. */
enum class HintKind { TWO_FINGERS, ONE_FINGER, CLUES }

/**
 * Zoom/pan state of a game board. Offsets are in viewport pixels, scale is 1x..[MAX_SCALE]: a board
 * never gets smaller than it opens. A board may also be larger than its viewport (see
 * [ZoomableBoard]'s `board`): it then rests at its home position and scrolls at any zoom.
 */
@Stable
class ZoomState(
    /** Zoom to show once the board's size is known (1 = the whole board). */
    private val initial: Float = 1f,
    /** Where the board looks when it opens at [initial]. */
    private val anchor: ZoomAnchor = ZoomAnchor.CENTER,
    /** Whether to show the "drag to see the rest" hint when the zoom is applied by itself. */
    private val hint: Boolean = false,
    /** How one finger moves the board once it is zoomed in. */
    internal val onePan: OneFingerPan = OneFingerPan.OFF,
    /** Which gesture the hint shows. */
    internal val hintKind: HintKind = HintKind.TWO_FINGERS,
) {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set
    internal var viewport: IntSize = IntSize.Zero
        set(value) {
            val first = field == IntSize.Zero
            val wasHome = !first && atHome()
            field = value
            if (wasHome || first) offset = home
            // The first time the board is measured, start at the initial zoom, at its anchor.
            if (first && initial > 1.01f && value != IntSize.Zero) {
                zoomAt(Offset(value.width * anchor.x, value.height * anchor.y), initial)
                hintVisible = hint
                cornerPending = anchor == ZoomAnchor.TOP_LEFT
            }
        }

    internal var viewportCoords: LayoutCoordinates? = null

    /** The board's own size when it is larger than the viewport ([IntSize.Zero]: the viewport's). */
    private var board: IntSize = IntSize.Zero

    /** Where a board larger than the viewport rests, as fractions of the room it has (0: left or top, 1: right or bottom). */
    private var restX = 0f
    private var restY = 0f

    private val boardSize: IntSize get() = if (board == IntSize.Zero) viewport else board

    /**
     * How far past each edge of the board, in pixels, it may be moved once it can move at all (see
     * [ZoomableBoard]'s `overscroll`): room for the last row or column to come out from under the
     * button in the corner. 0 keeps the board's edges at the viewport's.
     */
    internal var overscroll = 0f

    /** The offset of the board at rest (at 1x): a board larger than the viewport shows the part it rests on. */
    private val home: Offset
        get() = Offset(
            minOf(0, viewport.width - boardSize.width) * restX,
            minOf(0, viewport.height - boardSize.height) * restY,
        )

    private fun atHome() = !isZoomed && (offset - home).getDistance() < HOME_SLACK

    /**
     * Sets the board's size ([size] in pixels, or [IntSize.Zero] for the viewport's) and where it
     * rests ([x], [y], see [restX]). A board at rest stays at rest (a farm that grows keeps showing
     * its home); a board the player moved keeps its place.
     */
    internal fun setBoard(size: IntSize, x: Float, y: Float) {
        if (size == board && x == restX && y == restY) return
        val wasHome = atHome()
        board = size
        restX = x
        restY = y
        if (viewport != IntSize.Zero) offset = if (wasHome) home else clamp(offset, scale)
    }

    /** Whether one finger or two can move the board: it is zoomed in, or larger than its viewport. */
    internal val canPan: Boolean get() = isZoomed || boardSize.width > viewport.width || boardSize.height > viewport.height

    /** True once the player moved the board away from its home (scrolled or zoomed in). */
    val isMoved: Boolean get() = !atHome()

    /** Where the board really is inside the viewport (see [Modifier.zoomBoard]). */
    internal var boardCoords: LayoutCoordinates? = null

    /** The part of the board where drags are the game's own, in the board's pixels (see [Modifier.zoomBoard]). */
    internal var playArea: ((IntSize) -> Rect)? = null

    /** The play area, where it is on the viewport right now. */
    internal fun playAreaInViewport(): Rect? {
        val view = viewportCoords?.takeIf { it.isAttached } ?: return null
        val board = boardCoords?.takeIf { it.isAttached } ?: return null
        val area = playArea?.invoke(board.size) ?: return null
        return Rect(view.localPositionOf(board, area.topLeft), view.localPositionOf(board, area.bottomRight))
    }

    /** Whether a touch that lands at [at] (viewport pixels) is one that moves the board with one finger. */
    internal fun grips(pan: OneFingerPan, at: Offset): Boolean = when (pan) {
        OneFingerPan.OFF -> false
        OneFingerPan.ANYWHERE -> true
        OneFingerPan.OUTSIDE -> {
            val view = viewportCoords?.takeIf { it.isAttached }
            val board = boardCoords?.takeIf { it.isAttached }
            val area = board?.let { playArea?.invoke(it.size) }
            if (view == null || board == null || area == null) false else !area.contains(board.localPositionOf(view, at))
        }
    }

    /** A board that opens at [ZoomAnchor.TOP_LEFT] still has to move its own corner to the viewport's. */
    internal var cornerPending by mutableStateOf(false)
        private set

    /**
     * A board rarely fills its viewport (a square board on a tall screen has room above and below),
     * so the viewport's top-left corner may be empty. Once both are on screen, moves the board's own
     * top-left corner, [margin] pixels in, to the viewport's. Only before the player moved the view.
     */
    internal fun alignToBoardCorner(margin: Float) {
        if (!cornerPending) return
        val view = viewportCoords?.takeIf { it.isAttached } ?: return
        val board = boardCoords?.takeIf { it.isAttached } ?: return
        cornerPending = false
        val delta = board.positionInRoot() - view.positionInRoot() - Offset(margin, margin)
        offset = clamp(offset - delta, scale)
    }

    /** True while the "drag to see the rest" hint is on screen: the zoom was applied by itself, not by the player. */
    var hintVisible by mutableStateOf(false)
        private set

    /** The game this state belongs to, for counting how often its hint was shown. */
    internal var hintKey: String? = null

    fun dismissHint() {
        hintVisible = false
    }

    val isZoomed: Boolean get() = scale > 1.01f

    /** Back to the home position at 1x. */
    fun reset() {
        cornerPending = false
        scale = 1f
        offset = home
    }

    /** Zooms to [newScale] keeping the viewport point [focus] fixed under the finger. */
    fun zoomAt(focus: Offset, newScale: Float) {
        cornerPending = false
        val target = newScale.coerceIn(1f, MAX_SCALE)
        val ratio = target / scale
        offset = clamp(focus - (focus - offset) * ratio, target)
        scale = target
    }

    fun panBy(delta: Offset) {
        cornerPending = false
        offset = clamp(offset + delta, scale)
    }

    /** One-hand "double tap" zoom: 1x -> 2x -> 3x -> back to 1x. */
    fun step(focus: Offset) = when {
        scale >= 2.9f -> reset()
        scale >= 1.9f -> zoomAt(focus, 3f)
        else -> zoomAt(focus, 2f)
    }

    private fun clamp(o: Offset, s: Float): Offset {
        val moves = s > 1.01f || boardSize.width > viewport.width || boardSize.height > viewport.height
        val extra = if (moves) overscroll else 0f
        val minX = minOf(0f, viewport.width - boardSize.width * s) - extra
        val minY = minOf(0f, viewport.height - boardSize.height * s) - extra
        return Offset(o.x.coerceIn(minX, extra), o.y.coerceIn(minY, extra))
    }

    companion object {
        const val MAX_SCALE = 4f

        /** How close to its home, in pixels, a board still counts as at home. */
        private const val HOME_SLACK = 1f
    }
}

/**
 * A [ZoomState] that opens at [initial] looking at [anchor]. With [hintKey] (the game's key),
 * a board that opens zoomed in shows the "drag to see the rest" hint, only for the first
 * [ZOOM_HINT_STARTS] times that game does so.
 */
/**
 * Marks the board inside a [ZoomableBoard]: a board that opens at [ZoomAnchor.TOP_LEFT] starts at its
 * own top-left corner, not at the corner of the empty space around it. With [playArea] (given the
 * board's size, the part where the game reads drags), a state with [OneFingerPan.OUTSIDE] moves the
 * board by a drag that starts anywhere else.
 */
fun Modifier.zoomBoard(state: ZoomState, playArea: ((IntSize) -> Rect)? = null): Modifier {
    state.playArea = playArea
    return onGloballyPositioned { state.boardCoords = it }
}

@Composable
fun rememberZoomState(
    initial: Float = 1f,
    anchor: ZoomAnchor = ZoomAnchor.CENTER,
    hintKey: String? = null,
    onePan: OneFingerPan = OneFingerPan.OFF,
): ZoomState {
    val store = rememberChoiceStore()
    val pinch = LocalSettings.current.pinchZoom
    // The hint shows the gesture that works: one finger where the game is played by taps, the
    // clue numbers where one finger plays, two fingers otherwise (and nothing when none works).
    val kind = when {
        onePan == OneFingerPan.ANYWHERE -> HintKind.ONE_FINGER
        onePan == OneFingerPan.OUTSIDE && !pinch -> HintKind.CLUES
        else -> HintKind.TWO_FINGERS
    }
    val canMove = pinch || onePan != OneFingerPan.OFF
    return remember {
        ZoomState(
            initial, anchor, hint = hintKey != null && canMove && store.zoomHintsShown(hintKey) < ZOOM_HINT_STARTS,
            onePan = onePan, hintKind = kind,
        ).also { it.hintKey = hintKey }
    }
}

/**
 * Wraps a game board and adds the zoom gestures configured in Settings:
 *
 * - Two-finger mode (default): pinch to zoom, drag with two fingers to move.
 * - One-hand mode, "double tap": double tap zooms in steps (1x, 2x, 3x, back to 1x);
 *   double tap and drag moves the view.
 * - One-hand mode, "press & rotate": touch and hold, then draw circles (clockwise zooms in,
 *   counter-clockwise zooms out); double tap and drag moves the view; double tap resets.
 *
 * Single-finger taps and drags always reach the game underneath, so the games themselves never
 * need to know about zoom. Coordinates inside [content] are already transformed.
 *
 * With [panWithOneFinger] or the state's [OneFingerPan] (off by default, because most games drag
 * pieces or cards with one finger), a zoomed-in board is also moved by dragging one finger: once the finger travels more
 * than the touch slop the drag belongs to the board and the game never sees it, so it can't
 * also count as a tap. A touch that stays within the slop is still a tap, and at normal size
 * nothing changes.
 *
 * With [board] (in pixels, larger than the viewport) the board is that size and scrolls: it rests
 * at the top, at [restX] of the way across the room it has (0: its left edge at the viewport's left,
 * 0.5: centered, 1: its right edge at the viewport's right), scrolls by the
 * same gestures as a zoomed-in board even at 1x, and once it has been moved a button brings it back
 * to that position. It never zooms out past 1x.
 *
 * With [overscroll] (0 by default), a board that can move (zoomed in, or larger than the viewport)
 * moves that much past each of its edges, and at least the height of the button in the corner, so
 * whatever lies under that button can always be brought out and touched.
 */
@Composable
fun ZoomableBoard(
    modifier: Modifier = Modifier,
    state: ZoomState = rememberZoomState(),
    panWithOneFinger: Boolean = false,
    board: IntSize? = null,
    restX: Float = 0f,
    overscroll: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val settings = LocalSettings.current
    val haptics = LocalHapticFeedback.current
    val boardHaptics = currentHaptics
    val twoFinger = settings.pinchZoom
    val oneHand = settings.oneHand
    val oneHandMode = settings.oneHandZoom
    val pan = if (panWithOneFinger) OneFingerPan.ANYWHERE else state.onePan
    val density = LocalDensity.current
    // The button in the corner, when one shows: its height and the space around it.
    var buttonPx by remember { mutableFloatStateOf(0f) }
    val extraPx = if (overscroll > 0.dp) maxOf(with(density) { (overscroll + BUTTON_ROOM).toPx() }, buttonPx + with(density) { BUTTON_ROOM.toPx() }) else 0f
    SideEffect {
        state.overscroll = extraPx
        state.setBoard(board ?: IntSize.Zero, restX.coerceIn(0f, 1f), 0f)
    }
    Box(
        modifier
            .clipToBounds()
            .testTag("zoom-board")
            .onSizeChanged { state.viewport = it }
            .onGloballyPositioned { state.viewportCoords = it }
            .pointerInput(twoFinger, oneHand, oneHandMode, pan) {
                zoomGestures(state, twoFinger, oneHand, oneHandMode, pan, haptics)
            },
    ) {
        // Boards are drawn and touched in left-to-right coordinates, even when the screens read
        // right to left (Arabic): only the text around them follows the language.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                Modifier
                    .fillMaxSize()
                    // A board larger than the viewport is laid out at its own size, from the top left.
                    .then(
                        if (board == null) Modifier else Modifier.layout { measurable, constraints ->
                            val placeable = measurable.measure(Constraints.fixed(board.width, board.height))
                            layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                        },
                    )
                    // A light tick under the finger on every touch of the board (moves group).
                    .pointerInput(boardHaptics) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            boardHaptics.move()
                        }
                    }
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = state.scale
                        scaleY = state.scale
                        translationX = state.offset.x
                        translationY = state.offset.y
                    },
                content = content,
            )
        }
        if (state.cornerPending) {
            val margin = with(LocalDensity.current) { 4.dp.toPx() }
            // Let the first frame lay the board out and zoom it, then move its corner into place.
            LaunchedEffect(state) {
                withFrameNanos { }
                withFrameNanos { }
                state.alignToBoardCorner(margin)
            }
        }
        if (state.hintVisible) ZoomHint(state)
        val corner = if (settings.leftHanded) AbsoluteAlignment.BottomLeft else AbsoluteAlignment.BottomRight
        if (state.isZoomed) {
            RoundIconButton(
                AppIcon.ZOOM_RESET, stringResource(R.string.zoom_reset), { state.reset() },
                Modifier.align(corner).padding(8.dp).onSizeChanged { buttonPx = it.height.toFloat() },
                size = 48.dp, filled = true,
            )
        } else if (state.isMoved) {
            // A board larger than its viewport, scrolled at its normal size: one tap brings it back.
            BigButton(
                stringResource(R.string.zoom_home), { state.reset() },
                Modifier.align(corner).padding(8.dp).heightIn(min = 48.dp).onSizeChanged { buttonPx = it.height.toFloat() }.testTag("zoom-home"),
                icon = AppIcon.ZOOM_RESET, compact = true,
            )
        }
    }
}

private enum class Mode { NONE, MULTI, ROTATE }

/** Room kept around the corner button when the board moves past its edges: the button's padding and a little more. */
private val BUTTON_ROOM = 16.dp

/** Touches starting this close to a side edge never count as half of a pinch. */
private val EDGE_IGNORED = 24.dp

/** A pinch's second finger comes down within this time of the first one. */
private const val PINCH_WINDOW_MS = 300L

private suspend fun PointerInputScope.zoomGestures(
    state: ZoomState,
    twoFinger: Boolean,
    oneHand: Boolean,
    oneHandMode: OneHandZoom,
    pan: OneFingerPan,
    haptics: HapticFeedback,
) {
    var lastTapUp = 0L
    var lastTapPos = Offset.Zero
    val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
    val slop = viewConfiguration.touchSlop
    val rotateRadius = 28.dp.toPx()
    // A touch that starts this close to the left or right edge is the side of a finger or the
    // palm holding the phone, never half of a pinch.
    val edge = EDGE_IGNORED.toPx()

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

        // Second tap of a double tap (one-hand mode): we own the whole gesture.
        if (oneHand && down.uptimeMillis - lastTapUp < doubleTapTimeout &&
            (down.position - lastTapPos).getDistance() < slop * 4
        ) {
            down.consume()
            lastTapUp = 0L
            var panning = false
            var last = down.position
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    change.consume()
                    if (!panning) {
                        if (oneHandMode == OneHandZoom.DOUBLE_TAP) state.step(down.position) else state.reset()
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    break
                }
                if (!panning && (change.position - down.position).getDistance() > slop) panning = true
                if (panning) state.panBy(change.position - last)
                last = change.position
                change.consume()
            }
            return@awaitEachGesture
        }

        // Whether this touch began where one finger moves the board (decided once, where it began).
        val gripped = pan != OneFingerPan.OFF && state.grips(pan, down.position)
        var mode = Mode.NONE
        var moved = false
        var panning = false
        // Pointers that can't be half of a pinch: at the edge, or down too late (see below).
        val ignored = HashSet<PointerId>()
        fun atEdge(p: Offset) = p.x < edge || p.x > size.width - edge
        if (atEdge(down.position)) ignored += down.id
        var spreadStart = 0f
        var centroidStart = Offset.Zero
        var pinchSeen = false
        var lastAngle: Float? = null
        var anchor = down.position
        val longPressAt = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
        val wantsRotate = oneHand && oneHandMode == OneHandZoom.PRESS_ROTATE

        while (true) {
            val waitForLongPress = wantsRotate && mode == Mode.NONE && !moved
            val event = if (waitForLongPress) {
                val remaining = (longPressAt - SystemClock.uptimeMillis()).coerceAtLeast(1L)
                withTimeoutOrNull(remaining) { awaitPointerEvent(PointerEventPass.Initial) }
            } else {
                awaitPointerEvent(PointerEventPass.Initial)
            }
            if (event == null) {
                mode = Mode.ROTATE
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                continue
            }
            // A second finger is half of a pinch only if it comes down almost together with the
            // first one, before that one started dragging a card or a piece, and away from the edges.
            for (c in event.changes) if (c.pressed && !c.previousPressed && c.id != down.id) {
                if (atEdge(c.position) || moved || c.uptimeMillis - down.uptimeMillis > PINCH_WINDOW_MS) ignored += c.id
            }
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) {
                if (mode == Mode.NONE && !moved) {
                    lastTapUp = event.changes.first().uptimeMillis
                    lastTapPos = event.changes.first().position
                }
                if (mode != Mode.NONE || panning) event.changes.forEach { it.consume() }
                break
            }
            val fingers = pressed.filter { it.id !in ignored }
            if (twoFinger && fingers.size >= 2 && mode != Mode.ROTATE) {
                val (a, b) = fingers
                val spread = (a.position - b.position).getDistance()
                val centroid = (a.position + b.position) / 2f
                if (mode != Mode.MULTI) {
                    // Zoom only once the two fingers clearly spread, pinch or move together;
                    // until then the touches stay with the game.
                    if (!pinchSeen) {
                        pinchSeen = true
                        spreadStart = spread
                        centroidStart = centroid
                    }
                    if (abs(spread - spreadStart) < slop * 2 && (centroid - centroidStart).getDistance() < slop * 2) continue
                    mode = Mode.MULTI
                }
                val previousSpread = (a.previousPosition - b.previousPosition).getDistance()
                val previousCentroid = (a.previousPosition + b.previousPosition) / 2f
                if (previousSpread > 0f && spread != previousSpread) state.zoomAt(centroid, state.scale * spread / previousSpread)
                val pan = centroid - previousCentroid
                if (pan != Offset.Zero) state.panBy(pan)
                event.changes.forEach { it.consume() }
                continue
            }
            if (mode == Mode.MULTI) {
                event.changes.forEach { it.consume() }
                continue
            }
            if (mode == Mode.ROTATE) {
                val p = pressed.first().position
                val v = p - anchor
                if (v.getDistance() > rotateRadius) {
                    val angle = atan2(v.y, v.x)
                    lastAngle?.let { prev ->
                        var d = angle - prev
                        if (d > PI) d -= (2 * PI).toFloat()
                        if (d < -PI) d += (2 * PI).toFloat()
                        state.zoomAt(anchor, state.scale * exp(d * 0.35f))
                    }
                    lastAngle = angle
                }
                event.changes.forEach { it.consume() }
                continue
            }
            val first = pressed.first()
            val own = pressed.firstOrNull { it.id == down.id }
            if (gripped && own != null && state.canPan && down.id !in ignored && fingers.size == 1) {
                // One finger on a zoomed-in (or larger than the viewport) board: past the slop, the drag moves the view and the
                // game underneath never sees it (so it can't end as a tap).
                if (!panning && (own.position - down.position).getDistance() > slop) {
                    panning = true
                    state.panBy(own.position - down.position)
                } else if (panning) {
                    state.panBy(own.position - own.previousPosition)
                }
                if (panning) {
                    own.consume()
                    moved = true
                    continue
                }
            }
            if ((first.position - down.position).getDistance() > slop) moved = true
            anchor = down.position
        }
    }
}
