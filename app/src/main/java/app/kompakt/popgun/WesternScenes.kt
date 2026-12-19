package app.kompakt.popgun

/** The still pictures behind each stage and the first page, drawn once. Thin lines on white, so outlaws stand out. */
object WesternScenes {
    val CLOUD = art("""
        .......#####........
        .....##ooooo##......
        ...##oooooooo#####..
        ..#ooooooooooooooo#.
        .#oooooooooooooooo#.
        ..################..
    """)

    val BARREL = art("""
        ...############...
        ..#oooooooooooo#..
        .################.
        .#oo#oooooo#ooo##.
        #ooo#oooooo#oooo##
        ##################
        #ooo#oooooo#oooo##
        #ooo#oooooo#oooo##
        #ooo#oooooo#oooo##
        ##################
        #ooo#oooooo#oooo##
        .#oo#oooooo#ooo##.
        .################.
        ..#oooooooooooo#..
        ...############...
    """)

    val CACTUS = art("""
        .......###........
        ......#ooo#.......
        ......#o#o#.......
        ......#o#o#.......
        ..###.#o#o#.......
        .#ooo##o#o#.###...
        .#o#o##o#o##ooo#..
        .#o#o##o#o##o#o#..
        .#o#oo#o#o##o#o#..
        .#ooooo#oo#oo#o#..
        ..#####o#oooooo#..
        ......#o#o#####...
        ......#o#o#.......
        ......#o#o#.......
        ......#o#o#.......
        ......#o#o#.......
        ......#o#o#.......
        ......#o#o#.......
        ....#########.....
    """)

    /** Clapboard: long boards one above the other, with now and then a joint. */
    fun Pad.planks(x: Int, y: Int, w: Int, h: Int, step: Int = 7) {
        var row = 0
        var j = y + step - 1
        while (j < y + h) {
            box(x, j, w, 1)
            if (row % 2 == 0) box(x + 17 + (row * 29) % (w - 30).coerceAtLeast(1), j - step + 1, 1, step - 1)
            row++
            j += step
        }
    }

    /** Dust and pebbles on the ground: a dot here and there, never a grey fill. */
    fun Pad.dust(x: Int, y: Int, w: Int, h: Int, seed: Int = 7) {
        val r = kotlin.random.Random(seed)
        repeat(w * h / 70) { dot(x + r.nextInt(w), y + r.nextInt(h)) }
    }

    private fun Pad.window(x: Int, y: Int, w: Int, h: Int) {
        box(x - 2, y - 3, w + 4, h + 6, false)
        outline(x - 2, y - 3, w + 4, h + 6)
        outline(x - 1, y - 1, w + 2, h + 2)
        // The sill.
        box(x - 4, y + h + 2, w + 8, 3, false); outline(x - 4, y + h + 2, w + 8, 3)
        // A faint room behind the glass.
        shade(x, y, w, h) { i, j -> i % 6 == 0 && j % 6 == 0 }
    }

    private fun sky(p: Pad) {
        p.stamp(CLOUD, 100, 16)
    }

    fun mainStreet(): Pad {
        val p = Pad(G.W, G.H)
        // The false front, stepped up in the middle.
        p.card(6, 34, 148, 160)
        p.card(34, 18, 92, 24)
        p.box(35, 34, 90, 1, false)
        p.box(4, 33, 30, 2); p.box(126, 33, 30, 2)
        p.box(32, 17, 96, 2)
        p.planks(7, 42, 146, 60)
        // The sign.
        p.card(38, 22, 84, 20)
        p.outline(40, 24, 80, 16)
        p.text("SODA", 57, 25, 2)
        p.box(35, 42, 90, 1)
        // Upstairs.
        for (x in listOf(16, 67, 118)) p.window(x, 56, 26, 36)
        // A flower box under the middle window.
        p.card(66, 98, 28, 5)
        for (x in listOf(68, 74, 80, 86)) { p.dot(x, 97); p.dot(x + 1, 96); p.dot(x + 2, 97) }
        // The porch roof: boards running down to a scalloped edge.
        p.card(0, 104, 160, 14)
        var x = 4
        while (x < 160) { p.line(x, 105, x - 3, 116); x += 8 }
        for (i in 0 until 160 step 8) { p.box(i, 118, 8, 1); p.box(i + 1, 119, 6, 1); p.box(i + 2, 120, 4, 1, true) }
        p.box(0, 118, 160, 1)
        // Downstairs.
        p.planks(7, 121, 146, 66)
        for (wx in listOf(18, 116)) p.window(wx, 128, 26, 36)
        // The doorway, dark past the doors.
        p.box(56, 122, 48, 65, false)
        p.outline(56, 122, 48, 65)
        p.outline(58, 124, 44, 63)
        p.shade(60, 126, 40, 60) { i, j -> i % 3 == 0 && j % 3 == 0 }
        // Porch posts.
        for (px in listOf(2, 50, 106, 154)) { p.box(px, 120, 4, 67, false); p.outline(px, 120, 4, 67) }
        // The boardwalk and a step down to the street.
        p.card(0, 187, 160, 8)
        var b = 6
        while (b < 160) { p.box(b, 188, 1, 6); b += 11 }
        p.box(0, 195, 160, 1)
        // The street.
        p.dust(0, 196, 160, 44)
        // Barrels, left, stacked two on two.
        p.stamp(BARREL, 2, 208); p.stamp(BARREL, 20, 208)
        p.stamp(BARREL, 2, 224); p.stamp(BARREL, 20, 224)
        // Water trough, right.
        p.card(122, 212, 36, 16)
        p.outline(124, 214, 32, 2)
        p.card(126, 228, 4, 11); p.card(150, 228, 4, 11)
        p.box(126, 219, 28, 1); p.box(126, 223, 28, 1)
        // The fence the bottles sit on.
        p.card(40, 208, 76, 4)
        p.card(40, 222, 76, 4)
        for (fx in listOf(44, 66, 88, 110)) { p.card(fx, 204, 4, 36) }
        p.box(0, 239, 160, 1, false)
        return p
    }

    /**
     * The Rusty Spur, from the floor: upstairs rooms, the bar with its mirror and glasses, and on the floor a table, crates,
     * a keg and a spittoon, and the upright piano with its player's stool. With [bare], none of the things that can be
     * shot: what's left where they were when they're gone.
     */
    fun saloon(bare: Boolean = false): Pad {
        val p = Pad(G.W, G.H)
        // Ceiling beams.
        p.box(0, 14, 160, 1)
        for (x in 12 until 160 step 34) { p.outline(x, 15, 6, 8) }
        p.box(0, 23, 160, 1)
        // Upstairs wall, three rooms, and the rail in front.
        p.planks(0, 24, 160, 60, 8)
        for (x in listOf(10, 66, 122)) {
            p.box(x - 3, 37, 34, 48, false); p.outline(x - 3, 37, 34, 48); p.outline(x - 1, 40, 30, 44)
            p.shade(x, 42, 28, 42) { i, j -> i % 6 == 0 && j % 6 == 0 }
        }
        // The rail.
        p.card(0, 84, 160, 5)
        var r = 3
        while (r < 160) { p.box(r, 89, 2, 2); r += 8 }
        p.box(0, 91, 160, 1)
        // The shelf behind the bar, with a mirror in the middle.
        p.card(0, 92, 160, 66)
        p.card(4, 113, 152, 3)
        if (!bare) {
            p.card(72, 94, 18, 18)
            p.line(75, 108, 86, 97); p.line(79, 108, 86, 101)
            p.box(70, 92, 22, 1)
        }
        p.card(8, 118, 144, 2)
        p.shade(1, 120, 158, 12) { i, j -> i % 4 == 0 && j % 4 == 0 }
        p.box(0, 132, 160, 1)
        p.planks(0, 132, 160, 34, 8)
        // Knocked-off glasses of the shelf-sitters' cousins, for looks.
        if (!bare) for (x in WesternProps.GLASS_XS) p.outline(x, 107, 5, 6)
        // The bar: a thick top, panels below.
        p.card(0, 166, 160, 6)
        p.box(0, 166, 160, 2)
        // The floor.
        p.box(0, 206, 160, 1)
        p.card(0, 172, 160, 34)
        p.box(1, 173, 158, 32, false)
        for (x in 6 until 160 step 26) { p.outline(x, 176, 20, 26); p.outline(x + 2, 178, 16, 22) }
        p.dust(0, 207, 160, 32, 3)
        // A table, left; crates beside it, with a keg in front; the upright piano and its stool, right.
        tableAndChairs(p, 0, 206)
        p.card(40, 206, 30, 33)
        p.line(40, 206, 69, 238); p.line(69, 206, 40, 238)
        p.outline(42, 208, 26, 29)
        if (!bare) {
            p.stamp(BARREL, WesternProps.KEG_BOX.x, WesternProps.KEG_BOX.y)
            p.stamp(SPITTOON, WesternProps.SPITTOON_BOX.x, WesternProps.SPITTOON_BOX.y)
        }
        piano(p)
        // The player's stool, at the keys.
        p.card(135, 212, 20, 4)
        p.card(137, 215, 3, 24); p.card(150, 215, 3, 24)
        p.box(140, 226, 10, 1)
        return p
    }

    val SPITTOON = art("""
        .#######.
        ..#ooo#..
        ..#ooo#..
        .#ooooo#.
        #ooooooo#
        #ooooooo#
        .#ooooo#.
        ..#####..
    """)

    /**
     * The saloon's upright piano, turned three-quarters toward its player, as in a photograph of someone at a piano:
     * you see the end of the case, its front, and the keys running along it, so the player can sit at them in profile
     * with his hands on them. Points are given as [a] along the keyboard away from you (4 right and 1 up a unit),
     * [b] out from the front toward the stool (2 right, 1 down) and [h] up, from the nearest bottom corner.
     */
    private fun piano(p: Pad) {
        val nx = 80; val ny = 232
        val long = 14f; val deep = -5f; val top = 43f; val keys = 25f; val out = 4f
        fun x(a: Float, b: Float) = Math.round(nx + 4 * a + 2 * b)
        fun y(a: Float, b: Float, h: Float) = Math.round(ny - a + b - h)
        fun quad(a0: Float, b0: Float, h0: Float, a1: Float, b1: Float, h1: Float, a2: Float, b2: Float, h2: Float, a3: Float, b3: Float, h3: Float) =
            p.poly(x(a0, b0), y(a0, b0, h0), x(a1, b1), y(a1, b1, h1), x(a2, b2), y(a2, b2, h2), x(a3, b3), y(a3, b3, h3))
        fun stroke(a0: Float, b0: Float, h0: Float, a1: Float, b1: Float, h1: Float) = p.line(x(a0, b0), y(a0, b0, h0), x(a1, b1), y(a1, b1, h1))
        // The end of the case, toward you, and the front, toward the player; the lid and its edge.
        quad(0f, deep, 0f, 0f, 0f, 0f, 0f, 0f, top, 0f, deep, top)
        quad(0f, 0f, 0f, long, 0f, 0f, long, 0f, top, 0f, 0f, top)
        quad(0f, deep, top, 0f, 0f, top, long, 0f, top, long, deep, top)
        stroke(0f, deep, top - 3, 0f, 0f, top - 3); stroke(0f, 0f, top - 3, long, 0f, top - 3)
        // A panel on the end.
        quad(0f, deep + 1, 5f, 0f, -1f, 5f, 0f, -1f, top - 7, 0f, deep + 1, top - 7)
        // Sheet music on the stand, over the keys: three lines of it, and a few notes.
        quad(2f, 0f, 28f, 7.5f, 0f, 28f, 7.5f, 0f, 39f, 2f, 0f, 39f)
        for (h in listOf(31f, 34f, 37f)) stroke(2.75f, 0f, h, 6.75f, 0f, h)
        for ((a, h) in listOf(3.25f to 32f, 4.75f to 35f, 6f to 32f)) {
            val x0 = x(a, 0f); val y0 = y(a, 0f, h)
            p.box(x0, y0, 2, 2); p.box(x0 + 1, y0 - 3, 1, 4)
        }
        // The keyboard: a shelf standing out from the front, and its front edge.
        quad(0f, 0f, keys, long, 0f, keys, long, out, keys, 0f, out, keys)
        quad(0f, out, keys, long, out, keys, long, out, keys - 3, 0f, out, keys - 3)
        // The keys along it, each seen at the keyboard's own slant: a line between every two white ones, running from
        // the back of the shelf to its front, and the black ones lying on them at the back, in twos and threes.
        for (k in 1 until long.toInt()) stroke(k.toFloat(), 0f, keys, k.toFloat(), out, keys)
        for (k in 1 until long.toInt()) if (k % 7 in setOf(1, 2, 4, 5, 6)) {
            val x0 = x(k.toFloat(), 0f); val y0 = y(k.toFloat(), 0f, keys)
            val x1 = x(k.toFloat(), out * 0.55f); val y1 = y(k.toFloat(), out * 0.55f, keys)
            p.line(x0, y0, x1, y1); p.line(x0 - 1, y0, x1 - 1, y1); p.line(x0 + 1, y0 + 1, x1 + 1, y1 + 1)
        }
        // The near end of the keyboard, closed in, a leg under each end, and the pedals.
        quad(0f, 0f, keys, 0f, out, keys, 0f, out, keys - 3, 0f, 0f, keys - 3)
        for (a in listOf(0.4f, long - 0.8f)) {
            val lx = x(a, out); val ly = y(a, out, keys - 3); val foot = y(a, out, 0f)
            p.poly(lx, ly, lx + 3, ly, lx + 3, foot, lx, foot)
        }
        stroke(5.2f, 0f, 1f, 5.2f, 2.2f, 1f); stroke(6.2f, 0f, 1f, 6.2f, 2.2f, 1f)
    }

    private fun tableAndChairs(p: Pad, x: Int, y: Int) {
        p.card(x, y, 40, 4)
        p.box(x + 18, y + 4, 4, 28)
        p.box(x + 12, y + 31, 16, 2)
    }

    /**
     * The gang's hideout: an old mine at the head of a box canyon. Everything here is close by and built to a person's
     * size (timber doorways, a tunnel, rails and a mine cart), so the people look the right size against it.
     */
    fun canyon(bare: Boolean = false): Pad {
        val p = Pad(G.W, G.H)
        p.ring(128, 28, 7)
        p.stamp(CLOUD, 62, 18)
        // The back of the canyon, then a wall coming forward on each side.
        p.crag(30, 52, 100, 110, 12)
        p.crag(-8, 28, 58, 134, 3)
        p.crag(110, 38, 58, 134, 5)
        // A tiny cactus up on each rim, far above you.
        p.stamp(CACTUS, 14, 10)
        // Two old workings up on ledges, each with a timber door frame and a plank walk.
        timber(p, 6, 50, 36, 46)
        ledge(p, 0, 96, 50)
        timber(p, 118, 60, 36, 46)
        ledge(p, 110, 106, 50)
        // The canyon floor.
        p.box(0, 162, 160, 1)
        p.box(20, 150, 120, 12, false)
        p.box(20, 156, 120, 1)
        p.dust(0, 164, 160, 76, 11)
        // The mine tunnel, a person and a bit tall, with the rails coming out of it.
        timber(p, 58, 108, 44, 50)
        p.box(62, 112, 36, 44, false)
        p.shade(62, 112, 36, 44) { i, j -> (i + j) % 3 == 0 }
        for (y in listOf(158, 164, 171, 179, 189, 201, 215, 230)) {
            val half = 10 + (y - 156) * 34 / 84
            p.card(80 - half - 3, y, half * 2 + 6, 2 + (y - 156) / 30)
        }
        p.line(72, 157, 46, 239); p.line(73, 157, 47, 239)
        p.line(88, 157, 114, 239); p.line(87, 157, 113, 239)
        // Crates of blasting powder to hide behind, left; a heap of rocks, right.
        if (!bare) crate(p, 4, 158, 32, 20, "TNT")
        crate(p, 2, 178, 20, 20, "")
        crate(p, 22, 178, 20, 20, "")
        p.boulder(141, 192, 20, 19)
        p.boulder(120, 204, 12, 11)
        // The mine cart isn't here: it rolls up and down the line in play (MineCart).
        // A barrel, the same barrel as in town, for scale.
        p.stamp(BARREL, 8, 208)
        p.box(0, 239, 160, 1, false)
        return p
    }

    /** A doorway held up with timber: two posts, a beam, a dark inside. */
    private fun timber(p: Pad, x: Int, y: Int, w: Int, h: Int) {
        p.box(x, y, w, h, false)
        p.shade(x + 4, y + 5, w - 8, h - 5) { i, j -> i % 3 == 0 && j % 3 == 0 }
        p.card(x, y + 3, 4, h - 3)
        p.card(x + w - 4, y + 3, 4, h - 3)
        p.card(x - 2, y, w + 4, 5)
        p.box(x + 8, y + 2, 1, 1)
        p.box(x + w - 9, y + 2, 1, 1)
    }

    /** A plank walk along the rock, propped from under. */
    private fun ledge(p: Pad, x: Int, y: Int, w: Int) {
        p.card(x, y, w, 4)
        var i = x + 7
        while (i < x + w) { p.box(i, y + 1, 1, 2); i += 9 }
        p.line(x + 12, y + 4, x + 3, y + 14); p.line(x + w - 12, y + 4, x + w - 3, y + 14)
    }

    fun crate(p: Pad, x: Int, y: Int, w: Int, h: Int, label: String) {
        p.card(x, y, w, h)
        p.outline(x + 2, y + 2, w - 4, h - 4)
        if (label.isEmpty()) { p.line(x + 2, y + 2, x + w - 3, y + h - 3); p.line(x + w - 3, y + 2, x + 2, y + h - 3) }
        else p.text(label, x + (w - label.length * 6 + 1) / 2, y + 6)
    }

    /** A cliff: a stepped outline, with bands of rock across it. */
    fun Pad.crag(x: Int, y: Int, w: Int, h: Int, seed: Int) {
        val r = kotlin.random.Random(seed)
        var j = 0
        var l = 0
        var e = 0
        while (j < h) {
            val band = minOf(5 + r.nextInt(7), h - j)
            val nl = r.nextInt(4); val ne = r.nextInt(4)
            box(x + nl, y + j, w - nl - ne, band, false)
            box(x + nl, y + j, 1, band)
            box(x + w - ne - 1, y + j, 1, band)
            if (j == 0) box(x + nl, y, w - nl - ne, 1)
            else { box(x + minOf(l, nl), y + j, kotlin.math.abs(l - nl) + 1, 1); box(x + w - 1 - maxOf(e, ne), y + j, kotlin.math.abs(e - ne) + 1, 1) }
            l = nl; e = ne
            // A band of rock, broken here and there.
            var i = x + 5 + r.nextInt(6)
            while (i < x + w - 8) { box(i, y + j + band / 2, 3 + r.nextInt(7), 1); i += 11 + r.nextInt(12) }
            j += band
        }
    }

    /** A rounded rock, centred at ([cx], [cy]). */
    fun Pad.boulder(cx: Int, cy: Int, rx: Int, ry: Int) {
        for (j in -ry..ry) {
            val half = (rx * kotlin.math.sqrt(1.0 - (j.toDouble() / ry) * (j.toDouble() / ry))).toInt()
            box(cx - half, cy + j, half * 2 + 1, 1, false)
            dot(cx - half, cy + j); dot(cx + half, cy + j)
            if (j == -ry || j == ry) box(cx - half, cy + j, half * 2 + 1, 1)
        }
        for (i in -rx..rx) {
            val half = (ry * kotlin.math.sqrt(1.0 - (i.toDouble() / rx) * (i.toDouble() / rx))).toInt()
            dot(cx + i, cy - half); dot(cx + i, cy + half)
        }
        line(cx - rx / 2, cy - ry / 3, cx - rx / 5, cy - ry / 2)
        line(cx + rx / 6, cy + ry / 4, cx + rx / 2, cy + ry / 8)
    }

    // ---- The General Store. ----

    /** A jar with a lid and a label. */
    fun jar(p: Pad, x: Int, bottom: Int, w: Int, h: Int) {
        p.card(x, bottom - h + 2, w, h - 2)
        p.box(x + 1, bottom - h, w - 2, 2)
        p.box(x + 2, bottom - h / 2, w - 4, 1)
    }

    /** A carton with a cross tied round it. */
    fun carton(p: Pad, x: Int, bottom: Int, w: Int, h: Int) {
        p.card(x, bottom - h, w, h)
        p.box(x + w / 2, bottom - h + 1, 1, h - 2)
        p.box(x + 1, bottom - h / 2, w - 2, 1)
    }

    /** A sack, tied at the neck with its corners sticking up, and a word on it if there's room. */
    fun sack(p: Pad, x: Int, bottom: Int, w: Int, h: Int, label: String = "") {
        val top = bottom - h
        val mid = x + w / 2
        // The body, its corners rounded off.
        p.card(x, top + 6, w, h - 6)
        p.dot(x, top + 6, false); p.dot(x + w - 1, top + 6, false); p.dot(x + 1, top + 7); p.dot(x + w - 2, top + 7)
        p.dot(x, bottom - 1, false); p.dot(x + w - 1, bottom - 1, false); p.dot(x + 1, bottom - 2); p.dot(x + w - 2, bottom - 2)
        // The neck gathered up, the tie, and the two ears of cloth above it.
        p.card(mid - 3, top + 2, 6, 5)
        p.box(mid - 4, top + 4, 8, 1)
        p.line(mid - 3, top + 2, mid - 6, top); p.line(mid + 2, top + 2, mid + 5, top)
        if (label.isNotEmpty() && Font.width(label) <= w - 2) p.text(label, x + (w - Font.width(label)) / 2, top + 13)
    }

    /** Shelves against the back wall, stocked on every board but the third, where the cans to shoot go. */
    private fun shelves(p: Pad, x: Int, y: Int, w: Int, h: Int, right: Boolean, goods: Boolean) {
        p.card(x, y, w, h)
        p.box(x + 1, y + 1, 1, h - 2); p.box(x + w - 2, y + 1, 1, h - 2)
        val boards = listOf(y + 22, y + 44, y + 66, y + h - 4)
        for (b in boards) p.card(x, b, w, 3)
        if (!goods) return
        if (!right) {
            for (i in 0 until 3) jar(p, x + 5 + i * 9, y + 22, 7, 13)
            carton(p, x + 4, y + 44, 12, 11); carton(p, x + 18, y + 44, 12, 14)
            sack(p, x + 3, y + h - 4, 14, 16); sack(p, x + 17, y + h - 4, 14, 16)
        } else {
            carton(p, x + 4, y + 22, 26, 9); carton(p, x + 9, y + 13, 16, 9)
            for (i in 0 until 3) jar(p, x + 5 + i * 9, y + 44, 7, 15)
            jar(p, x + 4, y + h - 4, 12, 16); carton(p, x + 18, y + h - 4, 12, 13)
        }
    }

    /**
     * Dry Gulch's General Store, from inside: shelves either side of the storeroom's curtain, the counter with its till,
     * the stove, and a barrel, sacks and a crate out front to hide behind.
     */
    fun store(bare: Boolean = false): Pad {
        val p = Pad(G.W, G.H)
        // The ceiling and its beams.
        p.box(0, 14, 160, 1)
        p.card(0, 15, 160, 6)
        for (x in 12 until 160 step 34) p.outline(x, 15, 6, 6)
        // The back wall.
        p.planks(0, 21, 160, 97, 8)
        p.box(0, 118, 160, 1)
        // A clock over the storeroom.
        if (!bare) { p.disc(80, 41, 9, false); p.ring(80, 41, 9); p.ring(80, 41, 8); p.box(80, 35, 1, 6); p.box(80, 41, 5, 1) }
        // The storeroom door, dark past the curtain, and its rod.
        p.card(58, 62, 44, 57)
        p.box(61, 65, 38, 54, false)
        p.shade(61, 65, 38, 54) { i, j -> i % 3 == 0 && j % 3 == 0 }
        p.outline(60, 64, 40, 55)
        p.box(58, 69, 44, 1)
        // The shelves, left and right of it.
        shelves(p, 2, 26, 34, 92, right = false, goods = !bare)
        shelves(p, 124, 26, 34, 92, right = true, goods = !bare)
        // The stove, its pipe going up through the ceiling.
        p.card(129, 20, 6, 110)
        p.box(130, 50, 4, 1); p.box(130, 90, 4, 1)
        p.card(116, 128, 30, 4)
        for (j in -20..20) {
            val half = (13 * kotlin.math.sqrt(1.0 - (j / 21.0) * (j / 21.0))).toInt()
            p.box(131 - half, 152 + j, half * 2 + 1, 1, false)
            p.dot(131 - half, 152 + j); p.dot(131 + half, 152 + j)
        }
        p.box(125, 132, 13, 1); p.box(125, 172, 13, 1)
        p.card(125, 148, 12, 10)
        for (x in 127 until 136 step 2) p.box(x, 150, 1, 6)
        p.card(118, 172, 26, 5)
        p.box(120, 177, 3, 8); p.box(139, 177, 3, 8)
        // The counter, and the till on it.
        p.card(0, 146, 108, 5)
        p.card(2, 151, 104, 29)
        for (x in listOf(6, 40, 74)) { p.outline(x, 155, 28, 21); p.outline(x + 2, 157, 24, 17) }
        if (!bare) till(p, "5", rung = false)
        // The floor.
        p.box(0, 180, 160, 1)
        for ((y, step) in listOf(188 to 23, 199 to 29, 213 to 37, 231 to 47)) {
            p.box(0, y, 160, 1)
            var x = (y * 7) % step
            while (x < 160) { p.box(x, y - (if (y == 188) 7 else 10), 1, if (y == 188) 7 else 10); x += step }
        }
        // Out front: two sacks of flour, the pickle barrel, and a crate of eggs.
        if (!bare) { sack(p, 0, 238, 27, 34, "OATS"); sack(p, 27, 238, 27, 34, "RICE") }
        for (j in 0 until 38) {
            val bulge = (3 * kotlin.math.sin(Math.PI * j / 37)).toInt()
            val l = 66 - bulge; val r = 91 + bulge
            p.box(l, 200 + j, r - l + 1, 1, false)
            p.dot(l, 200 + j); p.dot(r, 200 + j)
        }
        p.box(66, 200, 26, 2); p.box(64, 207, 30, 1); p.box(64, 229, 30, 1); p.box(66, 237, 26, 1)
        if (!bare) crate(p, 116, 208, 42, 30, "EGGS")
        p.box(0, 239, 160, 1, false)
        return p
    }

    /**
     * The till on the counter, showing [n]. [rung]: the lever's down, the drawer's shot out and the bell's still ringing.
     */
    fun till(p: Pad, n: String, rung: Boolean) {
        p.card(76, 132, 26, 14)
        p.card(80, 124, 18, 8)
        p.text(n, 89 - Font.width(n) / 2, 125)
        for (y in 135 until 143 step 3) for (x in 79 until 99 step 4) p.box(x, y, 2, 1)
        if (rung) {
            p.line(102, 138, 107, 141); p.disc(107, 142, 1)
            p.card(74, 144, 30, 6); p.box(87, 146, 4, 1)
            p.line(84, 122, 82, 119); p.line(89, 121, 89, 118); p.line(94, 122, 96, 119)
        } else { p.line(102, 136, 106, 130); p.disc(106, 129, 1) }
    }

    // ---- The bank. ----

    /** A column, from its top to its foot. */
    private fun column(p: Pad, x: Int, top: Int, bottom: Int) {
        p.card(x, top, 18, 5)
        p.card(x + 3, top + 5, 12, bottom - top - 10)
        for (f in listOf(6, 9, 12)) p.box(x + f, top + 7, 1, bottom - top - 14)
        p.card(x, bottom - 5, 18, 5)
    }

    /**
     * The Dry Gulch Bank: its name over the vault, a teller's window each side with bars, the counter, two columns in
     * the hall, the clerk's desk and the money bags.
     */
    fun bank(bare: Boolean = false): Pad {
        val p = Pad(G.W, G.H)
        // A heavy cornice with teeth under it.
        p.box(0, 14, 160, 1)
        p.card(0, 15, 160, 6)
        var d = 2
        while (d < 160) { p.box(d, 21, 3, 3); d += 6 }
        p.box(0, 24, 160, 1)
        // The name.
        if (!bare) { p.card(30, 27, 100, 13); p.outline(32, 29, 96, 9); p.text("DRY GULCH BANK", 38, 30) }
        // The vault: a steel frame with rivets, and the round way in, dark, with gold stacked inside.
        p.card(54, 44, 52, 54)
        p.outline(56, 46, 48, 50)
        for ((x, y) in listOf(58 to 48, 100 to 48, 58 to 92, 100 to 92)) p.box(x, y, 2, 2)
        p.disc(80, 72, 21, false)
        p.shade(59, 51, 43, 43) { i, j -> (i - 80) * (i - 80) + (j - 72) * (j - 72) < 19 * 19 && i % 3 == 0 && j % 3 == 0 }
        p.ring(80, 72, 21)
        // A teller's window each side: a frame, and dark behind it.
        for (x in listOf(5, 117)) {
            p.card(x, 44, 38, 54)
            p.outline(x + 2, 46, 34, 50)
            p.box(x + 4, 52, 30, 44, false)
            p.shade(x + 4, 52, 30, 44) { i, j -> i % 4 == 0 && j % 4 == 0 }
            p.outline(x + 3, 51, 32, 46)
        }
        // The counter the tellers stand behind.
        p.card(0, 98, 160, 6)
        p.card(0, 104, 160, 16)
        for (x in 4 until 160 step 26) p.outline(x, 107, 20, 10)
        // The hall's floor, in tiles running away from you.
        p.box(0, 120, 160, 1)
        for (y in listOf(130, 143, 159, 178, 200, 226)) p.box(0, y, 160, 1)
        for (i in -6..6) p.line(80 + i * 12, 121, 80 + i * 28, 239)
        // Two columns.
        column(p, 34, 120, 196)
        column(p, 108, 120, 196)
        // The clerk's desk, with the ink, left; the money bags, right.
        p.card(0, 204, 48, 4)
        p.card(2, 208, 44, 30)
        p.outline(6, 212, 36, 10); p.box(22, 216, 4, 2)
        p.card(39, 197, 6, 7); p.line(42, 197, 46, 189)
        // The strongbox, which is what anyone hides behind, and the money bags in a row in front of it.
        p.card(118, 208, 40, 20); p.outline(120, 210, 36, 16)
        p.box(126, 210, 2, 16); p.box(148, 210, 2, 16)
        p.card(134, 212, 8, 9); p.box(137, 215, 2, 3)
        if (!bare) for (x in WesternProps.BAG_XS) p.stamp(WesternArt.MONEY_BAG, x, WesternProps.BAG_Y)
        p.box(0, 239, 160, 1, false)
        return p
    }

    // ---- The jailhouse. ----

    /**
     * The Dry Gulch jail, from the street: a stone front with a flat roof, Belle's cell window and another, the
     * sheriff's office window, the door, wanted posters, and a water trough and barrels in the street.
     */
    fun jailhouse(bare: Boolean = false): Pad {
        val p = Pad(G.W, G.H)
        p.stamp(WesternArt.SUN_ROWS, 42, 15)
        p.stamp(CLOUD, 100, 20)
        // The parapet, and the sign on the roof.
        if (!bare) { p.card(60, 22, 40, 16); p.outline(62, 24, 36, 12); p.west("JAIL", 65, 26) }
        p.card(2, 37, 156, 5)
        // The stone front.
        p.card(4, 42, 152, 154)
        var y = 50
        var row = 0
        while (y < 196) {
            p.box(5, y, 150, 1)
            var x = 5 + (row % 2) * 9
            while (x < 155) { p.box(x, y - 8, 1, 8); x += 18 }
            y += 8; row++
        }
        // Belle's cell, left: a lintel, a sill, the dark inside, and bars.
        for (wx in listOf(12, 114)) {
            p.card(wx - 2, 52, 38, 6)
            p.box(wx + 2, 58, 30, 32, false)
            p.shade(wx + 2, 58, 30, 32) { i, j -> i % 3 == 1 && j % 3 == 1 }
            p.outline(wx + 1, 57, 32, 34)
            p.card(wx - 2, 90, 38, 5)
        }
        // Belle's window has no bars here: her picture brings them, in front of her.
        // The sheriff's office window, middle.
        p.window(66, 58, 28, 34)
        // The door, under its board.
        p.card(58, 124, 44, 72)
        p.card(58, 127, 44, 11)
        p.text("SHERIFF", 60, 129)
        p.box(64, 140, 32, 56, false)
        p.shade(64, 140, 32, 56) { i, j -> i % 3 == 0 && j % 3 == 0 }
        p.outline(63, 139, 34, 57)
        p.card(54, 194, 52, 4)
        // The street.
        p.dust(0, 198, 160, 42, 13)
        // A water trough, left; barrels, right.
        if (!bare) { WesternProps.trough(p, broken = false); WesternProps.barrels(p, broken = false) }
        p.box(0, 239, 160, 1, false)
        return p
    }

    /** Noon: an empty street running away to a clock with both hands up, buildings each side. */
    fun noon(): Pad {
        val p = Pad(G.W, G.H)
        val horizon = 112
        p.box(0, horizon, 160, 1)
        for ((x, w, top) in listOf(Triple(0, 22, 66), Triple(22, 18, 80), Triple(40, 14, 92))) {
            p.card(x, top, w, horizon - top + 1)
            p.card(159 - x - w + 1, top, w, horizon - top + 1)
            p.outline(x + 4, top + 6, w - 8, 10)
            p.outline(159 - x - w + 5, top + 6, w - 8, 10)
        }
        // The clock tower at the far end, reading twelve.
        p.card(70, 76, 20, 37)
        p.ring(80, 88, 7)
        p.box(80, 82, 1, 6)
        p.line(68, 76, 80, 66); p.line(92, 76, 80, 66); p.box(68, 76, 25, 1)
        // The street's edges, running out toward you.
        p.line(54, horizon, 0, 196); p.line(106, horizon, 159, 196)
        p.dust(0, horizon + 2, 160, 150, 5)
        return p
    }

    val SMALL_STAR = art("""
        .......#.......
        ......###......
        ......#o#......
        .....#ooo#.....
        #####ooooo#####
        .#ooooooooooo#.
        ..##ooooooo##..
        ....#ooooo#....
        ...#ooooooo#...
        ...#oo###oo#...
        ..#o##...##o#..
        ..##.......##..
    """)

    /** Dry Gulch's oldest resident. */
    private val HAPPY_CACTUS = art("""
        .......######.......
        .......######.......
        .....##########.....
        ......#oooooo#......
        ......#o#oo#o#......
        ...##.#oooooo#.##...
        ..#oo##o#oo#o##oo#..
        ..#oo##oo##oo##oo#..
        ..#oo##oooooo##oo#..
        ..#oooooooooooooo#..
        ...####oooooo####...
        ......#oooooo#......
        ......#oooooo#......
        ......#oooooo#......
        ......#oooooo#......
        ......#oooooo#......
        ......#oooooo#......
        .....##########.....
    """)

    /** The first page's planks, for the taps to land on: x, y, width, height in game pixels. */
    val PLAY_PLANK = intArrayOf(6, 88, 148, 32)
    val RULES_PLANK = intArrayOf(12, 126, 104, 24)
    val SETTINGS_PLANK = intArrayOf(44, 156, 104, 24)

    /** The first page: the name on a sign on two ropes, and a signpost to everywhere else. */
    fun title(): Pad {
        val p = Pad(G.W, G.H)
        // Far off: mesas on the skyline, and the ground coming toward you.
        p.crag(0, 186, 42, 15, 4)
        p.crag(118, 190, 42, 11, 6)
        p.box(0, 200, 160, 1)
        p.dust(0, 202, 160, 34, 21)
        p.box(0, 237, 160, 1)
        p.stamp(WesternArt.SUN_ROWS, 128, 130)
        p.stamp(CLOUD, 10, 160)
        p.stamp(HAPPY_CACTUS, 34, 219)
        // The post.
        p.card(75, 70, 10, 167)
        p.box(79, 72, 1, 165, true)
        p.box(79, 90, 1, 150, false)
        var g = 94
        while (g < 232) { p.box(78, g, 1, 5); p.box(81, g + 6, 1, 7); g += 19 }
        // The boards on it.
        plank(p, PLAY_PLANK, true, "PLAY", 3)
        plank(p, RULES_PLANK, false, "HOW TO PLAY", 1)
        plank(p, SETTINGS_PLANK, true, "SETTINGS", 1)
        // The town sign, hung from the top of the screen.
        for (x in listOf(28, 131)) {
            var y = 0
            while (y < 10) { p.box(x + (y / 2) % 2, y, 2, 2); y += 2 }
        }
        p.card(4, 8, 152, 72)
        p.outline(6, 10, 148, 68)
        for (y in listOf(32, 56)) p.box(7, y, 146, 1)
        for ((x, y) in listOf(9 to 13, 149 to 13, 9 to 73, 149 to 73)) p.box(x, y, 2, 2)
        p.hollow("HAT", 14, 3)
        p.hollow("SHOT", 46, 3)
        p.stamp(SMALL_STAR, 15, 21)
        // A hat, just shot off and on its way up.
        p.box(121, 13, 30, 22, false)
        p.stamp(WesternArt.HAT, 124, 14)
        for ((x, y) in listOf(127 to 26, 135 to 27, 143 to 26)) p.box(x, y, 1, 5)
        return p
    }

    private fun plank(p: Pad, r: IntArray, right: Boolean, label: String, dot: Int) {
        val (x, y, w, h) = r.toList()
        val tip = h / 2
        for (j in 0 until h) {
            val inset = kotlin.math.abs(j * 2 - (h - 1)) / 2
            val len = w - inset
            val from = if (right) x else x + inset
            p.box(from, y + j, len, 1, false)
            p.dot(from, y + j); p.dot(from + len - 1, y + j)
            if (right) p.dot(from + len - 2, y + j) else p.dot(from + 1, y + j)
        }
        val bodyX = if (right) x else x + tip
        p.box(bodyX, y, w - tip, 1)
        p.box(bodyX, y + h - 1, w - tip, 1)
        // The nails holding it on.
        p.box(77, y + 2, 2, 2); p.box(81, y + h - 4, 2, 2)
        val tight = dot > 1
        val cells = West.cells(label) * dot - if (tight) label.length - 1 else 0
        val tx = bodyX + (w - tip - cells) / 2 + if (right) 4 else -4
        p.box(tx - 2, y + (h - 9 * dot) / 2 - 1, cells + 4, 9 * dot + 2, false)
        p.west(label, tx, y + (h - 9 * dot) / 2, dot, tight)
    }

    // ---- Shutters and doors. ----

    private val covers = HashMap<Long, Sprite>()

    fun shutters(w: Int, h: Int, step: Int): Sprite = covers.getOrPut(key(1, w, h, step)) {
        val px = IntArray(w * h)
        fun put(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) px[y * w + x] = c }
        /** One leaf: louvres when it faces you, a thin edge as it swings open. */
        fun leaf(x0: Int, lw: Int) {
            for (y in 0 until h) for (x in x0 until x0 + lw) {
                val edge = x == x0 || x == x0 + lw - 1 || y == 0 || y == h - 1
                put(x, y, if (edge || (lw > 5 && y % 4 == 0 && y > 2 && y < h - 3)) INK else PAPER)
            }
        }
        when (step) {
            0 -> { leaf(0, w / 2); leaf(w / 2, w - w / 2) }
            1 -> { leaf(0, 7); leaf(w - 7, 7) }
            else -> { leaf(0, 3); leaf(w - 3, 3) }
        }
        Sprite(w, h, px)
    }

    fun batwings(w: Int, h: Int, step: Int): Sprite = covers.getOrPut(key(2, w, h, step)) {
        val px = IntArray(w * h)
        fun put(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) px[y * w + x] = c }
        val top = 18; val bottom = h - 10
        fun leaf(x0: Int, lw: Int, left: Boolean) {
            for (y in top until bottom) for (x in x0 until x0 + lw) {
                val edge = x == x0 || x == x0 + lw - 1 || y == bottom - 1
                val curve = if (left) (y == top + (x - x0) * 6 / maxOf(lw, 1)) else (y == top + (x0 + lw - 1 - x) * 6 / maxOf(lw, 1))
                val above = if (left) y < top + (x - x0) * 6 / maxOf(lw, 1) else y < top + (x0 + lw - 1 - x) * 6 / maxOf(lw, 1)
                if (above) continue
                val slat = lw > 6 && (y - top) % 4 == 3
                put(x, y, if (edge || curve || slat) INK else PAPER)
            }
        }
        when (step) {
            0 -> { leaf(0, w / 2, false); leaf(w / 2, w - w / 2, true) }
            1 -> { leaf(0, 9, false); leaf(w - 9, 9, true) }
            else -> { leaf(0, 4, false); leaf(w - 4, 4, true) }
        }
        Sprite(w, h, px)
    }

    /** The storeroom's curtain: two halves drawn across on a rod, then pulled back to the sides. */
    fun curtain(w: Int, h: Int, step: Int): Sprite = covers.getOrPut(key(3, w, h, step)) {
        val px = IntArray(w * h)
        fun put(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) px[y * w + x] = c }
        for (x in 0 until w) { put(x, 0, INK); put(x, 1, INK) }
        val half = when (step) { 0 -> w / 2; 1 -> w / 4; else -> 3 }
        for (side in 0..1) for (y in 2 until h) for (i in 0 until half) {
            val x = if (side == 0) i else w - 1 - i
            // Folds: a line every third pixel, swaying a little, and the hem at the bottom.
            val fold = (i + (y / 6) % 2) % 3 == 0
            put(x, y, if (i == half - 1 || fold || y == h - 1) INK else PAPER)
        }
        Sprite(w, h, px)
    }

    /**
     * The vault's round steel door, as big as its slot: shut with its wheel and bolts, then swinging out on its hinge
     * at the right, then edge-on. Outside the round it's see-through, so the frame drawn behind shows.
     */
    fun vault(w: Int, h: Int, step: Int): Sprite = covers.getOrPut(key(4, w, h, step)) {
        val px = IntArray(w * h)
        val cx = w / 2.0; val cy = h / 2.0; val r = minOf(w, h) / 2.0 - 1
        fun put(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) px[y * w + x] = c }
        when (step) {
            0 -> {
                for (y in 0 until h) for (x in 0 until w) {
                    val dx = x + 0.5 - cx; val dy = y + 0.5 - cy
                    val d = kotlin.math.sqrt(dx * dx + dy * dy)
                    when {
                        d > r -> Unit
                        d > r - 2 -> put(x, y, INK)
                        d in (r - 7)..(r - 6) -> put(x, y, INK)
                        else -> put(x, y, PAPER)
                    }
                }
                // Bolts round the edge, and the wheel in the middle.
                for (k in 0 until 8) {
                    val a = k * Math.PI / 4
                    val bx = (cx + (r - 4) * kotlin.math.cos(a)).toInt(); val by = (cy + (r - 4) * kotlin.math.sin(a)).toInt()
                    put(bx, by, INK); put(bx - 1, by, INK); put(bx, by - 1, INK); put(bx - 1, by - 1, INK)
                }
                for (k in 0 until 3) {
                    val a = k * Math.PI / 3
                    for (t in -9..9) put((cx + t * kotlin.math.cos(a)).toInt(), (cy + t * kotlin.math.sin(a)).toInt(), INK)
                }
                for (y in -2..1) for (x in -2..1) put(cx.toInt() + x, cy.toInt() + y, INK)
            }
            1 -> {
                // Half open: the door seen at an angle, a narrow oval at the hinge side.
                val ox = w - 12.0
                for (y in 0 until h) for (x in 0 until w) {
                    val dx = (x + 0.5 - ox) / 10.0; val dy = (y + 0.5 - cy) / r
                    val d = dx * dx + dy * dy
                    if (d <= 1.0) put(x, y, if (d > 0.72 || x == ox.toInt()) INK else PAPER)
                }
            }
            else -> for (y in 1 until h - 1) for (x in w - 4 until w) put(x, y, if (x == w - 4 || x == w - 1 || y == 1 || y == h - 2) INK else PAPER)
        }
        Sprite(w, h, px)
    }

    /** A teller's window: bars that stay put, and a blind behind them that rolls up when somebody's there. */
    fun blind(w: Int, h: Int, step: Int): Sprite = covers.getOrPut(key(5, w, h, step)) {
        val px = IntArray(w * h)
        fun put(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) px[y * w + x] = c }
        val down = when (step) { 0 -> h; 1 -> h / 2; else -> 4 }
        for (y in 0 until down) for (x in 0 until w) put(x, y, if (y == down - 1 || y % 5 == 4) INK else PAPER)
        if (step == 0) { put(w / 2, h - 2, INK); put(w / 2 - 1, h - 3, INK); put(w / 2 + 1, h - 3, INK); put(w / 2, h - 4, INK) }
        for (x in BAR_XS) if (x < w) for (y in 0 until h) put(x, y, INK)
        Sprite(w, h, px)
    }

    /** A cell window's bars, which never open. */
    fun bars(w: Int, h: Int): Sprite = covers.getOrPut(key(6, w, h, 0)) {
        val px = IntArray(w * h)
        for (x in BAR_XS) if (x < w) for (y in 0 until h) px[y * w + x] = INK
        Sprite(w, h, px)
    }

    /** Where bars go across a window, one every six game pixels. */
    private val BAR_XS = intArrayOf(3, 9, 15, 21, 27)

    /** The jailhouse door: planks, two iron bands and a little barred hatch; it swings in on its hinge at the left. */
    fun door(w: Int, h: Int, step: Int): Sprite = covers.getOrPut(key(7, w, h, step)) {
        val px = IntArray(w * h)
        fun put(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) px[y * w + x] = c }
        val dw = when (step) { 0 -> w; 1 -> w / 3; else -> 4 }
        for (y in 0 until h) for (x in 0 until dw) {
            val edge = x == 0 || x == dw - 1 || y == 0 || y == h - 1
            val plank = step == 0 && x % 6 == 5
            val band = step == 0 && (y in 10..11 || y in h - 13..h - 12)
            put(x, y, if (edge || plank || band) INK else PAPER)
        }
        if (step == 0) {
            // The hatch, with bars.
            for (y in 17..27) for (x in w / 2 - 6..w / 2 + 5) {
                val rim = y == 17 || y == 27 || x == w / 2 - 6 || x == w / 2 + 5
                put(x, y, if (rim || (x - (w / 2 - 6)) % 3 == 0) INK else PAPER)
            }
            // The ring to pull it by.
            for ((x, y) in listOf(w - 7 to 30, w - 6 to 29, w - 5 to 30, w - 7 to 31, w - 5 to 31, w - 6 to 32)) put(x, y, INK)
        }
        Sprite(w, h, px)
    }

    private fun key(kind: Int, w: Int, h: Int, step: Int) = kind.toLong() * 1_000_000 + w * 10_000L + h * 10L + step

    // ---- The gang's three leaders, one for each duel: an outlaw doubled, so the pixels loom. ----

    private val bosses = HashMap<Pair<Int, Pose>, Sprite>()
    private val LEADERS = listOf("beard", "scowl", "bandana")
    val LEADER_NAMES = listOf("Whiskers Malone", "The Dusty Kid", "Black Shell Hank")

    fun boss(duel: Int, pose: Pose): Sprite = bosses.getOrPut(duel to pose) { twice(WesternArt.snail(LEADERS[duel.coerceIn(0, 2)], pose)) }

    /** Black Shell Hank after [hits] of the three shots it takes: whole, hatless, then without his bandana either. */
    fun hank(hits: Int, pose: Pose): Sprite {
        val k = hits.coerceIn(0, 2)
        return bosses.getOrPut(10 + k to pose) { twice(WesternArt.snail(HANK[k], pose)) }
    }
    private val HANK = listOf("bandana", "hank hatless", "hank unmasked")

    /** The pieces of a leader's shell, as big as he is. */
    val bigShards: List<Sprite> by lazy { WesternArt.shards.map(::twice) }

    /** A sprite with every pixel doubled. */
    private fun twice(s: Sprite): Sprite {
        val w = s.w * 2; val h = s.h * 2
        val src = IntArray(s.w * s.h)
        s.bmp.getPixels(src, 0, s.w, 0, 0, s.w, s.h)
        return Sprite(w, h, IntArray(w * h) { i -> src[(i / w / 2) * s.w + (i % w) / 2] })
    }
}
