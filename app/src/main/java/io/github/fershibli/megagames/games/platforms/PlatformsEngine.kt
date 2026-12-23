package io.github.fershibli.megagames.games.platforms

import io.github.fershibli.megagames.core.Difficulty
import kotlinx.serialization.Serializable
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Platforms: a little cat walks and jumps from left to right through short stages seen from the
 * side, over ponds, up steps and over slow snails, to the cottage at the end of each stage.
 *
 * - Stages never run out: each one is laid out from the game's seed and its number, and later
 *   stages are a little longer and ask for a little more, never beyond what the level allows.
 * - Flags along the way keep the cat's place. A pond or a snail only gives it a fright: it loses a
 *   heart and comes back to the last flag it reached, never to the start of the stage.
 * - The cottage counts one stage, gives back one heart and opens the next stage. The game ends
 *   when the hearts run out; the score is the stages finished.
 *
 * Only the results are saved ([PlatformsState]); the moving part ([PlatformsRun]) is worked out
 * again from the last flag when a game is opened. Time only moves through [Platforms.step], one
 * tick at a time, so tests drive it directly. Distances are in tiles; y goes up from the bottom.
 */
@Serializable
data class PlatformsState(
    val difficulty: Difficulty,
    val seed: Long,
    /** The stage being played, from 0. */
    val stage: Int = 0,
    /** Stages finished: the score. */
    val cleared: Int = 0,
    val hearts: Int,
    /** Column of the last flag reached in this stage (0: none yet, the start). */
    val checkpoint: Int = 0,
    val over: Boolean = false,
    /** Best score of this level when the game started. */
    val recordToBeat: Int = 0,
    /** The stage of the lesson ([Platforms.lessonStage]) instead of a laid-out one. */
    val lesson: Boolean = false,
) {
    val maxHearts get() = Platforms.heartsFor(difficulty)
}

/** A plank floating over the ground or a pond, [length] tiles from column [col], its top at height [top]. You can jump up through it and land on it. */
class Ledge(val col: Int, val top: Int, val length: Int)

/**
 * A snail that crawls back and forth on the ground at height [top], its left end going from [from]
 * to [to] in [period] ticks and back again. A [period] of 0 keeps it still (the lesson's snail).
 */
class Snail(val from: Float, val to: Float, val top: Int, val period: Int) {
    /** Left end at [tick]. */
    fun x(tick: Int): Float {
        if (period <= 0 || to <= from) return from
        val t = tick % (2 * period)
        val f = if (t < period) t / period.toFloat() else 2f - t / period.toFloat()
        return from + (to - from) * f
    }

    /** Left end at a moment between ticks, for drawing. */
    fun xSmooth(tick: Float): Float {
        if (period <= 0 || to <= from) return from
        val t = tick % (2f * period)
        val f = if (t < period) t / period else 2f - t / period
        return from + (to - from) * f
    }

    /** True while it crawls to the right at [tick]. */
    fun goingRight(tick: Float): Boolean = period <= 0 || tick % (2f * period) < period
}

/**
 * One stage: the height of the ground in each column ([ground]; 0 is a pond), the planks and the
 * snails, the [flags] that keep the cat's place and the column of the cottage ([goal]).
 */
class Stage(
    val ground: IntArray,
    val ledges: List<Ledge>,
    val snails: List<Snail>,
    val flags: IntArray,
    val goal: Int,
) {
    val columns get() = ground.size

    /** Height of the ground in column [col]; beyond either end there is a wall as high as the sky. */
    fun groundAt(col: Int): Int = if (col < 0 || col >= ground.size) Platforms.ROWS else ground[col]

    fun isPond(col: Int) = col in ground.indices && ground[col] == 0
}

/** What happened on the last tick, for the screen. */
enum class PlatformsEvent { NONE, JUMP, LAND, BUMP, SPLASH, FLAG, HOME, NEXT, OVER }

/**
 * The moving part of a game, never saved: the world clock, where the cat is and how it moves, what
 * the buttons hold, and the short pauses after a fright or at the cottage.
 */
class PlatformsRun(
    var tick: Int = 0,
    /** Left end of the cat. */
    var x: Float = 0f,
    /** Bottom of the cat (its feet). */
    var y: Float = 0f,
    var vy: Float = 0f,
    var onGround: Boolean = true,
    /** Ticks left in which a jump still works after stepping off an edge. */
    var coyote: Int = 0,
    /** Ticks left in which a press of Jump is remembered until the cat lands. */
    var jumpBuffer: Int = 0,
    /** The way the cat looks: +1 right, -1 left. */
    var facing: Int = 1,
    /** Whether the left and right buttons are held. */
    var left: Boolean = false,
    var right: Boolean = false,
    /** A place the cat walks right to by itself, then stops (the lesson); NaN for none. */
    var walkTo: Float = Float.NaN,
    /** Ticks the cat has walked, for its steps on screen. */
    var walked: Int = 0,
    /** Ticks left in the pause after a fright. */
    var recovering: Int = 0,
    /** Ticks left in the pause at the cottage. */
    var cheering: Int = 0,
    /** What the last fright was, while [recovering]. */
    var mishap: PlatformsEvent = PlatformsEvent.NONE,
    var event: PlatformsEvent = PlatformsEvent.NONE,
) {
    val busy get() = recovering > 0 || cheering > 0
    val centerX get() = x + Platforms.WIDTH / 2
}

object Platforms {
    /** Rows of the scene; the ground is never higher than [MAX_GROUND]. */
    const val ROWS = 9
    const val MAX_GROUND = 5
    /** The size of the cat, in tiles. */
    const val WIDTH = 0.7f
    const val HEIGHT = 0.9f
    /** Milliseconds per tick. */
    const val TICK_MS = 33L
    /** Pause after a fright and at the cottage (before the player's pace). */
    const val RECOVER_MS = 1300L
    const val CHEER_MS = 1600L
    /** Gravity and the speed of a jump, in tiles per tick: a jump rises about 2.5 tiles. */
    const val GRAVITY = 0.016f
    const val JUMP_SPEED = 0.283f
    const val MAX_FALL = 0.32f
    /** Where the cat starts a stage. */
    const val START_COL = 1
    /** The feet below this height are in a pond's water. */
    const val WATER_LINE = 0.25f
    private const val EPS = 0.001f

    fun heartsFor(d: Difficulty) = when (d) {
        Difficulty.EASY -> 5
        Difficulty.MEDIUM -> 4
        Difficulty.HARD, Difficulty.VERY_HARD -> 3
    }

    /** How the cat moves on each level: walking speed, and the grace given to late or early jumps. */
    private class Feel(val walk: Float, val coyote: Int, val buffer: Int, val margin: Float)

    private fun feel(d: Difficulty) = when (d) {
        Difficulty.EASY -> Feel(walk = 0.065f, coyote = 8, buffer = 8, margin = 0.2f)
        Difficulty.MEDIUM -> Feel(walk = 0.075f, coyote = 5, buffer = 6, margin = 0.12f)
        Difficulty.HARD, Difficulty.VERY_HARD -> Feel(walk = 0.085f, coyote = 4, buffer = 5, margin = 0.06f)
    }

    fun walkSpeed(d: Difficulty) = feel(d).walk

    /** Steps of a snail that can touch the cat without a fright, on each side. */
    fun margin(d: Difficulty) = feel(d).margin

    /** How each level lays its stages out; [ramp] stages bring it from its first stage to its busiest. */
    private class Plan(
        val lengthFirst: Int, val lengthMost: Int, val ramp: Int,
        /** Widest pond, in columns, once the ramp is done (the first stages have narrower ones). */
        val pondMost: Int,
        /** Highest step up, in tiles. */
        val stepMost: Int,
        /** Columns between flags. */
        val flagEvery: Int,
        /** From which stage snails crawl, and how many at most. */
        val snailFrom: Int, val snailMost: Int,
        /** Ticks a snail takes to cross its stretch one way (higher is slower). */
        val snailPeriod: IntRange,
    )

    private fun plan(d: Difficulty) = when (d) {
        Difficulty.EASY -> Plan(34, 58, 10, pondMost = 2, stepMost = 1, flagEvery = 11, snailFrom = 2, snailMost = 2, snailPeriod = 260..340)
        Difficulty.MEDIUM -> Plan(40, 66, 8, pondMost = 3, stepMost = 2, flagEvery = 13, snailFrom = 1, snailMost = 3, snailPeriod = 190..260)
        Difficulty.HARD, Difficulty.VERY_HARD -> Plan(46, 76, 6, pondMost = 3, stepMost = 2, flagEvery = 15, snailFrom = 0, snailMost = 4, snailPeriod = 140..200)
    }

    fun newGame(d: Difficulty, seed: Long, recordToBeat: Int = 0): PlatformsState =
        PlatformsState(d, seed, hearts = heartsFor(d), recordToBeat = recordToBeat)

    /** The stage the game [s] is playing. */
    fun stageOf(s: PlatformsState): Stage = if (s.lesson) lessonStage() else layout(s.difficulty, s.seed, s.stage)

    /** The column the cat comes back to: the last flag, or the start of the stage. */
    fun respawnCol(s: PlatformsState) = if (s.checkpoint <= 0) START_COL else s.checkpoint

    /** The run of a game opened (or reopened): the cat standing at its last flag. */
    fun runOf(s: PlatformsState, stage: Stage): PlatformsRun {
        val col = respawnCol(s).coerceIn(0, stage.columns - 1)
        return PlatformsRun(x = col + 0.15f, y = stage.groundAt(col).toFloat())
    }

    /**
     * The stage of the lesson: flat ground, a pond two columns wide, more ground with a flag, a
     * sleeping snail, and the cottage.
     */
    fun lessonStage(): Stage {
        val ground = IntArray(24) { 2 }
        ground[6] = 0
        ground[7] = 0
        return Stage(ground, listOf(Ledge(15, 4, 3)), listOf(Snail(17.2f, 17.2f, 2, 0)), intArrayOf(LESSON_FLAG), 21)
    }

    /** The places the lesson's cat walks to: the edge of the pond, the far side, the flag. */
    const val LESSON_EDGE = 5.25f
    const val LESSON_LANDING = 8.6f
    const val LESSON_FLAG = 12
    const val LESSON_PAST_FLAG = 12.6f

    /**
     * Stage [n] of a game: from a stretch of flat ground on the left to the cottage on the right.
     * In between come pieces picked at random (flat ground, steps, ponds, ponds with a plank,
     * planks to climb and snails), each one fair for the level, with a flag every few columns.
     */
    fun layout(d: Difficulty, seed: Long, n: Int): Stage {
        val plan = plan(d)
        val random = Random(seed * 1_000_003L + n * 7_919L + 23)
        val ramp = min(1f, n / plan.ramp.toFloat())
        val length = min(plan.lengthMost, plan.lengthFirst + n * 3)
        val pondMost = 1 + ((plan.pondMost - 1) * ramp).roundToInt()
        val snailsMost = if (n < plan.snailFrom) 0 else min(plan.snailMost, 1 + ((plan.snailMost - 1) * ramp).roundToInt())
        val ground = ArrayList<Int>(length + 12)
        val ledges = ArrayList<Ledge>()
        val snails = ArrayList<Snail>()
        // Columns where a flag may not stand: under a plank or where a snail crawls.
        val busy = HashSet<Int>()
        var h = 2
        fun flat(count: Int) = repeat(count) { ground += h }
        flat(6)
        val end = length - 8
        while (ground.size < end) {
            val roll = random.nextInt(100)
            when {
                // A pond, landing at the same height or one lower.
                roll < 26 -> {
                    val w = 1 + random.nextInt(pondMost)
                    repeat(w) { ground += 0 }
                    if (h > 1 && random.nextInt(3) == 0) h--
                    flat(3 + random.nextInt(2))
                }
                // A step up or down, then flat ground.
                roll < 50 -> {
                    val up = h < MAX_GROUND && (h <= 1 || random.nextBoolean())
                    val size = if (up) 1 + (if (plan.stepMost > 1 && random.nextFloat() < ramp * 0.6f) 1 else 0) else 1 + random.nextInt(2)
                    h = if (up) min(MAX_GROUND, h + size) else max(1, h - size)
                    flat(3 + random.nextInt(3))
                }
                // A wider pond with a plank to stop on halfway, one tile above the ground.
                roll < 62 && ramp >= 0.2f -> {
                    val a = 1 + random.nextInt(min(2, pondMost))
                    val plank = 2 + random.nextInt(2)
                    val b = 1 + random.nextInt(min(2, pondMost))
                    val col = ground.size + a
                    repeat(a + plank + b) { ground += 0 }
                    ledges += Ledge(col, h + 1, plank)
                    flat(3)
                }
                // A plank to climb onto over flat ground, just for the view.
                roll < 72 && h + 2 < ROWS - 1 -> {
                    val col = ground.size + 1
                    val plank = 2 + random.nextInt(2)
                    ledges += Ledge(col, h + 2, plank)
                    for (c in col until col + plank) busy += c
                    flat(plank + 2)
                }
                // A snail crawling on a stretch of flat ground.
                roll < 86 && snails.size < snailsMost -> {
                    val count = 6 + random.nextInt(2)
                    val start = ground.size
                    flat(count)
                    val period = plan.snailPeriod.random(random)
                    snails += Snail(start + 1f, start + count - 2f, h, period)
                    for (c in start - 1..start + count) busy += c
                }
                else -> flat(2 + random.nextInt(3))
            }
        }
        flat(length + 8 - ground.size)
        val g = ground.toIntArray()
        val goal = g.size - 4
        // Flags on flat, solid ground, about [flagEvery] columns apart, never too near the cottage.
        val flags = ArrayList<Int>()
        var target = START_COL + plan.flagEvery
        var c = target
        while (c < goal - 5) {
            val fits = g[c] > 0 && g[c - 1] == g[c] && g[c + 1] == g[c] && c !in busy
            if (fits) {
                flags += c
                target = c + plan.flagEvery
                c = target
            } else c++
        }
        return Stage(g, ledges, snails, flags.toIntArray(), goal)
    }

    /** Asks for a jump: it happens as soon as the cat stands on something (or just stepped off it). */
    fun jump(d: Difficulty, run: PlatformsRun) {
        if (run.busy) return
        run.jumpBuffer = feel(d).buffer
    }

    /**
     * One tick: the cat walks with the held buttons, jumps, falls and lands; the snails crawl; and
     * whatever the cat now touches happens (a flag, a fright, the cottage).
     */
    fun step(s: PlatformsState, stage: Stage, run: PlatformsRun, pauseTicks: Int = ticksOf(RECOVER_MS), cheerTicks: Int = ticksOf(CHEER_MS)): PlatformsState {
        run.event = PlatformsEvent.NONE
        if (s.over) return s
        run.tick++
        if (run.cheering > 0) {
            if (--run.cheering > 0) return s
            // On to the next stage, from its start.
            val next = s.copy(stage = s.stage + 1, checkpoint = 0)
            place(run, next, stageOf(next))
            run.event = PlatformsEvent.NEXT
            return next
        }
        if (run.recovering > 0) {
            if (--run.recovering > 0) return s
            run.mishap = PlatformsEvent.NONE
            if (s.hearts <= 0) {
                run.event = PlatformsEvent.OVER
                return s.copy(over = true)
            }
            place(run, s, stage)
            return s
        }
        val f = feel(s.difficulty)
        // Walking: the held buttons, or the place the lesson walks to.
        var dir = (if (run.right) 1 else 0) - (if (run.left) 1 else 0)
        if (!run.walkTo.isNaN()) {
            if (run.x < run.walkTo) dir = 1 else {
                run.walkTo = Float.NaN
                dir = 0
            }
        }
        if (dir != 0) {
            run.facing = dir
            run.walked++
            moveX(stage, run, dir * f.walk)
            if (!run.walkTo.isNaN() && run.x > run.walkTo && run.onGround) run.x = run.walkTo
        }
        // Standing, stepping off an edge, jumping.
        if (run.onGround && !supported(stage, run)) run.onGround = false
        if (run.onGround) run.coyote = f.coyote else if (run.coyote > 0) run.coyote--
        if (run.jumpBuffer > 0) {
            if (run.onGround || run.coyote > 0) {
                run.vy = JUMP_SPEED
                run.onGround = false
                run.coyote = 0
                run.jumpBuffer = 0
                run.event = PlatformsEvent.JUMP
            } else run.jumpBuffer--
        }
        if (!run.onGround) moveY(stage, run)
        return settle(s, stage, run, f, pauseTicks, cheerTicks)
    }

    /** The cat back at its last flag (or the start), standing still. */
    private fun place(run: PlatformsRun, s: PlatformsState, stage: Stage) {
        val col = respawnCol(s).coerceIn(0, stage.columns - 1)
        run.x = col + 0.15f
        run.y = stage.groundAt(col).toFloat()
        run.vy = 0f
        run.onGround = true
        run.coyote = 0
        run.jumpBuffer = 0
        run.facing = 1
        run.walkTo = Float.NaN
    }

    /** Moves the cat sideways, stopping it against ground higher than its feet. */
    private fun moveX(stage: Stage, run: PlatformsRun, dx: Float) {
        var nx = (run.x + dx).coerceIn(0f, stage.columns - WIDTH)
        if (dx > 0) {
            val col = floor(nx + WIDTH - EPS).toInt()
            if (run.y + EPS < stage.groundAt(col)) nx = col - WIDTH
        } else if (dx < 0) {
            val col = floor(nx + EPS).toInt()
            if (run.y + EPS < stage.groundAt(col)) nx = col + 1f
        }
        run.x = nx
    }

    private fun surfaceUnder(stage: Stage, run: PlatformsRun, y: Float): Float = surfaceUnder(stage, run.x, y)

    /**
     * The highest surface (ground or plank) at or below height [y] under a cat whose left end is at
     * [x], or -1 when there is only water below.
     */
    fun surfaceUnder(stage: Stage, x: Float, y: Float): Float {
        var best = -1f
        val from = floor(x + EPS).toInt()
        val to = floor(x + WIDTH - EPS).toInt()
        for (c in from..to) {
            val top = stage.groundAt(c).toFloat()
            if (top > 0 && top <= y + EPS && top > best) best = top
        }
        for (l in stage.ledges) {
            if (x + WIDTH - EPS > l.col && x + EPS < l.col + l.length && l.top <= y + EPS && l.top > best) best = l.top.toFloat()
        }
        return best
    }

    private fun supported(stage: Stage, run: PlatformsRun): Boolean {
        val top = surfaceUnder(stage, run, run.y)
        return top >= 0 && run.y - top < 0.01f
    }

    /** Falls (or rises) one tick and lands on whatever is below. Planks are only stood on from above. */
    private fun moveY(stage: Stage, run: PlatformsRun) {
        run.vy = max(run.vy - GRAVITY, -MAX_FALL)
        val ny = run.y + run.vy
        if (run.vy <= 0) {
            val top = surfaceUnder(stage, run, run.y)
            if (top >= 0 && ny <= top) {
                run.y = top
                run.vy = 0f
                run.onGround = true
                run.event = PlatformsEvent.LAND
                return
            }
        }
        run.y = ny
    }

    /** What happens where the cat now is: the water, a snail, a flag or the cottage. */
    private fun settle(s: PlatformsState, stage: Stage, run: PlatformsRun, f: Feel, pauseTicks: Int, cheerTicks: Int): PlatformsState {
        if (run.y < WATER_LINE) return fright(s, run, PlatformsEvent.SPLASH, pauseTicks)
        for (snail in stage.snails) {
            val sx = snail.x(run.tick)
            val touches = run.x + WIDTH - f.margin > sx + SNAIL_SHELL_GAP && run.x + f.margin < sx + SNAIL_LENGTH - SNAIL_SHELL_GAP &&
                run.y < snail.top + SNAIL_HEIGHT - f.margin && run.y + HEIGHT > snail.top
            if (touches) return fright(s, run, PlatformsEvent.BUMP, pauseTicks)
        }
        if (run.onGround && run.centerX >= stage.goal + 0.5f) {
            run.cheering = cheerTicks.coerceAtLeast(1)
            run.event = PlatformsEvent.HOME
            return s.copy(cleared = s.cleared + 1, hearts = (s.hearts + 1).coerceAtMost(s.maxHearts), checkpoint = 0)
        }
        if (run.onGround) {
            for (flag in stage.flags) {
                if (flag > s.checkpoint && run.centerX >= flag + 0.5f && stage.groundAt(flag).toFloat() == run.y) {
                    run.event = PlatformsEvent.FLAG
                    return s.copy(checkpoint = flag)
                }
            }
        }
        return s
    }

    private fun fright(s: PlatformsState, run: PlatformsRun, what: PlatformsEvent, pauseTicks: Int): PlatformsState {
        run.mishap = what
        run.event = what
        run.recovering = pauseTicks.coerceAtLeast(1)
        run.left = false
        run.right = false
        run.walkTo = Float.NaN
        run.jumpBuffer = 0
        return s.copy(hearts = s.hearts - 1)
    }

    /** The size of a snail, in tiles, and the bit at each end (the tip of the shell, the feelers) that doesn't count. */
    const val SNAIL_LENGTH = 0.9f
    const val SNAIL_HEIGHT = 0.6f
    private const val SNAIL_SHELL_GAP = 0.08f

    /** Ticks in [millis] of game time. */
    fun ticksOf(millis: Long): Int = ((millis + TICK_MS - 1) / TICK_MS).toInt()
}
