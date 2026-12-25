package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.games.checkers.CHECKERS_LESSON_ANSWER
import io.github.fershibli.megagames.games.checkers.CHECKERS_LESSON_ANSWER_TO
import io.github.fershibli.megagames.games.checkers.CHECKERS_LESSON_CROWN
import io.github.fershibli.megagames.games.checkers.CHECKERS_LESSON_FIRST
import io.github.fershibli.megagames.games.checkers.CHECKERS_LESSON_FIRST_TO
import io.github.fershibli.megagames.games.checkers.CHECKERS_LESSON_KING
import io.github.fershibli.megagames.games.checkers.Checkers
import io.github.fershibli.megagames.games.checkers.CheckersRules
import io.github.fershibli.megagames.games.checkers.CheckersState
import io.github.fershibli.megagames.games.checkers.advanceCheckers
import io.github.fershibli.megagames.games.checkers.checkersLesson
import io.github.fershibli.megagames.games.crossword.CROSSWORD_LESSON_CROSSING
import io.github.fershibli.megagames.games.crossword.Crossword
import io.github.fershibli.megagames.games.crossword.crosswordLesson
import io.github.fershibli.megagames.games.crossword.crosswordLessonWords
import io.github.fershibli.megagames.games.crossword.dictionaryFile
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The positions the lessons of Checkers and Crossword are played on lead where their captions say. */
class LessonPositionsTest {
    private val rules = CheckersRules.BRAZILIAN

    /** The player's move from [from] to [to], which must be legal. */
    private fun player(s: CheckersState, from: Int, to: Int): CheckersState {
        assertEquals(Checkers.PLAYER, s.turn)
        val move = Checkers.legalMoves(s.board.toIntArray(), Checkers.PLAYER, rules).single { it.from == from && it.to == to }
        return advanceCheckers(s, move, rules)
    }

    /** The computer's answer in a lesson: its first legal move. */
    private fun computer(s: CheckersState): CheckersState {
        assertEquals(Checkers.AI, s.turn)
        return advanceCheckers(s, Checkers.legalMoves(s.board.toIntArray(), Checkers.AI, rules).first(), rules)
    }

    @Test
    fun theCheckersLessonGoesFromAFirstMoveToACaptureAndAKing() {
        // The lesson is played with the game's first variant.
        assertEquals(rules.key, CheckersRules.VARIANTS.first().key)
        var s = checkersLesson
        // The hand's move, then the computer steps next to the piece.
        s = player(s, CHECKERS_LESSON_FIRST, CHECKERS_LESSON_FIRST_TO)
        s = computer(s)
        assertEquals(-Checkers.MAN, s.board[CHECKERS_LESSON_ANSWER_TO])
        // The player has one move only: the capture of that piece.
        val captures = Checkers.legalMoves(s.board.toIntArray(), Checkers.PLAYER, rules)
        assertEquals(1, captures.size)
        assertEquals(listOf(CHECKERS_LESSON_ANSWER_TO), captures.single().captured)
        assertEquals(CHECKERS_LESSON_FIRST_TO, captures.single().from)
        assertEquals(CHECKERS_LESSON_ANSWER, captures.single().to)
        s = advanceCheckers(s, captures.single(), rules)
        s = computer(s)
        // Nothing to take: the piece next to the far row steps there and is crowned.
        assertTrue(Checkers.legalMoves(s.board.toIntArray(), Checkers.PLAYER, rules).all { it.captured.isEmpty() })
        s = player(s, CHECKERS_LESSON_KING, CHECKERS_LESSON_CROWN)
        assertEquals(Checkers.KING, s.board[CHECKERS_LESSON_CROWN])
        s = computer(s)
        // The game goes on, so the lesson never ends on the result screen.
        assertEquals(Checkers.PLAYER, s.turn)
        assertEquals(2, Checkers.count(s.board.toIntArray(), Checkers.AI))
    }

    @Test
    fun theCrosswordLessonUsesTwoRealWordsOfEachLanguageThatCross() {
        for (lang in AppLanguage.entries.filter { it != AppLanguage.SYSTEM }) {
            val (first, second) = crosswordLessonWords.getValue(lang)
            val dictionary = Crossword.parse(File("src/main/assets/" + dictionaryFile(lang)).readText(), lang)
            for (w in listOf(first, second)) {
                assertTrue("$lang: ${w.answer} with its clue is in the dictionary", dictionary.any { it.word == w.answer && it.clue == w.clue })
            }
            val s = crosswordLesson(lang)
            assertEquals(lang, s.language)
            assertTrue("$lang: two words of three squares", s.words.size == 2 && s.words.all { it.letters.size == 3 })
            val solution = s.solution()
            // The words agree on the square they share.
            assertEquals("$lang crossing", s.words[0].letters[2], s.words[1].letters[0])
            assertEquals(s.words[0].letters[2], solution[CROSSWORD_LESSON_CROSSING])
            assertEquals(5, solution.size)
            // The letter bank holds two letters that aren't in each word.
            for (w in s.words) assertEquals("$lang ${w.word}", 2, s.alphabet.count { it !in w.letters })
        }
    }
}
