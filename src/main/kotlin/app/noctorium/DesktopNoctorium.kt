package app.noctorium

import app.noctorium.language.t
import app.noctorium.connect.DeviceKind
import app.noctorium.update.DesktopUpdateInstaller
import app.noctorium.core.AppState
import app.noctorium.discord.DiscordPresenceManager
import app.noctorium.frontend.BrowserControl
import app.noctorium.frontend.FrontEnds
import app.noctorium.downloads.AudioConverter
import app.noctorium.downloads.DownloadManager
import app.noctorium.platform.DesktopBridge
import app.noctorium.playback.AccountProbe
import app.noctorium.playback.MpvPlaybackEngine
import app.noctorium.playback.YtDlpService
import app.noctorium.auth.CefRequester
import app.noctorium.settings.SecureCredentialStore
import app.noctorium.settings.SettingsRepository
import app.noctorium.social.SoundCloudLikeClient
import app.noctorium.social.SoundCloudPlaylistClient

/**
 * The desktop's answers to everything `core` asks for.
 *
 * `AppState` has no platform defaults, on purpose: a default would have been silently wrong on one of the
 * two platforms, and a constructor that insists on being told which backend, which secret store and which
 * bridge it has is a cheap way never to wonder. This is where the desktop says so, once.
 */
fun desktopAppState(): AppState {
    val backend = YtDlpService()
    val downloads = DownloadManager(backend, converter = AudioConverter())
    // The Chromium that already signed the listener in, borrowed for the writes SoundCloud will not take
    // from anything else. Built on first use, so nothing is unpacked for somebody who never likes a track,
    // and null where this system has nowhere to keep a browser -- then the ordinary client is used and
    // SoundCloud refuses it, which is what it did before this existed.
    val soundCloudBrowser = SettingsRepository.defaultSettingsPath()?.parent
        ?.resolve("chromium")
        ?.let { CefRequester(it) }
    val computer = app.noctorium.playback.ChosenPlaybackEngine(
        standard = MpvPlaybackEngine(backend, downloadedFile = downloads::localFile, songCache = app.noctorium.playback.SongCache.inAppFolder(), songLevels = app.noctorium.playback.SongLevels.inAppFolder()),
        buildOurs = { app.noctorium.playback.NoctoriumPlaybackEngine(backend, downloadedFile = downloads::localFile, songCache = app.noctorium.playback.SongCache.inAppFolder()) },
    )
    // Inside the switch the web player's page drives, so a front-end can play through this computer or itself.
    val engine = app.noctorium.web.WebPlayer.engineFor(computer, backend, downloads::localFile, preferBrowser = false)
    return AppState(
        ytDlp = backend,
        credentials = SecureCredentialStore(),
        system = DesktopBridge(),
        downloads = downloads,
        // Handed the download library to consult, so a track kept on the disk plays from there and asks
        // the network for nothing.
        // The standard player, mpv, and Noctorium's own, built only if it is chosen.
        playbackEngine = engine,
        chosenPlayer = computer,
        accountProbe = AccountProbe(),
        discordPresence = DiscordPresenceManager(),
        // What this machine calls itself, which is what shows up in the list on the phone. See computerName
        // for why a Mac is asked for its sharing name rather than its host name.
        deviceName = { app.noctorium.platform.computerName() ?: t("This computer") },
        deviceKind = DeviceKind.DESKTOP,
        likeClient = SoundCloudLikeClient(soundCloudBrowser),
        playlistClient = SoundCloudPlaylistClient(soundCloudBrowser),
        updateInstaller = DesktopUpdateInstaller(),
    ).also {
        it.soundDecoder = { file -> app.noctorium.downloads.SoundDecoder.decode(file) }
        frontEnds = FrontEnds(it, engine, backend).also { frontEnds -> frontEnds.keepUpToDate() }
        browserControl = BrowserControl(frontEnds)
        overlayControl = app.noctorium.frontend.OverlayControl(frontEnds).also { control -> control.startIfEnabled() }
        remoteV2 = app.noctorium.frontend.RemoteV2(frontEnds).also { remote -> remote.startIfWanted() }
    }
}

/** The front-ends of the one AppState this app builds: see Settings › Front end. Set by [desktopAppState]. */
lateinit var frontEnds: FrontEnds
    private set

/** Settings › Control from a browser, over [frontEnds]' server. Set by [desktopAppState]. */
lateinit var browserControl: BrowserControl
    private set

/** Settings › Noctorium Overlay: on or off, and how it looks. Set by [desktopAppState]. */
lateinit var overlayControl: app.noctorium.frontend.OverlayControl
    private set

/** [overlayControl], or null where this app's AppState was not built (tests, previews). */
internal val overlayControlOrNull: app.noctorium.frontend.OverlayControl? get() = if (::overlayControl.isInitialized) overlayControl else null

/** Settings › Remote control's v2, Noctorium Remote. Set by [desktopAppState]. */
lateinit var remoteV2: app.noctorium.frontend.RemoteV2
    private set

/** [remoteV2], or null where this app's AppState was not built (tests, previews). */
internal val remoteV2OrNull: app.noctorium.frontend.RemoteV2? get() = if (::remoteV2.isInitialized) remoteV2 else null
