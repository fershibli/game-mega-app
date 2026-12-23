package io.github.fershibli.megagames.games.waterrings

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import kotlin.random.Random

/** Milliseconds between two frames while the water moves, and while everything rests. */
private const val FRAME_MS = 33L
private const val REST_MS = 100L
/** How long a press stays down when it comes from a screen reader's tap: a short puff. */
private const val PUFF_MS = 300L

/** Fewest presses that finished a tank, for each level. Kept in the [WorldStore], so a new game never erases it. */
@Serializable
data class WaterRingsRecords(val fewest: Map<String, Int> = emptyMap())

private const val RECORDS_KEY = "waterrings_fewest"

internal object WaterRingsRecordsStore {
    fun fewest(store: WorldStore?, difficulty: Difficulty): Int =
        store?.load(RECORDS_KEY, WaterRingsRecords.serializer())?.fewest?.get(difficulty.name) ?: 0

    fun offer(store: WorldStore, difficulty: Difficulty, presses: Int) {
        val now = store.load(RECORDS_KEY, WaterRingsRecords.serializer()) ?: WaterRingsRecords()
        val best = now.fewest[difficulty.name] ?: 0
        if (best != 0 && best <= presses) return
        store.save(RECORDS_KEY, WaterRingsRecords.serializer(), now.copy(fewest = now.fewest + (difficulty.name to presses)))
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
        WaterRings.newGame(host.difficulty, random.nextLong(), WaterRingsRecordsStore.fewest(store, host.difficulty))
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
    val amplitude by rememberUpdatedState(motion.amplitude)

    // A lesson's tank keeps moving while it is explained.
    LaunchedEffect(guide) { if (guide != null) running = true }

    GameTicker(running && !finishing, if (moving) FRAME_MS else REST_MS) {
        val dt = (if (moving) FRAME_MS else REST_MS) / 1000f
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
        moving = tank.busy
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
        frame++
    }

    // Every ring on a peg: the rings hop for a moment, then the game ends with the presses it took.
    val newBest = s.done && (s.record == 0 || s.pumps < s.record)
    val detail = listOfNotNull(
        stringResource(R.string.waterrings_final, s.pumps),
        if (newBest && s.record > 0) stringResource(R.string.waterrings_new_best) else null,
        if (!newBest && s.record > 0) stringResource(R.string.waterrings_best, s.record) else null,
    ).joinToString("\n")
    LaunchedEffect(s.done) {
        if (!s.done || lesson || host.finished) return@LaunchedEffect
        finishing = true
        tank.press(0, false)
        tank.press(1, false)
        withContext(Dispatchers.Default) { WaterRingsRecordsStore.offer(store, s.difficulty, s.pumps) }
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

    val status = buildString {
        append(stringResource(R.string.waterrings_status, s.placed, s.rings))
        append('\n')
        append(stringResource(R.string.waterrings_presses, s.pumps))
        if (s.record > 0) append(" · ").append(stringResource(R.string.waterrings_best, s.record))
    }

    GameLayout(
        status = { StatusPill(status, Modifier.testTag("waterrings-status").tutorialSpot("status")) },
        controls = {
            // The pumps keep their sides in every language: left is the left pump.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PumpPad(WaterRings.LEFT, stringResource(R.string.waterrings_left), stringResource(R.string.waterrings_left_description), guide, !finishing, Modifier.weight(1f), ::pump)
                    PumpPad(WaterRings.RIGHT, stringResource(R.string.waterrings_right), stringResource(R.string.waterrings_right_description), guide, !finishing, Modifier.weight(1f), ::pump)
                }
            }
        },
    ) {
        val description = stringResource(R.string.waterrings_tank, s.placed, s.rings)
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

/**
 * A pump's big button: holding it anywhere pumps water from that side, a tap gives a short puff.
 * In a lesson only the step's pump answers. A screen reader's tap gives a puff too.
 */
@Composable
private fun PumpPad(
    side: Int,
    label: String,
    description: String,
    guide: TutorialGuide?,
    enabled: Boolean,
    modifier: Modifier,
    onPump: (Int, Boolean) -> Unit,
) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val pace = currentPace
    val place = if (side == WaterRings.LEFT) "left" else "right"
    var down by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(18.dp)
    val allowed = enabled && guide.lets(place)
    val fill = if (down) p.primary.copy(alpha = 0.8f) else p.primary.copy(alpha = if (allowed) 1f else 0.5f)
    Box(
        modifier
            .fillMaxHeight()
            .tutorialSpot(place)
            .testTag("waterrings-$place")
            .semantics {
                role = Role.Button
                contentDescription = description
                selected = down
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
            }
            .clip(shape)
            .background(fill)
            .border(if (p.strongOutlines) 2.dp else 0.dp, p.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        val style = MaterialTheme.typography.titleLarge
        val arrow = if (side == WaterRings.LEFT) "◀ " else ""
        val after = if (side == WaterRings.RIGHT) " ▶" else ""
        BasicText(
            arrow + label + after, Modifier.clearAndSetSemantics { }.padding(horizontal = 8.dp),
            style = style.copy(color = p.onPrimary.copy(alpha = if (allowed) 1f else 0.5f), textAlign = TextAlign.Center),
            maxLines = 2, autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
        )
    }
}
