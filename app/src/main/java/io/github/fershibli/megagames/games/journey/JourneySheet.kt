package io.github.fershibli.megagames.games.journey

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.ui.components.AppDialog
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.DialogTitle
import io.github.fershibli.megagames.ui.theme.LocalPalette

/*
 * The character sheet of the simple mode (backlog item 35): tapping the hero or a friend shows
 * the big picture, the story, the gear, the five numbers with what each does, and the spells.
 * It only reads the world; nothing is saved.
 */

/** The light tile behind a school's picture, in every colour mode (it carries no meaning, the picture does). */
private val SCHOOL_TILE = Color(0xFFF3EEE4)

/** The name of a number, as the sheet and the shop write it. */
@Composable
internal fun statName(s: Stat): String = stringResource(
    when (s) {
        Stat.HP -> R.string.journey_stat_hp
        Stat.MP -> R.string.journey_stat_mp
        Stat.ATK -> R.string.journey_stat_atk
        Stat.DEF -> R.string.journey_stat_def
        Stat.SPD -> R.string.journey_stat_spd
    },
)

/** What a number does, in one sentence. */
@Composable
private fun statMeaning(s: Stat): String = stringResource(
    when (s) {
        Stat.HP -> R.string.journey_stat_hp_desc
        Stat.MP -> R.string.journey_stat_mp_desc
        Stat.ATK -> R.string.journey_stat_atk_desc
        Stat.DEF -> R.string.journey_stat_def_desc
        Stat.SPD -> R.string.journey_stat_spd_desc
    },
)

/** What a piece of gear adds ("Attack +3"). */
@Composable
internal fun gearLine(g: Gear): String = listOfNotNull(
    if (g.atk > 0) stringResource(R.string.journey_gear_atk, g.atk) else null,
    if (g.def > 0) stringResource(R.string.journey_gear_def, g.def) else null,
    if (g.mp > 0) stringResource(R.string.journey_gear_mp, g.mp) else null,
).joinToString(" · ")

/** The name of a member of the group: the hero's own name, or the friend's. */
@Composable
internal fun memberName(w: JourneyWorld, id: String): String = if (id == "hero") w.hero!!.name else stringResource(Friend.valueOf(id).label)

/**
 * In the shop: how a number changes with the piece on, in words, numbers, an arrow and a colour
 * together ("Attack: 12 → 15 ▲"), so the arrow is never the only clue. Screen readers hear it
 * as a sentence.
 */
@Composable
internal fun GearChangeLine(c: StatChange, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val name = statName(c.stat)
    val text = stringResource(if (c.better) R.string.journey_change_up else R.string.journey_change_down, name, c.now, c.then)
    val spoken = stringResource(if (c.better) R.string.journey_change_up_spoken else R.string.journey_change_down_spoken, name, c.now, c.then)
    Text(
        text, modifier.clearAndSetSemantics { contentDescription = spoken },
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (c.better) p.success else p.danger,
    )
}

/**
 * The sheet of member [id] ("hero" or a friend's name), in a card at the middle of the screen. A
 * tap outside the card or on Close closes it, like the back button.
 */
@Composable
internal fun CharacterSheet(w: JourneyWorld, id: String, onClose: () -> Unit) {
    val p = LocalPalette.current
    val h = w.hero ?: return
    val hero = id == "hero"
    val friend = if (hero) null else Friend.valueOf(id)
    val art = if (hero) JourneySprites.hero(h.heroClass) else JourneySprites.friend(friend!!)
    AppDialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            // Plain tap detection (not clickable), so the card's own buttons keep their meaning for screen readers.
            Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } },
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                Modifier.padding(16.dp).widthIn(max = 480.dp).fillMaxWidth()
                    // Taps on the card itself do not close it.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .testTag("journey-sheet"),
                shape = RoundedCornerShape(24.dp), color = p.surface, shadowElevation = 8.dp,
                border = BorderStroke(if (p.strongOutlines) 3.dp else 2.dp, if (p.strongOutlines) p.outline else p.highlight),
            ) {
                // The margin outside the scroll keeps the text inside the border when it scrolls.
                Column(Modifier.padding(8.dp).verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // The picture, the name, the class (or the part in the group) and the level.
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Canvas(Modifier.size(112.dp).clip(RoundedCornerShape(16.dp)).background(p.surfaceAlt).padding(8.dp)) {
                            drawSprite(art, 0f, 0f, size.width, size.height, p)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            DialogTitle(memberName(w, id), Modifier.testTag("journey-sheet-name"))
                            Text(stringResource(if (hero) h.heroClass.label else friend!!.title), style = MaterialTheme.typography.titleMedium, color = p.text)
                            Text(stringResource(R.string.journey_sheet_level, h.level), style = MaterialTheme.typography.titleMedium, color = p.textMuted, modifier = Modifier.testTag("journey-sheet-level"))
                        }
                    }
                    Text(stringResource(if (hero) h.heroClass.bio else friend!!.bio), Modifier.testTag("journey-sheet-bio"), style = MaterialTheme.typography.bodyLarge, color = p.text)

                    // The gear: only the hero wears it.
                    if (hero) {
                        Heading(stringResource(R.string.journey_sheet_gear))
                        for (slot in Slot.entries) GearSlot(w, slot)
                    }

                    // The five numbers, each with what it does and how much comes from the gear.
                    Heading(stringResource(R.string.journey_sheet_numbers))
                    for (n in Journey.sheet(w, id)) {
                        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("journey-sheet-${n.stat.name.lowercase()}")) {
                            val line = if (n.fromGear > 0) {
                                stringResource(R.string.journey_sheet_stat_gear, statName(n.stat), n.total, n.fromGear)
                            } else {
                                stringResource(R.string.journey_sheet_stat, statName(n.stat), n.total)
                            }
                            Text(line, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text)
                            Text(statMeaning(n.stat), style = MaterialTheme.typography.bodyLarge, color = p.textMuted)
                        }
                    }

                    // Spells and skills, with the names and the school pictures of the battle.
                    Heading(stringResource(R.string.journey_sheet_spells))
                    for (s in Journey.spellsOf(w, id)) {
                        Row(
                            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("journey-sheet-spell-${s.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // The school's picture on a light tile, so the dark ones (the grey blow) read in dark mode too.
                            Canvas(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(SCHOOL_TILE).padding(5.dp)) {
                                drawSprite(JourneySprites.school(s.school), 0f, 0f, size.width, size.height, p)
                            }
                            val school = if (s.school != School.PHYSICAL) " · " + stringResource(s.school.label) else ""
                            Text(stringResource(R.string.journey_spell_line, stringResource(s.label), s.cost) + school, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = p.text)
                        }
                    }

                    BigButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth().testTag("journey-sheet-close"), style = ButtonStyle.SECONDARY)
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    val p = LocalPalette.current
    Text(text, Modifier.padding(top = 4.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = p.text)
}

/** One gear slot: the picture, what kind of piece, its name and what it adds (or that it is empty). */
@Composable
private fun GearSlot(w: JourneyWorld, slot: Slot) {
    val p = LocalPalette.current
    val g = Journey.wornIn(w, slot)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surfaceAlt)
            .then(if (p.strongOutlines) Modifier.border(2.dp, p.outline, RoundedCornerShape(12.dp)) else Modifier).padding(8.dp)
            .semantics(mergeDescendants = true) {}.testTag("journey-sheet-slot-${slot.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(Modifier.size(52.dp)) {
            drawSprite(if (g != null) JourneySprites.gear(g) else JourneySprites.slot(slot), 0f, 0f, size.width, size.height, p, alpha = if (g != null) 1f else 0.3f)
        }
        Column(Modifier.weight(1f)) {
            val kind = when (slot) {
                Slot.WEAPON -> R.string.journey_slot_weapon
                Slot.ARMOR -> R.string.journey_slot_armor
                Slot.CHARM -> R.string.journey_slot_charm
            }
            Text(stringResource(kind), style = MaterialTheme.typography.labelLarge, color = p.textMuted)
            Text(if (g != null) stringResource(g.label) else stringResource(R.string.journey_slot_empty), style = MaterialTheme.typography.titleMedium, color = p.text)
            if (g != null) Text(gearLine(g), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = p.success)
        }
    }
}
