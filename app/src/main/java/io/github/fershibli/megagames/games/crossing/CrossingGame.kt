package io.github.fershibli.megagames.games.crossing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.core.rememberWorldStore
import io.github.fershibli.megagames.games.arcade.GameTicker
import io.github.fershibli.megagames.games.arcade.KeepBest
import io.github.fershibli.megagames.games.arcade.PadButton
import io.github.fershibli.megagames.games.arcade.PadIcon
import io.github.fershibli.megagames.games.arcade.Records
import io.github.fershibli.megagames.games.arcade.rememberRunning
import io.github.fershibli.megagames.games.arcade.swipes
import io.github.fershibli.megagames.games.arcade.Arrow
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.components.lets
import io.github.fershibli.megagames.ui.components.toWindow
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.spec
import io.github.fershibli.megagames.ui.theme.wait
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

@Composable
fun CrossingGame(host: GameHost) {
    val store = rememberWorldStore()
    LoadGame(host, CrossingState.serializer(), {
        Crossing.newGame(host.difficulty, Random.nextLong(), Records.best(store, host.game, host.difficulty))
    }) { state -> CrossingScreen(state, host, store) }
}

/** What the status line says after the last thing that happened. */
private enum class Note { NONE, BUMP, SPLASH, HOME }

@Composable
private fun CrossingScreen(state: MutableState<CrossingState>, host: GameHost, store: WorldStore) {
    val s = state.value
    val p = LocalPalette.current
    val pace = currentPace
    val motion = currentMotion
    val res = LocalResources.current
    val left = LocalSettings.current.leftHanded
    val guide = LocalTutorial.current
    val scope = rememberCoroutineScope()
    var running by rememberRunning()
    val animal = Crossing.animalOf(host.variant?.key)

    val lanes = remember(s.difficulty, s.seed, s.crossing, s.lesson) { Crossing.lanesOf(s) }
    // The swipes on the crossing are set up once: they read the latest crossing through these.
    val lanesNow by rememberUpdatedState(lanes)
    val run = remember { Crossing.runOf(state.value) }
    // The world only moves on ticks: [frame] makes the crossing redraw after each one.
    var frame by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf(Note.NONE) }
    // The pauses after a fright or the garden follow the player's pace.
    val pauseTicks by rememberUpdatedState(Crossing.ticksOf((Crossing.RECOVER_MS * pace.factor).toLong()))
    val cheerTicks by rememberUpdatedState(Crossing.ticksOf((Crossing.CHEER_MS * pace.factor).toLong()))
    // Each hop is a short arc from the square it left.
    val hopAnim = remember { Animatable(1f) }
    var from by remember { mutableStateOf(Offset(run.x.toFloat(), run.row.toFloat())) }
    val pose = remember { AnimalPose() }
    var board by remember { mutableStateOf<LayoutCoordinates?>(null) }

    fun react(event: CrossingEvent) {
        when (event) {
            CrossingEvent.BUMP -> note = Note.BUMP
            CrossingEvent.SPLASH -> note = Note.SPLASH
            CrossingEvent.HOME -> note = Note.HOME
            CrossingEvent.HOP, CrossingEvent.SAFE -> if (note == Note.HOME) note = Note.NONE
            else -> Unit
        }
    }

    GameTicker(running && !s.over && guide == null, Crossing.TICK_MS) {
        val before = state.value
        val next = Crossing.step(before, lanes, run, pauseTicks, cheerTicks)
        if (next != before) state.value = next
        react(run.event)
        frame++
    }

    fun hop(h: Hop) {
        val now = state.value
        if (now.over || host.finished) return
        val oldX = run.x
        val oldRow = run.row
        val next = Crossing.hop(now, lanesNow, run, h, pauseTicks, cheerTicks)
        if (next != now) state.value = next
        if (run.event != CrossingEvent.NONE) {
            from = Offset(oldX.toFloat(), oldRow.toFloat())
            scope.launch {
                hopAnim.snapTo(0f)
                hopAnim.animateTo(1f, motion.spec(HOP_MS, LinearEasing))
            }
        }
        react(run.event)
        // Any hop also starts (or continues) the game: one touch is enough to play.
        if (guide == null) running = true
        frame++
    }

    val best = maxOf(s.crossed, s.recordToBeat)
    val newBest = s.crossed > s.recordToBeat && s.crossed > 0
    KeepBest(store, host.game, host.difficulty, s.crossed, s.recordToBeat)
    LaunchedEffect(s.over) {
        if (!s.over) return@LaunchedEffect
        running = false
        pace.wait(1500)
        val detail = listOfNotNull(
            if (newBest) res.getString(R.string.crossing_new_best) else null,
            res.getString(R.string.crossing_final, s.crossed, best),
        ).joinToString("\n")
        host.finish(GameOutcome(newBest, detail))
    }

    if (guide != null) {
        SideEffect {
            guide.perform = { spot -> arrowOf(spot)?.let { hop(it) } }
            guide.resolver = { place ->
                board?.takeIf { it.isAttached }?.let { c ->
                    val v = CrossingView.of(c.size.width.toFloat(), c.size.height.toFloat())
                    when {
                        place == "board" -> c.toWindow(v.all())
                        place == "animal" -> c.toWindow(v.animalRect(run.row.toFloat(), run.x.toFloat()))
                        place.startsWith("row:") -> place.removePrefix("row:").toIntOrNull()?.let { c.toWindow(v.rowRect(it)) }
                        else -> null
                    }
                }
            }
        }
    }

    GameLayout(
        status = {
            val line = when {
                s.over -> stringResource(R.string.crossing_over)
                note == Note.BUMP -> stringResource(R.string.crossing_bump)
                note == Note.SPLASH -> stringResource(R.string.crossing_splash)
                note == Note.HOME -> stringResource(R.string.crossing_home)
                else -> null
            }
            val hearts = stringResource(R.string.crossing_hearts, s.hearts.coerceAtLeast(0), s.maxHearts)
            StatusPill(Modifier.tutorialSpot("status").testTag("crossing-status"), emphasized = s.over || note == Note.HOME) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val fg = if (s.over || note == Note.HOME) p.onPrimary else p.text
                    Text(
                        stringResource(R.string.crossing_score, s.crossed, best), color = fg,
                        style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = hearts }.testTag("crossing-hearts"), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(s.maxHearts) { i ->
                            Canvas(Modifier.size(22.dp).clearAndSetSemantics {}) { drawLifeHeart(i < s.hearts, p) }
                        }
                    }
                    // Always room for one line of news, so the crossing never jumps.
                    Text(
                        line ?: " ", color = fg, style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center, maxLines = 2, minLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        controls = {
            // The cross keeps its physical layout (up is up, left is left) and sits under the thumb.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val pause = @Composable {
                        BigButton(
                            stringResource(if (running) R.string.crossing_pause else if (run.hops == 0 && run.tick == 0) R.string.crossing_start else R.string.crossing_continue),
                            { running = !running }, Modifier.weight(1f).tutorialSpot("pause").testTag("crossing-pause"),
                            style = if (running) ButtonStyle.SECONDARY else ButtonStyle.PRIMARY, enabled = !s.over && guide == null,
                        )
                    }
                    if (!left) pause()
                    HopCross(enabled = !s.over, onHop = { h -> if (guide.lets(spotOf(h))) { hop(h); guide?.completed() } })
                    if (left) pause()
                }
            }
        },
    ) {
        val description = stringResource(R.string.crossing_board, s.crossing + 1)
        Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
            // The waiting message sits on the half of the crossing away from the animal, so it stays in sight.
            Box(contentAlignment = if (run.row < Crossing.ROWS / 2) Alignment.TopCenter else Alignment.BottomCenter) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = description }
                        .testTag("crossing-board")
                        .onGloballyPositioned { board = it }
                        .swipes(
                            onTap = { at, size ->
                                // A touch on the crossing hops towards it: above the animal goes up, beside it goes sideways.
                                if (guide != null) guide.allows(null) else {
                                    val v = CrossingView.of(size.width.toFloat(), size.height.toFloat())
                                    val r = v.animalRect(run.row.toFloat(), run.x.toFloat())
                                    val dx = at.x - r.center.x
                                    val dy = at.y - r.center.y
                                    if (abs(dx) >= r.width / 2 || abs(dy) >= r.height / 2) {
                                        hop(if (abs(dx) > abs(dy)) (if (dx > 0) Hop.RIGHT else Hop.LEFT) else (if (dy < 0) Hop.UP else Hop.DOWN))
                                    }
                                }
                            },
                        ) { arrow -> if (guide != null) guide.allows(null) else hop(hopOf(arrow)) },
                ) {
                    // Read on every tick, so the crossing redraws as the world moves.
                    if (frame < 0) return@Canvas
                    val v = CrossingView.of(size.width, size.height)
                    val t = hopAnim.value
                    pose.animal = animal
                    pose.row = from.y + (run.row - from.y) * t
                    pose.x = from.x + (run.x - from.x) * t
                    pose.lift = if (t < 1f) sin(t * PI).toFloat() else 0f
                    pose.mishap = run.mishap
                    pose.cheering = run.cheering > 0
                    pose.progress = when {
                        run.recovering > 0 -> 1f - run.recovering / pauseTicks.coerceAtLeast(1).toFloat()
                        run.cheering > 0 -> 1f - run.cheering / cheerTicks.coerceAtLeast(1).toFloat()
                        else -> 0f
                    }
                    if (run.mishap != CrossingEvent.NONE) {
                        pose.row = run.row.toFloat()
                        pose.x = run.x.toFloat()
                        pose.lift = 0f
                    }
                    drawCrossing(v, lanes, run.tick.toFloat(), pose, p)
                }
                if (!running && !s.over && guide == null) {
                    val first = run.hops == 0 && run.tick == 0
                    Column(
                        Modifier.padding(vertical = 24.dp).background(p.surface.copy(alpha = 0.92f), RoundedCornerShape(18.dp)).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            stringResource(if (first) R.string.crossing_ready else R.string.crossing_paused),
                            style = MaterialTheme.typography.titleLarge, color = p.text, textAlign = TextAlign.Center,
                        )
                        BigButton(stringResource(if (first) R.string.crossing_start else R.string.crossing_continue), { running = true }, Modifier.testTag("crossing-go"))
                    }
                }
            }
        }
    }
}

/** Four big arrows in a cross, each a place of the lesson ("up", "down"...). */
@Composable
private fun HopCross(enabled: Boolean, onHop: (Hop) -> Unit) {
    val b = Modifier.size(64.dp)
    val guide = LocalTutorial.current
    @Composable
    fun pad(h: Hop, icon: PadIcon, label: Int) {
        val spot = spotOf(h)
        PadButton(icon, stringResource(label), { onHop(h) }, b.tutorialSpot(spot).testTag("crossing-$spot"), enabled && guide.lets(spot))
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        pad(Hop.UP, PadIcon.UP, R.string.crossing_up)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            pad(Hop.LEFT, PadIcon.LEFT, R.string.crossing_left)
            Spacer(b)
            pad(Hop.RIGHT, PadIcon.RIGHT, R.string.crossing_right)
        }
        pad(Hop.DOWN, PadIcon.DOWN, R.string.crossing_down)
    }
}

private fun spotOf(h: Hop) = h.name.lowercase()
private fun arrowOf(spot: String): Hop? = Hop.entries.firstOrNull { spotOf(it) == spot }
private fun hopOf(a: Arrow) = when (a) {
    Arrow.UP -> Hop.UP
    Arrow.DOWN -> Hop.DOWN
    Arrow.LEFT -> Hop.LEFT
    Arrow.RIGHT -> Hop.RIGHT
}

/** How long a hop takes on screen (before the motion setting). */
private const val HOP_MS = 160
