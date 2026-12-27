package app.noctorium.frontend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class StartWithTest {
    @Test
    fun `no choice opens Noctorium's own window`() {
        assertEquals(StartWith.Window, startWith(null, installed = false))
    }

    @Test
    fun `a downloaded choice opens in place of the window`() {
        assertEquals(StartWith.Open(FrontEnd.TAURI), startWith(FrontEnd.TAURI, installed = true))
    }

    @Test
    fun `a choice that is not downloaded shows the window and says why`() {
        val start = assertIs<StartWith.WindowWithNotice>(startWith(FrontEnd.ELECTRON, installed = false))
        assertTrue(start.notice.startsWith("Electron is set to open with Noctorium, but it is not downloaded."))
    }

    @Test
    fun `closing the front-end follows close-to-tray, where there is a tray`() {
        assertEquals(AfterFrontEnd.TRAY, afterFrontEnd(closeToTray = true, trayExists = true))
        assertEquals(AfterFrontEnd.QUIT, afterFrontEnd(closeToTray = false, trayExists = true))
        assertEquals(AfterFrontEnd.QUIT, afterFrontEnd(closeToTray = true, trayExists = false))
    }

    @Test
    fun `one that never started leaves Noctorium's own window`() {
        assertEquals(AfterFrontEnd.WINDOW, afterFrontEnd(closeToTray = true, trayExists = true, failed = true))
        assertEquals(AfterFrontEnd.WINDOW, afterFrontEnd(closeToTray = false, trayExists = false, failed = true))
        assertEquals(true, failedToStart(exitCode = 1, seconds = 2))
        // Closed by its listener, or gone wrong after a while in use.
        assertEquals(false, failedToStart(exitCode = 0, seconds = 2))
        assertEquals(false, failedToStart(exitCode = 1, seconds = 60))
    }
}
