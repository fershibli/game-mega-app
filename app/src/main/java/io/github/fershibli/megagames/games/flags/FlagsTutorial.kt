package io.github.fershibli.megagames.games.flags

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY
import kotlin.random.Random

/**
 * The lesson's round: the first flag is Italy's, among three other tricolours, so the colours alone
 * are not enough and the hint (a boot in the sea) helps:
 * - the hand presses Hint and the outline of Italy appears;
 * - the player taps Italy.
 */
internal val flagsLesson: FlagsState = Flags.newGame(Difficulty.EASY, Random(31)).let { game ->
    game.copy(questions = listOf(FlagQuestion("IT", listOf("FR", "IT", "IE", "MX"))) + game.questions.filter { it.answer != "IT" }.take(Flags.ROUNDS - 1))
}

val flagsTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(FlagsState.serializer(), flagsLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_flags_goal, READ, "flag"),
        TutorialStep(R.string.tutorial_flags_options, READ, "options"),
        TutorialStep(R.string.tutorial_flags_hint, SHOW, "hint"),
        TutorialStep(R.string.tutorial_flags_outline, READ, "outline"),
        TutorialStep(R.string.tutorial_flags_try, TRY, "option:IT"),
        TutorialStep(R.string.tutorial_flags_status, READ, "status"),
        TutorialStep(R.string.tutorial_flags_next, READ, "next"),
        TutorialStep(R.string.tutorial_flags_end, READ),
    ),
)
