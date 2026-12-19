package app.kompakt.popgun

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.concurrent.thread

/**
 * The game's ears. Music is synthesised live on a thread of its own (so it can stop and start at once); effects are made once into small WAV files at the phone's own rate and played
 * through a sound pool on Android's quick path. Music takes audio focus while it plays, so a podcast pauses rather
 * than talking over it.
 */
class Sound(private val context: Context, private val save: Save) {
    private val main = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val musicAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attributes).build()
    private val ids = ConcurrentHashMap<Fx, Int>()
    private val effects = Executors.newSingleThreadExecutor { Thread(it, "effects").apply { isDaemon = true } }
    private val audio = context.getSystemService(AudioManager::class.java)
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(musicAttributes)
        .setOnAudioFocusChangeListener({ change -> focused = change == AudioManager.AUDIOFOCUS_GAIN }, main)
        .build()
    @Volatile private var focused = false
    @Volatile private var released = false
    @Volatile private var paused = false

    private val rate = 32000
    private val tracker = Tracker(rate)
    private val lock = Object()
    @Volatile private var wanted: Song? = null
    @Volatile private var fast = false

    init {
        thread(name = "sfx", isDaemon = true) {
            // Named by version, so a change to the sounds makes fresh files rather than playing stale ones.
            val dir = File(context.cacheDir, "sfx-${BuildConfig.VERSION_CODE}").apply { mkdirs() }
            val native = audio.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 44100
            for (fx in Fx.entries) {
                val f = File(dir, "${fx.name}-$native.wav")
                if (!f.exists()) {
                    val part = File(dir, "${fx.name}.part")
                    part.writeBytes(Sfx.wav(Sfx.render(fx, native), native))
                    part.renameTo(f)
                }
                if (released) return@thread
                ids[fx] = pool.load(f.path, 1)
            }
        }
        thread(name = "music", isDaemon = true) { musicLoop() }
    }

    /** On a thread of its own, so a sound never holds up the frame that shows what made it. */
    fun play(fx: Fx) {
        if (!save.effects) return
        val id = ids[fx] ?: return
        effects.execute { if (!released) pool.play(id, 1f, 1f, 1, 0, 1f) }
    }

    fun buzz() {
        if (!save.vibrate) return
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(25, 120)) }
    }

    /** What to play now (null for silence). The same song again keeps its place; [fast] is the hurry-up tempo. */
    fun music(song: Song?, fast: Boolean = false) {
        synchronized(lock) {
            wanted = song
            this.fast = fast
            lock.notifyAll()
        }
    }

    /** The tune's melody plays (true) or rests while the band keeps going: the piano player's been hit. */
    fun melody(on: Boolean) { tracker.melody = on }

    /** The app is in the background: silence, without forgetting what was playing. */
    fun pause(p: Boolean) { synchronized(lock) { paused = p; lock.notifyAll() } }

    private fun musicLoop() {
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(musicAttributes)
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(maxOf(min, 4096) * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        val buf = ShortArray(1024)
        var playing = false
        try {
            while (!released) {
                val song: Song?
                synchronized(lock) {
                    while (!released && (wanted == null || paused || !save.music)) {
                        if (playing) { track.pause(); track.flush(); playing = false; releaseFocus() }
                        lock.wait(500)
                    }
                    song = wanted
                }
                if (released || song == null) break
                if (!focused) { focused = audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED }
                tracker.play(song, fast)
                tracker.render(buf, buf.size)
                if (!focused) { buf.fill(0) }
                if (!playing) { track.play(); playing = true }
                track.write(buf, 0, buf.size)
                if (tracker.done) synchronized(lock) { if (wanted === song) wanted = null }
            }
        } finally {
            runCatching { track.stop() }
            track.release()
            releaseFocus()
        }
    }

    private fun releaseFocus() {
        if (focused) { audio.abandonAudioFocusRequest(focus); focused = false }
    }

    fun release() {
        released = true
        synchronized(lock) { lock.notifyAll() }
        effects.shutdown()
        pool.release()
    }
}
