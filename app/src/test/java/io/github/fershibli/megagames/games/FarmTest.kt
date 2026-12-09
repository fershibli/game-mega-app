package io.github.fershibli.megagames.games

import androidx.compose.ui.geometry.Rect
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.games.farm.farmPixel
import io.github.fershibli.megagames.games.farm.Achievement
import io.github.fershibli.megagames.games.farm.Animal
import io.github.fershibli.megagames.games.farm.Building
import io.github.fershibli.megagames.games.farm.Crop
import io.github.fershibli.megagames.games.farm.FarmMap
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Item
import io.github.fershibli.megagames.games.farm.FarmSprites
import io.github.fershibli.megagames.games.farm.Mill
import io.github.fershibli.megagames.games.farm.MillJob
import io.github.fershibli.megagames.games.farm.Order
import io.github.fershibli.megagames.games.farm.Plot
import io.github.fershibli.megagames.games.farm.Recipe
import io.github.fershibli.megagames.games.farm.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.fershibli.megagames.games.farm.Bobber
import io.github.fershibli.megagames.games.farm.Fish
import io.github.fershibli.megagames.games.farm.Lake
import kotlin.random.Random

class FarmTest {
    private val t0 = 1_800_000_000_000L
    private val min = 60_000L

    @Test
    fun aCropGrowsInRealTimeAndNeverWilts() {
        var w = FarmRules.plant(FarmRules.newFarm(), 0, Crop.CARROT, t0)
        assertEquals(FarmRules.START_COINS - Crop.CARROT.seedCost, w.coins)
        assertEquals(Stage.SPROUT, FarmRules.stage(w.plots[0], t0 + min))
        assertEquals(Stage.GROWING, FarmRules.stage(w.plots[0], t0 + 3 * min))
        assertEquals(Stage.RIPE, FarmRules.stage(w.plots[0], t0 + 5 * min))
        // A week later it is still ripe and waiting.
        assertEquals(Stage.RIPE, FarmRules.stage(w.plots[0], t0 + 7 * 24 * 60 * min))
        w = FarmRules.harvest(w, 0, t0 + 6 * min)
        assertEquals(FarmRules.YIELD, w.count(Item.CARROT))
        assertEquals(null, w.plots[0].crop)
    }

    @Test
    fun anUnripeCropCannotBeHarvestedAndABusyBedCannotBeSown() {
        val w = FarmRules.plant(FarmRules.newFarm(), 0, Crop.LETTUCE, t0)
        assertEquals(w, FarmRules.harvest(w, 0, t0 + min / 2))
        assertEquals(w, FarmRules.plant(w, 0, Crop.CARROT, t0))
    }

    @Test
    fun wateringMakesTheRestGrowTwiceAsFast() {
        var w = FarmRules.plant(FarmRules.newFarm().copy(stars = 1), 0, Crop.CORN, t0) // 10 minutes
        w = FarmRules.water(w, 0, t0 + 4 * min)
        // 4 minutes dry, then 3 watered minutes count as 6: ripe at 7 minutes instead of 10.
        assertEquals(Stage.GROWING, FarmRules.stage(w.plots[0], t0 + 6 * min))
        assertEquals(Stage.RIPE, FarmRules.stage(w.plots[0], t0 + 7 * min))
        assertEquals(min, FarmRules.remainingMs(w.plots[0], t0 + 6 * min))
        // Once is enough.
        assertFalse(FarmRules.canWater(w.plots[0], t0 + 5 * min))
    }

    @Test
    fun seedsNeedCoinsAndStars() {
        val poor = FarmWorld(coins = 1)
        assertEquals(poor, FarmRules.plant(poor, 0, Crop.LETTUCE, t0))
        val noStars = FarmWorld(coins = 500)
        assertEquals(noStars, FarmRules.plant(noStars, 0, Crop.PUMPKIN, t0))
        assertTrue(Crop.PUMPKIN !in FarmRules.unlocked(noStars))
        assertTrue(Crop.PUMPKIN in FarmRules.unlocked(noStars.copy(stars = 8)))
    }

    @Test
    fun animalsMakeProductsUpToThreeAndKeepTheirProgress() {
        var w = FarmRules.buyAnimal(FarmWorld(coins = 100), Animal.CHICKEN, t0)
        assertEquals(60, w.coins)
        val pen = w.pens.single()
        assertEquals(0, FarmRules.waiting(pen, t0 + 9 * min))
        assertEquals(2, FarmRules.waiting(pen, t0 + 25 * min))
        assertEquals(3, FarmRules.waiting(pen, t0 + 24 * 60 * min))
        w = FarmRules.collect(w, 0, t0 + 25 * min)
        assertEquals(2, w.count(Item.EGG))
        // The egg in the making is half done: five more minutes give the next one.
        assertEquals(1, FarmRules.waiting(w.pens[0], t0 + 30 * min))
    }

    @Test
    fun gatherAllTakesRipeCropsAndAnimalProductsTogether() {
        val w = FarmWorld(
            coins = 50,
            plots = listOf(Plot("lettuce", t0), Plot("carrot", t0), Plot("corn", t0 + 30 * min), Plot()),
            pens = listOf(Pen("chicken", t0), Pen("cow", t0)),
        )
        val now = t0 + 35 * min
        assertEquals(2, FarmRules.ripeCount(w, now))
        assertEquals(4, FarmRules.waitingCount(w, now))
        assertEquals(6, FarmRules.readyCount(w, now))
        val (after, brought) = FarmRules.gatherAll(w, now)
        assertEquals(mapOf(Item.LETTUCE to 2, Item.CARROT to 2, Item.EGG to 3, Item.MILK to 1), brought)
        assertEquals(2, after.count(Item.LETTUCE))
        assertEquals(3, after.count(Item.EGG))
        assertEquals(0, FarmRules.ripeCount(after, now))
        assertEquals(0, FarmRules.waitingCount(after, now))
        assertEquals(0, FarmRules.readyCount(after, now))
        // The corn is still growing and stays in its bed.
        assertEquals("corn", after.plots[2].crop)
    }

    @Test
    fun gatherAllWithNothingReadyChangesNothing() {
        val w = FarmWorld(coins = 5, plots = listOf(Plot("corn", t0), Plot()), pens = listOf(Pen("chicken", t0)))
        val now = t0 + 2 * min
        assertEquals(0, FarmRules.readyCount(w, now))
        val (after, brought) = FarmRules.gatherAll(w, now)
        assertEquals(w, after)
        assertTrue(brought.isEmpty())
    }

    private fun farmOf(plots: Int, pens: Int, coins: Int = 500) = FarmWorld(
        coins = coins,
        plots = List(plots) { Plot("lettuce", t0) },
        pens = List(pens) { Pen("chicken", t0) },
    )

    @Test
    fun theCostOfCollectAllGrowsWithBedsAndAnimals() {
        val start = FarmRules.gatherAllCost(farmOf(FarmRules.START_PLOTS, 0))
        assertEquals(FarmRules.GATHER_ALL_BASE + FarmRules.GATHER_ALL_PER_PLOT * FarmRules.START_PLOTS, start)
        assertTrue(FarmRules.gatherAllCost(farmOf(FarmRules.START_PLOTS + 1, 0)) > start)
        assertTrue(FarmRules.gatherAllCost(farmOf(FarmRules.START_PLOTS, 1)) > start)
        assertTrue(FarmRules.gatherAllCost(farmOf(FarmRules.START_PLOTS, 2)) > FarmRules.gatherAllCost(farmOf(FarmRules.START_PLOTS, 1)))
        // Small enough that one tap never ruins anyone: even the fullest farm pays no more than the first new bed.
        val fullest = FarmRules.gatherAllCost(farmOf(FarmRules.MAX_PLOTS, FarmRules.MAX_PENS))
        assertTrue(fullest <= FarmRules.plotCost(FarmWorld()))
    }

    @Test
    fun theCostOfWaterAllGrowsWithBedsAndIgnoresAnimals() {
        val start = FarmRules.waterAllCost(farmOf(FarmRules.START_PLOTS, 0))
        assertEquals(FarmRules.WATER_ALL_BASE + FarmRules.WATER_ALL_PER_PLOT * FarmRules.START_PLOTS, start)
        assertTrue(FarmRules.waterAllCost(farmOf(FarmRules.START_PLOTS + 1, 0)) > start)
        for (pens in 1..FarmRules.MAX_PENS) assertEquals(start, FarmRules.waterAllCost(farmOf(FarmRules.START_PLOTS, pens)))
        assertTrue(FarmRules.waterAllCost(farmOf(FarmRules.MAX_PLOTS, 0)) < FarmRules.plotCost(FarmWorld()))
    }

    @Test
    fun collectAllChargesItsCostAndTheThingsStillComeIn() {
        val w = farmOf(2, 1, coins = 50)
        val now = t0 + 40 * min
        val cost = FarmRules.gatherAllCost(w)
        assertTrue(FarmRules.canGatherAll(w, now))
        val (after, brought) = FarmRules.gatherAll(w, now)
        assertEquals(50 - cost, after.coins)
        assertEquals(4, after.count(Item.LETTUCE))
        assertTrue(brought.isNotEmpty())
    }

    @Test
    fun withoutEnoughCoinsCollectAllDoesNothingAndNothingIsLost() {
        val rich = farmOf(2, 1)
        val now = t0 + 40 * min
        val cost = FarmRules.gatherAllCost(rich)
        val w = rich.copy(coins = cost - 1)
        assertFalse(FarmRules.canGatherAll(w, now))
        val (after, brought) = FarmRules.gatherAll(w, now)
        assertEquals(w, after)
        assertTrue(brought.isEmpty())
        // One by one is still free, with the same coins.
        val one = FarmRules.harvest(w, 0, now)
        assertEquals(w.coins, one.coins)
        assertEquals(FarmRules.YIELD, one.count(Item.LETTUCE))
        assertEquals(w.coins, FarmRules.collect(w, 0, now).coins)
        // With exactly the cost it works and leaves nothing.
        val exact = rich.copy(coins = cost)
        assertEquals(0, FarmRules.gatherAll(exact, now).first.coins)
    }

    @Test
    fun nothingReadyCostsNothing() {
        val w = farmOf(3, 1, coins = 50)
        val now = t0 + min / 2
        assertFalse(FarmRules.canGatherAll(w, now))
        assertEquals(w to emptyMap<Item, Int>(), FarmRules.gatherAll(w, now))
    }

    @Test
    fun waterAllChargesOnlyForBedsAndWaters() {
        val w = FarmWorld(
            coins = 40,
            plots = listOf(Plot("corn", t0), Plot("carrot", t0), Plot()),
            pens = listOf(Pen("chicken", t0), Pen("cow", t0), Pen("sheep", t0)),
        )
        val now = t0 + min
        assertEquals(2, FarmRules.thirstyCount(w, now))
        val after = FarmRules.waterAll(w, now)
        assertEquals(40 - (FarmRules.WATER_ALL_BASE + FarmRules.WATER_ALL_PER_PLOT * 3), after.coins)
        assertEquals(0, FarmRules.thirstyCount(after, now))
        // Nothing thirsty any more: no charge.
        assertEquals(after, FarmRules.waterAll(after, now))
    }

    @Test
    fun withoutEnoughCoinsWaterAllDoesNothingAndASingleBedIsFree() {
        val w = FarmWorld(coins = 0, plots = listOf(Plot("corn", t0), Plot("carrot", t0)))
        val now = t0 + min
        assertFalse(FarmRules.canWaterAll(w, now))
        assertEquals(w, FarmRules.waterAll(w, now))
        val one = FarmRules.water(w, 0, now)
        assertEquals(0, one.coins)
        assertEquals(now, one.plots[0].wateredAt)
    }

    @Test
    fun theMarketBuysAndOrdersPayMoreWithAStar() {
        var w = FarmWorld(coins = 0, barn = mapOf("carrot" to 4, "egg" to 1), orders = listOf(Order(mapOf("carrot" to 3), 30)))
        w = FarmRules.sell(w, Item.EGG, 5)
        assertEquals(Item.EGG.price, w.coins)
        assertEquals(0, w.count(Item.EGG))
        assertTrue(FarmRules.canDeliver(w, w.orders[0]))
        w = FarmRules.deliver(w, 0)
        assertEquals(Item.EGG.price + 30, w.coins)
        assertEquals(1, w.stars)
        assertEquals(1, w.count(Item.CARROT))
        assertEquals(FarmRules.ORDERS, w.orders.size)
    }

    @Test
    fun ordersAskForThingsTheFarmCanMakeAndPayMoreThanTheMarket() {
        var w = FarmRules.newFarm()
        repeat(40) { i ->
            val order = FarmRules.newOrder(w, i)
            val value = order.items.entries.sumOf { (k, n) -> Item.fromKey(k)!!.price * n }
            assertTrue(order.coins > value)
            order.items.keys.forEach { assertTrue(it, Item.fromKey(it) in FarmRules.available(w)) }
        }
        w = FarmRules.skip(w, 0)
        assertEquals(FarmRules.ORDERS, w.orders.size)
    }

    @Test
    fun theFieldGrowsUpToTwelveBeds() {
        var w = FarmRules.plant(FarmWorld(coins = 9_999), 0, Crop.LETTUCE, 0L)
        while (w.plots.size < FarmRules.MAX_PLOTS) w = FarmRules.buyPlot(w)
        assertEquals(w, FarmRules.buyPlot(w))
    }

    @Test
    fun aNewBedNeedsSomethingGrowingSoTheFarmCanNeverGetStuck() {
        // A bare field: the last coins can't go on a bed nobody can sow afterwards.
        val bare = FarmWorld(coins = 30)
        assertFalse(FarmRules.canBuyPlot(bare))
        assertEquals(bare, FarmRules.buyPlot(bare))
        // With a crop in the ground the bed is sold, and its harvest brings coins back.
        val growing = FarmRules.plant(bare, 0, Crop.LETTUCE, 0L)
        assertTrue(FarmRules.canBuyPlot(growing))
        val bought = FarmRules.buyPlot(growing)
        assertEquals(FarmRules.START_PLOTS + 1, bought.plots.size)
        assertEquals(growing.coins - FarmRules.plotCost(growing), bought.coins)
        assertFalse(FarmRules.canBuyPlot(FarmRules.plant(FarmWorld(coins = 10), 0, Crop.LETTUCE, 0L)))
    }

    @Test
    fun aFarmLeftWithNothingGetsTheCoinsForOneSeed() {
        val stuck = FarmWorld(coins = 1)
        assertEquals(Crop.LETTUCE.seedCost, FarmRules.rescue(stuck).coins)
        // Anything that can still bring coins back means it isn't stuck.
        assertEquals(1, FarmRules.rescue(FarmRules.plant(FarmWorld(coins = 3), 0, Crop.LETTUCE, 0L).copy(coins = 1)).coins)
        assertEquals(1, FarmRules.rescue(stuck.copy(barn = mapOf("egg" to 1))).coins)
        assertEquals(1, FarmRules.rescue(stuck.copy(pens = listOf(Pen("chicken", 0L)))).coins)
        assertEquals(30, FarmRules.rescue(FarmWorld()).coins)
    }

    @Test
    fun theAnimalsStandOnTheirOwnGroundAwayFromTheBeds() {
        val lastBedRow = FarmMap.plots.maxOf { it.second }
        // A strip of grass lies between the field and the paddock, which holds every animal.
        assertTrue(FarmMap.paddockRows.first > lastBedRow + 1)
        FarmMap.pens.forEach { assertTrue(it.second in FarmMap.paddockRows) }
        assertTrue(FarmMap.plots.none { it.second in FarmMap.paddockRows })
        // A tap on a bed or an animal always finds that one, never a neighbour of the other kind.
        val grid = FarmMap.grid(800f, 1200f, FarmMap.columns(FarmMap.plots.size, FarmMap.pens.size))
        FarmMap.plots.forEachIndexed { i, (c, r) -> assertEquals(true to i, FarmMap.hit(grid, grid.center(c, r), FarmMap.plots.size, FarmMap.pens.size)) }
        FarmMap.pens.forEachIndexed { i, (c, r) -> assertEquals(false to i, FarmMap.hit(grid, grid.center(c, r), FarmMap.plots.size, FarmMap.pens.size)) }
    }

    // The mill, wheat and the Build list.

    private fun withMill(coins: Int = 0, barn: Map<String, Int> = emptyMap(), jobs: List<MillJob> = emptyList()) =
        FarmWorld(coins = coins, stars = 6, barn = barn, mill = Mill(jobs))

    @Test
    fun theMillNeedsSixStarsAnd120CoinsAndIsBuiltOnlyOnce() {
        assertEquals(6, Building.MILL.stars)
        assertEquals(120, Building.MILL.cost)
        val fewStars = FarmWorld(coins = 500, stars = 5)
        assertFalse(FarmRules.canBuild(fewStars, Building.MILL))
        assertEquals(1, FarmRules.starsMissing(fewStars, Building.MILL))
        assertEquals(fewStars, FarmRules.build(fewStars, Building.MILL, t0))
        val fewCoins = FarmWorld(coins = 119, stars = 8)
        assertFalse(FarmRules.canBuild(fewCoins, Building.MILL))
        assertEquals(0, FarmRules.starsMissing(fewCoins, Building.MILL))
        assertEquals(fewCoins, FarmRules.build(fewCoins, Building.MILL, t0))
        val ready = FarmWorld(coins = 130, stars = 6)
        assertEquals(listOf(Building.MILL, Building.LAKE, Building.NET), FarmRules.toBuild(ready))
        val built = FarmRules.build(ready, Building.MILL, t0)
        assertEquals(10, built.coins)
        assertNotNull(built.mill)
        assertTrue(FarmRules.isBuilt(built, Building.MILL))
        // The mill leaves the list, and nothing is charged twice.
        assertEquals(listOf(Building.LAKE, Building.NET), FarmRules.toBuild(built))
        val rich = built.copy(coins = 999)
        assertEquals(rich, FarmRules.build(rich, Building.MILL, t0))
    }

    @Test
    fun wheatIsOfferedOnlyOnceTheMillIsBuilt() {
        assertEquals(7, Crop.WHEAT.seedCost)
        assertEquals(15, Crop.WHEAT.minutes)
        assertEquals(9, Item.WHEAT.price)
        val rich = FarmWorld(coins = 200, stars = 8)
        assertTrue(Crop.WHEAT !in FarmRules.unlocked(rich))
        assertEquals(rich, FarmRules.plant(rich, 0, Crop.WHEAT, t0))
        val milled = FarmRules.build(rich, Building.MILL, t0)
        assertTrue(Crop.WHEAT in FarmRules.unlocked(milled))
        var w = FarmRules.plant(milled, 0, Crop.WHEAT, t0)
        assertEquals(milled.coins - 7, w.coins)
        assertEquals(Stage.SPROUT, FarmRules.stage(w.plots[0], t0 + 5 * min))
        assertEquals(Stage.GROWING, FarmRules.stage(w.plots[0], t0 + 8 * min))
        assertEquals(Stage.GROWING, FarmRules.stage(w.plots[0], t0 + 14 * min))
        assertEquals(Stage.RIPE, FarmRules.stage(w.plots[0], t0 + 15 * min))
        w = FarmRules.harvest(w, 0, t0 + 15 * min)
        assertEquals(FarmRules.YIELD, w.count(Item.WHEAT))
    }

    @Test
    fun grindingTakesTheIngredientsAndFinishesAfterItsTime() {
        assertEquals(2, Recipe.CORN_MEAL.amount)
        assertEquals(10, Recipe.CORN_MEAL.minutes)
        assertEquals(22, Item.CORN_MEAL.price)
        assertEquals(2, Recipe.FLOUR.amount)
        assertEquals(12, Recipe.FLOUR.minutes)
        assertEquals(26, Item.FLOUR.price)
        var w = withMill(barn = mapOf("corn" to 5, "egg" to 1))
        w = FarmRules.grind(w, Recipe.CORN_MEAL, t0)
        assertEquals(3, w.count(Item.CORN))
        assertEquals(1, w.count(Item.EGG))
        assertEquals(1, FarmRules.millJobs(w))
        assertTrue(FarmRules.millWorking(w, t0 + min))
        assertEquals(0.5f, FarmRules.millProgress(w, t0 + 5 * min), 0.001f)
        assertEquals(5 * min, FarmRules.millRemainingMs(w, t0 + 5 * min))
        assertEquals(0, FarmRules.millDone(w, t0 + 9 * min))
        // Nothing to collect yet: the barn gets nothing.
        assertEquals(w, FarmRules.collectMill(w, t0 + 9 * min))
        assertEquals(1, FarmRules.millDone(w, t0 + 10 * min))
        assertFalse(FarmRules.millWorking(w, t0 + 10 * min))
        w = FarmRules.collectMill(w, t0 + 10 * min)
        assertEquals(1, w.count(Item.CORN_MEAL))
        assertEquals(0, FarmRules.millJobs(w))
        // A sack that is ready waits for as long as it takes, and nothing spoils.
        val later = FarmRules.grind(withMill(barn = mapOf("wheat" to 2)), Recipe.FLOUR, t0)
        assertEquals(1, FarmRules.millDone(later, t0 + 30 * 24 * 60 * min))
        assertEquals(1, FarmRules.collectMill(later, t0 + 30 * 24 * 60 * min).count(Item.FLOUR))
    }

    @Test
    fun theMillRefusesWithoutIngredientsOrWithoutAMill() {
        val short = withMill(barn = mapOf("corn" to 1))
        assertEquals(1, FarmRules.missing(short, Recipe.CORN_MEAL))
        assertEquals(2, FarmRules.missing(short, Recipe.FLOUR))
        assertFalse(FarmRules.canGrind(short, Recipe.CORN_MEAL))
        assertEquals(short, FarmRules.grind(short, Recipe.CORN_MEAL, t0))
        assertEquals(short, FarmRules.grind(short, Recipe.FLOUR, t0))
        val noMill = FarmWorld(barn = mapOf("corn" to 9))
        assertFalse(FarmRules.canGrind(noMill, Recipe.CORN_MEAL))
        assertEquals(noMill, FarmRules.grind(noMill, Recipe.CORN_MEAL, t0))
        assertEquals(noMill, FarmRules.collectMill(noMill, t0))
        assertEquals(0, FarmRules.missing(withMill(barn = mapOf("corn" to 2)), Recipe.CORN_MEAL))
    }

    @Test
    fun theMillWorksOnOneRecipeAtATimeAndQueuesUpToThree() {
        var w = withMill(barn = mapOf("corn" to 20, "wheat" to 20))
        w = FarmRules.grind(w, Recipe.CORN_MEAL, t0)
        w = FarmRules.grind(w, Recipe.FLOUR, t0 + min)
        w = FarmRules.grind(w, Recipe.CORN_MEAL, t0 + 2 * min)
        assertEquals(3, FarmRules.millJobs(w))
        // The fourth is refused and takes nothing from the barn.
        assertFalse(FarmRules.canGrind(w, Recipe.CORN_MEAL))
        assertEquals(w, FarmRules.grind(w, Recipe.CORN_MEAL, t0 + 3 * min))
        // One after the other: 10 minutes, then 12, then 10.
        assertEquals(listOf(t0, t0 + 10 * min, t0 + 22 * min), w.mill!!.jobs.map { it.start })
        assertEquals(Item.CORN_MEAL, FarmRules.millCurrent(w, t0 + 5 * min)!!.kind.output)
        assertEquals(Item.FLOUR, FarmRules.millCurrent(w, t0 + 11 * min)!!.kind.output)
        assertEquals(1, FarmRules.millDone(w, t0 + 11 * min))
        // Collecting takes what is done and the rest goes on grinding.
        val part = FarmRules.collectMill(w, t0 + 25 * min)
        assertEquals(1, part.count(Item.CORN_MEAL))
        assertEquals(1, part.count(Item.FLOUR))
        assertEquals(1, FarmRules.millJobs(part))
        assertEquals(Item.CORN_MEAL, FarmRules.millCurrent(part, t0 + 25 * min)!!.kind.output)
        // Room again: a new job waits for the one running.
        val again = FarmRules.grind(part, Recipe.FLOUR, t0 + 25 * min)
        assertEquals(t0 + 32 * min, again.mill!!.jobs.last().start)
    }

    @Test
    fun aNewJobOnAnIdleMillStartsNowEvenAfterLongRests() {
        var w = withMill(barn = mapOf("corn" to 4))
        w = FarmRules.grind(w, Recipe.CORN_MEAL, t0)
        val later = t0 + 3 * 24 * 60 * min
        w = FarmRules.collectMill(w, later)
        w = FarmRules.grind(w, Recipe.CORN_MEAL, later)
        assertEquals(later, w.mill!!.jobs.single().start)
        assertEquals(0f, FarmRules.millProgress(w, later), 0.001f)
    }

    @Test
    fun collectAllAlsoBringsTheMillsSacksAndTheButtonCountsThem() {
        val w = FarmWorld(
            coins = 5, stars = 6, plots = listOf(Plot("lettuce", t0), Plot()),
            mill = Mill(listOf(MillJob("cornmeal", t0), MillJob("flour", t0 + 10 * min), MillJob("cornmeal", t0 + 22 * min))),
        )
        val now = t0 + 25 * min
        assertEquals(1, FarmRules.ripeCount(w, now))
        assertEquals(2, FarmRules.millDone(w, now))
        assertEquals(3, FarmRules.readyCount(w, now))
        val (after, brought) = FarmRules.gatherAll(w, now)
        assertEquals(mapOf(Item.LETTUCE to 2, Item.CORN_MEAL to 1, Item.FLOUR to 1), brought)
        assertEquals(1, after.count(Item.CORN_MEAL))
        assertEquals(1, FarmRules.millJobs(after))
        assertEquals(0, FarmRules.readyCount(after, now))
        // The mill alone is enough to light the button.
        assertEquals(1, FarmRules.readyCount(withMill(jobs = listOf(MillJob("flour", t0))), t0 + 12 * min))
        assertEquals(0, FarmRules.readyCount(withMill(jobs = listOf(MillJob("flour", t0))), t0 + 11 * min))
    }

    @Test
    fun theNeighboursAskForTheMillsProductsOnlyOnceItIsBuilt() {
        val plain = FarmWorld(stars = 8)
        assertTrue(Item.CORN_MEAL !in FarmRules.available(plain))
        assertTrue(Item.WHEAT !in FarmRules.available(plain))
        val milled = FarmRules.build(plain.copy(coins = 200), Building.MILL, t0)
        assertTrue(FarmRules.available(milled).containsAll(listOf(Item.WHEAT, Item.CORN_MEAL, Item.FLOUR)))
        val asked = HashSet<String>()
        repeat(120) { i ->
            val order = FarmRules.newOrder(milled, i)
            val value = order.items.entries.sumOf { (k, n) -> Item.fromKey(k)!!.price * n }
            assertTrue(order.coins > value)
            order.items.keys.forEach { assertTrue(it, Item.fromKey(it) in FarmRules.available(milled)) }
            asked += order.items.keys
        }
        assertTrue("cornmeal" in asked)
        assertTrue("flour" in asked)
        // Before the mill, no order mentions them.
        repeat(120) { i -> FarmRules.newOrder(plain, i).items.keys.forEach { assertTrue(it, it != "cornmeal" && it != "flour" && it != "wheat") } }
        // And they can be delivered like anything else.
        var w = milled.copy(barn = mapOf("flour" to 2), orders = listOf(Order(mapOf("flour" to 2), 90)))
        assertTrue(FarmRules.canDeliver(w, w.orders[0]))
        w = FarmRules.deliver(w, 0)
        assertEquals(milled.stars + 1, w.stars)
        assertEquals(0, w.count(Item.FLOUR))
    }

    @Test
    fun anOldFarmLoadsUnchangedAndGetsTheMillWhenItReachesTheStars() {
        val old = """{"coins":42,"stars":3,"plots":[{"crop":"corn","plantedAt":5}],"pens":[{"animal":"cow","since":7}],"barn":{"corn":4,"egg":1},"orders":[{"items":{"egg":1},"coins":20}],"orderSerial":9}"""
        val w = AppJson.decodeFromString(FarmWorld.serializer(), old)
        assertNull(w.mill)
        assertEquals(42, w.coins)
        assertEquals(3, w.stars)
        assertEquals(4, w.count(Item.CORN))
        assertEquals("corn", w.plots.single().crop)
        assertEquals(listOf(Building.MILL, Building.LAKE, Building.NET), FarmRules.toBuild(w))
        assertEquals(2, FarmRules.starsMissing(w.copy(stars = 4), Building.MILL))
        val grown = FarmRules.build(w.copy(stars = 6, coins = 120), Building.MILL, t0)
        assertNotNull(grown.mill)
        // A farm with a mill round-trips through the save.
        val ground = FarmRules.grind(grown.copy(barn = mapOf("corn" to 2)), Recipe.CORN_MEAL, t0)
        val back = AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), ground))
        assertEquals(ground, back)
        assertEquals("cornmeal", back.mill!!.jobs[0].recipe)
    }

    @Test
    fun savedKeysNeverChange() {
        val items = Item.entries.associate { it.name to it.key }
        assertEquals("lettuce", items["LETTUCE"])
        assertEquals("corn", items["CORN"])
        assertEquals("wool", items["WOOL"])
        assertEquals("wheat", items["WHEAT"])
        assertEquals("cornmeal", items["CORN_MEAL"])
        assertEquals("flour", items["FLOUR"])
        assertEquals("wheat", Crop.WHEAT.key)
        assertEquals("mill", Building.MILL.key)
        assertEquals(listOf("cornmeal", "flour"), Recipe.entries.map { it.key })
        assertEquals(Item.entries.size, Item.entries.map { it.key }.toSet().size)
        assertEquals(Crop.entries.size, Crop.entries.map { it.key }.toSet().size)
    }

    @Test
    fun aMillWithJobsKeepsTheFarmFromBeingStuck() {
        val busy = FarmWorld(coins = 0, stars = 6, mill = Mill(listOf(MillJob("flour", t0))))
        assertEquals(0, FarmRules.rescue(busy).coins)
        assertEquals(Crop.LETTUCE.seedCost, FarmRules.rescue(busy.copy(mill = Mill())).coins)
    }

    @Test
    fun theMillStandsInAnEmptySpotWithoutGrowingTheFarmAndItsPictureTurns() {
        // The farm is as wide as before, whatever is built.
        assertEquals(7, FarmMap.columns(FarmRules.START_PLOTS, 0))
        val grid = FarmMap.grid(800f, 1200f, FarmMap.columns(FarmRules.START_PLOTS, 0))
        val bounds = FarmMap.millBounds(grid)
        assertTrue("$bounds", bounds.left >= 0f)
        assertTrue("$bounds", bounds.right <= 800f)
        assertTrue("$bounds", bounds.top >= 0f)
        // It stands clear of every bed and animal (a bed's picture is about one tile wide).
        val cells = FarmMap.plots + FarmMap.pens
        assertTrue(cells.all { (c, r) -> grid.center(c, r).x - grid.tileW / 2 >= bounds.right || grid.center(c, r).y - grid.tileW > bounds.bottom })
        // At least two sail frames, all the same size.
        val frames = FarmSprites.mill
        assertTrue(frames.size >= 2)
        assertEquals(1, frames.map { it.width to it.height }.toSet().size)
    }

    // The lake.

    /** A random source whose numbers are fixed, to choose the bite time and the fish. */
    private class FixedRandom(private val long: Long, private val int: Int) : Random() {
        override fun nextBits(bitCount: Int) = 0
        override fun nextLong(until: Long) = long.coerceIn(0, until - 1)
        override fun nextInt(until: Int) = int.coerceIn(0, until - 1)
    }

    private fun withLake(stars: Int = 10, barn: Map<String, Int> = emptyMap(), lake: Lake = Lake(FarmRules.BAITS, t0)) =
        FarmWorld(coins = 0, stars = stars, barn = barn, lake = lake)

    @Test
    fun theLakeNeedsTenStarsAnd200CoinsAndStartsWithAFullBaitTin() {
        assertEquals(10, Building.LAKE.stars)
        assertEquals(200, Building.LAKE.cost)
        val fewStars = FarmWorld(coins = 500, stars = 9)
        assertFalse(FarmRules.canBuild(fewStars, Building.LAKE))
        assertEquals(fewStars, FarmRules.build(fewStars, Building.LAKE, t0))
        val fewCoins = FarmWorld(coins = 199, stars = 10)
        assertEquals(fewCoins, FarmRules.build(fewCoins, Building.LAKE, t0))
        val built = FarmRules.build(FarmWorld(coins = 210, stars = 10), Building.LAKE, t0)
        assertEquals(10, built.coins)
        assertEquals(FarmRules.BAITS, FarmRules.baits(built, t0))
        assertTrue(FarmRules.isBuilt(built, Building.LAKE))
        assertEquals(built.copy(coins = 999), FarmRules.build(built.copy(coins = 999), Building.LAKE, t0))
    }

    @Test
    fun theNetIsFreeButNeedsFifteenStarsAndTheLake() {
        assertEquals(0, Building.NET.cost)
        assertEquals(15, Building.NET.stars)
        // No lake: not even fifteen stars are enough.
        val noLake = FarmWorld(coins = 0, stars = 20)
        assertFalse(FarmRules.isUnlocked(noLake, Building.NET))
        assertEquals(noLake, FarmRules.build(noLake, Building.NET, t0))
        // A lake but too few stars.
        val fewStars = withLake(stars = 14)
        assertFalse(FarmRules.canBuild(fewStars, Building.NET))
        assertEquals(1, FarmRules.starsMissing(fewStars, Building.NET))
        // Both: it is placed for free and starts fishing now.
        val ready = withLake(stars = 15)
        assertTrue(FarmRules.canBuild(ready, Building.NET))
        val built = FarmRules.build(ready, Building.NET, t0)
        assertEquals(0, built.coins)
        assertEquals(t0, built.lake!!.net)
        assertTrue(FarmRules.isBuilt(built, Building.NET))
        // With the mill, the lake and the net, nothing is left to build.
        assertTrue(FarmRules.toBuild(built.copy(mill = Mill())).isEmpty())
    }

    @Test
    fun eachCastUsesABaitAndOneComesBackEveryTenMinutesUpToFive() {
        var w = withLake()
        val random = FixedRandom(0, 0)
        repeat(FarmRules.BAITS) { w = FarmRules.cast(w, t0, random)!!.first }
        assertEquals(0, FarmRules.baits(w, t0))
        assertFalse(FarmRules.canCast(w, t0))
        assertNull(FarmRules.cast(w, t0, random))
        assertEquals(FarmRules.BAIT_MINUTES * min, FarmRules.nextBaitMs(w, t0))
        assertEquals(3 * min, FarmRules.nextBaitMs(w, t0 + 7 * min))
        assertEquals(1, FarmRules.baits(w, t0 + 10 * min))
        assertEquals(2, FarmRules.baits(w, t0 + 25 * min))
        // A cast now keeps the next bait's progress: it still comes at 30 minutes.
        w = FarmRules.cast(w, t0 + 25 * min, random)!!.first
        assertEquals(1, FarmRules.baits(w, t0 + 25 * min))
        assertEquals(5 * min, FarmRules.nextBaitMs(w, t0 + 25 * min))
        assertEquals(2, FarmRules.baits(w, t0 + 30 * min))
        // Never more than five, however long it rests.
        assertEquals(FarmRules.BAITS, FarmRules.baits(w, t0 + 7 * 24 * 60 * min))
        assertEquals(0L, FarmRules.nextBaitMs(w, t0 + 7 * 24 * 60 * min))
        // A full tin starts its clock at the cast.
        val full = FarmRules.cast(withLake(), t0 + 90 * min, random)!!.first
        assertEquals(FarmRules.BAITS - 1, FarmRules.baits(full, t0 + 90 * min))
        assertEquals(FarmRules.BAITS, FarmRules.baits(full, t0 + 100 * min))
        // A bait given back (the card closed before a catch) goes back to the tin.
        assertEquals(FarmRules.BAITS, FarmRules.baits(FarmRules.returnBait(full, t0 + 91 * min), t0 + 91 * min))
        assertNull(FarmRules.cast(FarmWorld(), t0, random))
    }

    @Test
    fun aFishBitesBetweenThreeAndEightSecondsScaledByThePace() {
        val w = withLake()
        val early = FarmRules.cast(w, t0, FixedRandom(0, 0))!!.second
        assertEquals(t0 + FarmRules.BITE_MIN_MS, early.biteAt)
        val late = FarmRules.cast(w, t0, FixedRandom(Long.MAX_VALUE, 0))!!.second
        assertEquals(t0 + FarmRules.BITE_MAX_MS, late.biteAt)
        // A calm pace waits twice as long.
        val calm = FarmRules.cast(w, t0, FixedRandom(Long.MAX_VALUE, 0), pace = 2f)!!.second
        assertEquals(t0 + 2 * FarmRules.BITE_MAX_MS, calm.biteAt)
        // Any random source stays inside the bounds.
        repeat(200) { seed ->
            val c = FarmRules.cast(w, t0, Random(seed))!!.second
            assertTrue(c.biteAt - t0 in FarmRules.BITE_MIN_MS..FarmRules.BITE_MAX_MS)
        }
    }

    @Test
    fun pullingWhileTheFishBitesCatchesItAndALatePullLosesNothing() {
        val (cast0, cast) = FarmRules.cast(withLake(barn = mapOf("egg" to 2)), t0, FixedRandom(2_000, 60))!!
        assertEquals(Fish.TILAPIA, cast.fish)
        val bite = cast.biteAt
        assertEquals(Bobber.WAITING, FarmRules.bobber(cast, bite - 1))
        assertEquals(Bobber.BITE, FarmRules.bobber(cast, bite))
        assertEquals(Bobber.BITE, FarmRules.bobber(cast, bite + FarmRules.PULL_MS))
        assertEquals(Bobber.GONE, FarmRules.bobber(cast, bite + FarmRules.PULL_MS + 1))
        // A calmer pace gives longer to pull.
        assertEquals(Bobber.BITE, FarmRules.bobber(cast, bite + 2 * FarmRules.PULL_MS, window = 2f))
        // Too early: nothing happens.
        assertEquals(cast0 to null, FarmRules.pull(cast0, cast, bite - 1))
        // In time: the fish goes to the barn.
        val (caught, fish) = FarmRules.pull(cast0, cast, bite + 2_000)
        assertEquals(Fish.TILAPIA, fish)
        assertEquals(1, caught.count(Item.TILAPIA))
        assertEquals(2, caught.count(Item.EGG))
        // Too late: the fish swims away, and the coins and the barn stay as they were.
        val (after, none) = FarmRules.pull(cast0, cast, bite + FarmRules.PULL_MS + 1)
        assertNull(none)
        assertEquals(cast0, after)
        assertEquals(cast0.coins, after.coins)
    }

    @Test
    fun theFishAreBrazilianRiverFishAndTheTucunareIsTheRarest() {
        assertEquals(6, Item.LAMBARI.price)
        assertEquals(14, Item.TILAPIA.price)
        assertEquals(30, Item.TUCUNARE.price)
        assertEquals(Fish.LAMBARI, FarmRules.pickFish(FixedRandom(0, 0)))
        assertEquals(Fish.TUCUNARE, FarmRules.pickFish(FixedRandom(0, Int.MAX_VALUE)))
        val counts = HashMap<Fish, Int>()
        val random = Random(7)
        repeat(3_000) { counts.merge(FarmRules.pickFish(random), 1, Int::plus) }
        assertTrue(counts.toString(), counts.getValue(Fish.LAMBARI) > counts.getValue(Fish.TILAPIA))
        assertTrue(counts.toString(), counts.getValue(Fish.TILAPIA) > counts.getValue(Fish.TUCUNARE))
        assertTrue(counts.toString(), counts.getValue(Fish.TUCUNARE) > 0)
    }

    @Test
    fun theNetCatchesAFishEveryTwentyMinutesKeepsThreeAndCollectAllTakesThem() {
        val w = FarmRules.build(withLake(stars = 15), Building.NET, t0).copy(coins = 50)
        assertEquals(0, FarmRules.netWaiting(w, t0 + 19 * min))
        assertEquals(1, FarmRules.netWaiting(w, t0 + 20 * min))
        assertEquals(2, FarmRules.netWaiting(w, t0 + 45 * min))
        // Never more than three, however long it waits.
        assertEquals(FarmRules.MAX_WAITING, FarmRules.netWaiting(w, t0 + 7 * 24 * 60 * min))
        // What it holds never changes between two looks.
        assertEquals(FarmRules.netReady(w, t0 + 45 * min), FarmRules.netReady(w, t0 + 45 * min))
        assertEquals(2, FarmRules.netReady(w, t0 + 45 * min).values.sum())
        assertEquals(2, FarmRules.readyCount(w, t0 + 45 * min))
        // Collect all brings them; the next fish keeps its progress.
        val (after, brought) = FarmRules.gatherAll(w, t0 + 45 * min)
        assertEquals(2, brought.values.sum())
        assertTrue(brought.keys.all { item -> Fish.entries.any { it.item == item } })
        assertEquals(0, FarmRules.netWaiting(after, t0 + 45 * min))
        assertEquals(15 * min, FarmRules.netRemainingMs(after, t0 + 45 * min))
        assertEquals(1, FarmRules.netWaiting(after, t0 + 60 * min))
        // A full net starts afresh.
        val full = FarmRules.collectNet(w, t0 + 90 * min)
        assertEquals(3, Fish.entries.sumOf { full.count(it.item) })
        assertEquals(t0 + 90 * min, full.lake!!.net)
        // The rod still works beside the net.
        assertNotNull(FarmRules.cast(full, t0 + 90 * min, Random(1)))
        // A lake without a net has nothing to gather.
        assertEquals(0, FarmRules.readyCount(withLake(), t0 + 7 * 24 * 60 * min))
    }

    @Test
    fun theNeighboursAskForFishOnlyOnceTheLakeIsBuilt() {
        val plain = FarmWorld(stars = 12)
        val fish = Fish.entries.map { it.item }
        assertTrue(fish.none { it in FarmRules.available(plain) })
        val lake = FarmRules.build(plain.copy(coins = 200), Building.LAKE, t0)
        assertTrue(FarmRules.available(lake).containsAll(fish))
        val asked = HashSet<String>()
        repeat(150) { i ->
            val order = FarmRules.newOrder(lake, i)
            val value = order.items.entries.sumOf { (k, n) -> Item.fromKey(k)!!.price * n }
            assertTrue(order.coins > value)
            asked += order.items.keys
        }
        assertTrue(asked.toString(), fish.all { it.key in asked })
        repeat(150) { i -> FarmRules.newOrder(plain, i).items.keys.forEach { k -> assertTrue(k, fish.none { it.key == k }) } }
        var w = lake.copy(barn = mapOf("tucunare" to 1), orders = listOf(Order(mapOf("tucunare" to 1), 50)))
        w = FarmRules.deliver(w, 0)
        assertEquals(lake.stars + 1, w.stars)
        assertEquals(0, w.count(Item.TUCUNARE))
    }

    @Test
    fun aFarmWithALakeIsNeverStuck() {
        val lake = FarmWorld(coins = 0, stars = 10, lake = Lake(0, t0))
        assertEquals(0, FarmRules.rescue(lake).coins)
        assertEquals(Crop.LETTUCE.seedCost, FarmRules.rescue(lake.copy(lake = null)).coins)
    }

    @Test
    fun anOldFarmLoadsWithoutALakeAndALakeRoundTripsThroughTheSave() {
        val old = """{"coins":42,"stars":3,"plots":[{"crop":"corn","plantedAt":5}],"barn":{"corn":4},"orders":[],"orderSerial":9,"mill":{"jobs":[]}}"""
        val w = AppJson.decodeFromString(FarmWorld.serializer(), old)
        assertNull(w.lake)
        assertNotNull(w.mill)
        assertEquals(42, w.coins)
        assertEquals(0, FarmRules.baits(w, t0))
        val lake = w.copy(stars = 15, lake = Lake(2, t0, net = t0 + min), barn = mapOf("tilapia" to 3))
        val back = AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), lake))
        assertEquals(lake, back)
        // New keys, never to change.
        assertEquals(listOf("lambari", "tilapia", "tucunare"), Fish.entries.map { it.item.key })
        assertEquals("lake", Building.LAKE.key)
        assertEquals("net", Building.NET.key)
        assertEquals(Item.entries.size, Item.entries.map { it.key }.toSet().size)
    }

    @Test
    fun theLakeLiesInTheGrassBesideThePaddockAndTheFarmDoesNotGrow() {
        for ((plots, pens) in listOf(FarmRules.START_PLOTS to 0, FarmRules.START_PLOTS to 3, FarmRules.MAX_PLOTS to FarmRules.MAX_PENS)) {
            val columns = FarmMap.columns(plots, pens)
            val grid = FarmMap.grid(800f, 1200f, columns)
            val lake = FarmMap.lakeBounds(grid, columns)
            assertTrue("$lake", lake.left >= 0f && lake.right <= 800f && lake.top >= 0f && lake.bottom <= 1200f)
            // Beyond the paddock's right-hand fence: every point of the water's edge is past the map's last column.
            for (k in 0 until 36) {
                val a = k * Math.PI / 18
                val edge = androidx.compose.ui.geometry.Offset(
                    (lake.center.x + Math.cos(a) * lake.width / 2).toFloat(),
                    (lake.center.y + Math.sin(a) * lake.height / 2).toFloat(),
                )
                val (c, _) = grid.toMap(edge)
                assertTrue("$edge → $c of $columns", c > columns)
            }
            // Clear of every bed and animal, and of the mill.
            for ((c, r) in FarmMap.plots.take(plots) + FarmMap.pens.take(pens)) {
                assertFalse("$c,$r", lake.contains(grid.center(c, r)))
            }
            assertFalse(lake.overlaps(FarmMap.millBounds(grid)))
        }
        // The new pictures exist and the fish have pictures.
        Fish.entries.forEach { assertNotNull(FarmSprites.products[it.item]) }
        assertTrue(FarmSprites.shimmer.size >= 2 && FarmSprites.ripples.size >= 2)
    }

    @Test
    fun theTruckAndTheMailboxStandRightOfTheHouseClearOfEverythingAtAnyFarmSize() {
        for ((w, h) in listOf(800f to 1200f, 400f to 700f)) {
            for ((plots, pens) in listOf(FarmRules.START_PLOTS to 0, FarmRules.START_PLOTS to 3, FarmRules.MAX_PLOTS to FarmRules.MAX_PENS)) {
                val columns = FarmMap.columns(plots, pens)
                val grid = FarmMap.grid(w, h, columns)
                val px = farmPixel(grid)
                val truck = FarmMap.truckBounds(grid)
                val mailbox = FarmMap.mailboxBounds(grid)
                val house = FarmMap.houseBounds(grid)
                // On the screen, right of the house and close to it, level with or below it (towards the viewer), the mailbox in front of the truck.
                for (r in listOf(truck, mailbox)) assertTrue("$r", r.left >= 0f && r.top >= 0f && r.right <= w && r.bottom <= h)
                assertTrue("$truck $house", truck.left >= house.right && truck.left - house.right <= grid.tileW && truck.bottom >= house.bottom)
                assertTrue("$mailbox $truck", mailbox.top >= truck.bottom && mailbox.top - truck.bottom <= 2 * px && mailbox.right <= truck.right)
                val scenery = mutableListOf(house, FarmMap.barnBounds(grid), FarmMap.millBounds(grid), FarmMap.lakeBounds(grid, columns))
                // Every bed with its tallest crop and sparkle, every animal with its bubble, the trees and the bushes.
                for ((c, r) in FarmMap.plots.take(plots)) {
                    val f = grid.center(c, r)
                    scenery += Rect(f.x - px * 6, f.y - px * 20, f.x + px * 10, f.y + px * 5)
                }
                for ((c, r) in FarmMap.pens.take(pens)) {
                    val f = grid.center(c, r)
                    scenery += Rect(f.x - px * 8, f.y - px * 34, f.x + px * 8, f.y + px * 3)
                }
                for ((c, r) in listOf(0 to 2, 9 to 0, 12 to 0).filter { it.first < columns }) {
                    val f = grid.center(c, r)
                    scenery += Rect(f.x - px * 6, f.y - px * 12, f.x + px * 6, f.y)
                }
                for ((c, r) in listOf(6 to 2, 3 to 2, 8 to 2, 11 to 2).filter { it.first < columns }) {
                    val f = grid.center(c, r)
                    scenery += Rect(f.x - px * 4, f.y - px * 5, f.x + px * 4, f.y)
                }
                for (thing in scenery) {
                    assertFalse("truck $truck over $thing ($plots beds, $pens animals, ${w}x$h)", truck.overlaps(thing))
                    assertFalse("mailbox $mailbox over $thing ($plots beds, $pens animals, ${w}x$h)", mailbox.overlaps(thing))
                }
                assertFalse(truck.overlaps(mailbox))
                assertFalse(house.overlaps(FarmMap.barnBounds(grid)))
                // The truck stands on a tile (a gravel driveway), right at its middle, and the whole picture is on the driveway's width.
                val tile = grid.cellAt(FarmMap.truckFoot(grid) - androidx.compose.ui.geometry.Offset(0f, 1f))
                assertEquals(FarmMap.TRUCK_COL.toInt() to FarmMap.TRUCK_ROW.toInt(), tile)
                assertTrue(tile in FarmMap.driveway)
                assertTrue("$truck", truck.height > px * 12 && truck.width >= px * 28)
            }
        }
        // The new pictures are whole, and the touch target grows a small picture to the minimum.
        assertEquals(28, FarmSprites.truck.width)
        assertTrue(FarmSprites.truck.width > FarmSprites.house.width)
        assertEquals(9, FarmSprites.mailbox.width)
        val small = Rect(0f, 0f, 30f, 20f)
        val target = FarmMap.touchTarget(small, 48f)
        assertEquals(48f, target.width, 0.01f)
        assertEquals(48f, target.height, 0.01f)
        assertEquals(small.center, target.center)
        assertEquals(small, FarmMap.touchTarget(small, 10f))
    }

    // Affection.

    private fun pet(world: FarmWorld, at: Long) = FarmRules.pat(world, 0, at)

    @Test
    fun aNewAnimalStartsWithOneHeartAndPatsGrowItUpToTheCap() {
        var w = FarmRules.buyAnimal(FarmWorld(coins = 500, stars = 9), Animal.COW, t0)
        assertEquals(t0, w.pens[0].adopted)
        assertEquals(1, FarmRules.affection(w.pens[0], t0))
        var seen = 1
        var at = t0
        repeat(40) {
            at += FarmRules.PAT_COOLDOWN_MINUTES * min
            w = pet(w, at)
            val now = FarmRules.affection(w.pens[0], at)
            assertTrue("never goes down", now >= seen)
            assertTrue(now <= FarmRules.MAX_HEARTS)
            seen = now
        }
        assertEquals(FarmRules.MAX_HEARTS, seen)
        // The saved count stays small however long one keeps petting.
        assertTrue(w.pens[0].pats <= FarmRules.MAX_HEARTS * FarmRules.POINTS_PER_HEART)
    }

    @Test
    fun aPatCountsOnlyOncePerCooldownSoSpammingDoesNotMaxItAtOnce() {
        var w = FarmWorld(pens = listOf(Pen("chicken", t0, adopted = t0)))
        repeat(50) { w = pet(w, t0 + it * 1_000L) }
        assertEquals(1, w.pens[0].pats)
        assertEquals(1, FarmRules.affection(w.pens[0], t0 + 60_000L))
        // Just before the cooldown ends nothing counts; at the end the next one does.
        val cooldown = FarmRules.PAT_COOLDOWN_MINUTES * min
        val first = w.pens[0].lastPat
        assertEquals(w, pet(w, first + cooldown - 1))
        assertEquals(2, pet(w, first + cooldown).pens[0].pats)
        assertFalse(FarmRules.canPat(w.pens[0], first + cooldown - 1))
        assertTrue(FarmRules.canPat(w.pens[0], first + cooldown))
    }

    @Test
    fun timeOwnedAlsoGrowsAffectionWithoutAnyPats() {
        val pen = Pen("sheep", t0, adopted = t0)
        assertEquals(1, FarmRules.affection(pen, t0 + 24 * 60 * min))
        assertEquals(2, FarmRules.affection(pen, t0 + 48 * 60 * min))
        assertEquals(FarmRules.MAX_HEARTS, FarmRules.affection(pen, t0 + 30 * 24 * 60 * min))
        // A clock set back never takes hearts away below one.
        assertEquals(1, FarmRules.affection(pen, t0 - 5 * 24 * 60 * min))
    }

    @Test
    fun patsDoNotChangeWhatTheAnimalMakesAndOnlyTouchTheirOwnPen() {
        val w = FarmWorld(pens = listOf(Pen("chicken", t0, adopted = t0), Pen("cow", t0, adopted = t0)))
        val after = FarmRules.pat(w, 1, t0 + 5 * min)
        assertEquals(w.pens[0], after.pens[0])
        assertEquals(1, after.pens[1].pats)
        assertEquals(w.pens[1].since, after.pens[1].since)
        assertEquals(w.coins, after.coins)
        assertEquals(w, FarmRules.pat(w, 7, t0))
    }

    @Test
    fun anOldFarmLoadsWithDefaultAffectionAndItsAnimalsCountFromTheFirstLook() {
        val old = """{"coins":42,"stars":3,"plots":[],"pens":[{"animal":"cow","since":7},{"animal":"chicken","since":9}],"barn":{},"orders":[],"orderSerial":9}"""
        val w = AppJson.decodeFromString(FarmWorld.serializer(), old)
        assertEquals(2, w.pens.size)
        assertEquals(1, FarmRules.affection(w.pens[0], t0))
        assertEquals(0, w.pens[0].pats)
        assertEquals(null, w.pens[0].adopted)
        val met = FarmRules.adoptUnknown(w, t0)
        assertEquals(t0, met.pens[0].adopted)
        assertEquals(1, FarmRules.affection(met.pens[0], t0))
        assertEquals(2, FarmRules.affection(met.pens[0], t0 + 48 * 60 * min))
        // Animals that already know their day are left alone.
        assertEquals(met, FarmRules.adoptUnknown(met, t0 + 5 * min))
        // And the new fields round-trip through the save.
        val back = AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), pet(met, t0)))
        assertEquals(1, back.pens[0].pats)
        assertEquals(t0, back.pens[0].lastPat)
    }

    @Test
    fun theHeartPictureExists() {
        assertTrue(FarmSprites.heart.width > 0)
    }

    @Test
    fun theAchievementsListEverythingTheStarsOpenInOrderOfStars() {
        val list = FarmRules.achievements()
        assertEquals(Crop.entries.size + Animal.entries.size + Building.entries.size, list.size)
        assertEquals(list.map { it.stars }, list.map { it.stars }.sorted())
        assertEquals(list.size, list.map { it.key }.toSet().size)
        // The numbers come from the rules, not from a copy.
        val byKey = list.associateBy { it.key }
        assertEquals(Crop.PUMPKIN.stars, byKey.getValue("crop-pumpkin").stars)
        assertEquals(Animal.SHEEP.stars, byKey.getValue("animal-sheep").stars)
        assertEquals(Building.LAKE.stars, byKey.getValue("building-lake").stars)
        // Wheat comes with the mill, so it sits at the mill's stars.
        assertEquals(Building.MILL.stars, byKey.getValue("crop-wheat").stars)
        assertEquals(listOf("crop-lettuce", "crop-carrot", "animal-chicken"), list.take(3).map { it.key })
        assertEquals("building-net", list.last().key)
    }

    @Test
    fun anAchievementIsUnlockedOnceTheFarmHasItsStars() {
        val cow = FarmRules.achievements().first { it.key == "animal-cow" }
        val one = FarmWorld(stars = 1)
        assertFalse(FarmRules.isUnlocked(one, cow))
        assertEquals(1, FarmRules.starsMissing(one, cow))
        val two = FarmWorld(stars = 2)
        assertTrue(FarmRules.isUnlocked(two, cow))
        assertEquals(0, FarmRules.starsMissing(two, cow))
        // Crops agree with what the farm really offers to sow.
        for (stars in 0..16) {
            val w = FarmWorld(stars = stars, mill = Mill())
            for (a in FarmRules.achievements()) {
                if (a is Achievement.ForCrop && !a.crop.needsMill) assertEquals("${a.key} at $stars stars", a.crop in FarmRules.unlocked(w), FarmRules.isUnlocked(w, a))
                if (a is Achievement.ForAnimal) assertEquals("${a.key} at $stars stars", a.animal.stars <= stars, FarmRules.isUnlocked(w, a))
            }
        }
    }

    @Test
    fun theNetAchievementNeedsTheLakeAndWheatNeedsTheMill() {
        val net = FarmRules.achievements().first { it.key == "building-net" }
        val wheat = FarmRules.achievements().first { it.key == "crop-wheat" }
        val noLake = FarmWorld(stars = 15)
        assertFalse(FarmRules.isUnlocked(noLake, net))
        assertEquals(Building.LAKE, FarmRules.buildingMissing(noLake, net))
        assertEquals(0, FarmRules.starsMissing(noLake, net))
        assertTrue(FarmRules.isUnlocked(FarmWorld(stars = 15, lake = Lake()), net))
        assertFalse(FarmRules.isUnlocked(FarmWorld(stars = 14, lake = Lake()), net))
        assertFalse(FarmRules.isUnlocked(FarmWorld(stars = 6), wheat))
        assertEquals(Building.MILL, FarmRules.buildingMissing(FarmWorld(stars = 6), wheat))
        assertTrue(FarmRules.isUnlocked(FarmWorld(stars = 6, mill = Mill()), wheat))
    }
}
