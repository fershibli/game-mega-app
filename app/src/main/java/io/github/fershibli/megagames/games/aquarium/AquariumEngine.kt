package io.github.fershibli.megagames.games.aquarium

import androidx.annotation.StringRes
import io.github.fershibli.megagames.R
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Key of the aquarium's file in the [io.github.fershibli.megagames.core.WorldStore]. Never change it. */
const val AQUARIUM_WORLD_KEY = "aquarium"

/** Where the time comes from. The screen uses the phone's clock; tests move time forward by hand. */
fun interface AquariumClock {
    fun now(): Long
}

val SystemAquariumClock = AquariumClock { System.currentTimeMillis() }

/**
 * The fish that can live in the aquarium, one of each kind. The [key] is saved, so it must never
 * change. [price] is in pearls (0: one of the first two fish). [speed] makes a kind swim a little
 * faster or slower than the others, and [depth] is the height it likes (0 the surface, 1 the sand).
 */
enum class FishKind(val key: String, @StringRes val label: Int, val price: Int, val speed: Float, val depth: Float) {
    GOLDFISH("goldfish", R.string.aquarium_fish_goldfish, 0, 1.0f, 0.34f),
    GUPPY("guppy", R.string.aquarium_fish_guppy, 0, 1.25f, 0.58f),
    NEON("neon", R.string.aquarium_fish_neon, 15, 1.4f, 0.72f),
    ANGEL("angel", R.string.aquarium_fish_angel, 25, 0.7f, 0.24f),
    CLOWN("clown", R.string.aquarium_fish_clown, 35, 1.1f, 0.48f),
    PUFFER("puffer", R.string.aquarium_fish_puffer, 45, 0.6f, 0.62f),
    ;

    companion object {
        fun fromKey(key: String?): FishKind? = entries.firstOrNull { it.key == key }
    }
}

/** Things to put on the sand, one of each. The [key] is saved. [price] is in pearls. */
enum class Decoration(val key: String, @StringRes val label: Int, val price: Int) {
    PLANT("plant", R.string.aquarium_deco_plant, 10),
    ROCKS("rocks", R.string.aquarium_deco_rocks, 10),
    SHELL("shell", R.string.aquarium_deco_shell, 15),
    CORAL("coral", R.string.aquarium_deco_coral, 20),
    CHEST("chest", R.string.aquarium_deco_chest, 30),
    CASTLE("castle", R.string.aquarium_deco_castle, 40),
    ;

    companion object {
        fun fromKey(key: String?): Decoration? = entries.firstOrNull { it.key == key }
    }
}

/**
 * The two things the aquarium needs. Each one slowly goes from full to [AquariumRules.FLOOR] in
 * [hoursToFloor] hours and never lower: the fish never get sick and nothing ever dies. Hungry fish
 * only swim a little slower, and a dirty glass only looks a little green.
 */
enum class Need(@StringRes val label: Int, val hoursToFloor: Int) {
    FOOD(R.string.aquarium_need_food, 12),
    CLEAN(R.string.aquarium_need_clean, 48),
    ;

    val msToFloor: Long get() = hoursToFloor * 3_600_000L
}

/**
 * The whole aquarium. There are no timers: for each need we keep the moment it was (or would have
 * been) completely cared for, and the bar is worked out from the time gone by since then, like the
 * pet's bars. [fish] and [decorations] are keys of [FishKind] and [Decoration]; a decoration in
 * [hidden] is kept but put away. An aquarium with no fish has never been opened.
 */
@Serializable
data class AquariumWorld(
    val fish: List<String> = emptyList(),
    val fedAt: Long = 0L,
    val cleanAt: Long = 0L,
    val pearls: Int = 0,
    val decorations: List<String> = emptyList(),
    val hidden: List<String> = emptyList(),
) {
    val started: Boolean get() = fish.isNotEmpty()

    /** The fish living here, in the order they arrived (unknown keys from a newer version are skipped). */
    val swimmers: List<FishKind> get() = fish.mapNotNull { FishKind.fromKey(it) }

    fun has(kind: FishKind): Boolean = kind.key in fish

    fun owns(decoration: Decoration): Boolean = decoration.key in decorations

    fun shows(decoration: Decoration): Boolean = owns(decoration) && decoration.key !in hidden

    fun caredAt(need: Need): Long = when (need) {
        Need.FOOD -> fedAt
        Need.CLEAN -> cleanAt
    }

    fun withCaredAt(need: Need, at: Long): AquariumWorld = when (need) {
        Need.FOOD -> copy(fedAt = at)
        Need.CLEAN -> copy(cleanAt = at)
    }
}

/** The rules of the aquarium: needs from timestamps, pearls, and what can be bought. Pure Kotlin. */
object AquariumRules {
    const val FLOOR = 20
    const val FULL = 100

    /** Food a pinch of flakes adds. */
    const val FEED_AMOUNT = 35

    /** Caring when a bar is at this level or lower finds pearls; caring for a full bar finds none. */
    const val REWARD_AT = 80
    const val FEED_PEARLS = 3
    const val CLEAN_PEARLS = 5

    /** Pearls to start with, enough for a first plant or some rocks. */
    const val START_PEARLS = 10

    /** The most pearls kept: the count never reaches four digits. */
    const val MAX_PEARLS = 999

    /** The first aquarium: a goldfish and a guppy, a plant, a little hungry so there is something to do. */
    fun start(now: Long): AquariumWorld = AquariumWorld(
        fish = listOf(FishKind.GOLDFISH.key, FishKind.GUPPY.key),
        fedAt = caredAtFor(Need.FOOD, 60.0, now),
        cleanAt = caredAtFor(Need.CLEAN, 85.0, now),
        pearls = START_PEARLS,
        decorations = listOf(Decoration.PLANT.key),
    )

    /** Level of a need cared for at [caredAt], seen at [now], from 20 to 100. */
    fun levelAt(need: Need, caredAt: Long, now: Long): Double {
        val elapsed = (now - caredAt).coerceAtLeast(0L)
        val drop = elapsed.toDouble() * (FULL - FLOOR) / need.msToFloor
        return (FULL - drop).coerceIn(FLOOR.toDouble(), FULL.toDouble())
    }

    /** Moment a need would have been full to be at [level] at [now]. */
    private fun caredAtFor(need: Need, level: Double, now: Long): Long =
        now - ((FULL - level) * need.msToFloor / (FULL - FLOOR)).roundToLong()

    private fun exact(world: AquariumWorld, need: Need, now: Long): Double = levelAt(need, world.caredAt(need), now)

    /** Percentage shown on the bar of [need], always between 20 and 100. */
    fun level(world: AquariumWorld, need: Need, now: Long): Int = exact(world, need, now).roundToInt().coerceIn(FLOOR, FULL)

    /** The need that most wants attention, when one is low (40 % or less). */
    fun lowest(world: AquariumWorld, now: Long): Need? =
        Need.entries.map { it to level(world, it, now) }.filter { it.second <= 40 }.minByOrNull { it.second }?.first

    private fun raise(world: AquariumWorld, need: Need, amount: Int, now: Long): AquariumWorld {
        val target = (exact(world, need, now) + amount).coerceIn(FLOOR.toDouble(), FULL.toDouble())
        return world.withCaredAt(need, caredAtFor(need, target, now))
    }

    private fun addPearls(world: AquariumWorld, amount: Int) = world.copy(pearls = (world.pearls + amount).coerceIn(0, MAX_PEARLS))

    /** A pinch of flakes. Feeding hungry fish finds [FEED_PEARLS] pearls in the sand. */
    fun feed(world: AquariumWorld, now: Long): AquariumWorld {
        val reward = if (level(world, Need.FOOD, now) <= REWARD_AT) FEED_PEARLS else 0
        return addPearls(raise(world, Need.FOOD, FEED_AMOUNT, now), reward)
    }

    /** Wipes the glass and freshens the water. A dirty glass gives [CLEAN_PEARLS] pearls. */
    fun clean(world: AquariumWorld, now: Long): AquariumWorld {
        val reward = if (level(world, Need.CLEAN, now) <= REWARD_AT) CLEAN_PEARLS else 0
        return addPearls(raise(world, Need.CLEAN, FULL, now), reward)
    }

    fun canBuy(world: AquariumWorld, kind: FishKind): Boolean = !world.has(kind) && world.pearls >= kind.price

    fun canBuy(world: AquariumWorld, decoration: Decoration): Boolean = !world.owns(decoration) && world.pearls >= decoration.price

    /** A new fish joins the others (nothing changes when it can't be bought). */
    fun buy(world: AquariumWorld, kind: FishKind): AquariumWorld =
        if (!canBuy(world, kind)) world else world.copy(fish = world.fish + kind.key, pearls = world.pearls - kind.price)

    /** A new decoration goes on the sand, shown (nothing changes when it can't be bought). */
    fun buy(world: AquariumWorld, decoration: Decoration): AquariumWorld =
        if (!canBuy(world, decoration)) world
        else world.copy(decorations = world.decorations + decoration.key, hidden = world.hidden - decoration.key, pearls = world.pearls - decoration.price)

    /** Shows a decoration that was put away, or puts away one that is shown. Nothing is ever sold back. */
    fun toggle(world: AquariumWorld, decoration: Decoration): AquariumWorld = when {
        !world.owns(decoration) -> world
        decoration.key in world.hidden -> world.copy(hidden = world.hidden - decoration.key)
        else -> world.copy(hidden = world.hidden + decoration.key)
    }
}
