package io.github.fershibli.megagames.games.waterrings

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import io.github.fershibli.megagames.core.ColorMode
import io.github.fershibli.megagames.core.Difficulty
import io.github.fershibli.megagames.ui.art.PixelColors
import io.github.fershibli.megagames.ui.art.adaptedTo
import io.github.fershibli.megagames.ui.art.palette
import io.github.fershibli.megagames.ui.art.pixelArt
import io.github.fershibli.megagames.ui.theme.Palette
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/* Pixel art of the water rings tank, drawn with the shared engine in ui/art/PixelArt.kt. */

private fun art(spec: String, vararg rows: String) = pixelArt(rows.toList(), palette(spec))

/** The sea life behind the tank, the pump outlets and the bubbles, in their day colors. */
object WaterRingsPics {
    /** The plaque under a peg worth 1 point: a round bronze one with one dot. */
    val plaque1 = art(
        "o=3A2414 l=EBB07A b=C27A3A d=7E4A1E k=2A1608",
        "..oooooo..",
        ".ollllllo.",
        "olbbbbbbdo",
        "olbbkkbbdo",
        "olbbkkbbdo",
        ".obbbbbdo.",
        "..oooooo..",
    )

    /** The plaque under a peg worth 2 points: a long silver one with two dots. */
    val plaque2 = art(
        "o=2A3040 l=F2F5FA s=B4BDCB d=74808F k=1E2430",
        ".oooooooooooo.",
        "ollllllllllllo",
        "olssssssssssdo",
        "olskksssskksdo",
        "olskksssskksdo",
        "olssssssssssdo",
        ".oooooooooooo.",
    )

    /** The plaque under a peg worth 3 points: a golden crown with three dots. */
    val plaque3 = art(
        "o=4A3208 l=FFE98A g=F2C230 d=B07E10 k=3A2404",
        ".o.....o.....o.",
        "ogo...ogo...ogo",
        "oggo.ogggo.oggo",
        "ogggogggggogggo",
        "olllllllllllllo",
        "ogkkggkkggkkgdo",
        "ogkkggkkggkkgdo",
        "oggggggggggggdo",
        ".ooooooooooooo.",
    )

    /** A small striped fish facing right. */
    val stripy = art(
        "o=3A3A5A y=F6C744 w=FFFFFF e=1E1E1E s=2A2A4A",
        "....oooo...",
        "o..oysysoo.",
        "oooysysyweo",
        "oooysysyyyo",
        "o..oysysoo.",
        "....oooo...",
    )

    /** A round little fish facing right. */
    val round = art(
        "o=8A3A5A p=F28CB4 l=FFC8DC w=FFFFFF e=1E1E1E",
        "...ooo...",
        "o.oppppo.",
        "oopplppwe",
        "oopllpppo",
        "o.oppppo.",
        "...ooo...",
    )

    /** A sea turtle gliding to the right. */
    val turtle = art(
        "o=2E4A2A g=6FAE5A d=4A7A3A s=A8C870 w=FFFFFF e=1E1E1E",
        "......oooo......",
        "....oogdgdoo....",
        "..oogdgdgdgdoo..",
        ".osdgdgdgdgdgoo.",
        "osssooooooooosso",
        ".ss.........sswe",
        "...ss.......ssss",
        "..sss.........ss",
    )

    /** A jellyfish; its tentacles are drawn under it, swaying. */
    val jelly = art(
        "o=B06AC8 p=E6B4F5 l=F8E4FF",
        "...ooooo...",
        "..oplllpo..",
        ".oppllpppo.",
        "oppppppppoo",
        "opopopopopo",
    )

    /** A crab, its legs in two positions for walking. */
    val crabA = art(
        "o=7A2A1A r=E8553A l=FF9A7A e=1E1E1E w=FFFFFF",
        "rr.......rr",
        "r.r.w.w.r.r",
        ".rr.e.e.rr.",
        "..rrrrrrr..",
        ".orrlllrro.",
        "o.rrrrrrr.o",
        ".o.o...o.o.",
    )
    val crabB = art(
        "o=7A2A1A r=E8553A l=FF9A7A e=1E1E1E w=FFFFFF",
        "rr.......rr",
        "r.r.w.w.r.r",
        ".rr.e.e.rr.",
        "..rrrrrrr..",
        ".orrlllrro.",
        ".orrrrrrro.",
        "o..o...o..o",
    )

    val starfish = art(
        "o=B0602A s=F5934A l=FFC08A",
        "...o...",
        "...s...",
        "ossslso",
        ".osslo.",
        ".ss.ss.",
        "os...so",
    )

    val shell = art(
        "o=B0607A p=F7B5C5 l=FFE0E8",
        "..ooo..",
        ".opppo.",
        "oplplpo",
        "oplplpo",
        ".ooooo.",
    )

    val coralBranch = art(
        "c=F27A9A d=C24A6A",
        "c...c.....c",
        "cc..c..c..c",
        ".c..cc.c.cc",
        ".cc..c.ccc.",
        "..cc.ccc...",
        "...cccc..c.",
        "c...cc..cc.",
        "cc..ccccc..",
        ".cc.cc.....",
        "..cccc.....",
        "....cc.....",
        "...dccd....",
        "..dddddd...",
    )

    val coralFan = art(
        "c=F5A23A d=C0741A l=FFD08A",
        "..lcclccl..",
        ".lcclcclcc.",
        "lcclcclccll",
        "cclcclcclcc",
        ".cclcclccl.",
        "..cclcclc..",
        "....ccc....",
        ".....c.....",
        "....dcd....",
        "...ddddd...",
    )

    val rock = art(
        "s=9A948A d=6E685E o=4A4440",
        "....oooo......",
        "..oossssoo.oo.",
        ".ossssddsooso.",
        "osssdssssssdso",
        "oddsssssddssso",
        "oooooooooooooo",
    )

    /** A pump outlet at the bottom of the tank. */
    val nozzle = art(
        "o=3A3A3A g=8A8F98 l=C8CDD5 d=5A5F68",
        ".oooooo.",
        "oldddglo",
        "oglllggo",
        "oooooooo",
    )
}

/** The order the rings take their colors from the palette: blue last, so they stand out from the water. */
private val RING_COLORS = intArrayOf(0, 3, 2, 7, 5, 4, 8, 6, 1)

/**
 * The pictures and colors of the tank adapted to one [Palette] (night in dark mode, stronger in
 * high contrast), made once when the palette changes so drawing a frame creates nothing.
 */
class WaterRingsLook(p: Palette) {
    private val c = PixelColors.of(p)
    val stripy = WaterRingsPics.stripy.adaptedTo(p)
    val round = WaterRingsPics.round.adaptedTo(p)
    val turtle = WaterRingsPics.turtle.adaptedTo(p)
    val jelly = WaterRingsPics.jelly.adaptedTo(p)
    val crabA = WaterRingsPics.crabA.adaptedTo(p)
    val crabB = WaterRingsPics.crabB.adaptedTo(p)
    val starfish = WaterRingsPics.starfish.adaptedTo(p)
    val shell = WaterRingsPics.shell.adaptedTo(p)
    val coralBranch = WaterRingsPics.coralBranch.adaptedTo(p)
    val coralFan = WaterRingsPics.coralFan.adaptedTo(p)
    val rock = WaterRingsPics.rock.adaptedTo(p)
    val nozzle = WaterRingsPics.nozzle.adaptedTo(p)
    val jellyTail: Color = PixelColors.adapt(Color(0xFFE6B4F5), p)
    val air: Color = c.sky
    val lid: Color = PixelColors.adapt(Color(0xFF2E6FB8), p)
    val lidLight: Color = PixelColors.adapt(Color(0xFF5A9AE0), p)
    val frame: Color = PixelColors.adapt(Color(0xFFE8553A), p)
    val frameLight: Color = PixelColors.adapt(Color(0xFFFF8A6A), p)
    val frameDark: Color = PixelColors.adapt(Color(0xFFA8341E), p)
    val waterBands: Array<Color> = Array(6) { lerp(c.waterLight, PixelColors.adapt(Color(0xFF2F7FC0), p), (it + 0.5f) / 6f) }
    val surface: Color = lerp(c.waterLight, Color.White, 0.4f)
    val ray: Color = Color.White
    val sand: Color = PixelColors.adapt(Color(0xFFE6C98F), p)
    val sandDark: Color = PixelColors.adapt(Color(0xFFC9A86A), p)
    val weed: Color = PixelColors.adapt(Color(0xFF3E9A4A), p)
    val weedLight: Color = PixelColors.adapt(Color(0xFF7CC46A), p)
    val speck: Color = Color.White
    val rod: Color = PixelColors.adapt(Color(0xFFF4F1EA), p)
    val rodShade: Color = PixelColors.adapt(Color(0xFFB8B2A7), p)
    /** The plaques under the pegs, by the points they show (1, 2, 3). */
    val plaques = listOf(WaterRingsPics.plaque1.adaptedTo(p), WaterRingsPics.plaque2.adaptedTo(p), WaterRingsPics.plaque3.adaptedTo(p))
    val outline: Color = if (p.mode == ColorMode.HIGH_CONTRAST) Color.Black else c.outline
    val strong: Boolean = p.strongOutlines
    val dim: Boolean = p.isDark
    /** Each ring's color, with a darker shade for its far half and a lighter one for its shine. */
    val ring: Array<Color> = Array(RING_COLORS.size) { p.pieces[RING_COLORS[it] % p.pieces.size] }
    val ringBack: Array<Color> = Array(ring.size) { lerp(ring[it], Color.Black, 0.35f) }
    val ringShine: Array<Color> = Array(ring.size) { lerp(ring[it], Color.White, 0.55f) }

    /**
     * The water's colors as plain numbers for the picture of the water (see [WaterPixels]): the air,
     * the surface line and its sparkles, the light just under it, then each depth band plain, lit by
     * a ray of light and twinkling.
     */
    val airArgb: Int = air.toArgb()
    val surfaceArgb: Int = surface.toArgb()
    val sparkleArgb: Int = lerp(surface, Color.White, 0.75f).toArgb()
    val undersideArgb: Int = lerp(waterBands[0], Color.White, 0.22f).toArgb()
    val bandArgb: IntArray = IntArray(waterBands.size) { waterBands[it].toArgb() }
    val bandLitArgb: IntArray = IntArray(waterBands.size) { lerp(waterBands[it], Color.White, 0.13f).toArgb() }
    val bandTwinkleArgb: IntArray = IntArray(waterBands.size) { lerp(waterBands[it], Color.White, 0.32f).toArgb() }
    val bubbleRim: Color = PixelColors.adapt(Color(0xFFCDEEFF), p)
    val bubbleFill: Color = PixelColors.adapt(Color(0xFFE8F8FF), p)
}

/**
 * What one frame shows besides the tank itself: [decor] moves the sea life and the light (it
 * stands still with movement turned off), [celebrate] makes the rings on the pegs hop at the end.
 */
class WaterRingsScene {
    var decor = 0f
    var celebrate = 0f
    var seed = 0L
    /** The picture of the water, made again only when the tank's size changes. */
    internal var water: WaterPixels? = null
    /** The wave along the surface for this frame, springs and gentle swell together (see [RingsTank.waveAt]). */
    internal val swell = FloatArray(RingsTank.WAVES)
}

/** Size of one picture square for a tank [w] pixels wide. */
fun ringsUnit(w: Float): Float = max(2f, floor(w / 110f))

private fun snap(v: Float, u: Float) = floor(v / u) * u

/** Where a peg is on screen, for the lesson: the rod and its plaque, with a little room around. */
fun pegArea(peg: RingPeg, w: Float): Rect {
    val pad = 0.06f * w
    return Rect(peg.x * w - pad, peg.tip * w - pad, peg.x * w + pad, (peg.base + PLAQUE_DEPTH) * w + pad)
}

/** How far a plaque reaches below its peg's base, in tank units (7 picture squares at most). */
private const val PLAQUE_DEPTH = 7f / 110f

/** The whole tank, [w] pixels wide from the top-left corner: water, light, sea life, pegs, rings, bubbles and the plastic frame. */
fun DrawScope.drawWaterRings(tank: RingsTank, scene: WaterRingsScene, look: WaterRingsLook, w: Float = size.width) {
    // Animals swim in from beyond the glass: nothing is drawn outside the tank.
    clipRect(0f, 0f, w, w * WaterRings.HEIGHT) { drawTank(tank, scene, look, w) }
}

private fun DrawScope.drawTank(tank: RingsTank, scene: WaterRingsScene, look: WaterRingsLook, w: Float) {
    val h = w * WaterRings.HEIGHT
    val s = w // tank units to pixels
    val u = ringsUnit(w)

    val t = scene.decor
    drawWater(tank, scene, look, u, w, h, t)

    drawSeaLife(tank, scene, look, u, w, h)

    // Specks floating in the water show its currents.
    for (k in 0 until RingsTank.SPECKS) {
        drawRect(look.speck, Offset(snap(tank.speckX[k] * s, u), snap(tank.speckY[k] * s, u)), Size(u, u), alpha = 0.35f)
    }

    // Rings on a peg: the far half behind the rod, the near half in front of it.
    for (i in 0 until tank.count) if (tank.peg[i] >= 0) drawRing(tank, i, look, u, s, scene, half = -1)
    for (p in tank.pegs) drawPeg(p, look, u, s)
    for (i in 0 until tank.count) if (tank.peg[i] >= 0) drawRing(tank, i, look, u, s, scene, half = 1)
    for (i in 0 until tank.count) if (tank.peg[i] < 0) drawRing(tank, i, look, u, s, scene, half = 0)

    // The pump outlets and their bubbles.
    for (side in 0..1) {
        val nx = WaterRings.NOZZLE_X[side] * s
        look.nozzle.draw(this, snap(nx - look.nozzle.width * u / 2, u), h - look.nozzle.height * u, u)
    }
    drawBubbles(tank, look, u, s)

    // The plastic frame and the lid: a toy tank.
    drawRect(look.lid, Offset.Zero, Size(w, 2 * u))
    drawRect(look.lidLight, Offset(0f, 0f), Size(w, u))
    drawRect(look.frame, Offset.Zero, Size(u, h))
    drawRect(look.frame, Offset(w - u, 0f), Size(u, h))
    drawRect(look.frameDark, Offset(0f, h - u), Size(w, u))
    // A shine on the glass itself, which stays put whichever way the water lies.
    drawRect(Color.White, Offset(3 * u, 8 * u), Size(u, h * 0.3f), alpha = 0.16f)
    drawRect(Color.White, Offset(5 * u, 14 * u), Size(u, h * 0.12f), alpha = 0.1f)
    if (look.dim) drawRect(Color.Black, Offset.Zero, Size(w, h), alpha = 0.1f)
}

/**
 * The water as true pixel art, square by square, whichever way the tank is turned: the air
 * wherever up is, a surface line that rolls with its waves (asymmetric, with steeper crests) and
 * sparkles on the crests, then bands of deeper blue that follow the waves near the top, drift and
 * sway lower down and meet in a dithered edge instead of a straight line. Rays of light come down
 * the way the pull goes and sway slowly, with dithered edges, and tiny glints twinkle near the top.
 */
private fun DrawScope.drawWater(tank: RingsTank, scene: WaterRingsScene, look: WaterRingsLook, u: Float, w: Float, h: Float, t: Float) {
    val cols = kotlin.math.ceil(w / u).toInt()
    val rows = kotlin.math.ceil(h / u).toInt()
    var picture = scene.water
    if (picture == null || picture.cols != cols || picture.rows != rows) {
        picture = WaterPixels(cols, rows)
        scene.water = picture
    }
    val px = picture.pixels
    val ax = tank.ax
    val ay = tank.ay
    val level = tank.surfaceLevel
    val cell = u / w
    // The wave along the surface: the springs plus a gentle swell that never stops, its crests steeper than its dips.
    val stir = min(1f, tank.pressure[0] + tank.pressure[1]) + min(1f, abs(tank.sloshSpeed))
    val swell = scene.swell
    for (i in 0 until RingsTank.WAVES) {
        val along = -RingsTank.WAVE_REACH + 2 * RingsTank.WAVE_REACH * i / (RingsTank.WAVES - 1)
        val a = along * 23f + t * 1.7f
        val b = along * 41f - t * 2.3f
        swell[i] = tank.waveHeight[i] + (1f + stir) * (0.008f * (sin(a) - 0.3f * cos(2 * a)) + 0.0035f * sin(b))
    }
    // How deep the water goes, along up, at its deepest corner.
    var deepest = 0f
    for (c in 0..3) {
        val cx = if (c % 2 == 0) 0f else 1f
        val cy = if (c < 2) 0f else WaterRings.HEIGHT
        deepest = max(deepest, level + cx * ax + cy * ay)
    }
    val bands = look.bandArgb.size
    val perBand = max(0.05f, deepest) / bands
    // Light comes down the way the pull goes, a little slanted.
    val lx = sin(tank.tilt + 0.24f)
    val ly = cos(tank.tilt + 0.24f)
    val ray0 = -0.32f + sin(t * 0.13f) * 0.05f
    val ray1 = 0.02f + sin(t * 0.11f + 2.1f) * 0.05f
    val ray2 = 0.34f + sin(t * 0.09f + 4.2f) * 0.05f
    val breathe0 = 0.75f + 0.25f * sin(t * 0.5f)
    val breathe1 = 0.75f + 0.25f * sin(t * 0.43f + 1.7f)
    val breathe2 = 0.75f + 0.25f * sin(t * 0.37f + 3.1f)
    val scale = (RingsTank.WAVES - 1) / (2 * RingsTank.WAVE_REACH)
    for (j in 0 until rows) {
        val py = (j + 0.5f) * cell
        val dy = py - WaterRings.HEIGHT / 2
        val row = j * cols
        for (i in 0 until cols) {
            val pxT = (i + 0.5f) * cell
            val depth = level + pxT * ax + py * ay
            val along = (pxT - 0.5f) * ay - dy * ax
            val f = ((along + RingsTank.WAVE_REACH) * scale).coerceIn(0f, RingsTank.WAVES - 1.001f)
            val fi = f.toInt()
            val fk = f - fi
            val wave = swell[fi] * (1 - fk) + swell[fi + 1] * fk
            val d = depth + wave
            val dither = BAYER[(j and 3) * 4 + (i and 3)]
            px[row + i] = when {
                d < 0f -> look.airArgb
                d < cell -> {
                    // The surface line, with a sparkle where a crest stands up and catches the light.
                    val glint = sin(along * 97f + t * 3.1f) + sin(along * 53f - t * 2.2f)
                    if (wave > 0.004f && glint > 1.2f) look.sparkleArgb else look.surfaceArgb
                }
                d < 2 * cell && wave > -0.002f -> look.undersideArgb
                else -> {
                    // Deeper bands follow the waves near the top, then drift and sway on their own.
                    val sway = 0.022f * sin(along * 11f + depth * 6f - t * 0.55f) + 0.009f * sin(along * 27f - depth * 10f + t * 0.8f)
                    val follow = if (depth < 0.4f) wave * kotlin.math.exp(-depth * 9f) else 0f
                    val bandAt = (depth + follow + sway) / perBand
                    var k = bandAt.toInt().coerceIn(0, bands - 1)
                    val edge = bandAt - k
                    if (edge > 0.74f && k < bands - 1 && (edge - 0.74f) / 0.26f > dither) k++
                    // Rays of light, brighter near the top, with dithered edges.
                    val across = (pxT - 0.5f) * ly - dy * lx + depth * 0.05f
                    val beams = beam(across, ray0, 0.05f) * breathe0 + beam(across, ray1, 0.065f) * breathe1 + beam(across, ray2, 0.045f) * breathe2
                    val light = if (beams > 0f) beams * kotlin.math.exp(-depth * 1.6f) else 0f
                    // Little glints that twinkle near the top.
                    val twinkle = depth < 0.14f && sin(along * 61f + t * 2.0f) + sin(along * 37f - t * 1.3f + depth * 47f) + sin(depth * 83f + t * 1.7f) > 2.45f
                    when {
                        twinkle -> look.bandTwinkleArgb[k]
                        light * 0.6f > dither -> look.bandLitArgb[k]
                        else -> look.bandArgb[k]
                    }
                }
            }
        }
    }
    picture.draw(this, u)
}

/** How much of a ray of light, [half] wide either side of [middle], reaches [across]: full inside, fading to the edges. */
private fun beam(across: Float, middle: Float, half: Float): Float {
    val off = abs(across - middle) / half
    return if (off >= 1f) 0f else 1f - off * off
}

/** An ordered dither, 4 by 4: where two colors meet, the squares take one or the other in a fine even pattern. */
private val BAYER = floatArrayOf(
    0f / 16, 8f / 16, 2f / 16, 10f / 16,
    12f / 16, 4f / 16, 14f / 16, 6f / 16,
    3f / 16, 11f / 16, 1f / 16, 9f / 16,
    15f / 16, 7f / 16, 13f / 16, 5f / 16,
).map { it + 1f / 32 }.toFloatArray()

/**
 * The bubbles, drawn square by square: tiny ones a single dot, bigger ones a pale rim with a
 * glassy inside and a bright spot on the side towards the air, squashing and stretching as they
 * wobble up. Where one bursts, a little ring of spray opens and fades.
 */
private fun DrawScope.drawBubbles(tank: RingsTank, look: WaterRingsLook, u: Float, s: Float) {
    val ux = -tank.ax
    val uy = -tank.ay
    // The bright spot sits up and to the left of up.
    val hx = ux * 0.7f + uy * 0.7f
    val hy = uy * 0.7f - ux * 0.7f
    for (b in 0 until RingsTank.BUBBLES) {
        if (!tank.bubbleAlive[b]) continue
        val cx = tank.bubbleX[b] * s / u
        val cy = tank.bubbleY[b] * s / u
        val r = tank.bubbleSize[b] * s / u
        if (r < 1.1f) {
            drawRect(look.bubbleFill, Offset(floor(cx) * u, floor(cy) * u), Size(u, u), alpha = 0.85f)
            continue
        }
        // Wobble: a little longer along up, then a little wider, as it rises.
        val squash = 0.12f * sin(tank.bubblePhase[b])
        val ra = r * (1f + squash)
        val rb = r * (1f - squash)
        val n = kotlin.math.ceil(r * 1.2f).toInt()
        val ci = floor(cx).toInt()
        val cj = floor(cy).toInt()
        for (dj in -n..n) for (di in -n..n) {
            val ox = ci + di + 0.5f - cx
            val oy = cj + dj + 0.5f - cy
            val along = ox * ux + oy * uy
            val side = ox * uy - oy * ux
            val e = kotlin.math.sqrt((along / ra) * (along / ra) + (side / rb) * (side / rb))
            if (e > 1f) continue
            val at = Offset((ci + di) * u, (cj + dj) * u)
            val spot = (ox - hx * r * 0.45f) * (ox - hx * r * 0.45f) + (oy - hy * r * 0.45f) * (oy - hy * r * 0.45f) < 0.45f
            when {
                spot -> drawRect(Color.White, at, Size(u, u), alpha = 0.95f)
                e > 1f - 1f / r -> drawRect(look.bubbleRim, at, Size(u, u), alpha = 0.9f)
                else -> drawRect(look.bubbleFill, at, Size(u, u), alpha = 0.22f)
            }
        }
    }
    // Bursts at the surface: a ring of spray that opens and fades.
    for (k in 0 until RingsTank.POPS) {
        val age = tank.popAge[k]
        if (age < 0f) continue
        val life = age / RingsTank.POP_TIME
        val cx = tank.popX[k] * s / u
        val cy = tank.popY[k] * s / u
        val r = 1f + life * (1.5f + tank.popSize[k] * s / u)
        val dots = 6
        for (m in 0 until dots) {
            val a = m * (2 * kotlin.math.PI.toFloat() / dots) + k
            val ox = cos(a) * r
            val oy = sin(a) * r * 0.6f
            // The spray goes up and out, never down into the water.
            if (ox * tank.ax + oy * tank.ay > 0.3f) continue
            drawRect(look.bubbleFill, Offset(floor(cx + ox) * u, floor(cy + oy) * u), Size(u, u), alpha = 0.8f * (1f - life))
        }
    }
}

/** Sand, rocks, corals, swaying weed and the slow animals behind everything that matters. */
private fun DrawScope.drawSeaLife(tank: RingsTank, scene: WaterRingsScene, look: WaterRingsLook, u: Float, w: Float, h: Float) {
    val t = scene.decor
    val sandTop = h - 6 * u

    // Far away: a turtle gliding across, very slowly, and a jellyfish bobbing.
    val turtleX = ((t * 0.012f + 0.3f) % 1.4f) * (w + 20 * u) - 18 * u
    look.turtle.draw(this, snap(turtleX, u), snap(h * 0.28f + sin(t * 0.2f) * 3 * u, u), u, alpha = 0.45f)
    // It bobs along the pull and its tails hang the way the pull goes.
    val bob = sin(t * 0.18f) * h * 0.06f
    val jx = w * 0.72f + sin(t * 0.05f) * w * 0.08f + bob * tank.gx
    val jy = h * 0.45f + bob * tank.gy
    look.jelly.draw(this, snap(jx, u), snap(jy, u), u, alpha = 0.55f)
    val bellX = jx + 5 * u
    val bellY = jy + 3 * u
    for (k in 0 until 4) {
        val sway = sin(t * 0.9f + k) * u
        val from = (k - 1.5f) * 2.4f * u + sway
        val long = 4 + (k % 2) * 2
        for (d in 0 until long) {
            val along = 2 * u + d * u
            val px = bellX + from * tank.gy + along * tank.gx
            val py = bellY - from * tank.gx + along * tank.gy
            drawRect(look.jellyTail, Offset(snap(px, u), snap(py, u)), Size(u, u), alpha = 0.45f)
        }
    }

    // Two small fish crossing at their own depths, in opposite directions.
    val fishA = ((t * 0.035f) % 1.3f) * (w + 16 * u) - 12 * u
    look.stripy.draw(this, snap(fishA, u), snap(h * 0.62f + sin(t * 0.7f) * 2 * u, u), u, alpha = 0.6f)
    val fishB = w + 10 * u - ((t * 0.028f + 0.5f) % 1.3f) * (w + 20 * u)
    look.round.draw(this, snap(fishB, u), snap(h * 0.18f + sin(t * 0.6f + 1f) * 2 * u, u), u, alpha = 0.6f, flipX = true)

    // The sand.
    drawRect(look.sand, Offset(0f, sandTop), Size(w, h - sandTop))
    var gx = u
    var row = 0
    while (gx < w) {
        drawRect(look.sandDark, Offset(gx, sandTop + (1 + (row % 3) * 2) * u), Size(u, u))
        gx += 5 * u
        row++
    }

    // Rocks and corals along the back, placed by the tank's own seed so each tank looks a little different.
    val shift = ((scene.seed and 0xFFL).toInt() / 255f) * 0.2f
    look.rock.draw(this, snap(w * (0.02f + shift), u), sandTop - look.rock.height * u + u, u)
    look.coralBranch.draw(this, snap(w * (0.22f + shift * 0.5f), u), sandTop - look.coralBranch.height * u + u, u)
    look.coralFan.draw(this, snap(w * (0.62f - shift * 0.5f), u), sandTop - look.coralFan.height * u + u, u)
    look.rock.draw(this, snap(w * (0.8f - shift), u), sandTop - look.rock.height * u + u, u, flipX = true)

    // Weed swaying in the slow current, stirred a little more by the pumps.
    val push = (tank.pressure[0] - tank.pressure[1]) * 2f
    for (k in 0 until 3) {
        val base = w * (0.42f + 0.11f * k + shift * 0.3f)
        val tall = 10 + 3 * k
        for (seg in 0 until tall) {
            // Weed floats: it leans away from the pull, and folds over when up is down.
            val bend = (sin(t * 0.8f + k * 1.7f + seg * 0.35f) * 0.6f + push) * seg * u * 0.18f - tank.gx * seg * u * 0.75f
            val rise = (seg + 1) * u * (0.35f + 0.65f * max(0f, tank.gy))
            drawRect(if (seg % 3 == 0) look.weedLight else look.weed, Offset(snap(base + bend, u), snap(sandTop - rise, u)), Size(u, u))
        }
    }

    // On the sand: a starfish, a shell and a crab walking slowly back and forth.
    look.starfish.draw(this, snap(w * (0.33f + shift), u), sandTop + u, u)
    look.shell.draw(this, snap(w * (0.7f - shift * 0.4f), u), sandTop + 2 * u, u)
    val walk = (sin(t * 0.04f) * 0.5f + 0.5f) * (w - 24 * u) + 6 * u
    val crab = if ((t * 2f).toInt() % 2 == 0) look.crabA else look.crabB
    crab.draw(this, snap(walk, u), h - crab.height * u - u, u)
}

private fun DrawScope.drawPeg(p: RingPeg, look: WaterRingsLook, u: Float, s: Float) {
    val x = snap(p.x * s, u)
    val rodW = max(u, snap(WaterRings.ROD * 2 * s, u))
    val top = snap(p.tip * s, u)
    val bottom = snap(p.base * s, u)
    if (look.strong) drawRect(look.outline, Offset(x - rodW / 2 - u, top - u), Size(rodW + 2 * u, bottom - top + u))
    drawRect(look.rod, Offset(x - rodW / 2, top), Size(rodW, bottom - top))
    drawRect(look.rodShade, Offset(x + rodW / 2 - u, top + u), Size(u, bottom - top - u))
    // A rounded tip.
    drawRect(look.rod, Offset(x - rodW / 2 + u * 0.5f, top - u), Size(max(u, rodW - u), u))
    // The plaque holding the peg to the back of the tank: its shape and its dots tell its points.
    // Its body starts just under the rings resting at the bottom; a crown's points stand behind them.
    val plaque = look.plaques[(p.points - 1).coerceIn(0, 2)]
    val body = if (p.points >= 3) 3 else 0
    plaque.draw(this, snap(x - plaque.width * u / 2, u), bottom - (2 + body) * u, u)
}

/** Number of dots that make up a ring. */
private const val RING_DOTS = 30

/**
 * One ring, seen slightly from above: an ellipse of square dots turned by its angle. [half] -1
 * draws only the far half, 1 only the near half, 0 all of it (the near half over the far one).
 */
private fun DrawScope.drawRing(tank: RingsTank, i: Int, look: WaterRingsLook, u: Float, s: Float, scene: WaterRingsScene, half: Int) {
    val r = tank.radius * s
    val mid = r * 0.78f
    val flat = 0.34f
    val dot = max(u, snap(r * 0.36f, u))
    val colors = i % look.ring.size
    val hop = if (scene.celebrate > 0f && tank.peg[i] >= 0) abs(sin(scene.celebrate * 6f + i)) * 3 * u else 0f
    val cx = tank.x[i] * s
    val cy = tank.y[i] * s - hop
    val ca = cos(tank.angle[i])
    val sa = sin(tank.angle[i])
    for (pass in 0..1) {
        // Pass 0: the far half (top of the ellipse); pass 1: the near half.
        if (half == -1 && pass == 1) continue
        if (half == 1 && pass == 0) continue
        // In high contrast a dark edge goes all around first, then the colors over it.
        for (layer in (if (look.strong) 0 else 1)..1) {
            for (k in 0 until RING_DOTS) {
                val a = k * (2 * Math.PI.toFloat() / RING_DOTS)
                val ex = cos(a) * mid
                val ey = sin(a) * mid * flat
                val near = ey > 0f
                if (near != (pass == 1)) continue
                val left = snap(cx + ex * ca - ey * sa - dot / 2, u)
                val top = snap(cy + ex * sa + ey * ca - dot / 2, u)
                if (layer == 0) {
                    drawRect(look.outline, Offset(left - u, top - u), Size(dot + 2 * u, dot + 2 * u))
                    continue
                }
                val color = when {
                    !near -> look.ringBack[colors]
                    ey > mid * flat * 0.75f && ex < 0f -> look.ringShine[colors]
                    else -> look.ring[colors]
                }
                drawRect(color, Offset(left, top), Size(dot, dot))
            }
        }
    }
}

/** The tank of the home screen picture: three pegs, four rings home and two on their way. */
private val thumbnailTank: RingsTank by lazy {
    val pegs = listOf(RingPeg(0.25f, 0.95f, 1.2f, 2), RingPeg(0.52f, 1.08f, 1.32f, 1), RingPeg(0.78f, 0.88f, 1.12f, 3))
    val state = WaterRingsState(Difficulty.MEDIUM, 7L, pegs, listOf(0, 0, 1, 2, -1, -1))
    RingsTank(state).apply {
        x[4] = 0.5f; y[4] = 0.55f; angle[4] = 0.4f
        x[5] = 0.74f; y[5] = 0.72f; angle[5] = -0.15f
        press(0, true)
        step(0.6f)
        press(0, false)
        x[4] = 0.5f; y[4] = 0.55f; angle[4] = 0.4f
        x[5] = 0.74f; y[5] = 0.72f; angle[5] = -0.15f
    }
}

/** The home screen picture: the tank with a few rings on the pegs and two still in the water. */
fun waterRingsThumbnail(scope: DrawScope, p: Palette) {
    val tank = thumbnailTank
    val look = WaterRingsLook(p)
    val scene = WaterRingsScene().apply { decor = 40f; seed = 7L }
    // The lower part of the tank, where the pegs are, fills a square in the middle of the picture.
    val w = min(scope.size.width, scope.size.height)
    val left = (scope.size.width - w) / 2
    val top = (scope.size.height - w) / 2
    scope.clipRect(left, top, left + w, top + w) {
        translate(left, top - w * (WaterRings.HEIGHT - 1f)) { drawWaterRings(tank, scene, look, w) }
    }
}
