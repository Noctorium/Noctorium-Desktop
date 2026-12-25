package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Web
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WarningAmber
import app.noctorium.ui.icons.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.core.Destination
import app.noctorium.domain.ProviderType
import app.noctorium.domain.betaWarning
import app.noctorium.playback.PlaybackToolInstaller
import app.noctorium.settings.AccountConnectionStatus
import app.noctorium.settings.ScrobbleConnectionStatus
import app.noctorium.settings.SettingsState
import app.noctorium.settings.nowPlayingBackdrop
import app.noctorium.widgets.StreamWidgetStatus
import app.noctorium.ui.skins.BrowsingPane
import app.noctorium.ui.skins.ControlPanelItem
import app.noctorium.ui.skins.HeadingRule
import app.noctorium.ui.skins.IconButton
import app.noctorium.ui.skins.InfoBar
import app.noctorium.ui.skins.ScreenTitle
import app.noctorium.ui.skins.Surface
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.classicScrollbar
import app.noctorium.ui.skins.scrollingPage
import app.noctorium.ui.skins.skinned
import app.noctorium.ui.skins.skin
import app.noctorium.ui.skins.Luna
import app.noctorium.settings.ThemeSkin
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background

/*
 * Settings: a home with every page on it, grouped into what each is about, and a search box above them that finds
 * any one setting by name, by what it does or by what people call it, and goes straight to it.
 */

/** The groups the pages of Settings come in, in the order the home shows them. */
internal enum class SettingsSection(title: String, description: String) {
    YOU("You", "Your account and your profile"),
    LOOK("Look", "Colours, type, the player bar, now playing and Home"),
    LISTENING("Listening", "How the music sounds, and how it goes on"),
    SERVICES("Services", "Where the music comes from, and who hears about it"),
    DEVICE("This device", "This computer: starting up, the keyboard, files and the tools that play"),
    ABOUT("About", "Noctorium itself"),
    ;

    private val titleInEnglish = title
    val title: String get() = t(titleInEnglish)
    private val descriptionInEnglish = description
    val description: String get() = t(descriptionInEnglish)
}

/**
 * Every page of Settings, in its section.
 *
 * Customization used to be one page, so long that a setting near its foot was a minute's scrolling away; it is
 * the five pages of Look now. [title] heads the page and names it in the search's results.
 */
internal enum class SettingsPage(title: String, val section: SettingsSection) {
    ACCOUNT("Noctorium account", SettingsSection.YOU),
    PROFILE("Your Noctorium profile", SettingsSection.YOU),
    NOCTORIUM_PLAYLISTS("Noctorium playlists", SettingsSection.YOU),
    BACKUP("Backup and sync", SettingsSection.YOU),
    THEME("Theme and colours", SettingsSection.LOOK),
    TEXT("Typeface and text", SettingsSection.LOOK),
    PLAYER_BAR("Player bar", SettingsSection.LOOK),
    NOW_PLAYING("Now playing", SettingsSection.LOOK),
    BROWSING("Home and browsing", SettingsSection.LOOK),
    FRONT_END("Front end", SettingsSection.LOOK),
    BROWSER_CONTROL("Control from a browser", SettingsSection.LOOK),
    OVERLAY("Noctorium Overlay", SettingsSection.LOOK),
    SOUND("Sound", SettingsSection.LISTENING),
    PLAYBACK_QUEUE("Playback and queue", SettingsSection.LISTENING),
    ENGINE("Engine and song cache", SettingsSection.LISTENING),
    LYRICS("Lyrics providers", SettingsSection.LISTENING),
    YOUTUBE("YouTube Music account", SettingsSection.SERVICES),
    SOUNDCLOUD("SoundCloud account", SettingsSection.SERVICES),
    SPOTIFY("Spotify library", SettingsSection.SERVICES),
    BANDCAMP("Bandcamp", SettingsSection.SERVICES),
    APPLE_MUSIC("Apple Music", SettingsSection.SERVICES),
    DEEZER("Deezer", SettingsSection.SERVICES),
    TIDAL("Tidal", SettingsSection.SERVICES),
    SCROBBLING("Scrobbling", SettingsSection.SERVICES),
    DISCORD("Discord Rich Presence", SettingsSection.SERVICES),
    STREAM_WIDGETS("Stream widgets", SettingsSection.SERVICES),
    STARTUP("Startup and tray", SettingsSection.DEVICE),
    SHORTCUTS("Keyboard shortcuts", SettingsSection.DEVICE),
    REMOTE_CONTROL("Remote control", SettingsSection.DEVICE),
    DOWNLOADS("Saving music", SettingsSection.DEVICE),
    PLAYBACK_TOOLS("Playback tools", SettingsSection.DEVICE),
    UPDATES("Updates", SettingsSection.ABOUT),
    EXPERIMENTAL("Experimental", SettingsSection.ABOUT),
    DIAGNOSTICS("Diagnostics", SettingsSection.ABOUT),
    ;

    private val titleInEnglish = title
    val title: String get() = t(titleInEnglish)

    /** Where it lives, as the search shows it: "Look › Player bar". */
    val path: String get() = "${section.title} › $title"

    /** The music service this page signs in to or sets up, for the pages that are one service's; null for the rest. */
    val service: ProviderType?
        get() = when (this) {
            YOUTUBE -> ProviderType.YOUTUBE_MUSIC
            SOUNDCLOUD -> ProviderType.SOUNDCLOUD
            SPOTIFY -> ProviderType.SPOTIFY
            BANDCAMP -> ProviderType.BANDCAMP
            APPLE_MUSIC -> ProviderType.APPLE_MUSIC
            DEEZER -> ProviderType.DEEZER
            TIDAL -> ProviderType.TIDAL
            else -> null
        }
}

/** A page something elsewhere has asked for and the setting on it to show -- or, with no page, a search to show. */
private data class SettingsRequest(val page: SettingsPage?, val anchor: String?, val query: String? = null)

/**
 * A settings page something elsewhere has asked for.
 *
 * Which page is open is local to [SettingsScreen] and should stay that way -- but the banner shown when
 * mpv is missing has to be able to land on the page that fixes it, rather than on the settings list with
 * an instruction to go looking. Read once and cleared, so it cannot pin the screen open.
 */
private var pendingSettingsPage: SettingsRequest? = null

/** Counts the pages asked for, so that a Settings screen already open goes to one as well. */
private val settingsPageAsked = mutableIntStateOf(0)

/** Opens Settings at [page], and lights up the setting called [anchor] on it if one is named. */
internal fun openSettingsPage(state: AppState, page: SettingsPage, anchor: String? = null) {
    pendingSettingsPage = SettingsRequest(page, anchor)
    settingsPageAsked.intValue++
    state.navigate(Destination.SETTINGS)
}

/** Opens Settings with [query] in its search box, and the caret there to go on typing. */
internal fun openSettingsSearch(state: AppState, query: String) {
    pendingSettingsPage = SettingsRequest(null, null, query)
    settingsPageAsked.intValue++
    state.navigate(Destination.SETTINGS)
}

/**
 * Settings, open at the player bar's page: where the taskbar's own menu sends "Properties", as Windows' taskbar
 * sent its Properties to the taskbar's settings. Settings may be open already, at another page, and goes there too.
 */
internal fun openCustomization(state: AppState) = openSettingsPage(state, SettingsPage.PLAYER_BAR)

/** The editor page open, if one is: kept here so the window's tours can open one too. */
internal val openEditorPage = mutableStateOf<PlayerEditorKind?>(null)

@Composable
internal fun SettingsScreen(state: AppState) {
    val settings by state.settings.collectAsState()
    val first = remember { pendingSettingsPage.also { pendingSettingsPage = null } }
    var page by remember { mutableStateOf(first?.page) }
    // The setting to show on the page, and a count of the times one was asked for, so the same one asked for
    // twice is shown twice.
    var anchor by remember { mutableStateOf(first?.anchor) }
    var request by remember { mutableIntStateOf(if (first?.anchor != null) 1 else 0) }
    // Kept while a page is open, so coming back from a setting the search found shows the same results again.
    var query by remember { mutableStateOf(first?.query.orEmpty()) }
    // Counts the times the box was asked to take the caret: a search asked for from elsewhere goes on in it.
    var typeHere by remember { mutableIntStateOf(if (first?.query != null) 1 else 0) }
    val asked by settingsPageAsked
    LaunchedEffect(asked) {
        pendingSettingsPage?.let {
            page = it.page
            anchor = it.anchor
            request++
            it.query?.let { asked -> query = asked; typeHere++ }
            pendingSettingsPage = null
        }
    }
    var editor by openEditorPage
    val open: (SettingsPage, String?) -> Unit = { to, setting ->
        page = to
        anchor = setting
        request++
        // The search's "Customize player bar" and "Customize Now playing" go straight into their pages.
        editor = PlayerEditorKind.entries.firstOrNull { it.title == setting && it.page == to }
    }
    // Going into a page and back out again slides, the way a phone's settings do, rather than cutting.
    MotionContent(page, Modifier.fillMaxSize(), kind = MotionKind.PAGE, forward = { _, to -> to != null }) { shown ->
        if (shown != null) {
            // An editor page is a page further in, opened from the page it belongs to and going back to it.
            MotionContent(editor?.takeIf { it.page == shown }, Modifier.fillMaxSize(), kind = MotionKind.PAGE, forward = { _, to -> to != null }) { editing ->
                if (editing != null) {
                    PlayerEditorPage(editing, state) { editor = null }
                } else {
                    SettingsDetailHeader(shown, { page = null; anchor = null; editor = null }) {
                        CompositionLocalProvider(
                            LocalSettingsAnchors provides SettingsAnchors(anchor, request),
                            LocalOpenEditor provides { editor = it },
                        ) {
                            SettingsPageContent(shown, settings, state)
                        }
                    }
                }
            }
        } else {
            // A Control Panel, in a folder's white pane, under a Windows skin; the pages are property sheets.
            BrowsingPane { SettingsHome(settings, state, query, { query = it }, open, typeHere) }
        }
    }
}

/**
 * What each page is: the panel that draws it, under the beta warning for a service still in beta.
 *
 * The warning goes here, above the panel and outside its scrolling, rather than into each service's page: every
 * page of a service in beta then says it the same way and in the same place, and goes on saying it while the page
 * under it is scrolled to the sign-in -- and a service's page cannot be added without it.
 */
@Composable
internal fun SettingsPageContent(page: SettingsPage, settings: SettingsState, state: AppState) {
    val warning = page.service?.betaWarning
    if (warning == null) {
        SettingsPagePanel(page, settings, state)
        return
    }
    Column(Modifier.fillMaxSize()) {
        BetaNotice(warning)
        Spacer(Modifier.height(if (skinned()) 8.dp else 12.dp))
        Box(Modifier.weight(1f)) { SettingsPagePanel(page, settings, state) }
    }
}

/**
 * The warning above the sign-in or setup of a service in beta: [warning] is the core's own words
 * ([ProviderType.betaWarning]), which every player shows. A notice on the page rather than a dialog to be clicked
 * away, since what it says stays true for as long as the service is used.
 *
 * In the colour the pages already give what to keep in mind -- Material's tertiary, on a wash of it -- with the
 * warning sign. Under a Windows skin it is the information bar, whose pale yellow was that desktop's own colour
 * for a warning, with the sign in a dark amber that reads on it.
 */
@Composable
internal fun BetaNotice(warning: String) {
    if (skinned()) {
        Box(Modifier.widthIn(max = 720.dp)) { InfoBar(Icons.Default.WarningAmber, warning, CLASSIC_WARNING_SIGN) }
        return
    }
    val tint = MaterialTheme.colorScheme.tertiary
    Surface(
        color = tint.copy(alpha = .12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = .5f)),
        modifier = Modifier.widthIn(max = 720.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.WarningAmber, null, Modifier.size(20.dp), tint = tint)
            Spacer(Modifier.width(11.dp))
            SelectionContainer(Modifier.weight(1f)) { Text(betaWarningText(warning), fontSize = 12.sp) }
        }
    }
}

/** The warning sign on a Windows skin's pale yellow information bar: amber dark enough to be seen on it. */
internal val CLASSIC_WARNING_SIGN = Color(0xFF9A6400)

/**
 * [warning] with the words before its first colon -- "In beta" -- in bold, so the notice says what it is about
 * before it says the rest. Written as it is when there is no colon to go by.
 */
internal fun betaWarningText(warning: String): AnnotatedString = buildAnnotatedString {
    val head = warning.substringBefore(": ", missingDelimiterValue = "")
    if (head.isEmpty()) {
        append(warning)
        return@buildAnnotatedString
    }
    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("$head:") }
    append(" ")
    append(warning.substringAfter(": "))
}

/** What each page's panel is, under the warning when there is one. */
@Composable
private fun SettingsPagePanel(page: SettingsPage, settings: SettingsState, state: AppState) {
    when (page) {
        SettingsPage.ACCOUNT -> NoctoriumAccountPanel(state)
        SettingsPage.PROFILE -> ProfileSettingsPanel(settings.preferences, state)
        SettingsPage.NOCTORIUM_PLAYLISTS -> NoctoriumPlaylistsSettingsPanel(settings.preferences, state)
        SettingsPage.BACKUP -> BackupSettingsPanel(settings.preferences, state)
        SettingsPage.THEME -> ThemeSettingsPanel(settings.preferences, state)
        SettingsPage.TEXT -> TextSettingsPanel(settings.preferences, state)
        SettingsPage.PLAYER_BAR -> PlayerBarSettingsPanel(settings.preferences, state)
        SettingsPage.NOW_PLAYING -> NowPlayingSettingsPanel(settings.preferences, state)
        SettingsPage.BROWSING -> BrowsingSettingsPanel(settings.preferences, state)
        SettingsPage.FRONT_END -> FrontEndSettingsPanel()
        SettingsPage.BROWSER_CONTROL -> BrowserControlPanel()
        SettingsPage.OVERLAY -> OverlayPanel()
        SettingsPage.SOUND -> SoundSettingsPanel(settings.preferences, state)
        SettingsPage.PLAYBACK_QUEUE -> PlaybackQueueSettingsPanel(settings.preferences, state)
        SettingsPage.ENGINE -> SettingsPageColumn {
            EngineCard(settings.preferences, state)
            PlayerCard(settings.preferences, state)
            SongCacheCard(settings.preferences, state)
        }
        SettingsPage.LYRICS -> LyricsSettingsPanel(settings.preferences, state)
        SettingsPage.YOUTUBE -> YouTubeAccountPanel(settings, state)
        SettingsPage.SOUNDCLOUD -> AccountConnectionPanel(
            ProviderType.SOUNDCLOUD,
            settings.preferences.soundCloudCookies,
            settings.soundCloudAccount,
            state,
            settings.preferences.soundCloudUsername,
        )
        SettingsPage.SPOTIFY -> SpotifySettingsPanel(settings, state)
        SettingsPage.BANDCAMP -> BandcampSettingsPanel(settings, state)
        SettingsPage.APPLE_MUSIC -> AppleMusicSettingsPanel(settings, state)
        SettingsPage.DEEZER -> DeezerSettingsPanel(settings, state)
        SettingsPage.TIDAL -> TidalSettingsPanel(settings, state)
        SettingsPage.SCROBBLING -> ScrobblingSettingsPanel(settings, state)
        SettingsPage.DISCORD -> DiscordSettingsPanel(settings.preferences, state)
        SettingsPage.STREAM_WIDGETS -> StreamWidgetsSettingsPanel(settings.preferences.streamWidgets, state)
        SettingsPage.STARTUP -> StartupSettingsPanel(settings.preferences, state)
        SettingsPage.SHORTCUTS -> ShortcutsSettingsPanel(settings.preferences, state)
        SettingsPage.REMOTE_CONTROL -> RemoteControlSettingsPanel(settings.preferences.remoteControl, state)
        SettingsPage.DOWNLOADS -> SettingsPageColumn { SettingsPanelCard { SaveMusicSetting(settings.preferences, state, boxed = true) } }
        SettingsPage.PLAYBACK_TOOLS -> PlaybackToolsPanel()
        SettingsPage.UPDATES -> UpdatePanel(state)
        SettingsPage.EXPERIMENTAL -> ExperimentalSettingsPanel(settings.preferences, state)
        SettingsPage.DIAGNOSTICS -> DiagnosticsPanel(settings, state)
    }
}

/** A page of cards, one under another, scrolling as one: what most pages of Settings are. */
@Composable
internal fun SettingsPageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().scrollingPage().padding(bottom = chromeBottom()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/**
 * The home of Settings: its title, the search box, and every page under the section it belongs to -- or, while
 * something is typed in the box, the settings that match it.
 */
@Composable
private fun SettingsHome(
    settings: SettingsState,
    state: AppState,
    query: String,
    search: (String) -> Unit,
    open: (SettingsPage, String?) -> Unit,
    typeHere: Int = 0,
) {
    val list = rememberLazyListState()
    val classic = skinned()
    val matches = remember(query) { SettingsIndex.search(query) }
    var selected by remember(query) { mutableIntStateOf(0) }
    // The arrows can choose a setting below the fold; the list follows, keeping the chosen one in view.
    LaunchedEffect(selected, query) {
        if (query.isBlank()) return@LaunchedEffect
        val row = (if (settings.message != null) 3 else 2) + selected
        val shown = list.layoutInfo.visibleItemsInfo.filter { it.offset >= 0 && it.offset + it.size <= list.layoutInfo.viewportEndOffset }.map { it.index }
        if (row !in shown) list.animateScrollToItem((row - 3).coerceAtLeast(0))
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Two pages to a row where the window has the room, three under a Windows skin, whose items are smaller.
        val width = maxWidth - 60.dp
        val columns = when {
            classic && width >= 900.dp -> 3
            width >= 720.dp -> 2
            else -> 1
        }
        LazyColumn(
            Modifier.fillMaxSize().classicScrollbar(list).padding(horizontal = 30.dp),
            state = list,
            contentPadding = chromePadding(top = 26.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(if (classic) 2.dp else 10.dp),
        ) {
            item {
                ScreenTitle(t("Settings"), 34.sp)
                Text(t("Accounts, services and how Noctorium behaves."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Spacer(Modifier.height(if (classic) 10.dp else 14.dp))
                SettingsSearchBox(query, search, matches, selected, { selected = it }, open, go = state::navigate, typeHere = typeHere)
                Spacer(Modifier.height(if (classic) 6.dp else 4.dp))
            }
            settings.message?.let { message ->
                item { SettingsMessage(message, state) }
            }
            if (query.isNotBlank()) {
                settingsResults(query, matches, selected, open, go = state::navigate)
            } else {
                SettingsSection.entries.forEach { section ->
                    item(key = "section-${section.name}") { SectionHeading(section) }
                    SettingsPage.entries.filter { it.section == section }.chunked(columns).forEach { row ->
                        item(key = "row-${row.first().name}") {
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(if (classic) 4.dp else 10.dp)) {
                                row.forEach { page ->
                                    Box(Modifier.weight(1f).fillMaxHeight()) { SettingsTile(page, settings, state) { open(page, null) } }
                                }
                                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The note the settings leave after something changed, such as an account connected. */
@Composable
private fun SettingsMessage(message: String, state: AppState) {
    if (skinned()) {
        InfoBar(Icons.Default.CheckCircle, message, MaterialTheme.colorScheme.primary, state::clearSettingsMessage)
        return
    }
    Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .55f), shape = RoundedCornerShape(11.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(9.dp)); Text(message, Modifier.weight(1f), fontSize = 12.sp)
            IconButton(state::clearSettingsMessage, Modifier.size(28.dp)) { Icon(Icons.Default.Close, t("Dismiss"), Modifier.size(16.dp)) }
        }
    }
}

/**
 * A section's name over its pages: in small capitals as the sidebar labels its groups, or, under a Windows skin,
 * bold over the rule a folder's web view drew under its headings.
 */
@Composable
private fun SectionHeading(section: SettingsSection) {
    if (skinned()) {
        // XP wrote a folder's headings in its own blue over a pale rule; 98 over the rule from the title bar's navy.
        val xp = skin() == ThemeSkin.WINDOWS_XP
        Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(section.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (xp) Luna.GroupTitle else Color.Unspecified)
                Spacer(Modifier.width(8.dp))
                Text(section.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(3.dp))
            if (xp) Box(Modifier.fillMaxWidth().height(1.dp).background(Luna.GroupEdge)) else HeadingRule()
        }
        return
    }
    Row(Modifier.padding(top = 16.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            section.title.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.width(10.dp))
        Text(section.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A page's picture, on its tile and beside its settings in the search's results. */
internal fun SettingsPage.icon(): ImageVector = when (this) {
    SettingsPage.ACCOUNT -> Icons.Default.Insights
    SettingsPage.PROFILE -> Icons.Default.AccountCircle
    SettingsPage.NOCTORIUM_PLAYLISTS -> Icons.Default.CloudSync
    SettingsPage.BACKUP -> Icons.Default.Save
    SettingsPage.THEME -> Icons.Default.Palette
    SettingsPage.TEXT -> Icons.Default.TextFields
    SettingsPage.PLAYER_BAR -> Icons.Default.Tune
    SettingsPage.NOW_PLAYING -> Icons.Default.Album
    SettingsPage.BROWSING -> Icons.Default.GridView
    SettingsPage.FRONT_END -> Icons.Default.Web
    SettingsPage.BROWSER_CONTROL -> Icons.Default.SettingsRemote
    SettingsPage.OVERLAY -> Icons.Default.PictureInPictureAlt
    SettingsPage.SOUND -> Icons.Default.Equalizer
    SettingsPage.PLAYBACK_QUEUE -> Icons.AutoMirrored.Filled.QueueMusic
    SettingsPage.ENGINE -> Icons.Default.Bolt
    SettingsPage.LYRICS -> Icons.Default.Lyrics
    SettingsPage.YOUTUBE -> Icons.Default.PlayCircle
    SettingsPage.SOUNDCLOUD -> Icons.Default.Cloud
    SettingsPage.SPOTIFY -> Icons.Default.LibraryMusic
    SettingsPage.BANDCAMP -> Icons.Default.Album
    SettingsPage.APPLE_MUSIC -> Icons.Default.MusicNote
    SettingsPage.DEEZER -> Icons.Default.GraphicEq
    SettingsPage.TIDAL -> Icons.Default.Radio
    SettingsPage.SCROBBLING -> Icons.Default.History
    SettingsPage.DISCORD -> Icons.Default.SportsEsports
    SettingsPage.STREAM_WIDGETS -> Icons.Default.Tv
    SettingsPage.STARTUP -> Icons.Default.PowerSettingsNew
    SettingsPage.SHORTCUTS -> Icons.Default.Keyboard
    SettingsPage.REMOTE_CONTROL -> Icons.Default.SettingsRemote
    SettingsPage.DOWNLOADS -> Icons.Default.SaveAlt
    SettingsPage.PLAYBACK_TOOLS -> Icons.Default.Extension
    SettingsPage.UPDATES -> Icons.Default.SystemUpdateAlt
    SettingsPage.EXPERIMENTAL -> Icons.Default.Terminal
    SettingsPage.DIAGNOSTICS -> Icons.Default.MonitorHeart
}

/** What a page's tile says: its name -- the account's and the profile's are the listener's own -- what it holds, and whether it is on. */
private data class TileText(val title: String, val subtitle: String, val active: Boolean = false)

@Composable
private fun tileText(page: SettingsPage, settings: SettingsState, state: AppState): TileText {
    val preferences = settings.preferences
    return when (page) {
        SettingsPage.ACCOUNT -> {
            val account by state.account.collectAsState()
            TileText(
                account.user?.displayName ?: t("Noctorium account"),
                if (account.signedIn) {
                    t("{0} streamed · {1} different · {2} listened", account.stats.streams, account.stats.uniqueTracks, formatHours(account.stats.hours))
                } else {
                    t("Sign in to count what you listen to")
                },
            )
        }
        // The history is on the profile's page, so the tile says so: it is where somebody looks for what they played.
        SettingsPage.PROFILE -> TileText(preferences.profileName, t("Your local profile and history"))
        SettingsPage.BACKUP -> TileText(page.title, if (preferences.settingsSync) t("The same settings on every device") else t("Your settings in a file, or on every device"), preferences.settingsSync)
        SettingsPage.NOCTORIUM_PLAYLISTS -> {
            val sync by state.playlistSyncState.collectAsState()
            TileText(page.title, noctoriumPlaylistsSubtitle(sync), sync.kind != app.noctorium.playlists.PlaylistCloudKind.NONE && sync.problem == null)
        }
        SettingsPage.THEME -> TileText(page.title, t("{0} · accent: {1}", preferences.theme.displayName, preferences.accent.displayName.lowercase()))
        SettingsPage.TEXT -> TileText(page.title, t("{0} typeface · {1} size", preferences.font.displayName, preferences.textSize.displayName.lowercase()))
        SettingsPage.PLAYER_BAR -> TileText(
            page.title,
            t("{0}, {1} · {2} seek bar", preferences.playerBarStyle.displayName, preferences.playerBarPosition.displayName.lowercase(), preferences.progressBarStyle.displayName),
        )
        SettingsPage.NOW_PLAYING -> TileText(
            page.title,
            t("{0} · {1} backdrop · lyrics", preferences.desktop.nowPlaying.layout.displayName, preferences.nowPlayingBackdrop.displayName.lowercase()),
        )
        SettingsPage.BROWSING -> TileText(page.title, t("Cards, badges, what Home shows and the sidebar"))
        SettingsPage.FRONT_END -> TileText(page.title, t("Electron, Tauri, Noctorium Rust and more: other looks over this app"))
        SettingsPage.BROWSER_CONTROL -> TileText(page.title, t("This player in a browser on this computer, such as a game's"))
        SettingsPage.OVERLAY -> TileText(page.title, t("A small player over games, on or off, shaped your way"))
        // Its own page rather than a card under Look: how the music sounds is not how Noctorium looks, and
        // somebody looking for an equaliser looks for the word Sound.
        SettingsPage.SOUND -> TileText(
            page.title,
            if (preferences.equalizer.enabled) t("Equaliser on · {0}", preferences.equalizer.preset.displayName) else t("Equaliser off"),
            preferences.equalizer.enabled,
        )
        // Beside Sound, as how the music goes on rather than how it sounds: its speed, what follows the
        // queue, whether the queue is kept, and how the sleep timer ends it.
        SettingsPage.PLAYBACK_QUEUE -> TileText(page.title, playbackSummary(preferences))
        SettingsPage.ENGINE -> TileText(
            page.title,
            (if (preferences.noctoriumEngine) t("Noctorium engine") else t("Original engine")) +
                (if (preferences.noctoriumPlayer) t(" · Noctorium player") else "") +
                (if (preferences.songCache) t(" · song cache on") else t(" · song cache off")),
            preferences.noctoriumEngine,
        )
        SettingsPage.LYRICS -> TileText(
            page.title,
            preferences.lyricsProvider?.let { t("Opens on {0} · 8 sources", it.displayName) } ?: t("LRCLIB, Better Lyrics, Genius and 5 more"),
        )
        SettingsPage.YOUTUBE -> TileText(
            "YouTube Music",
            accountSummary(preferences.youtubeCookies, settings.youtubeAccount),
            settings.youtubeAccount.status == AccountConnectionStatus.CONNECTED,
        )
        SettingsPage.SOUNDCLOUD -> TileText(
            "SoundCloud",
            accountSummary(preferences.soundCloudCookies, settings.soundCloudAccount),
            settings.soundCloudAccount.status == AccountConnectionStatus.CONNECTED,
        )
        SettingsPage.SPOTIFY -> {
            // What its data download made, which lives with the playlists made here rather than in the settings.
            val library by state.library.collectAsState()
            TileText(page.title, spotifySummary(settings.spotify, spotifyImportedCount(library.localPlaylists)), settings.spotify.connected)
        }
        SettingsPage.BANDCAMP -> TileText(page.title, bandcampSummary(preferences.bandcampUsername, settings.bandcamp), preferences.bandcampUsername.isNotBlank())
        SettingsPage.APPLE_MUSIC -> TileText(page.title, appleMusicSummary(settings.appleMusic), settings.appleMusic.connected)
        SettingsPage.DEEZER -> TileText(page.title, deezerSummary(settings.deezer), settings.deezer.found)
        SettingsPage.TIDAL -> TileText(page.title, tidalSummary(settings.tidal), settings.tidal.connected)
        SettingsPage.SCROBBLING -> {
            // The services by name, now that there are three: the same name signed in to two of them said nothing.
            val connected = listOf(
                "Last.fm" to settings.scrobbling.lastFm,
                "Libre.fm" to settings.scrobbling.libreFm,
                "ListenBrainz" to settings.scrobbling.listenBrainz,
            ).filter { (_, service) -> service.status == ScrobbleConnectionStatus.CONNECTED }.map { it.first }
            TileText(page.title, if (connected.isEmpty()) t("Connect Last.fm, Libre.fm or ListenBrainz") else t("Connected: {0}", connected.joinToString()), connected.isNotEmpty())
        }
        SettingsPage.DISCORD -> {
            // Read from the live setting. This once read the field that only exists to carry a choice over
            // from an older build, which is never written and so always said Disabled however it was set.
            val discord = preferences.discord
            TileText(page.title, if (discord.enabled) t("Enabled · {0}", discord.timestamps.displayName) else t("Disabled"), discord.enabled)
        }
        SettingsPage.STREAM_WIDGETS -> {
            // What the server is doing, not only the switch: on, but unable to start, is not the same as on.
            val status by state.streamWidgets.collectAsState()
            val widgets = preferences.streamWidgets
            TileText(page.title, streamWidgetsSummary(widgets, status), widgets.enabled && status is StreamWidgetStatus.Running)
        }
        SettingsPage.STARTUP -> TileText(page.title, startupSubtitle(preferences))
        SettingsPage.SHORTCUTS -> TileText(page.title, shortcutsSubtitle(preferences.desktop.shortcuts), preferences.desktop.shortcuts.globalEnabled)
        SettingsPage.REMOTE_CONTROL -> {
            val status by state.remoteControl.collectAsState()
            val remote = preferences.remoteControl
            TileText(page.title, remoteControlSummary(remote, status), remote.enabled && status is app.noctorium.remote.RemoteControlStatus.Running)
        }
        SettingsPage.DOWNLOADS -> TileText(
            page.title,
            preferences.exportFolder.ifBlank { null }?.let { t("Into {0}", it) } ?: t("Onto your desktop, as MP3 where it can"),
        )
        SettingsPage.PLAYBACK_TOOLS -> TileText(page.title, playbackToolsSubtitle())
        SettingsPage.UPDATES -> TileText(page.title, updatesSubtitle(state))
        SettingsPage.EXPERIMENTAL -> TileText(page.title, t("Codes, for things that are not settings yet"))
        SettingsPage.DIAGNOSTICS -> TileText(page.title, t("Check yt-dlp, mpv and storage"))
    }
}

/** The state of the two programs playback depends on, on the tile rather than one click inside it. */
@Composable
private fun playbackToolsSubtitle(): String {
    val tools by PlaybackToolInstaller.state.collectAsState()
    val installing = tools.installing
    return when {
        installing != null -> t("Installing {0}…", installing.displayName)
        tools.tools.isEmpty() -> t("yt-dlp and mpv")
        tools.missingRequired.isNotEmpty() ->
            tools.missingRequired.joinToString(t(" and ")) { it.displayName } + t(" is missing")
        else -> t("yt-dlp and mpv are ready")
    }
}

/** Says on the tile itself when there is something new, so it is not hidden one click away. */
@Composable
private fun updatesSubtitle(state: AppState): String {
    val updates by state.updates.collectAsState()
    val available = updates.available
    return when {
        available != null -> t("Noctorium {0} is available", available.version)
        updates.currentVersion.isNotBlank() -> t("You have {0}", updates.currentVersion)
        else -> t("Check for a newer Noctorium")
    }
}

/** A page's tile on the home: its picture, its name and what it holds, and a tick where it is on or signed in. */
@Composable
private fun SettingsTile(page: SettingsPage, settings: SettingsState, state: AppState, action: () -> Unit) {
    val text = tileText(page, settings, state)
    // An item in a Control Panel under a Windows skin.
    if (skinned()) {
        ControlPanelItem(text.title, text.subtitle, page.icon(), action, text.active)
        return
    }
    Surface(onClick = action, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f).solidOnGlow(), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(page.icon(), null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(15.dp))
            Column(Modifier.weight(1f)) {
                Text(text.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (text.active) {
                Icon(Icons.Default.CheckCircle, t("Active"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(9.dp))
            }
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}

/**
 * A page's header: the way back to Settings, the section it is in, and its name. The section is a way back too,
 * for somebody who came by the search and wants to see what else is there.
 */
@Composable
private fun SettingsDetailHeader(page: SettingsPage, back: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Back to settings")) }
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    t("Settings  ›  {0}", page.section.title),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = back),
                )
                ScreenTitle(page.title, 28.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxSize()) { content() }
    }
}
