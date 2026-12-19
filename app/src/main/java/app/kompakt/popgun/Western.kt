package app.kompakt.popgun

import android.graphics.Bitmap

/**
 * The first world: Dry Gulch, a town of snails with an outlaw problem. Black Shell Hank's gang has taken Belle, and
 * you, Mosey, go after them: the street, the General Store, the saloon, the bank, the canyon, the train, the
 * jailhouse, then high noon.
 */
object Western : World {
    override val id = "Wild West"
    override val name = "Dry Gulch"

    // Where a snail's shell is in its picture, and how far the pieces go when an outlaw's is shot to bits.
    private val SHELL = Box(0, 25, 16, 12)
    private val BLAST = Box(WesternArt.SHARDS_AT.first, WesternArt.SHARDS_AT.second, 40, 30)

    // Who's who. The sizes are their pictures' sizes.
    private val MUSTACHE = Spec("mustache", Role.FOE, 24, 40, 100, shell = SHELL, blast = BLAST)
    private val BANDANA = Spec("bandana", Role.FOE, 24, 40, 100, shell = SHELL, blast = BLAST)
    private val BEARD = Spec("beard", Role.FOE, 24, 40, 100, shell = SHELL, blast = BLAST)
    private val SCOWL = Spec("scowl", Role.FOE, 24, 40, 100, shell = SHELL, blast = BLAST)
    private val SHERIFF = Spec("sheriff", Role.FRIEND, 24, 40)
    private val GRANNY = Spec("granny", Role.FRIEND, 24, 40)
    private val KID = Spec("kid", Role.FRIEND, 24, 40)
    private val BARKEEP = Spec("barkeep", Role.FRIEND, 24, 40)
    private val BANKER = Spec("banker", Role.FRIEND, 24, 40)
    private val BONNET = Spec("bonnet", Role.FRIEND, 24, 40)
    private val BABY = Spec("baby", Role.FRIEND, 24, 27)
    /** At the keys in profile, his hands going by turns; shot, he's knocked flat beside his stool, seeing stars. */
    private val PIANIST = Spec("pianist", Role.FRIEND, 42, 38, frames = 2, plays = true,
        drawn = Box(0, 0, WesternArt.PIANIST_FALL_X + 38, WesternArt.PIANIST_FALL_Y + 42))
    private val BELLE = Spec("belle", Role.FRIEND, 24, 40, frames = 2, dear = true)
    /** Belle at the jailhouse window, behind bars: always there, waving, and not to be hit. */
    private val BELLE_CELL = Spec("belle in the cell", Role.FRIEND, WesternArt.CELL_W, WesternArt.CELL_H, frames = 2, dear = true)

    private val BALLOON = Spec("balloon", Role.FLOAT, 18, 20, 50)
    private val STAR = Spec("star", Role.STAR, 18, 20, 100)
    private val BOTTLE = Spec("bottle", Role.SIT, 6, 12, 30)
    private val CAN = Spec("can", Role.SIT, 8, 9, 30)
    private val BULLSEYE = Spec("bullseye", Role.SIGN, 24, 32, 50)
    private val WEED = Spec("weed", Role.RUN, 16, 16, 200)
    private val MUG = Spec("mug", Role.RUN, 16, 9, 150)
    private val BUZZARD = Spec("buzzard", Role.RUN, 26, 10, 200)
    private val DYNAMITE = Spec("dynamite", Role.LOB, 8, 18, 150, sound = Fx.Boom)
    private val WHITE_HAT = Spec("white hat", Role.STAR, 24, 10, 100)
    private val WHEEL = Spec("wheel", Role.RUN, 16, 16, 150)
    private val COIN = Spec("coin", Role.RUN, 16, 16, 200, sound = Fx.Coin)
    private val WANTED = Spec("poster", Role.SIT, 12, 15, 30)

    private const val SHUTTERS = 1
    private const val BATWINGS = 2
    private const val CURTAIN = 3
    private const val VAULT = 4
    private const val BLIND = 5
    private const val BARS = 6
    private const val DOOR = 7

    private val allFoes = listOf(MUSTACHE, BANDANA, BEARD, SCOWL)

    private val mainStreet = Stage(
        key = 0,
        story = listOf(
            Card({ Story.MEET }, "You're Mosey, the new deputy. This is Belle, the sweetest snail in the West."),
            Card({ Story.GRABBED }, "Black Shell Hank and his gang slid into town and took her. Only you can save her!"),
        ),
        title = "Dusty Street",
        line = "Outlaws wear black. Folks in white are friends.",
        slots = listOf(
            Slot(10, 14, 24, 20, reach = 19),                          // 0 roof, left
            Slot(126, 14, 24, 20, reach = 19),                         // 1 roof, right
            Slot(16, 56, 26, 36, cover = SHUTTERS),                    // 2 upstairs
            Slot(67, 56, 26, 36, cover = SHUTTERS),                    // 3
            Slot(118, 56, 26, 36, cover = SHUTTERS),                   // 4
            Slot(18, 128, 26, 36, cover = SHUTTERS),                   // 5 downstairs
            Slot(116, 128, 26, 36, cover = SHUTTERS),                  // 6
            Slot(60, 126, 40, 60, from = Side.LEFT, reach = 32, cover = BATWINGS), // 7 the doors
            Slot(6, 172, 30, 36, signs = true),                        // 8 behind the barrels
            Slot(124, 176, 30, 36, signs = true),                      // 9 behind the trough
        ),
        lineups = listOf(listOf(2, 3, 4), listOf(5, 7, 6), listOf(0, 3, 1)),
        foes = allFoes,
        friends = listOf(SHERIFF, GRANNY, KID, BONNET, BABY),
        balloon = BALLOON, star = STAR, sign = BULLSEYE,
        spots = listOf(
            Triple(BOTTLE, 46, 196), Triple(CAN, 58, 199), Triple(BOTTLE, 72, 196), Triple(CAN, 84, 199), Triple(BOTTLE, 100, 196),
        ),
        waves = listOf(
            Wave("FFbFb", gap = 1900, stay = 2900, most = 2),
            Wave("FfFbFs", gap = 1700, stay = 2600, most = 2, bottles = true),
            Wave("L", gap = 1400, stay = 2600),
            Wave("FfFBFfbF*", gap = 1400, stay = 2300),
            Wave("LL", gap = 2800, stay = 2300),
            Wave("FfFsFBfF", gap = 1200, stay = 2100),
        ),
        song = Songs.TRAIL,
    )

    /**
     * The General Store, where the gang stopped for supplies. Shelves each side of the storeroom's curtain, outlaws
     * looking round them, the counter, a pickle barrel to pop out of, cans on the shelves and a wagon wheel rolling loose.
     */
    private val store = Stage(
        key = 5,
        story = listOf(Card({ Story.STORE }, "The gang stopped at the General Store for supplies on the way out of town. Stop them!")),
        title = "General Store",
        line = "Shoot the cans on the shelves, and the rolling wheel.",
        slots = listOf(
            Slot(62, 70, 36, 48, cover = CURTAIN),                     // 0 the storeroom
            Slot(37, 78, 21, 40, from = Side.LEFT, reach = 20),       // 1 round the left shelves
            Slot(102, 78, 21, 40, from = Side.RIGHT, reach = 20),     // 2 round the right shelves
            Slot(6, 120, 26, 26, reach = 24),                          // 3 behind the counter
            Slot(40, 120, 26, 26, reach = 24),                         // 4
            Slot(67, 168, 24, 32, reach = 30),                         // 5 in the pickle barrel
            Slot(6, 172, 30, 32, reach = 30, signs = true),            // 6 behind the sacks
            Slot(122, 176, 30, 32, reach = 30, signs = true),          // 7 behind the eggs
        ),
        lineups = listOf(listOf(1, 0, 2), listOf(3, 5, 4), listOf(6, 5, 7)),
        foes = allFoes,
        friends = listOf(GRANNY, KID, BONNET, BABY, BARKEEP),
        balloon = BALLOON, star = STAR, sign = BULLSEYE,
        spots = listOf(
            Triple(CAN, 6, 83), Triple(CAN, 22, 83), Triple(CAN, 85, 115), Triple(CAN, 128, 83), Triple(CAN, 144, 83),
        ),
        lanes = mapOf('w' to Lane(WHEEL, 222, 9, 120)),
        // The sacks and the eggs spill, once, for a few points; the till rings every time, for the fun of it; the clock
        // and the shelf goods are shot off, and stay off.
        props = WesternProps.store(),
        waves = listOf(
            Wave("FFwFb", gap = 1800, stay = 2800, most = 2),
            Wave("FfFwFs", gap = 1600, stay = 2500, most = 2, bottles = true),
            Wave("L", gap = 1400, stay = 2500),
            Wave("FfFwFBfF*", gap = 1350, stay = 2200),
            Wave("LL", gap = 2700, stay = 2200),
            Wave("FfFsFwFbfF", gap = 1150, stay = 2000),
        ),
        song = Songs.STORE,
    )

    private val saloon = Stage(
        key = 1,
        story = listOf(Card({ Story.BOW }, "Belle's bow, and a shiny trail going into the Rusty Spur. The gang is inside. Go get them!")),
        title = "The Rusty Spur",
        line = "Don't shoot the piano player.",
        slots = listOf(
            Slot(10, 42, 28, 42, cover = SHUTTERS),                    // 0 upstairs rooms
            Slot(66, 42, 28, 42, cover = SHUTTERS),                    // 1
            Slot(122, 42, 28, 42, cover = SHUTTERS),                   // 2
            Slot(8, 132, 28, 34, reach = 32),                          // 3 behind the bar
            Slot(48, 132, 28, 34, reach = 32),                         // 4
            Slot(88, 132, 28, 34, reach = 32),                         // 5
            Slot(5, 172, 30, 34, reach = 30, signs = true),            // 6 behind the table
            Slot(40, 172, 30, 34, reach = 30, signs = true),           // 7 behind the crates
        ),
        lineups = listOf(listOf(0, 1, 2), listOf(3, 4, 5)),
        foes = allFoes,
        friends = listOf(BARKEEP, BONNET, GRANNY, SHERIFF),
        balloon = BALLOON, star = STAR, sign = BULLSEYE,
        spots = listOf(
            Triple(BOTTLE, 14, 101), Triple(BOTTLE, 36, 101), Triple(BOTTLE, 58, 101), Triple(BOTTLE, 96, 101), Triple(BOTTLE, 122, 101),
        ),
        lanes = mapOf('m' to Lane(MUG, 157, 9, 120, bothWays = false)),
        resident = Triple(PIANIST, 117, 174),
        // Things to break for a few points: none of them mends.
        props = WesternProps.saloon(),
        waves = listOf(
            Wave("FFmFb", gap = 1600, stay = 2500),
            Wave("FfFmFfF", gap = 1400, stay = 2300, bottles = true),
            Wave("L", gap = 1400, stay = 2300),
            Wave("FfFsFmBF*", gap = 1200, stay = 2100),
            Wave("LL", gap = 2400, stay = 2100),
            Wave("FfFmFsFfFF", gap = 1050, stay = 1900),
        ),
        song = Songs.RAG,
    )

    /**
     * The Dry Gulch Bank, next door to the saloon. A teller's window each side with its blind, the vault in the middle,
     * columns to hide behind, the clerk's desk, and a gold coin rolling across the floor. They brought dynamite.
     */
    private val bank = Stage(
        key = 6,
        story = listOf(Card({ Story.BANK }, "Out the back of the Rusty Spur and into the bank next door. The gang is after the gold!")),
        title = "Dry Gulch Bank",
        line = "Outlaws in the vault! Don't hit the bank clerk.",
        slots = listOf(
            Slot(10, 56, 28, 40, cover = BLIND, reach = 38),          // 0 the left teller's window
            Slot(58, 50, 44, 44, cover = VAULT, reach = 42),           // 1 the vault
            Slot(122, 56, 28, 40, cover = BLIND, reach = 38),         // 2 the right teller's window
            Slot(52, 156, 22, 40, from = Side.LEFT, reach = 20),      // 3 round the left column
            Slot(86, 156, 22, 40, from = Side.RIGHT, reach = 20),     // 4 round the right column
            Slot(8, 172, 30, 32, reach = 30, signs = true),            // 5 behind the desk
            Slot(124, 176, 30, 32, reach = 30, signs = true),          // 6 behind the strongbox
        ),
        lineups = listOf(listOf(0, 1, 2), listOf(3, 1, 4), listOf(5, 1, 6)),
        foes = allFoes,
        friends = listOf(BANKER, GRANNY, BONNET, SHERIFF),
        balloon = BALLOON, star = STAR, sign = BULLSEYE, dynamite = DYNAMITE,
        lanes = mapOf('g' to Lane(COIN, 224, 10, 115)),
        // The money bags burst, and are back a few seconds later; the sign over the vault breaks, and stays broken.
        props = WesternProps.bank(),
        waves = listOf(
            Wave("FFgFb", gap = 1500, stay = 2400),
            Wave("FfdFgFf", gap = 1350, stay = 2250),
            Wave("L", gap = 1350, stay = 2250),
            Wave("FfdFsFgBF*", gap = 1150, stay = 2050),
            Wave("LL", gap = 2300, stay = 2050),
            Wave("FfFgFsdFfFF", gap = 1000, stay = 1850),
        ),
        song = Songs.BANK,
    )

    private val canyon = Stage(
        key = 2,
        story = listOf(Card({ Story.CANYON }, "The gang's trail goes out of town, to the old mine in Buzzard Canyon. Go after them!")),
        title = "Buzzard Canyon",
        line = "Shoot the dynamite before it lands. Or shoot the TNT!",
        slots = listOf(
            Slot(10, 56, 28, 40, reach = 38),                          // 0 the left working, on the ledge
            Slot(122, 66, 28, 40, reach = 38),                         // 1 the right working
            Slot(62, 112, 18, 44, from = Side.LEFT, reach = 18),       // 2 the tunnel, left side
            Slot(80, 112, 18, 44, from = Side.RIGHT, reach = 18),      // 3 the tunnel, right side
            Slot(6, 124, 28, 34, reach = 30),                          // 4 behind the crates
            Slot(128, 138, 28, 34, reach = 30),                        // 5 behind the rocks
            Slot(64, 181, 32, 34, reach = 32, signs = true),           // 6 in the mine cart, pulled up (MineCart)
        ),
        lineups = listOf(listOf(0, 2, 1), listOf(4, 6, 5), listOf(0, 3, 1)),
        foes = allFoes,
        friends = listOf(SHERIFF, KID, BABY, BONNET),
        balloon = BALLOON, star = STAR, sign = BULLSEYE, dynamite = DYNAMITE,
        tnt = WesternProps.TNT, tntSlot = 4,
        lanes = mapOf(
            't' to Lane(WEED, 222, 9, 115),
            'v' to Lane(BUZZARD, 20, 10, 120),
        ),
        waves = listOf(
            Wave("FFtFv", gap = 1400, stay = 2200),
            Wave("FfdFtF", gap = 1300, stay = 2100),
            Wave("L", gap = 1400, stay = 2100),
            Wave("FfdFvFbtF*", gap = 1100, stay = 1900),
            Wave("LL", gap = 2200, stay = 1900),
            Wave("FfdFtFdFvfFF", gap = 950, stay = 1750),
        ),
        song = Songs.MESA,
    )

    /**
     * The chase. You ride beside the train from its back end to its front: each wave is the next car coming alongside.
     * The cars all share the same openings, so the rules don't change; only the engine has fewer.
     */
    private val train = Stage(
        key = 4,
        story = listOf(Card({ Story.WINDOW }, "Too late! Hank has Belle on the train. Get on your horse and catch it!")),
        title = "The Iron Horse",
        line = "Shoot the outlaws. Don't hit Belle, or it's over!",
        slots = listOf(
            Slot(14, 58, 28, 38, reach = 36),                          // 0 on the roof, back end
            Slot(66, 58, 28, 38, reach = 36),                          // 1 on the roof, middle
            Slot(118, 58, 28, 38, reach = 36),                         // 2 on the roof, front end
            Slot(14, 112, 28, 36, reach = 34),                         // 3 the windows
            Slot(66, 112, 28, 36, reach = 34),                         // 4
            Slot(118, 112, 28, 36, reach = 34),                        // 5
        ),
        lineups = listOf(listOf(3, 4, 5), listOf(0, 1, 2), listOf(0, 4, 2)),
        foes = allFoes,
        friends = listOf(BELLE, GRANNY, BONNET),
        star = WHITE_HAT, sign = BULLSEYE, dynamite = DYNAMITE,
        lanes = mapOf(
            't' to Lane(WEED, 218, 13, 110, bothWays = false, fromRight = true),
            'v' to Lane(BUZZARD, 20, 12, 120, bothWays = false, fromRight = true),
        ),
        waves = listOf(
            Wave("FFtFvF", gap = 1350, stay = 2200),                   // the caboose
            Wave("FfFdFfFt", gap = 1250, stay = 2100),                 // the passenger car
            Wave("LFdFv*F", gap = 1250, stay = 2000),                  // the express car
            Wave("FfdFtLFf", gap = 1100, stay = 1900),                 // the stock car
            Wave("FdFfdFvFLF", gap = 1000, stay = 1800, only = listOf(0, 1, 2, 4)), // the engine
        ),
        song = Songs.IRON,
    )

    /**
     * The jailhouse, with Belle locked in it and the gang all round: on the roof, at the windows, in the doorway and
     * behind the trough and the barrels. Belle waves from her cell: don't hit her.
     */
    private val jail = Stage(
        key = 7,
        story = listOf(Card({ Story.JAIL }, "Hank rode back to town and locked Belle in the old jail. His gang is guarding it!")),
        title = "The Jailhouse",
        line = "Belle's in the window. Don't hit her, or it's over!",
        slots = listOf(
            Slot(14, 17, 24, 20, reach = 19),                          // 0 roof, left
            Slot(122, 17, 24, 20, reach = 19),                         // 1 roof, right
            Slot(66, 58, 28, 34, cover = SHUTTERS, reach = 32),        // 2 the sheriff's window
            Slot(118, 58, 28, 32, cover = BARS, opens = false, reach = 30), // 3 the other cell
            Slot(64, 140, 32, 56, cover = DOOR),                       // 4 the door
            Slot(8, 180, 30, 32, reach = 30, signs = true),            // 5 behind the trough
            Slot(124, 175, 30, 32, reach = 30, signs = true),          // 6 behind the barrels
        ),
        lineups = listOf(listOf(0, 2, 1), listOf(5, 4, 6), listOf(3, 4, 2)),
        foes = allFoes,
        friends = listOf(SHERIFF, GRANNY, KID, BONNET, BABY),
        balloon = BALLOON, star = STAR, sign = BULLSEYE,
        spots = listOf(Triple(WANTED, 14, 112), Triple(WANTED, 34, 110), Triple(WANTED, 112, 110), Triple(WANTED, 132, 112)),
        lanes = mapOf('t' to Lane(WEED, 222, 9, 110)),
        resident = Triple(BELLE_CELL, 14, 58),
        // The trough and the barrels are stove in when they're shot, and stand there leaking; the sign breaks in two.
        props = WesternProps.jail(),
        waves = listOf(
            Wave("FFtFbF", gap = 1300, stay = 2100),
            Wave("FfFtFfFb", gap = 1200, stay = 2000, bottles = true),
            Wave("L", gap = 1250, stay = 1950),
            Wave("FfFsFtBF*F", gap = 1050, stay = 1850),
            Wave("LL", gap = 2100, stay = 1850),
            Wave("FfFtFsFfFFb", gap = 950, stay = 1700),
        ),
        song = Songs.JAIL,
    )

    private val showdown = Stage(
        key = 3,
        story = listOf(Card({ Story.SHOWDOWN }, "It ends here, at high noon: his two best guns, then Hank himself. Wait for DRAW, then tap.")),
        title = "High Noon",
        line = "Wait for DRAW, then tap fast. Read it first: they'll try to fool you!",
        slots = emptyList(), foes = emptyList(), friends = emptyList(), waves = emptyList(),
        song = Songs.NOON, duel = true,
    )

    override val stages = listOf(mainStreet, store, saloon, bank, canyon, train, jail, showdown)

    override val ending = listOf(
        Card({ Story.FREE }, "You did it! Hank's gang is finished, and all of Dry Gulch is cheering."),
        Card({ Story.SUNSET }, "You and Belle moseyed off into the sunset.", head = "THE END"),
    )

    override fun look(spec: Spec, pose: Pose, frame: Int): Sprite = when (spec) {
        BABY -> if (pose == Pose.HIT) WesternArt.babyHit else WesternArt.baby
        // Playing; shot off his stool and seeing stars; back on it, getting his breath.
        PIANIST -> when (pose) {
            Pose.HIT -> WesternArt.pianistDown[frame and 1]
            Pose.BARE -> WesternArt.pianistDazed[frame and 1]
            else -> WesternArt.pianist[frame and 1]
        }
        BALLOON -> WesternArt.balloon
        STAR -> WesternArt.starBalloon
        BOTTLE -> WesternArt.bottle
        CAN -> WesternArt.can
        BULLSEYE -> if (pose == Pose.HIT) WesternArt.bullseyeHit else WesternArt.bullseye
        WEED -> WesternArt.tumbleweed[frame and 3]
        MUG -> WesternArt.mug
        BUZZARD -> WesternArt.buzzard[(frame shr 1) and 1]
        DYNAMITE -> WesternArt.dynamite
        BELLE -> WesternArt.snail(if (frame and 1 == 1) "belle waving" else "belle", pose)
        WHITE_HAT -> WesternArt.whiteHat
        WHEEL -> WesternArt.wheel[frame and 3]
        COIN -> WesternArt.coin[frame and 3]
        WANTED -> WesternArt.wanted
        BELLE_CELL -> WesternArt.belleInCell[if (pose == Pose.HIT) 2 else frame and 1]
        else -> WesternArt.snail(spec.name, pose)
    }

    /** The leader for this duel, twice life size. */
    fun boss(duel: Int, pose: Pose): Sprite = WesternScenes.boss(duel, pose)

    override fun cover(slot: Slot, step: Int): Sprite? = when (slot.cover) {
        SHUTTERS -> WesternScenes.shutters(slot.w, slot.h, step)
        BATWINGS -> WesternScenes.batwings(slot.w, slot.h, step)
        CURTAIN -> WesternScenes.curtain(slot.w, slot.h, step)
        VAULT -> WesternScenes.vault(slot.w, slot.h, step)
        BLIND -> WesternScenes.blind(slot.w, slot.h, step)
        BARS -> WesternScenes.bars(slot.w, slot.h)
        DOOR -> WesternScenes.door(slot.w, slot.h, step)
        else -> null
    }

    override fun badge(stage: Stage): Sprite = when (stage) {
        mainStreet -> WesternArt.LIFE
        store -> WesternArt.candyJar
        saloon -> WesternArt.mug
        bank -> WesternArt.moneyBag
        jail -> WesternArt.key
        canyon -> WesternArt.tumbleweed[0]
        train -> WesternArt.engine
        else -> WesternArt.SUN
    }

    override fun background(stage: Stage): Bitmap = when (stage) {
        mainStreet -> WesternScenes.mainStreet()
        store -> WesternScenes.store()
        saloon -> WesternScenes.saloon()
        bank -> WesternScenes.bank()
        jail -> WesternScenes.jailhouse()
        canyon -> WesternScenes.canyon()
        train -> Pad(G.W, G.H).also { TrainArt.sky(it) }
        else -> WesternScenes.noon()
    }.toPage()

    /** Each stage drawn without what can be shot in it: what shows where a piece was, once it's gone or broken. */
    private val bare = HashMap<Stage, Pad>()
    private fun bare(stage: Stage): Pad = bare.getOrPut(stage) {
        when (stage) {
            store -> WesternScenes.store(bare = true)
            saloon -> WesternScenes.saloon(bare = true)
            bank -> WesternScenes.bank(bare = true)
            jail -> WesternScenes.jailhouse(bare = true)
            canyon -> WesternScenes.canyon(bare = true)
            else -> Pad(G.W, G.H)
        }
    }

    override fun prop(stage: Stage, p: PropState): Sprite? = WesternProps.picture(p, bare(stage))
    override fun tnt(stage: Stage, pushed: Int): Sprite? = WesternProps.tnt(pushed, bare(stage))
    override fun tntArea(stage: Stage): Box? = if (stage.tnt != null) WesternProps.TNT_AREA else null

    override fun rolling(stage: Stage): Rolling? = when {
        stage === train -> TrainRide()
        stage === canyon -> MineCart(stage.slots.indexOfFirst { it.signs })
        else -> null
    }
}
