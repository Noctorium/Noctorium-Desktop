package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.domain.Artist
import app.noctorium.domain.ProviderType
import app.noctorium.domain.Track
import app.noctorium.playback.PlaybackState
import app.noctorium.playback.PlaybackStatus
import app.noctorium.playback.QueueState
import app.noctorium.settings.BarElement
import app.noctorium.settings.BarItem
import app.noctorium.settings.BarZone
import app.noctorium.settings.BlockItem
import app.noctorium.settings.NowPlayingZone
import app.noctorium.settings.ChoiceOption
import app.noctorium.settings.ColourOption
import app.noctorium.settings.CustomNowPlaying
import app.noctorium.settings.CustomPlayerBar
import app.noctorium.settings.EDITOR_SWATCHES
import app.noctorium.settings.EditHistory
import app.noctorium.settings.EditorOption
import app.noctorium.settings.EditorPreset
import app.noctorium.settings.NoctoriumPreferences
import app.noctorium.settings.NowPlayingBlock
import app.noctorium.settings.NumberOption
import app.noctorium.settings.ToggleOption
import app.noctorium.settings.barPartOptions
import app.noctorium.settings.nowPlayingBackdrop
import app.noctorium.settings.nowPlayingBlockOptions
import app.noctorium.settings.nowPlayingOptions
import app.noctorium.settings.playerBarOptions
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.ScreenTitle
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * The two editor pages, each a whole page of Settings: the player bar's and Now playing's. At the top, the thing itself
 * -- drawn by the very composables the window draws it with, on the song playing or a sample one -- where a click picks
 * the part to change. Under it, on the left, the parts, dragged to where they go or into the tray to put them away; on
 * the right, what can be changed about the part picked, or about the whole when none is. The model is PlayerEditor.kt
 * in Base, and what can be changed about each part is PlayerEditorOptions.kt there; the phone's pages are the same.
 */

internal enum class PlayerEditorKind(title: String, val page: SettingsPage) {
    BAR("Customize player bar", SettingsPage.PLAYER_BAR),
    NOW_PLAYING("Customize Now playing", SettingsPage.NOW_PLAYING),
    ;

    private val titleInEnglish = title
    val title: String get() = t(titleInEnglish)
}

/** Opens an editor page, from the cards on the Player bar and Now playing pages; set by Settings. */
internal val LocalOpenEditor = staticCompositionLocalOf<(PlayerEditorKind) -> Unit> { {} }

/** The card at the top of the Player bar page: on or off, and the way into its page. */
@Composable
internal fun PlayerBarEditorCard(preferences: NoctoriumPreferences, state: AppState) = EditorEntryCard(
    t("Your own player bar"), t("Build the bar part by part: what is on it, where, how big and in which colour, on a face of its own."),
    preferences.customPlayerBar.on, { on -> state.editPlayerBar { copy(on = on) } }, PlayerEditorKind.BAR,
)

/** The card at the top of the Now playing page: on or off, and the way into its page. */
@Composable
internal fun NowPlayingEditorCard(preferences: NoctoriumPreferences, state: AppState) = EditorEntryCard(
    t("Your own Now playing"), t("Build Now playing block by block, top to bottom, with a background of its own."),
    preferences.customNowPlaying.on, { on -> state.editNowPlaying { copy(on = on) } }, PlayerEditorKind.NOW_PLAYING,
)

@Composable
private fun EditorEntryCard(title: String, about: String, on: Boolean, turn: (Boolean) -> Unit, kind: PlayerEditorKind) {
    val open = LocalOpenEditor.current
    SettingsPanelCard {
        CardHeading(Icons.Default.Tune, kind.title)
        Spacer(Modifier.height(8.dp))
        ToggleRow(if (kind == PlayerEditorKind.BAR) t("Use my own player bar") else t("Use my own Now playing"), about, on, change = turn)
        Spacer(Modifier.height(8.dp))
        Button({ open(kind) }) {
            Icon(Icons.Default.Edit, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(kind.title)
        }
    }
}

/** A song for the preview while nothing is playing. */
private val SAMPLE = Track(
    provider = ProviderType.YOUTUBE_MUSIC, id = "editor-preview", title = "Your song", sourceUrl = "",
    artists = listOf(Artist("editor-preview", "The artist", ProviderType.YOUTUBE_MUSIC)), durationMs = 214_000,
)

/** What the preview plays: the song playing, or the sample paused partway through. */
@Composable
private fun previewPlaying(state: AppState): Pair<QueueState, PlaybackState> {
    val queue = state.shownQueue.collectAsState().value
    val playback = state.shownPlayback.collectAsState().value
    if (queue.current != null) return queue to playback
    return QueueState(tracks = listOf(SAMPLE), currentIndex = 0) to PlaybackState(status = PlaybackStatus.PAUSED, track = SAMPLE, positionMs = 72_000, durationMs = 214_000)
}

/** The edits, kept to be undone; changing anything turns the thing on, since nobody builds a bar to keep it put away. */
private class EditorSession<T>(val read: () -> T, val write: ((T) -> T) -> Unit, val turnOn: (T) -> T) {
    val history = EditHistory<T>()
    var version by mutableIntStateOf(0)

    fun edit(key: String?, switch: Boolean = false, change: (T) -> T) {
        history.record(read(), key)
        write { if (switch) change(it) else turnOn(change(it)) }
        version++
    }

    fun undo() = history.undo(read())?.let { before -> write { before }; version++ }
    fun redo() = history.redo(read())?.let { after -> write { after }; version++ }
}

/** One of the two editor pages; its arrow goes back to the page it was opened from. */
@Composable
internal fun PlayerEditorPage(kind: PlayerEditorKind, state: AppState, back: () -> Unit) {
    when (kind) {
        PlayerEditorKind.BAR -> BarEditor(state, back)
        PlayerEditorKind.NOW_PLAYING -> NowPlayingEditor(state, back)
    }
}

private const val TRAY = "tray"

@Composable
private fun BarEditor(state: AppState, back: () -> Unit) {
    val preferences = state.settings.collectAsState().value.preferences
    val bar = preferences.customPlayerBar.normalised()
    val session = remember { EditorSession({ state.settings.value.preferences.customPlayerBar.normalised() }, { change -> state.editPlayerBar { change(this) } }) { it.copy(on = true) } }
    var picked by remember { mutableStateOf<Int?>(null) }
    val item = picked?.let { bar.items.getOrNull(it) }
    fun drop(index: Int, lane: String, at: Int) {
        val element = bar.items.getOrNull(index)?.element
        session.edit(null) { b ->
            if (lane == TRAY) b.hide(index) else lane.split(':').let { (zone, line) -> b.moveTo(index, BarZone.valueOf(zone), at, line.toInt()) }
        }
        val after = state.settings.value.preferences.customPlayerBar.normalised()
        picked = element?.takeIf { !it.repeatable }?.let { e -> after.items.indexOfFirst { it.element == e }.takeIf { it >= 0 } }
    }

    EditorScaffold(PlayerEditorKind.BAR, session, back, preview = {
        val (queue, playback) = previewPlaying(state)
        PartPicker(picked, { picked = it }, bar) {
            val glass = LocalInGlass.current
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(BorderStroke(1.dp, ink(.1f)), RoundedCornerShape(12.dp))) {
                CompositionLocalProvider(LocalInGlass provides glass) { CustomPlayerBarView(bar, queue, playback, state) }
            }
        }
    }, parts = {
        EditorOnSwitch(t("Use my own player bar"), bar.on) { on -> session.edit(null, switch = true) { it.copy(on = on) } }
        Presets(CustomPlayerBar.PRESETS.filter { it.shownOn(phone = false) }) { preset -> session.edit(null) { preset.value }; picked = null }
        SectionTitle(t("Parts"), t("Drag a part from the tray onto the bar -- the seek bar too -- or between places and rows. Click one to change it."))
        fun chips(parts: List<IndexedValue<BarItem>>) = parts.map { (i, it) -> BoardChip(i, it.element.displayName, barIcon(it.element)) }
        DragBoard(
            lanes = listOf(BoardLane(TRAY, t("Not shown -- drag onto the bar"), chips(bar.hidden.filter { it.value.element.availableOn(phone = false) }))) +
                (0 until bar.boardLines).flatMap { line ->
                    BarZone.entries.map { zone ->
                        BoardLane("${zone.name}:$line", if (line == 0) zone.displayName else t("{0}, row {1}", zone.displayName, line + 1), chips(bar.placed(zone, line)), group = line)
                    }
                },
            picked = picked, pick = { picked = it }, drop = ::drop,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            TextButton({ session.edit(null) { it.add(BarElement.SPACER, BarZone.START) } }) { Text(t("+ Space"), fontSize = 12.sp) }
            TextButton({ session.edit(null) { it.add(BarElement.DIVIDER, BarZone.START) } }) { Text(t("+ Divider"), fontSize = 12.sp) }
        }
        TextButton({ session.edit(null) { CustomPlayerBar.of(state.settings.value.preferences.playerBarStyle) }; picked = null }) {
            Text(t("Start again from the bar I use now ({0})", preferences.playerBarStyle.displayName), fontSize = 12.sp)
        }
    }) {
        if (item != null && picked != null) {
            val index = picked!!
            Inspector(item.element.displayName, item, barPartOptions(item.element), { key, f -> session.edit("$index:$key") { it.with(index, f) } }, done = { picked = null }) {
                TextButton({ session.edit(null) { it.hide(index) }; picked = null }) { Text(if (item.element.repeatable) t("Take out") else t("Put away"), fontSize = 12.sp) }
            }
        } else {
            Inspector(t("The whole bar"), bar, playerBarOptions(), { key, f -> session.edit(key, change = f) })
        }
    }
}

@Composable
private fun NowPlayingEditor(state: AppState, back: () -> Unit) {
    val preferences = state.settings.collectAsState().value.preferences
    val layout = preferences.customNowPlaying.normalised()
    val session = remember { EditorSession({ state.settings.value.preferences.customNowPlaying.normalised() }, { change -> state.editNowPlaying { change(this) } }) { it.copy(on = true) } }
    var picked by remember { mutableStateOf<Int?>(null) }
    val item = picked?.let { layout.blocks.getOrNull(it) }
    fun drop(index: Int, lane: String, at: Int) {
        val block = layout.blocks.getOrNull(index)?.block
        session.edit(null) { l -> if (lane == TRAY) l.hide(index) else l.moveTo(index, NowPlayingZone.valueOf(lane), at) }
        val after = state.settings.value.preferences.customNowPlaying.normalised()
        picked = block?.takeIf { !it.repeatable }?.let { b -> after.blocks.indexOfFirst { it.block == b }.takeIf { it >= 0 } }
    }

    EditorScaffold(PlayerEditorKind.NOW_PLAYING, session, back, preview = { NowPlayingPreview(state, preferences, layout, picked) { picked = it } }, parts = {
        EditorOnSwitch(t("Use my own Now playing"), layout.on) { on -> session.edit(null, switch = true) { it.copy(on = on) } }
        Presets(CustomNowPlaying.PRESETS) { preset -> session.edit(null) { preset.value }; picked = null }
        SectionTitle(t("Blocks"), t("Laid out like the screen: drag a block into the top, a column or the foot, top to bottom in each. Click one to change it."))
        fun chips(blocks: List<IndexedValue<BlockItem>>) = blocks.map { (i, it) -> BoardChip(i, it.block.displayName, blockIcon(it.block)) }
        DragBoard(
            lanes = listOf(
                BoardLane(TRAY, t("Not shown -- drag onto the screen"), chips(layout.hidden.filter { it.value.block.availableOn(phone = false) })),
                BoardLane(NowPlayingZone.TOP.name, t("Across the top"), chips(layout.placed(NowPlayingZone.TOP)), vertical = true),
            ) + listOf(NowPlayingZone.LEFT, NowPlayingZone.MIDDLE, NowPlayingZone.RIGHT).map { zone ->
                BoardLane(zone.name, zone.displayName, chips(layout.placed(zone)), vertical = true, group = 0)
            } + BoardLane(NowPlayingZone.BOTTOM.name, t("Across the foot"), chips(layout.placed(NowPlayingZone.BOTTOM)), vertical = true),
            picked = picked, pick = { picked = it }, drop = ::drop,
        )
        TextButton({ session.edit(null) { it.add(NowPlayingBlock.SPACER) } }, Modifier.padding(vertical = 6.dp)) { Text(t("+ Space"), fontSize = 12.sp) }
        val using = preferences.desktop.nowPlaying.layout
        TextButton({ session.edit(null) { CustomNowPlaying.of(using) ?: CustomNowPlaying(on = true).normalised() }; picked = null }) {
            Text(t("Start again from the Now playing I use now ({0})", using.displayName), fontSize = 12.sp)
        }
    }) {
        if (item != null && picked != null) {
            val index = picked!!
            Inspector(item.block.displayName, item, nowPlayingBlockOptions(item.block, desktop = true), { key, f -> session.edit("$index:$key") { it.with(index, f) } }, done = { picked = null }) {
                TextButton({ session.edit(null) { it.hide(index) }; picked = null }) { Text(if (item.block.repeatable) t("Take out") else t("Put away"), fontSize = 12.sp) }
            }
        } else {
            Inspector(t("The whole screen"), layout, nowPlayingOptions(desktop = true), { key, f -> session.edit(key, change = f) })
        }
    }
}

/** The page: where it is, undo and redo, the preview kept in sight, and under it the parts beside the inspector. */
@Composable
private fun <T> EditorScaffold(
    kind: PlayerEditorKind, session: EditorSession<T>, back: () -> Unit,
    preview: @Composable () -> Unit, parts: @Composable ColumnScope.() -> Unit, inspector: @Composable ColumnScope.() -> Unit,
) {
    @Suppress("UNUSED_VARIABLE") val changes = session.version // read, so undo and redo follow the history
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Back to {0}", kind.page.title)) }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(t("Settings  ›  {0}  ›  {1}", kind.page.section.title, kind.page.title), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable(onClick = back))
                ScreenTitle(kind.title, 28.sp)
            }
            IconButton(session::undo, enabled = session.history.canUndo) { Icon(Icons.AutoMirrored.Filled.Undo, t("Undo")) }
            IconButton(session::redo, enabled = session.history.canRedo) { Icon(Icons.AutoMirrored.Filled.Redo, t("Redo")) }
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .35f)).padding(16.dp),
            contentAlignment = Alignment.Center,
        ) { preview() }
        Spacer(Modifier.height(14.dp))
        // In a narrow window the inspector gives up width, so the parts column keeps room for its words.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val side = (maxWidth * .45f).coerceAtMost(380.dp)
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = chromeBottom()), content = parts)
                Surface(
                    shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .3f),
                    modifier = Modifier.width(side).fillMaxHeight().padding(bottom = chromeBottom()),
                ) { Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), content = inspector) }
            }
        }
    }
}

@Composable
private fun EditorOnSwitch(title: String, on: Boolean, turn: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(if (on) t("In use. Changing anything here keeps it in use.") else t("Off: changing anything here turns it on."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        Switch(on, turn)
    }
}

@Composable
private fun SectionTitle(title: String, about: String) {
    Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp))
    Text(about, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun <T> Presets(presets: List<EditorPreset<T>>, use: (EditorPreset<T>) -> Unit) {
    SectionTitle(t("Start from"), t("A ready-made one to change from."))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { preset ->
            Surface(
                onClick = { use(preset) }, shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f), modifier = Modifier.width(170.dp),
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text(preset.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(preset.about, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 2)
                }
            }
        }
    }
}

/**
 * [content], the real bar or Now playing, under a layer that takes every click for itself: a click picks the part under
 * it, the smallest where parts hold others, and the part picked is outlined. Nothing in the preview is pressed.
 */
@Composable
private fun PartPicker(picked: Int?, pick: (Int?) -> Unit, keyedOn: Any, content: @Composable () -> Unit) {
    val parts = remember(keyedOn) { mutableStateMapOf<Int, Rect>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val outline = MaterialTheme.colorScheme.primary
    Box(Modifier.onGloballyPositioned { origin = it.positionInRoot() }, contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalEditorParts provides { index, rect -> parts[index] = rect }) { content() }
        Box(
            Modifier.matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures { at ->
                        val root = origin + at
                        pick(parts.entries.filter { it.value.contains(root) }.minByOrNull { it.value.width * it.value.height }?.key)
                    }
                }
                .drawWithContent {
                    drawContent()
                    val rect = picked?.let { parts[it] } ?: return@drawWithContent
                    drawRoundRect(outline, topLeft = rect.topLeft - origin, size = rect.size, cornerRadius = CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx()))
                },
        )
    }
}

/** Now playing at a window's size, made small: the very layout, so every block sits where it will. */
@Composable
private fun NowPlayingPreview(state: AppState, preferences: NoctoriumPreferences, layout: CustomNowPlaying, picked: Int?, pick: (Int?) -> Unit) {
    val (queue, playback) = previewPlaying(state)
    val track = queue.current ?: SAMPLE
    val width = 1180.dp
    val height = 760.dp
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val scale = minOf(maxWidth / width, 340.dp / height)
        Box(Modifier.size(width * scale, height * scale).clip(RoundedCornerShape(12.dp)).border(BorderStroke(1.dp, ink(.12f)), RoundedCornerShape(12.dp))) {
            PartPicker(picked, pick, layout) {
                Box(
                    Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(width, height)
                        .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, 0f) }
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    if (!CustomNowPlayingBackground(layout, track)) NowPlayingBackground(track, preferences.nowPlayingBackdrop, state, preferences.visualiser)
                    NowPlayingHero(track, playback, state, HeroArrangement.CUSTOM, {}, Modifier.fillMaxSize(), queue.hasNext)
                }
            }
        }
    }
}

/** A part as the board shows it. */
private class BoardChip(val index: Int, val label: String, val icon: ImageVector)

/**
 * A row of parts parts can be dragged into: a place on the bar, a place on the screen, or the tray. Lanes one after
 * another with the same [group] sit side by side, as the bar's places and the screen's columns do.
 */
private class BoardLane(val key: String, val title: String, val chips: List<BoardChip>, val vertical: Boolean = false, val group: Int? = null)

/**
 * The parts, by where they are: dragged, a part follows the pointer and lands where it is let go -- before the part it
 * is let go over, or at the end -- in whichever lane it is over. Drawn beside the pointer while it moves; the part
 * itself waits, faded, where it was.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DragBoard(lanes: List<BoardLane>, picked: Int?, pick: (Int) -> Unit, drop: (Int, String, Int) -> Unit) {
    // Each chip's layout, live, so a place asked for is where the chip is now and never where it was a move ago.
    val chips = remember { mutableMapOf<Int, LayoutCoordinates>() }
    // Not clipped: a chip scrolled out of sight while held still says where it really is.
    fun rectOf(index: Int) = chips[index]?.takeIf { it.isAttached }?.let { Rect(it.positionInRoot(), it.size.toSize()) }
    val laneRects = remember { mutableStateMapOf<String, Rect>() }
    var held by remember { mutableStateOf<BoardChip?>(null) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val over = held?.let { laneRects.entries.firstOrNull { it.value.contains(pointer) }?.key }

    // The drag handlers outlive a recomposition (they are keyed on the chip), so they read the board as it is now.
    val lanesNow by rememberUpdatedState(lanes)
    val dropNow by rememberUpdatedState(drop)

    fun letGo() {
        val chip = held ?: return
        held = null
        val lane = lanesNow.firstOrNull { laneRects[it.key]?.contains(pointer) == true } ?: return
        val others = lane.chips.filter { it.index != chip.index }.mapNotNull { c -> rectOf(c.index) }
        val at = others.count { r ->
            if (lane.vertical) r.center.y < pointer.y
            else r.bottom < pointer.y || (abs(r.center.y - pointer.y) < r.height / 2 && r.center.x < pointer.x)
        }
        dropNow(chip.index, lane.key, at)
    }

    Box(Modifier.fillMaxWidth().onGloballyPositioned { origin = it.positionInRoot() }) {
        // Lanes of one group side by side; the rest each across the board.
        val blocks = lanes.fold(mutableListOf<MutableList<BoardLane>>()) { acc, lane ->
            if (lane.group != null && acc.lastOrNull()?.first()?.group == lane.group) acc.last().add(lane) else acc.add(mutableListOf(lane))
            acc
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            blocks.forEach { block ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    block.forEach { lane -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(lane.title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                val lit = over == lane.key
                val laneModifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    .onGloballyPositioned { laneRects[lane.key] = it.boundsInRoot() }
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (lane.key == TRAY) .25f else .5f))
                    .border(BorderStroke(if (lit) 2.dp else 1.dp, if (lit) MaterialTheme.colorScheme.primary else ink(.12f)), RoundedCornerShape(12.dp))
                    .padding(8.dp)
                val chip: @Composable (BoardChip) -> Unit = { c ->
                    Chip(
                        c, picked == c.index, held?.index == c.index,
                        Modifier
                            .onGloballyPositioned { chips[c.index] = it }
                            .pointerInput(c.index, lane.key) {
                                detectDragGestures(
                                    onDragStart = { at -> held = c; pointer = rectOf(c.index)?.topLeft?.plus(at) ?: at },
                                    onDrag = { change, _ -> change.consume(); pointer = rectOf(c.index)?.topLeft?.plus(change.position) ?: pointer },
                                    onDragEnd = ::letGo,
                                    onDragCancel = { held = null },
                                )
                            }
                            .clickable { pick(c.index) },
                    )
                }
                if (lane.vertical) {
                    Column(laneModifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        lane.chips.forEach { key(it.index) { chip(it) } }
                        if (lane.chips.isEmpty()) EmptyLane()
                    }
                } else {
                    FlowRow(laneModifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        lane.chips.forEach { key(it.index) { chip(it) } }
                        if (lane.chips.isEmpty()) EmptyLane()
                    }
                }
                    } }
                }
            }
        }
        held?.let { chip ->
            Box(Modifier.offset { (pointer - origin - Offset(24.dp.toPx(), 18.dp.toPx())).let { IntOffset(it.x.roundToInt(), it.y.roundToInt()) } }) {
                Chip(chip, picked = true, faded = false, modifier = Modifier.graphicsLayer { scaleX = 1.06f; scaleY = 1.06f; shadowElevation = 12f })
            }
        }
    }
}

@Composable
private fun EmptyLane() = Text(t("Drop parts here"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(8.dp))

@Composable
private fun Chip(chip: BoardChip, picked: Boolean, faded: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        contentColor = if (picked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, if (picked) MaterialTheme.colorScheme.primary else ink(.14f)),
        modifier = modifier.alpha(if (faded) .35f else 1f),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.DragIndicator, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            Icon(chip.icon, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(chip.label, fontSize = 12.sp)
        }
    }
}

/** What can be changed about [value], under its name. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ColumnScope.Inspector(
    title: String, value: T, options: List<EditorOption<T>>, change: (String, (T) -> T) -> Unit, // as a change, so changes in one frame build on each other
    done: (() -> Unit)? = null, actions: @Composable () -> Unit = {},
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        actions()
        done?.let { TextButton(it) { Text(t("Done"), fontSize = 12.sp) } }
    }
    Text(
        if (done == null) t("Click a part in the picture above, or on the left, to change it.") else t("Click empty space in the picture to change the whole again."),
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp,
    )
    HorizontalDivider(Modifier.padding(vertical = 10.dp))
    if (options.none { it.shownFor(value) }) Text(t("Nothing to change about this one but where it goes."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    options.filter { it.shownFor(value) }.forEach { option ->
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            when (option) {
                is ChoiceOption -> {
                    OptionName(option.name)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        option.labels.forEachIndexed { i, label ->
                            FilterChip(option.chosen(value) == i, { change(option.key) { option.pick(it, i) } }, { Text(label, fontSize = 11.sp) })
                        }
                    }
                }
                is NumberOption -> {
                    val now = option.get(value)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OptionName(option.name, Modifier.weight(1f))
                        Text(if (now == null) "" else "$now ${option.unit}".trim(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    option.auto?.let { auto ->
                        FilterChip(now == null, { change(option.key) { option.set(it, if (option.get(it) == null) option.fallback else null) } }, { Text(auto, fontSize = 11.sp) })
                    }
                    if (now != null) {
                        Slider(now.toFloat(), { v -> change(option.key) { option.set(it, v.roundToInt()) } }, valueRange = option.range.first.toFloat()..option.range.last.toFloat())
                    }
                }
                is ToggleOption -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        OptionName(option.name)
                        Text(option.about, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Switch(option.get(value), { on -> change(option.key) { option.set(it, on) } })
                }
                is ColourOption -> {
                    OptionName(option.name)
                    ColourChoice(option.get(value)) { argb -> change(option.key) { option.set(it, argb) } }
                }
            }
        }
    }
}

@Composable
private fun OptionName(name: String, modifier: Modifier = Modifier) = Text(name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = modifier.padding(bottom = 4.dp))

/** The swatches, and any colour at all by its hex. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColourChoice(current: Long, pick: (Long) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EDITOR_SWATCHES.forEach { argb ->
            val chosen = argb == current
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(Color(argb))
                    .border(if (chosen) 3.dp else 1.dp, if (chosen) MaterialTheme.colorScheme.primary else ink(.2f), CircleShape)
                    .clickable { pick(argb) },
            )
        }
    }
    var hex by remember(current) { mutableStateOf("#%06X".format(current and 0xFFFFFF)) }
    OutlinedTextField(
        hex,
        { typed ->
            hex = typed
            typed.removePrefix("#").takeIf { it.length == 6 }?.toLongOrNull(16)?.let { pick(0xFF000000 or it) }
        },
        label = { Text(t("Any colour, as #RRGGBB")) }, singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).tracksTyping(),
    )
}

private fun barIcon(element: BarElement): ImageVector = when (element) {
    BarElement.COVER -> Icons.Default.Album
    BarElement.TITLE -> Icons.Default.TextFields
    BarElement.LIKE -> Icons.Default.FavoriteBorder
    BarElement.SHUFFLE -> Icons.Default.Shuffle
    BarElement.PREVIOUS -> Icons.Default.SkipPrevious
    BarElement.PLAY -> Icons.Default.PlayArrow
    BarElement.NEXT -> Icons.Default.SkipNext
    BarElement.REPEAT -> Icons.Default.Repeat
    BarElement.TIME -> Icons.Default.History
    BarElement.VOLUME -> Icons.AutoMirrored.Filled.VolumeUp
    BarElement.LYRICS -> Icons.Default.Lyrics
    BarElement.QUEUE -> Icons.AutoMirrored.Filled.QueueMusic
    BarElement.DEVICES -> Icons.Default.Devices
    BarElement.VISUALISER -> Icons.Default.GraphicEq
    BarElement.SPEED -> Icons.Default.Speed
    BarElement.SLEEP -> Icons.Default.Bedtime
    BarElement.SEEK -> Icons.Default.LinearScale
    BarElement.STOP -> Icons.Default.Stop
    BarElement.ADD -> Icons.AutoMirrored.Filled.PlaylistAdd
    BarElement.MENU -> Icons.Default.MoreVert
    BarElement.CLOCK -> Icons.Default.Schedule
    BarElement.BACK_10 -> Icons.Default.Replay10
    BarElement.FORWARD_10 -> Icons.Default.Forward10
    BarElement.HOME -> Icons.Default.Home
    BarElement.SPACER -> Icons.Default.ViewColumn
    BarElement.DIVIDER -> Icons.Default.MoreVert
}

private fun blockIcon(block: NowPlayingBlock): ImageVector = when (block) {
    NowPlayingBlock.COVER -> Icons.Default.Album
    NowPlayingBlock.TITLE -> Icons.Default.TextFields
    NowPlayingBlock.SEEKBAR -> Icons.Default.LinearScale
    NowPlayingBlock.CONTROLS -> Icons.Default.PlayCircle
    NowPlayingBlock.TOOLS -> Icons.Default.MoreVert
    NowPlayingBlock.LYRICS -> Icons.Default.Lyrics
    NowPlayingBlock.UP_NEXT -> Icons.Default.SkipNext
    NowPlayingBlock.VISUALISER -> Icons.Default.GraphicEq
    NowPlayingBlock.ARTIST -> Icons.Default.PersonAdd
    NowPlayingBlock.INFO -> Icons.Default.LibraryMusic
    NowPlayingBlock.QUEUE -> Icons.AutoMirrored.Filled.QueueMusic
    NowPlayingBlock.VOLUME -> Icons.AutoMirrored.Filled.VolumeUp
    NowPlayingBlock.LIKE -> Icons.Default.FavoriteBorder
    NowPlayingBlock.SPACER -> Icons.Default.ViewColumn
}
