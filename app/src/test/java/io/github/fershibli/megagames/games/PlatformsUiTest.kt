package io.github.fershibli.megagames.games

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.platforms.Platforms
import io.github.fershibli.megagames.games.platforms.PlatformsState
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Walks the lesson's stage (flat ground, a pond two squares wide, a flag) by holding the right arm
 * of the cross and pressing Jump, stepping the test clock by hand: each tick of the game is 33 ms.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class PlatformsUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    private fun saved(store: SaveStore, until: (PlatformsState) -> Boolean): PlatformsState? {
        var s: PlatformsState? = null
        for (attempt in 0 until 100) {
            store.flush()
            s = store.load()?.let { AppJson.decodeFromJsonElement(PlatformsState.serializer(), it.state) }
            if (s != null && until(s)) break
            Thread.sleep(20)
        }
        return s
    }

    private fun open(store: SaveStore) {
        val start = Platforms.newGame(Difficulty.EASY, 1).copy(lesson = true)
        val host = GameHost(GameId.PLATFORMS, Difficulty.EASY, AppJson.encodeToJsonElement(PlatformsState.serializer(), start), store) {}
        rule.mainClock.autoAdvance = false
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.PLATFORMS, host) } }
        repeat(100) { if (rule.onAllNodes(hasTestTag("platforms-board")).fetchSemanticsNodes().isEmpty()) rule.mainClock.advanceTimeBy(100) }
        rule.waitForIdle()
    }

    private fun advance(millis: Long) {
        rule.mainClock.advanceTimeBy(millis)
        rule.waitForIdle()
    }

    @Test
    fun holdingTheRightArmWalksIntoThePondAndTheSplashCostsAHeart() {
        val store = SaveStore(app).apply { clear() }
        open(store)
        rule.onNodeWithText("Ready when you are").assertExists()
        rule.onNodeWithContentDescription("Hearts: 5 of 5").assertExists()

        // Holding the arm starts the game and walks the cat to the pond, which it can't cross walking.
        rule.onNodeWithTag("platforms-right").performTouchInput { down(center) }
        rule.waitForIdle()
        repeat(60) { if (rule.onAllNodes(hasContentDescription("Hearts: 4 of 5")).fetchSemanticsNodes().isEmpty()) advance(100) }
        rule.onNodeWithText("Splash! Back to the flag.").assertExists()
        rule.onNodeWithContentDescription("Hearts: 4 of 5").assertExists()
        rule.onNodeWithTag("platforms-right").performTouchInput { up() }
        assertEquals(4, saved(store) { it.hearts == 4 }!!.hearts)

        // After the fright the game goes on; Pause stops it.
        advance(3_000)
        rule.onNodeWithTag("platforms-pause").performClick()
        advance(100)
        rule.onNodeWithText("Paused. Take your time.").assertExists()
        store.clear()
    }

    @Test
    fun jumpingAtTheEdgeCrossesThePondAndTheFlagKeepsThePlace() {
        val store = SaveStore(app).apply { clear() }
        open(store)
        rule.onNodeWithTag("platforms-right").performTouchInput { down(center) }
        rule.waitForIdle()
        // At the edge of the pond (about 2 seconds of walking), a press of Jump.
        advance(2_200)
        rule.onNodeWithTag("platforms-jump").performTouchInput { down(1, center) }
        advance(100)
        rule.onNodeWithTag("platforms-jump").performTouchInput { up(1) }
        // Across, then on to the flag.
        advance(3_500)
        rule.onNodeWithTag("platforms-right").performTouchInput { up() }
        advance(100)
        val after = saved(store) { it.checkpoint == Platforms.LESSON_FLAG }!!
        assertEquals(Platforms.LESSON_FLAG, after.checkpoint)
        assertEquals(5, after.hearts)
        assertFalse(after.over)
        rule.onNodeWithText("A flag! Your place is kept here.").assertExists()
        store.clear()
    }
}
