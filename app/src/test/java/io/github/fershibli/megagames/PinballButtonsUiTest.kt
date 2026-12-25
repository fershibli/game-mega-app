package io.github.fershibli.megagames

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.down
import androidx.compose.ui.test.up
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.pinball.PinballGame
import io.github.fershibli.megagames.games.pinball.Table
import io.github.fershibli.megagames.ui.theme.LocalGameCovered
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

/**
 * The pinball buttons at the bottom of the screen: big touch areas for the flippers, a tilt button
 * with an area of its own, no pause button, and the table pausing while the settings are open.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class PinballButtonsUiTest {
    @get:Rule val rule = createComposeRule()

    private var table: Table? = null
    private var covered by mutableStateOf(false)
    private var now = 0L

    private fun show(settings: Settings = Settings(), random: Random = Random(7)) {
        // One host for the whole test: a new one would load a new game.
        val host = GameHost(GameId.PINBALL, Difficulty.EASY, null, null) {}
        rule.setContent {
            MegaGamesTheme(settings) {
                CompositionLocalProvider(LocalGameCovered provides covered) {
                    Box(Modifier.fillMaxSize()) {
                        PinballGame(host, random, { table = it }, { now })
                    }
                }
            }
        }
        // The game is set up off the main thread: wait for it.
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("pinball-serve").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun serveAndLaunch() {
        rule.onNodeWithTag("pinball-serve").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("pinball-launch").performClick()
        rule.waitForIdle()
    }

    private fun bounds(tag: String) = rule.onNodeWithTag(tag).getBoundsInRoot()

    private fun tap(tag: String, at: (width: Float, height: Float) -> Offset) {
        rule.onNodeWithTag(tag).performTouchInput { down(at(width.toFloat(), height.toFloat())) }
        rule.waitForIdle()
    }

    private fun release(tag: String) {
        rule.onNodeWithTag(tag).performTouchInput { up() }
        rule.waitForIdle()
    }

    @Test
    fun flippersFillTheBottomOfTheScreenAndTheTiltSitsBetweenThem() {
        show()
        val root = rule.onRoot().getBoundsInRoot()
        val left = bounds("pinball-left")
        val right = bounds("pinball-right")
        val tilt = bounds("pinball-tilt")
        // At the very bottom, each flipper covers a big part of its half, far more than the old 72 dp buttons.
        assertEquals(root.bottom.value, left.bottom.value, 0.5f)
        assertEquals(root.bottom.value, right.bottom.value, 0.5f)
        assertEquals(root.bottom.value, tilt.bottom.value, 0.5f)
        assertTrue("height ${left.height}", left.height >= 96.dp)
        assertTrue("width ${left.width}", left.width >= root.width * 0.35f)
        assertTrue("width ${right.width}", right.width >= root.width * 0.35f)
        // The touch areas start at the screen edges: the drawn buttons keep the margin, not the areas.
        assertEquals(root.left.value, left.left.value, 0.5f)
        assertEquals(root.right.value, right.right.value, 0.5f)
        // Each area is its own: they sit side by side and never overlap.
        assertTrue(left.right <= tilt.left)
        assertTrue(tilt.right <= right.left)
        // The tilt button is in the middle.
        assertEquals(((root.left + root.right) / 2).value, ((tilt.left + tilt.right) / 2).value, 0.5f)
        assertTrue(tilt.width < left.width)
    }

    @Test
    fun thereIsNoPauseButton() {
        show()
        rule.onAllNodes(hasText("Pause", substring = true)).assertCountEquals0()
        serveAndLaunch()
        rule.onAllNodes(hasText("Pause", substring = true)).assertCountEquals0()
        rule.onAllNodes(hasText("Paused")).assertCountEquals0()
    }

    @Test
    fun tappingTheMiddleOfTheTiltButtonNeverRaisesAFlipper() {
        show()
        serveAndLaunch()
        tap("pinball-tilt") { w, h -> Offset(w / 2, h / 2) }
        rule.onNodeWithTag("pinball-left").assertIsNotSelected()
        rule.onNodeWithTag("pinball-right").assertIsNotSelected()
        assertFalse(table!!.pressed[0])
        assertFalse(table!!.pressed[1])
        assertEquals(1, table!!.tiltTaps)
        release("pinball-tilt")
    }

    @Test
    fun tappingTheEdgesOfTheTiltAreaDoesNotRaiseAFlipperEither() {
        show()
        serveAndLaunch()
        for (edge in listOf<(Float, Float) -> Offset>({ _, h -> Offset(1f, h / 2) }, { w, h -> Offset(w - 2f, h / 2) }, { w, _ -> Offset(w / 2, 1f) })) {
            tap("pinball-tilt", edge)
            assertFalse(table!!.pressed[0])
            assertFalse(table!!.pressed[1])
            rule.onNodeWithTag("pinball-left").assertIsNotSelected()
            rule.onNodeWithTag("pinball-right").assertIsNotSelected()
            release("pinball-tilt")
            now += 2_000
        }
        assertEquals(1, table!!.tiltTaps)
    }

    @Test
    fun aFlipperIsRaisedAnywhereInItsAreaButNotTheTilt() {
        show()
        serveAndLaunch()
        // Its outer edge, in the margin that the drawn button leaves free.
        tap("pinball-left") { _, h -> Offset(1f, h - 2f) }
        rule.onNodeWithTag("pinball-left").assertIsSelected()
        assertTrue(table!!.pressed[0])
        assertFalse(table!!.pressed[1])
        release("pinball-left")
        assertFalse(table!!.pressed[0])
        // The last pixel before the tilt area.
        tap("pinball-right") { _, h -> Offset(1f, h / 2) }
        rule.onNodeWithTag("pinball-right").assertIsSelected()
        assertTrue(table!!.pressed[1])
        assertEquals(0, table!!.tiltTaps)
        release("pinball-right")
    }

    @Test
    fun tiltGivesTheBallAnUpwardPushAndShakesTheTable() {
        show()
        serveAndLaunch()
        val t = table!!
        // Frozen clock: the ball only moves by the push.
        rule.mainClock.autoAdvance = false
        t.vx = 0f
        t.vy = 0f
        tap("pinball-tilt") { w, h -> Offset(w / 2, h / 2) }
        release("pinball-tilt")
        assertTrue("angle ${t.tiltDegrees}", t.tiltDegrees in 0f..180f)
        assertTrue("never down: ${t.vy}", t.vy <= 0f)
        assertEquals(t.tiltPower, kotlin.math.hypot(t.vx, t.vy), 1e-4f)
        assertTrue(t.shaking > 0f)
    }

    @Test
    fun withMovementTurnedDownTheTableDoesNotShakeButStillGetsTheNudge() {
        show(Settings(motion = Motion.NONE))
        serveAndLaunch()
        val t = table!!
        rule.mainClock.autoAdvance = false
        t.vx = 0f
        t.vy = 0f
        tap("pinball-tilt") { w, h -> Offset(w / 2, h / 2) }
        release("pinball-tilt")
        assertEquals(0f, t.shaking, 0f)
        assertEquals(0f, t.shakeX, 0f)
        assertEquals(1, t.tiltTaps)
        assertTrue(t.tiltPower > 0f)
        assertEquals(t.tiltPower, kotlin.math.hypot(t.vx, t.vy), 1e-4f)
        assertTrue(t.vy <= 0f)
    }

    @Test
    fun threeQuickTapsOnTheButtonGetStrongerAndASlowOneStartsOver() {
        show()
        serveAndLaunch()
        val powers = ArrayList<Float>()
        repeat(3) {
            tap("pinball-tilt") { w, h -> Offset(w / 2, h / 2) }
            release("pinball-tilt")
            powers += table!!.tiltPower
            now += 100
        }
        assertTrue("$powers", powers[0] < powers[1] && powers[1] < powers[2])
        assertEquals(3, table!!.tiltTaps)
        now += 5_000
        tap("pinball-tilt") { w, h -> Offset(w / 2, h / 2) }
        release("pinball-tilt")
        assertEquals(1, table!!.tiltTaps)
        assertEquals(powers[0], table!!.tiltPower, 1e-6f)
    }

    @Test
    fun theTableStopsWhileTheSettingsAreOpenAndContinuesOnceBack() {
        show()
        serveAndLaunch()
        val t = table!!
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(500)
        val moving = t.y
        rule.mainClock.advanceTimeBy(500)
        assertTrue("the ball should be moving", t.y != moving)
        // The settings open over the game (what GameScreen does with its gear button).
        covered = true
        rule.mainClock.advanceTimeBy(100)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        val frozen = t.y
        rule.mainClock.advanceTimeBy(2_000)
        assertEquals(frozen, t.y, 0f)
        // Back from the settings: it waits, paused, for a tap on Continue.
        covered = false
        rule.mainClock.advanceTimeBy(100)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(frozen, t.y, 0f)
        assertTrue(rule.onRoot().printToString(), rule.onAllNodes(hasText("Paused")).fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithText("Continue").performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(1_000)
        assertTrue("the ball should move again", t.y != frozen)
        rule.mainClock.autoAdvance = true
        assertNotNull(t)
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.assertCountEquals0() =
        assertEquals(0, fetchSemanticsNodes().size)
}
