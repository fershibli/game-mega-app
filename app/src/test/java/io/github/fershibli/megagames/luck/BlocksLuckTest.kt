package io.github.fershibli.megagames.luck

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.blocks.Blocks
import io.github.fershibli.megagames.games.blocks.BlocksPiece
import io.github.fershibli.megagames.games.blocks.BlocksState
import io.github.fershibli.megagames.luck.LuckCheck.Companion.median
import io.github.fershibli.megagames.luck.LuckCheck.Companion.percentile
import io.github.fershibli.megagames.luck.LuckCheck.Companion.share
import org.junit.Test

/** What many games of the block puzzle on one level, played by the hint, came to. */
private class BlocksRun(val level: Difficulty, games: Int, maxMoves: Int) {
    val scores = mutableListOf<Int>()
    val trays = mutableListOf<Int>()
    var dealt = 0
    var later = 0 // trays from the 10th on
    var noFit = 0 // fresh trays where none of the three pieces fits
    var noFitWhileSomethingCould = 0 // ...while some piece of the level would have fit
    var rare = 0 // trays with a plus or a diagonal cross
    var rareClose = 0 // such trays within Blocks.RARE_GAP trays of the last one
    var firstGroupLater = 0 // first-group pieces among the pieces of the later trays
    var piecesLater = 0
    var longestWithoutFirstGroup = 0 // longest run of later trays without a first-group piece
    val shapes = IntArray(Blocks.SHAPES.size)
    var capped = 0 // games still going after maxMoves

    init {
        for (g in 0 until games) play(1_000L + g * 7_919L, maxMoves)
    }

    private fun play(seed: Long, maxMoves: Int) {
        var s = Blocks.newGame(level, seed)
        var tray = 1
        var lastRare = -100
        var run = 0
        fun look(s: BlocksState) {
            val pieces = s.tray.filterNotNull()
            dealt++
            pieces.forEach { shapes[it.shape]++ }
            if (pieces.none { Blocks.fitsAnywhere(s.board, s.size, it, s.canRotate) }) {
                noFit++
                val open = Blocks.weights(level, Blocks.groupsOpen(level, s.round))
                val could = open.indices.any { shape -> open[shape] > 0 && (0..3).any { t -> Blocks.fitsAnywhere(s.board, s.size, BlocksPiece(shape, t, 0)) } }
                if (could) noFitWhileSomethingCould++
            }
            if (pieces.any { it.shape == Blocks.PLUS || it.shape == Blocks.CROSS }) {
                rare++
                if (tray - lastRare <= Blocks.RARE_GAP) rareClose++
                lastRare = tray
            }
            if (tray >= 10) {
                later++
                piecesLater += pieces.size
                val small = pieces.count { Blocks.isFirstGroup(it.shape) }
                firstGroupLater += small
                run = if (small > 0) 0 else run + 1
                longestWithoutFirstGroup = maxOf(longestWithoutFirstGroup, run)
            }
        }
        look(s)
        var moves = 0
        while (!s.over && moves < maxMoves) {
            val move = Blocks.bestMove(s) ?: break
            s = Blocks.place(s, move.slot, move.row, move.col)!!
            moves++
            if (s.tray.all { it != null }) { tray++; look(s) }
        }
        if (!s.over) capped++
        scores += s.score
        trays += tray
    }

    /** Share of all the pieces dealt that are [shape]. */
    fun shapeShare(shape: Int) = share(shapes[shape], shapes.sum())
}

/**
 * Luck checks for the block puzzle: every level is played many times by the hint, with fixed
 * seeds, and what makes the game fair or unfair (trays with no move, the rare pieces, the small
 * pieces late in a game, the usual score) must stay inside the bands below. See [LuckCheck].
 */
class BlocksLuckTest {
    @Test
    fun veryHard() {
        val r = BlocksRun(Difficulty.VERY_HARD, games = 300, maxMoves = 600)
        LuckCheck("block puzzle, Very hard, ${r.scores.size} games by the hint").apply {
            expect("fresh trays where nothing fits", r.noFit, 0..0, "a game ended on a tray dealt with no way to play it")
            expect("trays with a plus or cross close to the last one", r.rareClose, 0..0, "the plus or the cross came again too soon")
            expect("share of trays with a plus or cross", share(r.rare, r.dealt), 0.035..0.08, "the plus and the cross are not rare any more, or never come")
            expect("share of the diagonal cross among the pieces", r.shapeShare(Blocks.CROSS), 0.003..0.012, "the diagonal cross is too common, or never comes")
            expect("share of first-group pieces from the 10th tray", share(r.firstGroupLater, r.piecesLater), 0.18..0.30, "the small pieces that save a crowded board stopped coming, or crowd out the rest")
            expect("longest run of later trays without a first-group piece", r.longestWithoutFirstGroup, 0..1, "two trays in a row came without a small piece")
            expect("median score", median(r.scores), 550.0..900.0, "Very hard got much harder or much easier")
            expect("score of the weakest 10 %", percentile(r.scores, 0.1), 260.0..450.0, "short games got much shorter or longer")
            expect("median trays per game", median(r.trays), 18.0..31.0, "games got much shorter or longer")
        }.verify()
    }

    @Test
    fun hard() {
        val r = BlocksRun(Difficulty.HARD, games = 80, maxMoves = 600)
        LuckCheck("block puzzle, Hard, ${r.scores.size} games by the hint").apply {
            expect("share of trays with a plus", share(r.rare, r.dealt), 0.01..0.04, "the plus is not rare any more")
            expect("share of fresh trays where nothing fits", share(r.noFit, r.dealt), 0.0..0.01, "Hard deals trays with no move much more often")
            expect("median score", median(r.scores), 1600.0..3000.0, "Hard got much harder or much easier")
            expect("median trays per game", median(r.trays), 38.0..70.0, "games got much shorter or longer")
            expect("score of the weakest 10 %", percentile(r.scores, 0.1), 650.0..1350.0, "short games got much shorter or longer")
        }.verify()
    }

    /**
     * Medium and Easy make sure a tray has a piece that fits whenever one could, and the hint
     * plays most games of them past 600 moves, so the score there measures how well a game flows.
     */
    private fun gentle(level: Difficulty, score: ClosedFloatingPointRange<Double>, weakest: ClosedFloatingPointRange<Double>, going: IntRange) {
        val r = BlocksRun(level, games = 40, maxMoves = 600)
        LuckCheck("block puzzle, $level, ${r.scores.size} games by the hint").apply {
            expect("fresh trays where nothing fits while something could", r.noFitWhileSomethingCould, 0..0, "a game ended on bad luck alone")
            expect("median score (600 moves at most)", median(r.scores), score, "$level got much harder or much easier")
            expect("score of the weakest 10 %", percentile(r.scores, 0.1), weakest, "short games got much shorter or longer")
            expect("games still going after 600 moves", r.capped, going, "$level ends much sooner or much later than it did")
        }.verify()
    }

    @Test
    fun medium() = gentle(Difficulty.MEDIUM, 5500.0..10_000.0, 1400.0..2900.0, 17..33)

    @Test
    fun easy() = gentle(Difficulty.EASY, 4500.0..8000.0, 4000.0..7500.0, 34..40)
}
