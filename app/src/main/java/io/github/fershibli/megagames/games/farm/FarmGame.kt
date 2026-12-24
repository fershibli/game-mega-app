package io.github.fershibli.megagames.games.farm

import androidx.annotation.StringRes
import io.github.fershibli.megagames.ui.theme.LocalGameCovered
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.shape.CircleShape
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.key
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.testTag as semanticsTestTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import io.github.fershibli.megagames.core.ColorMode
import io.github.fershibli.megagames.ui.art.adaptedTo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import androidx.compose.ui.window.DialogProperties
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.Motion
import io.github.fershibli.megagames.core.rememberWorldStore
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.components.AppAlertDialog
import io.github.fershibli.megagames.ui.components.AppDialog
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.BigDialog
import io.github.fershibli.megagames.ui.components.DialogButton
import io.github.fershibli.megagames.ui.components.DialogTitle
import io.github.fershibli.megagames.ui.components.MarqueeText
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.ZoomableBoard
import io.github.fershibli.megagames.ui.components.rememberZoomState
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.Palette
import io.github.fershibli.megagames.ui.art.drawFitted
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.spec
import io.github.fershibli.megagames.ui.theme.wait
import kotlin.math.ceil
import kotlin.math.roundToInt
import io.github.fershibli.megagames.ui.theme.currentHaptics
import kotlinx.coroutines.delay
import kotlin.random.Random

/** The clock the farm reads. Tests provide their own to move time forward. */
val LocalFarmClock = staticCompositionLocalOf { SystemFarmClock }

/** How often the beds and animals look at the clock. */
private const val TICK_MS = 1_000L

/** How long a bed just bought blinks, and each stage of the picture of a bed growing. */
private const val FRESH_MS = 6_000L
private const val BED_FRAME_MS = 900L

/** How long the mill's sails stay on each of their turns (slower with a calm pace or gentle motion). */
private const val SAIL_STEP_MS = 800L

/** How long the hop and the floating hearts of a touch last (longer with gentle motion), and how long the hearts stay when movement is off. */
private const val HEART_MS = 1_300
private const val HEART_STILL_MS = 1_500L

/** How long the lake's glints stay on each turn, and the float on each bob (slower with gentle motion). */
private const val RIPPLE_STEP_MS = 700L

/** How often the fishing card looks at the clock while a line is in the water. */
private const val LOOK_MS = 250L

/** Where the fishing's luck comes from. Tests may provide a seeded one. */
val LocalFarmRandom = staticCompositionLocalOf<Random> { Random.Default }

/** How long a message stays on its card (scaled by the pace) and the gap above it. */
private const val NOTE_MS = 5_000L
private val NOTE_TOP = 5.dp

/**
 * What the buildings open over the scene, as a window that leaves the purse in sight: the truck the
 * orders, the barn its stock and the house the awards. [key] names their tags.
 */
private enum class Panel(@StringRes val label: Int, val key: String) {
    ORDERS(R.string.farm_tab_orders, "orders"),
    BARN(R.string.farm_tab_barn, "barn"),
    ACHIEVEMENTS(R.string.farm_tab_achievements, "achievements"),
}

/** The gap between the purse and what comes below it (the note, or a window's top). */
private val PURSE_GAP = 6.dp

/** How dark the scene gets behind an open window (in every colour mode, so the window stands out). */
private const val SCRIM_ALPHA = 0.4f

/**
 * A lasting farm, like the pet: no autosave and no end. Its world is kept in the
 * [io.github.fershibli.megagames.core.WorldStore] and saved on every change, so "New game" in the
 * settings only reopens it.
 */
@Composable
fun FarmGame(host: GameHost) {
    val store = rememberWorldStore()
    val clock = LocalFarmClock.current
    var world by remember(host) {
        store.flush()
        // An older save is brought up to date first (never thrown away) and kept so at once.
        val loaded = store.load(FARM_WORLD_KEY, FarmWorld.serializer())
        val saved = loaded?.let { FarmRules.migrate(it, clock.now()) }
        if (saved != null && saved != loaded) store.save(FARM_WORLD_KEY, FarmWorld.serializer(), saved)
        // The animals had their meals from the feeder while the farm was closed.
        val opened = FarmRules.adoptUnknown(FarmRules.rescue(FarmRules.fillOrders(saved ?: FarmRules.newFarm(), clock.now()), clock.now()), clock.now())
        mutableStateOf(FarmRules.autoFeed(opened, clock.now()))
    }
    // Every change applies to the latest farm, so quick taps in a row all count.
    val change: ((FarmWorld) -> FarmWorld) -> Unit = { f ->
        val next = f(world)
        if (next != world) {
            world = next
            store.save(FARM_WORLD_KEY, FarmWorld.serializer(), next)
        }
    }
    var now by remember { mutableLongStateOf(clock.now()) }
    LaunchedEffect(clock) {
        while (true) {
            // Waits for a real frame first, so it rests while the app is in the background.
            withInfiniteAnimationFrameMillis { }
            now = clock.now()
            // A meal that ran out is followed at once by one from the feeder, if it has something.
            change { FarmRules.autoFeed(it, now) }
            delay(TICK_MS)
        }
    }
    // Taps read the clock afresh, so a crop that just ripened can be picked at once.
    val time = { clock.now().also { now = it } }
    // The orders, the barn or the awards, open over the scene (null: only the scene).
    var panel by remember { mutableStateOf<Panel?>(null) }
    // Each message is a new object, so saying the same thing twice restarts the timer.
    var message by remember { mutableStateOf<FarmNote?>(null) }
    val say: (String?) -> Unit = { message = it?.let(::FarmNote) }
    val pace = currentPace
    LaunchedEffect(message) { if (message != null) { pace.wait(NOTE_MS); message = null } }
    val p = LocalPalette.current
    val w = world
    // Back closes an open window first (the settings only open from the scene itself).
    BackHandler(enabled = panel != null && !LocalGameCovered.current) { panel = null }

    Box(Modifier.fillMaxSize()) {
        SceneTab(w, now, time, p, change, say, { text, hearts -> message = FarmNote(text, hearts) }, covered = panel != null) { panel = it; say(null) }
        if (panel != null) {
            // The scene stays in sight behind the window, dimmed; a tap on it closes the window, like Back.
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = SCRIM_ALPHA)).testTag("farm-panel-scrim")
                    .pointerInput(Unit) { detectTapGestures { panel = null } },
            )
        }
        // The purse floats over the sky instead of taking a row of its own; notes and windows come below it.
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            FarmPurse(w.coins, w.stars, Modifier.padding(top = PURSE_GAP))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                panel?.let { open ->
                    FarmPanelSheet(open, p, Modifier.fillMaxSize().padding(top = PURSE_GAP), onClose = { panel = null }) {
                        when (open) {
                            Panel.ORDERS -> OrdersTab(w, now, time, p, change, say)
                            Panel.BARN -> BarnTab(w, p, change)
                            Panel.ACHIEVEMENTS -> AchievementsTab(w, p)
                        }
                    }
                }
                // Over everything, not in the layout: nothing below it moves, and taps outside it pass through.
                message?.let { InfoCard(it.text, p, Modifier.align(Alignment.TopCenter).padding(top = NOTE_TOP, start = 12.dp, end = 12.dp), it.hearts) { message = null } }
            }
        }
    }
}

/**
 * The window of the orders, the barn or the awards: its name on top, what it holds in the middle
 * (scrolling) and, where the thumb reaches, the button back to the farm. Back and a tap on the
 * dimmed scene close it too.
 */
@Composable
private fun FarmPanelSheet(panel: Panel, p: Palette, modifier: Modifier = Modifier, onClose: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        modifier.fillMaxWidth().testTag("farm-panel-${panel.key}")
            // Taps on the window itself never reach the dimmed scene behind it.
            .pointerInput(Unit) { detectTapGestures { } },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), color = p.background, shadowElevation = 8.dp,
        border = if (p.strongOutlines) BorderStroke(3.dp, p.outline) else null,
    ) {
        Column(Modifier.fillMaxSize()) {
            Text(
                stringResource(panel.label), Modifier.fillMaxWidth().padding(top = 12.dp, start = 16.dp, end = 16.dp).semantics { heading() },
                style = MaterialTheme.typography.headlineSmall, color = p.text, textAlign = TextAlign.Center,
            )
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            Box(Modifier.fillMaxWidth().background(p.surface).padding(horizontal = 12.dp, vertical = 8.dp)) {
                BigButton(stringResource(R.string.farm_back_to_farm), onClose, Modifier.fillMaxWidth().testTag("farm-panel-close"), style = ButtonStyle.SECONDARY, compact = true)
            }
        }
    }
}

/** A building of the scene that is a button: its tag, where it is touched, what it says and the window it opens. */
private data class Spot(val tag: String, val bounds: Rect, val label: String, val panel: Panel)

/** The pins of the mill, the lake and the store (the others use their window's key). */
private const val PIN_MILL = "mill"
private const val PIN_LAKE = "lake"
private const val PIN_SHOP = "shop"

/** The gap between a pin and its building, or between two pins that had to stack. */
private val PIN_GAP = 6.dp

/** The pin's needle, from the label down to the building, and the dot at its point. */
private val PIN_STEM = 3.dp
private val PIN_DOT = 4.dp

/** How far a label may slide sideways from its building, as a share of its own width, before it climbs instead. */
private const val PIN_SLIDE = 0.75f

/** A pin over a building: its [key], its [label], the [building]'s target (board pixels, the pin stands on its top) and a [badge] (0: none). */
private class FarmPin(val key: String, val label: String, val building: Rect, val badge: Int) {
    val anchor: Offset get() = building.topCenter
}

/**
 * The pins of the scene. Each label stands above its building, held by a needle; when two labels
 * would touch (the house, the truck and the barn stand close, and the text can be large), the one
 * higher up the field slides to the side, or moves up when there is no room. Where each one ended up goes to [placed], so a tap
 * on a pin counts as a tap on its building. They draw nothing for screen readers: the buildings'
 * own nodes say the same.
 */
@Composable
private fun FarmPins(pins: List<FarmPin>, obstacles: List<Rect>, p: Palette, minTargetPx: Float, placed: MutableMap<String, Rect>) {
    val density = LocalDensity.current
    val gapPx = with(density) { PIN_GAP.toPx() }
    val stemPx = with(density) { PIN_STEM.toPx() }
    val dotPx = with(density) { PIN_DOT.toPx() }
    // The needles, from where each label ended up down to its building (set when the labels are placed).
    var stems by remember { mutableStateOf<List<Pair<Offset, Offset>>>(emptyList()) }
    Layout(
        content = { pins.forEach { PinLabel(it, p) } },
        modifier = Modifier.fillMaxSize().drawBehind {
            for ((from, to) in stems) {
                drawLine(p.outline, from, to, strokeWidth = stemPx)
                drawCircle(p.outline, dotPx, to)
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            // A label never covers another building (nor the oven, in [obstacles]), even with the margin of
            // its touch target, so a tap there always opens what it shows; nor another label.
            val buildings = pins.map { it.key to it.building } + obstacles.map { "" to it }
            val labels = ArrayList<Rect>(pins.size)
            val needles = ArrayList<Pair<Offset, Offset>>(pins.size)
            placed.clear()
            // The lowest buildings first: a label in the way slides sideways (keeping near its
            // building) and only climbs above what is in the way when there is no room.
            pins.indices.sortedByDescending { pins[it].anchor.y }.forEach { i ->
                val pin = pins[i]
                val label = placeables[i]
                val w = label.width.toFloat()
                val h = label.height.toFloat()
                val maxX = (constraints.maxWidth - w).coerceAtLeast(0f)
                val centered = (pin.anchor.x - w / 2f).coerceIn(0f, maxX)
                // How far the touch target reaches past the label, above and below.
                val margin = (FarmMap.touchTarget(Rect(0f, 0f, w, h), minTargetPx).height - h) / 2f
                fun at(x: Float, top: Float) = Rect(x, top, x + w, top + h)
                fun inTheWay(box: Rect): Rect? =
                    labels.firstOrNull { it.inflate(gapPx / 2).overlaps(box) }
                        ?: buildings.firstOrNull { (owner, r) -> owner != pin.key && r.overlaps(box.inflate(margin)) }?.second
                var top = pin.anchor.y - gapPx - h
                var box: Rect
                while (true) {
                    val clash = inTheWay(at(centered, top))
                    if (clash == null) { box = at(centered, top); break }
                    val side = listOf(clash.left - gapPx - w, clash.right + gapPx)
                        .filter { it in 0f..maxX && kotlin.math.abs(it + w / 2f - pin.anchor.x) <= w * PIN_SLIDE }
                        .firstOrNull { inTheWay(at(it, top)) == null }
                    if (side != null) { box = at(side, top); break }
                    top = clash.top - gapPx - margin - h
                }
                labels += box
                placed[pin.key] = box
                // The needle leaves the label where it is nearest to the building.
                val inset = minOf(w / 2f, h / 2f)
                needles += Offset(pin.anchor.x.coerceIn(box.left + inset, box.right - inset), box.bottom) to pin.anchor
                label.place(box.left.roundToInt(), box.top.roundToInt())
            }
            if (needles != stems) stems = needles
        }
    }
}

/** One pin's label: the name and, when something waits there, its number in a round badge. */
@Composable
private fun PinLabel(pin: FarmPin, p: Palette) {
    val shape = RoundedCornerShape(12.dp)
    val busy = pin.badge > 0
    Row(
        Modifier
            .testTag("farm-pin-${pin.key}")
            .clearAndSetSemantics { }
            .shadow(3.dp, shape)
            .clip(shape)
            .background(if (busy) p.primary else p.surface)
            .border(BorderStroke(if (p.strongOutlines) 2.dp else 1.dp, p.outline), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(pin.label, style = MaterialTheme.typography.labelLarge, color = if (busy) p.onPrimary else p.text, maxLines = 1)
        if (busy) {
            Spacer(Modifier.width(6.dp))
            // Never only a colour: the number says that something waits.
            Box(Modifier.background(p.surface, CircleShape).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
                Text(
                    pin.badge.toString(), Modifier.testTag("farm-pin-${pin.key}-badge"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = p.text, maxLines = 1,
                )
            }
        }
    }
}

/** The smallest touch target of the house, the barn and the truck. */
private val BUILDING_TARGET = 48.dp

/**
 * How far past the farm's edges the scene may be dragged once it can move (a farm larger than the
 * screen, or zoomed in): at least the height of the button that brings it back, so no bed, animal
 * or tile ever stays stuck under that button, at the edge or behind the bars.
 */
private val FARM_OVERSCROLL = 56.dp

/** How far past its edges the farm's sky and meadow are drawn: more than it can be dragged, even with the largest text. */
private val FARM_BLEED = 240.dp

/** What was just touched on the scene: a bed or an animal, and how many hearts it shows. */
private class Touched(val isPlot: Boolean, val index: Int, val hearts: Int)

/** Where the hearts stand while they are kept still (movement off). */
private const val STILL_PROGRESS = 0.3f

/**
 * One message on the card; a new object each time, so the same words again start a new timer.
 * An animal's message also carries its [hearts], shown as a row of hearts under the words.
 */
private class FarmNote(val text: String, val hearts: Int? = null)

/** A card with what the farm says. It reads out politely, wraps at any text size and goes away when tapped. */
@Composable
private fun InfoCard(text: String, p: Palette, modifier: Modifier = Modifier, hearts: Int? = null, onDismiss: () -> Unit) {
    Surface(
        modifier.widthIn(max = 360.dp).testTag("farm-note").semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(16.dp), color = p.surface, shadowElevation = 6.dp,
        border = BorderStroke(if (p.strongOutlines) 3.dp else 1.dp, p.outline),
    ) {
        Column(
            Modifier.clickable(onClick = onDismiss).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text, color = p.text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (hearts != null) HeartRow(hearts, p, Modifier.testTag("farm-note-hearts"))
        }
    }
}

/**
 * An animal's affection as hearts: [hearts] in colour and the rest, up to [FarmRules.MAX_HEARTS],
 * in grey, each as tall as the text. Screen readers hear it in words ("Affection: 2 of 5").
 */
@Composable
private fun HeartRow(hearts: Int, p: Palette, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium) {
    val size = with(LocalDensity.current) { style.fontSize.toDp() }
    val spoken = stringResource(R.string.farm_affection, hearts, FarmRules.MAX_HEARTS)
    Row(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(size / 6), verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(FarmRules.MAX_HEARTS) { k ->
            val art = heartArt(p, k < hearts)
            Canvas(Modifier.size(size)) { drawFitted(art) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The scene: beds and animals on one isometric farm.
// ---------------------------------------------------------------------------------------------

@Composable
private fun SceneTab(
    w: FarmWorld, now: Long, time: () -> Long, p: Palette, change: ((FarmWorld) -> FarmWorld) -> Unit, say: (String?) -> Unit,
    sayWithHearts: (String, Int) -> Unit, covered: Boolean, open: (Panel) -> Unit,
) {
    var sowing by remember { mutableStateOf<Int?>(null) }
    var buying by remember { mutableStateOf(false) }
    var shopping by remember { mutableStateOf(false) }
    val pace = currentPace
    var planning by remember { mutableStateOf(false) }
    var building by remember { mutableStateOf(false) }
    var milling by remember { mutableStateOf(false) }
    var mixing by remember { mutableStateOf(false) }
    var fishing by remember { mutableStateOf(false) }
    var lakeMenu by remember { mutableStateOf(false) }
    var lakeUpgrades by remember { mutableStateOf(false) }
    var feeding by remember { mutableStateOf(false) }
    // The sails turn only while the mill works, and stand still when movement is switched off.
    var sail by remember { mutableIntStateOf(0) }
    val motion = currentMotion
    val working = FarmRules.millWorking(w, now)
    LaunchedEffect(working, motion) {
        if (working && motion != Motion.NONE) {
            while (true) {
                pace.wait((SAIL_STEP_MS * motion.duration).toLong())
                sail = (sail + 1) % MILL_FRAMES
            }
        }
    }
    // The lake's glints come and go, and now and then a fish passes; all still when movement is off.
    var ripple by remember { mutableIntStateOf(0) }
    val hasLake = w.lake != null
    LaunchedEffect(hasLake, motion) {
        if (hasLake && motion != Motion.NONE) {
            while (true) {
                pace.wait((RIPPLE_STEP_MS * motion.duration).toLong())
                ripple++
            }
        }
    }
    // A touched bed or animal hops or wiggles and its hearts float up; with movement off they just stay a moment.
    var touched by remember { mutableStateOf<Touched?>(null) }
    val touchAnim = remember { Animatable(0f) }
    LaunchedEffect(touched) {
        if (touched == null) return@LaunchedEffect
        if (motion == Motion.NONE) {
            touchAnim.snapTo(STILL_PROGRESS)
            pace.wait(HEART_STILL_MS)
        } else {
            touchAnim.snapTo(0f)
            touchAnim.animateTo(1f, motion.spec(HEART_MS, LinearEasing))
        }
        touched = null
    }
    val affectionLabel = stringResource(R.string.farm_affection)
    val heartLabel = stringResource(R.string.farm_heart)
    // The bed just bought blinks for a while, so it is easy to find on the field.
    var fresh by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(fresh) { if (fresh != null) { pace.wait(FRESH_MS); fresh = null } }
    val sowFirst = stringResource(R.string.farm_plot_sow_first)
    val newBedHere = stringResource(R.string.farm_plot_here)
    val harvested = stringResource(R.string.farm_harvested)
    val inBarn = stringResource(R.string.farm_in_barn)
    val itemNames = Item.entries.associateWith { stringResource(it.label) }
    val animalNames = Animal.entries.associateWith { stringResource(it.label) }
    val emptyBed = stringResource(R.string.farm_plot_empty)
    val tapToSow = stringResource(R.string.farm_tap_to_sow)
    val ready = stringResource(R.string.farm_ready)
    val waterMe = stringResource(R.string.farm_water_me)
    val lessMinute = stringResource(R.string.farm_less_minute)
    val minutesLeft = stringResource(R.string.farm_minutes_left)
    val penReady = stringResource(R.string.farm_pen_ready)
    val millName = stringResource(R.string.farm_building_mill)
    val millTap = stringResource(R.string.farm_mill_tap)
    val millWorking = stringResource(R.string.farm_mill_working)
    val millBaking = stringResource(R.string.farm_mill_baking)
    val ovenName = stringResource(R.string.farm_up_track_oven)
    val ovenTap = stringResource(R.string.farm_oven_tap)
    val builtMill = stringResource(R.string.farm_built_mill)
    val builtLake = stringResource(R.string.farm_built_lake)
    val builtNet = stringResource(R.string.farm_built_net, FarmRules.netMinutes(w))
    val lakeName = stringResource(R.string.farm_building_lake)
    val lakeTap = stringResource(R.string.farm_lake_tap)
    val upgraded = stringResource(R.string.farm_up_bought)
    val upgradeValues = UpgradeKind.entries.associateWith { stringResource(it.value) }
    val houseLabel = stringResource(R.string.farm_house_button)
    val barnLabel = stringResource(R.string.farm_barn_button)
    val truckLabel = stringResource(R.string.farm_truck_button)
    val shopLabel = stringResource(R.string.farm_shop_button)
    val shopName = stringResource(R.string.farm_shop_pin)
    val hungryText = stringResource(R.string.farm_hungry)
    val ateText = stringResource(R.string.farm_fed)
    val noFood = stringResource(R.string.farm_no_food)
    val fedCount = stringResource(R.string.farm_fed_count)
    val hoursText = stringResource(R.string.farm_hours)
    val ateFromFeeder = stringResource(R.string.farm_fed_feeder)
    val feederName = stringResource(R.string.farm_feeder)
    val feederTap = stringResource(R.string.farm_feeder_tap)
    val feederRoom = stringResource(R.string.farm_feeder_room)
    fun left(ms: Long): String {
        val minutes = (ms + 59_999L) / 60_000L
        return if (minutes <= 1) lessMinute else minutesLeft.format(minutes.toInt())
    }

    /** What a bed says: its crop and how it is doing. */
    fun plotText(i: Int, at: Long): String {
        val plot = w.plots[i]
        val crop = plot.sown ?: return "$emptyBed, $tapToSow"
        val name = itemNames.getValue(crop.item)
        return when {
            FarmRules.stage(plot, at) == Stage.RIPE -> "$name, $ready"
            FarmRules.canWater(plot, at) -> "$name, ${left(FarmRules.remainingMs(plot, at))}, $waterMe"
            else -> "$name, ${left(FarmRules.remainingMs(plot, at))}"
        }
    }

    /**
     * What an animal says: what it has ready, that it is hungry and what it eats, or the time to
     * its next product; its affection in words too, unless [withHearts] is false (the card then
     * shows the hearts).
     */
    fun penText(i: Int, at: Long, hearts: Int = FarmRules.affection(w, w.pens[i], at), withHearts: Boolean = true): String {
        val pen = w.pens[i]
        val name = animalNames.getValue(pen.kind)
        val n = FarmRules.waiting(pen, at)
        val love = if (withHearts) ", " + affectionLabel.format(hearts, FarmRules.MAX_HEARTS) else ""
        val hungry = FarmRules.isHungry(pen, at)
        val hunger = if (hungry) ", " + hungryText.format(itemNames.getValue(FarmRules.wants(w, pen))) else ""
        return when {
            n > 0 -> "$name, ${penReady.format(itemNames.getValue(pen.kind.item), n)}$hunger$love"
            hungry -> "$name$hunger$love"
            else -> "$name, ${left(((1f - FarmRules.penProgress(pen, at)) * pen.kind.periodMs).toLong())}$love"
        }
    }

    /** What the mill says: ready sacks, the job being ground and the time left, or that it waits for work. */
    fun millText(at: Long): String {
        val ready = FarmRules.millReady(w, at).entries.firstOrNull()
        val job = FarmRules.millCurrent(w, at)
        return when {
            ready != null -> "$millName, ${penReady.format(itemNames.getValue(ready.key), ready.value)}"
            job != null -> "$millName, ${(if (job.kind.baked) millBaking else millWorking).format(itemNames.getValue(job.kind.output), left(FarmRules.millRemainingMs(w, at)))}"
            else -> "$millName, $millTap"
        }
    }

    /** What the oven says: what it is baking and the time left, or that a tap opens the mill's card to bake (backlog item 32). */
    fun ovenText(at: Long): String {
        val job = FarmRules.millCurrent(w, at)?.takeIf { it.kind.baked && FarmRules.ovenBaking(w, at) }
        return if (job != null) "$ovenName, ${millBaking.format(itemNames.getValue(job.kind.output), left(FarmRules.millRemainingMs(w, at)))}" else "$ovenName, $ovenTap"
    }

    /** A tap on the mill takes what is ready to the barn, and otherwise opens its card. */
    fun tapMill() {
        val t = time()
        val ready = FarmRules.millReady(w, t)
        if (ready.isEmpty()) { milling = true; return }
        change { FarmRules.collectMill(it, t) }
        say(inBarn.format(ready.entries.joinToString(", ") { "${itemNames.getValue(it.key)} ×${it.value}" }))
    }

    /** What the lake says: the fish waiting in the net, or that it is there to fish. */
    fun lakeText(at: Long): String {
        val ready = FarmRules.netReady(w, at).entries.firstOrNull()
        return if (ready != null) "$lakeName, ${penReady.format(itemNames.getValue(ready.key), FarmRules.netWaiting(w, at))}" else "$lakeName, $lakeTap"
    }

    /** A tap on the lake always opens its menu: fishing, the net (with its fish) and the lake's upgrades. */
    fun tapLake() {
        time()
        lakeMenu = true
    }

    /** Takes the net's fish to the barn and says what came. */
    fun collectNet() {
        val t = time()
        val ready = FarmRules.netReady(w, t)
        if (ready.isEmpty()) return
        change { FarmRules.collectNet(it, t) }
        say(inBarn.format(ready.entries.joinToString(", ") { "${itemNames.getValue(it.key)} ×${it.value}" }))
    }

    /** Buys the next step of [track] and says what it does now ("Upgraded! A bait every 29 min"). */
    fun buyUpgrade(track: UpgradeTrack) {
        val step = FarmRules.nextStep(w, track) ?: return
        val t = time()
        if (!FarmRules.canUpgrade(w, track)) return
        change { FarmRules.upgrade(it, track, t) }
        val after = FarmRules.withStep(w, step)
        say(upgraded.format(step.changes.joinToString(" · ") { upgradeValues.getValue(it).format(FarmRules.upgradeValue(after, it)) }))
    }

    fun tapPlot(i: Int) {
        val t = time()
        val plot = w.plots.getOrNull(i) ?: return
        // A planted bed answers a touch with a wiggle and a heart; the rest of the tap goes on as before.
        if (plot.sown != null) touched = Touched(true, i, 1)
        when {
            plot.sown == null -> sowing = i
            FarmRules.stage(plot, t) == Stage.RIPE -> { change { FarmRules.harvest(it, i, t) }; say(harvested) }
            FarmRules.canWater(plot, t) -> { change { FarmRules.water(it, i, t) }; say(plotText(i, t)) }
            else -> say(plotText(i, t))
        }
    }

    /**
     * A tap on an animal does everything at once: it takes what is ready to the barn, feeds it
     * when it is hungry (with its feed or its own food from the barn) and pats it.
     */
    fun tapPen(i: Int) {
        val t = time()
        val pen = w.pens.getOrNull(i) ?: return
        // Collected, an animal that was waiting with all its products eats from the feeder first, if it has something.
        val collected = FarmRules.autoFeed(FarmRules.collect(w, i, t), t)
        if (collected != w) change { FarmRules.autoFeed(FarmRules.collect(it, i, t), t) }
        val fromFeeder = if (FarmRules.isHungry(pen, t) && !FarmRules.isHungry(collected.pens[i], t)) Item.entries.firstOrNull { collected.inFeeder(it) < w.inFeeder(it) } else null
        val meal = if (FarmRules.isHungry(collected.pens[i], t)) FarmRules.mealFor(collected, pen) else null
        if (meal != null) change { FarmRules.feed(it, i, t) }
        // The pat counts once in a while; the hearts show every time, as many as the animal's affection.
        change { FarmRules.pat(it, i, t) }
        val hearts = FarmRules.affection(w, FarmRules.pat(w, i, t).pens[i], t)
        touched = Touched(false, i, hearts)
        val said = when {
            fromFeeder != null -> "${animalNames.getValue(pen.kind)}, " +
                ateFromFeeder.format(itemNames.getValue(fromFeeder), hoursText.format(FarmRules.mealMinutes(pen.kind, fromFeeder) / 60))
            meal != null -> "${animalNames.getValue(pen.kind)}, " +
                ateText.format(itemNames.getValue(meal), hoursText.format(FarmRules.mealMinutes(pen.kind, meal) / 60))
            FarmRules.isHungry(pen, t) -> "${penText(i, t, hearts, withHearts = false)}. $noFood"
            else -> penText(i, time(), hearts, withHearts = false)
        }
        sayWithHearts(said, hearts)
    }

    val gatherable = FarmRules.readyCount(w, now)
    val thirsty = FarmRules.thirstyCount(w, now)
    val gatherCost = FarmRules.gatherAllCost(w)
    val waterCost = FarmRules.waterAllCost(w)
    val canGather = FarmRules.canGatherAll(w, now)
    val canWaterAll = FarmRules.canWaterAll(w, now)
    // Something is waiting but the coins are short: the button is inactive and a line says why.
    val shortOfCoins = (gatherable > 0 && !canGather) || (thirsty > 0 && !canWaterAll)
    // The scene's tap handler lives as long as the scene: it must always reach the latest farm.
    val onPlot by rememberUpdatedState<(Int) -> Unit> { tapPlot(it) }
    val onPen by rememberUpdatedState<(Int) -> Unit> { tapPen(it) }
    val onMill by rememberUpdatedState<() -> Unit> { tapMill() }
    val onLake by rememberUpdatedState<() -> Unit> { tapLake() }
    val onShop by rememberUpdatedState<() -> Unit> { shopping = true }
    val onFeeder by rememberUpdatedState<() -> Unit> { time(); feeding = true }
    val onOpen by rememberUpdatedState(open)
    // Orders that can go now, sacks waiting at the mill and fish in the net: the pins show them as a number.
    val deliverable = w.orders.count { FarmRules.canDeliver(w, it, now) } + w.specials.count { FarmRules.canDeliver(w, it, now) }
    val ordersReady = stringResource(R.string.farm_orders_ready)
    val sacksReady = FarmRules.millReady(w, now).values.sum()
    val fishReady = FarmRules.netWaiting(w, now)
    // Where the pins ended up (board pixels), read by the scene's taps: a tap on a pin is a tap on its building.
    val pinBoxes = remember { mutableMapOf<String, Rect>() }
    val pinTaps by rememberUpdatedState<Map<String, () -> Unit>>(
        mapOf(
            Panel.ORDERS.key to { open(Panel.ORDERS) },
            Panel.BARN.key to { open(Panel.BARN) },
            Panel.ACHIEVEMENTS.key to { open(Panel.ACHIEVEMENTS) },
            PIN_MILL to { tapMill() },
            PIN_LAKE to { tapLake() },
            PIN_SHOP to { shopping = true },
        ),
    )
    // Back first brings a scrolled or zoomed scene home, and only then opens the settings (below this game).
    val zoom = rememberZoomState()
    BackHandler(enabled = !covered && zoom.isMoved && !LocalGameCovered.current) { zoom.reset() }
    Column(Modifier.fillMaxSize()) {
        // The scene is fitted to the small farm; a bigger farm keeps the same size and scrolls (it
        // grows to the left and down, and opens centered, with the house, the truck and the barn whole).
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val density = LocalDensity.current
            val wPx = with(density) { maxWidth.toPx() }
            val hPx = with(density) { maxHeight.toPx() }
            val board = FarmMap.board(wPx, hPx, w.plots.size, w.pens.size)
            val boardSize = IntSize(constraints.maxWidth + ceil(board.left).toInt(), constraints.maxHeight + ceil(board.height - hPx).toInt())
            val row = FarmMap.buildingRow(board.grid, FarmLook.house(w), FarmLook.truck(w), FarmLook.barn(w))
            val room = boardSize.width - constraints.maxWidth
            val restX = if (room > 0) FarmMap.openingLeft(board, wPx, row) / room else 0f
            ZoomableBoard(Modifier.fillMaxSize(), zoom, panWithOneFinger = true, board = boardSize, restX = restX, overscroll = FARM_OVERSCROLL) {
                Box(Modifier.fillMaxSize()) {
                    val grid = board.grid
                    // Past the farm's edges, where it may be dragged, the sky and the meadow go on.
                    val bleedPx = with(density) { FARM_BLEED.toPx() }
                    // The house, the barn and the truck are buttons: at least this big, whatever their picture.
                    val minTargetPx = with(density) { BUILDING_TARGET.toPx() }
                    // Their pictures grow with the upgrades (item 27), and the targets follow the pictures. A tap on
                    // the ground of a thing's area counts too (item 31).
                    val house = FarmTarget.of(grid, FarmMap.house(FarmLook.house(w)), FarmMap.houseBounds(grid, FarmLook.house(w)), minTargetPx)
                    val barn = FarmTarget.of(grid, FarmMap.barn(FarmLook.barn(w)), FarmMap.barnBounds(grid, FarmLook.barn(w)), minTargetPx)
                    val truck = FarmTarget.of(grid, FarmMap.TRUCK, FarmMap.truckBounds(grid, FarmLook.truck(w)), minTargetPx)
                    // The mailbox next to the truck (issue #111) opens the orders too.
                    val mailbox = FarmTarget.of(grid, FarmMap.MAILBOX, FarmMap.mailboxBounds(grid), minTargetPx)
                    val mill = FarmTarget.of(grid, FarmMap.MILL, FarmMap.millBounds(grid, FarmLook.mill(w)), minTargetPx)
                    val lake = FarmTarget.of(grid, FarmMap.LAKE, FarmMap.lakeBounds(grid, FarmLook.lake(w)), minTargetPx)
                    // The wood-fired oven next to the mill (backlog item 32) opens the mill's card, where it bakes.
                    val hasOven = FarmRules.hasOven(w)
                    val oven = FarmTarget.of(grid, FarmMap.OVEN, FarmMap.ovenBounds(grid), minTargetPx)
                    // The farm supply store at the back right opens the shopping list (beds, animals, buildings).
                    val shop = FarmTarget.of(grid, FarmMap.SHOP, FarmMap.shopBounds(grid), minTargetPx)
                    // The automatic feeder in the paddock opens its window. It stands next to an animal: a tap
                    // near both goes to whichever middle is nearer.
                    val hasFeeder = FarmRules.hasFeeder(w)
                    val feeder = FarmMap.feederBounds(grid)
                    val feederTarget = FarmMap.touchTarget(feeder, minTargetPx)
                    val description = stringResource(R.string.farm_scene, w.plots.size, w.pens.size)
                    Canvas(
                        Modifier
                            .fillMaxSize()
                            .testTag("farm-scene")
                            .semantics { contentDescription = description }
                            .pointerInput(w.plots.size, w.pens.size, w.mill != null, w.lake != null, hasOven, hasFeeder, grid.origin, grid.tileW, house, barn, truck, mill, lake, oven, mailbox, shop) {
                                detectTapGestures { pos ->
                                    // The pins stand above everything else, with a big enough target each.
                                    pinBoxes.entries.firstOrNull { pos in FarmMap.touchTarget(it.value, minTargetPx) }
                                        ?.let { pin -> pinTaps[pin.key]?.let { return@detectTapGestures it() } }
                                    if (w.mill != null && pos in mill) return@detectTapGestures onMill()
                                    if (w.lake != null && pos in lake) return@detectTapGestures onLake()
                                    if (pos in shop) return@detectTapGestures onShop()
                                    // The buildings stand close together, so their grown targets can touch: the one
                                    // whose middle is nearest to the tap wins. The oven opens the mill's card.
                                    listOfNotNull<Pair<FarmTarget, () -> Unit>>(
                                        house to { onOpen(Panel.ACHIEVEMENTS) },
                                        truck to { onOpen(Panel.ORDERS) },
                                        mailbox to { onOpen(Panel.ORDERS) },
                                        barn to { onOpen(Panel.BARN) },
                                        if (hasOven) oven to { onMill() } else null,
                                    )
                                        .filter { pos in it.first }
                                        .minByOrNull { (it.first.center - pos).getDistanceSquared() }
                                        ?.let { return@detectTapGestures it.second() }
                                    if (hasFeeder && pos in feederTarget) {
                                        val toFeeder = (feeder.center - pos).getDistanceSquared()
                                        val toAnimal = w.pens.indices.filter { it < FarmMap.pens.size }
                                            .minOfOrNull { i -> (FarmMap.penBounds(grid, i, FarmSprites.animals.getValue(w.pens[i].kind)[0]).center - pos).getDistanceSquared() }
                                            ?: Float.MAX_VALUE
                                        if (toFeeder <= toAnimal) return@detectTapGestures onFeeder()
                                    }
                                    val hit = FarmMap.hit(grid, pos, w.plots.size, w.pens.size) ?: return@detectTapGestures
                                    if (hit.first) onPlot(hit.second) else onPen(hit.second)
                                }
                            },
                    ) { drawFarmScene(FarmScene(w, now, (now / TICK_MS).toInt(), fresh, if (working && motion != Motion.NONE) sail else 0, ripple, motion != Motion.NONE, touched?.let { FarmTouch(it.isPlot, it.index, touchAnim.value, it.hearts, motion.amplitude) }), p, grid, bleedPx) }
                    // One node per bed and animal for screen readers and tests. Touches go through
                    // them to the scene, which picks the nearest bed or animal.
                    val spot = 40.dp
                    val spotPx = with(density) { spot.toPx() }
                    // Says what the touch shows, for screen readers and tests, for as long as the hearts are there.
                    touched?.let {
                        val said = if (it.isPlot) heartLabel else affectionLabel.format(it.hearts, FarmRules.MAX_HEARTS)
                        Box(Modifier.size(1.dp).testTag("farm-hearts").semantics { contentDescription = said; liveRegion = LiveRegionMode.Polite })
                    }
                    w.plots.indices.forEach { i ->
                        val (col, row) = FarmMap.plots.getOrNull(i) ?: return@forEach
                        val center = grid.center(col, row)
                        val label = plotText(i, now)
                        Box(
                            Modifier
                                .offset { IntOffset((center.x - spotPx / 2).roundToInt(), (center.y - spotPx / 2).roundToInt()) }
                                .size(spot)
                                .testTag("farm-plot-$i")
                                .semantics {
                                    contentDescription = label
                                    role = Role.Button
                                    onClick { tapPlot(i); true }
                                },
                        )
                    }
                    for ((tag, bounds, label, opens) in listOf(
                        Spot("farm-house", house.box, houseLabel, Panel.ACHIEVEMENTS),
                        Spot("farm-barn", barn.box, barnLabel, Panel.BARN),
                        Spot("farm-orders-truck", truck.box, if (deliverable > 0) "$truckLabel, ${ordersReady.format(deliverable)}" else truckLabel, Panel.ORDERS),
                    )) {
                        Box(
                            Modifier
                                .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                                .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                                .testTag(tag)
                                .semantics {
                                    contentDescription = label
                                    role = Role.Button
                                    onClick { onOpen(opens); true }
                                },
                        )
                    }
                    if (w.mill != null) {
                        val bounds = mill.box
                        val label = millText(now)
                        Box(
                            Modifier
                                .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                                .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                                .testTag("farm-mill")
                                .semantics {
                                    contentDescription = label
                                    role = Role.Button
                                    onClick { tapMill(); true }
                                },
                        )
                    }
                    run {
                        val bounds = shop.box
                        Box(
                            Modifier
                                .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                                .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                                .testTag("farm-shop")
                                .semantics {
                                    contentDescription = shopLabel
                                    role = Role.Button
                                    onClick { shopping = true; true }
                                },
                        )
                    }
                    if (hasOven) {
                        val bounds = oven.box
                        val label = ovenText(now)
                        Box(
                            Modifier
                                .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                                .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                                .testTag("farm-oven")
                                .semantics {
                                    contentDescription = label
                                    role = Role.Button
                                    onClick { tapMill(); true }
                                },
                        )
                    }
                    if (hasFeeder) {
                        val label = "$feederName, ${feederRoom.format(FarmRules.feederTotal(w), FarmRules.feederPortions(w))}, $feederTap"
                        Box(
                            Modifier
                                .offset { IntOffset(feeder.left.roundToInt(), feeder.top.roundToInt()) }
                                .size(with(density) { feeder.width.toDp() }, with(density) { feeder.height.toDp() })
                                .testTag("farm-feeder")
                                .semantics {
                                    contentDescription = label
                                    role = Role.Button
                                    onClick { feeding = true; true }
                                },
                        )
                    }
                    if (w.lake != null) {
                        val bounds = lake.box
                        val label = lakeText(now)
                        Box(
                            Modifier
                                .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                                .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                                .testTag("farm-lake")
                                .semantics {
                                    contentDescription = label
                                    role = Role.Button
                                    onClick { tapLake(); true }
                                },
                        )
                    }
                    w.pens.indices.forEach { i ->
                        val (col, row) = FarmMap.pens.getOrNull(i) ?: return@forEach
                        val center = grid.center(col, row)
                        val label = penText(i, now)
                        Box(
                            Modifier
                                .offset { IntOffset((center.x - spotPx / 2).roundToInt(), (center.y - spotPx / 2).roundToInt()) }
                                .size(spot)
                                .testTag("farm-pen-$i")
                                .semantics {
                                    contentDescription = label
                                    role = Role.Button
                                    onClick { tapPen(i); true }
                                },
                        )
                    }
                    // A labelled pin over each building that opens something, so it reads as a button (with a
                    // number when something waits there). Screen readers and tests use the buildings' own nodes above.
                    FarmPins(
                        listOfNotNull(
                            FarmPin(Panel.ACHIEVEMENTS.key, stringResource(Panel.ACHIEVEMENTS.label), house.box, 0),
                            FarmPin(Panel.ORDERS.key, stringResource(Panel.ORDERS.label), truck.box, deliverable),
                            FarmPin(Panel.BARN.key, stringResource(Panel.BARN.label), barn.box, 0),
                            if (w.mill != null) FarmPin(PIN_MILL, millName, mill.box, sacksReady) else null,
                            if (w.lake != null) FarmPin(PIN_LAKE, lakeName, lake.box, fishReady) else null,
                            FarmPin(PIN_SHOP, shopName, shop.box, 0),
                        ),
                        // The oven and the mailbox have no pin (they open the mill's card and the orders), but no
                        // label may cover them either, nor the feeder in the paddock.
                        listOfNotNull(if (hasOven) oven.box else null, mailbox.box, if (hasFeeder) feeder else null),
                        p, minTargetPx, pinBoxes,
                    )
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(p.surface).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (shortOfCoins) {
                BasicText(stringResource(R.string.farm_all_short), Modifier.fillMaxWidth().testTag("farm-all-short"), style = MaterialTheme.typography.bodyMedium.copy(color = p.text, textAlign = TextAlign.Center))
            }
            ActionBar {
                BigButton(
                    {
                        val t = time()
                        val (after, brought) = FarmRules.gatherAll(w, t)
                        val fed = FarmRules.hungryCount(w, t) - FarmRules.hungryCount(after, t)
                        change { FarmRules.gatherAll(it, t).first }
                        val parts = listOfNotNull(
                            if (brought.isNotEmpty()) inBarn.format(brought.entries.joinToString(", ") { "${itemNames.getValue(it.key)} ×${it.value}" }) else null,
                            if (fed > 0) fedCount.format(fed) else null,
                        )
                        if (parts.isNotEmpty()) say(parts.joinToString(" · "))
                    },
                    Modifier.testTag("farm-collect-all"), style = if (canGather) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, enabled = canGather, compact = true,
                ) { st, fg ->
                    PricedText(stringResource(R.string.farm_collect_all_shown, price(gatherCost)), stringResource(R.string.farm_collect_all_cost, gatherCost), st, fg, maxLines = 2, shrink = true, textAlign = TextAlign.Center)
                }
                BigButton(
                    { change { FarmRules.waterAll(it, time()) } },
                    Modifier.testTag("farm-water-all"), style = ButtonStyle.SECONDARY, enabled = canWaterAll, compact = true,
                ) { st, fg ->
                    PricedText(stringResource(R.string.farm_water_all_shown, price(waterCost)), stringResource(R.string.farm_water_all_cost, waterCost), st, fg, maxLines = 2, shrink = true, textAlign = TextAlign.Center)
                }
                // Buying a bed or an animal and building are occasional: they wait in the farm supply store
                // at the back right of the scene (its node above is the button for screen readers and tests).
            }
        }
    }

    if (shopping) {
        CenteredCard(stringResource(R.string.farm_shop_title), p, onClose = { shopping = false }) {
            Column(Modifier.testTag("farm-shop-menu"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (w.plots.size < FarmRules.maxPlots(w)) {
                    val cost = FarmRules.plotCost(w)
                    // With nothing growing, the button says why a bed can't be bought yet.
                    val shown = stringResource(R.string.farm_buy_plot_shown, price(cost))
                    val spoken = stringResource(R.string.farm_buy_plot, cost)
                    BigButton(
                        { shopping = false; if (FarmRules.somethingGrowing(w)) planning = true else say(sowFirst) },
                        Modifier.fillMaxWidth().testTag("farm-buy-plot"), style = ButtonStyle.SECONDARY, enabled = w.coins >= cost,
                    ) { st, fg -> PricedText(shown, spoken, st, fg, maxLines = 2, shrink = true, textAlign = TextAlign.Center) }
                }
                BigButton(
                    stringResource(R.string.farm_buy_animal), { shopping = false; buying = true }, Modifier.fillMaxWidth().testTag("farm-buy-animal"),
                    style = ButtonStyle.SECONDARY, enabled = w.pens.size < FarmRules.maxPens(w),
                )
                // What is left to build and the upgrades open to the farm; once everything is built it says
                // "Upgrades", and it goes away when nothing is left at all.
                if (FarmRules.toBuild(w).isNotEmpty() || openUpgrades(w).isNotEmpty()) {
                    val label = if (FarmRules.toBuild(w).isNotEmpty()) R.string.farm_build else R.string.farm_upgrades
                    BigButton(stringResource(label), { shopping = false; building = true }, Modifier.fillMaxWidth().testTag("farm-build"), style = ButtonStyle.SECONDARY)
                }
                // The automatic feeder, once built: the same window as a tap on its trough.
                if (FarmRules.hasFeeder(w)) {
                    MenuButton(
                        feederName, feederRoom.format(FarmRules.feederTotal(w), FarmRules.feederPortions(w)),
                        { shopping = false; feeding = true }, Modifier.testTag("farm-shop-feeder"),
                    )
                }
                BigButton(stringResource(R.string.close), { shopping = false }, Modifier.fillMaxWidth().testTag("farm-shop-close"), style = ButtonStyle.SECONDARY)
            }
        }
    }

    val index = sowing
    if (index != null) {
        val choices = FarmRules.unlocked(w).filter { it.seedCost <= w.coins }
        val options = choices.map { crop ->
            val shown = stringResource(R.string.farm_seed_shown, itemNames.getValue(crop.item), price(crop.seedCost), crop.minutes)
            val spoken = stringResource(R.string.farm_seed_option, itemNames.getValue(crop.item), crop.seedCost, crop.minutes)
            DialogButton({
                change { FarmRules.plant(it, index, crop, time()) }
                sowing = null
            }) { st, fg -> PricedText(shown, spoken, st, fg, maxLines = 2, shrink = true, textAlign = TextAlign.Center) }
        }
        val more = FarmRules.unlocked(w).size < Crop.entries.size
        val note = listOfNotNull(
            if (choices.isEmpty()) stringResource(R.string.farm_no_coins) else null,
            if (more) stringResource(R.string.farm_more_with_stars) else null,
        ).joinToString("\n").ifEmpty { null }
        BigDialog(stringResource(R.string.farm_sow_title), note, { sowing = null }, options, listOf(stringResource(R.string.cancel) to { sowing = null }))
    }
    if (planning) {
        PlotDialog(FarmRules.plotCost(w), p, onBuy = {
            val index = w.plots.size
            change { FarmRules.buyPlot(it) }
            planning = false
            fresh = index
            say(newBedHere)
        }) { planning = false }
    }
    if (building) {
        BuildDialog(w, p, onBuild = { b ->
            change { FarmRules.build(it, b, time()) }
            building = false
            say(when (b) { Building.MILL -> builtMill; Building.LAKE -> builtLake; Building.NET -> builtNet })
        }, onUpgrade = { buyUpgrade(it) }) { building = false }
    }
    if (milling && w.mill != null) {
        MillDialog(
            w, now, p,
            onGrind = { r -> change { FarmRules.grind(it, r, time()) } },
            onUpgrade = { buyUpgrade(it) },
            onMix = { milling = false; mixing = true },
            onCollect = {
                val t = time()
                val ready = FarmRules.millReady(w, t)
                change { FarmRules.collectMill(it, t) }
                milling = false
                if (ready.isNotEmpty()) say(inBarn.format(ready.entries.joinToString(", ") { "${itemNames.getValue(it.key)} ×${it.value}" }))
            },
        ) { milling = false }
    }
    if (mixing && w.mill != null) {
        MixDialog(w, p, onMix = { items ->
            val t = time()
            val result = FarmRules.tryMix(w, items, t).second
            change { FarmRules.tryMix(it, items, t).first }
            result
        }) { mixing = false; milling = true }
    }
    if (lakeMenu && w.lake != null) {
        LakeMenu(
            w, now, p,
            onFish = { lakeMenu = false; fishing = true },
            onNet = { collectNet(); lakeMenu = false },
            onUpgrades = { lakeMenu = false; lakeUpgrades = true },
        ) { lakeMenu = false }
    }
    if (feeding && FarmRules.hasFeeder(w)) {
        FeederDialog(w, p, onPut = { item, n -> change { FarmRules.putInFeeder(it, item, n, time()) } }, onTake = { item -> change { FarmRules.takeFromFeeder(it, item, 1, time()) } }) { feeding = false }
    }
    if (lakeUpgrades && w.lake != null) {
        LakeUpgradesDialog(w, p, onUpgrade = { buyUpgrade(it) }) { lakeUpgrades = false }
    }
    if (fishing && w.lake != null) {
        LakeDialog(w, now, p, change) { fishing = false }
    }
    if (buying) {
        val choices = Animal.entries.filter { it.stars <= w.stars && it.cost <= w.coins }
        val options = choices.map { a ->
            // Each animal says what it eats, so the food can be sown before it gets hungry.
            val eats = stringResource(R.string.farm_eats, itemNames.getValue(a.food))
            val shown = stringResource(R.string.farm_animal_shown, animalNames.getValue(a), price(a.cost)) + " · " + eats
            val spoken = stringResource(R.string.farm_animal_option, animalNames.getValue(a), a.cost) + " · " + eats
            DialogButton({
                change { FarmRules.buyAnimal(it, a, time()) }
                buying = false
            }) { st, fg -> PricedText(shown, spoken, st, fg, maxLines = 2, shrink = true, textAlign = TextAlign.Center) }
        }
        val more = Animal.entries.any { it.stars > w.stars }
        val note = listOfNotNull(
            if (choices.isEmpty()) stringResource(R.string.farm_no_coins) else null,
            if (more) stringResource(R.string.farm_more_with_stars) else null,
        ).joinToString("\n").ifEmpty { null }
        BigDialog(stringResource(R.string.farm_buy_animal_title), note, { buying = false }, options, listOf(stringResource(R.string.cancel) to { buying = false }))
    }
}

/**
 * Asks before a new bed is bought, with a picture of a bed growing from bare soil to the harvest,
 * one stage at a time, slowly enough to follow.
 */
@Composable
private fun PlotDialog(cost: Int, p: Palette, onBuy: () -> Unit, onCancel: () -> Unit) {
    var frame by remember { mutableIntStateOf(0) }
    val pace = currentPace
    LaunchedEffect(Unit) {
        while (true) {
            pace.wait(BED_FRAME_MS)
            frame = (frame + 1) % BED_FRAMES
        }
    }
    val picture = stringResource(R.string.farm_plot_picture)
    AppAlertDialog(
        onDismissRequest = onCancel,
        containerColor = p.surface,
        title = { DialogTitle(stringResource(R.string.farm_plot_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Canvas(Modifier.fillMaxWidth().height(150.dp).testTag("farm-plot-picture").semantics { contentDescription = picture }) { drawBedPreview(p, frame) }
                PricedText(stringResource(R.string.farm_plot_note_shown, price(cost)), stringResource(R.string.farm_plot_note, cost), MaterialTheme.typography.bodyLarge, p.text, Modifier.testTag("farm-plot-note"))
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton(stringResource(R.string.farm_plot_buy), onBuy, Modifier.fillMaxWidth().testTag("farm-plot-confirm"))
                BigButton(stringResource(R.string.cancel), onCancel, Modifier.fillMaxWidth(), style = ButtonStyle.SECONDARY)
            }
        },
    )
}

/**
 * The list of what can be built: each building with its picture, price and what is missing.
 * One that needs more stars is shown faded and can't be chosen yet.
 */
@Composable
private fun BuildDialog(w: FarmWorld, p: Palette, onBuild: (Building) -> Unit, onUpgrade: (UpgradeTrack) -> Unit, onClose: () -> Unit) {
    val upgrades = openUpgrades(w)
    val title = when {
        upgrades.isEmpty() -> R.string.farm_build_title
        FarmRules.toBuild(w).isEmpty() -> R.string.farm_upgrades
        else -> R.string.farm_build_upgrade_title
    }
    AppAlertDialog(
        onDismissRequest = onClose,
        containerColor = p.surface,
        title = { DialogTitle(stringResource(title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("farm-build-list"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FarmRules.toBuild(w).forEach { b -> BuildRow(b, w, p) { onBuild(b) } }
                if (upgrades.isNotEmpty() && FarmRules.toBuild(w).isNotEmpty()) {
                    Text(stringResource(R.string.farm_upgrades), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = p.text)
                }
                upgrades.forEach { UpgradeRow(it, w, p) { onUpgrade(it) } }
            }
        },
        confirmButton = { BigButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth(), style = ButtonStyle.SECONDARY) },
    )
}

@Composable
private fun BuildRow(b: Building, w: FarmWorld, p: Palette, onClick: () -> Unit) {
    val locked = !FarmRules.isUnlocked(w, b)
    val can = FarmRules.canBuild(w, b)
    val status = when {
        w.stars < b.stars -> stringResource(R.string.farm_build_stars, FarmRules.starsMissing(w, b))
        b.needsLake && w.lake == null -> stringResource(R.string.farm_build_needs_lake)
        w.coins < b.cost -> stringResource(R.string.farm_build_coins, b.cost - w.coins)
        else -> stringResource(R.string.farm_build_tap)
    }
    val name = stringResource(b.label)
    val free = b.cost == 0
    val priceSpoken = if (free) stringResource(R.string.farm_build_free) else stringResource(R.string.farm_build_price, b.cost)
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            // A building that still needs stars (or, for the net, the lake) is shown faded.
            .alpha(if (locked) 0.45f else 1f)
            .testTag("farm-build-${b.key}")
            .clip(shape).background(p.surfaceAlt)
            .border(BorderStroke(if (p.strongOutlines) 2.dp else 1.dp, p.outline), shape)
            .clickable(enabled = can, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = "$name · $priceSpoken · $status" }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(72.dp)) { drawBuilding(b) }
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MarqueeText(name, style = MaterialTheme.typography.titleLarge, color = p.text, maxLines = 2)
            if (free) Text(priceSpoken, style = MaterialTheme.typography.titleMedium, color = p.text)
            else PricedText(price(b.cost), priceSpoken, MaterialTheme.typography.titleMedium, p.text)
            Text(status, style = MaterialTheme.typography.bodyLarge, color = if (can) p.success else p.text)
        }
    }
}

/**
 * The upgrades the farm can see now, in a fixed order: those whose building stands and whose stars
 * the farm has, while they still have a step to buy.
 */
fun openUpgrades(w: FarmWorld): List<UpgradeTrack> = UpgradeTrack.entries.filter { FarmRules.isOpen(w, it) && FarmRules.nextStep(w, it) != null }

/**
 * One upgrade in a list: its picture, its name and what the next step does ("Now: A bait every
 * 30 min", "Next: A bait every 29 min"), its price next to the coin, and in words whether it can
 * be bought ("Coins missing: 40"). The whole row is the button; without the coins it rests and
 * nothing is charged.
 */
@Composable
fun UpgradeRow(track: UpgradeTrack, w: FarmWorld, p: Palette, onClick: () -> Unit) {
    val step = FarmRules.nextStep(w, track)
    val name = stringResource(track.label)
    val shape = RoundedCornerShape(16.dp)
    val can = FarmRules.canUpgrade(w, track)
    // A lake step changes a few things at once: each is named, with its value now and after.
    val labels = UpgradeKind.entries.associateWith { stringResource(it.label) }
    val values = UpgradeKind.entries.associateWith { stringResource(it.value) }
    val after = step?.let { FarmRules.withStep(w, it) }
    val what = step?.changes?.joinToString(" · ") { labels.getValue(it) }
    val now = step?.let { st -> stringResource(R.string.farm_up_now, st.changes.joinToString(" · ") { values.getValue(it).format(FarmRules.upgradeValue(w, it)) }) }
    val next = step?.let { st -> stringResource(R.string.farm_up_next, st.changes.joinToString(" · ") { values.getValue(it).format(FarmRules.upgradeValue(after!!, it)) }) }
    val status = when {
        step == null -> stringResource(R.string.farm_up_done)
        !can -> stringResource(R.string.farm_build_coins, FarmRules.upgradeCoinsMissing(w, track))
        else -> stringResource(R.string.farm_up_tap)
    }
    val priceSpoken = step?.let { stringResource(R.string.farm_build_price, it.cost) }
    val spoken = listOfNotNull(name, what, now, next, priceSpoken, status).joinToString(" · ")
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("farm-upgrade-${track.key}")
            .clip(shape).background(p.surfaceAlt)
            .border(BorderStroke(if (p.strongOutlines) 2.dp else 1.dp, p.outline), shape)
            .clickable(enabled = can, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = spoken
                if (can) onClick { onClick(); true }
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(64.dp)) { drawUpgrade(track, p) }
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MarqueeText(name, style = MaterialTheme.typography.titleLarge, color = p.text, maxLines = 2)
            if (what != null) Text(what, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text)
            if (now != null) Text(now, style = MaterialTheme.typography.bodyLarge, color = p.text)
            if (next != null) Text(next, Modifier.testTag("farm-upgrade-${track.key}-next"), style = MaterialTheme.typography.bodyLarge, color = p.text)
            if (step != null && priceSpoken != null) PricedText(price(step.cost), priceSpoken, MaterialTheme.typography.titleMedium, p.text, Modifier.testTag("farm-upgrade-${track.key}-price"))
            Text(status, Modifier.testTag("farm-upgrade-${track.key}-status"), style = MaterialTheme.typography.bodyLarge, color = if (can) p.success else p.text)
        }
    }
}

/** The picture of an upgrade in the list. */
private fun DrawScope.drawUpgrade(track: UpgradeTrack, p: Palette) {
    when (track) {
        UpgradeTrack.SOIL -> drawFitted(FarmSprites.earthworm.adaptedTo(p))
        UpgradeTrack.BEDS -> drawBedPreview(p, BED_FRAMES - 1)
        UpgradeTrack.PASTURE -> drawFitted(FarmSprites.grassTuft.adaptedTo(p))
        UpgradeTrack.PENS -> drawFitted(FarmSprites.animals.getValue(Animal.SHEEP)[0].adaptedTo(p))
        UpgradeTrack.MILL -> drawFitted(FarmSprites.mill[0])
        UpgradeTrack.OVEN -> drawFitted(FarmBuildingArt.oven)
        UpgradeTrack.FEEDER -> drawFitted(FarmSprites.troughFull.adaptedTo(p))
        UpgradeTrack.LAKE -> drawFitted(FarmSprites.rod.adaptedTo(p))
        UpgradeTrack.NET -> drawLakeWithNet()
    }
}

/** The picture of a building in the list. */
private fun DrawScope.drawBuilding(b: Building) {
    when (b) {
        Building.MILL -> drawFitted(FarmSprites.mill[0])
        Building.LAKE -> drawFitted(FarmSprites.pond)
        Building.NET -> drawLakeWithNet()
    }
}

/**
 * The mill's card: what it is doing and its queue, then every recipe the farm knows (the basic
 * ones, the feed for the animals and the secret recipes already found) with its ingredients and
 * how many the barn has. A recipe that can't be made says why on its own button (an ingredient
 * missing, a full queue, or a recipe too big for the mill yet). Below, how many secret recipes
 * were found (never what they need) and the button to try a mix.
 */
@Composable
private fun MillDialog(
    w: FarmWorld, now: Long, p: Palette, onGrind: (Recipe) -> Unit, onUpgrade: (UpgradeTrack) -> Unit, onMix: () -> Unit,
    onCollect: () -> Unit, onClose: () -> Unit,
) {
    val itemNames = Item.entries.associateWith { stringResource(it.label) }
    val job = FarmRules.millCurrent(w, now)
    val done = FarmRules.millReady(w, now)
    val readyText = stringResource(R.string.farm_pen_ready)
    val lessMinute = stringResource(R.string.farm_less_minute)
    val minutesLeft = stringResource(R.string.farm_minutes_left)
    val left = FarmRules.millRemainingMs(w, now).let { ms -> ((ms + 59_999L) / 60_000L).toInt().let { if (it <= 1) lessMinute else minutesLeft.format(it) } }
    val status = when {
        done.isNotEmpty() -> done.entries.joinToString(", ") { readyText.format(itemNames.getValue(it.key), it.value) }
        job != null -> stringResource(if (job.kind.baked) R.string.farm_mill_baking else R.string.farm_mill_working, itemNames.getValue(job.kind.output), left)
        else -> stringResource(R.string.farm_mill_idle)
    }
    val full = !FarmRules.millHasRoom(w)
    AppAlertDialog(
        onDismissRequest = onClose,
        containerColor = p.surface,
        title = { DialogTitle(stringResource(R.string.farm_building_mill)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("farm-mill-card"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(status, Modifier.testTag("farm-mill-status"), style = MaterialTheme.typography.titleMedium, color = p.text)
                if (job != null) {
                    val progress = FarmRules.millProgress(w, now)
                    Canvas(Modifier.fillMaxWidth().height(12.dp).testTag("farm-mill-bar")) {
                        drawRoundRect(p.outline.copy(alpha = 0.35f), Offset.Zero, size, CornerRadius(size.height / 2))
                        drawRoundRect(p.primary, Offset.Zero, Size(size.width * progress, size.height), CornerRadius(size.height / 2))
                    }
                }
                if (done.isNotEmpty()) BigButton(stringResource(R.string.farm_collect_all), onCollect, Modifier.fillMaxWidth().testTag("farm-mill-collect"), compact = true)
                Text(
                    stringResource(R.string.farm_mill_queue, FarmRules.millJobs(w), FarmRules.millQueue(w)),
                    Modifier.testTag("farm-mill-queue"), style = MaterialTheme.typography.bodyLarge, color = p.text,
                )
                if (FarmRules.millAtOnce(w) > 1) {
                    Text(
                        stringResource(R.string.farm_mill_at_once, FarmRules.millGrinding(w, now), FarmRules.millAtOnce(w)),
                        Modifier.testTag("farm-mill-at-once"), style = MaterialTheme.typography.bodyLarge, color = p.text,
                    )
                }
                // Trying a mix comes first: it is how the secret recipes are found.
                val found = FarmRules.secretRecipes.count { FarmRules.isKnown(w, it) }
                Text(
                    stringResource(R.string.farm_secrets_found, found, FarmRules.secretRecipes.size),
                    Modifier.testTag("farm-mill-secrets"), style = MaterialTheme.typography.titleMedium, color = p.text,
                )
                MenuButton(stringResource(R.string.farm_mix_open), null, onMix, Modifier.testTag("farm-mill-mix"))
                FarmRules.knownRecipes(w).forEach { r -> RecipeCard(r, w, p, full, itemNames) { onGrind(r) } }
                // The mill's own upgrades, at the end of its card (they are also in the Build list): its
                // steps and the wood-fired oven next to it (backlog item 32).
                for (track in listOf(UpgradeTrack.MILL, UpgradeTrack.OVEN)) if (track in openUpgrades(w)) UpgradeRow(track, w, p) { onUpgrade(track) }
            }
        },
        confirmButton = { BigButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth().testTag("farm-mill-close"), style = ButtonStyle.SECONDARY) },
    )
}

/** One recipe the farm knows, in the mill's card: what it makes, each ingredient with how many the barn has, and its button. */
@Composable
private fun RecipeCard(r: Recipe, w: FarmWorld, p: Palette, full: Boolean, itemNames: Map<Item, String>, onGrind: () -> Unit) {
    val missing = FarmRules.missingItems(w, r)
    val can = FarmRules.canGrind(w, r)
    Card(Modifier.testTag("farm-recipe-${r.key}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemIcon(r.output, p)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(itemNames.getValue(r.output), style = MaterialTheme.typography.titleMedium, color = p.text)
                if (r.kind == RecipeKind.SECRET) {
                    Text(stringResource(R.string.farm_recipe_secret), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = p.text)
                }
                Text(stringResource(R.string.farm_minutes_left, r.minutes), style = MaterialTheme.typography.bodyLarge, color = p.text)
            }
        }
        r.ingredients.entries.forEachIndexed { k, (item, n) ->
            val have = w.count(item)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemIcon(item, p)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(stringResource(R.string.farm_mill_need, itemNames.getValue(item), n), style = MaterialTheme.typography.titleMedium, color = p.text)
                    Text(
                        stringResource(R.string.farm_in_barn, have.toString()),
                        Modifier.testTag(if (k == 0) "farm-recipe-${r.key}-have" else "farm-recipe-${r.key}-have-${item.key}"),
                        style = MaterialTheme.typography.bodyLarge, color = if (have >= n) p.success else p.text,
                    )
                }
            }
        }
        // The button stays in view and says what is missing, instead of just fading.
        val first = missing.entries.firstOrNull()
        // A baked recipe waits for the wood-fired oven, and then says Bake instead of Grind (backlog item 32).
        val label = when {
            FarmRules.needsOven(w, r) -> stringResource(R.string.farm_oven_needed)
            !FarmRules.fitsMill(w, r) -> stringResource(R.string.farm_mill_too_small)
            full -> stringResource(R.string.farm_mill_full)
            first != null -> stringResource(R.string.farm_mill_missing, itemNames.getValue(first.key), first.value)
            r.baked -> stringResource(R.string.farm_oven_bake)
            else -> stringResource(R.string.farm_mill_grind)
        }
        BigButton(label, onGrind, Modifier.fillMaxWidth().testTag("farm-grind-${r.key}"), style = if (can) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, enabled = can, compact = true)
    }
}

/**
 * Trying a mix in the mill, the way the secret recipes are found: every item in the barn is a big
 * button to choose (up to as many as the mill can mix), and "Grind the mix" tries them. A mix that
 * is a recipe starts at once (a secret one is found: "Discovery!"); anything else uses nothing and
 * says so kindly, so trying never costs anything. The ingredients of a secret recipe are never shown.
 */
@Composable
private fun MixDialog(w: FarmWorld, p: Palette, onMix: (Set<Item>) -> MixResult, onClose: () -> Unit) {
    val itemNames = Item.entries.associateWith { stringResource(it.label) }
    val max = FarmRules.recipeIngredients(w)
    var chosen by remember { mutableStateOf(emptySet<Item>()) }
    var result by remember { mutableStateOf<String?>(null) }
    val stock = Item.entries.filter { w.count(it) > 0 }
    // What ran out of the barn can't stay chosen.
    val picked = chosen.filter { w.count(it) > 0 }.toSet()
    val nothing = stringResource(R.string.farm_mix_nothing)
    val foundText = stringResource(R.string.farm_mix_found)
    val startedText = stringResource(R.string.farm_mix_started)
    val bakingText = stringResource(R.string.farm_mix_baking)
    val foundOvenText = stringResource(R.string.farm_mix_found_oven)
    val needsOvenText = stringResource(R.string.farm_mix_needs_oven)
    val missingText = stringResource(R.string.farm_mill_missing)
    val fullText = stringResource(R.string.farm_mix_full)
    val limitText = stringResource(R.string.farm_mix_limit, max)
    AppAlertDialog(
        onDismissRequest = onClose,
        containerColor = p.surface,
        title = { DialogTitle(stringResource(R.string.farm_mix_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("farm-mix-card"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.farm_mix_hint, max), style = MaterialTheme.typography.bodyLarge, color = p.text)
                Text(stringResource(R.string.farm_mix_tip), style = MaterialTheme.typography.bodyLarge, color = p.text)
                result?.let {
                    Text(
                        it, Modifier.fillMaxWidth().testTag("farm-mix-result").semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text,
                    )
                }
                Text(stringResource(R.string.farm_mix_chosen, picked.size, max), Modifier.testTag("farm-mix-chosen"), style = MaterialTheme.typography.titleMedium, color = p.text)
                if (picked.size >= max) Text(limitText, style = MaterialTheme.typography.bodyLarge, color = p.text)
                if (stock.isEmpty()) Text(stringResource(R.string.farm_barn_empty), style = MaterialTheme.typography.bodyLarge, color = p.text)
                stock.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { item ->
                            val on = item in picked
                            MixChoice(item, itemNames.getValue(item), w.count(item), on, on || picked.size < max, p, Modifier.weight(1f)) {
                                chosen = if (on) picked - item else picked + item
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton(
                    stringResource(R.string.farm_mix_grind),
                    {
                        result = when (val r = onMix(picked)) {
                            is MixResult.Started -> {
                                chosen = emptySet()
                                val name = itemNames.getValue(r.recipe.output)
                                when {
                                    r.found -> foundText.format(name)
                                    r.recipe.baked -> bakingText.format(name)
                                    else -> startedText.format(name)
                                }
                            }
                            // Found or known, a baked recipe waits for the oven, and nothing was used (backlog item 32).
                            is MixResult.NeedsOven -> {
                                chosen = emptySet()
                                (if (r.found) foundOvenText else needsOvenText).format(itemNames.getValue(r.recipe.output))
                            }
                            is MixResult.Missing -> r.items.entries.first().let { missingText.format(itemNames.getValue(it.key), it.value) }
                            MixResult.Full -> fullText
                            MixResult.TooMany -> limitText
                            MixResult.NoRecipe, MixResult.NoMill -> nothing
                        }
                    },
                    Modifier.fillMaxWidth().testTag("farm-mix-grind"), enabled = picked.isNotEmpty(),
                )
                BigButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth().testTag("farm-mix-close"), style = ButtonStyle.SECONDARY)
            }
        },
    )
}

/**
 * One item of the barn to choose for a mix: its picture, name and how many there are. Chosen, it
 * gets a thick frame and a check mark (never only a colour); it says so to screen readers too.
 */
@Composable
private fun MixChoice(item: Item, name: String, count: Int, on: Boolean, enabled: Boolean, p: Palette, modifier: Modifier, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val spoken = stringResource(R.string.farm_mix_item, name, count)
    Row(
        modifier
            .heightIn(min = 56.dp)
            .testTag("farm-mix-${item.key}")
            .clip(shape)
            .background(if (on) p.highlight else p.surfaceAlt)
            .border(BorderStroke(if (on) 4.dp else if (p.strongOutlines) 2.dp else 1.dp, if (on) p.primary else p.outline), shape)
            .alpha(if (enabled) 1f else 0.45f)
            .toggleable(value = on, enabled = enabled, role = Role.Checkbox) { onToggle() }
            .semantics { contentDescription = spoken }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemIcon(item, p)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            MarqueeText(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.Normal), color = p.text, maxLines = 2)
            Text("×$count", style = MaterialTheme.typography.bodyLarge, color = p.text)
        }
        if (on) Text("✓", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = p.text)
    }
}

/**
 * What a tap on the lake opens: a short list of big buttons, one per thing the lake does. Fish
 * (with the baits in the tin), the net with its fish (a tap takes them to the barn; only once the
 * net is placed) and the lake's upgrades (only while one is left), then Close. It floats in the
 * middle of the screen, in front of the farm, where a thumb reaches all its buttons (see
 * [CenteredCard]).
 */
@Composable
private fun LakeMenu(w: FarmWorld, now: Long, p: Palette, onFish: () -> Unit, onNet: () -> Unit, onUpgrades: () -> Unit, onClose: () -> Unit) {
    val lessMinute = stringResource(R.string.farm_less_minute)
    val minutesLeft = stringResource(R.string.farm_minutes_left)
    fun left(ms: Long): String = ((ms + 59_999L) / 60_000L).toInt().let { if (it <= 1) lessMinute else minutesLeft.format(it) }.replace(' ', ' ')
    val baits = stringResource(R.string.farm_fishing_baits, FarmRules.baits(w, now), FarmRules.baitMax(w))
    val upgrades = openUpgrades(w).filter { it == UpgradeTrack.LAKE || it == UpgradeTrack.NET }
    CenteredCard(stringResource(R.string.farm_building_lake), p, onClose) {
        Column(Modifier.testTag("farm-lake-menu"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MenuButton(stringResource(R.string.farm_lake_fish), baits, onFish, Modifier.testTag("farm-lake-fish"), primary = true)
            if (w.lake?.net != null) {
                val inNet = FarmRules.netWaiting(w, now)
                val status = if (inNet > 0) stringResource(R.string.farm_net_waiting, inNet) else stringResource(R.string.farm_net_next, left(FarmRules.netRemainingMs(w, now)))
                // Resting (but in view) while the net is still fishing: it says when the next fish comes.
                MenuButton(stringResource(R.string.farm_building_net), status, onNet, Modifier.testTag("farm-lake-net"), enabled = inNet > 0)
            }
            if (upgrades.isNotEmpty()) MenuButton(stringResource(R.string.farm_lake_upgrades), null, onUpgrades, Modifier.testTag("farm-lake-upgrades"))
            Spacer(Modifier.height(4.dp))
            BigButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth().testTag("farm-lake-close"), style = ButtonStyle.SECONDARY)
        }
    }
}

/**
 * A small card of buttons that floats in the middle of the screen, in front of the farm: the
 * dialog takes the whole window and places the card at its centre itself, so it is centred
 * whatever the window does (and in the screenshots too). A tap outside the card closes it, like
 * the back button. It scrolls if the text is so large that it does not fit.
 */
@Composable
private fun CenteredCard(title: String, p: Palette, onClose: () -> Unit, content: @Composable () -> Unit) {
    AppDialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            // Plain tap detection (not clickable), so the card's buttons keep their own meaning for screen readers.
            Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } },
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                Modifier.padding(24.dp).widthIn(max = 420.dp).fillMaxWidth()
                    // Taps on the card itself do not close it.
                    .pointerInput(Unit) { detectTapGestures { } },
                shape = RoundedCornerShape(28.dp), color = p.surface, shadowElevation = 8.dp,
                border = if (p.strongOutlines) BorderStroke(3.dp, p.outline) else null,
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    DialogTitle(title)
                    content()
                }
            }
        }
    }
}

/** A big full-width button with its name and, below it, a line saying how things are (the baits, the fish in the net). */
@Composable
private fun MenuButton(title: String, detail: String?, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false, enabled: Boolean = true) {
    BigButton(onClick, modifier.fillMaxWidth(), style = if (primary && enabled) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, enabled = enabled) { st, fg ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = st, color = fg, textAlign = TextAlign.Center)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyLarge, color = fg, textAlign = TextAlign.Center)
        }
    }
}

/**
 * The automatic feeder: how full it is, then one card for each food of the animals the farm has
 * (their crop and their feed), with how much is in the feeder and in the barn and big buttons to
 * take one out, put one in, or put in all that fits. The hungry animals eat from it by themselves.
 */
@Composable
private fun FeederDialog(w: FarmWorld, p: Palette, onPut: (Item, Int) -> Unit, onTake: (Item) -> Unit, onClose: () -> Unit) {
    val foods = FarmRules.feederFoods(w)
    val animalNames = Animal.entries.associateWith { stringResource(it.label) }
    AppAlertDialog(
        onDismissRequest = onClose,
        containerColor = p.surface,
        title = { DialogTitle(stringResource(R.string.farm_feeder_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("farm-feeder-list"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.farm_feeder_help), style = MaterialTheme.typography.bodyLarge, color = p.text)
                Text(
                    stringResource(R.string.farm_feeder_room, FarmRules.feederTotal(w), FarmRules.feederPortions(w)),
                    Modifier.testTag("farm-feeder-room"), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text,
                )
                if (FarmRules.feederRoom(w) == 0) Text(stringResource(R.string.farm_feeder_full), style = MaterialTheme.typography.bodyLarge, color = p.text)
                if (foods.isEmpty()) Text(stringResource(R.string.farm_feeder_no_animals), style = MaterialTheme.typography.titleMedium, color = p.text)
                foods.forEach { item ->
                    val name = stringResource(item.label)
                    val eaters = Animal.entries.filter { (it.food == item || it.feed == item) && w.pens.any { pen -> pen.kind == it } }
                    Card(Modifier.testTag("farm-feeder-${item.key}")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ItemIcon(item, p)
                            Spacer(Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text)
                                if (eaters.isNotEmpty()) Text(stringResource(R.string.farm_feeder_for, eaters.joinToString(", ") { animalNames.getValue(it) }), style = MaterialTheme.typography.bodyLarge, color = p.text)
                                Text(
                                    stringResource(R.string.farm_feeder_row, w.inFeeder(item), w.count(item)),
                                    Modifier.testTag("farm-feeder-count-${item.key}"), style = MaterialTheme.typography.bodyLarge, color = p.text,
                                )
                            }
                        }
                        val takeSpoken = stringResource(R.string.farm_feeder_take_spoken, name)
                        val putSpoken = stringResource(R.string.farm_feeder_put_spoken, name)
                        val allSpoken = stringResource(R.string.farm_feeder_put_all_spoken, name)
                        val canPut = FarmRules.canPutInFeeder(w, item)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BigButton(
                                stringResource(R.string.farm_feeder_take), { onTake(item) },
                                Modifier.weight(1f).testTag("farm-feeder-take-${item.key}").semantics { contentDescription = takeSpoken },
                                style = ButtonStyle.SECONDARY, enabled = w.inFeeder(item) > 0, compact = true,
                            )
                            BigButton(
                                stringResource(R.string.farm_feeder_put), { onPut(item, 1) },
                                Modifier.weight(1f).testTag("farm-feeder-put-${item.key}").semantics { contentDescription = putSpoken },
                                style = ButtonStyle.SECONDARY, enabled = canPut, compact = true,
                            )
                            BigButton(
                                stringResource(R.string.farm_feeder_put_all), { onPut(item, Int.MAX_VALUE) },
                                Modifier.weight(1f).testTag("farm-feeder-all-${item.key}").semantics { contentDescription = allSpoken },
                                style = ButtonStyle.SECONDARY, enabled = canPut, compact = true,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { BigButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth().testTag("farm-feeder-close"), style = ButtonStyle.SECONDARY) },
    )
}

/** The lake's and the net's upgrades, from the lake's menu (they are also in the Build list). */
@Composable
private fun LakeUpgradesDialog(w: FarmWorld, p: Palette, onUpgrade: (UpgradeTrack) -> Unit, onClose: () -> Unit) {
    AppAlertDialog(
        onDismissRequest = onClose,
        containerColor = p.surface,
        title = { DialogTitle(stringResource(R.string.farm_lake_upgrades)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("farm-lake-upgrade-list"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val open = openUpgrades(w)
                for (track in listOf(UpgradeTrack.LAKE, UpgradeTrack.NET)) if (track in open) UpgradeRow(track, w, p) { onUpgrade(track) }
                if (UpgradeTrack.LAKE !in open && UpgradeTrack.NET !in open) Text(stringResource(R.string.farm_up_done), style = MaterialTheme.typography.titleMedium, color = p.text)
            }
        },
        confirmButton = { BigButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth().testTag("farm-lake-upgrades-close"), style = ButtonStyle.SECONDARY) },
    )
}

/**
 * One rod while the fishing card is open: its [cast] (null while the rod rests), the fish just
 * [caught] on it, or whether the last fish [escaped].
 */
private data class FishingLine(val cast: Cast? = null, val caught: Fish? = null, val escaped: Boolean = false)

/**
 * The fishing card, only for fishing. At the top one line says how it works (tap the scene to cast
 * and to reel in), then the bait tin and when the next bait comes. Below, one scene per rod, and
 * each scene is its own button: a tap casts the rod, and a tap while the fish bites pulls it in.
 * One rod is one big scene; two sit side by side; three are one centred on top and two below; four
 * make a 2 × 2 grid. Each scene shows its state in the picture (the float on the water, the bright
 * ring of a bite, the fish caught, faded without bait), screen readers hear it ("Rod 2: a fish is
 * biting, tap to pull", the bite read out politely), and a bite is also felt. A fish not pulled in
 * time just swims away; nothing is ever lost, and closing the card gives back every bait still in
 * the water.
 */
@Composable
private fun LakeDialog(w: FarmWorld, now: Long, p: Palette, change: ((FarmWorld) -> FarmWorld) -> Unit, onClose: () -> Unit) {
    val clock = LocalFarmClock.current
    val random = LocalFarmRandom.current
    val haptics = currentHaptics
    val pace = currentPace
    val motion = currentMotion
    // A calmer pace or gentler motion gives more time to pull, never less than the normal time.
    val window = maxOf(1f, pace.factor, motion.duration)
    val count = FarmRules.lines(w)
    // Room for every rod the lake may ever have; only the first [count] are shown.
    val lines = remember { mutableStateListOf<FishingLine>().apply { repeat(FarmUpgradeValues.MAX_LINES) { add(FishingLine()) } } }
    val anyCast = lines.any { it.cast != null }
    var at by remember { mutableLongStateOf(clock.now()) }
    LaunchedEffect(anyCast) {
        while (true) {
            at = clock.now()
            delay(if (anyCast) LOOK_MS else TICK_MS)
        }
    }
    val t = maxOf(at, now)
    val phases = lines.map { line -> line.cast?.let { FarmRules.bobber(it, t, window) } }
    LaunchedEffect(phases) {
        // The bite is shown, read out and felt: never by sound alone.
        if (Bobber.BITE in phases) haptics.nudge()
        phases.forEachIndexed { i, phase -> if (phase == Bobber.GONE) lines[i] = FishingLine(escaped = true) }
    }
    var bob by remember { mutableIntStateOf(0) }
    LaunchedEffect(motion) {
        if (motion != Motion.NONE) {
            while (true) {
                pace.wait((RIPPLE_STEP_MS * motion.duration).toLong())
                bob++
            }
        }
    }
    val lessMinute = stringResource(R.string.farm_less_minute)
    val minutesLeft = stringResource(R.string.farm_minutes_left)
    // The number keeps its unit on the same line, even at the largest text.
    fun left(ms: Long): String =
        ((ms + 59_999L) / 60_000L).toInt().let { if (it <= 1) lessMinute else minutesLeft.format(it) }.replace(' ', ' ')
    val baits = FarmRules.baits(w, t)
    fun viewOf(i: Int): FishingView {
        val line = lines[i]
        return when {
            phases[i] == Bobber.WAITING -> FishingView.WAITING
            phases[i] == Bobber.BITE -> FishingView.BITE
            line.caught != null -> FishingView.CAUGHT
            line.escaped -> FishingView.GONE
            else -> FishingView.IDLE
        }
    }
    val nextBaitMs = FarmRules.nextBaitMs(w, t)
    val nextBait = stringResource(R.string.farm_fishing_next_bait, left(nextBaitMs))
    val sayIdle = stringResource(R.string.farm_fishing_scene_idle)
    val sayWaiting = stringResource(R.string.farm_fishing_scene_waiting)
    val sayBite = stringResource(R.string.farm_fishing_scene_bite)
    val sayCaught = stringResource(R.string.farm_fishing_scene_caught)
    val sayGone = stringResource(R.string.farm_fishing_scene_gone)
    val sayNoBait = stringResource(R.string.farm_fishing_scene_no_bait, left(nextBaitMs))
    val fishNames = Fish.entries.associateWith { stringResource(it.item.label) }
    val rodState = stringResource(R.string.farm_fishing_rod_state)

    /** What a tap on scene [i] does now: pull while the fish bites, cast while the rod rests and there is bait, and otherwise nothing. */
    fun canTap(i: Int): Boolean = phases[i] == Bobber.BITE || phases[i] == null && baits > 0
    fun tap(i: Int) {
        val tt = clock.now()
        when {
            phases[i] == Bobber.BITE -> {
                val c = lines[i].cast ?: return
                var fish: Fish? = null
                change { cur -> FarmRules.pull(cur, c, tt, window).also { fish = it.second }.first }
                val got = fish
                lines[i] = if (got != null) FishingLine(caught = got) else FishingLine(escaped = true)
            }
            phases[i] == null && baits > 0 -> {
                var made: Cast? = null
                change { cur -> FarmRules.cast(cur, tt, random, pace.factor)?.also { made = it.second }?.first ?: cur }
                made?.let { lines[i] = FishingLine(cast = it) }
            }
            else -> return
        }
        at = tt
    }

    /** What scene [i] says to screen readers: its rod and its state, with what a tap does. */
    fun spokenOf(i: Int): String {
        val state = when (viewOf(i)) {
            FishingView.WAITING -> sayWaiting
            FishingView.BITE -> sayBite
            FishingView.CAUGHT -> sayCaught.format(fishNames.getValue(lines[i].caught!!))
            FishingView.GONE -> if (baits > 0) sayGone else sayNoBait
            FishingView.IDLE -> if (baits > 0) sayIdle else sayNoBait
        }
        return rodState.format(i + 1, state)
    }

    @Composable
    fun Scene(i: Int, modifier: Modifier) {
        val view = viewOf(i)
        val can = canTap(i)
        val said = spokenOf(i)
        val shape = RoundedCornerShape(14.dp)
        // The frame says what a tap does: bright and thick for a bite, the button colour when it can cast, thin when it waits.
        val (frame, width) = when {
            view == FishingView.BITE -> p.highlight to 5.dp
            can -> p.primary to 3.dp
            else -> p.outline to if (p.strongOutlines) 2.dp else 1.dp
        }
        Box(
            modifier
                .testTag("farm-fishing-line-$i")
                .clip(shape)
                .border(BorderStroke(width, frame), shape)
                // Without bait the rod rests: its scene is faded until a bait comes back.
                .alpha(if (view == FishingView.IDLE && baits == 0 || view == FishingView.GONE && baits == 0) 0.5f else 1f)
                .clickable(enabled = can, role = Role.Button) { tap(i) }
                .clearAndSetSemantics {
                    contentDescription = said
                    role = Role.Button
                    liveRegion = LiveRegionMode.Polite
                    if (can) onClick { tap(i); true }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) { drawFishing(p, view, if (motion == Motion.NONE) 0 else bob + i, lines[i].caught?.item) }
        }
    }

    val close = {
        // Closed before anything was caught: each bait in the water goes back to the tin.
        val pending = lines.count { it.cast != null }
        if (pending > 0) change { cur -> (1..pending).fold(cur) { acc, _ -> FarmRules.returnBait(acc, clock.now()) } }
        lines.indices.forEach { lines[it] = FishingLine() }
        onClose()
    }
    AppAlertDialog(
        onDismissRequest = close,
        containerColor = p.surface,
        title = { DialogTitle(stringResource(R.string.farm_fishing_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("farm-fishing-card"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.farm_fishing_tap_scene), Modifier.testTag("farm-fishing-hint"), style = MaterialTheme.typography.bodyLarge, color = p.text)
                Text(
                    stringResource(R.string.farm_fishing_baits, baits, FarmRules.baitMax(w)),
                    Modifier.testTag("farm-fishing-baits"), style = MaterialTheme.typography.titleMedium, color = p.text,
                )
                if (nextBaitMs > 0) Text(nextBait, Modifier.testTag("farm-fishing-next-bait"), style = MaterialTheme.typography.bodyLarge, color = p.text)
                val gap = 8.dp
                when (count) {
                    1 -> Scene(0, Modifier.fillMaxWidth().height(170.dp))
                    else -> {
                        // Rows of two; with three, the first rod has a row of its own, centred, at the same size.
                        val rows = if (count == 3) listOf(listOf(0), listOf(1, 2)) else (0 until count).chunked(2)
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            // Every scene is half the width, so a lone one in its row is centred at the same size.
                            val side = (maxWidth - gap) / 2
                            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                                rows.forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
                                        row.forEach { i -> Scene(i, Modifier.width(side).aspectRatio(1.25f)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            BigButton(stringResource(R.string.close), close, Modifier.fillMaxWidth().testTag("farm-fishing-close"), style = ButtonStyle.SECONDARY)
        },
    )
}

// ---------------------------------------------------------------------------------------------
// Orders and the barn.
// ---------------------------------------------------------------------------------------------

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.surfaceAlt)
            .border(BorderStroke(if (p.strongOutlines) 2.dp else 1.dp, p.outline), RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun ItemIcon(item: Item, p: Palette) {
    Canvas(Modifier.size(40.dp)) { drawProduct(item) }
}

@Composable
private fun OrdersTab(w: FarmWorld, now: Long, time: () -> Long, p: Palette, change: ((FarmWorld) -> FarmWorld) -> Unit, say: (String?) -> Unit) {
    val scroll = rememberScrollState()
    val skips = FarmRules.skipsLeft(w, now)
    val lessMinute = stringResource(R.string.farm_less_minute)
    val minutesLeft = stringResource(R.string.farm_minutes_left)
    val newOrder = stringResource(R.string.farm_new_order)
    // The number keeps its unit on the same line, even at the largest text.
    fun left(ms: Long): String =
        ((ms + 59_999L) / 60_000L).toInt().let { if (it <= 1) lessMinute else minutesLeft.format(it) }.replace(' ', '\u00A0')
    // The cards on screen: a delivered order leaves as its own card and the next one comes in as a
    // new card, instead of the same card changing what it says (only the screen keeps this).
    var deck by remember { mutableStateOf(OrderDeck.of(w.orders.size)) }
    val shown = if (deck.fits(w.orders)) deck else OrderDeck.of(w.orders.size)
    // Applies [rule] to the latest farm and, when it changed the board, moves the cards with [move].
    fun act(rule: (FarmWorld) -> FarmWorld, move: OrderDeck.(FarmWorld) -> OrderDeck): Boolean {
        var before: FarmWorld? = null
        change { old -> rule(old).also { if (it != old) before = old } }
        val old = before ?: return false
        deck = (if (deck.fits(old.orders)) deck else OrderDeck.of(old.orders.size)).move(old)
        return true
    }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Special orders first: they are few, stay until delivered and are not part of the usual three.
        w.specials.forEachIndexed { i, order -> SpecialOrderCard(i, order, w, now, time, p, change, say) }
        // While a charge of "Another order" is on its way, when it comes back.
        if (skips < FarmRules.SKIPS && w.orders.isNotEmpty()) {
            Text(
                stringResource(R.string.farm_skip_next, left(FarmRules.nextSkipMs(w, now))), Modifier.testTag("farm-skip-next"),
                style = MaterialTheme.typography.bodyLarge, color = p.text,
            )
        }
        var live = 0
        shown.cards.forEach { card ->
            val i = if (card.departure == null) live++ else -1
            key(card.key) {
                MovingOrderCard(card, p, onGone = { deck = deck.removed(card.key) }) {
                    val order = card.order ?: w.orders.getOrNull(i)
                    if (order != null) {
                        val note = if (order.kind != null) stringResource(R.string.farm_animals_delivered, order.coins) else stringResource(R.string.farm_delivered, order.coins)
                        OrderCardBody(
                            i, order, card.before ?: w, now, p, skips,
                            deliver = { if (act({ FarmRules.deliver(it, i, time()) }) { this.delivered(i, it) }) say("$note $newOrder") },
                            skip = { if (act({ FarmRules.skip(it, i, time()) }) { this.skipped(i, it) }) say(newOrder) },
                        )
                    }
                }
            }
        }
    }
}

/** How long a delivered card shows its stamp before it leaves (scaled by the pace). */
private const val STAMP_MS = 900L

/** How long the stamp takes to land, and a card to leave or come in (scaled by the motion). */
private const val STAMP_IN_MS = 250
private const val CARD_MOVE_MS = 500

/**
 * An order card that comes in and leaves on its own: a delivered order first shows a stamp
 * ("Delivered" or "Sold", with a tick) over the card, then the card slides away, fades and closes
 * its gap; the new order opens its place and fades in. "Another order" skips the stamp. With
 * movement off nothing moves: the stamp still shows for a moment and the cards just swap.
 * [onGone] is called once a card that left is out of sight.
 */
@Composable
private fun MovingOrderCard(card: DeckCard, p: Palette, onGone: () -> Unit, content: @Composable () -> Unit) {
    val motion = currentMotion
    val pace = currentPace
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // 1: in place; 0: away (no height, no colour).
    val there = remember { Animatable(if (card.arrival == Arrival.OPENED) 1f else 0f) }
    var stamped by remember { mutableStateOf(false) }
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(card.departure) {
        when (card.departure) {
            Departure.DELIVERED -> {
                stamped = true
                pace.wait(STAMP_MS)
                there.animateTo(0f, motion.spec(CARD_MOVE_MS))
                gone()
            }
            Departure.SKIPPED -> {
                there.animateTo(0f, motion.spec(CARD_MOVE_MS))
                gone()
            }
            null -> if (there.value < 1f) {
                // After a delivery the new order waits for the stamp, so the two do not mix.
                if (card.arrival == Arrival.AFTER_DELIVERY) pace.wait(STAMP_MS)
                there.animateTo(1f, motion.spec(CARD_MOVE_MS))
            }
        }
    }
    val stamp by animateFloatAsState(if (stamped) 1f else 0f, motion.spec(STAMP_IN_MS), label = "order-stamp")
    val doneText = stringResource(if (card.order?.kind != null) R.string.farm_order_sold_stamp else R.string.farm_order_done_stamp)
    val leaving = card.departure != null
    Box(
        Modifier.fillMaxWidth()
            // The first half opens (or closes) the card's place, the second half slides and fades it.
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val height = (placeable.height * (there.value * 2f).coerceAtMost(1f)).roundToInt()
                layout(placeable.width, height) { placeable.placeRelative(0, 0) }
            }
            .graphicsLayer {
                val shown = ((there.value - 0.5f) * 2f).coerceIn(0f, 1f)
                alpha = shown
                translationX = (1f - shown) * size.width * CARD_SLIDE * (if (rtl) -1f else 1f)
            }
            // A card on its way out is not an order any more: screen readers hear only the stamp.
            .then(
                if (leaving) {
                    Modifier.clearAndSetSemantics {
                        if (card.departure == Departure.DELIVERED) contentDescription = doneText
                        semanticsTestTag = if (card.departure == Departure.DELIVERED) "farm-order-done" else "farm-order-leaving"
                    }
                } else Modifier,
            ),
    ) {
        content()
        if (stamp > 0f) OrderStamp(doneText, p, Modifier.matchParentSize().graphicsLayer { alpha = stamp; val grow = 1f + (1f - stamp) * STAMP_GROW; scaleX = grow; scaleY = grow })
    }
}

/** How far a card slides as it leaves or comes in, as a share of its width. */
private const val CARD_SLIDE = 0.35f

/** How much bigger the stamp starts before it lands. */
private const val STAMP_GROW = 0.3f

/** The stamp over a delivered order: a veil over the card, a tick in a circle and the word, so colour is not the only sign. */
@Composable
private fun OrderStamp(text: String, p: Palette, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.clip(shape).background(p.surfaceAlt.copy(alpha = STAMP_VEIL)).border(BorderStroke(if (p.strongOutlines) 4.dp else 3.dp, p.success), shape),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(12.dp)) {
            Canvas(Modifier.size(48.dp)) {
                drawCircle(p.success)
                if (p.strongOutlines) drawCircle(p.outline, style = Stroke(width = 3.dp.toPx()))
                val tick = Path().apply {
                    moveTo(size.width * 0.27f, size.height * 0.52f)
                    lineTo(size.width * 0.44f, size.height * 0.69f)
                    lineTo(size.width * 0.74f, size.height * 0.35f)
                }
                drawPath(tick, p.surface, style = Stroke(width = size.minDimension * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Text(text, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = p.success)
        }
    }
}

/** How much the stamp's veil hides the card below it. */
private const val STAMP_VEIL = 0.85f

/**
 * What an order card shows: what the order asks for, what the farm has, the reward and its two
 * buttons. A card on its way out ([index] -1) keeps showing the order as it was, with its buttons
 * off and no test tags, so it never takes the place of the live card in [index].
 */
@Composable
private fun OrderCardBody(index: Int, order: Order, w: FarmWorld, now: Long, p: Palette, skips: Int, deliver: () -> Unit, skip: () -> Unit) {
    val live = index >= 0
    val ok = live && FarmRules.canDeliver(w, order, now)
    val kind = order.kind
    Card(if (live) Modifier.testTag("farm-order-$index") else Modifier) {
        order.items.forEach { (key, need) ->
            val item = Item.fromKey(key) ?: return@forEach
            val have = w.count(item)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemIcon(item, p)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.farm_have_need, stringResource(item.label), minOf(have, need), need),
                    style = MaterialTheme.typography.titleMedium, color = if (have >= need) p.success else p.text,
                )
            }
        }
        if (kind != null) {
            // Animals with a given affection: how many the farm has like that, the hearts asked, and that they leave.
            val have = FarmRules.fondAnimals(w, kind, order.hearts, now)
            Row(verticalAlignment = Alignment.CenterVertically) {
                val art = FarmSprites.animals.getValue(kind)[0].adaptedTo(p)
                Canvas(Modifier.size(48.dp)) { drawFitted(art) }
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.farm_have_need, stringResource(kind.label), minOf(have, order.count), order.count),
                        style = MaterialTheme.typography.titleMedium, color = if (have >= order.count) p.success else p.text,
                    )
                    HeartRow(order.hearts, p, if (live) Modifier.testTag("farm-order-hearts-$index") else Modifier)
                }
            }
            Text(stringResource(R.string.farm_special_note), style = MaterialTheme.typography.bodyLarge, color = p.text)
        }
        PricedText(stringResource(R.string.farm_order_reward_shown, price("+${order.coins}")), stringResource(R.string.farm_order_reward, order.coins), MaterialTheme.typography.titleMedium, p.text)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigButton(
                stringResource(if (kind != null) R.string.farm_special_sell else R.string.farm_deliver),
                deliver, Modifier.weight(1f).then(if (live) Modifier.testTag("farm-deliver-$index") else Modifier), enabled = ok, compact = true,
            )
            BigButton(
                stringResource(R.string.farm_skip_charges, skips, FarmRules.SKIPS), skip,
                Modifier.weight(1f).then(if (live) Modifier.testTag("farm-skip-$index") else Modifier), style = ButtonStyle.SECONDARY, enabled = live && skips > 0, compact = true,
            )
        }
    }
}

/**
 * A special order for animals the farm already has (made when an old farm was brought up to date).
 * Its card has another colour and a label, so colour is never the only sign; there is no
 * "another order", and delivering it sells the animals it lists.
 */
@Composable
private fun SpecialOrderCard(
    index: Int, order: SpecialOrder, w: FarmWorld, now: Long, time: () -> Long, p: Palette,
    change: ((FarmWorld) -> FarmWorld) -> Unit, say: (String?) -> Unit,
) {
    val ok = FarmRules.canDeliver(w, order, now)
    val delivered = stringResource(R.string.farm_special_delivered, order.coins)
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().testTag("farm-special-$index").clip(shape).background(p.highlight)
            .border(BorderStroke(if (p.strongOutlines) 3.dp else 2.dp, p.outline), shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.farm_special_label), Modifier.testTag("farm-special-label-$index"),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = p.text,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            val art = FarmSprites.animals.getValue(order.kind)[0].adaptedTo(p)
            Canvas(Modifier.size(48.dp)) { drawFitted(art) }
            Spacer(Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.farm_special_count, stringResource(order.kind.label), order.count), style = MaterialTheme.typography.titleMedium, color = p.text)
                HeartRow(order.hearts, p, Modifier.testTag("farm-special-hearts-$index"))
            }
        }
        Text(stringResource(R.string.farm_special_note), style = MaterialTheme.typography.bodyLarge, color = p.text)
        PricedText(stringResource(R.string.farm_order_reward_shown, price("+${order.coins}")), stringResource(R.string.farm_order_reward, order.coins), MaterialTheme.typography.titleMedium, p.text)
        BigButton(
            stringResource(R.string.farm_special_sell), { change { FarmRules.deliverSpecial(it, index, time()) }; say(delivered) },
            Modifier.fillMaxWidth().testTag("farm-deliver-special-$index"), enabled = ok, compact = true,
        )
    }
}

@Composable
private fun BarnTab(w: FarmWorld, p: Palette, change: ((FarmWorld) -> FarmWorld) -> Unit) {
    val stock = Item.entries.filter { w.count(it) > 0 }
    if (stock.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.farm_barn_empty), Modifier.padding(24.dp), style = MaterialTheme.typography.titleLarge, color = p.text, textAlign = TextAlign.Center)
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        stock.forEach { item ->
            Card(Modifier.testTag("farm-barn-${item.key}")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ItemIcon(item, p)
                    Spacer(Modifier.width(10.dp))
                    PricedText(
                        stringResource(R.string.farm_barn_row_shown, stringResource(item.label), w.count(item), price(item.price)),
                        stringResource(R.string.farm_barn_row, stringResource(item.label), w.count(item), item.price),
                        MaterialTheme.typography.titleMedium, p.text,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton(stringResource(R.string.farm_sell_one), { change { FarmRules.sell(it, item, 1) } }, Modifier.weight(1f), style = ButtonStyle.SECONDARY, compact = true)
                    BigButton(stringResource(R.string.farm_sell_all), { change { FarmRules.sell(it, item, it.count(item)) } }, Modifier.weight(1f).testTag("farm-sell-all-${item.key}"), style = ButtonStyle.SECONDARY, compact = true)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Achievements: what the stars open.
// ---------------------------------------------------------------------------------------------

@Composable
private fun AchievementsTab(w: FarmWorld, p: Palette) {
    val list = remember { FarmRules.achievements() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("farm-achievements").padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        list.forEach { a -> AchievementRow(a, w, p) }
        // The awards of the mill's upgrades (issue #111): one bigger recipe with each step of the mill.
        Text(
            stringResource(R.string.farm_award_mill_heading),
            Modifier.padding(top = 6.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = p.text,
        )
        FarmRules.millAwards().forEach { a -> MillAwardRow(a, w, p) }
    }
}

@Composable
private fun MillAwardRow(a: MillAward, w: FarmWorld, p: Palette) {
    val open = FarmRules.isUnlocked(w, a)
    val name = pluralStringResource(R.plurals.farm_award_recipes, a.ingredients, a.ingredients)
    val step = stringResource(R.string.farm_award_mill_step, a.step, FarmRules.millSteps)
    // Never only a colour: the state is also said in words.
    val status = when {
        open -> stringResource(R.string.farm_achievement_unlocked)
        w.mill == null -> stringResource(R.string.farm_achievement_needs_mill)
        else -> null
    }
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("farm-achievement-${a.key}")
            .clip(shape).background(p.surfaceAlt)
            .border(BorderStroke(if (p.strongOutlines) 2.dp else 1.dp, p.outline), shape)
            .clearAndSetSemantics { contentDescription = listOfNotNull(name, step, status).joinToString(" · ") }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Locked is faded, like the other awards; the mill is drawn at the look of that step.
        val fade = if (open) 1f else 0.45f
        val look = FarmLook.clamp(a.step * FarmUpgradeValues.TIERS / FarmRules.millSteps)
        Canvas(Modifier.size(72.dp).alpha(fade)) { drawFitted(FarmBuildingArt.mills[look][0].adaptedTo(p)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, style = MaterialTheme.typography.titleLarge, color = p.text, maxLines = 2)
            Text(step, style = MaterialTheme.typography.bodyLarge, color = p.text)
            if (status != null) {
                Text(status, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (open) FontWeight.Bold else FontWeight.Normal), color = if (open) p.success else p.text)
            }
        }
    }
}

@Composable
private fun AchievementRow(a: Achievement, w: FarmWorld, p: Palette) {
    val open = FarmRules.isUnlocked(w, a)
    val name = stringResource(a.label)
    val needed = stringResource(R.string.farm_achievement_stars, a.stars)
    val missingBuilding = FarmRules.buildingMissing(w, a)
    // Never only a colour: the state is also said in words.
    val status = when {
        // Built on an older farm before the stars it now needs: it stays, and says so.
        open && FarmRules.starsMissing(w, a) > 0 -> stringResource(R.string.farm_achievement_already)
        open -> stringResource(R.string.farm_achievement_unlocked)
        FarmRules.starsMissing(w, a) > 0 -> stringResource(R.string.farm_build_stars, FarmRules.starsMissing(w, a))
        missingBuilding == Building.MILL -> stringResource(R.string.farm_achievement_needs_mill)
        else -> stringResource(R.string.farm_build_needs_lake)
    }
    val star = if (p.mode == ColorMode.HIGH_CONTRAST && !p.isDark) FarmSprites.star.adaptedTo(p) else FarmSprites.star
    // An animal also says what it eats: its food always opens before it does.
    val eats = (a as? Achievement.ForAnimal)?.let { stringResource(R.string.farm_eats, stringResource(it.animal.food.label)) }
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("farm-achievement-${a.key}")
            .clip(shape).background(p.surfaceAlt)
            .border(BorderStroke(if (p.strongOutlines) 2.dp else 1.dp, p.outline), shape)
            .clearAndSetSemantics { contentDescription = listOfNotNull(name, eats, needed, status).joinToString(" · ") }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // What is still locked is shown faded, like in the Build list; only the pictures fade, so the words keep their full contrast.
        val fade = if (open) 1f else 0.45f
        Canvas(Modifier.size(72.dp).alpha(fade)) { drawAchievement(a, p) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, style = MaterialTheme.typography.titleLarge, color = p.text, maxLines = 2)
            if (eats != null) Text(eats, style = MaterialTheme.typography.bodyLarge, color = p.text)
            Text(status, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (open) FontWeight.Bold else FontWeight.Normal), color = if (open) p.success else p.text)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(32.dp).alpha(fade)) { drawFitted(star) }
            Text(a.stars.toString(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = p.text, maxLines = 1)
        }
    }
}

/** The picture of what is unlocked: the crop's product, the animal, or the building as in the Build list. */
private fun DrawScope.drawAchievement(a: Achievement, p: Palette) {
    when (a) {
        is Achievement.ForCrop -> drawFitted(FarmSprites.products.getValue(a.crop.item).adaptedTo(p))
        is Achievement.ForAnimal -> drawFitted(FarmSprites.animals.getValue(a.animal)[0].adaptedTo(p))
        is Achievement.ForBuilding -> drawBuilding(a.building)
    }
}
