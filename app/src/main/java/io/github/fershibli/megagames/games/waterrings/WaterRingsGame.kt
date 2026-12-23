package io.github.fershibli.megagames.games.waterrings

import androidx.compose.foundation.Canvas
import io.github.fershibli.megagames.ui.theme.spec
import io.github.fershibli.megagames.core.ColorMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import io.github.fershibli.megagames.games.arcade.rememberRunning
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.components.TutorialGuide
import io.github.fershibli.megagames.ui.components.lets
import io.github.fershibli.megagames.ui.components.toWindow
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.currentHaptics
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.wait
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/** Milliseconds between two frames while the water moves, and while everything rests. */
private const val FRAME_MS = 33L
private const val REST_MS = 100L
/** How long a press stays down when it comes from a screen reader's tap: a short puff. */
private const val PUFF_MS = 300L

/** The best game of a level: the most points, and the presses it took. */
@Serializable
data class WaterRingsBest(val points: Int, val presses: Int)

/** The best game of each level. Kept in the [WorldStore], so a new game never erases it. */
@Serializable
data class WaterRingsRecords(val best: Map<String, WaterRingsBest> = emptyMap())

private const val RECORDS_KEY = "waterrings_best"

internal object WaterRingsRecordsStore {
    fun best(store: WorldStore?, difficulty: Difficulty): WaterRingsBest? =
        store?.load(RECORDS_KEY, WaterRingsRecords.serializer())?.best?.getOrElse(difficulty.name) { null }

    /** Keeps [points] and [presses] as the level's best when they beat it: more points, or as many with fewer presses. */
    fun offer(store: WorldStore, difficulty: Difficulty, points: Int, presses: Int) {
        val now = store.load(RECORDS_KEY, WaterRingsRecords.serializer()) ?: WaterRingsRecords()
        val best = now.best.getOrElse(difficulty.name) { null }
        if (best != null && (best.points > points || best.points == points && best.presses <= presses)) return
        store.save(RECORDS_KEY, WaterRingsRecords.serializer(), now.copy(best = now.best + (difficulty.name to WaterRingsBest(points, presses))))
    }
}

/**
 * The water rings: two pumps push the water of a little tank, and the rings floating in it have to
 * come down onto the pegs. [random] picks the tank (tests pass their own).
 */
@Composable
fun WaterRingsGame(host: GameHost, random: Random = Random.Default) {
    val store = rememberWorldStore()
    LoadGame(host, WaterRingsState.serializer(), {
        val best = WaterRingsRecordsStore.best(store, host.difficulty)
        WaterRings.newGame(host.difficulty, random.nextLong(), best?.points ?: 0, best?.presses ?: 0)
    }) { state -> WaterRingsScreen(state, host, store) }
}

@Composable
private fun WaterRingsScreen(state: MutableState<WaterRingsState>, host: GameHost, store: WorldStore) {
    val s = state.value
    val p = LocalPalette.current
    val pace = currentPace
    val motion = currentMotion
    val haptics = currentHaptics
    val guide = LocalTutorial.current
    val lesson = guide != null || s.lesson
    val scope = rememberCoroutineScope()
    var running by rememberRunning()
    val tank = remember { RingsTank(state.value) }
    val scene = remember { WaterRingsScene().apply { seed = state.value.seed; decor = (state.value.seed and 0x3FFL).toFloat() } }
    val look = remember(p) { WaterRingsLook(p) }
    var frame by remember { mutableIntStateOf(0) }
    var moving by remember { mutableStateOf(true) }
    var finishing by remember { mutableStateOf(false) }
    var board by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Which pumps are held, from their buttons or from a half of the tank: the button shows pushed in.
    val held = remember { mutableStateListOf(false, false) }
    val amplitude by rememberUpdatedState(motion.amplitude)
    // Turning the phone turns the water, as far as the mode chosen before the game allows (never in the lesson).
    val mode = if (lesson) TiltMode.NONE else TiltMode.of(host.variant?.key)
    val phone = rememberPhoneTilt(mode != TiltMode.NONE && running && !finishing)

    // A lesson's tank keeps moving while it is explained.
    LaunchedEffect(guide) { if (guide != null) running = true }

    GameTicker(running && !finishing, if (moving) FRAME_MS else REST_MS) {
        val dt = (if (moving) FRAME_MS else REST_MS) / 1000f
        var turning = false
        if (mode != TiltMode.NONE) {
            val forced = WaterRingsTiltOverride.angle
            val target = if (forced != null) mode.clamp(forced) else tiltTarget(mode, phone.angle, phone.strength)
            val turn = wrapAngle(target - tank.tilt)
            // The water follows the phone smoothly, not with every tremble of the hand.
            val next = if (forced != null || abs(turn) < 0.002f) target else wrapAngle(tank.tilt + turn * min(1f, dt * 5f))
            if (abs(next - tank.tilt) > 0.0005f) {
                tank.tilt(next)
                turning = abs(turn) > 0.003f
            }
        }
        tank.step(dt)
        scene.decor += dt * amplitude
        var next = state.value
        while (true) {
            val ring = tank.takeHooked()
            if (ring < 0) break
            next = WaterRings.hook(next, ring, tank.peg[ring])
            haptics.button()
        }
        if (next != state.value) state.value = next
        moving = tank.busy || turning
        frame++
    }

    fun pump(side: Int, down: Boolean) {
        if (finishing || state.value.done && !lesson) return
        if (down && !tank.pressed[side]) {
            state.value = state.value.copy(pumps = state.value.pumps + 1)
            running = true
            moving = true
        }
        tank.press(side, down)
        held[side] = down
        frame++
    }

    // Every ring on a peg: the rings hop for a moment, then the game ends with its points and presses.
    val hadBest = s.bestPoints > 0
    val newBest = s.done && WaterRings.beatsBest(s)
    val detail = listOfNotNull(
        stringResource(R.string.waterrings_final, s.points, s.maxPoints, s.pumps),
        if (newBest && hadBest) stringResource(R.string.waterrings_new_best) else null,
        if (!newBest && hadBest) stringResource(R.string.waterrings_best_game, s.bestPoints, s.bestPumps) else null,
    ).joinToString("\n")
    LaunchedEffect(s.done) {
        if (!s.done || lesson || host.finished) return@LaunchedEffect
        finishing = true
        tank.press(0, false)
        tank.press(1, false)
        withContext(Dispatchers.Default) { WaterRingsRecordsStore.offer(store, s.difficulty, s.points, s.pumps) }
        repeat(30) {
            pace.wait(50)
            scene.celebrate += 0.05f * amplitude
            frame++
        }
        pace.wait(600)
        host.finish(GameOutcome(true, detail))
    }

    if (guide != null) {
        SideEffect {
            guide.perform = { place ->
                val side = sideOf(place)
                if (side >= 0) {
                    pump(side, true)
                    scope.launch {
                        pace.wait(PUFF_MS)
                        pump(side, false)
                    }
                }
            }
            guide.resolver = { place ->
                board?.takeIf { it.isAttached }?.let { c ->
                    val w = c.size.width.toFloat()
                    when (place) {
                        "pegs" -> tank.pegs.map { pegArea(it, w) }.reduce { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }.let { c.toWindow(it) }
                        "rings" -> c.toWindow(Rect(0f, (WaterRings.HEIGHT - 0.12f) * w, w, WaterRings.HEIGHT * w))
                        else -> null
                    }
                }
            }
        }
    }

    // Two short lines, so even the biggest text keeps it all: the points first, then the rings and presses.
    val status = buildString {
        append(stringResource(R.string.waterrings_points, s.points, s.maxPoints))
        if (hadBest) append(" · ").append(stringResource(R.string.waterrings_best, s.bestPoints))
        append('\n')
        append(stringResource(R.string.waterrings_status, s.placed, s.rings))
        append(" · ").append(stringResource(R.string.waterrings_presses, s.pumps))
    }

    GameLayout(
        status = { StatusPill(status, Modifier.testTag("waterrings-status").tutorialSpot("status")) },
        controls = {
            // The pumps keep their sides in every language: left is the left pump, under the left thumb.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    PumpButton(WaterRings.LEFT, stringResource(R.string.waterrings_left), held[WaterRings.LEFT], guide, !finishing, ::pump)
                    PumpButton(WaterRings.RIGHT, stringResource(R.string.waterrings_right), held[WaterRings.RIGHT], guide, !finishing, ::pump)
                }
            }
        },
    ) {
        val description = stringResource(R.string.waterrings_tank, s.pegs.joinToString(", ") { it.points.toString() }, s.placed, s.rings, s.points)
        BoxWithConstraints(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
            val w = minOf(maxWidth, maxHeight / WaterRings.HEIGHT)
            Box(contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Canvas(
                        Modifier
                            .size(w, w * WaterRings.HEIGHT)
                            .clip(RoundedCornerShape(6.dp))
                            .clipToBounds()
                            .onGloballyPositioned { board = it }
                            .semantics { contentDescription = description }
                            .testTag("waterrings-tank")
                            .tutorialSpot("tank")
                            .pointerInput(guide) {
                                // Holding the left or right half of the tank works the pump on that side.
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    if (guide != null) {
                                        guide.allows(null)
                                        waitForUpOrCancellation()
                                        return@awaitEachGesture
                                    }
                                    val side = if (down.position.x < size.width / 2) WaterRings.LEFT else WaterRings.RIGHT
                                    pump(side, true)
                                    waitForUpOrCancellation()
                                    pump(side, false)
                                }
                            },
                    ) {
                        @Suppress("UNUSED_EXPRESSION") frame
                        drawWaterRings(tank, scene, look)
                    }
                }
                val message = when {
                    finishing -> stringResource(R.string.waterrings_done)
                    running || lesson -> null
                    s.pumps == 0 -> stringResource(R.string.waterrings_ready)
                    else -> stringResource(R.string.waterrings_paused)
                }
                if (message != null) {
                    Column(
                        Modifier.padding(24.dp).background(p.surface.copy(alpha = 0.94f), RoundedCornerShape(18.dp)).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(message, style = MaterialTheme.typography.titleLarge, color = p.text, textAlign = TextAlign.Center)
                        if (!finishing) {
                            BigButton(
                                stringResource(if (s.pumps == 0) R.string.waterrings_start else R.string.waterrings_continue),
                                { running = true }, Modifier.testTag("waterrings-go"),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sideOf(place: String): Int = when (place) {
    "left" -> WaterRings.LEFT
    "right" -> WaterRings.RIGHT
    else -> -1
}

/** The rubber of the pump buttons: a warm, bright red that stands out from the blue water and the panels. */
private val RUBBER = Color(0xFFFF5A36)
/** In colorblind mode, the orange of its palette, which every kind of color vision tells apart from blue. */
private val RUBBER_COLORBLIND = Color(0xFFE69F00)
/** Size of a pump button's touch area, the rubber dome inside it, and how far the dome sinks. */
private val PUMP_AREA = 104.dp
private val PUMP_DOME = 80.dp
private val PUMP_TRAVEL = 7.dp

/**
 * A pump: a round rubber button, like the toy's, that sinks into its socket while pressed. Holding
 * it pumps water from that side and a tap gives a short puff; a screen reader's tap gives a puff
 * too. In a lesson only the step's pump answers.
 */
@Composable
private fun PumpButton(
    side: Int,
    description: String,
    held: Boolean,
    guide: TutorialGuide?,
    enabled: Boolean,
    onPump: (Int, Boolean) -> Unit,
) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val pace = currentPace
    val motion = currentMotion
    val place = if (side == WaterRings.LEFT) "left" else "right"
    var down by remember { mutableStateOf(false) }
    val allowed = enabled && guide.lets(place)
    val pressed = down || held
    val sink by animateFloatAsState(if (pressed) 1f else 0f, motion.spec(90), label = "pump-$place")
    val rubber = if (p.mode == ColorMode.COLORBLIND) RUBBER_COLORBLIND else RUBBER
    Box(
        Modifier
            .size(PUMP_AREA)
            .tutorialSpot(place)
            .testTag("waterrings-$place")
            .semantics {
                role = Role.Button
                contentDescription = description
                selected = pressed
                if (!allowed) disabled()
                onClick {
                    if (allowed) {
                        onPump(side, true)
                        scope.launch {
                            pace.wait(PUFF_MS)
                            onPump(side, false)
                            guide?.completed()
                        }
                    }
                    true
                }
            }
            .pointerInput(enabled, guide) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (!enabled) return@awaitEachGesture
                    if (guide != null && !guide.allows(place)) {
                        waitForUpOrCancellation()
                        return@awaitEachGesture
                    }
                    down = true
                    onPump(side, true)
                    waitForUpOrCancellation()
                    down = false
                    onPump(side, false)
                    guide?.completed()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(PUMP_DOME + 12.dp, PUMP_DOME + PUMP_TRAVEL + 12.dp)) {
            drawRubberButton(rubber, sink, if (allowed) 1f else 0.45f, p.strongOutlines, p.outline, PUMP_TRAVEL.toPx())
        }
    }
}

/**
 * A round rubber button seen from the front and a little above: a dark socket, the rubber's side
 * and its domed top with a soft shine. [sink] 0 is up, 1 is pushed all the way in.
 */
private fun DrawScope.drawRubberButton(rubber: Color, sink: Float, alpha: Float, strong: Boolean, outline: Color, travel: Float) {
    val r = (size.width - 12.dp.toPx()) / 2
    val cx = size.width / 2
    val bottom = size.height - 6.dp.toPx() - r
    val top = bottom - travel * (1f - sink)
    // The socket the button sits in.
    drawCircle(lerp(rubber, Color.Black, 0.65f), r + 5.dp.toPx(), Offset(cx, bottom + 2.dp.toPx()), alpha = alpha)
    // The rubber's side, seen below the top while the button is up.
    drawCircle(lerp(rubber, Color.Black, 0.35f), r, Offset(cx, bottom), alpha = alpha)
    drawRect(lerp(rubber, Color.Black, 0.35f), Offset(cx - r, top), Size(2 * r, bottom - top), alpha = alpha)
    // The domed top: lighter towards the light, a little darker when pressed.
    val face = if (sink > 0.5f) lerp(rubber, Color.Black, 0.12f) else rubber
    drawCircle(
        Brush.radialGradient(listOf(lerp(face, Color.White, 0.35f), face, lerp(face, Color.Black, 0.18f)), Offset(cx - r * 0.35f, top - r * 0.4f), r * 1.6f),
        r, Offset(cx, top), alpha = alpha,
    )
    // A soft shine, smaller when pushed in.
    drawOval(Color.White, Offset(cx - r * 0.55f, top - r * 0.7f), Size(r * 0.7f, r * (0.38f - 0.12f * sink)), alpha = 0.35f * alpha)
    if (strong) drawCircle(outline, r, Offset(cx, top), style = Stroke(3.dp.toPx()), alpha = alpha)
}
