package app.kompakt.popgun

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.SystemClock
import java.util.Locale

/**
 * A stage being played. The picture behind never changes, so a frame is: copy that picture into the changed patch,
 * then draw whatever's standing in it. The top bar and the bullets only redraw when their numbers change.
 */
class PlayScene(app: App, private val index: Int, seed: Long = System.nanoTime()) : Board(app), Events {
    private val world = app.world
    private val stage = world.stages[index]
    private val page: Bitmap = world.background(stage).copy(Bitmap.Config.RGB_565, true).also { drawBars(Canvas(it)) }
    internal val rolling: Rolling? = world.rolling(stage)
    val round = Round(stage, app.save.pace, this, seed, app.save.targetsOnly).also { it.tntArea = world.tntArea(stage) }
    /** What there is to beat here, shown on the sign before the stage starts. */
    private val best = app.save.best(world.id, stage.key)
    private val bestStars = app.save.stars(world.id, stage.key)

    private enum class Mode { READY, CLEANING, PLAYING, PAUSED, ENDING }
    private var mode = Mode.READY
    private var last = 0L
    private var endIn = 0
    private var quietFor = 0
    private var wanted = false
    /** When the clean-screen flash showed the stage; 0 before it has. */
    private var cleanShown = 0L
    /** The results are on their way (behind a flash). */
    private var finishing = false

    // What the bars last showed.
    private var shownScore = -1
    private var shownMult = -1
    private var shownLeft = -1
    private var shownHearts = -1
    private var shownBullets = -1
    private var shownLoading = false
    private var shownWanted = false

    override val busy get() = mode == Mode.PLAYING || mode == Mode.ENDING || mode == Mode.CLEANING
    /** Play has begun: the round is running. */
    val busyPlaying get() = mode == Mode.PLAYING || mode == Mode.ENDING

    override fun enter() {
        app.music(null)
        if (!app.save.taught) app.go(HelpScene(app, this) { app.go(this) })
    }

    private fun drawBars(c: Canvas) {
        c.box(0, 0, 480, G.TOP * G.PX, PAPER)
        c.box(0, G.TOP * G.PX - 3, 480, 3)
        c.box(0, G.BAR * G.PX, 480, 800 - G.BAR * G.PX, PAPER)
        c.box(0, G.BAR * G.PX, 480, 3)
        // Pause.
        c.box(447, 9, 6, 24); c.box(462, 9, 6, 24)
    }

    // ---- Input and time. ----

    override fun step(taps: List<Tap>) {
        when (mode) {
            Mode.READY -> if (taps.isNotEmpty()) {
                // A clean screen to play on first, if that's on: the flash itself takes the sign away and shows the
                // stage; play and the music begin once it has finished drawing.
                if (app.clean { cleanShown = SystemClock.uptimeMillis(); invalidate() }) mode = Mode.CLEANING
                else { markSign(); start() }
            }
            Mode.CLEANING -> if (cleanShown > 0 && SystemClock.uptimeMillis() - cleanShown >= CLEAN_START_MS) start()
            Mode.PAUSED -> paused(taps)
            Mode.PLAYING, Mode.ENDING -> playing(taps)
        }
    }

    private fun start() {
        mode = Mode.PLAYING
        last = SystemClock.uptimeMillis()
        markSign()
        app.melody(true)
        app.music(stage.song)
        if (BuildConfig.PROBE) Probe.note(Probe.START, last)
    }

    private fun playing(taps: List<Tap>) {
        val now = SystemClock.uptimeMillis()
        val dt = (now - last).coerceAtMost(100).toInt()
        last = now
        if (mode == Mode.PLAYING) for (t in taps) {
            val gx = (t.x / G.PX).toInt(); val gy = (t.y / G.PX).toInt()
            when {
                gy >= G.BAR -> round.reload()
                gy < G.TOP -> if (gx >= PAUSE_X) { pause(); return }
                else -> round.shoot(gx, gy)
            }
            if (BuildConfig.PROBE) Probe.note(Probe.SHOT, gx.toLong(), gy.toLong(), round.shots.toLong(), round.hits.toLong(), round.foesHit.toLong(),
                round.bullets * 10L + round.hearts)
        }
        round.tick(dt)
        rolling?.tick(dt, ::markGame)
        rolling?.see(round, ::markGame)
        if (quietFor > 0) {
            quietFor -= dt
            if (quietFor <= 0) app.melody(true)
        }
        refreshBars()
        if (mode == Mode.ENDING) {
            endIn -= dt
            if (endIn <= 0) finish()
        }
    }

    private fun finish() {
        if (finishing) return
        finishing = true
        // The results come up as the flash: the change from play to them is the clean screen.
        if (!app.clean { results() }) results()
    }

    private fun results() {
        val r = round
        app.go(ResultScene(app, index, r.state == Round.State.WON, r.score, r.stars, listOf(
            "Score" to "${r.score}",
            (if (r.gentle) "Targets" else "Outlaws") to "${r.foesHit} of ${r.foesTotal}",
            "Accuracy" to "${r.accuracy}%",
            "Best streak" to "${r.bestStreak}",
        ), r.nextStar, lostBelle = r.lostDear))
    }

    private fun pause() {
        if (mode != Mode.PLAYING) return
        mode = Mode.PAUSED
        app.music(null)
        app.sfx(Fx.Pause)
        buttons.clear()
        button(96, 300, 288, 66, "Resume", 3) { resume() }
        button(96, 378, 288, 66, "Start over", 3) { TrailScene.open(app, index) }
        button(96, 456, 288, 66, "Quit", 3) { app.go(TrailScene(app)) }
        mark(60, 270, 420, 552)
    }

    private fun resume() {
        mode = Mode.PLAYING
        last = SystemClock.uptimeMillis()
        app.music(stage.song)
        mark(60, 270, 420, 552)
    }

    private fun paused(taps: List<Tap>) { tapButtons(taps) }

    override fun back() {
        when (mode) {
            Mode.PLAYING -> pause()
            Mode.PAUSED -> resume()
            Mode.READY -> app.go(TrailScene(app))
            Mode.CLEANING, Mode.ENDING -> Unit
        }
    }

    override fun leave() { pause() }

    // ---- What the round tells us. ----

    override fun dirty(x: Int, y: Int, w: Int, h: Int) = markGame(x, y, w, h)
    override fun fx(fx: Fx) { app.sfx(fx) }
    override fun buzz() { app.sound?.buzz() }
    override fun empty() { wanted = true }
    // The piano player's tune rests while the band plays on, and comes back in where the tune has got to.
    override fun silence(ms: Int) { quietFor = ms; app.melody(false) }
    override fun shot(x: Int, y: Int) { rolling?.shot(x, y, ::markGame) }
    override fun wave(n: Int) { rolling?.wave(n, ::markGame) }

    override fun finished() {
        mode = Mode.ENDING
        endIn = 1100
        app.music(null)
        app.melody(true)
        app.sfx(if (round.state == Round.State.WON) Fx.Clear else Fx.GameOver)
    }

    private fun refreshBars() {
        val r = round
        if (r.bullets > 0) wanted = false
        if (r.score != shownScore || r.multiplier != shownMult) mark(0, 0, 150, HUD_H)
        if (r.foesLeft != shownLeft) mark(150, 0, 219, HUD_H)
        if (r.hearts != shownHearts) mark(222, 0, 438, HUD_H)
        if (r.bullets != shownBullets || (r.reloading > 0) != shownLoading || wanted != shownWanted) mark(0, G.BAR * G.PX + 3, 480, 800)
        shownScore = r.score; shownMult = r.multiplier; shownLeft = r.foesLeft; shownHearts = r.hearts
        shownBullets = r.bullets; shownLoading = r.reloading > 0; shownWanted = wanted
    }

    // ---- Painting. ----

    private fun markSign() = mark(SIGN.left, SIGN.top, SIGN.right, SIGN.bottom)

    override fun paintOver(c: Canvas, clip: Rect) {
        c.drawBitmap(page, clip, clip, PIX)
        val r = round
        rolling?.under(c)
        // The scenery that's been shot, and the crate of TNT when it isn't as the still picture has it.
        for (p in r.props) {
            val a = p.prop.area
            if (Rect.intersects(clip, a.panelRect)) world.prop(stage, p)?.let { c.put(it, a.x, a.y) }
        }
        if (!r.tntReady) world.tntArea(stage)?.let { a -> world.tnt(stage, r.tntStep)?.let { c.put(it, a.x, a.y) } }
        stage.slots.forEachIndexed { i, s ->
            if (!Rect.intersects(clip, s.panelRect)) return@forEachIndexed
            val t = r.live.firstOrNull { it.slotIndex == i }
            c.save()
            c.clipRect(s.panelRect)
            if (t != null && t.rise > 0 && rolling?.draws(i) != true) c.put(world.look(t.spec, t.pose, t.frame), t.x, t.y)
            world.cover(s, t?.cover ?: 0)?.let { c.put(it, s.x, s.y) }
            c.restore()
        }
        // Everything out in the open stays inside the scene, so a balloon can't float over the bars.
        c.save()
        c.clipRect(0, G.TOP * G.PX, 480, G.BAR * G.PX)
        for (t in r.live) {
            if (t.slot != null || t.layer != 0) continue
            c.put(world.look(t.spec, t.pose, t.frame), t.x, t.y)
        }
        for (t in r.live) {
            if (t.slot != null) continue
            if (t.layer == 2 || t.forever && t.spec.role == Role.FRIEND) c.put(world.look(t.spec, t.pose, t.frame), t.x, t.y, t.flip)
        }
        rolling?.over(c)
        c.restore()
        for (f in r.flashes) when (f.kind) {
            // The pieces of a shell fly over everything, shutters and sills included.
            Flash.Kind.SHARDS -> c.put(WesternArt.shards[if (f.far) 1 else 0], f.x, f.y)
            Flash.Kind.BURST -> c.put(WesternArt.BURST, f.x, f.y)
            Flash.Kind.BOOM -> c.put(WesternArt.BOOM, f.x, f.y)
            Flash.Kind.MONEY -> c.put(WesternArt.MONEY, f.x, f.y)
            Flash.Kind.PUFF -> c.put(WesternArt.PUFF, f.x, f.y)
            Flash.Kind.WORD -> {
                c.box(f.x * G.PX, f.y * G.PX, f.w * G.PX, f.h * G.PX, PAPER)
                c.frame(f.x * G.PX, f.y * G.PX, f.w * G.PX, f.h * G.PX, INK, 3)
                West.center(c, f.word, (f.x * 2 + f.w) * G.PX / 2, f.y * G.PX + 6, 3)
            }
        }
        if (clip.top < HUD_H) paintTop(c)
        if (clip.bottom > G.BAR * G.PX) paintBullets(c)
        when (mode) {
            Mode.READY, Mode.CLEANING -> if (cleanShown == 0L) c.sign(stage.title, if (r.gentle) "Shoot the targets and balloons." else stage.line, best, bestStars, "Tap to start")
            Mode.PAUSED -> { c.panel(60, 270, 360, 282, 3); for (b in buttons) c.draw(b) }
            else -> Unit
        }
    }

    private fun paintTop(c: Canvas) {
        val r = round
        Font.draw(c, "%05d".format(Locale.ROOT, r.score), 6, 12, 3)
        if (r.multiplier > 1) Font.draw(c, "x${r.multiplier}", 108, 12, 3)
        c.put(WesternArt.POSTER, 50, 3)
        Font.draw(c, "${r.foesLeft}", 183, 12, 3)
        for (i in 0 until Round.START_HEARTS) {
            c.put(if (i < r.hearts) WesternArt.LIFE else WesternArt.LIFE_GONE, 75 + i * 14, 3)
        }
    }

    private fun paintBullets(c: Canvas) {
        val r = round
        val y = G.BAR + 8
        for (i in 0 until Round.BULLETS) {
            val full = r.reloading == 0 && i < r.bullets
            c.put(if (full) WesternArt.BULLET else WesternArt.CHAMBER, 6 + i * 13, y)
        }
        val x = 324; val by = G.BAR * G.PX + 15; val w = 144; val h = 48
        if (wanted && r.reloading == 0) {
            c.box(x, by, w, h)
            Font.center(c, "Reload", x + w / 2, by + 14, 3, PAPER)
        } else {
            c.frame(x, by, w, h, INK, 3)
            Font.center(c, if (r.reloading > 0) "..." else "Reload", x + w / 2, by + 14, 3)
        }
    }

    private val Slot.panelRect get() = Rect(x * G.PX, y * G.PX, (x + w) * G.PX, (y + h) * G.PX)
    private val Box.panelRect get() = Rect(x * G.PX, y * G.PX, (x + w) * G.PX, (y + h) * G.PX)

    private companion object {
        const val HUD_H = G.TOP * G.PX - 3
        const val PAUSE_X = 124
    }
}

/** The showdown: the boss, a word, and a very still street. */
class DuelScene(app: App, private val index: Int) : Board(app), DuelEvents {
    private val world = app.world
    private val stage = world.stages[index]
    private val page: Bitmap = world.background(stage)
    private val gentle = app.save.targetsOnly
    // Targets only: no trick words, and Hank goes down at the first shot like the others.
    private val duel = Duel(app.save.pace, this, tricks = !app.save.targetsOnly)
    private val best = app.save.best(world.id, stage.key)
    private val bestStars = app.save.stars(world.id, stage.key)
    private var started = false
    /** Tapped to start, and the panel is having its one full refresh before the first duel. */
    private var warming = false
    /** When the flash showed the street; 0 before it has. */
    private var warmShown = 0L
    private var finishing = false
    private var last = 0L
    private var paused = false
    private var ending = -1
    private var pose = Pose.STAND
    private var belleMs = 0
    private var belleFrame = 0
    private var strippedSound = false
    /** How long since Hank's shell went off; under 0 while he still has it. */
    private var popMs = -1

    override val busy get() = (started && !paused) || warming
    /** The word is up: a tap now is a fair draw. */
    val drawing get() = duel.phase == Duel.Phase.DRAW
    /** A trick word is up: a tap now is a foul. */
    val faking get() = duel.faking

    override fun enter() { app.music(null) }

    override fun step(taps: List<Tap>) {
        if (warming) {
            if (warmShown > 0 && SystemClock.uptimeMillis() - warmShown >= CLEAN_START_MS) { warming = false; begin() }
            return
        }
        if (!started) {
            if (taps.isNotEmpty()) {
                if (app.clean { warmShown = SystemClock.uptimeMillis(); invalidate() }) warming = true
                else { mark(SIGN.left, SIGN.top, SIGN.right, SIGN.bottom); begin() }
            }
            return
        }
        if (paused) { tapButtons(taps); return }
        val now = SystemClock.uptimeMillis()
        val dt = (now - last).coerceAtMost(100).toInt()
        last = now
        for (t in taps) {
            if (t.x >= PAUSE_X && t.y < PAUSE_H) { pause(); return }
            duel.shoot()
        }
        duel.tick(dt)
        belleMs += dt
        if (belleMs >= BELLE_MS) {
            belleMs = 0
            belleFrame = 1 - belleFrame
            markGame(BELLE_X - 3, BELLE_Y - WesternArt.CAGE_HEAD, WesternArt.CELL_W, WesternArt.CAGE_HEAD + 54)
        }
        if (popMs in 0 until POP_MS) {
            popMs += dt
            if (popMs >= POP_MS) markBlast()
        }
        if (ending >= 0) {
            ending -= dt
            if (ending < 0) done()
        }
    }

    private fun begin() {
        started = true
        last = SystemClock.uptimeMillis()
        app.music(stage.song)
    }

    private fun done() {
        if (finishing) return
        finishing = true
        if (!app.clean { results() }) results()
    }

    private fun results() {
        val d = duel
        app.go(ResultScene(app, index, d.beatBoss, d.score, d.stars, listOf(
            "Score" to "${d.score}",
            (if (gentle) "Hits" else "Duels won") to "${d.wins} of ${Duel.NEEDED}",
            "Fastest" to if (d.bestDraw > 0) "${d.bestDraw} ms" else "-",
        ), d.nextStar))
    }

    private fun pause() {
        if (!started || paused) return
        paused = true
        app.music(null)
        buttons.clear()
        button(96, 300, 288, 66, "Resume", 3) { resume() }
        button(96, 378, 288, 66, "Start over", 3) { TrailScene.open(app, index) }
        button(96, 456, 288, 66, "Quit", 3) { app.go(TrailScene(app)) }
        mark(60, 270, 420, 552)
    }

    private fun resume() {
        paused = false
        last = SystemClock.uptimeMillis()
        if (ending < 0) app.music(stage.song)
        invalidate()
    }

    override fun back() {
        if (!started) app.go(TrailScene(app)) else if (paused) resume() else pause()
    }

    override fun leave() = pause()

    override fun changed() {
        pose = when (duel.phase) {
            // He only raises his gun for the real word: that's the tell when it's a trick one.
            Duel.Phase.DRAW, Duel.Phase.BEATEN -> Pose.AIM
            // The first two lose their hats. Black Shell Hank, last, takes three shots: his hat, his bandana, then the
            // shell he's named for. The first two leave him standing there without them.
            Duel.Phase.WON -> if (duel.beatBoss && !gentle) Pose.BARE else if (stripping) Pose.STAND else Pose.HIT
            else -> Pose.STAND
        }
        mark(0, 0, 480, 200)
        mark(BOSS_X * G.PX, BOSS_Y * G.PX, (BOSS_X + 48) * G.PX, (BOSS_Y + 80) * G.PX)
        // Hank's hat, then his bandana, knocked off: a knock of its own, as the Light Phone's has.
        if (stripping && !strippedSound) { strippedSound = true; app.sfx(Fx.Bonk) }
        if (duel.phase != Duel.Phase.WON) strippedSound = false
        if (pose == Pose.BARE && popMs < 0) {
            popMs = 0
            markBlast()
            app.sfx(Fx.Crack)
        }
    }

    /** Hank's just been beaten to the draw, but it isn't the last time: he's lost his hat or his bandana, that's all. */
    private val stripping get() = !gentle && duel.phase == Duel.Phase.WON && !duel.beatBoss && duel.bossHits > 0 &&
        duel.wins == Duel.NEEDED - 1

    /** Everywhere the pieces of Hank's shell can be: twice the size of anyone else's, as he is. */
    private fun markBlast() {
        val (dx, dy) = WesternArt.SHARDS_AT
        val s = WesternScenes.bigShards[1]
        markGame(BOSS_X + dx * 2, BOSS_Y + dy * 2, s.w, s.h)
    }

    override fun fx(fx: Fx) { app.sfx(fx) }
    override fun buzz() { app.sound?.buzz() }
    override fun finished() {
        ending = 500
        app.music(null)
        app.sfx(if (duel.beatBoss) Fx.Clear else Fx.GameOver)
    }

    override fun paintOver(c: Canvas, clip: Rect) {
        c.drawBitmap(page, clip, clip, PIX)
        c.put(WesternArt.belleCaged[belleFrame], BELLE_X - 3, BELLE_Y - WesternArt.CAGE_HEAD)
        // Once beaten, it's still the one you beat who's standing there, not the next.
        val who = (if (pose == Pose.HIT || pose == Pose.BARE) duel.wins - 1 else duel.wins).coerceIn(0, Duel.NEEDED - 1)
        if (gentle) c.putAt(if (pose == Pose.HIT) WesternArt.bullseyeHit else WesternArt.bullseye, BOSS_X * G.PX, BOSS_Y * G.PX + 24, 6)
        else c.put(if (who == Duel.NEEDED - 1) WesternScenes.hank(duel.bossHits, pose) else Western.boss(who, pose), BOSS_X, BOSS_Y)
        if (popMs >= 0) {
            val (dx, dy) = WesternArt.SHARDS_AT
            c.put(WesternScenes.bigShards[if (popMs < POP_MS) 0 else 1], BOSS_X + dx * 2, BOSS_Y + dy * 2)
        }
        // Who you're facing, and the word.
        // A trick word comes up as big as the real one: that's the trick.
        val big = duel.phase == Duel.Phase.DRAW || duel.faking
        c.panel(36, 48, 408, 108, 3)
        val n = who.coerceIn(0, Duel.NEEDED - 1)
        Font.center(c, if (gentle) "Target ${n + 1}" else WesternScenes.LEADER_NAMES[n], 240, 60, 3)
        West.center(c, duel.word, 240, if (big) 84 else 96, if (big) 7 else 4)
        // Hats, wins and the way out.
        for (i in 0 until Duel.HEARTS) c.put(if (i < duel.hearts) WesternArt.LIFE else WesternArt.LIFE_GONE, 4 + i * 14, 4)
        c.stars(duel.wins, 330, 12, 2)
        c.box(447, 9, 6, 24); c.box(462, 9, 6, 24)
        if (!started && warmShown == 0L) c.sign(stage.title, if (gentle) "Wait for DRAW, then tap the target." else stage.line, best, bestStars, "Tap to start")
        if (paused) { c.panel(60, 270, 360, 282, 3); for (b in buttons) c.draw(b) }
    }

    private companion object {
        const val PAUSE_X = 396
        const val PAUSE_H = 45
        const val BOSS_X = 56
        const val BOSS_Y = 126
        const val BELLE_X = 5
        const val BELLE_Y = 132
        const val BELLE_MS = 650
        const val POP_MS = 170
    }
}
