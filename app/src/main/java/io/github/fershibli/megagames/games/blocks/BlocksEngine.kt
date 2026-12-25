package io.github.fershibli.megagames.games.blocks

import io.github.fershibli.megagames.core.Difficulty
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** A piece offered below the board: one of [Blocks.SHAPES], turned [turns] quarter turns, in a color. */
@Serializable
data class BlocksPiece(val shape: Int, val turns: Int, val color: Int)

/**
 * Block placement puzzle. Nothing falls and there is no clock: the player places three offered
 * pieces anywhere they fit, every full row and column is cleared, and three new pieces come when
 * the three are used. The game ends when none of the pieces left fits.
 */
@Serializable
data class BlocksState(
    val size: Int,
    val difficulty: Difficulty,
    /** Row by row, 0 = empty, otherwise the color of the block + 1. */
    val board: List<Int>,
    /** The three offered pieces; null once placed. */
    val tray: List<BlocksPiece?>,
    val score: Int = 0,
    val lines: Int = 0,
    /** Pieces are dealt from [seed] and the number of trays already [dealt], so a restored game continues identically. */
    val seed: Long,
    val dealt: Int = 0,
    /** Clearing placements in the current combo; it ends after [Blocks.COMBO_GRACE] placements without a clear. */
    val combo: Int = 0,
    /** Placements since the last one that cleared a line. */
    val sinceClear: Int = 0,
    /**
     * Trays dealt so far, counting the one in play: the piece groups open as it grows (see
     * [Blocks.unlockRounds]). Null for a game saved before rounds existed, which keeps every
     * piece of its level, as it had.
     */
    val round: Int? = null,
    /**
     * Very hard: trays dealt since the last one with a plus or a diagonal cross. Neither comes
     * again until [Blocks.RARE_GAP] trays went by without them. A game saved before this rule
     * starts as if the last one came long ago.
     */
    val traysSinceRare: Int = Blocks.RARE_GAP,
    val over: Boolean = false,
    /** Best score of this level when the game started (a higher score at the end is a new record). */
    val recordToBeat: Int = 0,
) {
    val canRotate get() = difficulty == Difficulty.EASY
}

/** Where a piece goes: the cell of the board under the top-left corner of its box. */
data class Placement(val slot: Int, val row: Int, val col: Int)

object Blocks {
    /**
     * The piece set: small squares, lines, corners, tetrominoes, pentominoes, big rectangles and
     * diagonal pieces whose blocks only touch at a corner, from 1 to 9 blocks. Rows are separated
     * by '|'. Pieces are dealt in any of their four turns; mirror images are separate shapes
     * because a turn cannot flip a piece. New shapes go at the end so saved games stay valid.
     */
    val SHAPES: List<String> = listOf(
        "X", // 0 single block
        "XX", // 1 two
        "XXX", // 2 line of three
        "XXXX", // 3 line of four
        "XXXXX", // 4 line of five
        "X.|XX", // 5 small corner
        "XX|XX", // 6 small square
        "X..|X..|XXX", // 7 big corner
        "X.|X.|XX", // 8 long corner
        ".X.|XXX|.X.", // 9 plus
        "X.X|XXX", // 10 cup
        "XX|XX|X.", // 11 square with a tail
        "XXX|.X.", // 12 T
        "XX.|.XX", // 13 Z
        ".XX|XX.", // 14 S
        ".X|.X|XX", // 15 long corner, mirrored
        "XX|XX|.X", // 16 square with a tail, mirrored
        "XXX|XXX", // 17 rectangle of six
        "XXX|XXX|XXX", // 18 big square of nine
        "X.|.X", // 19 short diagonal
        "X..|.X.|..X", // 20 long diagonal
        "XXX|.X.|.X.", // 21 big T
        "X..|XX.|.XX", // 22 stairs
        "XX.|.X.|.XX", // 23 big Z
        ".XX|XX.|.X.", // 24 twisted plus
        "X...|XXXX", // 25 long hook
        "...X|XXXX", // 26 long hook, mirrored
        ".X..|XXXX", // 27 line with a bump
        "X.X|.X.|X.X", // 28 diagonal cross
        ".XX|.X.|XX.", // 29 big Z, mirrored
        "XX.|.XX|.X.", // 30 twisted plus, mirrored
        "..X.|XXXX", // 31 line with a bump, mirrored
    )

    /**
     * How often each shape is dealt on each level. Easy keeps to small, friendly pieces; Medium and
     * Hard add the four-block shapes and the long hooks to the original set; Very hard deals every
     * piece, with the awkward ones (stairs, diagonals, the rectangle and the big square) often.
     * The plus is the rarest piece wherever it is dealt (Medium and Hard: half as often as the next
     * rarest), and on Very hard the diagonal cross is as rare as the plus.
     */
    private val WEIGHTS = mapOf(
        //                              0  1  2  3  4  5  6  7  8  9 10 11 12 13 14 15 16 17 18 19 20 21 22 23 24 25 26 27 28 29 30 31
        Difficulty.EASY to intArrayOf(6, 6, 5, 2, 0, 6, 5, 0, 2, 0, 0, 0, 2, 1, 1, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
        Difficulty.MEDIUM to intArrayOf(6, 8, 8, 6, 4, 8, 8, 4, 6, 1, 2, 4, 4, 2, 2, 4, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
        Difficulty.HARD to intArrayOf(2, 4, 6, 6, 6, 6, 6, 6, 6, 1, 4, 6, 4, 4, 4, 4, 4, 0, 0, 0, 0, 0, 0, 0, 0, 2, 2, 0, 0, 0, 0, 0),
        Difficulty.VERY_HARD to intArrayOf(1, 1, 1, 2, 3, 1, 2, 3, 2, 1, 2, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 3, 2, 2, 2, 2, 2, 1, 2, 2, 2),
    )

    /**
     * On Very hard, the plus and the diagonal cross never come in trays close together: after a
     * tray with one of them, this many trays go by without either.
     */
    const val RARE_GAP = 3

    /** On Very hard, the share of trays chosen to get in the way (the others are dealt at random). */
    const val TRICKY_SHARE = 0.5f

    /** Candidate trays drawn for a tricky deal; the most troublesome fair one is dealt. */
    private const val TRICKY_CANDIDATES = 6

    /** Board positions the fairness check may try per candidate, so a deal stays quick on a simple phone. */
    private const val FAIRNESS_BUDGET = 4_000

    /** Each step of a combo adds this much per line cleared. */
    const val COMBO_BONUS = 10

    /**
     * A combo survives this many placements without a clear (one tray), so the player can set up
     * the next clear instead of having to clear with every single piece.
     */
    const val COMBO_GRACE = 3

    const val COLORS = 6

    /**
     * The pieces in groups, from the friendliest to the most awkward. A game starts with group 0
     * and opens the next group at each round of [unlockRounds], so the game gets harder as it
     * goes. A level still deals only the pieces of its own [WEIGHTS].
     */
    val GROUPS: List<List<Int>> = listOf(
        listOf(0, 1, 2, 3, 5, 6), // single, two, lines of three and four, small corner, small square
        listOf(4, 7, 8, 12, 13, 14, 15), // line of five, corners, T, Z, S
        listOf(9, 10, 11, 16, 25, 26, 27, 31), // plus, cup, square with a tail, long hooks, lines with a bump
        listOf(17, 19, 21, 22, 23, 24, 29, 30), // rectangle, short diagonal, big T, stairs, big Z, twisted plus
        listOf(18, 20, 28), // big square, long diagonal, diagonal cross
    )

    /**
     * The round (tray number) at which each group of [GROUPS] starts being dealt. Very hard opens
     * them much sooner: its games are short, at the 10th, 20th, 30th and 50th trays most of them
     * would end before the last group (with the diagonal cross) ever came, and its first rounds
     * would be as easy as Easy's.
     */
    fun unlockRounds(d: Difficulty): List<Int> = if (d == Difficulty.VERY_HARD) listOf(1, 3, 6, 10, 15) else listOf(1, 10, 20, 30, 50)

    /** Group of each shape in [GROUPS]. */
    private val GROUP_OF: IntArray = IntArray(SHAPES.size).also { g -> GROUPS.forEachIndexed { i, shapes -> shapes.forEach { g[it] = i } } }

    /** Groups open on [d] at [round]: 1 at the first tray, all of them for a save from before rounds. */
    fun groupsOpen(d: Difficulty, round: Int?): Int = if (round == null) GROUPS.size else unlockRounds(d).count { round >= it }

    /** Very hard has a bigger board, two more rows and columns, for its bigger and more awkward pieces. */
    fun sizeFor(d: Difficulty) = when (d) {
        Difficulty.EASY -> 9
        Difficulty.VERY_HARD -> 12
        else -> 10
    }

    /** Cells of every shape in every turn, as (row, col) pairs, with the box starting at (0, 0). */
    private val CELLS: List<List<IntArray>> = SHAPES.map { shape ->
        val rows = shape.split('|')
        var cells = buildList { rows.forEachIndexed { r, line -> line.forEachIndexed { c, ch -> if (ch == 'X') add(r to c) } } }
        List(4) {
            val turn = cells
            // Next quarter turn clockwise: (r, c) -> (c, -r), moved back to the top-left corner.
            val turned = cells.map { (r, c) -> c to -r }
            val minR = turned.minOf { it.first }
            val minC = turned.minOf { it.second }
            cells = turned.map { (r, c) -> (r - minR) to (c - minC) }
            turn.flatMap { listOf(it.first, it.second) }.toIntArray()
        }
    }

    /** Cells of [piece] as (row, col) pairs packed in one array: r0, c0, r1, c1... */
    fun cells(piece: BlocksPiece): IntArray = CELLS[piece.shape][piece.turns and 3]

    fun width(piece: BlocksPiece): Int = cells(piece).let { a -> (1 until a.size step 2).maxOf { a[it] } + 1 }
    fun height(piece: BlocksPiece): Int = cells(piece).let { a -> (a.indices step 2).maxOf { a[it] } + 1 }

    fun newGame(d: Difficulty, seed: Long, recordToBeat: Int = 0): BlocksState {
        val size = sizeFor(d)
        val empty = List(size * size) { 0 }
        val deal = deal(d, seed, 0, empty, size, round = 1, traysSinceRare = RARE_GAP)
        return BlocksState(
            size, d, empty, deal.tray, seed = seed, dealt = deal.dealt, round = 1,
            traysSinceRare = deal.traysSinceRare, recordToBeat = recordToBeat,
        )
    }

    /** A new tray, the trays dealt so far and, on Very hard, the trays since the last plus or cross. */
    private class Deal(val tray: List<BlocksPiece?>, val dealt: Int, val traysSinceRare: Int)

    /**
     * Deals three pieces. Easy and Medium make sure at least one of them fits the board (when
     * some piece can), so the game does not end on bad luck alone. Hard deals at random. Very hard
     * deals at random too, except that about half of the trays are [tricky], and a crowded board
     * gets a piece that fits (see [rescue]). Only the groups open at [round] are dealt.
     */
    private fun deal(d: Difficulty, seed: Long, dealt: Int, board: List<Int>, size: Int, round: Int?, traysSinceRare: Int): Deal {
        val groups = groupsOpen(d, round)
        var n = dealt
        var tray: List<BlocksPiece?> = emptyList()
        repeat(if (d == Difficulty.HARD || d == Difficulty.VERY_HARD) 1 else 30) {
            val random = Random(seed * 1_000_003L + n * 7_919L)
            n++
            if (d == Difficulty.VERY_HARD) {
                val tight = isTight(board, size, weights(d, groups))
                val rareOk = traysSinceRare >= RARE_GAP && !tight
                tray = deal(random, board, size, groups, rareOk, firstGroup = n % 2 == 0, tight)
                val rare = tray.any { it!!.shape == PLUS || it.shape == CROSS }
                return Deal(tray, n, if (rare) 0 else traysSinceRare + 1)
            }
            tray = randomTray(d, random, groups)
            if (tray.any { fitsAnywhere(board, size, it!!, d == Difficulty.EASY) }) return Deal(tray, n, traysSinceRare)
        }
        return Deal(tray, n, traysSinceRare)
    }

    /** How often each shape is dealt on [d] with [groups] groups open. */
    fun weights(d: Difficulty, groups: Int): IntArray =
        WEIGHTS.getValue(d).let { all -> IntArray(all.size) { if (GROUP_OF[it] < groups) all[it] else 0 } }

    /** The pieces the game had before the new ones came: [SHAPES] 0 to 11, the easy ones. */
    private const val ORIGINAL_SHAPES = 12

    /** The first group of [GROUPS] that counts as hard. */
    private const val HARD_GROUP = 3

    /** The diagonal cross, the last piece to come. */
    const val CROSS = 28

    /** The plus: dealt seldom on Very hard, never twice in a tray and never with the diagonal cross. */
    const val PLUS = 9

    /** True for one of the original pieces, and for one of the hard groups (stairs, diagonals, big square...). */
    fun isEasy(shape: Int) = shape < ORIGINAL_SHAPES
    fun isHard(shape: Int) = GROUP_OF[shape] >= HARD_GROUP

    /** True for a piece of the first group: the single block, the two, the short lines, the small corner and the small square. */
    fun isFirstGroup(shape: Int) = GROUP_OF[shape] == 0

    /**
     * Three pieces at random. On Very hard, no plus or cross unless [rareOk], and a piece of the
     * first group when [firstGroup] (see [balance]).
     */
    private fun randomTray(d: Difficulty, random: Random, groups: Int, rareOk: Boolean = true, firstGroup: Boolean = false): List<BlocksPiece?> {
        val weights = weights(d, groups).let { w -> if (rareOk) w else without(w) { it == PLUS || it == CROSS } }
        val tray = MutableList(3) { BlocksPiece(draw(weights, random), random.nextInt(4), random.nextInt(COLORS)) }
        // Never two pluses in one tray, on any level: a second one is dealt again.
        val noPlus = without(weights) { it == PLUS }
        var plus = false
        for (i in tray.indices) if (tray[i].shape == PLUS) {
            if (plus) tray[i] = tray[i].copy(shape = draw(noPlus, random)) else plus = true
        }
        if (d == Difficulty.VERY_HARD && groups > HARD_GROUP) balance(tray, random, weights, firstGroup)
        return tray
    }

    /**
     * Very hard, once the hard pieces have come: the diagonal cross never comes with another hard
     * piece nor with the plus, and every tray has at least one of the original pieces, so a tray
     * of hard pieces always leaves the player something to work with. Every other tray
     * ([firstGroup]) that piece is one of the first group, small enough to save a crowded board,
     * so those pieces keep coming for the whole game.
     */
    private fun balance(tray: MutableList<BlocksPiece>, random: Random, allowed: IntArray, firstGroup: Boolean) {
        val all = weights(Difficulty.VERY_HARD, GROUPS.size)
        val cross = tray.indexOfFirst { it.shape == CROSS }
        if (cross >= 0) {
            val calm = without(all) { isHard(it) || it == PLUS }
            for (i in tray.indices) {
                if (i != cross && (isHard(tray[i].shape) || tray[i].shape == PLUS)) tray[i] = tray[i].copy(shape = draw(calm, random))
            }
        }
        val easy: (Int) -> Boolean = if (firstGroup) ::isFirstGroup else ::isEasy
        if (tray.none { easy(it.shape) }) {
            val slots = tray.indices.filter { it != cross }
            val i = slots[random.nextInt(slots.size)]
            // The easy piece is no second plus and no plus next to the cross (the first group has none).
            val noPlus = cross >= 0 || tray.any { it.shape == PLUS } || allowed[PLUS] == 0
            tray[i] = tray[i].copy(shape = draw(without(all) { !easy(it) || (noPlus && it == PLUS) }, random))
        }
    }

    /** [weights] with the shapes that match [drop] taken out. */
    private fun without(weights: IntArray, drop: (Int) -> Boolean) = IntArray(weights.size) { if (drop(it)) 0 else weights[it] }

    private fun draw(weights: IntArray, random: Random): Int {
        var pick = random.nextInt(weights.sum())
        var shape = 0
        while (pick >= weights[shape]) { pick -= weights[shape]; shape++ }
        return shape
    }

    /**
     * A Very hard tray: tricky about [TRICKY_SHARE] of the time, otherwise at random. On a [tight]
     * board it is never tricky and it gets a [rescue] piece; on any board, a tray where nothing
     * fits gets one too, so the game never ends on a tray dealt with no way to play it.
     */
    private fun deal(random: Random, board: List<Int>, size: Int, groups: Int, rareOk: Boolean, firstGroup: Boolean, tight: Boolean): List<BlocksPiece?> {
        val candidates = List(TRICKY_CANDIDATES) { randomTray(Difficulty.VERY_HARD, random, groups, rareOk, firstGroup) }
        val trickyTurn = random.nextFloat() < TRICKY_SHARE
        val tray = if (trickyTurn && !tight) tricky(board, size, candidates) ?: candidates.first() else candidates.first()
        return if (tight || tray.none { fitsAnywhere(board, size, it!!) }) rescue(tray, board, size, groups, random) else tray
    }

    /**
     * Very hard calls the board tight when fewer than this share of the pieces it could deal (by
     * their weights, in any turn) fit anywhere: a tray at random would then often hold nothing
     * that fits.
     */
    const val TIGHT_SHARE = 0.5f

    /** True when fewer than [TIGHT_SHARE] of the pieces dealt with [weights], counted by weight and turn, fit on [board]. */
    fun isTight(board: List<Int>, size: Int, weights: IntArray): Boolean {
        var fit = 0
        var all = 0
        for (shape in weights.indices) {
            if (weights[shape] == 0) continue
            for (turn in 0..3) {
                all += weights[shape]
                if (fitsAnywhere(board, size, BlocksPiece(shape, turn, 0))) fit += weights[shape]
            }
        }
        return fit < all * TIGHT_SHARE
    }

    /**
     * A tray for a crowded board: unless it already has one, a piece of the first group that fits
     * takes the place of a piece that does not fit (or of the biggest one). A piece that clears a
     * line where it fits is chosen first. When no piece of the first group fits, any piece of the
     * open groups that fits will do; when nothing fits at all, the tray stays as it is.
     */
    fun rescue(tray: List<BlocksPiece?>, board: List<Int>, size: Int, groups: Int, random: Random): List<BlocksPiece?> {
        fun fitsSomewhere(p: BlocksPiece) = fitsAnywhere(board, size, p)
        fun clears(p: BlocksPiece) = (0 until size).any { r ->
            (0 until size).any { c -> fits(board, size, p, r, c) && linesCompleted(board, size, p, r, c).isNotEmpty() }
        }
        val open = weights(Difficulty.VERY_HARD, groups)
        fun fitting(keep: (Int) -> Boolean) = buildList {
            for (shape in open.indices) if (open[shape] > 0 && keep(shape)) for (turn in 0..3) BlocksPiece(shape, turn, 0).let { if (fitsSomewhere(it)) add(it) }
        }
        val choices = fitting(::isFirstGroup).ifEmpty { fitting { isEasy(it) && it != PLUS } }
            .ifEmpty { fitting { it != PLUS && it != CROSS } }.ifEmpty { return tray }
        val clearing = choices.filter { clears(it) }
        // A small piece that fits is already there, and none could do better by clearing a line.
        val pieces = tray.filterNotNull()
        if (pieces.any { isFirstGroup(it.shape) && clears(it) }) return tray
        if (clearing.isEmpty() && pieces.any { isFirstGroup(it.shape) && fitsSomewhere(it) }) return tray
        val best = clearing.ifEmpty { choices }
        val pick = best[draw(IntArray(best.size) { open[best[it].shape] }, random)]
        val slot = tray.indices.firstOrNull { !fitsSomewhere(tray[it]!!) } ?: tray.indices.maxBy { cells(tray[it]!!).size }
        return tray.toMutableList().also { it[slot] = pick.copy(color = tray[slot]!!.color) }
    }

    /**
     * The tray among [candidates] that gets most in the player's way while staying fair: none of
     * its pieces clears a line at once if possible, its pieces fit in few places, and they are
     * large. Fair means the three pieces can all be placed in some order (lines clearing on the
     * way), so a tricky tray never ends the game by itself. Null when no candidate is fair.
     */
    fun tricky(board: List<Int>, size: Int, candidates: List<List<BlocksPiece?>>): List<BlocksPiece?>? =
        candidates
            .filter { tray -> placeableInSomeOrder(board, size, tray.filterNotNull()) }
            .maxByOrNull { trouble(board, size, it.filterNotNull()) }

    /** How much a tray gets in the way on [board]: higher is harder. */
    fun trouble(board: List<Int>, size: Int, pieces: List<BlocksPiece>): Int {
        var places = 0
        var clearsAtOnce = false
        for (piece in pieces) for (r in 0 until size) for (c in 0 until size) {
            if (!fits(board, size, piece, r, c)) continue
            places++
            if (!clearsAtOnce && linesCompleted(board, size, piece, r, c).isNotEmpty()) clearsAtOnce = true
        }
        val blocks = pieces.sumOf { cells(it).size / 2 }
        return (if (clearsAtOnce) 0 else 1_000) + blocks * 20 - places
    }

    /** True when [pieces] can all be placed, one after the other in some order, on [board]. */
    fun placeableInSomeOrder(board: List<Int>, size: Int, pieces: List<BlocksPiece>): Boolean {
        var budget = FAIRNESS_BUDGET
        fun search(b: List<Int>, left: List<BlocksPiece>): Boolean {
            if (left.isEmpty()) return true
            for (k in left.indices) {
                val piece = left[k]
                val rest = left.filterIndexed { i, _ -> i != k }
                for (r in 0 until size) for (c in 0 until size) {
                    if (!fits(b, size, piece, r, c)) continue
                    if (--budget < 0) return false
                    if (search(boardAfter(b, size, piece, r, c, linesCompleted(b, size, piece, r, c)), rest)) return true
                }
            }
            return false
        }
        return search(board, pieces)
    }

    fun fits(board: List<Int>, size: Int, piece: BlocksPiece, row: Int, col: Int): Boolean {
        val a = cells(piece)
        for (i in a.indices step 2) {
            val r = row + a[i]
            val c = col + a[i + 1]
            if (r !in 0 until size || c !in 0 until size || board[r * size + c] != 0) return false
        }
        return true
    }

    fun fitsAnywhere(board: List<Int>, size: Int, piece: BlocksPiece, anyTurn: Boolean = false): Boolean {
        val turns = if (anyTurn) 0..3 else 0..0
        for (t in turns) {
            val turned = piece.copy(turns = (piece.turns + t) and 3)
            for (r in 0 until size) for (c in 0 until size) if (fits(board, size, turned, r, c)) return true
        }
        return false
    }

    /** Rows and columns that would be full after placing [piece] at ([row], [col]) (rows first, then size + column). */
    fun linesCompleted(board: List<Int>, size: Int, piece: BlocksPiece, row: Int, col: Int): List<Int> {
        val filled = BooleanArray(size * size) { board[it] != 0 }
        val a = cells(piece)
        for (i in a.indices step 2) filled[(row + a[i]) * size + col + a[i + 1]] = true
        return buildList {
            for (r in 0 until size) if ((0 until size).all { filled[r * size + it] }) add(r)
            for (c in 0 until size) if ((0 until size).all { filled[it * size + c] }) add(size + c)
        }
    }

    /** Points for clearing [lines] lines at once: 10, 30, 60, 100... */
    fun linePoints(lines: Int) = 10 * lines * (lines + 1) / 2

    /**
     * Extra points for a combo: the second clear of a combo adds 10 per line, the third 20 per
     * line, and so on. Clearing often, without letting a whole tray go by without a clear, pays
     * more than waiting for one big clear.
     */
    fun comboPoints(combo: Int, lines: Int) = if (combo < 2) 0 else COMBO_BONUS * (combo - 1) * lines

    /** The board after putting [piece] at ([row], [col]) and clearing the full lines. */
    fun boardAfter(board: List<Int>, size: Int, piece: BlocksPiece, row: Int, col: Int, lines: List<Int>): List<Int> {
        val next = board.toMutableList()
        val a = cells(piece)
        for (i in a.indices step 2) next[(row + a[i]) * size + col + a[i + 1]] = piece.color + 1
        for (line in lines) {
            if (line < size) for (c in 0 until size) next[line * size + c] = 0
            else for (r in 0 until size) next[r * size + line - size] = 0
        }
        return next
    }

    /** Places the piece of [slot]; null when it does not fit there. */
    fun place(s: BlocksState, slot: Int, row: Int, col: Int): BlocksState? {
        val piece = s.tray.getOrNull(slot) ?: return null
        if (s.over || !fits(s.board, s.size, piece, row, col)) return null
        val lines = linesCompleted(s.board, s.size, piece, row, col)
        val board = boardAfter(s.board, s.size, piece, row, col, lines)
        var tray = s.tray.toMutableList().also { it[slot] = null }.toList()
        var dealt = s.dealt
        var round = s.round
        var traysSinceRare = s.traysSinceRare
        if (tray.all { it == null }) {
            round = round?.plus(1)
            deal(s.difficulty, s.seed, s.dealt, board, s.size, round, traysSinceRare).let {
                tray = it.tray
                dealt = it.dealt
                traysSinceRare = it.traysSinceRare
            }
        }
        val sinceClear = if (lines.isEmpty()) s.sinceClear + 1 else 0
        val combo = when {
            lines.isNotEmpty() -> s.combo + 1
            sinceClear >= COMBO_GRACE -> 0
            else -> s.combo
        }
        val next = s.copy(
            board = board, tray = tray, dealt = dealt, round = round, traysSinceRare = traysSinceRare,
            combo = combo, sinceClear = sinceClear,
            score = s.score + cells(piece).size / 2 + linePoints(lines.size) + comboPoints(combo, lines.size),
            lines = s.lines + lines.size,
        )
        return next.copy(over = isStuck(next))
    }

    /** True when no piece left in the tray fits anywhere (on Easy, in any turn). */
    fun isStuck(s: BlocksState): Boolean = s.tray.filterNotNull().none { fitsAnywhere(s.board, s.size, it, s.canRotate) }

    /** Turns the piece of [slot] a quarter turn clockwise (Easy only). */
    fun rotate(s: BlocksState, slot: Int): BlocksState {
        val piece = s.tray.getOrNull(slot) ?: return s
        if (!s.canRotate || s.over) return s
        return s.copy(tray = s.tray.toMutableList().also { it[slot] = piece.copy(turns = (piece.turns + 1) and 3) })
    }

    /**
     * The placement covering [row], [col] whose box is best centered on it, for "tap a piece, then
     * tap the board": the player does not have to aim at the piece's corner.
     */
    fun placementAround(s: BlocksState, slot: Int, row: Int, col: Int): Placement? {
        val piece = s.tray.getOrNull(slot) ?: return null
        val a = cells(piece)
        val w = width(piece)
        val h = height(piece)
        var best: Placement? = null
        var bestDistance = Float.MAX_VALUE
        for (i in a.indices step 2) {
            val r0 = row - a[i]
            val c0 = col - a[i + 1]
            if (!fits(s.board, s.size, piece, r0, c0)) continue
            val dr = r0 + (h - 1) / 2f - row
            val dc = c0 + (w - 1) / 2f - col
            val d = dr * dr + dc * dc
            if (d < bestDistance) { bestDistance = d; best = Placement(slot, r0, c0) }
        }
        return best
    }

    /**
     * Hint: the placement that clears the most lines, then the one that leaves the fewest lonely
     * empty cells (a cell with every neighbor filled is hard to fill later).
     */
    fun bestMove(s: BlocksState): Placement? {
        var best: Placement? = null
        var bestScore = Int.MIN_VALUE
        for (slot in s.tray.indices) {
            val piece = s.tray[slot] ?: continue
            for (r in 0 until s.size) for (c in 0 until s.size) {
                if (!fits(s.board, s.size, piece, r, c)) continue
                val lines = linesCompleted(s.board, s.size, piece, r, c)
                val after = boardAfter(s.board, s.size, piece, r, c, lines)
                val score = lines.size * 1000 - holes(after, s.size) * 10 + touching(s.board, s.size, piece, r, c)
                if (score > bestScore) { bestScore = score; best = Placement(slot, r, c) }
            }
        }
        return best
    }

    /** Empty cells walled in on all four sides. */
    private fun holes(board: List<Int>, size: Int): Int {
        fun filled(r: Int, c: Int) = r !in 0 until size || c !in 0 until size || board[r * size + c] != 0
        var n = 0
        for (r in 0 until size) for (c in 0 until size) {
            if (board[r * size + c] == 0 && filled(r - 1, c) && filled(r + 1, c) && filled(r, c - 1) && filled(r, c + 1)) n++
        }
        return n
    }

    /** Sides of the piece touching the edge or other blocks: snug placements keep the board tidy. */
    private fun touching(board: List<Int>, size: Int, piece: BlocksPiece, row: Int, col: Int): Int {
        val a = cells(piece)
        val mine = HashSet<Int>()
        for (i in a.indices step 2) mine += (row + a[i]) * size + col + a[i + 1]
        var n = 0
        for (cell in mine) {
            val r = cell / size
            val c = cell % size
            for ((nr, nc) in arrayOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)) {
                if (nr !in 0 until size || nc !in 0 until size) n++
                else if (nr * size + nc !in mine && board[nr * size + nc] != 0) n++
            }
        }
        return n
    }
}
