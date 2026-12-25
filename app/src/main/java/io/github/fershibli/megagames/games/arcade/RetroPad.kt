package io.github.fershibli.megagames.games.arcade

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fershibli.megagames.ui.theme.LocalPalette
import io.github.fershibli.megagames.ui.theme.Palette
import io.github.fershibli.megagames.ui.theme.currentMotion
import io.github.fershibli.megagames.ui.theme.currentPace
import io.github.fershibli.megagames.ui.theme.spec
import io.github.fershibli.megagames.ui.theme.wait
import io.github.fershibli.megagames.ui.components.tutorialSpot
import kotlinx.coroutines.launch

/*
 * Buttons that look like the moulded plastic of a 1990s game pad, without the pad itself: a cross
 * of four arms and round buttons, each with a raised top, a rim, a soft shine and a shadow, that
 * sink into the plastic while pressed. They report both pressing and letting go, so a game can
 * walk while an arm is held. A tap from a screen reader counts as a short press.
 */

/** How long a screen reader's tap holds a button (before the player's pace). */
private const val TAP_MS = 350L

/** One arm of a [RetroCross]: its spoken name and test tag, and the lesson place it is (or `null`). */
class RetroArm(val arrow: Arrow, val description: String, val tag: String, val spot: String? = null)

/** The grey plastic of the cross, a little lighter at night so it shows on a dark screen. */
private fun crossPlastic(p: Palette) = if (p.isDark) Color(0xFF6A6870) else Color(0xFF55535B)

/**
 * A cross of four arms, each [arm] wide, moulded in one piece. Only the [arms] given answer touches
 * (the others are drawn but do nothing). [held] says which arrows the game holds down (also when the
 * lesson presses them), and [onPress] reports each press and release.
 */
@Composable
fun RetroCross(
    arms: List<RetroArm>,
    held: (Arrow) -> Boolean,
    onPress: (Arrow, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowed: (RetroArm) -> Boolean = { true },
    arm: Dp = 56.dp,
) {
    val p = LocalPalette.current
    val motion = currentMotion
    val down = remember { mutableStateOf(emptySet<Arrow>()) }
    val sinks = Arrow.entries.map { a ->
        val pressed = a in down.value || held(a)
        animateFloatAsState(if (pressed) 1f else 0f, motion.spec(70), label = "cross-${a.name}").value
    }
    val depth = 5.dp
    Box(modifier.size(arm * 3, arm * 3 + depth)) {
        Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
            drawCross(crossPlastic(p), sinks, arm.toPx(), depth.toPx(), if (enabled) 1f else 0.45f, p)
        }
        for (a in arms) {
            val ok = enabled && allowed(a)
            val x = arm * (1 + a.arrow.dx)
            val y = arm * (1 + a.arrow.dy)
            PressArea(
                a.description, ok, a.arrow in down.value || held(a.arrow),
                onDown = { pressed ->
                    down.value = if (pressed) down.value + a.arrow else down.value - a.arrow
                    onPress(a.arrow, pressed)
                },
                allowsTouch = { allowed(a) },
                modifier = Modifier.offset(x, y).size(arm).then(if (a.spot != null) Modifier.tutorialSpot(a.spot) else Modifier).testTag(a.tag),
            )
        }
    }
}

/**
 * A round button of coloured plastic, [diameter] wide, with a short [caption] under it and an
 * [icon] moulded into its top. [onPress] reports each press and release. A longer caption may
 * take up to [captionLines] lines.
 */
@Composable
fun RetroButton(
    caption: String,
    icon: PadIcon,
    onPress: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String = caption,
    color: Color? = null,
    held: Boolean = false,
    enabled: Boolean = true,
    allowsTouch: () -> Boolean = { true },
    diameter: Dp = 84.dp,
    captionLines: Int = 1,
) {
    val p = LocalPalette.current
    val motion = currentMotion
    var down by remember { mutableStateOf(false) }
    val pressed = down || held
    val sink by animateFloatAsState(if (pressed) 1f else 0f, motion.spec(70), label = "retro-button")
    val plastic = color ?: p.primary
    val depth = 6.dp
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(modifier.size(diameter + 12.dp, diameter + depth + 12.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
                drawRoundButton(plastic, sink, depth.toPx(), if (enabled) 1f else 0.45f, p) { center, r ->
                    drawMouldedIcon(icon, center, r * 0.95f, plastic, p)
                }
            }
            PressArea(description, enabled, pressed, onDown = { down = it; onPress(it) }, allowsTouch = allowsTouch, modifier = Modifier.fillMaxSize())
        }
        Caption(caption, modifier = Modifier.widthIn(max = diameter + 24.dp), lines = captionLines)
    }
}

/**
 * A small rubber pill, like the ones in the middle of an old pad, with its [caption] under it. It
 * answers a tap ([onTap]).
 */
@Composable
fun RetroPill(caption: String, onTap: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val p = LocalPalette.current
    val motion = currentMotion
    var down by remember { mutableStateOf(false) }
    val sink by animateFloatAsState(if (down) 1f else 0f, motion.spec(70), label = "retro-pill")
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            modifier
                .size(76.dp, 52.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = caption
                    if (!enabled) disabled()
                    onClick { if (enabled) onTap(); enabled }
                }
                .pointerInput(enabled) {
                    awaitEachGesture {
                        awaitFirstDown()
                        if (!enabled) return@awaitEachGesture
                        down = true
                        val up = waitForUpOrCancellation()
                        down = false
                        if (up != null) onTap()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(64.dp, 34.dp)) { drawPill(crossPlastic(p), sink, 4.dp.toPx(), if (enabled) 1f else 0.45f, p) }
        }
        Caption(caption, modifier = Modifier.widthIn(max = 96.dp))
    }
}

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier, lines: Int = 1) {
    val p = LocalPalette.current
    Text(
        text, modifier.clearAndSetSemantics {}, color = p.text, style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center, maxLines = lines, overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The touch area of one button: pressing and letting go are reported through [onDown]; a screen
 * reader's tap presses it for a moment. [allowsTouch] is asked before a press counts (a lesson
 * may only let its own place answer).
 */
@Composable
private fun PressArea(description: String, enabled: Boolean, pressed: Boolean, onDown: (Boolean) -> Unit, allowsTouch: () -> Boolean, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val pace = currentPace
    Box(
        modifier
            .semantics {
                role = Role.Button
                contentDescription = description
                selected = pressed
                if (!enabled) disabled()
                onClick {
                    if (enabled && allowsTouch()) {
                        onDown(true)
                        scope.launch {
                            pace.wait(TAP_MS)
                            onDown(false)
                        }
                    }
                    true
                }
            }
            .pointerInput(enabled) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (!enabled) return@awaitEachGesture
                    if (!allowsTouch()) {
                        waitForUpOrCancellation()
                        return@awaitEachGesture
                    }
                    onDown(true)
                    waitForUpOrCancellation()
                    onDown(false)
                }
            },
    )
}

// ---------------------------------------------------------------------------------------------
// Drawing the plastic.
// ---------------------------------------------------------------------------------------------

/** A plus shape [3 * arm] wide with softly rounded ends, its top left at ([x], [y]). */
private fun crossPath(arm: Float, x: Float, y: Float, round: Float = arm * 0.22f): Path = Path().apply {
    val a = arm
    moveTo(x + a, y + round)
    quadraticTo(x + a, y, x + a + round, y)
    lineTo(x + 2 * a - round, y)
    quadraticTo(x + 2 * a, y, x + 2 * a, y + round)
    lineTo(x + 2 * a, y + a)
    lineTo(x + 3 * a - round, y + a)
    quadraticTo(x + 3 * a, y + a, x + 3 * a, y + a + round)
    lineTo(x + 3 * a, y + 2 * a - round)
    quadraticTo(x + 3 * a, y + 2 * a, x + 3 * a - round, y + 2 * a)
    lineTo(x + 2 * a, y + 2 * a)
    lineTo(x + 2 * a, y + 3 * a - round)
    quadraticTo(x + 2 * a, y + 3 * a, x + 2 * a - round, y + 3 * a)
    lineTo(x + a + round, y + 3 * a)
    quadraticTo(x + a, y + 3 * a, x + a, y + 3 * a - round)
    lineTo(x + a, y + 2 * a)
    lineTo(x + round, y + 2 * a)
    quadraticTo(x, y + 2 * a, x, y + 2 * a - round)
    lineTo(x, y + a + round)
    quadraticTo(x, y + a, x + round, y + a)
    lineTo(x + a, y + a)
    close()
}

/**
 * The cross seen from the front and a little above: a shadow, the side of the plastic, its top
 * with light from the upper left, a dimple in the middle and an arrow moulded into each arm. Each
 * arm sinks by its [sinks] entry (0 up, 1 pushed in), in [Arrow] order.
 */
private fun DrawScope.drawCross(plastic: Color, sinks: List<Float>, arm: Float, depth: Float, alpha: Float, p: Palette) {
    val round = arm * 0.22f
    val side = lerp(plastic, Color.Black, 0.45f)
    // The shadow on the screen, then the side of the plastic.
    drawPath(crossPath(arm, 0f, depth + depth * 0.6f), Color.Black.copy(alpha = 0.22f * alpha))
    drawPath(crossPath(arm, 0f, depth), side.copy(alpha = alpha))
    val face = Brush.linearGradient(
        listOf(lerp(plastic, Color.White, 0.22f), plastic, lerp(plastic, Color.Black, 0.12f)),
        Offset(0f, 0f), Offset(arm * 3, arm * 3),
    )
    drawPath(crossPath(arm, 0f, 0f), face, alpha = alpha)
    // A pressed arm goes down into the plastic: its top is drawn lower and a little darker.
    for (a in Arrow.entries) {
        val sink = sinks[a.ordinal]
        if (sink <= 0f) continue
        val left = arm * (1 + a.dx)
        val top = arm * (1 + a.dy)
        val drop = depth * 0.8f * sink
        val corner = CornerRadius(round)
        drawRoundRect(side, Offset(left + 1f, top), Size(arm - 2f, arm), corner, alpha = alpha)
        drawRoundRect(lerp(plastic, Color.Black, 0.18f * sink), Offset(left + 1f, top + drop), Size(arm - 2f, arm - drop.coerceAtMost(arm * 0.1f)), corner, alpha = alpha)
    }
    // The soft shine along the upper edges, and the outline in high contrast.
    drawPath(crossPath(arm, 0f, 0f), Color.White.copy(alpha = 0.18f * alpha), style = Stroke(arm * 0.04f))
    if (p.strongOutlines) drawPath(crossPath(arm, 0f, 0f), p.outline.copy(alpha = alpha), style = Stroke(3.dp.toPx()))
    // The dimple in the middle: darker towards its center, lit on its lower edge.
    val c = Offset(arm * 1.5f, arm * 1.5f)
    drawCircle(Brush.radialGradient(listOf(lerp(plastic, Color.Black, 0.3f), plastic), c, arm * 0.36f), arm * 0.34f, c, alpha = alpha)
    drawCircle(Color.White.copy(alpha = 0.12f * alpha), arm * 0.34f, c + Offset(0f, arm * 0.03f), style = Stroke(arm * 0.03f))
    // An arrow moulded into each arm, pointing out, lit from above.
    for (a in Arrow.entries) {
        val sink = sinks[a.ordinal]
        val center = Offset(arm * (1.5f + a.dx * 0.92f), arm * (1.5f + a.dy * 0.92f) + depth * 0.8f * sink)
        val degrees = when (a) {
            Arrow.RIGHT -> 0f
            Arrow.DOWN -> 90f
            Arrow.LEFT -> 180f
            Arrow.UP -> 270f
        }
        val s = arm * 0.36f
        rotate(degrees, center) {
            translate(center.x - s / 2, center.y - s / 2) {
                drawPath(triangle(s, 0f, s * 0.06f), Color.White.copy(alpha = 0.22f * alpha))
                drawPath(triangle(s, 0f, 0f), lerp(plastic, Color.Black, 0.5f).copy(alpha = alpha))
            }
        }
    }
}

private fun triangle(s: Float, dx: Float, dy: Float) = Path().apply {
    moveTo(dx + s * 0.18f, dy + s * 0.12f)
    lineTo(dx + s * 0.86f, dy + s * 0.5f)
    lineTo(dx + s * 0.18f, dy + s * 0.88f)
    close()
}

/**
 * A round button of [plastic] seen from the front and a little above: a dark socket, the side of
 * the button and its domed top with a bright shine. [sink] 0 is up, 1 pushed all the way in.
 * [top] draws on the domed top (its center and radius).
 */
private fun DrawScope.drawRoundButton(plastic: Color, sink: Float, depth: Float, alpha: Float, p: Palette, top: DrawScope.(Offset, Float) -> Unit) {
    val r = (size.width - 12.dp.toPx()) / 2
    val cx = size.width / 2
    val bottom = size.height - 6.dp.toPx() - r
    val face = bottom - depth * (1f - sink)
    // The shadow, the socket in the plastic and the button's side.
    drawCircle(Color.Black.copy(alpha = 0.22f * alpha), r + 4.dp.toPx(), Offset(cx, bottom + 3.dp.toPx()))
    drawCircle(lerp(crossPlastic(p), Color.Black, 0.35f), r + 4.dp.toPx(), Offset(cx, bottom), alpha = alpha)
    val side = lerp(plastic, Color.Black, 0.4f)
    drawCircle(side, r, Offset(cx, bottom), alpha = alpha)
    drawRect(side, Offset(cx - r, face), Size(2 * r, bottom - face), alpha = alpha)
    // The domed top, darker when pressed, and its hard shine.
    val body = if (sink > 0.5f) lerp(plastic, Color.Black, 0.12f) else plastic
    drawCircle(
        Brush.radialGradient(listOf(lerp(body, Color.White, 0.4f), body, lerp(body, Color.Black, 0.25f)), Offset(cx - r * 0.3f, face - r * 0.35f), r * 1.5f),
        r, Offset(cx, face), alpha = alpha,
    )
    drawCircle(Color.White.copy(alpha = 0.25f * alpha), r * 0.94f, Offset(cx, face), style = Stroke(r * 0.05f))
    drawOval(Color.White.copy(alpha = (0.55f - 0.25f * sink) * alpha), Offset(cx - r * 0.6f, face - r * 0.72f), Size(r * 0.55f, r * 0.26f))
    top(Offset(cx, face), r)
    if (p.strongOutlines) drawCircle(p.outline.copy(alpha = alpha), r, Offset(cx, face), style = Stroke(3.dp.toPx()))
}

/** An [icon] pressed into the plastic of a button: darker, with a thin light edge below it. */
private fun DrawScope.drawMouldedIcon(icon: PadIcon, center: Offset, r: Float, plastic: Color, p: Palette) {
    val ink = if (p.strongOutlines) p.onPrimary else lerp(plastic, Color.Black, 0.45f)
    if (icon == PadIcon.LOOK) {
        drawMouldedEye(center, r, ink)
        return
    }
    val s = r * 0.9f
    val degrees = when (icon) {
        PadIcon.RIGHT -> 0f
        PadIcon.DOWN -> 90f
        PadIcon.LEFT -> 180f
        else -> 270f
    }
    rotate(degrees, center) {
        translate(center.x - s / 2, center.y - s / 2) {
            drawPath(triangle(s, 0f, s * 0.05f), Color.White.copy(alpha = 0.3f))
            drawPath(triangle(s, 0f, 0f), ink)
        }
    }
}

/** An open eye pressed into the plastic: an almond outline with a round pupil, and a light edge below. */
private fun DrawScope.drawMouldedEye(center: Offset, r: Float, ink: Color) {
    val w = r * 0.62f
    val h = r * 0.34f
    fun almond(dy: Float) = Path().apply {
        moveTo(center.x - w, center.y + dy)
        quadraticTo(center.x, center.y - h * 1.6f + dy, center.x + w, center.y + dy)
        quadraticTo(center.x, center.y + h * 1.6f + dy, center.x - w, center.y + dy)
        close()
    }
    val stroke = Stroke(r * 0.1f)
    drawPath(almond(r * 0.05f), Color.White.copy(alpha = 0.3f), style = stroke)
    drawPath(almond(0f), ink, style = stroke)
    drawCircle(Color.White.copy(alpha = 0.3f), h * 0.62f, center + Offset(0f, r * 0.05f))
    drawCircle(ink, h * 0.62f, center)
}

/** A rubber pill, lying flat, that sinks when pressed. */
private fun DrawScope.drawPill(rubber: Color, sink: Float, depth: Float, alpha: Float, p: Palette) {
    val h = size.height - depth
    val corner = CornerRadius(h / 2)
    val face = depth * sink
    drawRoundRect(Color.Black.copy(alpha = 0.22f * alpha), Offset(0f, depth * 1.4f), Size(size.width, h), corner)
    drawRoundRect(lerp(rubber, Color.Black, 0.45f), Offset(0f, depth), Size(size.width, h), corner, alpha = alpha)
    drawRoundRect(
        Brush.verticalGradient(listOf(lerp(rubber, Color.White, 0.25f), rubber), face, face + h), Offset(0f, face), Size(size.width, h), corner, alpha = alpha,
    )
    drawRoundRect(Color.White.copy(alpha = 0.3f * alpha), Offset(h * 0.4f, face + h * 0.18f), Size(size.width - h * 0.8f, h * 0.18f), CornerRadius(h * 0.09f))
    if (p.strongOutlines) drawRoundRect(p.outline.copy(alpha = alpha), Offset(0f, face), Size(size.width, h), corner, style = Stroke(2.5f.dp.toPx()))
}
