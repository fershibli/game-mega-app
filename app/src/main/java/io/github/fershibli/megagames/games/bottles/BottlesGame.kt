package io.github.fershibli.megagames.games.bottles

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.components.AppIcon
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.components.LocalAskRestart
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.components.lets
import io.github.fershibli.megagames.ui.components.toWindow
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.spec
import io.github.fershibli.megagames.ui.theme.wait
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BottlesGame(host: GameHost) {
    LoadGame(host, BottlesState.serializer(), { Bottles.newGame(host.difficulty, Random.Default, Bottles.sizeOf(host.variant?.key)) }) { state -> BottlesScreen(state, host) }
}

/** What the status line says after a touch that could not pour. */
private enum class Note { NONE, PICK, CANNOT }

/** The bottle named by a place of a lesson ("bottle:3"), or `null`. */
private fun bottleOf(place: String): Int? = place.removePrefix("bottle:").takeIf { place.startsWith("bottle:") }?.toIntOrNull()

@Composable
private fun BottlesScreen(state: MutableState<BottlesState>, host: GameHost) {
    val askRestart = LocalAskRestart.current
    val s = state.value
    val p = LocalPalette.current
    val pace = currentPace
    val motion = currentMotion
    val res = LocalResources.current
    val scope = rememberCoroutineScope()
    val guide = LocalTutorial.current
    val painter = remember { BottlesPainter() }

    var selected by remember { mutableIntStateOf(-1) }
    var note by remember { mutableStateOf(Note.NONE) }
    // Each bottle rises a little when it is picked up.
    val lifts = remember(s.start.size) { List(s.start.size) { Animatable(0f) } }
    // The bottle that refused a pour shakes.
    var shaking by remember { mutableIntStateOf(-1) }
    val shake = remember { Animatable(1f) }
    // The pour being shown and how far it has gone (0 to 1).
    var show by remember { mutableStateOf<PourShow?>(null) }
    val progress = remember { Animatable(0f) }
    var pourJob by remember { mutableStateOf<Job?>(null) }
    // The bottles hop one after the other at the end.
    val cheer = remember { Animatable(0f) }
    var board by remember { mutableStateOf<LayoutCoordinates?>(null) }

    fun lower(i: Int) {
        if (i !in lifts.indices) return
        scope.launch { lifts[i].animateTo(0f, motion.spec(if (state.value.size == Bottles.LARGE) 360 else 180)) }
    }

    /** Ends the pour on screen at once: a new touch never waits for the last one. */
    fun settle() {
        pourJob?.cancel()
        pourJob = null
        show = null
    }

    fun pour(from: Int, to: Int) {
        val now = state.value
        val pour = Bottles.pourOf(now.bottles, now.capacity, from, to) ?: return
        val lifted = lifts[from].value
        scope.launch { lifts[from].snapTo(0f) }
        show = PourShow(pour, now.bottles[from], now.bottles[to], lifted)
        state.value = Bottles.pour(now, from, to)
        pourJob = scope.launch {
            progress.snapTo(0f)
            progress.animateTo(1f, motion.spec(pourMillis(now.size, pour.amount), LinearEasing))
            show = null
        }
    }

    fun tap(i: Int) {
        settle()
        val now = state.value
        if (now.solved || host.finished || i !in now.bottles.indices) return
        val from = selected
        when {
            from < 0 -> {
                if (now.bottles[i].isEmpty()) return
                selected = i
                note = Note.PICK
                scope.launch { lifts[i].animateTo(1f, motion.spec(if (now.size == Bottles.LARGE) 360 else 200)) }
            }
            from == i -> {
                selected = -1
                note = Note.NONE
                lower(i)
            }
            Bottles.pourOf(now.bottles, now.capacity, from, i) != null -> {
                selected = -1
                note = Note.NONE
                pour(from, i)
            }
            else -> {
                selected = -1
                note = Note.CANNOT
                lower(from)
                shaking = i
                scope.launch {
                    shake.snapTo(0f)
                    shake.animateTo(1f, motion.spec(420, LinearEasing))
                }
            }
        }
    }

    fun undo() {
        settle()
        if (selected >= 0) lower(selected)
        selected = -1
        note = Note.NONE
        state.value = Bottles.undo(state.value)
    }

    fun hint() {
        settle()
        if (selected >= 0) lower(selected)
        selected = -1
        note = Note.NONE
        val now = state.value
        scope.launch {
            val h = withContext(Dispatchers.Default) { Bottles.hint(now) }
            if (state.value == now) state.value = h
        }
    }

    fun restart() {
        settle()
        if (selected >= 0) lower(selected)
        selected = -1
        note = Note.NONE
        state.value = Bottles.restart(state.value)
    }

    LaunchedEffect(s.solved) {
        if (!s.solved) return@LaunchedEffect
        // The last pour ends on screen before the bottles celebrate.
        snapshotFlow { show }.first { it == null }
        cheer.snapTo(0f)
        cheer.animateTo(1f, motion.spec(1300, LinearEasing))
        pace.wait(500)
        val detail = buildString {
            append(res.getString(R.string.bottles_done_moves, s.moves))
            if (s.hints > 0) append('\n').append(res.getString(R.string.bottles_hints_used, s.hints))
        }
        host.finish(GameOutcome(true, detail))
    }

    if (guide != null) {
        SideEffect {
            guide.perform = { spot ->
                when (spot) {
                    "undo" -> undo()
                    "hint" -> hint()
                    else -> bottleOf(spot)?.let { tap(it) }
                }
            }
            guide.resolver = { place ->
                board?.takeIf { it.isAttached }?.let { c ->
                    val v = painter.view(s.bottles.size, s.capacity, c.size.width.toFloat(), c.size.height.toFloat(), s.size)
                    val i = bottleOf(place)
                    when {
                        i != null && i in s.bottles.indices -> c.toWindow(v.area(i))
                        place == "board" -> c.toWindow(v.all())
                        else -> null
                    }
                }
            }
        }
    }

    GameLayout(
        status = {
            val line = when {
                s.solved -> stringResource(R.string.bottles_done)
                s.hintFrom == Bottles.STUCK -> stringResource(R.string.bottles_stuck)
                s.hintFrom >= 0 -> stringResource(R.string.bottles_hint_move)
                note == Note.PICK -> stringResource(R.string.bottles_pick)
                note == Note.CANNOT -> stringResource(R.string.bottles_cannot)
                else -> stringResource(R.string.bottles_goal)
            }
            // Always three lines tall, so the shelf never jumps when the message under the moves gets shorter or longer.
            StatusPill(Modifier.testTag("bottles-status"), emphasized = s.solved) {
                Text(
                    stringResource(R.string.bottles_moves, s.moves) + "\n" + line, Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    color = if (s.solved) p.onPrimary else p.text, style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center, minLines = 3, maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
        },
        controls = {
            val playing = !s.solved && !host.finished
            ActionBar {
                BigButton(
                    stringResource(R.string.undo), { undo(); guide?.completed() }, Modifier.tutorialSpot("undo").testTag("bottles-undo"),
                    icon = AppIcon.UNDO, style = ButtonStyle.SECONDARY, enabled = playing && s.history.isNotEmpty() && guide.lets("undo"), compact = true,
                )
                BigButton(
                    stringResource(R.string.hint), { hint(); guide?.completed() }, Modifier.tutorialSpot("hint").testTag("bottles-hint"),
                    icon = AppIcon.HINT, style = ButtonStyle.SECONDARY, enabled = playing && guide.lets("hint"), compact = true,
                )
                BigButton(
                    stringResource(R.string.bottles_restart), { askRestart { restart() } }, Modifier.testTag("bottles-restart"),
                    icon = AppIcon.NEW_GAME, style = ButtonStyle.SECONDARY, enabled = playing && s.moves > 0 && guide == null, compact = true,
                )
            }
        },
    ) {
        val description = stringResource(R.string.bottles_board, s.bottles.size)
        Canvas(
            Modifier
                .fillMaxSize()
                .padding(6.dp)
                .semantics { contentDescription = description }
                .testTag("bottles-board")
                .onGloballyPositioned { board = it }
                .pointerInput(s.bottles.size, s.capacity, s.size) {
                    detectTapGestures { pos ->
                        val v = painter.view(s.bottles.size, s.capacity, size.width.toFloat(), size.height.toFloat(), s.size)
                        val i = v.hit(pos)
                        if (guide != null && !guide.allows(if (i >= 0) "bottle:$i" else null)) return@detectTapGestures
                        if (i < 0) {
                            if (selected >= 0) lower(selected)
                            selected = -1
                            note = Note.NONE
                            return@detectTapGestures
                        }
                        tap(i)
                        guide?.completed()
                    }
                },
        ) {
            val v = painter.view(s.bottles.size, s.capacity, size.width, size.height, s.size)
            painter.draw(
                this, v, s, p, { lifts.getOrNull(it)?.value ?: 0f }, shaking, shake.value, show, progress.value, cheer.value,
            )
        }
    }
}
