package io.github.fershibli.megagames

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.NameScroll
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.ui.components.MarqueeKey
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

/**
 * The game names on the home screen: on a strip by default, on one line, a short name centered and
 * a long one starting at the edge and cut with "…". A long name scrolls once as a marquee and
 * comes back to where it began by its own loop, never by jumping back.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class HomeNamesTest {
    @get:Rule val rule = createComposeRule()

    private val inStrip = hasAnyAncestor(hasTestTag("game-name"))

    private fun strips() = rule.onAllNodes(hasTestTag("game-name"), useUnmergedTree = true)

    private fun nameText(name: String) = rule.onNode(hasText(name) and inStrip, useUnmergedTree = true).fetchSemanticsNode()

    private fun layout(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.first()
    }

    /** The marquee lines on screen: a long name only becomes one while it is playing. */
    private fun playing(): List<SemanticsNode> =
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(MarqueeKey) and inStrip, useUnmergedTree = true).fetchSemanticsNodes()

    @Test
    fun namesAreShownByDefaultOnOneLineAndShortOnesAreCentered() {
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.ENGLISH)) { HomeScreen({}, {}) } }
        rule.waitForIdle()
        assertTrue(strips().fetchSemanticsNodes().size >= 4)
        val solitaire = nameText("Solitaire")
        assertEquals(1, layout(solitaire).lineCount)
        assertFalse(layout(solitaire).isLineEllipsized(0))
        val strip = solitaire.parent!!
        assertEquals(strip.boundsInRoot.center.x, solitaire.boundsInRoot.center.x, 2f)
        // TalkBack reads the name from the picture only, not twice.
        assertTrue(strip.config.getOrNull(SemanticsProperties.HideFromAccessibility) != null)
    }

    @Test
    fun aLongNameStartsAtTheEdgeAndEndsInAnEllipsis() {
        // Russian has the longest names; with big text, "Пасьянс «Косынка»" does not fit.
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.RUSSIAN, fontScale = 1.6f)) { HomeScreen({}, {}) } }
        rule.waitForIdle()
        val long = nameText("Пасьянс «Косынка»")
        val text = layout(long)
        assertEquals(1, text.lineCount)
        assertTrue(text.isLineEllipsized(0))
        assertTrue(playing().isEmpty())
    }

    @Test
    fun tapAndHoldScrollsTheWholeNameOnceWithoutJumping() {
        rule.mainClock.autoAdvance = false
        var opened = false
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.RUSSIAN, fontScale = 1.6f)) { HomeScreen({ opened = true }, {}) } }
        rule.mainClock.advanceTimeBy(500)
        val name = "Пасьянс «Косынка»"
        assertTrue(layout(nameText(name)).isLineEllipsized(0))
        val restX = nameText(name).positionInRoot.x
        rule.onNodeWithContentDescription(name).performTouchInput { longClick() }
        rule.mainClock.advanceTimeBy(300)
        // The whole name is laid out on one line, with no "…", right where the cut name was.
        val whole = nameText(name)
        val width = layout(whole).size.width
        assertFalse(layout(whole).isLineEllipsized(0))
        assertTrue(width > whole.parent!!.size.width)
        assertEquals(restX, whole.positionInRoot.x, 1f)
        // It slides toward the start and never back, until its beginning has come round again.
        var last = restX
        var samples = 0
        while (playing().isNotEmpty() && samples < 300) {
            rule.mainClock.advanceTimeBy(100)
            samples++
            if (playing().isEmpty()) break
            val x = nameText(name).positionInRoot.x
            assertTrue("moved back from $last to $x", x <= last + 0.5f)
            last = x
        }
        assertTrue("it ended", playing().isEmpty())
        assertTrue("it went a whole name's width before ending ($last from $restX)", last < restX - width)
        // Back at its start with "…"; holding never opens the game.
        rule.mainClock.advanceTimeBy(500)
        assertTrue(layout(nameText(name)).isLineEllipsized(0))
        assertEquals(restX, nameText(name).positionInRoot.x, 1f)
        assertFalse(opened)
    }

    private fun bigRussian(scroll: NameScroll, motion: Motion = Motion.FULL) =
        Settings(language = AppLanguage.RUSSIAN, fontScale = 1.6f, nameScroll = scroll, motion = motion)

    @Test
    fun alwaysScrollsTheLongNamesOneAtATimeInReadingOrder() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MegaGamesTheme(bigRussian(NameScroll.ALWAYS)) { HomeScreen({}, {}) } }
        val seen = mutableListOf<Pair<Float, Float>>()
        var samples = 0
        // Until a second round starts (the first name comes again), for at most three minutes.
        while (samples < 720 && (seen.size < 2 || seen.drop(1).indexOf(seen.first()) < 0)) {
            rule.mainClock.advanceTimeBy(250)
            samples++
            val now = playing()
            assertTrue("${now.size} names scrolling at once", now.size <= 1)
            now.firstOrNull()?.boundsInRoot?.let { b -> if (seen.lastOrNull() != b.top to b.left) seen += b.top to b.left }
        }
        assertTrue("names scrolled: $seen", seen.size >= 2)
        // Each round goes row by row, left to right, and then starts again from the top.
        val again = seen.drop(1).indexOf(seen.first())
        assertTrue("a second round came: $seen", again >= 0)
        val round = seen.take(again + 1)
        assertEquals(round.sortedWith(compareBy({ it.first }, { it.second })), round)
    }

    @Test
    fun afterScrollingWaitsForTheListToMoveAndStop() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MegaGamesTheme(bigRussian(NameScroll.AFTER_SCROLL)) { HomeScreen({}, {}) } }
        repeat(20) {
            rule.mainClock.advanceTimeBy(250)
            assertTrue("nothing scrolls before the list moves", playing().isEmpty())
        }
        rule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        var most = 0
        var any = false
        repeat(120) {
            rule.mainClock.advanceTimeBy(250)
            val now = playing().size
            most = maxOf(most, now)
            if (now > 0) any = true
        }
        assertTrue(any)
        assertEquals(1, most)
        // One round per stop: afterwards the screen is still.
        rule.mainClock.advanceTimeBy(120_000)
        repeat(20) {
            rule.mainClock.advanceTimeBy(250)
            assertTrue(playing().isEmpty())
        }
    }

    @Test
    fun withoutMovementNamesDoNotScrollByThemselves() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MegaGamesTheme(bigRussian(NameScroll.ALWAYS, Motion.NONE)) { HomeScreen({}, {}) } }
        repeat(40) {
            rule.mainClock.advanceTimeBy(250)
            assertTrue(playing().isEmpty())
        }
        assertTrue(layout(nameText("Пасьянс «Косынка»")).isLineEllipsized(0))
    }

    @Test
    fun withoutMovementAHeldNameStillScrolls() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MegaGamesTheme(bigRussian(NameScroll.ON_HOLD, Motion.NONE)) { HomeScreen({}, {}) } }
        rule.mainClock.advanceTimeBy(500)
        val name = "Пасьянс «Косынка»"
        val restX = nameText(name).positionInRoot.x
        rule.onNodeWithContentDescription(name).performTouchInput { longClick() }
        rule.mainClock.advanceTimeBy(3000)
        assertEquals(1, playing().size)
        assertTrue(nameText(name).positionInRoot.x < restX - 20f)
    }

    @Test
    fun namesCanBeTurnedOff() {
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.ENGLISH, showGameNames = false)) { HomeScreen({}, {}) } }
        rule.waitForIdle()
        assertTrue(strips().fetchSemanticsNodes().isEmpty())
    }
}
