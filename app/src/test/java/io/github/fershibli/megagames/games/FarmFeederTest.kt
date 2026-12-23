package io.github.fershibli.megagames.games

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.games.farm.Animal
import io.github.fershibli.megagames.games.farm.FarmFood
import io.github.fershibli.megagames.games.farm.FarmMap
import io.github.fershibli.megagames.games.farm.FarmProgress
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmUpgradeValues
import io.github.fershibli.megagames.games.farm.FarmUpgrades
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.games.farm.Item
import io.github.fershibli.megagames.games.farm.Pen
import io.github.fershibli.megagames.games.farm.UpgradeKind
import io.github.fershibli.megagames.games.farm.UpgradeTrack
import io.github.fershibli.megagames.games.farm.farmPixel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The automatic feeder in the paddock: the hungry animals eat by themselves from what the person puts in it. */
class FarmFeederTest {
    private val t0 = 1_800_000_000_000L
    private val min = 60_000L
    private val hour = 60 * min

    private fun farm(vararg pens: Pen, barn: Map<String, Int> = emptyMap(), feeder: Boolean = true, coins: Int = 500, stars: Int = 400) =
        FarmWorld(
            coins = coins, stars = stars, pens = pens.toList(), barn = barn,
            upgrades = FarmUpgrades(feeder = if (feeder) 1 else 0), version = FarmRules.SAVE_VERSION,
        )

    private fun chicken(since: Long = t0, fedUntil: Long? = t0 + 4 * hour) = Pen("chicken", since, adopted = t0, fedUntil = fedUntil)
    private fun cow(since: Long = t0, fedUntil: Long? = t0 + 4 * hour) = Pen("cow", since, adopted = t0, fedUntil = fedUntil)

    // The upgrade.

    @Test
    fun theFeederIsOneUpgradeThatCostsCoinsOnlyAndShowsUpWithTheSheepsStars() {
        val track = UpgradeTrack.FEEDER
        assertEquals(1, track.steps.size)
        assertEquals(FarmUpgradeValues.FEEDER_PRICE.first, track.cost(0))
        assertEquals(null, track.needs)
        val before = farm(feeder = false, coins = 10_000, stars = FarmProgress.SHEEP_STARS - 1)
        assertFalse(FarmRules.isOpen(before, track))
        assertFalse(FarmRules.canUpgrade(before, track))
        val open = before.copy(stars = FarmProgress.SHEEP_STARS)
        assertTrue(FarmRules.isOpen(open, track))
        assertEquals(0, FarmRules.upgradeValue(open, UpgradeKind.FEEDER))
        val bought = FarmRules.upgrade(open, track, t0)
        assertTrue(FarmRules.hasFeeder(bought))
        // Only coins are spent; the stars stay.
        assertEquals(10_000 - track.cost(0), bought.coins)
        assertEquals(FarmProgress.SHEEP_STARS, bought.stars)
        assertEquals(FarmUpgradeValues.FEEDER_PORTIONS, FarmRules.upgradeValue(bought, UpgradeKind.FEEDER))
        assertNull(FarmRules.nextStep(bought, track))
        // Without the coins nothing happens.
        assertEquals(open.copy(coins = 10), FarmRules.upgrade(open.copy(coins = 10), track, t0))
    }

    @Test
    fun theTruckIgnoresTheFeeder() {
        var w = farm(feeder = false, coins = 9_000_000).copy(mill = io.github.fershibli.megagames.games.farm.Mill(), lake = io.github.fershibli.megagames.games.farm.Lake(net = t0))
        UpgradeTrack.entries.filter { it != UpgradeTrack.FEEDER }.forEach { track ->
            while (FarmRules.nextStep(w, track) != null) w = FarmRules.upgrade(w, track, t0)
        }
        assertEquals(FarmUpgradeValues.TIERS, FarmRules.farmTier(w))
        assertEquals(FarmUpgradeValues.TIERS, FarmRules.farmTier(FarmRules.upgrade(w, UpgradeTrack.FEEDER, t0)))
    }

    // Filling it.

    @Test
    fun foodGoesFromTheBarnToTheFeederAndBackWithoutLosingAny() {
        var w = farm(chicken(), barn = mapOf("lettuce" to 5, "chickenfeed" to 2, "egg" to 3))
        w = FarmRules.putInFeeder(w, Item.LETTUCE, 3, t0)
        assertEquals(3, w.inFeeder(Item.LETTUCE))
        assertEquals(2, w.count(Item.LETTUCE))
        // More than the barn has puts only what it has.
        w = FarmRules.putInFeeder(w, Item.CHICKEN_FEED, 5, t0)
        assertEquals(2, w.inFeeder(Item.CHICKEN_FEED))
        assertEquals(0, w.count(Item.CHICKEN_FEED))
        assertEquals(5, FarmRules.feederTotal(w))
        // An egg is no animal's food: it never goes in.
        assertFalse(FarmRules.canPutInFeeder(w, Item.EGG))
        assertEquals(w, FarmRules.putInFeeder(w, Item.EGG, 1, t0))
        // Taking out brings it back to the barn.
        w = FarmRules.takeFromFeeder(w, Item.LETTUCE, 10, t0)
        assertEquals(0, w.inFeeder(Item.LETTUCE))
        assertEquals(5, w.count(Item.LETTUCE))
        assertEquals(mapOf("chickenfeed" to 2), w.feeder)
    }

    @Test
    fun theFeederHoldsALimitedNumberOfPortionsInAll() {
        var w = farm(chicken(), cow(), barn = mapOf("lettuce" to 50, "corn" to 50))
        w = FarmRules.putInFeeder(w, Item.LETTUCE, 20, t0)
        w = FarmRules.putInFeeder(w, Item.CORN, 20, t0)
        assertEquals(FarmUpgradeValues.FEEDER_PORTIONS, FarmRules.feederTotal(w))
        assertEquals(FarmUpgradeValues.FEEDER_PORTIONS - 20, w.inFeeder(Item.CORN))
        assertEquals(0, FarmRules.feederRoom(w))
        assertFalse(FarmRules.canPutInFeeder(w, Item.CORN))
        // Nothing was lost on the way.
        assertEquals(100, w.count(Item.LETTUCE) + w.count(Item.CORN) + FarmRules.feederTotal(w))
    }

    @Test
    fun withoutTheFeederNothingGoesIn() {
        val w = farm(chicken(), barn = mapOf("lettuce" to 5), feeder = false)
        assertFalse(FarmRules.canPutInFeeder(w, Item.LETTUCE))
        assertEquals(w, FarmRules.putInFeeder(w, Item.LETTUCE, 1, t0))
        assertEquals(0, FarmRules.feederRoom(w))
    }

    @Test
    fun theFeederOffersTheFoodOfTheAnimalsTheFarmHasAndWhatIsLeftInIt() {
        val w = farm(chicken(), cow(), chicken())
        assertEquals(listOf(Item.LETTUCE, Item.CHICKEN_FEED, Item.CORN, Item.COW_FEED), FarmRules.feederFoods(w))
        val gone = w.copy(pens = listOf(chicken()), feeder = mapOf("cowfeed" to 2))
        assertEquals(listOf(Item.LETTUCE, Item.CHICKEN_FEED, Item.COW_FEED), FarmRules.feederFoods(gone))
    }

    // Eating from it.

    @Test
    fun aHungryAnimalEatsFromTheFeederWhenItsMealRunsOutAndNeverStops() {
        var w = farm(chicken(), barn = mapOf("lettuce" to 3))
        w = FarmRules.putInFeeder(w, Item.LETTUCE, 3, t0)
        // Fed until 4 h: nothing eaten yet.
        assertEquals(w, FarmRules.autoFeed(w, t0 + 3 * hour))
        // Collected every half hour, it lays as if fed by hand at the right moment: no gap at all.
        var eggs = 0
        var at = t0
        while (at < t0 + 16 * hour) {
            at += 30 * min
            w = FarmRules.autoFeed(w, at)
            eggs += FarmRules.waiting(w.pens[0], at)
            w = FarmRules.collect(w, 0, at)
        }
        // Three portions of 4 h after the first meal: fed for 16 h, an egg every 10 min.
        assertEquals(16 * 6, eggs)
        assertEquals(0, FarmRules.feederTotal(w))
        assertEquals(t0 + 16 * hour, w.pens[0].fedUntil)
        assertTrue(FarmRules.isHungry(w.pens[0], t0 + 16 * hour))
    }

    @Test
    fun itDoesNotMatterHowOftenTheFarmIsLookedAt() {
        val start = FarmRules.putInFeeder(farm(chicken(), cow(), barn = mapOf("lettuce" to 4, "corn" to 4)), Item.LETTUCE, 4, t0)
            .let { FarmRules.putInFeeder(it, Item.CORN, 4, t0) }
        // The animals are collected at the same moments; the feeder is looked at every minute, or only then.
        val collections = listOf(2, 5, 9, 14, 20, 27).map { t0 + it * hour + 7 * min }
        var often = start
        var at = t0
        while (at < t0 + 30 * hour) {
            at += min
            often = FarmRules.autoFeed(often, at)
            if (at in collections) often = FarmRules.collectAll(often, at)
        }
        var seldom = start
        for (c in collections) seldom = FarmRules.collectAll(FarmRules.autoFeed(seldom, c), c)
        seldom = FarmRules.autoFeed(seldom, t0 + 30 * hour)
        assertEquals(seldom, often)
        assertTrue(FarmRules.feederTotal(seldom) < 8)
        // Running it again changes nothing.
        assertEquals(seldom, FarmRules.autoFeed(seldom, t0 + 30 * hour))
    }

    @Test
    fun theFeedComesFirstBecauseItLastsLonger() {
        var w = farm(chicken(since = t0 + 3 * hour + 50 * min), barn = mapOf("lettuce" to 1, "chickenfeed" to 1))
        w = FarmRules.putInFeeder(w, Item.LETTUCE, 1, t0)
        w = FarmRules.putInFeeder(w, Item.CHICKEN_FEED, 1, t0)
        w = FarmRules.autoFeed(w, t0 + 4 * hour)
        assertEquals(0, w.inFeeder(Item.CHICKEN_FEED))
        assertEquals(1, w.inFeeder(Item.LETTUCE))
        assertEquals(t0 + 4 * hour + FarmFood.FEED_MINUTES * min, w.pens[0].fedUntil)
    }

    @Test
    fun eachAnimalOnlyEatsItsOwnFood() {
        var w = farm(chicken(since = t0 + 3 * hour + 55 * min), cow(since = t0 + 3 * hour + 50 * min), barn = mapOf("corn" to 2))
        w = FarmRules.putInFeeder(w, Item.CORN, 2, t0)
        w = FarmRules.autoFeed(w, t0 + 5 * hour)
        assertTrue(FarmRules.isHungry(w.pens[0], t0 + 5 * hour))
        assertFalse(FarmRules.isHungry(w.pens[1], t0 + 5 * hour))
        assertEquals(1, w.inFeeder(Item.CORN))
    }

    @Test
    fun theOneThatGotHungryFirstEatsFirst() {
        // Two hens, one portion: the one whose meal ran out first gets it.
        var w = farm(
            chicken(since = t0 + 4 * hour + 55 * min, fedUntil = t0 + 5 * hour),
            chicken(since = t0 + 3 * hour + 55 * min, fedUntil = t0 + 4 * hour),
            barn = mapOf("lettuce" to 1),
        )
        w = FarmRules.putInFeeder(w, Item.LETTUCE, 1, t0)
        w = FarmRules.autoFeed(w, t0 + 6 * hour)
        assertEquals(t0 + 5 * hour, w.pens[0].fedUntil)
        assertEquals(t0 + 8 * hour, w.pens[1].fedUntil)
    }

    @Test
    fun foodPutInForAnAnimalAlreadyHungryFeedsItAtOnceWithoutMakingTheHungryTime() {
        // Hungry since 4 h, with an egg half made.
        var w = farm(chicken(since = t0 + 3 * hour + 55 * min, fedUntil = t0 + 4 * hour), barn = mapOf("lettuce" to 1))
        assertTrue(FarmRules.isHungry(w.pens[0], t0 + 6 * hour))
        w = FarmRules.putInFeeder(w, Item.LETTUCE, 1, t0 + 6 * hour)
        val pen = w.pens[0]
        assertFalse(FarmRules.isHungry(pen, t0 + 6 * hour))
        assertEquals(t0 + 10 * hour, pen.fedUntil)
        // The half-made egg goes on from where it stopped: nothing was made while it was hungry.
        assertEquals(0, FarmRules.waiting(pen, t0 + 6 * hour))
        assertEquals(1, FarmRules.waiting(pen, t0 + 6 * hour + 5 * min))
        assertEquals(0, w.inFeeder(Item.LETTUCE))
    }

    @Test
    fun anAnimalWithAllItsProductsWaitingEatsOnlyOnceTheyAreCollected() {
        // A hen fed until 4 h, never collected: by 4 h she has three eggs waiting and makes nothing more.
        var w = FarmRules.putInFeeder(farm(chicken(), barn = mapOf("lettuce" to 2)), Item.LETTUCE, 2, t0)
        w = FarmRules.autoFeed(w, t0 + 30 * hour)
        // A whole day later the feeder still has both portions.
        assertEquals(2, w.inFeeder(Item.LETTUCE))
        assertEquals(3, FarmRules.waiting(w.pens[0], t0 + 30 * hour))
        // Collected, she eats then, and lays again from that moment.
        w = FarmRules.collect(w, 0, t0 + 30 * hour)
        w = FarmRules.autoFeed(w, t0 + 30 * hour)
        assertEquals(1, w.inFeeder(Item.LETTUCE))
        assertEquals(t0 + 34 * hour, w.pens[0].fedUntil)
        assertEquals(1, FarmRules.waiting(w.pens[0], t0 + 30 * hour + 10 * min))
        // Full again when that meal ran out, she waited; collected at 40 h, she eats from then on, not before.
        w = FarmRules.autoFeed(w, t0 + 40 * hour)
        assertEquals(1, w.inFeeder(Item.LETTUCE))
        w = FarmRules.autoFeed(FarmRules.collect(w, 0, t0 + 40 * hour), t0 + 41 * hour)
        assertEquals(0, w.inFeeder(Item.LETTUCE))
        assertEquals(t0 + 44 * hour, w.pens[0].fedUntil)
    }

    @Test
    fun takingFoodOutFirstLetsTheAnimalsEatWhatWasDue() {
        var w = FarmRules.putInFeeder(farm(chicken(), barn = mapOf("lettuce" to 2)), Item.LETTUCE, 2, t0)
        // At 4 h 10 the hen already ate one portion (at 4 h); only the other comes back.
        w = FarmRules.collect(w, 0, t0 + 3 * hour + 55 * min)
        w = FarmRules.takeFromFeeder(w, Item.LETTUCE, 2, t0 + 4 * hour + 10 * min)
        assertEquals(1, w.count(Item.LETTUCE))
        assertEquals(t0 + 8 * hour, w.pens[0].fedUntil)
    }

    @Test
    fun collectAllLetsAFullAnimalEatFromTheFeederBeforeTheBarn() {
        // Full and hungry since 4 h; lettuce in the feeder and in the barn.
        var w = FarmRules.putInFeeder(farm(chicken(), barn = mapOf("lettuce" to 2), coins = 500), Item.LETTUCE, 1, t0)
        w = FarmRules.gatherAll(w, t0 + 6 * hour).first
        assertEquals(0, w.inFeeder(Item.LETTUCE))
        assertEquals(1, w.count(Item.LETTUCE))
        assertEquals(3, w.count(Item.EGG))
        assertEquals(t0 + 10 * hour, w.pens[0].fedUntil)
    }

    @Test
    fun withoutTheFeederAHungryAnimalStillWaitsAsBefore() {
        val w = farm(chicken(), barn = mapOf("lettuce" to 5), feeder = false)
        assertEquals(w, FarmRules.autoFeed(w, t0 + 10 * hour))
        assertTrue(FarmRules.isHungry(w.pens[0], t0 + 10 * hour))
        // A tap still feeds it from the barn.
        assertFalse(FarmRules.isHungry(FarmRules.feed(w, 0, t0 + 10 * hour).pens[0], t0 + 10 * hour))
    }

    @Test
    fun anAnimalFromAnOldSaveWithNoMealTimeIsLeftAlone() {
        val w = FarmRules.putInFeeder(farm(chicken(fedUntil = null), barn = mapOf("lettuce" to 1)), Item.LETTUCE, 1, t0)
        assertEquals(w, FarmRules.autoFeed(w, t0 + 50 * hour))
    }

    @Test
    fun theFeederMakesTheSameAnimalAsBeforeWithFoodAndAffection() {
        // It only feeds: the hearts and the rest stay as they were.
        val pen = chicken(since = t0 + 3 * hour + 55 * min).copy(pats = 7, lastPat = t0)
        var w = FarmRules.putInFeeder(farm(pen, barn = mapOf("lettuce" to 1)), Item.LETTUCE, 1, t0)
        w = FarmRules.autoFeed(w, t0 + 5 * hour)
        assertEquals(t0 + 8 * hour, w.pens[0].fedUntil)
        assertEquals(7, w.pens[0].pats)
        assertEquals(FarmRules.affection(farm(pen), pen, t0 + 5 * hour), FarmRules.affection(w, w.pens[0], t0 + 5 * hour))
        assertEquals(Animal.CHICKEN, w.pens[0].kind)
    }

    // In the scene.

    @Test
    fun theTroughStandsInsideThePaddockAndClearOfEveryAnimalAndOfTheBedsBehindIt() {
        for ((width, height) in listOf(720f to 1280f, 1080f to 2000f, 1600f to 2400f)) for (pens in 1..9) {
            val grid = FarmMap.board(width, height, 18, pens).grid
            val px = farmPixel(grid)
            val box = FarmMap.feederBounds(grid)
            val paddock = FarmMap.paddock(pens)
            for (foot in listOf(Offset(box.left, box.bottom), Offset(box.right, box.bottom))) {
                val (c, r) = grid.toMap(foot)
                // It stands against the fence in a narrow corner: both legs inside it, if not as far in as an animal.
                assertTrue("foot at $c,$r outside $paddock", c >= paddock.col + 0.05f && c <= paddock.col + paddock.cols - 0.05f && r >= paddock.row + 0.05f && r <= paddock.row + paddock.rows - 0.05f)
            }
            // The animals with their bubbles, and the beds with their ripe crops, as the look tests draw them.
            for (cell in FarmMap.pens.take(pens)) {
                val f = grid.center(cell.first, cell.second)
                assertFalse("over the animal at $cell", box.overlaps(Rect(f.x - px * 8, f.y - px * 34, f.x + px * 8, f.y + px * 3)))
            }
            // A bed in front of it may hide its legs behind a tall ripe crop, as the scene draws front over back;
            // but the trough never stands over a bed behind it.
            val (fc, fr) = FarmMap.FEEDER_CELL
            for (cell in FarmMap.plots.filter { it.first + it.second <= fc + fr }) {
                val f = grid.center(cell.first, cell.second)
                assertFalse("over the bed at $cell", box.overlaps(Rect(f.x - px * 6, f.y - px * 20, f.x + px * 10, f.y + px * 5)))
            }
        }
    }

    // Saves.

    /** A farm saved before the feeder (save version 3), with a hungry hen. */
    private val v3Save = """
        {"coins":2000,"stars":60,"version":3,
         "barn":{"lettuce":4},
         "pens":[{"animal":"chicken","since":1800000000000,"adopted":1800000000000,"fedUntil":1800000000000}],
         "upgrades":{"mill":1}}
    """.trimIndent()

    @Test
    fun aSaveFromBeforeTheFeederOpensUnchangedAndCanBuyIt() {
        val old = AppJson.decodeFromString(FarmWorld.serializer(), v3Save)
        assertEquals(emptyMap<String, Int>(), old.feeder)
        assertEquals(0, old.upgrades.feeder)
        val w = FarmRules.migrate(old, t0)
        assertEquals(old, w)
        assertEquals(w, FarmRules.autoFeed(w, t0 + hour))
        var bought = FarmRules.upgrade(w, UpgradeTrack.FEEDER, t0 + hour)
        assertTrue(FarmRules.hasFeeder(bought))
        bought = FarmRules.putInFeeder(bought, Item.LETTUCE, 4, t0 + hour)
        // The hungry hen eats at once, and three portions wait.
        assertEquals(3, bought.inFeeder(Item.LETTUCE))
        assertEquals(t0 + 5 * hour, bought.pens[0].fedUntil)
        assertEquals(bought, AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), bought)))
    }
}
