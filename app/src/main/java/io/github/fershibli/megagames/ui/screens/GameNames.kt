package io.github.fershibli.megagames.ui.screens

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.ui.components.MarqueeSpec
import io.github.fershibli.megagames.ui.components.MarqueeText
import io.github.fershibli.megagames.ui.theme.LocalPalette
import kotlinx.coroutines.CompletableDeferred

/** The test tag of a game name's strip on the home screen; the name's text is inside it. */
internal const val NAME_TAG = "game-name"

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

    /**
     * Called by the name at [index] once it is back at its start, or gone from the screen. A name
     * that was already replaced by another one does nothing, so it cannot cut the new one short.
     */
    fun finished(index: Int) {
        if (active == index) done?.complete(Unit)
    }
}

/**
 * A game's name on a soft strip at the bottom of its picture, on one line: a short name is
 * centered, a name that does not fit starts at the edge and ends in "…". While [scrolling], the
 * long name slides by once as a marquee ([MarqueeSpec.GameName]) and [onDone] is called when it
 * is back where it began (or when the strip leaves the screen). [onOverflow] tells whether the
 * name is too long. TalkBack already reads the name from the picture, so the strip is not read again.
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
            .testTag(NAME_TAG)
            .semantics { hideFromAccessibility() },
    ) {
        MarqueeText(
            name,
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleMedium,
            color = p.text,
            textAlign = TextAlign.Center,
            spec = MarqueeSpec.GameName,
            playing = scrolling,
            onFinished = onDone,
            onOverflow = onOverflow,
        )
    }
    // A name that scrolls off the screen frees the ticker at once (only when the strip leaves,
    // not when its turn ends, so it never ends a turn that has just started again).
    val scrollingNow by rememberUpdatedState(scrolling)
    val done by rememberUpdatedState(onDone)
    DisposableEffect(Unit) { onDispose { if (scrollingNow) done() } }
}
