package app.kompakt.popgun

import android.app.Activity
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController

class MainActivity : Activity() {
    private lateinit var save: Save
    private lateinit var sound: Sound
    private lateinit var view: GameView
    private lateinit var app: App

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.PROBE) Probe.read(intent)
        save = Save(this)
        sound = Sound(this, save)
        app = App(save, sound, Eink(this)) { runOnUiThread { finish() } }
        // A measuring run (tools/probe) opens straight into its stage, dealt the same way every time, or its test card.
        if (BuildConfig.PROBE && Probe.stage >= 0) { save.taught = true; app.go(PlayScene(app, Probe.stage, Probe.seed)) }
        if (BuildConfig.PROBE && Probe.test == "rule") app.go(ProbeScene(app))
        view = GameView(this, app)
        setContentView(view)
        // The side keys set the game's own volume (media), never the ringer.
        volumeControlStream = AudioManager.STREAM_MUSIC
        hideBars()
    }

    @Suppress("DEPRECATION")
    private fun hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean = view.key(event) || super.dispatchKeyEvent(event)

    // The panel is left to MuditaOS, which sets every app's E Ink mode as it comes to the front, but for the one full
    // refresh at each stage (Eink.kt). Up to 1.1.0 the game
    // asked for the FAST mode here; measured, that gained nothing (docs/panel.md).
    override fun onResume() {
        super.onResume()
        hideBars()
        sound.pause(false)
        view.resume()
    }

    // Leaving the app (a call, the home key) pauses the game rather than letting it play on unseen.
    override fun onPause() {
        super.onPause()
        view.pause()
        sound.pause(true)
        // Never leave the panel on the flashing waveform for whatever comes to the front next.
        app.stopClean()
        if (BuildConfig.PROBE) Probe.dump(getExternalFilesDir(null))
    }

    override fun onDestroy() {
        sound.release()
        super.onDestroy()
    }
}
