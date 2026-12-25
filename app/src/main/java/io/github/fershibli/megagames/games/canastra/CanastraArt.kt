package io.github.fershibli.megagames.games.canastra

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.CleanCanastaColor
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.ui.art.darker
import io.github.fershibli.megagames.ui.art.drawCard
import io.github.fershibli.megagames.ui.art.lighter
import io.github.fershibli.megagames.ui.theme.Palette
import kotlin.math.cos
import kotlin.math.sin

/** A snowflake of width [w] centred on [center]: the sign of a frozen pile, told by its shape and not by color alone. */
fun DrawScope.drawSnowflake(center: Offset, w: Float, p: Palette) {
    val ice = Color(0xFF2B7FB8)
    val outline = if (p.strongOutlines) Color.Black else ice.darker(0.3f)
    drawCircle(p.cardFace, w * 0.72f, center)
    drawCircle(outline, w * 0.72f, center, style = Stroke(w * if (p.strongOutlines) 0.07f else 0.04f))
    val arm = w * 0.54f
    val stroke = w * 0.09f
    fun at(angle: Double, r: Float, from: Offset = center) = from + Offset((cos(angle) * r).toFloat(), (sin(angle) * r).toFloat())
    for (k in 0 until 6) {
        val angle = Math.PI / 3 * k + Math.PI / 6
        drawLine(outline, center, at(angle, arm), stroke, StrokeCap.Round)
        // Two small branches on each arm.
        val fork = at(angle, arm * 0.58f)
        for (side in listOf(-1, 1)) drawLine(outline, fork, at(angle + side * Math.PI / 4, arm * 0.36f, fork), stroke * 0.8f, StrokeCap.Round)
    }
}

/**
 * The home-screen picture of Canastra: a clean canasta, seven hearts from 4 to 10 fanned on the felt
 * inside the gold frame it gets on the table. It fits any proportion, centred.
 */
fun canastraThumbnail(scope: DrawScope, p: Palette, m: TextMeasurer) = with(scope) {
    drawRect(Brush.radialGradient(listOf(p.felt.lighter(0.14f), p.feltDark.darker(0.25f)), center, size.maxDimension * 0.8f))
    val cw = minOf(size.width * 0.27f, size.height * 0.56f / 1.42f)
    val ch = cw * 1.42f
    val ranks = 4..10
    val step = cw * 0.31f
    val left = (size.width - (cw + step * (ranks.count() - 1))) / 2
    val top = (size.height - ch) / 2
    val pad = cw * 0.17f
    val frame = Offset(left - pad, top - pad * 1.5f)
    val frameSize = Size(size.width - (left - pad) * 2, ch + pad * 3f)
    drawRoundRect(p.feltDark.darker(0.2f), frame, frameSize, CornerRadius(cw * 0.16f))
    drawRoundRect(if (p.strongOutlines) Color.White else CleanCanastaColor, frame, frameSize, CornerRadius(cw * 0.16f), style = Stroke(cw * 0.07f))
    ranks.forEachIndexed { i, rank ->
        val x = left + i * step
        // A light fan: the outer cards lean out and sit a little lower.
        val lean = i - 3
        val y = top + ch * 0.008f * lean * lean
        rotate(lean * 1.6f, Offset(x + cw / 2, y + ch)) { drawCard(Card(Suit.HEARTS, rank), Offset(x, y), Size(cw, ch), p, m) }
    }
}
