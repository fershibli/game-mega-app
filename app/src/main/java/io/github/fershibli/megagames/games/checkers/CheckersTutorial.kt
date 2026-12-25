package io.github.fershibli.megagames.games.checkers

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

/** Squares of the lesson's 8×8 board (row × 8 + column, row 0 on the computer's side). */
private fun square(row: Int, col: Int) = row * 8 + col

/** The piece the hand moves forward, and where it goes. */
internal val CHECKERS_LESSON_FIRST = square(5, 2)
internal val CHECKERS_LESSON_FIRST_TO = square(4, 3)

/** The computer's piece that answers by stepping next to it, so it can be taken. */
internal val CHECKERS_LESSON_ANSWER = square(2, 5)
internal val CHECKERS_LESSON_ANSWER_TO = square(3, 4)

/** The piece one step from the far end, and the square where it becomes a king. */
internal val CHECKERS_LESSON_KING = square(1, 2)
internal val CHECKERS_LESSON_CROWN = square(0, 3)

/**
 * A game well under way, played with the Brazilian rules (the lesson's). In a lesson the computer
 * answers with its first legal move ([Checkers.legalMoves]), and the pieces are placed so that
 * move is always the one the lesson speaks of:
 * - after the hand's move, the computer's piece on [CHECKERS_LESSON_ANSWER] steps next to it;
 * - the player then has a single capture, over that piece;
 * - the computer's piece on (3, 0) walks down the left side, far from the player's pieces;
 * - the player's piece on [CHECKERS_LESSON_KING] has the far row free, and nothing to take.
 */
internal val checkersLesson: CheckersState = run {
    val board = IntArray(64)
    for (sq in listOf(CHECKERS_LESSON_FIRST, CHECKERS_LESSON_KING, square(6, 1), square(7, 0), square(7, 4))) board[sq] = Checkers.MAN
    for (sq in listOf(CHECKERS_LESSON_ANSWER, square(3, 0), square(4, 7))) board[sq] = -Checkers.MAN
    CheckersState(board.toList())
}

val checkersTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(CheckersState.serializer(), checkersLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_checkers_goal, READ, "board"),
        TutorialStep(R.string.tutorial_checkers_move, READ, "square:$CHECKERS_LESSON_FIRST"),
        TutorialStep(R.string.tutorial_checkers_choose, SHOW, "square:$CHECKERS_LESSON_FIRST"),
        TutorialStep(R.string.tutorial_checkers_go, SHOW, "square:$CHECKERS_LESSON_FIRST_TO"),
        TutorialStep(R.string.tutorial_checkers_capture, READ, "square:$CHECKERS_LESSON_ANSWER_TO"),
        TutorialStep(R.string.tutorial_checkers_your_piece, TRY, "square:$CHECKERS_LESSON_FIRST_TO"),
        TutorialStep(R.string.tutorial_checkers_jump, TRY, "square:$CHECKERS_LESSON_ANSWER"),
        TutorialStep(R.string.tutorial_checkers_far, READ, "square:$CHECKERS_LESSON_KING"),
        TutorialStep(R.string.tutorial_checkers_king_piece, TRY, "square:$CHECKERS_LESSON_KING"),
        TutorialStep(R.string.tutorial_checkers_crown, TRY, "square:$CHECKERS_LESSON_CROWN"),
        TutorialStep(R.string.tutorial_checkers_king, READ, "square:$CHECKERS_LESSON_CROWN"),
        TutorialStep(R.string.tutorial_checkers_end, READ),
    ),
)
