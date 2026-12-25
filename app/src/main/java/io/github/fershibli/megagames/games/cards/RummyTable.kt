package io.github.fershibli.megagames.games.cards

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.ui.art.drawCard
import io.github.fershibli.megagames.ui.art.drawCardBack
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.spec

/*
 * The table of the rummy games of the canasta family (Buraco, Tranca and Canastra): the score bar, the deck and
 * pile, the games laid on the table and the cards in hand. Each game keeps its own rules and passes
 * them in (what a game on the table is worth, the note under each score).
 */

/** Gold border and label of a clean canasta. */
val CleanCanastaColor = Color(0xFFE8B923)

/** Silver border and label of a dirty canasta. */
val DirtyCanastaColor = Color(0xFFC0C0C0)

/** How one game on the table is shown: the wild cards to mark, whether it is a canasta and a clean one, and what it is worth. */
data class MeldLook(val wilds: List<Card>, val canasta: Boolean, val clean: Boolean, val points: Int)

/** Names of the seats: you and the computers (by where they sit), or "Player 1"... taking turns. */
@Composable
fun rummySeatNames(players: Int, partners: Boolean, together: Boolean): List<String> = when {
    together -> List(players) { stringResource(R.string.player_number, it + 1) }
    players == 2 -> listOf(stringResource(R.string.buraco_seat_you), stringResource(R.string.buraco_computer))
    // Three, six, or four each alone (no partner across): you and the others by number, counterclockwise.
    players != 4 || !partners -> listOf(stringResource(R.string.buraco_seat_you)) + (2..players).map { stringResource(R.string.player_number, it) }
    else -> listOf(
        stringResource(R.string.buraco_seat_you), stringResource(R.string.buraco_seat_right),
        stringResource(R.string.buraco_seat_partner), stringResource(R.string.buraco_seat_left),
    )
}

/**
 * The running score of each side, with a [note] under it (such as [mortoNote]). Each score counts up or down to its new value as points are added. With more than two
 * sides (up to four, or three pairs at a full table of six) every side gets an equal column, its
 * symbols above its name, so the whole table fits across the screen. The bar is tagged
 * "[tag]-scores" and each score "[tag]-score-<side>".
 */
@Composable
fun RummySideScores(
    sides: Int,
    mySide: Int,
    seatsOf: (Int) -> List<Int>,
    points: (Int) -> Int,
    note: @Composable (Int) -> String,
    sideName: (Int) -> String,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val motion = currentMotion
    val shape = RoundedCornerShape(14.dp)
    val compact = sides > 2
    Row(
        modifier.fillMaxWidth().clip(shape).background(p.surface).padding(horizontal = if (compact) 6.dp else 12.dp, vertical = 6.dp).testTag("$tag-scores"),
        horizontalArrangement = if (compact) Arrangement.spacedBy(4.dp) else Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        for (side in List(sides) { (mySide + it) % sides }) {
            val shown by animateIntAsState(points(side), motion.spec(700), label = "$tag-score")
            Column(if (compact) Modifier.weight(1f) else Modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                if (compact) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { for (seat in seatsOf(side)) SeatMark(seat, size = 14.dp) }
                    Text(
                        sideName(side), color = p.text, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        // The symbols of the seats on this side.
                        for (seat in seatsOf(side)) SeatMark(seat, size = 16.dp)
                        Text(sideName(side), color = p.text, style = MaterialTheme.typography.titleSmall)
                    }
                }
                Text(
                    "$shown", Modifier.testTag("$tag-score-$side"), color = if (side == mySide) p.primary else p.danger,
                    style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                )
                Text(
                    note(side),
                    color = p.textMuted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    maxLines = if (compact) 2 else 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Whether a side picked up its morto, or what it still loses for it. */
@Composable
fun mortoNote(took: Boolean, penalty: Int): String =
    if (took) stringResource(R.string.buraco_morto_taken) else stringResource(R.string.buraco_no_morto, -penalty)

/** The back of a card in hand (while the phone is being passed). */
@Composable
fun RummyCardBack(width: Dp, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Canvas(modifier.size(width, width * 1.42f)) { drawCardBack(Offset.Zero, size, p) }
}

/** A white title over the felt. */
@Composable
fun RummyLabel(text: String) {
    Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

/** A card in hand, raised when [selected]; every 2 and joker carries the wild mark. */
@Composable
fun RummyCard(card: Card, width: Dp, selected: Boolean, french: Boolean, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val measurer = rememberTextMeasurer()
    Canvas(modifier.size(width, width * 1.42f)) {
        drawCard(card, Offset.Zero, size, p, measurer, selected = selected, french = french, wildMark = card.rank == 2 || card.isJoker)
    }
}

/** A pile of cards (deck, discard pile, mortos) with its name under it; it glows while it can be tapped. */
@Composable
fun RummyPile(
    label: String,
    width: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    place: String? = null,
    draw: DrawScope.(Size, TextMeasurer) -> Unit,
) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .then(if (place != null) Modifier.tutorialSpot(place).testTag("pile-$place") else Modifier)
                .size(width, width * 1.42f)
                .clip(RoundedCornerShape(8.dp))
                .then(if (enabled) Modifier.border(3.dp, p.highlight, RoundedCornerShape(8.dp)) else Modifier)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
        ) {
            val measurer = rememberTextMeasurer()
            Canvas(Modifier.fillMaxSize()) { draw(size, measurer) }
        }
        Text(label, color = Color.White, style = MaterialTheme.typography.bodySmall)
    }
}

/**
 * Games on the table, each drawn as a fan of overlapping cards in the order they are kept, with what
 * it is worth under it ("Clean canasta • 245 pt", or just "15 pt"). [look] tells each game's wild
 * card, canasta and points; each game is the tutorial place "[place]:<index>".
 */
@Composable
fun RummyMelds(
    melds: List<List<Card>>,
    cardWidth: Dp,
    french: Boolean,
    onClick: ((Int) -> Unit)?,
    look: (List<Card>) -> MeldLook,
    place: String? = null,
) {
    val p = LocalPalette.current
    if (melds.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(cardWidth * 1.42f).border(2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp)))
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        melds.forEachIndexed { i, meld ->
            val l = look(meld)
            val step = cardWidth * 0.42f
            val width = cardWidth + step * (meld.size - 1)
            val measurer = rememberTextMeasurer()
            val border = when {
                l.canasta && l.clean -> CleanCanastaColor
                l.canasta -> DirtyCanastaColor
                onClick != null -> p.highlight
                else -> Color.Transparent
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .then(if (place != null) Modifier.tutorialSpot("$place:$i") else Modifier)
                        .clip(RoundedCornerShape(8.dp))
                        .border(if (l.canasta || onClick != null) 3.dp else 0.dp, border, RoundedCornerShape(8.dp))
                        .then(if (onClick != null) Modifier.clickable(role = Role.Button) { onClick(i) } else Modifier)
                        .padding(3.dp),
                ) {
                    Canvas(Modifier.size(width, cardWidth * 1.42f)) {
                        val stepPx = step.toPx()
                        val cw = cardWidth.toPx()
                        meld.forEachIndexed { k, c ->
                            drawCard(c, Offset(k * stepPx, 0f), Size(cw, cw * 1.42f), p, measurer, french = french, shadow = k == 0, wildMark = c in l.wilds)
                        }
                    }
                }
                val points = stringResource(R.string.buraco_meld_points, l.points)
                Text(
                    if (l.canasta) stringResource(if (l.clean) R.string.buraco_clean else R.string.buraco_dirty) + " • " + points else points,
                    color = if (l.canasta) border else Color.White, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
