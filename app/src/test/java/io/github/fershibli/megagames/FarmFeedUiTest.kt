package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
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
import io.github.fershibli.megagames.games.farm.Building
import io.github.fershibli.megagames.games.farm.FARM_WORLD_KEY
import io.github.fershibli.megagames.games.farm.FarmClock
import io.github.fershibli.megagames.games.farm.FarmFood
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.LocalFarmClock
import io.github.fershibli.megagames.games.farm.Mill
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

/** Feeding the animals and finding a secret recipe in the mill (backlog item 24), like a person would. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmFeedUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val t = 1_800_000_000_000L
    private val min = 60_000L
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

    private val hungryHen = Pen("chicken", t - 2 * 60 * min, adopted = t - 60 * min, fedUntil = t - 30 * min)

    @Test
    fun aHungryHenSaysWhatSheEatsAndATapFeedsHer() {
        seed(FarmWorld(coins = 0, stars = 8, plots = listOf(Plot("carrot", t)), pens = listOf(hungryHen), barn = mapOf("lettuce" to 2)))
        show()
        rule.onNodeWithTag("farm-pen-0").assertContentDescriptionContains("hungry, eats: Lettuce", substring = true)
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        // Her three eggs come in, she eats one lettuce and says when she eats next.
        val w = stored()
        assertEquals(1, w.barn["lettuce"])
        assertEquals(3, w.barn["egg"])
        assertEquals(t + FarmFood.FOOD_MINUTES * min, w.pens[0].fedUntil)
        rule.onNodeWithTag("farm-note", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("farm-pen-0").assertContentDescriptionContains("Chicken, 10 min", substring = true)
    }

    @Test
    fun withoutHerFoodTheTapSaysSoAndNothingIsLost() {
        seed(FarmWorld(coins = 0, stars = 8, plots = listOf(Plot("carrot", t)), pens = listOf(hungryHen), barn = mapOf("corn" to 2)))
        show()
        rule.onNodeWithTag("farm-pen-0").performClick()
        rule.waitForIdle()
        val w = stored()
        assertEquals(2, w.barn["corn"])
        assertEquals(3, w.barn["egg"])
        assertTrue(FarmRules.isHungry(w.pens[0], t))
        // Her hearts and the pat still count.
        assertEquals(1, w.pens[0].pats)
    }

    @Test
    fun collectAllFeedsTheHungryAnimals() {
        seed(FarmWorld(coins = 50, stars = 8, plots = listOf(Plot("lettuce", t - 10 * min)), pens = listOf(hungryHen)))
        show()
        rule.onNodeWithTag("farm-collect-all").assertIsEnabled().performClick()
        rule.waitForIdle()
        val w = stored()
        assertFalse(FarmRules.isHungry(w.pens[0], t))
        assertEquals(FarmRules.YIELD - 1, w.barn["lettuce"])
    }

    @Test
    fun aWrongMixUsesNothingAndTheRightOneFindsTheRecipe() {
        seed(FarmWorld(coins = 0, stars = Building.MILL.stars, plots = listOf(Plot("carrot", t)), mill = Mill(), barn = mapOf("milk" to 2, "egg" to 1)))
        show()
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill-secrets").assertTextEquals("Secret recipes found: 0 of 5")
        // The secret recipes are not listed, so their ingredients are never shown.
        rule.onNodeWithTag("farm-recipe-cheese").assertDoesNotExist()
        rule.onNodeWithTag("farm-mill-mix").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mix-grind").assertIsNotEnabled()
        // An egg alone makes nothing: nothing is used and it says so kindly.
        rule.onNodeWithTag("farm-mix-egg").assertIsOff().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mix-egg").assertIsOn()
        // The mill without upgrades mixes one ingredient: the milk can't be added too.
        rule.onNodeWithTag("farm-mix-milk").assertIsNotEnabled()
        rule.onNodeWithTag("farm-mix-grind").assertIsEnabled().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mix-result").assertTextContains("makes nothing", substring = true)
        assertEquals(mapOf("milk" to 2, "egg" to 1), stored().barn)
        assertEquals(0, FarmRules.millJobs(stored()))
        // Milk on its own is the first secret recipe.
        rule.onNodeWithTag("farm-mix-egg").performClick()
        rule.onNodeWithTag("farm-mix-milk").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mix-grind").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mix-result").assertTextEquals("Discovery! A new recipe: Cheese")
        val w = stored()
        assertEquals(listOf("cheese"), w.discovered)
        assertEquals(1, w.barn["milk"])
        assertEquals(1, FarmRules.millJobs(w))
        // Back in the mill's card the recipe is listed, with its ingredient, and the count went up.
        rule.onNodeWithTag("farm-mix-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill-secrets").assertTextEquals("Secret recipes found: 1 of 5")
        rule.onNodeWithTag("farm-recipe-cheese").performScrollTo()
        rule.onNodeWithTag("farm-recipe-cheese-have", useUnmergedTree = true).assertTextEquals("In the barn: 1")
    }

    @Test
    fun theFeedIsListedAndWaitsForAMillUpgrade() {
        seed(FarmWorld(coins = 0, stars = Building.MILL.stars, plots = listOf(Plot("carrot", t)), mill = Mill(), barn = mapOf("corn" to 2, "wheat" to 2)))
        show()
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-grind-chickenfeed").performScrollTo().assertIsNotEnabled().assertTextEquals("Needs a mill upgrade")
    }

    @Test
    fun withTheFirstMillUpgradeTheFeedIsGround() {
        seed(
            FarmWorld(
                coins = 0, stars = Building.MILL.stars, plots = listOf(Plot("carrot", t)), mill = Mill(), barn = mapOf("corn" to 2, "wheat" to 2),
                upgrades = FarmUpgrades(mill = 1),
            ),
        )
        show()
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-grind-chickenfeed").performScrollTo().assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(mapOf("corn" to 1, "wheat" to 1), stored().barn)
        assertEquals("chickenfeed", stored().mill!!.jobs.single().recipe)
    }
}
