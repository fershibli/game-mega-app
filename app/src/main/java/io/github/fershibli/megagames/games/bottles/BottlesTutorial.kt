package io.github.fershibli.megagames.games.bottles

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

private const val RED = 0
private const val BLUE = 1
private const val YELLOW = 3

/**
 * Five small bottles of four doses, three colors and two empty bottles:
 * - the hand pours the two blues on top of bottle 0 into the empty bottle 3;
 * - the player pours the blue of bottle 1 onto them;
 * - Hint then points at the red of bottle 2, which goes onto the red of bottle 1.
 */
internal val bottlesLesson = BottlesState(
    capacity = 4,
    start = listOf(
        listOf(RED, YELLOW, BLUE, BLUE),
        listOf(RED, YELLOW, RED, BLUE),
        listOf(BLUE, YELLOW, YELLOW, RED),
        emptyList(),
        emptyList(),
    ),
)

val bottlesTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(BottlesState.serializer(), bottlesLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_bottles_goal, READ, "board"),
        TutorialStep(R.string.tutorial_bottles_top, READ, "bottle:0"),
        TutorialStep(R.string.tutorial_bottles_pick, SHOW, "bottle:0"),
        TutorialStep(R.string.tutorial_bottles_pour, SHOW, "bottle:3"),
        TutorialStep(R.string.tutorial_bottles_your_pick, TRY, "bottle:1"),
        TutorialStep(R.string.tutorial_bottles_your_pour, TRY, "bottle:3"),
        TutorialStep(R.string.tutorial_bottles_rule, READ, "bottle:2"),
        TutorialStep(R.string.tutorial_bottles_hint, TRY, "hint"),
        TutorialStep(R.string.tutorial_bottles_hint_from, TRY, "bottle:2"),
        TutorialStep(R.string.tutorial_bottles_hint_to, TRY, "bottle:1"),
        TutorialStep(R.string.tutorial_bottles_undo, READ, "undo"),
        TutorialStep(R.string.tutorial_bottles_end, READ),
    ),
)
