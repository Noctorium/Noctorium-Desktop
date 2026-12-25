package app.noctorium.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.noctorium.core.Destination
import app.noctorium.desktopAppState
import app.noctorium.language.Language
import app.noctorium.language.Languages
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import java.io.File
import kotlin.test.Test

/**
 * Every screen and every page of Settings in Russian, whose words are longer, to look for any that are cut off.
 * Off unless a folder is named, like [PlayerBarRenderCheck].
 */
class RussianRenderCheck {
    @Test
    fun `every page in Russian`() {
        val folder = System.getProperty("noctorium.renderBars")?.let(::File) ?: return
        val state = desktopAppState()
        Languages.use(Language.RUSSIAN)
        try {
            val tour = WindowTour(state, folder)
            tour.fill()
            tour.open()
            Destination.entries.forEach { tour.go(it); tour.capture("window-${it.name.lowercase()}", frames = 4) }
            tour.close()
            SettingsPage.entries.forEach { page ->
                val scene = ImageComposeScene(760, 1300, Density(1f)) {
                    val settings = state.settings.collectAsState().value
                    val preferences = settings.preferences
                    MaterialTheme(colorScheme = noctoriumColorScheme(preferences.themeColours(), Color(preferences.resolvedAccent(null)))) {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            Box(Modifier.padding(16.dp)) { SettingsPageContent(page, settings, state) }
                        }
                    }
                }
                try {
                    scene.render()
                    File(folder, "settings-${page.ordinal.toString().padStart(2, '0')}-${page.name.lowercase()}.png").writeBytes(scene.render().encodeToData()!!.bytes)
                } finally {
                    scene.close()
                }
            }
        } finally {
            Languages.use(Language.ENGLISH)
            state.close()
        }
    }
}