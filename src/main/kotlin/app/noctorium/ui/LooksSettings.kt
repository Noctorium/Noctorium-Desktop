package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.domain.ProviderType
import app.noctorium.settings.HomePlay
import app.noctorium.settings.IconSet
import app.noctorium.settings.NoctoriumPreferences
import app.noctorium.settings.QueueColumn
import app.noctorium.settings.ServiceBadgeStyle
import app.noctorium.settings.AppIconStyle
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toComposeImageBitmap
import app.noctorium.settings.VisualiserStyle
import app.noctorium.ui.icons.DESKTOP_ICON_SETS
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.icons.LocalIconSet
import app.noctorium.ui.icons.onDesktop
import app.noctorium.ui.skins.PreviewedOption
import app.noctorium.ui.skins.RadioButton
import app.noctorium.ui.skins.Surface
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.TextButton
import app.noctorium.ui.skins.skinShape
import app.noctorium.ui.skins.skinned

/*
 * The settings that came with the desktop-music-player look: the icon set, the Playlist layout's visualiser, its
 * table's columns and its status bar, and what a song picked on Home plays after it. Each is one composable here,
 * called from one line on the page it belongs to.
 */

// --- Icons ---

/**
 * The icons each set is shown by in its picker: some of the player's own buttons, and some from the sidebar and the
 * pages, chosen as the ones whose shapes differ most between the sets -- a play button and a skip look much the same
 * in every one of Material's styles, a house and a gear do not.
 */
private val ICON_SAMPLES: List<ImageVector> = listOf(
    Icons.Default.PlayCircle,
    Icons.Default.SkipNext,
    Icons.Default.Shuffle,
    Icons.AutoMirrored.Filled.VolumeUp,
    Icons.Default.Home,
    Icons.Default.Settings,
    Icons.Default.LibraryMusic,
    Icons.Default.Album,
    Icons.Default.Lyrics,
    Icons.AutoMirrored.Filled.QueueMusic,
)

/** The icon set: each one as a row of the buttons it draws, so the choice is made by looking at them. */
@Composable
internal fun IconSetCard(preferences: NoctoriumPreferences, state: AppState) {
    val chosen = preferences.iconSet.onDesktop()
    SettingsPanelCard {
        CardHeading(Icons.Default.Category, t("Icons"))
        Spacer(Modifier.height(6.dp))
        Text(
            t("How every button, menu and page draws its icons. Standard is Noctorium's own; Line is thin strokes in one colour, the way a desktop's own icon theme draws a music player."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(12.dp))
        IconSetPicker(chosen, state::setIconSet)
        Spacer(Modifier.height(16.dp))
        ServiceBadgeStylePicker(preferences.serviceBadgeStyle, state::setServiceBadgeStyle)
        Spacer(Modifier.height(16.dp))
        AppIconPicker(preferences.appIconStyle, state::setAppIconStyle)
    }
}

/** What the App icon choice is called, on the card and in the search. */
internal val APP_ICON: String get() = t("App icon")

/** Noctorium's own icon -- the window's, the taskbar's, the tray's and the mark inside -- each choice shown by itself. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppIconPicker(selected: AppIconStyle, choose: (AppIconStyle) -> Unit) = SettingAnchor(APP_ICON) {
    val sample: @Composable (AppIconStyle) -> Unit = { style ->
        // At 40 dp's own pixels, as everywhere else: the 1024-pixel file shrunk while drawn blurs the new drawing.
        val pixels = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.roundToPx() }
        val painter = remember(style, pixels) { androidx.compose.ui.graphics.painter.BitmapPainter(AppIcon.squareImage(pixels, style).toComposeImageBitmap()) }
        Image(painter, style.displayName, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
    }
    if (skinned()) {
        Column {
            Text("$APP_ICON:", fontSize = 12.sp)
            Spacer(Modifier.height(5.dp))
            AppIconStyle.entries.forEach { style ->
                PreviewedOption(style.displayName, style.description, style == selected, { choose(style) }) { sample(style) }
            }
        }
        return@SettingAnchor
    }
    Column {
        Text(APP_ICON, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppIconStyle.entries.forEach { style ->
                val active = style == selected
                Surface(
                    onClick = { choose(style) },
                    shape = skinShape(RoundedCornerShape(12.dp)),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .55f) else ink(.04f),
                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else ink(.1f)),
                    modifier = Modifier.width(214.dp).fillMaxRowHeight(),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        sample(style)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                style.displayName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(style.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 13.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            t("The window, the taskbar, the tray and the mark inside Noctorium. The installed shortcut keeps the new icon."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
    }
}

/** The sets the desktop offers, each a tile with its name, its icons and what it is. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IconSetPicker(selected: IconSet, choose: (IconSet) -> Unit) {
    // An option button with the icons in a sample well beneath, under a Windows skin.
    if (skinned()) {
        Column {
            DESKTOP_ICON_SETS.forEach { set ->
                PreviewedOption(set.displayName, set.description, set == selected, { choose(set) }) { IconSample(set, 16) }
            }
        }
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DESKTOP_ICON_SETS.forEach { set ->
            val active = set == selected
            Surface(
                onClick = { choose(set) },
                shape = skinShape(RoundedCornerShape(12.dp)),
                color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .55f) else ink(.04f),
                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else ink(.1f)),
                modifier = Modifier.width(214.dp).fillMaxRowHeight(),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        set.displayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    IconSample(set, 18)
                    Spacer(Modifier.height(8.dp))
                    Text(set.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 13.sp)
                }
            }
        }
    }
}

/** A row of the sample icons as [set] draws them, whatever set the rest of the window is in. */
@Composable
private fun IconSample(set: IconSet, size: Int) {
    CompositionLocalProvider(LocalIconSet provides set) {
        Row(horizontalArrangement = Arrangement.spacedBy(if (size > 16) 4.dp else 6.dp), verticalAlignment = Alignment.CenterVertically) {
            ICON_SAMPLES.take(if (size > 16) 8 else 10).forEach { icon ->
                Icon(icon, null, Modifier.size(size.dp), tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// --- Service badges ---

/** What the badges' choice is called, on the card and in the search. */
internal val SERVICE_BADGE_STYLE: String get() = t("Service badge style")

/**
 * How the badges that say where a song comes from are drawn: each choice shown by every service's badge drawn its
 * way, so it is made by looking, as the icon set's is. Beside the icon set because a mark is an icon, though the
 * marks are the services' own and stay as they are whatever set the buttons are in.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ServiceBadgeStylePicker(selected: ServiceBadgeStyle, choose: (ServiceBadgeStyle) -> Unit) = SettingAnchor(SERVICE_BADGE_STYLE) {
    if (skinned()) {
        Column {
            Text("$SERVICE_BADGE_STYLE:", fontSize = 12.sp)
            Spacer(Modifier.height(5.dp))
            ServiceBadgeStyle.entries.forEach { style ->
                PreviewedOption(style.displayName, style.description, style == selected, { choose(style) }) { BadgeSample(style) }
            }
            Spacer(Modifier.height(4.dp))
            ServiceBadgeNote()
        }
        return@SettingAnchor
    }
    Column {
        Text(SERVICE_BADGE_STYLE, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ServiceBadgeStyle.entries.forEach { style ->
                val active = style == selected
                Surface(
                    onClick = { choose(style) },
                    shape = skinShape(RoundedCornerShape(12.dp)),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .55f) else ink(.04f),
                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else ink(.1f)),
                    modifier = Modifier.width(300.dp).fillMaxRowHeight(),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            style.displayName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        BadgeSample(style)
                        Spacer(Modifier.height(8.dp))
                        Text(style.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 13.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        ServiceBadgeNote()
    }
}

/** Where the badges are, and whose the marks are. */
@Composable
private fun ServiceBadgeNote() {
    Text(
        t("The badge on a cover, in a list or beside a song's name that says which service the song is from. The marks are Simple Icons' (CC0), and each is its service's trademark, there only to say which service that is."),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 11.sp,
    )
}

/** Every service's badge as [style] draws it, whatever the badges in the rest of the window are. */
@Composable
private fun BadgeSample(style: ServiceBadgeStyle) {
    CompositionLocalProvider(LocalServiceBadgeStyle provides style) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            ProviderType.entries.forEach { provider -> ProviderBadge(provider, compact = true) }
        }
    }
}

// --- The Playlist layout ---

/**
 * The Playlist layout's own choices: the visualiser beside the title, the table's columns and their order, and the
 * status bar along the foot.
 */
@Composable
internal fun PlaylistLayoutCard(preferences: NoctoriumPreferences, state: AppState) {
    val columns = QueueColumn.normalised(preferences.queueColumns)
    SettingsPanelCard {
        CardHeading(Icons.Default.TableRows, t("Playlist layout"))
        Spacer(Modifier.height(6.dp))
        Text(
            t("For now playing's Playlist layout: the queue as a table, an info bar with a visualiser, and a status bar."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(15.dp))
        ChoiceRow(t("Visualiser"), VisualiserStyle.entries, preferences.visualiser, { it.displayName }, state::setVisualiser)
        ChoiceRow(t("Visualiser on Now playing"), app.noctorium.settings.VisualiserPlace.entries, preferences.visualiserPlace, { it.displayName }, state::setVisualiserPlace)
        Spacer(Modifier.height(6.dp))
        Text(
            preferences.visualiser.description + t(" Drawn from the sound itself, so where the player cannot hear it — ") +
                t("a song Spotify plays in its own app — there is none, and nothing is measured while it is off screen."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(16.dp))
        ToggleChips(
            t("Columns"),
            QueueColumn.entries,
            on = { it in columns },
            name = { it.displayName },
            mark = { column -> (columns.indexOf(column) + 1).takeIf { it > 0 }?.toString() },
        ) { column, on -> state.setQueueColumns(queueColumnsToggled(columns, column, on)) }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                t("Numbered in their order, left to right. Switch one off and on again to send it to the end; the title always stays. A narrow window gives up the service, the album and the number first."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
            )
            TextButton({ state.setQueueColumns(QueueColumn.DEFAULT) }, enabled = columns != QueueColumn.DEFAULT) {
                Text(t("As they were"), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        ToggleRow(
            t("Status bar"),
            t("Along the foot: what is playing, \"Opus, stereo, 48 kHz, 128 kbit/s\", and how far into the whole queue."),
            preferences.statusBar,
            change = state::setStatusBar,
        )
    }
}

/**
 * The columns with [column] switched [on] -- added at the end -- or off. The title cannot be switched off: a table
 * of songs without their names is not one, and taking it out would only put it back first.
 */
internal fun queueColumnsToggled(columns: List<QueueColumn>, column: QueueColumn, on: Boolean): List<QueueColumn> = when {
    column == QueueColumn.TITLE -> columns
    on -> QueueColumn.normalised(columns - column + column)
    else -> QueueColumn.normalised(columns - column)
}

// --- Home ---

/**
 * What a song picked on Home plays after it: autoplay's songs, as a radio started from it, or the rest of the shelf
 * it was on. With autoplay off it is always the shelf, which the choice says rather than offering what cannot be.
 */
@Composable
internal fun HomePlaySetting(preferences: NoctoriumPreferences, state: AppState) = SettingAnchor(t("Playing a song from Home or a search")) {
    Column {
        Text(t("Playing a song from Home or a search"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        HomePlay.entries.forEach { choice ->
            val selected = preferences.homePlay == choice
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = preferences.autoplay) { state.setHomePlay(choice) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.Top,
            ) {
                RadioButton(selected, { state.setHomePlay(choice) }, enabled = preferences.autoplay)
                Column(Modifier.weight(1f).padding(top = 11.dp, bottom = 6.dp).alpha(if (preferences.autoplay) 1f else .45f)) {
                    Text(choice.displayName, fontSize = 13.sp)
                    Text(choice.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
        }
        if (!preferences.autoplay) {
            Text(
                t("With autoplay off, a song from Home or a search plays the songs around it: there is no radio to start."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
        }
    }
}
