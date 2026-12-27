package app.noctorium.frontend

import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FrontEndsTest {
    private fun zipOf(vararg entries: Pair<String, String>) = Files.createTempFile("frontend", ".zip").also { zip ->
        ZipOutputStream(Files.newOutputStream(zip)).use { out ->
            for ((name, text) in entries) {
                out.putNextEntry(ZipEntry(name)); out.write(text.toByteArray()); out.closeEntry()
            }
        }
    }

    @Test
    fun `each system lists its own front-ends`() {
        assertEquals(listOf(FrontEnd.ELECTRON, FrontEnd.TAURI, FrontEnd.WINUI, FrontEnd.RUST, FrontEnd.SLINT, FrontEnd.OVERLAY), FrontEnd.entries.filter { it.availableOn("windows") })
        assertEquals(listOf(FrontEnd.ELECTRON, FrontEnd.TAURI, FrontEnd.GTK, FrontEnd.RUST, FrontEnd.SLINT, FrontEnd.OVERLAY), FrontEnd.entries.filter { it.availableOn("linux") })
        assertFalse(FrontEnd.WINUI.availableOn("macos"))
    }

    @Test
    fun `only the overlay warns of bans and keeps the main window`() {
        assertEquals(listOf(FrontEnd.OVERLAY), FrontEnd.entries.filter { it.warning != null })
        assertEquals(listOf(FrontEnd.OVERLAY), FrontEnd.entries.filter { it.besideWindow })
        assertTrue(FrontEnd.OVERLAY.warning!!.startsWith("Warning: games with anti-cheat may ban you for using an overlay."))
    }

    @Test
    fun `a front-end unpacks into its folder`() {
        val into = Files.createTempDirectory("frontend")
        FrontEnds.unzip(zipOf("frontend.json" to """{"run":"bin/app"}""", "bin/app" to "x"), into)
        assertTrue(Files.isRegularFile(into.resolve("bin/app")))
    }

    @Test
    fun `an entry that would land outside the folder is refused`() {
        val into = Files.createTempDirectory("frontend").resolve("electron")
        assertFailsWith<IllegalArgumentException> { FrontEnds.unzip(zipOf("../evil.txt" to "x"), into) }
        assertFalse(Files.exists(into.resolveSibling("evil.txt")))
    }
}
