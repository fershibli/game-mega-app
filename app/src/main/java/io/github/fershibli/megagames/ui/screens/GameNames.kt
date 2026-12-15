package io.github.fershibli.megagames.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** The test tag of a game name's text, on the home screen. */
internal const val NAME_TAG = "game-name"

/** Scrolling speed of a long name, before the pace and motion settings (dp per second). */
private const val SPEED_DP = 36f

/** Pauses before a name starts scrolling and once its end is shown (ms, before the pace setting). */
private const val START_PAUSE = 600L
private const val END_PAUSE = 1_000L

/**
 * Which game name is scrolling on the home screen. Only one name scrolls at a time, so the screen
 * never has more than one animation running; a tap and hold takes over from an automatic scroll.
 * The grid index of the scrolling name is the only state read while drawing the list.
 */
@Stable
internal class NameTicker {
    /** Grid index of the name scrolling now, or -1 when none is. */
    var active by mutableIntStateOf(-1)
        private set

    /**
     * Grid indexes whose name does not fit on its strip. A plain set: only read by the ticker when
     * it picks the next name, so filling it never recomposes anything.
     */
    val overflowing = HashSet<Int>()

    private val mutex = MutatorMutex()
    private var done: CompletableDeferred<Unit>? = null

    /**
     * Scrolls the name at [index] once, back to its start, and returns then (or as soon as it
     * leaves the screen). A higher or equal [priority] stops the name scrolling before.
     */
    suspend fun play(index: Int, priority: MutatePriority = MutatePriority.Default) = mutex.mutate(priority) {
        val finished = CompletableDeferred<Unit>()
        done = finished
        active = index
        try {
            finished.await()
        } finally {
            done = null
            active = -1
        }
    }

    /** Called by the scrolling name once it is back at its start, or gone from the screen. */
    fun finished() {
        done?.complete(Unit)
    }
}

/**
 * A game's name on a soft strip at the bottom of its picture, on one line: a name that does not
 * fit ends in "…". While [scrolling], the whole name slides by once, like a marquee, and
 * [onDone] is called when it is back at its start. [onOverflow] tells whether the name fits.
 * TalkBack already reads the name from the picture, so the strip is not read again.
 */
@Composable
internal fun GameNameStrip(
    name: String,
    modifier: Modifier = Modifier,
    scrolling: Boolean = false,
    onOverflow: (Boolean) -> Unit = {},
    onDone: () -> Unit = {},
) {
    val p = LocalPalette.current
    Box(
        modifier
            .fillMaxWidth()
            .background(p.surface.copy(alpha = if (p.strongOutlines) 1f else 0.88f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clipToBounds()
            .semantics { hideFromAccessibility() },
    ) {
        if (scrolling) {
            ScrollingName(name, onDone)
        } else {
            Text(
                name,
                Modifier.fillMaxWidth().testTag(NAME_TAG),
                style = MaterialTheme.typography.titleMedium,
                color = p.text,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { onOverflow(it.lineCount > 0 && it.isLineEllipsized(0)) },
            )
        }
    }
}

/**
 * The whole name on one line, sliding once from its start to its end and back. The text is laid
 * out once; only its drawing layer moves, so no frame recomposes or measures anything.
 */
@Composable
private fun ScrollingName(name: String, onDone: () -> Unit) {
    val p = LocalPalette.current
    val done by rememberUpdatedState(onDone)
    val offset = remember { Animatable(0f) }
    var textWidth by remember { mutableIntStateOf(0) }
    var boxWidth by remember { mutableIntStateOf(0) }
    val sign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    val pace = currentPace.factor
    val slow = currentMotion.duration.coerceAtLeast(1f)
    val pxPerSecond = with(LocalDensity.current) { SPEED_DP.dp.toPx() } / (pace * slow)
    Box(Modifier.fillMaxWidth().onSizeChanged { boxWidth = it.width }) {
        Text(
            name,
            Modifier
                .wrapContentWidth(Alignment.Start, unbounded = true)
                .onSizeChanged { textWidth = it.width }
                .graphicsLayer { translationX = offset.value }
                .testTag(NAME_TAG),
            style = MaterialTheme.typography.titleMedium,
            color = p.text,
            maxLines = 1,
            softWrap = false,
        )
    }
    LaunchedEffect(Unit) {
        val distance = snapshotFlow { textWidth - boxWidth }.first { textWidth > 0 && boxWidth > 0 }
        if (distance > 0) {
            delay((START_PAUSE * pace).toLong())
            offset.animateTo(sign * distance, tween((distance / pxPerSecond * 1000).toInt(), easing = LinearEasing))
            delay((END_PAUSE * pace).toLong())
            offset.animateTo(0f, tween((400 * pace).toInt()))
        }
        done()
    }
    // A name that scrolls off the screen (or is replaced) frees the ticker at once.
    DisposableEffect(Unit) { onDispose { done() } }
}
