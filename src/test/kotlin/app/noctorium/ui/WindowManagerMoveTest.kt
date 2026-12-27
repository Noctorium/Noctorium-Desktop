package app.noctorium.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class WindowManagerMoveTest {
    /** Where Xlib's own header puts each field of an XClientMessageEvent on a 64-bit machine. */
    @Test
    fun `the message to the window manager is laid out as Xlib reads it`() {
        val message = WindowManagerMove.clientMessage(null, window = 0x1234, type = 77, data = longArrayOf(640, 12, 8, 1, 1))
        assertEquals(33, message.getInt(0))
        assertEquals(0x1234, message.getLong(32))
        assertEquals(77, message.getLong(40))
        assertEquals(32, message.getInt(48))
        assertEquals(listOf(640L, 12L, 8L, 1L, 1L), message.getLongArray(56, 5).toList())
    }
}
