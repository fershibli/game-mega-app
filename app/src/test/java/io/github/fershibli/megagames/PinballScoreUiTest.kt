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
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.pinball.PinballState
import io.github.fershibli.megagames.games.pinball.ScoreInfo
import io.github.fershibli.megagames.games.pinball.ScorePanel
import io.github.fershibli.megagames.games.pinball.groupDigits
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The score panel over the pinball table: its height is the same whatever the score is, so the
 * table never resizes while playing; the record is not in it, only a trophy once it is passed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class PinballScoreUiTest {
    @get:Rule val rule = createComposeRule()

    private var info by mutableStateOf(ScoreInfo(0, 5, false, false))
    private var host by mutableStateOf(host(0, 0))

    private fun host(score: Int, record: Int, multiplier: Int = 1): GameHost {
        val state = PinballState(Difficulty.EASY, score = score, recordToBeat = record, multiplier = multiplier, served = 1)
        return GameHost(GameId.PINBALL, Difficulty.EASY, AppJson.encodeToJsonElement(PinballState.serializer(), state), null) {}
    }

    private fun panelHeightAcrossScores(settings: Settings) {
        rule.setContent { MegaGamesTheme(settings) { Box { ScorePanel(info, Modifier.testTag("score")) } } }
        val first = rule.onNodeWithTag("score").getBoundsInRoot().height
        for (next in listOf(
            ScoreInfo(155, 4, false, false),
            ScoreInfo(12_345, 3, true, false),
            ScoreInfo(987_654, 3, true, true),
            ScoreInfo(9_876_543, 1, true, true),
            ScoreInfo(Int.MAX_VALUE, 1, true, true),
        )) {
            info = next
            rule.waitForIdle()
            assertEquals("score ${next.score}", first, rule.onNodeWithTag("score").getBoundsInRoot().height)
        }
        info = ScoreInfo(0, 5, false, false)
        rule.waitForIdle()
        assertEquals(first, rule.onNodeWithTag("score").getBoundsInRoot().height)
    }

    @Test fun panelKeepsItsHeightAtNormalTextSize() = panelHeightAcrossScores(Settings())

    @Test fun panelKeepsItsHeightAtTheLargestTextSize() = panelHeightAcrossScores(Settings(fontScale = Settings.SCALE_MAX))

    @Test
    fun tableAndPanelDoNotResizeBetweenZeroAndAHugeScore() {
        rule.setContent { MegaGamesTheme(Settings(fontScale = Settings.SCALE_MAX)) { GameContent(GameId.PINBALL, host) } }
        waitForPoints(0)
        val panel = rule.onNodeWithTag("pinball-status").getBoundsInRoot().height
        val table = rule.onNodeWithTag("pinball-table").getBoundsInRoot().height
        host = host(9_876_543, 9_000_000, multiplier = 2)
        waitForPoints(9_876_543)
        assertEquals(panel, rule.onNodeWithTag("pinball-status").getBoundsInRoot().height)
        assertEquals(table, rule.onNodeWithTag("pinball-table").getBoundsInRoot().height)
    }

    @Test
    fun trophyShowsOnlyOnceThePreviousRecordIsPassed() {
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.PINBALL, host) } }
        // No record yet: nothing to pass.
        host = host(50, 0)
        waitForPoints(50)
        assertNoTrophy()
        host = host(99, 100)
        waitForPoints(99)
        assertNoTrophy()
        // Equal is not passing it.
        host = host(100, 100)
        waitForPoints(100)
        assertNoTrophy()
        host = host(101, 100)
        waitForPoints(101)
        rule.onNodeWithTag("pinball-trophy").assertContentDescriptionEquals("New best")
        // The previous record itself is never on the panel.
        assertEquals(0, rule.onAllNodes(hasText("Best", substring = true)).fetchSemanticsNodes().size)
        assertEquals(0, rule.onAllNodes(hasContentDescription("Best", substring = true)).fetchSemanticsNodes().size)
    }

    @Test
    fun trophyIsAnnouncedPolitely() {
        rule.setContent { MegaGamesTheme(Settings()) { ScorePanel(ScoreInfo(5, 3, true, false), Modifier) } }
        rule.onNodeWithTag("pinball-trophy")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assertContentDescriptionEquals("New best")
    }

    @Test
    fun everyIconWithItsNumberHasAFullDescription() {
        rule.setContent { MegaGamesTheme(Settings()) { ScorePanel(ScoreInfo(9_876_543, 3, true, true), Modifier) } }
        rule.onNodeWithTag("pinball-points").assertContentDescriptionEquals("Points: 9\u202f876\u202f543")
        rule.onNodeWithTag("pinball-balls").assertContentDescriptionEquals("Balls left: 3")
        rule.onNodeWithTag("pinball-double").assertContentDescriptionEquals("Double points")
        rule.onNodeWithTag("pinball-trophy").assertContentDescriptionEquals("New best")
    }

    @Test
    fun theScoreIsGroupedByThreeDigits() {
        assertEquals("0", groupDigits(0))
        assertEquals("155", groupDigits(155))
        assertEquals("12 345", groupDigits(12_345))
        assertEquals("987 654", groupDigits(987_654))
        assertEquals("9 876 543", groupDigits(9_876_543))
        assertEquals("-12 345", groupDigits(-12_345))
    }

    private fun waitForPoints(score: Int) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasContentDescription("Points: ${groupDigits(score)}")).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun assertNoTrophy() = assertEquals(0, rule.onAllNodesWithTag("pinball-trophy").fetchSemanticsNodes().size)
}
