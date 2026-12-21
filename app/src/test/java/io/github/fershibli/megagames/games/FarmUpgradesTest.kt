package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.games.farm.Animal
import io.github.fershibli.megagames.games.farm.Building
import io.github.fershibli.megagames.games.farm.Crop
import io.github.fershibli.megagames.games.farm.FarmProgress
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgradeValues
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Item
import io.github.fershibli.megagames.games.farm.Lake
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.Plot
import io.github.fershibli.megagames.games.farm.Recipe
import io.github.fershibli.megagames.games.farm.UpgradeKind
import io.github.fershibli.megagames.games.farm.UpgradeTrack
import io.github.fershibli.megagames.games.farm.roundPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The farm's upgrades (backlog item 26): each one changes only what it should, within its limits, for coins only. */
class FarmUpgradesTest {
    private val t0 = 1_800_000_000_000L
    private val min = 60_000L
    private val day = 24 * 60 * min

    /** A farm with everything built and plenty of stars and coins. */
    private fun rich(coins: Int = 9_000_000) = FarmWorld(
        coins = coins, stars = Building.NET.stars, mill = Mill(), lake = Lake(FarmRules.BAITS, t0, net = t0),
        version = FarmRules.SAVE_VERSION,
    )

    /** Buys every step of [track] at [now]. */
    private fun maxed(w: FarmWorld, track: UpgradeTrack, now: Long = t0): FarmWorld {
        var x = w
        while (FarmRules.nextStep(x, track) != null) {
            val next = FarmRules.upgrade(x, track, now)
            assertTrue("$track stuck", next != x)
            x = next
        }
        return x
    }

    @Test
    fun aFarmWithoutUpgradesWorksAsBefore() {
        val w = FarmWorld()
        assertEquals(FarmRules.YIELD, FarmRules.yieldOf(w))
        assertEquals(FarmRules.MAX_PLOTS, FarmRules.maxPlots(w))
        assertEquals(FarmRules.MAX_PENS, FarmRules.maxPens(w))
        assertEquals(FarmProgress.POINTS_PER_DAY, FarmRules.pointsPerDay(w))
        assertEquals(1, FarmRules.millAtOnce(w))
        assertEquals(FarmRules.MILL_QUEUE, FarmRules.millQueue(w))
        assertEquals(1, FarmRules.recipeIngredients(w))
        assertEquals(FarmRules.BAITS, FarmRules.baitMax(w))
        assertEquals(1, FarmRules.lines(w))
        assertEquals(FarmRules.NET_MINUTES, FarmRules.netMinutes(w))
        assertEquals(FarmRules.MAX_WAITING, FarmRules.netMax(w))
        // The one change for everyone: a new lake brings a bait back every 30 minutes.
        assertEquals(FarmUpgradeValues.BAIT_START_MINUTES, FarmRules.baitMinutes(w))
        assertEquals(30, FarmRules.baitMinutes(w))
    }

    @Test
    fun theLimitsOfTheIssueAreKept() {
        var w = rich()
        UpgradeTrack.entries.forEach { w = maxed(w, it) }
        assertEquals(5, FarmRules.millAtOnce(w))
        assertEquals(3 * FarmRules.YIELD, FarmRules.yieldOf(w))
        assertEquals(5, FarmRules.baitMinutes(w))
        assertEquals(4, FarmRules.lines(w))
        assertEquals(4, FarmRules.netMax(w))
        assertEquals(5, FarmRules.netMinutes(w))
        assertEquals(30, FarmRules.baitMax(w))
        assertEquals(18, FarmRules.maxPlots(w))
        assertEquals(9, FarmRules.maxPens(w))
        assertEquals(FarmProgress.POINTS_PER_DAY + 3, FarmRules.pointsPerDay(w))
        assertEquals(5, FarmRules.recipeIngredients(w))
        // Nothing more to buy, and trying changes nothing.
        UpgradeTrack.entries.forEach { track ->
            assertNull(FarmRules.nextStep(w, track))
            assertEquals(w, FarmRules.upgrade(w, track, t0))
            assertEquals(FarmUpgradeValues.TIERS, FarmRules.tier(w, track))
        }
        assertEquals(FarmUpgradeValues.TIERS, FarmRules.farmTier(w))
        // The scene has a cell for every bed and animal the upgrades allow.
        assertTrue(io.github.fershibli.megagames.games.farm.FarmMap.plots.size >= FarmRules.maxPlots(w))
        assertTrue(io.github.fershibli.megagames.games.farm.FarmMap.pens.size >= FarmRules.maxPens(w))
    }

    @Test
    fun eachStepChangesOnlyWhatItShould() {
        val base = rich()
        UpgradeTrack.entries.forEach { track ->
            val step = FarmRules.nextStep(base, track)!!
            val after = FarmRules.upgrade(base, track, t0)
            assertEquals(base.coins - step.cost, after.coins)
            UpgradeKind.entries.forEach { kind ->
                val expected = maxOf(base.upgrades.level(kind), step.levels[kind] ?: 0)
                assertEquals("$track $kind", expected, after.upgrades.level(kind))
            }
            assertTrue(step.changes.all { (step.levels.getValue(it)) > base.upgrades.level(it) })
            assertEquals(base.copy(coins = after.coins, upgrades = after.upgrades, lake = after.lake), after)
            assertEquals(base.stars, after.stars)
        }
    }

    @Test
    fun theSoilGivesOneMorePerStepUpToThreeTimes() {
        var w = rich().copy(plots = listOf(Plot("carrot", t0 - day)))
        for (expected in FarmRules.YIELD..3 * FarmRules.YIELD) {
            assertEquals(expected, FarmRules.harvest(w, 0, t0).count(Item.CARROT))
            w = FarmRules.upgrade(w, UpgradeTrack.SOIL, t0)
        }
        assertEquals(4, UpgradeTrack.SOIL.steps.size)
    }

    @Test
    fun moreBedsAndABiggerPaddockRaiseTheirLimits() {
        var w = rich().copy(plots = List(FarmRules.MAX_PLOTS) { Plot("pumpkin", t0) })
        assertFalse(FarmRules.canBuyPlot(w))
        w = FarmRules.upgrade(w, UpgradeTrack.BEDS, t0)
        assertTrue(FarmRules.canBuyPlot(w))
        w = FarmRules.buyPlot(FarmRules.buyPlot(w))
        assertEquals(FarmRules.MAX_PLOTS + 2, w.plots.size)
        assertFalse(FarmRules.canBuyPlot(w))
        var pens = rich().copy(pens = List(FarmRules.MAX_PENS) { Pen("chicken", t0, t0) })
        assertEquals(pens, FarmRules.buyAnimal(pens, Animal.CHICKEN, t0))
        pens = FarmRules.upgrade(pens, UpgradeTrack.PENS, t0)
        val bought = FarmRules.buyAnimal(pens, Animal.SHEEP, t0)
        assertEquals(FarmRules.MAX_PENS + 1, bought.pens.size)
        assertEquals(bought, FarmRules.buyAnimal(bought, Animal.CHICKEN, t0))
    }

    @Test
    fun aBetterPastureMakesAffectionGrowALittleFaster() {
        val pen = Pen("cow", t0, adopted = t0)
        val plain = rich().copy(pens = listOf(pen))
        val better = maxed(plain, UpgradeTrack.PASTURE)
        // Ten days without a single pat: 2 hearts on plain grass, 5 on the best one.
        assertEquals(2, FarmRules.affection(plain, pen, t0 + 10 * day))
        assertEquals(5, FarmRules.affection(better, pen, t0 + 10 * day))
        // On the first day it is the same (it only adds points per day), and it never goes down.
        assertEquals(FarmRules.affection(plain, pen, t0), FarmRules.affection(better, pen, t0))
        for (d in 0..20) assertTrue(FarmRules.affection(better, pen, t0 + d * day) >= FarmRules.affection(plain, pen, t0 + d * day))
    }

    @Test
    fun theMillGrindsSeveralAtOnceAndPlansItsQueueAgain() {
        val corn = Recipe.CORN_MEAL
        var w = rich().copy(barn = mapOf("corn" to 40))
        // One at a time: the second waits for the first.
        w = FarmRules.grind(FarmRules.grind(w, corn, t0), corn, t0)
        assertEquals(listOf(t0, t0 + corn.durationMs), w.mill!!.jobs.map { it.start })
        assertEquals(1, FarmRules.millGrinding(w, t0))
        // A second place: the waiting job starts at once, the one grinding goes on.
        w = FarmRules.upgrade(w, UpgradeTrack.MILL, t0 + min)
        assertEquals(listOf(t0, t0 + min), w.mill!!.jobs.map { it.start })
        assertEquals(2, FarmRules.millGrinding(w, t0 + min))
        assertEquals(FarmRules.MILL_QUEUE + 1, FarmRules.millQueue(w))
        // A third job waits for the first place to free up (the first job ends first).
        w = FarmRules.grind(w, corn, t0 + 2 * min)
        assertEquals(t0 + corn.durationMs, w.mill!!.jobs.last().start)
        // Full mill: five at once, and the queue holds two more.
        var full = maxed(rich().copy(barn = mapOf("corn" to 40)), UpgradeTrack.MILL)
        repeat(7) { full = FarmRules.grind(full, corn, t0) }
        assertEquals(7, FarmRules.millJobs(full))
        assertFalse(FarmRules.canGrind(full, corn))
        assertEquals(5, FarmRules.millGrinding(full, t0))
        assertEquals(5, FarmRules.millDone(full, t0 + corn.durationMs))
        val collected = FarmRules.collectMill(full, t0 + corn.durationMs)
        assertEquals(5, collected.count(Item.CORN_MEAL))
        assertEquals(2, FarmRules.millGrinding(collected, t0 + corn.durationMs))
    }

    @Test
    fun theLakeGoesFromThirtyMinutesToFiveInNineStepsThatMixSpeedTinAndRods() {
        val table = FarmUpgradeValues.LAKE_STEPS
        assertEquals(9, UpgradeTrack.LAKE.steps.size)
        assertEquals(table.size, UpgradeTrack.LAKE.steps.size)
        // Each step is faster and holds more; the rods come with a few of them; it ends at 5 minutes, 30 baits and 4 rods.
        table.zipWithNext().forEach { (x, y) ->
            assertTrue(y.minutes < x.minutes)
            assertTrue(y.baits > x.baits)
            assertTrue(y.rods >= x.rods)
        }
        assertEquals(listOf(2, 5, 8), table.indices.filter { table[it].rods > (table.getOrNull(it - 1)?.rods ?: 1) }.map { it + 1 })
        assertEquals(5, table.last().minutes)
        assertEquals(30, table.last().baits)
        assertEquals(4, table.last().rods)
        var w = rich()
        for (step in table) {
            w = FarmRules.upgrade(w, UpgradeTrack.LAKE, t0)
            assertEquals(step.minutes, FarmRules.baitMinutes(w))
            assertEquals(step.baits, FarmRules.baitMax(w))
            assertEquals(step.rods, FarmRules.lines(w))
            // An empty tin gets its first bait back after exactly that long.
            val empty = w.copy(lake = Lake(0, t0, w.lake!!.net))
            assertEquals(step.minutes * min, FarmRules.nextBaitMs(empty, t0))
            assertEquals(0, FarmRules.baits(empty, t0 + step.minutes * min - 1))
            assertEquals(1, FarmRules.baits(empty, t0 + step.minutes * min))
        }
        assertNull(FarmRules.nextStep(w, UpgradeTrack.LAKE))
        // A bigger tin is not filled at once: its baits come back with time.
        assertEquals(FarmRules.BAITS, FarmRules.baits(w, t0))
        val t1 = t0 + day
        assertEquals(30, FarmRules.baits(w, t1))
        // Each rod casts on its own: four lines use four baits.
        var four = w
        val casts = (1..4).map { val (next, c) = FarmRules.cast(four, t1, Random(it))!!; four = next; c }
        assertEquals(30 - 4, FarmRules.baits(four, t1))
        casts.forEach { c -> four = FarmRules.pull(four, c, c.biteAt).first }
        assertEquals(4, listOf(Item.LAMBARI, Item.TILAPIA, Item.TUCUNARE).sumOf { four.count(it) })
        // The first step names the three things it changes... and the second one too, with its rod.
        val first = FarmRules.nextStep(rich(), UpgradeTrack.LAKE)!!
        assertEquals(listOf(UpgradeKind.BAIT_SPEED, UpgradeKind.BAIT_TIN), first.changes)
        val second = FarmRules.nextStep(FarmRules.upgrade(rich(), UpgradeTrack.LAKE, t0), UpgradeTrack.LAKE)!!
        assertEquals(listOf(UpgradeKind.BAIT_SPEED, UpgradeKind.BAIT_TIN, UpgradeKind.LINES), second.changes)
    }

    @Test
    fun aLakeUpgradeKeepsTheBaitOnItsWay() {
        // 2 baits at t0, 20 minutes into the next one: after the first step (26 min) it comes at 26 minutes, not later.
        val w = rich().copy(lake = Lake(2, t0 - 20 * min, t0))
        assertEquals(10 * min, FarmRules.nextBaitMs(w, t0))
        val up = FarmRules.upgrade(w, UpgradeTrack.LAKE, t0)
        assertEquals(2, FarmRules.baits(up, t0))
        assertEquals(6 * min, FarmRules.nextBaitMs(up, t0))
    }

    @Test
    fun theNetTakesTurnsBetweenFasterAndBigger() {
        assertEquals(listOf(UpgradeKind.NET_SPEED, UpgradeKind.NET_SIZE, UpgradeKind.NET_SPEED, UpgradeKind.NET_SPEED), UpgradeTrack.NET.steps.map { it.keys.single() })
        var w = rich()
        assertEquals(1, FarmRules.netWaiting(w, t0 + 20 * min))
        w = FarmRules.upgrade(w, UpgradeTrack.NET, t0)
        assertEquals(15, FarmRules.netMinutes(w))
        assertEquals(1, FarmRules.netWaiting(w, t0 + 15 * min))
        assertEquals(3, FarmRules.netWaiting(w, t0 + day))
        w = FarmRules.upgrade(w, UpgradeTrack.NET, t0)
        assertEquals(4, FarmRules.netWaiting(w, t0 + day))
        assertEquals(4, FarmRules.collectNet(w, t0 + day).let { c -> listOf(Item.LAMBARI, Item.TILAPIA, Item.TUCUNARE).sumOf { c.count(it) } })
        w = maxed(w, UpgradeTrack.NET)
        assertEquals(5, FarmRules.netMinutes(w))
        assertEquals(2, FarmRules.netWaiting(w, t0 + 10 * min))
    }

    @Test
    fun upgradesCostCoinsOnlyAndNeedTheirBuildingOrStarsToShowUp() {
        // Without the coins nothing changes and nothing is charged.
        val poor = rich(coins = 10)
        UpgradeTrack.entries.forEach { track ->
            assertFalse(FarmRules.canUpgrade(poor, track))
            assertEquals(poor, FarmRules.upgrade(poor, track, t0))
            assertEquals(FarmRules.nextStep(poor, track)!!.cost - 10, FarmRules.upgradeCoinsMissing(poor, track))
        }
        // Stars are never spent.
        val bought = FarmRules.upgrade(rich(), UpgradeTrack.SOIL, t0)
        assertEquals(rich().stars, bought.stars)
        // The mill's, the lake's and the net's upgrades need their building.
        val bare = FarmWorld(coins = 90_000, stars = Building.NET.stars)
        listOf(UpgradeTrack.MILL, UpgradeTrack.OVEN, UpgradeTrack.LAKE, UpgradeTrack.NET).forEach { assertFalse(FarmRules.isOpen(bare, it)) }
        assertEquals(bare, FarmRules.upgrade(bare, UpgradeTrack.MILL, t0))
        assertTrue(FarmRules.isOpen(bare.copy(mill = Mill()), UpgradeTrack.MILL))
        assertTrue(FarmRules.isOpen(bare.copy(mill = Mill()), UpgradeTrack.OVEN))
        assertFalse(FarmRules.isOpen(bare.copy(lake = Lake()), UpgradeTrack.NET))
        // The others show up with a few stars, like the awards.
        listOf(UpgradeTrack.SOIL, UpgradeTrack.BEDS, UpgradeTrack.PASTURE, UpgradeTrack.PENS).forEach { track ->
            val few = FarmWorld(coins = 90_000, stars = track.price.stars - 1)
            assertFalse(FarmRules.isOpen(few, track))
            assertEquals(few, FarmRules.upgrade(few, track, t0))
            assertTrue(FarmRules.isOpen(few.copy(stars = track.price.stars), track))
            assertTrue(track.price.stars > Crop.CORN.stars)
        }
    }

    @Test
    fun pricesGrowAreRoundAndNeverShowTheForbiddenNumber() {
        UpgradeTrack.entries.forEach { track ->
            val costs = track.steps.indices.map { track.cost(it) }
            assertEquals(costs, costs.sorted())
            costs.forEach { c ->
                assertFalse("$track $c", c.toString().contains("1000"))
                assertTrue("$track $c", c % 5 == 0 && c > 0)
            }
        }
        assertEquals(1050, roundPrice(1000.0))
        assertEquals(10100, roundPrice(10010.0))
        assertEquals(15, roundPrice(14.0))
    }

    @Test
    fun theLookLevelFollowsTheStepsBought() {
        var w = rich()
        assertEquals(0, FarmRules.farmTier(w))
        w = FarmRules.upgrade(w, UpgradeTrack.MILL, t0)
        assertEquals(1, FarmRules.tier(w, UpgradeTrack.MILL))
        assertEquals(0, FarmRules.farmTier(w))
        repeat(3) { w = FarmRules.upgrade(w, UpgradeTrack.SOIL, t0) }
        assertEquals(3, FarmRules.tier(w, UpgradeTrack.SOIL))
        UpgradeTrack.entries.forEach { w = maxed(w, it) }
        assertEquals(FarmUpgradeValues.TIERS, FarmRules.farmTier(w))
    }

    /** A farm saved by the version before the upgrades (save version 1): a lake with 3 baits, the net, the mill grinding. */
    private val v1Save = """
        {"coins":2400,"stars":340,"version":1,
         "plots":[{"crop":"pumpkin","plantedAt":1799994000000},{"crop":"wheat","plantedAt":1799999400000,"wateredAt":1799999500000},{}],
         "pens":[{"animal":"sheep","since":1799997000000,"adopted":1799827200000,"pats":14,"lastPat":1799990000000}],
         "barn":{"wool":3,"flour":1},
         "orders":[{"items":{"wool":2},"coins":125}],
         "orderSerial":400,
         "mill":{"jobs":[{"recipe":"flour","start":1799999700000},{"recipe":"cornmeal","start":1800000420000}]},
         "lake":{"baits":3,"baitSince":1799999000000,"net":1799998000000},
         "specials":[{"animal":"sheep","count":1,"hearts":2,"coins":65}]}
    """.trimIndent()

    @Test
    fun aSaveFromBeforeTheUpgradesKeepsEverythingAndItsLakeKeepsItsSpeed() {
        val old = AppJson.decodeFromString(FarmWorld.serializer(), v1Save)
        assertEquals(1, old.version)
        assertEquals(FarmUpgrades(), old.upgrades)
        val w = FarmRules.migrate(old, t0)
        assertEquals(FarmRules.SAVE_VERSION, w.version)
        // Everything the person has stays exactly as it was.
        assertEquals(old.copy(version = w.version, upgrades = w.upgrades, pens = w.pens), w)
        // The animals only start fed (backlog item 24); the rest of each one stays.
        assertEquals(old.pens, w.pens.map { it.copy(fedUntil = null) })
        // The lake still brings a bait back every 10 minutes, as before, and holds 5.
        assertEquals(FarmUpgradeValues.OLD_LAKE_BAIT_MINUTES, FarmRules.baitMinutes(w))
        assertEquals(FarmUpgrades(baitSpeed = 20), w.upgrades)
        assertEquals(FarmRules.BAITS, FarmRules.baitMax(w))
        // 3 baits, plus one that came back in the 16 minutes since (at 10 minutes each).
        assertEquals(4, FarmRules.baits(w, t0))
        // The mill's queue and the net go on as before; nothing else was upgraded.
        assertEquals(old.mill, w.mill)
        assertEquals(1, FarmRules.millAtOnce(w))
        assertEquals(FarmRules.netWaiting(old.copy(version = 2), t0), FarmRules.netWaiting(w, t0))
        // The next lake step is the tin's: the speed steps it already has are not sold again.
        assertEquals(UpgradeKind.BAIT_TIN, FarmRules.nextStep(w, UpgradeTrack.LAKE)!!.kind)
        assertEquals(listOf(UpgradeKind.BAIT_TIN), FarmRules.nextStep(w, UpgradeTrack.LAKE)!!.changes)
        // Its speed already beats the first six steps: they only bring baits and rods, and the seventh is faster (9 min).
        var kept = w.copy(coins = 9_000_000)
        repeat(6) {
            kept = FarmRules.upgrade(kept, UpgradeTrack.LAKE, t0)
            assertEquals(FarmUpgradeValues.OLD_LAKE_BAIT_MINUTES, FarmRules.baitMinutes(kept))
        }
        assertEquals(FarmUpgradeValues.LAKE_STEPS[5].baits, FarmRules.baitMax(kept))
        assertEquals(3, FarmRules.lines(kept))
        kept = FarmRules.upgrade(kept, UpgradeTrack.LAKE, t0)
        assertEquals(9, FarmRules.baitMinutes(kept))
        // Migrating again changes nothing, and it round-trips through the save.
        assertEquals(w, FarmRules.migrate(w, t0 + day))
        assertEquals(w, AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), w)))
        // A farm without a lake gets nothing to keep: its lake, once built, starts at 30 minutes.
        val noLake = FarmRules.migrate(old.copy(lake = null), t0)
        assertEquals(FarmUpgrades(), noLake.upgrades)
        assertEquals(30, FarmRules.baitMinutes(FarmRules.build(noLake.copy(stars = 400), Building.LAKE, t0)))
    }

    /** Prints the table of prices for the backlog item and "Learn to play" (they are generated from the constants). */
    @Test
    fun printThePriceTable() {
        println("| Upgrade | Steps | Stars | First price | Last price | All steps |")
        UpgradeTrack.entries.forEach { track ->
            val costs = track.steps.indices.map { track.cost(it) }
            println("| ${track.key} | ${track.steps.size} | ${track.price.stars} | ${costs.first()} | ${costs.last()} | ${costs.sum()} |")
        }
        UpgradeTrack.entries.forEach { track -> println("${track.key}: " + track.steps.indices.joinToString(" ") { "${track.cost(it)}" }) }
    }
}
