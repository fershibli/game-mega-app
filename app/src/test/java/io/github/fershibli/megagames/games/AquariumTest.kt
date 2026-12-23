package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.games.aquarium.AquariumRules
import io.github.fershibli.megagames.games.aquarium.AquariumWorld
import io.github.fershibli.megagames.games.aquarium.Decoration
import io.github.fershibli.megagames.games.aquarium.FishKind
import io.github.fershibli.megagames.games.aquarium.Need
import io.github.fershibli.megagames.games.aquarium.aquariumLesson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AquariumTest {
    private val hour = 3_600_000L
    private val t0 = 1_800_000_000_000L

    private fun AquariumWorld.at(now: Long) = Need.entries.associateWith { AquariumRules.level(this, it, now) }

    @Test
    fun theFirstAquariumHasTwoFishAPlantAndALittleHunger() {
        val w = AquariumRules.start(t0)
        assertTrue(w.started)
        assertEquals(listOf(FishKind.GOLDFISH, FishKind.GUPPY), w.swimmers)
        assertTrue(w.shows(Decoration.PLANT))
        assertFalse(w.owns(Decoration.CASTLE))
        assertEquals(AquariumRules.START_PEARLS, w.pearls)
        assertEquals(mapOf(Need.FOOD to 60, Need.CLEAN to 85), w.at(t0))
    }

    @Test
    fun theBarsGoDownSlowlyAndNeverBelowTheFloor() {
        val w = AquariumRules.start(t0)
        // Food: 80 points in 12 hours, so 60 % is down to 20 % in 6 hours.
        assertEquals(40, AquariumRules.level(w, Need.FOOD, t0 + 3 * hour))
        assertEquals(20, AquariumRules.level(w, Need.FOOD, t0 + 6 * hour))
        assertEquals(20, AquariumRules.level(w, Need.FOOD, t0 + 1_000 * hour))
        // The glass takes four times as long.
        assertEquals(80, AquariumRules.level(w, Need.CLEAN, t0 + 3 * hour))
        assertEquals(20, AquariumRules.level(w, Need.CLEAN, t0 + 1_000 * hour))
        // A clock set far back shows a full bar, never more than full.
        assertEquals(100, AquariumRules.level(w, Need.FOOD, t0 - 50 * hour))
    }

    @Test
    fun theLowestNeedIsTheOneShownWhenItIsLow() {
        val w = AquariumRules.start(t0)
        assertNull(AquariumRules.lowest(w, t0))
        assertEquals(Need.FOOD, AquariumRules.lowest(w, t0 + 5 * hour))
        val fed = AquariumRules.feed(AquariumRules.feed(w, t0 + 40 * hour), t0 + 40 * hour)
        assertEquals(Need.CLEAN, AquariumRules.lowest(fed, t0 + 40 * hour))
    }

    @Test
    fun feedingHungryFishFindsPearlsButFeedingFullFishDoesNot() {
        val hungry = AquariumRules.start(t0)
        val fed = AquariumRules.feed(hungry, t0)
        assertEquals(95, AquariumRules.level(fed, Need.FOOD, t0))
        assertEquals(hungry.pearls + AquariumRules.FEED_PEARLS, fed.pearls)
        // Already almost full: more flakes, no more pearls, and the bar stops at 100.
        val again = AquariumRules.feed(fed, t0)
        assertEquals(100, AquariumRules.level(again, Need.FOOD, t0))
        assertEquals(fed.pearls, again.pearls)
        // Once it is back down to 80 %, it counts again (100 → 80 takes 3 hours).
        val later = t0 + 3 * hour
        assertEquals(80, AquariumRules.level(again, Need.FOOD, later))
        assertEquals(again.pearls + AquariumRules.FEED_PEARLS, AquariumRules.feed(again, later).pearls)
    }

    @Test
    fun wipingADirtyGlassMakesItSparkleAndFindsPearls() {
        val w = AquariumRules.start(t0)
        val tooSoon = AquariumRules.clean(w, t0)
        assertEquals(100, AquariumRules.level(tooSoon, Need.CLEAN, t0))
        assertEquals(w.pearls, tooSoon.pearls)
        val later = t0 + 30 * hour
        val wiped = AquariumRules.clean(w, later)
        assertEquals(100, AquariumRules.level(wiped, Need.CLEAN, later))
        assertEquals(w.pearls + AquariumRules.CLEAN_PEARLS, wiped.pearls)
    }

    @Test
    fun pearlsStopBeforeFourDigits() {
        val rich = AquariumRules.start(t0).copy(pearls = 998, fedAt = 0L)
        assertEquals(AquariumRules.MAX_PEARLS, AquariumRules.feed(rich, t0).pearls)
        assertTrue(AquariumRules.MAX_PEARLS < 1_000)
    }

    @Test
    fun fishAndDecorationsAreBoughtOnceWithEnoughPearls() {
        val w = AquariumRules.start(t0).copy(pearls = 50)
        // Not enough pearls: nothing changes.
        assertEquals(w.copy(pearls = 5), AquariumRules.buy(w.copy(pearls = 5), Decoration.ROCKS))
        assertFalse(AquariumRules.canBuy(w.copy(pearls = 5), Decoration.ROCKS))
        val withNeon = AquariumRules.buy(w, FishKind.NEON)
        assertEquals(listOf(FishKind.GOLDFISH, FishKind.GUPPY, FishKind.NEON), withNeon.swimmers)
        assertEquals(50 - FishKind.NEON.price, withNeon.pearls)
        // The same kind can't be bought twice.
        assertFalse(AquariumRules.canBuy(withNeon, FishKind.NEON))
        assertEquals(withNeon, AquariumRules.buy(withNeon, FishKind.NEON))
        val withRocks = AquariumRules.buy(withNeon, Decoration.ROCKS)
        assertTrue(withRocks.shows(Decoration.ROCKS))
        assertEquals(withNeon.pearls - Decoration.ROCKS.price, withRocks.pearls)
        assertEquals(withRocks, AquariumRules.buy(withRocks, Decoration.ROCKS))
    }

    @Test
    fun decorationsArePutAwayAndShownAgainButNeverLost() {
        val w = AquariumRules.start(t0)
        val away = AquariumRules.toggle(w, Decoration.PLANT)
        assertTrue(away.owns(Decoration.PLANT))
        assertFalse(away.shows(Decoration.PLANT))
        val back = AquariumRules.toggle(away, Decoration.PLANT)
        assertTrue(back.shows(Decoration.PLANT))
        // Something not bought can't be shown.
        assertEquals(w, AquariumRules.toggle(w, Decoration.CASTLE))
    }

    @Test
    fun everyPriceStaysSmallAndTheFirstFishAreFree() {
        assertEquals(0, FishKind.GOLDFISH.price)
        assertEquals(0, FishKind.GUPPY.price)
        for (kind in FishKind.entries) assertTrue(kind.price < 100)
        for (d in Decoration.entries) assertTrue(d.price in 1 until 100)
    }

    @Test
    fun theKeysNeverChange() {
        assertEquals(listOf("goldfish", "guppy", "neon", "angel", "clown", "puffer"), FishKind.entries.map { it.key })
        assertEquals(listOf("plant", "rocks", "shell", "coral", "chest", "castle"), Decoration.entries.map { it.key })
    }

    @Test
    fun theAquariumIsSavedAndReadBackEvenWithKeysFromANewerVersion() {
        val w = AquariumRules.toggle(AquariumRules.buy(AquariumRules.start(t0).copy(pearls = 40), Decoration.CHEST), Decoration.PLANT)
        val json = AppJson.encodeToString(AquariumWorld.serializer(), w)
        assertEquals(w, AppJson.decodeFromString(AquariumWorld.serializer(), json))
        // A fish a newer version knows is kept in the file but not drawn; an empty file is a new aquarium.
        val newer = AppJson.decodeFromString(AquariumWorld.serializer(), """{"fish":["goldfish","dragon"],"pearls":3,"sparkle":true}""")
        assertEquals(listOf(FishKind.GOLDFISH), newer.swimmers)
        assertFalse(AppJson.decodeFromString(AquariumWorld.serializer(), "{}").started)
    }

    @Test
    fun theLessonIsHungryAndDirtyWhateverTheTimeAndCanBuyTheRocks() {
        for (now in listOf(t0, t0 + 10_000 * hour)) {
            assertEquals(mapOf(Need.FOOD to 20, Need.CLEAN to 20), aquariumLesson.at(now))
            val cared = AquariumRules.clean(AquariumRules.feed(aquariumLesson, now), now)
            assertTrue(AquariumRules.canBuy(cared, Decoration.ROCKS))
            assertFalse(AquariumRules.canBuy(aquariumLesson, Decoration.ROCKS))
        }
    }
}
