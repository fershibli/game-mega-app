package io.github.fershibli.megagames.games.domino

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.games.tricks.ScoreBar
import io.github.fershibli.megagames.games.tricks.ScoreCell
import io.github.fershibli.megagames.games.tricks.SeatLabel
import io.github.fershibli.megagames.games.tricks.TableColumn
import io.github.fershibli.megagames.games.tricks.TableCover
import io.github.fershibli.megagames.games.tricks.TableSide
import io.github.fershibli.megagames.games.tricks.rememberTableView
import io.github.fershibli.megagames.games.tricks.seatNames
import io.github.fershibli.megagames.games.tricks.sideOf
import io.github.fershibli.megagames.games.tricks.teamColors
import io.github.fershibli.megagames.games.tricks.teamNames
import io.github.fershibli.megagames.ui.art.pxToSp
import io.github.fershibli.megagames.ui.art.text
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.components.AppIcon
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.Seat
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.components.lets
import io.github.fershibli.megagames.ui.components.toWindow
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.wait
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val AI_PAUSE = 1000L
private const val DRAW_PAUSE = 600L
private const val END_PAUSE = 2500L

@Composable
fun DominoGame(host: GameHost) {
    val seats = host.setup.seats.takeIf { it == 2 || it == 4 } ?: 2
    LoadGame(host, DominoState.serializer(), { Domino.newGame(seats, Random.Default) }) { state ->
        if (!state.value.started) LaunchedEffect(Unit) { state.value = Domino.newGame(seats, Random.Default) } else DominoScreen(state, host)
    }
}

/** The place of a lesson for an end of the line. */
private fun endPlace(end: End) = if (end == End.LEFT) "end:left" else "end:right"

@Composable
private fun DominoScreen(state: MutableState<DominoState>, host: GameHost) {
    val s = state.value
    val res = LocalResources.current
    val pace = currentPace
    val together = host.setup.together
    // In a lesson, the guide says which tile, end or button may be touched; the computer answers
    // with its first move, which the lesson's position is built around.
    val guide = LocalTutorial.current
    val names = seatNames(s.seats, together, clockwise = false, pairs = true)
    val teams = teamNames(s.seats, together, names)
    val colors = teamColors(s.seats)
    val actor = Domino.actor(s)
    fun human(seat: Int) = together || seat == 0
    val view = rememberTableView(together, actor) { Seat(names[it], colors[it]) }
    var chosen by remember { mutableStateOf<Tile?>(null) }
    var hintEnd by remember { mutableStateOf<End?>(null) }
    val mine = actor >= 0 && human(actor) && actor == view.viewer && view.showsHand(actor)
    val tile = chosen?.takeIf { mine && it in s.hands[actor] && Domino.playable(s, it) }
    val ends = if (tile != null) Domino.endsFor(s, tile) else emptyList()

    LaunchedEffect(s.finished) {
        if (!s.finished) return@LaunchedEffect
        pace.wait(END_PAUSE)
        val final = res.getString(R.string.domino_final, teams[0], s.scores[0], teams[1], s.scores[1])
        val winner = if (s.scores[0] > s.scores[1]) 0 else 1
        if (together) host.finish(GameOutcome(true, res.getString(R.string.tricks_winner, teams[winner]) + "\n" + final, shared = true))
        else host.finish(GameOutcome(winner == 0, final))
    }

    LaunchedEffect(s) {
        if (s.finished || s.handOver || actor < 0 || human(actor)) return@LaunchedEffect
        if (guide != null) {
            pace.wait(500)
            val next = DominoAi.lessonStep(s)
            state.value = next
            val back = Domino.actor(next)
            if (back < 0 || human(back)) guide.completed()
            return@LaunchedEffect
        }
        pace.wait(if (s.last?.seat == actor && s.last.drew > 0) DRAW_PAUSE else AI_PAUSE)
        state.value = withContext(Dispatchers.Default) { DominoAi.step(s, host.difficulty, Random.Default) }
    }

    fun clear() {
        chosen = null
        hintEnd = null
    }

    fun place(end: End) {
        val t = tile ?: return
        Domino.play(s, t, end)?.let { state.value = it; clear() }
    }

    fun choose(t: Tile) {
        if (!mine) return
        if (t == tile && ends.size == 1) {
            place(ends.first())
            return
        }
        chosen = t
        hintEnd = null
    }

    fun draw() {
        Domino.draw(s)?.let { state.value = it; clear() }
    }

    fun pass() {
        Domino.pass(s)?.let { state.value = it; clear() }
    }

    if (guide != null) {
        SideEffect {
            guide.perform = { spot ->
                when {
                    spot == "draw" -> draw()
                    spot == "end:left" -> place(End.LEFT)
                    spot == "end:right" -> place(End.RIGHT)
                    spot.startsWith("hand:") -> s.hands[0].firstOrNull { it.toString() == spot.removePrefix("hand:") }?.let { chosen = it }
                    else -> Unit
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        GameLayout(
            status = {
                val text = when {
                    s.finished -> stringResource(R.string.domino_final, teams[0], s.scores[0], teams[1], s.scores[1])
                    s.handOver -> stringResource(R.string.domino_hand_over)
                    mine && tile != null && ends.size > 1 -> stringResource(R.string.domino_prompt_end)
                    mine && tile != null -> stringResource(R.string.domino_prompt_again)
                    mine && Domino.mustDraw(s) -> stringResource(R.string.domino_must_draw)
                    mine && Domino.mustPass(s) -> stringResource(R.string.domino_must_pass)
                    mine && s.opening != null -> stringResource(R.string.domino_prompt_first, s.opening.label)
                    mine && together -> names[actor] + ": " + stringResource(R.string.domino_prompt_tile)
                    mine -> stringResource(R.string.domino_prompt_tile)
                    !together && s.seats == 4 && actor == 2 -> stringResource(R.string.tricks_partner_turn)
                    together && actor >= 0 -> stringResource(R.string.tricks_player_turn, names[actor])
                    else -> stringResource(R.string.computer_turn)
                }
                StatusPill(text, emphasized = mine || s.handOver)
            },
            controls = {
                ActionBar {
                    when {
                        s.handOver -> BigButton(stringResource(R.string.tricks_next_hand), { state.value = Domino.nextHand(s, Random.Default); clear() }, icon = AppIcon.NEXT, enabled = !s.finished)
                        mine && Domino.mustDraw(s) -> BigButton(stringResource(R.string.domino_draw), { draw(); guide?.completed() }, Modifier.tutorialSpot("draw"), icon = AppIcon.PLUS, enabled = guide.lets("draw"))
                        mine && Domino.mustPass(s) -> BigButton(stringResource(R.string.domino_pass), { pass() }, icon = AppIcon.NEXT, enabled = guide.lets("pass"))
                        else -> {
                            if (ends.size > 1) {
                                for (end in ends) {
                                    val n = if (end == End.LEFT) s.leftEnd else s.rightEnd
                                    BigButton(stringResource(R.string.domino_on_end, n ?: 0), { place(end) }, icon = AppIcon.CHECK, enabled = guide.lets(endPlace(end)), compact = true)
                                }
                            } else {
                                BigButton(stringResource(R.string.domino_play), { ends.firstOrNull()?.let { place(it) } }, icon = AppIcon.CHECK,
                                    enabled = tile != null && ends.isNotEmpty() && guide.lets(endPlace(ends.first())), compact = true)
                            }
                            BigButton(stringResource(R.string.hint), {
                                DominoAi.hint(s)?.let { m ->
                                    chosen = m.tile
                                    hintEnd = m.end
                                }
                            }, icon = AppIcon.HINT, style = ButtonStyle.SECONDARY, enabled = mine && guide == null, compact = true)
                        }
                    }
                }
            },
        ) {
            val p = LocalPalette.current
            TableColumn {
                ScoreBar {
                    ScoreCell(teams[0], "${s.scores[0]}", p.primary)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.domino_goal, Domino.TARGET), color = p.text, style = MaterialTheme.typography.titleSmall)
                        if (s.seats == 2) Text(stringResource(R.string.domino_stock, s.stock.size), color = p.textMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                    ScoreCell(teams[1], "${s.scores[1]}", p.danger)
                }
                val result = s.result
                if (result != null) HandResult(s, result, names, teams) else OtherSeats(s, view.viewer, names, colors, actor)
                LineBoard(
                    s, chosenEnds = ends, hintEnd = if (tile != null) hintEnd else null, active = mine, chosenDouble = tile?.double == true,
                    onEnd = { end -> if (guide == null || guide.allows(endPlace(end))) place(end) },
                )
                LastMove(s, names)
                val viewer = view.viewer
                if (viewer >= 0 && view.showsHand(actor) && !s.handOver) {
                    if (together) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { SeatLabel(names[viewer], actor == viewer, colors[viewer]) }
                    HandTiles(
                        s.hands[viewer], chosen = tile, hint = if (hintEnd != null) tile else null,
                        playable = { mine && Domino.playable(s, it) }, enabled = mine,
                        onTap = { t -> if (guide == null || guide.allows("hand:$t")) { choose(t); guide?.completed() } },
                    )
                }
            }
        }
        TableCover(view)
    }
}

/**
 * End of a hand: who went out (or that the line closed) on top, then the two sides side by side,
 * each with its name, the tiles left in its hands (face up now), their pips and the points it
 * scores, all in its own color, so every number sits next to the side it belongs to.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HandResult(s: DominoState, result: DominoResult, names: List<String>, teams: List<String>) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    val sideColors = listOf(p.primary, p.danger)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(p.surface).padding(14.dp).testTag("hand-result"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val headline = if (result.outSeat >= 0) stringResource(R.string.domino_out, names[result.outSeat]) else stringResource(R.string.domino_blocked)
        Text(headline, color = p.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        if (result.outSeat < 0) {
            Text(stringResource(R.string.domino_blocked_note), color = p.textMuted, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (team in 0..1) {
                val won = result.winner == team
                val color = sideColors[team]
                val box = RoundedCornerShape(14.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(box)
                        .background(if (won) color.copy(alpha = 0.12f) else p.surfaceAlt)
                        .border(if (won) 3.dp else 1.dp, if (won) color else p.outline.copy(alpha = 0.5f), box)
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("hand-result-side-$team"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(12.dp).background(color, CircleShape))
                        Text(teams[team], color = p.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Text(
                        "+${result.points[team]}", color = if (won) color else p.textMuted,
                        style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold,
                    )
                    val left = s.hands.indices.filter { Domino.team(it) == team }.flatMap { s.hands[it] }
                    if (left.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (t in left) {
                                Canvas(Modifier.size(46.dp, 23.dp).semantics { contentDescription = t.label }) { drawTile(t.a, t.b, Offset.Zero, size, p) }
                            }
                        }
                    }
                    Text(stringResource(R.string.domino_in_hand, result.pips[team]), color = p.text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
            }
        }
        val note = if (result.winner < 0) stringResource(R.string.domino_tie_note)
        else stringResource(R.string.domino_points_go, result.points[result.winner], teams[1 - result.winner], teams[result.winner])
        Text(note, color = p.text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

/** The other seats: name, team dot and the backs of their tiles, laid out as around a table. */
@Composable
private fun OtherSeats(s: DominoState, viewer: Int, names: List<String>, colors: List<Color?>, actor: Int) {
    val p = LocalPalette.current
    val me = viewer.coerceAtLeast(0)
    val others = (0 until s.seats).filter { it != me }
    // Left, across, right, as the person holding the phone sees them.
    val order = listOf(TableSide.LEFT, TableSide.TOP, TableSide.RIGHT)
    val sorted = others.sortedBy { order.indexOf(sideOf(it, viewer, s.seats, clockwise = false)) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
        for (seat in sorted) {
            val n = s.hands[seat].size
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.testTag("domino-seat-$seat")) {
                SeatLabel(names[seat], actor == seat, colors[seat])
                Box(Modifier.padding(top = 4.dp).size(70.dp, 34.dp).semantics { contentDescription = "${names[seat]}: $n" }, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.height * 0.5f
                        val shown = n.coerceAtMost(7)
                        val step = if (shown <= 1) 0f else (size.width - w) / (shown - 1)
                        for (k in 0 until shown) drawTileBack(Offset(k * step, 0f), Size(w, size.height), p)
                    }
                    Text(
                        "$n", Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape).padding(horizontal = 8.dp),
                        color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/**
 * The line of tiles on the table. While it is the person's turn the open ends glow where the next
 * tile goes; with a tile chosen, the ends it fits glow bright and a touch on one plays it there.
 */
@Composable
private fun LineBoard(s: DominoState, chosenEnds: List<End>, hintEnd: End?, active: Boolean, chosenDouble: Boolean, onEnd: (End) -> Unit) {
    val p = LocalPalette.current
    val scale = LocalSettings.current.pieceScale
    val density = LocalDensity.current
    val guide = LocalTutorial.current
    val layout = remember(s.line, s.leftCount) { DominoLayout.layout(s.line, s.leftCount) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth().tutorialSpot("line")) {
        // The table is as wide as a row with its turns; a double at the very end of a row, or just
        // after a turn, can reach a little farther, and then the tiles get a little smaller to fit.
        val left = minOf(layout.minX, -DominoLayout.WIDTH / 2)
        val right = maxOf(layout.maxX, DominoLayout.WIDTH / 2)
        val cell: Dp = minOf(maxWidth / (right - left + 0.4f), (36 * scale).dp)
        val top = -layout.minY + 0.4f
        val height = cell * (layout.maxY - layout.minY + 0.8f)
        val cellPx = with(density) { cell.toPx() }
        val widthPx = with(density) { maxWidth.toPx() }
        val origin = Offset(widthPx / 2 - (left + right) / 2 * cellPx, top * cellPx)
        val minTouch = with(density) { 48.dp.toPx() }
        fun slot(end: End) = layout.slot(end, double = chosenDouble && end in chosenEnds)
        fun touchRect(end: End): Rect {
            val r = boxRect(slot(end), cellPx, origin)
            val dx = ((minTouch - r.width) / 2).coerceAtLeast(0f)
            val dy = ((minTouch - r.height) / 2).coerceAtLeast(0f)
            return Rect(r.left - dx, r.top - dy, r.right + dx, r.bottom + dy)
        }
        if (guide != null) {
            SideEffect {
                guide.resolver = { place ->
                    val c = coordinates
                    when {
                        c == null -> null
                        place == "end:left" -> c.toWindow(touchRect(End.LEFT))
                        place == "end:right" -> c.toWindow(touchRect(End.RIGHT))
                        else -> null
                    }
                }
            }
        }
        val l = s.leftEnd
        val r = s.rightEnd
        val description = if (l == null || r == null) stringResource(R.string.domino_empty_line) else stringResource(R.string.domino_line_ends, l, r)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .testTag("domino-line")
                .onGloballyPositioned { coordinates = it }
                .semantics { contentDescription = description }
                .pointerInput(chosenEnds, chosenDouble, active, layout, cellPx, widthPx) {
                    detectTapGestures { at ->
                        val end = chosenEnds.firstOrNull { touchRect(it).contains(at) }
                        if (end != null) onEnd(end)
                    }
                },
        ) {
            drawDominoLine(s.line, layout, cellPx, origin, p)
            if (active) {
                val gap = cellPx * 0.04f
                val shown = if (s.line.isEmpty()) listOf(End.RIGHT) else listOf(End.LEFT, End.RIGHT)
                for (end in shown) {
                    val rect = boxRect(slot(end), cellPx, origin)
                    val bright = end in chosenEnds
                    val color = if (bright && end == hintEnd) p.hint else p.highlight
                    drawSlot(rect.topLeft + Offset(gap, gap), Size(rect.width - gap * 2, rect.height - gap * 2), color, bright)
                    // The number of the end, big, so the slot and its button ("On the 4") go together.
                    val n = (if (end == End.LEFT) l else r) ?: continue
                    drawCircle(Color.Black.copy(alpha = if (bright) 0.7f else 0.45f), cellPx * 0.42f, rect.center)
                    text(measurer, n.toString(), rect.center, if (bright) Color.White else Color.White.copy(alpha = 0.8f), pxToSp(cellPx * 0.6f))
                }
            }
        }
    }
}

/** What happened last: "Right played 6-3", "Computer passed" or "Computer bought tiles: 2". */
@Composable
private fun LastMove(s: DominoState, names: List<String>) {
    val m = s.last ?: return
    val text = when {
        m.tile != null -> stringResource(R.string.domino_played, names[m.seat], m.tile.label)
        m.passed -> stringResource(R.string.domino_passed, names[m.seat])
        else -> stringResource(R.string.domino_drew, names[m.seat], m.drew)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Text(
            text, Modifier.clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.3f)).padding(horizontal = 12.dp, vertical = 4.dp).testTag("domino-last"),
            color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
    }
}

/**
 * The tiles of the person holding the phone, standing up as on a rack, as big as the screen allows.
 * Tiles that fit no end are dimmed; the chosen tile rises with a ring.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HandTiles(hand: List<Tile>, chosen: Tile?, hint: Tile?, playable: (Tile) -> Boolean, enabled: Boolean, onTap: (Tile) -> Unit) {
    val p = LocalPalette.current
    val scale = LocalSettings.current.pieceScale
    val sorted = hand.sortedWith(compareBy({ it.a }, { it.b }))
    BoxWithConstraints(Modifier.fillMaxWidth().tutorialSpot("hand").testTag("domino-hand"), contentAlignment = Alignment.Center) {
        val gap = 6.dp
        val w = minOf((56 * scale).dp, (maxWidth - gap * 6) / 7)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(gap)) {
            for (t in sorted) {
                val isChosen = t == chosen
                val fits = playable(t)
                Box(
                    Modifier
                        .padding(top = if (isChosen) 0.dp else 12.dp, bottom = if (isChosen) 12.dp else 0.dp)
                        .size(w, w * 2)
                        .tutorialSpot("hand:$t")
                        .testTag("domino-tile-$t")
                        .clickable(enabled = enabled, role = Role.Button) { onTap(t) }
                        .semantics { contentDescription = t.label; this.selected = isChosen },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawTile(t.a, t.b, Offset.Zero, size, p, ring = when {
                            isChosen && t == hint -> p.hint
                            isChosen -> p.highlight
                            else -> null
                        }, dimmed = enabled && !fits)
                    }
                }
            }
        }
    }
}
