package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.games.bottles.PourFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class PourFlowTest {
    @Test
    fun theLiquidLeavesFromNothingToAllAndTheFlowStartsAndEndsGently() {
        assertEquals(0f, PourFlow.poured(0f), 1e-6f)
        assertEquals(1f, PourFlow.poured(1f), 1e-6f)
        var last = 0f
        for (k in 1..100) {
            val now = PourFlow.poured(k / 100f)
            assertTrue("poured never goes back", now >= last)
            last = now
        }
        assertTrue(PourFlow.rate(0.005f) < 0.2f)
        assertTrue(PourFlow.rate(0.98f) < 0.1f)
        assertEquals(1f, (1..99).maxOf { PourFlow.rate(it / 100f) }, 0.02f)
    }

    @Test
    fun theFlowOverTheLipFollowsTheWeirLawAndLeavesAtTheCriticalSpeed() {
        for (flow in listOf(0.5f, 2f, 6f)) {
            val head = PourFlow.headFor(flow)
            assertEquals(flow, PourFlow.LIP * head * sqrt(head), flow * 1e-3f)
            assertEquals(sqrt(PourFlow.GRAVITY * 2f / 3f * head), PourFlow.speedOver(head), 1e-4f)
        }
        // More head, more flow, faster.
        assertTrue(PourFlow.headFor(4f) > PourFlow.headFor(1f))
        assertEquals(0f, PourFlow.headFor(0f), 0f)
    }

    @Test
    fun theStreamFallsFreelyAndThinsAsItSpeedsUp() {
        // Falling d widths from rest takes √(2d/g); with a push down it takes less.
        assertEquals(sqrt(2f * 4f / PourFlow.GRAVITY), PourFlow.fallTime(4f), 1e-5f)
        assertTrue(PourFlow.fallTime(4f, down = 2f) < PourFlow.fallTime(4f))
        for (down in listOf(0f, 1.5f)) {
            val s = PourFlow.fallTime(3f, down)
            assertEquals(3f, PourFlow.fallen(s, down), 1e-3f)
        }
        // Continuity: flow = area × speed, so four times as fast is half as wide.
        assertEquals(PourFlow.width(2f, 1f) / 2f, PourFlow.width(2f, 4f), 1e-5f)
        val f = 0.4f
        assertTrue(PourFlow.thickness(f, 0.05f) < PourFlow.thickness(f, 0f))
        assertTrue(PourFlow.thickness(f, 0.2f) < PourFlow.thickness(f, 0.05f))
    }

    @Test
    fun aSloshSwingsAtTheFrequencyOfItsWavesAndDiesAway() {
        val omega = PourFlow.sloshFrequency(0.86f, 2f)
        // Deep liquid: ω² = g·π/width; shallow liquid sloshes slower.
        assertEquals(sqrt(PourFlow.GRAVITY * Math.PI.toFloat() / 0.86f), omega, 0.05f)
        assertTrue(PourFlow.sloshFrequency(0.86f, 0.1f) < omega)
        // A steady push leans the surface to the push; a short one rings and dies away.
        assertEquals(0.1f, PourFlow.slosh(3f, omega) { 0.1f }, 1e-3f)
        val kick = { t: Float -> if (t < 0.05f) 0.2f else 0f }
        val early = abs(PourFlow.slosh(0.1f, omega, kick))
        val late = abs(PourFlow.slosh(2.5f, omega, kick))
        assertTrue(early > 0.02f)
        assertTrue(late < early / 20f)
    }
}
