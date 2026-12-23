package io.github.fershibli.megagames.games.crossing

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameVariant
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Crossing roads: a little animal the player chose hops from the meadow at the bottom to the
 * garden at the top, across roads with slow traffic and rivers with floating logs.
 *
 * - On a road, a vehicle that touches the animal gives it a fright: it loses a heart and goes back
 *   to the strip of grass it last stood on (never back to the start).
 * - On a river, the animal must stand on a log, which carries it along; the water gives it a
 *   splash and sends it back the same way.
 * - Reaching the garden counts one crossing, gives back one heart and lays out the next crossing,
 *   a little busier. The game ends when the hearts run out; the score is the crossings made.
 *
 * Only the results are saved ([CrossingState]): the moving world is worked out from the crossing
 * and a tick counter ([CrossingRun]), so a restored game starts on the grass of its last strip.
 * Time only moves through [Crossing.step], one tick at a time, so tests drive it directly.
 */
@Serializable
data class CrossingState(
    val difficulty: Difficulty,
    val seed: Long,
    /** The crossing being played, from 0. */
    val crossing: Int = 0,
    /** Crossings made: the score. */
    val crossed: Int = 0,
    val hearts: Int,
    /** The strip of grass to start from when the game is opened again. */
    val safeRow: Int = 0,
    /** The column of the animal on that strip. */
    val safeCol: Int = Crossing.COLS / 2,
    val over: Boolean = false,
    /** Best score of this level when the game started. */
    val recordToBeat: Int = 0,
    /** The crossing of the lesson ([Crossing.lessonLanes]) instead of a laid-out one. */
    val lesson: Boolean = false,
) {
    val maxHearts get() = Crossing.heartsFor(difficulty)
}

/** What a row of a crossing is. */
enum class RowKind { GRASS, ROAD, RIVER, HOME }

/**
 * One row of a crossing. On a road or a river, [starts] are the left ends (in steps, at tick 0) of
 * the vehicles or logs and [lengths] their lengths in cells; they all move [dir] (+1 right, -1
 * left) one step every [period] ticks, around a loop of [Crossing.LOOP] steps wider than the screen.
 * [kinds] picks the picture of each one.
 */
class Lane(
    val kind: RowKind,
    val dir: Int = 1,
    val period: Int = 1,
    val starts: IntArray = IntArray(0),
    val lengths: IntArray = IntArray(0),
    val kinds: IntArray = IntArray(0),
) {
    val moving get() = kind == RowKind.ROAD || kind == RowKind.RIVER
    val count get() = starts.size

    /** Left end of thing [i] at [tick], in whole steps, from 0 to [Crossing.LOOP] - 1. */
    fun left(i: Int, tick: Int): Int = Math.floorMod(starts[i] + dir * (tick / period), Crossing.LOOP)

    /** Left end of thing [i] at [tick] in steps, with the part of a step it has moved (for drawing). */
    fun leftSmooth(i: Int, tick: Float): Float {
        val x = (starts[i] + dir * tick / period) % Crossing.LOOP
        return if (x < 0) x + Crossing.LOOP else x
    }

    /** Whether the stretch [from], [to) (steps, on screen) touches any thing of this lane at [tick]. */
    fun touches(from: Int, to: Int, tick: Int): Boolean {
        for (i in 0 until count) {
            val a = left(i, tick)
            val b = a + lengths[i] * Crossing.STEPS
            // A thing near the end of the loop also shows at its start.
            if (overlaps(from, to, a, b) || overlaps(from, to, a - Crossing.LOOP, b - Crossing.LOOP)) return true
        }
        return false
    }

    /** True when the steps of this lane move on this tick (the things and whoever rides them). */
    fun movesAt(tick: Int): Boolean = (tick + 1) % period == 0

    private fun overlaps(a1: Int, a2: Int, b1: Int, b2: Int) = a1 < b2 && b1 < a2
}

/** What happened on the last tick or hop, for the screen. */
enum class CrossingEvent { NONE, HOP, BUMP, SPLASH, SAFE, HOME, NEXT, OVER }

/**
 * The moving part of a game, never saved: the world clock, where the animal is, and the short
 * pauses after a fright or after reaching the garden.
 */
class CrossingRun(
    var tick: Int = 0,
    /** Row of the animal, 0 at the bottom. */
    var row: Int = 0,
    /** Left end of the animal, in steps (a cell is [Crossing.STEPS] steps). */
    var x: Int = (Crossing.COLS / 2) * Crossing.STEPS,
    /** The grass row the animal goes back to after a fright. */
    var safeRow: Int = 0,
    /** Ticks left in the pause after a fright (the animal is shown there, then goes back). */
    var recovering: Int = 0,
    /** Ticks left in the pause after reaching the garden. */
    var cheering: Int = 0,
    /** What the last fright was, while [recovering]. */
    var mishap: CrossingEvent = CrossingEvent.NONE,
    /** The last way the animal hopped (an [Hop]); it looks that way. */
    var facing: Hop = Hop.UP,
    /** Hops made, so the screen can animate each one. */
    var hops: Int = 0,
    var event: CrossingEvent = CrossingEvent.NONE,
) {
    val col get() = (x + Crossing.STEPS / 2) / Crossing.STEPS
    val busy get() = recovering > 0 || cheering > 0

    fun copy() = CrossingRun(tick, row, x, safeRow, recovering, cheering, mishap, facing, hops, event)
}

/** The four hops, as cell steps (dx, dy); dy is up the screen. */
enum class Hop(val dx: Int, val dy: Int) { UP(0, 1), RIGHT(1, 0), DOWN(0, -1), LEFT(-1, 0) }

object Crossing {
    const val COLS = 9
    const val ROWS = 10
    /** Steps in a cell: things move one step at a time, so they glide. */
    const val STEPS = 8
    /** The loop the things of a lane go around, wider than the screen so they come and go. */
    const val LOOP = 15 * STEPS
    /** Milliseconds per tick. */
    const val TICK_MS = 60L
    /** Pause after a fright and after reaching the garden (before the player's pace). */
    const val RECOVER_MS = 1100L
    const val CHEER_MS = 1300L

    /** The animals to choose from. Their keys are saved as the remembered choice: never change them. */
    val VARIANTS = listOf(
        GameVariant("chick", R.string.crossing_variant_chick, R.string.crossing_variant_chick_desc),
        GameVariant("bunny", R.string.crossing_variant_bunny, R.string.crossing_variant_bunny_desc),
        GameVariant("turtle", R.string.crossing_variant_turtle, R.string.crossing_variant_turtle_desc),
        GameVariant("hedgehog", R.string.crossing_variant_hedgehog, R.string.crossing_variant_hedgehog_desc),
    )

    /** The animal a variant key stands for (the chick for anything else). */
    fun animalOf(variant: String?): Int = VARIANTS.indexOfFirst { it.key == variant }.coerceAtLeast(0)

    fun heartsFor(d: Difficulty) = when (d) {
        Difficulty.EASY -> 5
        Difficulty.MEDIUM -> 4
        Difficulty.HARD, Difficulty.VERY_HARD -> 3
    }

    /** How each level lays its crossings out. Periods are ticks per step: higher is slower. */
    private class Plan(
        val lanesFirst: Int, val lanesMost: Int, val bandMost: Int,
        val slowest: Int, val fastest: Int,
        val carMost: Int, val carGap: IntRange,
        val logLengths: IntRange, val logGap: IntRange,
        /** Steps of a vehicle that can touch the animal's cell without a fright. */
        val margin: Int,
        /** Steps beyond the end of a log where the animal still stands on it. */
        val grip: Int,
    )

    private fun plan(d: Difficulty) = when (d) {
        Difficulty.EASY -> Plan(3, 5, 2, 8, 5, 2, 4 * STEPS..7 * STEPS, 3..4, 2 * STEPS..3 * STEPS, margin = 3, grip = 3)
        Difficulty.MEDIUM -> Plan(4, 6, 3, 6, 4, 2, 3 * STEPS..6 * STEPS, 2..4, 2 * STEPS..4 * STEPS, margin = 2, grip = 2)
        Difficulty.HARD, Difficulty.VERY_HARD -> Plan(5, 6, 3, 5, 3, 3, 5 * STEPS / 2..5 * STEPS, 2..3, 2 * STEPS..4 * STEPS, margin = 2, grip = 1)
    }

    fun margin(d: Difficulty) = plan(d).margin
    fun grip(d: Difficulty) = plan(d).grip

    fun newGame(d: Difficulty, seed: Long, recordToBeat: Int = 0): CrossingState =
        CrossingState(d, seed, hearts = heartsFor(d), recordToBeat = recordToBeat)

    /** The run of a game opened (or reopened): the animal on its last strip of grass. */
    fun runOf(s: CrossingState): CrossingRun =
        CrossingRun(row = s.safeRow, x = s.safeCol.coerceIn(0, COLS - 1) * STEPS, safeRow = s.safeRow)

    /** The rows of the game [s] is playing. */
    fun lanesOf(s: CrossingState): List<Lane> = if (s.lesson) lessonLanes() else layout(s.difficulty, s.seed, s.crossing)

    /**
     * The crossing of the lesson, standing still: a road whose cars leave the middle column free,
     * a strip of grass, then a river with a log under the middle column.
     */
    fun lessonLanes(): List<Lane> = listOf(
        Lane(RowKind.GRASS),
        Lane(RowKind.ROAD, 1, 6, intArrayOf(0, 7 * STEPS, 11 * STEPS), intArrayOf(1, 2, 1), intArrayOf(0, 1, 2)),
        Lane(RowKind.GRASS),
        Lane(RowKind.RIVER, -1, 7, intArrayOf(3 * STEPS, 10 * STEPS), intArrayOf(3, 3), intArrayOf(0, 1)),
        Lane(RowKind.RIVER, 1, 8, intArrayOf(0, 6 * STEPS), intArrayOf(3, 2), intArrayOf(1, 0)),
        Lane(RowKind.GRASS),
        Lane(RowKind.ROAD, -1, 6, intArrayOf(2 * STEPS, 9 * STEPS), intArrayOf(1, 3), intArrayOf(3, 0)),
        Lane(RowKind.ROAD, 1, 5, intArrayOf(5 * STEPS, 12 * STEPS), intArrayOf(2, 1), intArrayOf(2, 1)),
        Lane(RowKind.GRASS),
        Lane(RowKind.HOME),
    )

    /**
     * The rows of crossing [n], from the meadow (row 0) to the garden ([ROWS] - 1). Roads and rivers
     * come in bands with a strip of grass between them; later crossings have more lanes, and the
     * slowest lanes speed up a little, never beyond the level's fastest.
     */
    fun layout(d: Difficulty, seed: Long, n: Int): List<Lane> {
        val plan = plan(d)
        val random = Random(seed * 1_000_003L + n * 7_919L + 17)
        val inner = ROWS - 2
        val lanes = (plan.lanesFirst + n / 2).coerceAtMost(plan.lanesMost)
        val grass = inner - lanes
        // As few bands as the band size allows, but at least two when there is room for a strip.
        var bands = (lanes + plan.bandMost - 1) / plan.bandMost
        if (bands < 2 && grass >= 1 && lanes >= 2) bands = 2
        bands = bands.coerceAtMost(grass + 1)
        val sizes = IntArray(bands) { lanes / bands }
        for (i in 0 until lanes % bands) sizes[i]++
        sizes.shuffle(random)
        // One strip between bands; the strips left over go before a band picked at random.
        val extra = IntArray(bands)
        repeat(grass - (bands - 1)) { extra[random.nextInt(bands)]++ }
        val kinds = ArrayList<RowKind>(ROWS)
        kinds += RowKind.GRASS
        var type = if (random.nextBoolean()) RowKind.ROAD else RowKind.RIVER
        for (b in 0 until bands) {
            repeat(extra[b]) { kinds += RowKind.GRASS }
            repeat(sizes[b]) { kinds += type }
            if (b < bands - 1) kinds += RowKind.GRASS
            type = if (type == RowKind.ROAD) RowKind.RIVER else RowKind.ROAD
        }
        kinds += RowKind.HOME
        check(kinds.size == ROWS) { "crossing of ${kinds.size} rows" }
        val slowest = (plan.slowest - n / 3).coerceAtLeast(plan.fastest)
        var dir = if (random.nextBoolean()) 1 else -1
        return kinds.map { kind ->
            when (kind) {
                RowKind.ROAD, RowKind.RIVER -> {
                    dir = -dir
                    val period = plan.fastest + random.nextInt(slowest - plan.fastest + 1)
                    fill(kind, dir, period, plan, random)
                }
                else -> Lane(kind)
            }
        }
    }

    /** Vehicles or logs around the loop, with gaps of the level's size between them. */
    private fun fill(kind: RowKind, dir: Int, period: Int, plan: Plan, random: Random): Lane {
        val starts = ArrayList<Int>()
        val lengths = ArrayList<Int>()
        val kinds = ArrayList<Int>()
        val gaps = if (kind == RowKind.ROAD) plan.carGap else plan.logGap
        var at = random.nextInt(LOOP)
        var used = 0
        while (true) {
            val length = if (kind == RowKind.ROAD) 1 + random.nextInt(plan.carMost) else plan.logLengths.random(random)
            val gap = gaps.random(random)
            if (used + length * STEPS + gaps.first > LOOP) break
            starts += at % LOOP
            lengths += length
            kinds += if (kind == RowKind.ROAD) random.nextInt(CAR_COLORS) else random.nextInt(2)
            used += length * STEPS + gap
            at += length * STEPS + gap
            // The gap after the last one closes the loop and must not be too small.
            if (LOOP - used < gaps.first) break
        }
        return Lane(kind, dir, period, starts.toIntArray(), lengths.toIntArray(), kinds.toIntArray())
    }

    /** How many colors the small cars come in (for the pictures). */
    const val CAR_COLORS = 4

    /** Whether the animal at ([row], [x]) is safe on [lanes] at [tick]. */
    fun safe(lanes: List<Lane>, d: Difficulty, row: Int, x: Int, tick: Int): Boolean {
        val lane = lanes[row]
        return when (lane.kind) {
            RowKind.GRASS, RowKind.HOME -> true
            RowKind.ROAD -> {
                val m = margin(d)
                !lane.touches(x + m, x + STEPS - m, tick)
            }
            RowKind.RIVER -> {
                // Standing on a log: the middle of the animal is over it, give or take a little.
                val g = grip(d)
                val middle = x + STEPS / 2
                lane.touches(middle - g, middle + g + 1, tick)
            }
        }
    }

    /**
     * The animal hops one cell. It cannot leave the screen; it lands on whole cells except on a
     * river, where it keeps its place on the log. Hops wait while the animal recovers or cheers.
     */
    fun hop(s: CrossingState, lanes: List<Lane>, run: CrossingRun, hop: Hop, pauseTicks: Int = ticksOf(RECOVER_MS), cheerTicks: Int = ticksOf(CHEER_MS)): CrossingState {
        run.event = CrossingEvent.NONE
        if (s.over || run.busy) return s
        val row = (run.row + hop.dy).coerceIn(0, ROWS - 1)
        var x = (run.x + hop.dx * STEPS).coerceIn(0, (COLS - 1) * STEPS)
        if (lanes[row].kind != RowKind.RIVER) x = (x + STEPS / 2) / STEPS * STEPS
        run.facing = hop
        if (row == run.row && x == run.x) return s
        run.row = row
        run.x = x
        run.hops++
        run.event = CrossingEvent.HOP
        return settle(s, lanes, run, pauseTicks, cheerTicks)
    }

    /** One tick of time: the traffic and the logs move, and whoever rides a log moves with it. */
    fun step(s: CrossingState, lanes: List<Lane>, run: CrossingRun, pauseTicks: Int = ticksOf(RECOVER_MS), cheerTicks: Int = ticksOf(CHEER_MS)): CrossingState {
        run.event = CrossingEvent.NONE
        if (s.over) return s
        val lane = lanes[run.row]
        if (run.recovering == 0 && run.cheering == 0 && lane.kind == RowKind.RIVER && lane.movesAt(run.tick)) {
            run.x = (run.x + lane.dir).coerceIn(0, (COLS - 1) * STEPS)
        }
        run.tick++
        if (run.cheering > 0) {
            if (--run.cheering > 0) return s
            // On to the next crossing, from the meadow.
            run.row = 0
            run.safeRow = 0
            run.x = (COLS / 2) * STEPS
            run.facing = Hop.UP
            run.event = CrossingEvent.NEXT
            return s.copy(crossing = s.crossing + 1, safeRow = 0, safeCol = COLS / 2)
        }
        if (run.recovering > 0) {
            if (--run.recovering > 0) return s
            run.mishap = CrossingEvent.NONE
            if (s.hearts <= 0) {
                run.event = CrossingEvent.OVER
                return s.copy(over = true)
            }
            run.row = run.safeRow
            run.x = (run.x + STEPS / 2) / STEPS * STEPS
            run.facing = Hop.UP
            return s
        }
        return settle(s, lanes, run, pauseTicks, cheerTicks)
    }

    /** What happens where the animal now is: a fright, a new strip of grass or the garden. */
    private fun settle(s: CrossingState, lanes: List<Lane>, run: CrossingRun, pauseTicks: Int, cheerTicks: Int): CrossingState {
        val lane = lanes[run.row]
        if (lane.kind == RowKind.HOME) {
            run.cheering = cheerTicks.coerceAtLeast(1)
            run.event = CrossingEvent.HOME
            return s.copy(crossed = s.crossed + 1, hearts = (s.hearts + 1).coerceAtMost(s.maxHearts), safeRow = 0, safeCol = COLS / 2)
        }
        if (!safe(lanes, s.difficulty, run.row, run.x, run.tick)) {
            run.mishap = if (lane.kind == RowKind.ROAD) CrossingEvent.BUMP else CrossingEvent.SPLASH
            run.event = run.mishap
            run.recovering = pauseTicks.coerceAtLeast(1)
            return s.copy(hearts = s.hearts - 1)
        }
        if (lane.kind == RowKind.GRASS && run.row != run.safeRow) {
            run.safeRow = run.row
            if (run.event == CrossingEvent.NONE || run.event == CrossingEvent.HOP) run.event = CrossingEvent.SAFE
            return s.copy(safeRow = run.row, safeCol = run.col)
        }
        return s
    }

    /** Ticks in [millis] of game time. */
    fun ticksOf(millis: Long): Int = ((millis + TICK_MS - 1) / TICK_MS).toInt()
}
