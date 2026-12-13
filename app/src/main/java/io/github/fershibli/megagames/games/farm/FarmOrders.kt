package io.github.fershibli.megagames.games.farm

/**
 * One band of the orders' table (backlog item 28): what the neighbours ask once the purse holds at
 * least [fromCoins] coins.
 *
 * - [minKinds] to [maxKinds] different things in one order.
 * - [cheapMin] to [cheapMax] of each cheap thing (worth less than [FarmOrderBands.DEAR_PRICE]),
 *   and [dearMin] to [dearMax] of each dear one. Never more than the farm makes in one round
 *   (see [FarmRules.orderLimit]).
 * - [animalOneIn]: one order in this many asks for animals with a given affection (0: never), up
 *   to [animalMax] of them.
 * - [recipes]: whether the orders may ask for what the secret recipes already found make.
 */
data class OrderBand(
    val fromCoins: Int,
    val minKinds: Int,
    val maxKinds: Int,
    val cheapMin: Int,
    val cheapMax: Int,
    val dearMin: Int,
    val dearMax: Int,
    val animalOneIn: Int,
    val animalMax: Int,
    val recipes: Boolean,
)

/**
 * The orders' table, in one place: bands of coins rather than a formula, so the numbers are easy to
 * read and to change. The first band is the orders as they were before item 28, so a new farm
 * starts exactly as before. The values are a suggestion for the product owner to review; the
 * table in "Learn to play" and in the pull request comes from them.
 */
object FarmOrderBands {
    /** A thing worth this much or more is "dear": the orders ask for fewer of it. */
    const val DEAR_PRICE = 20

    val BANDS = listOf(
        OrderBand(fromCoins = 0, minKinds = 1, maxKinds = 3, cheapMin = 1, cheapMax = 4, dearMin = 1, dearMax = 2, animalOneIn = 0, animalMax = 0, recipes = false),
        OrderBand(fromCoins = 2_500, minKinds = 1, maxKinds = 3, cheapMin = 2, cheapMax = 6, dearMin = 1, dearMax = 3, animalOneIn = 6, animalMax = 1, recipes = true),
        OrderBand(fromCoins = 6_000, minKinds = 2, maxKinds = 3, cheapMin = 3, cheapMax = 8, dearMin = 2, dearMax = 4, animalOneIn = 5, animalMax = 2, recipes = true),
        OrderBand(fromCoins = 15_000, minKinds = 2, maxKinds = 3, cheapMin = 4, cheapMax = 10, dearMin = 2, dearMax = 5, animalOneIn = 4, animalMax = 2, recipes = true),
        OrderBand(fromCoins = 40_000, minKinds = 3, maxKinds = 3, cheapMin = 5, cheapMax = 12, dearMin = 3, dearMax = 6, animalOneIn = 4, animalMax = 3, recipes = true),
    )

    /** An order for animals asks for at least this many hearts: the affection is the point of it. */
    const val ANIMAL_MIN_HEARTS = 2

    /**
     * What an order for animals pays for each one: its price plus half ([ANIMAL_PAY_PERCENT]) and,
     * for each heart asked, a quarter of its price more ([ANIMAL_PAY_PER_HEART_PERCENT]). So selling
     * a well-loved animal always pays more than buying a new one.
     */
    const val ANIMAL_PAY_PERCENT = 150
    const val ANIMAL_PAY_PER_HEART_PERCENT = 25

    /** The band for a purse of [coins]: the last one whose [OrderBand.fromCoins] it reaches. */
    fun bandFor(coins: Int): OrderBand = BANDS.last { coins >= it.fromCoins }

    /** What an order for [count] of [animal] with [hearts] pays (see [ANIMAL_PAY_PERCENT]). */
    fun animalCoins(animal: Animal, count: Int, hearts: Int): Int =
        count * animal.cost * (ANIMAL_PAY_PERCENT + hearts * ANIMAL_PAY_PER_HEART_PERCENT) / 100
}
