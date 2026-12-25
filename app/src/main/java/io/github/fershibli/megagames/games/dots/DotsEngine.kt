package io.github.fershibli.megagames.games.dots

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameVariant
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.random.Random

/**
 * "Two Dots"-style game. Connect neighbouring dots of one color (up, down, left, right). Closing a
 * loop clears every dot of that color. Cleared dots count toward the level goals; new dots fall
 * from the top. Win by reaching every goal before running out of moves.
 *
 * In [free] play there are no goals and no move limit: every line scores points, and a long line
 * leaves a star ([Dots.BURST]) behind that clears the dots around it when tapped.
 */
@Serializable
data class DotsState(
    val cols: Int,
    val rows: Int,
    val colors: Int,
    /** Color of each cell, row by row ([Dots.BURST] for a star in free play). */
    val grid: List<Int>,
    /** Number of dots to collect per color (0 = no goal for that color). */
    val goals: List<Int>,
    val collected: List<Int>,
    val movesLeft: Int,
    /** Free play: no goals and no move limit, lines score [score] instead. Older saves are goal games. */
    val free: Boolean = false,
    val score: Int = 0,
) {
    val won get() = !free && goals.indices.all { collected[it] >= goals[it] }
    val lost get() = !free && !won && movesLeft <= 0
}

object Dots {
    /** Variant keys (persisted with the save: never change them). */
    const val GOALS = "goals"
    const val FREE = "free"

    /** Goals first: saves from before free play existed have no variant and open as the goal game. */
    val VARIANTS = listOf(
        GameVariant(GOALS, R.string.dots_variant_goals, R.string.dots_variant_goals_desc),
        GameVariant(FREE, R.string.dots_variant_free, R.string.dots_variant_free_desc),
    )

    /** A star left by a long line in free play. Never a color, so it never joins a line. */
    const val BURST = -1

    /** Dots a line needs (a square counts too) to leave a star behind in free play. */
    const val BURST_LINE = 5

    /** A star clears every dot up to this many cells away, diagonals included (a 3 × 3 square). */
    const val BURST_RADIUS = 1

    /** Points for each dot a star clears. */
    const val BURST_POINTS = 2

    fun newGame(d: Difficulty, random: Random, free: Boolean = false): DotsState {
        val (size, colors, moves) = when (d) {
            Difficulty.EASY -> Triple(6, 4, 22)
            Difficulty.MEDIUM -> Triple(7, 5, 20)
            Difficulty.HARD, Difficulty.VERY_HARD -> Triple(8, 5, 18)
        }
        val goalCount = if (d == Difficulty.HARD) 4 else 3
        val target = when (d) {
            Difficulty.EASY -> 15
            Difficulty.MEDIUM -> 22
            Difficulty.HARD, Difficulty.VERY_HARD -> 26
        }
        val goalColors = if (free) emptySet() else (0 until colors).shuffled(random).take(goalCount).toSet()
        val grid = List(size * size) { random.nextInt(colors) }
        return ensureMoves(
            DotsState(
                size, size, colors, grid, List(colors) { if (it in goalColors) target else 0 }, List(colors) { 0 },
                movesLeft = if (free) 0 else moves, free = free,
            ),
            random,
        )
    }

    fun adjacent(a: Int, b: Int, cols: Int) =
        (a / cols == b / cols && abs(a - b) == 1) || abs(a - b) == cols

    fun hasMove(s: DotsState): Boolean = s.grid.any { it == BURST } || s.grid.indices.any { i ->
        val c = i % s.cols
        s.grid[i] >= 0 &&
            ((c < s.cols - 1 && s.grid[i] == s.grid[i + 1]) || (i + s.cols < s.grid.size && s.grid[i] == s.grid[i + s.cols]))
    }

    /** Shuffles the board until at least one move exists. */
    fun ensureMoves(s: DotsState, random: Random): DotsState {
        var cur = s
        var tries = 0
        while (!hasMove(cur)) {
            cur = cur.copy(grid = if (tries++ < 20) cur.grid.shuffled(random) else List(s.grid.size) { random.nextInt(s.colors) })
        }
        return cur
    }

    /** Points a line scores in free play: each dot cleared is worth as many points as the line has dots. */
    fun linePoints(lineSize: Int, cleared: Int) = lineSize * cleared

    /**
     * Applies a finished line. [path] must be same-colored neighbours; [loop] clears every dot of
     * that color. Returns null when the line is not a valid move.
     */
    fun play(s: DotsState, path: List<Int>, loop: Boolean, random: Random): DotsState? {
        if (path.size < 2) return null
        val color = s.grid[path[0]]
        if (color < 0) return null
        if (path.any { s.grid[it] != color }) return null
        if (path.zipWithNext().any { (a, b) -> !adjacent(a, b, s.cols) }) return null
        val cleared = if (loop) s.grid.indices.filter { s.grid[it] == color }.toMutableSet() else path.toMutableSet()
        val points = linePoints(path.size, cleared.size)
        val collected = s.collected.toMutableList().also { it[color] += cleared.size }
        val start = s.grid.toMutableList()
        // A long line in free play leaves a star where it ended, instead of its last dot.
        if (s.free && path.size >= BURST_LINE) {
            cleared -= path.last()
            start[path.last()] = BURST
        }
        val grid = fall(s, start, cleared, random, avoid = if (loop) color else null)
        val next = s.copy(
            grid = grid, collected = collected,
            movesLeft = if (s.free) s.movesLeft else s.movesLeft - 1,
            score = if (s.free) addPoints(s.score, points) else s.score,
        )
        return ensureMoves(next, random)
    }

    /** The cells a star at [index] clears: its square, and the squares of the stars caught in it. */
    fun burstArea(s: DotsState, index: Int): Set<Int> {
        val area = mutableSetOf<Int>()
        val stars = ArrayDeque(listOf(index))
        val seen = mutableSetOf(index)
        while (stars.isNotEmpty()) {
            val at = stars.removeFirst()
            val r0 = at / s.cols
            val c0 = at % s.cols
            for (r in (r0 - BURST_RADIUS)..(r0 + BURST_RADIUS)) for (c in (c0 - BURST_RADIUS)..(c0 + BURST_RADIUS)) {
                if (r !in 0 until s.rows || c !in 0 until s.cols) continue
                val i = r * s.cols + c
                area += i
                if (s.grid[i] == BURST && seen.add(i)) stars.addLast(i)
            }
        }
        return area
    }

    /** Taps the star at [index]: the dots around it go and new ones fall. Null when there is no star there. */
    fun burst(s: DotsState, index: Int, random: Random): DotsState? {
        if (s.grid.getOrNull(index) != BURST) return null
        val cleared = burstArea(s, index)
        val collected = s.collected.toMutableList()
        for (i in cleared) if (s.grid[i] >= 0) collected[s.grid[i]]++
        val grid = fall(s, s.grid, cleared, random, avoid = null)
        return ensureMoves(s.copy(grid = grid, collected = collected, score = addPoints(s.score, cleared.size * BURST_POINTS)), random)
    }

    /** [score] plus [points], stepping over any number with "1000" in it (the app never shows that number). */
    fun addPoints(score: Int, points: Int): Int {
        var n = score + points
        while (n.toString().contains("1000")) n++
        return n
    }

    /** Takes the [cleared] cells out of [grid]; what is left falls, column by column, and new dots fill the top. */
    private fun fall(s: DotsState, grid: List<Int>, cleared: Set<Int>, random: Random, avoid: Int?): List<Int> {
        val out = grid.toMutableList()
        for (c in 0 until s.cols) {
            val kept = (s.rows - 1 downTo 0).map { r -> r * s.cols + c }.filter { it !in cleared }.map { grid[it] }
            for (r in s.rows - 1 downTo 0) {
                val k = s.rows - 1 - r
                out[r * s.cols + c] = if (k < kept.size) kept[k] else {
                    // New dots: after a loop, avoid flooding the board with the cleared color.
                    var n = random.nextInt(s.colors)
                    if (avoid != null && n == avoid) n = random.nextInt(s.colors)
                    n
                }
            }
        }
        return out
    }
}
