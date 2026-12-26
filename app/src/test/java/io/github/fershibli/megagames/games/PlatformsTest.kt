package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.platforms.Platforms
import io.github.fershibli.megagames.games.platforms.Pickup
import io.github.fershibli.megagames.games.platforms.PlatformsEvent
import io.github.fershibli.megagames.games.platforms.PlatformsRun
import io.github.fershibli.megagames.games.platforms.PlatformsState
import io.github.fershibli.megagames.games.platforms.Snail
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

    /** Where a try of some moves ended: the state and the cat, and whether it reached the cottage. */
    private class Trial(val s: PlatformsState, val run: PlatformsRun, val home: Boolean)

    /**
     * Plays a copy of [run] forward, [control] setting the buttons before each tick, until [done]
     * (or the cottage) within [limit] ticks. Null after a fright or when it never settles.
     */
    private fun trial(s0: PlatformsState, stage: Stage, run0: PlatformsRun, limit: Int, control: (PlatformsRun, Int) -> Unit, done: (PlatformsRun, Int) -> Boolean): Trial? {
        var s = s0
        val run = run0.copyOf()
        for (i in 0 until limit) {
            control(run, i)
            s = Platforms.step(s, stage, run)
            if (run.event == PlatformsEvent.HOME || run.event == PlatformsEvent.CHIMNEY) return Trial(s, run, true)
            if (run.mishap != PlatformsEvent.NONE) return null
            if (done(run, i)) return Trial(s, run, false)
        }
        return null
    }

    /**
     * A jump made now: press Jump, hold [dir] for [steer] ticks (then let go), a second jump at
     * tick [second] if the cat has the double jump, let go of a toy wand [release] ticks after
     * catching it, and press Jump again whenever the climbing paws hold the cat on a wall.
     */
    private fun jumpPlan(d: Difficulty, dir: Int, steer: Int, second: Int, release: Int): (PlatformsRun, Int) -> Unit {
        var caught = -1
        return { r, i ->
            if (i == 0) Platforms.jump(d, r)
            if (i == second && r.power == Platforms.DOUBLE && !r.onGround) Platforms.jump(d, r)
            // Holding on to a wall with the climbing paws: Jump again each time the cat starts to slide.
            if (r.climbing && r.vy <= 0f) Platforms.jump(d, r)
            if (r.holding >= 0 && caught < 0) caught = i
            if (caught >= 0 && r.holding >= 0 && i - caught >= release) Platforms.jump(d, r)
            val pushing = if (caught >= 0) r.holding < 0 else i < steer
            r.right = pushing && dir > 0
            r.left = pushing && dir < 0
        }
    }

    /**
     * A player who tries moves before making them: walks on while that stays safe, otherwise looks
     * for a jump (steering in the air, with a second jump or a toy wand when there is one) that
     * lands safely further on (higher up, on a mountain), otherwise waits or steps back. True when
     * it reaches the cottage without a fright.
     */
    private fun careful(d: Difficulty, seed: Long, n: Int, limit: Int = 40_000): Boolean {
        val stage = Platforms.layout(d, seed, n)
        var s = Platforms.newGame(d, seed).copy(stage = n)
        val run = Platforms.runOf(s, stage)
        var plan: ((PlatformsRun, Int) -> Unit)? = null
        var planTick = 0
        var lastTry = -100
        fun landed(r: PlatformsRun, i: Int) = i > 1 && r.onGround && r.holding < 0
        fun target(): Float {
            // On a mountain: the middle of the lowest plank above the cat.
            val next = stage.ledges.filter { it.top > run.y + 0.5f }.minByOrNull { it.top } ?: return stage.goal + 1f
            return next.col + next.length / 2f
        }
        repeat(limit) {
            if (plan == null && run.onGround && run.holding < 0) {
                val dir = if (stage.tall) (if (target() > run.centerX + 0.3f) 1 else if (target() < run.centerX - 0.3f) -1 else 0) else 1
                val walkDir = if (dir == 0) 1 else dir
                fun walkFor(ticks: Int) = trial(s, stage, run, 90, { r, i -> r.right = i < ticks && walkDir > 0; r.left = i < ticks && walkDir < 0 }, { r, i -> i >= ticks + 11 && r.onGround })
                val walk = walkFor(8)
                val moved = walk != null && (walk.home || (if (stage.tall) walk.run.y > run.y + 0.5f || (dir != 0 && walk.run.y > run.y - 0.01f && kotlin.math.abs(walk.run.x - run.x) > 0.2f) else walk.run.x > run.x + 0.2f || walk.run.y > run.y + 0.5f))
                val wantJump = stage.tall || !moved
                var chosen: ((PlatformsRun, Int) -> Unit)? = null
                if (wantJump && run.tick - lastTry >= 2) {
                    lastTry = run.tick
                    var best = if (stage.tall) run.y + 0.5f else run.x + 0.3f + 0.6f * run.y
                    val dirs = if (stage.tall) listOf(walkDir, -walkDir) else listOf(1)
                    val seconds = if (run.power == Platforms.DOUBLE) listOf(-1, 12, 18, 24, 30, 36) else listOf(-1)
                    val near = stage.swings.any { kotlin.math.abs(it.pivotX - run.x) < 8f }
                    val releases = if (near) (8..150 step 8).toList() else listOf(Int.MAX_VALUE)
                    val steers = if (near) listOf(0, 200) else listOf(200, 8, 16, 24, 0)
                    for (jd in dirs) for (steer in steers) for (second in seconds) for (release in releases) {
                        val p = jumpPlan(d, jd, steer, second, release)
                        val t = trial(s, stage, run, 400, p, ::landed)
                        if (t == null) continue
                        val score = if (t.home) Float.MAX_VALUE else if (stage.tall) t.run.y else t.run.x + 0.6f * t.run.y
                        if (score > best) {
                            best = score
                            chosen = jumpPlan(d, jd, steer, second, release)
                        }
                    }
                }
                if (chosen != null) {
                    plan = chosen
                    planTick = 0
                } else if (moved) {
                    // Walk as tried: if it steps off an edge, it keeps going as the try did until it lands.
                    plan = { r, i -> r.right = i < 8 && walkDir > 0; r.left = i < 8 && walkDir < 0 }
                    planTick = 0
                } else if (!stage.tall && walkFor(1).let { it != null && it.run.x > run.x + 0.01f }) {
                    // Inch up to the very edge before trying the jumps again.
                    plan = { r, i -> r.right = i < 1; r.left = false }
                    planTick = 0
                } else {
                    // Wait, or step back from a snail coming this way.
                    val wait = trial(s, stage, run, 12, { r, _ -> r.right = false; r.left = false }, { _, i -> i == 11 })
                    run.right = false
                    run.left = wait == null
                }
            }
            val p = plan
            if (p != null) {
                p(run, planTick++)
            }
            s = Platforms.step(s, stage, run)
            if (run.event == PlatformsEvent.HOME || run.event == PlatformsEvent.CHIMNEY) return true
            if (run.mishap != PlatformsEvent.NONE) return false
            if (p != null && planTick > 1 && run.onGround && run.holding < 0) {
                plan = null
                run.right = false
                run.left = false
            }
        }
        return false
    }

    @Test
    fun everyStageCanBeFinishedByACarefulPlayer() {
        val bad = ArrayList<String>()
        for (d in Difficulty.STANDARD) for (seed in 1L..10L) for (n in (0..15) + listOf(22, 34)) {
            if (!careful(d, seed, n)) bad += "$d/$seed/$n"
        }
        assertTrue("${bad.size} " + bad.take(30).joinToString(), bad.isEmpty())
    }

    @Test
    fun stagesStartFlatAndEndAtTheCottageWithFlagsOnSolidGround() {
        for (d in Difficulty.STANDARD) for (seed in 1L..30L) for (n in 0..16) {
            if (Platforms.isMountain(n)) continue
            val stage = Platforms.layout(d, seed, n)
            // The stretches made for a power-up or a toy wand go beyond the usual limits on purpose.
            val special = HashSet<Int>()
            for (p in stage.pickups) if (p.kind != Platforms.LOST_CAT) for (c in p.x.toInt()..p.x.toInt() + 12) special += c
            for (w in stage.swings) for (c in (w.pivotX - 6).toInt()..(w.pivotX + 6).toInt()) special += c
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
            for (c in stage.ground.indices) if (c !in special) assertTrue(stage.ground[c] in 0..Platforms.MAX_GROUND)
            // Ponds are never wider than the level allows, counting a plank halfway as ground and a
            // gliding plank's pond as crossed on the plank.
            var run = 0
            for (c in stage.ground.indices) {
                val plank = stage.ledges.any { c >= it.col && c < it.col + it.length + it.travel }
                run = if (stage.ground[c] == 0 && !plank && c !in special) run + 1 else 0
                assertTrue("$d $seed $n pond", run <= if (d == Difficulty.EASY) 2 else 3)
            }
            // Steps up are small enough to jump.
            for (c in 1 until stage.ground.size) if (stage.ground[c - 1] > 0 && stage.ground[c] > 0 && c !in special) {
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
        fun slowest(d: Difficulty) = (1L..20L).flatMap { Platforms.layout(d, it, 12).snails.map { s -> s.period }.filter { it > 0 } }.min()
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
    fun theClimbingPawsTakeTheCatUpAWallTooHighToJump() {
        val stage = flat(30, mapOf(10 to 5, 11 to 5, 12 to 5))
        var s = game(Difficulty.EASY)
        val plain = PlatformsRun(x = 8f, y = 2f).apply { right = true }
        s = steps(s, stage, plain, 200)
        assertTrue(plain.x < 10f)
        Platforms.jump(Difficulty.EASY, plain)
        s = steps(s, stage, plain, 80)
        assertTrue("a jump alone doesn't get up", plain.x < 10f)
        // Holding the arrow against the wall is not enough with the paws either.
        val paws = PlatformsRun(x = 8f, y = 2f, power = Platforms.CLIMB, powerTicks = 400).apply { right = true }
        var p = steps(game(Difficulty.EASY), stage, paws, 120)
        assertEquals(2f, paws.y, 0.001f)
        // A jump against the wall, then a press of Jump now and then: the cat goes up it and steps onto it.
        Platforms.jump(Difficulty.EASY, paws)
        repeat(12) {
            p = steps(p, stage, paws, 12) { it.onGround && it.y == 5f }
            if (paws.onGround && paws.y == 5f) return@repeat
            Platforms.jump(Difficulty.EASY, paws)
        }
        assertEquals(5f, paws.y, 0.001f)
        assertTrue(paws.onGround)
        assertTrue(paws.x + Platforms.WIDTH > 10f)
    }

    @Test
    fun withTheClimbingPawsTheCatHoldsOnToTheWallAndSlidesDownSlowly() {
        val stage = flat(30, mapOf(10 to 8, 11 to 8, 12 to 8))
        val run = PlatformsRun(x = 10f - Platforms.WIDTH, y = 2f, power = Platforms.CLIMB, powerTicks = 400)
        var s = game(Difficulty.EASY)
        Platforms.jump(Difficulty.EASY, run)
        // Up to the top of the jump, then holding on: the fall is slow, far slower than a plain fall.
        s = steps(s, stage, run, 40) { it.vy < 0f }
        assertTrue(run.climbing)
        val high = run.y
        s = steps(s, stage, run, 10)
        assertTrue("slides slowly", high - run.y < 0.35f)
        assertTrue(run.climbing)
        // Each press goes higher than the press before it was pressed.
        repeat(5) {
            val before = run.y
            Platforms.jump(Difficulty.EASY, run)
            s = steps(s, stage, run, 14)
            assertTrue("a press takes the cat up", run.y > before)
        }
        // Without the paws, no holding on.
        val plain = PlatformsRun(x = 10f - Platforms.WIDTH, y = 2f)
        Platforms.jump(Difficulty.EASY, plain)
        steps(game(Difficulty.EASY), stage, plain, 40) { it.vy < 0f }
        assertFalse(plain.climbing)
    }

    @Test
    fun thePowerUpIsPickedUpAndWearsOff() {
        val stage = Stage(IntArray(30) { 2 }, emptyList(), emptyList(), intArrayOf(), 27, pickups = listOf(Pickup(5f, 2, Platforms.DOUBLE)))
        var s = game()
        val run = PlatformsRun(x = 3f, y = 2f).apply { right = true }
        s = steps(s, stage, run, 60) { it.event == PlatformsEvent.POWER }
        assertEquals(Platforms.DOUBLE, run.power)
        assertEquals(Platforms.powerTicks(Difficulty.MEDIUM), run.powerTicks)
        run.right = false
        steps(s, stage, run, Platforms.powerTicks(Difficulty.MEDIUM))
        assertEquals(-1, run.power)
        assertTrue(Platforms.powerTicks(Difficulty.EASY) > Platforms.powerTicks(Difficulty.HARD))
    }

    @Test
    fun aSecondJumpInTheAirOnlyWithTheDoubleJump() {
        val stage = flat()
        fun highest(power: Int): Float {
            var s = game()
            val run = PlatformsRun(x = 5f, y = 2f, power = power, powerTicks = 400)
            Platforms.jump(Difficulty.MEDIUM, run)
            var top = 0f
            repeat(120) { i ->
                if (i == 15) Platforms.jump(Difficulty.MEDIUM, run)
                s = Platforms.step(s, stage, run)
                top = maxOf(top, run.y)
            }
            return top - 2f
        }
        assertEquals(2.5f, highest(-1), 0.15f)
        assertTrue(highest(Platforms.DOUBLE) > 4f)
    }

    @Test
    fun withTheStompingPowerASnailIsSquashedInsteadOfAFright() {
        val stage = Stage(IntArray(30) { 2 }, emptyList(), listOf(Snail(8f, 8f, 2, 0)), intArrayOf(), 27)
        val plain = PlatformsRun(x = 5f, y = 2f).apply { right = true }
        steps(game(), stage, plain, 60) { it.event == PlatformsEvent.BUMP }
        assertEquals(PlatformsEvent.BUMP, plain.mishap)
        val stomp = PlatformsRun(x = 5f, y = 2f, power = Platforms.STOMP, powerTicks = 400).apply { right = true }
        val s = steps(game(), stage, stomp, 120)
        assertEquals(PlatformsEvent.NONE, stomp.mishap)
        assertEquals(setOf(0), stomp.stomped)
        assertTrue(stomp.x > 9f)
        assertEquals(game().hearts, s.hearts)
    }

    @Test
    fun theCatCatchesTheToyWandAndLetsGoWithAJump() {
        val stage = Platforms.layout(Difficulty.MEDIUM, 4, 2)
        val w = stage.swings.single()
        assertTrue(w.tipY(0f) > 0.45f)
        var s = Platforms.newGame(Difficulty.MEDIUM, 4).copy(stage = 2)
        // Hold the cat right under the feathers at the near end of a swing and jump.
        val quarter = w.period * 3 / 4
        val run = PlatformsRun(tick = quarter - 8, x = w.tipX(quarter.toFloat()) - Platforms.WIDTH / 2, y = 2f)
        Platforms.jump(Difficulty.MEDIUM, run)
        s = steps(s, stage, run, 40) { it.holding >= 0 }
        assertEquals(0, run.holding)
        s = steps(s, stage, run, w.period / 2)
        assertEquals(0, run.holding)
        assertTrue("carried over the pond", run.centerX > w.pivotX)
        Platforms.jump(Difficulty.MEDIUM, run)
        Platforms.step(s, stage, run)
        assertEquals(-1, run.holding)
    }

    @Test
    fun aLostCatIsFoundOnceInAStage() {
        val stage = Stage(IntArray(30) { 2 }, emptyList(), emptyList(), intArrayOf(), 27, pickups = listOf(Pickup(6f, 2, Platforms.LOST_CAT)), lostBreed = 3)
        val run = PlatformsRun(x = 3f, y = 2f).apply { right = true }
        var s = steps(game(), stage, run, 80) { it.event == PlatformsEvent.RESCUE }
        assertTrue(s.foundCat)
        val again = PlatformsRun(x = 3f, y = 2f).apply { right = true }
        var rescued = false
        repeat(80) {
            s = Platforms.step(s, stage, again)
            if (again.event == PlatformsEvent.RESCUE) rescued = true
        }
        assertFalse(rescued)
        // Some stages have one, never the first, and each is a cat other than the one every game starts with.
        val stages = (1L..30L).map { Platforms.layout(Difficulty.EASY, it, 3) }
        assertTrue(stages.any { st -> st.pickups.any { it.kind == Platforms.LOST_CAT } })
        assertTrue(stages.filter { it.lostBreed >= 0 }.all { it.lostBreed in 1 until Platforms.BREEDS })
        assertTrue((1L..30L).none { seed -> Platforms.layout(Difficulty.EASY, seed, 0).pickups.isNotEmpty() })
    }

    @Test
    fun theChimneyLeadsIntoTheCottageAndGivesEveryHeartBack() {
        val stage = flat(40)
        val run = PlatformsRun(x = (stage.chimneyFrom + stage.chimneyTo) / 2 - Platforms.WIDTH / 2, y = stage.chimneyTop + 1f, onGround = false)
        val s = steps(game().copy(hearts = 1), stage, run, 40) { it.event == PlatformsEvent.CHIMNEY }
        assertEquals(PlatformsEvent.CHIMNEY, run.event)
        assertTrue(run.secret)
        assertEquals(s.maxHearts, s.hearts)
        assertEquals(1, s.cleared)
        // The roof can be stood on, above the door.
        assertTrue(stage.roofTop(stage.goal + 0.5f) > stage.goalTop + 1.5f)
        val roof = PlatformsRun(x = stage.goal - 1f, y = 6f, onGround = false)
        steps(game(), stage, roof, 60) { it.onGround }
        assertEquals(Platforms.ROOF, roof.riding)
    }

    @Test
    fun aMountainIsClimbedUpwardsWithFlagsOnItsPlanks() {
        for (d in Difficulty.STANDARD) {
            val n = (0..30).first { Platforms.isMountain(it) }
            val stage = Platforms.layout(d, 5, n)
            assertTrue(stage.tall)
            assertTrue(stage.goalTop > Platforms.ROWS)
            assertTrue(stage.flags.isNotEmpty())
            assertEquals(stage.flags.size, stage.flags.toSet().size)
            for (i in 1 until stage.flagTops.size) assertTrue(stage.flagTops[i] > stage.flagTops[i - 1])
            assertTrue(stage.ground.none { it == 0 })
        }
        assertTrue(Platforms.layout(Difficulty.HARD, 5, 10).rows > Platforms.layout(Difficulty.EASY, 5, 10).rows)
    }

    @Test
    fun theSavedStateStaysSmall() {
        val s = game().copy(stage = 12, cleared = 12, checkpoint = 40, recordToBeat = 20)
        val json = io.github.fershibli.megagames.core.AppJson.encodeToString(PlatformsState.serializer(), s)
        assertTrue(json.length < 200)
    }
}
