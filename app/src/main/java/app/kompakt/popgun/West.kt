package app.kompakt.popgun

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF

/**
 * Sign-painter's capitals: a 7 × 9 slab letter with a thick stem and a thin one, as on a wanted poster. Names, headings
 * and shouts use this; small print and numbers in the top bar stay in [Font].
 */
object West {
    const val W = 7
    const val H = 9
    const val ADV = 8
    private const val SPACE = 5

    private val glyphs: Map<Char, List<String>> = mapOf(
        'A' to "...#... ..###.. ..###.. .##.##. .##.##. .#####. ##...## ##...## ###.###",
        'B' to "#####.. .##.##. .##.##. .##.##. .####.. .##.##. .##.##. .##.##. #####..",
        'C' to "..####. .##..## ##....# ##..... ##..... ##..... ##....# .##..## ..####.",
        'D' to "#####.. .##.##. .##..## .##..## .##..## .##..## .##..## .##.##. #####..",
        'E' to "####### .##...# .##.... .##.#.. .####.. .##.#.. .##.... .##...# #######",
        'F' to "####### .##...# .##.... .##.#.. .####.. .##.#.. .##.... .##.... ####...",
        'G' to "..####. .##..## ##....# ##..... ##..### ##...## ##...## .##..## ..####.",
        'H' to "###.### .##..#. .##..#. .##..#. .#####. .##..#. .##..#. .##..#. ###.###",
        'I' to ".#####. ...##.. ...##.. ...##.. ...##.. ...##.. ...##.. ...##.. .#####.",
        'J' to "...#### ....##. ....##. ....##. ....##. ....##. #...##. ##.##.. .###...",
        'K' to "###.### .##..#. .##.#.. .####.. .###... .####.. .##.#.. .##..#. ###.###",
        'L' to "####... .##.... .##.... .##.... .##.... .##.... .##...# .##..## #######",
        'M' to "##...## ###.### .#####. .#.#.#. .#.#.#. .#...#. .#...#. .#...#. ###.###",
        'N' to "##..### ###..#. .##..#. .###.#. .#.###. .#..##. .#..##. .#...#. ###..#.",
        'O' to "..###.. .##.##. ##...## ##...## ##...## ##...## ##...## .##.##. ..###..",
        'P' to "#####.. .##.##. .##.##. .##.##. .####.. .##.... .##.... .##.... ####...",
        'Q' to "..###.. .##.##. ##...## ##...## ##...## ##...## ##.#.## .##.##. ..###.#",
        'R' to "#####.. .##.##. .##.##. .##.##. .####.. .##.#.. .##.##. .##.##. ###.###",
        'S' to ".####.# ##..### ##....# .##.... ..###.. ....##. #....## ###..## #.####.",
        'T' to "####### #..##.# ...##.. ...##.. ...##.. ...##.. ...##.. ...##.. ..####.",
        'U' to "###.### .##..#. .##..#. .##..#. .##..#. .##..#. .##..#. .##.##. ..###..",
        'V' to "###.### .##..#. .##..#. .##..#. ..##.#. ..##.#. ..###.. ...#... ...#...",
        'W' to "###.### .#...#. .#...#. .#.#.#. .#.#.#. .#####. .##.##. .##.##. .#...#.",
        'X' to "###.### .##..#. ..##.#. ..###.. ...#... ..###.. .#.##.. .#..##. ###.###",
        'Y' to "###.### .##..#. ..##.#. ..###.. ...##.. ...##.. ...##.. ...##.. ..####.",
        'Z' to "####### #...##. ...##.. ...##.. ..##... ..##... .##.... .##...# #######",
        '0' to "..###.. .##.##. ##...## ##...## ##...## ##...## ##...## .##.##. ..###..",
        '1' to "...##.. ..###.. ...##.. ...##.. ...##.. ...##.. ...##.. ...##.. .#####.",
        '2' to ".####.. ##..##. #....## .....## ....##. ...##.. ..##... .##...# #######",
        '3' to ".####.. ##..##. .....## ....##. ..###.. ....##. .....## ##..##. .####..",
        '4' to "....##. ...###. ..#.##. .#..##. #...##. ####### ....##. ....##. ...####",
        '5' to "####### ##..... ##..... #####.. ....##. .....## .....## ##..##. .####..",
        '6' to "..###.. .##.... ##..... #####.. ##..##. ##...## ##...## .##.##. ..###..",
        '7' to "####### #....## ....##. ....##. ...##.. ...##.. ..##... ..##... ..##...",
        '8' to ".####.. ##..##. ##..##. .####.. .####.. ##..##. ##...## ##..##. .####..",
        '9' to "..###.. .##.##. ##...## ##...## .###### ....### .....## ....##. ..###..",
        '!' to "..##... ..##... ..##... ..##... ..##... ..##... ....... ..##... ..##...",
        '?' to ".####.. ##..##. ....##. ...##.. ..##... ..##... ....... ..##... ..##...",
        '.' to "....... ....... ....... ....... ....... ....... ....... ..##... ..##...",
        ',' to "....... ....... ....... ....... ....... ....... ..##... ..##... .##....",
        ':' to "....... ....... ..##... ..##... ....... ....... ..##... ..##... .......",
        '\'' to "..##... ..##... .##.... ....... ....... ....... ....... ....... .......",
        '-' to "....... ....... ....... ....... .#####. ....... ....... ....... .......",
        '+' to "....... ...#... ...#... ...#... .#####. ...#... ...#... ...#... .......",
        '%' to "##...## ##..##. ...##.. ...##.. ..##... ..##... .##.... ##..##. #...##.",
    ).mapValues { (_, rows) -> rows.split(' ') }

    fun rows(c: Char): List<String>? = glyphs[c.uppercaseChar()]

    /** How wide [text] is in units of [dot]. */
    fun cells(text: String): Int {
        var n = 0
        for (ch in text) n += if (ch == ' ') SPACE else ADV
        return if (n == 0) 0 else n - 1
    }

    fun width(text: String, dot: Int = G.PX) = cells(text) * dot

    private val cache = HashMap<Long, Bitmap>()

    private fun glyph(ch: Char, color: Int): Bitmap? {
        val r = rows(ch) ?: return null
        return cache.getOrPut((ch.uppercaseChar().code.toLong() shl 32) or (color.toLong() and 0xffffffffL)) {
            Bitmap.createBitmap(IntArray(W * H) { i -> if (r[i / W][i % W] == '#') color else CLEAR }, W, H, Bitmap.Config.ARGB_8888)
        }
    }

    /** Draws [text] with its top-left at panel pixel ([x], [y]), [dot] panel pixels to a letter's pixel. */
    fun draw(c: Canvas, text: String, x: Int, y: Int, dot: Int = G.PX, color: Int = INK) {
        var cx = x
        val dst = RectF()
        for (ch in text) {
            if (ch == ' ') { cx += SPACE * dot; continue }
            glyph(ch, color)?.let {
                dst.set(cx.toFloat(), y.toFloat(), (cx + W * dot).toFloat(), (y + H * dot).toFloat())
                c.drawBitmap(it, null, dst, PIX)
            }
            cx += ADV * dot
        }
    }

    /** Empty columns on the left of [ch]. */
    private fun lead(ch: Char): Int = rows(ch)?.let { r -> (0 until W).firstOrNull { i -> r.any { it[i] == '#' } } } ?: 0

    /** Empty columns on the right of [ch]: a "!" sits at the left of its cell, so a line ending in one needs this. */
    private fun trail(ch: Char): Int = rows(ch)?.let { r -> (0 until W).firstOrNull { i -> r.any { it[W - 1 - i] == '#' } } } ?: 0

    /** Where [text] starts so that its ink, not its letter cells, sits in the middle of [cx]. */
    fun left(text: String, cx: Int, dot: Int = G.PX): Int {
        if (text.isEmpty()) return cx
        val l = lead(text.first()) * dot
        val r = width(text, dot) - trail(text.last()) * dot
        return cx - (l + r) / 2
    }

    fun center(c: Canvas, text: String, cx: Int, y: Int, dot: Int = G.PX, color: Int = INK) =
        draw(c, text, left(text, cx, dot), y, dot, color)
}
