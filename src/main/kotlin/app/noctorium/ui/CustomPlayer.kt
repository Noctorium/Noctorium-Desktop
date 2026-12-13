package app.noctorium.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Lyrics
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
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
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
import app.noctorium.settings.PartColour
import app.noctorium.settings.PartSize
import app.noctorium.settings.PlayStyle
import app.noctorium.settings.TimeShown
import app.noctorium.settings.TitleLines
import app.noctorium.settings.queueLength
import app.noctorium.settings.spacerHeight
import app.noctorium.settings.spacerWidth
import app.noctorium.ui.icons.Icon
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
    }
    val ink = if (bar.background == BarBackground.COVER_COLOUR || bar.background == BarBackground.CUSTOM) inkOn(face) else LocalContentColor.current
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
    Surface(
        color = face,
        contentColor = ink,
        shape = RoundedCornerShape(bar.corner.dp),
        shadowElevation = if (bar.floating && !inGlass) 6.dp else 0.dp,
        modifier = outer.fillMaxWidth().clickable(enabled = current != null, onClickLabel = "Open now playing") { state.navigate(Destination.NOW_PLAYING) },
    ) {
        Box {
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
                    // that fills is in the middle, which then takes it.
                    val growing = BarZone.entries.filter { zone -> bar.inZone(zone).any { it.element == BarElement.SPACER && spacerWidth(it.size) == null } || (zone == BarZone.CENTRE && bar.inZone(zone).any { it.element == BarElement.TITLE }) }
                    fun grows(zone: BarZone) = if (BarZone.CENTRE in growing) zone == BarZone.CENTRE else zone != BarZone.CENTRE
                    BarZone.entries.forEach { zone ->
                        val arrangement = if (zone == BarZone.END) Arrangement.spacedBy(bar.spacing.dp, Alignment.End) else Arrangement.spacedBy(bar.spacing.dp)
                        Row(if (grows(zone)) Modifier.weight(1f) else Modifier, horizontalArrangement = arrangement, verticalAlignment = Alignment.CenterVertically) {
                            bar.placed(zone).forEach { (index, item) -> BarPart(index, item, bar, queue, playback, state, grows(zone)) }
                        }
                    }
                }
                if (bar.progress == BarProgress.BOTTOM) line()
            }
        }
    }
}

@Composable
private fun RowScope.BarPart(index: Int, item: BarItem, bar: CustomPlayerBar, queue: QueueState, playback: PlaybackState, state: AppState, weighted: Boolean) {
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
                Column {
                    val title = track?.title ?: "Nothing playing"
                    val marquee = if (item.title == TitleLines.SCROLLING) Modifier.basicMarquee() else Modifier
                    Text(title, maxLines = 1, overflow = if (item.title == TitleLines.SCROLLING) TextOverflow.Clip else TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = (14 * scale).sp, modifier = marquee)
                    if (item.title != TitleLines.TITLE) Text(track?.artistLine.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis, color = quiet, fontSize = (12 * scale).sp, modifier = marquee)
                }
            }
        }
        BarElement.SPACER -> {
            val width = spacerWidth(item.size)
            Spacer(if (width == null && weighted) Modifier.weight(1f).then(tag) else Modifier.width((width ?: 24).dp).then(tag))
        }
        else -> Box(tag, contentAlignment = Alignment.Center) {
            InPartColour(ink) {
                when (item.element) {
                    BarElement.COVER -> {
                        val tall = (bar.height * .7f * scale).coerceAtMost(bar.height - 8f).dp
                        // Smaller, never squashed, when the other parts leave it less width than its height.
                        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.padding(end = 12.dp)) {
                            val side = if (maxWidth < tall) maxWidth else tall
                            Box(Modifier.spinning(item.spin, playback.isPlaying)) {
                                if (track != null) RemoteArtwork(track.artworkUrl, track.provider, Modifier.size(side).clip(skinShape(coverShape(item.cover, 10.dp))))
                            }
                        }
                    }
                    BarElement.LIKE -> track?.let { LikeButton(it, state, size = (36 * scale).dp) }
                    BarElement.SHUFFLE -> IconButton(state::toggleShuffle) { Icon(Icons.Default.Shuffle, "Shuffle", Modifier.size(icon), tint = if (queue.shuffleEnabled) lit else quiet) }
                    BarElement.PREVIOUS -> IconButton(state::previous) { Icon(Icons.Default.SkipPrevious, "Previous track", Modifier.size(icon)) }
                    BarElement.PLAY -> when (item.play) {
                        PlayStyle.ICON -> IconButton(state::togglePlayback, Modifier.size((44 * scale).dp), enabled = track != null) {
                            if (playback.status == PlaybackStatus.RESOLVING) CircularProgressIndicator(Modifier.size(icon), strokeWidth = 2.dp)
                            else PlayPauseIcon(playback.isPlaying, Modifier.size((30 * scale).dp))
                        }
                        else -> FilledIconButton(state::togglePlayback, Modifier.size((44 * scale).dp), enabled = track != null) {
                            if (playback.status == PlaybackStatus.RESOLVING) CircularProgressIndicator(Modifier.size(icon), strokeWidth = 2.dp)
                            else PlayPauseIcon(playback.isPlaying, Modifier.size((26 * scale).dp))
                        }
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
                    BarElement.TIME -> Text(barTime(item.time, playback), fontSize = (12 * scale).sp, color = quiet, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp))
                    BarElement.VOLUME -> VolumeControl(playback, state, size = (36 * scale).dp)
                    BarElement.LYRICS -> IconButton({ SidePanelState.toggle(SidePanel.LYRICS) }) {
                        Icon(Icons.Default.Lyrics, "Lyrics", Modifier.size(icon), tint = sidePanelButtonTint(SidePanel.LYRICS, LocalContentColor.current))
                    }
                    BarElement.QUEUE -> IconButton({ SidePanelState.toggle(SidePanel.QUEUE) }) {
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, "Open queue", Modifier.size(icon), tint = sidePanelButtonTint(SidePanel.QUEUE, LocalContentColor.current))
                    }
                    BarElement.DEVICES -> DevicesButton(state, iconSize = icon, quiet = quiet)
                    BarElement.VISUALISER -> {
                        val style = state.settings.collectAsState().value.preferences.visualiser.orBars()
                        AudioVisualiser(style, state, Modifier.padding(horizontal = 4.dp).width((56 * scale).dp).height((bar.height * .5f).dp))
                    }
                    BarElement.SPEED -> SpeedButton(playback, state, size = (36 * scale).dp)
                    BarElement.SLEEP -> SleepTimerButton(state, size = (34 * scale).dp)
                    BarElement.DIVIDER -> Box(Modifier.padding(horizontal = 6.dp).width(1.dp).height((bar.height * .45f).dp).background(LocalContentColor.current.copy(alpha = .25f)))
                    BarElement.TITLE, BarElement.SPACER -> Unit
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
            Text(if (lyrics.outcomes.isEmpty()) "Finding the lyrics…" else "No lyrics for this song", color = ink(.5f), fontSize = 13.sp)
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
    }
    return true
}

private fun BlockAlign?.horizontal(standard: Alignment.Horizontal): Alignment.Horizontal = when (this) {
    BlockAlign.START -> Alignment.Start
    BlockAlign.CENTRE -> Alignment.CenterHorizontally
    BlockAlign.END -> Alignment.End
    null -> standard
}

/** Whether [item] takes whatever room the rest leave. */
private fun fills(item: BlockItem) = item.block == NowPlayingBlock.COVER ||
    (item.block == NowPlayingBlock.LYRICS && item.size == PartSize.HUGE) ||
    (item.block == NowPlayingBlock.SPACER && spacerHeight(item.size) == null)

/**
 * Now playing as the editor has it, top to bottom: drawn by NowPlayingHero, which hands over its own [cover], [seekBar]
 * and [footer] so a block is the very part the other layouts draw.
 */
@Composable
internal fun ColumnScope.CustomNowPlayingBlocks(
    layout: CustomNowPlaying, track: Track, playback: PlaybackState, state: AppState, hasNext: Boolean, coverScale: Float,
    cover: @Composable (Dp) -> Unit, seekBar: @Composable (Modifier) -> Unit, footer: @Composable () -> Unit,
) {
    val placed = layout.placed
    placed.forEach { (index, item) ->
        if (item.gapAbove > 0 && item.block != NowPlayingBlock.SPACER) Spacer(Modifier.height(item.gapAbove.dp))
        val size = item.size.scale
        val tag = Modifier.editorPart(index)
        val tint = partInk(item.colour, item.argb, track.artworkUrl)
        val across = item.align.horizontal(Alignment.CenterHorizontally)
        InPartColour(tint) {
            when (item.block) {
                NowPlayingBlock.COVER -> BoxWithConstraints(
                    Modifier.weight(1f).fillMaxWidth().then(tag),
                    contentAlignment = when (item.align) { BlockAlign.START -> Alignment.CenterStart; BlockAlign.END -> Alignment.CenterEnd; else -> Alignment.Center },
                ) {
                    val side = minOf(430.dp * coverScale * size, maxWidth * .9f, maxHeight)
                    val shape = coverShape(item.cover, 12.dp)
                    Box(
                        Modifier
                            .then(if (item.shadow) Modifier.shadow(24.dp, shape) else Modifier)
                            .spinning(item.spin, playback.isPlaying)
                            .then(if (item.cover != CoverShape.ROUNDED) Modifier.clip(shape) else Modifier),
                    ) { cover(side) }
                }
                NowPlayingBlock.TITLE -> Column(Modifier.fillMaxWidth().then(tag), horizontalAlignment = across) {
                    val align = when (across) { Alignment.Start -> TextAlign.Start; Alignment.End -> TextAlign.End; else -> TextAlign.Center }
                    Text(track.title, maxLines = item.maxLines, overflow = TextOverflow.Ellipsis, fontSize = (24 * size).sp, fontWeight = FontWeight.Bold, textAlign = align)
                    Text(track.artistLine, maxLines = 1, overflow = TextOverflow.Ellipsis, color = tint ?: ink(.62f), fontSize = (14 * size).sp, modifier = Modifier.opensArtistOf(track, state))
                    Spacer(Modifier.height(10.dp))
                }
                NowPlayingBlock.SEEKBAR -> Box(Modifier.fillMaxWidth().then(tag)) { seekBar(Modifier.fillMaxWidth()) }
                NowPlayingBlock.CONTROLS -> Box(tag) {
                    ScaledBy(size) {
                        val queue = state.shownQueue.collectAsState().value
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val side = item.sideButtons ?: false
                            if (side) IconButton(state::toggleShuffle) { Icon(Icons.Default.Shuffle, "Shuffle", tint = if (queue.shuffleEnabled) MaterialTheme.colorScheme.primary else ink(.62f)) }
                            TransportControls(playback, state, hasNext)
                            if (side) IconButton(state::cycleRepeat) {
                                Icon(if (queue.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat, "Repeat", tint = if (queue.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else ink(.62f))
                            }
                        }
                    }
                }
                NowPlayingBlock.TOOLS -> Box(Modifier.fillMaxWidth().then(tag)) { footer() }
                NowPlayingBlock.LYRICS -> {
                    val room = if (item.size == PartSize.HUGE) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth().height((180 * size).dp)
                    Box(room.then(tag)) { LyricLines(track, state, across) }
                }
                NowPlayingBlock.UP_NEXT -> Box(Modifier.fillMaxWidth().then(tag), contentAlignment = if (across == Alignment.Start) Alignment.CenterStart else if (across == Alignment.End) Alignment.CenterEnd else Alignment.Center) {
                    val queue = state.shownQueue.collectAsState().value
                    val next = queue.tracks.getOrNull(queue.currentIndex + 1) ?: queue.suggestions.firstOrNull()
                    Text(next?.let { "Up next: ${it.title} · ${it.artistLine}" } ?: "Nothing up next", color = tint ?: ink(.62f), fontSize = (13 * size).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 6.dp))
                }
                NowPlayingBlock.VISUALISER -> {
                    val style = state.settings.collectAsState().value.preferences.visualiser.orBars()
                    AudioVisualiser(style, state, Modifier.fillMaxWidth().height((56 * size).dp).padding(vertical = 4.dp).then(tag))
                }
                NowPlayingBlock.ARTIST -> Box(Modifier.fillMaxWidth().then(tag), contentAlignment = if (across == Alignment.Start) Alignment.CenterStart else if (across == Alignment.End) Alignment.CenterEnd else Alignment.Center) {
                    FollowArtistChip(track, state)
                }
                NowPlayingBlock.INFO -> Box(Modifier.fillMaxWidth().then(tag), contentAlignment = if (across == Alignment.Start) Alignment.CenterStart else if (across == Alignment.End) Alignment.CenterEnd else Alignment.Center) {
                    Text(listOfNotNull(track.album?.title, track.provider.displayName).joinToString(" · "), color = tint ?: ink(.62f), fontSize = (13 * size).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 4.dp))
                }
                NowPlayingBlock.QUEUE -> Column(Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(vertical = 4.dp).then(tag)) {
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
                    if (queue.tracks.size <= from) Text("Nothing up next", color = ink(.62f), fontSize = 12.sp)
                }
                NowPlayingBlock.VOLUME -> Box(Modifier.fillMaxWidth().then(tag), contentAlignment = Alignment.Center) { VolumeControl(playback, state) }
                NowPlayingBlock.SPACER -> {
                    val height = spacerHeight(item.size)
                    Spacer(if (height == null) Modifier.weight(1f).fillMaxWidth().then(tag) else Modifier.fillMaxWidth().height(height.dp).then(tag))
                }
            }
        }
    }
    if (placed.none { fills(it.value) }) Spacer(Modifier.weight(1f))
}
