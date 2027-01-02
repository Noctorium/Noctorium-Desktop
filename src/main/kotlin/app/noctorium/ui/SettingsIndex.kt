package app.noctorium.ui

import app.noctorium.language.t
import app.noctorium.language.Languages
import app.noctorium.language.Language
import androidx.compose.ui.graphics.vector.ImageVector
import app.noctorium.core.Destination
import app.noctorium.settings.SettingEntry
import app.noctorium.settings.SettingsSearch

/**
 * One setting as the settings search knows it: the [entry] it is found by, the [page] it is on, and the label it
 * is drawn with there -- its [anchor] -- which is what the page scrolls to and lights up. A null anchor is a setting
 * that is the page itself, or a part of it drawn some other way: choosing it opens the page at the top.
 */
internal data class IndexedSetting(
    val page: SettingsPage,
    val anchor: String?,
    val entry: SettingEntry,
    /** When the setting is only on its page some of the time -- "once you are signed in to YouTube Music" -- when. */
    val onlyWhen: String? = null,
    /**
     * A place of its own outside Settings that this is found on and opens -- the Connect page, which is where
     * somebody searching Settings for "devices" or "firewall" wants to be. [page] is then where its settings are.
     */
    val destination: Destination? = null,
) {
    /** Where it is, as the search shows it: "You › Noctorium account", or the page outside Settings, "Connect". */
    val where: String get() = destination?.sidebarLabel() ?: page.path

    /** Its picture in the search: its page's, or the sidebar's for a page outside Settings. */
    val icon: ImageVector get() = destination?.sidebarIcon() ?: page.icon()

    /** Opens it: its page in Settings, at the setting, with [open]; or the page outside Settings, with [go]. */
    fun openWith(open: (SettingsPage, String?) -> Unit, go: (Destination) -> Unit) {
        if (destination != null) go(destination) else open(page, anchor)
    }
}

/**
 * Every setting in the desktop's Settings, in one place, for the search box at the top of them.
 *
 * Each has its name as the page shows it, what it does in a line, and the other words people use for it: what
 * they call it when they do not know its name ("dark mode" for Theme, "louder" for the volume booster, "hotkeys"
 * for the shortcuts) and the American spellings of the British ones ("color", "equalizer"). Listed page by page
 * in the order the pages draw them, which is the order the search falls back on.
 *
 * Adding a setting to a page with [ToggleRow], [ChoiceRow], [ToggleChips] or [CardHeading] adds an anchor, and
 * `SettingsIndexTest` fails until it has an entry here too -- so the search cannot quietly fall behind the pages.
 */
internal object SettingsIndex {
    private var kept: Pair<Language, List<IndexedSetting>>? = null

    /** In the language in use. */
    val settings: List<IndexedSetting>
        get() = Languages.current.let { language -> kept?.takeIf { it.first == language }?.second ?: build().also { kept = language to it } }

    /** The entries alone, as [SettingsSearch] takes them. */
    val entries: List<SettingEntry> get() = settings.map { it.entry }

    /** The settings that match [query], best first. */
    fun search(query: String): List<FoundSetting> =
        settings.associateBy { it.entry.id }.let { byId -> SettingsSearch.search(query, entries).map { FoundSetting(byId.getValue(it.entry.id), it) } }

    private fun build(): List<IndexedSetting> = buildList {
        // The Connect page is not in Settings, but Settings is where somebody looks for "play on my phone" or "why
        // does it not see my laptop": these open the page itself. First, so "devices" finds the devices before the
        // account's settings for them.
        outside(Destination.TOGETHER, settingsOn = SettingsPage.ACCOUNT) {
            setting(
                "Listen together", "A room where you and your friends hear the same song at the same moment, and a party they add songs to from their phones.",
                "listening room", "party", "friends", "jam", "group session", "room code",
            )
        }
        outside(Destination.CONNECT, settingsOn = SettingsPage.ACCOUNT) {
            setting(
                "Connect", "Where the music is playing, every one of your devices on this network, and moving the music between them.",
                "noctorium connect", "cast", "remote", "remote control", "play on another device", "multiroom",
                "spotify connect", "listening on", "playing on",
            )
            setting(
                "Devices on this network", "Every device of yours with Noctorium open, what each is playing, and whether it is a computer, a phone or a terminal.",
                "my devices", "other devices", "phone", "laptop", "other computer", "speakers", "terminal", "idle",
            )
            setting(
                "Play here, or play on another device", "Moves the music from wherever it is to any of your devices, at the same second, with the whole queue.",
                "play here", "play on", "play on my phone", "play on my computer", "move the music", "send to phone",
                "send to computer", "hand over", "handover", "transfer", "bring it back", "take it back", "switch device",
            )
            setting(
                "Who is controlling whom", "Which device is the remote control of which: this computer driving the phone, or the phone driving it.",
                "controlled from", "controlling", "driving", "remote control", "being controlled",
            )
            setting(
                "Add a device by its address", "Finds one of your devices by its address and port, on a network that keeps devices from hearing each other.",
                "ip address", "address", "port", "manual", "add device", "guest network", "virtual machine", "adb",
            )
            setting(
                "Not finding a device?", "The same account, the same Wi-Fi, the firewall on Windows, and a phone allowed to run in the background.",
                "firewall", "windows firewall", "public network", "private network", "wifi", "wi-fi", "same account",
                "not showing", "missing device", "cannot find", "can't find", "not found", "troubleshoot", "background",
                "battery", "help",
            )
        }
        page(SettingsPage.ACCOUNT) {
            setting(
                "Noctorium account", "Sign in to count what you stream, how many different songs and for how long. The same account as the website.",
                "sign in", "log in", "login", "sign up", "register", "create account", "stats", "statistics", "listening time",
                "email", "password", "sign out", "log out",
                anchor = null,
            )
            setting(
                "Server", "Which Noctorium server you sign in to: Noctorium's own, or one somebody else runs.",
                "another server", "self-hosted", "self host", "own server", "domain", "address", "instance",
                onlyWhen = "while you are signed out",
            )
            setting(
                "Noctorium Connect", "What this computer is called on your other devices, whether they can find it, and the way to the Connect page.",
                "devices", "cast", "remote", "play on another device", "other computer", "phone", "multiroom", "network",
                "connect settings",
                onlyWhen = "once you are signed in",
            )
            setting(
                "Name this device", "What your other devices call this computer.", "device name", "rename", "computer name",
                anchor = "Noctorium Connect", onlyWhen = "once you are signed in",
            )
            setting(
                "Noctorium Connect on or off", "Whether this computer finds your other devices and shows up on theirs. Off stops Connect altogether.",
                "discoverable", "visible", "hide this device", "turn off connect", "disable connect", "enable connect", "connect switch",
                anchor = "Noctorium Connect", onlyWhen = "once you are signed in",
            )
        }
        page(SettingsPage.NOCTORIUM_PLAYLISTS) {
            setting(
                "Noctorium playlists", "Playlists on every device you use Noctorium on, kept on your Noctorium account, in a synced folder or your Google Drive.",
                "sync", "cloud", "google drive", "onedrive", "dropbox", "backup", "phone", "every device", "cross platform",
            )
        }
        page(SettingsPage.BACKUP) {
            setting(app.noctorium.settings.SettingsWords.SYNC, "The same settings on every device of your Noctorium account.", "devices", "account", "sync")
            setting(
                app.noctorium.settings.SettingsWords.SYNC_SWITCH, "Your themes, player bars and playback settings on every device of your Noctorium account.",
                "settings sync", "sync settings", "synchronise", "synchronize", "cloud", "other devices", "same settings", "account settings",
            )
            setting(
                app.noctorium.settings.SettingsWords.BACKUP, "Saves your settings to a file, and puts them back from one.",
                "backup", "back up", "export settings", "import settings", "restore", "save settings", "move to a new computer", "undo restore",
            )
        }
        page(SettingsPage.PROFILE) {
            setting(
                "Profile name", "The name this computer's Noctorium goes by. It stays on this computer.",
                "display name", "username", "user name", "nickname", "my name", "local profile", anchor = null,
            )
            setting(
                "History", "Every song you have listened to on this computer, by day, to play again. It stays on this computer.",
                "recently played", "listening history", "play history", "played songs", "song history", "what did i listen to",
                "what was that song", "last played", "previously played", "listened to",
            )
            setting(
                "Keep a history of what I play", "A song goes in once you have heard half a minute of it. Off adds nothing more.",
                "history", "pause history", "stop history", "turn off history", "private", "privacy", "incognito",
            )
            setting(
                "Clear history", "Forgets every song in the history on this computer, after asking.",
                "delete history", "erase history", "forget", "remove history", "wipe",
            )
        }

        page(SettingsPage.THEME) {
            setting(
                "Theme", "Noctorium's own palettes, the Glow themes' lit black, your editor's and terminal's favourites, " +
                    "Windows 98 and XP, and Glass, a see-through window.",
                "dark mode", "light mode", "night mode", "dark theme", "light theme", "colour scheme", "color scheme", "colours",
                "colors", "palette", "skin", "appearance", "look", "catppuccin", "dracula", "nord", "gruvbox", "tokyo night",
                "windows 98", "windows xp", "retro", "classic", "glow", "afterglow", "cinder", "velvet", "smoke", "black",
                "glass", "transparent", "see-through", "translucent", "acrylic", "mica", "blur",
            )
            setting(
                "Your own colours", "Six colours of your own, for the Custom theme: the page, the panels, the writing and the accent.",
                "custom theme", "custom colors", "hex", "make my own theme", anchor = "Light theme",
            )
            setting("Colour", "The accent, the animations, the surfaces and the corners.", "color", "finish", "style")
            setting(
                "Accent", "The colour buttons, sliders and highlights are drawn in: the theme's own, a named one, your own, " +
                    "or the cover of whatever is playing.",
                "accent colour", "accent color", "highlight colour", "highlight color", "tint", "match the artwork",
                "album art colours", "cover colours", "colour picker", "color picker",
            )
            setting(
                "Animations", "Screens easing in, pages sliding, a new song's name rising into place. Off makes every change instant.",
                "motion", "reduce motion", "transitions", "effects", "animation", "instant",
            )
            setting(
                "Surfaces", "Solid panels, or liquid glass with the page bending through it.",
                "glass", "liquid glass", "blur", "transparency", "translucent", "acrylic", "frosted",
            )
            setting(
                "Material 3 Expressive", "Big rounded shapes and surfaces tinted by the accent, the way Material 3 draws them.",
                "material 3", "material you", "md3", "m3", "expressive", "tonal", "android look",
            )
            setting("Corners", "How round the corners of cards, buttons and covers are.", "rounded corners", "square", "roundness", "radius")
            setting(
                "Icons", "How every button, menu and page draws its icons: Standard, Outlined, Rounded, Sharp, Two-tone or Line.",
                "icon set", "icon theme", "icon style", "glyphs", "symbols", "outlined", "rounded", "sharp", "two-tone",
                "line icons", "thin icons", "monochrome", "lucide", "breeze",
            )
            // YTM is in the description rather than the other words, so that it finds this after the YouTube Music
            // account, which is what somebody typing it is more likely to be after.
            setting(
                SERVICE_BADGE_STYLE, "Each service's own mark on the badges that say where a song comes from, or the letters, YTM, SC or SP, as before.",
                "logo", "logos", "service logos", "service icons", "brand icons", "provider icons", "badge", "badges",
                "marks", "letters", "abbreviations", "youtube logo", "spotify logo", "soundcloud logo", "simple icons",
            )
            setting(
                APP_ICON, "Noctorium's own icon on the window, the taskbar and the tray: the new purple drawing, or the classic winged one.",
                "app icon", "window icon", "taskbar icon", "tray icon", "old icon", "classic icon", "new icon", "change icon", "icon changer",
            )
            setting("Looks", "The theme, bars, seek bar, font, volume and lyrics together, in one click; and your own, kept, exported and imported.", "presets", "whole look", "style", "skin", "export", "import", "undo look")
            setting("Day and night", "A theme for the day and another for the night.", "automatic theme", "schedule")
            setting("When each is on", "One theme, with the system's light and dark, or by the clock.", "follow system", "auto dark", "automatic", "sunset")
            setting("By day", "The theme of the day.", "daytime", onlyWhen = "with day and night themes on")
            setting("By night", "The theme of the night.", "evening", onlyWhen = "with day and night themes on")
            setting("Day starts", "When the day theme comes on.", "morning", onlyWhen = "with themes by the clock")
            setting("Night starts", "When the night theme comes on.", "evening", onlyWhen = "with themes by the clock")
            setting("Your themes", "Keep themes of your own by name, and send one as a short code.", "custom themes", "share theme", "theme code", "save theme", "paste code")
            setting("Background picture", "Your own picture behind the pages, with blur and darkness.", "wallpaper", "image", "photo", "custom background")
            setting("Picture blur", "How blurred the background picture is.", "blur", onlyWhen = "with a background picture")
            setting("Picture darkness", "How much of the page's colour lies over the background picture.", "dim", "brightness", onlyWhen = "with a background picture")
            setting("Moving background", "Aurora, drift, rain, snow or stars, moving slowly behind the pages.", "animated background", "live wallpaper", "particles", "aurora", "snow", "rain", "stars")
            setting("Move with the beat", "The moving background swells a little with the music.", "beat", "pulse", onlyWhen = "with a moving background")
            setting("Seasons", "Themes that come with the time of year.", "holiday", "christmas", "halloween", "winter", "summer", anchor = "Seasons")
            setting("Seasonal themes", "Snow in winter, orange and purple at Halloween; your own theme comes back after.", "seasonal", "festive")
            setting("Button sounds", "Soft, retro or typewriter sounds for the buttons.", "ui sounds", "click sounds", "sound effects", "beeps")
            setting("A sound at start-up", "A short sound as Noctorium opens.", "startup sound", "boot sound", onlyWhen = "with button sounds on")        }
        page(SettingsPage.TEXT) {
            setting("Text", "How big everything is written, and in what typeface.", "type", "writing", "font")
            setting("Language", "What Noctorium is written in. System follows this computer.", "language", "russian", "русский", "english", "английский", "язык", "translate", "translation")
            setting(
                "Text size", "Everything written, bigger or smaller at once, on top of the computer's own text size.",
                "font size", "bigger text", "larger text", "smaller text", "zoom", "scale", "accessibility", "readability",
            )
            setting("Typeface", "The typeface everything is written in.", "font", "font family", "serif", "monospace", "typography")
        }
        page(SettingsPage.PLAYER_BAR) {
            setting("Mini player", "The mini player's skin: standard, cassette, turntable, pill or square.", "mini player skin", "cassette", "turntable", "small player")
            setting("Player bar", "The bar with the controls on it: its layout, where it sits and its buttons.", "controls", "now playing bar", "toolbar", "bottom bar")
            setting(
                "Player bar layout", "Inline, Stacked, Centred, Slim, Spotlight, Floating, the Island, Display, Taskbar, Toolbar, Toolbar 2 and more.",
                "player style", "bar style", "controls layout", "toolbar", "island", "floating", "taskbar", "compact",
                "classic player", "audacious", "winamp", "flat buttons", "stop button", "toolbar 2", "more buttons",
            )
            setting("Show the clock", "The time in the Taskbar layout's tray.", "clock", "time", "tray clock")
            setting(
                "Player bar position", "Along the foot of the window, or the top.", "top", "bottom", "move the player bar", "bar at the top",
            )
            setting(
                "Buttons on the player bar", "Which of shuffle, repeat, like, lyrics, the queue, the sleep timer, volume, speed, devices and stop it carries.",
                "hide buttons", "show buttons", "player buttons", "stop button", "shuffle button", "repeat button", "like button",
            )
            setting("Seek bar", "The bar a song is sought along, in the player bar and on now playing.", "progress bar", "scrubber", "timeline", "position")
            setting(
                "Seek bar style", "Material, Minimal, Wave, Segments, Capsule, Classic, Bars, Beads, Neon, Ruler, Slider and more.",
                "progress bar style", "scrubber", "slider", "round handle", "wave", "waveform", "timeline style",
            )
            setting(
                "Right-hand figure", "The time on the right of the seek bar: the song's length, or the time left.",
                "time remaining", "time left", "duration", "countdown", "elapsed",
            )
            setting("Volume pop-out", "What the speaker opens: its shape, its theme and what is in it.", "volume popup", "volume menu", "volume slider", "loudness")
            setting("Volume shape", "A card, a tall slider, a dial, steps, a pill or a big number.", "knob", "vertical slider", "dial", "fader")
            setting("Volume theme", "Liquid glass, neon, retro, studio, paper, the cover's colours or a terminal.", "glass volume", "neon", "volume style")
            setting("Opens", "The volume on a click, on pointing, or always beside the speaker.", "hover", "inline volume", "volume opens")
            setting("Percentage", "The volume as a figure.", "volume number")
            setting("Mute button", "Mute in the volume pop-out.", "silence")
            setting("Pop-out extras", "Which extra buttons the volume pop-out has.", anchor = "Booster button")
            setting("Speed with the volume", "The playback speed in the volume pop-out.", "tempo")
            setting("Quick levels", "25, 50, 75 and 100% as buttons in the volume pop-out.", "volume presets")
            setting("Scroll over the speaker", "The mouse wheel turns the volume up and down.", "wheel", "mouse scroll")
            setting("Volume step", "How far one notch or key press moves the volume.", "increment")
            setting("Buttons", "The like icon, the shape of the buttons, and their order.", "player buttons", "icons")
            setting("Like icon", "A heart, a star or a thumb.", "heart", "star", "thumb", "favourite", "favorite")
            setting("Button shape", "Round, square or plain buttons.", "round", "square", "flat")
            setting("Button order", "Which of the tools in the player bar comes first.", "reorder", "arrange", "move buttons")
            setting("Use my own player bar", "The bar built in its editor, in place of the chosen layout.", "custom bar")
            setting("Customize player bar", "A page to build a player bar of your own: its parts, where they go, their size and colour, and the bar's face.", "custom player bar", "player bar editor", "edit the player bar", "build my own bar", "bar height", "customise bar", "customize bar", "customise player bar", "progress line", "seek line", "floating bar", "bar colour")
        }
        page(SettingsPage.NOW_PLAYING) {
            setting("Use my own Now playing", "Now playing as built in its editor, in place of the chosen layout.", "custom now playing")
            setting("Customize Now playing", "A page to build Now playing of your own: its blocks top to bottom, their size and colour, and its background.", "custom now playing", "now playing editor", "edit now playing", "rearrange now playing", "layout editor", "customise now playing")
            setting("Now playing", "The screen the player bar opens: its layout, the cover, the backdrop and the panel.", "full screen player", "player screen")
            setting(
                "Layout", "How the now playing screen is arranged: side by side, stage, focus, immersive, split, turntable, poster, sing along, playlist.",
                "now playing layout", "arrangement", "turntable", "vinyl", "poster", "immersive", "sing along", "karaoke",
                "playlist view", "table view", "desktop player", "audacious", "foobar",
            )
            setting("Cover", "How the cover is drawn: square, rounded, as a record and more.", "album art", "artwork", "cover art", "record", "vinyl")
            setting("Cover size", "How big the cover is drawn.", "album art size", "artwork size", "big cover")
            setting(
                "Backdrop", "What is behind the now playing screen: a wash of the cover's colours, the cover itself, or plain.",
                "background", "wallpaper", "blur", "ambient", "wash",
            )
            setting("Panel width", "How wide the panel beside the cover is, for the layouts that have one.", "sidebar width", "queue panel", "lyrics panel")
            setting("Open the panel on", "Whether the panel opens on Up next or on the lyrics.", "up next", "lyrics tab", "default tab")
            setting(
                "The line being sung, under the cover", "The line of the lyrics being sung, under the cover; off shows the album instead.",
                "lyric line", "current lyric", "album name",
            )
            setting("Follow button under the artist", "For following the artist on the service the song came from.", "follow artist", "subscribe")
            setting("Playlist layout", "The Playlist layout's visualiser, the columns of its table and its status bar.", "playlist view", "table view")
            setting(
                "Visualiser", "Bars or a level meter drawn from the sound itself, in the Playlist layout's info bar.",
                "visualizer", "spectrum", "analyser", "analyzer", "audio bars", "vu meter", "level meter", "sound bars",
            )
            setting(
                "Visualiser on Now playing", "On its button, in a band under the cover, or large behind everything.",
                "visualizer place", "under the cover", "behind now playing", "visualiser backdrop",
            )
            setting(
                "Columns", "Which columns the Playlist layout's table has, and in what order.",
                "queue columns", "table columns", "playlist columns", "track number", "duration", "album", "service", "column order",
            )
            setting(
                "Status bar", "Along the foot of the Playlist layout: the stream's format, and how far into the whole queue.",
                "codec", "bitrate", "sample rate", "kbps", "khz", "stream info", "audio format", "queue length", "total time",
            )
            setting("Lyrics", "How the words are set on the now playing screen.", "lyrics look", "words", "karaoke")
            setting("Size", "How big the lyrics are written.", "lyrics size", "lyric font size", "bigger lyrics")
            setting("Alignment", "Lyrics to the left, centred, or as each layout lays them out.", "lyrics alignment", "centre", "center", "left")
            setting(
                "Dim the lines not being sung", "Off keeps every line at full strength, with the one being sung still picked out.",
                "fade lyrics", "lyrics contrast", "highlight current line",
            )
            setting("Lyrics typeface", "The lyrics in a typeface of their own.", "lyrics font", "serif lyrics")
            setting("Line spacing", "How wide apart the lyrics' lines are.", "lyrics spacing", "gap")
            setting("The line being sung", "In colour, on a pill, or a size up.", "highlight", "karaoke", "active line")
            setting("Lyrics light", "A soft light round the line being sung.", "shine")
        }
        page(SettingsPage.FRONT_END) {
            setting("Front end", "Another look for Noctorium, downloaded here and drawn over this app.", "front end", "frontend", "electron", "tauri", "gtk", "winui", "rust", "slint", "skin", "other app", "open with noctorium", "default", "at start")
            setting("Keep front ends up to date", "Newer versions of the front ends and the overlay, by themselves.", "update front end", "auto update", "update overlay")
        }
        page(SettingsPage.OVERLAY) {
            setting("Noctorium Overlay", "A small player over games and full-screen windows.", "overlay", "in game", "game", "hud")
            setting("Show the overlay", "Switch it on or off; it comes back with Noctorium.", "on top", "click through", "enable overlay")
            setting("Presets", "Card, Pill, Minimal, Neon or Big cover.", "overlay look", "overlay style")
            setting("When it shows", "Always, while playing, when a song starts, or only with the hotkey.", "overlay show", "fade")
            setting("Where and how big", "Its corner, screen, size and width.", "overlay position", "overlay size")
            setting("Move it with the mouse", "Drag the overlay where you want it.", "move overlay", "drag overlay")
            setting("Look", "Colours, background, corners, border and writing size.", "overlay colours", "overlay opacity")
            setting("Follow Noctorium's theme", "The overlay in this app's colours.", "overlay theme")
            setting("Lit edge", "A soft light round the overlay's edge.", "neon")
            setting("Shadow", "Under the overlay and its writing.", "overlay shadow")
            setting("Bold title", "The song's name in bold on the overlay.", "overlay bold")
            setting("What it shows", "Cover, artist, progress, up next, like, bars and notices.", "overlay parts")
            setting("Cover", "The song's artwork on the overlay.", "overlay cover")
            setting("Artist", "Under the title on the overlay.", "overlay artist")
            setting("How far in", "How far into the song, on the overlay.", "overlay progress")
            setting("Times", "Played and length on the overlay.", "overlay time")
            setting("Up next", "The next song, on the overlay.", "overlay next")
            setting("Like", "A heart on the overlay when the song is liked.", "overlay heart")
            setting("Dancing bars", "A little equaliser on the overlay.", "overlay equaliser")
            setting("Notices", "What Noctorium says, on the overlay.", "overlay notices")
            setting("Key hint", "The overlay's line about its controls.", "overlay hint")
            setting("Full-screen overlay", "Panels over a borderless game, like Discord's: player, queue, search, lyrics, library; pin them over the game.", "discord overlay", "in game overlay", "full screen overlay")
            setting("Keys that work in games", "The overlay's own global keys: controls, play, next, like and volume.", "overlay keys", "in game keys")
        }
        page(SettingsPage.BROWSER_CONTROL) {
            setting("Control from a browser", "This player's page for a browser on this computer, behind a key, with its address and QR code.", "remote", "remote control", "browser", "steam", "localhost", "qr", "web")
        }
        page(SettingsPage.BROWSING) {
            setting("Browsing", "Cards, badges, the buttons on them, what Home shows and what the sidebar offers.", "browse", "pages")
            setting("Home layout", "How Home is laid out: Classic, with more layouts to come.", "home layout", "home style", "home design", "layouts", "home page look")
            setting("Card size", "How big the covers on Home and in the library are.", "tile size", "thumbnail size", "grid size", "covers")
            setting(
                "Service badges", "Whether a cover carries the mark of the service it comes from.",
                "badges", "icons on covers", "youtube icon", "spotify icon", "logos",
            )
            setting("Play and menu buttons", "Whether a card's buttons are always there or only when pointed at.", "hover buttons", "card buttons")
            setting(
                "Parts of Home", "Which rows Home shows: the greeting, pinned songs, played lately and each service's shelves.",
                "home page", "home screen", "hide home rows", "shelves", "greeting", "recently played", "pinned", anchor = "On Home",
            )
            setting(
                "Play links pasted into Search", "A music link pasted into the search box plays at once, with no Link page.",
                "paste link", "link in search", "play link", "url", "links page",
            )
            setting(
                "Hybrid search asks", "Which services a search of all of them asks.", "search all", "all services", "search services", "!all",
            )
            setting(
                "Pages in the sidebar", "Which pages the sidebar offers. Home and Settings always stay.",
                "sidebar", "navigation", "menu", "hide pages", "rail", anchor = "In the sidebar",
            )
            setting(
                "Playlists in the sidebar", "Your library's playlists under the sidebar's pages, scrolling on their own.",
                "sidebar playlists", "playlists", "rail", "spotify sidebar",
            )
            setting("Density", "Compact, comfortable or spacious: how close together rows and cards sit.", "compact", "spacing", "padding", "dense", "spacious")
            setting("Covers in the queue", "Each song in the queue with its cover, or a plain list.", "queue artwork", "queue thumbnails")
            setting("Sidebar order", "The sidebar's pages in your own order.", "reorder sidebar", "sidebar position", "move pages")
            setting("Icons only", "A narrow sidebar of icons, with no names.", "narrow sidebar", "collapse sidebar", "compact sidebar")
            setting("On the right", "The sidebar down the right of the window.", "sidebar right", "right side")        }

        page(SettingsPage.SOUND) {
            setting(
                "Equaliser", "Ten bands from the deepest bass to the air above the cymbals, and presets to start from.",
                "equalizer", "eq", "bass", "treble", "bass boost", "tone", "frequencies", "sound", "audio",
            )
            setting("Preset", "Flat, Rock, Pop, Jazz, Classical, Bass booster and more, or your own curve.", "equaliser preset", "equalizer preset", "eq preset", "rock", "jazz")
            setting("Preamp", "Decibels added before the bands, to keep a boosted curve from clipping.", "pre-amp", "gain", "headroom", "clipping")
            setting("Voice down", "For singing along: the voice taken down on most songs.", "karaoke", "sing", "vocals", "remove voice", "instrumental")
            setting(
                "Volume booster", "Louder than full volume, up to 1000%, behind a limiter so it gets loud, not broken.",
                "louder", "boost", "volume boost", "amplify", "amplifier", "gain", "quiet songs", "too quiet", "1000%", "loudness",
            )
        }
        page(SettingsPage.PLAYBACK_QUEUE) {
            setting("Speed", "Faster or slower without changing the pitch, from half to double.", "playback speed", "tempo", "faster", "slower", "podcast", "rate")
            setting("Autoplay", "When the queue runs out, songs like the last one carry on.", "radio", "endless", "keep playing", "continue", "infinite play", "recommendations")
            setting(
                "Playing a song from Home or a search", "A song picked on Home or from a search starts a radio from it, or plays the rest of its shelf or results after it.",
                "home autoplay", "search autoplay", "start radio", "shelf", "home tab", "search results", "what plays next",
            )
            setting(
                "Where its songs come from", "Whether autoplay's songs come from the same service as the last song, or any.",
                "autoplay source", "radio source", "recommendations from",
            )
            setting(
                "Skip songs played lately", "Autoplay leaves out what you played recently, so the same few do not keep coming round.",
                "no repeats", "avoid repeats", "recently played",
            )
            setting(
                "Your taste", "The artists and moods you chose, which Home and your first mix are made from; and the first-time setup again.",
                "taste", "favourite artists", "moods", "first-time setup", "redo setup", "onboarding", "welcome",
            )
            setting("Discover weekly", "A playlist of about 30 songs you have not heard, made again each Monday.", "discover", "weekly", "new music", "discovery")
            setting("The queue", "What happens to the queue between launches.", "queue", "up next", "playlist")
            setting(
                "Keep the queue between launches", "Opens with the queue as you left it, and picks the song up where it was.",
                "remember queue", "restore queue", "resume", "save queue", "restore session",
            )
            setting("Sleep timer", "How the sleep timer ends the music.", "sleep", "timer", "bedtime", "stop playing after")
            setting("Same loudness for every song", "Each song measured once and played as loud as the rest.", "loudness", "normalize", "normalise", "volume leveling", "replaygain", "same volume")
            setting("Crossfade", "Each song fades into the next instead of stopping first.", "crossfade", "fade", "blend", "mix", "transition", "gap")
            setting("Radio mix", "How much of a radio is songs you already play and like.", "radio", "mood", "familiar", "new", "discover")
            setting("Radio: your songs or new ones", "From all new songs to all yours.", "radio mix", "familiar", "discover")
            setting("Fade out", "The music grows quieter over the sleep timer's last moments instead of stopping dead.", "fade", "sleep fade")
            setting("Skipping", "Leaving out the parts of a YouTube video that are not the music.", "skip")
            setting(
                "Skip the parts of a YouTube video that are not the music", "Intros, outros, sponsor reads and talking, as SponsorBlock's contributors mark them.",
                "sponsorblock", "sponsor block", "skip sponsors", "skip intro", "skip outro", "adverts", "ads",
            )
        }
        page(SettingsPage.ENGINE) {
            setting("Engine", "What finds songs and their audio: the original or the Noctorium engine.", "engine", "default engine", "new engine")
            setting("Noctorium engine", "Noctorium's own way of finding songs, or the original.", "engine", "yt-dlp", "faster", "extractor", anchor = "Engine")
            setting("Player", "What plays the music: the standard player (mpv) or Noctorium's own.", "player", "mpv", "audio player", "playback")
            setting("Noctorium player", "Noctorium's own player, new; the standard one stays the default.", "player", "own player", "new player", anchor = "Player")
            setting("Song cache", "Songs kept as they play, to play again at once and offline.", "cache", "offline", "keep songs", "storage", "empty cache", "clear cache")
            setting("Keep songs as they play", "Songs kept on this computer once loaded whole.", "cache", "offline", "keep songs")
            setting("Load the next song ahead", "The next song saved whole while this one plays, so skipping is instant.", "preload", "skip", "next song", "instant")
            setting("At most","How much the song cache may keep before the songs played longest ago make room.", "cache size", "storage", "limit", "gigabytes")
        }
        page(SettingsPage.LYRICS) {
            setting(
                CLOSE_MATCH_WARNING, "The note above lyrics found for a song under another name, that they may not be its own.",
                "close match", "wrong lyrics", "lyrics warning", "approximate", "fuzzy", "reupload", "uploaded",
            )
            setting(
                LYRICS_IN_LATIN, "Under lyrics in another script, how each line sounds: Japanese, Korean, Chinese, Russian, Greek and more.",
                "romaji", "romanized", "romanised", "romanization", "pinyin", "transliteration", "sing along", "japanese", "korean", "chinese", "cyrillic", "pronunciation",
            )
            setting(
                "Open lyrics on", "Which source the lyrics open on. Every source is still asked.",
                "lyrics provider", "lyrics source", "lrclib", "genius", "musixmatch", "synced lyrics", "lyrics",
            )
        }

        page(SettingsPage.YOUTUBE) {
            setting(
                "YouTube Music account", "Sign in to YouTube Music for your likes, playlists and history, from this computer or your phone.",
                "youtube", "yt music", "ytm", "sign in", "google account", "cookies", "brand channel", "channel", anchor = null,
            )
            setting(
                "Add what I play to my YouTube Music history", "Songs you play show up in your history there, and its recommendations learn from them.",
                "history", "watch history", "listening history", "recommendations",
                onlyWhen = "once you are signed in to YouTube Music",
            )
        }
        page(SettingsPage.SOUNDCLOUD) {
            setting(
                "SoundCloud account", "Sign in to SoundCloud for your likes and playlists, or use a browser session's cookies.",
                "soundcloud", "sc", "sign in", "cookies", "cookies.txt", "browser session", "firefox", anchor = null,
            )
        }
        page(SettingsPage.SPOTIFY) {
            setting(
                "Spotify", "Your Spotify playlists, Liked Songs and search; with Premium, playing on Spotify itself.",
                "spotify", "sp", "sign in", "connect spotify", "premium", "client id", "spotify app", "beta", anchor = null,
            )
            setting(
                "Play Spotify songs on Spotify", "With Premium, Spotify's songs play in your Spotify app, on the device you choose.",
                "spotify connect", "play on spotify", "spotify device", "premium playback",
                onlyWhen = "once Spotify is connected",
            )
            // The two ways in for the listener whose sign-in Spotify refuses, found by what that listener would type.
            setting(
                SPOTIFY_PUBLIC_PLAYLISTS, "Follows public Spotify playlists by their links, in step with Spotify and with no sign-in. Only their first 100 songs.",
                "spotify public playlist", "public playlist", "follow playlist", "follow a playlist", "playlist link", "spotify link",
                "without premium", "no premium", "free spotify", "without signing in", "no sign in", "first 100 songs", "keep in library",
            )
            setting(
                SPOTIFY_DATA_IMPORT, "Imports your Spotify playlists and Liked Songs from the data download Spotify emails you, with no sign-in.",
                "import spotify", "spotify import", "spotify data", "download your data", "my_spotify_data", "account data",
                "liked songs", "spotify liked songs", "private playlists", "without premium", "no premium", "free spotify",
                "zip", "json", "export from spotify",
            )
            // By name as well, so "liked songs" finds it before the shortcut that likes the song playing.
            setting(
                "Import your Liked Songs and playlists from Spotify", "Spotify's data download, imported as playlists of Noctorium's own, with no sign-in.",
                "spotify liked songs", "spotify playlists", "spotify importer", anchor = SPOTIFY_DATA_IMPORT,
            )
        }
        page(SettingsPage.BANDCAMP) {
            setting(
                "Bandcamp", "Albums, artists and songs from Bandcamp, with nothing to sign in to; your collection with your name.",
                "bandcamp", "bc", "collection", "wishlist", "bandcamp name", "beta", anchor = null,
            )
            setting("Genres on Home", "Each genre picked adds a row of its best-sellers to Home.", "bandcamp genres", "genres", "best sellers", anchor = null)
        }

        page(SettingsPage.APPLE_MUSIC) {
            setting(
                "Apple Music", "Apple Music's catalogue with no account; your library and Home's rows once you sign in on Apple's page.",
                "apple", "itunes", "music.apple.com", "am", "sign in", "apple account", "apple id", "media-user-token",
                "token", "cookie", "storefront", "beta", anchor = null,
            )
            setting(
                APPLE_DEVELOPER_TOKEN, "Reads Apple Music with a token made from a MusicKit key of your own, instead of the web player's.",
                "developer token", "musickit", "music kit", "apple developer", "jwt",
            )
        }
        page(SettingsPage.DEEZER) {
            setting(
                "Deezer", "Deezer's catalogue and charts with nothing to sign in to, and your library from your public profile.",
                "deezer", "dz", "charts", "beta", anchor = null,
            )
            setting(
                "Your Deezer profile", "The profile whose public playlists, loved tracks and albums the library shows: its link or its number.",
                "deezer profile", "profile link", "profile number", "loved tracks", "favourites", "favorites", "share link",
            )
        }
        page(SettingsPage.TIDAL) {
            setting(
                "Tidal", "Tidal's catalogue, your collection and your mixes, through a free Tidal app of your own.",
                "tidal", "td", "connect tidal", "sign in", "mixes", "beta", anchor = null,
            )
            // Named for what is typed into it, so that a search for a client id finds the service that cannot go
            // without one before those where one is optional.
            setting(
                "Client ID and secret", "Your Tidal app's, from developer.tidal.com: with its secret, Tidal can be searched without signing in.",
                "your tidal app", "tidal app", "client secret", "developer app", "developer.tidal.com", "developer dashboard",
                "redirect uri", "redirect address", anchor = "Your Tidal app",
            )
        }
        page(SettingsPage.SCROBBLING) {
            setting(
                "Scrobbling", "Tell Last.fm, Libre.fm or ListenBrainz what you listen to.", "last.fm", "lastfm", "libre.fm", "listenbrainz",
                "scrobble", "listening history", "statistics", anchor = null,
            )
            setting(
                "Last.fm", "Connect Last.fm, with Noctorium's application keys or your own. No browser? Copy the link into one.",
                "lastfm", "api key", "shared secret", "copy link", "browser did not open", anchor = null,
            )
            setting(
                "Libre.fm", "Connect Libre.fm, the free scrobbling service, in your browser as Last.fm is.",
                "librefm", "libre", "gnu fm", "free scrobbling", anchor = null,
            )
            setting("ListenBrainz", "Connect ListenBrainz with your user token.", "listen brainz", "token", anchor = null)
        }
        page(SettingsPage.DISCORD) {
            setting(
                "Show listening activity", "Puts the song playing on your Discord profile, over the Discord app on this computer.",
                "discord", "rich presence", "status", "activity", "now playing on discord",
            )
            setting("Discord application", "Noctorium's own Discord application, or yours with images of your own.", "application id", "client id", "developer portal")
            setting("What the card says", "The lines, the tooltips and the verb on your Discord card.", "card text", "template", "first line", "second line", "listening to")
            setting("Verb", "What the card says you are doing: listening, playing or watching.", "listening", "playing", "activity type")
            setting("Images and clock", "The cover and the small icon on the card, and whether it shows the time.", "cover", "artwork", "large image", "small icon")
            setting("Large image", "What the card's big picture is: the song's cover, or your own image.", "cover", "artwork", "album art")
            setting("Clock", "Whether the card shows time elapsed, time left or nothing.", "timestamps", "elapsed", "time left", "progress")
            setting("Buttons", "Up to two buttons under the card, with links.", "links", "listen along", "button")
            setting("While paused, and privacy", "What the card says while the music is paused, and keeping it private.", "privacy", "paused")
            setting("When playback pauses", "Clear the card, keep it, or mark it paused.", "pause", "paused", "idle")
            setting("Hide what I am listening to", "Replaces every line with one fixed message and drops the cover and buttons.", "private", "privacy", "incognito", "hide song")
        }

        page(SettingsPage.STREAM_WIDGETS) {
            // Found by what a streamer calls it -- an overlay, a browser source -- and by the programs it goes into.
            setting(
                "Stream widgets", "What Noctorium is playing, over your stream: a page on this computer that OBS or Streamlabs shows as a browser source.",
                "obs", "obs studio", "streamlabs", "streamlabs obs", "slobs", "widget", "overlay", "stream overlay", "browser source",
                "now playing overlay", "now playing widget", "song overlay", "twitch", "kick", "streaming", "streamer", "live stream",
                "going live", "on stream", anchor = null,
            )
            setting(
                STREAM_WIDGETS_SWITCH, "Switches the stream widgets on: a small server on this computer for OBS to read. Off until you switch it on.",
                "enable widgets", "turn on widgets", "widgets on", "start widgets", "server",
            )
            setting(
                "Widget looks", "Seven of them, each at its own address to copy into OBS: Glass, Minimal, Vinyl, Neon, Ticker, Afterglow and Windows 98.",
                "widget themes", "widget styles", "glass", "vinyl", "neon", "ticker", "afterglow", "afterglow widget", "windows 98 widget", "default look",
                "copy address", "widget address", "url", "obs size", "width and height",
            )
            setting(
                "What the widgets show", "The cover, how far into the song, the service it comes from, and hiding while the music is paused.",
                "widget options",
            )
            setting("Show the cover", "The song's cover in a widget, in the looks with room for one.", "widget cover", "widget artwork")
            setting("Show how far into the song", "A thin bar of the song's progress in a widget.", "widget progress bar", "widget progress")
            setting(
                "Show the service it comes from", "The service's logo in a widget: Spotify's for a Spotify song.",
                "widget logo", "service logo", "spotify logo",
            )
            setting("Hide while paused", "A widget fades away once the music has been paused, and comes back with it.", "widget paused", "hide widget")
            setting(STREAM_WIDGET_HIDE_AFTER, "How long the music is paused before a widget hides: from a second to a minute.", "hide after", "seconds", "delay", "timeout")
            setting("Where they are served", "The port the widgets are on, and whether another computer on the network can open them.", "widget server")
            setting(
                STREAM_WIDGET_PORT, "The port the widgets are served on, 4851 unless another program on this computer has it.",
                "widget port", "port in use", "4851", "address in use",
            )
            setting(
                "Allow other devices on the network", "For a second computer that does the streaming, on the same network. Off until switched on.",
                "second pc", "two pc", "dual pc", "streaming pc", "lan", "other computer", "firewall",
            )
            setting(
                "Adding it to OBS", "Sources, then +, then Browser; the address, the size, and refreshing when the scene becomes active.",
                "obs setup", "add browser source", "refresh browser when scene becomes active", "streamlabs browser source", "how to",
            )
            setting(
                STREAM_WIDGET_OVERRIDES, "Settings for one widget alone, in its address: ?cover=0, ?accent=ff3366, ?align=left and the rest.",
                "url parameters", "query", "per widget", "accent", "align", "two widgets", "cover=0",
            )
        }

        page(SettingsPage.STARTUP) {
            if (SeeThroughWindow.canDrawFrame) {
                setting(
                    "Noctorium's own title bar", "A clean bar in the theme's colours, or the one your desktop puts on windows.",
                    "title bar", "titlebar", "window decorations", "window frame", "window border", "window buttons", "server side decorations",
                )
            }
            setting("Closing the window", "What the close button does.", "close", "exit", "quit")
            setting(
                "When you close Noctorium", "Quit, or keep playing in the tray.", "close to tray", "minimise to tray", "minimize to tray",
                "system tray", "background", "keep playing", "menu bar",
            )
            setting("Announcing tracks", "A note from the tray when a song starts.", "notifications", "notify")
            setting("Say when an artist you follow has something new", "A small note from the tray with the song or album. It is on Home either way.", "notifications", "notify", "new releases", "follow")
            setting(
                "Say what is playing when a song starts", "A small note from the tray with the title and the artist.",
                "notification", "toast", "now playing notification", "song change", "popup",
            )
            setting(t("Start with {0}", computerName()), "Whether Noctorium starts when you sign in to the computer.", "startup", "autostart", "launch at login", "start with the computer")
            setting(
                "When you sign in", "Start Noctorium with the computer, in its window or in the tray.",
                "start with windows", "launch at login", "autostart", "run at startup", "open at login",
                onlyWhen = "in an installed Noctorium",
            )
            setting("Opening", "The page Noctorium opens on.", "start page", "first page")
            setting("Open Noctorium on", "Which page Noctorium opens on: Home, Search, the library and more.", "start page", "home page", "default page", "launch page")
            setting("Settings button", "Settings on Home beside your picture, or in the sidebar.", "gear", "settings gear", "toolbar", "sidebar", "cog")
        }
        page(SettingsPage.SHORTCUTS) {
            setting(
                "In Noctorium", "Every key that does something while Noctorium is the window in front, each one changeable.",
                "keyboard shortcuts", "hotkeys", "hot keys", "keyboard", "keybindings", "key bindings", "keys", "shortcuts", "rebind",
            )
            setting(
                "Global shortcuts", "Keys that work from any program, even with Noctorium in the tray. Off until switched on.",
                "global hotkeys", "system wide", "anywhere", "media keys", "hotkeys", "keyboard",
            )
            setting(
                "Use global shortcuts", "Switches the global shortcuts on, through the system's own hot keys.",
                "global hotkeys", "enable global shortcuts", "system wide shortcuts", "background shortcuts",
            )
            setting(
                "Quick search", "A search bar over everything, on Ctrl+F, that understands !ytm, !sc, !sp, !bc, !am, !dz, !td and !all.",
                "ctrl+f", "cmd+f", "find", "spotlight", "launcher", "bangs", "search bar", "quick find",
            )
            // Every shortcut is a setting of its own, found by what it does: "stop" finds Stop's keys.
            ShortcutAction.entries.filter { action -> out.none { it.page == SettingsPage.SHORTCUTS && it.entry.title == action.title } }.forEach { action ->
                setting(
                    action.title,
                    if (action.global) t("A keyboard shortcut, in Noctorium or from anywhere.") else t("A keyboard shortcut, in Noctorium."),
                    "shortcut", "hotkey", "key", "keyboard", "keybinding",
                )
            }
        }
        page(SettingsPage.DOWNLOADS) {
            setting(
                "Saving music", "Where saved music goes: a folder of your choosing, or your desktop, as MP3 tagged with the cover.",
                "downloads", "download folder", "export", "save as file", "mp3", "save location", "folder", anchor = null,
            )
        }
        page(SettingsPage.REMOTE_CONTROL) {
            setting(REMOTE_VERSION, "v1, the page and API at localhost:6932, or v2, Noctorium Remote in a window of its own.", "remote v2", "remote version", "v1", "v2", "noctorium remote", "remote window", "remote app", "tauri remote", "open remote")
            setting(
                "Remote control", "Control Noctorium from a browser or a script, at http://localhost:6932.",
                "remote", "controller", "web controller", "web remote", "localhost", "6932", "api", "http api", "rest api",
                "stream deck", "streamdeck", "hotkeys", "autohotkey", "control from phone", "browser", anchor = null,
            )
            setting(
                REMOTE_CONTROL_SWITCH, "Switches the remote control on: a small server on this computer. Off until you switch it on.",
                "enable remote", "turn on remote", "remote on", "server",
            )
            setting(
                "What it can do", "Playback, the queue, search, lyrics, playlists, likes and the sleep timer, from the page or the API.",
                "queue from browser", "lyrics in browser", "skip from browser",
            )
            setting(
                "For scripts", "The HTTP API: GET reads and POST does, with JSON, at http://localhost:6932/api.",
                "curl", "script", "json api", "endpoints", "automation",
            )
            setting(REMOTE_CONTROL_PORT, "Where the remote control listens: 6932 unless another program has it.", "port", "remote port")
        }

        page(SettingsPage.PLAYBACK_TOOLS) {
            setting(
                "Playback tools", "yt-dlp and mpv, the two programs Noctorium plays with: whether they are here, and installing them.",
                "yt-dlp", "youtube-dl", "mpv", "player", "install", "missing", "codecs", anchor = null,
            )
        }
        page(SettingsPage.UPDATES) {
            setting("Updates", "Whether a newer Noctorium is out, and installing it.", "update", "upgrade", "new version", "check for updates", "release", anchor = null)
            setting("Look for updates automatically", "At start and every six hours. Nothing is downloaded without asking.", "auto update", "check for updates", "automatic updates")
        }
        page(SettingsPage.EXPERIMENTAL) {
            setting("Codes", "Things that are not settings yet: type a code and press Enter.", "experimental", "code", "codes", "easter egg", "secret", "cheat")
        }
        page(SettingsPage.DIAGNOSTICS) {
            setting("Diagnostics", "Checks that yt-dlp, mpv and storage are working, for when something is not.", "troubleshoot", "problems", "debug", "logs", "help", "crash", "report", "error", anchor = null)
        }
    }

    private fun MutableList<IndexedSetting>.page(page: SettingsPage, entries: PageEntries.() -> Unit) {
        PageEntries(page, this).entries()
    }

    /** What is found on [destination], a page outside Settings, whose own settings are on [settingsOn]. */
    private fun MutableList<IndexedSetting>.outside(destination: Destination, settingsOn: SettingsPage, entries: PageEntries.() -> Unit) {
        PageEntries(settingsOn, this, destination).entries()
    }

    private class PageEntries(private val page: SettingsPage, val out: MutableList<IndexedSetting>, private val destination: Destination? = null) {
        /** A setting called [title], drawn on the page under [anchor] -- its own name unless said otherwise. */
        fun setting(title: String, description: String, vararg keywords: String, anchor: String? = title, onlyWhen: String? = null) {
            out += IndexedSetting(
                page,
                // A page outside Settings opens at its top: it has no settings of its own to light up.
                anchor.takeIf { destination == null }?.let { t(it) },
                SettingEntry(
                    id = "${destination?.name ?: page.name}:$title",
                    title = t(title),
                    section = destination?.sidebarLabel() ?: page.path,
                    description = t(description),
                    // Found by its English name too, whatever the language.
                    keywords = if (t(title) == title) keywords.toList() else keywords.toList() + title,
                ),
                onlyWhen?.let { t(it) },
                destination,
            )
        }
    }
}
