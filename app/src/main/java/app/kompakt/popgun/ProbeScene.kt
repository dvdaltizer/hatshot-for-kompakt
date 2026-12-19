package app.kompakt.popgun

import android.graphics.Canvas
import android.graphics.Rect
import android.os.SystemClock

/**
 * A test card for the panel, only ever opened by the probe build (`--es test rule`): three squares that turn black and
 * white by the clock, each change posted as a picture of its own a few hundredths of a second apart. Counting the
 * panel's updates after each burst shows what its driver does with pictures that arrive while it's at work: whether it
 * skips to the newest, plays every one, or keeps some. See docs/panel.md and tools/probe/rule.py.
 */
class ProbeScene(app: App) : Board(app) {
    private val on = BooleanArray(3)
    private var began = 0L
    private var next = 0

    override val busy get() = next < SCRIPT.size

    override fun enter() { began = SystemClock.uptimeMillis() }

    override fun step(taps: List<Tap>) {
        val now = (SystemClock.uptimeMillis() - began).toInt()
        // One change a step at most, so each is a buffer of its own.
        if (next < SCRIPT.size && now >= SCRIPT[next][0]) {
            val (_, square, state) = SCRIPT[next]
            if (state >= 0) on[square] = state == 1
            val r = SQUARES[square]
            mark(r.left, r.top, r.right, r.bottom)
            Probe.note(Probe.TEST, next.toLong(), square.toLong(), state.toLong())
            next++
        }
    }

    override fun back() = app.quit()

    override fun paintOver(c: Canvas, clip: Rect) {
        c.drawColor(PAPER)
        for (i in SQUARES.indices) {
            val r = SQUARES[i]
            c.frame(r.left, r.top, r.width(), r.height(), INK, 3)
            if (on[i]) c.box(r.left + 12, r.top + 12, r.width() - 24, r.height() - 24)
        }
    }

    private companion object {
        val SQUARES = arrayOf(Rect(60, 80, 220, 240), Rect(260, 320, 420, 480), Rect(60, 560, 220, 720))
        const val GAP = 34

        /** A burst: square A turns [first], then each of [then] (square, state; -1 repaints it as it is) GAP ms apart. */
        private fun burst(at: Int, first: Int, vararg then: Pair<Int, Int>): List<IntArray> =
            listOf(intArrayOf(at, 0, first)) + then.mapIndexed { i, (sq, st) -> intArrayOf(at + (i + 1) * GAP, sq, st) }

        /**
         * Time from opening, which square, and what it becomes (1 black, 0 white, -1 the same again). The first burst
         * waits until the probe is watching.
         */
        val SCRIPT: List<IntArray> = listOf(
            burst(6500, 1),                                              // one picture
            burst(8000, 0, 1 to 1),                                      // two: the second a moment after
            burst(9500, 1, 1 to 0),
            burst(11000, 0, 1 to 1, 1 to 0),                             // three: on, then off again
            burst(12500, 1, 1 to 1, 1 to 0, 1 to -1),                    // four: on, off, and the same again
            burst(14000, 0, 1 to 1, 2 to 1, 2 to 0, 1 to 0),             // five: two squares on, then off
            burst(15500, 1, 1 to 1, 1 to 0, 1 to -1, 1 to -1),           // five: on, off, same, same
            burst(17000, 0, 1 to 1, 1 to 0, 1 to 1, 1 to 0, 1 to 1),     // six: on off on off on
            burst(18500, 1, 1 to 0),
            // And slower: three pictures 100 and 90 ms apart, as a target comes out.
            listOf(intArrayOf(20000, 2, 1), intArrayOf(20100, 1, 1), intArrayOf(20190, 2, 0)),
            listOf(intArrayOf(21500, 1, 0)),
        ).flatten()
    }
}
