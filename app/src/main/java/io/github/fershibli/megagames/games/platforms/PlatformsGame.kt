package io.github.fershibli.megagames.games.platforms

import androidx.compose.foundation.Canvas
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
import io.github.fershibli.megagames.games.arcade.GameTicker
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

@Composable
fun PlatformsGame(host: GameHost) {
    val store = rememberWorldStore()
    LoadGame(host, PlatformsState.serializer(), {
        Platforms.newGame(host.difficulty, Random.nextLong(), Records.best(store, host.game, host.difficulty))
    }) { state -> PlatformsScreen(state, host, store) }
}

/** What the status line says after the last thing that happened. */
private enum class Note { NONE, BUMP, SPLASH, FLAG, HOME }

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
    // Whether the cat walks by itself (in the lesson), so the right arm shows pressed.
    var walking by remember { mutableStateOf(false) }
    // The pauses after a fright or at the cottage follow the player's pace.
    val pauseTicks by rememberUpdatedState(Platforms.ticksOf((Platforms.RECOVER_MS * pace.factor).toLong()))
    val cheerTicks by rememberUpdatedState(Platforms.ticksOf((Platforms.CHEER_MS * pace.factor).toLong()))
    val pose = remember { CatPose() }
    var board by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // The last view drawn (where the camera is), for the lesson to point at; not part of the screen's state.
    val drawn = remember { arrayOfNulls<PlatformsView>(1) }
    // A jump asked for in the lesson before the cat reached the pond waits until it gets there.
    val lessonJump = remember { booleanArrayOf(false) }
    // A walk to the flag asked for while the lesson's jump is still on its way waits until the cat lands.
    val lessonToFlag = remember { booleanArrayOf(false) }

    fun react(event: PlatformsEvent) {
        when (event) {
            PlatformsEvent.BUMP -> note = Note.BUMP
            PlatformsEvent.SPLASH -> note = Note.SPLASH
            PlatformsEvent.FLAG -> note = Note.FLAG
            PlatformsEvent.HOME -> note = Note.HOME
            PlatformsEvent.JUMP -> if (note == Note.HOME || note == Note.FLAG) note = Note.NONE
            else -> Unit
        }
    }

    GameTicker((running || guide != null) && !s.over, Platforms.TICK_MS) {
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
        val next = Platforms.step(before, stageNow, run, pauseTicks, cheerTicks)
        if (next != before) state.value = next
        react(run.event)
        val nowWalking = !run.walkTo.isNaN()
        if (walking != nowWalking) walking = nowWalking
        frame++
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
                else -> null
            }
            val hearts = stringResource(R.string.platforms_hearts, s.hearts.coerceAtLeast(0), s.maxHearts)
            val bright = s.over || note == Note.HOME
            StatusPill(Modifier.fillMaxWidth().tutorialSpot("status").testTag("platforms-status"), emphasized = bright) {
                // Every row has a fixed height and its words shrink instead of wrapping, so the scene
                // below never changes size while playing (the same answer as the pinball panel).
                val fg = if (bright) p.onPrimary else p.text
                val scoreStyle = MaterialTheme.typography.titleMedium.copy(color = fg, textAlign = TextAlign.Center)
                val newsStyle = MaterialTheme.typography.bodyLarge.copy(color = fg, textAlign = TextAlign.Center)
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(lineHeight(scoreStyle)), contentAlignment = Alignment.Center) {
                        BasicText(
                            stringResource(R.string.platforms_score, s.cleared, best), style = scoreStyle, maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = scoreStyle.fontSize, stepSize = 1.sp),
                        )
                    }
                    Row(
                        Modifier.height(26.dp).semantics(mergeDescendants = true) { contentDescription = hearts }.testTag("platforms-hearts"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(s.maxHearts) { i ->
                            Canvas(Modifier.size(22.dp).clearAndSetSemantics {}) { drawPlatformsHeart(i < s.hearts, p) }
                        }
                    }
                    // Room for two lines of news is always kept, empty or not.
                    Box(Modifier.fillMaxWidth().height(lineHeight(newsStyle) * 2), contentAlignment = Alignment.Center) {
                        if (line != null) {
                            BasicText(
                                line, style = newsStyle, maxLines = 2,
                                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = newsStyle.fontSize, stepSize = 1.sp),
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
                    val v = PlatformsView.of(size.width, size.height)
                    pose.x = run.x
                    pose.y = run.y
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
                    v.follow(run.x, stage.columns)
                    drawn[0] = v
                    drawPlatforms(v, stage, run.tick.toFloat(), state.value.checkpoint, pose, p)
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
                        BigButton(stringResource(if (first) R.string.platforms_start else R.string.platforms_continue), { running = true }, Modifier.testTag("platforms-go"))
                    }
                }
            }
        }
    }
}

/** The height of one line in [style]: it depends on the text size setting only, never on the words. */
@Composable
private fun lineHeight(style: TextStyle): Dp = with(LocalDensity.current) { style.lineHeight.toDp() }
