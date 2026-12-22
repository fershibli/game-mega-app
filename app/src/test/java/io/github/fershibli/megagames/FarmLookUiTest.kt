package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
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
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.Plot
import io.github.fershibli.megagames.games.farm.UpgradeTrack
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The buildings in their grown pictures stay buttons: big enough, and each one still opens what it opened (backlog item 27). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FarmLookUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    private val clock = object : FarmClock {
        override fun now() = 1_800_000_000_000L
    }

    /** A farm with everything built, every upgrade at [tier] and something in the barn, the paddock and the orders. */
    private fun seed(tier: Int) {
        val ups = UpgradeTrack.entries.fold(FarmUpgrades()) { u, t -> t.steps.take((0..t.steps.size).first { it * 4 / t.steps.size >= tier }).fold(u) { acc, s -> acc.with(s) } }
        val now = clock.now()
        val world = FarmRules.fillOrders(
            FarmWorld(
                coins = 500, stars = Building.NET.stars + 20,
                plots = List(6) { Plot() }, pens = listOf(Pen("chicken", now), Pen("cow", now)),
                barn = mapOf("egg" to 3), mill = Mill(), lake = Lake(FarmRules.BAITS, now, net = now), upgrades = ups,
            ),
        )
        WorldStore(app).run {
            save(FARM_WORLD_KEY, FarmWorld.serializer(), world.copy(version = FarmRules.SAVE_VERSION))
            flush()
        }
        rule.setContent {
            CompositionLocalProvider(LocalFarmClock provides clock) {
                MegaGamesTheme(Settings()) { GameContent(GameId.FARM, GameHost(GameId.FARM, Difficulty.EASY, null, null) {}) }
            }
        }
        rule.waitForIdle()
    }

    private fun everyBuildingIsABigEnoughButton() {
        for (tag in listOf("farm-house", "farm-barn", "farm-orders-truck", "farm-mill", "farm-lake")) {
            rule.onNodeWithTag(tag).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun theFirstPicturesAreBigEnoughButtonsAndOpenWhatTheyAlwaysDid() = tapEverything(0)

    @Test
    fun theGrownPicturesAreBigEnoughButtonsAndOpenWhatTheyAlwaysDid() = tapEverything(4)

    private fun tapEverything(tier: Int) {
        seed(tier)
        everyBuildingIsABigEnoughButton()
        rule.onNodeWithTag("farm-house").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-achievements").assertExists()
        rule.onNodeWithTag("farm-panel-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-orders-truck").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-order-0").assertExists()
        rule.onNodeWithTag("farm-panel-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-barn").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-barn-egg").assertExists()
        rule.onNodeWithTag("farm-panel-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("farm-mill-card").assertExists()
    }
}
