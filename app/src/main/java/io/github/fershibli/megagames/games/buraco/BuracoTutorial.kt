package io.github.fershibli.megagames.games.buraco

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.games.cards.Suit.CLUBS
import io.github.fershibli.megagames.games.cards.Suit.DIAMONDS
import io.github.fershibli.megagames.games.cards.Suit.HEARTS
import io.github.fershibli.megagames.games.cards.Suit.SPADES

private fun cards(suit: Suit, vararg ranks: Int, deck: Int = 0) = ranks.map { Card(suit, it, deck) }

/**
 * The first turn of a game against the computer, with a short hand: 4♥ 5♥ 6♥ make a sequence at
 * once, the deck gives the 7♥ that goes on it, the 2♣ is there to point out a wild card and the
 * 3♠ is the card nobody needs, for the discard. Every card of the table is a different one, so
 * each can be named in the lesson.
 */
internal val buracoLesson: BuracoState = run {
    val stock = cards(DIAMONDS, 1, 3, 4, 5, 7, 10) + cards(CLUBS, 3, 8, 9, 10, 12, 13) +
        cards(SPADES, 2, 5, 6, 11, 12) + cards(HEARTS, 1, 2, 8, 13) + Card(HEARTS, 7)
    val mortos = listOf(
        cards(HEARTS, 1, 3, 5, 9, 11, deck = 1) + cards(SPADES, 4, 7, 13, deck = 1) + cards(CLUBS, 2, 6, 10, deck = 1),
        cards(DIAMONDS, 2, 6, 8, 12, deck = 1) + cards(CLUBS, 1, 5, 11, deck = 1) + cards(SPADES, 3, 9, 12, 1, deck = 1),
    )
    val you = cards(SPADES, 3) + cards(HEARTS, 4, 5, 6) + cards(CLUBS, 11, 2) + cards(DIAMONDS, 9, 12)
    val computer = cards(SPADES, 1) + cards(CLUBS, 4, 5, 6, 7) + cards(DIAMONDS, 8, 13) + cards(HEARTS, 3, 10, 11, 12)
    BuracoState(
        stock = stock,
        discard = listOf(Card(DIAMONDS, 11), Card(SPADES, 4)),
        mortos = mortos,
        hands = listOf(you, computer),
        melds = listOf(emptyList(), listOf(cards(SPADES, 8, 9, 10))),
    )
}

val buracoTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(BuracoState.serializer(), buracoLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_buraco_goal, READ, "hand"),
        TutorialStep(R.string.tutorial_buraco_draw, SHOW, "draw"),
        TutorialStep(R.string.tutorial_buraco_choose, SHOW, "cards:4H,5H,6H"),
        TutorialStep(R.string.tutorial_buraco_meld, TRY, "meld"),
        TutorialStep(R.string.tutorial_buraco_seven, TRY, "hand:7H"),
        TutorialStep(R.string.tutorial_buraco_add, TRY, "sequence:0"),
        TutorialStep(R.string.tutorial_buraco_wild, READ, "hand:2C"),
        TutorialStep(R.string.tutorial_buraco_canasta, READ, "sequence:0"),
        TutorialStep(R.string.tutorial_buraco_unneeded, TRY, "hand:3S"),
        TutorialStep(R.string.tutorial_buraco_discard, TRY, "discard"),
        TutorialStep(R.string.tutorial_buraco_end, READ, "morto"),
    ),
)
