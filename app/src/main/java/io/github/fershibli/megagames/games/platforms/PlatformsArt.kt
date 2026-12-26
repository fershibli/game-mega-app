package io.github.fershibli.megagames.games.platforms

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import io.github.fershibli.megagames.core.ColorMode
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.PixelColors
import io.github.fershibli.megagames.ui.art.adaptedTo
import io.github.fershibli.megagames.ui.art.drawFitted
import io.github.fershibli.megagames.ui.art.pixelArt
import io.github.fershibli.megagames.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The stages in pixel art, seen from the side, each in its scenery ([Scenery]): a sky (or a cave
 * ceiling), something far away (hills, mountains, rocks), trees or rocks nearer, the ground with
 * its own top (grass, fallen leaves, snow, sand, moss), ponds, planks, flags, snails and, at the
 * end of each stage, a little cottage. A tile is [TILE_DOTS] dots; the view always shows the
 * whole height of the scene and follows the cat sideways. Everything is drawn on the dot grid.
 */

private const val TILE_DOTS = 12

/** Where the scene is on the screen and which part of the stage it shows, for drawing and for touches alike. */
class PlatformsView(val left: Float, val top: Float, val dot: Float, val width: Float, var cameraX: Float = 0f, var cameraY: Float = 0f) {
    val tile get() = dot * TILE_DOTS
    val height get() = tile * Platforms.ROWS
    /** Tiles across the view. */
    val span get() = width / tile

    /** Screen x of a stage x (in tiles). */
    fun x(tiles: Float) = left + (tiles - cameraX) * tile

    /** Screen y of a height (in tiles, from the bottom). */
    fun y(tiles: Float) = top + (Platforms.ROWS - (tiles - cameraY)) * tile

    fun all() = Rect(left, top, left + width, top + height)

    /** The cat's box on screen. */
    fun catRect(x: Float, y: Float) = Rect(x(x), y(y + Platforms.HEIGHT), x(x + Platforms.WIDTH), y(y))

    /** The columns [from, to) on screen, from their top down to the bottom. */
    fun columnsRect(from: Int, to: Int, top: Float) = Rect(x(from.toFloat()), y(top), x(to.toFloat()), y(0f))

    /** Screen x of a place on the stage given in whole dots. */
    fun dotX(dots: Int) = left + (dots - cameraX * TILE_DOTS) * dot

    /** Screen y of a height on the stage given in whole dots from the bottom. */
    fun dotY(dots: Int) = top + (Platforms.ROWS * TILE_DOTS - (dots - cameraY * TILE_DOTS)) * dot

    /**
     * Keeps the cat a little left of the middle, never showing past either end of the stage; on a
     * mountain the view also follows it upwards, a little below the middle.
     *
     * The view is worked out from the dot the cat is drawn on ([catDotX], [catDotY]), not from its
     * exact place: rounding the two separately made the cat jump a dot back and forth on the
     * screen while the view followed it.
     */
    fun follow(stage: Stage, tick: Float, pose: CatPose) {
        // Whole dots only, so the pixel art never shimmers between screen pixels.
        val most = floor(max(0f, stage.columns - span) * TILE_DOTS).toInt()
        val x = (catDotX(stage, tick, pose) - (span * 0.42f * TILE_DOTS).roundToInt()).coerceIn(0, most)
        cameraX = x / TILE_DOTS.toFloat()
        val y = (catDotY(pose) - (Platforms.ROWS * 0.4f * TILE_DOTS).roundToInt()).coerceIn(0, (stage.rows - Platforms.ROWS) * TILE_DOTS)
        cameraY = y / TILE_DOTS.toFloat()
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

/**
 * The dot of the stage the middle of the cat is drawn on. On a gliding plank it is counted from the
 * plank's own dot ([plankDot]): rounding the cat and the plank separately made them take turns
 * being a dot ahead, so the cat seemed to shake on the plank.
 */
internal fun catDotX(stage: Stage, tick: Float, pose: CatPose): Int {
    val middle = pose.x + Platforms.WIDTH / 2
    val l = stage.ledges.getOrNull(pose.riding)
    if (l == null || !l.moving) return floor(middle * TILE_DOTS + DOT_EPS).toInt()
    val lx = l.leftSmooth(tick)
    return plankDot(lx) + ((middle - lx) * TILE_DOTS).roundToInt()
}

/** The dot of the stage the left end of a plank at [lx] is drawn on. */
internal fun plankDot(lx: Float): Int = floor(lx * TILE_DOTS + DOT_EPS).toInt()

/** The dot of the stage the cat's feet are drawn on, from the bottom. */
internal fun catDotY(pose: CatPose): Int = floor(pose.y * TILE_DOTS + DOT_EPS).toInt()

/** Lets a place a hair short of a whole dot (a float that should be whole) count as that dot. */
private const val DOT_EPS = 0.001f

// ---------------------------------------------------------------------------------------------
// The cat (13 dots wide, facing right, seen from the side) and the snail (12 x 8 dots).
// ---------------------------------------------------------------------------------------------

private val catBody = listOf(
    ".......o...o.",
    "......ofo.ofo",
    "......offoffo",
    ".....offffffo",
    ".....offfwkfo",
    "oo...offfkkfo",
    "ofo..offffllp",
    ".of...offlllo",
    ".ofooooGGGGo.",
    "..offffffgGo.",
    "..offddffdfo.",
    "..offffffffo.",
    "..oflllllllo.",
)

private val catJumpRows = listOf(
    ".......o...o.",
    "......ofo.ofo",
    "o.....offoffo",
    "of...offffffo",
    ".of..offfwkfo",
    ".of..offfkkfo",
    "..of.offffllp",
    "..of..offlllo",
    "...oooGGGGGo.",
    "..offffffgGo.",
    ".offddffdffoo",
    "of.offffffo.o",
    "o..offllllo..",
    "...ofo...o...",
    "....o........",
)

private val catFallRows = listOf(
    ".......o...o.",
    "......ofo.ofo",
    "......offoffo",
    ".....offffffo",
    ".....offfwkfo",
    ".....offfkkfo",
    "oo...offffllp",
    "ofo...offlllo",
    ".ofooooGGGGo.",
    "..offffffgGo.",
    "o.offddffdfoo",
    "ofoffffffffoo",
    ".ooflllllllo.",
    "...o.o..o.o..",
    ".............",
)

/** The pictures of a cat in one coat: standing, its two steps, rising and falling. */
private class CatFrames(val idle: PixelArt, val stepA: PixelArt, val stepB: PixelArt, val jump: PixelArt, val fall: PixelArt)

/**
 * The coats, in the order of [Platforms.BREEDS]: orange (the cat every game starts with), black and
 * white, all black, tabby, white with grey stripes, three colors, a chubby one and a skinny one.
 * Each is the cat's palette over the same picture; the chubby cat is a dot wider and the skinny one
 * a dot narrower, and the three-colored one has orange patches.
 */
private val BREED_COLORS = listOf(
    "o=3A2418 f=F09A3E d=C46E24 l=FFE0B0 k=1E1A17 p=F48FB1 g=43A047 G=2E7D32 w=FFFFFF A=F09A3E",
    "o=111114 f=2B2B30 d=1E1E22 l=FFFFFF k=1E1A17 p=F48FB1 g=E53935 G=B71C1C w=FFFFFF A=2B2B30",
    "o=0C0C0E f=26262B d=34343A l=3A3A42 k=F2C14E p=8E6E78 g=FFB300 G=E08E00 w=FFFFFF A=26262B",
    "o=2E2418 f=A3825C d=5E4630 l=E8D8BC k=1E1A17 p=E58A9E g=1E88E5 G=1565C0 w=FFFFFF A=A3825C",
    "o=4A4A52 f=F4F4F6 d=9AA0A8 l=FFFFFF k=2F6B8F p=F48FB1 g=8E24AA G=6A1B9A w=FFFFFF A=F4F4F6",
    "o=3A2418 f=F7F2EA d=2B2B30 l=FFFFFF k=1E1A17 p=F48FB1 g=00897B G=00695C w=FFFFFF A=E8892E",
    "o=3E3F45 f=A7A9AE d=7C7F86 l=E6E7EA k=1E1A17 p=F48FB1 g=F4511E G=BF360C w=FFFFFF A=A7A9AE",
    "o=4A3520 f=E9C892 d=C9A060 l=FFF0D4 k=1E1A17 p=F48FB1 g=43A047 G=2E7D32 w=FFFFFF A=E9C892",
)

private const val CHUBBY = 6
private const val SKINNY = 7

/** [rows] made a dot wider (the chubby cat) or narrower (the skinny one) through the middle of the body. */
private fun reshape(rows: List<String>, breed: Int): List<String> = rows.mapIndexed { i, row ->
    val body = i in 8..12
    when (breed) {
        CHUBBY -> if (body) row.substring(0, 5) + row.substring(4) else row.substring(0, 4) + "." + row.substring(4)
        SKINNY -> {
            val at = if (body || row[4] == '.') 4 else (4 until row.length).firstOrNull { row[it] == '.' } ?: 4
            row.removeRange(at, at + 1)
        }
        else -> row
    }
}

/** The three-colored cat's orange patches: a few spots of its fur turned orange. */
private val PATCHES = listOf(3 to 7, 3 to 8, 4 to 7, 9 to 4, 9 to 5, 10 to 3, 11 to 8, 11 to 9, 12 to 9)

private fun patched(rows: List<String>, breed: Int): List<String> {
    if (breed != 5) return rows
    val out = rows.map { StringBuilder(it) }
    for ((r, c) in PATCHES) if (r < out.size && c < out[r].length && out[r][c] == 'f') out[r][c] = 'A'
    return out.map { it.toString() }
}

private val catFrames = HashMap<Int, CatFrames>()

private fun framesOf(breed: Int): CatFrames = synchronized(catFrames) {
    catFrames.getOrPut(breed) {
        val b = Math.floorMod(breed, BREED_COLORS.size)
        fun art(rows: List<String>) = pixelArt(BREED_COLORS[b], *patched(reshape(rows, b), b).toTypedArray())
        CatFrames(
            art(catBody + listOf("..ofo...ofo..", "..oo....oo...")),
            art(catBody + listOf("..ofo....ofo.", "..oo.....oo..")),
            art(catBody + listOf("...ofo.ofo...", "...oo..oo....")),
            art(catJumpRows),
            art(catFallRows),
        )
    }
}

/** The standing picture of a cat in coat [breed], for the choice of cat. */
fun DrawScope.drawPlatformsBreed(breed: Int, p: Palette) = drawFitted(framesOf(breed).idle.adaptedTo(p))

private const val SNAIL_COLORS = "o=4A3524 s=E8A85E S=9C5A2E b=D9C49A k=2B2622"

private val snailArt = listOf(
    pixelArt(SNAIL_COLORS, "...oooo...o.", "..osssSo.o..", ".osSSosSoo..", ".osoSSosobbo", ".osSoosSobko", "..osssSobbbo", ".obbbbbbbbbo", "..ooooooooo."),
    pixelArt(SNAIL_COLORS, "...oooo....o", "..osssSo..o.", ".osSSosSo.o.", ".osoSSosoobo", ".osSoosSobko", "..osssSobbbo", "obbbbbbbbbbo", ".oooooooooo."),
)

/** The splash of a cat falling into a pond, in four moments, its bottom row on the water. */
private val splashArt = listOf(
    pixelArt("W=FFFFFF w=A8D8F5", "................", "................", "................", "................", "................", ".......WW.......", "...W..wwww..W...", "....wwwWWwww....", "..wwwWWWWWWwww..", ".wwWWWWWWWWWWww."),
    pixelArt("W=FFFFFF w=A8D8F5", "................", ".W............W.", "...W..W..W..W...", "................", "....W......W....", "..W..w....w..W..", "....ww....ww....", "..www......www..", "wwww........wwww", "................"),
    pixelArt("W=FFFFFF w=A8D8F5", "................", "................", "................", "W..............W", "..W..........W..", "................", "...W........W...", "................", "www..wwwwww..www", "................"),
    pixelArt("w=A8D8F5", "................", "................", "................", "................", "................", "................", "................", "................", "..wwww....wwww..", "ww............ww"),
)

/** The feathers at the end of a toy wand. */
private val featherArt = pixelArt(
    "p=F06292 P=C2185B v=B39DDB V=7E57C2 y=FFD54F",
    "...yy...",
    "..pyyv..",
    ".ppPvVv.",
    "pPpPvVvV",
    "pPp..vVv",
    ".pP..Vv.",
    ".p....v.",
    "..p..v..",
)

/** The three power-ups: climbing paws (claws out), the double jump (little wings), the stomp (a soft toy hammer). */
private val powerArt = listOf(
    pixelArt(
        "k=5D3A2A A=F48FB1 f=F09A3E w=FFFFFF",
        ".w..w..w..",
        ".k..k..k..",
        "kAk.kAk.kA",
        "kAk.kAk.kA",
        ".k..k..k..",
        "...kkkk...",
        "..kAAAAk..",
        ".kAAAAAAk.",
        ".kAAAAAAk.",
        "..kkkkkk..",
    ),
    pixelArt(
        "k=5B6B8C W=FFFFFF w=CFE3F5",
        "kk......kk",
        "kWk....kWk",
        "kWWk..kWWk",
        "kwWWkkWWwk",
        ".kwWWWWwk.",
        "..kwWWwk..",
        "...kwwk...",
        "....kk....",
    ),
    pixelArt(
        "k=4A2E1F R=E53935 r=FF8A80 w=C08A52",
        ".kkkkkkkk.",
        "kRrRRRRRRk",
        "kRRRRRRRRk",
        ".kkkkkkkk.",
        "....kk....",
        "....ww....",
        "....ww....",
        "....ww....",
        "...kwwk...",
    ),
)

/** The cat's picture for a pose: rising, falling, or one of its steps while walking. */
private fun catArt(pose: CatPose, p: Palette): PixelArt {
    val f = framesOf(pose.breed)
    return when {
        pose.climbing || pose.holding -> f.jump
        pose.airborne && pose.rising -> f.jump
        pose.airborne -> f.fall
        !pose.moving -> f.idle
        (pose.walked / 4) % 4 == 1 -> f.stepA
        (pose.walked / 4) % 4 == 3 -> f.stepB
        else -> f.idle
    }.adaptedTo(p)
}

// ---------------------------------------------------------------------------------------------
// The sceneries.
// ---------------------------------------------------------------------------------------------

private enum class Far { HILLS, MOUNTAINS, MESAS, CAVE }
private enum class Fall { NONE, PETALS, LEAVES, SNOW, DRIPS }

/**
 * Everything that changes from one scenery to the next. Colors are given for the day and adapted
 * to the color mode by [sceneryFor].
 */
private class Scenery(
    val skyTop: Color, val skyBottom: Color,
    val far: Far, val farColor: Color, val farLight: Color,
    val trees: PixelArt?,
    val top: Color, val topDark: Color, val soil: Color, val soilDark: Color,
    val water: Color, val waterLight: Color,
    val plank: Color, val plankDark: Color,
    val flowers: List<Color>,
    val fall: Fall, val fallColor: Color,
    val sun: Boolean,
) {
    fun adapted(p: Palette): Scenery {
        fun a(c: Color) = PixelColors.adapt(c, p)
        return Scenery(
            a(skyTop), a(skyBottom), far, a(farColor), a(farLight), trees?.adaptedTo(p), a(top), a(topDark), a(soil), a(soilDark),
            a(water), a(waterLight), a(plank), a(plankDark), flowers.map { a(it) }, fall, a(fallColor), sun,
        )
    }
}

private val TREE_CHERRY = pixelArt(
    "o=5D3A2A t=7A4E36 p=F6B6CF P=E68AAE w=FFE4EF",
    "....pppppp....", "..ppwppppPpp..", ".pppppPpppwpp.", "ppPpppppPppppp", "pppwppPppppPpp", ".pppppppwpppp.", "..ppPpp.pppp..",
    "....ppottpp...", "......tt......", "......tt......", ".....ott......", "......tt......", ".....tttt.....",
)
private val TREE_ROUND = pixelArt(
    "t=6E4A2E g=5DA03A G=3F7F28 l=8CCB5E",
    "....gggggg....", "..gglggggGgg..", ".gglgggggggGg.", "gglggggGggggGg", "gggggGgggggggg", ".ggGggggggGgg.", "..ggggGgggg...",
    "....gg.tgg....", "......tt......", "......tt......", "......tt......", ".....tttt.....",
)
private val TREE_AUTUMN = pixelArt(
    "t=6E4A2E a=E8892E A=C2571F y=F2C14E",
    "....aaaaaa....", "..aayaaaaAaa..", ".aayaaaAaaaAa.", "aayaaaaAaayaAa", "aaaaAaaaaaaaaa", ".aaAaaayaaAaa.", "..aaaaAaaaa...",
    "....aa.taa....", "......tt......", "......tt......", "......tt......", ".....tttt.....",
)
private val TREE_PINE = pixelArt(
    "t=6E4A2E g=2F6B4F G=1F4F3A w=FFFFFF",
    "......ww......", ".....wgGw.....", "....wggGGw....", ".....gggG.....", "...wwggGGww...", "..wgggggGGGw..", "....ggggGG....",
    "..wwgggggGww..", ".wgggggggGGGw.", "wggggggggGGGGw", "......tt......", ".....tttt.....",
)
private val TREE_CACTUS = pixelArt(
    "g=4E9A4A G=377336 l=7CC26E",
    ".....gg.......", "....glgG......", "....glgG..gg..", ".gg.glgG.glgG.", "glgGglgG.glgG.", "glgGglgGgglgG.", "glggglgggggG..",
    ".gggglgGgGG...", "....glgG......", "....glgG......", "....glgG......", "....glgG......",
)
private val TREE_STALAGMITE = pixelArt(
    "s=5B5566 S=433E4D l=7D7690 c=7FE3E0",
    "......s.......", "......sl......", ".....Ssl......", ".....Ssl......", "....SSsll.....", "....Sssll..c..", "...SSsslll.cc.",
    "...SSssslll...", "..SSSssslll...", "..SSsssssll...", ".SSSsssssslll.", "SSSssssssssll.",
)

private fun rgb(hex: Long) = Color(hex or 0xFF000000)

private val SCENERIES = listOf(
    // Spring: pale sky, green hills, cherry trees in blossom, flowers, petals in the air.
    Scenery(
        rgb(0x9FD8F5), rgb(0xD7F0FA), Far.HILLS, rgb(0x9FD39A), rgb(0xB9E0B0), TREE_CHERRY,
        rgb(0x8BC34A), rgb(0x5E9B3A), rgb(0x9C6B45), rgb(0x6E4A30), rgb(0x4FA3E0), rgb(0xA8D8F5), rgb(0xB9824F), rgb(0x7A5230),
        listOf(rgb(0xFFF3D6), rgb(0xF48FB1), rgb(0xB39DDB), rgb(0xFFD54F)), Fall.PETALS, rgb(0xF8BBD0), true,
    ),
    // Summer: deep blue sky, bright hills, round green trees, sunflowers.
    Scenery(
        rgb(0x5BB8F0), rgb(0xA9DDF7), Far.HILLS, rgb(0x7CC46A), rgb(0x9AD687), TREE_ROUND,
        rgb(0x6DBB3C), rgb(0x4A8F2A), rgb(0xA87447), rgb(0x77502F), rgb(0x2F9BE0), rgb(0x9AD7F7), rgb(0xC08A52), rgb(0x80562F),
        listOf(rgb(0xFFD54F), rgb(0xFFB300), rgb(0xFFFFFF)), Fall.NONE, rgb(0xFFFFFF), true,
    ),
    // Autumn: warm sky, ochre hills, orange trees, fallen leaves drifting down.
    Scenery(
        rgb(0xF5C99A), rgb(0xFBE7CF), Far.HILLS, rgb(0xD9A35E), rgb(0xE8BC7E), TREE_AUTUMN,
        rgb(0xC8A24A), rgb(0x9A7A30), rgb(0x8E5E3B), rgb(0x5F3E27), rgb(0x4F93C7), rgb(0xA4CDE8), rgb(0xA8703F), rgb(0x6B4425),
        listOf(rgb(0xE8892E), rgb(0xC2571F), rgb(0xF2C14E)), Fall.LEAVES, rgb(0xE07A26), true,
    ),
    // Snow: grey-blue sky, white mountains, snowy pines, snow on the ground and in the air.
    Scenery(
        rgb(0xB7C9DA), rgb(0xE3ECF3), Far.MOUNTAINS, rgb(0x9DB0C4), rgb(0xF4F8FB), TREE_PINE,
        rgb(0xF4F8FB), rgb(0xC9D8E6), rgb(0x7F8C99), rgb(0x5C6773), rgb(0x7FB8DE), rgb(0xD6ECF8), rgb(0xCFE8F5), rgb(0x8FB5CC),
        listOf(rgb(0xD6ECF8), rgb(0xFFFFFF)), Fall.SNOW, rgb(0xFFFFFF), true,
    ),
    // Rocks: hazy desert sky, red rock tables far away, cactuses, sand on top of the rock.
    Scenery(
        rgb(0xF2D2A2), rgb(0xFAEBD2), Far.MESAS, rgb(0xC97B56), rgb(0xDE9B74), TREE_CACTUS,
        rgb(0xE2C27E), rgb(0xC09A58), rgb(0xB0603E), rgb(0x7E4029), rgb(0x4C9FC2), rgb(0xA9D6E6), rgb(0x9C8A78), rgb(0x6E5E50),
        listOf(rgb(0xE57373), rgb(0xFFD54F)), Fall.NONE, rgb(0xFFFFFF), true,
    ),
    // Cave: a dark ceiling with stalactites instead of a sky, stalagmites, moss, glowing crystals, drips.
    Scenery(
        rgb(0x2A2633), rgb(0x3D3747), Far.CAVE, rgb(0x4A4357), rgb(0x5E566D), TREE_STALAGMITE,
        rgb(0x6F9E5A), rgb(0x4E7840), rgb(0x5B5566), rgb(0x3E3948), rgb(0x2E6F8E), rgb(0x6FC3D9), rgb(0x7D7690), rgb(0x4A4357),
        listOf(rgb(0x7FE3E0), rgb(0xB39DDB), rgb(0xA5F2B0)), Fall.DRIPS, rgb(0x8FD8F0), false,
    ),
)

private val adaptedSceneries = HashMap<Triple<Int, Boolean, ColorMode>, Scenery>()

/** The scenery [theme] in the colors of [p], worked out once per color mode. */
private fun sceneryFor(theme: Int, p: Palette): Scenery {
    val base = SCENERIES[Math.floorMod(theme, SCENERIES.size)]
    if (!p.isDark && p.mode != ColorMode.HIGH_CONTRAST) return base
    return synchronized(adaptedSceneries) { adaptedSceneries.getOrPut(Triple(theme, p.isDark, p.mode)) { base.adapted(p) } }
}

// ---------------------------------------------------------------------------------------------
// The scene.
// ---------------------------------------------------------------------------------------------

private val FLAG_WAITING = Color(0xFFFFF3D6)
private val FLAG_REACHED = Color(0xFFE53935)
private val HEART = Color(0xFFE57373)

/** Everything [drawPlatforms] needs about how the cat looks right now. */
class CatPose(
    var x: Float = 0f,
    var y: Float = 0f,
    var facing: Int = 1,
    var airborne: Boolean = false,
    /** Going up (the jump picture) rather than down (the falling one). */
    var rising: Boolean = false,
    var moving: Boolean = false,
    var walked: Int = 0,
    var mishap: PlatformsEvent = PlatformsEvent.NONE,
    /** 0 to 1 through the fright or the cheer. */
    var progress: Float = 0f,
    var cheering: Boolean = false,
    /** The coat of the cat ([Platforms.BREEDS]). */
    var breed: Int = 0,
    var climbing: Boolean = false,
    /** The plank the cat stands on ([PlatformsRun.riding]), or -1. */
    var riding: Int = -1,
    /** The power-up the cat has ([PlatformsRun.power]), or -1, and the part of its time left (1 to 0). */
    var power: Int = -1,
    var powerLeft: Float = 0f,
    /** Holding on to a toy wand. */
    var holding: Boolean = false,
    /** Came in through the chimney: it waves from the window while cheering. */
    var secret: Boolean = false,
    /** Pickups taken and snails squashed since the last flag, and whether this stage's lost cat is found. */
    var taken: Set<Int> = emptySet(),
    var stomped: Set<Int> = emptySet(),
    var foundCat: Boolean = false,
)

/** Draws the whole scene at [tick] (snails, planks and ripples move with it), the flags up to [checkpoint] raised, with the cat as [pose] says. */
fun DrawScope.drawPlatforms(v: PlatformsView, stage: Stage, tick: Float, checkpoint: Int, pose: CatPose, p: Palette) {
    val c = PixelColors.of(p)
    val sc = sceneryFor(stage.theme, p)
    val d = v.dot
    clipRect(v.left, v.top, v.left + v.width, v.top + v.height) {
        drawBackdrop(v, sc, tick)
        val first = max(0, floor(v.cameraX).toInt() - 1)
        val last = min(stage.columns - 1, ceil(v.cameraX + v.span).toInt() + 1)
        for (col in first..last) drawColumn(v, stage, col, tick, sc, p)
        drawCottage(v, stage, c, p)
        for (l in stage.ledges) {
            val lx = l.leftSmooth(tick)
            if (lx + l.length >= first && lx <= last + 1) drawLedge(v, l, lx, stage.tall, sc, p)
        }
        // The start has a raised flag of its own: after a fright before the first flag, the cat comes back there.
        if (Platforms.START_COL in first..last) drawFlag(v, Platforms.START_COL, stage.groundAt(Platforms.START_COL), true, c, p)
        val reached = stage.flagIndex(checkpoint)
        for (i in stage.flags.indices) {
            val f = stage.flags[i]
            if (f in first..last) drawFlag(v, f, stage.flagTops[i], i <= reached, c, p)
        }
        for (w in stage.swings) if (w.pivotX + 6 >= first && w.pivotX - 6 <= last) drawSwing(v, w, tick, sc, p)
        for (i in stage.pickups.indices) {
            val pk = stage.pickups[i]
            if (i in pose.taken || (pk.kind == Platforms.LOST_CAT && pose.foundCat)) continue
            if (pk.x + 1 < first || pk.x > last + 1) continue
            drawPickup(v, pk, stage.lostBreed, tick, p)
        }
        for (k in stage.snails.indices) {
            if (k in pose.stomped) continue
            val s = stage.snails[k]
            val sx = s.xSmooth(tick)
            if (sx + 1 < v.cameraX || sx > v.cameraX + v.span + 1) continue
            val art = snailArt[((tick / 18f).toInt()) % 2].adaptedTo(p)
            art.draw(this, snap(v.x(sx + Platforms.SNAIL_LENGTH / 2) - art.width * d / 2, d), v.y(s.top.toFloat()) - art.height * d, d, flipX = !s.goingRight(tick))
        }
        if (pose.secret && pose.cheering) drawWindowCat(v, stage, pose, tick, p) else drawCat(v, stage, tick, pose, p)
        drawFalling(v, sc, tick)
    }
    if (p.strongOutlines) drawRect(c.outline, Offset(v.left, v.top), Size(v.width, v.height), style = Stroke(d))
}

/** [x] moved onto the dot grid of the scene. */
private fun snap(x: Float, d: Float) = floor(x / d) * d

/** The sky (or the cave), the far layer and the trees, each moving more slowly than the ground. */
private fun DrawScope.drawBackdrop(v: PlatformsView, sc: Scenery, tick: Float) {
    val d = v.dot
    // The sky in four bands, lighter towards the horizon.
    val band = v.height / 4
    for (k in 0 until 4) {
        drawRect(lerp(sc.skyTop, sc.skyBottom, k / 3f), Offset(v.left, v.top + k * band), Size(v.width, band + 1))
    }
    if (sc.sun) {
        val sx = v.left + v.width - 24 * d
        val sy = v.top + 6 * d
        val sun = lerp(sc.skyBottom, Color(0xFFFFE082), 0.9f)
        drawRect(sun, Offset(sx + 2 * d, sy), Size(10 * d, 14 * d))
        drawRect(sun, Offset(sx, sy + 2 * d), Size(14 * d, 10 * d))
        // Clouds drifting very slowly, far away.
        val cloud = lerp(sc.skyBottom, Color.White, 0.75f)
        val spread = 46f
        val drift = v.cameraX * 0.2f + tick * 0.004f
        val firstCloud = floor(drift / spread * TILE_DOTS).toInt() - 1
        for (k in firstCloud..firstCloud + (v.span / spread * TILE_DOTS).toInt() + 2) {
            val cx = snap(v.left + (k * spread - drift * TILE_DOTS) * d, d)
            val cy = v.top + (8 + Math.floorMod(k * 7, 13)) * d
            drawRect(cloud, Offset(cx, cy), Size(20 * d, 4 * d))
            drawRect(cloud, Offset(cx + 4 * d, cy - 3 * d), Size(10 * d, 3 * d))
            drawRect(cloud, Offset(cx + 2 * d, cy + 4 * d), Size(16 * d, 2 * d))
        }
    }
    // The far layer, at a third of the speed of the ground. It is drawn in columns two dots wide
    // that stay on the same stretches of the far land ([wx] always even), so the whole layer slides
    // a dot at a time instead of being sampled anew under fixed columns, which made it shimmer.
    val far = floor(v.cameraX * 0.33f * TILE_DOTS).toInt()
    val base = v.y(2.6f)
    val columns = (v.width / d).toInt() + 2
    var wx = far - Math.floorMod(far, 2)
    while (wx < far + columns) {
        val x = wx - far
        when (sc.far) {
            Far.HILLS -> {
                val h = (14f + 7f * sin(wx / 23f) + 4f * sin(wx / 9f + 1.3f)).roundToInt()
                drawRect(sc.farColor, Offset(v.left + x * d, base - h * d), Size(2 * d, v.top + v.height - base + h * d))
                drawRect(sc.farLight, Offset(v.left + x * d, base - h * d), Size(2 * d, d))
            }
            Far.MOUNTAINS -> {
                val m = Math.floorMod(wx, 60)
                val peak = 26 + Math.floorMod(wx / 60 * 13, 12)
                val h = (peak - kotlin.math.abs(m - 30) * peak / 30f).roundToInt().coerceAtLeast(4)
                drawRect(sc.farColor, Offset(v.left + x * d, base - h * d), Size(2 * d, v.top + v.height - base + h * d))
                // Snow on the peaks.
                if (h > peak - 8) drawRect(sc.farLight, Offset(v.left + x * d, base - h * d), Size(2 * d, (h - peak + 9) * d))
            }
            Far.MESAS -> {
                val seg = Math.floorMod(wx / 34 * 7919, 5)
                val h = when (seg) { 0 -> 8; 1 -> 22; 2 -> 14; 3 -> 26; else -> 10 }
                drawRect(sc.farColor, Offset(v.left + x * d, base - h * d), Size(2 * d, v.top + v.height - base + h * d))
                drawRect(sc.farLight, Offset(v.left + x * d, base - h * d), Size(2 * d, 2 * d))
                if (Math.floorMod(wx, 34) < 2) drawRect(sc.farLight, Offset(v.left + x * d, base - h * d), Size(2 * d, h * d))
            }
            Far.CAVE -> {
                // Stalactites hanging from the ceiling and a rough back wall.
                val m = Math.floorMod(wx, 22)
                val len = if (m < 9) (9 - kotlin.math.abs(m - 4) * 2) * (1 + Math.floorMod(wx / 22, 3)) else 0
                drawRect(sc.farColor, Offset(v.left + x * d, v.top), Size(2 * d, (5 + len) * d))
                val wall = (10 + 4 * sin(wx / 7f) + 3 * sin(wx / 3f)).roundToInt()
                drawRect(sc.farColor, Offset(v.left + x * d, base - wall * d), Size(2 * d, v.top + v.height - base + wall * d))
                if (Math.floorMod(wx / 2, 49) == 0) drawRect(sc.flowers[0], Offset(v.left + x * d, base - (wall + 6) * d), Size(d, d))
            }
        }
        wx += 2
    }
    // Trees (or cactuses, or stalagmites) between the far layer and the ground, at half its speed.
    val tree = sc.trees ?: return
    val gap = 3.4f
    val mid = v.cameraX * 0.55f
    // The whole row moves by whole dots together: each tree has a fixed dot of its own, so two
    // trees never shift a dot against each other while the view scrolls.
    val midDots = floor(mid * TILE_DOTS).toInt()
    val firstTree = floor(mid / gap).toInt() - 1
    for (k in firstTree..firstTree + (v.span / gap).toInt() + 3) {
        if (Math.floorMod(k * 37, 5) == 0) continue
        val treeDots = floor((k * gap + Math.floorMod(k * 13, 7) * 0.2f) * TILE_DOTS).toInt()
        val tx = snap(v.left + (treeDots - midDots) * d, d)
        tree.draw(this, tx, v.y(2.6f) - tree.height * d, d)
    }
}

/** Petals, leaves, snowflakes or drips falling slowly over the whole scene. */
private fun DrawScope.drawFalling(v: PlatformsView, sc: Scenery, tick: Float) {
    if (sc.fall == Fall.NONE) return
    val d = v.dot
    val wDots = max(1, (v.width / d).toInt())
    val hDots = (v.height / d).toInt()
    val count = if (sc.fall == Fall.DRIPS) 8 else 22
    for (k in 0 until count) {
        val speed = 0.12f + (k % 5) * 0.03f
        val fall = (tick * speed + k * 53) % (hDots + 10)
        val sway = when (sc.fall) {
            Fall.SNOW -> sin((tick + k * 40) / 30f) * 3
            Fall.PETALS, Fall.LEAVES -> sin((tick + k * 40) / 22f) * 5 + fall * 0.4f
            else -> 0f
        }
        // Spread across the width by the golden ratio, so no width lines them up in one column.
        val x = Math.floorMod(((k * 0.618034f) % 1f * wDots).toInt() + sway.toInt() - (v.cameraX * TILE_DOTS).toInt(), wDots)
        val y = fall.toInt() - 5
        val size = when (sc.fall) {
            Fall.LEAVES -> Size(2 * d, d)
            Fall.DRIPS -> Size(d, 2 * d)
            else -> Size(d, d)
        }
        drawRect(sc.fallColor, Offset(v.left + x * d, v.top + y * d), size)
    }
}

private fun DrawScope.drawColumn(v: PlatformsView, stage: Stage, col: Int, tick: Float, sc: Scenery, p: Palette) {
    val d = v.dot
    val h = stage.ground[col]
    val left = v.x(col.toFloat())
    val bottom = v.y(0f)
    if (h == 0) {
        // A pond: water up to a little below the ground, ripples drifting.
        val surface = v.y(0.45f)
        drawRect(sc.water, Offset(left, surface), Size(v.tile, bottom - surface))
        val shift = ((tick / 12f).toInt() + col * 5) % TILE_DOTS
        drawRect(sc.waterLight, Offset(left + shift * d, surface + 2 * d), Size(3 * d, d))
        drawRect(sc.waterLight, Offset(left + ((shift + 6) % TILE_DOTS) * d, surface + 5 * d), Size(2 * d, d))
        drawRect(sc.waterLight, Offset(left, surface), Size(v.tile, d))
        return
    }
    val top = v.y(h.toFloat())
    // The body of the ground with little stones, then its top.
    drawRect(sc.soil, Offset(left, top), Size(v.tile, bottom - top))
    for (row in 0 until h) {
        val hash = (col * 31 + row * 17) % 13
        val y = v.y(row + 1f)
        drawRect(sc.soilDark, Offset(left + (hash % 9 + 1) * d, y + (hash % 5 + 4) * d), Size(2 * d, d))
        drawRect(sc.soilDark, Offset(left + ((hash + 5) % 10) * d, y + ((hash + 3) % 6 + 2) * d), Size(d, d))
    }
    drawRect(sc.top, Offset(left, top), Size(v.tile, 4 * d))
    drawRect(sc.topDark, Offset(left, top + 4 * d), Size(v.tile, d))
    val hash = (col * 29) % 11
    drawRect(sc.topDark, Offset(left + (hash % 8 + 2) * d, top - d), Size(d, 2 * d))
    drawRect(sc.topDark, Offset(left + ((hash + 5) % 9 + 1) * d, top - d), Size(d, d))
    if (hash % 3 == 0) {
        // A flower (or a leaf, a crystal, a pebble) on top, in the scenery's colors.
        val f = sc.flowers[col % sc.flowers.size]
        val fx = left + (hash % 7 + 3) * d
        drawRect(sc.topDark, Offset(fx, top - 2 * d), Size(d, 2 * d))
        drawRect(f, Offset(fx - d, top - 4 * d), Size(3 * d, d))
        drawRect(f, Offset(fx, top - 5 * d), Size(d, 3 * d))
    }
    // A darker edge where the ground drops beside it.
    if (col > 0 && stage.ground[col - 1] < h) {
        val from = v.y(min(h, stage.ground[col - 1]).toFloat())
        drawRect(sc.soilDark, Offset(left, top), Size(d, from - top))
    }
    if (col < stage.columns - 1 && stage.ground[col + 1] < h) {
        val to = v.y(min(h, stage.ground[col + 1]).toFloat())
        drawRect(sc.soilDark, Offset(left + v.tile - d, top), Size(d, to - top))
    }
    if (p.mode == ColorMode.HIGH_CONTRAST) drawRect(PixelColors.of(p).outline, Offset(left, top), Size(v.tile, d))
}

/** A plank whose left end is at [lx]: still ones hang from ropes, gliding ones have little wheels on a rail. */
private fun DrawScope.drawLedge(v: PlatformsView, l: Ledge, lx: Float, tall: Boolean, sc: Scenery, p: Palette) {
    val d = v.dot
    val left = v.dotX(plankDot(lx))
    val top = v.y(l.top.toFloat())
    val w = l.length * v.tile
    if (l.moving) {
        // The rail it glides along, from one bank to the other.
        drawRect(sc.plankDark, Offset(v.x(l.col.toFloat()), top + 6 * d), Size((l.length + l.travel) * v.tile, d))
    } else if (!tall) {
        drawRect(sc.waterLight, Offset(left + 2 * d, v.top), Size(d, top - v.top))
        drawRect(sc.waterLight, Offset(left + w - 3 * d, v.top), Size(d, top - v.top))
    } else {
        // On a mountain the planks rest on pegs driven into the rock.
        drawRect(sc.plankDark, Offset(left + 3 * d, top + 5 * d), Size(2 * d, 3 * d))
        drawRect(sc.plankDark, Offset(left + w - 5 * d, top + 5 * d), Size(2 * d, 3 * d))
    }
    drawRect(sc.plankDark, Offset(left, top), Size(w, 5 * d))
    drawRect(sc.plank, Offset(left + d, top + d), Size(w - 2 * d, 3 * d))
    for (k in 0 until l.length) {
        val x = left + k * v.tile
        if (k > 0) drawRect(sc.plankDark, Offset(x, top), Size(d, 5 * d))
        drawRect(sc.plankDark, Offset(x + 2 * d, top + 2 * d), Size(d, d))
        drawRect(sc.plankDark, Offset(x + v.tile - 3 * d, top + 2 * d), Size(d, d))
    }
    if (l.moving) {
        // Two little wheels under it, and arrows both ways so it reads as moving without color.
        drawRect(sc.plankDark, Offset(left + 2 * d, top + 5 * d), Size(3 * d, 2 * d))
        drawRect(sc.plankDark, Offset(left + w - 5 * d, top + 5 * d), Size(3 * d, 2 * d))
        val mid = left + w / 2
        drawRect(sc.plankDark, Offset(mid - 4 * d, top + 2 * d), Size(8 * d, d))
        drawRect(sc.plankDark, Offset(mid - 3 * d, top + d), Size(d, 3 * d))
        drawRect(sc.plankDark, Offset(mid + 2 * d, top + d), Size(d, 3 * d))
    }
    if (p.mode == ColorMode.HIGH_CONTRAST) drawRect(PixelColors.of(p).outline, Offset(left, top), Size(w, 5 * d), style = Stroke(d))
}

/** A flag on its pole; raised and red with a star once the cat reached it, cream and folded before. */
private fun DrawScope.drawFlag(v: PlatformsView, col: Int, ground: Int, reached: Boolean, c: PixelColors, p: Palette) {
    val d = v.dot
    val x = v.x(col.toFloat()) + 5 * d
    val foot = v.y(ground.toFloat())
    val top = foot - 22 * d
    drawRect(c.stoneDark, Offset(x - d, foot - 2 * d), Size(4 * d, 2 * d))
    drawRect(c.cream, Offset(x, top), Size(2 * d, 22 * d))
    drawRect(c.sun, Offset(x - d, top - 2 * d), Size(4 * d, 2 * d))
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

/** The cottage at the end of the stage, its door at the goal column; with snow on its roof in the snow scenery. */
private fun DrawScope.drawCottage(v: PlatformsView, stage: Stage, c: PixelColors, p: Palette) {
    val d = v.dot
    val ground = stage.goalTop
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
    for (k in 0 until 2) {
        val wx = if (k == 0) left + 3 * d else left + w - 10 * d
        drawRect(c.woodDark, Offset(wx, wallTop + 5 * d), Size(7 * d, 7 * d))
        drawRect(PixelColors.adapt(Color(0xFFFFE082), p), Offset(wx + d, wallTop + 6 * d), Size(5 * d, 5 * d))
        drawRect(c.woodDark, Offset(wx + 3 * d, wallTop + 6 * d), Size(d, 5 * d))
    }
    // A roof in steps, with a chimney.
    val snowy = stage.theme == Platforms.SNOW
    for (k in 0 until 9) {
        val y = wallTop - (k + 1) * 2 * d
        drawRect(c.roof, Offset(left - 3 * d + k * 2 * d, y), Size(w + 6 * d - k * 4 * d, 2 * d))
        if (snowy) drawRect(c.cream, Offset(left - 3 * d + k * 2 * d, y), Size(2 * d, d))
    }
    if (snowy) drawRect(c.cream, Offset(left + 13 * d, wallTop - 20 * d), Size(10 * d, 2 * d))
    // The chimney, wide enough for a cat to drop into.
    drawRect(c.stoneDark, Offset(left + 26 * d, wallTop - 16 * d), Size(5 * d, 10 * d))
    drawRect(c.outline.copy(alpha = 0.6f), Offset(left + 27 * d, wallTop - 16 * d), Size(3 * d, d))
    if (p.mode == ColorMode.HIGH_CONTRAST) drawRect(c.outline, Offset(left, wallTop), Size(w, 22 * d), style = Stroke(d))
}

private fun DrawScope.drawCat(v: PlatformsView, stage: Stage, tick: Float, pose: CatPose, p: Palette) {
    val d = v.dot
    val art = catArt(pose, p)
    // The body is centered on the cat's box; the tail sticks out behind.
    val w = art.width * d
    val cx = v.dotX(catDotX(stage, tick, pose))
    val left = cx - ceil(art.width * (if (pose.facing >= 0) 0.6f else 0.4f)) * d
    val feet = v.dotY(catDotY(pose))
    val top = feet - art.height * d
    when (pose.mishap) {
        PlatformsEvent.SPLASH -> {
            // The cat sinks into the water dot by dot, behind a pixel splash that rises and settles.
            val surface = v.y(0.45f)
            val sinkDots = (pose.progress * art.height * 0.9f).roundToInt()
            clipRect(left - v.tile, v.top, left + w + v.tile, surface) {
                art.draw(this, left, surface - art.height * d + sinkDots * d, d, flipX = pose.facing < 0)
            }
            val splash = splashArt[min(splashArt.lastIndex, (pose.progress * splashArt.size).toInt())].adaptedTo(p)
            splash.draw(this, snap(cx - splash.width * d / 2, d), surface - (splash.height - 1) * d, d)
        }
        PlatformsEvent.BUMP -> {
            // A little shake, a dot at a time, and stars going round its head.
            val shake = (sin(pose.progress * 6 * PI)).roundToInt() * d
            art.draw(this, left + shake, top, d, flipX = pose.facing < 0)
            for (k in 0 until 3) {
                val a = 2 * PI * (k / 3.0 + pose.progress)
                val sx = snap(cx + cos(a).toFloat() * v.tile * 0.45f, d)
                val sy = snap(top - d + sin(a).toFloat() * v.tile * 0.12f, d)
                drawStar(Offset(sx, sy), d, PixelColors.of(p).sun)
            }
        }
        else -> {
            if (pose.airborne) {
                // The shadow stays on whatever is below, smaller the higher the cat is.
                // Over a pond it falls on the water.
                val below = Platforms.surfaceUnder(stage, pose.x, pose.y, tick.toInt()).let { if (it < 0f) 0.45f else it }
                val dots = (11 - (pose.y - below) * 1.5f).roundToInt().coerceIn(5, 11)
                val sy = snap(v.y(below), d) - d
                drawRect(Color.Black.copy(alpha = 0.3f), Offset(snap(cx - dots * d / 2, d), sy), Size(dots * d, d))
                drawRect(Color.Black.copy(alpha = 0.3f), Offset(snap(cx - (dots - 2) * d / 2, d), sy - d), Size((dots - 2) * d, d))
            }
            if (pose.climbing) {
                // Holding on to a wall: tilted 45 degrees, nose up and paws on the wall, as if jumping up it.
                rotate(-CLIMB_TILT * pose.facing, Offset(left + w / 2, top + art.height * d / 2)) {
                    art.draw(this, left - CLIMB_SHIFT * d * pose.facing, top, d, flipX = pose.facing < 0)
                }
            } else {
                art.draw(this, left, top, d, flipX = pose.facing < 0)
            }
            drawPowerBadge(v, cx, top, feet, pose, p)
            if (pose.cheering) {
                for (k in 0 until 3) {
                    val t = ((pose.progress + k / 3f) % 1f)
                    drawHeart(Offset(snap(cx - v.tile * 0.5f + v.tile * 0.4f * k, d), snap(top - t * v.tile * 0.9f, d)), d, PixelColors.adapt(HEART, p).copy(alpha = 1f - t))
                }
            }
        }
    }
}

/** A toy wand: a branch with leaves, a string hanging from it and a tuft of feathers at its end. */
private fun DrawScope.drawSwing(v: PlatformsView, w: Swing, tick: Float, sc: Scenery, p: Palette) {
    val d = v.dot
    val px = v.x(w.pivotX)
    val py = v.y(w.pivotY)
    // The branch it hangs from, reaching in from above.
    drawRect(sc.plankDark, Offset(snap(px - 2.2f * v.tile, d), snap(py - 2 * d, d)), Size(4.4f * v.tile, 3 * d))
    drawRect(sc.plank, Offset(snap(px - 2.2f * v.tile, d), snap(py - 2 * d, d)), Size(4.4f * v.tile, d))
    for (k in -2..2) drawRect(sc.flowers[Math.floorMod(k, sc.flowers.size)], Offset(snap(px + k * v.tile * 0.9f, d), snap(py - 4 * d, d)), Size(3 * d, 2 * d))
    // The string, dot by dot.
    val tx = v.x(w.tipX(tick))
    val ty = v.y(w.tipY(tick))
    val steps = (kotlin.math.hypot(tx - px, ty - py) / d).toInt().coerceAtLeast(1)
    val string = PixelColors.adapt(Color(0xFFFFF3D6), p)
    for (k in 0..steps) {
        val f = k / steps.toFloat()
        drawRect(string, Offset(snap(px + (tx - px) * f, d), snap(py + (ty - py) * f, d)), Size(d, d))
    }
    val art = featherArt.adaptedTo(p)
    art.draw(this, snap(tx - art.width * d / 2, d), snap(ty, d), d)
}

/** A power-up floating over the ground in a soft bubble, or a lost cat sitting and waiting with a heart over its head. */
private fun DrawScope.drawPickup(v: PlatformsView, pk: Pickup, breed: Int, tick: Float, p: Palette) {
    val d = v.dot
    val bob = if (((tick / 20f).toInt()) % 2 == 0) 0f else d
    val cx = v.x(pk.x + Platforms.PICKUP_SIZE / 2)
    val foot = v.y(pk.top.toFloat())
    if (pk.kind == Platforms.LOST_CAT) {
        val art = framesOf(breed.coerceAtLeast(1)).idle.adaptedTo(p)
        art.draw(this, snap(cx - art.width * d / 2, d), foot - art.height * d, d, flipX = true)
        drawHeart(Offset(snap(cx - 3 * d, d), snap(foot - art.height * d - 8 * d - bob, d)), d, PixelColors.adapt(HEART, p))
        return
    }
    val art = powerArt[pk.kind].adaptedTo(p)
    val top = snap(foot - (art.height + 4) * d - bob, d)
    val ring = PixelColors.adapt(Color(0xFFFFF3D6), p).copy(alpha = 0.55f)
    drawRect(ring, Offset(snap(cx - (art.width / 2 + 1) * d, d), top - d), Size((art.width + 2) * d, (art.height + 2) * d))
    art.draw(this, snap(cx - art.width * d / 2, d), top, d)
}

/**
 * The power-up the cat has, right over its head where the eyes already are (under its feet when
 * there's no room above): its picture and a bar for the time it has left, on a soft plate like the
 * bubble the power-up floated in. The bar gets shorter a dot at a time; its length, not its color,
 * tells the time.
 */
private fun DrawScope.drawPowerBadge(v: PlatformsView, cx: Float, catTop: Float, catFeet: Float, pose: CatPose, p: Palette) {
    if (pose.power !in powerArt.indices) return
    val d = v.dot
    val c = PixelColors.of(p)
    val art = powerArt[pose.power].adaptedTo(p)
    val wide = art.width + BADGE_GAP + BADGE_BAR
    val left = (cx - wide / 2 * d).coerceIn(v.left + 2 * d, v.left + v.width - (wide + 2) * d)
    // Over the head; when the cat is near the top of the scene, under its feet instead, so it never covers the cat.
    val over = catTop - (art.height + 3) * d
    val top = if (over >= v.top + 2 * d) over else catFeet + 3 * d
    drawRect(PixelColors.adapt(Color(0xFFFFF3D6), p).copy(alpha = 0.7f), Offset(left - d, top - d), Size((wide + 2) * d, (art.height + 2) * d))
    art.draw(this, left, top, d)
    // The bar: an outline, a dim track and the time left, in whole dots.
    val bx = left + (art.width + BADGE_GAP) * d
    val by = top + (art.height - 4) / 2 * d
    drawRect(c.outline, Offset(bx, by), Size(BADGE_BAR * d, 4 * d))
    drawRect(Color.Black.copy(alpha = 0.35f), Offset(bx + d, by + d), Size((BADGE_BAR - 2) * d, 2 * d))
    val dots = ceil(pose.powerLeft.coerceIn(0f, 1f) * (BADGE_BAR - 2)).toInt()
    if (dots > 0) drawRect(p.primary, Offset(bx + d, by + d), Size(dots * d, 2 * d))
}

/** How far the cat leans back while holding on to a wall (degrees), and how many dots it keeps off it. */
private const val CLIMB_TILT = 45f
private const val CLIMB_SHIFT = 2

/** The gap between the power-up's picture and its bar, and the bar's length with its outline, in dots. */
private const val BADGE_GAP = 2
private const val BADGE_BAR = 16

/** A power-up's picture on its own, filling the drawing area, for the panel at the top. */
fun DrawScope.drawPlatformsPower(kind: Int, p: Palette) = drawFitted(powerArt[kind].adaptedTo(p))

/** After the chimney: the cottage window lights up and the cat looks out of it, then hearts rise. */
private fun DrawScope.drawWindowCat(v: PlatformsView, stage: Stage, pose: CatPose, tick: Float, p: Palette) {
    val d = v.dot
    val doorX = v.x(stage.goal.toFloat())
    val left = doorX - 12 * d
    val wallTop = v.y(stage.goalTop.toFloat()) - 22 * d
    val wx = left + 3 * d
    val face = framesOf(pose.breed).idle.adaptedTo(p)
    // Only the head, from the ears down to the chin, inside the window.
    clipRect(wx + d, wallTop + 6 * d, wx + 6 * d, wallTop + 11 * d) {
        face.draw(this, wx - 6 * d, wallTop + 5 * d, d)
    }
    for (k in 0 until 3) {
        val t = (pose.progress + k / 3f) % 1f
        drawHeart(Offset(snap(wx + k * 4 * d, d), snap(wallTop - t * v.tile * 1.2f, d)), d, PixelColors.adapt(HEART, p).copy(alpha = 1f - t))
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
    val stage = Stage(ground, emptyList(), listOf(Snail(6.1f, 6.1f, 3, 0)), intArrayOf(1), 30, Platforms.SPRING)
    with(scope) {
        // Six tiles of the scene, cut to the height that matters, centered in any proportion.
        val side = min(size.width, size.height)
        val dot = side / (6 * TILE_DOTS)
        val v = PlatformsView((size.width - side) / 2, (size.height - side) / 2 - 3 * TILE_DOTS * dot, dot, side, cameraX = 0.6f)
        clipRect((size.width - side) / 2, (size.height - side) / 2, (size.width + side) / 2, (size.height + side) / 2) {
            drawPlatforms(v, stage, 0f, 1, CatPose(x = 3.2f, y = 3.4f, airborne = true, rising = true), p)
        }
    }
}
