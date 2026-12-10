package app.noctorium.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.core.Destination
import app.noctorium.playback.PlaybackState
import app.noctorium.playback.PlaybackStatus
import app.noctorium.playback.QueueState
import app.noctorium.playback.RepeatMode
import app.noctorium.settings.BarElement
import app.noctorium.settings.BarItem
import app.noctorium.settings.BarProgress
import app.noctorium.settings.BarZone
import app.noctorium.settings.CustomNowPlaying
import app.noctorium.settings.CustomPlayerBar
import app.noctorium.settings.NoctoriumPreferences
import app.noctorium.settings.NowPlayingBlock
import app.noctorium.settings.PartSize
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.skinShape

/*
 * The player bar the listener builds, and the editors for it and for Now playing. See PlayerEditor.kt in Base; the
 * Now playing it builds is drawn by NowPlayingHero's CUSTOM arrangement.
 */

/** The bar as its editor has it: three places in a row, each part in its place's order, and the progress line. */
@Composable
internal fun CustomPlayerBarView(bar: CustomPlayerBar, queue: QueueState, playback: PlaybackState, state: AppState) {
    val preferences = state.settings.collectAsState().value.preferences
    val current = queue.current
    val line: @Composable () -> Unit = {
        PlaybackProgressBar(playback, state::seekTo, Modifier.fillMaxWidth().padding(horizontal = 18.dp), preferences.progressBarStyle, preferences.timeDisplay)
    }
    Surface(
        color = if (LocalInGlass.current) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().clickable(enabled = current != null, onClickLabel = "Open now playing") { state.navigate(Destination.NOW_PLAYING) },
    ) {
        Column {
            if (bar.progress == BarProgress.TOP) line()
            Row(Modifier.fillMaxWidth().height(bar.height.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    bar.inZone(BarZone.START).forEach { BarPart(it, bar, queue, playback, state, weighted = true) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    bar.inZone(BarZone.CENTRE).forEach { BarPart(it, bar, queue, playback, state, weighted = false) }
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    bar.inZone(BarZone.END).forEach { BarPart(it, bar, queue, playback, state, weighted = true) }
                }
            }
            if (bar.progress == BarProgress.BOTTOM) line()
        }
    }
}

@Composable
private fun RowScope.BarPart(item: BarItem, bar: CustomPlayerBar, queue: QueueState, playback: PlaybackState, state: AppState, weighted: Boolean) {
    val scale = item.size.scale
    val icon = (22 * scale).dp
    val track = queue.current
    val lit = MaterialTheme.colorScheme.primary
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    when (item.element) {
        BarElement.COVER -> {
            val side = (bar.height * .7f * scale).coerceAtMost(bar.height - 8f).dp
            if (track != null) RemoteArtwork(track.artworkUrl, track.provider, Modifier.size(side).clip(skinShape(RoundedCornerShape(10.dp))))
            Spacer(Modifier.width(12.dp))
        }
        BarElement.TITLE -> Column(if (weighted) Modifier.weight(1f) else Modifier.widthIn(max = 220.dp)) {
            Text(track?.title ?: "Nothing playing", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = (14 * scale).sp)
            Text(track?.artistLine.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis, color = quiet, fontSize = (12 * scale).sp)
        }
        BarElement.LIKE -> track?.let { LikeButton(it, state, size = (36 * scale).dp) }
        BarElement.SHUFFLE -> IconButton(state::toggleShuffle) { Icon(Icons.Default.Shuffle, "Shuffle", Modifier.size(icon), tint = if (queue.shuffleEnabled) lit else quiet) }
        BarElement.PREVIOUS -> IconButton(state::previous) { Icon(Icons.Default.SkipPrevious, "Previous track", Modifier.size(icon)) }
        BarElement.PLAY -> FilledIconButton(state::togglePlayback, Modifier.size((44 * scale).dp), enabled = track != null) {
            if (playback.status == PlaybackStatus.RESOLVING) CircularProgressIndicator(Modifier.size(icon), strokeWidth = 2.dp)
            else PlayPauseIcon(playback.isPlaying, Modifier.size((26 * scale).dp))
        }
        BarElement.NEXT -> IconButton(state::next, enabled = queue.hasNext) { Icon(Icons.Default.SkipNext, "Next track", Modifier.size(icon)) }
        BarElement.REPEAT -> IconButton(state::cycleRepeat) {
            Icon(
                if (queue.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                when (queue.repeatMode) { RepeatMode.OFF -> "Repeat off"; RepeatMode.ALL -> "Repeat all"; RepeatMode.ONE -> "Repeat one" },
                Modifier.size(icon),
                tint = if (queue.repeatMode != RepeatMode.OFF) lit else quiet,
            )
        }
        BarElement.TIME -> Text(
            "${formatPlaybackTime(playback.positionMs)} / ${if (playback.durationMs > 0) formatPlaybackTime(playback.durationMs) else "--:--"}",
            fontSize = (12 * scale).sp, color = quiet, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

// --- The editors ---

@Composable
internal fun PlayerBarEditorCard(preferences: NoctoriumPreferences, state: AppState) {
    val bar = preferences.customPlayerBar.normalised()
    SettingsPanelCard {
        CardHeading(Icons.Default.Tune, "Edit the player bar")
        Spacer(Modifier.height(8.dp))
        ToggleRow("Use my own player bar", "In place of the layout chosen above, built here part by part.", bar.on) { on -> state.editPlayerBar { copy(on = on) } }
        // The bar itself, on the song playing: what is changed below is seen here at once.
        Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, ink(.1f)), modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            CustomPlayerBarView(bar, state.shownQueue.collectAsState().value, state.shownPlayback.collectAsState().value, state)
        }
        Text("Height", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Slider(bar.height.toFloat(), { h -> state.editPlayerBar { copy(height = h.toInt()) } }, valueRange = CustomPlayerBar.LOWEST.toFloat()..CustomPlayerBar.HIGHEST.toFloat())
        ChoiceRow("Progress", BarProgress.entries, bar.progress, { it.displayName }) { p -> state.editPlayerBar { copy(progress = p) } }
        BarZone.entries.forEach { zone ->
            Text(zone.displayName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            val here = bar.items.filter { it.zone == zone }
            here.forEachIndexed { i, item ->
                EditorRow(
                    item.element.displayName, item.shown, { on -> state.editPlayerBar { with(item.element) { copy(shown = on) } } },
                    item.size, { s -> state.editPlayerBar { with(item.element) { copy(size = s) } } },
                    up = if (i > 0) ({ state.editPlayerBar { moved(item.element, -1) } }) else null,
                    down = if (i < here.lastIndex) ({ state.editPlayerBar { moved(item.element, 1) } }) else null,
                    elsewhere = BarZone.entries.filter { it != zone }.map { other -> other.displayName to { state.editPlayerBar { with(item.element) { copy(zone = other) } } } },
                )
            }
        }
        TextButton({ state.editPlayerBar { CustomPlayerBar(on = on) } }) { Text("As it was", fontSize = 12.sp) }
    }
}

@Composable
internal fun NowPlayingEditorCard(preferences: NoctoriumPreferences, state: AppState) {
    val layout = preferences.customNowPlaying.normalised()
    SettingsPanelCard {
        CardHeading(Icons.Default.Tune, "Edit Now playing")
        Spacer(Modifier.height(8.dp))
        ToggleRow("Use my own Now playing", "In place of the layout chosen above: these parts, in this order, top to bottom. The cover takes whatever room the rest leave.", layout.on) { on -> state.editNowPlaying { copy(on = on) } }
        layout.blocks.forEachIndexed { i, item ->
            EditorRow(
                item.block.displayName, item.shown, { on -> state.editNowPlaying { with(item.block) { copy(shown = on) } } },
                item.size.takeIf { item.block in SIZED }, { s -> state.editNowPlaying { with(item.block) { copy(size = s) } } },
                up = if (i > 0) ({ state.editNowPlaying { moved(item.block, -1) } }) else null,
                down = if (i < layout.blocks.lastIndex) ({ state.editNowPlaying { moved(item.block, 1) } }) else null,
            )
        }
        TextButton({ state.editNowPlaying { CustomNowPlaying(on = on) } }) { Text("As it was", fontSize = 12.sp) }
    }
}

/** The blocks that come in sizes; the rest are as tall as what is in them. */
private val SIZED = setOf(NowPlayingBlock.COVER, NowPlayingBlock.TITLE, NowPlayingBlock.LYRICS, NowPlayingBlock.UP_NEXT, NowPlayingBlock.VISUALISER)

/** One part: shown or not, earlier or later, its size, and the other places it can go. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorRow(
    name: String, shown: Boolean, show: (Boolean) -> Unit, size: PartSize?, resize: (PartSize) -> Unit,
    up: (() -> Unit)?, down: (() -> Unit)?, elsewhere: List<Pair<String, () -> Unit>> = emptyList(),
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Switch(shown, show, Modifier.padding(end = 12.dp))
        Text(name, fontSize = 13.sp, modifier = Modifier.width(140.dp), color = if (shown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (shown) {
                size?.let { now -> PartSize.entries.forEach { s -> FilterChip(now == s, { resize(s) }, { Text(s.displayName, fontSize = 11.sp) }) } }
                elsewhere.forEach { (where, go) -> FilterChip(false, go, { Text("To the ${where.lowercase()}", fontSize = 11.sp) }) }
            }
        }
        IconButton({ up?.invoke() }, enabled = up != null) { Icon(Icons.Default.KeyboardArrowUp, "Move $name earlier") }
        IconButton({ down?.invoke() }, enabled = down != null) { Icon(Icons.Default.KeyboardArrowDown, "Move $name later") }
    }
}
