package app.noctorium.frontend

import app.noctorium.settings.AppDirectories
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

/** Settings › Remote control's choices that are this app's own: which remote, and how v2 opens. */
@Serializable
data class RemoteV2Settings(
    /** v1: the page and API at localhost:6932 (Base's RemoteControlServer). v2: Noctorium Remote, a window. */
    val version: String = "v1",
    val openWithNoctorium: Boolean = false,
    val keepOnTop: Boolean = false,
)

/**
 * Noctorium Remote (Remote control v2): a window of its own, Tauri around the player server's remote.html (the
 * page in noctorium-web-player's src/remote/). It ships inside Noctorium -- built by the buildRemote task into the
 * app's resources -- so nothing is downloaded. Its backend is this app: the same server the front-ends use,
 * 127.0.0.1 only, behind its key.
 */
class RemoteV2(
    private val frontEnds: FrontEnds,
    private val file: Path? = AppDirectories.resolve("remote-v2.json"),
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mutableSettings = MutableStateFlow(
        file?.takeIf(Files::isRegularFile)?.let { runCatching { json.decodeFromString<RemoteV2Settings>(Files.readString(it)) }.getOrNull() } ?: RemoteV2Settings(),
    )
    val settings: StateFlow<RemoteV2Settings> = mutableSettings.asStateFlow()
    private val mutableOpen = MutableStateFlow(false)
    val open: StateFlow<Boolean> = mutableOpen.asStateFlow()
    private var process: Process? = null

    fun update(change: (RemoteV2Settings) -> RemoteV2Settings) {
        val next = change(mutableSettings.value)
        mutableSettings.value = next
        file?.let { runCatching { Files.createDirectories(it.parent); Files.writeString(it, json.encodeToString(RemoteV2Settings.serializer(), next)) } }
    }

    /** At Noctorium's start. */
    fun startIfWanted() {
        val s = settings.value
        if (s.version == "v2" && s.openWithNoctorium) open()
    }

    /** Opens the window, or leaves the one already open. Null once done; otherwise what went wrong. */
    @Synchronized
    fun open(): String? {
        if (process?.isAlive == true) return null
        val program = program() ?: return "Noctorium Remote is not part of this copy of Noctorium. It comes with the installers from noctorium.xyz."
        val server = frontEnds.server
        if (server.localAddress == null) server.start(preferredPort = FrontEnds.PORT, network = false)?.let { return it }
        val address = server.localAddress ?: return "The player's server did not start."
        val started = runCatching {
            ProcessBuilder(program.absolutePath).directory(program.parentFile).also {
                it.environment()["NOCTORIUM_ADDRESS"] = address
                if (settings.value.keepOnTop) it.environment()["NOCTORIUM_REMOTE_ON_TOP"] = "1"
            }.start()
        }.getOrElse { return "Noctorium Remote would not start: ${it.message}" }
        process = started
        mutableOpen.value = true
        started.onExit().thenRun { if (process === started) { process = null; mutableOpen.value = false } }
        return null
    }

    /**
     * The same Remote as a page for any browser on this computer: the player server's remote.html, 127.0.0.1 only and
     * behind its key, so nothing on the network can reach it. A failure says what went wrong.
     */
    fun browserAddress(): Result<String> {
        val server = frontEnds.server
        if (server.localAddress == null) server.start(preferredPort = FrontEnds.PORT, network = false)?.let { return Result.failure(IllegalStateException(it)) }
        val address = server.localAddress ?: return Result.failure(IllegalStateException("The player's server did not start."))
        return Result.success(remotePage(address))
    }

    @Synchronized
    fun close() {
        process?.let { it.descendants().forEach(ProcessHandle::destroy); it.destroy() }
        process = null
        mutableOpen.value = false
    }

    companion object {
        private val NAME = if (System.getProperty("os.name").startsWith("Windows")) "noctorium-remote.exe" else "noctorium-remote"

        /**
         * Where the program is: in the installed app's resources (Compose's resources dir, bin/ as mpv is), or, run from
         * Gradle, where NOCTORIUM_REMOTE_BIN says or buildRemote put it.
         */
        /** http://127.0.0.1:port/?key=k is the player; its Remote is http://127.0.0.1:port/remote.html?key=k. */
        fun remotePage(address: String): String = address.replaceFirst("/?", "/remote.html?")

        fun program(): File? = listOfNotNull(
            System.getenv("NOCTORIUM_REMOTE_BIN")?.takeIf(String::isNotBlank)?.let(::File),
            System.getProperty("compose.application.resources.dir")?.let { File(it, "bin/$NAME") },
        ).firstOrNull { it.isFile }
    }
}
