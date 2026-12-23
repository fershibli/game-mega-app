package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Decks
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.games.solitaire.Move
import io.github.fershibli.megagames.games.solitaire.Pile
import io.github.fershibli.megagames.games.solitaire.Solitaire
import io.github.fershibli.megagames.games.solitaire.SolitaireState
import io.github.fershibli.megagames.games.solitaire.SolitaireStyles
import io.github.fershibli.megagames.games.solitaire.TCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SolitaireTest {
    @Test
    fun dealHas52UniqueCardsInTheRightShape() {
        val s = SolitaireState.deal(Decks.standard(Random(3)), drawCount = 1)
        val all = s.stock + s.tableau.flatten().map { it.card }
        assertEquals(52, all.toSet().size)
        assertEquals((1..7).toList(), s.tableau.map { it.size })
        assertTrue(s.tableau.all { col -> col.last().faceUp && col.dropLast(1).none { it.faceUp } })
        assertEquals(24, s.stock.size)
    }

    @Test
    fun theStyleOfPlaySetsHowManyCardsAreTurned() {
        assertEquals(1, SolitaireStyles.drawCountOf("draw1"))
        assertEquals(3, SolitaireStyles.drawCountOf("draw3"))
        assertEquals(1, SolitaireStyles.drawCountOf(null)) // a game saved before the styles existed
        assertEquals(listOf("draw1", "draw3"), GameId.SOLITAIRE.variants.map { it.key })
        for (draw in listOf(1, 3)) {
            val s = SolitaireState.deal(Decks.standard(Random(1)), draw)
            assertEquals(draw, s.drawCount)
            assertEquals(-1, s.passesLeft) // both styles: unlimited passes through the deck
        }
    }

    @Test
    fun aGameSavedWithALimitOfPassesKeepsIt() {
        // Before the styles, Hard allowed 3 passes; such a saved game still plays by its rules.
        var s = SolitaireState.deal(Decks.standard(Random(1)), 3).copy(passesLeft = 2)
        repeat(8) { s = Solitaire.tapStock(s)!! } // 24 cards, 3 at a time
        assertTrue(s.stock.isEmpty())
        s = Solitaire.tapStock(s)!! // recycle 1
        assertEquals(1, s.passesLeft)
    }

    @Test
    fun movesFollowColorAndRank() {
        val s = SolitaireState(
            stock = emptyList(), waste = listOf(Card(Suit.HEARTS, 6)),
            foundations = List(4) { emptyList() },
            tableau = listOf(listOf(TCard(Card(Suit.SPADES, 7), true)), listOf(TCard(Card(Suit.DIAMONDS, 7), true))) + List(5) { emptyList() },
            drawCount = 1, passesLeft = -1,
        )
        assertNotNull(Solitaire.apply(s, Move(Pile.Waste, 0, Pile.Column(0))))
        assertNull(Solitaire.apply(s, Move(Pile.Waste, 0, Pile.Column(1))))
        assertNull(Solitaire.apply(s, Move(Pile.Waste, 0, Pile.Column(2)))) // only kings on empty columns
        val best = Solitaire.bestMove(s, Pile.Waste, 0)
        assertEquals(Pile.Column(0), best?.to)
    }

    @Test
    fun acesGoHomeAndUncoveredCardsFlip() {
        val s = SolitaireState(
            stock = emptyList(), waste = emptyList(), foundations = List(4) { emptyList() },
            tableau = listOf(listOf(TCard(Card(Suit.CLUBS, 9), false), TCard(Card(Suit.CLUBS, 1), true))) + List(6) { emptyList() },
            drawCount = 1, passesLeft = -1,
        )
        val m = Solitaire.bestMove(s, Pile.Column(0), 1)!!
        assertTrue(m.to is Pile.Foundation)
        val after = Solitaire.apply(s, m)!!
        assertTrue(after.tableau[0].single().faceUp)
        assertFalse(after.won)
    }
}
