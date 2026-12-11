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

    /** Lake: a bait comes back every [BAIT_START_MINUTES] at first, one minute less per step, down to [BAIT_MIN_MINUTES]. */
    const val BAIT_START_MINUTES = 30
    const val BAIT_MIN_MINUTES = 5

    /** Lake: the tin holds one more bait per step, taking turns with the speed, as many times as the speed steps. */
    const val BAIT_TIN_STEPS = BAIT_START_MINUTES - BAIT_MIN_MINUTES

    /** Lake: up to this many lines in the water at once; one more after each [LINE_EVERY_PAIRS] pairs of speed and tin. */
    const val MAX_LINES = 4
    const val LINE_EVERY_PAIRS = 6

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
    val LAKE_PRICE = Price(first = 400, growthPercent = 9)
    val NET_PRICE = Price(first = 20_000, growthPercent = 60)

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
}

/**
 * One upgrade of the farm: its [steps] in the order they are bought (the lake and the net take
 * turns between two kinds) and its [price]. [needs] is the building it belongs to, if any; it shows
 * up once that building stands (and the farm has [FarmUpgradeValues.Price.stars]). The [key] is
 * only for tags and is never saved.
 */
enum class UpgradeTrack(val key: String, @StringRes val label: Int, val steps: List<UpgradeKind>, val price: FarmUpgradeValues.Price, val needs: Building? = null) {
    SOIL("soil", R.string.farm_up_track_soil, List(FarmUpgradeValues.SOIL_MAX_YIELD - FarmRules.YIELD) { UpgradeKind.SOIL_YIELD }, FarmUpgradeValues.SOIL_PRICE),
    BEDS("beds", R.string.farm_up_track_beds, List(FarmUpgradeValues.BEDS_STEPS) { UpgradeKind.MORE_BEDS }, FarmUpgradeValues.BEDS_PRICE),
    PASTURE("pasture", R.string.farm_up_track_pasture, List(FarmUpgradeValues.PASTURE_STEPS) { UpgradeKind.PASTURE }, FarmUpgradeValues.PASTURE_PRICE),
    PENS("pens", R.string.farm_up_track_pens, List(FarmUpgradeValues.PENS_STEPS) { UpgradeKind.MORE_PENS }, FarmUpgradeValues.PENS_PRICE),
    MILL("mill", R.string.farm_building_mill, List(FarmUpgradeValues.MILL_MAX_AT_ONCE - FarmUpgradeValues.MILL_AT_ONCE) { UpgradeKind.MILL_AT_ONCE }, FarmUpgradeValues.MILL_PRICE, Building.MILL),
    LAKE("lake", R.string.farm_building_lake, lakeSteps(), FarmUpgradeValues.LAKE_PRICE, Building.LAKE),
    NET("net", R.string.farm_building_net, netSteps(), FarmUpgradeValues.NET_PRICE, Building.NET),
    ;

    /** What step [index] (from 0) costs. */
    fun cost(index: Int): Int = roundPrice(price.first * (1 + price.growthPercent / 100.0).pow(index))

    companion object {
        fun fromKey(key: String?): UpgradeTrack? = entries.firstOrNull { it.key == key }
    }
}

/** The lake takes turns: a faster bait, then one more in the tin; every few pairs, one more line. */
private fun lakeSteps(): List<UpgradeKind> = buildList {
    val linesToAdd = FarmUpgradeValues.MAX_LINES - 1
    for (pair in 1..FarmUpgradeValues.BAIT_TIN_STEPS) {
        add(UpgradeKind.BAIT_SPEED)
        add(UpgradeKind.BAIT_TIN)
        if (pair % FarmUpgradeValues.LINE_EVERY_PAIRS == 0 && pair / FarmUpgradeValues.LINE_EVERY_PAIRS <= linesToAdd) add(UpgradeKind.LINES)
    }
}

/** The net takes turns between faster and bigger while both have room; then only faster. */
private fun netSteps(): List<UpgradeKind> {
    val speed = (FarmRules.NET_MINUTES - FarmUpgradeValues.NET_MIN_MINUTES) / FarmUpgradeValues.NET_SPEED_STEP
    val size = FarmUpgradeValues.NET_MAX_WAITING - FarmRules.MAX_WAITING
    return buildList {
        var s = 0
        var q = 0
        while (s < speed || q < size) {
            if (s < speed) { add(UpgradeKind.NET_SPEED); s++ }
            if (q < size) { add(UpgradeKind.NET_SIZE); q++ }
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
    }

    /** The same upgrades with one more step of [kind]. */
    fun plus(kind: UpgradeKind): FarmUpgrades = when (kind) {
        UpgradeKind.MILL_AT_ONCE -> copy(mill = mill + 1)
        UpgradeKind.SOIL_YIELD -> copy(soil = soil + 1)
        UpgradeKind.MORE_BEDS -> copy(beds = beds + 1)
        UpgradeKind.PASTURE -> copy(pasture = pasture + 1)
        UpgradeKind.MORE_PENS -> copy(pens = pens + 1)
        UpgradeKind.BAIT_SPEED -> copy(baitSpeed = baitSpeed + 1)
        UpgradeKind.BAIT_TIN -> copy(baitTin = baitTin + 1)
        UpgradeKind.LINES -> copy(lines = lines + 1)
        UpgradeKind.NET_SPEED -> copy(netSpeed = netSpeed + 1)
        UpgradeKind.NET_SIZE -> copy(netSize = netSize + 1)
    }
}

/** The next step of an upgrade: its place in the track, what it changes and its price. */
data class UpgradeStep(val track: UpgradeTrack, val index: Int, val kind: UpgradeKind, val cost: Int)
