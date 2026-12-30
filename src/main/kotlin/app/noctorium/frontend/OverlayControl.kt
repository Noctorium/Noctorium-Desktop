package app.noctorium.frontend

import app.noctorium.language.t
import app.noctorium.settings.AppDirectories
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path

/**
 * Everything about Noctorium Overlay's look and behaviour, kept in overlay.json beside the front-ends. The overlay
 * reads the same file (its path is in [OverlayControl.SETTINGS]) and follows every change while it runs; it writes
 * back only [x], [y] and its screen, after being moved, and [pinned]. The names are the overlay's too (Noctorium-Overlay/src/settings.rs).
 */
/** The full-screen layer's panels, by the overlay's names (Noctorium-Overlay/src/settings.rs PANELS). */
val OVERLAY_PANELS get() = listOf("nowPlaying" to t("Now playing"), "queue" to t("Queue"), "search" to t("Search"), "lyrics" to t("Lyrics"), "library" to t("Library"))

@Serializable
data class OverlaySettings(
    val enabled: Boolean = false,
    /** The anti-cheat warning was confirmed once. */
    val warned: Boolean = false,
    val preset: String = "card",
    /** card, pill or minimal: how the parts are laid out. */
    val layout: String = "card",
    /** always, playing, change (for [showSeconds] after a song starts) or hotkey (only while the controls are up). */
    val show: String = "always",
    val showSeconds: Int = 6,
    /** topLeft, topRight, bottomLeft, bottomRight, topCenter, bottomCenter, or custom ([x], [y]). */
    val corner: String = "topLeft",
    val offsetX: Int = 24,
    val offsetY: Int = 24,
    val x: Int = 24,
    val y: Int = 24,
    /** The overlay takes clicks and can be dragged; its place is written back as [x], [y]. */
    val moving: Boolean = false,
    /** Which screen, counted from the main one (0). */
    val screen: Int = 0,
    /** The screen by its name, one of [OverlayControl.screens]; blank is the one [screen] counts to. */
    val screenName: String = "",
    val scale: Int = 100,
    val width: Int = 340,
    val queueRows: Int = 8,
    val followTheme: Boolean = true,
    val background: String = "#0E0E16",
    val text: String = "#FFFFFF",
    val accent: String = "#8B5CF6",
    /** Noctorium's own colours, written by the app while [followTheme] is on. */
    val themeBackground: String = "#0E0E16",
    val themeText: String = "#FFFFFF",
    val themeAccent: String = "#8B5CF6",
    val opacity: Int = 88,
    val cornerRadius: Int = 12,
    val borderWidth: Int = 0,
    val glow: Boolean = false,
    val shadow: Boolean = true,
    val fontSize: Int = 14,
    val boldTitle: Boolean = true,
    val coverSize: Int = 56,
    val showCover: Boolean = true,
    val showArtist: Boolean = true,
    val showProgress: Boolean = true,
    val showTimes: Boolean = true,
    val showUpNext: Boolean = false,
    val showLike: Boolean = true,
    val showNotices: Boolean = true,
    val showBars: Boolean = false,
    val showHint: Boolean = true,
    /** Percent of the normal speed for fades and slides; 0 is none. */
    val motion: Int = 100,
    /** global-hotkey's own names ("alt+shift+KeyN"); blank is none. */
    val hotkeyControls: String = "alt+shift+KeyN",
    val hotkeyPlayPause: String = "",
    val hotkeyNext: String = "",
    val hotkeyPrevious: String = "",
    val hotkeyLike: String = "",
    val hotkeyVolumeUp: String = "",
    val hotkeyVolumeDown: String = "",
    /** The full-screen layer over a borderless game: its hotkey, how dark the game goes behind it (percent), its panels. */
    val hotkeyFullScreen: String = "alt+shift+KeyO",
    val fullDim: Int = 55,
    val fullPanels: List<String> = OVERLAY_PANELS.map { it.first },
    /** Panels left over the game once the layer closes, written by the overlay itself. */
    val pinned: List<String> = emptyList(),
) {
    /** On this screen, by its place in [OverlayControl.screens]. A place it was dragged to is on another one, so it goes to a corner. */
    fun onScreen(index: Int, name: String): OverlaySettings =
        copy(screen = index, screenName = name, corner = if (corner == "custom") "topLeft" else corner)

    /** One of [PRESETS] applied over these, keeping where it is, when it shows and the hotkeys. */
    fun withPreset(name: String): OverlaySettings = when (name) {
        "pill" -> copy(layout = "pill", cornerRadius = 999, coverSize = 28, showProgress = false, showTimes = false, showUpNext = false, borderWidth = 0, glow = false, width = 420)
        "minimal" -> copy(layout = "minimal", opacity = 0, shadow = true, showCover = false, showProgress = false, showTimes = false, showLike = false, borderWidth = 0, glow = false)
        "neon" -> copy(layout = "card", opacity = 80, cornerRadius = 16, borderWidth = 2, glow = true, showBars = true, coverSize = 56)
        "bigcover" -> copy(layout = "card", coverSize = 120, width = 380, showProgress = true, showTimes = true, borderWidth = 0, glow = false)
        else -> copy(layout = "card", opacity = 88, cornerRadius = 12, borderWidth = 0, glow = false, coverSize = 56, width = 340, showCover = true, showProgress = true, showTimes = true)
    }.copy(preset = name)

    companion object {
        val PRESETS get() = listOf("card" to t("Card"), "pill" to t("Pill"), "minimal" to t("Minimal"), "neon" to t("Neon"), "bigcover" to t("Big cover"))
    }
}

/** A screen the overlay can be on, as the overlay found it. */
@Serializable
data class OverlayScreen(val name: String, val main: Boolean = false, val width: Int = 0, val height: Int = 0)

/**
 * Settings › Noctorium Overlay: on or off, and how it looks. On, it is downloaded if need be, started beside this
 * window -- whatever front-end is open -- and started again with Noctorium; a crash restarts it a few times.
 */
class OverlayControl(
    private val frontEnds: FrontEnds,
    private val file: Path? = AppDirectories.resolve("overlay.json"),
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }
    private val mutableSettings = MutableStateFlow(read())
    val settings: StateFlow<OverlaySettings> = mutableSettings.asStateFlow()
    private val mutableRunning = MutableStateFlow(false)
    val running: StateFlow<Boolean> = mutableRunning.asStateFlow()

    private val mutableScreens = MutableStateFlow(screensBeside(file))
    /** The screens there are, the main one first, as the overlay last wrote them beside its settings; none before it ran. */
    val screens: StateFlow<List<OverlayScreen>> = mutableScreens.asStateFlow()

    private var process: Process? = null
    private var restarts = 0

    private fun read(): OverlaySettings =
        file?.takeIf(Files::isRegularFile)?.let { runCatching { json.decodeFromString<OverlaySettings>(Files.readString(it)) }.getOrNull() }
            ?: OverlaySettings()

    /** Changes the settings, over what is in the file now (the overlay may have written where it was moved to). */
    @Synchronized
    fun update(change: (OverlaySettings) -> OverlaySettings) {
        val next = change(read())
        mutableSettings.value = next
        file?.let { runCatching { Files.createDirectories(it.parent); Files.writeString(it, json.encodeToString(OverlaySettings.serializer(), next)) } }
    }

    /** Picks up what the overlay wrote itself, such as where it was dragged to. */
    fun reload() {
        mutableSettings.value = read()
        mutableScreens.value = screensBeside(file)
    }

    /** Noctorium's colours, kept in the file while the overlay follows the theme. */
    fun theme(background: String, text: String, accent: String) {
        val now = mutableSettings.value
        if (now.themeBackground != background || now.themeText != text || now.themeAccent != accent) {
            update { it.copy(themeBackground = background, themeText = text, themeAccent = accent) }
        }
    }

    /** Null once done; otherwise what went wrong, and it is left off. */
    suspend fun turn(on: Boolean): String? {
        if (!on) {
            update { it.copy(enabled = false, moving = false) }
            stop()
            return null
        }
        if (frontEnds.status.value[FrontEnd.OVERLAY] !in setOf(FrontEndStatus.Ready, FrontEndStatus.Open)) {
            frontEnds.download(FrontEnd.OVERLAY)?.let { return it }
        }
        update { it.copy(enabled = true, warned = true) }
        restarts = 0
        return start()
    }

    /** At Noctorium's start: the overlay comes back if it was on. */
    fun startIfEnabled() {
        if (settings.value.enabled) start()
    }

    @Synchronized
    private fun start(): String? {
        if (process?.isAlive == true) return null
        val launched = frontEnds.launch(FrontEnd.OVERLAY, file?.let { mapOf(SETTINGS to it.toString()) }.orEmpty())
        val started = launched.getOrElse { return it.message }
        process = started
        mutableRunning.value = true
        started.onExit().thenRun {
            mutableRunning.value = false
            if (process !== started) return@thenRun
            // Closed from its own ✕: off. Crashed: started again, a few times, while it is still meant to be on.
            if (started.exitValue() == 0) {
                process = null
                update { it.copy(enabled = false, moving = false) }
            } else if (settings.value.enabled && restarts < MAX_RESTARTS) {
                restarts++
                Thread.sleep(1_000)
                start()
            }
        }
        return null
    }

    @Synchronized
    fun stop() {
        val running = process
        process = null
        running?.let { it.descendants().forEach(ProcessHandle::destroy); it.destroy() }
        mutableRunning.value = false
    }

    companion object {
        /** Where the overlay finds overlay.json. */
        const val SETTINGS = "NOCTORIUM_OVERLAY_SETTINGS"
        private const val MAX_RESTARTS = 3

        internal fun screensBeside(settings: Path?): List<OverlayScreen> =
            settings?.resolveSibling("overlay-screens.json")?.takeIf(Files::isRegularFile)
                ?.let { runCatching { Json { ignoreUnknownKeys = true }.decodeFromString<List<OverlayScreen>>(Files.readString(it)) }.getOrNull() }.orEmpty()
    }
}
