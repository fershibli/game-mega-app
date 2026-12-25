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
    fun eachLevelHasItsPegsTwoRingsForEachPegAndRoomForMore() {
        for ((d, pegs) in levels.zip(listOf(2, 3, 4))) {
            val s = WaterRings.newGame(d, 5L)
            assertEquals(pegs, s.pegs.size)
            assertEquals(pegs * 2, s.rings)
            assertTrue("more places than rings, so the peg is a choice", pegs * WaterRings.PER_PEG > s.rings)
            assertEquals(0, s.placed)
            assertEquals(0, s.points)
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
    fun eachPegIsWorthOneTwoOrThreePointsDealtAtRandom() {
        for ((d, best) in levels.zip(listOf(10, 15, 19))) {
            val orders = HashSet<List<Int>>()
            repeat(40) { seed ->
                val pegs = WaterRings.layout(d, Random(seed.toLong()))
                assertEquals(WaterRings.values(d), pegs.map { it.points }.sorted())
                orders += pegs.map { it.points }
                // The best score is the same in every tank of a level, so records compare fairly.
                assertEquals(best, WaterRings.maxPoints(pegs, WaterRings.rings(d)))
            }
            assertTrue("$d: the points move from game to game", orders.size > 1)
            assertTrue(WaterRings.fallback(d).map { it.points }.sorted() == WaterRings.values(d))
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
                assertNotNull("$d seed $seed can be finished with a ring on every peg", RingsBot.finish(s, WaterRings.CHECK_SECONDS, everyPeg = true))
            }
            // Even the tidy row kept for the worst case can be finished.
            val tidy = WaterRingsState(d, 0L, WaterRings.fallback(d), List(WaterRings.rings(d)) { -1 })
            assertNotNull("$d tidy row", RingsBot.finish(tidy, WaterRings.CHECK_SECONDS, everyPeg = true))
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
        val tank = RingsTank(onePeg(4, listOf(0, 0, 0, -1)))
        assertEquals(0, tank.peg[0])
        assertEquals(0, tank.peg[2])
        assertTrue("stacked", tank.y[2] < tank.y[1] && tank.y[1] < tank.y[0])
        assertTrue("the top ring is still on the rod", tank.y[2] > 0.9f)
        tank.x[3] = 0.5f
        tank.y[3] = 0.6f
        repeat(300) { tank.step(1 / 30f) }
        assertEquals(-1, tank.peg[3])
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
    fun turningTheTankTurnsThePullOnRingsBubblesAndTheSurface() {
        val s = WaterRings.newGame(Difficulty.EASY, 3L).let { it.copy(onPeg = it.onPeg.toMutableList().also { o -> o[0] = 0 }) }
        val tank = RingsTank(s)
        // Upright, the air is under the lid.
        assertTrue(tank.isAir(0.5f, 0.03f))
        assertFalse(tank.isAir(0.5f, 0.5f))
        // On its right side: the loose rings slide to the right wall, the air gathers by the left one.
        tank.tilt(Math.PI.toFloat() / 2)
        repeat(30 * 30) { tank.step(1 / 30f) }
        assertTrue(tank.isAir(0.02f, 0.75f))
        assertFalse(tank.isAir(0.98f, 0.75f))
        for (i in 1 until tank.count) assertTrue("ring $i by the right wall", tank.x[i] > 0.7f)
        // Bubbles from the right pump rise towards the air, now by the left wall.
        tank.press(WaterRings.RIGHT, true)
        repeat(45) { tank.step(1 / 30f) }
        tank.press(WaterRings.RIGHT, false)
        var leftmost = 1f
        for (b in 0 until RingsTank.BUBBLES) if (tank.bubbleAlive[b]) leftmost = minOf(leftmost, tank.bubbleX[b])
        assertTrue("bubbles head left, the first already at $leftmost", leftmost < 0.5f)
        repeat(30 * 20) { tank.step(1 / 30f) }
        assertEquals("the ring on its peg stays where it is", 0, tank.peg[0])
        // Upside down: loose rings fall to the lid, the ring on the peg slides to the tip and stays on.
        tank.tilt(Math.PI.toFloat())
        repeat(30 * 40) { tank.step(1 / 30f) }
        assertTrue("the air is now at the bottom", tank.isAir(0.5f, WaterRings.HEIGHT - 0.03f))
        for (i in 1 until tank.count) {
            assertTrue("ring $i under the lid", tank.y[i] < 0.3f)
            assertFalse("ring $i out of the air", tank.isAir(tank.x[i], tank.y[i]))
        }
        assertEquals(0, tank.peg[0])
        assertTrue("at the tip", tank.y[0] < s.pegs[0].tip + 0.06f && tank.y[0] > s.pegs[0].tip)
        // Upright again: the ring goes back down its peg to the plaque.
        tank.tilt(0f)
        repeat(30 * 25) { tank.step(1 / 30f) }
        assertTrue(tank.y[0] > s.pegs[0].base - 0.08f)
        assertFalse(tank.busy)
    }

    @Test
    fun afterATurnTheSurfaceLagsThenSwingsBackLevelAndTheWaterSwingsWithIt() {
        val tank = RingsTank(WaterRings.newGame(Difficulty.EASY, 3L))
        val turn = 0.6f
        tank.tilt(turn)
        tank.step(1 / 30f)
        assertTrue("at first the surface keeps its place: ${tank.surfaceAngle}", tank.surfaceAngle < turn * 0.3f)
        assertTrue(tank.busy)
        // The water moves while it swings.
        var flowed = false
        val before = tank.speckX.copyOf()
        repeat(9) { tank.step(1 / 30f) }
        for (k in 0 until RingsTank.SPECKS) if (kotlin.math.abs(tank.speckX[k] - before[k]) > 0.004f) flowed = true
        assertTrue("specks rock with the water", flowed)
        // It goes past level at least once, then settles there.
        var past = false
        repeat(30 * 6) {
            tank.step(1 / 30f)
            if (tank.surfaceAngle > turn + 0.02f) past = true
        }
        assertTrue("the surface swings past level", past)
        assertEquals(turn, tank.surfaceAngle, 1e-3f)
        assertEquals(0f, tank.sloshSpeed, 1e-3f)
        // Upright and still, nothing swings.
        val still = RingsTank(WaterRings.newGame(Difficulty.EASY, 3L))
        repeat(30) { still.step(1 / 30f) }
        assertEquals(0f, still.slosh, 0f)
        assertEquals(0f, still.surfaceAngle, 0f)
    }

    @Test
    fun burstingBubblesRockTheSurfaceAndTheWavesSpreadThenCalmDown() {
        val tank = RingsTank(WaterRings.newGame(Difficulty.EASY, 5L))
        repeat(30) { tank.step(1 / 30f) }
        assertTrue("still water is level", tank.waveHeight.all { kotlin.math.abs(it) < 1e-4f })
        tank.press(0, true)
        var burst = false
        repeat(30 * 4) {
            tank.step(1 / 30f)
            if (tank.popAge.any { it >= 0f }) burst = true
        }
        tank.press(0, false)
        assertTrue("bubbles burst at the surface", burst)
        val rocked = tank.waveHeight.maxOf { kotlin.math.abs(it) }
        assertTrue("the surface rocks: $rocked", rocked > 0.002f)
        // The waves run along the surface, away from the pump's side, too.
        val far = tank.waveAt(tank.alongSurface(0.8f, WaterRings.SURFACE))
        val near = tank.waveAt(tank.alongSurface(0.1f, WaterRings.SURFACE))
        assertTrue(far != 0f && near != 0f)
        repeat(30 * 12) { tank.step(1 / 30f) }
        assertTrue("then they calm down", tank.waveHeight.all { kotlin.math.abs(it) < 0.0015f })
        assertFalse(tank.busy)
    }

    @Test
    fun theAirKeepsTheSameRoomWhicheverWayTheTankTurns() {
        val scratch = FloatArray(16)
        for (k in 0 until 24) {
            val a = k * Math.PI.toFloat() / 12
            val c = WaterRings.surfaceLevel(kotlin.math.sin(a), kotlin.math.cos(a), scratch)
            // Count the air on a fine grid.
            var air = 0
            val n = 200
            for (i in 0 until n) for (j in 0 until n) {
                val x = (i + 0.5f) / n
                val y = (j + 0.5f) / n * WaterRings.HEIGHT
                if (-(x * kotlin.math.sin(a) + y * kotlin.math.cos(a)) > c) air++
            }
            assertEquals("angle $k", WaterRings.SURFACE, air.toFloat() / (n * n) * WaterRings.HEIGHT, 0.004f)
        }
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
        var s = WaterRingsState(Difficulty.EASY, 1L, listOf(RingPeg(0.3f, 0.9f, 1.2f, 1), RingPeg(0.7f, 0.9f, 1.2f, 3)), List(3) { -1 })
        s = WaterRings.hook(s, 1, 1)
        assertEquals(listOf(-1, 1, -1), s.onPeg)
        assertEquals(s, WaterRings.hook(s, 1, 0))
        assertEquals(3, s.points)
        assertFalse(s.done)
        s = WaterRings.hook(WaterRings.hook(s, 0, 0), 2, 1)
        assertTrue(s.done)
        assertEquals(2, s.ringsOn(1))
        assertEquals("one ring on the round plaque, two on the crown", 7, s.points)
        assertEquals(9, s.maxPoints)
    }

    @Test
    fun theBestGameHasMorePointsAndThenFewerPresses() {
        val s = WaterRingsState(Difficulty.EASY, 1L, listOf(RingPeg(0.5f, 0.9f, 1.2f, 2)), listOf(0, 0), pumps = 12)
        assertEquals(4, s.points)
        assertTrue("the first game is always the best so far", WaterRings.beatsBest(s))
        assertTrue("more points", WaterRings.beatsBest(s.copy(bestPoints = 3, bestPumps = 5)))
        assertFalse("fewer points", WaterRings.beatsBest(s.copy(bestPoints = 5, bestPumps = 30)))
        assertTrue("as many points with fewer presses", WaterRings.beatsBest(s.copy(bestPoints = 4, bestPumps = 13)))
        assertFalse("as many points with as many presses", WaterRings.beatsBest(s.copy(bestPoints = 4, bestPumps = 12)))
    }

    @Test
    fun theSaveIsSmallAndComesBackTheSame() {
        val s = WaterRings.newGame(Difficulty.HARD, 1L).copy(pumps = 37, bestPoints = 15, bestPumps = 20)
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
