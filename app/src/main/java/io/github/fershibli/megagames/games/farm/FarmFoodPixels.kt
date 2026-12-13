package io.github.fershibli.megagames.games.farm

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.pixelArt
import kotlin.math.floor
import kotlin.math.max

/*
 * The pictures of feeding the animals and of the mill's recipes (backlog item 24): the three
 * feeds and the five secret recipes, and the bubble of a hungry animal. Kept apart from
 * FarmPixels.kt, which only adds them to the product pictures and draws the bubble.
 */

private const val LINE = "o=3B2A20"

/** The pictures of the feed and of what the secret recipes make, as products of the barn. */
object FarmFoodSprites {
    val products: Map<Item, PixelArt> = mapOf(
        // Three sacks of feed, each with its own colour and pattern (grains, cow spots, curls of wool), so the colour is never the only sign
        // and the hens' red sack is not taken for the corn meal.
        Item.CHICKEN_FEED to pixelArt(
            "$LINE b=D9734E d=A84F30 y=FFD54F r=FFF3C4",
            "...oo..oo...",
            "....oooo....",
            "...obbbbo...",
            "..obybbybo..",
            ".obbbbrbybdo",
            ".obybbbbbbdo",
            ".obbbybbrbdo",
            ".obrbbbybbdo",
            ".obbbbybbddo",
            "..oddddddo..",
            "...oooooo...",
        ),
        Item.COW_FEED to pixelArt(
            "$LINE g=8BC34A d=5E9B3A w=FFFFFF k=262626",
            "...oo..oo...",
            "....oooo....",
            "...oggggo...",
            "..oggggggo..",
            ".oggwwkwggdo",
            ".ogwkkwwwgdo",
            ".ogwwwwkkgdo",
            ".oggkwwwggdo",
            ".ogggggggddo",
            "..oddddddo..",
            "...oooooo...",
        ),
        Item.SHEEP_FEED to pixelArt(
            "$LINE c=9FA8DA d=6F7BC4 w=FFFFFF s=D9DCEB",
            "...oo..oo...",
            "....oooo....",
            "...occcco...",
            "..occcccco..",
            ".occwwcwwcdo",
            ".ocwwswwswdo",
            ".ocwwwwwwwdo",
            ".occwswswcdo",
            ".occccccccdo",
            "..oddddddo..",
            "...oooooo...",
        ),
        // A wedge of cheese with its holes.
        Item.CHEESE to pixelArt(
            "$LINE l=FFE082 y=FBC02D h=E0A800 d=C79100",
            "............",
            "........oo..",
            "......oolo..",
            "....oollllo.",
            "..oollllllo.",
            "ooyyyyyyyyyo",
            "oyyhyyyyhyyo",
            "oyhhyyyyyyyo",
            "oyyyyyhhyyyo",
            "oddddddddddo",
            ".oooooooooo.",
        ),
        // A caramel pudding on a plate.
        Item.PUDDING to pixelArt(
            "$LINE c=8D5524 k=B8732F y=F6DFA4 s=E3C27A p=E6E6E6",
            "............",
            "....oooo....",
            "...okccko...",
            "..okccccko..",
            "..oyyyyyyo..",
            ".oyyyyyyyso.",
            ".oyyyyyyyso.",
            ".oyyyyyysso.",
            "oppppppppppo",
            ".oooooooooo.",
        ),
        // A cake with white icing running down its sides and a layer of cream.
        Item.CAKE to pixelArt(
            "$LINE w=FFF8EC b=B97A45 c=F3D9A8 p=E6E6E6",
            "............",
            "..oooooooo..",
            ".owwwwwwwwo.",
            ".owwbwwbwwo.",
            ".obbbbbbbbo.",
            ".occcccccco.",
            ".obbbbbbbbo.",
            ".obbbbbbbbo.",
            "oppppppppppo",
            ".oooooooooo.",
        ),
        // A pie with strawberries on top.
        Item.STRAWBERRY_PIE to pixelArt(
            "$LINE g=43A047 r=E53935 t=EBC27F k=C08840",
            "............",
            "..g..g..g...",
            ".oro.oro.oro",
            "orrrorrrorro",
            "otttttttttto",
            "okkkkkkkkkko",
            ".okkkkkkkko.",
            "..oooooooo..",
        ),
        // A two-tier party cake, pink, with a candle.
        Item.PARTY_CAKE to pixelArt(
            "$LINE f=FFB300 w=FFFFFF p=F48FB1 k=EC6A9C b=B97A45 s=E6E6E6",
            ".....f......",
            ".....w......",
            "...oowoo....",
            "...oppppo...",
            "...okpkpo...",
            "..oooooooo..",
            ".oppppppppo.",
            ".opkpkpkpko.",
            ".obbbbbbbbo.",
            "osssssssssso",
            ".oooooooooo.",
        ),
    )
}

/**
 * The bubble of a hungry animal: a thought bubble (round, with two little circles under it, so it
 * looks different from the bubble of a product waiting) with [icon], the food it asks for.
 * [bottom] is the point just under its tail; [px] is the size of one pixel of the scene.
 */
fun DrawScope.drawFoodBubble(icon: PixelArt, bottom: Offset, px: Float, outline: Color, fill: Color) {
    val line = max(1f, px * 0.6f)
    // The tail: two small circles rising from the animal to the bubble.
    drawCircle(fill, px * 0.9f, bottom + Offset(0f, -px))
    drawCircle(outline, px * 0.9f, bottom + Offset(0f, -px), style = Stroke(line))
    drawCircle(fill, px * 1.4f, bottom + Offset(px * 1.2f, -px * 3.4f))
    drawCircle(outline, px * 1.4f, bottom + Offset(px * 1.2f, -px * 3.4f), style = Stroke(line))
    val bw = px * (icon.width + 4)
    val bh = px * (icon.height + 4)
    val left = bottom.x - bw / 2
    val top = bottom.y - px * 5 - bh
    drawRoundRect(fill, Offset(left, top), Size(bw, bh), CornerRadius(px * 4))
    drawRoundRect(outline, Offset(left, top), Size(bw, bh), CornerRadius(px * 4), style = Stroke(line))
    icon.draw(this, floor(left + px * 2), floor(top + px * 2), px)
}

/** How tall [drawFoodBubble] is above its [bottom] point, in pixels of the scene, for [icon]. */
fun foodBubbleHeight(icon: PixelArt): Int = icon.height + 4 + 5
