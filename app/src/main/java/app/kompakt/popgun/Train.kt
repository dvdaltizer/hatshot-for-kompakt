package app.kompakt.popgun

import android.graphics.Canvas
import app.kompakt.popgun.WesternScenes.crag
import app.kompakt.popgun.WesternScenes.planks
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The train, one long strip of cars from caboose to engine, and the country going by. Everything that moves is in
 * thin bands above the roof and below the wheels; the train itself stays put while you ride beside it, so the panel
 * only has those bands to redraw, a few times a second.
 */
object TrainArt {
    const val ROOF = 96
    const val RAIL = 200
    /** How tall the country behind the train is, from the top of the scene. */
    const val BACK_H = 84
    const val CARS = 5

    /** The openings all the cars share, as in the stage's slots. */
    private val PANES = listOf(14, 66, 118)
    private const val PANE_Y = 112
    private const val PANE_W = 28
    private const val PANE_H = 36

    /** The sun stays where it is; everything else goes past it. */
    fun sky(p: Pad) {
        p.ring(136, 30, 8)
    }

    /** Far off: mesas on the skyline, hardly moving. */
    val far: Sprite by lazy {
        val p = Pad(320, BACK_H)
        p.box(0, 78, 320, 1)
        p.crag(16, 56, 66, 22, 3)
        p.crag(126, 62, 40, 16, 5)
        p.crag(206, 48, 80, 30, 7)
        p.sprite()
    }

    /** Nearer: telegraph poles, coming up one after another. */
    val poles: Sprite by lazy {
        val p = Pad(110, BACK_H)
        p.box(54, 10, 2, 74)
        p.box(46, 14, 18, 2)
        for (x in listOf(46, 63)) p.box(x, 12, 1, 2)
        for (i in 0 until 110) {
            val sag = (6 * sin(PI * ((i + 55) % 110) / 110.0)).toInt()
            p.dot(i, 12 + sag)
        }
        p.sprite()
    }

    /** Smoke from the engine, streaming back along the whole train: each puff one soft outline. */
    val smoke: Sprite by lazy {
        val p = Pad(120, 26)
        for (puff in listOf(listOf(Triple(14, 14, 6), Triple(24, 11, 8), Triple(35, 15, 5)), listOf(Triple(84, 12, 5), Triple(93, 15, 6)))) {
            for ((x, y, r) in puff) p.disc(x, y, r)
            for ((x, y, r) in puff) p.disc(x, y, r - 1, false)
        }
        p.sprite()
    }

    /** Close to: ties going under, stones and scrub racing by. */
    val ground: Sprite by lazy {
        val p = Pad(240, 40)
        p.box(0, 0, 240, 1)
        var x = 0
        while (x < 240) { p.box(x, 1, 7, 2); x += 12 }
        val r = kotlin.random.Random(9)
        repeat(90) { p.dot(r.nextInt(240), 6 + r.nextInt(34)) }
        for ((bx, by) in listOf(30 to 18, 110 to 26, 176 to 14)) {
            p.box(bx - 5, by, 11, 1)
            p.line(bx - 5, by, bx - 2, by - 3); p.line(bx - 2, by - 3, bx + 3, by - 3); p.line(bx + 3, by - 3, bx + 5, by)
        }
        p.stamp(WesternScenes.CACTUS, 68, 14)
        p.stamp(WesternScenes.CACTUS, 206, 20)
        p.sprite()
    }

    /** A wheel of [r] at spoke position [turn]. */
    private fun wheel(r: Int, turn: Int): Sprite {
        val size = r * 2 + 3
        val c = r + 1
        val p = Pad(size, size)
        p.disc(c, c, r, false)
        p.ring(c, c, r)
        for (i in 0 until 4) {
            val a = (i + turn * 0.5) * PI / 4
            val dx = ((r - 1) * cos(a)).toInt(); val dy = ((r - 1) * sin(a)).toInt()
            p.line(c - dx, c - dy, c + dx, c + dy)
        }
        p.disc(c, c, 2)
        return p.sprite()
    }

    val small = listOf(wheel(10, 0), wheel(10, 1))
    val big = listOf(wheel(14, 0), wheel(14, 1))
    val pilot = listOf(wheel(7, 0), wheel(7, 1))

    /** Where the wheels go along the strip: x of the middle, and which wheel. */
    val wheels: List<Pair<Int, List<Sprite>>> by lazy {
        val out = ArrayList<Pair<Int, List<Sprite>>>()
        for (car in 0 until CARS - 1) for (x in listOf(24, 46, 114, 136)) out += (car * 160 + x) to small
        val e = (CARS - 1) * 160
        out += (e + 18) to small
        out += (e + 44) to small
        out += (e + 84) to big
        out += (e + 118) to big
        out += (e + 148) to pilot
        out
    }

    val horse: Sprite by lazy { Sprite.of(WesternArt.HORSE) }

    /** Mosey's six-shooter, held barrel up: a little revolver. */
    val gun: Sprite by lazy { Sprite.of(art("""
        ..#....
        ..#....
        ..#....
        .###...
        .#o##..
        .#oo##.
        .####..
        ..#o#..
        ..#o#..
        ..###..
    """)) }
    /** Where the gun's barrel ends, across from its picture's left. */
    const val MUZZLE_X = 2

    /** The top of the engine's chimney, where its smoke comes out. */
    const val STACK_TOP = 64

    /**
     * A puff of smoke [r] across from its middle: white inside and lined round; [thin], all but gone, only some of its
     * outline left. [k] varies which bits of a thin one are left.
     */
    private val puffs = HashMap<Int, Sprite>()
    fun puff(r: Int, thin: Boolean, k: Int): Sprite = puffs.getOrPut(r * 100 + (if (thin) 10 + k % 3 else 0)) {
        Pad(r * 2 + 1, r * 2 + 1).apply {
            for (dy in -r..r) for (dx in -r..r) {
                val d = dx * dx + dy * dy
                if (d > r * r + r / 2) continue
                val rim = d > (r - 1) * (r - 1) + (r - 1) / 2
                if (thin) { if (rim && Math.floorMod(dx + dy + k, 3) != 0) dot(r + dx, r + dy) }
                else dot(r + dx, r + dy, rim)
            }
        }.sprite()
    }

    /** The middle of the engine's chimney along the strip. */
    const val STACK_X = (CARS - 1) * 160 + 152

    /** Every car, side by side, the caboose first: the train runs to the right, so you come up on it from behind. */
    val strip: Sprite by lazy {
        val p = Pad(CARS * 160, RAIL + 1)
        caboose(p, 0)
        passenger(p, 160)
        express(p, 320)
        stock(p, 480)
        engine(p, 640)
        p.sprite()
    }

    private fun body(p: Pad, x: Int) {
        p.card(x + 6, 102, 148, 74)
        p.card(x + 2, ROOF, 156, 6)
        p.box(x, 172, 6, 3); p.box(x + 154, 172, 6, 3)
    }

    private fun frame(p: Pad, x: Int) {
        p.box(x + 6, 176, 148, 2)
        p.card(x + 3, 178, 154, 4)
        for (b in listOf(35, 125)) p.card(x + b - 21, 182, 42, 3)
    }

    private fun pane(p: Pad, x: Int) {
        p.box(x - 3, PANE_Y - 3, PANE_W + 6, PANE_H + 6, false)
        p.outline(x - 3, PANE_Y - 3, PANE_W + 6, PANE_H + 6)
        p.outline(x - 1, PANE_Y - 1, PANE_W + 2, PANE_H + 2)
        p.shade(x, PANE_Y, PANE_W, PANE_H) { i, j -> i % 6 == 0 && j % 6 == 0 }
    }

    private fun line(p: Pad, x: Int, text: String) = p.text(text, x + 80 - text.length * 3, 157)

    private fun caboose(p: Pad, x: Int) {
        // The lookout on the roof, between the outlaws' spots, and the stove pipe.
        p.card(x + 46, 80, 16, 17)
        p.outline(x + 49, 84, 10, 8)
        p.card(x + 43, 77, 22, 4)
        p.card(x + 103, 84, 5, 13)
        body(p, x)
        with(WesternScenes) { p.planks(x + 7, 103, 146, 72, 6) }
        for (px in PANES) pane(p, x + px)
        p.box(x + 30, 154, 100, 13, false)
        line(p, x, "DRY GULCH LINE")
        frame(p, x)
    }

    private fun passenger(p: Pad, x: Int) {
        body(p, x)
        var i = x + 10
        while (i < x + 152) { p.box(i, 103, 1, 72); i += 6 }
        for (px in PANES) pane(p, x + px)
        p.box(x + 42, 154, 76, 13, false)
        line(p, x, "PASSENGERS")
        frame(p, x)
    }

    private fun express(p: Pad, x: Int) {
        body(p, x)
        with(WesternScenes) { p.planks(x + 7, 103, 146, 72, 9) }
        // The sliding door's rail, and its door pushed open.
        p.box(x + 50, 104, 60, 2)
        p.card(x + 96, 106, 18, 66)
        p.line(x + 97, 107, x + 112, 170); p.line(x + 112, 107, x + 97, 170)
        for (px in PANES) pane(p, x + px)
        p.box(x + 56, 154, 48, 13, false)
        line(p, x, "EXPRESS")
        frame(p, x)
    }

    private fun stock(p: Pad, x: Int) {
        body(p, x)
        var y = 106
        while (y < 174) { p.box(x + 7, y, 146, 2); y += 7 }
        for (b in listOf(48, 104)) p.card(x + b, 103, 6, 72)
        p.line(x + 8, 174, x + 46, 104); p.line(x + 114, 174, x + 152, 104)
        for (px in PANES) pane(p, x + px)
        frame(p, x)
    }

    private fun engine(p: Pad, x: Int) {
        // The tender, heaped with coal.
        p.card(x + 6, 112, 52, 64)
        p.box(x + 7, 113, 50, 2)
        for (i in 0 until 7) { p.disc(x + 13 + i * 6, 106 + (i % 3) * 2, 5, false); p.ring(x + 13 + i * 6, 106 + (i % 3) * 2, 5) }
        p.box(x + 8, 97, 44, 8, false)
        for (i in 0 until 6) { p.ring(x + 14 + i * 7, 101 + (i % 2) * 2, 4) }
        p.box(x + 8, ROOF, 46, 1)
        p.text("DGL", x + 23, 140)
        p.card(x + 58, 170, 8, 4)
        // The cab.
        p.card(x + 60, 100, 44, 76)
        p.card(x + 56, ROOF, 52, 5)
        pane(p, x + 66)
        // The boiler, fat and riveted, with the dome, the chimney and the lamp.
        p.card(x + 104, ROOF, 46, 70)
        for (bx in listOf(118, 134)) { p.box(x + bx, ROOF + 1, 2, 68); var r = ROOF + 4; while (r < 164) { p.box(x + bx + 4, r, 1, 1); r += 7 } }
        p.card(x + 150, 102, 8, 62)
        p.card(x + 104, 84, 12, 13); p.card(x + 102, 82, 16, 3)
        p.card(x + 148, 70, 9, 33); p.card(x + 145, 64, 15, 7)
        p.card(x + 150, 104, 9, 9)
        // Under it all, and the cowcatcher.
        p.card(x + 60, 166, 96, 8)
        p.line(x + 150, 174, x + 159, 196); p.line(x + 144, 174, x + 152, 198); p.line(x + 156, 174, x + 159, 186)
    }
}

/** What's going on outside the window of a train you're galloping beside. */
class TrainRide : Rolling {
    private var ms = 0
    private var beat = 0
    private var camera = 0
    private var aim = 0
    private var slideMs = 0

    override fun tick(ms: Int, mark: (Int, Int, Int, Int) -> Unit) {
        if (firing > 0) { firing -= ms; if (firing <= 0) { firing = 0; markShot(mark) } }
        if (camera != aim) {
            slideMs += ms
            if (slideMs >= SLIDE_MS) {
                slideMs = 0
                camera = min(camera + SLIDE_STEP, aim)
                mark(0, G.TOP, G.W, G.BAR - G.TOP)
            }
        }
        this.ms += ms
        if (this.ms >= BEAT_MS) {
            this.ms -= BEAT_MS
            beat++
            mark(0, G.TOP, G.W, TrainArt.BACK_H)
            mark(0, WHEELS_Y, G.W, G.BAR - WHEELS_Y)
        }
    }

    override fun wave(n: Int, mark: (Int, Int, Int, Int) -> Unit) {
        aim = min(n, TrainArt.CARS - 1) * G.W
    }

    private fun Canvas.tile(s: Sprite, offset: Int, y: Int) {
        var x = -(offset % s.w)
        while (x < G.W) { put(s, x, y); x += s.w }
    }

    override fun under(c: Canvas) {
        c.save()
        c.clipRect(0, G.TOP * G.PX, 480, G.BAR * G.PX)
        c.tile(TrainArt.far, beat * FAR, G.TOP)
        // The smoke starts at the chimney once you can see it, and comes from up ahead until then.
        c.save()
        c.clipRect(0, 0, (TrainArt.STACK_X - camera) * G.PX, 800)
        c.tile(TrainArt.smoke, beat * SMOKE, 16)
        c.restore()
        c.tile(TrainArt.poles, beat * POLES, G.TOP)
        c.put(TrainArt.strip, -camera, 0)
        puffs(c, TrainArt.STACK_X - camera)
        for ((x, w) in TrainArt.wheels) {
            val s = w[beat and 1]
            val sx = x - camera - s.w / 2
            if (sx + s.w >= 0 && sx < G.W) c.put(s, sx, TrainArt.RAIL - s.h + 1)
        }
        c.tile(TrainArt.ground, beat * GROUND, TrainArt.RAIL)
        c.restore()
    }

    /**
     * The engine's chimney, working hard: a puff leaves it every so often, swelling as it climbs and falling behind as
     * the train runs on, a step at each beat with everything else. Drawn only once the chimney's in sight, at [x].
     */
    private fun puffs(c: Canvas, x: Int) {
        if (x < -10 || x > G.W + 80) return
        val ms = beat.toLong() * BEAT_MS
        // The oldest first, so the newest, smallest puff sits on the others at the chimney's mouth.
        for (k in PUFFS - 1 downTo 0) {
            val age = ((ms + k * (PUFF_MS / PUFFS)) % PUFF_MS) / PUFF_MS.toFloat()
            val r = (3 + age * 8).roundToInt()
            val cx = x - (age * age * 74).roundToInt()
            val cy = TrainArt.STACK_TOP - r + 1 - (age * 26).roundToInt()
            c.put(TrainArt.puff(r, age > 0.8f, k), cx - r, cy - r)
        }
    }

    /** When the last shot went off: above zero while the gun's kicked up and its flash and the shot's line show. */
    private var firing = 0
    private var shotX = 0
    private var shotY = 0

    private val horseX = (G.W - TrainArt.horse.w) / 2

    /** The gun's muzzle, as it is when it's just been fired. */
    private val muzzleX get() = horseX + GUN_X + TrainArt.MUZZLE_X
    private val muzzleY get() = HORSE_Y + GUN_Y - KICK - 2

    override fun shot(x: Int, y: Int, mark: (Int, Int, Int, Int) -> Unit) {
        if (firing > 0) markShot(mark)
        firing = FIRE_MS; shotX = x; shotY = y
        markShot(mark)
    }

    /** Everything a shot's picture covers: the gun kicked up, its flash, and the line to where it was aimed. */
    private fun markShot(mark: (Int, Int, Int, Int) -> Unit) {
        val l = minOf(muzzleX - 3, shotX); val t = minOf(muzzleY - 4, shotY)
        val r = maxOf(muzzleX + 4, shotX + 1); val b = maxOf(HORSE_Y + GUN_Y + 14, shotY + 1)
        mark(l, t, r - l, b - t)
    }

    override fun over(c: Canvas) {
        // You, riding beside the train: Mosey on horseback between the car's two sets of wheels, his gun held up.
        val ry = HORSE_Y + (beat and 1) * 2
        c.put(TrainArt.horse, horseX, ry)
        val kick = if (firing > 0) KICK else 0
        val gx = horseX + GUN_X; val gy = ry + GUN_Y - kick
        c.put(TrainArt.gun, gx, gy)
        if (firing > 0) {
            // It kicks as it fires: a flash at the muzzle, and the shot's dotted line running to where you tapped.
            val mx = gx + TrainArt.MUZZLE_X; val my = gy - 2
            val n = maxOf(abs(shotX - mx), abs(shotY - my)).coerceAtLeast(1)
            for (k in 4..n step 3) dot(c, mx + (shotX - mx) * k / n, my + (shotY - my) * k / n)
            for ((dx, dy) in FLASH) dot(c, mx + dx, my + dy)
        }
    }

    private fun dot(c: Canvas, x: Int, y: Int) = c.box(x * G.PX, y * G.PX, G.PX, G.PX)

    private companion object {
        const val BEAT_MS = 150
        const val FAR = 2
        const val SMOKE = 7
        const val POLES = 11
        const val GROUND = 17
        const val SLIDE_MS = 90
        const val SLIDE_STEP = 32
        const val WHEELS_Y = 172
        /** The rider's picture is 54 tall: its foot sits on the bottom bar, and dips under it at each stride. */
        const val HORSE_Y = G.BAR - 54
        /** Where Mosey's gun is held, from the rider picture's top-left: up beside his hat, at his right. */
        const val GUN_X = 41
        const val GUN_Y = 6
        /** How long a shot shows (as long as the burst where it lands), and how far the gun kicks up. */
        const val FIRE_MS = 170
        const val KICK = 2
        /** How many puffs are in the air over the chimney at once, and how long each lasts. */
        const val PUFFS = 5
        const val PUFF_MS = 1700L
        /** The muzzle flash: a little star of pixels round the end of the barrel. */
        val FLASH = listOf(0 to 0, 0 to -1, 0 to -2, -1 to -1, 1 to -1, -2 to -2, 2 to -2, -2 to 0, 2 to 0, 0 to -3)
    }
}
