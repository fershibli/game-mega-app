package io.github.fershibli.megagames.games.flags

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.components.AppIcon
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.components.LoadingBox
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.components.TouchTarget
import io.github.fershibli.megagames.ui.components.lets
import io.github.fershibli.megagames.ui.components.toWindow
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.ui.theme.currentHaptics
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.spec
import io.github.fershibli.megagames.ui.theme.wait
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pause after the last answer before the end of the game. */
private const val DONE_PAUSE_MS = 600L

@Composable
fun FlagsGame(host: GameHost) {
    LoadGame(host, FlagsState.serializer(), { Flags.newGame(host.difficulty) }) { state -> FlagsScreen(state, host) }
}

/** The flag on screen and the names of the countries, read from the assets away from the main thread. */
private class FlagsArt(val picture: FlagPicture, val names: Map<String, String>)

@Composable
private fun FlagsScreen(state: MutableState<FlagsState>, host: GameHost) {
    val s = state.value
    val p = LocalPalette.current
    val pace = currentPace
    val motion = currentMotion
    val haptics = currentHaptics
    val resources = LocalResources.current
    val assets = LocalContext.current.assets
    val language = LocalSettings.current.language.resolve()
    val guide = LocalTutorial.current
    val question = s.question

    val art by produceState<FlagsArt?>(null, question.answer, language) {
        value = withContext(Dispatchers.Default) {
            FlagsArt(FlagBook.picture(assets, question.answer), FlagBook.names(assets, language))
        }
        // Read the next flag while this one is on screen, so Next shows it at once.
        s.questions.getOrNull(s.index + 1)?.let { next -> withContext(Dispatchers.Default) { FlagBook.picture(assets, next.answer) } }
    }
    // The outline fades in when Hint is pressed.
    val outlineAlpha = remember(question.answer) { Animatable(if (s.hinted) 1f else 0f) }
    LaunchedEffect(s.hinted) { if (s.hinted) outlineAlpha.animateTo(1f, motion.spec(400)) }

    fun pick(country: String) {
        val before = state.value
        state.value = Flags.pick(before, country)
        if (state.value !== before) {
            if (country == before.question.answer) haptics.won() else haptics.nudge()
        }
    }

    fun hint() { state.value = Flags.hint(state.value) }

    LaunchedEffect(s.done) {
        if (!s.done || guide != null) return@LaunchedEffect
        pace.wait(DONE_PAUSE_MS)
        val detail = buildString {
            append(resources.getString(R.string.flags_result, s.right, s.questions.size))
            if (s.hints > 0) append(' ').append(resources.getString(R.string.flags_hints_used, s.hints))
        }
        host.finish(GameOutcome(Flags.won(s), detail))
    }

    // Where the flag and the outline are drawn, for the lesson's rings.
    var board by remember { mutableStateOf<LayoutCoordinates?>(null) }
    if (guide != null) {
        LaunchedEffect(guide) {
            guide.perform = { place ->
                when {
                    place == "hint" -> hint()
                    place.startsWith("option:") -> pick(place.removePrefix("option:"))
                }
            }
            guide.resolver = { place ->
                val c = board?.takeIf { it.isAttached }
                if (c == null) null else {
                    val (flag, outline) = flagsAreas(Size(c.size.width.toFloat(), c.size.height.toFloat()), state.value.hinted, art?.picture)
                    when (place) {
                        "flag" -> c.toWindow(flag)
                        "outline" -> outline?.let { c.toWindow(it) }
                        else -> null
                    }
                }
            }
        }
    }

    GameLayout(
        status = {
            val progress = stringResource(R.string.flags_progress, s.index + 1, s.questions.size, s.right)
            val names = art?.names
            val message = when {
                !s.answered -> stringResource(if (s.hinted) R.string.flags_hint_shown else R.string.flags_question)
                s.picked == question.answer -> stringResource(R.string.flags_right)
                else -> stringResource(R.string.flags_wrong, names?.get(question.answer).orEmpty())
            }
            StatusPill(
                "$progress\n$message",
                Modifier.tutorialSpot("status").testTag("flags-status"),
                emphasized = s.answered && s.picked == question.answer,
            )
        },
        controls = {
            val names = art?.names
            if (names == null) {
                LoadingBox(Modifier.fillMaxWidth().height(120.dp))
            } else {
                FlagOptions(s, names, Modifier.tutorialSpot("options")) { country ->
                    if (guide == null) pick(country) else if (guide.allows("option:$country")) { pick(country); guide.completed() }
                }
            }
            val playing = !s.done && !host.finished
            ActionBar {
                BigButton(
                    stringResource(R.string.hint), { hint() },
                    Modifier.tutorialSpot("hint").testTag("flags-hint"),
                    icon = AppIcon.HINT, style = ButtonStyle.SECONDARY,
                    enabled = playing && !s.answered && !s.hinted && guide.lets("hint"), compact = true,
                )
                BigButton(
                    stringResource(if (s.last) R.string.flags_finish else R.string.flags_next), { state.value = Flags.next(state.value) },
                    Modifier.tutorialSpot("next").testTag("flags-next"),
                    icon = AppIcon.NEXT, enabled = playing && s.answered && guide == null, compact = true,
                )
            }
        },
    ) {
        val picture = art?.picture
        if (picture == null) {
            LoadingBox(Modifier.fillMaxSize())
        } else {
            // Screen readers hear that the outline is showing too.
            val flagDescription = stringResource(R.string.flags_flag) + if (s.hinted) ". " + stringResource(R.string.flags_outline) else ""
            val edgeWidth = with(LocalDensity.current) { (if (p.strongOutlines) 3.dp else 1.dp).toPx() }
            Canvas(
                Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    .onGloballyPositioned { board = it }
                    .semantics { contentDescription = flagDescription }
                    .testTag("flags-board"),
            ) {
                val (flagArea, outlineArea) = flagsAreas(size, s.hinted, picture)
                drawFlag(picture, flagArea, if (p.strongOutlines) p.text else p.outline, edgeWidth)
                if (outlineArea != null) {
                    val a = outlineAlpha.value
                    val corner = CornerRadius(minOf(outlineArea.width, outlineArea.height) * 0.08f)
                    drawRoundRect(p.surfaceAlt.copy(alpha = a), outlineArea.topLeft, outlineArea.size, corner)
                    drawRoundRect(p.outline.copy(alpha = a), outlineArea.topLeft, outlineArea.size, corner, style = Stroke(edgeWidth))
                    val inset = minOf(outlineArea.width, outlineArea.height) * 0.1f
                    drawCountryOutline(picture, outlineArea.deflate(inset), p.text.copy(alpha = a))
                }
            }
        }
    }
}

/**
 * Where the flag goes and, after Hint, the outline of its country: side by side or one above the
 * other, whichever shows both bigger (a tall country like Chile goes beside its flag, a wide one
 * like Nepal under it).
 */
internal fun flagsAreas(size: Size, hinted: Boolean, picture: FlagPicture?): Pair<Rect, Rect?> {
    val all = Rect(Offset.Zero, size)
    if (!hinted || picture == null) return all to null
    val gap = minOf(size.width, size.height) * 0.05f
    val ratio = picture.ratio
    val shape = picture.outlineSize
    fun fit(area: Rect, w: Float, h: Float) = minOf(area.width / w, area.height / h)
    // Beside: the flag takes what it needs of up to 60% of the width.
    val besideW = minOf(size.width * 0.6f, size.height * ratio)
    val beside = Rect(0f, 0f, besideW, size.height) to Rect(besideW + gap, 0f, size.width, size.height)
    // Above: the flag takes what it needs of up to 58% of the height.
    val aboveH = minOf(size.height * 0.58f, size.width / ratio)
    val above = Rect(0f, 0f, size.width, aboveH) to Rect(0f, aboveH + gap, size.width, size.height)
    val layouts = listOf(beside, above)
    val flagScales = layouts.map { fit(it.first, ratio, 1f) }
    val outlineScales = layouts.map { fit(it.second.deflate(minOf(it.second.width, it.second.height) * 0.1f), shape.width, shape.height) }
    val scores = layouts.indices.map { flagScales[it] / flagScales.max() + outlineScales[it] / outlineScales.max() }
    return layouts[if (scores[0] >= scores[1]) 0 else 1]
}

/**
 * The names to choose from, two to a row. After the answer the right name is ticked and a wrong
 * pick is crossed, so the colors are never the only clue.
 */
@Composable
private fun FlagOptions(s: FlagsState, names: Map<String, String>, modifier: Modifier, onPick: (String) -> Unit) {
    val options = s.question.options
    // Every name gets room for two lines, so the buttons of a row stay the same height.
    val label = MaterialTheme.typography.labelLarge
    val line = if (label.lineHeight.isSpecified) label.lineHeight else label.fontSize * 1.3f
    val height = with(LocalDensity.current) { maxOf(TouchTarget, (line * 2).toDp() + 18.dp) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in options.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (country in row) {
                    val right = country == s.question.answer
                    val revealed = s.answered && (right || country == s.picked)
                    val name = names[country] ?: country
                    BigButton(
                        name, { onPick(country) },
                        Modifier.weight(1f).heightIn(min = height).tutorialSpot("option:$country").testTag("flags-option-$country"),
                        icon = when {
                            !revealed -> null
                            right -> AppIcon.CHECK
                            else -> AppIcon.CLOSE
                        },
                        style = when {
                            !revealed -> ButtonStyle.SECONDARY
                            right -> ButtonStyle.PRIMARY
                            else -> ButtonStyle.DANGER
                        },
                        enabled = !s.answered || revealed,
                        compact = true,
                    )
                }
                if (row.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
    }
}
