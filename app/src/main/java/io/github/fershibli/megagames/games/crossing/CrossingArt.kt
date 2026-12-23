package io.github.fershibli.megagames.games.crossing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import io.github.fershibli.megagames.core.ColorMode
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.PixelColors
import io.github.fershibli.megagames.ui.art.adaptedTo
import io.github.fershibli.megagames.ui.art.pixelArt
import io.github.fershibli.megagames.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

/*
 * The crossing in pixel art, seen from above: a meadow at the bottom, grey roads with dashed
 * lines, blue rivers with ripples, strips of grass with flowers and, at the top, a garden behind a
 * little fence. Vehicles and logs are drawn from above; the animals face the player so their
 * faces are easy to see. A square of the crossing is [CELL_DOTS] dots wide.
 */

private const val CELL_DOTS = 12

/** Where the crossing is on the screen, for drawing and for touches alike. */
class CrossingView(val left: Float, val top: Float, val dot: Float) {
    val cell get() = dot * CELL_DOTS
    val width get() = cell * Crossing.COLS
    val height get() = cell * Crossing.ROWS

    /** Screen x of a position in steps. */
    fun x(steps: Float) = left + steps * cell / Crossing.STEPS

    /** Top of row [row] (row 0 is at the bottom). */
    fun rowTop(row: Float) = top + (Crossing.ROWS - 1 - row) * cell

    fun rowRect(row: Int) = Rect(left, rowTop(row.toFloat()), left + width, rowTop(row.toFloat()) + cell)
    fun all() = Rect(left, top, left + width, top + height)

    /** The square the animal stands on, at ([row], [x] in steps). */
    fun animalRect(row: Float, x: Float) = Rect(x(x), rowTop(row), x(x) + cell, rowTop(row) + cell)

    companion object {
        /** The largest crossing that fits in [width] × [height], in whole screen pixels per dot when it can. */
        fun of(width: Float, height: Float): CrossingView {
            val raw = min(width / (Crossing.COLS * CELL_DOTS), height / (Crossing.ROWS * CELL_DOTS))
            val dot = if (raw >= 1f) floor(raw) else raw
            return CrossingView(
                floor((width - Crossing.COLS * CELL_DOTS * dot) / 2),
                floor((height - Crossing.ROWS * CELL_DOTS * dot) / 2),
                dot,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The animals (12 x 12 dots, facing the player).
// ---------------------------------------------------------------------------------------------

private val animalArt: List<PixelArt> = listOf(
    // A round yellow chick with little wings and orange feet.
    pixelArt(
        "d=8A5A00 y=FFD54F l=FFF0A0 k=2B2622 o=F57C00",
        "....dddd....",
        "...dyyyyd...",
        "..dyyyyyyd..",
        "..dykyykyd..",
        ".dyyyooyyyd.",
        "dlyyyyyyyyld",
        "dlyyyyyyyyld",
        ".dlyyyyyyld.",
        "..dyyyyyyd..",
        "...dddddd...",
        "....o..o....",
        "...oo..oo...",
    ),
    // A white bunny with long pink ears.
    pixelArt(
        "d=5D4E44 w=F7F2EC g=C9BFB5 p=F48FB1 k=2B2622 n=E57373",
        "..ddd..ddd..",
        "..dpd..dpd..",
        "..dpd..dpd..",
        ".dwwwwwwwwd.",
        "dwwwwwwwwwwd",
        "dwwkwwwwkwwd",
        "dwwwwnnwwwwd",
        "dgwwwwwwwwgd",
        ".dgwwwwwwgd.",
        ".dwgwwwwgwd.",
        "..dwwwwwwd..",
        "..dddddddd..",
    ),
    // A green turtle peeking out of its patterned shell.
    pixelArt(
        "d=2E4A1E h=A5C96A k=2B2622 s=6FA84A S=3F7A2E",
        "....dddd....",
        "...dhhhhd...",
        "...dkhhkd...",
        "..ddhhhhdd..",
        ".dsSssssSsd.",
        "dhsSSssSSshd",
        "dssSsSSsSssd",
        "dsSssSSssSsd",
        "dhsSSssSSshd",
        ".dssssssssd.",
        "..dddddddd..",
        ".....dd.....",
    ),
    // A brown hedgehog with a cream face and a black nose.
    pixelArt(
        "B=4E3220 b=8D5E3C f=F0D9B5 k=2B2622 n=2B2622",
        "..B.B..B.B..",
        ".BbBbBBbBbB.",
        "BbbBbbbbBbbB",
        "bBbbffffbbBb",
        "Bbbfkffkfbbb",
        "bBbffnnffbBb",
        "BbbbffffbbbB",
        "bBbbbffbbbBb",
        ".bBbbbbbbBb.",
        "..bBbbbbBb..",
        "...ff..ff...",
        "............",
    ),
)

/** The picture of animal [i] (see [Crossing.VARIANTS]) in the colors of [p]. */
fun crossingAnimal(i: Int, p: Palette): PixelArt = animalArt[i.coerceIn(0, animalArt.lastIndex)].adaptedTo(p)

// ---------------------------------------------------------------------------------------------
// Vehicles and logs, drawn from above with their front to the right.
// ---------------------------------------------------------------------------------------------

private class Grid(val w: Int, val h: Int) {
    val g = Array(h) { CharArray(w) { '.' } }
    fun fill(x0: Int, y0: Int, x1: Int, y1: Int, c: Char) {
        for (y in y0..y1) for (x in x0..x1) if (x in 0 until w && y in 0 until h) g[y][x] = c
    }
    fun rows() = g.map { String(it) }
}

/** Small cars, a van and a little bus; [color] picks the car's paint. */
private fun vehicleRows(length: Int): List<String> {
    val w = length * CELL_DOTS - 2
    val h = 10
    val g = Grid(w, h)
    val axles = if (length == 1) listOf(1, w - 4) else listOf(2, w - 6)
    for (ax in axles) {
        g.fill(ax, 0, ax + 2, 0, 'k')
        g.fill(ax, h - 1, ax + 2, h - 1, 'k')
    }
    g.fill(0, 1, w - 1, h - 2, 'R')
    g.fill(1, 2, w - 2, h - 3, 'r')
    // Windscreen at the front, and lights.
    g.fill(w - 4, 2, w - 3, h - 3, 'w')
    g.fill(w - 1, 2, w - 1, 2, 'y')
    g.fill(w - 1, h - 3, w - 1, h - 3, 'y')
    g.fill(0, 2, 0, 2, 'e')
    g.fill(0, h - 3, 0, h - 3, 'e')
    when (length) {
        1 -> g.fill(1, 3, 2, h - 4, 'w') // rear window
        2 -> g.fill(2, 3, w - 7, h - 4, 'l') // a long light roof
        else -> {
            // A bus: a light roof with three vents.
            g.fill(2, 3, w - 7, h - 4, 'l')
            for (k in 0 until 3) {
                val x = 5 + k * (w - 14) / 3
                g.fill(x, 4, x + 2, h - 5, 'v')
            }
        }
    }
    return g.rows()
}

private val carPaints = listOf("E53935", "1E88E5", "FDD835", "43A047")

private fun vehicleArt(length: Int, kind: Int): PixelArt {
    val paint = when (length) {
        1 -> carPaints[kind % carPaints.size]
        2 -> if (kind % 2 == 0) "26A69A" else "8E6CC2"
        else -> "FB8C00"
    }
    return pixelArt("k=262626 R=${dark(paint)} r=$paint w=B3E5FC y=FFF59D e=D32F2F l=${light(paint)} v=5D5D5D", *vehicleRows(length.coerceIn(1, 3)).toTypedArray())
}

/** A log [length] squares long: bark with lines and cut ends with rings; kind 1 has moss. */
private fun logArt(length: Int, kind: Int): PixelArt {
    val w = length * CELL_DOTS - 2
    val h = 10
    val g = Grid(w, h)
    g.fill(1, 0, w - 2, h - 1, 'D')
    g.fill(0, 1, w - 1, h - 2, 'D')
    g.fill(2, 1, w - 3, h - 2, 'b')
    // Lines along the bark.
    for (x in 4 until w - 4 step 5) g.fill(x, 3, x + 2, 3, 'B')
    for (x in 6 until w - 4 step 6) g.fill(x, 6, x + 3, 6, 'B')
    if (kind == 1) for (x in 5 until w - 6 step 9) g.fill(x, 1, x + 2, 2, 'm')
    // The cut ends.
    for (end in listOf(0, w - 3)) {
        g.fill(end, 2, end + 2, h - 3, 'c')
        g.fill(end + 1, 4, end + 1, h - 5, 'D')
    }
    return pixelArt("D=5D3A1F b=9C6B45 B=7A5230 c=E8C99A m=6FA84A", *g.rows().toTypedArray())
}

private fun dark(hex: String) = shade(hex, 0.6f)
private fun light(hex: String) = shade(hex, 1.25f)
private fun shade(hex: String, f: Float): String {
    val v = hex.toLong(16)
    fun c(shift: Int) = (((v shr shift) and 0xFF) * f).toInt().coerceIn(0, 255).toString(16).padStart(2, '0').uppercase()
    return c(16) + c(8) + c(0)
}

private val vehicles = HashMap<Int, PixelArt>()
private val logs = HashMap<Int, PixelArt>()

private fun vehicle(length: Int, kind: Int, p: Palette): PixelArt =
    synchronized(vehicles) { vehicles.getOrPut(length * 16 + kind) { vehicleArt(length, kind) } }.adaptedTo(p)

private fun log(length: Int, kind: Int, p: Palette): PixelArt =
    synchronized(logs) { logs.getOrPut(length * 16 + kind) { logArt(length, kind) } }.adaptedTo(p)

// ---------------------------------------------------------------------------------------------
// The scene.
// ---------------------------------------------------------------------------------------------

private val ROAD = Color(0xFF6E6A66)
private val ROAD_LINE = Color(0xFFF5EBD0)
private val FLOWERS = listOf(Color(0xFFFFF3D6), Color(0xFFFFD54F), Color(0xFFF48FB1), Color(0xFFB39DDB))

/** Everything [drawCrossing] needs about how the animal looks right now. */
class AnimalPose(
    var row: Float = 0f,
    var x: Float = 0f,
    /** Height of the hop, 0 to 1. */
    var lift: Float = 0f,
    var animal: Int = 0,
    var mishap: CrossingEvent = CrossingEvent.NONE,
    /** 0 to 1 through the fright or the cheer. */
    var progress: Float = 0f,
    var cheering: Boolean = false,
)

/** Draws the whole crossing at [tick] (the things glide with it), with the animal as [pose] says. */
fun DrawScope.drawCrossing(v: CrossingView, lanes: List<Lane>, tick: Float, pose: AnimalPose, p: Palette) {
    val c = PixelColors.of(p)
    val d = v.dot
    for (row in lanes.indices) drawRow(v, lanes, row, tick, c, p)
    // The animal, a shadow under it while it hops.
    val r = v.animalRect(pose.row, pose.x)
    val art = crossingAnimal(pose.animal, p)
    val lift = pose.lift * v.cell * 0.35f
    if (pose.lift > 0f) drawOval(Color.Black.copy(alpha = 0.18f), Offset(r.left + 2 * d, r.bottom - 3 * d), Size(r.width - 4 * d, 2 * d))
    when (pose.mishap) {
        CrossingEvent.SPLASH -> {
            // Half in the water, with rings around it.
            val sink = (0.25f + 0.25f * pose.progress) * v.cell
            clipRect(r.left - v.cell, r.top - v.cell, r.right + v.cell, r.bottom - sink + d * 2) {
                art.draw(this, r.left, r.top + sink, d)
            }
            val ring = c.waterLight
            val grow = pose.progress
            drawOval(ring, Offset(r.left - grow * 3 * d, r.bottom - sink - d), Size(r.width + grow * 6 * d, 3 * d), style = androidx.compose.ui.graphics.drawscope.Stroke(d))
            for (k in 0 until 4) {
                val angle = PI * (0.15 + 0.7 * k / 3.0)
                val up = sin(angle).toFloat() * (1f - (pose.progress - 0.5f) * (pose.progress - 0.5f) * 4f).coerceAtLeast(0f)
                drawRect(ring, Offset(r.center.x + kotlin.math.cos(angle).toFloat() * v.cell * 0.6f, r.top + v.cell * 0.4f - up * v.cell * 0.5f), Size(d * 2, d * 2))
            }
        }
        CrossingEvent.BUMP -> {
            // A little shake, a puff of dust and stars going round its head.
            val shake = sin(pose.progress * 6 * PI).toFloat() * d
            art.draw(this, r.left + shake, r.top, d)
            val puff = Color.White.copy(alpha = (1f - pose.progress).coerceIn(0f, 0.8f))
            drawCircle(puff, v.cell * (0.25f + 0.2f * pose.progress), Offset(r.left, r.bottom - 2 * d))
            drawCircle(puff, v.cell * (0.22f + 0.2f * pose.progress), Offset(r.right, r.bottom - 3 * d))
            for (k in 0 until 3) {
                val a = 2 * PI * (k / 3.0 + pose.progress)
                val sx = r.center.x + kotlin.math.cos(a).toFloat() * v.cell * 0.45f
                val sy = r.top + v.cell * 0.05f + sin(a).toFloat() * v.cell * 0.12f
                drawStar(Offset(sx, sy), d, c.sun)
            }
        }
        else -> {
            art.draw(this, r.left, r.top - lift, d)
            if (pose.cheering) {
                // Little hearts rise from the garden.
                for (k in 0 until 3) {
                    val t = ((pose.progress + k / 3f) % 1f)
                    val hx = r.left + v.cell * (0.1f + 0.4f * k)
                    val hy = r.top - t * v.cell * 0.9f
                    drawHeart(Offset(hx, hy), d, Color(0xFFE57373).copy(alpha = 1f - t))
                }
            }
        }
    }
    if (p.strongOutlines) drawRect(c.outline, Offset(v.left, v.top), Size(v.width, v.height), style = androidx.compose.ui.graphics.drawscope.Stroke(d))
}

private fun DrawScope.drawRow(v: CrossingView, lanes: List<Lane>, row: Int, tick: Float, c: PixelColors, p: Palette) {
    val lane = lanes[row]
    val d = v.dot
    val top = v.rowTop(row.toFloat())
    val cell = v.cell
    when (lane.kind) {
        RowKind.GRASS, RowKind.HOME -> {
            drawRect(c.grass, Offset(v.left, top), Size(v.width, cell))
            // Tufts and flowers in a pattern that is the same every time.
            for (col in 0 until Crossing.COLS) {
                val h = (row * 31 + col * 17) % 11
                val x = v.left + col * cell
                drawRect(c.grassDark, Offset(x + (h % 8 + 2) * d, top + (h % 5 + 3) * d), Size(d, 2 * d))
                drawRect(c.grassDark, Offset(x + ((h + 5) % 9 + 1) * d, top + ((h + 3) % 6 + 4) * d), Size(d, 2 * d))
                if (h % 4 == 0) {
                    val f = PixelColors.adapt(FLOWERS[(row + col) % FLOWERS.size], p)
                    val fx = x + (h % 7 + 3) * d
                    val fy = top + (h % 5 + 4) * d
                    drawRect(f, Offset(fx - d, fy), Size(3 * d, d))
                    drawRect(f, Offset(fx, fy - d), Size(d, 3 * d))
                    drawRect(c.sun, Offset(fx, fy), Size(d, d))
                }
            }
            if (lane.kind == RowKind.HOME) drawGarden(v, top, c, p)
        }
        RowKind.ROAD -> {
            drawRect(PixelColors.adapt(ROAD, p), Offset(v.left, top), Size(v.width, cell))
            // A kerb next to grass, a dashed line next to another road.
            val above = lanes.getOrNull(row + 1)?.kind
            val below = lanes.getOrNull(row - 1)?.kind
            if (above != RowKind.ROAD) drawRect(c.stone, Offset(v.left, top), Size(v.width, d))
            else for (k in 0 until Crossing.COLS) drawRect(PixelColors.adapt(ROAD_LINE, p), Offset(v.left + (k * CELL_DOTS + 3) * d, top - d / 2), Size(6 * d, d))
            if (below != RowKind.ROAD) drawRect(c.stone, Offset(v.left, top + cell - d), Size(v.width, d))
            drawThings(v, lane, top, tick, p, road = true)
        }
        RowKind.RIVER -> {
            drawRect(c.water, Offset(v.left, top), Size(v.width, cell))
            // Ripples drifting slowly downstream.
            val drift = (tick / (lane.period * 2f)) * lane.dir
            for (k in 0 until Crossing.COLS + 1) {
                val base = ((k * CELL_DOTS + (row * 5) % CELL_DOTS + drift) % (Crossing.COLS * CELL_DOTS) + Crossing.COLS * CELL_DOTS) % (Crossing.COLS * CELL_DOTS)
                val y = top + (((k + row) % 3) * 3 + 2) * d
                drawRect(c.waterLight, Offset(v.left + floor(base) * d, y), Size(3 * d, d))
            }
            val above = lanes.getOrNull(row + 1)?.kind
            if (above != RowKind.RIVER) drawRect(c.soil, Offset(v.left, top), Size(v.width, d))
            val below = lanes.getOrNull(row - 1)?.kind
            if (below != RowKind.RIVER) drawRect(c.soil, Offset(v.left, top + cell - d), Size(v.width, d))
            drawThings(v, lane, top, tick, p, road = false)
        }
    }
}

/** The vehicles or logs of a lane, clipped to the crossing (they come and go at the sides). */
private fun DrawScope.drawThings(v: CrossingView, lane: Lane, top: Float, tick: Float, p: Palette, road: Boolean) {
    val d = v.dot
    clipRect(v.left, top, v.left + v.width, top + v.cell) {
        for (i in 0 until lane.count) {
            val art = if (road) vehicle(lane.lengths[i], lane.kinds[i], p) else log(lane.lengths[i], lane.kinds[i], p)
            val at = lane.leftSmooth(i, tick)
            for (shift in intArrayOf(0, -Crossing.LOOP)) {
                val x = v.x(at + shift) + d
                if (x > v.left + v.width || x + art.width * d < v.left) continue
                art.draw(this, x, top + d, d, flipX = road && lane.dir < 0)
            }
        }
    }
}

/** The garden at the top: a little fence with a gate in the middle. */
private fun DrawScope.drawGarden(v: CrossingView, top: Float, c: PixelColors, p: Palette) {
    val d = v.dot
    val fence = c.cream
    drawRect(c.woodDark, Offset(v.left, top + 2 * d), Size(v.width, d))
    drawRect(fence, Offset(v.left, top + 3 * d), Size(v.width, d))
    for (k in 0 until Crossing.COLS * 3) {
        val x = v.left + (k * 4 + 1) * d
        drawRect(fence, Offset(x, top), Size(2 * d, 6 * d))
        drawRect(c.woodDark, Offset(x, top + 6 * d), Size(2 * d, d))
    }
    if (p.mode == ColorMode.HIGH_CONTRAST) drawRect(c.outline, Offset(v.left, top + 7 * d), Size(v.width, d))
}

private fun DrawScope.drawStar(at: Offset, d: Float, color: Color) {
    drawRect(color, Offset(at.x - d, at.y), Size(3 * d, d))
    drawRect(color, Offset(at.x, at.y - d), Size(d, 3 * d))
}

private fun DrawScope.drawHeart(at: Offset, d: Float, color: Color) {
    drawRect(color, Offset(at.x, at.y), Size(2 * d, d))
    drawRect(color, Offset(at.x + 3 * d, at.y), Size(2 * d, d))
    drawRect(color, Offset(at.x - d, at.y + d), Size(7 * d, 2 * d))
    drawRect(color, Offset(at.x, at.y + 3 * d), Size(5 * d, d))
    drawRect(color, Offset(at.x + d, at.y + 4 * d), Size(3 * d, d))
    drawRect(color, Offset(at.x + 2 * d, at.y + 5 * d), Size(d, d))
}

/** A heart for the status line, [full] or empty, filling the drawing area. */
fun DrawScope.drawLifeHeart(full: Boolean, p: Palette) {
    val d = min(size.width / 7f, size.height / 6f)
    val at = Offset((size.width - 7 * d) / 2 + d, (size.height - 6 * d) / 2)
    val red = PixelColors.adapt(Color(0xFFE53935), p)
    drawHeart(at, d, if (full) red else p.text.copy(alpha = 0.22f))
}

/** Home screen picture: a bunny between a road and a river, a car and a log passing by. */
fun crossingThumbnail(scope: DrawScope, p: Palette) {
    val lanes = listOf(
        Lane(RowKind.GRASS),
        Lane(RowKind.ROAD, 1, 4, intArrayOf(18, 40), intArrayOf(1, 2), intArrayOf(0, 0)),
        Lane(RowKind.GRASS),
        Lane(RowKind.RIVER, -1, 4, intArrayOf(28), intArrayOf(3), intArrayOf(1)),
        Lane(RowKind.HOME),
    )
    // The thumbnail shows five rows of five squares, centered in any proportion.
    with(scope) {
        val side = min(size.width, size.height)
        val dot = side / (5 * CELL_DOTS)
        val left = (size.width - side) / 2
        val top = (size.height - side) / 2
        drawRect(PixelColors.of(p).grass)
        val view = ThumbView(left, top, dot)
        for (row in lanes.indices) drawThumbRow(view, lanes, row, p)
        crossingAnimal(1, p).draw(this, left + 2 * CELL_DOTS * dot, top + (4 - 2) * CELL_DOTS * dot, dot)
    }
}

private class ThumbView(val left: Float, val top: Float, val dot: Float)

private fun DrawScope.drawThumbRow(t: ThumbView, lanes: List<Lane>, row: Int, p: Palette) {
    // Five squares of the crossing, its rows counted from the bottom like the game.
    val v = CrossingView(t.left - 2 * CELL_DOTS * t.dot, t.top - (Crossing.ROWS - lanes.size) * CELL_DOTS * t.dot, t.dot)
    clipRect(t.left, t.top, t.left + 5 * CELL_DOTS * t.dot, t.top + 5 * CELL_DOTS * t.dot) {
        drawRow(v, lanes, row, 0f, PixelColors.of(p), p)
    }
}
