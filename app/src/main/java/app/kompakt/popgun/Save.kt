package app.kompakt.popgun

import android.content.Context

/** Settings, best scores and stars, kept on the phone and nowhere else. */
class Save(context: Context) {
    private val prefs = context.getSharedPreferences("popgun", Context.MODE_PRIVATE)

    private fun flag(key: String, default: Boolean) = object {
        operator fun getValue(t: Any?, p: Any?) = prefs.getBoolean(key, default)
        operator fun setValue(t: Any?, p: Any?, v: Boolean) = prefs.edit().putBoolean(key, v).apply()
    }

    /** `adb shell setprop debug.popgun.silent 1` keeps a test on the phone quiet, whatever the switches say. */
    private val silent: Boolean = runCatching {
        Class.forName("android.os.SystemProperties").getMethod("get", String::class.java)
            .invoke(null, "debug.popgun.silent") == "1"
    }.getOrDefault(false)

    private var soundOn by flag("effects", true)
    private var musicOn by flag("music", true)
    var effects: Boolean
        get() = soundOn && !silent
        set(v) { soundOn = v }
    var music: Boolean
        get() = musicOn && !silent
        set(v) { musicOn = v }
    var vibrate by flag("vibrate", false)
    /** For younger players: bullseyes in place of people, and nobody shoots back. */
    var targetsOnly by flag("targetsOnly", false)
    /** One full refresh of the panel as each stage starts and as its results come up, to wipe the ghosts of play. */
    var cleanScreen by flag("cleanScreen", true)
    /** The first game opens with the rules. */
    var taught by flag("taught", false)

    var pace: Pace
        get() = Pace.entries.getOrElse(prefs.getInt("pace", 1)) { Pace.NORMAL }
        set(v) = prefs.edit().putInt("pace", v.ordinal).apply()

    fun best(world: String, stage: Int) = prefs.getInt("best_${world}_$stage", 0)
    fun stars(world: String, stage: Int) = prefs.getInt("stars_${world}_$stage", 0)

    /** Keeps a result if it beats what's there; true for a new best score. */
    fun record(world: String, stage: Int, score: Int, stars: Int): Boolean {
        val better = score > best(world, stage)
        prefs.edit().apply {
            if (better) putInt("best_${world}_$stage", score)
            if (stars > stars(world, stage)) putInt("stars_${world}_$stage", stars)
        }.apply()
        return better
    }
}
