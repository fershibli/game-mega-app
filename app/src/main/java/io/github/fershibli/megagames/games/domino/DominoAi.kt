package io.github.fershibli.megagames.games.domino

import io.github.fershibli.megagames.core.Difficulty
import kotlin.random.Random

/**
 * The computer players of Dominoes. They see their own tiles, the line, how many tiles each seat
 * holds and who passed on which numbers (everybody sees that); never the other hands or the stock.
 *
 * - Easy: plays a tile that fits, often without thinking.
 * - Medium: gets rid of its heaviest tiles first, doubles before the others (they are the hardest
 *   to place later).
 * - Hard: also keeps a variety of numbers for its next turns, leaves ends that the next player is
 *   known (or bound) to lack, never shuts out its partner when it can help it, and blocks the
 *   line when the count of pips favours its side.
 */
object DominoAi {
    /** Tiles [seat] has not seen: not in its hand and not on the line. */
    private fun unseen(s: DominoState, seat: Int): List<Tile> {
        val seen = HashSet<Tile>(s.hands[seat])
        s.line.forEach { seen += it.tile }
        return Tile.SET.filter { it !in seen }
    }

    /** The ends of the line after [m]. */
    private fun endsAfter(s: DominoState, m: DominoMove): Pair<Int, Int> {
        val l = s.leftEnd
        val r = s.rightEnd
        if (l == null || r == null) return m.tile.a to m.tile.b
        return if (m.end == End.LEFT) m.tile.other(l) to r else l to m.tile.other(r)
    }

    private fun lacks(s: DominoState, seat: Int, n: Int) = s.lacks.getOrElse(seat) { 0 } and (1 shl n) != 0

    fun score(s: DominoState, m: DominoMove, careful: Boolean, unseen: List<Tile> = unseen(s, m.seat)): Double {
        val rest = s.hands[m.seat] - m.tile
        if (rest.isEmpty()) return 1000.0
        var v = m.tile.pips.toDouble()
        if (m.tile.double) v += 3.0
        if (!careful) return v
        val (l, r) = endsAfter(s, m)
        // Keep tiles that fit the new ends, and a variety of numbers, for the next turns.
        v += rest.count { it.has(l) || it.has(r) } * 2.5
        v += rest.flatMap { listOf(it.a, it.b) }.toSet().size * 1.5
        val next = (m.seat + 1) % s.seats
        val partner = if (s.seats == 4) (m.seat + 2) % s.seats else -1
        for (end in setOf(l, r)) {
            // No unseen tile has this number: nobody else can play on this end.
            val left = unseen.count { it.has(end) }
            if (left == 0) v += 4.0
            if (lacks(s, next, end)) v += 4.0
            if (partner >= 0 && lacks(s, partner, end)) v -= 3.0
        }
        if (lacks(s, next, l) && lacks(s, next, r)) v += 6.0
        // Closing the line: only worth it when our side holds fewer pips.
        val closes = unseen.none { it.has(l) || it.has(r) } && rest.none { it.has(l) || it.has(r) }
        if (closes) {
            val ours = s.hands.indices.filter { Domino.team(it) == Domino.team(m.seat) && it != m.seat }.sumOf { seat ->
                // A partner's tiles are hidden: count an average tile for each.
                s.hands[seat].size * 6
            } + rest.sumOf { it.pips }
            val theirs = s.hands.indices.filter { Domino.team(it) != Domino.team(m.seat) }.sumOf { s.hands[it].size * 6 }
            v += if (ours < theirs) 15.0 else -15.0
        }
        return v
    }

    fun best(s: DominoState, careful: Boolean): DominoMove? {
        val moves = Domino.moves(s)
        if (moves.isEmpty()) return null
        val unseen = unseen(s, s.turn)
        return moves.maxWith(compareBy<DominoMove>({ score(s, it, careful, unseen) }, { it.tile.pips }, { it.end == End.RIGHT }))
    }

    /** The careful choice for the seat in turn: also the Hint. */
    fun hint(s: DominoState): DominoMove? = best(s, careful = true)

    fun choose(s: DominoState, d: Difficulty, random: Random): DominoMove? = when (d) {
        Difficulty.EASY -> {
            val moves = Domino.moves(s)
            if (moves.isNotEmpty() && random.nextFloat() < 0.7f) moves.random(random) else best(s, careful = false)
        }
        Difficulty.MEDIUM -> best(s, careful = false)
        Difficulty.HARD, Difficulty.VERY_HARD -> best(s, careful = true)
    }

    /** One step of the seat in turn: a tile, a tile bought from the stock, or a pass. */
    fun step(s: DominoState, d: Difficulty, random: Random): DominoState {
        if (Domino.actor(s) < 0) return s
        choose(s, d, random)?.let { m -> return Domino.play(s, m.tile, m.end) ?: s }
        return Domino.draw(s) ?: Domino.pass(s) ?: s
    }

    /** In a lesson the computer answers with its first move, which the lesson is built around. */
    fun lessonStep(s: DominoState): DominoState {
        if (Domino.actor(s) < 0) return s
        Domino.moves(s).firstOrNull()?.let { m -> return Domino.play(s, m.tile, m.end) ?: s }
        return Domino.draw(s) ?: Domino.pass(s) ?: s
    }
}
