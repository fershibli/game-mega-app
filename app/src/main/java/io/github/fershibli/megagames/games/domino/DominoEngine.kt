package io.github.fershibli.megagames.games.domino

import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Dominoes, the "dominó" played all over Brazil, with the 28 tiles of a double-six set.
 *
 * - 2 players, or 4 in two pairs (partners across: seats 0 and 2 against 1 and 3). Play goes
 *   counterclockwise; seat 0 is you. Seven tiles each.
 * - With 2 players the other 14 tiles stay face down as the stock ("monte"): a player with nothing
 *   to play buys one tile at a time until one fits, and passes only when the stock is out. With 4
 *   there is no stock: a player with nothing to play passes.
 * - The first hand of a game starts with the highest double (6-6 in a game of four); whoever holds
 *   it plays it. If nobody holds a double (possible with 2 players), the heaviest tile starts.
 *   The next hands are started by whoever won the last one, with any tile.
 * - A tile goes on one of the two open ends of the line, with the matching number touching.
 * - Whoever plays their last tile wins the hand ("bateu"). If nobody can play ("jogo fechado"),
 *   the side with fewer pips in hand wins it; equal pips give the hand to nobody.
 * - The winning side scores the pips left in the other side's hands. The first side to reach
 *   [Domino.TARGET] points wins the game.
 */
@Serializable
data class Tile(val a: Int, val b: Int) {
    val pips: Int get() = a + b
    val double: Boolean get() = a == b
    fun has(n: Int) = a == n || b == n
    fun other(n: Int) = if (a == n) b else a

    /** "3-5", the name used in places of a lesson and in test tags. */
    override fun toString() = "$a-$b"

    /** "3–5", the name shown on screen and read aloud. */
    val label: String get() = "$a–$b"

    companion object {
        /** The 28 tiles of a double-six set, from 0-0 to 6-6. */
        val SET: List<Tile> = (0..6).flatMap { a -> (a..6).map { b -> Tile(a, b) } }
    }
}

/** A tile on the table, with the number on its [left] and on its [right] in the order of the line. */
@Serializable
data class Placed(val left: Int, val right: Int) {
    val tile: Tile get() = Tile(minOf(left, right), maxOf(left, right))
}

/** The two open ends of the line. */
enum class End { LEFT, RIGHT }

/** A tile played by [seat] on [end] of the line. */
@Serializable
data class DominoMove(val seat: Int, val tile: Tile, val end: End)

/** What a seat did last, for the line under the table. [drew] counts the tiles bought in a row. */
@Serializable
data class DominoEvent(val seat: Int, val tile: Tile? = null, val passed: Boolean = false, val drew: Int = 0)

@Serializable
data class DominoResult(
    /** The seat that played its last tile, or -1 when the line was blocked. */
    val outSeat: Int,
    /** The side that won the hand, -1 when a blocked hand was a tie. */
    val winner: Int,
    /** Pips left in the hands of each side. */
    val pips: List<Int>,
    val points: List<Int>,
)

@Serializable
data class DominoState(
    /** 2 or 4; 0 until dealt. */
    val seats: Int = 0,
    val hands: List<List<Tile>> = emptyList(),
    val line: List<Placed> = emptyList(),
    /** How many tiles of [line] were added on the left of the first tile of the hand. */
    val leftCount: Int = 0,
    val stock: List<Tile> = emptyList(),
    val turn: Int = 0,
    /** Who began this hand. */
    val starter: Int = 0,
    /** The tile the hand must start with (the highest double of the first hand), or null for any. */
    val opening: Tile? = null,
    /** Passes in a row: when every seat has passed, the line is blocked. */
    val passes: Int = 0,
    /**
     * Numbers each seat is known not to hold, one bit per number: everybody sees who passed on
     * which ends. Buying a tile hides that again (the new tile may have them).
     */
    val lacks: List<Int> = emptyList(),
    val last: DominoEvent? = null,
    val scores: List<Int> = listOf(0, 0),
    val result: DominoResult? = null,
    val finished: Boolean = false,
    /** Hands played in this game, counting the one on the table. */
    val round: Int = 0,
) {
    val started: Boolean get() = seats > 0 && hands.isNotEmpty()
    val handOver: Boolean get() = result != null

    /** The number on each open end, or null while the line is empty. */
    val leftEnd: Int? get() = line.firstOrNull()?.left
    val rightEnd: Int? get() = line.lastOrNull()?.right
}

object Domino {
    const val HAND = 7
    const val TARGET = 50

    fun team(seat: Int) = seat % 2

    fun newGame(seats: Int, random: Random): DominoState {
        require(seats == 2 || seats == 4)
        return deal(DominoState(seats = seats), random, first = true, starter = 0)
    }

    /** Shuffles and deals a hand; the first hand of a game starts with the highest double. */
    fun deal(s: DominoState, random: Random, first: Boolean, starter: Int): DominoState {
        val tiles = Tile.SET.shuffled(random)
        val hands = List(s.seats) { tiles.subList(it * HAND, (it + 1) * HAND).toList() }
        val stock = if (s.seats == 2) tiles.drop(s.seats * HAND) else emptyList()
        var who = starter
        var opening: Tile? = null
        if (first) {
            val held = hands.flatten()
            opening = held.filter { it.double }.maxByOrNull { it.a } ?: held.maxWith(compareBy({ it.pips }, { maxOf(it.a, it.b) }))
            who = hands.indexOfFirst { opening in it }
        }
        return s.copy(
            hands = hands, line = emptyList(), leftCount = 0, stock = stock, turn = who, starter = who, opening = opening,
            passes = 0, lacks = List(s.seats) { 0 }, last = null, result = null, round = s.round + 1,
        )
    }

    fun nextHand(s: DominoState, random: Random): DominoState {
        val r = s.result
        if (r == null || s.finished) return s
        return deal(s, random, first = false, starter = nextStarter(s, r))
    }

    /** Whoever went out starts the next hand; after a blocked one, the winner with fewest pips. */
    private fun nextStarter(s: DominoState, r: DominoResult): Int {
        if (r.outSeat >= 0) return r.outSeat
        val order = List(s.seats) { (s.starter + 1 + it) % s.seats }
        if (r.winner < 0) return order.first()
        return order.filter { team(it) == r.winner }.minBy { seat -> s.hands[seat].sumOf { it.pips } }
    }

    fun actor(s: DominoState): Int = if (!s.started || s.handOver || s.finished) -1 else s.turn

    /** The ends [tile] can go on now; an empty line takes it on [End.RIGHT] (when it may start). */
    fun endsFor(s: DominoState, tile: Tile): List<End> {
        val l = s.leftEnd
        val r = s.rightEnd
        if (l == null || r == null) return if (s.opening == null || tile == s.opening) listOf(End.RIGHT) else emptyList()
        val out = ArrayList<End>(2)
        if (tile.has(l)) out += End.LEFT
        // Both ends showing the same number are the same choice.
        if (tile.has(r) && !(l == r && out.isNotEmpty())) out += End.RIGHT
        return out
    }

    fun playable(s: DominoState, tile: Tile) = endsFor(s, tile).isNotEmpty()

    /** Every move of the seat in turn, in hand order, left end before right. */
    fun moves(s: DominoState): List<DominoMove> {
        val seat = actor(s)
        if (seat < 0) return emptyList()
        return s.hands[seat].flatMap { t -> endsFor(s, t).map { DominoMove(seat, t, it) } }
    }

    fun canPlay(s: DominoState): Boolean = moves(s).isNotEmpty()

    /** True when the seat in turn has nothing to play and may buy from the stock. */
    fun mustDraw(s: DominoState): Boolean = actor(s) >= 0 && !canPlay(s) && s.stock.isNotEmpty()

    /** True when the seat in turn has nothing to play and nothing to buy. */
    fun mustPass(s: DominoState): Boolean = actor(s) >= 0 && !canPlay(s) && s.stock.isEmpty()

    private fun endBits(s: DominoState): Int {
        var bits = 0
        s.leftEnd?.let { bits = bits or (1 shl it) }
        s.rightEnd?.let { bits = bits or (1 shl it) }
        return bits
    }

    /** The seat in turn plays [tile] on [end]; null when that is not allowed. */
    fun play(s: DominoState, tile: Tile, end: End): DominoState? {
        val seat = actor(s)
        if (seat < 0 || tile !in s.hands[seat] || end !in endsFor(s, tile)) return null
        val hands = s.hands.toMutableList().also { it[seat] = it[seat] - tile }
        val line: List<Placed>
        var leftCount = s.leftCount
        when {
            s.line.isEmpty() -> line = listOf(Placed(tile.a, tile.b))
            end == End.LEFT -> {
                val v = s.leftEnd!!
                line = listOf(Placed(tile.other(v), v)) + s.line
                leftCount++
            }
            else -> {
                val v = s.rightEnd!!
                line = s.line + Placed(v, tile.other(v))
            }
        }
        val next = s.copy(
            hands = hands, line = line, leftCount = leftCount, opening = null, passes = 0,
            last = DominoEvent(seat, tile), turn = (seat + 1) % s.seats,
        )
        return if (hands[seat].isEmpty()) endHand(next, seat) else next
    }

    /** The seat in turn, with nothing to play, buys one tile from the stock. */
    fun draw(s: DominoState): DominoState? {
        if (!mustDraw(s)) return null
        val seat = s.turn
        val hands = s.hands.toMutableList().also { it[seat] = it[seat] + s.stock.first() }
        val drew = s.last?.takeIf { it.seat == seat && it.drew > 0 }?.drew ?: 0
        return s.copy(
            hands = hands, stock = s.stock.drop(1),
            lacks = s.lacks.toMutableList().also { it[seat] = 0 },
            last = DominoEvent(seat, drew = drew + 1),
        )
    }

    /** The seat in turn, with nothing to play and nothing to buy, passes. */
    fun pass(s: DominoState): DominoState? {
        if (!mustPass(s)) return null
        val seat = s.turn
        val next = s.copy(
            passes = s.passes + 1, turn = (seat + 1) % s.seats,
            lacks = s.lacks.toMutableList().also { it[seat] = it[seat] or endBits(s) },
            last = DominoEvent(seat, passed = true),
        )
        return if (next.passes >= s.seats) endHand(next, -1) else next
    }

    fun pips(s: DominoState, team: Int): Int = s.hands.indices.filter { team(it) == team }.sumOf { seat -> s.hands[seat].sumOf { it.pips } }

    private fun endHand(s: DominoState, outSeat: Int): DominoState {
        val pips = listOf(pips(s, 0), pips(s, 1))
        val winner = when {
            outSeat >= 0 -> team(outSeat)
            pips[0] < pips[1] -> 0
            pips[1] < pips[0] -> 1
            else -> -1
        }
        val points = List(2) { if (it == winner) pips[1 - it] else 0 }
        val scores = s.scores.mapIndexed { i, v -> v + points[i] }
        return s.copy(
            result = DominoResult(outSeat, winner, pips, points), scores = scores,
            finished = scores.any { it >= TARGET } && scores[0] != scores[1],
        )
    }
}
