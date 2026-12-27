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
 * [vertical] tiles stand on end. [leftFirst] says that the number on the tile's left in the line
 * ([Placed.left]) is drawn on its left (or top) half. [double] marks a double, laid across the line.
 */
data class TileBox(val x: Float, val y: Float, val vertical: Boolean, val leftFirst: Boolean = true, val double: Boolean = false) {
    val w get() = if (vertical) 1f else 2f
    val h get() = if (vertical) 2f else 1f
}

/**
 * The line laid out on the table, and where the next tile of each end would go: [leftSlot] and
 * [rightSlot] for a tile with two numbers, [leftDoubleSlot] and [rightDoubleSlot] for a double.
 */
data class LineLayout(
    val tiles: List<TileBox>,
    val leftSlot: TileBox,
    val rightSlot: TileBox,
    val leftDoubleSlot: TileBox = leftSlot,
    val rightDoubleSlot: TileBox = rightSlot,
) {
    private val all get() = tiles + leftSlot + rightSlot
    val minX get() = all.minOf { it.x }
    val maxX get() = all.maxOf { it.x + it.w }
    val minY get() = all.minOf { it.y }
    val maxY get() = all.maxOf { it.y + it.h }

    /** Where the next tile of [end] goes: the double's place when [double], else the other one. */
    fun slot(end: End, double: Boolean = false) = when (end) {
        End.LEFT -> if (double) leftDoubleSlot else leftSlot
        End.RIGHT -> if (double) rightDoubleSlot else rightSlot
    }
}

/**
 * Lays the line out as on a real table: the first tile of the hand in the middle, the right arm
 * growing to the right and turning down at the edge, the left arm growing to the left and turning
 * up, so the line snakes across the table and every tile touches the one it matches.
 *
 * Doubles lie across the line, and the tiles on both sides of a double touch the middle of its long
 * sides, also at the turns: the line only turns on a tile with two numbers, a double just after a
 * turn lies across the short stretch that goes down, and the stretch then goes on straight under
 * the middle of the double before turning back along the next row.
 */
object DominoLayout {
    /** Cells on each side of the middle before the line turns (5 tiles to a row). */
    const val BOUND = 5f
    const val WIDTH = BOUND * 2 + 2

    /**
     * One arm of the line, worked out as the right arm (growing right, turning down); the left arm
     * is the same walk turned half a turn around the middle of the table.
     */
    private class Arm(private val bound: Float, startsOnDouble: Boolean) {
        /** The open end: the middle of the side the next tile touches. */
        private var x = if (startsOnDouble) 0.5f else 1f
        private var y = 0f
        /** Along a row: 1 growing right, -1 growing left. */
        private var dir = 1
        /** On the short stretch that goes down from one row to the next. */
        private var down = false
        /** The last tile is a double: the next one leaves from the middle of its long side. */
        private var afterDouble = startsOnDouble

        /** The box of the next tile of this arm, moving on; [peek] leaves the arm where it is. */
        fun next(double: Boolean, peek: Boolean = false): TileBox {
            val saved = arrayOf(x, y, dir.toFloat(), if (down) 1f else 0f, if (afterDouble) 1f else 0f)
            val box = step(double)
            if (peek) {
                x = saved[0]; y = saved[1]; dir = saved[2].toInt(); down = saved[3] == 1f; afterDouble = saved[4] == 1f
            }
            return box
        }

        private fun step(double: Boolean): TileBox {
            if (down) {
                // x is the middle of the stretch going down, y the bottom of its last tile.
                if (double) {
                    // Across the stretch, its middle under the tile above.
                    afterDouble = true
                    return TileBox(x - 1, y, false, double = true).also { y += 1 }
                }
                if (afterDouble) {
                    // Straight on down from the middle of the double, then the next tile turns.
                    afterDouble = false
                    return TileBox(x - 0.5f, y, true).also { y += 2 }
                }
                // Back along the next row, the other way: the half that matches lies under the stretch.
                dir = -dir
                val back = x - 0.5f * dir
                val box = TileBox(minOf(back, back + 2 * dir), y, false, leftFirst = dir > 0)
                x = back + 2 * dir
                y += 0.5f
                down = false
                return box
            }
            val room = bound - x * dir
            if (double) {
                // Across the row, its middle on the row. It always fits: it takes one cell.
                afterDouble = true
                return TileBox(minOf(x, x + dir), y - 1, true, double = true).also { x += dir }
            }
            afterDouble = false
            if (room >= 2) {
                return TileBox(minOf(x, x + 2 * dir), y - 0.5f, false, leftFirst = dir > 0).also { x += 2 * dir }
            }
            // The turn: a tile on end at the edge, its top half touching the row (the middle of a
            // double's side when the row ends on one); the line then goes down from its bottom.
            val box = TileBox(minOf(x, x + dir), y - 0.5f, true)
            x += 0.5f * dir
            y += 1.5f
            down = true
            return box
        }
    }

    /** [box] turned half a turn around the middle of the table, as the left arm lies. */
    private fun turned(box: TileBox) = box.copy(x = -box.x - box.w, y = -box.y - box.h)

    /**
     * Lays out [line], whose first [leftCount] tiles were played on the left of the first tile.
     * [bound] is how many cells each row reaches from the middle before turning.
     */
    fun layout(line: List<Placed>, leftCount: Int, bound: Float = BOUND): LineLayout {
        val origin = TileBox(-1f, -0.5f, false)
        if (line.isEmpty()) return LineLayout(emptyList(), origin, origin, origin.copy(x = -0.5f, y = -1f, vertical = true, double = true), origin.copy(x = -0.5f, y = -1f, vertical = true, double = true))
        val first = line[leftCount]
        val startsOnDouble = first.left == first.right
        val boxes = arrayOfNulls<TileBox>(line.size)
        boxes[leftCount] = if (startsOnDouble) TileBox(-0.5f, -1f, true, double = true) else origin
        val right = Arm(bound, startsOnDouble)
        for (i in leftCount + 1 until line.size) boxes[i] = right.next(line[i].left == line[i].right)
        val left = Arm(bound, startsOnDouble)
        for (i in leftCount - 1 downTo 0) boxes[i] = turned(left.next(line[i].left == line[i].right))
        return LineLayout(
            boxes.map { it!! },
            leftSlot = turned(left.next(double = false, peek = true)),
            rightSlot = right.next(double = false, peek = true),
            leftDoubleSlot = turned(left.next(double = true, peek = true)),
            rightDoubleSlot = right.next(double = true, peek = true),
        )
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

/** Home screen picture: a short line of tiles on the green table, a double across it, turning at the edge. */
fun dominoThumbnail(scope: DrawScope, p: Palette) = with(scope) {
    drawRect(Brush.radialGradient(listOf(p.felt.lighter(0.12f), p.feltDark.darker(0.2f)), center, size.maxDimension * 0.8f))
    val line = listOf(Placed(1, 3), Placed(3, 6), Placed(6, 6), Placed(6, 4), Placed(4, 5), Placed(5, 2))
    // Laid out as in the game, with a short row so the turn shows in the picture.
    val layout = DominoLayout.layout(line, 0, bound = 6.5f)
    val minX = layout.tiles.minOf { it.x }
    val wide = layout.tiles.maxOf { it.x + it.w } - minX
    val minY = layout.tiles.minOf { it.y }
    // The line, then a tile in hand under it, 1.4 cells lower.
    val tall = layout.tiles.maxOf { it.y + it.h } - minY + 1.4f
    val cell = minOf(size.width / (wide + 0.6f), size.height / (tall + 0.4f))
    val origin = Offset((size.width - wide * cell) / 2 - minX * cell, (size.height - tall * cell) / 2 - minY * cell)
    drawDominoLine(line, layout, cell, origin, p)
    // A tile in hand, raised, about to be played on the 2.
    val gap = cell * 0.04f
    val handY = origin.y + (layout.tiles.maxOf { it.y + it.h } + 0.4f) * cell
    drawTile(2, 2, Offset(origin.x + (minX + 0.4f) * cell + gap, handY + gap), Size(cell * 2 - gap * 2, cell - gap * 2), p, ring = p.highlight)
}
