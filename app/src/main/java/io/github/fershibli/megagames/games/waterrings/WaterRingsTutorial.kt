package io.github.fershibli.megagames.games.waterrings

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

/**
 * The lesson's tank: Easy, two pegs well apart (the left one worth 1 point, the right one 3) and
 * four rings on the bottom. The water keeps moving while each step is explained; the player
 * presses each pump once.
 */
internal val waterRingsLesson = WaterRingsState(
    difficulty = Difficulty.EASY,
    seed = 11L,
    pegs = listOf(RingPeg(0.32f, 0.86f, 1.14f, 1), RingPeg(0.68f, 0.98f, 1.26f, 3)),
    onPeg = List(WaterRings.rings(Difficulty.EASY)) { -1 },
    lesson = true,
)

val waterRingsTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(WaterRingsState.serializer(), waterRingsLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_waterrings_goal, READ, "tank"),
        TutorialStep(R.string.tutorial_waterrings_pegs, READ, "pegs"),
        TutorialStep(R.string.tutorial_waterrings_left, TRY, "left"),
        TutorialStep(R.string.tutorial_waterrings_rings, READ, "tank"),
        TutorialStep(R.string.tutorial_waterrings_right, TRY, "right"),
        TutorialStep(R.string.tutorial_waterrings_status, READ, "status"),
        TutorialStep(R.string.tutorial_waterrings_end, READ),
    ),
)
