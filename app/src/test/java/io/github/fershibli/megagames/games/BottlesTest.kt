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
    fun undoIsFreeOnEasyAndCountedOnMediumAndHardUntilARestart() {
        assertNull(Bottles.undoLimit(Difficulty.EASY))
        assertEquals(3, Bottles.undoLimit(Difficulty.MEDIUM))
        assertEquals(2, Bottles.undoLimit(Difficulty.HARD))
        var s = BottlesState(4, listOf(listOf(red, blue), listOf(blue), listOf(red), emptyList()))
        // Pour back and forth, taking each pour back on Hard: two undos, then no more.
        repeat(2) {
            s = Bottles.pour(s, 0, 1)
            assertTrue(Bottles.canUndo(s, Difficulty.HARD))
            s = Bottles.undo(s)
        }
        assertEquals(2, s.undos)
        assertEquals(0, Bottles.undosLeft(s, Difficulty.HARD))
        s = Bottles.pour(s, 0, 1)
        assertFalse(Bottles.canUndo(s, Difficulty.HARD))
        assertEquals(1, Bottles.undosLeft(s, Difficulty.MEDIUM))
        assertTrue(Bottles.canUndo(s, Difficulty.EASY))
        assertNull(Bottles.undosLeft(s, Difficulty.EASY))
        // Nothing to take back means no undo, whatever the level.
        assertFalse(Bottles.canUndo(Bottles.restart(s), Difficulty.EASY))
        // Starting the shelf over gives every undo back.
        assertEquals(0, Bottles.restart(s).undos)
        // A save from before the limit has no count and starts from 0.
        val old = io.github.fershibli.megagames.core.AppJson.decodeFromString(BottlesState.serializer(), """{"capacity":4,"start":[[0,1],[1]]}""")
        assertEquals(0, old.undos)
    }

    @Test
    fun everyNewShelfKnowsAboutTheFewestPoursAndNeverMoreThanAWayOut() {
        for (size in listOf(Bottles.SMALL, Bottles.MEDIUM, Bottles.LARGE)) {
            for (d in listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)) {
                repeat(3) { seed ->
                    val s = Bottles.newGame(d, Random(seed * 7 + size), size)
                    val way = Bottles.solve(s.start, s.capacity)!!.size
                    // Every run of color past one per color has to move at least once.
                    val runs = s.start.sumOf { b -> b.indices.count { i -> i == 0 || b[i] != b[i - 1] } }
                    val colors = s.start.flatten().toSet().size
                    assertTrue("$size $d par ${s.par} way $way", s.par in (runs - colors)..way)
                }
            }
        }
        // Already done takes no pour; no way out gives no estimate.
        assertEquals(0, Bottles.estimateMoves(listOf(listOf(red, red), emptyList()), 2))
        assertEquals(0, Bottles.estimateMoves(listOf(listOf(red, blue), listOf(blue, red)), 2))
        // One pour away is one pour.
        assertEquals(1, Bottles.estimateMoves(listOf(listOf(blue), listOf(blue), listOf(red, red)), 2))
    }

    @Test
    fun solvingInFewerPoursThanTheMinimumKeepsARecordThatSurvivesARestart() {
        val shelf = listOf(listOf(blue), listOf(blue), listOf(red, red))
        // A par of 3 for a shelf solved in 1 pour: a record of 1.
        var s = Bottles.pour(BottlesState(2, shelf, par = 3), 0, 1)
        assertTrue(s.solved)
        assertEquals(1, s.record)
        // Starting over keeps both the minimum and the record.
        s = Bottles.restart(s)
        assertEquals(3, s.par)
        assertEquals(1, s.record)
        // Matching the minimum is fine but no record.
        val even = Bottles.pour(BottlesState(2, shelf, par = 1), 0, 1)
        assertTrue(even.solved)
        assertEquals(0, even.record)
        // Without a known minimum there is nothing to beat.
        assertEquals(0, Bottles.pour(BottlesState(2, shelf), 0, 1).record)
        // A save from before the minimum has neither and works it out later.
        val old = io.github.fershibli.megagames.core.AppJson.decodeFromString(BottlesState.serializer(), """{"capacity":4,"start":[[0,1],[1]]}""")
        assertEquals(0, old.par)
        assertEquals(0, old.record)
    }

    @Test
    fun theMinimumIsWorkedOutQuicklyEnoughForTheBiggestShelf() {
        val s = Bottles.newGame(Difficulty.HARD, Random(5), Bottles.LARGE)
        val start = System.nanoTime()
        Bottles.estimateMoves(s.start, s.capacity)
        assertTrue((System.nanoTime() - start) / 1_000_000 < 2_000)
    }

    /** The Hard shelf from a player's screenshot, where Hint used to go round in circles. */
    private val reportedShelf = listOf(
        listOf(3, 2, 2, 1, 0), listOf(3, 5, 2, 4, 4), listOf(7, 3, 0, 6, 3), listOf(5, 5, 0, 1, 7), listOf(5, 0, 6, 2, 3),
        listOf(4, 6, 5, 7, 6), listOf(1, 4, 7, 1, 0), listOf(1, 2, 7, 4, 6), emptyList(), emptyList(),
    )

    /** Presses Hint and pours what it marks until the shelf is done; the number of pours, or null. */
    private fun followHints(start: BottlesState): Int? {
        var s = start
        repeat(400) {
            if (s.solved) return s.moves
            s = Bottles.hint(s)
            if (s.hintFrom < 0) return null
            s = Bottles.pour(s, s.hintFrom, s.hintTo)
        }
        return if (s.solved) s.moves else null
    }

    @Test
    fun followingEveryHintSolvesTheShelfThatUsedToGoRoundInCircles() {
        assertEquals(Bottles.estimateMoves(reportedShelf, 5), followHints(BottlesState(5, reportedShelf)))
    }

    @Test
    fun followingEveryHintSolvesEveryNewShelfOfEverySizeAndLevel() {
        for (size in listOf(Bottles.SMALL, Bottles.MEDIUM, Bottles.LARGE)) {
            for (d in listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)) {
                repeat(3) { seed ->
                    val s = Bottles.newGame(d, Random(seed * 13 + size), size)
                    assertNotNull("$size $d $seed", followHints(s))
                }
            }
        }
    }

    @Test
    fun aHintAfterAPourOffThePlanFindsANewWayFromThere() {
        var s = Bottles.hint(BottlesState(5, reportedShelf))
        val planned = s.plan.size
        assertTrue(planned > 0)
        // Pouring the marked step keeps the rest of the plan.
        s = Bottles.pour(s, s.hintFrom, s.hintTo)
        assertEquals(planned - 1, s.plan.size)
        // Another pour, or taking one back, drops it; the next Hint still leads to the end.
        val other = Bottles.usefulPours(s.bottles, s.capacity).first { Bottles.encode(it) != s.plan.first() }
        s = Bottles.pour(s, other.from, other.to)
        assertTrue(s.plan.isEmpty())
        assertTrue(Bottles.undo(Bottles.hint(s)).plan.isEmpty())
        assertNotNull(followHints(s))
    }

    @Test
    fun everyNewShelfHasAtLeastTwoWaysOutOnEverySizeAndLevel() {
        for (size in listOf(Bottles.SMALL, Bottles.MEDIUM, Bottles.LARGE)) {
            for (d in listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)) {
                repeat(10) { seed ->
                    val s = Bottles.newGame(d, Random(seed * 101 + size * 7), size)
                    assertTrue("$size $d $seed", Bottles.hasTwoWays(s.start, s.capacity))
                    assertNotNull(Bottles.solve(s.start, s.capacity))
                }
            }
        }
        // A shelf with a single way out does not pass.
        assertFalse(Bottles.hasTwoWays(listOf(listOf(red, blue), listOf(blue, red)), 2))
    }

    @Test
    fun aNewShelfIsMadeQuicklyEvenWithTwoWaysToCheck() {
        val start = System.nanoTime()
        Bottles.newGame(Difficulty.HARD, Random(9), Bottles.LARGE)
        Bottles.newGame(Difficulty.HARD, Random(9), Bottles.SMALL)
        println("BOTTLES newGame ms=" + (System.nanoTime() - start) / 1_000_000)
        assertTrue((System.nanoTime() - start) / 1_000_000 < 15_000)
    }

    @Test
    fun noPourIsLeftWhenNothingGoesOntoItsColorOrIntoAnEmptyBottle() {
        // Full bottles of mixed colors and no room: out of pours.
        assertTrue(Bottles.outOfPours(BottlesState(2, listOf(listOf(red, blue), listOf(blue, red)))))
        // An empty bottle always takes a mixed bottle's top.
        assertFalse(Bottles.outOfPours(BottlesState(2, listOf(listOf(red, blue), listOf(blue, red), emptyList()))))
        // A top that goes onto its own color is a pour too.
        assertFalse(Bottles.outOfPours(BottlesState(3, listOf(listOf(red, blue), listOf(blue, red, red), listOf(yellow, yellow, blue)))))
        // A finished shelf is not stuck.
        assertFalse(Bottles.outOfPours(BottlesState(2, listOf(listOf(red, red), listOf(blue, blue)))))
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
    fun everySizeOfBottleGetsAFairSolvableSetQuicklyAtEveryLevel() {
        for (size in listOf(Bottles.MEDIUM, Bottles.LARGE)) for (d in Difficulty.STANDARD) repeat(4) { seed ->
            val t0 = System.currentTimeMillis()
            val s = Bottles.newGame(d, Random(seed), size)
            val took = System.currentTimeMillis() - t0
            val lv = Bottles.level(d, size)
            assertEquals(size, s.size)
            assertEquals(lv.bottles, s.bottles.size)
            assertEquals(lv.capacity, s.capacity)
            val counts = s.bottles.flatten().groupingBy { it }.eachCount()
            assertEquals(lv.colors, counts.size)
            assertTrue(counts.values.all { it == lv.capacity })
            assertTrue(s.bottles.none { Bottles.isComplete(it, s.capacity) })
            assertTrue(Bottles.fair(s.bottles, s.capacity))
            assertNotNull("$size $d seed $seed", Bottles.solve(s.bottles, s.capacity))
            assertTrue("$size $d took $took ms", took < 8_000)
            // Undo keeps working with the biggest pours (up to 11 doses).
            var t = s
            for (p in Bottles.solve(s.bottles, s.capacity)!!) t = Bottles.pour(t, p.from, p.to)
            assertTrue(t.solved)
            var back = t
            repeat(t.history.size) { back = Bottles.undo(back) }
            assertEquals(s.bottles, back.bottles)
        }
    }

    @Test
    fun biggerSizesHoldMoreDosesAndTheTubesStillFitOneShelf() {
        for (d in Difficulty.STANDARD) {
            val small = Bottles.level(d, Bottles.SMALL)
            val medium = Bottles.level(d, Bottles.MEDIUM)
            val large = Bottles.level(d, Bottles.LARGE)
            assertTrue(small.capacity < medium.capacity && medium.capacity < large.capacity)
            assertTrue(large.capacity <= 12 && large.bottles <= 8)
        }
        for (size in listOf(Bottles.SMALL, Bottles.MEDIUM, Bottles.LARGE)) {
            val easy = Bottles.level(Difficulty.EASY, size)
            val hard = Bottles.level(Difficulty.HARD, size)
            assertTrue(easy.colors < hard.colors && easy.capacity <= hard.capacity)
        }
        // Small bottles are what a game without a size gets.
        assertEquals(Bottles.level(Difficulty.HARD), Bottles.level(Difficulty.HARD, Bottles.SMALL))
    }

    @Test
    fun theVariantNamesTheSizeAndOldSavesOpenAsSmallBottles() {
        assertEquals(listOf("small", "medium", "large"), Bottles.VARIANTS.map { it.key })
        assertEquals(Bottles.SMALL, Bottles.sizeOf(null))
        assertEquals(Bottles.SMALL, Bottles.sizeOf("small"))
        assertEquals(Bottles.MEDIUM, Bottles.sizeOf("medium"))
        assertEquals(Bottles.LARGE, Bottles.sizeOf("large"))
        assertEquals(Bottles.SMALL, Bottles.sizeOf("other"))
        val old = io.github.fershibli.megagames.core.AppJson.decodeFromString(BottlesState.serializer(), """{"capacity":4,"start":[[0,1],[1,0],[]]}""")
        assertEquals(Bottles.SMALL, old.size)
        val tubes = BottlesState(8, listOf(listOf(1, 2)), size = Bottles.LARGE)
        val again = io.github.fershibli.megagames.core.AppJson.decodeFromString(BottlesState.serializer(), io.github.fershibli.megagames.core.AppJson.encodeToString(BottlesState.serializer(), tubes))
        assertEquals(Bottles.LARGE, again.size)
    }

    @Test
    fun everyLevelOfEverySizeAsksForTheThinkingOfItsLevel() {
        val sizes = listOf(Bottles.SMALL, Bottles.MEDIUM, Bottles.LARGE)
        for (size in sizes) {
            val mean = Difficulty.STANDARD.map { d ->
                val wanted = Bottles.thoughtlessWinsFor(d)
                var total = 0
                repeat(5) { seed ->
                    val s = Bottles.newGame(d, Random(100 + seed), size)
                    val wins = Bottles.thoughtlessWins(s.start, s.capacity)
                    assertTrue("$size $d seed $seed: $wins thoughtless wins, wanted $wanted", wins in wanted)
                    // The same shelf always gets the same count.
                    assertEquals(wins, Bottles.thoughtlessWins(s.start, s.capacity))
                    total += wins
                }
                total / 5.0
            }
            // Easy forgives most obvious pours, Medium few, Hard almost none.
            assertTrue("$size $mean", mean[0] > mean[1] && mean[1] > mean[2])
        }
        // The bands follow one another and leave room to win by luck only on Easy.
        val easy = Bottles.thoughtlessWinsFor(Difficulty.EASY)
        val medium = Bottles.thoughtlessWinsFor(Difficulty.MEDIUM)
        val hard = Bottles.thoughtlessWinsFor(Difficulty.HARD)
        assertTrue(hard.last < medium.first && medium.last < easy.first && easy.last < Bottles.TRIES)
    }

    @Test
    fun aShelfWithNothingToThinkAboutIsWonByEveryThoughtlessTry() {
        // Each bottle has one stray dose on top that has only one place to go.
        val easy = listOf(listOf(0, 0, 0, 1), listOf(1, 1, 1, 0), emptyList())
        assertEquals(Bottles.TRIES, Bottles.thoughtlessWins(easy, 4))
        // A shelf with no pour at all is never won.
        val stuck = listOf(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0))
        assertEquals(0, Bottles.thoughtlessWins(stuck, 4))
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
            var s = Bottles.newGame(d, Random(100 + seed), size = seed % 3)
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
