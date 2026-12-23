package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.farm.Animal
import io.github.fershibli.megagames.games.farm.Building
import io.github.fershibli.megagames.games.farm.Crop
import io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY
import io.github.fershibli.megagames.games.farm.FarmClock
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Item
import io.github.fershibli.megagames.games.farm.Fish
import io.github.fershibli.megagames.games.farm.Lake
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.MillJob
import io.github.fershibli.megagames.games.farm.LocalFarmClock
import io.github.fershibli.megagames.games.farm.Order
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.Plot
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The farm like a person uses it: sow, wait, harvest, sell, fill an order, and it is all kept. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val minute = 60_000L

    private class FakeClock(var time: Long) : FarmClock {
        override fun now() = time
    }

    private val clock = FakeClock(1_800_000_000_000L)

    private fun show(settings: Settings = Settings()) {
        rule.setContent {
            CompositionLocalProvider(LocalFarmClock provides clock) {
                MegaGamesTheme(settings) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
            }
        }
        rule.waitForIdle()
    }

    /** Saves [world] as the farm; it is marked as a current save unless [current] is false (an old save, to be migrated). */
    private fun seed(world: FarmWorld, current: Boolean = true) = WorldStore(app).run {
        save(FARM_WORLD_KEY, FarmWorld.serializer(), if (current) world.copy(version = FarmRules.SAVE_VERSION) else world)
        flush()
    }

    /** Opens the farm supply store, whose menu holds the new bed, the animals and the build list. */
    private fun openShop() {
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
    }

    /** Opens the store and taps [tag] in its menu. */
    private fun shop(tag: String) {
        openShop()
        rule.onNodeWithTag(tag).performClick()
    }

    private fun stored(): FarmWorld {
        val store = WorldStore(app)
        store.flush()
        return store.load(FARM_WORLD_KEY, FarmWorld.serializer())!!
    }

    @Test
    fun sowWaitAndHarvestALettuceThenSellIt() {
        show()
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.onNodeWithContentDescription("Lettuce · coins: 2 · 2 min").performClick()
        rule.waitForIdle()
        assertEquals("lettuce", stored().plots[0].crop)
        assertEquals(FarmRules.START_COINS - 2, stored().coins)
        // Not ripe yet: a tap waters it instead.
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.waitForIdle()
        assertEquals(clock.time, stored().plots[0].wateredAt)
        clock.time += minute
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.waitForIdle()
        assertEquals(2, stored().count(Item.LETTUCE))
        rule.onNodeWithText("Harvested! It is in the barn.", substring = true).assertExists()

        rule.onNodeWithTag("farm-barn").performClick()
        rule.onNodeWithTag("farm-sell-all-lettuce").performClick()
        rule.waitForIdle()
        assertEquals(FarmRules.START_COINS - 2 + 2 * Item.LETTUCE.price, stored().coins)
        rule.onNodeWithText("The barn is empty", substring = true).assertExists()
    }

    @Test
    fun aNewFarmHasSixBedsAndANewOneAsksFirstAndNeedsSomethingSown() {
        show()
        // Nothing sown yet: the button says why instead of spending the coins.
        shop("farm-buy-plot")
        rule.waitForIdle()
        rule.onNodeWithText("Sow a bed first", substring = true).assertExists()
        rule.onNodeWithTag("farm-plot-${FarmRules.START_PLOTS}").assertDoesNotExist()
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.onNodeWithContentDescription("Lettuce · coins: 2 · 2 min").performClick()
        rule.waitForIdle()
        // Now it asks, with the picture of a bed growing; Cancel changes nothing.
        shop("farm-buy-plot")
        rule.onNodeWithTag("farm-plot-picture").assertExists()
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()
        assertEquals(FarmRules.START_PLOTS, stored().plots.size)
        shop("farm-buy-plot")
        rule.onNodeWithTag("farm-plot-confirm").performClick()
        rule.waitForIdle()
        assertEquals(FarmRules.START_PLOTS + 1, stored().plots.size)
        assertEquals(FarmRules.START_COINS - 2 - 25, stored().coins)
        rule.onNodeWithText("the one blinking", substring = true).assertExists()
        rule.onNodeWithTag("farm-plot-${FarmRules.START_PLOTS}").assertExists()
    }

    @Test
    fun oneCollectAllButtonGathersCropsAndAnimalProductsAndSaysWhat() {
        val t = clock.time
        seed(FarmWorld(coins = 50, plots = listOf(Plot("lettuce", t - 10 * minute), Plot()), pens = listOf(Pen("chicken", t - 25 * minute))))
        show()
        rule.onNodeWithTag("farm-harvest-all").assertDoesNotExist()
        rule.onNodeWithTag("farm-collect-all").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(2, stored().count(Item.LETTUCE))
        assertEquals(2, stored().count(Item.EGG))
        rule.onNodeWithText("In the barn: Lettuce ×2, Egg ×2", substring = true).assertExists()
        // Nothing is ready any more, so the button rests.
        rule.onNodeWithTag("farm-collect-all").assertIsNotEnabled()
    }

    @Test
    fun theBigButtonsShowTheirCostAndChargeIt() {
        val t = clock.time
        val world = FarmWorld(coins = 50, plots = listOf(Plot("lettuce", t - 10 * minute), Plot("carrot", t), Plot()), pens = listOf(Pen("chicken", t - 25 * minute)))
        seed(world)
        show()
        val gather = FarmRules.gatherAllCost(world)
        val water = FarmRules.waterAllCost(world)
        rule.onNodeWithContentDescription("Collect all (coins: $gather)").assertExists()
        rule.onNodeWithContentDescription("Water all (coins: $water)").assertExists()
        // The price is the coin picture, not the word, and nothing warns about coins.
        rule.onNode(hasTestTag("farm-price-coin") and hasAnyAncestor(hasTestTag("farm-collect-all")), useUnmergedTree = true).assertExists()
        rule.onNode(hasTestTag("farm-price-coin") and hasAnyAncestor(hasTestTag("farm-water-all")), useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("farm-all-short").assertDoesNotExist()
        rule.onNodeWithTag("farm-water-all").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(50 - water, stored().coins)
        assertEquals(clock.time, stored().plots[1].wateredAt)
        rule.onNodeWithTag("farm-collect-all").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(50 - water - gather, stored().coins)
        assertEquals(2, stored().count(Item.LETTUCE))
    }

    @Test
    fun withoutCoinsTheBigButtonsRestWithAnExplanationAndOneByOneStaysFree() {
        val t = clock.time
        seed(FarmWorld(coins = 1, plots = listOf(Plot("lettuce", t - 10 * minute), Plot("carrot", t), Plot()), pens = listOf(Pen("chicken", t - 25 * minute))))
        show()
        rule.onNodeWithTag("farm-collect-all").assertIsNotEnabled()
        rule.onNodeWithTag("farm-water-all").assertIsNotEnabled()
        rule.onNodeWithTag("farm-all-short").assertExists()
        rule.onNodeWithText("Tapping the beds and animals one by one is free", substring = true).assertExists()
        // Nothing was charged or lost; a single bed still works for free.
        assertEquals(1, stored().coins)
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.waitForIdle()
        assertEquals(2, stored().count(Item.LETTUCE))
        assertEquals(1, stored().coins)
    }

    @Test
    fun collectAllIsDisabledWithNothingReady() {
        show()
        rule.onNodeWithTag("farm-collect-all").assertIsNotEnabled()
    }

    @Test
    fun collectEggsAndDeliverAnOrderForAStar() {
        val t = clock.time
        seed(FarmWorld(coins = 0, pens = listOf(Pen("chicken", t - 25 * minute)), orders = listOf(Order(mapOf("egg" to 2), 40), Order(mapOf("milk" to 9), 999), Order(mapOf("wool" to 9), 999))))
        show()
        rule.onNodeWithTag("farm-orders-truck").performClick()
        rule.onNodeWithTag("farm-deliver-0").assertIsNotEnabled()
        rule.onNodeWithTag("farm-panel-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        assertEquals(2, stored().count(Item.EGG))
        // The eggs cover the order: the truck's pin shows it, and so does the truck's node.
        rule.onNodeWithTag("farm-pin-orders-badge", useUnmergedTree = true).assertTextEquals("1")
        rule.onNodeWithTag("farm-orders-truck").assertContentDescriptionEquals("Pickup truck, tap to see the orders, Ready to deliver: 1")
        rule.onNodeWithTag("farm-orders-truck").performClick()
        rule.onNodeWithTag("farm-deliver-0").performScrollTo().assertIsEnabled().performClick()
        rule.waitForIdle()
        val after = stored()
        assertEquals(40, after.coins)
        assertEquals(1, after.stars)
        assertEquals(0, after.count(Item.EGG))
        assertEquals(FarmRules.ORDERS, after.orders.size)
    }

    @Test
    fun anotherOrderSpendsAChargeAndTurnsOffWithoutCharges() {
        val t = clock.time
        seed(FarmRules.fillOrders(FarmWorld(skips = 1, skipSince = t)))
        show()
        rule.onNodeWithTag("farm-orders-truck").performClick()
        rule.waitForIdle()
        // The charge shows on every "Another order", and when the next one comes back.
        for (i in 0 until FarmRules.ORDERS) rule.onNodeWithTag("farm-skip-$i").performScrollTo().assertTextContains("Another order (1/3)").assertIsEnabled()
        rule.onNodeWithTag("farm-skip-next").assertTextContains("Next “Another order”:", substring = true)
        val before = stored()
        rule.onNodeWithTag("farm-skip-0").performScrollTo().performClick()
        rule.waitForIdle()
        val after = stored()
        assertEquals(0, after.skips)
        assertEquals(before.orderSerial + 1, after.orderSerial)
        assertEquals(before.orders.drop(1), after.orders.drop(1))
        // No charge left: every "Another order" is off and a tap changes nothing.
        for (i in 0 until FarmRules.ORDERS) rule.onNodeWithTag("farm-skip-$i").performScrollTo().assertTextContains("Another order (0/3)").assertIsNotEnabled()
        rule.onNodeWithTag("farm-skip-1").performClick()
        rule.waitForIdle()
        assertEquals(after, stored())
    }

    @Test
    fun anOrderForAHenWithThreeHeartsSellsTheHen() {
        val t = clock.time
        val fond = Pen("chicken", t - 25 * minute, adopted = t, pats = 2 * FarmRules.POINTS_PER_HEART)
        val shy = Pen("chicken", t, adopted = t)
        seed(
            FarmWorld(
                coins = 10, stars = Animal.CHICKEN.stars, pens = listOf(shy, fond),
                orders = listOf(Order(emptyMap(), 90, animal = "chicken", count = 1, hearts = 3), Order(mapOf("milk" to 9), 999), Order(mapOf("wool" to 9), 999)),
            ),
        )
        show()
        rule.onNodeWithTag("farm-orders-truck").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Chicken: 1 of 1").assertExists()
        rule.onNodeWithTag("farm-order-hearts-0").assertContentDescriptionEquals("Affection: 3 of 5")
        rule.onNode(hasText("When you deliver, these animals go to the buyer.") and hasAnyAncestor(hasTestTag("farm-order-0"))).assertExists()
        rule.onNodeWithTag("farm-deliver-0").assertTextContains("Sell").assertIsEnabled().performClick()
        rule.waitForIdle()
        val after = stored()
        // The fond hen went to the buyer (her eggs first to the barn); the other one stays.
        assertEquals(listOf(shy), after.pens)
        assertEquals(2, after.count(Item.EGG))
        assertEquals(100, after.coins)
        assertEquals(Animal.CHICKEN.stars + 1, after.stars)
        assertEquals(FarmRules.ORDERS, after.orders.size)
        rule.onNodeWithText("Sold! The animals went to the buyer.", substring = true).assertExists()
    }

    @Test
    fun theTopBarShowsCoinAndStarIconsWithTheAmountsAndStillReadsTheWords() {
        seed(FarmWorld(coins = 86, stars = 8))
        show()
        rule.onNodeWithTag("farm-status").assertContentDescriptionEquals("Coins: 86, Stars: 8")
        rule.onNodeWithTag("farm-coins-icon", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("farm-stars-icon", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("farm-coins-value", useUnmergedTree = true).assertTextEquals("86")
        rule.onNodeWithTag("farm-stars-value", useUnmergedTree = true).assertTextEquals("8")
        // The words are gone from the screen.
        rule.onNodeWithText("Coins:", substring = true).assertDoesNotExist()
    }

    @Test
    fun pricesShowTheCoinPictureAndStillReadTheWords() {
        val t = clock.time
        val world = FarmWorld(coins = 80, stars = Animal.CHICKEN.stars, plots = listOf(Plot("lettuce", t - minute), Plot()), orders = listOf(Order(mapOf("egg" to 2), 40)), barn = mapOf("egg" to 3))
        val bed = FarmRules.plotCost(world)
        seed(world)
        show()
        // "Collect all" and "Water all" on the bar: the coin picture and the number, the words for screen readers.
        rule.onNodeWithText("coins", substring = true).assertDoesNotExist()
        rule.onAllNodesWithTag("farm-price-coin", useUnmergedTree = true).assertCountEquals(2)
        // The new-bed button, in the "Buy" menu, the same way.
        openShop()
        rule.onNodeWithContentDescription("New bed (coins: $bed)").assertExists()
        rule.onNode(hasTestTag("farm-price-coin") and hasAnyAncestor(hasTestTag("farm-buy-plot")), useUnmergedTree = true).assertExists()
        rule.onNodeWithText("coins", substring = true).assertDoesNotExist()
        rule.onNodeWithTag("farm-shop-close").performClick()
        rule.waitForIdle()
        // The seed options of the sow dialog.
        rule.onNodeWithTag("farm-plot-1").performClick()
        rule.onNodeWithContentDescription("Lettuce · coins: 2 · 2 min").assertExists()
        rule.onNodeWithContentDescription("Carrot · coins: 4 · 5 min").assertExists()
        rule.onNodeWithText("coins:", substring = true).assertDoesNotExist()
        assertEquals(true, rule.onAllNodesWithTag("farm-price-coin", useUnmergedTree = true).fetchSemanticsNodes().size > 2)
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()
        // The new-bed question.
        shop("farm-buy-plot")
        rule.onNodeWithContentDescription("Price in coins: $bed", substring = true).assertExists()
        rule.onNode(hasTestTag("farm-price-coin") and hasAnyAncestor(hasTestTag("farm-plot-note")), useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()
        // The animals.
        shop("farm-buy-animal")
        rule.onNodeWithContentDescription("Chicken · coins: ${Animal.CHICKEN.cost} · Eats: Lettuce").assertExists()
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()
        // The order reward and the barn.
        rule.onNodeWithTag("farm-orders-truck").performClick()
        rule.onNodeWithContentDescription("Reward: a star, coins +40").assertExists()
        rule.onNode(hasTestTag("farm-price-coin") and hasAnyAncestor(hasTestTag("farm-order-0")), useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("farm-panel-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-barn").performClick()
        rule.onNodeWithContentDescription("Egg: 3 · price: ${Item.EGG.price}").assertExists()
        rule.onNode(hasTestTag("farm-price-coin") and hasAnyAncestor(hasTestTag("farm-barn-egg")), useUnmergedTree = true).assertExists()
    }

    @Test
    fun theBuildListShowsTheMillFadedBelowItsStarsAndDoesNotBuildIt() {
        seed(FarmWorld(coins = 500, stars = Building.MILL.stars - 2))
        show()
        shop("farm-build")
        rule.waitForIdle()
        // Picture, price with the coin and what is missing; it can't be chosen yet.
        rule.onNodeWithContentDescription("Mill · Price in coins: 120 · Stars missing: 2").assertExists()
        rule.onNodeWithTag("farm-build-mill").assertIsNotEnabled()
        rule.onNode(hasTestTag("farm-price-coin") and hasAnyAncestor(hasTestTag("farm-build-mill")), useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("farm-build-mill").performClick()
        rule.waitForIdle()
        assertEquals(null, stored().mill)
        assertEquals(500, stored().coins)
        rule.onNodeWithText("Close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill").assertDoesNotExist()
    }

    @Test
    fun buildingTheMillCostsCoinsPutsItOnTheFarmAndHidesTheBuildButton() {
        seed(FarmWorld(coins = 130, stars = Building.MILL.stars))
        show()
        rule.onNodeWithTag("farm-mill").assertDoesNotExist()
        shop("farm-build")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Mill · Price in coins: 120 · Tap to build").assertExists()
        rule.onNodeWithTag("farm-build-mill").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(10, stored().coins)
        assertEquals(true, stored().mill != null)
        rule.onNodeWithText("The mill is built!", substring = true).assertExists()
        rule.onNodeWithTag("farm-mill").assertExists()
        // The lake and its net are still to come, so the button stays in the "Buy" menu.
        openShop()
        rule.onNodeWithTag("farm-build").assertExists()
    }

    @Test
    fun theBuildButtonGoesAwayWhenNothingIsLeftToBuildOrUpgrade() {
        val built = FarmWorld(coins = 0, stars = Building.NET.stars + 5, mill = Mill(), lake = Lake(FarmRules.BAITS, clock.time, net = clock.time))
        seed(built.copy(upgrades = FarmUpgrades(mill = 4, soil = 4, beds = 3, pasture = 3, pens = 3, baitSpeed = 25, baitTin = 25, lines = 3, netSpeed = 3, netSize = 1, oven = 1)))
        show()
        rule.onNodeWithTag("farm-lake").assertExists()
        openShop()
        rule.onNodeWithTag("farm-shop-menu").assertExists()
        rule.onNodeWithTag("farm-build").assertDoesNotExist()
    }

    @Test
    fun withEverythingBuiltTheButtonSaysUpgrades() {
        seed(FarmWorld(coins = 0, stars = Building.NET.stars + 5, mill = Mill(), lake = Lake(FarmRules.BAITS, clock.time, net = clock.time)))
        show()
        openShop()
        rule.onNodeWithTag("farm-build").assertTextEquals("Upgrades")
    }

    // The lake.

    /** A tap on the lake opens its menu; Fish opens the fishing card. */
    private fun openFishing() {
        rule.onNodeWithTag("farm-lake").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-lake-fish").performClick()
        rule.waitForIdle()
    }

    private fun lakeFarm(baits: Int = FarmRules.BAITS, since: Long = clock.time, stars: Int = Building.LAKE.stars) =
        FarmWorld(coins = 7, stars = stars, barn = mapOf("egg" to 2), lake = Lake(baits, since))

    /** The scene of the rod (one rod: the only one), which is its own button. */
    private fun scene(i: Int = 0) = rule.onNodeWithTag("farm-fishing-line-$i")

    /** What the scene of rod [i] says to screen readers. */
    private fun said(i: Int = 0): String =
        scene(i).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()

    /** Moves the farm's clock half a second at a time until the scene says a fish is biting. */
    private fun waitForTheBite() {
        repeat(40) {
            if (said().contains("a fish is biting")) return
            clock.time += 500
            rule.mainClock.advanceTimeBy(300)
            rule.waitForIdle()
        }
        assertEquals("Rod 1: a fish is biting, tap to pull", said())
    }

    @Test
    fun castWaitForTheBiteAndPullCatchesAFishForTheBarn() {
        seed(lakeFarm())
        show()
        rule.onNodeWithTag("farm-lake").assertContentDescriptionEquals("Lake, tap to fish")
        openFishing()
        rule.onNodeWithTag("farm-fishing-card").assertExists()
        rule.onNodeWithTag("farm-fishing-hint").assertTextEquals("Tap the scene to cast the rod and to reel in")
        rule.onNodeWithTag("farm-fishing-baits").assertTextEquals("Bait: 5/5")
        // The scene is the button: no Cast or Pull button below it.
        rule.onNodeWithText("Cast the rod").assertDoesNotExist()
        scene().assertContentDescriptionEquals("Rod 1: tap to cast").assertIsEnabled().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-fishing-baits").assertTextEquals("Bait: 4/5")
        scene().assertContentDescriptionEquals("Rod 1: the float is on the water, wait for a bite").assertIsNotEnabled()
        assertEquals(4, FarmRules.baits(stored(), clock.time))
        waitForTheBite()
        // The bite is read out politely, not only felt and seen.
        scene().assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)).assertIsEnabled().performClick()
        rule.waitForIdle()
        val after = stored()
        val fish = Fish.entries.single { after.count(it.item) == 1 }
        scene().assertContentDescriptionEquals("Rod 1: caught: ${app.getString(fish.item.label)}, tap to cast again").assertIsEnabled()
        assertEquals(2, after.count(Item.EGG))
        assertEquals(7, after.coins)
    }

    @Test
    fun aLatePullLetsTheFishGoAndNothingIsLost() {
        seed(lakeFarm())
        show()
        openFishing()
        scene().performClick()
        rule.waitForIdle()
        waitForTheBite()
        // Long past the time to pull.
        clock.time += 20_000
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        scene().assertContentDescriptionEquals("Rod 1: the fish swam away, tap to cast again").assertIsEnabled()
        val after = stored()
        assertEquals(7, after.coins)
        assertEquals(mapOf("egg" to 2), after.barn)
        assertEquals(4, FarmRules.baits(after, clock.time))
    }

    @Test
    fun closingTheCardBeforeACatchGivesTheBaitBack() {
        seed(lakeFarm())
        show()
        openFishing()
        scene().performClick()
        rule.waitForIdle()
        assertEquals(4, FarmRules.baits(stored(), clock.time))
        rule.onNodeWithTag("farm-fishing-close").performClick()
        rule.waitForIdle()
        assertEquals(FarmRules.BAITS, FarmRules.baits(stored(), clock.time))
        rule.onNodeWithTag("farm-fishing-card").assertDoesNotExist()
    }

    @Test
    fun withNoBaitTheSceneRestsAndSaysWhenTheNextOneComesBack() {
        seed(lakeFarm(baits = 0, since = clock.time - 3 * minute))
        show()
        openFishing()
        rule.onNodeWithTag("farm-fishing-baits").assertTextEquals("Bait: 0/5")
        // A new lake brings a bait back every 30 minutes (sooner with its upgrades).
        rule.onNodeWithTag("farm-fishing-next-bait").assertTextEquals("Next bait: 27\u00A0min")
        scene().assertContentDescriptionEquals("Rod 1: no bait, the next one in 27\u00A0min").assertIsNotEnabled()
        // Twenty-seven minutes later it is back.
        clock.time += 27 * minute
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        rule.onNodeWithTag("farm-fishing-baits").assertTextEquals("Bait: 1/5")
        scene().assertContentDescriptionEquals("Rod 1: tap to cast").assertIsEnabled()
    }

    @Test
    fun theLakeIsBuiltFromTheListAndTheNetShowsFadedUntilItsStars() {
        seed(FarmWorld(coins = 210, stars = Building.NET.stars - 3, mill = Mill()))
        show()
        rule.onNodeWithTag("farm-lake").assertDoesNotExist()
        shop("farm-build")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Lake net · Free · Stars missing: 3").assertExists()
        rule.onNodeWithTag("farm-build-net").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Lake · Price in coins: 200 · Tap to build").assertExists()
        rule.onNodeWithTag("farm-build-lake").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(10, stored().coins)
        assertEquals(FarmRules.BAITS, FarmRules.baits(stored(), clock.time))
        rule.onNodeWithText("The lake is ready!", substring = true).assertExists()
        rule.onNodeWithTag("farm-lake").assertExists()
        // Still three stars short: the net stays faded.
        shop("farm-build")
        rule.waitForIdle()
        rule.onNodeWithTag("farm-build-net").assertIsNotEnabled()
        rule.onNodeWithTag("farm-build-net").performClick()
        rule.waitForIdle()
        assertEquals(null, stored().lake!!.net)
    }

    @Test
    fun theNetNeedsTheLakeEvenWithItsStars() {
        seed(FarmWorld(coins = 0, stars = Building.NET.stars))
        show()
        shop("farm-build")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Lake net · Free · Build the lake first").assertExists()
        rule.onNodeWithTag("farm-build-net").assertIsNotEnabled()
    }

    @Test
    fun withItsStarsAndTheLakeTheNetIsPlacedForFree() {
        seed(lakeFarm(stars = Building.NET.stars).copy(mill = Mill()))
        show()
        shop("farm-build")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Lake net · Free · Tap to build").assertExists()
        rule.onNodeWithTag("farm-build-net").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(clock.time, stored().lake!!.net)
        assertEquals(7, stored().coins)
        rule.onNodeWithText("The net is in the lake!", substring = true).assertExists()
        // Everything is built: the button now leads to the upgrades.
        openShop()
        rule.onNodeWithTag("farm-build").assertTextEquals("Upgrades")
    }

    @Test
    fun collectAllAndATapOnTheLakeBringTheNetsFish() {
        // Two catches waiting in the net, and the lake shows them.
        seed(lakeFarm(stars = Building.NET.stars).copy(coins = 50, lake = Lake(FarmRules.BAITS, clock.time, net = clock.time - 45 * minute)))
        show()
        rule.onNodeWithTag("farm-collect-all").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(2, Fish.entries.sumOf { stored().count(it.item) })
        // Two more: a tap on the lake opens its menu, whose net button shows them and takes them to the barn.
        clock.time += 40 * minute
        rule.onNodeWithTag("farm-lake").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-lake-net").assertIsEnabled().assertTextContains("Fish in the net: 2", substring = true).performClick()
        rule.waitForIdle()
        assertEquals(4, Fish.entries.sumOf { stored().count(it.item) })
        rule.onNodeWithTag("farm-lake-menu").assertDoesNotExist()
        rule.onNodeWithTag("farm-fishing-card").assertDoesNotExist()
        rule.onNodeWithText("In the barn:", substring = true).assertExists()
    }

    @Test
    fun grindingFromTheMillCardTakesTheBarnsIngredientsAndTappingTheMillCollects() {
        seed(FarmWorld(coins = 0, stars = Building.MILL.stars, barn = mapOf("corn" to 3, "wheat" to 1), mill = Mill()))
        show()
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill-card").assertExists()
        rule.onNodeWithText("The mill is resting. Choose what to grind.").assertExists()
        rule.onNodeWithText("Queue: 0 of 3").assertExists()
        // Both recipes show what they need and how many the barn has; a missing one says so on its button.
        rule.onNodeWithTag("farm-recipe-cornmeal-have").assertTextEquals("In the barn: 3")
        rule.onNodeWithTag("farm-recipe-flour-have").assertTextEquals("In the barn: 1")
        rule.onNodeWithTag("farm-grind-flour").assertIsNotEnabled()
        rule.onNodeWithText("Missing: Wheat ×1").assertExists()
        rule.onNodeWithTag("farm-grind-cornmeal").assertIsEnabled().performClick()
        rule.waitForIdle()
        val ground = stored()
        assertEquals(1, ground.count(Item.CORN))
        assertEquals(1, ground.mill!!.jobs.size)
        rule.onNodeWithText("Queue: 1 of 3").assertExists()
        rule.onNodeWithText("Grinding: Corn meal · 10 min").assertExists()
        rule.onNodeWithTag("farm-mill-bar").assertExists()
        // One corn is left and the recipe needs two.
        rule.onNodeWithTag("farm-grind-cornmeal").assertIsNotEnabled()
        rule.onNodeWithText("Missing: Corn ×1").assertExists()
        rule.onNodeWithTag("farm-mill-close").performClick()
        rule.waitForIdle()
        // Not ready yet: a tap on the mill shows its card again. When it is ready, the tap collects.
        clock.time += 10 * minute
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        assertEquals(1, stored().count(Item.CORN_MEAL))
        assertEquals(0, stored().mill!!.jobs.size)
        rule.onNodeWithText("In the barn: Corn meal ×1", substring = true).assertExists()
    }

    @Test
    fun theMillQueuesThreeAndThenSaysItIsFull() {
        seed(FarmWorld(coins = 0, stars = Building.MILL.stars, barn = mapOf("corn" to 20), mill = Mill()))
        show()
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        repeat(3) {
            rule.onNodeWithTag("farm-grind-cornmeal").assertIsEnabled().performClick()
            rule.waitForIdle()
        }
        assertEquals(3, stored().mill!!.jobs.size)
        assertEquals(14, stored().count(Item.CORN))
        rule.onNodeWithText("Queue: 3 of 3").assertExists()
        rule.onNodeWithTag("farm-grind-cornmeal").assertIsNotEnabled()
        // Both recipes say so on their own buttons.
        rule.onAllNodesWithText("Queue full").assertCountEquals(2)
        rule.onNodeWithTag("farm-grind-flour").assertIsNotEnabled()
    }

    @Test
    fun collectAllBringsWhatTheMillFinishedAndTheMillShowsItsSack() {
        val t = clock.time
        seed(FarmWorld(coins = 50, stars = Building.MILL.stars, mill = Mill(listOf(MillJob("cornmeal", t - 11 * minute), MillJob("flour", t - minute)))))
        show()
        rule.onNodeWithContentDescription("Mill, Corn meal ready: 1").assertExists()
        rule.onNodeWithTag("farm-collect-all").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(1, stored().count(Item.CORN_MEAL))
        assertEquals(1, stored().mill!!.jobs.size)
        rule.onNodeWithText("In the barn: Corn meal ×1", substring = true).assertExists()
        // The flour is still grinding, so the button rests until it is done.
        rule.onNodeWithTag("farm-collect-all").assertIsNotEnabled()
        clock.time += 12 * minute
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        assertEquals(1, stored().count(Item.FLOUR))
    }

    @Test
    fun wheatIsNotOnTheSeedListBeforeTheMill() {
        seed(FarmWorld(coins = 100, stars = Building.MILL.stars))
        show()
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.onNodeWithContentDescription("Carrot · coins: 4 · 5 min").assertExists()
        rule.onNodeWithContentDescription("Wheat · coins: 7 · 15 min").assertDoesNotExist()
    }

    @Test
    fun wheatIsOnTheSeedListOnceTheMillIsBuilt() {
        seed(FarmWorld(coins = 100, stars = Building.MILL.stars, mill = Mill()))
        show()
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.onNodeWithContentDescription("Wheat · coins: 7 · 15 min").performClick()
        rule.waitForIdle()
        assertEquals("wheat", stored().plots[0].crop)
        assertEquals(93, stored().coins)
    }

    @Test
    fun tappingAnAnimalShowsHeartsAndStillCollectsItsProduct() {
        val t = clock.time
        seed(FarmWorld(coins = 0, pens = listOf(Pen("chicken", t - 25 * minute, adopted = t - minute))))
        show()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-hearts").assertDoesNotExist()
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithTag("farm-hearts").assertContentDescriptionEquals("Affection: 1 of 5")
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        // The tap collected the eggs as before, and the pat was kept.
        assertEquals(2, stored().count(Item.EGG))
        assertEquals(1, stored().pens[0].pats)
        // The hearts float away on their own.
        rule.onNodeWithTag("farm-hearts").assertDoesNotExist()
        // A second tap right away shows the hearts again but does not count as another pat.
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithTag("farm-hearts").assertExists()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(1, stored().pens[0].pats)
        // Later, with the cooldown over, it counts again.
        clock.time += (FarmRules.PAT_COOLDOWN_MINUTES + 1) * minute
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        assertEquals(2, stored().pens[0].pats)
    }

    @Test
    fun manyPatsGrowTheHeartsShownOnTheAnimal() {
        val t = clock.time
        seed(FarmWorld(coins = 0, pens = listOf(Pen("cow", t, adopted = t, pats = 3 * FarmRules.POINTS_PER_HEART - 1, lastPat = t - FarmRules.PAT_COOLDOWN_MINUTES * minute))))
        show()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithTag("farm-hearts").assertContentDescriptionEquals("Affection: 4 of 5")
    }

    @Test
    fun theAnimalIsDescribedWithItsHearts() {
        val t = clock.time
        seed(FarmWorld(coins = 0, pens = listOf(Pen("cow", t, adopted = t, pats = FarmRules.POINTS_PER_HEART))))
        show()
        rule.onNodeWithTag("farm-pen-0").assertContentDescriptionEquals("Cow, 30 min, Affection: 2 of 5")
    }

    @Test
    fun tappingAPlantShowsAHeartAndStillHarvests() {
        val t = clock.time
        seed(FarmWorld(coins = 0, plots = listOf(Plot("lettuce", t - 10 * minute), Plot())))
        show()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-plot-0").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithTag("farm-hearts").assertContentDescriptionEquals("Heart")
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(2, stored().count(Item.LETTUCE))
        // An empty bed has nothing to pet: it just opens the sowing card.
        rule.onNodeWithTag("farm-plot-1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-hearts").assertDoesNotExist()
    }

    @Test
    fun withMovementOffTheHeartStaysAMomentWithoutMoving() {
        val t = clock.time
        seed(FarmWorld(coins = 0, pens = listOf(Pen("sheep", t, adopted = t))))
        show(Settings(motion = Motion.NONE))
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithTag("farm-hearts").assertExists()
        // Well before the stay is over it is still there; well past it, it is gone.
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag("farm-hearts").assertExists()
        rule.mainClock.advanceTimeBy(3_000)
        rule.onNodeWithTag("farm-hearts").assertDoesNotExist()
    }

    @Test
    fun theAchievementsTabShowsWhatIsUnlockedAndWhatIsStillLocked() {
        val stars = Crop.TOMATO.stars
        seed(FarmWorld(coins = 0, stars = stars))
        show()
        rule.onNodeWithTag("farm-house").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-achievements").assertExists()
        // The tomato's stars are there: open. The mill needs more: locked, and it says how many are missing.
        rule.onNodeWithContentDescription("Tomato · Stars needed: $stars · Unlocked").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Mill · Stars needed: ${Building.MILL.stars} · Stars missing: ${Building.MILL.stars - stars}").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Lake net · Stars needed: ${Building.NET.stars} · Stars missing: ${Building.NET.stars - stars}").performScrollTo().assertExists()
    }

    @Test
    fun theAwardsListTheBiggerRecipesThatComeWithTheMillsUpgrades() {
        // Issue #111: one award per step of the mill, after the ones the stars open.
        seed(FarmWorld(coins = 0, stars = Building.MILL.stars, mill = Mill(), upgrades = FarmUpgrades(mill = 2)))
        show()
        rule.onNodeWithTag("farm-house").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("From the mill's upgrades").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Recipes with 2 ingredients · Comes with mill upgrade 1 of 4 · Unlocked").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Recipes with 3 ingredients · Comes with mill upgrade 2 of 4 · Unlocked").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Recipes with 4 ingredients · Comes with mill upgrade 3 of 4").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Recipes with 5 ingredients · Comes with mill upgrade 4 of 4").performScrollTo().assertExists()
    }

    @Test
    fun withoutTheMillItsAwardsSayToBuildItFirst() {
        seed(FarmWorld(coins = 0, stars = 0))
        show()
        rule.onNodeWithTag("farm-house").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Recipes with 2 ingredients · Comes with mill upgrade 1 of 4 · Build the mill first").performScrollTo().assertExists()
    }

    @Test
    fun withTheStarsButNoLakeTheNetSaysToBuildTheLakeFirst() {
        val net = Building.NET.stars
        val mill = Building.MILL.stars
        seed(FarmWorld(coins = 0, stars = net))
        show()
        rule.onNodeWithTag("farm-house").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Lake net · Stars needed: $net · Build the lake first").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Wheat · Stars needed: $mill · Build the mill first").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Mill · Stars needed: $mill · Unlocked").performScrollTo().assertExists()
    }

    // The buildings of the scene are buttons.

    private fun buildingTarget(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    @Test
    fun tappingTheHouseOpensTheAwardsOverTheSceneThenBackToTheFarm() {
        show()
        rule.onNodeWithTag("farm-house").assertContentDescriptionEquals("House, tap to see the awards").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-panel-achievements").assertExists()
        rule.onNodeWithTag("farm-achievements").assertExists()
        // The purse stays in sight over the window.
        rule.onNodeWithTag("farm-status").assertExists()
        rule.onNodeWithTag("farm-panel-close").assertTextEquals("Back to the farm").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-panel-achievements").assertDoesNotExist()
        rule.onNodeWithTag("farm-house").assertExists()
    }

    @Test
    fun tappingTheBarnOpensTheBarn() {
        seed(FarmWorld(coins = 0, barn = mapOf("egg" to 2)))
        show()
        rule.onNodeWithTag("farm-barn").assertContentDescriptionEquals("Barn, tap to open the barn").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-barn-egg").assertExists()
        rule.onNodeWithTag("farm-panel-barn").assertExists()
    }

    @Test
    fun tappingTheTruckOpensTheOrders() {
        show()
        rule.onNodeWithTag("farm-orders-truck").assertContentDescriptionEquals("Pickup truck, tap to see the orders").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-order-0").assertExists()
        rule.onNodeWithTag("farm-panel-orders").assertExists()
    }

    @Test
    fun aTapOnTheStoreAtTheEndOfTheLaneOpensTheShoppingList() {
        show()
        rule.onNodeWithTag("farm-shop").assertContentDescriptionEquals("Farm supply store, tap to buy beds, animals and buildings")
        tapOn("farm-shop")
        rule.onNodeWithTag("farm-shop-menu").assertExists()
        rule.onNodeWithTag("farm-buy-plot").assertExists()
        rule.onNodeWithTag("farm-buy-animal").assertExists()
        rule.onNodeWithTag("farm-build").assertExists()
    }

    @Test
    fun aTapOnTheBedNextToTheStoreIsTheBeds() {
        show()
        // The third bed (the last of the first row) stands next to the store: a tap on it sows, it does not shop.
        tapOn("farm-plot-2")
        rule.onNodeWithContentDescription("Lettuce · coins: 2 · 2 min").assertExists()
        assertTrue(rule.onAllNodesWithTag("farm-shop-menu").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theBuildingsAreAtLeast48DpToTouchAndATapOnTheirPictureReachesThem() {
        seed(FarmWorld(coins = 0, barn = mapOf("egg" to 2)))
        show()
        val dp = RuntimeEnvironment.getApplication().resources.displayMetrics.density
        for (tag in listOf("farm-house", "farm-barn", "farm-orders-truck", "farm-shop")) {
            val b = buildingTarget(tag)
            assertTrue("$tag ${b.width / dp} x ${b.height / dp} dp", b.width >= 48 * dp - 1 && b.height >= 48 * dp - 1)
        }
        // A tap on the scene near the barn's outer corner (not its middle) also opens it.
        val scene = buildingTarget("farm-scene")
        val barn = buildingTarget("farm-barn")
        rule.onNodeWithTag("farm-scene").performTouchInput { click(barn.bottomRight - Offset(6f, 6f) - scene.topLeft) }
        rule.waitForIdle()
        rule.onNodeWithTag("farm-barn-egg").assertExists()
    }
    /** Drags one finger on the scene from [from] (scene coordinates) by [by], in small steps. */
    private fun dragScene(from: Offset, by: Offset) {
        rule.onNodeWithTag("farm-scene").performTouchInput {
            down(from)
            repeat(8) { moveTo(from + by * ((it + 1) / 8f)) }
            up()
        }
        rule.waitForIdle()
    }

    /** A real tap (through the scene, not the screen reader's node) on the middle of [tag]. */
    private fun tapOn(tag: String) {
        val scene = buildingTarget("farm-scene")
        val target = buildingTarget(tag)
        assertTrue("$tag $target is on the screen $scene", scene.contains(target.center))
        rule.onNodeWithTag("farm-scene").performTouchInput { click(target.center - scene.topLeft) }
        rule.waitForIdle()
    }

    @Test
    fun plantWaterHarvestAndCollectStillHitTheRightBedAndAnimalAfterScrolling() {
        // Backlog item 29: eighteen beds and nine animals do not fit the screen; scrolled to the front left, the taps
        // still reach the bed and the animal under the finger.
        val t = clock.time
        seed(
            FarmWorld(
                coins = 100, stars = 120,
                plots = List(18) { Plot() },
                pens = List(9) { Pen(listOf("chicken", "cow", "sheep")[it % 3], if (it == 6) t - 25 * minute else t, adopted = t) },
                upgrades = FarmUpgrades(beds = 3, pens = 3),
            ),
        )
        show()
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("farm-plot-0")).fetchSemanticsNodes().isNotEmpty() }
        dragScene(Offset(300f, 500f), Offset(450f, -300f))
        rule.onNodeWithTag("zoom-home").assertExists()
        tapOn("farm-plot-15")
        rule.onNodeWithContentDescription("Lettuce · coins: 2 · 2 min").performClick()
        rule.waitForIdle()
        assertEquals("lettuce", stored().plots[15].crop)
        assertEquals(17, stored().plots.count { it.crop == null })
        tapOn("farm-plot-15")
        assertEquals(clock.time, stored().plots[15].wateredAt)
        clock.time += minute
        tapOn("farm-plot-15")
        assertEquals(2, stored().count(Item.LETTUCE))
        // The chicken at the front left lays: a tap takes its eggs, and no other animal is touched.
        tapOn("farm-pen-6")
        val after = stored()
        assertTrue(after.count(Item.EGG) > 0)
        assertTrue(after.pens.withIndex().all { (i, pen) -> i == 6 || pen.since == t })
        // Back home, the house still opens the awards with a real tap.
        rule.onNodeWithTag("zoom-home").performClick()
        rule.waitForIdle()
        tapOn("farm-house")
        rule.onNodeWithTag("farm-achievements").assertExists()
    }
}
