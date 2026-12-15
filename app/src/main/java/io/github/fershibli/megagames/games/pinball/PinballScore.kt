package io.github.fershibli.megagames.games.pinball

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.drawFitted
import io.github.fershibli.megagames.ui.art.pixelArt
import kotlin.math.roundToInt

/** Everything the panel over the table tells. The previous record itself is never shown, only that it was passed. */
data class ScoreInfo(
    val score: Int,
    val balls: Int,
    /** The score is above the previous record: the trophy shows. */
    val newBest: Boolean,
    val double: Boolean,
)

private val PANEL_BACK = Color(0xFF1A1030)
private val PANEL_EDGE = Color(0xFFFFB300)
private val PANEL_INK = Color(0xFFFFD54F)
/** The news strip under the panel: a fairground magenta with white letters, so it never reads as the score. */
private val NEWS_BACK = Color(0xFF8E1F63)
private val NEWS_INK = Color.White

/** Groups the digits by three with a narrow no-break space (the same in every language): 9 876 543. */
fun groupDigits(n: Int): String {
    val digits = n.toString()
    val sign = if (digits.startsWith("-")) "-" else ""
    val body = digits.removePrefix("-")
    return sign + body.reversed().chunked(3).joinToString(" ").reversed()
}

private val numberStyle: TextStyle
    @Composable get() = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = PANEL_INK)

/** The height of one line of the panel: it depends on the text size setting only, never on the numbers. */
@Composable
private fun lineHeight(style: TextStyle): Dp = with(LocalDensity.current) { style.lineHeight.toDp() }

/** One line of text that never wraps and never grows: it shrinks to fit down to a floor size. */
@Composable
private fun FitText(text: String, modifier: Modifier = Modifier, style: TextStyle = numberStyle, align: TextAlign = TextAlign.Center) {
    BasicText(
        text, modifier, style = style.copy(textAlign = align), maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
    )
}

/**
 * The score as a lit panel, like the board over a real table. Its height depends only on the text
 * size setting: the rows have a fixed height and the text in them shrinks instead of wrapping, so the
 * table below it never changes size while playing.
 */
@Composable
fun ScorePanel(info: ScoreInfo, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val line = lineHeight(numberStyle)
    Column(
        modifier.fillMaxWidth().clip(shape).background(PANEL_BACK).border(3.dp, PANEL_EDGE, shape).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PanelRows(info, line)
    }
}

/**
 * One line, no words: a star and the points, then the "×2" and trophy spots (kept free, so nothing
 * moves when they appear) and a ball and the balls left. Each icon with its number is one node for a
 * screen reader ("Points: 9 876 543", "Double points", "New best", "Balls left: 3"), read left to right.
 */
@Composable
private fun PanelRows(info: ScoreInfo, line: Dp) {
    val icon = line * 0.9f
    val points = stringResource(R.string.pinball_points, groupDigits(info.score))
    val balls = stringResource(R.string.pinball_balls, info.balls)
    Row(Modifier.fillMaxWidth().height(line), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.weight(1f).testTag("pinball-points").clearAndSetSemantics { contentDescription = points },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PixelIcon(StarArt, icon)
            FitText(groupDigits(info.score), Modifier.weight(1f), align = TextAlign.Start)
        }
        DoubleSlot(info.double, icon)
        TrophySlot(info.newBest, icon)
        Row(
            Modifier.testTag("pinball-balls").clearAndSetSemantics { contentDescription = balls },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PixelIcon(BallArt, icon)
            BasicText(info.balls.toString(), style = numberStyle, maxLines = 1)
        }
    }
}

/** The trophy, in a spot kept free so the points never move when it appears; announced politely once. */
@Composable
private fun TrophySlot(show: Boolean, size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (show) {
            val description = stringResource(R.string.pinball_trophy)
            PixelIcon(
                TrophyArt, size,
                Modifier.testTag("pinball-trophy").semantics {
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                },
            )
        }
    }
}

/** "×2" while the points count double, in a spot kept free. */
@Composable
private fun DoubleSlot(show: Boolean, size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (show) {
            val description = stringResource(R.string.pinball_double)
            Box(
                Modifier.fillMaxSize().testTag("pinball-double").clip(RoundedCornerShape(50)).background(PANEL_INK).padding(horizontal = 3.dp)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                FitText("×2", style = numberStyle.copy(color = PANEL_BACK))
            }
        }
    }
}

/**
 * The strip under the score panel. It shows the table's news (all the stars lit, the lanes, the
 * targets), which used to sit in the middle of the table over the ball that keeps rolling, and,
 * while the ball waits on the plunger, the launch strength as a bar that grows from green to red.
 * Its room is always kept, two lines tall, so the table never changes size when something comes or
 * goes; with nothing to show it stays empty. The words shrink to fit instead of growing past it.
 */
@Composable
fun NewsStrip(text: String?, modifier: Modifier = Modifier, strength: Float? = null) {
    val style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = NEWS_INK, textAlign = TextAlign.Center)
    val shape = RoundedCornerShape(12.dp)
    val padding = 6.dp
    Box(modifier.fillMaxWidth().height(lineHeight(style) * 2 + padding * 2), contentAlignment = Alignment.Center) {
        when {
            text != null -> Box(
                Modifier.fillMaxSize().testTag("pinball-news").clip(shape).background(NEWS_BACK).border(2.dp, PANEL_EDGE, shape)
                    .padding(horizontal = 10.dp, vertical = padding)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text, style = style, maxLines = 2,
                    autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
                )
            }
            strength != null -> StrengthBar(strength, shape, style)
        }
    }
}

/** Green for a soft shot, through yellow and orange, to red for the strongest one. */
fun strengthColor(strength: Float): Color = Color.hsv(120f * (1f - strength.coerceIn(0f, 1f)), 0.85f, 0.9f)

/**
 * The launch strength: a bar on the scoreboard's dark background that fills from the left as the
 * Launch button is held. The length tells the strength too, so the colour is never the only hint.
 */
@Composable
private fun StrengthBar(strength: Float, shape: RoundedCornerShape, style: TextStyle) {
    val value = strength.coerceIn(0f, 1f)
    val description = stringResource(R.string.pinball_strength_description, (value * 100).roundToInt())
    Box(
        Modifier.fillMaxSize().testTag("pinball-strength").clip(shape).background(PANEL_BACK).border(2.dp, PANEL_EDGE, shape)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(value).background(strengthColor(value)))
        BasicText(
            stringResource(R.string.pinball_strength), Modifier.align(Alignment.Center).padding(horizontal = 10.dp),
            style = style.copy(color = NEWS_INK, shadow = Shadow(Color.Black, Offset(0f, 2f), 4f)), maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
        )
    }
}

@Composable
private fun PixelIcon(art: PixelArt, size: Dp, modifier: Modifier = Modifier, alpha: Float = 1f) {
    Canvas(modifier.size(size)) { drawFitted(art, alpha) }
}

private val TrophyArt = pixelArt(
    "A=FFC107 H=FFF1A8 D=C77800",
    ".AAAAAAAAA.",
    "DAAHAAAAAAD",
    "D.AHAAAAA.D",
    "D.AHAAAAA.D",
    ".DDAAAAADD.",
    "...DAAAD...",
    ".....A.....",
    ".....A.....",
    "....AAA....",
    "...AAAAA...",
    "...DDDDD...",
)

private val StarArt = pixelArt(
    "Y=FFD54F D=E0A100",
    "....Y....",
    "....Y....",
    "...YYY...",
    "YYYYYYYYY",
    ".YYYYYYY.",
    "..YYYYY..",
    "..YYYYY..",
    ".YYY.YYY.",
    ".YD...DY.",
)

private val BallArt = pixelArt(
    "s=D5DBE3 w=FFFFFF d=7B8794",
    "..sssss..",
    ".swwsssd.",
    "swwsssssd",
    "swsssssdd",
    "sssssssdd",
    "sssssssdd",
    "sssssdddd",
    ".sddddddd",
    "..ddddd..",
)
