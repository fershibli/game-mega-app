package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.bottles.Bottles
import io.github.fershibli.megagames.games.bottles.BottlesState
import io.github.fershibli.megagames.games.bottles.Pour
import io.github.fershibli.megagames.games.bottles.bottlesLesson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BottlesTest {
    private val red = 0
    private val blue = 1
    private val yellow = 3

    @Test
    fun liquidGoesOnlyOntoTheSameColorOrIntoAnEmptyBottleAsMuchAsFits() {
        val b = listOf(listOf(red, blue, blue), listOf(yellow, yellow, blue), listOf(red), emptyList(), listOf(blue, blue, blue, blue))
        // Both blues on top go together, but only one fits on the other blue.
        assertEquals(Pour(0, 1, blue, 1), Bottles.pourOf(b, 4, 0, 1))
        assertEquals(Pour(0, 3, blue, 2), Bottles.pourOf(b, 4, 0, 3))
        // Blue onto red, anything into a full bottle, from an empty bottle or into itself: no.
        assertNull(Bottles.pourOf(b, 4, 0, 2))
        assertNull(Bottles.pourOf(b, 4, 1, 4))
        assertNull(Bottles.pourOf(b, 4, 3, 0))
        assertNull(Bottles.pourOf(b, 4, 0, 0))
        assertTrue(Bottles.isComplete(b[4], 4))
        assertFalse(Bottles.isComplete(b[0], 4))
    }

    @Test
    fun aPourCountsOneMoveAndUndoPoursExactlyItBack() {
        val s = BottlesState(4, listOf(listOf(red, blue, blue), listOf(yellow, blue, yellow), emptyList()))
        val poured = Bottles.pour(s, 0, 2)
        assertEquals(listOf(listOf(red), listOf(yellow, blue, yellow), listOf(blue, blue)), poured.bottles)
        assertEquals(1, poured.moves)
        // Not allowed: nothing changes and no move is counted.
        assertEquals(poured, Bottles.pour(poured, 1, 0))
        val back = Bottles.undo(poured)
        assertEquals(s.bottles, back.bottles)
        assertEquals(0, back.moves)
        assertTrue(back.history.isEmpty())
        assertEquals(s.bottles, Bottles.restart(Bottles.pour(poured, 1, 2).let { Bottles.pour(it, 0, 1) }).bottles)
    }

    @Test
    fun theGameIsWonWhenEveryBottleIsEmptyOrFullOfOneColor() {
        val s = BottlesState(2, listOf(listOf(red, blue), listOf(red), listOf(blue)))
        assertFalse(s.solved)
        val t = Bottles.pour(Bottles.pour(s, 0, 2), 0, 1)
        assertTrue(t.solved)
        assertEquals(2, t.moves)
        // Once won, nothing more is poured.
        assertEquals(t, Bottles.pour(t, 1, 0))
    }

    @Test
    fun theHintPointsAtAPourOnTheWayAndSaysWhenThereIsNoWayLeft() {
        val s = BottlesState(2, listOf(listOf(red, blue), listOf(blue, red), emptyList()))
        val h = Bottles.hint(s)
        assertEquals(1, h.hints)
        val p = Bottles.pourOf(s.bottles, s.capacity, h.hintFrom, h.hintTo)
        assertNotNull(p)
        assertNotNull(Bottles.solve(Bottles.pour(s, h.hintFrom, h.hintTo).bottles, s.capacity))
        // Two full bottles of mixed colors and no room anywhere: stuck.
        val stuck = Bottles.hint(BottlesState(2, listOf(listOf(red, blue), listOf(blue, red))))
        assertEquals(Bottles.STUCK, stuck.hintFrom)
        assertTrue(Bottles.noPourLeft(BottlesState(2, listOf(listOf(red, blue), listOf(blue, red)))))
    }

    @Test
    fun theWayTheSolverFindsReallySortsTheBottles() {
        val s = Bottles.newGame(Difficulty.MEDIUM, Random(7))
        var b = s
        for (p in Bottles.solve(s.bottles, s.capacity)!!) {
            val next = Bottles.pour(b, p.from, p.to)
            assertEquals(b.moves + 1, next.moves)
            b = next
        }
        assertTrue(b.solved)
    }

    @Test
    fun everyLevelGetsAFairSolvableSetQuickly() {
        for (d in Difficulty.STANDARD) repeat(6) { seed ->
            val t0 = System.currentTimeMillis()
            val s = Bottles.newGame(d, Random(seed))
            val took = System.currentTimeMillis() - t0
            val lv = Bottles.level(d)
            assertEquals(lv.bottles, s.bottles.size)
            assertEquals(lv.capacity, s.capacity)
            // Each color fills exactly one bottle, and the empty bottles stand at the end.
            val counts = s.bottles.flatten().groupingBy { it }.eachCount()
            assertEquals(lv.colors, counts.size)
            assertTrue(counts.values.all { it == lv.capacity })
            assertTrue(s.bottles.takeLast(lv.empty).all { it.isEmpty() })
            assertFalse("$d starts sorted", s.solved)
            assertTrue(s.bottles.none { Bottles.isComplete(it, s.capacity) })
            assertTrue(Bottles.fair(s.bottles, s.capacity))
            assertNotNull("$d seed $seed", Bottles.solve(s.bottles, s.capacity))
            assertTrue("$d took $took ms", took < 8_000)
        }
    }

    @Test
    fun harderLevelsHaveMoreColorsAndBiggerBottles() {
        val easy = Bottles.level(Difficulty.EASY)
        val medium = Bottles.level(Difficulty.MEDIUM)
        val hard = Bottles.level(Difficulty.HARD)
        assertTrue(easy.colors < medium.colors && medium.colors < hard.colors)
        assertTrue(hard.capacity > easy.capacity)
        assertTrue(hard.bottles <= 10)
    }

    @Test
    fun aHintFromTheMiddleOfAGameAnswersQuickly() {
        for (d in Difficulty.STANDARD) repeat(3) { seed ->
            var s = Bottles.newGame(d, Random(100 + seed))
            // A few random pours first: the hint must answer from anywhere, stuck or not.
            val random = Random(seed)
            repeat(6) {
                val pours = s.bottles.indices.flatMap { a -> s.bottles.indices.mapNotNull { b -> Bottles.pourOf(s.bottles, s.capacity, a, b) } }
                if (pours.isNotEmpty()) pours.random(random).let { s = Bottles.pour(s, it.from, it.to) }
            }
            val t0 = System.currentTimeMillis()
            Bottles.hint(s)
            val took = System.currentTimeMillis() - t0
            assertTrue("$d took $took ms", took < 5_000)
        }
    }

    @Test
    fun theLessonLeadsWhereItsCaptionsSay() {
        val s = bottlesLesson
        // The hand pours the two blues on top of bottle 0 into the empty bottle 3.
        assertEquals(Pour(0, 3, blue, 2), Bottles.pourOf(s.bottles, s.capacity, 0, 3))
        var t = Bottles.pour(s, 0, 3)
        // The player pours the blue of bottle 1 onto them; red cannot go onto blue.
        t = Bottles.pour(t, 1, 3)
        assertEquals(listOf(blue, blue, blue), t.bottles[3])
        assertNull(Bottles.pourOf(t.bottles, t.capacity, 2, 3))
        // Hint points at the red of bottle 2, going onto the red of bottle 1.
        val h = Bottles.hint(t)
        assertEquals(2, h.hintFrom)
        assertEquals(1, h.hintTo)
        assertEquals(listOf(red, yellow, red, red), Bottles.pour(h, 2, 1).bottles[1])
    }
}
