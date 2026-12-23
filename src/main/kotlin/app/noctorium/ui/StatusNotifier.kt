package app.noctorium.ui

import app.noctorium.hotkeys.DBusConnection
import app.noctorium.hotkeys.DBusMessage
import app.noctorium.hotkeys.DBusReply
import app.noctorium.hotkeys.Variant
import app.noctorium.settings.AppIconStyle
import java.awt.image.BufferedImage
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import javax.swing.SwingUtilities

/** A line of the tray's menu; null in a list of them is a line between two groups. */
internal class TrayEntry(val label: String, val action: () -> Unit)

/**
 * The tray icon as today's Linux desktops take it: a StatusNotifierItem on the session bus, with its menu as a
 * `com.canonical.dbusmenu` beside it, which the desktop draws itself.
 *
 * Java's own tray icon is a small X11 window handed to the desktop to embed. KDE only imitates that and Wayland has
 * nothing like it, so there it came out blank, took no clicks or opened its menu somewhere else. [DesktopTray] keeps it
 * for the desktops that know nothing newer.
 *
 * Everything said to the bus is said from one thread of its own, so a desktop slow to answer never holds the window up.
 */
internal class StatusNotifier(private val open: () -> Unit) : AutoCloseable {
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "noctorium-tray").apply { isDaemon = true } }
    private var bus: DBusConnection? = null
    private var lastNote = 0L

    @Volatile private var pictures: List<Any?> = emptyList()
    @Volatile private var notePicture: Variant? = null
    @Volatile private var tip: Pair<String, String> = "Noctorium" to ""
    @Volatile private var entries: List<TrayEntry?> = emptyList()
    @Volatile private var revision = 1

    fun install() = later {
        if (bus != null) return@later
        val connection = DBusConnection.session()
        try {
            connection.onCall = ::answer
            // A desktop shell that starts again forgets its icons and has to be told of them once more.
            connection.onSignal = { signal ->
                if (signal.member == "NameOwnerChanged" && signal.body.getOrNull(0) == WATCHER && signal.body.getOrNull(2) != "") later { register() }
            }
            connection.call(
                BUS, "/org/freedesktop/DBus", BUS, "AddMatch", "s",
                listOf("type='signal',sender='$BUS',member='NameOwnerChanged',arg0='$WATCHER'"),
            )
            bus = connection
            register()
        } catch (failure: Exception) {
            bus = null
            connection.close()
            throw failure
        }
    }

    private fun register() {
        val connection = bus ?: return
        connection.call(WATCHER, WATCHER_PATH, WATCHER, "RegisterStatusNotifierItem", "s", listOf(connection.uniqueName))
    }

    fun picture(style: AppIconStyle) {
        pictures = listOf(16, 22, 24, 32, 48, 64).map { size -> listOf(size, size, argb(AppIcon.image(size, style))) }
        notePicture = Variant("(iiibiiay)", listOf(64, 64, 64 * 4, true, 8, 4, rgba(AppIcon.image(64, style))))
        tell(ITEM_PATH, ITEM, "NewIcon")
    }

    fun tip(title: String, text: String) {
        if (tip == title to text) return
        tip = title to text
        tell(ITEM_PATH, ITEM, "NewToolTip")
    }

    fun menu(entries: List<TrayEntry?>) {
        this.entries = entries
        revision++
        tell(MENU_PATH, MENU, "LayoutUpdated", "ui", listOf(revision, 0))
    }

    /** A note from the desktop, in place of the last one, so skipping through songs does not leave a pile of them. */
    fun note(title: String, text: String) = later {
        val hints = buildMap<String, Any?> { notePicture?.let { put("image-data", it) } }
        val reply = bus?.call(
            NOTES, "/org/freedesktop/Notifications", NOTES, "Notify", "susssasa{sv}i",
            // The text may be read as markup.
            listOf("Noctorium", lastNote, "", title, text.replace("&", "&amp;").replace("<", "&lt;"), emptyList<String>(), hints, -1),
        )
        lastNote = reply?.body?.firstOrNull() as? Long ?: 0
    }

    /** Out of the tray: the desktop takes the icon down as the connection that brought it goes. */
    override fun close() = later {
        bus?.close()
        bus = null
    }

    private fun tell(path: String, iface: String, member: String, signature: String = "", values: List<Any?> = emptyList()) =
        later { bus?.signal(path, iface, member, signature, values) }

    private fun later(work: () -> Unit) {
        worker.execute { runCatching(work) }
    }

    /** What a desktop asks of the icon and its menu; null for what neither has. */
    internal fun answer(asked: DBusMessage): DBusReply? = when (asked.iface) {
        "org.freedesktop.DBus.Properties" -> {
            val has = when (asked.body.firstOrNull()) {
                ITEM -> itemProperties()
                MENU -> menuProperties
                else -> emptyMap()
            }
            when (asked.member) {
                "Get" -> has[asked.body.getOrNull(1)]?.let { DBusReply("v", listOf(it)) }
                "GetAll" -> DBusReply("a{sv}", listOf(has))
                else -> null
            }
        }
        "org.freedesktop.DBus.Introspectable" -> DBusReply("s", listOf(if (asked.path == MENU_PATH) MENU_XML else ITEM_XML))
        ITEM -> {
            if (asked.member == "Activate") onScreen(open)
            DBusReply()
        }
        MENU -> menuAnswer(asked)
        else -> null
    }

    private fun itemProperties(): Map<String, Variant> = mapOf(
        "Category" to Variant("s", "ApplicationStatus"),
        "Id" to Variant("s", "noctorium"),
        "Title" to Variant("s", "Noctorium"),
        "Status" to Variant("s", "Active"),
        "WindowId" to Variant("i", 0),
        "IconName" to Variant("s", ""),
        "IconPixmap" to Variant("a(iiay)", pictures),
        "OverlayIconName" to Variant("s", ""),
        "OverlayIconPixmap" to Variant("a(iiay)", emptyList<Any?>()),
        "AttentionIconName" to Variant("s", ""),
        "AttentionIconPixmap" to Variant("a(iiay)", emptyList<Any?>()),
        "ToolTip" to Variant("(sa(iiay)ss)", listOf("", emptyList<Any?>(), tip.first, tip.second)),
        // A click opens the window; the menu is the other button's.
        "ItemIsMenu" to Variant("b", false),
        "Menu" to Variant("o", MENU_PATH),
    )

    private fun menuAnswer(asked: DBusMessage): DBusReply? {
        val shown = entries
        return when (asked.member) {
            "GetLayout" -> {
                val parent = asked.body[0] as Int
                val children = if (parent != 0 || asked.body[1] == 0) emptyList() else {
                    shown.indices.map { Variant("(ia{sv}av)", listOf(it + 1, lineProperties(shown, it + 1), emptyList<Any?>())) }
                }
                DBusReply("u(ia{sv}av)", listOf(revision, listOf(parent, lineProperties(shown, parent), children)))
            }
            "GetGroupProperties" -> {
                val ids = (asked.body[0] as List<*>).map { it as Int }.ifEmpty { (0..shown.size).toList() }
                DBusReply("a(ia{sv})", listOf(ids.filter { it in 0..shown.size }.map { listOf(it, lineProperties(shown, it)) }))
            }
            "GetProperty" -> lineProperties(shown, asked.body[0] as Int)[asked.body[1]]?.let { DBusReply("v", listOf(it)) }
            "Event" -> {
                press(shown, asked.body[0], asked.body[1])
                DBusReply()
            }
            "EventGroup" -> {
                (asked.body[0] as List<*>).forEach { event -> (event as List<*>).let { press(shown, it[0], it[1]) } }
                DBusReply("ai", listOf(emptyList<Int>()))
            }
            "AboutToShow" -> DBusReply("b", listOf(false))
            "AboutToShowGroup" -> DBusReply("aiai", listOf(emptyList<Int>(), emptyList<Int>()))
            else -> null
        }
    }

    private fun press(shown: List<TrayEntry?>, id: Any?, event: Any?) {
        if (event == "clicked") shown.getOrNull(id as Int - 1)?.let { onScreen(it.action) }
    }

    /** Line [id] of the menu as dbusmenu describes one; 0 is the menu itself. */
    private fun lineProperties(shown: List<TrayEntry?>, id: Int): Map<String, Variant> {
        if (id == 0) return mapOf("children-display" to Variant("s", "submenu"))
        val entry = shown.getOrNull(id - 1) ?: return mapOf("type" to Variant("s", "separator"))
        // One underscore would mark the letter after it as the line's key.
        return mapOf("label" to Variant("s", entry.label.replace("_", "__")))
    }

    private val menuProperties = mapOf(
        "Version" to Variant("u", 3),
        "TextDirection" to Variant("s", "ltr"),
        "Status" to Variant("s", "normal"),
        "IconThemePath" to Variant("as", emptyList<String>()),
    )

    private fun onScreen(action: () -> Unit) = SwingUtilities.invokeLater(action)

    companion object {
        private const val BUS = "org.freedesktop.DBus"
        private const val NOTES = "org.freedesktop.Notifications"
        private const val WATCHER = "org.kde.StatusNotifierWatcher"
        private const val WATCHER_PATH = "/StatusNotifierWatcher"
        internal const val ITEM = "org.kde.StatusNotifierItem"
        internal const val MENU = "com.canonical.dbusmenu"
        private const val ITEM_PATH = "/StatusNotifierItem"
        private const val MENU_PATH = "/MenuBar"

        /** Whether this desktop has such a tray, and something showing what is in it. */
        fun available(): Boolean = System.getProperty("os.name") == "Linux" && runCatching {
            DBusConnection.session().use { bus ->
                val shown = bus.call(WATCHER, WATCHER_PATH, "org.freedesktop.DBus.Properties", "Get", "ss", listOf(WATCHER, "IsStatusNotifierHostRegistered"))
                (shown.body.first() as Variant).value == true
            }
        }.getOrDefault(false)

        /** The picture as the tray takes it: each pixel's alpha, red, green and blue, in that order. */
        private fun argb(image: BufferedImage): ByteArray = bytes(image) { it }

        private fun rgba(image: BufferedImage): ByteArray = bytes(image) { Integer.rotateLeft(it, 8) }

        private fun bytes(image: BufferedImage, order: (Int) -> Int): ByteArray {
            val pixels = image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
            return ByteBuffer.allocate(pixels.size * 4).apply { pixels.forEach { putInt(order(it)) } }.array()
        }

        private const val ITEM_XML = """<node><interface name="$ITEM">
<property name="Category" type="s" access="read"/><property name="Id" type="s" access="read"/>
<property name="Title" type="s" access="read"/><property name="Status" type="s" access="read"/>
<property name="WindowId" type="i" access="read"/><property name="IconName" type="s" access="read"/>
<property name="IconPixmap" type="a(iiay)" access="read"/><property name="OverlayIconName" type="s" access="read"/>
<property name="OverlayIconPixmap" type="a(iiay)" access="read"/><property name="AttentionIconName" type="s" access="read"/>
<property name="AttentionIconPixmap" type="a(iiay)" access="read"/><property name="ToolTip" type="(sa(iiay)ss)" access="read"/>
<property name="ItemIsMenu" type="b" access="read"/><property name="Menu" type="o" access="read"/>
<method name="Activate"><arg type="i" direction="in"/><arg type="i" direction="in"/></method>
<method name="SecondaryActivate"><arg type="i" direction="in"/><arg type="i" direction="in"/></method>
<method name="ContextMenu"><arg type="i" direction="in"/><arg type="i" direction="in"/></method>
<method name="Scroll"><arg type="i" direction="in"/><arg type="s" direction="in"/></method>
<signal name="NewIcon"/><signal name="NewToolTip"/></interface></node>"""

        private const val MENU_XML = """<node><interface name="$MENU">
<property name="Version" type="u" access="read"/><property name="TextDirection" type="s" access="read"/>
<property name="Status" type="s" access="read"/><property name="IconThemePath" type="as" access="read"/>
<method name="GetLayout"><arg type="i" direction="in"/><arg type="i" direction="in"/><arg type="as" direction="in"/><arg type="u" direction="out"/><arg type="(ia{sv}av)" direction="out"/></method>
<method name="GetGroupProperties"><arg type="ai" direction="in"/><arg type="as" direction="in"/><arg type="a(ia{sv})" direction="out"/></method>
<method name="GetProperty"><arg type="i" direction="in"/><arg type="s" direction="in"/><arg type="v" direction="out"/></method>
<method name="Event"><arg type="i" direction="in"/><arg type="s" direction="in"/><arg type="v" direction="in"/><arg type="u" direction="in"/></method>
<method name="EventGroup"><arg type="a(isvu)" direction="in"/><arg type="ai" direction="out"/></method>
<method name="AboutToShow"><arg type="i" direction="in"/><arg type="b" direction="out"/></method>
<method name="AboutToShowGroup"><arg type="ai" direction="in"/><arg type="ai" direction="out"/><arg type="ai" direction="out"/></method>
<signal name="LayoutUpdated"><arg type="u"/><arg type="i"/></signal></interface></node>"""
    }
}
