package app.noctorium.ui

import app.noctorium.core.AppState
import app.noctorium.playback.VolumeBoost
import app.noctorium.settings.KeyChord
import app.noctorium.settings.ShortcutPreferences

/**
 * Does what [shortcut] asks of the player and the queue, wherever it was pressed -- in the window, or anywhere on
 * the machine as a global shortcut. True when it was one of those; false for the ones only the window can answer
 * (the search box, the help sheet, the quick search bar, showing or hiding the window), which the caller handles.
 */
fun AppState.perform(shortcut: Shortcut): Boolean {
    // What the player shows: the place in the song and the volume of the device being driven, while one is.
    val playback = shownPlayback.value
    when (shortcut) {
        Shortcut.PlayPause -> togglePlayback()
        Shortcut.Next -> next()
        Shortcut.Previous -> previous()
        Shortcut.Stop -> stop()
        Shortcut.StopAfterCurrent -> toggleStopAfterCurrent()
        is Shortcut.Seek -> {
            val duration = playback.durationMs
            if (duration > 0) seekTo((playback.positionMs + shortcut.deltaMs).coerceIn(0, duration))
        }
        is Shortcut.Volume -> setVolume((playback.volume + shortcut.delta).coerceIn(0f, 1f))
        Shortcut.Mute -> toggleMute()
        is Shortcut.Boost -> {
            val level = VolumeBoost.clamp(settings.value.preferences.volumeBoostPercent)
            setVolumeBoostPercent(VolumeBoost.clamp(level + shortcut.deltaPercent))
        }
        Shortcut.Shuffle -> toggleShuffle()
        Shortcut.Repeat -> cycleRepeat()
        Shortcut.Like -> shownQueue.value.current?.let(::toggleLike)
        Shortcut.ClearAllButCurrent -> clearAllButCurrent()
        Shortcut.OpenRemote -> app.noctorium.remoteV2OrNull?.open()
        is Shortcut.Go -> navigate(shortcut.destination)
        Shortcut.Search, Shortcut.QuickSearch, Shortcut.PasteLink, Shortcut.Help, Shortcut.ToggleWindow, Shortcut.Dismiss,
        Shortcut.ToggleLyrics, Shortcut.ToggleQueue -> return false
    }
    return true
}

/**
 * The global shortcuts the listener bound, by action -- whether or not they are switched on, which the caller
 * decides -- leaving out a chord that is not a chord any more and any [globalRefusal] would turn away.
 */
fun globalBindings(preferences: ShortcutPreferences, mac: Boolean = isMacPlatform, linux: Boolean = isLinuxPlatform): Map<ShortcutAction, KeyChord> =
    ShortcutAction.entries.filter { it.global }.mapNotNull { action ->
        val chord = preferences.global[action.id]?.let(KeyChord::parse) ?: return@mapNotNull null
        if (globalRefusal(chord, mac, linux) != null) null else action to chord
    }.toMap()

/**
 * What the application around the window hands it: what the global shortcuts are doing, the quick search bar
 * asked for by one of them while Noctorium was already in front (a count, so asking twice opens it twice), and a
 * way to hide the window -- into the tray where there is one.
 */
data class DesktopHooks(
    val globalShortcuts: kotlinx.coroutines.flow.StateFlow<app.noctorium.hotkeys.GlobalHotKeysState>? = null,
    val quickSearchAsked: Int = 0,
    val toggleWindow: (() -> Unit)? = null,
    /** Quits Noctorium as the tray's Quit does: for Settings › Experimental's "crash". */
    val quit: (() -> Unit)? = null,
    /** The title bar, for a window without the system's frame: see FramelessTitleBar. Null for every other window. */
    val titleBar: (@androidx.compose.runtime.Composable (colours: Pair<Int, Int>?) -> Unit)? = null,
)

/**
 * What the global shortcuts are doing, for the Shortcuts page: handed down from where they are registered, which
 * is the application, not the window. Null where nothing registers them -- a picture drawn off screen.
 */
internal val LocalGlobalShortcuts =
    androidx.compose.runtime.staticCompositionLocalOf<kotlinx.coroutines.flow.StateFlow<app.noctorium.hotkeys.GlobalHotKeysState>?> { null }
