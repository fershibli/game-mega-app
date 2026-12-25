package io.github.fershibli.megagames.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Where a marquee is at each moment: 100 px sticking out, a 200 px gap, 100 px per second. */
class MarqueeTimelineTest {
    private fun timeline(repeat: MarqueeRepeat, cycles: Int = MarqueeSpec.FOREVER) = MarqueeTimeline(
        repeat = repeat,
        cycles = cycles,
        overflow = 100f,
        loopDistance = 300f,
        pxPerMilli = 0.1f,
        startDelay = 1000,
        pause = 500,
    )

    @Test
    fun loopWaitsThenMovesOnePixelEveryTenMillisAndStartsOverAfterTextAndGap() {
        val t = timeline(MarqueeRepeat.LOOP)
        assertEquals(0f, t.offsetAt(0), 0.01f)
        assertEquals(0f, t.offsetAt(999), 0.01f)
        assertEquals(150f, t.offsetAt(2500), 0.01f)
        // After the text and the gap (300 px) the copy is where the text began: a rest, then again.
        assertEquals(0f, t.offsetAt(4000), 0.01f)
        assertEquals(0f, t.offsetAt(4499), 0.01f)
        assertEquals(150f, t.offsetAt(6000), 0.01f)
        assertEquals(Long.MAX_VALUE, t.end)
    }

    @Test
    fun bounceRestsAtTheEndThenComesBack() {
        val t = timeline(MarqueeRepeat.BOUNCE)
        assertEquals(50f, t.offsetAt(1500), 0.01f)
        assertEquals(100f, t.offsetAt(2000), 0.01f)
        assertEquals(100f, t.offsetAt(2499), 0.01f)
        assertEquals(50f, t.offsetAt(3000), 0.01f)
        assertEquals(0f, t.offsetAt(3500), 0.01f)
        assertEquals(50f, t.offsetAt(4500), 0.01f)
    }

    @Test
    fun restartRestsAtTheEndThenJumpsBackWithoutScrolling() {
        val t = timeline(MarqueeRepeat.RESTART)
        assertEquals(100f, t.offsetAt(2200), 0.01f)
        assertEquals(0f, t.offsetAt(2500), 0.01f)
        assertEquals(0f, t.offsetAt(2999), 0.01f)
        assertEquals(50f, t.offsetAt(3500), 0.01f)
    }

    @Test
    fun theAnimationSleepsThroughRests() {
        assertEquals(1000L, timeline(MarqueeRepeat.LOOP).nextMove(200))
        assertEquals(2000L, timeline(MarqueeRepeat.LOOP).nextMove(2000))
        assertEquals(4500L, timeline(MarqueeRepeat.LOOP).nextMove(4200))
        assertEquals(2500L, timeline(MarqueeRepeat.BOUNCE).nextMove(2200))
        // RESTART wakes once to jump back, then sleeps until the next scroll.
        assertEquals(2500L, timeline(MarqueeRepeat.RESTART).nextMove(2200))
        assertEquals(3000L, timeline(MarqueeRepeat.RESTART).nextMove(2600))
    }

    @Test
    fun aCountedMarqueeStopsAtTheBeginning() {
        val t = timeline(MarqueeRepeat.RESTART, cycles = 2)
        assertEquals(4500L, t.end)
        assertEquals(100f, t.offsetAt(4400), 0.01f)
        assertEquals(0f, t.offsetAt(4500), 0.01f)
        assertEquals(0f, t.offsetAt(60_000), 0.01f)
        assertEquals(4500L, t.nextMove(4200))
        assertEquals(Long.MAX_VALUE, t.nextMove(4500))
    }

    @Test
    fun aWiderGapTakesLongerToComeRound() {
        val narrow = timeline(MarqueeRepeat.LOOP)
        val wide = MarqueeTimeline(MarqueeRepeat.LOOP, MarqueeSpec.FOREVER, 100f, 500f, 0.1f, 1000, 500)
        assertEquals(0f, narrow.offsetAt(4200), 0.01f)
        assertEquals(320f, wide.offsetAt(4200), 0.01f)
    }
}
