package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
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
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.LocalFarmClock
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.Order
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.Plot
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A farm saved before the save had a version opens brought up to date (backlog item 21): nothing
 * is lost, and the animals it has not earned under the new star table come as special orders.
 * Real drawing (NATIVE) so the colour of the cards can be checked.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmSpecialOrderUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val minute = 60_000L
    private val clock = object : FarmClock {
        override fun now() = 1_800_000_000_000L
    }

    private fun seed(world: FarmWorld) = WorldStore(app).run {
        save(FARM_WORLD_KEY, FarmWorld.serializer(), world)
        flush()
    }

    private fun stored(): FarmWorld {
        val store = WorldStore(app)
        store.flush()
        return store.load(FARM_WORLD_KEY, FarmWorld.serializer())!!
    }

    private fun show() {
        rule.setContent {
            CompositionLocalProvider(LocalFarmClock provides clock) {
                MegaGamesTheme(Settings()) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("farm-plot-0")).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    /** An old save (version 0): 3 stars, two hens and a cow, a pumpkin growing and an old order. */
    private fun seedOldFarm() {
        val t = clock.now()
        seed(
            FarmWorld(
                coins = 50, stars = 3, plots = listOf(Plot("pumpkin", t - 10 * minute), Plot()), barn = mapOf("egg" to 1),
                pens = listOf(Pen("chicken", t, adopted = t - 24 * 60 * minute, pats = 12), Pen("chicken", t, adopted = t), Pen("cow", t, adopted = t, pats = 3)),
                orders = listOf(Order(mapOf("pumpkin" to 9), 400)),
            ),
        )
    }

    private fun openOrders() {
        rule.onNodeWithTag("farm-tab-orders").performClick()
        rule.waitForIdle()
    }

    @Test
    fun anOldFarmOpensWithItsAnimalsAsSpecialOrdersInTheirOwnColourWithoutAnotherOrder() {
        seedOldFarm()
        show()
        // Nothing was lost on the farm: the pumpkin still grows and the animals are there.
        rule.onNodeWithTag("farm-pen-2").assertExists()
        assertEquals("pumpkin", stored().plots[0].crop)
        assertEquals(FarmRules.SAVE_VERSION, stored().version)
        openOrders()
        // One special card per kind not earned yet (hens and the cow at 3 stars), each with a label, besides the usual three.
        rule.onNodeWithTag("farm-special-0").assertExists()
        rule.onNodeWithTag("farm-special-1").assertExists()
        rule.onNodeWithTag("farm-special-2").assertDoesNotExist()
        rule.onAllNodesWithText("Special order").assertCountEquals(2)
        rule.onNodeWithText("Chicken: 2").assertExists()
        rule.onNodeWithText("Cow: 1").assertExists()
        // The hearts are pictures (earned in colour, the rest in grey), read out in words.
        rule.onNodeWithTag("farm-special-hearts-0").assertContentDescriptionEquals("Affection: 1 of 5")
        rule.onNodeWithTag("farm-special-hearts-1").assertContentDescriptionEquals("Affection: 2 of 5")
        rule.onNode(hasText("Affection", substring = true) and hasAnyAncestor(hasTestTag("farm-special-0"))).assertDoesNotExist()
        rule.onNodeWithTag("farm-order-${FarmRules.ORDERS - 1}").performScrollTo().assertExists()
        // The old order is gone, and the special cards have no "Another order".
        rule.onNodeWithText("Pumpkin: 0 of 9").assertDoesNotExist()
        rule.onAllNodesWithText("Another order (3/3)").assertCountEquals(FarmRules.ORDERS)
        rule.onNode(hasText("Another order", substring = true) and hasAnyAncestor(hasTestTag("farm-special-0"))).assertDoesNotExist()
        rule.onNode(hasText("Another order", substring = true) and hasAnyAncestor(hasTestTag("farm-special-1"))).assertDoesNotExist()
        // A card of another colour than the usual ones.
        rule.onNodeWithTag("farm-special-0").performScrollTo()
        rule.waitForIdle()
        val special = rule.onNodeWithTag("farm-special-0").captureToImage().asAndroidBitmap()
        rule.onNodeWithTag("farm-order-0").performScrollTo()
        rule.waitForIdle()
        val usual = rule.onNodeWithTag("farm-order-0").captureToImage().asAndroidBitmap()
        assertNotEquals(usual.getPixel(usual.width / 2, 8), special.getPixel(special.width / 2, 8))
    }

    @Test
    fun theCardSaysDeliveringSellsTheAnimalsAndTheButtonSaysSell() {
        seedOldFarm()
        show()
        openOrders()
        rule.onAllNodesWithText("When you deliver, these animals go to the buyer.").assertCountEquals(2)
        rule.onAllNodesWithText("They stay on the farm", substring = true).assertCountEquals(0)
        rule.onNode(hasText("Sell") and hasAnyAncestor(hasTestTag("farm-special-0"))).assertExists()
        rule.onNode(hasText("Deliver") and hasAnyAncestor(hasTestTag("farm-special-0"))).assertDoesNotExist()
        // The usual orders keep their own button.
        rule.onNode(hasText("Deliver") and hasAnyAncestor(hasTestTag("farm-order-0"))).assertExists()
    }

    @Test
    fun deliveringASpecialOrderSellsTheAnimalsAndPays() {
        seedOldFarm()
        show()
        openOrders()
        val before = stored()
        val pay = before.specials[0].coins
        assertEquals(3, before.pens.size)
        rule.onNodeWithTag("farm-deliver-special-0").assertIsEnabled().performClick()
        rule.waitForIdle()
        val after = stored()
        assertEquals(before.coins + pay, after.coins)
        assertEquals(before.stars + 1, after.stars)
        // The two hens left the farm; the cow stayed.
        assertEquals(listOf("cow"), after.pens.map { it.animal })
        assertEquals(before.orders, after.orders)
        assertEquals(listOf("cow"), after.specials.map { it.animal })
        rule.onNodeWithText("The animals went to the buyer", substring = true).assertExists()
        rule.onNodeWithTag("farm-special-1").assertDoesNotExist()
        // Opening the farm again does not bring the delivered order or the animals back.
        assertEquals(after, FarmRules.migrate(after, clock.now()))
    }

    @Test
    fun aBuildingFromAnOldFarmIsShownAsAlreadyThereInTheAwards() {
        seed(FarmWorld(coins = 0, stars = 15, mill = Mill()))
        show()
        rule.onNodeWithTag("farm-tab-achievements").performClick()
        rule.waitForIdle()
        val mill = Building.MILL.stars
        rule.onNodeWithContentDescription("Mill · Stars needed: $mill · Already on your farm").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Wheat · Stars needed: $mill · Already on your farm").performScrollTo().assertExists()
    }
}
