package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.journey.Action
import io.github.fershibli.megagames.games.journey.Battle
import io.github.fershibli.megagames.games.journey.Gear
import io.github.fershibli.megagames.games.journey.Region
import io.github.fershibli.megagames.games.journey.Status
import io.github.fershibli.megagames.games.journey.Friend
import io.github.fershibli.megagames.games.journey.EventKind
import io.github.fershibli.megagames.games.journey.Foe
import io.github.fershibli.megagames.games.journey.HeroClass
import io.github.fershibli.megagames.games.journey.Item
import io.github.fershibli.megagames.games.journey.Journey
import io.github.fershibli.megagames.games.journey.JourneyWorld
import io.github.fershibli.megagames.games.journey.JourneyMode
import io.github.fershibli.megagames.games.journey.Points
import io.github.fershibli.megagames.games.journey.Talent
import io.github.fershibli.megagames.games.journey.Branch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import io.github.fershibli.megagames.games.journey.Outcome
import io.github.fershibli.megagames.games.journey.Regions
import io.github.fershibli.megagames.games.journey.School
import io.github.fershibli.megagames.games.journey.SheetNumber
import io.github.fershibli.megagames.games.journey.Slot
import io.github.fershibli.megagames.games.journey.Stat
import io.github.fershibli.megagames.games.journey.StatChange
import io.github.fershibli.megagames.games.journey.Spell
import io.github.fershibli.megagames.games.journey.SpotKind
import io.github.fershibli.megagames.games.journey.Story
import io.github.fershibli.megagames.games.journey.journeyLesson
import io.github.fershibli.megagames.games.journey.Cell
import io.github.fershibli.megagames.games.journey.Dir
import io.github.fershibli.megagames.games.journey.Thing
import io.github.fershibli.megagames.games.journey.Villager
import io.github.fershibli.megagames.games.journey.Walk
import io.github.fershibli.megagames.games.journey.WalkMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JourneyTest {
    private fun world(cls: HeroClass = HeroClass.KNIGHT) = Journey.start("Ana", cls)

    /** Plays a battle to its end: the group follows the best move, the enemies play their turns. */
    private fun play(b0: Battle, known: Set<io.github.fershibli.megagames.games.journey.Foe> = emptySet()): Battle {
        var b = b0
        var turns = 0
        while (b.outcome == null && turns < 500) {
            b = if (b.fighters[b.current].ally) Journey.act(b, Journey.bestAction(b, known)) else Journey.enemyTurn(b)
            turns++
        }
        return b
    }

    @Test
    fun aNewJourneyHasTheHeroAndBentoAtFullStrength() {
        val w = world()
        assertEquals("Ana", w.hero!!.name)
        assertEquals(listOf(Friend.BENTO), w.party)
        assertEquals(Journey.maxStats(w, "hero").hp, Journey.hp(w, "hero"))
        assertEquals(listOf("hero", "BENTO"), Journey.members(w))
        // Only the first spot of the forest is open.
        assertTrue(Journey.canVisit(w, 0))
        assertFalse(Journey.canVisit(w, 1))
    }

    @Test
    fun theFastestPlaysFirstAndSlownessHalvesSpeed() {
        val w = world(HeroClass.ARCHER)
        val b = Journey.newBattle(w, 3, listOf(Foe.WOLF, Foe.SLIME))
        val speeds = b.queue.map { b.fighters[it].speed }
        assertEquals(speeds.sortedDescending(), speeds)
        val wolf = b.fighters.indexOfFirst { it.foe == Foe.WOLF }
        val slowed = b.fighters[wolf].copy(slowed = 2)
        assertEquals(b.fighters[wolf].spd / 2, slowed.speed)
    }

    @Test
    fun weakSpotsHurtMoreAndResistanceLess() {
        val w = world(HeroClass.MAGE)
        var b = Journey.newBattle(w, 0, listOf(Foe.SLIME, Foe.SLIME))
        // Let the enemies play until it is the hero's turn.
        while (b.fighters[b.current].id != "hero") b = if (b.fighters[b.current].ally) Journey.act(b, Action(Action.Kind.DEFEND)) else Journey.enemyTurn(b)
        val slime = b.fighters.indexOfFirst { it.foe == Foe.SLIME && it.up }
        val fire = Journey.act(b, Action(Action.Kind.SPELL, Spell.SPARK, slime))
        val hit = fire.events.first { it.kind == EventKind.DAMAGE }
        assertTrue(hit.weak)
        assertEquals(setOf(Foe.SLIME), Journey.discovered(fire))
        val ice = Journey.act(b, Action(Action.Kind.SPELL, Spell.FROST, slime))
        val cold = ice.events.first { it.kind == EventKind.DAMAGE }
        assertTrue(cold.resisted)
        assertTrue(hit.amount > cold.amount)
        assertEquals(1.5f, Journey.factor(b.fighters[slime], School.FIRE))
        // The spell cost its mana.
        assertEquals(b.fighters[0].mp - Spell.SPARK.cost, fire.fighters[0].mp)
    }

    @Test
    fun defendingHalvesTheBlowAndGivesBackSomeMana() {
        val w = world()
        var b = Journey.newBattle(w, 0, listOf(Foe.BOAR))
        val hero = 0
        b = b.copy(fighters = b.fighters.mapIndexed { i, f -> if (i == hero) f.copy(mp = 0) else f }, queue = listOf(hero) + b.queue.filter { it != hero })
        val after = Journey.act(b, Action(Action.Kind.DEFEND))
        assertTrue(after.fighters[hero].defending)
        assertEquals(Journey.DEFEND_MANA, after.fighters[hero].mp)
        // The same blow, defended or not.
        val boar = after.fighters.indexOfFirst { it.foe == Foe.BOAR }
        val onDefended = Journey.act(after.copy(queue = listOf(boar)), Action(Action.Kind.ATTACK, target = hero))
        val onOpen = Journey.act(after.copy(queue = listOf(boar), fighters = after.fighters.mapIndexed { i, f -> if (i == hero) f.copy(defending = false) else f }), Action(Action.Kind.ATTACK, target = hero))
        val d1 = onDefended.events.first { it.kind == EventKind.DAMAGE }.amount
        val d2 = onOpen.events.first { it.kind == EventKind.DAMAGE }.amount
        assertTrue("$d1 vs $d2", d1 < d2)
    }

    @Test
    fun bentoProtectsTheGroupFromBlows() {
        val w = world(HeroClass.MAGE)
        var b = Journey.newBattle(w, 0, listOf(Foe.BOAR))
        val bento = b.fighters.indexOfFirst { it.id == "BENTO" }
        b = Journey.act(b.copy(queue = listOf(bento) + b.queue.filter { it != bento }), Action(Action.Kind.SPELL, Spell.PROTECT))
        assertTrue(b.fighters[bento].protecting)
        val boar = b.fighters.indexOfFirst { it.foe == Foe.BOAR }
        val hit = Journey.act(b.copy(queue = listOf(boar)), Action(Action.Kind.ATTACK, target = 0))
        assertEquals(bento, hit.events.first { it.kind == EventKind.DAMAGE }.target)
        assertEquals(b.fighters[0].hp, hit.fighters[0].hp)
    }

    @Test
    fun aPotionHealsHalfAndIsUsedUp() {
        val w = world()
        var b = Journey.newBattle(w, 0, listOf(Foe.SLIME))
        b = b.copy(fighters = b.fighters.mapIndexed { i, f -> if (i == 0) f.copy(hp = 5) else f }, queue = listOf(0) + b.queue.filter { it != 0 })
        val after = Journey.act(b, Action(Action.Kind.ITEM, target = 0, item = Item.POTION))
        assertEquals(5 + (b.fighters[0].maxHp + 1) / 2, after.fighters[0].hp)
        assertEquals(b.potions - 1, after.potions)
        // No potions left: not allowed.
        assertFalse(Journey.valid(b.copy(potions = 0), Action(Action.Kind.ITEM, target = 0, item = Item.POTION)))
    }

    @Test
    fun theSameSeedGivesTheSameBattle() {
        val w = world(HeroClass.ARCHER)
        val a = play(Journey.newBattle(w, 0, listOf(Foe.SLIME, Foe.SLIME)))
        val b = play(Journey.newBattle(w, 0, listOf(Foe.SLIME, Foe.SLIME)))
        assertEquals(a, b)
    }

    @Test
    fun winningGivesExperienceGoldAndClearsTheSpot() {
        var w = Journey.visit(world(), 0)
        assertNotNull(w.battle)
        w = w.copy(battle = play(w.battle!!))
        assertEquals(Outcome.WON, w.battle!!.outcome)
        val before = w.gold
        w = Journey.finish(w)
        assertNull(w.battle)
        assertTrue(0 in w.cleared)
        assertEquals(before + 2 * Foe.SLIME.gold, w.gold)
        // Two slimes give exactly the experience of level 1: the hero reaches level 2 and gets a choice.
        assertEquals(Journey.xpFor(1), 2 * Foe.SLIME.xp)
        assertEquals(2, w.hero!!.level)
        assertEquals(1, w.levelUps)
        assertTrue(Journey.canVisit(w, 1))
    }

    @Test
    fun losingWakesTheGroupRestedAtTheInnWithNothingLost() {
        var w = world().copy(gold = 50, potions = 2)
        w = Journey.visit(w, 0)
        val lost = w.battle!!.copy(fighters = w.battle.fighters.map { if (it.ally) it.copy(hp = 0) else it }, outcome = Outcome.LOST)
        w = Journey.finish(w.copy(battle = lost))
        assertNull(w.battle)
        assertEquals(50, w.gold)
        assertEquals(2, w.potions)
        assertEquals(Journey.maxStats(w, "hero").hp, Journey.hp(w, "hero"))
        assertFalse(0 in w.cleared)
    }

    @Test
    fun chestsAndFriendsGiveTheirGiftsOnce() {
        var w = world().copy(cleared = setOf(0))
        w = Journey.visit(w, 1)
        assertEquals(3 + Regions.FOREST[1].potions, w.potions)
        assertEquals(Regions.FOREST[1].gold, w.gold)
        assertFalse(Journey.canVisit(w, 1))
        // A battle won can be fought again, for practice.
        assertTrue(Journey.canVisit(w, 0))
    }

    @Test
    fun levelUpsWaitForAChoiceAndAddWhatWasChosen() {
        var w = Journey.gainXp(world(HeroClass.MAGE), Journey.xpFor(1))
        assertEquals(2, w.hero!!.level)
        assertEquals(1, w.levelUps)
        val (a, b) = Journey.choices(w)
        // Level 2 offers the mage's next spell.
        assertEquals(Spell.BLAZE, a.spell)
        w = Journey.choose(w, a)
        assertTrue(Spell.BLAZE in w.hero!!.spells)
        assertEquals(0, w.levelUps)
        // A choice that was not offered does nothing.
        assertEquals(w, Journey.choose(w, b))
    }

    @Test
    fun theBestMoveHealsSomeoneInDangerAndUsesKnownWeakSpots() {
        val w = world(HeroClass.HEALER)
        var b = Journey.newBattle(w, 0, listOf(Foe.WOLF))
        b = b.copy(queue = listOf(0) + b.queue.filter { it != 0 })
        val hurt = b.copy(fighters = b.fighters.map { if (it.id == "BENTO") it.copy(hp = 3) else it })
        val heal = Journey.bestAction(hurt, emptySet())
        assertEquals(Spell.MEND, heal.spell)
        assertEquals(hurt.fighters.indexOfFirst { it.id == "BENTO" }, heal.target)
        // The wolf fears light, and the group knows it.
        val strike = Journey.bestAction(b, setOf(Foe.WOLF))
        assertEquals(Spell.RADIANCE, strike.spell)
    }

    @Test
    fun theWholeForestCanBePlayedOnEasyFollowingTheBestMove() {
        var w = world(HeroClass.KNIGHT)
        for (spot in Regions.FOREST.indices) {
            var tries = 0
            while (spot !in w.cleared && tries++ < 20) {
                w = Journey.rest(Journey.visit(w, spot))
                val b = w.battle ?: continue
                w = w.copy(battle = play(b, w.known))
                w = Journey.finish(w).let { it.copy(known = it.known + Foe.entries) }
                while (w.levelUps > 0) w = Journey.choose(w, Journey.choices(w).first)
            }
            assertTrue("spot $spot", spot in w.cleared)
        }
        assertTrue(Journey.chapterDone(w))
        // Lia joined after her rescue.
        assertTrue(Friend.LIA in w.party)
        assertTrue(Regions.FOREST.last().kind == SpotKind.BOSS)
    }

    @Test
    fun theWorldSavesAndLoads() {
        val w = Journey.visit(world(HeroClass.ARCHER), 0)
        val text = AppJson.encodeToString(JourneyWorld.serializer(), w)
        assertEquals(w, AppJson.decodeFromString(JourneyWorld.serializer(), text))
        assertTrue(Difficulty.EASY == w.difficulty)
    }

    // ---------------------------------------------------------------------------------------
    // Chapter 2 onwards: regions, friends, the shop and the tavern, lasting states and combos.
    // ---------------------------------------------------------------------------------------

    /** A battle where the fighter [actor] plays first, against [foes]. */
    private fun battleWith(w: JourneyWorld, foes: List<Foe>, actor: String = "hero"): Battle {
        val b = Journey.newBattle(w, 0, foes)
        val i = b.fighters.indexOfFirst { it.id == actor }
        return b.copy(queue = listOf(i) + b.queue.filter { it != i })
    }

    @Test
    fun aRegionOpensOnlyAfterTheBossBeforeIt() {
        val w = world()
        assertFalse(Journey.regionOpen(w, Region.RIVER))
        assertFalse(Journey.canVisit(w, Regions.id(Region.RIVER, 0)))
        assertEquals(w, Journey.showRegion(w, Region.RIVER))
        val done = w.copy(cleared = Region.FOREST.spots.indices.map { Regions.id(Region.FOREST, it) }.toSet())
        assertTrue(Journey.regionOpen(done, Region.RIVER))
        assertTrue(Journey.canVisit(done, Regions.id(Region.RIVER, 0)))
        assertEquals(Region.RIVER, Journey.showRegion(done, Region.RIVER).region)
        assertFalse(Journey.regionOpen(done, Region.HILLS))
    }

    @Test
    fun aChestScrollTeachesTheHeroASpell() {
        val river = Regions.id(Region.RIVER, 1)
        var w = world(HeroClass.KNIGHT).copy(cleared = Region.FOREST.spots.indices.map { Regions.id(Region.FOREST, it) }.toSet() + Regions.id(Region.RIVER, 0))
        w = Journey.visit(w, river)
        assertTrue(Spell.THORNS in w.hero!!.spells)
        assertTrue(river in w.cleared)
    }

    @Test
    fun poisonTakesLifeEachTurnButNeverAFriendsLastBit() {
        val w = world(HeroClass.ARCHER).copy(hero = world(HeroClass.ARCHER).hero!!.copy(spells = listOf(Spell.THORNS)))
        var b = battleWith(w, listOf(Foe.CRAB))
        val crab = b.fighters.indexOfFirst { it.foe == Foe.CRAB }
        b = Journey.act(b, Action(Action.Kind.SPELL, Spell.THORNS, crab))
        assertTrue(b.fighters[crab].has(Status.POISON))
        val before = b.fighters[crab].hp
        // Play on until the crab's turn has started: poison bit it.
        var turns = 0
        while (b.events.none { it.kind == EventKind.POISON } && turns++ < 10) b = if (b.fighters[b.current].ally) Journey.act(b, Action(Action.Kind.DEFEND)) else Journey.enemyTurn(b)
        assertTrue(b.fighters[crab].hp < before)
        // A poisoned friend keeps at least one point of life.
        val hero = b.fighters.indexOfFirst { it.id == "hero" }
        val weak = b.copy(fighters = b.fighters.mapIndexed { i, f -> if (i == hero) f.copy(hp = 1, effects = mapOf(Status.POISON to 3)) else f })
        var c = weak
        turns = 0
        while (c.fighters[hero].hp > 0 && c.events.none { it.kind == EventKind.POISON && it.target == hero } && turns++ < 10) c = if (c.fighters[c.current].ally) Journey.act(c, Action(Action.Kind.DEFEND)) else c.copy(queue = c.queue.drop(1).ifEmpty { listOf(hero) })
        assertTrue(c.fighters[hero].hp >= 1)
    }

    @Test
    fun aSleeperSkipsItsTurnUntilItIsHit() {
        val tito = Journey.start("Ana", HeroClass.MAGE).copy(party = listOf(Friend.TITO))
        var b = battleWith(tito, listOf(Foe.GHOST), actor = "TITO")
        val ghost = b.fighters.indexOfFirst { it.foe == Foe.GHOST }
        b = Journey.act(b, Action(Action.Kind.SPELL, Spell.SLEEP, ghost))
        assertTrue(b.fighters[ghost].has(Status.SLEEP))
        // Let everyone play a round: the ghost never attacks while asleep.
        repeat(4) { if (b.outcome == null) b = if (b.fighters[b.current].ally) Journey.act(b, Action(Action.Kind.DEFEND)) else Journey.enemyTurn(b) }
        assertTrue(b.events.none { it.kind == EventKind.DAMAGE && it.actor == ghost } || !b.fighters[ghost].has(Status.SLEEP))
        // A blow wakes it.
        val i = b.fighters.indexOfFirst { it.id == "hero" }
        val asleep = b.copy(fighters = b.fighters.mapIndexed { k, f -> if (k == ghost) f.copy(effects = mapOf(Status.SLEEP to 2)) else f }, queue = listOf(i))
        val hit = Journey.act(asleep, Action(Action.Kind.SPELL, Spell.SPARK, ghost))
        assertFalse(hit.fighters[ghost].has(Status.SLEEP))
        assertTrue(hit.events.any { it.kind == EventKind.WAKE })
    }

    @Test
    fun wetThenIceFreezesAndOilThenFireBurnsHard() {
        val mage = world(HeroClass.MAGE)
        var b = battleWith(mage, listOf(Foe.IMP, Foe.IMP))
        val imp = b.fighters.indexOfFirst { it.foe == Foe.IMP }
        val plain = Journey.act(b, Action(Action.Kind.SPELL, Spell.FROST, imp)).events.first { it.kind == EventKind.DAMAGE }.amount
        val wet = b.copy(fighters = b.fighters.mapIndexed { i, f -> if (i == imp) f.copy(effects = mapOf(Status.WET to 2)) else f })
        val frozen = Journey.act(wet, Action(Action.Kind.SPELL, Spell.FROST, imp))
        assertTrue(frozen.events.any { it.kind == EventKind.FROZEN })
        assertTrue(frozen.events.first { it.kind == EventKind.DAMAGE }.amount > plain)
        // Frozen: it sleeps, and loses its turn (at once, if it plays next).
        assertTrue(frozen.fighters[imp].has(Status.SLEEP) || frozen.events.any { it.kind == EventKind.ASLEEP && it.target == imp })
        // Fire on oil: twice the damage.
        b = battleWith(mage, listOf(Foe.SLIME))
        val slime = b.fighters.indexOfFirst { it.foe == Foe.SLIME }
        val dry = Journey.act(b, Action(Action.Kind.SPELL, Spell.SPARK, slime)).events.first { it.kind == EventKind.DAMAGE }.amount
        val oiled = b.copy(fighters = b.fighters.mapIndexed { i, f -> if (i == slime) f.copy(effects = mapOf(Status.OIL to 3)) else f })
        val burnt = Journey.act(oiled, Action(Action.Kind.SPELL, Spell.SPARK, slime))
        assertTrue(burnt.events.any { it.kind == EventKind.BURN })
        assertTrue(burnt.events.first { it.kind == EventKind.DAMAGE }.amount >= dry * 2 - 2)
    }

    @Test
    fun zecaStealsAndTheLootCountsAtTheEnd() {
        val w = Journey.start("Ana", HeroClass.KNIGHT).copy(party = listOf(Friend.ZECA))
        var stole = false
        for (seed in 1L..20L) {
            val b = battleWith(w.copy(seed = seed), listOf(Foe.GNOME), actor = "ZECA")
            val gnome = b.fighters.indexOfFirst { it.foe == Foe.GNOME }
            val after = Journey.act(b, Action(Action.Kind.SPELL, Spell.STEAL, gnome))
            assertTrue(after.events.any { it.kind == EventKind.STOLE || it.kind == EventKind.MISSED })
            if (after.loot > 0 || after.potions > b.potions || after.ethers > b.ethers) stole = true
        }
        assertTrue(stole)
    }

    @Test
    fun aFriendOnTheBenchCanSwapInAndStaysInTheGroup() {
        val w = Journey.start("Ana", HeroClass.KNIGHT).copy(party = listOf(Friend.BENTO, Friend.LIA, Friend.IARA), reserve = listOf(Friend.ZECA))
        var b = battleWith(w, listOf(Foe.SLIME))
        assertEquals(listOf(Friend.ZECA), Journey.swappable(b))
        val lia = b.fighters.indexOfFirst { it.id == "LIA" }
        b = Journey.act(b, Action(Action.Kind.SWAP, target = lia, friend = Friend.ZECA))
        assertEquals("ZECA", b.fighters[lia].id)
        assertEquals(listOf(Friend.LIA), Journey.swappable(b))
        // The hero can never be swapped out.
        assertFalse(Journey.valid(b, Action(Action.Kind.SWAP, target = 0, friend = Friend.LIA)))
        val won = w.copy(battle = b.copy(outcome = Outcome.WON, fighters = b.fighters.map { if (it.ally) it else it.copy(hp = 0) }))
        val after = Journey.finish(won)
        assertEquals(listOf(Friend.BENTO, Friend.ZECA, Friend.IARA), after.party)
        assertEquals(listOf(Friend.LIA), after.reserve)
    }

    @Test
    fun theTavernKeepsAtMostThreeTravelling() {
        var w = Journey.start("Ana", HeroClass.KNIGHT).copy(party = listOf(Friend.BENTO, Friend.LIA, Friend.IARA), reserve = listOf(Friend.ZECA))
        assertEquals(w, Journey.setTravelling(w, Friend.ZECA, true))
        w = Journey.setTravelling(w, Friend.LIA, false)
        w = Journey.setTravelling(w, Friend.ZECA, true)
        assertEquals(listOf(Friend.BENTO, Friend.IARA, Friend.ZECA), w.party)
        assertEquals(listOf(Friend.LIA), w.reserve)
    }

    @Test
    fun theShopSellsGearThatChangesTheHerosNumbers() {
        var w = world().copy(gold = 100)
        val atk = Journey.maxStats(w, "hero").atk
        assertEquals(w, Journey.buy(w, Gear.STEEL_SWORD)) // too dear
        w = Journey.buy(w, Gear.IRON_SWORD)
        assertEquals(100 - Gear.IRON_SWORD.price, w.gold)
        assertEquals(atk + Gear.IRON_SWORD.atk, Journey.maxStats(w, "hero").atk)
        w = Journey.buy(w, io.github.fershibli.megagames.games.journey.Item.POTION)
        assertEquals(4, w.potions)
        // Wearing another weapon replaces the first; both stay owned.
        w = w.copy(gold = 500)
        w = Journey.buy(w, Gear.STEEL_SWORD)
        assertEquals(setOf(Gear.STEEL_SWORD), w.worn)
        w = Journey.wear(w, Gear.IRON_SWORD)
        assertEquals(setOf(Gear.IRON_SWORD), w.worn)
        assertEquals(setOf(Gear.IRON_SWORD, Gear.STEEL_SWORD), w.owned)
    }

    @Test
    fun aRescueBringsTheRegionsFriendAndAFullGroupSendsThemToTheTavern() {
        val forest = Region.FOREST.spots.indices.map { Regions.id(Region.FOREST, it) }.toSet()
        val rescue = Regions.id(Region.RIVER, 4)
        var w = world().copy(party = listOf(Friend.BENTO, Friend.LIA, Friend.ZECA), cleared = forest + (0..3).map { Regions.id(Region.RIVER, it) })
        w = Journey.visit(w, rescue)
        val b = w.battle!!
        w = Journey.finish(w.copy(battle = b.copy(outcome = Outcome.WON, fighters = b.fighters.map { if (it.ally) it else it.copy(hp = 0) })))
        assertTrue(Friend.IARA in w.reserve)
    }

    /** How many battles a whole journey took (more battles: more of them lost). */
    private fun battles(result: String) = Regex("battles=(\\d+)").find(result)!!.groupValues[1].toInt()

    @Test
    fun theWholeJourneyCanBePlayedFollowingTheBestMove() {
        // Easy and Medium: every class gets to the end, practising a little when needed. The
        // classic mode, spending points and talents like a person might, is at least as winnable.
        for (d in listOf(Difficulty.EASY, Difficulty.MEDIUM)) for (c in HeroClass.entries) {
            val result = wholeJourney(c, d)
            assertFalse("$d $c: $result", result.startsWith("STUCK"))
            val classic = wholeJourney(c, d, JourneyMode.CLASSIC)
            assertFalse("$d $c classic: $classic", classic.startsWith("STUCK"))
            assertTrue("$d $c classic: $classic, simple: $result", battles(classic) <= battles(result))
        }
        // Hard asks for more practice, but a knight still makes it, in both modes; in the classic
        // one even spreading the points over all five numbers without a plan.
        val hard = wholeJourney(HeroClass.KNIGHT, Difficulty.HARD)
        assertFalse(hard, hard.startsWith("STUCK"))
        for (smart in listOf(true, false)) {
            val classic = wholeJourney(HeroClass.KNIGHT, Difficulty.HARD, JourneyMode.CLASSIC, smart)
            assertFalse(classic, classic.startsWith("STUCK"))
            assertTrue("classic: $classic, simple: $hard", battles(classic) <= battles(hard))
        }
    }

    private fun wholeJourney(cls: HeroClass, d: Difficulty, mode: JourneyMode = JourneyMode.SIMPLE, smart: Boolean = true): String {
        var w = world(cls).copy(difficulty = d, mode = mode)
        var battles = 0
        var lost = 0
        for (region in Region.entries) {
            for (i in region.spots.indices) {
                val id = Regions.id(region, i)
                var tries = 0
                while (id !in w.cleared && tries++ < 40) {
                    // Rest and shop between fights, like a person would.
                    w = Journey.rest(w)
                    for (g in Gear.entries) if (w.gold >= g.price + 60) w = Journey.buy(w, g)
                    while (w.gold >= 80 && w.potions < 6 && !Journey.bagFull(w)) w = Journey.buy(w, io.github.fershibli.megagames.games.journey.Item.POTION)
                    w = Journey.visit(w, id)
                    val b = w.battle
                    if (b != null) {
                        battles++
                        w = w.copy(battle = play(b, w.known))
                        if (w.battle!!.outcome == Outcome.LOST) lost++
                        w = Journey.finish(w).let { it.copy(known = it.known + Foe.entries) }
                        // Not strong enough yet: practise on the battle before.
                        if (id !in w.cleared && i > 0) {
                            val practice = (0 until i).map { Regions.id(region, it) }.lastOrNull { Regions.spot(it).kind == SpotKind.BATTLE }
                            if (practice != null) {
                                w = Journey.visit(Journey.rest(w), practice)
                                w.battle?.let { pb ->
                                    val played = play(pb, w.known)
                                    if (played.outcome == Outcome.LOST) lost++
                                    w = Journey.finish(w.copy(battle = played))
                                }
                            }
                        }
                    }
                    if (mode == JourneyMode.CLASSIC) w = growClassic(w, smart) else while (w.levelUps > 0) w = Journey.choose(w, Journey.choices(w).first)
                }
                if (id !in w.cleared) return "STUCK $region $i battles=$battles lost=$lost level=${w.hero!!.level}"
            }
            assertTrue(Journey.chapterDone(w, region))
        }
        // Every friend was met on the way.
        assertEquals(Friend.entries.toSet(), Journey.friends(w).toSet())
        return "battles=$battles lost=$lost level=${w.hero!!.level}"
    }

    @Test
    fun theStoryIsToldInOrderAndEachSceneOnce() {
        var w = world()
        assertEquals(Story.PROLOGUE, Story.next(w))
        w = Story.told(w, Story.PROLOGUE)
        assertEquals("arrive_forest", Story.next(w)!!.id)
        w = Story.told(w, Story.next(w)!!)
        assertNull(Story.next(w))
        // A closed region says nothing; once open, its guide speaks on the first visit.
        assertNull(Story.next(w.copy(region = Region.RIVER)))
        val forest = Region.FOREST.spots.indices.map { Regions.id(Region.FOREST, it) }.toSet()
        w = w.copy(cleared = forest)
        assertEquals(1, Story.lights(w))
        assertEquals("arrive_river", Story.next(Journey.showRegion(w, Region.RIVER))!!.id)
        // Nothing is told over a battle.
        assertNull(Story.next(w.copy(seen = emptySet(), battle = Journey.newBattle(w, Regions.id(Region.FOREST, 0), listOf(Foe.SLIME)))))
        // With the five lights back, the end comes before anything else.
        val all = Region.entries.flatMap { r -> r.spots.indices.map { Regions.id(r, it) } }.toSet()
        val done = w.copy(cleared = all, region = Region.CASTLE)
        assertEquals(5, Story.lights(done))
        assertEquals(Story.EPILOGUE, Story.next(done))
        assertEquals("arrive_castle", Story.next(Story.told(done, Story.EPILOGUE))!!.id)
        // The scenes told are kept with the world.
        val back = AppJson.decodeFromString(JourneyWorld.serializer(), AppJson.encodeToString(JourneyWorld.serializer(), Story.told(done, Story.EPILOGUE)))
        assertTrue("epilogue" in back.seen)
        assertEquals(Story.ALL.size, Story.ALL.map { it.id }.toSet().size)
    }

    @Test
    fun theLessonStartsOnTheMagesTurnAgainstSlimesThatFearFire() {
        val b = journeyLesson.battle!!
        assertEquals("hero", b.fighters[b.current].id)
        assertEquals(HeroClass.MAGE, journeyLesson.hero!!.heroClass)
        assertTrue(Spell.SPARK in b.fighters[b.current].spells)
        assertEquals("foe0", b.fighters.first { !it.ally }.id)
        assertTrue(School.FIRE in b.fighters.first { !it.ally }.foe!!.weak)
        // Bento plays right after the mage, so the lesson can show "Best move" on his turn.
        val next = Journey.act(b, Action(Action.Kind.SPELL, Spell.SPARK, b.fighters.indexOfFirst { it.id == "foe0" }))
        assertEquals(Friend.BENTO.name.lowercase(), next.fighters[next.current].id.lowercase())
        assertNull(Story.next(journeyLesson))
    }

    // ---------------------------------------------------------------------------------------
    // The character sheet and the shop difference (item 35).
    // ---------------------------------------------------------------------------------------

    @Test
    fun theSheetShowsEachNumberAndThePartThatComesFromTheGear() {
        val gear = setOf(Gear.STEEL_SWORD, Gear.CHAIN_MAIL, Gear.MOON_CHARM)
        val w = Journey.start("Rosa", HeroClass.KNIGHT).copy(owned = gear, worn = gear)
        // Knight at level 1: life 60, mana 8, attack 12, defense 9, speed 5; the gear adds 6 attack, 5 defense and 10 mana.
        assertEquals(
            listOf(SheetNumber(Stat.HP, 60, 0), SheetNumber(Stat.MP, 18, 10), SheetNumber(Stat.ATK, 18, 6), SheetNumber(Stat.DEF, 14, 5), SheetNumber(Stat.SPD, 5, 0)),
            Journey.sheet(w, "hero"),
        )
        // The totals are the numbers the battle uses.
        val total = Journey.maxStats(w, "hero")
        assertEquals(listOf(total.hp, total.mp, total.atk, total.def, total.spd), Journey.sheet(w, "hero").map { it.total })
        assertEquals(Gear.STEEL_SWORD, Journey.wornIn(w, Slot.WEAPON))
        assertNull(Journey.wornIn(w.copy(worn = emptySet()), Slot.CHARM))
    }

    @Test
    fun friendsWearNoGearAndFollowTheHerosLevel() {
        val gear = setOf(Gear.ROYAL_SWORD)
        var w = Journey.start("Rosa", HeroClass.MAGE).copy(owned = gear, worn = gear, reserve = listOf(Friend.TITO))
        w = Journey.gainXp(w, 60).copy(levelUps = 0)
        assertEquals(3, w.hero!!.level)
        // Bento travels, Tito waits at the tavern: both have a sheet, with nothing from the gear.
        for (f in listOf(Friend.BENTO, Friend.TITO)) {
            val numbers = Journey.sheet(w, f.name)
            val expected = Journey.companionStats(f, 3)
            assertEquals(listOf(expected.hp, expected.mp, expected.atk, expected.def, expected.spd), numbers.map { it.total })
            assertTrue(numbers.all { it.fromGear == 0 })
            assertEquals(f.spells, Journey.spellsOf(w, f.name))
        }
        assertEquals(w.hero!!.spells, Journey.spellsOf(w, "hero"))
    }

    @Test
    fun theShopTellsHowTheNumbersChangeAgainstWhatIsWorn() {
        val worn = setOf(Gear.IRON_SWORD, Gear.CHAIN_MAIL)
        val w = Journey.start("Rosa", HeroClass.KNIGHT).copy(owned = worn, worn = worn)
        // Attack 12 + 3 with the iron sword; the steel sword gives 6.
        assertEquals(listOf(StatChange(Stat.ATK, 15, 18)), Journey.gearChange(w, Gear.STEEL_SWORD))
        assertTrue(Journey.gearChange(w, Gear.STEEL_SWORD).single().better)
        // Leather is weaker than the chain mail worn now: defense goes down.
        val leather = Journey.gearChange(w, Gear.LEATHER).single()
        assertEquals(StatChange(Stat.DEF, 14, 11), leather)
        assertFalse(leather.better)
        // Nothing worn in the charm slot yet: the moon charm only adds.
        assertEquals(listOf(StatChange(Stat.MP, 8, 18)), Journey.gearChange(w, Gear.MOON_CHARM))
        // The piece already worn changes nothing.
        assertTrue(Journey.gearChange(w, Gear.IRON_SWORD).isEmpty())
        // After buying, the sheet shows what the shop promised.
        val bought = Journey.buy(w.copy(gold = 500), Gear.STEEL_SWORD)
        assertEquals(18, Journey.sheet(bought, "hero").first { it.stat == Stat.ATK }.total)
    }

    // ---------------------------------------------------------------------------------------
    // The classic mode (item 36).
    // ---------------------------------------------------------------------------------------

    /** Spends the free points and learns the free talents like a person might: a few numbers by class, the branches in turn. */
    private fun growClassic(w0: JourneyWorld, smart: Boolean = true): JourneyWorld {
        var w = w0
        val h = w.hero!!
        val order = if (!smart) Stat.entries else when (h.heroClass) {
            HeroClass.KNIGHT -> listOf(Stat.ATK, Stat.HP, Stat.DEF)
            HeroClass.ARCHER -> listOf(Stat.ATK, Stat.SPD, Stat.HP)
            HeroClass.MAGE -> listOf(Stat.ATK, Stat.MP, Stat.HP)
            HeroClass.HEALER -> listOf(Stat.HP, Stat.MP, Stat.ATK)
        }
        var p = Points()
        var k = h.points.total
        repeat(Journey.freePoints(h)) { p = p.plus(order[k++ % order.size]) }
        if (p.total > 0) w = Journey.spend(w, p)
        while (Journey.freeTalents(w.hero!!) > 0) {
            val next = Journey.nextTalents(w.hero!!)
            w = Journey.learn(w, if (smart) next[w.hero!!.talents.size % next.size] else next.first())
        }
        return Journey.grew(w)
    }

    private fun classic(cls: HeroClass = HeroClass.KNIGHT) = Journey.start("Ana", cls, mode = JourneyMode.CLASSIC)

    /** [w] with the hero at [level] (the waiting level ups of the simple mode left as they come). */
    private fun atLevel(w: JourneyWorld, level: Int): JourneyWorld = Journey.gainXp(w, (1 until level).sumOf { Journey.xpFor(it) })

    @Test
    fun theDerivedNumbersComeFromTheNumbersTheGearAndTheTalents() {
        val gear = setOf(Gear.STEEL_SWORD, Gear.PLATE, Gear.STAR_CHARM)
        val w = classic().copy(owned = gear, worn = gear)
        // The knight at level 1: attack 12 + 6, mana 8 + 20, speed 5.
        val d = Journey.derived(w, "hero")
        assertEquals(5 + 5 / 2, d.critChance)
        assertEquals(150 + 5 * (18 / 10), d.critDamage)
        assertEquals(18 + 28 / 10, d.magic)
        // The plate gives Fire and Ice, the star charm Arcana and Fire.
        assertEquals(mapOf(School.FIRE to 25, School.ICE to 15, School.ARCANE to 25), d.resist)
        // Talents add on top; a resistance never passes the most it can reach.
        val t = w.copy(hero = w.hero!!.copy(talents = listOf(Talent.KNIGHT_GUARD_1, Talent.KNIGHT_GUARD_2, Talent.KNIGHT_GUARD_3, Talent.KNIGHT_BLADE_1, Talent.KNIGHT_BLADE_2)))
        val dt = Journey.derived(t, "hero")
        assertEquals(d.critChance + 5, dt.critChance)
        assertEquals(d.critDamage + 25, dt.critDamage)
        assertEquals(mapOf(School.FIRE to 40, School.ICE to 30, School.ARCANE to 40, School.NATURE to 15), dt.resist)
        val many = t.copy(worn = gear + Gear.STAR_CHARM).let { x -> x.copy(hero = x.hero!!.copy(talents = x.hero!!.talents)) }
        assertTrue(Journey.derived(many, "hero").resist.values.all { it <= Journey.MAX_RESIST })
        // In battle: the hero brings them in the classic mode; friends and the simple mode bring nothing.
        val b = Journey.newBattle(t, 0, listOf(Foe.SLIME))
        val hero = b.fighters.first { it.id == "hero" }
        assertEquals(dt.critChance, hero.edge!!.crit)
        assertEquals(dt.resist, hero.edge!!.resist)
        assertNull(b.fighters.first { it.id == "BENTO" }.edge)
        assertEquals(Journey.bagSize(t), b.bag)
        val simple = Journey.newBattle(Journey.setMode(t, JourneyMode.SIMPLE), 0, listOf(Foe.SLIME))
        assertTrue(simple.fighters.all { it.edge == null })
        assertEquals(0, simple.bag)
    }

    @Test
    fun criticalBlowsMagicPowerAndResistancesActInClassicBattles() {
        val w = classic(HeroClass.MAGE).copy(owned = setOf(Gear.LEATHER), worn = setOf(Gear.LEATHER))
        val b = battleWith(w, listOf(Foe.SLIME, Foe.SLIME))
        val sure = b.copy(fighters = b.fighters.map { if (it.id == "hero") it.copy(edge = it.edge!!.copy(crit = 100)) else it })
        val foe = b.fighters.indexOfFirst { !it.ally }
        // A critical blow says so and hits harder than the same blow without it.
        val plain = Journey.act(b.copy(fighters = b.fighters.map { if (it.id == "hero") it.copy(edge = it.edge!!.copy(crit = 0)) else it }), Action(Action.Kind.ATTACK, target = foe))
        val crit = Journey.act(sure, Action(Action.Kind.ATTACK, target = foe))
        val hitPlain = plain.events.first { it.kind == EventKind.DAMAGE }
        val hitCrit = crit.events.first { it.kind == EventKind.DAMAGE }
        assertFalse(hitPlain.crit)
        assertTrue(hitCrit.crit)
        assertTrue(hitCrit.amount > hitPlain.amount)
        // Spells hit with the magic power: the mage's spark is stronger than in the simple mode.
        val spark = Action(Action.Kind.SPELL, Spell.SPARK, foe)
        val noCrit = b.copy(fighters = b.fighters.map { if (it.id == "hero") it.copy(edge = it.edge!!.copy(crit = 0)) else it })
        val classicSpark = Journey.act(noCrit, spark).events.first { it.kind == EventKind.DAMAGE }.amount
        val simpleSpark = Journey.act(battleWith(Journey.setMode(w, JourneyMode.SIMPLE), listOf(Foe.SLIME, Foe.SLIME)), spark).events.first { it.kind == EventKind.DAMAGE }.amount
        assertTrue("$classicSpark > $simpleSpark", classicSpark > simpleSpark)
        // Slimes hit with Nature; the leather vest softens it, and the log says so.
        var e = b.copy(queue = listOf(foe) + b.queue.filter { it != foe })
        e = e.copy(fighters = e.fighters.map { if (it.ally && it.id != "hero") it.copy(hp = 999, maxHp = 999) else it })
        var softened = false
        repeat(12) { k ->
            val turn = Journey.act(e.copy(rng = k.toLong()), Action(Action.Kind.ATTACK, target = e.fighters.indexOfFirst { it.id == "hero" }))
            val hit = turn.events.first { it.kind == EventKind.DAMAGE }
            if (hit.softened == School.NATURE) softened = true
        }
        assertTrue(softened)
        assertEquals(School.NATURE, Foe.SLIME.blow)
    }

    @Test
    fun pointsComeWithEachLevelAndOnlyCountInClassic() {
        var w = atLevel(classic(), 3)
        val h = w.hero!!
        assertEquals(3, h.level)
        assertEquals(2 * Journey.POINTS_PER_LEVEL, Journey.freePoints(h))
        w = Journey.spend(w, Points(hp = 1, atk = 3))
        assertEquals(0, Journey.freePoints(w.hero!!))
        // Knight at level 3: attack 12 + 2 x 2 + 3; life 60 + 2 x 8 + 4.
        assertEquals(19, Journey.maxStats(w, "hero").atk)
        assertEquals(80, Journey.maxStats(w, "hero").hp)
        assertEquals(3, Journey.sheet(w, "hero").first { it.stat == Stat.ATK }.fromPoints)
        // More than is free, or a negative point: nothing.
        assertEquals(w, Journey.spend(w, Points(atk = 1)))
        val fresh = atLevel(classic(), 3)
        assertEquals(fresh, Journey.spend(fresh, Points(atk = 3, def = -1)))
        // In the simple mode the points wait: the numbers are the simple ones, nothing can be spent.
        val simple = Journey.setMode(w, JourneyMode.SIMPLE)
        assertEquals(16, Journey.maxStats(simple, "hero").atk)
        assertTrue(Journey.sheet(simple, "hero").all { it.fromPoints == 0 })
        assertEquals(Journey.setMode(fresh, JourneyMode.SIMPLE), Journey.spend(Journey.setMode(fresh, JourneyMode.SIMPLE), Points(atk = 1)))
    }

    @Test
    fun talentsGrowAlongABranchOneStepAfterTheOther() {
        var w = atLevel(classic(), 4)
        assertEquals(2, Journey.freeTalents(w.hero!!))
        assertEquals(listOf(Talent.KNIGHT_GUARD_1, Talent.KNIGHT_BLADE_1, Talent.KNIGHT_BANNER_1), Journey.nextTalents(w.hero!!))
        // Step 2 before step 1, or another class's talent: nothing.
        assertEquals(w, Journey.learn(w, Talent.KNIGHT_GUARD_2))
        assertEquals(w, Journey.learn(w, Talent.MAGE_POWER_1))
        w = Journey.learn(Journey.learn(w, Talent.KNIGHT_GUARD_1), Talent.KNIGHT_GUARD_2)
        assertEquals(listOf(Talent.KNIGHT_GUARD_1, Talent.KNIGHT_GUARD_2), w.hero!!.talents)
        assertEquals(0, Journey.freeTalents(w.hero!!))
        assertEquals(w, Journey.learn(w, Talent.KNIGHT_BLADE_1))
        // Life +10 %: 60 + 3 x 8 = 84, then 92. The shield is up when a battle starts.
        assertEquals(92, Journey.maxStats(w, "hero").hp)
        val b = Journey.newBattle(w, 0, listOf(Foe.SLIME))
        assertTrue(b.fighters.first { it.id == "hero" }.has(Status.SHIELD))
        // Neither counts in the simple mode.
        val simple = Journey.setMode(w, JourneyMode.SIMPLE)
        assertEquals(84, Journey.maxStats(simple, "hero").hp)
        assertTrue(Journey.newBattle(simple, 0, listOf(Foe.SLIME)).fighters.first { it.id == "hero" }.effects.isEmpty())
        // With the whole tree learned there is nothing left to choose.
        val all = atLevel(classic(), 20).let { x -> x.copy(hero = x.hero!!.copy(talents = Branch.of(HeroClass.KNIGHT).flatMap { it.steps })) }
        assertEquals(0, Journey.freeTalents(all.hero!!))
        assertTrue(Journey.nextTalents(all.hero!!).isEmpty())
    }

    @Test
    fun inClassicTheClassSpellsComeWithTheLevels() {
        val w = atLevel(classic(HeroClass.MAGE), 4)
        // Level 4: the first two spells of the mage's list, without choosing.
        assertEquals(HeroClass.MAGE.start + HeroClass.MAGE.later.take(2), Journey.spellsOf(w, "hero"))
        assertEquals(Journey.spellsOf(w, "hero"), Journey.newBattle(w, 0, listOf(Foe.SLIME)).fighters.first { it.id == "hero" }.spells)
        // In the simple mode they are chosen at the level ups, as before.
        assertEquals(HeroClass.MAGE.start, Journey.spellsOf(Journey.setMode(w, JourneyMode.SIMPLE), "hero"))
    }

    @Test
    fun theBagHoldsTenThingsAndWhatDoesNotFitIsSold() {
        var w = classic().copy(gold = 500, potions = 8, ethers = 1)
        assertEquals(Journey.BAG_SIZE, Journey.bagSize(w))
        w = Journey.buy(w, Item.POTION)
        assertEquals(10, Journey.bagUsed(w))
        assertTrue(Journey.bagFull(w))
        // Full: the shop sells nothing more.
        assertEquals(w, Journey.buy(w, Item.POTION))
        assertEquals(w, Journey.buy(w, Item.ETHER))
        // A chest with the bag full: its two potions are sold for half their price.
        val chest = Regions.FOREST[1]
        val opened = Journey.visit(w.copy(cleared = setOf(0)), 1)
        assertEquals(10, Journey.bagUsed(opened))
        assertEquals(w.gold + chest.gold + chest.potions * Item.POTION.price / 2, opened.gold)
        assertEquals(chest.potions * Item.POTION.price / 2, Journey.soldFor(w, chest.potions, 0))
        // With room for one thing: a potion goes in (potions first), the other potion and the ether are sold.
        val roomy = Journey.stow(w.copy(potions = 8), 2, 1)
        assertEquals(9, roomy.potions)
        assertEquals(1, roomy.ethers)
        assertEquals(w.gold + Item.POTION.price / 2 + Item.ETHER.price / 2, roomy.gold)
        // The simple mode has no limit; back in the classic one, nothing is taken away.
        val simple = Journey.buy(Journey.setMode(w, JourneyMode.SIMPLE), Item.POTION)
        assertEquals(11, Journey.bagUsed(simple))
        val back = Journey.setMode(simple, JourneyMode.CLASSIC)
        assertEquals(11, Journey.bagUsed(back))
        assertEquals(back, Journey.buy(back, Item.POTION))
        // The banner's last step makes room for four more.
        val big = back.copy(hero = back.hero!!.copy(talents = Branch.KNIGHT_BANNER.steps))
        assertEquals(Journey.BAG_SIZE + 4, Journey.bagSize(big))
    }

    @Test
    fun withTheBagFullZecaPicksUpGoldInsteadOfPotions() {
        val w = classic().copy(party = listOf(Friend.ZECA), potions = 9, ethers = 1)
        val b0 = battleWith(w, listOf(Foe.SLIME), Friend.ZECA.name)
        val foe = b0.fighters.indexOfFirst { !it.ally }
        val big = b0.copy(fighters = b0.fighters.map { if (it.ally) it else it.copy(hp = 999, maxHp = 999) })
        val stolen = (0L until 60L).map { Journey.act(big.copy(rng = it), Action(Action.Kind.SPELL, Spell.STEAL, foe)) }
        assertTrue(stolen.all { it.potions == 9 && it.ethers == 1 })
        assertTrue(stolen.flatMap { it.events }.none { it.kind == EventKind.STOLE && it.item != null })
        assertTrue(stolen.any { it.loot > 0 })
    }

    @Test
    fun switchingModesBackAndForthIsSafeAndPredictable() {
        // A simple hero at level 5 with extras chosen, who later spends points and a talent in classic.
        var w = atLevel(world(), 5)
        while (w.levelUps > 0) w = Journey.choose(w, Journey.choices(w).first)
        val simpleStats = Journey.maxStats(w, "hero")
        val simpleSpells = Journey.spellsOf(w, "hero")
        w = Journey.setMode(w, JourneyMode.CLASSIC)
        assertTrue(Journey.needsGrowing(w))
        w = Journey.learn(Journey.spend(w, Points(atk = 4, hp = 4)), Talent.KNIGHT_BLADE_1)
        w = Journey.grew(w)
        assertFalse(Journey.needsGrowing(w))
        val classicStats = Journey.maxStats(w, "hero")
        // Back and forth: each mode finds its own numbers exactly as it left them, the hero is the same.
        var x = w
        repeat(3) {
            x = Journey.setMode(x, JourneyMode.SIMPLE)
            assertEquals(simpleStats, Journey.maxStats(x, "hero"))
            assertEquals(simpleSpells, Journey.spellsOf(x, "hero"))
            assertEquals(0, x.levelUps)
            x = Journey.setMode(x, JourneyMode.CLASSIC)
            assertEquals(classicStats, Journey.maxStats(x, "hero"))
        }
        assertEquals(w, x)
        // Levels gained in classic give the simple extras too: they wait for the simple mode.
        val later = Journey.gainXp(w, Journey.xpFor(5))
        assertEquals(1, later.levelUps)
        assertTrue(Journey.needsGrowing(later))
        assertEquals(1, Journey.setMode(later, JourneyMode.SIMPLE).levelUps)
        assertFalse(Journey.needsGrowing(Journey.setMode(later, JourneyMode.SIMPLE)))
        // Life above the simple maximum is brought down to it, never lost below.
        val tired = w.copy(hp = mapOf("hero" to classicStats.hp))
        assertEquals(simpleStats.hp, Journey.hp(Journey.setMode(tired, JourneyMode.SIMPLE), "hero"))
        // Not in the middle of a battle.
        val fighting = Journey.visit(w, 0)
        assertEquals(fighting, Journey.setMode(fighting, JourneyMode.SIMPLE))
    }

    @Test
    fun anOldSaveOpensInTheSimpleModeWithEverythingKept() {
        var old = atLevel(world(HeroClass.ARCHER), 4).copy(gold = 77, potions = 14, cleared = setOf(0, 1, 2))
        while (old.levelUps > 1) old = Journey.choose(old, Journey.choices(old).first)
        // The save as it was written before the modes: no mode, no growth card, no points or talents.
        val json = AppJson.parseToJsonElement(AppJson.encodeToString(JourneyWorld.serializer(), old)).jsonObject
        val hero = json.getValue("hero").jsonObject
        val stripped = JsonObject(json - "mode" - "grown" + ("hero" to JsonObject(hero - "points" - "talents")))
        assertFalse("mode" in stripped || "points" in stripped.getValue("hero").jsonObject)
        val back = AppJson.decodeFromString(JourneyWorld.serializer(), stripped.toString())
        assertEquals(JourneyMode.SIMPLE, back.mode)
        assertEquals(old, back)
        assertEquals(Journey.maxStats(old, "hero"), Journey.maxStats(back, "hero"))
        // Fourteen potions stay fourteen, even if the bag of the classic mode holds ten.
        assertEquals(14, Journey.setMode(back, JourneyMode.CLASSIC).potions)
        // A battle saved before the modes opens too, with nothing of the classic mode in it.
        val fighting = Journey.visit(back, 0)
        val battleJson = AppJson.parseToJsonElement(AppJson.encodeToString(JourneyWorld.serializer(), fighting)).jsonObject
        val oldBattle = battleJson.getValue("battle").jsonObject.let { b ->
            JsonObject(b - "bag" + ("fighters" to kotlinx.serialization.json.JsonArray(b.getValue("fighters").jsonArray.map { JsonObject(it.jsonObject - "edge") })))
        }
        val reopened = AppJson.decodeFromString(JourneyWorld.serializer(), JsonObject(battleJson + ("battle" to oldBattle)).toString())
        assertEquals(fighting, reopened)
    }

    @Test
    fun theGrowthCardShowsOnceALevelOnlyInClassic() {
        val w = atLevel(classic(), 2)
        assertTrue(Journey.needsGrowing(w))
        assertFalse(Journey.needsGrowing(Journey.setMode(w, JourneyMode.SIMPLE)))
        // Closed without spending: the points stay, the card waits for the next level.
        val closed = Journey.grew(w)
        assertFalse(Journey.needsGrowing(closed))
        assertEquals(2, Journey.freePoints(closed.hero!!))
        assertTrue(Journey.needsGrowing(Journey.gainXp(closed, Journey.xpFor(2))))
        // A level 1 hero has nothing to spend.
        assertFalse(Journey.needsGrowing(classic()))
    }

    @Test
    fun aChangeLineNeverWrapsALoneNumberOrTriangle() {
        val nb = '\u00A0'
        assertEquals("Attack: 29${nb}→${nb}30${nb}▲", io.github.fershibli.megagames.games.journey.glueChange("Attack: 29 → 30 ▲"))
        assertEquals("Défense : 14${nb}→${nb}11${nb}▼", io.github.fershibli.megagames.games.journey.glueChange("Défense : 14 → 11 ▼"))
        // Arabic writes the arrow the other way.
        assertEquals("الهجوم: 29${nb}←${nb}30${nb}▲", io.github.fershibli.megagames.games.journey.glueChange("الهجوم: 29 ← 30 ▲"))
    }

    // ---------------------------------------------------------------------------------------
    // The advanced mode: the forest as a map to walk (item 37).
    // ---------------------------------------------------------------------------------------

    private fun advanced(cls: HeroClass = HeroClass.KNIGHT) = Journey.start("Helena", cls, mode = JourneyMode.ADVANCED)

    /** [w] with the hero standing at [c], facing up. */
    private fun standing(w: JourneyWorld, c: Cell) = w.copy(walk = WalkMap.place(w).copy(x = c.x, y = c.y, facing = Dir.UP))

    /** Walks [w] along a tapped way to [to], one square at a time, as the screen does. */
    private fun walkTo(w: JourneyWorld, to: Cell): JourneyWorld = WalkMap.path(w, to).fold(w) { acc, c -> WalkMap.moveTo(acc, c) }

    @Test
    fun theMapIsWellFormedAndEverythingStandsOnTheGround() {
        assertTrue(WalkMap.ROWS.all { it.length == WalkMap.WIDTH })
        assertEquals(Regions.FOREST.size, WalkMap.SPOTS.size)
        val all = WalkMap.SPOTS.flatMap { listOfNotNull(it.at, it.from, it.flag, it.captive) } +
            WalkMap.CHESTS.map { it.at } + Villager.entries.map { it.at } + listOf(WalkMap.ENTRANCE, WalkMap.EXIT)
        for (c in all) assertTrue("$c", WalkMap.ground(c))
        // No two things share a square, and each place is met from the square next to it.
        assertEquals(all.size, all.toSet().size)
        for (s in WalkMap.SPOTS) assertEquals(1, s.at.steps(s.from))
        // Every place, chest and person can be reached once the forest is done.
        val done = advanced().copy(cleared = Regions.FOREST.indices.toSet())
        for (t in WalkMap.things(done)) {
            val w = standing(done, WalkMap.ENTRANCE)
            assertTrue("$t", WalkMap.beside(walkTo(w, t.cell), t))
        }
    }

    @Test
    fun theHeroWalksOnTheGroundAndTreesAndThingsStopThem() {
        var w = advanced()
        assertEquals(WalkMap.ENTRANCE, WalkMap.place(w).cell)
        // Up the path: one square.
        w = WalkMap.step(w, Dir.UP).first
        assertEquals(Cell(2, 17), WalkMap.place(w).cell)
        // A tree to the left: the hero only turns.
        val (turned, met) = WalkMap.step(w, Dir.LEFT)
        assertEquals(Cell(2, 17), WalkMap.place(turned).cell)
        assertEquals(Dir.LEFT, WalkMap.place(turned).facing)
        assertNull(met)
        // Down from the entrance stands the sign to the village: it is met, not walked over.
        val (atSign, sign) = WalkMap.step(advanced(), Dir.DOWN)
        assertEquals(WalkMap.ENTRANCE, WalkMap.place(atSign).cell)
        assertEquals(Thing.Exit(WalkMap.EXIT), sign)
    }

    @Test
    fun walkingIntoEnemiesOnlyAsksAndTheBattleStartsWhenChosen() {
        // The slimes stand across the path: bumping into them is meeting them, never a battle.
        var w = standing(advanced(), WalkMap.SPOTS[0].from)
        val (after, met) = WalkMap.step(w, Dir.UP)
        assertEquals(Thing.Foes(0, WalkMap.SPOTS[0].at), met)
        assertNull(after.battle)
        assertEquals(WalkMap.SPOTS[0].from, WalkMap.place(after).cell)
        // Choosing to fight is the same visit as on the map of places.
        w = Journey.visit(after, WalkMap.id(0))
        assertNotNull(w.battle)
        w = Journey.finish(w.copy(battle = play(w.battle!!)))
        assertTrue(WalkMap.id(0) in w.cleared)
        // Beaten enemies stay gone: the path is open, the hero stays where they were and a flag
        // beside the path offers practice.
        assertNull(WalkMap.things(w).firstOrNull { it is Thing.Foes && it.spot == 0 })
        assertEquals(WalkMap.SPOTS[0].from, WalkMap.place(w).cell)
        assertTrue(Thing.Practice(0, WalkMap.SPOTS[0].flag!!) in WalkMap.things(w))
        assertEquals(WalkMap.SPOTS[0].at, WalkMap.place(WalkMap.step(w, Dir.UP).first).cell)
    }

    @Test
    fun aTapWalksAroundTreesAndStopsNextToWhatWasTapped() {
        val w = advanced().copy(cleared = setOf(0, 1))
        val start = standing(w, WalkMap.SPOTS[1].from)
        // The herb gatherer: the way goes around the trees and ends next to her.
        val herbalist = Thing.Person(Villager.HERBALIST)
        val way = WalkMap.path(start, Villager.HERBALIST.at)
        assertTrue(way.isNotEmpty())
        var prev = WalkMap.place(start).cell
        for (c in way) {
            assertEquals(1, prev.steps(c))
            assertTrue("$c", WalkMap.free(start, c))
            prev = c
        }
        assertTrue(WalkMap.beside(walkTo(start, Villager.HERBALIST.at), herbalist))
        // An open square is reached exactly.
        assertEquals(Cell(9, 13), WalkMap.place(walkTo(start, Cell(9, 13))).cell)
        // Before the slimes are beaten, the way up is closed: the walk goes as near as it can.
        val closed = advanced()
        val near = WalkMap.place(walkTo(closed, WalkMap.SPOTS[3].at)).cell
        assertTrue(near.y >= WalkMap.SPOTS[0].from.y)
        // Tapping where the hero stands goes nowhere.
        assertTrue(WalkMap.path(closed, WalkMap.ENTRANCE).isEmpty())
    }

    @Test
    fun aPlaceWhoseTurnHasNotComeCannotBeVisited() {
        // A chest place met before the slimes are beaten (only reachable with a test shortcut).
        val w = standing(advanced(), WalkMap.SPOTS[1].from)
        assertFalse(Journey.canVisit(w, WalkMap.id(1)))
        assertFalse(Journey.canVisit(w, WalkMap.id(2)))
    }

    @Test
    fun aMapChestGivesItsGiftsOnceAndIsSaved() {
        val chest = WalkMap.CHESTS.first()
        var w = advanced()
        val potions = w.potions
        w = WalkMap.openChest(w, chest)
        assertEquals(potions + chest.potions, w.potions)
        assertEquals(chest.gold, w.gold)
        assertTrue(WalkMap.opened(w, chest))
        assertEquals(w, WalkMap.openChest(w, chest))
        val back = AppJson.decodeFromString(JourneyWorld.serializer(), AppJson.encodeToString(JourneyWorld.serializer(), w))
        assertTrue(WalkMap.opened(back, chest))
    }

    @Test
    fun villagersSayWhatFitsTheForestsProgressAndGiveTheirGiftOnce() {
        var w = advanced()
        val (_, before) = WalkMap.talk(w, Villager.WOODCUTTER)
        assertEquals(2, before.lines.size)
        val (_, after) = WalkMap.talk(w.copy(cleared = setOf(0)), Villager.WOODCUTTER)
        assertEquals(1, after.lines.size)
        assertTrue(after.lines.first() !in before.lines)
        // The herb gatherer's potion comes on the first talk only.
        val potions = w.potions
        val (w1, first) = WalkMap.talk(w, Villager.HERBALIST)
        assertEquals(1, first.potions)
        assertEquals(potions + 1, w1.potions)
        val (w2, second) = WalkMap.talk(w1, Villager.HERBALIST)
        assertEquals(0, second.potions)
        assertEquals(w1.potions, w2.potions)
        assertTrue(first.lines != second.lines)
        // The fisher talks about Lia until she is rescued.
        w = w.copy(cleared = (0..3).toSet())
        val (_, worried) = WalkMap.talk(w, Villager.FISHER)
        val (_, glad) = WalkMap.talk(w.copy(cleared = (0..4).toSet()), Villager.FISHER)
        assertTrue(worried.lines != glad.lines)
    }

    @Test
    fun thePlaceOnTheMapIsKeptAndAnOldSaveOpensWhereItMakesSense() {
        // Saved and loaded: the same square and facing.
        val walked = WalkMap.step(WalkMap.step(advanced(), Dir.UP).first, Dir.UP).first
        val back = AppJson.decodeFromString(JourneyWorld.serializer(), AppJson.encodeToString(JourneyWorld.serializer(), walked))
        assertEquals(WalkMap.place(walked), WalkMap.place(back))
        // A save from before the map (no "walk" at all) loads, and opens by the next place to do.
        val json = AppJson.parseToJsonElement(AppJson.encodeToString(JourneyWorld.serializer(), world().copy(cleared = setOf(0, 1, 2))))
        val old = JsonObject(json.jsonObject.filterKeys { it != "walk" })
        val loaded = AppJson.decodeFromJsonElement(JourneyWorld.serializer(), old)
        assertNull(loaded.walk)
        assertEquals(WalkMap.SPOTS[3].from, WalkMap.place(loaded.copy(mode = JourneyMode.ADVANCED)).cell)
        // Nothing done yet: the forest's entrance; everything done: in front of the den.
        assertEquals(WalkMap.ENTRANCE, WalkMap.place(world()).cell)
        assertEquals(WalkMap.SPOTS.last().from, WalkMap.place(world().copy(cleared = Regions.FOREST.indices.toSet())).cell)
        // Switching to classic and back loses nothing: the place, the chests and the talks stay.
        val opened = WalkMap.openChest(walked, WalkMap.CHESTS.first())
        val round = Journey.setMode(Journey.setMode(opened, JourneyMode.CLASSIC), JourneyMode.ADVANCED)
        assertEquals(WalkMap.place(opened), WalkMap.place(round))
        assertEquals(opened.potions, round.potions)
        // A saved square that is no longer free (a test shortcut) falls back to a sensible one.
        val stuck = advanced().copy(walk = Walk(WalkMap.SPOTS[0].at.x, WalkMap.SPOTS[0].at.y))
        assertEquals(WalkMap.ENTRANCE, WalkMap.place(stuck).cell)
    }

    @Test
    fun theWholeForestCanBeWalkedAndWonOnTheMap() {
        var w = advanced()
        for (s in WalkMap.SPOTS) {
            var tries = 0
            while (WalkMap.id(s.spot) !in w.cleared && tries++ < 20) {
                // Walk up to the place (the path is open only once the places before are done).
                w = walkTo(w, s.at)
                val t = WalkMap.thingAt(w, s.at)!!
                assertTrue("spot ${s.spot} from ${WalkMap.place(w).cell}", WalkMap.beside(w, t))
                w = Journey.visit(Journey.rest(w), WalkMap.id(s.spot))
                val b = w.battle ?: continue
                w = w.copy(battle = play(b, w.known))
                val won = w.battle!!.outcome == Outcome.WON
                w = Journey.finish(w).let { it.copy(known = it.known + Foe.entries) }
                w = growClassic(w)
                if (!won) {
                    // Practise on the flag of the battle before, as a person might.
                    val flag = WalkMap.things(w).filterIsInstance<Thing.Practice>().lastOrNull() ?: continue
                    w = walkTo(w, flag.cell)
                    assertTrue(WalkMap.beside(w, flag))
                    w = Journey.visit(Journey.rest(w), WalkMap.id(flag.spot))
                    w = Journey.finish(w.copy(battle = play(w.battle!!, w.known)))
                    w = growClassic(w)
                }
            }
            assertTrue("spot ${s.spot}", WalkMap.id(s.spot) in w.cleared)
        }
        assertTrue(Journey.chapterDone(w))
        assertTrue(Friend.LIA in w.party)
        // Nothing is left blocking the path: only the flags, the landmarks, the chests and the people.
        assertTrue(WalkMap.things(w).none { it is Thing.Foes || it is Thing.Captive })
    }

    @Test
    fun theNextPlaceIsAlwaysAmongWhatIsNearEvenWhenFarAway() {
        // Just after Lia's rescue the thicket is 7 squares away, beyond the "Where am I?" radius,
        // but it is the way on: it comes last in the list (and so in the screen reader's actions).
        val w = standing(advanced().copy(cleared = (0..4).toSet()), WalkMap.SPOTS[4].from)
        val thicket = Thing.Foes(5, WalkMap.SPOTS[5].at)
        assertTrue(WalkMap.place(w).cell.steps(thicket.cell) > 6)
        val near = WalkMap.nearby(w, 6)
        assertEquals(thicket, near.last())
        assertEquals(thicket, WalkMap.next(w))
        // Once it is near, it is not listed twice; with the forest done, nothing is added.
        val close = standing(w, WalkMap.SPOTS[5].from)
        assertEquals(1, WalkMap.nearby(close, 6).count { it == thicket })
        val done = advanced().copy(cleared = Regions.FOREST.indices.toSet())
        assertNull(WalkMap.next(done))
        assertTrue(WalkMap.nearby(standing(done, WalkMap.ENTRANCE), 6).all { it.cell.steps(WalkMap.ENTRANCE) <= 6 })
        // A place met out of turn names the one whose turn it is.
        assertEquals(1, WalkMap.toDo(advanced().copy(cleared = setOf(0)))!!.spot)
    }

    @Test
    fun theClassicRulesCountInTheAdvancedMode() {
        val w = Journey.gainXp(advanced(), Journey.xpFor(1))
        assertTrue(JourneyMode.ADVANCED.classic && JourneyMode.ADVANCED.walks)
        assertFalse(JourneyMode.CLASSIC.walks)
        // The bag has its spaces, points can be spent and the growth card shows, as in Classic.
        assertEquals(Journey.bagSize(w.copy(mode = JourneyMode.CLASSIC)), Journey.bagSize(w))
        assertTrue(Journey.bagSize(w) < Int.MAX_VALUE)
        assertTrue(Journey.needsGrowing(w))
        val spent = Journey.spend(w, Points(atk = 1))
        assertEquals(1, spent.hero!!.points.atk)
        assertEquals(Journey.maxStats(spent.copy(mode = JourneyMode.CLASSIC), "hero"), Journey.maxStats(spent, "hero"))
        assertEquals(Journey.derived(spent.copy(mode = JourneyMode.CLASSIC), "hero"), Journey.derived(spent, "hero"))
        // A battle in Advanced carries the bag and the hero's edge, exactly as in Classic.
        val b = Journey.visit(spent, WalkMap.id(0)).battle!!
        val c = Journey.visit(spent.copy(mode = JourneyMode.CLASSIC), WalkMap.id(0)).battle!!
        assertEquals(c.bag, b.bag)
        assertEquals(c.fighters.first { it.id == "hero" }.edge, b.fighters.first { it.id == "hero" }.edge)
    }
}
