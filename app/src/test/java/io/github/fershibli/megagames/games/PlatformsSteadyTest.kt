package io.github.fershibli.megagames.games

import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.games.platforms.CatPose
import io.github.fershibli.megagames.games.platforms.Ledge
import io.github.fershibli.megagames.games.platforms.Platforms
import io.github.fershibli.megagames.games.platforms.PlatformsRun
import io.github.fershibli.megagames.games.platforms.PlatformsView
import io.github.fershibli.megagames.games.platforms.Stage
import io.github.fershibli.megagames.games.platforms.catDotX
import io.github.fershibli.megagames.games.platforms.catDotY
import io.github.fershibli.megagames.games.platforms.plankDot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The scene must not shake: the cat stays on the same spot of the screen while the view follows
 * it, and a cat standing on a gliding plank stays the same number of dots from it, on every frame
 * drawn between two ticks (as the screen draws them, at 60 or more frames a second).
 */
class PlatformsSteadyTest {
    private val frames = floatArrayOf(0f, 0.25f, 0.5f, 0.75f)

    @Test
    fun theCatStaysOnTheSameSpotOfTheScreenWhileTheViewFollowsIt() {
        val stage = Stage(IntArray(60) { 2 }, emptyList(), emptyList(), intArrayOf(), 57)
        val view = PlatformsView(0f, 0f, 4f, 400f)
        val pose = CatPose(y = 2f)
        val spots = HashSet<Float>()
        // Walking right from the middle of the stage, a little more than a hundredth of a tile per frame.
        var x = 20f
        while (x < 30f) {
            pose.x = x
            view.follow(stage, 0f, pose)
            spots += view.dotX(catDotX(stage, 0f, pose))
            x += 0.013f
        }
        assertEquals("the cat moved on the screen: $spots", 1, spots.size)
    }

    @Test
    fun theCatStaysOnTheSameHeightOfTheScreenWhileTheViewClimbsAMountain() {
        val stage = Stage(IntArray(30) { 2 }, emptyList(), emptyList(), intArrayOf(), 27, rows = 30)
        val view = PlatformsView(0f, 0f, 4f, 400f)
        val pose = CatPose(x = 10f)
        val heights = HashSet<Float>()
        var y = 8f
        while (y < 20f) {
            pose.y = y
            view.follow(stage, 0f, pose)
            heights += view.dotY(catDotY(pose))
            y += 0.017f
        }
        assertEquals("the cat moved up and down on the screen: $heights", 1, heights.size)
    }

    @Test
    fun aCatOnAGlidingPlankStaysTheSameNumberOfDotsFromItOnEveryFrame() {
        val plank = Ledge(4, 2, 2, travel = 3f, period = 50, rest = 12)
        val stage = Stage(intArrayOf(2, 2, 2, 2, 0, 0, 0, 0, 0, 0, 2, 2, 2, 2, 2), listOf(plank), emptyList(), intArrayOf(), 12)
        val s = Platforms.newGame(Difficulty.MEDIUM, 1)
        val run = PlatformsRun(x = 4.6f, y = 2f, onGround = true, riding = 0)
        val pose = CatPose()
        val gaps = HashSet<Int>()
        // Two whole glides there and back, drawn the way the screen draws them.
        repeat(2 * 2 * (50 + 12)) {
            val wasX = run.x
            val wasY = run.y
            Platforms.step(s, stage, run)
            assertEquals("the cat fell off the plank", 0, run.riding)
            for (a in frames) {
                pose.x = wasX + (run.x - wasX) * a
                pose.y = wasY + (run.y - wasY) * a
                pose.riding = run.riding
                val tick = run.tick - 1 + a
                gaps += catDotX(stage, tick, pose) - plankDot(plank.leftSmooth(tick))
            }
        }
        assertEquals("the cat shifted on the plank: $gaps", 1, gaps.size)
    }

    @Test
    fun theCatAndThePlankTookTurnsBeingADotAheadWhenRoundedOnTheirOwn() {
        // What the screen did before: the cat's dot rounded from its own place, not from the plank's.
        val plank = Ledge(4, 2, 2, travel = 3f, period = 50, rest = 12)
        val gaps = HashSet<Int>()
        var t = 12f
        while (t < 62f) {
            val lx = plank.leftSmooth(t)
            gaps += kotlin.math.floor((lx + 0.63f + Platforms.WIDTH / 2) * 12).toInt() - plankDot(lx)
            t += 0.25f
        }
        assertTrue("rounding each on its own should differ by a dot now and then", gaps.size > 1)
    }
}
