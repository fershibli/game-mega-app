package io.github.fershibli.megagames

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY
import io.github.fershibli.megagames.games.farm.FarmClock
import io.github.fershibli.megagames.games.farm.FarmMap
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Lake
import io.github.fershibli.megagames.games.farm.LocalFarmClock
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.MillJob
import io.github.fershibli.megagames.games.farm.Order
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.Plot
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Getting around the farm with less on the screen: the orders, the barn and the awards open as a
 * window over the scene from their buildings (each with a labelled pin), "Buy" holds what is bought
 * once in a while, and Back closes a window or brings a moved scene home before anything else.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmNavigationUiTest {
    @get:Rule val rule = createComposeRule()

    private val minute = 60_000L
    private val clock = object : FarmClock {
        override fun now() = 1_800_000_000_000L
    }
    private lateinit var back: OnBackPressedDispatcher

    private fun show(settings: Settings = Settings()) {
        rule.setContent {
            back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            CompositionLocalProvider(LocalFarmClock provides clock) {
                MegaGamesTheme(settings) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("farm-plot-0")).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun seed(world: FarmWorld) = WorldStore(RuntimeEnvironment.getApplication()).run {
        save(FARM_WORLD_KEY, FarmWorld.serializer(), world.copy(version = FarmRules.SAVE_VERSION))
        flush()
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun shown(tag: String) = rule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun pressBack() {
        rule.runOnUiThread { back.onBackPressed() }
        rule.waitForIdle()
    }

    /** A farm with the mill (one sack ready), the lake (fish in the net) and an order the barn already covers. */
    private fun builtFarm() = FarmWorld(
        coins = 50, stars = 60, barn = mapOf("egg" to 3),
        mill = Mill(listOf(MillJob("cornmeal", clock.now() - 120 * minute))),
        lake = Lake(FarmRules.BAITS, clock.now(), net = clock.now() - 45 * minute),
        orders = listOf(Order(mapOf("egg" to 2), 40), Order(mapOf("milk" to 9), 999), Order(mapOf("wool" to 9), 999)),
    )

    @Test
    fun theTopIsOnlyThePurseAndTheBarIsOneRowWithoutBuy() {
        show()
        rule.onNodeWithTag("farm-status").assertExists()
        assertFalse("no tabs any more", shown("farm-tab-orders"))
        // The purse floats over the top of the scene instead of taking a row of its own.
        val scene = bounds("farm-scene")
        val purse = bounds("farm-status")
        assertTrue("$purse over $scene", purse.top >= scene.top && purse.bottom < scene.top + scene.height / 4)
        // Collect all and water all share one row; buying is done at the store, on the scene.
        val collect = bounds("farm-collect-all")
        val water = bounds("farm-water-all")
        val store = bounds("farm-shop")
        assertEquals(collect.top, water.top, 1f)
        assertTrue("$store on $scene", scene.contains(store.center) && store.bottom < collect.top)
        assertFalse(shown("farm-buy-plot"))
        assertFalse(shown("farm-buy-animal"))
    }

    @Test
    fun buyHoldsTheNewBedTheAnimalsAndTheBuildListAndClosesWithBack() {
        seed(FarmWorld(coins = 200, stars = 10, plots = listOf(Plot("lettuce", clock.now()), Plot())))
        show()
        rule.onNodeWithTag("farm-shop").assertContentDescriptionEquals("Farm supply store, tap to buy beds, animals and buildings").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-shop-menu").assertExists()
        rule.onNodeWithTag("farm-buy-plot").assertIsEnabled()
        rule.onNodeWithTag("farm-buy-animal").assertIsEnabled()
        rule.onNodeWithTag("farm-build").assertExists()
        // An animal from the menu: the menu makes way for the animal list.
        rule.onNodeWithTag("farm-buy-animal").performClick()
        rule.waitForIdle()
        assertFalse(shown("farm-shop-menu"))
        rule.onNodeWithTag("farm-shop").assertExists()
    }

    @Test
    fun thePinsNameTheBuildingsAndShowWhatWaitsThere() {
        seed(builtFarm())
        show()
        for (pin in listOf("achievements", "orders", "barn", "mill", "lake", "shop")) assertTrue("pin $pin", shown("farm-pin-$pin"))
        // The egg order can go, a sack waits at the mill and the net has fish: each pin shows its number.
        rule.onNodeWithTag("farm-pin-orders-badge", useUnmergedTree = true).assertTextEquals("1")
        rule.onNodeWithTag("farm-pin-mill-badge", useUnmergedTree = true).assertTextEquals("1")
        rule.onNodeWithTag("farm-pin-lake-badge", useUnmergedTree = true).assertTextEquals(FarmRules.netWaiting(builtFarm(), clock.now()).toString())
        assertFalse("nothing waits at the house", shown("farm-pin-achievements-badge"))
        // Screen readers hear it on the truck's own node.
        rule.onNodeWithTag("farm-orders-truck").assertContentDescriptionEquals("Pickup truck, tap to see the orders, Ready to deliver: 1")
        // Each pin stands above its building.
        assertTrue(bounds("farm-pin-barn").bottom <= bounds("farm-barn").top + 1f)
        assertTrue(bounds("farm-pin-orders").bottom <= bounds("farm-orders-truck").top + 1f)
        // The store stands low, under the barn: its pin stands above it or, with no room there, on its top half.
        val store = bounds("farm-shop")
        val storePin = bounds("farm-pin-shop")
        assertTrue("$storePin on $store", storePin.bottom <= store.center.y + 1f && storePin.center.x in store.left..store.right)
        assertFalse("nothing waits at the store", shown("farm-pin-shop-badge"))
    }

    @Test
    fun thePinsNeverCoverEachOtherEvenAtTheLargestText() {
        seed(builtFarm())
        show(Settings(fontScale = Settings.SCALE_MAX))
        val pins = listOf("achievements", "orders", "barn", "mill", "lake", "shop").map { bounds("farm-pin-$it") }
        for (i in pins.indices) for (j in i + 1 until pins.size) assertFalse("${pins[i]} and ${pins[j]}", pins[i].overlaps(pins[j]))
        noPinCoversAnotherBuilding()
    }

    @Test
    fun noPinCoversAnotherBuildingSoATapThereOpensWhatItShows() {
        seed(builtFarm())
        show()
        noPinCoversAnotherBuilding()
    }

    /** Each pin, with the margin of a 48 dp touch target, stays off every building but its own. */
    private fun noPinCoversAnotherBuilding() {
        val dp = RuntimeEnvironment.getApplication().resources.displayMetrics.density
        val buildings = mapOf("achievements" to "farm-house", "orders" to "farm-orders-truck", "barn" to "farm-barn", "mill" to "farm-mill", "lake" to "farm-lake", "shop" to "farm-shop")
        for ((pin, own) in buildings) {
            val label = bounds("farm-pin-$pin")
            val target = label.inflate(maxOf(0f, (48 * dp - label.height) / 2f) - 1f)
            for (other in buildings.values - own) assertFalse("$pin over $other", target.overlaps(bounds(other)))
        }
    }

    @Test
    fun aTapOnAPinOpensWhatItsBuildingOpens() {
        seed(builtFarm())
        show()
        rule.onNodeWithTag("farm-pin-orders", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-panel-orders").assertExists()
        rule.onNodeWithTag("farm-order-0").assertExists()
        rule.onNodeWithTag("farm-panel-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-pin-barn", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-barn-egg").assertExists()
        rule.onNodeWithTag("farm-panel-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-pin-shop", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-shop-menu").assertExists()
    }

    @Test
    fun backClosesTheWindowAndATapOnTheDimmedSceneDoesToo() {
        show()
        rule.onNodeWithTag("farm-orders-truck").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-panel-orders").assertExists()
        pressBack()
        assertFalse(shown("farm-panel-orders"))
        // Nothing else was waiting for Back: the farm leaves it to the settings again.
        assertFalse(back.hasEnabledCallbacks())
        rule.onNodeWithTag("farm-barn").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-panel-barn").assertExists()
        // The dimmed scene above the window, beside the purse.
        val scrim = bounds("farm-panel-scrim")
        rule.onNodeWithTag("farm-panel-scrim").performTouchInput { click(Offset(20f, 20f)) }
        rule.waitForIdle()
        assertTrue(scrim.width > 0f)
        assertFalse(shown("farm-panel-barn"))
    }

    @Test
    fun backBringsAScrolledFarmHomeBeforeTheSettings() {
        val now = clock.now()
        seed(
            FarmWorld(
                coins = 500, stars = 120,
                plots = List(FarmMap.plots.size) { Plot() },
                pens = List(FarmMap.pens.size) { Pen(listOf("chicken", "cow", "sheep")[it % 3], now, adopted = now) },
                upgrades = FarmUpgrades(beds = 3, pens = 3),
            ),
        )
        show()
        assertFalse(back.hasEnabledCallbacks())
        val bed = bounds("farm-plot-9")
        rule.onNodeWithTag("farm-scene").performTouchInput {
            down(Offset(200f, 600f))
            repeat(8) { moveTo(Offset(200f, 600f) + Offset(120f, -160f) * ((it + 1) / 8f)) }
            up()
        }
        rule.waitForIdle()
        assertTrue(shown("zoom-home"))
        assertTrue(back.hasEnabledCallbacks())
        pressBack()
        assertFalse(shown("zoom-home"))
        assertEquals(bed.left, bounds("farm-plot-9").left, 1f)
        assertEquals(bed.top, bounds("farm-plot-9").top, 1f)
        assertFalse(back.hasEnabledCallbacks())
    }
}
