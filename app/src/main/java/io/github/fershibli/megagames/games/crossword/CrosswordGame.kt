package io.github.fershibli.megagames.games.crossword

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameId
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.games.words.WordKit
import io.github.fershibli.megagames.ui.art.pxToSp
import io.github.fershibli.megagames.ui.art.text
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.components.AppIcon
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.KeyButton
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.RoundIconButton
import io.github.fershibli.megagames.ui.components.lets
import io.github.fershibli.megagames.ui.components.toWindow
import io.github.fershibli.megagames.ui.components.tutorialSpot
import io.github.fershibli.megagames.ui.theme.LocalGameLanguage
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.wait
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
data class CrosswordState(
    val size: Int,
    val language: AppLanguage,
    val words: List<PlacedWord>,
    /** Letters typed by the player, one per cell ("" = empty). */
    val entries: List<String>,
    val selected: Int,
    val across: Boolean = true,
    /** Letters offered in the letter bank come from here (distractors). */
    val alphabet: List<String>,
    /** Cells whose letter is given from the start (the first letter of each word on Easy). */
    val given: List<Int> = emptyList(),
) {
    fun solution(): Map<Int, String> {
        val out = HashMap<Int, String>()
        words.forEach { w -> w.cells(size).forEachIndexed { k, c -> out[c] = w.letters[k] } }
        return out
    }
    fun wordAt(cell: Int, acrossDir: Boolean) = words.firstOrNull { it.across == acrossDir && cell in it.cells(size) }
    fun currentWord() = wordAt(selected, across) ?: wordAt(selected, !across)
}

fun dictionaryFile(lang: AppLanguage) = "crossword/" + when (lang) {
    AppLanguage.PORTUGUESE -> "pt"
    AppLanguage.SPANISH -> "es"
    AppLanguage.FRENCH -> "fr"
    AppLanguage.ITALIAN -> "it"
    AppLanguage.GERMAN -> "de"
    AppLanguage.RUSSIAN -> "ru"
    AppLanguage.JAPANESE -> "ja"
    AppLanguage.CHINESE -> "zh"
    AppLanguage.ARABIC -> "ar"
    else -> "en"
} + ".txt"

fun newCrossword(context: Context, language: AppLanguage, difficulty: Difficulty, random: Random = Random.Default): CrosswordState {
    val entries = WordKit.dictionary(context, language)
    val size = Crossword.sizeFor(difficulty, language.syllabic)
    val recent = WordKit.recent(context, GameId.CROSSWORD.key, language)
    val words = Crossword.generate(entries, size, Crossword.targetWords(difficulty, language.syllabic), random, difficulty, recent.toSet())
    WordKit.remember(context, GameId.CROSSWORD.key, language, words.map { it.letters })
    val alphabet = entries.flatMap { it.letters }.distinct()
    // On Easy the first letter of every word is already in place.
    val given = if (difficulty == Difficulty.EASY) words.map { it.cell(0, size) }.distinct() else emptyList()
    val letters = words.flatMap { w -> w.cells(size).zip(w.letters) }.toMap()
    val entered = List(size * size) { if (it in given) letters.getValue(it) else "" }
    val first = words.first()
    val start = first.cells(size).firstOrNull { it !in given } ?: first.cell(0, size)
    return CrosswordState(size, language, words, entered, start, first.across, alphabet, given)
}

@Composable
fun CrosswordGame(host: GameHost) {
    val context = LocalContext.current.applicationContext
    val language = LocalGameLanguage.current
    LoadGame(host, CrosswordState.serializer(), { newCrossword(context, language, host.difficulty) }) { state -> CrosswordScreen(state, host) }
}

@Composable
private fun CrosswordScreen(state: MutableState<CrosswordState>, host: GameHost) {
    val s = state.value
    val solution = remember(s.words) { s.solution() }
    val showErrors = host.difficulty != Difficulty.HARD
    val syllabic = s.language.syllabic
    val useBank = s.language.letterBank || host.difficulty == Difficulty.EASY
    // Arabic crosswords read right to left: the grid is shown mirrored, so every across word
    // starts on the right.
    val rtl = s.language.rightToLeft
    val word = s.currentWord()
    val solved = solution.all { (cell, letter) -> s.entries[cell] == letter }
    val scale = LocalSettings.current.pieceScale
    // In a lesson, the guide says which square, letter or button may be touched.
    val guide = LocalTutorial.current
    var grid by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val pace = currentPace
    LaunchedEffect(solved) { if (solved) { pace.wait(600); host.finish(GameOutcome(true, null)) } }

    fun select(cell: Int, acrossDir: Boolean) {
        state.value = s.copy(selected = cell, across = if (s.wordAt(cell, acrossDir) != null) acrossDir else !acrossDir)
    }

    fun moveToWord(delta: Int) {
        val idx = s.words.indexOf(word).let { if (it < 0) 0 else it }
        val next = s.words[(idx + delta + s.words.size) % s.words.size]
        val cells = next.cells(s.size)
        state.value = s.copy(selected = cells.firstOrNull { s.entries[it] != solution[it] } ?: cells.first(), across = next.across)
    }

    fun type(letter: String) {
        val w = word ?: return
        // A given letter stays: typing on it just moves on.
        val entries = s.entries.toMutableList().also { if (s.selected !in s.given) it[s.selected] = letter }
        val cells = w.cells(s.size)
        val pos = cells.indexOf(s.selected)
        // Next empty cell in this word, else simply the next cell that isn't given, else stay.
        val nextCell = (cells.drop(pos + 1) + cells.take(pos)).firstOrNull { entries[it].isEmpty() }
            ?: cells.drop(pos + 1).firstOrNull { it !in s.given } ?: s.selected
        state.value = s.copy(entries = entries, selected = nextCell, across = w.across)
    }

    fun erase() {
        val w = word ?: return
        val cells = w.cells(s.size)
        val pos = cells.indexOf(s.selected)
        val target = if ((s.entries[s.selected].isEmpty() || s.selected in s.given) && pos > 0) cells[pos - 1] else s.selected
        if (target in s.given) { state.value = s.copy(selected = target, across = w.across); return }
        state.value = s.copy(entries = s.entries.toMutableList().also { it[target] = "" }, selected = target, across = w.across)
    }

    fun hint() {
        solution[s.selected]?.let { type(it) }
    }

    /** A letter key: in a lesson only the right letter answers, and only when a letter is asked. */
    fun typeKey(letter: String) {
        if (guide == null) return type(letter)
        if (guide.allows(if (letter == solution[s.selected]) "letter" else "key:$letter")) {
            type(letter)
            guide.completed()
        }
    }

    // Only the rows and columns that hold letters are shown, so the squares are as big as possible.
    val minR = solution.keys.minOf { it / s.size }
    val minC = solution.keys.minOf { it % s.size }
    val rows = solution.keys.maxOf { it / s.size } - minR + 1
    val cols = solution.keys.maxOf { it % s.size } - minC + 1
    fun shownCol(c: Int) = if (rtl) cols - 1 - (c - minC) else c - minC

    if (guide != null) {
        SideEffect {
            guide.perform = { spot ->
                when {
                    spot == "letter" -> solution[s.selected]?.let { type(it) }
                    spot == "hint" -> hint()
                    spot == "next" -> moveToWord(1)
                    spot.startsWith("cell:") -> spot.removePrefix("cell:").toIntOrNull()?.let { select(it, s.across) }
                }
            }
            guide.resolver = { place ->
                val now = state.value
                when {
                    // "letter": the key of the letter that goes in the chosen square.
                    place == "letter" -> solution[now.selected]?.let { guide.rect("key:$it") }
                    else -> grid?.takeIf { it.isAttached }?.let { g ->
                        val cell = g.size.width / cols.toFloat()
                        fun square(i: Int) = Rect(shownCol(i % s.size) * cell, (i / s.size - minR) * cell, (shownCol(i % s.size) + 1) * cell, (i / s.size - minR + 1) * cell)
                        // "board", a square ("cell:2") or every square of a word ("word:1", by its number).
                        val squares = when {
                            place == "board" -> solution.keys.toList()
                            place.startsWith("cell:") -> listOfNotNull(place.removePrefix("cell:").toIntOrNull()?.takeIf { it in solution })
                            place.startsWith("word:") -> s.words.firstOrNull { it.number.toString() == place.removePrefix("word:") }?.cells(s.size).orEmpty()
                            else -> emptyList()
                        }
                        squares.map(::square).takeIf { it.isNotEmpty() }
                            ?.let { r -> g.toWindow(Rect(r.minOf { it.left }, r.minOf { it.top }, r.maxOf { it.right }, r.maxOf { it.bottom })) }
                    }
                }
            }
        }
    }

    GameLayout(
        controls = {
            // Clue bar with previous / next word.
            val p = LocalPalette.current
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundIconButton(AppIcon.PREV, stringResource(R.string.crossword_prev), { moveToWord(-1); guide?.completed() }, Modifier.tutorialSpot("prev"), size = 52.dp, enabled = guide.lets("prev"))
                Surface(Modifier.weight(1f).tutorialSpot("clue"), shape = RoundedCornerShape(16.dp), color = p.highlight.copy(alpha = 0.45f)) {
                    val dir = if (word?.across == true) stringResource(R.string.crossword_across) else stringResource(R.string.crossword_down)
                    // Once a word is right (on the levels that show right and wrong), it is shown as
                    // written, with its accents and hyphens: the grid itself has letters only.
                    val found = word != null && (showErrors || solved) && word.cells(s.size).all { s.entries[it] == solution[it] }
                    Text(
                        if (word == null) "" else "${word.number} $dir · ${word.clue} (${word.letters.size})" + if (found) " · ${word.shown}" else "",
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleMedium, color = p.text, textAlign = TextAlign.Center,
                    )
                }
                RoundIconButton(AppIcon.NEXT, stringResource(R.string.crossword_next), { moveToWord(1); guide?.completed() }, Modifier.tutorialSpot("next"), size = 52.dp, filled = true, enabled = guide.lets("next"))
            }
            val keyHeight = (54 * scale).dp
            if (useBank && word != null) {
                val distractors = when {
                    host.difficulty == Difficulty.EASY -> 2
                    host.difficulty == Difficulty.MEDIUM -> 5
                    else -> 8
                }
                val bank = remember(word, s.alphabet) {
                    val rnd = Random(word.number * 31 + if (word.across) 1 else 2)
                    (word.letters.distinct() + s.alphabet.filter { it !in word.letters }.shuffled(rnd).take(distractors)).shuffled(rnd)
                }
                val perRow = if (bank.size <= 6) bank.size else (bank.size + 1) / 2
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    bank.chunked(perRow.coerceAtLeast(1)).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { l -> KeyButton(l, { typeKey(l) }, Modifier.weight(1f).height(keyHeight).tutorialSpot("key:$l")) }
                            if (row.size < perRow) repeat(perRow - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            } else {
                val keyRows = WordKit.keyboard(s.language)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    keyRows.forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { k -> KeyButton(k, { typeKey(k) }, Modifier.weight(1f).height(keyHeight).tutorialSpot("key:$k")) }
                        }
                    }
                }
            }
            ActionBar {
                BigButton("", { erase(); guide?.completed() }, Modifier.tutorialSpot("erase"), icon = AppIcon.ERASE, style = ButtonStyle.SECONDARY, enabled = guide.lets("erase"), compact = true)
                BigButton(
                    stringResource(R.string.hint), { hint(); guide?.completed() }, Modifier.tutorialSpot("hint"), icon = AppIcon.HINT, style = ButtonStyle.SECONDARY,
                    enabled = guide.lets("hint"), compact = true,
                )
            }
        },
    ) {
        val p = LocalPalette.current
        val measurer = rememberTextMeasurer()
        val wordCells = word?.cells(s.size)?.toSet() ?: emptySet()
        val correctWords = if (showErrors) s.words.filter { w -> w.cells(s.size).all { s.entries[it] == solution[it] } }.flatMap { it.cells(s.size) }.toSet() else emptySet()
        val starts = remember(s.words) { s.words.associate { it.cell(0, s.size) to it.number } }
        BoxWithConstraints(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
            val cellDp = minOf(maxWidth / cols, maxHeight / rows)
            Canvas(
                Modifier
                    .size(cellDp * cols, cellDp * rows)
                    .onGloballyPositioned { grid = it }
                    .pointerInput(s) {
                        detectTapGestures { pos ->
                            val cell = size.width / cols.toFloat()
                            val k = (pos.x / cell).toInt().coerceIn(0, cols - 1)
                            val c = minC + if (rtl) cols - 1 - k else k
                            val r = minR + (pos.y / cell).toInt().coerceIn(0, rows - 1)
                            val i = r * s.size + c
                            if (i !in solution) return@detectTapGestures
                            if (guide != null && !guide.allows("cell:$i")) return@detectTapGestures
                            if (i == s.selected) select(i, !s.across) else select(i, s.across)
                            guide?.completed()
                        }
                    },
            ) {
                val cell = size.width / cols
                for ((i, letter) in solution) {
                    val tl = Offset(shownCol(i % s.size) * cell, (i / s.size - minR) * cell)
                    val bg = when {
                        i == s.selected -> p.highlight
                        i in wordCells -> p.highlight.copy(alpha = 0.4f)
                        i in correctWords -> p.success.copy(alpha = 0.18f)
                        else -> p.boardLight
                    }
                    drawRect(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.15f), tl + Offset(cell * 0.05f, cell * 0.07f), Size(cell, cell))
                    drawRect(bg, tl, Size(cell, cell))
                    drawRect(p.boardLine, tl, Size(cell, cell), style = Stroke(if (p.strongOutlines) 3f else 1.5f))
                    starts[i]?.let { n -> text(measurer, n.toString(), tl + Offset(cell * (if (rtl) 0.8f else 0.2f), cell * 0.18f), p.textMuted, pxToSp(cell * 0.22f), bold = false) }
                    val typed = s.entries[i]
                    if (typed.isNotEmpty()) {
                        val wrong = showErrors && typed != letter
                        // Given letters are shown in the accent color, so they read as part of the puzzle.
                        val color = when { i in s.given -> p.primary; wrong -> p.danger; else -> p.text }
                        text(measurer, typed, tl + Offset(cell / 2, cell * 0.56f), color, pxToSp(cell * (if (syllabic) 0.56f else 0.6f)))
                    }
                }
            }
        }
    }
}
