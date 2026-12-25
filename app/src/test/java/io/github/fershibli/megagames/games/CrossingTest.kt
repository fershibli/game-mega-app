package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.crossing.Crossing
import io.github.fershibli.megagames.games.crossing.CrossingEvent
import io.github.fershibli.megagames.games.crossing.CrossingRun
import io.github.fershibli.megagames.games.crossing.CrossingState
import io.github.fershibli.megagames.games.crossing.Hop
import io.github.fershibli.megagames.games.crossing.Lane
import io.github.fershibli.megagames.games.crossing.RowKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossingTest {
    private val S = Crossing.STEPS

    /** A crossing of grass with one road (row 1) and one river (row 3) to test with by hand. */
    private fun handMade(car: Int = 40, log: Int = 32, carDir: Int = 1, logDir: Int = 1, period: Int = 2): List<Lane> = listOf(
        Lane(RowKind.GRASS),
        Lane(RowKind.ROAD, carDir, period, intArrayOf(car), intArrayOf(1), intArrayOf(0)),
        Lane(RowKind.GRASS),
        Lane(RowKind.RIVER, logDir, period, intArrayOf(log), intArrayOf(3), intArrayOf(0)),
        Lane(RowKind.GRASS),
        Lane(RowKind.GRASS),
        Lane(RowKind.GRASS),
        Lane(RowKind.GRASS),
        Lane(RowKind.GRASS),
        Lane(RowKind.HOME),
    )

    private fun game(d: Difficulty = Difficulty.MEDIUM) = Crossing.newGame(d, 7)

    @Test
    fun everyCrossingGoesFromTheMeadowToTheGardenWithStripsBetweenBands() {
        for (d in Difficulty.STANDARD) for (seed in 1L..40L) for (n in 0..12) {
            val lanes = Crossing.layout(d, seed, n)
            assertEquals(Crossing.ROWS, lanes.size)
            assertEquals(RowKind.GRASS, lanes.first().kind)
            assertEquals(RowKind.HOME, lanes.last().kind)
            // A road never touches a river: there is always grass between them.
            for (r in 1 until lanes.size) {
                val a = lanes[r - 1].kind
                val b = lanes[r].kind
                if (a != b) assertFalse("$d $seed $n row $r", (a == RowKind.ROAD && b == RowKind.RIVER) || (a == RowKind.RIVER && b == RowKind.ROAD))
            }
            for (lane in lanes.filter { it.moving }) {
                assertTrue(lane.count >= 1)
                // Things never overlap around the loop, and the gaps are wide enough to hop in.
                val spans = (0 until lane.count).map { lane.starts[it] to lane.lengths[it] * S }.sortedBy { it.first }
                for (i in spans.indices) {
                    val (start, len) = spans[i]
                    val next = if (i + 1 < spans.size) spans[i + 1].first else spans[0].first + Crossing.LOOP
                    assertTrue("$d $seed $n gap ${next - start - len}", next - start - len >= S * 2)
                }
            }
        }
    }

    @Test
    fun laterCrossingsHaveMoreLanesAndEasyIsCalmer() {
        fun lanes(d: Difficulty, n: Int) = Crossing.layout(d, 3, n).count { it.moving }
        assertTrue(lanes(Difficulty.EASY, 0) < lanes(Difficulty.EASY, 6))
        assertTrue(lanes(Difficulty.EASY, 0) < lanes(Difficulty.HARD, 0))
        fun slowest(d: Difficulty) = (1L..20L).flatMap { Crossing.layout(d, it, 0).filter { l -> l.moving }.map { l -> l.period } }
        // Higher periods are slower: Easy is never as quick as Hard can be.
        assertTrue(slowest(Difficulty.EASY).min() > slowest(Difficulty.HARD).min())
        assertTrue(Crossing.heartsFor(Difficulty.EASY) > Crossing.heartsFor(Difficulty.HARD))
    }

    @Test
    fun theSameSeedLaysOutTheSameCrossing() {
        val a = Crossing.layout(Difficulty.MEDIUM, 11, 4)
        val b = Crossing.layout(Difficulty.MEDIUM, 11, 4)
        assertEquals(a.map { it.kind }, b.map { it.kind })
        assertEquals(a.map { it.starts.toList() }, b.map { it.starts.toList() })
        assertNotEquals(a.map { it.starts.toList() }, Crossing.layout(Difficulty.MEDIUM, 11, 5).map { it.starts.toList() })
    }

    @Test
    fun hopsMoveOneCellAndStayOnTheScreen() {
        val lanes = handMade()
        var s = game()
        val run = Crossing.runOf(s)
        assertEquals(Crossing.COLS / 2, run.col)
        s = Crossing.hop(s, lanes, run, Hop.DOWN)
        assertEquals(0, run.row) // already at the bottom
        repeat(10) { s = Crossing.hop(s, lanes, run, Hop.LEFT) }
        assertEquals(0, run.x)
        repeat(12) { s = Crossing.hop(s, lanes, run, Hop.RIGHT) }
        assertEquals((Crossing.COLS - 1) * S, run.x)
        assertEquals(Hop.RIGHT, run.facing)
    }

    @Test
    fun aCarGivesAFrightTheAnimalLosesAHeartAndGoesBackToTheGrass() {
        // The car sits right in column 4 of the road.
        val lanes = handMade(car = 4 * S, period = 50)
        var s = game()
        val run = Crossing.runOf(s)
        s = Crossing.hop(s, lanes, run, Hop.UP, pauseTicks = 3)
        assertEquals(CrossingEvent.BUMP, run.event)
        assertEquals(s.maxHearts - 1, s.hearts)
        assertTrue(run.busy)
        // Hops wait during the fright, then the animal is back on the strip it came from.
        s = Crossing.hop(s, lanes, run, Hop.UP)
        assertEquals(1, run.row)
        repeat(3) { s = Crossing.step(s, lanes, run) }
        assertFalse(run.busy)
        assertEquals(0, run.row)
        assertFalse(s.over)
    }

    @Test
    fun aCarThatOnlyBrushesTheCellIsForgivenOnEasy() {
        // The car ends two steps into column 4: Easy lets it pass, Hard does not.
        val lanes = handMade(car = 4 * S - S + 2, period = 50)
        var easy = game(Difficulty.EASY)
        val run = Crossing.runOf(easy)
        easy = Crossing.hop(easy, lanes, run, Hop.UP)
        assertEquals(CrossingEvent.HOP, run.event)
        assertEquals(Crossing.heartsFor(Difficulty.EASY), easy.hearts)
        val lanesHard = handMade(car = 4 * S - S + 3, period = 50)
        var hard = game(Difficulty.HARD)
        val runHard = Crossing.runOf(hard)
        hard = Crossing.hop(hard, lanesHard, runHard, Hop.UP)
        assertEquals(CrossingEvent.BUMP, runHard.event)
    }

    @Test
    fun aCarDrivingIntoTheAnimalAlsoGivesAFright() {
        // The car is two cells to the left of column 4 and drives right one step every tick.
        val lanes = handMade(car = 2 * S, period = 1)
        var s = game()
        val run = Crossing.runOf(s)
        s = Crossing.hop(s, lanes, run, Hop.UP)
        assertEquals(CrossingEvent.HOP, run.event)
        var ticks = 0
        while (run.event != CrossingEvent.BUMP && ticks < 40) { s = Crossing.step(s, lanes, run); ticks++ }
        assertEquals(CrossingEvent.BUMP, run.event)
        assertTrue(ticks in 3..S * 2)
    }

    @Test
    fun aLogCarriesTheAnimalAndTheWaterSplashes() {
        // The log covers columns 4 to 6 and drifts right one step every 2 ticks.
        val lanes = handMade(car = 12 * S, log = 4 * S, period = 2)
        var s = game()
        val run = Crossing.runOf(s)
        s = Crossing.hop(s, lanes, run, Hop.UP)
        s = Crossing.hop(s, lanes, run, Hop.UP)
        assertEquals(2, run.row)
        assertEquals(2, s.safeRow)
        s = Crossing.hop(s, lanes, run, Hop.UP)
        assertEquals(CrossingEvent.HOP, run.event)
        val x = run.x
        repeat(6) { s = Crossing.step(s, lanes, run) }
        assertEquals(x + 3, run.x)
        assertEquals(s.maxHearts, s.hearts)
        // Hopping off the log to the left, into the water: splash, and back to row 2.
        s = Crossing.hop(s, lanes, run, Hop.LEFT, pauseTicks = 2)
        assertEquals(CrossingEvent.SPLASH, run.event)
        assertEquals(s.maxHearts - 1, s.hearts)
        repeat(2) { s = Crossing.step(s, lanes, run) }
        assertEquals(2, run.row)
        assertEquals(0, run.x % S)
    }

    @Test
    fun aLogCannotCarryTheAnimalOffTheScreen() {
        val lanes = handMade(car = 12 * S, log = 6 * S, period = 1)
        var s = game()
        val run = CrossingRun(row = 2, x = 7 * S, safeRow = 2)
        s = Crossing.hop(s, lanes, run, Hop.UP)
        assertEquals(CrossingEvent.HOP, run.event)
        var splashed = false
        repeat(40) { s = Crossing.step(s, lanes, run); if (run.mishap == CrossingEvent.SPLASH) splashed = true }
        assertTrue(run.x <= (Crossing.COLS - 1) * S)
        assertTrue("the log went on and left the animal in the water", splashed)
    }

    @Test
    fun theGardenCountsACrossingGivesAHeartAndLaysOutTheNext() {
        val lanes = handMade(car = 12 * S, log = 4 * S, period = 50)
        var s = game().copy(hearts = 2)
        val run = CrossingRun(row = 8, x = 4 * S, safeRow = 8)
        s = Crossing.hop(s, lanes, run, Hop.UP, cheerTicks = 2)
        assertEquals(CrossingEvent.HOME, run.event)
        assertEquals(1, s.crossed)
        assertEquals(3, s.hearts)
        assertEquals(0, s.crossing)
        s = Crossing.step(s, lanes, run)
        s = Crossing.step(s, lanes, run)
        assertEquals(CrossingEvent.NEXT, run.event)
        assertEquals(1, s.crossing)
        assertEquals(0, run.row)
        // A heart is never given beyond the level's number.
        val full = Crossing.hop(game(), lanes, CrossingRun(row = 8, x = 0, safeRow = 8), Hop.UP)
        assertEquals(full.maxHearts, full.hearts)
    }

    @Test
    fun theGameEndsGentlyWhenTheHeartsRunOut() {
        val lanes = handMade(car = 4 * S, period = 50)
        var s = game().copy(hearts = 1)
        val run = Crossing.runOf(s)
        s = Crossing.hop(s, lanes, run, Hop.UP, pauseTicks = 2)
        assertEquals(0, s.hearts)
        assertFalse(s.over)
        repeat(2) { s = Crossing.step(s, lanes, run) }
        assertTrue(s.over)
        assertEquals(CrossingEvent.OVER, run.event)
        // Nothing moves any more.
        assertEquals(s, Crossing.hop(s, lanes, run, Hop.UP))
    }

    @Test
    fun aReopenedGameStartsOnItsLastStripOfGrass() {
        val s = game().copy(crossing = 3, crossed = 3, safeRow = 4, safeCol = 2)
        val json = AppJson.encodeToString(CrossingState.serializer(), s)
        val back = AppJson.decodeFromString(CrossingState.serializer(), json)
        assertEquals(s, back)
        val run = Crossing.runOf(back)
        assertEquals(4, run.row)
        assertEquals(2, run.col)
        assertTrue(json.length < 200)
    }

    @Test
    fun aCarefulPlayerCrossesOnEveryLevel() {
        // Waits on the grass until the next lane is safe a few ticks ahead, then hops: a calm
        // player always gets across, and never needs quick fingers.
        for (d in Difficulty.STANDARD) for (seed in 1L..12L) {
            var s = Crossing.newGame(d, seed)
            val run = Crossing.runOf(s)
            var ticks = 0
            while (s.crossed < 2 && !s.over && ticks < 40_000) {
                val lanes = Crossing.layout(d, seed, s.crossing)
                if (!run.busy && run.row < Crossing.ROWS - 1) {
                    val ahead = run.row + 1
                    val clear = (0..6).all { k -> Crossing.safe(lanes, d, ahead, landing(lanes, ahead, run.x), run.tick + k) }
                    // On a log, also look sideways for a better spot before the edge.
                    if (clear) s = Crossing.hop(s, lanes, run, Hop.UP)
                }
                s = Crossing.step(s, Crossing.layout(d, seed, s.crossing), run)
                ticks++
            }
            assertTrue("$d seed $seed crossed ${s.crossed}, hearts ${s.hearts}", s.crossed >= 2)
        }
    }

    @Test
    fun theLessonCrossingLetsTheAnimalHopStraightUpToTheLog() {
        val s = Crossing.newGame(Difficulty.EASY, 0).copy(lesson = true)
        val lanes = Crossing.lanesOf(s)
        assertEquals(Crossing.ROWS, lanes.size)
        var state = s
        val run = Crossing.runOf(state)
        repeat(3) {
            state = Crossing.hop(state, lanes, run, Hop.UP)
            assertEquals(CrossingEvent.HOP, if (run.event == CrossingEvent.SAFE) CrossingEvent.HOP else run.event)
        }
        assertEquals(3, run.row)
        assertEquals(state.maxHearts, state.hearts)
    }

    private fun landing(lanes: List<Lane>, row: Int, x: Int) =
        if (lanes[row].kind == RowKind.RIVER) x else (x + S / 2) / S * S
}
