package io.github.fershibli.megagames

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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
import io.github.fershibli.megagames.games.aquarium.AQUARIUM_WORLD_KEY
import io.github.fershibli.megagames.games.aquarium.AquariumClock
import io.github.fershibli.megagames.games.aquarium.AquariumRules
import io.github.fershibli.megagames.games.aquarium.AquariumWorld
import io.github.fershibli.megagames.games.aquarium.Decoration
import io.github.fershibli.megagames.games.aquarium.FishKind
import io.github.fershibli.megagames.games.aquarium.LocalAquariumClock
import io.github.fershibli.megagames.games.aquarium.Need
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

/** The aquarium like a person uses it: feed, clean, buy with pearls, and it is still there later. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class AquariumUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val hour = 3_600_000L

    /** A clock the test moves by hand. */
    private class FakeClock(var time: Long) : AquariumClock {
        override fun now() = time
    }

    private val clock = FakeClock(1_800_000_000_000L)

    private fun show() {
        rule.setContent {
            CompositionLocalProvider(LocalAquariumClock provides clock) {
                MegaGamesTheme(Settings()) { GameContent(GameId.AQUARIUM, GameHost(GameId.AQUARIUM, Difficulty.EASY, null, null) {}) }
            }
        }
        rule.waitForIdle()
    }

    private fun seed(world: AquariumWorld) = WorldStore(app).run {
        save(AQUARIUM_WORLD_KEY, AquariumWorld.serializer(), world)
        flush()
    }

    private fun stored(): AquariumWorld? {
        val store = WorldStore(app)
        store.flush()
        return store.load(AQUARIUM_WORLD_KEY, AquariumWorld.serializer())
    }

    /** The percentage read out for a bar, e.g. "Food: 45%" → 45. */
    private fun bar(need: Need): Int {
        val node = rule.onNodeWithTag("aquarium-need-${need.name.lowercase()}")
        val description = node.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
        return Regex("""(\d+)\s*%""").find(description)!!.groupValues[1].toInt()
    }

    @Test
    fun theFirstVisitFillsTheTankAndKeepsIt() {
        show()
        rule.onNodeWithText("Pearls: 10").assertIsDisplayed()
        assertEquals(60, bar(Need.FOOD))
        val world = stored()
        assertEquals(listOf(FishKind.GOLDFISH, FishKind.GUPPY), world?.swimmers)
        assertTrue(world!!.shows(Decoration.PLANT))
    }

    @Test
    fun feedingAndCleaningRaiseTheBarsFindPearlsAndAreSaved() {
        seed(AquariumRules.start(clock.time))
        clock.time += 30 * hour // food at the floor, the glass greener
        show()
        assertEquals(20, bar(Need.FOOD))
        rule.onNodeWithText("The fish would like some food.").assertIsDisplayed()

        rule.onNodeWithTag("aquarium-feed").performClick()
        rule.waitForIdle()
        assertEquals(55, bar(Need.FOOD))
        rule.onNodeWithText("Yum! Pearls found in the sand: 3.").assertIsDisplayed()

        rule.onNodeWithTag("aquarium-clean").performClick()
        rule.waitForIdle()
        assertEquals(100, bar(Need.CLEAN))
        rule.onNodeWithText("Pearls: 18").assertIsDisplayed()

        val saved = stored()!!
        assertEquals(55, AquariumRules.level(saved, Need.FOOD, clock.time))
        assertEquals(100, AquariumRules.level(saved, Need.CLEAN, clock.time))
        assertEquals(18, saved.pearls)
    }

    @Test
    fun buyingAsksFirstAndADearThingSaysKindlyThatMorePearlsAreNeeded() {
        seed(AquariumRules.start(clock.time).copy(pearls = 20))
        show()
        rule.onNodeWithTag("aquarium-decorate").performClick()
        rule.waitForIdle()

        // The castle costs 40: the window explains, and nothing is spent.
        rule.onNodeWithTag("aquarium-decoration:castle").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Price in pearls: 40. You have: 20.").assertIsDisplayed()
        rule.onNodeWithTag("aquarium-buy-cancel").performClick()
        rule.waitForIdle()
        assertEquals(20, stored()!!.pearls)

        // The rocks cost 10: a yes puts them on the sand.
        rule.onNodeWithTag("aquarium-decoration:rocks").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("aquarium-buy-confirm").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("New in the aquarium: Rocks").assertIsDisplayed()
        val world = stored()!!
        assertTrue(world.shows(Decoration.ROCKS))
        assertEquals(10, world.pearls)

        // Touching something bought puts it away, and it stays bought.
        rule.onNodeWithTag("aquarium-decoration:rocks").performScrollTo().performClick()
        rule.waitForIdle()
        val away = stored()!!
        assertTrue(away.owns(Decoration.ROCKS))
        assertFalse(away.shows(Decoration.ROCKS))
        assertEquals(10, away.pearls)
    }

    @Test
    fun aNewFishJoinsTheOthersAndCanNotBeBoughtTwice() {
        seed(AquariumRules.start(clock.time).copy(pearls = 30))
        show()
        rule.onNodeWithTag("aquarium-fish").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("aquarium-fish:neon").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("aquarium-buy-confirm").performClick()
        rule.waitForIdle()
        assertEquals(listOf(FishKind.GOLDFISH, FishKind.GUPPY, FishKind.NEON), stored()!!.swimmers)
        assertEquals(15, stored()!!.pearls)
        rule.onNodeWithTag("aquarium-fish:neon").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithTag("aquarium-fish:goldfish").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun reopeningFindsTheSameAquarium() {
        seed(AquariumRules.buy(AquariumRules.start(clock.time).copy(pearls = 60), FishKind.PUFFER))
        show()
        rule.onNodeWithText("Pearls: 15").assertIsDisplayed()
        assertEquals(3, stored()!!.swimmers.size)
    }
}
