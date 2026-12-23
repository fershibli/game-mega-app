package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.Pace
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY
import io.github.fershibli.megagames.games.farm.FarmClock
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.LocalFarmClock
import io.github.fershibli.megagames.games.farm.Order
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A delivered order leaves as its own card, with a stamp, and the next order comes in as a new card
 * (not the same card changing what it says). The checks move the test clock by hand, so they do
 * not depend on how long the stamp and the movement take.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmOrderCardsUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    private val clock = object : FarmClock {
        override fun now() = 1_800_000_000_000L
    }

    /** Longer than the calmest stamp and the slowest movement together. */
    private val allTheWay = 10_000L

    private fun seed(world: FarmWorld) = WorldStore(app).run {
        save(FARM_WORLD_KEY, FarmWorld.serializer(), world.copy(version = FarmRules.SAVE_VERSION))
        flush()
    }

    private fun stored(): FarmWorld {
        val store = WorldStore(app)
        store.flush()
        return store.load(FARM_WORLD_KEY, FarmWorld.serializer())!!
    }

    private fun showOrders(settings: Settings = Settings()) {
        seed(
            FarmWorld(
                coins = 0, barn = mapOf("egg" to 2),
                orders = listOf(Order(mapOf("egg" to 2), 40), Order(mapOf("milk" to 9), 999), Order(mapOf("wool" to 9), 999)),
            ),
        )
        rule.setContent {
            CompositionLocalProvider(LocalFarmClock provides clock) {
                MegaGamesTheme(settings) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("farm-orders-truck")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("farm-orders-truck").performClick()
        rule.waitForIdle()
    }

    private fun count(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    private fun deliverFirst() {
        rule.onNodeWithTag("farm-deliver-0").performScrollTo().assertIsEnabled()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-deliver-0").performClick()
        rule.mainClock.advanceTimeBy(100)
    }

    @Test
    fun aDeliveredOrderShowsItsStampThenLeavesAndANewOrderComesIn() {
        showOrders()
        deliverFirst()
        // The order is delivered at once; its card stays for a moment with the stamp, and screen
        // readers hear only "Delivered" there.
        assertEquals(40, stored().coins)
        rule.onNodeWithTag("farm-order-done").assertContentDescriptionEquals("Delivered")
        // The note says a new order arrived (for screen readers too).
        assertTrue(rule.onAllNodes(hasText("A new order arrived.", substring = true)).fetchSemanticsNodes().isNotEmpty())
        // The two orders left took the first places; the new one is the third card.
        rule.onNodeWithTag("farm-order-0").assertExists()
        rule.onNodeWithTag("farm-order-2").assertExists()
        rule.mainClock.advanceTimeBy(allTheWay)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(0, count("farm-order-done"))
        assertEquals(FarmRules.ORDERS, count("farm-deliver-0") + count("farm-deliver-1") + count("farm-deliver-2"))
    }

    @Test
    fun withMovementOffTheStampStillShowsForAMomentAndTheCardsSwap() {
        showOrders(Settings(motion = Motion.NONE, pace = Pace.NORMAL))
        deliverFirst()
        rule.onNodeWithTag("farm-order-done").assertExists()
        rule.mainClock.advanceTimeBy(allTheWay)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(0, count("farm-order-done"))
        rule.onNodeWithTag("farm-order-2").performScrollTo().assertExists()
    }

    @Test
    fun anotherOrderSwapsTheCardWithoutAStampAndSaysANewOrderArrived() {
        showOrders()
        val before = stored()
        rule.onNodeWithTag("farm-skip-1").performScrollTo().assertIsEnabled()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("farm-skip-1").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertEquals(before.orders[0], stored().orders[0])
        assertEquals(0, count("farm-order-done"))
        assertTrue(rule.onAllNodes(hasText("A new order arrived.")).fetchSemanticsNodes().isNotEmpty())
        rule.mainClock.advanceTimeBy(allTheWay)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(0, count("farm-order-leaving"))
        rule.onNodeWithTag("farm-skip-1").assertExists()
    }
}
