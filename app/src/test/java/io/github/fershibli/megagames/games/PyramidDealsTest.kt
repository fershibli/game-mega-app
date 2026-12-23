package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.DealMaker
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.pyramid.PyPick
import io.github.fershibli.megagames.games.pyramid.Pyramid
import io.github.fershibli.megagames.games.pyramid.PyramidDeals
import io.github.fershibli.megagames.games.pyramid.PyramidSim
import io.github.fershibli.megagames.games.pyramid.PyramidState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Pyramid deals picked by how winnable they are with the level's own passes (see [PyramidDeals]). */
class PyramidDealsTest {
    private val levels = listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)

    @Test
    fun everyLevelLandsInItsBandWithItsOwnPasses() {
        val averages = levels.map { level ->
            val game = PyramidDeals(level)
            val band = game.band(level)
            (0 until 12).map { seed ->
                val picked = DealMaker.make(game, level, Random(seed * 13L + level.ordinal), maxTries = PyramidDeals.MAX_TRIES)
                assertTrue("$level, seed $seed: no deal in the band", picked.inBand)
                assertEquals(Pyramid.passesFor(level), picked.deal.passesLeft)
                assertTrue("$level: ${picked.winnability} outside $band", picked.winnability in band)
                PyramidDeals(level, playouts = 200).winnability(picked.deal, Random(2000L + seed))
            }.average()
        }
        assertTrue("Easy ${averages[0]} should be well above 0.6", averages[0] > 0.7)
        assertTrue("Medium ${averages[1]} should sit between 0.2 and 0.6", averages[1] in 0.15..0.6)
        assertTrue("Hard ${averages[2]} must be winnable", averages[2] > 0.0)
    }

    @Test
    fun everyPickedDealCanBeClearedWithTheRealRulesAndItsPasses() {
        for (level in levels) for (seed in 0 until 6) {
            val deal = Pyramid.deal(level, Random(seed + 70L))
            val sim = PyramidSim(deal)
            val dice = Random(seed.toLong())
            var won = false
            for (attempt in 0 until 3000) {
                val trace = ArrayList<Int>()
                if (sim.play(dice, trace)) {
                    assertTrue("$level, seed $seed: the winning line does not clear the pyramid in the game", replay(deal, trace).won)
                    won = true
                    break
                }
            }
            assertTrue("$level, seed $seed: no win found", won)
        }
    }

    @Test
    fun thePlayoutsOnlyMakeMovesTheGameAllows() {
        var wins = 0
        for (level in levels) for (seed in 0 until 100) {
            val deal = PyramidDeals(level).deal(Random(seed.toLong()))
            val sim = PyramidSim(deal)
            val dice = Random(seed * 17L + 3)
            repeat(6) {
                val trace = ArrayList<Int>()
                val won = sim.play(dice, trace)
                val end = replay(deal, trace)
                if (won) { wins++; assertTrue("$level, seed $seed: the playout won but the game did not", end.won) }
            }
        }
        assertTrue("too few wins to prove anything: $wins", wins > 100)
    }

    @Test
    fun onePassMakesMostRandomDealsImpossibleForASensiblePlayer() {
        // Why the deal must be checked with the level's own passes: with one pass, almost no
        // random deal is ever cleared; with unlimited passes, a good share is.
        val dice = Random(5)
        val hard = (0 until 200).count { PyramidDeals(Difficulty.HARD).let { g -> g.winnability(g.deal(dice), dice) > 0 } }
        val easy = (0 until 200).count { PyramidDeals(Difficulty.EASY).let { g -> g.winnability(g.deal(dice), dice) > 0 } }
        assertTrue("one pass: $hard of 200, unlimited: $easy of 200", hard * 5 < easy)
    }

    @Test
    fun theSameDiceGiveTheSameDeal() {
        for (level in levels) assertEquals(Pyramid.deal(level, Random(42)), Pyramid.deal(level, Random(42)))
    }

    @Test
    fun dealsAreMadeQuickly() {
        for (level in levels) {
            val start = System.nanoTime()
            repeat(10) { Pyramid.deal(level, Random(it + 400L)) }
            val ms = (System.nanoTime() - start) / 1_000_000 / 10
            assertTrue("$level: $ms ms per deal", ms < 250)
        }
    }

    /** Plays [trace] (codes of [PyramidSim]) with the game's own rules. */
    private fun replay(start: PyramidState, trace: List<Int>): PyramidState {
        var s = start
        for (t in trace) {
            s = when {
                t >= PyramidSim.T_TWO -> {
                    val ab = t - PyramidSim.T_TWO
                    Pyramid.remove(s, PyPick.Pyramid(ab / 100), PyPick.Pyramid(ab % 100))
                }
                t >= PyramidSim.T_WITH_WASTE -> Pyramid.remove(s, PyPick.Pyramid(t - PyramidSim.T_WITH_WASTE), PyPick.Waste)
                t >= PyramidSim.T_ONE -> Pyramid.remove(s, PyPick.Pyramid(t - PyramidSim.T_ONE))
                t == PyramidSim.T_WASTE -> Pyramid.remove(s, PyPick.Waste)
                else -> Pyramid.tapStock(s)
            } ?: throw AssertionError("step $t refused by the game")
        }
        return s
    }
}
