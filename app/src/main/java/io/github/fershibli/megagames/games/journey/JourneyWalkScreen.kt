package io.github.fershibli.megagames.games.journey

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.games.arcade.Arrow
import io.github.fershibli.megagames.games.arcade.PadIcon
import io.github.fershibli.megagames.games.arcade.RetroArm
import io.github.fershibli.megagames.games.arcade.RetroButton
import io.github.fershibli.megagames.games.arcade.RetroCross
import io.github.fershibli.megagames.games.arcade.RetroPill
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.CenteredCard
import io.github.fershibli.megagames.ui.components.DialogTitle
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.spec
import io.github.fershibli.megagames.ui.theme.wait
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * The forest as a map to walk, in the advanced mode (backlog item 37). The controls are the ones
 * of Kitty Hop: the moulded cross under the thumb (on the side chosen in the settings, with
 * left always left, even in Arabic), a rubber pill in the middle (back to the village) and a big
 * round button ("Where am I?"). Holding an arm walks square by square, at the player's pace; a
 * tap on the map walks there by itself. Bumping into someone or something, or tapping it, meets
 * it: enemies always ask before a battle, and nothing ever comes after the hero.
 */

/** Pause between two steps of a walk, before the player's pace. */
private const val STEP_MS = 300L

/** How long an arm is held before the hero keeps on walking (longer than a screen reader's tap, so a tap is one step). */
private const val REPEAT_MS = 520L

/** How far (in squares) the "Where am I?" card looks around. */
private const val NEAR = 6

/** A card over the map: a question before something happens, words to read a page at a time, or where the hero is. */
private sealed interface WalkCard {
    /** A battle or practice to confirm, or the way back to the village. */
    data class Ask(val thing: Thing) : WalkCard

    /** A talk, what a chest held or a hint, one line after the other. */
    data class Say(val title: String, val art: PixelArt?, val lines: List<String>) : WalkCard

    data object Where : WalkCard
}

/** The name of what stands on the map, as a person would say it. */
@Composable
private fun thingName(t: Thing): String = when (t) {
    is Thing.Foes -> stringResource(Regions.spot(WalkMap.id(t.spot)).label)
    is Thing.Practice -> stringResource(R.string.journey_walk_flag, stringResource(Regions.spot(WalkMap.id(t.spot)).label))
    is Thing.Landmark -> stringResource(Regions.spot(WalkMap.id(t.spot)).label)
    is Thing.Chest -> stringResource(R.string.journey_walk_chest)
    is Thing.Person -> stringResource(t.villager.label)
    is Thing.Captive -> stringResource(R.string.journey_lia)
    is Thing.Exit -> stringResource(R.string.journey_walk_exit)
}

/** The picture of what stands on the map, for the cards. */
private fun thingArt(w: JourneyWorld, t: Thing): PixelArt = when (t) {
    is Thing.Foes -> JourneySprites.foe(Regions.spot(WalkMap.id(t.spot)).foes.first())
    is Thing.Practice -> JourneySprites.foe(Regions.spot(WalkMap.id(t.spot)).foes.first())
    is Thing.Landmark -> if (Regions.spot(WalkMap.id(t.spot)).kind == SpotKind.CHEST) {
        if (WalkMap.id(t.spot) in w.cleared) WalkSprites.chestOpen else JourneySprites.chest
    } else {
        JourneySprites.curupira
    }
    is Thing.Chest -> if (WalkMap.opened(w, t.chest)) WalkSprites.chestOpen else JourneySprites.chest
    is Thing.Person -> WalkSprites.villager(t.villager)
    is Thing.Captive -> JourneySprites.lia
    is Thing.Exit -> WalkSprites.sign
}

/** "Up: 2 · Right: 3": the way from [from] to [to], in squares, with the directions of the cross. */
@Composable
private fun wayTo(from: Cell, to: Cell): String {
    val parts = ArrayList<String>()
    if (to.y < from.y) parts += stringResource(R.string.journey_walk_up_n, from.y - to.y)
    if (to.y > from.y) parts += stringResource(R.string.journey_walk_down_n, to.y - from.y)
    if (to.x < from.x) parts += stringResource(R.string.journey_walk_left_n, from.x - to.x)
    if (to.x > from.x) parts += stringResource(R.string.journey_walk_right_n, to.x - from.x)
    return parts.joinToString(" · ")
}

@Composable
internal fun WalkScreen(w: JourneyWorld, change: ((JourneyWorld) -> JourneyWorld) -> Unit, toVillage: () -> Unit, say: (String) -> Unit, open: (String) -> Unit) {
    val p = LocalPalette.current
    val res = LocalResources.current
    val pace = currentPace
    val motion = currentMotion
    val leftHanded = LocalSettings.current.leftHanded
    val density = LocalDensity.current.density
    val latest by rememberUpdatedState(w)
    val here = WalkMap.place(w)
    // What stands on the map changes only with the places done.
    val things = remember(w.cleared) { WalkMap.things(w) }

    // A walk under way (the squares still to go), what it goes to meet and the square tapped.
    var queue by remember { mutableStateOf<List<Cell>>(emptyList()) }
    var goal by remember { mutableStateOf<Thing?>(null) }
    var marked by remember { mutableStateOf<Cell?>(null) }
    // The arm of the cross held down, and the card open over the map.
    var held by remember { mutableStateOf<Dir?>(null) }
    var card by remember { mutableStateOf<WalkCard?>(null) }
    // The size of the map on screen, so a tap finds the square under the finger.
    val mapSize = remember { IntArray(2) }

    // The hero glides from square to square (or jumps there, with animations off).
    val heroX = remember { Animatable(here.x.toFloat()) }
    val heroY = remember { Animatable(here.y.toFloat()) }
    LaunchedEffect(here.x, here.y) {
        val far = abs(heroX.value - here.x) + abs(heroY.value - here.y) > 1.01f
        if (far) {
            heroX.snapTo(here.x.toFloat())
            heroY.snapTo(here.y.toFloat())
        } else {
            val ms = (STEP_MS * pace.factor).toInt()
            launch { heroX.animateTo(here.x.toFloat(), motion.spec(ms, LinearEasing)) }
            heroY.animateTo(here.y.toFloat(), motion.spec(ms, LinearEasing))
        }
    }

    /** Stops a walk under way and a held arm (before a card opens over the map). */
    fun stop() {
        queue = emptyList()
        goal = null
        marked = null
        held = null
    }

    /** Meets [t]: a question before a battle, practice or leaving; otherwise what happens is told at once. */
    fun meet(t: Thing) {
        stop()
        val now = latest
        // "Not yet": names the place whose turn it is (the first one not done), not just the one before.
        fun first(spot: Int): String {
            val due = WalkMap.toDo(now)?.spot ?: (spot - 1)
            return res.getString(R.string.journey_walk_first, res.getString(Regions.spot(WalkMap.id(due)).label))
        }
        card = when (t) {
            is Thing.Foes, is Thing.Captive -> {
                val spot = if (t is Thing.Foes) t.spot else (t as Thing.Captive).spot
                val foes = WalkMap.things(now).firstOrNull { it is Thing.Foes && it.spot == spot } ?: t
                if (Journey.canVisit(now, WalkMap.id(spot))) WalkCard.Ask(foes) else WalkCard.Say(res.getString(Regions.spot(WalkMap.id(spot)).label), thingArt(now, foes), listOf(first(spot)))
            }
            is Thing.Practice, is Thing.Exit -> WalkCard.Ask(t)
            is Thing.Landmark -> {
                val id = WalkMap.id(t.spot)
                val s = Regions.spot(id)
                val title = res.getString(s.label)
                when {
                    Journey.canVisit(now, id) -> {
                        // As on the map of places: what the chest held or what the friend says, a scroll, what did not fit.
                        val knew = Journey.spellsOf(now, "hero")
                        val sold = Journey.soldFor(now, s.potions, s.ethers)
                        change { Journey.visit(it, id) }
                        val lines = ArrayList<String>()
                        lines += if (s.kind == SpotKind.CHEST) res.getString(R.string.journey_chest, s.potions, s.ethers, s.gold) else res.getString(s.say, s.ethers)
                        if (s.scroll != null && s.scroll !in knew) lines += res.getString(R.string.journey_scroll, now.hero!!.name, res.getString(s.scroll.label))
                        if (sold > 0) lines += res.getString(R.string.journey_bag_sold, sold)
                        WalkCard.Say(title, thingArt(now, t), lines)
                    }
                    id in now.cleared -> WalkCard.Say(title, thingArt(now, t), listOf(res.getString(if (s.kind == SpotKind.CHEST) R.string.journey_walk_empty else R.string.journey_walk_curupira_again)))
                    else -> WalkCard.Say(title, thingArt(now, t), listOf(first(t.spot)))
                }
            }
            is Thing.Chest -> {
                val title = res.getString(R.string.journey_walk_chest)
                if (WalkMap.opened(now, t.chest)) {
                    WalkCard.Say(title, WalkSprites.chestOpen, listOf(res.getString(R.string.journey_walk_empty)))
                } else {
                    val sold = Journey.soldFor(now, t.chest.potions, t.chest.ethers)
                    change { WalkMap.openChest(it, t.chest) }
                    val lines = arrayListOf(res.getString(R.string.journey_chest, t.chest.potions, t.chest.ethers, t.chest.gold))
                    if (sold > 0) lines += res.getString(R.string.journey_bag_sold, sold)
                    WalkCard.Say(title, WalkSprites.chestOpen, lines)
                }
            }
            is Thing.Person -> {
                val sold = Journey.soldFor(now, t.villager.potions, 0)
                val talk = WalkMap.talk(now, t.villager).second
                // On the world as it is now (a turn just made is kept): the gift still comes only once.
                change { WalkMap.talk(it, t.villager).first }
                val lines = ArrayList(talk.lines.map { res.getString(it, talk.potions) })
                if (talk.potions > 0 && sold > 0) lines += res.getString(R.string.journey_bag_sold, sold)
                WalkCard.Say(res.getString(t.villager.label), WalkSprites.villager(t.villager), lines)
            }
        }
    }

    /** A tap on square [c] (or a screen reader's "Go to"): walks there, and meets what stands there on arrival. */
    fun walkTo(c: Cell) {
        held = null
        val now = latest
        val t = WalkMap.thingAt(now, c)
        if (t != null && WalkMap.beside(now, t)) {
            change { WalkMap.face(it, t.cell) }
            meet(t)
            return
        }
        val way = WalkMap.path(now, c)
        goal = t.takeIf { way.isNotEmpty() }
        marked = c.takeIf { way.isNotEmpty() }
        queue = way
    }

    // The walk, one square at a time at the player's pace; then what it went to is met.
    LaunchedEffect(queue) {
        if (queue.isEmpty()) return@LaunchedEffect
        var cur = latest
        for (c in queue) {
            val before = WalkMap.place(cur).cell
            cur = WalkMap.moveTo(cur, c)
            change { WalkMap.moveTo(it, c) }
            pace.wait(STEP_MS)
            if (WalkMap.place(cur).cell == before) break
        }
        val t = goal
        goal = null
        marked = null
        if (t != null && WalkMap.beside(cur, t)) {
            change { WalkMap.face(it, t.cell) }
            meet(t)
        } else {
            queue = emptyList()
        }
    }

    /** One step towards [d]; true when the hero bumped into something (and met it). */
    fun stepOnce(d: Dir): Boolean {
        var bumped: Thing? = null
        change { val (next, t) = WalkMap.step(it, d); bumped = t; next }
        bumped?.let { meet(it); return true }
        return false
    }

    fun press(d: Dir, down: Boolean) {
        if (down) {
            queue = emptyList()
            goal = null
            marked = null
            if (!stepOnce(d)) held = d
        } else if (held == d) {
            held = null
        }
    }

    // A held arm keeps on walking, square by square, until it is let go or the hero meets something.
    LaunchedEffect(held) {
        val d = held ?: return@LaunchedEffect
        pace.wait(REPEAT_MS)
        while (held == d) {
            if (stepOnce(d)) break
            pace.wait(STEP_MS)
        }
    }

    val near = WalkMap.nearby(w, NEAR).filter { it.cell != here.cell }
    val hereLine = stringResource(R.string.journey_walk_here, stringResource(Regions.spot(WalkMap.id(WalkMap.nearestSpot(w).spot)).label))
    val ahead = WalkMap.ahead(w)?.let { stringResource(R.string.journey_walk_ahead, thingName(it)) }
    val mapDescription = stringResource(R.string.journey_walk_board, listOfNotNull(hereLine, ahead).joinToString(" "))
    val goLabels = near.map { stringResource(R.string.journey_walk_go_to, thingName(it)) }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StatusPill(statusLine(w), Modifier.testTag("journey-status"))
            RegionRow(w, change, say)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Canvas(
                    Modifier.fillMaxSize()
                        .semantics {
                            contentDescription = mapDescription
                            // Screen readers walk to what is near with an action, as a tap on it would.
                            customActions = near.mapIndexed { i, t -> CustomAccessibilityAction(goLabels[i]) { walkTo(t.cell); true } }
                        }
                        .testTag("journey-walk-map")
                        .onSizeChanged { mapSize[0] = it.width; mapSize[1] = it.height }
                        .pointerInput(Unit) {
                            detectTapGestures { o ->
                                val v = WalkView.of(mapSize[0].toFloat(), mapSize[1].toFloat(), density, heroX.value, heroY.value)
                                val c = v.cellAt(o)
                                if (WalkMap.inside(c) && c != WalkMap.place(latest).cell) walkTo(c)
                            }
                        },
                ) {
                    val v = WalkView.of(size.width, size.height, density, heroX.value, heroY.value)
                    drawWalkMap(v, w, things, p, heroX.value, heroY.value, here.facing == Dir.LEFT, marked)
                }
            }
            PartyRow(w, open)
        }
        // The controls of Kitty Hop: the cross keeps its physical layout (left is left) and sits under the thumb.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).background(p.surface).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                val cross = @Composable {
                    RetroCross(
                        arms = listOf(
                            RetroArm(Arrow.UP, stringResource(R.string.journey_walk_up), "journey-walk-up"),
                            RetroArm(Arrow.RIGHT, stringResource(R.string.journey_walk_right), "journey-walk-right"),
                            RetroArm(Arrow.DOWN, stringResource(R.string.journey_walk_down), "journey-walk-down"),
                            RetroArm(Arrow.LEFT, stringResource(R.string.journey_walk_left), "journey-walk-left"),
                        ),
                        held = { a -> held?.name == a.name },
                        onPress = { a, down -> press(Dir.valueOf(a.name), down) },
                    )
                }
                val village = @Composable {
                    RetroPill(stringResource(R.string.journey_village), { stop(); card = WalkCard.Ask(Thing.Exit(WalkMap.EXIT)) }, Modifier.testTag("journey-walk-village"))
                }
                val where = @Composable {
                    RetroButton(stringResource(R.string.journey_walk_where), PadIcon.LOOK, { down -> if (down) { stop(); card = WalkCard.Where } }, Modifier.testTag("journey-walk-where"), captionLines = 2)
                }
                if (!leftHanded) {
                    cross(); village(); where()
                } else {
                    where(); village(); cross()
                }
            }
        }
    }

    when (val c = card) {
        null -> Unit
        is WalkCard.Ask -> AskCard(w, c.thing, onYes = {
            card = null
            when (val t = c.thing) {
                is Thing.Foes -> change { Journey.visit(it, WalkMap.id(t.spot)) }
                is Thing.Practice -> change { Journey.visit(it, WalkMap.id(t.spot)) }
                is Thing.Exit -> toVillage()
                else -> Unit
            }
        }) { card = null }
        is WalkCard.Say -> SayCard(c) { card = null }
        WalkCard.Where -> WhereCard(w, near, hereLine, onGo = { t -> card = null; walkTo(t.cell) }) { card = null }
    }
}

/** A question before something happens: a battle, a practice or the way back. Nothing starts without a yes. */
@Composable
private fun AskCard(w: JourneyWorld, t: Thing, onYes: () -> Unit, onNo: () -> Unit) {
    val p = LocalPalette.current
    val title = thingName(t)
    val (text, yes) = when (t) {
        is Thing.Foes -> {
            val foes = Regions.spot(WalkMap.id(t.spot)).foes
            val names = foes.groupBy { it }.map { (f, list) -> stringResource(f.label) + if (list.size > 1) " ×${list.size}" else "" }.joinToString(", ")
            stringResource(R.string.journey_walk_foes, names) + "\n\n" + stringResource(R.string.journey_walk_fight_ask) to stringResource(R.string.journey_walk_fight)
        }
        is Thing.Practice -> stringResource(R.string.journey_walk_practice) to stringResource(R.string.journey_walk_practise)
        else -> stringResource(R.string.journey_walk_exit_ask) to stringResource(R.string.journey_to_village)
    }
    CenteredCard(onNo, Modifier.testTag("journey-ask")) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ArtRow(w, t)
            DialogTitle(title)
            Text(text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium, color = p.text)
            BigButton(yes, onYes, Modifier.fillMaxWidth().testTag("journey-ask-yes"))
            BigButton(stringResource(if (t is Thing.Exit) R.string.journey_walk_stay else R.string.journey_walk_not_now), onNo, Modifier.fillMaxWidth().testTag("journey-ask-no"), style = ButtonStyle.SECONDARY)
        }
    }
}

/** The pictures over a question: every enemy of a group (the boss alone), or the one thing. */
@Composable
private fun ArtRow(w: JourneyWorld, t: Thing) {
    val p = LocalPalette.current
    val arts = when (t) {
        is Thing.Foes -> Regions.spot(WalkMap.id(t.spot)).foes.map { JourneySprites.foe(it) }
        else -> listOf(thingArt(w, t))
    }
    Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (a in arts) Canvas(Modifier.size(72.dp)) { drawSprite(a, 0f, 0f, size.width, size.height, p) }
    }
}

/** Words to read, a line at a time (a talk, a chest, a hint), with the picture of who or what. */
@Composable
private fun SayCard(c: WalkCard.Say, onDone: () -> Unit) {
    val p = LocalPalette.current
    var line by remember(c) { mutableIntStateOf(0) }
    val last = c.lines.lastIndex
    val next: () -> Unit = { if (line < last) line += 1 else onDone() }
    CenteredCard(onDone, Modifier.testTag("journey-say")) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (c.art != null) {
                    Canvas(Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)).background(p.surfaceAlt).padding(6.dp).clearAndSetSemantics {}) {
                        drawSprite(c.art, 0f, 0f, size.width, size.height, p)
                    }
                }
                Box(Modifier.weight(1f)) { DialogTitle(c.title) }
            }
            Text(c.lines[line.coerceAtMost(last)], Modifier.fillMaxWidth().testTag("journey-say-text"), style = MaterialTheme.typography.titleMedium, color = p.text)
            if (c.lines.size > 1) Text("${line + 1} / ${c.lines.size}", style = MaterialTheme.typography.labelLarge, color = p.textMuted)
            BigButton(stringResource(R.string.journey_ok), next, Modifier.fillMaxWidth().testTag("journey-say-next"))
        }
    }
}

/** Where the hero is and what is near, each with the way to it and a button that walks there. */
@Composable
private fun WhereCard(w: JourneyWorld, near: List<Thing>, hereLine: String, onGo: (Thing) -> Unit, onClose: () -> Unit) {
    val p = LocalPalette.current
    val here = WalkMap.place(w).cell
    CenteredCard(onClose, Modifier.testTag("journey-where"), margin = 16.dp, maxWidth = 480.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DialogTitle(stringResource(R.string.journey_walk_where))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Said aloud as the card opens, as well as shown.
                Text(hereLine, style = MaterialTheme.typography.titleMedium, color = p.text, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("journey-where-here"))
                if (near.isEmpty()) Text(stringResource(R.string.journey_walk_nothing), style = MaterialTheme.typography.bodyLarge, color = p.textMuted)
                near.forEachIndexed { i, t ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surfaceAlt).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Canvas(Modifier.size(44.dp).clearAndSetSemantics {}) { drawSprite(thingArt(w, t), 0f, 0f, size.width, size.height, p) }
                        Column(Modifier.weight(1f)) {
                            Text(thingName(t), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text)
                            Text(wayTo(here, t.cell), style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                        }
                        BigButton(stringResource(R.string.journey_walk_go), { onGo(t) }, Modifier.testTag("journey-where-go-$i"), compact = true)
                    }
                }
            }
            BigButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth().testTag("journey-where-close"), style = ButtonStyle.SECONDARY)
        }
    }
}
