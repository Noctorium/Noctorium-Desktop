package app.noctorium.auth

import java.awt.Canvas
import kotlin.test.Test
import kotlin.test.assertEquals

class EmbeddedBrowserTest {
    /** giveOpaqueCanvas swaps it by name: a JCEF that renamed it would leave Linux without sign-in and without Genius. */
    @Test
    fun `JCEF still keeps its canvas where it is swapped`() {
        val field = Class.forName("org.cef.browser.CefBrowserWr", false, javaClass.classLoader).getDeclaredField("canvas_")
        assertEquals(Canvas::class.java, field.type)
    }
}