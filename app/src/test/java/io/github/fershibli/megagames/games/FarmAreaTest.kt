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
        val all = FarmMap.things.map { it.name to it.area } +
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
        // The meadow off the map is free, and so is the strip behind the lane where the buildings stand.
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
        // The truck's gravel is the truck's own tile.
        assertEquals(FarmMap.TRUCK.area.tiles, FarmMap.driveway)
    }

    @Test
    fun theBuildingsTheMillAndTheLakeKeepTheSpotsTheyHadAndTheirPicturesFitTheirAreas() {
        // The spots are the ones from #135 and item 29: the old cell plus half a tile (the truck a little toward the barn).
        val before = mapOf(
            FarmMap.HOUSE to (FarmMap.HOUSE_COL + 0.5f to FarmMap.HOUSE_ROW + 0.5f),
            FarmMap.BARN to (FarmMap.BARN_COL + 0.5f to FarmMap.BARN_ROW + 0.5f),
            FarmMap.TRUCK to (FarmMap.TRUCK_COL + 0.6f to FarmMap.TRUCK_ROW + 0.4f),
            FarmMap.MILL to (FarmMap.MILL_COL + 0.5f to FarmMap.MILL_ROW + 0.5f),
            FarmMap.LAKE to (FarmMap.LAKE_COL to FarmMap.LAKE_ROW),
            // The oven is new (backlog item 32): it stands on the middle of its tile.
            FarmMap.OVEN to (-2.5f to 0.5f),
        )
        assertEquals(FarmMap.things.toSet(), before.keys)
        for ((thing, spot) in before) {
            assertEquals(thing.name, grid.toScreen(spot.first, spot.second), thing.spot(grid))
            assertTrue(thing.name, thing.area.contains(thing.spotCol, thing.spotRow))
        }
        assertEquals(grid.toScreen(1.7f, 0.2f).x, FarmMap.houseFoot(grid).x, 0.001f)
        // The areas: the house, the barn and the mill 2 × 2, the truck one tile, the lake 4 × 3.
        assertEquals(FarmArea(1, -1, 2, 2), FarmMap.HOUSE.area)
        assertEquals(FarmArea(4, -1, 2, 2), FarmMap.BARN.area)
        assertEquals(FarmArea(3, 0), FarmMap.TRUCK.area)
        assertEquals(FarmArea(-6, 0, 2, 2), FarmMap.MILL.area)
        assertEquals(FarmArea(-7, -5, 4, 3), FarmMap.LAKE.area)
        assertEquals(FarmArea(-3, 0), FarmMap.OVEN.area)
        // Every picture, at every level, is no wider than the diamond of its area.
        val widths = mapOf(
            FarmMap.HOUSE to FarmBuildingArt.houses.map { it.width },
            FarmMap.BARN to FarmBuildingArt.barns.map { it.width },
            FarmMap.TRUCK to FarmBuildingArt.trucks.map { it.width },
            FarmMap.MILL to FarmBuildingArt.mills.flatten().map { it.width },
            FarmMap.LAKE to FarmBuildingArt.lakes.map { look -> maxOf(look.pond.width, look.boat?.let { look.boatX + it.width } ?: 0) },
            FarmMap.OVEN to (FarmBuildingArt.ovenBaking + FarmBuildingArt.oven).map { it.width },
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
            val target = FarmTarget.of(grid, FarmMap.BARN, picture, 48f)
            assertTrue(target.box.width >= 48f && target.box.height >= 48f)
            assertTrue(picture.center in target)
            // Every tile of the barn's area counts, even below its picture.
            for ((c, r) in FarmMap.BARN.area.tiles) assertTrue("$c,$r", grid.center(c, r) in target)
            // Far away does not, and neither does the lane in front of it.
            assertFalse(Offset(picture.left - px * 40, picture.bottom + px * 40) in target)
            assertFalse(grid.center(4, 2) in target)
            // Two targets for the same scene are equal, so the tap handler is not restarted on every frame.
            assertEquals(target, FarmTarget.of(IsoGrid(grid.tileW, grid.tileH, grid.origin), FarmMap.BARN, picture, 48f))
        }
    }
}
