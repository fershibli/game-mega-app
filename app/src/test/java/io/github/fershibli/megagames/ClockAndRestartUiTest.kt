package io.github.fershibli.megagames

import androidx.compose.material3.Text
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.PlaySetup
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.SavedGame
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.parking.Parking
import io.github.fershibli.megagames.games.parking.ParkingState
import io.github.fershibli.megagames.games.parking.Vehicle
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.screens.GameScreen
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The clock of a game against the time: it starts only once the game has loaded, and "Restart"
 * pauses it and asks (positions and time, positions only, or back).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class ClockAndRestartUiTest {
    @get:Rule val rule = createComposeRule()
    private val english = Settings(language = AppLanguage.ENGLISH)
    private lateinit var store: SaveStore

    @Before fun clean() { store = SaveStore(ApplicationProvider.getApplicationContext()).apply { clear() } }
    @After fun after() { store.clear() }

    /** A car and a truck, with the truck already slid once (one move to take back with Restart). */
    private fun movedLot(): SavedGame {
        val s = ParkingState(listOf(Vehicle(true, 2, 2), Vehicle(false, 4, 3)), listOf(0, 1), par = 2)
        return SavedGame(GameId.PARKING.key, Difficulty.EASY, AppJson.encodeToJsonElement(ParkingState.serializer(), Parking.move(s, 1, 2)))
    }

    private fun showParking(minutes: Int) {
        rule.setContent {
            MegaGamesTheme(english) {
                GameScreen(
                    GameId.PARKING, Difficulty.EASY, movedLot(), store, english, {}, askResume = false, onResumeAnswered = {}, onExit = {},
                    setup = PlaySetup(minutes = minutes),
                )
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("Moves: 1", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        // From here on the test drives the clock by hand.
        rule.mainClock.autoAdvance = false
    }

    private fun clock(text: String) = rule.onNode(hasText("⏱ $text"))
    private fun inDialog(text: String) = rule.onNode(hasText(text) and hasAnyAncestor(isDialog()))
    private fun tapRestart() {
        rule.onNode(hasText("Restart") and !hasAnyAncestor(isDialog())).performClick()
        rule.mainClock.advanceTimeByFrame()
    }

    private fun choose(text: String) {
        inDialog(text).performClick()
        rule.mainClock.advanceTimeByFrame()
    }
    private fun seconds(n: Long) = repeat((n / 250).toInt()) { rule.mainClock.advanceTimeBy(250) }

    @Test
    fun theClockWaitsWhileTheGameIsStillLoading() {
        val gate = CompletableDeferred<Unit>()
        rule.setContent {
            MegaGamesTheme(english) {
                GameScreen(
                    GameId.PARKING, Difficulty.EASY, null, store, english, {}, askResume = false, onResumeAnswered = {}, onExit = {},
                    setup = PlaySetup(minutes = 5),
                    gameContent = { _, host -> LoadGame(host, ParkingState.serializer(), { gate.await(); movedLot().let { AppJson.decodeFromJsonElement(ParkingState.serializer(), it.state) } }) { Text("Loaded game") } },
                )
            }
        }
        rule.mainClock.autoAdvance = false
        seconds(20_000)
        rule.onNodeWithText("Loaded game").assertDoesNotExist()
        clock("5:00").assertExists()
        gate.complete(Unit)
        rule.mainClock.autoAdvance = true
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("Loaded game")).fetchSemanticsNodes().isNotEmpty() }
        // Nothing counted while it loaded; now the clock goes down.
        rule.mainClock.autoAdvance = false
        seconds(10_000)
        rule.onNode(hasText("⏱ 5:00")).assertDoesNotExist()
        rule.onNode(hasText("⏱ 4:5", substring = true)).assertExists()
    }

    @Test
    fun restartAsksWithThreeButtonsAndStopsTheClock() {
        showParking(minutes = 5)
        seconds(4_000)
        tapRestart()
        inDialog("Start over?").assertExists()
        inDialog("Restart positions and time").assertExists()
        inDialog("Restart positions").assertExists()
        inDialog("Back").assertExists()
        // Nothing was wiped yet, and the clock stands still while the question is open.
        rule.onNode(hasText("Moves: 1", substring = true)).assertExists()
        val shown = rule.onNode(hasText("⏱", substring = true)).fetchSemanticsNode().config.toString()
        seconds(30_000)
        org.junit.Assert.assertEquals(shown, rule.onNode(hasText("⏱", substring = true)).fetchSemanticsNode().config.toString())
    }

    @Test
    fun backKeepsThePositionsAndTheTimeAndTheClockRunsAgain() {
        showParking(minutes = 5)
        seconds(4_000)
        tapRestart()
        choose("Back")
        rule.onNode(hasText("Start over?")).assertDoesNotExist()
        rule.onNode(hasText("Moves: 1", substring = true)).assertExists()
        rule.onNode(hasText("⏱ 4:5", substring = true)).assertExists()
        seconds(10_000)
        rule.onNode(hasText("⏱ 4:4", substring = true)).assertExists()
    }

    @Test
    fun restartingOnlyThePositionsKeepsTheTimeLeft() {
        showParking(minutes = 5)
        seconds(10_000)
        tapRestart()
        choose("Restart positions")
        rule.onNode(hasText("Moves: 0", substring = true)).assertExists()
        rule.onNode(hasText("⏱ 5:00")).assertDoesNotExist()
        // 10 seconds went before the question: the clock goes on from 4:50, not from 5:00.
        rule.onNode(hasText("⏱ 4:5", substring = true)).assertExists()
        seconds(10_000)
        rule.onNode(hasText("⏱ 4:4", substring = true)).assertExists()
    }

    @Test
    fun restartingPositionsAndTimeStartsTheTimeOverAndTheClockRunsAgain() {
        showParking(minutes = 5)
        seconds(10_000)
        tapRestart()
        choose("Restart positions and time")
        rule.onNode(hasText("Moves: 0", substring = true)).assertExists()
        clock("5:00").assertExists()
        seconds(10_000)
        rule.onNode(hasText("⏱ 4:5", substring = true)).assertExists()
    }

    @Test
    fun withoutATimeLimitTheQuestionHasTwoButtons() {
        showParking(minutes = 0)
        tapRestart()
        inDialog("Start over?").assertExists()
        inDialog("Restart").assertExists()
        inDialog("Back").assertExists()
        inDialog("Restart positions").assertDoesNotExist()
        inDialog("Restart positions and time").assertDoesNotExist()
        choose("Back")
        rule.onNode(hasText("Moves: 1", substring = true)).assertExists()
        tapRestart()
        choose("Restart")
        rule.onNode(hasText("Moves: 0", substring = true)).assertExists()
    }
}
