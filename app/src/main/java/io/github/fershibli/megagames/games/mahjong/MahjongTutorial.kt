package io.github.fershibli.megagames.games.mahjong

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

/**
 * A small table: two rows of six tiles (ids 0 to 5 on top, 6 to 11 below) and two tiles lying
 * across them (12 and 13). Every pair of the lesson is the only one of its picture:
 * - the two tiles on top (12, 13), taken by the hand;
 * - the two ends of the top row (0, 5), taken by the player;
 * - the two ends of the bottom row (6, 11), the only pair left, which Hint lights up;
 * - then no free pair is left (1, 4, 7 and 10 are all different), and Shuffle mixes the rest.
 * Each picture left on the table is there twice, so Shuffle can always deal it again.
 */
internal val mahjongLesson: MahjongState = run {
    val dragon = 31
    val fiveDots = 4
    val fiveBamboo = 13
    val east = 27
    val threeCharacters = 20
    val threeDots = 2
    val oneBamboo = 9
    val top = listOf(fiveDots, east, threeCharacters, east, threeCharacters, fiveDots)
    val bottom = listOf(fiveBamboo, threeDots, oneBamboo, threeDots, oneBamboo, fiveBamboo)
    val tiles = top.mapIndexed { i, face -> MTile(i, i * 2, 4, 0, face) } +
        bottom.mapIndexed { i, face -> MTile(6 + i, i * 2, 6, 0, face) } +
        listOf(MTile(12, 3, 5, 1, dragon), MTile(13, 7, 5, 1, dragon))
    MahjongState(tiles, tiles.size, shufflesLeft = UNLIMITED)
}

val mahjongTutorial = Tutorial(
    state = { AppJson.encodeToJsonElement(MahjongState.serializer(), mahjongLesson) },
    steps = listOf(
        TutorialStep(R.string.tutorial_mahjong_goal, READ, "board"),
        TutorialStep(R.string.tutorial_mahjong_free, READ, "tile:12"),
        TutorialStep(R.string.tutorial_mahjong_choose, SHOW, "tile:12"),
        TutorialStep(R.string.tutorial_mahjong_twin, SHOW, "tile:13"),
        TutorialStep(R.string.tutorial_mahjong_your_tile, TRY, "tile:0"),
        TutorialStep(R.string.tutorial_mahjong_your_twin, TRY, "tile:5"),
        TutorialStep(R.string.tutorial_mahjong_blocked, READ, "tile:8"),
        TutorialStep(R.string.tutorial_mahjong_hint, TRY, "hint"),
        TutorialStep(R.string.tutorial_mahjong_lit, TRY, "tile:6"),
        TutorialStep(R.string.tutorial_mahjong_lit_twin, TRY, "tile:11"),
        TutorialStep(R.string.tutorial_mahjong_shuffle, TRY, "shuffle"),
        TutorialStep(R.string.tutorial_mahjong_end, READ),
    ),
)
