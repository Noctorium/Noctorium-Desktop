package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.PointerMatcher
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.onClick
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import app.noctorium.core.AppState
import app.noctorium.playback.PlaybackState
import app.noctorium.playback.VolumeBoost
import app.noctorium.settings.FontChoice
import app.noctorium.settings.NoctoriumPreferences
import app.noctorium.settings.ThemeSkin
import app.noctorium.settings.VolumeColours
import app.noctorium.settings.VolumeLook
import app.noctorium.settings.VolumeOpens
import app.noctorium.settings.VolumeShape
import app.noctorium.settings.VolumeStyle
import app.noctorium.settings.colours
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.DropdownMenu
import app.noctorium.ui.skins.FilterChip
import app.noctorium.ui.skins.IconButton
import app.noctorium.ui.skins.LocalSkin
import app.noctorium.ui.skins.Slider
import app.noctorium.ui.skins.Text
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/*
 * The volume, its mute and the booster, in the one popover every player bar opens from its speaker.
 *
 * The booster goes from 100% -- off, the sound as it came -- to 1000%, ten times the amplitude, always behind the
 * player's limiter so it gets loud rather than broken (see VolumeBoost in the core). It belongs to this computer's
 * player: where the song is made somewhere Noctorium cannot reach -- Spotify in its own app -- it says so and
 * rests, rather than moving a slider that does nothing.
 */

/**
 * The level the booster is set to, as chosen: the settings', not the player's, so it is still right while Spotify
 * plays in its own app and the player has no booster to report -- and right after a restart, which keeps it.
 */
@Composable
internal fun chosenBoost(state: AppState): Int = VolumeBoost.clamp(state.settings.collectAsState().value.preferences.volumeBoostPercent)

/** Whether the booster can reach the song playing: not in Spotify's own app, nor where the player says it cannot. */
internal fun boostAvailable(playback: PlaybackState, onSpotify: Boolean): Boolean = !onSpotify && playback.volumeBoostAvailable

/** The playing cover's colour, for what is drawn in it; null with nothing playing, or a cover with no colour in it. */
internal val LocalCoverColour = staticCompositionLocalOf<Long?> { null }

/** The page, for a glass pop-out over it to see through; null unless one is asked for. */
internal val LocalVolumeBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/** How long the pointer may be off the speaker and its pop-out before one that opened by pointing closes. */
private const val HOVER_PATIENCE_MS = 350L

/**
 * The speaker, and what it opens: the volume, mute, and the booster, as the listener's [VolumeLook] has them.
 *
 * The speaker is lit while muted or boosted, and while boosted it wears the boost -- "×4" -- as the queue's button
 * wears its count, so a boost left on is never forgotten: a restart keeps it. A right click opens the pop-out however
 * it is set to open, and so does a click while boosted, so the way to turn a boost down is always there.
 *
 * The volume and mute reach Spotify's own app when that is what is playing, and Spotify turns its device up and
 * down; the boost belongs to this computer's player, and rests until a song plays here again.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun VolumeControl(
    playback: PlaybackState,
    state: AppState,
    size: Dp = 36.dp,
    /** Told when the popover opens and closes, for a bar that must stay open while it is: the Island. */
    onOpenChange: (Boolean) -> Unit = {},
) {
    var open by remember { mutableStateOf(false) }
    val reportOpen by rememberUpdatedState(onOpenChange)
    LaunchedEffect(open) { reportOpen(open) }
    // Gone while open still counts as closed, or whatever was waiting for it would wait for ever.
    DisposableEffect(Unit) { onDispose { reportOpen(false) } }
    val settings = state.settings.collectAsState().value
    val look = settings.preferences.volumeLook
    val onSpotify = playsOnSpotify(playback.track, settings.spotify)
    val boost = chosenBoost(state)
    val boosted = VolumeBoost.isOn(boost)
    val hovers = look.opens == VolumeOpens.HOVER

    // Open while the pointer is on the speaker or on what it opened, and for a moment after, to cross the gap between.
    var onSpeaker by remember { mutableStateOf(false) }
    var onPopover by remember { mutableStateOf(false) }
    if (hovers) {
        LaunchedEffect(onSpeaker, onPopover) {
            if (onSpeaker) open = true else if (!onPopover) { delay(HOVER_PATIENCE_MS); open = false }
        }
    }
    val wheel = rememberWheel(look, playback.volume, state::setVolume)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box {
            BadgedBox(
                badge = {
                    if (boosted) {
                        Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                            Text(VolumeBoost.timesLabel(boost), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                },
            ) {
                IconButton(
                    { if (look.opens == VolumeOpens.CLICK || boosted) open = true else state.toggleMute() },
                    Modifier.size(size)
                        .onPointerEvent(PointerEventType.Enter) { onSpeaker = true }
                        .onPointerEvent(PointerEventType.Exit) { onSpeaker = false }
                        .onPointerEvent(PointerEventType.Scroll) { event ->
                            if (look.scroll) wheel(event.changes.firstOrNull()?.scrollDelta?.y ?: 0f)
                        }
                        .onClick(matcher = PointerMatcher.mouse(PointerButton.Secondary)) { open = true },
                ) {
                    Icon(
                        if (playback.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        if (boosted) t("Volume, boosted to {0}", VolumeBoost.percentLabel(boost)) else if (playback.isMuted) t("Volume, muted") else t("Volume"),
                        tint = if (playback.isMuted || boosted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            VolumeMenu(look, open, { open = false }, focusable = !hovers, onHover = { onPopover = it }) {
                VolumePopover(playback, state, onSpotify)
            }
        }
        if (look.opens == VolumeOpens.INLINE) {
            val colours = volumeColours(look, settings.preferences)
            // A dial and a tall slider have no room in a bar: beside the speaker, every shape lies down.
            val lying = if (look.shape == VolumeShape.PILL || look.shape == VolumeShape.STEPS) look.shape else VolumeShape.CARD
            CompositionLocalProvider(LocalVolumeInk provides Color(colours.text)) {
                VolumeFace(look.copy(shape = lying), colours, playback.volume, playback.isMuted, state::setVolume, Modifier.width(92.dp).height(if (lying == VolumeShape.CARD) 28.dp else 22.dp))
            }
        }
    }
}

/** A wheel over the speaker, as steps of the volume: several notches at once count from where the last one left it. */
@Composable
private fun rememberWheel(look: VolumeLook, volume: Float, set: (Float) -> Unit): (Float) -> Unit {
    val now by rememberUpdatedState(volume)
    val how by rememberUpdatedState(look)
    val tell by rememberUpdatedState(set)
    return remember {
        var wanted = 0f
        var at = 0L
        { delta: Float ->
            if (delta != 0f) {
                val time = System.currentTimeMillis()
                val next = how.stepped(if (time - at < 500) wanted else now, if (delta < 0) 1 else -1)
                wanted = next
                at = time
                tell(next)
            }
        }
    }
}

@Composable
internal fun volumeColours(look: VolumeLook, preferences: NoctoriumPreferences): VolumeColours =
    look.style.colours(preferences.themeColours(), preferences.resolvedAccent(LocalCoverColour.current), LocalCoverColour.current)

/** The pop-out itself: the menu every other button opens, or a panel in the volume's own style. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun VolumeMenu(look: VolumeLook, open: Boolean, close: () -> Unit, focusable: Boolean, onHover: (Boolean) -> Unit, content: @Composable () -> Unit) {
    val properties = PopupProperties(focusable = focusable)
    val hover = Modifier
        .onPointerEvent(PointerEventType.Enter) { onHover(true) }
        .onPointerEvent(PointerEventType.Exit) { onHover(false) }
    LaunchedEffect(open) { if (!open) onHover(false) }
    if (look.style == VolumeStyle.THEME) {
        DropdownMenu(open, close, hover, properties = properties) { content() }
        return
    }
    val corner = volumeCorner(look.style)
    val glass = look.style == VolumeStyle.GLASS
    // Its own style rather than the skin's, whatever the theme is.
    CompositionLocalProvider(LocalSkin provides ThemeSkin.STANDARD) {
        DropdownMenu(
            open, close, hover,
            properties = properties,
            shape = RoundedCornerShape(corner),
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            val backdrop = LocalVolumeBackdrop.current
            if (glass && backdrop != null) {
                GlassPane(backdrop, Modifier.padding(horizontal = 8.dp), cornerRadius = corner) { content() }
            } else {
                Box(Modifier.padding(horizontal = 8.dp)) { content() }
            }
        }
    }
}

internal fun volumeCorner(style: VolumeStyle): Dp = when (style) {
    VolumeStyle.RETRO -> 0.dp
    VolumeStyle.TERMINAL -> 2.dp
    VolumeStyle.PAPER -> 6.dp
    VolumeStyle.STUDIO -> 8.dp
    else -> 22.dp
}

/** [content] on the style's own face, with everything in it in the style's colours. */
@Composable
internal fun VolumeFrame(look: VolumeLook, colours: VolumeColours, inGlass: Boolean, content: @Composable () -> Unit) {
    if (look.style == VolumeStyle.THEME) {
        CompositionLocalProvider(LocalVolumeInk provides Color(colours.text)) { content() }
        return
    }
    val text = Color(colours.text)
    val lit = Color(colours.lit)
    val on = if (app.noctorium.settings.contrastRatio(0xFFFFFFFF, colours.lit) >= 3.0) Color.White else Color.Black
    val shape = RoundedCornerShape(volumeCorner(look.style))
    val face = if (look.style == VolumeStyle.GLASS) Color(colours.face).copy(alpha = if (inGlass) .34f else .9f) else Color(colours.face)
    val edge = if (look.style == VolumeStyle.GLASS) Color.White.copy(alpha = .28f) else Color(colours.edge)
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = lit, onPrimary = on, primaryContainer = lit.copy(alpha = .25f), onPrimaryContainer = text,
            secondaryContainer = lit.copy(alpha = .28f), onSecondaryContainer = text,
            surface = face, onSurface = text, onSurfaceVariant = Color(colours.quiet), outline = Color(colours.quiet).copy(alpha = .6f),
            outlineVariant = Color(colours.quiet).copy(alpha = .5f), surfaceVariant = Color(colours.track), surfaceContainerHighest = Color(colours.track),
        ),
        typography = if (look.style == VolumeStyle.TERMINAL) noctoriumTypography(FontChoice.MONO) else MaterialTheme.typography,
    ) {
        CompositionLocalProvider(LocalVolumeInk provides text, LocalContentColor provides text) {
            Box(Modifier.background(face, shape).border(1.dp, edge, shape)) { content() }
        }
    }
}

/** What the speaker opens: the volume in its shape, then whatever else the listener keeps with it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VolumePopover(playback: PlaybackState, state: AppState, onSpotify: Boolean) {
    val preferences = state.settings.collectAsState().value.preferences
    val look = preferences.volumeLook
    val colours = volumeColours(look, preferences)
    val boost = chosenBoost(state)
    val boosted = VolumeBoost.isOn(boost)
    val available = boostAvailable(playback, onSpotify)
    VolumeFrame(look, colours, inGlass = LocalVolumeBackdrop.current != null) {
        val narrow = look.shape == VolumeShape.VERTICAL || look.shape == VolumeShape.DIAL
        Column(
            Modifier.width(if (narrow) 236.dp else 284.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = if (narrow) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            if (look.shape != VolumeShape.NUMBER) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(t("Volume"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (look.percentage && look.shape != VolumeShape.DIAL) {
                        Text(
                            "${(playback.volume * 100).roundToInt()}%",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            if (look.shape == VolumeShape.CARD && look.style == VolumeStyle.THEME) {
                // Straight through. The slider used to stretch to ten times unity when the boost was on, which was only
                // ever a way of asking mpv to clip harder; the boost is a filter now, with a slider of its own below.
                Slider(
                    value = playback.volume.coerceIn(0f, 1f),
                    onValueChange = state::setVolume,
                    valueRange = 0f..1f,
                )
            } else {
                if (look.shape != VolumeShape.CARD) Spacer(Modifier.height(6.dp))
                VolumeFace(look, colours, playback.volume, playback.isMuted, state::setVolume)
                Spacer(Modifier.height(8.dp))
            }
            if (look.quickLevels) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VolumeLook.QUICK_LEVELS.forEach { level ->
                        FilterChip(
                            selected = !playback.isMuted && (playback.volume * 100).roundToInt() == level,
                            onClick = { state.setVolume(level / 100f) },
                            label = { Text("$level%", fontSize = 11.sp) },
                            modifier = Modifier.height(30.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            val showMute = look.showsMute(playback.isMuted)
            val showBoost = look.showsBoost(boosted)
            if (showMute || showBoost) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (showMute) {
                        FilterChip(
                            selected = playback.isMuted,
                            onClick = state::toggleMute,
                            label = { Text(if (playback.isMuted) t("Muted") else t("Mute"), fontSize = 11.sp) },
                            modifier = Modifier.height(30.dp),
                        )
                    }
                    if (showBoost) {
                        FilterChip(
                            selected = boosted,
                            onClick = state::toggleVolumeBoost,
                            label = { Text(if (boosted) t("Boost {0}", VolumeBoost.timesLabel(boost)) else t("Boost"), fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.Bolt, null, Modifier.size(14.dp)) },
                            enabled = available,
                            modifier = Modifier.height(30.dp),
                        )
                    }
                }
            }
            val moving = LocalMotion.current
            AnimatedVisibility(
                boosted && available,
                enter = if (moving) expandVertically(tween(MotionTiming.STANDARD)) + fadeIn(tween(MotionTiming.STANDARD)) else EnterTransition.None,
                exit = if (moving) shrinkVertically(tween(MotionTiming.STANDARD)) + fadeOut(tween(MotionTiming.LEAVING)) else ExitTransition.None,
            ) {
                BoostSlider(boost, state::setVolumeBoostPercent)
            }
            if (look.speed) {
                Spacer(Modifier.height(8.dp))
                SpeedControl(preferences.playbackSpeed, onSpotify, compact = true, set = state::setPlaybackSpeed)
            }
            if (showBoost && onSpotify) {
                Spacer(Modifier.height(8.dp))
                Text(
                    t("Spotify plays this song in its own app, so the boost and the equaliser wait for the next song played here."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            } else if (showBoost && !playback.volumeBoostAvailable) {
                Spacer(Modifier.height(8.dp))
                Text(VolumeBoost.UNAVAILABLE, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        }
    }
}

/**
 * The booster's own slider, from 100% to 1000% in tens, with the level beside its name and a warning once it is
 * past twice the amplitude. Written when it is let go of: every write is a settings save and a new gain for the
 * player, and a drag is dozens of them.
 *
 * What is written is read from the slider as it is let go of, not from what was last drawn. A click on the track
 * moves the slider and lets go of it in one go, before anything is drawn again, so what was last drawn was still
 * the old level: the slider showed the new one and the player kept the old, until the same spot was clicked again.
 */
@Composable
internal fun BoostSlider(boost: Int, commit: (Int) -> Unit) {
    var dragging by remember(boost) { mutableFloatStateOf(boost.toFloat()) }
    val shown = VolumeBoost.snap(dragging)
    Column {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("Boost"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                "${VolumeBoost.percentLabel(shown)} · ${VolumeBoost.timesLabel(shown)}",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Slider(
            value = dragging,
            onValueChange = { dragging = VolumeBoost.snap(it).toFloat() },
            onValueChangeFinished = { VolumeBoost.snap(dragging).let { chosen -> if (chosen != boost) commit(chosen) } },
            valueRange = VolumeBoost.OFF_PERCENT.toFloat()..VolumeBoost.MAX_PERCENT.toFloat(),
        )
        if (VolumeBoost.isLoud(shown)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.WarningAmber, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(6.dp))
                Text(VolumeBoost.LOUD_WARNING, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            }
        }
    }
}
