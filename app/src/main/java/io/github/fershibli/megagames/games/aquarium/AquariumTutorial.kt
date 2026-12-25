package io.github.fershibli.megagames.games.aquarium

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

/**
 * The aquarium of the lesson: three fish, hungry, and a glass with green spots, whatever the time
 * (cared for at the start of the clock, both bars are at their floor). The pearls are enough for
 * the rocks once the fish are fed and the glass wiped.
 */
internal val aquariumLesson = AquariumWorld(
    fish = listOf(FishKind.GOLDFISH.key, FishKind.GUPPY.key, FishKind.NEON.key),
    fedAt = 0L,
    cleanAt = 0L,
    pearls = 4,
    decorations = listOf(Decoration.PLANT.key),
)

val aquariumTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(AquariumWorld.serializer(), aquariumLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_aquarium_tank, READ, "tank"),
        TutorialStep(R.string.tutorial_aquarium_bars, READ, "bars"),
        TutorialStep(R.string.tutorial_aquarium_feed, TRY, "feed"),
        TutorialStep(R.string.tutorial_aquarium_clean, TRY, "clean"),
        TutorialStep(R.string.tutorial_aquarium_pearls, READ, "pearls"),
        TutorialStep(R.string.tutorial_aquarium_decorate, TRY, "decorate"),
        TutorialStep(R.string.tutorial_aquarium_rocks, TRY, "decoration:rocks"),
        TutorialStep(R.string.tutorial_aquarium_end, READ),
    ),
)
