package app.noctorium.ui

import app.noctorium.settings.AppIconStyle
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import java.awt.Window
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/**
 * The window's icons on Windows, each drawn at the exact size it is shown at. Java hands Windows its 32-pixel image
 * as the big icon, and the taskbar shrinks that to 24 itself, which blurs a drawing of thin lines; given a 24-pixel
 * one it draws it as it is.
 */
internal object WindowsIcon {
    private interface Icons : StdCallLibrary {
        @Suppress("FunctionName")
        fun CreateIconFromResourceEx(bits: ByteArray, size: Int, icon: Boolean, version: Int, cx: Int, cy: Int, flags: Int): WinDef.HICON?

        companion object {
            val INSTANCE: Icons = Native.load("user32", Icons::class.java, W32APIOptions.DEFAULT_OPTIONS)
        }
    }

    private const val WM_SETICON = 0x0080
    private const val ICON_SMALL = 0
    private const val ICON_BIG = 1

    // The icons in use stay alive with the window; a change of style makes new ones.
    private val made = HashMap<Pair<Int, AppIconStyle>, WinDef.HICON>()

    fun apply(window: Window, style: AppIconStyle) {
        if (!System.getProperty("os.name").orEmpty().startsWith("Windows")) return
        if (!window.isDisplayable) {
            // Started in the tray: no window handle yet, so once it opens.
            window.addWindowListener(object : java.awt.event.WindowAdapter() {
                override fun windowOpened(e: java.awt.event.WindowEvent) {
                    window.removeWindowListener(this)
                    apply(window, style)
                }
            })
            return
        }
        runCatching {
            val user32 = User32.INSTANCE
            val hwnd = WinDef.HWND(Native.getWindowPointer(window))
            // The taskbar shows the big icon at three quarters of its size: 24 for 32 at 100%, 30 at 125%, 36 at 150%.
            val taskbar = user32.GetSystemMetrics(WinUser.SM_CXICON) * 3 / 4
            val small = user32.GetSystemMetrics(WinUser.SM_CXSMICON)
            icon(taskbar, style)?.let { user32.SendMessage(hwnd, WM_SETICON, WinDef.WPARAM(ICON_BIG.toLong()), WinDef.LPARAM(Pointer.nativeValue(it.pointer))) }
            icon(small, style)?.let { user32.SendMessage(hwnd, WM_SETICON, WinDef.WPARAM(ICON_SMALL.toLong()), WinDef.LPARAM(Pointer.nativeValue(it.pointer))) }
        }
    }

    private fun icon(size: Int, style: AppIconStyle): WinDef.HICON? = made[size to style] ?: run {
        val png = ByteArrayOutputStream().also { ImageIO.write(AppIcon.image(size, style), "png", it) }.toByteArray()
        // 0x00030000 is the icon format's version; Windows since Vista reads a PNG for the bits.
        Icons.INSTANCE.CreateIconFromResourceEx(png, png.size, true, 0x00030000, size, size, 0)?.also { made[size to style] = it }
    }
}
