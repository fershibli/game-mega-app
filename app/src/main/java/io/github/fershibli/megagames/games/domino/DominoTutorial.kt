package io.github.fershibli.megagames.games.domino

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

/**
 * A hand of two under way: 2-4 on the table, your turn. In a lesson the computer answers with its
 * first move ([DominoAi.lessonStep]), and the tiles are placed so that move is the one the lesson
 * speaks of:
 * - the hand plays 4-6 on the 4; the computer answers 6-3 on the 6 (ends 2 and 3);
 * - you play 3-5 on the 3; the computer answers 1-2 on the 2 (ends 1 and 5);
 * - none of your tiles has a 1 or a 5: you buy, and the tile bought is 5-6, which fits the 5.
 */
internal val dominoLesson = DominoState(
    seats = 2,
    hands = listOf(
        listOf(Tile(4, 6), Tile(3, 5), Tile(0, 3), Tile(0, 4)),
        listOf(Tile(3, 6), Tile(1, 2), Tile(1, 1), Tile(0, 0)),
    ),
    line = listOf(Placed(2, 4)),
    stock = listOf(Tile(5, 6), Tile(2, 2), Tile(3, 3), Tile(4, 4), Tile(0, 1), Tile(2, 5)),
    turn = 0,
    lacks = listOf(0, 0),
    round = 1,
)

val dominoTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(DominoState.serializer(), dominoLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_domino_goal, READ, "line"),
        TutorialStep(R.string.tutorial_domino_ends, READ, "line"),
        TutorialStep(R.string.tutorial_domino_choose, SHOW, "hand:4-6"),
        TutorialStep(R.string.tutorial_domino_place, SHOW, "end:right"),
        TutorialStep(R.string.tutorial_domino_answer, READ, "line"),
        TutorialStep(R.string.tutorial_domino_your_tile, TRY, "hand:3-5"),
        TutorialStep(R.string.tutorial_domino_your_end, TRY, "end:right"),
        TutorialStep(R.string.tutorial_domino_no_fit, READ, "hand"),
        TutorialStep(R.string.tutorial_domino_buy, TRY, "draw"),
        TutorialStep(R.string.tutorial_domino_bought, TRY, "hand:5-6"),
        TutorialStep(R.string.tutorial_domino_bought_end, TRY, "end:right"),
        TutorialStep(R.string.tutorial_domino_points, READ),
        TutorialStep(R.string.tutorial_domino_end, READ),
    ),
)
