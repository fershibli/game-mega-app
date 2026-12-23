package io.github.fershibli.megagames.games.farm

import androidx.annotation.StringRes
import io.github.fershibli.megagames.R
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Key of the farm's file in the [io.github.fershibli.megagames.core.WorldStore]. Never change it. */
const val FARM_WORLD_KEY = "farm"

/** Where the time comes from. The screen uses the phone's clock; tests move time forward by hand. */
fun interface FarmClock {
    fun now(): Long
}

val SystemFarmClock = FarmClock { System.currentTimeMillis() }

private const val MINUTE = 60_000L

/**
 * The progression of the farm, in one place: the stars each achievement needs and how fast an
 * animal's affection grows. Stars are never spent: they only say what is open (everything bought
 * costs coins). The values are a suggestion for the product owner (backlog item 22): the
 * achievements follow a growing curve, each step a little longer than the one before, and the
 * lake net needs more stars than the lake.
 */
object FarmProgress {
    const val LETTUCE_STARS = 0
    const val CARROT_STARS = 3
    const val CHICKEN_STARS = 6
    const val CORN_STARS = 10
    const val COW_STARS = 19
    const val TOMATO_STARS = 34
    const val SHEEP_STARS = 56
    const val STRAWBERRY_STARS = 86

    /** The mill, and the wheat that comes with it. */
    const val MILL_STARS = 126
    const val PUMPKIN_STARS = 178
    const val LAKE_STARS = 244
    const val NET_STARS = 330

    /** A pat counts at most once in this long per animal. */
    const val PAT_COOLDOWN_MINUTES = 120

    /** Points of affection for one more heart: one per pat that counted, [POINTS_PER_DAY] per day owned. */
    const val POINTS_PER_HEART = 10
    const val POINTS_PER_DAY = 1
}

/**
 * Feeding the animals (backlog item 24), in one place. An animal only makes its product while it is
 * fed; a hungry one just waits, with a bubble showing what it eats, and never loses hearts, gets ill
 * or leaves. One portion of its own food (a crop) keeps it fed for [FOOD_MINUTES]; one portion of
 * its feed from the mill keeps it fed for [FEED_MINUTES], so a farm with feed is fed twice a day.
 * The values are a suggestion for the product owner to review.
 */
object FarmFood {
    const val FOOD_MINUTES = 4 * 60
    const val FEED_MINUTES = 12 * 60

    /** A farm saved before animals ate finds every animal fed for this long, so nobody comes back to a stopped farm. */
    const val OLD_FARM_FED_MINUTES = FEED_MINUTES

    /** A newly bought animal arrives fed for this long (the seller gave it one portion of its food). */
    const val NEW_ANIMAL_FED_MINUTES = FOOD_MINUTES
}

/**
 * Everything the farm makes and keeps in the barn. The [key] is saved, so it must never change.
 * [price] is what the market pays for one.
 */
enum class Item(val key: String, @StringRes val label: Int, val price: Int) {
    LETTUCE("lettuce", R.string.farm_item_lettuce, 3),
    CARROT("carrot", R.string.farm_item_carrot, 5),
    CORN("corn", R.string.farm_item_corn, 8),
    TOMATO("tomato", R.string.farm_item_tomato, 12),
    STRAWBERRY("strawberry", R.string.farm_item_strawberry, 16),
    PUMPKIN("pumpkin", R.string.farm_item_pumpkin, 28),
    EGG("egg", R.string.farm_item_egg, 10),
    MILK("milk", R.string.farm_item_milk, 22),
    WOOL("wool", R.string.farm_item_wool, 40),
    WHEAT("wheat", R.string.farm_item_wheat, 9),
    CORN_MEAL("cornmeal", R.string.farm_item_cornmeal, 22),
    FLOUR("flour", R.string.farm_item_flour, 26),
    LAMBARI("lambari", R.string.farm_item_lambari, 6),
    TILAPIA("tilapia", R.string.farm_item_tilapia, 14),
    TUCUNARE("tucunare", R.string.farm_item_tucunare, 30),

    // Feed from the mill, one for each animal (backlog item 24).
    CHICKEN_FEED("chickenfeed", R.string.farm_item_chickenfeed, 20),
    COW_FEED("cowfeed", R.string.farm_item_cowfeed, 16),
    SHEEP_FEED("sheepfeed", R.string.farm_item_sheepfeed, 18),

    // What the secret recipes of the mill make: worth much more than what goes into them.
    CHEESE("cheese", R.string.farm_item_cheese, 40),
    PUDDING("pudding", R.string.farm_item_pudding, 60),
    CAKE("cake", R.string.farm_item_cake, 110),
    STRAWBERRY_PIE("strawberrypie", R.string.farm_item_strawberrypie, 150),
    PARTY_CAKE("partycake", R.string.farm_item_partycake, 220),
    ;

    companion object {
        fun fromKey(key: String?): Item? = entries.firstOrNull { it.key == key }
    }
}

/**
 * What can be sown. A crop grows in [minutes] of real time (half as long once watered) and gives
 * [YIELD] of its [item]. It never wilts: a ripe crop waits for as long as it takes. A crop is
 * offered once the farm has [stars] (earned by delivering orders) and, for [needsMill], once the
 * mill is built.
 */
enum class Crop(val key: String, val item: Item, val minutes: Int, val seedCost: Int, val stars: Int, val needsMill: Boolean = false) {
    LETTUCE("lettuce", Item.LETTUCE, 2, 2, FarmProgress.LETTUCE_STARS),
    CARROT("carrot", Item.CARROT, 5, 4, FarmProgress.CARROT_STARS),
    CORN("corn", Item.CORN, 10, 6, FarmProgress.CORN_STARS),
    TOMATO("tomato", Item.TOMATO, 20, 9, FarmProgress.TOMATO_STARS),
    STRAWBERRY("strawberry", Item.STRAWBERRY, 40, 12, FarmProgress.STRAWBERRY_STARS),
    PUMPKIN("pumpkin", Item.PUMPKIN, 90, 20, FarmProgress.PUMPKIN_STARS),
    WHEAT("wheat", Item.WHEAT, 15, 7, 0, needsMill = true),
    ;

    val growMs: Long get() = minutes * MINUTE

    companion object {
        fun fromKey(key: String?): Crop? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Farm animals. Each one makes one [item] every [minutes] while it is fed and keeps up to
 * [MAX_WAITING] of them waiting to be collected. Each eats its own [food], a crop the farm can sow
 * before it can buy the animal (so the awards follow the food), or its [feed] from the mill, which
 * lasts longer (see [FarmFood]). A hungry animal only waits: it never gets ill nor loses hearts.
 */
enum class Animal(val key: String, @StringRes val label: Int, val item: Item, val minutes: Int, val cost: Int, val stars: Int, val food: Item, val feed: Item) {
    CHICKEN("chicken", R.string.farm_animal_chicken, Item.EGG, 10, 40, FarmProgress.CHICKEN_STARS, Item.LETTUCE, Item.CHICKEN_FEED),
    COW("cow", R.string.farm_animal_cow, Item.MILK, 30, 120, FarmProgress.COW_STARS, Item.CORN, Item.COW_FEED),
    SHEEP("sheep", R.string.farm_animal_sheep, Item.WOOL, 60, 200, FarmProgress.SHEEP_STARS, Item.CARROT, Item.SHEEP_FEED),
    ;

    val periodMs: Long get() = minutes * MINUTE

    companion object {
        fun fromKey(key: String?): Animal? = entries.firstOrNull { it.key == key }
    }
}

/**
 * What a recipe is for: [BASIC] and [FEED] recipes are always listed with their ingredients;
 * a [SECRET] one is found by trying mixes, and its ingredients are shown only once it is found.
 */
enum class RecipeKind { BASIC, FEED, SECRET }

/**
 * What the mill makes: the [ingredients] from the barn (each with how many) become one [output]
 * after [minutes]. No two recipes share the same set of ingredients, so a mix always means one
 * recipe at most. A recipe with more different ingredients needs mill upgrades
 * ([FarmRules.recipeIngredients]). The [key] is saved in the queue, so it must never change.
 *
 * The secret recipes grow out of one another: each one is the one before with one more
 * ingredient, so once a recipe is found the next is a single new ingredient away.
 *
 * A [baked] recipe is made in the wood-fired oven next to the mill (backlog item 32): it can be
 * found by trying a mix at any time, but it is made only once the oven stands. It goes through
 * the mill's queue like any other recipe.
 */
enum class Recipe(
    val key: String,
    val ingredients: Map<Item, Int>,
    val output: Item,
    val minutes: Int,
    val kind: RecipeKind = RecipeKind.BASIC,
    val baked: Boolean = false,
) {
    CORN_MEAL("cornmeal", mapOf(Item.CORN to 2), Item.CORN_MEAL, 10),
    FLOUR("flour", mapOf(Item.WHEAT to 2), Item.FLOUR, 12),
    CHICKEN_FEED("chickenfeed", mapOf(Item.CORN to 1, Item.WHEAT to 1), Item.CHICKEN_FEED, 8, RecipeKind.FEED),
    COW_FEED("cowfeed", mapOf(Item.CORN to 1, Item.CARROT to 1), Item.COW_FEED, 8, RecipeKind.FEED),
    SHEEP_FEED("sheepfeed", mapOf(Item.WHEAT to 1, Item.CARROT to 1), Item.SHEEP_FEED, 8, RecipeKind.FEED),
    CHEESE("cheese", mapOf(Item.MILK to 1), Item.CHEESE, 15, RecipeKind.SECRET),
    PUDDING("pudding", mapOf(Item.MILK to 1, Item.EGG to 1), Item.PUDDING, 20, RecipeKind.SECRET, baked = true),
    CAKE("cake", mapOf(Item.MILK to 1, Item.EGG to 1, Item.FLOUR to 1), Item.CAKE, 30, RecipeKind.SECRET, baked = true),
    STRAWBERRY_PIE("strawberrypie", mapOf(Item.MILK to 1, Item.EGG to 1, Item.FLOUR to 1, Item.STRAWBERRY to 1), Item.STRAWBERRY_PIE, 40, RecipeKind.SECRET, baked = true),
    PARTY_CAKE("partycake", mapOf(Item.MILK to 1, Item.EGG to 1, Item.FLOUR to 1, Item.STRAWBERRY to 1, Item.CORN_MEAL to 1), Item.PARTY_CAKE, 60, RecipeKind.SECRET, baked = true),
    ;

    val durationMs: Long get() = minutes * MINUTE

    /** How many different ingredients it takes. */
    val size: Int get() = ingredients.size

    companion object {
        fun fromKey(key: String?): Recipe? = entries.firstOrNull { it.key == key }
    }
}

/** What a mix tried in the mill gave (see [FarmRules.tryMix]). Only [Started] used anything from the barn. */
sealed class MixResult {
    /** The mix is [recipe] and it started; [found] when it was a secret recipe tried for the first time. */
    data class Started(val recipe: Recipe, val found: Boolean) : MixResult()

    /** The mix is a recipe the farm knows, but the barn lacks these ingredients. */
    data class Missing(val recipe: Recipe, val items: Map<Item, Int>) : MixResult()

    /**
     * The mix is [recipe], which is baked, and the farm has no wood-fired oven yet (backlog item
     * 32). Nothing was used; [found] when it was a secret recipe tried for the first time: it is
     * remembered all the same, and waits for the oven.
     */
    data class NeedsOven(val recipe: Recipe, val found: Boolean) : MixResult()

    /** The mix makes nothing (or nothing the farm can be told about). Nothing was used. */
    data object NoRecipe : MixResult()

    /** The mill's queue is full: the mix waits until a job is collected. */
    data object Full : MixResult()

    /** More different ingredients than the mill can mix (see [FarmRules.recipeIngredients]). */
    data object TooMany : MixResult()

    /** There is no mill yet. */
    data object NoMill : MixResult()
}

/**
 * River fish of the lake, all Brazilian. [weight] is how often each one bites, out of the sum of
 * all weights: the lambari is the most common, the tucunaré the rarest.
 */
enum class Fish(val item: Item, val weight: Int) {
    LAMBARI(Item.LAMBARI, 55),
    TILAPIA(Item.TILAPIA, 33),
    TUCUNARE(Item.TUCUNARE, 12),
}

/**
 * Things the farm can build. Each costs [cost] coins and needs [stars] (and, for [needsLake], the
 * lake already built). The [key] never changes. The net is an achievement: it costs nothing.
 */
enum class Building(val key: String, @StringRes val label: Int, val cost: Int, val stars: Int, val needsLake: Boolean = false) {
    MILL("mill", R.string.farm_building_mill, 120, FarmProgress.MILL_STARS),
    LAKE("lake", R.string.farm_building_lake, 200, FarmProgress.LAKE_STARS),
    NET("net", R.string.farm_building_net, 0, FarmProgress.NET_STARS, needsLake = true),
    ;

    companion object {
        fun fromKey(key: String?): Building? = entries.firstOrNull { it.key == key }
    }
}

/**
 * One thing the stars open, for the achievements list: it needs [stars] and, when [needs] is set,
 * that building standing too. [key] is only for tags (it is never saved).
 */
sealed class Achievement(val key: String, @StringRes val label: Int, val stars: Int, val needs: Building?) {
    class ForCrop(val crop: Crop, stars: Int, needs: Building?) : Achievement("crop-${crop.key}", crop.item.label, stars, needs)
    class ForAnimal(val animal: Animal) : Achievement("animal-${animal.key}", animal.label, animal.stars, null)
    class ForBuilding(val building: Building, needs: Building?) : Achievement("building-${building.key}", building.label, building.stars, needs)
}

/**
 * An award of the mill's upgrades (issue #111, backlog item 26): recipes with up to [ingredients]
 * different ingredients, which come with the mill's upgrade [step] (of [FarmRules.millSteps]), one
 * after each step that grinds one more at once. It needs no stars: the mill already did. [key] is
 * only for tags (it is never saved).
 */
data class MillAward(val ingredients: Int, val step: Int) {
    val key: String get() = "mill-recipes-$ingredients"
}

/** One bed of the field: empty, or sown with [crop] at [plantedAt] (and maybe watered at [wateredAt]). */
@Serializable
data class Plot(val crop: String? = null, val plantedAt: Long = 0, val wateredAt: Long? = null) {
    val sown: Crop? get() = Crop.fromKey(crop)
}

/**
 * One animal and the moment its next product started being made. [adopted] is when it came to the
 * farm (null in old saves until the farm first meets it), [pats] how many pats counted so far and
 * [lastPat] when the last one did. They feed its affection, which never goes down. [fedUntil] is
 * when its last meal runs out: after it, it is hungry and makes nothing until it eats again. Null
 * only in saves from before animals ate (it counts as fed; [FarmRules.migrate] fills it in).
 */
@Serializable
data class Pen(val animal: String, val since: Long, val adopted: Long? = null, val pats: Int = 0, val lastPat: Long = 0, val fedUntil: Long? = null) {
    val kind: Animal get() = Animal.fromKey(animal) ?: Animal.CHICKEN
}

/** One grinding job in the mill's queue: what it makes and the moment it starts (or started). */
@Serializable
data class MillJob(val recipe: String, val start: Long) {
    val kind: Recipe get() = Recipe.fromKey(recipe) ?: Recipe.CORN_MEAL
    val end: Long get() = start + kind.durationMs
}

/** The mill once built: its jobs in order; the finished ones wait there until they are collected. */
@Serializable
data class Mill(val jobs: List<MillJob> = emptyList())

/**
 * The lake once built. [baits] were in the tin at [baitSince]; one more comes back every
 * [FarmRules.baitMinutes] up to [FarmRules.baitMax]. [net] is when the fish the net is catching
 * started (null while the lake has no net).
 */
@Serializable
data class Lake(val baits: Int = FarmRules.BAITS, val baitSince: Long = 0, val net: Long? = null)

/**
 * One cast of the rod, kept only while the fishing card is open: the moment of the cast, the
 * moment a fish bites and which fish it is.
 */
data class Cast(val at: Long, val biteAt: Long, val fish: Fish)

/** The float on the water: waiting for a bite, a fish biting (pull now), or the fish swam away. */
enum class Bobber { WAITING, BITE, GONE }

/**
 * A neighbour's order: these items, for [coins] and one star. An order for animals (backlog item
 * 28) has no items: it names [count] animals of the kind [animal] with at least [hearts] of
 * affection, and delivering it sells them to the buyer, like a [SpecialOrder]. The animal fields
 * are absent in older saves (every order there was for items).
 */
@Serializable
data class Order(val items: Map<String, Int>, val coins: Int, val animal: String? = null, val count: Int = 0, val hearts: Int = 0) {
    /** The kind of animal this order asks for, or null for an order of items. */
    val kind: Animal? get() = animal?.let { Animal.fromKey(it) }
}

/**
 * A special order, made once when an old farm is brought up to date: it names [count] animals of
 * one kind the farm already had before it earned them under the new star table, with at least
 * [hearts] of affection. Delivering it sells those animals to the buyer: they leave the farm
 * (their pens are freed) and it pays [coins] and a star like any order. It has no "another
 * order" and does not count towards [FarmRules.ORDERS].
 */
@Serializable
data class SpecialOrder(val animal: String, val count: Int, val hearts: Int, val coins: Int) {
    val kind: Animal get() = Animal.fromKey(animal) ?: Animal.CHICKEN
}

/** The whole farm. It is kept forever in the world store; nothing in it can ever be lost. */
@Serializable
data class FarmWorld(
    val coins: Int = FarmRules.START_COINS,
    val stars: Int = 0,
    val plots: List<Plot> = List(FarmRules.START_PLOTS) { Plot() },
    val pens: List<Pen> = emptyList(),
    val barn: Map<String, Int> = emptyMap(),
    val orders: List<Order> = emptyList(),
    /** How many orders were made so far: the seed of the next one, so orders never repeat in a row. */
    val orderSerial: Int = 0,
    /** The mill, once built; null before. */
    val mill: Mill? = null,
    /** The lake, once built; null before. */
    val lake: Lake? = null,
    /**
     * The format of the save. Saves from before it existed have no such field and read as 0;
     * [FarmRules.migrate] brings them up to [FarmRules.SAVE_VERSION].
     */
    val version: Int = 0,
    /** Special orders for animals an old farm already had (see [SpecialOrder]). */
    val specials: List<SpecialOrder> = emptyList(),
    /** How far each upgrade went (all 0 in older saves: the farm works as before). */
    val upgrades: FarmUpgrades = FarmUpgrades(),
    /** The keys of the secret recipes found so far, in the order they were found. */
    val discovered: List<String> = emptyList(),
    /**
     * "Another order" charges at [skipSince]; one more comes back every [FarmRules.SKIP_MINUTES]
     * up to [FarmRules.SKIPS]. Older saves have neither field and start full.
     */
    val skips: Int = FarmRules.SKIPS,
    val skipSince: Long = 0,
    /**
     * What the person put in the automatic feeder, by item key: portions out of the barn that the
     * hungry animals eat by themselves (see [FarmRules.autoFeed]). Absent in older saves (empty).
     */
    val feeder: Map<String, Int> = emptyMap(),
) {
    fun count(item: Item): Int = barn[item.key] ?: 0

    /** Portions of [item] in the automatic feeder. */
    fun inFeeder(item: Item): Int = feeder[item.key] ?: 0
}

/** What a bed shows. */
enum class Stage { EMPTY, SPROUT, GROWING, RIPE }

/** The rules of the farm: growth from timestamps, buying, selling and orders. Pure Kotlin. */
object FarmRules {
    const val START_COINS = 30
    const val START_PLOTS = 6
    const val MAX_PLOTS = 12
    const val MAX_PENS = 6
    const val MAX_WAITING = 3
    const val YIELD = 2
    const val ORDERS = 3

    /** "Another order" holds this many charges, and one comes back every [SKIP_MINUTES] (backlog item 28). */
    const val SKIPS = 3
    const val SKIP_MINUTES = 60

    /** Affection of an animal runs from 1 to this many hearts. */
    const val MAX_HEARTS = 5

    /** A pat counts at most once in this long per animal, so tapping again and again does not max it at once. */
    const val PAT_COOLDOWN_MINUTES = FarmProgress.PAT_COOLDOWN_MINUTES

    /** Every this many points of affection (one per pat that counted, [FarmProgress.POINTS_PER_DAY] per day owned) give one more heart. */
    const val POINTS_PER_HEART = FarmProgress.POINTS_PER_HEART
    private const val DAY_MS = 24 * 60 * MINUTE

    /** The format of the farm's save written by this version (see [migrate]). */
    const val SAVE_VERSION = 3

    /**
     * Before any upgrade the mill grinds one thing at a time and holds up to this many jobs,
     * finished or not; each mill upgrade grinds one more at once and holds one more.
     */
    const val MILL_QUEUE = 3

    /** Before any upgrade the lake's bait tin holds this many; see [baitMinutes] for how fast they come back. */
    const val BAITS = 5

    /** Before any upgrade the net catches one fish every [NET_MINUTES] and keeps up to [MAX_WAITING] of them. */
    const val NET_MINUTES = 20

    /** A fish bites between these many milliseconds after the cast (scaled by the pace). */
    const val BITE_MIN_MS = 3_000L
    const val BITE_MAX_MS = 8_000L

    /** Time to pull once a fish bites, at the normal pace (longer with a calmer one). */
    const val PULL_MS = 4_000L


    /**
     * Prices of "Collect all" and "Water all", in coins (chosen values, kept here so they are easy to review).
     * Collecting: base + per bed + per animal. Watering: base + per bed (animals don't count).
     * Even a full farm (12 beds, 6 animals) pays no more than the first new bed. Tapping one bed or one animal stays free.
     */
    const val GATHER_ALL_BASE = 1
    const val GATHER_ALL_PER_PLOT = 1
    const val GATHER_ALL_PER_PEN = 2
    const val WATER_ALL_BASE = 1
    const val WATER_ALL_PER_PLOT = 1

    /** Price of the next bed: dearer as the field grows. */
    fun plotCost(world: FarmWorld): Int = 25 * (world.plots.size - START_PLOTS + 1)

    /** Milliseconds of growth a bed has had: watered time counts twice. */
    private fun grown(plot: Plot, now: Long): Long =
        (now - plot.plantedAt).coerceAtLeast(0L) + (plot.wateredAt?.let { (now - it).coerceAtLeast(0L) } ?: 0L)

    /** How grown a bed is, from 0 to 1. After watering it grows twice as fast. */
    fun progress(plot: Plot, now: Long): Float {
        val crop = plot.sown ?: return 0f
        return (grown(plot, now).toDouble() / crop.growMs).coerceIn(0.0, 1.0).toFloat()
    }

    fun stage(plot: Plot, now: Long): Stage {
        if (plot.sown == null) return Stage.EMPTY
        val g = progress(plot, now)
        return when {
            g >= 1f -> Stage.RIPE
            g >= 0.5f -> Stage.GROWING
            else -> Stage.SPROUT
        }
    }

    /** Milliseconds until a bed is ripe (0 when it already is). */
    fun remainingMs(plot: Plot, now: Long): Long {
        val crop = plot.sown ?: return 0L
        val left = (crop.growMs - grown(plot, now)).coerceAtLeast(0L)
        return if (plot.wateredAt != null) (left + 1) / 2 else left
    }

    fun unlocked(world: FarmWorld): List<Crop> =
        Crop.entries.filter { it.stars <= world.stars && (!it.needsMill || world.mill != null) }

    fun canWater(plot: Plot, now: Long): Boolean = plot.sown != null && plot.wateredAt == null && stage(plot, now) != Stage.RIPE

    fun plant(world: FarmWorld, index: Int, crop: Crop, now: Long): FarmWorld {
        val plot = world.plots.getOrNull(index) ?: return world
        if (plot.sown != null || world.coins < crop.seedCost || crop !in unlocked(world)) return world
        return world.copy(coins = world.coins - crop.seedCost, plots = world.plots.replace(index, Plot(crop.key, now)))
    }

    fun water(world: FarmWorld, index: Int, now: Long): FarmWorld {
        val plot = world.plots.getOrNull(index) ?: return world
        if (!canWater(plot, now)) return world
        return world.copy(plots = world.plots.replace(index, plot.copy(wateredAt = now)))
    }

    /** How many beds can be watered right now. */
    fun thirstyCount(world: FarmWorld, now: Long): Int = world.plots.count { canWater(it, now) }

    /** What "Water all" costs: a base plus a little per bed. Animals don't count; one bed at a time is free. */
    fun waterAllCost(world: FarmWorld): Int = WATER_ALL_BASE + WATER_ALL_PER_PLOT * world.plots.size

    /** Whether "Water all" can be used now: a bed is thirsty and the coins cover [waterAllCost]. */
    fun canWaterAll(world: FarmWorld, now: Long): Boolean = thirstyCount(world, now) > 0 && world.coins >= waterAllCost(world)

    /** Waters every thirsty bed for [waterAllCost]. Without a thirsty bed or enough coins nothing changes and nothing is charged. */
    fun waterAll(world: FarmWorld, now: Long): FarmWorld {
        if (!canWaterAll(world, now)) return world
        val watered = world.copy(plots = world.plots.map { if (canWater(it, now)) it.copy(wateredAt = now) else it })
        return watered.copy(coins = watered.coins - waterAllCost(world))
    }

    fun harvest(world: FarmWorld, index: Int, now: Long): FarmWorld {
        val plot = world.plots.getOrNull(index) ?: return world
        val crop = plot.sown ?: return world
        if (stage(plot, now) != Stage.RIPE) return world
        return world.copy(plots = world.plots.replace(index, Plot()), barn = world.barn.add(crop.item, yieldOf(world)))
    }

    fun harvestAll(world: FarmWorld, now: Long): FarmWorld =
        world.plots.indices.fold(world) { w, i -> harvest(w, i, now) }

    fun ripeCount(world: FarmWorld, now: Long): Int = world.plots.count { stage(it, now) == Stage.RIPE }

    /** Whether a crop is in the ground: its harvest will always bring coins back. */
    fun somethingGrowing(world: FarmWorld): Boolean = world.plots.any { it.sown != null }

    /**
     * A new bed can be bought only while something grows: spending the last coins on an empty
     * field could leave the farm with nothing to sow and nothing to sell.
     */
    fun canBuyPlot(world: FarmWorld): Boolean =
        world.plots.size < maxPlots(world) && world.coins >= plotCost(world) && somethingGrowing(world)

    fun buyPlot(world: FarmWorld): FarmWorld {
        if (!canBuyPlot(world)) return world
        return world.copy(coins = world.coins - plotCost(world), plots = world.plots + Plot())
    }

    /**
     * A farm that can't go on (nothing growing, no animals, an empty barn and not even the coins
     * for the cheapest seed) gets back just enough for it. Farms saved before beds needed a crop
     * growing could end up like that.
     */
    fun rescue(world: FarmWorld, now: Long = Long.MIN_VALUE): FarmWorld {
        val seed = Crop.entries.minOf { it.seedCost }
        // A lake always gives fish again, so a farm with one is never stuck. Hungry animals with
        // nothing waiting bring nothing in until they eat, so they do not count.
        val stuck = !somethingGrowing(world) && world.pens.none { !isHungry(it, now) || waiting(it, now) > 0 } &&
            world.mill?.jobs.isNullOrEmpty() && world.lake == null &&
            world.barn.values.all { it <= 0 } && world.coins < seed
        return if (stuck) world.copy(coins = seed) else world
    }

    // Animals.

    /** The moment up to which [pen] has made things by [now]: now while it is fed, or when its last meal ran out. */
    private fun madeUntil(pen: Pen, now: Long): Long = pen.fedUntil?.let { minOf(now, it) } ?: now

    /** Products an animal has waiting, from 0 to [MAX_WAITING]. It makes them only while it is fed. */
    fun waiting(pen: Pen, now: Long): Int =
        ((madeUntil(pen, now) - pen.since).coerceAtLeast(0L) / pen.kind.periodMs).toInt().coerceIn(0, MAX_WAITING)

    /** Share of the next product already made, from 0 to 1 (1 when the animal is full). It stands still while the animal is hungry. */
    fun penProgress(pen: Pen, now: Long): Float {
        if (waiting(pen, now) >= MAX_WAITING) return 1f
        return (((madeUntil(pen, now) - pen.since).coerceAtLeast(0L) % pen.kind.periodMs).toDouble() / pen.kind.periodMs).toFloat()
    }

    fun buyAnimal(world: FarmWorld, animal: Animal, now: Long): FarmWorld {
        if (world.pens.size >= maxPens(world) || world.coins < animal.cost || animal.stars > world.stars) return world
        val pen = Pen(animal.key, now, adopted = now, fedUntil = now + FarmFood.NEW_ANIMAL_FED_MINUTES * MINUTE)
        return world.copy(coins = world.coins - animal.cost, pens = world.pens + pen)
    }

    // Feeding (backlog item 24).

    /** Whether [pen] is hungry at [now]: its last meal ran out. It then makes nothing and only waits for food. */
    fun isHungry(pen: Pen, now: Long): Boolean = pen.fedUntil?.let { now >= it } ?: false

    /** Milliseconds until [pen] gets hungry (0 when it already is). */
    fun fedRemainingMs(pen: Pen, now: Long): Long = pen.fedUntil?.let { (it - now).coerceAtLeast(0L) } ?: Long.MAX_VALUE

    /** How long one portion of [item] keeps [animal] fed, in minutes (0 when it does not eat it). */
    fun mealMinutes(animal: Animal, item: Item): Int = when (item) {
        animal.feed -> FarmFood.FEED_MINUTES
        animal.food -> FarmFood.FOOD_MINUTES
        else -> 0
    }

    /** What [pen] would eat from the barn now: its feed if there is some (it lasts longer), else its own food; null when the barn has neither. */
    fun mealFor(world: FarmWorld, pen: Pen): Item? = listOf(pen.kind.feed, pen.kind.food).firstOrNull { world.count(it) > 0 }

    /** What [pen] asks for in its bubble: the meal it would eat now, or its own food when the barn has nothing for it. */
    fun wants(world: FarmWorld, pen: Pen): Item = mealFor(world, pen) ?: pen.kind.food

    /** Whether the animal in [index] is hungry and the barn has something for it. */
    fun canFeed(world: FarmWorld, index: Int, now: Long): Boolean {
        val pen = world.pens.getOrNull(index) ?: return false
        return isHungry(pen, now) && mealFor(world, pen) != null
    }

    /**
     * Feeds the hungry animal in [index] at [now] with one portion from the barn (see [mealFor]).
     * The product it was making when it got hungry goes on from where it stopped: the hungry time
     * is simply skipped, and what it had waiting stays. A fed animal does not eat again, and
     * without food in the barn nothing changes.
     */
    fun feed(world: FarmWorld, index: Int, now: Long): FarmWorld {
        if (!canFeed(world, index, now)) return world
        val pen = world.pens[index]
        val meal = mealFor(world, pen) ?: return world
        val stopped = pen.fedUntil ?: now
        val since = if (pen.since <= stopped) pen.since + (now - stopped) else now
        val fed = pen.copy(since = since, fedUntil = now + mealMinutes(pen.kind, meal) * MINUTE)
        return world.copy(pens = world.pens.replace(index, fed), barn = world.barn.add(meal, -1))
    }

    /** Feeds every hungry animal the barn has food for (one portion each). */
    fun feedAll(world: FarmWorld, now: Long): FarmWorld = world.pens.indices.fold(world) { w, i -> feed(w, i, now) }

    /** How many animals are hungry at [now]. */
    fun hungryCount(world: FarmWorld, now: Long): Int = world.pens.count { isHungry(it, now) }

    /** How many hungry animals the barn has food for right now (each eats one portion). */
    fun feedableCount(world: FarmWorld, now: Long): Int {
        val left = HashMap<Item, Int>()
        return world.pens.count { pen ->
            if (!isHungry(pen, now)) return@count false
            val meal = listOf(pen.kind.feed, pen.kind.food).firstOrNull { (left[it] ?: world.count(it)) > 0 } ?: return@count false
            left[meal] = (left[meal] ?: world.count(meal)) - 1
            true
        }
    }

    // The automatic feeder in the paddock.

    /** Whether the farm has its automatic feeder. */
    fun hasFeeder(world: FarmWorld): Boolean = world.upgrades.feeder > 0

    /** How many portions the feeder holds in all (0 before it is built). */
    fun feederPortions(world: FarmWorld): Int = if (hasFeeder(world)) FarmUpgradeValues.FEEDER_PORTIONS else 0

    /** Portions in the feeder now, of every kind. */
    fun feederTotal(world: FarmWorld): Int = world.feeder.values.sum()

    /** Room left in the feeder, in portions. */
    fun feederRoom(world: FarmWorld): Int = (feederPortions(world) - feederTotal(world)).coerceAtLeast(0)

    /** Whether some animal eats [item]: its own food or its feed. Only those go in the feeder. */
    fun isAnimalFood(item: Item): Boolean = Animal.entries.any { it.food == item || it.feed == item }

    /**
     * What the feeder offers to fill: the food and the feed of each kind of animal the farm has (in
     * the order of the animals, the crop first), then anything left in it for an animal that is gone.
     */
    fun feederFoods(world: FarmWorld): List<Item> {
        val kinds = world.pens.map { it.kind }.toSet()
        val mine = Animal.entries.filter { it in kinds }.flatMap { listOf(it.food, it.feed) }
        return (mine + Item.entries.filter { world.inFeeder(it) > 0 && it !in mine }).distinct()
    }

    /** What [pen] would eat from the feeder now: its feed if there is some (it lasts longer), else its own food; null when it has neither. */
    fun feederMealFor(world: FarmWorld, pen: Pen): Item? = listOf(pen.kind.feed, pen.kind.food).firstOrNull { world.inFeeder(it) > 0 }

    /** Whether one more [item] can go from the barn into the feeder. */
    fun canPutInFeeder(world: FarmWorld, item: Item): Boolean =
        hasFeeder(world) && isAnimalFood(item) && world.count(item) > 0 && feederRoom(world) > 0

    /**
     * Moves up to [n] of [item] from the barn into the feeder at [now] (as much as the barn has and
     * the feeder fits). Every animal already hungry then eats from it at once, like a tap would feed
     * it: the product it was making goes on from where it stopped. One with all its products
     * waiting eats once they are collected (see [autoFeed]).
     */
    fun putInFeeder(world: FarmWorld, item: Item, n: Int, now: Long): FarmWorld {
        val w = autoFeed(world, now)
        if (!canPutInFeeder(w, item) || n <= 0) return w
        val k = minOf(n, w.count(item), feederRoom(w))
        var filled = w.copy(barn = w.barn.add(item, -k), feeder = w.feeder.add(item, k))
        filled.pens.indices.forEach { i ->
            val pen = filled.pens[i]
            if (isHungry(pen, now) && waiting(pen, now) < MAX_WAITING && feederMealFor(filled, pen) != null) filled = eatFromFeeder(filled, i, now)
        }
        return filled
    }

    /** Takes up to [n] of [item] out of the feeder, back to the barn (after the animals had their meals up to [now]). */
    fun takeFromFeeder(world: FarmWorld, item: Item, n: Int, now: Long): FarmWorld {
        val w = autoFeed(world, now)
        val k = minOf(n, w.inFeeder(item))
        if (k <= 0) return w
        return w.copy(barn = w.barn.add(item, k), feeder = w.feeder.add(item, -k))
    }

    /**
     * The animal in [index] eats one portion from the feeder at [at]: its feed first, then its own
     * food. When it had been hungry before [at], that time is skipped, as with [feed].
     */
    private fun eatFromFeeder(world: FarmWorld, index: Int, at: Long): FarmWorld {
        val pen = world.pens[index]
        val meal = feederMealFor(world, pen) ?: return world
        val stopped = pen.fedUntil ?: at
        val since = if (pen.since <= stopped && stopped < at) pen.since + (at - stopped) else pen.since
        val fed = pen.copy(since = since, fedUntil = maxOf(stopped, at) + mealMinutes(pen.kind, meal) * MINUTE)
        return world.copy(pens = world.pens.replace(index, fed), feeder = world.feeder.add(meal, -1))
    }

    /**
     * The meals the animals had from the feeder up to [now]: each time a meal runs out, the animal
     * eats the next portion right then, so it never stops making its product while the feeder has
     * something for it. An animal with all its products waiting ([MAX_WAITING]) makes nothing more
     * and does not eat, so a farm left alone for days does not empty the feeder for nothing: it eats
     * once they are collected. The meals are taken in the order they came (the one that got hungry
     * first eats first), so it does not matter how long the farm was left alone. Without the
     * feeder, or with nothing in it for a hungry animal, nothing changes: that animal waits, as before.
     *
     * Anything put in the feeder feeds the animals already hungry at once (see [putInFeeder]), so a
     * meal here starts when the last one ran out, or when a full animal's products were collected.
     */
    fun autoFeed(world: FarmWorld, now: Long): FarmWorld {
        if (!hasFeeder(world) || world.feeder.isEmpty()) return world
        var w = world
        while (true) {
            val next = w.pens.indices.mapNotNull { i -> feederMealAt(w, w.pens[i], now)?.let { i to it } }.minByOrNull { it.second } ?: return w
            w = eatFromFeeder(w, next.first, next.second)
        }
    }

    /**
     * When [pen] eats its next meal from the feeder, if that is by [now]: when its last meal ran out,
     * or when its products were collected if it was full then. Null when it is fed, full, or the
     * feeder has nothing for it.
     */
    private fun feederMealAt(world: FarmWorld, pen: Pen, now: Long): Long? {
        val until = pen.fedUntil ?: return null
        val at = maxOf(until, pen.since)
        if (at > now || waiting(pen, at) >= MAX_WAITING || feederMealFor(world, pen) == null) return null
        return at
    }

    // Affection.

    /** Whole days [pen] has been on the farm at [now] (0 while unknown). */
    private fun daysOwned(pen: Pen, now: Long): Int = pen.adopted?.let { ((now - it).coerceAtLeast(0L) / DAY_MS).toInt() } ?: 0

    /**
     * How fond of the farm an animal is, from 1 to [MAX_HEARTS] hearts. Each pat that counted is
     * one point and each day owned is [FarmProgress.POINTS_PER_DAY]; every [POINTS_PER_HEART]
     * points give a heart. It only grows.
     */
    fun affection(pen: Pen, now: Long, perDay: Int = FarmProgress.POINTS_PER_DAY): Int =
        (1 + (pen.pats + daysOwned(pen, now) * perDay) / POINTS_PER_HEART).coerceIn(1, MAX_HEARTS)

    /** The affection of [pen] on this farm: a better pasture adds points for every day on the farm (see [pointsPerDay]). */
    fun affection(world: FarmWorld, pen: Pen, now: Long): Int = affection(pen, now, pointsPerDay(world))

    /** Whether a pat on [pen] at [now] counts: the first one, or one after the cooldown. */
    fun canPat(pen: Pen, now: Long): Boolean =
        pen.pats == 0 || pen.pats < MAX_HEARTS * POINTS_PER_HEART && now - pen.lastPat >= PAT_COOLDOWN_MINUTES * MINUTE

    /** A pat on the animal in [index]: it counts only once per cooldown. Nothing else changes, and nothing is ever lost. */
    fun pat(world: FarmWorld, index: Int, now: Long): FarmWorld {
        val pen = world.pens.getOrNull(index) ?: return world
        if (!canPat(pen, now)) return world
        return world.copy(pens = world.pens.replace(index, pen.copy(adopted = pen.adopted ?: now, pats = pen.pats + 1, lastPat = now)))
    }

    /** Old saves do not know when their animals came: from now on they count from [now]. */
    fun adoptUnknown(world: FarmWorld, now: Long): FarmWorld =
        if (world.pens.all { it.adopted != null }) world else world.copy(pens = world.pens.map { if (it.adopted == null) it.copy(adopted = now) else it })

    fun collect(world: FarmWorld, index: Int, now: Long): FarmWorld {
        val pen = world.pens.getOrNull(index) ?: return world
        val n = waiting(pen, now)
        if (n == 0) return world
        // A full animal starts afresh; otherwise the product in the making keeps its progress.
        val since = if (n >= MAX_WAITING) now else pen.since + n * pen.kind.periodMs
        return world.copy(pens = world.pens.replace(index, pen.copy(since = since)), barn = world.barn.add(pen.kind.item, n))
    }

    fun collectAll(world: FarmWorld, now: Long): FarmWorld = world.pens.indices.fold(world) { w, i -> collect(w, i, now) }

    fun waitingCount(world: FarmWorld, now: Long): Int = world.pens.sumOf { waiting(it, now) }

    // Buildings.

    fun isBuilt(world: FarmWorld, building: Building): Boolean = when (building) {
        Building.MILL -> world.mill != null
        Building.LAKE -> world.lake != null
        Building.NET -> world.lake?.net != null
    }

    /** Whether the farm has what [building] needs besides coins: its stars and, for the net, the lake. */
    fun isUnlocked(world: FarmWorld, building: Building): Boolean =
        world.stars >= building.stars && (!building.needsLake || world.lake != null)

    /** The buildings not built yet: the Build button lists them and goes away when none is left. */
    fun toBuild(world: FarmWorld): List<Building> = Building.entries.filter { !isBuilt(world, it) }

    /**
     * Everything the stars open, from the fewest stars to the most (at the same number: crops, then
     * animals, then buildings). Built from [Crop], [Animal] and [Building], so the numbers live in
     * one place. Wheat comes with the mill, so it is listed at the mill's stars.
     */
    fun achievements(): List<Achievement> = (
        Crop.entries.map { c ->
            if (c.needsMill) Achievement.ForCrop(c, maxOf(c.stars, Building.MILL.stars), Building.MILL) else Achievement.ForCrop(c, c.stars, null)
        } +
            Animal.entries.map { Achievement.ForAnimal(it) } +
            Building.entries.map { b -> Achievement.ForBuilding(b, if (b.needsLake) Building.LAKE else null) }
        ).sortedBy { it.stars }

    /** Stars still missing for [a] (0 when the farm has enough). */
    fun starsMissing(world: FarmWorld, a: Achievement): Int = (a.stars - world.stars).coerceAtLeast(0)

    /** The building [a] still waits for (the mill for wheat, the lake for the net), or null when there is none or it stands. */
    fun buildingMissing(world: FarmWorld, a: Achievement): Building? = a.needs?.takeIf { !isBuilt(world, it) }

    /**
     * Whether [a] is open to the farm now: enough stars, and the building it comes with (if any)
     * built. A building that already stands is open whatever the stars (an old farm keeps what it
     * built), and so is wheat once the mill stands.
     */
    fun isUnlocked(world: FarmWorld, a: Achievement): Boolean = when (a) {
        is Achievement.ForBuilding -> isBuilt(world, a.building) || starsMissing(world, a) == 0 && buildingMissing(world, a) == null
        is Achievement.ForCrop -> a.crop in unlocked(world)
        is Achievement.ForAnimal -> starsMissing(world, a) == 0
    }

    /** How many upgrade steps the mill has: each grinds one more at once and opens a bigger recipe. */
    val millSteps: Int get() = FarmUpgradeValues.MILL_MAX_AT_ONCE - FarmUpgradeValues.MILL_AT_ONCE

    /**
     * The awards of the mill's upgrades, in order (issue #111: "intercalar como conquista a cada aumento de
     * capacidade do moinho"): each step of the mill opens recipes with one more ingredient, from 2 to 5.
     */
    fun millAwards(): List<MillAward> = (1..millSteps).map { step -> MillAward(1 + step, step) }

    /** Whether the farm's mill is big enough for [award]: it stands and has had its step. */
    fun isUnlocked(world: FarmWorld, award: MillAward): Boolean = world.mill != null && recipeIngredients(world) >= award.ingredients

    /** Stars still missing for [building] (0 when the farm has enough). */
    fun starsMissing(world: FarmWorld, building: Building): Int = (building.stars - world.stars).coerceAtLeast(0)

    fun canBuild(world: FarmWorld, building: Building): Boolean =
        !isBuilt(world, building) && isUnlocked(world, building) && world.coins >= building.cost

    /** Builds [building] at [now]: the lake starts with a full bait tin, the net starts fishing. */
    fun build(world: FarmWorld, building: Building, now: Long): FarmWorld {
        if (!canBuild(world, building)) return world
        val paid = world.copy(coins = world.coins - building.cost)
        return when (building) {
            Building.MILL -> paid.copy(mill = Mill())
            Building.LAKE -> paid.copy(lake = Lake(baitMax(paid), now))
            Building.NET -> paid.copy(lake = paid.lake?.copy(net = now))
        }
    }

    // The mill.

    /** Jobs the mill has finished by [now], waiting to be collected. */
    fun millDone(world: FarmWorld, now: Long): Int = world.mill?.jobs?.count { it.end <= now } ?: 0

    /** What the mill has finished by [now], by item: what a tap on it brings to the barn. */
    fun millReady(world: FarmWorld, now: Long): Map<Item, Int> =
        world.mill?.jobs?.filter { it.end <= now }?.groupingBy { it.kind.output }?.eachCount() ?: emptyMap()

    /** Jobs in the queue, finished or not. */
    fun millJobs(world: FarmWorld): Int = world.mill?.jobs?.size ?: 0

    /**
     * The job being ground at [now] that finishes first (with one at a time, the first one not
     * finished), or null when the mill is idle.
     */
    fun millCurrent(world: FarmWorld, now: Long): MillJob? {
        val jobs = world.mill?.jobs ?: return null
        return jobs.filter { it.start <= now && it.end > now }.minByOrNull { it.end } ?: jobs.firstOrNull { it.end > now }
    }

    /** How many jobs are being ground at [now] (up to [millAtOnce]). */
    fun millGrinding(world: FarmWorld, now: Long): Int = world.mill?.jobs?.count { it.start <= now && it.end > now } ?: 0

    /**
     * Whether the sails turn: something is being ground at [now]. What bakes is in the oven (see
     * [ovenBaking]); a farm without the oven still turns the sails for it, as before (backlog item 32).
     */
    fun millWorking(world: FarmWorld, now: Long): Boolean =
        world.mill?.jobs?.any { (!it.kind.baked || !hasOven(world)) && it.start <= now && it.end > now } == true

    /** Whether the farm has its wood-fired oven, next to the mill (backlog item 32). */
    fun hasOven(world: FarmWorld): Boolean = world.mill != null && world.upgrades.oven > 0

    /** Whether [recipe] waits for the wood-fired oven: it is baked and the farm has no oven yet. */
    fun needsOven(world: FarmWorld, recipe: Recipe): Boolean = recipe.baked && !hasOven(world)

    /** Whether something is baking in the oven at [now]: its fire glows. */
    fun ovenBaking(world: FarmWorld, now: Long): Boolean =
        hasOven(world) && world.mill?.jobs?.any { it.kind.baked && it.start <= now && it.end > now } == true

    /** Share of the job being ground now, from 0 to 1 (0 when the mill is idle). */
    fun millProgress(world: FarmWorld, now: Long): Float {
        val job = millCurrent(world, now) ?: return 0f
        return ((now - job.start).coerceAtLeast(0L).toDouble() / job.kind.durationMs).coerceIn(0.0, 1.0).toFloat()
    }

    /** Milliseconds until the job being ground now is finished (0 when the mill is idle). */
    fun millRemainingMs(world: FarmWorld, now: Long): Long = millCurrent(world, now)?.let { (it.end - now).coerceAtLeast(0L) } ?: 0L

    /** What of the recipe's ingredients the barn lacks, by item (empty when it has everything). */
    fun missingItems(world: FarmWorld, recipe: Recipe): Map<Item, Int> =
        recipe.ingredients.mapValues { (item, n) -> (n - world.count(item)).coerceAtLeast(0) }.filterValues { it > 0 }

    /** How many of the recipe's ingredients the barn lacks in all (0 when it has enough). */
    fun missing(world: FarmWorld, recipe: Recipe): Int = missingItems(world, recipe).values.sum()

    /** Whether the farm knows [recipe]: the basic ones and the feeds always, a secret one once it was found. */
    fun isKnown(world: FarmWorld, recipe: Recipe): Boolean = recipe.kind != RecipeKind.SECRET || recipe.key in world.discovered

    /** Whether the mill is big enough for [recipe]: it mixes up to [recipeIngredients] different ingredients. */
    fun fitsMill(world: FarmWorld, recipe: Recipe): Boolean = recipe.size <= recipeIngredients(world)

    /** The recipes the mill's card lists with their ingredients: the basic ones, the feeds and the secret ones found. */
    fun knownRecipes(world: FarmWorld): List<Recipe> = Recipe.entries.filter { isKnown(world, it) }

    /** All the secret recipes, found or not (only how many there are is ever shown). */
    val secretRecipes: List<Recipe> get() = Recipe.entries.filter { it.kind == RecipeKind.SECRET }

    /** Whether the mill can take one more job now: it stands and its queue has room. */
    fun millHasRoom(world: FarmWorld): Boolean = world.mill != null && millJobs(world) < millQueue(world)

    fun canGrind(world: FarmWorld, recipe: Recipe): Boolean =
        millHasRoom(world) && isKnown(world, recipe) && !needsOven(world, recipe) && fitsMill(world, recipe) && missing(world, recipe) == 0

    /**
     * When a new job would start in a mill that grinds [atOnce] jobs at a time: now, if a place is
     * free, or else when the first place frees up. The places free up as the latest jobs end, so
     * the [atOnce]-th latest end among the jobs not finished is when one becomes free.
     */
    private fun nextStart(jobs: List<MillJob>, atOnce: Int, now: Long): Long {
        val ends = jobs.map { it.end }.filter { it > now }.sortedDescending()
        return if (ends.size < atOnce) now else maxOf(now, ends[atOnce - 1])
    }

    /**
     * The queue planned again for [atOnce] places (after a mill upgrade): what already started goes
     * on, and what waits starts as soon as a place is free, in the same order.
     */
    private fun replan(mill: Mill, atOnce: Int, now: Long): Mill {
        val (started, waiting) = mill.jobs.partition { it.start <= now }
        val jobs = started.toMutableList()
        for (job in waiting) jobs += job.copy(start = nextStart(jobs, atOnce, now))
        return mill.copy(jobs = jobs)
    }

    /**
     * Takes the ingredients from the barn and puts the recipe at the end of the queue. It starts
     * now if the mill has a free place (see [millAtOnce]), or when one frees up.
     */
    fun grind(world: FarmWorld, recipe: Recipe, now: Long): FarmWorld {
        val mill = world.mill ?: return world
        if (!canGrind(world, recipe)) return world
        return start(world, mill, recipe, now)
    }

    /** Takes [recipe]'s ingredients from the barn and queues it (the checks are done by the caller). */
    private fun start(world: FarmWorld, mill: Mill, recipe: Recipe, now: Long): FarmWorld {
        val begin = nextStart(mill.jobs, millAtOnce(world), now)
        val barn = recipe.ingredients.entries.fold(world.barn) { b, (item, n) -> b.add(item, -n) }
        return world.copy(barn = barn, mill = mill.copy(jobs = mill.jobs + MillJob(recipe.key, begin)))
    }

    /** The recipe whose ingredients are exactly [items] (null when no recipe uses that mix). */
    fun recipeFor(items: Set<Item>): Recipe? = if (items.isEmpty()) null else Recipe.entries.firstOrNull { it.ingredients.keys == items }

    /**
     * Tries a mix of [items] from the barn in the mill at [now], the way secret recipes are found.
     * When the mix is a recipe the barn has enough for, it starts like [grind] (and a secret recipe
     * is found and remembered). Anything else changes nothing and uses nothing: a mix that is no
     * recipe, a full queue, a mix bigger than the mill can take or ingredients the barn lacks.
     * A baked recipe without the oven uses nothing either, but a secret one is found all the same
     * and waits for the oven (backlog item 32). The result says which, without ever telling what a
     * secret recipe needs.
     */
    fun tryMix(world: FarmWorld, items: Set<Item>, now: Long): Pair<FarmWorld, MixResult> {
        val mill = world.mill ?: return world to MixResult.NoMill
        if (items.size > recipeIngredients(world)) return world to MixResult.TooMany
        if (items.any { world.count(it) <= 0 }) return world to MixResult.NoRecipe
        val match = recipeFor(items)
        if (match != null && needsOven(world, match) && missingItems(world, match).isEmpty()) {
            val found = !isKnown(world, match)
            return (if (found) world.copy(discovered = world.discovered + match.key) else world) to MixResult.NeedsOven(match, found)
        }
        if (!millHasRoom(world)) return world to MixResult.Full
        val recipe = match ?: return world to MixResult.NoRecipe
        val missing = missingItems(world, recipe)
        if (missing.isNotEmpty()) {
            // Only a recipe the farm already knows says what it lacks; a secret one stays secret.
            return world to if (isKnown(world, recipe)) MixResult.Missing(recipe, missing) else MixResult.NoRecipe
        }
        val found = !isKnown(world, recipe)
        val started = start(world, mill, recipe, now)
        return (if (found) started.copy(discovered = started.discovered + recipe.key) else started) to MixResult.Started(recipe, found)
    }

    /** Moves everything the mill has finished into the barn; what is still grinding goes on. */
    fun collectMill(world: FarmWorld, now: Long): FarmWorld {
        val mill = world.mill ?: return world
        val (done, rest) = mill.jobs.partition { it.end <= now }
        if (done.isEmpty()) return world
        return world.copy(barn = done.fold(world.barn) { barn, job -> barn.add(job.kind.output, 1) }, mill = mill.copy(jobs = rest))
    }

    // The lake: fishing with the rod.

    /** Baits in the tin of [lake] at [now], counting the ones that came back (one every [ms], up to [max]). */
    private fun baitsAt(lake: Lake, now: Long, max: Int, ms: Long): Int =
        if (lake.baits >= max) max else (lake.baits + (now - lake.baitSince).coerceAtLeast(0L) / ms).toInt().coerceAtMost(max)

    private fun baitsAt(world: FarmWorld, lake: Lake, now: Long): Int = baitsAt(lake, now, baitMax(world), baitMs(world))

    /** Baits ready at [now] (0 without a lake). */
    fun baits(world: FarmWorld, now: Long): Int = world.lake?.let { baitsAt(world, it, now) } ?: 0

    /** Milliseconds until the next bait comes back (0 with a full tin or no lake). */
    fun nextBaitMs(world: FarmWorld, now: Long): Long {
        val lake = world.lake ?: return 0L
        if (baitsAt(world, lake, now) >= baitMax(world)) return 0L
        val ms = baitMs(world)
        return ms - (now - lake.baitSince).coerceAtLeast(0L) % ms
    }

    /**
     * The tin with [n] baits at [now]. A full tin starts its clock afresh; otherwise the bait on
     * its way keeps its progress.
     */
    private fun withBaits(world: FarmWorld, lake: Lake, n: Int, now: Long): Lake {
        val max = baitMax(world)
        val ms = baitMs(world)
        val have = baitsAt(lake, now, max, ms)
        if (n >= max || have >= max) return lake.copy(baits = n.coerceAtMost(max), baitSince = now)
        val since = lake.baitSince + (have - lake.baits).coerceAtLeast(0) * ms
        return lake.copy(baits = n, baitSince = since)
    }

    fun canCast(world: FarmWorld, now: Long): Boolean = baits(world, now) > 0

    /** Picks a fish by its [Fish.weight]. */
    fun pickFish(random: Random): Fish {
        var r = random.nextInt(Fish.entries.sumOf { it.weight })
        for (fish in Fish.entries) {
            if (r < fish.weight) return fish
            r -= fish.weight
        }
        return Fish.LAMBARI
    }

    /**
     * Casts the rod at [now]: one bait goes, and a fish bites a few seconds later (between
     * [BITE_MIN_MS] and [BITE_MAX_MS], times [pace]). Null without a lake or without bait.
     */
    fun cast(world: FarmWorld, now: Long, random: Random, pace: Float = 1f): Pair<FarmWorld, Cast>? {
        val lake = world.lake ?: return null
        val n = baitsAt(world, lake, now)
        if (n <= 0) return null
        val wait = BITE_MIN_MS + random.nextLong(BITE_MAX_MS - BITE_MIN_MS + 1)
        val cast = Cast(now, now + (wait * pace).toLong(), pickFish(random))
        return world.copy(lake = withBaits(world, lake, n - 1, now)) to cast
    }

    /** Gives a bait back, when the card is closed before anything was caught. */
    fun returnBait(world: FarmWorld, now: Long): FarmWorld {
        val lake = world.lake ?: return world
        val n = baitsAt(world, lake, now)
        if (n >= baitMax(world)) return world
        return world.copy(lake = withBaits(world, lake, n + 1, now))
    }

    /** Milliseconds to pull once a fish bites, with the time [window] times longer. */
    fun pullWindowMs(window: Float = 1f): Long = (PULL_MS * window).toLong()

    /** Where the float is at [now]. */
    fun bobber(cast: Cast, now: Long, window: Float = 1f): Bobber = when {
        now < cast.biteAt -> Bobber.WAITING
        now <= cast.biteAt + pullWindowMs(window) -> Bobber.BITE
        else -> Bobber.GONE
    }

    /**
     * Pulls the line at [now]. While the fish bites, it goes to the barn and is returned; too
     * early or too late nothing changes and nothing is lost.
     */
    fun pull(world: FarmWorld, cast: Cast, now: Long, window: Float = 1f): Pair<FarmWorld, Fish?> {
        if (world.lake == null || bobber(cast, now, window) != Bobber.BITE) return world to null
        return world.copy(barn = world.barn.add(cast.fish.item, 1)) to cast.fish
    }

    // The lake: the net.

    /** Fish waiting in the net at [now], from 0 to [netMax]. */
    fun netWaiting(world: FarmWorld, now: Long): Int {
        val since = world.lake?.net ?: return 0
        return ((now - since).coerceAtLeast(0L) / netMs(world)).toInt().coerceIn(0, netMax(world))
    }

    /** Milliseconds until the net catches its next fish (0 when it is full or there is none). */
    fun netRemainingMs(world: FarmWorld, now: Long): Long {
        val since = world.lake?.net ?: return 0L
        if (netWaiting(world, now) >= netMax(world)) return 0L
        val ms = netMs(world)
        return ms - (now - since).coerceAtLeast(0L) % ms
    }

    /** Which fish the net caught at the moment [at]: chosen from the moment itself, so it never changes. */
    private fun netFish(at: Long): Fish = pickFish(Random(at))

    /** What the net holds at [now], by item. */
    fun netReady(world: FarmWorld, now: Long): Map<Item, Int> {
        val since = world.lake?.net ?: return emptyMap()
        val ms = netMs(world)
        return (1..netWaiting(world, now)).map { netFish(since + it * ms).item }.groupingBy { it }.eachCount()
    }

    /** Takes the net's fish to the barn; a full net starts afresh, otherwise the next fish keeps its progress. */
    fun collectNet(world: FarmWorld, now: Long): FarmWorld {
        val lake = world.lake ?: return world
        val since = lake.net ?: return world
        val n = netWaiting(world, now)
        if (n == 0) return world
        val barn = netReady(world, now).entries.fold(world.barn) { b, (item, k) -> b.add(item, k) }
        val next = if (n >= netMax(world)) now else since + n * netMs(world)
        return world.copy(barn = barn, lake = lake.copy(net = next))
    }

    // Upgrades (backlog item 26): what each level does. Level 0 is the farm as it was before.

    /** What a ripe bed gives: [YIELD], and one more per soil upgrade (up to three times as much). */
    fun yieldOf(world: FarmWorld): Int = YIELD + world.upgrades.soil

    /** How many beds the field may have: [MAX_PLOTS], and more with each field upgrade. */
    fun maxPlots(world: FarmWorld): Int = MAX_PLOTS + FarmUpgradeValues.BEDS_PER_STEP * world.upgrades.beds

    /** How many animals the paddock may have: [MAX_PENS], and more with each paddock upgrade. */
    fun maxPens(world: FarmWorld): Int = MAX_PENS + FarmUpgradeValues.PENS_PER_STEP * world.upgrades.pens

    /** Points of affection each day on the farm gives: a better pasture adds one per step. */
    fun pointsPerDay(world: FarmWorld): Int = FarmProgress.POINTS_PER_DAY + world.upgrades.pasture

    /** How many jobs the mill grinds at the same time. */
    fun millAtOnce(world: FarmWorld): Int = FarmUpgradeValues.MILL_AT_ONCE + world.upgrades.mill

    /** How many jobs the mill holds, finished or not: those it grinds at once and two more waiting. */
    fun millQueue(world: FarmWorld): Int = MILL_QUEUE + world.upgrades.mill

    /**
     * How many different ingredients a recipe of the mill may have. Each step of the mill brings a
     * step of the recipes with it, as an award: the feed takes two, and the secret recipes take
     * from one to five (backlog item 24).
     */
    fun recipeIngredients(world: FarmWorld): Int = 1 + world.upgrades.mill

    /** How many baits the lake's tin holds. */
    fun baitMax(world: FarmWorld): Int = BAITS + world.upgrades.baitTin

    /** Minutes for one bait to come back: [FarmUpgradeValues.BAIT_START_MINUTES], one less per speed upgrade. */
    fun baitMinutes(world: FarmWorld): Int =
        (FarmUpgradeValues.BAIT_START_MINUTES - world.upgrades.baitSpeed).coerceAtLeast(FarmUpgradeValues.BAIT_MIN_MINUTES)

    private fun baitMs(world: FarmWorld): Long = baitMinutes(world) * MINUTE

    /** How many lines can be in the water at once. */
    fun lines(world: FarmWorld): Int = (1 + world.upgrades.lines).coerceAtMost(FarmUpgradeValues.MAX_LINES)

    /** Minutes for the net to catch a fish: [NET_MINUTES], less with each speed upgrade. */
    fun netMinutes(world: FarmWorld): Int =
        (NET_MINUTES - FarmUpgradeValues.NET_SPEED_STEP * world.upgrades.netSpeed).coerceAtLeast(FarmUpgradeValues.NET_MIN_MINUTES)

    private fun netMs(world: FarmWorld): Long = netMinutes(world) * MINUTE

    /** How many fish the net keeps waiting. */
    fun netMax(world: FarmWorld): Int = MAX_WAITING + world.upgrades.netSize

    /**
     * Whether [track] shows up: its building stands (if it belongs to one) and the farm has the
     * stars it asks for. Stars are never spent.
     */
    fun isOpen(world: FarmWorld, track: UpgradeTrack): Boolean =
        world.stars >= track.price.stars && (track.needs == null || isBuilt(world, track.needs))

    /** Steps of [track] already bought: those whose levels the farm has. */
    fun stepsDone(world: FarmWorld, track: UpgradeTrack): Int = track.steps.count { world.upgrades.has(it) }

    /**
     * The next step of [track]: the first one in its order whose levels the farm does not have yet
     * (null once it is all done). A farm that already has part of a step (an old lake keeps its
     * bait speed) only gets what it still lacks from it.
     */
    fun nextStep(world: FarmWorld, track: UpgradeTrack): UpgradeStep? {
        val i = track.steps.indexOfFirst { !world.upgrades.has(it) }
        if (i < 0) return null
        val levels = track.steps[i]
        val changes = UpgradeKind.entries.filter { k -> levels[k]?.let { world.upgrades.level(k) < it } == true }
        return UpgradeStep(track, i, levels, changes, track.cost(i))
    }

    /** [world] as it will be once [step] is bought (without paying): to show what the step brings. */
    fun withStep(world: FarmWorld, step: UpgradeStep): FarmWorld = world.copy(upgrades = world.upgrades.with(step.levels))

    /** The value [kind] gives on [world]: what the upgrade list shows ("A bait every 30 min"). */
    fun upgradeValue(world: FarmWorld, kind: UpgradeKind): Int {
        val w = world
        return when (kind) {
            UpgradeKind.MILL_AT_ONCE -> millAtOnce(w)
            UpgradeKind.SOIL_YIELD -> yieldOf(w)
            UpgradeKind.MORE_BEDS -> maxPlots(w)
            UpgradeKind.PASTURE -> w.upgrades.pasture
            UpgradeKind.MORE_PENS -> maxPens(w)
            UpgradeKind.BAIT_SPEED -> baitMinutes(w)
            UpgradeKind.BAIT_TIN -> baitMax(w)
            UpgradeKind.LINES -> lines(w)
            UpgradeKind.NET_SPEED -> netMinutes(w)
            UpgradeKind.NET_SIZE -> netMax(w)
            UpgradeKind.OVEN -> if (w.upgrades.oven > 0) Recipe.entries.count { it.baked } else 0
            UpgradeKind.FEEDER -> feederPortions(w)
        }
    }

    /** Coins still missing for the next step of [track] (0 when the farm has enough or nothing is left). */
    fun upgradeCoinsMissing(world: FarmWorld, track: UpgradeTrack): Int =
        nextStep(world, track)?.let { (it.cost - world.coins).coerceAtLeast(0) } ?: 0

    fun canUpgrade(world: FarmWorld, track: UpgradeTrack): Boolean {
        val step = nextStep(world, track) ?: return false
        return isOpen(world, track) && world.coins >= step.cost
    }

    /**
     * Buys the next step of [track] at [now]. What is on its way keeps its progress: the bait
     * coming back and the jobs already grinding go on, and the mill plans what waits again with
     * its new places. Without the coins or the stars nothing changes and nothing is charged.
     */
    fun upgrade(world: FarmWorld, track: UpgradeTrack, now: Long): FarmWorld {
        if (!canUpgrade(world, track)) return world
        val step = nextStep(world, track) ?: return world
        // The tin as it is now, counted with the old speed, before the new one applies.
        val lake = world.lake?.let { withBaits(world, it, baitsAt(world, it, now), now) }
        val up = world.copy(coins = world.coins - step.cost, upgrades = world.upgrades.with(step.levels), lake = lake)
        val mill = up.mill?.let { replan(it, millAtOnce(up), now) }
        return up.copy(mill = mill)
    }

    /** The level of the look of [track] (backlog item 27): from 0 to [FarmUpgradeValues.TIERS], as its steps are bought. */
    fun tier(world: FarmWorld, track: UpgradeTrack): Int = stepsDone(world, track) * FarmUpgradeValues.TIERS / track.steps.size

    /**
     * The level every upgrade has reached (the lowest [tier]): the truck's look follows it (backlog
     * item 27). The oven (backlog item 32) and the feeder have a single step and no levels of their
     * own, so they are left out: a farm that had every upgrade before they came keeps its truck.
     */
    fun farmTier(world: FarmWorld): Int = UpgradeTrack.entries.filter { it != UpgradeTrack.OVEN && it != UpgradeTrack.FEEDER }.minOf { tier(world, it) }

    // Gathering everything at once.

    /**
     * Brings into the barn everything that is ready: every ripe bed, every animal's products,
     * what the mill has ground and the fish in the lake's net; then every hungry animal eats one
     * portion from the feeder (see [autoFeed]) or else from the barn (see [feed]), so what was just
     * harvested can feed it. Returns the new
     * farm and what entered the barn, by item. It costs [gatherAllCost]; without something to do
     * or enough coins nothing changes and nothing is charged (one by one is always free).
     */
    fun gatherAll(world: FarmWorld, now: Long): Pair<FarmWorld, Map<Item, Int>> {
        if (!canGatherAll(world, now)) return world to emptyMap()
        val taken = collectNet(collectMill(collectAll(harvestAll(world, now), now), now), now)
        val brought = Item.entries.mapNotNull { item ->
            val n = taken.count(item) - world.count(item)
            if (n > 0) item to n else null
        }.toMap()
        // An animal that waited with all its products eats from the feeder first, if it has something for it.
        val fed = feedAll(autoFeed(taken, now), now)
        return fed.copy(coins = fed.coins - gatherAllCost(world)) to brought
    }

    /** What "Collect all" costs: a base plus a little per bed and per animal, so a bigger farm pays more. */
    fun gatherAllCost(world: FarmWorld): Int = GATHER_ALL_BASE + GATHER_ALL_PER_PLOT * world.plots.size + GATHER_ALL_PER_PEN * world.pens.size

    /** Whether "Collect all" can be used now: something is ready and the coins cover [gatherAllCost]. */
    fun canGatherAll(world: FarmWorld, now: Long): Boolean = readyCount(world, now) > 0 && world.coins >= gatherAllCost(world)

    /**
     * How many things "Collect all" would do now: ripe beds, products waiting, jobs the mill
     * finished, fish in the net and hungry animals the barn (or what is being gathered) can feed.
     */
    fun readyCount(world: FarmWorld, now: Long): Int {
        val ready = ripeCount(world, now) + waitingCount(world, now) + millDone(world, now) + netWaiting(world, now)
        val toFeed = if (hungryCount(world, now) == 0) 0
        else feedableCount(collectNet(collectMill(collectAll(harvestAll(world, now), now), now), now), now)
        return ready + toFeed
    }

    // The market.

    fun sell(world: FarmWorld, item: Item, count: Int): FarmWorld {
        val n = count.coerceAtMost(world.count(item))
        if (n <= 0) return world
        return world.copy(coins = world.coins + n * item.price, barn = world.barn.add(item, -n))
    }

    // Orders.

    /**
     * Items the farm can make now, for the orders: unlocked crops, its animals' products, what its
     * mill grinds (the basic recipes: the feed is for the animals, and what the secret recipes make
     * is asked only from the second band of [FarmOrderBands], see [recipeProducts]) and the lake's fish.
     */
    fun available(world: FarmWorld): List<Item> =
        unlocked(world).map { it.item } + world.pens.map { it.kind.item }.distinct() +
            (if (world.mill != null) Recipe.entries.filter { it.kind == RecipeKind.BASIC }.map { it.output } else emptyList()) +
            if (world.lake != null) Fish.entries.map { it.item } else emptyList()

    /**
     * What the secret recipes already found make, once the mill stands: the orders may ask for them,
     * never for one not found yet, nor for a baked one before the farm has its oven.
     */
    fun recipeProducts(world: FarmWorld): List<Item> =
        if (world.mill == null) emptyList() else secretRecipes.filter { isKnown(world, it) && !needsOven(world, it) }.map { it.output }

    /**
     * The most of [item] an order may ask for: what the farm makes of it in one round. A whole
     * harvest of its beds for a crop, one full collection of its animals of that kind, the mill's
     * whole queue and a full bait tin (plus a full net) for fish. The orders never ask for less than
     * the first band of [FarmOrderBands] allows, as before.
     */
    fun orderLimit(world: FarmWorld, item: Item): Int {
        val crop = Crop.entries.firstOrNull { it.item == item }
        val animal = Animal.entries.firstOrNull { it.item == item }
        val recipe = Recipe.entries.firstOrNull { it.output == item }
        val fish = Fish.entries.firstOrNull { it.item == item }
        val round = when {
            crop != null -> world.plots.size * yieldOf(world)
            animal != null -> world.pens.count { it.kind == animal } * MAX_WAITING
            recipe != null -> millQueue(world)
            fish != null -> baitMax(world) + (if (world.lake?.net != null) netMax(world) else 0)
            else -> 0
        }
        val first = FarmOrderBands.BANDS.first()
        return maxOf(round, if (item.price >= FarmOrderBands.DEAR_PRICE) first.dearMax else first.cheapMax)
    }

    /**
     * The animals an order may ask for: kinds the farm has and has earned (with no special order
     * for them waiting), each up to what it has plus the free pens, never more than the paddock
     * holds. The hearts asked go at most one past its fondest animal of that kind, so they can be
     * reached with pats and days.
     */
    private fun animalChoices(world: FarmWorld): List<Pair<Animal, Int>> {
        val free = (maxPens(world) - world.pens.size).coerceAtLeast(0)
        return Animal.entries.filter { kind ->
            kind.stars <= world.stars && world.pens.any { it.kind == kind } && world.specials.none { it.kind == kind }
        }.map { kind -> kind to minOf(world.pens.count { it.kind == kind } + free, maxPens(world)) }
    }

    /** Tops the board up to [ORDERS] orders. [now] only sets how many hearts an order for animals may ask (see [newOrder]). */
    fun fillOrders(world: FarmWorld, now: Long = 0L): FarmWorld {
        var w = world
        while (w.orders.size < ORDERS) w = w.copy(orders = w.orders + newOrder(w, w.orderSerial, now), orderSerial = w.orderSerial + 1)
        return w
    }

    /**
     * A new order, from the band of [FarmOrderBands] the purse is in: some kinds of item the farm
     * can make, paying more than the market, or (from the second band) animals with a given
     * affection. The quantities grow with the band but never pass [orderLimit].
     */
    fun newOrder(world: FarmWorld, serial: Int, now: Long = 0L): Order {
        val random = Random(serial * 7919 + 17)
        val band = FarmOrderBands.bandFor(world.coins)
        if (band.animalOneIn > 0 && random.nextInt(band.animalOneIn) == 0) animalOrder(world, band, random, now)?.let { return it }
        val pool = (available(world) + (if (band.recipes) recipeProducts(world) else emptyList())).distinct().shuffled(random)
        val top = minOf(band.maxKinds, pool.size)
        val low = minOf(band.minKinds, top)
        val kinds = low + random.nextInt(top - low + 1)
        val items = pool.take(kinds).associate {
            val (lo, hi) = if (it.price >= FarmOrderBands.DEAR_PRICE) band.dearMin to band.dearMax else band.cheapMin to band.cheapMax
            it.key to (lo + random.nextInt(hi - lo + 1)).coerceAtMost(orderLimit(world, it))
        }
        val value = items.entries.sumOf { (k, n) -> (Item.fromKey(k)?.price ?: 0) * n }
        return Order(items, value + value / 2 + 5)
    }

    /** An order for animals the farm has (or can have) with a given affection, or null when there are none to ask for. */
    private fun animalOrder(world: FarmWorld, band: OrderBand, random: Random, now: Long): Order? {
        val choices = animalChoices(world)
        if (choices.isEmpty()) return null
        val (kind, most) = choices[random.nextInt(choices.size)]
        val count = 1 + random.nextInt(minOf(band.animalMax, most).coerceAtLeast(1))
        val best = world.pens.filter { it.kind == kind }.maxOf { affection(world, it, now) }
        val top = (best + 1).coerceIn(FarmOrderBands.ANIMAL_MIN_HEARTS, MAX_HEARTS)
        val hearts = FarmOrderBands.ANIMAL_MIN_HEARTS + random.nextInt(top - FarmOrderBands.ANIMAL_MIN_HEARTS + 1)
        return Order(emptyMap(), FarmOrderBands.animalCoins(kind, count, hearts), animal = kind.key, count = count, hearts = hearts)
    }

    /** The animals of [kind] with at least [hearts] the farm has at [now]. */
    fun fondAnimals(world: FarmWorld, kind: Animal, hearts: Int, now: Long): Int =
        world.pens.count { it.kind == kind && affection(world, it, now) >= hearts }

    /** Whether the barn has the items of [order] and, for an order of animals, the farm has them with their hearts at [now]. */
    fun canDeliver(world: FarmWorld, order: Order, now: Long): Boolean {
        if (!order.items.all { (k, n) -> (world.barn[k] ?: 0) >= n }) return false
        val kind = order.kind ?: return true
        return fondAnimals(world, kind, order.hearts, now) >= order.count
    }

    /**
     * Delivers the order in [index] for its coins and a star. An order for animals sells them,
     * like a special order: what they have ready goes to the barn first and their pens are freed
     * (the least fond go, so the best loved stay).
     */
    fun deliver(world: FarmWorld, index: Int, now: Long): FarmWorld {
        val order = world.orders.getOrNull(index) ?: return world
        if (!canDeliver(world, order, now)) return world
        var w = world
        order.kind?.let { kind ->
            val sold = penIndicesToSell(world, kind, order.hearts, order.count, now).toSet()
            w = sold.fold(w) { acc, i -> collect(acc, i, now) }
            w = w.copy(pens = w.pens.filterIndexed { i, _ -> i !in sold })
        }
        var barn = w.barn
        order.items.forEach { (k, n) -> Item.fromKey(k)?.let { barn = barn.add(it, -n) } }
        val after = w.copy(coins = w.coins + order.coins, stars = w.stars + 1, barn = barn, orders = w.orders.filterIndexed { i, _ -> i != index })
        return fillOrders(after, now)
    }

    // "Another order", with charges (backlog item 28).

    private const val SKIP_MS = SKIP_MINUTES * MINUTE

    /** "Another order" charges at [now]: the saved ones plus one every [SKIP_MINUTES] since [FarmWorld.skipSince], up to [SKIPS]. */
    fun skipsLeft(world: FarmWorld, now: Long): Int =
        if (world.skips >= SKIPS) SKIPS else (world.skips + (now - world.skipSince).coerceAtLeast(0L) / SKIP_MS).coerceAtMost(SKIPS.toLong()).toInt()

    /** Milliseconds until the next charge comes back (0 when they are all there). */
    fun nextSkipMs(world: FarmWorld, now: Long): Long {
        if (skipsLeft(world, now) >= SKIPS) return 0L
        return SKIP_MS - (now - world.skipSince).coerceAtLeast(0L) % SKIP_MS
    }

    fun canSkip(world: FarmWorld, now: Long): Boolean = skipsLeft(world, now) > 0

    /**
     * Swaps an order for another one, for one charge. With all charges there the clock starts
     * afresh; otherwise the charge on its way keeps its progress. Without a charge nothing changes.
     */
    fun skip(world: FarmWorld, index: Int, now: Long): FarmWorld {
        if (index !in world.orders.indices) return world
        val have = skipsLeft(world, now)
        if (have <= 0) return world
        val since = if (have >= SKIPS) now else world.skipSince + (have - world.skips).coerceAtLeast(0) * SKIP_MS
        val fresh = newOrder(world, world.orderSerial, now)
        return world.copy(orders = world.orders.replace(index, fresh), orderSerial = world.orderSerial + 1, skips = have - 1, skipSince = since)
    }

    // Special orders (from bringing an old farm up to date).

    /** The pens an order for [count] of [kind] with [hearts] would sell: the least fond first (the ones the person likes most stay). */
    private fun penIndicesToSell(world: FarmWorld, kind: Animal, hearts: Int, count: Int, now: Long): List<Int> =
        world.pens.indices.filter { world.pens[it].kind == kind && affection(world, world.pens[it], now) >= hearts }
            .sortedBy { affection(world, world.pens[it], now) }.take(count)

    private fun penIndicesToSell(world: FarmWorld, order: SpecialOrder, now: Long): List<Int> =
        penIndicesToSell(world, order.kind, order.hearts, order.count, now)

    /**
     * Whether the farm still has the animals [order] names, with its hearts. Animals only leave
     * through this very order, so it holds; if it ever did not, the order waits instead of paying
     * for animals that are not there.
     */
    fun canDeliver(world: FarmWorld, order: SpecialOrder, now: Long): Boolean =
        penIndicesToSell(world, order, now).size >= order.count

    /**
     * Delivers the special order in [index]: it sells the animals it lists. Whatever they have
     * ready goes to the barn first, their pens are freed, and then the coins and a star are paid.
     * Nothing else changes.
     */
    fun deliverSpecial(world: FarmWorld, index: Int, now: Long): FarmWorld {
        val order = world.specials.getOrNull(index) ?: return world
        if (!canDeliver(world, order, now)) return world
        val sold = penIndicesToSell(world, order, now).toSet()
        val collected = sold.fold(world) { w, i -> collect(w, i, now) }
        return collected.copy(
            coins = collected.coins + order.coins, stars = collected.stars + 1,
            pens = collected.pens.filterIndexed { i, _ -> i !in sold },
            specials = collected.specials.filterIndexed { i, _ -> i != index },
        )
    }

    /** What a special order for [count] of [animal] pays: like an order for that many of its product. */
    fun specialCoins(animal: Animal, count: Int): Int {
        val value = animal.item.price * count
        return value + value / 2 + 5
    }

    // Old saves.

    /** How affection was counted before [SAVE_VERSION] 1: a heart every 3 points, two points per day owned. */
    private const val V0_POINTS_PER_HEART = 3
    private const val V0_POINTS_PER_DAY = 2

    private fun v0Affection(pen: Pen, now: Long): Int =
        (1 + (pen.pats + daysOwned(pen, now) * V0_POINTS_PER_DAY) / V0_POINTS_PER_HEART).coerceIn(1, MAX_HEARTS)

    /**
     * Brings a farm saved by an older version up to [SAVE_VERSION]; a farm already there comes back
     * unchanged, so running it twice gives the same farm. Nothing the person has is taken away.
     */
    fun migrate(world: FarmWorld, now: Long): FarmWorld {
        var w = world
        if (w.version < 1) w = fromV0(w, now)
        if (w.version < 2) w = fromV1(w)
        if (w.version < 3) w = fromV2(w, now)
        return w
    }

    /**
     * Version 2 to 3 (feeding the animals, backlog item 24). Nothing is taken away: every animal
     * keeps its products, progress and hearts, and starts fed for [FarmFood.OLD_FARM_FED_MINUTES],
     * so nobody comes back to a farm that stopped. The mill's queue, the barn and the rest stay.
     */
    private fun fromV2(old: FarmWorld, now: Long): FarmWorld {
        val fedUntil = now + FarmFood.OLD_FARM_FED_MINUTES * MINUTE
        return old.copy(version = 3, pens = old.pens.map { if (it.fedUntil == null) it.copy(fedUntil = fedUntil) else it })
    }

    /**
     * Version 1 to 2 (the upgrades of backlog item 26). Every upgrade starts at level 0, which is
     * the farm as it was, except for one thing: a new lake now brings a bait back every
     * [FarmUpgradeValues.BAIT_START_MINUTES] minutes, so a farm that already had its lake keeps the
     * speed it had ([FarmUpgradeValues.OLD_LAKE_BAIT_MINUTES] minutes) as speed upgrades already
     * bought. Nothing else changes.
     */
    private fun fromV1(old: FarmWorld): FarmWorld {
        val speed = FarmUpgradeValues.BAIT_START_MINUTES - FarmUpgradeValues.OLD_LAKE_BAIT_MINUTES
        val upgrades = if (old.lake != null && old.upgrades.baitSpeed < speed) old.upgrades.copy(baitSpeed = speed) else old.upgrades
        return old.copy(version = 2, upgrades = upgrades)
    }

    /**
     * Version 0 to 1 (the longer progression of backlog item 22). The farm stays as it is: coins,
     * stars, barn, beds (even with a crop that now needs more stars), animals, mill, lake and net.
     * What the stars open follows the new table from now on, and what already stands stays. The
     * old orders go (they were made for the old table) and new ones come. Every animal keeps the
     * hearts it had. Each kind of animal the farm has but has not earned yet gets a special order.
     */
    private fun fromV0(old: FarmWorld, now: Long): FarmWorld {
        val pens = old.pens.map { pen ->
            val hearts = v0Affection(pen, now)
            val needed = (hearts - 1) * POINTS_PER_HEART - daysOwned(pen, now) * FarmProgress.POINTS_PER_DAY
            pen.copy(pats = maxOf(pen.pats, needed))
        }
        val specials = Animal.entries.filter { it.stars > old.stars }.mapNotNull { kind ->
            val mine = pens.filter { it.kind == kind }
            if (mine.isEmpty()) null else SpecialOrder(kind.key, mine.size, mine.minOf { affection(it, now) }, specialCoins(kind, mine.size))
        }
        return fillOrders(old.copy(version = 1, pens = pens, orders = emptyList(), specials = old.specials + specials), now)
    }

    /** A brand-new farm with its first orders on the board. */
    fun newFarm(): FarmWorld = fillOrders(FarmWorld(version = SAVE_VERSION))

    private fun <T> List<T>.replace(index: Int, value: T): List<T> = mapIndexed { i, v -> if (i == index) value else v }

    private fun Map<String, Int>.add(item: Item, n: Int): Map<String, Int> {
        val total = (this[item.key] ?: 0) + n
        return if (total <= 0) this - item.key else this + (item.key to total)
    }
}
