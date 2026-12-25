package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.performTouchInput
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY
import io.github.fershibli.megagames.games.farm.FarmClock
import io.github.fershibli.megagames.games.farm.FarmMap
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.LocalFarmClock
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.Plot
import org.robolectric.RuntimeEnvironment
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Moving the zoomed-in farm with one finger, without ever turning a drag into a tap; and scrolling a
 * farm that grew past the screen (backlog item 29), with the button that brings it back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmPanUiTest {
    @get:Rule val rule = createComposeRule()

    private val clock = object : FarmClock {
        override fun now() = 1_800_000_000_000L
    }
    private val sowMenu = "Lettuce · coins: 2 · 2 min"

    private fun show() {
        rule.setContent {
            CompositionLocalProvider(LocalFarmClock provides clock) {
                MegaGamesTheme(Settings()) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("farm-plot-0")).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    /** Pinches open around bed 0, so it stays on the screen while the farm grows. */
    private fun zoomIn(bed: Int = 0) {
        val focus = bedCenterInScene(bed)
        rule.onNodeWithTag("farm-scene").performTouchInput {
            pinch(focus - Offset(20f, 0f), focus - Offset(100f, 0f), focus + Offset(20f, 0f), focus + Offset(100f, 0f))
        }
        rule.waitForIdle()
    }

    private fun sowMenuShown() = rule.onAllNodes(hasContentDescription(sowMenu)).fetchSemanticsNodes().isNotEmpty()

    /** Drags one finger from [from] (scene coordinates) by [by] in small steps. */
    private fun drag(from: Offset, by: Offset) {
        rule.onNodeWithTag("farm-scene").performTouchInput {
            down(from)
            val steps = 8
            repeat(steps) { moveTo(from + by * ((it + 1) / steps.toFloat())) }
            up()
        }
        rule.waitForIdle()
    }

    /** The middle of bed [i] in the scene's own coordinates, where a touch lands on it. */
    private fun bedCenterInScene(i: Int): Offset = bounds("farm-plot-$i").center - bounds("farm-scene").topLeft

    /** Saves a farm with every bed and animal the upgrades allow (eighteen and nine): it is larger than the screen. */
    private fun seedBigFarm() = WorldStore(RuntimeEnvironment.getApplication()).run {
        val now = clock.now()
        val world = FarmWorld(
            coins = 500, stars = 120, version = FarmRules.SAVE_VERSION,
            plots = List(FarmMap.plots.size) { Plot() },
            pens = List(FarmMap.pens.size) { Pen(listOf("chicken", "cow", "sheep")[it % 3], now, adopted = now) },
            upgrades = FarmUpgrades(beds = 3, pens = 3),
        )
        save(FARM_WORLD_KEY, FarmWorld.serializer(), world)
        flush()
    }

    private fun homeButtonShown() = rule.onAllNodes(hasTestTag("zoom-home")).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun aBigFarmScrollsAtItsNormalSizeAndTheButtonBringsItBack() {
        seedBigFarm()
        show()
        // It opens centered: the house, the truck and the barn whole on the screen, no button yet.
        val scene = bounds("farm-scene")
        val house = bounds("farm-house")
        val barn = bounds("farm-barn")
        assertTrue("$house in $scene", house.left >= scene.left && house.top >= scene.top)
        assertTrue("$barn in $scene", barn.right <= scene.right)
        assertFalse(homeButtonShown())
        // A bed in the middle of the field, well inside the screen (the first ones are near its right edge).
        val bed = bounds("farm-plot-9")
        // One finger toward the top right brings the front left of the farm (the last animals) into view.
        drag(Offset(200f, 600f), Offset(120f, -160f))
        val moved = bounds("farm-plot-9")
        assertEquals(120f, moved.left - bed.left, 3f)
        assertEquals(-160f, moved.top - bed.top, 3f)
        assertEquals("the size did not change", bed.width, moved.width, 0.5f)
        assertFalse("a drag is never also a tap", sowMenuShown())
        assertTrue(homeButtonShown())
        rule.onNodeWithTag("zoom-home").assertHasClickAction()
        // At least 48 dp high.
        assertTrue(bounds("zoom-home").height >= 48f * 2 - 0.5f)
        rule.onNodeWithTag("zoom-home").performClick()
        rule.waitForIdle()
        assertEquals(bed, bounds("farm-plot-9"))
        assertEquals(house, bounds("farm-house"))
        assertFalse(homeButtonShown())
        // Centered, it also has more to show on its right: one finger to the left moves it too.
        drag(Offset(400f, 600f), Offset(-80f, 0f))
        assertEquals(-80f, bounds("farm-plot-9").left - bed.left, 3f)
        assertTrue(homeButtonShown())
        rule.onNodeWithTag("zoom-home").performClick()
        rule.waitForIdle()
        assertEquals(bed, bounds("farm-plot-9"))
    }

    /** Drags one finger from the middle of the screen's farm by [step], a few times: far enough to reach where the farm stops. */
    private fun dragFar(step: Offset) {
        repeat(6) {
            rule.onNodeWithTag("zoom-board").performTouchInput {
                down(center)
                repeat(8) { moveTo(center + step * ((it + 1) / 8f)) }
                up()
            }
            rule.waitForIdle()
        }
    }

    /** Saves the farm of the first days with four animals bought in this order: hen, hen, cow, cow. Its paddock grew past the screen. */
    private fun seedFourAnimals() = WorldStore(RuntimeEnvironment.getApplication()).run {
        val now = clock.now()
        val world = FarmWorld(
            coins = 151, stars = 26, version = FarmRules.SAVE_VERSION,
            plots = List(FarmRules.START_PLOTS) { Plot() },
            pens = listOf("chicken", "chicken", "cow", "cow").map { Pen(it, now, adopted = now) },
        )
        save(FARM_WORLD_KEY, FarmWorld.serializer(), world)
        flush()
    }

    @Test
    fun everyTileOfABigFarmCanBeDraggedOutFromUnderTheBackButton() {
        seedBigFarm()
        show()
        everyTileComesOut(FarmMap.plots.size, FarmMap.pens.size)
    }

    @Test
    fun everyTileOfAFarmWithFourAnimalsCanBeDraggedOutFromUnderTheBackButton() {
        seedFourAnimals()
        show()
        everyTileComesOut(FarmRules.START_PLOTS, 4)
    }

    /**
     * The farm may be dragged a little past its edges, so a tile at an edge never stays under the
     * button that brings the farm back (nor at the very edge of the screen), wherever it is.
     */
    private fun everyTileComesOut(plots: Int, pens: Int) {
        val rows = FarmMap.rows(plots, pens)
        val tiles = (0 until FarmMap.COLUMNS).flatMap { c -> (0 until rows).map { r -> c to r } }
        val free = HashSet<Pair<Int, Int>>()
        val (c0, r0) = FarmMap.plots[0]
        val (c1, _) = FarmMap.plots[1]
        // A finger needs room around the tile's middle: off the button and away from the screen's edges.
        val finger = 24f
        fun look() {
            val view = bounds("zoom-board").deflate(finger)
            val button = if (homeButtonShown()) bounds("zoom-home").inflate(finger) else null
            // Where the tiles are now, from the middles of the first two beds (two columns apart on the same row).
            // Their bounds on the screen are cut where the farm goes off it, so the middles come from where
            // the nodes are and their whole size.
            fun middle(tag: String): Offset {
                val node = rule.onNodeWithTag(tag).fetchSemanticsNode()
                return node.positionInRoot + Offset(node.size.width / 2f, node.size.height / 2f)
            }
            val a = middle("farm-plot-0")
            val b = middle("farm-plot-1")
            val tileW = (b.x - a.x) * 2 / (c1 - c0)
            val tileH = (b.y - a.y) * 2 / (c1 - c0)
            for ((c, r) in tiles) {
                val dc = c - c0
                val dr = r - r0
                val at = a + Offset((dc - dr) * tileW / 2, (dc + dr) * tileH / 2)
                if (view.contains(at) && button?.contains(at) != true) free += c to r
            }
        }
        look()
        for (step in listOf(Offset(-300f, -300f), Offset(300f, -300f), Offset(-300f, 300f), Offset(300f, 300f))) {
            dragFar(step)
            assertTrue(homeButtonShown())
            look()
        }
        assertEquals("tiles that never come out from under the button: ${tiles - free}", tiles.toSet(), free)
    }

    @Test
    fun theFarmNeverZoomsOutPastHowItOpens() {
        seedBigFarm()
        show()
        val normal = bounds("farm-plot-9")
        val focus = bedCenterInScene(9)
        // Pinching closed at the start does nothing.
        rule.onNodeWithTag("farm-scene").performTouchInput {
            pinch(focus - Offset(150f, 0f), focus - Offset(20f, 0f), focus + Offset(150f, 0f), focus + Offset(20f, 0f))
        }
        rule.waitForIdle()
        assertEquals(normal.width, bounds("farm-plot-9").width, 0.5f)
        assertFalse(homeButtonShown())
        // Zoomed in and then pinched closed a lot, it stops at the size it opened with.
        zoomIn(9)
        assertTrue(bounds("farm-plot-9").width > normal.width * 1.5f)
        val again = bedCenterInScene(9)
        repeat(3) {
            rule.onNodeWithTag("farm-scene").performTouchInput {
                pinch(again - Offset(200f, 0f), again - Offset(10f, 0f), again + Offset(200f, 0f), again + Offset(10f, 0f))
            }
            rule.waitForIdle()
        }
        assertEquals(normal.width, bounds("farm-plot-9").width, 0.5f)
    }

    @Test
    fun aSmallFarmFitsTheScreenAndShowsNoButton() {
        show()
        val scene = bounds("farm-scene")
        for (tag in listOf("farm-house", "farm-barn", "farm-orders-truck", "farm-plot-0", "farm-plot-5")) {
            val b = bounds(tag)
            assertTrue("$tag $b in $scene", b.left >= scene.left && b.right <= scene.right && b.top >= scene.top && b.bottom <= scene.bottom)
        }
        drag(Offset(300f, 500f), Offset(120f, -160f))
        assertFalse(homeButtonShown())
    }

    @Test
    fun zoomedInOneFingerMovesTheMap() {
        show()
        zoomIn()
        val before = bounds("farm-plot-0")
        assertTrue("zoomed in", before.width > 150f)
        drag(Offset(300f, 300f), Offset(-60f, -40f))
        val after = bounds("farm-plot-0")
        assertEquals(-60f, after.left - before.left, 3f)
        assertEquals(-40f, after.top - before.top, 3f)
        assertFalse("a drag is never also a tap", sowMenuShown())
    }

    @Test
    fun aDragThatStartsOnABedMovesTheMapAndDoesNotTapIt() {
        show()
        zoomIn()
        val before = bounds("farm-plot-0")
        drag(bedCenterInScene(0), Offset(-60f, -60f))
        val after = bounds("farm-plot-0")
        assertTrue("moved", after != before)
        assertFalse(sowMenuShown())
    }

    @Test
    fun aTapStillReachesABedAfterMovingTheMap() {
        show()
        zoomIn()
        drag(Offset(300f, 300f), Offset(-40f, -30f))
        val moved = bounds("farm-plot-0")
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.waitForIdle()
        assertTrue(sowMenuShown())
        assertEquals("a tap moves nothing", moved, bounds("farm-plot-0"))
    }

    @Test
    fun aTouchThatMovesLessThanTheSlopStaysATap() {
        show()
        zoomIn()
        val start = bedCenterInScene(0)
        val before = bounds("farm-plot-0")
        rule.onNodeWithTag("farm-scene").performTouchInput {
            down(start)
            moveTo(start + Offset(2f, 2f))
            up()
        }
        rule.waitForIdle()
        assertTrue(sowMenuShown())
        assertEquals(before, bounds("farm-plot-0"))
    }

    @Test
    fun atNormalSizeADragMovesNothingAndTapsNothing() {
        show()
        val before = bounds("farm-plot-0")
        drag(bedCenterInScene(0), Offset(-60f, -40f))
        assertEquals(before, bounds("farm-plot-0"))
        assertFalse(sowMenuShown())
    }

    @Test
    fun pinchStillZoomsAndTheResetButtonBringsTheFarmBack() {
        show()
        val normal = bounds("farm-plot-0")
        zoomIn()
        assertTrue(bounds("farm-plot-0").width > normal.width * 1.5f)
        rule.onNodeWithContentDescription("Reset zoom").performClick()
        rule.waitForIdle()
        assertEquals(normal.width, bounds("farm-plot-0").width, 0.5f)
    }

    /** Pinches open around the building [tag], so it stays on the screen while the farm grows. */
    private fun zoomAround(tag: String) {
        val focus = bounds(tag).center - bounds("farm-scene").topLeft
        rule.onNodeWithTag("farm-scene").performTouchInput {
            pinch(focus - Offset(20f, 0f), focus - Offset(100f, 0f), focus + Offset(20f, 0f), focus + Offset(100f, 0f))
        }
        rule.waitForIdle()
    }

    private fun buildingTab() = rule.onAllNodes(hasTestTag("farm-achievements") or hasTestTag("farm-order-0")).fetchSemanticsNodes().isNotEmpty()

    private fun dragFromBuilding(tag: String) {
        show()
        zoomAround(tag)
        val before = bounds(tag)
        drag(bounds(tag).center - bounds("farm-scene").topLeft, Offset(-30f, 20f))
        assertTrue("$tag moved", bounds(tag) != before)
        assertFalse("$tag: a drag is never also a tap", buildingTab())
        rule.onNodeWithTag("farm-scene").assertExists()
    }

    @Test
    fun aDragThatStartsOnTheHouseMovesTheMapAndDoesNotOpenATab() = dragFromBuilding("farm-house")

    @Test
    fun aDragThatStartsOnTheBarnMovesTheMapAndDoesNotOpenATab() = dragFromBuilding("farm-barn")

    @Test
    fun aDragThatStartsOnTheTruckMovesTheMapAndDoesNotOpenATab() = dragFromBuilding("farm-orders-truck")

    @Test
    fun aTapOnABuildingStillWorksAfterZoomingAndMovingTheMap() {
        show()
        zoomAround("farm-house")
        drag(Offset(300f, 300f), Offset(-20f, 10f))
        rule.onNodeWithTag("farm-house").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-achievements").assertExists()
    }
}
