package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.domain.Track
import app.noctorium.motion.Mote
import app.noctorium.motion.MoteKind
import app.noctorium.motion.Motion
import app.noctorium.settings.LayoutDensity
import app.noctorium.settings.MiniPlayerSkin
import app.noctorium.settings.NoctoriumPreferences
import app.noctorium.settings.NowPlayingBackdrop
import app.noctorium.settings.PageMotion
import app.noctorium.settings.SidebarItem
import app.noctorium.settings.UiSoundPack
import app.noctorium.settings.UiSoundsLook
import app.noctorium.settings.VisualiserStyle
import app.noctorium.sound.UiSound
import app.noctorium.sound.UiSounds
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.IconButton
import app.noctorium.ui.skins.Slider
import app.noctorium.ui.skins.Text
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * 0.56's ways to make Noctorium one's own, as the desktop draws them: the moving background, density, the seasons,
 * the mini player's skin (in PlayerBars.kt), the sidebar (in NoctoriumApp.kt), the moving now playing backdrops,
 * and the buttons' sounds. The settings for each are the cards at the foot of this file.
 */

/** How close together rows and cards sit. See [LayoutDensity]. */
internal val LocalDensityLook = staticCompositionLocalOf { LayoutDensity.COMFORTABLE }

/** What a button asks to sound like; nothing unless the window says otherwise. See [AppState.sound]. */
internal val LocalUiSound = staticCompositionLocalOf<(UiSound) -> Unit> { {} }

// --- The moving background ---

/** About thirty pictures a second: enough for something this slow, and half the work. */
private const val MOTION_FRAME_MS = 33L

/**
 * A time that runs while motion is allowed, ticking about thirty times a second, and stands at nought when it is
 * not -- one still picture of the background, so "Animations" off leaves it there but not moving.
 */
@Composable
private fun rememberMotionTime(): State<Long> {
    val time = remember { mutableLongStateOf(0L) }
    val moving = LocalMotion.current
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        val start = withFrameMillis { it } - time.longValue
        while (true) {
            withFrameMillis { time.longValue = it - start }
            delay(MOTION_FRAME_MS)
        }
    }
    return time
}

/** How loud the music is just now, from 0 to 1, while [listening]; 0 otherwise, and nothing is measured then. */
@Composable
private fun rememberBeat(listening: Boolean, state: AppState?): State<Float> {
    val source = LocalAudioAnalysis.current ?: state?.audioAnalysis
    if (!listening || source == null) return remember { mutableFloatStateOf(0f) }
    val frame by source.collectAsState()
    return remember { mutableFloatStateOf(0f) }.also { beat ->
        beat.floatValue = (frame?.rms?.maxOrNull() ?: frame?.bands?.take(4)?.average()?.toFloat() ?: 0f).coerceIn(0f, 1f)
    }
}

private fun Color.argb(): Long = toArgb().toLong() and 0xFFFFFFFFL

/**
 * [motion] drawn behind whatever this is on, over the page's glow and picture and under everything it holds; the
 * beat swells it while [withBeat]. Nothing at all for [PageMotion.NONE].
 */
@Composable
internal fun Modifier.pageMotion(motion: PageMotion, withBeat: Boolean, state: AppState?): Modifier {
    if (motion == PageMotion.NONE) return this
    val time by rememberMotionTime()
    val beat by rememberBeat(withBeat, state)
    val accent = MaterialTheme.colorScheme.primary.argb()
    val base = LocalCoverColour.current ?: MaterialTheme.colorScheme.tertiary.argb()
    return clipToBounds().drawBehind { drawMotes(Motion.motes(motion, time, beat = beat, accent = accent, base = base)) }
}

internal fun DrawScope.drawMotes(motes: List<Mote>) {
    val side = min(size.width, size.height)
    for (mote in motes) {
        val colour = Color(mote.colour).copy(alpha = mote.alpha)
        val centre = Offset(mote.x * size.width, mote.y * size.height)
        val radius = mote.radius * side
        when (mote.kind) {
            MoteKind.GLOW -> drawCircle(Brush.radialGradient(listOf(colour, colour.copy(alpha = 0f)), centre, radius), radius, centre)
            MoteKind.DOT -> drawCircle(colour, radius, centre)
            MoteKind.STREAK -> drawLine(colour, centre, centre + Offset(-mote.length * side * .15f, mote.length * side), radius * 2, StrokeCap.Round)
        }
    }
}

// --- The moving now playing backdrops ---

/**
 * The four backdrops that move, over the wash: the visualiser large and faint, the cover's colours as specks of
 * light, the cover slowly zooming and drifting, or a glow of its colour breathing with the music. Where the sound
 * cannot be measured -- Spotify's own app playing -- the visualiser and the glow are still, and the wash shows.
 */
@Composable
internal fun MovingNowPlayingBackdrop(track: Track, backdrop: NowPlayingBackdrop, state: AppState?, visualiser: VisualiserStyle) {
    val background = MaterialTheme.colorScheme.background
    val cover = LocalCoverColour.current?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    when (backdrop) {
        NowPlayingBackdrop.VISUALISER -> Box(Modifier.fillMaxSize()) {
            NowPlayingBackground(track, NowPlayingBackdrop.WASH)
            val source = LocalAudioAnalysis.current ?: state?.audioAnalysis
            if (source != null) {
                AudioVisualiser(
                    if (visualiser == VisualiserStyle.OFF) VisualiserStyle.BARS else visualiser,
                    source,
                    Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 60.dp).graphicsLayer { alpha = .18f },
                )
            }
        }
        NowPlayingBackdrop.PARTICLES -> Box(Modifier.fillMaxSize()) {
            NowPlayingBackground(track, NowPlayingBackdrop.WASH)
            Box(Modifier.fillMaxSize().pageMotion(PageMotion.DRIFT, false, state))
            Box(Modifier.fillMaxSize().pageMotion(PageMotion.STARS, true, state))
        }
        NowPlayingBackdrop.DRIFT -> {
            val time by rememberMotionTime()
            Box(Modifier.fillMaxSize().background(background).clipToBounds()) {
                RemoteArtwork(
                    track.artworkUrl,
                    track.provider,
                    Modifier.fillMaxSize().graphicsLayer {
                        val t = time / 1000f
                        val zoom = 1.3f + .12f * sin(t * .05f)
                        scaleX = zoom
                        scaleY = zoom
                        translationX = size.width * .06f * sin(t * .031f)
                        translationY = size.height * .05f * sin(t * .043f + 1f)
                        alpha = .55f
                    }.blur(40.dp),
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(background.copy(alpha = .35f), background.copy(alpha = .6f), background.copy(alpha = .88f)))))
            }
        }
        NowPlayingBackdrop.AURA -> {
            val time by rememberMotionTime()
            val beat by rememberBeat(true, state)
            Box(Modifier.fillMaxSize().background(background).drawBehind {
                val breathe = .5f + .5f * sin(time / 1000f * .8f)
                val radius = size.maxDimension * (.45f + .08f * breathe + .2f * beat)
                val centre = Offset(size.width / 2, size.height * .42f)
                drawCircle(Brush.radialGradient(listOf(cover.copy(alpha = .5f), cover.copy(alpha = .16f), Color.Transparent), centre, radius), radius, centre)
            })
        }
        else -> Unit
    }
}

// --- The buttons' sounds ---

/**
 * Plays the buttons' sounds, made by [UiSounds], on a thread of their own so a button never waits for the sound
 * card. One clip is kept open for each sound of the pack in use, at its volume; a change of either lets them go.
 * A machine with no sound card plays nothing and says nothing.
 */
internal object DesktopUiSounds {
    private val player = Executors.newSingleThreadExecutor { Thread(it, "noctorium-ui-sounds").apply { isDaemon = true } }
    private val clips = HashMap<UiSound, Clip>()
    private var kept: Pair<UiSoundPack, Int>? = null

    fun play(look: UiSoundsLook, sound: UiSound) {
        if (look.pack == UiSoundPack.NONE || look.volume == 0) return
        player.execute {
            runCatching {
                if (kept != look.pack to look.volume) {
                    clips.values.forEach { runCatching { it.close() } }
                    clips.clear()
                    kept = look.pack to look.volume
                }
                val clip = clips.getOrPut(sound) {
                    val pcm = UiSounds.pcm16(UiSounds.clip(look.pack, sound), look.volume)
                    AudioSystem.getClip().apply { open(AudioFormat(UiSounds.SAMPLE_RATE.toFloat(), 16, 1, true, false), pcm, 0, pcm.size) }
                }
                clip.stop()
                clip.framePosition = 0
                clip.start()
            }
        }
    }
}

/** Plays the sounds [state] asks for, and the one at start-up if it is on. Only for a real window. */
@Composable
internal fun UiSoundsEffect(state: AppState) {
    LaunchedEffect(state) {
        val look = state.settings.value.preferences.uiSounds
        if (look.startup) DesktopUiSounds.play(look, UiSound.STARTUP)
        state.uiSounds.collect { DesktopUiSounds.play(state.settings.value.preferences.uiSounds, it) }
    }
}

// --- The settings ---

@Composable
internal fun MovingBackgroundCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.Waves, t("Moving background"))
        Spacer(Modifier.height(6.dp))
        Text(
            t("Something slow behind the pages, over the theme and any picture. It stands still while Animations are off."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(10.dp))
        ChoiceRow(t("Moving background"), PageMotion.entries, preferences.pageMotion, { it.displayName }, state::setPageMotion)
        Text(preferences.pageMotion.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        if (preferences.pageMotion != PageMotion.NONE) {
            Spacer(Modifier.height(10.dp))
            ToggleRow(t("Move with the beat"), t("It swells a little with the music, where Noctorium can hear it."), preferences.motionWithBeat, change = state::setMotionWithBeat)
        }
    }
}

@Composable
internal fun SeasonsCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.AcUnit, t("Seasons"))
        Spacer(Modifier.height(6.dp))
        ToggleRow(
            t("Seasonal themes"),
            t("Snow in winter, orange and purple at Halloween, soft green in spring, warm in summer. Your own theme comes back as each ends."),
            preferences.seasons,
            change = state::setSeasons,
        )
        val now = state.seasonNow()
        Text(
            now?.let { (season, last) -> t("Now: {0}, until {1}", season.displayName, app.noctorium.language.dateFormat("d MMMM").format(last)) }
                ?: t("No season just now."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
internal fun DensityCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.MusicNote, t("Density"))
        Spacer(Modifier.height(6.dp))
        ChoiceRow(t("Density"), LayoutDensity.entries, preferences.density, { it.displayName }, state::setDensity)
        Text(preferences.density.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(10.dp))
        ToggleRow(t("Covers in the queue"), t("Each song in the queue with its cover. Off: a plain list."), preferences.queueCovers, change = state::setQueueCovers)
    }
}

@Composable
internal fun MiniPlayerSkinRow(preferences: NoctoriumPreferences, state: AppState) {
    ChoiceRow(t("Mini player"), MiniPlayerSkin.entries, preferences.miniPlayerSkin, { it.displayName }, state::setMiniPlayerSkin)
    Text(preferences.miniPlayerSkin.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
}

/** The sidebar's order, a row for each with up and down, and the two switches for how it stands. */
@Composable
internal fun SidebarOrderCard(preferences: NoctoriumPreferences, state: AppState) {
    val look = preferences.sidebar
    SettingsPanelCard {
        CardHeading(Icons.Default.ViewSidebar, t("Sidebar order"))
        Spacer(Modifier.height(6.dp))
        val items = look.ordered()
        items.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(item.displayName, fontSize = 13.sp, modifier = Modifier.weight(1f))
                IconButton({ state.updateSidebar { moved(item, -1) } }, Modifier.size(30.dp), enabled = index > 0) {
                    Icon(Icons.Default.KeyboardArrowUp, t("Move {0} up", item.displayName), Modifier.size(18.dp))
                }
                IconButton({ state.updateSidebar { moved(item, 1) } }, Modifier.size(30.dp), enabled = index < items.lastIndex) {
                    Icon(Icons.Default.KeyboardArrowDown, t("Move {0} down", item.displayName), Modifier.size(18.dp))
                }
            }
        }
        if (look.order.isNotEmpty()) {
            androidx.compose.material3.TextButton({ state.updateSidebar { copy(order = emptyList()) } }) { Text(t("Back to the usual order")) }
        }
        Spacer(Modifier.height(8.dp))
        ToggleRow(t("Icons only"), t("A narrow sidebar of icons, with no names."), look.iconsOnly) { on -> state.updateSidebar { copy(iconsOnly = on) } }
        Spacer(Modifier.height(8.dp))
        ToggleRow(t("On the right"), t("The sidebar down the right of the window."), look.onRight) { on -> state.updateSidebar { copy(onRight = on) } }
    }
}

@Composable
internal fun UiSoundsCard(preferences: NoctoriumPreferences, state: AppState) {
    val look = preferences.uiSounds
    SettingsPanelCard {
        CardHeading(Icons.Default.MusicNote, t("Button sounds"))
        Spacer(Modifier.height(6.dp))
        ChoiceRow(t("Button sounds"), UiSoundPack.entries, look.pack, { it.displayName }) { pack ->
            state.updateUiSounds { copy(pack = pack) }
            DesktopUiSounds.play(look.copy(pack = pack), UiSound.CLICK)
        }
        Text(look.pack.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        if (look.pack != UiSoundPack.NONE) {
            Spacer(Modifier.height(8.dp))
            var dragging by remember(look.volume) { androidx.compose.runtime.mutableFloatStateOf(look.volume.toFloat()) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Volume"), fontSize = 13.sp, modifier = Modifier.width(120.dp))
                Slider(dragging, { dragging = it }, Modifier.weight(1f), valueRange = 0f..100f, onValueChangeFinished = {
                    state.updateUiSounds { copy(volume = dragging.roundToInt()) }
                    DesktopUiSounds.play(look.copy(volume = dragging.roundToInt()), UiSound.LIKE)
                })
                Spacer(Modifier.width(10.dp))
                Text("${dragging.roundToInt()}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            ToggleRow(t("A sound at start-up"), t("A short one as Noctorium opens."), look.startup) { on -> state.updateUiSounds { copy(startup = on) } }
        }
    }
}
