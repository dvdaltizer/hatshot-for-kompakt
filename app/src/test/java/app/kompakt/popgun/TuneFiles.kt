package app.kompakt.popgun

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Writes each stage's tune to a WAV file for listening on a computer, as the game plays it (once through).
 * Run with `TUNES=1 gradle :app:testDebugUnitTest --tests '*TuneFiles'`; the files land in app/build/tunes.
 */
class TuneFiles {
    @Test fun writeTheTunes() {
        assumeTrue(System.getenv("TUNES") != null)
        val dir = File("build/tunes").apply { mkdirs() }
        val rate = 32000
        for ((file, song) in listOf("general-store" to Songs.STORE, "bank" to Songs.BANK, "jailhouse" to Songs.JAIL)) {
            val t = Tracker(rate)
            t.play(song)
            val seconds = song.total / 48.0 * 60.0 / song.bpm
            val n = (seconds * rate).toInt()
            val pcm = ShortArray(n)
            var at = 0
            val buf = ShortArray(1024)
            while (at < n) { t.render(buf, buf.size); val k = minOf(buf.size, n - at); System.arraycopy(buf, 0, pcm, at, k); at += k }
            File(dir, "$file.wav").writeBytes(Sfx.wav(pcm, rate))
            println("$file: ${song.name}, ${"%.1f".format(seconds)} s")
        }
    }
}
