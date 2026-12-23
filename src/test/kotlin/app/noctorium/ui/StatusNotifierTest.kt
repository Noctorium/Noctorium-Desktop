package app.noctorium.ui

import app.noctorium.hotkeys.DBusMessage
import app.noctorium.hotkeys.DBusReader
import app.noctorium.hotkeys.DBusReply
import app.noctorium.hotkeys.DBusWriter
import app.noctorium.hotkeys.Variant
import app.noctorium.settings.AppIconStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What the desktop is told when it asks about the tray icon, written out and read back as it goes over the bus. */
class StatusNotifierTest {
    private val pressed = mutableListOf<String>()
    private val tray = StatusNotifier(open = { pressed += "open" }).apply {
        menu(listOf(TrayEntry("Play") { pressed += "play" }, null, TrayEntry("A_B") { pressed += "quit" }))
    }

    private fun ask(iface: String, member: String, vararg body: Any?): DBusReply? =
        tray.answer(DBusMessage(DBusMessage.METHOD_CALL, 1, null, "/", iface, member, null, "", body.toList()))

    private fun DBusReply.overTheBus(): List<Any?> =
        DBusReader(ByteBuffer.wrap(DBusWriter().apply { write(signature, values) }.bytes()).order(ByteOrder.LITTLE_ENDIAN)).read(signature)

    @Test
    fun `the menu's lines are read in order, and pressing one does what it says`() {
        val (_, root) = ask(StatusNotifier.MENU, "GetLayout", 0, -1, emptyList<String>())!!.overTheBus()
        val lines = ((root as List<*>)[2] as List<*>).map { (it as Variant).value as List<*> }
        assertEquals(listOf<Any?>(1, 2, 3), lines.map { it[0] })
        fun line(at: Int, name: String) = ((lines[at][1] as Map<*, *>)[name] as Variant?)?.value
        assertEquals("Play", line(0, "label"))
        assertEquals("separator", line(1, "type"))
        assertEquals("A__B", line(2, "label"))

        ask(StatusNotifier.MENU, "Event", 3, "hovered", Variant("i", 0), 0L)
        ask(StatusNotifier.MENU, "Event", 3, "clicked", Variant("i", 0), 0L)
        ask(StatusNotifier.MENU, "Event", 2, "clicked", Variant("i", 0), 0L)
        ask(StatusNotifier.ITEM, "Activate", 5, 5)
        SwingUtilities.invokeAndWait { }
        assertEquals(listOf("quit", "open"), pressed)
    }

    @Test
    fun `the icon and what is playing are there to ask for`() {
        tray.picture(AppIconStyle.NEW)
        tray.tip("Antarctica", "Somebody")
        val all = ask("org.freedesktop.DBus.Properties", "GetAll", StatusNotifier.ITEM)!!.overTheBus().first() as Map<*, *>
        val pictures = (all["IconPixmap"] as Variant).value as List<*>
        assertEquals(listOf<Any?>(16, 22, 24, 32, 48, 64), pictures.map { (it as List<*>)[0] })
        pictures.forEach { p -> (p as List<*>).let { assertEquals((it[0] as Int) * (it[1] as Int) * 4, (it[2] as List<*>).size) } }
        assertEquals(listOf<Any?>("Antarctica", "Somebody"), ((all["ToolTip"] as Variant).value as List<*>).drop(2))
        assertNull(ask("org.freedesktop.DBus.Properties", "Get", StatusNotifier.ITEM, "NoSuchThing"))
        assertNull(ask("org.example.Unknown", "Anything"))
    }
}
