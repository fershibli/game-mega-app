package io.github.fershibli.megagames.games.pinball

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.core.rememberWorldStore
import io.github.fershibli.megagames.games.arcade.GameTicker
import io.github.fershibli.megagames.games.arcade.KeepBest
import io.github.fershibli.megagames.games.arcade.Records
import io.github.fershibli.megagames.games.arcade.rememberRunning
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.currentHaptics
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.swing
import io.github.fershibli.megagames.ui.theme.wait
import kotlin.random.Random

/** Milliseconds between two frames of the table. */
private const val FRAME_MS = 16L
private const val NANOS_PER_MS = 1_000_000L

private fun uptimeMs() = System.nanoTime() / NANOS_PER_MS

/** Height of the band of flipper and tilt buttons at the bottom of the screen. */
private val BAND_HEIGHT = 104.dp
/** Width of the tilt button's own touch area; the flippers' areas stop where it starts. */
private val TILT_ZONE = 88.dp
/** The drawn tilt button is a square this big, centred in its touch area. */
private val TILT_SIZE = 72.dp
/** Visual margin between a flipper button and the screen edge, and between it and the tilt area. */
private val PAD_EDGE = 12.dp
private val PAD_INNER = 4.dp
private val PAD_TOP = 8.dp
private val PAD_BOTTOM = 12.dp
/** One gentle pulse of the Launch button, out and back, in milliseconds (before the movement setting). */
private const val PULSE_MS = 900
/** How much bigger the Launch button gets at the top of a pulse. */
private const val PULSE_GROWTH = 0.06f

/**
 * The pinball game. [random], [onTable] and [clock] exist for tests: they pick the tilt angles,
 * hand out the table that is being played and tell the time (in milliseconds) of each tilt tap.
 */
@Composable
fun PinballGame(host: GameHost, random: Random = Random.Default, onTable: ((Table) -> Unit)? = null, clock: () -> Long = ::uptimeMs) {
    val store = rememberWorldStore()
    LoadGame(host, PinballState.serializer(), { Pinball.newGame(host.difficulty, Records.best(store, host.game, host.difficulty)) }) { state ->
        PinballScreen(state, host, store, random, onTable, clock)
    }
}

/** A short message over the table: a lost ball, a saved one, all the stars lit. */
private enum class Note { NONE, SAVED, LOST, STARS, LANES, TARGETS }

@Composable
private fun PinballScreen(state: MutableState<PinballState>, host: GameHost, store: WorldStore, random: Random, onTable: ((Table) -> Unit)?, clock: () -> Long) {
    val s = state.value
    val p = LocalPalette.current
    val pace = currentPace
    val haptics = currentHaptics
    var running by rememberRunning()
    val table = remember { Table(s.difficulty, random).also { onTable?.invoke(it) } }
    val backdrop = remember { PinballBackdrop() }
    table.effects = currentMotion != Motion.NONE
    var frame by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf(Note.NONE) }

    GameTicker(running && !s.over && table.inPlay, FRAME_MS) {
        val (next, hits) = table.step(FRAME_MS / 1000f, state.value)
        if (next != state.value) state.value = next
        if (Hit.BUMPER in hits) haptics.button()
        when {
            Hit.SAVED in hits -> note = Note.SAVED
            Hit.DRAINED in hits -> note = Note.LOST
            Hit.ALL_STARS in hits -> note = Note.STARS
            Hit.ALL_LANES in hits -> note = Note.LANES
            Hit.ALL_TARGETS in hits -> note = Note.TARGETS
        }
        frame++
    }
    // A saved ball comes back by itself after a moment.
    LaunchedEffect(note) {
        when (note) {
            Note.SAVED -> {
                pace.wait(1200)
                table.serve()
                note = Note.NONE
            }
            Note.STARS, Note.LANES, Note.TARGETS -> {
                // The strip covers nothing, so the news stays long enough to read it calmly.
                val shown = note
                pace.wait(3000)
                if (note == shown) note = Note.NONE
            }
            else -> Unit
        }
    }

    val best = maxOf(s.score, s.recordToBeat)
    val newBest = s.score > s.recordToBeat && s.score > 0
    KeepBest(store, host.game, host.difficulty, s.score, s.recordToBeat)
    val detail = listOfNotNull(
        if (newBest) stringResource(R.string.pinball_new_best) else null,
        stringResource(R.string.pinball_final, s.score, best),
    ).joinToString("\n")
    LaunchedEffect(s.over) {
        if (s.over) {
            running = false
            pace.wait(1500)
            host.finish(GameOutcome(newBest, detail))
        }
    }

    fun serve() {
        if (s.over || table.inPlay) return
        table.serve()
        note = Note.NONE
        state.value = state.value.copy(served = state.value.served + 1)
        running = true
        frame++
    }

    fun launch() {
        if (table.launch()) {
            running = true
            haptics.button()
        }
        frame++
    }

    fun tilt() {
        if (table.tilt(clock())) haptics.button()
        frame++
    }

    // The ball waits on the plunger: the Launch button shows over the table, and on Medium and Hard
    // the strip under the score shows the strength. Worked out once per frame, but the screen is
    // only recomposed when they change (and, for the strength, while it fills).
    val launchReady by remember {
        derivedStateOf {
            @Suppress("UNUSED_EXPRESSION") frame
            table.onPlunger && running && !state.value.over
        }
    }
    val strength by remember {
        derivedStateOf {
            @Suppress("UNUSED_EXPRESSION") frame
            if (table.onPlunger && running && state.value.difficulty != Difficulty.EASY) table.charge else null
        }
    }
    val news = when {
        s.over -> null
        note == Note.STARS -> stringResource(R.string.pinball_all_stars)
        note == Note.LANES -> stringResource(R.string.pinball_all_lanes)
        note == Note.TARGETS -> stringResource(R.string.pinball_all_targets)
        else -> null
    }

    GameLayout(
        status = {
            // The news goes in a strip under the score, never over the table where the ball keeps rolling.
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ScorePanel(
                    ScoreInfo(s.score, s.balls, newBest && s.recordToBeat > 0, s.multiplier > 1),
                    Modifier.testTag("pinball-status"),
                )
                NewsStrip(news, Modifier.testTag("pinball-news-strip"), strength)
            }
        },
        controlsPadding = PaddingValues(0.dp),
        controls = {
            // The band at the very bottom: each flipper owns its side, the tilt button the middle.
            // The areas that react to touch fill the whole band, the drawn buttons keep a margin.
            // Physical sides in every language, so the arrows keep pointing the right way.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth().height(BAND_HEIGHT)) {
                    FlipperPad(stringResource(R.string.pinball_left), stringResource(R.string.pinball_left_description), true, Modifier.weight(1f).testTag("pinball-left"), !s.over) { table.pressed[0] = it; frame++ }
                    TiltPad(stringResource(R.string.pinball_tilt), stringResource(R.string.pinball_tilt_description), Modifier.testTag("pinball-tilt"), !s.over && running && table.inPlay, ::tilt)
                    FlipperPad(stringResource(R.string.pinball_right), stringResource(R.string.pinball_right_description), false, Modifier.weight(1f).testTag("pinball-right"), !s.over) { table.pressed[1] = it; frame++ }
                }
            }
        },
    ) {
        val description = stringResource(R.string.pinball_board)
        BoxWithConstraints(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
            val w = minOf(maxWidth, maxHeight / Pinball.HEIGHT)
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    Modifier
                        .size(w, w * Pinball.HEIGHT)
                        .graphicsLayer {
                            // The tilt shakes the whole table (the offsets stay zero when movement is turned down).
                            @Suppress("UNUSED_EXPRESSION") frame
                            translationX = table.shakeX * size.width
                            translationY = table.shakeY * size.width
                        }
                        .semantics { contentDescription = description }
                        .testTag("pinball-table")
                        .pointerInput(Unit) {
                            // Holding the left or right half of the table works the flipper on that side.
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val side = if (down.position.x < size.width / 2) 0 else 1
                                table.pressed[side] = true
                                frame++
                                waitForUpOrCancellation()
                                table.pressed[side] = false
                                frame++
                            }
                        },
                ) {
                    @Suppress("UNUSED_EXPRESSION") frame
                    drawPinball(table, s, p, backdrop)
                }
                val message = when {
                    s.over -> null
                    note == Note.SAVED -> stringResource(R.string.pinball_saved)
                    !running && table.inPlay -> stringResource(R.string.pinball_paused)
                    !table.inPlay && note == Note.LOST -> stringResource(R.string.pinball_lost, s.balls)
                    !table.inPlay -> if (s.served == 0) stringResource(R.string.pinball_ready) else stringResource(R.string.pinball_next)
                    else -> null
                }
                // The ball waits on the plunger: a big Launch button pulses in the middle of the table
                // (the ball is still, so nothing is hidden) and goes away once the ball is launched.
                if (launchReady && message == null) {
                    LaunchButton(stringResource(R.string.pinball_launch), Modifier.width(w * 0.72f).testTag("pinball-launch"), { table.pulling = it; frame++ }, ::launch)
                }
                if (message != null) {
                    Column(
                        Modifier.padding(24.dp).background(p.surface.copy(alpha = 0.94f), RoundedCornerShape(18.dp)).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(message, style = MaterialTheme.typography.titleLarge, color = p.text, textAlign = TextAlign.Center)
                        when {
                            !table.inPlay && note != Note.SAVED -> BigButton(stringResource(R.string.pinball_serve), ::serve, Modifier.testTag("pinball-serve"))
                            !running && table.inPlay -> BigButton(stringResource(R.string.pinball_continue), { running = true })
                        }
                    }
                }
            }
        }
    }
}

/**
 * The plunger's button, over the middle of the table: hold it to pull the spring (the strength bar
 * under the score fills), let go to launch. A tap is enough on Easy, where the strength is chosen
 * for you. It pulses gently to be noticed, slower with gentle movement and still when it is off.
 */
@Composable
private fun LaunchButton(label: String, modifier: Modifier, onHold: (Boolean) -> Unit, onLaunch: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    val motion = currentMotion
    val pulse by rememberInfiniteTransition(label = "pinball-launch").animateFloat(
        0f, motion.swing(PULSE_GROWTH),
        infiniteRepeatable(tween((PULSE_MS * motion.duration).toInt().coerceAtLeast(1), easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(
        modifier
            .graphicsLayer {
                scaleX = 1f + pulse
                scaleY = 1f + pulse
            }
            .shadow(8.dp, shape)
            .height(64.dp)
            .clip(shape)
            .background(p.success)
            .border(if (p.strongOutlines) 2.dp else 0.dp, p.outline, shape)
            .semantics {
                role = Role.Button
                onClick { onLaunch(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    onHold(true)
                    waitForUpOrCancellation()
                    onHold(false)
                    onLaunch()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val ink = inkOn(p.success)
        Text("▲ $label", style = MaterialTheme.typography.titleLarge, color = ink, textAlign = TextAlign.Center)
    }
}

/** Black or white, whichever stands out more on [background]. */
private fun inkOn(background: Color): Color {
    val l = background.luminance()
    return if ((l + 0.05f) / 0.05f > 1.05f / (l + 0.05f)) Color.Black else Color.White
}

/**
 * A flipper's whole side of the bottom band: holding anywhere in it raises the flipper. The drawn
 * button is shaped like a bullet: the end it points to (the screen edge) is a full half circle,
 * the other end is straight. It is inset from the edges, but touching the margin still counts.
 */
@Composable
private fun FlipperPad(label: String, description: String, pointsLeft: Boolean, modifier: Modifier, enabled: Boolean, onPress: (Boolean) -> Unit) {
    val p = LocalPalette.current
    var down by remember { mutableStateOf(false) }
    val shape = if (pointsLeft) RoundedCornerShape(topStartPercent = 50, topEndPercent = 0, bottomEndPercent = 0, bottomStartPercent = 50)
    else RoundedCornerShape(topStartPercent = 0, topEndPercent = 50, bottomEndPercent = 50, bottomStartPercent = 0)
    val fill = if (down) p.primary.copy(alpha = 0.8f) else p.primary
    Box(
        modifier
            .fillMaxHeight()
            .semantics {
                role = Role.Button
                contentDescription = description
                selected = down
                if (!enabled) disabled()
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown()
                    down = true
                    onPress(true)
                    waitForUpOrCancellation()
                    down = false
                    onPress(false)
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(start = if (pointsLeft) PAD_EDGE else PAD_INNER, end = if (pointsLeft) PAD_INNER else PAD_EDGE, top = PAD_TOP, bottom = PAD_BOTTOM)
                .clip(shape)
                .background(fill)
                .border(if (p.strongOutlines) 2.dp else 0.dp, p.outline, shape),
            contentAlignment = Alignment.Center,
        ) {
            // The words shrink to fit a narrow screen instead of breaking in the middle.
            val style = MaterialTheme.typography.titleLarge
            BasicText(
                label, Modifier.clearAndSetSemantics { }.padding(horizontal = 6.dp),
                style = style.copy(color = p.onPrimary.copy(alpha = if (enabled) 1f else 0.4f), textAlign = TextAlign.Center),
                maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
            )
        }
    }
}

/**
 * The tilt button between the flippers: a square, with a touch area of its own (the flippers'
 * areas end where it starts). Tapping it shakes the table and nudges a stuck ball loose.
 */
@Composable
private fun TiltPad(label: String, description: String, modifier: Modifier, enabled: Boolean, onTilt: () -> Unit) {
    val p = LocalPalette.current
    var down by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val fill = p.highlight.copy(alpha = if (enabled) 1f else 0.5f)
    Box(
        modifier
            .width(TILT_ZONE)
            .fillMaxHeight()
            .semantics {
                role = Role.Button
                contentDescription = description
                if (!enabled) disabled()
                onClick { if (enabled) onTilt(); true }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown()
                    down = true
                    onTilt()
                    waitForUpOrCancellation()
                    down = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .padding(top = PAD_TOP / 2, bottom = PAD_BOTTOM / 2)
                .size(TILT_SIZE)
                .clip(shape)
                .background(if (down) fill.copy(alpha = fill.alpha * 0.8f) else fill)
                .border(2.dp, p.outline, shape),
            contentAlignment = Alignment.Center,
        ) {
            val style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            BasicText(
                label, Modifier.clearAndSetSemantics { }.padding(horizontal = 4.dp),
                style = style.copy(color = inkOn(p.highlight).copy(alpha = if (enabled) 1f else 0.5f), textAlign = TextAlign.Center),
                maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
            )
        }
    }
}
