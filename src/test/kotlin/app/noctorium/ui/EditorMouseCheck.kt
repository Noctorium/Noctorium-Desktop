package app.noctorium.ui

import androidx.compose.ui.geometry.Offset
import app.noctorium.desktopAppState
import app.noctorium.settings.BarElement
import app.noctorium.settings.BarZone
import app.noctorium.settings.CustomNowPlaying
import app.noctorium.settings.CustomPlayerBar
import app.noctorium.settings.NowPlayingBlock
import app.noctorium.settings.PartColour
import app.noctorium.settings.ThemePreset
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The bar editor driven by the mouse in the whole window, at the places the "Full controls" preset puts things in a
 * 1280 x 1400 window. Off unless a folder is named:
 *
 *     ./gradlew :test --tests "*EditorMouseCheck*" -Dnoctorium.editorMouse=build/editor-mouse
 */
class EditorMouseCheck {
    @Test
    fun `the bar editor is driven by the mouse`() {
        val root = System.getProperty("noctorium.editorMouse")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        fun bar() = state.settings.value.preferences.customPlayerBar
        fun item(e: BarElement) = bar().items.first { it.element == e }
        try {
            state.setUpdateCheckOnLaunch(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            state.editPlayerBar { CustomPlayerBar.PRESETS.first { it.name == "Full controls" }.value }
            tour.open(1280, 1400)
            tour.fill()
            tour.settingsPage("PLAYER_BAR")
            openEditorPage.value = PlayerEditorKind.BAR
            tour.capture("0-start", frames = 16)

            // Volume out of the tray onto the right, after Like and Time.
            tour.drag(Offset(300f, 876f), Offset(560f, 782f))
            tour.capture("1-volume-out", frames = 8)
            assertTrue(item(BarElement.VOLUME).shown, "Volume dragged out of the tray")
            assertEquals(BarZone.END, item(BarElement.VOLUME).zone)
            assertEquals(listOf(BarElement.LIKE, BarElement.TIME, BarElement.VOLUME), bar().inZone(BarZone.END).map { it.element })

            // Like into the tray.
            tour.drag(Offset(290f, 782f), Offset(700f, 920f))
            tour.capture("2-like-away", frames = 8)
            assertFalse(item(BarElement.LIKE).shown, "Like dragged into the tray")

            // Repeat to the front of the middle (the preview is a little shorter without Like, so 12 higher).
            tour.drag(Offset(760f, 676f), Offset(240f, 676f), midway = "3-midway")
            tour.capture("3-repeat-first", frames = 8)
            assertEquals(BarElement.REPEAT, bar().inZone(BarZone.CENTRE).first().element)

            // Undo puts Repeat back last and then Like back; redo takes Like away again.
            tour.click(Offset(1178f, 55f)); tour.settle(4)
            assertEquals(BarElement.REPEAT, bar().inZone(BarZone.CENTRE).last().element)
            tour.click(Offset(1178f, 55f)); tour.settle(4)
            assertTrue(item(BarElement.LIKE).shown, "undone")
            tour.click(Offset(1226f, 55f)); tour.settle(4)
            assertFalse(item(BarElement.LIKE).shown, "redone")

            // A click on Play in the preview picks it, and the inspector then colours it.
            tour.click(Offset(738f, 177f))
            tour.capture("4-play-picked", frames = 8)
            tour.click(Offset(928f, 543f)) // the inspector's "My colour"
            tour.capture("5-play-coloured", frames = 8)
            assertEquals(PartColour.CUSTOM, item(BarElement.PLAY).colour)
        } finally {
            openEditorPage.value = null
            tour.close()
        }
    }

    @Test
    fun `the filled bar and a crowded tall cover are drawn`() {
        val root = System.getProperty("noctorium.editorMouse")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        try {
            state.setUpdateCheckOnLaunch(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            tour.open(1280, 900)
            tour.fill()
            tour.settingsPage("PLAYER_BAR")
            openEditorPage.value = PlayerEditorKind.BAR
            for (background in app.noctorium.settings.BarBackground.entries.filter { it != app.noctorium.settings.BarBackground.CUSTOM }) {
                state.editPlayerBar { copy(on = true, progress = app.noctorium.settings.BarProgress.FILL, floating = true, corner = 24, margin = 16, background = background) }
                tour.capture("fill-$background", frames = 8)
            }
            state.editPlayerBar {
                CustomPlayerBar.PRESETS.first { it.name == "Full controls" }.value.copy(on = true, height = CustomPlayerBar.HIGHEST)
            }
            tour.open(900, 900)
            tour.settingsPage("PLAYER_BAR")
            openEditorPage.value = PlayerEditorKind.BAR
            tour.capture("cover-crowded-tall", frames = 8)
            for (width in listOf(1000, 760)) {
                tour.open(width, 900)
                tour.settingsPage("PLAYER_BAR")
                openEditorPage.value = PlayerEditorKind.BAR
                tour.capture("cover-crowded-tall-$width", frames = 8)
            }
        } finally {
            openEditorPage.value = null
            tour.close()
        }
    }

    @Test
    fun `the Now playing editor is driven by the mouse`() {
        val root = System.getProperty("noctorium.editorMouse")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        try {
            state.setUpdateCheckOnLaunch(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            state.editNowPlaying { CustomNowPlaying.PRESETS.first().value }
            tour.open(1280, 1600)
            tour.fill()
            tour.settingsPage("NOW_PLAYING")
            openEditorPage.value = PlayerEditorKind.NOW_PLAYING
            tour.capture("np-0-start", frames = 16)
            fun order() = state.settings.value.preferences.customNowPlaying.placed.map { it.value.block }
            val (cover, title, seek, controls, tools) = listOf(NowPlayingBlock.COVER, NowPlayingBlock.TITLE, NowPlayingBlock.SEEKBAR, NowPlayingBlock.CONTROLS, NowPlayingBlock.TOOLS)
            val lyrics = NowPlayingBlock.LYRICS

            // Lyrics out of the tray, between the title and the seek bar. Each block is a row 44 high from 828.
            tour.drag(Offset(290f, 1098f), Offset(400f, 900f))
            tour.capture("np-1-lyrics-in", frames = 8)
            assertEquals(listOf(cover, title, lyrics, seek, controls, tools), order())

            // The buttons to the top.
            tour.drag(Offset(290f, 1048f), Offset(400f, 812f))
            tour.capture("np-2-buttons-top", frames = 8)
            assertEquals(listOf(tools, cover, title, lyrics, seek, controls), order())

            // The cover into the tray, which is 44 lower now that the screen has six blocks.
            tour.drag(Offset(290f, 872f), Offset(780f, 1190f))
            tour.capture("np-3-cover-away", frames = 8)
            assertEquals(listOf(tools, title, lyrics, seek, controls), order())

            tour.click(Offset(1178f, 55f)); tour.settle(4)
            assertEquals(listOf(tools, cover, title, lyrics, seek, controls), order(), "undone")
            tour.click(Offset(1226f, 55f)); tour.settle(4)
            assertEquals(listOf(tools, title, lyrics, seek, controls), order(), "redone")
            tour.click(Offset(1178f, 55f)); tour.settle(4)
            assertEquals(listOf(tools, cover, title, lyrics, seek, controls), order(), "undone again")

            // A click in the middle of the preview's cover picks it.
            tour.capture("np-4-before-pick", frames = 8)
            tour.click(Offset(738f, 300f))
            tour.capture("np-5-picked", frames = 8)
        } finally {
            openEditorPage.value = null
            tour.close()
        }
    }

    @Test
    fun `the Now playing inspector is driven by the mouse`() {
        val root = System.getProperty("noctorium.editorMouse")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        fun layout() = state.settings.value.preferences.customNowPlaying
        fun block(b: NowPlayingBlock) = layout().blocks.first { it.block == b }
        try {
            state.setUpdateCheckOnLaunch(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            state.editNowPlaying { CustomNowPlaying.PRESETS.first().value }
            tour.open(1280, 1600)
            tour.fill()
            tour.settingsPage("NOW_PLAYING")
            openEditorPage.value = PlayerEditorKind.NOW_PLAYING
            tour.settle(16)

            // "Like today" lists Cover, Title, Seek bar, Controls, Buttons, a row 44 high each from 828.
            tour.click(Offset(300f, 872f))
            tour.capture("in-0-title", frames = 8)
            tour.click(Offset(1062f, 652f)) // Size: Large
            tour.click(Offset(1089f, 740f)) // Lined up: Middle
            tour.click(Offset(1060f, 827f)) // Room above: about half way
            tour.click(Offset(1200f, 1051f)) // Title lines: near the most
            tour.click(Offset(991f, 916f)) // Colour: Accent
            tour.capture("in-1-title-changed", frames = 8)
            val title = block(NowPlayingBlock.TITLE)
            assertEquals(app.noctorium.settings.PartSize.LARGE, title.size)
            assertEquals("Middle", title.align?.displayName)
            assertTrue(title.gapAbove in 40..80, "room above ${title.gapAbove}")
            assertTrue(title.maxLines >= 3, "title lines ${title.maxLines}")
            assertEquals(PartColour.ACCENT, title.colour)

            tour.click(Offset(927f, 964f)) // Colour: My colour, which opens the swatches
            tour.capture("in-2-title-mycolour", frames = 8)
            assertEquals(PartColour.CUSTOM, block(NowPlayingBlock.TITLE).colour)

            tour.click(Offset(1034f, 1040f)) // the fifth swatch
            tour.settle(4)
            assertEquals(app.noctorium.settings.EDITOR_SWATCHES[4], block(NowPlayingBlock.TITLE).argb)

            tour.click(Offset(300f, 828f)) // the cover
            tour.capture("in-3-cover", frames = 8)
            tour.click(Offset(1062f, 652f)) // Size: Large
            tour.click(Offset(1073f, 916f)) // Shape: Circle
            tour.click(Offset(1207f, 978f)) // Shadow
            tour.click(Offset(1207f, 1042f)) // Spin while playing
            tour.capture("in-3-cover-changed", frames = 8)
            val cover = block(NowPlayingBlock.COVER)
            assertEquals(app.noctorium.settings.PartSize.LARGE, cover.size)
            assertEquals("Circle", cover.cover.displayName)
            assertTrue(cover.shadow, "shadow")
            assertTrue(cover.spin, "spin")

            tour.click(Offset(300f, 960f)) // the controls
            tour.settle(4)
            tour.click(Offset(1207f, 938f)) // Shuffle and repeat
            tour.capture("in-4-controls", frames = 8)
            assertEquals(true, block(NowPlayingBlock.CONTROLS).sideButtons)

            tour.click(Offset(1204f, 526f)) // Done: the whole screen
            tour.settle(4)
            tour.click(Offset(1093f, 676f)) // Background: My colour
            tour.click(Offset(938f, 764f)) // Room at the sides: not the app's own
            tour.capture("in-5-whole", frames = 8)
            assertEquals("My colour", layout().background.displayName)
            assertEquals(24, layout().padding)

            // One undo takes back only the last change.
            tour.click(Offset(1178f, 55f)); tour.settle(4)
            assertEquals(null, layout().padding, "undone")
            assertEquals("My colour", layout().background.displayName)
        } finally {
            openEditorPage.value = null
            tour.close()
        }
    }
}
