package io.github.fershibli.megagames.games.platforms

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import io.github.fershibli.megagames.core.ColorMode
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.PixelColors
import io.github.fershibli.megagames.ui.art.adaptedTo
import io.github.fershibli.megagames.ui.art.pixelArt
import io.github.fershibli.megagames.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * The stages in pixel art, seen from the side: a sky with slow clouds and far hills, grassy ground
 * over brown earth, ponds with ripples, wooden planks, flags, snails and, at the end of each stage,
 * a little cottage. A tile is [TILE_DOTS] dots; the view always shows the whole height of the
 * scene and follows the cat sideways.
 */

private const val TILE_DOTS = 12

/** Where the scene is on the screen and which part of the stage it shows, for drawing and for touches alike. */
class PlatformsView(val left: Float, val top: Float, val dot: Float, val width: Float, var cameraX: Float = 0f) {
    val tile get() = dot * TILE_DOTS
    val height get() = tile * Platforms.ROWS
    /** Tiles across the view. */
    val span get() = width / tile

    /** Screen x of a stage x (in tiles). */
    fun x(tiles: Float) = left + (tiles - cameraX) * tile

    /** Screen y of a height (in tiles, from the bottom). */
    fun y(tiles: Float) = top + (Platforms.ROWS - tiles) * tile

    fun all() = Rect(left, top, left + width, top + height)

    /** The cat's box on screen. */
    fun catRect(x: Float, y: Float) = Rect(x(x), y(y + Platforms.HEIGHT), x(x + Platforms.WIDTH), y(y))

    /** The columns [from, to) on screen, from their top down to the bottom. */
    fun columnsRect(from: Int, to: Int, top: Float) = Rect(x(from.toFloat()), y(top), x(to.toFloat()), y(0f))

    /** Keeps the cat a little left of the middle, never showing past either end of the stage. */
    fun follow(catX: Float, columns: Int) {
        val most = max(0f, columns - span)
        cameraX = (catX + Platforms.WIDTH / 2 - span * 0.42f).coerceIn(0f, most)
    }

    companion object {
        /** The whole height of the scene in [width] × [height], in whole screen pixels per dot when it can. */
        fun of(width: Float, height: Float): PlatformsView {
            val raw = min(height / (Platforms.ROWS * TILE_DOTS), width / (8 * TILE_DOTS))
            val dot = if (raw >= 1f) floor(raw) else raw
            val h = Platforms.ROWS * TILE_DOTS * dot
            return PlatformsView(0f, floor((height - h) / 2), dot, width)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The cat (12 x 11 dots, facing right) and the snail (12 x 8 dots, facing right).
// ---------------------------------------------------------------------------------------------

private const val CAT_COLORS = "o=4A2E1F f=F2A04B d=C9772E l=FFE2B8 k=2B2622 p=F48FB1 g=4CAF50 G=2E7D32"

private val catTop = listOf(
    "......o...o.",
    ".....ofo.ofo",
    ".....offfffo",
    ".....ofkfkfo",
    ".o...offlplo",
    "ofo..oGGGGGo",
    ".ofooffffgGo",
    "..ofdffdffo.",
    "...offlllfo.",
    "...offlllfo.",
)

private val catIdle = pixelArt(CAT_COLORS, *(catTop + "....oo..oo..").toTypedArray())
private val catStepA = pixelArt(CAT_COLORS, *(catTop + "...oo....oo.").toTypedArray())
private val catStepB = pixelArt(CAT_COLORS, *(catTop + ".....oooo...").toTypedArray())
private val catJump = pixelArt(
    CAT_COLORS,
    "......o...o.",
    ".....ofo.ofo",
    ".....offfffo",
    ".....ofkfkfo",
    "o....offlplo",
    "of...oGGGGGo",
    ".ofooffffgGo",
    "..ofdffdffo.",
    "..oofflllfoo",
    ".oo.offlllo.",
    "....oo.oo...",
)

private val snailArt = listOf(
    pixelArt(
        "o=4A3524 s=E8A85E S=9C5A2E b=D9C49A k=2B2622",
        "...oooo...o.",
        "..osssSo.o..",
        ".osSSosSoo..",
        ".osoSSosobbo",
        ".osSoosSobko",
        "..osssSobbbo",
        ".obbbbbbbbbo",
        "..ooooooooo.",
    ),
    pixelArt(
        "o=4A3524 s=E8A85E S=9C5A2E b=D9C49A k=2B2622",
        "...oooo....o",
        "..osssSo..o.",
        ".osSSosSo.o.",
        ".osoSSosoobo",
        ".osSoosSobko",
        "..osssSobbbo",
        "obbbbbbbbbbo",
        ".oooooooooo.",
    ),
)

/** The cat's picture for a pose: in the air, or one of its steps while walking. */
private fun catArt(airborne: Boolean, walked: Int, moving: Boolean, p: Palette): PixelArt = when {
    airborne -> catJump
    !moving -> catIdle
    (walked / 5) % 2 == 0 -> catStepA
    else -> catStepB
}.adaptedTo(p)

// ---------------------------------------------------------------------------------------------
// The scene.
// ---------------------------------------------------------------------------------------------

private val FLOWERS = listOf(Color(0xFFFFF3D6), Color(0xFFFFD54F), Color(0xFFF48FB1), Color(0xFFB39DDB))
private val FLAG_WAITING = Color(0xFFFFF3D6)
private val FLAG_REACHED = Color(0xFFE53935)
private val HEART = Color(0xFFE57373)

/** Everything [drawPlatforms] needs about how the cat looks right now. */
class CatPose(
    var x: Float = 0f,
    var y: Float = 0f,
    var facing: Int = 1,
    var airborne: Boolean = false,
    var moving: Boolean = false,
    var walked: Int = 0,
    var mishap: PlatformsEvent = PlatformsEvent.NONE,
    /** 0 to 1 through the fright or the cheer. */
    var progress: Float = 0f,
    var cheering: Boolean = false,
)

/** Draws the whole scene at [tick] (snails and ripples move with it), the flags up to [checkpoint] raised, with the cat as [pose] says. */
fun DrawScope.drawPlatforms(v: PlatformsView, stage: Stage, tick: Float, checkpoint: Int, pose: CatPose, p: Palette) {
    val c = PixelColors.of(p)
    val d = v.dot
    clipRect(v.left, v.top, v.left + v.width, v.top + v.height) {
        drawSky(v, tick, c, p)
        val first = max(0, floor(v.cameraX).toInt() - 1)
        val last = min(stage.columns - 1, ceil(v.cameraX + v.span).toInt() + 1)
        for (col in first..last) drawColumn(v, stage, col, tick, c, p)
        drawCottage(v, stage, c, p)
        for (l in stage.ledges) if (l.col + l.length >= first && l.col <= last) drawLedge(v, l, c)
        // The start has a raised flag of its own: after a fright before the first flag, the cat comes back there.
        if (Platforms.START_COL in first..last) drawFlag(v, Platforms.START_COL, stage.groundAt(Platforms.START_COL), true, c, p)
        for (f in stage.flags) if (f in first..last) drawFlag(v, f, stage.groundAt(f), f <= checkpoint, c, p)
        for (s in stage.snails) {
            val sx = s.xSmooth(tick)
            if (sx + 1 < v.cameraX || sx > v.cameraX + v.span + 1) continue
            val art = snailArt[((tick / 18f).toInt()) % 2].adaptedTo(p)
            art.draw(this, v.x(sx + Platforms.SNAIL_LENGTH / 2) - art.width * d / 2, v.y(s.top.toFloat()) - art.height * d, d, flipX = !s.goingRight(tick))
        }
        drawCat(v, pose, c, p)
    }
    if (p.strongOutlines) drawRect(c.outline, Offset(v.left, v.top), Size(v.width, v.height), style = Stroke(d))
}

private fun DrawScope.drawSky(v: PlatformsView, tick: Float, c: PixelColors, p: Palette) {
    val d = v.dot
    drawRect(c.sky, Offset(v.left, v.top), Size(v.width, v.height))
    // The sun (or the moon at night), still.
    val sun = if (p.isDark) c.cream else c.sun
    drawRect(sun, Offset(v.left + v.width - 22 * d, v.top + 6 * d), Size(10 * d, 10 * d))
    drawRect(sun, Offset(v.left + v.width - 24 * d, v.top + 8 * d), Size(14 * d, 6 * d))
    // Clouds drifting very slowly, far away.
    val cloud = PixelColors.adapt(Color(0xFFFFFFFF), p).copy(alpha = if (p.isDark) 0.35f else 0.85f)
    val spread = 46f
    val drift = v.cameraX * 0.2f + tick * 0.004f
    val firstCloud = floor(drift / spread * TILE_DOTS).toInt() - 1
    for (k in firstCloud..firstCloud + (v.span / spread * TILE_DOTS).toInt() + 2) {
        val cx = v.left + (k * spread - drift * TILE_DOTS) * d
        val cy = v.top + (8 + Math.floorMod(k * 7, 13)) * d
        drawRect(cloud, Offset(cx, cy), Size(20 * d, 4 * d))
        drawRect(cloud, Offset(cx + 4 * d, cy - 3 * d), Size(10 * d, 3 * d))
        drawRect(cloud, Offset(cx + 2 * d, cy + 4 * d), Size(16 * d, 2 * d))
    }
    // Far hills, moving at a third of the speed of the ground.
    val hill = lerp(c.grass, c.sky, 0.55f)
    val far = v.cameraX * 0.33f * TILE_DOTS
    var x = 0f
    val step = 2f
    while (x < v.width / d) {
        val wx = x + far
        val h = 14f + 7f * sin(wx / 23f).toFloat() + 4f * sin(wx / 9f + 1.3f).toFloat()
        val top = v.top + v.height - (h + 2.2f * TILE_DOTS) * d
        drawRect(hill, Offset(v.left + x * d, floor(top / d) * d), Size(step * d, v.top + v.height - floor(top / d) * d))
        x += step
    }
}

private fun DrawScope.drawColumn(v: PlatformsView, stage: Stage, col: Int, tick: Float, c: PixelColors, p: Palette) {
    val d = v.dot
    val h = stage.ground[col]
    val left = v.x(col.toFloat())
    val bottom = v.y(0f)
    if (h == 0) {
        // A pond: water up to a little below the ground, ripples drifting.
        val surface = v.y(0.45f)
        drawRect(c.water, Offset(left, surface), Size(v.tile, bottom - surface))
        val shift = ((tick / 12f).toInt() + col * 5) % TILE_DOTS
        drawRect(c.waterLight, Offset(left + shift * d, surface + 2 * d), Size(3 * d, d))
        drawRect(c.waterLight, Offset(left + ((shift + 6) % TILE_DOTS) * d, surface + 5 * d), Size(2 * d, d))
        drawRect(c.waterLight, Offset(left, surface), Size(v.tile, d))
        return
    }
    val top = v.y(h.toFloat())
    // Earth with little stones, then grass on top.
    drawRect(c.soil, Offset(left, top), Size(v.tile, bottom - top))
    for (row in 0 until h) {
        val hash = (col * 31 + row * 17) % 13
        val y = v.y(row + 1f)
        drawRect(c.soilDark, Offset(left + (hash % 9 + 1) * d, y + (hash % 5 + 4) * d), Size(2 * d, d))
        drawRect(c.soilDark, Offset(left + ((hash + 5) % 10) * d, y + ((hash + 3) % 6 + 2) * d), Size(d, d))
    }
    drawRect(c.grass, Offset(left, top), Size(v.tile, 4 * d))
    drawRect(c.grassDark, Offset(left, top + 4 * d), Size(v.tile, d))
    val hash = (col * 29) % 11
    drawRect(c.grassDark, Offset(left + (hash % 8 + 2) * d, top - d), Size(d, 2 * d))
    drawRect(c.grassDark, Offset(left + ((hash + 5) % 9 + 1) * d, top - d), Size(d, d))
    if (hash % 4 == 0) {
        val f = PixelColors.adapt(FLOWERS[col % FLOWERS.size], p)
        val fx = left + (hash % 7 + 3) * d
        drawRect(c.grassDark, Offset(fx, top - 2 * d), Size(d, 2 * d))
        drawRect(f, Offset(fx - d, top - 4 * d), Size(3 * d, d))
        drawRect(f, Offset(fx, top - 5 * d), Size(d, 3 * d))
        drawRect(c.sun, Offset(fx, top - 4 * d), Size(d, d))
    }
    // A darker edge where the ground drops beside it.
    val leftLower = col > 0 && stage.ground[col - 1] < h
    val rightLower = col < stage.columns - 1 && stage.ground[col + 1] < h
    val from = if (col > 0) v.y(min(h, stage.ground[col - 1]).toFloat()) else top
    if (leftLower) drawRect(c.soilDark, Offset(left, top), Size(d, from - top))
    val toRight = if (col < stage.columns - 1) v.y(min(h, stage.ground[col + 1]).toFloat()) else top
    if (rightLower) drawRect(c.soilDark, Offset(left + v.tile - d, top), Size(d, toRight - top))
    if (p.mode == ColorMode.HIGH_CONTRAST) drawRect(c.outline, Offset(left, top), Size(v.tile, d))
}

private fun DrawScope.drawLedge(v: PlatformsView, l: Ledge, c: PixelColors) {
    val d = v.dot
    val left = v.x(l.col.toFloat())
    val top = v.y(l.top.toFloat())
    val w = l.length * v.tile
    drawRect(c.woodDark, Offset(left, top), Size(w, 5 * d))
    drawRect(c.wood, Offset(left + d, top + d), Size(w - 2 * d, 3 * d))
    // The planks' joins and their nails.
    for (k in 0 until l.length) {
        val x = left + k * v.tile
        if (k > 0) drawRect(c.woodDark, Offset(x, top), Size(d, 5 * d))
        drawRect(c.stoneDark, Offset(x + 2 * d, top + 2 * d), Size(d, d))
        drawRect(c.stoneDark, Offset(x + v.tile - 3 * d, top + 2 * d), Size(d, d))
    }
    // Ropes up to the sky hold it, so it doesn't look like it floats.
    drawRect(c.cream, Offset(left + 2 * d, v.top), Size(d, top - v.top))
    drawRect(c.cream, Offset(left + w - 3 * d, v.top), Size(d, top - v.top))
}

/** A flag on its pole; raised and red with a star once the cat reached it, cream and folded before. */
private fun DrawScope.drawFlag(v: PlatformsView, col: Int, ground: Int, reached: Boolean, c: PixelColors, p: Palette) {
    val d = v.dot
    val x = v.x(col.toFloat()) + 5 * d
    val foot = v.y(ground.toFloat())
    val top = foot - 22 * d
    drawRect(c.stoneDark, Offset(x - d, foot - 2 * d), Size(4 * d, 2 * d))
    drawRect(c.cream, Offset(x, top), Size(2 * d, 22 * d))
    drawRect(c.sun, Offset(x - d / 2, top - 2 * d), Size(3 * d, 2 * d))
    if (reached) {
        val cloth = PixelColors.adapt(FLAG_REACHED, p)
        for (k in 0 until 7) drawRect(cloth, Offset(x + 2 * d, top + k * d), Size((10 - k) * d, d))
        drawRect(cloth, Offset(x + 2 * d, top + 7 * d), Size(3 * d, d))
        // A star on the cloth, so it never depends on the color alone.
        val sx = x + 5 * d
        val sy = top + 2 * d
        drawRect(c.cream, Offset(sx - d, sy + d), Size(3 * d, d))
        drawRect(c.cream, Offset(sx, sy), Size(d, 3 * d))
    } else {
        val cloth = PixelColors.adapt(FLAG_WAITING, p)
        for (k in 0 until 8) drawRect(cloth, Offset(x + 2 * d, top + 10 * d + k * d), Size(minOf(k + 1, 8 - k).coerceAtLeast(1) * d, d))
    }
    if (p.mode == ColorMode.HIGH_CONTRAST) drawRect(c.outline, Offset(x - d, top), Size(d, 22 * d))
}

/** The cottage at the end of the stage, its door at the goal column. */
private fun DrawScope.drawCottage(v: PlatformsView, stage: Stage, c: PixelColors, p: Palette) {
    val d = v.dot
    val ground = stage.groundAt(stage.goal)
    val doorX = v.x(stage.goal.toFloat())
    if (doorX > v.left + v.width + 3 * v.tile || doorX < v.left - 4 * v.tile) return
    val foot = v.y(ground.toFloat())
    val left = doorX - 12 * d
    val w = 36 * d
    val wallTop = foot - 22 * d
    // Walls, a door in the middle and a window on each side.
    drawRect(c.cream, Offset(left, wallTop), Size(w, 22 * d))
    drawRect(c.stone, Offset(left, foot - 2 * d), Size(w, 2 * d))
    drawRect(c.woodDark, Offset(doorX + d, foot - 14 * d), Size(10 * d, 14 * d))
    drawRect(c.wood, Offset(doorX + 2 * d, foot - 13 * d), Size(8 * d, 13 * d))
    drawRect(c.sun, Offset(doorX + 8 * d, foot - 7 * d), Size(d, d))
    for (wx in listOf(left + 3 * d, left + w - 10 * d)) {
        drawRect(c.woodDark, Offset(wx, wallTop + 5 * d), Size(7 * d, 7 * d))
        drawRect(PixelColors.adapt(Color(0xFFFFE082), p), Offset(wx + d, wallTop + 6 * d), Size(5 * d, 5 * d))
        drawRect(c.woodDark, Offset(wx + 3 * d, wallTop + 6 * d), Size(d, 5 * d))
    }
    // A roof in steps, with a chimney.
    for (k in 0 until 9) drawRect(c.roof, Offset(left - 3 * d + k * 2 * d, wallTop - (k + 1) * d * 1.4f), Size(w + 6 * d - k * 4 * d, 1.4f * d))
    drawRect(c.stoneDark, Offset(left + w - 9 * d, wallTop - 14 * d), Size(4 * d, 8 * d))
    if (p.mode == ColorMode.HIGH_CONTRAST) drawRect(c.outline, Offset(left, wallTop), Size(w, 22 * d), style = Stroke(d))
}

private fun DrawScope.drawCat(v: PlatformsView, pose: CatPose, c: PixelColors, p: Palette) {
    val d = v.dot
    val art = catArt(pose.airborne, pose.walked, pose.moving, p)
    // The picture is a little wider than the cat's box (its tail): center the body on the box.
    val w = art.width * d
    val cx = v.x(pose.x + Platforms.WIDTH / 2)
    val left = if (pose.facing >= 0) cx - w * 0.6f else cx - w * 0.4f
    val feet = v.y(pose.y)
    val top = feet - art.height * d
    when (pose.mishap) {
        PlatformsEvent.SPLASH -> {
            // Half in the water, with rings around it.
            val surface = v.y(0.45f)
            val sink = (0.3f + 0.3f * pose.progress) * art.height * d
            clipRect(left - v.tile, v.top, left + w + v.tile, surface + d) {
                art.draw(this, left, surface - art.height * d + sink, d, flipX = pose.facing < 0)
            }
            val grow = pose.progress
            drawOval(c.waterLight, Offset(left - grow * 4 * d, surface - d), Size(w + grow * 8 * d, 3 * d), style = Stroke(d))
            for (k in 0 until 4) {
                val angle = PI * (0.15 + 0.7 * k / 3.0)
                val up = sin(angle).toFloat() * (1f - (pose.progress - 0.5f) * (pose.progress - 0.5f) * 4f).coerceAtLeast(0f)
                drawRect(c.waterLight, Offset(cx + cos(angle).toFloat() * v.tile * 0.6f, surface - up * v.tile * 0.6f), Size(2 * d, 2 * d))
            }
        }
        PlatformsEvent.BUMP -> {
            // A little shake and stars going round its head.
            val shake = sin(pose.progress * 6 * PI).toFloat() * d
            art.draw(this, left + shake, top, d, flipX = pose.facing < 0)
            for (k in 0 until 3) {
                val a = 2 * PI * (k / 3.0 + pose.progress)
                val sx = cx + cos(a).toFloat() * v.tile * 0.45f
                val sy = top - d + sin(a).toFloat() * v.tile * 0.12f
                drawStar(Offset(sx, sy), d, c.sun)
            }
        }
        else -> {
            if (pose.airborne) drawRect(Color.Black.copy(alpha = 0.12f), Offset(cx - 3 * d, feet + d), Size(6 * d, d))
            art.draw(this, left, top, d, flipX = pose.facing < 0)
            if (pose.cheering) {
                for (k in 0 until 3) {
                    val t = ((pose.progress + k / 3f) % 1f)
                    drawHeart(Offset(cx - v.tile * 0.5f + v.tile * 0.4f * k, top - t * v.tile * 0.9f), d, PixelColors.adapt(HEART, p).copy(alpha = 1f - t))
                }
            }
        }
    }
}

private fun DrawScope.drawStar(at: Offset, d: Float, color: Color) {
    drawRect(color, Offset(at.x - d, at.y), Size(3 * d, d))
    drawRect(color, Offset(at.x, at.y - d), Size(d, 3 * d))
}

private fun DrawScope.drawHeart(at: Offset, d: Float, color: Color) {
    drawRect(color, Offset(at.x, at.y), Size(2 * d, d))
    drawRect(color, Offset(at.x + 3 * d, at.y), Size(2 * d, d))
    drawRect(color, Offset(at.x - d, at.y + d), Size(7 * d, 2 * d))
    drawRect(color, Offset(at.x, at.y + 3 * d), Size(5 * d, d))
    drawRect(color, Offset(at.x + d, at.y + 4 * d), Size(3 * d, d))
    drawRect(color, Offset(at.x + 2 * d, at.y + 5 * d), Size(d, d))
}

/** A heart for the status line, [full] or empty, filling the drawing area. */
fun DrawScope.drawPlatformsHeart(full: Boolean, p: Palette) {
    val d = min(size.width / 7f, size.height / 6f)
    val at = Offset((size.width - 7 * d) / 2 + d, (size.height - 6 * d) / 2)
    drawHeart(at, d, if (full) PixelColors.adapt(Color(0xFFE53935), p) else p.text.copy(alpha = 0.22f))
}

/** Home screen picture: the cat jumping over a pond between two bits of ground, a flag behind it. */
fun platformsThumbnail(scope: DrawScope, p: Palette) {
    val ground = intArrayOf(2, 2, 2, 0, 0, 3, 3, 3)
    val stage = Stage(ground, emptyList(), listOf(Snail(6.1f, 6.1f, 3, 0)), intArrayOf(1), 30)
    with(scope) {
        // Six tiles of the scene, cut to the height that matters, centered in any proportion.
        val side = min(size.width, size.height)
        val dot = side / (6 * TILE_DOTS)
        val v = PlatformsView((size.width - side) / 2, (size.height - side) / 2 - 3 * TILE_DOTS * dot, dot, side, cameraX = 0.6f)
        clipRect((size.width - side) / 2, (size.height - side) / 2, (size.width + side) / 2, (size.height + side) / 2) {
            drawPlatforms(v, stage, 0f, 1, CatPose(x = 3.2f, y = 3.4f, airborne = true), p)
        }
    }
}
