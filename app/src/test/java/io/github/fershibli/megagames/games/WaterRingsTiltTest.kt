package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.games.waterrings.TiltMode
import io.github.fershibli.megagames.games.waterrings.tiltTarget
import io.github.fershibli.megagames.games.waterrings.wrapAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class WaterRingsTiltTest {
    private val quarter = PI.toFloat() / 4
    private val half = PI.toFloat() / 2

    @Test
    fun theModesAreTheGamesVariantsWithTheCalmestFirst() {
        assertEquals(listOf("tilt_none", "tilt_limited", "tilt_partial", "tilt_total"), GameId.WATER_RINGS.variants.map { it.key })
        assertEquals(TiltMode.NONE, TiltMode.of(GameId.WATER_RINGS.variant(null)?.key))
        assertEquals(TiltMode.TOTAL, TiltMode.of("tilt_total"))
        assertEquals(TiltMode.NONE, TiltMode.of("something else"))
    }

    @Test
    fun eachModeLetsThePhoneTurnTheWaterAsFarAsItsLimit() {
        val upright = 1f
        // No turning: the water never turns.
        assertEquals(0f, tiltTarget(TiltMode.NONE, 1.2f, upright), 1e-6f)
        // Limited: 45° to each side, 90° in all.
        assertEquals(0.3f, tiltTarget(TiltMode.LIMITED, 0.3f, upright), 1e-6f)
        assertEquals(quarter, tiltTarget(TiltMode.LIMITED, 1.2f, upright), 1e-6f)
        assertEquals(-quarter, tiltTarget(TiltMode.LIMITED, -2f, upright), 1e-6f)
        // Partial: 90° to each side, 180° in all.
        assertEquals(1.2f, tiltTarget(TiltMode.PARTIAL, 1.2f, upright), 1e-6f)
        assertEquals(half, tiltTarget(TiltMode.PARTIAL, 2.8f, upright), 1e-6f)
        assertEquals(-half, tiltTarget(TiltMode.PARTIAL, -2.8f, upright), 1e-6f)
        // Total: all the way round, upside down included.
        assertEquals(2.8f, tiltTarget(TiltMode.TOTAL, 2.8f, upright), 1e-6f)
        assertEquals(-2.8f, tiltTarget(TiltMode.TOTAL, 2 * PI.toFloat() - 2.8f, upright), 1e-5f)
    }

    @Test
    fun aPhoneLyingFlatLeavesTheWaterUpright() {
        assertEquals(0f, tiltTarget(TiltMode.TOTAL, 1.5f, 0.1f), 1e-6f)
        assertEquals(1.5f, tiltTarget(TiltMode.TOTAL, 1.5f, 0.9f), 1e-6f)
        val between = tiltTarget(TiltMode.TOTAL, 1.5f, 0.35f)
        assertTrue(between > 0f && between < 1.5f)
    }

    @Test
    fun anglesTakeTheShortWayRound() {
        assertEquals(-0.2f, wrapAngle(2 * PI.toFloat() - 0.2f), 1e-5f)
        assertEquals(0.3f, wrapAngle(0.3f), 1e-6f)
        assertEquals(PI.toFloat() - 0.1f, wrapAngle(-PI.toFloat() - 0.1f), 1e-5f)
    }
}
