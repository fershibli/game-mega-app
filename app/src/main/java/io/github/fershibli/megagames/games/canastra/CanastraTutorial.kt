package io.github.fershibli.megagames.games.canastra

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
 * An early turn by the Brazilian rules. The 6♥ on top of the pile completes 4♥ 5♥ 6♥, the 2♣ is
 * there to point out a wild card and the K♠ is the card to throw away. Every card in hand and in
 * the pile is a different one, so each can be named in the lesson.
 */
internal val canastraLesson = CanastraState(
    rules = CanastraRules.BRAZILIAN,
    stock = cards(DIAMONDS, 1, 4, 5, 7, 10) + cards(CLUBS, 5, 9, 10, 12, 13) + cards(SPADES, 4, 5, 6, 12) + cards(HEARTS, 1, 2, 9, 13),
    discard = listOf(Card(CLUBS, 11), Card(HEARTS, 6)),
    mortos = listOf(
        cards(HEARTS, 1, 5, 7, 9, 11, deck = 1) + cards(SPADES, 4, 7, 13, deck = 1) + cards(CLUBS, 2, 6, 10, deck = 1),
        cards(DIAMONDS, 2, 6, 8, 12, deck = 1) + cards(CLUBS, 1, 5, 11, deck = 1) + cards(SPADES, 6, 9, 12, 1, deck = 1),
    ),
    hands = listOf(
        cards(HEARTS, 4, 5) + cards(CLUBS, 8, 2) + cards(DIAMONDS, 8, 9, 12) + cards(SPADES, 3, 13),
        cards(SPADES, 1, 7) + cards(CLUBS, 4, 6, 7) + cards(DIAMONDS, 6, 11, 13) + cards(HEARTS, 10, 11, 12),
    ),
    melds = listOf(emptyList(), listOf(cards(SPADES, 9, 10, 11))),
    redThrees = listOf(emptyList(), emptyList()),
    tookMorto = listOf(false, false),
)

val canastraTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(CanastraState.serializer(), canastraLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_canastra_goal, READ, "hand"),
        TutorialStep(R.string.tutorial_canastra_pile, READ, "pile"),
        TutorialStep(R.string.tutorial_canastra_take, TRY, "pile"),
        TutorialStep(R.string.tutorial_canastra_choose, SHOW, "cards:4H,5H,6H"),
        TutorialStep(R.string.tutorial_canastra_meld, TRY, "meld"),
        TutorialStep(R.string.tutorial_canastra_wild, READ, "hand:2C"),
        TutorialStep(R.string.tutorial_canastra_canasta, READ, "game:0"),
        TutorialStep(R.string.tutorial_canastra_lock, READ, "pile"),
        TutorialStep(R.string.tutorial_canastra_king, TRY, "hand:KS"),
        TutorialStep(R.string.tutorial_canastra_discard, TRY, "discard"),
        TutorialStep(R.string.tutorial_canastra_end, READ, "morto"),
    ),
)
