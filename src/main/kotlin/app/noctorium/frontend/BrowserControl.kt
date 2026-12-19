package app.noctorium.frontend

import app.noctorium.settings.AppDirectories
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.file.Files
import java.nio.file.Path

/**
 * Settings › Control from a browser: the player's page that front-ends show, for a browser on this same computer --
 * Steam's in-game one, say, or Noctorium Tauri as a remote. It is the very server the front-ends use, behind the same
 * key, and it answers this computer only: it never listens on the network, so nothing reaches it from outside.
 * Kept on between starts by a file beside the front-ends.
 */
class BrowserControl(
    private val frontEnds: FrontEnds,
    private val marker: Path? = AppDirectories.resolve("browser-control.on"),
) {
    private val mutableAddress = MutableStateFlow<String?>(null)

    /** What a browser on this computer opens, key and all, while this is on; null while it is off. */
    val address: StateFlow<String?> = mutableAddress.asStateFlow()

    init {
        if (marker != null && Files.exists(marker)) turn(true)
    }

    /** Null once done; otherwise what went wrong, and it is left off. */
    fun turn(on: Boolean): String? {
        val server = frontEnds.server
        val problem = when {
            on && server.localAddress == null -> server.start(preferredPort = FrontEnds.PORT, network = false)
            // Off: the server stays only while a front-end shows it.
            !on && frontEnds.open.value == null -> { server.stop(); null }
            else -> null
        }
        val shown = server.localAddress?.takeIf { on && problem == null }?.replace("//127.0.0.1:", "//localhost:")
        mutableAddress.value = shown
        marker?.let { file ->
            runCatching { if (shown != null) { Files.createDirectories(file.parent); Files.writeString(file, "on") } else Files.deleteIfExists(file) }
        }
        return problem
    }
}
