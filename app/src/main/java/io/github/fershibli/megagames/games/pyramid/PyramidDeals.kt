package io.github.fershibli.megagames.games.pyramid

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.RatedDeals
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Decks
import kotlin.random.Random

/**
 * Pyramid deals picked by how winnable they are with the level's own passes through the stock
 * (see [Pyramid.passesFor]). Each deal is played out [playouts] times by [PyramidSim] with those
 * rules, and the share of playouts that clear the pyramid is its measure:
 * - Easy (unlimited passes): at least [EASY_MIN] win.
 * - Medium (three passes): [MEDIUM_MIN] to [EASY_MIN] win.
 * - Hard (one pass): at least one wins. One pass is already the challenge: of 1,000 random deals,
 *   only 1.5% were ever cleared that way, though 69% could be cleared with unlimited passes, which
 *   was all that was checked before. So Hard was almost always impossible.
 * So every deal is one a playout actually cleared with the passes the level allows.
 */
class PyramidDeals(private val difficulty: Difficulty, private val playouts: Int = PLAYOUTS) : RatedDeals<PyramidState> {
    override fun deal(random: Random): PyramidState = Pyramid.dealFrom(Decks.standard(random), Pyramid.passesFor(difficulty))

    override fun winnability(deal: PyramidState, random: Random): Double {
        val sim = PyramidSim(deal)
        var wins = 0
        for (i in 0 until playouts) {
            if (sim.play(random)) wins++
            if (i == EARLY_CHECK - 1 && wins == 0) return 0.0
        }
        return wins.toDouble() / playouts
    }

    override fun band(difficulty: Difficulty): ClosedFloatingPointRange<Double> {
        val step = 1.0 / playouts
        return when (difficulty) {
            Difficulty.EASY -> EASY_MIN..1.0
            Difficulty.MEDIUM -> MEDIUM_MIN..(EASY_MIN - step / 2)
            else -> step..1.0
        }
    }

    companion object {
        const val PLAYOUTS = 40
        private const val EARLY_CHECK = 20
        /** Hard needs about 60 to 100 tries (a fraction of a millisecond each); keep a wide margin. */
        const val MAX_TRIES = 2000
        const val EASY_MIN = 0.6
        const val MEDIUM_MIN = 0.2
    }
}

/**
 * A fast, mutable copy of a deal for playing it out many times with its own passes through the
 * stock. A playout plays like a sensible person who does not plan ahead: a King goes as soon as it
 * is free, any pair in sight is taken (picked at random when there are several), and the stock is
 * turned only when there is none. Cards are kept by rank only.
 */
internal class PyramidSim(start: PyramidState) {
    private val ranks = IntArray(Pyramid.SIZE) { start.pyramid[it]?.rank ?: 0 }
    private val initMask = (0 until Pyramid.SIZE).fold(0) { m, i -> if (start.pyramid[i] == null) m or (1 shl i) else m }
    private val initStock = start.stock.map(Card::rank).toIntArray()
    private val initWaste = start.waste.map(Card::rank).toIntArray()
    private val initPasses = start.passesLeft

    private var mask = 0
    private val stock = IntArray(52)
    private var stockSize = 0
    private val waste = IntArray(52)
    private var wasteSize = 0
    private var passes = 0

    private val open = IntArray(Pyramid.SIZE)
    private val moveA = IntArray(400)
    private val moveB = IntArray(400)

    private var trace: MutableList<Int>? = null

    /**
     * Plays the deal once from the start; true if the pyramid was cleared. [trace], for tests,
     * receives every step as codes: [T_DRAW], a pyramid card alone (a King, [T_ONE] + index), two
     * pyramid cards ([T_TWO] + a * 100 + b), the waste King ([T_WASTE]), or a pyramid card with
     * the waste card ([T_WITH_WASTE] + index).
     */
    fun play(random: Random, trace: MutableList<Int>? = null): Boolean {
        this.trace = trace
        mask = initMask
        initStock.copyInto(stock); stockSize = initStock.size
        initWaste.copyInto(waste); wasteSize = initWaste.size
        passes = initPasses
        var drawsSinceProgress = 0
        var steps = 0
        while (steps++ < MAX_STEPS) {
            if (mask == FULL) return true
            val nOpen = collectOpen()
            // A free King always goes at once.
            var king = -1
            for (k in 0 until nOpen) if (ranks[open[k]] == 13) { king = open[k]; break }
            if (king >= 0) { take(T_ONE + king); mask = mask or (1 shl king); drawsSinceProgress = 0; continue }
            if (wasteSize > 0 && waste[wasteSize - 1] == 13) { take(T_WASTE); wasteSize--; drawsSinceProgress = 0; continue }
            var n = 0
            for (x in 0 until nOpen) {
                val a = open[x]
                for (y in x + 1 until nOpen) if (ranks[a] + ranks[open[y]] == 13) { moveA[n] = a; moveB[n] = open[y]; n++ }
                if (wasteSize > 0 && ranks[a] + waste[wasteSize - 1] == 13) { moveA[n] = a; moveB[n] = -1; n++ }
            }
            if (n > 0) {
                val i = random.nextInt(n)
                val a = moveA[i]
                val b = moveB[i]
                if (b >= 0) { take(T_TWO + a * 100 + b); mask = mask or (1 shl a) or (1 shl b) }
                else { take(T_WITH_WASTE + a); mask = mask or (1 shl a); wasteSize-- }
                drawsSinceProgress = 0
                continue
            }
            // Nothing to take: turn the stock, unless it has gone all the way round with nothing new.
            if (drawsSinceProgress > stockSize + wasteSize + 1) return false
            if (stockSize > 0) {
                take(T_DRAW); waste[wasteSize++] = stock[--stockSize]
            } else if (wasteSize > 0 && passes != 0) {
                take(T_DRAW)
                for (k in 0 until wasteSize) stock[k] = waste[wasteSize - 1 - k]
                stockSize = wasteSize
                wasteSize = 0
                if (passes > 0) passes--
            } else {
                return false
            }
            drawsSinceProgress++
        }
        return false
    }

    private fun take(code: Int) { trace?.add(code) }

    private fun collectOpen(): Int {
        var n = 0
        for (i in 0 until Pyramid.SIZE) {
            if (mask and (1 shl i) != 0) continue
            val by = Pyramid.coveredBy[i]
            if (by == null || (mask and (1 shl by[0]) != 0 && mask and (1 shl by[1]) != 0)) open[n++] = i
        }
        return n
    }

    companion object {
        const val T_DRAW = 0
        const val T_WASTE = 1
        const val T_ONE = 100
        const val T_WITH_WASTE = 200
        const val T_TWO = 10_000
        private const val MAX_STEPS = 2000
        private const val FULL = (1 shl Pyramid.SIZE) - 1
    }
}
