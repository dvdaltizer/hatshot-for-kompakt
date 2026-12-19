package app.kompakt.popgun

import app.kompakt.popgun.WesternArt.Mood
import app.kompakt.popgun.WesternScenes.crag
import app.kompakt.popgun.WesternScenes.dust
import app.kompakt.popgun.WesternScenes.planks
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The story's pictures, drawn when a page is opened. The snails are the game's own sprites seen close up, two or three
 * pad pixels to each of theirs, in front of scenery drawn the way the stages are, so a page and a stage look like the
 * same game. Each page is a few frames that differ only in small places (a blink, a wave of the feelers), so the panel
 * redraws only those.
 */
object Story {
    private const val W = G.W
    private const val H = Flip.PAGE_H

    private val HEART = art("""
        .##.##.
        #######
        #######
        .#####.
        ..###..
        ...#...
    """)

    /** Belle's bow by itself, close in. */
    private val LOST_BOW = ArtRows(WesternArt.BOW_ALONE.rows.drop(1).map { it.substring(6, 18) })

    /** Hank from the neck up, for his poster. */
    private val MUGSHOT = ArtRows(WesternArt.rows("bandana").rows.take(23))

    private fun page(draw: Pad.() -> Unit) = Pad(W, H).apply(draw)

    private fun Pad.snail(name: String, mood: Mood, x: Int, y: Int, scale: Int = 3, flip: Boolean = false) =
        stamp(WesternArt.rows(name, mood), x, y, WesternArt.isOutlaw(name), scale, flip)

    /** What somebody says, in a box with a point toward whoever said it. */
    private fun Pad.says(text: String, x: Int, y: Int, toX: Int, toY: Int) {
        val w = West.cells(text) + 12
        val h = 19
        box(x + 2, y, w - 4, h, false); box(x, y + 2, w, h - 4, false); box(x + 1, y + 1, w - 2, h - 2, false)
        box(x + 2, y, w - 4, 1); box(x + 2, y + h - 1, w - 4, 1); box(x, y + 2, 1, h - 4); box(x + w - 1, y + 2, 1, h - 4)
        dot(x + 1, y + 1); dot(x + w - 2, y + 1); dot(x + 1, y + h - 2); dot(x + w - 2, y + h - 2)
        val down = toY > y
        val from = if (down) y + h - 1 else y
        val cx = toX.coerceIn(x + 8, x + w - 8)
        val n = abs(toY - from).coerceAtLeast(1)
        for (j in 0..n) {
            val l = cx - 4 + (toX - (cx - 4)) * j / n
            val r = cx + 4 + (toX - (cx + 4)) * j / n
            val yy = if (down) from + j else from - j
            box(l, yy, r - l + 1, 1, false)
            dot(l, yy); dot(r, yy)
        }
        west(text, x + 6, y + 5)
    }

    private fun Pad.ray(cx: Int, cy: Int, degrees: Int, from: Int, to: Int) {
        val a = degrees * PI / 180
        line((cx + from * cos(a)).toInt(), (cy + from * sin(a)).toInt(), (cx + to * cos(a)).toInt(), (cy + to * sin(a)).toInt())
    }

    /** A spoked wheel; [turn] is 0 or 1, for the two pictures of it going round. */
    private fun Pad.wheel(cx: Int, cy: Int, r: Int, turn: Int) {
        disc(cx, cy, r, false)
        ring(cx, cy, r); ring(cx, cy, r - 1)
        for (i in 0 until 4) {
            val a = (i * 45 + turn * 22) * PI / 180
            val dx = ((r - 2) * cos(a)).toInt(); val dy = ((r - 2) * sin(a)).toInt()
            line(cx - dx, cy - dy, cx + dx, cy + dy)
        }
        disc(cx, cy, 2)
    }

    private fun Pad.picket(x: Int, top: Int, bottom: Int) {
        box(x + 1, top + 3, 5, bottom - top - 3, false)
        box(x + 2, top + 2, 3, 1, false); dot(x + 3, top + 1, false)
        box(x, top + 3, 1, bottom - top - 3); box(x + 6, top + 3, 1, bottom - top - 3)
        line(x, top + 3, x + 3, top); line(x + 3, top, x + 6, top + 3)
    }

    /** A swing door: a frame with slats across it. */
    private fun Pad.door(x: Int, y: Int, w: Int, h: Int) {
        card(x, y, w, h)
        var j = y + 6
        while (j < y + h - 3) { box(x + 2, j, w - 4, 1); j += 6 }
    }

    /**
     * The trail a snail leaves: a pale band with dotted edges, wandering a little and closing up as it goes away,
     * with a glint on it here and there. [glint] picks which glints are lit.
     */
    private fun Pad.trail(x0: Int, y0: Int, x1: Int, y1: Int, wide: Int, glint: Int) {
        val n = abs(y1 - y0)
        fun at(i: Int): Triple<Int, Int, Int> {
            val t = i.toFloat() / n
            return Triple(x0 + ((x1 - x0) * t).toInt() + (3 * sin(t * 9.0)).toInt(), y0 + ((y1 - y0) * t).toInt(), (wide * (1 - t * 0.6f)).toInt())
        }
        for (i in 0..n) {
            val (x, y, half) = at(i)
            box(x - half + 1, y, half * 2 - 1, 1, false)
            if (i % 3 != 2) { dot(x - half, y); dot(x + half, y) }
        }
        for (i in 0..n) if (i % 14 == 4 + glint * 7) {
            val (x, y, _) = at(i)
            box(x - 2, y, 5, 1); box(x, y - 2, 1, 5)
        }
    }

    // ---- The pages. ----

    /** A fine morning in Dry Gulch: Mosey, the new deputy, and Belle by her fence. */
    private fun meet(belle: String = "belle", her: Mood = Mood.PLAIN, mosey: Mood = Mood.PLAIN) = page {
        ring(80, 24, 11)
        for (a in 0 until 12) ray(80, 24, a * 30, 15, 20)
        stamp(WesternScenes.CLOUD, 8, 30); stamp(WesternScenes.CLOUD, 126, 14)
        box(0, 132, W, 1); box(0, 133, W, 2, false); box(0, 135, W, 1)
        box(0, 154, W, 1); box(0, 155, W, 2, false); box(0, 157, W, 1)
        var x = 3
        while (x < W) { picket(x, 118, 176); x += 12 }
        box(0, 182, W, 1)
        dust(0, 183, W, 5, 5)
        snail("mosey", mosey, 2, 62)
        snail(belle, her, 86, 62, flip = true)
    }

    val MEET get() = Flip(intArrayOf(0, 0, 0, 1, 0, 1, 0, 0, 2, 0, 0, 0, 3, 0),
        listOf(meet(), meet("belle waving"), meet(her = Mood.BLINK), meet(mosey = Mood.BLINK)))

    /** Hank and the back of his wagon, with Belle in it. He's a good deal bigger than she is. */
    private fun grabbed(belle: String) = page {
        box(0, 22, W, 1)
        planks(0, 23, W, 128, 8)
        box(0, 150, W, 1)
        dust(0, 152, W, 36, 9)
        snail(belle, Mood.SCARED, 106, 74, scale = 2)
        card(92, 124, 68, 42)
        for (y in listOf(132, 140, 148, 156)) box(93, y, 66, 1)
        for ((x, y) in listOf(112 to 125, 142 to 133, 104 to 141, 150 to 149, 126 to 157)) box(x, y, 1, 7)
        wheel(130, 174, 13, 0)
        says("HELP!", 100, 48, 128, 73)
        snail("bandana", Mood.MEAN, 2, 64)
    }

    val GRABBED get() = Flip(intArrayOf(0, 1), listOf(grabbed("belle"), grabbed("belle waving")))

    /** The General Store from the street, and its storekeeper pointing you in. [swing] tips the OPEN sign. */
    private fun store(swing: Int) = page {
        stamp(WesternScenes.CLOUD, 118, 2)
        // The false front and its sign.
        card(2, 10, 156, 140)
        card(10, 14, 140, 18); outline(12, 16, 136, 14)
        west("GENERAL STORE", 30, 19)
        planks(3, 32, 154, 92, 7)
        // The big window, with goods in it.
        card(8, 42, 62, 56); outline(10, 44, 58, 52)
        box(12, 46, 54, 48, false)
        text("SALE", 27, 49)
        box(12, 79, 54, 2)
        for (i in 0 until 4) { card(15 + i * 12, 64, 8, 15); box(16 + i * 12, 62, 6, 2) }
        disc(38, 88, 6, false); ring(38, 88, 6); line(38, 88, 43, 84); line(38, 88, 44, 88)
        // The door, with its glass and the sign hung in it.
        card(94, 46, 40, 78); outline(96, 48, 36, 76)
        box(99, 51, 30, 32, false)
        shade(99, 51, 30, 32) { i, j -> i % 4 == 0 && j % 4 == 0 }
        line(108, 54, 114, 50); line(120, 54, 114, 50)
        val tip = if (swing == 0) 0 else 1
        card(103, 54 + tip, 22, 10 - tip * 2)
        text("OPEN", 104, 56)
        box(126, 88, 3, 3)
        // The boardwalk.
        box(0, 124, W, 2)
        var x = 6
        while (x < W + 30) { line(x, 126, x - 12, 150); x += 18 }
        box(0, 150, W, 1)
        dust(0, 152, W, 36, 3)
        snail("barkeep", Mood.SCARED, 2, 66)
        says("IN THERE!", 64, 130, 52, 112)
    }

    val STORE get() = Flip(intArrayOf(0, 0, 1, 1), listOf(store(0), store(1)))

    /** The bank: columns, its name up top, the door open, a money bag on the step, and the clerk in a state. */
    private fun bank(roll: Int) = page {
        // The roof, and the name in it.
        line(4, 30, 80, 4); line(156, 30, 80, 4); box(4, 30, 153, 1)
        card(4, 31, 153, 6)
        west("BANK", 64, 15)
        // The front, between columns.
        box(4, 37, 153, 1)
        for (cx in listOf(8, 44, 98, 134)) {
            card(cx, 37, 18, 4); card(cx + 3, 41, 12, 89); card(cx, 130, 18, 4)
            for (f in listOf(6, 9, 12)) box(cx + f, 43, 1, 85)
        }
        // The door, open, and dark inside.
        card(62, 52, 36, 82); box(65, 55, 30, 79, false)
        shade(65, 55, 30, 79) { i, j -> i % 3 == 0 && j % 3 == 0 }
        outline(64, 54, 32, 80)
        // Steps.
        card(0, 134, W, 6); card(0, 140, W, 6); card(0, 146, W, 6)
        dust(0, 154, W, 34, 17)
        // A money bag dropped on the step, and a coin rolling off it.
        stamp(WesternArt.MONEY_BAG, 116, 119, false, 1)
        val cx = 140 + roll * 8; val cy = 130 + roll * 6
        disc(cx, cy, 4, false); ring(cx, cy, 4); box(cx - 1, cy - 1, 3, 3)
        snail("banker", Mood.SCARED, 2, 66)
        says("THE GOLD!", 58, 140, 52, 116)
    }

    val BANK get() = Flip(intArrayOf(0, 1), listOf(bank(0), bank(1)))

    /** The step of the Rusty Spur: Belle's bow, and the trail the gang left going in. */
    private fun bow(glint: Int) = page {
        card(18, 2, 124, 16)
        west("THE RUSTY SPUR", 27, 6)
        box(0, 20, W, 1)
        planks(0, 21, 46, 119, 8); planks(114, 21, 46, 119, 8)
        // The doorway, dark inside, and the doors.
        card(46, 20, 68, 121); outline(48, 22, 64, 119)
        shade(50, 24, 60, 116) { i, j -> i % 4 == 0 && j % 4 == 0 }
        door(49, 58, 29, 52); door(82, 58, 29, 52)
        // Hank's poster.
        card(2, 34, 42, 66)
        text("WANTED", 6, 37)
        box(5, 46, 36, 1)
        stamp(MUGSHOT, 11, 50, true)
        box(7, 80, 32, 1)
        box(10, 86, 26, 1); box(14, 92, 18, 1)
        // The boardwalk.
        box(0, 140, W, 2)
        var x = 8
        while (x < W + 30) { line(x, 142, x - 16, H - 1); x += 20 }
        box(0, 163, W, 1); box(0, 164, W, 2, false); box(0, 166, W, 1)
        trail(26, H - 1, 80, 142, 9, glint)
        stamp(LOST_BOW, 96, 148, false, 3)
    }

    val BOW get() = Flip(intArrayOf(0, 0, 1, 1), listOf(bow(0), bow(1)))

    /** The way into Buzzard Canyon, and who it's named for. */
    private fun canyon(flap: Int) = page {
        ring(126, 26, 9)
        crag(-6, 36, 58, 95, 3); crag(108, 48, 58, 83, 5)
        box(0, 130, W, 1)
        dust(0, 132, W, 56, 11)
        trail(112, H - 1, 84, 131, 10, flap)
        card(18, 122, 6, 66)
        card(2, 94, 72, 28)
        west("BUZZARD", 10, 98); west("CANYON", 14, 109)
        stamp(if (flap == 0) WesternArt.BUZZARD_UP else WesternArt.BUZZARD_DOWN, 50, 6, true, 2)
    }

    val CANYON get() = Flip(intArrayOf(0, 0, 1, 1), listOf(canyon(0), canyon(1)))

    /** The side of a passenger car going by, and Belle at its window. */
    private fun window(belle: String, turn: Int) = page {
        box(0, 20, W, 3)
        var x = 0
        while (x < W) { box(x, 26, 1, 126); x += 10 }
        box(22, 28, 116, 118, false)
        shade(28, 34, 104, 106) { i, j -> i % 6 == 0 && j % 6 == 0 }
        within(26, 32, 108, 110) { snail(belle, Mood.SCARED, 44, 42) }
        outline(22, 28, 116, 118); outline(23, 29, 114, 116); outline(25, 31, 110, 112)
        card(18, 146, 124, 5)
        box(0, 154, W, 2)
        wheel(34, 177, 15, turn); wheel(126, 177, 15, turn)
        for (y in listOf(163, 171, 181)) { box(60 + turn * 8, y, 14, 1); box(86 - turn * 6, y + 3, 9, 1) }
        says("HELP!", 100, 2, 98, 38)
    }

    val WINDOW get() = Flip(intArrayOf(0, 1), listOf(window("belle", 0), window("belle waving", 1)))

    /** The old jail: a stone wall, one window, and Belle behind its bars. */
    private fun jail(belle: String) = page {
        var y = 24
        var row = 0
        while (y < H) {
            box(0, y, W, 1)
            var x = (row % 2) * 12
            while (x < W) { box(x, y, 1, 10); x += 24 }
            y += 10; row++
        }
        card(44, 4, 72, 17)
        west("JAIL", 64, 8)
        box(24, 28, 112, 124, false)
        within(27, 31, 106, 118) { snail(belle, Mood.WORRIED, 44, 42) }
        for (x in listOf(40, 58, 100, 118)) box(x, 31, 3, 118)
        box(27, 132, 106, 3)
        outline(24, 28, 112, 124); outline(25, 29, 110, 122); outline(26, 30, 108, 120)
        says("HURRY!", 92, 158, 84, 147)
    }

    val JAIL get() = Flip(intArrayOf(0, 0, 0, 1, 0, 1), listOf(jail("belle"), jail("belle waving")))

    /** High noon: Hank at the end of the street. [weed] is how far the tumbleweed has got; under 0 there's none. */
    private fun showdown(weed: Int) = page {
        stamp(WesternArt.SUN_ROWS, 72, 3)
        box(0, 112, W, 1)
        for ((x, w, top) in listOf(Triple(0, 22, 62), Triple(22, 18, 78))) {
            card(x, top, w, 113 - top); card(W - x - w, top, w, 113 - top)
            outline(x + 4, top + 6, w - 8, 10); outline(W - x - w + 4, top + 6, w - 8, 10)
        }
        line(54, 112, 0, H - 1); line(106, 112, W - 1, H - 1)
        dust(0, 114, W, 74, 5)
        snail("bandana", Mood.MEAN, 44, 66)
        says("DRAW, PARTNER.", 20, 26, 80, 62)
        if (weed >= 0) {
            val roll = generateSequence(WesternArt.TUMBLEWEED) { it.turned() }.elementAt(weed % 4)
            stamp(roll, 142 - weed * 29, 156, true, 2)
        }
    }

    val SHOWDOWN get() = Flip(intArrayOf(0, 1, 2, 3, 4, 5, 6, 6, 6, 6, 6, 6), (0..5).map { showdown(it) } + showdown(-1))

    /** Belle out of the jail, and the whole town cheering. */
    private fun free(step: Int) = page {
        for (a in 0 until 24) ray(80, 100, a * 15, 76, 110)
        // Stars going up: where each starts, how fast it climbs and how far before it starts again.
        for ((x, y, speed, rise) in listOf(listOf(72, 150, 9, 34), listOf(4, 44, 5, 34), listOf(142, 46, 6, 18))) {
            stamp(WesternScenes.SMALL_STAR, x, y - (step * speed) % rise, true)
        }
        snail("mosey", Mood.GLAD, 2, 62)
        snail(if (step % 2 == 0) "belle" else "belle waving", Mood.GLAD, 86, 62, flip = true)
        says("THANK YOU!", 66, 6, 122, 58)
    }

    val FREE get() = Flip(intArrayOf(0, 1, 2, 3), (0..3).map { free(it) })

    /** The two of them and the sun going down. Nobody is in a hurry. */
    private fun sunset(step: Int) = page {
        disc(80, 100, 58); disc(80, 100, 57, false)
        for (a in 0..12) ray(80, 100, 180 + a * 15, 63, 72)
        box(0, 140, W, H - 140, false)
        crag(0, 126, 26, 14, 4); crag(132, 122, 28, 18, 6)
        box(0, 140, W, 1)
        dust(0, 143, W, 45, 21)
        snail("mosey", if (step == 2) Mood.BLINK else Mood.PLAIN, 28, 60, scale = 2)
        snail(if (step == 1) "belle waving" else "belle", Mood.PLAIN, 84, 60, scale = 2, flip = true)
        stamp(HEART, 73, if (step == 1) 38 else 40, true, 2)
    }

    val SUNSET get() = Flip(intArrayOf(0, 0, 1, 1, 0, 0, 2, 0), listOf(sunset(0), sunset(1), sunset(2)))
}
