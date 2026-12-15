package io.github.fershibli.megagames

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.NameScroll
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.ui.screens.HomeScreen
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The game names on the home screen: on a strip by default, on one line, cut with "…" when long. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class HomeNamesTest {
    @get:Rule val rule = createComposeRule()

    private fun names() = rule.onAllNodes(hasTestTag("game-name"), useUnmergedTree = true)

    private fun layout(node: SemanticsNodeInteraction): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.first()
    }

    @Test
    fun namesAreShownByDefaultOnOneLine() {
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.ENGLISH)) { HomeScreen({}, {}) } }
        rule.waitForIdle()
        assertTrue(names().fetchSemanticsNodes().size >= 4)
        val solitaire = rule.onNode(hasTestTag("game-name") and hasText("Solitaire"), useUnmergedTree = true)
        assertEquals(1, layout(solitaire).lineCount)
        assertFalse(layout(solitaire).isLineEllipsized(0))
        // TalkBack reads the name from the picture only, not twice.
        assertTrue(solitaire.fetchSemanticsNode().parent!!.config.getOrNull(SemanticsProperties.HideFromAccessibility) != null)
    }

    @Test
    fun aLongNameEndsInAnEllipsis() {
        // Russian has the longest names; with big text, "Пасьянс «Косынка»" does not fit.
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.RUSSIAN, fontScale = 1.6f)) { HomeScreen({}, {}) } }
        rule.waitForIdle()
        val long = rule.onNode(hasTestTag("game-name") and hasText("Пасьянс «Косынка»"), useUnmergedTree = true)
        val text = layout(long)
        assertEquals(1, text.lineCount)
        assertTrue(text.isLineEllipsized(0))
    }

    @Test
    fun tapAndHoldScrollsTheWholeNameOnce() {
        rule.mainClock.autoAdvance = false
        var opened = false
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.RUSSIAN, fontScale = 1.6f)) { HomeScreen({ opened = true }, {}) } }
        rule.mainClock.advanceTimeBy(500)
        val name = "Пасьянс «Косынка»"
        fun strip() = rule.onNode(hasTestTag("game-name") and hasText(name), useUnmergedTree = true)
        assertTrue(layout(strip()).isLineEllipsized(0))
        rule.onNodeWithContentDescription(name).performTouchInput { longClick() }
        rule.mainClock.advanceTimeBy(300)
        // While it scrolls, the whole name is laid out on one line, with no "…".
        assertFalse(layout(strip()).isLineEllipsized(0))
        assertTrue(layout(strip()).size.width > strip().fetchSemanticsNode().parent!!.size.width)
        // Once it is back at its start, it ends in "…" again; holding never opens the game.
        rule.mainClock.advanceTimeBy(20_000)
        assertTrue(layout(strip()).isLineEllipsized(0))
        assertFalse(opened)
    }

    /** The strips whose name is scrolling now: laid out wider than the strip, with no "…". */
    private fun scrolling(): List<SemanticsNode> = names().fetchSemanticsNodes().filter { node ->
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        results.first().size.width > node.parent!!.size.width + 1 && !results.first().isLineEllipsized(0)
    }

    private fun bigRussian(scroll: NameScroll, motion: Motion = Motion.FULL) =
        Settings(language = AppLanguage.RUSSIAN, fontScale = 1.6f, nameScroll = scroll, motion = motion)

    @Test
    fun alwaysScrollsTheLongNamesOneAtATimeInReadingOrder() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MegaGamesTheme(bigRussian(NameScroll.ALWAYS)) { HomeScreen({}, {}) } }
        val seen = mutableListOf<Pair<Float, Float>>()
        repeat(240) {
            rule.mainClock.advanceTimeBy(250)
            val now = scrolling()
            assertTrue("${now.size} names scrolling at once", now.size <= 1)
            now.firstOrNull()?.boundsInRoot?.let { b -> if (seen.lastOrNull() != b.top to b.left) seen += b.top to b.left }
        }
        assertTrue("names scrolled: $seen", seen.size >= 2)
        // Each round goes row by row, left to right, and then starts again from the top.
        val again = seen.drop(1).indexOf(seen.first())
        val round = if (again < 0) seen else seen.take(again + 1)
        assertTrue("a second round came: $seen", again > 0)
        assertEquals(round.sortedWith(compareBy({ it.first }, { it.second })), round)
    }

    @Test
    fun afterScrollingWaitsForTheListToMoveAndStop() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MegaGamesTheme(bigRussian(NameScroll.AFTER_SCROLL)) { HomeScreen({}, {}) } }
        repeat(20) {
            rule.mainClock.advanceTimeBy(250)
            assertTrue("nothing scrolls before the list moves", scrolling().isEmpty())
        }
        rule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        var most = 0
        var any = false
        repeat(120) {
            rule.mainClock.advanceTimeBy(250)
            val now = scrolling().size
            most = maxOf(most, now)
            if (now > 0) any = true
        }
        assertTrue(any)
        assertEquals(1, most)
        // One round per stop: afterwards the screen is still.
        rule.mainClock.advanceTimeBy(60_000)
        repeat(20) {
            rule.mainClock.advanceTimeBy(250)
            assertTrue(scrolling().isEmpty())
        }
    }

    @Test
    fun withoutMovementNamesOnlyScrollWhenHeld() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MegaGamesTheme(bigRussian(NameScroll.ALWAYS, Motion.NONE)) { HomeScreen({}, {}) } }
        repeat(40) {
            rule.mainClock.advanceTimeBy(250)
            assertTrue(scrolling().isEmpty())
        }
    }

    @Test
    fun namesCanBeTurnedOff() {
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.ENGLISH, showGameNames = false)) { HomeScreen({}, {}) } }
        rule.waitForIdle()
        assertTrue(names().fetchSemanticsNodes().isEmpty())
    }
}
