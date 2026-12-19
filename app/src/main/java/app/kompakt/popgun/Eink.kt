package app.kompakt.popgun

import android.content.Context
import android.os.IBinder
import android.os.Parcel
import android.util.Log

/**
 * One full refresh of the E Ink panel, when a stage starts and when its results come up, to wipe the faint ghosts
 * play leaves behind (Settings › Clean screen each stage, on by default). Everything else is left to MuditaOS, as
 * before: [clean] asks for GC16, the flashing waveform that drives every pixel through black and white, for the next
 * update; [release] gives the panel straight back.
 *
 * The same calls Clearbooks makes: Mudita's `kompakt-sdk` library, falling back to the `meink` service itself. Off a
 * Kompakt (an emulator, the tests) neither exists and nothing happens.
 */
class Eink(private val context: Context) : Panel {
    override fun clean() {
        if (!onPanel()) return
        Log.i(TAG, "GC16")
        val sdk = viaSdk("lockCustomDisplayMode") && runCatching {
            val m = manager!!
            m.javaClass.getMethod("setCustomDisplayMode", Context::class.java, String::class.java, String::class.java,
                String::class.java, Float::class.javaPrimitiveType, Float::class.javaPrimitiveType)
                .invoke(m, context, "GC16", "BPP_4", "GAMMA_0_50", 1f, 1.2f)
            true
        }.getOrElse { Log.i(TAG, "kompakt-sdk setCustomDisplayMode: $it"); false }
        if (!sdk) {
            viaService(TX_LOCK) {}
            viaService(TX_SET_CUSTOM) { writeString("GC16"); writeString("BPP_4"); writeString("GAMMA_0_50"); writeFloat(1f); writeFloat(1.2f) }
        }
    }

    override fun release() {
        if (!onPanel()) return
        Log.i(TAG, "release")
        if (!viaSdk("disableCustomDisplayMode")) viaService(TX_UNLOCK) {}
        // MuditaOS sets an app's mode as it comes to the front; with ours given back, ask for the one it would pick.
        viaSdk("setDisplayModeFromPackage")
    }

    /** The game is on the phone's own screen: a waveform is the whole panel's, so from any other screen nothing's asked. */
    private fun onPanel(): Boolean {
        val display = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 30) context.display
            else @Suppress("DEPRECATION") (context as? android.app.Activity)?.windowManager?.defaultDisplay
        }.getOrNull() ?: return true
        return display.displayId == android.view.Display.DEFAULT_DISPLAY
    }

    private var manager: Any? = null
    private var sdkMissing = false

    private fun viaSdk(name: String): Boolean {
        if (sdkMissing) return false
        return runCatching {
            val m = manager ?: run {
                val factory = Class.forName("com.mudita.sdk.KompaktSdkFactory")
                val sdk = factory.getMethod("create", Context::class.java).invoke(null, context)!!
                sdk.javaClass.getMethod("getMeinkManager").invoke(sdk)!!.also { manager = it }
            }
            m.javaClass.getMethod(name, Context::class.java).invoke(m, context)
            true
        }.getOrElse {
            Log.i(TAG, "kompakt-sdk unavailable for $name: $it")
            if (it is ClassNotFoundException) sdkMissing = true
            false
        }
    }

    private fun viaService(code: Int, args: Parcel.() -> Unit) {
        runCatching {
            val binder = Class.forName("android.os.ServiceManager").getMethod("getService", String::class.java)
                .invoke(null, "meink") as IBinder? ?: return
            val data = Parcel.obtain()
            val reply = Parcel.obtain()
            try {
                data.writeInterfaceToken(DESCRIPTOR)
                data.writeString(context.packageName)
                data.args()
                binder.transact(code, data, reply, 0)
                reply.readException()
            } finally {
                data.recycle(); reply.recycle()
            }
        }.onFailure { Log.i(TAG, "meink service unavailable: $it") }
    }

    private companion object {
        const val TAG = "HatshotEink"
        const val DESCRIPTOR = "android.meink.IMeinkService"
        const val TX_LOCK = 2
        const val TX_UNLOCK = 3
        const val TX_SET_CUSTOM = 4
    }
}

/** The E Ink panel, as far as the game asks anything of it. */
interface Panel {
    /** The next update is a full, flashing refresh. */
    fun clean()
    /** Back to however MuditaOS runs the panel. */
    fun release()
}
