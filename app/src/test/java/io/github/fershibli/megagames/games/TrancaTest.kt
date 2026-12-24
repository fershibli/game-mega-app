package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.games.tranca.COMPUTER
import io.github.fershibli.megagames.games.tranca.Tranca
import io.github.fershibli.megagames.games.tranca.TrancaAi
import io.github.fershibli.megagames.games.tranca.TrancaError
import io.github.fershibli.megagames.games.tranca.TrancaResult
import io.github.fershibli.megagames.games.tranca.TrancaRules
import io.github.fershibli.megagames.games.tranca.TrancaState
import io.github.fershibli.megagames.games.tranca.YOU
import io.github.fershibli.megagames.games.tranca.trancaLesson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TrancaTest {
    private fun h(rank: Int, deck: Int = 0) = Card(Suit.HEARTS, rank, deck)
    private fun s(rank: Int, deck: Int = 0) = Card(Suit.SPADES, rank, deck)
    private fun c(rank: Int, deck: Int = 0) = Card(Suit.CLUBS, rank, deck)
    private fun d(rank: Int, deck: Int = 0) = Card(Suit.DIAMONDS, rank, deck)

    /** A two-player table after the draw, with the given hands and games. */
    private fun table(
        you: List<Card>,
        computer: List<Card> = listOf(c(9), c(10), d(11), d(12)),
        yourMelds: List<List<Card>> = emptyList(),
        theirMelds: List<List<Card>> = emptyList(),
        discard: List<Card> = emptyList(),
        drawn: Boolean = true,
        stock: List<Card> = listOf(d(4), d(5), d(6), d(7), c(4), c(5)),
        mortos: List<List<Card>> = listOf(listOf(s(4, 1), s(5, 1)), listOf(s(6, 1), s(7, 1))),
        tookMorto: List<Boolean> = listOf(false, false),
        redThrees: List<List<Card>> = listOf(emptyList(), emptyList()),
    ) = TrancaState(stock, discard, mortos, listOf(you, computer), listOf(yourMelds, theirMelds), redThrees, tookMorto, drawn = drawn)

    private fun ok(r: TrancaResult) = (r as TrancaResult.Ok).state

    @Test
    fun sequencesGoFromFourToTheAceInOneSuit() {
        assertNotNull(TrancaRules.arrange(listOf(h(5), h(6), h(7))))
        assertNotNull(TrancaRules.arrange(listOf(h(12), h(13), h(1))))
        assertNull(TrancaRules.arrange(listOf(h(5), h(6), s(7))))
        assertNull(TrancaRules.arrange(listOf(h(5), h(7), h(9))))
        // The ace is only high, and 3s never go in a game.
        assertNull(TrancaRules.arrange(listOf(h(1), h(4), h(5))))
        assertNull(TrancaRules.arrange(listOf(h(3), h(4), h(5))))
        // The ace is put after the king.
        assertEquals(listOf(h(12), h(13), h(1)), TrancaRules.arrange(listOf(h(1), h(13), h(12)))!!.cards)
    }

    @Test
    fun setsOfOneRankInAnySuits() {
        val set = TrancaRules.arrange(listOf(h(8), c(8), d(8)))!!
        assertTrue(set.set)
        assertNotNull(TrancaRules.arrange(listOf(h(8), h(8, 1), c(8), s(8))))
        assertNotNull(TrancaRules.arrange(listOf(h(1), c(1), s(1))))
        // No set of 3s.
        assertNull(TrancaRules.arrange(listOf(s(3), c(3), s(3, 1))))
        // A set with a wild 2.
        val wild = TrancaRules.arrange(listOf(h(9), c(9), s(2)))!!
        assertTrue(wild.set)
        assertEquals(s(2), wild.wild)
    }

    @Test
    fun theTwoIsAlwaysWildAndOnlyOnePerGame() {
        val gap = TrancaRules.arrange(listOf(h(5), h(7), s(2)))!!
        assertEquals(listOf(h(5), s(2), h(7)), gap.cards)
        assertEquals(s(2), gap.wild)
        // A 2 of the same suit is still wild: there is no A-2-3.
        assertEquals(h(2), TrancaRules.arrange(listOf(h(4), h(5), h(2)))!!.wild)
        assertNull(TrancaRules.arrange(listOf(h(5), s(2), c(2))))
        assertNull(TrancaRules.arrange(listOf(h(5), h(6), s(2), c(2))))
        // At the top the wild goes below: 2 Q K A stands for J Q K A.
        assertEquals(listOf(s(2), h(12), h(13), h(1)), TrancaRules.arrange(listOf(h(12), h(13), h(1), s(2)))!!.cards)
        // A run 4 to ace has no room for a wild.
        assertNull(TrancaRules.arrange((4..13).map { h(it) } + h(1) + s(2)))
    }

    @Test
    fun canastasAreSevenCardsCleanOrDirty() {
        val clean = (4..10).map { h(it) }
        assertTrue(TrancaRules.isCanasta(clean) && TrancaRules.isClean(clean))
        // 4 to 7 are worth 5, 8 to 10 are worth 10, plus 200 for the clean canasta.
        assertEquals(4 * 5 + 3 * 10 + 200, Tranca.meldPoints(clean))
        val dirty = TrancaRules.arrange((4..9).map { h(it) } + s(2))!!.cards
        assertTrue(TrancaRules.isCanasta(dirty))
        assertFalse(TrancaRules.isClean(dirty))
        assertEquals(dirty.sumOf { TrancaRules.points(it) } + 100, Tranca.meldPoints(dirty))
    }

    @Test
    fun cardValues() {
        assertEquals(15, TrancaRules.points(h(1)))
        assertEquals(10, TrancaRules.points(s(2)))
        assertEquals(5, TrancaRules.points(s(3)))
        assertEquals(5, TrancaRules.points(h(7)))
        assertEquals(10, TrancaRules.points(h(8)))
        assertEquals(10, TrancaRules.points(h(13)))
    }

    @Test
    fun theDealGivesElevenCardsAndOneMortoPerSideWithTheRedThreesDown() {
        repeat(30) { seed ->
            for (players in listOf(2, 4)) {
                val s = Tranca.deal(Random(seed), players)
                assertEquals(players, s.hands.size)
                assertTrue(s.hands.all { it.size == 11 })
                assertEquals(2, s.mortos.size)
                assertTrue(s.discard.isEmpty())
                assertTrue(s.hands.flatten().none { TrancaRules.isRedThree(it) })
                val all = s.stock + s.hands.flatten() + s.mortos.flatten() + s.redThrees.flatten()
                assertEquals(104, all.size)
                assertEquals(104, all.toSet().size)
            }
        }
    }

    @Test
    fun aRedThreeDrawnGoesDownAndIsReplaced() {
        val s = table(listOf(h(5), h(6)), drawn = false, stock = listOf(d(9), d(3)))
        val after = Tranca.drawFromStock(s)
        assertEquals(listOf(d(3)), after.redThrees[0])
        assertEquals(listOf(h(5), h(6), d(9)), after.hands[YOU])
        assertTrue(after.stock.isEmpty())
    }

    @Test
    fun redThreesCountPlusOrMinusAHundredByTheCanasta() {
        val noCanasta = table(listOf(h(5)), yourMelds = listOf(listOf(c(8), d(8), s(8))), redThrees = listOf(listOf(h(3), d(3)), emptyList()))
        assertEquals(-200, Tranca.redThreePoints(noCanasta, 0))
        val withCanasta = noCanasta.copy(melds = listOf(listOf((4..10).map { c(it) }), emptyList()))
        assertEquals(200, Tranca.redThreePoints(withCanasta, 0))
    }

    @Test
    fun aBlackThreeLocksThePile() {
        val s = table(listOf(h(9), c(9), d(5)), drawn = false, discard = listOf(s(9), c(3)))
        assertTrue(s.locked)
        assertFalse(Tranca.canTakePile(s))
        assertEquals(TrancaError.PILE_LOCKED, (Tranca.takeDiscardPile(s, listOf(h(9), c(9))) as TrancaResult.Error).reason)
        // Black 3s never go in a game.
        val drawn = table(listOf(s(3), c(3), s(3, 1), h(5)))
        assertEquals(TrancaError.INVALID_GAME, (Tranca.meldNew(drawn, listOf(s(3), c(3), s(3, 1))) as TrancaResult.Error).reason)
        // Discarding one locks the pile for the next player.
        val locked = ok(Tranca.discard(drawn, s(3)))
        assertTrue(locked.locked)
        assertEquals(COMPUTER, locked.turn)
        assertFalse(Tranca.canTakePile(locked))
    }

    @Test
    fun thePileIsTakenOnlyWhenItsTopCardGoesIntoAGame() {
        val s = table(listOf(h(9), c(9), d(5), d(13)), drawn = false, discard = listOf(h(4), s(11), s(9)))
        assertTrue(Tranca.canTakePile(s))
        // Two cards that don't go with the top card.
        assertEquals(TrancaError.PILE_NEEDS_GAME, (Tranca.takeDiscardPile(s, listOf(d(5), d(13))) as TrancaResult.Error).reason)
        val taken = ok(Tranca.takeDiscardPile(s, listOf(h(9), c(9))))
        assertEquals(listOf(listOf(h(9), c(9), s(9))), taken.melds[0])
        assertEquals(setOf(d(5), d(13), h(4), s(11)), taken.hands[YOU].toSet())
        assertTrue(taken.discard.isEmpty())
        assertTrue(taken.drawn)
        // Nothing to go with: it cannot be taken.
        assertFalse(Tranca.canTakePile(table(listOf(d(5), d(13)), drawn = false, discard = listOf(s(9)))))
    }

    @Test
    fun thePileCanGoOntoOneOfYourGames() {
        val s = table(listOf(d(5), d(13)), yourMelds = listOf(listOf(h(6), h(7), h(8))), drawn = false, discard = listOf(c(12), h(9)))
        assertTrue(Tranca.canTakePile(s))
        val taken = ok(Tranca.takeDiscardPile(s))
        assertEquals(listOf(h(6), h(7), h(8), h(9)), taken.melds[0][0])
        assertEquals(setOf(d(5), d(13), c(12)), taken.hands[YOU].toSet())
    }

    @Test
    fun theFirstEmptyHandPicksUpTheMortoAndItsRedThreesGoDown() {
        val s = table(listOf(h(5), h(6), h(7)), mortos = listOf(listOf(d(3), c(9)), listOf(s(6, 1))), stock = listOf(c(13)))
        val after = ok(Tranca.meldNew(s, listOf(h(5), h(6), h(7))))
        assertTrue(after.tookMorto[0])
        assertEquals(listOf(d(3)), after.redThrees[0])
        assertEquals(setOf(c(9), c(13)), after.hands[YOU].toSet())
        assertFalse(after.finished)
    }

    @Test
    fun goingOutNeedsTheMortoAndACleanCanasta() {
        val dirty = listOf(TrancaRules.arrange((4..9).map { c(it) } + s(2))!!.cards)
        val s = table(listOf(h(5), h(6), h(7)), yourMelds = dirty, tookMorto = listOf(true, false), mortos = listOf(listOf(s(6, 1))))
        assertEquals(TrancaError.NEED_CLEAN_CANASTA, (Tranca.meldNew(s, listOf(h(5), h(6), h(7))) as TrancaResult.Error).reason)
        val clean = s.copy(melds = listOf(listOf((4..10).map { c(it) }), emptyList()))
        val out = ok(Tranca.meldNew(clean, listOf(h(5), h(6), h(7))))
        assertTrue(out.finished)
        assertEquals(YOU, out.wentOut)
        val score = Tranca.score(out, 0)
        assertEquals(Tranca.GOING_OUT, score.wentOut)
        assertEquals(200, score.canastas)
        assertEquals(0, score.mortoPenalty)
    }

    @Test
    fun theHandEndsAfterTheDiscardOfWhoeverDrewTheLastCard() {
        val s = table(listOf(h(5), h(9)), drawn = false, stock = listOf(d(9)), mortos = emptyList(), tookMorto = listOf(true, true))
        val drawn = Tranca.drawFromStock(s)
        assertFalse(drawn.finished)
        val end = ok(Tranca.discard(drawn, h(9)))
        assertTrue(end.finished)
        assertEquals(-1, end.wentOut)
    }

    @Test
    fun theScoreCountsHandsMortoAndRedThrees() {
        val s = table(
            listOf(h(1), s(3)), computer = listOf(h(13)),
            yourMelds = listOf(listOf(c(8), d(8), s(8))), redThrees = listOf(listOf(h(3)), emptyList()),
        ).copy(finished = true)
        val score = Tranca.score(s, 0)
        assertEquals(30, score.melded)
        assertEquals(-100, score.redThrees)
        assertEquals(20, score.inHand)
        assertEquals(100, score.mortoPenalty)
        assertEquals(30 - 100 - 20 - 100, score.total)
        // During the hand the cards in hand are left out.
        assertEquals(30 - 100 - 100, Tranca.currentPoints(s.copy(finished = false), 0))
    }

    @Test
    fun keepACardToDiscard() {
        val s = table(listOf(h(5), h(6), h(7), d(9)))
        assertEquals(TrancaError.KEEP_A_CARD, (Tranca.meldNew(s.copy(mortos = emptyList(), tookMorto = listOf(true, false)), listOf(h(5), h(6), h(7))) as TrancaResult.Error).reason)
    }

    @Test
    fun aSavedHandRoundTrips() {
        val s = Tranca.deal(Random(3), 4)
        assertEquals(s, AppJson.decodeFromString(TrancaState.serializer(), AppJson.encodeToString(TrancaState.serializer(), s)))
    }

    @Test
    fun handsAgainstTheComputerAlwaysEnd() {
        for (difficulty in listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)) {
            for (players in listOf(2, 4)) {
                repeat(15) { seed ->
                    var s = Tranca.deal(Random(seed * 7 + players), players)
                    val random = Random(seed)
                    var turns = 0
                    while (!s.finished) {
                        val before = s.turn
                        val steps = TrancaAi.playTurn(s, difficulty, random)
                        assertTrue("the computer always does something", steps.isNotEmpty())
                        s = steps.last()
                        assertTrue(s.finished || s.turn != before)
                        // Every card stays on the table, in a hand or in a pile.
                        val all = s.stock + s.discard + s.hands.flatten() + s.mortos.flatten() + s.melds.flatten().flatten() + s.redThrees.flatten()
                        assertEquals(104, all.toSet().size)
                        assertTrue(s.hands.flatten().none { TrancaRules.isRedThree(it) })
                        s.melds.flatten().forEach { assertNotNull("valid game $it", TrancaRules.arrange(it)) }
                        assertTrue("$difficulty $players $seed ends", ++turns < 600)
                    }
                }
            }
        }
    }

    @Test
    fun theHarderComputerScoresMore() {
        fun average(difficulty: Difficulty): Double {
            var total = 0
            repeat(30) { seed ->
                var s = Tranca.deal(Random(seed + 500), 2)
                val random = Random(seed)
                while (!s.finished) {
                    // The computer at this level in seat 1 against an Easy player in seat 0.
                    s = TrancaAi.playTurn(s, if (s.turn == COMPUTER) difficulty else Difficulty.EASY, random).last()
                }
                total += Tranca.score(s, 1).total - Tranca.score(s, 0).total
            }
            return total / 30.0
        }
        assertTrue(average(Difficulty.HARD) > average(Difficulty.EASY))
        assertTrue(average(Difficulty.MEDIUM) > average(Difficulty.EASY))
    }

    @Test
    fun theComputerTakesAPileThatFitsAndLocksWithABlackThree() {
        val s = table(
            listOf(h(5)), computer = listOf(c(9), d(9), s(3), h(4), d(13), c(12)), drawn = false,
            discard = listOf(h(10), d(11), c(13), h(9)),
        ).copy(turn = COMPUTER)
        val steps = TrancaAi.playTurn(s, Difficulty.HARD, Random(1))
        val after = steps.first()
        assertTrue("took the pile", after.discard.isEmpty() || after.melds[1].isNotEmpty())
        assertTrue(after.melds[1].any { m -> m.count { it.rank == 9 } >= 3 })
        // With a pile of four, the Hard player locks it with the black 3.
        val locks = table(
            listOf(h(5)), computer = listOf(s(3), d(13), c(12), h(6)),
            discard = listOf(h(10), d(11), c(13), h(4)),
        ).copy(turn = COMPUTER)
        assertEquals(s(3), TrancaAi.playTurn(locks, Difficulty.HARD, Random(2)).last().discard.last())
    }

    @Test
    fun theLessonStartsWithThePileReadyForTheSetOfEights() {
        val s = trancaLesson
        assertTrue(Tranca.canTakePile(s))
        val taken = ok(Tranca.takeDiscardPile(s, listOf(c(8), d(8))))
        assertTrue(taken.hands[YOU].contains(h(4)))
        val run = ok(Tranca.meldNew(taken, listOf(h(4), h(5), h(6))))
        val locked = ok(Tranca.discard(run, s(3)))
        assertTrue(locked.locked)
    }
}
