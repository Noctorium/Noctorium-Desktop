package app.noctorium.frontend

import app.noctorium.settings.AppDirectories
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.file.Files
import java.nio.file.Path

/**
 * Settings › Control from a browser: the player's page that front-ends show, served on the network as well, so any
 * browser -- a phone's, Steam's in-game one, the Noctorium Tauri remote on another computer -- drives this app. It
 * is the very server the front-ends use, behind the same key; off, it answers this computer only, as before.
 * Kept on between starts by a file beside the front-ends.
 */
class BrowserControl(
    private val frontEnds: FrontEnds,
    private val marker: Path? = AppDirectories.resolve("browser-control.on"),
) {
    private val mutableAddress = MutableStateFlow<String?>(null)

    /** What another device opens, key and all, while this is on; null while it is off. */
    val address: StateFlow<String?> = mutableAddress.asStateFlow()

    init {
        if (marker != null && Files.exists(marker)) turn(true)
    }

    /** Null once done; otherwise what went wrong, and it is left off. */
    fun turn(on: Boolean): String? {
        val server = frontEnds.server
        // The server moves between 127.0.0.1 and every address by starting again: an open front-end's page reconnects.
        server.stop()
        mutableAddress.value = null
        val problem = if (on || frontEnds.open.value != null) server.start(preferredPort = FrontEnds.PORT, network = on) else null
        val reachable = server.address?.takeIf { on && problem == null && it != server.localAddress }
        if (on && problem == null && reachable == null) {
            server.stop()
            if (frontEnds.open.value != null) server.start(preferredPort = FrontEnds.PORT, network = false)
        }
        mutableAddress.value = reachable
        marker?.let { file ->
            runCatching { if (reachable != null) { Files.createDirectories(file.parent); Files.writeString(file, "on") } else Files.deleteIfExists(file) }
        }
        return problem ?: if (on && reachable == null) "This computer is not on a network another device could reach." else null
    }
}
