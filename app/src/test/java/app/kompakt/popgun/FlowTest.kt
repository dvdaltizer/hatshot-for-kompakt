package app.kompakt.popgun

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock
import java.io.File
import java.time.Duration
import kotlin.random.Random

/**
 * The whole game, played through its real screens with real tap positions. The main check: the picture built up from
 * small patches, as the panel sees it, must always match a full redraw. A patch that's too small leaves marks behind.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [31])
class FlowTest {
    private fun app(): App {
        val s = Save(RuntimeEnvironment.getApplication())
        s.taught = true
        return App(s, null) {}
    }

    private fun pass(ms: Long = 16) = ShadowSystemClock.advanceBy(Duration.ofMillis(ms))

    /** What the panel is showing, patch by patch. */
    private inner class Panel {
        val shown: Bitmap = Bitmap.createBitmap(480, 800, Bitmap.Config.ARGB_8888)
        private val canvas = Canvas(shown)
        private val a = IntArray(480 * 800)
        private val b = IntArray(480 * 800)
        var posts = 0

        fun pump(s: Scene) {
            var n = 0
            while (n < 40) {
                val r = s.frame() ?: return
                canvas.save()
                s.draw(canvas, r)
                canvas.restore()
                posts++
                n++
            }
            fail("a screen that never stops asking to be drawn")
        }

        fun matches(s: Board, what: String) {
            val full = Bitmap.createBitmap(480, 800, Bitmap.Config.ARGB_8888)
            s.paintOver(Canvas(full), Rect(0, 0, 480, 800))
            shown.getPixels(a, 0, 480, 0, 0, 480, 800)
            full.getPixels(b, 0, 480, 0, 0, 480, 800)
            var l = 480; var t = 800; var r = -1; var e = -1; var count = 0
            for (i in a.indices) if (a[i] != b[i]) {
                val x = i % 480; val y = i / 480
                l = minOf(l, x); r = maxOf(r, x); t = minOf(t, y); e = maxOf(e, y); count++
            }
            if (count > 0) {
                val dir = File("build/shots").apply { mkdirs() }
                dir.resolve("stale-shown.png").outputStream().use { shown.compress(Bitmap.CompressFormat.PNG, 100, it) }
                dir.resolve("stale-full.png").outputStream().use { full.compress(Bitmap.CompressFormat.PNG, 100, it) }
                fail("$what: $count stale pixels in ($l,$t)-($r,$e)")
            }
        }
    }

    /** A tap on a target's shell, when it has one and it's in view; otherwise where [tapOn] would. */
    private fun tapOnShell(t: Target): Tap {
        val box = t.spec.shell ?: return tapOn(t)
        val x = t.x + box.x + box.w / 2; val y = t.y + box.y + 2
        return if (t.hittable(x, y)) Tap(x * 3f + 1, y * 3f + 1) else tapOn(t)
    }

    private fun tapOn(t: Target): Tap {
        val s = t.slot
        val y = if (s != null) maxOf(t.y, s.y) + 8 else t.y + t.spec.h / 2
        val x = if (s != null) (maxOf(t.x, s.x) + minOf(t.x + t.spec.w, s.x + s.w)) / 2 else t.x + t.spec.w / 2
        return Tap(x * 3f + 1, y * 3f + 1)
    }

    private fun playStage(index: Int, seed: Long, pace: Pace, targets: Boolean = false) {
        val a = app()
        a.save.pace = pace
        a.save.targetsOnly = targets
        val s = PlayScene(a, index, seed)
        a.go(s)
        val panel = Panel()
        s.invalidate()
        panel.pump(s)
        panel.matches(s, "ready")
        s.step(listOf(Tap(240f, 400f)))
        panel.pump(s)
        val r = Random(seed)
        var frames = 0
        var pausedOnce = false
        while (a.scene === s && frames < 30_000) {
            pass()
            frames++
            val taps = ArrayList<Tap>()
            if (frames % 13 == 0) {
                when {
                    s.round.bullets == 0 -> taps += Tap(240f, 770f)
                    // Now and then the scenery: a sack, the till, a money bag, the crate of TNT.
                    r.nextInt(7) == 0 && (s.round.props.isNotEmpty() || s.round.stage.tnt != null) -> {
                        val boxes = s.round.props.map { it.prop.box } + listOfNotNull(s.round.stage.tnt)
                        val b = boxes.random(r)
                        taps += Tap((b.x + b.w / 2) * 3f + 1, (b.y + b.h / 2) * 3f + 1)
                    }
                    r.nextInt(12) == 0 -> taps += Tap(r.nextInt(480).toFloat(), (45 + r.nextInt(670)).toFloat())
                    else -> s.round.live.filter { it.seen > 240 || it.phase == Phase.FLOATING || it.phase == Phase.RUNNING || it.phase == Phase.LOBBED }
                        .filter { it.spec.role != Role.FRIEND || r.nextInt(30) == 0 }
                        .filter { it.hittable(tapOn(it).x.toInt() / 3, tapOn(it).y.toInt() / 3) }
                        .randomOrNull(r)?.let { taps += if (frames % 2 == 0) tapOnShell(it) else tapOn(it) }
                }
            }
            // Once, while it's still going (a stray shot can end it early: Belle hit, and she can be in Targets only).
            if (!pausedOnce && frames >= 900 && s.round.state == Round.State.PLAYING) {
                pausedOnce = true
                s.step(listOf(Tap(460f, 15f)))
                panel.pump(s)
                panel.matches(s, "paused")
                assertFalse(s.busy)
                s.back()
                panel.pump(s)
                panel.matches(s, "resumed")
                assertTrue(s.busy)
            }
            s.step(taps)
            if (a.scene !== s) break
            panel.pump(s)
            if (frames % 3 == 0) panel.matches(s, "stage $index seed $seed frame $frames")
        }
        assertTrue("stage $index ended", a.scene is ResultScene)
        if (!targets) popped += s.round.shellsPopped
        propsShot += s.round.props.sumOf { it.times }
        tntBlown += s.round.tntBlown
        println("stage $index ${pace.label} seed $seed: ${frames * 16 / 1000} s, ${panel.posts} posts, score ${s.round.score}, hats ${s.round.hearts}, shells ${s.round.shellsPopped}")
    }

    private var popped = 0
    private var propsShot = 0
    private var tntBlown = 0

    @Test fun thePicturesNeverGoStaleOnAnyStage() {
        for (i in Western.stages.indices) if (!Western.stages[i].duel) for (p in Pace.entries) for (seed in 1L..3L) playStage(i, seed, p)
        assertTrue("plenty of shells went off under the patch check: $popped", popped > 100)
        assertTrue("plenty of the scenery was shot under the patch check: $propsShot", propsShot > 150)
        assertTrue("the TNT went up under the patch check: $tntBlown", tntBlown >= 6)
    }

    @Test fun targetsOnlyPlaysThroughEveryStage() {
        for (i in Western.stages.indices) if (!Western.stages[i].duel) playStage(i, 2, Pace.NORMAL, targets = true)
    }

    /**
     * Everything a tap changes goes to the panel as one picture: the hat, the score at the top and the bullets at the
     * bottom. Posted one by one they reached the panel an update apart (docs/panel.md).
     */
    @Test fun aHitIsOnePicture() {
        val a = app()
        val s = PlayScene(a, 0, 3)
        a.go(s)
        val panel = Panel()
        s.invalidate()
        panel.pump(s)
        s.step(listOf(Tap(240f, 400f)))
        panel.pump(s)
        var hits = 0
        var frames = 0
        while (a.scene === s && hits < 6 && frames < 6000) {
            pass()
            frames++
            val t = s.round.live.firstOrNull {
                it.spec.role == Role.FOE && it.phase == Phase.OUT && it.seen > 300 && it.hittable(tapOn(it).x.toInt() / 3, tapOn(it).y.toInt() / 3)
            }
            if (t == null || s.round.bullets == 0) {
                s.step(if (s.round.bullets == 0) listOf(Tap(240f, 770f)) else emptyList())
                panel.pump(s)
                continue
            }
            val before = s.round.hits
            s.step(listOf(tapOn(t)))
            assertEquals("the tap hit", before + 1, s.round.hits)
            val r = s.frame()
            assertNotNull("a hit changes the picture", r)
            assertTrue("one buffer, from the score to the bullets: $r", r!!.top <= 39 && r.bottom >= 723)
            val posts = panel.posts
            panel.pump(s)
            assertEquals("posted as one", posts + 1, panel.posts)
            panel.matches(s, "after hit $hits")
            hits++
        }
        assertEquals("six outlaws came out and were hit", 6, hits)
    }

    /** The probe build can still post patch by patch, as 1.1.0 did, to measure against; that way has to draw right too. */
    @Test fun patchByPatchStillDrawsRight() {
        Probe.each = true
        try {
            playStage(0, 1, Pace.NORMAL)
            playStage(3, 1, Pace.NORMAL)
        } finally {
            Probe.each = false
        }
    }

    @Test fun theSettingsSwitchTurnsTargetsOnlyOn() {
        val a = app()
        a.save.targetsOnly = false
        val s = SettingsScene(a)
        a.go(s)
        val b = s.allButtons().first { it.label == "Targets only" }
        s.step(listOf(Tap(b.x + 20f, b.y + 20f)))
        assertTrue(a.save.targetsOnly)
        a.save.targetsOnly = false
    }

    @Test fun theShowdownPlaysToAnEnd() {
        for (seed in 1L..4L) {
            val a = app()
            val s = DuelScene(a, Western.stages.size - 1)
            a.go(s)
            val panel = Panel()
            s.invalidate()
            panel.pump(s)
            panel.matches(s, "ready")
            s.step(listOf(Tap(240f, 500f)))
            panel.pump(s)
            var frames = 0
            val r = Random(seed)
            while (a.scene === s && frames < 20_000) {
                pass()
                frames++
                val drawNow = s.drawing && r.nextInt(10) == 0
                val early = !s.drawing && seed == 4L && r.nextInt(100) == 0
                s.step(if (drawNow || early) listOf(Tap(240f, 500f)) else emptyList())
                if (a.scene !== s) break
                panel.pump(s)
                panel.matches(s, "duel frame $frames")
            }
            assertTrue(a.scene is ResultScene)
        }
    }

    @Test fun theShowdownCanBePausedWithoutFiring() {
        val a = app()
        val s = DuelScene(a, Western.stages.size - 1)
        a.go(s)
        s.step(listOf(Tap(240f, 500f)))
        pass()
        s.step(listOf(Tap(460f, 15f)))
        assertFalse("paused", s.busy)
        s.back()
        assertTrue("resumed", s.busy)
    }

    @Test fun menusLeadWhereTheySay() {
        val a = app()
        assertTrue(a.scene is TitleScene)
        fun tap(x: Int, y: Int) { a.scene.step(listOf(Tap(x.toFloat(), y.toFloat()))) }
        tap(100, 310)
        assertTrue("Saddle up", a.scene is TrailScene)
        tap(30, 40)
        assertTrue("back", a.scene is TitleScene)
        tap(150, 412)
        assertTrue("How to play", a.scene is HelpScene)
        tap(30, 40)
        assertTrue(a.scene is TitleScene)
        tap(250, 505)
        assertTrue("Settings", a.scene is SettingsScene)
        tap(30, 40)
        assertTrue(a.scene is TitleScene)
        val sound = a.save.effects
        tap(100, 760)
        assertEquals(!sound, a.save.effects)
        tap(100, 760)
        val music = a.save.music
        tap(380, 760)
        assertEquals(!music, a.save.music)
        tap(380, 760)
        tap(100, 310)
        for (i in Western.stages.indices) {
            a.go(TrailScene(a))
            tap(240, TrailScene.ROW0 + i * TrailScene.ROW + 60)
            // Past the story pages, each of which waits a moment for a tap so a stray one doesn't skip it.
            repeat(4) { if (a.scene is StoryScene) { pass(600); tap(240, 400) } }
            assertTrue("stage ${i + 1}", a.scene is Board)
            a.scene.back()
            assertTrue(a.scene is TrailScene)
        }
    }

    @Test fun theFirstGameOpensWithTheRules() {
        val a = app()
        a.save.taught = false
        TrailScene.open(a, 0)
        assertTrue(a.scene is HelpScene)
        a.scene.step(listOf(Tap(240f, 730f)))
        assertTrue(a.scene is PlayScene)
        assertTrue(a.save.taught)
    }

    @Test fun leavingTheAppPausesAndComesBackWhole() {
        val a = app()
        val s = PlayScene(a, 0, 5)
        a.go(s)
        s.step(listOf(Tap(240f, 400f)))
        repeat(300) { pass(); s.step(emptyList()) }
        s.leave()
        assertFalse(s.busy)
        val score = s.round.score
        pass(60_000)
        s.step(emptyList())
        assertEquals(score, s.round.score)
        s.back()
        repeat(10) { pass(); s.step(emptyList()) }
        assertEquals("no big jump in time", Round.State.PLAYING, s.round.state)
    }

    // ---- The data behind the stages. ----

    /**
     * The clean screen: one full refresh as a stage starts and as its results come up. The flash itself is the change
     * you see (the sign going, the results coming up), play and the music begin only once it's drawn, the panel is
     * always given back, and play itself never asks for anything.
     */
    @Test fun eachStageStartsOnACleanScreen() {
        val calls = ArrayList<String>()
        val panel = object : app.kompakt.popgun.Panel {
            override fun clean() { calls += "clean" }
            override fun release() { calls += "release" }
        }
        val s = Save(RuntimeEnvironment.getApplication()).apply { taught = true; cleanScreen = true }
        val a = App(s, null, panel) {}
        val p = PlayScene(a, 0, 3)
        a.go(p)
        val screen = Panel()
        p.invalidate(); screen.pump(p)
        // As the game loop does it: the refresh moves on, then the screen.
        fun tick(taps: List<Tap> = emptyList()) { pass(); a.stepClean(); a.scene.step(taps); screen.pump(a.scene) }
        p.step(listOf(Tap(240f, 400f)))
        assertEquals(listOf("clean"), calls)
        assertNull("nothing changes on screen before the waveform's in", p.frame())
        var waited = 0
        while (p.round.live.isEmpty() && p.round.shots == 0 && waited < 3000 && !p.busyPlaying) { tick(); waited += 16 }
        assertTrue("play begins only once the flash has been drawn: $waited ms", waited >= CLEAN_LEAD_MS + CLEAN_START_MS - 32)
        assertEquals(listOf("clean", "release"), calls)
        var frames = 0
        while (a.scene === p && frames < 12_000) { frames++; tick(if (frames % 20 == 0 && p.round.bullets == 0) listOf(Tap(240f, 770f)) else emptyList()) }
        assertEquals("play asks for nothing", listOf("clean", "release", "clean"), calls)
        assertTrue("the results come up as the flash", a.scene is ResultScene)
        repeat(((CLEAN_LEAD_MS + CLEAN_HOLD_MS) / 16 + 4).toInt()) { tick() }
        assertEquals(listOf("clean", "release", "clean", "release"), calls)
        // Leaving the app half way through a refresh still gives the panel back.
        val q = PlayScene(a, 0, 4)
        a.go(q)
        q.step(listOf(Tap(240f, 400f)))
        a.stopClean()
        assertEquals("release", calls.last())
        // Switched off, nothing is asked at all, and play begins at once.
        s.cleanScreen = false
        calls.clear()
        val r = PlayScene(a, 0, 3)
        a.go(r)
        r.step(listOf(Tap(240f, 400f)))
        assertTrue(r.busyPlaying)
        assertEquals(emptyList<String>(), calls)
    }

    /** Settings leads to the tip page and to About, and the arrow or the back key comes straight back from each. */
    @Test fun settingsLeadsToTheCoffeePageAndAbout() {
        val a = app()
        val s = SettingsScene(a).also { a.go(it) }
        val coffee = s.allButtons().single { it.label == "Buy me a coffee" }
        s.step(listOf(Tap((coffee.x + coffee.w / 2).toFloat(), (coffee.y + coffee.h / 2).toFloat())))
        assertTrue(a.scene is CoffeeScene)
        a.scene.step(listOf(Tap(30f, 40f)))
        assertTrue("the arrow goes back to Settings", a.scene === s)
        val about = s.allButtons().single { it.label == "About" }
        s.step(listOf(Tap((about.x + about.w / 2).toFloat(), (about.y + about.h / 2).toFloat())))
        assertTrue(a.scene is AboutScene)
        a.scene.back()
        assertTrue("the back key goes back to Settings", a.scene === s)
        // Every button on Settings still fits the screen and doesn't overlap another.
        val b = s.allButtons()
        for (x in b) assertTrue("${x.label} fits", x.x >= 0 && x.y >= 90 && x.x + x.w <= 480 && x.y + x.h <= 740)
        for (i in b.indices) for (j in i + 1 until b.size) {
            val p = b[i]; val q = b[j]
            assertFalse("${p.label} and ${q.label} overlap", p.x < q.x + q.w && q.x < p.x + p.w && p.y < q.y + q.h && q.y < p.y + p.h)
        }
    }

    /** Every line on the coffee and About pages fits the screen with a margin, in letters the font has. */
    @Test fun theCoffeeAndAboutWordsFitTheScreen() {
        for (l in (CoffeeScene.WORDS + AboutScene.WORDS).flatten() + CoffeeScene.ADDRESS) {
            assertTrue("'$l' is ${Font.width(l, 3)} px wide", Font.width(l, 3) <= 480 - 2 * 12)
            for (ch in l) assertTrue("no letter for '$ch' in '$l'", ch == ' ' || Font.rowsOf(ch) != null)
        }
    }

    /** The tip page's QR code is a whole QR code: 29 squares a side, with its three corner finders in place. */
    @Test fun theCoffeeCodeIsAWholeQrCode() {
        val q = CoffeeScene.QR
        assertEquals(29, q.w); assertEquals(29, q.h)
        for ((ox, oy) in listOf(0 to 0, 22 to 0, 0 to 22)) for (j in 0 until 7) for (i in 0 until 7) {
            val ring = i == 0 || j == 0 || i == 6 || j == 6
            val core = i in 2..4 && j in 2..4
            assertEquals("finder at $ox,$oy ($i,$j)", ring || core, q.at(ox + i, oy + j) == '#')
        }
    }

    @Test fun everyPictureIsTheSizeItsTargetSays() {
        for (st in Western.stages) {
            val specs = st.foes + st.friends + listOfNotNull(st.balloon, st.star, st.sign, st.dynamite, st.resident?.first) +
                st.spots.map { it.first } + st.lanes.values.map { it.spec }
            for (spec in specs.toSet()) for (pose in Pose.entries) for (frame in 0..7) {
                val p = Western.look(spec, pose, frame)
                val d = spec.drawn
                // One whose pictures go further (the piano player, knocked flat) says how far, and is drawn again that far.
                if (d != null && pose != Pose.STAND) assertTrue("${spec.name} $pose $frame fits", d.x == 0 && d.y == 0 && p.w <= d.w && p.h <= d.h)
                else {
                    assertEquals("${spec.name} $pose $frame width", spec.w, p.w)
                    assertEquals("${spec.name} $pose $frame height", spec.h, p.h)
                }
            }
        }
    }

    @Test fun everyWaveOnlyAsksForWhatItsStageHas() {
        for (st in Western.stages) for (w in st.waves) for (e in w.events) when (e) {
            'F', 'f' -> assertTrue(st.slots.isNotEmpty())
            'b', 'B' -> assertNotNull(st.title, st.balloon)
            '*' -> assertNotNull(st.title, st.star)
            's' -> assertTrue(st.title, st.sign != null && st.slots.count { it.signs } >= 2)
            'd' -> assertNotNull(st.title, st.dynamite)
            'L' -> assertTrue(st.title, st.lineups.isNotEmpty())
            else -> assertNotNull("${st.title} has no lane '$e'", st.lanes[e])
        }
        for (st in Western.stages) for (l in st.lineups) {
            assertEquals(st.title, l.size, l.toSet().size)
            for (i in l) assertTrue(st.title, i in st.slots.indices)
        }
    }

    @Test fun everythingSitsInsideTheScene() {
        for (st in Western.stages) {
            for (s in st.slots) assertTrue("${st.title} ${s.x},${s.y}", s.x >= 0 && s.x + s.w <= G.W && s.y >= G.TOP && s.y + s.h <= G.BAR)
            for ((spec, x, y) in st.spots) assertTrue(st.title, x >= 0 && x + spec.w <= G.W && y >= G.TOP && y + spec.h <= G.BAR)
            st.resident?.let { (spec, x, y) -> assertTrue(st.title, x >= 0 && x + spec.w <= G.W && y >= G.TOP && y + spec.h <= G.BAR) }
            for (l in st.lanes.values) assertTrue(st.title, l.y >= G.TOP && l.y + l.spec.h <= G.BAR)
            for (x in st.floatXs) assertTrue(st.title, x >= 0 && x + 18 <= G.W)
        }
    }

    @Test fun everyWordCanBeDrawnAndFits() {
        val shouts = (Round.FOE_WORDS + "QUICK DRAW!" + Round.POP_WORD).map { "$it +1400" } + Round.FRIEND_WORDS +
            listOf("BULLSEYE! +600", "CLEAN SWEEP! +420", "EXTRA HAT! +400", "BANG!", "KABOOM!", "+1200")
        for (w in shouts) {
            for (ch in w) assertTrue("no letter for '$ch' in $w", ch == ' ' || West.rows(ch) != null)
            assertTrue(w, West.cells(w) + Round.WORD_PAD <= G.W)
        }
        for (st in Western.stages) {
            for (ch in st.title) assertTrue(st.title, ch == ' ' || West.rows(ch) != null)
            assertTrue("${st.title} on the list", 84 + West.width(st.title, 3) <= 470)
            for (ch in st.line) assertTrue(st.line, ch == ' ' || Font.rowsOf(ch) != null)
        }
    }

    @Test fun theStoryRunsToTheEndAndEveryPageFits() {
        val a = app()
        a.go(ResultScene(a, Western.stages.size - 1, true, 100, 3, emptyList()))
        pass(600)
        val end = a.scene.allButtons().first { it.label == "The ending" }
        a.scene.step(listOf(Tap(end.x + 20f, end.y + 20f)))
        assertTrue(a.scene is StoryScene)
        repeat(Western.ending.size) { pass(600); a.scene.step(listOf(Tap(240f, 400f))) }
        assertTrue("home after the end", a.scene is TitleScene)
        for (c in Western.stages.flatMap { it.story } + Western.ending) {
            assertTrue(c.text, Font.wrap(c.text, 24).size <= (if (c.head != null) 2 else 4))
            val flip = c.picture()
            assertTrue(c.text, flip.loop.all { it in 0 until flip.count })
            assertTrue(c.text, (0 until flip.count).all { flip.frame(it).width == 480 && flip.frame(it).height == Flip.PAGE_H * 3 })
            for (ch in c.text) assertTrue("no letter for '$ch'", ch == ' ' || Font.rowsOf(ch) != null)
        }
    }

    /** The snails move on the story pages, and what's on the panel must keep matching a full redraw. */
    @Test fun storyPagesAnimateWithoutLeavingMarks() {
        val a = app()
        for (c in Western.stages.flatMap { it.story } + Western.ending) {
            val s = StoryScene(a, listOf(c)) {}
            a.go(s)
            val panel = Panel()
            s.invalidate()
            panel.pump(s)
            var posts = panel.posts
            repeat(400) {
                pass()
                s.step(emptyList())
                panel.pump(s)
                panel.matches(s, c.text)
            }
            if (c.picture().loop.size > 1) assertTrue("${c.text} moves", panel.posts > posts)
            else assertEquals("${c.text} stays still", posts, panel.posts)
        }
    }

    /**
     * As a page plays, only small things should change from frame to frame (a blink, a wave of the feelers, a wheel),
     * so the panel is never asked to redraw most of a page at once more than a couple of times a loop.
     */
    @Test fun storyFramesDifferOnlyInSmallPlaces() {
        for (c in Western.stages.flatMap { it.story } + Western.ending) {
            val f = c.picture()
            val big = f.loop.indices.count { n ->
                val a = f.loop[n]; val b = f.loop[(n + 1) % f.loop.size]
                f.changes(a, b).sumOf { it.width() * it.height() } > 480 * Flip.PAGE_H * 3 * 45 / 100
            }
            assertTrue("${c.text}: $big big changes in ${f.loop.size} frames", big <= 2)
        }
    }

    /** A hit shows one box, and a second hit close by never lands on top of it. */
    @Test fun wordsNeverCoverEachOther() {
        for (seed in 1L..6L) {
            val a = app()
            val s = PlayScene(a, 0, seed)
            a.go(s)
            s.step(listOf(Tap(240f, 400f)))
            var frames = 0
            while (a.scene === s && frames < 9000) {
                pass(); frames++
                val t = s.round.live.firstOrNull { it.spec.role == Role.FOE && it.hittable(tapOn(it).x.toInt() / 3, tapOn(it).y.toInt() / 3) }
                val taps = if (s.round.bullets == 0) listOf(Tap(240f, 770f)) else listOfNotNull(t?.let { tapOn(it) })
                s.step(taps)
                val words = s.round.flashes.filter { it.kind == Flash.Kind.WORD }
                for (x in words) for (y in words) if (x !== y) assertFalse("${x.word} on ${y.word}",
                    x.x < y.x + y.w && y.x < x.x + x.w && x.y < y.y + y.h && y.y < x.y + x.h)
            }
        }
    }

    // ---- The snails. ----

    private fun ink(s: Sprite, x: Int, y: Int) = s.bmp.getPixel(x, y) == INK

    private fun inkIn(s: Sprite, x0: Int, y0: Int, x1: Int, y1: Int): Int {
        var n = 0
        for (y in y0 until y1) for (x in x0 until x1) if (ink(s, x, y)) n++
        return n
    }

    @Test fun everyoneIsASnail() {
        assertTrue("Mosey, Belle and Hank are in the cast", WesternArt.names.containsAll(listOf("mosey", "belle", "bandana")))
        for (name in WesternArt.names) for (pose in Pose.entries) {
            val s = WesternArt.snail(name, pose)
            assertEquals("$name $pose", 24, s.w)
            assertEquals("$name $pose", 40, s.h)
            // A shell with its coil, on the ground, whatever else is going on. Except when it's just been shot to bits.
            val shell = inkIn(s, 0, 25, 16, 37)
            // An outlaw's black shirt shows where the shell was, so it's measured against the shell it had.
            val had = inkIn(WesternArt.snail(name, Pose.STAND), 0, 25, 16, 37)
            if (pose == Pose.BARE) assertTrue("$name with no shell: $shell of $had", shell < 40 || shell <= had - 30)
            else assertTrue("$name $pose has a shell: $shell", shell in 70..170)
            assertTrue("$name $pose is on the ground", inkIn(s, 1, 37, 15, 38) == 14)
            // Two feelers, one each side of the middle, somewhere above the shell.
            if (pose != Pose.HIT) {
                assertTrue("$name $pose left feeler", inkIn(s, 0, 0, 9, 2) >= 2)
                assertTrue("$name $pose right feeler", inkIn(s, 15, 0, 24, 2) >= 2)
            }
        }
    }

    /** The whole rule of the game: black hat and black shell for an outlaw, white for everyone else. */
    @Test fun outlawsWearBlackAndTownsfolkWhite() {
        val gang = WesternArt.names.filter { WesternArt.isOutlaw(it) }
        assertEquals(4, gang.size)
        for (name in WesternArt.names) {
            val s = WesternArt.snail(name, Pose.STAND)
            val shell = inkIn(s, 0, 25, 16, 37)
            val crown = inkIn(s, 7, 3, 17, 5)
            if (WesternArt.isOutlaw(name)) {
                assertTrue("$name's shell is black: $shell", shell >= 120)
                assertEquals("$name's hat is black", 20, crown)
            } else {
                assertTrue("$name's shell is white: $shell", shell <= 110)
                // Granny's grey bun comes closest, and it's a long way from a solid black hat.
                assertTrue("$name's hat isn't black: $crown", crown < 16)
            }
        }
        for (st in Western.stages) {
            for (f in st.foes) assertTrue("${f.name} in ${st.title}", WesternArt.isOutlaw(f.name))
            for (f in st.friends) if (f.name in WesternArt.names) assertFalse("${f.name} in ${st.title}", WesternArt.isOutlaw(f.name))
        }
    }

    /** Nothing gory: a hit snail is simply gone into its shell, and the hat is left where the head was. */
    @Test fun aHitSnailIsInsideItsShell() {
        for (name in WesternArt.names) {
            val s = WesternArt.snail(name, Pose.HIT)
            assertTrue("$name: no head left out: ${inkIn(s, 0, 14, 24, 22)}", inkIn(s, 0, 14, 24, 22) == 0)
            assertTrue("$name: feelers peek out", inkIn(s, 14, 22, 24, 28) in 8..20)
        }
        assertTrue("an outlaw's hat hangs in the air", inkIn(WesternArt.snail("bandana", Pose.HIT), 0, 0, 24, 10) > 80)
        assertTrue("Belle's bow hangs in the air", inkIn(WesternArt.snail("belle", Pose.HIT), 0, 0, 24, 10) > 15)
    }

    /** The pieces of a shell, wherever they're drawn, stay inside the box the game redraws for them. */
    @Test fun aShellsPiecesStayInsideTheirBox() {
        val foes = Western.stages.flatMap { it.foes }.toSet()
        assertEquals(4, foes.size)
        for (f in foes) {
            val shell = f.shell!!; val blast = f.blast!!
            assertTrue("${f.name}'s shell is in its picture", shell.x >= 0 && shell.y >= 0 && shell.x + shell.w <= f.w && shell.y + shell.h <= f.h)
            val (dx, dy) = WesternArt.SHARDS_AT
            for (s in WesternArt.shards) {
                assertEquals("${f.name}'s pieces start where their box does", dx to dy, blast.x to blast.y)
                assertEquals("and are its size", s.w to s.h, blast.w to blast.h)
            }
            // Flung wide, they clear the shell's own place and leave the face alone.
            val far = WesternArt.shards[1]
            for (y in 0 until far.h) for (x in 0 until far.w) if (far.bmp.getPixel(x, y) != CLEAR) {
                assertTrue("a piece at ${x + dx}, ${y + dy} is below the face", y + dy >= 20)
            }
        }
        for (st in Western.stages) for (f in st.friends) assertTrue("${f.name}'s shell is never shot to bits", f.shell == null)
        // The pieces are the shell's own: about as much ink flying as there was sitting there.
        val whole = inkIn(WesternArt.snail("bandana", Pose.STAND), 0, 25, 16, 37)
        for (s in WesternArt.shards) {
            var ink = 0
            for (y in 0 until s.h) for (x in 0 until s.w) if (s.bmp.getPixel(x, y) == INK) ink++
            assertTrue("$ink flying, $whole whole", ink in whole * 8 / 10..whole * 14 / 10)
        }
    }

    @Test fun onlyOutlawsEverHoldAGun() {
        for (name in WesternArt.names) {
            val stand = WesternArt.snail(name, Pose.STAND)
            val aim = WesternArt.snail(name, Pose.AIM)
            val same = (0 until 40).all { y -> (0 until 24).all { x -> stand.bmp.getPixel(x, y) == aim.bmp.getPixel(x, y) } }
            if (WesternArt.isOutlaw(name)) assertFalse("$name shows a gun and a warning", same)
            else assertTrue("$name never aims", same)
        }
    }

    @Test fun theStoryIsTheSameEveryTimeAndStarsTheSnails() {
        val cards = Western.stages.flatMap { it.story } + Western.ending
        assertEquals(11, cards.size)
        for (c in cards) {
            val a = c.picture(); val b = c.picture()
            assertEquals(c.text, a.count, b.count)
            for (i in 0 until a.count) assertTrue("${c.text} frame $i", a.frame(i).sameAs(b.frame(i)))
            assertTrue("${c.text} loops", a.loop.size >= 2)
        }
        val words = cards.joinToString(" ") { it.text }
        for (name in listOf("Mosey", "Belle", "Hank", "snail")) assertTrue(name, words.contains(name))
    }

    @Test fun savedScoresStayWithTheirStagesWhateverTheOrder() {
        val keys = Western.stages.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals("High Noon's old scores stay High Noon's", 3, Western.stages.first { it.duel }.key)
    }

    @Test fun buttonsAreBigEnoughAndTheirWordsFit() {
        val a = app()
        val screens = listOf<Scene>(TitleScene(a), SettingsScene(a), HelpScene(a, TitleScene(a)) {},
            ResultScene(a, 0, true, 100, 1, emptyList()), ResultScene(a, Western.stages.size - 1, true, 100, 1, emptyList()), ResultScene(a, 1, false, 100, 0, emptyList()))
        for (s in screens) {
            s.enter()
            for (b in s.allButtons()) {
                assertTrue("${b.label} is ${b.w} x ${b.h}", b.h >= 60 && b.w >= 60)
                assertTrue("${b.label} on screen", b.x >= 0 && b.x + b.w <= 480 && b.y >= 0 && b.y + b.h <= 800)
                assertTrue("${b.label} fits", West.width(b.label, b.dot) <= b.w - 12)
            }
        }
    }
}
