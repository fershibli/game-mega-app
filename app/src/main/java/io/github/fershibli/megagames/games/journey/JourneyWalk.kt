package io.github.fershibli.megagames.games.journey

import androidx.annotation.StringRes
import io.github.fershibli.megagames.R
import kotlinx.serialization.Serializable
import kotlin.math.abs

/*
 * The walking map of the advanced mode (backlog item 37): the forest seen from above, in
 * squares, where the hero walks between the same seven places of the forest's map of places,
 * talks with the people who live there and opens chests. Pure Kotlin, like the rest of the rules.
 *
 * The places keep their order: each group of enemies stands across the path, so the way on only
 * opens once they are beaten, and a place whose turn has not come yet says which one comes first.
 * Enemies are always in sight and never move: a battle only starts when the player chooses it.
 */

/** A way to walk. Saved with the hero's place: the names never change. */
enum class Dir(val dx: Int, val dy: Int) { UP(0, -1), RIGHT(1, 0), DOWN(0, 1), LEFT(-1, 0) }

/** A square of the walking map: its column and row, from the top left. */
data class Cell(val x: Int, val y: Int) {
    fun next(d: Dir) = Cell(x + d.dx, y + d.dy)

    /** Squares to walk from here to [o] without going round anything. */
    fun steps(o: Cell) = abs(x - o.x) + abs(y - o.y)
}

/**
 * Where the hero stands on the walking map, which way they face, the chests found only on the map
 * that were opened and the people already talked to (by name).
 */
@Serializable
data class Walk(
    val x: Int,
    val y: Int,
    val facing: Dir = Dir.UP,
    val opened: Set<String> = emptySet(),
    val talked: Set<String> = emptySet(),
) {
    val cell: Cell get() = Cell(x, y)
}

/**
 * One of the forest's places on the walking map: the square where its enemies, chest or friend
 * stand ([at]), the square the hero comes to it from ([from]), the flag left after a battle won,
 * where it can be practised again ([flag]), and the friend in trouble behind the enemies
 * ([captive]). [spot] is the place's number in the forest (the same as on the map of places).
 */
class MapSpot(val spot: Int, val at: Cell, val from: Cell, val flag: Cell? = null, val captive: Cell? = null)

/** A chest found only on the walking map (the forest's own chest is one of its places). Opened once. */
class MapChest(val id: String, val at: Cell, val potions: Int = 0, val ethers: Int = 0, val gold: Int = 0)

/**
 * The people who live in the forest, with a few words each. Their names are only what they do,
 * and their words are hints for the way. [potions] is a gift on the first talk.
 */
enum class Villager(@StringRes val label: Int, val at: Cell, val potions: Int = 0) {
    WOODCUTTER(R.string.journey_villager_woodcutter, Cell(4, 17)),
    HERBALIST(R.string.journey_villager_herbalist, Cell(6, 11), potions = 1),
    FISHER(R.string.journey_villager_fisher, Cell(11, 12)),
}

/** Something standing on the map: the hero cannot walk through it, and bumping into it or tapping it meets it. */
sealed interface Thing {
    val cell: Cell

    /** A place's enemies, waiting across the path until the player chooses to fight. */
    data class Foes(val spot: Int, override val cell: Cell) : Thing

    /** The flag of a battle already won: it can be fought again to practise. */
    data class Practice(val spot: Int, override val cell: Cell) : Thing

    /** The forest's chest or its friendly figure (the Curupira), places of the story without a battle. */
    data class Landmark(val spot: Int, override val cell: Cell) : Thing

    /** A chest found only on the map. */
    data class Chest(val chest: MapChest) : Thing {
        override val cell: Cell get() = chest.at
    }

    /** Someone who lives in the forest. */
    data class Person(val villager: Villager) : Thing {
        override val cell: Cell get() = villager.at
    }

    /** The friend in trouble, behind the enemies of a rescue, until the rescue. */
    data class Captive(val spot: Int, override val cell: Cell) : Thing

    /** The sign at the forest's edge: the way back to the village. */
    data class Exit(override val cell: Cell) : Thing
}

/** What someone says: the lines, one after the other, and the potions they gave just now. */
class Talk(val lines: List<Int>, val potions: Int)

object WalkMap {
    /**
     * The forest, one character per square: `T` trees, `.` grass, `,` flowers, `=` the path, `~`
     * the stream, `o` rocks, `b` bushes, `s` tree stumps and `D` the giant boar's den. The path
     * comes in from the village at the bottom left and climbs to the den at the top, passing the
     * same places in the same order as the map of places.
     */
    val ROWS = listOf(
        "TTTTTTTTTTTT~T",
        "TTTTTToDoTTT~T",
        "TTTTTTT=TTTT~T",
        "TTT..bT=T..T~T",
        "TT,.====..,T~T",
        "TT..=.,.s.TT~T",
        "TTTT=TTTTTTT~T",
        "TTTT=.TT.,.T~T",
        "T.b.=.TT..,.~T",
        "T...======..~T",
        "TTTTTTTTT=.T~T",
        "TTTTT..sT=To~T",
        "TTTTT.,..=..~T",
        "TT.,.T...=..~T",
        "TT========.,~T",
        "TT=TT.TTTT..~T",
        "TT=.,bTTTTTT~T",
        "TT=...TTTTTT~T",
        "TT=.,sTTTTTT~T",
        "TT=TTTTTTTTT~T",
    )
    val WIDTH = ROWS[0].length
    val HEIGHT = ROWS.size

    /** Where the hero comes into the forest from the village, and the sign that leads back. */
    val ENTRANCE = Cell(2, 18)
    val EXIT = Cell(2, 19)

    /** The forest's seven places, in their order: the same numbers as on the map of places. */
    val SPOTS = listOf(
        MapSpot(0, Cell(2, 15), Cell(2, 16), flag = Cell(3, 16)),
        MapSpot(1, Cell(5, 15), Cell(5, 14)),
        MapSpot(2, Cell(8, 13), Cell(8, 14)),
        MapSpot(3, Cell(9, 11), Cell(9, 12), flag = Cell(10, 10)),
        MapSpot(4, Cell(7, 9), Cell(8, 9), captive = Cell(6, 9)),
        MapSpot(5, Cell(4, 6), Cell(4, 7), flag = Cell(5, 7)),
        MapSpot(6, Cell(7, 2), Cell(7, 3)),
    )

    /** Two chests off the path, for whoever looks around: small gifts, found once. */
    val CHESTS = listOf(
        MapChest("stream", Cell(11, 15), potions = 1, gold = 15),
        MapChest("nook", Cell(1, 8), ethers = 1, gold = 20),
    )

    /** The squares the hero can walk on: grass, flowers and the path. */
    private const val GROUND = ".,="

    fun tile(c: Cell): Char = ROWS.getOrNull(c.y)?.getOrNull(c.x) ?: 'T'

    fun inside(c: Cell) = c.x in 0 until WIDTH && c.y in 0 until HEIGHT

    /** Whether the square itself can be walked on (before anything standing on it). */
    fun ground(c: Cell) = inside(c) && tile(c) in GROUND

    /** The place's id among all the regions (the forest's are 0 to 6). */
    fun id(spot: Int) = Regions.id(Region.FOREST, spot)

    fun kind(spot: Int): SpotKind = Regions.spot(id(spot)).kind

    /** Everything standing on the map now: enemies not beaten yet, flags of battles won, chests, people and the sign. */
    fun things(w: JourneyWorld): List<Thing> {
        val list = ArrayList<Thing>()
        for (s in SPOTS) {
            val done = id(s.spot) in w.cleared
            when (kind(s.spot)) {
                SpotKind.BATTLE, SpotKind.RESCUE, SpotKind.BOSS -> {
                    if (!done) {
                        list += Thing.Foes(s.spot, s.at)
                        s.captive?.let { list += Thing.Captive(s.spot, it) }
                    } else if (s.flag != null && kind(s.spot) == SpotKind.BATTLE) {
                        list += Thing.Practice(s.spot, s.flag)
                    }
                }
                SpotKind.CHEST, SpotKind.FRIEND -> list += Thing.Landmark(s.spot, s.at)
            }
        }
        for (c in CHESTS) list += Thing.Chest(c)
        for (v in Villager.entries) list += Thing.Person(v)
        list += Thing.Exit(EXIT)
        return list
    }

    fun thingAt(w: JourneyWorld, c: Cell): Thing? = things(w).firstOrNull { it.cell == c }

    /** Whether the hero can step onto [c] now. */
    fun free(w: JourneyWorld, c: Cell) = ground(c) && thingAt(w, c) == null

    /**
     * Where the hero stands: the saved place, or (before the first walk, after a switch to the
     * advanced mode or with an old save) the place that matches the forest's progress.
     */
    fun place(w: JourneyWorld): Walk {
        val saved = w.walk ?: return Walk(start(w).x, start(w).y)
        if (free(w, saved.cell)) return saved
        val s = start(w)
        return saved.copy(x = s.x, y = s.y)
    }

    /**
     * Where a hero new to the map starts: at the forest's entrance with nothing done yet, in front
     * of the first place still to do otherwise, or in front of the den once the forest is done.
     */
    fun start(w: JourneyWorld): Cell {
        val next = SPOTS.firstOrNull { id(it.spot) !in w.cleared } ?: return SPOTS.last().from
        return if (next.spot == 0) ENTRANCE else next.from
    }

    /** The hero's place, kept in the world. */
    private fun at(w: JourneyWorld, walk: Walk) = w.copy(walk = walk)

    /**
     * One step towards [d]. The hero turns that way; the step happens when the square is free. What
     * stands there, if anything, is returned: it is met (a question before a battle, a talk, a chest
     * opened) but nothing starts by itself.
     */
    fun step(w: JourneyWorld, d: Dir): Pair<JourneyWorld, Thing?> {
        val p = place(w)
        val to = p.cell.next(d)
        val thing = thingAt(w, to)
        val moved = if (thing == null && ground(to)) p.copy(x = to.x, y = to.y, facing = d) else p.copy(facing = d)
        return at(w, moved) to thing
    }

    /** The way to walk from [from] to the neighbouring square [to]. */
    fun dirTo(from: Cell, to: Cell): Dir? = Dir.entries.firstOrNull { from.next(it) == to }

    /** Turns the hero to face the neighbouring square [c] (to meet what stands there). */
    fun face(w: JourneyWorld, c: Cell): JourneyWorld {
        val p = place(w)
        val d = dirTo(p.cell, c) ?: return w
        return at(w, p.copy(facing = d))
    }

    /** What stands right in front of the hero, if anything. */
    fun ahead(w: JourneyWorld): Thing? {
        val p = place(w)
        return thingAt(w, p.cell.next(p.facing))
    }

    /**
     * The squares to walk, one by one, to get to [to] (tapped on the map): straight there when it
     * is free, or next to it when something stands there (to meet it). When the way is closed (by
     * enemies across the path), the walk goes as near as it can. Empty when already there.
     */
    fun path(w: JourneyWorld, to: Cell): List<Cell> {
        val start = place(w).cell
        val blocked = things(w).map { it.cell }.toHashSet()
        fun open(c: Cell) = ground(c) && c !in blocked
        // Walk everywhere reachable, keeping where each square was reached from.
        val cameFrom = HashMap<Cell, Cell>()
        val order = ArrayList<Cell>()
        val queue = ArrayDeque<Cell>()
        queue += start
        cameFrom[start] = start
        while (queue.isNotEmpty()) {
            val c = queue.removeFirst()
            order += c
            for (d in Dir.entries) {
                val n = c.next(d)
                if (n !in cameFrom && open(n)) {
                    cameFrom[n] = c
                    queue += n
                }
            }
        }
        val goals: Set<Cell> = if (open(to) || to == start) setOf(to) else Dir.entries.map { to.next(it) }.filter { open(it) }.toSet()
        // The first goal reached is the nearest; with none reachable, the reachable square closest to the target.
        val end = order.firstOrNull { it in goals } ?: order.minBy { it.steps(to) }
        val way = ArrayList<Cell>()
        var c = end
        while (c != start) {
            way += c
            c = cameFrom.getValue(c)
        }
        way.reverse()
        return way
    }

    /** One step of a walk to the neighbouring square [c], facing the way it goes. */
    fun moveTo(w: JourneyWorld, c: Cell): JourneyWorld {
        val p = place(w)
        val d = dirTo(p.cell, c) ?: return w
        return if (free(w, c)) at(w, p.copy(x = c.x, y = c.y, facing = d)) else at(w, p.copy(facing = d))
    }

    /** Whether the hero stands next to [t] (and can meet it). */
    fun beside(w: JourneyWorld, t: Thing) = place(w).cell.steps(t.cell) == 1

    /** The forest's first place not done yet (the one whose turn it is), or none with the forest done. */
    fun toDo(w: JourneyWorld): MapSpot? = SPOTS.firstOrNull { id(it.spot) !in w.cleared }

    /** What stands at the place whose turn it is: its enemies, or the chest or friend. */
    fun next(w: JourneyWorld): Thing? {
        val s = toDo(w) ?: return null
        return things(w).firstOrNull { (it is Thing.Foes && it.spot == s.spot) || (it is Thing.Landmark && it.spot == s.spot) }
    }

    /**
     * Things within [radius] squares of the hero, nearest first: what the "Where am I?" card tells
     * (and what a screen reader can walk to). The place whose turn it is always comes too, last when
     * it is farther away, so the way on is never missing.
     */
    fun nearby(w: JourneyWorld, radius: Int = 6): List<Thing> {
        val here = place(w).cell
        val near = things(w).filter { it.cell.steps(here) <= radius }.sortedBy { it.cell.steps(here) }
        val next = next(w)
        return if (next == null || next in near) near else near + next
    }

    /** The forest's place nearest the hero, to say where they are ("near the Clearing"). */
    fun nearestSpot(w: JourneyWorld): MapSpot {
        val here = place(w).cell
        return SPOTS.minBy { it.at.steps(here) }
    }

    /** Opens a chest found on the map: its gifts come once (what does not fit in a full bag is sold). */
    fun openChest(w: JourneyWorld, c: MapChest): JourneyWorld {
        val p = place(w)
        if (c.id in p.opened) return w
        return Journey.stow(at(w, p.copy(opened = p.opened + c.id)).copy(gold = w.gold + c.gold), c.potions, c.ethers)
    }

    fun opened(w: JourneyWorld, c: MapChest) = c.id in place(w).opened

    /**
     * Talks with [v]: what they say depends on how far the forest has gone, and a gift comes on
     * the first talk only. The talk is kept, so the gift never comes twice.
     */
    fun talk(w: JourneyWorld, v: Villager): Pair<JourneyWorld, Talk> {
        val p = place(w)
        val first = v.name !in p.talked
        val lines = when (v) {
            Villager.WOODCUTTER -> if (id(0) in w.cleared) listOf(R.string.journey_talk_woodcutter_3) else listOf(R.string.journey_talk_woodcutter_1, R.string.journey_talk_woodcutter_2)
            Villager.HERBALIST -> if (first) listOf(R.string.journey_talk_herbalist_1) else listOf(R.string.journey_talk_herbalist_2)
            Villager.FISHER -> if (id(4) in w.cleared) listOf(R.string.journey_talk_fisher_2) else listOf(R.string.journey_talk_fisher_1)
        }
        val gift = if (first) v.potions else 0
        val talked = at(w, p.copy(talked = p.talked + v.name))
        return Journey.stow(talked, gift, 0) to Talk(lines, gift)
    }
}
