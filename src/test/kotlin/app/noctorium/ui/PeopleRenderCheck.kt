package app.noctorium.ui

import androidx.compose.foundation.layout.Column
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
import app.noctorium.account.NoctoriumUser
import app.noctorium.core.Destination
import app.noctorium.desktopAppState
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import java.io.File
import kotlin.test.Test

/** Draws People and Listen Together, off screen: `./gradlew :test --tests "*PeopleRenderCheck*" -Dnoctorium.renderBars=build/bars`. */
class PeopleRenderCheck {

    @Test
    fun `people and rooms draw`() {
        val folder = System.getProperty("noctorium.renderBars")?.let(::File) ?: return
        folder.mkdirs()
        val state = desktopAppState()
        try {
            val scene = ImageComposeScene(720, 760, Density(1f)) {
                val preferences = state.settings.collectAsState().value.preferences
                MaterialTheme(colorScheme = noctoriumColorScheme(preferences.themeColours(), Color(preferences.resolvedAccent(null)))) {
                    Surface(Modifier.fillMaxSize()) { Column(Modifier.padding(16.dp)) {
                        PeopleCard(state, NoctoriumUser(id = 7, email = "robin@example.test", displayName = "Robin Vale", username = "robin", friends = 1, followers = 2, following = 1), false)
                        Column(Modifier.padding(top = 18.dp)) { TogetherCard(state) }
                    } }
                }
            }
            try {
                File(folder, "people.png").writeBytes(scene.render().encodeToData()!!.bytes)
            } finally {
                scene.close()
            }
            state.navigate(Destination.TOGETHER)
            val app = ImageComposeScene(1180, 760, Density(1f)) { NoctoriumApp(state) }
            try {
                app.render(0).close()
                File(folder, "together.png").writeBytes(app.render(2_000_000_000L).encodeToData()!!.bytes)
            } finally {
                app.close()
            }
        } finally {
            state.close()
        }
    }
}
