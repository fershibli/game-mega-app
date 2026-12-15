package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.games.farm.Animal
import io.github.fershibli.megagames.games.farm.Building
import io.github.fershibli.megagames.games.farm.Crop
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgradeValues
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Fish
import io.github.fershibli.megagames.games.farm.Item
import io.github.fershibli.megagames.games.farm.Recipe
import io.github.fershibli.megagames.games.farm.RecipeKind
import io.github.fershibli.megagames.games.farm.UpgradeTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Balance of the farm's progression: a simple player who keeps filling orders (sowing what they ask
 * for, collecting, grinding, fishing, buying animals and buildings as they open) must reach every
 * achievement, and the time it takes is printed so the table can be reviewed.
 */
class FarmBalanceTest {
    private val t0 = 1_800_000_000_000L
    private val min = 60_000L
    private val day = 24 * 60 * min

    /**
     * How a player visits the farm: every [everyMinutes], only between [fromHour] and [toHour]
     * (a day of 24 hours starting at t0).
     */
    private class Habit(val everyMinutes: Int, val fromHour: Int, val toHour: Int)

    /** Nonstop play: a look every 2 minutes, day and night. The fastest anyone can go. */
    private val nonstop = Habit(2, 0, 24)

    /** An avid player: a look every 5 minutes, all day long, from 7 in the morning to 11 at night. */
    private val avid = Habit(5, 7, 23)

    /** Relaxed play: a look every hour, from 8 in the morning to 10 at night. */
    private val relaxed = Habit(60, 8, 22)

    /**
     * What a game gave: the minute each achievement opened, the minute each upgrade step was bought
     * ("lake-12" is the lake's 12th step) and the coins each day brought.
     */
    private class Played(
        val opened: Map<String, Long>,
        val upgraded: Map<String, Long>,
        val coinsEarned: Map<Int, Int>,
        /** The minute each secret recipe was found, and the first feed was made ("feed"). */
        val found: Map<String, Long>,
        /** Of every animal seen at a visit, how many were hungry when the player arrived. */
        val hungrySeen: Int,
        val animalsSeen: Int,
    )

    /**
     * Plays until every achievement is open and every upgrade is bought, or [days] pass; returns
     * the minute each achievement opened and each upgrade step was bought.
     */
    private fun play(habit: Habit, days: Int): Played {
        val random = Random(7)
        var w = FarmRules.newFarm()
        val opened = LinkedHashMap<String, Long>()
        val upgraded = LinkedHashMap<String, Long>()
        val earned = LinkedHashMap<Int, Int>()
        val found = LinkedHashMap<String, Long>()
        var hungrySeen = 0
        var animalsSeen = 0
        val all = FarmRules.achievements()
        val steps = UpgradeTrack.entries.sumOf { it.steps.size }
        var t = t0
        while (t < t0 + days * day && (opened.size < all.size || upgraded.size < steps || w.discovered.size < FarmRules.secretRecipes.size)) {
            val hour = ((t - t0) % day) / (60 * min)
            if (hour >= habit.fromHour && hour < habit.toHour) {
                val before = w
                hungrySeen += FarmRules.hungryCount(w, t)
                animalsSeen += w.pens.size
                w = visit(w, t, random)
                val dayIndex = ((t - t0) / day).toInt() + 1
                earned[dayIndex] = (earned[dayIndex] ?: 0) + income(before, w)
            }
            val m = (t - t0) / min
            all.filter { it.key !in opened && FarmRules.isUnlocked(w, it) }.forEach { opened[it.key] = m }
            UpgradeTrack.entries.forEach { track ->
                for (k in 1..FarmRules.stepsDone(w, track)) upgraded.putIfAbsent("${track.key}-$k", m)
            }
            w.discovered.forEach { found.putIfAbsent("secret-$it", m) }
            if (w.mill?.jobs.orEmpty().any { it.kind.kind == RecipeKind.FEED }) found.putIfAbsent("feed", m)
            t += habit.everyMinutes * min
        }
        return Played(opened, upgraded, earned, found, hungrySeen, animalsSeen)
    }

    /** Coins a visit brought: what the purse gained, counting back what went into upgrades. */
    private fun income(before: FarmWorld, after: FarmWorld): Int {
        val spentOnUpgrades = UpgradeTrack.entries.sumOf { track ->
            (FarmRules.stepsDone(before, track) until FarmRules.stepsDone(after, track)).sumOf { track.cost(it) }
        }
        return maxOf(0, after.coins - before.coins + spentOnUpgrades)
    }

    /**
     * One visit: collect and feed, deliver, sell the rest (keeping food for the animals), then sow,
     * grind, try the next secret recipe, fish and buy for what is asked.
     */
    private fun visit(start: FarmWorld, now: Long, random: Random): FarmWorld {
        // "Collect all" and "Water all" cost coins: the player uses them when the coins cover them, and taps one by one (free) otherwise.
        var w = if (FarmRules.canGatherAll(start, now)) FarmRules.gatherAll(start, now).first else gatherOneByOne(start, now)
        // A pat for every animal (free; it only grows their hearts, for the orders of animals).
        w = w.pens.indices.fold(w) { acc, i -> FarmRules.pat(acc, i, now) }
        while (true) {
            val i = w.orders.indexOfFirst { FarmRules.canDeliver(w, it, now) }
            if (i < 0) break
            w = FarmRules.deliver(w, i, now)
        }
        // An order for animals the farm does not have like that yet is swapped while there is a charge.
        while (true) {
            val i = w.orders.indexOfFirst { it.kind != null && !FarmRules.canDeliver(w, it, now) }
            if (i < 0 || !FarmRules.canSkip(w, now)) break
            w = FarmRules.skip(w, i, now)
        }
        // What the orders still need, by item.
        val need = HashMap<Item, Int>()
        w.orders.forEach { o -> o.items.forEach { (k, n) -> Item.fromKey(k)?.let { need[it] = (need[it] ?: 0) + n } } }
        // A meal in the barn for every animal: its own food, and its feed once the mill can make it.
        w.pens.groupBy { it.kind }.forEach { (kind, pens) ->
            need[kind.food] = (need[kind.food] ?: 0) + pens.size
            if (w.mill != null && FarmRules.fitsMill(w, Recipe.entries.single { it.output == kind.feed })) need[kind.feed] = (need[kind.feed] ?: 0) + pens.size
        }
        // The next secret recipe the mill can take: the player works it out and keeps one of each of its ingredients.
        val secret = FarmRules.secretRecipes.firstOrNull { !FarmRules.isKnown(w, it) }?.takeIf { w.mill != null && FarmRules.fitsMill(w, it) }
        secret?.ingredients?.forEach { (item, n) -> need[item] = (need[item] ?: 0) + n }
        // The mill's products need their ingredients first (the biggest recipes first, so their flour and corn meal count too).
        val recipes = FarmRules.knownRecipes(w).filter { w.mill != null && FarmRules.fitsMill(w, it) }
        recipes.reversed().forEach { r ->
            val queued = w.mill?.jobs?.count { it.kind == r } ?: 0
            val missing = (need[r.output] ?: 0) - w.count(r.output) - queued
            if (missing > 0) r.ingredients.forEach { (item, n) -> need[item] = (need[item] ?: 0) + missing * n }
        }
        // Whatever no order wants goes to the market (the grain for the mill stays).
        Item.entries.forEach { item ->
            val extra = w.count(item) - (need[item] ?: 0)
            if (extra > 0) w = FarmRules.sell(w, item, extra)
        }
        recipes.forEach { r ->
            val queued = w.mill?.jobs?.count { it.kind == r } ?: 0
            repeat(((need[r.output] ?: 0) - w.count(r.output) - queued).coerceAtLeast(0)) { w = FarmRules.grind(w, r, now) }
        }
        if (secret != null && FarmRules.missing(w, secret) == 0) w = FarmRules.tryMix(w, secret.ingredients.keys, now).first
        // Fish: cast and pull as soon as it bites.
        while (Fish.entries.any { w.count(it.item) < (need[it.item] ?: 0) } && FarmRules.canCast(w, now)) {
            val (cast, c) = FarmRules.cast(w, now, random) ?: break
            w = FarmRules.pull(cast, c, c.biteAt).first
        }
        // Sow: first what the orders need (counting what already grows), then the best crop for coins.
        w.plots.indices.forEach { i ->
            if (w.plots[i].sown != null) return@forEach
            val growing = w.plots.mapNotNull { it.sown }.groupingBy { it.item }.eachCount()
            val open = FarmRules.unlocked(w).filter { it.seedCost <= w.coins }
            val wanted = open.filter { (need[it.item] ?: 0) - w.count(it.item) - (growing[it.item] ?: 0) * FarmRules.yieldOf(w) > 0 }
            val crop = wanted.maxByOrNull { it.item.price } ?: open.maxByOrNull { (it.item.price * FarmRules.yieldOf(w) - it.seedCost).toDouble() / it.minutes }
            if (crop != null) w = FarmRules.plant(w, i, crop, now)
        }
        w = if (FarmRules.canWaterAll(w, now)) FarmRules.waterAll(w, now) else w.plots.indices.fold(w) { acc, i -> FarmRules.water(acc, i, now) }
        // Any animal still hungry gets a tap (free) if its food came in.
        w = FarmRules.feedAll(w, now)
        // Build and grow the farm with what is left, keeping a little for seeds.
        Building.entries.forEach { if (FarmRules.canBuild(w, it)) w = FarmRules.build(w, it, now) }
        val nextBuilding = Building.entries.firstOrNull { !FarmRules.isBuilt(w, it) && it.cost > 0 }
        val saving = if (nextBuilding != null && w.stars >= nextBuilding.stars - 3) nextBuilding.cost else 0
        val kind = Animal.entries.filter { it.stars <= w.stars }.minByOrNull { a -> w.pens.count { it.kind == a } * 10 - a.ordinal }
        if (kind != null && w.pens.size < FarmRules.maxPens(w) && w.coins >= kind.cost + 30 + saving) w = FarmRules.buyAnimal(w, kind, now)
        if (FarmRules.canBuyPlot(w) && w.coins >= FarmRules.plotCost(w) + 30 + saving) w = FarmRules.buyPlot(w)
        return buyUpgrades(w, now, saving)
    }

    /**
     * Upgrades with what is left: the cheapest step that helps, keeping the same margin as for
     * animals and beds. More beds and a bigger paddock only once the field or the paddock is full.
     */
    private fun buyUpgrades(start: FarmWorld, now: Long, saving: Int): FarmWorld {
        var w = start
        while (true) {
            val step = UpgradeTrack.entries.filter { FarmRules.isOpen(w, it) }.mapNotNull { FarmRules.nextStep(w, it) }.filter {
                when (it.track) {
                    UpgradeTrack.BEDS -> w.plots.size >= FarmRules.maxPlots(w)
                    UpgradeTrack.PENS -> w.pens.size >= FarmRules.maxPens(w)
                    else -> true
                }
            }.minByOrNull { it.cost } ?: return w
            if (w.coins < step.cost + 30 + saving) return w
            w = FarmRules.upgrade(w, step.track, now)
        }
    }

    /** Every bed, animal, the mill and the net tapped one at a time: free. A tap on a hungry animal also feeds it. */
    private fun gatherOneByOne(start: FarmWorld, now: Long): FarmWorld {
        var w = start.plots.indices.fold(start) { acc, i -> FarmRules.harvest(acc, i, now) }
        w = w.pens.indices.fold(w) { acc, i -> FarmRules.collect(acc, i, now) }
        return FarmRules.feedAll(FarmRules.collectNet(FarmRules.collectMill(w, now), now), now)
    }

    private fun at(m: Long?) = m?.let { "%6d min = %6.1f h (day %d, %02d:%02d)".format(it, it / 60.0, it / (24 * 60) + 1, it % (24 * 60) / 60, it % 60) } ?: "never"

    private fun report(name: String, played: Played) {
        println("Farm balance, $name:")
        FarmRules.achievements().forEach { a ->
            println("  ${a.key.padEnd(18)} ${a.stars.toString().padStart(3)} stars  " + at(played.opened[a.key]))
        }
        UpgradeTrack.entries.forEach { track ->
            // The first step, each level of the look (item 27) and the last step.
            val marks = (listOf(1) + (1..FarmUpgradeValues.TIERS).map { q -> (track.steps.size * q + FarmUpgradeValues.TIERS - 1) / FarmUpgradeValues.TIERS }).distinct()
            marks.forEach { k -> println("  upgrade ${track.key.padEnd(8)} ${"$k/${track.steps.size}".padEnd(6)} " + at(played.upgraded["${track.key}-$k"])) }
        }
        println("  first feed ground      " + at(played.found["feed"]))
        FarmRules.secretRecipes.forEach { r -> println("  found ${r.key.padEnd(16)} " + at(played.found["secret-${r.key}"])) }
        println("  hungry animals on arrival: ${played.hungrySeen} of ${played.animalsSeen} (%.1f%%)".format(100.0 * played.hungrySeen / maxOf(1, played.animalsSeen)))
        println("  coins earned per day: " + played.coinsEarned.entries.joinToString { "day ${it.key}: ${it.value}" })
    }

    private val minutesPerDay = 24 * 60L

    /** Every upgrade step was bought, every secret recipe found and the animals were fed with feed too. */
    private fun assertEverythingReached(played: Played) {
        assertEquals(UpgradeTrack.entries.sumOf { it.steps.size }, played.upgraded.size)
        assertEquals(FarmRules.secretRecipes.map { "secret-${it.key}" }.toSet(), played.found.keys - "feed")
        assertTrue(played.found.containsKey("feed"))
        assertTrue(played.animalsSeen > 0)
    }

    private fun assertAllInOrder(opened: Map<String, Long>) {
        assertEquals(FarmRules.achievements().map { it.key }.toSet(), opened.keys)
        // Each achievement comes after the one before it.
        val times = FarmRules.achievements().map { opened.getValue(it.key) }
        assertEquals(times, times.sorted())
    }

    @Test
    fun nonstopPlayReachesEveryAchievement() {
        val played = play(nonstop, 60)
        val opened = played.opened
        report("a look every 2 minutes, day and night", played)
        assertAllInOrder(opened)
        assertEverythingReached(played)
        // Even without ever stopping, the net takes more than two days (the first table: under an hour).
        assertTrue("${opened["building-net"]} min", opened.getValue("building-net") >= 2 * minutesPerDay)
    }

    @Test
    fun anAvidPlayerTakesDaysToTheNetButGetsTheFirstAwardsInTheFirstHour() {
        val played = play(avid, 60)
        val opened = played.opened
        report("a look every 5 minutes from 7 to 23", played)
        assertAllInOrder(opened)
        assertEverythingReached(played)
        // Carrot, hens and corn come within the first hour of play (play starts at 7:00).
        listOf("crop-carrot", "animal-chicken", "crop-corn").forEach { assertTrue("$it ${opened[it]}", opened.getValue(it) <= 8 * 60) }
        // The lake with its net takes days: not before the fourth day.
        assertTrue("${opened["building-net"]} min", opened.getValue("building-net") >= 3 * minutesPerDay)
    }

    @Test
    fun relaxedPlayReachesEveryAchievementToo() {
        val played = play(relaxed, 120)
        val opened = played.opened
        report("a look every hour from 8 to 22", played)
        assertAllInOrder(opened)
        assertEverythingReached(played)
        // More than a week, not one afternoon.
        assertTrue("${opened["building-net"]} min", opened.getValue("building-net") >= 7 * minutesPerDay)
        assertEquals(0, Crop.LETTUCE.stars)
    }
}
