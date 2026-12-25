package io.github.fershibli.megagames.games.waterrings

import io.github.fershibli.megagames.core.Difficulty
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * A peg standing in the tank: a thin rod from its [tip] down to its [base], where a plaque holds it
 * to the back of the tank. The plaque shows how many [points] each ring on this peg is worth: a
 * round one with one dot, a long one with two, a crown with three. Coordinates are those of the
 * tank (1 wide, y downwards).
 */
@Serializable
data class RingPeg(val x: Float, val tip: Float, val base: Float, val points: Int = 1)

/**
 * What is kept between sessions: the pegs of this game and which peg holds each ring ([onPeg],
 * -1 for a loose ring). The water and the loose rings are not saved: a game opened again starts
 * with the loose rings resting on the bottom, and the rings already on a peg stay there.
 */
@Serializable
data class WaterRingsState(
    val difficulty: Difficulty,
    val seed: Long,
    val pegs: List<RingPeg>,
    val onPeg: List<Int>,
    /** Presses of the pumps so far. */
    val pumps: Int = 0,
    /** The best game of this level before this one: its points (0: none yet) and its presses. */
    val bestPoints: Int = 0,
    val bestPumps: Int = 0,
    /** The lesson's tank: it never ends by itself. */
    val lesson: Boolean = false,
) {
    val rings: Int get() = onPeg.size
    val placed: Int get() = onPeg.count { it >= 0 }
    val done: Boolean get() = onPeg.all { it >= 0 }
    fun ringsOn(peg: Int): Int = onPeg.count { it == peg }
    /** Points of the rings on the pegs: each ring is worth what its peg's plaque shows. */
    val points: Int get() = onPeg.sumOf { if (it >= 0) pegs[it].points else 0 }
    /** The most points this tank can give: the pegs worth most filled first. */
    val maxPoints: Int get() = WaterRings.maxPoints(pegs, rings)
}

/**
 * The rules of the water rings: a tank of water with rings at the bottom and pegs at random
 * places. Two pumps at the bottom corners push jets of water up; the jets stir the whole tank, the
 * rings ride the currents and sink slowly, and a ring that comes down flat over a peg slides onto it.
 * Nothing is lost and nothing hurries: a ring on a peg stays there.
 */
object WaterRings {
    /** The tank is 1 wide and this tall; y grows downwards. */
    const val HEIGHT = 1.5f
    /** The water's surface: above it there is a little air under the lid. */
    const val SURFACE = 0.07f
    /** Where the two pumps blow, near the bottom corners. */
    const val NOZZLE_Y = HEIGHT - 0.03f
    val NOZZLE_X = floatArrayOf(0.1f, 0.9f)
    const val LEFT = 0
    const val RIGHT = 1
    /** Half the width of a peg's rod, and the radius of its round mount. */
    const val ROD = 0.011f
    const val MOUNT = 0.024f
    /** How many rings a peg holds. There are fewer rings than places, so choosing the peg matters. */
    const val PER_PEG = 3

    fun rings(d: Difficulty): Int = pegs(d) * 2

    /** What the pegs of each level are worth; each tank deals them out at random. */
    fun values(d: Difficulty): List<Int> = when (d) {
        Difficulty.EASY -> listOf(1, 3)
        Difficulty.MEDIUM -> listOf(1, 2, 3)
        else -> listOf(1, 2, 2, 3)
    }

    /** The most points [rings] rings can give on [pegs]: the pegs worth most filled first. */
    fun maxPoints(pegs: List<RingPeg>, rings: Int): Int {
        var left = rings
        var total = 0
        for (p in pegs.sortedByDescending { it.points }) {
            val n = min(left, PER_PEG)
            total += n * p.points
            left -= n
        }
        return total
    }
    fun pegs(d: Difficulty): Int = when (d) {
        Difficulty.EASY -> 2
        Difficulty.MEDIUM -> 3
        else -> 4
    }

    /** Outer radius of a ring (seen from the front, its half width when it lies flat). */
    fun ringRadius(d: Difficulty): Float = when (d) {
        Difficulty.EASY -> 0.088f
        Difficulty.MEDIUM -> 0.078f
        else -> 0.07f
    }

    /** Half the thickness of a ring seen from the front (a flat ring looks like a thin ellipse). */
    fun ringThickness(d: Difficulty): Float = ringRadius(d) * 0.3f

    /** The hole of a ring: a peg goes through it when the ring comes down within this distance. */
    fun catchDistance(d: Difficulty): Float = ringRadius(d) * when (d) {
        Difficulty.EASY -> 0.62f
        Difficulty.MEDIUM -> 0.54f
        else -> 0.48f
    }

    /** How far from flat (radians) a ring may be and still go onto a peg. */
    fun catchTilt(d: Difficulty): Float = when (d) {
        Difficulty.EASY -> 0.8f
        Difficulty.MEDIUM -> 0.62f
        else -> 0.5f
    }

    /** A ring sinking just above a free peg drifts gently towards it: a lot on Easy, a little on Hard. */
    fun guide(d: Difficulty): Float = when (d) {
        Difficulty.EASY -> 2.2f
        Difficulty.MEDIUM -> 1.6f
        else -> 1f
    }

    fun rodLength(d: Difficulty): Float = when (d) {
        Difficulty.EASY -> 0.28f
        Difficulty.MEDIUM -> 0.24f
        else -> 0.2f
    }

    /** Seconds of play the computer may take to finish a tank before it is offered (see [newGame]). */
    const val CHECK_SECONDS = 420f

    /**
     * A new tank for [difficulty]. The pegs are placed at random from [seed], and every tank offered
     * has first been finished by the computer pumping on its own ([RingsBot]) with a ring on every
     * peg, so every peg can be reached, the one worth most included. A tank it could not finish
     * that way is drawn again.
     */
    fun newGame(difficulty: Difficulty, seed: Long, bestPoints: Int = 0, bestPumps: Int = 0): WaterRingsState {
        val random = Random(seed)
        repeat(30) {
            val state = WaterRingsState(difficulty, seed, layout(difficulty, random), List(rings(difficulty)) { -1 }, bestPoints = bestPoints, bestPumps = bestPumps)
            if (RingsBot.finish(state, CHECK_SECONDS, everyPeg = true) != null) return state
        }
        return WaterRingsState(difficulty, seed, fallback(difficulty), List(rings(difficulty)) { -1 }, bestPoints = bestPoints, bestPumps = bestPumps)
    }

    /**
     * Random pegs: spread from side to side with room between them for a ring to come down, each
     * standing at its own height, the mounts never on the bottom and the tips well under the surface.
     */
    fun layout(d: Difficulty, random: Random): List<RingPeg> {
        val n = pegs(d)
        val gap = 2 * ringRadius(d) + 0.05f
        val from = 0.2f
        val to = 0.8f
        val slack = (to - from) - gap * (n - 1)
        // Share the spare room out at random between the edges and the gaps.
        val parts = FloatArray(n + 1) { 0.2f + random.nextFloat() }
        val sum = parts.sum()
        var x = from + slack * parts[0] / sum
        val length = rodLength(d)
        val pegs = ArrayList<RingPeg>(n)
        for (i in 0 until n) {
            val base = HEIGHT * (0.6f + 0.3f * random.nextFloat())
            pegs += RingPeg(x, base - length, base)
            x += gap + slack * parts[i + 1] / sum
        }
        val points = values(d).shuffled(random)
        return pegs.mapIndexed { i, p -> p.copy(points = points[i]) }
    }

    /** A tidy row of pegs, used only if no random tank could be finished. */
    fun fallback(d: Difficulty): List<RingPeg> {
        val n = pegs(d)
        val length = rodLength(d)
        val points = values(d)
        return List(n) { i ->
            val base = HEIGHT * (if (i % 2 == 0) 0.7f else 0.62f)
            RingPeg(0.2f + 0.6f * (i + 0.5f) / n, base - length, base, points[i])
        }
    }

    /**
     * Where the water's surface lies when the pull is ([gx], [gy]): the level `c` such that the air,
     * the part of the tank where `-(x * gx + y * gy) > c`, keeps the same room as under the lid of
     * an upright tank. [scratch] (16 floats) is reused so nothing is created.
     */
    fun surfaceLevel(gx: Float, gy: Float, scratch: FloatArray): Float {
        val air = SURFACE * 1f
        // Height along "up" of each corner of the tank.
        val ux = -gx
        val uy = -gy
        val h0 = 0f
        val h1 = ux
        val h2 = ux + uy * HEIGHT
        val h3 = uy * HEIGHT
        var lo = minOf(minOf(h0, h1), minOf(h2, h3))
        var hi = maxOf(maxOf(h0, h1), maxOf(h2, h3))
        repeat(40) {
            val mid = (lo + hi) / 2
            if (areaAbove(mid, ux, uy, scratch) > air) lo = mid else hi = mid
        }
        return (lo + hi) / 2
    }

    /** Area of the tank where `x * ux + y * uy > c`, by clipping its rectangle (a polygon of up to 8 corners in [s]). */
    private fun areaAbove(c: Float, ux: Float, uy: Float, s: FloatArray): Float {
        var n = 0
        for (k in 0 until 4) {
            val ax = if (k == 1 || k == 2) 1f else 0f
            val ay = if (k >= 2) HEIGHT else 0f
            val bx = if (k == 0 || k == 1) 1f else 0f
            val by = if (k == 1 || k == 2) HEIGHT else 0f
            val da = ax * ux + ay * uy - c
            val db = bx * ux + by * uy - c
            if (da > 0f) {
                s[2 * n] = ax; s[2 * n + 1] = ay; n++
            }
            if ((da > 0f) != (db > 0f)) {
                val t = da / (da - db)
                s[2 * n] = ax + (bx - ax) * t; s[2 * n + 1] = ay + (by - ay) * t; n++
            }
        }
        var area = 0f
        for (k in 0 until n) {
            val j = (k + 1) % n
            area += s[2 * k] * s[2 * j + 1] - s[2 * j] * s[2 * k + 1]
        }
        return abs(area) / 2
    }

    /** The state after [ring] went onto [peg]. */
    fun hook(state: WaterRingsState, ring: Int, peg: Int): WaterRingsState =
        if (state.onPeg.getOrNull(ring) != -1 || peg !in state.pegs.indices) state
        else state.copy(onPeg = state.onPeg.toMutableList().also { it[ring] = peg })

    /**
     * Whether this finished game beats the best one of its level: more points, or as many points
     * with fewer presses.
     */
    fun beatsBest(state: WaterRingsState): Boolean =
        state.bestPoints == 0 || state.points > state.bestPoints || (state.points == state.bestPoints && state.pumps < state.bestPumps)
}

/**
 * The water, the rings and the bubbles while a tank is played. Nothing here is saved, and a step
 * creates no objects: every value lives in arrays made once.
 *
 * The water is not simulated cell by cell. Its movement at any point ([flow]) is the sum of a few
 * shapes that together look like the real thing: each jet is a plume that widens and slows as it
 * rises, and it turns the whole tank into a slow whirl (up along its side, across under the surface
 * and down the other side); a gentle, ever-changing stir makes the rings wobble. Each pump's
 * pressure builds while it is held and fades slowly after, so the water keeps moving for a moment.
 * The rings are a little heavier than water: they are dragged by the water around them, turned by
 * the difference of the currents at their two ends, and sink slowly, lying flat as they settle.
 */
class RingsTank(state: WaterRingsState, private val visuals: Boolean = true) {
    val difficulty = state.difficulty
    val pegs: List<RingPeg> = state.pegs
    val count = state.rings
    val radius = WaterRings.ringRadius(difficulty)
    val thickness = WaterRings.ringThickness(difficulty)
    private val catchDistance = WaterRings.catchDistance(difficulty)
    private val catchTilt = WaterRings.catchTilt(difficulty)
    private val guide = WaterRings.guide(difficulty)

    // The rings. [angle] turns the ring in the picture (0 = lying flat, seen as a thin ellipse).
    val x = FloatArray(count)
    val y = FloatArray(count)
    val vx = FloatArray(count)
    val vy = FloatArray(count)
    val angle = FloatArray(count)
    val spin = FloatArray(count)
    /** The peg each ring is on (-1: loose), and whether it is still sliding down that peg. */
    val peg = IntArray(count) { -1 }
    val sliding = BooleanArray(count)
    private val restY = FloatArray(count)
    private val onEachPeg = IntArray(pegs.size)

    /** The pumps: held or not, and the pressure each one gives (0 to 1). */
    val pressed = BooleanArray(2)
    val pressure = FloatArray(2)
    /** How strongly each pump's whirl still turns the tank: it builds and fades slower than the jet. */
    private val swirl = FloatArray(2)
    var presses = 0
        private set
    /** Seconds since the tank started moving. */
    var time = 0f
        private set

    /** Rings that went onto a peg since the screen last looked, read with [takeHooked]. */
    private val hookedQueue = IntArray(count)
    private var hookedCount = 0

    private val random = Random(state.seed xor 0x5EA5EAL)

    // Bubbles rising from the pumps, and specks floating in the water that show its movement.
    val bubbleX = FloatArray(BUBBLES)
    val bubbleY = FloatArray(BUBBLES)
    val bubbleSize = FloatArray(BUBBLES)
    val bubbleAlive = BooleanArray(BUBBLES)
    private val bubbleVx = FloatArray(BUBBLES)
    private val bubbleVy = FloatArray(BUBBLES)
    /** How far each bubble is through its wobble (it squashes and stretches as it rises). */
    val bubblePhase = FloatArray(BUBBLES)

    /**
     * Little waves running along the surface, only for the picture: a row of [WAVES] springs across
     * the surface (see [alongSurface]), each pulled back level and tugged by its neighbours, so a
     * splash spreads out both ways and dies away. Bubbles bursting at the surface and the phone
     * turning set them going. [waveHeight] is how far the water stands above level there.
     */
    val waveHeight = FloatArray(WAVES)
    private val waveSpeed = FloatArray(WAVES)
    private val waveNext = FloatArray(WAVES)

    /** Bubbles that just burst at the surface: where, how big, and for how long (seconds; below 0, none). */
    val popX = FloatArray(POPS)
    val popY = FloatArray(POPS)
    val popSize = FloatArray(POPS)
    val popAge = FloatArray(POPS) { -1f }
    private var nextPop = 0
    private val spawnDebt = FloatArray(2)
    val speckX = FloatArray(SPECKS)
    val speckY = FloatArray(SPECKS)

    // The water's movement at the point last asked of [flow].
    private var fu = 0f
    private var fv = 0f

    /**
     * Which way is down, as an angle from the bottom of the tank (radians, positive towards the
     * right wall): turning the phone turns the pull on the rings and bubbles. [gx] and [gy] are the
     * pull itself, and the water's surface lies across it, where [surfaceLevel] says (see [isAir]).
     */
    var tilt = 0f
        private set
    var gx = 0f
        private set
    var gy = 1f
        private set
    var surfaceLevel = -WaterRings.SURFACE
        private set
    private val corners = FloatArray(16)

    /**
     * The water's surface does not turn at once with the tank: it keeps its place for a moment, then
     * swings back level, past it and back again, smaller each time, as water does. [slosh] is how far
     * the surface still is from level (radians) and [sloshSpeed] how fast it swings; the surface lies
     * across ([ax], [ay]), at the angle [surfaceAngle], where [surfaceLevel] says.
     */
    var slosh = 0f
        private set
    var sloshSpeed = 0f
        private set
    var ax = 0f
        private set
    var ay = 1f
        private set
    val surfaceAngle: Float get() = tilt + slosh
    private var lastTilt = 0f

    /** Turns the pull to [angle] (see [tilt]): the rings start moving again, and the water follows with a swing. */
    fun tilt(angle: Float) {
        if (abs(angle - tilt) < 1e-4f) return
        tilt = angle
        gx = sin(angle)
        gy = cos(angle)
    }

    /** Places the surface across ([ax], [ay]) at [surfaceAngle], keeping the same room of air. */
    private fun placeSurface() {
        val a = surfaceAngle
        ax = sin(a)
        ay = cos(a)
        surfaceLevel = if (abs(ax) < 1e-6f && ay > 0f) -WaterRings.SURFACE else WaterRings.surfaceLevel(ax, ay, corners)
    }

    /** The swing of the water after the tank turned: the surface first stays where it was, then rocks back level. */
    private fun sway(dt: Float) {
        var turn = tilt - lastTilt
        if (turn > PI_F) turn -= 2 * PI_F
        if (turn < -PI_F) turn += 2 * PI_F
        lastTilt = tilt
        if (turn == 0f && slosh == 0f && sloshSpeed == 0f) return
        slosh = (slosh - turn).coerceIn(-MAX_SLOSH, MAX_SLOSH)
        sloshSpeed += (-SLOSH_SPRING * slosh - SLOSH_DAMP * sloshSpeed) * dt
        slosh = (slosh + sloshSpeed * dt).coerceIn(-MAX_SLOSH, MAX_SLOSH)
        if (abs(slosh) < 2e-4f && abs(sloshSpeed) < 2e-3f) {
            slosh = 0f
            sloshSpeed = 0f
        }
        placeSurface()
    }

    /** Where a point lies along the surface, from the middle of the tank: the place of its wave. */
    fun alongSurface(px: Float, py: Float): Float = (px - 0.5f) * ay - (py - WaterRings.HEIGHT / 2) * ax

    /** How far the water stands above level at [along] (see [alongSurface]), from the springs. */
    fun waveAt(along: Float): Float {
        val f = ((along + WAVE_REACH) / (2 * WAVE_REACH) * (WAVES - 1)).coerceIn(0f, WAVES - 1.001f)
        val i = f.toInt()
        val k = f - i
        return waveHeight[i] * (1 - k) + waveHeight[i + 1] * k
    }

    /** Sets the surface moving at [along]: a push up (or down, below 0) spread over a few springs. */
    private fun splash(along: Float, push: Float) {
        val f = (along + WAVE_REACH) / (2 * WAVE_REACH) * (WAVES - 1)
        val i = f.toInt()
        if (i < 1 || i >= WAVES - 2) return
        waveSpeed[i - 1] += push * 0.5f
        waveSpeed[i] += push
        waveSpeed[i + 1] += push * 0.5f
    }

    /** The surface's springs: each pulled back level, tugged by its neighbours, slowly calming down. */
    private fun ripple(dt: Float) {
        // Turning the phone shakes the surface a little, here and there along it.
        val turn = abs(wrap(tilt - waveTilt))
        waveTilt = tilt
        if (turn > 1e-3f) splash((random.nextFloat() - 0.5f) * 1.4f, (random.nextFloat() - 0.5f) * min(0.6f, turn * 6f))
        val steps = 4
        val h = dt / steps
        repeat(steps) {
            for (i in 0 until WAVES) {
                val left = waveHeight[if (i == 0) 1 else i - 1]
                val right = waveHeight[if (i == WAVES - 1) WAVES - 2 else i + 1]
                val pull = -WAVE_SPRING * waveHeight[i] + WAVE_TUG * (left + right - 2 * waveHeight[i]) - WAVE_CALM * waveSpeed[i]
                waveSpeed[i] += pull * h
                waveNext[i] = waveHeight[i] + waveSpeed[i] * h
            }
            for (i in 0 until WAVES) waveHeight[i] = waveNext[i].coerceIn(-MAX_WAVE, MAX_WAVE)
        }
        for (k in 0 until POPS) if (popAge[k] >= 0f) {
            popAge[k] += dt
            if (popAge[k] > POP_TIME) popAge[k] = -1f
        }
    }
    private var waveTilt = 0f

    /** True while the surface still has waves worth drawing smoothly. */
    private val rippling: Boolean
        get() {
            for (i in 0 until WAVES) if (abs(waveHeight[i]) > 0.0015f || abs(waveSpeed[i]) > 0.02f) return true
            for (k in 0 until POPS) if (popAge[k] >= 0f) return true
            return false
        }

    private fun wrap(a: Float): Float {
        var r = a
        while (r > PI_F) r -= 2 * PI_F
        while (r < -PI_F) r += 2 * PI_F
        return r
    }

    /** True above the water, in the little air left in the tank (it gathers wherever up is). */
    fun isAir(px: Float, py: Float): Boolean = -(px * ax + py * ay) > surfaceLevel

    init {
        // Rings already on a peg are stacked on it; the others rest side by side on the bottom.
        val loose = (0 until count).filter { state.onPeg[it] < 0 }
        // Spread from pump to pump, so the first press already lifts a ring.
        val spacing = min(2.6f * radius, 0.8f / max(1, loose.size - 1))
        for ((k, i) in loose.withIndex()) {
            x[i] = 0.5f + (k - (loose.size - 1) / 2f) * spacing
            y[i] = WaterRings.HEIGHT - thickness
        }
        for (i in 0 until count) {
            val p = state.onPeg[i]
            if (p >= 0 && p < pegs.size) {
                peg[i] = p
                restY[i] = restingY(p, onEachPeg[p]++)
                x[i] = pegs[p].x
                y[i] = restY[i]
            }
        }
        for (s in 0 until SPECKS) {
            speckX[s] = 0.04f + 0.92f * random.nextFloat()
            speckY[s] = WaterRings.SURFACE + 0.05f + (WaterRings.HEIGHT - WaterRings.SURFACE - 0.1f) * random.nextFloat()
        }
    }

    /** Where the [k]th ring of a peg comes to rest, counted from the mount up. */
    private fun restingY(p: Int, k: Int): Float = pegs[p].base - WaterRings.MOUNT * 0.7f - thickness - k * (2 * thickness + 0.004f)

    /** True while something still moves: a pump's pressure, a ring sinking or sliding. */
    val busy: Boolean
        get() {
            if (pressure[0] > 0.01f || pressure[1] > 0.01f || swirl[0] > 0.01f || swirl[1] > 0.01f || pressed[0] || pressed[1]) return true
            if (slosh != 0f || sloshSpeed != 0f || tilt != lastTilt) return true
            if (visuals && rippling) return true
            for (i in 0 until count) {
                if (sliding[i]) return true
                if (peg[i] < 0 && (abs(vx[i]) > 0.004f || abs(vy[i]) > 0.004f || abs(spin[i]) > 0.02f)) return true
            }
            return false
        }

    /** Presses or lets go of a pump. A new press gives a puff at once; holding keeps the pressure up. */
    fun press(side: Int, down: Boolean) {
        if (side !in 0..1 || pressed[side] == down) return
        pressed[side] = down
        if (down) {
            presses++
            pressure[side] = min(1f, pressure[side] + PUFF)
        }
    }

    /** Hands out the rings that went onto a peg since the last call, one at a time (-1: none left). */
    fun takeHooked(): Int {
        if (hookedCount == 0) return -1
        val r = hookedQueue[0]
        for (k in 1 until hookedCount) hookedQueue[k - 1] = hookedQueue[k]
        hookedCount--
        return r
    }

    /** Moves everything on by [dt] seconds, in small steps so fast currents stay smooth. */
    fun step(dt: Float) {
        val n = max(1, (dt / MAX_STEP).toInt() + if (dt % MAX_STEP > 1e-4f) 1 else 0)
        val h = dt / n
        repeat(n) { advance(h) }
    }

    private fun advance(dt: Float) {
        time += dt
        sway(dt)
        for (s in 0..1) {
            pressure[s] = if (pressed[s]) pressure[s] + (1f - pressure[s]) * min(1f, dt / BUILD) else pressure[s] * max(0f, 1f - dt / FADE)
            if (pressure[s] < 0.003f) pressure[s] = 0f
            swirl[s] += (pressure[s] - swirl[s]) * min(1f, dt / if (pressure[s] > swirl[s]) SWIRL_BUILD else SWIRL_FADE)
            if (swirl[s] < 0.003f) swirl[s] = 0f
        }
        for (i in 0 until count) {
            if (peg[i] >= 0) slide(i, dt) else swim(i, dt)
        }
        separate()
        if (visuals) {
            bubbles(dt)
            specks(dt)
            ripple(dt)
        }
    }

    /**
     * A ring on a peg goes along the rod to its place, lying flat: down to the plaque, or, with the
     * tank upside down, up to the round tip, which keeps it on. Lying on its side, it stays put.
     */
    private fun slide(i: Int, dt: Float) {
        val p = pegs[peg[i]]
        val to = when {
            gy > 0.15f -> restY[i]
            gy < -0.15f -> tipY(i)
            else -> y[i]
        }
        val dy = to - y[i]
        if (!sliding[i] && abs(dy) < 1e-4f) return
        sliding[i] = true
        x[i] += (p.x - x[i]) * min(1f, dt * 14f)
        angle[i] *= max(0f, 1f - dt * 9f)
        spin[i] = 0f
        val speed = min(abs(vy[i]) + dt * 1.2f * max(0.3f, abs(gy)), SLIDE_SPEED)
        val move = speed * dt
        if (abs(dy) <= move) {
            y[i] = to
            vy[i] = 0f
            x[i] = p.x
            angle[i] = 0f
            sliding[i] = false
        } else {
            vy[i] = if (dy > 0f) speed else -speed
            y[i] += vy[i] * dt
        }
    }

    /** Where ring [i] comes to rest against its peg's tip, with the tank upside down: the rings stack the other way. */
    private fun tipY(i: Int): Float {
        val p = peg[i]
        var above = 0
        for (j in 0 until count) if (j != i && peg[j] == p && restY[j] < restY[i]) above++
        return pegs[p].tip + 0.012f + thickness + above * (2 * thickness + 0.004f)
    }

    private fun swim(i: Int, dt: Float) {
        val r = radius
        val ca = cos(angle[i])
        val sa = sin(angle[i])
        // The water at the ring and at its two ends.
        flow(x[i], y[i])
        var u = fu
        var v = fv
        flow(x[i] - r * ca, y[i] - r * sa)
        val leftV = fv * ca - fu * sa
        flow(x[i] + r * ca, y[i] + r * sa)
        val rightV = fv * ca - fu * sa
        // A ring sinking just above a free peg drifts towards it.
        if (guide > 0f && gy > 0.5f && vy[i] > -0.02f) {
            val p = nearestFreePeg(x[i])
            if (p >= 0) {
                val g = pegs[p]
                val above = g.tip - y[i]
                val dx = g.x - x[i]
                if (above > 0f && above < 0.32f && abs(dx) < 2.6f * r) u += dx * guide * gy * (1f - above / 0.32f)
            }
        }
        vx[i] += ((u - vx[i]) * DRAG + SINK * DRAG * gx) * dt
        vy[i] += ((v - vy[i]) * DRAG + SINK * DRAG * gy) * dt
        // The difference of the currents across the ring turns it; it slowly settles flat (across the pull) as it sinks.
        val target = (rightV - leftV) / (2 * r) * TURN
        spin[i] += ((target - spin[i]) * SPIN_DRAG - FLATTEN * sin(2 * (angle[i] + tilt))) * dt
        angle[i] += spin[i] * dt
        if (angle[i] > PI_F / 2) angle[i] -= PI_F
        if (angle[i] < -PI_F / 2) angle[i] += PI_F

        val prevY = y[i]
        x[i] += vx[i] * dt
        y[i] += vy[i] * dt
        if (tryHook(i, prevY)) return
        bumpPegs(i)
        walls(i)
    }

    /** Half the width and half the height of ring [i] as seen from the front, turned as it is. */
    private fun halfWidth(i: Int): Float = radius * abs(cos(angle[i])) + thickness * abs(sin(angle[i]))
    private fun halfHeight(i: Int): Float = radius * abs(sin(angle[i])) + thickness * abs(cos(angle[i]))

    private fun walls(i: Int) {
        val hw = halfWidth(i)
        val hh = halfHeight(i)
        if (x[i] < hw) {
            x[i] = hw
            if (vx[i] < 0f) vx[i] *= -0.3f
        }
        if (x[i] > 1f - hw) {
            x[i] = 1f - hw
            if (vx[i] > 0f) vx[i] *= -0.3f
        }
        val floor = WaterRings.HEIGHT - hh
        if (y[i] > floor) {
            y[i] = floor
            if (vy[i] > 0f) vy[i] *= -0.15f
            vx[i] *= 0.9f
            // Lying on the bottom, a ring falls flat.
            if (gy > 0.3f) {
                angle[i] *= 0.9f
                spin[i] *= 0.7f
            }
        }
        if (y[i] < hh) {
            y[i] = hh
            if (vy[i] < 0f) vy[i] *= -0.15f
            vx[i] *= 0.9f
            if (gy < -0.3f) {
                angle[i] *= 0.9f
                spin[i] *= 0.7f
            }
        }
        // Against a side wall the tank leans on, a ring lies along the wall.
        if (abs(gx) > 0.3f && (x[i] <= hw + 1e-4f || x[i] >= 1f - hw - 1e-4f)) {
            val along = if (angle[i] >= 0f) PI_F / 2 else -PI_F / 2
            angle[i] += (along - angle[i]) * 0.1f
            spin[i] *= 0.7f
            vy[i] *= 0.9f
        }
        // Never into the air: the water's surface lies across the pull.
        val out = -(x[i] * ax + y[i] * ay) - (surfaceLevel - hh)
        if (out > 0f) {
            x[i] += ax * out
            y[i] += ay * out
            val up = -(vx[i] * ax + vy[i] * ay)
            if (up > 0f) {
                vx[i] += ax * up
                vy[i] += ay * up
            }
        }
    }

    private fun nearestFreePeg(at: Float): Int {
        var best = -1
        var bestD = Float.MAX_VALUE
        for (p in pegs.indices) {
            if (onEachPeg[p] >= WaterRings.PER_PEG) continue
            val d = abs(pegs[p].x - at)
            if (d < bestD) {
                bestD = d
                best = p
            }
        }
        return best
    }

    /** A ring coming down over a free peg, flat enough and close enough to its middle, goes onto it. */
    private fun tryHook(i: Int, prevY: Float): Boolean {
        if (vy[i] <= 0f) return false
        val a = abs(angle[i])
        if (a > catchTilt) return false
        for (p in pegs.indices) {
            val g = pegs[p]
            if (onEachPeg[p] >= WaterRings.PER_PEG) continue
            if (prevY > g.tip || y[i] < g.tip) continue
            if (abs(x[i] - g.x) > catchDistance) continue
            peg[i] = p
            sliding[i] = true
            restY[i] = restingY(p, onEachPeg[p]++)
            vx[i] = 0f
            vy[i] = min(vy[i], SLIDE_SPEED)
            if (hookedCount < hookedQueue.size) hookedQueue[hookedCount++] = i
            return true
        }
        return false
    }

    /** A loose ring can't pass through a peg: it is pushed to the side, and slips off a tip it lands on. */
    private fun bumpPegs(i: Int) {
        val hw = halfWidth(i)
        val hh = halfHeight(i)
        for (p in pegs.indices) {
            val g = pegs[p]
            if (y[i] + hh < g.tip || y[i] - hh > g.base + WaterRings.MOUNT) continue
            val dx = x[i] - g.x
            val reach = hw + WaterRings.ROD
            if (abs(dx) >= reach) continue
            // Over a free peg with the hole above the tip, the ring simply goes down onto it.
            if (y[i] < g.tip && abs(dx) <= catchDistance && abs(angle[i]) <= catchTilt && onEachPeg[p] < WaterRings.PER_PEG) continue
            val side = if (dx > 0f) 1f else if (dx < 0f) -1f else if (i % 2 == 0) 1f else -1f
            if (y[i] < g.tip) {
                // Resting on the tip: the ring tips over and slides off to one side.
                x[i] += side * min(reach - abs(dx), 0.5f * reach) * 0.25f
                vx[i] = vx[i] * 0.5f + side * 0.12f
                if (vy[i] > 0f) vy[i] *= 0.3f
                spin[i] += side * 0.25f
            } else {
                x[i] = g.x + side * reach
                if (vx[i] * side < 0f) vx[i] *= -0.25f
            }
        }
    }

    /** Loose rings don't pile into each other: overlapping ones are pushed gently apart. */
    private fun separate() {
        val reach = 1.5f * radius
        for (i in 0 until count) {
            if (peg[i] >= 0) continue
            for (j in i + 1 until count) {
                if (peg[j] >= 0) continue
                val dx = x[j] - x[i]
                val dy = (y[j] - y[i]) * 2f
                val d2 = dx * dx + dy * dy
                if (d2 >= reach * reach) continue
                val d = sqrt(d2)
                val push = (reach - d) * 0.25f
                val nx = if (d > 1e-5f) dx / d else if (i % 2 == 0) 1f else -1f
                val ny = if (d > 1e-5f) dy / d / 2f else 0f
                x[i] -= nx * push
                x[j] += nx * push
                y[i] -= ny * push
                y[j] += ny * push
            }
        }
    }

    /**
     * The water's movement at ([px], [py]), left in [fu] and [fv]: the two jets, the whirl each one
     * makes in the tank, and a gentle stir that never stops.
     */
    /**
     * The horizontal current pump [side] alone would make at ([px], [py]) at full pressure. The
     * computer uses it to know which way a puff sends a ring.
     */
    fun sideways(side: Int, px: Float, py: Float): Float {
        val keep0 = pressure[0]
        val keep1 = pressure[1]
        val swirl0 = swirl[0]
        val swirl1 = swirl[1]
        pressure[0] = if (side == 0) 1f else 0f
        pressure[1] = if (side == 1) 1f else 0f
        swirl[0] = pressure[0]
        swirl[1] = pressure[1]
        flow(px, py)
        pressure[0] = keep0
        pressure[1] = keep1
        swirl[0] = swirl0
        swirl[1] = swirl1
        return fu
    }

    private fun flow(px: Float, py: Float) {
        var u = 0f
        var v = 0f
        var total = 0f
        for (s in 0..1) {
            val pr = pressure[s]
            val sw = swirl[s]
            if (pr <= 0f && sw <= 0f) continue
            total += pr + sw
            val dirX = if (s == 0) JET_SIN else -JET_SIN
            val dirY = -JET_COS
            val rx = px - WaterRings.NOZZLE_X[s]
            val ry = py - WaterRings.NOZZLE_Y
            val along = rx * dirX + ry * dirY
            if (pr > 0f && along > -0.03f) {
                val across = -rx * dirY + ry * dirX
                val width = JET_WIDTH + JET_SPREAD * max(0f, along)
                val speed = pr * JET_SPEED * sqrt(JET_WIDTH / width) * exp(-across * across / (2 * width * width) - max(0f, along) / JET_REACH)
                u += speed * dirX
                v += speed * dirY
            }
            // The whirl: up the jet's side, across under the surface, down the far side, back along the bottom.
            val cx = if (s == 0) 0.45f else 0.55f
            val dx = px - cx
            val dy = py - WHIRL_Y
            val k = sw * WHIRL * exp(-(dx * dx + dy * dy) / (WHIRL_SIZE * WHIRL_SIZE))
            val turn = if (s == 0) 1f else -1f
            u += turn * k * (-dy)
            v += turn * k * dx
            // Along the bottom the water is drawn towards the working pump, feeding its jet.
            if (pr > 0f) {
                val toPump = WaterRings.NOZZLE_X[s] - px
                val nearFloor = exp(-(WaterRings.HEIGHT - py) / 0.09f)
                u += pr * SUCK * toPump / (abs(toPump) + 0.04f) * nearFloor * exp(-abs(toPump) / 0.55f)
            }
            // Where the jet meets the surface, the water spreads out to both sides.
            val hit = WaterRings.NOZZLE_X[s] + dirX / JET_COS * (WaterRings.NOZZLE_Y - WaterRings.SURFACE)
            val sx = px - hit
            val depth = py - WaterRings.SURFACE
            u += sw * SPREAD * sx / (abs(sx) + 0.05f) * exp(-depth / 0.12f) * exp(-sx * sx / 0.09f)
        }
        // While the surface swings, the water swings with it: a turn around the middle of the tank
        // that fades towards the walls, so rings, bubbles and specks rock with the water.
        if (sloshSpeed != 0f) {
            val dx = px - 0.5f
            val dy = py - WaterRings.HEIGHT / 2
            val fade = exp(-(dx * dx + dy * dy) / (SLOSH_SIZE * SLOSH_SIZE))
            u += SLOSH_FLOW * sloshSpeed * dy * fade
            v -= SLOSH_FLOW * sloshSpeed * dx * fade
        }
        // A slow stir, stronger while the pumps are working (from a stream function, so it never piles water up).
        val amp = STIR * (0.25f + min(1.5f, total))
        val t = time
        val a1 = 6.1f * px + 0.7f * t
        val b1 = 4.3f * py - 0.5f * t + 1.3f
        val a2 = 3.7f * px - 0.4f * t + 2.1f
        val b2 = 7.9f * py + 0.6f * t
        u += amp * (sin(a1) * 4.3f * cos(b1) + 0.6f * sin(a2) * 7.9f * cos(b2)) / 4.3f
        v -= amp * (6.1f * cos(a1) * sin(b1) + 0.6f * 3.7f * cos(a2) * sin(b2)) / 4.3f
        fu = u
        fv = v
    }

    private fun bubbles(dt: Float) {
        for (s in 0..1) {
            val pr = pressure[s]
            if (pr < 0.04f) continue
            spawnDebt[s] += pr * BUBBLE_RATE * dt
            while (spawnDebt[s] >= 1f) {
                spawnDebt[s] -= 1f
                val b = bubbleAlive.indexOfFirst { !it }
                if (b < 0) break
                bubbleAlive[b] = true
                bubbleX[b] = WaterRings.NOZZLE_X[s] + (random.nextFloat() - 0.5f) * 0.03f
                bubbleY[b] = WaterRings.NOZZLE_Y - 0.01f
                bubbleSize[b] = 0.006f + 0.012f * random.nextFloat() * random.nextFloat() + 0.004f * pr
                bubbleVx[b] = (if (s == 0) 1f else -1f) * 0.05f * random.nextFloat()
                bubbleVy[b] = -0.3f - 0.4f * pr
                bubblePhase[b] = random.nextFloat() * 6.28f
            }
        }
        for (b in 0 until BUBBLES) {
            if (!bubbleAlive[b]) continue
            flow(bubbleX[b], bubbleY[b])
            // Bubbles rise by themselves (against the pull), the bigger ones faster, and ride the water.
            val rise = 0.18f + 9f * bubbleSize[b]
            bubbleVx[b] += (fu - rise * gx - bubbleVx[b]) * 3f * dt
            bubbleVy[b] += (fv - rise * gy - bubbleVy[b]) * 3f * dt
            bubblePhase[b] += dt * 9f
            val wobble = sin(bubblePhase[b]) * 0.04f
            bubbleX[b] += (bubbleVx[b] + wobble * gy) * dt
            bubbleY[b] += (bubbleVy[b] - wobble * gx) * dt
            bubbleX[b] = bubbleX[b].coerceIn(0.01f, 0.99f)
            bubbleY[b] = bubbleY[b].coerceIn(0.01f, WaterRings.HEIGHT - 0.01f)
            if (-(bubbleX[b] * ax + bubbleY[b] * ay) >= surfaceLevel - bubbleSize[b]) {
                // It bursts at the surface: a little ring of spray, and the surface dips and rocks.
                bubbleAlive[b] = false
                val k = nextPop
                nextPop = (nextPop + 1) % POPS
                popX[k] = bubbleX[b]
                popY[k] = bubbleY[b]
                popSize[k] = bubbleSize[b]
                popAge[k] = 0f
                splash(alongSurface(bubbleX[b], bubbleY[b]), -WAVE_POP * bubbleSize[b] / 0.012f)
            }
        }
    }

    private fun specks(dt: Float) {
        for (s in 0 until SPECKS) {
            flow(speckX[s], speckY[s])
            // Specks sink very slowly, the way the pull goes.
            speckX[s] += (fu * 0.9f + 0.006f * gx) * dt
            speckY[s] += (fv * 0.9f + 0.006f * gy) * dt
            if (speckX[s] < 0.02f || speckX[s] > 0.98f || speckY[s] < 0.02f || speckY[s] > WaterRings.HEIGHT - 0.02f || -(speckX[s] * ax + speckY[s] * ay) > surfaceLevel - 0.02f) {
                var tries = 0
                do {
                    speckX[s] = 0.04f + 0.92f * random.nextFloat()
                    speckY[s] = 0.05f + (WaterRings.HEIGHT - 0.1f) * random.nextFloat()
                } while (isAir(speckX[s], speckY[s]) && ++tries < 8)
            }
        }
    }

    companion object {
        const val BUBBLES = 80
        /** The springs along the surface (see [waveHeight]), how far either side of the middle they reach. */
        const val WAVES = 96
        const val WAVE_REACH = 1.05f
        private const val WAVE_SPRING = 18f
        private const val WAVE_TUG = 700f
        private const val WAVE_CALM = 1.4f
        private const val MAX_WAVE = 0.03f
        /** How hard a bursting bubble pushes the surface down, for a bubble of middle size. */
        private const val WAVE_POP = 0.22f
        /** How many bursts are kept for the picture, and how long one shows (seconds). */
        const val POPS = 16
        const val POP_TIME = 0.3f
        /** The swing of the surface: at most this far from level, how hard it is pulled back, how fast it calms. */
        private const val MAX_SLOSH = 0.7f
        private const val SLOSH_SPRING = 40f
        private const val SLOSH_DAMP = 3.2f
        /** How much of the swing the water below the surface follows, and how far from the middle. */
        private const val SLOSH_FLOW = 0.55f
        private const val SLOSH_SIZE = 0.75f
        const val SPECKS = 28
        private const val PI_F = PI.toFloat()
        /** Longest step of the physics, in seconds. */
        private const val MAX_STEP = 1f / 60f
        /** Seconds for a held pump to build its pressure, and for the pressure to fade once let go. */
        private const val BUILD = 0.35f
        private const val FADE = 0.45f
        private const val SWIRL_BUILD = 0.6f
        private const val SWIRL_FADE = 1.6f
        private const val JET_REACH = 1.1f
        /** Pressure given at once by a new press. */
        private const val PUFF = 0.3f
        private const val JET_SPEED = 2.3f
        private const val JET_WIDTH = 0.035f
        private const val JET_SPREAD = 0.16f
        private val JET_SIN = sin(0.2f)
        private val JET_COS = cos(0.2f)
        private const val WHIRL = 1.3f
        private const val WHIRL_SIZE = 0.65f
        private const val WHIRL_Y = WaterRings.HEIGHT * 0.45f
        private const val SPREAD = 0.9f
        private const val SUCK = 0.55f
        private const val STIR = 0.012f
        /** How quickly a ring follows the water (per second), and its sinking speed in still water. */
        private const val DRAG = 4f
        private const val SINK = 0.11f
        private const val TURN = 0.5f
        private const val SPIN_DRAG = 3f
        private const val FLATTEN = 2.5f
        private const val SLIDE_SPEED = 0.3f
        private const val BUBBLE_RATE = 70f
    }
}

/**
 * The computer pumping on its own, as a person might: it lifts a loose ring with the pump on its
 * side, lets it sink, and nudges it over a free peg with short puffs. [WaterRings.newGame] uses it
 * to offer only tanks that can be finished, and the tests use it to check that.
 */
object RingsBot {
    private const val STEP = 1f / 30f
    private const val WATCH = 0.25f

    /** Press pump [side] (-1: none) for [hold] seconds, then watch for [then] seconds. */
    private class Move(val side: Int, val hold: Float, val then: Float)

    /**
     * Plays [state] until every ring is on a peg; the seconds it took, or `null` past [limit]. With
     * [everyPeg], an ending that left a peg empty counts as not finished.
     */
    fun finish(state: WaterRingsState, limit: Float, everyPeg: Boolean = false, watch: ((RingsTank, Float) -> Unit)? = null): Float? {
        val tank = RingsTank(state, visuals = false)
        var placed = state.placed
        var side = -1
        var hold = 0f
        var wait = 0f
        var elapsed = 0f
        while (elapsed < limit) {
            if (hold <= 0f && wait <= 0f) {
                val move = decide(tank)
                side = move.side
                hold = move.hold
                wait = move.hold + move.then
            }
            for (k in 0..1) tank.press(k, k == side && hold > 0f)
            tank.step(STEP)
            elapsed += STEP
            watch?.invoke(tank, elapsed)
            hold -= STEP
            wait -= STEP
            while (tank.takeHooked() >= 0) placed++
            if (placed >= state.rings) {
                val empty = everyPeg && tank.pegs.indices.any { p -> (0 until tank.count).none { tank.peg[it] == p } }
                return if (empty) null else elapsed
            }
        }
        return null
    }

    /** Which pump to press and for how long (side -1: wait and watch the rings sink). */
    private fun decide(tank: RingsTank): Move {
        // It spreads the rings out, aiming at the pegs that hold fewest, so it reaches every peg.
        val held = IntArray(tank.pegs.size) { p -> (0 until tank.count).count { tank.peg[it] == p } }
        val open = tank.pegs.indices.filter { held[it] < WaterRings.PER_PEG }
        if (open.isEmpty()) return Move(-1, 0f, WATCH)
        val fewest = open.minOf { held[it] }
        val free = open.filter { held[it] == fewest }
        val loose = (0 until tank.count).filter { tank.peg[it] < 0 }
        if (loose.isEmpty()) return Move(-1, 0f, WATCH)
        val highestTip = free.minOf { tank.pegs[it].tip }
        // A ring up in the water: let it sink, nudging it over the nearest free peg.
        val up = loose.filter { tank.y[it] < highestTip - 0.02f || (tank.y[it] < tank.pegs[nearest(tank, free, it)].tip && tank.vy[it] > -0.05f) }
        if (up.isNotEmpty()) {
            val ring = up.maxBy { tank.y[it] }
            val g = tank.pegs[nearest(tank, free, ring)]
            val dx = g.x - tank.x[ring]
            if (abs(dx) < 0.025f) return Move(-1, 0f, WATCH)
            val left = tank.sideways(WaterRings.LEFT, tank.x[ring], tank.y[ring])
            val right = tank.sideways(WaterRings.RIGHT, tank.x[ring], tank.y[ring])
            val side = if (left * dx > right * dx) WaterRings.LEFT else WaterRings.RIGHT
            val push = if (side == WaterRings.LEFT) left else right
            if (push * dx <= 0f) return Move(-1, 0f, WATCH)
            return Move(side, (abs(dx) / abs(push) * 1.5f).coerceIn(0.08f, 0.6f), 1f)
        }
        // Every ring is down: lift the one nearest a pump, just enough to rise above the pegs.
        val ring = loose.minBy { minOf(abs(tank.x[it] - WaterRings.NOZZLE_X[0]), abs(tank.x[it] - WaterRings.NOZZLE_X[1])) }
        val side = if (tank.x[ring] < 0.5f) WaterRings.LEFT else WaterRings.RIGHT
        return Move(side, 0.45f, 2.5f)
    }

    private fun nearest(tank: RingsTank, free: List<Int>, ring: Int): Int = free.minBy { abs(tank.pegs[it].x - tank.x[ring]) }
}
