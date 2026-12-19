package app.kompakt.popgun

import android.graphics.Canvas
import android.graphics.Rect
import android.os.SystemClock

/** A finger landing at ([x], [y]) in panel pixels. */
class Tap(val x: Float, val y: Float)

/** What every screen can reach: the save, the sound, and the way to other screens. */
class App(val save: Save, val sound: Sound?, val panel: Panel? = null, val quit: () -> Unit) {
    val world: World = Western
    var scene: Scene = TitleScene(this)
        private set

    init { scene.enter() }

    fun go(s: Scene) { scene = s; s.enter() }

    // ---- One full refresh of the panel (Settings › Clean screen each stage). ----

    /** When the refresh began; 0 when there isn't one. */
    private var cleanAt = 0L
    /** What the refresh is for: the change it shows, made once MuditaOS has the waveform. */
    private var landed: (() -> Unit)? = null
    /** A refresh is under way: the loop keeps stepping until the panel's been given back. */
    val cleaning get() = cleanAt != 0L

    /**
     * Asks for a full refresh and has it show the next change, [show]: the stage without its sign, or the results
     * page. That change is the first thing you see, as one flash: black, then it, clean. False when the refresh is
     * off or there's no panel, and [show] isn't run: the caller makes the change itself.
     */
    fun clean(show: () -> Unit): Boolean {
        val p = panel ?: return false
        if (!save.cleanScreen) return false
        p.clean()
        cleanAt = SystemClock.uptimeMillis()
        landed = show
        return true
    }

    /** Moves a refresh on, from the loop: the change once the waveform has landed, the panel back once it's drawn. */
    fun stepClean() {
        if (cleanAt == 0L) return
        val t = SystemClock.uptimeMillis() - cleanAt
        if (t >= CLEAN_LEAD_MS) landed?.let { landed = null; it() }
        if (t >= CLEAN_LEAD_MS + CLEAN_HOLD_MS) stopClean()
    }

    /** Ends a refresh now (the app's leaving): whatever it was for is shown, and the panel's given back. */
    fun stopClean() {
        if (cleanAt == 0L) return
        landed?.let { landed = null; it() }
        cleanAt = 0L
        panel?.release()
    }
    fun sfx(fx: Fx) = sound?.play(fx)
    fun music(song: Song?) = sound?.music(song)
    fun melody(on: Boolean) = sound?.melody(on)
}

/**
 * A screen. The game loop steps it 60 times a second, then asks what to repaint ([frame], panel pixels) and has it
 * paint ([draw]). Menu screens repaint whole when something changes; play screens repaint only what changed ([Board]).
 */
abstract class Scene(val app: App) {
    /** Needs steps even with no input (something is going on). */
    open val busy = false
    var dirty = true

    open fun enter() {}
    /** Everything must be repainted next frame (a new surface, or a new screen). */
    open fun invalidate() { dirty = true }
    open fun step(taps: List<Tap>) {}
    open fun back() {}
    /** The app went to the background. */
    open fun leave() {}


    open fun frame(): Rect? = if (dirty) Rect(0, 0, 480, 800) else null
    open fun draw(c: Canvas, clip: Rect) { dirty = false; c.drawColor(PAPER); paint(c) }
    open fun paint(c: Canvas) {}

    // ---- A little kit for menus. ----

    class Button(val x: Int, val y: Int, val w: Int, val h: Int, val label: String, val dot: Int = 3, val sub: String? = null,
                 val on: Boolean = false, val action: () -> Unit) {
        fun hit(t: Tap) = t.x >= x && t.x < x + w && t.y >= y && t.y < y + h
    }

    protected val buttons = ArrayList<Button>()
    fun allButtons(): List<Button> = buttons

    protected fun button(x: Int, y: Int, w: Int, h: Int, label: String, dot: Int = 3, sub: String? = null, on: Boolean = false,
                         action: () -> Unit) = Button(x, y, w, h, label, dot, sub, on, action).also { buttons += it }

    protected fun onOff(on: Boolean) = if (on) "On" else "Off"

    protected fun tapButtons(taps: List<Tap>): Boolean {
        for (t in taps) for (b in buttons.toList()) if (b.hit(t)) { app.sfx(Fx.Menu); b.action(); dirty = true; return true }
        return false
    }

    protected fun Canvas.draw(b: Button) {
        panel(b.x, b.y, b.w, b.h, if (b.on) 3 else 2)
        val textH = 9 * b.dot + (if (b.sub != null) 6 + 21 else 0)
        val ty = b.y + (b.h - textH) / 2
        West.center(this, b.label, b.x + b.w / 2, ty, b.dot)
        if (b.sub != null) Font.center(this, b.sub, b.x + b.w / 2, ty + 9 * b.dot + 6, 3)
    }

    protected fun Canvas.lines(text: String, x: Int, y: Int, chars: Int, dot: Int = 3, gap: Int = 9): Int {
        var yy = y
        for (l in Font.wrap(text, chars)) { Font.draw(this, l, x, yy, dot); yy += 7 * dot + gap }
        return yy
    }

    /** A screen's top: a ← to go back, its name, and Mudita's thick rule. */
    protected fun Canvas.header(title: String) {
        box(18, 42, 36, 3)
        for (i in 1..4) { box(18 + i * 3, 42 - i * 3, 3, 3); box(18 + i * 3, 42 + i * 3, 3, 3) }
        West.draw(this, title, 72, 30, 3)
        box(0, 84, 480, 6)
    }

    protected fun tappedBack(taps: List<Tap>) = taps.any { it.x < 72 && it.y < 84 }

    protected fun Canvas.stars(n: Int, cx: Int, y: Int, scale: Int = 3) {
        val w = STAR_ON.w * scale
        val gap = 6 * scale / 3
        var x = cx - (3 * w + 2 * gap) / 2
        for (i in 0 until 3) { putAt(if (i < n) STAR_ON else STAR_OFF, x, y, scale); x += w + gap }
    }

    companion object {
        val STAR_ON = Sprite.of(art("""
            ......##......
            ......##......
            .....####.....
            .....####.....
            ##############
            .############.
            ..##########..
            ...########...
            ...########...
            ..####..####..
            ..##......##..
            .#..........#.
        """))
        val STAR_OFF = Sprite.of(art("""
            ......##......
            ......##......
            .....#oo#.....
            .....#oo#.....
            #####oooo#####
            .#oooooooooo#.
            ..#oooooooo#..
            ...#oooooo#...
            ...#oooooo#...
            ..#oo####oo#..
            ..##......##..
            .#..........#.
        """))
    }
}

// ---------------------------------------------------------------------------------------------------------------

/** The first page: the sign, a signpost to everywhere, and the two snails who are about to have words. */
class TitleScene(app: App) : Scene(app) {
    private val page by lazy { WesternScenes.title().toPage() }

    override fun enter() {
        app.music(null)
        layout()
    }

    private fun plank(r: IntArray, action: () -> Unit) =
        button(r[0] * G.PX, r[1] * G.PX, r[2] * G.PX, r[3] * G.PX, "", action = action)

    private fun layout() {
        buttons.clear()
        val s = app.save
        plank(WesternScenes.PLAY_PLANK) { app.go(TrailScene(app)) }
        plank(WesternScenes.RULES_PLANK) { app.go(HelpScene(app, this)) }
        plank(WesternScenes.SETTINGS_PLANK) { app.go(SettingsScene(app)) }
        button(12, 726, 216, 66, "Sound", 2, sub = onOff(s.effects), on = s.effects) { s.effects = !s.effects; layout() }
        button(252, 726, 216, 66, "Music", 2, sub = onOff(s.music), on = s.music) { s.music = !s.music; layout() }
    }

    override fun step(taps: List<Tap>) { tapButtons(taps) }
    override fun back() = app.quit()

    override fun paint(c: Canvas) {
        c.drawBitmap(page, 0f, 0f, PIX)
        // Mosey and Black Shell Hank, eye to eye.
        c.put(WesternArt.snail("mosey", Pose.STAND), 6, 197)
        c.put(WesternArt.snail("bandana", Pose.STAND), 130, 197, flip = true)
        c.put(WesternArt.tumbleweed[1], 98, 221)
        for (b in buttons) if (b.label.isNotEmpty()) c.draw(b)
    }
}

/** The stages of a world. Every stage is open from the start. */
class TrailScene(app: App) : Scene(app) {
    private val world = app.world

    override fun enter() { app.music(null) }

    override fun step(taps: List<Tap>) {
        if (tappedBack(taps)) { app.go(TitleScene(app)); return }
        for (t in taps) {
            val i = ((t.y - ROW0) / ROW).toInt()
            if (t.y >= ROW0 && i in world.stages.indices) {
                app.sfx(Fx.Menu)
                begin(app, i)
                return
            }
        }
    }

    override fun back() = app.go(TitleScene(app))

    override fun paint(c: Canvas) {
        c.header(world.name)
        world.stages.forEachIndexed { i, s ->
            val y = ROW0 + i * ROW
            val b = world.badge(s)
            val dot = if (b.w > 18) 2 else 3
            c.putAt(b, 42 - b.w * dot / 2, y + 43 - b.h * dot / 2, dot)
            West.draw(c, s.title, 84, y + 11, 3)
            val best = app.save.best(world.id, s.key)
            Font.draw(c, if (best > 0) "Best $best" else "Not played", 84, y + 50, 3)
            c.stars(app.save.stars(world.id, s.key), 390, y + 50, 2)
            c.box(0, y + ROW - 3, 480, 3)
        }
    }

    companion object {
        const val ROW0 = 90
        /** Eight stages to a page: a row is still a good finger tall (88 panel pixels, about 10 mm). */
        const val ROW = 88

        /** Straight into a stage, as "Replay" and "Start over" do. */
        fun open(app: App, index: Int) {
            val stage = app.world.stages[index]
            app.go(if (stage.duel) DuelScene(app, index) else PlayScene(app, index))
        }

        /** A stage with its bit of the story first. */
        fun begin(app: App, index: Int) {
            val cards = app.world.stages[index].story
            if (cards.isEmpty()) open(app, index) else app.go(StoryScene(app, cards) { open(app, index) })
        }
    }
}

class SettingsScene(app: App) : Scene(app) {
    override fun enter() = layout()

    private fun layout() {
        buttons.clear()
        val s = app.save
        button(24, 120, 138, 72, "Sound", 2, sub = onOff(s.effects), on = s.effects) { s.effects = !s.effects; layout() }
        button(171, 120, 138, 72, "Music", 2, sub = onOff(s.music), on = s.music) { s.music = !s.music; layout() }
        button(318, 120, 138, 72, "Buzz", 2, sub = onOff(s.vibrate), on = s.vibrate) { s.vibrate = !s.vibrate; layout() }
        Pace.entries.forEachIndexed { i, p ->
            button(24 + i * 147, 270, 138, 72, p.label, 2, sub = if (s.pace == p) "✓" else " ", on = s.pace == p) { s.pace = p; layout() }
        }
        button(24, 356, 212, 76, "Targets only", 2, sub = onOff(s.targetsOnly), on = s.targetsOnly) { s.targetsOnly = !s.targetsOnly; layout() }
        button(244, 356, 212, 76, "How to play", 2) { app.go(HelpScene(app, this)) }
        button(24, 506, 432, 72, "Clean screen each stage", 2, sub = onOff(s.cleanScreen), on = s.cleanScreen) { s.cleanScreen = !s.cleanScreen; layout() }
        button(24, 594, 432, 64, "Buy me a coffee", 2) { app.go(CoffeeScene(app, this)) }
        button(24, 670, 432, 64, "About", 2) { app.go(AboutScene(app, this)) }
    }

    override fun step(taps: List<Tap>) {
        if (tappedBack(taps)) { app.go(TitleScene(app)); return }
        tapButtons(taps)
    }

    override fun back() = app.go(TitleScene(app))

    override fun paint(c: Canvas) {
        c.header("Settings")
        for (b in buttons) c.draw(b)
        Font.draw(c, "Pace", 24, 232, 3)
        Font.center(c, "For younger players:", 240, 446, 3)
        Font.center(c, "no snails to shoot.", 240, 476, 3)
        Font.center(c, "Version ${BuildConfig.VERSION_NAME}", 240, 752, 3)
    }
}

/** The whole game on one page. */
class HelpScene(app: App, private val from: Scene, private val then: (() -> Unit)? = null) : Scene(app) {
    private fun done() {
        app.save.taught = true
        val t = then
        if (t != null) t() else app.go(from)
    }

    override fun enter() {
        buttons.clear()
        if (then != null) button(60, 700, 360, 78, "Got it", 4) { done() }
    }

    override fun step(taps: List<Tap>) {
        if (then == null && tappedBack(taps)) { app.go(from); return }
        tapButtons(taps)
    }

    override fun back() = done()

    override fun paint(c: Canvas) {
        c.header("How to play")
        c.putAt(WesternArt.snail("bandana", Pose.STAND), 24, 108, 3)
        c.lines("Outlaws wear black. Shoot first! Hit a shell for double points.", 120, 104, 19)
        c.putAt(WesternArt.snail("sheriff", Pose.STAND), 24, 240, 3)
        c.lines("Folks in white are friends. Leave them be.", 120, 256, 19)
        c.putAt(WesternArt.balloon, 30, 378, 3)
        c.lines("Balloons, bottles and targets are for points.", 120, 380, 19)
        c.putAt(WesternArt.BULLET, 45, 500, 3)
        c.lines("Six bullets. Tap the bar at the bottom to reload.", 120, 494, 19)
        c.putAt(WesternArt.LIFE, 38, 616, 4)
        c.lines("You have five hats. Lose them all and it's game over.", 120, 600, 19)
        for (b in buttons) c.draw(b)
    }
}

/** The story, a page at a time: a picture filling the top of the screen, moving a little, and a few lines under it. */
class StoryScene(app: App, private val cards: List<Card>, private val then: () -> Unit) : Board(app) {
    private var at = 0
    private var opened = 0L
    private var last = 0L
    private var flip: Flip = cards[0].picture()
    private var beat = 0
    private var ms = 0

    override val busy get() = flip.loop.size > 1

    override fun enter() {
        app.music(null)
        opened = SystemClock.uptimeMillis()
        last = opened
    }

    private fun turned() {
        flip = cards[at].picture()
        beat = 0
        ms = 0
        opened = SystemClock.uptimeMillis()
        invalidate()
    }

    override fun step(taps: List<Tap>) {
        val now = SystemClock.uptimeMillis()
        val dt = (now - last).coerceAtMost(100).toInt()
        last = now
        if (taps.isNotEmpty() && now - opened >= SETTLE_MS) {
            app.sfx(Fx.Menu)
            if (at < cards.size - 1) { at++; turned() } else then()
            return
        }
        if (flip.loop.size < 2) return
        ms += dt
        if (ms < BEAT_MS) return
        ms -= BEAT_MS
        val from = flip.loop[beat]
        beat = (beat + 1) % flip.loop.size
        for (r in flip.changes(from, flip.loop[beat])) mark(r.left, r.top, r.right, r.bottom)
    }

    override fun back() = app.go(TrailScene(app))

    override fun paintOver(c: Canvas, clip: Rect) {
        c.drawColor(PAPER)
        c.drawBitmap(flip.frame(flip.loop[beat]), 0f, 0f, PIX)
        c.box(0, TEXT_Y - 6, 480, 3)
        val card = cards[at]
        val lines = Font.wrap(card.text, 24)
        var y = TEXT_Y + 8
        if (card.head != null) { West.center(c, card.head, 240, y, 5); y += 56 }
        else y += (4 - lines.size) * 15
        for (l in lines) { Font.center(c, l, 240, y, 3); y += 30 }
        Font.center(c, "Tap to go on", 240, 762, 3)
    }

    private companion object {
        const val TEXT_Y = 570
        const val BEAT_MS = 220
    }
}

/** A stage's end: how it went, what the next star takes, and where to go next. */
class ResultScene(
    app: App, private val index: Int, private val won: Boolean, private val score: Int, private val stars: Int,
    private val lines: List<Pair<String, String>>,
    /** What the next star would have taken ("Next star: 80% accuracy."), or null with all three. */
    private val next: String? = null,
    /** It ended because Belle was hit: a sorry little page instead of the score. */
    private val lostBelle: Boolean = false,
) : Scene(app) {
    private var best = false
    private var opened = 0L
    private val last get() = index == app.world.stages.size - 1

    override fun enter() {
        val world = app.world
        val stage = world.stages[index]
        if (won) best = app.save.record(world.id, stage.key, score, stars)
        opened = SystemClock.uptimeMillis()
        buttons.clear()
        val next = index + 1
        when {
            won && !last -> button(48, MAIN_Y, 384, 96, "Next stage", 4, sub = world.stages[next].title) { TrailScene.begin(app, next) }
            won -> button(48, MAIN_Y, 384, 96, "The ending", 4) { app.go(StoryScene(app, world.ending) { app.go(TitleScene(app)) }) }
            else -> button(48, MAIN_Y, 384, 96, "Try again", 4) { TrailScene.open(app, index) }
        }
        button(48, MAIN_Y + 108, 186, 76, if (won) "Replay" else "Stages", 3) {
            if (won) TrailScene.open(app, index) else app.go(TrailScene(app))
        }
        button(246, MAIN_Y + 108, 186, 76, "Home", 3) { app.go(TitleScene(app)) }
    }

    // A last excited tap from the stage shouldn't press a button nobody has seen yet.
    override fun step(taps: List<Tap>) {
        if (SystemClock.uptimeMillis() - opened >= SETTLE_MS) tapButtons(taps)
    }

    override fun back() = app.go(TrailScene(app))

    override fun paint(c: Canvas) {
        West.center(c, app.world.stages[index].title, 240, 40, 3)
        c.box(30, 80, 420, 6)
        if (lostBelle) {
            // Nothing gory: Belle got such a fright she's gone into her shell, and Mosey is very sorry.
            West.center(c, "OH NO!", 240, 98, 6)
            c.putAt(WesternArt.moseySorry, 64, 166, 4)
            c.putAt(WesternArt.belleHiding, 320, 166, 4, flip = true)
            var y = 340
            for (l in Font.wrap("You hit Belle! She got such a fright, she's hiding in her shell.", 24)) { Font.center(c, l, 240, y, 3); y += 30 }
            Font.center(c, "Look before you shoot.", 240, y + 14, 3)
            for (b in buttons) c.draw(b)
            return
        }
        var y: Int
        if (won) {
            if (last) West.center(c, "SHOWDOWN WON!", 240, 108, 4) else West.center(c, "YEE-HAW!", 240, 98, 6)
            c.stars(stars, 240, 168, 5)
            Font.center(c, if (best) "${RANKS[stars]} · New best!" else RANKS[stars], 240, 240, 3)
            y = 282
        } else {
            West.center(c, "GAME OVER", 240, 98, 6)
            c.putAt(WesternArt.moseyOut, 192, 166, 4)
            y = 314
        }
        for ((k, v) in lines) {
            Font.draw(c, k, 66, y, 3)
            Font.right(c, v, 414, y, 3)
            y += 34
        }
        y += 6
        // Something to beat next time.
        if (next != null) for (l in Font.wrap(next, 24)) { Font.center(c, l, 240, y, 3); y += 30 }
        for (b in buttons) c.draw(b)
    }

    private companion object { const val MAIN_Y = 548 }
}

private val RANKS = listOf("", "Deputy", "Sheriff", "Marshal")
private const val SETTLE_MS = 450L

/**
 * Screens that repaint only what changed. Everything a step changes is posted as one buffer, the rectangle round all
 * its patches. The panel's driver shows each buffer it's sent as an update of its own, in turn, however little is in
 * it, so patches posted one by one reach the panel one update after another: on the phone a hit's score came an update
 * after its hat and its bullets an update after that, a third of a second behind (docs/panel.md).
 */
abstract class Board(app: App) : Scene(app) {
    private val patches = ArrayList<Rect>()
    private var whole = true

    override fun invalidate() { whole = true }

    /** Marks a patch in panel pixels, joining it to any patch it touches. */
    protected fun mark(l: Int, t: Int, r: Int, b: Int) {
        val n = Rect(l.coerceAtLeast(0), t.coerceAtLeast(0), r.coerceAtMost(480), b.coerceAtMost(800))
        if (n.isBlank()) return
        var i = patches.size - 1
        while (i >= 0) {
            val p = patches[i]
            if (Rect.intersects(p, Rect(n.left - NEAR, n.top - NEAR, n.right + NEAR, n.bottom + NEAR))) { n.union(p); patches.removeAt(i); i = patches.size }
            i--
        }
        patches += n
    }

    /** Marks a patch in game pixels. */
    protected fun markGame(x: Int, y: Int, w: Int, h: Int) = mark(x * G.PX, y * G.PX, (x + w) * G.PX, (y + h) * G.PX)

    override fun frame(): Rect? = when {
        whole -> Rect(0, 0, 480, 800)
        patches.isEmpty() -> null
        // The probe build can still post patch by patch, as 1.1.0 did, to measure the one against the other.
        Probe.each -> patches[0]
        else -> Rect(patches[0]).also { for (i in 1 until patches.size) it.union(patches[i]) }
    }

    override fun draw(c: Canvas, clip: Rect) {
        if (whole || !Probe.each) patches.clear() else if (patches.isNotEmpty()) patches.removeAt(0)
        whole = false
        c.save()
        c.clipRect(clip)
        paintOver(c, clip)
        c.restore()
    }

    abstract fun paintOver(c: Canvas, clip: Rect)

    private companion object { const val NEAR = 6 }
}

/** Where the box in the middle of a stage is, in panel pixels: [Canvas.sign] draws it, and it's redrawn as it goes. */
val SIGN = Rect(36, 270, 444, 540)

/**
 * The box in the middle of a stage that says what's next: the stage, a line about it, your best so far there with its
 * stars (when there is one, so there's something to beat), and the way in.
 */
fun Canvas.sign(title: String, line: String?, best: Int, stars: Int, foot: String) {
    panel(SIGN.left, SIGN.top, SIGN.width(), SIGN.height(), 3)
    West.center(this, title, 240, 294, 3 + (if (West.width(title, 4) <= 380) 1 else 0))
    var y = 354
    if (line != null) for (l in Font.wrap(line, 22)) { Font.center(this, l, 240, y, 3); y += 30 }
    if (best > 0) {
        val text = "Best $best"
        val w = Font.width(text, 3) + 18 + 92
        val x = 240 - w / 2
        Font.draw(this, text, x, 450, 3)
        val starW = Scene.STAR_ON.w * 2
        var sx = x + Font.width(text, 3) + 18
        for (i in 0 until 3) { putAt(if (i < stars) Scene.STAR_ON else Scene.STAR_OFF, sx, 448, 2); sx += starW + 4 }
    }
    Font.center(this, foot, 240, 496, 3)
}

/** MuditaOS takes a waveform through a broadcast to its own service: it lands 9-19 ms later (measured for Clearbooks). */
const val CLEAN_LEAD_MS = 60L
/**
 * Time for the panel to finish the flashing update before it's given back. Measured on the Kompakt (2026-11-11, a
 * video of the screen and the compositor's log): a full-screen GC16 update takes about 1.3 s to run and 1.7 s until
 * the clean picture is settled, so it's given back once it's done, not part way through.
 */
const val CLEAN_HOLD_MS = 1700L
/**
 * How long after the flash is asked to show the clean stage that play and the music begin together: just after the
 * flash has finished, so nothing starts while the screen is still flashing.
 */
const val CLEAN_START_MS = 1800L
