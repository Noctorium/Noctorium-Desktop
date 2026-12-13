package app.noctorium.ui

import app.noctorium.core.Destination
import app.noctorium.desktopAppState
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

            state.editPlayerBar { CustomPlayerBar.PRESETS.first { it.name == "Toolbar style" }.value }
            tour.go(Destination.HOME)
            tour.capture("bar-toolbar-style", frames = 12)
            state.editPlayerBar { CustomPlayerBar.PRESETS.first().value.copy(height = CustomPlayerBar.LOWEST) }
            tour.capture("bar-lowest", frames = 12)
            state.editPlayerBar { CustomPlayerBar.PRESETS.first().value.copy(height = 44) }
            tour.capture("bar-lowest-two-lines", frames = 12)
            state.editPlayerBar { CustomPlayerBar.PRESETS.first { it.name == "Toolbar style" }.value }
            tour.settingsPage("PLAYER_BAR")
            openEditorPage.value = PlayerEditorKind.BAR
            tour.capture("bar-editor-toolbar-style", frames = 16)
            openEditorPage.value = null

            state.editNowPlaying { CustomNowPlaying.PRESETS.first { it.name == "Side by side" }.value }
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
}
