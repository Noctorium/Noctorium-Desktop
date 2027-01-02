package app.noctorium.ui

import app.noctorium.core.SearchMode
import app.noctorium.domain.Artist
import app.noctorium.domain.Playlist
import app.noctorium.domain.ProviderType
import app.noctorium.domain.Track
import app.noctorium.domain.isArtistPage
import app.noctorium.settings.HomePart
import app.noctorium.settings.SpotifyConnectionState
import app.noctorium.spotify.SpotifyDevice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The desktop's decisions about Spotify: where songs play and what each page says. */
class SpotifyUiTest {

    private fun track(id: String, provider: ProviderType) = Track(
        provider = provider,
        id = id,
        title = "Song $id",
        artists = listOf(Artist("a", "Someone", provider)),
        sourceUrl = "https://example.invalid/$id",
    )

    private val premium = SpotifyConnectionState(connected = true, accountName = "Sample Listener", canPlay = true, playsOnSpotify = true)

    // --- Where a song plays ---

    @Test
    fun `only a Spotify song, with Spotify songs set to play on Spotify, is on Spotify`() {
        assertTrue(playsOnSpotify(track("1", ProviderType.SPOTIFY), premium))
        assertFalse(playsOnSpotify(track("1", ProviderType.SPOTIFY), premium.copy(playsOnSpotify = false)))
        // A Spotify song played matched has become its YouTube recording by the time it plays.
        assertFalse(playsOnSpotify(track("1", ProviderType.YOUTUBE_MUSIC), premium))
        assertFalse(playsOnSpotify(null, premium))
    }

    // --- Spotify's page ---

    @Test
    fun `the Settings list says which Spotify sign-in is in use and where its songs play`() {
        assertEquals("Connect any account, or Premium to play on Spotify", spotifySummary(SpotifyConnectionState()))
        assertEquals("Waiting for Spotify…", spotifySummary(SpotifyConnectionState(connecting = true)))
        assertEquals("Reading Sample Listener's library", spotifySummary(SpotifyConnectionState(connected = true, accountName = "Sample Listener")))
        assertEquals("Sample Listener · Premium · songs play on Spotify", spotifySummary(premium))
        assertEquals("Premium · songs matched on YouTube Music", spotifySummary(premium.copy(accountName = "", playsOnSpotify = false)))
    }

    @Test
    fun `a device says what it is, and what Spotify said about it`() {
        assertEquals("Computer · playing now", spotifyDeviceLine(SpotifyDevice("a", "Studio Desk", "Computer", isActive = true)))
        assertEquals("Speaker · Spotify won't take commands for it", spotifyDeviceLine(SpotifyDevice("b", "Hall", "Speaker", isActive = false, isRestricted = true)))
        assertEquals("Smartphone", spotifyDeviceLine(SpotifyDevice("c", "Pocket Phone", "Smartphone", isActive = false)))
    }

    @Test
    fun `a chosen device missing from Spotify's list is noticed, and any active device never is`() {
        val devices = listOf(SpotifyDevice("a", "Studio Desk", "Computer", isActive = true))
        assertFalse(chosenDeviceAway(devices, "a"))
        assertTrue(chosenDeviceAway(devices, "gone"))
        assertFalse(chosenDeviceAway(devices, ""))
        assertFalse(chosenDeviceAway(emptyList(), ""))
    }

    // --- Songs that are not kept, hearts, and search ---

    @Test
    fun `each service says in its own words why its songs are not downloaded`() {
        assertEquals("Bandcamp songs are bought, not downloaded", notKeptReason(ProviderType.BANDCAMP))
        assertEquals("Open on Bandcamp", servicePageLabel(ProviderType.BANDCAMP))
        assertEquals("to buy", servicePageHint(ProviderType.BANDCAMP))
        assertNull(servicePageHint(ProviderType.DEEZER))
    }

    @Test
    fun `a heart says where the song goes`() {
        assertEquals("Save to Liked Songs on Spotify", likeLabel(ProviderType.SPOTIFY, liked = false))
        assertEquals("Remove from Liked Songs on Spotify", likeLabel(ProviderType.SPOTIFY, liked = true))
        assertEquals("Like on SoundCloud", likeLabel(ProviderType.SOUNDCLOUD, liked = false))
    }

    @Test
    fun `a heart with no account behind it is Noctorium's own`() {
        assertEquals("Add to Likes", likeLabel(ProviderType.SPOTIFY, liked = false, onService = false))
        assertEquals("Remove from Likes", likeLabel(ProviderType.BANDCAMP, liked = true, onService = false))
        assertEquals("Files on this computer cannot be liked", likeUnavailable(ProviderType.LOCAL))
    }

    @Test
    fun `services are named as a sentence names them`() {
        assertEquals("", servicesLine(emptyList()))
        assertEquals("Bandcamp", servicesLine(listOf("Bandcamp")))
        assertEquals("Bandcamp and Spotify", servicesLine(listOf("Bandcamp", "Spotify")))
        assertEquals("Bandcamp, Spotify and Deezer", servicesLine(listOf("Bandcamp", "Spotify", "Deezer")))
    }

    @Test
    fun `mixed search names exactly the services that will answer`() {
        assertEquals(
            "YouTube Music, YouTube videos, SoundCloud and Bandcamp results appear together.",
            searchHint(SearchMode.HYBRID, SpotifyConnectionState()),
        )
        // Spotify joins only while its songs play on Spotify -- the core's rules.
        assertEquals(
            "YouTube Music, YouTube videos, SoundCloud, Bandcamp and Spotify results appear together.",
            searchHint(SearchMode.HYBRID, premium),
        )
        assertEquals(
            "YouTube Music, YouTube videos, SoundCloud and Bandcamp results appear together.",
            searchHint(SearchMode.HYBRID, premium.copy(playsOnSpotify = false)),
        )
    }

    @Test
    fun `searching one service that needs a sign-in says so first`() {
        assertTrue(searchHint(SearchMode.SPOTIFY, SpotifyConnectionState()).startsWith("Connect Spotify"))
        assertEquals("Only Spotify results will appear.", searchHint(SearchMode.SPOTIFY, premium))
    }

    @Test
    fun `artists from Bandcamp and Spotify are told apart from their albums`() {
        assertTrue(Playlist("band:1", "Sample Band", ProviderType.BANDCAMP).isArtistPage())
        assertTrue(Playlist("artist:0sampleartist00000000", "Sample Artist", ProviderType.SPOTIFY, ownerName = "Artist").isArtistPage())
        assertFalse(Playlist("album:1:2", "Sample Album", ProviderType.BANDCAMP).isArtistPage())
        assertFalse(Playlist("album:0samplealbum000000000", "Sample Album", ProviderType.SPOTIFY).isArtistPage())
        // Somebody else's id that happens to start the same way is no artist of Spotify's.
        assertFalse(Playlist("artist:x", "Sample", ProviderType.YOUTUBE_MUSIC).isArtistPage())
    }

    // --- Home ---

    @Test
    fun `Spotify is among the parts of Home that are a service's rows`() {
        assertEquals(
            setOf(
                HomePart.YOUTUBE_MUSIC, HomePart.SOUNDCLOUD, HomePart.BANDCAMP, HomePart.SPOTIFY,
                HomePart.DEEZER, HomePart.TIDAL, HomePart.APPLE_MUSIC,
            ),
            SERVICE_HOME_PARTS,
        )
    }
}
