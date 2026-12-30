package io.github.fershibli.megagames

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.games.solitaire.solitaireTutorial
import io.github.fershibli.megagames.games.tutorialOf
import io.github.fershibli.megagames.ui.components.TutorialGuide
import io.github.fershibli.megagames.ui.screens.TutorialScreen
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The lessons played on a game's own board. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class TutorialTest {
    @get:Rule val rule = createComposeRule()

    /** The ring and the place being followed never stop, so the clock is moved by hand. */
    private fun advanceUntil(what: String, condition: () -> Boolean) {
        repeat(300) {
            if (condition()) return
            rule.mainClock.advanceTimeBy(100)
        }
        throw AssertionError("Never happened: $what")
    }

    private fun enabled(text: String) = rule.onAllNodes(hasText(text) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theSolitaireLessonIsFollowedToTheEndByTouchingTheBoard() = followToTheEnd(GameId.SOLITAIRE)

    @Test
    fun theJourneyLessonIsFollowedToTheEndByTouchingTheButtons() = followToTheEnd(GameId.JOURNEY)

    @Test
    fun theBuracoLessonIsFollowedToTheEndByTouchingCardsAndButtons() = followToTheEnd(GameId.BURACO)

    @Test
    fun theSudokuLessonIsFollowedToTheEndByTouchingSquaresAndKeys() = followToTheEnd(GameId.SUDOKU)

    @Test
    fun theMahjongLessonIsFollowedToTheEndByTouchingTiles() = followToTheEnd(GameId.MAHJONG)

    @Test
    fun theCheckersLessonIsFollowedToTheEndWithTheComputerAnswering() = followToTheEnd(GameId.CHECKERS)

    @Test
    fun theCrosswordLessonIsFollowedToTheEndByTouchingLettersAndButtons() = followToTheEnd(GameId.CROSSWORD)

    @Test
    fun theBottlesLessonIsFollowedToTheEndByTouchingBottlesAndHint() = followToTheEnd(GameId.BOTTLES)

    @Test
    fun theAquariumLessonIsFollowedToTheEndByTouchingTheButtons() = followToTheEnd(GameId.AQUARIUM)

    @Test
    fun theCrossingLessonIsFollowedToTheEndByHoppingWithTheArrows() = followToTheEnd(GameId.CROSSING)

    @Test
    fun theWaterRingsLessonIsFollowedToTheEndByPressingThePumps() = followToTheEnd(GameId.WATER_RINGS)

    @Test
    fun thePlatformsLessonIsFollowedToTheEndByJumpingAndWalking() = followToTheEnd(GameId.PLATFORMS)

    @Test
    fun theDominoLessonIsFollowedToTheEndWithTheComputerAnswering() = followToTheEnd(GameId.DOMINO)

    @Test
    fun theTrancaLessonIsFollowedToTheEndTakingThePileAndLockingIt() = followToTheEnd(GameId.TRANCA)

    @Test
    fun theCanastraLessonIsFollowedToTheEndTakingThePile() = followToTheEnd(GameId.CANASTRA)

    @Test
    fun theFlagsLessonIsFollowedToTheEndWithTheHintShowingItaly() = followToTheEnd(GameId.FLAGS)

    private fun followToTheEnd(game: GameId) {
        rule.mainClock.autoAdvance = false
        val guide = TutorialGuide()
        val lesson = tutorialOf(game)!!
        var exited = false
        rule.setContent {
            MegaGamesTheme(Settings(language = AppLanguage.ENGLISH)) {
                TutorialScreen(game, lesson, onExit = { exited = true }, onRules = {}, onSettings = {}, guide = guide)
            }
        }
        lesson.steps.forEachIndexed { i, step ->
            val last = i == lesson.steps.lastIndex
            advanceUntil("step ${i + 1} on screen") { rule.onAllNodes(hasText("${i + 1} / ${lesson.steps.size}")).fetchSemanticsNodes().isNotEmpty() }
            if (step.kind == TutorialStep.Kind.TRY) {
                advanceUntil("step ${i + 1} waits for the player") { guide.expected == step.target }
                rule.onNodeWithText("Your turn").assertIsDisplayed()
                rule.onNodeWithText("Next").assertIsNotEnabled()
                val place = guide.rect(step.target!!)
                assertNotNull("step ${i + 1}: ${step.target} is on the board", place)
                rule.onRoot().performTouchInput { click(place!!.center) }
                advanceUntil("step ${i + 1} is played") { guide.done }
                advanceUntil("step ${i + 1} says well done") { rule.onAllNodes(hasText("Well done!")).fetchSemanticsNodes().isNotEmpty() }
            }
            // A "watch" step plays its move by itself, then lets the lesson go on.
            val button = if (last) "Done" else "Next"
            advanceUntil("step ${i + 1} lets the lesson go on") { enabled(button) }
            rule.onNodeWithText(button).performClick()
            rule.mainClock.advanceTimeBy(50)
        }
        assertTrue(exited)
    }

    @Test
    fun onlyThePlaceOfTheStepAnswersAndTheHandShowsItAfterTwoOtherTouches() {
        rule.mainClock.autoAdvance = false
        val guide = TutorialGuide()
        rule.setContent {
            MegaGamesTheme(Settings(language = AppLanguage.ENGLISH)) {
                TutorialScreen(GameId.SOLITAIRE, solitaireTutorial, onExit = {}, onRules = {}, onSettings = {}, guide = guide)
            }
        }
        // Step 1 is read, step 2 is watched, step 3 asks for the two of spades.
        rule.onNodeWithText("Next").performClick()
        // A quick second touch doesn't skip the move being shown.
        rule.onNodeWithText("Next").performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithText("Next").assertIsNotEnabled()
        advanceUntil("the ace is played") { enabled("Next") }
        rule.onNodeWithText("Next").performClick()
        advanceUntil("the two is asked") { guide.expected == "column:2:2" }
        rule.onNodeWithText("Moves: 1").assertIsDisplayed()
        val other = guide.rect("column:6:1")!!
        repeat(2) { rule.onRoot().performTouchInput { click(other.center) } }
        rule.mainClock.advanceTimeBy(200)
        assertEquals(2, guide.misses)
        assertEquals("column:2:2", guide.expected)
        // The buttons of the game wait too.
        rule.onNodeWithText("Hint").assertIsNotEnabled()
        rule.onNodeWithText("Undo").assertIsNotEnabled()
        rule.onNodeWithText("Next").assertIsNotEnabled()
    }

    @Test
    fun aGameWithoutALessonGoesToItsPageOfRules() {
        assertNotNull(tutorialOf(GameId.SOLITAIRE))
        assertNotNull(tutorialOf(GameId.JOURNEY))
        assertNotNull(tutorialOf(GameId.BURACO))
        assertNotNull(tutorialOf(GameId.SUDOKU))
        assertNotNull(tutorialOf(GameId.MAHJONG))
        assertNotNull(tutorialOf(GameId.CHECKERS))
        assertNotNull(tutorialOf(GameId.CROSSWORD))
        assertNotNull(tutorialOf(GameId.BOTTLES))
        assertNotNull(tutorialOf(GameId.AQUARIUM))
        assertNotNull(tutorialOf(GameId.CROSSING))
        assertNotNull(tutorialOf(GameId.WATER_RINGS))
        assertNotNull(tutorialOf(GameId.PLATFORMS))
        assertNotNull(tutorialOf(GameId.DOMINO))
        assertNotNull(tutorialOf(GameId.TRANCA))
        assertNotNull(tutorialOf(GameId.CANASTRA))
        assertNotNull(tutorialOf(GameId.FLAGS))
        assertEquals(null, tutorialOf(GameId.CHESS))
    }
}
