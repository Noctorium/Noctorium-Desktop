package app.noctorium.ui

import app.noctorium.core.AppState
import app.noctorium.core.ArtistDetails
import app.noctorium.core.Destination
import app.noctorium.desktopAppState
import app.noctorium.domain.Artist
import app.noctorium.domain.HomeSection
import app.noctorium.domain.Playlist
import app.noctorium.domain.ProviderType
import app.noctorium.domain.Track
import app.noctorium.history.historyDayLabel
import app.noctorium.language.Language
import app.noctorium.language.Languages
import app.noctorium.language.t
import app.noctorium.settings.NEW_RELEASES_ROWS
import app.noctorium.settings.ON_THIS_DAY_ROWS
import app.noctorium.settings.ThemePreset
import app.noctorium.social.FollowedArtist
import app.noctorium.social.KnownFollow
import java.io.File
import java.time.LocalDate
import kotlin.test.Test

/**
 * Follow on an artist's page, and Home's own rows, in narrow, medium and wide windows, in English and in Russian, with a
 * short name and a very long one. Off unless a folder is named:
 *
 *     ./gradlew :test --tests "*FollowRenderCheck*" -Dnoctorium.renderNew=build/follow
 */
class FollowRenderCheck {
    private fun song(n: Int, provider: ProviderType, title: String = "A song for the evening $n") = Track(
        provider, "follow-$n", title, listOf(Artist("someone-$n", "Someone $n", provider)), durationMs = 200_000, sourceUrl = "https://example.invalid/$n",
    )

    @Test
    fun `follow and the new rows draw at every width`() {
        val folder = System.getProperty("noctorium.renderNew")?.let(::File) ?: return
        try {
            for (language in listOf(Language.ENGLISH, Language.RUSSIAN)) for (width in listOf(640, 960, 1500)) {
                Languages.use(language)
                // One each: closing the window closes the state with it.
                val state = desktopAppState()
                val tour = WindowTour(state, folder)
                try {
                    draw(state, tour, width, "${language.name.lowercase().take(2)}-$width")
                } finally {
                    tour.close()
                    state.close()
                }
            }
        } finally {
            Languages.use(Language.ENGLISH)
        }
    }

    private fun draw(state: AppState, tour: WindowTour, width: Int, name: String) {
        val long = "The Somewhat Overlong Philharmonic Orchestra of Somewhere Else Entirely"
        state.setAnimations(false)
        state.setUpdateCheckOnLaunch(false)
        state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
        tour.open(width, 800)
        // What Home's own first reading finds would otherwise land on top of what is put there below.
        repeat(300) { if (state.ui.value.homeLoading) tour.settle(1) }
        tour.fill()
        for ((case, title, provider, note, followed) in listOf(
            Case("youtube", "Daft Punk", ProviderType.YOUTUBE_MUSIC, null, false),
            Case("refused", long, ProviderType.SOUNDCLOUD, t("{0} did not take it, so you follow {1} in Noctorium only. {2}", "SoundCloud", long, "SoundCloud refused (403)."), true),
            Case("deezer", "Odesza", ProviderType.DEEZER, null, false),
        )) {
            tour.library {
                it.copy(
                    openPlaylist = Playlist("artist:1", title, provider, tracks = (1..8).map { n -> song(n, provider) }),
                    openPlaylistLoading = false,
                    openArtist = ArtistDetails(
                        title, provider, followers = 7_220_000, pageUrl = "https://example.invalid/artist",
                        follow = KnownFollow(FollowedArtist(provider, title, "1"), reachesAccount = provider != ProviderType.DEEZER, onAccount = followed, note = note),
                    ),
                )
            }
            tour.go(Destination.LIBRARY)
            tour.capture("artist-$case-$name", frames = 6)
        }
        tour.library { it.copy(openPlaylist = null, openArtist = null) }
        val under = t("From the artists you follow")
        val today = LocalDate.now()
        tour.ui {
            it.copy(
                pinnedTracks = emptyList(),
                recentTracks = emptyList(),
                homeSections = listOf(
                    HomeSection(NEW_RELEASES_ROWS + "songs", t("New songs"), ProviderType.LOCAL, under, listOf(song(1, ProviderType.SOUNDCLOUD, "$long, Live"))),
                    HomeSection(NEW_RELEASES_ROWS + "albums", t("New albums and singles"), ProviderType.LOCAL, under, emptyList(), (1..3).map { n -> Playlist("album:$n", "Album $n", ProviderType.DEEZER, ownerName = long) }),
                    HomeSection(ON_THIS_DAY_ROWS + "month", t("A month ago today"), ProviderType.LOCAL, historyDayLabel(today.minusMonths(1), today), (2..9).map { n -> song(n, ProviderType.YOUTUBE_MUSIC) }),
                ),
            )
        }
        tour.go(Destination.HOME)
        tour.capture("home-$name", frames = 6)
        tour.settingsPage("BROWSING")
        tour.capture("parts-$name", frames = 8)
        tour.settingsPage("STARTUP", t("Say when an artist you follow has something new"))
        tour.capture("settings-$name", frames = 8)
    }
    private data class Case(val case: String, val title: String, val provider: ProviderType, val note: String?, val followed: Boolean)
}
