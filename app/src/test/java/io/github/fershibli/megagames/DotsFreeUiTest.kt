package io.github.fershibli.megagames

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.dots.Dots
import io.github.fershibli.megagames.games.dots.DotsState
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Free play in Dots with a finger: a long line scores and leaves a star, and a tap on a star clears its square. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class DotsFreeUiTest {
    @get:Rule val rule = createComposeRule()

    private fun open(vararg stars: Int) {
        val s = DotsState(
            cols = 6, rows = 6, colors = 4,
            grid = List(36) { i -> if (i in stars) Dots.BURST else if (i < 5) 0 else 1 + (i % 3) },
            goals = List(4) { 0 }, collected = List(4) { 0 }, movesLeft = 0, free = true,
        )
        val host = GameHost(GameId.DOTS, Difficulty.EASY, AppJson.encodeToJsonElement(DotsState.serializer(), s), null, GameId.DOTS.variant(Dots.FREE)) {}
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.DOTS, host) } }
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("Points: 0")).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun center(col: Int, row: Int, width: Float): Offset {
        val cell = width / 6
        return Offset((col + 0.5f) * cell, (row + 0.5f) * cell)
    }

    @Test
    fun aLineOfFiveScoresItsPoints() {
        open()
        rule.onNodeWithTag("dots-board").performTouchInput { swipe(center(0, 0, width.toFloat()), center(4, 0, width.toFloat()), 600) }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Points: 25")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aTapOnAStarClearsTheSquareAroundIt() {
        open(13)
        rule.onNodeWithTag("dots-board").performTouchInput { click(center(1, 2, width.toFloat())) }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Points: 18")).fetchSemanticsNodes().isNotEmpty() }
    }
}
