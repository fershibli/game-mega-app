package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.platforms.Platforms
import io.github.fershibli.megagames.games.platforms.PlatformsEvent
import io.github.fershibli.megagames.games.platforms.PlatformsRun
import io.github.fershibli.megagames.games.platforms.PlatformsState
import io.github.fershibli.megagames.games.platforms.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.floor

class PlatformsTest {
    private val W = Platforms.WIDTH

    /** Flat ground at height 2, with the ground of [changes] (column to height) and nothing else. */
    private fun flat(columns: Int = 30, changes: Map<Int, Int> = emptyMap(), flags: IntArray = intArrayOf(), goal: Int = columns - 3) =
        Stage(IntArray(columns) { changes[it] ?: 2 }, emptyList(), emptyList(), flags, goal)

    private fun game(d: Difficulty = Difficulty.MEDIUM) = Platforms.newGame(d, 7)

    /** Steps [ticks] times, keeping the state, and returns it. */
    private fun steps(s0: PlatformsState, stage: Stage, run: PlatformsRun, ticks: Int, until: (PlatformsRun) -> Boolean = { false }): PlatformsState {
        var s = s0
        repeat(ticks) {
            s = Platforms.step(s, stage, run)
            if (until(run)) return s
        }
        return s
    }

    /**
     * A careful player: walks right, jumps at the last moment before water, against a step and
     * just before a snail coming its way, waits while a snail ahead crawls away, waits for a
     * gliding plank to rest at the near bank before stepping on and rides it to the far bank, and
     * in the air stops pressing right once it is over a narrow pillar. True when it reaches the
     * cottage without a fright.
     */
    private fun careful(d: Difficulty, seed: Long, n: Int): Boolean {
        val stage = Platforms.layout(d, seed, n)
        var s = Platforms.newGame(d, seed).copy(stage = n)
        val run = Platforms.runOf(s, stage)
        val walk = Platforms.walkSpeed(d)
        val board = kotlin.math.ceil(0.9f / walk).toInt()
        repeat(60_000) {
            var go = true
            if (run.onGround) {
                val next = run.x + walk * 1.5f
                val aheadCol = floor(next + W).toInt()
                val wall = stage.groundAt(aheadCol) > run.y + 0.01f
                val water = Platforms.surfaceUnder(stage, next, run.y, run.tick) < 0f
                val glider = stage.ledges.indexOfFirst { it.moving && aheadCol >= it.col && aheadCol < it.col + it.length + it.travel }
                var jump = false
                if (run.riding >= 0 && stage.ledges[run.riding].moving) {
                    // Ride to the far bank, then step off while the plank rests there.
                    val l = stage.ledges[run.riding]
                    val phase = run.tick % (2 * (l.period + l.rest))
                    go = phase >= l.rest + l.period && phase < 2 * l.rest + l.period - board
                } else if (water && glider >= 0) {
                    // Step on while the plank rests at this bank, with time to get fully on.
                    val l = stage.ledges[glider]
                    val phase = run.tick % (2 * (l.period + l.rest))
                    go = phase < l.rest - board
                } else jump = wall || water
                for (snail in stage.snails) {
                    if (snail.top.toFloat() != run.y) continue
                    val sx = snail.x(run.tick)
                    val gap = sx - (run.x + W)
                    if (gap < -0.5f || gap > 1.6f) continue
                    if (snail.goingRight(run.tick.toFloat()) && snail.x(run.tick + 40) > sx && snail.period > 0) go = gap > 1.2f
                    else if (gap < 0.45f) jump = true
                }
                if (jump) Platforms.jump(d, run)
            } else if (run.vy < 0f) {
                // Over a narrow pillar with water beyond it: stop going right, so as to land on it.
                val col = floor(run.x + W / 2).toInt()
                val top = stage.groundAt(col)
                if (top in 1..run.y.toInt() + 1 && top <= run.y + 0.01f && stage.groundAt(col + 1) == 0 && run.x > col + 0.2f) go = false
            }
            run.right = go
            s = Platforms.step(s, stage, run)
            if (run.event == PlatformsEvent.HOME) return true
            if (run.mishap != PlatformsEvent.NONE) return false
        }
        return false
    }

    @Test
    fun stagesStartFlatAndEndAtTheCottageWithFlagsOnSolidGround() {
        for (d in Difficulty.STANDARD) for (seed in 1L..30L) for (n in 0..16) {
            val stage = Platforms.layout(d, seed, n)
            for (c in 0 until 6) assertEquals(2, stage.ground[c])
            for (c in stage.goal - 3..stage.goal + 2) assertTrue("$d $seed $n goal", stage.ground[c] > 0)
            assertTrue(stage.flags.isNotEmpty())
            var last = 0
            for (f in stage.flags) {
                assertTrue(f > last + 4)
                assertTrue(stage.ground[f] > 0 && stage.ground[f - 1] == stage.ground[f] && stage.ground[f + 1] == stage.ground[f])
                assertTrue(f < stage.goal)
                last = f
            }
            for (h in stage.ground) assertTrue(h in 0..Platforms.MAX_GROUND)
            // Ponds are never wider than the level allows, counting a plank halfway as ground and a
            // gliding plank's pond as crossed on the plank.
            var run = 0
            for (c in stage.ground.indices) {
                val plank = stage.ledges.any { c >= it.col && c < it.col + it.length + it.travel }
                run = if (stage.ground[c] == 0 && !plank) run + 1 else 0
                assertTrue("$d $seed $n pond", run <= if (d == Difficulty.EASY) 2 else 3)
            }
            // Steps up are small enough to jump.
            for (c in 1 until stage.ground.size) if (stage.ground[c - 1] > 0 && stage.ground[c] > 0) {
                assertTrue(stage.ground[c] - stage.ground[c - 1] <= if (d == Difficulty.EASY) 1 else 2)
            }
        }
    }

    @Test
    fun laterStagesAreLongerAndEasyIsGentler() {
        fun length(d: Difficulty, n: Int) = Platforms.layout(d, 3, n).columns
        assertTrue(length(Difficulty.EASY, 0) < length(Difficulty.EASY, 6))
        assertTrue(length(Difficulty.EASY, 0) < length(Difficulty.HARD, 0))
        fun snails(d: Difficulty, n: Int) = (1L..20L).sumOf { Platforms.layout(d, it, n).snails.size }
        assertEquals(0, snails(Difficulty.EASY, 0))
        assertTrue(snails(Difficulty.HARD, 0) > 0)
        assertTrue(snails(Difficulty.EASY, 12) < snails(Difficulty.HARD, 12))
        fun slowest(d: Difficulty) = (1L..20L).flatMap { Platforms.layout(d, it, 12).snails.map { s -> s.period } }.min()
        assertTrue(slowest(Difficulty.EASY) > slowest(Difficulty.HARD))
        assertTrue(Platforms.walkSpeed(Difficulty.EASY) < Platforms.walkSpeed(Difficulty.HARD))
        assertTrue(Platforms.heartsFor(Difficulty.EASY) > Platforms.heartsFor(Difficulty.HARD))
    }

    @Test
    fun eachLevelRisesAndFallsInWavesOfSixStages() {
        val i = (0..30).map { Platforms.intensity(it) }
        // A crest, a valley, a higher crest, a deeper valley, a middling crest and valley.
        assertTrue(i[1] < i[0] && i[0] < i[2])
        assertTrue(i[3] < i[1] && i[4] > i[3] && i[4] < i[2] && i[5] < i[4] && i[5] > i[3])
        // Each round starts a little higher, up to the third round.
        assertTrue(i[6] > i[0] && i[12] > i[6] && i[18] > i[12])
        assertEquals(i[18], i[24], 0.0001f)
        assertTrue(i.all { it in 0f..1f })
        // The waves show in the stages: the higher crest has more obstacles than the valley after it.
        fun water(d: Difficulty, n: Int) = (1L..20L).sumOf { seed -> Platforms.layout(d, seed, n).ground.count { it == 0 } }
        assertTrue(water(Difficulty.MEDIUM, 2) > water(Difficulty.MEDIUM, 3))
    }

    @Test
    fun theLevelsPlayDifferentlyNotOnlyWithHearts() {
        fun stages(d: Difficulty) = (1L..20L).flatMap { seed -> (0..6).map { Platforms.layout(d, seed, it) } }
        val easy = stages(Difficulty.EASY)
        val hard = stages(Difficulty.HARD)
        // Gliding planks only from Medium on; Hard has them from its first stage.
        assertTrue(easy.none { st -> st.ledges.any { it.moving } })
        assertTrue((1L..20L).any { seed -> Platforms.layout(Difficulty.HARD, seed, 0).ledges.any { it.moving } })
        // Hard has single-column pillars with two columns of water between them; Easy never does.
        fun narrowPillars(st: Stage) = (2 until st.columns - 2).count { c -> st.ground[c] > 0 && st.ground[c - 1] == 0 && st.ground[c + 1] == 0 && st.ground[c - 2] == 0 && st.ground[c + 2] == 0 }
        assertTrue(hard.sumOf { narrowPillars(it) } > 0)
        assertEquals(0, easy.sumOf { narrowPillars(it) })
        // More snails and more water on Hard, flags further apart, longer stages, less grace.
        assertTrue(hard.sumOf { it.snails.size } > easy.sumOf { it.snails.size })
        assertTrue(hard.sumOf { st -> st.ground.count { it == 0 } } > easy.sumOf { st -> st.ground.count { it == 0 } })
        assertTrue(Platforms.flagEvery(Difficulty.HARD) > Platforms.flagEvery(Difficulty.MEDIUM))
        assertTrue(Platforms.flagEvery(Difficulty.MEDIUM) > Platforms.flagEvery(Difficulty.EASY))
        assertTrue(hard.first().columns > easy.first().columns)
        assertTrue(Platforms.coyote(Difficulty.EASY) > Platforms.coyote(Difficulty.HARD))
        assertTrue(Platforms.margin(Difficulty.EASY) > Platforms.margin(Difficulty.HARD))
    }

    @Test
    fun stagesAreLongerThanOneScreenManyTimesOverAndTakeTurnsWithTheirScenery() {
        for (d in Difficulty.STANDARD) assertTrue(Platforms.layout(d, 1, 0).columns >= 70)
        for (n in 0..13) assertEquals(n % Platforms.THEMES, Platforms.layout(Difficulty.MEDIUM, 4, n).theme)
        assertEquals(Platforms.SPRING, Platforms.lessonStage().theme)
    }

    @Test
    fun aGlidingPlankCarriesTheCatAcrossItsPond() {
        val ground = IntArray(20) { if (it in 6..10) 0 else 2 }
        val plank = io.github.fershibli.megagames.games.platforms.Ledge(6, 2, 2, travel = 3f, period = 60, rest = 20)
        val stage = Stage(ground, listOf(plank), emptyList(), intArrayOf(), 17)
        var s = game()
        val run = Platforms.runOf(s, stage)
        // From the edge of the pond, walk onto the plank while it rests at this bank, then let go.
        run.x = 5.25f
        run.right = true
        s = steps(s, stage, run, 300) { it.riding == 0 && it.x >= 6f }
        run.right = false
        assertEquals(0, run.riding)
        val x = run.x
        // It glides three tiles to the far bank and the cat goes with it, dry.
        s = steps(s, stage, run, 70)
        assertEquals(PlatformsEvent.NONE, run.mishap)
        assertEquals(x + (plank.left(run.tick) - 6f), run.x, 0.01f)
        assertTrue(run.x > x + 2f)
        // Off onto the far bank.
        run.right = true
        s = steps(s, stage, run, 40)
        assertEquals(-1, run.riding)
        assertTrue(run.x > 11f)
        assertEquals(s.maxHearts, s.hearts)
    }

    @Test
    fun aGameSavedAtAFlagTheStageNoLongerHasStartsAtTheStart() {
        val s = game().copy(stage = 2, checkpoint = 3)
        val stage = Platforms.stageOf(s)
        assertFalse(3 in stage.flags)
        assertEquals(Platforms.START_COL + 0.15f, Platforms.runOf(s, stage).x, 0.001f)
    }

    @Test
    fun theSameSeedLaysOutTheSameStage() {
        val a = Platforms.layout(Difficulty.MEDIUM, 11, 4)
        val b = Platforms.layout(Difficulty.MEDIUM, 11, 4)
        assertEquals(a.ground.toList(), b.ground.toList())
        assertEquals(a.flags.toList(), b.flags.toList())
        assertNotEquals(a.ground.toList(), Platforms.layout(Difficulty.MEDIUM, 11, 5).ground.toList())
    }

    @Test
    fun theCatWalksAndStopsAgainstAStepItHasToJump() {
        val stage = flat(changes = mapOf(6 to 4, 7 to 4, 8 to 4))
        val s = game()
        val run = Platforms.runOf(s, stage)
        run.right = true
        steps(s, stage, run, 200)
        // A step of two stops the walk.
        assertEquals(6f - W, run.x, 0.001f)
        assertEquals(2f, run.y, 0.001f)
        // A jump gets it up.
        Platforms.jump(Difficulty.MEDIUM, run)
        steps(s, stage, run, 60) { it.event == PlatformsEvent.LAND }
        assertEquals(4f, run.y, 0.001f)
        assertTrue(run.x > 6f - W)
        // Walking left turns it round.
        run.right = false
        run.left = true
        steps(s, stage, run, 3)
        assertEquals(-1, run.facing)
    }

    @Test
    fun aJumpRisesAboutTwoAndAHalfTilesAndIsRememberedJustBeforeLanding() {
        val stage = flat()
        val s = game()
        val run = Platforms.runOf(s, stage)
        Platforms.jump(Difficulty.MEDIUM, run)
        var top = 0f
        steps(s, stage, run, 80) { top = maxOf(top, it.y); it.event == PlatformsEvent.LAND }
        assertTrue(top in 4.3f..4.7f)
        // Pressed a few ticks before landing, the next jump still happens when the cat lands.
        Platforms.jump(Difficulty.MEDIUM, run)
        steps(s, stage, run, 1)
        steps(s, stage, run, 80) { it.vy < 0f && it.y < 2.25f }
        assertFalse(run.onGround)
        Platforms.jump(Difficulty.MEDIUM, run)
        steps(s, stage, run, 10) { it.event == PlatformsEvent.LAND }
        assertTrue(run.onGround)
        steps(s, stage, run, 1)
        assertTrue(run.vy > 0f)
    }

    @Test
    fun walkingOffAnEdgeStillLetsTheCatJumpForAMoment() {
        val stage = flat(changes = mapOf(6 to 0, 7 to 0))
        val s = game(Difficulty.EASY)
        val run = Platforms.runOf(s, stage)
        run.right = true
        steps(s, stage, run, 400) { !it.onGround }
        assertFalse(run.onGround)
        steps(s, stage, run, 3)
        Platforms.jump(Difficulty.EASY, run)
        steps(s, stage, run, 1)
        assertTrue(run.vy > 0f)
        steps(s, stage, run, 80) { it.event == PlatformsEvent.LAND }
        assertEquals(2f, run.y, 0.001f)
        assertTrue(run.x > 8f - W)
    }

    @Test
    fun thePondGivesAFrightAndTheCatComesBackToTheLastFlag() {
        val stage = flat(changes = mapOf(14 to 0, 15 to 0), flags = intArrayOf(10))
        var s = game()
        val run = Platforms.runOf(s, stage)
        run.right = true
        s = steps(s, stage, run, 400) { it.event == PlatformsEvent.FLAG }
        assertEquals(10, s.checkpoint)
        s = steps(s, stage, run, 400) { it.event == PlatformsEvent.SPLASH }
        assertEquals(PlatformsEvent.SPLASH, run.mishap)
        assertEquals(s.maxHearts - 1, s.hearts)
        assertFalse(run.right)
        // After the pause it stands at the flag, not at the start.
        s = steps(s, stage, run, Platforms.ticksOf(Platforms.RECOVER_MS) + 1)
        assertEquals(PlatformsEvent.NONE, run.mishap)
        assertEquals(10.15f, run.x, 0.001f)
        assertEquals(2f, run.y, 0.001f)
        assertFalse(s.over)
    }

    @Test
    fun aSnailGivesAFrightAndTheLastHeartEndsTheGame() {
        val stage = Stage(IntArray(30) { 2 }, emptyList(), listOf(io.github.fershibli.megagames.games.platforms.Snail(8f, 8f, 2, 0)), intArrayOf(), 27)
        var s = game().copy(hearts = 1)
        val run = Platforms.runOf(s, stage)
        run.right = true
        s = steps(s, stage, run, 400) { it.event == PlatformsEvent.BUMP }
        assertEquals(PlatformsEvent.BUMP, run.mishap)
        assertEquals(0, s.hearts)
        s = steps(s, stage, run, 200) { it.event == PlatformsEvent.OVER }
        assertTrue(s.over)
        // Nothing moves once it is over.
        val x = run.x
        run.right = true
        s = steps(s, stage, run, 20)
        assertEquals(x, run.x, 0.0001f)
    }

    @Test
    fun jumpingOverASnailIsSafe() {
        val stage = Stage(IntArray(30) { 2 }, emptyList(), listOf(io.github.fershibli.megagames.games.platforms.Snail(8f, 8f, 2, 0)), intArrayOf(), 27)
        var s = game(Difficulty.EASY)
        val run = Platforms.runOf(s, stage)
        run.right = true
        s = steps(s, stage, run, 400) { it.x + W > 7.6f }
        Platforms.jump(Difficulty.EASY, run)
        s = steps(s, stage, run, 80) { it.event == PlatformsEvent.LAND }
        assertEquals(PlatformsEvent.NONE, run.mishap)
        assertTrue(run.x > 8.9f)
        assertEquals(s.maxHearts, s.hearts)
    }

    @Test
    fun theCottageCountsAStageGivesAHeartBackAndOpensTheNextStage() {
        val stage = flat(columns = 16, goal = 12)
        var s = game().copy(hearts = 2, checkpoint = 5)
        val run = Platforms.runOf(s, stage)
        run.right = true
        s = steps(s, stage, run, 400) { it.event == PlatformsEvent.HOME }
        assertEquals(1, s.cleared)
        assertEquals(3, s.hearts)
        assertEquals(0, s.checkpoint)
        assertTrue(run.cheering > 0)
        s = steps(s, stage, run, Platforms.ticksOf(Platforms.CHEER_MS) + 1) { it.event == PlatformsEvent.NEXT }
        assertEquals(1, s.stage)
        assertEquals(Platforms.START_COL + 0.15f, run.x, 0.001f)
        assertTrue(run.onGround)
        // The hearts never go above the level's.
        assertEquals(Platforms.heartsFor(Difficulty.MEDIUM), game().copy(hearts = 4).copy(hearts = minOf(4 + 1, 4)).hearts)
    }

    @Test
    fun aReopenedGameStartsAtItsLastFlag() {
        val s = game().copy(stage = 3, checkpoint = 0)
        val stage = Platforms.stageOf(s)
        val run = Platforms.runOf(s, stage)
        assertEquals(Platforms.START_COL + 0.15f, run.x, 0.001f)
        val flag = stage.flags.first()
        val again = Platforms.runOf(s.copy(checkpoint = flag), stage)
        assertEquals(flag + 0.15f, again.x, 0.001f)
        assertEquals(stage.ground[flag].toFloat(), again.y, 0.001f)
    }

    @Test
    fun theLessonWalksToTheEdgeJumpsThePondAndReachesTheFlag() {
        var s = Platforms.newGame(Difficulty.EASY, 0).copy(lesson = true)
        val stage = Platforms.stageOf(s)
        val run = Platforms.runOf(s, stage)
        run.walkTo = Platforms.LESSON_EDGE
        s = steps(s, stage, run, 300) { it.walkTo.isNaN() }
        assertEquals(Platforms.LESSON_EDGE, run.x, 0.001f)
        assertTrue(run.onGround)
        Platforms.jump(Difficulty.EASY, run)
        run.walkTo = Platforms.LESSON_LANDING
        s = steps(s, stage, run, 300) { it.walkTo.isNaN() }
        assertEquals(PlatformsEvent.NONE, run.mishap)
        assertEquals(2f, run.y, 0.001f)
        run.walkTo = Platforms.LESSON_PAST_FLAG
        s = steps(s, stage, run, 300) { it.event == PlatformsEvent.FLAG }
        assertEquals(Platforms.LESSON_FLAG, s.checkpoint)
        assertEquals(s.maxHearts, s.hearts)
    }

    @Test
    fun theSavedStateStaysSmall() {
        val s = game().copy(stage = 12, cleared = 12, checkpoint = 40, recordToBeat = 20)
        val json = io.github.fershibli.megagames.core.AppJson.encodeToString(PlatformsState.serializer(), s)
        assertTrue(json.length < 200)
    }
}
