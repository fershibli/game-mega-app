package io.github.fershibli.megagames.games.tranca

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
 * The first turn of a hand against the computer. The 8♠ on top of the pile makes a set with the
 * 8♣ and 8♦ of the hand, so the pile can be taken; the 4♥ under it completes 4♥ 5♥ 6♥; the 2♣ is
 * there to point out a wild card, a red 3 already lies on your side, and the 3♠ is discarded to
 * lock the pile. Every card of the table is a different one, so each can be named in the lesson.
 */
internal val trancaLesson: TrancaState = run {
    val stock = cards(DIAMONDS, 1, 4, 5, 7, 10) + cards(CLUBS, 5, 9, 10, 12, 13) +
        cards(SPADES, 4, 5, 6, 12) + cards(HEARTS, 1, 2, 9, 13)
    val mortos = listOf(
        cards(HEARTS, 1, 5, 7, 9, 11, deck = 1) + cards(SPADES, 4, 7, 13, deck = 1) + cards(CLUBS, 2, 6, 10, deck = 1),
        cards(DIAMONDS, 2, 6, 8, 12, deck = 1) + cards(CLUBS, 1, 5, 11, deck = 1) + cards(SPADES, 6, 9, 12, 1, deck = 1),
    )
    val you = cards(HEARTS, 5, 6) + cards(CLUBS, 8, 2) + cards(DIAMONDS, 8, 9, 12) + cards(SPADES, 3, 13)
    val computer = cards(SPADES, 1, 7) + cards(CLUBS, 4, 6, 7) + cards(DIAMONDS, 6, 11, 13) + cards(HEARTS, 10, 11, 12)
    TrancaState(
        stock = stock,
        discard = listOf(Card(CLUBS, 11), Card(HEARTS, 4), Card(SPADES, 8)),
        mortos = mortos,
        hands = listOf(you, computer),
        melds = listOf(emptyList(), listOf(cards(SPADES, 9, 10, 11))),
        redThrees = listOf(listOf(Card(HEARTS, 3)), emptyList()),
        tookMorto = listOf(false, false),
    )
}

val trancaTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(TrancaState.serializer(), trancaLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_tranca_goal, READ, "hand"),
        TutorialStep(R.string.tutorial_tranca_pile, READ, "pile"),
        TutorialStep(R.string.tutorial_tranca_choose_set, SHOW, "cards:8C,8D"),
        TutorialStep(R.string.tutorial_tranca_take, TRY, "pile"),
        TutorialStep(R.string.tutorial_tranca_choose_run, SHOW, "cards:4H,5H,6H"),
        TutorialStep(R.string.tutorial_tranca_meld, TRY, "meld"),
        TutorialStep(R.string.tutorial_tranca_wild, READ, "hand:2C"),
        TutorialStep(R.string.tutorial_tranca_canasta, READ, "game:0"),
        TutorialStep(R.string.tutorial_tranca_red, READ, "red"),
        TutorialStep(R.string.tutorial_tranca_black, TRY, "hand:3S"),
        TutorialStep(R.string.tutorial_tranca_discard, TRY, "discard"),
        TutorialStep(R.string.tutorial_tranca_end, READ, "morto"),
    ),
)
