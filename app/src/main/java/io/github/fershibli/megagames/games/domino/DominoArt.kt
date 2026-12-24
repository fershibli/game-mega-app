package io.github.fershibli.megagames.games.domino

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.fershibli.megagames.ui.art.darker
import io.github.fershibli.megagames.ui.art.lighter
import io.github.fershibli.megagames.ui.theme.Palette

/**
 * Where a tile of the line lies, in cells (a tile is 2 × 1 cells): [x], [y] is its top-left corner,
 * [vertical] tiles stand on end at the turns of the line. [leftFirst] says that the number on the
 * tile's left in the line ([Placed.left]) is drawn on its left (or top) half.
 */
data class TileBox(val x: Float, val y: Float, val vertical: Boolean, val leftFirst: Boolean = true) {
    val w get() = if (vertical) 1f else 2f
    val h get() = if (vertical) 2f else 1f
}

/** The line laid out on the table, and where the next tile of each end would go. */
data class LineLayout(val tiles: List<TileBox>, val leftSlot: TileBox, val rightSlot: TileBox) {
    private val all get() = tiles + leftSlot + rightSlot
    val minX get() = all.minOf { it.x }
    val maxX get() = all.maxOf { it.x + it.w }
    val minY get() = all.minOf { it.y }
    val maxY get() = all.maxOf { it.y + it.h }
}

/**
 * Lays the line out as on a real table: the first tile of the hand in the middle, the right arm
 * growing to the right and turning down at the edge, the left arm growing to the left and turning
 * up, so the line snakes across the table and every tile touches the one it matches.
 */
object DominoLayout {
    /** Cells on each side of the middle before the line turns (5 tiles to a row). */
    const val BOUND = 5f
    const val WIDTH = BOUND * 2 + 2

    private class Arm(var edge: Float, var dir: Int, val down: Int) {
        var row = 0
        var corner = Float.NaN
        val rowY get() = row * 2f

        /** The box of the next tile of this arm, moving on. [awayLeft]: the arm grows toward the line's left. */
        fun next(awayLeft: Boolean): TileBox {
            if (!corner.isNaN()) {
                // Under (or above) the turn, the tile half matching it touches it.
                val cx = corner
                corner = Float.NaN
                val box = if (dir < 0) TileBox(cx - 1, rowY - 0.5f, false, leftFirst(awayLeft)) else TileBox(cx, rowY - 0.5f, false, leftFirst(awayLeft))
                edge = if (dir < 0) cx - 1 else cx + 2
                return box
            }
            val fits = if (dir > 0) edge + 2 <= BOUND else edge - 2 >= -BOUND
            if (fits) {
                val x = if (dir > 0) edge else edge - 2
                edge += 2 * dir
                return TileBox(x, rowY - 0.5f, false, leftFirst(awayLeft))
            }
            // The turn: a tile on end at the edge, then the next row runs the other way.
            val cx = if (dir > 0) edge else edge - 1
            val top = if (down > 0) rowY - 0.5f else rowY - 1.5f
            corner = cx
            row += down
            dir = -dir
            // Going down, the half that touches the line so far is the top one; going up, the bottom one.
            return TileBox(cx, top, true, leftFirst = true)
        }

        /** Which half shows [Placed.left]: the half nearer the middle on the right arm, the farther one on the left. */
        private fun leftFirst(awayLeft: Boolean) = if (awayLeft) dir < 0 else dir > 0
    }

    fun layout(size: Int, leftCount: Int): LineLayout {
        val origin = TileBox(-1f, -0.5f, false)
        if (size == 0) return LineLayout(emptyList(), origin, origin)
        val boxes = arrayOfNulls<TileBox>(size)
        boxes[leftCount] = origin
        val right = Arm(1f, 1, 1)
        for (i in leftCount + 1 until size) boxes[i] = right.next(awayLeft = false)
        val left = Arm(-1f, -1, -1)
        for (i in leftCount - 1 downTo 0) boxes[i] = left.next(awayLeft = true)
        return LineLayout(boxes.map { it!! }, left.next(awayLeft = true), right.next(awayLeft = false))
    }
}

/** Ink of the pips: near black on the ivory tiles in every color mode. */
private val PIP = Color(0xFF1E272C)

/** The pips of [n] (0 to 6) in a square half of a tile. */
private fun DrawScope.pips(n: Int, center: Offset, half: Float, ink: Color) {
    val d = half * 0.52f
    val r = half * 0.17f
    fun dot(dx: Int, dy: Int) = drawCircle(ink, r, center + Offset(dx * d, dy * d))
    when (n) {
        1 -> dot(0, 0)
        2 -> { dot(-1, -1); dot(1, 1) }
        3 -> { dot(-1, -1); dot(0, 0); dot(1, 1) }
        4 -> { dot(-1, -1); dot(1, -1); dot(-1, 1); dot(1, 1) }
        5 -> { dot(-1, -1); dot(1, -1); dot(0, 0); dot(-1, 1); dot(1, 1) }
        6 -> { dot(-1, -1); dot(1, -1); dot(-1, 0); dot(1, 0); dot(-1, 1); dot(1, 1) }
    }
}

/**
 * One tile face up: [first] on the left (or top) half and [second] on the other.
 * [ring] outlines it (chosen tile, hint), [dimmed] greys a tile that cannot be played now.
 */
fun DrawScope.drawTile(
    first: Int, second: Int, topLeft: Offset, size: Size, p: Palette,
    ring: Color? = null, dimmed: Boolean = false,
) {
    val vertical = size.height > size.width
    val short = minOf(size.width, size.height)
    val r = CornerRadius(short * 0.16f)
    // A shadow under the tile, then the ivory face with a soft shine.
    drawRoundRect(Color.Black.copy(alpha = 0.28f), topLeft + Offset(short * 0.05f, short * 0.07f), size, r)
    drawRoundRect(
        Brush.linearGradient(listOf(p.tileFace.lighter(0.25f), p.tileFace, p.tileFace.darker(0.06f)), topLeft, topLeft + Offset(size.width, size.height)),
        topLeft, size, r,
    )
    val edge = if (p.strongOutlines) Color.Black else p.tileFace.darker(0.45f)
    drawRoundRect(edge, topLeft, size, r, style = Stroke(short * if (p.strongOutlines) 0.07f else 0.035f))
    val half = short / 2
    val c1: Offset
    val c2: Offset
    if (vertical) {
        c1 = topLeft + Offset(half, half)
        c2 = topLeft + Offset(half, size.height - half)
        drawLine(edge, topLeft + Offset(short * 0.14f, size.height / 2), topLeft + Offset(short * 0.86f, size.height / 2), short * 0.035f)
    } else {
        c1 = topLeft + Offset(half, half)
        c2 = topLeft + Offset(size.width - half, half)
        drawLine(edge, topLeft + Offset(size.width / 2, short * 0.14f), topLeft + Offset(size.width / 2, short * 0.86f), short * 0.035f)
    }
    pips(first, c1, half, PIP)
    pips(second, c2, half, PIP)
    if (dimmed) drawRoundRect(Color.Black.copy(alpha = 0.38f), topLeft, size, r)
    if (ring != null) {
        val w = short * 0.1f
        drawRoundRect(ring, topLeft - Offset(w, w), Size(size.width + w * 2, size.height + w * 2), CornerRadius(r.x + w), style = Stroke(w))
    }
}

/** A tile face down, as the others hold them and as the stock lies. */
fun DrawScope.drawTileBack(topLeft: Offset, size: Size, p: Palette) {
    val short = minOf(size.width, size.height)
    val r = CornerRadius(short * 0.16f)
    drawRoundRect(Color.Black.copy(alpha = 0.25f), topLeft + Offset(short * 0.04f, short * 0.06f), size, r)
    drawRoundRect(Brush.verticalGradient(listOf(p.tileSide.lighter(0.18f), p.tileSideDark), topLeft.y, topLeft.y + size.height), topLeft, size, r)
    drawCircle(p.tileFace.copy(alpha = 0.55f), short * 0.14f, topLeft + Offset(size.width / 2, size.height / 2))
    drawRoundRect(if (p.strongOutlines) Color.Black else p.tileSideDark.darker(0.3f), topLeft, size, r, style = Stroke(short * 0.05f))
}

/** Where the next tile may go on an end: a glowing outline, brighter while a chosen tile fits it. */
fun DrawScope.drawSlot(topLeft: Offset, size: Size, color: Color, strong: Boolean) {
    val short = minOf(size.width, size.height)
    val r = CornerRadius(short * 0.16f)
    drawRoundRect(color.copy(alpha = if (strong) 0.35f else 0.12f), topLeft, size, r)
    drawRoundRect(
        color, topLeft, size, r,
        style = Stroke(short * (if (strong) 0.1f else 0.05f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(short * 0.25f, short * 0.15f))),
    )
}

/** Pixel rectangle of [box] on a table where one cell is [cell] pixels and the layout starts at [origin]. */
fun boxRect(box: TileBox, cell: Float, origin: Offset) =
    Rect(origin.x + box.x * cell, origin.y + box.y * cell, origin.x + (box.x + box.w) * cell, origin.y + (box.y + box.h) * cell)

/** Draws the [line] of tiles laid out as [layout]. */
fun DrawScope.drawDominoLine(line: List<Placed>, layout: LineLayout, cell: Float, origin: Offset, p: Palette, ring: Int = -1, ringColor: Color = p.highlight) {
    val gap = cell * 0.04f
    line.forEachIndexed { i, t ->
        val box = layout.tiles[i]
        val rect = boxRect(box, cell, origin)
        val first = if (box.leftFirst) t.left else t.right
        val second = if (box.leftFirst) t.right else t.left
        drawTile(first, second, rect.topLeft + Offset(gap, gap), Size(rect.width - gap * 2, rect.height - gap * 2), p, ring = if (i == ring) ringColor else null)
    }
}

/** Home screen picture: a short line of tiles on the green table, turning at the edge. */
fun dominoThumbnail(scope: DrawScope, p: Palette) = with(scope) {
    drawRect(Brush.radialGradient(listOf(p.felt.lighter(0.12f), p.feltDark.darker(0.2f)), center, size.maxDimension * 0.8f))
    val line = listOf(Placed(1, 3), Placed(3, 6), Placed(6, 6), Placed(6, 4), Placed(4, 5), Placed(5, 2))
    // A small layout of its own: 3 tiles to a row, so the turn shows in the picture.
    val tiles = listOf(
        TileBox(0f, 0f, false), TileBox(2f, 0f, false), TileBox(4f, 0f, false),
        TileBox(6f, 0f, true), TileBox(5f, 2f, false, leftFirst = false), TileBox(3f, 2f, false, leftFirst = false),
    )
    val cell = minOf(size.width / 7.6f, size.height / 4.8f)
    val origin = Offset((size.width - 7f * cell) / 2, (size.height - 4.4f * cell) / 2)
    val layout = LineLayout(tiles, tiles.first(), tiles.last())
    drawDominoLine(line, layout, cell, origin, p)
    // A tile in hand, raised, about to be played on the 2.
    val gap = cell * 0.04f
    drawTile(2, 2, origin + Offset(1f * cell + gap, 3.4f * cell), Size(cell * 2 - gap * 2, cell - gap * 2), p, ring = p.highlight)
}
