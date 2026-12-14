package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.games.dots.Dots
import io.github.fershibli.megagames.games.dots.DotsState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Free play in Dots: no goals and no move limit, points for every line and stars that clear a square. */
class DotsFreeTest {
    /** A 6 × 6 free board: row 0 holds five dots of color 0, the rest a pattern of colors 1 to 3. */
    private fun board(vararg stars: Int) = DotsState(
        cols = 6, rows = 6, colors = 4,
        grid = List(36) { i -> if (i in stars) Dots.BURST else if (i < 5) 0 else 1 + (i % 3) },
        goals = List(4) { 0 }, collected = List(4) { 0 }, movesLeft = 0, free = true,
    )

    @Test
    fun goalsComeFirstSoOlderSavesOpenAsTheGoalGame() {
        assertEquals(listOf(Dots.GOALS, Dots.FREE), GameId.DOTS.variants.map { it.key })
        assertEquals(Dots.GOALS, GameId.DOTS.variant(null)?.key)
        // A save written before free play existed has neither "free" nor "score".
        val old = AppJson.decodeFromString(
            DotsState.serializer(),
            """{"cols":2,"rows":2,"colors":2,"grid":[0,1,1,0],"goals":[3,0],"collected":[1,0],"movesLeft":5}""",
        )
        assertFalse(old.free)
        assertEquals(0, old.score)
        assertFalse(old.won)
        assertFalse(old.lost)
    }

    @Test
    fun aFreeGameHasNoGoalsAndNeverEnds() {
        for (d in Difficulty.STANDARD) {
            var s = Dots.newGame(d, Random(d.ordinal), free = true)
            assertTrue(s.free)
            assertTrue(s.goals.all { it == 0 })
            assertFalse(s.won)
            assertFalse(s.lost)
            val random = Random(7)
            // Play many moves: there is always one, the game never ends and the score only grows.
            repeat(300) {
                val star = s.grid.indexOf(Dots.BURST)
                val next = if (star >= 0 && it % 4 == 0) Dots.burst(s, star, random) else Dots.play(s, firstPair(s) ?: return@repeat, false, random)
                assertNotNull(next)
                assertTrue(next!!.score > s.score)
                s = next
                assertTrue(Dots.hasMove(s))
                assertFalse(s.won || s.lost)
                assertFalse(s.score.toString().contains("1000"))
            }
        }
    }

    private fun firstPair(s: DotsState): List<Int>? {
        for (i in s.grid.indices) {
            if (s.grid[i] < 0) continue
            if (i % s.cols < s.cols - 1 && s.grid[i + 1] == s.grid[i]) return listOf(i, i + 1)
            if (i + s.cols < s.grid.size && s.grid[i + s.cols] == s.grid[i]) return listOf(i, i + s.cols)
        }
        return null
    }

    @Test
    fun eachDotOfALineIsWorthAsManyPointsAsTheLineHasDots() {
        val s = board()
        assertEquals(4, Dots.play(s, listOf(0, 1), false, Random(1))!!.score)
        assertEquals(9, Dots.play(s, listOf(0, 1, 2), false, Random(1))!!.score)
        // Moves are not counted in free play.
        assertEquals(0, Dots.play(s, listOf(0, 1, 2), false, Random(1))!!.movesLeft)
        // A square clears every dot of its color: 5 dots, each worth 4 (the dots of the square).
        val square = board().copy(grid = List(36) { if (it in listOf(0, 1, 6, 7, 20)) 0 else 1 + (it % 3) })
        assertEquals(20, Dots.play(square, listOf(0, 1, 7, 6), true, Random(3))!!.score)
    }

    @Test
    fun aLineOfFiveLeavesAStarWhereItEnded() {
        val after = Dots.play(board(), listOf(0, 1, 2, 3, 4), false, Random(1))!!
        assertEquals(25, after.score)
        assertEquals(Dots.BURST, after.grid[4])
        assertEquals(1, after.grid.count { it == Dots.BURST })
        // Four dots are not enough.
        assertFalse(Dots.BURST in Dots.play(board(), listOf(0, 1, 2, 3), false, Random(1))!!.grid)
    }

    @Test
    fun theGoalGameIsUnchanged() {
        val goals = board().copy(free = false, goals = listOf(15, 15, 15, 0), movesLeft = 22)
        val after = Dots.play(goals, listOf(0, 1, 2, 3, 4), false, Random(1))!!
        assertFalse(Dots.BURST in after.grid)
        assertEquals(0, after.score)
        assertEquals(21, after.movesLeft)
        assertEquals(5, after.collected[0])
    }

    @Test
    fun aStarIsNeverPartOfALine() {
        val s = board(1)
        assertNull(Dots.play(s, listOf(0, 1), false, Random(1)))
        assertNull(Dots.play(s, listOf(1, 2), false, Random(1)))
        assertNull(Dots.burst(s, 0, Random(1)))
    }

    @Test
    fun aTappedStarClearsTheSquareAroundIt() {
        // Star at row 1, column 1: rows 0-2 and columns 0-2 go, 9 dots worth 2 points each.
        val s = board(7)
        assertEquals(setOf(0, 1, 2, 6, 7, 8, 12, 13, 14), Dots.burstArea(s, 7))
        val after = Dots.burst(s, 7, Random(1))!!
        assertEquals(18, after.score)
        assertFalse(Dots.BURST in after.grid)
        // In a corner the square is cut by the edges.
        assertEquals(setOf(0, 1, 6, 7), Dots.burstArea(board(0), 0))
    }

    @Test
    fun aStarCaughtInTheSquareGoesOffToo() {
        val s = board(7, 14)
        val area = Dots.burstArea(s, 7)
        assertEquals(14, area.size)
        assertTrue(21 in area)
        assertEquals(28, Dots.burst(s, 7, Random(1))!!.score)
        // A star far away stays.
        val far = board(7, 35)
        assertEquals(Dots.BURST, Dots.burst(far, 7, Random(1))!!.grid[35])
    }

    @Test
    fun thePointsNeverShowTheNumberOneThousand() {
        assertEquals(1001, Dots.addPoints(991, 9))
        assertEquals(999, Dots.addPoints(990, 9))
        assertEquals(10100, Dots.addPoints(9990, 10))
        assertNotEquals(1000, Dots.addPoints(975, 25))
    }
}
