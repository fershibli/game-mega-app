package io.github.fershibli.megagames.games

import androidx.compose.ui.geometry.Offset
import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.games.farm.Animal
import io.github.fershibli.megagames.games.farm.FarmMap
import io.github.fershibli.megagames.games.farm.FarmProgress
import io.github.fershibli.megagames.games.farm.FarmRules
import io.github.fershibli.megagames.games.farm.FarmSprites
import io.github.fershibli.megagames.games.farm.FarmWorld
import io.github.fershibli.megagames.ui.art.IsoGrid
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Every animal stands wholly inside the paddock's fence, whatever was bought and in what order:
 * the feet of its picture (the bottom corners, as the scene draws it) lie on the paddock's ground,
 * well clear of the fence. A cow bought third once stood across the right fence, and stayed there
 * when the paddock grew for the fourth animal.
 */
class FarmPaddockTest {
    private val t0 = 1_800_000_000_000L

    /** Viewports of a small phone, a common phone and a tablet, in pixels. */
    private val viewports = listOf(720f to 1280f, 1080f to 2000f, 1600f to 2400f)

    /** How far inside the fence, in tiles, the feet of every animal must stay. */
    private val margin = 0.25f

    /** Problems with the animals of [w] on [grid]: each one whose feet are not inside the fence, as text. */
    private fun outside(grid: IsoGrid, w: FarmWorld): List<String> {
        val paddock = FarmMap.paddock(w.pens.size)
        val out = ArrayList<String>()
        w.pens.forEachIndexed { i, pen ->
            for (frame in FarmSprites.animals.getValue(pen.kind)) {
                val box = FarmMap.penBounds(grid, i, frame)
                for (foot in listOf(Offset(box.left, box.bottom), Offset(box.right, box.bottom))) {
                    val (c, r) = grid.toMap(foot)
                    val inside = c >= paddock.col + margin && c <= paddock.col + paddock.cols - margin &&
                        r >= paddock.row + margin && r <= paddock.row + paddock.rows - margin
                    if (!inside) out += "animal $i (${pen.kind.key}) with ${w.pens.size} animals has a foot at $c,$r, outside $paddock"
                }
            }
        }
        return out
    }

    private fun gridsFor(w: FarmWorld): List<IsoGrid> =
        viewports.map { (width, height) -> FarmMap.board(width, height, w.plots.size, w.pens.size).grid }

    @Test
    fun chickenChickenCowCowAllStayInsideAtEveryStep() {
        var w = FarmWorld(coins = 10_000, stars = FarmProgress.COW_STARS)
        for ((step, animal) in listOf(Animal.CHICKEN, Animal.CHICKEN, Animal.COW, Animal.COW).withIndex()) {
            w = FarmRules.buyAnimal(w, animal, t0 + step * 1_000L)
            assertEquals(step + 1, w.pens.size)
            for (grid in gridsFor(w)) assertEquals(emptyList<String>(), outside(grid, w))
        }
    }

    @Test
    fun aSavedFarmLoadsWithItsAnimalsInside() {
        // Where an animal stands comes only from its place in the list, so a farm saved before
        // this fix opens with its animals inside, and so does one that buys another after loading.
        var w = FarmWorld(coins = 10_000, stars = FarmProgress.COW_STARS)
        for (animal in listOf(Animal.CHICKEN, Animal.CHICKEN, Animal.COW)) w = FarmRules.buyAnimal(w, animal, t0)
        val back = AppJson.decodeFromString(FarmWorld.serializer(), AppJson.encodeToString(FarmWorld.serializer(), w))
        for (grid in gridsFor(back)) assertEquals(emptyList<String>(), outside(grid, back))
        val more = FarmRules.buyAnimal(back, Animal.COW, t0 + 1_000L)
        assertEquals(4, more.pens.size)
        for (grid in gridsFor(more)) assertEquals(emptyList<String>(), outside(grid, more))
    }

    @Test
    fun everyKindFitsInEverySpotOfTheBiggestPaddock() {
        // Each kind of animal in each of the paddock's spots, with the paddock as big as it gets for that many.
        for (kind in Animal.entries) for (n in 1..FarmMap.pens.size) {
            val w = FarmWorld(pens = List(n) { io.github.fershibli.megagames.games.farm.Pen(kind.key, t0, adopted = t0) })
            for (grid in gridsFor(w)) assertEquals(emptyList<String>(), outside(grid, w))
        }
    }

}
