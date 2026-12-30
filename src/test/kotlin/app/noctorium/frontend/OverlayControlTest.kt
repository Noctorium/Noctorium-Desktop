package app.noctorium.frontend

import app.noctorium.ui.overlayHotkeyClashes
import app.noctorium.ui.screenLabel
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class OverlayControlTest {
    @Test
    fun `a preset keeps where the overlay is and when it shows`() {
        val mine = OverlaySettings(corner = "bottomRight", show = "change", hotkeyNext = "alt+ArrowRight")
        val pill = mine.withPreset("pill")
        assertEquals("pill", pill.preset)
        assertEquals("pill", pill.layout)
        assertEquals("bottomRight", pill.corner)
        assertEquals("change", pill.show)
        assertEquals("alt+ArrowRight", pill.hotkeyNext)
    }

    @Test
    fun `a settings file missing fields, or with ones from a later version, still reads`() {
        val read = Json { ignoreUnknownKeys = true }.decodeFromString(OverlaySettings.serializer(), """{"corner":"topRight","unknown":1}""")
        assertEquals("topRight", read.corner)
        assertEquals(100, read.scale)
    }

    @Test
    fun `the full-screen layer's settings and the overlay's pins outlive a rewrite of the file`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val read = json.decodeFromString(OverlaySettings.serializer(), """{"pinned":["queue"],"fullDim":30,"fullPanels":["lyrics"],"hotkeyFullScreen":"alt+KeyO"}""")
        val again = json.decodeFromString(OverlaySettings.serializer(), json.encodeToString(OverlaySettings.serializer(), read.copy(corner = "topRight")))
        assertEquals(listOf("queue"), again.pinned)
        assertEquals(30, again.fullDim)
        assertEquals(listOf("lyrics"), again.fullPanels)
        assertEquals("alt+KeyO", again.hotkeyFullScreen)
        assertEquals(OVERLAY_PANELS.map { it.first }, OverlaySettings().fullPanels)
    }

    @Test
    fun `the overlay's own list of screens is read, and choosing one takes the overlay out of where it was dragged`() {
        val folder = java.nio.file.Files.createTempDirectory("overlay")
        val settings = folder.resolve("overlay.json")
        assertEquals(emptyList(), OverlayControl.screensBeside(settings))
        folder.resolve("overlay-screens.json").toFile().writeText("""[{"name":"DP-1","main":true,"width":2560,"height":1440},{"name":"HDMI-1","main":false,"width":1920,"height":1080,"later":1}]""")
        val screens = OverlayControl.screensBeside(settings)
        folder.toFile().deleteRecursively()
        assertEquals(listOf("DP-1", "HDMI-1"), screens.map { it.name })
        assertEquals("HDMI-1, 1920 × 1080", screenLabel(screens[1], main = false))
        val chosen = OverlaySettings(corner = "custom", x = 5).onScreen(1, "HDMI-1")
        assertEquals(Triple(1, "HDMI-1", "topLeft"), Triple(chosen.screen, chosen.screenName, chosen.corner))
        assertEquals("bottomRight", OverlaySettings(corner = "bottomRight").onScreen(0, "").corner)
    }

    @Test
    fun `a hotkey set for two jobs is a clash, an empty one is not`() {
        val settings = OverlaySettings(hotkeyNext = "alt+KeyN", hotkeyLike = "ALT+KeyN", hotkeyPlayPause = "", hotkeyPrevious = "")
        assertEquals(setOf("alt+keyn"), overlayHotkeyClashes(settings))
        assertFalse(overlayHotkeyClashes(OverlaySettings()).isNotEmpty())
    }
}
