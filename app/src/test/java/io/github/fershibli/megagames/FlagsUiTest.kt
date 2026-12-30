package io.github.fershibli.megagames

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.flags.FlagQuestion
import io.github.fershibli.megagames.games.flags.Flags
import io.github.fershibli.megagames.games.flags.FlagsState
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

/** The flag quiz played by tapping like a person: hint, a right and a wrong answer, and the end of a round. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class FlagsUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val english = Settings(language = AppLanguage.ENGLISH)

    private fun load(store: SaveStore): FlagsState? {
        store.flush()
        return store.load()?.let { AppJson.decodeFromJsonElement(FlagsState.serializer(), it.state) }
    }

    private fun awaitOption(country: String) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("flags-option-$country")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun hintThenARightAnswerThenTheNextFlag() {
        val store = SaveStore(app).apply { clear() }
        val start = kenya(Difficulty.EASY)
        rule.setContent { MegaGamesTheme(english) { GameContent(GameId.FLAGS, host(start, store, Difficulty.EASY)) } }
        awaitOption("KE")
        rule.onNodeWithText("Which country does this flag belong to?", substring = true).assertExists()
        rule.onNodeWithTag("flags-next").assertIsNotEnabled()

        rule.onNodeWithTag("flags-hint").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("This is the shape of the country.", substring = true).assertExists()
        rule.onNodeWithTag("flags-hint").assertIsNotEnabled()

        rule.onNodeWithTag("flags-option-KE").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Right!", substring = true).assertExists()
        rule.onNodeWithTag("flags-next").assertIsEnabled()
        val answered = load(store)!!
        assertEquals("KE", answered.picked)
        assertEquals(1, answered.right)
        assertEquals(1, answered.hints)

        rule.onNodeWithTag("flags-next").performClick()
        awaitOption(start.questions[1].answer)
        val next = load(store)!!
        assertEquals(1, next.index)
        assertEquals(null, next.picked)
        assertFalse(next.hinted)
        store.clear()
    }

    @Test
    fun aWrongAnswerShowsTheRightNameAndLocksTheOthers() {
        val store = SaveStore(app).apply { clear() }
        val start = mexico(Difficulty.HARD, picked = null)
        rule.setContent { MegaGamesTheme(english) { GameContent(GameId.FLAGS, host(start, store, Difficulty.HARD)) } }
        awaitOption("IT")
        assertEquals(8, start.question.options.size)
        rule.onNodeWithTag("flags-option-IT").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Not this one. The answer is Mexico.", substring = true).assertExists()
        // The right name and the wrong pick stay readable; the other names can no longer be chosen.
        rule.onNodeWithTag("flags-option-MX").assertIsEnabled()
        rule.onNodeWithTag("flags-option-IT").assertIsEnabled()
        rule.onNodeWithTag("flags-option-IE").assertIsNotEnabled()
        rule.onNodeWithTag("flags-option-IE").performClick()
        val saved = load(store)!!
        assertEquals("IT", saved.picked)
        assertEquals(0, saved.right)
        store.clear()
    }

    @Test
    fun theLastFlagEndsTheGameWithTheScore() {
        val store = SaveStore(app).apply { clear() }
        val base = kenya(Difficulty.MEDIUM)
        val last = base.copy(index = base.questions.size - 1, right = 6)
        var outcome: GameOutcome? = null
        val host = GameHost(GameId.FLAGS, Difficulty.MEDIUM, AppJson.encodeToJsonElement(FlagsState.serializer(), last), store) { outcome = it }
        rule.setContent { MegaGamesTheme(english) { GameContent(GameId.FLAGS, host) } }
        val answer = last.question.answer
        awaitOption(answer)
        rule.onNodeWithTag("flags-option-$answer").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("See the result").assertExists()
        rule.onNodeWithTag("flags-next").performClick()
        rule.mainClock.advanceTimeBy(3_000)
        rule.waitUntil(10_000) { outcome != null }
        assertTrue(outcome!!.won)
        assertEquals("Right answers: 7 of 10.", outcome!!.detail)
        store.clear()
    }

    @Test
    fun namesFollowTheLanguage() {
        val start = kenya(Difficulty.EASY)
        rule.setContent {
            MegaGamesTheme(Settings(language = AppLanguage.PORTUGUESE)) { GameContent(GameId.FLAGS, host(start, null, Difficulty.EASY)) }
        }
        awaitOption("KE")
        rule.onNodeWithText("Quênia").assertExists()
        rule.onNodeWithText("África do Sul").assertExists()
        assertNotNull(rule.onNodeWithText("De que país é esta bandeira?", substring = true).fetchSemanticsNode())
    }

    companion object {
        fun host(state: FlagsState, store: SaveStore?, difficulty: Difficulty) =
            GameHost(GameId.FLAGS, difficulty, AppJson.encodeToJsonElement(FlagsState.serializer(), state), store) {}

        /** A round whose first flag is [question], the others dealt as usual. */
        private fun round(difficulty: Difficulty, question: FlagQuestion, seed: Int = 5): FlagsState {
            val dealt = Flags.newGame(difficulty, Random(seed)).questions.filter { it.answer != question.answer }
            return FlagsState(listOf(question) + dealt.take(Flags.ROUNDS - 1))
        }

        /** Easy: Kenya's flag among four African flags. */
        fun kenya(difficulty: Difficulty = Difficulty.EASY) = round(difficulty, FlagQuestion("KE", listOf("GH", "KE", "ZA", "NG")))

        /** Medium: Chile with its outline showing. */
        fun chile() = round(Difficulty.MEDIUM, FlagQuestion("CL", listOf("CU", "CZ", "CL", "PA", "PH", "SM")))
            .copy(hinted = true, hints = 1)

        /** Medium: Nepal, the one flag that is not a rectangle, with its outline showing. */
        fun nepal() = round(Difficulty.MEDIUM, FlagQuestion("NP", listOf("BT", "LK", "NP", "MM", "BD", "IN")))
            .copy(hinted = true, hints = 1)

        /** Hard: Mexico's flag, and Italy picked by mistake (or nothing picked yet). */
        fun mexico(difficulty: Difficulty = Difficulty.HARD, picked: String? = "IT") =
            round(difficulty, FlagQuestion("MX", listOf("IT", "IE", "MX", "IN", "NE", "HU", "LB", "PE"))).copy(picked = picked)

        /** Hard: the longest names, for big letters. */
        fun longNames() = round(Difficulty.HARD, FlagQuestion("BA", listOf("PG", "BA", "ST", "CF", "KN", "VC", "AG", "DO")))
            .copy(hinted = true, hints = 1)
    }
}
