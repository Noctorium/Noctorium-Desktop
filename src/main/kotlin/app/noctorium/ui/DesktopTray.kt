package app.noctorium.ui

import app.noctorium.language.t
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.image.BaseMultiResolutionImage

/**
 * Noctorium's icon in the system tray, for while the window is closed and the music is not.
 *
 * Plain AWT rather than Compose's own `Tray`, for one thing it cannot do: open the window on a single click.
 * Compose's only answers a double click, which on Windows is the less usual gesture for a tray icon -- and
 * an icon that seems to do nothing when clicked, while the music plays on behind it, is exactly the moment
 * somebody decides the window has gone for good.
 *
 * On a Linux desktop with today's kind of tray it is a [StatusNotifier] instead, with the same menu.
 *
 * Everything here runs on the AWT event thread, which is also the thread Compose for Desktop runs on, so it
 * is called straight from the interface and needs no hand-off.
 */
class DesktopTray(
    private val open: () -> Unit,
    private val mini: () -> Unit,
    private val playPause: () -> Unit,
    private val next: () -> Unit,
    private val previous: () -> Unit,
    private val quit: () -> Unit,
    private val openFrontEnd: () -> Unit = {},
) : AutoCloseable {
    /** The tray's picture in the App icon setting's choice. */
    fun iconStyle(style: app.noctorium.settings.AppIconStyle) {
        icon?.image = trayImage(style)
        notifier?.picture(style)
    }

    private fun trayImage(style: app.noctorium.settings.AppIconStyle) =
        BaseMultiResolutionImage(*listOf(16, 20, 24, 32, 40, 48, 64).map { AppIcon.image(it, style) }.toTypedArray())

    private val notifier = if (hasNotifier) StatusNotifier(open) else null
    private var frontEndTitle: String? = null
    private var playing = false

    /** The menu below, as the notifier takes it. */
    private fun tellMenu() {
        notifier?.menu(
            listOfNotNull(frontEndTitle?.let { TrayEntry(t("Open {0}", it), openFrontEnd) }) + listOf(
                TrayEntry(t("Open Noctorium"), open),
                TrayEntry(t("Mini player"), mini),
                null,
                TrayEntry(if (playing) t("Pause") else t("Play"), playPause),
                TrayEntry(t("Next"), next),
                TrayEntry(t("Previous"), previous),
                null,
                TrayEntry(t("Quit Noctorium"), quit),
            ),
        )
    }

    private fun item(does: () -> Unit) = MenuItem().apply { addActionListener { does() } }

    private val openItem = item(open)
    private val miniItem = item(mini)
    private val playItem = item(playPause)
    private val nextItem = item(next)
    private val previousItem = item(previous)
    private val quitItem = item(quit)

    private val frontEndItem = MenuItem().apply { addActionListener { openFrontEnd() } }

    private val menu = PopupMenu().apply {
        add(openItem)
        add(miniItem)
        addSeparator()
        add(playItem)
        add(nextItem)
        add(previousItem)
        addSeparator()
        add(quitItem)
    }

    /** The menu's words, in the language in use: said at the start and again whenever that changes. */
    fun speak() {
        openItem.label = t("Open Noctorium")
        miniItem.label = t("Mini player")
        playItem.label = if (playing) t("Pause") else t("Play")
        nextItem.label = t("Next")
        previousItem.label = t("Previous")
        quitItem.label = t("Quit Noctorium")
        frontEndTitle?.let { frontEndItem.label = t("Open {0}", it) }
        tellMenu()
    }

    /** "Open <front-end>" at the top of the menu, for the front-end chosen to open with Noctorium; null takes it away. */
    fun frontEnd(title: String?) {
        menu.remove(frontEndItem)
        if (title != null) {
            frontEndItem.label = t("Open {0}", title)
            menu.insert(frontEndItem, 0)
        }
        frontEndTitle = title
        tellMenu()
    }

    private val icon = if (notifier != null) null else TrayIcon(
        // Every size the tray might ask for, so a scaled display gets a sharp one rather than a blurred 16.
        trayImage(app.noctorium.settings.AppIconStyle.NEW),
        "Noctorium",
        menu,
    ).apply {
        isImageAutoSize = true
        // A double click also arrives here, as two clicks; opening an open window is harmless.
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(event: MouseEvent) {
                if (event.button == MouseEvent.BUTTON1) open()
            }
        })
    }

    init {
        notifier?.picture(app.noctorium.settings.AppIconStyle.NEW)
        speak()
    }

    private var installed = false

    /** Puts the icon in the tray. False where the desktop has no tray to put it in. */
    fun install(): Boolean {
        if (installed) return true
        if (notifier != null) {
            notifier.install()
            installed = true
            return true
        }
        installed = runCatching { SystemTray.getSystemTray().add(icon) }.isSuccess
        return installed
    }

    /** What is playing, shown on hover, and the right word on the play item. */
    fun show(title: String?, artist: String?, playing: Boolean) {
        playItem.label = if (playing) t("Pause") else t("Play")
        if (this.playing != playing) {
            this.playing = playing
            tellMenu()
        }
        notifier?.tip(title?.takeIf { it.isNotBlank() } ?: "Noctorium", artist.orEmpty())
        // Windows cuts a tray tooltip off at 127 characters, so it is shortened here where the cut can
        // be made on purpose.
        icon?.toolTip = when {
            title.isNullOrBlank() -> "Noctorium"
            artist.isNullOrBlank() -> "Noctorium\n$title"
            else -> "Noctorium\n$title · $artist"
        }.take(120)
    }

    /** A note from the tray, used once to say that closing the window did not stop the music. */
    fun note(title: String, message: String) {
        if (!installed) return
        notifier?.note(title, message)
        icon?.displayMessage(title, message, TrayIcon.MessageType.INFO)
    }

    /**
     * The song that has just started, as a note from the tray: its title, and its artist beneath.
     *
     * Without the information symbol the note above carries, since a new song is not news about Noctorium.
     * Shortened the way the tooltip is, because the system cuts a long note off wherever it likes.
     */
    fun announce(title: String, artist: String?) {
        if (!installed) return
        val by = artist?.takeIf { it.isNotBlank() }?.take(120).orEmpty()
        notifier?.note(title.take(60), by)
        icon?.displayMessage(title.take(60), by, TrayIcon.MessageType.NONE)
    }

    override fun close() {
        if (installed) notifier?.close()
        if (installed && icon != null) runCatching { SystemTray.getSystemTray().remove(icon) }
        installed = false
    }

    companion object {
        /**
         * Whether this desktop has a tray at all.
         *
         * Windows always does. On Linux it depends on the desktop -- GNOME shows none without an
         * extension -- and where there is none, closing into it would leave the music playing with nothing
         * on screen to bring the window back, so the close button keeps quitting.
         */
        val supported: Boolean by lazy { hasNotifier || runCatching { SystemTray.isSupported() }.getOrDefault(false) }

        private val hasNotifier: Boolean by lazy { StatusNotifier.available() }

        /** Started with the computer, Noctorium can be there before the desktop's tray is: it is given a few seconds. */
        fun awaitTray() {
            if (System.getProperty("os.name") != "Linux") return
            val until = System.nanoTime() + 8_000_000_000
            while (System.nanoTime() < until && !StatusNotifier.available()) Thread.sleep(400)
        }
    }
}
