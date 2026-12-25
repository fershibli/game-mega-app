package io.github.fershibli.megagames.games.journey

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.ui.components.CenteredCard
import io.github.fershibli.megagames.ui.components.MoreBelow
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.DialogTitle
import io.github.fershibli.megagames.ui.theme.LocalPalette

/*
 * The character sheet of the simple mode (backlog item 35): tapping the hero or a friend shows
 * the big picture, the story, the gear, the five numbers with what each does, and the spells.
 * It only reads the world; nothing is saved.
 */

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

/** What a piece of gear adds ("Attack +3"), and in the classic mode its resistances ("Fire resistance +15%"). */
@Composable
internal fun gearLine(g: Gear, classic: Boolean = false): String = (
    listOfNotNull(
        if (g.atk > 0) stringResource(R.string.journey_gear_atk, g.atk) else null,
        if (g.def > 0) stringResource(R.string.journey_gear_def, g.def) else null,
        if (g.mp > 0) stringResource(R.string.journey_gear_mp, g.mp) else null,
    ) + if (classic) g.resist.map { (school, n) -> stringResource(R.string.journey_gear_resist, stringResource(school.label), n) } else emptyList()
    ).joinToString(" · ")

/** The name of a member of the group: the hero's own name, or the friend's. */
@Composable
internal fun memberName(w: JourneyWorld, id: String): String = if (id == "hero") w.hero!!.name else stringResource(Friend.valueOf(id).label)

/**
 * Keeps "15 → 18 ▲" in one piece: the spaces around the arrow and before the triangle become
 * non-breaking, so with big letters only the name can wrap, never a lone number or triangle (the
 * arrow is "←" in Arabic, so both arrows are glued).
 */
internal fun glueChange(text: String): String =
    text.replace(" → ", "\u00A0→\u00A0").replace(" ← ", "\u00A0←\u00A0").replace(" ▲", "\u00A0▲").replace(" ▼", "\u00A0▼")

/**
 * In the shop: how a number changes with the piece on, in words, numbers, an arrow and a colour
 * together ("Attack: 12 → 15 ▲"), so the arrow is never the only clue. Screen readers hear it
 * as a sentence.
 */
@Composable
internal fun GearChangeLine(c: StatChange, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val name = statName(c.stat)
    val text = glueChange(stringResource(if (c.better) R.string.journey_change_up else R.string.journey_change_down, name, c.now, c.then))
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
internal fun CharacterSheet(w: JourneyWorld, id: String, onGrow: (() -> Unit)?, onClose: () -> Unit) {
    val p = LocalPalette.current
    val h = w.hero ?: return
    val hero = id == "hero"
    val classic = w.mode == JourneyMode.CLASSIC
    val friend = if (hero) null else Friend.valueOf(id)
    val art = if (hero) JourneySprites.hero(h.heroClass) else JourneySprites.friend(friend!!)
    val scroll = rememberScrollState()
    CenteredCard(
        onClose, Modifier.testTag("journey-sheet"), margin = 16.dp, maxWidth = 480.dp, corner = 24.dp,
        border = BorderStroke(if (p.strongOutlines) 3.dp else 2.dp, if (p.strongOutlines) p.outline else p.highlight),
    ) {
        Column {
            // The sheet scrolls; Close stays below it, always in sight. The margin outside the
            // scroll keeps the text inside the border, and a soft fade shows there is more below.
            Box(Modifier.weight(1f, fill = false)) {
                Column(Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp).testTag("journey-sheet-scroll").verticalScroll(scroll).padding(10.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        for (slot in Slot.entries) GearSlot(w, slot, classic)
                    }

                    // The five numbers, each with what it does and how much comes from the gear.
                    Heading(stringResource(R.string.journey_sheet_numbers))
                    // Classic mode: the points and talents still to spend, and the way to spend them.
                    if (hero && classic) FreePoints(h, onGrow)
                    for (n in Journey.sheet(w, id)) {
                        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("journey-sheet-${n.stat.name.lowercase()}")) {
                            val line = when {
                                n.fromGear > 0 && n.fromPoints > 0 -> stringResource(R.string.journey_sheet_stat_both, statName(n.stat), n.total, n.fromGear, n.fromPoints)
                                n.fromGear > 0 -> stringResource(R.string.journey_sheet_stat_gear, statName(n.stat), n.total, n.fromGear)
                                n.fromPoints > 0 -> stringResource(R.string.journey_sheet_stat_points, statName(n.stat), n.total, n.fromPoints)
                                else -> stringResource(R.string.journey_sheet_stat, statName(n.stat), n.total)
                            }
                            Text(line, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text)
                            Text(statMeaning(n.stat), style = MaterialTheme.typography.bodyLarge, color = p.textMuted)
                        }
                    }

                    // Classic mode: the numbers worked out from the others, the talents and the bag.
                    // Friends play as in the simple mode, so their sheet stays the same.
                    if (classic && hero) {
                        Heading(stringResource(R.string.journey_sheet_battle))
                        DerivedNumbers(Journey.derived(w, id))
                        Heading(stringResource(R.string.journey_sheet_talents))
                        TalentTree(h)
                        Heading(stringResource(R.string.journey_sheet_bag))
                        Bag(w)
                    }

                    // Spells and skills, with the names and the school pictures of the battle.
                    Heading(stringResource(R.string.journey_sheet_spells))
                    for (s in Journey.spellsOf(w, id)) {
                        Row(
                            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("journey-sheet-spell-${s.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // The school's picture on a light tile (the card face colour, light in every mode), so the dark ones (the grey blow) read in dark mode too.
                            Canvas(
                                Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(p.cardFace)
                                    .then(if (p.strongOutlines) Modifier.border(2.dp, p.outline, RoundedCornerShape(10.dp)) else Modifier).padding(5.dp),
                            ) {
                                drawSprite(JourneySprites.school(s.school), 0f, 0f, size.width, size.height, p)
                            }
                            val school = if (s.school != School.PHYSICAL) " · " + stringResource(s.school.label) else ""
                            Text(stringResource(R.string.journey_spell_line, stringResource(s.label), s.cost) + school, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = p.text)
                        }
                    }
                }
                MoreBelow(scroll.canScrollForward, Modifier.align(Alignment.BottomCenter), color = p.surface, tag = "journey-sheet-more")
            }
            BigButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 18.dp).testTag("journey-sheet-close"), style = ButtonStyle.SECONDARY)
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
private fun GearSlot(w: JourneyWorld, slot: Slot, classic: Boolean) {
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
            if (g != null) Text(gearLine(g, classic), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = p.success)
        }
    }
}

/** A number with its sentence, like the five numbers of the sheet. */
@Composable
private fun Line(text: String, meaning: String, tag: String) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag(tag)) {
        Text(text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text)
        Text(meaning, style = MaterialTheme.typography.bodyLarge, color = p.textMuted)
    }
}

/**
 * Classic mode: what is left to spend, and a button to spend it (only when there is something,
 * and not in a battle, where [onGrow] is null: the numbers are fixed for the fight).
 */
@Composable
private fun FreePoints(h: Hero, onGrow: (() -> Unit)?) {
    val p = LocalPalette.current
    val points = Journey.freePoints(h)
    val talents = Journey.freeTalents(h)
    Text(
        stringResource(R.string.journey_sheet_free, points, talents), Modifier.testTag("journey-sheet-free"),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (points + talents > 0) p.primary else p.textMuted,
    )
    if (points + talents > 0 && onGrow != null) {
        BigButton(stringResource(R.string.journey_grow_open), onGrow, Modifier.fillMaxWidth().testTag("journey-sheet-grow"), compact = true)
    }
}

/** Classic mode: critical chance and blow, magic power and resistances, each with a sentence. */
@Composable
private fun DerivedNumbers(d: Derived) {
    Line(stringResource(R.string.journey_crit_chance, d.critChance), stringResource(R.string.journey_crit_chance_desc), "journey-sheet-crit")
    Line(stringResource(R.string.journey_crit_damage, d.critDamage), stringResource(R.string.journey_crit_damage_desc, d.critDamage), "journey-sheet-crit-damage")
    Line(stringResource(R.string.journey_magic_power, d.magic), stringResource(R.string.journey_magic_power_desc), "journey-sheet-magic")
    // One resistance a line, so a number never wraps away from its name.
    val parts = Journey.RESISTED.filter { (d.resist[it] ?: 0) > 0 }.map { stringResource(R.string.journey_resist_part, stringResource(it.label), d.resist.getValue(it)) }
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("journey-sheet-resist")) {
        val bold = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        if (parts.isEmpty()) {
            Text(stringResource(R.string.journey_resist_none), style = bold, color = p.text)
        } else {
            Text(stringResource(R.string.journey_resist), style = bold, color = p.text)
            for ((i, part) in parts.withIndex()) {
                Text("• $part", Modifier.padding(start = 8.dp).testTag("journey-sheet-resist-$i"), style = bold, color = p.text)
            }
        }
        Text(stringResource(R.string.journey_resist_desc), style = MaterialTheme.typography.bodyLarge, color = p.textMuted)
    }
}

/** Classic mode: the three branches of the hero's class, each step learned, ready or waiting. */
@Composable
private fun TalentTree(h: Hero) {
    val p = LocalPalette.current
    val next = Journey.nextTalents(h)
    for (b in Branch.of(h.heroClass)) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surfaceAlt)
                .then(if (p.strongOutlines) Modifier.border(2.dp, p.outline, RoundedCornerShape(12.dp)) else Modifier).padding(10.dp)
                .testTag("journey-sheet-branch-${b.name.lowercase()}"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(b.label), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text)
            for (t in b.steps) {
                val learned = t in h.talents
                val state = when {
                    learned -> R.string.journey_talent_learned
                    t in next -> R.string.journey_talent_next
                    else -> R.string.journey_talent_locked
                }
                // The mark and the words say the same: the colour is never the only clue.
                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag("journey-sheet-talent-${t.name.lowercase()}"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (learned) "✓" else "${t.step}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (learned) p.success else p.textMuted)
                    Column(Modifier.weight(1f)) {
                        Text(talentText(t), style = MaterialTheme.typography.bodyLarge, color = if (learned || t in next) p.text else p.textMuted)
                        Text(stringResource(state), style = MaterialTheme.typography.labelLarge, color = if (learned) p.success else p.textMuted)
                    }
                }
            }
        }
    }
}

/** Classic mode: the bag, one square per space, with the potions and ethers in it. */
@Composable
private fun Bag(w: JourneyWorld) {
    val p = LocalPalette.current
    val room = Journey.bagSize(w)
    val things = List(w.potions) { Item.POTION } + List(w.ethers) { Item.ETHER }
    val spaces = maxOf(room, things.size)
    Text(
        stringResource(R.string.journey_bag_line, Journey.bagUsed(w), room) + "\n" + stringResource(R.string.journey_items, w.potions, w.ethers),
        Modifier.testTag("journey-sheet-bag"), style = MaterialTheme.typography.titleMedium, color = p.text,
    )
    // The squares only repeat the line above for the eyes; screen readers hear the line.
    Column(Modifier.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in (0 until spaces).chunked(5)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (k in row) {
                    val thing = things.getOrNull(k)
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(if (thing != null) p.cardFace else p.surfaceAlt)
                            .border(if (p.strongOutlines) 2.dp else 1.dp, p.outline, RoundedCornerShape(10.dp)).padding(6.dp),
                    ) {
                        if (thing != null) Canvas(Modifier.size(32.dp)) { drawSprite(JourneySprites.item(thing), 0f, 0f, size.width, size.height, p) }
                    }
                }
            }
        }
    }
}
