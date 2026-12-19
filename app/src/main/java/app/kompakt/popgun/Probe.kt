package app.kompakt.popgun

import android.content.Intent
import android.util.Log
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * For measuring what the Kompakt's panel does with this game (tools/probe, docs/panel.md): what a test run asked for,
 * and a log of every touch, shot and post on the clock the panel probe uses (`System.nanoTime`). Only the probe build
 * (`BuildConfig.PROBE`, the copy that installs beside the real game) reads the switches or writes the log; in the game
 * itself nothing here is ever set, and the compiler drops it.
 */
object Probe {
    private const val TAG = "PopgunProbe"

    /**
     * Post each changed patch as a buffer of its own, as the game did up to 1.1.0, rather than everything a step
     * changed as one. Only for measuring the one against the other: see [Board].
     */
    var each = false
    /** Open straight into this stage (under 0: the first page, as usual), dealt from [seed]. */
    var stage = -1
    var seed = 1L
    /** "rule": open the panel's test card ([ProbeScene]) rather than the game. */
    var test = ""
    private var run = "run"

    const val TOUCH = 1
    const val SHOT = 3
    const val POST = 4
    const val MODE = 5
    const val LOOP = 7
    const val START = 8
    const val TEST = 9

    private const val N = 8

    /** The log's room, made only when the probe build first writes to it: the game itself never does. */
    private object Book {
        val lines = LongArray(N * 40_000)
        val at = AtomicInteger()
    }

    /** `am start ... --ei stage 0 --el seed 3 --es post patch --es run a1`, or `--es test rule`. */
    fun read(intent: Intent?) {
        val e = intent?.extras ?: return
        stage = e.getInt("stage", -1)
        seed = e.getLong("seed", 1L)
        each = e.getString("post", "one") == "patch"
        test = e.getString("test", "")
        run = e.getString("run", "run")
        Book.at.set(0)
        note(MODE, if (each) 1 else 0, 0, stage.toLong(), seed)
    }

    /** One line of the log: what happened, when, and up to six numbers about it. Makes no garbage. */
    fun note(kind: Int, a: Long = 0, b: Long = 0, c: Long = 0, d: Long = 0, e: Long = 0, f: Long = 0) {
        val log = Book.lines
        val i = Book.at.getAndIncrement()
        if (i >= log.size / N) return
        val o = i * N
        log[o] = kind.toLong(); log[o + 1] = System.nanoTime()
        log[o + 2] = a; log[o + 3] = b; log[o + 4] = c; log[o + 5] = d; log[o + 6] = e; log[o + 7] = f
    }

    /** Writes the log where the debug connection can read it, once the game has stopped. */
    fun dump(dir: File?) {
        val log = Book.lines
        val n = minOf(Book.at.get(), log.size / N)
        val text = StringBuilder(n * 48)
        for (i in 0 until n) {
            val o = i * N
            text.append(when (log[o].toInt()) {
                TOUCH -> "touch"; SHOT -> "shot"; POST -> "post"; MODE -> "mode"; LOOP -> "loop"; START -> "start"; TEST -> "test"
                else -> "?"
            })
            for (j in 1 until N) text.append(' ').append(log[o + j])
            text.append('\n')
        }
        runCatching {
            dir?.mkdirs()
            File(dir, "probe-$run.txt").writeText(text.toString())
            Log.i(TAG, "$run: $n lines written")
        }.onFailure { Log.i(TAG, "$run: not written: $it") }
    }
}
