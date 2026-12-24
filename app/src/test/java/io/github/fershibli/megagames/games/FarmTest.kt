package io.github.fershibli.megagames.games

import androidx.compose.ui.geometry.Rect
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.games.farm.farmPixel
import io.github.fershibli.megagames.games.farm.standingBounds
import io.github.fershibli.megagames.games.farm.FarmUpgradeValues
import io.github.fershibli.megagames.games.farm.Achievement
import io.github.fershibli.megagames.games.farm.Animal
import io.github.fershibli.megagames.games.farm.Building
import io.github.fershibli.megagames.games.farm.Crop
import io.github.fershibli.megagames.games.farm.FarmBoard
import io.github.fershibli.megagames.games.farm.FarmMap
import io.github.fershibli.megagames.games.farm.FarmProgress
import io.github.fershibli.megagames.games.farm.FarmOrderBands
import io.github.fershibli.megagames.games.farm.SpecialOrder
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.UpgradeTrack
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
        var w = FarmRules.plant(FarmRules.newFarm().copy(stars = Crop.CARROT.stars), 0, Crop.CARROT, t0)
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
        var w = FarmRules.plant(FarmRules.newFarm().copy(stars = Crop.CORN.stars), 0, Crop.CORN, t0) // 10 minutes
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
        assertTrue(Crop.PUMPKIN in FarmRules.unlocked(noStars.copy(stars = Crop.PUMPKIN.stars)))
    }

    @Test
    fun animalsMakeProductsUpToThreeAndKeepTheirProgress() {
        var w = FarmRules.buyAnimal(FarmWorld(coins = 100, stars = Animal.CHICKEN.stars), Animal.CHICKEN, t0)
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
        assertTrue(FarmRules.canDeliver(w, w.orders[0], t0))
        w = FarmRules.deliver(w, 0, t0)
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
        w = FarmRules.skip(w, 0, t0)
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
    fun theAnimalsStandOnTheirOwnGroundBesideTheFieldAndBothGrowToTheFront() {
        // The paddock on the left, a strip of grass, the field on the right (backlog item 29).
        val firstBedColumn = FarmMap.plots.minOf { it.first }
        assertTrue(FarmMap.PADDOCK_RIGHT < firstBedColumn)
        assertTrue(FarmMap.plots.all { it.first < FarmMap.COLUMNS })
        // Every animal is inside the paddock of its farm, and no bed ever is.
        for (n in 1..FarmMap.pens.size) {
            FarmMap.pens.take(n).forEach { (c, r) -> assertTrue("$c,$r with $n animals", FarmMap.inPaddock(c, r, n)) }
            assertTrue(FarmMap.plots.none { (c, r) -> FarmMap.inPaddock(c, r, n) })
        }
        // Both grow toward the front only: each new bed or animal stands in the same row as the one before or in front of it,
        // and the farm never gets wider.
        assertTrue(FarmMap.plots.zipWithNext().all { (a, b) -> b.second >= a.second })
        assertTrue(FarmMap.pens.zipWithNext().all { (a, b) -> b.second >= a.second })
        assertEquals(FarmMap.BASE_ROWS, FarmMap.rows(FarmRules.START_PLOTS, 3))
        assertTrue(FarmMap.rows(FarmMap.plots.size, 0) > FarmMap.BASE_ROWS)
        assertTrue(FarmMap.rows(FarmRules.START_PLOTS, FarmMap.pens.size) > FarmMap.BASE_ROWS)
        // A tap on a bed or an animal always finds that one, never a neighbour of the other kind.
        val grid = FarmMap.board(800f, 1200f, FarmMap.plots.size, FarmMap.pens.size).grid
        FarmMap.plots.forEachIndexed { i, (c, r) -> assertEquals(true to i, FarmMap.hit(grid, grid.center(c, r), FarmMap.plots.size, FarmMap.pens.size)) }
        FarmMap.pens.forEachIndexed { i, (c, r) -> assertEquals(false to i, FarmMap.hit(grid, grid.center(c, r), FarmMap.plots.size, FarmMap.pens.size)) }
    }

    // The mill, wheat and the Build list.

    private fun withMill(coins: Int = 0, barn: Map<String, Int> = emptyMap(), jobs: List<MillJob> = emptyList()) =
        FarmWorld(coins = coins, stars = Building.MILL.stars, barn = barn, mill = Mill(jobs))

    @Test
    fun theMillNeedsItsStarsAnd120CoinsAndIsBuiltOnlyOnce() {
        assertEquals(FarmProgress.MILL_STARS, Building.MILL.stars)
        assertEquals(120, Building.MILL.cost)
        val fewStars = FarmWorld(coins = 500, stars = Building.MILL.stars - 1)
        assertFalse(FarmRules.canBuild(fewStars, Building.MILL))
        assertEquals(1, FarmRules.starsMissing(fewStars, Building.MILL))
        assertEquals(fewStars, FarmRules.build(fewStars, Building.MILL, t0))
        val fewCoins = FarmWorld(coins = 119, stars = Building.MILL.stars + 2)
        assertFalse(FarmRules.canBuild(fewCoins, Building.MILL))
        assertEquals(0, FarmRules.starsMissing(fewCoins, Building.MILL))
        assertEquals(fewCoins, FarmRules.build(fewCoins, Building.MILL, t0))
        val ready = FarmWorld(coins = 130, stars = Building.MILL.stars)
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
        val rich = FarmWorld(coins = 200, stars = Building.MILL.stars + 2)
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
        assertEquals(mapOf(Item.CORN to 2), Recipe.CORN_MEAL.ingredients)
        assertEquals(10, Recipe.CORN_MEAL.minutes)
        assertEquals(22, Item.CORN_MEAL.price)
        assertEquals(mapOf(Item.WHEAT to 2), Recipe.FLOUR.ingredients)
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
            coins = 5, stars = Building.MILL.stars, plots = listOf(Plot("lettuce", t0), Plot()),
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
        val plain = FarmWorld(stars = Building.MILL.stars + 2)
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
        assertTrue(FarmRules.canDeliver(w, w.orders[0], t0))
        w = FarmRules.deliver(w, 0, t0)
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
        assertEquals(2, FarmRules.starsMissing(w.copy(stars = Building.MILL.stars - 2), Building.MILL))
        val grown = FarmRules.build(w.copy(stars = Building.MILL.stars, coins = 120), Building.MILL, t0)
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
        assertEquals(listOf("cornmeal", "flour"), Recipe.entries.take(2).map { it.key })
        assertEquals(Recipe.entries.size, Recipe.entries.map { it.key }.toSet().size)
        assertEquals(Item.entries.size, Item.entries.map { it.key }.toSet().size)
        assertEquals(Crop.entries.size, Crop.entries.map { it.key }.toSet().size)
    }

    @Test
    fun aMillWithJobsKeepsTheFarmFromBeingStuck() {
        val busy = FarmWorld(coins = 0, stars = Building.MILL.stars, mill = Mill(listOf(MillJob("flour", t0))))
        assertEquals(0, FarmRules.rescue(busy).coins)
        assertEquals(Crop.LETTUCE.seedCost, FarmRules.rescue(busy.copy(mill = Mill())).coins)
    }

    @Test
    fun theMillStandsInAnEmptySpotWithoutGrowingTheFarmAndItsPictureTurns() {
        // The farm is as big as before, whatever is built: the mill stands off the map.
        assertEquals(FarmMap.BASE_ROWS, FarmMap.rows(FarmRules.START_PLOTS, 0))
        for ((w, h) in listOf(800f to 1200f, 400f to 700f)) {
            val grid = FarmMap.grid(w, h)
            val px = farmPixel(grid)
            val bounds = FarmMap.millBounds(grid, FarmUpgradeValues.TIERS)
            assertTrue("$bounds", bounds.left >= 0f && bounds.right <= w && bounds.top - px * 18 >= 0f)
        }
        // Its area (backlog item 31) is clear of every bed, animal, the paddock, the lane and the other things, at any farm
        // size (the cells of the biggest farm are reserved). Its picture over ripe crops and bubbles is checked square by
        // square in FarmLookTest.
        assertTrue(FarmMap.isFree(FarmMap.MILL.area, FarmMap.things - FarmMap.MILL))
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

    private fun withLake(stars: Int = Building.LAKE.stars, barn: Map<String, Int> = emptyMap(), lake: Lake = Lake(FarmRules.BAITS, t0)) =
        FarmWorld(coins = 0, stars = stars, barn = barn, lake = lake)

    @Test
    fun theLakeNeedsItsStarsAnd200CoinsAndStartsWithAFullBaitTin() {
        assertEquals(FarmProgress.LAKE_STARS, Building.LAKE.stars)
        assertEquals(200, Building.LAKE.cost)
        val fewStars = FarmWorld(coins = 500, stars = Building.LAKE.stars - 1)
        assertFalse(FarmRules.canBuild(fewStars, Building.LAKE))
        assertEquals(fewStars, FarmRules.build(fewStars, Building.LAKE, t0))
        val fewCoins = FarmWorld(coins = 199, stars = Building.LAKE.stars)
        assertEquals(fewCoins, FarmRules.build(fewCoins, Building.LAKE, t0))
        val built = FarmRules.build(FarmWorld(coins = 210, stars = Building.LAKE.stars), Building.LAKE, t0)
        assertEquals(10, built.coins)
        assertEquals(FarmRules.BAITS, FarmRules.baits(built, t0))
        assertTrue(FarmRules.isBuilt(built, Building.LAKE))
        assertEquals(built.copy(coins = 999), FarmRules.build(built.copy(coins = 999), Building.LAKE, t0))
    }

    @Test
    fun theNetIsFreeButNeedsMoreStarsThanTheLakeAndTheLake() {
        assertEquals(0, Building.NET.cost)
        assertEquals(FarmProgress.NET_STARS, Building.NET.stars)
        assertTrue(Building.NET.stars > Building.LAKE.stars)
        // No lake: not even more than enough stars will do.
        val noLake = FarmWorld(coins = 0, stars = Building.NET.stars + 5)
        assertFalse(FarmRules.isUnlocked(noLake, Building.NET))
        assertEquals(noLake, FarmRules.build(noLake, Building.NET, t0))
        // A lake but too few stars.
        val fewStars = withLake(stars = Building.NET.stars - 1)
        assertFalse(FarmRules.canBuild(fewStars, Building.NET))
        assertEquals(1, FarmRules.starsMissing(fewStars, Building.NET))
        // Both: it is placed for free and starts fishing now.
        val ready = withLake(stars = Building.NET.stars)
        assertTrue(FarmRules.canBuild(ready, Building.NET))
        val built = FarmRules.build(ready, Building.NET, t0)
        assertEquals(0, built.coins)
        assertEquals(t0, built.lake!!.net)
        assertTrue(FarmRules.isBuilt(built, Building.NET))
        // With the mill, the lake and the net, nothing is left to build.
        assertTrue(FarmRules.toBuild(built.copy(mill = Mill())).isEmpty())
    }

    @Test
    fun eachCastUsesABaitAndOneComesBackEveryTenMinutesUpToFiveOnALakeSpedUpToTenMinutes() {
        // Ten minutes is the speed an old lake keeps (20 speed upgrades from 30 minutes); see FarmUpgradesTest for the others.
        val tenMinutes = FarmUpgrades(baitSpeed = 20)
        var w = withLake().copy(upgrades = tenMinutes)
        val random = FixedRandom(0, 0)
        repeat(FarmRules.BAITS) { w = FarmRules.cast(w, t0, random)!!.first }
        assertEquals(0, FarmRules.baits(w, t0))
        assertFalse(FarmRules.canCast(w, t0))
        assertNull(FarmRules.cast(w, t0, random))
        assertEquals(FarmRules.baitMinutes(w) * min, FarmRules.nextBaitMs(w, t0))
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
        val full = FarmRules.cast(withLake().copy(upgrades = tenMinutes), t0 + 90 * min, random)!!.first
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
        val w = FarmRules.build(withLake(stars = Building.NET.stars), Building.NET, t0).copy(coins = 50)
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
        val plain = FarmWorld(stars = Building.LAKE.stars + 2)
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
        w = FarmRules.deliver(w, 0, t0)
        assertEquals(lake.stars + 1, w.stars)
        assertEquals(0, w.count(Item.TUCUNARE))
    }

    @Test
    fun aFarmWithALakeIsNeverStuck() {
        val lake = FarmWorld(coins = 0, stars = Building.LAKE.stars, lake = Lake(0, t0))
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
        val lake = w.copy(stars = Building.NET.stars, lake = Lake(2, t0, net = t0 + min), barn = mapOf("tilapia" to 3))
        val back = AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), lake))
        assertEquals(lake, back)
        // New keys, never to change.
        assertEquals(listOf("lambari", "tilapia", "tucunare"), Fish.entries.map { it.item.key })
        assertEquals("lake", Building.LAKE.key)
        assertEquals("net", Building.NET.key)
        assertEquals(Item.entries.size, Item.entries.map { it.key }.toSet().size)
    }

    @Test
    fun theLakeLiesBehindTheBarnOffTheHorizonAndTheFarmDoesNotGrow() {
        val top = FarmUpgradeValues.TIERS
        for ((w, h) in listOf(800f to 1200f, 400f to 700f)) {
            for ((plots, pens) in listOf(FarmRules.START_PLOTS to 0, FarmRules.START_PLOTS to 3, FarmRules.MAX_PLOTS to FarmRules.MAX_PENS, FarmMap.plots.size to FarmMap.pens.size)) {
                val board = FarmMap.board(w, h, plots, pens)
                val grid = board.grid
                val where = "$plots beds, $pens animals, ${w}x$h"
                for (t in 0..top) {
                    val lake = FarmMap.lakeBounds(grid, t)
                    assertTrue("$lake $where", lake.left >= 0f && lake.right <= board.width && lake.top >= 0f && lake.bottom <= board.height)
                    // Behind the barn, to the right of the house, and below the far fields of the horizon (the meadow
                    // starts a few tile heights under the horizon, which lies BACK_TILES behind the map's back corner).
                    val house = FarmMap.houseFoot(grid)
                    val barn = FarmMap.barnFoot(grid, top)
                    assertTrue("$lake $where", lake.bottom < barn.y && lake.bottom < house.y)
                    assertTrue("$lake $where", lake.center.x > house.x)
                    val horizon = grid.origin.y - grid.tileH * FarmMap.BACK_TILES
                    assertTrue("$lake $where", lake.top >= horizon + grid.tileH * 2)
                    // Off the map: every corner is behind one of its back edges.
                    for (corner in listOf(lake.topLeft, lake.topRight, lake.bottomLeft, lake.bottomRight)) {
                        val (c, r) = grid.toMap(corner)
                        assertTrue("$corner → $c, $r; $where", c < 0f || r < 0f)
                    }
                    // Clear of the house and the mill at every level, and of every bed and animal.
                    for (u in 0..top) {
                        assertFalse("lake $t, house $u; $where", lake.overlaps(FarmMap.houseBounds(grid, u)))
                        assertFalse("lake $t, mill $u; $where", lake.overlaps(FarmMap.millBounds(grid, u)))
                    }
                    for ((c, r) in FarmMap.plots.take(plots) + FarmMap.pens.take(pens)) {
                        assertFalse("$c,$r", lake.contains(grid.center(c, r)))
                    }
                }
            }
        }
        // The new pictures exist and the fish have pictures.
        Fish.entries.forEach { assertNotNull(FarmSprites.products[it.item]) }
        assertTrue(FarmSprites.shimmer.size >= 2 && FarmSprites.ripples.size >= 2)
    }

    @Test
    fun aBiggerFarmOpensCenteredUnlessThatWouldCutTheHouseTruckAndBarnRow() {
        val keep = androidx.compose.ui.geometry.Rect(300f, 0f, 400f, 50f)
        // A farm that fits opens where it is.
        assertEquals(0f, FarmMap.openingLeft(FarmMap.board(800f, 1200f, FarmRules.START_PLOTS, 3), 800f, keep), 0.01f)
        // A wider one opens centered: as much cut on the left as on the right.
        val big = FarmMap.board(800f, 1200f, FarmMap.plots.size, FarmMap.pens.size)
        assertTrue(big.width > 800f)
        val row = FarmMap.buildingRow(big.grid)
        val left = FarmMap.openingLeft(big, 800f, row)
        if (row.left >= big.left / 2 && row.right <= big.left / 2 + 800f) assertEquals(big.left / 2, left, 0.01f)
        // Moved just enough to keep the row whole when centering would cut it.
        val wide = FarmBoard(big.grid, 1600f, 1200f, 800f)
        assertEquals(600f, FarmMap.openingLeft(wide, 400f, androidx.compose.ui.geometry.Rect(650f, 0f, 800f, 10f)), 0.01f)
        assertEquals(50f, FarmMap.openingLeft(wide, 400f, androidx.compose.ui.geometry.Rect(50f, 0f, 400f, 10f)), 0.01f)
        assertEquals(700f, FarmMap.openingLeft(wide, 400f, androidx.compose.ui.geometry.Rect(900f, 0f, 1100f, 10f)), 0.01f)
    }

    @Test
    fun theVehiclesParkOnTheirOwnTilesBetweenTheHouseAndTheBarnClearOfEverythingAtAnyFarmSize() {
        for ((w, h) in listOf(800f to 1200f, 400f to 700f)) {
            for ((plots, pens) in listOf(FarmRules.START_PLOTS to 0, FarmRules.START_PLOTS to 3, FarmRules.MAX_PLOTS to FarmRules.MAX_PENS, FarmMap.plots.size to FarmMap.pens.size)) {
                val board = FarmMap.board(w, h, plots, pens)
                val grid = board.grid
                val px = farmPixel(grid)
                val house = FarmMap.houseBounds(grid)
                val barn = FarmMap.barnBounds(grid)
                // In the part of the scene shown before any scrolling, at every level of the three pictures.
                for (tier in 0..4) {
                    val row = FarmMap.buildingRow(grid, tier, tier, tier)
                    val left = FarmMap.openingLeft(board, w, row)
                    for (r in listOf(FarmMap.houseBounds(grid, tier), FarmMap.truckBounds(grid, tier), FarmMap.barnBounds(grid, tier), FarmMap.shopBounds(grid))) {
                        assertTrue("$r $tier", r.left >= left && r.top >= 0f && r.right <= left + w && r.bottom <= h)
                    }
                    // Every vehicle stands over its own slot, side to side, and the slot is on the gravel.
                    for ((k, pair) in FarmMap.fleet(tier).withIndex()) {
                        val (art, slot) = pair
                        val picture = standingBounds(art.width, art.height, FarmMap.truckFoot(grid, k), px)
                        val ground = slot.bounds(grid)
                        assertTrue("$tier $k $picture $ground", picture.left >= ground.left - 1f && picture.right <= ground.right + 1f)
                        assertTrue("$tier $k", slot.tiles.all { it in FarmMap.driveway })
                    }
                }
                // Left to right along the lane: the house, the first vehicle, the barn.
                val (art, slot) = FarmMap.fleet(0).first()
                val first = standingBounds(art.width, art.height, slot.isoFoot(grid), px)
                assertTrue("$house $first $barn", house.center.x < first.center.x && first.center.x < barn.center.x)
                // Their pictures never touch (checked square by square in FarmLookTest).
                assertTrue("$house $barn", house.right <= barn.left + px)
            }
        }
        // The yard (backlog item 31) is clear of every bed, animal, the paddock, the lane and the other things. The
        // pictures over ripe crops, bubbles, trees, bushes, the mill and the lake are checked square by square in FarmLookTest.
        assertTrue(FarmMap.isFree(FarmMap.TRUCK.area, FarmMap.things - FarmMap.TRUCK))
        assertTrue(FarmMap.isFree(FarmMap.MAILBOX.area, FarmMap.things - FarmMap.MAILBOX))
        // The row along the lane (issue #111): the house and the barn behind a row of yard, the orders' yard between them,
        // from the back of the house to the lane, and a free column between the yard and the barn (at every level: the
        // house grows to the left and the barn backward).
        assertEquals(FarmMap.TRUCK.area.col, FarmMap.HOUSE.area.col + FarmMap.HOUSE.area.cols)
        assertEquals(FarmMap.TRUCK.area.col + FarmMap.TRUCK.area.cols + 1, FarmMap.BARN.area.col)
        assertEquals(FarmMap.TRUCK.area.row, FarmMap.HOUSE.area.row)
        assertEquals(FarmMap.TRUCK.area.row + FarmMap.TRUCK.area.rows, FarmMap.HOUSE.area.row + FarmMap.HOUSE.area.rows + 1)
        // The mailbox stands next to the first vehicle, by the lane, in front of the house.
        assertEquals(FarmMap.truckSlots[0].col - 1, FarmMap.MAILBOX.area.col)
        assertEquals(FarmMap.HOUSE.area.row + FarmMap.HOUSE.area.rows, FarmMap.MAILBOX.area.row)
        assertEquals(FarmMap.truckSlots[0].widthSquares, FarmSprites.truck.width)
        // The touch target grows a small picture to the minimum.
        val small = Rect(0f, 0f, 30f, 20f)
        val target = FarmMap.touchTarget(small, 48f)
        assertEquals(48f, target.width, 0.01f)
        assertEquals(48f, target.height, 0.01f)
        assertEquals(small.center, target.center)
        assertEquals(small, FarmMap.touchTarget(small, 10f))
    }

    // Affection.

    private fun pet(world: FarmWorld, at: Long) = FarmRules.pat(world, 0, at)
    private val day = 24 * 60 * min
    private val daysPerHeart = FarmRules.POINTS_PER_HEART / FarmProgress.POINTS_PER_DAY

    @Test
    fun aNewAnimalStartsWithOneHeartAndPatsGrowItUpToTheCap() {
        var w = FarmRules.buyAnimal(FarmWorld(coins = 500, stars = Animal.COW.stars), Animal.COW, t0)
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
        assertEquals(1, FarmRules.affection(pen, t0 + (daysPerHeart - 1) * day))
        assertEquals(2, FarmRules.affection(pen, t0 + daysPerHeart * day))
        // Without a single pat it takes many weeks.
        assertEquals(FarmRules.MAX_HEARTS - 1, FarmRules.affection(pen, t0 + (4 * daysPerHeart - 1) * day))
        assertEquals(FarmRules.MAX_HEARTS, FarmRules.affection(pen, t0 + 4 * daysPerHeart * day))
        assertTrue(4 * daysPerHeart >= 30)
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
        assertEquals(2, FarmRules.affection(met.pens[0], t0 + daysPerHeart * day))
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
        val one = FarmWorld(stars = Animal.COW.stars - 1)
        assertFalse(FarmRules.isUnlocked(one, cow))
        assertEquals(1, FarmRules.starsMissing(one, cow))
        val two = FarmWorld(stars = Animal.COW.stars)
        assertTrue(FarmRules.isUnlocked(two, cow))
        assertEquals(0, FarmRules.starsMissing(two, cow))
        // Crops agree with what the farm really offers to sow.
        for (stars in 0..Building.NET.stars + 1) {
            val w = FarmWorld(stars = stars, mill = Mill())
            for (a in FarmRules.achievements()) {
                if (a is Achievement.ForCrop && !a.crop.needsMill) assertEquals("${a.key} at $stars stars", a.crop in FarmRules.unlocked(w), FarmRules.isUnlocked(w, a))
                if (a is Achievement.ForAnimal) assertEquals("${a.key} at $stars stars", a.animal.stars <= stars, FarmRules.isUnlocked(w, a))
            }
        }
    }

    @Test
    fun eachStepOfTheMillOpensABiggerRecipeAsAnAward() {
        // Issue #111 (backlog item 26): an award after each step that grinds one more at once, from 2 to 5 ingredients.
        val awards = FarmRules.millAwards()
        assertEquals(FarmUpgradeValues.MILL_MAX_AT_ONCE - FarmUpgradeValues.MILL_AT_ONCE, FarmRules.millSteps)
        assertEquals((2..5).toList(), awards.map { it.ingredients })
        assertEquals((1..FarmRules.millSteps).toList(), awards.map { it.step })
        assertEquals(UpgradeTrack.MILL.steps.size, awards.size)
        // Their tags never clash with the awards the stars open.
        assertTrue(awards.map { it.key }.intersect(FarmRules.achievements().map { it.key }.toSet()).isEmpty())
        assertEquals(awards.size, awards.map { it.key }.toSet().size)
        // Without the mill none is open, whatever the steps; with it, exactly the steps bought, as the mill mixes.
        assertTrue(awards.none { FarmRules.isUnlocked(FarmWorld(stars = Building.NET.stars, upgrades = FarmUpgrades(mill = 4)), it) })
        for (steps in 0..FarmRules.millSteps) {
            val w = FarmWorld(mill = Mill(), upgrades = FarmUpgrades(mill = steps))
            assertEquals("$steps", awards.filter { it.step <= steps }, awards.filter { FarmRules.isUnlocked(w, it) })
            for (a in awards) assertEquals("$steps ${a.key}", a.ingredients <= FarmRules.recipeIngredients(w), FarmRules.isUnlocked(w, a))
        }
    }

    @Test
    fun theNetAchievementNeedsTheLakeAndWheatNeedsTheMill() {
        val net = FarmRules.achievements().first { it.key == "building-net" }
        val wheat = FarmRules.achievements().first { it.key == "crop-wheat" }
        val noLake = FarmWorld(stars = Building.NET.stars)
        assertFalse(FarmRules.isUnlocked(noLake, net))
        assertEquals(Building.LAKE, FarmRules.buildingMissing(noLake, net))
        assertEquals(0, FarmRules.starsMissing(noLake, net))
        assertTrue(FarmRules.isUnlocked(FarmWorld(stars = Building.NET.stars, lake = Lake()), net))
        assertFalse(FarmRules.isUnlocked(FarmWorld(stars = Building.NET.stars - 1, lake = Lake()), net))
        assertFalse(FarmRules.isUnlocked(FarmWorld(stars = Building.MILL.stars), wheat))
        assertEquals(Building.MILL, FarmRules.buildingMissing(FarmWorld(stars = Building.MILL.stars), wheat))
        assertTrue(FarmRules.isUnlocked(FarmWorld(stars = Building.MILL.stars, mill = Mill()), wheat))
    }

    // The longer progression (backlog item 22).

    @Test
    fun theProgressionTableGrowsStepByStepAndTheNetNeedsMoreThanTheLake() {
        val stars = FarmRules.achievements().map { it.stars }.distinct()
        assertEquals(stars, stars.sorted())
        val steps = stars.zipWithNext { a, b -> b - a }
        // Every step is at least as long as the one before: a growing curve.
        assertEquals(steps, steps.sorted())
        assertTrue(Building.NET.stars > Building.LAKE.stars)
        // Every achievement needs more stars than in the first version of the farm (only lettuce stays free).
        val before = mapOf(
            "crop-carrot" to 0, "animal-chicken" to 0, "crop-corn" to 1, "animal-cow" to 2, "crop-tomato" to 3, "animal-sheep" to 4,
            "crop-strawberry" to 5, "crop-wheat" to 6, "building-mill" to 6, "crop-pumpkin" to 8, "building-lake" to 10, "building-net" to 15,
        )
        FarmRules.achievements().filter { it.key != "crop-lettuce" }.forEach { assertTrue(it.key, it.stars > before.getValue(it.key)) }
        assertEquals(0, Crop.LETTUCE.stars)
    }

    @Test
    fun noAchievementSpendsStarsAndEverythingBoughtCostsCoins() {
        var w = FarmWorld(coins = 900, stars = Building.LAKE.stars, version = FarmRules.SAVE_VERSION)
        w = FarmRules.build(w, Building.MILL, t0)
        w = FarmRules.build(w, Building.LAKE, t0)
        w = FarmRules.buyAnimal(w, Animal.SHEEP, t0)
        w = FarmRules.plant(w, 0, Crop.PUMPKIN, t0)
        assertEquals(Building.LAKE.stars, w.stars)
        assertEquals(900 - Building.MILL.cost - Building.LAKE.cost - Animal.SHEEP.cost - Crop.PUMPKIN.seedCost, w.coins)
    }

    @Test
    fun maxAffectionTakesDaysOfCareEvenPattingAsOftenAsItCounts() {
        assertTrue(FarmRules.PAT_COOLDOWN_MINUTES >= 60)
        var w = FarmWorld(pens = listOf(Pen("cow", t0, adopted = t0)))
        var at = t0
        while (FarmRules.affection(w.pens[0], at) < FarmRules.MAX_HEARTS) {
            w = pet(w, at)
            at += FarmRules.PAT_COOLDOWN_MINUTES * min
        }
        val days = (at - t0).toDouble() / day
        println("Max affection petting every ${FarmRules.PAT_COOLDOWN_MINUTES} min, day and night: %.1f days".format(days))
        assertTrue("$days days", days >= 3)
        // Spamming in one sitting gives one point, not a heart.
        var quick = FarmWorld(pens = listOf(Pen("cow", t0, adopted = t0)))
        repeat(60) { quick = pet(quick, t0 + it * min) }
        assertEquals(1, FarmRules.affection(quick.pens[0], t0 + 60 * min))
    }

    // Save version and the migration of old farms (backlog item 21).

    /**
     * A farm saved before the save had a version (v0), as the app wrote it: 15 stars (old table:
     * everything open, net placed), a pumpkin ripe in the field, two hens, a cow, a sheep, the mill
     * at work, the lake with its net, and three orders. No "version" and no "specials".
     */
    private val v0Save = """
        {"coins":340,"stars":15,
         "plots":[{"crop":"pumpkin","plantedAt":1799994000000,"wateredAt":null},{"crop":"strawberry","plantedAt":1799999400000},
                  {"crop":"wheat","plantedAt":1799999400000},{"crop":null,"plantedAt":0},{"crop":"tomato","plantedAt":1799999700000},{}],
         "pens":[{"animal":"chicken","since":1799999400000,"adopted":1799913600000,"pats":12,"lastPat":1799999000000},
                 {"animal":"chicken","since":1799999400000,"adopted":1799913600000,"pats":0,"lastPat":0},
                 {"animal":"cow","since":1799998200000,"adopted":1799827200000,"pats":3,"lastPat":1799990000000},
                 {"animal":"sheep","since":1799997000000}],
         "barn":{"pumpkin":2,"wool":3,"flour":1,"lambari":2},
         "orders":[{"items":{"wool":2},"coins":125},{"items":{"pumpkin":1,"egg":2},"coins":77},{"items":{"tilapia":1},"coins":26}],
         "orderSerial":40,
         "mill":{"jobs":[{"recipe":"flour","start":1799999700000}]},
         "lake":{"baits":3,"baitSince":1799999000000,"net":1799998000000}}
    """.trimIndent()

    private fun oldFarm() = AppJson.decodeFromString(FarmWorld.serializer(), v0Save)

    /** Hearts as the old rules counted them: a heart every 3 points, 2 points per day owned. */
    private fun oldHearts(pen: Pen, now: Long): Int {
        val days = pen.adopted?.let { ((now - it) / day).toInt() } ?: 0
        return (1 + (pen.pats + days * 2) / 3).coerceIn(1, FarmRules.MAX_HEARTS)
    }

    @Test
    fun aSaveWithoutAVersionReadsAsVersionZeroAndANewFarmIsCurrent() {
        val old = oldFarm()
        assertEquals(0, old.version)
        assertTrue(old.specials.isEmpty())
        assertEquals(FarmRules.SAVE_VERSION, FarmRules.newFarm().version)
        // A current farm is left exactly as it is.
        val fresh = FarmRules.newFarm()
        assertEquals(fresh, FarmRules.migrate(fresh, t0))
    }

    @Test
    fun migratingAnOldFarmKeepsEverythingThePersonHas() {
        val old = oldFarm()
        val w = FarmRules.migrate(old, t0)
        assertEquals(FarmRules.SAVE_VERSION, w.version)
        assertEquals(old.coins, w.coins)
        assertEquals(old.stars, w.stars)
        assertEquals(old.barn, w.barn)
        assertEquals(old.plots, w.plots)
        assertEquals(old.mill, w.mill)
        assertEquals(old.lake, w.lake)
        assertEquals(old.pens.map { it.copy(pats = 0) }, w.pens.map { it.copy(pats = 0, fedUntil = null) })
        // And every animal starts fed (backlog item 24), so nothing stops.
        assertTrue(w.pens.all { !FarmRules.isHungry(it, t0) })
        // Every animal keeps the hearts it had.
        old.pens.zip(w.pens).forEach { (before, after) -> assertEquals(before.animal, oldHearts(before, t0), FarmRules.affection(after, t0)) }
        assertEquals(listOf(5, 1, 3, 1), w.pens.map { FarmRules.affection(it, t0) })
    }

    @Test
    fun aCropThatNowNeedsMoreStarsStaysPlantedAndCanBeHarvestedButNotSownAgain() {
        val w = FarmRules.migrate(oldFarm(), t0)
        assertTrue(w.stars < Crop.PUMPKIN.stars)
        assertEquals(Stage.RIPE, FarmRules.stage(w.plots[0], t0))
        val picked = FarmRules.harvest(w, 0, t0)
        assertEquals(2 + FarmRules.YIELD, picked.count(Item.PUMPKIN))
        assertTrue(Crop.PUMPKIN !in FarmRules.unlocked(picked))
        assertEquals(picked, FarmRules.plant(picked, 0, Crop.PUMPKIN, t0))
        // The tomato (more stars now too) also grows on.
        assertEquals("tomato", w.plots[4].crop)
        assertEquals(Stage.RIPE, FarmRules.stage(w.plots[4], t0 + 20 * min))
    }

    @Test
    fun whatStandsStaysButNewThingsFollowTheNewTable() {
        val w = FarmRules.migrate(oldFarm(), t0)
        // The mill, the lake and the net keep working.
        assertTrue(w.stars < Building.MILL.stars)
        assertEquals(1, FarmRules.millJobs(w))
        assertTrue(FarmRules.netWaiting(w, t0) > 0)
        assertTrue(Crop.WHEAT in FarmRules.unlocked(w))
        assertTrue(FarmRules.toBuild(w).isEmpty())
        // In the Awards they are open (already on the farm); what is not there waits for its stars.
        val awards = FarmRules.achievements().associateBy { it.key }
        listOf("building-mill", "building-lake", "building-net", "crop-wheat", "animal-chicken", "crop-corn").forEach { assertTrue(it, FarmRules.isUnlocked(w, awards.getValue(it))) }
        listOf("crop-pumpkin", "crop-strawberry", "crop-tomato", "animal-cow", "animal-sheep").forEach { assertFalse(it, FarmRules.isUnlocked(w, awards.getValue(it))) }
        // No more cows or sheep until the stars come, even with coins to spare.
        val rich = w.copy(coins = 900, pens = w.pens.take(2))
        assertEquals(rich, FarmRules.buyAnimal(rich, Animal.COW, t0))
        assertEquals(rich, FarmRules.buyAnimal(rich, Animal.SHEEP, t0))
        assertEquals(3, FarmRules.buyAnimal(rich, Animal.CHICKEN, t0).pens.size)
    }

    @Test
    fun theOldOrdersGoAndNewOnesFollowTheNewTable() {
        val old = oldFarm()
        val w = FarmRules.migrate(old, t0)
        assertEquals(FarmRules.ORDERS, w.orders.size)
        assertTrue(w.orders.none { it in old.orders })
        w.orders.forEach { o -> o.items.keys.forEach { assertTrue(it, Item.fromKey(it) in FarmRules.available(w)) } }
        assertTrue(Item.PUMPKIN !in FarmRules.available(w))
    }

    @Test
    fun animalsNotEarnedYetGetSpecialOrdersWithTheirCountAndHearts() {
        val w = FarmRules.migrate(oldFarm(), t0)
        // Hens are earned at 15 stars; the cow and the sheep are not.
        assertEquals(listOf("cow", "sheep"), w.specials.map { it.animal })
        val (cow, sheep) = w.specials
        assertEquals(1, cow.count)
        assertEquals(3, cow.hearts)
        assertEquals(FarmRules.specialCoins(Animal.COW, 1), cow.coins)
        assertEquals(1, sheep.count)
        assertEquals(1, sheep.hearts)
        // They do not take the place of the usual orders.
        assertEquals(FarmRules.ORDERS, w.orders.size)
        assertTrue(w.specials.all { FarmRules.canDeliver(w, it, t0) })
        // Two animals of a kind: one order for both, with the hearts both have.
        val two = FarmRules.migrate(oldFarm().copy(pens = oldFarm().pens + Pen("cow", t0, adopted = t0)), t0)
        assertEquals(2, two.specials.first().count)
        assertEquals(1, two.specials.first().hearts)
        // A farm with no animals beyond its stars gets none.
        assertTrue(FarmRules.migrate(oldFarm().copy(stars = Animal.SHEEP.stars), t0).specials.isEmpty())
    }

    @Test
    fun deliveringASpecialOrderSellsTheAnimalsItListsAndPays() {
        val w = FarmRules.migrate(oldFarm(), t0)
        val cow = w.specials[0]
        val now = t0 + 60 * min
        val after = FarmRules.deliverSpecial(w, 0, now)
        assertEquals(w.coins + cow.coins, after.coins)
        assertEquals(w.stars + 1, after.stars)
        // The cow is gone and its pen is free; the hens and the sheep stay as they were.
        assertEquals(w.pens.filter { it.kind != Animal.COW }, after.pens)
        assertEquals(0, after.pens.count { it.kind == Animal.COW })
        assertEquals(w.orders, after.orders)
        assertEquals(listOf("sheep"), after.specials.map { it.animal })
        // What the cow had ready went to the barn first.
        val ready = FarmRules.waiting(w.pens.first { it.kind == Animal.COW }, now)
        assertTrue(ready > 0)
        assertEquals(w.count(Animal.COW.item) + ready, after.count(Animal.COW.item))
        // Nothing else in the barn changed.
        assertEquals(w.barn.filterKeys { it != Animal.COW.item.key }, after.barn.filterKeys { it != Animal.COW.item.key })
        // The pen is free again: a cow can be bought once its stars are there.
        val rich = after.copy(coins = 500, stars = Animal.COW.stars)
        assertEquals(after.pens.size + 1, FarmRules.buyAnimal(rich, Animal.COW, now).pens.size)
        // Nothing happens for an order that is not there.
        assertEquals(after, FarmRules.deliverSpecial(after, 5, t0))
    }

    @Test
    fun aSpecialOrderForSeveralAnimalsSellsExactlyThatManyAndKeepsTheRest() {
        val w = FarmRules.migrate(oldFarm().copy(stars = Animal.CHICKEN.stars - 1), t0)
        val hens = w.specials.first { it.animal == "chicken" }
        assertEquals(2, hens.count)
        val idx = w.specials.indexOf(hens)
        val after = FarmRules.deliverSpecial(w, idx, t0 + min)
        assertEquals(0, after.pens.count { it.kind == Animal.CHICKEN })
        assertEquals(w.pens.filter { it.kind != Animal.CHICKEN }, after.pens)
        // A third hen bought later is not part of the order: only two go, the fondest stays.
        val three = w.copy(pens = w.pens + Pen("chicken", t0, adopted = t0 - 30 * day, pats = 60))
        val sold = FarmRules.deliverSpecial(three, idx, t0 + min)
        assertEquals(1, sold.pens.count { it.kind == Animal.CHICKEN })
        assertEquals(FarmRules.MAX_HEARTS, FarmRules.affection(sold.pens.first { it.kind == Animal.CHICKEN }, t0 + min))
        // If the farm has fewer than the order lists (cannot happen today), nothing is sold or paid.
        val fewer = w.copy(pens = w.pens.filter { it.kind != Animal.CHICKEN }.plus(w.pens.first { it.kind == Animal.CHICKEN }))
        assertTrue(!FarmRules.canDeliver(fewer, hens, t0))
        assertEquals(fewer, FarmRules.deliverSpecial(fewer, idx, t0))
    }

    @Test
    fun migratingTwiceGivesTheSameFarmAndItRoundTripsThroughTheSave() {
        val once = FarmRules.migrate(oldFarm(), t0)
        assertEquals(once, FarmRules.migrate(once, t0))
        assertEquals(once, FarmRules.migrate(once, t0 + 5 * day))
        val back = AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), once))
        assertEquals(once, back)
        assertEquals(once, FarmRules.migrate(back, t0 + day))
        // A delivered special order never comes back.
        val delivered = FarmRules.deliverSpecial(once, 0, t0)
        assertEquals(delivered, FarmRules.migrate(delivered, t0 + day))
    }

    @Test
    fun theOldestSavesWithoutAffectionOrBuildingsAlsoMigrate() {
        val oldest = """{"coins":42,"stars":3,"plots":[{"crop":"corn","plantedAt":5}],"pens":[{"animal":"cow","since":7}],"barn":{"corn":4,"egg":1},"orders":[{"items":{"egg":1},"coins":20}],"orderSerial":9}"""
        val w = FarmRules.migrate(AppJson.decodeFromString(FarmWorld.serializer(), oldest), t0)
        assertEquals(42, w.coins)
        assertEquals("corn", w.plots.single().crop)
        assertEquals(listOf("cow"), w.specials.map { it.animal })
        assertEquals(1, w.specials.single().hearts)
        assertEquals(FarmRules.ORDERS, w.orders.size)
    }

    // Harder orders (backlog item 28).

    /** A big farm: every crop and building open, all beds, two of each animal (two hearts at most), the mill with every secret recipe found. */
    private fun bigFarm(coins: Int, discovered: List<String> = FarmRules.secretRecipes.map { it.key }): FarmWorld = FarmWorld(
        coins = coins, stars = Building.NET.stars, version = FarmRules.SAVE_VERSION,
        plots = List(FarmRules.MAX_PLOTS) { Plot() },
        pens = Animal.entries.flatMap { a -> List(2) { Pen(a.key, t0, adopted = t0, pats = FarmRules.POINTS_PER_HEART) } },
        mill = Mill(), lake = Lake(net = t0), discovered = discovered,
        // The wood-fired oven (backlog item 32): without it the orders never ask for what is baked.
        upgrades = FarmUpgrades(oven = 1),
    )

    /** Every order the board could get from [world], one per serial. */
    private fun ordersOf(world: FarmWorld, n: Int = 300) = (0 until n).map { FarmRules.newOrder(world, it, t0) }

    @Test
    fun theOrdersTableHasBandsOfCoinsThatOnlyGrow() {
        val bands = FarmOrderBands.BANDS
        assertEquals(0, bands.first().fromCoins)
        bands.zipWithNext().forEach { (a, b) ->
            assertTrue(b.fromCoins > a.fromCoins)
            assertTrue(b.minKinds >= a.minKinds && b.maxKinds >= a.maxKinds)
            assertTrue(b.cheapMin >= a.cheapMin && b.cheapMax >= a.cheapMax && b.dearMin >= a.dearMin && b.dearMax >= a.dearMax)
            assertTrue(b.animalMax >= a.animalMax)
        }
        bands.forEach { b ->
            assertEquals(b, FarmOrderBands.bandFor(b.fromCoins))
            if (b.fromCoins > 0) assertTrue(FarmOrderBands.bandFor(b.fromCoins - 1) != b)
        }
        // The first band is the orders as they were: no animals and no secret recipes.
        val first = bands.first()
        assertEquals(listOf(1, 3, 1, 4, 1, 2, 0, false), listOf(first.minKinds, first.maxKinds, first.cheapMin, first.cheapMax, first.dearMin, first.dearMax, first.animalOneIn, first.recipes))
    }

    @Test
    fun ordersAskForMoreAsTheCoinsGrowBandByBand() {
        var before = 0.0
        FarmOrderBands.BANDS.forEach { band ->
            val w = bigFarm(band.fromCoins)
            val orders = ordersOf(w)
            orders.filter { it.kind == null }.forEach { o ->
                assertTrue(o.items.size <= band.maxKinds)
                o.items.forEach { (k, n) ->
                    val item = Item.fromKey(k)!!
                    val (lo, hi) = if (item.price >= FarmOrderBands.DEAR_PRICE) band.dearMin to band.dearMax else band.cheapMin to band.cheapMax
                    val cap = FarmRules.orderLimit(w, item)
                    assertTrue("$k $n in $band", n in minOf(lo, cap)..minOf(hi, cap))
                }
                val value = o.items.entries.sumOf { (k, n) -> Item.fromKey(k)!!.price * n }
                assertTrue(o.coins > value)
            }
            val average = orders.sumOf { o -> o.items.values.sum() }.toDouble() / orders.count { it.kind == null }
            assertTrue("band ${band.fromCoins}: $average after $before", average > before)
            before = average
        }
    }

    @Test
    fun ordersNeverAskForMoreThanTheFarmCanMakeOrHold() {
        // A rich farm that is still small: one hen, six beds, no mill, no lake.
        val small = FarmWorld(coins = FarmOrderBands.BANDS.last().fromCoins, stars = Animal.CHICKEN.stars, version = FarmRules.SAVE_VERSION, pens = listOf(Pen("chicken", t0, adopted = t0)))
        ordersOf(small).forEach { o ->
            o.items.forEach { (k, n) ->
                val item = Item.fromKey(k)!!
                assertTrue(k, item in FarmRules.available(small))
                assertTrue("$k $n", n <= FarmRules.orderLimit(small, item))
            }
            o.kind?.let { assertTrue(o.count <= FarmRules.maxPens(small)) }
        }
        // One hen makes up to three eggs at a time, and six beds give twelve of a crop: never more than the first band would ask below that.
        assertEquals(FarmRules.MAX_WAITING.coerceAtLeast(FarmOrderBands.BANDS.first().cheapMax), FarmRules.orderLimit(small, Item.EGG))
        assertEquals(small.plots.size * FarmRules.YIELD, FarmRules.orderLimit(small, Item.LETTUCE))
        // A full paddock: an order never asks for more animals than the paddock holds.
        val full = bigFarm(FarmOrderBands.BANDS.last().fromCoins).let { it.copy(pens = List(FarmRules.maxPens(it)) { Pen("chicken", t0, adopted = t0, pats = 40) }) }
        val animals = ordersOf(full).filter { it.kind != null }
        assertTrue(animals.isNotEmpty())
        animals.forEach { o ->
            assertTrue(o.count in 1..minOf(FarmOrderBands.BANDS.last().animalMax, FarmRules.maxPens(full)))
            assertTrue(o.hearts in FarmOrderBands.ANIMAL_MIN_HEARTS..FarmRules.MAX_HEARTS)
        }
    }

    @Test
    fun animalOrdersAskForASpecificAffectionOnlyForAnimalsTheFarmHas() {
        val rich = FarmOrderBands.BANDS.last().fromCoins
        // No animals, or the first band: never an order for animals.
        assertTrue(ordersOf(bigFarm(rich).copy(pens = emptyList())).none { it.kind != null })
        assertTrue(ordersOf(bigFarm(0)).none { it.kind != null })
        // Hens only (two of them, two hearts): orders for hens, never cows or sheep, and at most one heart more than the fondest.
        val hens = bigFarm(rich).let { w -> w.copy(pens = w.pens.filter { it.kind == Animal.CHICKEN }) }
        val asked = ordersOf(hens).filter { it.kind != null }
        assertTrue(asked.isNotEmpty())
        asked.forEach { o ->
            assertEquals(Animal.CHICKEN, o.kind)
            assertTrue(o.items.isEmpty())
            assertTrue(o.hearts in FarmOrderBands.ANIMAL_MIN_HEARTS..3)
            assertEquals(FarmOrderBands.animalCoins(Animal.CHICKEN, o.count, o.hearts), o.coins)
            // Selling an animal pays more than buying it.
            assertTrue(o.coins > o.count * Animal.CHICKEN.cost)
        }
        // A kind the farm has not earned yet, or one with a special order waiting, is never asked.
        val notEarned = hens.copy(stars = Animal.CHICKEN.stars - 1)
        assertTrue(ordersOf(notEarned).none { it.kind != null })
        val special = hens.copy(specials = listOf(SpecialOrder("chicken", 1, 1, 20)))
        assertTrue(ordersOf(special).none { it.kind != null })
    }

    @Test
    fun deliveringAnAnimalOrderSellsTheLeastFondAnimalsWithThoseHearts() {
        val now = t0 + 25 * min
        val world = bigFarm(0).copy(
            pens = listOf(
                Pen("chicken", t0, adopted = t0, pats = 0),
                Pen("chicken", t0, adopted = t0, pats = 2 * FarmRules.POINTS_PER_HEART),
                Pen("chicken", t0, adopted = t0, pats = 4 * FarmRules.POINTS_PER_HEART),
                Pen("cow", t0, adopted = t0),
            ),
            orders = listOf(Order(emptyMap(), 90, animal = "chicken", count = 1, hearts = 3)),
        )
        assertEquals(2, FarmRules.fondAnimals(world, Animal.CHICKEN, 3, now))
        assertTrue(FarmRules.canDeliver(world, world.orders[0], now))
        val after = FarmRules.deliver(world, 0, now)
        // The hen with three hearts goes; the one with five (the best loved) and the one with one stay.
        assertEquals(listOf(world.pens[0], world.pens[2], world.pens[3]).map { it.pats }, after.pens.map { it.pats })
        assertEquals(world.coins + 90, after.coins)
        assertEquals(world.stars + 1, after.stars)
        // What she had ready went to the barn first.
        assertEquals(FarmRules.waiting(world.pens[1], now), after.count(Item.EGG))
        assertEquals(FarmRules.ORDERS, after.orders.size)
        // Without hens that fond, nothing is sold or paid.
        val shy = world.copy(pens = world.pens.take(1))
        assertFalse(FarmRules.canDeliver(shy, shy.orders[0], now))
        assertEquals(shy, FarmRules.deliver(shy, 0, now))
    }

    @Test
    fun recipeOrdersAskOnlyForRecipesAlreadyFound() {
        val rich = FarmOrderBands.BANDS.last().fromCoins
        val secret = FarmRules.secretRecipes.map { it.output.key }.toSet()
        // Only the cheese found: the orders ask for cheese, never for what a recipe not found yet makes.
        val cheese = bigFarm(rich, discovered = listOf("cheese"))
        val asked = ordersOf(cheese).flatMap { it.items.keys }.toSet()
        assertTrue("cheese" in asked)
        assertTrue((asked intersect secret) == setOf("cheese"))
        // Nothing found, or the first band: no secret recipe at all.
        assertTrue(ordersOf(bigFarm(rich, discovered = emptyList())).none { o -> o.items.keys.any { it in secret } })
        assertTrue(ordersOf(bigFarm(0)).none { o -> o.items.keys.any { it in secret } })
        // Every recipe found but no oven: only the cheese, which is not baked.
        assertEquals(setOf("cheese"), ordersOf(bigFarm(rich).copy(upgrades = FarmUpgrades()), 600).flatMap { it.items.keys }.filter { it in secret }.toSet())
        // Every recipe found: all of them come up, never more than the mill's queue holds.
        val all = bigFarm(rich)
        val everything = ordersOf(all, 600).flatMap { it.items.entries }
        assertEquals(secret, everything.map { it.key }.filter { it in secret }.toSet())
        everything.filter { it.key in secret }.forEach { (k, n) -> assertTrue("$k $n", n <= maxOf(FarmRules.millQueue(all), FarmOrderBands.BANDS.first().dearMax)) }
    }

    @Test
    fun anotherOrderHasThreeChargesAndOneComesBackEveryHour() {
        val hour = FarmRules.SKIP_MINUTES * min
        var w = FarmRules.newFarm()
        assertEquals(FarmRules.SKIPS, FarmRules.skipsLeft(w, t0))
        assertEquals(0L, FarmRules.nextSkipMs(w, t0))
        repeat(FarmRules.SKIPS) { k ->
            val before = w
            w = FarmRules.skip(w, 0, t0)
            assertEquals(before.orderSerial + 1, w.orderSerial)
            assertEquals(before.orders.drop(1), w.orders.drop(1))
            assertEquals(FarmRules.SKIPS - k - 1, FarmRules.skipsLeft(w, t0))
        }
        // Without a charge, nothing changes.
        assertFalse(FarmRules.canSkip(w, t0))
        assertEquals(w, FarmRules.skip(w, 0, t0))
        assertEquals(hour, FarmRules.nextSkipMs(w, t0))
        // One comes back after an hour, the next one an hour later.
        assertEquals(0, FarmRules.skipsLeft(w, t0 + hour - 1))
        assertEquals(1, FarmRules.skipsLeft(w, t0 + hour))
        assertEquals(hour / 2, FarmRules.nextSkipMs(w, t0 + hour + hour / 2))
        // Spending it at 1h30 keeps the half hour already gone towards the next one.
        w = FarmRules.skip(w, 1, t0 + hour + hour / 2)
        assertEquals(0, FarmRules.skipsLeft(w, t0 + hour + hour / 2))
        assertEquals(1, FarmRules.skipsLeft(w, t0 + 2 * hour))
        // Never more than three, however long the farm waits.
        assertEquals(FarmRules.SKIPS, FarmRules.skipsLeft(w, t0 + 50 * hour))
        val full = FarmRules.skip(w, 0, t0 + 50 * hour)
        assertEquals(FarmRules.SKIPS - 1, FarmRules.skipsLeft(full, t0 + 50 * hour))
        assertEquals(hour, FarmRules.nextSkipMs(full, t0 + 50 * hour))
    }

    @Test
    fun specialOrdersStayOutsideTheListAndAreNeverSwapped() {
        val special = SpecialOrder("cow", 1, 2, 38)
        val w = FarmRules.newFarm().copy(specials = listOf(special))
        val after = FarmRules.skip(w, 0, t0)
        assertEquals(listOf(special), after.specials)
        assertEquals(FarmRules.ORDERS, after.orders.size)
        assertEquals(FarmRules.ORDERS, FarmRules.fillOrders(w.copy(orders = emptyList())).orders.size)
    }

    @Test
    fun anOldSaveWithoutTheChargesStartsWithAllOfThem() {
        val v3 = """{"coins":300,"stars":40,"version":3,"plots":[{}],"pens":[{"animal":"chicken","since":5,"adopted":5,"fedUntil":9}],"orders":[{"items":{"egg":2},"coins":35}],"orderSerial":12}"""
        val w = AppJson.decodeFromString(FarmWorld.serializer(), v3)
        assertEquals(w, FarmRules.migrate(w, t0))
        assertEquals(FarmRules.SKIPS, FarmRules.skipsLeft(w, t0))
        assertEquals(Order(mapOf("egg" to 2), 35), w.orders.single())
        assertNull(w.orders.single().kind)
        // The order for items still delivers as before, and an order for animals goes through the save and back.
        val animals = w.copy(orders = listOf(Order(emptyMap(), 90, animal = "chicken", count = 1, hearts = 3)))
        assertEquals(animals, AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), animals)))
        // So does a farm in the middle of a recharge.
        val spent = FarmRules.skip(FarmRules.fillOrders(w), 0, t0)
        assertEquals(spent, AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), spent)))
    }
}
