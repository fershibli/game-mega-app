package io.github.fershibli.megagames

import io.github.fershibli.megagames.core.DealMaker
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.RatedDeals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The shared picking of pseudo-random deals ([DealMaker]), with a made-up game. */
class RatedDealsTest {
    /** A "deal" is a number from a fixed list; its winnability is the number itself. */
    private class Fake(val values: List<Double>, val bands: Map<Difficulty, ClosedFloatingPointRange<Double>>) : RatedDeals<Double> {
        var dealt = 0
        override fun deal(random: Random): Double = values[dealt++ % values.size]
        override fun winnability(deal: Double, random: Random): Double = deal
        override fun band(difficulty: Difficulty) = bands.getValue(difficulty)
    }

    private val bands = mapOf(Difficulty.EASY to 0.6..1.0, Difficulty.MEDIUM to 0.2..0.59, Difficulty.HARD to 0.01..0.19)

    @Test
    fun theFirstDealInTheBandIsTaken() {
        val game = Fake(listOf(0.0, 0.1, 0.4, 0.9), bands)
        val picked = DealMaker.make(game, Difficulty.MEDIUM, Random(1))
        assertEquals(0.4, picked.deal, 0.0)
        assertEquals(3, picked.tries)
        assertTrue(picked.inBand)
    }

    @Test
    fun withoutAFitTheClosestWinnableDealIsUsed() {
        val game = Fake(listOf(0.0, 0.35, 0.0, 0.5), bands)
        val picked = DealMaker.make(game, Difficulty.EASY, Random(1), maxTries = 8)
        assertEquals(0.5, picked.deal, 0.0)
        assertFalse(picked.inBand)
        assertEquals(8, game.dealt)
    }

    @Test
    fun anUnwinnableDealIsTheLastResort() {
        // For Hard, 0.0 is closer to the band than 0.5, but it cannot be won.
        val picked = DealMaker.make(Fake(listOf(0.0, 0.5), bands), Difficulty.HARD, Random(1), maxTries = 4)
        assertEquals(0.5, picked.deal, 0.0)
    }

    @Test
    fun theTimeBudgetStopsTheSearch() {
        var now = 0L
        val game = Fake(listOf(0.0), bands)
        DealMaker.make(game, Difficulty.EASY, Random(1), maxTries = 1000, budgetMs = 50) { now += 10_000_000; now }
        assertTrue("dealt ${game.dealt}", game.dealt in 4..6)
    }
}
