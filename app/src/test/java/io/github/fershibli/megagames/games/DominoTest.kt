package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.domino.Domino
import io.github.fershibli.megagames.games.domino.DominoAi
import io.github.fershibli.megagames.games.domino.DominoLayout
import io.github.fershibli.megagames.games.domino.DominoState
import io.github.fershibli.megagames.games.domino.End
import io.github.fershibli.megagames.games.domino.LineLayout
import io.github.fershibli.megagames.games.domino.Placed
import io.github.fershibli.megagames.games.domino.Tile
import io.github.fershibli.megagames.games.domino.TileBox
import io.github.fershibli.megagames.games.domino.dominoLesson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DominoTest {
    private fun t(a: Int, b: Int) = Tile(minOf(a, b), maxOf(a, b))

    /** Every tile of the set is somewhere: in a hand, in the stock or on the line, once. */
    private fun assertWholeSet(s: DominoState) {
        val all = s.hands.flatten() + s.stock + s.line.map { it.tile }
        assertEquals(28, all.size)
        assertEquals(Tile.SET.toSet(), all.toSet())
    }

    /** Each tile of the line touches the next with the same number. */
    private fun assertLineMatches(s: DominoState) {
        for (i in 0 until s.line.size - 1) assertEquals(s.line[i].right, s.line[i + 1].left)
    }

    @Test
    fun theSetHas28TilesAndEachSeatGetsSeven() {
        assertEquals(28, Tile.SET.size)
        assertEquals(28, Tile.SET.toSet().size)
        val two = Domino.newGame(2, Random(1))
        assertTrue(two.hands.all { it.size == 7 })
        assertEquals(14, two.stock.size)
        assertWholeSet(two)
        val four = Domino.newGame(4, Random(1))
        assertTrue(four.hands.all { it.size == 7 })
        assertTrue(four.stock.isEmpty())
        assertWholeSet(four)
    }

    @Test
    fun theFirstHandStartsWithTheHighestDoubleAndNothingElse() {
        repeat(30) { seed ->
            val s = Domino.newGame(4, Random(seed))
            // With four, every tile is dealt, so the 6-6 always starts.
            assertEquals(t(6, 6), s.opening)
            assertTrue(t(6, 6) in s.hands[s.turn])
            assertEquals(listOf(t(6, 6)), Domino.moves(s).map { it.tile })
        }
        repeat(30) { seed ->
            val s = Domino.newGame(2, Random(seed))
            val held = s.hands.flatten()
            val best = held.filter { it.double }.maxByOrNull { it.a }
            if (best != null) assertEquals(best, s.opening)
            assertTrue(s.opening!! in s.hands[s.turn])
        }
    }

    @Test
    fun aTileGoesOnTheEndItMatchesTurnedTheRightWay() {
        var s = DominoState(seats = 2, hands = listOf(listOf(t(2, 5), t(4, 6), t(0, 0)), listOf(t(1, 1))), line = listOf(Placed(2, 4)), lacks = listOf(0, 0))
        assertEquals(listOf(End.LEFT), Domino.endsFor(s, t(2, 5)))
        assertEquals(listOf(End.RIGHT), Domino.endsFor(s, t(4, 6)))
        assertTrue(Domino.endsFor(s, t(0, 0)).isEmpty())
        assertNull(Domino.play(s, t(0, 0), End.LEFT))
        assertNull(Domino.play(s, t(4, 6), End.LEFT))
        s = Domino.play(s, t(2, 5), End.LEFT)!!
        assertEquals(listOf(Placed(5, 2), Placed(2, 4)), s.line)
        assertEquals(1, s.leftCount)
        assertEquals(1, s.turn)
        assertLineMatches(s)
    }

    @Test
    fun twoEndsWithTheSameNumberAreOneChoice() {
        val s = DominoState(seats = 2, hands = listOf(listOf(t(3, 6)), listOf(t(1, 1))), line = listOf(Placed(3, 3)), lacks = listOf(0, 0))
        assertEquals(listOf(End.LEFT), Domino.endsFor(s, t(3, 6)))
        val both = s.copy(line = listOf(Placed(3, 5)), hands = listOf(listOf(t(3, 5)), listOf(t(1, 1))))
        assertEquals(listOf(End.LEFT, End.RIGHT), Domino.endsFor(both, t(3, 5)))
    }

    @Test
    fun withNothingToPlayYouBuyAndPassOnlyWhenTheStockIsOut() {
        val s = DominoState(
            seats = 2, hands = listOf(listOf(t(0, 1)), listOf(t(1, 1), t(2, 2))), line = listOf(Placed(5, 6)),
            stock = listOf(t(3, 4), t(5, 5)), lacks = listOf(0, 0),
        )
        assertTrue(Domino.mustDraw(s))
        assertNull(Domino.pass(s))
        val once = Domino.draw(s)!!
        assertEquals(listOf(t(0, 1), t(3, 4)), once.hands[0])
        assertEquals(0, once.turn)
        assertEquals(1, once.last!!.drew)
        val twice = Domino.draw(once)!!
        assertEquals(2, twice.last!!.drew)
        // The 5-5 fits: no more buying.
        assertFalse(Domino.mustDraw(twice))
        assertNull(Domino.draw(twice))
        val out = s.copy(stock = emptyList())
        assertTrue(Domino.mustPass(out))
        val passed = Domino.pass(out)!!
        assertEquals(1, passed.turn)
        // Everybody now knows seat 0 has no 5 and no 6.
        assertEquals((1 shl 5) or (1 shl 6), passed.lacks[0])
    }

    @Test
    fun goingOutScoresThePipsOfTheOtherSide() {
        val two = DominoState(seats = 2, hands = listOf(listOf(t(4, 6)), listOf(t(1, 2), t(5, 6))), line = listOf(Placed(2, 4)), lacks = listOf(0, 0))
        val end = Domino.play(two, t(4, 6), End.RIGHT)!!
        assertNotNull(end.result)
        assertEquals(0, end.result!!.outSeat)
        assertEquals(listOf(14, 0), end.result!!.points)
        assertEquals(listOf(14, 0), end.scores)
        // In pairs both opponents' tiles count, and the partner's do not.
        val four = DominoState(
            seats = 4, hands = listOf(listOf(t(4, 6)), listOf(t(1, 2)), listOf(t(6, 6)), listOf(t(0, 5))),
            line = listOf(Placed(2, 4)), lacks = List(4) { 0 },
        )
        val r = Domino.play(four, t(4, 6), End.RIGHT)!!.result!!
        assertEquals(0, r.winner)
        assertEquals(listOf(8, 0), r.points)
    }

    @Test
    fun aClosedLineGoesToTheSideWithFewerPips() {
        // Nobody holds a 0 or a 6: four passes close the line.
        var s = DominoState(
            seats = 4, hands = listOf(listOf(t(1, 2)), listOf(t(3, 4), t(5, 5)), listOf(t(1, 1)), listOf(t(2, 3))),
            line = listOf(Placed(0, 6)), lacks = List(4) { 0 }, starter = 3,
        )
        repeat(4) { s = Domino.pass(s)!! }
        val r = s.result!!
        assertEquals(-1, r.outSeat)
        assertEquals(listOf(5, 22), r.pips)
        assertEquals(0, r.winner)
        assertEquals(listOf(22, 0), r.points)
        // The winner with fewer pips starts the next hand.
        assertEquals(2, Domino.nextHand(s, Random(3)).turn)
        // Equal pips: nobody scores.
        var tie = DominoState(seats = 2, hands = listOf(listOf(t(1, 2)), listOf(t(0, 3))), line = listOf(Placed(5, 6)), lacks = listOf(0, 0))
        tie = Domino.pass(Domino.pass(tie)!!)!!
        assertEquals(-1, tie.result!!.winner)
        assertEquals(listOf(0, 0), tie.scores)
    }

    @Test
    fun theGameEndsWhenASideReachesTheGoal() {
        val s = DominoState(seats = 2, hands = listOf(listOf(t(4, 6)), listOf(t(5, 6), t(4, 4))), line = listOf(Placed(2, 4)), lacks = listOf(0, 0), scores = listOf(40, 10))
        val end = Domino.play(s, t(4, 6), End.RIGHT)!!
        assertEquals(listOf(59, 10), end.scores)
        assertTrue(end.finished)
        // Whoever went out starts the next hand, with any tile.
        val next = Domino.nextHand(end.copy(finished = false), Random(1))
        assertEquals(0, next.turn)
        assertNull(next.opening)
    }

    @Test
    fun computersPlayWholeGamesAtEveryLevelWithTwoAndFour() {
        for (seats in listOf(2, 4)) for (d in Difficulty.STANDARD) repeat(15) { seed ->
            val random = Random(seed * 31 + seats)
            var s = Domino.newGame(seats, random)
            var steps = 0
            while (!s.finished) {
                if (s.handOver) s = Domino.nextHand(s, random)
                val next = DominoAi.step(s, d, random)
                assertTrue("a step changes the game", next != s || next.handOver)
                s = next
                assertWholeSet(s)
                assertLineMatches(s)
                assertTrue(++steps < 5000)
            }
            assertTrue(s.scores.any { it >= Domino.TARGET })
        }
    }

    @Test
    fun theComputerNeverLooksAtHiddenTiles() {
        repeat(60) { seed ->
            val random = Random(seed)
            var s = Domino.newGame(if (seed % 2 == 0) 2 else 4, random)
            // Play a few steps so the line has some tiles.
            repeat(4 + seed % 5) { if (!s.handOver) s = DominoAi.step(s, Difficulty.MEDIUM, random) }
            if (s.handOver) return@repeat
            val me = s.turn
            // Shuffle the tiles it cannot see among the other hands and the stock, keeping the counts.
            val hidden = (s.hands.indices.filter { it != me }.flatMap { s.hands[it] } + s.stock).shuffled(Random(seed + 99))
            var k = 0
            val hands = s.hands.mapIndexed { i, h -> if (i == me) h else List(h.size) { hidden[k++] } }
            val other = s.copy(hands = hands, stock = List(s.stock.size) { hidden[k++] })
            for (d in listOf(Difficulty.MEDIUM, Difficulty.HARD)) {
                assertEquals(DominoAi.choose(s, d, Random(5)), DominoAi.choose(other, d, Random(5)))
            }
        }
    }

    @Test
    fun hardWinsMoreThanEasy() {
        var hard = 0
        val games = 120
        repeat(games) { seed ->
            val random = Random(seed)
            var s = Domino.newGame(2, random)
            while (!s.finished) {
                if (s.handOver) s = Domino.nextHand(s, random)
                val level = if (s.turn == 0) Difficulty.HARD else Difficulty.EASY
                s = DominoAi.step(s, level, random)
            }
            if (s.scores[0] > s.scores[1]) hard++
        }
        assertTrue("Hard won $hard of $games", hard > games * 0.6)
    }

    @Test
    fun theComputerAnswersQuickly() {
        val random = Random(7)
        var s = Domino.newGame(4, random)
        val started = System.nanoTime()
        repeat(200) {
            if (s.finished) s = Domino.newGame(4, random)
            if (s.handOver) s = Domino.nextHand(s, random)
            s = DominoAi.step(s, Difficulty.HARD, random)
        }
        val each = (System.nanoTime() - started) / 200 / 1_000_000.0
        assertTrue("$each ms a move", each < 50)
    }

    /** The square of [box] that shows the number on [line]'s [left] side (the whole box for a double). */
    private fun half(box: TileBox, tile: Placed, left: Boolean): FloatArray {
        if (box.double) return floatArrayOf(box.x, box.y, box.x + box.w, box.y + box.h)
        val first = box.leftFirst == left
        return when {
            box.vertical && first -> floatArrayOf(box.x, box.y, box.x + 1, box.y + 1)
            box.vertical -> floatArrayOf(box.x, box.y + 1, box.x + 1, box.y + 2)
            first -> floatArrayOf(box.x, box.y, box.x + 1, box.y + 1)
            else -> floatArrayOf(box.x + 1, box.y, box.x + 2, box.y + 1)
        }
    }

    private fun near(a: Float, b: Float) = kotlin.math.abs(a - b) < 0.01f

    /**
     * Checks a laid-out line: no two tiles overlap, each tile touches the next with the halves that
     * match, doubles lie across the line and the tiles next to a double touch the middle of its long
     * side, and the table stays a little wider than a row at most.
     */
    private fun assertLaidOut(line: List<Placed>, leftCount: Int, name: String = "$line/$leftCount"): LineLayout {
        val layout = DominoLayout.layout(line, leftCount)
        val boxes = layout.tiles
        assertEquals(line.size, boxes.size)
        for (i in boxes.indices) {
            assertEquals("$name: tile $i is a double", line[i].left == line[i].right, boxes[i].double)
            for (j in i + 1 until boxes.size) {
                val a = boxes[i]
                val b = boxes[j]
                val overlap = a.x < b.x + b.w - 0.01f && b.x < a.x + a.w - 0.01f && a.y < b.y + b.h - 0.01f && b.y < a.y + a.h - 0.01f
                assertFalse("$name: tiles $i and $j overlap", overlap)
            }
        }
        for (i in 0 until boxes.size - 1) {
            val a = half(boxes[i], line[i], left = false)
            val b = half(boxes[i + 1], line[i + 1], left = true)
            // Side by side (sharing a vertical edge) or one above the other (sharing a horizontal one).
            val sideBySide = (near(a[2], b[0]) || near(b[2], a[0])) && a[1] < b[3] - 0.01f && b[1] < a[3] - 0.01f
            val stacked = (near(a[3], b[1]) || near(b[3], a[1])) && a[0] < b[2] - 0.01f && b[0] < a[2] - 0.01f
            assertTrue("$name: tiles $i and ${i + 1} touch with the matching halves", sideBySide || stacked)
            for ((d, other) in listOf(boxes[i] to b, boxes[i + 1] to a)) {
                if (!d.double) continue
                // The other tile meets the long side of the double, in its middle.
                if (d.vertical) {
                    assertTrue("$name: tiles $i and ${i + 1} meet the long side of the double", sideBySide)
                    assertTrue("$name: tiles $i and ${i + 1} meet the middle of the double", near((other[1] + other[3]) / 2, d.y + 1))
                } else {
                    assertTrue("$name: tiles $i and ${i + 1} meet the long side of the double", stacked)
                    assertTrue("$name: tiles $i and ${i + 1} meet the middle of the double", near((other[0] + other[2]) / 2, d.x + 1))
                }
            }
        }
        // A row reaches 6 cells from the middle; a double at the very end of a row and another just
        // after the turn can take it 1.5 cells farther, never more.
        val reach = DominoLayout.WIDTH / 2 + 1.5f
        assertTrue("$name: the line stays on the table", layout.minX >= -reach && layout.maxX <= reach)
        for (slot in listOf(layout.leftSlot, layout.rightSlot, layout.leftDoubleSlot, layout.rightDoubleSlot)) {
            for (b in boxes) {
                val overlap = slot.x < b.x + b.w - 0.01f && b.x < slot.x + slot.w - 0.01f && slot.y < b.y + b.h - 0.01f && b.y < slot.y + slot.h - 0.01f
                assertFalse("$name: a slot covers a tile", overlap)
            }
        }
        return layout
    }

    /** The line made of [tiles] in order, each turned to match the one before. */
    private fun chain(vararg tiles: Int): List<Placed> = tiles.toList().zipWithNext { a, b -> Placed(a, b) }

    @Test
    fun theLineIsLaidOutWithoutOverlapsAndEachTileTouchesTheNext() {
        // Thousands of real lines, played from the whole set at random on both ends.
        val random = Random(7)
        repeat(4000) {
            val pool = Tile.SET.shuffled(random).toMutableList()
            val first = pool.removeAt(0)
            val line = ArrayDeque(listOf(Placed(first.a, first.b)))
            var leftCount = 0
            while (true) {
                val l = line.first().left
                val r = line.last().right
                val fits = pool.filter { it.a == l || it.b == l || it.a == r || it.b == r }
                if (fits.isEmpty()) break
                val t = fits.random(random)
                pool.remove(t)
                val onLeft = (t.a == l || t.b == l) && (!(t.a == r || t.b == r) || random.nextBoolean())
                if (onLeft) {
                    line.addFirst(if (t.b == l) Placed(t.a, t.b) else Placed(t.b, t.a))
                    leftCount++
                } else {
                    line.addLast(if (t.a == r) Placed(t.a, t.b) else Placed(t.b, t.a))
                }
                assertLaidOut(line.toList(), leftCount)
            }
        }
    }

    @Test
    fun doublesInARowLieAcrossIt() {
        // 3-3 and 3-2 on the left of the first tile 2-4, then 4-4 and 4-6 on its right.
        val line = chain(3, 3, 2, 4, 4, 6)
        val layout = assertLaidOut(line, 2)
        assertTrue(layout.tiles[0].double && layout.tiles[0].vertical && near(layout.tiles[0].y, -1f))
        assertTrue(layout.tiles[3].double && layout.tiles[3].vertical && near(layout.tiles[3].y, -1f))
        // The tiles beside them lie along the row, on its middle.
        for (i in listOf(1, 2, 4)) assertTrue(!layout.tiles[i].vertical && near(layout.tiles[i].y, -0.5f))
    }

    @Test
    fun aDoubleAtTheEndOfARowTurnsFromTheMiddleOfItsSide() {
        // Two tiles fill the row, the double ends it, and the next tile turns down from its middle.
        val line = chain(0, 1, 2, 3, 3, 4, 5)
        val layout = assertLaidOut(line, 0)
        val double = layout.tiles[3]
        val turn = layout.tiles[4]
        assertTrue(double.double && double.vertical && near(double.x, 5f))
        assertTrue(turn.vertical && near(turn.x, 6f) && near(turn.y, -0.5f))
    }

    @Test
    fun aDoubleJustAfterATurnLiesAcrossTheStretchDown() {
        // The row is full, 3-4 turns down, then 4-4 lies across under it and 4-5 goes on straight down.
        val line = chain(0, 1, 2, 3, 4, 4, 5, 6)
        val layout = assertLaidOut(line, 0)
        val turn = layout.tiles[3]
        val double = layout.tiles[4]
        val down = layout.tiles[5]
        assertTrue(turn.vertical && !turn.double)
        assertTrue(double.double && !double.vertical && near(double.x + 1, turn.x + 0.5f) && near(double.y, turn.y + 2))
        assertTrue(down.vertical && near(down.x, turn.x) && near(down.y, double.y + 1))
        // Then the line turns back along the next row.
        assertTrue(!layout.tiles[6].vertical && near(layout.tiles[6].y, down.y + 2))
    }

    @Test
    fun manyDoublesInARunStayAcrossWithTheirNeighboursInTheMiddle() {
        // 1-1, 1-2, 2-2, 2-3, 3-3, 3-4, 4-4, 4-5, 5-5 on the right, through a turn.
        assertLaidOut(chain(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6), 0)
        // The same run on the left arm, which turns up.
        val left = chain(6, 5, 5, 4, 4, 3, 3, 2, 2, 1, 1, 0)
        assertLaidOut(left, left.size - 1)
    }

    @Test
    fun bothEndsAndAFirstDoubleAreLaidOutTheSameWay() {
        // The first tile of the hand is a double: it lies across, and both arms leave from its middle.
        val line = chain(2, 3, 3, 6, 6, 6, 1, 1, 0, 0, 5)
        val first = line.indexOf(Placed(6, 6))
        val layout = assertLaidOut(line, first)
        assertTrue(layout.tiles[first].vertical && near(layout.tiles[first].x, -0.5f))
        // Every way of splitting the same line between the two arms works too.
        for (leftCount in line.indices) assertLaidOut(line, leftCount)
        // The slots for the next double lie across the line as well.
        assertTrue(layout.rightDoubleSlot.double && layout.leftDoubleSlot.double)
    }

    @Test
    fun theLessonGoesAsItsCaptionsSay() {
        var s = dominoLesson
        s = Domino.play(s, t(4, 6), End.RIGHT)!!
        s = DominoAi.lessonStep(s)
        assertEquals(t(3, 6), s.last!!.tile)
        assertEquals(2 to 3, s.leftEnd to s.rightEnd)
        assertEquals(listOf(End.RIGHT), Domino.endsFor(s, t(3, 5)))
        s = Domino.play(s, t(3, 5), End.RIGHT)!!
        s = DominoAi.lessonStep(s)
        assertEquals(t(1, 2), s.last!!.tile)
        assertEquals(1 to 5, s.leftEnd to s.rightEnd)
        assertTrue(Domino.mustDraw(s))
        s = Domino.draw(s)!!
        assertEquals(listOf(End.RIGHT), Domino.endsFor(s, t(5, 6)))
        s = Domino.play(s, t(5, 6), End.RIGHT)!!
        assertNull(s.result)
        // The lesson's position is saved and read back like any game.
        val json = AppJson.encodeToJsonElement(DominoState.serializer(), dominoLesson)
        assertEquals(dominoLesson, AppJson.decodeFromJsonElement(DominoState.serializer(), json))
    }
}
