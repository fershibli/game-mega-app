package io.github.fershibli.megagames.games

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import io.github.fershibli.megagames.games.farm.FarmBuildingArt
import io.github.fershibli.megagames.games.farm.FarmLook
import io.github.fershibli.megagames.games.farm.FarmMap
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmSprites
import io.github.fershibli.megagames.games.farm.FarmUpgradeValues
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.UpgradeTrack
import io.github.fershibli.megagames.games.farm.farmPixel
import io.github.fershibli.megagames.games.farm.standingBounds
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.IsoGrid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.floor

/**
 * The look of the buildings (backlog item 27): which picture each one shows for the levels of the
 * upgrades, and that every picture of every level stands where the first one stood without
 * touching more than the first one touched.
 */
class FarmLookTest {
    private val top = FarmUpgradeValues.TIERS

    /** A farm that bought [steps] steps of each upgrade (what is not named is at its start). */
    private fun world(vararg steps: Pair<UpgradeTrack, Int>): FarmWorld {
        val ups = steps.fold(FarmUpgrades()) { u, (track, n) -> track.steps.take(n).fold(u) { acc, s -> acc.with(s) } }
        return FarmWorld(upgrades = ups)
    }

    /** A farm with every upgrade of [track]s done up to the look level [tier] (the lowest number of steps that gets there). */
    private fun at(tier: Int, vararg tracks: UpgradeTrack): FarmWorld =
        world(*tracks.map { t -> t to (0..t.steps.size).first { it * top / t.steps.size >= tier } }.toTypedArray())

    @Test
    fun theLookOfEachBuildingIsAFunctionOfTheLevelsOfItsUpgrades() {
        // A new farm looks like the old one.
        val fresh = FarmRules.newFarm()
        listOf(FarmLook.mill(fresh), FarmLook.barn(fresh), FarmLook.house(fresh), FarmLook.truck(fresh), FarmLook.lake(fresh)).forEach { assertEquals(0, it) }
        // The mill and the lake follow their own upgrade (step by step, so every level they have shows up); the net does not touch the lake.
        for (track in listOf(UpgradeTrack.MILL, UpgradeTrack.LAKE)) {
            val seen = (0..track.steps.size).map { n ->
                val w = world(track to n)
                val tier = FarmRules.tier(w, track)
                assertEquals(tier, if (track == UpgradeTrack.MILL) FarmLook.mill(w) else FarmLook.lake(w))
                tier
            }
            assertEquals((0..top).toList(), seen.distinct())
            assertEquals(seen.sorted(), seen)
        }
        for (t in 0..top) {
            assertEquals(0, FarmLook.lake(at(t, UpgradeTrack.NET)))
            assertEquals(0, FarmLook.mill(at(t, UpgradeTrack.LAKE, UpgradeTrack.SOIL)))
        }
        // The barn follows the soil and the field, the house the pasture and the paddock: either one moves them, both finish them.
        for ((barn, house) in listOf(UpgradeTrack.SOIL to UpgradeTrack.PASTURE, UpgradeTrack.BEDS to UpgradeTrack.PENS)) {
            for (n in 1..barn.steps.size) {
                assertTrue(FarmLook.barn(world(barn to n)) in 1..FarmRules.tier(world(barn to n), barn))
                assertEquals(0, FarmLook.house(world(barn to n)))
            }
            for (n in 1..house.steps.size) {
                assertTrue(FarmLook.house(world(house to n)) in 1..FarmRules.tier(world(house to n), house))
                assertEquals(0, FarmLook.barn(world(house to n)))
            }
        }
        val soilAndBeds = at(top, UpgradeTrack.SOIL, UpgradeTrack.BEDS)
        val pastureAndPens = at(top, UpgradeTrack.PASTURE, UpgradeTrack.PENS)
        assertEquals(top, FarmLook.barn(soilAndBeds))
        assertEquals(top, FarmLook.house(pastureAndPens))
        assertEquals(top / 2, FarmLook.barn(at(top, UpgradeTrack.SOIL)))
        assertEquals(top / 2, FarmLook.house(at(top, UpgradeTrack.PENS)))
        // The first purchase already shows.
        assertEquals(1, FarmLook.barn(world(UpgradeTrack.SOIL to 1)))
        assertEquals(1, FarmLook.house(world(UpgradeTrack.PASTURE to 1)))
        // The truck needs every upgrade at the same level: it is the lowest of them all.
        val allButNet = UpgradeTrack.entries.filter { it != UpgradeTrack.NET }.toTypedArray()
        assertEquals(0, FarmLook.truck(at(top, *allButNet)))
        for (t in 0..top) {
            val all = at(t, *UpgradeTrack.entries.toTypedArray())
            assertEquals(t, FarmLook.truck(all))
            assertEquals(FarmRules.farmTier(all), FarmLook.truck(all))
        }
        val everything = at(top, *UpgradeTrack.entries.toTypedArray())
        listOf(FarmLook.mill(everything), FarmLook.barn(everything), FarmLook.house(everything), FarmLook.truck(everything), FarmLook.lake(everything)).forEach { assertEquals(top, it) }
        // A level out of range never breaks the lookup.
        assertEquals(top, FarmLook.clamp(99))
        assertEquals(0, FarmLook.clamp(-3))
    }

    /** What a picture is made of, to tell two pictures apart. */
    private fun content(art: PixelArt): List<List<Any>> {
        val out = ArrayList<List<Any>>()
        art.forEachRun { x, y, len, color -> out += listOf(x, y, len, color) }
        return out
    }

    @Test
    fun everyBuildingHasFivePicturesThatDifferAtEveryLevelAndKeepTheirWidth() {
        assertEquals(FarmLook.PICTURES, top + 1)
        val sets = mapOf(
            "house" to FarmBuildingArt.houses, "barn" to FarmBuildingArt.barns,
            "mill" to FarmBuildingArt.mills.map { it[0] }, "lake" to FarmBuildingArt.lakes.map { l -> l.pond },
        )
        for ((name, arts) in sets) {
            assertEquals(name, FarmLook.PICTURES, arts.size)
            // Each level looks different from the one before (the lake's first two levels differ by the pier, which is not the pond).
            if (name != "lake") for (i in 1 until arts.size) assertNotEquals("$name $i", content(arts[i - 1]), content(arts[i]))
        }
        // Never smaller: the mill keeps its width, the house and the barn take a bigger block from level 1 (issue #111),
        // and no level is shorter than the one before.
        assertEquals(1, FarmBuildingArt.mills.map { it[0].width }.toSet().size)
        for (arts in listOf(FarmBuildingArt.houses, FarmBuildingArt.barns, FarmBuildingArt.mills.map { it[0] })) {
            assertTrue(arts.zipWithNext().all { (a, b) -> b.width >= a.width && b.height >= a.height })
        }
        assertTrue(FarmBuildingArt.houses[1].width > FarmBuildingArt.houses[0].width)
        assertTrue(FarmBuildingArt.barns[1].width > FarmBuildingArt.barns[0].width)
        // Isometric pictures as wide as the diamonds of their blocks at every level (issue #111).
        for (t in 0..top) {
            assertEquals(FarmMap.houseAreas[t].widthSquares, FarmBuildingArt.houses[t].width)
            assertEquals(FarmMap.barnAreas[t].widthSquares, FarmBuildingArt.barns[t].width)
        }
        // The orders' vehicles (issue #111): one, one, one, two, then three, each as wide as its 1 × 2 slot and all of
        // the same size; the kind changes at every level up to the road trucks, which then grow in number.
        val fleets = FarmBuildingArt.fleets
        assertEquals(listOf(1, 1, 1, 2, 3), fleets.map { it.size })
        assertEquals(setOf(FarmMap.truckSlots[0].widthSquares), fleets.flatten().map { it.width }.toSet())
        assertEquals(1, fleets.flatten().map { it.height }.toSet().size)
        for (i in 1 until 4) assertNotEquals("truck $i", content(fleets[i - 1][0]), content(fleets[i][0]))
        assertEquals(3, fleets[4].map { content(it) }.toSet().size)
        assertEquals(fleets.map { it[0] }, FarmBuildingArt.trucks)
        // The lake (issue #111): the oval, the same with a pier, then bigger at every level: a bigger oval, the
        // geometric pool and the biggest pool.
        val lakes = FarmBuildingArt.lakes
        assertEquals(FarmSprites.pond, lakes[0].pond)
        assertEquals(lakes[0].pond, lakes[1].pond)
        for (i in 2 until lakes.size) {
            assertTrue("lake $i", lakes[i].pond.width > lakes[i - 1].pond.width && lakes[i].pond.height > lakes[i - 1].pond.height)
        }
        assertEquals(listOf(FarmSprites.pondGrown, FarmSprites.pool, FarmSprites.poolBig), lakes.drop(2).map { it.pond })
        // The pier, the boat and the net stand on the water (or the bank) of their own level's picture.
        for ((i, look) in lakes.withIndex()) {
            look.pier?.let { assertTrue("pier $i", look.pierX + it.width <= look.pond.width && look.pierY + it.height <= look.pond.height) }
            look.boat?.let { assertTrue("boat $i", look.boatX + it.width <= look.pond.width && look.boatY + it.height + 1 <= look.pond.height) }
            assertTrue("net $i", look.netX in 0 until look.pond.width && look.netY in 0 until look.pond.height)
        }
        // The pier comes first, the boat last.
        assertEquals(listOf(false, true, true, true, true), lakes.map { it.pier != null })
        assertEquals(listOf(false, false, false, false, true), lakes.map { it.boat != null })
        // The mill turns its sails at every level, in pictures of the same size.
        for (frames in FarmBuildingArt.mills) {
            assertTrue(frames.size >= 2)
            assertEquals(1, frames.map { it.width to it.height }.toSet().size)
            assertTrue(frames.map { content(it) }.toSet().size >= 2)
        }
        // The first pictures are the ones the farm always had.
        assertEquals(FarmSprites.house, FarmBuildingArt.houses[0])
        assertEquals(FarmSprites.barn, FarmBuildingArt.barns[0])
        assertEquals(FarmSprites.mill, FarmBuildingArt.mills[0])
    }

    // Positions.

    /** Every opaque square of [art] standing at [foot] as the scene draws it, as rectangles. */
    private fun squares(art: PixelArt, foot: Offset, px: Float, dy: Float = 0f): List<Rect> {
        val left = floor(foot.x - art.width * px / 2)
        val top = floor(foot.y - art.height * px)
        return squaresAt(art, left, top + dy, px)
    }

    private fun squaresAt(art: PixelArt, left: Float, top: Float, px: Float): List<Rect> {
        val out = ArrayList<Rect>()
        art.forEachRun { x, y, len, _ -> out += Rect(left + x * px, top + y * px, left + (x + len) * px, top + (y + 1) * px) }
        return out
    }

    private fun List<Rect>.touches(other: List<Rect>) = any { a -> other.any { b -> a.overlaps(b) } }
    private fun List<Rect>.count(other: List<Rect>) = count { a -> other.any { b -> a.overlaps(b) } }

    /** A thing on the scene, for the overlap checks: its squares and how near the front it is drawn. */
    private class Piece(val name: String, val depth: Float, val squares: List<Rect>)

    private val sizes = listOf(800f to 1200f, 400f to 700f)
    private val farms = listOf(
        FarmRules.START_PLOTS to 0,
        FarmRules.START_PLOTS to 3,
        FarmRules.MAX_PLOTS to FarmRules.MAX_PENS,
        FarmMap.plots.size to FarmMap.pens.size,
    )

    /** The scene of a farm of [plots] beds and [pens] animals on a viewport of [w] × [h]. */
    private fun board(w: Float, h: Float, plots: Int, pens: Int) = FarmMap.board(w, h, plots, pens)

    /** The levels to try: all five equal, each building alone at its top level, and a mix. */
    private val combos: List<List<Int>> = (0..top).map { t -> List(5) { t } } +
        (0 until 5).map { k -> List(5) { if (it == k) top else 0 } } +
        listOf(listOf(1, 2, 3, 4, 0), listOf(4, 3, 2, 1, 0), listOf(2, 4, 1, 3, 4), listOf(3, 1, 4, 2, 1))

    private fun buildings(grid: IsoGrid, px: Float, levels: List<Int>): List<Piece> {
        val (house, barn, truck, mill, lake) = levels
        val out = ArrayList<Piece>()
        out += Piece("house", FarmMap.house(house).depth, squares(FarmBuildingArt.houses[house], FarmMap.houseFoot(grid, house), px))
        out += Piece("barn", FarmMap.barn(barn).depth, squares(FarmBuildingArt.barns[barn], FarmMap.barnFoot(grid, barn), px))
        // The vehicles of the level, each on its slot, and the mailbox: one piece, the orders.
        out += Piece(
            "truck", FarmMap.TRUCK.depth,
            FarmMap.fleet(truck).flatMap { (art, slot) -> squares(art, slot.isoFoot(grid), px) } +
                squares(FarmBuildingArt.mailbox, FarmMap.mailboxFoot(grid), px),
        )
        // The sails turn: every turn counts.
        out += Piece("mill", FarmMap.MILL.depth, FarmBuildingArt.mills[mill].flatMap { squares(it, FarmMap.millFoot(grid), px) })
        val look = FarmBuildingArt.lakes[lake]
        val bounds = FarmMap.lakeBounds(grid, lake)
        val left = bounds.left
        val topLeft = bounds.top
        val water = squaresAt(look.pond, left, topLeft, px) +
            (look.pier?.let { squaresAt(it, left + px * look.pierX, topLeft + px * look.pierY, px) } ?: emptyList()) +
            // The boat rocks by one square.
            (look.boat?.let { squaresAt(it, left + px * look.boatX, topLeft + px * look.boatY, px) + squaresAt(it, left + px * look.boatX, topLeft + px * look.boatY + px, px) } ?: emptyList())
        out += Piece("lake", FarmMap.LAKE.depth, water)
        // The wood-fired oven (backlog item 32) has one look, cold or with its fire.
        out += Piece("oven", FarmMap.OVEN.depth, (FarmBuildingArt.ovenBaking + FarmBuildingArt.oven).flatMap { squares(it, FarmMap.ovenFoot(grid), px) })
        // The farm supply store has one look.
        out += Piece("shop", FarmMap.SHOP.depth, squares(FarmBuildingArt.shop, FarmMap.shopFoot(grid), px))
        return out
    }

    private fun scenery(grid: IsoGrid, px: Float, plots: Int, pens: Int): List<Piece> {
        val out = ArrayList<Piece>()
        for ((i, cell) in FarmMap.plots.take(plots).withIndex()) {
            val f = grid.center(cell.first, cell.second)
            // The tallest ripe crop with its sparkle, and the drop.
            out += Piece("bed$i", cell.first + cell.second + 0.5f, listOf(Rect(f.x - px * 6, f.y - px * 20, f.x + px * 10, f.y + px * 5)))
        }
        for ((i, cell) in FarmMap.pens.take(pens).withIndex()) {
            val f = grid.center(cell.first, cell.second)
            // The animal with its bubble and the dots of what is waiting.
            out += Piece("pen$i", cell.first + cell.second + 0.5f, listOf(Rect(f.x - px * 8, f.y - px * 34, f.x + px * 8, f.y + px * 3)))
        }
        for ((c, r) in FarmMap.trees) {
            out += Piece("tree$c,$r", c + r + 0.1f, squares(FarmSprites.tree, grid.toScreen(c + 0.5f, r + 0.5f), px))
        }
        for ((c, r) in FarmMap.bushes) {
            out += Piece("bush$c,$r", c + r + 0.1f, squares(FarmSprites.bush, grid.toScreen(c + 0.5f, r + 0.5f), px))
        }
        return out
    }

    @Test
    fun everyLevelKeepsItsFrontAndGrowsUpwardOrToOneSide() {
        for ((vw, vh) in sizes) for ((plots, pens) in farms) {
            val scene = board(vw, vh, plots, pens)
            val grid = scene.grid
            val w = scene.width
            val h = scene.height
            val px = farmPixel(grid)
            for (t in 1..top) {
                val where = "level $t at ${vw}x$vh, $plots beds, $pens animals"
                // The mill keeps its foot (bottom middle), its left and its right, and only grows upward. The house
                // and the barn keep their bottom (the front corner of their blocks, on the yard) and grow upward and
                // to one side (issue #111): the house to the left, keeping its right side by the orders' yard, and
                // the barn backward, which on the screen is to the right, keeping its left side clear of the
                // vehicles. A side or a bottom kept moves by a few pixels at most, since a square is a little
                // narrower than a 14th of a tile and the picture stands below the middle of its block.
                val house0 = FarmMap.houseBounds(grid, 0)
                val house = FarmMap.houseBounds(grid, t)
                assertTrue("house $where", house.left < house0.left && abs(house.right - house0.right) < 4f)
                val barn0 = FarmMap.barnBounds(grid, 0)
                val barn = FarmMap.barnBounds(grid, t)
                assertTrue("barn $where", barn.right > barn0.right && abs(barn.left - barn0.left) < 4f)
                val mill0 = FarmMap.millBounds(grid, 0)
                val mill = FarmMap.millBounds(grid, t)
                assertEquals("mill $where", mill0.left, mill.left, 0.01f)
                assertEquals("mill $where", mill0.right, mill.right, 0.01f)
                assertEquals("mill $where", mill0.bottom, mill.bottom, 0.01f)
                for ((name, was, now) in listOf(Triple("house", house0, house), Triple("barn", barn0, barn), Triple("mill", mill0, mill))) {
                    assertEquals("$name $where", was.bottom, now.bottom, 4f)
                    assertTrue("$name $where", now.top <= was.top + 0.01f)
                    assertTrue("$name $where $now", now.left >= 0f && now.top >= 0f && now.right <= w && now.bottom <= h)
                }
                // The lake stays centered on the middle of the first oval and grows all around it (issue #111),
                // inside the screen.
                val lake0 = FarmMap.lakeBounds(grid, 0)
                val lake = FarmMap.lakeBounds(grid, t)
                assertEquals("lake $where", lake0.center.x, lake.center.x, px)
                assertEquals("lake $where", lake0.center.y, lake.center.y, px)
                assertTrue("lake $where", lake.left <= lake0.left && lake.top <= lake0.top && lake.right >= lake0.right && lake.bottom >= lake0.bottom)
                assertTrue("lake $where $lake", lake.left >= 0f && lake.top >= 0f && lake.right <= w && lake.bottom <= h)
                // Every vehicle stays on its own slot, side to side, and stands on it.
                for ((k, pair) in FarmMap.fleet(t).withIndex()) {
                    val (art, slot) = pair
                    val ground = slot.bounds(grid)
                    val picture = standingBounds(art.width, art.height, slot.isoFoot(grid), px)
                    assertTrue("truck $k $where $picture on $ground", picture.left >= ground.left - 1f && picture.right <= ground.right + 1f)
                    assertTrue("truck $k $where", picture.bottom <= ground.bottom + px)
                    assertTrue("truck $k $where", picture.left >= 0f && picture.top >= 0f && picture.right <= w && picture.bottom <= h)
                }
                // Room above the mill for the bubble of what it ground (it floats above the sails).
                assertTrue("mill bubble $where", FarmMap.millBounds(grid, t).top - px * 18 >= 0f)
                // The lake lies off the map, behind its back edges, square by square, at every level.
                val water = buildings(grid, px, listOf(0, 0, 0, 0, t)).first { it.name == "lake" }
                for (s in water.squares) for (corner in listOf(s.topLeft, s.topRight, s.bottomLeft, s.bottomRight)) {
                    val (c, r) = grid.toMap(corner)
                    assertTrue("lake $where: $s is at $c, $r", c < 0f || r < 0f)
                }
            }
        }
    }

    @Test
    fun noLevelOverlapsAnythingMoreThanTheFirstLevelDid() {
        var sawTouch = false
        for ((w, h) in sizes) for ((plots, pens) in farms) {
            val grid = board(w, h, plots, pens).grid
            val px = farmPixel(grid)
            val around = scenery(grid, px, plots, pens)
            val firstPieces = buildings(grid, px, List(5) { 0 })
            // The check can see things touch (a ripe crop over the bed behind it).
            if (around.indices.any { i -> (i + 1 until around.size).any { j -> around[i].squares.touches(around[j].squares) } }) sawTouch = true
            for (levels in combos) {
                val pieces = buildings(grid, px, levels)
                val where = "levels $levels at ${w}x$h, $plots beds, $pens animals"
                // Buildings, the mill and the lake never touch each other more than at the first level. The truck stands in the
                // yard in front of the house and the barn, so its taller levels may cover more of them, drawn in front.
                val row = setOf("house", "truck", "barn")
                for (i in pieces.indices) for (j in i + 1 until pieces.size) {
                    if (pieces[i].name in row && pieces[j].name in row && "truck" in setOf(pieces[i].name, pieces[j].name)) continue
                    val was = firstPieces[i].squares.count(firstPieces[j].squares)
                    val now = pieces[i].squares.count(pieces[j].squares)
                    assertTrue("${pieces[i].name} and ${pieces[j].name}: $now squares touch, $was at the first level; $where", now <= was)
                }
                // Beds with ripe crops and sparkles, animals with bubbles, trees and bushes: no more than before for what stands in
                // front of the building (a tree behind the house is simply hidden a little more, like any tree behind a bigger house).
                for (k in pieces.indices) for (thing in around) {
                    val was = firstPieces[k].squares.count(thing.squares)
                    val now = pieces[k].squares.count(thing.squares)
                    val behind = thing.depth < pieces[k].depth && (thing.name.startsWith("tree") || thing.name.startsWith("bush"))
                    if (!behind) assertTrue("${pieces[k].name} over ${thing.name}: $now squares touch, $was at the first level; $where", now <= was)
                }
            }
        }
        assertTrue("the overlap check never saw two things touch", sawTouch)
    }

    @Test
    fun atEveryLevelAndFarmSizeNothingStandsOverAnythingElse() {
        // Backlog item 29: the lake behind the house and the mill, the field and the paddock side by side. No building,
        // the mill or the lake touches a bed with its ripe crop, an animal with its bubbles, a tree, a bush or each
        // other (only the truck, parked in the yard in front of the house and the barn, may stand over them).
        val row = setOf("house", "truck", "barn")
        for ((w, h) in sizes) for ((plots, pens) in farms) {
            val grid = board(w, h, plots, pens).grid
            val px = farmPixel(grid)
            val around = scenery(grid, px, plots, pens)
            for (levels in combos) {
                val pieces = buildings(grid, px, levels)
                val where = "levels $levels at ${w}x$h, $plots beds, $pens animals"
                for (piece in pieces) for (thing in around) {
                    assertFalse("${piece.name} over ${thing.name}; $where", piece.squares.touches(thing.squares))
                }
                for (i in pieces.indices) for (j in i + 1 until pieces.size) {
                    if (pieces[i].name in row && pieces[j].name in row && "truck" in setOf(pieces[i].name, pieces[j].name)) continue
                    assertFalse("${pieces[i].name} and ${pieces[j].name}; $where", pieces[i].squares.touches(pieces[j].squares))
                }
            }
        }
    }

    @Test
    fun aBuildingGrownToItsTouchTargetStillContainsItsPictureAndMeetsTheMinimum() {
        for ((w, h) in sizes) for ((plots, pens) in farms) {
            val grid = board(w, h, plots, pens).grid
            for (t in 0..top) for (picture in listOf(
                FarmMap.houseBounds(grid, t), FarmMap.barnBounds(grid, t), FarmMap.truckBounds(grid, t),
                FarmMap.millBounds(grid, t), FarmMap.lakeBounds(grid, t), FarmMap.ovenBounds(grid), FarmMap.mailboxBounds(grid),
            )) {
                val target = FarmMap.touchTarget(picture, 48f)
                assertTrue(target.width >= 48f && target.height >= 48f)
                assertTrue(target.left <= picture.left && target.right >= picture.right && target.top <= picture.top && target.bottom >= picture.bottom)
                assertEquals(picture.center.x, target.center.x, 0.01f)
                assertEquals(picture.center.y, target.center.y, 0.01f)
                assertFalse(picture.isEmpty)
            }
        }
    }
}
