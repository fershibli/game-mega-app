package io.github.fershibli.megagames.games.buraco

import io.github.fershibli.megagames.ui.theme.wait
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.spec
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.SeatChip
import io.github.fershibli.megagames.games.cards.SeatMark
import io.github.fershibli.megagames.games.cards.tableSeat
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.ui.art.drawCard
import io.github.fershibli.megagames.ui.art.drawCardBack
import io.github.fershibli.megagames.ui.art.drawCardSlot
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.components.AppIcon
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.Handoff
import io.github.fershibli.megagames.ui.components.HandoffOverlay
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.components.lets
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalGameLanguage
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun BuracoGame(host: GameHost) {
    // The table chosen at the table screen (seats and teams); two players otherwise.
    val players = host.setup.seats.takeIf { seats -> Buraco.TABLES.any { it.first == seats } } ?: 2
    val sides = host.setup.teams.takeIf { players to it in Buraco.TABLES } ?: Buraco.defaultSides(players)
    LoadGame(host, BuracoState.serializer(), { Buraco.deal(Random.Default, players, sides) }) { state -> BuracoScreen(state, host) }
}

private val SUIT_ORDER = listOf(Suit.SPADES, Suit.HEARTS, Suit.CLUBS, Suit.DIAMONDS)

/** Hand order: by suit (alternating colors), then rank, wild 2s at the end. */
private fun sortHand(hand: List<Card>) = hand.sortedWith(compareBy({ if (it.rank == 2) 1 else 0 }, { SUIT_ORDER.indexOf(it.suit) }, { it.rank }))

@Composable
private fun BuracoScreen(state: MutableState<BuracoState>, host: GameHost) {
    val s = state.value
    val context = LocalResources.current
    var selected by remember { mutableStateOf<Set<Card>>(emptySet()) }
    var error by remember { mutableStateOf<BuracoError?>(null) }
    var afterDraw by remember { mutableStateOf<BuracoState?>(null) }
    val scale = LocalSettings.current.pieceScale
    val p = LocalPalette.current
    // In a lesson, the guide says which card, pile or button may be touched; the computer waits.
    val guide = LocalTutorial.current

    // Taking turns on this phone: every seat is a person, and the phone is passed after each turn.
    val together = host.setup.together
    // More than two at the table: the other seats are shown in a row, with each side's points.
    val many = s.players > 2
    val handoff = remember { Handoff() }
    // The seat whose hand is shown. Taking turns, nobody's until the first person says "ready".
    var viewer by remember { mutableIntStateOf(if (together) -1 else YOU) }
    fun human(seat: Int) = together || seat == YOU
    val names = seatNames(s.players, s.partners, together)
    val mySide = if (viewer >= 0) s.side(viewer) else 0
    fun sideName(side: Int): String {
        val seats = s.seatsOf(side).map { "${it + 1}" }
        return when {
            !s.partners -> names[side]
            !together && side == mySide -> context.getString(R.string.buraco_us)
            !together && s.sides == 2 -> context.getString(R.string.buraco_them)
            seats.size == 2 -> context.getString(R.string.buraco_pair, seats[0], seats[1])
            else -> context.getString(R.string.buraco_trio, seats[0], seats[1], seats[2])
        }
    }

    val pace = currentPace
    LaunchedEffect(error) { if (error != null) { pace.wait(3500); error = null } }

    LaunchedEffect(s.finished) {
        if (!s.finished) return@LaunchedEffect
        val totals = List(s.sides) { Buraco.score(s, it).total }
        val best = totals.max()
        val winners = totals.indices.filter { totals[it] == best }
        val lines = buildList {
            when {
                !together && !many -> add(context.getString(R.string.buraco_points, totals[0], totals[1]))
                s.sides == 2 -> add(context.getString(R.string.buraco_points_sides, sideName(0), totals[0], sideName(1), totals[1]))
                else -> totals.forEachIndexed { side, total -> add(context.getString(R.string.buraco_side_points, sideName(side), total)) }
            }
            when {
                s.wentOut < 0 -> add(context.getString(R.string.buraco_deck_over))
                !together && s.wentOut == YOU -> add(context.getString(R.string.buraco_went_out_you))
                !together && !many -> add(context.getString(R.string.buraco_went_out_ai))
                else -> add(context.getString(R.string.buraco_went_out_seat, names[s.wentOut]))
            }
            if (together || s.sides > 2) {
                add(if (winners.size == 1) context.getString(R.string.buraco_winner, sideName(winners[0])) else context.getString(R.string.buraco_tie))
            }
        }
        pace.wait(1200)
        host.finish(GameOutcome(together || winners == listOf(0), lines.joinToString("\n"), shared = together))
    }

    // Computer seats play their whole turn, shown step by step.
    LaunchedEffect(s.turn, s.finished) {
        if (human(s.turn) || s.finished || guide != null) return@LaunchedEffect
        pace.wait(900)
        val steps = withContext(Dispatchers.Default) { BuracoAi.playTurn(state.value, host.difficulty, Random.Default) }
        for (st in steps) {
            state.value = st
            pace.wait(750)
        }
    }

    // Taking turns: when the turn moves to another person, cover the hand and ask to pass the phone.
    LaunchedEffect(s.turn, s.finished) {
        if (together && !s.finished && s.turn != viewer) handoff.passTo(tableSeat(p, s.turn, names[s.turn]))
    }

    fun handle(r: BuracoResult) {
        when (r) {
            is BuracoResult.Ok -> { state.value = r.state; selected = emptySet() }
            is BuracoResult.Error -> error = r.reason
        }
    }

    val myTurn = s.turn == viewer && human(s.turn) && !s.finished && handoff.showsPrivate

    fun draw() {
        val next = Buraco.drawFromStock(s)
        state.value = next
        afterDraw = next
    }
    fun takePile() {
        Buraco.takeDiscardPile(s)?.let { state.value = it; afterDraw = it }
    }
    fun discard() {
        if (selected.size != 1) error = BuracoError.SELECT_ONE else handle(Buraco.discard(s, selected.first()))
    }
    fun meld() = handle(Buraco.meldNew(s, selected.toList()))
    fun addTo(meld: Int) = handle(Buraco.addToMeld(s, meld, selected.toList()))
    fun toggle(card: Card) {
        selected = if (card in selected) selected - card else selected + card
    }
    if (guide != null) {
        SideEffect {
            val hand = s.hands[viewer.coerceAtLeast(0)]
            guide.perform = { spot ->
                when {
                    spot == "draw" -> draw()
                    spot == "pile" -> takePile()
                    spot == "meld" -> meld()
                    spot == "discard" -> discard()
                    spot.startsWith("sequence:") -> spot.removePrefix("sequence:").toIntOrNull()?.let { addTo(it) }
                    // "cards:4H,5H,6H" chooses several cards of the hand at once.
                    spot.startsWith("cards:") -> spot.removePrefix("cards:").split(",").forEach { name -> hand.firstOrNull { it.toString() == name }?.let { toggle(it) } }
                    spot.startsWith("hand:") -> hand.firstOrNull { it.toString() == spot.removePrefix("hand:") }?.let { toggle(it) }
                    else -> Unit
                }
            }
            // Several cards: the place that holds all of them, each a place of its own.
            guide.resolver = { place ->
                if (!place.startsWith("cards:")) null
                else place.removePrefix("cards:").split(",").mapNotNull { guide.rect("hand:$it") }.takeIf { it.isNotEmpty() }
                    ?.let { r -> Rect(r.minOf { it.left }, r.minOf { it.top }, r.maxOf { it.right }, r.maxOf { it.bottom }) }
            }
        }
    }
    val showHand = viewer >= 0 && handoff.showsPrivate
    Box(Modifier.fillMaxSize()) {
        GameLayout(
            status = {
                val text = when {
                    error != null -> stringResource(
                        when (error) {
                            BuracoError.INVALID_SEQUENCE -> R.string.buraco_err_invalid
                            BuracoError.KEEP_A_CARD -> R.string.buraco_err_keep
                            BuracoError.NEED_CLEAN_CANASTA -> R.string.buraco_err_canasta
                            BuracoError.SELECT_ONE -> R.string.buraco_err_select_one
                            else -> R.string.buraco_prompt_play
                        },
                    )
                    !myTurn && (together || many) && !s.finished -> stringResource(R.string.buraco_playing, names[s.turn])
                    !myTurn -> stringResource(R.string.computer_turn)
                    !s.drawn -> stringResource(R.string.buraco_prompt_draw)
                    selected.isNotEmpty() && s.melds[mySide].isNotEmpty() -> stringResource(R.string.buraco_prompt_add)
                    else -> stringResource(R.string.buraco_prompt_play)
                }
                // Taking turns, every instruction starts with who is playing.
                StatusPill(if (together && myTurn && error == null) names[s.turn] + " · " + text else text, emphasized = error != null || (myTurn && !s.drawn))
            },
            controls = {
                ActionBar {
                    if (myTurn && !s.drawn) {
                        BigButton(stringResource(R.string.buraco_draw), { draw(); guide?.completed() }, icon = AppIcon.PLUS, enabled = guide.lets("draw"), compact = true)
                        BigButton(
                            stringResource(R.string.buraco_take_pile, s.discard.size), { takePile(); guide?.completed() }, icon = AppIcon.UNDO, style = ButtonStyle.SECONDARY,
                            enabled = s.discard.isNotEmpty() && guide.lets("pile"), compact = true,
                        )
                    } else {
                        BigButton(
                            stringResource(R.string.buraco_discard), { discard(); guide?.completed() }, Modifier.tutorialSpot("discard"), icon = AppIcon.CHECK,
                            enabled = myTurn && selected.size == 1 && guide.lets("discard"), compact = true,
                        )
                        BigButton(
                            stringResource(R.string.buraco_meld), { meld(); guide?.completed() }, Modifier.tutorialSpot("meld"), icon = AppIcon.PLUS, style = ButtonStyle.SECONDARY,
                            enabled = myTurn && selected.size >= 3 && guide.lets("meld"), compact = true,
                        )
                        BigButton(stringResource(R.string.undo), {
                            afterDraw?.let { state.value = it; selected = emptySet() }
                        }, icon = AppIcon.UNDO, style = ButtonStyle.SECONDARY, enabled = myTurn && afterDraw != null && afterDraw != s && guide.lets("undo"), compact = true)
                    }
                }
            },
        ) {
            val french = LocalGameLanguage.current == AppLanguage.FRENCH
            val meldCard = (30 * scale).dp
            val handCard = (48 * scale).dp
            val me = viewer.coerceAtLeast(0)
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.felt, p.feltDark)))) {
                // The running score of every side, fixed above the table so it stays in view while the
                // table scrolls. A lesson leaves it out: its card takes that room, and the hand must stay
                // on screen to be touched.
                if (guide == null) SideScores(s, mySide, ::sideName, Modifier.padding(start = 10.dp, top = 10.dp, end = 10.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val morto = " · " + stringResource(R.string.buraco_morto_taken)
                    if (many) {
                        // The others, where they sit, from the left round to the right (with four: left,
                        // across and right). Left and right are the physical sides, so this row is never
                        // mirrored; with five others it wraps.
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            FlowRow(
                                Modifier.fillMaxWidth().testTag("buraco-seats"),
                                horizontalArrangement = Arrangement.SpaceEvenly, verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (k in s.players - 1 downTo 1) {
                                    val seat = (me + k) % s.players
                                    SeatChip(seat, names[seat], s.hands[seat].size, active = !s.finished && s.turn == seat)
                                }
                            }
                        }
                    }
                    // The other sides' sequences, in playing order after yours.
                    for (k in 1 until s.sides) {
                        val side = (mySide + k) % s.sides
                        val label = when {
                            !many -> names[side] + " · " + pluralStringResource(R.plurals.buraco_cards, s.hands[side].size, s.hands[side].size)
                            s.sides == 2 -> stringResource(R.string.buraco_their_sequences)
                            else -> sideName(side)
                        }
                        SectionLabel(label + if (s.tookMorto[side]) morto else "")
                        MeldArea(s.melds[side], meldCard, french, onClick = null)
                    }

                    // Deck, discard pile and mortos
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        PileView(stringResource(R.string.buraco_deck) + " (${s.stock.size})", (60 * scale).dp, enabled = myTurn && !s.drawn && guide.lets("draw"), place = "draw", onClick = {
                            draw()
                            guide?.completed()
                        }) { size, _ ->
                            if (s.stock.isNotEmpty()) drawCardBack(Offset.Zero, size, p) else drawCardSlot(Offset.Zero, size, p.cardFace)
                        }
                        PileView(stringResource(R.string.buraco_pile) + " (${s.discard.size})", (60 * scale).dp, enabled = myTurn && !s.drawn && s.discard.isNotEmpty() && guide.lets("pile"), place = "pile", onClick = {
                            takePile()
                            guide?.completed()
                        }) { size, measurer ->
                            if (s.discard.isNotEmpty()) drawCard(s.discard.last(), Offset.Zero, size, p, measurer, french = french) else drawCardSlot(Offset.Zero, size, p.cardFace)
                        }
                        PileView(stringResource(R.string.buraco_morto) + " ×${s.mortos.size}", (40 * scale).dp, enabled = false, place = "morto", onClick = {}) { size, _ ->
                            repeat(s.mortos.size) { k -> drawCardBack(Offset(k * size.width * 0.18f, 0f), Size(size.width * 0.82f, size.height * 0.82f), p) }
                        }
                    }

                    // My side's sequences (shared with the partner)
                    SectionLabel(stringResource(if (s.partners) R.string.buraco_our_sequences else R.string.buraco_your_sequences) + if (s.tookMorto[mySide]) morto else "")
                    MeldArea(
                        s.melds[mySide], meldCard, french, place = "sequence",
                        onClick = if (myTurn && s.drawn && selected.isNotEmpty()) { i -> if (guide == null || guide.allows("sequence:$i")) { addTo(i); guide?.completed() } } else null,
                    )

                    // My hand (only the backs while the phone is being passed)
                    val hand = s.hands[if (viewer >= 0) viewer else s.turn]
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (many || together) SeatMark(me, size = 18.dp)
                        // While the hand is shown, what its cards would take off at the end.
                        val handPoints = if (showHand) " · " + stringResource(R.string.buraco_meld_points, -Buraco.handPoints(s, me)) else ""
                        SectionLabel(stringResource(R.string.buraco_your_hand) + " (${hand.size})" + handPoints)
                    }
                    FlowRow(Modifier.testTag("buraco-hand").tutorialSpot("hand"), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!showHand) {
                            repeat(hand.size) { CardBackView(handCard, Modifier.padding(top = 8.dp)) }
                        } else {
                            for (card in sortHand(hand)) {
                                val isSel = card in selected
                                CardView(card, handCard, isSel, french, Modifier
                                    .padding(top = if (isSel) 0.dp else 8.dp, bottom = if (isSel) 8.dp else 0.dp)
                                    .tutorialSpot("hand:$card")
                                    .clickable(enabled = myTurn && s.drawn, role = Role.Checkbox) {
                                        if (guide == null || guide.allows("hand:$card")) {
                                            toggle(card)
                                            guide?.completed()
                                        }
                                    })
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
        HandoffOverlay(handoff) {
            viewer = state.value.turn
            selected = emptySet()
            afterDraw = null
        }
    }
}

/** Names of the seats: you and the computers (by where they sit), or "Player 1"... taking turns. */
@Composable
private fun seatNames(players: Int, partners: Boolean, together: Boolean): List<String> = when {
    together -> List(players) { stringResource(R.string.player_number, it + 1) }
    players == 2 -> listOf(stringResource(R.string.buraco_seat_you), stringResource(R.string.buraco_computer))
    // Three, six, or four each alone (no partner across): you and the others by number, counterclockwise.
    players != 4 || !partners -> listOf(stringResource(R.string.buraco_seat_you)) + (2..players).map { stringResource(R.string.player_number, it) }
    else -> listOf(
        stringResource(R.string.buraco_seat_you), stringResource(R.string.buraco_seat_right),
        stringResource(R.string.buraco_seat_partner), stringResource(R.string.buraco_seat_left),
    )
}

/**
 * The running score of each side, and whether it picked up its morto (or still loses 100 for it).
 * Each score counts up or down to its new value as points are added. With more than two sides (up
 * to four, or three pairs at a full table of six) every side gets an equal column, its symbols above
 * its name, so the whole table fits across the screen.
 */
@Composable
private fun SideScores(s: BuracoState, mySide: Int, sideName: (Int) -> String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val motion = currentMotion
    val shape = RoundedCornerShape(14.dp)
    val compact = s.sides > 2
    Row(
        modifier.fillMaxWidth().clip(shape).background(p.surface).padding(horizontal = if (compact) 6.dp else 12.dp, vertical = 6.dp).testTag("buraco-scores"),
        horizontalArrangement = if (compact) Arrangement.spacedBy(4.dp) else Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        for (side in List(s.sides) { (mySide + it) % s.sides }) {
            val points by animateIntAsState(Buraco.currentPoints(s, side), motion.spec(700), label = "buraco-score")
            Column(if (compact) Modifier.weight(1f) else Modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                if (compact) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { for (seat in s.seatsOf(side)) SeatMark(seat, size = 14.dp) }
                    Text(
                        sideName(side), color = p.text, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        // The symbols of the seats on this side.
                        for (seat in s.seatsOf(side)) SeatMark(seat, size = 16.dp)
                        Text(sideName(side), color = p.text, style = MaterialTheme.typography.titleSmall)
                    }
                }
                Text(
                    "$points", Modifier.testTag("buraco-score-$side"), color = if (side == mySide) p.primary else p.danger,
                    style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                )
                Text(
                    if (s.tookMorto[side]) stringResource(R.string.buraco_morto_taken) else stringResource(R.string.buraco_no_morto, -Buraco.MORTO_PENALTY),
                    color = p.textMuted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    maxLines = if (compact) 2 else 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CardBackView(width: Dp, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Canvas(modifier.size(width, width * 1.42f)) { drawCardBack(Offset.Zero, size, p) }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun CardView(card: Card, width: Dp, selected: Boolean, french: Boolean, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val measurer = rememberTextMeasurer()
    Canvas(modifier.size(width, width * 1.42f)) {
        drawCard(card, Offset.Zero, size, p, measurer, selected = selected, french = french, wildMark = card.rank == 2)
    }
}

@Composable
private fun PileView(
    label: String,
    width: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    place: String? = null,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.(Size, androidx.compose.ui.text.TextMeasurer) -> Unit,
) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .then(if (place != null) Modifier.tutorialSpot(place) else Modifier)
                .size(width, width * 1.42f)
                .clip(RoundedCornerShape(8.dp))
                .then(if (enabled) Modifier.border(3.dp, p.highlight, RoundedCornerShape(8.dp)) else Modifier)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
        ) {
            val measurer = rememberTextMeasurer()
            Canvas(Modifier.fillMaxSize()) { draw(size, measurer) }
        }
        Text(label, color = Color.White, style = MaterialTheme.typography.bodySmall)
    }
}

/** Sequences on the table, each drawn as a fan of overlapping cards. */
@Composable
private fun MeldArea(melds: List<List<Card>>, cardWidth: Dp, french: Boolean, onClick: ((Int) -> Unit)?, place: String? = null) {
    val p = LocalPalette.current
    if (melds.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(cardWidth * 1.42f).border(2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp)))
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        melds.forEachIndexed { i, meld ->
            val arranged = BuracoRules.arrange(meld)
            val canasta = BuracoRules.isCanasta(meld)
            val clean = arranged?.wild == null
            val step = cardWidth * 0.42f
            val width = cardWidth + step * (meld.size - 1)
            val measurer = rememberTextMeasurer()
            val border = when {
                canasta && clean -> Color(0xFFE8B923)
                canasta -> Color(0xFFC0C0C0)
                onClick != null -> p.highlight
                else -> Color.Transparent
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .then(if (place != null) Modifier.tutorialSpot("$place:$i") else Modifier)
                        .clip(RoundedCornerShape(8.dp))
                        .border(if (canasta || onClick != null) 3.dp else 0.dp, border, RoundedCornerShape(8.dp))
                        .then(if (onClick != null) Modifier.clickable(role = Role.Button) { onClick(i) } else Modifier)
                        .padding(3.dp),
                ) {
                    Canvas(Modifier.size(width, cardWidth * 1.42f)) {
                        val stepPx = step.toPx()
                        val cw = cardWidth.toPx()
                        meld.forEachIndexed { k, c ->
                            drawCard(c, Offset(k * stepPx, 0f), Size(cw, cw * 1.42f), p, measurer, french = french, shadow = k == 0, wildMark = c == arranged?.wild)
                        }
                    }
                }
                // What the sequence is worth: "Clean canasta • 245 pt", or just "15 pt".
                val points = stringResource(R.string.buraco_meld_points, Buraco.meldPoints(meld))
                Text(
                    if (canasta) stringResource(if (clean) R.string.buraco_clean else R.string.buraco_dirty) + " • " + points else points,
                    color = if (canasta) border else Color.White, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
