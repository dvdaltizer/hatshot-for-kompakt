package app.kompakt.popgun

import android.os.SystemClock
import android.util.Log

/**
 * Measures input lag on the phone: from the moment a finger lands (the touch's own timestamp) to the moment the
 * change leaves the app. Quiet unless switched on with `adb shell setprop log.tag.PopgunLag DEBUG`; then
 * `adb logcat -s PopgunLag` shows one line per press.
 */
object Lag {
    private const val TAG = "PopgunLag"
    @Volatile private var touched = 0L
    private val on: Boolean by lazy { runCatching { Log.isLoggable(TAG, Log.DEBUG) }.getOrDefault(false) }

    fun touch(uptimeMillis: Long) { if (on) touched = uptimeMillis }

    fun posted() {
        val t = touched
        if (t == 0L) return
        touched = 0L
        Log.d(TAG, "posted ${SystemClock.uptimeMillis() - t} ms")
    }
}
