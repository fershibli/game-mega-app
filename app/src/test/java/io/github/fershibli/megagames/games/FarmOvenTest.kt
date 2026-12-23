package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.games.farm.Building
import io.github.fershibli.megagames.games.farm.FarmArea
import io.github.fershibli.megagames.games.farm.FarmMap
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgradeValues
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Item
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.MillJob
import io.github.fershibli.megagames.games.farm.MixResult
import io.github.fershibli.megagames.games.farm.Recipe
import io.github.fershibli.megagames.games.farm.UpgradeKind
import io.github.fershibli.megagames.games.farm.UpgradeTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The wood-fired oven next to the mill (backlog item 32): the baked recipes wait for it, and nothing found is ever lost. */
class FarmOvenTest {
    private val t0 = 1_800_000_000_000L
    private val min = 60_000L
    private val hour = 60 * min

    /** A farm with the mill (upgraded [millLevel] times), the secret recipes in [discovered] and [barn]; with the oven when [oven]. */
    private fun farm(
        barn: Map<String, Int> = emptyMap(),
        millLevel: Int = 4,
        oven: Boolean = false,
        discovered: List<String> = emptyList(),
        jobs: List<MillJob> = emptyList(),
        coins: Int = 500,
    ) = FarmWorld(
        coins = coins, stars = Building.NET.stars, barn = barn, mill = Mill(jobs), discovered = discovered,
        upgrades = FarmUpgrades(mill = millLevel, oven = if (oven) 1 else 0), version = FarmRules.SAVE_VERSION,
    )

    private val everything = mapOf("milk" to 9, "egg" to 9, "flour" to 9, "strawberry" to 9, "cornmeal" to 9)
    private val allSecrets = FarmRules.secretRecipes.map { it.key }

    @Test
    fun theBakedRecipesAreThePuddingTheCakesAndThePieAndTheCheeseIsNot() {
        assertEquals(listOf(Recipe.PUDDING, Recipe.CAKE, Recipe.STRAWBERRY_PIE, Recipe.PARTY_CAKE), Recipe.entries.filter { it.baked })
        assertFalse(Recipe.CHEESE.baked)
        // Only secret recipes are baked: the basic ones and the feed stay in the mill.
        assertTrue(Recipe.entries.filter { it.baked }.all { it in FarmRules.secretRecipes })
    }

    @Test
    fun theOvenIsOneMillUpgradeThatCostsCoinsOnly() {
        assertEquals(1, UpgradeTrack.OVEN.steps.size)
        assertEquals(Building.MILL, UpgradeTrack.OVEN.needs)
        assertEquals(FarmUpgradeValues.OVEN_PRICE.first, UpgradeTrack.OVEN.cost(0))
        // Without the mill it does not show up, and nothing can be bought.
        val bare = FarmWorld(coins = 90_000, stars = Building.NET.stars)
        assertFalse(FarmRules.isOpen(bare, UpgradeTrack.OVEN))
        assertEquals(bare, FarmRules.upgrade(bare, UpgradeTrack.OVEN, t0))
        assertFalse(FarmRules.hasOven(bare.copy(upgrades = FarmUpgrades(oven = 1))))
        // With the mill it shows up; short of coins nothing changes.
        val poor = farm(coins = 10)
        assertTrue(FarmRules.isOpen(poor, UpgradeTrack.OVEN))
        assertEquals(poor, FarmRules.upgrade(poor, UpgradeTrack.OVEN, t0))
        // Bought: the coins go, the stars stay, the oven stands, and there is nothing more to buy.
        val rich = farm(coins = 9_000)
        val built = FarmRules.upgrade(rich, UpgradeTrack.OVEN, t0)
        assertEquals(rich.coins - UpgradeTrack.OVEN.cost(0), built.coins)
        assertEquals(rich.stars, built.stars)
        assertTrue(FarmRules.hasOven(built))
        assertNull(FarmRules.nextStep(built, UpgradeTrack.OVEN))
        // What the upgrade list shows: no baked recipe before, all four after.
        val step = FarmRules.nextStep(rich, UpgradeTrack.OVEN)!!
        assertEquals(listOf(UpgradeKind.OVEN), step.changes)
        assertEquals(0, FarmRules.upgradeValue(rich, UpgradeKind.OVEN))
        assertEquals(4, FarmRules.upgradeValue(FarmRules.withStep(rich, step), UpgradeKind.OVEN))
    }

    @Test
    fun theBakedRecipesWaitForTheOvenAndTheCheeseDoesNot() {
        val noOven = farm(barn = everything, discovered = allSecrets)
        assertTrue(FarmRules.canGrind(noOven, Recipe.CHEESE))
        for (r in Recipe.entries.filter { it.baked }) {
            assertTrue(r.key, FarmRules.needsOven(noOven, r))
            assertFalse(r.key, FarmRules.canGrind(noOven, r))
            // Grinding it changes nothing and uses nothing.
            assertEquals(noOven, FarmRules.grind(noOven, r, t0))
            // It is still listed on the mill's card, found as it was.
            assertTrue(r.key, r in FarmRules.knownRecipes(noOven))
        }
        val withOven = noOven.copy(upgrades = noOven.upgrades.copy(oven = 1))
        for (r in Recipe.entries.filter { it.baked }) {
            assertFalse(r.key, FarmRules.needsOven(withOven, r))
            assertTrue(r.key, FarmRules.canGrind(withOven, r))
        }
        // The pudding goes into the mill's queue and comes out in the barn like any recipe.
        val baking = FarmRules.grind(withOven, Recipe.PUDDING, t0)
        assertEquals("pudding", baking.mill!!.jobs.single().recipe)
        assertEquals(8, baking.count(Item.MILK))
        assertEquals(1, FarmRules.collectMill(baking, t0 + Recipe.PUDDING.durationMs).count(Item.PUDDING))
    }

    @Test
    fun aBakedMixBeforeTheOvenIsFoundUsesNothingAndWaits() {
        val w = farm(barn = mapOf("milk" to 2, "egg" to 1), millLevel = 1, discovered = listOf("cheese"))
        val (found, result) = FarmRules.tryMix(w, setOf(Item.MILK, Item.EGG), t0)
        assertEquals(MixResult.NeedsOven(Recipe.PUDDING, true), result)
        // Found and remembered, and nothing left the barn or went into the queue.
        assertEquals(w.copy(discovered = listOf("cheese", "pudding")), found)
        // The same mix again only says it waits for the oven.
        assertEquals(found to MixResult.NeedsOven(Recipe.PUDDING, false), FarmRules.tryMix(found, setOf(Item.MILK, Item.EGG), t0))
        // Even with the queue full, finding it takes no place in it.
        val full = w.copy(mill = Mill(List(FarmRules.millQueue(w)) { MillJob("flour", t0 + it * hour) }))
        assertEquals(MixResult.NeedsOven(Recipe.PUDDING, true), FarmRules.tryMix(full, setOf(Item.MILK, Item.EGG), t0).second)
        // A wrong mix still makes nothing, and the cheese starts as before.
        assertEquals(MixResult.NoRecipe, FarmRules.tryMix(w, setOf(Item.EGG), t0).second)
        assertEquals(MixResult.Started(Recipe.CHEESE, false), FarmRules.tryMix(w, setOf(Item.MILK), t0).second)
        // With the oven, the same mix starts baking.
        val oven = found.copy(upgrades = found.upgrades.copy(oven = 1))
        val (baking, started) = FarmRules.tryMix(oven, setOf(Item.MILK, Item.EGG), t0)
        assertEquals(MixResult.Started(Recipe.PUDDING, false), started)
        assertEquals(1, FarmRules.millJobs(baking))
        assertEquals(1, baking.count(Item.MILK))
    }

    @Test
    fun theOrdersAskForWhatIsBakedOnlyOnceTheOvenStands() {
        val noOven = farm(discovered = allSecrets)
        assertEquals(listOf(Item.CHEESE), FarmRules.recipeProducts(noOven))
        val withOven = noOven.copy(upgrades = noOven.upgrades.copy(oven = 1))
        assertEquals(FarmRules.secretRecipes.map { it.output }, FarmRules.recipeProducts(withOven))
    }

    @Test
    fun theFireGlowsWhileSomethingBakesAndTheSailsTurnForWhatIsGround() {
        val pudding = listOf(MillJob("pudding", t0))
        val oven = farm(millLevel = 1, oven = true, jobs = pudding)
        assertTrue(FarmRules.ovenBaking(oven, t0 + min))
        assertFalse(FarmRules.millWorking(oven, t0 + min))
        assertFalse(FarmRules.ovenBaking(oven, t0 + Recipe.PUDDING.durationMs))
        // A farm without the oven that still has a pudding in its queue (from before the oven) turns its sails for it, as before.
        val old = farm(millLevel = 1, jobs = pudding)
        assertFalse(FarmRules.ovenBaking(old, t0 + min))
        assertTrue(FarmRules.millWorking(old, t0 + min))
        // Flour and a pudding at once: the sails turn and the fire glows.
        val both = farm(millLevel = 1, oven = true, jobs = pudding + MillJob("flour", t0))
        assertTrue(FarmRules.millWorking(both, t0 + min))
        assertTrue(FarmRules.ovenBaking(both, t0 + min))
    }

    @Test
    fun theTruckIgnoresTheOven() {
        var w = farm(coins = 9_000_000, millLevel = 0).copy(lake = io.github.fershibli.megagames.games.farm.Lake(net = t0))
        UpgradeTrack.entries.filter { it != UpgradeTrack.OVEN }.forEach { track ->
            while (FarmRules.nextStep(w, track) != null) w = FarmRules.upgrade(w, track, t0)
        }
        assertFalse(FarmRules.hasOven(w))
        assertEquals(FarmUpgradeValues.TIERS, FarmRules.farmTier(w))
        assertEquals(FarmUpgradeValues.TIERS, FarmRules.farmTier(FarmRules.upgrade(w, UpgradeTrack.OVEN, t0)))
    }

    @Test
    fun theOvenStandsOnOneFreeTileNextToTheMill() {
        assertEquals(FarmArea(-3, 0), FarmMap.OVEN.area)
        assertTrue(FarmMap.OVEN in FarmMap.things)
        assertTrue(FarmMap.isFree(FarmMap.OVEN.area, FarmMap.things - FarmMap.OVEN))
        assertEquals(emptyList<String>(), FarmMap.clashes())
        // Right of the mill on the screen, left of the house: the mill's tiles are behind it, on its left, and the house
        // stands beside it (issue #111: the house moved back behind the yard), neither in front of it nor behind it.
        assertTrue(FarmMap.MILL.area.isBehind(FarmMap.OVEN.area))
        assertFalse(FarmMap.OVEN.area.isBehind(FarmMap.HOUSE.area) || FarmMap.HOUSE.area.isBehind(FarmMap.OVEN.area))
        assertTrue(FarmMap.OVEN.area.col + FarmMap.OVEN.area.cols <= FarmMap.HOUSE.area.col)
    }

    // Old saves.

    /** A farm saved before the oven (save version 3): the pudding and the cake found, a pudding in the mill's queue. */
    private val v3Save = """
        {"coins":3600,"stars":200,"version":3,
         "barn":{"milk":2,"egg":2,"flour":1},
         "mill":{"jobs":[{"recipe":"pudding","start":1799999400000},{"recipe":"flour","start":1800000600000}]},
         "upgrades":{"mill":2},
         "discovered":["cheese","pudding","cake"]}
    """.trimIndent()

    @Test
    fun aSaveFromBeforeTheOvenKeepsItsRecipesAndThePuddingInItsQueue() {
        val old = AppJson.decodeFromString(FarmWorld.serializer(), v3Save)
        assertEquals(FarmUpgrades(mill = 2), old.upgrades)
        val w = FarmRules.migrate(old, t0)
        // Nothing changes: the recipes found stay found, the queue goes on.
        assertEquals(old, w)
        assertEquals(listOf("cheese", "pudding", "cake"), w.discovered)
        assertFalse(FarmRules.hasOven(w))
        assertTrue(Recipe.PUDDING in FarmRules.knownRecipes(w) && Recipe.CAKE in FarmRules.knownRecipes(w))
        // The pudding already in the queue comes out as it would have.
        assertEquals(1, FarmRules.collectMill(w, t0 + hour).count(Item.PUDDING))
        // A new pudding waits for the oven, and is made once the oven is bought.
        assertFalse(FarmRules.canGrind(FarmRules.collectMill(w, t0 + hour), Recipe.PUDDING))
        val oven = FarmRules.upgrade(FarmRules.collectMill(w, t0 + hour), UpgradeTrack.OVEN, t0 + hour)
        assertTrue(FarmRules.hasOven(oven))
        assertTrue(FarmRules.canGrind(oven, Recipe.PUDDING))
        // It round-trips through the save.
        assertEquals(oven, AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), oven)))
    }
}
