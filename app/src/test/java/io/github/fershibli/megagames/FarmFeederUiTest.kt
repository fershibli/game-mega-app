package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY
import io.github.fershibli.megagames.games.farm.FarmClock
import io.github.fershibli.megagames.games.farm.FarmProgress
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgradeValues
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.LocalFarmClock
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.Plot
import io.github.fershibli.megagames.games.farm.UpgradeTrack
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

/** The automatic feeder in the paddock, like a person would use it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmFeederUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val t = 1_800_000_000_000L
    private val min = 60_000L
    private val hour = 60 * min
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
            CompositionLocalProvider(LocalFarmClock provides clock) {
                MegaGamesTheme(Settings()) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("farm-plot-0")).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    /** A hen hungry for an hour with half an egg made, a cow fed for hours, lettuce and corn in the barn. */
    private fun farm(coins: Int = 0, feeder: Boolean = true, feederFood: Map<String, Int> = emptyMap()) = FarmWorld(
        coins = coins, stars = FarmProgress.SHEEP_STARS, plots = listOf(Plot("carrot", t)),
        pens = listOf(
            Pen("chicken", t - hour - 5 * min, adopted = t - 5 * hour, fedUntil = t - hour),
            Pen("cow", t - 10 * min, adopted = t - 5 * hour, fedUntil = t + 3 * hour),
        ),
        barn = mapOf("lettuce" to 5, "corn" to 2),
        upgrades = FarmUpgrades(feeder = if (feeder) 1 else 0), feeder = feederFood,
    )

    @Test
    fun theFeederIsBoughtInTheBuildListAndStandsInThePaddock() {
        seed(farm(coins = UpgradeTrack.FEEDER.cost(0) + 25, feeder = false))
        show()
        rule.onNodeWithTag("farm-feeder").assertDoesNotExist()
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-build").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-upgrade-feeder").performScrollTo()
        rule.onNodeWithTag("farm-upgrade-feeder-next", useUnmergedTree = true).assertTextEquals("Next: Room in the feeder: ${FarmUpgradeValues.FEEDER_PORTIONS}")
        rule.onNodeWithTag("farm-upgrade-feeder").performClick()
        rule.waitForIdle()
        val w = stored()
        assertEquals(1, w.upgrades.feeder)
        assertEquals(25, w.coins)
        assertEquals(mapOf("lettuce" to 5, "corn" to 2), w.barn)
        // Bought once, it leaves the list.
        rule.onNodeWithTag("farm-upgrade-feeder").assertDoesNotExist()
    }

    @Test
    fun foodPutInTheFeederFeedsTheHungryHenAtOnceAndTheRestWaits() {
        seed(farm())
        show()
        rule.onNodeWithTag("farm-feeder").assertContentDescriptionContains("Feeder", substring = true)
            .assertContentDescriptionContains("In the feeder: 0 of ${FarmUpgradeValues.FEEDER_PORTIONS}", substring = true)
        rule.onNodeWithTag("farm-feeder").performClick()
        rule.waitForIdle()
        // The foods of the hen and of the cow, crop first; nothing else from the barn.
        rule.onNodeWithTag("farm-feeder-lettuce").assertExists()
        rule.onNodeWithTag("farm-feeder-chickenfeed").assertExists()
        rule.onNodeWithTag("farm-feeder-corn").assertExists()
        rule.onNodeWithTag("farm-feeder-sheepfeed").assertDoesNotExist()
        rule.onNodeWithTag("farm-feeder-take-lettuce").assertIsNotEnabled()
        rule.onNodeWithTag("farm-feeder-put-chickenfeed").assertIsNotEnabled()
        // One lettuce: the hungry hen eats it at once.
        rule.onNodeWithTag("farm-feeder-put-lettuce").performScrollTo().performClick()
        rule.waitForIdle()
        var w = stored()
        assertFalse(FarmRules.isHungry(w.pens[0], t))
        assertEquals(t + 4 * hour, w.pens[0].fedUntil)
        assertEquals(4, w.count(io.github.fershibli.megagames.games.farm.Item.LETTUCE))
        assertEquals(emptyMap<String, Int>(), w.feeder)
        // All the rest: it waits for the next meal.
        rule.onNodeWithTag("farm-feeder-all-lettuce").performScrollTo().performClick()
        rule.waitForIdle()
        w = stored()
        assertEquals(mapOf("lettuce" to 4), w.feeder)
        assertFalse(w.barn.containsKey("lettuce"))
        rule.onNodeWithTag("farm-feeder-count-lettuce").assertTextEquals("In the feeder: 4 · In the barn: 0")
        rule.onNodeWithTag("farm-feeder-room").assertTextEquals("In the feeder: 4 of ${FarmUpgradeValues.FEEDER_PORTIONS}")
        // One back to the barn.
        rule.onNodeWithTag("farm-feeder-take-lettuce").performScrollTo().assertIsEnabled().performClick()
        rule.waitForIdle()
        w = stored()
        assertEquals(mapOf("lettuce" to 3), w.feeder)
        assertEquals(1, w.barn["lettuce"])
        rule.onNodeWithTag("farm-feeder-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-feeder-list").assertDoesNotExist()
    }

    @Test
    fun theFeederCanBeOpenedFromTheBuyMenuToo() {
        seed(farm(feederFood = mapOf("corn" to 2)))
        show()
        rule.onNodeWithTag("farm-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-shop-feeder").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-feeder-list").assertExists()
        rule.onNodeWithTag("farm-feeder-room").assertTextEquals("In the feeder: 2 of ${FarmUpgradeValues.FEEDER_PORTIONS}")
    }

    @Test
    fun aTapOnTheCowBesideTheTroughStillTapsTheCow() {
        // Three animals: the cow stands third, beside the trough.
        seed(farm().let { it.copy(pens = it.pens + Pen("cow", t - 10 * min, adopted = t - 5 * hour, fedUntil = t + 3 * hour)) })
        show()
        rule.onNodeWithTag("farm-pen-2").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-feeder-list").assertDoesNotExist()
    }

    @Test
    fun aFullHungryHenCollectedEatsFromTheFeederAndSaysSo() {
        // Three eggs waiting since her meal ran out, and lettuce in the feeder.
        seed(farm(feederFood = mapOf("lettuce" to 2)).let { it.copy(pens = listOf(it.pens[0].copy(since = t - 5 * hour)) + it.pens.drop(1)) })
        show()
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        val w = stored()
        assertEquals(3, w.count(io.github.fershibli.megagames.games.farm.Item.EGG))
        assertEquals(1, w.inFeeder(io.github.fershibli.megagames.games.farm.Item.LETTUCE))
        assertEquals(5, w.count(io.github.fershibli.megagames.games.farm.Item.LETTUCE))
        assertEquals(t + 4 * hour, w.pens[0].fedUntil)
        assertTrue(rule.onAllNodes(hasText("Chicken, ate from the feeder: Lettuce", substring = true)).fetchSemanticsNodes().isNotEmpty())
    }
}
