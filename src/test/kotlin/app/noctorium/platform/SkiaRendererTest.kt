package app.noctorium.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SkiaRendererTest {
    @Test
    fun `OpenGL only on Windows with an AMD card, without Glass and without a choice of the listener's own`() {
        assertEquals("OPENGL", SkiaRenderer.wanted(windows = true, glass = false, amd = true, explicit = null))
        assertNull(SkiaRenderer.wanted(windows = true, glass = true, amd = true, explicit = null), "Glass is drawn clear through Direct3D")
        assertNull(SkiaRenderer.wanted(windows = true, glass = false, amd = false, explicit = null), "other cards keep Compose's choice")
        assertNull(SkiaRenderer.wanted(windows = false, glass = false, amd = true, explicit = null))
        assertNull(SkiaRenderer.wanted(windows = true, glass = false, amd = true, explicit = "DIRECT3D"), "a choice made by hand stands")
    }
}
