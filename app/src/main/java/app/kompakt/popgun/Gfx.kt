package app.kompakt.popgun

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF

const val INK = 0xFF000000.toInt()
const val PAPER = 0xFFFFFFFF.toInt()
const val CLEAR = 0

/** Text pictures: `#` ink, `o` paper, `.` see-through, `+` a fine checker, `:` sparse dots, `T` the cloth colour. */
class ArtRows(val rows: List<String>) {
    val w = rows.maxOf { it.length }
    val h = rows.size
    fun at(x: Int, y: Int): Char = rows.getOrNull(y)?.getOrNull(x) ?: '.'

    /** This picture with [top] laid over it at ([x], [y]); see-through parts of [top] leave this one showing. */
    fun with(top: ArtRows?, x: Int = 0, y: Int = 0): ArtRows {
        if (top == null) return this
        val width = maxOf(w, x + top.w); val height = maxOf(h, y + top.h)
        return ArtRows(List(height) { j ->
            String(CharArray(width) { i -> top.at(i - x, j - y).takeIf { it != '.' } ?: at(i, j) })
        })
    }

    /** Moves everything from row [from] down by [by], leaving see-through rows behind. */
    fun drop(from: Int, by: Int) = ArtRows(List(h) { j ->
        when {
            j < from -> rows[j]
            j < from + by -> ""
            else -> rows[j - by]
        }
    })

    fun swap(a: Char, b: Char) = ArtRows(rows.map { it.replace(a, b) })
    fun mirrored() = ArtRows(rows.map { it.padEnd(w, '.').reversed() })

    /** A quarter turn clockwise. */
    fun turned() = ArtRows(List(w) { y -> String(CharArray(h) { x -> at(y, h - 1 - x) }) })
}

fun art(text: String) = ArtRows(text.trimIndent().lines().filter { it.isNotBlank() })

/**
 * A picture ready to draw: one bitmap at game size for building other pictures, and one blown up to panel size once,
 * so that drawing it during play is a straight copy.
 */
class Sprite(val w: Int, val h: Int, val px: IntArray) {
    val bmp: Bitmap = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    val big: Bitmap by lazy { Bitmap.createScaledBitmap(bmp, w * G.PX, h * G.PX, false) }
    val mirrored: Sprite by lazy {
        Sprite(w, h, IntArray(px.size) { i -> px[(i / w) * w + (w - 1 - i % w)] })
    }

    companion object {
        fun of(rows: ArtRows, cloth: Boolean = true): Sprite {
            val out = IntArray(rows.w * rows.h)
            for (y in 0 until rows.h) for (x in 0 until rows.w) {
                out[y * rows.w + x] = when (rows.at(x, y)) {
                    '#' -> INK
                    'o' -> PAPER
                    'T' -> if (cloth) INK else PAPER
                    '+' -> if ((x + y) % 2 == 0) INK else PAPER
                    ':' -> if (x % 2 == 0 && y % 2 == 0) INK else PAPER
                    else -> CLEAR
                }
            }
            return Sprite(rows.w, rows.h, out)
        }
    }
}

/** No smoothing anywhere: every pixel lands as a crisp block. */
val PIX = Paint().apply { isFilterBitmap = false; isAntiAlias = false; isDither = false }
private val fillPaint = Paint().apply { isAntiAlias = false; style = Paint.Style.FILL }

/** Draws [s] with its top-left at game pixel ([x], [y]). */
fun Canvas.put(s: Sprite, x: Int, y: Int, flip: Boolean = false) =
    drawBitmap((if (flip) s.mirrored else s).big, (x * G.PX).toFloat(), (y * G.PX).toFloat(), PIX)

/** Draws [s] at panel pixel ([x], [y]), each of its pixels [scale] panel pixels across. */
fun Canvas.putAt(s: Sprite, x: Int, y: Int, scale: Int = G.PX, flip: Boolean = false) =
    drawBitmap((if (flip) s.mirrored else s).bmp, null, RectF(x.toFloat(), y.toFloat(), (x + s.w * scale).toFloat(), (y + s.h * scale).toFloat()), PIX)

/** A filled box, in panel pixels. */
fun Canvas.box(x: Int, y: Int, w: Int, h: Int, color: Int = INK) {
    fillPaint.color = color
    drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), fillPaint)
}

/** A [t]-thick outline inside the rectangle, in panel pixels. */
fun Canvas.frame(x: Int, y: Int, w: Int, h: Int, color: Int = INK, t: Int = 3) {
    box(x, y, w, t, color); box(x, y + h - t, w, t, color)
    box(x, y, t, h, color); box(x + w - t, y, t, h, color)
}

/** The 8-bit games' boxes: a white panel inside a double border, with its corners knocked off. */
fun Canvas.panel(x: Int, y: Int, w: Int, h: Int, t: Int = 3) {
    box(x, y, w, h, PAPER)
    frame(x, y, w, h, INK, t)
    frame(x + 2 * t, y + 2 * t, w - 4 * t, h - 4 * t, INK, t)
    box(x, y, t, t, PAPER); box(x + w - t, y, t, t, PAPER); box(x, y + h - t, t, t, PAPER); box(x + w - t, y + h - t, t, t, PAPER)
}

fun Rect.isBlank() = left >= right || top >= bottom

/**
 * A 1-bit drawing pad in game pixels, for the still pictures behind each stage: drawn once when the stage opens, then
 * blown up to panel size.
 */
class Pad(val w: Int, val h: Int) {
    private val ink = BooleanArray(w * h)
    private val touched = BooleanArray(w * h)
    // Drawing only lands inside this box.
    private var left = 0
    private var top = 0
    private var right = w
    private var bottom = h

    fun dot(x: Int, y: Int, on: Boolean = true) {
        if (x in left until right && y in top until bottom) { ink[y * w + x] = on; touched[y * w + x] = true }
    }

    /** Draws with everything outside the box left alone, as through a window. */
    fun within(x: Int, y: Int, bw: Int, bh: Int, draw: Pad.() -> Unit) {
        val was = intArrayOf(left, top, right, bottom)
        left = maxOf(left, x); top = maxOf(top, y); right = minOf(right, x + bw); bottom = minOf(bottom, y + bh)
        draw()
        left = was[0]; top = was[1]; right = was[2]; bottom = was[3]
    }
    fun get(x: Int, y: Int) = x in 0 until w && y in 0 until h && ink[y * w + x]

    fun box(x: Int, y: Int, bw: Int, bh: Int, on: Boolean = true) {
        for (j in y until y + bh) for (i in x until x + bw) dot(i, j, on)
    }

    fun outline(x: Int, y: Int, bw: Int, bh: Int, on: Boolean = true) {
        box(x, y, bw, 1, on); box(x, y + bh - 1, bw, 1, on); box(x, y, 1, bh, on); box(x + bw - 1, y, 1, bh, on)
    }

    /** A white box with a black line round it. */
    fun card(x: Int, y: Int, bw: Int, bh: Int) { box(x, y, bw, bh, false); outline(x, y, bw, bh) }

    fun line(x0: Int, y0: Int, x1: Int, y1: Int, on: Boolean = true) {
        var x = x0; var y = y0
        val dx = kotlin.math.abs(x1 - x0); val dy = -kotlin.math.abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1; val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            dot(x, y, on)
            if (x == x1 && y == y1) break
            val e2 = 2 * err
            if (e2 >= dy) { err += dy; x += sx }
            if (e2 <= dx) { err += dx; y += sy }
        }
    }

    /** Fills a box with dots where [on] says, leaving the rest as it was. */
    fun shade(x: Int, y: Int, bw: Int, bh: Int, on: (Int, Int) -> Boolean) {
        for (j in y until y + bh) for (i in x until x + bw) if (on(i, j)) dot(i, j)
    }

    fun disc(cx: Int, cy: Int, r: Int, on: Boolean = true) {
        for (j in -r..r) for (i in -r..r) if (i * i + j * j <= r * r + r / 2) dot(cx + i, cy + j, on)
    }

    fun ring(cx: Int, cy: Int, r: Int) { disc(cx, cy, r); disc(cx, cy, r - 1, false) }

    fun stamp(a: ArtRows, x: Int, y: Int, cloth: Boolean = true) {
        for (j in 0 until a.h) for (i in 0 until a.w) when (a.at(i, j)) {
            '#' -> dot(x + i, y + j)
            'o' -> dot(x + i, y + j, false)
            'T' -> dot(x + i, y + j, cloth)
            '+' -> dot(x + i, y + j, (x + i + y + j) % 2 == 0)
            ':' -> dot(x + i, y + j, (x + i) % 2 == 0 && (y + j) % 2 == 0)
        }
    }

    /**
     * A text picture blown up, [scale] pad pixels to each of its own, as a sprite's close-up; [flip] turns it to face
     * the other way.
     */
    fun stamp(a: ArtRows, x: Int, y: Int, cloth: Boolean, scale: Int, flip: Boolean = false) {
        for (j in 0 until a.h) for (i in 0 until a.w) {
            val on = when (a.at(if (flip) a.w - 1 - i else i, j)) {
                '#' -> true
                'o' -> false
                'T' -> cloth
                '+' -> (i + j) % 2 == 0
                ':' -> i % 2 == 0 && j % 2 == 0
                else -> continue
            }
            box(x + i * scale, y + j * scale, scale, scale, on)
        }
    }

    fun text(s: String, x: Int, y: Int, dot: Int = 1, on: Boolean = true) {
        s.forEachIndexed { n, ch ->
            val rows = Font.rowsOf(ch) ?: return@forEachIndexed
            rows.forEachIndexed { j, row ->
                row.forEachIndexed { i, c -> if (c == '#') box(x + (n * Font.ADV + i) * dot, y + j * dot, dot, dot, on) }
            }
        }
    }

    /** Sign-painter's capitals; [tight] closes the letters up a little where a word has to fit. */
    fun west(s: String, x: Int, y: Int, dot: Int = 1, tight: Boolean = false) {
        var cx = x
        for (ch in s) {
            if (ch == ' ') { cx += 5 * dot; continue }
            West.rows(ch)?.forEachIndexed { j, row ->
                row.forEachIndexed { i, c -> if (c == '#') box(cx + i * dot, y + j * dot, dot, dot) }
            }
            cx += West.ADV * dot - if (tight) 1 else 0
        }
    }

    /**
     * Big painted letters, centred on the page at height [y]: white with a black line round them, dotted across their
     * lower half and a thin shadow to the lower right. Line work, so a big word doesn't turn into a big black block.
     */
    fun hollow(s: String, y: Int, dot: Int) {
        val gap = 2
        val cell = West.W * dot + gap * dot
        val total = s.length * cell - gap * dot
        val x0 = (w - total) / 2
        val letter = BooleanArray(w * h)
        s.forEachIndexed { n, ch ->
            West.rows(ch)?.forEachIndexed { j, row ->
                row.forEachIndexed { i, c ->
                    if (c == '#') for (b in 0 until dot) for (a in 0 until dot) {
                        val px = x0 + n * cell + i * dot + a; val py = y + j * dot + b
                        if (px in 0 until w && py in 0 until h) letter[py * w + px] = true
                    }
                }
            }
        }
        fun near(px: Int, py: Int, r: Int): Boolean {
            for (b in -r..r) for (a in -r..r) {
                val qx = px + a; val qy = py + b
                if (qx in 0 until w && qy in 0 until h && letter[qy * w + qx]) return true
            }
            return false
        }
        for (py in y - 4 until y + 9 * dot + 5) for (px in 0 until w) {
            if (py !in 0 until h) continue
            val inside = letter[py * w + px]
            val line = near(px, py, 1)
            val shadow = !line && (near(px - 2, py - 2, 1) || near(px - 1, py - 1, 1))
            when {
                inside -> dot(px, py, py >= y + 5 * dot && (px + py) % 2 == 0)
                line || shadow -> dot(px, py)
                near(px, py, 3) -> dot(px, py, false)
            }
        }
    }

    /** One bit a pixel, row by row, set where the pad is white. */
    fun bits(): ByteArray {
        val out = ByteArray((w * h + 7) / 8)
        for (i in 0 until w * h) if (!ink[i]) out[i shr 3] = (out[i shr 3].toInt() or (0x80 shr (i and 7))).toByte()
        return out
    }

    /** A filled shape with these corners (x, y, x, y...), white inside and lined round. */
    fun poly(vararg pts: Int) {
        val n = pts.size / 2
        val top = (0 until n).minOf { pts[2 * it + 1] }
        val foot = (0 until n).maxOf { pts[2 * it + 1] }
        for (y in top..foot) {
            val xs = ArrayList<Float>()
            for (i in 0 until n) {
                val x0 = pts[2 * i]; val y0 = pts[2 * i + 1]
                val x1 = pts[2 * ((i + 1) % n)]; val y1 = pts[2 * ((i + 1) % n) + 1]
                if ((y0 <= y && y1 > y) || (y1 <= y && y0 > y)) xs += x0 + (y - y0).toFloat() / (y1 - y0) * (x1 - x0)
            }
            xs.sort()
            var k = 0
            while (k + 1 < xs.size) {
                for (x in kotlin.math.ceil(xs[k]).toInt()..kotlin.math.floor(xs[k + 1]).toInt()) dot(x, y, false)
                k += 2
            }
        }
        for (i in 0 until n) line(pts[2 * i], pts[2 * i + 1], pts[2 * ((i + 1) % n)], pts[2 * ((i + 1) % n) + 1])
    }

    /** Copies [src] into this pad, from its ([sx], [sy]) on: where a picture of something starts from what's behind it. */
    fun paste(src: Pad, sx: Int, sy: Int) {
        for (j in 0 until h) for (i in 0 until w) dot(i, j, src.get(sx + i, sy + j))
    }

    /** Draws [s] here with its corner at ([x], [y]); its see-through pixels leave what's under them. */
    fun put(s: Sprite, x: Int, y: Int) {
        for (j in 0 until s.h) for (i in 0 until s.w) when (s.px[j * s.w + i]) {
            INK -> dot(x + i, y + j, true)
            PAPER -> dot(x + i, y + j, false)
        }
    }

    /** The picture as a sprite: anything never drawn on is see-through. */
    fun sprite() = Sprite(w, h, IntArray(w * h) { i -> if (!touched[i]) CLEAR else if (ink[i]) INK else PAPER })

    /** The picture at panel size: every game pixel a [G.PX]-wide block, on a full 480 × 800 page. */
    fun toPage(): Bitmap {
        val out = IntArray(480 * 800) { PAPER }
        for (y in 0 until 800) {
            val gy = y / G.PX
            if (gy >= h) break
            for (x in 0 until 480) if (ink[gy * w + x / G.PX]) out[y * 480 + x] = INK
        }
        return Bitmap.createBitmap(out, 480, 800, Bitmap.Config.RGB_565)
    }
}

/**
 * A 5 × 7 pixel font of our own, with a few game glyphs added: ♥ lives, ◷ minutes, × times, ▶ ◀
 * arrows, ✓ ticks. Monospaced, six dots a character, so numbers don't shift as they count.
 */
object Font {
    const val ADV = 6
    const val CAP = 7

    private val glyphs: Map<Char, List<String>> = mapOf(
        'A' to ".###. #...# #...# ##### #...# #...# #...#",
        'B' to "####. #...# #...# ####. #...# #...# ####.",
        'C' to ".###. #...# #.... #.... #.... #...# .###.",
        'D' to "####. #...# #...# #...# #...# #...# ####.",
        'E' to "##### #.... #.... ####. #.... #.... #####",
        'F' to "##### #.... #.... ####. #.... #.... #....",
        'G' to ".###. #...# #.... #.### #...# #...# .####",
        'H' to "#...# #...# #...# ##### #...# #...# #...#",
        'I' to ".###. ..#.. ..#.. ..#.. ..#.. ..#.. .###.",
        'J' to "..### ...#. ...#. ...#. ...#. #..#. .##..",
        'K' to "#...# #..#. #.#.. ##... #.#.. #..#. #...#",
        'L' to "#.... #.... #.... #.... #.... #.... #####",
        'M' to "#...# ##.## #.#.# #.#.# #...# #...# #...#",
        'N' to "#...# #...# ##..# #.#.# #..## #...# #...#",
        'O' to ".###. #...# #...# #...# #...# #...# .###.",
        'P' to "####. #...# #...# ####. #.... #.... #....",
        'Q' to ".###. #...# #...# #...# #.#.# #..#. .##.#",
        'R' to "####. #...# #...# ####. #.#.. #..#. #...#",
        'S' to ".#### #.... #.... .###. ....# ....# ####.",
        'T' to "##### ..#.. ..#.. ..#.. ..#.. ..#.. ..#..",
        'U' to "#...# #...# #...# #...# #...# #...# .###.",
        'V' to "#...# #...# #...# #...# #...# .#.#. ..#..",
        'W' to "#...# #...# #...# #.#.# #.#.# #.#.# .#.#.",
        'X' to "#...# #...# .#.#. ..#.. .#.#. #...# #...#",
        'Y' to "#...# #...# .#.#. ..#.. ..#.. ..#.. ..#..",
        'Z' to "##### ....# ...#. ..#.. .#... #.... #####",
        'a' to "..... ..... .###. ....# .#### #...# .####",
        'b' to "#.... #.... ####. #...# #...# #...# ####.",
        'c' to "..... ..... .###. #.... #.... #...# .###.",
        'd' to "....# ....# .#### #...# #...# #...# .####",
        'e' to "..... ..... .###. #...# ##### #.... .###.",
        'f' to "..##. .#..# .#... ###.. .#... .#... .#...",
        'g' to "..... ..... .#### #...# #...# #...# .#### ....# .###.",
        'h' to "#.... #.... #.##. ##..# #...# #...# #...#",
        'i' to "..#.. ..... .##.. ..#.. ..#.. ..#.. .###.",
        'j' to "...#. ..... ..##. ...#. ...#. ...#. ...#. #..#. .##..",
        'k' to "#.... #.... #..#. #.#.. ##... #.#.. #..#.",
        'l' to ".##.. ..#.. ..#.. ..#.. ..#.. ..#.. .###.",
        'm' to "..... ..... ##.#. #.#.# #.#.# #.#.# #.#.#",
        'n' to "..... ..... #.##. ##..# #...# #...# #...#",
        'o' to "..... ..... .###. #...# #...# #...# .###.",
        'p' to "..... ..... ####. #...# #...# #...# ####. #.... #....",
        'q' to "..... ..... .#### #...# #...# #...# .#### ....# ....#",
        'r' to "..... ..... #.##. ##..# #.... #.... #....",
        's' to "..... ..... .#### #.... .###. ....# ####.",
        't' to ".#... .#... ###.. .#... .#... .#..# ..##.",
        'u' to "..... ..... #...# #...# #...# #..## .##.#",
        'v' to "..... ..... #...# #...# #...# .#.#. ..#..",
        'w' to "..... ..... #...# #...# #.#.# #.#.# .#.#.",
        'x' to "..... ..... #...# .#.#. ..#.. .#.#. #...#",
        'y' to "..... ..... #...# #...# #...# #...# .#### ....# .###.",
        'z' to "..... ..... ##### ...#. ..#.. .#... #####",
        '0' to ".###. #...# #..## #.#.# ##..# #...# .###.",
        '1' to "..#.. .##.. ..#.. ..#.. ..#.. ..#.. .###.",
        '2' to ".###. #...# ....# ...#. ..#.. .#... #####",
        '3' to "##### ...#. ..#.. ...#. ....# #...# .###.",
        '4' to "...#. ..##. .#.#. #..#. ##### ...#. ...#.",
        '5' to "##### #.... ####. ....# ....# #...# .###.",
        '6' to "..##. .#... #.... ####. #...# #...# .###.",
        '7' to "##### ....# ...#. ..#.. .#... .#... .#...",
        '8' to ".###. #...# #...# .###. #...# #...# .###.",
        '9' to ".###. #...# #...# .#### ....# ...#. .##..",
        '!' to "..#.. ..#.. ..#.. ..#.. ..#.. ..... ..#..",
        '?' to ".###. #...# ....# ...#. ..#.. ..... ..#..",
        '.' to "..... ..... ..... ..... ..... ..... ..#..",
        ',' to "..... ..... ..... ..... ..... ..#.. .#...",
        ':' to "..... ..#.. ..... ..... ..... ..#.. .....",
        ';' to "..... ..#.. ..... ..... ..... ..#.. .#...",
        '\'' to "..#.. ..#.. ..... ..... ..... ..... .....",
        '"' to ".#.#. .#.#. ..... ..... ..... ..... .....",
        '-' to "..... ..... ..... .###. ..... ..... .....",
        '+' to "..... ..#.. ..#.. ##### ..#.. ..#.. .....",
        '=' to "..... ..... ##### ..... ##### ..... .....",
        '(' to "...#. ..#.. .#... .#... .#... ..#.. ...#.",
        ')' to ".#... ..#.. ...#. ...#. ...#. ..#.. .#...",
        '/' to "....# ...#. ...#. ..#.. .#... .#... #....",
        '%' to "##..# ##..# ...#. ..#.. .#... #..## #..##",
        '&' to ".##.. #..#. #.#.. .#... #.#.# #..#. .##.#",
        '#' to ".#.#. ##### .#.#. .#.#. .#.#. ##### .#.#.",
        '*' to "..... #.#.# .###. ##### .###. #.#.# .....",
        '<' to "...#. ..#.. .#... #.... .#... ..#.. ...#.",
        '>' to ".#... ..#.. ...#. ....# ...#. ..#.. .#...",
        '_' to "..... ..... ..... ..... ..... ..... #####",
        '@' to ".###. #...# #.### #.#.# #.### #.... .####",
        '×' to "..... ..... #...# .#.#. ..#.. .#.#. #...#",
        '♥' to "..... .#.#. ##### ##### .###. ..#.. .....",
        '◷' to ".###. #.#.# #.#.# #.### #...# #...# .###.",
        '▶' to "#.... ##... ###.. ####. ###.. ##... #....",
        '◀' to "....# ...## ..### .#### ..### ...## ....#",
        '✓' to "..... ....# ...## #.##. ###.. .#... .....",
        '•' to "..... ..... .###. .###. .###. ..... .....",
        '·' to "..... ..... ..... ..#.. ..... ..... .....",
    ).mapValues { (_, rows) -> rows.split(' ') }

    private val cache = HashMap<Long, Bitmap>()

    private fun glyph(c: Char, color: Int): Bitmap? {
        val rows = glyphs[c] ?: return null
        return cache.getOrPut((c.code.toLong() shl 32) or (color.toLong() and 0xffffffffL)) {
            Bitmap.createBitmap(IntArray(5 * 9) { i -> if (rows.getOrNull(i / 5)?.getOrNull(i % 5) == '#') color else CLEAR },
                5, 9, Bitmap.Config.ARGB_8888)
        }
    }

    fun rowsOf(c: Char): List<String>? = glyphs[c]

    fun width(text: String, dot: Int = 1) = if (text.isEmpty()) 0 else (text.length * ADV - 1) * dot

    /** Draws [text] with its top-left at ([x], [y]), [dot] canvas pixels to a font dot. */
    fun draw(c: Canvas, text: String, x: Int, y: Int, dot: Int = 1, color: Int = INK) {
        val dst = RectF()
        text.forEachIndexed { i, ch ->
            val g = glyph(ch, color) ?: return@forEachIndexed
            val gx = x + i * ADV * dot
            dst.set(gx.toFloat(), y.toFloat(), (gx + 5 * dot).toFloat(), (y + 9 * dot).toFloat())
            c.drawBitmap(g, null, dst, PIX)
        }
    }

    fun center(c: Canvas, text: String, cx: Int, y: Int, dot: Int = 1, color: Int = INK) =
        draw(c, text, cx - width(text, dot) / 2, y, dot, color)

    fun right(c: Canvas, text: String, rx: Int, y: Int, dot: Int = 1, color: Int = INK) =
        draw(c, text, rx - width(text, dot), y, dot, color)

    /** Splits [text] into lines of at most [chars] characters, at spaces. */
    fun wrap(text: String, chars: Int): List<String> {
        val out = ArrayList<String>()
        for (para in text.split('\n')) {
            var line = ""
            for (word in para.split(' ')) {
                line = when {
                    line.isEmpty() -> word
                    line.length + 1 + word.length <= chars -> "$line $word"
                    else -> { out += line; word }
                }
            }
            out += line
        }
        return out
    }
}
