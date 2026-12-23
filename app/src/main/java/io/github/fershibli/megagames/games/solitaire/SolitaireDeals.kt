package io.github.fershibli.megagames.games.solitaire

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameVariant
import io.github.fershibli.megagames.core.RatedDeals
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Decks
import kotlin.random.Random

/**
 * How cards are turned from the stock: the style of play, chosen before the level. The level
 * then says how winnable the deal is (see [SolitaireDeals]). The keys are saved, never change them.
 */
object SolitaireStyles {
    val VARIANTS = listOf(
        GameVariant("draw1", R.string.solitaire_variant_draw1, R.string.solitaire_variant_draw1_desc),
        GameVariant("draw3", R.string.solitaire_variant_draw3, R.string.solitaire_variant_draw3_desc),
    )

    fun drawCountOf(variantKey: String?): Int = if (variantKey == "draw3") 3 else 1
}

/**
 * Solitaire deals picked by how winnable they are, so the level means what it says. Each deal is
 * played out [playouts] times by [SolitaireSim], and the share of playouts that win is its measure:
 * - Easy: at least 60% win; making the moves in sight leads to the end.
 * - Medium: 20% to 60% win; some choices matter.
 * - Hard: at least one wins, but fewer than 20%.
 * So every level is a deal that a playout actually won: it is never impossible.
 */
class SolitaireDeals(private val drawCount: Int, private val playouts: Int = PLAYOUTS) : RatedDeals<SolitaireState> {
    override fun deal(random: Random): SolitaireState = SolitaireState.deal(Decks.standard(random), drawCount)

    override fun winnability(deal: SolitaireState, random: Random): Double {
        val sim = SolitaireSim(deal)
        var wins = 0
        for (i in 0 until playouts) {
            if (sim.play(random)) wins++
            // Most deals are clearly hopeless after a few tries: stop early.
            if (i == EARLY_CHECK - 1 && wins == 0) return 0.0
        }
        return wins.toDouble() / playouts
    }

    override fun band(difficulty: Difficulty): ClosedFloatingPointRange<Double> {
        val step = 1.0 / playouts
        return when (difficulty) {
            Difficulty.EASY -> EASY_MIN..1.0
            Difficulty.MEDIUM -> MEDIUM_MIN..(EASY_MIN - step / 2)
            else -> step..(MEDIUM_MIN - step / 2)
        }
    }

    companion object {
        const val PLAYOUTS = 40
        private const val EARLY_CHECK = 20

        /*
         * Share of playouts that must win for each level. Of 1,000 random deals turning one card,
         * 22% were Easy, 23% Medium, 6% Hard and 49% were never won; turning three cards, 5%, 9%,
         * 6% and 80%. Picking an Easy deal turning three cards takes about 20 tries, under a
         * millisecond each on a computer.
         */
        const val EASY_MIN = 0.6
        const val MEDIUM_MIN = 0.2
    }
}

/**
 * A fast, mutable copy of a deal for playing it out many times. A playout plays like a sensible
 * person who does not plan ahead: cards go home when it is safe, any useful move in sight is made
 * (picked at random when there are several: a card home, a run that turns a face-down card or
 * empties a column for a king, the waste card onto a column), and the stock is turned only when
 * there is none. Cards are numbered `suit * 13 + rank - 1`.
 */
internal class SolitaireSim(start: SolitaireState) {
    private val drawCount = start.drawCount
    private val initStock = start.stock.map(::id).toIntArray()
    private val initWaste = start.waste.map(::id).toIntArray()
    private val initFound = IntArray(4).also { f -> start.foundations.forEach { p -> p.lastOrNull()?.let { f[it.suit.ordinal] = it.rank } } }
    private val initCols = start.tableau.map { col -> col.map { id(it.card) }.toIntArray() }
    private val initDown = start.tableau.map { col -> col.count { !it.faceUp } }.toIntArray()

    private val stock = IntArray(52)
    private var stockSize = 0
    private val waste = IntArray(52)
    private var wasteSize = 0
    /** Highest rank home for each suit (0 = none). */
    private val found = IntArray(4)
    private val cols = Array(7) { IntArray(52) }
    private val colSize = IntArray(7)
    private val down = IntArray(7)

    // Candidate moves of the current step: kind and column (or source column and run start).
    private val candKind = IntArray(64)
    private val candA = IntArray(64)
    private val candB = IntArray(64)

    private var trace: MutableList<Int>? = null

    private fun reset() {
        initStock.copyInto(stock); stockSize = initStock.size
        initWaste.copyInto(waste); wasteSize = initWaste.size
        initFound.copyInto(found)
        for (c in 0 until 7) { initCols[c].copyInto(cols[c]); colSize[c] = initCols[c].size; down[c] = initDown[c] }
    }

    /**
     * Plays the deal once from the start; true if it was won. [trace], for tests, receives every
     * step (see [T_DRAW] and the other codes) so the line can be replayed with the real rules.
     */
    fun play(random: Random, trace: MutableList<Int>? = null): Boolean {
        this.trace = trace
        reset()
        var drawsSinceProgress = 0
        var steps = 0
        while (steps++ < MAX_STEPS) {
            if (sendHomeSafely()) drawsSinceProgress = 0
            if (found.all { it == 13 }) return true
            if (stockSize == 0 && wasteSize == 0 && down.all { it == 0 }) return true // the rest plays itself
            val n = collectMoves()
            val canDraw = stockSize > 0 || wasteSize > 0
            // Gave the whole stock a turn without anything new happening: stuck.
            val stuck = drawsSinceProgress > (stockSize + wasteSize) / drawCount + 2
            if (n == 0 && (!canDraw || stuck)) return false
            if (n == 0) {
                draw()
                drawsSinceProgress++
            } else {
                doMove(random.nextInt(n))
                drawsSinceProgress = 0
            }
        }
        return false
    }

    /** Sends home every card that can never be needed again in the tableau. */
    private fun sendHomeSafely(): Boolean {
        var any = false
        var again = true
        while (again) {
            again = false
            for (c in 0 until 7) {
                if (colSize[c] == 0) continue
                val card = cols[c][colSize[c] - 1]
                if (canGoHome(card) && isSafe(card)) { trace?.add(T_COL_HOME + c); home(card); popColumn(c, 1); again = true; any = true }
            }
            if (wasteSize > 0) {
                val card = waste[wasteSize - 1]
                if (canGoHome(card) && isSafe(card)) { trace?.add(T_WASTE_HOME); home(card); wasteSize--; again = true; any = true }
            }
        }
        return any
    }

    /** A card is safe to send home when both foundations of the other colour already hold the card below it. */
    private fun isSafe(card: Int): Boolean {
        val rank = card % 13 + 1
        if (rank <= 2) return true
        val red = isRed(card)
        for (s in 0 until 4) if (isRed(s * 13) != red && found[s] < rank - 1) return false
        return true
    }

    private fun canGoHome(card: Int) = found[card / 13] == card % 13

    private fun home(card: Int) { found[card / 13]++ }

    private fun popColumn(c: Int, n: Int) {
        colSize[c] -= n
        if (down[c] > colSize[c] - 1 && down[c] > 0) down[c] = maxOf(colSize[c] - 1, 0)
        if (colSize[c] == 0) down[c] = 0
    }

    /** True if [card] can go on top of column [c]. */
    private fun fits(card: Int, c: Int): Boolean {
        if (colSize[c] == 0) return card % 13 == 12
        val top = cols[c][colSize[c] - 1]
        return isRed(top) != isRed(card) && top % 13 == card % 13 + 1
    }

    private fun collectMoves(): Int {
        var n = 0
        fun add(kind: Int, a: Int, b: Int) { candKind[n] = kind; candA[n] = a; candB[n] = b; n++ }
        // Cards home that are not "safe" yet: still a sensible move.
        for (c in 0 until 7) if (colSize[c] > 0 && canGoHome(cols[c][colSize[c] - 1])) add(K_COL_HOME, c, 0)
        if (wasteSize > 0 && canGoHome(waste[wasteSize - 1])) add(K_WASTE_HOME, 0, 0)
        // A column's face-up run onto another column, when it turns a card or empties the column for a king.
        for (c in 0 until 7) {
            if (colSize[c] == 0) continue
            val first = down[c]
            val turnsCard = first > 0
            if (!turnsCard && !kingWaiting(c)) continue
            val card = cols[c][first]
            for (t in 0 until 7) if (t != c && fits(card, t) && !(colSize[t] == 0 && !turnsCard)) add(K_RUN, c, t)
        }
        // The waste card onto a column.
        if (wasteSize > 0) {
            val card = waste[wasteSize - 1]
            for (t in 0 until 7) if (fits(card, t)) add(K_WASTE_COL, t, 0)
        }
        return n
    }

    /** True if emptying column [except] would let a king from elsewhere use it. */
    private fun kingWaiting(except: Int): Boolean {
        if (wasteSize > 0 && waste[wasteSize - 1] % 13 == 12) return true
        for (c in 0 until 7) if (c != except && down[c] > 0 && cols[c][down[c]] % 13 == 12) return true
        return false
    }

    private fun doMove(i: Int) {
        trace?.add(when (candKind[i]) {
            K_COL_HOME -> T_COL_HOME + candA[i]
            K_WASTE_HOME -> T_WASTE_HOME
            K_RUN -> T_RUN + candA[i] * 10 + candB[i]
            else -> T_WASTE_COL + candA[i]
        })
        when (candKind[i]) {
            K_COL_HOME -> { val c = candA[i]; home(cols[c][colSize[c] - 1]); popColumn(c, 1) }
            K_WASTE_HOME -> { home(waste[wasteSize - 1]); wasteSize-- }
            K_RUN -> {
                val c = candA[i]; val t = candB[i]
                val from = down[c]
                val count = colSize[c] - from
                cols[c].copyInto(cols[t], colSize[t], from, colSize[c])
                colSize[t] += count
                popColumn(c, count)
            }
            K_WASTE_COL -> { val t = candA[i]; cols[t][colSize[t]++] = waste[--wasteSize] }
        }
    }

    private fun draw() {
        trace?.add(T_DRAW)
        if (stockSize == 0) {
            for (k in 0 until wasteSize) stock[k] = waste[wasteSize - 1 - k]
            stockSize = wasteSize
            wasteSize = 0
            return
        }
        repeat(minOf(drawCount, stockSize)) { waste[wasteSize++] = stock[--stockSize] }
    }

    companion object {
        /** Trace codes: a tap on the stock; a column's card home (+ column); the waste card home. */
        const val T_DRAW = 0
        const val T_COL_HOME = 100
        const val T_WASTE_HOME = 200
        /** A column's face-up run onto another column (+ from * 10 + to); the waste card onto a column (+ column). */
        const val T_RUN = 300
        const val T_WASTE_COL = 400

        private const val MAX_STEPS = 600
        private const val K_COL_HOME = 0
        private const val K_WASTE_HOME = 1
        private const val K_RUN = 2
        private const val K_WASTE_COL = 3

        private fun id(card: Card): Int = card.suit.ordinal * 13 + card.rank - 1
        // Suit order: SPADES, HEARTS, DIAMONDS, CLUBS.
        private fun isRed(card: Int): Boolean { val s = card / 13; return s == 1 || s == 2 }
    }
}
