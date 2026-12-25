package io.github.fershibli.megagames.games.journey

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.PixelColors
import io.github.fershibli.megagames.ui.art.adaptedTo
import io.github.fershibli.megagames.ui.art.pixelArt
import io.github.fershibli.megagames.ui.theme.Palette
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/*
 * The pixel art of the walking map (backlog item 37): squares of 8 × 8 dots for the ground and
 * what grows on it, the people of the forest (12 × 16, like the heroes), the sign to the village
 * and the chest opened. Everything is drawn with the shared pixel art engine and adapted to the
 * colour modes like the other scenes; nothing is allocated while drawing.
 */

private const val INK = "o=2B1D14 s=F2C29B e=2B1D14"

/** The forest floor, shown beyond the map's edges on a screen wider than the forest. */
private val FOREST_FLOOR = Color(0xFF5E9B3A)

internal object WalkSprites {
    private val grassA = pixelArt(
        "g=8BC34A d=7CB342",
        "gggggggg", "ggggdggg", "gggggggg", "gdgggggg", "gggggggg", "gggggdgg", "gggggggg", "ggdggggg",
    )
    private val grassB = pixelArt(
        "g=8BC34A d=7CB342",
        "gggggggg", "gggggggg", "gdgggdgg", "gggggggg", "gggggggg", "ggdggggg", "gggggggd", "gggggggg",
    )
    private val forestFloor = pixelArt(
        "g=5E9B3A d=4F8A32",
        "gggggggg", "gggdgggg", "gggggggg", "dggggggd", "gggggggg", "gggggdgg", "gdgggggg", "gggggggg",
    )
    private val flowers = pixelArt(
        "g=8BC34A d=7CB342 w=FFF3D6 y=FFD54F p=F48FB1",
        "gggggggg", "gwgggggg", "wywggpgg", "gwggpypg", "ggggdpgg", "gggggggg", "ggggggwg", "gdgggwyw",
    )
    private val path = pixelArt(
        "p=D9B98A q=C4A070 r=B08A5C",
        "pppppppp", "ppqppppp", "pppppqpp", "pppppppp", "pqpppppp", "ppppprpp", "pppppppp", "ppprpppp",
    )
    private val water = pixelArt(
        "w=4FA3E0 l=A8D8F5 d=3D8BC8",
        "wwwwwwww", "wwllwwww", "wwwwwwww", "wwwwwllw", "wwwwwwww", "wllwwwww", "wwwwwwww", "wwwwwwdw",
    )
    private val tree = pixelArt(
        "o=1B4D1B g=4E9A3E l=6BBF4A G=3B7A30 t=6D4C41",
        ".oooooo.", "ollllggo", "olllgggo", "oggggGGo", "ogggGGGo", ".oGGGGo.", "...tt...", "..otto..",
    )
    private val rock = pixelArt(
        "o=37474F g=9E9E9E G=757575 l=BDBDBD",
        "........", "..oooo..", ".ollggo.", "olgggGGo", "ogggGGGo", "oGGGGGGo", ".oooooo.", "........",
    )
    private val bush = pixelArt(
        "o=1B4D1B g=5DAE45 l=8BD46A G=3E8530",
        "........", "........", "..oooo..", ".ollggo.", "olggggGo", "oggggGGo", ".oooooo.", "........",
    )
    private val stump = pixelArt(
        "o=3E2723 w=B9824F r=8D6E63 d=6D4C41",
        "........", "........", "..oooo..", ".owwwwo.", ".owrrwo.", ".odwwdo.", ".oddddo.", "..oooo..",
    )
    private val den = pixelArt(
        "o=263238 s=8D8D8D G=6E6E6E k=1B1B1B",
        ".oooooo.", "ossssGGo", "osoooosG", "sokkkkos", "okkkkkko", "okkkkkko", "okkkkkko", "okkkkkko",
    )

    /** The ground of the square [ch] at ([x], [y]): grass in two patterns, flowers, the path, the stream, or the forest floor under trees. */
    fun ground(ch: Char, x: Int, y: Int): PixelArt = when (ch) {
        ',' -> flowers
        '=', 'D' -> path
        '~' -> water
        'T' -> forestFloor
        else -> if ((x * 7 + y * 3) % 5 < 2) grassB else grassA
    }

    /** What grows or stands on the square [ch], if anything. */
    fun decor(ch: Char): PixelArt? = when (ch) {
        'T' -> tree
        'o' -> rock
        'b' -> bush
        's' -> stump
        'D' -> den
        else -> null
    }

    val woodcutter = pixelArt(
        "$INK c=1565C0 b=6D4C41 r=C62828 R=8E1C1C k=4E342E",
        "....oooo....",
        "...occcco...",
        "..occccccco.",
        "..osssssso..",
        "..osesesso..",
        "..obssssbo..",
        "..obbbbbbo..",
        "...obbbbo...",
        "..orRrrRro..",
        ".osrRrrRrso.",
        ".osRrrrrRso.",
        "..orRrrRro..",
        "...okkkko...",
        "...oko.oko..",
        "...oko.oko..",
        "...oo..oo...",
    )
    val herbalist = pixelArt(
        "$INK h=9575CD g=E0E0E0 d=558B2F D=33691E a=FFF3D6 k=C8A165 K=8D6E63",
        "....oooo....",
        "...ohhhho...",
        "..ohhhhhho..",
        "..ohgsssgho.",
        "..ohsesesho.",
        "..ohssssho..",
        "...osssso...",
        "..odddddddo.",
        ".osdaaaadso.",
        ".osdaaaadsoK",
        "..odaaaadoKk",
        "..odddddoKkK",
        "..oDDDDDo.KK",
        "...oDDDo....",
        "...ok.ko....",
        "...oo.oo....",
    )
    val fisher = pixelArt(
        "$INK y=FFD54F Y=F9A825 b=42A5F5 B=1E88E5 j=3949AB n=8D6E63",
        "..........n.",
        "....oooo..n.",
        "...oyyyyo.n.",
        ".oyyYYYYyyon",
        "..osssssso.n",
        "..osesesso.n",
        "..osssssso.n",
        "...ossssso.n",
        "..obbbbbbo.n",
        ".osbbbbbbson",
        ".osbBbbBbo.n",
        "..obbbbbbo..",
        "...ojjjjo...",
        "...ojo.ojo..",
        "...ojo.ojo..",
        "...oo..oo...",
    )
    val sign = pixelArt(
        "o=3B2A20 w=B9824F W=D7A86E d=7A5230 r=C0503A a=FFF3D6",
        ".oooooooo.",
        "oWWWWWWWWo",
        "oWWWrrWWWo",
        "oWWrrrrWWo",
        "oWWwaawWWo",
        "oWWwaawWWo",
        "owwwwwwwwo",
        ".oooddooo.",
        "....dd....",
        "....dd....",
        "....dd....",
        "...oddo...",
    )
    val chestOpen = pixelArt(
        "o=3B2A20 b=B9824F d=7A5230 y=FFD54F k=4E342E",
        ".oooooooo.",
        "obbbbbbbbo",
        "oooooooooo",
        "okkkkkkkko",
        "oddddydddo",
        "obbbbbbbbo",
        "oooooooooo",
    )

    fun villager(v: Villager): PixelArt = when (v) {
        Villager.WOODCUTTER -> woodcutter
        Villager.HERBALIST -> herbalist
        Villager.FISHER -> fisher
    }
}

/**
 * The part of the walking map on screen: [columns] × [rows] whole squares of [tile] pixels (whole
 * multiples of 8, so the dots stay sharp), drawn from ([originX], [originY]) in the canvas, with the
 * map position ([camX], [camY], in squares) at their top left corner. The camera follows the hero
 * and stops at the edges of the map; with the hero standing still it rests on whole squares, so no
 * one is ever cut in half at the edge.
 */
class WalkView(val tile: Float, val camX: Float, val camY: Float, val originX: Float, val originY: Float, val columns: Int, val rows: Int) {
    val width get() = columns * tile
    val height get() = rows * tile

    fun left(x: Float) = originX + floor((x - camX) * tile)
    fun top(y: Float) = originY + floor((y - camY) * tile)

    /** The square under the point [o] of the canvas. */
    fun cellAt(o: Offset): Cell = Cell(floor((o.x - originX) / tile + camX).toInt(), floor((o.y - originY) / tile + camY).toInt())

    /** The middle of square [c] in the canvas. */
    fun center(c: Cell): Offset = Offset(left(c.x.toFloat()) + tile / 2, top(c.y.toFloat()) + tile / 2)

    companion object {
        /** Squares are at least this wide (in dp), so each one is a comfortable target for a finger. */
        const val MIN_TILE_DP = 52f

        /**
         * The view of a canvas [width] × [height] pixels (at [density] pixels per dp), following the
         * hero standing at ([heroX], [heroY]) (fractions while a step is under way). The squares are
         * centred in the canvas; what is left over is a thin empty margin.
         */
        fun of(width: Float, height: Float, density: Float, heroX: Float, heroY: Float): WalkView {
            val columns = (width / density / MIN_TILE_DP).toInt().coerceIn(5, 11)
            val tile = max(8f, floor(width / columns / 8f) * 8f)
            val rows = max(1, (height / tile).toInt())
            // The hero a little left of (or above) the middle on an even span, so whole squares stay whole.
            fun cam(hero: Float, span: Int, size: Int) =
                if (span >= size) (size - span) / 2f else (hero - (span - 1) / 2).coerceIn(0f, (size - span).toFloat())
            return WalkView(
                tile, cam(heroX, columns, WalkMap.WIDTH), cam(heroY, rows, WalkMap.HEIGHT),
                floor((width - columns * tile) / 2f), floor((height - rows * tile) / 2f), columns, rows,
            )
        }
    }
}

/** A speech bubble with "!" (someone to talk to) and a little sparkle (a chest still closed), drawn still: no blinking. */
private val SPEECH = pixelArt(
    "o=3B2A20 w=FFFFFF r=C0503A",
    ".ooooo.", "owwrwwo", "owwrwwo", "owwrwwo", "owwwwwo", "owwrwwo", ".ooooo.", "..oo...", "..o....",
)
private val SPARKLE = pixelArt(
    "o=6D4C00 y=FFD54F w=FFFFFF",
    "...o...", "..oyo..", ".oywyo.", "oywwwyo", ".oywyo.", "..oyo..", "...o...",
)

/**
 * Draws the walking map as [v] shows it: the ground, the trees and rocks, the things standing on
 * it ([things], as [WalkMap.things] gives them for [w]) and the hero at ([heroX], [heroY]), looking
 * left when [facingLeft]. [target] is the square a tap asked to walk to, marked with a ring. People
 * not talked to yet carry a "!" bubble and closed chests a sparkle, so it is plain what can be met.
 */
fun DrawScope.drawWalkMap(v: WalkView, w: JourneyWorld, things: List<Thing>, p: Palette, heroX: Float, heroY: Float, facingLeft: Boolean, target: Cell?) {
    val t = v.tile
    val px = t / 8f
    val x0 = floor(v.camX).toInt().coerceAtLeast(0)
    val y0 = floor(v.camY).toInt().coerceAtLeast(0)
    val x1 = ceil(v.camX + v.columns).toInt().coerceAtMost(WalkMap.WIDTH - 1)
    val y1 = ceil(v.camY + v.rows).toInt().coerceAtMost(WalkMap.HEIGHT - 1)
    val corner = 12f * density
    val frame = Path().apply { addRoundRect(RoundRect(v.originX, v.originY, v.originX + v.width, v.originY + v.height, CornerRadius(corner))) }
    clipPath(frame) {
        // Outside the map (a screen wider than the forest): the forest floor.
        drawRect(PixelColors.adapt(FOREST_FLOOR, p))
        for (y in y0..y1) for (x in x0..x1) {
            val ch = WalkMap.ROWS[y][x]
            WalkSprites.ground(ch, x, y).adaptedTo(p).draw(this, v.left(x.toFloat()), v.top(y.toFloat()), px)
        }
        for (y in y0..y1) for (x in x0..x1) {
            WalkSprites.decor(WalkMap.ROWS[y][x])?.adaptedTo(p)?.draw(this, v.left(x.toFloat()), v.top(y.toFloat()), px)
        }
        if (target != null) {
            val c = v.center(target)
            drawCircle(p.highlight, t * 0.42f, c, style = Stroke(max(3f, t * 0.06f)))
        }
        // Things and the hero, top rows first, so the lower ones are drawn in front.
        for (y in y0..y1) {
            for (thing in things) {
                if (thing.cell.y != y || thing.cell.x !in x0..x1) continue
                drawThing(v, w, thing, p)
            }
            if (floor(heroY + 0.5f).toInt() == y || (y == y1 && heroY + 0.5f > y1)) {
                drawSprite(JourneySprites.hero(w.hero!!.heroClass), v.left(heroX) + t * 0.08f, v.top(heroY) + t * 0.02f, t * 0.84f, t * 0.96f, p, flipX = facingLeft)
            }
        }
        // The hints go over everything, so nothing hides them.
        val dot = t / 16f
        for (thing in things) {
            if (thing.cell.x !in x0..x1 || thing.cell.y !in y0..y1) continue
            val left = v.left(thing.cell.x.toFloat())
            val top = v.top(thing.cell.y.toFloat())
            when {
                hasWord(w, thing) -> SPEECH.adaptedTo(p).draw(this, left + t - 7.5f * dot, top + dot * 0.5f, dot)
                closedChest(w, thing) -> SPARKLE.adaptedTo(p).draw(this, left + t - 7.5f * dot, top + dot * 0.5f, dot)
            }
        }
    }
}

/** Someone with something to say: a person not talked to yet, or the Curupira before the visit. */
private fun hasWord(w: JourneyWorld, t: Thing) = when (t) {
    is Thing.Person -> t.villager.name !in WalkMap.place(w).talked
    is Thing.Landmark -> Regions.spot(WalkMap.id(t.spot)).kind == SpotKind.FRIEND && WalkMap.id(t.spot) !in w.cleared
    else -> false
}

/** A chest still closed: one of the map's, or the forest's old chest. */
private fun closedChest(w: JourneyWorld, t: Thing) = when (t) {
    is Thing.Chest -> !WalkMap.opened(w, t.chest)
    is Thing.Landmark -> Regions.spot(WalkMap.id(t.spot)).kind == SpotKind.CHEST && WalkMap.id(t.spot) !in w.cleared
    else -> false
}

private fun DrawScope.drawThing(v: WalkView, w: JourneyWorld, thing: Thing, p: Palette) {
    val t = v.tile
    val left = v.left(thing.cell.x.toFloat())
    val top = v.top(thing.cell.y.toFloat())
    when (thing) {
        is Thing.Foes -> {
            val foes = Regions.spot(WalkMap.id(thing.spot)).foes
            if (foes.first().boss) {
                // The boss is big: it stands over its square and the ones beside it.
                drawSprite(JourneySprites.foe(foes.first()), left - t * 0.55f, top - t * 0.55f, t * 2.1f, t * 1.5f, p, flipX = true)
            } else {
                // A group: each one a little smaller, side by side, the first in front.
                val n = foes.size.coerceAtMost(3)
                val each = if (n == 1) t * 0.9f else t * 0.62f
                for (k in (n - 1) downTo 0) {
                    val dx = if (n == 1) t * 0.05f else (t - each) * k / (n - 1)
                    val dy = if (k == 0) t * 0.36f else t * 0.06f
                    drawSprite(JourneySprites.foe(foes[k]), left + dx, top + dy, each, t * 0.62f, p, flipX = true)
                }
            }
        }
        is Thing.Practice -> drawSprite(JourneySprites.flag, left + t * 0.2f, top + t * 0.15f, t * 0.6f, t * 0.75f, p)
        is Thing.Landmark -> {
            val s = Regions.spot(WalkMap.id(thing.spot))
            val done = WalkMap.id(thing.spot) in w.cleared
            if (s.kind == SpotKind.CHEST) {
                drawSprite(if (done) WalkSprites.chestOpen else JourneySprites.chest, left + t * 0.1f, top + t * 0.3f, t * 0.8f, t * 0.6f, p)
            } else {
                drawSprite(JourneySprites.curupira, left + t * 0.08f, top + t * 0.02f, t * 0.84f, t * 0.96f, p)
            }
        }
        is Thing.Chest -> drawSprite(if (WalkMap.opened(w, thing.chest)) WalkSprites.chestOpen else JourneySprites.chest, left + t * 0.1f, top + t * 0.3f, t * 0.8f, t * 0.6f, p)
        is Thing.Person -> drawSprite(WalkSprites.villager(thing.villager), left + t * 0.08f, top + t * 0.02f, t * 0.84f, t * 0.96f, p)
        is Thing.Captive -> drawSprite(JourneySprites.lia, left + t * 0.08f, top + t * 0.02f, t * 0.84f, t * 0.96f, p)
        is Thing.Exit -> drawSprite(WalkSprites.sign, left + t * 0.15f, top + t * 0.1f, t * 0.7f, t * 0.85f, p)
    }
}
