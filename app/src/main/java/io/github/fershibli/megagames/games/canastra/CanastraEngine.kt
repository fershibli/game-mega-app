package io.github.fershibli.megagames.games.canastra

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.GameVariant
import io.github.fershibli.megagames.games.buraco.BuracoRules
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Decks
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** The rules a hand of Canastra is played with; the serial names are saved, so they never change. */
@Serializable
enum class CanastraRules(val key: String) {
    /**
     * Brazilian Canastra, as in the rule books of Brazilian clubs:
     * - Two 52-card decks (104 cards), no jokers. Every 2 is wild; at most one wild in each game,
     *   but a 2 of the suit in its own place (A-2-3) is a natural card.
     * - 11 cards each, and one morto of 11 cards for each side.
     * - A game is a sequence of 3+ cards of one suit; the ace goes below the 2 or above the king.
     * - The whole pile can be taken freely, unless a 2 on top locks it.
     * - A side may only pick up its morto once it has a canasta, clean or dirty; the morto is worth
     *   +100. Going out needs a clean canasta and is worth +100.
     * - Clean canasta 200, dirty 100. Ace 15, 2 = 20, 8 to king 10, 3 to 7 = 5.
     */
    @SerialName("brazilian")
    BRAZILIAN("brazilian"),

    /**
     * Classic (international) Canasta:
     * - Two decks with four jokers (108 cards). Jokers and 2s are wild. No morto.
     * - Two players: 15 cards, two drawn each turn and two canastas to go out. Four in pairs: 11
     *   cards, one drawn and one canasta.
     * - A game is a set of 3+ cards of one rank (4 to ace) with two or more natural cards and at
     *   most three wild ones. A side keeps a single game of each rank.
     * - The first cards a side lays down must be worth [Canastra.OPENING] points together.
     * - The pile is taken by using its top card: with two equal cards of the hand or, once the side
     *   has opened and the pile is not frozen, with one equal and a wild, or onto a game. A wild
     *   card in the pile freezes it. A wild or a black 3 on top locks it.
     * - Red 3s go down by themselves: +100 each, 800 for all four, taken off when the side laid
     *   down nothing. Black 3s only go down when going out.
     * - Clean (natural) canasta 500, dirty (mixed) 300, going out 100. Joker 50, 2 and ace 20, 8 to
     *   king 10, 4 to 7 and black 3 = 5.
     */
    @SerialName("classic")
    CLASSIC("classic"),
    ;

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: BRAZILIAN
    }
}

/**
 * A hand of Canastra for two players, or four in pairs. Seats are split into [sides] sides and
 * side = seat % sides, so partners sit across the table. When the deck runs out a morto left on the
 * side becomes the deck; with none left the hand ends after the discard of whoever drew the last card.
 */
@Serializable
data class CanastraState(
    val rules: CanastraRules,
    val stock: List<Card>,
    val discard: List<Card>,
    /** The mortos left on the side (none in the classic rules). */
    val mortos: List<List<Card>>,
    /** One hand per seat. */
    val hands: List<List<Card>>,
    /** The games on the table of each side. */
    val melds: List<List<List<Card>>>,
    /** The red 3s each side laid down (classic rules). */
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
    val classic get() = rules == CanastraRules.CLASSIC

    /** The side of [seat]; 0 is yours (with your partner). */
    fun side(seat: Int) = seat % sides

    /** The seats of [side], in playing order. */
    fun seatsOf(side: Int) = (side until players step sides).toList()

    /** Whether the players play in pairs. */
    val partners get() = sides < players

    /** True when the card on top locks the pile: a wild card or, in the classic rules, a black 3. */
    val locked get() = discard.lastOrNull()?.let { Canastra.isWild(it) || (classic && Canastra.isBlackThree(it)) } == true

    /** Classic rules: a wild card (or a red 3 turned up at the deal) freezes the pile until someone takes it. */
    val frozen get() = classic && discard.any { Canastra.isWild(it) || Canastra.isRedThree(it) }

    /** Whether [side] has already laid down a game. */
    fun opened(side: Int) = melds[side].isNotEmpty()

    /** How many cards are drawn from the deck in each turn. */
    val drawCount get() = if (classic && players == 2) 2 else 1

    /** Classic rules: how many canastas a side needs to go out. */
    val canastasToGoOut get() = if (classic && players == 2) 2 else 1
}

const val YOU = 0
const val COMPUTER = 1

enum class CanastraError {
    INVALID_GAME,
    KEEP_A_CARD,
    /** The morto is only for a side that has a canasta. */
    MORTO_NEEDS_CANASTA,
    /** Going out needs a clean canasta (Brazilian) or [CanastraState.canastasToGoOut] of them (classic). */
    CANNOT_GO_OUT,
    WRONG_PHASE,
    SELECT_ONE,
    PILE_LOCKED,
    /** The pile needs two cards equal to its top one, or a game it goes on. */
    PILE_NEEDS_PAIR,
    /** The first cards laid down are worth less than [Canastra.OPENING]. */
    NEED_OPENING,
    /** Black 3s only go down when going out. */
    BLACK_THREES,
}

sealed interface CanastraResult {
    data class Ok(val state: CanastraState) : CanastraResult
    data class Error(val reason: CanastraError) : CanastraResult
}

object Canastra {
    val VARIANTS = listOf(
        GameVariant(CanastraRules.BRAZILIAN.key, R.string.canastra_variant_brazilian, R.string.canastra_variant_brazilian_desc),
        GameVariant(CanastraRules.CLASSIC.key, R.string.canastra_variant_classic, R.string.canastra_variant_classic_desc),
    )

    /** The tables that can be dealt, as seats to sides: two players, or four in pairs. */
    val TABLES = listOf(2 to 2, 4 to 2)

    /** What picking up the morto is worth (Brazilian rules). */
    const val MORTO = 100

    /** What going out is worth. */
    const val GOING_OUT = 100

    /** What each red 3 is worth, and all four together (classic rules). */
    const val RED_THREE = 100
    const val ALL_RED_THREES = 800

    /** What the first cards a side lays down must be worth (classic rules). */
    const val OPENING = 50

    /** The most wild cards in one game (classic rules). */
    const val MAX_WILDS = 3

    fun isWild(c: Card) = c.rank == 2 || c.isJoker
    fun isRedThree(c: Card) = c.rank == 3 && c.suit.red
    fun isBlackThree(c: Card) = c.rank == 3 && !c.suit.red
    fun isCanasta(meld: List<Card>) = meld.size >= 7

    /** What a card counts on the table or in hand (red 3s of the classic rules are scored apart). */
    fun points(rules: CanastraRules, c: Card) = when {
        c.isJoker -> 50
        c.rank == 2 -> 20
        c.rank == 1 -> if (rules == CanastraRules.CLASSIC) 20 else 15
        c.rank <= 7 -> 5
        else -> 10
    }

    /** The wild card of a sequence, or null when it is clean (a 2 in its own place is not wild). */
    fun sequenceWild(meld: List<Card>): Card? = BuracoRules.arrange(meld)?.wild

    fun isClean(rules: CanastraRules, meld: List<Card>) =
        if (rules == CanastraRules.CLASSIC) meld.none { isWild(it) } else sequenceWild(meld) == null

    /** Orders [cards] into a valid game under [rules], or returns null. Black 3s are left to [layClassic]. */
    fun arrange(rules: CanastraRules, cards: List<Card>): List<Card>? =
        if (rules == CanastraRules.CLASSIC) arrangeSet(cards) else BuracoRules.arrange(cards)?.cards

    private fun arrangeSet(cards: List<Card>): List<Card>? {
        val (wilds, naturals) = cards.partition { isWild(it) }
        if (cards.size < 3 || naturals.size < 2 || wilds.size > MAX_WILDS) return null
        val rank = naturals[0].rank
        if (rank == 3 || naturals.any { it.rank != rank }) return null
        return naturals + wilds
    }

    /** The rank a set on the table is made of. */
    fun setRank(meld: List<Card>) = meld.first { !isWild(it) }.rank

    fun canastas(s: CanastraState, side: Int) = s.melds[side].count { isCanasta(it) }
    fun hasCleanCanasta(rules: CanastraRules, melds: List<List<Card>>) = melds.any { isCanasta(it) && isClean(rules, it) }

    /** Deals a hand for [players] seats (2, or 4 in pairs). */
    fun deal(random: Random, rules: CanastraRules = CanastraRules.BRAZILIAN, players: Int = 2): CanastraState {
        val sides = 2
        require(players to sides in TABLES)
        val classic = rules == CanastraRules.CLASSIC
        val deck = (if (classic) Decks.multiWithJokers(2, random) else Decks.multi(2, random)).toMutableList()
        fun take(n: Int) = List(n) { deck.removeAt(deck.lastIndex) }
        val hands = List(players) { take(if (classic && players == 2) 15 else 11) }
        val mortos = if (classic) emptyList() else List(sides) { take(11) }
        // Classic: the pile starts with a card turned up; a wild or a red 3 is covered by another.
        val pile = ArrayList<Card>()
        if (classic) do pile += take(1) while (isWild(pile.last()) || isRedThree(pile.last()))
        var s = CanastraState(
            rules, deck, pile, mortos, hands, List(sides) { emptyList() }, List(sides) { emptyList() }, List(sides) { false },
            players = players, sides = sides,
        )
        for (seat in 0 until players) s = layRedThrees(s, seat)
        return s
    }

    private fun CanastraState.withHand(p: Int, hand: List<Card>) = copy(hands = hands.toMutableList().also { it[p] = hand })
    private fun CanastraState.withMelds(side: Int, m: List<List<Card>>) = copy(melds = melds.toMutableList().also { it[side] = m })

    /**
     * Classic rules: lays down the red 3s in [seat]'s hand and replaces each from the deck. With no
     * card left to replace one, the hand ends.
     */
    private fun layRedThrees(start: CanastraState, seat: Int): CanastraState {
        var s = start
        if (!s.classic) return s
        while (!s.finished) {
            val red = s.hands[seat].firstOrNull { isRedThree(it) } ?: break
            val side = s.side(seat)
            s = s.withHand(seat, s.hands[seat] - red).copy(redThrees = s.redThrees.toMutableList().also { it[side] = it[side] + red })
            if (s.stock.isEmpty()) return s.copy(finished = true)
            s = s.withHand(seat, s.hands[seat] + s.stock.last()).copy(stock = s.stock.dropLast(1))
        }
        return s
    }

    /** Whether an empty hand of [side] picks up a morto instead of ending the game. */
    private fun mortoWaits(s: CanastraState, side: Int) = !s.tookMorto[side] && s.mortos.isNotEmpty()

    /** Why [p] may not end up with no cards, or null when the hand may be emptied. */
    private fun emptyHandError(s: CanastraState, p: Int, melds: List<List<Card>>): CanastraError? = when {
        s.classic -> CanastraError.CANNOT_GO_OUT.takeIf { melds.count { isCanasta(it) } < s.canastasToGoOut }
        mortoWaits(s, s.side(p)) -> CanastraError.MORTO_NEEDS_CANASTA.takeIf { melds.none { isCanasta(it) } }
        else -> CanastraError.CANNOT_GO_OUT.takeIf { !hasCleanCanasta(s.rules, melds) }
    }

    /** True when [p] may end up with no cards (to pick up the side's morto, or to go out). */
    fun canEmptyHand(s: CanastraState, p: Int, melds: List<List<Card>> = s.melds[s.side(p)]) = emptyHandError(s, p, melds) == null

    private fun checkHandSize(s: CanastraState, p: Int, left: Int, melds: List<List<Card>>): CanastraError? =
        if (left > 1) null else emptyHandError(s, p, melds)?.let { if (left == 0) it else CanastraError.KEEP_A_CARD }

    /** Handles an empty hand: pick up the side's morto, or go out and finish the hand. */
    private fun afterPlay(s: CanastraState, p: Int): CanastraState {
        if (s.hands[p].isNotEmpty()) return s
        val side = s.side(p)
        return if (mortoWaits(s, side)) {
            s.withHand(p, s.mortos.first()).copy(mortos = s.mortos.drop(1), tookMorto = s.tookMorto.toMutableList().also { it[side] = true })
        } else {
            s.copy(finished = true, wentOut = p)
        }
    }

    /** Draws the turn's cards from the deck (as many as are left). */
    fun drawFromStock(s: CanastraState): CanastraState {
        if (s.drawn || s.finished) return s
        var st = s
        repeat(s.drawCount) {
            if (st.stock.isEmpty()) {
                if (st.mortos.isEmpty()) return if (it == 0) st.copy(finished = true) else layRedThrees(st.copy(drawn = true), st.turn)
                // The deck ran out: a remaining morto becomes the new deck.
                st = st.copy(stock = st.mortos.first(), mortos = st.mortos.drop(1))
            }
            st = st.withHand(st.turn, st.hands[st.turn] + st.stock.last()).copy(stock = st.stock.dropLast(1))
        }
        return layRedThrees(st.copy(drawn = true), st.turn)
    }

    private fun minus(hand: List<Card>, cards: List<Card>) = hand.toMutableList().also { h -> cards.forEach { h.remove(it) } }

    /** The index of the first game of [melds] the card [c] can go on, or -1. */
    fun fitsMeld(rules: CanastraRules, c: Card, melds: List<List<Card>>) = melds.indexOfFirst { arrange(rules, it + c) != null }

    /**
     * True when the player in turn may take the pile. Brazilian: whenever it is not locked. Classic:
     * its top card must be used, with a pair of the hand or, once open and not frozen, with one equal
     * card and a wild, or onto a game.
     */
    fun canTakePile(s: CanastraState): Boolean {
        if (s.drawn || s.finished || s.discard.isEmpty() || s.locked) return false
        if (!s.classic) return true
        val top = s.discard.last()
        val hand = s.hands[s.turn]
        val equal = hand.count { it.rank == top.rank }
        val side = s.side(s.turn)
        return equal >= 2 || (s.opened(side) && !s.frozen && (fitsMeld(s.rules, top, s.melds[side]) >= 0 || (equal == 1 && hand.any { isWild(it) })))
    }

    private fun taken(s: CanastraState, next: CanastraState): CanastraState {
        val cards = s.discard.takeLast(3)
        val mine = s.side(s.turn) == 0
        return next.copy(
            discard = emptyList(), drawn = true,
            yourPicks = if (mine) (s.yourPicks + cards).takeLast(9) else s.yourPicks,
            theirPicks = if (mine) s.theirPicks else (s.theirPicks + cards).takeLast(9),
        )
    }

    /**
     * Takes the whole pile. In the classic rules its top card goes down at once with [withCards] of
     * the hand (which may hold other games too, to reach the opening) or, with no cards chosen, onto
     * the side's game of that rank or with a pair of the hand.
     */
    fun takeDiscardPile(s: CanastraState, withCards: List<Card> = emptyList()): CanastraResult {
        if (s.drawn || s.finished || s.discard.isEmpty()) return CanastraResult.Error(CanastraError.WRONG_PHASE)
        if (s.locked) return CanastraResult.Error(CanastraError.PILE_LOCKED)
        val p = s.turn
        if (!s.classic) return CanastraResult.Ok(taken(s, s.withHand(p, s.hands[p] + s.discard)))
        if (!canTakePile(s)) return CanastraResult.Error(CanastraError.PILE_NEEDS_PAIR)
        val side = s.side(p)
        val top = s.discard.last()
        val free = s.opened(side) && !s.frozen
        val onGame = free && fitsMeld(s.rules, top, s.melds[side]) >= 0
        val with = withCards.ifEmpty {
            val equal = s.hands[p].filter { it.rank == top.rank }
            when {
                onGame -> emptyList()
                equal.size >= 2 -> equal.take(2)
                else -> equal + s.hands[p].filter { isWild(it) }.minBy { points(s.rules, it) }
            }
        }
        val equal = with.count { it.rank == top.rank }
        if (equal < 2 && !(free && (onGame || (equal == 1 && with.any { isWild(it) })))) return CanastraResult.Error(CanastraError.PILE_NEEDS_PAIR)
        val melds = when (val laid = layClassic(s, with + top)) {
            is Laid.Error -> return CanastraResult.Error(laid.reason)
            is Laid.Ok -> laid.melds
        }
        // A red 3 turned up at the deal goes down with the pile, and is not replaced.
        val (reds, rest) = s.discard.dropLast(1).partition { isRedThree(it) }
        val hand = minus(s.hands[p], with) + rest
        checkHandSize(s, p, hand.size, melds)?.let { return CanastraResult.Error(it) }
        val next = s.withHand(p, hand).withMelds(side, melds).copy(redThrees = s.redThrees.toMutableList().also { it[side] = it[side] + reds })
        return CanastraResult.Ok(afterPlay(taken(s, next), p))
    }

    private sealed interface Laid {
        data class Ok(val melds: List<List<Card>>) : Laid
        data class Error(val reason: CanastraError) : Laid
    }

    /**
     * Classic rules: splits [cards] by rank into new games and additions to the side's games, sharing
     * out the wild cards: first to the games that need them, then to the longest. Checks the opening.
     */
    private fun layClassic(s: CanastraState, cards: List<Card>): Laid {
        val p = s.turn
        val current = s.melds[s.side(p)]
        val blackThrees = cards.filter { isBlackThree(it) }
        if (blackThrees.isNotEmpty()) {
            // Three or four together, without wild cards, and only to end the hand.
            val left = s.hands[p].size - cards.size
            if (blackThrees.size != cards.size || cards.size < 3) return Laid.Error(CanastraError.INVALID_GAME)
            return if (left <= 1 && canEmptyHand(s, p)) Laid.Ok(current + listOf(cards)) else Laid.Error(CanastraError.BLACK_THREES)
        }
        val (wilds, naturals) = cards.partition { isWild(it) }
        if (naturals.isEmpty()) return Laid.Error(CanastraError.INVALID_GAME)
        val melds = current.toMutableList()
        val touched = naturals.groupBy { it.rank }.map { (rank, group) ->
            val at = melds.indexOfFirst { setRank(it) == rank }
            if (at >= 0) at.also { melds[it] = melds[it] + group } else melds.size.also { melds += group }
        }
        val spare = wilds.toMutableList()
        for (i in touched) while (melds[i].size < 3 && spare.isNotEmpty()) melds[i] = melds[i] + spare.removeAt(0)
        while (spare.isNotEmpty()) {
            val target = touched.filter { i -> melds[i].count { isWild(it) } < MAX_WILDS }.maxByOrNull { melds[it].size } ?: return Laid.Error(CanastraError.INVALID_GAME)
            melds[target] = melds[target] + spare.removeAt(0)
        }
        for (i in touched) melds[i] = arrangeSet(melds[i]) ?: return Laid.Error(CanastraError.INVALID_GAME)
        if (current.isEmpty() && cards.sumOf { points(s.rules, it) } < OPENING) return Laid.Error(CanastraError.NEED_OPENING)
        return Laid.Ok(melds)
    }

    private fun lay(s: CanastraState, cards: List<Card>, melds: List<List<Card>>): CanastraResult {
        val p = s.turn
        val hand = minus(s.hands[p], cards)
        checkHandSize(s, p, hand.size, melds)?.let { return CanastraResult.Error(it) }
        return CanastraResult.Ok(afterPlay(s.withHand(p, hand).withMelds(s.side(p), melds), p))
    }

    /** Lays down [cards] as a new game; in the classic rules they may hold several games of different ranks. */
    fun meldNew(s: CanastraState, cards: List<Card>): CanastraResult {
        if (!s.drawn || s.finished) return CanastraResult.Error(CanastraError.WRONG_PHASE)
        if (s.classic) {
            return when (val laid = layClassic(s, cards)) {
                is Laid.Error -> CanastraResult.Error(laid.reason)
                is Laid.Ok -> lay(s, cards, laid.melds)
            }
        }
        val game = arrange(s.rules, cards) ?: return CanastraResult.Error(CanastraError.INVALID_GAME)
        return lay(s, cards, s.melds[s.side(s.turn)] + listOf(game))
    }

    /** Adds [cards] to game [meldIndex] of the side in turn (with a partner, the shared ones). */
    fun addToMeld(s: CanastraState, meldIndex: Int, cards: List<Card>): CanastraResult {
        if (!s.drawn || s.finished) return CanastraResult.Error(CanastraError.WRONG_PHASE)
        val melds = s.melds[s.side(s.turn)]
        val game = arrange(s.rules, melds[meldIndex] + cards) ?: return CanastraResult.Error(CanastraError.INVALID_GAME)
        return lay(s, cards, melds.toMutableList().also { it[meldIndex] = game })
    }

    fun discard(s: CanastraState, card: Card): CanastraResult {
        val p = s.turn
        if (!s.drawn || s.finished) return CanastraResult.Error(CanastraError.WRONG_PHASE)
        val hand = minus(s.hands[p], listOf(card))
        if (hand.isEmpty()) emptyHandError(s, p, s.melds[s.side(p)])?.let { return CanastraResult.Error(it) }
        var next = afterPlay(s.withHand(p, hand).copy(discard = s.discard + card), p)
        if (!next.finished) {
            // Nothing left to draw: the hand ends with this discard.
            next = if (next.stock.isEmpty() && next.mortos.isEmpty()) next.copy(finished = true) else next.copy(turn = (p + 1) % s.players, drawn = false)
        }
        return CanastraResult.Ok(next)
    }

    data class Score(val melded: Int, val canastas: Int, val redThrees: Int, val morto: Int, val inHand: Int, val wentOut: Int) {
        val total get() = melded + canastas + redThrees + morto - inHand + wentOut
    }

    /** The final score of [side]. */
    fun score(s: CanastraState, side: Int) = Score(
        melded = s.melds[side].sumOf { m -> m.sumOf { points(s.rules, it) } },
        canastas = s.melds[side].sumOf { canastaBonus(s.rules, it) },
        redThrees = redThreePoints(s, side),
        morto = if (s.tookMorto[side]) MORTO else 0,
        inHand = s.seatsOf(side).sumOf { handPoints(s, it) },
        wentOut = if (s.wentOut >= 0 && s.side(s.wentOut) == side) GOING_OUT else 0,
    )

    private fun canastaBonus(rules: CanastraRules, meld: List<Card>): Int {
        if (!isCanasta(meld)) return 0
        val clean = isClean(rules, meld)
        return if (rules == CanastraRules.CLASSIC) (if (clean) 500 else 300) else (if (clean) 200 else 100)
    }

    /** Points of one game on the table: its cards and its canasta bonus. */
    fun meldPoints(rules: CanastraRules, meld: List<Card>): Int = meld.sumOf { points(rules, it) } + canastaBonus(rules, meld)

    /** The red 3s of [side]: added once it has laid down a game, taken off while it has not. */
    fun redThreePoints(s: CanastraState, side: Int): Int {
        val n = s.redThrees[side].size
        val worth = if (n == 4) ALL_RED_THREES else n * RED_THREE
        return if (s.opened(side)) worth else -worth
    }

    /** Points of the cards in [seat]'s hand, which count against its side at the end. */
    fun handPoints(s: CanastraState, seat: Int): Int = s.hands[seat].sumOf { points(s.rules, it) }

    /**
     * The running score of [side], shown during the hand: its games, red 3s and morto. The cards in
     * hand are left out because the others cannot see them; once the hand is over it is the final [score].
     */
    fun currentPoints(s: CanastraState, side: Int): Int =
        if (s.finished) score(s, side).total else s.melds[side].sumOf { meldPoints(s.rules, it) } + redThreePoints(s, side) + if (s.tookMorto[side]) MORTO else 0
}
