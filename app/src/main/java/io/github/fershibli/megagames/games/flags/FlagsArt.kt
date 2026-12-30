package io.github.fershibli.megagames.games.flags

import android.content.res.AssetManager
import android.util.LruCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import io.github.fershibli.megagames.core.AppLanguage
import io.github.fershibli.megagames.ui.theme.Palette

/** One step of drawing a flag, in flag units (the flag is 1000 units wide). */
sealed interface FlagOp {
    class Fill(val path: Path, val color: Color) : FlagOp
    class Line(val path: Path, val color: Color, val stroke: Stroke) : FlagOp

    /** What follows, up to the matching [EndClip], is cut to [path]. */
    class Clip(val path: Path) : FlagOp
    data object EndClip : FlagOp
}

/**
 * A country's flag and outline, read from `assets/flags/<code>.txt` (written by
 * scripts/flags/build.py): a "flag W H" line and its drawing steps, then an "outline W H" line
 * and the outline's path.
 */
class FlagPicture(val flag: Size, val ops: List<FlagOp>, val outlineSize: Size, val outline: Path) {
    val ratio: Float get() = flag.width / flag.height
}

/** Parses the text of a flag file (see [FlagPicture]). */
fun parseFlagPicture(text: String): FlagPicture {
    val lines = text.lines()
    var flag = Size.Zero
    var outlineSize = Size.Zero
    var outline = Path()
    val ops = ArrayList<FlagOp>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        when {
            line.startsWith("flag ") -> flag = sizeOf(line)
            line.startsWith("outline ") -> {
                outlineSize = sizeOf(line)
                outline = path(lines[i + 1], evenOdd = true)
                i++
            }
            line.startsWith("F ") -> {
                val (color, rule, d) = line.substring(2).split(' ', limit = 3)
                ops += FlagOp.Fill(path(d, rule == "e"), color(color))
            }
            line.startsWith("S ") -> {
                val (color, width, ends, d) = line.substring(2).split(' ', limit = 4)
                val cap = when (ends[0]) { 'r' -> StrokeCap.Round; 's' -> StrokeCap.Square; else -> StrokeCap.Butt }
                val join = when (ends[1]) { 'r' -> StrokeJoin.Round; 'v' -> StrokeJoin.Bevel; else -> StrokeJoin.Miter }
                ops += FlagOp.Line(path(d, false), color(color), Stroke(width.toFloat(), cap = cap, join = join))
            }
            line.startsWith("[ ") -> {
                val (rule, d) = line.substring(2).split(' ', limit = 2)
                ops += FlagOp.Clip(path(d, rule == "e"))
            }
            line == "]" -> ops += FlagOp.EndClip
        }
        i++
    }
    return FlagPicture(flag, ops, outlineSize, outline)
}

private fun sizeOf(line: String): Size {
    val (_, w, h) = line.split(' ')
    return Size(w.toFloat(), h.toFloat())
}

private fun path(d: String, evenOdd: Boolean): Path =
    PathParser().parsePathString(d).toPath().apply { fillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero }

private fun color(hex: String): Color {
    val v = hex.substring(1).toLong(16)
    return if (hex.length == 7) Color(0xFF000000 or v) else Color(v)
}

/**
 * Reads the flags and the country names from the app's assets, keeping the flags drawn lately:
 * a flag is read once and then drawn again many times while a round lasts.
 */
object FlagBook {
    private val pictures = LruCache<String, FlagPicture>(40)
    private var names: Pair<AppLanguage, Map<String, String>>? = null

    /** The column of each language in names.tsv, after the code. */
    private val COLUMNS = listOf(
        AppLanguage.ENGLISH, AppLanguage.PORTUGUESE, AppLanguage.SPANISH, AppLanguage.FRENCH, AppLanguage.ITALIAN,
        AppLanguage.GERMAN, AppLanguage.RUSSIAN, AppLanguage.JAPANESE, AppLanguage.CHINESE, AppLanguage.ARABIC,
    )

    fun picture(assets: AssetManager, code: String): FlagPicture {
        synchronized(pictures) { pictures.get(code) }?.let { return it }
        val text = assets.open("flags/${code.lowercase()}.txt").bufferedReader().use { it.readText() }
        val picture = parseFlagPicture(text)
        synchronized(pictures) { pictures.put(code, picture) }
        return picture
    }

    /** Each country's name in [language] (a resolved language, not [AppLanguage.SYSTEM]). */
    fun names(assets: AssetManager, language: AppLanguage): Map<String, String> {
        synchronized(this) { names?.takeIf { it.first == language }?.let { return it.second } }
        val column = COLUMNS.indexOf(language).coerceAtLeast(0) + 1
        val map = assets.open("flags/names.tsv").bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() }.associate { line -> line.split('\t').let { it[0] to it[column] } }
        }
        synchronized(this) { names = language to map }
        return map
    }
}

/** Draws [steps] from [start] until the end or the [FlagOp.EndClip] that closes the current clip; returns where it stopped. */
private fun DrawScope.drawSteps(steps: List<FlagOp>, start: Int): Int {
    var i = start
    while (i < steps.size) {
        when (val op = steps[i]) {
            is FlagOp.Fill -> drawPath(op.path, op.color)
            is FlagOp.Line -> drawPath(op.path, op.color, style = op.stroke)
            is FlagOp.Clip -> {
                var after = i + 1
                clipPath(op.path) { after = drawSteps(steps, i + 1) }
                i = after
                continue
            }
            FlagOp.EndClip -> return i + 1
        }
        i++
    }
    return i
}

/**
 * Draws the flag of [picture] as large as fits in [area], centred, with a thin [edge] around it so
 * a white flag still stands out from a white page. Returns where the flag landed.
 */
fun DrawScope.drawFlag(picture: FlagPicture, area: Rect, edge: Color?, edgeWidth: Float = 1.5f): Rect {
    val scale = minOf(area.width / picture.flag.width, area.height / picture.flag.height)
    val w = picture.flag.width * scale
    val h = picture.flag.height * scale
    val topLeft = Offset(area.center.x - w / 2, area.center.y - h / 2)
    withTransform({
        translate(topLeft.x, topLeft.y)
        scale(scale, scale, Offset.Zero)
    }) { drawSteps(picture.ops, 0) }
    // Nepal's flag is not a rectangle: no frame around it.
    if (edge != null && picture.ops.firstOrNull().let { it is FlagOp.Fill && isFullRect(it) }) {
        drawRect(edge, topLeft, Size(w, h), style = Stroke(edgeWidth))
    }
    return Rect(topLeft, Size(w, h))
}

/** True when the first step paints the whole flag (as every rectangular flag's background does). */
private fun isFullRect(op: FlagOp.Fill): Boolean {
    val b = op.path.getBounds()
    return b.left <= 1f && b.top <= 1f && b.width >= 998f
}

/** Draws the outline of [picture]'s country in [color], as large as fits in [area], centred. */
fun DrawScope.drawCountryOutline(picture: FlagPicture, area: Rect, color: Color, edge: Color? = null) {
    drawOutlinePath(picture.outline, picture.outlineSize, area, color, edge)
}

private fun DrawScope.drawOutlinePath(path: Path, size: Size, area: Rect, color: Color, edge: Color?) {
    val scale = minOf(area.width / size.width, area.height / size.height)
    val topLeft = Offset(area.center.x - size.width * scale / 2, area.center.y - size.height * scale / 2)
    withTransform({
        translate(topLeft.x, topLeft.y)
        scale(scale, scale, Offset.Zero)
    }) {
        drawPath(path, color)
        if (edge != null) drawPath(path, edge, style = Stroke(2.5f / scale * 1.5f, join = StrokeJoin.Round))
    }
}

/**
 * Home-screen picture: three flags fanned like cards (Japan and Canada behind, Italy in front) and
 * the outline of Italy beside them, as the hint shows it.
 */
fun flagsThumbnail(scope: DrawScope, p: Palette) = with(scope) {
    val s = minOf(size.width, size.height)
    val origin = Offset((size.width - s) / 2, (size.height - s) / 2)
    fun at(x: Float, y: Float) = origin + Offset(x * s, y * s)
    val flagW = s * 0.42f
    val edge = if (p.strongOutlines) p.text else Color.Black.copy(alpha = 0.35f)
    val cards = listOf(Triple(THUMB_JAPAN, -14f, at(0.24f, 0.22f)), Triple(THUMB_CANADA, -3f, at(0.32f, 0.36f)), Triple(THUMB_ITALY, 8f, at(0.42f, 0.5f)))
    for ((picture, angle, centre) in cards) {
        val h = flagW / picture.ratio
        val rect = Rect(centre - Offset(flagW / 2, h / 2), Size(flagW, h))
        rotate(angle, centre) {
            drawRoundRect(Color.Black.copy(alpha = 0.18f), rect.topLeft + Offset(s * 0.012f, s * 0.018f), rect.size, CornerRadius(s * 0.01f))
            drawFlag(picture, rect, edge, if (p.strongOutlines) s * 0.008f else s * 0.004f)
        }
    }
    val panel = Rect(at(0.67f, 0.1f), Size(s * 0.3f, s * 0.38f))
    drawRoundRect(p.surfaceAlt, panel.topLeft, panel.size, CornerRadius(s * 0.04f))
    drawRoundRect(p.outline, panel.topLeft, panel.size, CornerRadius(s * 0.04f), style = Stroke(if (p.strongOutlines) s * 0.012f else s * 0.005f))
    drawOutlinePath(THUMB_ITALY_OUTLINE, Size(842f, 1000f), panel.deflate(s * 0.035f), p.text, null)
}

private val THUMB_JAPAN = parseFlagPicture(
    """
    flag 1000 667
    F #ffffff n M0 0h1000v667h-1000z
    F #bc002d n M300 333c0 35 9 70 27 100 17 31 43 56 73 74 30 17 65 26 100 26 35 0 70-9 100-26 30-18 56-43 73-74 18-30 27-65 27-100 0-35-9-69-27-100-17-30-43-55-73-73-30-17-65-27-100-27-35 0-70 10-100 27-30 18-56 43-73 73-18 31-27 65-27 100z
    """.trimIndent(),
)

private val THUMB_ITALY = parseFlagPicture(
    """
    flag 1000 667
    F #009246 n M0 0h333v667h-333z
    F #ffffff n M333 0h334v667h-334z
    F #ce2b37 n M667 0h333v667h-333z
    """.trimIndent(),
)

private val THUMB_CANADA = parseFlagPicture(
    """
    flag 1000 500
    F #d52b1e n M0 0h250l10 10h480l10-10h250v500h-250l-10-10h-480l-10 10h-250z
    F #ffffff n M250 0h500v500h-500zm259 461l-4-89c0-2 0-3 0-5 1-1 2-2 3-3 1-1 2-2 4-2 1-1 3-1 4-1l90 16-12-33c-1-1-1-2-1-3 0-1 1-2 1-3 0-1 1-1 2-2l98-79-22-11c-1 0-2-1-3-2-1 0-1-1-1-3 0-1 0-2 0-3l20-59-57 12c-1 0-2 0-3 0-1-1-2-1-3-2-1-1-1-1-2-2l-11-26-44 47c0 1-1 2-2 2-2 0-3 0-4 0-1 0-2-1-3-1-1-1-2-2-2-3 0-1 0-3 0-4l21-109-34 19c-1 1-2 1-3 1 0 0-1 0-2 0-1 0-2-1-3-1 0-1-1-2-1-2l-35-68-35 68c0 0-1 1-1 2-1 0-2 1-3 1-1 0-2 0-2 0-1 0-2 0-3-1l-34-19 21 109c0 1 0 3 0 4 0 1-1 2-2 3-1 0-2 1-3 1-1 0-2 0-4 0-1 0-2-1-2-2l-44-47-11 26c-1 1-1 1-2 2-1 1-2 1-3 2-1 0-2 0-3 0l-57-12 20 59c0 1 0 2 0 3 0 2 0 3-1 3-1 1-2 2-3 2l-22 11 98 79c1 1 2 1 2 2 0 1 1 2 1 3 0 1 0 2-1 3l-12 33 90-16c1 0 3 0 4 1 2 0 3 1 4 2 1 1 2 2 3 3 0 2 0 3 0 5l-4 89z
    """.trimIndent(),
)

private val THUMB_ITALY_OUTLINE: Path = PathParser().parsePathString(
    "M34 99l55 4 39-49 2 21 24 15-3 10 15 17 21-65 10 1 6 19 26-6 10 15-2-30 11-9 16 9 1-31 36 9 12-18 66-11-3 17 18 21 86 16-22 22 18 11-12 16 10 2-2 15 14 8 5 16-19-20-11 11-19-9-3 13-45 20 12-12-13 2-16 21 25 33-8 16-10-2 8 58 86 63 34 92 48 49 31 14 69-2 4 14-20 16 5 15 152 70 41 47-10 33-21-9-18-35-48-9 7-9-29 6-28 66 51 33 5 36-7 13-38 12 0 35-35 49-33-5-1-21 19-25-5-18 23-7 5-13-42-106-7-9-27 5-26-19 6-15-17-26-31 10 9-15-14-11-17 5-25-44-49 3-87-78-12-23-39-11 4-17-30-24 3-11-19-2 3-30-28-74-91-44-50 49-40 8 13-36-22 4-24-14-8-28 16-13-3-14-25-29 35-12 5-15-23-36z" +
        "M596 858l42-14-40 77 20 44-14 9-4 26-47-12-17-24-43-11-42-30-39-8-18-22 23-38 13 16 32-19 36 23 84-22z" +
        "M202 625l-13 27 7 18-15 89-41-12 0 26-29 11-19-35 17-60-12-7 8-18-6-35-17-13 5-35 23 14 54-40 30 26-12 7 16 9z",
).toPath()
