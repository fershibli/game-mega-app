package io.github.fershibli.megagames.games.platforms

import androidx.compose.foundation.Canvas
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.border
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.core.WorldStore
import io.github.fershibli.megagames.core.rememberWorldStore
import io.github.fershibli.megagames.games.arcade.Arrow
import io.github.fershibli.megagames.games.arcade.KeepBest
import io.github.fershibli.megagames.games.arcade.PadIcon
import io.github.fershibli.megagames.games.arcade.Records
import io.github.fershibli.megagames.games.arcade.RetroArm
import io.github.fershibli.megagames.games.arcade.RetroButton
import io.github.fershibli.megagames.games.arcade.RetroCross
import io.github.fershibli.megagames.games.arcade.RetroPill
import io.github.fershibli.megagames.games.arcade.rememberRunning
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.components.lets
import io.github.fershibli.megagames.ui.components.toWindow
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.wait
import kotlin.random.Random
import kotlinx.serialization.Serializable

/**
 * The cats found so far, kept across games (like the aquarium's fish): their coats ([rescued], the
 * orange cat always among them) and the one chosen to play with.
 */
@Serializable
data class PlatformsCats(val rescued: List<Int> = listOf(0), val chosen: Int = 0)

private const val CATS_KEY = "platforms_cats"

@Composable
fun PlatformsGame(host: GameHost) {
    val store = rememberWorldStore()
    LoadGame(host, PlatformsState.serializer(), {
        Platforms.newGame(host.difficulty, Random.nextLong(), Records.best(store, host.game, host.difficulty))
    }) { state -> PlatformsScreen(state, host, store) }
}

/** What the status line says after the last thing that happened. */
private enum class Note { NONE, BUMP, SPLASH, FLAG, HOME, CLIMB, DOUBLE, STOMP, RESCUE, CHIMNEY, GRAB }

@Composable
private fun PlatformsScreen(state: MutableState<PlatformsState>, host: GameHost, store: WorldStore) {
    val s = state.value
    val p = LocalPalette.current
    val pace = currentPace
    val res = LocalResources.current
    val left = LocalSettings.current.leftHanded
    val guide = LocalTutorial.current
    var running by rememberRunning()

    val stage = remember(s.difficulty, s.seed, s.stage, s.lesson) { Platforms.stageOf(s) }
    val stageNow by rememberUpdatedState(stage)
    val run = remember { Platforms.runOf(state.value, stage) }
    // The world only moves on ticks: [frame] makes the scene redraw after each one.
    var frame by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf(Note.NONE) }
    var cats by remember { mutableStateOf(store.load(CATS_KEY, PlatformsCats.serializer()) ?: PlatformsCats()) }
    // The power-up shown at the top, kept in step with the run so the panel says what it has.
    var powerNow by remember { mutableIntStateOf(-1) }
    // Shown once per game: how to let go of a toy wand.
    var grabbed by remember { mutableStateOf(false) }
    // Whether the cat walks by itself (in the lesson), so the right arm shows pressed.
    var walking by remember { mutableStateOf(false) }
    // The pauses after a fright or at the cottage follow the player's pace.
    val pauseTicks by rememberUpdatedState(Platforms.ticksOf((Platforms.RECOVER_MS * pace.factor).toLong()))
    val cheerTicks by rememberUpdatedState(Platforms.ticksOf((Platforms.CHEER_MS * pace.factor).toLong()))
    val pose = remember { CatPose() }
    var board by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // The last view drawn (where the camera is), for the lesson to point at; not part of the screen's state.
    val drawn = remember { arrayOfNulls<PlatformsView>(1) }
    val drawnSize = remember { FloatArray(2) }
    // A jump asked for in the lesson before the cat reached the pond waits until it gets there.
    val lessonJump = remember { booleanArrayOf(false) }
    // A walk to the flag asked for while the lesson's jump is still on its way waits until the cat lands.
    val lessonToFlag = remember { booleanArrayOf(false) }
    // Drawing between ticks: how far the clock is into the next tick (0 to 1) and where the cat was
    // on the tick before, so the scene moves on every frame instead of in steps of a tick.
    val between = remember { floatArrayOf(1f, run.x, run.y) }

    fun react(event: PlatformsEvent) {
        when (event) {
            PlatformsEvent.BUMP -> note = Note.BUMP
            PlatformsEvent.SPLASH -> note = Note.SPLASH
            PlatformsEvent.FLAG -> note = Note.FLAG
            PlatformsEvent.HOME -> note = Note.HOME
            PlatformsEvent.CHIMNEY -> note = Note.CHIMNEY
            PlatformsEvent.POWER -> note = when (run.power) {
                Platforms.CLIMB -> Note.CLIMB
                Platforms.DOUBLE -> Note.DOUBLE
                else -> Note.STOMP
            }
            PlatformsEvent.RESCUE -> {
                note = Note.RESCUE
                val breed = stageNow.lostBreed
                if (breed >= 0 && breed !in cats.rescued) {
                    cats = cats.copy(rescued = (cats.rescued + breed).sorted())
                    store.save(CATS_KEY, PlatformsCats.serializer(), cats)
                }
            }
            PlatformsEvent.GRAB -> if (!grabbed) {
                grabbed = true
                note = Note.GRAB
            }
            PlatformsEvent.JUMP -> if (note == Note.HOME || note == Note.FLAG || note == Note.GRAB) note = Note.NONE
            else -> Unit
        }
    }

    FrameTicker((running || guide != null) && !s.over, Platforms.TICK_MS, onStart = {
        between[1] = run.x
        between[2] = run.y
    }, onFrame = {
        between[0] = it
        frame++
    }) {
        if (lessonJump[0] && run.onGround && run.x >= Platforms.LESSON_EDGE - 0.01f) {
            lessonJump[0] = false
            Platforms.jump(state.value.difficulty, run)
            run.walkTo = Platforms.LESSON_LANDING
        }
        if (lessonToFlag[0] && !lessonJump[0] && run.walkTo.isNaN() && run.onGround && run.x >= Platforms.LESSON_EDGE) {
            lessonToFlag[0] = false
            run.walkTo = Platforms.LESSON_PAST_FLAG
        }
        val before = state.value
        between[1] = run.x
        between[2] = run.y
        val next = Platforms.step(before, stageNow, run, pauseTicks, cheerTicks)
        // Back at a flag or on to a new stage: the cat is put there, it doesn't glide there.
        if (kotlin.math.abs(run.x - between[1]) > 1f || kotlin.math.abs(run.y - between[2]) > 1f) {
            between[1] = run.x
            between[2] = run.y
        }
        if (next != before) state.value = next
        react(run.event)
        if (run.power != powerNow) powerNow = run.power
        val nowWalking = !run.walkTo.isNaN()
        if (walking != nowWalking) walking = nowWalking
    }

    /** Any button also starts (or continues) the game: one touch is enough to play. */
    fun wake() {
        if (guide == null && !running) running = true
    }

    fun jump() {
        if (state.value.over || host.finished) return
        if (guide != null) {
            // The lesson's jump goes over the pond, from its edge.
            lessonJump[0] = true
            if (run.walkTo.isNaN() && run.x < Platforms.LESSON_EDGE - 0.01f) run.walkTo = Platforms.LESSON_EDGE
            return
        }
        Platforms.jump(state.value.difficulty, run)
        wake()
    }

    fun walk(arrow: Arrow, down: Boolean) {
        if (state.value.over || host.finished) return
        if (guide != null) {
            // In the lesson, a press walks the cat to its next stop by itself.
            if (down && arrow == Arrow.RIGHT) {
                if (run.x < Platforms.LESSON_EDGE - 0.01f && !lessonJump[0]) run.walkTo = Platforms.LESSON_EDGE else lessonToFlag[0] = true
                walking = true
            }
            return
        }
        when (arrow) {
            Arrow.LEFT -> run.left = down
            Arrow.RIGHT -> run.right = down
            Arrow.UP -> if (down) jump()
            Arrow.DOWN -> Unit
        }
        if (down) wake()
    }

    val best = maxOf(s.cleared, s.recordToBeat)
    val newBest = s.cleared > s.recordToBeat && s.cleared > 0
    KeepBest(store, host.game, host.difficulty, s.cleared, s.recordToBeat)
    LaunchedEffect(s.over) {
        if (!s.over) return@LaunchedEffect
        running = false
        pace.wait(1500)
        val detail = listOfNotNull(
            if (newBest) res.getString(R.string.platforms_new_best) else null,
            res.getString(R.string.platforms_final, s.cleared, best),
        ).joinToString("\n")
        host.finish(GameOutcome(newBest, detail))
    }
    // Letting go of everything when the game pauses, so the cat doesn't walk on by itself.
    LaunchedEffect(running) {
        if (!running) {
            run.left = false
            run.right = false
        }
    }

    if (guide != null) {
        SideEffect {
            guide.perform = { spot ->
                when (spot) {
                    "right" -> walk(Arrow.RIGHT, true)
                    "jump" -> jump()
                }
            }
            guide.resolver = resolver@{ place ->
                val v = drawn[0] ?: return@resolver null
                val c = board?.takeIf { it.isAttached } ?: return@resolver null
                val ground = stageNow.groundAt(Platforms.LESSON_FLAG).toFloat()
                when (place) {
                    "board" -> c.toWindow(v.all())
                    "cat" -> c.toWindow(v.catRect(run.x, run.y))
                    "pond" -> c.toWindow(v.columnsRect(6, 8, 1.2f))
                    "flag" -> c.toWindow(Rect(v.x(Platforms.LESSON_FLAG.toFloat()), v.y(ground + 2.2f), v.x(Platforms.LESSON_FLAG + 1f), v.y(ground)))
                    "snail" -> stageNow.snails.firstOrNull()?.let { sn ->
                        c.toWindow(Rect(v.x(sn.from - 0.2f), v.y(sn.top + 1f), v.x(sn.from + Platforms.SNAIL_LENGTH + 0.2f), v.y(sn.top.toFloat())))
                    }
                    else -> null
                }
            }
        }
    }

    GameLayout(
        status = {
            val line = when {
                s.over -> stringResource(R.string.platforms_over)
                note == Note.BUMP -> stringResource(R.string.platforms_bump)
                note == Note.SPLASH -> stringResource(R.string.platforms_splash)
                note == Note.FLAG -> stringResource(R.string.platforms_flag)
                note == Note.HOME -> stringResource(R.string.platforms_home)
                note == Note.CLIMB -> stringResource(R.string.platforms_got_climb)
                note == Note.DOUBLE -> stringResource(R.string.platforms_got_double)
                note == Note.STOMP -> stringResource(R.string.platforms_got_stomp)
                note == Note.RESCUE -> stringResource(R.string.platforms_rescued, breedName(stage.lostBreed.coerceAtLeast(0)))
                note == Note.CHIMNEY -> stringResource(R.string.platforms_chimney)
                note == Note.GRAB -> stringResource(R.string.platforms_grab)
                else -> null
            }
            val hearts = stringResource(R.string.platforms_hearts, s.hearts.coerceAtLeast(0), s.maxHearts)
            val bright = s.over || note == Note.HOME || note == Note.CHIMNEY || note == Note.RESCUE
            StatusPill(Modifier.fillMaxWidth().tutorialSpot("status").testTag("platforms-status"), emphasized = bright, shape = RoundedCornerShape(PANEL_CORNER)) {
                // Every row has a fixed height and its words shrink instead of wrapping, so the scene
                // below never changes size while playing (the same answer as the pinball panel).
                val fg = if (bright) p.onPrimary else p.text
                val scoreStyle = MaterialTheme.typography.titleMedium.copy(color = fg, textAlign = TextAlign.Center)
                val newsBox = MaterialTheme.typography.bodyLarge
                // The news keeps the room of two lines; its line height goes with the size the words
                // shrink to, so with large text a long line can take three smaller lines instead of
                // being cut off. The lines sit a little closer than the theme's, since large text
                // sizes grow less than in proportion and three lines must still fit.
                val newsStyle = newsBox.copy(color = fg, textAlign = TextAlign.Center, lineHeight = NEWS_LINE_HEIGHT.em)
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(lineHeight(scoreStyle)), contentAlignment = Alignment.Center) {
                        BasicText(
                            stringResource(R.string.platforms_score, s.cleared, best), style = scoreStyle, maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = scoreStyle.fontSize, stepSize = 1.sp),
                        )
                    }
                    Row(Modifier.height(26.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.semantics(mergeDescendants = true) { contentDescription = hearts }.testTag("platforms-hearts"),
                            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(s.maxHearts) { i ->
                                Canvas(Modifier.size(22.dp).clearAndSetSemantics {}) { drawPlatformsHeart(i < s.hearts, p) }
                            }
                        }
                        // What the power-up is, in a place always kept for it, so nothing moves when it comes;
                        // the time it has left rides over the cat.
                        PowerSlot(powerNow, fg)
                    }
                    // Room for two lines of news is always kept, empty or not.
                    Box(Modifier.fillMaxWidth().height(lineHeight(newsBox) * 2), contentAlignment = Alignment.Center) {
                        if (line != null) {
                            BasicText(
                                line, style = newsStyle, maxLines = 3,
                                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = newsStyle.fontSize, stepSize = 1.sp),
                            )
                        }
                    }
                }
            }
        },
        controls = {
            // The cross keeps its physical layout (left is left) and sits under the thumb.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    val cross = @Composable {
                        RetroCross(
                            arms = listOf(
                                RetroArm(Arrow.LEFT, stringResource(R.string.platforms_left), "platforms-left"),
                                RetroArm(Arrow.RIGHT, stringResource(R.string.platforms_right), "platforms-right", "right"),
                                RetroArm(Arrow.UP, stringResource(R.string.platforms_up), "platforms-up"),
                            ),
                            held = { a -> a == Arrow.RIGHT && walking },
                            onPress = { a, down ->
                                walk(a, down)
                                if (!down && a == Arrow.RIGHT) guide?.completed()
                            },
                            enabled = !s.over,
                            allowed = { a -> guide.lets(a.spot ?: a.tag) },
                        )
                    }
                    val pause = @Composable {
                        RetroPill(
                            stringResource(if (running) R.string.platforms_pause else if (run.tick == 0) R.string.platforms_start else R.string.platforms_continue),
                            { running = !running }, Modifier.tutorialSpot("pause").testTag("platforms-pause"), enabled = !s.over && guide == null,
                        )
                    }
                    val jumpButton = @Composable {
                        RetroButton(
                            stringResource(R.string.platforms_jump), PadIcon.UP,
                            { down -> if (down) jump() else guide?.completed() },
                            Modifier.tutorialSpot("jump").testTag("platforms-jump"),
                            enabled = !s.over && guide.lets("jump"),
                        )
                    }
                    if (!left) {
                        cross(); pause(); jumpButton()
                    } else {
                        jumpButton(); pause(); cross()
                    }
                }
            }
        },
    ) {
        val description = stringResource(R.string.platforms_board, s.stage + 1)
        Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
            Box(contentAlignment = Alignment.TopCenter) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = description }
                        .testTag("platforms-board")
                        .onGloballyPositioned { board = it }
                        .pointerInput(guide) {
                            // A touch on the scene jumps too.
                            awaitEachGesture {
                                awaitFirstDown()
                                val up = waitForUpOrCancellation()
                                if (up != null) {
                                    if (guide != null) guide.allows(null) else jump()
                                }
                            }
                        },
                ) {
                    // Read on every tick, so the scene redraws as the world moves.
                    if (frame < 0) return@Canvas
                    // The same view from frame to frame while the size stays: nothing new on every frame.
                    val v = drawn[0]?.takeIf { drawnSize[0] == size.width && drawnSize[1] == size.height }
                        ?: PlatformsView.of(size.width, size.height).also {
                            drawnSize[0] = size.width
                            drawnSize[1] = size.height
                        }
                    val a = between[0]
                    pose.x = between[1] + (run.x - between[1]) * a
                    pose.y = between[2] + (run.y - between[2]) * a
                    // The moving parts of the world, at the same moment between the last two ticks.
                    val now = if (run.tick > 0) run.tick - 1 + a else 0f
                    pose.facing = run.facing
                    pose.airborne = !run.onGround && run.mishap == PlatformsEvent.NONE
                    pose.rising = run.vy > 0f
                    pose.moving = (run.left || run.right || !run.walkTo.isNaN()) && !run.busy
                    pose.walked = run.walked
                    pose.mishap = run.mishap
                    pose.cheering = run.cheering > 0
                    pose.progress = when {
                        run.recovering > 0 -> 1f - run.recovering / pauseTicks.coerceAtLeast(1).toFloat()
                        run.cheering > 0 -> 1f - run.cheering / cheerTicks.coerceAtLeast(1).toFloat()
                        else -> 0f
                    }
                    pose.breed = cats.chosen
                    pose.climbing = run.climbing
                    pose.riding = if (run.onGround) run.riding else -1
                    pose.power = run.power
                    // The ticks left at the moment drawn, a little before the last tick.
                    pose.powerLeft = (run.powerTicks + 1 - a) / Platforms.powerTicks(state.value.difficulty).toFloat()
                    pose.holding = run.holding >= 0
                    pose.secret = run.secret
                    pose.taken = run.taken
                    pose.stomped = run.stomped
                    pose.foundCat = state.value.foundCat
                    v.follow(stage, now, pose)
                    drawn[0] = v
                    drawPlatforms(v, stage, now, state.value.checkpoint, pose, p)
                }
                if (!running && !s.over && guide == null) {
                    val first = run.tick == 0
                    Column(
                        Modifier.padding(vertical = 24.dp).background(p.surface.copy(alpha = 0.92f), RoundedCornerShape(18.dp)).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            stringResource(if (first) R.string.platforms_ready else R.string.platforms_paused),
                            style = MaterialTheme.typography.titleLarge, color = p.text, textAlign = TextAlign.Center,
                        )
                        if (cats.rescued.size > 1) {
                            CatChoice(cats) {
                                cats = cats.copy(chosen = it)
                                store.save(CATS_KEY, PlatformsCats.serializer(), cats)
                            }
                        }
                        BigButton(stringResource(if (first) R.string.platforms_start else R.string.platforms_continue), { running = true }, Modifier.testTag("platforms-go"))
                    }
                }
            }
        }
    }
}

/**
 * Calls [onTick] every [intervalMs] while [running], like [io.github.fershibli.megagames.games.arcade.GameTicker],
 * but counted on the screen's own frames, and calls [onFrame] once per frame after the ticks due.
 *
 * A plain delay between ticks drifts against the screen: some ticks were shown for one frame, others
 * for two or three, and the scene moved in uneven steps. Here the ticks owed are counted from the
 * frame times, so the game keeps its speed and every tick lands on a frame. [onFrame] gets how far
 * the clock is into the next tick (0 to 1), for drawing between ticks, and [onStart] comes when it
 * starts or continues; after a long stall (the app in the background) the world doesn't race to
 * catch up.
 */
@Composable
private fun FrameTicker(running: Boolean, intervalMs: Long, onStart: () -> Unit, onFrame: (Float) -> Unit, onTick: () -> Unit) {
    val tick by rememberUpdatedState(onTick)
    val start by rememberUpdatedState(onStart)
    val frame by rememberUpdatedState(onFrame)
    LaunchedEffect(running, intervalMs) {
        if (!running) {
            frame(1f)
            return@LaunchedEffect
        }
        start()
        val step = intervalMs * 1_000_000L
        var last = withFrameNanos { it }
        var owed = 0L
        while (true) {
            val now = withFrameNanos { it }
            owed += (now - last).coerceIn(0L, step * MAX_CATCH_UP)
            last = now
            while (owed >= step) {
                tick()
                owed -= step
            }
            frame(owed / step.toFloat())
        }
    }
}

/** At most this many ticks are made up in one frame after a stall. */
private const val MAX_CATCH_UP = 4L

/** The height of one line in [style]: it depends on the text size setting only, never on the words. */
@Composable
private fun lineHeight(style: TextStyle): Dp = with(LocalDensity.current) { style.lineHeight.toDp() }

/** The name of the coat [breed]. */
@Composable
private fun breedName(breed: Int): String = stringResource(BREED_NAMES[breed.coerceIn(0, BREED_NAMES.lastIndex)])

private val BREED_NAMES = intArrayOf(
    R.string.platforms_breed_orange, R.string.platforms_breed_tuxedo, R.string.platforms_breed_black, R.string.platforms_breed_tabby,
    R.string.platforms_breed_striped, R.string.platforms_breed_calico, R.string.platforms_breed_chubby, R.string.platforms_breed_skinny,
)

private val POWER_NAMES = intArrayOf(R.string.platforms_power_climb, R.string.platforms_power_double, R.string.platforms_power_stomp)

/**
 * The power-up the cat has: its picture and its name, which says what it does. The room is always
 * there, empty without a power-up; the name shrinks rather than wrap. The bar for the time it has
 * left is drawn over the cat, where the eyes are.
 */
@Composable
private fun PowerSlot(power: Int, color: androidx.compose.ui.graphics.Color) {
    val p = LocalPalette.current
    val name = if (power in POWER_NAMES.indices) stringResource(POWER_NAMES[power]) else null
    val style = MaterialTheme.typography.bodyLarge.copy(color = color)
    Row(
        Modifier.padding(start = 10.dp).width(POWER_SLOT).semantics { if (name != null) contentDescription = name }.testTag("platforms-power"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(Modifier.size(22.dp)) { if (power in POWER_NAMES.indices) drawPlatformsPower(power, p) }
        if (name != null) {
            // On one line, never broken between words: with large text a long name shrinks instead
            // of showing only its first word.
            BasicText(
                name, Modifier.clearAndSetSemantics {}, style = style, maxLines = 1, softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
            )
        }
    }
}

/** The news' line height, as a share of the size its words end up at. */
private const val NEWS_LINE_HEIGHT = 1.25f

/** The corners of the panel at the top: rounded, but less than a pill, so its lines keep their width to the ends. */
private val PANEL_CORNER = 24.dp

/** The room kept beside the hearts for the power-up's picture and name. */
private val POWER_SLOT = 180.dp

/** The cats found so far, to pick the one to play with: tiles of four, the chosen one marked. */
@Composable
private fun CatChoice(cats: PlatformsCats, choose: (Int) -> Unit) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.platforms_cat_choice, breedName(cats.chosen)),
            style = MaterialTheme.typography.titleMedium, color = p.text, textAlign = TextAlign.Center,
        )
        for (row in cats.rescued.chunked(4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (breed in row) {
                    val chosen = breed == cats.chosen
                    val name = breedName(breed)
                    Box(
                        Modifier.size(56.dp)
                            .background(if (chosen) p.primary.copy(alpha = 0.25f) else p.surfaceAlt, RoundedCornerShape(12.dp))
                            .border(if (chosen) 3.dp else 1.dp, if (chosen) p.primary else p.outline, RoundedCornerShape(12.dp))
                            .selectable(selected = chosen, role = Role.RadioButton) { choose(breed) }
                            .semantics { contentDescription = name }
                            .testTag("platforms-cat-$breed")
                            .padding(6.dp),
                    ) {
                        Canvas(Modifier.fillMaxSize()) { drawPlatformsBreed(breed, p) }
                    }
                }
            }
        }
    }
}
