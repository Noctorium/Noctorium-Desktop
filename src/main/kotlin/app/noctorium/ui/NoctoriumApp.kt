package app.noctorium.ui

import app.noctorium.language.Language
import app.noctorium.language.Languages
import app.noctorium.language.t
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import app.noctorium.ui.skins.Surface
import app.noctorium.ui.skins.skinCorners
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.rememberDialogState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.*
import app.noctorium.desktopAppState
import app.noctorium.discord.DiscordPreview
import app.noctorium.discord.DiscordPresenceSettings
import app.noctorium.discord.PausedBehaviour
import app.noctorium.discord.PresenceActivityKind
import app.noctorium.discord.PresenceArtwork
import app.noctorium.discord.PresenceButton
import app.noctorium.discord.PresenceTimestamps
import app.noctorium.downloads.DownloadStage
import app.noctorium.domain.*
import app.noctorium.lyrics.Karaoke
import app.noctorium.lyrics.LyricLine
import app.noctorium.lyrics.LyricsProviderId
import app.noctorium.lyrics.LyricsProviderOutcome
import app.noctorium.lyrics.LyricsProviderStatus
import app.noctorium.lyrics.isLyricsPage
import app.noctorium.library.TrackEdit
import androidx.compose.material.icons.outlined.PushPin
import app.noctorium.playback.PlaybackToolInstaller
import app.noctorium.playback.QueueState
import app.noctorium.playback.PlaybackState
import app.noctorium.playback.PlaybackStatus
import app.noctorium.playback.RepeatMode
import app.noctorium.auth.EmbeddedBrowserSession
import app.noctorium.auth.SOUNDCLOUD_SESSION_URLS
import app.noctorium.auth.SOUNDCLOUD_SIGN_IN
import app.noctorium.auth.YOUTUBE_SESSION_URLS
import app.noctorium.auth.YOUTUBE_HARVEST_URLS
import app.noctorium.auth.mergeCookies
import app.noctorium.auth.SOUNDCLOUD_OWN_LIKES
import app.noctorium.auth.YOUTUBE_MUSIC_HOME
import app.noctorium.auth.YOUTUBE_SIGN_IN
import app.noctorium.auth.isYouTubeSignedIn
import app.noctorium.auth.isSoundCloudSignedIn
import app.noctorium.auth.permalinkFromBrowserUrl
import app.noctorium.auth.adoptCookieFile
import app.noctorium.auth.writeCookieFile
import app.noctorium.playlists.LocalPlaylist
import app.noctorium.playlists.isLikes
import app.noctorium.playlists.services
import app.noctorium.playlists.shown
import app.noctorium.playlists.PlaylistShareLink
import app.noctorium.playlists.SmartRules
import app.noctorium.radio.Mood
import app.noctorium.settings.*
import app.noctorium.scrobble.AudioscrobblerSite
import app.noctorium.platform.LaunchAtLogin
import app.noctorium.platform.StartupMode
// The skin's controls, in Material's place: each is Material's own under the standard skin.
import app.noctorium.ui.skins.AlertDialog
import app.noctorium.ui.skins.AssistChip
import app.noctorium.ui.skins.Button
import app.noctorium.ui.skins.DropdownMenu
import app.noctorium.ui.skins.DropdownMenuItem
import app.noctorium.ui.skins.FilledIconButton
import app.noctorium.ui.skins.FilledTonalButton
import app.noctorium.ui.skins.FilledTonalIconButton
import app.noctorium.ui.skins.FilterChip
import app.noctorium.ui.skins.HorizontalDivider
import app.noctorium.ui.skins.IconButton
import app.noctorium.ui.skins.LinearProgressIndicator
import app.noctorium.ui.skins.OutlinedButton
import app.noctorium.ui.skins.OutlinedTextField
import app.noctorium.ui.skins.RadioButton
import app.noctorium.ui.skins.Slider
import app.noctorium.ui.skins.Switch
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.TextButton
import app.noctorium.ui.skins.BrowsingPane
import app.noctorium.ui.skins.HeroWindow
import app.noctorium.ui.skins.InfoBar
import app.noctorium.ui.skins.MediaButtons
import app.noctorium.ui.skins.PictureChoice
import app.noctorium.ui.skins.SectionTitle
import app.noctorium.ui.skins.ListRow
import app.noctorium.ui.skins.listWell
import app.noctorium.ui.skins.PanelTabs
import app.noctorium.ui.skins.PanelWindow
import app.noctorium.ui.skins.ScreenTitle
import app.noctorium.ui.skins.classicScrollbar
import app.noctorium.ui.skins.SkinnedMaterialTheme
import app.noctorium.ui.skins.CheckRow
import app.noctorium.ui.skins.ControlPanelItem
import app.noctorium.ui.skins.GroupLegend
import app.noctorium.ui.skins.OptionButtons
import app.noctorium.ui.skins.OptionWithNote
import app.noctorium.ui.skins.PreviewedOption
import app.noctorium.ui.skins.SettingsGroup
import app.noctorium.ui.skins.SkinPlaylistCard
import app.noctorium.ui.skins.SkinRail
import app.noctorium.ui.skins.SkinTrackCard
import app.noctorium.ui.skins.SkinnedPlayerBar
import app.noctorium.ui.skins.TaskbarPlayerBar
import app.noctorium.ui.skins.caption
import app.noctorium.ui.skins.classicSlabFace
import app.noctorium.ui.skins.isWindows
import app.noctorium.ui.skins.scrollingPage
import app.noctorium.ui.skins.skinShape
import app.noctorium.ui.skins.skinned
// Material's icon, drawn from the icon set in force: see IconSets.
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.icons.LocalIconSet
import app.noctorium.ui.icons.onDesktop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The whole window. [desktop] is what only the application around it has: the global shortcuts it registers, a
 * request for the quick search bar from one of them, and the window being shown and hidden.
 */
@Composable
fun NoctoriumApp(
    appState: AppState = remember { desktopAppState() },
    window: java.awt.Window? = null,
    desktop: DesktopHooks = DesktopHooks(),
) {
    val ui by appState.ui.collectAsState()
    // What the player shows, which is not always what plays here: while this computer is the remote control of
    // another device, it is that device's song, queue and place in it, and every bar and Now playing drive it.
    val queue by appState.shownQueue.collectAsState()
    val playback by appState.shownPlayback.collectAsState()
    val preferences = appState.settings.collectAsState().value.preferences

    DisposableEffect(appState) {
        onDispose { appState.close() }
    }

    // The theme decides the page, the panels and the writing; the accent is chosen separately and may be
    // the theme's own, one of the named ones, or -- "Match the artwork" -- the colour of the cover playing,
    // so the whole interface drifts with whatever is on.
    val theme = preferences.themeColours()
    // The cover's colour as core finds it, which the accent and Afterglow's light both take, so the two agree.
    // Nothing playing, or a cover with no colour in it, leaves the theme's own accent in force rather than a
    // fixed violet: "Match the artwork" should never paint a Gruvbox window lilac.
    val artworkColour = rememberArtworkColour(queue.current?.artworkUrl)
    // A colour being dragged to in the accent picker wins while the pointer is down, and is followed at once
    // rather than eased towards: easing would leave the window trailing behind the pointer.
    val previewAccent = accentPreview.value
    val accentTarget = previewAccent ?: Color(preferences.resolvedAccent(artworkColour))
    val accent by animateColorAsState(accentTarget, if (previewAccent != null) snap() else tween(600), label = "accent")
    // Noctorium Overlay follows the theme through its settings file.
    LaunchedEffect(theme, accentTarget) {
        fun hex(argb: Long) = "#%06X".format(argb and 0xFFFFFF)
        app.noctorium.overlayControlOrNull?.theme(hex(theme.background), hex(theme.text), hex(accentTarget.toArgb().toLong()))
    }
    // A Glow theme's light, in the cover's colour for Afterglow and eased from one song's to the next as the
    // accent is, or the light would jump while everything else glides.
    val glow = preferences.themeGlow
    // The secret theme's picture and streaks, under the pages with its glow.
    val shadowPicture = rememberShadowPicture(if (preferences.theme == ThemePreset.SHADOW) preferences.shadowPicture else "")
    val chaos = preferences.theme == ThemePreset.SHADOW_CHAOS
    val chaosPicture = rememberChaosPicture(chaos)
    val shadowBackdrop = when {
        chaos -> ShadowBackdrop(chaosPicture, chaos = true)
        preferences.theme == ThemePreset.SHADOW -> ShadowBackdrop(shadowPicture)
        else -> null
    }
    // The whole page, recorded only while the volume's pop-out is glass, for it to see through.
    val pagePicture = rememberPagePicture(preferences.pageBackdrop)
    // Only a real window follows the system: a picture drawn off screen is drawn in the theme it is given.
    if (window != null) FollowSystemTheme(appState)
    val volumeBackdrop = if (preferences.volumeLook.style == VolumeStyle.GLASS) rememberGlassBackdrop() else null
    val glowColour by animateColorAsState(Color(glow?.resolvedColour(artworkColour) ?: 0xFF000000L), tween(600), label = "glow")
    // Beyond the colours: 98's bevels and Luna's blue, for the Windows themes, and nothing for the rest -- and the
    // colours the 98 skin draws them in, 98's own grey or Noctorium 98's night.
    val skin = preferences.themeSkin
    val classicPalette = preferences.windows98Palette

    // The title bar is Windows', not ours, so it has to be told the colour separately — and told again
    // whenever the theme changes, or a switch to a light theme would leave a black strip above it. Under a
    // Windows skin it is that desktop's own title bar colour, with white writing, as the windows inside are.
    //
    // The Glass theme takes the title bar too: the window is see-through from its top edge to its foot, and its
    // pages are drawn as tinted glass over the desktop rather than in the theme's solid colours. Turned off again,
    // the window is put back and the title bar coloured as before. Where the window cannot be see-through, the
    // theme is its colours and nothing more -- see SeeThroughWindow.
    var glazing by remember { mutableStateOf(SeeThroughWindow.Glazing.NONE) }
    LaunchedEffect(window, theme, skin, classicPalette, preferences.seeThrough) {
        if (preferences.seeThrough || glazing != SeeThroughWindow.Glazing.NONE) glazing = SeeThroughWindow.apply(window, preferences.seeThrough)
        if (glazing != SeeThroughWindow.Glazing.NONE) return@LaunchedEffect
        val caption = skin.caption(classicPalette)
        WindowChrome.applyDarkTitleBar(
            window,
            backgroundArgb = caption?.first ?: Color(theme.background).toArgb(),
            foregroundArgb = caption?.second ?: Color(theme.text).copy(alpha = .88f).toArgb(),
        )
    }

    // Nothing on a desktop ships with yt-dlp or mpv, and until this ran a fresh install could play
    // nothing at all. Done here rather than asked about: there is no version of this the listener has a
    // useful opinion on, and the alternative was a dialog in front of an application that cannot work yet.
    LaunchedEffect(Unit) { PlaybackToolInstaller.ensureReady() }

    var shortcutsOpen by remember { mutableStateOf(false) }
    // The quick search bar over the window, on Ctrl+F (⌘F on a Mac), or asked for by its global shortcut while
    // Noctorium was already the window in front.
    var quickSearchOpen by remember { mutableStateOf(false) }
    LaunchedEffect(desktop.quickSearchAsked) { if (desktop.quickSearchAsked > 0) quickSearchOpen = true }
    // Bumped by the shortcut that means "search"; the search box watches it and takes the caret. A
    // counter rather than a flag, so pressing it twice while already there works the second time too.
    var focusSearch by remember { mutableStateOf(0) }
    val keyboard = remember { FocusRequester() }

    // Whether the caret is in a box. Text fields set it themselves, because a focused one does not stop
    // an ordinary letter reaching here -- typing "no surprises" into the search box put the words in and
    // toggled shuffle three times on the way past, which is not something either piece of code admits to.
    val typing = remember { mutableStateOf(false) }
    // The listener's keys, with what they changed in Settings on top of the ones Noctorium comes with.
    val shortcuts = remember(preferences.desktop.shortcuts) { InAppShortcuts.from(preferences.desktop.shortcuts, isMacPlatform) }

    fun handle(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val shortcut = shortcutFor(
            key = event.key,
            ctrl = event.isCtrlPressed,
            shift = event.isShiftPressed,
            alt = event.isAltPressed,
            typing = typing.value,
            meta = event.isMetaPressed,
            shortcuts = shortcuts,
        ) ?: return false
        if (appState.perform(shortcut)) return true
        when (shortcut) {
            Shortcut.Search -> {
                appState.navigate(Destination.SEARCH)
                focusSearch++
            }
            Shortcut.QuickSearch -> quickSearchOpen = true
            Shortcut.Help -> shortcutsOpen = true
            Shortcut.ToggleLyrics -> SidePanelState.toggle(SidePanel.LYRICS)
            Shortcut.ToggleQueue -> SidePanelState.toggle(SidePanel.QUEUE)
            // The clipboard read at the moment of pressing, and the link screen shown so what happened to
            // it is visible: playing, or why not.
            Shortcut.PasteLink -> clipboardText()?.let { copied ->
                appState.openLink(copied)
                appState.navigate(Destination.LINK)
            }
            Shortcut.ToggleWindow -> desktop.toggleWindow?.invoke() ?: return false
            // The sheet first, and otherwise the caret: having typed in a box, there is no way back to
            // the keyboard without reaching for the mouse, which rather defeats the point of all this.
            // Escape puts focus back where the shortcuts live.
            Shortcut.Dismiss -> when {
                shortcutsOpen -> shortcutsOpen = false
                typing.value -> runCatching { keyboard.requestFocus() }
                // Nothing of ours is open, so it belongs to whatever else is listening.
                else -> return false
            }
            // Answered by perform() above.
            else -> return false
        }
        return true
    }

    // Something has to hold focus for a key to arrive at all, and on a fresh window nothing does -- nor once the
    // box that had it has gone with the page it was on, which left Ctrl+F doing nothing after a search. A screen
    // that wants the caret in a box of its own asks for it after this.
    LaunchedEffect(ui.destination) {
        typing.value = false
        runCatching { keyboard.requestFocus() }
    }

    // The keys on the keyboard itself, which reach Noctorium whether or not it is the window in front.
    // Only play, pause and the two track keys: those are the ones somebody presses without looking, and
    // they are the ones an application may reasonably take from the whole machine.
    // Only for a real window: a picture of the window drawn off screen takes no keys from the machine it is drawn on.
    DisposableEffect(window) {
        val grab = if (window == null) null else MediaKeys.start { shortcut ->
            when (shortcut) {
                Shortcut.PlayPause -> appState.togglePlayback()
                Shortcut.Next -> appState.next()
                Shortcut.Previous -> appState.previous()
                else -> Unit
            }
        }
        onDispose { grab?.close() }
    }
    // The buttons' sounds, for a real window only: a picture drawn off screen makes none.
    if (window != null) UiSoundsEffect(appState)

    val density = LocalDensity.current
    val drawnTheme = when (glazing) {
        SeeThroughWindow.Glazing.NONE -> theme
        SeeThroughWindow.Glazing.CLEAR -> theme.glazed(blurred = false)
        SeeThroughWindow.Glazing.BLURRED -> theme.glazed()
    }
    SkinnedMaterialTheme(skin, drawnTheme, accent, preferences.font, preferences.cornerStyle, classicPalette, expressive = preferences.materialExpressive) {
      // Text size, applied to the density rather than to the typography.
      //
      // Almost every size in this application is written at the call site as a literal `.sp`, so scaling
      // MaterialTheme's typography would have moved about four labels and left the rest where they were.
      // fontScale is the one lever that reaches every `.sp` there is, whether it came from a theme or
      // from somebody typing 12 into a Text. It multiplies whatever the system is already asking for,
      // so a machine set to large text and Noctorium set to large text get both.
      CompositionLocalProvider(
          LocalTyping provides typing,
          // A typeface drawn bigger or smaller than most (the pixel ones) is evened out here too.
          LocalDensity provides Density(density.density, density.fontScale * preferences.textSize.scale * preferences.font.drawn.scale),
          LocalMotion provides preferences.animations,
          LocalDensityLook provides preferences.density,
          LocalUiSound provides appState::sound,
          LocalIconSet provides preferences.iconSet.onDesktop(),
          LocalServiceBadgeStyle provides preferences.serviceBadgeStyle,
          LocalAppIconStyle provides preferences.appIconStyle,
          LocalCoverColour provides artworkColour,
          LocalPagePicture provides pagePicture,
          LocalButtonShape provides preferences.buttonShape,
          LocalLikeIcon provides preferences.likeIcon,
          LocalButtonOrder provides preferences.playerButtonOrder,
          LocalVolumeBackdrop provides volumeBackdrop,
          LocalGlobalShortcuts provides desktop.globalShortcuts,
          LocalQuit provides desktop.quit,
          LocalPageGlow provides glow?.let { PageGlow(it, glowColour) },
          LocalShadowBackdrop provides shadowBackdrop,
      ) {
        // A first start: the setup, in place of everything else, until it is finished or skipped. See SetupStep.
        if (!preferences.setupDone) {
            Surface(Modifier.fillMaxSize()) {
                Column(if (desktop.titleBar != null) Modifier.border(1.dp, ink(.16f)) else Modifier) {
                    desktop.titleBar?.invoke(skin.caption(classicPalette))
                    Box(Modifier.weight(1f)) { FirstTimeSetup(appState) }
                }
            }
            return@CompositionLocalProvider
        }
        if (shortcutsOpen) ShortcutsSheet(shortcuts) { shortcutsOpen = false }
        if (quickSearchOpen) {
            // Over the whole window, and holding the keyboard while it is open; closing hands the keyboard back
            // to the window, where the shortcuts listen.
            QuickSearchPopup(appState) {
                quickSearchOpen = false
                // Its box goes with it, and may not say so on the way out.
                typing.value = false
                runCatching { keyboard.requestFocus() }
            }
        }
        // The launch check has an answer nobody asked for; this is where it gets to say so once.
        UpdatePrompt(appState)
        Surface(
            Modifier
                .fillMaxSize()
                .keepsKeyboard(keyboard, window)
                .focusable()
                .onKeyEvent(::handle)
                .then(if (volumeBackdrop == null) Modifier else Modifier.glassSource(volumeBackdrop)),
        ) {
          // A window without the system's frame -- Noctorium's on Linux -- has its title bar drawn here, on the page, and a
          // hairline round its edge where the frame would have shown where the window ends.
          Column(if (desktop.titleBar != null) Modifier.border(1.dp, ink(.16f)) else Modifier) {
            desktop.titleBar?.invoke(skin.caption(classicPalette))
            // A Glow theme's light on the page, under everything on it: the sidebar and the player bar are drawn
            // in the page's colour over it and stay dark, the screens leave it showing between what they hold.
            // The moving background goes over the glow and the picture, under everything else; never under a Windows skin.
            // Under glass, GlassContent draws it over its wash instead.
            val glassMotion = preferences.surfaceStyle.isGlass && !skin.isWindows
            Row(Modifier.weight(1f).pageGlow().pageMotion(if (skin.isWindows || glassMotion) PageMotion.NONE else preferences.pageMotionNow(), preferences.motionWithBeat, appState)) {
                // With the Settings button on Home, the sidebar leaves Settings out.
                val settingsInRail = preferences.settingsButton == SettingsButton.TOOLBAR
                val rail: @Composable () -> Unit = {
                    if (skin.isWindows) {
                        SkinRail(ui.destination, preferences.desktop.hiddenDestinations, settingsInRail, queue.current, appState::navigate)
                    } else {
                        NavigationRail(ui.destination, preferences.desktop.hiddenDestinations, settingsInRail, appState::navigate, preferences.sidebar) {
                            if (preferences.desktop.sidebarPlaylists) SidebarPlaylists(appState, it)
                        }
                    }
                }
                if (!preferences.sidebar.onRight) rail()
                Column(Modifier.weight(1f)) {
                    PlaybackToolsBanner { openSettingsPage(appState, SettingsPage.PLAYBACK_TOOLS) }
                    val playerAtTop = preferences.playerBarPosition == PlayerBarPosition.TOP
                    val screens: @Composable () -> Unit = {
                      // The lyrics or the queue down the right of every screen while one is open.
                      WithSidePanel(queue, appState) {
                        // One screen easing in over the last rather than the window cutting between them.
                        MotionContent(ui.destination, Modifier.fillMaxSize()) { destination ->
                            // The pages for browsing sit in a folder's white pane under a Windows skin.
                            when (destination) {
                                Destination.HOME -> BrowsingPane { HomeScreen(ui, appState) }
                                Destination.SEARCH -> BrowsingPane { SearchScreen(ui, appState, focusSearch) }
                                Destination.LINK -> BrowsingPane { LinkScreen(appState) }
                                Destination.LIBRARY -> BrowsingPane { LibraryScreen(appState) }
                                Destination.DOWNLOADS -> BrowsingPane { DownloadsScreen(appState) }
                                Destination.NOW_PLAYING -> NowPlayingScreen(queue, playback, appState)
                                Destination.QUEUE -> BrowsingPane { QueueScreen(queue, appState) }
                                Destination.SETTINGS -> SettingsScreen(appState)
                                Destination.CONNECT -> BrowsingPane { ConnectScreen(playback, appState) }
                                Destination.TOGETHER -> BrowsingPane { TogetherScreen(appState) }
                                Destination.ACCOUNT -> BrowsingPane { if (AccountView.stats) StatsScreen(appState) else AccountScreen(appState) }
                            }
                        }
                      }
                    }
                    // Glass belongs to the standard look: a 98 window had no panes of it to float a player in.
                    if (preferences.surfaceStyle.isGlass && !skin.isWindows) {
                        Box(Modifier.weight(1f)) {
                            GlassContent(queue, playback, appState, MaterialTheme.colorScheme.background, playerAtTop, screens)
                        }
                    } else if (preferences.barFloats) {
                        Box(Modifier.weight(1f)) { FloatingContent(queue, playback, appState, playerAtTop, screens) }
                    } else {
                        val bar: @Composable () -> Unit = {
                            SkinnedPlayerBar(preferences.playerBarPosition, preferences.playerBarStyle) { PlayerBar(queue, playback, appState) }
                        }
                        if (playerAtTop) bar()
                        Box(Modifier.weight(1f)) { screens() }
                        if (!playerAtTop) bar()
                    }
                }
                if (preferences.sidebar.onRight) rail()
            }
          }
        }
      }
    }
}

/**
 * The content area under liquid glass: the screens running its full height, and the player floating
 * over them as a pane.
 *
 * The content goes *underneath*, which is the whole reason for the arrangement: a pane over a flat patch
 * of page has nothing to bend, and a pane over a grid of covers bends every one of them as they scroll
 * past. The screens are told how much of them the player covers, so their last rows can still be
 * scrolled clear of it.
 *
 * The pane is drawn after the content and outside what is recorded for it, or it would be looking at
 * itself.
 */
@Composable
internal fun BoxScope.GlassContent(
    queue: QueueState,
    playback: PlaybackState,
    state: AppState,
    background: Color,
    playerAtTop: Boolean,
    screens: @Composable () -> Unit,
) {
    val preferences = state.settings.collectAsState().value.preferences
    val backdrop = rememberGlassBackdrop()
    val density = LocalDensity.current
    var cover by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().glassSource(backdrop)) {
        GlassWash(queue.current?.artworkUrl, queue.current?.provider ?: ProviderType.LOCAL, background)
        // The moving background over the wash, which is opaque and hid it, so the glass bends it too.
        Box(Modifier.fillMaxSize().pageMotion(preferences.pageMotionNow(), preferences.motionWithBeat, state))
        val covered = with(density) { cover.toDp() }
        if (playerAtTop) {
            // At the top the screens start below the pane rather than under it. Half of them have a
            // title that sits above their list instead of in it -- the settings pages, search, the
            // library -- and a player floating over those covers the title, which no list padding can
            // move. The phone solves this in its one shared scaffold; the desktop has no such scaffold,
            // so it is solved here, and the wash still runs behind the pane, which is still glass.
            Box(Modifier.fillMaxSize().padding(top = covered)) { screens() }
        } else {
            CompositionLocalProvider(LocalChromeInsets provides ChromeInsets(bottom = covered)) { screens() }
        }
    }
    Box(
        Modifier
            .align(if (playerAtTop) Alignment.TopCenter else Alignment.BottomCenter)
            .onSizeChanged { cover = it.height }
            .padding(Glass.FLOAT_INSET_DP.dp),
    ) {
        when (preferences.playerBarStyle) {
            // A pill with the page either side cuts its own pane, the size of the pill: in one the width of the
            // window it would be a bar again.
            PlayerBarStyle.ISLAND -> CompositionLocalProvider(LocalGlassBackdrop provides backdrop) { PlayerBar(queue, playback, state) }
            // Floating's whole point is how round it is, so its pane follows the corner setting.
            PlayerBarStyle.FLOATING -> GlassPane(backdrop, cornerRadius = liftedCorner(preferences.cornerStyle, FLOATING_HEIGHT)) {
                PlayerBar(queue, playback, state)
            }
            else -> GlassPane(backdrop, cornerRadius = 28.dp) { PlayerBar(queue, playback, state) }
        }
    }
}

/**
 * The content area under a bar that floats -- Floating and the Island -- with solid surfaces: the screens
 * running the full height, and the bar over them with the page showing round it.
 *
 * [GlassContent]'s arrangement without the glass, for the same reasons: the screens are told how much of them
 * the bar covers, so a list's last rows can still be scrolled clear of it, and at the top they start below it.
 */
@Composable
internal fun BoxScope.FloatingContent(
    queue: QueueState,
    playback: PlaybackState,
    state: AppState,
    playerAtTop: Boolean,
    screens: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    var cover by remember { mutableIntStateOf(0) }
    val covered = with(density) { cover.toDp() }
    if (playerAtTop) {
        Box(Modifier.fillMaxSize().padding(top = covered)) { screens() }
    } else {
        CompositionLocalProvider(LocalChromeInsets provides ChromeInsets(bottom = covered)) { screens() }
    }
    Box(
        Modifier
            .align(if (playerAtTop) Alignment.TopCenter else Alignment.BottomCenter)
            .onSizeChanged { cover = it.height },
    ) {
        PlayerBar(queue, playback, state)
    }
}

/**
 * The sidebar, without the items the listener put away in [hidden].
 *
 * Putting one away only takes it out of here. Its number key, the player bar and every link that leads to
 * it still go there, so a page somebody rarely visits costs them no room and is still a key away.
 */
@Composable
private fun NavigationRail(
    selected: Destination,
    hidden: Set<Destination>,
    settings: Boolean,
    navigate: (Destination) -> Unit,
    /** The listener's order, and whether it is icons alone. Hiding is [hidden]'s, as it was before there was an order. */
    look: SidebarLook = SidebarLook(),
    /** What fills the room between the pages and Settings -- the playlists, when asked for -- told whether it is compact. */
    middle: @Composable ColumnScope.(Boolean) -> Unit = {},
) = BoxWithConstraints(
    Modifier.width(if (look.iconsOnly) RAIL_ICONS_WIDTH else RAIL_WIDTH).fillMaxHeight(),
) {
    // A window near its shortest keeps every item, Settings at the foot included, by spacing them a little closer.
    val compact = maxHeight < RAIL_ROOMY_FROM

    @Composable
    fun item(destination: Destination) {
        if (sidebarShows(destination, hidden)) {
            NavItem(destination.sidebarLabel(), destination.sidebarIcon(), selected == destination, compact, look.iconsOnly) { navigate(destination) }
        }
    }
    // The rows as tall as their writing, there: a row is otherwise never less than the forty-eight points a finger wants.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides if (compact) 0.dp else LocalMinimumInteractiveComponentSize.current) { Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = if (look.iconsOnly) 10.dp else 16.dp, vertical = 18.dp),
    ) {
        if (look.iconsOnly) {
            Image(noctoriumMark(34.dp), "Noctorium", Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).align(Alignment.CenterHorizontally), contentScale = ContentScale.Crop)
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            // The same artwork the window, the taskbar and the phone's launcher show, so the mark beside
            // the name and the mark in the title bar are recognisably one thing.
            Image(
                noctoriumMark(34.dp),
                null,
                Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(9.dp))
            // One line, and sized to fit on it. The rail was 176dp wide and the name grew by three letters
            // at the rename, so at the old size it broke across two lines as "Noctoriu / m" -- which is
            // the first thing anybody saw of the application.
            Text(
                "Noctorium",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
        Spacer(Modifier.height(if (compact) 14.dp else 26.dp))
        // In the listener's own order, one list with no headings, once they have put it in one.
        if (look.order.isNotEmpty() || look.iconsOnly) {
            look.ordered().forEach { item(Destination.valueOf(it.name)) }
        } else {
            item(Destination.HOME)
            item(Destination.SEARCH)
            item(Destination.LINK)
            item(Destination.LIBRARY)
            item(Destination.DOWNLOADS)
            // Now Playing and Queue were reachable only by clicking the player bar; they are destinations, so they
            // belong in the rail alongside everything else, and Connect -- where the music is playing -- beside them.
            // Their heading goes when all of them have.
            if (PLAYING_DESTINATIONS.any { sidebarShows(it, hidden) }) {
                Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
                Text(
                    t("PLAYING"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                )
                item(Destination.NOW_PLAYING)
                item(Destination.QUEUE)
                item(Destination.CONNECT)
                item(Destination.TOGETHER)
            }
        }
        // All the room between the pages and Settings is the middle's: a spacer beside it took half.
        Column(Modifier.weight(1f).fillMaxWidth()) { if (!look.iconsOnly) middle(compact) }
        if (settings) item(Destination.SETTINGS)
    } }
}

/**
 * The library's playlists under the sidebar's pages, liked songs first, scrolling on their own so a long library
 * needs no taller window. A click opens the playlist in the library.
 */
@Composable
private fun ColumnScope.SidebarPlaylists(state: AppState, compact: Boolean) {
    val unordered by state.library.collectAsState()
    val preferences = state.settings.collectAsState().value.preferences
    val pinned = preferences.pinnedPlaylists
    val library = remember(unordered, pinned, preferences.playlistPlayedAt) { unordered.ordered(preferences) }
    LaunchedEffect(Unit) { state.refreshLibrary() }
    // Pinned first, then liked songs, then the rest by when they were last played.
    val ordered = remember(library.playlists) {
        library.playlists.sortedBy { if (it.libraryKey in pinned) 0 else if (it.isLikedCollection()) 1 else 2 }
    }
    Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
    Text(
        t("PLAYLISTS"),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .6f),
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
    )
    val list = rememberLazyListState()
    // As tall as its playlists, and never pushing Settings out of the window.
    LazyColumn(Modifier.weight(1f, fill = false).classicScrollbar(list), state = list) {
        items(library.localPlaylists, key = { "local:${it.id}" }) { playlist ->
            val first = playlist.tracks.firstOrNull()
            val cover: @Composable () -> Unit = { if (playlist.isLikes) SidebarPlaylistIcon(null, null, Icons.Default.Favorite) else SidebarPlaylistIcon(first?.artworkUrl, first?.provider) }
            SidebarPlaylist(playlist.title, compact, cover, { NoctoriumBadge() }, playlist.libraryKey in pinned) {
                state.openLocalPlaylist(playlist)
                state.navigate(Destination.LIBRARY)
            }
        }
        items(ordered, key = { "playlist:${it.playlistKey}" }) { playlist ->
            SidebarPlaylist(playlist.title, compact, { PlaylistIcon(playlist) }, { ProviderBadge(playlist.provider, compact = true) }, playlist.libraryKey in pinned) {
                state.openPlaylist(playlist)
                state.navigate(Destination.LIBRARY)
            }
        }
        if (library.loading && library.playlists.isEmpty() && library.localPlaylists.isEmpty()) {
            item { Text(t("Loading…"), Modifier.padding(start = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
        }
    }
}

@Composable
internal fun SidebarPlaylist(
    title: String,
    compact: Boolean,
    icon: @Composable () -> Unit,
    badge: @Composable () -> Unit,
    pinned: Boolean = false,
    open: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = open)
            .padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(if (compact) 18.dp else 22.dp)) { icon() }
        Spacer(Modifier.width(8.dp))
        Text(
            title,
            Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (pinned) Icon(Icons.Default.PushPin, t("Pinned"), Modifier.padding(start = 4.dp).size(12.dp), tint = MaterialTheme.colorScheme.primary)
        // Rows too short for a badge leave it out.
        if (!compact) {
            Spacer(Modifier.width(6.dp))
            // The whole badge shrunk to a little under the playlist's icon: at its own size it stood taller than it.
            Box(
                Modifier.layout { measurable, _ ->
                    val drawn = measurable.measure(androidx.compose.ui.unit.Constraints())
                    val scale = SIDEBAR_BADGE.toPx() / drawn.height
                    layout((drawn.width * scale).roundToInt(), (drawn.height * scale).roundToInt()) {
                        drawn.placeWithLayer(0, 0) {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                        }
                    }
                },
            ) { badge() }
        }
    }
}

/** How tall a playlist's badge is in the sidebar. */
private val SIDEBAR_BADGE = 18.dp

/** A playlist's icon, in the sidebar and the Library alike: the heart for liked songs, an artist's round picture, else its cover. */
@Composable
internal fun PlaylistIcon(playlist: Playlist, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(4.dp)) = when {
    playlist.isLikedCollection() -> SidebarPlaylistIcon(null, null, Icons.Default.Favorite, shape)
    playlist.isArtistPage() -> SidebarPlaylistIcon(playlist.artworkUrl, playlist.provider, Icons.Default.Person, CircleShape)
    else -> SidebarPlaylistIcon(playlist.artworkUrl, playlist.provider, shape = shape)
}

/** A playlist's cover, small, or [fallback] on a tinted tile when it has none -- liked songs always the heart. */
@Composable
internal fun SidebarPlaylistIcon(
    url: String?,
    provider: ProviderType?,
    fallback: androidx.compose.ui.graphics.vector.ImageVector = Icons.AutoMirrored.Filled.QueueMusic,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(4.dp),
) {
    Box(
        Modifier.fillMaxSize().clip(shape).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = .6f)),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null && provider != null) {
            RemoteArtwork(url, provider, Modifier.fillMaxSize())
        } else {
            Icon(fallback, null, Modifier.fillMaxSize(.7f), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

/**
 * Wide enough for "Now playing" and "Paste link" on one line at the ordinary text size, which at 176dp
 * neither was: every label past eight letters broke in two, and a selected one, being bold, broke where
 * it had not a moment before. Past that, a label is cut rather than wrapped, so the rail keeps its rhythm
 * at the largest text size too.
 */
// Russian's names for the same places are longer.
private val RAIL_WIDTH get() = if (Languages.locale.language == "ru") 226.dp else 196.dp
private val RAIL_ICONS_WIDTH = 72.dp

/** How tall the window has to be for the sidebar's items at their ordinary spacing, Connect among them. */
private val RAIL_ROOMY_FROM = 640.dp

@Composable
private fun NavItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, compact: Boolean, iconOnly: Boolean = false, action: () -> Unit) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = action,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .72f) else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = if (compact) 7.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (iconOnly) Arrangement.Center else Arrangement.Start,
        ) {
            Icon(icon, label, tint = color)
            if (!iconOnly) {
                Spacer(Modifier.width(12.dp))
                Text(label, color = color, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun HomeScreen(ui: AppUiState, state: AppState) {
    val hidden = state.settings.collectAsState().value.preferences.hiddenHomeParts
    // The filter at the top and the parts put away in Settings, decided together in one place.
    val home = homeContent(ui, hidden)
    val list = rememberLazyListState()
    // Asked for only while Home is on the screen, and never with the row put away.
    val showFriends = HomePart.FRIENDS !in hidden
    LaunchedEffect(showFriends) { if (showFriends) state.followFriends() }
    val friends by state.friendsPlaying.collectAsState()
    LazyColumn(Modifier.fillMaxSize().classicScrollbar(list).padding(horizontal = 32.dp), state = list, contentPadding = chromePadding(bottom = 36.dp)) {
        item {
            Spacer(Modifier.height(28.dp))
            // The filter stays when the greeting goes: it is how the rest of the page is chosen.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    HomeHeader(greeting().takeIf { home.greeting }) { FilterChips(ui.providerFilter, state::setFilter) }
                }
                Spacer(Modifier.width(16.dp))
                if (state.settings.collectAsState().value.preferences.settingsButton == SettingsButton.HOME) {
                    IconButton({ state.navigate(Destination.SETTINGS) }) { Icon(Icons.Default.Settings, t("Settings")) }
                }
                var year by remember { mutableStateOf(false) }
                val yearAsked by yearInReviewAsked.collectAsState()
                if (year || yearAsked) YearInReviewDialog(state) { year = false; yearInReviewAsked.value = false }
                if (yearInReviewSeason()) {
                    FilledTonalButton({ year = true }) { Text(t("Your year")) }
                    Spacer(Modifier.width(8.dp))
                }
                // The picture opens the same small menu as on the phone.
                Box {
                    var menu by remember { mutableStateOf(false) }
                    AccountPicture(state, 36.dp) { menu = true }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(t("Account")) },
                            leadingIcon = { Icon(Icons.Default.AccountCircle, null) },
                            onClick = { menu = false; AccountView.stats = false; state.navigate(Destination.ACCOUNT) },
                        )
                        DropdownMenuItem(
                            text = { Text(t("Listen together")) },
                            leadingIcon = { Icon(Icons.Default.Headphones, null) },
                            onClick = { menu = false; state.navigate(Destination.TOGETHER) },
                        )
                        DropdownMenuItem(
                            text = { Text(t("Stats")) },
                            leadingIcon = { Icon(Icons.Default.Insights, null) },
                            onClick = { menu = false; AccountView.stats = true; state.navigate(Destination.ACCOUNT) },
                        )
                        DropdownMenuItem(
                            text = { Text(t("Year in review")) },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, null) },
                            onClick = { menu = false; year = true },
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        item { MoodRow(state) }
        ui.errorMessage?.let { message ->
            item { PlaybackError(message) }
        }
        // The listener's own row first: what they decided to keep within reach beats what happened to be
        // played last, which beats anything the services suggest.
        if (home.pinned.isNotEmpty()) {
            item {
                TrackRowSection(t("Pinned"), t("Kept here by you"), home.pinned, state)
            }
        }
        if (home.recent.isNotEmpty()) {
            item {
                TrackRowSection(t("Jump back in"), t("Where you left off"), home.recent, state)
            }
        }
        if (showFriends && friends.isNotEmpty() && ui.providerFilter == ProviderFilter.ALL) {
            item { FriendsRow(friends, state) }
        }
        if (home.nothingToShow) {
            item { HomePutAway(everything = hidden.containsAll(HomePart.entries), state) }
        }
        if (home.loading) {
            items(2) { LoadingSection() }
        } else {
            items(home.sections, key = { it.id }) { section ->
                // A row is songs or cards, never both -- the services build them that way, and a row
                // mixing things that play with things that open would make every click a guess.
                if (section.playlists.isNotEmpty()) {
                    PlaylistRowSection(section.title, section.subtitle, section.playlists, state)
                } else {
                    TrackRowSection(section.title, section.subtitle, section.tracks, state)
                }
            }
        }
    }
}

/** A radio for each mood, one click each, and the radio starting or playing named beside them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoodRow(state: AppState) {
    val radio by state.radio.collectAsState()
    FlowRow(Modifier.padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Mood.entries.forEach { mood ->
            AssistChip(
                onClick = { state.startMoodRadio(mood) },
                label = { Text(mood.label) },
                leadingIcon = { Icon(Icons.Default.Radio, null, Modifier.size(16.dp)) },
            )
        }
        val said = when {
            radio.starting -> t("Starting {0}…", radio.name)
            radio.problem != null -> radio.problem
            radio.name != null -> t("Playing {0}", radio.name)
            else -> null
        }
        said?.let { Text(it, Modifier.align(Alignment.CenterVertically), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
    }
}

/**
 * What Home says when there is nothing left on it to draw, rather than an empty page that looks broken.
 *
 * [everything] is every part put away on purpose, which deserves a different word from parts that are
 * still on but have nothing in them yet. Either way the way back is one click.
 */
@Composable
private fun HomePutAway(everything: Boolean, state: AppState) {
    Column(Modifier.fillMaxWidth().padding(vertical = 72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.AutoAwesome, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text(if (everything) t("Home is all put away") else t("Nothing here just now"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            if (everything) {
                t("You have hidden every part of it. The music is a search away, and Home comes back whenever you like.")
            } else {
                t("Play something and it will be waiting here, or bring back more of Home.")
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.widthIn(max = 460.dp),
        )
        Spacer(Modifier.height(18.dp))
        FilledTonalButton({ openSettingsPage(state, SettingsPage.BROWSING, t("On Home")) }) {
            Icon(Icons.Default.Tune, null, Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text(t("Choose what Home shows"))
        }
    }
}

/**
 * The greeting and the filter: on one line, the filter at the far end, where both fit, and the filter under
 * the greeting where they do not.
 *
 * With every service in it the filter is wider than a narrow window has room for beside the greeting, and
 * made to share the line anyway the greeting stood one letter to a line. Measured rather than guessed at a
 * window width, since the names, the text size and the greeting itself all change how much room it takes.
 * Without a greeting the filter keeps the far end on its own.
 */
@Composable
private fun HomeHeader(greeting: String?, filter: @Composable () -> Unit) {
    Layout(
        content = {
            if (greeting != null) ScreenTitle(greeting, 32.sp, maxLines = 1)
            Box { filter() }
        },
    ) { measurables, constraints ->
        val title = if (greeting != null) measurables.first() else null
        val chips = measurables.last()
        val width = constraints.maxWidth
        val gap = 24.dp.roundToPx()
        val oneLine = title == null ||
            title.maxIntrinsicWidth(constraints.maxHeight) + gap + chips.maxIntrinsicWidth(constraints.maxHeight) <= width
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val titlePlaced = title?.measure(loose)
        val chipsPlaced = chips.measure(loose)
        if (oneLine) {
            val height = maxOf(titlePlaced?.height ?: 0, chipsPlaced.height)
            layout(width, height) {
                // Along the bottom, where the greeting's letters sit, as the row had them.
                titlePlaced?.place(0, height - titlePlaced.height)
                chipsPlaced.place(width - chipsPlaced.width, height - chipsPlaced.height)
            }
        } else {
            val between = 14.dp.roundToPx()
            layout(width, titlePlaced!!.height + between + chipsPlaced.height) {
                titlePlaced.place(0, 0)
                chipsPlaced.place(0, titlePlaced.height + between)
            }
        }
    }
}

/** Greeting keyed to the actual clock rather than a fixed string. */
private fun greeting(): String = when (java.time.LocalTime.now().hour) {
    in 5..11 -> t("Good morning")
    in 12..17 -> t("Good afternoon")
    in 18..22 -> t("Good evening")
    else -> t("Still up")
}

@Composable
private fun FilterChips(selected: ProviderFilter, select: (ProviderFilter) -> Unit) {
    val row = rememberScrollState()
    // A row of buttons that stay pressed in under a Windows skin, as a toolbar's choice of view did.
    if (skinned()) {
        Row(Modifier.dragSideways(row).horizontalScroll(row), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            ProviderFilter.entries.forEach { filter ->
                FilterChip(selected == filter, { select(filter) }, label = { Text(filter.displayName) })
            }
        }
        return
    }
    // Sideways, when even a line of its own is narrower than every service's name: see HomeHeader.
    Row(Modifier.dragSideways(row).horizontalScroll(row), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProviderFilter.entries.forEach { filter ->
            val active = selected == filter
            Surface(
                onClick = { select(filter) },
                shape = RoundedCornerShape(10.dp),
                color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary.copy(alpha = .45f) else MaterialTheme.colorScheme.outline.copy(alpha = .55f)),
            ) {
                Text(
                    filter.displayName,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** A cover in Home's Big tiles. */
private val TILE_WIDTH = 268.dp

@Composable
private fun TrackRowSection(title: String, subtitle: String?, tracks: List<Track>, state: AppState) {
    // A section already names its service, so a per-card badge would be the same word a third time. The badge
    // only earns its place when a row actually mixes services.
    val preferences = state.settings.collectAsState().value.preferences
    val mixedProviders = when (preferences.badgePolicy) {
        BadgePolicy.ALWAYS -> true
        BadgePolicy.NEVER -> false
        BadgePolicy.AUTO -> tracks.map { it.provider }.distinct().size > 1
    }
    Column(Modifier.padding(vertical = 14.dp)) {
        SectionTitle(title, 21.sp)
        subtitle?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .8f), fontSize = 12.sp)
        }
        Spacer(Modifier.height(14.dp))
        if (preferences.homeLayout == HomeLayout.COMPACT) {
            HomeList(tracks.size) { index ->
                val track = tracks[index]
                HomeListRow(track.title, track.displayArtist(), { RemoteArtwork(track.artworkUrl, track.provider, it) }, { state.playFromHome(track, tracks) }) { TrackMenu(track, state) }
            }
            return@Column
        }
        val tiles = preferences.homeLayout == HomeLayout.TILES
        Shelf(preferences.density.space(if (tiles) 22 else 16).dp) {
            items(tracks, key = { it.queueKey }) { track ->
                TrackCard(track, tracks, state, showBadge = mixedProviders, width = if (tiles) TILE_WIDTH else preferences.density.cover(preferences.cardSize.widthDp).dp)
            }
        }
    }
}

/**
 * A shelf of playlists and albums, which open rather than play.
 *
 * Most of what a service puts on its home page is this. Clicking one goes to the library, because that
 * is where the playlist screen lives -- opening something the listener cannot then see would be the same
 * as doing nothing at all.
 */
@Composable
private fun PlaylistRowSection(
    title: String,
    subtitle: String?,
    playlists: List<Playlist>,
    state: AppState,
) {
    val preferences = state.settings.collectAsState().value.preferences
    val cardWidth = if (preferences.homeLayout == HomeLayout.TILES) TILE_WIDTH else preferences.density.cover(preferences.cardSize.widthDp).dp
    Column(Modifier.padding(vertical = 14.dp)) {
        SectionTitle(title, 21.sp)
        subtitle?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .8f), fontSize = 12.sp)
        }
        Spacer(Modifier.height(14.dp))
        if (preferences.homeLayout == HomeLayout.COMPACT) {
            HomeList(playlists.size) { index ->
                val playlist = playlists[index]
                HomeListRow(
                    playlist.title, playlist.cardLine(), { RemoteArtwork(playlist.artworkUrl, playlist.provider, it) },
                    {
                        state.openPlaylist(playlist)
                        state.navigate(Destination.LIBRARY)
                    },
                ) {}
            }
            return@Column
        }
        Shelf(16.dp) {
            items(playlists, key = { it.playlistKey }) { playlist -> PlaylistCard(playlist, cardWidth, state) }
        }
    }
}

/**
 * What a card says under its name: "Artist" for an artist, "Album" and whose for an album, and whose a playlist is
 * for anything else -- so a shelf of search results, where one service's albums sit beside another's playlists,
 * says which is which.
 *
 * Which is an artist and which an album is the core's to say ([isArtistPage], [isAlbumPage]), the same way for
 * every service that opens them as playlists. For a Bandcamp artist the owner is where they are from, when Bandcamp
 * says -- "Artist · Bristol" -- and the services that call their artists' owner "Artist" are not said twice.
 */
internal fun Playlist.cardLine(): String? {
    val owner = ownerName?.takeIf { it.isNotBlank() }
    return when {
        isArtistPage() -> listOfNotNull(t("Artist"), owner?.takeUnless { it.equals("Artist", ignoreCase = true) }).joinToString(" · ")
        isAlbumPage() -> listOfNotNull(t("Album"), owner).joinToString(" · ")
        else -> owner
    }
}

/**
 * One playlist, album or artist on a shelf: its cover and its name, opening its page when clicked.
 *
 * An artist is drawn round and says it is one where an album says whose it is. A shelf of search results
 * mixes the two, and a square photograph of somebody reads as an album cover.
 */
@Composable
private fun PlaylistCard(playlist: Playlist, width: Dp, state: AppState) {
    val artist = playlist.isArtistPage()
    if (skinned()) {
        SkinPlaylistCard(playlist, width, artist, playlist.cardLine()) {
            state.openPlaylist(playlist)
            state.navigate(Destination.LIBRARY)
        }
        return
    }
    val shape = if (artist) CircleShape else RoundedCornerShape(11.dp)
    Column(
        Modifier
            .width(width)
            .clickable {
                state.openPlaylist(playlist)
                state.navigate(Destination.LIBRARY)
            },
    ) {
        Box(Modifier.size(width).clip(shape)) {
            if (playlist.artworkUrl != null) {
                RemoteArtwork(playlist.artworkUrl, playlist.provider, Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = .6f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (artist) Icon(Icons.Default.Person, null, Modifier.size(width / 3), tint = ink(.45f))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            playlist.title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        playlist.cardLine()?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackCard(
    track: Track,
    sourceQueue: List<Track>,
    state: AppState,
    showBadge: Boolean = false,
    width: Dp = state.settings.collectAsState().value.preferences.let { it.density.cover(it.cardSize.widthDp) }.dp,
) {
    val preferences = state.settings.collectAsState().value.preferences
    if (skinned()) {
        SkinTrackCard(
            track,
            track.displayArtist(),
            width,
            showBadge,
            alwaysShowControls = preferences.hoverControls == HoverControls.ALWAYS,
            play = { state.playFromHome(track, sourceQueue) },
        ) { TrackMenu(track, state) }
        return
    }
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    // Whether controls hide until pointed at is a preference; some people would rather always see them.
    val hovered = isHovered || preferences.hoverControls == HoverControls.ALWAYS
    val cardWidth = width
    // The cover rises a touch under the pointer, which says "this can be played" before anything is clicked.
    val lift by animateFloatAsState(if (isHovered) 1.035f else 1f, motionSpec(MotionTiming.QUICK + 40), label = "card-lift")
    Surface(
        // A radio started from the song, or the rest of its shelf, as Settings › Playback and queue says: see playFromHome.
        onClick = { state.playFromHome(track, sourceQueue) },
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        interactionSource = interaction,
        modifier = Modifier.width(cardWidth).hoverable(interaction),
    ) {
        Column {
            Box(Modifier.size(cardWidth).graphicsLayer { scaleX = lift; scaleY = lift }.clip(RoundedCornerShape(14.dp))) {
                RemoteArtwork(track.artworkUrl, track.provider, Modifier.fillMaxSize())
                if (showBadge) {
                    Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { ProviderBadge(track.provider, compact = true, onArtwork = true) }
                }
                if (hovered) {
                    if (isHovered) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .28f)))
                    Box(Modifier.align(Alignment.TopEnd).padding(2.dp)) { TrackMenu(track, state) }
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(10.dp).size(38.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Default.PlayArrow, t("Play"), tint = MaterialTheme.colorScheme.onPrimary) }
                }
            }
            Spacer(Modifier.height(9.dp))
            // Two lines, because one-line titles were cutting off mid-word.
            Text(
                track.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 17.sp,
            )
            // yt-dlp leaves the uploader blank in flat listings, which used to render as the service name under
            // every single card. Better to show nothing than to repeat the row heading.
            track.displayArtist()?.let { artist ->
                Text(
                    artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .78f),
                    fontSize = 12.sp,
                )
            }
        }
    }
}

/** The artist worth showing, or null when all we have is a stand-in for the service. */
private fun Track.displayArtist(): String? = artistLine
    .takeIf { line ->
        line.isNotBlank() &&
            !line.equals(provider.displayName, ignoreCase = true) &&
            !line.equals("YouTube", ignoreCase = true) &&
            !line.equals("YouTube Music", ignoreCase = true) &&
            !line.equals("SoundCloud", ignoreCase = true)
    }

@Composable
internal fun LibraryScreen(state: AppState) {
    val library by state.library.collectAsState()

    LaunchedEffect(Unit) { state.refreshLibrary() }

    var newPlaylistOpen by remember { mutableStateOf(false) }
    var importOpen by remember { mutableStateOf(false) }
    var smartOpen by remember { mutableStateOf(false) }

    if (smartOpen) {
        SmartPlaylistDialog(t("New smart playlist"), "", SmartRules(), readyMade = true) { name, rules ->
            smartOpen = false
            if (name != null && rules != null) state.createSmartPlaylist(name, rules)?.let(state::openLocalPlaylist)
        }
    }
    if (newPlaylistOpen) {
        val likes by state.likes.collectAsState()
        val sync by state.playlistSyncState.collectAsState()
        NewPlaylistDialog(
            title = t("New playlist"),
            confirmLabel = t("Create"),
            soundCloudReady = likes.soundCloudReady,
            youTubeReady = likes.youTubeReady,
            noctoriumNote = noctoriumPlaylistNote(sync),
            togetherReady = state.account.collectAsState().value.user != null,
        ) { name, destination ->
            newPlaylistOpen = false
            if (name != null) {
                when (destination) {
                    PlaylistDestination.NOCTORIUM -> state.createPlaylist(name, noctorium = true)
                    PlaylistDestination.SPICE -> state.createPlaylist(name)
                    PlaylistDestination.TOGETHER -> state.createSharedPlaylist(name)
                    PlaylistDestination.SOUNDCLOUD -> state.createSoundCloudPlaylist(name)
                    PlaylistDestination.YOUTUBE -> state.createYouTubePlaylist(name)
                }
            }
        }
    }
    if (importOpen) {
        ImportLinkDialog { link ->
            importOpen = false
            link?.let { state.importSharedPlaylist(it) }
        }
    }

    // Opening a playlist slides it in, and going back slides it out again, the way the phone does.
    val view = library.openLocalPlaylist?.let { "local:${it.id}" }
        ?: library.openPlaylist?.let { "playlist:${it.playlistKey}" }
        ?: "list"
    MotionContent(view, Modifier.fillMaxSize(), kind = MotionKind.PAGE, forward = { _, to -> to != "list" }) { shown ->
        // Kept after they are let go of, so a page sliding away still shows what it was showing.
        val local = rememberLast(library.openLocalPlaylist?.takeIf { "local:${it.id}" == shown })
        val service = rememberLast(library.openPlaylist?.takeIf { "playlist:${it.playlistKey}" == shown })
        when {
            shown.startsWith("local:") -> local?.let { LocalPlaylistDetail(it, library.notice, library.noticeIsProblem, state) }
            shown.startsWith("playlist:") -> service?.let { PlaylistDetail(it, library, state) }
            else -> LibraryList(library.ordered(state.settings.collectAsState().value.preferences), state, { newPlaylistOpen = true }, { importOpen = true }, { smartOpen = true })
        }
    }
}

/** A page's name with its buttons beside it, or under it where the page is narrower than [stackUnder]. */
@Composable
private fun HeadingWithActions(stackUnder: androidx.compose.ui.unit.Dp, heading: @Composable RowScope.() -> Unit, actions: @Composable () -> Unit) =
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < stackUnder) Column {
            Row(verticalAlignment = Alignment.CenterVertically, content = heading)
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) { actions() }
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically, content = heading)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
        }
    }

/** The library itself: the playlists made here, and the ones from the connected accounts. */
@Composable
private fun LibraryList(library: LibraryState, state: AppState, newPlaylist: () -> Unit, importLink: () -> Unit, newSmart: () -> Unit) {
    val accountLists = rememberLazyListState()
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp)) {
        Spacer(Modifier.height(26.dp))
        HeadingWithActions(820.dp, {
            Column(Modifier.weight(1f)) {
                ScreenTitle(t("Your library"), 34.sp)
                Text(
                    t("Playlists you made or imported here, and playlists from your accounts and the links you follow."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
        }) {
            Button(newPlaylist) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(7.dp)); Text(t("New playlist"))
            }
            OutlinedButton(newSmart) {
                Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text(t("Smart playlist"))
            }
            OutlinedButton(importLink) {
                Icon(Icons.Default.Link, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text(t("Paste link"))
            }
            IconButton({ state.refreshLibrary(force = true) }, enabled = !library.loading) {
                Icon(Icons.Default.Refresh, t("Reload playlists"))
            }
        }
        Spacer(Modifier.height(10.dp))
        library.notice?.let { LibraryNotice(it, library.noticeIsProblem, state::clearLibraryNotice) }
        val downloads by state.downloadState.collectAsState()
        downloads.message?.let { LibraryNotice(it, state::clearDownloadMessage) }
        if (downloads.entries.isNotEmpty() || downloads.active.isNotEmpty()) {
            OfflineDownloadsCard(downloads, state)
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(6.dp))
        val invites by state.playlistInvites.collectAsState()
        invites.forEach { invite ->
            PlaylistInviteCard(invite, state)
            Spacer(Modifier.height(9.dp))
        }
        // Every liked song first, then each service's own, as wide cards: what is opened most, where it is found first.
        library.likes?.let { likes ->
            LikedCard(likes.title, listOf(songs(likes.trackCount), t("All in one place")), Modifier.fillMaxWidth().widthIn(max = 1052.dp)) { state.openLocalPlaylist(likes) }
            Spacer(Modifier.height(12.dp))
        }
        val liked = remember(library.playlists) { library.playlists.filter { it.isLikedCollection() } }
        if (liked.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                liked.forEach { playlist -> LikedCard(playlist.title, listOfNotNull(playlist.provider.displayName, playlist.trackCount?.let(::songs)), Modifier.weight(1f).widthIn(max = 520.dp)) { state.openPlaylist(playlist) } }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (library.madeHere.isNotEmpty()) {
            LazyColumn(
                Modifier.heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(library.madeHere, key = { it.id }) { playlist ->
                    LocalPlaylistRow(playlist, state) { state.openLocalPlaylist(playlist) }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                t("From your accounts and links"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(9.dp))
        }
        when {
            library.loading && library.playlists.isEmpty() -> LoadingSection()
            library.needsSoundCloudUsername && library.playlists.isEmpty() ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { SoundCloudNamePrompt(state) }
            library.errorMessage != null && library.playlists.isEmpty() -> LibraryProblem(library.errorMessage!!, state)
            library.playlists.isEmpty() -> EmptyScreen(t("No playlists yet"), t("Playlists you own on a connected service appear here."))
            else -> LazyColumn(
                Modifier.classicScrollbar(accountLists),
                state = accountLists,
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = chromePadding(bottom = 28.dp),
            ) {
                library.errorMessage?.let { message ->
                    item { LibraryProblemBanner(message) }
                }
                if (library.needsSoundCloudUsername) {
                    item { SoundCloudNamePrompt(state) }
                }
                items(library.playlists.filterNot { it.isLikedCollection() }, key = { it.playlistKey }) { playlist ->
                    PlaylistRow(playlist, state) { state.openPlaylist(playlist) }
                }
            }
        }
    }
}

private fun songs(count: Int) = if (count == 1) t("1 song") else t("{0} songs", count)

/**
 * Liked songs as the library heads them, all of them or a service's: a wide card in the theme's own colours, a heart, the collection's
 * name as the service calls it -- Liked Music, Liked tracks, Liked Songs -- and whose it is.
 */
@Composable
private fun LikedCard(title: String, about: List<String>, modifier: Modifier = Modifier, open: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = open,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = modifier.height(96.dp),
    ) {
        Box(
            Modifier.fillMaxSize().background(Brush.linearGradient(listOf(scheme.primary.copy(alpha = .85f), scheme.tertiary.copy(alpha = .6f), scheme.primaryContainer))),
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(scheme.onPrimary.copy(alpha = .18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Favorite, null, Modifier.size(30.dp), tint = scheme.onPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = scheme.onPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        about.joinToString("  ·  "),
                        color = scheme.onPrimary.copy(alpha = .85f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(Icons.Default.PlayArrow, null, Modifier.size(26.dp), tint = scheme.onPrimary.copy(alpha = .9f))
            }
        }
    }
}

@Composable
private fun LibraryNotice(message: String, dismiss: () -> Unit) = LibraryNotice(message, problem = false, dismiss)

/** A short word on what just happened; with [problem], on what did not, so a refusal is never shown with a tick. */
@Composable
private fun LibraryNotice(message: String, problem: Boolean, dismiss: () -> Unit) {
    val icon = if (problem) Icons.Default.WarningAmber else Icons.Default.CheckCircle
    val tint = if (problem) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    // The information bar under a Windows skin.
    if (skinned()) {
        InfoBar(icon, message, tint, dismiss)
        return
    }
    Surface(
        color = if (problem) MaterialTheme.colorScheme.errorContainer.copy(alpha = .35f)
        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = .5f),
        shape = RoundedCornerShape(11.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(17.dp), tint = tint)
            Spacer(Modifier.width(9.dp))
            SelectionContainer(Modifier.weight(1f)) { Text(message, fontSize = 12.sp) }
            IconButton(dismiss, Modifier.size(26.dp)) { Icon(Icons.Default.Close, t("Dismiss"), Modifier.size(15.dp)) }
        }
    }
}

/**
 * What is said under a playlist of Noctorium's own: how many tracks, and where it came from -- made here, or made by
 * an import of Spotify's data download, which is a copy of a Spotify playlist and should not claim to be the
 * listener's handiwork here.
 */
internal fun localPlaylistLine(playlist: LocalPlaylist): String {
    // A smart playlist keeps no songs, only its rules; its count is the songs they chose when it was opened.
    if (playlist.smart != null) {
        val kind = if (playlist.synced) t(" • Noctorium playlist") else ""
        return if (playlist.tracks.isEmpty()) t("Smart playlist{0}", kind) else t("Smart playlist • {0} now{1}", pluralTracks(playlist.trackCount), kind)
    }
    playlist.shared?.let { return "${pluralTracks(playlist.trackCount)} • ${it.line}" }
    if (playlist.isLikes) return pluralTracks(playlist.trackCount)
    val made = when (playlist.importedFrom?.source) {
        null -> t("made in Noctorium")
        app.noctorium.playlists.PlaylistImport.SPOTIFY_DATA -> t("imported from Spotify")
        else -> t("imported")
    }
    // Said of a Noctorium playlist only: a local one is what every playlist was before, and still is unless chosen.
    val kind = if (playlist.synced) t(" • Noctorium playlist") else ""
    return "${pluralTracks(playlist.trackCount)}$kind • $made"
}

/** Pins the playlist to the top of the Library and the sidebar, or unpins it: lit while it is pinned. */
@Composable
private fun PinButton(state: AppState, key: String) {
    val pinned = key in state.settings.collectAsState().value.preferences.pinnedPlaylists
    IconButton({ state.togglePin(key) }) {
        Icon(
            Icons.Default.PushPin,
            if (pinned) t("Unpin") else t("Pin to the top"),
            Modifier.size(18.dp),
            tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .45f),
        )
    }
}

@Composable
internal fun LocalPlaylistRow(playlist: LocalPlaylist, state: AppState, open: () -> Unit) {
    ListRow(onClick = open, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .42f).solidOnGlow(), shape = RoundedCornerShape(13.dp)) {
        Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(skinShape(RoundedCornerShape(9.dp)))
                    .background(Brush.linearGradient(listOf(NoctoriumLavender, NoctoriumPurpleStrong))),
                contentAlignment = Alignment.Center,
            ) {
                // Its first song's cover, as in the sidebar.
                val first = playlist.tracks.firstOrNull()
                first?.artworkUrl?.let { RemoteArtwork(it, first.provider, Modifier.fillMaxSize()) }
                    ?: Icon(Icons.AutoMirrored.Filled.QueueMusic, null, Modifier.size(24.dp), tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(playlist.title, Modifier.weight(1f, fill = false), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (playlist.synced) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.CloudSync, t("Noctorium playlist: on every device"), Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    if (playlist.shared != null) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.Group, t("Made together with friends"), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Text(
                    localPlaylistLine(playlist),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
            PinButton(state, playlist.libraryKey)
            IconButton({ state.copyPlaylistShareLink(playlist) }) {
                Icon(Icons.Default.Share, t("Copy share link"), Modifier.size(18.dp))
            }
            NoctoriumBadge()
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LocalPlaylistDetail(kept: LocalPlaylist, notice: String?, noticeIsProblem: Boolean, state: AppState) {
    // Likes can be narrowed to one service; what is played, downloaded and copied is then that service's too.
    val services = remember(kept.tracks) { if (kept.isLikes) kept.services() else emptyList() }
    var only by remember(kept.id) { mutableStateOf<ProviderType?>(null) }
    val playlist = remember(kept, only) { kept.shown(only.takeIf { it in services }) }
    var renameOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var rulesOpen by remember { mutableStateOf(false) }
    var peopleOpen by remember { mutableStateOf(false) }
    val songs = rememberLazyListState()
    val shared = playlist.shared
    if (shared != null) LaunchedEffect(playlist.id) { state.followSharedPlaylist(playlist.id) }
    if (peopleOpen) SharedPeopleDialog(playlist, state, { peopleOpen = false })

    val rules = playlist.smart
    if (rulesOpen && rules != null) {
        SmartPlaylistDialog(t("Edit rules"), playlist.title, rules, readyMade = false) { _, changed ->
            rulesOpen = false
            changed?.let { state.setSmartRules(playlist.id, it) }
        }
    }

    if (renameOpen) {
        PlaylistNameDialog(t("Rename playlist"), playlist.title, t("Rename")) { title ->
            renameOpen = false
            title?.let { state.renamePlaylist(playlist.id, it) }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (shared?.owned == false) t("Leave \"{0}\"?", playlist.title) else t("Delete \"{0}\"?", playlist.title)) },
            text = {
                Text(
                    if (shared != null) sharedGoodbye(shared.owned)
                    else if (playlist.synced) t("The playlist is removed from Noctorium on every device. The tracks themselves are untouched.")
                    else t("The playlist is removed from Noctorium. The tracks themselves are untouched."),
                )
            },
            confirmButton = {
                Button({ confirmDelete = false; state.deletePlaylist(playlist.id) }) { Text(if (shared?.owned == false) t("Leave") else t("Delete")) }
            },
            dismissButton = { OutlinedButton({ confirmDelete = false }) { Text(t("Keep")) } },
        )
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp)) {
        Spacer(Modifier.height(22.dp))
        HeadingWithActions(620.dp, {
            IconButton(state::closeLocalPlaylist) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Back to library")) }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                ScreenTitle(playlist.title, 27.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    localPlaylistLine(playlist),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
        }) {
            if (playlist.tracks.isNotEmpty()) {
                Button({ state.playLocalPlaylist(playlist) }) {
                    Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(7.dp)); Text(whereItPlays(t("Play all"), state))
                }
                val downloads by state.downloadState.collectAsState()
                // Counted over what may be kept: a Bandcamp song in the list is not one more to download.
                downloadsLeft(playlist.tracks, state::canKeep) { downloads.isDownloaded(it) }?.let { missing ->
                    OutlinedButton({ state.downloadAll(playlist.tracks) }, enabled = missing > 0) {
                        Icon(Icons.Default.Download, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        // Naming how many are left makes clear that a second press is not needed, and that a
                        // playlist already kept is finished rather than the button being broken.
                        Text(if (missing == 0) t("All downloaded") else t("Download {0}", missing))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (playlist.isLikes) LikesTools(playlist, services, only, state) { only = it } else {
        // Only the songs each service can hold go up to it: a Bandcamp or Spotify song's id means nothing to
        // YouTube, and the core's own filter keeps out SoundCloud alone. See acceptsTrack.
        val forSoundCloud = playlist.tracks.filter { ProviderType.SOUNDCLOUD.acceptsTrack(it) }
        val forYouTube = playlist.tracks.filter { ProviderType.YOUTUBE_MUSIC.acceptsTrack(it) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (shared != null) Button({ peopleOpen = true }) {
                Icon(Icons.Default.Group, null, Modifier.size(17.dp)); Spacer(Modifier.width(7.dp)); Text(if (shared.owned) t("Invite friends") else t("Who is in it"))
            }
            OutlinedButton({ state.copyPlaylistShareLink(playlist) }) {
                Icon(Icons.Default.Share, null, Modifier.size(17.dp)); Spacer(Modifier.width(7.dp)); Text(t("Copy share link"))
            }
            OutlinedButton({ state.copyPlaylistAsText(playlist) }) {
                Icon(Icons.Default.ContentCopy, null, Modifier.size(17.dp)); Spacer(Modifier.width(7.dp)); Text(t("Copy as text"))
            }
            if (playlist.smart != null) OutlinedButton({ rulesOpen = true }) { Text(t("Edit rules")) }
            if (shared?.owned != false) OutlinedButton({ renameOpen = true }) { Text(t("Rename")) }
            OutlinedButton({ confirmDelete = true }) { Text(if (shared?.owned == false) t("Leave") else t("Delete")) }
            if (shared == null && playlist.smart == null) OutlinedButton({ state.createSharedPlaylist(playlist.title, playlist.tracks) }) {
                Icon(Icons.Default.Group, null, Modifier.size(17.dp)); Spacer(Modifier.width(7.dp)); Text(t("Make it together with friends"))
            }
            // Which kind it is, and the way to make it the other.
            if (shared != null) {
                // Neither: it is its friends', on the account.
            } else if (playlist.synced) {
                OutlinedButton({ state.setPlaylistNoctorium(playlist.id, false) }) {
                    Icon(Icons.Default.PhoneAndroid, null, Modifier.size(17.dp)); Spacer(Modifier.width(7.dp)); Text(t("Keep on this computer only"))
                }
            } else {
                OutlinedButton({ state.setPlaylistNoctorium(playlist.id, true) }) {
                    Icon(Icons.Default.CloudSync, null, Modifier.size(17.dp)); Spacer(Modifier.width(7.dp)); Text(t("Make it a Noctorium playlist"))
                }
            }
            if (forSoundCloud.isNotEmpty()) {
                OutlinedButton({ state.publishPlaylistToSoundCloud(playlist.copy(tracks = forSoundCloud)) }) {
                    Icon(Icons.Default.CloudUpload, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(t("Save to SoundCloud"))
                }
            }
            if (forYouTube.isNotEmpty()) {
                OutlinedButton({ state.publishPlaylistToYouTube(playlist.copy(tracks = forYouTube)) }) {
                    Icon(Icons.Default.CloudUpload, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(t("Save to YouTube Music"))
                }
            }
        }
        }
        Spacer(Modifier.height(10.dp))
        notice?.let { LibraryNotice(it, noticeIsProblem, state::clearLibraryNotice) }
        Spacer(Modifier.height(8.dp))
        Text(
            if (playlist.isLikes) likesNote(state.playlistSyncState.collectAsState().value)
            else if (shared != null) t("Everybody in it can add, remove and move songs.")
            else t("A share link carries the whole playlist inside it, so anyone with Noctorium can paste it and get the same tracks."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(12.dp))
        if (playlist.tracks.isEmpty() && rules != null) {
            EmptyScreen(t("No songs match yet"), t("The rules choose from the songs played on this computer and in your playlists. Edit the rules, or listen a while."))
        } else if (playlist.tracks.isEmpty() && playlist.isLikes) {
            EmptyScreen(t("Nothing here yet"), t("Press the heart on any song to keep it here."))
        } else if (playlist.tracks.isEmpty()) {
            EmptyScreen(t("Nothing here yet"), t("Use the ⋮ menu on any track to add it to this playlist."))
        } else {
            LazyColumn(Modifier.classicScrollbar(songs), state = songs, verticalArrangement = Arrangement.spacedBy(7.dp), contentPadding = chromePadding(bottom = 28.dp)) {
                itemsIndexed(playlist.tracks, key = { _, track -> track.queueKey }) { index, track ->
                    // Rows glide to where they belong when one is taken out, instead of the rest jumping up.
                    Row(if (LocalMotion.current) Modifier.animateItem() else Modifier, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { TrackRow(track, playlist.tracks, state, note = shared?.addedBy(track)?.let { t("Added by {0}", it) }) }
                        // A smart playlist's songs are its rules' to choose.
                        if (playlist.isLikes) LikeButton(track, state)
                        else if (rules == null) {
                            IconButton({ state.moveInLocalPlaylist(playlist.id, index, index - 1) }, Modifier.size(34.dp), enabled = index > 0) {
                                Icon(Icons.Default.KeyboardArrowUp, t("Move up"), Modifier.size(18.dp))
                            }
                            IconButton({ state.moveInLocalPlaylist(playlist.id, index, index + 1) }, Modifier.size(34.dp), enabled = index < playlist.tracks.lastIndex) {
                                Icon(Icons.Default.KeyboardArrowDown, t("Move down"), Modifier.size(18.dp))
                            }
                            IconButton({ state.removeTrackFromPlaylist(playlist.id, track.queueKey) }) {
                                Icon(Icons.Default.RemoveCircleOutline, t("Remove from playlist"), Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** What can be done with Likes: shown a service at a time, and copied as text. It is not renamed, shared or deleted. */
@Composable
private fun LikesTools(shown: LocalPlaylist, services: List<ProviderType>, only: ProviderType?, state: AppState, choose: (ProviderType?) -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.Center) {
        if (services.size > 1) {
            FilterChip(only !in services, { choose(null) }, label = { Text(t("All")) })
            services.forEach { service -> FilterChip(only == service, { choose(service) }, label = { Text(service.displayName) }) }
        }
        if (shown.tracks.isNotEmpty()) OutlinedButton({ state.copyPlaylistAsText(shown) }) {
            Icon(Icons.Default.ContentCopy, null, Modifier.size(17.dp)); Spacer(Modifier.width(7.dp)); Text(t("Copy as text"))
        }
    }

private fun likesNote(sync: app.noctorium.playlists.PlaylistSyncState) =
    t("Everything you like on YouTube Music and SoundCloud, and every other song you give a heart. Take a heart off here and the song is unliked there too.") +
        if (sync.kind == app.noctorium.playlists.PlaylistCloudKind.NONE) " " + t("To have them on all your devices, choose where they are kept in Settings › Noctorium playlists.") else ""

/** Said before deleting a shared playlist, or leaving one that is somebody else's. */
private fun sharedGoodbye(owned: Boolean) =
    if (owned) t("It goes for everybody in it. The tracks themselves are untouched.") else t("It goes from your library. What you added stays with the others.")

/** Where a new playlist should live. Noctorium always works; the services need a signed-in account. */
private enum class PlaylistDestination(label: String) {
    /** On every Noctorium the listener uses, through the place chosen in Settings › Noctorium playlists. */
    NOCTORIUM("Noctorium playlist"),
    /** On this computer only. */
    SPICE("Local playlist"),
    /** On the Noctorium account, made together with friends. */
    TOGETHER("Together with friends"),
    SOUNDCLOUD("On SoundCloud"),
    YOUTUBE("On YouTube Music"),
    ;

    private val labelInEnglish = label
    val label: String get() = t(labelInEnglish)
}

/**
 * Names a new playlist and chooses where it is created.
 *
 * A playlist made here can live only in Noctorium or go straight onto a connected account, so the choice sits
 * beside the name rather than being decided for the listener.
 */
@Composable
private fun NewPlaylistDialog(
    title: String,
    confirmLabel: String,
    soundCloudReady: Boolean,
    youTubeReady: Boolean,
    /**
     * Why a service is unavailable, when it is not the sign-in.
     *
     * A SoundCloud track cannot go in a YouTube Music playlist and the option is rightly greyed out, but
     * saying "sign in under Settings" about an account that is signed in sends somebody to check it, which
     * cost me a detour on an account that was working perfectly.
     */
    unavailableNote: String = t("Sign in under Settings to use this."),
    /** What a Noctorium playlist would be: where it is kept, or that somewhere has yet to be chosen. */
    noctoriumNote: String = t("On every device you use Noctorium on."),
    /** Whether there is a Noctorium account to make one on with friends. */
    togetherReady: Boolean,
    finish: (String?, PlaylistDestination) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf(PlaylistDestination.NOCTORIUM) }

    AlertDialog(
        onDismissRequest = { finish(null, destination) },
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    name,
                    { name = it.take(120) },
                    label = { Text(t("Playlist name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().tracksTyping(),
                )
                Spacer(Modifier.height(16.dp))
                Text(t("Create it"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    PlaylistDestination.entries.forEach { option ->
                        val available = when (option) {
                            PlaylistDestination.NOCTORIUM, PlaylistDestination.SPICE -> true
                            PlaylistDestination.TOGETHER -> togetherReady
                            PlaylistDestination.SOUNDCLOUD -> soundCloudReady
                            PlaylistDestination.YOUTUBE -> youTubeReady
                        }
                        val selected = destination == option
                        val note = when {
                            option == PlaylistDestination.NOCTORIUM -> noctoriumNote
                            option == PlaylistDestination.SPICE -> t("Stays on this computer only, any service.")
                            option == PlaylistDestination.TOGETHER ->
                                if (available) t("You invite friends, and everybody adds songs.") else t("Needs a Noctorium account, under Settings › You.")
                            available && option == PlaylistDestination.SOUNDCLOUD ->
                                t("Made on your account, private until you change it.")
                            available -> t("Made on your YouTube account, private until you change it.")
                            else -> unavailableNote
                        }
                        // Option buttons with what each means beneath them, under a Windows skin.
                        if (skinned()) {
                            OptionWithNote(option.label, note, selected, available) { destination = option }
                            return@forEach
                        }
                        Surface(
                            onClick = { destination = option },
                            enabled = available,
                            shape = RoundedCornerShape(11.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .5f)
                            else ink(.04f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = .5f)
                                else ink(.08f),
                            ),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected, { destination = option }, enabled = available)
                                Spacer(Modifier.width(4.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        option.label,
                                        fontSize = 13.sp,
                                        color = if (available) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .5f),
                                    )
                                    Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button({ finish(name, destination) }, enabled = name.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = { OutlinedButton({ finish(null, destination) }) { Text(t("Cancel")) } },
    )
}

@Composable
internal fun PlaylistNameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    finish: (String?) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = { finish(null) },
        title = { Text(title) },
        text = {
            OutlinedTextField(
                name,
                { name = it.take(120) },
                label = { Text(t("Playlist name")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().tracksTyping(),
            )
        },
        confirmButton = { Button({ finish(name) }, enabled = name.isNotBlank()) { Text(confirmLabel) } },
        dismissButton = { OutlinedButton({ finish(null) }) { Text(t("Cancel")) } },
    )
}

@Composable
private fun ImportLinkDialog(finish: (String?) -> Unit) {
    var link by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { finish(null) },
        title = { Text(t("Paste a shared playlist")) },
        text = {
            Column {
                Text(
                    t("Paste a noctorium://playlist link someone sent you. The tracks travel inside the link, so nothing needs to be online."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    link,
                    { link = it },
                    label = { Text(t("Share link")) },
                    placeholder = { Text(PlaylistShareLink.PREFIX + "…") },
                    modifier = Modifier.fillMaxWidth().tracksTyping(),
                    maxLines = 4,
                )
            }
        },
        confirmButton = { Button({ finish(link) }, enabled = link.isNotBlank()) { Text(t("Import")) } },
        dismissButton = { OutlinedButton({ finish(null) }) { Text(t("Cancel")) } },
    )
}

@Composable
private fun SoundCloudNamePrompt(state: AppState) {
    var username by remember { mutableStateOf("") }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f).solidOnGlow(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.widthIn(max = 620.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Cloud, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(9.dp))
                Text(t("One thing needed for SoundCloud"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(7.dp))
            Text(
                t("SoundCloud finds your playlists by profile name, and the browser session does not reveal it. Open your SoundCloud profile and copy the last part of the address — soundcloud.com/<name>."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    username,
                    { username = it.take(80) },
                    label = { Text(t("Profile name or profile link")) },
                    placeholder = { Text("your-name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).tracksTyping(),
                )
                Spacer(Modifier.width(10.dp))
                Button({ state.setSoundCloudUsername(username) }, enabled = username.isNotBlank()) {
                    Icon(Icons.Default.Search, null); Spacer(Modifier.width(7.dp)); Text(t("Load playlists"))
                }
            }
            Spacer(Modifier.height(9.dp))
            Text(
                t("Your own sets are public, so this works whether or not the browser session is connected."),
                color = MaterialTheme.colorScheme.tertiary,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
internal fun PlaylistRow(playlist: Playlist, state: AppState? = null, open: () -> Unit) {
    ListRow(onClick = open, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .42f).solidOnGlow(), shape = RoundedCornerShape(13.dp)) {
        Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp)) { PlaylistIcon(playlist, skinShape(RoundedCornerShape(9.dp))) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(playlist.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(
                        playlist.ownerName,
                        playlist.trackCount?.let(::pluralTracks),
                    ).joinToString(" • ").ifBlank { playlist.provider.displayName },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state != null) PinButton(state, playlist.libraryKey)
            VisibilityBadge(playlist.shownVisibility, compact = true)
            Spacer(Modifier.width(7.dp))
            ProviderBadge(playlist.provider, compact = true)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun PlaylistDetail(playlist: Playlist, library: LibraryState, state: AppState) {
    // An artist has a page of their own, not a playlist's.
    library.openArtist?.let { artist ->
        ArtistDetail(playlist, artist, library, state)
        return
    }
    val songs = rememberLazyListState()
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp)) {
        Spacer(Modifier.height(22.dp))
        HeadingWithActions(620.dp, {
            IconButton(state::closePlaylist) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Back to library")) }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                ScreenTitle(playlist.title, 27.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        listOfNotNull(
                            playlist.provider.displayName,
                            playlist.ownerName,
                            playlist.tracks.size.takeIf { it > 0 }?.let { count ->
                                pluralTracks(count)
                            },
                        ).joinToString(" • "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // Artwork arrives in the background; a bare spinner says so without a running commentary.
                    if (library.openPlaylistEnriching) {
                        Spacer(Modifier.width(9.dp))
                        CircularProgressIndicator(Modifier.size(11.dp), strokeWidth = 1.5.dp)
                    }
                }
            }
        }) {
            if (playlist.tracks.isNotEmpty()) {
                Button({ state.playPlaylist(playlist) }) {
                    Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(7.dp)); Text(whereItPlays(t("Play all"), state))
                }
                val downloads by state.downloadState.collectAsState()
                // None for a Bandcamp album or artist, whose songs are bought rather than downloaded.
                downloadsLeft(playlist.tracks, state::canKeep) { downloads.isDownloaded(it) }?.let { missing ->
                    OutlinedButton({ state.downloadAll(playlist.tracks) }, enabled = missing > 0) {
                        Icon(Icons.Default.Download, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        // Naming how many are left makes clear that a second press is not needed, and that a
                        // playlist already kept is finished rather than the button being broken.
                        Text(if (missing == 0) t("All downloaded") else t("Download {0}", missing))
                    }
                }
            }
            // Where the download would be, for the services whose songs are not kept here: a Bandcamp release
            // or artist is a page on Bandcamp, where its music is bought.
            playlist.sourceUrl?.takeIf { playlist.provider == ProviderType.BANDCAMP }?.let { page ->
                OutlinedButton({ state.openExternalUrl(page) }) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(servicePageLabel(playlist.provider))
                }
            }
        }
        // Account actions sit on their own line: in the title row they crowded out the name entirely. A YouTube
        // playlist's page says whether it is the listener's own, and that page is what is loading, so its
        // actions wait for it rather than standing on somebody else's playlist for the second it takes.
        val youTube = playlist.provider == ProviderType.YOUTUBE_MUSIC || playlist.provider == ProviderType.YOUTUBE_VIDEO
        if (playlist.editableOnService() && !(youTube && library.openPlaylistLoading)) {
            Spacer(Modifier.height(12.dp))
            ServicePlaylistActions(playlist, state)
        }
        // What the last change made here came to, worked or turned down, beside the playlist it was made to.
        library.notice?.let { notice ->
            Spacer(Modifier.height(10.dp))
            LibraryNotice(notice, library.noticeIsProblem, state::clearLibraryNotice)
        }
        Spacer(Modifier.height(16.dp))
        when {
            library.openPlaylistLoading -> LoadingSection()
            library.openPlaylistError != null -> LibraryProblem(library.openPlaylistError!!, state)
            playlist.tracks.isEmpty() -> EmptyScreen(t("Nothing to play"), t("This playlist came back empty."))
            else -> LazyColumn(
                Modifier.classicScrollbar(songs),
                state = songs,
                verticalArrangement = Arrangement.spacedBy(7.dp),
                contentPadding = chromePadding(bottom = 28.dp),
            ) {
                // The account's own YouTube playlists can be put in order from here, as on YouTube Music.
                val reorderable = playlist.editableOnService() &&
                    (playlist.provider == ProviderType.YOUTUBE_MUSIC || playlist.provider == ProviderType.YOUTUBE_VIDEO)
                itemsIndexed(playlist.tracks, key = { _, track -> track.queueKey }) { index, track ->
                    // A moved track glides to its new place, so the order visibly changes rather than reshuffling.
                    Box(if (LocalMotion.current) Modifier.animateItem() else Modifier) {
                        if (!reorderable) {
                            TrackRow(track, playlist.tracks, state)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) { TrackRow(track, playlist.tracks, state) }
                                IconButton({ state.moveInYouTubePlaylist(index, index - 1) }, enabled = index > 0, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.KeyboardArrowUp, t("Move up"), Modifier.size(19.dp))
                                }
                                IconButton(
                                    { state.moveInYouTubePlaylist(index, index + 1) },
                                    enabled = index < playlist.tracks.lastIndex,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Default.KeyboardArrowDown, t("Move down"), Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rename, delete and privacy for a playlist that lives on a service account rather than only in Noctorium.
 *
 * Named service by service rather than SoundCloud-or-else-YouTube: a Bandcamp collection or a Spotify list
 * that ever got this far would otherwise have been renamed on YouTube. YouTube has a privacy SoundCloud does
 * not -- unlisted -- and a description to edit, so it has actions of its own; see [YouTubePlaylistActions].
 */
@Composable
private fun ServicePlaylistActions(playlist: Playlist, state: AppState) {
    when (playlist.provider) {
        ProviderType.SOUNDCLOUD -> SoundCloudPlaylistActions(playlist, state)
        ProviderType.YOUTUBE_MUSIC, ProviderType.YOUTUBE_VIDEO -> YouTubePlaylistActions(playlist, state)
        // Read-only here: nothing of theirs is renamed, deleted or made public from Noctorium.
        ProviderType.SPOTIFY, ProviderType.BANDCAMP, ProviderType.APPLE_MUSIC, ProviderType.DEEZER,
        ProviderType.TIDAL, ProviderType.LOCAL, ProviderType.RADIO -> Unit
    }
}

@Composable
private fun SoundCloudPlaylistActions(playlist: Playlist, state: AppState) {
    var renaming by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (renaming) {
        PlaylistNameDialog(t("Rename on {0}", playlist.provider.displayName), playlist.title, t("Rename")) { title ->
            renaming = false
            title?.let { state.renameSoundCloudPlaylist(playlist.id, it) }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(t("Delete \"{0}\" from {1}?", playlist.title, playlist.provider.displayName)) },
            text = {
                Text(
                    t("This removes the playlist from your {0} account, not just from Noctorium. The tracks themselves are untouched.", playlist.provider.displayName),
                )
            },
            confirmButton = {
                Button({
                    confirmDelete = false
                    state.deleteSoundCloudPlaylist(playlist.id)
                }) { Text(t("Delete")) }
            },
            dismissButton = { OutlinedButton({ confirmDelete = false }) { Text(t("Keep")) } },
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        VisibilityBadge(playlist.shownVisibility)
        // Only offered when SoundCloud has actually told us the current state, so the button cannot claim to
        // flip something whose value is unknown.
        playlist.isPublic?.let { isPublic ->
            OutlinedButton({ state.setSoundCloudPlaylistVisibility(playlist.id, !isPublic) }) {
                Icon(
                    if (isPublic) Icons.Default.Lock else Icons.Default.Public,
                    null,
                    Modifier.size(16.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(if (isPublic) t("Make private") else t("Make public"))
            }
        }
        OutlinedButton({ renaming = true }) {
            Icon(Icons.Default.Edit, null, Modifier.size(16.dp)); Spacer(Modifier.width(7.dp)); Text(t("Rename"))
        }
        OutlinedButton({ confirmDelete = true }) { Text(t("Delete")) }
    }
}

@Composable
private fun LibraryProblem(message: String, state: AppState) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 520.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.CloudOff, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.height(12.dp))
            Text(t("Playlists could not be loaded"), fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            SelectionContainer {
                Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Spacer(Modifier.height(15.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Button({ state.navigate(Destination.SETTINGS) }) {
                    Icon(Icons.Default.Settings, null); Spacer(Modifier.width(7.dp)); Text(t("Open settings"))
                }
                OutlinedButton({ state.refreshLibrary(force = true) }) { Text(t("Try again")) }
            }
        }
    }
}

@Composable
private fun LibraryProblemBanner(message: String) {
    if (skinned()) {
        InfoBar(Icons.Default.WarningAmber, message, MaterialTheme.colorScheme.error)
        return
    }
    Surface(color = MaterialTheme.colorScheme.errorContainer.copy(alpha = .35f), shape = RoundedCornerShape(11.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.WarningAmber, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(9.dp))
            Text(message, fontSize = 11.sp)
        }
    }
}

@Composable
internal fun SearchScreen(ui: AppUiState, state: AppState, focusRequest: Int = 0) {
    val box = remember { FocusRequester() }
    // Zero is the screen simply being opened, which should not steal the caret from somebody who came
    // here with the mouse. Every value after that is the shortcut asking for it.
    LaunchedEffect(focusRequest) { if (focusRequest > 0) runCatching { box.requestFocus() } }

    Column(Modifier.fillMaxSize().padding(32.dp)) {
        // Music or Radio sits beside the heading, above the box: it says what this page searches, and the box
        // itself stays nothing but a box to type in.
        Row(Modifier.fillMaxWidth().widthIn(max = 860.dp), verticalAlignment = Alignment.Bottom) {
            ScreenTitle(t("Search"), 32.sp)
            Spacer(Modifier.width(14.dp))
            SearchKindPicker(ui.searchKind, state::setSearchKind, Modifier.padding(bottom = 7.dp), kinds = state.searchKinds())
        }
        Spacer(Modifier.height(18.dp))
        val radio = ui.searchKind == SearchKind.RADIO
        OutlinedTextField(
            value = ui.searchQuery,
            onValueChange = state::search,
            leadingIcon = { Icon(Icons.Default.Search, null) },
            // A bang -- !sc, !ytm -- sends this one search to its service, and says so beside the words.
            prefix = ui.searchBang?.takeIf { !radio }?.let { bang -> { Row(verticalAlignment = Alignment.CenterVertically) { BangChipView(BangChip(bang.typed, serviceName(bang.mode), bang.mode), compact = true); Spacer(Modifier.width(8.dp)) } } },
            placeholder = {
                Text(
                    if (radio) t("A station, a city or a kind of music: “jazz”, “BBC”, “Tokyo”")
                    else if (ui.searchKind == SearchKind.ARTISTS) t("An artist's name, on every service or with !ytm, !sc, !sp, !bc, !am, !dz, !td for one")
                    else if (ui.searchKind == SearchKind.PLAYLISTS) t("A playlist's name or a mood: “lofi”, “gym”, “90s hits”, or !ytm, !sc for one service")
                    else if (ui.searchKind == SearchKind.LYRICS) t("A line of the song you remember: “waiting in a car, waiting for a ride in the dark”")
                    else if (ui.searchKind == SearchKind.USERS) t("A username or a name: see what they are listening to")
                    else t("Artists, songs, albums and playlists, or !ytm, !sc, !sp, !bc, !am, !dz, !td for one service"),
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp).focusRequester(box).tracksTyping()
                // Enter on a music link plays it, as the Link page would.
                .onPreviewKeyEvent { it.type == KeyEventType.KeyDown && (it.key == Key.Enter || it.key == Key.NumPadEnter) && state.openSearchLink(ui.searchQuery) },
        )
        Spacer(Modifier.height(12.dp))
        if (radio) RadioCountryPicker(ui, state::setRadioCountry) else if (ui.searchKind != SearchKind.LYRICS && ui.searchKind != SearchKind.USERS) SearchModePicker(ui.activeSearchMode, state::setSearchMode)
        Spacer(Modifier.height(18.dp))
        val settings by state.settings.collectAsState()
        // A TikTok link is not searched: its song is found and put in "From TikTok", said here as it goes.
        if (app.noctorium.social.TikTok.findLink(ui.searchQuery) != null) {
            TikTokCard(state, ui.searchQuery)
            return@Column
        }
        if (radio) {
            val playback by state.playback.collectAsState()
            RadioResults(ui, state, playback.track)
            return@Column
        }
        if (ui.searchKind == SearchKind.USERS) {
            UsersResults(state, Modifier.verticalScroll(rememberScrollState()).padding(bottom = chromeBottom()))
            return@Column
        }
        when {
            // Playlists arrive service by service: those already in are shown while the rest are still asked.
            ui.searchKind == SearchKind.PLAYLISTS && ui.searchQuery.isNotBlank() && ui.searchResults.playlists.isNotEmpty() -> Column {
                if (ui.searchLoading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 10.dp))
                PlaylistResultsGrid(ui.searchResults.playlists, state)
            }
            ui.searchLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            ui.searchQuery.isBlank() -> EmptyScreen(
                t("Search {0}", ui.searchMode.displayName),
                searchHint(ui.searchMode, settings.spotify, settings.preferences.hybridSearch, settings.tidal),
            )
            ui.errorMessage != null -> PlaybackError(ui.errorMessage.orEmpty())
            // Spotify answers a search with nothing at all when nobody is signed in, which would otherwise
            // read as Spotify having nothing by that name -- and Tidal the same while there is no way to read it.
            ui.searchMode == SearchMode.SPOTIFY && !settings.spotify.connected -> EmptyScreen(
                t("Spotify is not connected"),
                searchHint(ui.searchMode, settings.spotify, settings.preferences.hybridSearch, settings.tidal),
            )
            ui.searchMode == SearchMode.TIDAL && !settings.tidal.readsCatalogue -> EmptyScreen(
                t("Tidal is not connected"),
                searchHint(ui.searchMode, settings.spotify, settings.preferences.hybridSearch, settings.tidal),
            )
            ui.searchKind == SearchKind.PLAYLISTS -> PlaylistResultsGrid(ui.searchResults.playlists, state)
            else -> SearchResultsList(ui.searchResults, state)
        }
    }
}

/** "A", "A and B", "A, B and C": services named in a sentence. */
internal fun servicesLine(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names.single()
    else -> names.dropLast(1).joinToString() + t(" and ") + names.last()
}

/** A service as Hybrid search names it: YouTube's videos by what they are, to tell them from YouTube Music. */
internal fun hybridServiceName(provider: ProviderType): String =
    if (provider == ProviderType.YOUTUBE_VIDEO) t("YouTube videos") else provider.displayName

/**
 * What the search page says before anything is typed: which services a search asks, or what one of them
 * needs first.
 *
 * Mixed search asks the services chosen for it in Settings ([HYBRID_SEARCH_SERVICES] is the core's list of those
 * that can be), and of those, Spotify only when its songs play on Spotify -- matched, each would be a slower copy
 * of the YouTube Music result beside it. Those are the core's rules.
 * Tidal is asked whenever it is chosen, but has nothing to say until it can be read -- somebody signed in, or a
 * Tidal app's secret given -- so it is left out of the line until then. This says all that, so the line names
 * exactly the services that will answer.
 */
internal fun searchHint(
    mode: SearchMode,
    spotify: SpotifyConnectionState,
    hybrid: Set<ProviderType> = DEFAULT_HYBRID_SEARCH,
    tidal: TidalConnectionState = TidalConnectionState(),
): String = when {
    mode == SearchMode.HYBRID -> {
        val answering = HYBRID_SEARCH_SERVICES.filter { service ->
            service in hybrid &&
                (service != ProviderType.SPOTIFY || spotify.playsOnSpotify) &&

                (service != ProviderType.TIDAL || tidal.readsCatalogue)
        }
        if (answering.isEmpty()) {
            t("None of the services chosen for Hybrid search can answer yet. Choose them under Settings › Customization.")
        } else {
            servicesLine(answering.map(::hybridServiceName)) + t(" results appear together.")
        }
    }
    mode == SearchMode.SPOTIFY && !spotify.connected -> t("Connect Spotify under Settings › Spotify library to search it.")

    mode == SearchMode.TIDAL && !tidal.configured ->
        t("Tidal needs a free Tidal app of your own before it can be searched. Set one up under Settings › Tidal.")
    mode == SearchMode.TIDAL && !tidal.readsCatalogue ->
        t("Connect Tidal under Settings › Tidal to search it, or add your Tidal app's secret there.")
    else -> t("Only {0} results will appear.", mode.displayName)
}

/**
 * What a search found: albums and artists on a shelf of their own, then the songs.
 *
 * The shelf is Home's, cards and all, because these open rather than play, which is what a card on Home
 * already means; mixed in among the songs, one click would play and the next would go somewhere else. Only
 * Bandcamp and Spotify answer with albums and artists so far, so with nothing from either the page is the
 * list of songs it always was, without a heading over it. The line under the shelf names whichever of them
 * did answer.
 */
@Composable
private fun SearchResultsList(results: SearchResults, state: AppState) {
    // The cards are keyed, and a service that listed the same album twice would otherwise end the screen.
    val shelf = remember(results.playlists) { results.playlists.distinctBy { it.playlistKey } }
    val list = rememberLazyListState()
    LazyColumn(Modifier.classicScrollbar(list), state = list, verticalArrangement = Arrangement.spacedBy(7.dp), contentPadding = chromePadding()) {
        if (shelf.isNotEmpty()) {
            item(key = "search:shelf") {
                PlaylistRowSection(
                    when {
                        shelf.all { it.isArtistPage() } -> t("Artists")
                        results.tracks.isEmpty() && shelf.none { it.isArtistPage() || it.isAlbumPage() } -> t("Playlists")
                        else -> t("Albums and artists")
                    },
                    t("From {0}", servicesLine(shelf.map { it.provider.displayName }.distinct())),
                    shelf,
                    state,
                )
            }
            if (results.tracks.isNotEmpty()) {
                item(key = "search:songs") {
                    Text(t("Songs"), fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp, bottom = 7.dp))
                }
            }
        }
        items(results.tracks, key = { it.queueKey }) { track ->
            TrackRow(track, results.tracks, state, fromSearch = true)
        }
    }
}

/** A Playlists search's answer: every playlist found, as cards filling the page row after row. */
@Composable
private fun PlaylistResultsGrid(found: List<Playlist>, state: AppState) {
    val playlists = remember(found) { found.distinctBy { it.playlistKey } }
    if (playlists.isEmpty()) {
        Text(t("No playlists by that name."), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val cardWidth = state.settings.collectAsState().value.preferences.let { it.density.cover(it.cardSize.widthDp) }.dp
    val grid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(cardWidth + 16.dp),
        state = grid,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = chromePadding(bottom = 28.dp),
    ) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
            Text(
                t("Playlists from {0}", servicesLine(playlists.map { it.provider.displayName }.distinct())),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        items(playlists.size, key = { playlists[it].playlistKey }) { index -> PlaylistCard(playlists[index], cardWidth, state) }
    }
}

@Composable
private fun SearchModePicker(selected: SearchMode, select: (SearchMode) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SearchMode.entries, key = { it.name }) { mode ->
            FilterChip(
                selected = selected == mode,
                onClick = { select(mode) },
                label = { Text(mode.displayName) },
                leadingIcon = if (mode == SearchMode.HYBRID) {
                    { Icon(Icons.Default.Hub, null, Modifier.size(16.dp)) }
                } else null,
                shape = RoundedCornerShape(10.dp),
            )
        }
    }
}

/**
 * An artist's page: their picture -- or their covers, four of them, where the service shows none -- "Artist" and their
 * name, the service and how many songs and followers, what they say about themselves, Play, Shuffle and their page on
 * the service; then their songs, numbered, as a playlist's are listed. Back goes to wherever their name was pressed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistDetail(playlist: Playlist, artist: app.noctorium.core.ArtistDetails, library: LibraryState, state: AppState) {
    val songs = rememberLazyListState()
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp)) {
        Spacer(Modifier.height(18.dp))
        IconButton(state::closePlaylist) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Back")) }
        LazyColumn(
            Modifier.classicScrollbar(songs),
            state = songs,
            verticalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = chromePadding(bottom = 28.dp),
        ) {
            // A wide picture across the top, where the service has one (YouTube Music), fading into the page.
            // Always an item, even before there is a banner: one arriving later then grows at the top rather than
            // being put above where the list is held, out of sight.
            item(key = "artist:banner") {
                artist.banner?.let { banner ->
                    Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(22.dp))) {
                        RemoteArtwork(banner, artist.provider, Modifier.fillMaxSize())
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = .55f))),
                            ),
                        )
                    }
                }
            }
            item(key = "artist:head") {
                // Side by side where there is room; the picture above the words in a narrow window.
                BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 22.dp)) {
                val narrow = maxWidth < 620.dp
                val words: @Composable (Modifier) -> Unit = { wordsModifier -> Column(wordsModifier) {
                        Text(
                            t("ARTIST"),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        ScreenTitle(artist.name, if (narrow) 32.sp else 44.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = if (narrow) 38.sp else 52.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            listOfNotNull(
                                t("On {0}", artist.provider.displayName),
                                playlist.tracks.size.takeIf { it > 0 && !library.openPlaylistLoading }?.let { if (it == 1) t("1 song") else t("{0} songs", it) },
                                artist.followersLine,
                            ).joinToString("  ·  "),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                        artist.about?.let { about ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                about.replace(Regex("\\s+"), " "),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 18.sp,
                                modifier = Modifier.widthIn(max = 640.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        // What does not fit beside the others goes on the next line.
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Button({ state.playPlaylist(playlist) }, enabled = playlist.tracks.isNotEmpty()) {
                                Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(7.dp)); Text(whereItPlays(t("Play"), state))
                            }
                            FollowArtistButton(state)
                            FilledTonalButton({ state.shufflePlaylist(playlist) }, enabled = playlist.tracks.size > 1) {
                                Icon(Icons.Default.Shuffle, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text(t("Shuffle"))
                            }
                            FilledTonalButton({ state.startArtistRadio(playlist.title) }) {
                                Icon(Icons.Default.Radio, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text(t("Radio"))
                            }
                            artist.pageUrl?.let { page ->
                                OutlinedButton({ state.openExternalUrl(page) }) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(17.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text(servicePageLabel(artist.provider), maxLines = 1)
                                }
                            }
                        }
                        FollowArtistNote(state)
                } }
                if (narrow) {
                    Column {
                        ArtistPicture(artist.picture ?: artist.banner, playlist.tracks, artist.provider, Modifier.size(120.dp))
                        Spacer(Modifier.height(16.dp))
                        words(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtistPicture(artist.picture ?: artist.banner, playlist.tracks, artist.provider, Modifier.size(176.dp))
                        Spacer(Modifier.width(28.dp))
                        words(Modifier.weight(1f))
                    }
                }
                }
            }
            // Their most played first, then their albums and playlists row by row, then the rest of their songs.
            val popular = if (library.openPlaylistLoading) 0 else artist.popular.coerceAtMost(playlist.tracks.size)
            if (popular > 0) {
                item(key = "artist:popular") {
                    Text(t("Popular"), fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                }
                itemsIndexed(playlist.tracks.take(popular), key = { _, track -> "popular:" + track.queueKey }) { index, track ->
                    NumberedTrack(index, track, playlist.tracks, state)
                }
            }
            artist.sections.forEach { section ->
                item(key = "artist:section:" + section.id) {
                    PlaylistRowSection(section.title, null, section.playlists, state)
                }
            }
            val rest = playlist.tracks.drop(popular)
            if (popular == 0 || rest.isNotEmpty()) item(key = "artist:songs") {
                Text(if (popular > 0) t("More songs") else t("Songs"), fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = if (popular > 0) 10.dp else 0.dp, bottom = 4.dp))
            }
            when {
                library.openPlaylistLoading -> item(key = "artist:loading") { LoadingSection() }
                library.openPlaylistError != null -> item(key = "artist:problem") { LibraryProblem(library.openPlaylistError!!, state) }
                playlist.tracks.isEmpty() -> item(key = "artist:empty") {
                    Text(
                        t("{0} has no songs to play by {1}.", artist.provider.displayName, artist.name),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> itemsIndexed(rest, key = { _, track -> track.queueKey }) { index, track ->
                    NumberedTrack(index, track, playlist.tracks, state)
                }
            }
        }
    }
}

/** A song on an artist's page, with its place in the list before it. */
@Composable
private fun NumberedTrack(index: Int, track: Track, queue: List<Track>, state: AppState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "${index + 1}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.width(30.dp),
        )
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) { TrackRow(track, queue, state) }
    }
}

/** An artist's picture, round; or, where the service shows none, four of their covers in a circle. */
@Composable
private fun ArtistPicture(picture: String?, songs: List<Track>, provider: ProviderType, modifier: Modifier) {
    val circle = androidx.compose.foundation.shape.CircleShape
    Box(modifier.clip(circle).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        val covers = remember(songs) { songs.mapNotNull { it.artworkUrl }.distinct().take(4) }
        when {
            picture != null -> RemoteArtwork(picture, provider, Modifier.fillMaxSize())
            covers.size >= 4 -> Column(Modifier.fillMaxSize()) {
                covers.chunked(2).forEach { pair ->
                    Row(Modifier.weight(1f)) { pair.forEach { RemoteArtwork(it, provider, Modifier.weight(1f).fillMaxHeight()) } }
                }
            }
            covers.isNotEmpty() -> RemoteArtwork(covers.first(), provider, Modifier.fillMaxSize())
            else -> Icon(Icons.Default.Person, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 950, 12K, 1.2M: a number of followers as a page says it. */
internal fun followersLine(count: Long): String = when {
    count >= 1_000_000 -> String.format(java.util.Locale.ROOT, "%.1fM", count / 1_000_000.0).replace(".0M", "M")
    count >= 10_000 -> "${count / 1_000}K"
    count >= 1_000 -> String.format(java.util.Locale.ROOT, "%.1fK", count / 1_000.0).replace(".0K", "K")
    else -> count.toString()
}

@Composable
/** A song in a list. One picked from a search's results starts autoplay from it, as Playback and queue says. */
private fun TrackRow(track: Track, sourceQueue: List<Track>, state: AppState, fromSearch: Boolean = false, note: String? = null) {
    ListRow(
        onClick = { if (fromSearch) state.playFromSearch(track, sourceQueue) else state.play(track, PlaybackOrigin.SEARCH, sourceQueue) },
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .36f).solidOnGlow(),
        shape = RoundedCornerShape(12.dp),
    ) {
        val density = LocalDensityLook.current
        Row(Modifier.fillMaxWidth().padding(density.space(8).dp), verticalAlignment = Alignment.CenterVertically) {
            RemoteArtwork(track.artworkUrl, track.provider, Modifier.size(density.row(48).dp).clip(skinShape(RoundedCornerShape(9.dp))))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(track.artistLine, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.opensArtistOf(track, state))
                note?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .75f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            ProviderBadge(track.provider)
            DownloadButton(track, state, size = 34.dp)
            TrackMenu(track, state)
        }
    }
}

/**
 * What a heart does to a song, in the words of the service it goes to.
 *
 * A heart is a like on YouTube and SoundCloud, but on Spotify it saves
 * it to Liked Songs, and saying so is what tells somebody where to find it afterwards.
 */
internal fun likeLabel(provider: ProviderType, liked: Boolean, onService: Boolean = true): String = when {
    // Nothing to like it on, or nobody signed in there: the heart is Noctorium's own.
    !onService -> if (liked) t("Remove from Likes") else t("Add to Likes")
    provider == ProviderType.SPOTIFY -> if (liked) t("Remove from Liked Songs on Spotify") else t("Save to Liked Songs on Spotify")
    else -> if (liked) t("Remove from your {0} likes", provider.displayName) else t("Like on {0}", provider.displayName)
}

/** Why a heart cannot be pressed: every song has one, but not a file of this computer's or a radio station. */
internal fun likeUnavailable(provider: ProviderType): String =
    if (provider == ProviderType.LOCAL) t("Files on this computer cannot be liked") else t("Radio stations cannot be liked.")

/**
 * Writes the like to the provider account, not just to Noctorium, so the heart reflects what the service holds.
 *
 * Which songs have a heart is [LikeState.supports]'s decision, not this button's: naming SoundCloud
 * here is what left the heart permanently dead on YouTube Music long after YouTube liking worked.
 */
@Composable
internal fun LikeButton(track: Track, state: AppState, size: Dp = 36.dp) {
    val likes by state.likes.collectAsState()
    val liked = likes.isLiked(track)
    val busy = likes.isBusy(track)
    val supported = likes.supports(track)
    // The heart pops as it fills, so a like is seen to land and not only to change colour.
    IconButton({ state.toggleLike(track) }, Modifier.size(size).popOn(liked, pop = liked), enabled = supported && !busy) {
        when {
            busy -> CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            liked -> Icon(
                Icons.Default.Favorite,
                likeLabel(track.provider, liked = true, likes.onService(track)),
                tint = MaterialTheme.colorScheme.primary,
            )
            else -> Icon(
                Icons.Default.FavoriteBorder,
                if (supported) likeLabel(track.provider, liked = false, likes.onService(track)) else likeUnavailable(track.provider),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (supported) 1f else .4f),
            )
        }
    }
}

@Composable
private fun TrackMenu(track: Track, state: AppState) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton({ expanded = true }, Modifier.size(36.dp)) {
            Icon(Icons.Default.MoreVert, t("Track actions"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // The song's menu, the same one the player bar's song opens on a right click: see SongMenu.
        SongMenu(track, state, expanded) { expanded = false }
    }
}

/**
 * Where the listener corrects what a service calls a track.
 *
 * Uploader titles are the reason this exists: "Artist - Song (Official Video) [4K]" credited to a channel.
 * Both fields start as whatever is showing now; a field left blank keeps the service's own, and the
 * third button forgets the edit altogether. Nothing here is sent anywhere -- it is this device's opinion.
 */
@Composable
internal fun EditTrackDialog(track: Track, existing: TrackEdit?, state: AppState, dismiss: () -> Unit) {
    var title by remember { mutableStateOf(track.title) }
    var artist by remember { mutableStateOf(track.artistLine) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(t("Edit details")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    t("Changes what this track is called here, in the queue, in lyrics searches and in what is scrobbled. Only on this device; the service is not told."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                OutlinedTextField(title, { title = it }, label = { Text(t("Title")) }, singleLine = true, modifier = Modifier.fillMaxWidth().tracksTyping())
                OutlinedTextField(artist, { artist = it }, label = { Text(t("Artist")) }, singleLine = true, modifier = Modifier.fillMaxWidth().tracksTyping())
            }
        },
        confirmButton = {
            TextButton({
                // A field the listener left as it was is not an edit; only what they changed is kept.
                state.editTrack(
                    track,
                    title.takeIf { it.trim() != track.title.trim() || existing?.title != null },
                    artist.takeIf { it.trim() != track.artistLine.trim() || existing?.artist != null },
                )
                dismiss()
            }) { Text(t("Save")) }
        },
        dismissButton = {
            Row {
                if (existing != null) {
                    TextButton({ state.clearTrackEdit(track); dismiss() }) { Text(t("Use the service's")) }
                }
                TextButton(dismiss) { Text(t("Cancel")) }
            }
        },
    )
}

@Composable
internal fun AddToPlaylistDialog(
    track: Track,
    playlists: List<LocalPlaylist>,
    state: AppState,
    dismiss: () -> Unit,
) {
    val library by state.library.collectAsState()
    // Playlists on the account itself, which Noctorium can write to. The likes page is a listing, not a
    // playlist, so it is excluded by requiring a numeric id.
    val servicePlaylists = library.playlists.filter { it.editableOnService() && it.provider.acceptsTrack(track) }
    // Straight to making one only when there is genuinely nothing to add to. Counting the Noctorium
    // playlists alone was wrong, and wrong in a way that hid a whole feature: on a machine with none of
    // those -- an ordinary one -- every "Add to playlist" opened the create form, and the playlists on the
    // account, sitting right there in the library, could never be picked.
    val own = playlists.filter { it.smart == null && !it.isLikes }
    var creating by remember { mutableStateOf(own.isEmpty() && servicePlaylists.isEmpty()) }
    if (creating) {
        val likes by state.likes.collectAsState()
        val sync by state.playlistSyncState.collectAsState()
        NewPlaylistDialog(
            title = t("New playlist for {0}", track.title),
            noctoriumNote = noctoriumPlaylistNote(sync),
            confirmLabel = t("Create and add"),
            // A SoundCloud playlist can only hold SoundCloud tracks, so the option is offered only when the
            // track being added could actually go in one -- and the same for YouTube, which used to be offered
            // anything that was not SoundCloud's, a Bandcamp song included.
            soundCloudReady = likes.soundCloudReady && ProviderType.SOUNDCLOUD.acceptsTrack(track),
            youTubeReady = likes.youTubeReady && ProviderType.YOUTUBE_MUSIC.acceptsTrack(track),
            // Here the other service is greyed out because the track cannot go there, whatever the state
            // of that account, so the note says that rather than blaming the sign-in.
            unavailableNote = t("Not where a {0} track can go.", track.provider.displayName),
            togetherReady = state.account.collectAsState().value.user != null,
        ) { name, destination ->
            dismiss()
            if (name != null) {
                when (destination) {
                    PlaylistDestination.SOUNDCLOUD -> state.createSoundCloudPlaylist(name, listOf(track))
                    PlaylistDestination.YOUTUBE -> state.createYouTubePlaylist(name, listOf(track))
                    PlaylistDestination.NOCTORIUM -> state.createPlaylist(name, firstTrack = track, noctorium = true)
                    PlaylistDestination.TOGETHER -> state.createSharedPlaylist(name, listOf(track))
                    else -> state.createPlaylist(name, firstTrack = track)
                }
            }
        }
        return
    }

    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(t("Add to playlist")) },
        text = {
            LazyColumn(Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (servicePlaylists.isNotEmpty()) {
                    item {
                        Text(
                            t("ON {0}", track.provider.displayName.uppercase()),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    items(servicePlaylists, key = { "svc:${it.id}" }) { playlist ->
                        Surface(
                            onClick = {
                                dismiss()
                                // The core names each service, and turns down the ones that cannot be written to.
                                state.addTrackToPlaylist(playlist, track)
                            },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .4f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Cloud, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(playlist.title, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        playlist.trackCount?.let { t("{0} tracks • on your account", it) } ?: t("on your account"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            t("IN SPICE"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                // Not a smart one, whose songs are its rules' to choose, nor Likes, which is the heart's.
                items(own, key = { it.id }) { playlist ->
                    Surface(
                        onClick = { dismiss(); state.addTrackToPlaylist(playlist.id, track) },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .4f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(playlist.title, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    pluralTracks(playlist.trackCount ?: 0),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp,
                                )
                            }
                            if (playlist.tracks.any { it.queueKey == track.queueKey }) {
                                Icon(Icons.Default.Check, t("Already added"), Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button({ creating = true }) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text(t("New playlist")) } },
        dismissButton = { OutlinedButton(dismiss) { Text(t("Cancel")) } },
    )
}

/**
 * The playback speed, a button of its own on the bar rather than a part of the volume's popover: a dial at
 * normal speed, and the speed itself -- "1.25×", lit -- otherwise, so a song is never quietly playing fast.
 * Its popover has the slider, and a way back to normal.
 *
 * It rests while Spotify's own app plays the song, since Spotify plays at its own speed, and says so.
 */
@Composable
internal fun SpeedButton(
    playback: PlaybackState,
    state: AppState,
    size: Dp = 36.dp,
    /** Told when the popover opens and closes, as [VolumeControl] is, for a bar that must stay open while it is. */
    onOpenChange: (Boolean) -> Unit = {},
) {
    var open by remember { mutableStateOf(false) }
    val reportOpen by rememberUpdatedState(onOpenChange)
    LaunchedEffect(open) { reportOpen(open) }
    DisposableEffect(Unit) { onDispose { reportOpen(false) } }
    val settings by state.settings.collectAsState()
    val speed = settings.preferences.playbackSpeed
    val onSpotify = playsOnSpotify(playback.track, settings.spotify)
    Box {
        IconButton({ open = true }, Modifier.size(size)) {
            if (speed != 1f) {
                Text(speedLabel(speed), color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            } else {
                Icon(Icons.Default.Speed, t("Speed"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DropdownMenu(open, { open = false }) {
            Column(Modifier.width(248.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
                SpeedControl(speed, onSpotify, compact = true, set = state::setPlaybackSpeed)
                if (onSpotify) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        t("Spotify plays this song in its own app, at its own speed. This one waits for the next song played here."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

/**
 * One row, left to right: transport, the track, the seek bar, then the tools. Denser than the stacked layout
 * and it gives the rest of the window back about thirty pixels.
 */
@Composable
private fun InlinePlayerBar(queue: QueueState, playback: PlaybackState, state: AppState) {
    val preferences = state.settings.collectAsState().value.preferences
    val current = queue.current
    var addToPlaylist by remember { mutableStateOf(false) }
    val library by state.library.collectAsState()
    val inUse = playerButtonsInUse(state)

    if (addToPlaylist && current != null) {
        AddToPlaylistDialog(current, library.localPlaylists, state) { addToPlaylist = false }
    }

    // The rule separates the bar from what it sits against, so it belongs on whichever edge faces the
    // content: below the bar when the bar is at the top of the window, above it when it is at the foot.
    val atTop = preferences.playerBarPosition == PlayerBarPosition.TOP
    val rule = MaterialTheme.colorScheme.primary.copy(alpha = .22f)
    Surface(color = if (LocalInGlass.current) Color.Transparent else MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth().height(74.dp)) {
        Column {
            if (!atTop && !LocalInGlass.current) HorizontalDivider(color = rule)
            // A narrower window costs the bar its extras in turn, as the floating bar's does -- lyrics and the two track
            // tools, then shuffle, repeat and the sleep timer -- rather than squeezing the seek bar to nothing and pushing
            // the volume off the end.
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val narrow = maxWidth < 900.dp
                val tight = maxWidth < 680.dp
                val shown = playerBarButtons(PlayerBarStyle.INLINE, narrow, preferences.desktop, inUse, tight)
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (PlayerButton.SHUFFLE in shown) {
                        IconButton(state::toggleShuffle, Modifier.size(34.dp).litMark(queue.shuffleEnabled)) {
                            Icon(
                                Icons.Default.Shuffle,
                                t("Shuffle"),
                                Modifier.size(18.dp),
                                tint = if (queue.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(state::previous, Modifier.size(34.dp)) {
                        Icon(Icons.Default.SkipPrevious, t("Previous track"), Modifier.size(20.dp))
                    }
                    // The one filled control in the bar, so the eye lands on it first.
                    FilledIconButton(
                        state::togglePlayback,
                        Modifier.size(42.dp),
                        // Pressable while it spins: that press gives up on the track, which is the only way
                        // out of a resolve that is not going to finish.
                        enabled = current != null,
                    ) {
                        if (playback.status == PlaybackStatus.RESOLVING) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            PlayPauseIcon(playback.isPlaying, Modifier.size(24.dp))
                        }
                    }
                    // Stop, once asked for: back to the start of the song, paused. See AppState.stop.
                    if (PlayerButton.STOP in shown) {
                        IconButton(state::stop, Modifier.size(34.dp), enabled = current != null) { Icon(Icons.Default.Stop, t("Stop"), Modifier.size(19.dp)) }
                    }
                    // Lit while next leads somewhere, autoplay's lined-up songs included: see QueueState.hasNext.
                    IconButton(state::next, Modifier.size(34.dp), enabled = queue.hasNext) {
                        Icon(Icons.Default.SkipNext, t("Next track"), Modifier.size(20.dp))
                    }
                    if (PlayerButton.REPEAT in shown) {
                        IconButton(state::cycleRepeat, Modifier.size(34.dp).litMark(queue.repeatMode != RepeatMode.OFF)) {
                            Icon(
                                if (queue.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                t("Repeat"),
                                Modifier.size(18.dp),
                                tint = if (queue.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    current?.let { track ->
                        if (PlayerButton.LIKE in shown) LikeButton(track, state, size = 34.dp)
                        // The two that also live in the track's menu, given up first when the bar narrows.
                        if (!narrow) {
                            DownloadButton(track, state, size = 34.dp)
                            IconButton({ addToPlaylist = true }, Modifier.size(34.dp)) {
                                Icon(
                                    Icons.AutoMirrored.Filled.PlaylistAdd,
                                    t("Add to playlist"),
                                    Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(14.dp))
                    // The song's menu on a right click: see SongMenuArea.
                    SongMenuArea(current, state, Modifier.width(if (tight) 128.dp else if (narrow) 176.dp else 230.dp)) {
                        Row(
                            Modifier.clickable(enabled = current != null) { state.navigate(Destination.NOW_PLAYING) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (current != null) {
                                RemoteArtwork(current.artworkUrl, current.provider, Modifier.size(40.dp).clip(skinShape(RoundedCornerShape(7.dp))))
                            } else {
                                Box(
                                    Modifier.size(40.dp).clip(skinShape(RoundedCornerShape(7.dp))).background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Default.MusicNote, null, Modifier.size(18.dp)) }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    current?.title ?: t("Nothing playing"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                                BarArtistLine(current, playback, state, 11.sp)
                            }
                        }
                    }

                    Spacer(Modifier.width(16.dp))
                    PlaybackProgressBar(
                        playback = playback,
                        onSeek = state::seekTo,
                        modifier = Modifier.weight(1f),
                        style = preferences.progressBarStyle,
                        timeDisplay = preferences.timeDisplay,
                    )
                    Spacer(Modifier.width(12.dp))

                    // Outside the badge, not inside it. BadgedBox has one content slot: a second child in
                    // there is laid on top of the first, so this button was drawn over the queue button and
                    // every click on it went to the queue instead.
                    BarTools(queue, playback, state, shown)
                }
            }
            if (atTop && !LocalInGlass.current) HorizontalDivider(color = rule)
        }
    }
}

/**
 * The line under the song's title in the Inline and Stacked bars: its artist, or what went wrong, in red --
 * and the On Spotify tag after it when Spotify's own app is the one playing.
 */
@Composable
private fun BarArtistLine(current: Track?, playback: PlaybackState, state: AppState, fontSize: TextUnit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            playback.errorMessage ?: current?.artistLine ?: t("Choose a track to start"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (playback.errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = fontSize,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (playsOnSpotify(current, state.settings.collectAsState().value.spotify)) {
            Spacer(Modifier.width(6.dp))
            OnSpotifyMark()
        }
    }
}

/**
 * The player bar in the layout chosen, with Connect's strip along it while the music is on another device or another
 * device is driving this one: on the edge the bar sits on, under it at the foot of the window and over it at the top.
 * [queue] and [playback] are what the player shows -- the other device's, while this computer is its remote control.
 */
@Composable
internal fun PlayerBar(queue: QueueState, playback: PlaybackState, state: AppState) {
    val connect by state.connect.collectAsState()
    if (connectStripText(connect) == null) {
        PlayerBarLayout(queue, playback, state)
        return
    }
    val preferences = state.settings.collectAsState().value.preferences
    val atTop = preferences.playerBarPosition == PlayerBarPosition.TOP
    // A band across a bar that takes a strip of the window; a pill under one that floats, and inside a pane of glass.
    val pill = preferences.barFloats || (LocalInGlass.current && !skinned())
    Column(Modifier.fillMaxWidth()) {
        if (atTop) ConnectStrip(state, pill)
        PlayerBarLayout(queue, playback, state)
        if (!atTop) ConnectStrip(state, pill)
    }
}

@Composable
private fun PlayerBarLayout(queue: QueueState, playback: PlaybackState, state: AppState) {
    // The bar as its editor built it, in place of every style.
    state.settings.collectAsState().value.preferences.customPlayerBar.takeIf { it.on }?.let { return CustomPlayerBarView(it.normalised(), queue, playback, state) }
    when (state.settings.collectAsState().value.preferences.playerBarStyle) {
        PlayerBarStyle.INLINE -> return InlinePlayerBar(queue, playback, state)
        PlayerBarStyle.CENTERED -> return CenteredPlayerBar(queue, playback, state)
        PlayerBarStyle.SLIM -> return SlimPlayerBar(queue, playback, state)
        PlayerBarStyle.SLIM_LEFT -> return SlimPlayerBar(queue, playback, state, controlsFirst = true)
        PlayerBarStyle.SPOTLIGHT -> return SpotlightPlayerBar(queue, playback, state)
        PlayerBarStyle.FLOATING -> return FloatingPlayerBar(queue, playback, state)
        PlayerBarStyle.ISLAND -> return IslandPlayerBar(queue, playback, state)
        PlayerBarStyle.DISPLAY -> return DisplayPlayerBar(queue, playback, state)
        PlayerBarStyle.TASKBAR -> return TaskbarPlayerBar(queue, playback, state)
        PlayerBarStyle.TOOLBAR -> return ToolbarPlayerBar(queue, playback, state)
        PlayerBarStyle.TOOLBAR_2 -> return ToolbarPlayerBar(queue, playback, state, PlayerBarStyle.TOOLBAR_2)
        // Stacked is the one written out below, and was the only layout before there was a choice.
        PlayerBarStyle.STACKED -> Unit
    }
    val current = queue.current
    val playerPreferences = state.settings.collectAsState().value.preferences
    val progressStyle = playerPreferences.progressBarStyle
    val timeDisplay = playerPreferences.timeDisplay
    val stackedAtTop = playerPreferences.playerBarPosition == PlayerBarPosition.TOP
    val stackedRule = MaterialTheme.colorScheme.primary.copy(alpha = .35f)
    Surface(
        shadowElevation = 0.dp,
        color = if (LocalInGlass.current) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().height(100.dp).clickable(
            enabled = current != null,
            onClickLabel = t("Open now playing"),
            onClick = { state.navigate(Destination.NOW_PLAYING) },
        ),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxWidth < 760.dp
            val shown = playerBarButtons(PlayerBarStyle.STACKED, narrow = compact, playerPreferences.desktop, playerButtonsInUse(state))
            Column {
                // As above: the rule marks the edge the content is on.
                if (!stackedAtTop && !LocalInGlass.current) HorizontalDivider(color = stackedRule)
                PlaybackProgressBar(
                    playback = playback,
                    onSeek = state::seekTo,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = if (compact) 10.dp else 18.dp),
                    style = progressStyle,
                    timeDisplay = timeDisplay,
                )
                Row(
                    Modifier.fillMaxWidth().weight(1f).padding(horizontal = if (compact) 10.dp else 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // The song's menu on a right click: see SongMenuArea.
                    SongMenuArea(current, state, Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            if (!compact) {
                                if (current != null) {
                                    RemoteArtwork(current.artworkUrl, current.provider, Modifier.size(52.dp).clip(skinShape(RoundedCornerShape(11.dp))))
                                } else {
                                    Box(
                                        Modifier.size(52.dp).clip(skinShape(RoundedCornerShape(11.dp))).background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) { Icon(Icons.Default.MusicNote, null) }
                                }
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    current?.title ?: t("Nothing playing"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                BarArtistLine(current, playback, state, 12.sp)
                            }
                            if (PlayerButton.LIKE in shown) current?.let { LikeButton(it, state) }
                            current?.let { DownloadButton(it, state) }
                        }
                    }

                    Row(
                        Modifier.width(if (compact) 236.dp else 270.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (PlayerButton.SHUFFLE in shown) {
                            IconButton(state::toggleShuffle, Modifier.size(36.dp).litMark(queue.shuffleEnabled)) {
                                Icon(
                                    Icons.Default.Shuffle,
                                    t("Shuffle"),
                                    tint = if (queue.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        FilledTonalIconButton(state::previous, Modifier.size(40.dp)) {
                            Icon(Icons.Default.SkipPrevious, t("Previous track"))
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            state::togglePlayback,
                            Modifier.size(50.dp),
                            enabled = current != null,
                        ) {
                            if (playback.status == PlaybackStatus.RESOLVING) {
                                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else {
                                PlayPauseIcon(playback.isPlaying, Modifier.size(30.dp))
                            }
                        }
                        if (PlayerButton.STOP in shown) {
                            Spacer(Modifier.width(4.dp))
                            IconButton(state::stop, Modifier.size(36.dp), enabled = current != null) { Icon(Icons.Default.Stop, t("Stop")) }
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalIconButton(state::next, Modifier.size(40.dp), enabled = queue.hasNext) {
                            Icon(Icons.Default.SkipNext, t("Next track"))
                        }
                        if (PlayerButton.REPEAT in shown) {
                            IconButton(state::cycleRepeat, Modifier.size(36.dp).litMark(queue.repeatMode != RepeatMode.OFF)) {
                                Icon(
                                    if (queue.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                    when (queue.repeatMode) {
                                        RepeatMode.OFF -> t("Repeat off")
                                        RepeatMode.ALL -> t("Repeat all")
                                        RepeatMode.ONE -> t("Repeat one")
                                    },
                                    tint = if (queue.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Volume, its readout and the boost toggle used to sit permanently in the bar. They now
                        // live behind the speaker icon, which is the only one of the four you reach for often.
                        // A compact bar leaves it off; playerBarButtons says so along with the rest.
                        ToolsInOrder(listOf(PlayerButton.SPEED, PlayerButton.VOLUME, PlayerButton.DEVICES, PlayerButton.SLEEP_TIMER, PlayerButton.QUEUE).filter { it in shown }) { button ->
                            when (button) {
                                PlayerButton.SPEED -> SpeedButton(playback, state)
                                PlayerButton.VOLUME -> {
                                    VolumeControl(playback, state)
                                    Spacer(Modifier.width(4.dp))
                                }
                                PlayerButton.DEVICES -> DevicesButton(state)
                                PlayerButton.SLEEP_TIMER -> SleepTimerButton(state)
                                else -> BadgedBox(
                                    badge = {
                                        if (queue.tracks.isNotEmpty()) Badge { Text(queue.tracks.size.toString()) }
                                    },
                                ) {
                                    IconButton({ SidePanelState.toggle(SidePanel.QUEUE) }) {
                                        Icon(Icons.AutoMirrored.Filled.QueueMusic, t("Open queue"), tint = sidePanelButtonTint(SidePanel.QUEUE, androidx.compose.material3.LocalContentColor.current))
                                    }
                                }
                            }
                        }
                    }
                }
                if (stackedAtTop && !LocalInGlass.current) HorizontalDivider(color = stackedRule)
            }
        }
    }
}

/** What is on screen: the layout, whether its panel is out, and whether the window is wide enough for both. */
private data class NowPlayingArrangement(val layout: NowPlayingLayout, val panel: Boolean, val wide: Boolean)

/** How the track, its controls and its cover are set out, within whatever room the layout gives them. */
internal enum class HeroArrangement {
    /** Title and controls above the cover, the way the screen always was. */
    STANDARD,

    /** The cover first, everything else centred beneath it. */
    CENTRED,

    /** The cover large, with the track and the controls in a column beside it. */
    BESIDE,

    /** One band: a small cover and everything else in a row after it. */
    BANNER,

    /** The listener's own, from Now playing's editor: its blocks top to bottom. */
    CUSTOM,
}

/** The column beside the lyrics in the sing-along layout. */
private val SING_ALONG_COLUMN = 380.dp

@Composable
internal fun NowPlayingScreen(queue: QueueState, playback: PlaybackState, state: AppState) {
    val current = queue.current
    val preferences = state.settings.collectAsState().value.preferences
    val look = preferences.desktop.nowPlaying
    var selectedTab by remember {
        mutableStateOf(if (look.layout == NowPlayingLayout.SING_ALONG) NowPlayingTab.LYRICS else look.openOn)
    }
    var arranging by remember { mutableStateOf(false) }
    // The visualiser button's view closes with this screen, and stops the measuring it asked for.
    DisposableEffect(Unit) { onDispose { state.setVisualiserOpen(false) } }
    // Choosing the sing-along layout brings the lyrics forward, which is what it is for.
    LaunchedEffect(look.layout) {
        if (look.layout == NowPlayingLayout.SING_ALONG) selectedTab = NowPlayingTab.LYRICS
    }

    if (current == null) {
        EmptyScreen(t("Nothing playing"), t("Choose a track, then click the player to open this view."))
        return
    }

    Box(Modifier.fillMaxSize()) {
        // The backdrop takes its colour from the cover, so the room changes with the record -- or, for a Now playing of
        // one's own with a background of its own, is that.
        val ownBackground = preferences.customNowPlaying.on && CustomNowPlayingBackground(preferences.customNowPlaying, current)
        if (!ownBackground) NowPlayingBackground(current, preferences.nowPlayingBackdrop, state, preferences.visualiser)
        // Behind everything: the sound large and soft across the foot of the screen, under the cover and controls.
        if (preferences.visualiserPlace == app.noctorium.settings.VisualiserPlace.BEHIND) {
            AudioVisualiser(
                visualiserShown(preferences.visualiser, state.audioAnalysisKind),
                state,
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.6f).graphicsLayer { alpha = .3f },
            )
        }
        // The backdrop runs on under a bar that floats; what is on it stops short, or the controls at its foot
        // would be under the bar with no way to reach them, since this screen does not scroll. A cover that runs to
        // the screen's edges runs on under it too, and its layout keeps its own controls clear.
        BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = if (look.layout.bleeds) 0.dp else chromeBottom())) {
            val arrangement = NowPlayingArrangement(
                layout = look.layout,
                panel = look.layout.hasPanel && !look.panelHidden,
                wide = maxWidth >= 840.dp,
            )
            val panel: @Composable (Modifier, Boolean) -> Unit = { modifier, largeLyrics ->
                GlassPanel(modifier, selectedTab.displayName) {
                    NowPlayingPanel(
                        queue = queue,
                        selectedTab = selectedTab,
                        selectTab = { selectedTab = it },
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                        largeLyrics = largeLyrics,
                    )
                }
            }
            // Now playing as its editor built it, in place of every layout.
            if (preferences.customNowPlaying.on) {
                HeroWindow(Modifier.fillMaxSize(), current) { inner -> NowPlayingHero(current, playback, state, HeroArrangement.CUSTOM, { arranging = true }, inner, queue.hasNext) }
            } else {
                // One arrangement easing into the next, so a change made from the menu is seen happening.
                MotionContent(arrangement, Modifier.fillMaxSize()) { shown ->
                    NowPlayingArranged(shown, queue, current, playback, state, look.panelWidth.widthDp.dp, { arranging = true }, panel, queue.hasNext)
                }
            }
        }
        // Anchored to the top right whatever the layout, so the menu stays put while the screen rearranges
        // behind it, and each choice can be seen before the next is made.
        Box(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 20.dp)) {
            DropdownMenu(arranging, { arranging = false }, Modifier.width(384.dp)) {
                NowPlayingArranger(look, preferences.nowPlayingBackdrop, state) { arranging = false }
            }
        }
    }
}

@Composable
private fun NowPlayingArranged(
    shown: NowPlayingArrangement,
    queue: QueueState,
    track: Track,
    playback: PlaybackState,
    state: AppState,
    panelWidth: Dp,
    arrange: () -> Unit,
    panel: @Composable (Modifier, Boolean) -> Unit,
    hasNext: Boolean,
) {
    val layout = shown.layout
    val look = state.settings.collectAsState().value.preferences.desktop.nowPlaying
    val hero: @Composable (HeroArrangement, Modifier) -> Unit = { heroArrangement, modifier ->
        // In a window of its own on the desktop, under a Windows skin.
        HeroWindow(modifier, track) { inner -> NowPlayingHero(track, playback, state, heroArrangement, arrange, inner, hasNext) }
    }
    when {
        layout == NowPlayingLayout.IMMERSIVE -> ImmersiveNowPlaying(track, playback, state, look, arrange, hasNext)
        layout == NowPlayingLayout.SPLIT ->
            SplitNowPlaying(track, playback, state, look, shown.panel, shown.wide, panelWidth, panel, arrange, hasNext)
        layout == NowPlayingLayout.COVER_FLOW -> CoverFlowNowPlaying(queue, track, playback, state, look, arrange, hasNext)
        layout == NowPlayingLayout.TURNTABLE ->
            TurntableNowPlaying(track, playback, state, look, shown.panel, shown.wide, panelWidth, panel, arrange, hasNext)
        layout == NowPlayingLayout.POSTER -> PosterNowPlaying(track, playback, state, look, arrange, hasNext)
        layout == NowPlayingLayout.PLAYLIST -> PlaylistNowPlaying(queue, track, playback, state, arrange)
        layout == NowPlayingLayout.BANNER -> Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (!shown.panel) Spacer(Modifier.weight(1f))
            hero(HeroArrangement.BANNER, Modifier.fillMaxWidth())
            if (shown.panel) panel(Modifier.fillMaxWidth().weight(1f), false) else Spacer(Modifier.weight(1f))
        }
        layout == NowPlayingLayout.STAGE && shown.wide -> hero(HeroArrangement.BESIDE, Modifier.fillMaxSize())
        layout == NowPlayingLayout.STAGE || layout == NowPlayingLayout.FOCUS ->
            hero(HeroArrangement.CENTRED, Modifier.fillMaxSize())
        // The panel tucked away: the record takes the middle, rather than a seek bar the width of the window.
        !shown.panel -> hero(HeroArrangement.CENTRED, Modifier.fillMaxSize())
        !shown.wide -> Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            hero(HeroArrangement.STANDARD, Modifier.fillMaxWidth().height(360.dp))
            panel(Modifier.fillMaxWidth().weight(1f), false)
        }
        else -> Row(Modifier.fillMaxSize().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            when (layout) {
                NowPlayingLayout.PANEL_LEFT -> {
                    panel(Modifier.width(panelWidth).fillMaxHeight(), false)
                    hero(HeroArrangement.STANDARD, Modifier.weight(1f).fillMaxHeight())
                }
                NowPlayingLayout.SING_ALONG -> {
                    hero(HeroArrangement.CENTRED, Modifier.width(SING_ALONG_COLUMN).fillMaxHeight())
                    panel(Modifier.weight(1f).fillMaxHeight(), true)
                }
                else -> {
                    hero(HeroArrangement.STANDARD, Modifier.weight(1f).fillMaxHeight())
                    panel(Modifier.width(panelWidth).fillMaxHeight(), false)
                }
            }
        }
    }
}

/**
 * Translucent rounded container that lets the ambient backdrop show through; under a Windows skin a window on
 * the desktop, titled [title].
 *
 * On a Glow theme the light is the backdrop, and the lyrics are set straight on it, as the look the themes came
 * from has them: no veil of grey over the light, only the panel's edge.
 */
@Composable
private fun GlassPanel(modifier: Modifier = Modifier, title: String = "Noctorium", content: @Composable BoxScope.() -> Unit) {
    if (skinned()) {
        PanelWindow(modifier, title, content)
        return
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = if (LocalPageGlow.current != null) Color.Transparent else ink(.055f),
        border = BorderStroke(1.dp, ink(.08f)),
        content = { Box(Modifier.fillMaxSize(), content = content) },
    )
}

@Composable
internal fun NowPlayingHero(
    track: Track,
    playback: PlaybackState,
    state: AppState,
    arrangement: HeroArrangement,
    arrange: () -> Unit,
    modifier: Modifier = Modifier,
    hasNext: Boolean,
) {
    val preferences = state.settings.collectAsState().value.preferences
    val look = preferences.desktop.nowPlaying
    val scale = look.coverSize.scale
    val seekBar: @Composable (Modifier) -> Unit = {
        PlaybackProgressBar(playback, state::seekTo, it, preferences.progressBarStyle, preferences.timeDisplay)
    }
    val soundOpen by state.visualiserShown.collectAsState()
    // The visualiser button puts the sound where the cover was, in the style chosen in Settings or Bars where that is off.
    val cover: @Composable (Dp) -> Unit = { size ->
        when {
            soundOpen -> AudioVisualiser(preferences.visualiser.orBars(), state, Modifier.size(size))
            // Under the cover: the cover a little smaller and a band of the sound below it, in the same room.
            preferences.visualiserPlace == app.noctorium.settings.VisualiserPlace.UNDER_COVER && preferences.visualiser != VisualiserStyle.OFF -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NowPlayingCover(track, playback.isPlaying, look.cover, size * .84f)
                Spacer(Modifier.height(size * .03f))
                AudioVisualiser(visualiserShown(preferences.visualiser, state.audioAnalysisKind), state, Modifier.width(size * .84f).height(size * .13f))
            }
            else -> NowPlayingCover(track, playback.isPlaying, look.cover, size)
        }
    }
    val follow: @Composable (Modifier) -> Unit = { if (look.followButton) FollowArtistChip(track, state, it) }
    val footer: @Composable () -> Unit = { HeroFooter(track, playback, state, look, arrange) }

    when (arrangement) {
        HeroArrangement.CUSTOM -> {
            val layout = preferences.customNowPlaying.normalised()
            // Drawn in the custom background's own writing colour where it has one, so light colours stay readable.
            val writing = if (layout.background == app.noctorium.settings.NowPlayingBackground.CUSTOM) inkOn(Color(layout.backgroundArgb)) else androidx.compose.material3.LocalContentColor.current
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides writing) {
                Column(
                    modifier.padding(horizontal = (layout.padding ?: 28).dp, vertical = 18.dp).widthIn(max = layout.maxWidth.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { CustomNowPlayingBlocks(layout, track, playback, state, hasNext, scale, cover, seekBar, footer) }
            }
        }

        HeroArrangement.STANDARD -> Column(modifier.padding(horizontal = 28.dp, vertical = 18.dp)) {
            // Title and artist lead, above the cover, the way a record sleeve is captioned.
            Text(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 31.sp)
            Spacer(Modifier.height(3.dp))
            Text(track.artistLine, maxLines = 1, overflow = TextOverflow.Ellipsis, color = ink(.62f), fontSize = 14.sp, modifier = Modifier.opensArtistOf(track, state))
            follow(Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TransportControls(playback, state, hasNext)
                Spacer(Modifier.width(20.dp))
                seekBar(Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            // Whatever room is left, so a larger cover grows into the space rather than over the footer.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                cover(minOf(430.dp * scale, maxWidth * .82f, maxHeight))
            }
            Spacer(Modifier.height(14.dp))
            footer()
        }

        HeroArrangement.CENTRED -> Column(
            modifier.padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                cover(minOf(460.dp * scale, maxWidth * .9f, maxHeight))
            }
            Spacer(Modifier.height(22.dp))
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    track.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 29.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(3.dp))
                Text(track.artistLine, maxLines = 1, overflow = TextOverflow.Ellipsis, color = ink(.62f), fontSize = 14.sp, modifier = Modifier.opensArtistOf(track, state))
                follow(Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(14.dp))
                seekBar(Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                TransportControls(playback, state, hasNext)
                Spacer(Modifier.height(8.dp))
                footer()
            }
        }

        HeroArrangement.BESIDE -> BoxWithConstraints(modifier.padding(28.dp)) {
            val gap = 48.dp
            val column = minOf(440.dp, maxWidth * .42f)
            val side = minOf(560.dp * scale, maxHeight, maxWidth - gap - column).coerceAtLeast(160.dp)
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            ) {
                cover(side)
                Column(Modifier.width(column)) {
                    track.album?.title?.takeIf { it.isNotBlank() && it != track.title }?.let { album ->
                        Text(
                            album.uppercase(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = ink(.45f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(track.title, maxLines = 3, overflow = TextOverflow.Ellipsis, fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 38.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(track.artistLine, maxLines = 1, overflow = TextOverflow.Ellipsis, color = ink(.62f), fontSize = 16.sp, modifier = Modifier.opensArtistOf(track, state))
                    follow(Modifier.padding(top = 10.dp))
                    Spacer(Modifier.height(28.dp))
                    seekBar(Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    TransportControls(playback, state, hasNext)
                    Spacer(Modifier.height(16.dp))
                    footer()
                }
            }
        }

        HeroArrangement.BANNER -> Row(modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            cover(176.dp * scale)
            Spacer(Modifier.width(26.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        track.artistLine,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = ink(.62f),
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f, fill = false).opensArtistOf(track, state),
                    )
                    follow(Modifier.padding(start = 12.dp))
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TransportControls(playback, state, hasNext)
                    Spacer(Modifier.width(20.dp))
                    seekBar(Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                footer()
            }
        }
    }
}

/**
 * Large borderless transport, weighted so play is unmistakably the primary action. Next is lit while it
 * leads somewhere -- autoplay's lined-up songs count -- as on the bars; see QueueState.hasNext.
 */
@Composable
internal fun TransportControls(playback: PlaybackState, state: AppState, hasNext: Boolean) {
    // A media player's raised buttons under a Windows skin, as 98's CD Player had them.
    if (skinned()) {
        MediaButtons(
            resolving = playback.status == PlaybackStatus.RESOLVING,
            hasNext = hasNext,
            previous = state::previous,
            toggle = state::togglePlayback,
            next = state::next,
            playIcon = { PlayPauseIcon(playback.isPlaying, it) },
            previousIcon = Icons.Default.SkipPrevious,
            nextIcon = Icons.Default.SkipNext,
        )
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(state::previous, Modifier.size(44.dp)) {
            Icon(Icons.Default.SkipPrevious, t("Previous track"), Modifier.size(28.dp), tint = ink(.82f))
        }
        IconButton(
            state::togglePlayback,
            Modifier.size(56.dp),
        ) {
            if (playback.status == PlaybackStatus.RESOLVING) {
                CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSurface)
            } else {
                PlayPauseIcon(playback.isPlaying, Modifier.size(42.dp), tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        IconButton(state::next, Modifier.size(44.dp), enabled = hasNext) {
            Icon(Icons.Default.SkipNext, t("Next track"), Modifier.size(28.dp), tint = ink(if (hasNext) .82f else .3f))
        }
    }
}

/**
 * The line being sung right now, flanked by the actions that belong to this track, and the two that belong
 * to the screen: the panel tucked away or brought back, and the menu that rearranges it.
 */
@Composable
internal fun HeroFooter(track: Track, playback: PlaybackState, state: AppState, look: NowPlayingPreferences, arrange: () -> Unit) {
    val lyrics by state.lyrics.collectAsState()
    // Not where the lyrics are already the size of the screen beside it: the same line twice is one too many.
    val singingBeside = look.layout == NowPlayingLayout.SING_ALONG && !look.panelHidden
    val activeLine = if (!look.lyricLine || singingBeside) null else lyrics.outcomes
        .firstOrNull { it.provider == lyrics.selectedProvider }
        ?.result
        ?.takeIf { it.synced }
        ?.lines
        ?.lastOrNull { line -> (line.startTimeMs ?: Long.MAX_VALUE) <= playback.positionMs }
        ?.text
        ?.takeIf { it.isNotBlank() }
    // Where the song is playing, while it is not here: said where the album would be, in the accent, unless a line
    // is being sung.
    val elsewhere = state.connect.collectAsState().value.target?.let { t("Playing on {0}", it.name) }?.takeIf { activeLine == null }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LikeButton(track, state, size = 34.dp)
        DownloadButton(track, state, size = 34.dp)
        IconButton({ state.copyTrackLink(track) }, Modifier.size(34.dp)) {
            Icon(Icons.Default.Link, t("Copy link"), Modifier.size(17.dp), tint = ink(.6f))
        }
        val soundOpen by state.visualiserShown.collectAsState()
        // The button only where the visualiser lives on it; elsewhere it is always there.
        if (state.settings.collectAsState().value.preferences.visualiserPlace == app.noctorium.settings.VisualiserPlace.BUTTON) {
            IconButton({ state.setVisualiserOpen(!soundOpen) }, Modifier.size(34.dp)) {
                Icon(Icons.Default.GraphicEq, t("Visualiser"), Modifier.size(18.dp), tint = if (soundOpen) MaterialTheme.colorScheme.primary else ink(.6f))
            }
        }
        Box(Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                elsewhere ?: activeLine ?: track.album?.title ?: "",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (elsewhere != null) MaterialTheme.colorScheme.primary else ink(if (activeLine != null) .92f else .45f),
                fontSize = 14.sp,
                fontWeight = if (activeLine != null || elsewhere != null) FontWeight.Medium else FontWeight.Normal,
                modifier = if (elsewhere != null) Modifier.clickable { state.navigate(Destination.CONNECT) } else Modifier,
            )
        }
        // Beside the badge, which says Spotify either way: this says it is Spotify's own app making the sound.
        if (playsOnSpotify(track, state.settings.collectAsState().value.spotify)) {
            OnSpotifyMark()
            Spacer(Modifier.width(6.dp))
        }
        ProviderBadge(track.provider, compact = true)
        // The Connect page, from the screen that is most about the song: lit while it plays on another device.
        DevicesButton(state, Modifier.size(34.dp), iconSize = 18.dp, quiet = ink(.6f))
        if (look.layout.hasPanel) {
            IconButton({ state.updateNowPlaying { copy(panelHidden = !panelHidden) } }, Modifier.size(34.dp)) {
                Icon(
                    Icons.Default.ViewSidebar,
                    if (look.panelHidden) t("Show the panel") else t("Hide the panel"),
                    Modifier.size(18.dp),
                    tint = if (look.panelHidden) ink(.45f) else ink(.82f),
                )
            }
        }
        IconButton(arrange, Modifier.size(34.dp)) {
            Icon(Icons.Default.Tune, t("Arrange this screen"), Modifier.size(18.dp), tint = ink(.6f))
        }
    }
}

/**
 * The now playing screen's own menu: the layouts as pictures, and the cover, its size, the backdrop and the
 * panel. Everything here is also in Settings; this is so it can be chosen while looking at the result.
 */
@Composable
internal fun NowPlayingArranger(look: NowPlayingPreferences, backdrop: NowPlayingBackdrop, state: AppState, close: () -> Unit) {
    Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
        Text(t("Arrange now playing"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(12.dp))
        NowPlayingLayoutPicker(look.layout, compact = true) { layout -> state.updateNowPlaying { copy(layout = layout) } }
        Spacer(Modifier.height(16.dp))
        ChoiceRow(t("Cover"), CoverStyle.entries, look.cover, { it.displayName }) { cover -> state.updateNowPlaying { copy(cover = cover) } }
        Spacer(Modifier.height(14.dp))
        ChoiceRow(t("Cover size"), CoverSize.entries, look.coverSize, { it.displayName }) { size -> state.updateNowPlaying { copy(coverSize = size) } }
        Spacer(Modifier.height(14.dp))
        ChoiceRow(t("Backdrop"), NowPlayingBackdrop.entries, backdrop, { it.displayName }, state::setNowPlayingBackdrop)
        if (look.layout in PANEL_BESIDE) {
            Spacer(Modifier.height(14.dp))
            ChoiceRow(t("Panel width"), NowPlayingPanelWidth.entries, look.panelWidth, { it.displayName }) { width ->
                state.updateNowPlaying { copy(panelWidth = width) }
            }
        }
        Spacer(Modifier.height(10.dp))
        TextButton({
            close()
            openSettingsPage(state, SettingsPage.NOW_PLAYING)
        }) {
            Text(t("More in Settings"), fontSize = 12.sp)
        }
    }
}

/**
 * The layouts whose panel width means something: the two side by side, the turntable with its panel beside it,
 * and Split, whose half is never narrower than it.
 */
private val PANEL_BESIDE = setOf(
    NowPlayingLayout.SIDE_BY_SIDE,
    NowPlayingLayout.PANEL_LEFT,
    NowPlayingLayout.TURNTABLE,
    NowPlayingLayout.SPLIT,
)

/** The layouts, each as a picture of itself with its name under it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NowPlayingLayoutPicker(selected: NowPlayingLayout, compact: Boolean = false, choose: (NowPlayingLayout) -> Unit) {
    val pictureWidth = if (compact) 90.dp else 132.dp
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NowPlayingLayout.entries.forEach { layout ->
            val active = layout == selected
            // A button with the picture on it, pressed in while chosen, under a Windows skin.
            if (skinned()) {
                PictureChoice(active, { choose(layout) }, layout.displayName) {
                    NowPlayingLayoutPicture(layout, active, Modifier.size(pictureWidth, pictureWidth * .62f))
                }
                return@forEach
            }
            val border by animateColorAsState(
                if (active) MaterialTheme.colorScheme.primary else ink(.1f),
                motionSpec(MotionTiming.QUICK),
                label = "layout-border",
            )
            Surface(
                onClick = { choose(layout) },
                shape = RoundedCornerShape(12.dp),
                color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .55f) else ink(.04f),
                border = BorderStroke(if (active) 2.dp else 1.dp, border),
            ) {
                Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    NowPlayingLayoutPicture(layout, active, Modifier.size(pictureWidth, pictureWidth * .62f))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        layout.displayName,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingPanel(
    queue: QueueState,
    selectedTab: NowPlayingTab,
    selectTab: (NowPlayingTab) -> Unit,
    state: AppState,
    modifier: Modifier = Modifier,
    largeLyrics: Boolean = false,
) {
    // A property sheet's tabs over their page, under a Windows skin.
    if (skinned()) {
        PanelTabs(NowPlayingTab.entries, selectedTab, { it.displayName }, selectTab, modifier) {
            when (selectedTab) {
                NowPlayingTab.UP_NEXT -> UpNextPanel(queue, state)
                NowPlayingTab.LYRICS -> queue.current?.let { LyricsPanel(it, state, large = largeLyrics) }
                NowPlayingTab.RELATED -> PanelPlaceholder(
                    icon = Icons.Default.AutoAwesome,
                    title = t("Related music"),
                    message = t("More music based on the current track will appear here."),
                )
            }
        }
        return
    }
    // Transparent so the ambient backdrop reads through the glass panel behind this.
    Surface(modifier, color = Color.Transparent) {
        Column(Modifier.fillMaxSize().padding(top = 14.dp)) {
            // Rounded chips rather than a segmented bar, matching the pill language of the rest of the panel.
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                NowPlayingTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Surface(
                        onClick = { selectTab(tab) },
                        color = if (selected) ink(.16f) else Color.Transparent,
                        border = BorderStroke(1.dp, ink(if (selected) .18f else .09f)),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Text(
                            tab.displayName,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else ink(.6f),
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            when (selectedTab) {
                NowPlayingTab.UP_NEXT -> UpNextPanel(queue, state)
                NowPlayingTab.LYRICS -> queue.current?.let { LyricsPanel(it, state, large = largeLyrics) }
                NowPlayingTab.RELATED -> PanelPlaceholder(
                    icon = Icons.Default.AutoAwesome,
                    title = t("Related music"),
                    message = t("More music based on the current track will appear here."),
                )
            }
        }
    }
}

@Composable
internal fun LyricsPanel(track: Track, state: AppState, large: Boolean = false) {
    val lyrics by state.lyrics.collectAsState()
    // The place in the song the player shows, so the lines keep time with a song playing on another device too.
    val playback by state.shownPlayback.collectAsState()
    val selectedOutcome = lyrics.outcomes.firstOrNull { it.provider == lyrics.selectedProvider }
    val selectedResult = selectedOutcome?.result
    val sourceListState = rememberLazyListState()
    val sourceScrollScope = rememberCoroutineScope()

    LaunchedEffect(track.queueKey, track.title, track.artistLine, track.durationMs) {
        state.loadLyrics(track)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t("Sources"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            IconButton({ state.loadLyrics(track, forceRefresh = true) }, Modifier.size(34.dp)) {
                Icon(Icons.Default.Refresh, t("Refresh lyrics"), Modifier.size(18.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    sourceScrollScope.launch {
                        sourceListState.animateScrollToItem((sourceListState.firstVisibleItemIndex - 1).coerceAtLeast(0))
                    }
                },
                enabled = sourceListState.canScrollBackward,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(Icons.Default.ChevronLeft, t("Previous lyric sources"), Modifier.size(18.dp))
            }
            Box(Modifier.weight(1f).height(53.dp)) {
                LazyRow(
                    state = sourceListState,
                    modifier = Modifier.fillMaxSize().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp),
                ) {
                    items(lyrics.outcomes, key = { it.provider.name }) { outcome ->
                        FilterChip(
                            selected = lyrics.selectedProvider == outcome.provider,
                            onClick = { state.selectLyricsProvider(outcome.provider) },
                            label = { Text(outcome.provider.displayName, fontSize = 10.sp) },
                            leadingIcon = { LyricsProviderStatusIcon(outcome) },
                            shape = RoundedCornerShape(9.dp),
                        )
                    }
                }
                HorizontalScrollbar(
                    adapter = rememberScrollbarAdapter(sourceListState),
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(5.dp),
                )
            }
            IconButton(
                onClick = {
                    sourceScrollScope.launch {
                        val lastVisible = sourceListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        sourceListState.animateScrollToItem((lastVisible + 1).coerceAtMost(lyrics.outcomes.lastIndex.coerceAtLeast(0)))
                    }
                },
                enabled = sourceListState.canScrollForward,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(Icons.Default.ChevronRight, t("More lyric sources"), Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .18f))
        CloseMatchNote(selectedResult, track.queueKey, state)

        // Read into a local before the branch below tests it. A public property from another module is
        // never smart-cast — nothing there stops it becoming a computed one that answers differently on
        // each read — so testing the property and then using it would leave it nullable.
        val providerPage = selectedResult?.sourceUrl
        val pageHere by state.lyricsPageHere.collectAsState()
        val opensHere = providerPage != null && isLyricsPage(providerPage)

        when {
            // Kept through the search for the next song's lyrics, so the browser is not started again for each.
            pageHere && (opensHere || lyrics.loading) -> LyricsPageHere(providerPage.takeIf { opensHere && selectedResult?.pageSought == true }, LyricsProviderId.GENIUS.displayName, state)
            lyrics.loading && selectedResult == null -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(Modifier.size(34.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(t("Checking {0} lyric sources…", lyrics.outcomes.size), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            }
            selectedResult != null && selectedResult.lines.isNotEmpty() -> {
                LyricsContent(selectedOutcome, playback.positionMs, state, large)
            }
            selectedResult != null && providerPage != null -> {
                Column(
                    Modifier.fillMaxSize().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(38.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(14.dp))
                    Text(selectedResult.provider.displayName, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(7.dp))
                    Text(
                        selectedResult.message ?: t("Open this provider to view the lyrics."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    if (opensHere) {
                        FilledTonalButton({ state.showLyricsPageHere(true) }) {
                            Icon(Icons.Default.Lyrics, null, Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t("Show it here"))
                        }
                        TextButton({ state.openExternalUrl(providerPage) }) { Text(t("Open in browser")) }
                    } else {
                        FilledTonalButton({ state.openExternalUrl(providerPage) }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t("Open {0}", selectedResult.provider.displayName))
                        }
                    }
                }
            }
            selectedOutcome != null -> LyricsProviderUnavailable(selectedOutcome) {
                state.loadLyrics(track, forceRefresh = true)
            }
            else -> LyricsNotFound(lyrics.outcomes, lyrics.errorMessage)
        }
    }
}

@Composable
private fun LyricsProviderUnavailable(outcome: LyricsProviderOutcome, refresh: () -> Unit) {
    val (title, message) = when (outcome.status) {
        LyricsProviderStatus.NOT_FOUND -> t("No match on {0}", outcome.provider.displayName) to
            t("This source does not currently have lyrics for this version of the track.")
        LyricsProviderStatus.NEEDS_KEY -> t("{0} needs access", outcome.provider.displayName) to
            t("This optional source requires its own API key before Noctorium can search it.")
        LyricsProviderStatus.ERROR -> t("{0} is unavailable", outcome.provider.displayName) to
            t("The source did not respond correctly. Refresh to try it again.")
        LyricsProviderStatus.SEARCHING -> t("Checking {0}", outcome.provider.displayName) to
            t("Waiting for this source to respond…")
        else -> t("Lyrics unavailable") to (outcome.detail ?: t("This source did not return lyrics."))
    }
    Column(
        Modifier.fillMaxSize().padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            if (outcome.status == LyricsProviderStatus.NEEDS_KEY) Icons.Default.Key else Icons.Default.Lyrics,
            null,
            Modifier.size(40.dp),
            tint = if (outcome.status == LyricsProviderStatus.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(12.dp))
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (outcome.status == LyricsProviderStatus.ERROR) {
            Spacer(Modifier.height(14.dp))
            FilledTonalButton(refresh) {
                Icon(Icons.Default.Refresh, null, Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
                Text(t("Try again"))
            }
        }
    }
}

@Composable
private fun LyricsProviderStatusIcon(outcome: LyricsProviderOutcome) {
    val (icon, tint) = when (outcome.status) {
        LyricsProviderStatus.SEARCHING -> Icons.Default.HourglassTop to MaterialTheme.colorScheme.onSurfaceVariant
        LyricsProviderStatus.FOUND -> Icons.Default.CheckCircle to MaterialTheme.colorScheme.primary
        LyricsProviderStatus.LINK_ONLY -> Icons.AutoMirrored.Filled.OpenInNew to MaterialTheme.colorScheme.primary
        LyricsProviderStatus.NOT_FOUND -> Icons.Default.RemoveCircleOutline to MaterialTheme.colorScheme.onSurfaceVariant
        LyricsProviderStatus.NEEDS_KEY -> Icons.Default.Key to MaterialTheme.colorScheme.tertiary
        LyricsProviderStatus.ERROR -> Icons.Default.ErrorOutline to MaterialTheme.colorScheme.error
    }
    Icon(icon, outcome.detail, Modifier.size(15.dp), tint = tint)
}

@Composable
internal fun LyricsContent(outcome: LyricsProviderOutcome, positionMs: Long, state: AppState, large: Boolean = false) {
    val result = outcome.result ?: return
    val look = state.settings.collectAsState().value.preferences.lyrics
    // The gaps grow with the words, so a larger size reads as larger lyrics rather than as a crowded page.
    val spacing = look.size.scale * look.spacing.scale
    val listState = rememberLazyListState()
    val activeIndex = remember(result.lines, positionMs) {
        if (!result.synced) -1 else result.lines.indexOfLast { (it.startTimeMs ?: Long.MAX_VALUE) <= positionMs }
    }

    LaunchedEffect(activeIndex, result.provider) {
        // Large lines sit further down, so the one being sung is nearer the middle than the top.
        if (activeIndex >= 0) listState.animateScrollToItem((activeIndex - if (large) 3 else 2).coerceAtLeast(0))
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(result.provider.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    if (result.synced) t("Synced lyrics") else t("Plain lyrics"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                )
            }
            val lyrics by state.lyrics.collectAsState()
            if (lyrics.foreign) {
                val latin = state.settings.collectAsState().value.preferences.lyricsInLatin
                lyrics.lettersProblem?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp); Spacer(Modifier.width(8.dp)) }
                FilterChip(latin, { state.setLyricsInLatin(!latin) }, label = { Text(t("Latin letters"), fontSize = 11.sp) })
                Spacer(Modifier.width(6.dp))
            }
            result.sourceUrl?.let { url ->
                TextButton({ state.openExternalUrl(url) }) {
                    Text(t("Source"), fontSize = 11.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(14.dp))
                }
            }
        }
        SelectionContainer {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = if (large) 36.dp else 18.dp,
                    end = if (large) 36.dp else 18.dp,
                    top = 12.dp,
                    bottom = 12.dp + chromeBottom(),
                ),
                verticalArrangement = Arrangement.spacedBy(
                    when {
                        large && result.synced -> 20.dp
                        large -> 12.dp
                        result.synced -> 13.dp
                        else -> 8.dp
                    } * spacing,
                ),
            ) {
                itemsIndexed(result.lines) { index, line ->
                    val sung = if (index == activeIndex && look.highlight == LyricsHighlight.WORDS) {
                        Karaoke.sung(line, result.lines.getOrNull(index + 1)?.startTimeMs, positionMs)
                    } else -1
                    // A click on a synced line jumps the song there.
                    val at = line.startTimeMs.takeIf { result.synced }
                    LyricLineText(line, active = index == activeIndex, synced = result.synced, large = large, look = look, sung = sung, onClick = at?.let { { state.seekTo(it) } })
                }
                result.attribution?.let { attribution ->
                    item {
                        Spacer(Modifier.height(12.dp))
                        Text(attribution, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .72f), fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

/**
 * One line of the lyrics, as the listener asked for them to be set in [look]: its size scaled, leaning the
 * way they chose, and the lines not being sung dimmed or not. The defaults draw exactly what this always
 * drew.
 */
@Composable
internal fun LyricLineText(line: LyricLine, active: Boolean, synced: Boolean, large: Boolean = false, look: LyricsLook = LyricsLook(), sung: Int = -1, onClick: (() -> Unit)? = null) {
    // The line being sung brightens into the accent, and the one before fades back, rather than flicking.
    // Without the dimming the others stay at full strength, and the accent alone says which line is sung.
    // Word by word, the line is bright and its words fill with the accent as they are sung.
    val colour by animateColorAsState(
        when {
            active && sung >= 0 -> MaterialTheme.colorScheme.onSurface
            active -> MaterialTheme.colorScheme.primary
            synced && look.dimOtherLines -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.onSurface
        },
        motionSpec(MotionTiming.STANDARD),
        label = "lyric-line",
    )
    val scale = look.size.scale * if (active && look.highlight == LyricsHighlight.LARGER) 1.22f else 1f
    val pill = active && look.highlight == LyricsHighlight.PILL
    // Large for singing along: centred, and big enough to read from across the room.
    val accent = MaterialTheme.colorScheme.primary
    Text(
        if (sung < 0) androidx.compose.ui.text.AnnotatedString(line.text) else androidx.compose.ui.text.buildAnnotatedString {
            pushStyle(androidx.compose.ui.text.SpanStyle(color = accent))
            append(line.text.take(sung))
            pop()
            append(line.text.drop(sung))
        },
        color = colour,
        fontSize = when {
            large && active -> 30.sp
            large && synced -> 22.sp
            large -> 19.sp
            active -> 18.sp
            synced -> 15.sp
            else -> 14.sp
        } * scale,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
        lineHeight = when {
            large && active -> 38.sp
            large -> 29.sp
            active -> 23.sp
            else -> 20.sp
        } * scale,
        textAlign = when (look.alignment) {
            LyricsAlignment.AUTO -> if (large) androidx.compose.ui.text.style.TextAlign.Center else null
            LyricsAlignment.START -> androidx.compose.ui.text.style.TextAlign.Start
            LyricsAlignment.CENTRE -> androidx.compose.ui.text.style.TextAlign.Center
        },
        fontFamily = look.font?.let { noctoriumTypography(it).bodyMedium.fontFamily },
        style = if (active && look.glow) LocalTextStyle.current.copy(shadow = Shadow(MaterialTheme.colorScheme.primary.copy(alpha = .75f), Offset.Zero, 22f)) else LocalTextStyle.current,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick))
            .then(if (pill) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = .16f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp) else Modifier)
            .animateContentSize(),
    )
    // How the line sounds, right under it.
    line.romanised?.let { latin ->
        Text(
            latin,
            color = colour.copy(alpha = colour.alpha * .75f),
            fontSize = (if (large) 16.sp else 12.sp) * look.size.scale,
            lineHeight = (if (large) 21.sp else 16.sp) * look.size.scale,
            textAlign = when (look.alignment) {
                LyricsAlignment.AUTO -> if (large) androidx.compose.ui.text.style.TextAlign.Center else null
                LyricsAlignment.START -> androidx.compose.ui.text.style.TextAlign.Start
                LyricsAlignment.CENTRE -> androidx.compose.ui.text.style.TextAlign.Center
            },
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
    }
}

@Composable
private fun LyricsNotFound(outcomes: List<LyricsProviderOutcome>, errorMessage: String?) {
    val needsKeys = outcomes.filter { it.status == LyricsProviderStatus.NEEDS_KEY }
    Column(
        Modifier.fillMaxSize().padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Default.Lyrics, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text(t("No lyrics found"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            errorMessage ?: t("None of the configured sources matched this track."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (needsKeys.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                t("Optional keys unlock: {0}", needsKeys.joinToString { it.provider.displayName }),
                color = MaterialTheme.colorScheme.tertiary,
                fontSize = 10.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun UpNextPanel(queue: QueueState, state: AppState, compact: Boolean = false) {
    val settings by state.settings.collectAsState()
    var savedAs by remember { mutableStateOf<String?>(null) }
    // Another device's queue while this computer is its remote control: playing a song from it, taking one out
    // and shuffle reach that device, and what only this computer's own queue can do is left off.
    val remote = state.connect.collectAsState().value.target
    val where: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier) {
            Text(
                remote?.let { t("On {0}", it.name) } ?: queue.context?.originType?.name?.lowercase()?.replaceFirstChar(Char::uppercase)?.let { t(it) } ?: t("Queue"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                t("{0} of {1}", queue.currentIndex + 1, queue.tracks.size),
                color = ink(.5f),
                fontSize = 11.sp,
            )
        }
    }
    val stacked = compact || Languages.locale.language == "ru"
    val pills: @Composable () -> Unit = {
        // Pills rather than icon buttons, so the two destructive-ish actions read clearly.
        QueueActionPill(t("Shuffle"), Icons.Default.Shuffle, queue.shuffleEnabled, state::toggleShuffle)
        if (remote == null) {
            // Autoplay's switch where its songs are: lit while it lines songs up after the queue.
            val autoplay = settings.preferences.autoplay
            QueueActionPill(t("Autoplay"), Icons.Default.AllInclusive, autoplay) { state.setAutoplay(!autoplay) }
            QueueActionPill(t("Clear"), Icons.Default.Close, false, state::clearQueue)
            if (queue.tracks.isNotEmpty()) QueueActionsMenu(queue, state) { savedAs = it }
        }
    }
    Column(Modifier.fillMaxSize()) {
        if (stacked) {
            // In the narrow panel beside the page the pills take a row of their own: beside them, what the
            // queue is and how far into it was squeezed to a letter a line.
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                where(Modifier.fillMaxWidth())
                FlowRow(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { pills() }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                where(Modifier.weight(1f))
                pills()
            }
        }
        savedAs?.let { name ->
            Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                LibraryNotice(t("Saved the queue as \"{0}\". It is in your library.", name)) { savedAs = null }
            }
        }
        HorizontalDivider(color = ink(.07f))
        val list = rememberLazyListState()
        LazyColumn(
            Modifier.fillMaxSize().listWell().classicScrollbar(list).padding(horizontal = 10.dp),
            state = list,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = chromePadding(bottom = 18.dp),
        ) {
            itemsIndexed(queue.tracks, key = { index, track -> "expanded:${track.queueKey}:$index" }) { index, track ->
                QueueRow(track, index, index == queue.currentIndex, state)
            }
            val preferences = settings.preferences
            if (remote == null) {
                autoplaySection(
                    autoplayShown(queue, preferences.autoplay, preferences.autoplayFrom, settings.spotify),
                    state,
                    compact = true,
                )
            }
        }
    }
}

/** Small pill action for the queue header. */
@Composable
private fun QueueActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    action: () -> Unit,
) {
    // A button that stays pressed in while it is on, under a Windows skin.
    if (skinned()) {
        FilterChip(active, action, label = { Text(label) }, leadingIcon = { Icon(icon, null, Modifier.size(14.dp)) })
        return
    }
    Surface(
        onClick = action,
        shape = RoundedCornerShape(20.dp),
        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = .28f) else ink(.08f),
        border = BorderStroke(1.dp, ink(if (active) .22f else .1f)),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                null,
                Modifier.size(14.dp),
                tint = if (active) MaterialTheme.colorScheme.primary else ink(.75f),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.primary else ink(.82f),
            )
        }
    }
}

/**
 * One line of the queue. Play and remove sit on the row itself, appearing on hover the way the reference does,
 * so the list stays quiet until you reach for it.
 */
@Composable
private fun QueueRow(track: Track, index: Int, playing: Boolean, state: AppState) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val hovered = isHovered ||
        state.settings.collectAsState().value.preferences.hoverControls == HoverControls.ALWAYS
    // In a room, who added it: the room's queue is this one, in the same order.
    val addedBy = state.together.collectAsState().value.addedBy(index)
    ListRow(
        onClick = { state.jumpToQueueItem(index) },
        color = when {
            playing -> ink(.11f)
            hovered -> ink(.06f)
            else -> Color.Transparent
        },
        shape = RoundedCornerShape(12.dp),
        selected = playing,
        interactionSource = interaction,
        modifier = Modifier.hoverable(interaction),
    ) {
        val density = LocalDensityLook.current
        val covers = state.settings.collectAsState().value.preferences.queueCovers
        Row(Modifier.fillMaxWidth().padding(density.space(7).dp), verticalAlignment = Alignment.CenterVertically) {
            // With covers off, only the playing song keeps its mark, in a box as wide as the cover was.
            if (covers || playing) Box(Modifier.size(density.row(42).dp).clip(skinShape(RoundedCornerShape(8.dp))), contentAlignment = Alignment.Center) {
                if (covers) RemoteArtwork(track.artworkUrl, track.provider, Modifier.fillMaxSize())
                if (playing) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (covers) .45f else 0f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.GraphicEq, t("Playing"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (covers || playing) Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 13.sp,
                    fontWeight = if (playing) FontWeight.Bold else FontWeight.Medium,
                    color = if (playing) MaterialTheme.colorScheme.primary else ink(.92f),
                )
                Text(
                    listOfNotNull(track.artistLine, addedBy).joinToString(" · "),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = ink(.5f),
                    fontSize = 11.sp,
                )
            }
            if (hovered) {
                IconButton({ state.jumpToQueueItem(index) }, Modifier.size(30.dp)) {
                    Icon(Icons.Default.PlayArrow, t("Play now"), Modifier.size(18.dp), tint = ink(.85f))
                }
                IconButton({ state.removeQueueItem(index) }, Modifier.size(30.dp)) {
                    Icon(Icons.Default.Close, t("Remove from queue"), Modifier.size(16.dp), tint = ink(.6f))
                }
            } else {
                track.durationMs?.let {
                    Text(formatPlaybackTime(it), color = ink(.45f), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun PanelPlaceholder(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, message: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
internal fun QueueScreen(queue: QueueState, state: AppState) {
    val settings by state.settings.collectAsState()
    // The name the queue was just saved under, said here, where it was saved from, rather than only in the
    // library where the playlist went.
    var savedAs by remember { mutableStateOf<String?>(null) }
    val list = rememberLazyListState()
    // While this computer is another device's remote control, this is that device's queue: playing a song from it,
    // moving one and taking one out, shuffle and repeat reach it there. Clearing, saving it, autoplay and stopping
    // after a song are this computer's own queue's, so they wait until the music is back.
    val remote = state.connect.collectAsState().value.target
    Column(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 28.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                ScreenTitle(t("Queue"), 32.sp)
                Text(
                    listOfNotNull(
                        remote?.let { t("On {0}", it.name) },
                        if (queue.tracks.isEmpty()) t("Nothing queued") else t("{0} • {1} playing", pluralTracks(queue.tracks.size), queue.currentIndex + 1),
                    ).joinToString(" • "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            if (queue.tracks.isNotEmpty() && remote == null) {
                // Beside Clear, for the queue as the song playing alone: see AppState.clearAllButCurrent.
                TextButton(state::clearAllButCurrent, enabled = canClearAllButCurrent(queue)) { Icon(Icons.Default.PlaylistRemove, null); Spacer(Modifier.width(6.dp)); Text(t("Clear all but this song")) }
                TextButton(state::clearQueue) { Icon(Icons.Default.ClearAll, null); Spacer(Modifier.width(6.dp)); Text(t("Clear")) }
                QueueActionsMenu(queue, state) { savedAs = it }
            }
        }
        savedAs?.let { name ->
            Spacer(Modifier.height(10.dp))
            LibraryNotice(t("Saved the queue as \"{0}\". It is in your library.", name)) { savedAs = null }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = state::toggleShuffle,
                label = { Text(if (queue.shuffleEnabled) t("Shuffle on") else t("Shuffle")) },
                leadingIcon = { Icon(Icons.Default.Shuffle, null, Modifier.size(18.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (queue.shuffleEnabled) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    labelColor = if (queue.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    leadingIconContentColor = if (queue.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
            AssistChip(
                onClick = state::cycleRepeat,
                label = {
                    Text(
                        when (queue.repeatMode) {
                            RepeatMode.OFF -> t("Repeat")
                            RepeatMode.ALL -> t("Repeat all")
                            RepeatMode.ONE -> t("Repeat one")
                        },
                    )
                },
                leadingIcon = {
                    Icon(if (queue.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat, null, Modifier.size(18.dp))
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (queue.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    labelColor = if (queue.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    leadingIconContentColor = if (queue.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
            // Autoplay's switch beside the queue's other two: on, songs like the last one follow the queue; off,
            // the music stops where the queue does. The same switch as Settings › Playback and queue.
            if (remote == null) {
                val autoplay = settings.preferences.autoplay
                AssistChip(
                    onClick = { state.setAutoplay(!autoplay) },
                    label = { Text(if (autoplay) t("Autoplay on") else t("Autoplay off")) },
                    leadingIcon = { Icon(Icons.Default.AllInclusive, null, Modifier.size(18.dp)) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (autoplay) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        labelColor = if (autoplay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        leadingIconContentColor = if (autoplay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
                StopAfterChip(queue, state)
            }
        }
        Spacer(Modifier.height(18.dp))
        if (queue.tracks.isEmpty()) {
            EmptyScreen(t("Your queue is empty"), t("Play a section or add tracks from the ⋮ menu."))
        } else {
            LazyColumn(Modifier.classicScrollbar(list), state = list, verticalArrangement = Arrangement.spacedBy(settings.preferences.density.space(6).dp), contentPadding = chromePadding(bottom = 20.dp)) {
                itemsIndexed(queue.tracks, key = { index, track -> "${track.queueKey}:$index" }) { index, track ->
                    QueueTrackRow(track, index, queue, state)
                }
                val preferences = settings.preferences
                if (remote == null) {
                    autoplaySection(
                        autoplayShown(queue, preferences.autoplay, preferences.autoplayFrom, settings.spotify),
                        state,
                        compact = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueTrackRow(track: Track, index: Int, queue: QueueState, state: AppState) {
    val playing = index == queue.currentIndex
    ListRow(
        onClick = { state.jumpToQueueItem(index) },
        color = (if (playing) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .58f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .28f)).solidOnGlow(),
        shape = RoundedCornerShape(12.dp),
        selected = playing,
    ) {
        val density = LocalDensityLook.current
        Row(Modifier.fillMaxWidth().padding(density.space(8).dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
                if (playing) Icon(Icons.Default.GraphicEq, t("Playing"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                else Text((index + 1).toString(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            if (state.settings.collectAsState().value.preferences.queueCovers) {
                RemoteArtwork(track.artworkUrl, track.provider, Modifier.size(density.row(48).dp).clip(skinShape(RoundedCornerShape(9.dp))))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Normal)
                Text(track.artistLine, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            ProviderBadge(track.provider, compact = true)
            IconButton({ state.moveQueueItem(index, index - 1) }, enabled = index > 0, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.KeyboardArrowUp, t("Move up"), Modifier.size(19.dp))
            }
            IconButton({ state.moveQueueItem(index, index + 1) }, enabled = index < queue.tracks.lastIndex, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.KeyboardArrowDown, t("Move down"), Modifier.size(19.dp))
            }
            IconButton({ state.removeQueueItem(index) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Close, t("Remove"), Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun PlaybackProgressBar(
    playback: PlaybackState,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    style: ProgressBarStyle = ProgressBarStyle.MINIMAL,
    timeDisplay: TimeDisplay = TimeDisplay.TOTAL,
    /** Smaller times and no taller than the bar itself needs, for a seek bar set inside something else. */
    compact: Boolean = false,
    /**
     * False for a picture of the bar rather than the bar, as Settings shows each style: drawn whole, handle and
     * all, but not seekable, so a click on it goes to whatever holds it.
     */
    interactive: Boolean = true,
    /**
     * The two times together after the bar -- "0:58 / 2:31" -- as a desktop player's toolbar has them, rather than
     * one at each end.
     */
    timesAfter: Boolean = false,
) {
    val durationMs = playback.durationMs.coerceAtLeast(0)
    // Whether the track's length is known yet. Standing in 1 ms for the unknown made every ratio below round
    // to a full bar, so a track of unknown length showed as finished the moment it started playing.
    val hasDuration = durationMs > 0
    val loaded = playback.track != null && hasDuration && playback.status != PlaybackStatus.RESOLVING
    val canSeek = interactive && loaded
    var dragging by remember { mutableStateOf(false) }
    var draggedPosition by remember { mutableFloatStateOf(0f) }
    val displayedPosition = if (dragging) draggedPosition else playback.positionMs.toFloat()
    val maximum = durationMs.coerceAtLeast(1).toFloat()
    val fraction = playbackFraction(displayedPosition, durationMs)
    // The right-hand figure is either the length of the track or what is left of it. An unknown length is
    // said to be unknown rather than reported as zero.
    val trailing = when {
        !hasDuration -> UNKNOWN_PLAYBACK_TIME
        timeDisplay == TimeDisplay.REMAINING ->
            "-" + formatPlaybackTime((maximum - displayedPosition).toLong().coerceAtLeast(0))
        else -> formatPlaybackTime(durationMs)
    }

    if (style.isDrawn) {
        DrawnProgressBar(
            style = style,
            positionMs = displayedPosition,
            fraction = fraction,
            trailingLabel = trailing,
            canSeek = canSeek,
            showHead = loaded,
            moving = playback.isPlaying && !dragging,
            songKey = playback.track?.queueKey,
            durationMs = durationMs,
            compact = compact,
            timesAfter = timesAfter,
            onScrub = { fraction ->
                dragging = true
                draggedPosition = (fraction * maximum).coerceIn(0f, maximum)
            },
            onScrubFinished = {
                val target = draggedPosition.toLong()
                dragging = false
                onSeek(target)
            },
            modifier = modifier,
        )
        return
    }

    Row(modifier.height(34.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!timesAfter) {
            Text(
                formatPlaybackTime(displayedPosition.toLong()),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = if (compact) 10.sp else 11.sp,
                modifier = Modifier.width(if (compact) 38.dp else 44.dp),
            )
        }
        Slider(
            value = if (hasDuration) displayedPosition.coerceIn(0f, maximum) else 0f,
            onValueChange = {
                dragging = true
                draggedPosition = it
            },
            onValueChangeFinished = {
                val target = draggedPosition.toLong()
                dragging = false
                onSeek(target)
            },
            enabled = canSeek,
            valueRange = 0f..maximum,
            modifier = Modifier.weight(1f),
        )
        if (timesAfter) {
            TimesAfter(formatPlaybackTime(displayedPosition.toLong()), trailing, ink(.68f))
        } else {
            Text(
                trailing,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = if (compact) 10.sp else 11.sp,
                textAlign = if (compact) androidx.compose.ui.text.style.TextAlign.End else null,
                modifier = Modifier.width(if (compact) 38.dp else 48.dp),
            )
        }
    }
}

/**
 * Every seek bar that is not Material's own: times at each end, and the track drawn between them.
 *
 * Drawn rather than built out of a slider, because what these styles differ in is exactly the furniture
 * a slider insists on. One composable for all of them and one [drawSeekBar] underneath, so seeking --
 * tap anywhere, drag from anywhere -- is written once and cannot work in one style and not another.
 */
@Composable
private fun DrawnProgressBar(
    style: ProgressBarStyle,
    positionMs: Float,
    /** How much of the track has played, already resolved by the caller so an unknown length reads as empty. */
    fraction: Float,
    trailingLabel: String,
    canSeek: Boolean,
    /** Whether to draw the handle: the song is loaded and its length known, whether or not this one seeks. */
    showHead: Boolean,
    /** Whether the music is actually running, which is the only time the wave has any business moving. */
    moving: Boolean,
    /** The song's queue key, which is what gives the bars their heights. */
    songKey: String?,
    durationMs: Long,
    compact: Boolean,
    timesAfter: Boolean,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val trackColour = ink(SeekBar.TRACK_ALPHA)
    val filledColour = MaterialTheme.colorScheme.primary
    val page = MaterialTheme.colorScheme.background
    val card = MaterialTheme.colorScheme.surfaceContainerHigh
    val classicFace = classicSlabFace()
    val skin = app.noctorium.ui.skins.skin()
    val motion = LocalMotion.current

    /*
     * The wave's travel, and the two reasons it is animated the way it is.
     *
     * The phase runs 0..1 and is multiplied into the sine below, so one cycle of the animation moves the
     * crests exactly one wavelength: the wave slides rather than shimmering in place.
     *
     * The amplitude is a separate animation to zero when nothing is playing. Stopping the phase instead
     * would freeze the wave mid-crest, which looks like a rendering fault rather than like a paused
     * song; easing the height out leaves the flat line the other styles draw, which is what a stopped
     * player should look like.
     *
     * Only the wave runs it. The travel never stops by itself, and every other style was being redrawn
     * sixty times a second, playing or paused, to move a wave it never draws.
     */
    val phase: State<Float>? = if (style == ProgressBarStyle.WAVE) {
        rememberInfiniteTransition(label = "wave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween((SeekBar.WAVE_SECONDS_PER_CYCLE * 1000).toInt(), easing = LinearEasing),
            ),
            label = "wavePhase",
        )
    } else {
        null
    }
    val amplitude by animateFloatAsState(
        if (style == ProgressBarStyle.WAVE && moving) 1f else 0f,
        tween(450),
        label = "waveAmplitude",
    )

    // The neon's spark breathing, which it does only while the music plays and things are allowed to move.
    // The breath is faded in and out rather than started and stopped, so pausing lets the spark settle.
    val breathes = style == ProgressBarStyle.NEON && moving && motion
    val breathDepth by animateFloatAsState(if (breathes) 1f else 0f, tween(450), label = "neonBreathDepth")
    val breath: State<Float>? = if (style == ProgressBarStyle.NEON && (breathes || breathDepth > 0f)) {
        rememberInfiniteTransition(label = "neon").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(NEON_BREATH_MS, easing = LinearEasing)),
            label = "neonBreath",
        )
    } else {
        null
    }

    // Where the pointer is over the bar, and whether it is dragging, for the styles whose handle answers being
    // pointed at: Luna's thumb, lit orange as XP lit it, and the Slider's, filled with the accent.
    var pointerX by remember { mutableStateOf<Float?>(null) }
    var dragging by remember { mutableStateOf(false) }

    Row(
        modifier.height(
            when {
                compact -> 24.dp
                style == ProgressBarStyle.BARS -> 36.dp
                else -> 30.dp
            },
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!timesAfter) {
            Text(
                formatPlaybackTime(positionMs.toLong()),
                color = ink(.68f),
                fontSize = if (compact) 10.sp else 11.sp,
                modifier = Modifier.width(if (compact) 36.dp else 42.dp),
            )
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(style) {
                    if (style != ProgressBarStyle.LUNA && style != ProgressBarStyle.SLIDER) return@pointerInput
                    // Watches without consuming, so the taps and drags below still arrive.
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            pointerX = if (event.type == PointerEventType.Exit) null else event.changes.firstOrNull()?.position?.x
                        }
                    }
                }
                .pointerInput(canSeek, widthPx) {
                    if (!canSeek) return@pointerInput
                    detectTapGestures { offset ->
                        onScrub(offset.x / widthPx)
                        onScrubFinished()
                    }
                }
                .pointerInput(canSeek, widthPx) {
                    if (!canSeek) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> dragging = true; onScrub(offset.x / widthPx) },
                        onDragEnd = { dragging = false; onScrubFinished() },
                        onDragCancel = { dragging = false; onScrubFinished() },
                        onHorizontalDrag = { change, _ ->
                            onScrub(change.position.x / widthPx)
                            change.consume()
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val head = size.width * fraction.coerceIn(0f, 1f)
                val reach = SeekBar.LUNA_THUMB_WIDTH_DP.dp.toPx()
                val hot = canSeek && (dragging || pointerX?.let { kotlin.math.abs(it - head) <= reach } == true)
                // One breath is a slow rise and fall: a sine, eased to the full spark wherever it is not deep.
                val spark = 1f - breathDepth * .45f * (.5f - .5f * kotlin.math.cos((breath?.value ?: 0f) * 2f * Math.PI.toFloat()))
                drawSeekBar(
                    style, fraction, showHead, trackColour, filledColour, phase?.value ?: 0f, amplitude,
                    songKey = songKey,
                    durationMs = durationMs,
                    spark = spark,
                    hot = hot,
                    page = page,
                    card = card,
                    classicFace = classicFace,
                    skin = skin,
                )
            }
        }
        if (timesAfter) {
            TimesAfter(formatPlaybackTime(positionMs.toLong()), trailingLabel, ink(.68f))
        } else {
            Text(
                trailingLabel,
                color = ink(.68f),
                fontSize = if (compact) 10.sp else 11.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.width(if (compact) 36.dp else 42.dp),
            )
        }
    }
}

/** One breath of the neon's spark, in and out, in milliseconds: slow, since it is a song's place and not an alarm. */
private const val NEON_BREATH_MS = 2_600

/** Stands in for a length that is not known yet, so an unknown track does not claim to be zero seconds long. */
internal const val UNKNOWN_PLAYBACK_TIME = "--:--"

/**
 * How much of the seek bar is filled.
 *
 * A track whose length is not known has nothing to measure a position against. Standing in 1 ms for the
 * unknown made every position round to a full bar, so a YouTube Music track — whose listing carries no
 * duration at all — showed as finished the moment it started playing.
 */
internal fun playbackFraction(positionMs: Float, durationMs: Long): Float =
    if (durationMs <= 0L) 0f else (positionMs / durationMs.toFloat()).coerceIn(0f, 1f)

internal fun formatPlaybackTime(milliseconds: Long): String {
    val totalSeconds = milliseconds.coerceAtLeast(0) / 1_000
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

@Composable
private fun PlaybackError(message: String) {
    if (skinned()) {
        InfoBar(Icons.Default.ErrorOutline, message, MaterialTheme.colorScheme.error)
        return
    }
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(10.dp))
            Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

/*
 * The pages of Look -- Theme and colours, Typeface and text, Player bar, Now playing, Home and browsing -- which
 * were one page, Customization, until it grew too long to find anything on. Each option previews itself with a
 * real, working control rather than a screenshot, so the choice is made by looking at the thing itself.
 */

/** The player bar: its layout, where it sits and what it carries; and the seek bar on it. */
@Composable
internal fun PlayerBarSettingsPanel(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPageColumn {
        PlayerBarEditorCard(preferences, state)

        SettingsPanelCard {
            CardHeading(Icons.Default.Tune, t("Player bar"))
            Spacer(Modifier.height(6.dp))
            Text(
                t("The bar with the controls on it, along the foot of the window or the top."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(15.dp))
            SettingAnchor(t("Player bar layout")) {
                Column {
                    Text(t("Player bar layout"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(9.dp))
                    PlayerBarStylePicker(preferences.playerBarStyle, state::setPlayerBarStyle)
                    Spacer(Modifier.height(7.dp))
                    Text(
                        preferences.playerBarStyle.description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
            }
            // While the player bar is a taskbar, with a clock in its tray to show or not.
            if (preferences.playerBarStyle == PlayerBarStyle.TASKBAR) {
                Spacer(Modifier.height(12.dp))
                ToggleRow(
                    t("Show the clock"),
                    t("The time in the taskbar's tray, as Windows showed it in the corner of the screen."),
                    preferences.taskbarClock,
                    change = state::setTaskbarClock,
                )
            }
            Spacer(Modifier.height(15.dp))
            ChoiceRow(
                t("Player bar position"),
                PlayerBarPosition.entries,
                preferences.playerBarPosition,
                { it.displayName },
                state::setPlayerBarPosition,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                preferences.playerBarPosition.description,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(15.dp))
            PlayerButtonsSetting(preferences, state)
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.LinearScale, t("Seek bar"))
            Spacer(Modifier.height(6.dp))
            Text(
                t("Used in the player bar and on the now playing screen. Both can be dragged and clicked to seek."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(15.dp))
            SettingAnchor(t("Seek bar style")) {
                Column {
                    Text(t("Seek bar style"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(9.dp))
                    ProgressBarStyle.entries.forEach { option ->
                        ProgressStyleOption(
                            option = option,
                            selected = preferences.progressBarStyle == option,
                            choose = { state.setProgressBarStyle(option) },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            ChoiceRow(t("Right-hand figure"), TimeDisplay.entries, preferences.timeDisplay, { it.displayName }, state::setTimeDisplay)
        }

        VolumeLookCard(preferences, state)

        SettingsPanelCard { MiniPlayerSkinRow(preferences, state) }

        ButtonsCard(preferences, state)
    }
}

/** The now playing screen, and how the lyrics are set on it. */
@Composable
internal fun NowPlayingSettingsPanel(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPageColumn {
        NowPlayingEditorCard(preferences, state)

        NowPlayingSettingsCard(preferences, state)

        PlaylistLayoutCard(preferences, state)

        LyricsLookCard(preferences.lyrics, state)
    }
}

/** The theme, and the colours and finish laid over it. */
@Composable
internal fun ThemeSettingsPanel(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPageColumn {
        SettingsPanelCard {
            CardHeading(Icons.Default.Palette, t("Theme"))
            Spacer(Modifier.height(6.dp))
            Text(
                t("Noctorium's own; the Glow themes, near-black lit by a soft light, Afterglow's in the colour of the cover playing; the palettes you may already know from your editor and terminal; and Glass, which lets the desktop show through the window. The desktop and the phone share the choice."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(12.dp))
            // Grouped by family, because "Mocha" on its own means nothing and "Catppuccin Mocha" does.
            offeredThemes.groupBy { it.family }.forEach { (family, presets) ->
                Text(family, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(7.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    presets.forEach { preset ->
                        ThemeSwatch(
                            preset = preset,
                            colours = preset.colours ?: preferences.customTheme,
                            selected = preferences.theme == preset,
                            choose = { state.setTheme(preset) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            if (preferences.theme == ThemePreset.CUSTOM) {
                CustomThemeEditor(preferences.customTheme, state::setCustomTheme)
                Spacer(Modifier.height(12.dp))
            }
        }

        WholeLooksCard(preferences, state)

        DayAndNightCard(preferences, state)

        OwnThemesCard(preferences, state)

        ColourSettingsCard(preferences, state)

        PagePictureCard(preferences, state)

        MovingBackgroundCard(preferences, state)

        SeasonsCard(preferences, state)

        UiSoundsCard(preferences, state)

        IconSetCard(preferences, state)
    }
}

/** The size of everything written, and the typeface it is written in. */
@Composable
internal fun TextSettingsPanel(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPageColumn {
        TextSettingsCard(preferences, state)
    }
}

/** Cards, badges, what Home holds and what the sidebar offers. */
@Composable
internal fun BrowsingSettingsPanel(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPageColumn {
        HomeLayoutCard(preferences, state)
        BrowsingSettingsCard(preferences, state)
        DensityCard(preferences, state)
        SidebarOrderCard(preferences, state)
    }
}

/** How Home is laid out. */
@Composable
internal fun HomeLayoutCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.GridView, t("Home layout"))
        Spacer(Modifier.height(8.dp))
        SettingAnchor(t("Home layout")) {
            Column {
                app.noctorium.settings.HomeLayout.entries.forEach { choice ->
                    val selected = preferences.homeLayout == choice
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { state.setHomeLayout(choice) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        RadioButton(selected, { state.setHomeLayout(choice) })
                        Column(Modifier.weight(1f).padding(top = 11.dp, bottom = 6.dp)) {
                            Text(choice.displayName, fontSize = 13.sp)
                            Text(choice.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

/** Skipping what is not the music in a YouTube video: on the Playback and queue page, with how the music goes on. */
@Composable
internal fun SkipNonMusicCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.PlayCircle, t("Skipping"))
        Spacer(Modifier.height(12.dp))
        ToggleRow(
            t("Skip the parts of a YouTube video that are not the music"),
            t("Intros, outros, sponsor reads and talking, as marked by SponsorBlock's contributors. YouTube Music tracks are never touched. Asks sponsor.ajay.app by a hash of the video id."),
            preferences.skipNonMusic,
            change = state::setSkipNonMusic,
        )
    }
}

/** Which engine finds songs, the original or Noctorium's own: on the Engine and song cache page. */
@Composable
internal fun EngineCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.Search, t("Engine"))
        Spacer(Modifier.height(4.dp))
        SettingAnchor(t("Engine")) {
            Column {
                listOf(
                    false to (t("Original engine") to t("yt-dlp, as Noctorium has always used. The default.")),
                    true to (t("Noctorium engine") to t("Noctorium's own: finds YouTube songs and their audio faster. New; what it cannot find, the original still does.")),
                ).forEach { (noctorium, text) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { state.setNoctoriumEngine(noctorium) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        RadioButton(preferences.noctoriumEngine == noctorium, { state.setNoctoriumEngine(noctorium) })
                        Column(Modifier.weight(1f).padding(top = 11.dp, bottom = 6.dp)) {
                            Text(text.first, fontSize = 13.sp)
                            Text(text.second, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

/** Which player plays, the standard one (mpv) or Noctorium's own: on the Engine and song cache page, beside the engine. */
@Composable
internal fun PlayerCard(preferences: NoctoriumPreferences, state: AppState) {
    val fallback by state.playerFallback.collectAsState()
    SettingsPanelCard {
        CardHeading(Icons.Default.PlayCircle, t("Player"))
        Spacer(Modifier.height(4.dp))
        SettingAnchor(t("Player")) {
            Column {
                listOf(
                    false to (t("Standard player") to t("mpv, as Noctorium has always used. The default.")),
                    true to (t("Noctorium player") to t("Noctorium's own, new and growing. Not yet: equaliser, volume booster, speed, crossfade, visualiser. A song it cannot play yet plays on the standard one.")),
                ).forEach { (ours, text) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { state.setNoctoriumPlayer(ours) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        RadioButton(preferences.noctoriumPlayer == ours, { state.setNoctoriumPlayer(ours) })
                        Column(Modifier.weight(1f).padding(top = 11.dp, bottom = 6.dp)) {
                            Text(text.first, fontSize = 13.sp)
                            Text(text.second, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                    }
                }
                Text(t("Changes from the next song."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                if (preferences.noctoriumPlayer) fallback?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
            }
        }
    }
}

/** Keeping songs as they play, how much room they have, and emptying it: on the Engine and song cache page. */
@Composable
internal fun SongCacheCard(preferences: NoctoriumPreferences, state: AppState) {
    var used by remember { mutableStateOf<Long?>(null) }
    var cleared by remember { mutableStateOf(0) }
    LaunchedEffect(cleared, preferences.songCache, preferences.songCacheMb) {
        used = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { state.songCacheBytes() }
    }
    SettingsPanelCard {
        CardHeading(Icons.Default.SaveAlt, t("Song cache"))
        Spacer(Modifier.height(12.dp))
        ToggleRow(
            t("Keep songs as they play"),
            t("Once a song has loaded whole it is kept on this computer, so playing it again starts at once and works with no internet. With either engine. Never radio."),
            preferences.songCache,
            change = state::setSongCache,
        )
        ToggleRow(
            t("Load the next song ahead"),
            t("While a song plays, the next one in the queue is saved whole, so skipping to it starts at once. Not on a metered connection, and only with the song cache on."),
            preferences.loadNextAhead && preferences.songCache,
            enabled = preferences.songCache,
            change = state::setLoadNextAhead,
        )
        ChoiceRow(t("At most"), app.noctorium.playback.SongCache.SIZES_MB, preferences.songCacheMb, { app.noctorium.playback.SongCache.describe(it * app.noctorium.playback.SongCache.MB) }, state::setSongCacheSize)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                used?.let { t("Kept now: {0}. The songs played longest ago make room first.", app.noctorium.playback.SongCache.describe(it)) } ?: t("Measuring…"),
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
            val scope = rememberCoroutineScope()
            OutlinedButton({
                scope.launch {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { state.clearSongCache() }
                    cleared++
                }
            }, enabled = (used ?: 0L) > 0L) { Text(t("Empty the cache")) }
        }
    }
}

/** Which page Noctorium opens on: on the Startup and tray page, with how it starts. */
@Composable
internal fun StartPageCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.Start, t("Opening"))
        Spacer(Modifier.height(12.dp))
        ChoiceRow(t("Open Noctorium on"), StartPage.entries, preferences.startPage, { it.displayName }, state::setStartPage)
        ChoiceRow(t("Settings button"), SettingsButton.entries, preferences.settingsButton, { it.displayName }, state::setSettingsButton)
    }
}

/**
 * The colours: the accent, with a picker for the listener's own, then animations, surfaces and corners. The text
 * size and the typeface have a page of their own, [TextSettingsCard].
 */
@Composable
internal fun ColourSettingsCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.Palette, t("Colour"))
        Spacer(Modifier.height(12.dp))
        SettingAnchor(t("Accent")) {
            Column {
                Text(t("Accent"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(9.dp))
                // Swatches rather than names: the colour is the label.
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentPreset.entries.forEach { option ->
                        AccentSwatch(
                            option,
                            Color(preferences.themeColours().accent),
                            Color(preferences.customAccent or 0xFF000000L),
                            preferences.accent == option,
                        ) { state.setAccent(option) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    when (preferences.accent) {
                        AccentPreset.ARTWORK -> t("The interface follows the cover of whatever is playing.")
                        AccentPreset.THEME -> t("The accent the theme was designed with.")
                        AccentPreset.CUSTOM -> t("Your own colour, wherever the theme would have put its accent.")
                        else -> preferences.accent.displayName
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
        }
        // Shown only once Your own is chosen, so the card stays short for everybody happy with a swatch.
        if (preferences.accent == AccentPreset.CUSTOM) {
            Spacer(Modifier.height(14.dp))
            AccentColourPicker(preferences.customAccent or 0xFF000000L, preferences.themeColours().background, state::setCustomAccent)
        }
        Spacer(Modifier.height(16.dp))
        ToggleRow(
            t("Animations"),
            t("Screens ease in, pages slide, and a new track's name rises into place. Off makes every change instant."),
            preferences.animations,
            change = state::setAnimations,
        )
        Spacer(Modifier.height(16.dp))
        ChoiceRow(
            t("Surfaces"),
            SurfaceStyle.entries,
            preferences.surfaceStyle,
            { it.displayName },
            state::setSurfaceStyle,
        )
        Spacer(Modifier.height(6.dp))
        Text(preferences.surfaceStyle.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        ToggleRow(
            t("Material 3 Expressive"),
            t("Big rounded shapes and surfaces tinted by the accent, the way Material 3 draws them. The corners below give way to it."),
            preferences.materialExpressive,
            change = state::setMaterialExpressive,
        )
        Spacer(Modifier.height(16.dp))
        ChoiceRow(t("Corners"), CornerStyle.entries, preferences.cornerStyle, { it.displayName }, state::setCornerStyle)
    }
}

/** The type: everything's size at once, and the typeface. */
@Composable
internal fun TextSettingsCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.TextFields, t("Text"))
        Spacer(Modifier.height(12.dp))
        ChoiceRow(t("Language"), Language.entries, preferences.language, { if (it == Language.SYSTEM) t("System") else it.displayName }, state::setLanguage)
        Spacer(Modifier.height(6.dp))
        Text(t("What Noctorium is written in. System follows this computer."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        ChoiceRow(t("Text size"), TextSize.entries, preferences.textSize, { it.displayName }, state::setTextSize)
        Spacer(Modifier.height(6.dp))
        Text(
            t("Everything at once, on top of whatever text size the machine is already set to."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(16.dp))
        FontChooser(preferences.font, state::setFont)
    }
}

/** Which of the player bar's buttons it carries, under the layout and the position that arrange them. */
@Composable
internal fun PlayerButtonsSetting(preferences: NoctoriumPreferences, state: AppState) {
    // Stop is asked for on the other bars and is part of the Toolbar's own row; the chip says which is in force.
    val toolbar = preferences.playerBarStyle == PlayerBarStyle.TOOLBAR
    Column {
        ToggleChips(
            t("Buttons on the player bar"),
            PlayerButton.entries,
            on = { preferences.desktop.showsPlayerButton(it, partOfLayout = toolbar && it in TOOLBAR_BUTTONS) },
            name = { it.displayName },
            icon = { it.icon() },
        ) { button, shown ->
            state.updateDesktop { withPlayerButton(button, shown) }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            t("Lit ones are on the bar, in every layout. Play, pause and the two skips always stay, and so do download and add to playlist while the window has room for them. Connect only appears once there is a device to play on, and a hidden sleep timer or Connect still shows while it is in use. Stop waits to be asked for, except on the Toolbar, whose own row it is part of."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
    }
}

/** How the pages are browsed: the cards, the badges, the buttons on them, what Home holds, what the sidebar offers. */
@Composable
internal fun BrowsingSettingsCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.GridView, t("Browsing"))
        Spacer(Modifier.height(12.dp))
        ChoiceRow(t("Card size"), CardSize.entries, preferences.cardSize, { it.displayName }, state::setCardSize)
        Spacer(Modifier.height(16.dp))
        ChoiceRow(
            t("Service badges"),
            BadgePolicy.entries,
            preferences.badgePolicy,
            { it.displayName },
            state::setBadgePolicy,
        )
        Spacer(Modifier.height(6.dp))
        Text(preferences.badgePolicy.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        ChoiceRow(
            t("Play and menu buttons"),
            HoverControls.entries,
            preferences.hoverControls,
            { it.displayName },
            state::setHoverControls,
        )
        Spacer(Modifier.height(6.dp))
        Text(preferences.hoverControls.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        val hiddenHome = preferences.hiddenHomeParts
        ToggleChips(
            t("On Home"),
            HomePart.entries,
            on = { it !in hiddenHome },
            name = { it.displayName },
        ) { part, shown -> state.setHomePartHidden(part, !shown) }
        Spacer(Modifier.height(6.dp))
        Text(
            // The parts put away are named, so nobody is left wondering where a row went.
            if (hiddenHome.isEmpty()) {
                t("Everything is on Home. Click a part to put it away.")
            } else {
                t("Put away: {0}.", HomePart.entries.filter { it in hiddenHome }.joinToString { it.displayName })
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(16.dp))
        // What a Hybrid search asks, beside what Home shows, since both are which services fill a page.
        val asked = preferences.hybridSearch
        ToggleChips(
            t("Hybrid search asks"),
            HYBRID_SEARCH_SERVICES,
            on = { it in asked },
            name = ::hybridServiceName,
        ) { service, on -> state.setHybridSearchService(service, on) }
        Spacer(Modifier.height(6.dp))
        Text(
            t("At least one always stays. Spotify answers only while its songs play on Spotify, and Tidal once it is set up. Apple Music, Deezer and Tidal are off at first: their songs are matched on YouTube Music to play, so they mostly repeat its results more slowly."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(12.dp))
        ToggleRow(
            t("Play links pasted into Search"),
            t("A YouTube, YouTube Music, SoundCloud, Spotify or other music link pasted into the search box plays at once, with no need for the Link page. Off: a link is searched for like anything else."),
            preferences.playLinksFromSearch,
        ) { state.setPlayLinksFromSearch(it) }
        Spacer(Modifier.height(16.dp))
        val hiddenPages = preferences.desktop.hiddenDestinations
        ToggleChips(
            t("In the sidebar"),
            HIDEABLE_DESTINATIONS,
            on = { sidebarShows(it, hiddenPages) },
            name = { it.sidebarLabel() },
            icon = { it.sidebarIcon() },
        ) { destination, shown ->
            state.updateDesktop { copy(hiddenDestinations = if (shown) hiddenDestinations - destination else hiddenDestinations + destination) }
        }
        Spacer(Modifier.height(12.dp))
        ToggleRow(
            t("Playlists in the sidebar"),
            t("Your library's playlists under the sidebar's pages, scrolling on their own; a click opens one."),
            preferences.desktop.sidebarPlaylists,
        ) { on -> state.updateDesktop { copy(sidebarPlaylists = on) } }
        Spacer(Modifier.height(6.dp))
        Text(
            t("Home and Settings are always there. A page left out is still a key away, since 1 to 8 go to each in the sidebar's order, and the player bar still opens now playing and the queue."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
    }
}

/** What Plain is on a Glow theme, where it is also what the colour wash becomes. */
private val GLOW_BACKDROP: String get() = t("The theme's own background and its light, which on a Glow theme takes the colour wash's place.")

/** The now playing screen: its layout, the cover, what is behind it and what sits beside it. */
@Composable
internal fun NowPlayingSettingsCard(preferences: NoctoriumPreferences, state: AppState) {
    val look = preferences.desktop.nowPlaying
    val backdrop = preferences.nowPlayingBackdrop
    SettingsPanelCard {
        CardHeading(Icons.Default.Album, t("Now playing"))
        Spacer(Modifier.height(6.dp))
        Text(
            t("The screen the player bar opens. The sliders button on that screen changes all of this in place, and the sidebar button beside it tucks the panel away."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(15.dp))
        SettingAnchor(t("Layout")) {
            Column {
                Text(t("Layout"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(9.dp))
                NowPlayingLayoutPicker(look.layout) { layout -> state.updateNowPlaying { copy(layout = layout) } }
                Spacer(Modifier.height(7.dp))
                Text(look.layout.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        ChoiceRow(t("Cover"), CoverStyle.entries, look.cover, { it.displayName }) { cover -> state.updateNowPlaying { copy(cover = cover) } }
        Spacer(Modifier.height(6.dp))
        Text(look.cover.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        ChoiceRow(t("Cover size"), CoverSize.entries, look.coverSize, { it.displayName }) { size -> state.updateNowPlaying { copy(coverSize = size) } }
        Spacer(Modifier.height(16.dp))
        ChoiceRow(t("Backdrop"), NowPlayingBackdrop.entries, backdrop, { it.displayName }, state::setNowPlayingBackdrop)
        Spacer(Modifier.height(6.dp))
        // On a Glow theme the wash gives way to the theme's own light, so Plain is drawn whichever of the two was
        // chosen. Said here, or choosing the wash would seem to do nothing.
        Text(
            if (preferences.themeGlow != null && backdrop == NowPlayingBackdrop.PLAIN) GLOW_BACKDROP else backdrop.description,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(16.dp))
        ChoiceRow(t("Panel width"), NowPlayingPanelWidth.entries, look.panelWidth, { it.displayName }) { width ->
            state.updateNowPlaying { copy(panelWidth = width) }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            t("For the layouts with the panel at the side, the turntable's included, and Split's right half is never narrower. Sing along gives the lyrics everything the column leaves."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(16.dp))
        // Related is not offered: it has nothing to show yet, and opening on it would be opening on nothing.
        ChoiceRow(t("Open the panel on"), listOf(NowPlayingTab.UP_NEXT, NowPlayingTab.LYRICS), look.openOn, { it.displayName }) { tab ->
            state.updateNowPlaying { copy(openOn = tab) }
        }
        Spacer(Modifier.height(16.dp))
        ToggleRow(
            t("The line being sung, under the cover"),
            t("Off shows the album's name there instead."),
            look.lyricLine,
        ) { on -> state.updateNowPlaying { copy(lyricLine = on) } }
        Spacer(Modifier.height(12.dp))
        ToggleRow(
            t("Follow button under the artist"),
            t("For following the artist on the service the track came from."),
            look.followButton,
        ) { on -> state.updateNowPlaying { copy(followButton = on) } }
    }
}

@Composable
internal fun CardHeading(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) = SettingAnchor(title) {
    // Set into the group box's top edge under a Windows skin, as a group box's caption was.
    if (skinned()) {
        GroupLegend(title)
        return@SettingAnchor
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(9.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/** A labelled row of pills. Generic so every choice in this panel looks and behaves identically. */
@Composable
internal fun <T> ChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    name: (T) -> String,
    choose: (T) -> Unit,
) = ChoiceRow(label, options, selected, name, enabled = true, choose)

/**
 * The same, faded and unclickable while [enabled] is false: for a choice that has nothing to act on just
 * now, such as the equaliser while Spotify's own app plays the song.
 *
 * An overload rather than a parameter on the one above, which is called both with its last argument in
 * place and as a trailing block, and neither would survive a new parameter before it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    name: (T) -> String,
    enabled: Boolean,
    choose: (T) -> Unit,
) = SettingAnchor(label) {
    // Option buttons under a Windows skin, which is what a choice of one was on those desktops.
    if (skinned()) {
        OptionButtons(label, options, selected, name, enabled, choose)
        return@SettingAnchor
    }
    val sound = LocalUiSound.current
    Column {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        // Wrapped rather than cut off: five layouts and five seek bars do not fit a narrow window in one line.
        FlowRow(
            Modifier.graphicsLayer { alpha = if (enabled) 1f else .45f },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                val active = option == selected
                Surface(
                    onClick = { sound(app.noctorium.sound.UiSound.CLICK); choose(option) },
                    enabled = enabled,
                    shape = RoundedCornerShape(20.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else ink(.05f),
                    border = BorderStroke(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = .55f) else ink(.1f),
                    ),
                ) {
                    Text(
                        name(option),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ToggleRow(title: String, description: String, checked: Boolean, enabled: Boolean = true, change: (Boolean) -> Unit) = SettingAnchor(title) {
    // A checkbox with its words beside it under a Windows skin: neither desktop had a switch.
    if (skinned()) {
        CheckRow(title, description, checked, enabled, change)
        return@SettingAnchor
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Held off by a switch above it, the words fade with the switch, so the row reads as waiting and
        // not as a switch that has stuck.
        Column(Modifier.weight(1f).alpha(if (enabled) 1f else .45f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        // A gap, so a description long enough to wrap does not run right up against the switch.
        Spacer(Modifier.width(16.dp))
        val sound = LocalUiSound.current
        Switch(checked, { sound(app.noctorium.sound.UiSound.TOGGLE); change(it) }, enabled = enabled)
    }
}

@Composable
private fun ThemeSwatch(preset: ThemePreset, colours: ThemeColours, selected: Boolean, choose: () -> Unit) {
    // A miniature of the theme itself: the page, a card on it, a line of writing and the accent. The name
    // underneath is for the ones that look alike at this size. A Glow theme's page has its light on it, laid out
    // on the miniature as on the window -- Afterglow's in the red it has until a cover gives it another -- since
    // the light is most of what tells those four apart.
    val glow = preset.glow?.let { PageGlow(it, Color(it.colour)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(84.dp)) {
        Surface(
            onClick = choose,
            shape = skinShape(RoundedCornerShape(10.dp)),
            color = Color(colours.background),
            border = BorderStroke(
                2.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.size(84.dp, 56.dp),
        ) {
            Column(
                Modifier.drawBehind { if (glow != null) drawGlow(glow) }.padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(5.dp)).background(Color(colours.card)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(Modifier.padding(start = 5.dp).size(width = 30.dp, height = 4.dp).clip(CircleShape).background(Color(colours.text)))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(colours.accent)))
                    Spacer(Modifier.width(5.dp))
                    Box(Modifier.size(width = 26.dp, height = 3.dp).clip(CircleShape).background(Color(colours.subtext)))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            preset.displayName,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Six hex colours and a switch: the listener's own theme.
 *
 * Applied only when every field reads as a colour, and warned about -- not refused -- when the writing
 * would sit too close to the page to read. SpMp offered a colour wheel here; six boxes that take the
 * values people copy out of a palette's README are what a theme actually arrives as.
 */
@Composable
private fun CustomThemeEditor(current: ThemeColours, apply: (ThemeColours) -> Unit) {
    var background by remember(current) { mutableStateOf(current.background.toHexColour()) }
    var panel by remember(current) { mutableStateOf(current.panel.toHexColour()) }
    var card by remember(current) { mutableStateOf(current.card.toHexColour()) }
    var text by remember(current) { mutableStateOf(current.text.toHexColour()) }
    var subtext by remember(current) { mutableStateOf(current.subtext.toHexColour()) }
    var accent by remember(current) { mutableStateOf(current.accent.toHexColour()) }
    var light by remember(current) { mutableStateOf(current.light) }

    val parsed = listOf(background, panel, card, text, subtext, accent).map(::parseHexColour)
    val complete = parsed.all { it != null }
    val readable = complete && contrastRatio(parsed[3]!!, parsed[0]!!) >= 4.5

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(t("Your colours"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HexField(t("Background"), background) { background = it }
            HexField(t("Panel"), panel) { panel = it }
            HexField(t("Card"), card) { card = it }
            HexField(t("Text"), text) { text = it }
            HexField(t("Muted text"), subtext) { subtext = it }
            HexField(t("Accent"), accent) { accent = it }
        }
        ToggleRow(t("Light theme"), t("Dark writing on a pale page. Tells the window and the title bar which way round the theme is."), light) { light = it }
        if (complete && !readable) {
            Text(
                t("The text and the background are too close to read comfortably (contrast {0}, where 4.5 is the floor).", "%.1f".format(contrastRatio(parsed[3]!!, parsed[0]!!))),
                color = MaterialTheme.colorScheme.error,
                fontSize = 11.sp,
            )
        }
        Button(
            onClick = { apply(ThemeColours(parsed[0]!!, parsed[1]!!, parsed[2]!!, parsed[3]!!, parsed[4]!!, parsed[5]!!, light)) },
            enabled = complete,
        ) { Text(t("Apply")) }
    }
}

@Composable
internal fun HexField(label: String, value: String, change: (String) -> Unit) {
    val colour = parseHexColour(value)
    OutlinedTextField(
        value,
        { change(it.take(9)) },
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        isError = colour == null,
        leadingIcon = {
            Box(
                Modifier.size(16.dp).clip(CircleShape)
                    .background(colour?.let { Color(it) } ?: Color.Transparent)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
        },
        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
        modifier = Modifier.width(150.dp),
    )
}

@Composable
private fun AccentSwatch(option: AccentPreset, themeAccent: Color, customAccent: Color, selected: Boolean, choose: () -> Unit) {
    // The theme's own accent is shown as itself, since it is a real colour, and so is the listener's own;
    // only the artwork option has none.
    val colour = option.argb?.let { Color(it) }
        ?: themeAccent.takeIf { option == AccentPreset.THEME }
        ?: customAccent.takeIf { option == AccentPreset.CUSTOM }
    Surface(
        onClick = choose,
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(
            2.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.size(40.dp),
    ) {
        Box(Modifier.padding(5.dp), contentAlignment = Alignment.Center) {
            if (colour != null) {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(colour))
                // A dropper on the listener's own, which is the one swatch that opens something.
                if (option == AccentPreset.CUSTOM) {
                    Icon(
                        Icons.Default.Colorize,
                        t("Your own colour"),
                        Modifier.size(14.dp),
                        // Written on the colour as anything on an accent is, so a pale one of your own has a
                        // dark dropper on it and a white one is not a white circle.
                        tint = colour.onAccent(),
                    )
                }
            } else {
                // The artwork option shows a spectrum rather than a single colour, since it has none of its own.
                Box(
                    Modifier.fillMaxSize().clip(CircleShape).background(
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFFFF6EC7), Color(0xFFFF9757), Color(0xFF5FE3B0),
                                Color(0xFF5AB2FF), Color(0xFFB47CFF), Color(0xFFFF6EC7),
                            ),
                        ),
                    ),
                )
            }
        }
    }
}

@Composable
internal fun ProgressStyleOption(option: ProgressBarStyle, selected: Boolean, choose: () -> Unit) {
    // A live bar at a plausible position, so each option shows exactly what it will be. Playing rather
    // than paused, because one of the styles is only itself while the music is running: a paused Wave
    // is a flat line, and previewing it as one would be advertising the wrong thing. With a song, made up,
    // so the bars have a shape and every handle is drawn; not seekable, so a click picks the style.
    val preview = remember {
        PlaybackState(
            track = SEEK_BAR_PREVIEW_SONG,
            status = PlaybackStatus.PLAYING,
            positionMs = 156_000,
            durationMs = 258_000,
        )
    }
    // An option button and its words, with the bar in a sample well beneath, under a Windows skin.
    if (skinned()) {
        PreviewedOption(option.displayName, option.description, selected, choose) {
            PlaybackProgressBar(preview, {}, Modifier.fillMaxWidth(), option, interactive = false)
        }
        return
    }
    Surface(
        onClick = choose,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .4f) else ink(.04f),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = .5f) else ink(.08f),
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected, onClick = choose)
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(option.displayName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(option.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(color = MaterialTheme.colorScheme.background.copy(alpha = .55f), shape = RoundedCornerShape(10.dp)) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                    PlaybackProgressBar(preview, {}, Modifier.fillMaxWidth(), option, interactive = false)
                }
            }
        }
    }
}

/** The song every seek bar in Settings is shown playing. Its key is what gives the bars their row. */
private val SEEK_BAR_PREVIEW_SONG = Track(
    provider = ProviderType.LOCAL,
    id = "seek-bar-preview",
    title = "Late night songs",
    artists = emptyList(),
    durationMs = 258_000,
    sourceUrl = "",
)

/**
 * Hosts SoundCloud's own sign-in page in embedded Chromium. SoundCloud has no OAuth to build against — app
 * registration has been closed for years — so signing in on their real page inside Noctorium is the closest thing
 * to a first-party login, and the session it produces serves both playback and liking.
 */
@Composable
private fun SoundCloudSignInWindow(state: AppState, close: () -> Unit) {
    var status by remember { mutableStateOf(t("Starting the embedded browser…")) }
    var component by remember { mutableStateOf<java.awt.Component?>(null) }
    var currentUrl by remember { mutableStateOf("") }
    var finishing by remember { mutableStateOf(false) }
    val session = remember { state.dataDirectory()?.let { EmbeddedBrowserSession(it.resolve("chromium")) } }

    DisposableEffect(session) { onDispose { session?.dispose() } }

    LaunchedEffect(session) {
        if (session == null) {
            status = t("Noctorium has nowhere to store the browser on this system.")
            return@LaunchedEffect
        }
        runCatching {
            session.start(
                url = SOUNDCLOUD_SIGN_IN,
                onProgress = { progress -> status = t("Preparing Chromium — {0}", progress) },
                onPageLoaded = { url -> currentUrl = url },
            )
        }.onSuccess { ui ->
            component = ui
            // As with Google: the store outlives the application, so a dead session still in it is enough
            // for SoundCloud to skip the form and return to the signed-in page, leaving the same dead
            // cookies to be harvested again. Clearing turns the button back into a login.
            if (session.clearCookies(SOUNDCLOUD_SESSION_URLS)) {
                session.navigate(SOUNDCLOUD_SIGN_IN)
            }
            status = t("Sign in to SoundCloud below. Noctorium picks the session up on its own.")
        }.onFailure { error ->
            status = t("Could not start the embedded browser: {0}", error.message?.take(180))
        }
    }

    // Cookies are read from a coroutine rather than inside a Chromium callback, which keeps the browser's own
    // threads free and avoids waiting on it from inside its own event.
    LaunchedEffect(component) {
        val live = session ?: return@LaunchedEffect
        if (component == null) return@LaunchedEffect
        // A token already found to be dead. Kept so the same one is not tested repeatedly: each test is a
        // real request, and a stale store returns the same value every couple of seconds.
        var rejected: String? = null
        while (true) {
            delay(2_500)
            val cookies = runCatching { live.harvestCookies("https://soundcloud.com") }.getOrDefault(emptyList())
            if (!isSoundCloudSignedIn(cookies)) continue

            val token = cookies.firstOrNull { it.name == "oauth_token" }?.value
            if (token != null && token == rejected) continue

            finishing = true
            status = t("Checking the session with SoundCloud…")
            val destination = state.dataDirectory()?.resolve("soundcloud.cookies") ?: return@LaunchedEffect
            // Beside the real file, not over it: see the YouTube window for why.
            val candidate = runCatching {
                writeCookieFile(cookies, destination.resolveSibling("soundcloud.cookies.checking"))
            }.getOrNull()
            if (candidate == null) {
                status = t("Signed in, but the session could not be written to disk.")
                finishing = false
                continue
            }

            // Present is not the same as accepted; one real request is what tells them apart.
            if (!state.sessionIsAccepted(ProviderType.SOUNDCLOUD, candidate)) {
                runCatching { java.nio.file.Files.deleteIfExists(candidate) }
                rejected = token
                finishing = false
                status = t("That session has expired. Clearing it so SoundCloud asks you to sign in again…")
                live.clearCookies(SOUNDCLOUD_SESSION_URLS)
                live.navigate(SOUNDCLOUD_SIGN_IN)
                continue
            }
            val saved = runCatching { adoptCookieFile(candidate, destination) }.getOrNull()
            if (saved == null) {
                status = t("Signed in, but the session could not be saved.")
                finishing = false
                continue
            }

            status = t("Signed in — finding your profile…")
            // SoundCloud answers its own /you/ routes by moving to the real profile, so a short detour
            // through the signed-in browser names the account with no request of Noctorium's own.
            live.navigate(SOUNDCLOUD_OWN_LIKES)
            var permalink: String? = null
            repeat(8) {
                delay(1_000)
                permalink = permalinkFromBrowserUrl(live.currentUrl())
                if (permalink != null) return@repeat
            }
            state.completeSoundCloudSignIn(saved.toString(), token, permalink)
            close()
            return@LaunchedEffect
        }

    }

    DialogWindow(
        onCloseRequest = close,
        state = rememberDialogState(width = 980.dp, height = 760.dp),
        title = t("Sign in to SoundCloud"),
    ) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (finishing || component == null) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(status, fontSize = 12.sp)
                    if (currentUrl.isNotBlank()) {
                        Text(currentUrl, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton({
                    session?.clearCookies(SOUNDCLOUD_SESSION_URLS)
                    session?.navigate(SOUNDCLOUD_SIGN_IN)
                    status = t("Starting over. Sign in to SoundCloud below.")
                }) { Text(t("Start over")) }
                Spacer(Modifier.width(8.dp))
                Button(close) { Text(t("Done")) }
            }
            HorizontalDivider()
            component?.let { ui ->
                SwingPanel(background = Color.Black, factory = { ui }, modifier = Modifier.fillMaxSize())
            } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 520.dp)) {
                    Text(t("Getting the browser ready"), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t("Chromium ships with Noctorium, so nothing is being downloaded — it is unpacked once on this computer and every sign-in after this opens straight away."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

/**
 * Signs in to YouTube Music on Google's own page inside Noctorium.
 *
 * Sign-in starts at the accounts page and finishes on the music site, because the cookies that authorise the
 * API belong to that domain rather than to the accounts one.
 */
@Composable
private fun YouTubeSignInWindow(state: AppState, close: () -> Unit) {
    var status by remember { mutableStateOf(t("Starting the embedded browser…")) }
    var component by remember { mutableStateOf<java.awt.Component?>(null) }
    var currentUrl by remember { mutableStateOf("") }
    var finishing by remember { mutableStateOf(false) }
    val session = remember { state.dataDirectory()?.let { EmbeddedBrowserSession(it.resolve("chromium")) } }

    DisposableEffect(session) { onDispose { session?.dispose() } }

    LaunchedEffect(session) {
        if (session == null) {
            status = t("Noctorium has nowhere to store the browser on this system.")
            return@LaunchedEffect
        }
        runCatching {
            session.start(
                url = YOUTUBE_SIGN_IN,
                onProgress = { progress -> status = t("Preparing Chromium — {0}", progress) },
                onPageLoaded = { url -> currentUrl = url },
            )
        }.onSuccess { ui ->
            component = ui
            // The store is on disk and outlives the application, so pressing sign-in while a dead session
            // is still in it sends Google a session it recognises: it skips the form, returns to the
            // signed-in page, and the same dead cookies get harvested again. Clearing turns the button
            // back into a login. Done after the browser exists, because there is no cookie manager before.
            if (session.clearCookies(YOUTUBE_SESSION_URLS)) {
                session.navigate(YOUTUBE_SIGN_IN)
            }
            status = t("Sign in with Google below. Noctorium picks the session up on its own.")
        }.onFailure { error ->
            status = t("Could not start the embedded browser: {0}", error.message?.take(180))
        }
    }

    LaunchedEffect(component) {
        val live = session ?: return@LaunchedEffect
        if (component == null) return@LaunchedEffect
        var visitedMusic = false
        // The signing cookie of a session already found to be dead. Kept so the same one is not tested
        // over and over: each test is a real request, and a stale store hands back the same value every
        // couple of seconds. Once a person actually signs in the value changes, and that is the signal.
        var rejected: String? = null
        while (true) {
            delay(2_500)
            val cookies = runCatching { live.harvestCookies(YOUTUBE_MUSIC_HOME) }.getOrDefault(emptyList())
            if (!isYouTubeSignedIn(cookies)) {
                // The signing cookie is set for the music site once it has been visited, so go there after
                // the accounts page has done its part.
                if (!visitedMusic && live.currentUrl()?.contains("accounts.google.com") == false) {
                    visitedMusic = true
                    live.navigate(YOUTUBE_MUSIC_HOME)
                }
                continue
            }
            val signature = cookies.firstOrNull { it.name == "SAPISID" || it.name == "__Secure-3PAPISID" }?.value
            if (signature != null && signature == rejected) continue

            finishing = true
            status = t("Checking the session with YouTube…")
            val destination = state.dataDirectory()?.resolve("youtube.cookies") ?: return@LaunchedEffect
            // Written beside the real file and only moved over it once the provider has accepted it. The
            // check needs a file to point at, and writing that file over the working session first would
            // destroy a good one every time an old cookie turned out to be dead.
            // Google's own cookies as well as YouTube's: they are what renews the YouTube ones once those go
            // stale, and without them a stale session could only be signed in again. See YOUTUBE_HARVEST_URLS.
            val google = runCatching { live.harvestCookies(YOUTUBE_HARVEST_URLS.last()) }.getOrDefault(emptyList())
            val candidate = runCatching {
                writeCookieFile(mergeCookies(cookies, google), destination.resolveSibling("youtube.cookies.checking"))
            }.getOrNull()
            if (candidate == null) {
                status = t("Signed in, but the session could not be written to disk.")
                finishing = false
                continue
            }

            // A cookie being present is not a session. One real request tells the two apart, and without
            // it a dead session is saved, reported as success, and refused by everything afterwards.
            if (state.sessionIsAccepted(ProviderType.YOUTUBE_MUSIC, candidate)) {
                status = t("Signed in — saving the session…")
                val saved = runCatching { adoptCookieFile(candidate, destination) }.getOrNull()
                if (saved == null) {
                    status = t("Signed in, but the session could not be saved.")
                    finishing = false
                    continue
                }
                state.completeYouTubeSignIn(saved.toString(), live.userAgent())
                // The browser's copy goes once Noctorium has its own, as SimpMusic does it. Two holders of
                // one session is how a copy dies: whichever renews the cookies turns the other's into
                // yesterday's, and the browser would be renewing them every time it touched Google.
                live.clearCookies(YOUTUBE_SESSION_URLS)
                close()
                return@LaunchedEffect
            }
            runCatching { java.nio.file.Files.deleteIfExists(candidate) }


            // Present but not accepted: the store is holding an old session, and Google will keep skipping
            // the login form while it is there. Clearing it is what turns this window back into a login.
            rejected = signature
            finishing = false
            status = t("That session has expired. Clearing it so Google asks you to sign in again…")
            live.clearCookies(YOUTUBE_SESSION_URLS)
            live.navigate(YOUTUBE_SIGN_IN)
            visitedMusic = false
        }
    }


    DialogWindow(
        onCloseRequest = close,
        state = rememberDialogState(width = 1000.dp, height = 780.dp),
        title = t("Sign in to YouTube Music"),
    ) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (finishing || component == null) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(status, fontSize = 12.sp)
                    if (currentUrl.isNotBlank()) {
                        Text(
                            currentUrl,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // Signing out at Google's end as well, for when it has decided you are still signed in
                // and there is no form to type into.
                OutlinedButton({
                    session?.clearCookies(YOUTUBE_SESSION_URLS)
                    session?.navigate(YOUTUBE_SIGN_IN)
                    status = t("Starting over. Sign in with Google below.")
                }) { Text(t("Start over")) }
                Spacer(Modifier.width(8.dp))
                OutlinedButton({ session?.navigate(YOUTUBE_MUSIC_HOME) }) { Text(t("Go to YouTube Music")) }
                Spacer(Modifier.width(8.dp))
                // Named for what it does rather than Cancel, which after a successful sign-in reads as
                // though it would undo one.
                Button(close) { Text(t("Done")) }
            }
            HorizontalDivider()
            component?.let { ui ->
                SwingPanel(background = Color.Black, factory = { ui }, modifier = Modifier.fillMaxSize())
            } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    t("Chromium ships with Noctorium and is unpacked once on this computer."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

/** YouTube Music through a signed-in browser session, the same arrangement SoundCloud uses. */
@Composable
internal fun YouTubeAccountPanel(settings: SettingsState, state: AppState) {
    val likes by state.likes.collectAsState()
    val source = settings.preferences.youtubeCookies
    var signInOpen by remember { mutableStateOf(false) }
    var phoneOpen by remember { mutableStateOf(false) }
    var pasteOpen by remember { mutableStateOf(false) }
    if (signInOpen) YouTubeSignInWindow(state) { signInOpen = false }
    if (phoneOpen) PhoneSignInDialog(state) { phoneOpen = false }
    if (pasteOpen) PasteCookiesDialog(state) { pasteOpen = false }
    // The channels are read as soon as there is a session to read them with, so the account and its
    // pictures are simply there rather than behind a button.
    LaunchedEffect(likes.youTubeReady) {
        if (likes.youTubeReady && likes.youTubeChannels.isEmpty()) state.loadYouTubeChannels()
    }

    Column(Modifier.fillMaxSize().scrollingPage().padding(bottom = chromeBottom()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsPanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PlayCircle, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (likes.youTubeReady) t("Signed in to YouTube Music") else t("Sign in to YouTube Music"),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        t("Signs in on Google's own page inside Noctorium. Your playlists and likes then work through the same interface the YouTube Music site uses, with no Google Cloud project involved."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            AccountStatusRow(settings.youtubeAccount)
            Spacer(Modifier.height(15.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ signInOpen = true }) {
                    Icon(Icons.Default.Login, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(if (source.isConfigured) t("Sign in again") else t("Sign in to YouTube Music"))
                }
                // The way SimpMusic signs its desktop in: on the phone, where the account usually already is.
                OutlinedButton({ phoneOpen = true }) {
                    Icon(Icons.Default.PhoneAndroid, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(t("Sign in with your phone"))
                }
                OutlinedButton({ pasteOpen = true }) { Text(t("Paste cookies")) }
                if (source.isConfigured) {
                    OutlinedButton(state::checkYouTubeSignIn) { Text(t("Check now")) }
                    OutlinedButton({ state.disconnectAccount(ProviderType.YOUTUBE_MUSIC) }) { Text(t("Disconnect")) }
                }
            }
            likes.message?.let { message ->
                Spacer(Modifier.height(12.dp))
                Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = .6f), shape = RoundedCornerShape(10.dp)) {
                    Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                        SelectionContainer(Modifier.weight(1f)) { Text(message, fontSize = 11.sp) }
                        IconButton(state::clearLikeMessage, Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, t("Dismiss"), Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        if (likes.youTubeReady) {
            SettingsPanelCard {
                CardHeading(Icons.Default.SwitchAccount, t("Account and channel"))
                Spacer(Modifier.height(7.dp))
                Text(
                    t("Every Google account signed in to this session, and every channel each one owns. Whichever is chosen is the one Noctorium acts as: its likes, its playlists, its history."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(11.dp))
                if (likes.youTubeChannels.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(7.dp))
                        Text(settings.preferences.youtubeChannelName.ifBlank { t("Default channel") }, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    YouTubeChannelChooser(likes.youTubeChannels, settings, state)
                }
                Spacer(Modifier.height(11.dp))
                OutlinedButton(state::loadYouTubeChannels) {
                    Icon(Icons.Default.Refresh, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(if (likes.youTubeChannels.isEmpty()) t("Find my channels") else t("Refresh"))
                }
            }
            SettingsPanelCard { YouTubeHistorySetting(settings, state) }
        }

        SettingsPanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp)); Text(t("What signing in covers"), fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(9.dp))
            AccountFact(t("Your playlists and liked songs, read and written the way the YouTube Music site does."))
            AccountFact(t("Liking a YouTube track in Noctorium marks it liked on your account."))
            AccountFact(t("Following an artist of a YouTube Music song follows them on YouTube Music."))
            AccountFact(t("What you play here can go into your YouTube Music history, as it would playing it there."))
            AccountFact(t("Your library and playlists come from this session; playback itself resolves without it."))
            AccountFact(t("Your password goes to Google's page, never to Noctorium, and only the session is kept."))
            AccountFact(t("Noctorium checks every few hours that the session still works, renews it if it has gone stale, and says so if it cannot."))
        }
    }
}

@Composable
internal fun AccountConnectionPanel(
    provider: ProviderType,
    source: CookieSource,
    connection: AccountConnectionState,
    state: AppState,
    savedSoundCloudUsername: String = "",
) {
    var soundCloudUsername by remember(savedSoundCloudUsername) { mutableStateOf(savedSoundCloudUsername) }
    var useCookieFile by remember(source) { mutableStateOf(source.usesCookieFile) }
    var selectedBrowser by remember(source) { mutableStateOf(source.browser ?: BrowserSession.FIREFOX) }
    var profile by remember(source) { mutableStateOf(source.profile) }
    var container by remember(source) { mutableStateOf(source.container) }
    var cookieFile by remember(source) { mutableStateOf(source.cookieFile) }
    var showAdvanced by remember(source) { mutableStateOf(source.profile.isNotBlank() || source.container.isNotBlank()) }
    var browserMenuOpen by remember { mutableStateOf(false) }

    val checking = connection.status == AccountConnectionStatus.CHECKING
    val draft = if (useCookieFile) {
        CookieSource.ofFile(cookieFile)
    } else {
        CookieSource.ofBrowser(selectedBrowser, profile, container)
    }

    Column(Modifier.fillMaxSize().scrollingPage().padding(bottom = chromeBottom()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsPanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (provider == ProviderType.SOUNDCLOUD) Icons.Default.Cloud else Icons.Default.PlayCircle,
                    null,
                    Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        if (source.isConfigured) t("Signed in through {0}", source.describe()) else t("Public mode"),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        t("Noctorium reuses an account you are already signed into. Only the location of the cookies is saved — never the cookies themselves."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            AccountStatusRow(connection)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button({ state.connectAccount(provider, draft) }, enabled = !checking && draft.isConfigured) {
                    if (checking) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Link, null)
                    }
                    Spacer(Modifier.width(7.dp))
                    Text(if (checking) t("Checking…") else if (source.isConfigured) t("Save and check") else t("Connect and check"))
                }
                if (source.isConfigured) {
                    OutlinedButton({ state.verifyAccount(provider) }, enabled = !checking) {
                        Icon(Icons.Default.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text(t("Check again"))
                    }
                    OutlinedButton({ state.disconnectAccount(provider) }, enabled = !checking) { Text(t("Disconnect")) }
                }
            }
        }

        if (provider == ProviderType.SOUNDCLOUD) {
            val likes by state.likes.collectAsState()
            var signInOpen by remember { mutableStateOf(false) }
            if (signInOpen) SoundCloudSignInWindow(state) { signInOpen = false }

            SettingsPanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Cloud, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(9.dp))
                    Text(t("Sign in to SoundCloud"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    t("Signs in on SoundCloud's own page inside Noctorium. SoundCloud issues no API credentials to new apps, so this is how a first-party login is done — one sign-in covers playback, your playlists and liking, with no browser cookie fiddling."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(13.dp))
                Button({ signInOpen = true }) {
                    Icon(Icons.Default.Login, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(if (source.usesCookieFile) t("Sign in again") else t("Sign in to SoundCloud"))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    t("Chromium is bundled with Noctorium, so the first sign-in unpacks it rather than downloading it. Your password goes to SoundCloud's page, never to Noctorium."),
                    color = MaterialTheme.colorScheme.tertiary,
                    fontSize = 11.sp,
                )
            }

            SettingsPanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (likes.soundCloudReady) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        null,
                        Modifier.size(20.dp),
                        tint = if (likes.soundCloudReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(t("Liking tracks on SoundCloud"), fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    if (likes.soundCloudReady) {
                        t("Connected. Hearts in Noctorium are written to your SoundCloud likes.")
                    } else {
                        t("Reading needs only cookies, but liking writes to your account, so Noctorium needs the session token from the browser you connected. It is stored encrypted for your Windows account and nothing else from the cookie jar is kept.")
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(13.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Button(state::connectSoundCloudLiking) {
                        Icon(Icons.Default.Lock, null, Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(if (likes.soundCloudReady) t("Refresh token") else t("Connect liking"))
                    }
                    if (likes.soundCloudReady) {
                        OutlinedButton(state::disconnectSoundCloudLiking) { Text(t("Disconnect")) }
                    }
                }
                likes.message?.let { message ->
                    Spacer(Modifier.height(11.dp))
                    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = .6f), shape = RoundedCornerShape(10.dp)) {
                        Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                            SelectionContainer(Modifier.weight(1f)) { Text(message, fontSize = 11.sp) }
                            IconButton(state::clearLikeMessage, Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, t("Dismiss"), Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            SettingsPanelCard {
                Text(t("Your SoundCloud profile name"), fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    t("SoundCloud finds your own playlists by profile name, and cookies do not reveal it. Copy the last part of your profile link — soundcloud.com/<name>."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(13.dp))
                OutlinedTextField(
                    soundCloudUsername,
                    { soundCloudUsername = it.take(80) },
                    label = { Text(t("Profile name")) },
                    placeholder = { Text("your-name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().tracksTyping(),
                )
                Spacer(Modifier.height(11.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Button(
                        { state.setSoundCloudUsername(soundCloudUsername) },
                        enabled = soundCloudUsername.isNotBlank(),
                    ) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(7.dp)); Text(t("Save profile name")) }
                    OutlinedButton({ state.detectSoundCloudProfile() }) {
                        Icon(Icons.Default.Search, null, Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(t("Detect from my session"))
                    }
                }
            }
        }

        SettingsPanelCard {
            Text(t("Where cookies come from"), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FilterChip(!useCookieFile, { useCookieFile = false }, { Text(t("Browser session")) })
                FilterChip(useCookieFile, { useCookieFile = true }, { Text(t("cookies.txt file")) })
            }
            Spacer(Modifier.height(16.dp))
            if (useCookieFile) {
                OutlinedTextField(
                    cookieFile,
                    { cookieFile = it.trim() },
                    label = { Text(t("Path to cookies.txt")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().tracksTyping(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton({ pickCookieFile()?.let { cookieFile = it } }) {
                    Icon(Icons.Default.FolderOpen, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text(t("Browse…"))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    t("Export the file with a cookies.txt browser extension while you are signed in. This is the option that works when a Chrome-based browser refuses to hand over its cookies."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            } else {
                Box {
                    OutlinedButton({ browserMenuOpen = true }, Modifier.widthIn(min = 280.dp)) {
                        Icon(Icons.Default.Language, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(selectedBrowser.displayName + if (selectedBrowser == BrowserSession.FIREFOX) t(" · recommended") else "")
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, null)
                    }
                    DropdownMenu(browserMenuOpen, { browserMenuOpen = false }) {
                        BrowserSession.entries.forEach { browser ->
                            DropdownMenuItem(
                                text = {
                                    Text(browser.displayName + if (browser == BrowserSession.FIREFOX) t(" · recommended") else "")
                                },
                                leadingIcon = { if (browser == selectedBrowser) Icon(Icons.Default.Check, null) },
                                onClick = { selectedBrowser = browser; browserMenuOpen = false },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (showAdvanced) {
                    OutlinedTextField(
                        profile,
                        { profile = it.take(120) },
                        label = { Text(t("Browser profile (optional)")) },
                        placeholder = { Text(if (selectedBrowser.chromium) t("Profile 2") else "default-release") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tracksTyping(),
                    )
                    if (!selectedBrowser.chromium) {
                        Spacer(Modifier.height(9.dp))
                        OutlinedTextField(
                            container,
                            { container = it.take(120) },
                            label = { Text(t("Firefox container (optional)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().tracksTyping(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t("Leave the profile empty to use the browser's default. Name it when the signed-in account lives in a second profile."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                } else {
                    TextButton({ showAdvanced = true }) { Text(t("Choose a specific profile or container")) }
                }
            }
        }

        SettingsPanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp)); Text(t("What to expect"), fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(9.dp))
            AccountFact(t("Firefox is the reliable choice — yt-dlp reads its cookie database directly."))
            AccountFact(
                t("Chrome, Edge, Brave, Opera and Vivaldi lock their cookie database while running, and on Windows Chrome 127 and later encrypt it in a way yt-dlp cannot read. Close the browser and try, then fall back to a cookies.txt file."),
            )
            AccountFact(
                if (provider == ProviderType.SOUNDCLOUD) {
                    t("SoundCloud has no cheap private page to load, so Noctorium confirms the cookies are read and accepted rather than naming your account.")
                } else {
                    t("Connecting loads your subscriptions feed, which only a signed-in account can see — that is how Noctorium knows the session is real.")
                },
            )
            AccountFact(t("Noctorium never asks for your password, and disconnecting removes the session immediately."))
        }
    }
}

@Composable
private fun AccountStatusRow(connection: AccountConnectionState) {
    val (icon, tint) = when (connection.status) {
        AccountConnectionStatus.CONNECTED -> Icons.Default.CheckCircle to MaterialTheme.colorScheme.primary
        AccountConnectionStatus.CHECKING -> Icons.Default.Sync to MaterialTheme.colorScheme.onSurfaceVariant
        AccountConnectionStatus.WARNING -> Icons.Default.Warning to MaterialTheme.colorScheme.tertiary
        AccountConnectionStatus.ERROR -> Icons.Default.ErrorOutline to MaterialTheme.colorScheme.error
        AccountConnectionStatus.DISCONNECTED -> Icons.Default.RadioButtonUnchecked to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = .55f), shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(13.dp)) {
            Icon(icon, null, Modifier.size(19.dp), tint = tint)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    connection.detail ?: t("Not connected — searches and playback use public access only."),
                    fontSize = 12.sp,
                )
                connection.hint?.let {
                    Spacer(Modifier.height(5.dp))
                    SelectionContainer { Text(it, color = MaterialTheme.colorScheme.tertiary, fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
internal fun AccountFact(text: String) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Spacer(Modifier.width(8.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

internal fun accountSummary(source: CookieSource, connection: AccountConnectionState): String = when {
    !source.isConfigured -> t("Public mode — connect a browser session")
    connection.status == AccountConnectionStatus.CHECKING -> t("Checking {0}…", source.describe())
    connection.status == AccountConnectionStatus.ERROR -> t("{0} — needs attention", source.describe())
    connection.status == AccountConnectionStatus.WARNING -> t("{0} — not confirmed", source.describe())
    else -> t("Using {0}", source.describe())
}

private fun pickCookieFile(): String? = chooseFile(t("Choose your exported cookies.txt"), "*.txt")?.absolutePath

/**
 * A file chosen in the system's own Open dialog, with [title] over it, or null when it was closed without one.
 *
 * The system's dialog rather than Swing's, so it is the one somebody knows on Windows, macOS and Linux alike. What it
 * offers is narrowed two ways, because the systems differ: Windows takes [pattern] -- "*.zip;*.json" -- in the name
 * box as its filter and ignores any other, while macOS and Linux leave the pattern be and offer only the files
 * [accepts] lets through, and every folder. Without [accepts] they offer everything, as the cookies' picker always has.
 */
internal fun chooseFile(title: String, pattern: String, accepts: ((String) -> Boolean)? = null): java.io.File? {
    val dialog = java.awt.FileDialog(null as java.awt.Frame?, title, java.awt.FileDialog.LOAD)
    dialog.file = pattern
    // A folder is always let through, so the dialog can still be walked into one.
    if (accepts != null) dialog.setFilenameFilter { folder, name -> java.io.File(folder, name).isDirectory || accepts(name) }
    dialog.isVisible = true
    val directory = dialog.directory ?: return null
    val name = dialog.file ?: return null
    return java.io.File(directory, name)
}

@Composable
internal fun ScrobblingSettingsPanel(settings: SettingsState, state: AppState) {
    var listenBrainzToken by remember { mutableStateOf("") }
    var lastFmApiKey by remember { mutableStateOf("") }
    var lastFmSharedSecret by remember { mutableStateOf("") }
    var useCustomLastFmApplication by remember { mutableStateOf(false) }
    val scrobbling = settings.scrobbling
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = chromePadding(bottom = 24.dp)) {
        if (scrobbling.lastEvent != null || scrobbling.scrobblesThisSession > 0) {
            item {
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .5f), shape = RoundedCornerShape(12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.GraphicEq, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp)); Column {
                            Text(
                                buildString {
                                    append(t("{0} scrobbled this session", scrobbling.scrobblesThisSession))
                                    if (scrobbling.pendingScrobbles > 0) append(t(" • {0} queued", scrobbling.pendingScrobbles))
                                },
                                fontWeight = FontWeight.SemiBold,
                            )
                            scrobbling.lastEvent?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp) }
                        }
                    }
                }
            }
        }
        item {
            SettingsPanelCard {
                ScrobbleServiceHeader("Last.fm", scrobbling.lastFm)
                Spacer(Modifier.height(8.dp))
                Text(t("Noctorium opens Last.fm in your browser for approval and finishes sign-in by itself once you allow it. Your Last.fm password is never entered into Noctorium."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Spacer(Modifier.height(15.dp))
                when (scrobbling.lastFm.status) {
                    ScrobbleConnectionStatus.CONNECTED -> OutlinedButton(state::disconnectLastFm) { Icon(Icons.Default.LinkOff, null); Spacer(Modifier.width(7.dp)); Text(t("Disconnect")) }
                    ScrobbleConnectionStatus.AWAITING_APPROVAL ->
                        ScrobblerWaiting(AudioscrobblerSite.LAST_FM, scrobbling.lastFm, state::finishLastFmLogin, state)
                    ScrobbleConnectionStatus.CONNECTING -> Button({}, enabled = false) { CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text(t("Connecting…")) }
                    else -> {
                        Button(state::beginLastFmLogin, enabled = scrobbling.lastFmConfigured) {
                            Icon(Icons.Default.OpenInBrowser, null); Spacer(Modifier.width(7.dp)); Text(t("Connect Last.fm"))
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!useCustomLastFmApplication) {
                            TextButton({ useCustomLastFmApplication = true }) { Text(t("Use my own Last.fm application keys")) }
                        } else {
                            OutlinedTextField(
                                lastFmApiKey,
                                { lastFmApiKey = it.trim().take(32) },
                                label = { Text(t("Last.fm API key")) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth().tracksTyping(),
                            )
                            Spacer(Modifier.height(9.dp))
                            OutlinedTextField(
                                lastFmSharedSecret,
                                { lastFmSharedSecret = it.trim().take(32) },
                                label = { Text(t("Last.fm shared secret")) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth().tracksTyping(),
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                Button(
                                    onClick = {
                                        val apiKey = lastFmApiKey
                                        val secret = lastFmSharedSecret
                                        lastFmApiKey = ""
                                        lastFmSharedSecret = ""
                                        useCustomLastFmApplication = false
                                        state.configureLastFmApplication(apiKey, secret)
                                    },
                                    enabled = lastFmApiKey.length == 32 && lastFmSharedSecret.length == 32,
                                ) { Icon(Icons.Default.Lock, null); Spacer(Modifier.width(7.dp)); Text(t("Save securely")) }
                                TextButton({ state.openExternalUrl("https://www.last.fm/api/account/create") }) { Text(t("Create credentials")) }
                                TextButton({ lastFmApiKey = ""; lastFmSharedSecret = ""; useCustomLastFmApplication = false }) { Text(t("Cancel")) }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(t("Optional — Noctorium already ships with application credentials. These only replace which application Last.fm sees; account approval still happens in your browser."), color = MaterialTheme.colorScheme.tertiary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        item {
            SettingsPanelCard {
                ScrobbleServiceHeader("Libre.fm", scrobbling.libreFm)
                Spacer(Modifier.height(8.dp))
                Text(
                    t("Libre.fm, the free scrobbling service. Noctorium opens it in your browser for approval, as it does Last.fm, and finishes sign-in by itself once you allow it. Your Libre.fm password is never entered into Noctorium."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(15.dp))
                when (scrobbling.libreFm.status) {
                    ScrobbleConnectionStatus.CONNECTED -> OutlinedButton(state::disconnectLibreFm) { Icon(Icons.Default.LinkOff, null); Spacer(Modifier.width(7.dp)); Text(t("Disconnect")) }
                    ScrobbleConnectionStatus.AWAITING_APPROVAL ->
                        ScrobblerWaiting(AudioscrobblerSite.LIBRE_FM, scrobbling.libreFm, state::finishLibreFmLogin, state)
                    ScrobbleConnectionStatus.CONNECTING -> Button({}, enabled = false) { CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text(t("Connecting…")) }
                    else -> Button(state::beginLibreFmLogin) {
                        Icon(Icons.Default.OpenInBrowser, null); Spacer(Modifier.width(7.dp)); Text(t("Connect Libre.fm"))
                    }
                }
            }
        }
        item {
            SettingsPanelCard {
                ScrobbleServiceHeader("ListenBrainz", scrobbling.listenBrainz)
                Spacer(Modifier.height(8.dp))
                Text(t("Paste the user token from your ListenBrainz settings. It is encrypted for your account on this computer before being saved."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                if (scrobbling.listenBrainz.status == ScrobbleConnectionStatus.CONNECTED) {
                    OutlinedButton(state::disconnectListenBrainz) { Icon(Icons.Default.LinkOff, null); Spacer(Modifier.width(7.dp)); Text(t("Disconnect")) }
                } else {
                    OutlinedTextField(
                        listenBrainzToken,
                        { listenBrainzToken = it.take(200) },
                        label = { Text(t("ListenBrainz user token")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().tracksTyping(),
                    )
                    Spacer(Modifier.height(11.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Button(
                            onClick = { val token = listenBrainzToken; listenBrainzToken = ""; state.connectListenBrainz(token) },
                            enabled = listenBrainzToken.isNotBlank() && scrobbling.listenBrainz.status != ScrobbleConnectionStatus.CONNECTING,
                        ) { Icon(Icons.Default.Link, null); Spacer(Modifier.width(7.dp)); Text(t("Validate and connect")) }
                        TextButton({ state.openExternalUrl("https://listenbrainz.org/settings/") }) { Text(t("Get token")) }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp)); Text(t("Tracks count after half their duration or 4 minutes, whichever comes first. Tracks 30 seconds or shorter are ignored."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        }
    }
}

/**
 * A sign-in to [site] waiting for Noctorium to be allowed: the page it is allowed on, as words that can be selected,
 * and the ways to it -- open it again, or copy it into a browser when none opened, as on Linux one did not -- with the
 * button for having allowed it. Allowing it in any browser finishes the sign-in here by itself.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScrobblerWaiting(site: AudioscrobblerSite, service: ScrobbleServiceState, finish: () -> Unit, state: AppState) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text(t("Waiting for you to allow Noctorium on {0}…", site.displayName), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        service.approvalUrl?.let { page ->
            Spacer(Modifier.height(8.dp))
            SelectionContainer {
                Text(page, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .8f), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(finish) { Icon(Icons.Default.Check, null); Spacer(Modifier.width(7.dp)); Text(t("I approved Noctorium")) }
            service.approvalUrl?.let { page ->
                OutlinedButton({ state.copyScrobblerSignInLink(site) }) { Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(7.dp)); Text(t("Copy link")) }
                OutlinedButton({ state.openExternalUrl(page) }) { Icon(Icons.Default.OpenInBrowser, null); Spacer(Modifier.width(7.dp)); Text(t("Open again")) }
            }
        }
    }
}

@Composable
private fun ScrobbleServiceHeader(name: String, service: ScrobbleServiceState) {
    val color = when (service.status) {
        ScrobbleConnectionStatus.CONNECTED -> MaterialTheme.colorScheme.primary
        ScrobbleConnectionStatus.ERROR -> MaterialTheme.colorScheme.error
        ScrobbleConnectionStatus.AWAITING_APPROVAL -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            when (service.status) {
                ScrobbleConnectionStatus.CONNECTED -> Icons.Default.CheckCircle
                ScrobbleConnectionStatus.ERROR -> Icons.Default.ErrorOutline
                ScrobbleConnectionStatus.AWAITING_APPROVAL -> Icons.Default.OpenInBrowser
                else -> Icons.Default.Radio
            },
            null,
            tint = color,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(
                service.username ?: service.message ?: t(service.status.name.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase)),
                color = color,
                fontSize = 11.sp,
            )
        }
    }
}

internal val LYRICS_IN_LATIN: String get() = t("Lyrics in Latin letters too")

@Composable
internal fun LyricsSettingsPanel(preferences: NoctoriumPreferences, state: AppState) {
    val providers = listOf(
        "LRCLIB" to true,
        "Better Lyrics" to true,
        "Karalyr" to true,
        "SyncLRC" to true,
        "lyrics.ovh" to true,
        "Musixmatch" to !System.getenv("NOCTORIUM_MUSIXMATCH_API_KEY").isNullOrBlank(),
        "Happi" to !System.getenv("NOCTORIUM_HAPPI_API_KEY").isNullOrBlank(),
        "Genius" to true,
    )
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = chromePadding()) {
        item {
            SettingsPanelCard {
                ToggleRow(
                    LYRICS_IN_LATIN,
                    t("Under each line in another script, how it sounds. The lines are sent to Noctorium's server, which keeps nothing. Readings of Japanese can be wrong now and then."),
                    preferences.lyricsInLatin, change = state::setLyricsInLatin,
                )
            }
        }
        item {
            SettingsPanelCard {
                // The same choice as picking a source above the lyrics themselves, which is where it is
                // usually made; this is where it can be seen and put back.
                ChoiceRow(
                    t("Open lyrics on"),
                    listOf<LyricsProviderId?>(null) + LyricsProviderId.entries,
                    preferences.lyricsProvider,
                    { it?.displayName ?: t("The best answer") },
                    { choice -> if (choice == null) state.clearPreferredLyricsProvider() else state.selectLyricsProvider(choice) },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    t("Every source is still asked. A song your choice has nothing for opens on the best of the others."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        item {
            SettingsPanelCard {
                // The close match is looked for either way; this is only the note that says so.
                ToggleRow(
                    CLOSE_MATCH_WARNING,
                    t("When a song has no lyrics under its own name -- uploaded by somebody else, or \"slowed + reverb\" -- the closest song that has some is shown, with a small note that they may not be right. Off hides the note."),
                    preferences.lyricsCloseMatchWarning,
                    change = state::setLyricsCloseMatchWarning,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        item { Text(t("Core providers work without an account. Optional commercial sources show whether their API key is available."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp); Spacer(Modifier.height(8.dp)) }
        items(providers, key = { it.first }) { (name, ready) ->
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .42f), shape = RoundedCornerShape(11.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (ready) Icons.Default.CheckCircle else Icons.Default.Key, null, tint = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(11.dp)); Text(name, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                    Text(if (ready) t("Ready") else t("API key needed"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
        }
    }
}

/** What the startup tile says: how Noctorium starts, and what closing it does. */
@Composable
internal fun startupSubtitle(preferences: NoctoriumPreferences): String {
    val mode = remember { LaunchAtLogin.system.mode() }
    val closing = if (preferences.desktop.closeToTray && DesktopTray.supported) t("Closes to the tray") else t("Closing quits")
    val starting = when (mode) {
        StartupMode.OFF -> null
        StartupMode.WINDOW -> t("Starts with {0}", computerName())
        StartupMode.TRAY -> t("Starts in the tray")
    }
    return listOfNotNull(starting, closing).joinToString(" · ")
}

/** Windows by name, where it is Windows; the Mac, on a Mac; anything else is the computer. */
internal fun computerName(): String {
    val os = System.getProperty("os.name").orEmpty()
    return when {
        os.startsWith("Windows", ignoreCase = true) -> "Windows"
        os.startsWith("Mac", ignoreCase = true) -> t("your Mac")
        else -> t("the computer")
    }
}

/**
 * What the close button does, and whether Noctorium starts with the computer.
 *
 * The start is read back from the operating system after every change rather than assumed, because that is
 * where it lives -- the listener can switch it off in Task Manager just as well as here -- and a page that
 * said "on" about an entry Windows refused to write would be the worst of both.
 */
@Composable
internal fun StartupSettingsPanel(preferences: NoctoriumPreferences, state: AppState) {
    val startup = LaunchAtLogin.system
    var mode by remember { mutableStateOf(startup.mode()) }
    var refused by remember { mutableStateOf(false) }
    val trayAvailable = DesktopTray.supported

    Column(
        Modifier.fillMaxSize().scrollingPage().padding(bottom = chromeBottom()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (SeeThroughWindow.canDrawFrame) {
            SettingsPanelCard {
                ToggleRow(
                    t("Noctorium's own title bar"),
                    t("A clean bar in the theme's colours, in place of the one your desktop puts on windows. Off gives you your desktop's back. The Glass theme always draws its own."),
                    !preferences.desktop.systemTitleBar,
                ) { own -> state.updateDesktop { copy(systemTitleBar = !own) } }
            }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.Close, t("Closing the window"))
            Spacer(Modifier.height(12.dp))
            ChoiceRow(
                t("When you close Noctorium"),
                listOf(false, true),
                preferences.desktop.closeToTray && trayAvailable,
                { toTray -> if (toTray) t("Keep playing in the tray") else t("Quit") },
                { toTray -> if (trayAvailable) state.updateDesktop { copy(closeToTray = toTray) } },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    !trayAvailable ->
                        t("This desktop has no system tray to wait in, so closing always quits. The music would otherwise go on with nothing on screen to stop it.")
                    preferences.desktop.closeToTray ->
                        t("The music carries on and Noctorium waits in the tray. Click its icon to open the window again, or right-click it for the controls and Quit.")
                    else -> t("Closing the window stops the music and quits Noctorium.")
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.NotificationsActive, t("Announcing tracks"))
            Spacer(Modifier.height(12.dp))
            ToggleRow(
                t("Say what is playing when a song starts"),
                if (trayAvailable) {
                    t("A small note from the tray with the title and the artist. Not while you are looking at Noctorium, and not for the same song twice in a row. The note comes from Noctorium's icon, so the icon stays in the tray while this is on.")
                } else {
                    t("This desktop has no system tray for the note to come from.")
                },
                preferences.desktop.announceTracks && trayAvailable,
                enabled = trayAvailable,
            ) { on -> state.updateDesktop { copy(announceTracks = on) } }
            Spacer(Modifier.height(12.dp))
            ToggleRow(
                t("Say when an artist you follow has something new"),
                if (trayAvailable) t("A small note from the tray with the song or album. It is on Home either way.")
                else t("This desktop has no system tray for the note to come from."),
                preferences.announceReleases && trayAvailable,
                enabled = trayAvailable,
                change = state::setAnnounceReleases,
            )
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.PowerSettingsNew, t("Start with {0}", computerName()))
            Spacer(Modifier.height(12.dp))
            if (startup.available) {
                ChoiceRow(
                    t("When you sign in"),
                    StartupMode.entries,
                    mode,
                    { it.displayName },
                    { choice ->
                        refused = !startup.set(choice)
                        mode = startup.mode()
                    },
                )
                Spacer(Modifier.height(8.dp))
                Text(mode.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                if (mode == StartupMode.TRAY && !trayAvailable) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        t("With no tray on this desktop it opens minimised instead, so it can still be found."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
                if (refused) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        t("That could not be changed. Your computer's own startup settings may be managed by somebody else."),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.sp,
                    )
                }
            } else {
                Text(
                    t("Only an installed Noctorium can start with {0}. This one is running from its source, and would not be there to start next time.", computerName()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
        }

        StartPageCard(preferences, state)
    }
}

@Composable
internal fun DiscordSettingsPanel(preferences: NoctoriumPreferences, state: AppState) {
    val discord = preferences.discord
    val status by state.discordStatus.collectAsState()
    var applicationId by remember(discord.applicationId) { mutableStateOf(discord.applicationId) }

    Column(Modifier.fillMaxSize().scrollingPage().padding(bottom = chromeBottom()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsPanelCard {
            SettingAnchor(t("Show listening activity")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SportsEsports, null, Modifier.size(38.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t("Show listening activity"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            t("Publishes the current track to your Discord profile over the local client. Nothing leaves this computer except what you see below."),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                    Switch(discord.enabled, state::setDiscordPresence)
                }
            }
            Spacer(Modifier.height(14.dp))
            DiscordCardPreview(status.preview, discord)
            status.lastMessage?.let { message ->
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (status.connected) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                        null,
                        Modifier.size(15.dp),
                        tint = if (status.connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(message, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.Badge, t("Discord application"))
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(7.dp))
                Text(
                    if (discord.usesOwnApplication) {
                        t("Using your application · {0}", discord.applicationId)
                    } else {
                        t("Using the application Noctorium ships with · {0}", discord.resolvedApplicationId())
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                t("Discord shows this application's name above the card. Noctorium already has one, so nothing is needed here — set an id only to appear as a different application, or to upload your own named images under its Rich Presence assets."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                applicationId,
                { applicationId = it.filter(Char::isDigit).take(25) },
                label = { Text(t("Application ID (optional)")) },
                placeholder = { Text(t("Leave empty to use Noctorium's own")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().tracksTyping(),
            )
            Spacer(Modifier.height(11.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Button(
                    { state.updateDiscord { it.copy(applicationId = applicationId) } },
                    enabled = applicationId != discord.applicationId,
                ) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(7.dp)); Text(t("Save id")) }
                OutlinedButton(state::testDiscordConnection) { Text(t("Test connection")) }
                if (discord.usesOwnApplication) {
                    TextButton({ applicationId = ""; state.updateDiscord { it.copy(applicationId = "") } }) {
                        Text(t("Use Noctorium's"))
                    }
                }
                TextButton({ state.openExternalUrl("https://discord.com/developers/applications") }) {
                    Text(t("Developer portal"))
                }
            }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.TextFields, t("What the card says"))
            Spacer(Modifier.height(7.dp))
            Text(
                t("Each line is a template. Use {title}, {artist}, {album}, {provider}, {duration} and {position}; anything with no value disappears cleanly."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(13.dp))
            TemplateField(t("First line"), discord.detailsTemplate) { value ->
                state.updateDiscord { it.copy(detailsTemplate = value) }
            }
            Spacer(Modifier.height(9.dp))
            TemplateField(t("Second line"), discord.stateTemplate) { value ->
                state.updateDiscord { it.copy(stateTemplate = value) }
            }
            Spacer(Modifier.height(9.dp))
            TemplateField(t("Cover tooltip"), discord.largeTextTemplate) { value ->
                state.updateDiscord { it.copy(largeTextTemplate = value) }
            }
            Spacer(Modifier.height(9.dp))
            TemplateField(t("Small icon tooltip"), discord.smallTextTemplate) { value ->
                state.updateDiscord { it.copy(smallTextTemplate = value) }
            }
            Spacer(Modifier.height(16.dp))
            ChoiceRow(
                t("Verb"),
                PresenceActivityKind.entries,
                discord.activityKind,
                { it.displayName },
                { kind -> state.updateDiscord { it.copy(activityKind = kind) } },
            )
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.Image, t("Images and clock"))
            Spacer(Modifier.height(12.dp))
            ChoiceRow(
                t("Large image"),
                PresenceArtwork.entries,
                discord.artwork,
                { it.displayName },
                { artwork -> state.updateDiscord { it.copy(artwork = artwork) } },
            )
            if (discord.artwork == PresenceArtwork.ASSET) {
                Spacer(Modifier.height(10.dp))
                TemplateField(t("Asset name"), discord.artworkAssetKey) { value ->
                    state.updateDiscord { it.copy(artworkAssetKey = value) }
                }
            }
            Spacer(Modifier.height(10.dp))
            TemplateField(t("Small icon asset (optional)"), discord.smallImageAssetKey) { value ->
                state.updateDiscord { it.copy(smallImageAssetKey = value) }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                t("Leave the small icon empty to use the service name — youtube_music, youtube or soundcloud — as the asset name."),
                color = MaterialTheme.colorScheme.tertiary,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(16.dp))
            ChoiceRow(
                t("Clock"),
                PresenceTimestamps.entries,
                discord.timestamps,
                { it.displayName },
                { stamps -> state.updateDiscord { it.copy(timestamps = stamps) } },
            )
            Spacer(Modifier.height(6.dp))
            Text(discord.timestamps.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.SmartButton, t("Buttons"))
            Spacer(Modifier.height(7.dp))
            Text(
                t("Discord allows two. A button needs both a label and a link, and {url} is the track's page."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(13.dp))
            PresenceButtonFields(t("First button"), discord.firstButton) { button ->
                state.updateDiscord { it.copy(firstButton = button) }
            }
            Spacer(Modifier.height(14.dp))
            PresenceButtonFields(t("Second button"), discord.secondButton) { button ->
                state.updateDiscord { it.copy(secondButton = button) }
            }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.Security, t("While paused, and privacy"))
            Spacer(Modifier.height(12.dp))
            ChoiceRow(
                t("When playback pauses"),
                PausedBehaviour.entries,
                discord.paused,
                { it.displayName },
                { behaviour -> state.updateDiscord { it.copy(paused = behaviour) } },
            )
            Spacer(Modifier.height(6.dp))
            Text(discord.paused.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            if (discord.paused == PausedBehaviour.SHOW_PAUSED) {
                Spacer(Modifier.height(10.dp))
                TemplateField(t("Paused suffix"), discord.pausedSuffix) { value ->
                    state.updateDiscord { it.copy(pausedSuffix = value) }
                }
            }
            Spacer(Modifier.height(16.dp))
            ToggleRow(
                t("Hide what I am listening to"),
                t("Replaces every line with one fixed message and drops the cover and buttons."),
                discord.hideTrackDetails,
            ) { hidden -> state.updateDiscord { it.copy(hideTrackDetails = hidden) } }
            if (discord.hideTrackDetails) {
                Spacer(Modifier.height(10.dp))
                TemplateField(t("Shown instead"), discord.privateDetails) { value ->
                    state.updateDiscord { it.copy(privateDetails = value) }
                }
            }
        }
    }
}

/** Mirrors Discord's card so the templates can be judged without alt-tabbing. */
@Composable
private fun DiscordCardPreview(preview: DiscordPreview?, settings: DiscordPresenceSettings) {
    Surface(color = Color(0xFF1E1F22), shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(
                settings.activityKind.displayName.uppercase(),
                color = ink(.55f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)).background(ink(.08f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.MusicNote, null, Modifier.size(22.dp), tint = ink(.5f)) }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        preview?.details?.takeIf { it.isNotBlank() } ?: t("Nothing playing yet"),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    preview?.state?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = ink(.75f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (settings.timestamps != PresenceTimestamps.NONE) {
                        Text(
                            if (settings.timestamps == PresenceTimestamps.ELAPSED) t("0:42 elapsed") else t("2:31 left"),
                            color = ink(.55f),
                            fontSize = 11.sp,
                        )
                    }
                }
            }
            preview?.buttons?.takeIf { it.isNotEmpty() }?.let { buttons ->
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    buttons.forEach { label ->
                        Surface(color = ink(.1f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                label,
                                color = ink(.9f),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateField(label: String, value: String, change: (String) -> Unit) {
    var text by remember(value) { mutableStateOf(value) }
    OutlinedTextField(
        text,
        {
            text = it.take(128)
            change(text)
        },
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().tracksTyping(),
    )
}

@Composable
private fun PresenceButtonFields(label: String, button: PresenceButton, change: (PresenceButton) -> Unit) {
    Column {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.weight(1f)) {
                TemplateField(t("Label"), button.label) { change(button.copy(label = it)) }
            }
            Box(Modifier.weight(1.4f)) {
                TemplateField(t("Link"), button.url) { change(button.copy(url = it)) }
            }
        }
    }
}

@Composable
internal fun DiagnosticsPanel(settings: SettingsState, state: AppState) {
    Column {
        Button(state::runDiagnostics, enabled = !settings.diagnosticsRunning) {
            if (settings.diagnosticsRunning) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Default.MonitorHeart, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp)); Text(if (settings.diagnosticsRunning) t("Checking…") else t("Run diagnostics"))
        }
        Spacer(Modifier.height(16.dp))
        var crashes by remember { mutableStateOf(app.noctorium.diagnostics.CrashLog.all()) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = chromePadding()) {
            if (crashes.isNotEmpty()) item {
                SettingsPanelCard {
                    Text(t("Crash reports"), fontWeight = FontWeight.SemiBold)
                    Text(t("Errors Noctorium ran into, kept on this computer alone. Report opens a page on GitHub with one filled in, for you to read and send."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    crashes.forEach { report ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(report.title)
                                Text(java.time.format.DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.MEDIUM, java.time.format.FormatStyle.SHORT).format(report.at.atZone(java.time.ZoneId.systemDefault())), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            }
                            TextButton({ state.copyCrash(report) }) { Text(t("Copy")) }
                            TextButton({ state.reportCrash(report) }) { Text(t("Report")) }
                        }
                    }
                    TextButton({ app.noctorium.diagnostics.CrashLog.clear(); crashes = emptyList() }) { Text(t("Delete all")) }
                }
            }
            items(settings.diagnostics, key = { it.name }) { result ->
                val color = when (result.level) { DiagnosticLevel.PASS -> MaterialTheme.colorScheme.primary; DiagnosticLevel.WARNING -> MaterialTheme.colorScheme.tertiary; DiagnosticLevel.FAIL -> MaterialTheme.colorScheme.error }
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .42f), shape = RoundedCornerShape(11.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (result.level == DiagnosticLevel.PASS) Icons.Default.CheckCircle else Icons.Default.ErrorOutline, null, tint = color)
                        Spacer(Modifier.width(11.dp)); Column { Text(result.name, fontWeight = FontWeight.SemiBold); Text(result.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsPanelCard(content: @Composable ColumnScope.() -> Unit) {
    // A group box on the window's face under a Windows skin, its heading set into its edge.
    if (skinned()) {
        SettingsGroup(content)
        return
    }
    // Solid on a Glow theme, as a card is: the light is the page's, round the cards rather than through them.
    val shape = if (MaterialTheme.shapes === app.noctorium.ui.skins.ExpressiveShapes) MaterialTheme.shapes.large else RoundedCornerShape(16.dp)
    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .42f).solidOnGlow(), shape = shape, modifier = Modifier.widthIn(max = 720.dp)) {
        Column(Modifier.fillMaxWidth().padding(22.dp), content = content)
    }
}

@Composable
private fun EmptyScreen(title: String, subtitle: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.AutoAwesome, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LoadingSection() {
    Column(Modifier.padding(vertical = 18.dp)) {
        Box(Modifier.width(190.dp).height(24.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            repeat(5) { Box(Modifier.size(140.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .7f))) }
        }
    }
}

/**
 * Whether a playlist on this service can hold the given track: services do not take each other's music.
 *
 * A Spotify track is refused everywhere, in both directions. Its id means nothing to YouTube, and Noctorium
 * never writes to Spotify at all — so neither service could be asked to store it. Apple Music, Deezer and Tidal
 * tracks are Spotify's kind ([isReference]), and Bandcamp tracks the same for their own reasons: no other
 * service can hold them. A Noctorium playlist takes all of them happily, which is where a mixed collection belongs.
 */
internal fun ProviderType.acceptsTrack(track: Track): Boolean = when {
    track.provider.isReference || track.provider == ProviderType.BANDCAMP -> false
    this == ProviderType.SOUNDCLOUD -> track.provider == ProviderType.SOUNDCLOUD
    this == ProviderType.YOUTUBE_MUSIC || this == ProviderType.YOUTUBE_VIDEO ->
        track.provider != ProviderType.SOUNDCLOUD
    else -> false
}

/** Hours as something readable: a fresh account should not be told it has listened for "0.0" hours. */
internal fun formatHours(hours: Double): String = when {
    hours <= 0.0 -> t("no time yet")
    hours < 1.0 -> t("{0} min", (hours * 60).roundToInt())
    hours < 10.0 -> "${String.format(java.util.Locale.US, "%.1f", hours)} h"
    else -> "${hours.roundToInt()} h"
}

/**
 * Signing in to the Noctorium account, and what it has counted.
 *
 * The same account as the website. Only the address and a session token are held here; the password is
 * sent once and never written down.
 */
@Composable
internal fun NoctoriumAccountPanel(state: AppState) {
    val account by state.account.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    val choice by state.server.collectAsState()
    val other = choice.current
    var inviteCode by remember(other) { mutableStateOf("") }
    val closed = other?.signups == "closed"
    if (closed) creating = false

    Column(Modifier.scrollingPage().padding(bottom = chromeBottom())) {
        if (account.signedIn) {
            val user = account.user!!
            SettingsPanelCard {
                Text(user.displayName, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                other?.let { Text(t("On {0}", if (it.name == it.address) it.name else "${it.name} (${it.address})"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ListeningStat("${account.stats.streams}", t("Streamed"), Modifier.weight(1f))
                    ListeningStat("${account.stats.uniqueTracks}", t("Different"), Modifier.weight(1f))
                    ListeningStat(formatHours(account.stats.hours), t("Listened"), Modifier.weight(1f))
                    ListeningStat("${account.stats.artists}", t("Artists"), Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    OutlinedButton(state::refreshListeningStats) { Text(t("Refresh")) }
                    OutlinedButton(state::signOutOfNoctorium) { Text(t("Sign out")) }
                }
                Spacer(Modifier.height(12.dp))
                AccountFact(t("A song counts once you have heard 30 seconds of it, or half of it."))
                AccountFact(t("The same figures are on the website, under your account."))
            }
            Spacer(Modifier.height(14.dp))
            NoctoriumProfileCards(state, user, account)
            Spacer(Modifier.height(14.dp))
            SettingsPanelCard { ConnectSettingsRows(state) }
        } else if (account.verification != null) {
            SettingsPanelCard { NoctoriumVerification(state, account.verification!!, account.busy) }
        } else {
            SettingsPanelCard {
                Text(
                    if (other != null) { if (creating) t("Create an account on {0}", other.name) else t("Sign in to {0}", other.name) }
                    else if (creating) t("Create a Noctorium account") else t("Sign in to Noctorium"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    t("Counts how many songs you stream, how many different ones, and for how long."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(14.dp))
                if (creating) {
                    OutlinedTextField(
                        displayName,
                        { displayName = it },
                        label = { Text(t("Display name")) },
                        placeholder = { Text(t("Optional")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().tracksTyping(),
                    )
                    Spacer(Modifier.height(9.dp))
                }
                OutlinedTextField(
                    email,
                    { email = it },
                    label = { Text(t("Email")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().tracksTyping(),
                )
                Spacer(Modifier.height(9.dp))
                OutlinedTextField(
                    password,
                    { password = it },
                    label = { Text(t("Password")) },
                    singleLine = true,
                    // The password is never shown, and never leaves this field except in the one request.
                    visualTransformation = PasswordVisualTransformation(),
                    supportingText = if (creating) {
                        { Text(t("At least 10 characters.")) }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth().tracksTyping(),
                )
                if (creating && other?.signups == "code") {
                    Spacer(Modifier.height(9.dp))
                    OutlinedTextField(inviteCode, { inviteCode = it }, label = { Text(t("Invite code")) }, singleLine = true, modifier = Modifier.fillMaxWidth().tracksTyping())
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        {
                            if (creating) state.signUpToNoctorium(email, password, displayName, inviteCode)
                            else state.logInToNoctorium(email, password)
                            password = ""
                        },
                        enabled = !account.busy && email.isNotBlank() && password.isNotBlank(),
                    ) {
                        if (account.busy) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(if (creating) t("Create account") else t("Sign in"))
                        }
                    }
                    if (!closed) TextButton({ creating = !creating; password = "" }) {
                        Text(if (creating) t("I already have one") else t("Create an account"))
                    }
                }
                Spacer(Modifier.height(14.dp))
                val waiting = account.deviceSignIn
                if (waiting == null) {
                    OutlinedButton(state::startDeviceSignIn, enabled = !account.busy, modifier = Modifier.fillMaxWidth()) {
                        Text(if (other == null) t("Sign in with Discord or Telegram") else t("Sign in with your browser"))
                    }
                } else {
                    Text(t("Allow this app in your browser. Check it shows this code:"), fontSize = 12.sp)
                    Text(waiting.code, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text(
                        t("Waiting for you to allow it… or open {0} on another device.", waiting.url.substringBefore('?')),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        TextButton(state::openDeviceSignInPage) { Text(t("Open in browser")) }
                        TextButton(state::cancelDeviceSignIn) { Text(t("Cancel")) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            ServerCard(state, choice)
        }

        account.message?.let { message ->
            Spacer(Modifier.height(10.dp))
            SettingsPanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(message, Modifier.weight(1f), fontSize = 12.sp)
                    IconButton(state::clearNoctoriumMessage, Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, t("Dismiss"), Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ListeningStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
}

/**
 * Two-step verification, after the password: a code from the authenticator app, one the login bot sends on Telegram,
 * or a backup code. With both ways on, either one this time; in strict mode, both.
 */
@Composable
private fun NoctoriumVerification(state: AppState, asked: app.noctorium.account.VerificationChallenge, busy: Boolean) {
    var chosen by remember(asked.ticket) { mutableStateOf(asked.methods.first()) }
    var backup by remember(asked.ticket) { mutableStateOf(false) }
    val codes = remember(asked.ticket) { mutableStateMapOf<String, String>() }
    val wanted = when {
        backup -> listOf("backup")
        asked.strict -> asked.stillNeeded
        else -> listOf(chosen)
    }
    fun label(way: String) = when (way) {
        "totp" -> t("The code your authenticator app shows")
        "telegram" -> t("The code Telegram sent you")
        else -> t("A backup code")
    }

    Text(t("Two-step verification"), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    Text(
        if (asked.strict) t("Strict mode is on: this sign-in needs both codes.") else t("Enter a code to finish signing in."),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
    )
    Spacer(Modifier.height(12.dp))
    if (!asked.strict && asked.methods.size > 1 && !backup) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            asked.methods.forEach { way ->
                FilterChip(
                    selected = chosen == way,
                    onClick = { chosen = way },
                    label = { Text(if (way == "totp") t("Authenticator app") else "Telegram") },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    wanted.forEach { way ->
        OutlinedTextField(
            codes[way].orEmpty(),
            { codes[way] = it },
            label = { Text(label(way)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().tracksTyping(),
        )
        if (way == "telegram") {
            TextButton(state::sendNoctoriumTelegramCode) { Text(t("Send me a code on Telegram")) }
        }
        Spacer(Modifier.height(8.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(
            {
                state.verifyNoctorium(totp = codes["totp"], telegram = codes["telegram"], backup = codes["backup"])
                codes.clear()
            },
            enabled = !busy && wanted.all { !codes[it].isNullOrBlank() },
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text(t("Continue"))
        }
        TextButton({ backup = !backup; codes.clear() }) { Text(if (backup) t("Use my app or Telegram") else t("Use a backup code")) }
        TextButton(state::cancelNoctoriumVerification) { Text(t("Cancel")) }
    }
}
