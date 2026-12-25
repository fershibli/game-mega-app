package io.github.fershibli.megagames.games.canastra

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.cards.Card
import kotlin.math.abs
import kotlin.random.Random

/**
 * The computer's Canastra strategy, a hand-written heuristic player tuned per difficulty:
 *
 * - Easy: rarely takes the pile, lays down whatever it can, spends its wild cards badly and discards
 *   almost at random among its least useful cards.
 * - Medium: takes the pile when it helps, keeps its wild cards for games that are close to a
 *   canasta and avoids discarding cards that go on your games.
 * - Hard: also weighs the whole pile, never dirties a clean canasta and remembers which cards you
 *   picked up so as not to feed you; in the classic rules it saves its black 3s for a big pile.
 *
 * It only uses what a player at the table would see: its own hand, the games on the table, the
 * pile and the cards picked up from it. Partners share their side's games; the danger of a discard
 * is judged against the next player's side.
 *
 * A turn is returned as a list of intermediate states so the screen can show each step.
 */
object CanastraAi {

    private fun natural(c: Card) = !Canastra.isWild(c) && c.rank != 3

    /** The rank of [c] in a sequence, with the ace after the king. */
    private fun high(c: Card) = if (c.rank == 1) 14 else c.rank

    /** True when [a] and [b] could end up in the same game. */
    private fun related(rules: CanastraRules, a: Card, b: Card) = !Canastra.isWild(a) && !Canastra.isWild(b) &&
        if (rules == CanastraRules.CLASSIC) a.rank == b.rank
        else a.suit == b.suit && a.rank != b.rank && (abs(a.rank - b.rank) <= 2 || abs(high(a) - high(b)) <= 2)

    private fun neighbours(rules: CanastraRules, card: Card, hand: List<Card>) = hand.count { it !== card && related(rules, it, card) }

    /** How much the player wants to keep [card]. */
    private fun keepValue(s: CanastraState, card: Card, hand: List<Card>, melds: List<List<Card>>): Double {
        if (Canastra.isWild(card)) return 100.0
        if (s.classic && card.rank == 3) return 0.0
        var v = neighbours(s.rules, card, hand) * 10.0
        if (Canastra.fitsMeld(s.rules, card, melds) >= 0) v += 30
        // A twin of a card already in hand is no use in a sequence.
        if (!s.classic && hand.count { it.suit == card.suit && it.rank == card.rank } > 1) v -= 4
        return v
    }

    /** True if [card] can be laid down right away: on a game, or in a clean one with two cards of the hand. */
    private fun usableNow(rules: CanastraRules, card: Card, hand: List<Card>, melds: List<List<Card>>): Boolean {
        if (Canastra.isWild(card)) return true
        if (Canastra.fitsMeld(rules, card, melds) >= 0) return true
        val near = hand.filter { related(rules, it, card) }
        for (i in near.indices) for (j in i + 1 until near.size) {
            val game = listOf(card, near[i], near[j])
            if (Canastra.arrange(rules, game) != null && Canastra.isClean(rules, game)) return true
        }
        return false
    }

    /**
     * Classic rules: cards of [hand] that open with [Canastra.OPENING] points or more, spending as few wild
     * cards as possible; null when there are not enough. With [top], the pile's top card and a pair
     * equal to it are part of them (the top card itself is not in the result).
     */
    internal fun opening(hand: List<Card>, top: Card? = null): List<Card>? {
        fun worth(c: Card) = Canastra.points(CanastraRules.CLASSIC, c)
        val groups = hand.filter { natural(it) }.groupBy { it.rank }
        val games = ArrayList<List<Card>>()
        if (top != null) games += groups[top.rank]?.takeIf { it.size >= 2 } ?: return null
        val rest = groups.values.filter { it[0].rank != top?.rank }
        games += rest.filter { it.size >= 3 }
        val pairs = rest.filter { it.size == 2 }.sortedByDescending { worth(it[0]) }.toMutableList()
        val wilds = hand.filter { Canastra.isWild(it) }.sortedBy { worth(it) }.toMutableList()
        val chosen = games.flatten().toMutableList()
        var points = chosen.sumOf { worth(it) } + (top?.let { worth(it) } ?: 0)
        var spare = games.size * Canastra.MAX_WILDS
        while (points < Canastra.OPENING && wilds.isNotEmpty()) {
            if (pairs.isNotEmpty()) {
                val pair = pairs.removeAt(0)
                chosen += pair
                points += pair.sumOf { worth(it) }
                spare += Canastra.MAX_WILDS
            } else if (spare == 0) return null
            val wild = wilds.removeAt(0)
            chosen += wild
            points += worth(wild)
            spare--
        }
        return chosen.takeIf { points >= Canastra.OPENING }
    }

    /** What the player would put with the pile's top card to take it (nothing: let the rules choose), or null when it cannot. */
    private fun pileCards(s: CanastraState): List<Card>? = when {
        !Canastra.canTakePile(s) -> null
        !s.classic || s.opened(s.side(s.turn)) -> emptyList()
        else -> opening(s.hands[s.turn], s.discard.last())
    }

    fun wantsPile(s: CanastraState, difficulty: Difficulty, random: Random): Boolean {
        if (pileCards(s) == null) return false
        val pile = s.discard
        val hand = s.hands[s.turn]
        val side = s.side(s.turn)
        val melds = s.melds[side]
        val top = pile.last()
        // Classic: a pile no bigger than what the deck gives is worth less than drawing.
        if (s.classic && difficulty != Difficulty.EASY && pile.size <= s.drawCount) return false
        // Close to going out, a big pile only delays it (the Hard player of the classic rules takes its points).
        val ready = Canastra.canEmptyHand(s, s.turn) && (s.classic || s.tookMorto[side]) && hand.size <= 5
        if (difficulty != Difficulty.EASY && ready && pile.size > 2 && !(s.classic && difficulty >= Difficulty.HARD)) return false
        val topUseful = s.classic || usableNow(s.rules, top, hand, melds)
        return when (difficulty) {
            Difficulty.EASY -> topUseful && random.nextFloat() < 0.4f
            Difficulty.MEDIUM -> topUseful
            Difficulty.HARD, Difficulty.VERY_HARD -> {
                var value = 0.0
                for (c in pile) value += when {
                    Canastra.isWild(c) -> 4.0
                    usableNow(s.rules, c, hand, melds) -> 3.0
                    neighbours(s.rules, c, hand) >= (if (s.classic) 1 else 2) -> 1.0
                    else -> -0.5
                }
                topUseful || (pile.size >= 4 && value >= 2.0)
            }
        }
    }

    /** Groups of 3+ natural cards in [hand] that make a game: runs of one suit, or sets of one rank. */
    private fun naturalGames(rules: CanastraRules, hand: List<Card>): List<List<Card>> {
        val naturals = hand.filter { !Canastra.isWild(it) }
        if (rules == CanastraRules.CLASSIC) return naturals.filter { it.rank != 3 }.groupBy { it.rank }.values.filter { it.size >= 3 }
        val out = ArrayList<List<Card>>()
        for ((_, cards) in naturals.groupBy { it.suit }) {
            val byRank = HashMap<Int, Card>()
            cards.forEach { byRank.getOrPut(it.rank) { it } }
            byRank[1]?.let { byRank[14] = it }
            var r = 1
            while (r <= 14) {
                if (byRank[r] == null) { r++; continue }
                var end = r
                while (byRank[end + 1] != null) end++
                if (end - r + 1 >= 3) out += (r..end).map { byRank.getValue(it) }
                r = end + 1
            }
        }
        return out.sortedByDescending { it.size }
    }

    /** Games of two natural cards and a wild one. */
    private fun wildGames(rules: CanastraRules, hand: List<Card>): List<List<Card>> {
        val wild = hand.filter { Canastra.isWild(it) }.minByOrNull { Canastra.points(rules, it) } ?: return emptyList()
        val naturals = hand.filter { !Canastra.isWild(it) }
        val out = ArrayList<List<Card>>()
        for (i in naturals.indices) for (j in i + 1 until naturals.size) {
            if (!related(rules, naturals[i], naturals[j])) continue
            val game = listOf(naturals[i], naturals[j], wild)
            if (Canastra.arrange(rules, game) != null) out += game
        }
        return out
    }

    private fun applyOk(r: CanastraResult): CanastraState? = (r as? CanastraResult.Ok)?.state

    /** The next thing the player lays down, or null when it is done. */
    private fun nextLay(s: CanastraState, difficulty: Difficulty): CanastraState? {
        val me = s.turn
        val side = s.side(me)
        val hand = s.hands[me]
        val melds = s.melds[side]
        if (s.classic && !s.opened(side)) return opening(hand)?.let { applyOk(Canastra.meldNew(s, it)) }
        // 1) Natural cards on the side's games.
        for (card in hand.filter { !Canastra.isWild(it) }.sortedBy { it.rank }) {
            val at = Canastra.fitsMeld(s.rules, card, melds)
            if (at >= 0) applyOk(Canastra.addToMeld(s, at, listOf(card)))?.let { return it }
        }
        // 2) New natural games.
        for (game in naturalGames(s.rules, hand)) applyOk(Canastra.meldNew(s, game))?.let { return it }
        // 3) A wild card, on the longest game it may go on (the Easy player spends it on the shortest).
        val wild = hand.filter { Canastra.isWild(it) }.minByOrNull { Canastra.points(s.rules, it) } ?: return null
        val wilds = hand.count { Canastra.isWild(it) }
        val enough = if (s.classic) Canastra.canastas(s, side) >= s.canastasToGoOut else Canastra.hasCleanCanasta(s.rules, melds)
        for (i in melds.indices.sortedBy { if (difficulty == Difficulty.EASY) melds[it].size else -melds[it].size }) {
            val m = melds[i]
            val canasta = Canastra.isCanasta(m)
            val clean = Canastra.isClean(s.rules, m)
            val allowed = when {
                difficulty == Difficulty.EASY -> true
                // A clean canasta stays clean; a finished one takes more wild cards only to go out.
                canasta -> !clean && enough && hand.size <= 4
                s.classic -> m.size + wilds >= 7 || m.size >= (if (difficulty == Difficulty.MEDIUM) 5 else 3) || (enough && hand.size <= 4)
                difficulty == Difficulty.MEDIUM -> m.size >= 5
                // Without a clean canasta yet, the longest clean run is kept clean.
                else -> m.size >= 4 && (enough || melds.any { o -> o !== m && Canastra.isClean(s.rules, o) && o.size >= m.size } || (m.size == 6 && melds.none { Canastra.isCanasta(it) }))
            }
            if (allowed) applyOk(Canastra.addToMeld(s, i, listOf(wild)))?.let { return it }
        }
        // 4) New games with a wild card, when the hand is long or the end is near.
        if (difficulty == Difficulty.EASY || (enough && hand.size <= 5) || hand.size > (if (s.classic || difficulty == Difficulty.MEDIUM) 9 else 11)) {
            for (game in wildGames(s.rules, hand)) applyOk(Canastra.meldNew(s, game))?.let { return it }
        }
        return null
    }

    /**
     * Plays the rest of the computer's turn from [start] (which may already be after the draw, for
     * example when a saved game is restored). Returns every intermediate state, ending with the state
     * after the discard (or after going out).
     */
    fun playTurn(start: CanastraState, difficulty: Difficulty, random: Random): List<CanastraState> {
        val steps = ArrayList<CanastraState>()
        var s = start
        val me = s.turn
        val side = s.side(me)
        if (!s.drawn) {
            val with = if (wantsPile(s, difficulty, random)) pileCards(s) else null
            s = with?.let { applyOk(Canastra.takeDiscardPile(s, it)) } ?: Canastra.drawFromStock(s)
            steps += s
        }
        while (!s.finished && s.turn == me) {
            s = nextLay(s, difficulty) ?: break
            steps += s
        }
        if (s.finished || s.turn != me) return steps

        // Discard the least useful card, avoiding cards that would help the next side.
        val hand = s.hands[me]
        val theirMelds = s.melds[s.side((me + 1) % s.players)]
        val theirPicks = if (side == 0) s.theirPicks else s.yourPicks
        val scored = hand.map { c ->
            var cost = keepValue(s, c, hand, s.melds[side])
            val feeds = !Canastra.isWild(c) && Canastra.fitsMeld(s.rules, c, theirMelds) >= 0
            when (difficulty) {
                Difficulty.EASY -> Unit
                Difficulty.MEDIUM -> if (feeds) cost += 35.0
                Difficulty.HARD, Difficulty.VERY_HARD -> {
                    if (feeds) cost += 60.0
                    if (theirPicks.any { related(s.rules, it, c) }) cost += 12.0
                    // Cards like the ones already thrown away are less likely to be wanted.
                    if (s.discard.any { related(s.rules, it, c) }) cost -= 6.0
                    // A black 3 blocks the next player: spend it when the pile is worth protecting.
                    if (s.classic && Canastra.isBlackThree(c)) cost += if (s.discard.size >= 4) -40.0 else 12.0
                }
            }
            c to cost + random.nextDouble() * (if (difficulty == Difficulty.EASY) 25.0 else 3.0)
        }.sortedBy { it.second }
        for ((card, _) in scored) applyOk(Canastra.discard(s, card))?.let { steps += it; return steps }
        return steps
    }
}
