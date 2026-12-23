package io.github.fershibli.megagames.games.crossing

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

/**
 * The lesson crossing ([Crossing.lessonLanes]) stands still while it is explained:
 * - the hand hops the animal onto the road, where the cars leave its column free;
 * - the player hops it onto the strip of grass, then onto the log in the river.
 */
internal val crossingLesson = Crossing.newGame(Difficulty.EASY, 0).copy(lesson = true)

val crossingTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(CrossingState.serializer(), crossingLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_crossing_goal, READ, "board"),
        TutorialStep(R.string.tutorial_crossing_animal, READ, "animal"),
        TutorialStep(R.string.tutorial_crossing_hop, SHOW, "up"),
        TutorialStep(R.string.tutorial_crossing_road, READ, "row:1"),
        TutorialStep(R.string.tutorial_crossing_your_hop, TRY, "up"),
        TutorialStep(R.string.tutorial_crossing_grass, READ, "row:2"),
        TutorialStep(R.string.tutorial_crossing_river, READ, "row:3"),
        TutorialStep(R.string.tutorial_crossing_log, TRY, "up"),
        TutorialStep(R.string.tutorial_crossing_hearts, READ, "status"),
        TutorialStep(R.string.tutorial_crossing_pause, READ, "pause"),
        TutorialStep(R.string.tutorial_crossing_end, READ),
    ),
)
