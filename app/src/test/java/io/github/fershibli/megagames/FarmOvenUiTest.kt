package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.LocalFarmClock
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.MillJob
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

/** The wood-fired oven next to the mill (backlog item 32), like a person would use it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmOvenUiTest {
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

    /** A farm with the mill upgraded once, the cheese and the pudding found and their ingredients in the barn. */
    private fun farm(coins: Int, oven: Boolean = false, jobs: List<MillJob> = emptyList()) = FarmWorld(
        coins = coins, stars = Building.MILL.stars, plots = listOf(Plot("carrot", t)), mill = Mill(jobs),
        barn = mapOf("milk" to 2, "egg" to 1), discovered = listOf("cheese", "pudding"),
        upgrades = FarmUpgrades(mill = 1, oven = if (oven) 1 else 0),
    )

    @Test
    fun thePuddingWaitsForTheOvenAndTheOvenIsBoughtOnTheMillsCard() {
        seed(farm(coins = UpgradeTrack.OVEN.cost(0) + 40))
        show()
        // No oven yet: nothing stands next to the mill.
        rule.onNodeWithTag("farm-oven").assertDoesNotExist()
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        // The pudding stays listed, found, and its button says what it waits for; the cheese is ground as before.
        rule.onNodeWithTag("farm-grind-pudding").performScrollTo().assertIsNotEnabled().assertTextEquals("Needs the wood-fired oven")
        rule.onNodeWithTag("farm-grind-cheese").performScrollTo().assertIsEnabled().assertTextEquals("Grind")
        // The oven is the mill's own upgrade, at the end of its card.
        rule.onNodeWithTag("farm-upgrade-oven").performScrollTo().performClick()
        rule.waitForIdle()
        val w = stored()
        assertEquals(1, w.upgrades.oven)
        assertEquals(40, w.coins)
        assertEquals(mapOf("milk" to 2, "egg" to 1), w.barn)
        // Now the pudding is baked: the button says Bake, and a tap puts it in the queue.
        rule.onNodeWithTag("farm-grind-pudding").performScrollTo().assertIsEnabled().assertTextEquals("Bake").performClick()
        rule.waitForIdle()
        assertEquals("pudding", stored().mill!!.jobs.single().recipe)
        assertEquals(mapOf("milk" to 1), stored().barn)
        rule.onNodeWithTag("farm-mill-status").assertTextEquals("Baking: Pudding · 20 min")
    }

    @Test
    fun theOvenStandsNextToTheMillAndATapOpensTheMillsCard() {
        seed(farm(coins = 0, oven = true, jobs = listOf(MillJob("pudding", t - 5 * min))))
        show()
        rule.onNodeWithTag("farm-oven").assertContentDescriptionContains("Wood-fired oven", substring = true)
            .assertContentDescriptionContains("Baking: Pudding", substring = true)
            .performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill-card").assertExists()
        assertTrue(FarmRules.ovenBaking(stored(), t))
    }

    @Test
    fun aMixOfThePuddingBeforeTheOvenFindsItAndUsesNothing() {
        seed(farm(coins = 0).copy(discovered = listOf("cheese")))
        show()
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill-mix").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mix-milk").performClick()
        rule.onNodeWithTag("farm-mix-egg").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mix-grind").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mix-result")
            .assertTextEquals("Discovery! A new recipe: Pudding. It needs the wood-fired oven to bake: nothing was used.")
        val w = stored()
        assertEquals(listOf("cheese", "pudding"), w.discovered)
        assertEquals(mapOf("milk" to 2, "egg" to 1), w.barn)
        assertEquals(0, FarmRules.millJobs(w))
    }
}
