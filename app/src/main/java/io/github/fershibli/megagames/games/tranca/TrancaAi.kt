package io.github.fershibli.megagames.games.tranca

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.cards.Card
import kotlin.math.abs
import kotlin.random.Random

/**
 * The computer's Tranca strategy, a hand-written heuristic player tuned per difficulty:
 *
 * - Easy: rarely takes the pile, lays down whatever it can and discards almost at random among its
 *   least useful cards.
 * - Medium: takes the pile when it can, protects its wild cards, avoids discarding cards that go on
 *   your games and throws a black 3 to lock the pile.
 * - Hard: also weighs the whole pile, keeps its black 3s for when the pile is worth locking, never
 *   dirties a clean canasta and remembers which cards you picked up so as not to feed you.
 *
 * It only uses what a player at the table would see: its own hand, the games and red 3s on the
 * table, the top of the pile and the cards picked up from it. Partners share their side's games;
 * the danger of a discard is judged against the next player's side.
 *
 * A turn is returned as a list of intermediate states so the screen can show each step.
 */
object TrancaAi {
    private fun natural(c: Card) = !TrancaRules.isWild(c) && c.rank != 3

    /** Cards of [hand] that could make a game with [card]: same rank, or same suit within two ranks. */
    private fun neighbours(card: Card, hand: List<Card>): Int = hand.count { o ->
        o !== card && natural(o) && (o.rank == card.rank || (o.suit == card.suit && abs(TrancaRules.seqRank(o) - TrancaRules.seqRank(card)) <= 2))
    }

    /** How much the player wants to keep [card]. */
    private fun keepValue(card: Card, hand: List<Card>, melds: List<List<Card>>): Double {
        if (TrancaRules.isWild(card)) return 100.0
        if (TrancaRules.isBlackThree(card)) return 0.0
        var v = 0.0
        if (Tranca.fitsMeld(card, melds) >= 0) v += 30
        v += neighbours(card, hand) * 10.0
        return v
    }

    /** One way to take the pile: the hand cards that go with its top card, or the game it goes on. */
    private data class PileMove(val withCards: List<Card>, val meld: Int?)

    /** The best way to use the pile's top card, natural cards first; null when it cannot be used. */
    private fun pileMove(s: TrancaState): PileMove? {
        if (!Tranca.canTakePile(s)) return null
        val top = s.discard.last()
        val melds = s.melds[s.side(s.turn)]
        val onMeld = melds.indices.filter { TrancaRules.arrange(melds[it] + top) != null }
        // On a game, preferring one that stays clean.
        onMeld.firstOrNull { TrancaRules.isClean(melds[it]) || TrancaRules.isWild(top) }?.let { return PileMove(emptyList(), it) }
        val hand = s.hands[s.turn]
        var withWild: List<Card>? = null
        for (i in hand.indices) for (j in i + 1 until hand.size) {
            val pair = listOf(hand[i], hand[j])
            val a = TrancaRules.arrange(pair + top) ?: continue
            if (a.wild == null) return PileMove(pair, null)
            if (withWild == null) withWild = pair
        }
        onMeld.firstOrNull()?.let { return PileMove(emptyList(), it) }
        return withWild?.let { PileMove(it, null) }
    }

    fun wantsPile(s: TrancaState, difficulty: Difficulty, random: Random): Boolean {
        if (pileMove(s) == null) return false
        val pile = s.discard
        val hand = s.hands[s.turn]
        val melds = s.melds[s.side(s.turn)]
        // Close to going out (morto picked up and a clean canasta down), a big pile only delays it.
        val readyToGoOut = s.tookMorto[s.side(s.turn)] && TrancaRules.hasCleanCanasta(melds) && hand.size <= 5
        if (difficulty != Difficulty.EASY && readyToGoOut && pile.size > 2) return false
        return when (difficulty) {
            Difficulty.EASY -> random.nextFloat() < 0.4f
            Difficulty.MEDIUM -> true
            Difficulty.HARD, Difficulty.VERY_HARD -> {
                // A small pile that only gives the top card is not worth breaking a hand for.
                var value = 2.0
                for (c in pile.dropLast(1)) {
                    value += when {
                        TrancaRules.isWild(c) -> 4.0
                        Tranca.fitsMeld(c, melds) >= 0 -> 2.0
                        neighbours(c, hand) >= 1 -> 1.0
                        else -> -0.3
                    }
                }
                value >= 1.5
            }
        }
    }

    /** Groups of 3+ natural cards in [hand] that make a game: runs of one suit and sets of one rank. */
    private fun naturalGames(hand: List<Card>): List<List<Card>> {
        val out = ArrayList<List<Card>>()
        val naturals = hand.filter { natural(it) }
        for ((_, cards) in naturals.groupBy { it.suit }) {
            val byRank = cards.associateBy { TrancaRules.seqRank(it) }
            var r = 4
            while (r <= 14) {
                if (byRank[r] == null) { r++; continue }
                var end = r
                while (end + 1 <= 14 && byRank[end + 1] != null) end++
                if (end - r + 1 >= 3) out += (r..end).map { byRank.getValue(it) }
                r = end + 1
            }
        }
        for ((_, cards) in naturals.groupBy { it.rank }) if (cards.size >= 3) out += cards
        return out.sortedByDescending { it.size }
    }

    /** Games of two natural cards and the wild (5-?-7, 5-6-?, or 9-9-?). */
    private fun wildGames(hand: List<Card>): List<List<Card>> {
        val wild = hand.firstOrNull { TrancaRules.isWild(it) } ?: return emptyList()
        val naturals = hand.filter { natural(it) }
        val out = ArrayList<List<Card>>()
        for (i in naturals.indices) for (j in i + 1 until naturals.size) {
            val candidate = listOf(naturals[i], naturals[j], wild)
            if (TrancaRules.arrange(candidate) != null) out += candidate
        }
        return out
    }

    private fun applyOk(r: TrancaResult): TrancaState? = (r as? TrancaResult.Ok)?.state

    /**
     * Plays the rest of the computer's turn from [start] (which may already be after the draw, for
     * example when a saved game is restored). Returns every intermediate state, ending with the state
     * after the discard (or after going out).
     */
    fun playTurn(start: TrancaState, difficulty: Difficulty, random: Random): List<TrancaState> {
        val steps = ArrayList<TrancaState>()
        var s = start
        val me = s.turn
        val side = s.side(me)
        if (!s.drawn) {
            val move = if (wantsPile(s, difficulty, random)) pileMove(s) else null
            s = move?.let { applyOk(Tranca.takeDiscardPile(s, it.withCards, it.meld)) } ?: Tranca.drawFromStock(s)
            steps += s
            if (s.finished || s.turn != me) return steps
        }

        // Lay down cards until nothing more can be done.
        var progress = true
        while (progress && !s.finished && s.turn == me) {
            progress = false
            // 1) Natural cards on the side's games.
            for (card in s.hands[me].filter { natural(it) }.sortedBy { TrancaRules.seqRank(it) }) {
                val idx = Tranca.fitsMeld(card, s.melds[side])
                if (idx < 0) continue
                applyOk(Tranca.addToMeld(s, idx, listOf(card)))?.let { s = it; steps += s; progress = true }
                if (progress) break
            }
            if (progress) continue
            // 2) New natural games.
            for (game in naturalGames(s.hands[me])) {
                applyOk(Tranca.meldNew(s, game))?.let { s = it; steps += s; progress = true }
                if (progress) break
            }
            if (progress) continue
            // 3) The wild card.
            val wild = s.hands[me].firstOrNull { TrancaRules.isWild(it) } ?: continue
            val melds = s.melds[side]
            // With the morto picked up and a clean canasta down, the wild only helps to go out, as long
            // as the last clean canasta stays clean.
            val nearOut = s.tookMorto[side] && TrancaRules.hasCleanCanasta(melds)
            val cleanCanastas = melds.count { TrancaRules.isCanasta(it) && TrancaRules.isClean(it) }
            val target = melds.indices.firstOrNull { i ->
                val m = melds[i]
                val clean = TrancaRules.isClean(m)
                val allowed = if (nearOut && difficulty != Difficulty.EASY) !(TrancaRules.isCanasta(m) && cleanCanastas == 1) else when (difficulty) {
                    Difficulty.EASY -> true
                    Difficulty.MEDIUM -> m.size >= 5 && !(TrancaRules.isCanasta(m) && clean)
                    Difficulty.HARD, Difficulty.VERY_HARD ->
                        (m.size >= 4 && !TrancaRules.isCanasta(m)) || (m.size == 6 && TrancaRules.hasCleanCanasta(melds))
                }
                allowed && clean && TrancaRules.arrange(m + wild) != null
            }
            if (target != null) {
                applyOk(Tranca.addToMeld(s, target, listOf(wild)))?.let { s = it; steps += s; progress = true }
            } else if (difficulty == Difficulty.EASY || nearOut || s.hands[me].size > (if (difficulty == Difficulty.MEDIUM) 9 else 7)) {
                for (game in wildGames(s.hands[me])) {
                    applyOk(Tranca.meldNew(s, game))?.let { s = it; steps += s; progress = true }
                    if (progress) break
                }
            }
        }
        if (s.finished || s.turn != me) return steps

        // Discard the least useful card, avoiding cards that would help the next side.
        val hand = s.hands[me]
        val nextSide = s.side((me + 1) % s.players)
        val theirMelds = s.melds[nextSide]
        val theirPicks = if (side == 0) s.theirPicks else s.yourPicks
        val pileSize = s.discard.size
        val scored = hand.map { c ->
            var cost = keepValue(c, hand, s.melds[side])
            when (difficulty) {
                Difficulty.EASY -> Unit
                Difficulty.MEDIUM -> {
                    if (Tranca.fitsMeld(c, theirMelds) >= 0) cost += 35.0
                    if (TrancaRules.isBlackThree(c)) cost -= 10.0
                }
                Difficulty.HARD, Difficulty.VERY_HARD -> {
                    if (Tranca.fitsMeld(c, theirMelds) >= 0) cost += 60.0
                    if (theirPicks.any { natural(it) && natural(c) && (it.rank == c.rank || (it.suit == c.suit && abs(it.rank - c.rank) <= 2)) }) cost += 12.0
                    // Cards like the ones already thrown away are less likely to be wanted.
                    if (s.discard.any { it.rank == c.rank }) cost -= 6.0
                    // A black 3 locks the pile: spend it when the pile is worth protecting.
                    if (TrancaRules.isBlackThree(c)) cost += if (pileSize >= 4) -40.0 else 18.0
                }
            }
            c to cost + random.nextDouble() * (if (difficulty == Difficulty.EASY) 25.0 else 3.0)
        }.sortedBy { it.second }
        for ((card, _) in scored) {
            applyOk(Tranca.discard(s, card))?.let { steps += it; return steps }
        }
        return steps
    }
}
