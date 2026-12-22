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
 * from before there were sizes have none and open as small bottles. [undos] counts the pours taken
 * back since the shelf started, for the levels that allow only a few (see [Bottles.undoLimit]):
 * saves from before the limit have none and start counting from 0.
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
    val undos: Int = 0,
    /** About the fewest pours this shelf takes, worked out when it is made (0: not known yet). */
    val par: Int = 0,
    /** The fewest pours this shelf was solved in when that beat [par] (0: none yet). */
    val record: Int = 0,
    /**
     * The pours, from here to the end, that Hint follows ([encode]d): made by the first Hint and
     * kept while the player pours along it, so each Hint is the next step of one real way out.
     */
    val plan: List<Int> = emptyList(),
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

    /** How many arrangements [solve] may look at by default, for a hint, and for a second way. */
    private const val SOLVE_LIMIT = 200_000
    private const val HINT_SOLVE_LIMIT = 1_000_000
    private const val SECOND_WAY_LIMIT = 100_000

    /** No way out is longer than this many pours. */
    private const val MAX_PATH = 400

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
     * tall tubes 8 to 12, with fewer colors so the shelf still fits on a phone. Even Easy has five
     * colors: with four, any pour order works and there is nothing to think about.
     */
    fun level(d: Difficulty, size: Int = SMALL): BottlesLevel = when (size) {
        MEDIUM -> when (d) {
            Difficulty.EASY -> BottlesLevel(colors = 5, capacity = 6, empty = 2)
            Difficulty.MEDIUM -> BottlesLevel(colors = 6, capacity = 6, empty = 2)
            Difficulty.HARD, Difficulty.VERY_HARD -> BottlesLevel(colors = 7, capacity = 7, empty = 2)
        }
        LARGE -> when (d) {
            Difficulty.EASY -> BottlesLevel(colors = 5, capacity = 8, empty = 2)
            Difficulty.MEDIUM -> BottlesLevel(colors = 6, capacity = 10, empty = 2)
            Difficulty.HARD, Difficulty.VERY_HARD -> BottlesLevel(colors = 6, capacity = 12, empty = 2)
        }
        else -> when (d) {
            Difficulty.EASY -> BottlesLevel(colors = 5, capacity = 4, empty = 2)
            Difficulty.MEDIUM -> BottlesLevel(colors = 7, capacity = 4, empty = 2)
            Difficulty.HARD, Difficulty.VERY_HARD -> BottlesLevel(colors = 8, capacity = 5, empty = 2)
        }
    }

    /** How many tries of a player who pours without thinking ahead [thoughtlessWins] makes. */
    const val TRIES = 16

    /**
     * How many of the [TRIES] a thoughtless player may win for a shelf to suit [d]. Easy: most
     * obvious pours work, but some lead to a dead end, so a little care pays. Medium: most of them
     * get stuck, so the player looks two or three pours ahead. Hard: pouring without a plan almost
     * never works, so the player has to plan which color to free first and keep an empty bottle.
     */
    fun thoughtlessWinsFor(d: Difficulty): IntRange = when (d) {
        Difficulty.EASY -> 7..12
        Difficulty.MEDIUM -> 2..6
        Difficulty.HARD, Difficulty.VERY_HARD -> 0..1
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

    /**
     * Pours [from] into [to] when it is allowed. Counts one move. Solving the shelf in fewer pours
     * than [BottlesState.par] (and than any record before) keeps that count as the record.
     */
    fun pour(s: BottlesState, from: Int, to: Int): BottlesState {
        if (s.solved) return s
        val p = pourOf(s.bottles, s.capacity, from, to) ?: return s
        // Pouring the planned step moves along the plan; any other pour leaves it.
        val plan = if (s.plan.firstOrNull() == encode(p)) s.plan.drop(1) else emptyList()
        val next = s.copy(bottles = apply(s.bottles, p), moves = s.moves + 1, history = s.history + encode(p), hintFrom = -1, hintTo = -1, plan = plan)
        return if (next.solved && beatsPar(next)) next.copy(record = next.moves) else next
    }

    /** True when the shelf, just solved, took fewer pours than its par and than its record. */
    fun beatsPar(s: BottlesState): Boolean =
        s.par > 0 && s.moves < s.par && (s.record == 0 || s.moves < s.record)

    /** How many runs of one color the bottles hold: every run past one per color must still move. */
    private fun runs(bottles: List<List<Int>>): Int {
        var n = 0
        for (b in bottles) for (i in b.indices) if (i == 0 || b[i] != b[i - 1]) n++
        return n
    }

    /**
     * A short way out of [bottles]: a search that keeps, after each pour, the [width] arrangements
     * with the fewest runs of color left and stops at the first that is done, or the way [solve]
     * finds when that one is shorter or the search finds none. Empty when already done, null when
     * there is no way out.
     */
    fun bestPath(bottles: List<List<Int>>, capacity: Int, width: Int = 120, limit: Int = SOLVE_LIMIT): List<Pour>? {
        if (isSolved(bottles, capacity)) return emptyList()
        val known = solve(bottles, capacity, limit)
        val seen = HashSet<String>()
        seen += key(bottles)
        var layer = listOf(Step(bottles, null, null))
        for (depth in 1 until (known?.size ?: MAX_PATH)) {
            val next = ArrayList<Step>()
            for (cur in layer) {
                for (p in usefulPours(cur.bottles, capacity)) {
                    val child = Step(apply(cur.bottles, p), p, cur)
                    if (isSolved(child.bottles, capacity)) return child.path()
                    if (seen.add(key(child.bottles))) next += child
                }
            }
            if (next.isEmpty()) break
            layer = if (next.size <= width) next else next.sortedBy { runs(it.bottles) }.subList(0, width)
        }
        return known
    }

    /** One arrangement of the search in [bestPath], with the pour that led to it. */
    private class Step(val bottles: List<List<Int>>, val pour: Pour?, val before: Step?) {
        fun path(): List<Pour> {
            val out = ArrayList<Pour>()
            var s: Step? = this
            while (s?.pour != null) { out += s.pour!!; s = s.before }
            return out.asReversed()
        }
    }

    /**
     * About the fewest pours that solve [bottles], from [bestPath]. It is an estimate, not a
     * proof: a sharp player may need fewer, which is a record. 0 when there is no way out.
     */
    fun estimateMoves(bottles: List<List<Int>>, capacity: Int, width: Int = 120): Int =
        bestPath(bottles, capacity, width)?.size ?: 0

    /**
     * True when [bottles] can be solved in at least two different ways: ways that start with
     * different pours. Every shelf the game makes passes this.
     */
    fun hasTwoWays(bottles: List<List<Int>>, capacity: Int): Boolean {
        val first = solve(bottles, capacity)?.firstOrNull() ?: return false
        return usefulPours(bottles, capacity).any { p ->
            (p.from != first.from || p.to != first.to) && solve(apply(bottles, p), capacity, SECOND_WAY_LIMIT) != null
        }
    }

    /**
     * How many pours a level lets the player take back on one shelf: as many as they like on Easy,
     * 3 on Medium and 2 on Hard, so the harder levels ask to think before pouring. `null`: no limit.
     */
    fun undoLimit(d: Difficulty): Int? = when (d) {
        Difficulty.EASY -> null
        Difficulty.MEDIUM -> 3
        Difficulty.HARD, Difficulty.VERY_HARD -> 2
    }

    /** How many more pours can be taken back on [d]; `null`: as many as there are. */
    fun undosLeft(s: BottlesState, d: Difficulty): Int? = undoLimit(d)?.let { (it - s.undos).coerceAtLeast(0) }

    /** True when the last pour can be taken back: there is one, and [d] still allows it. */
    fun canUndo(s: BottlesState, d: Difficulty): Boolean = s.history.isNotEmpty() && undosLeft(s, d) != 0

    /** Pours the last pour back where it came from (counted in [BottlesState.undos]). */
    fun undo(s: BottlesState): BottlesState {
        val code = s.history.lastOrNull() ?: return s
        val p = decode(code, s.bottles)
        val back = Pour(p.to, p.from, p.color, p.amount)
        return s.copy(
            bottles = apply(s.bottles, back), moves = (s.moves - 1).coerceAtLeast(0), history = s.history.dropLast(1),
            hintFrom = -1, hintTo = -1, undos = s.undos + 1, plan = emptyList(),
        )
    }

    /** Puts every layer back where the shelf started: a fresh try, with every Undo back too. */
    fun restart(s: BottlesState): BottlesState = s.copy(bottles = s.start, moves = 0, history = emptyList(), hintFrom = -1, hintTo = -1, undos = 0, plan = emptyList())

    /**
     * True when no pour is worth making any more: none goes onto the same color and none into an
     * empty bottle (moving a single-colored bottle into an empty one changes nothing). Only Undo
     * or starting over help then.
     */
    fun outOfPours(s: BottlesState): Boolean = !s.solved && usefulPours(s.bottles, s.capacity).isEmpty()

    /** Marks the first pour of a way to the end, or [STUCK] when there is none from here. */
    fun hint(s: BottlesState): BottlesState {
        if (s.solved) return s
        // Keep to the plan while it still fits the shelf; otherwise work out a new way from here.
        val planned = s.plan.firstOrNull()?.let { code ->
            val from = code shr 10
            val to = (code shr 4) and 63
            pourOf(s.bottles, s.capacity, from, to)?.takeIf { encode(it) == code }
        }
        val plan = if (planned != null) s.plan
        else bestPath(s.bottles, s.capacity, limit = HINT_SOLVE_LIMIT)?.map(::encode).orEmpty()
        val next = plan.firstOrNull()
        return if (next == null) s.copy(hintFrom = STUCK, hintTo = -1, hints = s.hints + 1, plan = emptyList())
        else s.copy(hintFrom = next shr 10, hintTo = (next shr 4) and 63, hints = s.hints + 1, plan = plan)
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
    fun solve(bottles: List<List<Int>>, capacity: Int, limit: Int = SOLVE_LIMIT): List<Pour>? {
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
     * finished, few doses already sit on their own color, and it asks for the thinking of the level
     * ([thoughtlessWinsFor]). In the rare case that no shuffle fits after [ATTEMPTS], the solvable
     * set closest to the level is used, so a game always starts.
     */
    fun newGame(d: Difficulty, random: Random, size: Int = SMALL): BottlesState {
        val lv = level(d, size)
        val wanted = thoughtlessWinsFor(d)
        var closest: List<List<Int>>? = null
        var closestGap = Int.MAX_VALUE
        repeat(ATTEMPTS) {
            val palette = (0 until COLORS).shuffled(random).take(lv.colors)
            val doses = palette.flatMap { c -> List(lv.capacity) { c } }.shuffled(random)
            val bottles = doses.chunked(lv.capacity) + List(lv.empty) { emptyList() }
            if (!fair(bottles, lv.capacity)) return@repeat
            val wins = thoughtlessWins(bottles, lv.capacity)
            val gap = if (wins in wanted) 0 else if (wins < wanted.first) wanted.first - wins else wins - wanted.last
            if (gap >= closestGap) return@repeat
            if (!hasTwoWays(bottles, lv.capacity)) return@repeat
            if (gap == 0) return BottlesState(lv.capacity, bottles, size = size, par = estimateMoves(bottles, lv.capacity))
            closest = bottles
            closestGap = gap
        }
        val chosen = closest ?: return newGame(d, random, size)
        return BottlesState(lv.capacity, chosen, size = size, par = estimateMoves(chosen, lv.capacity))
    }

    /** How many shuffles [newGame] tries before it settles for the closest one. */
    const val ATTEMPTS = 400

    /**
     * How many of [TRIES] games a player who never thinks ahead wins on [bottles]: each pour is
     * picked at random among the obvious ones (a whole run onto the same color first, then any pour
     * onto the same color, then into an empty bottle), never back to a shelf already seen, until
     * the shelf is sorted or no new pour is left. The tries always use the same seeds, so a shelf
     * always gets the same count.
     */
    fun thoughtlessWins(bottles: List<List<Int>>, capacity: Int, tries: Int = TRIES): Int {
        var wins = 0
        for (t in 0 until tries) if (thoughtlessGame(bottles, capacity, Random(t))) wins++
        return wins
    }

    private fun thoughtlessGame(start: List<List<Int>>, capacity: Int, random: Random): Boolean {
        var cur = start
        val seen = HashSet<String>()
        seen += key(cur)
        val whole = ArrayList<Pour>()
        val onColor = ArrayList<Pour>()
        val other = ArrayList<Pour>()
        repeat(MAX_THOUGHTLESS_POURS) {
            if (isSolved(cur, capacity)) return true
            whole.clear(); onColor.clear(); other.clear()
            for (a in cur.indices) {
                val from = cur[a]
                if (from.isEmpty() || isComplete(from, capacity)) continue
                val single = topRun(from) == from.size
                for (b in cur.indices) {
                    val p = pourOf(cur, capacity, a, b) ?: continue
                    val target = cur[b]
                    if (target.isEmpty() && single) continue
                    if (key(apply(cur, p)) in seen) continue
                    when {
                        target.isEmpty() -> other += p
                        p.amount == topRun(from) -> whole += p
                        else -> onColor += p
                    }
                }
            }
            val pool = whole.ifEmpty { onColor.ifEmpty { other } }
            if (pool.isEmpty()) return false
            cur = apply(cur, pool[random.nextInt(pool.size)])
            seen += key(cur)
        }
        return isSolved(cur, capacity)
    }

    private const val MAX_THOUGHTLESS_POURS = 400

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
