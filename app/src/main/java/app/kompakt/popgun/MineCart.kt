package app.kompakt.popgun

import android.graphics.Canvas
import kotlin.math.roundToInt

/**
 * Buzzard Canyon's mine cart, seen head on, on the rails that run out of the tunnel toward you. It waits up the line in
 * the dark; when somebody's due out of [slot], the opening that is the cart, it rolls out of the tunnel with them
 * riding in it, bigger at each step as the rails widen. Once they've been dealt with (or have ducked back down) it
 * rolls away up the line again, and comes back with the next one.
 *
 * On E Ink it doesn't glide: it comes in [STEPS] still pictures, a good third of a second apart, and goes the same way.
 */
class MineCart(private val slot: Int) : Rolling {
    private enum class At { HERE, GOING, AWAY, READY, COMING }

    private var at = At.HERE
    private var ms = 0
    /** Somebody has been in it since it pulled up. */
    private var used = false
    private var rider: Target? = null
    private var waited = 0
    /** What the last picture showed, so a change is drawn once and only then. */
    internal var shown = ""
        private set

    override fun tick(ms: Int, mark: (Int, Int, Int, Int) -> Unit) { waited += ms }
    override fun wave(n: Int, mark: (Int, Int, Int, Int) -> Unit) = Unit

    override fun see(round: Round, mark: (Int, Int, Int, Int) -> Unit) {
        ms += waited
        waited = 0
        rider = round.live.firstOrNull { it.slotIndex == slot && it.phase != Phase.GONE }
        val busy = rider != null
        when (at) {
            At.HERE -> {
                if (busy) { used = true; ms = 0 }
                // Off again a moment after its passenger's gone; or, if nobody ever got in, after a good wait.
                else if ((used && ms >= LINGER_MS) || ms >= IDLE_MS) go(At.GOING)
            }
            At.GOING -> if (ms >= ROLL_MS) go(At.AWAY)
            At.AWAY -> if (ms >= AWAY_MS) go(At.READY)
            // Somebody's got in, up in the tunnel: out it comes.
            At.READY -> if (busy) go(At.COMING)
            At.COMING -> {
                // The ride doesn't come out of the time they'll stay: that starts when the cart pulls up.
                rider?.let { if (it.phase == Phase.OUT) { it.ms = 0; it.seen = 0 } }
                if (ms >= ROLL_MS || !busy) { go(At.HERE); used = busy }
            }
        }
        val open = at == At.READY || at == At.COMING || (at == At.HERE && (busy || !used))
        round.shut = if (open) emptySet() else setOf(slot)
        // A rider who's still on the way can't be hit where the cart will pull up, only once it has.
        round.unseen = if (at == At.HERE) emptySet() else setOf(slot)
        val now = "$at ${step()} ${rider?.let { "${it.pose} ${it.rise}" }}"
        if (now != shown && (at != At.HERE || !shown.startsWith("HERE"))) mark(AREA.x, AREA.y, AREA.w, AREA.h)
        shown = now
    }

    private fun go(to: At) { at = to; ms = 0 }

    /** Which of the still pictures on the way it's at: 0 up by the tunnel to [STEPS] - 1 nearly here. */
    private fun step() = (ms * STEPS / ROLL_MS).coerceIn(0, STEPS - 1)

    /** How far down the line it is: 0 up in the tunnel, 1 pulled up in front of you. */
    private val near: Float get() = when (at) {
        At.HERE -> 1f
        At.AWAY, At.READY -> 0f
        At.GOING -> NEAR[STEPS - 1 - step()]
        At.COMING -> NEAR[step()]
    }

    /** While it's rolling, whoever's in it is drawn with it, to its size; pulled up, they're drawn as anyone is. */
    override fun draws(slot: Int) = slot == this.slot && at != At.HERE

    override fun under(c: Canvas) {
        if (at == At.AWAY || at == At.READY) return
        val foot = FAR_FOOT + (FOOT - FAR_FOOT) * near
        // As big as the rails are wide where its wheels are: they close in toward the tunnel.
        val size = gauge(foot) / gauge(FOOT.toFloat())
        val rim = (foot - (CART.h - 1) * size).roundToInt()
        val t = rider
        if (t != null && at == At.COMING && t.rise > 0) {
            // The rider, as they'd stand in the cart pulled up, brought to the cart's size about the middle of its rim.
            val s = Western.look(t.spec, t.pose, t.frame)
            val x = (MIDDLE + (t.x - MIDDLE) * size).roundToInt()
            val y = (rim + (t.y - RIM) * size).roundToInt()
            c.put(scaled(s, size, rim - y), x, y)
        }
        c.put(scaled(CART, size, Int.MAX_VALUE), (MIDDLE - CART.w / 2f * size).roundToInt(), rim)
    }

    override fun over(c: Canvas) = Unit

    companion object {
        /** The rails' middle; the cart's rim and where its wheels rest when it's pulled up; their rest up in the tunnel mouth. */
        const val MIDDLE = 80
        const val RIM = 215
        const val FOOT = 238
        const val FAR_FOOT = 159f
        /** How far along the line each of its pictures on the way in is. */
        private val NEAR = floatArrayOf(0.12f, 0.42f, 0.74f)
        private val STEPS = NEAR.size
        const val ROLL_MS = 1100
        const val AWAY_MS = 2600
        const val LINGER_MS = 450
        const val IDLE_MS = 9000
        /** All its pictures, and its rider's, ever cover. */
        val AREA = Box(44, 146, 72, 94)

        /** Half the distance between the rails at height [y]: they run from the tunnel's foot out to the bottom of the scene. */
        fun gauge(y: Float) = 8f + 26f * (y - 157f) / 82f

        /**
         * The cart, head on: a rim, a body narrowing toward its floor with its boards and rivets, a lamp on the front,
         * and a wheel under each side, on the rails.
         */
        val CART: Sprite = Pad(60, 24).apply {
            card(0, 13, 6, 11); card(54, 13, 6, 11)
            box(2, 15, 2, 7); box(56, 15, 2, 7)
            poly(3, 3, 56, 3, 50, 19, 9, 19)
            card(13, 19, 34, 3)
            line(20, 4, 22, 18); line(39, 4, 37, 18)
            for ((x, y) in listOf(7 to 6, 52 to 6, 12 to 16, 47 to 16, 24 to 6, 35 to 6)) dot(x, y)
            ring(30, 12, 4); disc(30, 12, 2); disc(30, 12, 1, false)
            card(0, 0, 60, 4)
        }.sprite()

        private val sizes = HashMap<Triple<Sprite, Int, Int>, Sprite>()

        /** [s] at [size] times its own size, nearest pixel for pixel, with nothing at or below row [below] of the result. */
        private fun scaled(s: Sprite, size: Float, below: Int): Sprite {
            if (size >= 0.999f && below >= s.h) return s
            return sizes.getOrPut(Triple(s, (size * 100).roundToInt(), below.coerceAtMost(999))) {
                val w = maxOf(1, (s.w * size).roundToInt()); val h = maxOf(1, (s.h * size).roundToInt())
                Sprite(w, h, IntArray(w * h) { k ->
                    val i = k % w; val j = k / w
                    if (j >= below) CLEAR else s.px[(j * s.h / h) * s.w + i * s.w / w]
                })
            }
        }
    }
}
