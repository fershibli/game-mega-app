package io.github.fershibli.megagames.games.farm

import io.github.fershibli.megagames.ui.art.PixelArt
import io.github.fershibli.megagames.ui.art.pixelArt

/*
 * The buildings of the farm as they look at each level of their upgrades (backlog item 27):
 * pictures 0 to 4, drawn once. The house, the barn and the mill are isometric (issue #111, in
 * [FarmBuildingPixels]): every picture of a building is as wide as the diamond of its block of
 * tiles and stands on it, so it grows only upward (backward in the scene), never sideways.
 */

private const val OUTLINE = "o=3B2A20"

/** Which picture of each building the farm shows: a function of the levels of its upgrades. */
object FarmLook {
    /** The pictures of each building: levels 0 to [FarmUpgradeValues.TIERS]. */
    const val PICTURES = FarmUpgradeValues.TIERS + 1

    /** The mill follows its own upgrade. */
    fun mill(world: FarmWorld): Int = FarmRules.tier(world, UpgradeTrack.MILL)

    /** The barn follows the soil and the field (bigger yield and more beds): the average of their levels, rounded up. */
    fun barn(world: FarmWorld): Int = (FarmRules.tier(world, UpgradeTrack.SOIL) + FarmRules.tier(world, UpgradeTrack.BEDS) + 1) / 2

    /** The house follows the pasture and the paddock (better grass and more animals): the average of their levels, rounded up. */
    fun house(world: FarmWorld): Int = (FarmRules.tier(world, UpgradeTrack.PASTURE) + FarmRules.tier(world, UpgradeTrack.PENS) + 1) / 2

    /** The orders' truck grows with the sets of upgrades that reached the same level: the lowest of all. */
    fun truck(world: FarmWorld): Int = FarmRules.farmTier(world)

    /** The lake follows its own upgrade (the net is a separate picture, in the lake). */
    fun lake(world: FarmWorld): Int = FarmRules.tier(world, UpgradeTrack.LAKE)

    /** [level] as an index of a list of pictures. */
    fun clamp(level: Int): Int = level.coerceIn(0, PICTURES - 1)
}

/** Everything of the lake besides its water: where its parts stand on the picture, in squares. */
class LakeArt(
    val pond: PixelArt,
    val pier: PixelArt?,
    val pierX: Int,
    val pierY: Int,
    val boat: PixelArt?,
    val boatX: Int,
    val boatY: Int,
    /** The bottom middle of the net's picture. */
    val netX: Int,
    val netY: Int,
    /** Reeds at the bank: where their feet stand, and which of them are mirrored. */
    val reeds: List<Reed>,
)

class Reed(val x: Int, val y: Int, val flip: Boolean)

object FarmBuildingArt {

    /** The house: a cottage, shutters and a little roof over the door, a second floor, a colonial front, a manor (see [FarmBuildingPixels]). */
    val houses: List<PixelArt> get() = FarmBuildingPixels.houses

    /** The barn: the old one, taller with a hay window, new paint with a stone base, a metal roof with a vent, more doors. */
    val barns: List<PixelArt> get() = FarmBuildingPixels.barns

    /** The truck: an old cart, a pickup of the seventies, a modern pickup, then two and three road trucks, all within one tile (10 squares). */
    val trucks: List<PixelArt> = listOf(
        pixelArt(
            "$OUTLINE t=C99A5E T=8A5A32 D=5E3A1F y=E8C76A Y=C9A13F",
            "...ooooo..",
            "..oyyyYyo.",
            "..oyYyyyo.",
            ".oyyyYyyyo",
            "otttttttto",
            "DTDTDDDTTo",
            "DTTDtttDTo",
            "DooDtDtDo.",
            "o.oDtttDo.",
            "...oDDDo..",
        ),
        pixelArt(
            "$OUTLINE h=C8C8C8 k=2B2B2B g=A8D8F5 C=A9742A O=E07B2A Q=B85C1A j=FFE082 u=F4F0E6 R=B71C1C",
            "..oooo....",
            ".ouuuuo...",
            ".ougguo...",
            "oougguoooo",
            "jOOOOOCCCC",
            "hOOOOOOOOR",
            "kkkQQQQkkk",
            "khkooookhk",
            "kkko..okkk",
        ),
        pixelArt(
            "$OUTLINE h=C8C8C8 k=2B2B2B b=3F7FBF B=2A588F l=7FB5E8 g=A8D8F5 j=FFE082 x=8E9AA6 R=B71C1C",
            "..oooo....",
            ".obxxbo...",
            ".ogggbo...",
            "oogggboooo",
            "jbbbbblllR",
            "hbbbbbBBBR",
            "kkkBBBBkkk",
            "khkooookhk",
            "kkko..okkk",
        ),
        pixelArt(
            "$OUTLINE h=C8C8C8 k=2B2B2B b=3F7FBF g=A8D8F5 j=FFE082 u=F4F0E6 v=D2CBB8 X=5C6770 e=4E9A3E R=B71C1C",
            "....oooooo",
            "...ojjjjjj",
            "..oojjjjjj",
            "..Rgjjjjjj",
            "..RRRRRRRR",
            "..oooooovR",
            ".ouuuuuukk",
            "oouuuuuuhk",
            "bguuuuuukk",
            "bbeeeeee..",
            "hbvvvvvR..",
            "kkkXXkkk..",
            "khkookhk..",
            "kkkookkk..",
        ),
        pixelArt(
            "$OUTLINE h=C8C8C8 k=2B2B2B b=3F7FBF g=A8D8F5 j=FFE082 u=F4F0E6 v=D2CBB8 X=5C6770 e=4E9A3E R=B71C1C p=BFE0F5",
            "....oooooo",
            "...opppppp",
            "..oopppppp",
            "..egpppppp",
            "..eebbbbbb",
            "..hooooooR",
            "..ojjjjjjk",
            ".oojjjjjjk",
            ".Rgjjjjjjk",
            ".RRRRRRRR.",
            ".hooooooR.",
            ".ouuuuuuk.",
            "oouuuuuuk.",
            "bguuuuuuk.",
            "bbeeeeee..",
            "hbvvvvvR..",
            "kkkXXkkk..",
            "khkookhk..",
            "kkkookkk..",
        ),
    )

    /** The mill, at each level, with its four turns of the sails: stone, with a shed, white with metal sails, brick with a silo, concrete with two silos. */
    val mills: List<List<PixelArt>> get() = FarmBuildingPixels.mills

    /** The bigger lake of the last levels: straight sides, rounded corners, a stone rim and bands of tiles in the water. It keeps the left and top of the oval and grows to the right and down. */
    private val geometricPond: PixelArt =
        pixelArt(
            "$OUTLINE l=7EC8E3 d=4FA3E0 D=3F8FC9 h=D6D6D6 H=A9A9A9",
            ".....oooooooooooooooooooooooooooooooooo.....",
            "..ooohhHhhhhhhhHhhhhhhhHhhhhhhhHhhhhhhhooo..",
            ".ohhhddddddddddddddddddddddddddddddddddhhho.",
            ".ohddddllllllllllllllllllllllllllllllddddho.",
            ".ohddddddddddddddddddddddddddddddddddddddho.",
            "ohddddddddddddddddddddddddddddddddddddddddho",
            "ohddddddddddddddddddddddddddddddddddddddddHo",
            "oHdddddlllllllllllllllllllllllllllllldddddho",
            "ohddddddddddddddddddddddddddddddddddddddddho",
            "ohddddddddddddddddddddddddddddddddddddddddho",
            "ohddddddddddddDDDDDDDDDDDDDDDDDDDdddddddddho",
            "ohdddddlllllllllllllllllllllllllllllldddddho",
            "ohddddddddddddddddddddddddddddddddddddddddho",
            "ohddddddddddddddddddddddddddddddddddddddddho",
            ".oHddddddddddddddddddddddddddddddddddddddho.",
            ".ohddddllllllllllllllllllllllllllllllddddHo.",
            ".ohhhddddddddddddddddddddddddddddddddddhHho.",
            "..ooohhHhhhhhhhHhhhhhhhHhhhhhhhHhhhhhhhooo..",
            ".....oooooooooooooooooooooooooooooooooo.....",
        )
    /** An old wooden pier from the left bank: weathered planks with a gap, crooked posts. */
    private val oldPier: PixelArt =
        pixelArt(
            "$OUTLINE D=3F8FC9 T=8A5A32 t=C99A5E D=5E3A1F",
            "ooo.ooooo.ooo",
            "tttotttttotDt",
            "TTTTTTDTTTTTT",
            "oDoooDooooDoo",
            "oDo.oDo..oDo.",
            "oDo.oDo..oDo.",
        )
    /** The pier made new: a concrete deck, steel posts, a railing and a lamp at the end. */
    private val modernPier: PixelArt =
        pixelArt(
            "$OUTLINE u=F4F0E6 h=D6D6D6 x=8E9AA6 y=F2C14E",
            "o...o...o..oy",
            "xoooxoooxooox",
            "hhhhhhhhhhhhx",
            "uuuuuuuuuuuuu",
            "hhhhhhhhhhhhh",
            "oxoooxoooxooo",
            "oxo.oxo.oxo..",
            "oxo.oxo.oxo..",
        )
    /** The same pier, longer, for the bigger lake. */
    private val longPier: PixelArt =
        pixelArt(
            "$OUTLINE u=F4F0E6 h=D6D6D6 x=8E9AA6 y=F2C14E",
            "o...o...o...o..oy",
            "xoooxoooxoooxooox",
            "hhhhhhhhhhhhhhhhx",
            "uuuuuuuuuuuuuuuuu",
            "hhhhhhhhhhhhhhhhh",
            "oxoooxoooxoooxooo",
            "oxo.oxo.oxo.oxo..",
            "oxo.oxo.oxo.oxo..",
        )
    /** A small fishing boat with a little cabin and a flag. */
    private val boat: PixelArt =
        pixelArt(
            "$OUTLINE g=5E9B3A B=2A588F T=8A5A32 u=F4F0E6 R=D84315 g=5E9B3A",
            "..ooo.oTRo.",
            ".ouguooTo..",
            "oouguooTooo",
            "uuuuuuuuuuu",
            "uBBBBBBBBBu",
            "ouBBBBBBBuo",
            ".ooooooooo.",
        )

    /** The wood-fired oven next to the mill (backlog item 32): a clay dome on a stone base, its mouth toward the lane. One tile. */
    val oven: PixelArt get() = FarmBuildingPixels.oven

    /** The oven while something bakes: a fire in its mouth, in two flames that take turns (still when movement is off). */
    val ovenBaking: List<PixelArt> get() = FarmBuildingPixels.ovenBaking

    /**
     * The lake at each level: the old oval, the oval with an old pier, with the pier made new, the
     * bigger geometric lake, and the same with a small fishing boat. All of them keep the oval's left
     * and top, so the lake grows only to the right and down (see [FarmMap.lakeBounds]).
     */
    val lakes: List<LakeArt> = listOf(
        LakeArt(FarmSprites.pond, null, 0, 0, null, 0, 0, 24, 8, listOf(Reed(3, 9, false), Reed(30, 12, true))),
        LakeArt(FarmSprites.pond, oldPier, 1, 9, null, 0, 0, 24, 8, listOf(Reed(5, 6, false), Reed(30, 12, true))),
        LakeArt(FarmSprites.pond, modernPier, 1, 8, null, 0, 0, 24, 8, listOf(Reed(5, 6, false), Reed(30, 12, true))),
        LakeArt(geometricPond, longPier, 1, 9, null, 0, 0, 22, 9, emptyList()),
        LakeArt(geometricPond, longPier, 1, 9, boat, 30, 10, 22, 9, emptyList()),
    )
}
