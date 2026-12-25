package io.github.fershibli.megagames.games.bottles

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import io.github.fershibli.megagames.ui.art.drawSymbol
import io.github.fershibli.megagames.ui.art.lighter
import io.github.fershibli.megagames.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Where the bottles stand on the board: one shelf for a few bottles, two shelves for more. Each
 * bottle has a column of its own that answers touches, from the room it lifts into down to its
 * shelf. [size] is the size of bottle ([Bottles.SMALL], [Bottles.MEDIUM] or [Bottles.LARGE]): the
 * tall tubes stand on a single shelf and never move, the sponge carries their liquid.
 */
class BottlesView(val count: Int, val capacity: Int, val width: Float, val height: Float, val size: Int = Bottles.SMALL) {
    /** True for the tall tubes, emptied and filled by the sponge. */
    val tubes = size == Bottles.LARGE
    private val neckPart = if (tubes) 0.16f else NECK
    private val liftPart = if (tubes) 0f else LIFT

    /** How wide a bottle is out of its column. */
    private val across = if (tubes) 0.6f else 0.56f

    /** Height of one dose for a body one unit wide: the tubes stretch to fill the board's height. */
    private val dosePart = when (size) {
        Bottles.MEDIUM -> 0.66f
        Bottles.LARGE -> {
            val units = height / (width / count * across)
            ((units * 0.92f - (neckPart + SHELF + GAP + 2.2f)) / capacity).coerceIn(0.6f, 1.1f)
        }
        else -> DOSE
    }

    /** Height of the bottle (neck included) for a body one unit wide. */
    private val tall = capacity * dosePart + neckPart

    /**
     * Room above the first shelf: for a bottle tipped over a bottle of that shelf (more for taller
     * bottles, which reach higher when they lean), or for the sponge above the tubes.
     */
    private val top = when (size) {
        Bottles.MEDIUM -> 0.3f * tall + 0.5f
        Bottles.LARGE -> 2.2f
        else -> TOP
    }

    /** The width a bottle can have on so many shelves. */
    private fun widthOn(rows: Int): Float {
        val perRow = ceil(count / rows.toFloat()).toInt()
        return min(width / perRow * across, height / (rows * (tall + liftPart + SHELF + GAP) + top))
    }

    /** As many shelves as make the bottles biggest: one on a wide board, more on a tall one. Tubes keep to one. */
    val rows = if (tubes) 1 else (1..min(3, count)).maxBy { widthOn(it) * (1f - it * 0.02f) }
    val perRow = ceil(count / rows.toFloat()).toInt()
    private val column = width / perRow

    /** Width of a bottle's body; everything else is measured from it. */
    val w = widthOn(rows)
    val neckHeight = w * neckPart
    val neckWidth = if (tubes) w else w * 0.6f
    val bodyHeight = w * capacity * dosePart
    val glass = w * 0.07f
    val inner = w - 2 * glass
    val bottomRadius = if (tubes) w * 0.36f else w * 0.3f
    val lift = w * liftPart

    /** The height of liquid a bottle holds, inside the glass. */
    val innerHeight = bodyHeight - glass

    /** The sponge (tubes only), a little wider than a tube. */
    val spongeWidth = w * 1.55f
    val spongeHeight = w * 1.0f

    private val centers = FloatArray(count)
    private val bottoms = FloatArray(count)

    init {
        val used = w * (rows * (tall + liftPart + SHELF + GAP) - GAP + top)
        var y = (height - used) / 2 + w * top
        var i = 0
        for (r in 0 until rows) {
            val inRow = min(perRow, count - i)
            val left = (width - inRow * column) / 2
            y += lift
            val bottom = y + w * tall
            for (k in 0 until inRow) {
                centers[i] = left + column * (k + 0.5f)
                bottoms[i] = bottom
                i++
            }
            y = bottom + w * (SHELF + GAP)
        }
    }

    /** The middle of the mouth of bottle [i] standing on its shelf. */
    fun mouth(i: Int): Offset = Offset(centers[i], bottoms[i] - bodyHeight - neckHeight)

    /** The bottom of the liquid inside bottle [i]. */
    fun floor(i: Int): Float = bottoms[i] - glass

    fun center(i: Int): Float = centers[i]

    fun bottom(i: Int): Float = bottoms[i]

    /** The part of the board that belongs to bottle [i]: touches anywhere in it pick that bottle. */
    fun area(i: Int): Rect {
        val top = bottoms[i] - bodyHeight - neckHeight - if (tubes) w * 0.6f else lift
        return Rect(centers[i] - column / 2, top, centers[i] + column / 2, bottoms[i] + w * SHELF)
    }

    fun hit(pos: Offset): Int = (0 until count).firstOrNull { area(it).contains(pos) } ?: -1

    /** Every bottle's area together. */
    fun all(): Rect = (1 until count).fold(area(0)) { r, i ->
        val a = area(i)
        Rect(min(r.left, a.left), min(r.top, a.top), max(r.right, a.right), max(r.bottom, a.bottom))
    }

    /** The shelves under each row, from the first bottle of the row to the last. */
    /** Where the sponge rests while no tube is picked: high above the middle of the shelf. */
    fun park(): Offset = Offset(width / 2, mouth(0).y - spongeHeight / 2 - w * 1.15f)

    /** Where the sponge waits above tube [i] once it is picked. */
    fun above(i: Int): Offset = Offset(centers[i], mouth(i).y - spongeHeight / 2 - w * 0.35f)

    /** The sponge right on the mouth of tube [i], drinking its liquid. */
    fun dip(i: Int): Offset = Offset(centers[i], mouth(i).y - spongeHeight / 2 + w * 0.02f)

    /** The sponge above tube [i], being squeezed into it. */
    fun squeeze(i: Int): Offset = Offset(centers[i], mouth(i).y - spongeHeight / 2 - w * 0.22f)

    fun shelf(row: Int): Rect {
        val first = row * perRow
        val last = min(count, first + perRow) - 1
        val b = bottoms[first]
        return Rect(centers[first] - column * 0.48f, b, centers[last] + column * 0.48f, b + w * SHELF)
    }

    companion object {
        /** Height of one dose of liquid, for a body one unit wide. */
        const val DOSE = 0.72f
        const val NECK = 0.42f
        const val LIFT = 0.55f
        const val SHELF = 0.22f
        const val GAP = 0.35f

        /** Room above the first shelf for a bottle tipped over a bottle of that shelf. */
        const val TOP = 1.2f
    }
}

/**
 * A pour being shown: the bottles as they were before it, so the liquid can be drawn leaving one
 * and filling the other.
 */
class PourShow(val pour: Pour, val fromBefore: List<Int>, val toBefore: List<Int>, val lifted: Float)

/** Moments of a pour, out of 1: the bottle travels and tips, pours, then goes back. */
private const val TRAVEL = 0.26f
private const val POURING = 0.54f

/** Points along the stream in the air. */
private const val JET = 24

/** Steps of the arc in which the liquid turns over the lip. */
private const val ARC = 10

/** How deep the outer face of a bottle's lip is, out of its width (the lip of the outline). */
private const val LIP_FACE = 0.1f

/** Of the speed over the lip, the part that goes down over the edge (the rest goes sideways). */
private val DOWN = sqrt(1f - PourFlow.SIDEWAYS * PourFlow.SIDEWAYS)

/** Time (seconds) between the last drops from the sponge. */
private const val DRIP = 0.09f

/** Every so often (seconds) the landing stream throws up a pair of drops. */
private const val SPLASH = 0.045f

/** How far (radians) the landing stream would lean the other surface if it kept going: it pushes down where it lands. */
private const val LANDING_PUSH = 0.05f

/**
 * Moments of a pour by the sponge, out of 1: it goes down onto the tube, drinks, carries the
 * liquid over, is squeezed into the other tube, then goes back to rest.
 */
private const val DIP = 0.12f
private const val DRUNK = 0.34f
private const val CARRIED = 0.52f
private const val SQUEEZED = 0.86f

/** How long a pour lasts on screen, in milliseconds (before the player's pace is applied). */
fun pourMillis(size: Int, amount: Int): Int =
    if (size == Bottles.LARGE) 1500 + 180 * amount else 1100 + 300 * min(amount, 5)

/**
 * Draws the bottles. Everything the drawing needs over and over (the shape of a bottle, the
 * numbers for the tipped liquid) is kept here, made once for a size, so a frame allocates nothing.
 */
class BottlesPainter {
    private var shapeFor = -1f
    private var shapeTubes = false
    private var shapeBody = -1f
    private val sponge = Path()
    private val outline = Path()
    private val body = Path()
    private val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))

    // A bottle's inside as a rectangle (x across, y up from the mouth), for the tipped liquid.
    private var left = 0f
    private var right = 0f
    private var low = 0f
    private var high = 0f
    private var lipIn = 0f
    private val xs = FloatArray(8)
    private val ys = FloatArray(8)

    // Liquid of a bottle, bottom up: colors and how many doses of each (equal colors together).
    private val colors = IntArray(16)
    private val amounts = FloatArray(16)
    private var layers = 0

    private var view: BottlesView? = null

    /** The place of the bottles on a board of this size, made again only when something changed. */
    fun view(count: Int, capacity: Int, width: Float, height: Float, size: Int = Bottles.SMALL): BottlesView {
        val old = view
        if (old != null && old.count == count && old.capacity == capacity && old.width == width && old.height == height && old.size == size) return old
        return BottlesView(count, capacity, width, height, size).also { view = it }
    }

    private fun shape(v: BottlesView) {
        if (shapeFor == v.w && shapeTubes == v.tubes && shapeBody == v.bodyHeight) return
        shapeFor = v.w
        shapeTubes = v.tubes
        shapeBody = v.bodyHeight
        val w = v.w
        val n = v.neckWidth
        val top = v.neckHeight
        val bottom = v.neckHeight + v.bodyHeight
        val shoulder = w * 0.22f
        outline.reset()
        if (v.tubes) tubeOutline(v) else {
        outline.moveTo(-n / 2 - w * 0.06f, 0f)
        outline.lineTo(n / 2 + w * 0.06f, 0f)
        outline.lineTo(n / 2 + w * 0.06f, w * 0.1f)
        outline.lineTo(n / 2, w * 0.12f)
        outline.lineTo(n / 2, top - shoulder * 0.3f)
        outline.quadraticTo(n / 2, top, w / 2, top + shoulder)
        outline.lineTo(w / 2, bottom - v.bottomRadius)
        outline.quadraticTo(w / 2, bottom, w / 2 - v.bottomRadius, bottom)
        outline.lineTo(-w / 2 + v.bottomRadius, bottom)
        outline.quadraticTo(-w / 2, bottom, -w / 2, bottom - v.bottomRadius)
        outline.lineTo(-w / 2, top + shoulder)
        outline.quadraticTo(-n / 2, top, -n / 2, top - shoulder * 0.3f)
        outline.lineTo(-n / 2, w * 0.12f)
        outline.lineTo(-n / 2 - w * 0.06f, w * 0.1f)
        outline.close()
        }

        // The inside of the glass, where the liquid may be: the outline moved in by the glass, so
        // no liquid ever shows past the shoulders, the neck or the bottom, standing or tipped.
        val g = v.glass
        body.reset()
        if (v.tubes) {
            val r = v.bottomRadius
            body.moveTo(-w / 2 + g, 0f)
            body.lineTo(w / 2 - g, 0f)
            body.lineTo(w / 2 - g, bottom - r)
            body.quadraticTo(w / 2 - g, bottom - g, 0f, bottom - g)
            body.quadraticTo(-w / 2 + g, bottom - g, -w / 2 + g, bottom - r)
            body.close()
        } else {
            val r = v.bottomRadius - g
            body.moveTo(-n / 2 + g, 0f)
            body.lineTo(n / 2 - g, 0f)
            body.lineTo(n / 2 - g, top - shoulder * 0.3f)
            body.quadraticTo(n / 2 - g, top + g * 0.4f, w / 2 - g, top + shoulder + g * 0.4f)
            body.lineTo(w / 2 - g, bottom - g - r)
            body.quadraticTo(w / 2 - g, bottom - g, w / 2 - g - r, bottom - g)
            body.lineTo(-w / 2 + g + r, bottom - g)
            body.quadraticTo(-w / 2 + g, bottom - g, -w / 2 + g, bottom - g - r)
            body.lineTo(-w / 2 + g, top + shoulder + g * 0.4f)
            body.quadraticTo(-n / 2 + g, top + g * 0.4f, -n / 2 + g, top - shoulder * 0.3f)
            body.close()
        }

        left = -v.inner / 2
        right = v.inner / 2
        lipIn = (if (v.tubes) w / 2 else n / 2) - g
        high = -top
        low = -(bottom - g)
    }

    /** A test tube: a rolled lip at the mouth, straight walls and a round bottom. */
    private fun tubeOutline(v: BottlesView) {
        val w = v.w
        val lip = w * 0.08f
        val bottom = v.neckHeight + v.bodyHeight
        val r = v.bottomRadius
        outline.moveTo(-w / 2 - lip, 0f)
        outline.lineTo(w / 2 + lip, 0f)
        outline.quadraticTo(w / 2 + lip, v.neckHeight, w / 2, v.neckHeight)
        outline.lineTo(w / 2, bottom - r)
        outline.quadraticTo(w / 2, bottom, 0f, bottom)
        outline.quadraticTo(-w / 2, bottom, -w / 2, bottom - r)
        outline.lineTo(-w / 2, v.neckHeight)
        outline.quadraticTo(-w / 2 - lip, v.neckHeight, -w / 2 - lip, 0f)
        outline.close()
        sponge.reset()
        sponge.addRoundRect(RoundRect(-v.spongeWidth / 2, -v.spongeHeight / 2, v.spongeWidth / 2, v.spongeHeight / 2, CornerRadius(w * 0.24f)))
    }

    /** Height (up) of a point of the inside when the bottle leans by [t] radians toward [dir]. */
    private fun heightOf(x: Float, y: Float, dir: Float, t: Float) = -dir * x * sin(t) + y * cos(t)

    /** The area of the inside lying below height [level] when the bottle leans by [t]. */
    private fun areaBelow(level: Float, dir: Float, t: Float): Float {
        val cx0 = left; val cy0 = low
        var n = 0
        for (k in 0 until 4) {
            val ax = if (k == 1 || k == 2) right else cx0
            val ay = if (k >= 2) high else cy0
            val bx = if (k == 0 || k == 1) right else cx0
            val by = if (k == 1 || k == 2) high else cy0
            val ha = heightOf(ax, ay, dir, t) - level
            val hb = heightOf(bx, by, dir, t) - level
            if (ha <= 0f) { xs[n] = ax; ys[n] = ay; n++ }
            if ((ha <= 0f) != (hb <= 0f)) {
                val f = ha / (ha - hb)
                xs[n] = ax + (bx - ax) * f
                ys[n] = ay + (by - ay) * f
                n++
            }
        }
        var a = 0f
        for (k in 0 until n) {
            val j = (k + 1) % n
            a += xs[k] * ys[j] - xs[j] * ys[k]
        }
        return kotlin.math.abs(a) / 2
    }

    /** The height of the surface of [volume] (area) when the bottle leans by [t]. */
    private fun surface(volume: Float, dir: Float, t: Float): Float {
        var lo = min(min(heightOf(left, low, dir, t), heightOf(right, low, dir, t)), min(heightOf(left, high, dir, t), heightOf(right, high, dir, t)))
        var hi = max(max(heightOf(left, low, dir, t), heightOf(right, low, dir, t)), max(heightOf(left, high, dir, t), heightOf(right, high, dir, t)))
        repeat(22) {
            val mid = (lo + hi) / 2
            if (areaBelow(mid, dir, t) < volume) lo = mid else hi = mid
        }
        return (lo + hi) / 2
    }

    /**
     * How far (radians) a bottle with [volume] of liquid leans for its liquid to stand [head]
     * over the lip of its mouth: at 0 it just reaches the lip, past it the liquid runs out.
     */
    private fun tiltToPour(volume: Float, head: Float = 0f): Float {
        var lo = 0f
        var hi = MAX_TILT
        repeat(22) {
            val mid = (lo + hi) / 2
            if (areaBelow(heightOf(lipIn, 0f, 1f, mid) + head, 1f, mid) >= volume * 0.9999f) lo = mid else hi = mid
        }
        return (lo + hi) / 2
    }

    private fun gather(bottle: List<Int>, keep: Int, extraColor: Int = -1, extra: Float = 0f) {
        layers = 0
        fun add(c: Int, a: Float) {
            if (a <= 0f) return
            if (layers > 0 && colors[layers - 1] == c) amounts[layers - 1] += a
            else if (layers < colors.size) { colors[layers] = c; amounts[layers] = a; layers++ }
        }
        for (k in 0 until min(keep, bottle.size)) add(bottle[k], 1f)
        if (extraColor >= 0) add(extraColor, extra)
    }

    /** Drops what is past [doses] from the top of the gathered liquid (a bottle being emptied). */
    private fun trimTo(doses: Float) {
        var total = 0f
        for (k in 0 until layers) {
            if (total + amounts[k] >= doses) {
                amounts[k] = max(0f, doses - total)
                layers = if (amounts[k] > 0f) k + 1 else k
                return
            }
            total += amounts[k]
        }
    }

    fun draw(
        scope: DrawScope,
        v: BottlesView,
        s: BottlesState,
        p: Palette,
        liftOf: (Int) -> Float,
        shaking: Int,
        shake: Float,
        show: PourShow?,
        progress: Float,
        cheer: Float,
    ) = scope.run {
        shape(v)
        drawRect(p.surfaceAlt)
        for (r in 0 until v.rows) {
            val shelf = v.shelf(r)
            drawRoundRect(p.woodDark, shelf.topLeft + Offset(0f, v.w * 0.06f), shelf.size, CornerRadius(v.w * 0.06f))
            drawRoundRect(p.wood, shelf.topLeft, Size(shelf.width, shelf.height * 0.7f), CornerRadius(v.w * 0.06f))
        }
        // Tubes never leave their shelf: the sponge comes to them.
        val moving = if (v.tubes) -1 else show?.pour?.from ?: -1
        if (show != null && !v.tubes) pose(v, s, show, progress)
        val draining = if (v.tubes) show?.pour?.from ?: -1 else -1
        val filling = show?.pour?.to ?: -1
        for (i in s.bottles.indices) {
            if (i == moving) continue
            val bounce = if (cheer > 0f) {
                val t = ((cheer * (s.bottles.size + 3) - i) / 3f).coerceIn(0f, 1f)
                sin(t * PI.toFloat()) * v.w * 0.35f
            } else 0f
            val dx = if (i == shaking) sin(shake * PI.toFloat() * 6) * (1 - shake) * v.w * 0.14f else 0f
            val raised = if (v.tubes) 0f else liftOf(i) * v.lift
            val at = v.mouth(i) + Offset(dx, -raised - bounce)
            if (i == s.hintTo) hintMark(v, at, p.hint, dashed = true)
            if (i == s.hintFrom) hintMark(v, at, p.hint, dashed = false)
            if (v.tubes && show == null && liftOf(i) > 0.01f) hintMark(v, at, p.primary.copy(alpha = liftOf(i)), dashed = false)
            if (i == filling && show != null) {
                val poured = if (v.tubes) squeezed(v, s, show, progress) else poseLanded
                gather(show.toBefore, show.toBefore.size, show.pour.color, show.pour.amount * poured)
                bottle(v, p, at, 0f, 1f, symbols = false, cork = false, wave = if (v.tubes) 0f else poseWaveTo)
            } else if (i == draining && show != null) {
                gather(show.fromBefore, show.fromBefore.size)
                trimTo(show.fromBefore.size - show.pour.amount * drunkAt(progress))
                bottle(v, p, at, 0f, 1f, symbols = false, cork = false)
            } else {
                val b = s.bottles[i]
                gather(b, b.size)
                bottle(v, p, at, 0f, 1f, symbols = p.symbols, cork = Bottles.isComplete(b, s.capacity), list = b)
            }
        }
        if (v.tubes) {
            if (show != null) spongePour(v, s, p, show, progress)
            else {
                // At rest, or above the picked tube (two tubes trading places share the way).
                val park = v.park()
                var x = park.x
                var y = park.y
                for (i in s.bottles.indices) {
                    val k = liftOf(i)
                    if (k <= 0f) continue
                    val a = v.above(i)
                    x += (a.x - park.x) * k
                    y += (a.y - park.y) * k
                }
                sponge(v, p, Offset(x, y), 0f, -1, 0f)
            }
        } else if (show != null) pouring(v, s, p, show)
    }

    /** How much of the liquid the sponge has drunk at [progress] (0 to 1). */
    private fun drunkAt(progress: Float): Float = smooth(((progress - DIP) / (DRUNK - DIP)).coerceIn(0f, 1f))

    // The sponge's squeeze at one moment, worked out by [squeezed] (pixels and seconds).
    private var squeezeTime = 0f
    private var squeezeFlowTime = 1f
    private var squeezeOut = 0f
    private var squeezeSurface = 0f

    /**
     * How much of the squeezed liquid has landed in the other tube at [progress], 0 to 1. The
     * sponge lets it out like a bottle over its lip (see [PourFlow]): it builds up, then tapers,
     * and each bit lands a free fall after it left the sponge.
     */
    private fun squeezed(v: BottlesView, s: BottlesState, show: PourShow, progress: Float): Float {
        val w = v.w
        val total = pourMillis(s.size, show.pour.amount) / 1000f
        val window = (SQUEEZED - CARRIED) * total
        val doseHeight = v.innerHeight / s.capacity
        val bottom = v.squeeze(show.pour.to).y + v.spongeHeight / 2
        val deepest = v.floor(show.pour.to) - show.toBefore.size * doseHeight - bottom
        val flowTime = max(window * 0.5f, window - PourFlow.fallTime(deepest / w) - 0.03f)
        val t = (progress - CARRIED) * total
        var landed = 0f
        var surface = v.floor(show.pour.to) - show.toBefore.size * doseHeight
        repeat(2) {
            val fall = PourFlow.fallTime((surface - bottom) / w)
            landed = PourFlow.poured((t - fall) / flowTime)
            surface = v.floor(show.pour.to) - (show.toBefore.size + show.pour.amount * landed) * doseHeight
        }
        squeezeTime = t
        squeezeFlowTime = flowTime
        squeezeOut = PourFlow.poured(t / flowTime)
        squeezeSurface = surface
        return landed
    }

    /**
     * The sponge's pour: from where it waited it goes down onto the first tube and drinks the
     * liquid on top (it rises in a thin stream), carries it in an arc to the other tube and is
     * squeezed there, the drops falling in, then goes back to rest.
     */
    private fun DrawScope.spongePour(v: BottlesView, s: BottlesState, p: Palette, show: PourShow, progress: Float) {
        val pour = show.pour
        val color = p.pieces[pour.color % p.pieces.size]
        val doseHeight = v.innerHeight / s.capacity
        val park = v.park()
        val above = v.above(pour.from)
        val start = Offset(park.x + (above.x - park.x) * show.lifted, park.y + (above.y - park.y) * show.lifted)
        val dip = v.dip(pour.from)
        val over = v.squeeze(pour.to)
        val at: Offset
        var soaked = 1f
        var squash = 0f
        when {
            progress < DIP -> {
                at = lerp(start, dip, smooth(progress / DIP))
                soaked = 0f
            }
            progress < DRUNK -> {
                val q = (progress - DIP) / (DRUNK - DIP)
                at = dip + Offset(0f, sin(q * PI.toFloat() * 4) * v.w * 0.02f)
                soaked = drunkAt(progress)
                // The stream rising from the liquid into the sponge, with bubbles going up.
                val surface = v.floor(pour.from) - (show.fromBefore.size - pour.amount * soaked) * doseHeight
                val bottom = at.y + v.spongeHeight / 2
                val width = v.inner * 0.3f * (q / 0.12f).coerceIn(0f, 1f) * ((1f - q) / 0.12f).coerceIn(0f, 1f)
                if (width > 0f && surface > bottom) {
                    drawLine(color, Offset(at.x, surface), Offset(at.x, bottom), width, StrokeCap.Round)
                    drawLine(color.lighter(0.35f), Offset(at.x - width * 0.2f, surface), Offset(at.x - width * 0.2f, bottom), width * 0.2f, StrokeCap.Round)
                    for (j in 0 until 3) {
                        val f = (q * 3f + j / 3f) % 1f
                        drawCircle(color.lighter(0.45f), width * 0.22f, Offset(at.x + (j - 1) * width * 0.18f, surface + (bottom - surface) * f))
                    }
                }
            }
            progress < CARRIED -> {
                val k = smooth((progress - DRUNK) / (CARRIED - DRUNK))
                at = lerp(dip, over, k) - Offset(0f, sin(k * PI.toFloat()) * v.w * 0.55f)
            }
            progress < SQUEEZED -> {
                val q = (progress - CARRIED) / (SQUEEZED - CARRIED)
                at = over
                squeezed(v, s, show, progress)
                soaked = 1f - squeezeOut
                squash = smooth((q / 0.25f).coerceIn(0f, 1f)) * (1f - smooth(((q - 0.8f) / 0.2f).coerceIn(0f, 1f)))
            }
            else -> {
                val k = smooth(((progress - SQUEEZED) / (1 - SQUEEZED)).coerceIn(0f, 1f))
                at = lerp(over, park, k) - Offset(0f, sin(k * PI.toFloat()) * v.w * 0.3f)
                soaked = 0f
            }
        }
        // The squeezed liquid falls freely into the other tube, thinning as it speeds up; at the
        // end the thin trickle breaks into drops. What is in the air keeps falling once the sponge goes.
        if (progress >= CARRIED) {
            squeezed(v, s, show, progress)
            drip(v, color, over.x, over.y - v.spongeHeight / 2 + v.spongeHeight * (1f - SQUASH))
        }
        sponge(v, p, at, soaked, pour.color, squash)
    }

    /** The liquid falling from the sponge's bottom at [x], [bottom] down to the other tube's liquid. */
    private fun DrawScope.drip(v: BottlesView, color: Color, x: Float, bottom: Float) {
        val w = v.w
        val gravity = PourFlow.GRAVITY * w
        val t = squeezeTime
        val flowTime = squeezeFlowTime
        val surface = squeezeSurface
        if (surface <= bottom || t <= 0f) return
        val thick = v.inner * 0.6f
        val newest = min(t, flowTime)
        val oldest = max(0f, t - PourFlow.fallTime((surface - bottom) / w))
        if (newest > oldest) {
            for (i in 0..JET) {
                val e = newest - (newest - oldest) * i / JET
                val age = t - e
                jetX[i] = x
                jetY[i] = min(surface, bottom + gravity * age * age / 2)
                jetNx[i] = -1f
                jetNy[i] = 0f
                // A thin, slow trickle does not hold together: past this it falls as drops.
                val f = e / flowTime
                jetHalf[i] = if (PourFlow.rate(f) < 0.12f) 0f else thick * PourFlow.thickness(f, age) / 2
            }
            fillJet(color, 1f, 0f)
        }
        // Once the stream stops, the squeezed sponge still lets a few drops go.
        for (k in 0 until 3) {
            val age = t - (flowTime + DRIP * k)
            if (age < 0f) continue
            val y = bottom + gravity * age * age / 2
            if (y < surface) drawCircle(color, thick * 0.2f, Offset(x, y))
        }
    }

    /**
     * The sponge with its middle at [at]: [soaked] (0 to 1) of it holds liquid of [color], from the
     * bottom up, and [squash] (0 to 1) presses it flat from above, the way a hand squeezes it.
     */
    private fun DrawScope.sponge(v: BottlesView, p: Palette, at: Offset, soaked: Float, color: Int, squash: Float) {
        val sw = v.spongeWidth
        val sh = v.spongeHeight
        val line = if (p.strongOutlines) p.text else p.text.copy(alpha = 0.6f)
        withTransform({
            translate(at.x, at.y)
            scale(1f + 0.12f * squash, 1f - SQUASH * squash, Offset(0f, -sh / 2))
        }) {
            // A natural sponge, sand colored with darker holes.
            drawPath(sponge, p.wood.lighter(0.3f))
            clipPath(sponge) {
                if (soaked > 0f && color >= 0) {
                    val wet = p.pieces[color % p.pieces.size]
                    drawRect(wet.copy(alpha = 0.82f), Offset(-sw, sh / 2 - sh * soaked), Size(sw * 2, sh * soaked))
                }
                // Light along the top edge, and the holes of the sponge.
                drawRect(Color.White.copy(alpha = 0.3f), Offset(-sw, -sh / 2), Size(sw * 2, sh * 0.12f))
                for (k in PORES.indices step 3) {
                    drawCircle(p.woodDark.copy(alpha = 0.4f), PORES[k + 2] * v.w, Offset(PORES[k] * sw, PORES[k + 1] * sh))
                }
            }
            drawPath(sponge, line, style = Stroke(if (p.strongOutlines) v.w * 0.07f else v.w * 0.05f))
            // In the colorblind mode the sponge shows the symbol of what it carries.
            if (p.symbols && color >= 0 && soaked > 0.3f) {
                val c = p.pieces[color % p.pieces.size]
                val mark = if (0.299f * c.red + 0.587f * c.green + 0.114f * c.blue > 0.55f) Color.Black.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.9f)
                drawSymbol(color, Offset(0f, sh * 0.14f), sh * 0.26f, mark)
            }
        }
    }

    // A bottle's pour at one moment, worked out once a frame by [pose] (in pixels and seconds).
    private var poseX = 0f
    private var poseY = 0f
    private var poseTilt = 0f
    private var poseDir = 1f
    private var poseLeft = 0f
    private var poseLanded = 0f
    private var poseTime = 0f
    private var poseFlowTime = 1f
    private var poseLipX = 0f
    private var poseLipY = 0f
    private var poseSurface = 0f
    private var poseWaveFrom = 0f
    private var poseWaveTo = 0f
    private var poseTiltFrom = 0f
    private var poseTiltTo = 0f
    private var poseFull = 0f
    private var poseEmpty = 0f
    private var poseW = 1f
    private var poseLip = 0f
    private var poseSteady = 1f

    // The stream in the air, one point every so often from the lip down: middle, sideways direction, half width.
    private val jetX = FloatArray(JET + 1)
    private val jetY = FloatArray(JET + 1)
    private val jetNx = FloatArray(JET + 1)
    private val jetNy = FloatArray(JET + 1)
    private val jetHalf = FloatArray(JET + 1)
    private val jet = Path()

    /** How far the bottle leans [tau] seconds into the flow: an even, gentle turn from the lip of the full bottle to the lip of what stays. */
    private fun tiltAt(tau: Float): Float = poseTiltFrom + (poseTiltTo - poseTiltFrom) * smooth((tau / poseFlowTime).coerceIn(0f, 1f))

    /** The liquid (area) still in the bottle [tau] seconds into the flow: what lies below the lip at that tilt. */
    private fun liquidAt(tau: Float): Float {
        if (tau <= 0f) return poseFull
        if (tau >= poseFlowTime) return poseEmpty
        val t = tiltAt(tau)
        return areaBelow(heightOf(lipIn, 0f, 1f, t), 1f, t).coerceIn(poseEmpty, poseFull)
    }

    /** The flow over the lip [tau] seconds into the flow, as area a second, in bottle widths. */
    private fun flowAt(tau: Float): Float {
        val d = 0.004f
        return max(0f, liquidAt(tau - d) - liquidAt(tau + d)) / (2 * d) / (poseW * poseW)
    }

    /**
     * How far from the low tip of the mouth, along the mouth, the liquid going out reaches [tau]
     * seconds into the flow: the liquid stands its head over the lip there. It is the width of
     * the stream where it leaves, and it fades in and out with the flow.
     */
    private fun reachAt(tau: Float): Float {
        val spill = spillAt(tau)
        val depth = tipDepth(tiltAt(tau), fadeAt(tau))
        return sqrt(spill * spill + depth * depth)
    }

    /** How fully the liquid runs over the lip [tau] seconds into the flow, 0 to 1: it fades in and out with the flow. */
    private fun fadeAt(tau: Float): Float =
        if (tau <= 0f || tau >= poseFlowTime) 0f else (flowAt(tau) / poseSteady).coerceIn(0f, 1f)

    /** How far along the mouth, from its outer low corner, the liquid going out reaches [tau] seconds into the flow. */
    private fun spillAt(tau: Float): Float {
        val fade = fadeAt(tau)
        if (fade <= 0f) return 0f
        val tilt = tiltAt(tau)
        val level = surface(liquidAt(tau), poseDir, tilt) + PourFlow.headFor(flowAt(tau)) * poseW
        return (poseLip + level / max(0.2f, sin(tilt))).coerceIn(0f, 2f * poseLip) * fade
    }

    /**
     * How far down the outer face of the lip the liquid runs before it leaves, at [tilt]: to the
     * low tip of the lip while the mouth points up, less as it turns down. [fade] as [fadeAt].
     */
    private fun tipDepth(tilt: Float, fade: Float): Float = LIP_FACE * poseW * (cos(tilt) / 0.2f).coerceIn(0f, 1f) * fade

    /**
     * Works out the pour at [progress] with [PourFlow]: the bottle travels over the other one and
     * tips until its liquid reaches the lip, then keeps turning at a gentle, even pace, and what
     * stands over the lip runs out (the weir law gives how fast and how thick it leaves). The
     * stream falls on a parabola and lands in the other bottle a moment later; the bottle waits
     * for the last of it to land, then goes back. Both surfaces slosh.
     */
    private fun pose(v: BottlesView, s: BottlesState, show: PourShow, progress: Float) {
        val pour = show.pour
        val w = v.w
        val gravity = PourFlow.GRAVITY * w
        val dose = v.inner * v.innerHeight / s.capacity
        val doseHeight = v.innerHeight / s.capacity
        val full = show.fromBefore.size.toFloat()
        // The bottle leans toward the middle of the board, so it never hangs out of it.
        val dir = if (v.center(pour.to) >= v.width / 2) 1f else -1f
        val total = pourMillis(s.size, pour.amount) / 1000f
        val now = progress * total
        val home = v.mouth(pour.from)
        val start = home - Offset(0f, show.lifted * v.lift)
        val target = v.mouth(pour.to)
        val overY = target.y - w * 0.95f
        // The liquid leaves over the outer corner of the lip, the low one when the bottle leans.
        val lip = v.neckWidth / 2 + w * 0.06f
        poseW = w
        poseLip = lip
        poseFull = full * dose
        poseEmpty = (full - pour.amount) * dose
        poseTiltFrom = tiltToPour(poseFull)
        poseTiltTo = tiltToPour(poseEmpty)
        val travelEnd = TRAVEL * total
        val pourEnd = (TRAVEL + POURING) * total
        // The flow stops early enough for the last of it to fall to the bottom of the other bottle.
        val deepest = v.floor(pour.to) - show.toBefore.size * doseHeight - (overY + lip * sin(poseTiltTo))
        val flowTime = max(POURING * total * 0.5f, POURING * total - PourFlow.fallTime(deepest / w) - 0.05f)
        poseFlowTime = flowTime
        poseSteady = 0.6f * (poseFull - poseEmpty) / flowTime / (w * w)
        val t = now - travelEnd
        val startX = target.x - dir * lip * cos(poseTiltFrom)
        val endX = target.x - dir * lip * cos(poseTiltTo)
        val tilt: Float
        val atX: Float
        val atY: Float
        var left = poseFull
        var surface = v.floor(pour.to) - show.toBefore.size * doseHeight
        var fall = 0f
        // Where the liquid leaves the lip, from the middle of the mouth.
        var depth = 0f
        when {
            now < travelEnd -> {
                val k = smooth(now / travelEnd)
                atX = start.x + (startX - start.x) * k
                atY = start.y + (overY - start.y) * k - sin(k * PI.toFloat()) * w * 0.4f
                tilt = poseTiltFrom * k
            }
            now < pourEnd -> {
                tilt = tiltAt(t)
                left = liquidAt(t)
                depth = tipDepth(tilt, fadeAt(t))
                val speed = PourFlow.speedOver(PourFlow.headFor(flowAt(t))) * w
                val side = dir * PourFlow.SIDEWAYS * speed
                val down = speed * DOWN
                val lipY = overY + lip * sin(tilt) + depth * cos(tilt)
                // What reaches the other bottle is what left the lip a fall earlier.
                repeat(3) {
                    fall = PourFlow.fallTime((surface - lipY) / w, down / w)
                    surface = v.floor(pour.to) - show.toBefore.size * doseHeight - (poseFull - liquidAt(t - fall)) / v.inner
                }
                // The person aims the stream: it passes the other mouth and lands as far each side of the middle.
                val toMouth = PourFlow.fallTime((target.y - lipY) / w, down / w)
                val lipX = target.x - side * (toMouth + fall) / 2
                atX = lipX - dir * (lip * cos(tilt) - depth * sin(tilt))
                atY = overY
            }
            else -> {
                val k = smooth(((now - pourEnd) / (total - pourEnd)).coerceIn(0f, 1f))
                atX = endX + (home.x - endX) * k
                atY = overY + (home.y - overY) * k - sin(k * PI.toFloat()) * w * 0.3f
                tilt = poseTiltTo * (1 - k)
                left = poseEmpty
                surface = v.floor(pour.to) - (show.toBefore.size + pour.amount) * doseHeight
            }
        }
        val landedArea = (v.floor(pour.to) - show.toBefore.size * doseHeight - surface) * v.inner
        poseX = atX
        poseY = atY
        poseTilt = tilt
        poseDir = dir
        poseLeft = left / dose
        poseLanded = (landedArea / (poseFull - poseEmpty)).coerceIn(0f, 1f)
        poseTime = t
        poseLipX = atX + dir * (lip * cos(tilt) - depth * sin(tilt))
        poseLipY = atY + lip * sin(tilt) + depth * cos(tilt)
        poseSurface = surface
        // The bottle speeding up and slowing down sideways sloshes its liquid (the surface leans
        // by the acceleration over gravity); the stream landing off the middle sloshes the other.
        val returnTime = total - pourEnd
        val fromOmega = PourFlow.sloshFrequency(v.inner / w, max(0.1f, left / v.inner / w))
        poseWaveFrom = PourFlow.slosh(now, fromOmega) { at ->
            when {
                at < travelEnd -> (startX - start.x) * (6f - 12f * at / travelEnd) / (travelEnd * travelEnd) / gravity
                at > pourEnd -> (home.x - endX) * (6f - 12f * (at - pourEnd) / returnTime) / (returnTime * returnTime) / gravity
                else -> 0f
            }
        }.coerceIn(-0.2f, 0.2f)
        val toDepth = (v.floor(pour.to) - surface) / w
        val toOmega = PourFlow.sloshFrequency(v.inner / w, toDepth)
        val strongest = 2f * (poseFull - poseEmpty) / flowTime / (w * w)
        poseWaveTo = PourFlow.slosh(t, toOmega) { at -> LANDING_PUSH * dir * min(1f, flowAt(at - fall) / strongest) }.coerceIn(-0.15f, 0.15f)
    }

    private fun DrawScope.pouring(v: BottlesView, s: BottlesState, p: Palette, show: PourShow) {
        val pour = show.pour
        val w = v.w
        val gravity = PourFlow.GRAVITY * w
        val color = p.pieces[pour.color % p.pieces.size]
        val t = poseTime
        val flowTime = poseFlowTime
        // The stream: the liquid in the air, from what left the lip last to what is about to land.
        val newest = min(t, flowTime)
        var oldest = t
        repeat(3) {
            val down = PourFlow.speedOver(PourFlow.headFor(flowAt(oldest))) * w * DOWN
            oldest = t - PourFlow.fallTime((poseSurface - poseLipY) / w, down / w)
        }
        oldest = max(0f, oldest)
        var landing = 0f
        var landX = 0f
        var hit = 0f
        if (t > 0f && newest > oldest) {
            for (i in 0..JET) {
                val e = newest - (newest - oldest) * i / JET
                val flow = flowAt(e)
                val age = t - e
                val speed = PourFlow.speedOver(PourFlow.headFor(flow)) * w
                val side = poseDir * PourFlow.SIDEWAYS * speed
                val down = speed * DOWN
                val x = poseLipX + side * age
                val y = min(poseSurface, poseLipY + down * age + gravity * age * age / 2)
                val vy = down + gravity * age
                val len = max(1e-3f, sqrt(side * side + vy * vy))
                // Toward the end air gulps into the bottle and the stream pulses as it runs.
                val glug = 1f + 0.22f * sin(2f * PI.toFloat() * PourFlow.GLUG * e) * ((e / flowTime - 0.5f) / 0.25f).coerceIn(0f, 1f)
                // It leaves as wide as the liquid over the lip, then thins by continuity as it speeds up.
                jetHalf[i] = reachAt(e) / 2 * sqrt(max(speed, 1f) / max(len, 1f)) * glug
                // The liquid runs over the lip and falls just outside the glass, its back to the lip.
                jetX[i] = x + poseDir * jetHalf[i]
                jetY[i] = y
                // Where it leaves, it is as wide across as the end of the arc over the lip.
                jetNx[i] = if (age <= 0f) -1f else -vy / len
                jetNy[i] = if (age <= 0f) 0f else side / len
                if (i == JET) {
                    landing = min(1f, flow / (2f * (poseFull - poseEmpty) / flowTime / (w * w)))
                    landX = jetX[i]
                    hit = len
                }
            }
            fillJet(color, 1f, 0f)
            fillJet(color.lighter(0.35f), 0.2f, -0.45f)
        }
        val thick = v.inner * 0.4f
        // Where the stream lands it splashes a little crown of drops and drags bubbles under.
        if (landing > 0.03f) {
            val wall = v.inner / 2 - thick * 0.2f
            val middle = v.center(pour.to)
            for (j in 0 until 6) {
                val born = (floor(t / SPLASH) - j / 2) * SPLASH
                val age = t - born
                if (age < 0f || age > 0.14f) continue
                val side = if (j % 2 == 0) 1f else -1f
                val speed = hit * (0.09f + 0.03f * (j % 3)) * landing
                val up = speed * 0.8f
                val x = (landX + side * speed * 0.6f * age).coerceIn(middle - wall, middle + wall)
                val y = poseSurface - up * age + gravity * age * age / 2
                if (y < poseSurface) drawCircle(color.lighter(0.15f), thick * 0.09f, Offset(x, y))
            }
            for (j in 0 until 3) {
                val rise = ((t * 2.2f + j / 3f) % 1f)
                val x = (landX + (j - 1) * thick * 0.35f).coerceIn(middle - wall, middle + wall)
                drawCircle(Color.White.copy(alpha = 0.35f * (1 - rise) * landing), thick * (0.08f + 0.03f * j), Offset(x, poseSurface + w * (0.35f - 0.3f * rise)))
            }
        }
        gather(show.fromBefore, show.fromBefore.size)
        trimTo(poseLeft)
        // Over the lip the liquid turns down in an arc about the low tip of the mouth, as wide
        // as the stream it becomes: from where the liquid meets the mouth to the tip, the same
        // distance all round, so the liquid in the bottle and the stream are one.
        val spill = spillAt(t)
        if (spill > 0f) {
            val tilt = poseTilt
            val dir = poseDir
            // Where the liquid going out meets the mouth, and the point of the lip it turns about.
            val meetX = poseX + dir * (poseLip - spill) * cos(tilt)
            val meetY = poseY + (poseLip - spill) * sin(tilt)
            val turnX = poseLipX
            val turnY = poseLipY
            // The liquid inside stands up to where the arc starts.
            val dose = v.inner * v.innerHeight / s.capacity
            val raise = max(0f, (poseY - meetY) - surface(poseLeft * dose, dir, tilt))
            bottle(v, p, Offset(poseX, poseY), tilt, dir, symbols = false, cork = false, wave = poseWaveFrom, raise = raise)
            val radius = sqrt((meetX - turnX) * (meetX - turnX) + (meetY - turnY) * (meetY - turnY))
            val from = kotlin.math.atan2(meetY - turnY, meetX - turnX)
            val to = if (dir > 0f) 0f else PI.toFloat()
            var sweep = to - from
            while (sweep > PI) sweep -= 2f * PI.toFloat()
            while (sweep < -PI) sweep += 2f * PI.toFloat()
            jet.reset()
            jet.moveTo(turnX, turnY)
            for (j in 0..ARC) {
                val a = from + sweep * j / ARC
                jet.lineTo(turnX + radius * cos(a), turnY + radius * sin(a))
            }
            jet.close()
            drawPath(jet, color)
        } else {
            bottle(v, p, Offset(poseX, poseY), poseTilt, poseDir, symbols = false, cork = false, wave = poseWaveFrom)
        }
    }

    /** Fills the stream, [width] of its width, moved [shift] of its width to one side. */
    private fun DrawScope.fillJet(color: Color, width: Float, shift: Float) {
        jet.reset()
        for (i in 0..JET) {
            val h = jetHalf[i] * width
            val c = jetHalf[i] * 2 * shift
            val x = jetX[i] + jetNx[i] * (c + h)
            val y = jetY[i] + jetNy[i] * (c + h)
            if (i == 0) jet.moveTo(x, y) else jet.lineTo(x, y)
        }
        for (i in JET downTo 0) {
            val h = jetHalf[i] * width
            val c = jetHalf[i] * 2 * shift
            jet.lineTo(jetX[i] + jetNx[i] * (c - h), jetY[i] + jetNy[i] * (c - h))
        }
        jet.close()
        drawPath(jet, color)
    }

    private fun DrawScope.hintMark(v: BottlesView, mouth: Offset, color: Color, dashed: Boolean) {
        val pad = v.w * 0.16f
        val r = RoundRect(
            mouth.x - v.w / 2 - pad, mouth.y - pad, mouth.x + v.w / 2 + pad, mouth.y + v.neckHeight + v.bodyHeight + pad,
            CornerRadius(v.w * 0.3f),
        )
        val path = hintPath
        path.reset()
        path.addRoundRect(r)
        drawPath(path, color, style = Stroke(v.w * 0.09f, pathEffect = if (dashed) dash else null))
    }

    private val hintPath = Path()

    /**
     * One bottle with its mouth at [mouth], leaning [tilt] radians toward [dir], holding the
     * gathered liquid. [list] is the bottle's own doses, for the symbols of the colorblind mode.
     */
    private fun DrawScope.bottle(
        v: BottlesView,
        p: Palette,
        mouth: Offset,
        tilt: Float,
        dir: Float,
        symbols: Boolean,
        cork: Boolean,
        list: List<Int>? = null,
        wave: Float = 0f,
        raise: Float = 0f,
    ) {
        val degrees = (tilt * 180f / PI.toFloat()) * dir
        val line = if (p.strongOutlines) p.text else p.text.copy(alpha = 0.5f)
        val dose = v.inner * v.innerHeight / v.capacity
        withTransform({
            translate(mouth.x, mouth.y)
            rotate(degrees, Offset.Zero)
        }) {
            drawPath(outline, p.surface.copy(alpha = 0.55f))
            clipPath(body) {
                rotate(-degrees, Offset.Zero) {
                    // A slosh leans the liquid about the middle of its surface, where the bottle's
                    // middle line crosses it, so the liquid keeps its volume.
                    var liquid = 0f
                    if (wave != 0f) for (k in 0 until layers) liquid += amounts[k] * dose
                    val brim = if (wave != 0f && layers > 0) surface(liquid, dir, tilt) else 0f
                    val lean = degrees * PI.toFloat() / 180f
                    val pivotX = if (abs(cos(lean)) > 0.25f) (brim * tan(lean)).coerceIn(-v.inner, v.inner) else 0f
                    rotate(wave * 180f / PI.toFloat(), Offset(pivotX, -brim)) {
                    var below = 0f
                    // Far enough past the glass every way, tall tubes included.
                    val far = v.w * 4 + v.bodyHeight + v.neckHeight
                    var level = -far
                    for (k in 0 until layers) {
                        below += amounts[k] * dose
                        // The liquid going out stands [raise] over the lip, on top of the rest.
                        val top = surface(below, dir, tilt) + if (k == layers - 1) raise else 0f
                        val color = p.pieces[colors[k] % p.pieces.size]
                        drawRect(color, Offset(-far, -top), Size(far * 2, top - level))
                        level = top
                    }
                    if (layers > 0) {
                        val c = p.pieces[colors[layers - 1] % p.pieces.size].lighter(0.35f)
                        drawRect(c, Offset(-far, -level), Size(far * 2, v.w * 0.05f))
                    }
                    }
                }
                // Light on the glass, leaning with the bottle.
                drawRect(Color.White.copy(alpha = 0.22f), Offset(-v.w * 0.32f, v.neckHeight), Size(v.w * 0.1f, v.bodyHeight))
            }
            drawPath(outline, line, style = Stroke(if (p.strongOutlines) v.w * 0.07f else v.w * 0.045f))
            if (symbols && list != null && tilt == 0f) {
                val step = v.innerHeight / v.capacity
                for (k in list.indices) {
                    val color = p.pieces[list[k] % p.pieces.size]
                    val mark = if (0.299f * color.red + 0.587f * color.green + 0.114f * color.blue > 0.55f) Color.Black.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.9f)
                    drawSymbol(list[k], Offset(0f, v.neckHeight + v.bodyHeight - v.glass - step * (k + 0.5f)), min(step, v.inner) * 0.42f, mark)
                }
            }
            if (cork) {
                val cw = v.neckWidth * 0.86f
                drawRoundRect(p.woodDark, Offset(-cw / 2, -v.w * 0.16f), Size(cw, v.w * 0.36f), CornerRadius(v.w * 0.06f))
                drawRoundRect(p.wood, Offset(-cw / 2 + v.w * 0.04f, -v.w * 0.13f), Size(cw - v.w * 0.08f, v.w * 0.12f), CornerRadius(v.w * 0.04f))
            }
        }
    }

    companion object {
        /** A bottle never leans past this (about 110 degrees): past level, mouth down. */
        const val MAX_TILT = 1.92f

        /** How much flatter the sponge gets when it is squeezed. */
        const val SQUASH = 0.3f

        /** Holes of the sponge: x and y (out of its width and height, from its middle) and radius (out of a tube's width). */
        private val PORES = floatArrayOf(
            -0.3f, -0.12f, 0.06f, -0.05f, 0.02f, 0.05f, 0.24f, -0.14f, 0.07f, 0.34f, 0.16f, 0.045f,
            -0.18f, 0.26f, 0.05f, 0.1f, 0.3f, 0.04f, -0.37f, 0.22f, 0.035f, 0.38f, -0.2f, 0.04f,
            -0.12f, -0.25f, 0.04f, 0.15f, 0.08f, 0.05f, -0.34f, 0.04f, 0.03f,
        )
    }
}

private fun smooth(t: Float) = t * t * (3 - 2 * t)

private fun lerp(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/** The picture of the game on the home screen. */
fun bottlesThumbnail(scope: DrawScope, p: Palette): Unit = scope.run {
    val s = BottlesState(4, listOf(listOf(0, 1, 0, 3), listOf(1, 1, 1, 1), listOf(3, 0, 3), listOf(0)))
    val painter = BottlesPainter()
    val v = painter.view(s.bottles.size, s.capacity, size.width, size.height)
    painter.draw(this, v, s, p, { 0f }, -1, 0f, null, 0f, 0f)
}
