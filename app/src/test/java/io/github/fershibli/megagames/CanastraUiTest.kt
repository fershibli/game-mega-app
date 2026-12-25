package io.github.fershibli.megagames

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.PlaySetup
import io.github.fershibli.megagames.core.SaveStore
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.canastra.Canastra
import io.github.fershibli.megagames.games.canastra.CanastraAi
import io.github.fershibli.megagames.games.canastra.CanastraRules
import io.github.fershibli.megagames.games.canastra.CanastraState
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.ui.screens.GameChoices
import io.github.fershibli.megagames.ui.screens.StartScreen
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Canastra played by tapping like a person, with both sets of rules, four in pairs and the phone passed round. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class CanastraUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val english = Settings(language = AppLanguage.ENGLISH)

    private fun load(store: SaveStore): CanastraState? {
        store.flush()
        return store.load()?.let { AppJson.decodeFromJsonElement(CanastraState.serializer(), it.state) }
    }

    /** Moves the test clock on (the computers wait before each step) until [done]. */
    private fun await(store: SaveStore, done: (CanastraState) -> Boolean): CanastraState? {
        var saved: CanastraState? = null
        for (attempt in 0 until 300) {
            rule.mainClock.advanceTimeBy(400)
            rule.waitForIdle()
            saved = load(store)
            if (saved != null && done(saved)) return saved
            Thread.sleep(20)
        }
        return saved
    }

    private fun play(state: CanastraState, store: SaveStore) {
        val host = host(state, store, Difficulty.EASY)
        rule.setContent { MegaGamesTheme(english) { GameContent(GameId.CANASTRA, host) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("canastra-hand").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun tapCard(name: String) {
        rule.onNodeWithContentDescription(name).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun press(text: String) {
        rule.onNodeWithText(text).performClick()
        rule.waitForIdle()
    }

    @Test
    fun theBrazilianPileIsTakenAndARunLaidDown() {
        val store = SaveStore(app).apply { clear() }
        play(brazilianState(), store)
        rule.onNodeWithText("Your turn: draw a card from the deck or take the discard pile").assertIsDisplayed()
        press("Take the pile (3)")
        for (card in listOf("9♠", "10♠", "J♠")) tapCard(card)
        press("Lay down")
        val after = await(store) { it.melds[0].isNotEmpty() }!!
        assertEquals(listOf(cards(Suit.SPADES, 9, 10, 11)), after.melds[0])
        rule.onNodeWithTag("canastra-score-0").assertTextEquals("30")
        store.clear()
    }

    @Test
    fun aTwoOnTopLocksTheBrazilianPile() {
        val store = SaveStore(app).apply { clear() }
        play(brazilianState().let { it.copy(discard = it.discard + Card(Suit.DIAMONDS, 2)) }, store)
        rule.onNodeWithText("The top card locks the pile: draw from the deck").assertIsDisplayed()
        rule.onNodeWithText("Take the pile (4)").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Pile (4) · locked").assertExists()
        press("Draw a card")
        assertEquals(true, await(store) { it.drawn }?.drawn)
        store.clear()
    }

    @Test
    fun theClassicPileOpensWithAPairAndAJoker() {
        val store = SaveStore(app).apply { clear() }
        play(classicState(), store)
        rule.onNodeWithText("Your turn: draw from the deck, or take the pile if its top card goes into a meld").assertIsDisplayed()
        rule.onNodeWithText("Take the pile (3)").assertIsEnabled()
        tapCard("9♥")
        tapCard("9♣")
        rule.onNodeWithText("To open, your melds must reach this score: 50. Selected: 30").assertIsDisplayed()
        press("Take the pile (3)")
        rule.onNodeWithText("Not enough to open yet: your first melds must reach this score together: 50.").assertIsDisplayed()
        tapCard("Joker")
        press("Take the pile (3)")
        val after = await(store) { it.drawn }!!
        assertEquals(1, after.melds[0].size)
        assertEquals(4, after.melds[0][0].size)
        rule.onNodeWithTag("canastra-score-0").assertTextEquals("80")
        store.clear()
    }

    @Test
    fun theClassicDrawGivesTwoCards() {
        val store = SaveStore(app).apply { clear() }
        val start = classicState()
        play(start, store)
        press("Draw two")
        assertEquals(start.hands[0].size + 2, await(store) { it.drawn }!!.hands[0].size)
        store.clear()
    }

    @Test
    fun choosingClassicForFourPlaysAWholeRound() {
        val store = SaveStore(app).apply { clear() }
        var choices by mutableStateOf<GameChoices?>(null)
        rule.setContent {
            MegaGamesTheme(english) {
                val chosen = choices
                if (chosen == null) {
                    StartScreen(GameId.CANASTRA, GameChoices(variant = GameId.CANASTRA.variant(null), table = GameId.CANASTRA.tables.first()), { choices = it }, {}, {}, {})
                } else {
                    val host = remember(chosen) {
                        GameHost(GameId.CANASTRA, Difficulty.EASY, null, store, chosen.variant, PlaySetup(seats = chosen.table!!.seats, teams = chosen.table!!.teams)) {}
                    }
                    GameContent(GameId.CANASTRA, host)
                }
            }
        }
        rule.onNodeWithText("Brazilian").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Classic").performScrollTo().performClick()
        rule.onNodeWithText("In pairs: partners sit opposite each other").performScrollTo().performClick()
        rule.onNodeWithTag("start-play").performClick()
        val start = await(store) { it.players == 4 }!!
        assertEquals(CanastraRules.CLASSIC, start.rules)
        assertEquals(listOf(11, 11, 11, 11), start.hands.map { it.size })
        for (name in listOf("Left", "Partner", "Right", "Us", "Them")) rule.onNodeWithText(name).assertIsDisplayed()
        press("Draw a card")
        rule.onNodeWithTag("canastra-hand").onChildren().onFirst().performClick()
        rule.waitForIdle()
        press("Discard")
        val seen = HashSet<Int>()
        var back: CanastraState? = null
        for (attempt in 0 until 400) {
            rule.mainClock.advanceTimeBy(300)
            rule.waitForIdle()
            val s = load(store) ?: continue
            seen += s.turn
            if (s.turn == 0 && seen.containsAll(listOf(1, 2, 3)) && !s.drawn) { back = s; break }
            if (s.finished) break
            Thread.sleep(10)
        }
        assertTrue("turns seen: $seen", back != null)
        store.clear()
    }

    @Test
    fun takingTurnsTheCoverHidesTheHandBetweenPlayers() {
        val store = SaveStore(app).apply { clear() }
        val host = GameHost(GameId.CANASTRA, Difficulty.EASY, null, store, null, PlaySetup(together = true, seats = 2)) {}
        rule.setContent { MegaGamesTheme(english) { GameContent(GameId.CANASTRA, host) } }
        val inHand = hasClickAction() and hasAnyAncestor(hasTestTag("canastra-hand"))
        val firstPlayer = hasText("Player 1") and hasAnyAncestor(hasTestTag("handoff"))
        rule.waitUntil(10_000) { rule.onAllNodes(firstPlayer, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodes(inHand).fetchSemanticsNodes().size)
        rule.onNodeWithContentDescription("Ready, it is my turn").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("handoff").fetchSemanticsNodes().isEmpty() }
        assertEquals(11, rule.onAllNodes(inHand).fetchSemanticsNodes().size)
        press("Draw a card")
        rule.onNodeWithTag("canastra-hand").onChildren().onFirst().performClick()
        rule.waitForIdle()
        press("Discard")
        rule.onNodeWithText("Pass to the next player").assertIsDisplayed()
        assertEquals(0, rule.onAllNodes(inHand).fetchSemanticsNodes().size)
        // Player 2 is a person: the computer does not play for them.
        val waiting = await(store) { it.turn == 1 }!!
        for (attempt in 0 until 8) { rule.mainClock.advanceTimeBy(1000); rule.waitForIdle() }
        assertEquals(waiting, load(store))
        store.clear()
    }

    companion object {
        private fun cards(suit: Suit, vararg ranks: Int, deck: Int = 0) = ranks.map { Card(suit, it, deck) }

        private fun host(state: CanastraState, store: SaveStore?, difficulty: Difficulty) = GameHost(
            GameId.CANASTRA, difficulty, AppJson.encodeToJsonElement(CanastraState.serializer(), state), store, GameId.CANASTRA.variant(state.rules.key),
            PlaySetup(seats = state.players, teams = if (state.partners) 2 else 0),
        ) {}

        /** Your turn before drawing: the 9♠ on top of the pile goes with the 10♠ and J♠ of the hand. */
        fun brazilianState() = CanastraState(
            rules = CanastraRules.BRAZILIAN,
            stock = cards(Suit.DIAMONDS, 1, 5, 6, 7, 13) + cards(Suit.SPADES, 4, 5, 6, 12) + cards(Suit.CLUBS, 5, 6, 7),
            discard = listOf(Card(Suit.HEARTS, 4), Card(Suit.CLUBS, 11), Card(Suit.SPADES, 9)),
            mortos = listOf(cards(Suit.HEARTS, 5, 6, 7, deck = 1), cards(Suit.CLUBS, 8, 9, 10, deck = 1)),
            hands = listOf(
                cards(Suit.HEARTS, 9, 12, 13) + cards(Suit.CLUBS, 9, 2) + cards(Suit.DIAMONDS, 8, 9, 11) + cards(Suit.SPADES, 3, 10, 11),
                cards(Suit.SPADES, 7, 8, 13) + cards(Suit.HEARTS, 8, 10, 11, 1) + cards(Suit.CLUBS, 12, 13),
            ),
            melds = listOf(emptyList(), emptyList()),
            redThrees = listOf(emptyList(), emptyList()),
            tookMorto = listOf(false, false),
        )

        /** Your turn before opening: the 9♠ on top of the pile, with 9♥ 9♣ and a joker in hand. */
        fun classicState() = brazilianState().let { s ->
            s.copy(rules = CanastraRules.CLASSIC, mortos = emptyList(), hands = listOf(s.hands[0].filter { it != Card(Suit.DIAMONDS, 9) } + Card(Suit.HEARTS, Card.JOKER), s.hands[1]))
        }

        /** A table a few rounds in, played by the computer: your turn before drawing, with [ready] true. */
        private fun played(rules: CanastraRules, players: Int, ready: (CanastraState) -> Boolean): CanastraState = generateSequence(1) { it + 1 }.take(4000).firstNotNullOf { seed ->
            val r = Random(seed)
            var s = Canastra.deal(r, rules, players)
            repeat(80) {
                if (s.finished) return@firstNotNullOf null
                if (s.turn == 0 && s.hands[0].size in 6..12 && ready(s)) return@firstNotNullOf s
                s = CanastraAi.playTurn(s, Difficulty.MEDIUM, r).last()
            }
            null
        }

        private fun canastas(s: CanastraState) = s.melds.flatten().filter { Canastra.isCanasta(it) }.map { Canastra.isClean(s.rules, it) }.toSet().size

        fun brazilianHost() = host(played(CanastraRules.BRAZILIAN, 2) { canastas(it) == 2 && it.melds.all { m -> m.size in 2..4 } && it.discard.size >= 2 && !it.locked }, null, Difficulty.MEDIUM)
        fun brazilianLockedHost() = host(
            played(CanastraRules.BRAZILIAN, 2) { it.melds.all { m -> m.size in 1..3 } && it.discard.size >= 3 }.let { it.copy(discard = it.discard + Card(Suit.SPADES, 2, 1)) }, null, Difficulty.MEDIUM,
        )
        fun brazilianPairsHost() = host(played(CanastraRules.BRAZILIAN, 4) { canastas(it) >= 1 && it.melds.all { m -> m.size in 2..5 } && it.discard.size >= 2 }, null, Difficulty.MEDIUM)
        fun classicHost() = host(played(CanastraRules.CLASSIC, 2) { canastas(it) >= 1 && it.melds.all { m -> m.size in 2..5 } && it.redThrees.all { t -> t.isNotEmpty() } && it.hands[0].any { c -> c.isJoker } && !it.locked }, null, Difficulty.MEDIUM)
        fun classicFrozenHost() = host(
            played(CanastraRules.CLASSIC, 2) { it.melds.all { m -> m.size in 1..4 } && it.discard.size >= 3 && !it.locked && !it.frozen }
                .let { it.copy(discard = it.discard.dropLast(2) + Card(Suit.HEARTS, 2, 1) + it.discard.takeLast(1)) },
            null, Difficulty.MEDIUM,
        )
    }
}
