package io.github.fershibli.megagames

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.ui.components.AppDialog
import io.github.fershibli.megagames.ui.components.BigDialog
import io.github.fershibli.megagames.ui.components.MarqueeKey
import io.github.fershibli.megagames.ui.components.MarqueeRepeat
import io.github.fershibli.megagames.ui.components.MarqueeSpec
import io.github.fershibli.megagames.ui.components.MarqueeStart
import io.github.fershibli.megagames.ui.components.MarqueeText
import io.github.fershibli.megagames.ui.screens.MissionDialog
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
import org.robolectric.annotation.GraphicsMode

/**
 * Long texts scroll as a marquee instead of shrinking, and dialogs keep the text size chosen in
 * the app (a dialog's own window would otherwise bring back the phone's size).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class MarqueeUiTest {
    @get:Rule val rule = createComposeRule()

    private val longWord = "Donaudampfschifffahrtsgesellschaftskapitän"

    /** Scrolls once, so the test can watch it end (an endless marquee is paused in tests). */
    private val once = MarqueeSpec(repeat = MarqueeRepeat.RESTART, cycles = 1)

    private fun marquees() = rule.onAllNodes(SemanticsMatcher.keyIsDefined(MarqueeKey), useUnmergedTree = true).fetchSemanticsNodes()

    private fun textNode(text: String) = rule.onNode(hasText(text), useUnmergedTree = true).fetchSemanticsNode()

    private fun layout(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.first()
    }

    private fun show(text: String, settings: Settings = Settings(language = AppLanguage.ENGLISH), maxLines: Int = 1, spec: MarqueeSpec = once, onFinished: () -> Unit = {}) {
        rule.setContent {
            MegaGamesTheme(settings) {
                Box(Modifier.width(160.dp)) { MarqueeText(text, maxLines = maxLines, spec = spec, onFinished = onFinished) }
            }
        }
    }

    @Test
    fun aTextThatFitsIsAPlainText() {
        show("Close")
        rule.waitForIdle()
        assertTrue(marquees().isEmpty())
        assertEquals(1, layout(textNode("Close")).lineCount)
    }

    @Test
    fun wordsThatFitOnTheirLinesDoNotScroll() {
        show("Buy a new bed", maxLines = 2)
        rule.waitForIdle()
        assertTrue(marquees().isEmpty())
    }

    @Test
    fun aWordThatWouldBreakInTheMiddleScrollsInstead() {
        show(longWord, maxLines = 2)
        rule.waitForIdle()
        assertEquals(1, marquees().size)
        assertEquals(1, layout(textNode(longWord)).lineCount)
    }

    @Test
    fun aLongTextWaitsScrollsToItsEndAndStopsAtItsBeginning() {
        rule.mainClock.autoAdvance = false
        var finished = false
        show(longWord, onFinished = { finished = true })
        rule.mainClock.advanceTimeBy(500)
        assertEquals(1, marquees().size)
        val start = textNode(longWord).positionInRoot.x
        // Still showing the first words.
        rule.mainClock.advanceTimeBy(800)
        assertEquals(start, textNode(longWord).positionInRoot.x, 0.5f)
        rule.mainClock.advanceTimeBy(2000)
        assertTrue(textNode(longWord).positionInRoot.x < start - 20f)
        assertFalse(finished)
        rule.mainClock.advanceTimeBy(60_000)
        assertTrue(finished)
        assertEquals(start, textNode(longWord).positionInRoot.x, 0.5f)
    }

    @Test
    fun withMovementOffTheTextBreaksOntoMoreLines() {
        show("A rather long title that cannot scroll", Settings(language = AppLanguage.ENGLISH, motion = Motion.NONE))
        rule.waitForIdle()
        assertTrue(marquees().isEmpty())
        assertTrue(layout(textNode("A rather long title that cannot scroll")).lineCount > 1)
    }

    @Test
    fun inArabicTheTextScrollsToTheRight() {
        rule.mainClock.autoAdvance = false
        val text = "الحصول على أفضل النتائج في المزرعة الكبيرة"
        show(text, Settings(language = AppLanguage.ARABIC))
        rule.mainClock.advanceTimeBy(500)
        assertEquals(1, marquees().size)
        val start = textNode(text).positionInRoot.x
        rule.mainClock.advanceTimeBy(3000)
        assertTrue(textNode(text).positionInRoot.x > start + 20f)
    }

    @Test
    fun onPressItWaitsForATouch() {
        rule.mainClock.autoAdvance = false
        show(longWord, spec = once.copy(start = MarqueeStart.ON_PRESS))
        rule.mainClock.advanceTimeBy(5000)
        val start = textNode(longWord).positionInRoot.x
        rule.mainClock.advanceTimeBy(5000)
        assertEquals(start, textNode(longWord).positionInRoot.x, 0.5f)
        val strip = rule.onNode(SemanticsMatcher.keyIsDefined(MarqueeKey), useUnmergedTree = true)
        strip.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(200)
        strip.performTouchInput { up() }
        rule.mainClock.advanceTimeBy(4000)
        assertTrue(textNode(longWord).positionInRoot.x < start - 20f)
    }

    @Test
    fun dialogsKeepTheAppTextSize() {
        rule.setContent {
            MegaGamesTheme(Settings(language = AppLanguage.ENGLISH, fontScale = Settings.SCALE_MAX)) {
                BigDialog("Start over?", "The board goes back to the start.", {}, listOf("Start over" to {}, "Back" to {}))
            }
        }
        rule.waitForIdle()
        for (text in listOf("Start over?", "The board goes back to the start.", "Start over")) {
            assertEquals(text, Settings.SCALE_MAX, layout(textNode(text)).layoutInput.density.fontScale, 0.01f)
        }
    }

    @Test
    fun dialogsAtTheNormalSizeStayNormal() {
        rule.setContent {
            MegaGamesTheme(Settings(language = AppLanguage.ENGLISH)) {
                BigDialog("Start over?", null, {}, listOf("Back" to {}))
            }
        }
        rule.waitForIdle()
        assertEquals(1f, layout(textNode("Start over?")).layoutInput.density.fontScale, 0.01f)
    }

    @Test
    fun theMissionAndPlainDialogsKeepTheAppTextSize() {
        val title = RuntimeEnvironment.getApplication().getString(R.string.mission_title)
        rule.setContent {
            MegaGamesTheme(Settings(language = AppLanguage.ENGLISH, fontScale = Settings.SCALE_MAX)) {
                MissionDialog {}
                AppDialog({}) { Text("Inside a card") }
            }
        }
        rule.waitForIdle()
        assertEquals(Settings.SCALE_MAX, layout(textNode(title)).layoutInput.density.fontScale, 0.01f)
        assertEquals(Settings.SCALE_MAX, layout(textNode("Inside a card")).layoutInput.density.fontScale, 0.01f)
    }

    @Test
    fun noDialogTextIsCutInAnyLanguageAtTheBiggestSize() {
        var language by mutableStateOf(AppLanguage.ENGLISH)
        rule.setContent {
            MegaGamesTheme(Settings(language = language, fontScale = Settings.SCALE_MAX)) {
                BigDialog(
                    title = stringResource(R.string.restart_title),
                    message = stringResource(R.string.restart_message_timed),
                    onDismiss = {},
                    buttons = listOf(
                        stringResource(R.string.restart_positions_time) to {},
                        stringResource(R.string.restart_positions) to {},
                        stringResource(R.string.back) to {},
                    ),
                )
            }
        }
        for (lang in AppLanguage.entries - AppLanguage.SYSTEM) {
            language = lang
            rule.waitForIdle()
            val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
            assertTrue("$lang has texts", texts.size >= 5)
            for (node in texts) {
                val text = layout(node)
                // Cut means lines left out or an ellipsis (a scrolling line is measured whole).
                val cut = text.multiParagraph.didExceedMaxLines || (0 until text.lineCount).any { text.isLineEllipsized(it) }
                assertFalse("$lang cuts \"${text.layoutInput.text}\" (${text.lineCount} of ${text.layoutInput.maxLines} lines)", cut)
                assertEquals("$lang size of \"${text.layoutInput.text}\"", Settings.SCALE_MAX, text.layoutInput.density.fontScale, 0.01f)
            }
        }
    }
}
