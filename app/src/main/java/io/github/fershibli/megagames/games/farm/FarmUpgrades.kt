package io.github.fershibli.megagames.games.farm

import androidx.annotation.StringRes
import io.github.fershibli.megagames.R
import kotlinx.serialization.Serializable
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * The upgrades of the farm, in one place (backlog item 26): what each step changes, how far each
 * one goes and what it costs. Stars are never spent: every upgrade costs coins, and a few only show
 * up once the farm has some stars, like the awards. The values are a suggestion for the product
 * owner to review; the table in the backlog item and in "Learn to play" comes from them.
 */
object FarmUpgradeValues {
    /** Mill: grinds this many jobs at once at level 0, one more per step, up to [MILL_MAX_AT_ONCE]. */
    const val MILL_AT_ONCE = 1
    const val MILL_MAX_AT_ONCE = 5

    /** Soil: each ripe bed gives one more per step, up to three times [FarmRules.YIELD]. */
    const val SOIL_MAX_YIELD = 3 * FarmRules.YIELD

    /** More beds: each step lets the field grow by [BEDS_PER_STEP] beds, [BEDS_STEPS] times. */
    const val BEDS_PER_STEP = 2
    const val BEDS_STEPS = 3

    /** Pasture quality: each step adds one point of affection per day on the farm, [PASTURE_STEPS] times. */
    const val PASTURE_STEPS = 3

    /** Bigger paddock: each step makes room for [PENS_PER_STEP] more animal, [PENS_STEPS] times. */
    const val PENS_PER_STEP = 1
    const val PENS_STEPS = 3

    /** Lake: a bait comes back every [BAIT_START_MINUTES] at first, and every [BAIT_MIN_MINUTES] at the last step. */
    const val BAIT_START_MINUTES = 30
    const val BAIT_MIN_MINUTES = 5

    /** Lake: the tin holds up to [MAX_BAITS] at the last step (it starts with [FarmRules.BAITS]). */
    const val MAX_BAITS = 30

    /** Lake: up to this many rods in the water at once. */
    const val MAX_LINES = 4

    /**
     * The lake's steps, as what the lake has once each one is bought: a bait every so many minutes,
     * baits in the tin and rods. Each step is a little faster and holds a few more baits; the
     * second, third and fourth rods come with the 2nd, 5th and 8th steps.
     */
    class LakeStep(val minutes: Int, val baits: Int, val rods: Int)

    val LAKE_STEPS = listOf(
        LakeStep(26, 7, 1),
        LakeStep(22, 10, 2),
        LakeStep(19, 13, 2),
        LakeStep(16, 16, 2),
        LakeStep(13, 19, 3),
        LakeStep(11, 22, 3),
        LakeStep(9, 25, 3),
        LakeStep(7, 28, 4),
        LakeStep(BAIT_MIN_MINUTES, MAX_BAITS, MAX_LINES),
    )

    /** Net: a fish every [FarmRules.NET_MINUTES], [NET_SPEED_STEP] minutes less per step, down to [NET_MIN_MINUTES]. */
    const val NET_SPEED_STEP = 5
    const val NET_MIN_MINUTES = 5

    /** Net: keeps up to [NET_MAX_WAITING] fish (one more than [FarmRules.MAX_WAITING]). */
    const val NET_MAX_WAITING = 4

    /** A farm that had a lake before the upgrades keeps the bait speed it had: one every this many minutes. */
    const val OLD_LAKE_BAIT_MINUTES = 10

    /**
     * Prices: the first step of each upgrade costs [Price.first] coins and each next one about
     * [Price.growthPercent] percent more, rounded to a round number (never one with "1000" in it).
     * [Price.stars] is how many stars the upgrade needs to show up (only coins are ever spent).
     */
    class Price(val first: Int, val growthPercent: Int, val stars: Int = 0)

    val SOIL_PRICE = Price(first = 1_500, growthPercent = 150, stars = FarmProgress.SHEEP_STARS)
    val BEDS_PRICE = Price(first = 3_000, growthPercent = 150, stars = FarmProgress.STRAWBERRY_STARS)
    val PASTURE_PRICE = Price(first = 1_200, growthPercent = 150, stars = FarmProgress.SHEEP_STARS)
    val PENS_PRICE = Price(first = 4_000, growthPercent = 150, stars = FarmProgress.STRAWBERRY_STARS)
    val MILL_PRICE = Price(first = 5_000, growthPercent = 100)
    val LAKE_PRICE = Price(first = 5_000, growthPercent = 52)
    val NET_PRICE = Price(first = 20_000, growthPercent = 60)

    /**
     * The wood-fired oven next to the mill (backlog item 32): one step, once the mill stands. Its
     * price is a placeholder for the product owners to choose (see the table in the pull request).
     */
    val OVEN_PRICE = Price(first = 3_000, growthPercent = 0)

    /**
     * The automatic feeder in the paddock: one step, shown once the farm has the stars of the sheep
     * (its third animal, when feeding them one by one starts to take time). Its price and stars are
     * placeholders for the product owners to choose (see the table in the pull request).
     */
    val FEEDER_PRICE = Price(first = 1_500, growthPercent = 0, stars = FarmProgress.SHEEP_STARS)

    /** How many portions the feeder holds in all, whatever they are (crops and feed together). */
    const val FEEDER_PORTIONS = 30

    /** How many steps make one level of the scene's look (backlog item 27): every upgrade goes through the same [TIERS] levels. */
    const val TIERS = 4
}

/** What one step of an upgrade changes. Its level is saved in [FarmUpgrades]. */
enum class UpgradeKind(@StringRes val label: Int, @StringRes val value: Int) {
    MILL_AT_ONCE(R.string.farm_up_mill, R.string.farm_up_mill_value),
    SOIL_YIELD(R.string.farm_up_soil, R.string.farm_up_soil_value),
    MORE_BEDS(R.string.farm_up_beds, R.string.farm_up_beds_value),
    PASTURE(R.string.farm_up_pasture, R.string.farm_up_pasture_value),
    MORE_PENS(R.string.farm_up_pens, R.string.farm_up_pens_value),
    BAIT_SPEED(R.string.farm_up_bait_speed, R.string.farm_up_bait_speed_value),
    BAIT_TIN(R.string.farm_up_bait_tin, R.string.farm_up_bait_tin_value),
    LINES(R.string.farm_up_lines, R.string.farm_up_lines_value),
    NET_SPEED(R.string.farm_up_net_speed, R.string.farm_up_net_speed_value),
    NET_SIZE(R.string.farm_up_net_size, R.string.farm_up_net_size_value),
    OVEN(R.string.farm_up_oven, R.string.farm_up_oven_value),
    FEEDER(R.string.farm_up_feeder, R.string.farm_up_feeder_value),
}

/**
 * One upgrade of the farm: its [steps] in the order they are bought and its [price]. Each step says
 * the level each kind it touches has once it is bought (a lake step makes the bait faster, the tin
 * bigger and sometimes adds a rod; the net takes turns between faster and bigger). [needs] is the
 * building it belongs to, if any; it shows up once that building stands (and the farm has
 * [FarmUpgradeValues.Price.stars]). The [key] is only for tags and is never saved.
 */
enum class UpgradeTrack(val key: String, @StringRes val label: Int, val steps: List<Map<UpgradeKind, Int>>, val price: FarmUpgradeValues.Price, val needs: Building? = null) {
    SOIL("soil", R.string.farm_up_track_soil, oneKind(UpgradeKind.SOIL_YIELD, FarmUpgradeValues.SOIL_MAX_YIELD - FarmRules.YIELD), FarmUpgradeValues.SOIL_PRICE),
    BEDS("beds", R.string.farm_up_track_beds, oneKind(UpgradeKind.MORE_BEDS, FarmUpgradeValues.BEDS_STEPS), FarmUpgradeValues.BEDS_PRICE),
    PASTURE("pasture", R.string.farm_up_track_pasture, oneKind(UpgradeKind.PASTURE, FarmUpgradeValues.PASTURE_STEPS), FarmUpgradeValues.PASTURE_PRICE),
    PENS("pens", R.string.farm_up_track_pens, oneKind(UpgradeKind.MORE_PENS, FarmUpgradeValues.PENS_STEPS), FarmUpgradeValues.PENS_PRICE),
    /** The automatic feeder in the paddock: one step, and the hungry animals eat by themselves from what the person puts in it. */
    FEEDER("feeder", R.string.farm_up_track_feeder, oneKind(UpgradeKind.FEEDER, 1), FarmUpgradeValues.FEEDER_PRICE),
    MILL("mill", R.string.farm_building_mill, oneKind(UpgradeKind.MILL_AT_ONCE, FarmUpgradeValues.MILL_MAX_AT_ONCE - FarmUpgradeValues.MILL_AT_ONCE), FarmUpgradeValues.MILL_PRICE, Building.MILL),
    /** The wood-fired oven next to the mill (backlog item 32): one step, and the baked recipes can be made. */
    OVEN("oven", R.string.farm_up_track_oven, oneKind(UpgradeKind.OVEN, 1), FarmUpgradeValues.OVEN_PRICE, Building.MILL),
    LAKE("lake", R.string.farm_building_lake, lakeSteps(), FarmUpgradeValues.LAKE_PRICE, Building.LAKE),
    NET("net", R.string.farm_building_net, netSteps(), FarmUpgradeValues.NET_PRICE, Building.NET),
    ;

    /** What step [index] (from 0) costs. */
    fun cost(index: Int): Int = roundPrice(price.first * (1 + price.growthPercent / 100.0).pow(index))

    companion object {
        fun fromKey(key: String?): UpgradeTrack? = entries.firstOrNull { it.key == key }
    }
}

/** [n] steps of one [kind], one level each. */
private fun oneKind(kind: UpgradeKind, n: Int): List<Map<UpgradeKind, Int>> = (1..n).map { mapOf(kind to it) }

/** The lake's steps from [FarmUpgradeValues.LAKE_STEPS], as levels: minutes saved, baits added and rods added. */
private fun lakeSteps(): List<Map<UpgradeKind, Int>> = FarmUpgradeValues.LAKE_STEPS.map {
    mapOf(
        UpgradeKind.BAIT_SPEED to FarmUpgradeValues.BAIT_START_MINUTES - it.minutes,
        UpgradeKind.BAIT_TIN to it.baits - FarmRules.BAITS,
        UpgradeKind.LINES to it.rods - 1,
    )
}

/** The net takes turns between faster and bigger while both have room; then only faster. */
private fun netSteps(): List<Map<UpgradeKind, Int>> {
    val speed = (FarmRules.NET_MINUTES - FarmUpgradeValues.NET_MIN_MINUTES) / FarmUpgradeValues.NET_SPEED_STEP
    val size = FarmUpgradeValues.NET_MAX_WAITING - FarmRules.MAX_WAITING
    return buildList {
        var s = 0
        var q = 0
        while (s < speed || q < size) {
            if (s < speed) { s++; add(mapOf(UpgradeKind.NET_SPEED to s)) }
            if (q < size) { q++; add(mapOf(UpgradeKind.NET_SIZE to q)) }
        }
    }
}

/**
 * A price made round: to 5 coins under 100, to 10 under 500, to 50 under 5 000, to 100 under
 * 50 000 and to 500 above, and never a number with "1000" in it (the app never shows that number).
 */
fun roundPrice(raw: Double): Int {
    val step = when {
        raw < 100 -> 5
        raw < 500 -> 10
        raw < 5_000 -> 50
        raw < 50_000 -> 100
        else -> 500
    }
    var price = maxOf(step, (raw / step).roundToInt() * step)
    while (price.toString().contains("1000")) price += step
    return price
}

/**
 * How far each upgrade went: one level per step bought, 0 for a farm that never bought any (it
 * behaves as before the upgrades). These names are saved: never change them.
 */
@Serializable
data class FarmUpgrades(
    /** Mill steps: it grinds [FarmUpgradeValues.MILL_AT_ONCE] + this many at once. */
    val mill: Int = 0,
    /** Soil steps: each ripe bed gives [FarmRules.YIELD] + this many. */
    val soil: Int = 0,
    /** Field steps: [FarmUpgradeValues.BEDS_PER_STEP] more beds each. */
    val beds: Int = 0,
    /** Pasture quality steps: one more point of affection per day each. */
    val pasture: Int = 0,
    /** Paddock steps: [FarmUpgradeValues.PENS_PER_STEP] more animal each. */
    val pens: Int = 0,
    /** Bait speed steps: a bait comes back one minute sooner each. */
    val baitSpeed: Int = 0,
    /** Bait tin steps: one more bait each. */
    val baitTin: Int = 0,
    /** Line steps: one more line in the water at once each. */
    val lines: Int = 0,
    /** Net speed steps: [FarmUpgradeValues.NET_SPEED_STEP] minutes less each. */
    val netSpeed: Int = 0,
    /** Net size steps: one more fish kept each. */
    val netSize: Int = 0,
    /** The wood-fired oven next to the mill: 1 once it is built (backlog item 32). */
    val oven: Int = 0,
    /** The automatic feeder in the paddock: 1 once it is built. */
    val feeder: Int = 0,
) {
    fun level(kind: UpgradeKind): Int = when (kind) {
        UpgradeKind.MILL_AT_ONCE -> mill
        UpgradeKind.SOIL_YIELD -> soil
        UpgradeKind.MORE_BEDS -> beds
        UpgradeKind.PASTURE -> pasture
        UpgradeKind.MORE_PENS -> pens
        UpgradeKind.BAIT_SPEED -> baitSpeed
        UpgradeKind.BAIT_TIN -> baitTin
        UpgradeKind.LINES -> lines
        UpgradeKind.NET_SPEED -> netSpeed
        UpgradeKind.NET_SIZE -> netSize
        UpgradeKind.OVEN -> oven
        UpgradeKind.FEEDER -> feeder
    }

    /** The same upgrades with [kind] at [level] at least (a level never goes down). */
    fun atLeast(kind: UpgradeKind, level: Int): FarmUpgrades {
        val n = maxOf(level(kind), level)
        return when (kind) {
            UpgradeKind.MILL_AT_ONCE -> copy(mill = n)
            UpgradeKind.SOIL_YIELD -> copy(soil = n)
            UpgradeKind.MORE_BEDS -> copy(beds = n)
            UpgradeKind.PASTURE -> copy(pasture = n)
            UpgradeKind.MORE_PENS -> copy(pens = n)
            UpgradeKind.BAIT_SPEED -> copy(baitSpeed = n)
            UpgradeKind.BAIT_TIN -> copy(baitTin = n)
            UpgradeKind.LINES -> copy(lines = n)
            UpgradeKind.NET_SPEED -> copy(netSpeed = n)
            UpgradeKind.NET_SIZE -> copy(netSize = n)
            UpgradeKind.OVEN -> copy(oven = n)
            UpgradeKind.FEEDER -> copy(feeder = n)
        }
    }

    /** The same upgrades with every level of [step] reached. */
    fun with(step: Map<UpgradeKind, Int>): FarmUpgrades = step.entries.fold(this) { u, (k, n) -> u.atLeast(k, n) }

    /** Whether every level of [step] is reached. */
    fun has(step: Map<UpgradeKind, Int>): Boolean = step.all { (k, n) -> level(k) >= n }
}

/**
 * The next step of an upgrade: its place in the track, the levels it brings ([levels]), the kinds
 * it actually changes on this farm ([changes], in a fixed order) and its price.
 */
data class UpgradeStep(val track: UpgradeTrack, val index: Int, val levels: Map<UpgradeKind, Int>, val changes: List<UpgradeKind>, val cost: Int) {
    /** The first kind it changes (the only one, for most upgrades). */
    val kind: UpgradeKind get() = changes.first()
}
