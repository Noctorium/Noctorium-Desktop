package app.noctorium.frontend

import app.noctorium.core.AppState
import app.noctorium.net.Http
import app.noctorium.settings.AppDirectories
import app.noctorium.update.AppVersion
import app.noctorium.update.ReleaseFile
import app.noctorium.update.UpdateChecker
import app.noctorium.update.UpdateDownloader
import app.noctorium.web.DesktopSessions
import app.noctorium.web.SwitchingEngine
import app.noctorium.web.WebHost
import app.noctorium.web.WebNotice
import app.noctorium.web.WebPlayer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipInputStream

/** Another look for Noctorium, downloaded from Settings › Front end and drawn over this app's own engine. */
enum class FrontEnd(
    val id: String,
    val title: String,
    val description: String,
    private val systems: Set<String>? = null,
    /** Shown beside this app's window, which stays, rather than in its place. */
    val besideWindow: Boolean = false,
    /** Confirmed, full-screen, before it is downloaded. */
    val warning: String? = null,
) {
    ELECTRON("electron", "Electron", "The web player in a window of its own, with its own tray and media keys."),
    TAURI("tauri", "Tauri", "Noctorium's screens written in Rust, in the system's own web view: small and quick to open."),
    GTK("gtk", "GTK", "Noctorium's screens in native GTK 4, in a GNOME-style window.", setOf("linux")),
    WINUI("winui", "WinUI 3", "Noctorium's screens in native WinUI 3, in a Windows 11 window with Mica.", setOf("windows")),
    RUST("rust", "Noctorium Rust", "Noctorium's screens in Rust, drawn with egui."),
    OVERLAY(
        "overlay", "Noctorium Overlay",
        "Now playing, the controls and the queue over windowed and borderless games (not exclusive fullscreen). Alt+Shift+N brings up the controls. This window stays open.",
        besideWindow = true,
        warning = "Warning: games with anti-cheat may ban you for using an overlay. Noctorium is not responsible for bans. Use at your own risk.",
    ),
    ;

    fun availableOn(system: String): Boolean = systems == null || system in systems
}

/** Where a front-end stands on this computer. */
sealed interface FrontEndStatus {
    data object Absent : FrontEndStatus
    data class Downloading(val fraction: Float) : FrontEndStatus
    data object Ready : FrontEndStatus
    data object Open : FrontEndStatus
    data class Failed(val message: String) : FrontEndStatus
}

/** What Noctorium does at start about the front-end chosen to open with it (Settings › Front end). */
sealed interface StartWith {
    /** Noctorium's own window, as always. */
    data object Window : StartWith
    /** The front-end, in place of Noctorium's window, which starts hidden. */
    data class Open(val frontEnd: FrontEnd) : StartWith
    /** Noctorium's own window, saying why the chosen front-end did not open. */
    data class WindowWithNotice(val notice: String) : StartWith
}

/** When the front-end Noctorium opened in place of its window closes: into the tray, or Noctorium quits too. */
enum class AfterFrontEnd { TRAY, QUIT }

fun startWith(chosen: FrontEnd?, installed: Boolean): StartWith = when {
    chosen == null -> StartWith.Window
    !installed -> StartWith.WindowWithNotice("${chosen.title} is set to open with Noctorium, but it is not downloaded. Download it again in Settings › Front end.")
    else -> StartWith.Open(chosen)
}

/** Follows Noctorium's own close-to-tray setting, where there is a tray to close into. */
fun afterFrontEnd(closeToTray: Boolean, trayExists: Boolean): AfterFrontEnd =
    if (closeToTray && trayExists) AfterFrontEnd.TRAY else AfterFrontEnd.QUIT

/**
 * The front-ends: downloaded from noctorium-frontend-builds' release for this Noctorium's version, kept in its folder, and opened with the address of
 * the web player this app serves on this computer, so they show and drive this very app -- its queue, its
 * sign-ins, its player. While one is open the main window waits in the tray (see [open]); it comes back when the
 * front-end closes.
 */
class FrontEnds(
    private val state: AppState,
    private val engine: SwitchingEngine,
    private val backend: app.noctorium.playback.YtDlpService,
    private val folder: Path? = AppDirectories.resolve("frontends"),
    val platform: String = hostPlatform(),
    private val version: () -> String = { AppVersion.name },
    private val http: Http = Http(),
) {
    private val mutableStatus = MutableStateFlow(FrontEnd.entries.associateWith { if (installed(it)) FrontEndStatus.Ready else FrontEndStatus.Absent })
    val status: StateFlow<Map<FrontEnd, FrontEndStatus>> = mutableStatus.asStateFlow()

    /** The front-end open now, if any: the main window hides while it is set, unless it is [FrontEnd.besideWindow]. */
    private val mutableOpen = MutableStateFlow<FrontEnd?>(null)
    val open: StateFlow<FrontEnd?> = mutableOpen.asStateFlow()

    // Kept beside the front-ends rather than in DesktopPreferences, which lives in Noctorium-Base.
    private val chosenFile: Path? get() = folder?.resolve(CHOSEN_FILE)

    /** The front-end Noctorium opens in place of its own window at start; null for its own window. */
    private val mutableChosen = MutableStateFlow(
        chosenFile?.takeIf(Files::isRegularFile)?.let { file -> runCatching { Files.readString(file).trim() }.getOrNull() }
            ?.let { id -> available.firstOrNull { it.id == id } },
    )
    val chosen: StateFlow<FrontEnd?> = mutableChosen.asStateFlow()

    fun choose(frontEnd: FrontEnd?) {
        mutableChosen.value = frontEnd
        chosenFile?.let { file ->
            runCatching {
                if (frontEnd == null) Files.deleteIfExists(file) else { Files.createDirectories(file.parent); Files.writeString(file, frontEnd.id) }
            }
        }
    }

    /** A front-end asking for Noctorium's own window, at a page (a Destination's name) or as it was: see WebHost.showWindow. */
    private val mutableShowWindow = MutableSharedFlow<String?>(extraBufferCapacity = 4)
    val showWindowRequests: SharedFlow<String?> = mutableShowWindow.asSharedFlow()

    internal val server by lazy {
        WebPlayer(state, object : WebHost {
            override val backend = this@FrontEnds.backend
            override val version get() = this@FrontEnds.version()
            // This is the desktop app: there is no other one to copy sign-ins from.
            override val desktopSignIn = DesktopSessions { null }
            override val desktopApp = true
            // Links and copies are already done by this app's own bridge.
            override fun watchNotices(listener: (WebNotice) -> Unit) = Unit
            override suspend fun checkForUpdates(say: (String, Boolean) -> Unit) = state.checkForUpdates()
            override fun showWindow(page: String?) = mutableShowWindow.tryEmit(page)
        }, engine)
    }

    /** The window front-ends for this computer; the overlay has its own page (see OverlayControl). */
    val available: List<FrontEnd> get() = FrontEnd.entries.filter { it != FrontEnd.OVERLAY && it.availableOn(platform.substringBefore('-')) }

    fun zipName(frontEnd: FrontEnd): String = "noctorium-frontend-${frontEnd.id}-$platform.zip"

    private fun home(frontEnd: FrontEnd): Path? = folder?.resolve(frontEnd.id)

    /** Downloaded, and for this version: a front-end from an older Noctorium may not speak to this one. */
    fun installed(frontEnd: FrontEnd): Boolean =
        home(frontEnd)?.resolve(VERSION_FILE)?.let { Files.isRegularFile(it) && Files.readString(it).trim() == version() } == true

    private fun set(frontEnd: FrontEnd, status: FrontEndStatus) = mutableStatus.update { it + (frontEnd to status) }

    /** Fetches [frontEnd] from this version's release of [BUILDS_REPOSITORY], checks it against the release's checksums, and unpacks it. */
    suspend fun download(frontEnd: FrontEnd): String? = withContext(Dispatchers.IO) {
        val target = home(frontEnd) ?: return@withContext fail(frontEnd, "There is nowhere to keep it on this computer.")
        if (mutableOpen.value == frontEnd) return@withContext "Close ${frontEnd.title} first, then download it again."
        set(frontEnd, FrontEndStatus.Downloading(0f))
        val tag = "v${version()}"
        val reply = http.send(
            "https://api.github.com/repos/$BUILDS_REPOSITORY/releases/tags/$tag",
            headers = mapOf("Accept" to "application/vnd.github+json"),
            timeoutSeconds = 15,
        )
        if (!reply.ok) return@withContext fail(frontEnd, if (reply.status == 404) "Release $tag is not on GitHub." else "GitHub answered ${reply.status}.")
        val assets = runCatching {
            Json.parseToJsonElement(reply.body).jsonObject["assets"]!!.jsonArray.map { it.jsonObject }.map {
                ReleaseFile(it["name"]!!.jsonPrimitive.content, it["browser_download_url"]!!.jsonPrimitive.content, it["size"]!!.jsonPrimitive.long)
            }
        }.getOrNull() ?: return@withContext fail(frontEnd, "GitHub sent something unexpected.")
        val file = assets.firstOrNull { it.name == zipName(frontEnd) }
            ?: return@withContext fail(frontEnd, "${frontEnd.title} is not in release $tag for this computer.")
        val sums = assets.firstOrNull { it.name.equals(UpdateChecker.CHECKSUM_FILE, ignoreCase = true) }
            ?.let { http.send(it.url, timeoutSeconds = 15) }?.takeIf { it.ok }?.body
        val sha = sums?.let { UpdateChecker.parseChecksums(it)[file.name] }
        val zip = target.resolveSibling("${frontEnd.id}.zip")
        Files.createDirectories(target.parent)
        when (val outcome = UpdateDownloader().fetch(file, sha, zip) { set(frontEnd, FrontEndStatus.Downloading(it)) }) {
            is UpdateDownloader.Outcome.Failed -> return@withContext fail(frontEnd, outcome.message)
            is UpdateDownloader.Outcome.Ready -> runCatching {
                remove(frontEnd)
                unzip(outcome.file, target)
                Files.writeString(target.resolve(VERSION_FILE), version())
            }.onFailure { return@withContext fail(frontEnd, "Could not unpack it: ${it.message}") }
        }
        runCatching { Files.deleteIfExists(zip) }
        set(frontEnd, FrontEndStatus.Ready)
        null
    }

    private fun fail(frontEnd: FrontEnd, message: String): String {
        set(frontEnd, FrontEndStatus.Failed(message))
        return message
    }

    /**
     * Opens [frontEnd] on this app's web player, served on this computer only. The main window hides while it is
     * open ([open]) and comes back when it closes. Null once it is open; otherwise what went wrong.
     */
    fun open(frontEnd: FrontEnd): String? {
        if (mutableOpen.value != null) return "${mutableOpen.value!!.title} is open already."
        val process = launch(frontEnd).getOrElse { return it.message }
        mutableOpen.value = frontEnd
        set(frontEnd, FrontEndStatus.Open)
        process.onExit().thenRun {
            mutableOpen.value = null
            set(frontEnd, if (installed(frontEnd)) FrontEndStatus.Ready else FrontEndStatus.Absent)
        }
        return null
    }

    /** Starts [frontEnd]'s program with the web player's address, and [extra] beside it in its environment. */
    internal fun launch(frontEnd: FrontEnd, extra: Map<String, String> = emptyMap()): Result<Process> {
        fun no(message: String) = Result.failure<Process>(IllegalStateException(message))
        val home = home(frontEnd)?.takeIf { installed(frontEnd) } ?: return no("Download ${frontEnd.title} first.")
        val run = runCatching { Json.parseToJsonElement(Files.readString(home.resolve(MANIFEST))).jsonObject["run"]!!.jsonPrimitive.content }
            .getOrNull() ?: return no("${frontEnd.title} says nothing about how to start it. Download it again.")
        val program = home.resolve(run).normalize().takeIf { it.startsWith(home) && Files.exists(it) }
            ?: return no("${frontEnd.title} is missing its program. Download it again.")
        if (server.localAddress == null) server.start(preferredPort = PORT, network = false)?.let { return no(it) }
        val address = server.localAddress ?: return no("The web player did not start.")
        val environment = extra + (ADDRESS to address)
        val command = if (program.toString().endsWith(".app")) {
            // A Mac app is opened by the system, which passes the environment on with --env and waits for it to quit.
            listOf("/usr/bin/open", "-W", "-n") + environment.flatMap { (name, value) -> listOf("--env", "$name=$value") } + program.toString()
        } else {
            listOf(program.toString())
        }
        return runCatching { ProcessBuilder(command).directory(home.toFile()).also { it.environment().putAll(environment) }.start() }
            .recoverCatching { throw IllegalStateException("${frontEnd.title} would not start: ${it.message}") }
    }

    /** Deletes [frontEnd]'s folder; null once gone, or why not. */
    fun remove(frontEnd: FrontEnd): String? {
        // An open one's program and libraries are locked: deleting around them leaves a folder that crashes at start.
        if (mutableOpen.value == frontEnd) return "Close ${frontEnd.title} first."
        home(frontEnd)?.takeIf(Files::isDirectory)?.let { dir ->
            Files.walk(dir).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach { runCatching { Files.delete(it) } } }
        }
        set(frontEnd, FrontEndStatus.Absent)
        return null
    }

    fun close() {
        server.stop()
    }

    companion object {
        /** What a front-end reads to find the web player it shows. */
        const val ADDRESS = "NOCTORIUM_ADDRESS"
        /** In each front-end's zip: `{"run": "<its program, relative to the zip's root>"}`. */
        const val MANIFEST = "frontend.json"
        /** Where the front-ends' zips are published, one release per Noctorium version (built from noctorium-frontends). */
        const val BUILDS_REPOSITORY = "Noctorium/noctorium-frontend-builds"
        private const val VERSION_FILE = "noctorium-version.txt"
        private const val CHOSEN_FILE = "open-with-noctorium.txt"
        /** Away from `noctorium web`'s 7300, so the terminal player can serve at the same time. */
        internal const val PORT = 7320

        fun hostPlatform(): String {
            val os = System.getProperty("os.name").lowercase()
            val system = when {
                os.startsWith("windows") -> "windows"
                os.startsWith("mac") -> "macos"
                else -> "linux"
            }
            val arch = System.getProperty("os.arch").lowercase().let { if (it == "aarch64" || it.startsWith("arm")) "arm64" else "x64" }
            return "$system-$arch"
        }

        /** Unpacks [zip] into [into], refusing any entry that would land outside it. */
        internal fun unzip(zip: Path, into: Path, mac: Boolean = System.getProperty("os.name").startsWith("Mac")) {
            Files.createDirectories(into)
            val root = into.toAbsolutePath().normalize()
            ZipInputStream(Files.newInputStream(zip)).use { stream ->
                while (true) {
                    val entry = stream.nextEntry ?: break
                    val target = root.resolve(entry.name).normalize()
                    require(target.startsWith(root)) { "${entry.name} would land outside the front-end's folder" }
                    if (mac) {
                        continue
                    } else if (entry.isDirectory) {
                        Files.createDirectories(target)
                    } else {
                        Files.createDirectories(target.parent)
                        Files.copy(stream, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
                        // shortcut: a zip keeps no Unix permissions, so every file is made runnable off Windows;
                        // upgrade by shipping tar.gz for Linux and the Mac if that is ever too broad.
                        if (!System.getProperty("os.name").startsWith("Windows")) target.toFile().setExecutable(true)
                    }
                }
            }
            // On a Mac, with the names checked above, ditto unpacks it: it keeps an .app whole, with the links
            // inside an Electron app's frameworks that the reader above would write out as plain files.
            if (mac) {
                val ditto = ProcessBuilder("ditto", "-x", "-k", zip.toString(), root.toString()).redirectErrorStream(true).start()
                val said = ditto.inputStream.readAllBytes().decodeToString()
                check(ditto.waitFor() == 0) { "ditto could not unpack it: $said" }
            }
        }
    }
}
