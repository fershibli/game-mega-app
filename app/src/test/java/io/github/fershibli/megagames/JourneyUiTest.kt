package io.github.fershibli.megagames

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.assertTextEquals
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.Settings
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.games.GameContent
import io.github.fershibli.megagames.games.journey.Friend
import io.github.fershibli.megagames.games.journey.Gear
import io.github.fershibli.megagames.games.journey.HeroClass
import io.github.fershibli.megagames.games.journey.Region
import io.github.fershibli.megagames.games.journey.Regions
import io.github.fershibli.megagames.games.journey.JOURNEY_WORLD_KEY
import io.github.fershibli.megagames.games.journey.Journey
import io.github.fershibli.megagames.games.journey.JourneyWorld
import io.github.fershibli.megagames.games.journey.JourneyMode
import io.github.fershibli.megagames.games.journey.Points
import io.github.fershibli.megagames.games.journey.Talent
import io.github.fershibli.megagames.games.journey.Cell
import io.github.fershibli.megagames.games.journey.Dir
import io.github.fershibli.megagames.games.journey.Villager
import io.github.fershibli.megagames.games.journey.Walk
import io.github.fershibli.megagames.games.journey.WalkMap
import io.github.fershibli.megagames.games.journey.WalkView
import io.github.fershibli.megagames.ui.theme.MegaGamesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The journey like a person plays it: make a hero, go to the first spot, win the battle, and it is all kept. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class JourneyUiTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private lateinit var store: WorldStore

    @Before fun clean() {
        store = WorldStore(app)
        store.save(JOURNEY_WORLD_KEY, JourneyWorld.serializer(), JourneyWorld())
        store.flush()
    }

    private fun show() {
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.JOURNEY, GameHost(GameId.JOURNEY, Difficulty.EASY, null, null) {}) } }
        rule.waitForIdle()
        listen()
    }

    /** Goes through the scenes of the story on screen, if any; returns who spoke. */
    private fun listen(): List<String> {
        val who = ArrayList<String>()
        while (rule.onAllNodes(hasTestTag("journey-scene-next")).fetchSemanticsNodes().isNotEmpty()) {
            who += rule.onNodeWithTag("journey-scene-who", useUnmergedTree = true).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString()
            rule.onNodeWithTag("journey-scene-next").performClick()
            rule.waitForIdle()
        }
        return who
    }

    private fun saved(): JourneyWorld {
        store.flush()
        return store.load(JOURNEY_WORLD_KEY, JourneyWorld.serializer())!!
    }

    @Test
    fun makeAHeroWinTheFirstBattleAndItIsKept() {
        show()
        rule.onNodeWithTag("journey-class-mage").performClick()
        rule.onNodeWithTag("journey-name").performTextReplacement("Rosa")
        rule.onNodeWithTag("journey-start").performClick()
        rule.waitForIdle()
        // The Queen calls for help (Bento answers), then the Saci tells about the forest.
        assertEquals(listOf("Queen Clara", "Queen Clara", "Bento", "Saci"), listen())
        assertTrue(saved().seen.containsAll(listOf("prologue", "arrive_forest")))
        rule.onNodeWithTag("journey-status").assertExists()
        rule.onNodeWithText("Lights: 0/5", substring = true).assertExists()
        assertEquals("Rosa", saved().hero!!.name)
        assertEquals(HeroClass.MAGE, saved().hero!!.heroClass)
        // The first spot: a battle with two slimes. Let the group play by itself.
        rule.onNodeWithTag("journey-spot-0").performClick()
        rule.waitForIdle()
        assertNotNull(saved().battle)
        rule.onNodeWithTag("journey-auto").performClick()
        rule.mainClock.autoAdvance = false
        var ms = 0L
        while (ms < 120_000L && rule.onAllNodes(hasText("Victory", substring = true)).fetchSemanticsNodes().isEmpty()) {
            rule.mainClock.advanceTimeBy(500)
            ms += 500
        }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag("journey-ok").performClick()
        rule.waitForIdle()
        val w = saved()
        assertTrue(0 in w.cleared)
        assertEquals(2, w.hero!!.level)
        // The new level waits for a choice.
        rule.onNodeWithTag("journey-choice-0").performClick()
        rule.waitForIdle()
        assertEquals(0, saved().levelUps)
    }

    @Test
    fun theInnRestsTheGroupAndTheLevelOfTheEnemiesCanChange() {
        val tired = Journey.start("Rosa", HeroClass.KNIGHT).let { it.copy(hp = mapOf("hero" to 5)) }
        store.save(JOURNEY_WORLD_KEY, JourneyWorld.serializer(), tired)
        store.flush()
        show()
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.onNodeWithTag("journey-inn").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Everyone rested", substring = true).assertExists()
        rule.onNodeWithTag("journey-message-ok").performClick()
        rule.onNodeWithTag("journey-level-hard").performClick()
        rule.waitForIdle()
        val w = saved()
        assertEquals(Journey.maxStats(w, "hero").hp, Journey.hp(w, "hero"))
        assertEquals(Difficulty.HARD, w.difficulty)
    }

    private fun seed(w: JourneyWorld) {
        store.save(JOURNEY_WORLD_KEY, JourneyWorld.serializer(), w)
        store.flush()
    }

    @Test
    fun theShopSellsASwordAndTheTavernSwapsFriends() {
        seed(Journey.start("Rosa", HeroClass.KNIGHT).copy(gold = 200, party = listOf(Friend.BENTO, Friend.LIA, Friend.IARA), reserve = listOf(Friend.ZECA)))
        show()
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.onNodeWithTag("journey-shop").performClick()
        rule.onNodeWithTag("journey-gear-iron_sword").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-message-ok").performClick()
        var w = saved()
        assertTrue(Gear.IRON_SWORD in w.worn)
        assertEquals(200 - Gear.IRON_SWORD.price, w.gold)
        rule.onNodeWithText("Back").performClick()
        rule.onNodeWithTag("journey-tavern").performClick()
        // The group is full: Lia stays behind so Zeca can come.
        rule.onNodeWithTag("journey-leave-lia").performClick()
        rule.onNodeWithTag("journey-take-zeca").performClick()
        rule.waitForIdle()
        w = saved()
        assertEquals(listOf(Friend.BENTO, Friend.IARA, Friend.ZECA), w.party)
        assertEquals(listOf(Friend.LIA), w.reserve)
    }

    @Test
    fun theNextRegionStaysClosedBeforeTheForestBoss() {
        seed(Journey.start("Rosa", HeroClass.ARCHER))
        show()
        rule.onNodeWithTag("journey-region-next").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Not yet", substring = true).assertExists()
        rule.onNodeWithTag("journey-message-ok").performClick()
        assertEquals(Region.FOREST, saved().region)
    }

    @Test
    fun withTheForestDoneTheRiverOpens() {
        val forest = Region.FOREST.spots.indices.map { Regions.id(Region.FOREST, it) }.toSet()
        seed(Journey.start("Rosa", HeroClass.ARCHER).copy(cleared = forest))
        show()
        rule.onNodeWithTag("journey-region-next").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("River").assertExists()
        assertEquals(Region.RIVER, saved().region)
        // The boto tells about the river the first time only.
        assertEquals(listOf("Boto"), listen())
        rule.onNodeWithTag("journey-region-prev").performClick()
        rule.onNodeWithTag("journey-region-next").performClick()
        rule.waitForIdle()
        assertEquals(emptyList<String>(), listen())
        rule.onNodeWithText("Lights: 1/5", substring = true).assertExists()
    }

    @Test
    fun withTheFiveLightsBackTheQueenTellsTheEnd() {
        val all = Region.entries.flatMap { r -> r.spots.indices.map { Regions.id(r, it) } }.toSet()
        seed(Journey.start("Rosa", HeroClass.HEALER).copy(cleared = all, seen = setOf("prologue", "arrive_forest")))
        rule.setContent { MegaGamesTheme(Settings()) { GameContent(GameId.JOURNEY, GameHost(GameId.JOURNEY, Difficulty.EASY, null, null) {}) } }
        rule.waitForIdle()
        assertEquals(listOf("Queen Clara", "Saci", "Rosa"), listen())
        assertTrue("epilogue" in saved().seen)
        rule.onNodeWithText("Lights: 5/5", substring = true).assertExists()
    }

    private fun sheetShown() = rule.onAllNodes(hasTestTag("journey-sheet")).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theSheetOpensFromTheGroupAndTheTavernAndSavesNothing() {
        val gear = setOf(Gear.IRON_SWORD, Gear.LEATHER)
        val w = Journey.start("Rosa", HeroClass.KNIGHT).copy(owned = gear, worn = gear, party = listOf(Friend.BENTO, Friend.LIA), reserve = listOf(Friend.TITO))
            .copy(seen = io.github.fershibli.megagames.games.journey.Story.ALL.map { it.id }.toSet())
        seed(w)
        show()
        // The hero, from the group under the map: class, level, story, gear and numbers.
        rule.onNodeWithTag("journey-member-hero").performClick()
        rule.waitForIdle()
        assertTrue(sheetShown())
        rule.onNodeWithTag("journey-sheet-level", useUnmergedTree = true).assertTextEquals("Level 1")
        rule.onNodeWithText("trained at the castle", substring = true).assertExists()
        rule.onNodeWithText("Iron sword").assertExists()
        rule.onNodeWithText("Attack: 15 (gear: +3)").assertExists()
        rule.onNodeWithText("Defense: 11 (gear: +2)").assertExists()
        rule.onNodeWithText("Whoever is faster plays first.").assertExists()
        rule.onNodeWithTag("journey-sheet-spell-power_strike").assertExists()
        rule.onNodeWithTag("journey-sheet-close").performClick()
        rule.waitForIdle()
        assertFalse(sheetShown())
        // A friend: the short title and Isabel's story, and no gear.
        rule.onNodeWithTag("journey-member-bento").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Blacksmith").assertExists()
        rule.onNodeWithText("The village blacksmith", substring = true).assertExists()
        rule.onNodeWithTag("journey-sheet-slot-weapon").assertDoesNotExist()
        rule.onNodeWithTag("journey-sheet-close").performClick()
        rule.waitForIdle()
        assertFalse(sheetShown())
        // At the tavern, a friend who waits there has a sheet too.
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.onNodeWithTag("journey-tavern").performClick()
        rule.onNodeWithTag("journey-friend-tito").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("An owl wizard", substring = true).assertExists()
        rule.onNodeWithTag("journey-sheet-close").performClick()
        rule.waitForIdle()
        assertFalse(sheetShown())
        // Looking at the sheets changed nothing in the save.
        assertEquals(w, saved())
        // The button beside the friend still takes or leaves: Lia stays at the tavern.
        rule.onNodeWithTag("journey-leave-lia").performClick()
        rule.waitForIdle()
        assertFalse(sheetShown())
        assertEquals(listOf(Friend.BENTO), saved().party)
    }

    @Test
    fun inBattleTheSheetOpensButATargetChoiceOnlyChoosesTheTarget() {
        var w = Journey.visit(Journey.start("Rosa", HeroClass.KNIGHT), 0)
        var b = w.battle!!
        while (!b.fighters[b.current].ally) b = Journey.enemyTurn(b)
        w = w.copy(battle = b)
        seed(w)
        show()
        // Out of the choice of a target, the hero's picture opens the sheet (and the battle waits).
        rule.onNodeWithTag("journey-fighter-hero").performClick()
        rule.waitForIdle()
        assertTrue(sheetShown())
        rule.onNodeWithText("trained at the castle", substring = true).assertExists()
        rule.onNodeWithTag("journey-sheet-close").performClick()
        rule.waitForIdle()
        assertFalse(sheetShown())
        assertEquals(b, saved().battle)
        // Choosing whom to attack: a tap on a friend opens nothing, a tap on the enemy attacks it.
        rule.onNodeWithTag("journey-attack").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-fighter-hero").performClick()
        rule.waitForIdle()
        assertFalse(sheetShown())
        assertEquals(b, saved().battle)
        rule.onNodeWithTag("journey-fighter-foe0").performClick()
        rule.waitForIdle()
        assertFalse(sheetShown())
        // The blow landed: the first slime has less life (the battle goes on by itself from here).
        val foe = { battle: io.github.fershibli.megagames.games.journey.Battle -> battle.fighters.first { it.id == "foe0" }.hp }
        assertTrue(foe(saved().battle!!) < foe(b))
    }

    /** A battle at the first spot, played on by itself until [stop] says so. */
    private fun battleUntil(w0: JourneyWorld, stop: (io.github.fershibli.megagames.games.journey.Battle) -> Boolean): JourneyWorld {
        val told = w0.copy(seen = io.github.fershibli.megagames.games.journey.Story.ALL.map { it.id }.toSet())
        val w = Journey.visit(told, 0)
        var b = w.battle!!
        var turns = 0
        while (!stop(b) && turns < 40) {
            b = if (b.fighters[b.current].ally) Journey.act(b, io.github.fershibli.megagames.games.journey.Action(io.github.fershibli.megagames.games.journey.Action.Kind.DEFEND)) else Journey.enemyTurn(b)
            turns++
        }
        assertTrue(stop(b))
        return w.copy(battle = b)
    }

    @Test
    fun enemyTurnsWaitWhileASheetIsOpen() {
        val w = battleUntil(Journey.start("Rosa", HeroClass.KNIGHT)) { !it.fighters[it.current].ally && it.outcome == null }
        seed(w)
        rule.mainClock.autoAdvance = false
        show()
        // On an enemy's turn, the hero's picture opens the sheet; the enemy does not play meanwhile.
        rule.onNodeWithTag("journey-fighter-hero").performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        assertTrue(sheetShown())
        rule.mainClock.advanceTimeBy(3_000)
        rule.waitForIdle()
        assertEquals(w.battle, saved().battle)
        // Closed, the enemy plays after its pause.
        rule.onNodeWithTag("journey-sheet-close").performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        assertFalse(sheetShown())
        rule.mainClock.advanceTimeBy(5_000)
        rule.waitForIdle()
        assertTrue(saved().battle != w.battle)
    }

    @Test
    fun choosingAFriendAsTheTargetHealsAndOpensNoSheet() {
        val tired = Journey.start("Rosa", HeroClass.HEALER).copy(hp = mapOf(Friend.BENTO.name to 20))
        val w = battleUntil(tired) { it.fighters[it.current].id == "hero" && it.outcome == null }
        val bento = { b: io.github.fershibli.megagames.games.journey.Battle -> b.fighters.first { it.id == Friend.BENTO.name }.hp }
        seed(w)
        rule.mainClock.autoAdvance = false
        show()
        rule.onNodeWithTag("journey-magic").performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-spell-mend").performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        // Mend goes to a friend: a tap on Bento's picture heals him and opens no sheet.
        rule.onNodeWithTag("journey-fighter-${Friend.BENTO.name}").performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        assertFalse(sheetShown())
        assertTrue(bento(saved().battle!!) > bento(w.battle!!))
    }

    // ---------------------------------------------------------------------------------------
    // The classic mode (item 36).
    // ---------------------------------------------------------------------------------------

    private val allTold get() = io.github.fershibli.megagames.games.journey.Story.ALL.map { it.id }.toSet()

    @Test
    fun theModeIsChosenWhenTheHeroIsMade() {
        show()
        rule.onNodeWithTag("journey-class-knight").performClick()
        rule.onNodeWithTag("journey-name").performTextReplacement("Helena")
        // Simple comes chosen; Classic is one tap away.
        rule.onNodeWithTag("journey-mode-classic").performScrollTo().performClick()
        rule.onNodeWithTag("journey-start").performScrollTo().performClick()
        rule.waitForIdle()
        listen()
        assertEquals(JourneyMode.CLASSIC, saved().mode)
        assertEquals("Helena", saved().hero!!.name)
    }

    @Test
    fun theModeChangesAtTheInnAndNothingIsLost() {
        val hero = Journey.start("Helena", HeroClass.KNIGHT).let { Journey.gainXp(it, 60) }.let { it.copy(hero = it.hero!!.copy(points = Points(atk = 2)), seen = allTold, levelUps = 0) }
        seed(hero)
        show()
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-inn-mode-classic").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Classic mode", substring = true).assertExists()
        rule.onNodeWithTag("journey-message-ok").performClick()
        rule.waitForIdle()
        assertEquals(JourneyMode.CLASSIC, saved().mode)
        // The classic growth card comes for the free points; closed, it waits for the next level.
        rule.onNodeWithTag("journey-grow-done").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-inn-mode-simple").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Simple mode", substring = true).assertExists()
        rule.onNodeWithTag("journey-message-ok").performClick()
        rule.waitForIdle()
        val back = saved()
        assertEquals(JourneyMode.SIMPLE, back.mode)
        // Points, extras and level all kept as they were.
        assertEquals(hero.hero, back.hero)
        assertEquals(hero.levelUps, back.levelUps)
    }

    @Test
    fun aNewLevelInClassicAsksForPointsAndATalent() {
        val w = Journey.gainXp(Journey.start("Helena", HeroClass.KNIGHT, mode = JourneyMode.CLASSIC), Journey.xpFor(1)).copy(seen = allTold)
        seed(w)
        show()
        // The card shows by itself; the simple choice does not.
        rule.onNodeWithTag("journey-grow").assertExists()
        rule.onNodeWithTag("journey-choice-0").assertDoesNotExist()
        // Nothing has to be spent at once, and the card says so.
        rule.onNodeWithTag("journey-grow-keep").assertExists()
        rule.onNodeWithTag("journey-point-atk").performScrollTo().performClick()
        rule.waitForIdle()
        // Undo gives the point back; then one on attack and one on life.
        rule.onNodeWithTag("journey-points-undo").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-point-atk").performScrollTo().performClick()
        rule.onNodeWithTag("journey-point-hp").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-point-def").assertIsNotEnabled()
        rule.onNodeWithTag("journey-talent-knight_guard_1").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-grow-keep").assertDoesNotExist()
        rule.onNodeWithTag("journey-grow-done").performClick()
        rule.waitForIdle()
        val after = saved()
        assertEquals(Points(hp = 1, atk = 1), after.hero!!.points)
        assertEquals(listOf(Talent.KNIGHT_GUARD_1), after.hero!!.talents)
        assertEquals(2, after.grown)
        assertFalse(rule.onAllNodes(hasTestTag("journey-grow")).fetchSemanticsNodes().isNotEmpty())
        // The sheet shows the classic sections.
        rule.onNodeWithTag("journey-member-hero").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-sheet-free").assertExists()
        rule.onNodeWithTag("journey-sheet-crit").performScrollTo()
        rule.onNodeWithTag("journey-sheet-talent-knight_guard_1").performScrollTo()
        rule.onNodeWithTag("journey-sheet-bag").performScrollTo()
        rule.onNodeWithTag("journey-sheet-close").performClick()
        rule.waitForIdle()
        assertEquals(after, saved())
    }

    @Test
    fun pointsLeftForLaterAreSpentFromTheSheet() {
        val w = Journey.gainXp(Journey.start("Helena", HeroClass.MAGE, mode = JourneyMode.CLASSIC), Journey.xpFor(1)).let { it.copy(seen = allTold, grown = it.hero!!.level) }
        seed(w)
        show()
        rule.onNodeWithTag("journey-grow").assertDoesNotExist()
        rule.onNodeWithTag("journey-member-hero").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-sheet-grow").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-grow").assertExists()
        rule.onNodeWithTag("journey-point-mp").performScrollTo().performClick()
        rule.onNodeWithTag("journey-grow-done").performClick()
        rule.waitForIdle()
        assertEquals(Points(mp = 1), saved().hero!!.points)
    }

    @Test
    fun inABattleTheFreePointsShowButWaitForTheEnd() {
        val grown = Journey.gainXp(Journey.start("Helena", HeroClass.KNIGHT, mode = JourneyMode.CLASSIC), Journey.xpFor(1)).let { it.copy(seen = allTold, grown = it.hero!!.level) }
        var w = Journey.visit(grown, 0)
        var b = w.battle!!
        while (!b.fighters[b.current].ally) b = Journey.enemyTurn(b)
        w = w.copy(battle = b)
        seed(w)
        show()
        rule.onNodeWithTag("journey-fighter-hero").performClick()
        rule.waitForIdle()
        assertTrue(sheetShown())
        // The sheet says what is left, but the numbers are fixed for the fight: no button to spend them.
        rule.onNodeWithTag("journey-sheet-free").performScrollTo().assertExists()
        rule.onNodeWithTag("journey-sheet-grow").assertDoesNotExist()
        rule.onNodeWithTag("journey-sheet-close").performClick()
        rule.waitForIdle()
        assertFalse(sheetShown())
        rule.onNodeWithTag("journey-grow").assertDoesNotExist()
        assertEquals(b, saved().battle)
        assertEquals(w.hero, saved().hero)
    }

    @Test
    fun inClassicAFullBagSaysSoInTheShop() {
        seed(Journey.start("Helena", HeroClass.KNIGHT, mode = JourneyMode.CLASSIC).copy(gold = 200, potions = 9, ethers = 1, seen = allTold))
        show()
        rule.onNodeWithTag("journey-to-village").performClick()
        rule.onNodeWithTag("journey-shop").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-shop-bag").assertTextEquals("Bag: 10/10")
        rule.onNodeWithTag("journey-buy-potion").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("The bag is full", substring = true).assertExists()
        rule.onNodeWithTag("journey-message-ok").performClick()
        rule.waitForIdle()
        assertEquals(9, saved().potions)
        assertEquals(200, saved().gold)
    }

    // ---------------------------------------------------------------------------------------
    // The advanced mode: the forest as a map to walk (item 37).
    // ---------------------------------------------------------------------------------------

    /** An advanced journey with the story told, the hero standing at [at] (the entrance when `null`). */
    private fun walking(at: Cell? = null, cleared: Set<Int> = emptySet()): JourneyWorld {
        val w = Journey.start("Helena", HeroClass.KNIGHT, mode = JourneyMode.ADVANCED).copy(seen = allTold, cleared = cleared)
        return if (at == null) w else w.copy(walk = Walk(at.x, at.y))
    }

    private fun here(): Cell = WalkMap.place(saved()).cell

    /** Taps square [c] of the map on screen. */
    private fun tapSquare(c: Cell) {
        val node = rule.onNodeWithTag("journey-walk-map").fetchSemanticsNode()
        val hero = here()
        val v = WalkView.of(node.size.width.toFloat(), node.size.height.toFloat(), node.layoutInfo.density.density, hero.x.toFloat(), hero.y.toFloat())
        rule.onNodeWithTag("journey-walk-map").performTouchInput { click(v.center(c)) }
        settle()
    }

    /** Lets a walk under way get to its end (each step waits a moment, at the player's pace). */
    private fun settle() {
        repeat(30) {
            rule.mainClock.advanceTimeBy(300)
            rule.waitForIdle()
        }
    }

    @Test
    fun advancedIsChosenWhenTheHeroIsMadeAndTheForestIsAMap() {
        show()
        rule.onNodeWithTag("journey-class-archer").performClick()
        rule.onNodeWithTag("journey-name").performTextReplacement("Helena")
        rule.onNodeWithTag("journey-mode-advanced").performScrollTo().performClick()
        rule.onNodeWithTag("journey-start").performScrollTo().performClick()
        rule.waitForIdle()
        listen()
        assertEquals(JourneyMode.ADVANCED, saved().mode)
        rule.onNodeWithTag("journey-walk-map").assertExists()
        rule.onNodeWithTag("journey-walk-up").assertExists()
        assertEquals(WalkMap.ENTRANCE, here())
    }

    @Test
    fun theCrossWalksOneSquareAtATimeAndTreesStopTheHero() {
        seed(walking())
        show()
        rule.onNodeWithTag("journey-walk-up").performClick()
        rule.waitForIdle()
        assertEquals(Cell(2, 17), here())
        // A tree to the left: the hero turns, and stays.
        rule.onNodeWithTag("journey-walk-left").performClick()
        rule.waitForIdle()
        assertEquals(Cell(2, 17), here())
        assertEquals(Dir.LEFT, saved().walk!!.facing)
        rule.onNodeWithTag("journey-walk-right").performClick()
        rule.waitForIdle()
        assertEquals(Cell(3, 17), here())
    }

    @Test
    fun aTapOnTheMapWalksThereAndThePlaceIsKept() {
        seed(walking())
        show()
        tapSquare(Cell(4, 16))
        assertEquals(Cell(4, 16), here())
        // Back in the village and again on the map: the hero is where they were.
        rule.onNodeWithTag("journey-walk-village").performClick()
        rule.onNodeWithTag("journey-ask-yes").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-to-map").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-walk-map").assertExists()
        assertEquals(Cell(4, 16), here())
    }

    @Test
    fun aTapOnAVillagerWalksUpAndTalks() {
        seed(walking())
        show()
        tapSquare(Villager.WOODCUTTER.at)
        assertEquals(1, here().steps(Villager.WOODCUTTER.at))
        rule.onNodeWithTag("journey-say").assertExists()
        rule.onNodeWithText("Woodcutter").assertExists()
        rule.onNodeWithText("Good morning", substring = true).assertExists()
        rule.onNodeWithTag("journey-say-next").performClick()
        rule.onNodeWithText("only fight if you want", substring = true).assertExists()
        rule.onNodeWithTag("journey-say-next").performClick()
        rule.waitForIdle()
        assertTrue(rule.onAllNodes(hasTestTag("journey-say")).fetchSemanticsNodes().isEmpty())
        assertTrue(Villager.WOODCUTTER.name in saved().walk!!.talked)
    }

    @Test
    fun aChestOnTheMapOpensOnceAndThenIsEmpty() {
        val chest = WalkMap.CHESTS.first()
        seed(walking(at = Cell(chest.at.x - 1, chest.at.y), cleared = setOf(0, 1, 2)))
        show()
        val potions = saved().potions
        rule.onNodeWithTag("journey-walk-right").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Little chest").assertExists()
        rule.onNodeWithTag("journey-say-next").performClick()
        rule.waitForIdle()
        assertEquals(potions + chest.potions, saved().potions)
        assertTrue(chest.id in saved().walk!!.opened)
        rule.onNodeWithTag("journey-walk-right").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Empty", substring = true).assertExists()
        rule.onNodeWithTag("journey-say-next").performClick()
        rule.waitForIdle()
        assertEquals(potions + chest.potions, saved().potions)
    }

    @Test
    fun visibleEnemiesAskFirstAndAWonBattleClearsThePath() {
        val from = WalkMap.SPOTS[0].from
        seed(walking(at = from))
        show()
        // Walking into the slimes asks; "Not now" starts nothing.
        rule.onNodeWithTag("journey-walk-up").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Fight now?", substring = true).assertExists()
        rule.onNodeWithTag("journey-ask-no").performClick()
        rule.waitForIdle()
        assertEquals(null, saved().battle)
        // Again, and this time the fight.
        rule.onNodeWithTag("journey-walk-up").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-ask-yes").performClick()
        rule.waitForIdle()
        assertNotNull(saved().battle)
        rule.onNodeWithTag("journey-auto").performClick()
        rule.mainClock.autoAdvance = false
        var ms = 0L
        while (ms < 120_000L && rule.onAllNodes(hasText("Victory", substring = true)).fetchSemanticsNodes().isEmpty()) {
            rule.mainClock.advanceTimeBy(500)
            ms += 500
        }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag("journey-ok").performClick()
        rule.waitForIdle()
        val w = saved()
        assertTrue(WalkMap.id(0) in w.cleared)
        // Back on the map, where the hero stood; the slimes are gone and the way up is open.
        rule.onAllNodes(hasTestTag("journey-grow-done")).fetchSemanticsNodes().takeIf { it.isNotEmpty() }?.let {
            rule.onNodeWithTag("journey-grow-done").performClick()
            rule.waitForIdle()
        }
        rule.onNodeWithTag("journey-walk-map").assertExists()
        assertEquals(from, here())
        rule.onNodeWithTag("journey-walk-up").performClick()
        rule.waitForIdle()
        assertEquals(WalkMap.SPOTS[0].at, here())
    }

    @Test
    fun whereAmITellsWhatIsNearAndWalksThere() {
        seed(walking())
        show()
        rule.onNodeWithTag("journey-walk-where").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-where").assertExists()
        rule.onNodeWithText("Forest, near: Clearing", substring = true).assertExists()
        // The nearest thing is the sign to the village; the next, the slimes on the path.
        rule.onNodeWithTag("journey-where-go-1").performScrollTo().performClick()
        settle()
        rule.onNodeWithText("Fight now?", substring = true).assertExists()
        rule.onNodeWithTag("journey-ask-no").performClick()
        assertEquals(WalkMap.SPOTS[0].from, here())
    }

    @Test
    fun holdingAnArmKeepsWalkingAndLettingGoStops() {
        // A long stretch of path to the right, with nothing on it.
        seed(walking(at = Cell(2, 14), cleared = setOf(0)))
        show()
        rule.mainClock.autoAdvance = false
        val arm = rule.onNodeWithTag("journey-walk-right")
        arm.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(100)
        rule.waitForIdle()
        // One square at once, on the press.
        assertEquals(Cell(3, 14), here())
        // Held on: a pause, then square by square.
        repeat(20) {
            rule.mainClock.advanceTimeBy(100)
            rule.waitForIdle()
        }
        val held = here()
        assertTrue("$held", held.x > 3)
        arm.performTouchInput { up() }
        rule.waitForIdle()
        val letGo = here()
        // Let go: no step more, however long the wait.
        repeat(30) {
            rule.mainClock.advanceTimeBy(100)
            rule.waitForIdle()
        }
        rule.mainClock.autoAdvance = true
        assertEquals(letGo, here())
        assertEquals(14, letGo.y)
    }

    @Test
    fun aBattleLostInTheForestWakesTheGroupAtTheInnAndKeepsThePlace() {
        val from = WalkMap.SPOTS[0].from
        val w = Journey.visit(walking(at = from), WalkMap.id(0))
        seed(w.copy(battle = w.battle!!.copy(outcome = io.github.fershibli.megagames.games.journey.Outcome.LOST)))
        show()
        rule.onNodeWithTag("journey-ok").performClick()
        rule.waitForIdle()
        // In the village, rested, with nothing lost; the place on the map is kept.
        rule.onNodeWithTag("journey-to-map").assertExists()
        val after = saved()
        assertEquals(null, after.battle)
        assertEquals(Journey.maxStats(after, "hero").hp, Journey.hp(after, "hero"))
        rule.onNodeWithTag("journey-to-map").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("journey-walk-map").assertExists()
        assertEquals(from, here())
    }

    @Test
    fun whereAmIAlwaysOffersTheNextPlaceAndAScreenReaderCanWalkThere() {
        // Just after Lia's rescue: the thicket is farther than the card looks around, and still listed.
        seed(walking(at = WalkMap.SPOTS[4].from, cleared = (0..4).toSet()))
        show()
        val thicket = app.getString(io.github.fershibli.megagames.R.string.journey_spot_thicket)
        val action = rule.onNodeWithTag("journey-walk-map").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
            .first { it.label.contains(thicket) }
        rule.runOnIdle { action.action() }
        settle()
        rule.onNodeWithText("Fight now?", substring = true).assertExists()
        assertEquals(WalkMap.SPOTS[5].from, here())
    }
}
