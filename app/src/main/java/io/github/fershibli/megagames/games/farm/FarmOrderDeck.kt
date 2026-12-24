package io.github.fershibli.megagames.games.farm

/** How an order left the board: delivered (or sold, for animals), or swapped by "Another order". */
internal enum class Departure { DELIVERED, SKIPPED }

/** How a card came onto the screen: with the window, after a delivery or after "Another order". */
internal enum class Arrival { OPENED, AFTER_DELIVERY, AFTER_SKIP }

/**
 * One order card on screen. [key] stays the same while the card is there, so a card is always the
 * same order. [departure] is how its order left the board (null while it is still on it); a card
 * that left keeps its [order] and the farm as it was [before], so it goes on showing what it asked
 * for while it plays its way out.
 */
internal data class DeckCard(
    val key: Int,
    val arrival: Arrival = Arrival.OPENED,
    val departure: Departure? = null,
    val order: Order? = null,
    val before: FarmWorld? = null,
)

/**
 * The order cards of the orders window, in the order they are shown: one for each order on the
 * board, in the board's order, plus the cards of orders that just left and are still on their way
 * out. Delivering an order does not turn its card into the next order: the card leaves as itself
 * and the new order comes in as a card of its own, so it is plain that something changed.
 *
 * Only the screen keeps it; nothing here is saved.
 */
internal data class OrderDeck(val cards: List<DeckCard>, val nextKey: Int) {
    /** The cards of the orders still on the board, in the board's order. */
    val live: List<DeckCard> get() = cards.filter { it.departure == null }

    /** Whether it has a card for each of [orders] (otherwise the board changed elsewhere and the deck starts afresh). */
    fun fits(orders: List<Order>): Boolean = live.size == orders.size

    /**
     * The order in [index] of the board was delivered: its card stays where it is to play its way
     * out, and the order that fills the board comes in at the end, where [FarmRules.fillOrders] puts it.
     */
    fun delivered(index: Int, before: FarmWorld): OrderDeck = leave(index, before, Departure.DELIVERED)

    /** The order in [index] was swapped by "Another order": its card plays its way out and the new one comes in right below it. */
    fun skipped(index: Int, before: FarmWorld): OrderDeck = leave(index, before, Departure.SKIPPED)

    /** The card [key] finished its way out. */
    fun removed(key: Int): OrderDeck = copy(cards = cards.filterNot { it.key == key })

    private fun leave(index: Int, before: FarmWorld, departure: Departure): OrderDeck {
        val order = before.orders.getOrNull(index) ?: return this
        val leaving = live.getOrNull(index) ?: return this
        val at = cards.indexOf(leaving)
        val gone = cards.toMutableList().apply { this[at] = leaving.copy(departure = departure, order = order, before = before) }
        val fresh = DeckCard(nextKey, if (departure == Departure.DELIVERED) Arrival.AFTER_DELIVERY else Arrival.AFTER_SKIP)
        if (departure == Departure.DELIVERED) gone.add(fresh) else gone.add(at + 1, fresh)
        return OrderDeck(gone, nextKey + 1)
    }

    companion object {
        /** A card for each of [count] orders, as they are when the window opens. */
        fun of(count: Int): OrderDeck = OrderDeck(List(count) { DeckCard(it) }, count)
    }
}
