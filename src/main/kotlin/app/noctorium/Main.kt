package app.noctorium

import app.noctorium.ui.speakTheLanguage
import app.noctorium.language.t
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import app.noctorium.auth.CefRuntime
import app.noctorium.platform.LaunchAtLogin
import app.noctorium.platform.MacBundle
import app.noctorium.platform.SelfTest
import app.noctorium.platform.SingleInstance
import app.noctorium.platform.SkiaRenderer
import app.noctorium.playback.PlaybackStatus
import app.noctorium.settings.AppDirectories
import app.noctorium.ui.AppIcon
import app.noctorium.ui.DesktopTray
import app.noctorium.ui.giveKeyboard
import app.noctorium.ui.NoctoriumApp
import app.noctorium.ui.TrackAnnouncer
import app.noctorium.ui.WatchLayers
import app.noctorium.ui.DesktopHooks
import app.noctorium.ui.NoctoriumLook
import app.noctorium.ui.SettingsSyncDialogs
import app.noctorium.ui.MINI_PLAYER_HEIGHT
import app.noctorium.ui.MINI_PLAYER_WIDTH
import app.noctorium.ui.MiniPlayer
import app.noctorium.ui.MiniPlayerState
import app.noctorium.ui.QuickExit
import app.noctorium.diagnostics.CrashLog
import app.noctorium.diagnostics.CrashReport
import app.noctorium.update.AppVersion
import app.noctorium.update.DesktopUpdateInstaller
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.LocalWindowExceptionHandlerFactory
import androidx.compose.ui.window.WindowExceptionHandler
import androidx.compose.ui.window.WindowExceptionHandlerFactory
import app.noctorium.ui.FramelessTitleBar
import app.noctorium.settings.seeThrough
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import java.awt.event.WindowEvent
import app.noctorium.ui.SeeThroughWindow
import app.noctorium.ui.QuickSearchWindowContent
import app.noctorium.ui.Shortcut
import app.noctorium.ui.ShortcutAction
import app.noctorium.ui.globalBindings
import app.noctorium.ui.perform
import app.noctorium.hotkeys.GlobalHotKeys
import app.noctorium.hotkeys.SystemHotKeys
import app.noctorium.platform.Foreground
import app.noctorium.frontend.AfterFrontEnd
import app.noctorium.frontend.FrontEnd
import app.noctorium.frontend.StartWith
import app.noctorium.frontend.afterFrontEnd
import app.noctorium.frontend.startWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.awt.Desktop
import java.awt.Dimension
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.KeyboardFocusManager
import java.util.concurrent.atomic.AtomicReference

/** What the Windows installer runs once the files are in: see classArchive in build.gradle.kts. */
private const val SETTLE_FILES = "--settle-files"

/** Gives the installed jars the one date the archive of Noctorium's classes was made with. */
private fun settleFiles() {
    val jars = System.getProperty("compose.application.resources.dir")?.let { java.io.File(it).parentFile?.listFiles { file -> file.extension == "jar" } }
    jars.orEmpty().forEach { it.setLastModified(1_577_836_800_000) }
}

/** The player of the running app, for an error to stop on its way out. */
private var running: app.noctorium.core.AppState? = null

/** An error in a window: written down, the music stopped, and Noctorium closed. The next start tells of it. */
@OptIn(ExperimentalComposeUiApi::class)
private val closesWithAReport = WindowExceptionHandlerFactory { _ ->
    WindowExceptionHandler { error ->
        CrashLog.fatal(error)
        error.printStackTrace()
        Thread({
            runCatching { overlayControl.stop(); remoteV2.close(); frontEnds.close() }
            runCatching { running?.close() }
            Runtime.getRuntime().halt(1)
        }, "noctorium-crash").start()
        // The window is dead by now, and a player that will not stop must not keep the process.
        Thread({ Thread.sleep(5_000); Runtime.getRuntime().halt(1) }, "noctorium-crash-limit").apply { isDaemon = true }.start()
    }
}

@OptIn(ExperimentalComposeUiApi::class)
fun main(args: Array<String>) {
    // Answers its questions and leaves, before anything else -- including the claim below, so it can run
    // beside a copy that is already open.
    if (SelfTest.ARGUMENT in args) SelfTest.run()
    if (SETTLE_FILES in args) return settleFiles()
    MacBundle.tidy()
    // Before AWT starts, which it does the moment anything asks it a question: see SeeThroughWindow.
    SeeThroughWindow.prepareProcess()
    if (SelfTest.START_CHROMIUM in args) SelfTest.startChromium()

    // Started with the computer into the tray: no window until somebody asks for one.
    val intoTray = LaunchAtLogin.TRAY_ARGUMENT in args
    if (intoTray) DesktopTray.awaitTray()
    // Counts the times a later start asked this one to show itself; the window follows the count.
    val wakes = MutableStateFlow(0)

    // Claimed before anything is built, so a second start costs a lock check and not a second player.
    // Where the claim cannot be made at all -- no folder to make it in -- Noctorium simply starts, as it
    // always did; only a claim that is somebody else's sends this one away.
    val claim = AppDirectories.base()?.let { folder ->
        runCatching { SingleInstance.claim(folder, wake = !intoTray) { wakes.update { it + 1 } } }
    }
    if (claim != null && claim.isSuccess && claim.getOrNull() == null) return
    val instance = claim?.getOrNull()

    AppVersion.set(DesktopUpdateInstaller.readVersion())
    CrashLog.install("Noctorium", "${System.getProperty("os.name")} ${System.getProperty("os.version")} ${System.getProperty("os.arch")}, Java ${System.getProperty("java.version")}")

    application {
    CompositionLocalProvider(LocalWindowExceptionHandlerFactory provides closesWithAReport) {
        // Held here rather than inside the interface so it can be shut down before the process ends. Leaving
        // that to the composition being disposed is a race the player can lose, and losing it means mpv is
        // still playing after the window has gone.
        val appState = remember { desktopAppState().also { running = it; speakTheLanguage(it) } }
        val settings by appState.settings.collectAsState()
        // The song the player shows, for the tray: the driven device's while this computer is its remote control, since
        // the tray's Play, Next and Previous drive that device then.
        val playback by appState.shownPlayback.collectAsState()
        val desktop = settings.preferences.desktop
    val iconStyle = settings.preferences.appIconStyle

        val trayAvailable = remember { DesktopTray.supported && !GraphicsEnvironment.isHeadless() }
        // The front-end chosen to open with Noctorium (Settings › Front end), in place of this window; not on a
        // start into the tray, which asks for no window at all.
        val startPlan = remember {
            if (intoTray) StartWith.Window else frontEnds.chosen.value.let { startWith(it, it != null && frontEnds.installed(it)) }
        }
        // Where there is no tray to wait in, a start into it opens the window minimised instead, so it is
        // still there to find on the taskbar.
        var visible by remember { mutableStateOf(!(intoTray && trayAvailable) && startPlan !is StartWith.Open) }
        var raises by remember { mutableIntStateOf(0) }
        val windowState = rememberWindowState(
            position = WindowPosition.Aligned(Alignment.Center),
            width = 1280.dp,
            height = 800.dp,
        )
        LaunchedEffect(Unit) { if (intoTray && !trayAvailable) windowState.isMinimized = true }
        // Out of the tray, perhaps days after the start: a newer Noctorium is looked for if it is time.
        LaunchedEffect(visible) { if (visible) appState.checkForUpdatesIfDue() }

        // The global shortcuts, registered with the system while they are switched on and given back when they are
        // switched off or Noctorium quits. A press arrives on a thread of their own and is handed to this one.
        val globalPresses = remember { AtomicReference<(String) -> Unit>({}) }
        val globalHotKeys = remember {
            GlobalHotKeys(
                SystemHotKeys.support(),
                onPressed = { action -> javax.swing.SwingUtilities.invokeLater { globalPresses.get()(action) } },
                title = { action -> ShortcutAction.byId(action)?.title ?: action },
            )
        }
        LaunchedEffect(desktop.shortcuts) {
            globalHotKeys.apply(desktop.shortcuts.globalEnabled, globalBindings(desktop.shortcuts).mapKeys { it.key.id })
        }
        DisposableEffect(Unit) { onDispose { globalHotKeys.close() } }

        var quitting by remember { mutableStateOf(false) }
        val quit: () -> Unit = {
            if (!quitting) {
                quitting = true
                CrashLog.closed()
                visible = false
                globalHotKeys.close()
                overlayControl.stop()
                remoteV2.close()
                frontEnds.close()
                appState.close()
                instance?.close()
                // Chromium, once a sign-in has started it, is shut down and waited for before the process
                // ends -- ending it while Chromium is still closing can crash it on the way out. Waited for on
                // a thread of its own, because Chromium finishes on this one.
                if (CefRuntime.running) {
                    Thread({
                        CefRuntime.shutdown(timeoutMillis = 5_000)
                        javax.swing.SwingUtilities.invokeLater { exitApplication() }
                    }, "noctorium-quit").start()
                } else {
                    exitApplication()
                }
            }
        }
        val open: () -> Unit = {
            MiniPlayerState.open = false
            visible = true
            windowState.isMinimized = false
            raises++
        }

        // While a front-end is open (Settings › Front end) it is Noctorium's window: this one waits in the tray, and
        // comes back when the front-end closes.
        val frontEndOpen by frontEnds.open.collectAsState()
        var hiddenForFrontEnd by remember { mutableStateOf(false) }
        // The chosen front-end, opened at start or from the tray: it stands in for this window, so closing it is
        // closing Noctorium -- into the tray or out, as the close-to-tray setting says.
        var frontEndIsMain by remember { mutableStateOf(false) }
        // Why the chosen front-end did not open, said over this window.
        var startNotice by remember { mutableStateOf<String?>(null) }
        val openChosen: (FrontEnd) -> Unit = { frontEnd ->
            if (frontEndOpen == null) {
                val problem = frontEnds.open(frontEnd)
                if (problem == null) {
                    frontEndIsMain = true
                } else {
                    startNotice = t("{0} did not open: {1}", frontEnd.title, problem)
                    open()
                }
            }
        }
        // A front-end's "Open in Noctorium", for what it cannot show itself: this window, at the page it names.
        LaunchedEffect(Unit) {
            frontEnds.showWindowRequests.collect { page ->
                val year = "year".equals(page, ignoreCase = true)
                app.noctorium.ui.yearInReviewAsked.value = year
                if (year) appState.navigate(app.noctorium.core.Destination.HOME)
                app.noctorium.core.Destination.entries.firstOrNull { it.name.equals(page, ignoreCase = true) }?.let(appState::navigate)
                open()
            }
        }
        LaunchedEffect(frontEndOpen) {
            if (frontEndOpen?.besideWindow == false) {
                hiddenForFrontEnd = true
                visible = false
            } else if (hiddenForFrontEnd) {
                hiddenForFrontEnd = false
                when {
                    !frontEndIsMain -> open()
                    // Opened from the tray meanwhile: it stays as it is.
                    visible -> frontEndIsMain = false
                    else -> {
                        frontEndIsMain = false
                        when (afterFrontEnd(desktop.closeToTray, trayAvailable, frontEnds.lastFailed)) {
                            AfterFrontEnd.QUIT -> quit()
                            AfterFrontEnd.TRAY -> Unit
                            AfterFrontEnd.WINDOW -> {
                                startNotice = t("{0} closed right after it was opened. Choose another, or download it again, in Settings › Front end.", frontEnds.chosen.value?.title.orEmpty())
                                open()
                            }
                        }
                    }
                }
            }
        }

        val tray = remember {
            if (trayAvailable) {
                DesktopTray(
                    open = open,
                    mini = { MiniPlayerState.open = true },
                    playPause = appState::togglePlayback,
                    next = appState::next,
                    previous = appState::previous,
                    quit = quit,
                    openFrontEnd = { frontEnds.chosen.value?.let(openChosen) },
                )
            } else {
                null
            }
        }

        LaunchedEffect(settings.preferences.language) {
            app.noctorium.language.Languages.use(settings.preferences.language)
            tray?.speak()
        }

        // The quick search bar from a global shortcut: over Noctorium's own window when that is in front, and
        // otherwise in a small window of its own, which gives the front back to whatever had it when it closes.
        var quickSearchAsked by remember { mutableIntStateOf(0) }
        var quickWindow by remember { mutableStateOf(false) }
        val beforeQuickSearch = remember { AtomicReference<Any?>(null) }
        val frame = remember { AtomicReference<java.awt.Window?>(null) }
        val inFront: () -> Boolean = { visible && !windowState.isMinimized && isInFront(frame.get()) }
        // Out of the way: into the tray where there is one, which is where closing it leads, or down to the taskbar.
        val toggleWindow: () -> Unit = {
            if (inFront()) {
                if (tray != null) visible = false else windowState.isMinimized = true
            } else {
                open()
            }
        }
        val closeQuickWindow: (QuickExit) -> Unit = { exit ->
            quickWindow = false
            if (exit == QuickExit.SEARCH_PAGE) open() else Foreground.restore(beforeQuickSearch.getAndSet(null), visible && !windowState.isMinimized)
        }
        globalPresses.set { id ->
            val action = ShortcutAction.byId(id)
            when (action?.shortcut) {
                null -> Unit
                Shortcut.ToggleWindow -> toggleWindow()
                Shortcut.QuickSearch -> when {
                    inFront() -> quickSearchAsked++
                    quickWindow -> Unit
                    else -> {
                        beforeQuickSearch.set(Foreground.capture())
                        quickWindow = true
                    }
                }
                else -> appState.perform(action.shortcut)
            }
        }

        // In the tray whenever closing the window leads there, and whenever the window is waiting in it; and
        // while tracks are announced, because the note comes from the icon and there is no note without one.
        val inTray = tray != null && (desktop.closeToTray || !visible || desktop.announceTracks || settings.preferences.announceReleases)
        DisposableEffect(tray, inTray) {
            if (inTray) tray?.install()
            onDispose { tray?.close() }
        }
        // The tray and the Mac's dock follow the App icon setting too; the windows' own icons are set below.
        LaunchedEffect(tray, iconStyle) {
            tray?.iconStyle(iconStyle)
            runCatching {
                if (java.awt.Taskbar.isTaskbarSupported() && java.awt.Taskbar.getTaskbar().isSupported(java.awt.Taskbar.Feature.ICON_IMAGE)) {
                    java.awt.Taskbar.getTaskbar().iconImage = AppIcon.image(512, iconStyle)
                }
            }
        }
        LaunchedEffect(tray, playback.track, playback.status) {
            tray?.show(playback.track?.title, playback.track?.artistLine, playback.status == PlaybackStatus.PLAYING)
        }

        // A note from the tray when a new song starts, if the listener asked for one. Told about every change
        // to what is playing; the announcer decides which of them is a start worth announcing, and the window
        // is asked whether it is in front at that moment rather than watched the rest of the time.
        val announcer = remember { TrackAnnouncer() }
        LaunchedEffect(tray, playback.track?.queueKey, playback.status == PlaybackStatus.PLAYING) {
            val track = playback.track ?: return@LaunchedEffect
            val inFront = visible && !windowState.isMinimized && isInFront(frame.get())
            if (announcer.shouldAnnounce(track.queueKey, playback.status == PlaybackStatus.PLAYING, desktop.announceTracks, inFront)) {
                tray?.announce(track.title, track.artistLine)
            }
        }

        LaunchedEffect(tray) {
            appState.releaseNews.collect { new -> tray?.announce(app.noctorium.radio.releaseNewsTitle(new), app.noctorium.radio.releaseNewsText(new)) }
        }

        val chosenFrontEnd by frontEnds.chosen.collectAsState()
        val frontEndStatus by frontEnds.status.collectAsState()
        LaunchedEffect(tray, chosenFrontEnd, frontEndStatus) {
            tray?.frontEnd(chosenFrontEnd?.takeIf { frontEnds.installed(it) }?.title)
        }
        LaunchedEffect(Unit) {
            when (startPlan) {
                StartWith.Window -> Unit
                is StartWith.Open -> openChosen(startPlan.frontEnd)
                is StartWith.WindowWithNotice -> startNotice = startPlan.notice
            }
        }

        val wake by wakes.collectAsState()
        LaunchedEffect(wake) { if (wake > 0) open() }

        // On a Mac, Quit in the menu or Command-Q goes through the system rather than through the window,
        // so the player is shut down here before the process ends; and clicking the Dock icon of a copy
        // whose window was closed into the menu bar brings the window back, as a Mac application does.
        DisposableEffect(Unit) {
            if (MacBundle.isMac && Desktop.isDesktopSupported()) {
                val system = Desktop.getDesktop()
                if (system.isSupported(Desktop.Action.APP_QUIT_HANDLER)) {
                    system.setQuitHandler { _, response ->
                        runCatching { globalHotKeys.close() }
                        runCatching { appState.close() }
                        runCatching { instance?.close() }
                        // macOS waits for the answer, so Chromium can be shut down first, as above.
                        if (CefRuntime.running) {
                            Thread({
                                CefRuntime.shutdown(timeoutMillis = 5_000)
                                response.performQuit()
                            }, "noctorium-quit").start()
                        } else {
                            response.performQuit()
                        }
                    }
                }
                if (system.isSupported(Desktop.Action.APP_EVENT_REOPENED)) {
                    system.addAppEventListener(java.awt.desktop.AppReopenedListener { open() })
                }
            }
            onDispose { }
        }

        // Glass's window is drawn clear, which is settled as a window is first shown; so crossing between Glass and
        // another theme builds the window again, in the same place and size, with the player carrying on underneath
        // -- everything that lasts is held out here, not in it. On Linux it is also a window without the system's
        // frame, since only that can be drawn clear there. See SeeThroughWindow. Every other window on Linux is without
        // one too, with Noctorium's title bar in its place, unless Settings asks for the desktop's: also settled as it is shown.
        val glass = settings.preferences.seeThrough && SeeThroughWindow.supported
        val frameless = (glass && SeeThroughWindow.frameless) || (SeeThroughWindow.canDrawFrame && !desktop.systemTitleBar)
        SeeThroughWindow.clearNextWindow = glass && SeeThroughWindow.inPlace
        SkiaRenderer.chooseFor(glass)
        key(glass, frameless) {
        Window(
            onCloseRequest = {
                if (tray != null && desktop.closeToTray) {
                    visible = false
                    // Said once, the first time: closing a music player and hearing it carry on is only
                    // unsettling until somebody has been told where it went.
                    if (!desktop.trayHintShown) {
                        tray.install()
                        tray.note(
                            t("Noctorium is still playing"),
                            t("It is in the tray now. Click the icon to open it again, or right-click it to quit."),
                        )
                        appState.updateDesktop { copy(trayHintShown = true) }
                    }
                } else {
                    quit()
                }
            },
            visible = visible,
            title = "Noctorium",
            // Alt-Tab and the window itself take one image; the sizes below are for everywhere that wants a
            // smaller one and would otherwise scale this one down.
            icon = remember(iconStyle) { BitmapPainter(AppIcon.image(256, iconStyle).toComposeImageBitmap()) },
            state = windowState,
            undecorated = frameless,
            transparent = glass && frameless,
        ) {
            window.minimumSize = Dimension(760, 560)
            LaunchedEffect(window) { frame.set(window) }
            // Each size is drawn at its own size, so the taskbar's small icon is rendered rather than shrunk; on
            // Windows the taskbar's own size is then handed over too, as Java's choice is shrunk there.
            val icons = remember(iconStyle) { AppIcon.images(iconStyle) }
            LaunchedEffect(window, icons) {
                window.iconImages = icons
                app.noctorium.ui.WindowsIcon.apply(window, iconStyle)
            }
            LaunchedEffect(raises) { if (raises > 0) raise(window) }
            // The title bar's close button asks as the frame's would, so closing into the tray works the same.
            val titleBar: (@Composable (Pair<Int, Int>?) -> Unit)? = if (!frameless) null else {
                { colours -> FramelessTitleBar(windowState, colours) { window.dispatchEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSING)) } }
            }
            WatchLayers {
            NoctoriumApp(appState, window, DesktopHooks(globalHotKeys.state, quickSearchAsked, toggleWindow, quit, titleBar))
            startNotice?.let { notice ->
                NoctoriumLook(appState) {
                    AlertDialog(
                        onDismissRequest = { startNotice = null },
                        confirmButton = { TextButton({ startNotice = null }) { Text("OK") } },
                        title = { Text(t("Front end")) },
                        text = { Text(notice) },
                    )
                }
            }
            NoctoriumLook(appState) { SettingsSyncDialogs(appState) }
            val crash by CrashLog.notice.collectAsState()
            crash?.let { report ->
                NoctoriumLook(appState) {
                    AlertDialog(
                        onDismissRequest = CrashLog::dismiss,
                        confirmButton = { TextButton({ appState.reportCrash(report) }) { Text(t("Report")) } },
                        dismissButton = {
                            Row {
                                TextButton({ appState.copyCrash(report) }) { Text(t("Copy")) }
                                TextButton(CrashLog::dismiss) { Text(t("Not now")) }
                            }
                        },
                        title = { Text(CrashReport.NOTICE_TITLE) },
                        text = { Text(CrashReport.NOTICE) },
                    )
                }
            }
            }
        }
        }

        // The mini player, in place of the window: small, on top of everything else, where it was last left -- the
        // bottom right of the screen the first time. The window comes back when it is put away.
        LaunchedEffect(MiniPlayerState.open) { if (MiniPlayerState.open) visible = false }
        if (MiniPlayerState.open) {
            val screen = remember { java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds }
            val miniState = rememberWindowState(
                position = WindowPosition(
                    (desktop.miniPlayerX ?: (screen.x + screen.width - MINI_PLAYER_WIDTH.value.toInt() - 24)).dp,
                    (desktop.miniPlayerY ?: (screen.y + screen.height - MINI_PLAYER_HEIGHT.value.toInt() - 24)).dp,
                ),
                width = MINI_PLAYER_WIDTH,
                height = MINI_PLAYER_HEIGHT,
            )
            Window(
                onCloseRequest = open,
                state = miniState,
                title = "Noctorium",
                icon = remember(iconStyle) { BitmapPainter(AppIcon.image(64, iconStyle).toComposeImageBitmap()) },
                alwaysOnTop = true,
            ) {
                window.minimumSize = Dimension(300, 130)
                DisposableEffect(window) {
                    onDispose { appState.updateDesktop { copy(miniPlayerX = window.x, miniPlayerY = window.y) } }
                }
                NoctoriumLook(appState) { MiniPlayer(appState, expand = open) }
            }
        }

        // The quick search's own window, for its global shortcut from another program: small, always on top,
        // with no frame of its own -- the bar is the window -- a fifth of the way down the screen.
        if (quickWindow) {
            val screen = remember { java.awt.Toolkit.getDefaultToolkit().screenSize }
            val quickState = rememberWindowState(
                position = WindowPosition(((screen.width - QUICK_WINDOW_WIDTH) / 2).dp, (screen.height / 5).dp),
                width = QUICK_WINDOW_WIDTH.dp,
                height = QUICK_WINDOW_HEIGHT.dp,
            )
            Window(
                onCloseRequest = { closeQuickWindow(QuickExit.CLOSED) },
                state = quickState,
                title = t("Noctorium quick search"),
                icon = remember(iconStyle) { BitmapPainter(AppIcon.image(64, iconStyle).toComposeImageBitmap()) },
                undecorated = true,
                transparent = true,
                resizable = false,
                alwaysOnTop = true,
            ) {
                // In front and with the keyboard, and left on top: raise() would take the always-on-top away again.
                LaunchedEffect(window) {
                    window.toFront()
                    giveKeyboard(window)
                }
                // Clicking anywhere else puts it away, as a launcher's bar does.
                DisposableEffect(window) {
                    val leaving = object : java.awt.event.WindowAdapter() {
                        override fun windowDeactivated(event: java.awt.event.WindowEvent?) {
                            if (quickWindow) closeQuickWindow(QuickExit.CLOSED)
                        }
                    }
                    window.addWindowListener(leaving)
                    onDispose { window.removeWindowListener(leaving) }
                }
                NoctoriumLook(appState) { QuickSearchWindowContent(appState, closeQuickWindow) }
            }
        }
    }
    }
}

/** The quick search window's size: the bar, its seven results and its footer, with room for the shadow. */
private const val QUICK_WINDOW_WIDTH = 700
private const val QUICK_WINDOW_HEIGHT = 540

/**
 * Brings the window in front of whatever is covering it.
 *
 * Windows does not let a program that is not in front take the front by asking, and flashes its taskbar
 * button instead -- right for a program interrupting somebody, wrong for one they have just clicked on.
 * Being briefly always-on-top is the accepted way round it: the window comes up over the others, and then
 * goes back to being an ordinary window.
 */
private fun raise(window: java.awt.Window) {
    (window as? Frame)?.let { frame ->
        if (frame.extendedState and Frame.ICONIFIED != 0) frame.extendedState = frame.extendedState and Frame.ICONIFIED.inv()
    }
    window.isAlwaysOnTop = true
    window.toFront()
    giveKeyboard(window)
    window.isAlwaysOnTop = false
}

/**
 * Whether Noctorium is the window being looked at: its own window is the active one, or a window of its own
 * is -- a sign-in window opened from it still counts as looking at Noctorium.
 */
private fun isInFront(window: java.awt.Window?): Boolean {
    if (window == null) return false
    val active = KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow ?: return false
    return generateSequence(active) { it.owner }.any { it === window }
}
