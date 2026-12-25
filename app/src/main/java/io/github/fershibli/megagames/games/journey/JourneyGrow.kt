package io.github.fershibli.megagames.games.journey

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.CenteredCard
import io.github.fershibli.megagames.ui.components.DialogTitle
import io.github.fershibli.megagames.ui.components.MoreBelow
import io.github.fershibli.megagames.ui.theme.LocalPalette

/*
 * The growth card of the classic mode (backlog item 36): the points to spend on the five numbers
 * and the talent to choose. It shows by itself on a new level, and from the character sheet
 * whenever there is something left to spend. Nothing is saved until Done (or a tap outside the
 * card, which keeps what was chosen too); Undo gives back the points of this visit. Unlike the
 * simple level up, nothing has to be spent at once: what is left waits on the sheet, and a note
 * above Done says so.
 */

/** The sentence of a talent ("More life: +10%."). */
@Composable
internal fun talentText(t: Talent): String = stringResource(t.effect.text, t.amount)

/** The name of a talent: its branch and its step ("Guardian 1/3"). */
@Composable
internal fun talentName(t: Talent): String = stringResource(R.string.journey_talent_step, stringResource(t.branch.label), t.step, t.branch.steps.size)

/** The card. [levelUp] says it came by itself on a new level (the title says the level). */
@Composable
internal fun GrowCard(w: JourneyWorld, levelUp: Boolean, change: ((JourneyWorld) -> JourneyWorld) -> Unit, onClose: () -> Unit) {
    val p = LocalPalette.current
    val h = w.hero ?: return
    var pending by remember { mutableStateOf(Points()) }
    var chosen by remember { mutableStateOf<Talent?>(null) }
    val free = Journey.freePoints(h) - pending.total
    val done = {
        val add = pending
        val pick = chosen
        change { x -> Journey.grew(pick?.let { Journey.learn(Journey.spend(x, add), it) } ?: Journey.spend(x, add)) }
        onClose()
    }
    val scroll = rememberScrollState()
    CenteredCard(
        done, Modifier.testTag("journey-grow"), margin = 16.dp, maxWidth = 480.dp, corner = 24.dp,
        border = BorderStroke(if (p.strongOutlines) 3.dp else 2.dp, if (p.strongOutlines) p.outline else p.highlight),
    ) {
        Column {
            Box(Modifier.weight(1f, fill = false)) {
                Column(Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp).testTag("journey-grow-scroll").verticalScroll(scroll).padding(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Canvas(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)).background(p.surfaceAlt).padding(6.dp)) {
                            drawSprite(JourneySprites.hero(h.heroClass), 0f, 0f, size.width, size.height, p)
                        }
                        DialogTitle(
                            if (levelUp) stringResource(R.string.journey_grow_level, h.name, h.level) else stringResource(R.string.journey_grow_title),
                            Modifier.weight(1f).testTag("journey-grow-title"),
                        )
                    }

                    // The points: one row per number, with what a point adds and a big "+".
                    Text(
                        stringResource(R.string.journey_grow_points, free), Modifier.semantics { heading() }.testTag("journey-grow-free"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = p.text,
                    )
                    val now = Journey.maxStats(w, "hero")
                    val then = Journey.heroStats(h.copy(points = h.points + pending), w.worn, JourneyMode.CLASSIC)
                    for (s in Stat.entries) PointRow(s, pick(now, s), pick(then, s), free > 0) { pending = pending.plus(s) }
                    if (pending.total > 0) {
                        BigButton(stringResource(R.string.journey_points_undo), { pending = Points() }, Modifier.fillMaxWidth().testTag("journey-points-undo"), style = ButtonStyle.SECONDARY, compact = true)
                    }

                    // The talent: the next step of each branch, one to choose.
                    val next = Journey.nextTalents(h)
                    if (Journey.freeTalents(h) > 0) {
                        Text(
                            stringResource(R.string.journey_grow_talent), Modifier.padding(top = 6.dp).semantics { heading() },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = p.text,
                        )
                        for (t in next) TalentChoice(t, t == chosen) { chosen = if (chosen == t) null else t }
                    } else if (next.isEmpty()) {
                        Text(stringResource(R.string.journey_grow_all), style = MaterialTheme.typography.bodyLarge, color = p.textMuted)
                    }
                }
                MoreBelow(scroll.canScrollForward, Modifier.align(Alignment.BottomCenter), color = p.surface, tag = "journey-grow-more")
            }
            // Leaving points or the talent for later is allowed: the note says so right above Done,
            // and the sheet's "Points and talents" button opens this card again.
            val left = free > 0 || (Journey.freeTalents(h) > 0 && chosen == null)
            if (left) {
                Text(
                    stringResource(R.string.journey_grow_keep), Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 6.dp).testTag("journey-grow-keep"),
                    style = MaterialTheme.typography.bodyLarge, color = p.textMuted,
                )
            }
            BigButton(stringResource(R.string.done), done, Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 18.dp).testTag("journey-grow-done"))
        }
    }
}

private fun pick(s: Stats, stat: Stat): Int = when (stat) {
    Stat.HP -> s.hp
    Stat.MP -> s.mp
    Stat.ATK -> s.atk
    Stat.DEF -> s.def
    Stat.SPD -> s.spd
}

/** A number: its value now (and with the points of this visit), what a point adds, and "+". */
@Composable
private fun PointRow(s: Stat, now: Int, then: Int, can: Boolean, add: () -> Unit) {
    val p = LocalPalette.current
    val name = statName(s)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surfaceAlt)
            .then(if (p.strongOutlines) Modifier.border(2.dp, p.outline, RoundedCornerShape(12.dp)) else Modifier)
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp).testTag("journey-point-row-${s.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            if (then != now) {
                GearChangeLine(StatChange(s, now, then))
            } else {
                Text(stringResource(R.string.journey_sheet_stat, name, now), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text)
            }
            Text(stringResource(R.string.journey_grow_each, s.point), style = MaterialTheme.typography.bodyLarge, color = p.textMuted)
        }
        val description = stringResource(R.string.journey_point_add, name)
        BigButton(
            "+", add, Modifier.sizeIn(minWidth = 64.dp, minHeight = 56.dp).semantics { contentDescription = description }.testTag("journey-point-${s.name.lowercase()}"),
            enabled = can, compact = true, bigText = true,
        )
    }
}

/** A talent that can be learned now: its name and sentence; a tap chooses it (a second tap lets go). */
@Composable
private fun TalentChoice(t: Talent, chosen: Boolean, onTap: () -> Unit) {
    val p = LocalPalette.current
    val name = talentName(t)
    val text = talentText(t)
    Column(
        Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp).clip(RoundedCornerShape(14.dp))
            .background(if (chosen) p.primary.copy(alpha = 0.18f) else p.surfaceAlt)
            .border(BorderStroke(if (chosen) 3.dp else if (p.strongOutlines) 2.dp else 1.dp, if (chosen) p.primary else p.outline), RoundedCornerShape(14.dp))
            .clickable(onClick = onTap)
            .semantics(mergeDescendants = true) { role = Role.RadioButton; selected = chosen; contentDescription = "$name. $text" }
            .padding(12.dp).testTag("journey-talent-${t.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text((if (chosen) "✓ " else "") + name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = p.text)
    }
}
