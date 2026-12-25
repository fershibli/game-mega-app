package io.github.fershibli.megagames.games.canastra

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.MeldLook
import io.github.fershibli.megagames.games.cards.RummyCard
import io.github.fershibli.megagames.games.cards.RummyCardBack
import io.github.fershibli.megagames.games.cards.RummyLabel
import io.github.fershibli.megagames.games.cards.RummyMelds
import io.github.fershibli.megagames.games.cards.RummyPile
import io.github.fershibli.megagames.games.cards.RummySideScores
import io.github.fershibli.megagames.games.cards.SeatChip
import io.github.fershibli.megagames.games.cards.SeatMark
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.games.cards.rummySeatNames
import io.github.fershibli.megagames.games.cards.tableSeat
import io.github.fershibli.megagames.games.tranca.drawPadlock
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
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.wait
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun CanastraGame(host: GameHost) {
    // Two players, or four in pairs as chosen at the table screen, with the rules picked there.
    val players = host.setup.seats.takeIf { seats -> Canastra.TABLES.any { it.first == seats } } ?: 2
    val rules = CanastraRules.of(host.variant?.key)
    LoadGame(host, CanastraState.serializer(), { Canastra.deal(Random.Default, rules, players) }) { state -> CanastraScreen(state, host) }
}

private val SUIT_ORDER = listOf(Suit.SPADES, Suit.HEARTS, Suit.CLUBS, Suit.DIAMONDS)

/**
 * Hand order, wild cards at the end. Brazilian: by suit (alternating colors), then rank, to see the
 * runs. Classic: by rank with the ace high, to see the sets, and the black 3s after them.
 */
private fun sortHand(s: CanastraState, hand: List<Card>) = hand.sortedWith(
    if (s.classic) {
        compareBy({ if (it.isJoker) 3 else if (it.rank == 2) 2 else if (it.rank == 3) 1 else 0 }, { if (it.rank == 1) 14 else it.rank }, { SUIT_ORDER.indexOf(it.suit) })
    } else {
        compareBy({ if (Canastra.isWild(it)) 1 else 0 }, { SUIT_ORDER.indexOf(it.suit) }, { it.rank })
    },
)

/** A card as it is read aloud: its rank and suit symbol, such as "9♥", or [joker]. */
private fun cardName(c: Card, french: Boolean, joker: String) = if (c.isJoker) joker else Card.rankLabel(c.rank, french) + when (c.suit) {
    Suit.SPADES -> "♠"
    Suit.HEARTS -> "♥"
    Suit.DIAMONDS -> "♦"
    Suit.CLUBS -> "♣"
}

@Composable
private fun CanastraScreen(state: MutableState<CanastraState>, host: GameHost) {
    val s = state.value
    val context = LocalResources.current
    var selected by remember { mutableStateOf<Set<Card>>(emptySet()) }
    var error by remember { mutableStateOf<CanastraError?>(null) }
    var afterDraw by remember { mutableStateOf<CanastraState?>(null) }
    val scale = LocalSettings.current.pieceScale
    val p = LocalPalette.current
    // In a lesson, the guide says which card, pile or button may be touched; the computer waits.
    val guide = LocalTutorial.current

    // Taking turns on this phone: every seat is a person, and the phone is passed after each turn.
    val together = host.setup.together
    val many = s.players > 2
    val handoff = remember { Handoff() }
    // The seat whose hand is shown. Taking turns, nobody's until the first person says "ready".
    var viewer by remember { mutableIntStateOf(if (together) -1 else YOU) }
    fun human(seat: Int) = together || seat == YOU
    val names = rummySeatNames(s.players, s.partners, together)
    val mySide = if (viewer >= 0) s.side(viewer) else 0
    fun sideName(side: Int): String {
        val seats = s.seatsOf(side).map { "${it + 1}" }
        return when {
            !s.partners -> names[side]
            !together && side == mySide -> context.getString(R.string.buraco_us)
            !together -> context.getString(R.string.buraco_them)
            else -> context.getString(R.string.buraco_pair, seats[0], seats[1])
        }
    }

    val pace = currentPace
    LaunchedEffect(error) { if (error != null) { pace.wait(3500); error = null } }

    LaunchedEffect(s.finished) {
        if (!s.finished) return@LaunchedEffect
        val totals = List(s.sides) { Canastra.score(s, it).total }
        val best = totals.max()
        val winners = totals.indices.filter { totals[it] == best }
        val lines = buildList {
            if (!together && !many) {
                add(context.getString(R.string.buraco_points, totals[0], totals[1]))
            } else {
                add(context.getString(R.string.buraco_points_sides, sideName(0), totals[0], sideName(1), totals[1]))
            }
            when {
                s.wentOut < 0 -> add(context.getString(R.string.buraco_deck_over))
                !together && s.wentOut == YOU -> add(context.getString(R.string.buraco_went_out_you))
                !together && !many -> add(context.getString(R.string.buraco_went_out_ai))
                else -> add(context.getString(R.string.buraco_went_out_seat, names[s.wentOut]))
            }
            if (together) add(if (winners.size == 1) context.getString(R.string.buraco_winner, sideName(winners[0])) else context.getString(R.string.buraco_tie))
        }
        pace.wait(1200)
        host.finish(GameOutcome(together || winners == listOf(0), lines.joinToString("\n"), shared = together))
    }

    // Computer seats play their whole turn, shown step by step.
    LaunchedEffect(s.turn, s.finished) {
        if (human(s.turn) || s.finished || guide != null) return@LaunchedEffect
        pace.wait(900)
        val steps = withContext(Dispatchers.Default) { CanastraAi.playTurn(state.value, host.difficulty, Random.Default) }
        for (st in steps) {
            state.value = st
            pace.wait(750)
        }
    }

    // Taking turns: when the turn moves to another person, cover the hand and ask to pass the phone.
    LaunchedEffect(s.turn, s.finished) {
        if (together && !s.finished && s.turn != viewer) handoff.passTo(tableSeat(p, s.turn, names[s.turn]))
    }

    fun handle(r: CanastraResult): Boolean = when (r) {
        is CanastraResult.Ok -> { state.value = r.state; selected = emptySet(); true }
        is CanastraResult.Error -> { error = r.reason; false }
    }

    val myTurn = s.turn == viewer && human(s.turn) && !s.finished && handoff.showsPrivate
    val canTake = Canastra.canTakePile(s)

    fun draw() {
        val next = Canastra.drawFromStock(s)
        state.value = next
        afterDraw = next
        selected = emptySet()
    }
    /** Takes the pile; in the classic rules its top card goes down with the chosen cards. */
    fun takePile() {
        if (handle(Canastra.takeDiscardPile(s, if (s.classic) selected.toList() else emptyList()))) afterDraw = state.value
    }
    fun discard() {
        if (selected.size != 1) error = CanastraError.SELECT_ONE else handle(Canastra.discard(s, selected.first()))
    }
    fun meld() = handle(Canastra.meldNew(s, selected.toList()))
    fun addTo(meld: Int) = handle(Canastra.addToMeld(s, meld, selected.toList()))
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
                    spot.startsWith("game:") -> spot.removePrefix("game:").toIntOrNull()?.let { addTo(it) }
                    // "cards:8C,8D" chooses several cards of the hand at once.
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
                val opening = s.classic && !s.opened(mySide)
                val worth = selected.sumOf { Canastra.points(s.rules, it) }
                val text = when {
                    error != null -> when (error) {
                        CanastraError.INVALID_GAME -> stringResource(if (s.classic) R.string.canastra_err_set else R.string.buraco_err_invalid)
                        CanastraError.KEEP_A_CARD -> stringResource(R.string.buraco_err_keep)
                        CanastraError.MORTO_NEEDS_CANASTA -> stringResource(R.string.canastra_err_morto)
                        CanastraError.CANNOT_GO_OUT ->
                            if (s.classic) stringResource(R.string.canastra_err_go_out, s.canastasToGoOut) else stringResource(R.string.buraco_err_canasta)
                        CanastraError.SELECT_ONE -> stringResource(R.string.buraco_err_select_one)
                        CanastraError.PILE_LOCKED -> stringResource(R.string.canastra_prompt_locked)
                        CanastraError.PILE_NEEDS_PAIR -> stringResource(R.string.canastra_err_pair)
                        CanastraError.NEED_OPENING -> stringResource(R.string.canastra_err_opening, Canastra.OPENING)
                        CanastraError.BLACK_THREES -> stringResource(R.string.canastra_err_black_threes)
                        else -> stringResource(R.string.tranca_prompt_play)
                    }
                    !myTurn && (together || many) && !s.finished -> stringResource(R.string.buraco_playing, names[s.turn])
                    !myTurn -> stringResource(R.string.computer_turn)
                    !s.drawn && s.locked -> stringResource(R.string.canastra_prompt_locked)
                    // The pile's top card counts too, so what is chosen before drawing adds up with it.
                    !s.drawn && opening && canTake && selected.isNotEmpty() ->
                        stringResource(R.string.canastra_prompt_opening, Canastra.OPENING, worth + Canastra.points(s.rules, s.discard.last()))
                    !s.drawn && s.frozen -> stringResource(R.string.canastra_prompt_frozen)
                    !s.drawn -> stringResource(if (s.classic) R.string.canastra_prompt_draw else R.string.buraco_prompt_draw)
                    opening && selected.size > 1 -> stringResource(R.string.canastra_prompt_opening, Canastra.OPENING, worth)
                    selected.isNotEmpty() && s.melds[mySide].isNotEmpty() -> stringResource(R.string.tranca_prompt_add)
                    else -> stringResource(R.string.tranca_prompt_play)
                }
                // Taking turns, every instruction starts with who is playing.
                StatusPill(if (together && myTurn && error == null) names[s.turn] + " · " + text else text, emphasized = error != null || (myTurn && !s.drawn))
            },
            controls = {
                ActionBar {
                    if (myTurn && !s.drawn) {
                        BigButton(stringResource(if (s.drawCount == 2) R.string.canastra_draw_two else R.string.buraco_draw), { draw(); guide?.completed() }, icon = AppIcon.PLUS, enabled = guide.lets("draw"), compact = true)
                        BigButton(
                            stringResource(R.string.buraco_take_pile, s.discard.size), { takePile(); guide?.completed() }, icon = AppIcon.UNDO, style = ButtonStyle.SECONDARY,
                            enabled = canTake && guide.lets("pile"), compact = true,
                        )
                    } else {
                        BigButton(
                            stringResource(R.string.buraco_discard), { discard(); guide?.completed() }, Modifier.tutorialSpot("discard"), icon = AppIcon.CHECK,
                            enabled = myTurn && selected.size == 1 && guide.lets("discard"), compact = true,
                        )
                        BigButton(
                            stringResource(R.string.tranca_meld), { meld(); guide?.completed() }, Modifier.tutorialSpot("meld"), icon = AppIcon.PLUS, style = ButtonStyle.SECONDARY,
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
            val joker = stringResource(R.string.canastra_joker)
            val look = { meld: List<Card> ->
                val wilds = if (s.classic) meld.filter { Canastra.isWild(it) } else listOfNotNull(Canastra.sequenceWild(meld))
                MeldLook(wilds, Canastra.isCanasta(meld), Canastra.isClean(s.rules, meld), Canastra.meldPoints(s.rules, meld))
            }
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.felt, p.feltDark)))) {
                // The running score of both sides, fixed above the table. A lesson leaves it out: its
                // card takes that room, and the hand must stay on screen to be touched.
                if (guide == null) RummySideScores(
                    s.sides, mySide, s::seatsOf, { Canastra.currentPoints(s, it) }, { sideNote(s, it) }, ::sideName, "canastra",
                    Modifier.padding(start = 10.dp, top = 10.dp, end = 10.dp),
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (many) {
                        // The others, where they sit: left, across and right. Left and right are the
                        // physical sides, so this row is never mirrored.
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            FlowRow(
                                Modifier.fillMaxWidth().testTag("canastra-seats"),
                                horizontalArrangement = Arrangement.SpaceEvenly, verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (k in s.players - 1 downTo 1) {
                                    val seat = (me + k) % s.players
                                    SeatChip(seat, names[seat], s.hands[seat].size, active = !s.finished && s.turn == seat)
                                }
                            }
                        }
                    }
                    // The other side's games and red 3s. A lesson leaves them out, so that the hand stays
                    // on screen under its card.
                    if (guide == null) {
                        val other = (mySide + 1) % s.sides
                        val label = if (!many) {
                            names[other] + " · " + pluralStringResource(R.plurals.buraco_cards, s.hands[other].size, s.hands[other].size)
                        } else {
                            stringResource(R.string.tranca_their_games)
                        }
                        SideLabel(label) { RedThrees(s, other, meldCard, french) }
                        RummyMelds(s.melds[other], meldCard, french, onClick = null, look = look)
                    }

                    // Deck, pile and mortos; with big letters the mortos go to the next line instead of squeezing.
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        RummyPile(stringResource(R.string.buraco_deck) + " (${s.stock.size})", (60 * scale).dp, enabled = myTurn && !s.drawn && guide.lets("draw"), place = "draw", onClick = {
                            draw()
                            guide?.completed()
                        }) { size, _ ->
                            if (s.stock.isNotEmpty()) drawCardBack(Offset.Zero, size, p) else drawCardSlot(Offset.Zero, size, p.cardFace)
                        }
                        val pileLabel = stringResource(R.string.buraco_pile) + " (${s.discard.size})" + when {
                            s.locked -> " · " + stringResource(R.string.canastra_locked)
                            s.frozen -> " · " + stringResource(R.string.canastra_frozen)
                            else -> ""
                        }
                        RummyPile(pileLabel, (60 * scale).dp, enabled = myTurn && canTake && guide.lets("pile"), place = "pile", onClick = {
                            takePile()
                            guide?.completed()
                        }) { size, measurer ->
                            if (s.discard.isNotEmpty()) {
                                drawCard(s.discard.last(), Offset.Zero, size, p, measurer, french = french)
                                val sign = Offset(size.width * 0.5f, size.height * 0.64f)
                                if (s.locked) drawPadlock(sign, size.width * 0.46f, p) else if (s.frozen) drawSnowflake(sign, size.width * 0.46f, p)
                            } else {
                                drawCardSlot(Offset.Zero, size, p.cardFace)
                            }
                        }
                        if (!s.classic) RummyPile(stringResource(R.string.buraco_morto) + " ×${s.mortos.size}", (40 * scale).dp, enabled = false, place = "morto", onClick = {}) { size, _ ->
                            repeat(s.mortos.size) { k -> drawCardBack(Offset(k * size.width * 0.18f, 0f), Size(size.width * 0.82f, size.height * 0.82f), p) }
                        }
                    }

                    // My side's games (shared with the partner).
                    SideLabel(stringResource(if (s.partners) R.string.tranca_our_games else R.string.tranca_your_games)) {
                        RedThrees(s, mySide, meldCard, french, Modifier.tutorialSpot("red"))
                    }
                    RummyMelds(
                        s.melds[mySide], meldCard, french, look = look, place = "game",
                        onClick = when {
                            myTurn && s.drawn && selected.isNotEmpty() -> { i -> if (guide == null || guide.allows("game:$i")) { addTo(i); guide?.completed() } }
                            else -> null
                        },
                    )

                    // My hand (only the backs while the phone is being passed)
                    val hand = s.hands[if (viewer >= 0) viewer else s.turn]
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (many || together) SeatMark(me, size = 18.dp)
                        // While the hand is shown, what its cards would take off at the end.
                        val handPoints = if (showHand) " · " + stringResource(R.string.buraco_meld_points, -Canastra.handPoints(s, me)) else ""
                        RummyLabel(stringResource(R.string.buraco_your_hand) + " (${hand.size})" + handPoints)
                    }
                    FlowRow(Modifier.testTag("canastra-hand").tutorialSpot("hand"), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!showHand) {
                            repeat(hand.size) { RummyCardBack(handCard, Modifier.padding(top = 8.dp)) }
                        } else {
                            for (card in sortHand(s, hand)) {
                                val isSel = card in selected
                                // Classic: before drawing, cards are chosen to go with the pile's top card.
                                RummyCard(card, handCard, isSel, french, Modifier
                                    .padding(top = if (isSel) 0.dp else 8.dp, bottom = if (isSel) 8.dp else 0.dp)
                                    .tutorialSpot("hand:$card")
                                    .testTag("canastra-card-$card")
                                    .semantics { contentDescription = cardName(card, french, joker) }
                                    .clickable(enabled = myTurn && (s.drawn || (s.classic && canTake)), role = Role.Checkbox) {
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

/** What stands under a side's score: its morto, or in the classic rules the canastas it has of those it needs to go out. */
@Composable
private fun sideNote(s: CanastraState, side: Int) = when {
    s.classic -> stringResource(R.string.canastra_count, Canastra.canastas(s, side), s.canastasToGoOut)
    s.tookMorto[side] -> stringResource(R.string.buraco_morto_taken)
    else -> stringResource(R.string.canastra_no_morto)
}

/** A side's title with its red 3s beside it (under it when the line is full). */
@Composable
private fun SideLabel(text: String, redThrees: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        RummyLabel(text)
        redThrees()
    }
}

/** The red 3s a side laid down, small and in a row, with what they are worth now (added once the side laid down a game, taken off before). */
@Composable
private fun RedThrees(s: CanastraState, side: Int, cardWidth: Dp, french: Boolean, modifier: Modifier = Modifier) {
    val reds = s.redThrees[side]
    if (reds.isEmpty()) return
    val p = LocalPalette.current
    val points = Canastra.redThreePoints(s, side)
    val label = stringResource(R.string.tranca_red_threes, if (points > 0) "+$points" else "$points")
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = label }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val step = cardWidth * 0.42f
        val measurer = rememberTextMeasurer()
        Canvas(Modifier.size(cardWidth + step * (reds.size - 1), cardWidth * 1.42f)) {
            val cw = cardWidth.toPx()
            reds.forEachIndexed { k, c -> drawCard(c, Offset(k * step.toPx(), 0f), Size(cw, cw * 1.42f), p, measurer, french = french, shadow = k == 0) }
        }
        Text(label, color = if (points > 0) Color.White else Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
