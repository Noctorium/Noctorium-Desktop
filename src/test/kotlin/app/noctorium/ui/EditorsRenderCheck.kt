package app.noctorium.ui

import app.noctorium.core.Destination
import app.noctorium.desktopAppState
import app.noctorium.settings.BarElement
import app.noctorium.settings.BarZone
import app.noctorium.settings.PartSize
import app.noctorium.settings.PlayerBarStyle
import app.noctorium.settings.NowPlayingLayout
import app.noctorium.settings.CustomNowPlaying
import app.noctorium.settings.CustomPlayerBar
import app.noctorium.settings.PageMotion
import app.noctorium.settings.SurfaceStyle
import app.noctorium.settings.ThemePreset
import app.noctorium.settings.VisualiserPlace
import app.noctorium.settings.VisualiserStyle
import java.io.File
import kotlin.test.Test

/**
 * The 2026-12-10 changes in the whole window: snow under Liquid glass, Material 3 Expressive, the visualiser under
 * the cover, and the player bar and Now playing editors. Off unless a folder is named:
 *
 *     ./gradlew :test --tests "*EditorsRenderCheck*" -Dnoctorium.renderEditors=build/editors
 */
class EditorsRenderCheck {
    @Test
    fun `snow, expressive, the visualiser and the editors draw`() {
        val root = System.getProperty("noctorium.renderEditors")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        try {
            state.setUpdateCheckOnLaunch(false)
            state.finishSetup()
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            tour.open(1280, 800)
            tour.fill()

            state.setSurfaceStyle(SurfaceStyle.GLASS)
            state.setPageMotion(PageMotion.SNOW)
            tour.go(Destination.HOME)
            tour.capture("snow-under-glass", frames = 30)
            state.setPageMotion(PageMotion.NONE)
            state.setSurfaceStyle(SurfaceStyle.SOLID)

            state.setMaterialExpressive(true)
            tour.capture("expressive-home", frames = 12)
            tour.settingsPage("THEME")
            tour.capture("expressive-settings", frames = 12)
            state.setMaterialExpressive(false)

            state.setVisualiser(VisualiserStyle.BARS)
            state.setVisualiserPlace(VisualiserPlace.UNDER_COVER)
            tour.go(Destination.NOW_PLAYING)
            tour.capture("visualiser-under-cover", frames = 12)
            state.setVisualiserPlace(VisualiserPlace.BEHIND)
            tour.capture("visualiser-behind", frames = 12)
            state.setVisualiserPlace(VisualiserPlace.BUTTON)

            state.editPlayerBar { CustomPlayerBar.PRESETS.first { it.name == "Full controls" }.value.copy(height = 76) }
            tour.settingsPage("PLAYER_BAR")
            openEditorPage.value = PlayerEditorKind.BAR
            tour.capture("player-bar-editor", frames = 16)
            openEditorPage.value = null

            state.editNowPlaying { CustomNowPlaying.PRESETS.first { it.name == "Record" }.value }
            tour.settingsPage("NOW_PLAYING")
            openEditorPage.value = PlayerEditorKind.NOW_PLAYING
            tour.capture("now-playing-editor", frames = 16)
            openEditorPage.value = null
            tour.go(Destination.NOW_PLAYING)
            tour.capture("now-playing-custom", frames = 16)
        } finally {
            tour.close()
        }
    }

    /** The seek bar as a part, the lowest bar's one-line title, and Now playing in rows. */
    @Test
    fun `the seek bar part, a low bar and blocks side by side draw`() {
        val root = System.getProperty("noctorium.renderEditors")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        try {
            state.setUpdateCheckOnLaunch(false)
            state.finishSetup()
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            tour.open(1280, 800)
            tour.fill()

            state.editPlayerBar { CustomPlayerBar.of(PlayerBarStyle.TOOLBAR) }
            tour.go(Destination.HOME)
            tour.capture("bar-toolbar-style", frames = 12)
            state.editPlayerBar { CustomPlayerBar(on = true).normalised().copy(height = CustomPlayerBar.LOWEST) }
            tour.capture("bar-lowest", frames = 12)
            state.editPlayerBar { CustomPlayerBar(on = true).normalised().copy(height = 44) }
            tour.capture("bar-lowest-two-lines", frames = 12)
            state.editPlayerBar { CustomPlayerBar.of(PlayerBarStyle.TOOLBAR) }
            tour.settingsPage("PLAYER_BAR")
            openEditorPage.value = PlayerEditorKind.BAR
            tour.capture("bar-editor-toolbar-style", frames = 16)
            openEditorPage.value = null

            state.editNowPlaying { CustomNowPlaying.of(NowPlayingLayout.SIDE_BY_SIDE)!! }
            tour.go(Destination.NOW_PLAYING)
            tour.capture("now-playing-side-by-side", frames = 16)
            tour.settingsPage("NOW_PLAYING")
            openEditorPage.value = PlayerEditorKind.NOW_PLAYING
            tour.capture("now-playing-editor-side-by-side", frames = 16)
            openEditorPage.value = null
        } finally {
            tour.close()
        }
    }

    /** Each premade bar, then the editor's preset of it, for the two to be held side by side; then each Now playing in places. */
    @Test
    fun `every premade bar and its preset, and Now playing in places`() {
        val root = System.getProperty("noctorium.renderEditors")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        try {
            state.setUpdateCheckOnLaunch(false)
            state.finishSetup()
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            tour.open(1280, 800)
            tour.fill()
            tour.go(Destination.HOME)
            PlayerBarStyle.entries.forEach { style ->
                state.editPlayerBar { copy(on = false) }
                state.setPlayerBarStyle(style)
                tour.capture("bar-${style.name.lowercase()}-premade", frames = 8)
                state.editPlayerBar { CustomPlayerBar.of(style) }
                tour.capture("bar-${style.name.lowercase()}-preset", frames = 8)
            }
            state.editPlayerBar { copy(on = false) }
            tour.go(Destination.NOW_PLAYING)
            NowPlayingLayout.entries.forEach { layout ->
                val built = CustomNowPlaying.of(layout) ?: return@forEach
                state.editNowPlaying { built }
                tour.capture("np-${layout.name.lowercase()}-preset", frames = 12)
            }
            state.editNowPlaying { CustomNowPlaying.of(NowPlayingLayout.SIDE_BY_SIDE)!! }
            tour.settingsPage("NOW_PLAYING")
            openEditorPage.value = PlayerEditorKind.NOW_PLAYING
            tour.capture("np-editor-places", frames = 16)
            openEditorPage.value = null
            state.editPlayerBar { CustomPlayerBar.of(PlayerBarStyle.CENTERED) }
            tour.settingsPage("PLAYER_BAR")
            openEditorPage.value = PlayerEditorKind.BAR
            tour.capture("bar-editor-rows", frames = 16)
            openEditorPage.value = null
        } finally {
            tour.close()
        }
    }

    /** Both editors in a tall window, so the whole board shows: the bar's places and rows, and the screen's places. */
    @Test
    fun `the boards`() {
        val root = System.getProperty("noctorium.renderEditors")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        try {
            state.setUpdateCheckOnLaunch(false)
            state.finishSetup()
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            tour.open(1400, 1500)
            tour.fill()
            state.editPlayerBar { CustomPlayerBar.of(PlayerBarStyle.CENTERED) }
            tour.settingsPage("PLAYER_BAR")
            openEditorPage.value = PlayerEditorKind.BAR
            tour.capture("board-bar", frames = 16)
            openEditorPage.value = null
            state.editNowPlaying { CustomNowPlaying.of(NowPlayingLayout.BANNER)!! }
            tour.settingsPage("NOW_PLAYING")
            openEditorPage.value = PlayerEditorKind.NOW_PLAYING
            tour.capture("board-now-playing", frames = 16)
            openEditorPage.value = null
        } finally {
            tour.close()
        }
    }

    /** The seek bar part put in each place on today's bar, at each size: it must show in every one. */
    @Test
    fun `the seek bar part shows in every place and size`() {
        val root = System.getProperty("noctorium.renderEditors")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        try {
            state.setUpdateCheckOnLaunch(false)
            state.finishSetup()
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            tour.open(1280, 800)
            tour.fill()
            tour.go(Destination.HOME)
            val today = CustomPlayerBar(on = true).normalised()
            val seek = today.items.indexOfFirst { it.element == BarElement.SEEK }
            BarZone.entries.forEach { zone ->
                PartSize.entries.forEach { size ->
                    state.editPlayerBar { today.with(seek) { copy(size = size) }.moveTo(seek, zone, 0) }
                    tour.capture("seek-${zone.name.lowercase()}-${size.name.lowercase()}", frames = 8)
                }
            }
        } finally {
            tour.close()
        }
    }
}
