package io.github.fershibli.megagames

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import io.github.fershibli.megagames.core.AppLanguage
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

/** The game names on the home screen: on a strip by default, on one line, cut with "…" when long. */
@RunWith(RobolectricTestRunner::class)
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
        assertTrue(solitaire.fetchSemanticsNode().config.getOrNull(SemanticsProperties.HideFromAccessibility) != null)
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
        assertTrue(layout(strip()).size.width > strip().fetchSemanticsNode().size.width)
        // Once it is back at its start, it ends in "…" again; holding never opens the game.
        rule.mainClock.advanceTimeBy(20_000)
        assertTrue(layout(strip()).isLineEllipsized(0))
        assertFalse(opened)
    }

    @Test
    fun namesCanBeTurnedOff() {
        rule.setContent { MegaGamesTheme(Settings(language = AppLanguage.ENGLISH, showGameNames = false)) { HomeScreen({}, {}) } }
        rule.waitForIdle()
        assertTrue(names().fetchSemanticsNodes().isEmpty())
    }
}
