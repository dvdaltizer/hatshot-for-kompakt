package app.kompakt.popgun

/**
 * The screen grid. The panel is 480 × 800 and every game pixel is a 3 × 3 block on it, so the game is 160 × 266:
 * about a pocket console's width, stood on end, and chunky enough to read as 8-bit on a small sharp screen.
 */
object G {
    const val PX = 3
    const val W = 160
    const val H = 266
    /** The scene runs from under the top bar down to the bullets. */
    const val TOP = 14
    const val BAR = 240
}

/** Which way a target comes in from. */
enum class Side { UP, DOWN, LEFT, RIGHT }

/**
 * What a target does, whatever it looks like, so a new world only brings new pictures: a foe shoots back, a friend
 * must be left alone, a float drifts up, a runner crosses, a sitter waits to be picked off, a sign just scores, and a
 * lob has to be shot before it lands.
 */
enum class Role { FOE, FRIEND, FLOAT, STAR, RUN, SIT, SIGN, LOB }

/** How a target is showing: standing, taking aim, firing, hit, or hit so that what it carried is blown clean off. */
enum class Pose { STAND, AIM, FIRE, HIT, BARE }

/** A box inside a target's picture, measured from the picture's top-left corner. */
class Box(val x: Int, val y: Int, val w: Int, val h: Int)

/** A kind of target: how it behaves and how big it is. Its pictures come from the [World]. */
class Spec(
    val name: String, val role: Role, val w: Int, val h: Int, val points: Int = 0,
    /** Pictures it keeps moving between while it's out. */
    val frames: Int = 1,
    /**
     * Something it carries that a shot can blow to bits, such as a snail's shell: where that is in its picture. A hit
     * there always does it, and now and then any hit does. It's for show: the score is the same either way.
     */
    val shell: Box? = null,
    /** The box the bits fly in, which is the size of the picture of them. */
    val blast: Box? = null,
    /** Always there and playing the music: hitting them stops it a while (the piano player). */
    val plays: Boolean = false,
    /** The one you've come to save (Belle): hitting her ends the stage there and then. */
    val dear: Boolean = false,
    /** The sound it makes when it's shot, when that isn't just the sound of its kind: a coin, a stick of dynamite. */
    val sound: Fx? = null,
    /** All its pictures cover, from its corner, when that's more than [w] by [h] (the piano player, knocked flat). */
    val drawn: Box? = null,
)

/**
 * A piece of the scenery that does something when it's shot: a sack that spills, a till that rings, a money bag that
 * bursts. On E Ink it shows that in one or two still pictures, never in motion: the moment it's hit, then (after
 * [settles]) how it's left. What those look like is the world's business.
 */
class Prop(
    val name: String,
    /** Where it is: a shot in this box lands on it, when nobody's in the way. */
    val box: Box,
    /** What shooting it scores, as a hit. 0 for one that's only for fun: it costs a bullet and nothing else. */
    val points: Int = 0,
    /** How long it stays shot before it's whole again; 0 for one that stays as it's left. */
    val back: Int = 0,
    /** Does its turn every time it's shot (a till), not just the once. */
    val again: Boolean = false,
    /** What's said when it's shot, ahead of any points. */
    val word: String = "",
    /** All it ever draws over, in any of its pictures: what's drawn again when it changes. */
    val area: Box = box,
    /** When, after a shot, its picture changes again (milliseconds): the grain has run out, the drawer's gone back in. */
    val settles: Int = 0,
    /** Money flies out of it when it's shot (a till, a money bag). */
    val money: Boolean = false,
    /** The sound it makes when it's shot: grain spilling, the till's cha-ching, water running out. */
    val sound: Fx = Fx.Clink,
)

/** A window, door or rock edge a target shows through. Nothing is drawn outside this opening. */
class Slot(
    val x: Int, val y: Int, val w: Int, val h: Int,
    val from: Side = Side.UP,
    /** How far out it comes. */
    val reach: Int = h - 2,
    /** Which shutter or door covers it (0 for none); the world draws them. */
    val cover: Int = 0,
    /** Roomy enough for the bullseye. */
    val signs: Boolean = false,
    /** The cover opens before anyone comes out (shutters, doors); false for one that stays put, such as bars. */
    val opens: Boolean = cover != 0,
)

/** A straight line a runner crosses along, in steps. */
class Lane(
    val spec: Spec, val y: Int, val step: Int, val ms: Int, val bothWays: Boolean = true,
    /** When it only goes one way, it comes in from the right. */
    val fromRight: Boolean = false,
)

/**
 * A run of targets. [events] says what comes out, one letter each:
 * F outlaw, f friend, s bullseye, b balloon, B two balloons, * star balloon, d outlaw who throws dynamite,
 * L a line-up (three at once, one of them a friend); any other letter is a lane of the stage.
 */
class Wave(
    val events: String,
    /** Time from one target to the next. */
    val gap: Int,
    /** How long a target stays out; an outlaw's last third is aiming. */
    val stay: Int,
    val most: Int = 3,
    val shuffle: Boolean = true,
    /** Set the bottles up at the start. */
    val bottles: Boolean = false,
    /** Only these slots, for a part of a stage with fewer openings. */
    val only: List<Int>? = null,
)

class Stage(
    /** Saved scores are filed under this, so stages can be put in a new order without mixing them up. */
    val key: Int,
    val title: String,
    val line: String,
    val slots: List<Slot>,
    val foes: List<Spec>,
    val friends: List<Spec>,
    val waves: List<Wave>,
    val song: Song,
    val lineups: List<List<Int>> = emptyList(),
    val spots: List<Triple<Spec, Int, Int>> = emptyList(),
    val floatXs: List<Int> = listOf(20, 60, 100, 130),
    val balloon: Spec? = null,
    val star: Spec? = null,
    val sign: Spec? = null,
    val dynamite: Spec? = null,
    val lanes: Map<Char, Lane> = emptyMap(),
    /**
     * A crate of TNT to shoot (Buzzard Canyon): it goes up and takes an outlaw with it, the one hiding behind it if
     * there is one; a while later another is pushed in. The crate's box in game pixels, and the hiding place behind
     * it, which nobody uses while the crate's gone.
     */
    val tnt: Box? = null,
    val tntSlot: Int = -1,
    /** Scenery that can be shot: sacks, a till, money bags. */
    val props: List<Prop> = emptyList(),
    /** Someone who's always there and must be left alone, with where they sit. */
    val resident: Triple<Spec, Int, Int>? = null,
    /** A showdown is played as duels, not targets. */
    val duel: Boolean = false,
    /** The story pages that come before it. */
    val story: List<Card> = emptyList(),
)

/** One page of the story: a picture, and a few words under it. [head] is for a big word instead of small print. */
class Card(val picture: () -> Flip, val text: String, val head: String? = null)

/** A story picture: its frames, drawn at game size, and the order they play in. One frame is a still page. */
class Flip(val loop: IntArray, frames: List<Pad>) {
    private val dots: List<ByteArray> = frames.map { it.bits() }

    private val made = arrayOfNulls<android.graphics.Bitmap>(dots.size)
    val count get() = dots.size

    /** A frame at panel size, made the first time it's wanted so a page opens at once. */
    fun frame(i: Int): android.graphics.Bitmap = made[i] ?: run {
        val b = dots[i]
        val w = G.W * G.PX
        val px = IntArray(w * PAGE_H * G.PX) { n ->
            val at = ((n / w) / G.PX) * G.W + (n % w) / G.PX
            if ((b[at shr 3].toInt() shr (7 - (at and 7))) and 1 == 1) PAPER else INK
        }
        android.graphics.Bitmap.createBitmap(px, w, PAGE_H * G.PX, android.graphics.Bitmap.Config.RGB_565).also { made[i] = it }
    }

    /** The small squares that differ between two frames, in panel pixels, so only those get redrawn. */
    fun changes(a: Int, b: Int): List<android.graphics.Rect> {
        val out = ArrayList<android.graphics.Rect>()
        val x = dots[a]; val y = dots[b]
        for (ty in 0 until PAGE_H step TILE) for (tx in 0 until G.W step TILE) {
            var differs = false
            for (j in ty until minOf(ty + TILE, PAGE_H)) {
                val from = (j * G.W + tx) / 8; val to = (j * G.W + minOf(tx + TILE, G.W)) / 8
                for (k in from until to) if (x[k] != y[k]) differs = true
            }
            if (differs) out += android.graphics.Rect(tx * G.PX, ty * G.PX, minOf(tx + TILE, G.W) * G.PX, minOf(ty + TILE, PAGE_H) * G.PX)
        }
        return out
    }

    companion object {
        const val PAGE_H = 188
        private const val TILE = 16
    }
}

/**
 * A stage that keeps moving, such as a chase. It paints behind and in front of the targets, and says which parts of
 * the scene changed (in game pixels), so the panel still only redraws what moved.
 */
interface Rolling {
    fun tick(ms: Int, mark: (Int, Int, Int, Int) -> Unit)
    /** A new wave is starting. */
    fun wave(n: Int, mark: (Int, Int, Int, Int) -> Unit)
    fun under(c: android.graphics.Canvas)
    fun over(c: android.graphics.Canvas)
    /** A shot went off at ([x], [y]), so whoever's riding along can be seen firing it. */
    fun shot(x: Int, y: Int, mark: (Int, Int, Int, Int) -> Unit) {}
    /** Whether this draws whoever's in opening [slot] itself, just now (they're riding something that's moving). */
    fun draws(slot: Int) = false
    /** A look at the round after each of its ticks: to see who's out, and to say which openings are shut ([Round.shut]). */
    fun see(round: Round, mark: (Int, Int, Int, Int) -> Unit) {}
}

/** How long targets stay out. Calm suits a child or a tired thumb; Quick, someone showing off. */
enum class Pace(val label: String, val factor: Float) {
    CALM("Calm", 1.4f), NORMAL("Normal", 1f), QUICK("Quick", 0.72f)
}

/** A place to shoot in: its stages and all its pictures. Add a world and it joins the list on the first screen. */
interface World {
    /** Saved scores are filed under this, so it never changes, whatever the world gets called. */
    val id: String
    val name: String
    val stages: List<Stage>
    /** The still picture behind a stage, at panel size. */
    fun background(stage: Stage): android.graphics.Bitmap
    fun look(spec: Spec, pose: Pose, frame: Int): Sprite
    /** A slot's shutter or door at step 0 (shut), 1 (half open) or 2 (open); null when nothing covers it. */
    fun cover(slot: Slot, step: Int): Sprite?
    /** The little picture beside a stage on the list. */
    fun badge(stage: Stage): Sprite
    /** What [p] looks like now, to go at its [Prop.area]; null while it's as the still picture shows it. */
    fun prop(stage: Stage, p: PropState): Sprite? = null
    /**
     * The stage's crate of TNT: null while it's there as the still picture shows it; otherwise the picture to put over
     * [Stage.tnt]'s [tntArea]: gone ([pushed] -1), or [pushed] 0 or 1 of the way back in.
     */
    fun tnt(stage: Stage, pushed: Int): Sprite? = null
    /** All the TNT crate's pictures ever cover. */
    fun tntArea(stage: Stage): Box? = stage.tnt
    /** What keeps moving in this stage, if anything does. */
    fun rolling(stage: Stage): Rolling? = null
    /** The pages after the last stage is won. */
    val ending: List<Card> get() = emptyList()
}
