package io.github.fershibli.megagames.games.solitaire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.core.DealMaker
import io.github.fershibli.megagames.core.GameHost
import io.github.fershibli.megagames.core.GameOutcome
import io.github.fershibli.megagames.games.cards.Card
import io.github.fershibli.megagames.ui.art.CARD_INDEX_STRIP
import io.github.fershibli.megagames.ui.art.drawCard
import io.github.fershibli.megagames.ui.art.drawCardBack
import io.github.fershibli.megagames.ui.art.drawCardSlot
import io.github.fershibli.megagames.ui.art.pxToSp
import io.github.fershibli.megagames.ui.art.text
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.components.AppIcon
import io.github.fershibli.megagames.ui.components.BigButton
import io.github.fershibli.megagames.ui.components.ButtonStyle
import io.github.fershibli.megagames.ui.components.GameLayout
import io.github.fershibli.megagames.ui.components.LoadGame
import io.github.fershibli.megagames.ui.components.StatusPill
import io.github.fershibli.megagames.ui.theme.LocalGameLanguage
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.ui.theme.LocalUpdateSettings
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.wait
import kotlin.random.Random
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import io.github.fershibli.megagames.ui.components.LocalTutorial
import io.github.fershibli.megagames.ui.components.toWindow
import io.github.fershibli.megagames.ui.components.tutorialSpot

@Composable
fun SolitaireGame(host: GameHost) {
    LoadGame(host, SolitaireState.serializer(), {
        // A deal picked for how winnable it is (see SolitaireDeals), not pure luck.
        DealMaker.make(SolitaireDeals(SolitaireStyles.drawCountOf(host.variant?.key)), host.difficulty, Random.Default).deal
    }) { state ->
        SolitaireScreen(state, host)
    }
}

/** What the player touched on the table. */
private sealed interface Hit {
    data object Stock : Hit
    data class Card(val pile: Pile, val index: Int) : Hit
}

/** Geometry of the table, shared by drawing and touch handling so they always agree. */
private class TableLayout(val width: Float, val height: Float, val leftHanded: Boolean, s: SolitaireState) {
    val gap = width * 0.015f
    val cardW = (width - gap * 8) / 7
    val cardH = cardW * 1.42f
    val top = gap * 2
    fun colX(i: Int) = gap + i * (cardW + gap)
    val stockCol = if (leftHanded) 0 else 6
    val wasteCol = if (leftHanded) 1 else 5
    fun foundationCol(i: Int) = if (leftHanded) 3 + i else i
    val tableauTop = top + cardH + gap * 4

    /** Rect of every visible card, in drawing order (last = topmost). */
    val cards = ArrayList<Pair<Rect, Hit>>()
    val wasteShown: List<Card> = s.waste.takeLast(if (s.drawCount == 1) 1 else 3)

    init {
        val shown = wasteShown.size
        wasteShown.forEachIndexed { i, _ ->
            // Far enough apart for each card's rank and suit to show (see CARD_INDEX_STRIP).
            val fan = (shown - 1 - i) * cardW * CARD_INDEX_STRIP * (if (leftHanded) 1 else -1)
            cards += Rect(Offset(colX(wasteCol) + fan, top), Size(cardW, cardH)) to Hit.Card(Pile.Waste, s.waste.size - shown + i)
        }
        for (f in 0 until 4) {
            val n = s.foundations[f].size
            if (n > 0) cards += Rect(Offset(colX(foundationCol(f)), top), Size(cardW, cardH)) to Hit.Card(Pile.Foundation(f), n - 1)
        }
        val available = height - tableauTop - gap
        for (c in 0 until 7) {
            val col = s.tableau[c]
            var down = cardH * 0.13f
            var up = cardH * 0.3f
            val needed = col.dropLast(1).sumOf { (if (it.faceUp) up else down).toDouble() }.toFloat() + cardH
            if (needed > available && col.size > 1) {
                val k = (available - cardH) / (needed - cardH)
                down *= k
                up *= k
            }
            var y = tableauTop
            col.forEachIndexed { i, tc ->
                cards += Rect(Offset(colX(c), y), Size(cardW, cardH)) to Hit.Card(Pile.Column(c), i)
                y += if (tc.faceUp) up else down
            }
        }
    }

    val stockRect = Rect(Offset(colX(stockCol), top), Size(cardW, cardH))
    fun columnSlot(c: Int) = Rect(Offset(colX(c), tableauTop), Size(cardW, cardH))
    fun foundationSlot(f: Int) = Rect(Offset(colX(foundationCol(f)), top), Size(cardW, cardH))

    fun hit(p: Offset): Hit? {
        if (stockRect.contains(p)) return Hit.Stock
        cards.lastOrNull { it.first.contains(p) }?.let { return it.second }
        for (c in 0 until 7) if (columnSlot(c).contains(p)) return null
        return null
    }
}

/** The name of a touched place for a lesson (see `TutorialGuide`): "stock", "waste", "foundation:1", "column:3:2". */
private fun placeOf(hit: Hit): String = when (hit) {
    Hit.Stock -> "stock"
    is Hit.Card -> when (val pile = hit.pile) {
        Pile.Waste -> "waste"
        is Pile.Foundation -> "foundation:${pile.index}"
        is Pile.Column -> "column:${pile.index}:${hit.index}"
    }
}

private fun hitOf(place: String, s: SolitaireState): Hit? {
    val parts = place.split(":")
    return when (parts[0]) {
        "stock" -> Hit.Stock
        "waste" -> Hit.Card(Pile.Waste, s.waste.lastIndex)
        "foundation" -> Hit.Card(Pile.Foundation(parts[1].toInt()), s.foundations[parts[1].toInt()].lastIndex)
        "column" -> Hit.Card(Pile.Column(parts[1].toInt()), parts[2].toInt())
        else -> null
    }
}

/** Where a place of a lesson is on the table: a card with the ones lying on it, a pile, or all four foundations. */
private fun TableLayout.placeRect(place: String, s: SolitaireState): Rect? {
    if (place == "foundations") return Rect(foundationSlot(0).topLeft, foundationSlot(0).bottomRight).let { a -> (1..3).fold(a) { acc, f -> Rect(minOf(acc.left, foundationSlot(f).left), acc.top, maxOf(acc.right, foundationSlot(f).right), acc.bottom) } }
    return when (val hit = hitOf(place, s)) {
        null -> null
        Hit.Stock -> stockRect
        is Hit.Card -> {
            val pile = hit.pile
            val rects = cards.filter { (_, h) -> h is Hit.Card && h.pile == pile && (pile !is Pile.Column || h.index >= hit.index) }.map { it.first }
            if (rects.isEmpty()) (pile as? Pile.Foundation)?.let { foundationSlot(it.index) }
            else Rect(rects.minOf { it.left }, rects.minOf { it.top }, rects.maxOf { it.right }, rects.maxOf { it.bottom })
        }
    }
}

@Composable
private fun SolitaireScreen(state: MutableState<SolitaireState>, host: GameHost) {
    val s = state.value
    val history = remember { mutableStateListOf<SolitaireState>() }
    var flash by remember { mutableStateOf<Card?>(null) }
    var refused by remember { mutableStateOf<Card?>(null) }
    var hintMove by remember { mutableStateOf<Move?>(null) }
    var noHint by remember { mutableStateOf(false) }
    var autoFinishing by remember { mutableStateOf(false) }
    val settings = LocalSettings.current
    val leftHanded = settings.leftHanded
    // The table can be turned a quarter turn, to be played with the phone lying down: the seven
    // columns then run along the long side of the screen and the cards are much bigger.
    val sideways = settings.solitaireSideways
    val updateSettings = LocalUpdateSettings.current
    val french = LocalGameLanguage.current == AppLanguage.FRENCH
    // In a lesson, the guide says which place may be touched and is told where the places are.
    val guide = LocalTutorial.current
    var board by remember { mutableStateOf<LayoutCoordinates?>(null) }

    fun commit(next: SolitaireState, moved: Card?) {
        history += s
        if (history.size > 300) history.removeAt(0)
        state.value = next
        flash = moved
        hintMove = null
        noHint = false
        if (next.won) host.finish(GameOutcome(true, null))
    }

    val pace = currentPace
    // A game saved right at the winning move still ends properly when it is restored.
    LaunchedEffect(Unit) { if (state.value.won) host.finish(GameOutcome(true, null)) }
    LaunchedEffect(flash) { if (flash != null) { pace.wait(700); flash = null } }
    LaunchedEffect(refused) { if (refused != null) { pace.wait(500); refused = null } }
    LaunchedEffect(autoFinishing) {
        while (autoFinishing) {
            val cur = state.value
            val next = Solitaire.autoStep(cur) ?: break
            history += cur
            state.value = next
            if (next.won) { host.finish(GameOutcome(true, null)); break }
            pace.wait(140)
        }
        autoFinishing = false
    }

    fun onTap(hit: Hit?) {
        when (hit) {
            Hit.Stock -> Solitaire.tapStock(s)?.let { commit(it, null) }
            is Hit.Card -> {
                val cards = Solitaire.pickUp(s, hit.pile, hit.index) ?: return
                val move = Solitaire.bestMove(s, hit.pile, hit.index)
                val next = move?.let { Solitaire.apply(s, it) }
                if (next != null) commit(next, cards.first()) else refused = cards.first()
            }
            null -> Unit
        }
    }

    fun undo() {
        history.removeLastOrNull()?.let { state.value = it }
    }
    fun showHint() {
        hintMove = Solitaire.hint(s)
        noHint = hintMove == null
    }
    if (guide != null) {
        SideEffect {
            guide.perform = { place ->
                when (place) {
                    "undo" -> undo()
                    "hint" -> showHint()
                    else -> onTap(hitOf(place, s))
                }
            }
            guide.resolver = { place ->
                board?.takeIf { it.isAttached }?.let { c ->
                    val w = c.size.width.toFloat()
                    val h = c.size.height.toFloat()
                    val table = if (sideways) TableLayout(h, w, leftHanded, s) else TableLayout(w, h, leftHanded, s)
                    // Sideways, a table point (x, y) is on the screen at (y, height - x).
                    table.placeRect(place, s)?.let { r -> c.toWindow(if (sideways) Rect(r.top, h - r.right, r.bottom, h - r.left) else r) }
                }
            }
        }
    }

    GameLayout(
        status = {
            val parts = mutableListOf(stringResource(R.string.solitaire_moves, s.moves))
            if (s.passesLeft >= 0) parts += stringResource(R.string.solitaire_passes, s.passesLeft)
            StatusPill(if (noHint) stringResource(R.string.solitaire_no_hint) else parts.joinToString("  ·  "))
        },
        controls = {
            // Three equal buttons left too little room for "Undo" and "Hint" in most languages (they were cut),
            // so turning the table, a choice made once, is a small picture button on the far side from the thumb.
            val rotateLabel = stringResource(R.string.backgammon_rotate)
            val rotate = @Composable {
                BigButton(
                    "", { updateSettings(settings.copy(solitaireSideways = !sideways)) },
                    Modifier.testTag("solitaire-rotate").semantics { contentDescription = rotateLabel },
                    icon = AppIcon.ROTATE, style = ButtonStyle.SECONDARY, compact = true, enabled = guide == null,
                )
            }
            val direction = LocalLayoutDirection.current
            // The order follows the hand, as in the ActionBar, also in right-to-left languages.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!leftHanded) rotate()
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        ActionBar(Modifier.weight(1f)) {
                            BigButton(
                                stringResource(R.string.undo), { undo(); guide?.completed() }, Modifier.tutorialSpot("undo"), icon = AppIcon.UNDO, style = ButtonStyle.SECONDARY,
                                enabled = history.isNotEmpty() && !autoFinishing && (guide == null || guide.expected == "undo"), compact = true,
                            )
                            if (s.canAutoFinish) {
                                BigButton(stringResource(R.string.solitaire_finish), { autoFinishing = true }, icon = AppIcon.CHECK, enabled = !autoFinishing, compact = true)
                            } else {
                                BigButton(
                                    stringResource(R.string.hint), { showHint(); guide?.completed() }, Modifier.tutorialSpot("hint"), icon = AppIcon.HINT, style = ButtonStyle.SECONDARY,
                                    enabled = guide == null || guide.expected == "hint", compact = true,
                                )
                            }
                        }
                    }
                    if (leftHanded) rotate()
                }
            }
        },
    ) {
        val p = LocalPalette.current
        val measurer = rememberTextMeasurer()
        Canvas(
            Modifier
                .fillMaxSize()
                .testTag("solitaire-table")
                .onGloballyPositioned { board = it }
                .pointerInput(s, leftHanded, sideways) {
                    detectTapGestures { pos ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        // Sideways, the table's top is the screen's left edge (see the drawing below).
                        val table = if (sideways) TableLayout(h, w, leftHanded, s) else TableLayout(w, h, leftHanded, s)
                        val hit = table.hit(if (sideways) Offset(h - pos.y, pos.x) else pos)
                        if (guide != null && !guide.allows(hit?.let(::placeOf))) return@detectTapGestures
                        onTap(hit)
                        guide?.completed()
                    }
                },
        ) {
            drawRect(Brush.radialGradient(listOf(p.felt, p.feltDark), center, size.maxDimension * 0.75f))
            fun DrawScope.drawTable(l: TableLayout) {
                // Slots
                for (f in 0 until 4) {
                    val r = l.foundationSlot(f)
                    drawCardSlot(r.topLeft, r.size, p.cardFace)
                    text(measurer, "A", r.center, p.cardFace.copy(alpha = 0.45f), pxToSp(r.width * 0.45f))
                }
                for (c in 0 until 7) l.columnSlot(c).let { drawCardSlot(it.topLeft, it.size, p.cardFace) }
                // Stock
                val sr = l.stockRect
                if (s.stock.isNotEmpty()) {
                    val layers = minOf(3, (s.stock.size + 9) / 10)
                    for (k in layers - 1 downTo 0) drawCardBack(sr.topLeft + Offset(k * 2f, -k * 2f), sr.size, p)
                    text(measurer, s.stock.size.toString(), Offset(sr.center.x, sr.bottom + l.gap * 2.2f), p.cardFace, pxToSp(l.cardW * 0.22f))
                } else {
                    drawCardSlot(sr.topLeft, sr.size, p.cardFace, highlighted = s.canRecycle)
                    if (s.canRecycle) {
                        drawCircle(p.cardFace, sr.width * 0.28f, sr.center, style = Stroke(sr.width * 0.06f))
                    }
                }
                // Cards
                val hintCard = hintMove?.let { Solitaire.pickUp(s, it.from, it.cardIndex)?.first() }
                for ((rect, hit) in l.cards) {
                    hit as Hit.Card
                    val (card, faceUp) = when (val pile = hit.pile) {
                        Pile.Waste -> s.waste[hit.index] to true
                        is Pile.Foundation -> s.foundations[pile.index][hit.index] to true
                        is Pile.Column -> s.tableau[pile.index][hit.index].let { it.card to it.faceUp }
                    }
                    // Left-handed, the waste fans to the right and its cards show their right side.
                    val mirrored = leftHanded && hit.pile == Pile.Waste
                    drawCard(card, rect.topLeft, rect.size, p, measurer, faceUp = faceUp, selected = card == flash || card == hintCard, french = french, indexOnRight = mirrored)
                    if (card == refused) drawRoundRect(p.danger, rect.topLeft, rect.size, CornerRadius(rect.width * 0.1f), style = Stroke(rect.width * 0.07f))
                }
                hintMove?.let { m ->
                    val target = when (val t = m.to) {
                        is Pile.Foundation -> l.foundationSlot(t.index)
                        is Pile.Column -> l.cards.lastOrNull { (it.second as Hit.Card).pile == t }?.first ?: l.columnSlot(t.index)
                        Pile.Waste -> null
                    }
                    target?.let { drawRoundRect(p.hint, it.topLeft, it.size, CornerRadius(it.width * 0.1f), style = Stroke(it.width * 0.08f)) }
                }
            }
            val canvasHeight = size.height
            withTransform({
                // A table point (x, y) lands on the screen at (y, height - x): a quarter turn
                // counterclockwise, read by turning the phone a quarter turn clockwise.
                if (sideways) {
                    translate(0f, canvasHeight)
                    rotate(-90f, Offset.Zero)
                }
            }) { drawTable(if (sideways) TableLayout(size.height, size.width, leftHanded, s) else TableLayout(size.width, size.height, leftHanded, s)) }
        }
    }
}
