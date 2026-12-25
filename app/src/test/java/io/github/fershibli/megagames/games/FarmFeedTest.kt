package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.games.farm.Animal
import io.github.fershibli.megagames.games.farm.Crop
import io.github.fershibli.megagames.games.farm.FarmFood
import io.github.fershibli.megagames.games.farm.FarmProgress
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmSprites
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Item
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.MillJob
import io.github.fershibli.megagames.games.farm.MixResult
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.Plot
import io.github.fershibli.megagames.games.farm.Recipe
import io.github.fershibli.megagames.games.farm.RecipeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Feeding the animals, the feed and the secret recipes of the mill (backlog item 24). */
class FarmFeedTest {
    private val t0 = 1_800_000_000_000L
    private val min = 60_000L
    private val hour = 60 * min

    private fun farm(vararg pens: Pen, barn: Map<String, Int> = emptyMap(), mill: Mill? = null, millLevel: Int = 0, coins: Int = 500) =
        FarmWorld(coins = coins, stars = 400, pens = pens.toList(), barn = barn, mill = mill, upgrades = FarmUpgrades(mill = millLevel), version = FarmRules.SAVE_VERSION)

    private fun chicken(since: Long = t0, fedUntil: Long? = t0 + 4 * hour) = Pen("chicken", since, adopted = t0, fedUntil = fedUntil)

    // Feeding.

    @Test
    fun aNewAnimalArrivesFedWithOnePortionOfItsFood() {
        val w = FarmRules.buyAnimal(farm(), Animal.COW, t0)
        assertEquals(t0 + FarmFood.NEW_ANIMAL_FED_MINUTES * min, w.pens.single().fedUntil)
        assertFalse(FarmRules.isHungry(w.pens.single(), t0 + 3 * hour))
        assertTrue(FarmRules.isHungry(w.pens.single(), t0 + 4 * hour))
    }

    @Test
    fun aFedAnimalMakesItsProductAsBeforeAndAHungryOneOnlyWaits() {
        var w = farm(chicken())
        // Fed, it lays an egg every 10 minutes, up to three waiting, as before.
        assertEquals(1, FarmRules.waiting(w.pens[0], t0 + 10 * min))
        assertEquals(3, FarmRules.waiting(w.pens[0], t0 + 60 * min))
        w = FarmRules.collect(w, 0, t0 + 60 * min)
        assertEquals(3, w.count(Item.EGG))
        // At four hours its meal runs out: what it had made waits for it, and then nothing more.
        w = FarmRules.collect(w, 0, t0 + 6 * hour)
        assertEquals(6, w.count(Item.EGG))
        assertTrue(FarmRules.isHungry(w.pens[0], t0 + 6 * hour))
        assertEquals(0, FarmRules.waiting(w.pens[0], t0 + 30 * hour))
        assertEquals(w, FarmRules.collect(w, 0, t0 + 30 * hour))
        // Its hearts never go down while it waits, and it is still there.
        val fond = w.pens[0].copy(pats = 25)
        assertTrue(FarmRules.affection(fond, t0 + 30 * hour) >= FarmRules.affection(fond, t0 + 5 * hour))
        // Fed again, it lays as before.
        w = FarmRules.feed(w.copy(barn = mapOf("lettuce" to 1)), 0, t0 + 30 * hour)
        assertEquals(0, w.count(Item.LETTUCE))
        assertEquals(1, FarmRules.waiting(w.pens[0], t0 + 30 * hour + 10 * min))
    }

    @Test
    fun theProductInTheMakingWaitsWhileTheAnimalIsHungryAndGoesOnWhenItEats() {
        var w = farm(chicken(fedUntil = t0 + 15 * min), barn = mapOf("lettuce" to 3))
        assertEquals(1, FarmRules.waiting(w.pens[0], t0 + 15 * min))
        assertEquals(0.5f, FarmRules.penProgress(w.pens[0], t0 + 15 * min), 0.001f)
        // An hour later nothing moved: one egg and half of the next.
        assertEquals(1, FarmRules.waiting(w.pens[0], t0 + 75 * min))
        assertEquals(0.5f, FarmRules.penProgress(w.pens[0], t0 + 75 * min), 0.001f)
        w = FarmRules.feed(w, 0, t0 + 75 * min)
        assertEquals(1, FarmRules.waiting(w.pens[0], t0 + 75 * min))
        assertEquals(2, FarmRules.waiting(w.pens[0], t0 + 80 * min))
        assertEquals(t0 + 75 * min + FarmFood.FOOD_MINUTES * min, w.pens[0].fedUntil)
    }

    @Test
    fun aFullAnimalThatGetsHungryKeepsItsThreeProducts() {
        var w = farm(chicken(fedUntil = t0 + hour), barn = mapOf("lettuce" to 1))
        w = FarmRules.feed(w, 0, t0 + 5 * hour)
        assertEquals(3, FarmRules.waiting(w.pens[0], t0 + 5 * hour))
        w = FarmRules.collect(w, 0, t0 + 5 * hour)
        assertEquals(3, w.count(Item.EGG))
        assertEquals(1, FarmRules.waiting(w.pens[0], t0 + 5 * hour + 10 * min))
    }

    @Test
    fun anAnimalEatsItsFeedFirstWhichLastsLonger() {
        val hungry = chicken(fedUntil = t0)
        var w = farm(hungry, barn = mapOf("lettuce" to 2, "chickenfeed" to 1))
        assertEquals(Item.CHICKEN_FEED, FarmRules.mealFor(w, w.pens[0]))
        w = FarmRules.feed(w, 0, t0 + hour)
        assertEquals(0, w.count(Item.CHICKEN_FEED))
        assertEquals(2, w.count(Item.LETTUCE))
        assertEquals(t0 + hour + FarmFood.FEED_MINUTES * min, w.pens[0].fedUntil)
        // Without feed it eats its own food, which lasts less.
        val plain = FarmRules.feed(farm(hungry, barn = mapOf("lettuce" to 2)), 0, t0 + hour)
        assertEquals(1, plain.count(Item.LETTUCE))
        assertEquals(t0 + hour + FarmFood.FOOD_MINUTES * min, plain.pens[0].fedUntil)
        assertTrue(FarmFood.FEED_MINUTES > FarmFood.FOOD_MINUTES)
    }

    @Test
    fun withoutFoodNothingChangesAndAFedAnimalDoesNotEat() {
        val hungry = farm(chicken(fedUntil = t0), barn = mapOf("corn" to 3))
        assertFalse(FarmRules.canFeed(hungry, 0, t0 + hour))
        assertEquals(hungry, FarmRules.feed(hungry, 0, t0 + hour))
        // Its bubble asks for its own food.
        assertEquals(Item.LETTUCE, FarmRules.wants(hungry, hungry.pens[0]))
        val fed = farm(chicken(), barn = mapOf("lettuce" to 3))
        assertFalse(FarmRules.canFeed(fed, 0, t0 + hour))
        assertEquals(fed, FarmRules.feed(fed, 0, t0 + hour))
        assertEquals(fed, FarmRules.feed(fed, 5, t0 + hour))
    }

    @Test
    fun eachAnimalEatsItsOwnFoodAndItOpensBeforeTheAnimal() {
        assertEquals(Animal.entries.size, Animal.entries.map { it.food }.toSet().size)
        assertEquals(Animal.entries.size, Animal.entries.map { it.feed }.toSet().size)
        Animal.entries.forEach { a ->
            val crop = Crop.entries.single { it.item == a.food }
            assertTrue("${a.key} eats ${crop.key}", crop.stars <= a.stars && !crop.needsMill)
            // Its feed is made by a feed recipe.
            assertEquals(RecipeKind.FEED, Recipe.entries.single { it.output == a.feed }.kind)
        }
        assertEquals(Item.LETTUCE, Animal.CHICKEN.food)
        assertEquals(Item.CORN, Animal.COW.food)
        assertEquals(Item.CARROT, Animal.SHEEP.food)
        // The star table of backlog item 22 stays as it was.
        assertEquals(listOf(0, 3, 6, 10, 19, 34, 56, 86, 126, 178, 244, 330), listOf(
            FarmProgress.LETTUCE_STARS, FarmProgress.CARROT_STARS, FarmProgress.CHICKEN_STARS, FarmProgress.CORN_STARS, FarmProgress.COW_STARS,
            FarmProgress.TOMATO_STARS, FarmProgress.SHEEP_STARS, FarmProgress.STRAWBERRY_STARS, FarmProgress.MILL_STARS, FarmProgress.PUMPKIN_STARS,
            FarmProgress.LAKE_STARS, FarmProgress.NET_STARS,
        ))
    }

    @Test
    fun collectAllFeedsTheHungryAnimalsWithWhatItJustHarvested() {
        val w = farm(chicken(fedUntil = t0), Pen("cow", t0, adopted = t0, fedUntil = t0)).copy(plots = listOf(Plot("lettuce", t0 - 10 * min)))
        assertEquals(1 + 1, FarmRules.readyCount(w, t0 + min))
        val (after, brought) = FarmRules.gatherAll(w, t0 + min)
        // The lettuce came in (and says so); the hen ate one, the cow has no corn and waits.
        assertEquals(mapOf(Item.LETTUCE to FarmRules.YIELD), brought)
        assertEquals(FarmRules.YIELD - 1, after.count(Item.LETTUCE))
        assertFalse(FarmRules.isHungry(after.pens[0], t0 + min))
        assertTrue(FarmRules.isHungry(after.pens[1], t0 + min))
        assertEquals(1, FarmRules.hungryCount(after, t0 + min))
        assertEquals(FarmRules.gatherAllCost(w), w.coins - after.coins)
        // A hungry animal with food in the barn is enough for the button.
        val onlyFeed = farm(chicken(fedUntil = t0), barn = mapOf("lettuce" to 1))
        assertEquals(1, FarmRules.readyCount(onlyFeed, t0 + min))
        assertTrue(FarmRules.canGatherAll(onlyFeed, t0 + min))
        // Two hungry hens and one lettuce: only one can eat.
        assertEquals(1, FarmRules.feedableCount(farm(chicken(fedUntil = t0), chicken(fedUntil = t0), barn = mapOf("lettuce" to 1)), t0 + min))
    }

    @Test
    fun hungryAnimalsAloneDoNotKeepAFarmFromBeingRescued() {
        val stuck = farm(chicken(fedUntil = t0), coins = 0)
        assertEquals(Crop.LETTUCE.seedCost, FarmRules.rescue(stuck, t0 + hour).coins)
        // While it is fed (or has eggs waiting), it is not stuck.
        assertEquals(stuck, FarmRules.rescue(stuck, t0 - hour))
    }

    // Recipes.

    @Test
    fun everyRecipeHasItsOwnMixAndTheFeedNeedsAMillUpgrade() {
        assertEquals(Recipe.entries.size, Recipe.entries.map { it.ingredients.keys }.toSet().size)
        Recipe.entries.forEach { r -> assertEquals(r, FarmRules.recipeFor(r.ingredients.keys)) }
        assertNull(FarmRules.recipeFor(emptySet()))
        val feeds = Recipe.entries.filter { it.kind == RecipeKind.FEED }
        assertEquals(3, feeds.size)
        feeds.forEach { assertEquals(2, it.size) }
        val grains = mapOf("corn" to 5, "wheat" to 5, "carrot" to 5)
        val small = farm(barn = grains, mill = Mill())
        feeds.forEach { assertFalse(FarmRules.canGrind(small, it)) }
        assertEquals(small, FarmRules.grind(small, Recipe.CHICKEN_FEED, t0))
        val bigger = farm(barn = grains, mill = Mill(), millLevel = 1)
        feeds.forEach { assertTrue(FarmRules.canGrind(bigger, it)) }
        val ground = FarmRules.grind(bigger, Recipe.COW_FEED, t0)
        assertEquals(4, ground.count(Item.CORN))
        assertEquals(4, ground.count(Item.CARROT))
        val done = FarmRules.collectMill(ground, t0 + Recipe.COW_FEED.minutes * min)
        assertEquals(1, done.count(Item.COW_FEED))
    }

    @Test
    fun theSecretRecipesGrowOutOfOneAnotherAndAreWorthMaking() {
        val secrets = FarmRules.secretRecipes
        assertEquals(5, secrets.size)
        assertEquals((1..5).toList(), secrets.map { it.size })
        secrets.zipWithNext().forEach { (a, b) -> assertTrue(b.key, b.ingredients.keys.containsAll(a.ingredients.keys)) }
        secrets.forEach { r ->
            assertTrue(r.ingredients.values.all { it == 1 })
            val cost = r.ingredients.entries.sumOf { (item, n) -> item.price * n }
            assertTrue("${r.key} sells for more than its ingredients", r.output.price >= cost * 3 / 2)
            assertTrue(FarmSprites.products.containsKey(r.output))
        }
        // The biggest one needs the mill fully upgraded: each mill step opens a bigger recipe.
        assertEquals(5, FarmRules.recipeIngredients(farm(millLevel = 4)))
    }

    @Test
    fun aWrongMixUsesNothingAndSaysNothingAboutTheSecrets() {
        val w = farm(barn = mapOf("egg" to 2, "wool" to 1), mill = Mill(), millLevel = 1)
        val (after, result) = FarmRules.tryMix(w, setOf(Item.EGG, Item.WOOL), t0)
        assertEquals(MixResult.NoRecipe, result)
        assertEquals(w, after)
        assertEquals(MixResult.NoRecipe, FarmRules.tryMix(w, setOf(Item.EGG), t0).second)
        // Something not in the barn can't be in a mix.
        assertEquals(MixResult.NoRecipe, FarmRules.tryMix(w, setOf(Item.MILK), t0).second)
        assertEquals(MixResult.NoRecipe, FarmRules.tryMix(w, emptySet(), t0).second)
    }

    @Test
    fun theRightMixFindsASecretRecipeOnceAndItIsRemembered() {
        val w = farm(barn = mapOf("milk" to 3, "egg" to 1), mill = Mill())
        assertFalse(FarmRules.isKnown(w, Recipe.CHEESE))
        assertFalse(FarmRules.canGrind(w, Recipe.CHEESE))
        assertEquals(w, FarmRules.grind(w, Recipe.CHEESE, t0))
        val (found, result) = FarmRules.tryMix(w, setOf(Item.MILK), t0)
        assertEquals(MixResult.Started(Recipe.CHEESE, true), result)
        assertEquals(listOf("cheese"), found.discovered)
        assertEquals(2, found.count(Item.MILK))
        assertEquals(1, FarmRules.millJobs(found))
        // Now it is listed with its ingredients and can be ground straight away.
        assertTrue(Recipe.CHEESE in FarmRules.knownRecipes(found))
        assertTrue(FarmRules.canGrind(found, Recipe.CHEESE))
        // The same mix again just starts it.
        val (again, second) = FarmRules.tryMix(found, setOf(Item.MILK), t0)
        assertEquals(MixResult.Started(Recipe.CHEESE, false), second)
        assertEquals(listOf("cheese"), again.discovered)
        // The pudding needs two ingredients: too many for a mill without upgrades.
        assertEquals(MixResult.TooMany, FarmRules.tryMix(found, setOf(Item.MILK, Item.EGG), t0).second)
        // The pudding is baked (backlog item 32): found without the oven it waits, and with the oven it starts.
        val upgraded = found.copy(upgrades = FarmUpgrades(mill = 1))
        val (waiting, third) = FarmRules.tryMix(upgraded, setOf(Item.MILK, Item.EGG), t0)
        assertEquals(MixResult.NeedsOven(Recipe.PUDDING, true), third)
        assertEquals(listOf("cheese", "pudding"), waiting.discovered)
        assertEquals(upgraded.barn, waiting.barn)
        val (pudding, fourth) = FarmRules.tryMix(waiting.copy(upgrades = FarmUpgrades(mill = 1, oven = 1)), setOf(Item.MILK, Item.EGG), t0)
        assertEquals(MixResult.Started(Recipe.PUDDING, false), fourth)
        assertEquals(listOf("cheese", "pudding"), pudding.discovered)
        val done = FarmRules.collectMill(pudding, t0 + hour)
        assertEquals(1, done.count(Item.CHEESE))
        assertEquals(1, done.count(Item.PUDDING))
    }

    @Test
    fun aMixThatCannotStartUsesNothing() {
        val queue = List(FarmRules.MILL_QUEUE) { MillJob("flour", t0 + it * hour) }
        val full = farm(barn = mapOf("milk" to 1), mill = Mill(queue))
        assertEquals(full to MixResult.Full, FarmRules.tryMix(full, setOf(Item.MILK), t0))
        // A known recipe the barn has too little for says what it lacks (the corn meal takes two corn).
        val short = farm(barn = mapOf("corn" to 1), mill = Mill())
        assertEquals(short to MixResult.Missing(Recipe.CORN_MEAL, mapOf(Item.CORN to 1)), FarmRules.tryMix(short, setOf(Item.CORN), t0))
        val noMill = farm(barn = mapOf("milk" to 1))
        assertEquals(noMill to MixResult.NoMill, FarmRules.tryMix(noMill, setOf(Item.MILK), t0))
        // A known recipe tried as a mix starts like Grind.
        val corn = farm(barn = mapOf("corn" to 2), mill = Mill())
        assertEquals(FarmRules.grind(corn, Recipe.CORN_MEAL, t0) to MixResult.Started(Recipe.CORN_MEAL, false), FarmRules.tryMix(corn, setOf(Item.CORN), t0))
    }

    /** Orders ask for the mill's corn meal and flour as before: never for feed; what the secret recipes make comes only with the harder orders (see FarmTest). */
    @Test
    fun ordersStillAskForTheSameThingsFromTheMill() {
        val w = farm(mill = Mill(), millLevel = 4).copy(discovered = listOf("cheese"))
        val pool = FarmRules.available(w)
        assertTrue(Item.CORN_MEAL in pool && Item.FLOUR in pool)
        assertTrue(Animal.entries.none { it.feed in pool })
        assertTrue(FarmRules.secretRecipes.none { it.output in pool })
    }

    // Old saves.

    /** A farm saved by the version before feeding (save version 2): animals without a meal, the mill grinding, the barn. */
    private val v2Save = """
        {"coins":5400,"stars":200,"version":2,
         "plots":[{"crop":"pumpkin","plantedAt":1799994000000},{"crop":"wheat","plantedAt":1799999400000},{}],
         "pens":[{"animal":"chicken","since":1799999000000,"adopted":1799827200000,"pats":14,"lastPat":1799990000000},
                 {"animal":"cow","since":1799996000000,"adopted":1799900000000}],
         "barn":{"egg":3,"flour":1,"corn":2},
         "orders":[{"items":{"egg":2},"coins":35}],
         "orderSerial":300,
         "mill":{"jobs":[{"recipe":"flour","start":1799999700000}]},
         "upgrades":{"mill":1,"soil":2}}
    """.trimIndent()

    @Test
    fun aSaveFromBeforeFeedingKeepsEverythingAndItsAnimalsStartFed() {
        val old = AppJson.decodeFromString(FarmWorld.serializer(), v2Save)
        assertEquals(2, old.version)
        assertTrue(old.pens.all { it.fedUntil == null })
        val w = FarmRules.migrate(old, t0)
        assertEquals(FarmRules.SAVE_VERSION, w.version)
        // Everything stays exactly as it was; the animals only get their meal.
        assertEquals(old.copy(version = w.version, pens = w.pens), w)
        assertEquals(old.pens, w.pens.map { it.copy(fedUntil = null) })
        assertTrue(w.pens.all { it.fedUntil == t0 + FarmFood.OLD_FARM_FED_MINUTES * min })
        // Nothing stopped: they make their products as before, for hours.
        old.pens.indices.forEach { i ->
            assertEquals(FarmRules.waiting(old.pens[i], t0), FarmRules.waiting(w.pens[i], t0))
            assertFalse(FarmRules.isHungry(w.pens[i], t0 + 11 * hour))
        }
        assertEquals(emptyList<String>(), w.discovered)
        assertEquals(old.mill, w.mill)
        // Migrating again changes nothing, and it round-trips through the save.
        assertEquals(w, FarmRules.migrate(w, t0 + 30 * hour))
        assertEquals(w, AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), w)))
    }

    @Test
    fun theOldestSavesAlsoGetFedAnimals() {
        val oldest = """{"coins":42,"stars":3,"plots":[{"crop":"corn","plantedAt":5}],"pens":[{"animal":"chicken","since":7}],"barn":{"corn":4}}"""
        val w = FarmRules.migrate(AppJson.decodeFromString(FarmWorld.serializer(), oldest), t0)
        assertEquals(FarmRules.SAVE_VERSION, w.version)
        assertEquals(t0 + FarmFood.OLD_FARM_FED_MINUTES * min, w.pens.single().fedUntil)
    }
}
