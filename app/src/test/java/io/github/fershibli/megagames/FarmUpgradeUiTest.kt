package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.farm.Building
import io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY
import io.github.fershibli.megagames.games.farm.FarmClock
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Lake
import io.github.fershibli.megagames.games.farm.LocalFarmClock
import io.github.fershibli.megagames.games.farm.LocalFarmRandom
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.Plot
import io.github.fershibli.megagames.games.farm.UpgradeTrack
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Buying the farm's upgrades (backlog item 26) like a person would: in the Build list, the mill's card and the fishing card. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmUpgradeUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val t = 1_800_000_000_000L
    private val clock = FarmClock { t }

    private fun seed(world: FarmWorld) = WorldStore(app).run {
        save(FARM_WORLD_KEY, FarmWorld.serializer(), FarmRules.fillOrders(world.copy(version = FarmRules.SAVE_VERSION)))
        flush()
    }

    private fun stored(): FarmWorld {
        val store = WorldStore(app)
        store.flush()
        return store.load(FARM_WORLD_KEY, FarmWorld.serializer())!!
    }

    private fun show() {
        rule.setContent {
            CompositionLocalProvider(LocalFarmClock provides clock, LocalFarmRandom provides Random(5)) {
                MegaGamesTheme(Settings()) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("farm-plot-0")).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    /** Opens "Buy", whose menu holds the build list. */
    private fun openShop() {
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
    }

    private fun openBuild() {
        openShop()
        rule.onNodeWithTag("farm-build").performClick()
        rule.waitForIdle()
    }

    @Test
    fun buyingTheSoilInTheBuildListChargesCoinsAndMakesHarvestsBigger() {
        val cost = UpgradeTrack.SOIL.cost(0)
        seed(FarmWorld(coins = cost + 40, stars = UpgradeTrack.SOIL.price.stars, plots = listOf(Plot("carrot", t - 60 * 60_000L), Plot())))
        show()
        openBuild()
        val row = rule.onNodeWithTag("farm-upgrade-soil").performScrollTo()
        row.assertContentDescriptionContains("Richer soil", substring = true)
        rule.onNodeWithTag("farm-upgrade-soil-next", useUnmergedTree = true).assertTextEquals("Next: Each harvest: 3")
        rule.onNodeWithTag("farm-upgrade-soil-status", useUnmergedTree = true).assertTextEquals("Tap to upgrade")
        // Upgrades not open yet (the mill's, a paddock that needs more stars) are not listed.
        rule.onNodeWithTag("farm-upgrade-mill").assertDoesNotExist()
        rule.onNodeWithTag("farm-upgrade-pens").assertDoesNotExist()
        row.performClick()
        rule.waitForIdle()
        assertEquals(40, stored().coins)
        assertEquals(1, stored().upgrades.soil)
        rule.onNodeWithTag("farm-upgrade-soil-next", useUnmergedTree = true).assertTextEquals("Next: Each harvest: 4")
        // Now short of coins: the row says how many are missing and a tap does nothing.
        rule.onNodeWithTag("farm-upgrade-soil-status", useUnmergedTree = true).assertTextEquals("Coins missing: ${UpgradeTrack.SOIL.cost(1) - 40}")
        rule.onNodeWithTag("farm-upgrade-soil").performClick()
        rule.waitForIdle()
        assertEquals(40, stored().coins)
        rule.onNodeWithText("Close").performClick()
        rule.waitForIdle()
        // The ripe carrot now gives three.
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.waitForIdle()
        assertEquals(3, stored().barn["carrot"])
    }

    @Test
    fun theMillsCardSellsItsUpgradeAndThenGrindsTwoAtOnce() {
        seed(FarmWorld(coins = UpgradeTrack.MILL.cost(0), stars = Building.MILL.stars, mill = Mill(), barn = mapOf("corn" to 4)))
        show()
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill-at-once").assertDoesNotExist()
        rule.onNodeWithTag("farm-upgrade-mill").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(1, stored().upgrades.mill)
        assertEquals(0, stored().coins)
        rule.onNodeWithTag("farm-grind-cornmeal").performScrollTo().performClick()
        rule.onNodeWithTag("farm-grind-cornmeal").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf(t, t), stored().mill!!.jobs.map { it.start })
        rule.onNodeWithTag("farm-mill-at-once").performScrollTo().assertTextEquals("Grinding now: 2 of 2")
    }

    /** A tap on the lake opens its menu. */
    private fun openLakeMenu() {
        rule.onNodeWithTag("farm-lake").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-lake-menu").assertExists()
    }

    @Test
    fun theLakesMenuLeadsToItsUpgradesAndThenTwoRodsFishOnTheirOwn() {
        // One step done: the second brings the second rod.
        val upgrades = FarmUpgrades(baitSpeed = 4, baitTin = 2)
        val cost = FarmRules.nextStep(FarmWorld(upgrades = upgrades, lake = Lake()), UpgradeTrack.LAKE)!!.cost
        seed(FarmWorld(coins = cost, stars = Building.LAKE.stars, lake = Lake(7, t), upgrades = upgrades))
        show()
        openLakeMenu()
        // No net yet: Fish, the upgrades and Close.
        rule.onNodeWithTag("farm-lake-net").assertDoesNotExist()
        rule.onNodeWithTag("farm-lake-fish").assertTextContains("Bait: 7/7", substring = true)
        rule.onNodeWithTag("farm-lake-upgrades").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-upgrade-lake-next", useUnmergedTree = true).assertTextEquals("Next: A bait every 22\u00A0min · Baits, at most: 10 · Rods at once: 2")
        rule.onNodeWithTag("farm-upgrade-lake").performClick()
        rule.waitForIdle()
        assertEquals(FarmUpgrades(baitSpeed = 8, baitTin = 5, lines = 1), stored().upgrades)
        rule.onNodeWithTag("farm-lake-upgrades-close").performClick()
        rule.waitForIdle()
        openLakeMenu()
        rule.onNodeWithTag("farm-lake-fish").performClick()
        rule.waitForIdle()
        // Two rods side by side; each scene is its own button; the tin is at the top.
        rule.onNodeWithTag("farm-fishing-baits").assertTextEquals("Bait: 7/10")
        rule.onNodeWithTag("farm-upgrade-lake").assertDoesNotExist()
        rule.onNodeWithTag("farm-fishing-line-2").assertDoesNotExist()
        rule.onNodeWithTag("farm-fishing-line-1").assertContentDescriptionEquals("Rod 2: tap to cast")
        rule.onNodeWithTag("farm-fishing-line-0").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-fishing-line-0").assertIsNotEnabled().assertContentDescriptionEquals("Rod 1: the float is on the water, wait for a bite")
        rule.onNodeWithTag("farm-fishing-line-1").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(5, FarmRules.baits(stored(), t))
        // The two scenes sit in one row.
        val a = rule.onNodeWithTag("farm-fishing-line-0").fetchSemanticsNode().boundsInRoot
        val b = rule.onNodeWithTag("farm-fishing-line-1").fetchSemanticsNode().boundsInRoot
        assertEquals(a.top, b.top, 1f)
        // Closing before a bite gives both baits back.
        rule.onNodeWithTag("farm-fishing-close").performClick()
        rule.waitForIdle()
        assertEquals(7, FarmRules.baits(stored(), t))
    }

    @Test
    fun withFourRodsTheScenesMakeATwoByTwoGridAndEachIsAButton() {
        seed(FarmWorld(coins = 0, stars = Building.LAKE.stars, lake = Lake(8, t), upgrades = FarmUpgrades(baitSpeed = 23, baitTin = 23, lines = 3)))
        show()
        openLakeMenu()
        rule.onNodeWithTag("farm-lake-fish").performClick()
        rule.waitForIdle()
        val bounds = (0..3).map { rule.onNodeWithTag("farm-fishing-line-$it").fetchSemanticsNode().boundsInRoot }
        assertEquals(bounds[0].top, bounds[1].top, 1f)
        assertEquals(bounds[2].top, bounds[3].top, 1f)
        assertTrue(bounds[2].top > bounds[0].bottom - 1f)
        // Big enough for a thumb: at least 48 dp each way.
        val density = rule.density.density
        bounds.forEach { assertTrue(it.toString(), it.width >= 48 * density && it.height >= 48 * density) }
        rule.onNodeWithTag("farm-fishing-line-3").performScrollTo().assertContentDescriptionEquals("Rod 4: tap to cast").performClick()
        rule.waitForIdle()
        assertEquals(7, FarmRules.baits(stored(), t))
        rule.onNodeWithTag("farm-fishing-line-3").assertIsNotEnabled()
        rule.onNodeWithTag("farm-fishing-line-0").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(6, FarmRules.baits(stored(), t))
    }

    @Test
    fun withThreeRodsTheFirstHasARowOfItsOwnCentredAndTheOtherTwoShareTheNext() {
        seed(FarmWorld(coins = 0, stars = Building.LAKE.stars, lake = Lake(8, t), upgrades = FarmUpgrades(baitSpeed = 17, baitTin = 14, lines = 2)))
        show()
        openLakeMenu()
        rule.onNodeWithTag("farm-lake-fish").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-fishing-line-3").assertDoesNotExist()
        val (one, two, three) = (0..2).map { rule.onNodeWithTag("farm-fishing-line-$it").fetchSemanticsNode().boundsInRoot }
        assertEquals(two.top, three.top, 1f)
        assertTrue(two.top > one.bottom - 1f)
        // The first is centred above the other two, at the same size.
        assertEquals((two.left + three.right) / 2, (one.left + one.right) / 2, 2f)
        assertEquals(two.width, one.width, 2f)
    }

    @Test
    fun theLakesMenuShowsTheNetsFishAndTakesThemToTheBarn() {
        seed(FarmWorld(coins = 0, stars = Building.NET.stars, lake = Lake(5, t, net = t - 45 * 60_000L)))
        show()
        openLakeMenu()
        rule.onNodeWithTag("farm-lake-net").assertTextContains("Fish in the net: 2", substring = true).performClick()
        rule.waitForIdle()
        assertEquals(0, FarmRules.netWaiting(stored(), t))
        rule.onNodeWithTag("farm-lake-menu").assertDoesNotExist()
        // With the net empty, its button rests and says when the next fish comes.
        openLakeMenu()
        rule.onNodeWithTag("farm-lake-net").assertIsNotEnabled().assertTextContains("Next fish:", substring = true)
    }

    @Test
    fun onceEverythingIsBuiltTheButtonSaysUpgrades() {
        seed(FarmWorld(coins = 50, stars = Building.NET.stars, mill = Mill(), lake = Lake(5, t, net = t), plots = listOf(Plot("pumpkin", t))))
        show()
        openShop()
        rule.onNodeWithTag("farm-build").assertTextEquals("Upgrades").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-upgrade-net").performScrollTo().assertExists()
    }
}
