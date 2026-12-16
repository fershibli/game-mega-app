package io.github.fershibli.megagames.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.ui.theme.LocalGameLanguage
import io.github.fershibli.megagames.ui.theme.LocalSettings
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong
import kotlinx.coroutines.delay

/** How a marquee starts over once the text has scrolled to its end. */
enum class MarqueeRepeat {
    /** Keeps going in the same direction: a copy of the text follows after [MarqueeSpec.gap]. */
    LOOP,

    /** Rests at the end, then scrolls back the other way to the beginning. */
    BOUNCE,

    /** Rests at the end, then shows the beginning again at once, without scrolling back. */
    RESTART,
}

/** What makes a marquee move. */
enum class MarqueeStart {
    /** As soon as the text is on screen. */
    ALWAYS,

    /** When the person touches the text (touches still reach the button underneath). */
    ON_PRESS,

    /** Only while the caller passes `playing = true`. */
    MANUAL,
}

/** What a long text does when movement is off in the settings, since it cannot scroll then. */
enum class MarqueeStill {
    /** Breaks onto as many lines as it needs, so all of it can be read. */
    WRAP,

    /** Stays on its lines and ends with "...". */
    ELLIPSIS,

    /**
     * Stays on one line ending with "..." and scrolls only when the person asks for it: on a touch
     * ([MarqueeStart.ON_PRESS]) or when the caller plays it because of a gesture ([MarqueeStart.MANUAL]).
     * With [MarqueeStart.ALWAYS] it never moves.
     */
    ON_REQUEST,
}

/** What a long text shows while it is not moving. */
enum class MarqueeRest {
    /** The beginning of the text, softly faded where it goes out of view. */
    FADE,

    /** The beginning of the text on one line ending with "...", the usual sign that there is more. */
    ELLIPSIS,
}

/**
 * Everything a [MarqueeText] can be tuned with. Times are in milliseconds and, like the speed,
 * follow the Pace and Motion settings when [followsSettings] is on (slower when calm or gentle).
 */
@Immutable
data class MarqueeSpec(
    val repeat: MarqueeRepeat = MarqueeRepeat.LOOP,
    /** How many times it scrolls before stopping at the beginning; [FOREVER] never stops. */
    val cycles: Int = FOREVER,
    /** Distance the text moves each second. */
    val speedPerSecond: Dp = 30.dp,
    /** Space between the end of the text and the start of its copy, for [MarqueeRepeat.LOOP]. */
    val gap: Dp = 48.dp,
    /** Time the beginning is shown before the first scroll, to read the first words. */
    val startDelayMillis: Long = 1500,
    /** Rest at the beginning between scrolls and, for BOUNCE and RESTART, at the end too. */
    val edgePauseMillis: Long = 2000,
    val start: MarqueeStart = MarqueeStart.ALWAYS,
    val still: MarqueeStill = MarqueeStill.WRAP,
    /** What the text shows between scrolls (before the first, after the last). */
    val rest: MarqueeRest = MarqueeRest.FADE,
    /** Width of the soft fade at the edges where the text goes in and out; 0 for a hard edge. */
    val fadeEdge: Dp = 16.dp,
    /** Follow the Motion and Pace settings; off, it always moves at [speedPerSecond]. */
    val followsSettings: Boolean = true,
) {
    init {
        require(cycles > 0) { "cycles must be positive" }
    }

    companion object {
        const val FOREVER = Int.MAX_VALUE

        /** Titles and buttons in dialogs: a slow loop that never jumps back. */
        val Dialog = MarqueeSpec()

        /**
         * Game names on the home screen: one pass, played by the screen (a tap and hold or the
         * automatic turns). The name keeps its "..." until it starts, then slides away while its
         * beginning comes back from the other side, so it ends where it began without a jump back.
         * With movement off it still scrolls when held, since the person asked for it.
         */
        val GameName = MarqueeSpec(
            repeat = MarqueeRepeat.LOOP,
            cycles = 1,
            speedPerSecond = 36.dp,
            gap = 40.dp,
            startDelayMillis = 800,
            start = MarqueeStart.MANUAL,
            still = MarqueeStill.ON_REQUEST,
            rest = MarqueeRest.ELLIPSIS,
            fadeEdge = 14.dp,
        )
    }
}

/**
 * What texts that do not fit do inside this part of the screen: [SHRINK] makes the letters
 * smaller (the app's buttons), [MARQUEE] keeps the chosen size and scrolls (dialogs).
 */
enum class LongText { SHRINK, MARQUEE }

val LocalLongText = staticCompositionLocalOf { LongText.SHRINK }

/** Set on a text that is scrolling, so tests can tell a marquee from a text that fits. */
val MarqueeKey = SemanticsPropertyKey<Boolean>("Marquee")

/**
 * A text that is drawn as usual when it fits in [maxLines] (without breaking a word in the
 * middle) and otherwise becomes one line that scrolls, as described by [spec]. A text that fits
 * costs nothing more than a plain [Text]; a scrolling one only redraws, it never measures again.
 * A long text always starts at the start edge, so it does not move sideways when it begins to
 * scroll; [textAlign] places a text that fits.
 */
@Composable
fun MarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
    spec: MarqueeSpec = MarqueeSpec.Dialog,
    /** For [MarqueeStart.MANUAL]; with the other starts, false pauses it at the beginning. */
    playing: Boolean = true,
    /** Called when the last of [MarqueeSpec.cycles] ends. */
    onFinished: () -> Unit = {},
    /** Told whether the text is too long for its place (true) or fits (false), when that changes. */
    onOverflow: ((Boolean) -> Unit)? = null,
) {
    val language = LocalGameLanguage.current
    val locale = remember(language) { language.tag?.let(Locale::forLanguageTag) ?: Locale.getDefault() }
    val measurer = rememberTextMeasurer()
    val alignment = when (textAlign) {
        TextAlign.Center -> Alignment.TopCenter
        TextAlign.End, TextAlign.Right -> Alignment.TopEnd
        else -> Alignment.TopStart
    }
    BoxWithConstraints(modifier, contentAlignment = alignment) {
        val bounded = constraints.hasBoundedWidth
        val width = constraints.maxWidth
        val oneLine = remember(text, style, measurer) { measurer.measure(text, style, softWrap = false, maxLines = 1) }
        val fits = remember(oneLine, width, bounded, maxLines, locale) {
            when {
                !bounded || oneLine.size.width <= width -> true
                maxLines <= 1 -> false
                else -> fitsOnLines(
                    measurer.measure(text, style, maxLines = maxLines, constraints = Constraints(maxWidth = width)),
                    text,
                    locale,
                )
            }
        }
        if (onOverflow != null) {
            val report by rememberUpdatedState(onOverflow)
            LaunchedEffect(fits) { report(!fits) }
        }
        val motion = if (spec.followsSettings) LocalSettings.current.motion else Motion.FULL
        val still = motion == Motion.NONE &&
            (spec.still != MarqueeStill.ON_REQUEST || spec.start == MarqueeStart.ALWAYS)
        when {
            fits -> Text(text, color = color, style = style, textAlign = textAlign, maxLines = maxLines)
            still && spec.still == MarqueeStill.WRAP ->
                Text(text, color = color, style = style, textAlign = textAlign)
            still ->
                Text(text, color = color, style = style, textAlign = textAlign, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
            else -> LongLine(text, style, color, oneLine.size.width, width, spec, motion, playing, onFinished)
        }
    }
}

/**
 * A text too long for its place that may scroll. It tracks what starts and ends a run (a touch,
 * [playing], the last cycle) and, between runs, shows the beginning as [MarqueeSpec.rest] says.
 */
@Composable
private fun LongLine(
    text: String,
    style: TextStyle,
    color: Color,
    textWidth: Int,
    boxWidth: Int,
    spec: MarqueeSpec,
    motion: Motion,
    playing: Boolean,
    onFinished: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    // A run that ended stays ended until the caller stops and plays again (MANUAL) or the text changes.
    var ended by remember(text, spec, playing) { mutableStateOf(false) }
    val running = playing && !ended && (spec.start != MarqueeStart.ON_PRESS || pressed)
    val finished by rememberUpdatedState(onFinished)
    val onPress = if (spec.start == MarqueeStart.ON_PRESS) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
            }
        }
    } else {
        Modifier
    }
    // Ellipsis at rest under movement off too: then it only moves when asked (MarqueeStill.ON_REQUEST).
    val restWithEllipsis = spec.rest == MarqueeRest.ELLIPSIS || motion == Motion.NONE
    if (!running && restWithEllipsis) {
        Text(
            text,
            Modifier.fillMaxWidth().then(onPress),
            color = color,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    } else {
        MovingLine(text, style, color, textWidth, boxWidth, spec, motion, running, onPress) {
            pressed = false
            if (spec.start != MarqueeStart.ON_PRESS) ended = true
            finished()
        }
    }
}

/** True when [layout] shows all of [text] and every line ends where a line may end. */
internal fun fitsOnLines(layout: TextLayoutResult, text: String, locale: Locale): Boolean {
    // Not hasVisualOverflow: its width part can be set by a fraction of a pixel on a text that fits.
    if (layout.multiParagraph.didExceedMaxLines || layout.didOverflowHeight) return false
    val breaks = BreakIterator.getLineInstance(locale)
    breaks.setText(text)
    for (line in 0 until layout.lineCount - 1) {
        val end = layout.getLineEnd(line)
        if (end in 1 until text.length && !breaks.isBoundary(end)) return false
    }
    return true
}

@Composable
private fun MovingLine(
    text: String,
    style: TextStyle,
    color: Color,
    textWidth: Int,
    boxWidth: Int,
    spec: MarqueeSpec,
    motion: Motion,
    running: Boolean,
    /** Goes on the moving line itself (the touch that starts an ON_PRESS marquee). */
    modifier: Modifier,
    onEnd: () -> Unit,
) {
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Moves toward the start: left in left-to-right languages, right in Arabic.
    val sign = if (rtl) 1f else -1f
    val slow = if (spec.followsSettings) LocalSettings.current.pace.factor * max(motion.duration, 1f) else 1f
    val pause = if (spec.followsSettings) LocalSettings.current.pace.factor else 1f
    val gap = with(density) { spec.gap.toPx() }
    val fade = with(density) { spec.fadeEdge.toPx() }
    val timeline = remember(spec, textWidth, boxWidth, gap, slow, pause, density) {
        MarqueeTimeline(
            repeat = spec.repeat,
            cycles = spec.cycles,
            overflow = (textWidth - boxWidth).toFloat(),
            loopDistance = textWidth + gap,
            pxPerMilli = with(density) { spec.speedPerSecond.toPx() } / 1000f / slow,
            startDelay = (spec.startDelayMillis * pause).roundToLong(),
            pause = (spec.edgePauseMillis * pause).roundToLong(),
        )
    }
    val offset = remember { mutableFloatStateOf(0f) }
    val end by rememberUpdatedState(onEnd)
    LaunchedEffect(timeline, running, sign) {
        offset.floatValue = 0f
        if (!running) return@LaunchedEffect
        // A marquee that never ends is an infinite animation, which tests and the system may pause.
        val forever = timeline.end == Long.MAX_VALUE
        suspend fun frame() = if (forever) withInfiniteAnimationFrameMillis { it } else withFrameMillis { it }
        val begin = frame()
        while (true) {
            val now = frame() - begin
            offset.floatValue = sign * timeline.offsetAt(now)
            if (now >= timeline.end) {
                end()
                break
            }
            val next = timeline.nextMove(now)
            if (next > now) delay(next - now)
        }
    }
    val loop = spec.repeat == MarqueeRepeat.LOOP
    Layout(
        content = {
            Text(
                text,
                Modifier
                    .graphicsLayer { translationX = offset.floatValue }
                    .then(
                        if (loop) {
                            Modifier.drawWithContent {
                                drawContent()
                                translate(left = -sign * timeline.loopDistance) { this@drawWithContent.drawContent() }
                            }
                        } else {
                            Modifier
                        },
                    ),
                color = color,
                style = style,
                maxLines = 1,
                softWrap = false,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .semantics { this[MarqueeKey] = true }
            .then(modifier)
            .then(if (fade > 0f) Modifier.fadeEdges(fade, offset, timeline, loop) else Modifier),
    ) { measurables, constraints ->
        val line = measurables.first().measure(Constraints(maxHeight = constraints.maxHeight))
        layout(constraints.maxWidth, line.height) { line.placeRelative(0, 0) }
    }
}

/** Softly hides the text where it goes in and out, only on the sides that have text hidden. */
private fun Modifier.fadeEdges(fade: Float, offset: FloatState, timeline: MarqueeTimeline, loop: Boolean): Modifier =
    this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            val w = size.width
            val toLeft = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = 0f, endX = fade)
            val toRight = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = w - fade, endX = w)
            val edge = Size(fade, size.height)
            onDrawWithContent {
                drawContent()
                val moved = abs(offset.floatValue)
                var startAmount = (moved / fade).coerceIn(0f, 1f)
                if (loop) startAmount = minOf(startAmount, ((timeline.loopDistance - moved) / fade).coerceIn(0f, 1f))
                val endAmount = if (loop) 1f else ((timeline.overflow - moved) / fade).coerceIn(0f, 1f)
                val (leftAmount, rightAmount) = if (layoutDirection == LayoutDirection.Rtl) endAmount to startAmount else startAmount to endAmount
                if (leftAmount > 0f) drawRect(toLeft, Offset.Zero, edge, alpha = leftAmount, blendMode = BlendMode.DstOut)
                if (rightAmount > 0f) drawRect(toRight, Offset(w - fade, 0f), edge, alpha = rightAmount, blendMode = BlendMode.DstOut)
            }
        }

/**
 * Where a marquee is at each moment, in pixels moved from the beginning (always 0 or more).
 * One cycle scrolls (and, for BOUNCE and RESTART, rests at the end); cycles are separated by a
 * rest at the beginning. Kept apart from Compose so it can be tested on its own.
 */
internal class MarqueeTimeline(
    val repeat: MarqueeRepeat,
    val cycles: Int,
    /** How far the text sticks out of its box. */
    val overflow: Float,
    /** Text width plus the gap: how far a LOOP moves before its copy takes the text's place. */
    val loopDistance: Float,
    val pxPerMilli: Float,
    val startDelay: Long,
    val pause: Long,
) {
    private val distance = if (repeat == MarqueeRepeat.LOOP) loopDistance else overflow
    private val travel = max(1L, (distance / pxPerMilli).roundToLong())
    private val cycle = when (repeat) {
        MarqueeRepeat.LOOP -> travel
        MarqueeRepeat.BOUNCE -> travel + pause + travel
        MarqueeRepeat.RESTART -> travel + pause
    }
    private val period = cycle + pause

    /** When the last cycle is over, back at the beginning; [Long.MAX_VALUE] when it never ends. */
    val end: Long = if (cycles == MarqueeSpec.FOREVER) Long.MAX_VALUE else startDelay + cycles * period - pause

    fun offsetAt(millis: Long): Float {
        if (millis < startDelay || millis >= end) return 0f
        val local = (millis - startDelay) % period
        if (local >= cycle) return 0f
        return when (repeat) {
            MarqueeRepeat.LOOP -> distance * local / travel
            MarqueeRepeat.BOUNCE -> when {
                local < travel -> distance * local / travel
                local < travel + pause -> distance
                else -> distance * (1f - (local - travel - pause).toFloat() / travel)
            }
            MarqueeRepeat.RESTART -> if (local < travel) distance * local / travel else distance
        }
    }

    /** The next moment the text moves (or jumps), so the animation can sleep through rests. */
    fun nextMove(millis: Long): Long {
        if (millis >= end) return Long.MAX_VALUE
        if (millis < startDelay) return startDelay
        val local = (millis - startDelay) % period
        val base = millis - local
        val next = when {
            local >= cycle -> base + period
            repeat == MarqueeRepeat.BOUNCE && local >= travel && local < travel + pause -> base + travel + pause
            repeat == MarqueeRepeat.RESTART && local >= travel -> base + cycle
            else -> millis
        }
        return minOf(next, end)
    }
}
