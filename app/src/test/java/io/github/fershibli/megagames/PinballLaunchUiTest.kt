package io.github.fershibli.megagames

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.pinball.PinballGame
import io.github.fershibli.megagames.games.pinball.strengthColor
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Launch button shows over the middle of the table while the ball waits on the plunger and goes
 * away once it is launched; on Medium and Hard the strip under the score shows the strength.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class PinballLaunchUiTest {
    @get:Rule val rule = createComposeRule()

    private fun serve(difficulty: Difficulty) {
        val host = GameHost(GameId.PINBALL, difficulty, null, null) {}
        rule.setContent { MegaGamesTheme(Settings()) { PinballGame(host, Random(1)) } }
        // The game is set up off the main thread: wait for its serve button.
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("pinball-serve").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("pinball-serve").performClick()
        rule.waitForIdle()
    }

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun strengthPercent(): Int {
        val node = rule.onNodeWithTag("pinball-strength").fetchSemanticsNode()
        val text = node.config[SemanticsProperties.ContentDescription].single()
        return Regex("\\d+").findAll(text).last().value.toInt()
    }

    @Test
    fun launchButtonSitsOverTheMiddleOfTheTableAndGoesAwayOnceLaunched() {
        serve(Difficulty.EASY)
        val table = rule.onNodeWithTag("pinball-table").getBoundsInRoot()
        val button = rule.onNodeWithTag("pinball-launch").getBoundsInRoot()
        assertTrue("button $button inside table $table", button.left >= table.left && button.right <= table.right)
        assertTrue("button $button inside table $table", button.top >= table.top && button.bottom <= table.bottom)
        val tableMiddle = (table.left + table.right) / 2
        val buttonMiddle = (button.left + button.right) / 2
        assertTrue("button middle $buttonMiddle, table middle $tableMiddle", abs((buttonMiddle - tableMiddle).value) < 2f)
        assertTrue("button height ${button.height}", button.height >= 48.dp)
        // On Easy the strength is chosen for you: no bar.
        assertEquals(0, count("pinball-strength"))

        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("pinball-launch").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertEquals(0, count("pinball-launch"))
        // The table keeps its size: the button was only drawn over it.
        assertEquals(table, rule.onNodeWithTag("pinball-table").getBoundsInRoot())
        rule.mainClock.autoAdvance = true
    }

    @Test
    fun strengthBarFillsWhileTheButtonIsHeldOnHard() {
        serve(Difficulty.HARD)
        rule.mainClock.autoAdvance = false
        assertEquals(0, strengthPercent())
        val strip = rule.onNodeWithTag("pinball-news-strip").getBoundsInRoot()
        val bar = rule.onNodeWithTag("pinball-strength").getBoundsInRoot()
        assertTrue("bar $bar inside strip $strip", bar.top >= strip.top && bar.bottom <= strip.bottom)
        assertTrue("strip ${strip.bottom} over table", strip.bottom <= rule.onNodeWithTag("pinball-table").getBoundsInRoot().top)

        rule.onNodeWithTag("pinball-launch").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(600)
        val half = strengthPercent()
        assertTrue("strength $half after 0.6 s", half in 20..80)
        rule.mainClock.advanceTimeBy(1_200)
        assertEquals(100, strengthPercent())

        rule.onNodeWithTag("pinball-launch").performTouchInput { up() }
        rule.mainClock.advanceTimeBy(100)
        assertEquals(0, count("pinball-launch"))
        assertEquals(0, count("pinball-strength"))
        rule.mainClock.autoAdvance = true
    }

    @Test
    fun strengthGoesFromGreenToRed() {
        val weak = strengthColor(0f)
        val strong = strengthColor(1f)
        val middle = strengthColor(0.5f)
        assertTrue("weak $weak", weak.green > weak.red && weak.green > weak.blue)
        assertTrue("strong $strong", strong.red > strong.green && strong.red > strong.blue)
        // Halfway is yellow: as much red as green.
        assertTrue("middle $middle", abs(middle.red - middle.green) < 0.05f && middle.blue < middle.red)
    }
}
