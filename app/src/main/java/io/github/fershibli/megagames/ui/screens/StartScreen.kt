package io.github.fershibli.megagames.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.GameVariant
import io.github.fershibli.megagames.core.MATCH_LENGTHS
import io.github.fershibli.megagames.core.TIME_LIMITS
import io.github.fershibli.megagames.core.TableSize
import io.github.fershibli.megagames.core.offersMatches
import io.github.fershibli.megagames.core.offersTimeLimit
import io.github.fershibli.megagames.ui.art.GameThumbnail
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.components.AppIcon
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.FloatingGear
import io.github.fershibli.megagames.ui.components.IconView
import io.github.fershibli.megagames.ui.components.TopBar
import io.github.fershibli.megagames.ui.components.takeTurnsIcon
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.ProvideGameLanguage
import io.github.fershibli.megagames.ui.theme.currentHaptics
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.spec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The choices a game starts with, as asked on its [StartScreen]. Each one only counts in the games
 * that ask it: [variant] with rules to choose, [together] where people can take turns, [difficulty]
 * against the computer, [table] with more than one table size, [bestOf] in a match against the
 * computer and [minutes] in a game played alone against the clock.
 */
data class GameChoices(
    val variant: GameVariant? = null,
    val together: Boolean = false,
    val difficulty: Difficulty = Difficulty.EASY,
    val table: TableSize? = null,
    val bestOf: Int = 1,
    val minutes: Int = 0,
)

/** True when people can take turns on the device with these rules (a replay of famous games cannot). */
fun GameId.offersMode(variant: GameVariant?): Boolean = takeTurns && variant?.takeTurns != false

/** The level this game uses for [wanted]: the same one, or the closest one below that the game offers. */
fun GameId.levelFor(wanted: Difficulty): Difficulty =
    if (wanted in levels) wanted else levels[levels.lastIndex.coerceAtMost(wanted.ordinal)]

/**
 * A game's own page before it starts: its picture and what it is about, "Learn to play", and every
 * question the game has on the same page (the rules, who plays, the level, how many at the table,
 * the match length and the time limit), each a row of big options with the last answer already
 * chosen. So a game the player knows starts with one tap on "Play", and changing one answer is one
 * more tap. A game only shows the questions it has; a game with none (a pet, a farm) shows its
 * picture and "Play".
 */
@Composable
fun StartScreen(
    game: GameId,
    initial: GameChoices,
    onPlay: (GameChoices) -> Unit,
    onLearn: () -> Unit,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    language: AppLanguage? = null,
    intro: StartIntro = StartIntro.CURRENT,
) {
    val p = LocalPalette.current
    var choices by remember(game) { mutableStateOf(initial.copy(difficulty = game.levelFor(initial.difficulty))) }
    val variant = choices.variant
    val mode = game.offersMode(variant)
    val together = mode && choices.together
    val askLevel = game.hasDifficulty && !together
    val askTable = game.tables.size > 1
    val askMatch = game.offersMatches && !together
    val anyQuestion = game.variants.isNotEmpty() || mode || askLevel || askTable || askMatch || game.offersTimeLimit
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(game.title), onSettings)
            val scroll = rememberScrollState()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .testTag("start-page")
                        .verticalScroll(scroll)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Intro(game, intro, anyQuestion, language, onLearn)
    
                    if (game.variants.isNotEmpty() && variant != null) {
                        OptionGroup(
                            stringResource(R.string.choose_variant), "start-rules", game.variants.size, game.variants.indexOf(variant).coerceAtLeast(0),
                            onSelect = { i ->
                                val picked = game.variants[i]
                                // Rules nobody can play taking turns are played with the computer.
                                choices = choices.copy(variant = picked, together = choices.together && game.offersMode(picked))
                            },
                            label = { i -> stringResource(game.variants[i].name) },
                            // The rules are read in the language the game will be played in.
                            language = language,
                            note = { stringResource(variant.description) },
                        )
                    }
                    if (mode) {
                        val names = listOf(stringResource(R.string.mode_computer), stringResource(R.string.take_turns))
                        val icons = listOf(AppIcon.COMPUTER, takeTurnsIcon())
                        OptionGroup(
                            stringResource(R.string.how_to_play), "start-mode", 2, if (together) 1 else 0,
                            onSelect = { choices = choices.copy(together = it == 1) },
                            note = { stringResource(if (together) R.string.take_turns_desc else R.string.mode_computer_desc) },
                            label = { names[it] },
                        ) { i, _ ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconView(icons[i], p.primary, size = 32.dp)
                                OptionText(names[i], i == (if (together) 1 else 0))
                            }
                        }
                    }
                    if (askLevel) {
                        val levels = game.levels
                        OptionGroup(
                            stringResource(R.string.choose_difficulty), "start-level", levels.size, levels.indexOf(choices.difficulty).coerceAtLeast(0),
                            onSelect = { choices = choices.copy(difficulty = levels[it]) },
                            label = { stringResource(levels[it].label) },
                        )
                    }
                    if (askTable) {
                        val tables = game.tables
                        val table = choices.table?.takeIf { it in tables } ?: tables.first()
                        val who = if (together) pluralStringResource(R.plurals.seats_people, table.seats, table.seats)
                        else pluralStringResource(R.plurals.seats_with_computer, table.seats - 1, table.seats - 1)
                        OptionGroup(
                            stringResource(R.string.seats_title), "start-table", tables.size, tables.indexOf(table),
                            onSelect = { choices = choices.copy(table = tables[it]) },
                            label = { i -> tables[i].seats.toString() },
                            // The game's own notes ("in pairs") are read in the language the game will be played in.
                            language = language,
                            note = { who },
                            perRow = 2,
                        ) { i, chosen ->
                            val t = tables[i]
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SeatsPicture(t.seats, t.teams, p.primary, p.pieces, p.text, 40.dp)
                                    OptionText(t.seats.toString(), chosen, MaterialTheme.typography.headlineSmall)
                                }
                                t.note?.let {
                                    Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = p.textMuted, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                    if (askMatch) {
                        OptionGroup(
                            stringResource(R.string.options_match), "start-match", MATCH_LENGTHS.size, MATCH_LENGTHS.indexOf(choices.bestOf).coerceAtLeast(0),
                            onSelect = { choices = choices.copy(bestOf = MATCH_LENGTHS[it]) },
                            label = { MATCH_LENGTHS[it].let { n -> if (n == 1) stringResource(R.string.options_single) else stringResource(R.string.options_best_of, n) } },
                        )
                    }
                    if (game.offersTimeLimit) {
                        OptionGroup(
                            stringResource(R.string.options_time), "start-time", TIME_LIMITS.size, TIME_LIMITS.indexOf(choices.minutes).coerceAtLeast(0),
                            onSelect = { choices = choices.copy(minutes = TIME_LIMITS[it]) },
                            label = { TIME_LIMITS[it].let { m -> if (m == 0) stringResource(R.string.options_no_limit) else stringResource(R.string.options_minutes, m) } },
                        )
                    }
                }
                // Options below the fold fade out under the buttons, with an arrow, so nobody misses them.
                MoreBelow(scroll.canScrollForward, Modifier.align(Alignment.BottomCenter))
            }
            Column(Modifier.fillMaxWidth().background(p.surface).padding(16.dp)) {
                ActionBar {
                    BigButton(stringResource(R.string.play_game), { onPlay(choices) }, Modifier.testTag("start-play"), icon = AppIcon.NEXT)
                    BigButton(stringResource(R.string.back), onBack, icon = AppIcon.BACK, style = ButtonStyle.SECONDARY)
                }
            }
        }
        FloatingGear(onSettings)
    }
}

/** Draft layouts for the top of the start page, to compare side by side before picking one. */
enum class StartIntro { CURRENT, CENTERED, COMPACT, CARD }

/** The top of the start page: the game's picture, what it is about and "Learn to play". */
@Composable
private fun Intro(game: GameId, intro: StartIntro, anyQuestion: Boolean, language: AppLanguage?, onLearn: () -> Unit) {
    val p = LocalPalette.current
    val learn = stringResource(R.string.learn_to_play)
    @Composable
    fun About(modifier: Modifier = Modifier, center: Boolean = true) = ProvideGameLanguage(language) {
        Text(
            stringResource(game.howTo),
            modifier,
            style = MaterialTheme.typography.bodyLarge,
            color = p.text,
            textAlign = if (center) TextAlign.Center else TextAlign.Start,
        )
    }
    when (intro) {
        StartIntro.CURRENT -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            if (anyQuestion) {
                // A small picture beside the sentence, so the questions fit under it.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Picture(game, 96.dp)
                    About(Modifier.weight(1f), center = false)
                }
            } else {
                Picture(game, 200.dp)
                About()
            }
            BigButton(learn, onLearn, Modifier.fillMaxWidth(), icon = AppIcon.INFO, style = ButtonStyle.SECONDARY)
        }
        // The same for every game: a picture in the middle, the sentence under it, then the button.
        StartIntro.CENTERED -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Picture(game, 120.dp)
            About()
            BigButton(learn, onLearn, Modifier.fillMaxWidth(), icon = AppIcon.INFO, style = ButtonStyle.SECONDARY)
        }
        // A smaller picture and a smaller button, so the first question shows on any phone.
        StartIntro.COMPACT -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Picture(game, 88.dp)
            About()
            BigButton(learn, onLearn, icon = AppIcon.INFO, style = ButtonStyle.SECONDARY, compact = true)
        }
        // Picture, sentence and "Learn to play" in one card, apart from the questions under it.
        StartIntro.CARD -> Surface(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.5f)),
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Picture(game, 88.dp)
                About()
                BigButton(learn, onLearn, Modifier.fillMaxWidth(), icon = AppIcon.INFO, style = ButtonStyle.SECONDARY, compact = true)
            }
        }
    }
}

@Composable
private fun Picture(game: GameId, side: Dp) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(side)
            .shadow(6.dp, RoundedCornerShape(side * 0.11f))
            .clip(RoundedCornerShape(side * 0.11f))
            .background(p.surface),
    ) { GameThumbnail(game, Modifier.fillMaxSize()) }
}

/** An option's name: bold when chosen, so the choice does not rest on color alone. */
@Composable
private fun OptionText(text: String, chosen: Boolean, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge) {
    Text(
        text,
        style = style.copy(fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal),
        color = LocalPalette.current.text,
        textAlign = TextAlign.Center,
    )
}

/**
 * One question of the start page: its title and its answers as big options sharing the width,
 * [perRow] to a row (all on one row up to three, then two or three per row), the chosen one
 * outlined, tinted and bold. [note] explains the chosen answer under the options. Each option is
 * a radio button for screen readers; [option] draws it (its [label] by default). The options and
 * the note are shown in [language], the one the game will be played in; the title in the app's.
 */
/**
 * The sign that the page goes on below: the options fade into the background and a down arrow
 * sits over them. It is gone once the last option is in view, and it takes no taps, so the
 * option under it can still be chosen.
 */
@Composable
private fun MoreBelow(visible: Boolean, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val shown by animateFloatAsState(if (visible) 1f else 0f, currentMotion.spec(250), label = "more-below")
    if (shown == 0f) return
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .alpha(shown)
            .background(Brush.verticalGradient(listOf(p.background.copy(alpha = 0f), p.background.copy(alpha = 0.85f), p.background)))
            // Nothing to read aloud: a screen reader already says that the page scrolls.
            .clearAndSetSemantics { testTag = "start-more" },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(Modifier.padding(bottom = 6.dp).size(28.dp)) {
            val w = size.width
            val h = size.height
            drawPath(
                Path().apply {
                    moveTo(w * 0.18f, h * 0.36f)
                    lineTo(w * 0.5f, h * 0.66f)
                    lineTo(w * 0.82f, h * 0.36f)
                },
                p.primary,
                style = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun OptionGroup(
    title: String,
    tag: String,
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    label: @Composable (Int) -> String,
    language: AppLanguage? = null,
    note: (@Composable () -> String)? = null,
    perRow: Int = when {
        count <= 3 -> count
        count == 4 -> 2
        else -> 3
    },
    option: @Composable (index: Int, chosen: Boolean) -> Unit = { i, chosen -> OptionText(label(i), chosen) },
) {
    val p = LocalPalette.current
    val haptics = currentHaptics
    Column(Modifier.fillMaxWidth().testTag(tag), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            Modifier.fillMaxWidth().semantics { heading() },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = p.text,
        )
        ProvideGameLanguage(language) {
            Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (0 until count).chunked(perRow.coerceAtLeast(1)).forEach { row ->
                    // Options of a row share its height, so a name on two lines keeps them aligned.
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { i ->
                            val chosen = i == selected
                            Surface(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 56.dp)
                                    .selectable(chosen, role = Role.RadioButton) {
                                        haptics.button()
                                        onSelect(i)
                                    }
                                    .testTag("$tag-$i"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (chosen) p.highlight.copy(alpha = 0.55f) else p.background,
                                border = BorderStroke(
                                    if (chosen) 3.dp else if (p.strongOutlines) 2.dp else 1.dp,
                                    if (chosen) p.primary else p.outline.copy(alpha = if (p.strongOutlines) 1f else 0.5f),
                                ),
                            ) {
                                Box(Modifier.padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    option(i, chosen)
                                }
                            }
                        }
                        repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (note != null) {
                Text(note(), Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
            }
        }
    }
}

/**
 * A round table seen from above with one dot per seat. Split into teams, each team has its own
 * color (team = seat % teams, so partners sit apart, like at the game itself).
 */
@Composable
private fun SeatsPicture(seats: Int, teams: Int, seat: Color, teamColors: List<Color>, table: Color, side: Dp) {
    Canvas(Modifier.size(side)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension * 0.26f
        drawCircle(table, r, c, style = Stroke(size.minDimension * 0.05f))
        repeat(seats) { i ->
            val a = 2 * PI * i / seats + PI / 2
            val color = if (teams in 2 until seats) teamColors[intArrayOf(1, 0, 2)[i % teams]] else seat
            drawCircle(color, size.minDimension * 0.1f, Offset(c.x + (r * 1.55f * cos(a)).toFloat(), c.y + (r * 1.55f * sin(a)).toFloat()))
        }
    }
}
