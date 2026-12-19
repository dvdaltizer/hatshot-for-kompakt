package app.kompakt.popgun

import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Writes the touches tools/probe plays on the phone. A stage dealt from a fixed seed plays out the same way every time,
 * so a player who shoots each outlaw a little after it's out can be worked out here and replayed there by the clock.
 * Run with `PROBE_SCRIPT=1 gradle :app:testDebugUnitTest --tests '*ProbeScript'`; the files land in app/build/probe.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [31])
class ProbeScript {
    private class Shot(val at: Int, val gx: Int, val gy: Int, val what: String)

    /** The phone's steps are 16 or 17 ms; [ticks] is the pattern to play with. */
    private fun dt(n: Int, ticks: IntArray) = ticks[n % ticks.size]

    /** Plays [stage] with a careful player for [ms]; returns what was tapped, when, and a line for each thing seen. */
    private fun plan(stage: Stage, seed: Long, ms: Int, react: Int, apart: Int, log: StringBuilder?): List<Shot> {
        val r = Round(stage, Pace.NORMAL, NoEvents, seed)
        val out = HashMap<Target, Int>()
        val known = HashSet<Target>()
        val shots = ArrayList<Shot>()
        var clock = 0; var n = 0; var next = 0; var emptyAt = -1
        val ticks = intArrayOf(17, 17, 16)
        while (clock < ms && r.state == Round.State.PLAYING) {
            val d = dt(n++, ticks)
            // Taps first, then time, as PlayScene does.
            if (clock >= next) {
                if (r.bullets == 0 && r.reloading == 0) {
                    if (emptyAt < 0) emptyAt = clock
                    if (clock - emptyAt >= 400) { shots += Shot(clock, 80, G.BAR + 12, "reload"); r.reload(); next = clock + apart; emptyAt = -1 }
                } else if (r.reloading == 0) {
                    val t = r.live.firstOrNull { t ->
                        val role = t.spec.role
                        val seen = out[t] ?: 0
                        when (role) {
                            Role.FOE, Role.SIGN -> t.phase == Phase.OUT && seen >= react && t.hittable(aimX(t), aimY(t))
                            Role.FLOAT, Role.STAR -> seen >= react + 300 && t.y > G.TOP + 30 && t.hittable(aimX(t), aimY(t))
                            else -> false
                        }
                    }
                    if (t != null) {
                        val x = aimX(t); val y = aimY(t)
                        val before = r.hits
                        r.shoot(x, y)
                        shots += Shot(clock, x, y, "${t.spec.name}${if (t.slot != null) " slot ${t.slotIndex}" else ""}${if (r.hits == before) " MISSED" else ""}")
                        next = clock + apart
                    }
                }
            }
            r.tick(d)
            clock += d
            for (t in r.live) {
                if (known.add(t)) log?.append("%6d  %s comes%s\n".format(clock, t.spec.name, if (t.slot != null) " at slot ${t.slotIndex}" else ""))
                if (t.slot == null || t.phase == Phase.OUT) out[t] = (out[t] ?: 0) + d
            }
        }
        log?.append("%6d  end: %s, score %d, hats %d\n".format(clock, r.state, r.score, r.hearts))
        return shots
    }

    private fun aimX(t: Target): Int {
        val s = t.slot ?: return t.x + t.spec.w / 2
        return (maxOf(t.x, s.x) + minOf(t.x + t.spec.w, s.x + s.w)) / 2
    }

    private fun aimY(t: Target): Int {
        val s = t.slot ?: return t.y + t.spec.h / 2
        return maxOf(t.y, s.y) + 8
    }

    /** Replays [shots] by the clock alone, [late] ms out and with other step lengths, as the phone might. */
    private fun replay(stage: Stage, seed: Long, ms: Int, shots: List<Shot>, late: Int, ticks: IntArray): List<String> {
        val r = Round(stage, Pace.NORMAL, NoEvents, seed)
        val got = ArrayList<String>()
        var clock = 0; var n = 0; var i = 0
        while (clock < ms && r.state == Round.State.PLAYING) {
            val d = dt(n++, ticks)
            while (i < shots.size && shots[i].at + late <= clock) {
                val s = shots[i++]
                if (s.gy >= G.BAR) { r.reload(); got += "reload ${r.reloading > 0}" }
                else { val h = r.hits; val f = r.foesHit; r.shoot(s.gx, s.gy); got += "hit ${r.hits - h} foe ${r.foesHit - f} score ${r.score}" }
            }
            r.tick(d)
            clock += d
        }
        return got
    }

    private val shakes = listOf(-60 to intArrayOf(16), 60 to intArrayOf(17), 45 to intArrayOf(16, 17), -45 to intArrayOf(17, 16, 17, 33), 90 to intArrayOf(17, 16),
        -90 to intArrayOf(16, 17, 17), 30 to intArrayOf(33, 17), -30 to intArrayOf(17))

    /** How many of [shots] come out the same however the phone's clock wobbles. */
    private fun steady(stage: Stage, seed: Long, ms: Int, shots: List<Shot>): Int {
        val exact = replay(stage, seed, ms, shots, 0, intArrayOf(17, 17, 16))
        var n = exact.size
        for ((late, ticks) in shakes) {
            val got = replay(stage, seed, ms, shots, late, ticks)
            var same = 0
            while (same < minOf(exact.size, got.size) && exact[same] == got[same]) same++
            n = minOf(n, same)
        }
        return n
    }

    private fun write(name: String, index: Int, ms: Int, react: Int, apart: Int, seeds: LongRange) {
        val stage = Western.stages[index]
        // The seed whose plan stays true longest when the clock wobbles; the run ends just after its last sure tap.
        var best = seeds.first; var bestN = -1; var bestEnd = 0
        for (seed in seeds) {
            val shots = plan(stage, seed, ms, react, apart, null)
            val n = steady(stage, seed, ms, shots)
            val hits = shots.take(n).count { it.what != "reload" }
            if (hits > bestN) { best = seed; bestN = hits; bestEnd = if (n == shots.size) ms else shots[n - 1].at + 1600 }
            if (react < 100_000) println("$name seed $seed: ${shots.size} taps, first $n steady ($hits shots), to ${if (n > 0) shots[n - 1].at else 0} ms")
        }
        val log = StringBuilder()
        val end = if (react < 100_000) bestEnd else ms
        val shots = plan(stage, best, end, react, apart, log).let { all -> all.take(steady(stage, best, ms, plan(stage, best, ms, react, apart, null)).coerceAtMost(all.size)) }
        val dir = File("build/probe").apply { mkdirs() }
        File(dir, "$name.stage").writeText("$index\n")
        // Times are from the tap that starts the stage, which the probe makes 2.5 s after it begins.
        val taps = StringBuilder("W 2500\nD 240 400\nW 40\nU 240 400\n")
        for (s in shots) taps.append("A ${s.at}\nD ${s.gx * 3 + 1} ${s.gy * 3 + 1}\nW 40\nU ${s.gx * 3 + 1} ${s.gy * 3 + 1}\n")
        taps.append("A ${end}\n")
        File(dir, "$name.taps").writeText(taps.toString())
        File(dir, "$name.seed").writeText("$best\n")
        File(dir, "$name.plan").writeText("seed $best, ${end} ms\n" + shots.joinToString("\n") { "%6d  %3d %3d  %s".format(it.at, it.gx, it.gy, it.what) } + "\n\n" + log)
        println("$name: seed $best, ${shots.size} taps in ${end / 1000} s")
        println(File(dir, "$name.plan").readText())
    }

    @Test fun writeTheScripts() {
        assumeTrue(System.getenv("PROBE_SCRIPT") != null)
        // Shooting: each outlaw about 0.7 s after it's out, never two taps within 0.9 s, as a steady player would.
        val street = Western.stages.indexOfFirst { it.title == "Dusty Street" }
        val train = Western.stages.indexOfFirst { Western.rolling(it) != null }
        write("street-play", street, 40_000, 700, 900, 1L..60L)
        write("train-play", train, 34_000, 700, 900, 1L..60L)
        // Watching: the stage starts and nobody touches it. Same deals as the shooting runs.
        write("street-watch", street, 11_000, 1_000_000, 900, File("build/probe/street-play.seed").readText().trim().toLong().let { it..it })
        write("train-watch", train, 9_000, 1_000_000, 900, File("build/probe/train-play.seed").readText().trim().toLong().let { it..it })
        // The test card runs by its own clock (ProbeScene): the probe only has to watch for as long as it takes.
        File("build/probe/rule.taps").writeText("W 20500\n")
    }
}
