package io.github.fershibli.megagames.ui.screens

import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.core.catalogOrder
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.ChoiceStore
import io.github.fershibli.megagames.core.GameCategory
import androidx.compose.ui.semantics.heading
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.ui.art.GameThumbnail
import io.github.fershibli.megagames.ui.components.FloatingGear
import io.github.fershibli.megagames.ui.components.TopBar
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.NameScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import io.github.fershibli.megagames.ui.theme.currentHaptics
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.snapshotFlow

/**
 * What the home screen lists: games grouped under category headings ([grouped]), or one single
 * list ([all]), each in its own order.
 */
data class HomeOrder(
    val categories: List<GameCategory>,
    val gamesByCategory: Map<GameCategory, List<GameId>>,
    val all: List<GameId>,
    val grouped: Boolean = true,
) {
    fun games(category: GameCategory): List<GameId> = gamesByCategory[category].orEmpty()

    companion object {
        /** The order of the catalog itself, used when "recently played first" is off. */
        val Default = HomeOrder(GameCategory.entries, GameCategory.entries.associateWith { c -> GameId.entries.filter { it.category == c } }, catalogOrder())

        /** Most recently played category and games first. */
        fun recent(store: ChoiceStore) = HomeOrder(store.categories(), GameCategory.entries.associateWith { store.gamesIn(it) }, store.allGames())

        /** The home screen for these settings. */
        fun of(settings: Settings, store: ChoiceStore) =
            (if (settings.recentFirst) recent(store) else Default).copy(grouped = settings.showCategories)
    }
}

/** Number of times the list of games repeats in each direction; effectively endless. */
private const val CYCLES = 1000

/**
 * Game chooser: two columns of square thumbnails grouped under category headings (cards, board
 * games, puzzles...), scrolling endlessly in both directions (the list wraps around). Each
 * thumbnail has its name on a strip at the bottom (unless turned off in the settings) and a
 * spoken name for TalkBack. A name too long for its strip ends in "…"; tapping and holding the
 * game scrolls the whole name once. Depending on the settings, the long names on screen also
 * scroll by themselves when the list stops, or all the time while it is still: one at a time, in
 * reading order ([NameTicker]), and never with the movement setting turned off. The games with a game in
 * progress ([inProgress]) carry a small "continue" mark in the corner.
 */
@Composable
fun HomeScreen(onGame: (GameId) -> Unit, onSettings: () -> Unit, order: HomeOrder = HomeOrder.Default, inProgress: Set<GameId> = emptySet()) {
    // Each category heading followed by its games (categories without games are left out), or
    // simply every game when the categories are turned off.
    val entries: List<Any> = remember(order) {
        if (!order.grouped) return@remember order.all
        order.categories.flatMap { category ->
            val games = order.games(category)
            if (games.isEmpty()) emptyList() else listOf(category) + games
        }
    }
    val p = LocalPalette.current
    val showNames = LocalSettings.current.showGameNames
    // Starts at the beginning of a cycle, so the first category (or game) is at the top; a new order starts over.
    val state = remember(entries) { LazyGridState(firstVisibleItemIndex = entries.size * CYCLES / 2) }
    val ticker = remember(entries) { NameTicker() }
    val scope = rememberCoroutineScope()
    val haptics = currentHaptics
    val settings = LocalSettings.current
    val nameScroll = settings.nameScroll
    if (showNames && nameScroll != NameScroll.ON_HOLD && settings.motion != Motion.NONE) {
        val pace = currentPace.factor
        LaunchedEffect(state, ticker, nameScroll, pace) { scrollNamesInTurn(state, ticker, always = nameScroll == NameScroll.ALWAYS, pace) }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(R.string.choose_game), onSettings)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = state,
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    count = entries.size * CYCLES,
                    key = { it },
                    span = { if (entries[it % entries.size] is GameCategory) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
                    // Headings and games are reused separately, so a heading never has to rebuild a game.
                    contentType = { if (entries[it % entries.size] is GameCategory) GameCategory::class else GameId::class },
                ) { index ->
                    val entry = entries[index % entries.size]
                    if (entry is GameCategory) {
                        Text(
                            stringResource(entry.label),
                            Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 10.dp).semantics { heading() },
                            style = MaterialTheme.typography.headlineSmall, color = p.text,
                        )
                        return@items
                    }
                    val game = entry as GameId
                    val waiting = game in inProgress
                    val name = stringResource(game.title) + if (waiting) ", " + stringResource(R.string.game_in_progress) else ""
                    val shape = RoundedCornerShape(22.dp)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .shadow(6.dp, shape)
                            .clip(shape)
                            .background(p.surface)
                            .border(if (p.strongOutlines) 3.dp else 1.dp, p.outline.copy(alpha = if (p.strongOutlines) 1f else 0.35f), shape)
                            .combinedClickable(
                                role = Role.Button,
                                hapticFeedbackEnabled = false,
                                onLongClick = if (showNames) {
                                    {
                                        haptics.button()
                                        scope.launch { ticker.play(index, MutatePriority.UserInput) }
                                    }
                                } else null,
                            ) { onGame(game) }
                            .semantics { contentDescription = name },
                    ) {
                        GameThumbnail(game, Modifier.fillMaxSize())
                        if (showNames) {
                            val scrolling by remember(ticker, index) { derivedStateOf { ticker.active == index } }
                            GameNameStrip(
                                stringResource(game.title),
                                Modifier.align(Alignment.BottomCenter),
                                scrolling = scrolling,
                                onOverflow = { if (it) ticker.overflowing += index else ticker.overflowing -= index },
                                onDone = { ticker.finished(index) },
                            )
                        }
                        if (waiting) ContinueMark(Modifier.align(Alignment.TopEnd).padding(8.dp))
                    }
                }
            }
        }
        FloatingGear(onSettings)
    }
}

/** The mark of a game in progress: a "play" triangle on a round badge, in a corner of the thumbnail. */
@Composable
private fun ContinueMark(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Canvas(modifier.size(36.dp).testTag("in-progress")) {
        drawCircle(p.onPrimary)
        drawCircle(p.primary, size.minDimension * 0.44f)
        val w = size.width
        val triangle = Path().apply {
            moveTo(w * 0.40f, w * 0.30f)
            lineTo(w * 0.70f, w * 0.50f)
            lineTo(w * 0.40f, w * 0.70f)
            close()
        }
        drawPath(triangle, p.onPrimary)
    }
}

/** Pause after the list stops, and between two names, before the next one scrolls (ms). */
private const val AUTO_PAUSE = 1_000L
private const val AUTO_GAP = 400L

/** Pause between two rounds of names in the "always" mode (ms). */
private const val ROUND_PAUSE = 2_500L

/**
 * Scrolls the long names on screen one after the other each time the list comes to rest, in
 * reading order (the grid's own order, which also follows right-to-left languages). In the
 * [always] mode the rounds go on until the list moves again; otherwise there is one round after
 * each scroll. A round with no long name on screen ends the loop, so a still screen with only
 * short names does no work at all. Moving the list stops the name scrolling at once. The pauses
 * follow the waiting time setting ([pace]).
 */
private suspend fun scrollNamesInTurn(state: LazyGridState, ticker: NameTicker, always: Boolean, pace: Float) {
    var scrolled = false
    snapshotFlow { state.isScrollInProgress }.collectLatest { moving ->
        if (moving) {
            scrolled = true
            return@collectLatest
        }
        if (!always && !scrolled) return@collectLatest
        delay((AUTO_PAUSE * pace).toLong())
        while (true) {
            val names = longNamesOnScreen(state, ticker)
            for (index in names) {
                ticker.play(index)
                delay((AUTO_GAP * pace).toLong())
            }
            if (!always || names.isEmpty()) break
            delay((ROUND_PAUSE * pace).toLong())
        }
    }
}

/** Grid indexes of the games fully on screen whose name does not fit, in reading order. */
private fun longNamesOnScreen(state: LazyGridState, ticker: NameTicker): List<Int> {
    val layout = state.layoutInfo
    return layout.visibleItemsInfo
        .filter { it.index in ticker.overflowing && it.offset.y >= layout.viewportStartOffset && it.offset.y + it.size.height <= layout.viewportEndOffset }
        .map { it.index }
        .sorted()
}
