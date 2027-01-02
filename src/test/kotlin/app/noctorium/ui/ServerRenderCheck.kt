package app.noctorium.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.noctorium.account.NoctoriumServer
import app.noctorium.account.NoctoriumUser
import app.noctorium.account.PeopleState
import app.noctorium.account.Person
import app.noctorium.account.ServerChoice
import app.noctorium.core.AppState
import app.noctorium.core.NoctoriumAccountState
import app.noctorium.desktopAppState
import app.noctorium.language.Language
import app.noctorium.language.Languages
import app.noctorium.settings.ThemePreset
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import kotlin.test.Test

/**
 * Signing in with a server somebody else runs: Noctorium's own, one found, one in use, one that could not be reached, and
 * signed in to one; with an ordinary name and the longest there is. Off unless a folder is named:
 *
 *     ./gradlew :test --tests "*ServerRenderCheck*" -Dnoctorium.renderNew=build/server
 */
class ServerRenderCheck {
    private fun server(name: String, domain: String, signups: String) = NoctoriumServer(name, domain, "https://$domain", "https://$domain", "https://$domain/together", signups)

    @Test
    fun `choosing a server draws at every width`() {
        val folder = System.getProperty("noctorium.renderNew")?.let(::File) ?: return
        val bo = server("Bo's place", "music.example.com", "code")
        val long = server("The Extraordinarily Long Name Of A Server For Music Lovers!!", "a-very-long-subdomain-name.of-some-music-loving-people.example.com", "closed")
        try {
            for (language in listOf(Language.ENGLISH, Language.RUSSIAN)) for (width in listOf(520, 960, 1500)) {
                Languages.use(language)
                val name = "${language.name.lowercase().take(2)}-$width"
                shoot(folder, width, "own-$name", ServerChoice())
                shoot(folder, width, "found-$name", ServerChoice(found = bo))
                shoot(folder, width, "using-$name", ServerChoice(current = bo))
                shoot(folder, width, "long-$name", ServerChoice(current = long, found = long))
                shoot(folder, width, "in-$name", ServerChoice(current = long), signedIn = true)
                val far = Person("a_twenty_letter_name@${long.domain}", "Somebody With A Rather Long Name", followsYou = true, followers = 3, followed = 1)
                val found = listOf(Person("bo", "Bo"), Person("bo@music.example.com", "Bo Elsewhere", following = true, followsYou = true, friends = true), far)
                shoot(folder, width, "people-$name", ServerChoice(), signedIn = true, people = PeopleState(query = "bo", found = found, opened = far))
            }
            shoot(folder, 520, "problem", ServerChoice(problem = "There is no Noctorium server at ${long.domain}."))
        } finally {
            Languages.use(Language.ENGLISH)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun shoot(folder: File, width: Int, name: String, choice: ServerChoice, signedIn: Boolean = false, people: PeopleState? = null) {
        val state = desktopAppState()
        val tour = WindowTour(state, folder)
        fun <T> flow(name: String) = AppState::class.java.getDeclaredField(name).apply { isAccessible = true }.get(state) as MutableStateFlow<T>
        try {
            state.setAnimations(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            flow<ServerChoice>("mutableServer").value = choice
            val account = flow<NoctoriumAccountState>("mutableAccount")
            if (signedIn) account.value = account.value.copy(user = NoctoriumUser(1, "ada@example.invalid", "Ada Lovelace", username = "ada"))
            people?.let { flow<PeopleState>("mutablePeople").value = it }
            tour.open(width, 1000) {
                val preferences = state.settings.collectAsState().value.preferences
                MaterialTheme(noctoriumColorScheme(preferences.themeColours(), Color(preferences.resolvedAccent(null)))) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Column(Modifier.padding(20.dp)) { if (people != null) UsersResults(state) else NoctoriumAccountPanel(state) } }
                }
            }
            tour.capture(name, frames = 8)
        } finally {
            tour.close()
            state.close()
        }
    }
}