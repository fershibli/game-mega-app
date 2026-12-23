package io.github.fershibli.megagames.core

import kotlin.random.Random

/*
 * Pseudo-random deals. Shuffling the cards and hoping for the best gives an "easy" game that can
 * be almost impossible to win, and a "hard" one that plays itself. A game that can measure how
 * winnable a deal is implements [RatedDeals], and [DealMaker] picks, among random deals, one that
 * fits the chosen level. Each game keeps its own rules for dealing and for measuring; only the
 * picking is shared.
 */

/** A game whose random deals can be measured by how winnable they are. */
interface RatedDeals<S> {
    /** A completely random deal. */
    fun deal(random: Random): S

    /**
     * How winnable [deal] is, from 0 to 1: the share of sensible ways of playing it that end in a
     * win. 0 means that no win was found. The same [random] must give the same answer, so tests
     * and saved seeds are reproducible.
     */
    fun winnability(deal: S, random: Random): Double

    /** The winnability that each level accepts. */
    fun band(difficulty: Difficulty): ClosedFloatingPointRange<Double>
}

/** A deal [DealMaker] picked, with what it measured. [inBand] is false only for a fallback. */
data class RatedDeal<S>(val deal: S, val winnability: Double, val tries: Int, val inBand: Boolean)

object DealMaker {
    /**
     * Deals and measures random deals until one fits [difficulty], for at most [maxTries] deals
     * or [budgetMs] milliseconds, whichever comes first. When none fits (very unlikely with the
     * bands each game picks), the closest one found is used, preferring one that can be won.
     * Run it off the main thread: [io.github.fershibli.megagames.ui.components.LoadGame] already
     * builds the game in the background.
     */
    fun <S> make(
        game: RatedDeals<S>,
        difficulty: Difficulty,
        random: Random,
        maxTries: Int = 300,
        budgetMs: Long = 2500,
        nanoTime: () -> Long = System::nanoTime,
    ): RatedDeal<S> {
        val band = game.band(difficulty)
        val start = nanoTime()
        var best: RatedDeal<S>? = null
        var bestDistance = Double.MAX_VALUE
        for (tries in 1..maxTries) {
            val deal = game.deal(random)
            val w = game.winnability(deal, random)
            if (w in band) return RatedDeal(deal, w, tries, inBand = true)
            // A deal that cannot be won is always worse than one that can.
            val distance = (if (w < band.start) band.start - w else w - band.endInclusive) + (if (w == 0.0) 1.0 else 0.0)
            if (distance < bestDistance) {
                bestDistance = distance
                best = RatedDeal(deal, w, tries, inBand = false)
            }
            if ((nanoTime() - start) / 1_000_000 >= budgetMs) break
        }
        return best!!
    }
}
