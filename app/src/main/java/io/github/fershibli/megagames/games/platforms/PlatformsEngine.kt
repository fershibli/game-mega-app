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
    /** The lost cat of this stage was already found (it doesn't come back after a fright). */
    val foundCat: Boolean = false,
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
 * Something lying on the stage at column [x], standing on height [top]: a timed power-up
 * ([Platforms.CLIMB], [Platforms.DOUBLE], [Platforms.STOMP]) or a lost cat ([Platforms.LOST_CAT]).
 */
class Pickup(val x: Float, val top: Int, val kind: Int)

/**
 * A cat toy wand hanging from a branch at ([pivotX], [pivotY]): a string [length] tiles long with
 * feathers at its tip, swinging [amplitude] radians to each side, a full swing in [period] ticks.
 * The cat holds on to the feathers and lets go with a jump.
 */
class Swing(val pivotX: Float, val pivotY: Float, val length: Float, val amplitude: Float, val period: Int) {
    fun angle(tick: Float): Float = amplitude * kotlin.math.sin(2f * Math.PI.toFloat() * tick / period)
    fun tipX(tick: Float): Float = pivotX + length * kotlin.math.sin(angle(tick))
    fun tipY(tick: Float): Float = pivotY - length * kotlin.math.cos(angle(tick))
}

/**
 * One stage: the height of the ground in each column ([ground]; 0 is a pond), the planks and the
 * snails, the [flags] that keep the cat's place, the column of the cottage ([goal]) and its
 * scenery ([theme], one of [Platforms.THEMES]). The power-ups and the lost cat ([pickups]), the toy
 * wands ([swings]) and how tall the stage is ([rows]: a mountain is climbed upwards) come with
 * some stages. [flagTops] is the height each flag stands on (its ground, or a plank on a mountain),
 * [goalTop] the floor of the cottage and [lostBreed] the coat of the lost cat, if there is one.
 */
class Stage(
    val ground: IntArray,
    val ledges: List<Ledge>,
    val snails: List<Snail>,
    val flags: IntArray,
    val goal: Int,
    val theme: Int = 0,
    val pickups: List<Pickup> = emptyList(),
    val swings: List<Swing> = emptyList(),
    val rows: Int = Platforms.ROWS,
    flagTops: IntArray? = null,
    goalTop: Int = -1,
    val lostBreed: Int = -1,
) {
    val columns get() = ground.size
    val flagTops: IntArray = flagTops ?: IntArray(flags.size) { groundAt(flags[it]) }
    val goalTop: Int = if (goalTop >= 0) goalTop else groundAt(goal)
    /** A mountain: climbed from bottom to top instead of crossed from left to right. */
    val tall get() = rows > Platforms.ROWS

    /** Height of the ground in column [col]; beyond either end there is a wall as high as the sky. */
    fun groundAt(col: Int): Int = if (col < 0 || col >= ground.size) rows else ground[col]

    fun isPond(col: Int) = col in ground.indices && ground[col] == 0

    /** The place of flag [col] in the order the cat meets them, or -1. */
    fun flagIndex(col: Int) = flags.indexOf(col)

    /** Height the flag at column [col] stands on (the ground beyond the stage if it has none). */
    fun flagTop(col: Int): Int = flagIndex(col).let { if (it >= 0) flagTops[it] else groundAt(col) }

    /** Left end of the cottage, in tiles: it is three tiles wide and its door is at [goal]. */
    val cottageLeft get() = goal - 1f

    /**
     * The roof of the cottage under the middle of the cat at [x] (in tiles), or -1 outside it: it
     * goes up in small steps from the eaves to the ridge, and a cat can walk on it.
     */
    fun roofTop(x: Float): Float {
        var best = -1f
        val wallTop = goalTop + COTTAGE_WALL
        for (k in 0 until ROOF_STEPS) {
            val x0 = cottageLeft - 3f / 12 + 2f * k / 12
            val x1 = x0 + (42f - 4f * k) / 12
            if (x >= x0 && x < x1) best = wallTop + (k + 1) * 2f / 12
        }
        return best
    }

    /** The chimney's mouth: from [chimneyFrom] to [chimneyTo] across, at height [chimneyTop]. */
    val chimneyFrom get() = cottageLeft + 26f / 12
    val chimneyTo get() = cottageLeft + 31f / 12
    val chimneyTop get() = goalTop + COTTAGE_WALL + 16f / 12

    private companion object {
        const val COTTAGE_WALL = 22f / 12
        const val ROOF_STEPS = 9
    }
}

/** What happened on the last tick, for the screen. */
enum class PlatformsEvent { NONE, JUMP, LAND, BUMP, SPLASH, FLAG, HOME, NEXT, OVER, POWER, RESCUE, STOMP, GRAB, CHIMNEY }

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
    /** The power-up the cat has ([Platforms.CLIMB], [Platforms.DOUBLE], [Platforms.STOMP]) or -1, and the ticks it has left. */
    var power: Int = -1,
    var powerTicks: Int = 0,
    /** Jumps made in the air since the last landing (a double jump allows one). */
    var airJumps: Int = 0,
    /** Going up a wall with the climbing paws. */
    var climbing: Boolean = false,
    /** Pickups taken since the last flag (they lie there again after a fright). */
    val taken: MutableSet<Int> = HashSet(),
    /** Snails squashed flat since the last flag. */
    val stomped: MutableSet<Int> = HashSet(),
    /** The toy wand the cat holds on to, or -1, and the ticks before it can catch one again. */
    var holding: Int = -1,
    var letGo: Int = 0,
    /** The cottage was entered through the chimney (the cat waves from the window). */
    var secret: Boolean = false,
) {
    val busy get() = recovering > 0 || cheering > 0
    val centerX get() = x + Platforms.WIDTH / 2

    /** A copy to try moves on without touching this one. */
    fun copyOf() = PlatformsRun(
        tick, x, y, vy, onGround, riding, coyote, jumpBuffer, facing, left, right, walkTo, walked, recovering, cheering, mishap, event,
        power, powerTicks, airJumps, climbing, HashSet(taken), HashSet(stomped), holding, letGo, secret,
    )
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
    /** Pickups: three power-ups that last a while, and a lost cat to take home. */
    const val CLIMB = 0
    const val DOUBLE = 1
    const val STOMP = 2
    const val LOST_CAT = 3
    /** Coats of cat: the first is the cat every game starts with, the others are found lost in the stages. */
    const val BREEDS = 8
    /**
     * With the climbing paws: the push up a wall that each press of Jump gives (about a tile), and
     * how fast the cat slides down while holding on. And how high a squashed snail bounces the cat.
     * All in tiles per tick.
     */
    const val WALL_HOP = 0.19f
    const val CLING_FALL = 0.03f
    const val BOUNCE = 0.12f
    /** Feathers this near the top of the cat (in tiles) can be caught. */
    const val GRAB = 0.6f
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

    /** Ticks a power-up lasts on level [d]: plenty for the stretch it is there for, a little less on harder levels. */
    fun powerTicks(d: Difficulty) = when (d) {
        Difficulty.EASY -> ticksOf(15_000)
        Difficulty.MEDIUM -> ticksOf(12_000)
        Difficulty.HARD, Difficulty.VERY_HARD -> ticksOf(10_000)
    }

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
        /** The pond that takes a double jump, the water between the pillars with snails asleep, the pond under a toy wand and its swing. */
        val doublePond: Int, val stompGap: Int, val swingPond: Int, val swingPeriod: Int,
        /** A mountain: how tall it is, how long its planks are and the widest gap between two of them. */
        val mountainRows: Int, val mountainPlank: IntRange, val mountainGap: Int,
    )

    private fun plan(d: Difficulty) = when (d) {
        Difficulty.EASY -> Plan(
            70, 120, 5, pondFirst = 1, pondMost = 2, stepMost = 1, pillarWidths = 2..2, pillarGaps = 1..1,
            movingFrom = Int.MAX_VALUE, movingPond = 0..0, movingPeriod = 0, movingRest = 0,
            flagEvery = 14, snailFrom = 1, snailsFirst = 1, snailsMost = 4, snailPeriod = 230..300, landing = 3,
            doublePond = 3, stompGap = 1, swingPond = 6, swingPeriod = 150, mountainRows = 36, mountainPlank = 4..4, mountainGap = 0,
        )
        Difficulty.MEDIUM -> Plan(
            90, 150, 6, pondFirst = 2, pondMost = 3, stepMost = 2, pillarWidths = 1..2, pillarGaps = 1..2,
            movingFrom = 1, movingPond = 5..5, movingPeriod = 150, movingRest = 30,
            flagEvery = 20, snailFrom = 0, snailsFirst = 2, snailsMost = 6, snailPeriod = 170..230, landing = 3,
            doublePond = 4, stompGap = 1, swingPond = 7, swingPeriod = 130, mountainRows = 46, mountainPlank = 3..4, mountainGap = 1,
        )
        Difficulty.HARD, Difficulty.VERY_HARD -> Plan(
            110, 180, 7, pondFirst = 3, pondMost = 3, stepMost = 2, pillarWidths = 1..1, pillarGaps = 2..2,
            movingFrom = 0, movingPond = 6..7, movingPeriod = 110, movingRest = 18,
            flagEvery = 28, snailFrom = 0, snailsFirst = 3, snailsMost = 8, snailPeriod = 120..170, landing = 2,
            doublePond = 4, stompGap = 2, swingPond = 8, swingPeriod = 110, mountainRows = 56, mountainPlank = 2..3, mountainGap = 1,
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

    /** Whether stage [n] is a mountain, climbed upwards: every other stage among the rocks, from the eleventh on. */
    fun isMountain(n: Int) = Math.floorMod(n, 12) == 10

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
        return PlatformsRun(x = col + 0.15f, y = respawnTop(stage, col).toFloat())
    }

    /** The height the cat stands on when it comes back to column [col]: its flag, or the ground. */
    fun respawnTop(stage: Stage, col: Int): Int = if (stage.flagIndex(col) >= 0) stage.flagTop(col) else stage.groundAt(col)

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
        if (isMountain(n)) return mountain(d, seed, n)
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
        val pickups = ArrayList<Pickup>()
        val swings = ArrayList<Swing>()
        // Flags that must stand right before a stretch that needs a power-up or a toy wand.
        val forced = ArrayList<Int>()
        // One power-up stretch from the second stage on (taking turns: climbing, double jump,
        // squashing snails), one toy wand over a long pond from the third, and now and then a lost cat.
        var powerAt = if (n >= 1) (length * 0.3f).roundToInt() else Int.MAX_VALUE
        var swingAt = if (n >= 2) (length * 0.62f).roundToInt() else Int.MAX_VALUE
        var catAt = if (n >= 1 && random.nextInt(3) == 0) (length * (0.15f + random.nextFloat() * 0.7f)).roundToInt() else Int.MAX_VALUE
        val lostBreed = if (catAt < Int.MAX_VALUE) 1 + random.nextInt(BREEDS - 1) else -1
        var h = 2
        fun flat(count: Int) = repeat(count) { ground += h }
        fun land(extra: Int = 0) = flat(plan.landing + extra + random.nextInt(2))
        flat(6)
        val end = length - 8
        // A flat stretch with a flag in its middle, then the pickup of [kind] two columns on.
        fun leadIn(kind: Int) {
            val start = ground.size
            flat(5)
            forced += start + 1
            pickups += Pickup(start + 3.15f, h, kind)
            for (c in start - 1..start + 5) busy += c
        }
        while (ground.size < end) {
            if (ground.size >= powerAt) {
                powerAt = Int.MAX_VALUE
                val kind = Math.floorMod(n - 1, 3)
                if (kind == CLIMB && h > ROWS - 5) {
                    h = ROWS - 5
                    land()
                }
                leadIn(kind)
                val start = ground.size
                when (kind) {
                    // A wall three tiles higher than the ground: too high to jump, it takes the climbing paws.
                    CLIMB -> {
                        val top = h + 3
                        repeat(3) { ground += top }
                        land()
                    }
                    // A pond wider than one jump goes: it takes a second jump in the air.
                    DOUBLE -> {
                        repeat(plan.doublePond) { ground += 0 }
                        land(1)
                    }
                    // Pillars in the water, each with a snail asleep on it: the only way across is to land on them.
                    else -> {
                        repeat(3) {
                            repeat(plan.stompGap) { ground += 0 }
                            snails += Snail(ground.size + 0.05f, ground.size + 0.05f, h, 0)
                            flat(1)
                        }
                        repeat(plan.stompGap) { ground += 0 }
                        land(1)
                    }
                }
                for (c in start..ground.size) busy += c
                continue
            }
            if (ground.size >= swingAt) {
                swingAt = Int.MAX_VALUE
                // A long pond with a toy wand swinging over it, its feathers over each bank at the ends of a swing.
                if (h != 2) {
                    h = 2
                    land()
                }
                val lead = ground.size
                flat(4)
                forced += lead + 1
                val start = ground.size
                val w = plan.swingPond
                repeat(w) { ground += 0 }
                val reach = w / 2f + 1f
                val drop = 4f
                swings += Swing(start + w / 2f, h + 6.5f, kotlin.math.sqrt(reach * reach + drop * drop), kotlin.math.atan2(reach, drop), plan.swingPeriod)
                for (c in lead - 1..ground.size + 1) busy += c
                land(2)
                continue
            }
            if (ground.size >= catAt && h + 2 < ROWS - 1) {
                catAt = Int.MAX_VALUE
                // A lost cat waiting on a plank over the ground: one jump off the way.
                val col = ground.size + 1
                ledges += Ledge(col, h + 2, 3)
                pickups += Pickup(col + 1.1f, h + 2, LOST_CAT)
                for (c in col until col + 3) busy += c
                flat(5)
                continue
            }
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
        val flags = ArrayList<Int>(forced)
        var c = START_COL + plan.flagEvery
        while (c < goal - 5) {
            val fits = g[c] > 0 && g[c - 1] == g[c] && g[c + 1] == g[c] && c !in busy && forced.none { kotlin.math.abs(it - c) < 6 }
            if (fits) {
                flags += c
                c += plan.flagEvery
            } else c++
        }
        flags.sort()
        return Stage(g, ledges, snails, flags.toIntArray(), goal, themeOf(n), pickups, swings, lostBreed = lostBreed)
    }

    /**
     * A mountain stage, climbed upwards: rock walls on both sides, a little ground at the foot, and
     * planks going up two tiles at a time, zigzagging from side to side, to a wide ledge at the top
     * with the cottage. A flag stands on every fifth plank. Falling only takes the cat down to a
     * lower plank: there is no water here.
     */
    private fun mountain(d: Difficulty, seed: Long, n: Int): Stage {
        val plan = plan(d)
        val random = Random(seed * 1_000_003L + n * 7_919L + 41)
        val width = 18
        val rows = plan.mountainRows
        val ground = IntArray(width) { if (it == 0 || it == width - 1) rows else 1 }
        val ledges = ArrayList<Ledge>()
        val flags = ArrayList<Int>()
        val flagTops = ArrayList<Int>()
        var top = 3
        var len = plan.mountainPlank.random(random)
        var col = 2
        var dir = 1
        var count = 0
        val topLedge = rows - 6
        while (top < topLedge) {
            ledges += Ledge(col, top, len)
            count++
            if (count % 5 == 0) {
                val f = col + len / 2
                if (f !in flags) {
                    flags += f
                    flagTops += top
                }
            }
            val next = plan.mountainPlank.random(random)
            val gap = random.nextInt(plan.mountainGap + 1)
            var nc = if (dir > 0) col + len + gap else col - next - gap
            if (nc < 1 || nc + next > width - 1) {
                dir = -dir
                nc = if (dir > 0) col + len + gap else col - next - gap
            }
            col = nc.coerceIn(1, width - 1 - next)
            len = next
            top += 2
        }
        ledges += Ledge(1, top, width - 2)
        val goal = width / 2 + 2
        return Stage(ground, ledges, emptyList(), flags.toIntArray(), goal, ROCKS, rows = rows, flagTops = flagTops.toIntArray(), goalTop = top)
    }

    /** Asks for a jump: it happens as soon as the cat stands on something (or just stepped off it). */
    fun jump(d: Difficulty, run: PlatformsRun) {
        if (run.busy) return
        run.jumpBuffer = feel(d).buffer
    }

    /**
     * One tick: a gliding plank carries the cat, the cat walks with the held buttons (or climbs a
     * wall with the climbing paws, or swings on a toy wand), jumps, falls and lands; the snails
     * crawl; and whatever the cat now touches happens (a pickup, a flag, a fright, the cottage, the
     * chimney).
     */
    fun step(s: PlatformsState, stage: Stage, run: PlatformsRun, pauseTicks: Int = ticksOf(RECOVER_MS), cheerTicks: Int = ticksOf(CHEER_MS)): PlatformsState {
        run.event = PlatformsEvent.NONE
        if (s.over) return s
        val before = run.tick
        run.tick++
        if (run.cheering > 0) {
            if (--run.cheering > 0) return s
            // On to the next stage, from its start.
            val next = s.copy(stage = s.stage + 1, checkpoint = 0, foundCat = false)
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
        val startY = run.y
        if (run.powerTicks > 0 && --run.powerTicks == 0) {
            run.power = -1
            run.climbing = false
        }
        if (run.letGo > 0) run.letGo--
        // Holding on to a toy wand: the cat goes with the feathers until a jump lets go.
        if (run.holding >= 0) {
            val w = stage.swings[run.holding]
            val t = run.tick.toFloat()
            run.facing = if (w.tipX(t) >= w.tipX(t - 1)) 1 else -1
            if (run.jumpBuffer > 0) {
                run.holding = -1
                run.letGo = LET_GO_TICKS
                run.jumpBuffer = 0
                run.vy = JUMP_SPEED * 0.75f
                run.event = PlatformsEvent.JUMP
            } else {
                run.x = (w.tipX(t) - WIDTH / 2).coerceIn(0f, stage.columns - WIDTH)
                run.y = w.tipY(t) - HEIGHT
                run.vy = 0f
                run.onGround = false
                return settle(s, stage, run, f, startY, pauseTicks, cheerTicks)
            }
        }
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
        val wasClimbing = run.climbing
        run.climbing = false
        if (dir != 0) {
            run.facing = dir
            run.walked++
            moveX(stage, run, dir * f.walk)
            if (!run.walkTo.isNaN() && run.x > run.walkTo && run.onGround) run.x = run.walkTo
            // Walking up and down the steps of the roof.
            if (run.onGround && run.riding == ROOF) {
                val roof = stage.roofTop(run.centerX)
                if (roof > run.y && roof - run.y <= ROOF_STEP + EPS) run.y = roof
            }
        }
        // Standing, stepping off an edge, jumping.
        if (run.onGround) {
            val top = surfaceUnder(stage, run.x, run.y, run.tick)
            if (top < 0 || run.y - top > ROOF_STEP + EPS || (run.riding != ROOF && run.y - top > 0.01f)) {
                run.onGround = false
                run.riding = -1
            } else {
                run.y = top
                run.riding = ledgeUnder(stage, run.x, run.y, run.tick)
            }
        }
        // With the climbing paws, the cat in the air holds on to a wall too high to jump that it
        // faces, sliding down slowly; once its feet are over the top it steps onto it.
        if (!run.onGround && run.power == CLIMB && run.holding < 0) {
            val top = wallAhead(stage, run)
            if (top > run.y + EPS) run.climbing = true
            else if (top >= 0 && wasClimbing) moveX(stage, run, run.facing * f.walk)
        }
        if (run.onGround) {
            run.coyote = f.coyote
            run.airJumps = 0
        } else if (run.coyote > 0) run.coyote--
        if (run.jumpBuffer > 0) {
            if (run.onGround || run.coyote > 0) {
                run.vy = JUMP_SPEED
                run.onGround = false
                run.riding = -1
                run.coyote = 0
                run.jumpBuffer = 0
                run.event = PlatformsEvent.JUMP
            } else if (run.climbing) {
                // Holding on to the wall: each press of Jump takes the cat a little higher up it.
                run.vy = WALL_HOP
                run.jumpBuffer = 0
                run.event = PlatformsEvent.JUMP
            } else if (run.power == DOUBLE && run.airJumps == 0) {
                // The second jump, in the air.
                run.vy = JUMP_SPEED
                run.airJumps = 1
                run.jumpBuffer = 0
                run.event = PlatformsEvent.JUMP
            } else run.jumpBuffer--
        }
        if (!run.onGround) moveY(stage, run, if (run.climbing) CLING_FALL else MAX_FALL)
        return settle(s, stage, run, f, startY, pauseTicks, cheerTicks)
    }

    /**
     * The height of the wall right in front of the cat (the way it faces), when the cat touches it
     * and it stands inside the stage; -1 otherwise.
     */
    private fun wallAhead(stage: Stage, run: PlatformsRun): Int {
        val col = if (run.facing > 0) floor(run.x + WIDTH + 0.02f).toInt() else floor(run.x - 0.02f).toInt()
        if (col !in 0 until stage.columns) return -1
        val gap = if (run.facing > 0) col - (run.x + WIDTH) else run.x - (col + 1)
        val top = stage.groundAt(col)
        return if (gap < 0.03f && top < stage.rows) top else -1
    }

    /** The cat back at its last flag (or the start), standing still. */
    private fun place(run: PlatformsRun, s: PlatformsState, stage: Stage) {
        val col = respawnCol(s, stage).coerceIn(0, stage.columns - 1)
        run.x = col + 0.15f
        run.y = respawnTop(stage, col).toFloat()
        run.vy = 0f
        run.onGround = true
        run.riding = -1
        run.coyote = 0
        run.jumpBuffer = 0
        run.facing = 1
        run.walkTo = Float.NaN
        run.power = -1
        run.powerTicks = 0
        run.airJumps = 0
        run.climbing = false
        run.taken.clear()
        run.stomped.clear()
        run.holding = -1
        run.letGo = 0
        run.secret = false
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
        val roof = stage.roofTop(x + WIDTH / 2)
        if (roof >= 0 && roof <= y + EPS && roof > best) best = roof
        return best
    }

    /** The plank whose top is the surface under the cat (see [surfaceUnder]), or -1 when it is the ground. */
    fun ledgeUnder(stage: Stage, x: Float, y: Float, tick: Int): Int {
        val top = surfaceUnder(stage, x, y, tick)
        if (top < 0) return -1
        val from = floor(x + EPS).toInt()
        val to = floor(x + WIDTH - EPS).toInt()
        for (c in from..to) if (stage.groundAt(c).toFloat() == top) return -1
        if (stage.roofTop(x + WIDTH / 2) == top) return ROOF
        for (i in stage.ledges.indices) {
            val l = stage.ledges[i]
            val lx = l.left(tick)
            if (l.top.toFloat() == top && x + WIDTH - EPS > lx && x + EPS < lx + l.length) return i
        }
        return -1
    }

    /** Falls (or rises) one tick, no faster than [maxFall], and lands on whatever is below. Planks are only stood on from above. */
    private fun moveY(stage: Stage, run: PlatformsRun, maxFall: Float) {
        run.vy = max(run.vy - GRAVITY, -maxFall)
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

    /**
     * What happens where the cat now is: the water, a snail (squashed with the stomping power when
     * it lands on it from above), a pickup, a toy wand to catch, the chimney, a flag or the cottage.
     */
    private fun settle(s: PlatformsState, stage: Stage, run: PlatformsRun, f: Feel, startY: Float, pauseTicks: Int, cheerTicks: Int): PlatformsState {
        if (run.y < WATER_LINE) return fright(s, run, PlatformsEvent.SPLASH, pauseTicks)
        for (i in stage.snails.indices) {
            if (i in run.stomped) continue
            val snail = stage.snails[i]
            val sx = snail.x(run.tick)
            val touches = run.x + WIDTH - f.margin > sx + SNAIL_SHELL_GAP && run.x + f.margin < sx + SNAIL_LENGTH - SNAIL_SHELL_GAP &&
                run.y < snail.top + SNAIL_HEIGHT - f.margin && run.y + HEIGHT > snail.top
            if (!touches) continue
            // With the stomping power a snail is squashed flat by any touch; landing on it bounces the cat a little.
            if (run.power == STOMP && run.holding < 0) {
                run.stomped += i
                if (startY >= snail.top + SNAIL_HEIGHT * 0.5f && run.vy <= 0f) {
                    run.vy = BOUNCE
                    run.y = max(run.y, snail.top.toFloat()) + 0.01f
                    run.onGround = false
                    run.riding = -1
                }
                run.event = PlatformsEvent.STOMP
                continue
            }
            return fright(s, run, PlatformsEvent.BUMP, pauseTicks)
        }
        var state = s
        for (i in stage.pickups.indices) {
            val p = stage.pickups[i]
            if (i in run.taken || (p.kind == LOST_CAT && s.foundCat)) continue
            val near = run.x + WIDTH > p.x && run.x < p.x + PICKUP_SIZE && run.y < p.top + PICKUP_SIZE && run.y + HEIGHT > p.top
            if (!near) continue
            run.taken += i
            if (p.kind == LOST_CAT) {
                run.event = PlatformsEvent.RESCUE
                state = state.copy(foundCat = true)
            } else {
                run.power = p.kind
                run.powerTicks = powerTicks(s.difficulty)
                run.airJumps = 0
                run.event = PlatformsEvent.POWER
            }
        }
        // Catching the feathers of a toy wand in the air.
        if (!run.onGround && run.holding < 0 && run.letGo == 0) {
            for (i in stage.swings.indices) {
                val w = stage.swings[i]
                val t = run.tick.toFloat()
                if (kotlin.math.abs(w.tipX(t) - run.centerX) < GRAB && kotlin.math.abs(w.tipY(t) - (run.y + HEIGHT)) < GRAB) {
                    run.holding = i
                    run.vy = 0f
                    run.airJumps = 0
                    run.event = PlatformsEvent.GRAB
                    break
                }
            }
        }
        // Dropping into the chimney: the cat comes out at the window, and every heart is back.
        val top = stage.chimneyTop
        if (!run.onGround && run.vy < 0f && startY >= top && run.y < top && run.centerX >= stage.chimneyFrom && run.centerX <= stage.chimneyTo) {
            run.cheering = cheerTicks.coerceAtLeast(1)
            run.secret = true
            run.event = PlatformsEvent.CHIMNEY
            return state.copy(cleared = state.cleared + 1, hearts = state.maxHearts, checkpoint = 0)
        }
        val standing = run.onGround && (run.riding < 0 || !stage.ledges[run.riding].moving)
        if (standing && run.riding != ROOF && kotlin.math.abs(run.y - stage.goalTop) < EPS && run.centerX >= stage.goal + 0.5f) {
            run.cheering = cheerTicks.coerceAtLeast(1)
            run.event = PlatformsEvent.HOME
            return state.copy(cleared = state.cleared + 1, hearts = (state.hearts + 1).coerceAtMost(state.maxHearts), checkpoint = 0)
        }
        if (standing && run.riding != ROOF) {
            val reached = stage.flagIndex(state.checkpoint)
            for (i in stage.flags.indices) {
                val flag = stage.flags[i]
                val there = if (stage.tall) kotlin.math.abs(run.centerX - (flag + 0.5f)) < 2.5f else run.centerX >= flag + 0.5f
                if (i > reached && there && kotlin.math.abs(stage.flagTops[i] - run.y) < EPS) {
                    run.event = PlatformsEvent.FLAG
                    return state.copy(checkpoint = flag)
                }
            }
        }
        return state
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
        run.holding = -1
        run.climbing = false
        return s.copy(hearts = s.hearts - 1)
    }

    /** The cat stands on the roof (not a plank): [PlatformsRun.riding]. */
    const val ROOF = -2
    /** The steps of the roof, which the cat walks up without jumping. */
    private const val ROOF_STEP = 2f / 12
    /** Ticks after letting go of a toy wand before the cat can catch one again. */
    private const val LET_GO_TICKS = 18
    /** The size of a pickup, in tiles. */
    const val PICKUP_SIZE = 0.7f

    /** The size of a snail, in tiles, and the bit at each end (the tip of the shell, the feelers) that doesn't count. */
    const val SNAIL_LENGTH = 0.9f
    const val SNAIL_HEIGHT = 0.6f
    private const val SNAIL_SHELL_GAP = 0.08f

    /** Ticks in [millis] of game time. */
    fun ticksOf(millis: Long): Int = ((millis + TICK_MS - 1) / TICK_MS).toInt()
}
