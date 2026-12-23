package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.DealMaker
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Decks
import io.github.fershibli.megagames.games.solitaire.Move
import io.github.fershibli.megagames.games.solitaire.Pile
import io.github.fershibli.megagames.games.solitaire.Solitaire
import io.github.fershibli.megagames.games.solitaire.SolitaireDeals
import io.github.fershibli.megagames.games.solitaire.SolitaireSim
import io.github.fershibli.megagames.games.solitaire.SolitaireState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Solitaire deals picked by how winnable they are (see [SolitaireDeals]). */
class SolitaireDealsTest {
    private val levels = listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)

    @Test
    fun everyLevelLandsInItsBandAndTheLevelsAreReallyDifferent() {
        for (draw in listOf(1, 3)) {
            val game = SolitaireDeals(draw)
            val averages = levels.map { level ->
                val band = game.band(level)
                val measured = (0 until 12).map { seed ->
                    val picked = DealMaker.make(game, level, Random(seed * 7 + draw))
                    assertTrue("turning $draw, $level, seed $seed: no deal in the band", picked.inBand)
                    assertTrue("turning $draw, $level: ${picked.winnability} outside $band", picked.winnability in band)
                    // Measured again, much more carefully and with other dice, it is still about the same.
                    SolitaireDeals(draw, playouts = 200).winnability(picked.deal, Random(1000 + seed))
                }
                val avg = measured.average()
                assertTrue("turning $draw, $level: average $avg far from $band", avg in (band.start - 0.12)..(band.endInclusive + 0.12))
                avg
            }
            assertTrue("turning $draw: Easy ${averages[0]} should beat Medium ${averages[1]}", averages[0] > averages[1] + 0.15)
            assertTrue("turning $draw: Medium ${averages[1]} should beat Hard ${averages[2]}", averages[1] > averages[2] + 0.1)
        }
    }

    @Test
    fun everyPickedDealCanBeWonWithTheRealRules() {
        for (draw in listOf(1, 3)) for (level in levels) for (seed in 0 until 5) {
            val deal = DealMaker.make(SolitaireDeals(draw), level, Random(seed + 50)).deal
            val sim = SolitaireSim(deal)
            val dice = Random(seed)
            var won = false
            for (attempt in 0 until 2000) {
                val trace = ArrayList<Int>()
                if (sim.play(dice, trace)) {
                    assertTrue("turning $draw, $level, seed $seed: the winning line does not win in the game", replay(deal, trace).won)
                    won = true
                    break
                }
            }
            assertTrue("turning $draw, $level, seed $seed: no win found", won)
        }
    }

    @Test
    fun thePlayoutsOnlyMakeMovesTheGameAllows() {
        // Any playout, won or lost, replays step by step with the game's own rules.
        var wins = 0
        for (draw in listOf(1, 3)) for (seed in 0 until 150) {
            val deal = SolitaireDeals(draw).deal(Random(seed))
            val sim = SolitaireSim(deal)
            val dice = Random(seed * 31 + 1)
            repeat(8) {
                val trace = ArrayList<Int>()
                val won = sim.play(dice, trace)
                val end = replay(deal, trace)
                if (won) {
                    wins++
                    assertTrue("turning $draw, seed $seed: the playout won but the game did not", end.won)
                }
            }
        }
        assertTrue("too few wins to prove anything: $wins", wins > 100)
    }

    @Test
    fun theSameDiceGiveTheSameDeal() {
        for (level in levels) {
            val a = DealMaker.make(SolitaireDeals(3), level, Random(42))
            val b = DealMaker.make(SolitaireDeals(3), level, Random(42))
            assertEquals(a.deal, b.deal)
            assertEquals(a.winnability, b.winnability, 0.0)
        }
    }

    @Test
    fun dealsAreMadeQuickly() {
        // A phone is slower than the machine running the tests: keep a wide margin under the
        // DealMaker's own budget (2.5 s), which stops the search on a very slow phone anyway.
        for (draw in listOf(1, 3)) for (level in levels) {
            val start = System.nanoTime()
            repeat(10) { DealMaker.make(SolitaireDeals(draw), level, Random(it + 300)) }
            val ms = (System.nanoTime() - start) / 1_000_000 / 10
            assertTrue("turning $draw, $level: $ms ms per deal", ms < 250)
        }
    }

    /** Plays [trace] (codes of [SolitaireSim]) with the game's rules, then lets the game finish by itself. */
    private fun replay(start: SolitaireState, trace: List<Int>): SolitaireState {
        var s = start
        for (t in trace) {
            s = when {
                t == SolitaireSim.T_DRAW -> Solitaire.tapStock(s)
                t < SolitaireSim.T_WASTE_HOME -> {
                    val c = t - SolitaireSim.T_COL_HOME
                    home(s, Pile.Column(c), s.tableau[c].lastIndex, s.tableau[c].last().card)
                }
                t == SolitaireSim.T_WASTE_HOME -> home(s, Pile.Waste, s.waste.lastIndex, s.waste.last())
                t < SolitaireSim.T_WASTE_COL -> {
                    val from = (t - SolitaireSim.T_RUN) / 10
                    val to = (t - SolitaireSim.T_RUN) % 10
                    Solitaire.apply(s, Move(Pile.Column(from), s.tableau[from].indexOfFirst { it.faceUp }, Pile.Column(to)))
                }
                else -> Solitaire.apply(s, Move(Pile.Waste, s.waste.lastIndex, Pile.Column(t - SolitaireSim.T_WASTE_COL)))
            } ?: throw AssertionError("step $t refused by the game")
        }
        while (!s.won) s = Solitaire.autoStep(s) ?: break
        return s
    }

    private fun home(s: SolitaireState, from: Pile, index: Int, card: Card): SolitaireState? {
        val f = s.foundations.indexOfFirst { it.isNotEmpty() && it.last().suit == card.suit }.takeIf { it >= 0 }
            ?: s.foundations.indexOfFirst { it.isEmpty() }
        return Solitaire.apply(s, Move(from, index, Pile.Foundation(f)))
    }

    @Test
    fun dealsAreFullDecks() {
        val s = SolitaireDeals(1).deal(Random(9))
        assertEquals(52, (s.stock + s.tableau.flatten().map { it.card }).toSet().size)
        assertEquals(SolitaireState.deal(Decks.standard(Random(9)), 1), s)
    }
}
