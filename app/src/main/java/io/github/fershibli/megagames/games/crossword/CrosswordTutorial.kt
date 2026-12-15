package io.github.fershibli.megagames.games.crossword

import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Tutorial
import io.github.fershibli.megagames.core.TutorialStep
import io.github.fershibli.megagames.core.TutorialStep.Kind.READ
import io.github.fershibli.megagames.core.TutorialStep.Kind.SHOW
import io.github.fershibli.megagames.core.TutorialStep.Kind.TRY

/** A word of the lesson as its language's dictionary writes it, with the dictionary's own clue. */
internal data class LessonWord(val answer: String, val clue: String)

/**
 * The two words of the lesson in each language: two easy words of three squares, the last
 * square of the first being the first square of the second. Both are taken from that language's
 * crossword dictionary, clue included (a test checks it), so the lesson reads like a real game.
 */
internal val crosswordLessonWords: Map<AppLanguage, Pair<LessonWord, LessonWord>> = mapOf(
    AppLanguage.ENGLISH to (LessonWord("SUN", "Star that lights our day") to LessonWord("NAP", "Short sleep in the day")),
    AppLanguage.PORTUGUESE to (LessonWord("SOL", "Estrela que ilumina o dia") to LessonWord("LUA", "Brilha no céu à noite")),
    AppLanguage.SPANISH to (LessonWord("MES", "Enero o febrero, por ejemplo") to LessonWord("SOL", "Estrella que ilumina el día")),
    AppLanguage.FRENCH to (LessonWord("SEL", "Assaisonnement blanc venu de la mer") to LessonWord("LAC", "Étendue d'eau entourée de terre")),
    AppLanguage.ITALIAN to (LessonWord("UVA", "Frutto in grappoli da cui si fa il vino") to LessonWord("APE", "Insetto che fa il miele")),
    AppLanguage.GERMAN to (LessonWord("UHR", "Zeigt die Zeit an") to LessonWord("ROT", "Farbe der Tomate")),
    AppLanguage.RUSSIAN to (LessonWord("ЛУК", "Овощ, от которого плачут, когда его режут") to LessonWord("КОТ", "Домашний мурлыка, ловит мышей")),
    AppLanguage.JAPANESE to (LessonWord("イチゴ", "赤くて小さな果物。ショートケーキにのっている") to LessonWord("ゴリラ", "胸をたたく、大きくて力の強い動物")),
    AppLanguage.CHINESE to (LessonWord("洗衣机", "转个不停，把脏外套、裤子弄干净的电器") to LessonWord("机器人", "会像我们一样干活的电子装置")),
    AppLanguage.ARABIC to (LessonWord("عسل", "طعام حلو يصنعه النحل") to LessonWord("لبن", "حليب رائب أبيض")),
)

/** The square where the two words cross: the end of word 1 (across) and the start of word 2 (down). */
internal const val CROSSWORD_LESSON_CROSSING = 2

/**
 * A 3×3 grid with word 1 across the top row and word 2 down the right column (the left one in
 * Arabic, whose grid is mirrored). Nothing is written yet and the first square is chosen. The
 * letter bank holds only the letters of the two words, so each word shows two other letters.
 */
internal fun crosswordLesson(language: AppLanguage): CrosswordState {
    val lang = language.takeIf { it in crosswordLessonWords } ?: AppLanguage.ENGLISH
    val (first, second) = crosswordLessonWords.getValue(lang)
    val across = PlacedWord(Crossword.normalize(first.answer, lang), first.clue, 0, 0, true, number = 1, word = first.answer)
    val down = PlacedWord(Crossword.normalize(second.answer, lang), second.clue, 0, CROSSWORD_LESSON_CROSSING, false, number = 2, word = second.answer)
    val size = 3
    return CrosswordState(
        size = size,
        language = lang,
        words = listOf(across, down),
        entries = List(size * size) { "" },
        selected = 0,
        across = true,
        alphabet = (across.letters + down.letters).distinct(),
    )
}

val crosswordTutorial = Tutorial(
    state = { language -> AppJson.encodeToJsonElement(CrosswordState.serializer(), crosswordLesson(language)) },
    steps = listOf(
        TutorialStep(R.string.tutorial_crossword_goal, READ, "board"),
        TutorialStep(R.string.tutorial_crossword_clue, READ, "clue"),
        TutorialStep(R.string.tutorial_crossword_letter, SHOW, "letter"),
        TutorialStep(R.string.tutorial_crossword_your_letter, TRY, "letter"),
        TutorialStep(R.string.tutorial_crossword_hint, TRY, "hint"),
        TutorialStep(R.string.tutorial_crossword_next, TRY, "next"),
        TutorialStep(R.string.tutorial_crossword_right, READ, "word:1"),
        TutorialStep(R.string.tutorial_crossword_cross, READ, "cell:$CROSSWORD_LESSON_CROSSING"),
        TutorialStep(R.string.tutorial_crossword_down_letter, TRY, "letter"),
        TutorialStep(R.string.tutorial_crossword_last_letter, TRY, "letter"),
        TutorialStep(R.string.tutorial_crossword_end, READ),
    ),
)
