package io.github.fershibli.megagames.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.LocalSettings
import io.github.fershibli.megagames.ui.theme.currentHaptics

/** Minimum comfortable touch target for the app (bigger than the 48dp guideline). */
val TouchTarget = 56.dp

enum class ButtonStyle { PRIMARY, SECONDARY, DANGER }

/** Large rounded button with a subtle vertical gradient so it reads as "pressable". */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: AppIcon? = null,
    style: ButtonStyle = ButtonStyle.PRIMARY,
    enabled: Boolean = true,
    compact: Boolean = false,
    bigText: Boolean = false,
) {
    ButtonShell(onClick, modifier, style, enabled, compact) { fg, alpha ->
        val style = if (bigText) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.labelLarge
        val marquee = LocalLongText.current == LongText.MARQUEE
        BoxWithConstraints(contentAlignment = Alignment.Center) {
        // With big letters in a narrow button, the picture gives its room to the words when even the
        // smallest letters would not fit beside it: the word is what tells the button apart.
        val measurer = rememberTextMeasurer()
        val iconRoom = with(LocalDensity.current) { 36.dp.toPx() }
        val showIcon = icon != null && (text.isEmpty() || marquee || !constraints.hasBoundedWidth || remember(text, constraints.maxWidth, measurer) {
            val longest = text.split(' ').filter { it.isNotEmpty() }.maxOfOrNull { measurer.measure(it, style.copy(fontSize = 11.sp)).size.width } ?: 0
            longest <= constraints.maxWidth - iconRoom
        })
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null && showIcon) {
                IconView(icon, fg.copy(alpha = alpha), size = 26.dp)
                if (text.isNotEmpty()) Spacer(Modifier.width(10.dp))
            }
            if (text.isNotEmpty()) {
                val lines = if (' ' in text.trim()) 2 else 1
                if (marquee) {
                    // In dialogs the letters keep the chosen size and a label that does not fit scrolls.
                    MarqueeText(
                        text,
                        Modifier.weight(1f, fill = false),
                        style = style,
                        color = fg.copy(alpha = alpha),
                        textAlign = TextAlign.Center,
                        maxLines = lines,
                    )
                } else {
                    // Text shrinks to fit narrow buttons instead of breaking a word in the middle.
                    BasicText(
                        text,
                        style = style.copy(color = fg.copy(alpha = alpha), textAlign = TextAlign.Center),
                        maxLines = lines,
                        autoSize = WholeWordsAutoSize(minFontSize = 11.sp, maxFontSize = style.fontSize),
                    )
                }
            }
        }
        }
    }
}

/**
 * Shrinks a label step by step, like [TextAutoSize.StepBased], until it fits without cutting and
 * also without breaking a word: a two-word label may wrap between the words, never inside one.
 * Fitting alone let "Отменить ход" wrap as "Отмени / ть ход" in a narrow button.
 */
private class WholeWordsAutoSize(private val minFontSize: TextUnit, private val maxFontSize: TextUnit) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        var size = maxFontSize.value
        while (size > minFontSize.value) {
            val layout = performLayout(constraints, text, size.sp)
            if (!layout.hasVisualOverflow && keepsWords(layout, text.text)) return size.sp
            size -= 1f
        }
        return minFontSize
    }

    private fun keepsWords(layout: TextLayoutResult, text: String): Boolean {
        for (line in 0 until layout.lineCount - 1) {
            val end = layout.getLineEnd(line)
            if (end in 1 until text.length && !text[end - 1].isWhitespace() && !text[end].isWhitespace()) return false
        }
        return true
    }

    override fun equals(other: Any?) = other is WholeWordsAutoSize && other.minFontSize == minFontSize && other.maxFontSize == maxFontSize

    override fun hashCode() = 31 * minFontSize.hashCode() + maxFontSize.hashCode()
}

/**
 * The same button around any [content], for a label that is not plain text (a price with a coin
 * picture, say). [content] gets the label style and color; it should also describe itself to
 * screen readers, since the picture is decoration.
 */
@Composable
fun BigButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.PRIMARY,
    enabled: Boolean = true,
    compact: Boolean = false,
    content: @Composable (TextStyle, Color) -> Unit,
) {
    ButtonShell(onClick, modifier, style, enabled, compact) { fg, alpha ->
        content(MaterialTheme.typography.labelLarge, fg.copy(alpha = alpha))
    }
}

/** The look and touch of every large button; [content] draws the label. */
@Composable
private fun ButtonShell(
    onClick: () -> Unit,
    modifier: Modifier,
    style: ButtonStyle,
    enabled: Boolean,
    compact: Boolean,
    content: @Composable (fg: Color, alpha: Float) -> Unit,
) {
    val haptics = currentHaptics
    val p = LocalPalette.current
    val (bg, fg) = when (style) {
        ButtonStyle.PRIMARY -> p.primary to p.onPrimary
        ButtonStyle.SECONDARY -> p.surfaceAlt to p.text
        ButtonStyle.DANGER -> p.danger to Color.White
    }
    val shape = RoundedCornerShape(18.dp)
    val alpha = if (enabled) 1f else 0.4f
    val border = if (p.strongOutlines || style == ButtonStyle.SECONDARY) BorderStroke(if (p.strongOutlines) 2.dp else 1.dp, p.outline) else null
    Box(
        modifier
            .defaultMinSize(minHeight = if (compact) 52.dp else TouchTarget, minWidth = TouchTarget)
            .shadow(if (enabled) 3.dp else 0.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(bg, Color.White, 0.12f).copy(alpha = alpha), bg.copy(alpha = alpha))))
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button) { haptics.button(); onClick() }
            .padding(horizontal = if (compact) 10.dp else 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        content(fg, alpha)
    }
}

/** Keyboard key: big letter, no inner padding so even "W" fits on narrow phones. */
@Composable
fun KeyButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = currentHaptics
    val p = LocalPalette.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .shadow(2.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(p.primary, Color.White, 0.12f), p.primary)))
            .then(if (p.strongOutlines) Modifier.border(2.dp, p.outline, shape) else Modifier)
            .clickable(role = Role.Button) { haptics.button(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = p.onPrimary, style = MaterialTheme.typography.titleLarge, maxLines = 1, softWrap = false)
    }
}

/** Round icon-only button (gear, undo...). Always has an accessible description. */
@Composable
fun RoundIconButton(
    icon: AppIcon,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = TouchTarget,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    val haptics = currentHaptics
    val p = LocalPalette.current
    val bg = if (filled) p.primary else p.surface
    val fg = if (filled) p.onPrimary else p.text
    Box(
        modifier
            .size(size)
            .shadow(if (filled) 4.dp else 1.dp, CircleShape)
            .clip(CircleShape)
            .background(bg)
            .border(if (p.strongOutlines) 2.dp else 1.dp, p.outline.copy(alpha = if (p.strongOutlines) 1f else 0.5f), CircleShape)
            .clickable(enabled = enabled, role = Role.Button) { haptics.button(); onClick() }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        IconView(icon, fg.copy(alpha = if (enabled) 1f else 0.35f), size = size * 0.5f)
    }
}

/**
 * Equal-width action bar. Main action first; mirrored automatically for handedness. The order
 * follows the hand, not the reading direction, so it is the same in right-to-left languages.
 */
@Composable
fun ActionBar(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val left = LocalSettings.current.leftHanded
    androidx.compose.ui.layout.Layout(content = content, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val gap = 10.dp.roundToPx()
        val n = measurables.size.coerceAtLeast(1)
        val each = ((constraints.maxWidth - gap * (n - 1)) / n).coerceAtLeast(0)
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = each, maxWidth = each, minHeight = 0)) }
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(constraints.maxWidth, height) {
            placeables.forEachIndexed { i, pl ->
                val slot = if (left) i else n - 1 - i
                pl.place(slot * (each + gap), (height - pl.height) / 2)
            }
        }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CircularProgressIndicator(Modifier.size(56.dp), color = LocalPalette.current.primary, strokeWidth = 6.dp)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.loading), style = MaterialTheme.typography.titleMedium, color = LocalPalette.current.text)
    }
}

/** Dialog with big, stacked buttons (easier to hit than Material's small text buttons). */
@Composable
fun BigDialog(
    title: String,
    message: String?,
    onDismiss: () -> Unit,
    buttons: List<Pair<String, () -> Unit>>,
    dismissible: Boolean = true,
    primaryIndex: Int = 0,
    /** A button that does something that cannot be undone, drawn in the danger color. */
    dangerIndex: Int = -1,
) {
    val p = LocalPalette.current
    AppAlertDialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        containerColor = p.surface,
        title = { DialogTitle(title) },
        text = if (message == null) null else ({ DialogMessage(message) }),
        confirmButton = {
            // Long lists (such as the languages) scroll instead of running off small screens.
            val windowHeight = LocalWindowInfo.current.containerSize.height
            val maxHeight = if (windowHeight > 0) with(LocalDensity.current) { (windowHeight * 0.6f).toDp() } else Dp.Unspecified
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxHeight).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                buttons.forEachIndexed { i, (label, action) ->
                    val style = when (i) {
                        dangerIndex -> ButtonStyle.DANGER
                        primaryIndex -> ButtonStyle.PRIMARY
                        else -> ButtonStyle.SECONDARY
                    }
                    BigButton(label, action, Modifier.fillMaxWidth(), icon = if (i == dangerIndex) AppIcon.TRASH else null, style = style)
                }
            }
        },
    )
}

/** The body of a dialog: it keeps the chosen text size and scrolls when it is long. */
@Composable
private fun DialogMessage(message: String) {
    Text(
        message,
        Modifier.verticalScroll(rememberScrollState()),
        style = MaterialTheme.typography.bodyLarge,
        color = LocalPalette.current.text,
    )
}

/** A dialog button whose label is [content] (a price with a coin picture) instead of plain text. */
class DialogButton(val onClick: () -> Unit, val content: @Composable (TextStyle, Color) -> Unit)

/** [BigDialog] with some buttons drawn by [DialogButton.content]; [labels] is placed after them (Cancel). */
@Composable
fun BigDialog(
    title: String,
    message: String?,
    onDismiss: () -> Unit,
    buttons: List<DialogButton>,
    labels: List<Pair<String, () -> Unit>>,
    dismissible: Boolean = true,
) {
    val p = LocalPalette.current
    AppAlertDialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        containerColor = p.surface,
        title = { DialogTitle(title) },
        text = if (message == null) null else ({ DialogMessage(message) }),
        confirmButton = {
            val windowHeight = LocalWindowInfo.current.containerSize.height
            val maxHeight = if (windowHeight > 0) with(LocalDensity.current) { (windowHeight * 0.6f).toDp() } else Dp.Unspecified
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxHeight).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                buttons.forEach { BigButton(it.onClick, Modifier.fillMaxWidth(), style = ButtonStyle.SECONDARY, content = it.content) }
                labels.forEach { (label, action) -> BigButton(label, action, Modifier.fillMaxWidth(), style = ButtonStyle.SECONDARY) }
            }
        },
    )
}

/** A small rounded "chip" for status text such as "Your turn" or a score. */
@Composable
fun StatusPill(text: String, modifier: Modifier = Modifier, emphasized: Boolean = false) {
    val p = LocalPalette.current
    StatusPill(modifier, emphasized) {
        Text(
            text, Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            color = if (emphasized) p.onPrimary else p.text, style = MaterialTheme.typography.titleMedium,
            // Three lines so longer languages keep the whole instruction; an ellipsis is the last resort.
            textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The same pill around any [content] (icons next to numbers, say); the content brings its own padding.
 * A tall panel can pass a gentler [shape], since a full pill's round ends eat into its lines.
 */
@Composable
fun StatusPill(
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    shape: Shape = RoundedCornerShape(50),
    content: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (emphasized) p.primary else p.surfaceAlt,
        border = if (p.strongOutlines) BorderStroke(2.dp, p.outline) else null,
        content = content,
    )
}
