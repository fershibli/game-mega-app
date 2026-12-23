package io.github.fershibli.megagames.games.farm

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import io.github.fershibli.megagames.ui.art.IsoGrid
import kotlin.math.floor

/*
 * Things that stand on the farm and take up a block of tiles (backlog item 31): the house, the
 * barn, the truck, the mill and the lake, and whatever comes next. Each one declares its block on
 * the isometric map, and one rule (FarmMap.clashes) keeps two things off the same tiles and every
 * thing off the beds, the animals, the paddock and the lane.
 */

/**
 * A block of [cols] × [rows] tiles on the map, from the tile ([col], [row]) at its back corner
 * (col runs down to the right, row down to the left). It may lie off the map, behind its back
 * edges (negative cells), where the meadow is.
 */
data class FarmArea(val col: Int, val row: Int, val cols: Int = 1, val rows: Int = 1) {
    init {
        require(cols >= 1 && rows >= 1) { "an area takes at least one tile: $cols × $rows" }
    }

    /** Every tile of the block. */
    val tiles: List<Pair<Int, Int>> get() = (0 until cols).flatMap { dc -> (0 until rows).map { dr -> col + dc to row + dr } }

    /** Whether the tile ([c], [r]) is part of the block. */
    fun contains(c: Int, r: Int): Boolean = c in col until col + cols && r in row until row + rows

    /** Whether the map point ([c], [r]), in fractions of a tile, lies on the block. */
    fun contains(c: Float, r: Float): Boolean = c >= col && c < col + cols && r >= row && r < row + rows

    /** Whether the two blocks share at least one tile. */
    fun overlaps(other: FarmArea): Boolean =
        col < other.col + other.cols && other.col < col + cols && row < other.row + other.rows && other.row < row + rows

    /** The middle of the block, in map cells: where a picture stands by default. */
    val midCol: Float get() = col + cols / 2f
    val midRow: Float get() = row + rows / 2f

    /**
     * How near the front the block is drawn: the sum of its middle's column and row, less half a
     * tile, so a 1 × 1 block on a cell is drawn at the same depth as a bed or an animal on it.
     */
    val depth: Float get() = midCol + midRow - 0.5f

    /**
     * Whether this block lies wholly behind [other] along one side of the map, and not in front
     * of it along the other: then it must be drawn first. Blocks side by side on screen (behind
     * along one side and in front along the other) have no order, and neither has a block that
     * shares tiles with [other].
     */
    fun isBehind(other: FarmArea): Boolean {
        val back = col + cols <= other.col || row + rows <= other.row
        val front = other.col + other.cols <= col || other.row + other.rows <= row
        return back && !front
    }

    /** How wide the block's diamond is, in squares of the farm's pixel art (a tile is [SQUARES_PER_TILE] wide). */
    val widthSquares: Int get() = (cols + rows) * SQUARES_PER_TILE / 2

    /** The block's diamond on the screen: its top, right, bottom and left corners. */
    fun diamond(grid: IsoGrid): List<Offset> = listOf(
        grid.toScreen(col.toFloat(), row.toFloat()),
        grid.toScreen((col + cols).toFloat(), row.toFloat()),
        grid.toScreen((col + cols).toFloat(), (row + rows).toFloat()),
        grid.toScreen(col.toFloat(), (row + rows).toFloat()),
    )

    /**
     * Where an isometric picture as wide as the block's diamond stands (its bottom middle): below the
     * middle of the block by a quarter of the diamond's width in squares (see [FarmThing.isoFoot]).
     */
    fun isoFoot(grid: IsoGrid): Offset = grid.toScreen(midCol, midRow) + Offset(0f, widthSquares / 4f * farmPixel(grid))

    /** The rectangle around the block's diamond on the screen. */
    fun bounds(grid: IsoGrid): Rect {
        val d = diamond(grid)
        return Rect(d[3].x, d[0].y, d[1].x, d[2].y)
    }

    companion object {
        /** A tile of the farm is this many squares of pixel art wide (see [farmPixel]). */
        const val SQUARES_PER_TILE = 14
    }
}

/**
 * Something standing on the farm: the [area] it takes up and the spot ([spotCol], [spotRow], in
 * map cells) where its picture stands, which is the middle of the area unless the thing kept an
 * older spot inside it (the truck keeps the place it has had since #135).
 */
class FarmThing(
    val name: String,
    val area: FarmArea,
    val spotCol: Float = area.midCol,
    val spotRow: Float = area.midRow,
) {
    /** The spot on the screen: the bottom middle of a picture that stands, or the middle of one that lies (the lake). */
    fun spot(grid: IsoGrid): Offset = grid.toScreen(spotCol, spotRow)

    /** How near the front the thing is drawn (see [FarmArea.depth]). */
    val depth: Float get() = area.depth

    /**
     * Where an isometric picture of the thing stands (the bottom middle of the picture): below the
     * middle of its area by a quarter of the diamond's width in squares, so a picture as wide as the
     * diamond has its own diamond centered on the area, and on its very corners when a square is
     * exactly a 14th of a tile (issue #111: the house, the barn, the mill and the oven).
     */
    fun isoFoot(grid: IsoGrid): Offset = spot(grid) + Offset(0f, area.widthSquares / 4f * farmPixel(grid))

    override fun toString() = "$name $area"
}

/**
 * Where a tap counts as a tap on a thing: [box], its picture grown to the minimum size of a touch
 * target, and the ground of its [area]. The grid is kept as numbers so two targets for the same
 * scene are equal and the scene's tap handler is not restarted on every frame.
 */
data class FarmTarget(val box: Rect, val area: FarmArea, val origin: Offset, val tileW: Float, val tileH: Float) {
    val center: Offset get() = box.center

    operator fun contains(p: Offset): Boolean {
        if (box.contains(p)) return true
        val (c, r) = IsoGrid(tileW, tileH, origin).toMap(p)
        return area.contains(c, r)
    }

    companion object {
        /** The target of [thing], whose picture on [grid] is [picture], at least [minSize] in each direction. */
        fun of(grid: IsoGrid, thing: FarmThing, picture: Rect, minSize: Float) =
            FarmTarget(FarmMap.touchTarget(picture, minSize), thing.area, grid.origin, grid.tileW, grid.tileH)
    }
}

/** The picture [width] × [height] squares standing at [foot] with [px] pixels per square, as the scene draws it. */
fun standingBounds(width: Int, height: Int, foot: Offset, px: Float): Rect {
    val left = floor(foot.x - width * px / 2)
    val top = floor(foot.y - height * px)
    return Rect(left, top, left + width * px, top + height * px)
}
