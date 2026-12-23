package io.github.fershibli.megagames.games.aquarium

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import io.github.fershibli.megagames.ui.art.PixelArt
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

/* Pixel art of the aquarium, drawn with the shared engine in ui/art/PixelArt.kt. */

private fun art(spec: String, vararg rows: String) = pixelArt(rows.toList(), palette(spec))

/** Every picture of the aquarium in its day colors. Fish face right; flipped, they swim left. */
object AquariumPics {
    val goldfish = art(
        "o=7A3A10 a=F28C28 b=FFC46B w=FFFFFF e=1E1E1E f=E8641E",
        ".....ooo.....",
        "ff..oaaaoo...",
        "fffoaabbaaoo.",
        "ffoaaabbaaweo",
        "ffoaaaaaaaaao",
        "fffoaaaaaaoo.",
        "ff..oaaaoo...",
        ".....ooo.....",
    )
    val guppy = art(
        "o=4A5A2A b=D6EAA8 t=3D7BE0 s=B05FE0 w=FFFFFF e=1E1E1E",
        "tt......oooo..",
        "ttt...oobbbbo.",
        "tsttoobbbbbweo",
        "tstttbbbbbbbbo",
        "tsttoobbbbbbo.",
        "ttt...oooooo..",
        "tt............",
    )
    val neon = art(
        "o=2A3A4A n=2EC4F0 s=D8E4EC r=E8473F f=B8C8D0 w=FFFFFF e=1E1E1E",
        ".....oooooo..",
        "f..oonnnnnnoo",
        "ffosssssssweo",
        "f..oorrrrrroo",
        ".....oooooo..",
    )
    val angel = art(
        "o=5A5040 a=F0EAD0 b=3A3A3A f=C8C0A0 w=FFFFFF e=1E1E1E",
        "......o.....",
        ".....oo.....",
        "....oaao....",
        "...oaabao...",
        "..oaabaaao..",
        "foaabaaaweo.",
        "ffaabaaaaaao",
        "foaabaaaaao.",
        "..oaabaaao..",
        "...oaabao...",
        "....oaao....",
        ".....oo.....",
        "......o.....",
    )
    val clown = art(
        "o=1E1E1E c=F2701E w=FFFFFF f=C8501A e=1E1E1E",
        "......oooo....",
        "ff...owcccwo..",
        "fffoowccccwcoo",
        "ffoowcccccwceo",
        "ffoowcccccwcco",
        "fffoowccccwcoo",
        "ff...owcccwo..",
        "......oooo....",
    )
    val puffer = art(
        "o=6A4A10 y=F2C230 s=B07A20 c=FFF0C0 f=E0A020 w=FFFFFF e=1E1E1E",
        "....oooo....",
        "..ooyyyyoo..",
        ".oyysyyysyo.",
        "foyyyyyywyeo",
        "ffyysyyyyyyo",
        "foyyyyysyyyo",
        ".oyyccccccyo",
        "..occccccco.",
        "....oooooo..",
    )

    val plant = art(
        "g=3E8A3A l=7CC46A d=8A8270",
        "....g....",
        "...gl..g.",
        "..gl..gl.",
        "..g..gl..",
        ".gl.gl...",
        ".g..g..g.",
        "gl.gl.gl.",
        "g..g..g..",
        "g.gl.gl..",
        ".gg..g...",
        "..g.gl...",
        "..ggg....",
        "...gl....",
        "...g.....",
        "...g.....",
        "..dgd....",
        ".ddddd...",
    )
    val rocks = art(
        "s=B8B2A7 d=857E73 o=4A4440",
        "....oooo........",
        "..oossssoo..ooo.",
        ".osssssddsooosso",
        "ossdssssssosssso",
        "osssssdssssosdso",
        "oddsssssddsossso",
        "oooooooooooooooo",
    )
    val shell = art(
        "p=F7A1B5 l=FFD6E0 o=B0506A",
        "...ooo...",
        ".oopppoo.",
        "opplplppo",
        "oplplplpo",
        "opplplppo",
        ".oopppoo.",
        "...ooo...",
    )
    val coral = art(
        "c=FF7F6A d=C25440",
        ".c....c...c..",
        ".cc..cc..cc..",
        "..c..c..cc...",
        "..cc.c.cc..c.",
        "...ccccc..cc.",
        ".c...cc..cc..",
        ".cc..ccccc...",
        "..cc.cc......",
        "...cccc......",
        ".....cc......",
        ".....cc......",
        "....dccd.....",
        "...dddddd....",
    )
    val chest = art(
        "b=B9824F o=5A3A20 y=FFD54F w=FFFFFF",
        "...w..y...w...",
        "..oooooooooo..",
        ".obbbbbbbbbbo.",
        "obbbbbbbbbbbbo",
        "oyyyyyyyyyyyyo",
        "obbbbbyybbbbbo",
        "obbbbbyybbbbbo",
        "obbbbbbbbbbbbo",
        "oyyyyyyyyyyyyo",
        "obbbbbbbbbbbbo",
        "oooooooooooooo",
    )
    val castle = art(
        "s=C8C0B0 t=8A8270 o=4A4440 d=2A3A5A r=E8473F",
        "...r........r...",
        "...rr.......rr..",
        "...o........o...",
        ".s.s.s....s.s.s.",
        ".sssss....sssss.",
        ".ssdss....ssdss.",
        ".ssdss....ssdss.",
        ".ssssss.s.sssss.",
        ".ssssssssssssss.",
        ".ssssssssssssss.",
        ".ssdssssssssdss.",
        ".ssdssssssssdss.",
        ".ssssssssssssss.",
        ".ssssssoossssss.",
        ".sssssoddosssss.",
        ".sssssoddosssss.",
        ".sssssoddosssss.",
        ".tttttoddottttt.",
        "tttttttttttttttt",
    )

    val sponge = art(
        "y=FFD54F g=8BC34A o=8A6A10",
        "oooooooo",
        "oggggggo",
        "oyyyyyyo",
        "oyyyyyyo",
        "oyyyyyyo",
        "oooooooo",
    )
    val food = art(
        "o=5A3A20 r=E8473F w=FFF3D6 y=F2A33A",
        "..y..r..",
        "...y....",
        ".oooooo.",
        "orrrrrro",
        "owwwwwwo",
        "owyrywwo",
        "owwwwwwo",
        "orrrrrro",
        ".oooooo.",
    )
    val pearl = art(
        "o=8A8098 w=FFFFFF l=EDE6F5 p=C8C0D8",
        ".oooo.",
        "owwllo",
        "owllpo",
        "ollppo",
        "oppppo",
        ".oooo.",
    )
    val algae = art(
        "g=6E9A3A l=9CC25A",
        ".gg..",
        "glgg.",
        ".gglg",
        "..gg.",
    )
    val bubble = art(
        "b=A8D8F5 w=FFFFFF l=DFF4FF",
        ".bb.",
        "bwlb",
        "bllb",
        ".bb.",
    )

    fun fish(kind: FishKind): PixelArt = when (kind) {
        FishKind.GOLDFISH -> goldfish
        FishKind.GUPPY -> guppy
        FishKind.NEON -> neon
        FishKind.ANGEL -> angel
        FishKind.CLOWN -> clown
        FishKind.PUFFER -> puffer
    }

    fun decoration(decoration: Decoration): PixelArt = when (decoration) {
        Decoration.PLANT -> plant
        Decoration.ROCKS -> rocks
        Decoration.SHELL -> shell
        Decoration.CORAL -> coral
        Decoration.CHEST -> chest
        Decoration.CASTLE -> castle
    }
}

/** Where each decoration stands on the sand, as a share of the tank's width (its center). */
internal fun decorationX(decoration: Decoration): Float = when (decoration) {
    Decoration.PLANT -> 0.08f
    Decoration.ROCKS -> 0.25f
    Decoration.SHELL -> 0.42f
    Decoration.CHEST -> 0.57f
    Decoration.CORAL -> 0.73f
    Decoration.CASTLE -> 0.87f
}

/**
 * The pictures and colors of the aquarium adapted to one [Palette] (night in dark mode, stronger in
 * high contrast), made once when the palette changes so drawing a frame creates nothing.
 */
class AquariumLook(p: Palette) {
    val fish: Array<PixelArt> = Array(FishKind.entries.size) { AquariumPics.fish(FishKind.entries[it]).adaptedTo(p) }
    val decorations: Array<PixelArt> = Array(Decoration.entries.size) { AquariumPics.decoration(Decoration.entries[it]).adaptedTo(p) }
    val sponge = AquariumPics.sponge.adaptedTo(p)
    val algae = AquariumPics.algae.adaptedTo(p)
    val bubble = AquariumPics.bubble.adaptedTo(p)
    val food = AquariumPics.food.adaptedTo(p)
    private val c = PixelColors.of(p)
    val glass: Color = c.stoneDark
    val lid: Color = c.outline
    val waterTop: Color = c.waterLight
    val water: Color = c.water
    val waterBands: Array<Color> = Array(4) { lerp(c.waterLight, c.water, (it + 1) / 4f) }
    val murk: Color = PixelColors.adapt(Color(0xFF7A9A3A), p)
    val sand: Color = PixelColors.adapt(Color(0xFFE6C98F), p)
    val sandDark: Color = PixelColors.adapt(Color(0xFFC9A86A), p)
    val flakeA: Color = PixelColors.adapt(Color(0xFFF2A33A), p)
    val flakeB: Color = PixelColors.adapt(Color(0xFFC0503A), p)
    val thought: Color = PixelColors.adapt(Color(0xFFFFFFFF), p)
    val outline: Color = c.outline
    val dim: Boolean = p.isDark
}

/** Ticks (of 100 ms) a pinch of flakes takes to sink and be eaten, and the sponge to cross the glass. */
internal const val FEED_TICKS = 40
internal const val CLEAN_TICKS = 40
internal const val HELLO_TICKS = 16

/**
 * What the scene shows in one frame. The screen keeps one and changes its fields, so drawing makes
 * no new objects. [time] moves the fish (slower with gentle motion, still with motion off); the
 * other moments are counted in [tick], the frame counter.
 */
class AquariumScene {
    var fish: List<FishKind> = emptyList()
    var shown: BooleanArray = BooleanArray(Decoration.entries.size)
    var food = 100
    var clean = 100
    var time = 0f
    var tick = 0
    var moving = true
    /** Ticks when a pinch of flakes was given, the glass wiped or a fish touched (-1: none). */
    var fedAt = -1
    var cleanedAt = -1
    var helloAt = -1
    var hello = -1
    /** How clean the glass was before the sponge came: the spots it hasn't reached yet still show. */
    var cleanBefore = 100
}

/** Size of one picture square: fits the height and the width, so a tall tank keeps calm, small fish. */
private fun unitOf(w: Float, h: Float): Float = max(2f, floor(min(h / 72f, w / 80f)))
private fun sandTopOf(h: Float): Float = floor(h * 0.84f)

/** Share (0 to 1) of the feeding moment: the fish rise to the flakes, then go back to swimming. */
private fun feeding(s: AquariumScene): Float {
    if (s.fedAt < 0 || !s.moving) return 0f
    val since = (s.tick - s.fedAt).toFloat()
    if (since < 0f || since > FEED_TICKS) return 0f
    return min(1f, min(since / 8f, (FEED_TICKS - since) / 8f)).coerceAtLeast(0f)
}

/** Phase of fish number [i] in its slow back-and-forth. */
private fun phase(i: Int, kind: FishKind, time: Float): Float = time * 0.012f * kind.speed + i * 1.9f

/** Left edge of fish number [i] at [time], before the feeding moment moves it. */
private fun swimLeft(i: Int, kind: FishKind, time: Float, w: Float, u: Float, artW: Float): Float {
    val margin = 3 * u
    return margin + (w - 2 * margin - artW) * (0.5f + 0.5f * sin(phase(i, kind, time)))
}

/** Where fish number [i] is drawn (its top-left corner), the same for drawing and for touching. */
internal fun fishLeft(s: AquariumScene, i: Int, w: Float, h: Float, art: PixelArt): Float {
    val kind = s.fish[i]
    val u = unitOf(w, h)
    val artW = art.width * u
    val base = swimLeft(i, kind, s.time, w, u, artW)
    val target = w * (0.28f + (i % 5) * 0.1f) - artW / 2
    return floor(base + (target - base) * feeding(s))
}

internal fun fishTop(s: AquariumScene, i: Int, w: Float, h: Float, art: PixelArt): Float {
    val kind = s.fish[i]
    val u = unitOf(w, h)
    val waterTop = 3 * u
    val sandTop = sandTopOf(h)
    val artH = art.height * u
    val room = sandTop - waterTop - artH - 4 * u
    var base = waterTop + 2 * u + room * kind.depth + sin(s.time * 0.05f + i) * 2 * u
    if (s.hello == i && s.helloAt >= 0 && s.moving) {
        val since = s.tick - s.helloAt
        if (since in 0 until HELLO_TICKS) base -= abs(sin(since * 0.6f)) * 3 * u
    }
    val target = waterTop + 5 * u + (i % 3) * 3 * u
    return floor(base + (target - base) * feeding(s))
}

private fun facesRight(s: AquariumScene, i: Int): Boolean = cos(phase(i, s.fish[i], s.time)) >= 0f

/** The fish under a touch at ([x], [y]), or -1. The fish drawn last (in front) wins. */
internal fun fishAt(s: AquariumScene, look: AquariumLook, x: Float, y: Float, w: Float, h: Float): Int {
    val u = unitOf(w, h)
    for (i in s.fish.indices.reversed()) {
        val art = look.fish[s.fish[i].ordinal]
        val left = fishLeft(s, i, w, h, art)
        val top = fishTop(s, i, w, h, art)
        // A generous area around the fish: older fingers are not precise.
        val pad = 3 * u
        if (x >= left - pad && x <= left + art.width * u + pad && y >= top - pad && y <= top + art.height * u + pad) return i
    }
    return -1
}

private val ALGAE_SPOTS = floatArrayOf(
    0.12f, 0.22f, 0.71f, 0.30f, 0.33f, 0.55f, 0.88f, 0.62f, 0.52f, 0.18f,
    0.18f, 0.70f, 0.62f, 0.45f, 0.40f, 0.33f, 0.80f, 0.15f, 0.27f, 0.42f,
)

/** Spots of green on the glass for a cleanliness of [clean]: none when clean, ten at the floor. */
private fun algaeCount(clean: Int): Int = ((AquariumRules.FULL - clean) / 8).coerceIn(0, ALGAE_SPOTS.size / 2)

/** The whole aquarium: water, sand, decorations, bubbles, fish, and the moment being shown. */
fun DrawScope.drawAquarium(s: AquariumScene, look: AquariumLook) {
    val w = size.width
    val h = size.height
    val u = unitOf(w, h)
    val waterTop = 3 * u
    val sandTop = sandTopOf(h)

    // Water, lighter near the surface.
    val bandH = (sandTop - waterTop) / look.waterBands.size
    for (b in look.waterBands.indices) {
        drawRect(look.waterBands[b], Offset(0f, waterTop + b * bandH), Size(w, bandH + 1f))
    }
    drawRect(look.waterTop, Offset(0f, waterTop), Size(w, u))
    // A dirty tank looks a little green; it is never murky enough to hide the fish.
    val dirt = (AquariumRules.FULL - s.clean) / (AquariumRules.FULL - AquariumRules.FLOOR).toFloat()
    if (dirt > 0f) drawRect(look.murk, Offset(0f, waterTop), Size(w, sandTop - waterTop), alpha = 0.3f * dirt)

    // Sand with a few darker grains.
    drawRect(look.sand, Offset(0f, sandTop), Size(w, h - sandTop))
    var gx = u
    var row = 0
    while (gx < w) {
        drawRect(look.sandDark, Offset(gx, sandTop + (2 + (row % 3) * 3) * u), Size(u, u))
        gx += 5 * u
        row++
    }

    // Decorations stand on the sand, back to front from left to right.
    for (d in Decoration.entries) {
        if (!s.shown[d.ordinal]) continue
        val art = look.decorations[d.ordinal]
        val left = floor(w * decorationX(d) - art.width * u / 2)
        art.draw(this, left, sandTop + 3 * u - art.height * u, u)
    }

    // A thin line of bubbles from the right corner.
    val rise = sandTop - waterTop
    for (k in 0 until 5) {
        val climb = if (s.moving) (s.time * u * 0.6f + k * rise / 5f) % rise else k * rise / 5f
        val bx = w - 5 * u + sin(k + s.time * 0.08f) * u
        look.bubble.draw(this, floor(bx), floor(sandTop - climb), u * 0.75f, alpha = 0.8f)
    }

    // Flakes sinking slowly, eaten one by one.
    val fedSince = s.tick - s.fedAt
    if (s.fedAt >= 0 && s.moving && fedSince in 0..FEED_TICKS) {
        for (k in 0 until 10) {
            if (fedSince > 18 + k * 2) continue
            val fx = w * (0.28f + ((k * 7) % 10) / 22f)
            val fy = waterTop + u + fedSince * u * 0.5f + (k % 3) * 2 * u
            drawRect(if (k % 2 == 0) look.flakeA else look.flakeB, Offset(floor(fx), floor(fy)), Size(u, u))
        }
    }

    // The fish.
    for (i in s.fish.indices) {
        val art = look.fish[s.fish[i].ordinal]
        val left = fishLeft(s, i, w, h, art)
        val top = fishTop(s, i, w, h, art)
        art.draw(this, left, top, u, flipX = !facesRight(s, i))
        if (s.hello == i && s.helloAt >= 0 && s.tick - s.helloAt in 0 until HELLO_TICKS) {
            val since = s.tick - s.helloAt
            look.bubble.draw(this, left + art.width * u / 2, top - (3 + since / 3) * u, u, alpha = 0.9f)
            look.bubble.draw(this, left + art.width * u / 2 + 2 * u, top - (6 + since / 2) * u, u * 0.6f, alpha = 0.9f)
        }
    }

    // Hungry fish think of food: a little cloud over the first one.
    if (s.food <= 40 && s.fish.isNotEmpty() && feeding(s) == 0f) {
        val art = look.fish[s.fish[0].ordinal]
        val left = fishLeft(s, 0, w, h, art)
        val top = fishTop(s, 0, w, h, art)
        val bw = 12 * u
        val bx = (left + art.width * u - 2 * u).coerceAtMost(w - bw - u)
        val by = (top - 12 * u).coerceAtLeast(waterTop + u)
        drawRoundRect(look.thought, Offset(bx, by), Size(bw, 11 * u), CornerRadius(4 * u))
        drawRoundRect(look.outline, Offset(bx, by), Size(bw, 11 * u), CornerRadius(4 * u), style = androidx.compose.ui.graphics.drawscope.Stroke(u * 0.5f))
        look.food.draw(this, bx + 2 * u, by + u, u)
    }

    // Green spots on the glass; the sponge wipes them as it goes by.
    val cleanSince = s.tick - s.cleanedAt
    val wiping = s.cleanedAt >= 0 && s.moving && cleanSince in 0..CLEAN_TICKS
    val spongeX = if (wiping) w * (0.05f + 0.9f * cleanSince / CLEAN_TICKS) else -1f
    val spots = algaeCount(if (wiping) s.cleanBefore else s.clean)
    for (j in 0 until spots) {
        val sx = w * ALGAE_SPOTS[j * 2]
        if (wiping && sx < spongeX) continue
        val sy = waterTop + (sandTop - waterTop) * ALGAE_SPOTS[j * 2 + 1]
        look.algae.draw(this, floor(sx), floor(sy), u, alpha = 0.85f)
    }
    if (wiping) {
        val sy = waterTop + (sandTop - waterTop) * (0.45f + 0.25f * sin(cleanSince * 0.5f))
        look.sponge.draw(this, floor(spongeX - 4 * u), floor(sy), u * 1.5f)
    }

    // The glass: a lid on top and a darker frame on the sides.
    drawRect(look.lid, Offset.Zero, Size(w, waterTop))
    drawRect(look.glass, Offset.Zero, Size(u, h))
    drawRect(look.glass, Offset(w - u, 0f), Size(u, h))
    if (look.dim) drawRect(Color.Black, alpha = 0.12f)
}

/** The home screen picture: a tidy aquarium with four fish, a castle and plants. */
fun aquariumThumbnail(scope: DrawScope, p: Palette) {
    val s = AquariumScene().apply {
        fish = listOf(FishKind.GOLDFISH, FishKind.ANGEL, FishKind.CLOWN, FishKind.NEON)
        for (d in listOf(Decoration.PLANT, Decoration.ROCKS, Decoration.SHELL, Decoration.CASTLE)) shown[d.ordinal] = true
        time = 120f
    }
    scope.drawAquarium(s, AquariumLook(p))
}
