package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.games.farm.Arrival
import io.github.fershibli.megagames.games.farm.Departure
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Order
import io.github.fershibli.megagames.games.farm.OrderDeck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The order cards on screen: a delivered order leaves as its own card and the next one comes in as a new card. */
class FarmOrderDeckTest {
    private val board = FarmWorld(
        barn = mapOf("egg" to 9),
        orders = listOf(Order(mapOf("egg" to 2), 40), Order(mapOf("milk" to 1), 60), Order(mapOf("wool" to 1), 70)),
    )

    @Test
    fun theWindowOpensWithACardForEachOrder() {
        val deck = OrderDeck.of(3)
        assertEquals(listOf(0, 1, 2), deck.cards.map { it.key })
        assertTrue(deck.cards.all { it.arrival == Arrival.OPENED && it.departure == null })
        assertTrue(deck.fits(board.orders))
        assertFalse(deck.fits(board.orders.drop(1)))
    }

    @Test
    fun aDeliveredOrderStaysInItsPlaceToLeaveAndTheNewOneComesInAtTheEnd() {
        val deck = OrderDeck.of(3).delivered(1, board)
        // The other two keep their cards, the delivered card stays where it was, and a new card closes the list.
        assertEquals(listOf(0, 1, 2, 3), deck.cards.map { it.key })
        val gone = deck.cards[1]
        assertEquals(Departure.DELIVERED, gone.departure)
        assertEquals(board.orders[1], gone.order)
        assertSame(board, gone.before)
        assertEquals(Arrival.AFTER_DELIVERY, deck.cards[3].arrival)
        // The live cards are in the board's order after the delivery: the first, the third and the new one.
        assertEquals(listOf(0, 2, 3), deck.live.map { it.key })
        assertTrue(deck.fits(FarmRules.deliver(board, 0, 0L).orders))
        assertEquals(4, deck.nextKey)
    }

    @Test
    fun anotherOrderPutsTheNewCardRightBelowTheOneThatLeaves() {
        val deck = OrderDeck.of(3).skipped(0, board)
        assertEquals(listOf(0, 3, 1, 2), deck.cards.map { it.key })
        assertEquals(Departure.SKIPPED, deck.cards[0].departure)
        assertEquals(Arrival.AFTER_SKIP, deck.cards[1].arrival)
        assertNull(deck.cards[1].departure)
        assertEquals(listOf(3, 1, 2), deck.live.map { it.key })
    }

    @Test
    fun theIndexCountsOnlyTheOrdersStillOnTheBoard() {
        // The first card is still leaving when the second live order (the third card) is delivered.
        val first = OrderDeck.of(3).delivered(0, board)
        val after = FarmRules.deliver(board, 0, 0L)
        val deck = first.delivered(1, after)
        assertEquals(Departure.DELIVERED, deck.cards[2].departure)
        assertEquals(after.orders[1], deck.cards[2].order)
        assertEquals(listOf(1, 3, 4), deck.live.map { it.key })
    }

    @Test
    fun aCardThatLeftIsTakenOffOnceItIsOutOfSight() {
        val deck = OrderDeck.of(3).delivered(2, board).removed(2)
        assertEquals(listOf(0, 1, 3), deck.cards.map { it.key })
        assertTrue(deck.cards.none { it.departure != null })
    }

    @Test
    fun anOrderNotOnTheBoardChangesNothing() {
        val deck = OrderDeck.of(3)
        assertSame(deck, deck.delivered(5, board))
        assertSame(deck, deck.skipped(-1, board))
    }
}
