package io.github.fershibli.megagames.games.sudoku

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

/** A complete grid: every row, column and box has the numbers 1 to 9 once. */
private const val SOLUTION =
    "534678912" +
        "672195348" +
        "198342567" +
        "859761423" +
        "426853791" +
        "713924856" +
        "961537284" +
        "287419635" +
        "345286179"

/** The square the hand fills: the only empty one of the top row, which misses only the 4. */
internal const val SUDOKU_LESSON_ROW_CELL = 2

/** The square the player fills: the only empty one of the middle column, which misses only the 5. */
internal const val SUDOKU_LESSON_COLUMN_CELL = 40

/** The square the player writes a note in and then fills with Hint (its answer is 2). */
internal const val SUDOKU_LESSON_NOTE_CELL = 60

/**
 * A game well under way, with a few empty squares. The top row and the middle column each miss a
 * single number, so the lesson can say which one without asking the player to work it out; the
 * other empty squares stay out of that row and that column.
 */
internal val sudokuLesson: SudokuState = run {
    val solution = SOLUTION.map { it - '0' }
    val empty = setOf(
        SUDOKU_LESSON_ROW_CELL, SUDOKU_LESSON_COLUMN_CELL, SUDOKU_LESSON_NOTE_CELL,
        10, 16, 18, 26, 29, 33, 35, 36, 43, 46, 50, 53, 55, 62, 66, 70, 72, 77, 80,
    )
    val givens = solution.mapIndexed { i, v -> if (i in empty) 0 else v }
    SudokuState(givens, solution, givens, selected = 12)
}

val sudokuTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(SudokuState.serializer(), sudokuLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_sudoku_goal, READ, "board"),
        TutorialStep(R.string.tutorial_sudoku_rule, READ, "box:0"),
        TutorialStep(R.string.tutorial_sudoku_choose, SHOW, "cell:$SUDOKU_LESSON_ROW_CELL"),
        TutorialStep(R.string.tutorial_sudoku_number, SHOW, "key:4"),
        TutorialStep(R.string.tutorial_sudoku_your_square, TRY, "cell:$SUDOKU_LESSON_COLUMN_CELL"),
        TutorialStep(R.string.tutorial_sudoku_your_number, TRY, "key:5"),
        TutorialStep(R.string.tutorial_sudoku_note_square, TRY, "cell:$SUDOKU_LESSON_NOTE_CELL"),
        TutorialStep(R.string.tutorial_sudoku_notes, TRY, "notes"),
        TutorialStep(R.string.tutorial_sudoku_note, TRY, "key:2"),
        TutorialStep(R.string.tutorial_sudoku_hint, TRY, "hint"),
        TutorialStep(R.string.tutorial_sudoku_end, READ),
    ),
)
