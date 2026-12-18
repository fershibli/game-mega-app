package io.github.fershibli.megagames.games.bottles

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameVariant
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Bottles of colored liquids that never mix: pour them from bottle to bottle until each bottle
 * holds a single color.
 *
 * Each bottle is listed from the bottom up; a number is a color (an index into the palette's
 * piece colors) and stands for one "dose" of liquid. A bottle holds at most [capacity] doses.
 * [history] keeps each pour as a small number (see [Bottles.encode]) so Undo can pour it back.
 * [size] is how big the bottles are ([Bottles.SMALL], [Bottles.MEDIUM] or [Bottles.LARGE]): saves
 * from before there were sizes have none and open as small bottles.
 */
@Serializable
data class BottlesState(
    val capacity: Int,
    val start: List<List<Int>>,
    val bottles: List<List<Int>> = start,
    val moves: Int = 0,
    val hints: Int = 0,
    val history: List<Int> = emptyList(),
    /** The pour a hint suggests (-1: none); [hintFrom] is [Bottles.STUCK] when no way is left. */
    val hintFrom: Int = -1,
    val hintTo: Int = -1,
    val size: Int = Bottles.SMALL,
) {
    val solved: Boolean get() = Bottles.isSolved(bottles, capacity)
}

/** One pour: [amount] doses of [color] from bottle [from] to bottle [to]. */
data class Pour(val from: Int, val to: Int, val color: Int, val amount: Int)

/** How a level is made: how many colors, how many doses each bottle holds, how many start empty. */
data class BottlesLevel(val colors: Int, val capacity: Int, val empty: Int) {
    val bottles: Int get() = colors + empty
}

object Bottles {
    /** [BottlesState.hintFrom] when no pour leads to the end any more: only Undo or Restart help. */
    const val STUCK = -2

    /** The colors there are to choose from (the palette's piece colors). */
    const val COLORS = 9

    /** Sizes of bottle, kept in [BottlesState.size]. */
    const val SMALL = 0
    const val MEDIUM = 1
    const val LARGE = 2

    /** Variant keys (persisted with the save: never change them). Small first: old saves open as small. */
    val VARIANTS = listOf(
        GameVariant("small", R.string.bottles_variant_small, R.string.bottles_variant_small_desc),
        GameVariant("medium", R.string.bottles_variant_medium, R.string.bottles_variant_medium_desc),
        GameVariant("large", R.string.bottles_variant_large, R.string.bottles_variant_large_desc),
    )

    /** The size of bottle a variant key stands for (small for anything else). */
    fun sizeOf(variant: String?): Int = VARIANTS.indexOfFirst { it.key == variant }.coerceAtLeast(SMALL)

    /**
     * How a level is made for each size: small bottles hold 4 or 5 doses, medium ones 6 or 7, and the
     * tall tubes 8 to 12, with fewer colors so the shelf still fits on a phone.
     */
    fun level(d: Difficulty, size: Int = SMALL): BottlesLevel = when (size) {
        MEDIUM -> when (d) {
            Difficulty.EASY -> BottlesLevel(colors = 4, capacity = 6, empty = 2)
            Difficulty.MEDIUM -> BottlesLevel(colors = 6, capacity = 6, empty = 2)
            Difficulty.HARD, Difficulty.VERY_HARD -> BottlesLevel(colors = 7, capacity = 7, empty = 2)
        }
        LARGE -> when (d) {
            Difficulty.EASY -> BottlesLevel(colors = 4, capacity = 8, empty = 2)
            Difficulty.MEDIUM -> BottlesLevel(colors = 5, capacity = 10, empty = 2)
            Difficulty.HARD, Difficulty.VERY_HARD -> BottlesLevel(colors = 6, capacity = 12, empty = 2)
        }
        else -> when (d) {
            Difficulty.EASY -> BottlesLevel(colors = 4, capacity = 4, empty = 2)
            Difficulty.MEDIUM -> BottlesLevel(colors = 6, capacity = 4, empty = 2)
            Difficulty.HARD, Difficulty.VERY_HARD -> BottlesLevel(colors = 8, capacity = 5, empty = 2)
        }
    }

    /** True when every bottle is empty or full of one color. */
    fun isSolved(bottles: List<List<Int>>, capacity: Int): Boolean = bottles.all { it.isEmpty() || isComplete(it, capacity) }

    /** A bottle full of a single color: it is done and gets a cork. */
    fun isComplete(bottle: List<Int>, capacity: Int): Boolean = bottle.size == capacity && bottle.all { it == bottle[0] }

    /** How many doses of the top color lie together at the top of [bottle]. */
    fun topRun(bottle: List<Int>): Int {
        if (bottle.isEmpty()) return 0
        val top = bottle.last()
        var n = 0
        for (i in bottle.indices.reversed()) if (bottle[i] == top) n++ else break
        return n
    }

    /**
     * The pour from [from] into [to], or null when it is not allowed: the liquid on top goes into
     * an empty bottle or onto the same color, as much as fits.
     */
    fun pourOf(bottles: List<List<Int>>, capacity: Int, from: Int, to: Int): Pour? {
        if (from == to || from !in bottles.indices || to !in bottles.indices) return null
        val a = bottles[from]
        val b = bottles[to]
        if (a.isEmpty() || b.size >= capacity) return null
        if (b.isNotEmpty() && b.last() != a.last()) return null
        return Pour(from, to, a.last(), minOf(topRun(a), capacity - b.size))
    }

    private fun apply(bottles: List<List<Int>>, p: Pour): List<List<Int>> = bottles.mapIndexed { i, b ->
        when (i) {
            p.from -> b.subList(0, b.size - p.amount)
            p.to -> b + List(p.amount) { p.color }
            else -> b
        }
    }

    /** A pour as one number for [BottlesState.history]: bottles below 64, amounts below 16. */
    fun encode(p: Pour): Int = (p.from shl 10) or (p.to shl 4) or p.amount

    fun decode(code: Int, bottles: List<List<Int>>): Pour {
        val from = code shr 10
        val to = (code shr 4) and 63
        val amount = code and 15
        return Pour(from, to, bottles[to].last(), amount)
    }

    /** Pours [from] into [to] when it is allowed. Counts one move. */
    fun pour(s: BottlesState, from: Int, to: Int): BottlesState {
        if (s.solved) return s
        val p = pourOf(s.bottles, s.capacity, from, to) ?: return s
        return s.copy(bottles = apply(s.bottles, p), moves = s.moves + 1, history = s.history + encode(p), hintFrom = -1, hintTo = -1)
    }

    /** Pours the last pour back where it came from. */
    fun undo(s: BottlesState): BottlesState {
        val code = s.history.lastOrNull() ?: return s
        val p = decode(code, s.bottles)
        val back = Pour(p.to, p.from, p.color, p.amount)
        return s.copy(bottles = apply(s.bottles, back), moves = (s.moves - 1).coerceAtLeast(0), history = s.history.dropLast(1), hintFrom = -1, hintTo = -1)
    }

    fun restart(s: BottlesState): BottlesState = s.copy(bottles = s.start, moves = 0, history = emptyList(), hintFrom = -1, hintTo = -1)

    /** Marks the first pour of a way to the end, or [STUCK] when there is none from here. */
    fun hint(s: BottlesState): BottlesState {
        if (s.solved) return s
        val next = solve(s.bottles, s.capacity)?.firstOrNull()
        return if (next == null) s.copy(hintFrom = STUCK, hintTo = -1, hints = s.hints + 1)
        else s.copy(hintFrom = next.from, hintTo = next.to, hints = s.hints + 1)
    }

    /** True when not a single pour is allowed. */
    fun noPourLeft(s: BottlesState): Boolean =
        s.bottles.indices.none { a -> s.bottles.indices.any { b -> pourOf(s.bottles, s.capacity, a, b) != null } }

    /**
     * The pours worth trying from [bottles], the most promising first: onto the same color before
     * into an empty bottle, and never a pour that only moves a finished or single-colored bottle
     * into an empty one. Of several empty bottles only the first is tried: they are all alike.
     */
    fun usefulPours(bottles: List<List<Int>>, capacity: Int): List<Pour> {
        val onColor = ArrayList<Pour>()
        val intoEmpty = ArrayList<Pour>()
        val firstEmpty = bottles.indexOfFirst { it.isEmpty() }
        for (a in bottles.indices) {
            val from = bottles[a]
            if (from.isEmpty() || isComplete(from, capacity)) continue
            val single = topRun(from) == from.size
            for (b in bottles.indices) {
                val p = pourOf(bottles, capacity, a, b) ?: continue
                if (bottles[b].isEmpty()) {
                    if (b == firstEmpty && !single) intoEmpty += p
                } else {
                    onColor += p
                }
            }
        }
        onColor.sortByDescending { (if (it.amount == topRun(bottles[it.from])) 10 else 0) + bottles[it.to].size }
        return onColor + intoEmpty
    }

    /** The same arrangement whatever the order of the bottles, for remembering what was seen. */
    private fun key(bottles: List<List<Int>>): String {
        val parts = Array(bottles.size) { i -> String(CharArray(bottles[i].size) { k -> 'a' + bottles[i][k] }) }
        parts.sort()
        return parts.joinToString("|")
    }

    /**
     * A list of pours from [bottles] to the end (empty when already done), or null when there is
     * none, or when more than [limit] arrangements had to be looked at to tell. It is a way out,
     * not always the shortest.
     */
    fun solve(bottles: List<List<Int>>, capacity: Int, limit: Int = 200_000): List<Pour>? {
        if (isSolved(bottles, capacity)) return emptyList()
        val seen = HashSet<String>()
        val path = ArrayList<Pour>()
        var budget = limit
        fun dfs(cur: List<List<Int>>): Boolean {
            if (isSolved(cur, capacity)) return true
            if (budget-- <= 0) return false
            for (p in usefulPours(cur, capacity)) {
                val next = apply(cur, p)
                if (!seen.add(key(next))) continue
                path += p
                if (dfs(next)) return true
                path.removeAt(path.size - 1)
                if (budget <= 0) return false
            }
            return false
        }
        seen += key(bottles)
        return if (dfs(bottles)) path.toList() else null
    }

    /**
     * A new set of bottles for [d]: the doses of each color are shuffled into the full bottles and
     * the empty ones stand at the end. A set is kept only when it can be solved, no bottle starts
     * finished and few doses already sit on their own color.
     */
    fun newGame(d: Difficulty, random: Random, size: Int = SMALL): BottlesState {
        val lv = level(d, size)
        while (true) {
            val palette = (0 until COLORS).shuffled(random).take(lv.colors)
            val doses = palette.flatMap { c -> List(lv.capacity) { c } }.shuffled(random)
            val bottles = doses.chunked(lv.capacity) + List(lv.empty) { emptyList() }
            if (!fair(bottles, lv.capacity)) continue
            if (solve(bottles, lv.capacity) == null) continue
            return BottlesState(lv.capacity, bottles, size = size)
        }
    }

    /**
     * No bottle starts finished and at most a few doses sit right on top of their own color: half
     * the number of bottles, or one in eight doses in tall bottles, where more of them meet by chance.
     */
    fun fair(bottles: List<List<Int>>, capacity: Int): Boolean {
        var together = 0
        var doses = 0
        for (b in bottles) {
            doses += b.size
            if (b.isEmpty()) continue
            if (topRun(b) == b.size && b.size >= capacity - 1) return false
            for (i in 1 until b.size) if (b[i] == b[i - 1]) together++
        }
        return together <= maxOf(bottles.size / 2, doses / 8)
    }
}
