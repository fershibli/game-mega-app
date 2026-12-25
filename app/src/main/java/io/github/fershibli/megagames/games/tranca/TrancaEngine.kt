package io.github.fershibli.megagames.games.tranca

import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Decks
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Tranca, the rummy of São Paulo, for two players or four in pairs, with the rules most played in
 * Brazil:
 *
 * - Two 52-card decks (104 cards), no jokers. Every 2 is wild ("curinga") and never stands for
 *   itself; a game holds at most one.
 * - Each player gets 11 cards; one morto of 11 cards waits on the side for each side of the table.
 *   The discard pile ("lixo") starts empty.
 * - A game ("jogo") is either a sequence of 3+ cards of one suit from 4 up to the ace (the ace only
 *   goes after the king, and 3s never go in), or a set ("trinca") of 3+ cards of the same rank, 4 to
 *   ace, in any suits.
 * - Red 3s go down by themselves as soon as they reach a hand (dealt, drawn or in the morto) and are
 *   replaced from the deck. At the end each is worth +100 if the side made a canasta, -100 if not.
 * - Black 3s never go in a game. A black 3 on top of the pile locks it ("tranca"): nobody takes the
 *   pile until another card covers it.
 * - On your turn: draw one card from the deck, OR take the whole pile, which is only allowed when
 *   its top card goes into a game at once (with cards of your hand, or onto one of your games); then
 *   lay down games and add to them; then discard one card.
 * - Seven or more cards make a canasta: clean (no wild) is worth 200, dirty 100.
 * - The first time your hand runs out you pick up your side's morto and keep playing.
 * - To go out ("bater") the side must already have its morto (or none is left) and own a clean
 *   canasta. Going out is worth 100 points.
 * - Card values: A = 15, 2 = 10, 8 to K = 10, 3 to 7 = 5. Cards left in hand count against you, and a
 *   side that never picked up its morto loses 100.
 * - When the deck runs out a morto left on the side becomes the deck; with none left the hand ends
 *   after the discard of whoever drew the last card.
 *
 * Seats are split into [TrancaState.sides] sides and side = seat % sides, so partners sit across
 * the table and never play one after the other. Play goes counterclockwise, as in Brazil.
 */
@Serializable
data class TrancaState(
    val stock: List<Card>,
    val discard: List<Card>,
    val mortos: List<List<Card>>,
    /** One hand per seat. */
    val hands: List<List<Card>>,
    /** The games on the table of each side. */
    val melds: List<List<List<Card>>>,
    /** The red 3s each side laid down. */
    val redThrees: List<List<Card>>,
    /** Whether each side has picked up its morto. */
    val tookMorto: List<Boolean>,
    val turn: Int = 0,
    val drawn: Boolean = false,
    val finished: Boolean = false,
    /** Player who went out, or -1 (the cards ran out or the hand is not over). */
    val wentOut: Int = -1,
    val players: Int = 2,
    val sides: Int = 2,
    /** Cards your side picked up from the pile recently (the hard opponents remember them). */
    val yourPicks: List<Card> = emptyList(),
    /** Cards the other side picked up recently (a hard partner remembers them too). */
    val theirPicks: List<Card> = emptyList(),
) {
    /** The side of [seat]; 0 is yours (with your partner). */
    fun side(seat: Int) = seat % sides

    /** The seats of [side], in playing order. */
    fun seatsOf(side: Int) = (side until players step sides).toList()

    /** Whether the players play in pairs. */
    val partners get() = sides < players

    /** True when a black 3 on top locks the pile. */
    val locked get() = discard.lastOrNull()?.let { TrancaRules.isBlackThree(it) } == true
}

const val YOU = 0
const val COMPUTER = 1

/** A game laid out in order; [wild] is its wild 2, if any, and [set] tells a set from a sequence. */
data class TrancaArranged(val cards: List<Card>, val wild: Card?, val set: Boolean)

enum class TrancaError { INVALID_GAME, KEEP_A_CARD, NEED_CLEAN_CANASTA, WRONG_PHASE, SELECT_ONE, PILE_LOCKED, PILE_NEEDS_GAME }

sealed interface TrancaResult {
    data class Ok(val state: TrancaState) : TrancaResult
    data class Error(val reason: TrancaError) : TrancaResult
}

object TrancaRules {
    fun isWild(c: Card) = c.rank == 2
    fun isRedThree(c: Card) = c.rank == 3 && c.suit.red
    fun isBlackThree(c: Card) = c.rank == 3 && !c.suit.red

    /** What a card counts on the table or in hand (red 3s are scored apart). */
    fun points(c: Card) = when (c.rank) {
        1 -> 15
        2 -> 10
        in 3..7 -> 5
        else -> 10
    }

    /** The rank of [c] in a sequence: the ace is high, after the king. */
    fun seqRank(c: Card) = if (c.rank == 1) 14 else c.rank

    /** Orders [cards] into a valid game (a set or a sequence), or returns null. */
    fun arrange(cards: List<Card>): TrancaArranged? {
        if (cards.size < 3 || cards.any { it.rank == 3 }) return null
        val wilds = cards.filter { isWild(it) }
        if (wilds.size > 1) return null
        val wild = wilds.firstOrNull()
        val naturals = cards.filter { !isWild(it) }
        if (naturals.size < 2) return null
        // A set: every natural card of the same rank, the wild after them.
        if (naturals.all { it.rank == naturals[0].rank }) return TrancaArranged(naturals + listOfNotNull(wild), wild, set = true)
        // A sequence: one suit, different ranks, the gaps filled by the wild.
        val suit = naturals[0].suit
        if (naturals.any { it.suit != suit }) return null
        val ranked = naturals.sortedBy { seqRank(it) }
        if (ranked.map { seqRank(it) }.toSet().size != ranked.size) return null
        val min = seqRank(ranked.first())
        val max = seqRank(ranked.last())
        val gaps = (max - min + 1) - ranked.size
        if (gaps > wilds.size) return null
        val result = ArrayList<Card>(cards.size)
        ranked.forEachIndexed { i, c ->
            if (i > 0 && seqRank(c) != seqRank(ranked[i - 1]) + 1) result += wild!!
            result += c
        }
        if (wild != null && gaps == 0) {
            when {
                max < 14 -> result += wild
                min > 4 -> result.add(0, wild)
                else -> return null
            }
        }
        return TrancaArranged(result, wild, set = false)
    }

    fun isCanasta(meld: List<Card>) = meld.size >= 7
    fun isClean(meld: List<Card>) = meld.none { isWild(it) }
    fun hasCanasta(melds: List<List<Card>>) = melds.any { isCanasta(it) }
    fun hasCleanCanasta(melds: List<List<Card>>) = melds.any { isCanasta(it) && isClean(it) }
}

object Tranca {
    /** The tables that can be dealt, as seats to sides: two players, or four in pairs. */
    val TABLES = listOf(2 to 2, 4 to 2)

    const val HAND = 11

    /** What a side loses at the end when it never picked up its morto. */
    const val MORTO_PENALTY = 100

    /** What each red 3 is worth, with a canasta (and taken off without one). */
    const val RED_THREE = 100

    /** What going out is worth. */
    const val GOING_OUT = 100

    /** Deals a hand for [players] seats (2, or 4 in pairs); red 3s dealt go down at once and are replaced. */
    fun deal(random: Random, players: Int = 2): TrancaState {
        val sides = 2
        require(players to sides in TABLES)
        val deck = Decks.multi(2, random).toMutableList()
        fun take(n: Int) = List(n) { deck.removeAt(deck.lastIndex) }
        val hands = List(players) { take(HAND) }
        val mortos = List(sides) { take(HAND) }
        var s = TrancaState(
            deck, emptyList(), mortos, hands, List(sides) { emptyList() }, List(sides) { emptyList() }, List(sides) { false },
            players = players, sides = sides,
        )
        for (seat in 0 until players) s = layRedThrees(s, seat)
        return s
    }

    private fun TrancaState.withHand(p: Int, hand: List<Card>) = copy(hands = hands.toMutableList().also { it[p] = hand })
    private fun TrancaState.withMelds(side: Int, m: List<List<Card>>) = copy(melds = melds.toMutableList().also { it[side] = m })

    /**
     * Lays down the red 3s in [seat]'s hand and replaces each from the deck (a morto left on the side
     * becomes the deck when it runs out). With no card left to replace one, the hand ends.
     */
    fun layRedThrees(start: TrancaState, seat: Int): TrancaState {
        var s = start
        val side = s.side(seat)
        while (!s.finished) {
            val red = s.hands[seat].firstOrNull { TrancaRules.isRedThree(it) } ?: break
            val laid = s.redThrees.toMutableList().also { it[side] = it[side] + red }
            s = s.withHand(seat, s.hands[seat] - red).copy(redThrees = laid)
            if (s.stock.isEmpty()) {
                if (s.mortos.isEmpty()) return s.copy(finished = true)
                s = s.copy(stock = s.mortos.first(), mortos = s.mortos.drop(1))
            }
            s = s.withHand(seat, s.hands[seat] + s.stock.last()).copy(stock = s.stock.dropLast(1))
        }
        return s
    }

    /** True when [p] may end up with no cards (to pick up the side's morto, or to go out). */
    fun canEmptyHand(s: TrancaState, p: Int, melds: List<List<Card>> = s.melds[s.side(p)]): Boolean =
        (!s.tookMorto[s.side(p)] && s.mortos.isNotEmpty()) || TrancaRules.hasCleanCanasta(melds)

    /** Handles an empty hand: pick up the side's morto (its red 3s go down), or go out and finish the hand. */
    private fun afterPlay(s: TrancaState, p: Int): TrancaState {
        if (s.hands[p].isNotEmpty()) return s
        val side = s.side(p)
        return if (!s.tookMorto[side] && s.mortos.isNotEmpty()) {
            val picked = s.withHand(p, s.mortos.first()).copy(mortos = s.mortos.drop(1), tookMorto = s.tookMorto.toMutableList().also { it[side] = true })
            layRedThrees(picked, p)
        } else {
            s.copy(finished = true, wentOut = p)
        }
    }

    fun drawFromStock(s: TrancaState): TrancaState {
        var st = s
        if (st.stock.isEmpty()) {
            if (st.mortos.isEmpty()) return st.copy(finished = true)
            // The deck ran out: a remaining morto becomes the new deck.
            st = st.copy(stock = st.mortos.first(), mortos = st.mortos.drop(1))
        }
        st = st.withHand(st.turn, st.hands[st.turn] + st.stock.last()).copy(stock = st.stock.dropLast(1), drawn = true)
        return layRedThrees(st, st.turn)
    }

    private fun minus(hand: List<Card>, cards: List<Card>) = hand.toMutableList().also { h -> cards.forEach { h.remove(it) } }

    /** The index of the first game of [melds] the card [c] can go on, or -1. */
    fun fitsMeld(c: Card, melds: List<List<Card>>) = melds.indexOfFirst { TrancaRules.arrange(it + c) != null }

    /**
     * True when the player in turn may take the pile: it is not locked by a black 3 and its top card
     * goes at once onto one of the side's games or into a new game with two cards of the hand.
     */
    fun canTakePile(s: TrancaState): Boolean {
        if (s.drawn || s.finished || s.discard.isEmpty() || s.locked) return false
        val top = s.discard.last()
        if (fitsMeld(top, s.melds[s.side(s.turn)]) >= 0) return true
        val hand = s.hands[s.turn]
        for (i in hand.indices) for (j in i + 1 until hand.size) if (TrancaRules.arrange(listOf(top, hand[i], hand[j])) != null) return true
        return false
    }

    /**
     * Takes the whole pile. Its top card goes into a new game with [withCards] of the hand, or, with
     * no cards chosen, onto the side's game [meldIndex] (the first one it fits when null); the rest of
     * the pile joins the hand.
     */
    fun takeDiscardPile(s: TrancaState, withCards: List<Card> = emptyList(), meldIndex: Int? = null): TrancaResult {
        if (s.drawn || s.finished || s.discard.isEmpty()) return TrancaResult.Error(TrancaError.WRONG_PHASE)
        if (s.locked) return TrancaResult.Error(TrancaError.PILE_LOCKED)
        val p = s.turn
        val side = s.side(p)
        val top = s.discard.last()
        val melds: List<List<Card>>
        if (withCards.isNotEmpty()) {
            val arranged = TrancaRules.arrange(withCards + top) ?: return TrancaResult.Error(TrancaError.PILE_NEEDS_GAME)
            melds = s.melds[side] + listOf(arranged.cards)
        } else {
            val target = meldIndex ?: fitsMeld(top, s.melds[side]).takeIf { it >= 0 } ?: return TrancaResult.Error(TrancaError.PILE_NEEDS_GAME)
            val arranged = s.melds[side].getOrNull(target)?.let { TrancaRules.arrange(it + top) } ?: return TrancaResult.Error(TrancaError.PILE_NEEDS_GAME)
            melds = s.melds[side].toMutableList().also { it[target] = arranged.cards }
        }
        val hand = minus(s.hands[p], withCards) + s.discard.dropLast(1)
        if (hand.size <= 1 && !canEmptyHand(s, p, melds)) return TrancaResult.Error(if (hand.isEmpty()) TrancaError.NEED_CLEAN_CANASTA else TrancaError.KEEP_A_CARD)
        val taken = s.discard.takeLast(3)
        val mine = side == 0
        val next = s.withHand(p, hand).withMelds(side, melds).copy(
            discard = emptyList(), drawn = true,
            yourPicks = if (mine) (s.yourPicks + taken).takeLast(9) else s.yourPicks,
            theirPicks = if (mine) s.theirPicks else (s.theirPicks + taken).takeLast(9),
        )
        return TrancaResult.Ok(afterPlay(next, p))
    }

    private fun checkHandSize(s: TrancaState, p: Int, left: Int, melds: List<List<Card>>): TrancaError? = when {
        left == 0 && !canEmptyHand(s, p, melds) -> TrancaError.NEED_CLEAN_CANASTA
        left == 1 && !canEmptyHand(s, p, melds) -> TrancaError.KEEP_A_CARD
        else -> null
    }

    fun meldNew(s: TrancaState, cards: List<Card>): TrancaResult {
        val p = s.turn
        if (!s.drawn || s.finished) return TrancaResult.Error(TrancaError.WRONG_PHASE)
        val arranged = TrancaRules.arrange(cards) ?: return TrancaResult.Error(TrancaError.INVALID_GAME)
        val melds = s.melds[s.side(p)] + listOf(arranged.cards)
        val hand = minus(s.hands[p], cards)
        checkHandSize(s, p, hand.size, melds)?.let { return TrancaResult.Error(it) }
        return TrancaResult.Ok(afterPlay(s.withHand(p, hand).withMelds(s.side(p), melds), p))
    }

    /** Adds [cards] to game [meldIndex] of the side in turn (with a partner, the shared ones). */
    fun addToMeld(s: TrancaState, meldIndex: Int, cards: List<Card>): TrancaResult {
        val p = s.turn
        val side = s.side(p)
        if (!s.drawn || s.finished) return TrancaResult.Error(TrancaError.WRONG_PHASE)
        val arranged = TrancaRules.arrange(s.melds[side][meldIndex] + cards) ?: return TrancaResult.Error(TrancaError.INVALID_GAME)
        val melds = s.melds[side].toMutableList().also { it[meldIndex] = arranged.cards }
        val hand = minus(s.hands[p], cards)
        checkHandSize(s, p, hand.size, melds)?.let { return TrancaResult.Error(it) }
        return TrancaResult.Ok(afterPlay(s.withHand(p, hand).withMelds(side, melds), p))
    }

    fun discard(s: TrancaState, card: Card): TrancaResult {
        val p = s.turn
        if (!s.drawn || s.finished) return TrancaResult.Error(TrancaError.WRONG_PHASE)
        val hand = minus(s.hands[p], listOf(card))
        if (hand.isEmpty() && !canEmptyHand(s, p)) return TrancaResult.Error(TrancaError.NEED_CLEAN_CANASTA)
        var next = afterPlay(s.withHand(p, hand).copy(discard = s.discard + card), p)
        if (!next.finished) {
            // Nothing left to draw: the hand ends with this discard.
            next = if (next.stock.isEmpty() && next.mortos.isEmpty()) next.copy(finished = true) else next.copy(turn = (p + 1) % s.players, drawn = false)
        }
        return TrancaResult.Ok(next)
    }

    data class Score(val melded: Int, val canastas: Int, val redThrees: Int, val inHand: Int, val wentOut: Int, val mortoPenalty: Int) {
        val total get() = melded + canastas + redThrees - inHand + wentOut - mortoPenalty
    }

    /** The final score of [side]. */
    fun score(s: TrancaState, side: Int): Score {
        val melded = s.melds[side].sumOf { m -> m.sumOf { TrancaRules.points(it) } }
        val canastas = s.melds[side].sumOf { canastaBonus(it) }
        val inHand = s.seatsOf(side).sumOf { handPoints(s, it) }
        val wentOut = if (s.wentOut >= 0 && s.side(s.wentOut) == side) GOING_OUT else 0
        return Score(melded, canastas, redThreePoints(s, side), inHand, wentOut, if (s.tookMorto[side]) 0 else MORTO_PENALTY)
    }

    private fun canastaBonus(meld: List<Card>) = when {
        !TrancaRules.isCanasta(meld) -> 0
        TrancaRules.isClean(meld) -> 200
        else -> 100
    }

    /** Points of one game on the table: its cards, plus 200 for a clean canasta or 100 for a dirty one. */
    fun meldPoints(meld: List<Card>): Int = meld.sumOf { TrancaRules.points(it) } + canastaBonus(meld)

    /** The red 3s of [side]: +100 each once it has a canasta, -100 each while it has none. */
    fun redThreePoints(s: TrancaState, side: Int): Int =
        s.redThrees[side].size * if (TrancaRules.hasCanasta(s.melds[side])) RED_THREE else -RED_THREE

    /** Points [side] already has on the table (its cards and canastas). */
    fun tablePoints(s: TrancaState, side: Int): Int = s.melds[side].sumOf { meldPoints(it) }

    /** Points of the cards in [seat]'s hand, which count against its side at the end. */
    fun handPoints(s: TrancaState, seat: Int): Int = s.hands[seat].sumOf { TrancaRules.points(it) }

    /**
     * The running score of [side], shown during the hand: its table points and red 3s, less 100 while
     * it has not picked up its morto. The cards in hand are left out because the others cannot see
     * them; once the hand is over it is the final [score].
     */
    fun currentPoints(s: TrancaState, side: Int): Int =
        if (s.finished) score(s, side).total else tablePoints(s, side) + redThreePoints(s, side) - if (s.tookMorto[side]) 0 else MORTO_PENALTY
}
