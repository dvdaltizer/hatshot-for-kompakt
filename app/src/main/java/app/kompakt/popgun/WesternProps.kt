package app.kompakt.popgun

import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Dry Gulch's scenery that answers back when it's shot ([Prop]). The General Store's sacks spill, its eggs roll out,
 * its clock and shelf goods are shot off, and its till rings; the Rusty Spur's mirror cracks, its glasses go, its keg
 * leaks and its spittoon goes flying; the bank's money bags burst (and come back) and its sign breaks in two; the
 * jailhouse's trough and barrels are stove in and leak, and its sign breaks too.
 *
 * Made for E Ink: nothing here moves. Each piece has at most two pictures after it's shot, the moment it's hit and how
 * it's left, and each is drawn over the stage as it would look without that piece ([WesternScenes]' bare pictures), so
 * whatever was behind it shows. Positions are game pixels on the Kompakt's 160 × 266 grid.
 */
object WesternProps {
    const val OATS = "oats"
    const val RICE = "rice"
    const val EGGS = "eggs"
    const val TILL = "till"
    const val BAG = "money bag"
    const val TROUGH = "trough"
    const val BARRELS = "barrels"
    const val CLOCK = "clock"
    const val SHELF = "shelf goods"
    const val MIRROR = "mirror"
    const val GLASS = "glass"
    const val KEG = "keg"
    const val SPITTOON = "spittoon"
    const val SIGN = "bank sign"
    const val JAIL_SIGN = "jail sign"

    // ---- Where everything is. ----

    /** The General Store's two sacks out front, and how long one takes to run out. */
    private const val SACK_W = 27
    private const val SACK_H = 34
    private const val POUR_MS = 1400
    /** The crate of eggs, the eggs it lets out over the floor to its left, and how long they take to stop. */
    private val CRATE = Box(116, 208, 42, 30)
    private const val ROLL_MS = 700
    /** The till's case on the counter, and everything its pictures cover: the drawer out, the bell's lines. */
    private val TILL_BOX = Box(74, 122, 34, 24)
    private val TILL_AREA = Box(72, 118, 38, 33)
    /** A rung till stays rung this long, then shows its new number. */
    private const val RING_MS = 350
    private val CLOCK_BOX = Box(70, 31, 21, 21)

    /** The Rusty Spur's glasses on the shelf behind the bar, its mirror, keg and spittoon. */
    val GLASS_XS = listOf(25, 47, 106, 136)
    private val MIRROR_BOX = Box(72, 94, 18, 18)
    val KEG_BOX = Box(44, 224, 18, 15)
    val SPITTOON_BOX = Box(28, 231, 9, 8)
    /** Something holed that holds water runs out for this long; after that there's only the puddle. */
    private const val LEAK_MS = 1500

    /** Where the bank's three money bags stand, in a row in front of the strongbox, and how long one's away. */
    val BAG_XS = listOf(112, 128, 144)
    const val BAG_Y = 223
    private const val BAG_BACK_MS = 4000
    private val BANK_SIGN = Box(30, 27, 100, 13)
    /** Where it breaks, across from its left end. */
    private const val BANK_BREAK = 46

    private val JAIL_SIGN_BOX = Box(60, 22, 40, 16)
    private const val JAIL_BREAK = 20
    private val TROUGH_BOX = Box(4, 212, 36, 27)
    private val BARRELS_BOX = Box(120, 207, 36, 32)

    /** A sign that breaks hangs this much lower at the break. */
    private const val SAG = 7

    // ---- Each stage's props. ----

    /** The General Store: the sacks and the eggs spill, once, for a few points; the till rings every time, for fun. */
    fun store(): List<Prop> = listOf(
        Prop(OATS, Box(0, 204, SACK_W, SACK_H), points = 20, settles = POUR_MS, sound = Fx.Spill),
        Prop(RICE, Box(27, 204, SACK_W, SACK_H), points = 20, settles = POUR_MS, sound = Fx.Spill),
        Prop(EGGS, CRATE, points = 20, area = Box(94, 208, 64, 31), settles = ROLL_MS, sound = Fx.Crack),
        Prop(TILL, TILL_BOX, again = true, area = TILL_AREA, settles = RING_MS, money = true, sound = Fx.Till),
        // The clock comes off the wall and the goods off the shelves, and none of it comes back.
        Prop(CLOCK, CLOCK_BOX, points = 20, sound = Fx.Ting),
    ) + shelfGoods(points = 10)

    /** The Rusty Spur: things to break for a few points, none of them mending. */
    fun saloon(): List<Prop> = listOf(
        Prop(MIRROR, MIRROR_BOX, points = 20, sound = Fx.Crack),
        Prop(KEG, KEG_BOX, points = 20, area = Box(34, 222, 38, 17), settles = LEAK_MS, sound = Fx.Water),
        Prop(SPITTOON, SPITTOON_BOX, points = 10, sound = Fx.Ting),
    ) + GLASS_XS.map { Prop(GLASS, Box(it - 1, 106, 7, 8), points = 10) }

    /** The bank: the money bags burst and are back a few seconds later; the sign breaks in two and stays broken. */
    fun bank(): List<Prop> = BAG_XS.map { Prop(BAG, Box(it, BAG_Y, 16, 16), points = 20, back = BAG_BACK_MS, money = true, sound = Fx.Jingle) } +
        Prop(SIGN, BANK_SIGN, points = 20, sound = Fx.Crack, area = Box(BANK_SIGN.x, BANK_SIGN.y, BANK_SIGN.w, BANK_SIGN.h + SAG + 1))

    /** The jailhouse: the trough and the barrels are stove in and stand there leaking; the sign on the roof breaks. */
    fun jail(): List<Prop> = listOf(
        Prop(TROUGH, TROUGH_BOX, points = 20, area = Box(2, 210, 40, 29), settles = LEAK_MS, sound = Fx.Water),
        Prop(BARRELS, BARRELS_BOX, points = 20, area = Box(112, 205, 48, 34), settles = LEAK_MS, sound = Fx.Water),
        Prop(JAIL_SIGN, JAIL_SIGN_BOX, points = 20, sound = Fx.Crack, area = Box(JAIL_SIGN_BOX.x, JAIL_SIGN_BOX.y, JAIL_SIGN_BOX.w, JAIL_SIGN_BOX.h + SAG + 1)),
    )

    /** The goods on the store's shelves, as [WesternScenes] stocks them: jars, cartons and little sacks. */
    private fun shelfGoods(points: Int): List<Prop> = listOf(
        // The left shelves, board by board; the third board is left for the cans.
        Box(7, 35, 7, 13), Box(16, 35, 7, 13), Box(25, 35, 7, 13),
        Box(6, 59, 12, 11), Box(20, 56, 12, 14),
        Box(5, 98, 14, 16), Box(19, 98, 14, 16),
        // The right: two cartons, one on the other, that go together; three jars; a jar and a carton.
        Box(128, 30, 26, 18),
        Box(129, 55, 7, 15), Box(138, 55, 7, 15), Box(147, 55, 7, 15),
        Box(128, 98, 12, 16), Box(142, 101, 12, 13),
    ).map { Prop(SHELF, it, points = points) }

    // ---- Pictures. ----

    private val made = HashMap<String, Sprite>()

    /**
     * What [s] looks like now over its [Prop.area], or null while it's whole and the stage's own picture shows it.
     * [bare] is the stage drawn without any of its props.
     */
    fun picture(s: PropState, bare: Pad): Sprite? {
        if (s.step == 0) return null
        val prop = s.prop
        val b = prop.box
        val settled = s.step == 2
        val key = when (prop.name) {
            OATS, RICE -> "${prop.name} $settled ${holeX(s)}"
            TILL -> "till $settled ${tillShows(s)}"
            else -> "${prop.name} ${b.x} ${b.y} $settled"
        }
        return made.getOrPut(key) {
            val p = Pad(G.W, G.H).also { it.paste(bare, 0, 0) }
            when (prop.name) {
                OATS, RICE -> sack(p, s, settled)
                EGGS -> eggs(p, bare, settled)
                TILL -> WesternScenes.till(p, tillShows(s).toString(), rung = !settled)
                // Shot off the wall, the clock leaves its nail.
                CLOCK -> p.box(80, 33, 1, 2)
                MIRROR -> {
                    p.card(b.x, b.y, b.w, b.h)
                    val cx = b.x + 9; val cy = b.y + 9
                    for ((x, y) in listOf(1 to 2, 8 to 1, 16 to 3, 16 to 11, 13 to 16, 4 to 16, 1 to 10)) p.line(cx, cy, b.x + x, b.y + y)
                    p.line(b.x + 5, b.y + 5, b.x + 7, b.y + 3); p.line(b.x + 13, b.y + 6, b.x + 15, b.y + 8); p.line(b.x + 6, b.y + 12, b.x + 8, b.y + 14)
                }
                KEG -> {
                    p.stamp(WesternScenes.BARREL, b.x, b.y)
                    leak(p, b.x + 12, b.y + 8, b.y + b.h - 1, settled, 7, hole = true)
                }
                TROUGH -> { trough(p, broken = true); leak(p, 21, 225, 238, settled, 12) }
                BARRELS -> {
                    barrels(p, broken = true)
                    leak(p, 126, 232, 238, settled, 5)
                    leak(p, 147, 233, 238, settled, 6)
                }
                SIGN -> sign(p, b, BANK_BREAK) { it.card(b.x, b.y, b.w, b.h); it.outline(b.x + 2, b.y + 2, b.w - 4, b.h - 4); it.text("DRY GULCH BANK", 38, 30) }
                JAIL_SIGN -> sign(p, b, JAIL_BREAK) { it.card(b.x, b.y, b.w, b.h); it.outline(b.x + 2, b.y + 2, b.w - 4, b.h - 4); it.west("JAIL", 65, 26) }
                // The shelf goods, the glasses, the spittoon and a burst money bag are simply gone.
                else -> Unit
            }
            p.cut(prop.area)
        }
    }

    /** The stage's crate of TNT: gone ([step] -1), or being pushed back in from the left ([step] 0, then 1). */
    val TNT = Box(4, 158, 32, 20)
    val TNT_AREA = Box(0, 158, 40, 20)
    fun tnt(step: Int, bare: Pad): Sprite = made.getOrPut("tnt $step") {
        val p = Pad(G.W, G.H).also { it.paste(bare, 0, 0) }
        if (step >= 0) WesternScenes.crate(p, TNT.x - if (step == 0) 20 else 9, TNT.y, TNT.w, TNT.h, "TNT")
        p.cut(TNT_AREA)
    }

    private fun Pad.cut(b: Box) = Sprite(b.w, b.h, IntArray(b.w * b.h) { i -> if (get(b.x + i % b.w, b.y + i / b.w)) INK else PAPER })

    // ---- The sacks: a hole where the shot went in, the grain running out into a heap, the sack sinking as it empties.

    /** How far down a sack its hole is: above the word on it, so the word can still be read. */
    private const val HOLE_Y = 10
    private const val SLUMP = 5

    /** The hole goes where the shot did, as near as the cloth allows. */
    private fun holeX(s: PropState) = s.hitX.coerceIn(s.prop.box.x + 5, s.prop.box.x + s.prop.box.w - 7)

    private fun sack(p: Pad, s: PropState, settled: Boolean) {
        val b = s.prop.box
        val oats = s.prop.name == OATS
        val drop = if (settled) SLUMP else 2
        WesternScenes.sack(p, b.x, b.y + b.h, b.w, b.h - drop, s.prop.name.uppercase())
        val floor = b.y + b.h - 1
        val hx = holeX(s)
        val hy = b.y + HOLE_Y + drop
        for (x in hx..hx + 1) { p.dot(x, hy - 1); p.dot(x, hy + 1); p.dot(x, hy, false) }
        p.dot(hx - 1, hy); p.dot(hx + 2, hy)
        // The heap in front of the sack: a little one while it pours, all of it once it's run out.
        val mx = hx.coerceIn(b.x + 11, b.x + b.w - 12)
        val part = if (settled) 1f else 0.45f
        val half = (4 + 7 * part).roundToInt()
        val tall = 2 + 5 * part
        fun high(i: Int): Int {
            if (i < -half || i > half) return 0
            val u = i / (half + 0.5)
            return maxOf(1, (tall * sqrt(1.0 - u * u)).roundToInt())
        }
        if (!settled) {
            // The grain still running from the hole down onto the heap.
            val to = floor - high(hx - mx)
            p.box(hx - 1, hy + 2, 4, to - hy - 1, false)
            for (x in hx..hx + 1) for (y in hy + 1..to) {
                val on = if (oats) Math.floorMod(y + (x - hx) * 2, 4) < 2 else Math.floorMod(y + (x - hx), 2) == 0
                if (on) p.dot(x, y)
            }
        }
        for (i in -half..half) {
            val h = high(i)
            val open = min(high(i - 1), high(i + 1))
            for (j in 0 until h) {
                val rim = j == h - 1 || j >= open
                val grain = !rim && j > 0 && (if (oats) Math.floorMod(i * 3 + j * 5, 7) == 0 else Math.floorMod(i * 5 + j * 3, 6) == 0)
                p.dot(mx + i, floor - j, rim || grain)
            }
        }
    }

    // ---- The eggs: the crate's near corner stove in, and the eggs rolling out of it over the floor, to stay there.

    private val EGG_UP = art("""
        .###.
        #ooo#
        #ooo#
        #ooo#
        #ooo#
        #ooo#
        .###.
    """)
    private val EGG_SIDE = art("""
        .#####.
        #ooooo#
        #ooooo#
        #ooooo#
        .#####.
    """)

    private fun eggs(p: Pad, bare: Pad, settled: Boolean) {
        val x0 = CRATE.x; val y0 = CRATE.y
        WesternScenes.crate(p, x0, y0, CRATE.w, CRATE.h, "EGGS")
        // A ragged bite out of the bottom-left corner: everything this side of a jagged line is gone.
        val jag = listOf(1 to 15, 5 to 18, 4 to 21, 9 to 22, 8 to 25, 13 to 25, 12 to 28, 16 to 29)
        val edge = Pad(CRATE.w, CRATE.h)
        for (k in 0 until jag.size - 1) edge.line(jag[k].first, jag[k].second, jag[k + 1].first, jag[k + 1].second)
        for (y in 0 until CRATE.h) {
            val far = (0 until CRATE.w).lastOrNull { edge.get(it, y) } ?: continue
            for (x in 0 until far) p.dot(x0 + x, y0 + y, bare.get(x0 + x, y0 + y))
        }
        for (y in 0 until CRATE.h) for (x in 0 until CRATE.w) if (edge.get(x, y)) p.dot(x0 + x, y0 + y)
        // A split board hanging off it.
        p.line(x0 + 18, y0 + 28, x0 + 22, y0 + 24); p.line(x0 + 20, y0 + 29, x0 + 25, y0 + 26)
        val floor = y0 + CRATE.h - 1
        if (settled) for (x in listOf(95, 102, 109)) p.stamp(EGG_SIDE, x, floor - EGG_SIDE.h + 1)
        else {
            p.stamp(EGG_UP, 103, floor - EGG_UP.h + 1)
            p.stamp(EGG_SIDE, 109, floor - EGG_SIDE.h + 1)
        }
    }

    // ---- The till: every shot rings it up, with a new number on it.

    /** What the till's display reads: 5 to begin with, and something else after every shot. */
    fun tillShows(s: PropState): Int {
        if (s.times == 0) return 5
        val now = 1 + s.roll % 99
        val before = if (s.times == 1) 5 else 1 + s.rolled % 99
        return if (now == before) now % 99 + 1 else now
    }

    // ---- Things that leak: a hole, what runs out of it to the floor, then only the puddle it left.

    private fun leak(p: Pad, x: Int, y: Int, floor: Int, settled: Boolean, spread: Int, hole: Boolean = false) {
        if (hole) { p.box(x - 1, y - 1, 4, 3); p.box(x, y, 2, 1, false) }
        if (!settled) {
            p.box(x - 1, y + 1, 4, floor - y - 1, false)
            for (yy in y + 1 until floor) for (xx in x..x + 1) if (Math.floorMod(yy + (xx - x), 3) != 0) p.dot(xx, yy)
        }
        // The puddle: a thin flat pool, small while it's still running, its full size once it has.
        val half = if (settled) spread else maxOf(2, spread / 2)
        p.box(x - half, floor, half * 2 + 2, 1)
        if (half > 3) { p.box(x - half + 2, floor - 1, half * 2 - 2, 1, false); p.dot(x - half + 1, floor - 1); p.dot(x + half, floor - 1) }
    }

    // ---- The jailhouse's water trough and barrels, whole or stove in.

    fun trough(p: Pad, broken: Boolean) {
        p.card(4, 212, 36, 16)
        p.outline(6, 214, 32, 2)
        p.card(8, 228, 4, 11); p.card(32, 228, 4, 11)
        p.box(8, 219, 28, 1); p.box(8, 223, 28, 1)
        if (!broken) return
        // Split down the middle: a ragged gap, the boards each side knocked out of line, one hanging off.
        p.box(18, 213, 6, 14, false)
        for ((x0, y0, x1, y1) in listOf(listOf(18, 212, 16, 216), listOf(16, 216, 19, 221), listOf(19, 221, 17, 227),
            listOf(24, 212, 25, 217), listOf(25, 217, 23, 222), listOf(23, 222, 25, 227))) p.line(x0, y0, x1, y1)
        p.box(26, 222, 10, 1, false); p.box(26, 224, 10, 1)
        p.box(8, 219, 9, 1, false); p.box(8, 220, 9, 1)
        p.line(19, 228, 15, 236); p.line(20, 228, 16, 236)
    }

    fun barrels(p: Pad, broken: Boolean) {
        p.stamp(WesternScenes.BARREL, 120, 222); p.stamp(WesternScenes.BARREL, 138, 222); p.stamp(WesternScenes.BARREL, 129, 207)
        if (!broken) return
        // A stave stove in on each of the two below, and the one on top cracked across.
        for ((x, y) in listOf(124 to 227, 145 to 228)) {
            p.box(x, y, 6, 5, false)
            p.line(x, y, x + 2, y + 2); p.line(x + 2, y + 2, x, y + 4); p.line(x + 5, y, x + 3, y + 2); p.line(x + 3, y + 2, x + 5, y + 4)
        }
        p.line(133, 210, 137, 214); p.line(137, 214, 135, 217); p.line(135, 217, 140, 220)
    }

    // ---- A sign that's shot breaks in two: the left half stays up, the right drops at the break and hangs by its far
    // end. [p] already shows the stage without the sign, so wherever it was and isn't now, what's behind it shows.

    private fun sign(p: Pad, b: Box, at: Int, whole: (Pad) -> Unit) {
        val sign = Pad(G.W, G.H).also(whole)
        for (i in 0 until b.w) {
            val gap = i - at
            if (gap in 0..3) continue
            val jag = if (gap == -1 || gap == 4) 3 else if (gap == -2 || gap == 5) 1 else 0
            val dy = if (gap < 0) 0 else (SAG - (i - at) * SAG / (b.w - at))
            for (j in 0 until b.h) {
                if (jag > 0 && (j + i) % 4 < jag) continue
                p.dot(b.x + i, b.y + j + dy, sign.get(b.x + i, b.y + j))
            }
        }
    }
}
