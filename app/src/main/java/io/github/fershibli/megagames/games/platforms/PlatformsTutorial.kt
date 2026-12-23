package io.github.fershibli.megagames.games.platforms

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

/**
 * The lesson's stage ([Platforms.lessonStage]): flat ground, a small pond, a flag, a sleeping snail
 * and the cottage. In the lesson each press walks the cat to its next stop by itself:
 * - the hand walks the cat to the edge of the pond;
 * - the player jumps over the pond, then walks the cat to the flag.
 */
internal val platformsLesson = Platforms.newGame(Difficulty.EASY, 0).copy(lesson = true)

val platformsTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(PlatformsState.serializer(), platformsLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_platforms_goal, READ, "board"),
        TutorialStep(R.string.tutorial_platforms_cat, READ, "cat"),
        TutorialStep(R.string.tutorial_platforms_walk, SHOW, "right"),
        TutorialStep(R.string.tutorial_platforms_pond, READ, "pond"),
        TutorialStep(R.string.tutorial_platforms_jump, TRY, "jump"),
        TutorialStep(R.string.tutorial_platforms_flag, READ, "flag"),
        TutorialStep(R.string.tutorial_platforms_your_walk, TRY, "right"),
        TutorialStep(R.string.tutorial_platforms_snail, READ, "snail"),
        TutorialStep(R.string.tutorial_platforms_hearts, READ, "status"),
        TutorialStep(R.string.tutorial_platforms_pause, READ, "pause"),
        TutorialStep(R.string.tutorial_platforms_end, READ),
    ),
)
