package app.noctorium.platform

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg

/**
 * Which graphics interface Compose draws the next window through.
 *
 * On Windows Compose draws through DirectX 12, and with AMD's driver (Radeon RX 6650 XT, driver 32.0.21045,
 * 2026-12) one of the driver's own threads kept a CPU core busy from the moment the window appeared until
 * something on the page was redrawn by hand -- minutes of a whole core on Home, for nothing. Through OpenGL
 * the same window rests at nothing, so OpenGL is asked for there.
 *
 * Not for Glass: its see-through window is drawn clear through Direct3D only. And never over a choice somebody
 * made themselves with `SKIKO_RENDER_API` or `-Dskiko.renderApi`.
 *
 * shortcut: AMD only, the one card this was measured on; widen it if the same shows up on others.
 */
object SkiaRenderer {
    private const val PROPERTY = "skiko.renderApi"
    private const val OPENGL = "OPENGL"

    /** Whether the property now set is this object's, so it can take it back for a Glass window. */
    private var ours = false

    private val amd: Boolean by lazy { windows && displayVendors().any { it.contains("Advanced Micro Devices", ignoreCase = true) || it.startsWith("AMD", ignoreCase = true) } }

    private val windows = System.getProperty("os.name").orEmpty().startsWith("Windows")

    /** Called before each main window is built. */
    fun chooseFor(glass: Boolean) {
        val explicit = if (ours) null else System.getProperty(PROPERTY) ?: System.getenv("SKIKO_RENDER_API")
        when (wanted(windows, glass, amd, explicit)) {
            OPENGL -> { System.setProperty(PROPERTY, OPENGL); ours = true }
            else -> if (ours) { System.clearProperty(PROPERTY); ours = false }
        }
    }

    /** The interface to ask for, or null to leave Compose's own choice. */
    internal fun wanted(windows: Boolean, glass: Boolean, amd: Boolean, explicit: String?): String? =
        if (windows && amd && !glass && explicit.isNullOrBlank()) OPENGL else null

    /** The display adapters' makers, as Windows lists them. */
    private fun displayVendors(): List<String> = runCatching {
        val root = "SYSTEM\\CurrentControlSet\\Control\\Class\\{4d36e968-e325-11ce-bfc1-08002be10318}"
        Advapi32Util.registryGetKeys(WinReg.HKEY_LOCAL_MACHINE, root).filter { it.all(Char::isDigit) }.mapNotNull { key ->
            runCatching { Advapi32Util.registryGetStringValue(WinReg.HKEY_LOCAL_MACHINE, "$root\\$key", "ProviderName") }.getOrNull()
        }
    }.getOrDefault(emptyList())
}
