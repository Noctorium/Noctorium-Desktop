package app.noctorium.ui

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.NativeLong
import com.sun.jna.Pointer
import java.awt.Window

/**
 * Hands a window being dragged by the title bar Noctorium draws to the window manager, as a title bar of its own would:
 * so it snaps to the edges and halves of the screen, comes off maximised under the mouse, and follows it on Wayland too,
 * none of which moving the window from here can do. It is EWMH's `_NET_WM_MOVERESIZE`, which every desktop knows.
 *
 * The press is AWT's own, and the window manager can only take the mouse once AWT's connection to X lets go of it, so
 * this goes over that connection, under AWT's lock. Reaching it needs `--add-opens` for sun.awt and sun.awt.X11 (see
 * build.gradle.kts). Where any of it is missing [start] says false, and the title bar moves the window itself.
 */
internal object WindowManagerMove {
    private class Awt(val x: Xlib, val display: Pointer, val lock: () -> Unit, val unlock: () -> Unit)

    private val awt: Awt? by lazy {
        runCatching {
            check(System.getProperty("os.name").orEmpty().startsWith("Linux", ignoreCase = true))
            val toolkit = Class.forName("sun.awt.X11.XToolkit").getDeclaredMethod("getDisplay").apply { isAccessible = true }
            val base = Class.forName("sun.awt.SunToolkit")
            val lock = base.getDeclaredMethod("awtLock").apply { isAccessible = true }
            val unlock = base.getDeclaredMethod("awtUnlock").apply { isAccessible = true }
            Awt(Native.load("X11", Xlib::class.java), Pointer(toolkit.invoke(null) as Long), { lock.invoke(null) }, { unlock.invoke(null) })
        }.getOrNull()
    }

    /** Whether there is a connection to ask over; the asking can still fail. */
    val possible: Boolean get() = awt != null

    /** Asks for [window] to follow the mouse from here on, the left button being down. False when it could not be asked. */
    fun start(window: Window): Boolean {
        val awt = awt ?: return false
        return runCatching {
            val mouse = java.awt.MouseInfo.getPointerInfo().location
            // AWT counts in its own points; X in pixels.
            val scale = window.graphicsConfiguration.defaultTransform
            val id = Native.getWindowID(window)
            awt.lock()
            try {
                val root = awt.x.XDefaultRootWindow(awt.display)
                val message = clientMessage(
                    awt.display, id, awt.x.XInternAtom(awt.display, "_NET_WM_MOVERESIZE", 0).toLong(),
                    longArrayOf((mouse.x * scale.scaleX).toLong(), (mouse.y * scale.scaleY).toLong(), MOVE, LEFT_BUTTON, FROM_AN_APPLICATION),
                )
                awt.x.XUngrabPointer(awt.display, NativeLong(0))
                awt.x.XSendEvent(awt.display, root, 0, NativeLong(TO_THE_WINDOW_MANAGER), message)
                awt.x.XFlush(awt.display)
            } finally {
                awt.unlock()
            }
        }.isSuccess
    }

    /** An XClientMessageEvent on a 64-bit machine: type, serial, send_event, display, window, message_type, format, data. */
    internal fun clientMessage(display: Pointer?, window: Long, type: Long, data: LongArray): Memory = Memory(EVENT_SIZE).apply {
        clear()
        setInt(0, CLIENT_MESSAGE)
        setPointer(24, display)
        setLong(32, window)
        setLong(40, type)
        setInt(48, 32)
        data.forEachIndexed { i, value -> setLong(56 + 8L * i, value) }
    }

    @Suppress("FunctionName")
    interface Xlib : Library {
        fun XDefaultRootWindow(display: Pointer): NativeLong
        fun XInternAtom(display: Pointer, name: String, onlyIfExists: Int): NativeLong
        fun XUngrabPointer(display: Pointer, time: NativeLong): Int
        fun XSendEvent(display: Pointer, window: NativeLong, propagate: Int, mask: NativeLong, event: Pointer): Int
        fun XFlush(display: Pointer): Int
    }

    private const val CLIENT_MESSAGE = 33
    private const val EVENT_SIZE = 24L * 8
    private const val MOVE = 8L
    private const val LEFT_BUTTON = 1L
    private const val FROM_AN_APPLICATION = 1L
    /** SubstructureNotify and SubstructureRedirect: what window managers listen to on the root window. */
    private const val TO_THE_WINDOW_MANAGER = (1L shl 19) or (1L shl 20)
}
