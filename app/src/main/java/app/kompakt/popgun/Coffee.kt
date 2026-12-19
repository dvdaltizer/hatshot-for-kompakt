package app.kompakt.popgun

import android.graphics.Canvas

/**
 * The page for a tip: a QR code to slowpixels.com/coffee, which forwards to the author's tip jar. Hatshot can be played by
 * children and never goes online, so nothing here opens a web page: a grown-up scans the code with another phone.
 * The address goes through slowpixels.com so the tip jar can move without a new version of the game.
 */
class CoffeeScene(app: App, private val from: Scene) : Scene(app) {
    override fun step(taps: List<Tap>) { if (tappedBack(taps)) app.go(from) }
    override fun back() = app.go(from)

    override fun paint(c: Canvas) {
        c.header("Buy me a coffee")
        var y = 112
        for (part in WORDS) {
            for (l in part) { Font.center(c, l, 240, y, 3); y += 32 }
            y += 14
        }
        // The code, six panel pixels a square, with a white margin of four squares all round.
        val m = MODULE
        val size = QR.w * m
        val x0 = 240 - size / 2
        val y0 = y + 8
        c.box(x0 - 4 * m, y0 - 4 * m, size + 8 * m, size + 8 * m, PAPER)
        for (j in 0 until QR.h) for (i in 0 until QR.w) if (QR.at(i, j) == '#') c.box(x0 + i * m, y0 + j * m, m, m)
        Font.center(c, ADDRESS, 240, y0 + size + 4 * m + 8, 3)
    }

    companion object {
        const val ADDRESS = "slowpixels.com/coffee"

        /** The page's words, a paragraph to a list. At this size a line holds 26 letters at most. */
        val WORDS = listOf(
            listOf("Hatshot is free,", "with no ads."),
            listOf("If it made you smile,", "you can buy me a coffee."),
            listOf("Grown-ups: scan this", "with another phone."),
        )
        /** Each square of the code, in panel pixels: big enough for a phone's camera to read off the E Ink screen. */
        private const val MODULE = 6

        /**
         * https://www.slowpixels.com/coffee as a QR code (version 3, error correction M), made with macOS's own
         * CIQRCodeGenerator and read back with its QR reader to check it. Remake it the same way if the address changes.
         */
        val QR = art("""
        #######o####ooo#####oo#######
        #ooooo#o#o#o#o##oo#ooo#ooooo#
        #o###o#oo##o####oooooo#o###o#
        #o###o#o#oo##ooo##oo#o#o###o#
        #o###o#oo#o#o#ooo#o#oo#o###o#
        #ooooo#oo##ooo#oo#o#oo#ooooo#
        #######o#o#o#o#o#o#o#o#######
        oooooooo#o#####oo##oooooooooo
        #o##o###o#ooo##o###ooo#oo#o##
        o##o#ooo#o##ooo######o###ooo#
        ooo#oo###oo#oo##oo#oooo##o##o
        #o##ooo#oo#oo###oo####o##ooo#
        #oooo##oooooooooo#ooooooo##oo
        o#o###oo##ooo#ooooo#oo##oo###
        #o#oo##o###o#o#ooo##o#o##o###
        ####o#oooo##o#o##oooo#o##oo#o
        o#oo#o####o##oooooo#o#oo##o#o
        o##o##o#o##oo#o#o#oo#oo#o###o
        #o######o##oooo###oo#o##oo#oo
        oooo#oo#o##o#ooo###o###ooo#oo
        o##ooo##oo##o#oo###o#######oo
        oooooooo#o#oo##o#o#o#ooo#####
        #######o####o#ooooo##o#o##o#o
        #ooooo#o#####oo#oo#o#ooo##o##
        #o###o#ooo#o#o##o#oo#####o##o
        #o###o#o####o####ooo##oo##oo#
        #o###o#o####oooo####o#o#oo#o#
        #ooooo#oo##o#ooo#oo##oo#o#o#o
        #######o#ooo##oooo#####oo#o#o
        """)
    }
}

/** Who made Hatshot, its version, and where to write. */
class AboutScene(app: App, private val from: Scene) : Scene(app) {
    override fun step(taps: List<Tap>) { if (tappedBack(taps)) app.go(from) }

    override fun back() = app.go(from)

    override fun paint(c: Canvas) {
        c.header("About")
        c.putAt(WesternArt.snail("mosey", Pose.STAND), 204, 104, 3)
        var y = 238
        for (part in WORDS) {
            for (l in part) { Font.center(c, l, 240, y, 3); y += 32 }
            y += 14
        }
    }

    companion object {
        /** The page's words, a paragraph to a list. At this size a line holds 26 letters at most. */
        val WORDS = listOf(
            listOf("Hatshot", "Version ${BuildConfig.VERSION_NAME}"),
            listOf("Made with love for the", "Mudita Kompakt", "by David Altizer", "Luke 11:9", "Slow Pixels 2026"),
            listOf("david@slowpixels.com"),
        )
    }
}
