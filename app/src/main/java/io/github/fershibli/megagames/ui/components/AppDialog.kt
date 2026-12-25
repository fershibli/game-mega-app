package io.github.fershibli.megagames.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.fershibli.megagames.ui.theme.LocalPalette

/*
 * A dialog opens in a window of its own, and that window brings back the phone's text size: the
 * "Text size" chosen in the app would be lost. These wrappers carry the app's size into the
 * dialog and make long texts scroll as a marquee there instead of shrinking. Use them in place
 * of AlertDialog and Dialog.
 */

/** Material's AlertDialog with the app's text size; [title] and [text] can use [DialogTitle]. */
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = LocalPalette.current.surface,
    properties: DialogProperties = DialogProperties(),
) {
    val density = LocalDensity.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { InAppText(density, confirmButton) },
        modifier = modifier,
        dismissButton = if (dismissButton == null) null else ({ InAppText(density, dismissButton) }),
        title = if (title == null) null else ({ InAppText(density, title) }),
        text = if (text == null) null else ({ InAppText(density, text) }),
        containerColor = containerColor,
        properties = properties,
    )
}

/** Compose's plain Dialog with the app's text size. */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    Dialog(onDismissRequest = onDismissRequest, properties = properties) { InAppText(density, content) }
}

/**
 * A card that floats in the middle of the screen, in front of the game: the dialog takes the
 * whole window and places the card at its centre itself, so it is centred whatever the window
 * does (and in the screenshots too). A tap outside the card closes it, like the back button.
 * [content] fills the card (and brings its own scrolling); [modifier] goes on the card. The
 * border is drawn when [border] is given, or always with strong outlines.
 */
@Composable
fun CenteredCard(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    margin: Dp = 24.dp,
    maxWidth: Dp = 420.dp,
    corner: Dp = 28.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    AppDialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            // Plain tap detection (not clickable), so the card's buttons keep their own meaning for screen readers.
            Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } },
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                Modifier.padding(margin).widthIn(max = maxWidth).fillMaxWidth()
                    // Taps on the card itself do not close it.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .then(modifier),
                shape = RoundedCornerShape(corner), color = p.surface, shadowElevation = 8.dp,
                border = border ?: if (p.strongOutlines) BorderStroke(3.dp, p.outline) else null,
                content = content,
            )
        }
    }
}

/** A dialog title: up to three lines, then a marquee, never smaller letters. */
@Composable
fun DialogTitle(text: String, modifier: Modifier = Modifier) {
    MarqueeText(
        text,
        modifier,
        style = MaterialTheme.typography.headlineSmall,
        color = LocalPalette.current.text,
        maxLines = 3,
    )
}

@Composable
private fun InAppText(density: Density, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDensity provides density, LocalLongText provides LongText.MARQUEE, content = content)
}
