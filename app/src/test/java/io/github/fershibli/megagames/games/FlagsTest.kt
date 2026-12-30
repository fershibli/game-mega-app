package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.flags.FlagOp
import io.github.fershibli.megagames.games.flags.Flags
import io.github.fershibli.megagames.games.flags.parseFlagPicture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FlagsTest {
    private val assets = listOf(File("src/main/assets/flags"), File("app/src/main/assets/flags")).first { it.isDirectory }

    @Test
    fun levelsOfferFourSixAndEightNames() {
        assertEquals(listOf(4, 6, 8), Difficulty.STANDARD.map { Flags.optionsFor(it) })
        for (d in Difficulty.STANDARD) repeat(30) { seed ->
            val s = Flags.newGame(d, Random(seed))
            assertEquals(Flags.ROUNDS, s.questions.size)
            assertEquals("each flag once", Flags.ROUNDS, s.questions.map { it.answer }.toSet().size)
            for (q in s.questions) {
                assertEquals(Flags.optionsFor(d), q.options.size)
                assertEquals(q.options.size, q.options.toSet().size)
                assertTrue(q.answer in q.options)
                assertTrue(q.options.all { it in Flags.COUNTRIES })
            }
        }
    }

    @Test
    fun flagsThatOnlyDifferInShapeAreNeverOfferedTogether() {
        repeat(400) { seed ->
            for (q in Flags.newGame(Difficulty.HARD, Random(seed)).questions) {
                for (pair in Flags.LOOKALIKES) assertFalse("$pair in ${q.options}", q.options.containsAll(pair))
            }
        }
    }

    @Test
    fun theRightNameScoresAndAWrongOneDoesNot() {
        val s = Flags.newGame(Difficulty.EASY, Random(3))
        val answer = s.question.answer
        val wrong = s.question.options.first { it != answer }
        val right = Flags.pick(s, answer)
        assertEquals(1, right.right)
        assertEquals(answer, right.picked)
        // A second tap changes nothing once the flag is answered.
        assertSame(right, Flags.pick(right, wrong))
        val missed = Flags.pick(s, wrong)
        assertEquals(0, missed.right)
        assertEquals(wrong, missed.picked)
        // A name that is not offered is ignored.
        val other = Flags.COUNTRIES.first { it !in s.question.options }
        assertSame(s, Flags.pick(s, other))
    }

    @Test
    fun hintIsCountedOncePerFlagAndOnlyBeforeAnswering() {
        val s = Flags.newGame(Difficulty.MEDIUM, Random(4))
        val hinted = Flags.hint(s)
        assertTrue(hinted.hinted)
        assertEquals(1, hinted.hints)
        assertSame(hinted, Flags.hint(hinted))
        val answered = Flags.pick(s, s.question.answer)
        assertSame(answered, Flags.hint(answered))
        // The next flag starts without its outline; the count goes on.
        val next = Flags.next(Flags.pick(hinted, hinted.question.answer))
        assertFalse(next.hinted)
        assertEquals(1, next.hints)
    }

    @Test
    fun aRoundOfTenEndsAfterTheLastAnswer() {
        var s = Flags.newGame(Difficulty.EASY, Random(9))
        assertSame("Next waits for an answer", s, Flags.next(s))
        repeat(Flags.ROUNDS) { i ->
            assertFalse(s.done)
            s = Flags.pick(s, if (i % 3 == 0) s.question.options.first { it != s.question.answer } else s.question.answer)
            s = Flags.next(s)
        }
        assertTrue(s.done)
        assertEquals(6, s.right)
        assertTrue(Flags.won(s))
        assertFalse(Flags.won(s.copy(right = 4)))
    }

    @Test
    fun everyCountryHasItsFlagOutlineAndNamesInTheTenLanguages() {
        val names = File(assets, "names.tsv").readLines().filter { it.isNotBlank() }.associate { line ->
            val cells = line.split('\t')
            assertEquals(line, 11, cells.size)
            assertTrue(line, cells.drop(1).all { it.isNotBlank() && it != cells[0] })
            cells[0] to cells.drop(1)
        }
        assertEquals(Flags.COUNTRIES.toSet(), names.keys)
        assertEquals(188, Flags.COUNTRIES.size)
        assertEquals(Flags.COUNTRIES.size, Flags.COUNTRIES.toSet().size)
        for (code in Flags.COUNTRIES) {
            val picture = parseFlagPicture(File(assets, "${code.lowercase()}.txt").readText())
            assertEquals(code, 1000f, picture.flag.width)
            assertTrue(code, picture.flag.height in 300f..1300f)
            assertTrue(code, picture.ops.any { it is FlagOp.Fill })
            assertEquals(code, picture.ops.count { it is FlagOp.Clip }, picture.ops.count { it is FlagOp.EndClip })
            assertTrue(code, picture.outlineSize.width == 1000f || picture.outlineSize.height == 1000f)
            assertFalse(code, picture.outline.isEmpty)
        }
        // Names are not repeated within a language (each button reads differently).
        for (column in 0 until 10) assertEquals(Flags.COUNTRIES.size, names.values.map { it[column] }.toSet().size)
    }

    @Test
    fun theLookalikesAreCountriesOfTheQuiz() {
        for (pair in Flags.LOOKALIKES) assertTrue(pair.toString(), Flags.COUNTRIES.containsAll(pair))
    }
}
