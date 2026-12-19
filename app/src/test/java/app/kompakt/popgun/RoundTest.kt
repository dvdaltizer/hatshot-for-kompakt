package app.kompakt.popgun

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Plays every stage with bots of different skill, and checks the rules. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [31])
class RoundTest {
    private val stages = Western.stages.filter { !it.duel }

    /** A player who sees a target [reaction] ms after it's out and taps its middle, reloading when low. */
    private var clockAtEnd = 0

    private fun play(stage: Stage, pace: Pace, reaction: Int, seed: Long, shootsFriends: Boolean = false, ev: Events = NoEvents,
                     atShells: Boolean = false): Round {
        val r = Round(stage, pace, ev, seed)
        val seen = HashMap<Target, Int>()
        var clock = 0
        var nextShot = 0
        while (r.state == Round.State.PLAYING && clock < 300_000) {
            r.tick(16)
            clock += 16
            for (t in r.live) seen[t] = (seen[t] ?: 0) + 16
            if (r.bullets == 0) { r.reload(); continue }
            if (clock < nextShot) continue
            val mark = r.live.firstOrNull { t ->
                val wanted = t.spec.role != Role.FRIEND || shootsFriends
                val ready = (seen[t] ?: 0) >= reaction
                wanted && ready && t.hittable(t.x + t.spec.w / 2, aimY(t))
            }
            if (mark != null) {
                // Going for the shell, when it's in view and nothing else is in the way; the hat otherwise.
                val box = mark.spec.shell
                val sx = mark.x + (box?.x ?: 0) + (box?.w ?: 0) / 2; val sy = mark.y + (box?.y ?: 0) + 2
                if (atShells && box != null && r.live.all { (it === mark) == it.hittable(sx, sy) }) r.shoot(sx, sy)
                else r.shoot(mark.x + mark.spec.w / 2, aimY(mark))
                nextShot = clock + 220
            }
        }
        clockAtEnd = clock
        return r
    }

    private fun aimY(t: Target): Int {
        val s = t.slot ?: return t.y + t.spec.h / 2
        return maxOf(t.y, s.y) + 8
    }

    @Test fun aGoodPlayerClearsEveryStageAtEveryPace() {
        for (s in stages) for (p in Pace.entries) for (seed in 1L..8L) {
            val r = play(s, p, 450, seed)
            assertEquals("${s.title} ${p.label} seed $seed", Round.State.WON, r.state)
            assertTrue("${s.title} is hit-free for a good player: ${r.hearts}", r.hearts >= 3)
        }
    }

    @Test fun aSlowPlayerStillClearsTheFirstStageOnCalm() {
        for (seed in 1L..8L) assertEquals(Round.State.WON, play(stages[0], Pace.CALM, 1100, seed).state)
    }

    @Test fun nobodyPlayingLosesInTheEnd() {
        for (s in stages) {
            val r = Round(s, Pace.NORMAL, NoEvents, 3)
            var clock = 0
            while (r.state == Round.State.PLAYING && clock < 300_000) { r.tick(16); clock += 16 }
            assertEquals(s.title, Round.State.LOST, r.state)
        }
    }

    @Test fun stagesRunAboutAMinute() {
        for (s in stages) {
            val r = Round(s, Pace.NORMAL, NoEvents, 5)
            val seen = HashMap<Target, Int>()
            var clock = 0
            while (r.state == Round.State.PLAYING && clock < 300_000) {
                r.tick(16); clock += 16
                for (t in r.live) seen[t] = (seen[t] ?: 0) + 16
                if (r.bullets == 0) r.reload()
                r.live.firstOrNull { it.spec.role != Role.FRIEND && (seen[it] ?: 0) > 500 && it.hittable(it.x + it.spec.w / 2, aimY(it)) }
                    ?.let { r.shoot(it.x + it.spec.w / 2, aimY(it)) }
            }
            assertTrue("${s.title} took ${clock / 1000} s", clock in 35_000..95_000)
            println("${s.title}: ${clock / 1000} s, ${r.foesTotal} outlaws, score ${r.score}, stars ${r.stars}")
        }
    }

    @Test fun drawingNeverLeavesTheScreen() {
        val ev = object : Events by NoEvents {
            override fun dirty(x: Int, y: Int, w: Int, h: Int) {
                assertTrue("$x,$y ${w}x$h", y >= 0 && y + h <= G.H && w > 0 && h > 0)
            }
        }
        for (s in stages) play(s, Pace.NORMAL, 500, 9, ev = ev)
    }

    @Test fun slotsDontOverlap() {
        for (s in stages) s.slots.forEachIndexed { i, a -> s.slots.forEachIndexed { j, b ->
            if (i < j) assertTrue("${s.title} $i and $j",
                a.x + a.w <= b.x || b.x + b.w <= a.x || a.y + a.h <= b.y || b.y + b.h <= a.y)
        } }
    }

    /** A target must be at least a fingertip wide: 16 game pixels is 48 panel pixels, about 6 mm. */
    @Test fun peepingTargetsAreBigEnoughToTap() {
        for (s in stages) for (slot in s.slots) assertTrue(s.title, minOf(slot.w, slot.reach) >= 16)
    }

    @Test fun aMissEndsAStreakAndUsesABullet() {
        val r = Round(stages[0], Pace.NORMAL, NoEvents, 1)
        r.shoot(2, 230)
        assertEquals(Round.BULLETS - 1, r.bullets)
        assertEquals(0, r.streak)
        assertEquals(1, r.shots)
        assertEquals(0, r.hits)
    }

    @Test fun anEmptyGunDoesNothingUntilReloaded() {
        val r = Round(stages[0], Pace.NORMAL, NoEvents, 1)
        repeat(Round.BULLETS) { r.shoot(2, 230) }
        assertEquals(0, r.bullets)
        r.shoot(2, 230)
        assertEquals(Round.BULLETS, r.shots)
        r.reload()
        r.shoot(2, 230)
        assertEquals("no shooting while loading", Round.BULLETS, r.shots)
        repeat(40) { r.tick(16) }
        assertEquals(Round.BULLETS, r.bullets)
    }

    @Test fun shootingAFriendCostsAHat() {
        val r = play(stages[0], Pace.NORMAL, 300, 2, shootsFriends = true)
        assertTrue(r.friendsHit > 0)
        assertTrue(r.hearts < Round.START_HEARTS || r.state == Round.State.LOST)
    }

    @Test fun threeDuelsWinTheShowdown() {
        var clock = 0
        lateinit var d: Duel
        var over = false
        val ev = object : DuelEvents {
            override fun changed() = Unit
            override fun fx(fx: Fx) = Unit
            override fun buzz() = Unit
            override fun finished() { over = true }
        }
        d = Duel(Pace.NORMAL, ev, 4)
        while (!over && clock < 60_000) {
            d.tick(16); clock += 16
            if (d.phase == Duel.Phase.DRAW) d.shoot()
        }
        assertTrue(d.beatBoss)
        assertEquals(3, d.stars)
    }

    @Test fun targetsOnlyHasNoPeopleAndNobodyShootsBack() {
        for (s in stages) for (seed in 1L..6L) {
            val r = Round(s, Pace.NORMAL, NoEvents, seed, gentle = true)
            var clock = 0
            while (r.state == Round.State.PLAYING && clock < 300_000) {
                r.tick(16); clock += 16
                for (t in r.live) {
                    assertTrue("${s.title}: ${t.spec.name} is out", t.spec.role != Role.FOE && t.spec.role != Role.LOB)
                    assertTrue("${s.title}: ${t.spec.name} is out", t.spec.role != Role.FRIEND || t.forever)
                }
            }
            assertEquals("${s.title} ends by itself", Round.State.WON, r.state)
            assertEquals("${s.title} takes no hats", Round.START_HEARTS, r.hearts)
            assertEquals("${s.title} counts its targets down", 0, r.foesLeft)
        }
    }

    @Test fun aShotOnTheShellBlowsItToBits() {
        val stage = stages.first { it.title == "The Rusty Spur" }   // its upstairs rooms show a snail whole
        var seen = 0
        for (seed in 1L..6L) {
            val marks = ArrayList<IntArray>()
            val r = Round(stage, Pace.NORMAL, object : Events by NoEvents {
                override fun dirty(x: Int, y: Int, w: Int, h: Int) { marks += intArrayOf(x, y, w, h) }
            }, seed)
            var clock = 0
            var t: Target? = null
            while (t == null && clock < 60_000) {
                r.tick(16); clock += 16
                t = r.live.firstOrNull { it.spec.role == Role.FOE && it.phase == Phase.OUT && it.slotIndex in 0..2 }
            }
            t!!
            val box = t.spec.shell!!
            val score = r.score
            marks.clear()
            r.shoot(t.x + box.x + box.w / 2, t.y + box.y + box.h / 2)
            assertEquals("seed $seed: the shell is gone", Pose.BARE, t.pose)
            val pieces = r.flashes.single { it.kind == Flash.Kind.SHARDS }
            assertFalse("just parted", pieces.far)
            assertEquals(1, r.shellsPopped)
            assertEquals("it counts as an outlaw hit", 1, r.foesHit)
            assertTrue(r.score > score)
            assertTrue("it says so", r.flashes.any { it.kind == Flash.Kind.WORD && (it.word.startsWith(Round.POP_WORD) || it.word.startsWith("QUICK DRAW!")) })
            // The pieces' whole box was marked for redrawing, and the word went up over the hat, clear of the face.
            fun marked() = marks.any { it[0] <= pieces.x && it[1] <= pieces.y && it[0] + it[2] >= pieces.x + pieces.w && it[1] + it[3] >= pieces.y + pieces.h }
            assertTrue("the pieces' box is redrawn", marked())
            val word = r.flashes.single { it.kind == Flash.Kind.WORD }
            assertTrue("the word is above the face", word.y + word.h <= t.y + 10)
            assertFalse("no second helping", t.hittable(t.x + 12, t.y + 12))
            marks.clear()
            repeat(12) { r.tick(16) }
            assertTrue("flung wide", pieces.far)
            assertTrue("and that's redrawn too", marked())
            marks.clear()
            repeat(50) { r.tick(16) }
            assertTrue("and gone", r.flashes.none { it.kind == Flash.Kind.SHARDS })
            assertTrue("leaving nothing behind", marked())
            seen++
        }
        assertEquals(6, seen)
    }

    /**
     * A shot on the shell is the harder shot and scores double: the same stage played the same way comes out the same
     * length, with the same hits and hats, and only the score is higher. A shot on the hat never sets a shell off.
     */
    @Test fun shellShotsScoreDoubleAndChangeNothingElse() {
        var more = 0
        for (s in stages) for (seed in 1L..4L) {
            val a = play(s, Pace.NORMAL, 450, seed)
            val clockA = clockAtEnd
            val b = play(s, Pace.NORMAL, 450, seed, atShells = true)
            assertEquals("${s.title} $seed length", clockA, clockAtEnd)
            assertEquals(a.hearts, b.hearts); assertEquals(a.shots, b.shots); assertEquals(a.hits, b.hits)
            assertEquals(a.foesHit, b.foesHit); assertEquals(a.bestStreak, b.bestStreak)
            assertEquals("${s.title} $seed: hat shots never set a shell off", 0, a.shellsPopped)
            if (b.shellsPopped > 0) assertTrue("${s.title} $seed: shells score more: ${b.score} against ${a.score}", b.score > a.score)
            else assertEquals(a.score, b.score)
            more += b.shellsPopped
        }
        assertTrue("aiming for shells sets a good many off: $more", more > 40)
    }

    /** The first hit of a stage, on the hat and on the shell, after the quick-draw moment: 100 against 200. */
    @Test fun aShellIsWorthTwoHats() {
        val stage = stages.first { it.title == "The Rusty Spur" }
        for (seed in 1L..5L) {
            fun firstHit(onShell: Boolean): Int {
                val r = Round(stage, Pace.NORMAL, NoEvents, seed)
                var clock = 0
                while (clock < 60_000) {
                    r.tick(16); clock += 16
                    val t = r.live.firstOrNull { it.spec.role == Role.FOE && it.phase == Phase.OUT && it.seen > 500 && it.slotIndex in 0..2 }
                    if (t != null) {
                        val box = t.spec.shell!!
                        if (onShell) r.shoot(t.x + box.x + box.w / 2, t.y + box.y + box.h / 2) else r.shoot(t.x + 12, t.y + 4)
                        assertEquals(onShell, t.pose == Pose.BARE)
                        return r.score
                    }
                }
                error("nobody came out")
            }
            assertEquals("seed $seed hat", 100, firstHit(false))
            assertEquals("seed $seed shell", 100 * Round.SHELL_TIMES, firstHit(true))
        }
    }

    /** What the results page says the next star needs is what the stars actually ask for. */
    @Test fun theNextStarSaysWhatItTakes() {
        for (s in stages) for (seed in 1L..3L) for (reaction in listOf(300, 600, 900)) {
            val r = play(s, Pace.NORMAL, reaction, seed, shootsFriends = seed == 3L)
            val hint = r.nextStar
            when (r.stars) {
                3 -> assertEquals(null, hint)
                0 -> assertEquals(if (r.lostDear) null else "Finish the stage for a star.", hint)
                else -> {
                    assertTrue("${r.stars} stars: $hint", hint!!.startsWith("Next star: "))
                    val aim = if (r.stars == 1) Round.TWO_STAR_AIM else Round.THREE_STAR_AIM
                    val hats = if (r.stars == 1) Round.TWO_STAR_HATS else Round.THREE_STAR_HATS
                    assertEquals(hint, r.accuracy < aim, hint.contains("$aim% accuracy"))
                    assertEquals(hint, r.hearts < hats, hint.contains("$hats hats left"))
                    if (r.stars == 2) assertEquals(hint, r.friendsHit > 0, hint.contains("no friends hit"))
                    assertTrue("it fits on three lines: $hint", Font.wrap(hint, 24).size <= 3)
                }
            }
        }
    }

    /** Belle is who you came for: one hit on her, at the jailhouse window or on the train, and the stage is over. */
    @Test fun hittingBelleEndsTheStage() {
        for (title in listOf("The Jailhouse", "The Iron Horse")) {
            val stage = stages.first { it.title == title }
            for (seed in 1L..4L) {
                var finished = 0
                val r = Round(stage, Pace.NORMAL, object : Events by NoEvents { override fun finished() { finished++ } }, seed)
                var clock = 0
                var belle: Target? = null
                while (belle == null && clock < 120_000 && r.state == Round.State.PLAYING) {
                    r.tick(16); clock += 16
                    if (r.bullets == 0) r.reload()
                    belle = r.live.firstOrNull { it.spec.dear && it.rise == 2 && it.phase == Phase.OUT && it.hittable(it.x + 12, it.y + 14) }
                    // Keep the gang off meanwhile, so the stage lasts till she shows.
                    if (belle == null && clock % 320 == 0) r.live.firstOrNull { it.spec.role == Role.FOE && it.seen > 300 && it.hittable(it.x + 12, maxOf(it.y, it.slot?.y ?: it.y) + 8) }
                        ?.let { r.shoot(it.x + 12, maxOf(it.y, it.slot?.y ?: it.y) + 8) }
                }
                belle ?: error("$title $seed: Belle never showed")
                val hats = r.hearts
                r.shoot(belle.x + 12, belle.y + 14)
                assertEquals("$title $seed", Round.State.LOST, r.state)
                assertTrue(r.lostDear)
                assertEquals("it isn't a hat that's lost", hats, r.hearts)
                assertEquals(1, finished)
                assertEquals("no star to chase after that", null, r.nextStar)
                repeat(200) { r.tick(16) }
                assertEquals("and nothing more happens", hats, r.hearts)
            }
        }
    }

    /** Every tune's melody is exactly as long as its chords, so it loops without a stumble. */
    @Test fun everyTuneFitsItsBars() {
        for (song in listOf(Songs.TRAIL, Songs.STORE, Songs.RAG, Songs.BANK, Songs.MESA, Songs.IRON, Songs.JAIL, Songs.NOON)) {
            assertEquals(song.name, song.total, song.leadLength)
            // No note slipped an octave too far either way: everything stays within the lead's four octaves.
            for (n in song.lead) assertTrue("${song.name}: a note out of range: ${n.midi}", n.midi in 55..108)
        }
    }

    @Test fun friendsNeverLoseTheirShells() {
        for (s in stages) {
            val r = play(s, Pace.NORMAL, 300, 2, shootsFriends = true, atShells = true)
            assertTrue(r.friendsHit > 0)
            // Whoever's still out when it ends: nobody but an outlaw is ever left bare. (The piano player's BARE is him
            // back on his stool after a fall, getting his breath: his shell's on his back.)
            for (t in r.live) if (t.spec.role != Role.FOE && !t.spec.plays) assertTrue(t.pose != Pose.BARE)
        }
        val gentle = Round(stages[0], Pace.NORMAL, NoEvents, 3, gentle = true)
        var clock = 0
        while (gentle.state == Round.State.PLAYING && clock < 300_000) {
            gentle.tick(16); clock += 16
            if (gentle.bullets == 0) gentle.reload()
            gentle.live.firstOrNull { it.hittable(it.x + it.spec.w / 2, it.y + it.spec.h / 2) }?.let { gentle.shoot(it.x + it.spec.w / 2, it.y + it.spec.h / 2) }
        }
        assertEquals("targets only has no shells to pop", 0, gentle.shellsPopped)
    }

    @Test fun everySoundCanBeMade() {
        for (fx in Fx.entries) {
            val pcm = Sfx.render(fx, 22050)
            assertTrue("$fx has some length", pcm.size > 500)
            assertTrue("$fx makes a sound", pcm.any { kotlin.math.abs(it.toInt()) > 1500 })
            assertTrue("$fx ends quietly, with no click", kotlin.math.abs(pcm.last().toInt()) < 3000)
        }
    }

    @Test fun tappingBeforeTheWordIsAFoul() {
        val ev = object : DuelEvents {
            override fun changed() = Unit
            override fun fx(fx: Fx) = Unit
            override fun buzz() = Unit
            override fun finished() = Unit
        }
        val d = Duel(Pace.NORMAL, ev, 4)
        d.shoot()
        assertEquals(Duel.Phase.FOUL, d.phase)
        assertEquals(Duel.HEARTS - 1, d.hearts)
    }

    /** What a duel says: DRAW and its lookalikes (the tricks), and with no tricks only DRAW; nothing at all at first. */
    @Test fun theDuelSaysDrawOrALookalikeAndNothingAtFirst() {
        for (tricks in listOf(true, false)) for (seed in 1L..6L) {
            val seen = HashSet<String>()
            var first = -1
            var clock = 0
            lateinit var d: Duel
            val ev = object : DuelEvents {
                override fun changed() { seen += d.word; if (first < 0) first = clock }
                override fun fx(fx: Fx) = Unit
                override fun buzz() = Unit
                override fun finished() = Unit
            }
            d = Duel(Pace.NORMAL, ev, seed, tricks = tricks)
            while (d.phase != Duel.Phase.DONE && clock < 120_000) {
                d.tick(16); clock += 16
                if (d.phase == Duel.Phase.DRAW && clock % 3 == 0) d.shoot()
            }
            val words = seen.filter { it.first().isLetter() && !it.endsWith(" MS") }.toSet() - "TOO SLOW!" - "TOO SOON!"
            val allowed = setOf("STEADY...", "DRAW!") + if (tricks) Duel.FAKE_WORDS else emptyList()
            assertTrue("$words", allowed.containsAll(words))
            assertTrue("the stage opens quietly: first word at $first", first >= Duel.FIRST_WORD_MS)
        }
        // Lookalikes, not swearing or stand-ins for it.
        for (w in Duel.FAKE_WORDS) assertTrue(w, w.startsWith("DR") && w != "DRAW!" && w !in setOf("DRAT!", "DANG!", "DARN!"))
    }

    private fun stage(title: String) = Western.stages.first { it.title == title }
    private fun tick(r: Round, ms: Int) { var left = ms; while (left > 0) { r.tick(16); left -= 16 } }
    private fun middle(b: Box) = (b.x + b.w / 2) to (b.y + b.h / 2)

    /**
     * The scenery: a sack spills once for its points and is then just a sack on the floor; the till rings every time
     * and costs nothing but the bullet (not held against your aim, nor your streak); a money bag is back in 4 s.
     */
    @Test fun sceneryScoresOnceRingsForFunAndComesBack() {
        val store = Round(stage("General Store"), Pace.NORMAL, NoEvents, 1)
        val oats = store.props.first { it.prop.name == WesternProps.OATS }
        val (ox, oy) = middle(oats.prop.box)
        store.shoot(ox, oy)
        assertEquals(20, store.score)
        assertEquals(1, oats.step)
        tick(store, 1500)
        assertEquals("the grain has run out", 2, oats.step)
        store.shoot(ox, oy)
        assertEquals("a spilt sack is spilt: no more points", 20, store.score)
        assertEquals(1, oats.times)

        val till = store.props.first { it.prop.name == WesternProps.TILL }
        val shots = store.shots; val hits = store.hits; val score = store.score
        val (tx, ty) = middle(till.prop.box)
        store.reload(); tick(store, 600)
        repeat(3) { store.shoot(tx, ty) }
        assertEquals(3, till.times)
        assertEquals("the till's for fun", score, store.score)
        assertEquals("and isn't held against your aim", shots, store.shots)
        assertEquals(hits, store.hits)
        store.reload(); tick(store, 600)
        val numbers = (1..5).map { store.shoot(tx, ty); tick(store, 100); WesternProps.tillShows(till) }
        assertTrue("a new number every time: $numbers", numbers.zipWithNext().all { (a, b) -> a != b })

        val bank = Round(stage("Dry Gulch Bank"), Pace.NORMAL, NoEvents, 2)
        val bag = bank.props.first { it.prop.name == WesternProps.BAG }
        val (bx, by) = middle(bag.prop.box)
        bank.shoot(bx, by)
        assertTrue(bag.shot)
        tick(bank, 3900)
        assertTrue(bag.shot)
        tick(bank, 200)
        assertFalse("back again", bag.shot)
    }

    /** Each piece of scenery makes its own sound when it's shot, as on the Light Phone: not just the gunshot. */
    @Test fun sceneryMakesItsOwnSound() {
        val want = mapOf(WesternProps.OATS to Fx.Spill, WesternProps.RICE to Fx.Spill, WesternProps.EGGS to Fx.Crack, WesternProps.TILL to Fx.Till,
            WesternProps.CLOCK to Fx.Ting, WesternProps.SHELF to Fx.Clink, WesternProps.MIRROR to Fx.Crack, WesternProps.KEG to Fx.Water,
            WesternProps.SPITTOON to Fx.Ting, WesternProps.GLASS to Fx.Clink, WesternProps.BAG to Fx.Jingle, WesternProps.SIGN to Fx.Crack,
            WesternProps.TROUGH to Fx.Water, WesternProps.BARRELS to Fx.Water, WesternProps.JAIL_SIGN to Fx.Crack)
        val heard = HashSet<String>()
        for (st in Western.stages) for (prop in st.props) {
            val got = ArrayList<Fx>()
            val ev = object : Events by NoEvents { override fun fx(fx: Fx) { got += fx } }
            val r = Round(st, Pace.NORMAL, ev, 1)
            val (x, y) = middle(prop.box)
            r.shoot(x, y)
            assertEquals(prop.name, want.getValue(prop.name), got.last())
            heard += prop.name
        }
        assertEquals(want.keys, heard)
    }

    /** The crate of TNT goes up, takes whoever's behind it, and nobody hides there till another's pushed in. */
    @Test fun theTntGoesUpAndAnotherIsPushedIn() {
        val canyon = stage("Buzzard Canyon")
        val r = Round(canyon, Pace.NORMAL, NoEvents, 4)
        val box = canyon.tnt!!
        tick(r, 400)
        val (cx, cy) = middle(box)
        r.shoot(cx, cy)
        assertEquals(1, r.tntBlown)
        assertFalse(r.tntReady)
        var clock = 0
        while (!r.tntReady && clock < 20_000) {
            r.tick(16); clock += 16
            assertTrue("nobody comes out from behind a crate that's gone", r.tntReady || r.live.none { it.slotIndex == canyon.tntSlot && it.phase == Phase.RISING })
            if (r.bullets == 0) r.reload()
        }
        assertTrue("another crate, ${Round.TNT_BACK_MS + Round.TNT_PUSH_MS} ms later: $clock", clock in Round.TNT_BACK_MS..Round.TNT_BACK_MS + Round.TNT_PUSH_MS + 32)
    }

    /** Black Shell Hank takes three shots to finish: his hat, his bandana, then his shell; in Targets only, one. */
    @Test fun hankTakesThreeShots() {
        for (tricks in listOf(true, false)) {
            lateinit var d: Duel
            val ev = object : DuelEvents {
                override fun changed() = Unit
                override fun fx(fx: Fx) = Unit
                override fun buzz() = Unit
                override fun finished() = Unit
            }
            d = Duel(Pace.NORMAL, ev, 5, tricks = tricks)
            var clock = 0
            var draws = 0
            while (d.phase != Duel.Phase.DONE && clock < 200_000) {
                d.tick(16); clock += 16
                if (d.phase == Duel.Phase.DRAW && d.drawnFor >= 100) { d.shoot(); draws++ }
            }
            assertTrue(d.beatBoss)
            assertEquals(if (tricks) Duel.NEEDED - 1 + Duel.BOSS_TAKES else Duel.NEEDED, draws)
        }
    }
}
