package app.noctorium.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LyricsPageUiTest {
    @Test
    fun `a menu covers the page wherever it is, a tooltip only where it is, and neither once closed`() {
        var open by mutableStateOf<Boolean?>(null)
        var layers: OpenLayers? = null
        val scene = ImageComposeScene(400, 400, Density(1f)) {
            WatchLayers {
                layers = LocalOpenLayers.current
                open?.let { takesKeyboard ->
                    Popup(properties = PopupProperties(focusable = takesKeyboard)) { BasicText("x", Modifier.size(50.dp)) }
                }
            }
        }
        var at = 0L
        fun draw() = repeat(3) { scene.render(at); at += 50_000_000 }
        val under = IntRect(10, 10, 100, 100)
        val beside = IntRect(200, 200, 300, 300)
        try {
            draw()
            val seen = assertNotNull(layers)
            assertFalse(seen.cover(under))
            open = true
            draw()
            assertTrue(seen.cover(under) && seen.cover(beside))
            open = null
            draw()
            assertFalse(seen.cover(under))
            open = false
            draw()
            assertTrue(seen.cover(under))
            assertFalse(seen.cover(beside))
        } finally {
            scene.close()
        }
    }

    @Test
    fun `a page is drawn smaller in a narrow panel and at its own size in a wide one`() {
        assertEquals(0.0, pageZoom(900f))
        assertTrue(pageZoom(460f) < -1 && pageZoom(460f) > -3)
        assertEquals(pageZoom(100f), pageZoom(0f))
    }
}