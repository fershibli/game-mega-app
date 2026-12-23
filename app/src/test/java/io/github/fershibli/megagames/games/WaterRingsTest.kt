package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.waterrings.RingPeg
import io.github.fershibli.megagames.games.waterrings.RingsBot
import io.github.fershibli.megagames.games.waterrings.RingsTank
import io.github.fershibli.megagames.games.waterrings.WaterRings
import io.github.fershibli.megagames.games.waterrings.WaterRingsState
import io.github.fershibli.megagames.games.waterrings.waterRingsLesson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class WaterRingsTest {
    private val levels = listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)

    /** A still tank with one peg in the middle and the given rings. */
    private fun onePeg(rings: Int = 3, onPeg: List<Int> = List(rings) { -1 }) =
        WaterRingsState(Difficulty.MEDIUM, 1L, listOf(RingPeg(0.5f, 0.9f, 1.2f)), onPeg)

    @Test
    fun eachLevelHasItsPegsAndTwoRingsForEachPeg() {
        for ((d, pegs) in levels.zip(listOf(2, 3, 4))) {
            val s = WaterRings.newGame(d, 5L)
            assertEquals(pegs, s.pegs.size)
            assertEquals(pegs * WaterRings.PER_PEG, s.rings)
            assertEquals(0, s.placed)
            assertFalse(s.done)
        }
        // Harder levels have smaller rings, a narrower hole and shorter pegs.
        assertTrue(WaterRings.ringRadius(Difficulty.EASY) > WaterRings.ringRadius(Difficulty.HARD))
        assertTrue(WaterRings.catchDistance(Difficulty.EASY) > WaterRings.catchDistance(Difficulty.HARD))
        assertTrue(WaterRings.rodLength(Difficulty.EASY) > WaterRings.rodLength(Difficulty.HARD))
        assertTrue(WaterRings.guide(Difficulty.EASY) > WaterRings.guide(Difficulty.HARD))
    }

    @Test
    fun pegsStandAtRandomPlacesWithRoomForARingBetweenThem() {
        for (d in levels) {
            val layouts = HashSet<List<RingPeg>>()
            repeat(40) { seed ->
                val pegs = WaterRings.layout(d, Random(seed.toLong()))
                layouts += pegs
                val gap = 2 * WaterRings.ringRadius(d)
                for ((a, b) in pegs.zipWithNext()) assertTrue("$d seed $seed: pegs too close", b.x - a.x >= gap)
                for (p in pegs) {
                    assertTrue(p.x in 0.19f..0.81f)
                    assertTrue("tips well under the surface", p.tip > WaterRings.SURFACE + 0.4f)
                    assertTrue("mounts above the bottom", p.base < WaterRings.HEIGHT - 0.1f)
                    assertEquals(WaterRings.rodLength(d), p.base - p.tip, 1e-4f)
                }
            }
            assertTrue("$d: the pegs move from game to game", layouts.size > 35)
        }
    }

    @Test
    fun everyTankOfferedCanBeFinishedAndQuickly() {
        for (d in levels) {
            repeat(6) { seed ->
                val started = System.nanoTime()
                val s = WaterRings.newGame(d, seed * 101L)
                val ms = (System.nanoTime() - started) / 1_000_000
                assertTrue("$d seed $seed took $ms ms to prepare", ms < 8_000)
                assertNotNull("$d seed $seed can be finished", RingsBot.finish(s, WaterRings.CHECK_SECONDS))
            }
            // Even the tidy row kept for the worst case can be finished.
            val tidy = WaterRingsState(d, 0L, WaterRings.fallback(d), List(WaterRings.rings(d)) { -1 })
            assertNotNull("$d tidy row", RingsBot.finish(tidy, WaterRings.CHECK_SECONDS))
        }
    }

    @Test
    fun theSameSeedGivesTheSameTank() {
        assertEquals(WaterRings.newGame(Difficulty.HARD, 42L), WaterRings.newGame(Difficulty.HARD, 42L))
        assertNotEquals(WaterRings.newGame(Difficulty.HARD, 42L).pegs, WaterRings.newGame(Difficulty.HARD, 43L).pegs)
    }

    @Test
    fun aFlatRingSinkingOverAPegGoesOntoItAndSlidesDown() {
        val tank = RingsTank(onePeg())
        tank.x[0] = 0.5f
        tank.y[0] = 0.6f
        repeat(300) { tank.step(1 / 30f) }
        assertEquals(0, tank.peg[0])
        assertEquals(0, tank.takeHooked())
        assertEquals(-1, tank.takeHooked())
        assertFalse(tank.sliding[0])
        assertEquals(0.5f, tank.x[0], 1e-4f)
        assertTrue("it rests near the mount", tank.y[0] > 1.1f && tank.y[0] < 1.2f)
    }

    @Test
    fun aRingFarFromThePegsMiddleSlipsOffItsTip() {
        val tank = RingsTank(onePeg(1))
        tank.x[0] = 0.5f + WaterRings.ringRadius(Difficulty.MEDIUM) * 0.9f
        tank.y[0] = 0.85f
        tank.vy[0] = 0.1f
        repeat(300) { tank.step(1 / 30f) }
        assertEquals(-1, tank.peg[0])
        assertTrue("it went down beside the peg", abs(tank.x[0] - 0.5f) > WaterRings.ringRadius(Difficulty.MEDIUM))
    }

    @Test
    fun aFullPegTakesNoMoreRings() {
        val tank = RingsTank(onePeg(3, listOf(0, 0, -1)))
        assertEquals(0, tank.peg[0])
        assertEquals(0, tank.peg[1])
        assertTrue("stacked", tank.y[1] < tank.y[0])
        tank.x[2] = 0.5f
        tank.y[2] = 0.6f
        repeat(300) { tank.step(1 / 30f) }
        assertEquals(-1, tank.peg[2])
        assertEquals(-1, tank.takeHooked())
    }

    @Test
    fun theJetsPushRingsUpAndTheWaterKeepsTurningAfterwards() {
        val s = WaterRings.newGame(Difficulty.EASY, 3L)
        val tank = RingsTank(s)
        val bottom = (0 until tank.count).minOf { tank.y[it] }
        assertFalse(tank.busy)
        tank.press(WaterRings.LEFT, true)
        assertTrue("a press gives a puff at once", tank.pressure[WaterRings.LEFT] > 0.2f)
        var highest = bottom
        repeat(90) {
            tank.step(1 / 30f)
            highest = minOf(highest, (0 until tank.count).minOf { tank.y[it] })
        }
        assertTrue("a ring rose", highest < bottom - 0.3f)
        assertTrue("bubbles rise from the pump", tank.bubbleAlive.any { it })
        tank.press(WaterRings.LEFT, false)
        repeat(15) { tank.step(1 / 30f) }
        assertTrue("still moving half a second after", tank.busy)
        repeat(30 * 60) { tank.step(1 / 30f) }
        assertEquals(1, tank.presses)
    }

    @Test
    fun ringsNeverLeaveTheTankAndRingsOnPegsNeverFallOff() {
        for (d in levels) {
            val s = WaterRings.newGame(d, 9L).let { it.copy(onPeg = it.onPeg.toMutableList().also { o -> o[0] = 0 }) }
            val tank = RingsTank(s)
            val random = Random(1)
            repeat(30 * 120) { k ->
                if (k % 20 == 0) for (side in 0..1) tank.press(side, random.nextFloat() < 0.4f)
                tank.step(1 / 30f)
                for (i in 0 until tank.count) {
                    assertTrue(tank.x[i] in 0f..1f)
                    assertTrue(tank.y[i] in WaterRings.SURFACE..WaterRings.HEIGHT)
                }
            }
            assertEquals("$d: the ring on a peg stays there", 0, tank.peg[0])
        }
    }

    @Test
    fun aRingThatGoesOnAPegIsSavedAndTheGameEndsWithAllOfThem() {
        var s = onePeg(2)
        s = WaterRings.hook(s, 1, 0)
        assertEquals(listOf(-1, 0), s.onPeg)
        assertEquals(s, WaterRings.hook(s, 1, 0))
        assertFalse(s.done)
        s = WaterRings.hook(s, 0, 0)
        assertTrue(s.done)
        assertEquals(2, s.ringsOn(0))
        assertEquals(12, WaterRings.bestAfter(s.copy(pumps = 12)))
        assertEquals(9, WaterRings.bestAfter(s.copy(pumps = 12, record = 9)))
        assertEquals(7, WaterRings.bestAfter(s.copy(pumps = 7, record = 9)))
    }

    @Test
    fun theSaveIsSmallAndComesBackTheSame() {
        val s = WaterRings.newGame(Difficulty.HARD, 1L).copy(pumps = 37, record = 20)
        val text = AppJson.encodeToString(WaterRingsState.serializer(), s)
        assertTrue("${text.length} characters", text.length < 1_000)
        assertEquals(s, AppJson.decodeFromString(WaterRingsState.serializer(), text))
    }

    @Test
    fun theLessonIsAnEasyTankThatNeverEndsByItself() {
        assertTrue(waterRingsLesson.lesson)
        assertEquals(Difficulty.EASY, waterRingsLesson.difficulty)
        assertEquals(WaterRings.rings(Difficulty.EASY), waterRingsLesson.rings)
        assertNotNull(RingsBot.finish(waterRingsLesson, WaterRings.CHECK_SECONDS))
    }
}
