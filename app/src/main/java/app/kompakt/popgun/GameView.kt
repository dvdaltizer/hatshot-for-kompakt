package app.kompakt.popgun

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.ceil
import kotlin.math.floor

/**
 * The whole game on one display surface, run by a thread of its own at 60 steps a second.
 *
 * Built for the least input lag: a finger landing wakes the loop at once, which steps the
 * game right then (not at the next 60th of a second) and posts the change straight to the surface. Everything a step
 * changes goes up as one buffer, because the panel shows each buffer it's sent as an update of its own, one after
 * another: measured on the phone, a hit posted as three patches showed its hat at once, its score an update later
 * and its bullets an update after that, a third of a second behind (docs/panel.md). When nothing changed, nothing is
 * posted at all.
 */
@SuppressLint("ViewConstructor")
class GameView(context: Context, private val app: App) : SurfaceView(context), SurfaceHolder.Callback {
    private val lock = Object()
    private val taps = ArrayList<Tap>()
    private var backs = 0
    private var poked = false
    private var leaving = false
    @Volatile private var running = false
    @Volatile private var ready = false
    private var thread: Thread? = null
    @Volatile private var scale = 1f
    @Volatile private var ox = 0f
    @Volatile private var oy = 0f
    @Volatile private var full = true

    init {
        holder.addCallback(this)
        holder.setFormat(PixelFormat.OPAQUE)
        isFocusable = true
        contentDescription = "Hatshot"
    }

    fun resume() {
        if (running) return
        running = true
        leaving = false
        thread = Thread(::loop, "game").apply { priority = Thread.MAX_PRIORITY; start() }
    }

    /** Leaving the app: the scene hears about it (the game pauses) on the game thread, then the thread stops. */
    fun pause() {
        synchronized(lock) { leaving = true; poked = true; lock.notifyAll() }
        thread?.join(500)
        thread = null
        running = false
    }

    // ---- Input. ----

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val action = e.actionMasked
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            Lag.touch(e.eventTime)
            if (BuildConfig.PROBE) Probe.note(Probe.TOUCH, e.eventTime, e.getX(e.actionIndex).toLong(), e.getY(e.actionIndex).toLong())
            synchronized(lock) {
                taps += Tap((e.getX(e.actionIndex) - ox) / scale, (e.getY(e.actionIndex) - oy) / scale)
                poked = true
                lock.notifyAll()
            }
        }
        return true
    }

    /** The phone's back key pauses or goes back. */
    fun key(e: KeyEvent): Boolean {
        if (e.keyCode != KeyEvent.KEYCODE_BACK) return false
        if (e.action == KeyEvent.ACTION_UP) synchronized(lock) { backs++; poked = true; lock.notifyAll() }
        return true
    }

    // ---- The loop. ----

    private fun loop() {
        var next = System.nanoTime()
        val stepped = ArrayList<Tap>()
        while (true) {
            var back: Int
            var leave: Boolean
            synchronized(lock) {
                while (true) {
                    if (leaving || poked) break
                    val wait = next - System.nanoTime()
                    if (wait <= 0) break
                    lock.wait(wait / 1_000_000, (wait % 1_000_000).toInt())
                }
                back = backs; backs = 0
                stepped.clear(); stepped.addAll(taps); taps.clear()
                poked = false
                leave = leaving
            }
            // A refresh under way may make its change now: the stage shown clean, or the results.
            val was = app.scene
            if (!leave) app.stepClean()
            if (app.scene !== was) { full = true; app.scene.dirty = true }
            val scene = app.scene
            if (leave) { scene.leave(); break }
            val now = System.nanoTime()
            repeat(back) { scene.back() }
            scene.step(stepped)
            if (app.scene !== scene) { full = true; app.scene.dirty = true }
            val input = stepped.isNotEmpty() || back > 0
            next = when {
                input -> now + TICK_NS
                app.scene.busy || app.cleaning -> (next + TICK_NS).let { if (it < now - 100_000_000) now + TICK_NS else it }
                else -> now + 100_000_000
            }
            val stepped1 = if (BuildConfig.PROBE) System.nanoTime() else 0L
            var posts = if (render()) 1 else 0
            if (BuildConfig.PROBE) {
                // Only the probe's "patch by patch" setting leaves more to post: up to six a step, as 1.1.0 did.
                while (posts in 1 until MAX_POSTS && render()) posts++
                if (posts > 0 || input) Probe.note(Probe.LOOP, now, stepped1, posts.toLong(), stepped.size.toLong())
            }
        }
    }

    /** Paints what changed, as one buffer. True if anything was posted. */
    private fun render(): Boolean {
        if (!ready) return false
        val scene = app.scene
        if (full) scene.invalidate()
        val r = scene.frame() ?: return false
        val k = scale
        val phys = Rect(floor(r.left * k + ox).toInt(), floor(r.top * k + oy).toInt(), ceil(r.right * k + ox).toInt(), ceil(r.bottom * k + oy).toInt())
        val asked = Rect(phys)
        val began = if (BuildConfig.PROBE) System.nanoTime() else 0L
        val c = holder.lockCanvas(phys) ?: return false
        try {
            var clip = r
            if (phys.width() > asked.width() + 2 || phys.height() > asked.height() + 2) {
                // The surface wants more than we asked for (a fresh buffer): paint everything.
                scene.invalidate()
                clip = scene.frame() ?: Rect(0, 0, 480, 800)
                c.drawColor(PAPER)
            }
            c.save()
            c.translate(ox, oy)
            c.scale(k, k)
            scene.draw(c, clip)
            c.restore()
        } finally {
            holder.unlockCanvasAndPost(c)
        }
        Lag.posted()
        if (BuildConfig.PROBE) Probe.note(Probe.POST, began, phys.left.toLong(), phys.top.toLong(), phys.right.toLong(), phys.bottom.toLong())
        full = false
        return true
    }

    override fun surfaceCreated(holder: SurfaceHolder) = Unit
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        scale = minOf(width / 480f, height / 800f)
        ox = (width - 480 * scale) / 2f
        oy = (height - 800 * scale) / 2f
        full = true
        ready = true
        synchronized(lock) { poked = true; lock.notifyAll() }
    }
    override fun surfaceDestroyed(holder: SurfaceHolder) { ready = false }

    companion object {
        const val TICK_NS = 16_666_667L
        /** The probe build only: how many patches a step may post when it's set to post them one by one. */
        const val MAX_POSTS = 6
    }
}
