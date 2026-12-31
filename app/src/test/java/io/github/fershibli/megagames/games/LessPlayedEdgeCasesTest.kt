package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.games.freecell.FreeCell
import io.github.fershibli.megagames.games.freecell.FreeCellState
import io.github.fershibli.megagames.games.merge.MergeRules
import io.github.fershibli.megagames.games.parking.Parking
import io.github.fershibli.megagames.games.solitaire.TCard
import io.github.fershibli.megagames.games.spider.Spider
import io.github.fershibli.megagames.games.spider.SpiderState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import kotlin.random.Random

/**
 * Edge cases of games that change less often. Tests marked [Ignore] describe a known bug:
 * they fail today and should be switched on by the change that fixes it.
 */
class LessPlayedEdgeCasesTest {
    private fun up(suit: Suit, rank: Int, deck: Int = 0) = TCard(Card(suit, rank, deck), true)
    private fun down(suit: Suit, rank: Int, deck: Int = 0) = TCard(Card(suit, rank, deck), false)

    /** Six runs done and three rows dealt: 104 - 78 - 20 = 6 cards left on the table, 20 in the stock. */
    private fun spiderWithFewCards(): SpiderState {
        val stock = (0 until 20).map { Card(Suit.SPADES, 1 + it % 13, 7) }
        val tableau = (0 until Spider.COLUMNS).map { c -> if (c < 6) listOf(up(Suit.SPADES, 13 - c, 6)) else emptyList() }
        return SpiderState(1, stock, tableau, done = List(6) { Suit.SPADES })
    }

    @Test
    fun spiderStillBlocksDealingOverAnEmptyColumnWhenThereAreEnoughCards() {
        val tableau = (0 until Spider.COLUMNS).map { c -> if (c == 0) emptyList() else listOf(down(Suit.HEARTS, c), up(Suit.SPADES, 13, c % 2)) }
        val s = SpiderState(1, List(10) { Card(Suit.SPADES, 1, 0) }, tableau)
        assertFalse(s.canDeal)
        assertNull(Spider.dealRow(s))
    }

    @Test
    fun spiderCanDealWhenThereAreFewerCardsThanColumns() {
        val s = spiderWithFewCards()
        assertTrue(s.canDeal)
        assertNotNull(Spider.dealRow(s))
    }

    @Test
    fun freeCellRunIntoAnEmptyColumnCountsOneEmptyColumnLess() {
        val columns = List(FreeCell.COLUMNS) { c -> if (c == 0) emptyList() else listOf(Card(Suit.CLUBS, 1 + c, 0)) }
        val cells = listOf(Card(Suit.HEARTS, 1, 0), Card(Suit.HEARTS, 2, 0), Card(Suit.HEARTS, 3, 0), null)
        val s = FreeCellState(columns, cells)
        assertEquals(4, FreeCell.maxRun(s, toEmptyColumn = false))
        assertEquals(2, FreeCell.maxRun(s, toEmptyColumn = true))
    }

    @Test
    fun parkingStartsAreAlwaysSolvable() {
        for (d in listOf(Difficulty.EASY, Difficulty.MEDIUM)) for (seed in 1..6) {
            val s = Parking.newGame(d, Random(seed))
            assertNotNull("$d seed $seed", Parking.solve(s.vehicles, s.start))
        }
    }

    @Ignore("Bug: the search for a new puzzle stops at 60,000 arrangements, so the fewest moves shown can be higher than the real shortest way out")
    @Test
    fun parkingFewestMovesMatchesTheShortestWayOut() {
        for (d in listOf(Difficulty.MEDIUM, Difficulty.HARD)) for (seed in 1..12) {
            val s = Parking.newGame(d, Random(seed))
            val best = Parking.solve(s.vehicles, s.start)!!.size
            assertEquals("$d seed $seed", best, s.par)
        }
    }

    @Ignore("Bug: the Merge score goes straight to the screen, so it can show a number with 1000 in it (rules/02 says never)")
    @Test
    fun mergeScoreNeverShowsAThousand() {
        val seen = mutableListOf<Int>()
        for (seed in 1L..40L) {
            var s = MergeRules.newGame(Difficulty.MEDIUM, seed)
            val random = Random(seed)
            while (MergeRules.canMove(s) && s.moves < 3000) {
                s = MergeRules.move(s, MergeRules.DIRECTIONS[random.nextInt(4)])?.first ?: continue
                seen += s.score
            }
        }
        assertTrue(seen.filter { "1000" in it.toString() }.toString(), seen.none { "1000" in it.toString() })
    }
}
