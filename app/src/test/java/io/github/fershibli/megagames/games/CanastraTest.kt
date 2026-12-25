package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.games.canastra.COMPUTER
import io.github.fershibli.megagames.games.canastra.Canastra
import io.github.fershibli.megagames.games.canastra.CanastraAi
import io.github.fershibli.megagames.games.canastra.CanastraError
import io.github.fershibli.megagames.games.canastra.CanastraResult
import io.github.fershibli.megagames.games.canastra.CanastraRules
import io.github.fershibli.megagames.games.canastra.CanastraRules.BRAZILIAN
import io.github.fershibli.megagames.games.canastra.CanastraRules.CLASSIC
import io.github.fershibli.megagames.games.canastra.CanastraState
import io.github.fershibli.megagames.games.canastra.YOU
import io.github.fershibli.megagames.games.canastra.canastraLesson
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CanastraTest {
    private fun h(rank: Int, deck: Int = 0) = Card(Suit.HEARTS, rank, deck)
    private fun s(rank: Int, deck: Int = 0) = Card(Suit.SPADES, rank, deck)
    private fun c(rank: Int, deck: Int = 0) = Card(Suit.CLUBS, rank, deck)
    private fun d(rank: Int, deck: Int = 0) = Card(Suit.DIAMONDS, rank, deck)
    private val joker = h(Card.JOKER)

    /** Seven cards of one rank, two of them from the second deck and up to three wild. */
    private fun canasta(rank: Int, wilds: List<Card> = emptyList()) =
        listOf(h(rank), s(rank), c(rank), d(rank), h(rank, 1), s(rank, 1), c(rank, 1)).take(7 - wilds.size) + wilds

    /** A two-player table after the draw, with the given hands and games. */
    private fun table(
        rules: CanastraRules,
        you: List<Card>,
        computer: List<Card> = listOf(c(9), c(10), d(11), d(12)),
        yourMelds: List<List<Card>> = emptyList(),
        theirMelds: List<List<Card>> = emptyList(),
        discard: List<Card> = emptyList(),
        drawn: Boolean = true,
        stock: List<Card> = listOf(d(4), d(5), d(6), d(7), c(4), c(5)),
        mortos: List<List<Card>> = if (rules == BRAZILIAN) listOf(listOf(s(4, 1), s(5, 1)), listOf(s(6, 1), s(7, 1))) else emptyList(),
        tookMorto: List<Boolean> = listOf(false, false),
        redThrees: List<List<Card>> = listOf(emptyList(), emptyList()),
    ) = CanastraState(rules, stock, discard, mortos, listOf(you, computer), listOf(yourMelds, theirMelds), redThrees, tookMorto, drawn = drawn)

    private fun ok(r: CanastraResult) = (r as CanastraResult.Ok).state
    private fun error(r: CanastraResult) = (r as CanastraResult.Error).reason

    // Brazilian rules

    @Test
    fun theBrazilianRulesComeFirst() {
        assertEquals(BRAZILIAN.key, GameId.CANASTRA.variant(null)!!.key)
        assertEquals(CanastraRules.entries.map { it.key }, GameId.CANASTRA.variants.map { it.key })
        assertEquals(BRAZILIAN, CanastraRules.of(null))
        assertEquals(CLASSIC, CanastraRules.of("classic"))
    }

    @Test
    fun brazilianGamesAreRunsOfOneSuitWithOneWild() {
        fun game(vararg cards: Card) = Canastra.arrange(BRAZILIAN, cards.toList())
        assertNotNull(game(h(5), h(6), h(7)))
        assertNotNull(game(h(1), h(2), h(3)))
        assertNotNull(game(h(12), h(13), h(1)))
        assertNull("another suit", game(h(5), h(6), s(7)))
        assertNull("no sets", game(h(8), c(8), d(8)))
        assertEquals(listOf(h(5), s(2), h(7)), game(h(5), h(7), s(2)))
        assertNull("two wild cards", game(h(5), h(6), s(2), c(2)))
        // A 2 of the suit in its own place is not wild, and leaves room for one that is.
        assertTrue(Canastra.isClean(BRAZILIAN, listOf(h(1), h(2), h(3))))
        assertNotNull(game(h(2), h(3), s(2), h(5)))
    }

    @Test
    fun brazilianCanastasAndCardValues() {
        val clean = (4..10).map { h(it) }
        assertEquals(4 * 5 + 3 * 10 + 200, Canastra.meldPoints(BRAZILIAN, clean))
        val dirty = Canastra.arrange(BRAZILIAN, (4..9).map { h(it) } + s(2))!!
        assertEquals(4 * 5 + 2 * 10 + 20 + 100, Canastra.meldPoints(BRAZILIAN, dirty))
        assertEquals(15, Canastra.points(BRAZILIAN, h(1)))
        assertEquals(20, Canastra.points(BRAZILIAN, h(2)))
        assertEquals(5, Canastra.points(BRAZILIAN, h(3)))
    }

    @Test
    fun thePileIsFreeUntilATwoLocksIt() {
        val s = table(BRAZILIAN, listOf(h(9), c(13)), drawn = false, discard = listOf(d(4), s(9)))
        val taken = ok(Canastra.takeDiscardPile(s))
        assertEquals(setOf(h(9), c(13), d(4), s(9)), taken.hands[YOU].toSet())
        assertTrue(taken.drawn && taken.discard.isEmpty())
        val locked = s.copy(discard = s.discard + c(2))
        assertTrue(locked.locked)
        assertFalse(Canastra.canTakePile(locked))
        assertEquals(CanastraError.PILE_LOCKED, error(Canastra.takeDiscardPile(locked)))
        // Another card on top opens it again.
        assertTrue(Canastra.canTakePile(locked.copy(discard = locked.discard + d(8))))
    }

    @Test
    fun theMortoIsOnlyForASideWithACanasta() {
        val s = table(BRAZILIAN, listOf(h(5), h(6), h(7)))
        assertEquals(CanastraError.MORTO_NEEDS_CANASTA, error(Canastra.meldNew(s, s.hands[YOU])))
        assertEquals(CanastraError.KEEP_A_CARD, error(Canastra.meldNew(s.copy(hands = listOf(s.hands[YOU] + d(9), s.hands[1])), s.hands[YOU])))
        // A dirty canasta is enough for the morto.
        val dirty = Canastra.arrange(BRAZILIAN, (4..9).map { c(it) } + s(2))!!
        val after = ok(Canastra.meldNew(s.copy(melds = listOf(listOf(dirty), emptyList())), s.hands[YOU]))
        assertTrue(after.tookMorto[0])
        assertEquals(listOf(s(4, 1), s(5, 1)), after.hands[YOU])
        assertFalse(after.finished)
        assertEquals(Canastra.MORTO, Canastra.score(after, 0).morto)
    }

    @Test
    fun goingOutNeedsACleanCanasta() {
        val dirty = Canastra.arrange(BRAZILIAN, (4..9).map { c(it) } + s(2))!!
        val s = table(BRAZILIAN, listOf(h(5), h(6), h(7)), yourMelds = listOf(dirty), tookMorto = listOf(true, false))
        assertEquals(CanastraError.CANNOT_GO_OUT, error(Canastra.meldNew(s, s.hands[YOU])))
        val out = ok(Canastra.meldNew(s.copy(melds = listOf(listOf((4..10).map { c(it) }), emptyList())), s.hands[YOU]))
        assertTrue(out.finished)
        assertEquals(YOU, out.wentOut)
        val score = Canastra.score(out, 0)
        assertEquals(50 + 15, score.melded)
        assertEquals(200, score.canastas)
        assertEquals(50 + 15 + 200 + Canastra.MORTO + Canastra.GOING_OUT, score.total)
    }

    // Classic rules

    @Test
    fun classicGamesAreSetsWithUpToThreeWilds() {
        fun game(vararg cards: Card) = Canastra.arrange(CLASSIC, cards.toList())
        assertNotNull(game(h(8), c(8), d(8)))
        assertNotNull(game(h(8), c(8), joker))
        assertNotNull(game(h(8), c(8), joker, s(2), c(2)))
        assertNull("four wild cards", game(h(8), c(8), d(8), joker, s(2), c(2), d(2)))
        assertNull("one natural card", game(h(8), joker, s(2)))
        assertNull("no runs", game(h(5), h(6), h(7)))
        assertNull("no 3s", game(s(3), c(3), s(3, 1)))
        assertEquals(7 * 10 + 500, Canastra.meldPoints(CLASSIC, canasta(9)))
        assertEquals(5 * 10 + 50 + 20 + 300, Canastra.meldPoints(CLASSIC, canasta(9, listOf(joker, s(2)))))
    }

    @Test
    fun theFirstGamesAreWorthFiftyTogether() {
        val s = table(CLASSIC, listOf(h(5), c(5), d(5), h(13), c(13), d(13), s(1), h(1), joker, d(9), d(10)))
        assertEquals(CanastraError.NEED_OPENING, error(Canastra.meldNew(s, listOf(h(5), c(5), d(5), h(13), c(13), d(13)))))
        // Two ranks at once, the joker going to the pair that needs it.
        val opened = ok(Canastra.meldNew(s, listOf(h(5), c(5), d(5), s(1), h(1), joker)))
        assertEquals(listOf(listOf(h(5), c(5), d(5)), listOf(s(1), h(1), joker)), opened.melds[0])
        // Once open, any game will do, and a rank already on the table grows.
        val grown = ok(Canastra.meldNew(opened, listOf(h(13), c(13), d(13))))
        assertEquals(3, grown.melds[0].size)
    }

    @Test
    fun aRankAlreadyOnTheTableIsNotLaidTwice() {
        val s = table(CLASSIC, listOf(h(9, 1), c(9, 1), s(9, 1), h(4), h(5)), yourMelds = listOf(listOf(h(9), c(9), d(9))))
        val after = ok(Canastra.meldNew(s, listOf(h(9, 1), c(9, 1), s(9, 1))))
        assertEquals(1, after.melds[0].size)
        assertEquals(6, after.melds[0][0].size)
    }

    @Test
    fun theClassicPileNeedsItsTopCard() {
        val hand = listOf(h(9), c(9), h(4), c(4), joker, d(12))
        val closed = table(CLASSIC, hand, drawn = false, discard = listOf(c(6), s(9)))
        // 9 9 9 is worth 30: not enough to open. With the joker it is.
        assertEquals(CanastraError.NEED_OPENING, error(Canastra.takeDiscardPile(closed, listOf(h(9), c(9)))))
        val taken = ok(Canastra.takeDiscardPile(closed, listOf(h(9), c(9), joker)))
        assertEquals(setOf(h(4), c(4), d(12), c(6)), taken.hands[YOU].toSet())
        assertEquals(CanastraError.PILE_NEEDS_PAIR, error(Canastra.takeDiscardPile(closed, listOf(h(4), c(4), joker))))
        // Open and not frozen: one equal card and a wild, or a game on the table.
        val open = table(CLASSIC, listOf(h(9), joker, d(12), d(4)), yourMelds = listOf(listOf(h(5), c(5), d(5))), drawn = false, discard = listOf(c(6), s(9)))
        assertEquals(listOf(h(9), s(9), joker), ok(Canastra.takeDiscardPile(open)).melds[0][1])
        val onGame = open.copy(discard = listOf(c(6), s(5)))
        assertEquals(4, ok(Canastra.takeDiscardPile(onGame)).melds[0][0].size)
    }

    @Test
    fun aWildCardFreezesThePileAndABlackThreeLocksIt() {
        val open = table(CLASSIC, listOf(h(9), joker, d(12), d(4)), yourMelds = listOf(listOf(h(9, 1), c(9), d(9))), drawn = false, discard = listOf(c(2), s(9)))
        assertTrue(open.frozen && !open.locked)
        assertFalse(Canastra.canTakePile(open))
        val pair = open.copy(hands = listOf(listOf(h(9), c(9, 1), d(12), d(4)), open.hands[1]))
        val taken = ok(Canastra.takeDiscardPile(pair))
        assertEquals("the pair and the top card join the game of 9s", 6, taken.melds[0][0].size)
        assertTrue(taken.hands[YOU].contains(c(2)))
        assertTrue(pair.copy(discard = pair.discard + s(3)).locked)
        assertTrue(pair.copy(discard = pair.discard + joker).locked)
        assertFalse("a black 3 does not freeze", pair.copy(discard = listOf(s(3), s(9))).frozen)
    }

    @Test
    fun redThreesGoDownAloneAndCountByTheGames() {
        val s = table(CLASSIC, listOf(h(5), h(6)), drawn = false, stock = listOf(d(9), c(9), d(3)))
        val after = Canastra.drawFromStock(s)
        assertEquals(listOf(d(3)), after.redThrees[0])
        assertEquals("two drawn, the red 3 replaced", setOf(h(5), h(6), c(9), d(9)), after.hands[YOU].toSet())
        assertEquals(-100, Canastra.redThreePoints(after, 0))
        val open = after.copy(melds = listOf(listOf(listOf(h(8), c(8), d(8))), emptyList()))
        assertEquals(100, Canastra.redThreePoints(open, 0))
        assertEquals(800, Canastra.redThreePoints(open.copy(redThrees = listOf(listOf(h(3), d(3), h(3, 1), d(3, 1)), emptyList())), 0))
    }

    @Test
    fun twoPlayersGoOutWithTwoCanastasAndPairsWithOne() {
        val one = table(CLASSIC, listOf(s(3), c(3), s(3, 1)), yourMelds = listOf(canasta(9)))
        assertEquals(CanastraError.BLACK_THREES, error(Canastra.meldNew(one, one.hands[YOU])))
        assertEquals(CanastraError.CANNOT_GO_OUT, error(Canastra.discard(one.copy(hands = listOf(listOf(h(5)), one.hands[1])), h(5))))
        val two = ok(Canastra.meldNew(one.copy(melds = listOf(listOf(canasta(9), canasta(10)), emptyList())), one.hands[YOU]))
        assertTrue(two.finished)
        assertEquals(1, Canastra.deal(Random(1), CLASSIC, 4).canastasToGoOut)
        assertEquals(2, Canastra.deal(Random(1), CLASSIC, 2).canastasToGoOut)
    }

    // Both

    private fun allCards(s: CanastraState) = s.stock + s.discard + s.hands.flatten() + s.mortos.flatten() + s.melds.flatten().flatten() + s.redThrees.flatten()

    @Test
    fun theDeal() {
        repeat(40) { seed ->
            for (rules in CanastraRules.entries) for (players in listOf(2, 4)) {
                val s = Canastra.deal(Random(seed), rules, players)
                val classic = rules == CLASSIC
                assertTrue(s.hands.all { it.size == if (classic && players == 2) 15 else 11 })
                assertEquals(if (classic) 0 else 2, s.mortos.size)
                assertEquals(classic, s.discard.isNotEmpty())
                assertFalse("the pile starts with a card that can be used", classic && (Canastra.isWild(s.discard.last()) || Canastra.isRedThree(s.discard.last())))
                assertTrue(!classic || s.hands.flatten().none { Canastra.isRedThree(it) })
                assertEquals(if (classic) 108 else 104, allCards(s).toSet().size)
            }
        }
    }

    @Test
    fun theHandEndsAfterTheDiscardOfWhoeverDrewTheLastCard() {
        for (rules in CanastraRules.entries) {
            val s = table(rules, listOf(h(5), h(9)), drawn = false, stock = listOf(d(9)), mortos = emptyList())
            val drawn = Canastra.drawFromStock(s)
            assertTrue(drawn.drawn && !drawn.finished)
            val end = ok(Canastra.discard(drawn, h(9)))
            assertTrue(end.finished)
            assertEquals(-1, end.wentOut)
        }
    }

    @Test
    fun aSavedHandRoundTrips() {
        for (rules in CanastraRules.entries) {
            val s = Canastra.deal(Random(3), rules, 4)
            val saved = AppJson.encodeToString(CanastraState.serializer(), s)
            assertTrue("the rules are saved by their key", saved.contains("\"${rules.key}\""))
            assertEquals(s, AppJson.decodeFromString(CanastraState.serializer(), saved))
        }
    }

    @Test
    fun handsAgainstTheComputerAlwaysEnd() {
        for (rules in CanastraRules.entries) for (difficulty in Difficulty.STANDARD) for (players in listOf(2, 4)) {
            var out = 0
            repeat(15) { seed ->
                var s = Canastra.deal(Random(seed * 7 + players), rules, players)
                val total = allCards(s).size
                val random = Random(seed)
                var turns = 0
                while (!s.finished) {
                    val before = s.turn
                    val steps = CanastraAi.playTurn(s, difficulty, random)
                    assertTrue("the computer always does something", steps.isNotEmpty())
                    s = steps.last()
                    assertTrue(s.finished || s.turn != before)
                    assertEquals(total, allCards(s).toSet().size)
                    for (m in s.melds.flatten()) assertNotNull("valid game $m", Canastra.arrange(rules, m))
                    if (rules == CLASSIC) for (side in s.melds) assertEquals("one game of each rank", side.size, side.map { Canastra.setRank(it) }.toSet().size)
                    assertTrue("$rules $difficulty $players $seed ends", ++turns < 600)
                }
                if (s.wentOut >= 0) out++
            }
            println("$rules $difficulty $players: went out in $out of 15")
            assertTrue("$rules $difficulty $players: someone goes out", out > 0)
        }
    }

    @Test
    fun theHarderComputerScoresMore() {
        fun average(rules: CanastraRules, difficulty: Difficulty): Double {
            var total = 0
            repeat(60) { seed ->
                var s = Canastra.deal(Random(seed + 500), rules, 2)
                val random = Random(seed)
                // The computer at this level in seat 1 against an Easy player in seat 0.
                while (!s.finished) s = CanastraAi.playTurn(s, if (s.turn == COMPUTER) difficulty else Difficulty.EASY, random).last()
                total += Canastra.score(s, 1).total - Canastra.score(s, 0).total
            }
            return total / 60.0
        }
        for (rules in CanastraRules.entries) {
            val (easy, medium, hard) = Difficulty.STANDARD.map { average(rules, it) }
            println("$rules: easy $easy, medium $medium, hard $hard")
            assertTrue("$rules: medium over easy", medium > easy)
            assertTrue("$rules: hard over medium", hard > medium)
        }
    }

    @Test
    fun theComputerNeverLooksAtOtherHands() {
        for (rules in CanastraRules.entries) repeat(10) { seed ->
            var s = Canastra.deal(Random(seed), rules, 2)
            val r = Random(seed)
            repeat(8) { if (!s.finished) s = CanastraAi.playTurn(s, Difficulty.HARD, r).last() }
            if (s.finished) return@repeat
            // The same table with other cards in the opponent's hand: the same turn is played.
            val other = 1 - s.turn
            val swapped = s.copy(hands = s.hands.toMutableList().also { it[other] = it[other].map { h(4) } })
            val a = CanastraAi.playTurn(s, Difficulty.HARD, Random(1)).last()
            val b = CanastraAi.playTurn(swapped, Difficulty.HARD, Random(1)).last()
            assertEquals(a.melds to a.discard, b.melds to b.discard)
        }
    }

    @Test
    fun theLessonLeadsToARunAndADiscard() {
        val taken = ok(Canastra.takeDiscardPile(canastraLesson))
        val run = ok(Canastra.meldNew(taken, listOf(h(4), h(5), h(6))))
        assertEquals(COMPUTER, ok(Canastra.discard(run, s(13))).turn)
    }
}
