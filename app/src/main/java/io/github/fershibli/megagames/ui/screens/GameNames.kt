package io.github.fershibli.megagames.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.ui.theme.LocalPalette

/**
 * A game's name on a soft strip at the bottom of its picture, on one line: a name that does not
 * fit ends in "…". TalkBack already reads the name from the picture, so the strip is not read again.
 */
@Composable
internal fun GameNameStrip(name: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Text(
        name,
        modifier
            .fillMaxWidth()
            .background(p.surface.copy(alpha = if (p.strongOutlines) 1f else 0.88f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("game-name")
            .semantics { hideFromAccessibility() },
        style = MaterialTheme.typography.titleMedium,
        color = p.text,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}
