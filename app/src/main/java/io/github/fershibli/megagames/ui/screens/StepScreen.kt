package io.github.fershibli.megagames.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.fershibli.megagames.ui.components.ActionBar
import io.github.fershibli.megagames.ui.theme.LocalPalette

/**
 * The layout of a step: [header], a [picture] in the space left over, and a panel at the bottom
 * with one question ([content]) and its [actions].
 *
 * The panel takes the height it needs and the picture the rest ([picture] is told the side of the
 * biggest square that fits); on a small screen with big text the picture gives way first, then
 * the question scrolls ([scrollable]).
 */
@Composable
internal fun StepLayout(
    header: @Composable () -> Unit,
    picture: @Composable (side: Dp) -> Unit,
    actions: @Composable () -> Unit,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize()) {
        header()
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            val side = min(maxWidth, maxHeight)
            if (side >= 72.dp) picture(side)
        }
        Column(
            Modifier.fillMaxWidth().background(p.surface).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.weight(1f, fill = false).fillMaxWidth().then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
            ActionBar { actions() }
        }
    }
}
