package app.noctorium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.settings.NoctoriumPreferences
import app.noctorium.settings.ProgressBarStyle
import app.noctorium.settings.ThemePreset
import app.noctorium.settings.VolumeLook
import app.noctorium.settings.VolumeShape
import app.noctorium.settings.VolumeStyle
import app.noctorium.settings.colours
import app.noctorium.settings.offeredThemes
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Draws what came in 0.50, off screen, for looking at: -Dnoctorium.renderBars=<folder>. */
class MoreLooksRenderCheck {
    private val folder: File? = System.getProperty("noctorium.renderBars")?.let(::File)?.also { it.mkdirs() }

    private fun draw(name: String, width: Int, height: Int, theme: ThemePreset = ThemePreset.NOCTORIUM_NIGHT, content: @Composable () -> Unit) {
        val preferences = NoctoriumPreferences(theme = theme)
        val scene = ImageComposeScene(width, height, Density(1f)) {
            MaterialTheme(noctoriumColorScheme(preferences.themeColours(), Color(preferences.resolvedAccent(null))), typography = noctoriumTypography(preferences.font)) {
                CompositionLocalProvider(LocalMotion provides false) { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() } }
            }
        }
        try {
            scene.render(0)
            val file = File(folder!!, name)
            file.writeBytes(scene.render(100_000_000L).encodeToData()!!.bytes)
            assertTrue(file.length() > 1_000)
        } finally {
            scene.close()
        }
    }

    @Test
    fun `every volume shape in every style`() {
        if (folder == null) return
        listOf(ThemePreset.NOCTORIUM_NIGHT, ThemePreset.NOCTORIUM_DAY).forEach { theme ->
            draw("volume-${theme.name.lowercase()}.png", 1560, 1960, theme) {
                Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFF6A32A8), Color(0xFF17607A), Color(0xFFB4480A)))).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    VolumeStyle.entries.forEach { style ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            VolumeShape.entries.forEach { shape ->
                                val look = VolumeLook(shape, style)
                                val colours = style.colours(theme.colours!!, theme.colours!!.accent, 0xFFE0243F)
                                VolumeFrame(look, colours, inGlass = true) {
                                    Column(Modifier.size(244.dp, 228.dp).padding(14.dp)) {
                                        Text("${style.displayName} · ${shape.displayName}", fontSize = 11.sp, color = Color(colours.quiet))
                                        Box(Modifier.padding(top = 10.dp)) { VolumeFace(look, colours, .72f, false, {}) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `every new seek bar and visualiser`() {
        if (folder == null) return
        val bands = floatArrayOf(.9f, .8f, .65f, .7f, .5f, .55f, .4f, .3f, .35f, .2f)
        listOf(ThemePreset.NOCTORIUM_NIGHT, ThemePreset.NOCTORIUM_PAPER).forEach { theme ->
            draw("drawn-${theme.name.lowercase()}.png", 720, 560, theme) {
                val accent = MaterialTheme.colorScheme.primary
                val quiet = ink(.14f)
                val page = MaterialTheme.colorScheme.background
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ProgressBarStyle.GRADIENT, ProgressBarStyle.DOTTED, ProgressBarStyle.THICK, ProgressBarStyle.CASSETTE).forEach { style ->
                        Canvas(Modifier.width(680.dp).height(28.dp)) {
                            val head = size.width * .4f
                            when (style) {
                                ProgressBarStyle.GRADIENT -> drawGradientSeek(head, size.height / 2, true, quiet, accent)
                                ProgressBarStyle.DOTTED -> drawDottedSeek(head, size.height / 2, true, quiet, accent)
                                ProgressBarStyle.THICK -> drawThickSeek(head, size.height / 2, true, quiet, accent, page)
                                else -> drawCassetteSeek(.4f, size.height / 2, true, quiet, accent, page)
                            }
                        }
                    }
                    Canvas(Modifier.size(320.dp, 70.dp)) { drawSoundWave(bands, accent) }
                    Canvas(Modifier.size(320.dp, 70.dp)) { drawSoundMirror(bands, accent, quiet) }
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Canvas(Modifier.size(320.dp, 110.dp)) { drawSoundDots(bands, accent, quiet) }
                        Canvas(Modifier.size(160.dp, 160.dp)) { drawSoundRing(bands, accent, quiet) }
                    }
                }
            }
        }
    }

    @Test
    fun `every offered theme as a page`() {
        if (folder == null) return
        draw("themes.png", 1200, 1300) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                offeredThemes.filter { it.colours != null }.chunked(6).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { theme ->
                            val c = theme.colours!!
                            Box(Modifier.size(188.dp, 130.dp).background(Color(c.background)).padding(8.dp)) {
                                Column(Modifier.background(Color(c.card)).padding(8.dp).fillMaxSize()) {
                                    Text(theme.displayName, color = Color(c.text), fontSize = 13.sp)
                                    Text("Quieter writing", color = Color(c.subtext), fontSize = 11.sp)
                                    Text("Accent", color = Color(c.accent), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `the dial is turned where it is pressed, and its gap belongs to its ends`() {
        val size = IntSize(200, 200)
        assertEquals(.5f, turned(Offset(100f, 10f), size), .01f, "the top is half way")
        assertEquals(1f, turned(Offset(130f, 190f), size), "right of the gap is the loud end")
        assertEquals(0f, turned(Offset(70f, 190f), size), "left of it the quiet one")
        assertEquals(1f / 6f, turned(Offset(10f, 100f), size), .01f)
    }
}
