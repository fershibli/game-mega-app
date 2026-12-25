package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.AppJson
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.blocks.Blocks
import io.github.fershibli.megagames.games.blocks.BlocksPiece
import io.github.fershibli.megagames.games.blocks.BlocksState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlocksTest {
    private val single = BlocksPiece(0, 0, 0)
    private val lineOfFive = BlocksPiece(4, 0, 1)

    /** A board of [size] with the given cells filled. */
    private fun state(size: Int = 10, filled: Iterable<Int> = emptyList(), tray: List<BlocksPiece?>, d: Difficulty = Difficulty.MEDIUM) =
        BlocksState(size, d, List(size * size) { if (it in filled) 1 else 0 }, tray, seed = 1)

    @Test
    fun boardSizesAndPieceSetFollowTheLevel() {
        assertEquals(9, Blocks.newGame(Difficulty.EASY, 1).size)
        assertEquals(10, Blocks.newGame(Difficulty.MEDIUM, 1).size)
        assertEquals(10, Blocks.newGame(Difficulty.HARD, 1).size)
        assertEquals(12, Blocks.newGame(Difficulty.VERY_HARD, 1).size) // two more rows and columns
        assertEquals(144, Blocks.newGame(Difficulty.VERY_HARD, 1).board.size)
        // Every shape has 1 to 9 blocks, fits a 4 × 4 box, and the set is not just four-block pieces.
        val sizes = Blocks.SHAPES.indices.map { Blocks.cells(BlocksPiece(it, 0, 0)).size / 2 }
        assertTrue(sizes.all { it in 1..9 })
        assertEquals(setOf(1, 2, 3, 4, 5, 6, 9), sizes.toSet())
        assertTrue(Blocks.SHAPES.indices.all { maxOf(Blocks.width(BlocksPiece(it, 0, 0)), Blocks.height(BlocksPiece(it, 0, 0))) <= 5 })
        // No two shapes are the same piece in another turn (mirror images are distinct shapes).
        fun key(shape: Int, turn: Int) = Blocks.cells(BlocksPiece(shape, turn, 0)).toList()
        for (a in Blocks.SHAPES.indices) for (b in a + 1 until Blocks.SHAPES.size) {
            assertTrue("shapes $a and $b repeat", (0..3).none { key(a, 0) == key(b, it) })
        }
        // Easy deals smaller pieces than Hard on average, once every group is open.
        fun average(d: Difficulty) = (1L..200L).flatMap { dealAt(d, it, round = 60).tray.filterNotNull() }.map { Blocks.cells(it).size / 2 }.average()
        assertTrue(average(Difficulty.EASY) + 0.7 < average(Difficulty.HARD))
    }

    @Test
    fun turnsKeepTheShapeInsideItsBox() {
        for (shape in Blocks.SHAPES.indices) for (turn in 0..3) {
            val piece = BlocksPiece(shape, turn, 0)
            val a = Blocks.cells(piece)
            assertEquals(Blocks.cells(BlocksPiece(shape, 0, 0)).size, a.size)
            assertEquals(0, (a.indices step 2).minOf { a[it] })
            assertEquals(0, (1 until a.size step 2).minOf { a[it] })
        }
        // A line of five turned once stands up.
        assertEquals(1, Blocks.width(lineOfFive.copy(turns = 1)))
        assertEquals(5, Blocks.height(lineOfFive.copy(turns = 1)))
    }

    @Test
    fun everyPieceThatChangesInTheMirrorHasItsMirrorToo() {
        // A turn cannot flip a piece, so a piece whose mirror image is a different piece needs that
        // mirror as a shape of its own. Cells are compared as sorted (row, col) pairs.
        fun turns(shape: Int) = (0..3).map { t ->
            val a = Blocks.cells(BlocksPiece(shape, t, 0))
            (a.indices step 2).map { a[it] to a[it + 1] }.sortedWith(compareBy({ it.first }, { it.second }))
        }
        val all = Blocks.SHAPES.indices.associateWith { turns(it) }
        for (shape in Blocks.SHAPES.indices) {
            val a = Blocks.cells(BlocksPiece(shape, 0, 0))
            val w = Blocks.width(BlocksPiece(shape, 0, 0))
            val mirror = (a.indices step 2).map { a[it] to w - 1 - a[it + 1] }.sortedWith(compareBy({ it.first }, { it.second }))
            if (mirror in all.getValue(shape)) continue // the same piece in the mirror
            assertTrue("shape $shape has no mirror", all.any { (other, turns) -> other != shape && mirror in turns })
        }
        // The three mirrors added last: big Z, twisted plus and line with a bump.
        for ((shape, mirrored) in listOf(23 to 29, 24 to 30, 27 to 31)) {
            assertEquals(Blocks.cells(BlocksPiece(shape, 0, 0)).size, Blocks.cells(BlocksPiece(mirrored, 0, 0)).size)
        }
    }

    @Test
    fun placingNeedsFreeCellsInsideTheBoard() {
        val s = state(filled = listOf(5), tray = listOf(lineOfFive, single, single))
        assertNull(Blocks.place(s, 0, 0, 1)) // covers the filled cell 5
        assertNull(Blocks.place(s, 0, 0, 6)) // runs off the right edge
        val placed = Blocks.place(s, 0, 1, 0)!!
        assertEquals((10..14).toList(), placed.board.indices.filter { placed.board[it] != 0 && it != 5 })
        assertNull(placed.tray[0])
        assertEquals(5, placed.score)
    }

    @Test
    fun fullRowsAndColumnsClearTogether() {
        // Row 0 has 9 blocks (missing column 9); column 9 has 9 blocks (missing row 0).
        val filled = (0..8).toList() + (1..9).map { it * 10 + 9 }
        val s = state(filled = filled, tray = listOf(single, single, single))
        assertEquals(listOf(0, 10 + 9), Blocks.linesCompleted(s.board, 10, single, 0, 9))
        val after = Blocks.place(s, 0, 0, 9)!!
        assertTrue(after.board.all { it == 0 })
        assertEquals(2, after.lines)
        assertEquals(1 + Blocks.linePoints(2), after.score)
        assertEquals(30, Blocks.linePoints(2))
    }

    @Test
    fun aNewTrayComesWhenTheThreeAreUsed() {
        var s = state(tray = listOf(single, single, single))
        s = Blocks.place(s, 0, 0, 0)!!
        s = Blocks.place(s, 1, 0, 2)!!
        assertEquals(listOf(null, null, single), s.tray)
        s = Blocks.place(s, 2, 0, 4)!!
        assertEquals(3, s.tray.filterNotNull().size)
        assertTrue(s.dealt > 0)
    }

    @Test
    fun gameEndsWhenNoPieceFits() {
        // A checkerboard of free cells: no two free cells touch, so a line of five fits nowhere.
        val free = (0 until 100).filter { (it / 10 + it % 10) % 2 == 0 }.toSet()
        val s = state(filled = (0 until 100).filter { it !in free }, tray = listOf(single, lineOfFive, null))
        assertFalse(Blocks.isStuck(s))
        val after = Blocks.place(s, 0, 0, 0)!! // only the line of five is left
        assertTrue(after.over)
        assertNull(Blocks.place(after, 1, 0, 0))
    }

    @Test
    fun easyCanTurnPiecesAndCountsTurnsWhenCheckingTheEnd() {
        val free = setOf(0, 10, 20, 30, 40) // a vertical gap of five
        val easy = state(size = 9, filled = (0 until 81).filter { it !in setOf(0, 9, 18, 27, 36) }, tray = listOf(lineOfFive, null, null), d = Difficulty.EASY)
        assertFalse(Blocks.isStuck(easy)) // it can be turned upright
        val turned = Blocks.rotate(easy, 0)
        assertEquals(1, turned.tray[0]!!.turns)
        assertNotNull(Blocks.place(turned, 0, 0, 0))
        val medium = state(filled = (0 until 100).filter { it !in free }, tray = listOf(lineOfFive, null, null))
        assertTrue(Blocks.isStuck(medium))
        assertEquals(medium, Blocks.rotate(medium, 0)) // no turning on Medium and Hard
    }

    @Test
    fun tapPlacementAndHintFindAGoodSpot() {
        val s = state(filled = (1..9).toList(), tray = listOf(null, single, lineOfFive))
        // Tapping near a corner still places the line where it fits around that cell.
        val around = Blocks.placementAround(s, 2, 5, 9)!!
        assertEquals(5, around.row)
        assertEquals(5, around.col)
        // The hint completes the nearly full first row.
        val hint = Blocks.bestMove(s)!!
        assertEquals(1, hint.slot)
        assertEquals(0, hint.row)
        assertEquals(0, hint.col)
    }

    @Test
    fun dealingIsRepeatableAndSurvivesASave() {
        val a = Blocks.newGame(Difficulty.HARD, 42)
        assertEquals(a, Blocks.newGame(Difficulty.HARD, 42))
        val json = AppJson.encodeToString(BlocksState.serializer(), a)
        assertEquals(a, AppJson.decodeFromString(BlocksState.serializer(), json))
    }

    /** The tray dealt after round [round] on [d]: the single block of the last tray is placed in a corner. */
    private fun dealAt(d: Difficulty, seed: Long, round: Int?): BlocksState {
        val s = BlocksState(10, d, List(100) { 0 }, listOf(single, null, null), seed = seed, round = round)
        return Blocks.place(s, 0, 9, 9)!!
    }

    @Test
    fun eachLevelDealsItsOwnPieces() {
        fun shapes(d: Difficulty) = (1L..400L).flatMap { dealAt(d, it, round = 60).tray.filterNotNull() }.map { it.shape }.toSet()
        val awkward = setOf(17, 18, 19, 20, 21, 22, 23, 24, 27, 28, 29, 30, 31) // rectangle, big square, diagonals, pentominoes
        // Very hard deals every piece.
        assertEquals(Blocks.SHAPES.indices.toSet(), shapes(Difficulty.VERY_HARD))
        // Hard is the original set with a few friendly new pieces, and none of the awkward ones.
        val hard = shapes(Difficulty.HARD)
        assertTrue(hard.containsAll((0..11).toList()))
        assertTrue(hard.containsAll(listOf(12, 13, 14, 15, 16, 25, 26)))
        assertTrue(hard.none { it in awkward })
        // Medium and Easy deal nothing Hard does not.
        assertTrue(hard.containsAll(shapes(Difficulty.MEDIUM)))
        assertTrue(shapes(Difficulty.EASY).none { it in awkward })
    }

    @Test
    fun piecesComeInGroupsFromTheFriendliestToTheDiagonalCross() {
        // Every shape is in exactly one group, and the diagonal cross is in the last one.
        assertEquals(Blocks.SHAPES.indices.toList(), Blocks.GROUPS.flatten().sorted())
        assertTrue(28 in Blocks.GROUPS.last())
        // The first group is small, friendly pieces every level deals; the second adds bigger ones,
        // the later groups awkward ones (diagonals, stairs) and the last has the biggest pieces.
        assertTrue(Blocks.GROUPS.first().all { Blocks.cells(BlocksPiece(it, 0, 0)).size / 2 <= 4 })
        for (d in Difficulty.entries) assertTrue(d.name, Blocks.weights(d, 1).sum() > 0)
        fun blocks(group: List<Int>) = group.map { Blocks.cells(BlocksPiece(it, 0, 0)).size / 2 }.average()
        val averages = Blocks.GROUPS.map { blocks(it) }
        assertTrue("$averages", averages[1] > averages[0])
        assertTrue("$averages", averages.last() == averages.max())
        assertTrue(listOf(19, 20, 22, 28).all { it in Blocks.GROUPS[3] + Blocks.GROUPS[4] }) // diagonals and stairs come late
    }

    @Test
    fun groupsOpenAsTheRoundsGoBy() {
        assertEquals(listOf(1, 10, 20, 30, 50), Blocks.unlockRounds(Difficulty.HARD))
        assertEquals(listOf(1, 3, 6, 10, 15), Blocks.unlockRounds(Difficulty.VERY_HARD))
        assertEquals(1, Blocks.groupsOpen(Difficulty.MEDIUM, 1))
        assertEquals(1, Blocks.groupsOpen(Difficulty.MEDIUM, 9))
        assertEquals(2, Blocks.groupsOpen(Difficulty.MEDIUM, 10))
        assertEquals(4, Blocks.groupsOpen(Difficulty.MEDIUM, 49))
        assertEquals(5, Blocks.groupsOpen(Difficulty.MEDIUM, 50))
        assertEquals(5, Blocks.groupsOpen(Difficulty.VERY_HARD, 15))
        assertEquals(5, Blocks.groupsOpen(Difficulty.HARD, null)) // a save from before rounds
        // A new game starts at round 1 and deals only the first group.
        for (d in Difficulty.entries) for (seed in 1L..100L) {
            val s = Blocks.newGame(d, seed)
            assertEquals(1, s.round)
            assertTrue(s.tray.filterNotNull().all { it.shape in Blocks.GROUPS[0] })
        }
        // Each new tray is the next round, and deals only the groups open at it.
        val next = dealAt(Difficulty.VERY_HARD, 3, round = 4)
        assertEquals(5, next.round)
        for (d in Difficulty.entries) for (round in listOf(1, 9, 19, 29, 49)) {
            val open = Blocks.GROUPS.take(Blocks.groupsOpen(d, round + 1)).flatten()
            val dealt = (1L..150L).flatMap { dealAt(d, it, round).tray.filterNotNull() }.map { it.shape }
            assertTrue("$d after round $round", dealt.all { it in open })
        }
        // The diagonal cross only comes in the last group: round 50, or 15 on Very hard.
        fun dealsCross(round: Int) = (1L..300L).any { seed -> dealAt(Difficulty.VERY_HARD, seed, round).tray.any { it?.shape == 28 } }
        assertFalse(dealsCross(13))
        assertTrue(dealsCross(14))
    }

    @Test
    fun veryHardDealsAnEasyPieceInEveryTrayOnceTheHardPiecesCome() {
        // The easy pieces are the twelve the game had before the new ones.
        assertEquals((0..11).toList(), Blocks.SHAPES.indices.filter { Blocks.isEasy(it) })
        // From the 10th tray, when stairs, diagonals and the rest of the hard groups open, every
        // Very hard tray has at least one of them. Before it, no such rule.
        for (round in listOf(9, 10, 14, 15, 30, 80)) for (seed in 1L..200L) {
            val tray = dealAt(Difficulty.VERY_HARD, seed, round).tray.filterNotNull()
            assertTrue("round ${round + 1}, seed $seed: ${tray.map { it.shape }}", tray.any { Blocks.isEasy(it.shape) })
        }
        // Old saves (no rounds) have every group open, and get the same rule.
        for (seed in 1L..200L) assertTrue(dealAt(Difficulty.VERY_HARD, seed, null).tray.filterNotNull().any { Blocks.isEasy(it.shape) })
        // A whole game played by the hint keeps to it, tricky trays included.
        var s = Blocks.newGame(Difficulty.VERY_HARD, 21)
        var moves = 0
        while (!s.over && moves < 400) {
            val move = Blocks.bestMove(s) ?: break
            s = Blocks.place(s, move.slot, move.row, move.col)!!
            moves++
            if (s.tray.count { it != null } == 3 && s.round!! >= 10) assertTrue("round ${s.round}", s.tray.any { Blocks.isEasy(it!!.shape) })
        }
        // The other levels are dealt as before: Hard's opening trays still need no easy piece.
        assertTrue((1L..200L).any { seed -> dealAt(Difficulty.HARD, seed, 30).tray.none { Blocks.isEasy(it!!.shape) } })
    }

    @Test
    fun theDiagonalCrossNeverComesWithAnotherHardPiece() {
        var crosses = 0
        for (round in listOf(14, 15, 20, 40, 99)) for (seed in 1L..400L) {
            val tray = dealAt(Difficulty.VERY_HARD, seed, round).tray.filterNotNull()
            if (tray.none { it.shape == Blocks.CROSS }) continue
            crosses++
            assertEquals("round ${round + 1}, seed $seed", 1, tray.count { Blocks.isHard(it.shape) })
            assertTrue(tray.any { Blocks.isEasy(it.shape) })
        }
        assertTrue("the cross came $crosses times", crosses > 50)
        // Without the cross, hard pieces still come together.
        assertTrue((1L..400L).any { seed -> dealAt(Difficulty.VERY_HARD, seed, 20).tray.count { Blocks.isHard(it!!.shape) } >= 2 })
    }

    @Test
    fun thePlusIsRareOnVeryHardAndNeverComesWithTheCrossOrAnotherPlus() {
        // On Very hard the plus is among the rarest pieces; on Medium and Hard it is the rarest of all.
        val weights = Blocks.weights(Difficulty.VERY_HARD, Blocks.GROUPS.size)
        assertEquals(weights.min(), weights[Blocks.PLUS])
        for (d in listOf(Difficulty.MEDIUM, Difficulty.HARD)) {
            val w = Blocks.weights(d, Blocks.GROUPS.size)
            val others = w.indices.filter { it != Blocks.PLUS && w[it] > 0 }.map { w[it] }
            assertTrue("$d", w[Blocks.PLUS] in 1 until others.min())
            assertTrue("$d plus share", w[Blocks.PLUS] * 50 < w.sum()) // under 2 %
        }
        var pluses = 0
        var withCross = 0
        for (d in Difficulty.entries) for (round in listOf(9, 14, 19, 29, 49, 99, null)) for (seed in 1L..300L) {
            val tray = dealAt(d, seed, round).tray.filterNotNull().map { it.shape }
            if (Blocks.PLUS in tray) pluses++
            assertTrue("$d, round $round, seed $seed: $tray", tray.count { it == Blocks.PLUS } <= 1)
            if (Blocks.CROSS in tray) { withCross++; assertFalse("$d, round $round, seed $seed: $tray", Blocks.PLUS in tray) }
        }
        assertTrue("pluses $pluses", pluses > 100)
        assertTrue("crosses $withCross", withCross > 20)
        // A whole Very hard game played by the hint keeps to it.
        var s = Blocks.newGame(Difficulty.VERY_HARD, 8)
        var moves = 0
        while (!s.over && moves < 400) {
            val move = Blocks.bestMove(s) ?: break
            s = Blocks.place(s, move.slot, move.row, move.col)!!
            moves++
            val tray = s.tray.filterNotNull().map { it.shape }
            if (tray.size == 3) {
                assertTrue(tray.count { it == Blocks.PLUS } <= 1)
                assertFalse(Blocks.PLUS in tray && Blocks.CROSS in tray)
            }
        }
    }

    @Test
    fun theFirstRoundsAreGentlerThanTheLaterOnes() {
        // Played by the hint, a game gets through more trays than the opening one on every level,
        // and the pieces it is dealt grow as it goes.
        for (d in Difficulty.entries) {
            var s = Blocks.newGame(d, 11)
            val sizes = mutableMapOf<Int, MutableList<Int>>()
            var moves = 0
            while (!s.over && moves < 600) {
                val move = Blocks.bestMove(s) ?: break
                s = Blocks.place(s, move.slot, move.row, move.col)!!
                moves++
                if (s.tray.count { it != null } == 3) {
                    sizes.getOrPut(Blocks.groupsOpen(d, s.round)) { mutableListOf() } += s.tray.filterNotNull().map { Blocks.cells(it).size / 2 }
                }
            }
            assertTrue("$d reached round ${s.round}", s.round!! >= 10)
            val first = sizes.getValue(1).average()
            val later = sizes.filterKeys { it > 1 }.values.flatten().average()
            assertTrue("$d: $first then $later", later > first)
        }
    }

    /** Places a single block in the bottom right corner, so a new tray is dealt on [board]. */
    private fun dealOn(d: Difficulty, seed: Long, filled: Iterable<Int>): BlocksState {
        val s = BlocksState(10, d, List(100) { if (it in filled) 1 else 0 }, listOf(single, null, null), seed = seed)
        return Blocks.place(s, 0, 9, 9)!!
    }

    @Test
    fun veryHardOftenDealsTraysThatCannotClearAtOnce() {
        // Row 0 is full but for its last cell: a single block, a line or a corner would clear it.
        val nearlyFull = (0..8).toList()
        fun clearsAtOnce(s: BlocksState) = s.tray.filterNotNull().any { piece ->
            (0 until 10).any { r -> (0 until 10).any { c -> Blocks.fits(s.board, 10, piece, r, c) && Blocks.linesCompleted(s.board, 10, piece, r, c).isNotEmpty() } }
        }
        fun share(d: Difficulty) = (1L..300L).count { clearsAtOnce(dealOn(d, it, nearlyFull)) } / 300.0
        val hard = share(Difficulty.HARD)
        val veryHard = share(Difficulty.VERY_HARD)
        assertTrue("hard $hard, very hard $veryHard", veryHard < hard - 0.2)
        // But not every tray: about half are dealt at random and can still help.
        assertTrue("very hard $veryHard", veryHard > 0.05)
    }

    @Test
    fun trickyTraysAreAlwaysFair() {
        val lineOfThree = BlocksPiece(2, 0, 0)
        // A checkerboard of free cells: single blocks fit, a line of three never does, and a few
        // singles cannot complete a line (each row and column keeps five free cells).
        val unfair = listOf<BlocksPiece?>(lineOfThree, single, single)
        val fair = listOf<BlocksPiece?>(single, single, single)
        val board = List(100) { if ((it / 10 + it % 10) % 2 == 0) 0 else 1 }
        // Filling a corner can clear lines and make room: the check plays the clears too.
        val corner = List(100) { if (it / 10 < 3 && it % 10 < 3) 0 else 1 }
        assertTrue(Blocks.placeableInSomeOrder(corner, 10, listOf(BlocksPiece(18, 0, 0), lineOfThree, lineOfThree)))
        assertFalse(Blocks.placeableInSomeOrder(board, 10, unfair.filterNotNull()))
        assertTrue(Blocks.placeableInSomeOrder(board, 10, fair.filterNotNull()))
        assertEquals(fair, Blocks.tricky(board, 10, listOf(unfair, fair)))
        assertNull(Blocks.tricky(board, 10, listOf(unfair)))
        // Of two fair trays, the one that cannot clear a line at once is chosen.
        val open = (0..8).toList()
        val clearing = listOf<BlocksPiece?>(single, lineOfThree, lineOfThree)
        val blocking = listOf<BlocksPiece?>(BlocksPiece(19, 0, 0), BlocksPiece(19, 0, 0), BlocksPiece(19, 0, 0))
        val b2 = List(100) { if (it in open) 1 else 0 }
        assertEquals(blocking, Blocks.tricky(b2, 10, listOf(clearing, blocking)))
    }

    @Test
    fun veryHardGamesEndAndDealQuickly() {
        var slowest = 0L
        var trays = 0
        for (seed in 1L..12L) {
            var s = Blocks.newGame(Difficulty.VERY_HARD, seed)
            var moves = 0
            while (!s.over && moves < 400) {
                val move = Blocks.bestMove(s) ?: break
                val start = System.nanoTime()
                s = Blocks.place(s, move.slot, move.row, move.col)!!
                slowest = maxOf(slowest, System.nanoTime() - start)
                moves++
            }
            trays += s.dealt
            assertEquals(12, s.size)
            assertTrue("seed $seed never ended", s.over)
            assertTrue("seed $seed ended after $moves moves", moves >= 6)
        }
        // Every placement, a deal with its fairness check included, stays well under a frame budget on the JVM.
        assertTrue("slowest placement ${slowest / 1_000_000} ms", slowest < 150_000_000L)
        assertTrue(trays > 12)
    }

    @Test
    fun diagonalPiecesNeedOnlyTheirOwnCells() {
        val diagonal = BlocksPiece(19, 0, 0) // blocks at (0,0) and (1,1)
        // The two other corners of the 2 × 2 box are filled, and it still fits.
        val s = state(filled = listOf(1, 10), tray = listOf(diagonal, null, null))
        val placed = Blocks.place(s, 0, 0, 0)!!
        assertEquals(listOf(0, 1, 10, 11), placed.board.indices.filter { placed.board[it] != 0 })
        assertNull(Blocks.place(state(filled = listOf(11), tray = listOf(diagonal, null, null)), 0, 0, 0))
    }

    @Test
    fun combosRewardClearingAgainWithinATray() {
        // Rows 0 to 3 are full except for column 0, so every single block clears one row.
        val filled = (0..3).flatMap { r -> (1..9).map { r * 10 + it } }
        var s = state(filled = filled, tray = listOf(single, single, single))
        s = Blocks.place(s, 0, 0, 0)!!
        assertEquals(1, s.combo)
        assertEquals(1 + 10, s.score)
        s = Blocks.place(s, 1, 1, 0)!!
        assertEquals(2, s.combo)
        assertEquals(11 + 1 + 10 + 10, s.score) // second clear of the combo: +10 per line
        // Two placements without a clear keep the combo, the third ends it.
        s = s.copy(tray = listOf(single, single, single))
        s = Blocks.place(s, 0, 9, 9)!!
        s = Blocks.place(s, 1, 9, 8)!!
        assertEquals(2, s.combo)
        val before = s.score
        val kept = Blocks.place(s, 2, 2, 0)!! // third piece clears: the combo goes on
        assertEquals(3, kept.combo)
        assertEquals(before + 1 + 10 + 20, kept.score)
        val ended = Blocks.place(s, 2, 9, 7)!! // third piece without a clear ends it
        assertEquals(0, ended.combo)
        assertEquals(20, Blocks.comboPoints(3, 1))
        assertEquals(0, Blocks.comboPoints(1, 3))
    }

    @Test
    fun oldSavesWithoutCombosKeepTheGameAndContinue() {
        // A save from before combos (v0): no "combo" and no "sinceClear", and only the first 12 shapes.
        // Row 0 is full except for its last cell; the tray holds a single block and a line of five.
        val board = List(100) { if (it < 9) 3 else 0 }.joinToString(",")
        val old = """{"size":10,"difficulty":"HARD","board":[$board],""" +
            """"tray":[{"shape":0,"turns":0,"color":2},null,{"shape":4,"turns":1,"color":5}],""" +
            """"score":57,"lines":4,"seed":9,"dealt":6,"over":false,"recordToBeat":120}"""
        val st = AppJson.decodeFromString(BlocksState.serializer(), old)
        // Everything the player had is kept, and the new fields start empty.
        assertEquals(Difficulty.HARD, st.difficulty)
        assertEquals(57, st.score)
        assertEquals(4, st.lines)
        assertEquals(120, st.recordToBeat)
        assertEquals(6, st.dealt)
        assertEquals(9, st.board.count { it == 3 })
        assertEquals(listOf(BlocksPiece(0, 0, 2), null, BlocksPiece(4, 1, 5)), st.tray)
        assertEquals(0, st.combo)
        assertEquals(0, st.sinceClear)
        assertNull(st.round) // no rounds: it keeps every piece of its level
        assertFalse(st.over)
        // The game goes on: the single block clears row 0 (no combo bonus on the first clear).
        val cleared = Blocks.place(st, 0, 0, 9)!!
        assertEquals(57 + 1 + 10, cleared.score)
        assertEquals(1, cleared.combo)
        assertTrue(cleared.board.all { it == 0 })
        // Using the last piece deals a new tray from the full piece set.
        val next = Blocks.place(cleared, 2, 0, 0)!!
        assertEquals(3, next.tray.filterNotNull().size)
        assertTrue(next.tray.filterNotNull().all { it.shape in Blocks.SHAPES.indices })
        assertTrue(next.dealt > st.dealt)
        assertNull(next.round)
        // Saved again, it reads back the same.
        assertEquals(next, AppJson.decodeFromString(BlocksState.serializer(), AppJson.encodeToString(BlocksState.serializer(), next)))
    }

    /** Every tray dealt in a Very hard game played by the hint, in order, as shapes. */
    private fun veryHardTrays(seed: Long, moves: Int = 600): List<List<Int>> {
        var s = Blocks.newGame(Difficulty.VERY_HARD, seed)
        val trays = mutableListOf(s.tray.filterNotNull().map { it.shape })
        var n = 0
        while (!s.over && n < moves) {
            val move = Blocks.bestMove(s) ?: break
            s = Blocks.place(s, move.slot, move.row, move.col)!!
            n++
            if (s.tray.count { it != null } == 3) trays += s.tray.filterNotNull().map { it.shape }
        }
        return trays
    }

    @Test
    fun veryHardNeverDealsThePlusOrTheCrossInTraysCloseTogether() {
        fun rare(tray: List<Int>) = Blocks.PLUS in tray || Blocks.CROSS in tray
        var rares = 0
        for (seed in 1L..60L) {
            val trays = veryHardTrays(seed)
            for (i in trays.indices) if (rare(trays[i])) {
                rares++
                assertEquals("seed $seed, tray ${i + 1}: ${trays[i]}", 1, trays[i].count { it == Blocks.PLUS || it == Blocks.CROSS })
                for (k in 1..Blocks.RARE_GAP) {
                    val next = trays.getOrNull(i + k) ?: break
                    assertFalse("seed $seed, tray ${i + 1 + k} after a rare piece: $next", rare(next))
                }
            }
        }
        assertTrue("rare trays $rares", rares > 10)
        // The diagonal cross is as rare as the plus on Very hard, and both are the rarest pieces.
        val weights = Blocks.weights(Difficulty.VERY_HARD, Blocks.GROUPS.size)
        assertEquals(weights[Blocks.PLUS], weights[Blocks.CROSS])
        assertEquals(weights.min(), weights[Blocks.CROSS])
        // A restored game keeps the count, and a save from before it can have either at once.
        val s = Blocks.newGame(Difficulty.VERY_HARD, 5).copy(traysSinceRare = 1)
        assertEquals(s, AppJson.decodeFromString(BlocksState.serializer(), AppJson.encodeToString(BlocksState.serializer(), s)))
        val old = AppJson.encodeToString(BlocksState.serializer(), s).replace(",\"traysSinceRare\":1", "")
        assertEquals(Blocks.RARE_GAP, AppJson.decodeFromString(BlocksState.serializer(), old).traysSinceRare)
    }

    @Test
    fun veryHardDealsAFirstGroupPieceAtLeastEveryOtherTray() {
        // The first group: single block, two, lines of three and four, small corner, small square.
        assertEquals(listOf(0, 1, 2, 3, 5, 6), Blocks.SHAPES.indices.filter { Blocks.isFirstGroup(it) })
        var trays = 0
        var small = 0
        for (seed in 1L..60L) {
            val dealt = veryHardTrays(seed)
            // From the 10th tray, no two trays in a row go without one.
            for (i in 10 until dealt.size) {
                assertTrue("seed $seed, trays $i and ${i + 1}: ${dealt[i - 1]} ${dealt[i]}", (dealt[i - 1] + dealt[i]).any { Blocks.isFirstGroup(it) })
            }
            for (tray in dealt.drop(10)) { trays++; if (tray.any { Blocks.isFirstGroup(it) }) small++ }
        }
        // So they keep coming all game long: more than half of the later trays have one.
        assertTrue("$small of $trays", small * 2 > trays)
        // The other levels are dealt as before: a Hard tray can still have none.
        assertTrue((1L..200L).any { seed -> dealAt(Difficulty.HARD, seed, 30).tray.none { Blocks.isFirstGroup(it!!.shape) } })
    }

    @Test
    fun aCrowdedVeryHardBoardGetsASmallPieceThatFits() {
        val size = 12
        // Full but for one lonely cell in each row and column, and one more next to the top row's,
        // where the single block played last goes without clearing anything.
        val lonely = (0 until size).map { r -> r * size + (5 * r) % size }
        val board = List(size * size) { if (it in lonely || it == 1) 0 else 1 }
        assertTrue(Blocks.isTight(board, size, Blocks.weights(Difficulty.VERY_HARD, Blocks.GROUPS.size)))
        assertFalse(Blocks.isTight(List(size * size) { 0 }, size, Blocks.weights(Difficulty.VERY_HARD, Blocks.GROUPS.size)))
        val last = BlocksPiece(0, 0, 0)
        for (round in listOf(4, 12, 20, null)) for (seed in 1L..150L) {
            // The last piece of a tray fills the extra cell, and the new tray is dealt on the crowded board.
            val before = BlocksState(size, Difficulty.VERY_HARD, board, listOf(last, null, null), seed = seed, round = round)
            val s = Blocks.place(before, 0, 0, 1)!!
            val tray = s.tray.filterNotNull()
            assertFalse("round $round, seed $seed", s.over)
            assertEquals(board.count { it == 0 } - 1, s.board.count { it == 0 })
            // Only a single block fits now, and it clears a line wherever it goes: the rescue deals one.
            assertTrue("round $round, seed $seed: $tray", tray.any { p ->
                Blocks.isFirstGroup(p.shape) && (0 until size).any { r -> (0 until size).any { c -> Blocks.fits(s.board, size, p, r, c) && Blocks.linesCompleted(s.board, size, p, r, c).isNotEmpty() } }
            })
            assertTrue(tray.none { it.shape == Blocks.PLUS || it.shape == Blocks.CROSS })
        }
    }

    @Test
    fun veryHardNeverDealsATrayWhereNothingFitsWhileSomethingCould() {
        for (seed in 1L..60L) {
            var s = Blocks.newGame(Difficulty.VERY_HARD, seed)
            var n = 0
            while (!s.over && n < 600) {
                val move = Blocks.bestMove(s) ?: break
                s = Blocks.place(s, move.slot, move.row, move.col)!!
                n++
            }
            // A game ends after some piece of its last tray was played, never on a tray dealt with no way to play it.
            if (s.over) assertTrue("seed $seed ended on a fresh tray", s.tray.any { it == null })
        }
    }
}
