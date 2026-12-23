package io.github.fershibli.megagames.games.farm

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import io.github.fershibli.megagames.core.ColorMode
import io.github.fershibli.megagames.ui.art.IsoGrid
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.PixelColors
import io.github.fershibli.megagames.ui.art.drawFitted
import io.github.fershibli.megagames.ui.art.palette
import io.github.fershibli.megagames.ui.art.pixelArt
import io.github.fershibli.megagames.ui.theme.Palette
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The farm as one isometric pixel-art scene: a lane at the back with the house, the truck, the
 * barn and trees, the mill and the lake in the meadow behind; in front of the lane the fenced
 * paddock with the animals on the left and the field of beds on the right, side by side, both
 * growing toward the front.
 * Every bed and animal has a fixed cell on the map, so taps and screen readers find them.
 */

// ---------------------------------------------------------------------------------------------
// The map.
// ---------------------------------------------------------------------------------------------

/** Layout of the farm in map cells (col runs down to the right, row down to the left). */
object FarmMap {
    /**
     * Columns of the map: the paddock on the left (its fence from column 0 to [PADDOCK_RIGHT]), a
     * strip of grass, and the field of beds on the right. The farm never grows sideways: the field
     * and the paddock grow down, row after row (see [rows]).
     */
    const val COLUMNS = 13

    /**
     * Rows of the small farm (6 beds, up to 3 animals): the lane at the back, the field and the
     * paddock side by side in front of it. The scene is fitted to this farm; a bigger farm has more
     * rows and scrolls (see [board]).
     */
    const val BASE_ROWS = 8

    /** Columns of the beds: three per row, on every other cell, past the strip of grass. */
    private val bedColumns = listOf(8, 10, 12)

    /**
     * Cells of the beds, in the order they are bought: the first six make a 3 × 2 field, and the
     * next ones add rows of three in front (the last six only with the field upgrades). Each bed
     * keeps its cell forever.
     */
    val plots: List<Pair<Int, Int>> = listOf(3, 5, 7, 9, 11, 13).flatMap { r -> bedColumns.map { it to r } }

    /**
     * Columns of the animals: three per row inside the paddock, a tile and a half from its left
     * and right fences, as from its back and front ones, so even the widest animal (the cow) stands
     * wholly inside and never on a fence.
     */
    private val penColumns = listOf(1, 3, 5)

    /** Row of the first row of animals, and how far behind each other the rows stand. */
    private const val FIRST_PEN_ROW = 6
    private const val PEN_ROW_STEP = 5

    /**
     * Cells of the animals, three per row in the paddock (the last three only with the paddock
     * upgrades). The rows stand far apart, so the bubble over an animal never covers the one behind.
     */
    val pens: List<Pair<Int, Int>> = (0 until 3).flatMap { k -> penColumns.map { it to FIRST_PEN_ROW + k * PEN_ROW_STEP } }

    /** The paddock's fence: from column 0 to this column, and from this row back to front. */
    const val PADDOCK_RIGHT = 7
    const val PADDOCK_TOP = 5

    /** The rows inside the paddock for [pens] animals: it grows by a row of animals at a time. */
    fun paddockRows(pens: Int): IntRange {
        val lastRow = this.pens[(maxOf(1, pens).coerceAtMost(this.pens.size)) - 1].second
        return PADDOCK_TOP..lastRow + 1
    }

    /** Whether the cell is inside the paddock of a farm with [pens] animals. */
    fun inPaddock(c: Int, r: Int, pens: Int) = c < PADDOCK_RIGHT && r in paddockRows(pens)

    /** The paddock of a farm with [pens] animals as a block of tiles: what its fence goes around. */
    fun paddock(pens: Int): FarmArea {
        val rows = paddockRows(pens)
        return FarmArea(0, rows.first, PADDOCK_RIGHT, rows.last - rows.first + 1)
    }

    /** Where the animal at [index] stands on the screen: the bottom middle of its picture. */
    fun penFoot(grid: IsoGrid, index: Int): Offset {
        val (c, r) = pens[index]
        return grid.center(c, r) + Offset(0f, farmPixel(grid) * 2)
    }

    /** The picture of [art] for the animal at [index] on the screen, as the scene draws it. */
    fun penBounds(grid: IsoGrid, index: Int, art: PixelArt): Rect = pictureBounds(art, penFoot(grid, index), farmPixel(grid))

    /**
     * The cell of the automatic feeder: inside the paddock, in its back corner on the field's side,
     * beside the third animal and never under one, whatever the size of the paddock.
     */
    val FEEDER_CELL: Pair<Int, Int> = PADDOCK_RIGHT - 1 to PADDOCK_TOP

    /**
     * Where the feeder stands on the screen: the bottom middle of its picture, on the middle of its
     * cell, so both legs stand inside the fence of that narrow corner.
     */
    fun feederFoot(grid: IsoGrid): Offset {
        val (c, r) = FEEDER_CELL
        return grid.center(c, r)
    }

    /** The feeder's picture on the screen (full or empty, both the same size): where its pin stands. */
    fun feederBounds(grid: IsoGrid): Rect = pictureBounds(FarmSprites.troughFull, feederFoot(grid), farmPixel(grid))

    /** Rows of the map for [plots] beds and [pens] animals: at least [BASE_ROWS], and more as the field or the paddock grows. */
    fun rows(plots: Int, pens: Int): Int {
        val lastBed = this.plots.take(plots).maxOfOrNull { it.second } ?: 0
        return maxOf(BASE_ROWS, lastBed + 2, paddockRows(pens).last + 1)
    }

    /**
     * Where the lake lies: in the meadow behind the barn, to the right of the biggest house, low
     * enough to stay off the far fields of the horizon and clear of every building at every level.
     * Like the mill, it is off the map, so the farm does not grow. This is the middle of the first
     * lake (the oval); its area ([LAKE]) is the 4 × 3 block of meadow under the biggest lake.
     */
    const val LAKE_COL = 2f
    const val LAKE_ROW = -8f

    /**
     * Where the orders' vehicles park (issue #111), one per tile, each on a 1 × 2 block pointing at
     * the lane: the first in the yard between the house and the barn, the second beside it, and the
     * third behind the first, along the house. A level shows as many as [FarmBuildingArt.fleets] has.
     */
    val truckSlots: List<FarmArea> = listOf(FarmArea(3, -1, 1, 2), FarmArea(4, -1, 1, 2), FarmArea(3, -3, 1, 2))

    /*
     * The things standing on the farm (backlog item 31), each with the block of tiles it takes up.
     * The house, the barn, the mill and the oven are isometric pictures (issue #111) that stand on
     * the middle of their blocks (see [FarmThing.isoFoot]); the truck keeps the spot it has had
     * since #135, and the lake the middle of its first oval. FarmMap.clashes checks that no two of
     * them share a tile and none covers a bed, an animal, the paddock or the lane.
     */

    /**
     * The blocks the house stands on at levels 0 to 4 (issue #111: "ligeiramente maior"): 3 × 3
     * tiles behind the lane, at its left end, with a row of yard between it and the lane; from the
     * first upgrade a tile wider, to the left. The front stays on the yard and the right side by the
     * orders' yard; it never grows backward, where its roof would reach the lake.
     */
    val houseAreas: List<FarmArea> = listOf(FarmArea(0, -3, 3, 3)) + List(4) { FarmArea(-1, -3, 4, 3) }

    /**
     * The house, on the block of its biggest level (no other thing may take those tiles). It is a
     * button: it leads to the awards. [house] gives the block it stands on at each level.
     */
    val HOUSE = FarmThing("house", houseAreas.last())

    /**
     * The orders' gravel yard between the house and the barn, 2 × 4 tiles: every slot of the
     * vehicles ([truckSlots]) lies on it. It opens the orders, and so does the mailbox.
     */
    val TRUCK = FarmThing("truck", FarmArea(3, -3, 2, 4))

    /** The mailbox: one tile of yard in front of the house, by the lane, next to the first vehicle. */
    val MAILBOX = FarmThing("mailbox", FarmArea(2, 0))

    /**
     * The blocks the barn stands on at levels 0 to 4 (issue #111: "esticar para trás, mais do que
     * pros lados"): 3 × 3 tiles behind the lane, past the orders' yard, so it never hides a vehicle;
     * from the first upgrade a tile longer, backward. It can't grow more: its back corner would
     * leave the screen on the right.
     */
    val barnAreas: List<FarmArea> = listOf(FarmArea(6, -3, 3, 3)) + List(4) { FarmArea(6, -4, 3, 4) }

    /**
     * The barn, on the block of its biggest level (no other thing may take those tiles). It leads
     * to the barn. [barn] gives the block it stands on at each level.
     */
    val BARN = FarmThing("barn", barnAreas.last())

    /** The house as it stands at level [tier]: on that level's block (see [houseAreas]). */
    fun house(tier: Int): FarmThing = FarmThing(HOUSE.name, houseAreas[FarmLook.clamp(tier)])

    /** The barn as it stands at level [tier]: on that level's block (see [barnAreas]). */
    fun barn(tier: Int): FarmThing = FarmThing(BARN.name, barnAreas[FarmLook.clamp(tier)])

    /**
     * The mill: 3 × 3 tiles of meadow at the back left, to the left of the oven, clear of the
     * paddock below it (and of the bubbles over its animals).
     */
    val MILL = FarmThing("mill", FarmArea(-7, -2, 3, 3))

    /** The lake: 4 × 3 tiles of meadow behind the barn; its spot is the middle of the first oval. */
    val LAKE = FarmThing("lake", FarmArea(0, -10, 4, 3), LAKE_COL, LAKE_ROW)

    /**
     * The wood-fired oven (backlog item 32): one tile of meadow next to the mill, on its right,
     * in front of the lake and clear of the tree at the left of the house. Its isometric picture
     * stands on its tile (see [FarmThing.isoFoot]).
     */
    val OVEN = FarmThing("oven", FarmArea(-3, 0))

    /**
     * The farm supply store, where beds, animals and buildings are bought: 3 × 2 tiles of meadow at
     * the back right, behind the house and next to the lake, away from the field and clear of every
     * building at every level.
     */
    val SHOP = FarmThing("shop", FarmArea(-3, -10, 3, 2))

    /** Every thing standing on the farm, whether built yet or not. */
    val things: List<FarmThing> = listOf(HOUSE, TRUCK, BARN, MILL, LAKE, OVEN, MAILBOX, SHOP)

    /** The gravel under the vehicles: the whole orders' yard. */
    val driveway: List<Pair<Int, Int>> get() = TRUCK.area.tiles

    /** Foot of the mill (the bottom middle of its picture) on the screen. */
    fun millFoot(grid: IsoGrid): Offset = MILL.isoFoot(grid)

    /** The mill's picture at level [tier] on the screen, as a rectangle: where a tap counts as a tap on the mill. */
    fun millBounds(grid: IsoGrid, tier: Int = 0): Rect {
        val px = farmPixel(grid)
        val art = FarmBuildingArt.mills[FarmLook.clamp(tier)][0]
        val foot = millFoot(grid)
        val half = art.width * px / 2
        return Rect(foot.x - half, foot.y - art.height * px, foot.x + half, foot.y)
    }

    /** Middle of the first lake (the oval) on the screen. */
    fun lakeCenter(grid: IsoGrid): Offset = LAKE.spot(grid)

    /**
     * The lake's picture at level [tier] on the screen: where a tap counts as a tap on the lake.
     * Every level is centered on [lakeCenter], the middle of the first oval, and grows all around
     * it (issue #111), inside the lake's block.
     */
    fun lakeBounds(grid: IsoGrid, tier: Int = 0): Rect {
        val px = farmPixel(grid)
        val art = FarmBuildingArt.lakes[FarmLook.clamp(tier)].pond
        val c = lakeCenter(grid)
        val left = floor(c.x - art.width * px / 2)
        val top = floor(c.y - art.height * px / 2)
        return Rect(left, top, left + art.width * px, top + art.height * px)
    }

    /** Foot of the oven (the bottom middle of its picture) on the screen. */
    fun ovenFoot(grid: IsoGrid): Offset = OVEN.isoFoot(grid)

    /** The oven's picture on the screen: where a tap counts as a tap on it (it opens the mill's card). */
    fun ovenBounds(grid: IsoGrid): Rect = pictureBounds(FarmBuildingArt.oven, ovenFoot(grid), farmPixel(grid))

    /** Feet of the house and the barn at level [tier] (the bottom middle of their pictures) on the screen. */
    fun houseFoot(grid: IsoGrid, tier: Int = 0): Offset = house(tier).isoFoot(grid)
    fun barnFoot(grid: IsoGrid, tier: Int = 0): Offset = barn(tier).isoFoot(grid)

    /** Foot of the vehicle in slot [slot] on the screen (see [truckSlots]). */
    fun truckFoot(grid: IsoGrid, slot: Int = 0): Offset = truckSlots[slot].isoFoot(grid)

    /** Foot of the mailbox on the screen. */
    fun mailboxFoot(grid: IsoGrid): Offset = MAILBOX.isoFoot(grid)

    /** The vehicles of level [tier], each with the picture it shows and the slot it stands on. */
    fun fleet(tier: Int): List<Pair<PixelArt, FarmArea>> = FarmBuildingArt.fleets[FarmLook.clamp(tier)].zip(truckSlots)

    /** The picture of [art] standing at [foot], as [stand] draws it. */
    private fun pictureBounds(art: PixelArt, foot: Offset, px: Float): Rect = standingBounds(art.width, art.height, foot, px)

    /** The pictures of the house and the barn at level [tier], each standing on that level's block. */
    fun houseBounds(grid: IsoGrid, tier: Int = 0): Rect = pictureBounds(FarmBuildingArt.houses[FarmLook.clamp(tier)], houseFoot(grid, tier), farmPixel(grid))
    fun barnBounds(grid: IsoGrid, tier: Int = 0): Rect = pictureBounds(FarmBuildingArt.barns[FarmLook.clamp(tier)], barnFoot(grid, tier), farmPixel(grid))

    /** The vehicles of level [tier] together: where a tap opens the orders, and where the Orders pin stands. */
    fun truckBounds(grid: IsoGrid, tier: Int = 0): Rect {
        val px = farmPixel(grid)
        val all = fleet(tier).map { (art, slot) -> pictureBounds(art, slot.isoFoot(grid), px) }
        return Rect(all.minOf { it.left }, all.minOf { it.top }, all.maxOf { it.right }, all.maxOf { it.bottom })
    }

    /** The mailbox's picture: a tap on it opens the orders too. */
    fun mailboxBounds(grid: IsoGrid): Rect = pictureBounds(FarmBuildingArt.mailbox, mailboxFoot(grid), farmPixel(grid))

    /** Foot of the store on the screen. */
    fun shopFoot(grid: IsoGrid): Offset = SHOP.isoFoot(grid)

    /**
     * The store's picture, cut to its drawn squares: a tap on it opens the shopping list, and a tap on
     * the empty corners of its picture is not the store's.
     */
    fun shopBounds(grid: IsoGrid): Rect {
        val px = farmPixel(grid)
        val picture = pictureBounds(FarmBuildingArt.shop, shopFoot(grid), px)
        val ink = shopInk
        return Rect(picture.left + ink.left * px, picture.top + ink.top * px, picture.left + ink.right * px, picture.top + ink.bottom * px)
    }

    /** The squares of the store's picture that are drawn, found once. */
    private val shopInk: Rect by lazy { inkSquares(FarmBuildingArt.shop) }

    /** The rectangle, in squares, around the squares of [art] that are drawn. */
    fun inkSquares(art: PixelArt): Rect {
        var left = art.width
        var top = art.height
        var right = 0
        var bottom = 0
        art.forEachRun { x, y, length, _ ->
            left = minOf(left, x)
            right = maxOf(right, x + length)
            top = minOf(top, y)
            bottom = maxOf(bottom, y + 1)
        }
        return if (left >= right) Rect(0f, 0f, art.width.toFloat(), art.height.toFloat()) else Rect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
    }

    /**
     * Whether the tile ([c], [r]) is kept free of things: a cell of a bed or an animal (of the
     * biggest farm, so buying more never lands under a building), the paddock at its biggest, or
     * the lane across the map.
     */
    fun isReserved(c: Int, r: Int): Boolean {
        val cell = c to r
        return cell in plots || cell in pens || inPaddock(c, r, pens.size) || (isLane(c, r) && c in 0 until COLUMNS)
    }

    /**
     * Whether a thing could take up [area]: none of its tiles is reserved (see [isReserved]) and
     * none is taken by one of [others].
     */
    fun isFree(area: FarmArea, others: List<FarmThing> = things): Boolean =
        area.tiles.none { (c, r) -> isReserved(c, r) } && others.none { it.area.overlaps(area) }

    /**
     * The one rule for things on the farm: every problem with [all], as text (empty when there is
     * none). Two things may not share a tile, a thing may not cover a bed, an animal, the paddock
     * or the lane, and its spot must lie on its own area.
     */
    fun clashes(all: List<FarmThing> = things): List<String> {
        val out = ArrayList<String>()
        for ((i, a) in all.withIndex()) {
            for (b in all.drop(i + 1)) if (a.area.overlaps(b.area)) out += "${a.name} and ${b.name} share tiles"
            for ((c, r) in a.area.tiles) if (isReserved(c, r)) out += "${a.name} covers the reserved tile $c,$r"
            if (!a.area.contains(a.spotCol, a.spotRow)) out += "${a.name} stands at ${a.spotCol},${a.spotRow}, off its area"
        }
        return out
    }

    /**
     * Where the trees stand (the feet of their trunks, in map cells): one at the left of the house,
     * and a few behind the lane past the barn, all clear of the beds, the animals and the buildings.
     */
    val trees: List<Pair<Float, Float>> = listOf(-0.5f to 0.5f, 10.5f to -2.5f, 12f to -1f, 12f to 0f)

    /** Where the bushes stand: on the strip of grass between the lane and the field. */
    val bushes: List<Pair<Float, Float>> = listOf(3f to 2f, 5f to 2f)

    /**
     * [picture] grown around its middle to at least [minSize] in each direction: the touch target
     * of a building, which must be easy to hit even when its picture is small.
     */
    fun touchTarget(picture: Rect, minSize: Float): Rect {
        val dx = max(0f, (minSize - picture.width) / 2)
        val dy = max(0f, (minSize - picture.height) / 2)
        return Rect(picture.left - dx, picture.top - dy, picture.right + dx, picture.bottom + dy)
    }

    /** The lane at the back of the farm. */
    fun isLane(c: Int, r: Int) = r == 1

    /**
     * Tile heights of meadow kept behind the map's back corner, up to the horizon: room for the
     * lake, the mill and the bubbles over them.
     */
    const val BACK_TILES = 9f

    /** Tile heights of sky kept above the horizon, for the sun and the clouds. */
    const val SKY_TILES = 2.5f

    /** Tile heights of grass kept under the map's front corner. */
    private const val FRONT_TILES = 0.6f

    /** A little room at the sides, in half tiles, so the mill and the last bed never touch the edge. */
    private const val SIDE_ROOM = 0.4f

    /**
     * The grid that shows a farm of [rows] rows whole in [width] × [height], as large as fits, with
     * the map standing near the bottom of the drawing so the meadow and the sky stay above it.
     */
    fun grid(width: Float, height: Float, rows: Int = BASE_ROWS): IsoGrid {
        val span = COLUMNS + rows + SIDE_ROOM * 2
        val tall = (COLUMNS + rows) / 2f + BACK_TILES + SKY_TILES + FRONT_TILES
        val tileW = max(2f, floor(min(width / span * 2, height / tall * 2)))
        val tileH = tileW / 2
        val left = (width - span * tileW / 2) / 2 + SIDE_ROOM * tileW / 2
        val top = height - (COLUMNS + rows) * tileH / 2 - tileH * FRONT_TILES
        return IsoGrid(tileW, tileH, Offset(left + rows * tileW / 2, top))
    }

    /**
     * The scene of a farm with [plots] beds and [pens] animals on a viewport of [width] × [height]:
     * its tiles are those of the small farm ([BASE_ROWS] rows), so a bigger farm never shrinks; it
     * grows past the viewport to the left and down instead, and the scene scrolls.
     */
    fun board(width: Float, height: Float, plots: Int, pens: Int): FarmBoard {
        val base = grid(width, height)
        val extra = rows(plots, pens) - BASE_ROWS
        val left = extra * base.tileW / 2
        val down = extra * base.tileH / 2
        return FarmBoard(IsoGrid(base.tileW, base.tileH, base.origin + Offset(left, 0f)), width + left, height + down, left)
    }

    /**
     * The house, the truck and the barn together, at their pictures' levels, and the farm supply store at the end of
     * the lane: the row that is always on screen when the scene opens.
     */
    fun buildingRow(grid: IsoGrid, house: Int = 0, truck: Int = 0, barn: Int = 0): Rect {
        val all = listOf(houseBounds(grid, house), truckBounds(grid, truck), barnBounds(grid, barn), shopBounds(grid))
        return Rect(all.minOf { it.left }, all.minOf { it.top }, all.maxOf { it.right }, all.maxOf { it.bottom })
    }

    /**
     * Where the scene opens on a viewport [viewWidth] wide: the x of [board] at the viewport's left
     * edge. A board wider than the viewport opens centered, cutting as much of its left (the paddock)
     * as of its right (trees and beds), but moved just enough to keep [keep] (see [buildingRow]) whole.
     */
    fun openingLeft(board: FarmBoard, viewWidth: Float, keep: Rect): Float {
        val room = board.width - viewWidth
        if (room <= 0f) return 0f
        val lowest = (keep.right - viewWidth).coerceIn(0f, room)
        val highest = keep.left.coerceIn(lowest, room)
        return (room / 2).coerceIn(lowest, highest)
    }

    /**
     * The bed (index in the farm's plots) or animal (index in its pens) nearest to a tap, or null
     * when the tap is not close to any. A tap anywhere around a bed counts, so the target is much
     * larger than the bed itself.
     */
    fun hit(grid: IsoGrid, at: Offset, plots: Int, pens: Int): Pair<Boolean, Int>? {
        val (c, r) = grid.toMap(at)
        var best: Pair<Boolean, Int>? = null
        var bestD = 1.45f * 1.45f
        fun consider(cell: Pair<Int, Int>, isPlot: Boolean, i: Int) {
            val dc = c - (cell.first + 0.5f)
            val dr = r - (cell.second + 0.5f)
            val d = dc * dc + dr * dr
            if (d < bestD) {
                bestD = d
                best = isPlot to i
            }
        }
        for (i in 0 until plots.coerceAtMost(this.plots.size)) consider(this.plots[i], true, i)
        for (i in 0 until pens.coerceAtMost(this.pens.size)) consider(this.pens[i], false, i)
        return best
    }
}

/**
 * The farm's scene on a viewport: the [grid] it is drawn on, its size ([width] × [height], at least
 * the viewport's) and how much wider than the viewport it is ([left]): a bigger farm grows to the
 * left and down, and the scene opens centered on it (see [FarmMap.openingLeft]).
 */
class FarmBoard(val grid: IsoGrid, val width: Float, val height: Float, val left: Float)

// ---------------------------------------------------------------------------------------------
// The pictures.
// ---------------------------------------------------------------------------------------------

private const val OUTLINE = "o=3B2A20"

/** Every picture of the farm, made once. */
object FarmSprites {
    val products: Map<Item, PixelArt> = mapOf(
        Item.LETTUCE to pixelArt(
            "$OUTLINE g=8BC34A d=5E9B3A l=C5E1A5",
            "...oooooo...",
            "..oggdggdo..",
            ".ogdlllldgo.",
            "oggllgglllgo",
            "odlllllglldo",
            "oglgllllllgo",
            "odllllgllldo",
            ".oglllllldo.",
            "..oddggddo..",
            "...oooooo...",
        ),
        Item.CARROT to pixelArt(
            "$OUTLINE g=6BBF4A a=F57C00 b=FFA040",
            "...g..g.g...",
            "....g.gg....",
            "...ooooo....",
            "..oabaaao...",
            "..oaaaabo...",
            "...oaaao....",
            "...oabao....",
            "....oao.....",
            "....oao.....",
            ".....o......",
        ),
        Item.CORN to pixelArt(
            "$OUTLINE y=FBC02D w=FFE082 g=6BBF4A d=3E7D2C",
            "....ooo.....",
            "...oywyo....",
            "...oywyo....",
            "..goyywo....",
            "..gowyyog...",
            ".dgoyywogd..",
            ".dgoywyogd..",
            "..dgoyogd...",
            "...dgogd....",
            "....ddd.....",
        ),
        Item.TOMATO to pixelArt(
            "$OUTLINE r=E53935 h=FF8A80 g=3E7D2C",
            ".....gg.....",
            "...ggoogg...",
            "..oorrrroo..",
            ".orhhrrrrro.",
            ".orhrrrrrro.",
            ".orrrrrrrro.",
            ".orrrrrrrro.",
            "..orrrrrro..",
            "...oooooo...",
        ),
        Item.STRAWBERRY to pixelArt(
            "$OUTLINE r=D81B60 s=FFF59D g=3E7D2C",
            "...gggggg...",
            "..oogggoo...",
            ".orrsrrsro..",
            ".orrrrrrro..",
            ".orsrrsrro..",
            "..orrrrro...",
            "..orsrrro...",
            "...orrro....",
            "....oro.....",
            ".....o......",
        ),
        Item.PUMPKIN to pixelArt(
            "$OUTLINE a=EF6C00 b=FF9E40 g=3E7D2C",
            ".....gg.....",
            "......g.....",
            "..oooooooo..",
            ".oaabaabaao.",
            "oaabaabaabao",
            "oaabaabaabao",
            "oaabaabaabao",
            ".oaabaabaao.",
            "..oooooooo..",
        ),
        Item.EGG to pixelArt(
            "$OUTLINE w=FFF3E0 h=FFFFFF s=E8D5B9",
            "....oooo....",
            "...owwwwo...",
            "..owhwwwwo..",
            "..owhwwwwo..",
            ".owwwwwwwwo.",
            ".owwwwwwwso.",
            ".owwwwwwsso.",
            "..owwwwsso..",
            "...oooooo...",
        ),
        Item.MILK to pixelArt(
            "$OUTLINE w=FFFFFF b=4FA3E0 c=E0E0E0",
            "....oooo....",
            "....obbo....",
            "...owwwwo...",
            "..owwwwwwo..",
            "..owbbbbwo..",
            "..owbwwbwo..",
            "..owbbbbwo..",
            "..owwwwwco..",
            "..owwwwcco..",
            "...oooooo...",
        ),
        Item.WOOL to pixelArt(
            "$OUTLINE w=F5F5F5 s=D7D7D7",
            "...oo..oo...",
            "..owwoowwo..",
            ".owwwwwwswo.",
            "owwswwwwwwwo",
            "owwwwwswwwso",
            "owswwwwwwwwo",
            ".owwwswwwso.",
            "..owwoowwo..",
            "...oo..oo...",
        ),
        Item.WHEAT to pixelArt(
            "$OUTLINE y=E8B931 w=FFE08A t=A9792B d=8E3A2A",
            "..o...o...o.",
            ".oyo.oyo.oyo",
            ".owo.owo.owo",
            ".oyo.oyo.oyo",
            ".owo.owo.owo",
            "..ot.ot.ot..",
            "...ottotto..",
            "...odddddo..",
            "...ottotto..",
            "....oo.oo...",
        ),
        Item.CORN_MEAL to pixelArt(
            "$OUTLINE b=D9A45B d=B27D34 y=FBC02D",
            "...oo..oo...",
            "....oooo....",
            "...obbbbo...",
            "..obbbbbbo..",
            ".obbbyybbbdo",
            ".obbyyyybbdo",
            ".obbyyyybbdo",
            ".obbbyybbbdo",
            ".obbbbbbbddo",
            "..oddddddo..",
            "...oooooo...",
        ),
        Item.FLOUR to pixelArt(
            "$OUTLINE w=F7F2E4 s=D6CDB4 n=3F6EA8",
            "...oo..oo...",
            "....oooo....",
            "...owwwwo...",
            "..owwwwwwo..",
            ".owwwnnwwwso",
            ".owwnnnnwwso",
            ".owwnnnnwwso",
            ".owwwnnwwwso",
            ".owwwwwwwsso",
            "..osssssso..",
            "...oooooo...",
        ),
        // The lake's fish, head to the right: a slim silver lambari with a yellow tail, a grey
        // tilápia with dark stripes and a red-edged tail, and a golden tucunaré with three bars.
        Item.LAMBARI to pixelArt(
            "$OUTLINE b=8FA9B8 s=CFD8DC w=F5F7F8 y=F9A825 d=37474F k=000000",
            "......oooo...",
            "...oobbbbboo.",
            "o.obbdbbbbbwo",
            "oyobsssssswko",
            "oyyosssssssso",
            "oyobwwwwwwwo.",
            "o..oowwwwoo..",
            "......oooo...",
        ),
        Item.TILAPIA to pixelArt(
            "$OUTLINE b=8A9BA6 s=55697A w=ECEFF1 t=C0604A k=000000",
            ".....ooooo...",
            "...oobsbsbbo.",
            "t.obbsbsbsbbo",
            "ttobsbsbsbwko",
            "ttobsbsbsbbbo",
            "ttobsbsbsbbo.",
            "t.owbwbwbwoo.",
            "...ooooooo...",
        ),
        Item.TUCUNARE to pixelArt(
            "$OUTLINE g=7CB342 y=FDD835 d=37474F q=E65100 w=FFF59D r=E53935 k=000000",
            "....oooooo....",
            "..oogggggggo..",
            "o.ogydyydyyyro",
            "ooqyydyydyyyko",
            "oqqoydyydyyyyo",
            "ooqoyyyyyyyyo.",
            "o..owwwwwwwo..",
            "....ooooooo...",
        ),
    ) + FarmFoodSprites.products

    /**
     * The lake: an oval of water seen from the side, with a sandy bank, lighter water near the
     * edge and deeper water in the middle. Made from the shape of an ellipse, pixel by pixel.
     */
    val pond: PixelArt = pixelArt(pondRows(34, 17), palette("$OUTLINE s=D9C58F l=7EC8E3 d=4FA3E0 D=3F8FC9 g=5E9B3A p=8BC34A"))

    /** The same natural pond, grown a little (the lake's third level, issue #111). */
    val pondGrown: PixelArt = pixelArt(pondRows(38, 19), palette("$OUTLINE s=D9C58F l=7EC8E3 d=4FA3E0 D=3F8FC9 g=5E9B3A p=8BC34A"))

    /**
     * The lake made geometric (issue #111: "maior e mais geométrico"): a pool squared to the farm's
     * tiles, so it is seen from the farm's angle like the buildings, with a stone rim, its inner wall
     * in view at the back, glints on the water and deeper water in the middle. Bigger at the last
     * level, with a rope of red and white floats.
     */
    val pool: PixelArt = pixelArt(poolRows(40, 20, floats = false), palette("$OUTLINE l=7EC8E3 d=4FA3E0 D=3F8FC9 h=D6D6D6 H=A9A9A9"))
    val poolBig: PixelArt = pixelArt(poolRows(42, 21, floats = true), palette("$OUTLINE l=7EC8E3 d=4FA3E0 D=3F8FC9 h=D6D6D6 H=A9A9A9 R=D84315 w=FFFFFF"))

    /** Glints on the water, in turns: each spot grows, shines and fades. */
    val shimmer: List<PixelArt> = listOf(
        pixelArt("w=FFFFFF", ".w."),
        pixelArt("w=FFFFFF", "www"),
        pixelArt("w=FFFFFF", "w.w"),
    )

    /** Rings spreading round the float when a fish bites, smallest first. */
    val ripples: List<PixelArt> = listOf(
        pixelArt("w=FFFFFF", ".www.", "w...w", ".www."),
        pixelArt("w=FFFFFF", "..wwwww..", ".w.....w.", "w.......w", ".w.....w.", "..wwwww.."),
        pixelArt("w=FFFFFF", "...wwwwwww...", ".ww.......ww.", "w...........w", ".ww.......ww.", "...wwwwwww..."),
    )

    /** A fish passing under the water now and then: only its dark shape, heading left. */
    val fishShadow = pixelArt(
        "d=2E6A8E",
        ".ddd..d",
        "ddddddd",
        ".ddd..d",
    )

    /** The float: red on top, white below, with a little stick. */
    val float = pixelArt(
        "$OUTLINE r=E53935 h=FF8A80 w=FFFFFF",
        "..o..",
        ".oro.",
        "orhro",
        "orrro",
        "owwwo",
        ".owo.",
        "..o..",
    )

    /** The fishing rod: a bamboo pole from the handle at the bottom left to the tip at the top right. */
    val rod = pixelArt(
        "$OUTLINE t=C8A165 h=5D4037 g=B0BEC5",
        "...............tt",
        "..............tt.",
        ".............tt..",
        "............tt...",
        "...........tt....",
        "..........tt.....",
        ".........tt......",
        "........tt.......",
        ".......tt........",
        "......tt.........",
        ".....hh..........",
        "..oohh...........",
        ".ogoh............",
        ".oohh............",
        "..hh.............",
        ".hh..............",
        "hh...............",
    )

    /** The lake's net: two posts with a rope mesh between them and red floats on top. */
    val net = pixelArt(
        "t=6E4A2B r=E53935 n=B59B74",
        "t..........t",
        "tr.r.r.r.r.t",
        "tnnnnnnnnnnt",
        "t.n.n.n.n.nt",
        "tnnnnnnnnnnt",
        "tn.n.n.n.n.t",
        "t..........t",
    )

    /** Reeds at the edge of the lake. */
    val reeds = pixelArt(
        "g=4E9A3E d=2E6B2A b=8D6E63",
        ".b...b.",
        ".g.b.g.",
        ".g.g.gb",
        "dg.g.dg",
        "dgdgdg.",
        ".ddgd..",
    )

    /** Wheat, which grows in its own way: thin blades, taller blades, then golden stalks. */
    val wheatSprout = pixelArt(
        "g=6BBF4A d=3E7D2C",
        ".g..g..g",
        ".g..g.g.",
        ".dg.dg.d",
        "..d.dd..",
        "...dd...",
    )

    val wheatGrowing = pixelArt(
        "g=6BBF4A d=3E7D2C l=A5D66B",
        "..l...l..l..",
        "..g...g..g..",
        ".lg..lg.lg..",
        ".gg..gg.gg.l",
        ".gd.lgd.gd.g",
        ".gdl.gd.gdg.",
        "..dgg.dggd..",
        "...dgddgd...",
        "....dddd....",
    )

    val wheatRipe = pixelArt(
        "y=E8B931 w=FFE08A t=A9792B d=8A6A2A",
        "..w...w..w..",
        ".wy..wy.wy..",
        ".yy..yy.yy.w",
        ".yd.wyd.yd.y",
        ".td.ytd.tdy.",
        "..tt.dttdt..",
        "...dtdddt...",
        "....dddd....",
    )

    val sprout = pixelArt(
        "g=6BBF4A d=3E7D2C",
        "..g..g..",
        ".ggg.gg.",
        "..dgdg..",
        "...dd...",
        "...d....",
    )

    val growing = pixelArt(
        "g=6BBF4A d=3E7D2C l=9CCC65",
        "....l.l.....",
        "..lgg.ggl...",
        ".lggdgdgggl.",
        "lggdggdgdggl",
        ".gdggdggdg..",
        "..dgddgdd...",
        "....ddd.....",
        ".....d......",
    )

    /** Two frames of each animal: standing, then a calm move (pecking, tail, head). */
    val animals: Map<Animal, List<PixelArt>> = mapOf(
        Animal.CHICKEN to listOf(
            pixelArt(
                "$OUTLINE w=FFFFFF s=E0E0E0 r=D84315 y=FFB300 k=000000",
                "......rr......",
                ".....owwo.....",
                "....owkwwy....",
                "....owwwo.....",
                ".o..owwwo.....",
                "owooowwwwo....",
                "owwwwwwwwwo...",
                "owwswwwswwo...",
                ".owwsssswo....",
                "..ooowwoo.....",
                "....y..y......",
                "...yy.yy......",
            ),
            pixelArt(
                "$OUTLINE w=FFFFFF s=E0E0E0 r=D84315 y=FFB300 k=000000",
                "..............",
                "..............",
                ".o............",
                "owoo....rr....",
                "owwwooo.owo...",
                "owwswwwowkwy..",
                "owwwwwwwwwo...",
                "owwswwwswwo...",
                ".owwsssswo....",
                "..ooowwoo.....",
                "....y..y......",
                "...yy.yy......",
            ),
        ),
        Animal.COW to listOf(
            pixelArt(
                "$OUTLINE w=FAFAFA b=3E2723 p=F8BBD0 h=BCAAA4 k=000000",
                "...............h..h.",
                "..............owwwwo",
                "..ooooooooooooowkwkw",
                ".owwbbwwwwwbbwowwwwo",
                "owwwbbbwwwwbbwowpppo",
                "owwwwbwwwwwwwwwoppo.",
                ".owwwwwwwbbwwwwo....",
                "..owwwwwwbbwwwo.....",
                "..owwo.....owwo.....",
                "..obbo.....obbo.....",
            ),
            pixelArt(
                "$OUTLINE w=FAFAFA b=3E2723 p=F8BBD0 h=BCAAA4 k=000000",
                "...............h..h.",
                "..............owwwwo",
                "o.ooooooooooooowkwkw",
                "oowwbbwwwwwbbwowwwwo",
                ".owwbbbwwwwbbwowpppo",
                ".owwwbwwwwwwwwwoppo.",
                ".owwwwwwwbbwwwwo....",
                "..owwwwwwbbwwwo.....",
                "..owwo.....owwo.....",
                "..obbo.....obbo.....",
            ),
        ),
        Animal.SHEEP to listOf(
            pixelArt(
                "$OUTLINE w=F5F5F5 s=D7D7D7 f=424242 e=FFFFFF",
                "...oo.oo.oo.....",
                "..owwowwowwo....",
                ".owwwwswwwwwoff.",
                "owwswwwwwswwfeff",
                "owwwwwswwwwwffff",
                ".owwswwwwwswoff.",
                "..owwwwswwwo....",
                "...of.....fo....",
                "...ff.....ff....",
            ),
            pixelArt(
                "$OUTLINE w=F5F5F5 s=D7D7D7 f=424242 e=FFFFFF",
                "...oo.oo.oo.....",
                "..owwowwowwo....",
                ".owwwwswwwwwo...",
                "owwswwwwwswwoff.",
                "owwwwwswwwwwffff",
                ".owwswwwwwswffff",
                "..owwwwswwwo.ff.",
                "...of.....fo....",
                "...ff.....ff....",
            ),
        ),
    )

    /** The house at its first level, in isometric pixel art (see [FarmBuildingPixels]). */
    val house: PixelArt get() = FarmBuildingArt.houses[0]

    /** The barn at its first level. */
    val barn: PixelArt get() = FarmBuildingArt.barns[0]

    /**
     * The truck at its first level: an old farm cart, parked in the yard between the house and the
     * barn. Tapping it opens the orders. Its later levels are in [FarmBuildingArt.fleets].
     */
    val truck: PixelArt get() = FarmBuildingArt.trucks[0]

    /**
     * The mill at its first level: a stone tower with a cap and four sails, drawn in [MILL_FRAMES] turns of a
     * quarter of a circle (the sails look the same every quarter turn). The first frame is the
     * mill at rest; the others follow it while the mill works.
     */
    val mill: List<PixelArt> get() = FarmBuildingArt.mills[0]

    val tree = pixelArt(
        "$OUTLINE g=4E9A3E l=6BBF4A d=2E6B2A t=7A5230",
        "....oooo....",
        "..oolllloo..",
        ".olllglllgo.",
        "olglllllgllo",
        "olllglgllllo",
        "oglllllllgdo",
        ".odlglllgdo.",
        "..oddgddddo.",
        "...ooddoo...",
        ".....tt.....",
        ".....tt.....",
        "....ottt....",
    )

    val bush = pixelArt(
        "$OUTLINE g=4E9A3E l=6BBF4A p=F48FB1",
        "..oooo..",
        ".olplgo.",
        "olglllpo",
        "ogllgllo",
        ".oooooo.",
    )

    /**
     * The coin of the purse and of every price: a round disc, 12 squares across, with a stepped
     * outline, a lighter rim on the upper left, a darker one on the lower right, a face with a
     * shine and a mark in the middle.
     */
    val coin = pixelArt(
        "$OUTLINE f=FFD54F e=F2B705 d=C98A00 w=FFF59D s=FFFDE7 m=E0A100",
        "....oooo....",
        "..oowweeoo..",
        ".oweeeeeedo.",
        ".oweffffedo.",
        "owesfffffedo",
        "owesfmmffedo",
        "oweffmmffedo",
        "oweffmmffedo",
        ".odeffffedo.",
        ".oddeeeeddo.",
        "..ooddddoo..",
        "....oooo....",
    )

    /** The star of the purse: yellow with an outline, so it still reads on any background. */
    val star = pixelArt(
        "$OUTLINE y=FFD54F d=E0A100 w=FFF59D",
        ".....oo.....",
        ".....oo.....",
        "....oyyo....",
        "....oywo....",
        "ooooyywyoooo",
        "oyyywyyyyydo",
        ".oyyyyyyydo.",
        "..oyyyyydo..",
        "..oyyyyydo..",
        ".oyyydoyydo.",
        ".oyydo.oydo.",
        "..oo....oo..",
    )

    val sun = pixelArt(
        "y=FFD54F o=FFB300 w=FFF59D",
        ".....o.....",
        "..o..o..o..",
        "...yyyyy...",
        "..ywwyyyy..",
        "ooywyyyyyoo",
        "..yyyyyyy..",
        "..yyyyyyy..",
        "...yyyyy...",
        "..o..o..o..",
        ".....o.....",
    )

    val moon = pixelArt(
        "m=FFF3C4 s=E6D9A8",
        "...mmm...",
        ".mmmm....",
        ".mmm.....",
        "mmms.....",
        "mmms.....",
        "mmms.....",
        ".mmms....",
        ".mmmmm...",
        "...mmmm..",
    )

    val cloud = pixelArt(
        "w=FFFFFF s=E3F2FD",
        "....wwww........",
        "..wwwwwwww.www..",
        ".wwwwwwwwwwwwwww",
        "wwwwwwwwwwwwwwww",
        ".sssssssssssss..",
    )

    val drop = pixelArt(
        "w=FFFFFF b=4FA3E0",
        "..b..",
        ".bbb.",
        "bbwbb",
        "bbbbb",
        ".bbb.",
    )

    val sparkle = pixelArt(
        "y=FFD54F w=FFFFFF",
        "..y..",
        "..y..",
        "yywyy",
        "..y..",
        "..y..",
    )

    /** A small heart that floats above what was petted. */
    val heart = pixelArt(
        "o=7A1F2B r=E8505B h=FFB3B9",
        ".oo.oo.",
        "ohhorro",
        "ohrrrro",
        "orrrrro",
        ".orrro.",
        "..oro..",
        "...o...",
    )

    /**
     * The soil upgrade: a long earthworm crawling over the soil, its body along the ground, arched
     * in an upside-down U in the middle and on along the ground to its head on the right. Light and
     * dark rings alternate along the body, like a real earthworm's segments.
     */
    val earthworm = pixelArt(
        "$OUTLINE h=FFC9D2 p=F09AAD d=B5546A e=1A1A1A s=8B5A2B S=6B4220",
        ".......ooooooooo.........",
        "......odddhhddhho........",
        ".....ohpddppddppdo.......",
        ".....oppoooooooddo.......",
        ".....oddo.....oddo.......",
        ".oooooddo.....oppooooooo.",
        "ohhhddppo.....oppdhhddeho",
        "opppddppo.....odddppddppo",
        ".ooooooo.......ooooooooo.",
        "sSsSsSsSsSsSsSsSsSsSsSsSs",
        "SsSsSsSsSsSsSsSsSsSsSsSsS",
    )

    /** The pasture upgrade: a tuft of grass in front of a small wooden fence. */
    val grassTuft = pixelArt(
        "$OUTLINE w=C8955A W=8B5E34 g=6BBF4A G=4E9A3E l=A5D86A",
        "ooo......o.....ooo",
        "owo.....ogo....owo",
        "owo.o...ogo...oowo",
        "owowgwwwwGgwwwgowo",
        "oWoWlWWWWlgWWgloWo",
        "owo.olo.ogloogoowo",
        "owo.ogloogGoggoowo",
        "owlwwwgwgGgwlwwgwo",
        "oWglWWgglgggGWggWo",
        "owoGlogGglgGgglowo",
        "owooglGggglgggoowo",
        "owoogGlggGglgGoowo",
        "owooGgglGggglgoowo",
        "....oooooooooo....",
    )

    /**
     * The automatic feeder in the paddock: a small wooden trough on two legs, empty, and with food
     * heaped in it (greens and grain, whatever was put in). Narrow enough to stand next to an animal.
     * Both are the same size, so the feeder's place on the screen never moves.
     */
    val trough = pixelArt(
        "$OUTLINE w=C8955A W=8B5E34 l=E0B27A e=5D4030",
        "..........",
        "..........",
        "oooooooooo",
        "olllllllwo",
        "oeeeeeeeeo",
        "owwwwwwwwo",
        ".oWWWWWWo.",
        ".oWo..oWo.",
        ".oo....oo.",
    )
    val troughFull = pixelArt(
        "$OUTLINE w=C8955A W=8B5E34 g=6BBF4A y=FBC02D G=4E9A3E",
        "...oggo...",
        ".oogyGyoo.",
        "oyGgygGgyo",
        "oGygGyGygo",
        "oyGgyGgyGo",
        "owwwwwwwwo",
        ".oWWWWWWo.",
        ".oWo..oWo.",
        ".oo....oo.",
    )
}

/**
 * The rows of the lake's picture, [w] × [h]: an ellipse with an outline, a sandy bank, light
 * water near the bank, deep water in the middle with a darker streak, and two lily pads.
 */
private fun pondRows(w: Int, h: Int): List<String> {
    val cx = w / 2f
    val cy = h / 2f
    fun d(x: Int, y: Int): Float {
        val dx = (x + 0.5f - cx) / cx
        val dy = (y + 0.5f - cy) / cy
        return dx * dx + dy * dy
    }
    fun inside(x: Int, y: Int) = x in 0 until w && y in 0 until h && d(x, y) <= 1f
    // Lily pads, placed for the first pond (34 × 17) and moved along when it grows.
    val pads = listOf(9 to 7, 10 to 7, 9 to 8, 23 to 10, 24 to 10, 24 to 9)
        .map { (x, y) -> Math.rint(x * w / 34.0).toInt() to Math.rint(y * h / 17.0).toInt() }.toSet()
    return List(h) { y ->
        buildString {
            for (x in 0 until w) {
                val v = d(x, y)
                append(
                    when {
                        !inside(x, y) -> '.'
                        !inside(x - 1, y) || !inside(x + 1, y) || !inside(x, y - 1) || !inside(x, y + 1) -> 'o'
                        v > 0.72f -> 's'
                        (x to y) in pads -> if (x % 2 == 0) 'g' else 'p'
                        v > 0.42f -> 'l'
                        y == h / 2 && x in w / 3 until w * 2 / 3 -> 'D'
                        else -> 'd'
                    },
                )
            }
        }
    }
}

/**
 * The rows of the geometric lake, [w] × [h] squares: a square of the farm's map with rounded corners
 * (a superellipse in the map's axes), seen at the farm's angle, so it fills its picture corner to
 * corner. The stone rim is a few squares wide; at the back its inner wall shows above the water,
 * with a shadow under it. [floats] adds a rope of red and white floats near the front right bank.
 */
private fun poolRows(w: Int, h: Int, floats: Boolean): List<String> {
    val power = 3.2
    val cx = w / 2.0
    val cy = h / 2.0
    val k = Math.pow(2.0, -1 / power)
    fun u(x: Int, y: Int) = k * ((x + 0.5 - cx) / cx + (y + 0.5 - cy) / cy)
    fun v(x: Int, y: Int) = k * ((x + 0.5 - cx) / cx - (y + 0.5 - cy) / cy)
    fun n(x: Int, y: Int) = Math.pow(Math.pow(abs(u(x, y)), power) + Math.pow(abs(v(x, y)), power), 1 / power)
    fun inside(x: Int, y: Int) = x in 0 until w && y in 0 until h && n(x, y) <= 1.0
    val rim = 1 - 4.6 / h
    val wall = rim - 2.6 / h
    return List(h) { y ->
        buildString {
            for (x in 0 until w) {
                val uu = u(x, y)
                val vv = v(x, y)
                val m = n(x, y)
                val back = y + 0.5 < cy
                append(
                    when {
                        !inside(x, y) -> '.'
                        !inside(x - 1, y) || !inside(x + 1, y) || !inside(x, y - 1) || !inside(x, y + 1) -> 'o'
                        m > rim -> if (back || (x * 3 + y) % 9 != 0) 'h' else 'H'
                        m > wall && back -> 'H'
                        m > wall - 1.6 / h && back -> 'D'
                        floats && abs(uu - 0.62) < 1.1 / h && vv > -0.5 && vv < 0.35 -> if ((x / 2) % 2 == 0) 'R' else 'w'
                        abs(uu + 0.3) < 0.9 / h && abs(vv) < 0.45 && x % 3 != 0 -> 'l'
                        abs(vv - 0.42) < 0.9 / h && abs(uu) < 0.35 && x % 3 != 0 -> 'l'
                        m < 0.3 -> 'D'
                        else -> 'd'
                    },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Drawing.
// ---------------------------------------------------------------------------------------------

/** Pixel size for a grid: whole pixels, about 14 sprite pixels to a tile. */
fun farmPixel(grid: IsoGrid): Float = max(1f, floor(grid.tileW / 14f))

private fun DrawScope.diamond(grid: IsoGrid, c: Int, r: Int, color: Color, edge: Color?) {
    val t = grid.toScreen(c.toFloat(), r.toFloat())
    val path = Path().apply {
        moveTo(t.x, t.y)
        lineTo(t.x + grid.tileW / 2, t.y + grid.tileH / 2)
        lineTo(t.x, t.y + grid.tileH)
        lineTo(t.x - grid.tileW / 2, t.y + grid.tileH / 2)
        close()
    }
    drawPath(path, color)
    if (edge != null) drawPath(path, edge, style = Stroke(max(1f, grid.tileW / 40f)))
}

/** Draws [art] with its bottom center at [foot], [px] pixels per square. */
private fun DrawScope.stand(art: PixelArt, foot: Offset, px: Float, flip: Boolean = false, alpha: Float = 1f) =
    art.draw(this, floor(foot.x - art.width * px / 2), floor(foot.y - art.height * px), px, alpha, flip)

/** Night tint for the sprites in dark mode, so they sit in the dimmed scene. */
private fun night(p: Palette): (Color) -> Color = if (p.isDark) { c -> lerp(c, Color(0xFF101828), 0.3f) } else { c -> c }

private val nightCache = HashMap<PixelArt, PixelArt>()

private fun PixelArt.forPalette(p: Palette): PixelArt =
    if (!p.isDark) this else nightCache.getOrPut(this) { recolored(night(p)) }

private val sharpCache = HashMap<PixelArt, Array<PixelArt?>>()

/**
 * A new picture (a building) for [p]: dimmed at night and stronger in high contrast, with the
 * outline black there, like [PixelColors]. Made once per picture and palette (nothing is
 * allocated when it is drawn again).
 */
private fun PixelArt.sharp(p: Palette): PixelArt {
    if (!p.isDark && p.mode != ColorMode.HIGH_CONTRAST) return this
    val slot = (if (p.isDark) 1 else 0) + 2 * p.mode.ordinal
    val made = sharpCache.getOrPut(this) { arrayOfNulls(2 * ColorMode.entries.size) }
    return made[slot] ?: run {
        val outline = PixelColors.adapt(PixelColors.Day.outline, p)
        recolored { c -> PixelColors.adapt(c, p).let { if (it == outline && p.mode == ColorMode.HIGH_CONTRAST) Color.Black else it } }
    }.also { made[slot] = it }
}

/**
 * What one moment of the farm looks like on the scene; [glow] rings a bed just bought, [sail] is
 * the mill's turn, [ripple] the lake's glints and [swim] whether a fish may pass in the lake.
 */
class FarmScene(
    val world: FarmWorld,
    val now: Long,
    val tick: Int,
    val glow: Int? = null,
    val sail: Int = 0,
    val ripple: Int = 0,
    val swim: Boolean = false,
    val touch: FarmTouch? = null,
)

/**
 * A bed or an animal that was just touched: it hops (animals) or wiggles (plants) and [hearts]
 * float up above it. [progress] runs from 0 to 1; [swing] is how much it moves (0 with movement
 * switched off: the hearts then just stay where they are, without rising).
 */
class FarmTouch(val isPlot: Boolean, val index: Int, val progress: Float, val hearts: Int, val swing: Float) {
    /** Whole pixels an animal is lifted: two small hops. */
    fun hop(): Int = (abs(sin(progress * PI * 2)) * HOP_PIXELS * swing).roundToInt()

    /** Whole pixels a plant leans sideways: a wiggle that settles. */
    fun wiggle(): Int = (sin(progress * PI * 6) * (1f - progress) * WIGGLE_PIXELS * swing).roundToInt()

    /** How visible the hearts are: fully, then fading out in the last stretch. */
    fun alpha(): Float = if (progress < FADE_FROM) 1f else (1f - (progress - FADE_FROM) / (1f - FADE_FROM)).coerceIn(0f, 1f)

    /** Pixels the hearts have floated up. */
    fun rise(): Int = (progress * RISE_PIXELS * swing).roundToInt()

    private companion object {
        const val HOP_PIXELS = 3f
        const val WIGGLE_PIXELS = 1.6f
        const val RISE_PIXELS = 9f
        const val FADE_FROM = 0.6f
    }
}

/** The heart for a palette (dimmed at night, stronger in high contrast), made once per palette. */
private val heartCache = HashMap<Int, PixelArt>()

private fun heartFor(p: Palette): PixelArt =
    heartCache.getOrPut((if (p.isDark) 1 else 0) + 2 * p.mode.ordinal) { FarmSprites.heart.recolored { PixelColors.adapt(it, p) } }

/** The same heart in grey, for a heart not earned yet in a row of hearts. */
private val greyHeartCache = HashMap<Int, PixelArt>()

/** The heart for a row of hearts: in colour when [earned], grey when not (the outline stays, so its shape is always clear). */
fun heartArt(p: Palette, earned: Boolean): PixelArt = if (earned) heartFor(p) else
    greyHeartCache.getOrPut((if (p.isDark) 1 else 0) + 2 * p.mode.ordinal) {
        heartFor(p).recolored { c ->
            val l = 0.3f * c.red + 0.59f * c.green + 0.11f * c.blue
            val g = if (p.isDark) 0.35f + l * 0.4f else 0.55f + l * 0.4f
            androidx.compose.ui.graphics.Color(g, g, g, c.alpha)
        }
    }

/**
 * [n] hearts in a tight group (up to three in a row, more in a second row below), floating above
 * [anchor], the point over the middle of what was touched.
 */
private fun DrawScope.drawHearts(touch: FarmTouch, anchor: Offset, p: Palette, farmPx: Float) {
    val art = heartFor(p)
    // A little larger than the rest of the picture, in whole pixels, so the group is easy to see.
    val px = max(1f, floor(farmPx * 1.5f))
    val n = touch.hearts.coerceIn(1, FarmRules.MAX_HEARTS)
    val bottom = if (n <= 3) n else 3
    val top = n - bottom
    val step = (art.width - 1) * px
    val lift = touch.rise() * farmPx
    val alpha = touch.alpha()
    fun row(count: Int, y: Float) {
        for (k in 0 until count) {
            val x = anchor.x + (k - (count - 1) / 2f) * step - art.width * px / 2
            // Every other heart sits a little higher, so the group looks cuddled together.
            val bob = if (k % 2 == 1) px * 1.5f else 0f
            art.draw(this, floor(x), floor(y - bob - lift), px, alpha)
        }
    }
    row(bottom, anchor.y - art.height * px)
    if (top > 0) row(top, anchor.y - art.height * px - (art.height - 2) * px)
}

/** A fish passes in the lake once every this many turns of its glints, crossing it in [FISH_STEPS] turns. */
const val FISH_EVERY = 36
const val FISH_STEPS = 9

/** The turns the mill's sails go through. */
val MILL_FRAMES: Int get() = FarmSprites.mill.size

/**
 * The whole farm: ground, lane, beds with their crops, the paddock with its fence and animals,
 * the house, the barn and trees. Things nearer the front are drawn last.
 */
fun DrawScope.drawFarmScene(
    scene: FarmScene,
    p: Palette,
    grid: IsoGrid = FarmMap.grid(size.width, size.height, FarmMap.rows(scene.world.plots.size, scene.world.pens.size)),
    /** How far past its own edges the sky and the meadow go on, for a scene that can be dragged past them. */
    bleed: Float = 0f,
) {
    val c = PixelColors.of(p)
    val px = farmPixel(grid)
    val b = bleed
    drawRect(c.sky, Offset(-b, -b), Size(size.width + 2 * b, size.height + 2 * b))
    // The sky, then a meadow stretching to the horizon behind the farm.
    val skyPx = max(2f, floor(size.width / 110f))
    val horizon = max(size.height * 0.05f, grid.origin.y - grid.tileH * FarmMap.BACK_TILES)
    if (p.isDark) {
        stand(FarmSprites.moon, Offset(size.width * 0.84f, horizon * 0.55f), skyPx)
        for ((x, y) in listOf(0.12f to 0.2f, 0.3f to 0.45f, 0.5f to 0.15f, 0.65f to 0.55f, 0.92f to 0.25f)) {
            drawRect(Color(0xFFFFF8E1), Offset(size.width * x, horizon * y), Size(skyPx, skyPx))
        }
    } else {
        stand(FarmSprites.sun, Offset(size.width * 0.84f, horizon * 0.55f), skyPx)
    }
    val drift = (scene.tick % 240) / 240f
    for ((x, y) in listOf(0.18f to 0.3f, 0.55f to 0.55f, 0.9f to 0.8f)) {
        val cx = ((x + drift * 0.15f) % 1.1f) * size.width
        stand(FarmSprites.cloud.forPalette(p), Offset(cx, horizon * y), skyPx)
    }
    // Far fields in two bands, a row of small trees on the horizon and a meadow up to the farm.
    drawRect(lerp(c.grassDark, c.sky, 0.5f), Offset(-b, horizon), Size(size.width + 2 * b, size.height - horizon + b))
    drawRect(lerp(c.grass, c.sky, 0.3f), Offset(-b, horizon + skyPx * 6), Size(size.width + 2 * b, size.height - horizon + b))
    val far = FarmSprites.tree.forPalette(p).recolored { lerp(it, c.sky, 0.35f) }
    var tx = skyPx * 4
    var k = 0
    while (tx < size.width) {
        stand(far, Offset(tx, horizon + skyPx * 7), skyPx * 0.6f)
        tx += skyPx * (11 + (k * 7) % 9)
        k++
    }
    drawRect(lerp(c.grass, c.grassDark, 0.15f), Offset(-b, horizon + skyPx * 9), Size(size.width + 2 * b, size.height - horizon + b))
    val w = scene.world
    val plotCells = FarmMap.plots.take(w.plots.size).toSet()
    val edge = if (p.strongOutlines) c.outline else null
    // The ground.
    val columns = FarmMap.COLUMNS
    val rows = FarmMap.rows(w.plots.size, w.pens.size)
    for (r in 0 until rows) for (col in 0 until columns) {
        val cell = col to r
        val inPaddock = FarmMap.inPaddock(col, r, w.pens.size)
        val color = when {
            cell in plotCells -> {
                val plot = w.plots[FarmMap.plots.indexOf(cell)]
                if (plot.wateredAt != null && plot.sown != null) c.soilDark else c.soil
            }
            FarmMap.isLane(col, r) -> lerp(c.soil, c.cream, 0.45f)
            inPaddock -> lerp(c.grass, c.sun, if ((col + r) % 2 == 0) 0.22f else 0.3f)
            else -> if ((col + r) % 2 == 0) c.grass else lerp(c.grass, c.grassDark, 0.35f)
        }
        diamond(grid, col, r, color, edge)
        if (cell in plotCells) {
            // Furrows across the bed.
            val t = grid.toScreen(col + 0.25f, r + 0.5f)
            val u = grid.toScreen(col + 0.75f, r + 0.5f)
            drawLine(c.soilDark, t, u, max(1f, px * 0.6f))
        }
    }
    // The gravel yard under the vehicles.
    for ((dc, dr) in FarmMap.driveway) diamond(grid, dc, dr, lerp(c.soil, c.cream, if ((dc + dr) % 2 == 0) 0.45f else 0.55f), edge)
    // A bed just bought blinks a bright ring, so it is easy to see where it went.
    val glow = scene.glow?.let { FarmMap.plots.getOrNull(it) }
    if (glow != null && scene.tick % 2 == 0) {
        val (gc, gr) = glow
        val t = grid.toScreen(gc.toFloat(), gr.toFloat())
        val ring = Path().apply {
            moveTo(t.x, t.y - px * 2)
            lineTo(t.x + grid.tileW / 2 + px * 3, t.y + grid.tileH / 2)
            lineTo(t.x, t.y + grid.tileH + px * 2)
            lineTo(t.x - grid.tileW / 2 - px * 3, t.y + grid.tileH / 2)
            close()
        }
        drawPath(ring, c.outline, style = Stroke(px * 2.4f))
        drawPath(ring, c.sun, style = Stroke(px * 1.4f))
    }
    // The paddock fence along its four sides.
    val fence = c.woodDark
    val fc0 = 0f
    val fc1 = FarmMap.PADDOCK_RIGHT.toFloat()
    val fr0 = FarmMap.paddockRows(w.pens.size).first.toFloat()
    val fr1 = FarmMap.paddockRows(w.pens.size).last + 1f
    val stroke = max(2f, px)
    for ((a, b) in listOf(fc0 to fr0 to (fc1 to fr0), fc1 to fr0 to (fc1 to fr1), fc0 to fr1 to (fc1 to fr1), fc0 to fr0 to (fc0 to fr1))) {
        val s = grid.toScreen(a.first, a.second)
        val e = grid.toScreen(b.first, b.second)
        drawLine(fence, s - Offset(0f, px * 3), e - Offset(0f, px * 3), stroke)
        drawLine(fence, s - Offset(0f, px * 6), e - Offset(0f, px * 6), stroke)
    }

    // Everything standing on the ground, back to front.
    data class Thing(val depth: Float, val draw: () -> Unit)
    val things = ArrayList<Thing>()
    var heartAnchor: Offset? = null
    fun foot(col: Float, row: Float) = grid.toScreen(col + 0.5f, row + 0.5f)
    // The buildings grow with the upgrades (item 27): the house and the barn take a bigger block (issue #111).
    val houseTier = FarmLook.clamp(FarmLook.house(w))
    val barnTier = FarmLook.clamp(FarmLook.barn(w))
    val truckTier = FarmLook.clamp(FarmLook.truck(w))
    // Each thing is drawn at the depth of its area (backlog item 31).
    things += Thing(FarmMap.house(houseTier).depth) { stand(FarmBuildingArt.houses[houseTier].sharp(p), FarmMap.houseFoot(grid, houseTier), px) }
    things += Thing(FarmMap.barn(barnTier).depth) { stand(FarmBuildingArt.barns[barnTier].sharp(p), FarmMap.barnFoot(grid, barnTier), px) }
    // The orders' vehicles, each on its own slot, and the mailbox by the lane.
    for ((art, slot) in FarmMap.fleet(truckTier)) things += Thing(slot.depth) { stand(art.sharp(p), slot.isoFoot(grid), px) }
    things += Thing(FarmMap.MAILBOX.depth) { stand(FarmBuildingArt.mailbox.sharp(p), FarmMap.mailboxFoot(grid), px) }
    // The farm supply store at the back right, behind the house: where beds, animals and buildings are bought.
    things += Thing(FarmMap.SHOP.depth) { stand(FarmBuildingArt.shop.sharp(p), FarmMap.shopFoot(grid), px) }
    for ((tc, tr) in FarmMap.trees) things += Thing(tc + tr + 0.1f) { stand(FarmSprites.tree.forPalette(p), foot(tc, tr), px) }
    for ((bc, br) in FarmMap.bushes) things += Thing(bc + br + 0.1f) { stand(FarmSprites.bush.forPalette(p), foot(bc, br), px) }

    if (w.mill != null) things += Thing(FarmMap.MILL.depth) { drawMill(scene, p, grid, px, c.outline, c.sun, FarmLook.clamp(FarmLook.mill(w))) }
    if (w.lake != null) things += Thing(FarmMap.LAKE.depth) { drawLake(scene, p, grid, px, c.outline, FarmLook.clamp(FarmLook.lake(w))) }
    // The wood-fired oven next to the mill (backlog item 32): its fire glows, and flickers, while something bakes.
    if (FarmRules.hasOven(w)) things += Thing(FarmMap.OVEN.depth) {
        val baking = FarmRules.ovenBaking(w, scene.now)
        val art = if (!baking) FarmBuildingArt.oven else FarmBuildingArt.ovenBaking[if (scene.swim) scene.tick.mod(FarmBuildingArt.ovenBaking.size) else 0]
        stand(art.sharp(p), FarmMap.ovenFoot(grid), px)
    }

    // The automatic feeder in the paddock's back corner, heaped with food while it has some; the
    // animal beside it stands in front of it.
    if (FarmRules.hasFeeder(w)) {
        val (fc, fr) = FarmMap.FEEDER_CELL
        things += Thing(fc + fr + 0.4f) {
            stand((if (FarmRules.feederTotal(w) > 0) FarmSprites.troughFull else FarmSprites.trough).forPalette(p), FarmMap.feederFoot(grid), px)
        }
    }

    w.plots.forEachIndexed { i, plot ->
        val (col, r) = FarmMap.plots.getOrNull(i) ?: return@forEachIndexed
        val f = foot(col.toFloat(), r.toFloat())
        things += Thing(col + r + 0.5f) {
            val crop = plot.sown
            val touched = scene.touch?.takeIf { it.isPlot && it.index == i }
            if (touched != null) heartAnchor = f - Offset(0f, px * 18)
            if (crop != null) translate(touched?.wiggle()?.times(px) ?: 0f, 0f) {
                when (FarmRules.stage(plot, scene.now)) {
                    Stage.SPROUT -> stand((if (crop == Crop.WHEAT) FarmSprites.wheatSprout else FarmSprites.sprout).forPalette(p), f + Offset(0f, px), px)
                    Stage.GROWING -> stand((if (crop == Crop.WHEAT) FarmSprites.wheatGrowing else FarmSprites.growing).forPalette(p), f + Offset(0f, px), px)
                    Stage.RIPE -> {
                        stand((if (crop == Crop.WHEAT) FarmSprites.wheatRipe else FarmSprites.growing).forPalette(p), f + Offset(0f, px), px)
                        stand(FarmSprites.products.getValue(crop.item).forPalette(p), f - Offset(0f, px * 5), px)
                        if (scene.tick % 2 == 0) stand(FarmSprites.sparkle, f - Offset(-px * 7, px * 15), px)
                    }
                    Stage.EMPTY -> Unit
                }
                if (FarmRules.canWater(plot, scene.now)) stand(FarmSprites.drop, f - Offset(px * 7, px * 11), px)
                if (FarmRules.stage(plot, scene.now) != Stage.RIPE) {
                    // A small bar shows how far the crop has grown.
                    val bw = px * 10
                    val top = f + Offset(-bw / 2, px * 2.5f)
                    drawRect(c.outline.copy(alpha = 0.5f), top, Size(bw, px * 1.5f))
                    drawRect(c.sun, top, Size(bw * FarmRules.progress(plot, scene.now), px * 1.5f))
                }
            }
        }
    }
    w.pens.forEachIndexed { i, pen ->
        val (col, r) = FarmMap.pens.getOrNull(i) ?: return@forEachIndexed
        val f = foot(col.toFloat(), r.toFloat())
        val stands = FarmMap.penFoot(grid, i)
        things += Thing(col + r + 0.5f) {
            val frames = FarmSprites.animals.getValue(pen.kind)
            // Each animal moves on its own beat, slowly.
            val frame = frames[((scene.tick + i) / 2) % frames.size]
            val ready = FarmRules.waiting(pen, scene.now)
            val touched = scene.touch?.takeIf { !it.isPlot && it.index == i }
            stand(frame.forPalette(p), stands - Offset(0f, (touched?.hop() ?: 0) * px), px, flip = i % 2 == 1)
            // A hungry animal asks for its food in a thought bubble (backlog item 24); a product
            // waiting then sits in its own bubble beside it.
            val hungry = FarmRules.isHungry(pen, scene.now)
            val food = if (hungry) FarmSprites.products.getValue(FarmRules.wants(w, pen)) else null
            // The hearts float above the animal, and above its bubbles when it has some.
            if (touched != null) {
                val bubble = maxOf(
                    if (ready > 0) px * (FarmSprites.products.getValue(pen.kind.item).height + 7) else 0f,
                    if (food != null) px * (foodBubbleHeight(food) + 2) else 0f,
                )
                heartAnchor = f - Offset(0f, px * (frame.height + 2) + bubble)
            }
            val side = if (food != null && ready > 0) px * (food.width / 2 + 3) else 0f
            if (food != null) drawFoodBubble(food, f - Offset(side, px * (frame.height + 2f)), px, c.outline, lerp(Color.White, c.sun, 0.18f))
            if (ready > 0) {
                // A little speech bubble with the product waiting.
                val icon = FarmSprites.products.getValue(pen.kind.item)
                val top = f - Offset(-side, px * (frame.height + 4f))
                val bw = px * (icon.width + 4)
                val bh = px * (icon.height + 4)
                drawRoundRect(Color.White, Offset(top.x - bw / 2, top.y - bh), Size(bw, bh), CornerRadius(px * 2))
                drawRoundRect(c.outline, Offset(top.x - bw / 2, top.y - bh), Size(bw, bh), CornerRadius(px * 2), style = Stroke(max(1f, px * 0.6f)))
                stand(icon, Offset(top.x, top.y - px * 2), px)
                if (ready > 1) {
                    for (k in 0 until ready) drawCircle(c.outline, px * 0.8f, Offset(top.x - px * 2 + k * px * 2, top.y + px))
                }
            }
        }
    }
    things.sortBy { it.depth }
    things.forEach { it.draw() }
    // The hearts go over everything else.
    val touch = scene.touch
    if (touch != null) heartAnchor?.let { drawHearts(touch, it, p, px) }
}

/**
 * The mill at its place: the tower with its sails (the frame [FarmScene.sail]), a bar under it
 * for the job being ground, and a bubble with the sack when something is ready.
 */
private fun DrawScope.drawMill(scene: FarmScene, p: Palette, grid: IsoGrid, px: Float, outline: Color, fill: Color, tier: Int) {
    val w = scene.world
    val foot = FarmMap.millFoot(grid)
    val frames = FarmBuildingArt.mills[tier]
    val art = frames[scene.sail.mod(frames.size)].sharp(p)
    stand(art, foot, px)
    val job = FarmRules.millCurrent(w, scene.now)
    if (job != null) {
        // A small bar shows how far the job being ground has come, like the one on the beds.
        val bw = px * 10
        val top = foot + Offset(-bw / 2, px * 2.5f)
        drawRect(outline.copy(alpha = 0.5f), top, Size(bw, px * 1.5f))
        drawRect(fill, top, Size(bw * FarmRules.millProgress(w, scene.now), px * 1.5f))
    }
    val ready = FarmRules.millDone(w, scene.now)
    if (ready > 0) {
        val sack = FarmSprites.products.getValue(w.mill!!.jobs.first { it.end <= scene.now }.kind.output)
        // Right above the sails, like the animals' bubbles above their heads.
        val top = foot - Offset(0f, px * (art.height + 1f))
        val bw = px * (sack.width + 4)
        val bh = px * (sack.height + 4)
        drawRoundRect(Color.White, Offset(top.x - bw / 2, top.y - bh), Size(bw, bh), CornerRadius(px * 2))
        drawRoundRect(outline, Offset(top.x - bw / 2, top.y - bh), Size(bw, bh), CornerRadius(px * 2), style = Stroke(max(1f, px * 0.6f)))
        stand(sack, Offset(top.x, top.y - px * 2), px)
        if (ready > 1) {
            for (k in 0 until ready) drawCircle(outline, px * 0.8f, Offset(top.x - px * 2 + k * px * 2, top.y + px))
        }
    }
}

/** Spots of the lake's glints, in squares from the middle of its picture (on the first pond: 11,5, 21,8 and 14,11). */
private val GLINTS = listOf(-6 to -3, 4 to 0, -3 to 3)

/**
 * The lake at its place: the water with reeds, glints that come and go, now and then a fish
 * passing under the surface, the net once placed, and a bubble with a fish when the net has some.
 */
private fun DrawScope.drawLake(scene: FarmScene, p: Palette, grid: IsoGrid, px: Float, outline: Color, tier: Int) {
    val w = scene.world
    val look = FarmBuildingArt.lakes[tier]
    val pond = look.pond
    // Every level is centered on the middle of the first oval and grows all around it (issue #111).
    val bounds = FarmMap.lakeBounds(grid, tier)
    val left = bounds.left
    val top = bounds.top
    pond.sharp(p).draw(this, left, top, px)
    for (reed in look.reeds) stand(FarmSprites.reeds.sharp(p), Offset(left + px * reed.x, top + px * reed.y), px, flip = reed.flip)
    GLINTS.forEachIndexed { k, (gx, gy) ->
        val glint = FarmSprites.shimmer[(scene.ripple + k) % FarmSprites.shimmer.size]
        glint.draw(this, left + (pond.width / 2 + gx) * px, top + (pond.height / 2 + gy) * px, px, alpha = if (p.isDark) 0.5f else 0.85f)
    }
    val turn = scene.ripple % FISH_EVERY
    if (scene.swim && turn < FISH_STEPS) {
        // From the right bank to the left one, slowly.
        val shadow = FarmSprites.fishShadow
        val x = (pond.width - shadow.width - 6) - (pond.width - shadow.width - 12) * turn / (FISH_STEPS - 1f)
        shadow.draw(this, floor(left + x * px), top + px * (pond.height / 2 + 1), px, alpha = 0.55f)
    }
    // The pier over the water, then the net, then the boat (which rocks a little unless movement is off).
    look.pier?.let { it.sharp(p).draw(this, left + px * look.pierX, top + px * look.pierY, px) }
    if (w.lake?.net != null) stand(FarmSprites.net.sharp(p), Offset(left + px * look.netX, top + px * look.netY), px)
    look.boat?.let {
        val rock = if (scene.swim && (scene.ripple / 3) % 2 == 1) px else 0f
        it.sharp(p).draw(this, left + px * look.boatX, top + px * look.boatY + rock, px)
    }
    val ready = FarmRules.netWaiting(w, scene.now)
    if (ready > 0) {
        val fish = FarmSprites.products.getValue(FarmRules.netReady(w, scene.now).keys.first())
        // Above the net, like the animals' bubbles above their heads.
        val tip = Offset(left + px * look.netX, top - px)
        val bw = px * (fish.width + 4)
        val bh = px * (fish.height + 4)
        drawRoundRect(Color.White, Offset(tip.x - bw / 2, tip.y - bh), Size(bw, bh), CornerRadius(px * 2))
        drawRoundRect(outline, Offset(tip.x - bw / 2, tip.y - bh), Size(bw, bh), CornerRadius(px * 2), style = Stroke(max(1f, px * 0.6f)))
        stand(fish, Offset(tip.x, tip.y - px * 2), px)
        if (ready > 1) {
            for (k in 0 until ready) drawCircle(outline, px * 0.8f, Offset(tip.x - px * 2 + k * px * 2, tip.y + px))
        }
    }
}

/** What the fishing card's picture shows. */
enum class FishingView { IDLE, WAITING, BITE, CAUGHT, GONE }

/**
 * The picture of the fishing card: water, the rod from the bank and its line to the float. While
 * waiting the float bobs ([bob]); on a bite it dips with rings and a bright circle around it; a
 * caught [fish] leaps over the water.
 */
fun DrawScope.drawFishing(p: Palette, view: FishingView, bob: Int, fish: Item?) {
    val c = PixelColors.of(p)
    val px = max(1f, floor(minOf(size.height / 34f, size.width / 48f)))
    val shore = size.height * 0.34f
    drawRoundRect(lerp(c.sky, c.grass, 0.15f), Offset.Zero, size, CornerRadius(px * 4))
    clipRect {
        drawRect(c.water, Offset(0f, shore), Size(size.width, size.height - shore))
        drawRect(c.waterLight, Offset(0f, shore), Size(size.width, px * 2))
        for ((x, y) in listOf(0.15f to 0.55f, 0.6f to 0.48f, 0.8f to 0.8f, 0.35f to 0.85f)) {
            val glint = FarmSprites.shimmer[(bob + (x * 10).toInt()) % FarmSprites.shimmer.size]
            glint.draw(this, floor(size.width * x), floor(size.height * y), px, alpha = 0.7f)
        }
        // The bank on the left with the rod resting on it.
        drawRect(c.grass, Offset(0f, shore - px * 3), Size(size.width * 0.22f, size.height - shore + px * 3))
        drawRect(lerp(c.grass, c.grassDark, 0.4f), Offset(size.width * 0.22f - px * 2, shore - px * 3), Size(px * 2, size.height - shore + px * 3))
        val rod = FarmSprites.rod.forPalette(p)
        val rodLeft = floor(size.width * 0.06f)
        val rodTop = floor(size.height - rod.height * px - px * 2)
        rod.draw(this, rodLeft, rodTop, px)
        val tip = Offset(rodLeft + rod.width * px - px, rodTop + px)
        val floatX = floor(size.width * 0.62f)
        val water = shore + (size.height - shore) * 0.4f
        when (view) {
            FishingView.IDLE -> {
                // The float hangs from the tip, ready to be cast.
                val hang = tip + Offset(px * 2, px * 12)
                drawLine(c.outline, tip, hang - Offset(0f, FarmSprites.float.height * px), max(1f, px * 0.5f))
                stand(FarmSprites.float.forPalette(p), hang, px)
            }
            FishingView.WAITING, FishingView.GONE -> {
                val y = water + if (view == FishingView.WAITING && bob % 2 == 1) px else 0f
                val f = FarmSprites.float
                drawLine(c.outline, tip, Offset(floatX, y - f.height * px), max(1f, px * 0.5f))
                stand(f.forPalette(p), Offset(floatX, y + px * 2), px)
                val ring = FarmSprites.ripples[0]
                stand(ring, Offset(floatX, y + px * 4), px, alpha = 0.6f)
                if (view == FishingView.GONE) {
                    // The fish swims off to the right.
                    FarmSprites.fishShadow.draw(this, floatX + px * 14, y + px * 6, px, alpha = 0.55f, flipX = true)
                }
            }
            FishingView.BITE -> {
                // The float dips: only its red top shows above the rings, inside a bright circle.
                val f = FarmSprites.float
                val y = water + px * 2
                val ring = FarmSprites.ripples[(bob % (FarmSprites.ripples.size - 1)) + 1]
                stand(ring, Offset(floatX, y + px * 2), px)
                drawLine(c.outline, tip, Offset(floatX, y - px * 4), max(1f, px * 0.5f))
                clipRect(bottom = y) { stand(f.forPalette(p), Offset(floatX, y + px * 3), px) }
                val middle = Offset(floatX, y - px)
                drawCircle(c.outline, px * 8, middle, style = Stroke(px * 2.4f))
                drawCircle(c.sun, px * 8, middle, style = Stroke(px * 1.4f))
            }
            FishingView.CAUGHT -> {
                // The fish leaps out of the water on the line, twice its size, with a sparkle.
                val art = fish?.let { FarmSprites.products[it] }
                stand(FarmSprites.ripples[2], Offset(floatX, water + px * 4), px, alpha = 0.7f)
                if (art != null) {
                    val y = water + px * 2
                    val mouth = Offset(floatX + art.width * px - px, y - art.height * px)
                    drawLine(c.outline, tip, mouth, max(1f, px * 0.5f))
                    stand(art.forPalette(p), Offset(floatX, y), px * 2)
                    stand(FarmSprites.sparkle, Offset(floatX + art.width * px + px * 4, y - art.height * px * 2 + px * 4), px)
                }
            }
        }
    }
}

/** The lake with its net standing in the water, as large as fits: the net's picture in the Build list. */
fun DrawScope.drawLakeWithNet() {
    val pond = FarmSprites.pond
    val px = max(1f, floor(minOf(size.width / pond.width, size.height / pond.height)))
    val left = floor((size.width - pond.width * px) / 2)
    val top = floor((size.height - pond.height * px) / 2)
    pond.draw(this, left, top, px)
    stand(FarmSprites.net, Offset(left + pond.width * px / 2, top + px * 11), px)
}

/** One product as a pixel icon, as large as fits. */
fun DrawScope.drawProduct(item: Item) {
    drawFitted(FarmSprites.products.getValue(item))
}

/** The stages a new bed goes through in the picture of the purchase: soil, sprout, growing, ripe. */
const val BED_FRAMES = 4

/**
 * One bed on its own, at stage [frame] (0 bare soil, 1 sprout, 2 growing, 3 ripe lettuce with a
 * sparkle): the picture shown before a new bed is bought.
 */
fun DrawScope.drawBedPreview(p: Palette, frame: Int) {
    val c = PixelColors.of(p)
    // Whole pixels, sized so a ripe crop with its sparkle fits above the bed.
    val px = max(1f, floor(minOf(size.height / 32f, size.width / 24f)))
    val tileW = px * 20
    val tileH = tileW / 2
    val grid = IsoGrid(tileW, tileH, Offset(floor(size.width / 2), floor(size.height - tileH - px * 2)))
    drawRoundRect(lerp(c.grass, c.sky, 0.25f), Offset.Zero, size, CornerRadius(px * 4))
    clipRect {
        diamond(grid, 0, 0, c.soil, if (p.strongOutlines) c.outline else c.soilDark)
        drawLine(c.soilDark, grid.toScreen(0.25f, 0.5f), grid.toScreen(0.75f, 0.5f), max(1f, px * 0.6f))
        val foot = grid.toScreen(0.5f, 0.5f) + Offset(0f, px)
        when (frame.mod(BED_FRAMES)) {
            1 -> stand(FarmSprites.sprout.forPalette(p), foot, px)
            2 -> stand(FarmSprites.growing.forPalette(p), foot, px)
            3 -> {
                stand(FarmSprites.growing.forPalette(p), foot, px)
                stand(FarmSprites.products.getValue(Item.LETTUCE).forPalette(p), foot - Offset(0f, px * 5), px)
                stand(FarmSprites.sparkle, foot - Offset(-px * 7, px * 15), px)
            }
            else -> Unit
        }
    }
}
