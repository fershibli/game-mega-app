package io.github.fershibli.megagames.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.spec

/**
 * The sign that a page goes on below: the content fades into [color] (the colour behind it) and
 * a down arrow sits over it. It is gone once the end is in view, and it takes no taps, so what is
 * under it can still be chosen. Used by the game's start page and the Journey's character sheet.
 */
@Composable
fun MoreBelow(visible: Boolean, modifier: Modifier = Modifier, color: Color = LocalPalette.current.background, tag: String = "start-more") {
    val p = LocalPalette.current
    val shown by animateFloatAsState(if (visible) 1f else 0f, currentMotion.spec(250), label = "more-below")
    if (shown == 0f) return
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .alpha(shown)
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0f), color.copy(alpha = 0.85f), color)))
            // Nothing to read aloud: a screen reader already says that the page scrolls.
            .clearAndSetSemantics { testTag = tag },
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
