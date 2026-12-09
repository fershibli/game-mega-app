package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.games.farm.Animal
import io.github.fershibli.megagames.games.farm.Building
import io.github.fershibli.megagames.games.farm.Crop
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Fish
import io.github.fershibli.megagames.games.farm.Item
import io.github.fershibli.megagames.games.farm.Recipe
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

    /** Plays until every achievement is open or [days] pass; returns the minute each achievement opened. */
    private fun play(habit: Habit, days: Int): Map<String, Long> {
        val random = Random(7)
        var w = FarmRules.newFarm()
        val opened = LinkedHashMap<String, Long>()
        val all = FarmRules.achievements()
        var t = t0
        while (t < t0 + days * day && opened.size < all.size) {
            val hour = ((t - t0) % day) / (60 * min)
            if (hour >= habit.fromHour && hour < habit.toHour) w = visit(w, t, random)
            all.filter { it.key !in opened && FarmRules.isUnlocked(w, it) }.forEach { opened[it.key] = (t - t0) / min }
            t += habit.everyMinutes * min
        }
        return opened
    }

    /** One visit: collect, deliver, sell the rest, then sow, grind, fish and buy for what is asked. */
    private fun visit(start: FarmWorld, now: Long, random: Random): FarmWorld {
        // "Collect all" and "Water all" cost coins: the player uses them when the coins cover them, and taps one by one (free) otherwise.
        var w = if (FarmRules.canGatherAll(start, now)) FarmRules.gatherAll(start, now).first else gatherOneByOne(start, now)
        while (true) {
            val i = w.orders.indexOfFirst { FarmRules.canDeliver(w, it) }
            if (i < 0) break
            w = FarmRules.deliver(w, i)
        }
        // What the orders still need, by item.
        val need = HashMap<Item, Int>()
        w.orders.forEach { o -> o.items.forEach { (k, n) -> Item.fromKey(k)?.let { need[it] = (need[it] ?: 0) + n } } }
        // The mill's products need their grain first.
        Recipe.entries.forEach { r ->
            val queued = w.mill?.jobs?.count { it.kind == r } ?: 0
            val missing = (need[r.output] ?: 0) - w.count(r.output) - queued
            if (missing > 0) need[r.input] = (need[r.input] ?: 0) + missing * r.amount
        }
        // Whatever no order wants goes to the market (the grain for the mill stays).
        Item.entries.forEach { item ->
            val extra = w.count(item) - (need[item] ?: 0)
            if (extra > 0) w = FarmRules.sell(w, item, extra)
        }
        Recipe.entries.forEach { r ->
            val queued = w.mill?.jobs?.count { it.kind == r } ?: 0
            repeat(((need[r.output] ?: 0) - w.count(r.output) - queued).coerceAtLeast(0)) { w = FarmRules.grind(w, r, now) }
        }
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
            val wanted = open.filter { (need[it.item] ?: 0) - w.count(it.item) - (growing[it.item] ?: 0) * FarmRules.YIELD > 0 }
            val crop = wanted.maxByOrNull { it.item.price } ?: open.maxByOrNull { (it.item.price * FarmRules.YIELD - it.seedCost).toDouble() / it.minutes }
            if (crop != null) w = FarmRules.plant(w, i, crop, now)
        }
        w = if (FarmRules.canWaterAll(w, now)) FarmRules.waterAll(w, now) else w.plots.indices.fold(w) { acc, i -> FarmRules.water(acc, i, now) }
        // Build and grow the farm with what is left, keeping a little for seeds.
        Building.entries.forEach { if (FarmRules.canBuild(w, it)) w = FarmRules.build(w, it, now) }
        val nextBuilding = Building.entries.firstOrNull { !FarmRules.isBuilt(w, it) && it.cost > 0 }
        val saving = if (nextBuilding != null && w.stars >= nextBuilding.stars - 3) nextBuilding.cost else 0
        val kind = Animal.entries.filter { it.stars <= w.stars }.minByOrNull { a -> w.pens.count { it.kind == a } * 10 - a.ordinal }
        if (kind != null && w.pens.size < FarmRules.MAX_PENS && w.coins >= kind.cost + 30 + saving) w = FarmRules.buyAnimal(w, kind, now)
        if (FarmRules.canBuyPlot(w) && w.coins >= FarmRules.plotCost(w) + 30 + saving) w = FarmRules.buyPlot(w)
        return w
    }

    /** Every bed, animal, the mill and the net tapped one at a time: free. */
    private fun gatherOneByOne(start: FarmWorld, now: Long): FarmWorld {
        var w = start.plots.indices.fold(start) { acc, i -> FarmRules.harvest(acc, i, now) }
        w = w.pens.indices.fold(w) { acc, i -> FarmRules.collect(acc, i, now) }
        return FarmRules.collectNet(FarmRules.collectMill(w, now), now)
    }

    private fun report(name: String, opened: Map<String, Long>) {
        println("Farm balance, $name:")
        FarmRules.achievements().forEach { a ->
            val m = opened[a.key]
            println("  ${a.key.padEnd(18)} ${a.stars.toString().padStart(3)} stars  " + (m?.let { "%5d min = %5.1f h (day %d, %02d:%02d)".format(it, it / 60.0, it / (24 * 60) + 1, it % (24 * 60) / 60, it % 60) } ?: "never"))
        }
    }

    private val minutesPerDay = 24 * 60L

    private fun assertAllInOrder(opened: Map<String, Long>) {
        assertEquals(FarmRules.achievements().map { it.key }.toSet(), opened.keys)
        // Each achievement comes after the one before it.
        val times = FarmRules.achievements().map { opened.getValue(it.key) }
        assertEquals(times, times.sorted())
    }

    @Test
    fun nonstopPlayReachesEveryAchievement() {
        val opened = play(nonstop, 60)
        report("a look every 2 minutes, day and night", opened)
        assertAllInOrder(opened)
        // Even without ever stopping, the net takes more than two days (the first table: under an hour).
        assertTrue("${opened["building-net"]} min", opened.getValue("building-net") >= 2 * minutesPerDay)
    }

    @Test
    fun anAvidPlayerTakesDaysToTheNetButGetsTheFirstAwardsInTheFirstHour() {
        val opened = play(avid, 60)
        report("a look every 5 minutes from 7 to 23", opened)
        assertAllInOrder(opened)
        // Carrot, hens and corn come within the first hour of play (play starts at 7:00).
        listOf("crop-carrot", "animal-chicken", "crop-corn").forEach { assertTrue("$it ${opened[it]}", opened.getValue(it) <= 8 * 60) }
        // The lake with its net takes days: not before the fourth day.
        assertTrue("${opened["building-net"]} min", opened.getValue("building-net") >= 3 * minutesPerDay)
    }

    @Test
    fun relaxedPlayReachesEveryAchievementToo() {
        val opened = play(relaxed, 120)
        report("a look every hour from 8 to 22", opened)
        assertAllInOrder(opened)
        // More than a week, not one afternoon.
        assertTrue("${opened["building-net"]} min", opened.getValue("building-net") >= 7 * minutesPerDay)
        assertEquals(0, Crop.LETTUCE.stars)
    }
}
