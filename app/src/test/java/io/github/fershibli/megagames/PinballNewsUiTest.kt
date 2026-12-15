package io.github.fershibli.megagames

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.pinball.NewsStrip
import io.github.fershibli.megagames.games.pinball.Pinball
import io.github.fershibli.megagames.games.pinball.PinballGame
import io.github.fershibli.megagames.games.pinball.PinballState
import io.github.fershibli.megagames.games.pinball.Table
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The table's news (all the stars, the lanes, the targets) shows in a strip under the score panel,
 * never over the table where the ball keeps rolling, and the strip never changes the table's size.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class PinballNewsUiTest {
    @get:Rule val rule = createComposeRule()

    private var news by mutableStateOf<String?>(null)

    private fun stripHeightWithAndWithoutNews(settings: Settings) {
        rule.setContent { MegaGamesTheme(settings) { Box { NewsStrip(news, Modifier.testTag("strip")) } } }
        val empty = rule.onNodeWithTag("strip").getBoundsInRoot().height
        for (next in listOf(
            "All four stars! Bonus +500.",
            "Three lanes lit! Points ×2 until this ball is lost.",
            "Три дорожки горят! Очки ×2, пока этот шарик в игре, и ещё немного длинного текста.",
        )) {
            news = next
            rule.waitForIdle()
            assertEquals(next, empty, rule.onNodeWithTag("strip").getBoundsInRoot().height)
        }
        news = null
        rule.waitForIdle()
        assertEquals(empty, rule.onNodeWithTag("strip").getBoundsInRoot().height)
        assertEquals(0, rule.onAllNodesWithTag("pinball-news").fetchSemanticsNodes().size)
    }

    @Test fun stripKeepsItsHeightAtNormalTextSize() = stripHeightWithAndWithoutNews(Settings())

    @Test fun stripKeepsItsHeightAtTheLargestTextSize() = stripHeightWithAndWithoutNews(Settings(fontScale = Settings.SCALE_MAX))

    @Test
    fun newsIsAnnouncedPolitely() {
        rule.setContent { MegaGamesTheme(Settings()) { NewsStrip("All four stars! Bonus +500.") } }
        rule.onNodeWithTag("pinball-news")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(hasText("All four stars! Bonus +500."))
    }

    @Test
    fun allFourStarsShowUnderTheScoreAndNotOverTheTable() {
        var table: Table? = null
        val state = PinballState(Difficulty.EASY, stars = listOf(true, true, true, false), served = 1)
        val host = GameHost(GameId.PINBALL, Difficulty.EASY, AppJson.encodeToJsonElement(PinballState.serializer(), state), null) {}
        rule.setContent { MegaGamesTheme(Settings()) { PinballGame(host, Random(1), onTable = { table = it }) } }
        // The game is set up off the main thread: wait for its serve button.
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("pinball-serve").fetchSemanticsNodes().isNotEmpty() }
        val before = rule.onNodeWithTag("pinball-table").getBoundsInRoot()

        rule.onNodeWithTag("pinball-serve").performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("pinball-launch").performClick()
        // Roll the ball straight onto the fourth star.
        val t = checkNotNull(table)
        val (sx, sy) = Pinball.stars[3]
        t.x = sx
        t.y = sy
        t.vx = 0f
        t.vy = 0.05f
        rule.mainClock.advanceTimeBy(100)

        val stars = hasText("All four stars", substring = true)
        rule.onNodeWithTag("pinball-news").assert(stars)
        // Only in the strip: nothing over the table says it.
        assertEquals(1, rule.onAllNodes(stars).fetchSemanticsNodes().size)
        val strip = rule.onNodeWithTag("pinball-news").getBoundsInRoot()
        val after = rule.onNodeWithTag("pinball-table").getBoundsInRoot()
        assertTrue("strip ${strip.bottom} over table ${after.top}", strip.bottom <= after.top)
        assertEquals(before, after)

        // The news goes away by itself after a few seconds.
        rule.mainClock.advanceTimeBy(10_000)
        assertEquals(0, rule.onAllNodes(stars).fetchSemanticsNodes().size)
        rule.mainClock.autoAdvance = true
    }
}
