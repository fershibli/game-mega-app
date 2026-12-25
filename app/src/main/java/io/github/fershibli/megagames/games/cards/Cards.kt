package io.github.fershibli.megagames.games.cards

import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
enum class Suit(val red: Boolean) { SPADES(false), HEARTS(true), DIAMONDS(true), CLUBS(false) }

/**
 * A playing card. [rank] is 1 (ace) to 13 (king), or 0 for a joker (the classic Canasta uses four:
 * one red and one black in each deck). [deck] tells apart identical cards when two decks are used
 * (Buraco), so every physical card is unique.
 */
@Serializable
data class Card(val suit: Suit, val rank: Int, val deck: Int = 0) {
    init {
        require(rank in 0..13) { "rank out of range: $rank" }
    }

    override fun toString(): String = "${rankLabel(rank)}${suit.name.first()}"

    companion object {
        /** The rank of a joker. */
        const val JOKER = 0

        fun rankLabel(rank: Int, french: Boolean = false): String = when (rank) {
            JOKER -> "★"
            1 -> "A"
            11 -> if (french) "V" else "J"
            12 -> if (french) "D" else "Q"
            13 -> if (french) "R" else "K"
            else -> rank.toString()
        }
    }

    val isJoker get() = rank == JOKER
}

object Decks {
    /** A shuffled 52-card deck. */
    fun standard(random: Random, deck: Int = 0): List<Card> =
        Suit.entries.flatMap { s -> (1..13).map { Card(s, it, deck) } }.shuffled(random)

    /** [count] decks shuffled together. */
    fun multi(count: Int, random: Random): List<Card> =
        (0 until count).flatMap { d -> Suit.entries.flatMap { s -> (1..13).map { Card(s, it, d) } } }.shuffled(random)

    /** [count] decks shuffled together, each with its red and its black joker. */
    fun multiWithJokers(count: Int, random: Random): List<Card> =
        (multi(count, random) + (0 until count).flatMap { d -> listOf(Card(Suit.HEARTS, Card.JOKER, d), Card(Suit.SPADES, Card.JOKER, d)) }).shuffled(random)
}
