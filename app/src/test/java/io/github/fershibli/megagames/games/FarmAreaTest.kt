package io.github.fershibli.megagames.games

import androidx.compose.ui.geometry.Offset
import io.github.fershibli.megagames.games.farm.FarmArea
import io.github.fershibli.megagames.games.farm.FarmBuildingArt
import io.github.fershibli.megagames.games.farm.FarmMap
import io.github.fershibli.megagames.games.farm.FarmTarget
import io.github.fershibli.megagames.games.farm.FarmThing
import io.github.fershibli.megagames.games.farm.farmPixel
import io.github.fershibli.megagames.games.farm.standingBounds
import io.github.fershibli.megagames.ui.art.IsoGrid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Backlog item 31: things on the farm that take up more than one tile. */
class FarmAreaTest {

    /** A grid whose tile is exactly 14 squares of 4 pixels wide, so the sums below are exact. */
    private val grid = IsoGrid(56f, 28f, Offset(500f, 100f))
    private val shapes = listOf(1 to 1, 1 to 2, 2 to 1, 2 to 2)

    @Test
    fun areasOfOneAndTwoTilesTakeTheirTilesAndNoOthers() {
        for ((cols, rows) in shapes) {
            val area = FarmArea(3, 4, cols, rows)
            val where = "$cols × $rows"
            assertEquals(where, cols * rows, area.tiles.size)
            assertEquals(where, cols * rows, area.tiles.toSet().size)
            for (c in 0..8) for (r in 0..8) {
                assertEquals("$where at $c,$r", (c to r) in area.tiles, area.contains(c, r))
            }
            // The middle of every tile is on the area, and the point just past its front edges is not.
            for ((c, r) in area.tiles) assertTrue(where, area.contains(c + 0.5f, r + 0.5f))
            assertFalse(where, area.contains(3f + cols, 4.5f))
            assertFalse(where, area.contains(3.5f, 4f + rows))
            // An area overlaps itself and each of its own tiles, and none of the tiles around it.
            assertTrue(where, area.overlaps(area))
            for ((c, r) in area.tiles) assertTrue(where, area.overlaps(FarmArea(c, r)))
            for (c in 2..3 + cols) for (r in 3..4 + rows) {
                if ((c to r) !in area.tiles) assertFalse("$where and $c,$r", area.overlaps(FarmArea(c, r)))
            }
        }
        // A 1 × 1 area is drawn at the depth of a bed or an animal on that cell (col + row + 0.5).
        assertEquals(7.5f, FarmArea(3, 4).depth, 0f)
    }

    @Test
    fun aPictureAsWideAsItsAreaStandsOnTheAreaAndFillsItsDiamond() {
        val px = farmPixel(grid)
        assertEquals(4f, px, 0f)
        for ((cols, rows) in shapes) {
            val area = FarmArea(2, 1, cols, rows)
            val thing = FarmThing("test", area)
            val where = "$cols × $rows"
            // The diamond is (cols + rows) half tiles wide, and the picture is drawn that wide.
            val bounds = area.bounds(grid)
            assertEquals(where, (cols + rows) * grid.tileW / 2, bounds.width, 0.01f)
            assertEquals(where, (cols + rows) * grid.tileH / 2, bounds.height, 0.01f)
            assertEquals(where, area.widthSquares * px, bounds.width, 0.01f)
            // A new thing stands on the middle of its area: its picture is exactly as wide as the diamond, side to side.
            val picture = standingBounds(area.widthSquares, 20, thing.spot(grid), px)
            assertEquals(where, bounds.left, picture.left, 0.01f)
            assertEquals(where, bounds.right, picture.right, 0.01f)
            assertEquals(where, bounds.center.y, picture.bottom, 0.01f)
            // The four corners of the diamond are the area's own corners on the map.
            val corners = area.diamond(grid).map { grid.toMap(it) }
            val expected = listOf(2f to 1f, 2f + cols to 1f, 2f + cols to 1f + rows, 2f to 1f + rows)
            for ((got, want) in corners.zip(expected)) {
                assertEquals(where, want.first, got.first, 0.001f)
                assertEquals(where, want.second, got.second, 0.001f)
            }
        }
    }

    @Test
    fun whatStandsInFrontIsDrawnAfterWhatStandsBehind() {
        // Around a 2 × 2 block: whatever lies wholly in front of it along one side of the map, and not behind it
        // along the other, has a bigger depth, and the other way round.
        val block = FarmArea(4, 4, 2, 2)
        for ((cols, rows) in shapes) for (c in 0..9) for (r in 0..9) {
            val other = FarmArea(c, r, cols, rows)
            if (other.overlaps(block)) continue
            val where = "$other and $block"
            if (other.isBehind(block)) assertTrue(where, other.depth < block.depth)
            if (block.isBehind(other)) assertTrue(where, block.depth < other.depth)
            assertFalse(where, other.isBehind(block) && block.isBehind(other))
        }
        // On the farm: every thing, bed and animal is drawn in that order with every other one it is behind or in front of.
        // The orders' yard is not drawn as one thing: its vehicles are, each on its slot.
        val all = (FarmMap.things - FarmMap.TRUCK).map { it.name to it.area } +
            FarmMap.truckSlots.map { "truck slot $it" to it } +
            FarmMap.plots.map { "bed $it" to FarmArea(it.first, it.second) } +
            FarmMap.pens.map { "animal $it" to FarmArea(it.first, it.second) }
        for ((a, aa) in all) for ((b, ba) in all) {
            if (a != b && aa.isBehind(ba)) assertTrue("$a ${aa.depth} is behind $b ${ba.depth}", aa.depth < ba.depth)
        }
    }

    @Test
    fun theOneRuleKeepsThingsApartAndOffTheBedsTheAnimalsThePaddockAndTheLane() {
        // The farm as it is: nothing to report.
        assertEquals(emptyList<String>(), FarmMap.clashes())
        // Every tile of the beds and animals of the biggest farm, of its paddock and of the lane is reserved.
        for ((c, r) in FarmMap.plots + FarmMap.pens) assertTrue("$c,$r", FarmMap.isReserved(c, r))
        for (c in 0 until FarmMap.COLUMNS) assertTrue("lane $c", FarmMap.isReserved(c, 1))
        assertTrue(FarmMap.isReserved(0, FarmMap.PADDOCK_TOP))
        // The meadow off the map is free, and so is the yard between the lane and the buildings.
        assertFalse(FarmMap.isReserved(-8, 1))
        assertFalse(FarmMap.isReserved(6, 0))
        // Each kind of problem is found.
        val house = FarmMap.HOUSE
        fun clash(thing: FarmThing) = FarmMap.clashes(FarmMap.things + thing)
        assertTrue(clash(FarmThing("over the house", FarmArea(2, 0, 2, 1))).any { "share tiles" in it })
        assertTrue(clash(FarmThing("on a bed", FarmArea(FarmMap.plots[0].first, FarmMap.plots[0].second))).any { "reserved" in it })
        assertTrue(clash(FarmThing("on an animal", FarmArea(FarmMap.pens[0].first, FarmMap.pens[0].second))).any { "reserved" in it })
        assertTrue(clash(FarmThing("on the lane", FarmArea(6, 0, 1, 2))).any { "reserved" in it })
        assertTrue(clash(FarmThing("in the paddock", FarmArea(1, FarmMap.PADDOCK_TOP))).any { "reserved" in it })
        assertTrue(clash(FarmThing("away from its spot", FarmArea(-10, -1, 2, 2), -7f, -0.5f)).any { "off its area" in it })
        assertTrue(FarmMap.clashes(listOf(house, FarmThing("in the meadow", FarmArea(-10, -1, 2, 2)))).isEmpty())
        // isFree says where a new thing may go: next to the mill in the meadow, but not on the house.
        assertTrue(FarmMap.isFree(FarmArea(-10, -1, 2, 2)))
        assertFalse(FarmMap.isFree(FarmArea(0, -1, 2, 2)))
        // The gravel is the whole orders' yard.
        assertEquals(FarmMap.TRUCK.area.tiles, FarmMap.driveway)
    }

    @Test
    fun theBuildingsTheMillAndTheLakeStandOnTheirAreasAndTheirPicturesFitThem() {
        // Issue #111: the house, the barn, the mill, the oven, the mailbox and the orders' yard stand on the middle of
        // their areas (the vehicles on their own slots in the yard); the lake keeps the middle of its first oval.
        val spots = mapOf(
            FarmMap.HOUSE to (1f to -1.5f),
            FarmMap.BARN to (7.5f to -2f),
            FarmMap.TRUCK to (4f to -1f),
            FarmMap.MAILBOX to (2.5f to 0.5f),
            FarmMap.MILL to (-5.5f to -0.5f),
            FarmMap.LAKE to (FarmMap.LAKE_COL to FarmMap.LAKE_ROW),
            FarmMap.OVEN to (-2.5f to 0.5f),
            FarmMap.SHOP to (14f to 3f),
        )
        assertEquals(FarmMap.things.toSet(), spots.keys)
        for ((thing, spot) in spots) {
            assertEquals(thing.name, grid.toScreen(spot.first, spot.second), thing.spot(grid))
            assertTrue(thing.name, thing.area.contains(thing.spotCol, thing.spotRow))
        }
        // An isometric picture stands below the middle of its area by a quarter of the diamond's width: with squares a
        // 14th of a tile wide (as on this grid), its bottom is the diamond's front corner.
        // (A block longer one way than the other has its front corner off the middle, side to side: the picture stays
        // centered on the middle.)
        for (area in listOf(FarmMap.MILL, FarmMap.OVEN, FarmMap.MAILBOX, FarmMap.SHOP).map { it.area } + FarmMap.houseAreas + FarmMap.barnAreas + FarmMap.truckSlots) {
            val front = grid.toScreen((area.col + area.cols).toFloat(), (area.row + area.rows).toFloat())
            assertEquals("$area", grid.toScreen(area.midCol, area.midRow).x, area.isoFoot(grid).x, 0.001f)
            assertEquals("$area", front.y, area.isoFoot(grid).y, 0.001f)
        }
        assertEquals(FarmMap.MAILBOX.isoFoot(grid), FarmMap.mailboxFoot(grid))
        for (k in FarmMap.truckSlots.indices) assertEquals(FarmMap.truckSlots[k].isoFoot(grid), FarmMap.truckFoot(grid, k))
        for (tier in 0..4) {
            assertEquals(FarmMap.houseAreas[tier].isoFoot(grid), FarmMap.houseFoot(grid, tier))
            assertEquals(FarmMap.barnAreas[tier].isoFoot(grid), FarmMap.barnFoot(grid, tier))
        }
        assertEquals(FarmMap.MILL.isoFoot(grid), FarmMap.millFoot(grid))
        assertEquals(FarmMap.OVEN.isoFoot(grid), FarmMap.ovenFoot(grid))
        assertEquals(FarmMap.SHOP.isoFoot(grid), FarmMap.shopFoot(grid))
        // The areas: the house 3 × 3 and then 4 × 3, a tile wider to the left; the barn 3 × 3 and then 3 × 4, a tile
        // longer backward (issue #111); the mill 3 × 3, the orders' yard 2 × 4 with three slots of 1 × 2 on it that do
        // not overlap, the oven and the mailbox one tile, the lake 4 × 3.
        assertEquals(listOf(FarmArea(0, -3, 3, 3)) + List(4) { FarmArea(-1, -3, 4, 3) }, FarmMap.houseAreas)
        assertEquals(listOf(FarmArea(6, -3, 3, 3)) + List(4) { FarmArea(6, -4, 3, 4) }, FarmMap.barnAreas)
        assertEquals(FarmMap.houseAreas.last(), FarmMap.HOUSE.area)
        assertEquals(FarmMap.barnAreas.last(), FarmMap.BARN.area)
        // Each level's block holds the one before, with the same front (on the yard) and right side.
        for (areas in listOf(FarmMap.houseAreas, FarmMap.barnAreas)) for (k in 1 until areas.size) {
            val (before, now) = areas[k - 1] to areas[k]
            assertTrue("$before in $now", before.tiles.all { (c, r) -> now.contains(c, r) })
            assertEquals(before.row + before.rows, now.row + now.rows)
            assertEquals(before.col + before.cols, now.col + now.cols)
        }
        for (tier in 0..4) {
            assertEquals(FarmMap.houseAreas[tier], FarmMap.house(tier).area)
            assertEquals(FarmMap.barnAreas[tier], FarmMap.barn(tier).area)
        }
        assertEquals(FarmArea(3, -3, 2, 4), FarmMap.TRUCK.area)
        assertEquals(FarmArea(2, 0), FarmMap.MAILBOX.area)
        assertEquals(3, FarmMap.truckSlots.size)
        for ((i, slot) in FarmMap.truckSlots.withIndex()) {
            assertEquals(2, slot.tiles.size)
            assertTrue("$slot", slot.tiles.all { (c, r) -> FarmMap.TRUCK.area.contains(c, r) })
            for (other in FarmMap.truckSlots.drop(i + 1)) assertFalse("$slot $other", slot.overlaps(other))
        }
        assertEquals(FarmArea(-7, -2, 3, 3), FarmMap.MILL.area)
        assertEquals(FarmArea(-8, -9, 4, 3), FarmMap.LAKE.area)
        assertEquals(FarmArea(-3, 0), FarmMap.OVEN.area)
        assertEquals(FarmArea(13, 2, 2, 2), FarmMap.SHOP.area)
        // The isometric pictures are exactly as wide as the diamonds of their areas, at every level.
        for (tier in 0..4) {
            assertEquals(FarmMap.houseAreas[tier].widthSquares, FarmBuildingArt.houses[tier].width)
            assertEquals(FarmMap.barnAreas[tier].widthSquares, FarmBuildingArt.barns[tier].width)
        }
        for ((thing, list) in mapOf(
            FarmMap.MILL to FarmBuildingArt.mills.flatten(), FarmMap.OVEN to FarmBuildingArt.ovenBaking + FarmBuildingArt.oven,
            FarmMap.MAILBOX to listOf(FarmBuildingArt.mailbox), FarmMap.SHOP to listOf(FarmBuildingArt.shop),
        )) for (art in list) assertEquals(thing.name, thing.area.widthSquares, art.width)
        for (art in FarmBuildingArt.fleets.flatten()) assertEquals(FarmMap.truckSlots[0].widthSquares, art.width)
        // Every picture, at every level, is no wider than the diamond of its area.
        val widths = mapOf(
            FarmMap.HOUSE to FarmBuildingArt.houses.map { it.width },
            FarmMap.BARN to FarmBuildingArt.barns.map { it.width },
            FarmMap.TRUCK to FarmBuildingArt.fleets.flatten().map { it.width },
            FarmMap.MAILBOX to listOf(FarmBuildingArt.mailbox.width),
            FarmMap.MILL to FarmBuildingArt.mills.flatten().map { it.width },
            FarmMap.LAKE to FarmBuildingArt.lakes.map { look -> maxOf(look.pond.width, look.boat?.let { look.boatX + it.width } ?: 0) },
            FarmMap.OVEN to (FarmBuildingArt.ovenBaking + FarmBuildingArt.oven).map { it.width },
            FarmMap.SHOP to listOf(FarmBuildingArt.shop.width),
        )
        for ((thing, list) in widths) for (w in list) {
            assertTrue("${thing.name}: $w squares on ${thing.area.widthSquares}", w <= thing.area.widthSquares)
        }
        // The lake's area lies under its biggest picture, side to side and top to bottom.
        for (tier in FarmBuildingArt.lakes.indices) {
            val lake = FarmMap.lakeBounds(grid, tier)
            val ground = FarmMap.LAKE.area.bounds(grid)
            assertTrue("$lake on $ground", lake.left >= ground.left && lake.right <= ground.right && lake.top >= ground.top && lake.bottom <= ground.bottom)
        }
    }

    @Test
    fun aTapCountsOnThePictureGrownToTheMinimumAndOnTheGroundOfTheArea() {
        val px = farmPixel(grid)
        for (tier in FarmBuildingArt.barns.indices) {
            val picture = FarmMap.barnBounds(grid, tier)
            val target = FarmTarget.of(grid, FarmMap.barn(tier), picture, 48f)
            assertTrue(target.box.width >= 48f && target.box.height >= 48f)
            assertTrue(picture.center in target)
            // Every tile of the barn's area at that level counts, even below its picture.
            for ((c, r) in FarmMap.barnAreas[tier].tiles) assertTrue("$c,$r", grid.center(c, r) in target)
            // Far away does not, and neither does the lane in front of it.
            assertFalse(Offset(picture.left - px * 40, picture.bottom + px * 40) in target)
            assertFalse(grid.center(4, 2) in target)
            // Two targets for the same scene are equal, so the tap handler is not restarted on every frame.
            assertEquals(target, FarmTarget.of(IsoGrid(grid.tileW, grid.tileH, grid.origin), FarmMap.barn(tier), picture, 48f))
        }
    }

    @Test
    fun theStoreStandsAtTheEndOfTheLaneAndATapOnItsDrawnPartSkipsTheBedNextToIt() {
        // Its own block, past the right edge of the field, touching the end of the lane at a corner.
        assertTrue(FarmMap.isFree(FarmMap.SHOP.area, FarmMap.things - FarmMap.SHOP))
        assertTrue(FarmMap.isLane(FarmMap.COLUMNS - 1, FarmMap.SHOP.area.row - 1))
        assertEquals(FarmMap.COLUMNS, FarmMap.SHOP.area.col)
        // Its tap is its drawn squares, inside its picture: the empty corner at the left is cut off, so the middle of
        // the last bed of the first row, right next to it, is not the store's.
        val px = farmPixel(grid)
        val picture = standingBounds(FarmBuildingArt.shop.width, FarmBuildingArt.shop.height, FarmMap.shopFoot(grid), px)
        val ink = FarmMap.shopBounds(grid)
        assertTrue("$ink in $picture", ink.left > picture.left && ink.right <= picture.right && ink.top >= picture.top && ink.bottom <= picture.bottom)
        val (c, r) = FarmMap.plots[2]
        assertFalse(grid.center(c, r) in ink)
        assertTrue(FarmMap.shopBounds(grid).center in FarmTarget.of(grid, FarmMap.SHOP, ink, 48f))
    }
}
