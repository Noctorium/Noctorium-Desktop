package app.noctorium.frontend

import app.noctorium.language.t
import app.noctorium.core.AppState
import app.noctorium.net.Http
import app.noctorium.settings.AppDirectories
import app.noctorium.update.AppVersion
import app.noctorium.update.ReleaseFile
import app.noctorium.update.UpdateChecker
import app.noctorium.update.UpdateClock
import app.noctorium.update.UpdateDownloader
import app.noctorium.update.Version
import app.noctorium.web.DesktopSessions
import app.noctorium.web.SwitchingEngine
import app.noctorium.web.WebHost
import app.noctorium.web.WebNotice
import app.noctorium.web.WebPlayer
import app.noctorium.web.WIRE_VERSION
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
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
    title: String,
    description: String,
    private val systems: Set<String>? = null,
    /** Shown beside this app's window, which stays, rather than in its place. */
    val besideWindow: Boolean = false,
    /** Confirmed, full-screen, before it is downloaded. */
    val warning: String? = null,
    /** Where its releases are, each for the wire it speaks (WIRE.md). */
    val repository: String = "Noctorium/noctorium-frontends",
) {
    ELECTRON("electron", "Electron", "The web player in a window of its own, with its own tray and media keys."),
    TAURI("tauri", "Tauri", "Noctorium's screens written in Rust, in the system's own web view: small and quick to open."),
    GTK("gtk", "GTK", "Noctorium's screens in native GTK 4, in a GNOME-style window.", setOf("linux")),
    WINUI("winui", "WinUI 3", "Noctorium's screens in native WinUI 3, in a Windows 11 window with Mica.", setOf("windows")),
    RUST("rust", "Noctorium Rust", "Noctorium's screens in Rust, drawn with egui."),
    SLINT("slint", "Noctorium Slint", "Noctorium's screens in Rust, drawn with Slint."),
    OVERLAY(
        "overlay", "Noctorium Overlay",
        "Now playing, the controls and the queue over windowed and borderless games (not exclusive fullscreen). Alt+Shift+N brings up the controls. This window stays open.",
        besideWindow = true,
        warning = "Warning: games with anti-cheat may ban you for using an overlay. Noctorium is not responsible for bans. Use at your own risk.",
        repository = "Noctorium/Noctorium-Overlay",
    ),
    ;

    private val titleInEnglish = title
    val title: String get() = t(titleInEnglish)
    private val descriptionInEnglish = description
    val description: String get() = t(descriptionInEnglish)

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

/** Which version of a front-end is here, which waits for it to close, and which newer one is out. */
data class FrontEndVersions(
    val installed: Version? = null,
    val waiting: Version? = null,
    val available: Version? = null,
    /** How far the download of a newer one is, from 0 to 1. */
    val updating: Float? = null,
)

/** What Noctorium does at start about the front-end chosen to open with it (Settings › Front end). */
sealed interface StartWith {
    /** Noctorium's own window, as always. */
    data object Window : StartWith
    /** The front-end, in place of Noctorium's window, which starts hidden. */
    data class Open(val frontEnd: FrontEnd) : StartWith
    /** Noctorium's own window, saying why the chosen front-end did not open. */
    data class WindowWithNotice(val notice: String) : StartWith
}

/** When the front-end Noctorium opened in place of its window closes: into the tray, or Noctorium quits too. One that never got going leaves Noctorium's own window. */
enum class AfterFrontEnd { TRAY, QUIT, WINDOW }

fun startWith(chosen: FrontEnd?, installed: Boolean): StartWith = when {
    chosen == null -> StartWith.Window
    !installed -> StartWith.WindowWithNotice(t("{0} is set to open with Noctorium, but it is not downloaded. Download it again in Settings › Front end.", chosen.title))
    else -> StartWith.Open(chosen)
}

/** Follows Noctorium's own close-to-tray setting, where there is a tray to close into. */
fun afterFrontEnd(closeToTray: Boolean, trayExists: Boolean, failed: Boolean = false): AfterFrontEnd = when {
    failed -> AfterFrontEnd.WINDOW
    closeToTray && trayExists -> AfterFrontEnd.TRAY
    else -> AfterFrontEnd.QUIT
}

/** Whether a front-end that ended with [exitCode] after [seconds] could not start, rather than was closed. */
fun failedToStart(exitCode: Int, seconds: Long): Boolean = exitCode != 0 && seconds < 15

/**
 * The front-ends: downloaded from their own releases, kept in its folder and up to date there, and opened with the address of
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
    /** Overridden only by tests, which need somewhere other than GitHub to answer. */
    private val apiBase: String = UpdateChecker.DEFAULT_API_BASE,
    private val clock: UpdateClock = UpdateClock(),
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutableStatus = MutableStateFlow(FrontEnd.entries.associateWith { if (installed(it)) FrontEndStatus.Ready else FrontEndStatus.Absent })
    val status: StateFlow<Map<FrontEnd, FrontEndStatus>> = mutableStatus.asStateFlow()

    private val mutableVersions = MutableStateFlow(FrontEnd.entries.associateWith { FrontEndVersions(versionIn(home(it)), versionIn(waiting(it))) })
    val versions: StateFlow<Map<FrontEnd, FrontEndVersions>> = mutableVersions.asStateFlow()

    /** Newer versions are fetched by themselves. Kept beside the front-ends, as [chosenFile] is; on unless switched off. */
    private val mutableKeepUpdated = MutableStateFlow(folder?.resolve(UPDATES_FILE)?.let(Files::exists) != true)
    val keepUpdated: StateFlow<Boolean> = mutableKeepUpdated.asStateFlow()

    /** One download at a time: each clears away what another left half done beside it. */
    private val downloading = Mutex()

    /** Held while a front-end's folder is moved or its program started, so neither happens under the other. */
    private val places = Any()
    private val running = java.util.concurrent.ConcurrentHashMap<FrontEnd, Process>()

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

    /** Downloaded, and able to talk to this Noctorium: see [WIRE_VERSION]. */
    fun installed(frontEnd: FrontEnd): Boolean = home(frontEnd)?.let(::wireOf) == WIRE_VERSION

    /** The wire a front-end in [dir] speaks. Those from before 1.0.0 do not say, and all speak the first. */
    private fun wireOf(dir: Path): Int? = when {
        !Files.isRegularFile(dir.resolve(VERSION_FILE)) -> null
        !Files.isRegularFile(dir.resolve(WIRE_FILE)) -> 1
        else -> runCatching { Files.readString(dir.resolve(WIRE_FILE)).trim().toInt() }.getOrNull()
    }

    private fun versionIn(dir: Path?): Version? =
        dir?.resolve(VERSION_FILE)?.takeIf(Files::isRegularFile)?.let { runCatching { Version.parse(Files.readString(it).trim()) }.getOrNull() }
    private fun set(frontEnd: FrontEnd, status: FrontEndStatus) = mutableStatus.update { it + (frontEnd to status) }

    // --- Downloads and updates ---

    /** A release of a front-end's repository that speaks this Noctorium's wire. */
    private class Release(val version: Version, val files: List<ReleaseFile>)

    /** The newest release of [repository] that says it speaks this Noctorium's wire, or why there is none. */
    private suspend fun newest(repository: String): Result<Release> {
        fun no(message: String) = Result.failure<Release>(IllegalStateException(message))
        val reply = http.send("$apiBase/repos/$repository/releases?per_page=30", headers = mapOf("Accept" to "application/vnd.github+json"), timeoutSeconds = 15)
        if (reply.status == Http.UNREACHABLE) return no(t("Could not reach GitHub."))
        if (!reply.ok) return no(t("GitHub answered {0}.", reply.status))
        val releases = runCatching {
            Json.parseToJsonElement(reply.body).jsonArray.map { it.jsonObject }
                .filterNot { it["draft"]!!.jsonPrimitive.boolean || it["prerelease"]!!.jsonPrimitive.boolean }
                .mapNotNull { release ->
                    val files = release["assets"]!!.jsonArray.map { it.jsonObject }.map {
                        ReleaseFile(it["name"]!!.jsonPrimitive.content, it["browser_download_url"]!!.jsonPrimitive.content, it["size"]!!.jsonPrimitive.long)
                    }
                    Version.parse(release["tag_name"]!!.jsonPrimitive.content)?.let { Release(it, files) }
                }
        }.getOrNull() ?: return no(t("GitHub sent something unexpected."))
        return releases.filter { release -> release.files.any { it.name == "wire-$WIRE_VERSION" } }.maxByOrNull { it.version }
            ?.let { Result.success(it) } ?: no(t("There is none for this version of Noctorium yet."))
    }

    /**
     * Downloads [frontEnd], or its newest version over the one that is here, which works until the new one is whole.
     * Null once done; otherwise what went wrong.
     */
    suspend fun download(frontEnd: FrontEnd): String? = withContext(Dispatchers.IO) {
        val release = newest(frontEnd.repository).getOrElse { return@withContext fail(frontEnd, it.message.orEmpty()) }
        fetch(frontEnd, release)
    }

    /** Fetches [frontEnd] from [release], checks it against the release's checksums, and puts it in place once it is not open. */
    private suspend fun fetch(frontEnd: FrontEnd, release: Release): String? = downloading.withLock {
        val target = home(frontEnd) ?: return fail(frontEnd, t("There is nowhere to keep it on this computer."))
        val file = release.files.firstOrNull { it.name == zipName(frontEnd) }
            ?: return fail(frontEnd, t("{0} {1} is not there for this computer.", frontEnd.title, release.version))
        progress(frontEnd, 0f)
        val sha = release.files.firstOrNull { it.name.equals(UpdateChecker.CHECKSUM_FILE, ignoreCase = true) }
            ?.let { http.send(it.url, timeoutSeconds = 15) }?.takeIf { it.ok }?.body
            ?.let { UpdateChecker.parseChecksums(it)[file.name] }
        val zip = target.resolveSibling("${frontEnd.id}.zip")
        // Under a name of its own until it is whole, so one half unpacked is never taken for a front-end.
        val unpacking = target.resolveSibling("${frontEnd.id}.unpacking")
        try {
            when (val outcome = UpdateDownloader().fetch(file, sha, zip) { progress(frontEnd, it) }) {
                is UpdateDownloader.Outcome.Failed -> return fail(frontEnd, outcome.message)
                is UpdateDownloader.Outcome.Ready -> runCatching {
                    delete(unpacking)
                    unzip(outcome.file, unpacking)
                    Files.writeString(unpacking.resolve(VERSION_FILE), release.version.toString())
                    Files.writeString(unpacking.resolve(WIRE_FILE), WIRE_VERSION.toString())
                    synchronized(places) {
                        delete(waiting(frontEnd)!!)
                        Files.move(unpacking, waiting(frontEnd)!!)
                    }
                }.onFailure { return fail(frontEnd, t("Could not unpack it: {0}", it.message)) }
            }
        } finally {
            progress(frontEnd, null)
            runCatching { Files.deleteIfExists(zip) }
        }
        putInPlace(frontEnd)
        null
    }

    /**
     * Swaps in a version of [frontEnd] that was downloaded and waits beside it, unless it is running. By renaming, with
     * the old one kept until the new one is there, so there is a whole front-end at every moment.
     */
    private fun putInPlace(frontEnd: FrontEnd) {
        val home = home(frontEnd) ?: return
        val next = waiting(frontEnd) ?: return
        val old = home.resolveSibling("${frontEnd.id}.old")
        synchronized(places) {
            if (running[frontEnd]?.isAlive != true) {
                // Noctorium stopped between the two renames below: the old one goes back first.
                if (!Files.exists(home) && Files.isDirectory(old)) runCatching { Files.move(old, home) }
                if (wireOf(next) == WIRE_VERSION) {
                    runCatching {
                        delete(old)
                        if (Files.exists(home)) Files.move(home, old)
                        Files.move(next, home)
                    }.onFailure {
                        // One still open from before Noctorium was started again: Windows will not move it. Next time.
                        if (!Files.exists(home) && Files.isDirectory(old)) runCatching { Files.move(old, home) }
                    }
                } else {
                    delete(next)
                }
                if (Files.exists(home)) delete(old)
            }
        }
        refresh(frontEnd)
    }

    private fun waiting(frontEnd: FrontEnd): Path? = folder?.resolve("${frontEnd.id}.next")

    /** Shows [frontEnd] as it is on the disk now. */
    private fun refresh(frontEnd: FrontEnd) {
        if (mutableOpen.value != frontEnd) set(frontEnd, if (installed(frontEnd)) FrontEndStatus.Ready else FrontEndStatus.Absent)
        val here = versionIn(home(frontEnd))
        update(frontEnd) { old -> old.copy(installed = here, waiting = versionIn(waiting(frontEnd)), available = old.available?.takeIf { here == null || it > here }) }
    }

    private fun update(frontEnd: FrontEnd, change: (FrontEndVersions) -> FrontEndVersions) =
        mutableVersions.update { it + (frontEnd to change(it[frontEnd] ?: FrontEndVersions())) }

    /** How far a download is: over what is here already, that stays open to use; null once it is over. */
    private fun progress(frontEnd: FrontEnd, fraction: Float?) {
        if (installed(frontEnd)) update(frontEnd) { it.copy(updating = fraction) }
        else if (fraction != null) set(frontEnd, FrontEndStatus.Downloading(fraction))
    }

    /** What went wrong, shown in place of one that is not here; one that is here goes on working. */
    private fun fail(frontEnd: FrontEnd, message: String): String {
        if (!installed(frontEnd)) set(frontEnd, FrontEndStatus.Failed(message))
        return message
    }

    fun keepUpdated(on: Boolean) {
        mutableKeepUpdated.value = on
        folder?.resolve(UPDATES_FILE)?.let { file ->
            runCatching { if (on) Files.deleteIfExists(file) else { Files.createDirectories(file.parent); Files.writeString(file, "off") } }
        }
    }

    /**
     * Looks for newer versions of what is downloaded, one request for each repository, and with [install] fetches
     * them. Null when every look got its answer; otherwise what went wrong.
     */
    suspend fun checkForUpdates(install: Boolean): String? = withContext(Dispatchers.IO) {
        var problem: String? = null
        val here = FrontEnd.entries.filter { it.availableOn(platform.substringBefore('-')) && installed(it) }
        for ((repository, frontEnds) in here.groupBy { it.repository }) {
            val found = newest(repository)
            val release = found.getOrNull()
            if (release == null) {
                problem = found.exceptionOrNull()?.message
                continue
            }
            for (frontEnd in frontEnds) {
                val mine = listOfNotNull(versionIn(home(frontEnd)), versionIn(waiting(frontEnd))).maxOrNull()
                val newer = release.version.takeIf { mine == null || it > mine }?.takeIf { release.files.any { file -> file.name == zipName(frontEnd) } }
                update(frontEnd) { it.copy(available = newer) }
                if (newer != null && install) fetch(frontEnd, release)?.let { problem = it }
            }
        }
        problem
    }

    /** At start: what was downloaded last time goes in, and from here on newer versions are looked for by themselves. */
    fun keepUpToDate() {
        FrontEnd.entries.forEach(::putInPlace)
        scope.launch {
            while (true) {
                if (keepUpdated.value && clock.due() && checkForUpdates(install = true) == null) clock.answered()
                delay(UpdateClock.LOOK_MS)
            }
        }
    }

    /** Whether the front-end that closed last had never started: see [failedToStart]. */
    @Volatile var lastFailed = false
        private set

    /**
     * Opens [frontEnd] on this app's web player, served on this computer only. The main window hides while it is
     * open ([open]) and comes back when it closes. Null once it is open; otherwise what went wrong.
     */
    fun open(frontEnd: FrontEnd): String? {
        if (mutableOpen.value != null) return t("{0} is open already.", mutableOpen.value!!.title)
        val process = launch(frontEnd).getOrElse { return it.message }
        mutableOpen.value = frontEnd
        set(frontEnd, FrontEndStatus.Open)
        val since = System.nanoTime()
        process.onExit().thenRun {
            lastFailed = failedToStart(process.exitValue(), (System.nanoTime() - since) / 1_000_000_000)
            mutableOpen.value = null
            // Not while an update goes in, from launch's own onExit: Windows moves no folder with a file open in it.
            synchronized(places) { refresh(frontEnd) }
        }
        return null
    }

    /** Starts [frontEnd]'s program with the web player's address, and [extra] beside it in its environment. */
    internal fun launch(frontEnd: FrontEnd, extra: Map<String, String> = emptyMap()): Result<Process> = synchronized(places) {
        fun no(message: String) = Result.failure<Process>(IllegalStateException(message))
        val home = home(frontEnd)?.takeIf { installed(frontEnd) } ?: return no(t("Download {0} first.", frontEnd.title))
        val run = runCatching { Json.parseToJsonElement(Files.readString(home.resolve(MANIFEST))).jsonObject["run"]!!.jsonPrimitive.content }
            .getOrNull() ?: return no(t("{0} says nothing about how to start it. Download it again.", frontEnd.title))
        val program = home.resolve(run).normalize().takeIf { it.startsWith(home) && Files.exists(it) }
            ?: return no(t("{0} is missing its program. Download it again.", frontEnd.title))
        if (server.localAddress == null) server.start(preferredPort = PORT, network = false)?.let { return no(it) }
        val address = server.localAddress ?: return no(t("The web player did not start."))
        val environment = extra + (ADDRESS to address)
        val command = if (program.toString().endsWith(".app")) {
            // A Mac app is opened by the system, which passes the environment on with --env and waits for it to quit.
            listOf("/usr/bin/open", "-W", "-n") + environment.flatMap { (name, value) -> listOf("--env", "$name=$value") } + program.toString()
        } else {
            listOf(program.toString())
        }
        return runCatching { ProcessBuilder(command).directory(home.toFile()).also { it.environment().putAll(environment) }.start() }
            .onSuccess { started ->
                running[frontEnd] = started
                started.onExit().thenRun { if (running.remove(frontEnd, started)) putInPlace(frontEnd) }
            }
            .recoverCatching { throw IllegalStateException("${frontEnd.title} would not start: ${it.message}") }
    }

    /** Deletes [frontEnd]'s folder; null once gone, or why not. */
    fun remove(frontEnd: FrontEnd): String? {
        // An open one's program and libraries are locked: deleting around them leaves a folder that crashes at start.
        if (mutableOpen.value == frontEnd) return t("Close {0} first.", frontEnd.title)
        synchronized(places) {
            waiting(frontEnd)?.let(::delete)
            home(frontEnd)?.let(::delete)
        }
        set(frontEnd, FrontEndStatus.Absent)
        update(frontEnd) { FrontEndVersions() }
        return null
    }

    private fun delete(dir: Path) {
        if (!Files.isDirectory(dir)) return
        Files.walk(dir).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach { runCatching { Files.delete(it) } } }
    }

    fun close() {
        scope.cancel()
        server.stop()
    }

    companion object {
        /** What a front-end reads to find the web player it shows. */
        const val ADDRESS = "NOCTORIUM_ADDRESS"
        /** In each front-end's zip: `{"run": "<its program, relative to the zip's root>"}`. */
        const val MANIFEST = "frontend.json"
        /** The front-end's own version. The name is from when it was Noctorium's, which 0.75.1 and before still read. */
        private const val VERSION_FILE = "noctorium-version.txt"
        private const val WIRE_FILE = "wire.txt"
        private const val UPDATES_FILE = "no-updates.txt"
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
