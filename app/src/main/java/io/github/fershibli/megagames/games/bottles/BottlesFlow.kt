package io.github.fershibli.megagames.games.bottles

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * The fluid mechanics of a pour, measured in bottle widths and seconds. A bottle is about 6 cm
 * wide, so gravity (9.81 m/s²) is about 163 widths a second squared. Only plain numbers live
 * here, so the drawing allocates nothing and the tests can check the physics.
 *
 * - The person tips the bottle at an even, gentle pace; whatever stands above the lip at that
 *   tilt runs out, so the flow is gentle when the turn starts and ends and strongest between.
 * - The liquid leaves over the lip like water over a weir: the flow grows with the head (how high
 *   the liquid stands over the lip) to the power 3/2, and it leaves at the critical speed.
 * - In the air it falls freely, on a parabola, and by continuity (flow = area × speed) the stream
 *   gets thinner as it speeds up.
 * - Moving liquid makes the surface slosh in its first mode, a damped oscillation whose frequency
 *   comes from the width and depth of the liquid (the wave dispersion relation).
 */
internal object PourFlow {
    /** Gravity, in bottle widths per second squared. */
    const val GRAVITY = 163f

    /** How high the liquid stands over the lip at the strongest flow (about 5 mm), in widths. */
    const val MAX_HEAD = 0.08f

    /** Of the speed over the lip, the part that goes sideways; the rest goes down over the edge. */
    const val SIDEWAYS = 0.35f

    /** How fast a slosh dies away, out of the critical damping (a small bottle damps it fast). */
    const val DAMPING = 0.14f

    /** Part of the flow time the bottle takes to tip past the lip and get the flow going. */
    private const val ONSET = 0.1f

    /** Toward the end, air goes into the bottle in gulps and the stream pulses this many times a second. */
    const val GLUG = 9f

    private const val STEPS = 200
    private val pouredTable = FloatArray(STEPS + 1)
    private val peak: Float

    init {
        var top = 0f
        for (k in 0..STEPS) top = max(top, shape(k / STEPS.toFloat()))
        peak = top
        var sum = 0f
        for (k in 1..STEPS) {
            sum += (rate((k - 1) / STEPS.toFloat()) + rate(k / STEPS.toFloat())) / 2
            pouredTable[k] = sum
        }
        for (k in 0..STEPS) pouredTable[k] /= sum
    }

    /** The head over the lip before scaling: it builds up as the bottle tips past the lip, then falls as the bottle runs out. */
    private fun shape(f: Float): Float = if (f <= 0f || f >= 1f) 0f else (1f - exp(-f / ONSET)) * (1f - f)

    /** The head over the lip at [f] (0 to 1) of the flow time, out of [MAX_HEAD]. */
    fun head(f: Float): Float = shape(f) / peak

    /** The flow over the lip at [f] of the flow time, out of the strongest: the weir law, head to the power 3/2. */
    fun rate(f: Float): Float {
        val h = head(f)
        return h * sqrt(h)
    }

    /** How much of the pour has left the bottle at [f] of the flow time, from 0 to 1. */
    fun poured(f: Float): Float {
        if (f <= 0f) return 0f
        if (f >= 1f) return 1f
        val x = f * STEPS
        val k = x.toInt()
        return pouredTable[k] + (pouredTable[k + 1] - pouredTable[k]) * (x - k)
    }

    /** The speed of the liquid over the lip at [f] of the flow time, in widths a second: the critical speed, √(g · 2h/3). */
    fun exitSpeed(f: Float): Float = sqrt(GRAVITY * 2f / 3f * MAX_HEAD * head(f))

    /** The speed over the lip at the strongest flow. */
    val topSpeed: Float = sqrt(GRAVITY * 2f / 3f * MAX_HEAD)

    /**
     * How freely the lip lets liquid over it, in the weir law flow = [LIP] · head^(3/2) (flow as
     * area a second of the bottle's side view, in widths). Pours here are quicker than at a
     * table, so the lip lets more through than a real one: the head over it stays a few mm.
     */
    const val LIP = 150f

    /** How wide the stream is for a flow of 1 at a speed of 1, in widths: width = [JET] · √(flow / speed). */
    const val JET = 0.4f

    /** The head over the lip (widths) that lets [flow] over it, by the weir law. */
    fun headFor(flow: Float): Float {
        if (flow <= 0f) return 0f
        val x = flow / LIP
        return kotlin.math.cbrt(x * x)
    }

    /** The speed of liquid going over a lip with [head] widths over it: the critical speed, √(g · 2h/3). */
    fun speedOver(head: Float): Float = sqrt(GRAVITY * 2f / 3f * max(0f, head))

    /** How wide (widths) a stream carrying [flow] is where it moves at [speed]: flow = area × speed. */
    fun width(flow: Float, speed: Float): Float = if (flow <= 0f) 0f else JET * sqrt(flow / max(speed, 0.05f))

    /** How long liquid leaving at [down] widths a second downward takes to fall [drop] widths. */
    fun fallTime(drop: Float, down: Float = 0f): Float {
        if (drop <= 0f) return 0f
        return (sqrt(down * down + 2f * GRAVITY * drop) - down) / GRAVITY
    }

    /** How far liquid leaving at [down] widths a second downward has fallen after [s] seconds. */
    fun fallen(s: Float, down: Float = 0f): Float = down * s + GRAVITY * s * s / 2f

    /**
     * How thick the stream is, out of its thickness over the lip at the strongest flow, for the
     * liquid that left at [f] of the flow time and has fallen for [s] seconds. Flow = area × speed
     * holds along the stream, so its width goes as √(flow / speed): it thins as it falls faster.
     */
    fun thickness(f: Float, s: Float): Float {
        val q = rate(f)
        if (q <= 0f) return 0f
        val v0 = exitSpeed(f)
        val down = v0 * sqrt(1f - SIDEWAYS * SIDEWAYS)
        val vy = down + GRAVITY * s
        val vx = v0 * SIDEWAYS
        val v = sqrt(vx * vx + vy * vy)
        return sqrt(q * topSpeed / max(v, 1e-4f))
    }

    /** The first sloshing mode of liquid [width] widths across and [depth] deep, in radians a second: ω² = g·k·tanh(k·depth), k = π / width. */
    fun sloshFrequency(width: Float, depth: Float): Float {
        val k = PI.toFloat() / width
        return sqrt(GRAVITY * k * tanh(k * max(depth, 0.05f)))
    }

    /**
     * The tilt of a sloshing surface (radians) after [time] seconds, starting still and level:
     * θ'' + 2ζωθ' + ω²θ = ω² · [push] (t), where [push] is the tilt the surface would take if the
     * push lasted (for a bottle speeding up sideways, its acceleration over gravity). Worked out
     * in small steps from the start each time, so it needs no memory between frames.
     */
    inline fun slosh(time: Float, omega: Float, push: (Float) -> Float): Float {
        if (time <= 0f) return 0f
        val steps = min(600, max(1, (time / 0.004f).toInt()))
        val dt = time / steps
        var angle = 0f
        var speed = 0f
        for (k in 0 until steps) {
            val accel = omega * omega * (push(k * dt) - angle) - 2f * DAMPING * omega * speed
            speed += accel * dt
            angle += speed * dt
        }
        return angle
    }
}
