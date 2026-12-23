package io.github.fershibli.megagames.games.aquarium

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.rememberWorldStore
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.drawFitted
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.components.AppAlertDialog
import io.github.fershibli.megagames.ui.components.AppIcon
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.DialogTitle
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.components.TutorialGuide
import io.github.fershibli.megagames.ui.components.lets
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.Palette
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.wait
import kotlinx.coroutines.delay

/** The clock the aquarium reads. Tests provide their own to move time forward. */
val LocalAquariumClock = staticCompositionLocalOf { SystemAquariumClock }

/** Time between two frames of the fish: a calm 10 frames per second. */
private const val TICK_MS = 100L

/**
 * A lasting aquarium: no autosave and no end. It is kept in the
 * [io.github.fershibli.megagames.core.WorldStore] and saved on every change. "New game" in the
 * settings only reopens this screen, which reads the aquarium back, so it never erases it. A lesson
 * plays on an aquarium of its own and never touches the saved one.
 */
@Composable
fun AquariumGame(host: GameHost) {
    val store = rememberWorldStore()
    val clock = LocalAquariumClock.current
    val guide = LocalTutorial.current
    val lesson = guide != null
    var world by remember(host) {
        // Any save still being written (just before "New game") lands first.
        store.flush()
        val kept = if (lesson) host.restore(AquariumWorld.serializer()) else store.load(AQUARIUM_WORLD_KEY, AquariumWorld.serializer())
        mutableStateOf(kept?.takeIf { it.started } ?: AquariumRules.start(clock.now()))
    }
    LaunchedEffect(host) {
        // The very first aquarium is kept at once, so its fish are the same next time.
        if (!lesson) store.save(AQUARIUM_WORLD_KEY, AquariumWorld.serializer(), world)
    }
    val change: ((AquariumWorld) -> AquariumWorld) -> Unit = { f ->
        val next = f(world)
        if (next != world) {
            world = next
            if (!lesson) store.save(AQUARIUM_WORLD_KEY, AquariumWorld.serializer(), next)
        }
    }
    TankScreen(world, clock, guide, change)
}

/**
 * A slow frame counter for the fish. It waits for a real frame before each step, so it stops by
 * itself while the app is in the background (and in tests, which skip endless animations).
 */
@Composable
private fun rememberTicker(): IntState {
    val tick = remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            withInfiniteAnimationFrameMillis { }
            delay(TICK_MS)
            tick.intValue++
        }
    }
    return tick
}

private enum class Panel { MAIN, DECORATE, FISH }

/** A line the status shows for a little while after something happened. */
private data class Say(@StringRes val text: Int, val serial: Int, @StringRes val name: Int = 0, val number: Int = -1)

/** Something to buy, waiting for a yes. */
private data class Purchase(val fish: FishKind? = null, val decoration: Decoration? = null) {
    @get:StringRes val label: Int get() = fish?.label ?: decoration!!.label
    val price: Int get() = fish?.price ?: decoration!!.price
    val picture: PixelArt get() = fish?.let { AquariumPics.fish(it) } ?: AquariumPics.decoration(decoration!!)
}

@Composable
private fun TankScreen(world: AquariumWorld, clock: AquariumClock, guide: TutorialGuide?, change: ((AquariumWorld) -> AquariumWorld) -> Unit) {
    val p = LocalPalette.current
    val pace = currentPace
    val motion = currentMotion
    val tick = rememberTicker()
    var now by remember { mutableLongStateOf(clock.now()) }
    var panel by remember { mutableStateOf(Panel.MAIN) }
    var say by remember { mutableStateOf<Say?>(null) }
    var serial by remember { mutableIntStateOf(0) }
    var asking by remember { mutableStateOf<Purchase?>(null) }
    var fedTick by remember { mutableIntStateOf(-1) }
    var cleanTick by remember { mutableIntStateOf(-1) }
    var helloTick by remember { mutableIntStateOf(-1) }
    var helloFish by remember { mutableIntStateOf(-1) }
    var cleanBefore by remember { mutableIntStateOf(AquariumRules.FULL) }
    val current by rememberUpdatedState(world)

    // The bars move slowly: a look at the clock every few seconds is enough.
    LaunchedEffect(Unit) { snapshotFlow { tick.intValue / 40 }.collect { now = clock.now() } }
    LaunchedEffect(say) {
        val s = say ?: return@LaunchedEffect
        pace.wait(3_500)
        if (say?.serial == s.serial) say = null
    }

    fun tell(@StringRes text: Int, @StringRes name: Int = 0, number: Int = -1) {
        serial++
        say = Say(text, serial, name, number)
    }

    /** Applies [f] at this moment and returns how many pearls it found. */
    fun act(f: (AquariumWorld, Long) -> AquariumWorld): Int {
        val t = clock.now()
        now = t
        var found = 0
        change { w -> f(w, t).also { found = it.pearls - w.pearls } }
        return found
    }

    fun buy(purchase: Purchase) {
        val fish = purchase.fish
        val decoration = purchase.decoration
        if (fish != null) change { AquariumRules.buy(it, fish) } else if (decoration != null) change { AquariumRules.buy(it, decoration) }
        tell(R.string.aquarium_msg_new, purchase.label)
    }

    val low = AquariumRules.lowest(world, now)
    val s = say
    val message = when {
        s != null && s.number >= 0 -> stringResource(s.text, s.number)
        s != null && s.name != 0 -> stringResource(s.text, stringResource(s.name))
        s != null -> stringResource(s.text)
        panel == Panel.DECORATE -> stringResource(R.string.aquarium_msg_decorate)
        panel == Panel.FISH && FishKind.entries.all { world.has(it) } -> stringResource(R.string.aquarium_msg_all_fish)
        panel == Panel.FISH -> stringResource(R.string.aquarium_msg_shop)
        low == Need.FOOD -> stringResource(R.string.aquarium_msg_hungry)
        low == Need.CLEAN -> stringResource(R.string.aquarium_msg_dirty)
        else -> stringResource(R.string.aquarium_msg_calm)
    }
    val swimmers = world.swimmers
    val sceneDescription = stringResource(R.string.aquarium_scene, swimmers.size)
    val look = remember(p) { AquariumLook(p) }
    val scene = remember { AquariumScene() }
    val food = AquariumRules.level(world, Need.FOOD, now)
    val clean = AquariumRules.level(world, Need.CLEAN, now)
    val amplitude = motion.amplitude

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panelMax = maxHeight * 0.5f
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                StatusPill(message, Modifier.testTag("aquarium-status"))
            }
            TankView(
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("aquarium-scene").tutorialSpot("tank"),
                description = sceneDescription,
                scene = scene,
                look = look,
                tick = tick,
                onTap = { x, y, w, h ->
                    if (guide == null) {
                        val i = fishAt(scene, look, x, y, w, h)
                        if (i >= 0) {
                            helloFish = i
                            helloTick = tick.intValue
                            tell(R.string.aquarium_msg_hello, scene.fish[i].label)
                        }
                    } else {
                        guide.allows(null)
                    }
                },
            ) {
                fish = swimmers
                for (d in Decoration.entries) shown[d.ordinal] = world.shows(d)
                this.food = food
                this.clean = clean
                moving = amplitude > 0f
                fedAt = fedTick
                cleanedAt = cleanTick
                helloAt = helloTick
                hello = helloFish
                this.cleanBefore = cleanBefore
                this.time = tick.intValue * amplitude
            }
            Column(
                Modifier.fillMaxWidth().background(p.background).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(Modifier.tutorialSpot("bars"), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeedBar(Need.FOOD, food, Modifier.weight(1f))
                    NeedBar(Need.CLEAN, clean, Modifier.weight(1f))
                }
                Pearls(world.pearls, Modifier.align(Alignment.CenterHorizontally).tutorialSpot("pearls"))
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = panelMax)
                    .background(p.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val back: () -> Unit = { panel = Panel.MAIN; say = null }
                when (panel) {
                    Panel.MAIN -> {
                        ActionBar {
                            AquaButton(stringResource(R.string.aquarium_feed), AquariumPics.food, "feed", guide, {
                                val found = act(AquariumRules::feed)
                                fedTick = tick.intValue
                                if (found > 0) tell(R.string.aquarium_msg_fed_pearls, number = found) else tell(R.string.aquarium_msg_fed)
                            })
                            AquaButton(stringResource(R.string.aquarium_clean), AquariumPics.sponge, "clean", guide, {
                                cleanBefore = AquariumRules.level(current, Need.CLEAN, clock.now())
                                val found = act(AquariumRules::clean)
                                cleanTick = tick.intValue
                                if (found > 0) tell(R.string.aquarium_msg_cleaned_pearls, number = found) else tell(R.string.aquarium_msg_cleaned)
                            })
                        }
                        ActionBar {
                            AquaButton(stringResource(R.string.aquarium_decorate), AquariumPics.castle, "decorate", guide, { panel = Panel.DECORATE; say = null })
                            AquaButton(stringResource(R.string.aquarium_new_fish), AquariumPics.goldfish, "fish", guide, { panel = Panel.FISH; say = null })
                        }
                    }
                    Panel.DECORATE -> {
                        val rows = Decoration.entries.chunked(3)
                        for (row in rows) {
                            ActionBar {
                                for (d in row) {
                                    val owned = world.owns(d)
                                    val status = when {
                                        !owned -> null
                                        world.shows(d) -> stringResource(R.string.aquarium_status_shown)
                                        else -> stringResource(R.string.aquarium_status_hidden)
                                    }
                                    ShopTile(
                                        stringResource(d.label), AquariumPics.decoration(d), status, if (owned) null else d.price,
                                        "decoration:${d.key}", guide, selected = world.shows(d),
                                        onClick = {
                                            when {
                                                owned -> {
                                                    val wasShown = current.shows(d)
                                                    change { AquariumRules.toggle(it, d) }
                                                    tell(if (wasShown) R.string.aquarium_msg_put_away else R.string.aquarium_msg_shown, d.label)
                                                }
                                                // The lesson buys at once, without a window over it.
                                                guide != null -> buy(Purchase(decoration = d))
                                                else -> asking = Purchase(decoration = d)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        BackButton(back, guide)
                    }
                    Panel.FISH -> {
                        for (row in FishKind.entries.chunked(3)) {
                            ActionBar {
                                for (kind in row) {
                                    val here = world.has(kind)
                                    ShopTile(
                                        stringResource(kind.label), AquariumPics.fish(kind), if (here) stringResource(R.string.aquarium_status_here) else null,
                                        if (here) null else kind.price, "fish:${kind.key}", guide, selected = here, enabled = !here,
                                        onClick = { if (guide != null) buy(Purchase(fish = kind)) else asking = Purchase(fish = kind) },
                                    )
                                }
                            }
                        }
                        BackButton(back, guide)
                    }
                }
            }
        }
    }

    val purchase = asking
    if (purchase != null) {
        PurchaseDialog(
            purchase, world.pearls,
            onBuy = {
                asking = null
                buy(purchase)
            },
            onCancel = { asking = null },
        )
    }
}

/** The tank. Drawing reads only the frame counter, so each frame redraws without recomposing. */
@Composable
private fun TankView(
    modifier: Modifier,
    description: String,
    scene: AquariumScene,
    look: AquariumLook,
    tick: IntState,
    onTap: (x: Float, y: Float, w: Float, h: Float) -> Unit,
    configure: AquariumScene.() -> Unit,
) {
    val tap by rememberUpdatedState(onTap)
    // The tank is a picture: it keeps its layout in right-to-left languages too.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(
            modifier
                .semantics { contentDescription = description }
                .pointerInput(Unit) { detectTapGestures { tap(it.x, it.y, size.width.toFloat(), size.height.toFloat()) } },
        ) {
            scene.configure()
            scene.tick = tick.intValue
            drawAquarium(scene, look)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Bars and pearls.
// ---------------------------------------------------------------------------------------------

private val NeedColors = mapOf(Need.FOOD to Color(0xFFE67A12), Need.CLEAN to Color(0xFF2E8BD6))

@Composable
private fun NeedBar(need: Need, level: Int, modifier: Modifier) {
    val p = LocalPalette.current
    val label = stringResource(need.label)
    val description = stringResource(R.string.pet_need_value, label, level)
    val color = NeedColors.getValue(need)
    val icon = if (need == Need.FOOD) AquariumPics.food else AquariumPics.sponge
    Row(
        modifier.testTag("aquarium-need-${need.name.lowercase()}").clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(26.dp)) { drawFitted(icon) }
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), color = p.text, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.pet_percent, level), color = p.text, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }
            Canvas(Modifier.fillMaxWidth().height(12.dp)) { drawNeedBar(level, color, p) }
        }
    }
}

/** The first 20 % is the pale "floor": a bar there looks empty, and it never goes lower. */
private fun DrawScope.drawNeedBar(level: Int, color: Color, p: Palette) {
    val r = CornerRadius(size.height / 2)
    drawRoundRect(p.surfaceAlt, cornerRadius = r)
    val floorW = size.width * AquariumRules.FLOOR / 100f
    drawRoundRect(color.copy(alpha = 0.3f), size = Size(floorW, size.height), cornerRadius = r)
    if (level > AquariumRules.FLOOR) drawRoundRect(color, size = Size(size.width * level / 100f, size.height), cornerRadius = r)
    drawRoundRect(p.outline, cornerRadius = r, style = Stroke(if (p.strongOutlines) 2.dp.toPx() else 1.dp.toPx()))
}

@Composable
private fun Pearls(count: Int, modifier: Modifier) {
    val p = LocalPalette.current
    val text = stringResource(R.string.aquarium_pearls, count)
    Row(modifier.testTag("aquarium-pearls"), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(22.dp)) { drawFitted(AquariumPics.pearl) }
        Spacer(Modifier.width(6.dp))
        Text(text, color = p.text, style = MaterialTheme.typography.titleMedium, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------------------------
// Buttons, the shop and the purchase window.
// ---------------------------------------------------------------------------------------------

/** A big button with a pixel picture above its label; in a lesson only the step's button answers. */
@Composable
private fun AquaButton(text: String, icon: PixelArt, place: String, guide: TutorialGuide?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Tile(text, icon, modifier.testTag("aquarium-$place").tutorialSpot(place), enabled = guide.lets(place), selected = false, onClick = {
        onClick()
        guide?.completed()
    })
}

/** One thing in the shop: its picture, its name and its price in pearls, or how it is now. */
@Composable
private fun ShopTile(
    text: String,
    icon: PixelArt,
    status: String?,
    price: Int?,
    place: String,
    guide: TutorialGuide?,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val priceText = price?.let { stringResource(R.string.aquarium_pearls, it) }
    Tile(
        text, icon, Modifier.testTag("aquarium-$place").tutorialSpot(place), enabled = enabled && guide.lets(place), selected = selected,
        footer = status ?: priceText,
        footerIcon = price != null,
        onClick = {
            onClick()
            guide?.completed()
        },
    )
}

@Composable
private fun Tile(
    text: String,
    icon: PixelArt,
    modifier: Modifier,
    enabled: Boolean,
    selected: Boolean,
    footer: String? = null,
    footerIcon: Boolean = false,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    val alpha = if (enabled) 1f else 0.45f
    val border = when {
        selected -> BorderStroke(3.dp, p.primary)
        p.strongOutlines -> BorderStroke(2.dp, p.outline)
        else -> BorderStroke(1.dp, p.outline)
    }
    Column(
        modifier
            .defaultMinSize(minHeight = 64.dp)
            .clip(shape)
            .background(if (selected) p.highlight.copy(alpha = 0.6f) else p.surfaceAlt)
            .border(border, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(32.dp)) { drawFitted(icon, alpha) }
        BasicText(
            text,
            style = MaterialTheme.typography.labelLarge.copy(color = p.text.copy(alpha = alpha), textAlign = TextAlign.Center),
            maxLines = 2,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize, stepSize = 1.sp),
        )
        if (footer != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (footerIcon) {
                    Canvas(Modifier.size(14.dp)) { drawFitted(AquariumPics.pearl, alpha) }
                    Spacer(Modifier.width(4.dp))
                }
                BasicText(
                    footer,
                    style = MaterialTheme.typography.labelMedium.copy(color = p.textMuted.copy(alpha = alpha), textAlign = TextAlign.Center),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.labelMedium.fontSize, stepSize = 1.sp),
                )
            }
        }
    }
}

@Composable
private fun BackButton(onClick: () -> Unit, guide: TutorialGuide?) {
    BigButton(stringResource(R.string.back), onClick, Modifier.fillMaxWidth().testTag("aquarium-back"), icon = AppIcon.BACK, style = ButtonStyle.SECONDARY, enabled = guide.lets("back"))
}

/** Asks before spending pearls, or says kindly that a few more are needed. */
@Composable
private fun PurchaseDialog(purchase: Purchase, pearls: Int, onBuy: () -> Unit, onCancel: () -> Unit) {
    val p = LocalPalette.current
    val enough = pearls >= purchase.price
    val name = stringResource(purchase.label)
    AppAlertDialog(
        onDismissRequest = onCancel,
        containerColor = p.surface,
        title = { DialogTitle(name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().height(96.dp).clearAndSetSemantics { contentDescription = name }) { drawFitted(purchase.picture) }
                Text(stringResource(R.string.aquarium_buy_text, purchase.price, pearls), color = p.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("aquarium-buy-text"))
                if (!enough) Text(stringResource(R.string.aquarium_not_enough), color = p.text, style = MaterialTheme.typography.bodyLarge)
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (enough) BigButton(stringResource(R.string.aquarium_buy), onBuy, Modifier.fillMaxWidth().testTag("aquarium-buy-confirm"))
                BigButton(stringResource(if (enough) R.string.cancel else R.string.back), onCancel, Modifier.fillMaxWidth().testTag("aquarium-buy-cancel"), style = ButtonStyle.SECONDARY)
            }
        },
    )
}
