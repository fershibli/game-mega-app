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
 * shelf.
 */
class BottlesView(val count: Int, val capacity: Int, val width: Float, val height: Float) {
    /** Height of the bottle (neck included) for a body one unit wide. */
    private val tall = capacity * DOSE + NECK

    /** The width a bottle can have on so many shelves. */
    private fun widthOn(rows: Int): Float {
        val perRow = ceil(count / rows.toFloat()).toInt()
        return min(width / perRow * 0.56f, height / (rows * (tall + LIFT + SHELF + GAP) + TOP))
    }

    /** As many shelves as make the bottles biggest: one on a wide board, more on a tall one. */
    val rows = (1..min(3, count)).maxBy { widthOn(it) * (1f - it * 0.02f) }
    val perRow = ceil(count / rows.toFloat()).toInt()
    private val column = width / perRow

    /** Width of a bottle's body; everything else is measured from it. */
    val w = widthOn(rows)
    val neckHeight = w * NECK
    val neckWidth = w * 0.6f
    val bodyHeight = w * capacity * DOSE
    val glass = w * 0.07f
    val inner = w - 2 * glass
    val bottomRadius = w * 0.3f
    val lift = w * LIFT

    /** The height of liquid a bottle holds, inside the glass. */
    val innerHeight = bodyHeight - glass

    private val centers = FloatArray(count)
    private val bottoms = FloatArray(count)

    init {
        val used = w * (rows * (tall + LIFT + SHELF + GAP) - GAP + TOP)
        var y = (height - used) / 2 + w * TOP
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
        val top = bottoms[i] - bodyHeight - neckHeight - lift
        return Rect(centers[i] - column / 2, top, centers[i] + column / 2, bottoms[i] + w * SHELF)
    }

    fun hit(pos: Offset): Int = (0 until count).firstOrNull { area(it).contains(pos) } ?: -1

    /** Every bottle's area together. */
    fun all(): Rect = (1 until count).fold(area(0)) { r, i ->
        val a = area(i)
        Rect(min(r.left, a.left), min(r.top, a.top), max(r.right, a.right), max(r.bottom, a.bottom))
    }

    /** The shelves under each row, from the first bottle of the row to the last. */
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
 * Draws the bottles. Everything the drawing needs over and over (the shape of a bottle, the
 * numbers for the tipped liquid) is kept here, made once for a size, so a frame allocates nothing.
 */
class BottlesPainter {
    private var shapeFor = -1f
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
    fun view(count: Int, capacity: Int, width: Float, height: Float): BottlesView {
        val old = view
        if (old != null && old.count == count && old.capacity == capacity && old.width == width && old.height == height) return old
        return BottlesView(count, capacity, width, height).also { view = it }
    }

    private fun shape(v: BottlesView) {
        if (shapeFor == v.w) return
        shapeFor = v.w
        val w = v.w
        val n = v.neckWidth
        val top = v.neckHeight
        val bottom = v.neckHeight + v.bodyHeight
        val shoulder = w * 0.22f
        outline.reset()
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

        val g = v.glass
        val r = v.bottomRadius - g
        body.reset()
        body.moveTo(-w / 2 + g, top)
        body.lineTo(w / 2 - g, top)
        body.lineTo(w / 2 - g, bottom - g - r)
        body.quadraticTo(w / 2 - g, bottom - g, w / 2 - g - r, bottom - g)
        body.lineTo(-w / 2 + g + r, bottom - g)
        body.quadraticTo(-w / 2 + g, bottom - g, -w / 2 + g, bottom - g - r)
        body.close()

        left = -v.inner / 2
        right = v.inner / 2
        high = -top
        low = -(bottom - g)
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
        val moving = show?.pour?.from ?: -1
        val filling = show?.pour?.to ?: -1
        for (i in s.bottles.indices) {
            if (i == moving) continue
            val bounce = if (cheer > 0f) {
                val t = ((cheer * (s.bottles.size + 3) - i) / 3f).coerceIn(0f, 1f)
                sin(t * PI.toFloat()) * v.w * 0.35f
            } else 0f
            val dx = if (i == shaking) sin(shake * PI.toFloat() * 6) * (1 - shake) * v.w * 0.14f else 0f
            val at = v.mouth(i) + Offset(dx, -liftOf(i) * v.lift - bounce)
            if (i == s.hintTo) hintMark(v, at, p.hint, dashed = true)
            if (i == s.hintFrom) hintMark(v, at, p.hint, dashed = false)
            if (i == filling && show != null) {
                val poured = pouredAt(progress, lag = 0.1f)
                gather(show.toBefore, show.toBefore.size, show.pour.color, show.pour.amount * poured)
                bottle(v, p, at, 0f, 1f, symbols = false, cork = false)
            } else {
                val b = s.bottles[i]
                gather(b, b.size)
                bottle(v, p, at, 0f, 1f, symbols = p.symbols, cork = Bottles.isComplete(b, s.capacity), list = b)
            }
        }
        if (show != null) pouring(v, s, p, show, progress)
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
        val spot = v.mouth(pour.to) - Offset(0f, v.w * 0.95f)
        val tiltStart = max(MIN_TILT, tiltToPour(full * dose))
        val tiltEnd = max(MIN_TILT, tiltToPour((full - pour.amount) * dose))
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
                at = spot
                left = full - pour.amount * pouredAt(progress, 0f)
                tilt = max(MIN_TILT, tiltToPour(left * dose))
            }
            else -> {
                val k = smooth(((progress - pourEnd) / (1 - pourEnd)).coerceIn(0f, 1f))
                at = lerp(spot, home, k) - Offset(0f, sin(k * PI.toFloat()) * v.w * 0.3f)
                tilt = tiltEnd * (1 - k)
                left = full - pour.amount
            }
        }
        // The stream: from the mouth down to the liquid of the other bottle, while it runs.
        if (progress in TRAVEL..pourEnd) {
            val q = (progress - TRAVEL) / POURING
            val into = pouredAt(progress, 0.1f)
            val surface = v.floor(pour.to) - (show.toBefore.size + pour.amount * into) * v.innerHeight / s.capacity
            val bottom = at.y + (surface - at.y) * (q / 0.1f).coerceIn(0f, 1f)
            val top = at.y + (surface - at.y) * ((q - 0.9f) / 0.1f).coerceIn(0f, 1f)
            val width = v.inner * 0.26f * (0.55f + 0.45f * (q / 0.15f).coerceIn(0f, 1f))
            val color = p.pieces[pour.color % p.pieces.size]
            if (bottom > top) {
                drawLine(color, Offset(at.x, top), Offset(at.x, bottom), width, StrokeCap.Round)
                drawLine(color.lighter(0.35f), Offset(at.x - width * 0.2f, top), Offset(at.x - width * 0.2f, bottom), width * 0.18f, StrokeCap.Round)
            }
            if (q in 0.08f..0.95f) {
                val wave = sin(q * 40f) * v.w * 0.03f
                drawCircle(color.lighter(0.2f), width * 0.35f, Offset(at.x - width * 0.9f, surface - v.w * 0.04f + wave))
                drawCircle(color.lighter(0.2f), width * 0.28f, Offset(at.x + width * 0.95f, surface - v.w * 0.03f - wave))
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
                    val side = dir * (v.neckWidth / 2 - width / 2 - v.glass * 0.3f)
                    drawLine(p.pieces[pour.color % p.pieces.size], Offset(side, v.neckHeight + v.w * 0.15f), Offset(side, v.w * 0.04f), width, StrokeCap.Round)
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
                    val far = v.w * 8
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
