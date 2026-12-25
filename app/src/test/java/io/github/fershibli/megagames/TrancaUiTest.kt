package io.github.fershibli.megagames

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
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
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.games.tranca.Tranca
import io.github.fershibli.megagames.games.tranca.TrancaAi
import io.github.fershibli.megagames.games.tranca.TrancaState
import io.github.fershibli.megagames.ui.screens.GameChoices
import io.github.fershibli.megagames.ui.screens.StartScreen
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Tranca played by tapping like a person: taking the pile, the lock of a black 3, four in pairs and the phone passed round. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class TrancaUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val english = Settings(language = AppLanguage.ENGLISH)

    private fun load(store: SaveStore): TrancaState? {
        store.flush()
        return store.load()?.let { AppJson.decodeFromJsonElement(TrancaState.serializer(), it.state) }
    }

    /** Moves the test clock on (the computers wait before each step) until [done]. */
    private fun await(store: SaveStore, done: (TrancaState) -> Boolean): TrancaState? {
        var saved: TrancaState? = null
        for (attempt in 0 until 300) {
            rule.mainClock.advanceTimeBy(400)
            rule.waitForIdle()
            saved = load(store)
            if (saved != null && done(saved)) return saved
            Thread.sleep(20)
        }
        return saved
    }

    private fun play(state: TrancaState, store: SaveStore, setup: PlaySetup = PlaySetup(seats = state.players)) {
        val host = GameHost(GameId.TRANCA, Difficulty.EASY, AppJson.encodeToJsonElement(TrancaState.serializer(), state), store, null, setup) {}
        rule.setContent { MegaGamesTheme(english) { GameContent(GameId.TRANCA, host) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("tranca-hand").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun tapCard(name: String) {
        rule.onNodeWithContentDescription(name).performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test
    fun twoCardsAndThePileMakeASetAndTheRestComesToTheHand() {
        val store = SaveStore(app).apply { clear() }
        play(pileState(), store)
        rule.onNodeWithText("Your turn: draw a card, or take the pile if its top card goes into a meld").assertIsDisplayed()
        tapCard("9♥")
        tapCard("9♣")
        rule.onNodeWithText("Take the pile (3)").performClick()
        rule.waitForIdle()
        val after = await(store) { it.drawn }!!
        assertEquals(listOf(listOf(Card(Suit.HEARTS, 9), Card(Suit.CLUBS, 9), Card(Suit.SPADES, 9))), after.melds[0])
        assertTrue(after.hands[0].containsAll(listOf(Card(Suit.HEARTS, 4), Card(Suit.CLUBS, 11))))
        rule.onNodeWithText("Select 3 or more cards to lay down, or one card to discard").assertIsDisplayed()
        store.clear()
    }

    @Test
    fun oneCardIsNotEnoughToTakeThePile() {
        val store = SaveStore(app).apply { clear() }
        play(pileState(), store)
        tapCard("9♥")
        rule.onNodeWithText("Take the pile (3)").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("The top card of the pile must go into a meld: select two cards that go with it, or tap one of your melds.").assertIsDisplayed()
        assertEquals(false, load(store)?.drawn ?: false)
        store.clear()
    }

    @Test
    fun aBlackThreeOnTopLocksThePile() {
        val store = SaveStore(app).apply { clear() }
        play(pileState().let { it.copy(discard = it.discard + Card(Suit.CLUBS, 3)) }, store)
        rule.onNodeWithText("A black 3 locks the pile: draw a card").assertIsDisplayed()
        rule.onNodeWithText("Take the pile (4)").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Pile (4) · locked").assertExists()
        // Drawing still works, and the hand can't take the pile.
        rule.onNodeWithText("Draw a card").performClick()
        rule.waitForIdle()
        assertEquals(true, await(store) { it.drawn }?.drawn)
        store.clear()
    }

    @Test
    fun theScoresCountTheRedThreesWithTheCanasta() {
        val store = SaveStore(app).apply { clear() }
        val s = pileState().copy(
            melds = listOf(listOf((4..10).map { Card(Suit.DIAMONDS, it, 1) }), emptyList()),
            redThrees = listOf(listOf(Card(Suit.HEARTS, 3)), listOf(Card(Suit.DIAMONDS, 3, 1))),
        )
        play(s, store)
        // You: a clean canasta (250) and a red 3 (+100), less the morto. The computer: a red 3 without canasta.
        rule.onNodeWithTag("tranca-score-0").assertTextEquals("${250 + 100 - 100}")
        rule.onNodeWithTag("tranca-score-1").assertTextEquals("${-100 - 100}")
        rule.onNodeWithText("Red 3s: +100").assertExists()
        rule.onNodeWithText("Red 3s: -100").assertExists()
        rule.onNodeWithText("Clean canasta • 250 pt").assertExists()
        store.clear()
    }

    @Test
    fun fourInPairsPlaysAWholeRound() {
        val store = SaveStore(app).apply { clear() }
        var setup by mutableStateOf<PlaySetup?>(null)
        rule.setContent {
            MegaGamesTheme(english) {
                val chosen = setup
                if (chosen == null) {
                    StartScreen(GameId.TRANCA, GameChoices(table = GameId.TRANCA.tables.first()), { setup = PlaySetup(seats = it.table!!.seats, teams = it.table!!.teams) }, {}, {}, {})
                } else {
                    val host = remember(chosen) { GameHost(GameId.TRANCA, Difficulty.EASY, null, store, null, chosen) {} }
                    GameContent(GameId.TRANCA, host)
                }
            }
        }
        rule.onNodeWithText("In pairs: partners sit opposite each other").performScrollTo().performClick()
        rule.onNodeWithTag("start-play").performClick()
        val start = await(store) { it.players == 4 }!!
        assertEquals(listOf(11, 11, 11, 11), start.hands.map { it.size })
        for (name in listOf("Left", "Partner", "Right", "Us", "Them")) rule.onNodeWithText(name).assertIsDisplayed()
        rule.onNodeWithText("Draw a card").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("tranca-hand").onChildren().onFirst().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Discard").performClick()
        rule.waitForIdle()
        val seen = HashSet<Int>()
        var back: TrancaState? = null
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
        val host = GameHost(GameId.TRANCA, Difficulty.EASY, null, store, null, PlaySetup(together = true, seats = 2)) {}
        rule.setContent { MegaGamesTheme(english) { GameContent(GameId.TRANCA, host) } }
        rule.waitForIdle()
        val inHand = hasClickAction() and hasAnyAncestor(hasTestTag("tranca-hand"))
        val firstPlayer = hasText("Player 1") and hasAnyAncestor(hasTestTag("handoff"))
        rule.waitUntil(10_000) { rule.onAllNodes(firstPlayer, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodes(inHand).fetchSemanticsNodes().size)
        rule.onNodeWithContentDescription("Ready, it is my turn").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("handoff").fetchSemanticsNodes().isEmpty() }
        assertEquals(11, rule.onAllNodes(inHand).fetchSemanticsNodes().size)
        rule.onNodeWithText("Draw a card").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("tranca-hand").onChildren().onFirst().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Discard").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Pass to the next player").assertIsDisplayed()
        rule.onNode(hasText("Player 2") and hasAnyAncestor(hasTestTag("handoff")), useUnmergedTree = true).assertIsDisplayed()
        assertEquals(0, rule.onAllNodes(inHand).fetchSemanticsNodes().size)
        // Player 2 is a person: the computer does not play for them.
        val waiting = await(store) { it.turn == 1 }!!
        for (attempt in 0 until 8) { rule.mainClock.advanceTimeBy(1000); rule.waitForIdle() }
        assertEquals(waiting, load(store))
        store.clear()
    }

    companion object {
        private fun cards(suit: Suit, vararg ranks: Int, deck: Int = 0) = ranks.map { Card(suit, it, deck) }

        /** Your turn before drawing: the 9♠ on top of the pile goes with the 9♥ and 9♣ of the hand. */
        fun pileState() = TrancaState(
            stock = cards(Suit.DIAMONDS, 1, 5, 6, 7, 13) + cards(Suit.SPADES, 4, 5, 6, 12) + cards(Suit.CLUBS, 5, 6, 7),
            discard = listOf(Card(Suit.HEARTS, 4), Card(Suit.CLUBS, 11), Card(Suit.SPADES, 9)),
            mortos = listOf(cards(Suit.HEARTS, 5, 6, 7, deck = 1), cards(Suit.CLUBS, 8, 9, 10, deck = 1)),
            hands = listOf(
                cards(Suit.HEARTS, 9, 12, 13) + cards(Suit.CLUBS, 9, 2) + cards(Suit.DIAMONDS, 8, 9, 10, 11, 12) + cards(Suit.SPADES, 3),
                cards(Suit.SPADES, 7, 8, 10, 11, 13) + cards(Suit.HEARTS, 8, 10, 11, 1) + cards(Suit.CLUBS, 12, 13),
            ),
            melds = listOf(emptyList(), emptyList()),
            redThrees = listOf(emptyList(), emptyList()),
            tookMorto = listOf(false, false),
        )

        /**
         * [players] at the table a few rounds in, your turn before drawing: melds on both sides and
         * still a good hand to choose from.
         */
        fun fourState(players: Int = 4): TrancaState = generateSequence(21) { it + 1 }.firstNotNullOf { seed ->
            val r = Random(seed)
            var s = Tranca.deal(r, players)
            var turns = 0
            while (!s.finished && turns < 60) {
                if (turns >= 12 && s.turn == 0 && s.hands[0].size >= 7 && s.melds.all { it.size >= 2 } && s.redThrees.any { it.isNotEmpty() }) return@firstNotNullOf s
                s = TrancaAi.playTurn(s, Difficulty.MEDIUM, r).last()
                turns++
            }
            null
        }

        fun twoHost() = GameHost(
            GameId.TRANCA, Difficulty.MEDIUM, AppJson.encodeToJsonElement(TrancaState.serializer(), fourState(2)), null, null, PlaySetup(seats = 2),
        ) {}

        fun fourHost() = GameHost(
            GameId.TRANCA, Difficulty.MEDIUM, AppJson.encodeToJsonElement(TrancaState.serializer(), fourState(4)), null, null, PlaySetup(seats = 4, teams = 2),
        ) {}

        fun lockedHost() = GameHost(
            GameId.TRANCA, Difficulty.MEDIUM, AppJson.encodeToJsonElement(TrancaState.serializer(), pileState().let { it.copy(discard = it.discard + Card(Suit.SPADES, 3)) }),
            null, null, PlaySetup(seats = 2),
        ) {}
    }
}
