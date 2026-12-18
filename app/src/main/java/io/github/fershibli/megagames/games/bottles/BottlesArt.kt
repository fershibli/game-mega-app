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
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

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
private const val TRAVEL = 0.3f
private const val POURING = 0.47f

/**
 * Moments of a pour by the sponge, out of 1: it goes down onto the tube, drinks, carries the
 * liquid over, is squeezed into the other tube, then goes back to rest.
 */
private const val DIP = 0.14f
private const val DRUNK = 0.4f
private const val CARRIED = 0.62f
private const val SQUEEZED = 0.86f

/** How long a pour lasts on screen, in milliseconds (before the player's pace is applied). */
fun pourMillis(size: Int, amount: Int): Int =
    if (size == Bottles.LARGE) 1400 + 160 * amount else 900 + 280 * min(amount, 5)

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
     * How far (radians) a bottle with [volume] of liquid leans for its liquid to reach the lip of
     * the glass: there it starts to pour.
     */
    private fun tiltToPour(volume: Float): Float {
        var lo = 0f
        var hi = MAX_TILT
        repeat(22) {
            val mid = (lo + hi) / 2
            if (areaBelow(heightOf(right, high, 1f, mid), 1f, mid) > volume) lo = mid else hi = mid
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
                val poured = if (v.tubes) squeezedAt(progress, lag = 0.08f) else pouredAt(progress, lag = 0.1f)
                gather(show.toBefore, show.toBefore.size, show.pour.color, show.pour.amount * poured)
                bottle(v, p, at, 0f, 1f, symbols = false, cork = false)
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
        } else if (show != null) pouring(v, s, p, show, progress)
    }

    /** How much of the liquid the sponge has drunk at [progress] (0 to 1). */
    private fun drunkAt(progress: Float): Float = smooth(((progress - DIP) / (DRUNK - DIP)).coerceIn(0f, 1f))

    /** How much the sponge has squeezed into the other tube at [progress], [lag] behind (the drops fall). */
    private fun squeezedAt(progress: Float, lag: Float): Float {
        val q = ((progress - CARRIED) / (SQUEEZED - CARRIED) - lag) / (1 - lag)
        return smooth(q.coerceIn(0f, 1f))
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
                soaked = 1f - smooth(q)
                squash = smooth((q / 0.25f).coerceIn(0f, 1f)) * (1f - smooth(((q - 0.8f) / 0.2f).coerceIn(0f, 1f)))
                // Drops running down from the sponge onto the liquid of the other tube.
                val into = squeezedAt(progress, 0.08f)
                val surface = v.floor(pour.to) - (show.toBefore.size + pour.amount * into) * doseHeight
                val bottom = at.y - v.spongeHeight / 2 + v.spongeHeight * (1f - SQUASH * squash)
                val width = v.inner * 0.22f * (q / 0.1f).coerceIn(0f, 1f) * ((1f - q) / 0.12f).coerceIn(0f, 1f)
                if (width > 0f && surface > bottom) {
                    drawLine(color, Offset(at.x, bottom), Offset(at.x, surface), width, StrokeCap.Round)
                    for (j in 0 until 3) {
                        val f = (q * 4f + j / 3f) % 1f
                        drawCircle(color, width * 0.45f, Offset(at.x + (j - 1) * width * 0.9f, bottom + (surface - bottom) * f))
                    }
                }
            }
            else -> {
                val k = smooth(((progress - SQUEEZED) / (1 - SQUEEZED)).coerceIn(0f, 1f))
                at = lerp(over, park, k) - Offset(0f, sin(k * PI.toFloat()) * v.w * 0.3f)
                soaked = 0f
            }
        }
        sponge(v, p, at, soaked, pour.color, squash)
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

    /** How much of the pour has run out of the bottle at [progress] (0 to 1), [lag] behind. */
    private fun pouredAt(progress: Float, lag: Float): Float {
        val q = ((progress - TRAVEL) / POURING - lag) / (1 - lag)
        return smooth(q.coerceIn(0f, 1f))
    }

    private fun DrawScope.pouring(v: BottlesView, s: BottlesState, p: Palette, show: PourShow, progress: Float) {
        val pour = show.pour
        val dose = v.inner * v.innerHeight / s.capacity
        val full = show.fromBefore.size.toFloat()
        // The bottle leans toward the middle of the board, so it never hangs out of it.
        val dir = if (v.center(pour.to) >= v.width / 2) 1f else -1f
        val start = v.mouth(pour.from) - Offset(0f, show.lifted * v.lift)
        val home = v.mouth(pour.from)
        val over = v.mouth(pour.to) - Offset(0f, v.w * 0.95f)
        val tiltStart = max(MIN_TILT, tiltToPour(full * dose))
        val tiltEnd = max(MIN_TILT, tiltToPour((full - pour.amount) * dose))
        // The liquid leaves over the low corner of the lip, so that corner, not the middle of
        // the mouth, goes right over the other bottle and the stream falls clear of the glass.
        val lip = if (v.tubes) v.w / 2 + v.w * 0.08f else v.neckWidth / 2 + v.w * 0.06f
        val spot = over - Offset(dir * lip * cos(tiltStart), 0f)
        val pourEnd = TRAVEL + POURING
        val at: Offset
        val tilt: Float
        val left: Float
        when {
            progress < TRAVEL -> {
                val k = smooth(progress / TRAVEL)
                at = lerp(start, spot, k) - Offset(0f, sin(k * PI.toFloat()) * v.w * 0.4f)
                tilt = tiltStart * k
                left = full
            }
            progress < pourEnd -> {
                left = full - pour.amount * pouredAt(progress, 0f)
                tilt = max(MIN_TILT, tiltToPour(left * dose))
                at = over - Offset(dir * lip * cos(tilt), 0f)
            }
            else -> {
                val k = smooth(((progress - pourEnd) / (1 - pourEnd)).coerceIn(0f, 1f))
                at = lerp(over - Offset(dir * lip * cos(tiltEnd), 0f), home, k) - Offset(0f, sin(k * PI.toFloat()) * v.w * 0.3f)
                tilt = tiltEnd * (1 - k)
                left = full - pour.amount
            }
        }
        // The stream: from the mouth down to the liquid of the other bottle, while it runs.
        if (progress in TRAVEL..pourEnd) {
            val q = (progress - TRAVEL) / POURING
            val into = pouredAt(progress, 0.1f)
            val surface = v.floor(pour.to) - (show.toBefore.size + pour.amount * into) * v.innerHeight / s.capacity
            val x = over.x
            val from = at.y + lip * sin(tilt)
            val bottom = from + (surface - from) * (q / 0.1f).coerceIn(0f, 1f)
            val top = from + (surface - from) * ((q - 0.9f) / 0.1f).coerceIn(0f, 1f)
            val width = v.inner * 0.26f * (0.55f + 0.45f * (q / 0.15f).coerceIn(0f, 1f))
            val color = p.pieces[pour.color % p.pieces.size]
            if (bottom > top) {
                drawLine(color, Offset(x, top), Offset(x, bottom), width, StrokeCap.Butt)
                drawLine(color.lighter(0.35f), Offset(x - width * 0.2f, top), Offset(x - width * 0.2f, bottom), width * 0.18f, StrokeCap.Butt)
            }
            if (q in 0.08f..0.95f) {
                val wave = sin(q * 40f) * v.w * 0.03f
                drawCircle(color.lighter(0.2f), width * 0.35f, Offset(x - width * 0.9f, surface - v.w * 0.04f + wave))
                drawCircle(color.lighter(0.2f), width * 0.28f, Offset(x + width * 0.95f, surface - v.w * 0.03f - wave))
            }
        }
        gather(show.fromBefore, show.fromBefore.size)
        trimTo(left)
        bottle(v, p, at, tilt, dir, symbols = false, cork = false)
        // While it pours, the liquid runs along the neck to the mouth.
        if (progress > TRAVEL && progress < pourEnd - 0.02f) {
            val q = (progress - TRAVEL) / POURING
            val width = v.inner * 0.26f * (q / 0.1f).coerceIn(0f, 1f) * ((1f - q) / 0.08f).coerceIn(0f, 1f)
            if (width > 0f) {
                withTransform({
                    translate(at.x, at.y)
                    rotate(tilt * 180f / PI.toFloat() * dir, Offset.Zero)
                }) {
                    // Inside the glass only, along the low wall of the neck.
                    clipPath(body) {
                        val side = dir * (v.neckWidth / 2 - v.glass - width / 2)
                        drawLine(p.pieces[pour.color % p.pieces.size], Offset(side, v.neckHeight + v.w * 0.3f), Offset(side, -width), width, StrokeCap.Round)
                    }
                }
            }
        }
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
                    var below = 0f
                    // Far enough past the glass every way, tall tubes included.
                    val far = v.w * 4 + v.bodyHeight + v.neckHeight
                    var level = -far
                    for (k in 0 until layers) {
                        below += amounts[k] * dose
                        val top = surface(below, dir, tilt)
                        val color = p.pieces[colors[k] % p.pieces.size]
                        drawRect(color, Offset(-far, -top), Size(far * 2, top - level))
                        level = top
                    }
                    if (layers > 0) {
                        val c = p.pieces[colors[layers - 1] % p.pieces.size].lighter(0.35f)
                        drawRect(c, Offset(-far, -level), Size(far * 2, v.w * 0.05f))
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

        /** A pouring bottle leans at least this much (about 55 degrees), even when full. */
        const val MIN_TILT = 0.96f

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
