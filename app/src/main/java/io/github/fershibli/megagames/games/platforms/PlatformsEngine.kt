package io.github.fershibli.megagames.games.platforms

import io.github.fershibli.megagames.core.Difficulty
import kotlinx.serialization.Serializable
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Kitty hop ("Pula Gatinho"): a little cat walks and jumps from left to right through stages seen
 * from the side, over ponds, up steps, across rows of pillars, onto planks that glide back and
 * forth and over slow snails, to the cottage at the end of each stage.
 *
 * - Stages never run out: each one is laid out from the game's seed and its number, in one of
 *   six sceneries (spring, summer, autumn, snow, rocks, cave) that take turns. Later stages are
 *   longer and ask for more, never beyond what the level allows.
 * - The levels play differently, not only with fewer hearts: Hard has wider gaps, narrower
 *   pillars, gliding planks, more and quicker snails, flags further apart and less grace on a late
 *   or early jump. See [plan] and [feel].
 * - Flags keep the cat's place. A pond or a snail only gives it a fright: it loses a heart and
 *   comes back to the last flag it reached, never to the start of the stage.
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

/**
 * A plank over the ground or a pond, [length] tiles from column [col], its top at height [top].
 * You can jump up through it and land on it. A plank with a [travel] glides that many tiles to the
 * right and back, taking [period] ticks each way and resting [rest] ticks at each end, and carries
 * whoever stands on it.
 */
class Ledge(val col: Int, val top: Int, val length: Int, val travel: Float = 0f, val period: Int = 0, val rest: Int = 0) {
    val moving get() = travel > 0f && period > 0

    /** Left end at [tick]. */
    fun left(tick: Int): Float = leftSmooth(tick.toFloat())

    /** Left end at a moment between ticks, for drawing. */
    fun leftSmooth(tick: Float): Float {
        if (!moving) return col.toFloat()
        val cycle = 2f * (period + rest)
        val t = tick % cycle
        val f = when {
            t < rest -> 0f
            t < rest + period -> (t - rest) / period
            t < 2 * rest + period -> 1f
            else -> 1f - (t - 2 * rest - period) / period
        }
        return col + travel * f
    }
}

/**
 * A snail that crawls back and forth on the ground at height [top], its left end going from [from]
 * to [to] in [period] ticks and back again. A [period] of 0 keeps it still (the lesson's snail).
 */
class Snail(val from: Float, val to: Float, val top: Int, val period: Int) {
    /** Left end at [tick]. */
    fun x(tick: Int): Float = xSmooth(tick.toFloat())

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
 * snails, the [flags] that keep the cat's place, the column of the cottage ([goal]) and its
 * scenery ([theme], one of [Platforms.THEMES]).
 */
class Stage(
    val ground: IntArray,
    val ledges: List<Ledge>,
    val snails: List<Snail>,
    val flags: IntArray,
    val goal: Int,
    val theme: Int = 0,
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
    /** The plank the cat stands on (it carries the cat when it glides), or -1. */
    var riding: Int = -1,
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
    /** The sceneries, taking turns from one stage to the next. */
    const val SPRING = 0
    const val SUMMER = 1
    const val AUTUMN = 2
    const val SNOW = 3
    const val ROCKS = 4
    const val CAVE = 5
    const val THEMES = 6
    private const val EPS = 0.001f

    fun heartsFor(d: Difficulty) = when (d) {
        Difficulty.EASY -> 5
        Difficulty.MEDIUM -> 4
        Difficulty.HARD, Difficulty.VERY_HARD -> 3
    }

    /** How the cat moves on each level: walking speed, the grace given to late or early jumps, and how near a snail can come. */
    private class Feel(val walk: Float, val coyote: Int, val buffer: Int, val margin: Float)

    private fun feel(d: Difficulty) = when (d) {
        Difficulty.EASY -> Feel(walk = 0.065f, coyote = 7, buffer = 7, margin = 0.15f)
        Difficulty.MEDIUM -> Feel(walk = 0.075f, coyote = 4, buffer = 5, margin = 0.08f)
        Difficulty.HARD, Difficulty.VERY_HARD -> Feel(walk = 0.085f, coyote = 2, buffer = 3, margin = 0f)
    }

    fun walkSpeed(d: Difficulty) = feel(d).walk

    /** Ticks after stepping off an edge in which a jump still works. */
    fun coyote(d: Difficulty) = feel(d).coyote

    /** Part of a tile of a snail that can touch the cat without a fright, on each side. */
    fun margin(d: Difficulty) = feel(d).margin

    /**
     * How each level lays its stages out. Each level's first stage already has all its kinds of
     * obstacle except where [movingFrom] or [snailFrom] say later. Stages grow by [lengthStep]
     * columns up to [lengthMost]; how much each one asks, between the "first" and "most" numbers,
     * follows [intensity].
     */
    private class Plan(
        val lengthFirst: Int, val lengthMost: Int, val lengthStep: Int,
        /** Widest pond, in columns, on the level's calmest and hardest stages. */
        val pondFirst: Int, val pondMost: Int,
        /** Highest step up, in tiles. */
        val stepMost: Int,
        /** Pillars: how wide each one is, and the water between them. */
        val pillarWidths: IntRange, val pillarGaps: IntRange,
        /** From which stage planks glide over wide ponds, the width of those ponds and the ticks each way. */
        val movingFrom: Int, val movingPond: IntRange, val movingPeriod: Int, val movingRest: Int,
        /** Columns between flags. */
        val flagEvery: Int,
        /** From which stage snails crawl, and how many at most on the calmest and on the hardest stage. */
        val snailFrom: Int, val snailsFirst: Int, val snailsMost: Int,
        /** Ticks a snail takes to cross its stretch one way (higher is slower). */
        val snailPeriod: IntRange,
        /** Flat columns at least after each obstacle. */
        val landing: Int,
    )

    private fun plan(d: Difficulty) = when (d) {
        Difficulty.EASY -> Plan(
            70, 120, 5, pondFirst = 1, pondMost = 2, stepMost = 1, pillarWidths = 2..2, pillarGaps = 1..1,
            movingFrom = Int.MAX_VALUE, movingPond = 0..0, movingPeriod = 0, movingRest = 0,
            flagEvery = 14, snailFrom = 1, snailsFirst = 1, snailsMost = 4, snailPeriod = 230..300, landing = 3,
        )
        Difficulty.MEDIUM -> Plan(
            90, 150, 6, pondFirst = 2, pondMost = 3, stepMost = 2, pillarWidths = 1..2, pillarGaps = 1..2,
            movingFrom = 1, movingPond = 5..5, movingPeriod = 150, movingRest = 30,
            flagEvery = 20, snailFrom = 0, snailsFirst = 2, snailsMost = 6, snailPeriod = 170..230, landing = 3,
        )
        Difficulty.HARD, Difficulty.VERY_HARD -> Plan(
            110, 180, 7, pondFirst = 3, pondMost = 3, stepMost = 2, pillarWidths = 1..1, pillarGaps = 2..2,
            movingFrom = 0, movingPond = 6..7, movingPeriod = 110, movingRest = 18,
            flagEvery = 28, snailFrom = 0, snailsFirst = 3, snailsMost = 8, snailPeriod = 120..170, landing = 2,
        )
    }

    /** Columns between flags on level [d]. */
    fun flagEvery(d: Difficulty) = plan(d).flagEvery

    /**
     * How hard stage [n] is within its level, from 0 (the level's calmest) to 1 (its hardest). It
     * follows an interest curve in waves, six stages at a time: a crest, a valley, a higher crest, a
     * deeper valley, then a middling crest and a middling valley to rest. Each round of six starts a
     * little higher than the one before, until the third round, so a game grows without ever being
     * the same from one stage to the next.
     */
    fun intensity(n: Int): Float {
        val wave = WAVE[Math.floorMod(n, WAVE.size)]
        val round = min(1f, (n / WAVE.size) / 3f)
        return (0.75f * wave + 0.25f * round).coerceIn(0f, 1f)
    }

    /** One round of the interest curve: crest, valley, higher crest, deeper valley, middling crest, middling valley. */
    private val WAVE = floatArrayOf(0.55f, 0.25f, 0.9f, 0.1f, 0.7f, 0.4f)

    fun newGame(d: Difficulty, seed: Long, recordToBeat: Int = 0): PlatformsState =
        PlatformsState(d, seed, hearts = heartsFor(d), recordToBeat = recordToBeat)

    /** The stage the game [s] is playing. */
    fun stageOf(s: PlatformsState): Stage = if (s.lesson) lessonStage() else layout(s.difficulty, s.seed, s.stage)

    /** The scenery of stage [n]: they take turns, so each stage looks different from the one before. */
    fun themeOf(n: Int): Int = Math.floorMod(n, THEMES)

    /**
     * The column the cat comes back to: the last flag, or the start of the stage. A flag that the
     * stage doesn't have (a game saved before the stages were laid out differently) counts as the
     * start, so the cat never comes back over water.
     */
    fun respawnCol(s: PlatformsState, stage: Stage) = if (s.checkpoint > 0 && s.checkpoint in stage.flags) s.checkpoint else START_COL

    /** The run of a game opened (or reopened): the cat standing at its last flag. */
    fun runOf(s: PlatformsState, stage: Stage): PlatformsRun {
        val col = respawnCol(s, stage).coerceIn(0, stage.columns - 1)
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
        return Stage(ground, listOf(Ledge(15, 4, 3)), listOf(Snail(17.2f, 17.2f, 2, 0)), intArrayOf(LESSON_FLAG), 21, SPRING)
    }

    /** The places the lesson's cat walks to: the edge of the pond, the far side, the flag. */
    const val LESSON_EDGE = 5.25f
    const val LESSON_LANDING = 8.6f
    const val LESSON_FLAG = 12
    const val LESSON_PAST_FLAG = 12.6f

    /**
     * Stage [n] of a game: from a stretch of flat ground on the left to the cottage on the right.
     * In between come pieces picked at random, each fair for the level: ponds, steps, rows of
     * pillars, ponds with a still plank, wide ponds with a gliding plank, planks to climb and
     * snails, with a little flat ground after each and a flag every few columns.
     */
    fun layout(d: Difficulty, seed: Long, n: Int): Stage {
        val plan = plan(d)
        val random = Random(seed * 1_000_003L + n * 7_919L + 23)
        // How long a stage is grows with the game; how much it asks rises and falls in waves.
        val t = intensity(n)
        val length = min(plan.lengthMost, plan.lengthFirst + n * plan.lengthStep)
        val pondMost = plan.pondFirst + ((plan.pondMost - plan.pondFirst) * t).roundToInt()
        val snailsMost = if (n < plan.snailFrom) 0 else plan.snailsFirst + ((plan.snailsMost - plan.snailsFirst) * t).roundToInt()
        val gliding = n >= plan.movingFrom && t >= 0.2f
        // Calmer stages have more plain ground between the obstacles.
        val calm = (28 - 22 * t).roundToInt()
        val ground = ArrayList<Int>(length + 16)
        val ledges = ArrayList<Ledge>()
        val snails = ArrayList<Snail>()
        // Columns where a flag may not stand: under or next to a plank, or where a snail crawls.
        val busy = HashSet<Int>()
        var h = 2
        fun flat(count: Int) = repeat(count) { ground += h }
        fun land(extra: Int = 0) = flat(plan.landing + extra + random.nextInt(2))
        flat(6)
        val end = length - 8
        while (ground.size < end) {
            if (random.nextInt(100) < calm) {
                flat(2 + random.nextInt(3))
                continue
            }
            val roll = random.nextInt(100)
            when {
                // A pond, landing at the same height or one lower.
                roll < 20 -> {
                    val w = 1 + random.nextInt(pondMost)
                    repeat(w) { ground += 0 }
                    if (h > 1 && random.nextInt(3) == 0) h--
                    land()
                }
                // A step up or down.
                roll < 36 -> {
                    val up = h < MAX_GROUND && (h <= 1 || random.nextBoolean())
                    val size = if (up) 1 + (if (plan.stepMost > 1 && random.nextFloat() < 0.3f + t * 0.5f) 1 else 0) else 1 + random.nextInt(2)
                    h = if (up) min(MAX_GROUND, h + size) else max(1, h - size)
                    land()
                }
                // A row of pillars standing in water.
                roll < 50 -> {
                    val count = 2 + random.nextInt(2) + (t * 3).roundToInt()
                    for (k in 0 until count) {
                        repeat(plan.pillarGaps.random(random)) { ground += 0 }
                        flat(plan.pillarWidths.random(random))
                    }
                    repeat(plan.pillarGaps.random(random)) { ground += 0 }
                    land()
                }
                // A wide pond with a gliding plank to ride across.
                roll < 62 && gliding -> {
                    val w = plan.movingPond.random(random)
                    val start = ground.size
                    repeat(w) { ground += 0 }
                    ledges += Ledge(start, h, 2, travel = w - 2f, period = plan.movingPeriod, rest = plan.movingRest)
                    for (c in start - 1..start + w) busy += c
                    land(1)
                }
                // A wider pond with a still plank to stop on halfway, one tile above the ground.
                roll < 70 -> {
                    val a = 1 + random.nextInt(min(2, pondMost))
                    val plank = 2 + random.nextInt(2)
                    val b = 1 + random.nextInt(min(2, pondMost))
                    val col = ground.size + a
                    repeat(a + plank + b) { ground += 0 }
                    ledges += Ledge(col, h + 1, plank)
                    land()
                }
                // A plank to climb onto over flat ground, just for the view.
                roll < 76 && h + 2 < ROWS - 1 -> {
                    val col = ground.size + 1
                    val plank = 2 + random.nextInt(2)
                    ledges += Ledge(col, h + 2, plank)
                    for (c in col until col + plank) busy += c
                    flat(plank + 2)
                }
                // A snail crawling on a stretch of flat ground.
                roll < 92 && snails.size < snailsMost -> {
                    val count = 6 + random.nextInt(2)
                    val start = ground.size
                    flat(count)
                    snails += Snail(start + 1f, start + count - 2f, h, plan.snailPeriod.random(random))
                    for (c in start - 1..start + count) busy += c
                    land(-1)
                }
                else -> flat(2 + random.nextInt(2))
            }
        }
        flat(max(8, length + 8 - ground.size))
        val g = ground.toIntArray()
        val goal = g.size - 4
        // Flags on flat, solid ground, about [flagEvery] columns apart, never too near the cottage.
        val flags = ArrayList<Int>()
        var c = START_COL + plan.flagEvery
        while (c < goal - 5) {
            val fits = g[c] > 0 && g[c - 1] == g[c] && g[c + 1] == g[c] && c !in busy
            if (fits) {
                flags += c
                c += plan.flagEvery
            } else c++
        }
        return Stage(g, ledges, snails, flags.toIntArray(), goal, themeOf(n))
    }

    /** Asks for a jump: it happens as soon as the cat stands on something (or just stepped off it). */
    fun jump(d: Difficulty, run: PlatformsRun) {
        if (run.busy) return
        run.jumpBuffer = feel(d).buffer
    }

    /**
     * One tick: a gliding plank carries the cat, the cat walks with the held buttons, jumps, falls
     * and lands; the snails crawl; and whatever the cat now touches happens (a flag, a fright, the
     * cottage).
     */
    fun step(s: PlatformsState, stage: Stage, run: PlatformsRun, pauseTicks: Int = ticksOf(RECOVER_MS), cheerTicks: Int = ticksOf(CHEER_MS)): PlatformsState {
        run.event = PlatformsEvent.NONE
        if (s.over) return s
        val before = run.tick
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
        // A gliding plank carries whoever stands on it.
        if (run.onGround && run.riding >= 0) {
            val l = stage.ledges[run.riding]
            if (l.moving) moveX(stage, run, l.left(run.tick) - l.left(before))
        }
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
        if (run.onGround) {
            val top = surfaceUnder(stage, run.x, run.y, run.tick)
            if (top < 0 || run.y - top > 0.01f) {
                run.onGround = false
                run.riding = -1
            } else run.riding = ledgeUnder(stage, run.x, run.y, run.tick)
        }
        if (run.onGround) run.coyote = f.coyote else if (run.coyote > 0) run.coyote--
        if (run.jumpBuffer > 0) {
            if (run.onGround || run.coyote > 0) {
                run.vy = JUMP_SPEED
                run.onGround = false
                run.riding = -1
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
        val col = respawnCol(s, stage).coerceIn(0, stage.columns - 1)
        run.x = col + 0.15f
        run.y = stage.groundAt(col).toFloat()
        run.vy = 0f
        run.onGround = true
        run.riding = -1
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

    /**
     * The highest surface (ground or plank) at or below height [y] under a cat whose left end is at
     * [x], at [tick] (gliding planks move), or -1 when there is only water below.
     */
    fun surfaceUnder(stage: Stage, x: Float, y: Float, tick: Int = 0): Float {
        var best = -1f
        val from = floor(x + EPS).toInt()
        val to = floor(x + WIDTH - EPS).toInt()
        for (c in from..to) {
            val top = stage.groundAt(c).toFloat()
            if (top > 0 && top <= y + EPS && top > best) best = top
        }
        for (l in stage.ledges) {
            val lx = l.left(tick)
            if (x + WIDTH - EPS > lx && x + EPS < lx + l.length && l.top <= y + EPS && l.top > best) best = l.top.toFloat()
        }
        return best
    }

    /** The plank whose top is the surface under the cat (see [surfaceUnder]), or -1 when it is the ground. */
    fun ledgeUnder(stage: Stage, x: Float, y: Float, tick: Int): Int {
        val top = surfaceUnder(stage, x, y, tick)
        if (top < 0) return -1
        val from = floor(x + EPS).toInt()
        val to = floor(x + WIDTH - EPS).toInt()
        for (c in from..to) if (stage.groundAt(c).toFloat() == top) return -1
        for (i in stage.ledges.indices) {
            val l = stage.ledges[i]
            val lx = l.left(tick)
            if (l.top.toFloat() == top && x + WIDTH - EPS > lx && x + EPS < lx + l.length) return i
        }
        return -1
    }

    /** Falls (or rises) one tick and lands on whatever is below. Planks are only stood on from above. */
    private fun moveY(stage: Stage, run: PlatformsRun) {
        run.vy = max(run.vy - GRAVITY, -MAX_FALL)
        val ny = run.y + run.vy
        if (run.vy <= 0) {
            val top = surfaceUnder(stage, run.x, run.y, run.tick)
            if (top >= 0 && ny <= top) {
                run.y = top
                run.vy = 0f
                run.onGround = true
                run.riding = ledgeUnder(stage, run.x, run.y, run.tick)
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
        if (run.onGround && run.riding < 0 && run.centerX >= stage.goal + 0.5f) {
            run.cheering = cheerTicks.coerceAtLeast(1)
            run.event = PlatformsEvent.HOME
            return s.copy(cleared = s.cleared + 1, hearts = (s.hearts + 1).coerceAtMost(s.maxHearts), checkpoint = 0)
        }
        if (run.onGround && run.riding < 0) {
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
        run.riding = -1
        return s.copy(hearts = s.hearts - 1)
    }

    /** The size of a snail, in tiles, and the bit at each end (the tip of the shell, the feelers) that doesn't count. */
    const val SNAIL_LENGTH = 0.9f
    const val SNAIL_HEIGHT = 0.6f
    private const val SNAIL_SHELL_GAP = 0.08f

    /** Ticks in [millis] of game time. */
    fun ticksOf(millis: Long): Int = ((millis + TICK_MS - 1) / TICK_MS).toInt()
}
