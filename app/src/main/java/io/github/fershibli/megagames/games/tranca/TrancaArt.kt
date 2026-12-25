package io.github.fershibli.megagames.games.tranca

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.games.cards.Suit
import io.github.fershibli.megagames.ui.art.darker
import io.github.fershibli.megagames.ui.art.drawCard
import io.github.fershibli.megagames.ui.art.lighter
import io.github.fershibli.megagames.ui.theme.Palette

/**
 * A padlock of width [w] centred on [center]: the sign that a black 3 locks the pile. It is a
 * shape (shackle and body with a keyhole), so it never depends on color alone.
 */
fun DrawScope.drawPadlock(center: Offset, w: Float, p: Palette) {
    val body = Size(w, w * 0.78f)
    val bodyTop = Offset(center.x - body.width / 2, center.y - body.height * 0.25f)
    val shackleR = w * 0.3f
    val gold = Color(0xFFD4A21F)
    val outline = if (p.strongOutlines) Color.Black else gold.darker(0.45f)
    // A round badge of the card's face behind the lock, so the symbol under it doesn't show around it.
    val badge = Offset(center.x, center.y - w * 0.05f)
    drawCircle(p.cardFace, w * 0.72f, badge)
    drawCircle(outline, w * 0.72f, badge, style = Stroke(w * if (p.strongOutlines) 0.07f else 0.04f))
    // Shackle: an arch over the body.
    drawArc(
        outline, 180f, 180f, false, Offset(center.x - shackleR, bodyTop.y - shackleR * 1.1f), Size(shackleR * 2, shackleR * 2.2f),
        style = Stroke(w * 0.2f),
    )
    drawArc(
        gold.lighter(0.2f), 180f, 180f, false, Offset(center.x - shackleR, bodyTop.y - shackleR * 1.1f), Size(shackleR * 2, shackleR * 2.2f),
        style = Stroke(w * 0.11f),
    )
    drawRoundRect(Brush.verticalGradient(listOf(gold.lighter(0.15f), gold.darker(0.15f)), bodyTop.y, bodyTop.y + body.height), bodyTop, body, CornerRadius(w * 0.14f))
    drawRoundRect(outline, bodyTop, body, CornerRadius(w * 0.14f), style = Stroke(w * if (p.strongOutlines) 0.09f else 0.06f))
    // Keyhole.
    val hole = Offset(center.x, bodyTop.y + body.height * 0.42f)
    drawCircle(outline, w * 0.1f, hole)
    drawRect(outline, Offset(hole.x - w * 0.045f, hole.y), Size(w * 0.09f, body.height * 0.3f))
}

/**
 * The home-screen picture of Tranca: a set of three 8s laid on the felt and, beside it, the pile
 * locked by a black 3 with its padlock. It fits any proportion: the cards are sized from the
 * smaller side and centred.
 */
fun trancaThumbnail(scope: DrawScope, p: Palette, m: TextMeasurer) = with(scope) {
    drawRect(Brush.radialGradient(listOf(p.felt.lighter(0.14f), p.feltDark.darker(0.25f)), center, size.maxDimension * 0.8f))
    val cw = minOf(size.width * 0.25f, size.height * 0.6f / 1.42f)
    val ch = cw * 1.42f
    val top = (size.height - ch) / 2
    // Both groups take about 3.6 card widths, the turn of the first card included: centre them across.
    val left = (size.width - cw * 3.6f) / 2 + cw * 0.25f
    // The set, fanned a little, each card turning on its own bottom corner.
    val set = listOf(Card(Suit.HEARTS, 8), Card(Suit.CLUBS, 8), Card(Suit.DIAMONDS, 8))
    set.forEachIndexed { i, c ->
        val x = left + cw * 0.1f + i * cw * 0.42f
        rotate(-10f + i * 10f, Offset(x + cw / 2, top + ch)) { drawCard(c, Offset(x, top), Size(cw, ch), p, m) }
    }
    // The pile, a black 3 on top, locked.
    val pileLeft = left + cw * 2.15f
    drawCard(Card(Suit.DIAMONDS, 12), Offset(pileLeft + cw * 0.1f, top - ch * 0.04f), Size(cw, ch), p, m)
    drawCard(Card(Suit.SPADES, 3), Offset(pileLeft, top), Size(cw, ch), p, m)
    drawPadlock(Offset(pileLeft + cw / 2, top + ch * 0.64f), cw * 0.46f, p)
}
