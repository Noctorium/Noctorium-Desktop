package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.core.Destination
import app.noctorium.domain.Track
import app.noctorium.playback.PlaybackState
import app.noctorium.playback.PlaybackStatus
import app.noctorium.playback.QueueState
import app.noctorium.playback.RepeatMode
import app.noctorium.settings.BarBackground
import app.noctorium.settings.BarElement
import app.noctorium.settings.BarItem
import app.noctorium.settings.BarProgress
import app.noctorium.settings.BarZone
import app.noctorium.settings.BlockAlign
import app.noctorium.settings.BlockItem
import app.noctorium.settings.CoverShape
import app.noctorium.settings.CustomNowPlaying
import app.noctorium.settings.CustomPlayerBar
import app.noctorium.settings.NowPlayingBackground
import app.noctorium.settings.NowPlayingBlock
import app.noctorium.settings.NowPlayingZone
import app.noctorium.settings.PartColour
import app.noctorium.settings.PartSize
import app.noctorium.settings.PlayStyle
import app.noctorium.settings.TimeShown
import app.noctorium.settings.TitleLines
import app.noctorium.settings.JUMP_MS
import app.noctorium.settings.VerticalPlace
import app.noctorium.settings.queueLength
import app.noctorium.settings.seekWidth
import app.noctorium.settings.spacerHeight
import app.noctorium.settings.spacerWidth
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.StartButton
import app.noctorium.ui.skins.skin
import app.noctorium.ui.skins.rememberClockText
import app.noctorium.ui.skins.skinShape

/*
 * The player bar and Now playing the listener builds in the editor pages (EditorPage.kt), as the window draws them --
 * and as the editor's preview draws them too, the very same composables, so what is seen while editing is what is
 * seen after. See PlayerEditor.kt in Base; the Now playing it builds is laid out by NowPlayingHero's CUSTOM arrangement.
 */

/** Where the editor's preview hears where each part was drawn, by its place in the list; null everywhere else. */
internal val LocalEditorParts = staticCompositionLocalOf<((Int, Rect) -> Unit)?> { null }

/** Says where this part is drawn, for the editor's preview to know what a click was on. */
@Composable
internal fun Modifier.editorPart(index: Int): Modifier {
    val report = LocalEditorParts.current ?: return this
    return onGloballyPositioned { report(index, it.boundsInRoot()) }
}

/** The colour a part was given; null for the theme's own. */
@Composable
internal fun partInk(colour: PartColour, argb: Long, coverUrl: String?): Color? = when (colour) {
    PartColour.THEME -> null
    PartColour.ACCENT -> MaterialTheme.colorScheme.primary
    PartColour.MUTED -> MaterialTheme.colorScheme.onSurfaceVariant
    PartColour.COVER -> rememberArtworkColour(coverUrl)?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    PartColour.CUSTOM -> Color(argb)
}

/** [content] in [ink]: its writing, its icons and what it lights. */
@Composable
internal fun InPartColour(ink: Color?, content: @Composable () -> Unit) {
    if (ink == null) return content()
    MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = ink, onPrimary = inkOn(ink), onSurface = ink), shapes = MaterialTheme.shapes, typography = MaterialTheme.typography) {
        CompositionLocalProvider(LocalContentColor provides ink, content = content)
    }
}

/** Writing that reads on [face]. */
internal fun inkOn(face: Color): Color = if (face.luminance() > .3f) Color(0xFF16171B) else Color.White // past ~.3 dark ink has the higher contrast

/** [content] laid out and drawn [scale] times its size: buttons, writing and room alike. */
@Composable
internal fun ScaledBy(scale: Float, content: @Composable () -> Unit) {
    if (scale == 1f) return content()
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale), content = content)
}

/** Turning slowly while [playing], as a record does; still where motion is turned down. */
@Composable
internal fun Modifier.spinning(on: Boolean, playing: Boolean): Modifier {
    if (!on || !LocalMotion.current) return this
    val angle = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        while (playing) angle.animateTo(angle.value + 360f, tween(12_000, easing = LinearEasing))
    }
    return graphicsLayer { rotationZ = angle.value % 360f }
}

/** The cover's corners at [side]: [standard] is what the window drew before there was a choice. */
internal fun coverShape(shape: CoverShape, standard: Dp) = when (shape) {
    CoverShape.ROUNDED -> RoundedCornerShape(standard)
    CoverShape.SQUARE -> RoundedCornerShape(0.dp)
    CoverShape.CIRCLE -> CircleShape
}

/** The bar as its editor has it: three places in a row, each part in its place's order, on its own face. */
@Composable
internal fun CustomPlayerBarView(bar: CustomPlayerBar, queue: QueueState, playback: PlaybackState, state: AppState) {
    val preferences = state.settings.collectAsState().value.preferences
    val current = queue.current
    val inGlass = LocalInGlass.current
    val raised = MaterialTheme.colorScheme.surfaceContainer
    val face = when (bar.background) {
        BarBackground.THEME -> if (inGlass) Color.Transparent else raised
        BarBackground.COVER_COLOUR -> rememberArtworkColour(current?.artworkUrl)?.let { Color(it) } ?: raised
        BarBackground.BLURRED_COVER -> if (inGlass) Color.Transparent else MaterialTheme.colorScheme.surface
        BarBackground.CLEAR -> Color.Transparent
        BarBackground.CUSTOM -> Color(bar.backgroundArgb)
        BarBackground.COVER_FADE -> if (inGlass) Color.Transparent else raised
    }
    val ink = if (bar.background == BarBackground.COVER_COLOUR || bar.background == BarBackground.CUSTOM) inkOn(face) else LocalContentColor.current
    val coverColour = if (bar.background == BarBackground.COVER_FADE) rememberArtworkColour(current?.artworkUrl)?.let { Color(it) } ?: MaterialTheme.colorScheme.primary else null
    val line: @Composable () -> Unit = {
        val thickness = bar.thickness
        if (thickness == null) {
            PlaybackProgressBar(playback, state::seekTo, Modifier.fillMaxWidth().padding(horizontal = 18.dp), preferences.progressBarStyle, preferences.timeDisplay)
        } else {
            LinearProgressIndicator(
                progress = { if (playback.durationMs > 0) (playback.positionMs.toFloat() / playback.durationMs).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().height(thickness.dp),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
    val outer = if (bar.floating) Modifier.padding(horizontal = bar.margin.dp, vertical = (bar.margin / 2).dp) else Modifier
    // A bar narrower than the window sits in its middle, as the Island does.
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    Surface(
        color = face,
        contentColor = ink,
        shape = RoundedCornerShape(bar.corner.dp),
        shadowElevation = if (bar.floating && !inGlass) 6.dp else 0.dp,
        modifier = outer.then(bar.width?.let { Modifier.widthIn(max = it.dp) } ?: Modifier).fillMaxWidth()
            .clickable(enabled = current != null, onClickLabel = t("Open now playing")) { state.navigate(Destination.NOW_PLAYING) },
    ) {
        Box {
            coverColour?.let { colour ->
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(colour.copy(alpha = .4f), colour.copy(alpha = .12f), Color.Transparent))))
            }
            if (bar.background == BarBackground.BLURRED_COVER && current != null) {
                RemoteArtwork(current.artworkUrl, current.provider, Modifier.matchParentSize().blur(28.dp).graphicsLayer { alpha = .55f })
                Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.surface.copy(alpha = .45f)))
            }
            if (bar.progress == BarProgress.FILL) {
                val fraction = if (playback.durationMs > 0) (playback.positionMs.toFloat() / playback.durationMs).coerceIn(0f, 1f) else 0f
                Box(Modifier.matchParentSize()) { Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(MaterialTheme.colorScheme.primary.copy(alpha = .2f))) }
            }
            Column {
                if (bar.progress == BarProgress.TOP) line()
                Row(Modifier.fillMaxWidth().height(bar.height.dp).padding(horizontal = (bar.padding ?: 18).dp), verticalAlignment = Alignment.CenterVertically) {
                    // The two sides share the room and the middle stays the middle -- unless the title or a space
                    // that fills is in the middle, which then takes it. With nothing in the middle there is no middle
                    // to keep, so a side with nothing in it takes no room.
                    val titled = bar.inZone(BarZone.CENTRE).any { it.element == BarElement.TITLE }
                    val growing = BarZone.entries.filter { zone -> bar.fills(zone) || (zone == BarZone.CENTRE && titled) }
                    val centreEmpty = bar.inZone(BarZone.CENTRE).isEmpty()
                    fun grows(zone: BarZone) = if (BarZone.CENTRE in growing) zone == BarZone.CENTRE else zone != BarZone.CENTRE && !(centreEmpty && bar.inZone(zone).isEmpty())
                    BarZone.entries.forEach { zone ->
                        val lines = bar.lines(zone)
                        val rowHeight = bar.height / lines.size.coerceAtLeast(1)
                        val arrangement = if (zone == BarZone.END) Arrangement.spacedBy(bar.spacing.dp, Alignment.End) else Arrangement.spacedBy(bar.spacing.dp)
                        val across = when {
                            zone == BarZone.END -> Alignment.End
                            zone == BarZone.CENTRE && !titled -> Alignment.CenterHorizontally
                            else -> Alignment.Start
                        }
                        // Every part of a place on a panel: the whole place is one panel, its rows and all.
                        val whole = lines.isNotEmpty() && bar.inZone(zone).all { it.panel }
                        Column(
                            (if (grows(zone)) Modifier.weight(1f) else Modifier).then(if (whole) Modifier.partPanel() else Modifier),
                            horizontalAlignment = across,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            lines.forEach { line ->
                                Row(
                                    (if (grows(zone)) Modifier.fillMaxWidth() else Modifier).height(if (whole) (rowHeight - 8).coerceAtLeast(20).dp else rowHeight.dp),
                                    horizontalArrangement = arrangement, verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Neighbours on a panel share one, unless the whole place already is one.
                                    val runs = bar.placed(zone, line).fold(mutableListOf<MutableList<IndexedValue<BarItem>>>()) { runs, part ->
                                        if (!whole && runs.lastOrNull()?.last()?.value?.panel == part.value.panel && part.value.panel) runs.last().add(part) else runs.add(mutableListOf(part))
                                        runs
                                    }
                                    runs.forEach { run ->
                                        if (!whole && run.first().value.panel) {
                                            val wide = grows(zone) && run.any { it.value.element == BarElement.TITLE }
                                            Row(
                                                (if (wide) Modifier.weight(1f) else Modifier).partPanel(),
                                                horizontalArrangement = Arrangement.spacedBy(bar.spacing.dp), verticalAlignment = Alignment.CenterVertically,
                                            ) { run.forEach { (index, item) -> BarPart(index, item, bar, queue, playback, state, wide, rowHeight) } }
                                        } else {
                                            run.forEach { (index, item) -> BarPart(index, item, bar, queue, playback, state, grows(zone), rowHeight) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (bar.progress == BarProgress.BOTTOM) line()
            }
        }
    }
    }
}

/** The panel parts on one share: the Display bar's display, the Taskbar's tray. */
@Composable
private fun Modifier.partPanel(): Modifier {
    val ink = LocalContentColor.current
    return clip(RoundedCornerShape(10.dp)).background(ink.copy(alpha = .08f)).border(1.dp, ink.copy(alpha = .14f), RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp)
}

@Composable
private fun RowScope.BarPart(index: Int, item: BarItem, bar: CustomPlayerBar, queue: QueueState, playback: PlaybackState, state: AppState, weighted: Boolean, rowHeight: Int = bar.height) {
    val scale = item.size.scale
    val icon = (22 * scale).dp
    val track = queue.current
    val lit = MaterialTheme.colorScheme.primary
    val ink = partInk(item.colour, item.argb, track?.artworkUrl)
    val quiet = ink ?: MaterialTheme.colorScheme.onSurfaceVariant
    val tag = Modifier.editorPart(index)
    when (item.element) {
        BarElement.TITLE -> Box(if (weighted) Modifier.weight(1f).then(tag) else Modifier.widthIn(max = 260.dp).then(tag)) {
            InPartColour(ink) {
                val title = track?.title ?: t("Nothing playing")
                val marquee = if (item.title == TitleLines.SCROLLING) Modifier.basicMarquee() else Modifier
                val cut = if (item.title == TitleLines.SCROLLING) TextOverflow.Clip else TextOverflow.Ellipsis
                val artist = track?.artistLine.orEmpty().takeIf { item.title != TitleLines.TITLE && it.isNotEmpty() }
                if (bar.twoLineTitle(item, LocalDensity.current.fontScale) || artist == null) {
                    Column {
                        // Tight line heights: the theme's own 24 sp lines would need a taller bar than twoLineTitle allows for.
                        Text(title, maxLines = 1, overflow = cut, fontWeight = FontWeight.SemiBold, fontSize = (14 * scale).sp, lineHeight = (18 * scale).sp, modifier = marquee)
                        if (artist != null) Text(artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = quiet, fontSize = (12 * scale).sp, lineHeight = (16 * scale).sp, modifier = marquee)
                    }
                } else {
                    // Too low a bar for two lines: the artist after the title on one, so neither is cut in half.
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(title) }
                            withStyle(SpanStyle(color = quiet)) { append(" · $artist") }
                        },
                        maxLines = 1, overflow = cut, fontSize = (13 * scale).sp, modifier = marquee,
                    )
                }
            }
        }
        BarElement.SPACER -> {
            val width = spacerWidth(item.size)
            Spacer(if (width == null && weighted) Modifier.weight(1f).then(tag) else Modifier.width((width ?: 24).dp).then(tag))
        }
        BarElement.SEEK -> {
            val width = seekWidth(item.size)
            val room = if (width == null && weighted) Modifier.weight(1f) else Modifier.width((width ?: 200).dp)
            val preferences = state.settings.collectAsState().value.preferences
            Box(room.padding(horizontal = 6.dp).then(tag), contentAlignment = Alignment.Center) {
                InPartColour(ink) {
                    PlaybackProgressBar(playback, state::seekTo, Modifier.fillMaxWidth(), preferences.progressBarStyle, preferences.timeDisplay, compact = true, timesAfter = item.timesAfter)
                }
            }
        }
        else -> Box(tag, contentAlignment = Alignment.Center) {
            InPartColour(ink) {
                when (item.element) {
                    BarElement.COVER -> {
                        val tall = (rowHeight * .7f * scale).coerceAtMost(rowHeight - 8f).dp
                        // Smaller, never squashed, when the other parts leave it less width than its height.
                        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.padding(end = 12.dp)) {
                            val side = if (maxWidth < tall) maxWidth else tall
                            Box(Modifier.spinning(item.spin, playback.isPlaying)) {
                                if (track != null) RemoteArtwork(track.artworkUrl, track.provider, Modifier.size(side).clip(skinShape(coverShape(item.cover, 10.dp))))
                            }
                        }
                    }
                    BarElement.LIKE -> track?.let { LikeButton(it, state, size = (36 * scale).dp) }
                    BarElement.SHUFFLE -> IconButton(state::toggleShuffle) { Icon(Icons.Default.Shuffle, t("Shuffle"), Modifier.size(icon), tint = if (queue.shuffleEnabled) lit else quiet) }
                    BarElement.PREVIOUS -> IconButton(state::previous) { Icon(Icons.Default.SkipPrevious, t("Previous track"), Modifier.size(icon)) }
                    BarElement.PLAY -> when (item.play) {
                        PlayStyle.ICON -> IconButton(state::togglePlayback, Modifier.size((44 * scale).dp), enabled = track != null) {
                            if (playback.status == PlaybackStatus.RESOLVING) CircularProgressIndicator(Modifier.size(icon), strokeWidth = 2.dp)
                            else PlayPauseIcon(playback.isPlaying, Modifier.size((30 * scale).dp))
                        }
                        // Two buttons, as the Toolbar has them: play lit while playing, pause lit while paused.
                        PlayStyle.APART -> Row {
                            IconButton({ if (!playback.isPlaying) state.togglePlayback() }, enabled = track != null) {
                                Icon(Icons.Default.PlayArrow, t("Play"), Modifier.size(icon), tint = if (playback.isPlaying) lit else LocalContentColor.current)
                            }
                            IconButton({ state.togglePlayback() }, enabled = playback.status == PlaybackStatus.PLAYING || playback.status == PlaybackStatus.PAUSED) {
                                Icon(Icons.Default.Pause, t("Pause"), Modifier.size(icon), tint = if (playback.status == PlaybackStatus.PAUSED) lit else LocalContentColor.current)
                            }
                        }
                        else -> FilledIconButton(state::togglePlayback, Modifier.size((44 * scale).dp), enabled = track != null) {
                            if (playback.status == PlaybackStatus.RESOLVING) CircularProgressIndicator(Modifier.size(icon), strokeWidth = 2.dp)
                            else PlayPauseIcon(playback.isPlaying, Modifier.size((26 * scale).dp))
                        }
                    }
                    BarElement.NEXT -> IconButton(state::next, enabled = queue.hasNext) { Icon(Icons.Default.SkipNext, t("Next track"), Modifier.size(icon)) }
                    BarElement.REPEAT -> IconButton(state::cycleRepeat) {
                        Icon(
                            if (queue.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            when (queue.repeatMode) { RepeatMode.OFF -> t("Repeat off"); RepeatMode.ALL -> t("Repeat all"); RepeatMode.ONE -> t("Repeat one") },
                            Modifier.size(icon),
                            tint = if (queue.repeatMode != RepeatMode.OFF) lit else quiet,
                        )
                    }
                    BarElement.TIME -> Text(barTime(item.time, playback), fontSize = (12 * scale).sp, color = quiet, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp))
                    BarElement.VOLUME -> VolumeControl(playback, state, size = (36 * scale).dp)
                    BarElement.LYRICS -> IconButton({ SidePanelState.toggle(SidePanel.LYRICS) }) {
                        Icon(Icons.Default.Lyrics, t("Lyrics"), Modifier.size(icon), tint = sidePanelButtonTint(SidePanel.LYRICS, LocalContentColor.current))
                    }
                    BarElement.QUEUE -> IconButton({ SidePanelState.toggle(SidePanel.QUEUE) }) {
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, t("Open queue"), Modifier.size(icon), tint = sidePanelButtonTint(SidePanel.QUEUE, LocalContentColor.current))
                    }
                    BarElement.DEVICES -> DevicesButton(state, iconSize = icon, quiet = quiet)
                    BarElement.VISUALISER -> {
                        val style = state.settings.collectAsState().value.preferences.visualiser.orBars()
                        AudioVisualiser(style, state, Modifier.padding(horizontal = 4.dp).width((56 * scale).dp).height((rowHeight * .5f).dp))
                    }
                    BarElement.SPEED -> SpeedButton(playback, state, size = (36 * scale).dp)
                    BarElement.SLEEP -> SleepTimerButton(state, size = (34 * scale).dp)
                    BarElement.DIVIDER -> Box(Modifier.padding(horizontal = 6.dp).width(1.dp).height((rowHeight * .45f).dp).background(LocalContentColor.current.copy(alpha = .25f)))
                    BarElement.STOP -> IconButton(state::stop, enabled = track != null) { Icon(Icons.Default.Stop, t("Stop"), Modifier.size(icon)) }
                    BarElement.ADD -> {
                        var adding by remember { mutableStateOf(false) }
                        IconButton({ adding = true }, enabled = track != null) { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, t("Add to playlist"), Modifier.size(icon)) }
                        if (adding && track != null) {
                            val library by state.library.collectAsState()
                            AddToPlaylistDialog(track, library.localPlaylists, state) { adding = false }
                        }
                    }
                    BarElement.MENU -> Box {
                        var open by remember { mutableStateOf(false) }
                        IconButton({ open = true }, enabled = track != null) { Icon(Icons.Default.MoreVert, t("Song menu"), Modifier.size(icon), tint = quiet) }
                        if (track != null) SongMenu(track, state, open) { open = false }
                    }
                    BarElement.CLOCK -> Text(rememberClockText(), fontSize = (12 * scale).sp, color = quiet, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp))
                    BarElement.BACK_10 -> IconButton({ state.seekTo((playback.positionMs - JUMP_MS).coerceAtLeast(0)) }, enabled = track != null) {
                        Icon(Icons.Default.Replay10, t("Back 10 seconds"), Modifier.size(icon))
                    }
                    BarElement.FORWARD_10 -> IconButton({ state.seekTo((playback.positionMs + JUMP_MS).coerceAtMost(playback.durationMs.coerceAtLeast(0))) }, enabled = track != null && playback.durationMs > 0) {
                        Icon(Icons.Default.Forward10, t("Forward 10 seconds"), Modifier.size(icon))
                    }
                    BarElement.HOME -> {
                        val destination = state.ui.collectAsState().value.destination
                        StartButton(skin(), open = destination == Destination.NOW_PLAYING) { state.navigate(Destination.NOW_PLAYING) }
                    }
                    BarElement.TITLE, BarElement.SPACER, BarElement.SEEK -> Unit
                }
            }
        }
    }
}

internal fun barTime(shown: TimeShown, playback: PlaybackState): String {
    val length = if (playback.durationMs > 0) formatPlaybackTime(playback.durationMs) else "--:--"
    return when (shown) {
        TimeShown.BOTH -> "${formatPlaybackTime(playback.positionMs)} / $length"
        TimeShown.ELAPSED -> formatPlaybackTime(playback.positionMs)
        TimeShown.REMAINING -> if (playback.durationMs > 0) "-" + formatPlaybackTime((playback.durationMs - playback.positionMs).coerceAtLeast(0)) else "--:--"
    }
}

/**
 * Just the lines of the song's lyrics, for the Lyrics block: the line being sung kept in view and lit, and a click on a
 * synced line seeking there. The lyrics panel's sources and notices stay in the panel, where there is room for them.
 */
@Composable
private fun LyricLines(track: Track, state: AppState, across: Alignment.Horizontal) {
    val lyrics by state.lyrics.collectAsState()
    val playback by state.shownPlayback.collectAsState()
    val look = state.settings.collectAsState().value.preferences.lyrics
    LaunchedEffect(track.queueKey, track.title, track.artistLine, track.durationMs) { state.loadLyrics(track) }
    val result = lyrics.outcomes.firstOrNull { it.provider == lyrics.selectedProvider }?.result
    if (result == null || result.lines.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (lyrics.outcomes.isEmpty()) t("Finding the lyrics…") else t("No lyrics for this song"), color = ink(.5f), fontSize = 13.sp)
        }
        return
    }
    val active = if (!result.synced) -1 else result.lines.indexOfLast { (it.startTimeMs ?: Long.MAX_VALUE) <= playback.positionMs }
    val list = rememberLazyListState()
    LaunchedEffect(active, result.provider) { if (active >= 0) list.animateScrollToItem((active - 1).coerceAtLeast(0)) }
    LazyColumn(state = list, modifier = Modifier.fillMaxSize(), horizontalAlignment = across, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(result.lines) { index, line ->
            val sung = if (index == active && look.highlight == app.noctorium.settings.LyricsHighlight.WORDS) {
                app.noctorium.lyrics.Karaoke.sung(line, result.lines.getOrNull(index + 1)?.startTimeMs, playback.positionMs)
            } else -1
            val at = line.startTimeMs.takeIf { result.synced }
            LyricLineText(line, active = index == active, synced = result.synced, look = look, sung = sung, onClick = at?.let { { state.seekTo(it) } })
        }
    }
}

/** Behind a Now playing of one's own; false where it leaves that to the backdrop chosen under Now playing. */
@Composable
internal fun CustomNowPlayingBackground(layout: CustomNowPlaying, track: Track): Boolean {
    when (layout.background) {
        NowPlayingBackground.AS_SET -> return false
        NowPlayingBackground.BLURRED_COVER -> Box(Modifier.fillMaxSize()) {
            RemoteArtwork(track.artworkUrl, track.provider, Modifier.fillMaxSize().blur(60.dp).graphicsLayer { alpha = .5f })
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = .6f)))
        }
        NowPlayingBackground.COVER_GRADIENT -> {
            val colour = rememberArtworkColour(track.artworkUrl)?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colour.copy(alpha = .6f), MaterialTheme.colorScheme.background))))
        }
        NowPlayingBackground.PLAIN -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        NowPlayingBackground.CUSTOM -> Box(Modifier.fillMaxSize().background(Color(layout.backgroundArgb)))
        NowPlayingBackground.COVER -> Box(Modifier.fillMaxSize()) {
            RemoteArtwork(track.artworkUrl, track.provider, Modifier.fillMaxSize())
            // Darker towards the foot, where the song and the controls sit over it.
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, .5f to Color.Black.copy(alpha = .25f), 1f to Color.Black.copy(alpha = .8f))))
        }
    }
    return true
}

private fun BlockAlign?.horizontal(standard: Alignment.Horizontal): Alignment.Horizontal = when (this) {
    BlockAlign.START -> Alignment.Start
    BlockAlign.CENTRE -> Alignment.CenterHorizontally
    BlockAlign.END -> Alignment.End
    null -> standard
}

/** Whether [item], in a row of its own, takes whatever room the rest leave. */
private fun fillsRoom(item: BlockItem) = item.block == NowPlayingBlock.COVER ||
    (item.block == NowPlayingBlock.LYRICS && item.size == PartSize.HUGE) ||
    (item.block == NowPlayingBlock.SPACER && spacerHeight(item.size) == null)

/** Where a block of [this] alignment sits in the room it is given; null is the middle, as it always was. */
private fun BlockAlign?.box(): Alignment = when (this) {
    BlockAlign.START -> Alignment.CenterStart
    BlockAlign.END -> Alignment.CenterEnd
    else -> Alignment.Center
}

/**
 * Now playing as the editor has it: drawn by NowPlayingHero, which hands over its own [cover], [seekBar] and [footer]
 * so a block is the very part the other layouts draw. A band across the top, the columns side by side, a band across
 * the foot -- or, with every block in the Middle, the one column it always was.
 */
@Composable
internal fun ColumnScope.CustomNowPlayingBlocks(
    layout: CustomNowPlaying, track: Track, playback: PlaybackState, state: AppState, hasNext: Boolean, coverScale: Float,
    cover: @Composable (Dp) -> Unit, seekBar: @Composable (Modifier) -> Unit, footer: @Composable () -> Unit,
) {
    if (layout.allInMiddle) return ZoneBlocks(layout, layout.rows(NowPlayingZone.MIDDLE), band = false, track, playback, state, hasNext, coverScale, cover, seekBar, footer)
    // Bands take the room they need, up to a third of the screen; the columns take the rest.
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val bandMax = maxHeight / 3
        Column(Modifier.fillMaxSize()) {
            listOf(NowPlayingZone.TOP).filter { layout.placed(it).isNotEmpty() }.forEach { zone ->
                Column(Modifier.fillMaxWidth().heightIn(max = bandMax)) { ZoneBlocks(layout, layout.rows(zone), band = true, track, playback, state, hasNext, coverScale, cover, seekBar, footer) }
            }
            val columns = layout.columns()
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                columns.forEach { (zone, share) ->
                    Column(Modifier.weight(share).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        ZoneBlocks(layout, layout.rows(zone), band = false, track, playback, state, hasNext, coverScale, cover, seekBar, footer)
                    }
                }
            }
            listOf(NowPlayingZone.BOTTOM).filter { layout.placed(it).isNotEmpty() }.forEach { zone ->
                Column(Modifier.fillMaxWidth().heightIn(max = bandMax)) { ZoneBlocks(layout, layout.rows(zone), band = true, track, playback, state, hasNext, coverScale, cover, seekBar, footer) }
            }
        }
    }
}

/**
 * One place's blocks, top to bottom; blocks set beside the one above share its row. In a [band] nothing stretches to
 * fill, since a band takes only the room it needs.
 */
@Composable
private fun ColumnScope.ZoneBlocks(
    layout: CustomNowPlaying, rows: List<List<IndexedValue<BlockItem>>>, band: Boolean,
    track: Track, playback: PlaybackState, state: AppState, hasNext: Boolean, coverScale: Float,
    cover: @Composable (Dp) -> Unit, seekBar: @Composable (Modifier) -> Unit, footer: @Composable () -> Unit,
) {
    fun fills(item: BlockItem) = !band && fillsRoom(item)
    val filled = rows.any { it.size == 1 && fills(it.single().value) }
    if (!band && !filled && layout.vertical != null && layout.vertical != VerticalPlace.TOP) Spacer(Modifier.weight(1f))
    rows.forEach { row ->
        val first = row.first().value
        if (first.gapAbove > 0 && first.block != NowPlayingBlock.SPACER) Spacer(Modifier.height(first.gapAbove.dp))
        if (row.size == 1) {
            val (index, item) = row.single()
            val align = item.align ?: layout.align
            Box(if (fills(item)) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth(), contentAlignment = align.box()) {
                NowPlayingBlockView(index, item, align, inRow = false, fill = fills(item), track, playback, state, hasNext, coverScale, cover, seekBar, footer)
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { (index, item) ->
                    // In a row, writing reads best from the left unless asked otherwise.
                    val align = item.align ?: layout.align ?: BlockAlign.START
                    Box(if (item.block == NowPlayingBlock.COVER) Modifier else Modifier.weight(1f), contentAlignment = align.box()) {
                        NowPlayingBlockView(index, item, align, inRow = true, fill = false, track, playback, state, hasNext, coverScale, cover, seekBar, footer)
                    }
                }
            }
        }
    }
    if (!band && !filled && layout.vertical != VerticalPlace.BOTTOM) Spacer(Modifier.weight(1f))
}

@Composable
private fun NowPlayingBlockView(
    index: Int, item: BlockItem, align: BlockAlign?, inRow: Boolean, fill: Boolean,
    track: Track, playback: PlaybackState, state: AppState, hasNext: Boolean, coverScale: Float,
    cover: @Composable (Dp) -> Unit, seekBar: @Composable (Modifier) -> Unit, footer: @Composable () -> Unit,
) {
    val size = item.size.scale
    val tag = Modifier.editorPart(index)
    val tint = partInk(item.colour, item.argb, track.artworkUrl)
    val across = align.horizontal(Alignment.CenterHorizontally)
    val wide = Modifier.fillMaxWidth((item.width ?: 100) / 100f)
    InPartColour(tint) {
        when (item.block) {
            NowPlayingBlock.COVER -> {
                val shape = coverShape(item.cover, 12.dp)
                val drawn: @Composable (Dp) -> Unit = { side ->
                    Box(
                        Modifier
                            .then(if (item.shadow) Modifier.shadow(24.dp, shape) else Modifier)
                            .spinning(item.spin, playback.isPlaying)
                            .then(if (item.cover != CoverShape.ROUNDED) Modifier.clip(shape) else Modifier),
                    ) { cover(side) }
                }
                if (inRow) Box(tag) { drawn((120 * size).dp) }
                else BoxWithConstraints(Modifier.fillMaxSize().then(tag), contentAlignment = align.box()) { drawn(minOf(430.dp * coverScale * size, maxWidth * .9f, maxHeight)) }
            }
            NowPlayingBlock.TITLE -> Column(wide.then(tag), horizontalAlignment = across) {
                val written = when (across) { Alignment.Start -> TextAlign.Start; Alignment.End -> TextAlign.End; else -> TextAlign.Center }
                Text(track.title, maxLines = item.maxLines, overflow = TextOverflow.Ellipsis, fontSize = (24 * size).sp, fontWeight = FontWeight.Bold, textAlign = written)
                Text(track.artistLine, maxLines = 1, overflow = TextOverflow.Ellipsis, color = tint ?: ink(.62f), fontSize = (14 * size).sp, modifier = Modifier.opensArtistOf(track, state))
                if (!inRow) Spacer(Modifier.height(10.dp))
            }
            NowPlayingBlock.SEEKBAR -> Box(wide.then(tag)) { seekBar(Modifier.fillMaxWidth()) }
            NowPlayingBlock.CONTROLS -> Box(tag) {
                ScaledBy(size) {
                    val queue = state.shownQueue.collectAsState().value
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val side = item.sideButtons ?: false
                        if (side) IconButton(state::toggleShuffle) { Icon(Icons.Default.Shuffle, t("Shuffle"), tint = if (queue.shuffleEnabled) MaterialTheme.colorScheme.primary else ink(.62f)) }
                        TransportControls(playback, state, hasNext)
                        if (side) IconButton(state::cycleRepeat) {
                            Icon(if (queue.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat, t("Repeat"), tint = if (queue.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else ink(.62f))
                        }
                    }
                }
            }
            NowPlayingBlock.TOOLS -> Box(wide.then(tag)) { footer() }
            NowPlayingBlock.LYRICS -> {
                val room = when {
                    fill -> Modifier.fillMaxSize()
                    item.size == PartSize.HUGE -> wide.height(360.dp)
                    else -> wide.height((180 * size).dp)
                }
                Box(room.then(tag)) { LyricLines(track, state, across) }
            }
            NowPlayingBlock.UP_NEXT -> Box(wide.then(tag), contentAlignment = align.box()) {
                val queue = state.shownQueue.collectAsState().value
                val next = queue.tracks.getOrNull(queue.currentIndex + 1) ?: queue.suggestions.firstOrNull()
                Text(next?.let { t("Up next: {0} · {1}", it.title, it.artistLine) } ?: t("Nothing up next"), color = tint ?: ink(.62f), fontSize = (13 * size).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 6.dp))
            }
            NowPlayingBlock.VISUALISER -> {
                val style = state.settings.collectAsState().value.preferences.visualiser.orBars()
                AudioVisualiser(style, state, wide.height((56 * size).dp).padding(vertical = 4.dp).then(tag))
            }
            NowPlayingBlock.ARTIST -> Box(tag) { FollowArtistChip(track, state) }
            NowPlayingBlock.INFO -> Box(tag) {
                Text(listOfNotNull(track.album?.title, track.provider.displayName).joinToString(" · "), color = tint ?: ink(.62f), fontSize = (13 * size).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 4.dp))
            }
            NowPlayingBlock.QUEUE -> Column(wide.widthIn(max = 520.dp).padding(vertical = 4.dp).then(tag)) {
                val queue = state.shownQueue.collectAsState().value
                val from = queue.currentIndex + 1
                queue.tracks.drop(from).take(queueLength(item.size)).forEachIndexed { i, next ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { state.jumpToQueueItem(from + i) }.padding(vertical = 4.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RemoteArtwork(next.artworkUrl, next.provider, Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(next.title, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(next.artistLine, color = ink(.62f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (queue.tracks.size <= from) Text(t("Nothing up next"), color = ink(.62f), fontSize = 12.sp)
            }
            NowPlayingBlock.VOLUME -> Box(wide.then(tag), contentAlignment = align.box()) { VolumeControl(playback, state) }
            NowPlayingBlock.LIKE -> Row(tag, verticalAlignment = Alignment.CenterVertically) {
                ScaledBy(size) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LikeButton(track, state)
                        Box {
                            var open by remember { mutableStateOf(false) }
                            IconButton({ open = true }) { Icon(Icons.Default.MoreVert, t("Song menu"), tint = tint ?: ink(.62f)) }
                            SongMenu(track, state, open) { open = false }
                        }
                    }
                }
            }
            NowPlayingBlock.SPACER -> {
                val height = spacerHeight(item.size)
                Spacer(
                    when {
                        inRow -> Modifier.width(24.dp).then(tag)
                        height == null -> Modifier.fillMaxSize().then(tag)
                        else -> Modifier.fillMaxWidth().height(height.dp).then(tag)
                    },
                )
            }
        }
    }
}
