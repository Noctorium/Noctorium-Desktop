package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.frontEnds
import app.noctorium.frontend.FrontEnd
import app.noctorium.frontend.FrontEndStatus
import app.noctorium.frontend.OVERLAY_PANELS
import app.noctorium.frontend.OverlayScreen
import app.noctorium.frontend.OverlaySettings
import app.noctorium.overlayControl
import app.noctorium.settings.parseHexColour
import app.noctorium.ui.icons.Icon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What [OverlaySettings] can say, in words, for the choices on the page. */
private val SHOW_MODES get() = listOf("always" to t("Always"), "playing" to t("While playing"), "change" to t("When a song starts"), "hotkey" to t("Only with the hotkey"))
private val CORNERS get() = listOf(
    "topLeft" to t("Top left"), "topCenter" to t("Top centre"), "topRight" to t("Top right"),
    "bottomLeft" to t("Bottom left"), "bottomCenter" to t("Bottom centre"), "bottomRight" to t("Bottom right"), "custom" to t("Where I dragged it"),
)
private val HOTKEYS: List<Triple<String, (OverlaySettings) -> String, (OverlaySettings, String) -> OverlaySettings>> get() = listOf(
    Triple(t("Show the controls"), { it.hotkeyControls }, { s, v -> s.copy(hotkeyControls = v) }),
    Triple(t("Full-screen overlay"), { it.hotkeyFullScreen }, { s, v -> s.copy(hotkeyFullScreen = v) }),
    Triple(t("Play or pause"), { it.hotkeyPlayPause }, { s, v -> s.copy(hotkeyPlayPause = v) }),
    Triple(t("Next song"), { it.hotkeyNext }, { s, v -> s.copy(hotkeyNext = v) }),
    Triple(t("Previous song"), { it.hotkeyPrevious }, { s, v -> s.copy(hotkeyPrevious = v) }),
    Triple(t("Like"), { it.hotkeyLike }, { s, v -> s.copy(hotkeyLike = v) }),
    Triple(t("Volume up"), { it.hotkeyVolumeUp }, { s, v -> s.copy(hotkeyVolumeUp = v) }),
    Triple(t("Volume down"), { it.hotkeyVolumeDown }, { s, v -> s.copy(hotkeyVolumeDown = v) }),
)

/** The hotkeys set more than once, by their names: each would only work for one of its jobs. */
internal fun overlayHotkeyClashes(settings: OverlaySettings): Set<String> =
    HOTKEYS.map { it.second(settings).trim().lowercase() }.filter(String::isNotEmpty).groupingBy { it }.eachCount().filterValues { it > 1 }.keys

/**
 * Settings › Noctorium Overlay: a small player over games and other full-screen windows, switched on and off here and
 * shaped down to the last corner. Every change is written to overlay.json and the running overlay follows it at once.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OverlayPanel() {
    val settings by overlayControl.settings.collectAsState()
    val running by overlayControl.running.collectAsState()
    val screens by overlayControl.screens.collectAsState()
    val status by frontEnds.status.collectAsState()
    val versions by frontEnds.versions.collectAsState()
    val overlayStatus = status[FrontEnd.OVERLAY] ?: FrontEndStatus.Absent
    var problem by remember { mutableStateOf<String?>(null) }
    var warning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    fun set(change: (OverlaySettings) -> OverlaySettings) = overlayControl.update(change)
    fun turn(on: Boolean) = scope.launch { problem = overlayControl.turn(on) }

    // Where it was dragged to and its pinned panels are written by the overlay itself; picked up while this page is open.
    LaunchedEffect(Unit) {
        while (true) { delay(1_000); overlayControl.reload() }
    }
    if (warning) {
        FrontEndWarning(FrontEnd.OVERLAY.warning.orEmpty(), confirm = { warning = false; turn(true) }, cancel = { warning = false })
    }

    SettingsPageColumn {
        SettingsPanelCard {
            CardHeading(Icons.Default.PictureInPictureAlt, "Noctorium Overlay")
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                t("Show the overlay"),
                when {
                    overlayStatus is FrontEndStatus.Downloading -> t("Downloading…")
                    settings.enabled && running -> t("On. It comes back each time Noctorium starts.")
                    settings.enabled -> t("On, starting…")
                    else -> t("A small player over games and full-screen windows, which clicks go straight through. Downloaded the first time it is switched on.")
                },
                settings.enabled,
            ) { on -> if (on && !settings.warned) warning = true else turn(on) }
            if (overlayStatus is FrontEndStatus.Downloading) {
                LinearProgressIndicator(progress = { overlayStatus.fraction }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
            problem?.let { Text(it, color = scheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
            Spacer(Modifier.height(12.dp))
            OverlayPreview(settings)
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.Palette, t("Presets"))
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((id, name) in OverlaySettings.PRESETS) {
                    FilterChip(settings.preset == id, { set { it.withPreset(id) } }, label = { Text(name) })
                }
                TextButton({ set { OverlaySettings(enabled = it.enabled, warned = it.warned) } }) { Text(t("Reset everything")) }
            }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.Schedule, t("When it shows"))
            Spacer(Modifier.height(8.dp))
            Choices(SHOW_MODES, settings.show) { v -> set { it.copy(show = v) } }
            if (settings.show == "change") {
                LabelledSlider(t("For how long"), t("{0} s", settings.showSeconds), settings.showSeconds, 2..30) { v -> set { it.copy(showSeconds = v) } }
            }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.ViewColumn, t("Where and how big"))
            Spacer(Modifier.height(8.dp))
            Choices(CORNERS, settings.corner) { v -> set { it.copy(corner = v) } }
            if (settings.corner != "custom") {
                LabelledSlider(t("In from the side"), t("{0} px", settings.offsetX), settings.offsetX, 0..400) { v -> set { it.copy(offsetX = v) } }
                LabelledSlider(t("In from the top or bottom"), t("{0} px", settings.offsetY), settings.offsetY, 0..400) { v -> set { it.copy(offsetY = v) } }
            }
            // With one screen there is nothing to choose.
            if (screens.size != 1) {
                Text(t("Screen"), Modifier.padding(top = 12.dp, bottom = 4.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            if (screens.size > 1) {
                // The main one is chosen as "the main one", so the overlay goes along when another becomes it.
                val names = screens.mapIndexed { index, screen -> if (index == 0) "" else screen.name }
                val chosen = settings.screenName.ifBlank { names.getOrElse(settings.screen) { "" } }.takeIf(names::contains).orEmpty()
                Choices(screens.mapIndexed { index, screen -> names[index] to screenLabel(screen, main = index == 0) }, chosen) { name ->
                    set { it.onScreen(names.indexOf(name), name) }
                }
            } else if (screens.isEmpty()) {
                Text(t("Switch the overlay on to see your screens here."), fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
            ToggleRow(
                t("Move it with the mouse"),
                t("While this is on, the overlay takes clicks: drag it where you want it. Switch it off to let clicks through again."),
                settings.moving,
                enabled = settings.enabled,
            ) { on -> set { it.copy(moving = on, corner = if (on) "custom" else it.corner) } }
            LabelledSlider(t("Size"), "${settings.scale} %", settings.scale, 60..200, step = 10) { v -> set { it.copy(scale = v) } }
            LabelledSlider(t("Width"), t("{0} px", settings.width), settings.width, 200..640, step = 10) { v -> set { it.copy(width = v) } }
            LabelledSlider(t("Songs in the queue"), "${settings.queueRows}", settings.queueRows, 3..20) { v -> set { it.copy(queueRows = v) } }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.Tune, t("Look"))
            Spacer(Modifier.height(8.dp))
            ToggleRow(t("Follow Noctorium's theme"), t("Its colours and accent, changing with it."), settings.followTheme) { on -> set { it.copy(followTheme = on) } }
            if (!settings.followTheme) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HexField(t("Background"), settings.background) { v -> set { it.copy(background = v) } }
                    HexField(t("Writing"), settings.text) { v -> set { it.copy(text = v) } }
                    HexField(t("Accent"), settings.accent) { v -> set { it.copy(accent = v) } }
                }
            }
            LabelledSlider(t("Background"), "${settings.opacity} %", settings.opacity, 0..100, step = 5) { v -> set { it.copy(opacity = v) } }
            LabelledSlider(t("Rounded corners"), t("{0} px", settings.cornerRadius), settings.cornerRadius.coerceAtMost(40), 0..40) { v -> set { it.copy(cornerRadius = v) } }
            LabelledSlider(t("Border"), t("{0} px", settings.borderWidth), settings.borderWidth, 0..6) { v -> set { it.copy(borderWidth = v) } }
            LabelledSlider(t("Writing size"), t("{0} px", settings.fontSize), settings.fontSize, 10..28) { v -> set { it.copy(fontSize = v) } }
            LabelledSlider(t("Cover size"), t("{0} px", settings.coverSize), settings.coverSize, 24..160, step = 4) { v -> set { it.copy(coverSize = v) } }
            ToggleRow(t("Lit edge"), t("A soft light round its edge."), settings.glow) { on -> set { it.copy(glow = on) } }
            ToggleRow(t("Shadow"), t("Under the card, and under the writing when there is no background."), settings.shadow) { on -> set { it.copy(shadow = on) } }
            ToggleRow(t("Bold title"), t("The song's name in bold."), settings.boldTitle) { on -> set { it.copy(boldTitle = on) } }
            LabelledSlider(t("Motion"), if (settings.motion == 0) t("None") else "${settings.motion} %", settings.motion, 0..200, step = 25) { v -> set { it.copy(motion = v) } }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.MusicNote, t("What it shows"))
            Spacer(Modifier.height(8.dp))
            ToggleRow(t("Cover"), t("The song's artwork."), settings.showCover) { on -> set { it.copy(showCover = on) } }
            ToggleRow(t("Artist"), t("Under the title."), settings.showArtist) { on -> set { it.copy(showArtist = on) } }
            ToggleRow(t("How far in"), t("How far into the song."), settings.showProgress) { on -> set { it.copy(showProgress = on) } }
            ToggleRow(t("Times"), t("Played and length, beside the bar."), settings.showTimes) { on -> set { it.copy(showTimes = on) } }
            ToggleRow(t("Up next"), t("The next song in the queue."), settings.showUpNext) { on -> set { it.copy(showUpNext = on) } }
            ToggleRow(t("Like"), t("A heart when the song is liked."), settings.showLike) { on -> set { it.copy(showLike = on) } }
            ToggleRow(t("Dancing bars"), t("A little equaliser while music plays."), settings.showBars) { on -> set { it.copy(showBars = on) } }
            ToggleRow(t("Notices"), t("What Noctorium says, such as a song that would not play."), settings.showNotices) { on -> set { it.copy(showNotices = on) } }
            ToggleRow(t("Key hint"), t("The line that says which keys bring up the controls."), settings.showHint) { on -> set { it.copy(showHint = on) } }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.ViewColumn, t("Full-screen overlay"))
            Spacer(Modifier.height(4.dp))
            Text(
                t("{0} opens panels over a borderless or windowed game, like Discord's; Esc gives the game back. Pin a panel there to keep it over the game. Exclusive full screen is not covered.", settings.hotkeyFullScreen.ifBlank { t("Its key, below,") }),
                color = scheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            LabelledSlider(t("Game dimmed behind it"), "${settings.fullDim} %", settings.fullDim, 0..90, step = 5) { v -> set { it.copy(fullDim = v) } }
            Text(t("Panels"), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((id, name) in OVERLAY_PANELS) {
                    val on = id in settings.fullPanels
                    FilterChip(on, { set { s -> s.copy(fullPanels = if (on) s.fullPanels - id else OVERLAY_PANELS.map { it.first }.filter { it in s.fullPanels || it == id }) } }, label = { Text(name) })
                }
            }
            if (settings.pinned.isNotEmpty()) {
                TextButton({ set { it.copy(pinned = emptyList()) } }) { Text(t("Unpin all ({0})", settings.pinned.size)) }
            }
        }

        SettingsPanelCard {
            CardHeading(Icons.Default.Keyboard, t("Keys that work in games"))
            Spacer(Modifier.height(4.dp))
            Text(
                t("They work everywhere, games included. Write them as modifiers and a key, such as alt+shift+KeyN, ctrl+alt+Space or alt+ArrowRight. Leave one empty for none."),
                color = scheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            val clashes = overlayHotkeyClashes(settings)
            for ((label, read, write) in HOTKEYS) {
                val value = read(settings)
                OutlinedTextField(
                    value,
                    { v -> set { write(it, v.trim()) } },
                    label = { Text(label, fontSize = 11.sp) },
                    singleLine = true,
                    isError = value.trim().lowercase() in clashes,
                    supportingText = if (value.trim().lowercase() in clashes) ({ Text(t("Set for another job too.")) }) else null,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
        }

        if (overlayStatus == FrontEndStatus.Ready || overlayStatus is FrontEndStatus.Failed) {
            SettingsPanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t("The overlay's program"), fontWeight = FontWeight.SemiBold)
                        versions[FrontEnd.OVERLAY]?.inWords()?.let { Text(it, color = scheme.onSurfaceVariant, fontSize = 11.sp) }
                    }
                    OutlinedButton({
                        scope.launch { turn(false).join(); frontEnds.remove(FrontEnd.OVERLAY); problem = frontEnds.download(FrontEnd.OVERLAY) }
                    }) { Text(t("Download again")) }
                    Spacer(Modifier.width(8.dp))
                    TextButton({ scope.launch { turn(false).join(); frontEnds.remove(FrontEnd.OVERLAY) } }) { Text(t("Remove")) }
                }
                FrontEndUpdates()
            }
        }
    }
}

/** "DP-1, 2560 × 1440", with the main one said to be it. */
internal fun screenLabel(screen: OverlayScreen, main: Boolean): String {
    val label = "${screen.name}, ${screen.width} × ${screen.height}"
    return if (main) "${t("Main")}: $label" else label
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(options: List<Pair<String, String>>, chosen: String, choose: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((id, name) in options) FilterChip(chosen == id, { choose(id) }, label = { Text(name) })
    }
}

@Composable
private fun LabelledSlider(label: String, shown: String, value: Int, range: IntRange, step: Int = 1, change: (Int) -> Unit) {
    Column(Modifier.padding(top = 8.dp)) {
        Row {
            Text(label, Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(shown, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val steps = ((range.last - range.first) / step - 1).coerceAtLeast(0)
        Slider(
            value.toFloat(),
            { change((Math.round(it / step) * step).coerceIn(range)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = steps,
            modifier = Modifier.semantics { contentDescription = "$label: $shown" },
        )
    }
}

/** The overlay as it will look, drawn from the same settings, over a dark stand-in for a game. */
@Composable
private fun OverlayPreview(s: OverlaySettings) {
    val background = Color(parseHexColour(if (s.followTheme) s.themeBackground else s.background) ?: 0xFF0E0E16)
    val text = Color(parseHexColour(if (s.followTheme) s.themeText else s.text) ?: 0xFFFFFFFF)
    val accent = Color(parseHexColour(if (s.followTheme) s.themeAccent else s.accent) ?: 0xFF8B5CF6)
    val scale = s.scale / 100f * 0.8f
    val shape = RoundedCornerShape((s.cornerRadius * scale).dp)
    Box(
        Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1B2430)),
        contentAlignment = when (s.corner) {
            "topCenter" -> Alignment.TopCenter
            "topRight" -> Alignment.TopEnd
            "bottomLeft" -> Alignment.BottomStart
            "bottomCenter" -> Alignment.BottomCenter
            "bottomRight" -> Alignment.BottomEnd
            else -> Alignment.TopStart
        },
    ) {
        Text(t("Your game"), Modifier.align(Alignment.Center), color = Color.White.copy(alpha = .25f), fontSize = 22.sp)
        Surface(
            modifier = Modifier.padding(12.dp)
                .then(if (s.shadow && s.opacity > 0) Modifier.shadow(8.dp, shape) else Modifier)
                .width((s.width * scale).dp),
            shape = shape,
            color = background.copy(alpha = s.opacity / 100f),
            border = when {
                s.borderWidth > 0 || s.glow -> BorderStroke(s.borderWidth.coerceAtLeast(1).dp, accent.copy(alpha = if (s.glow) 1f else .7f))
                else -> null
            },
        ) {
            Row(Modifier.padding((10 * scale).dp), verticalAlignment = Alignment.CenterVertically) {
                if (s.showCover) {
                    Box(Modifier.size((s.coverSize * scale).dp).clip(RoundedCornerShape(6.dp)).background(accent.copy(alpha = .5f)))
                    Spacer(Modifier.width((10 * scale).dp))
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Midnight City", color = text, fontSize = (s.fontSize * scale).sp, fontWeight = if (s.boldTitle) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                        if (s.showLike) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = accent, modifier = Modifier.size((s.fontSize * scale).dp))
                        }
                    }
                    if (s.showArtist && s.layout != "pill") Text("M83", color = text.copy(alpha = .7f), fontSize = (s.fontSize * scale * .85f).sp, maxLines = 1)
                    if (s.showProgress) {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(progress = { .4f }, color = accent, trackColor = text.copy(alpha = .2f), modifier = Modifier.fillMaxWidth())
                    }
                    if (s.showTimes) Text("1:41 / 4:03", color = text.copy(alpha = .6f), fontSize = (s.fontSize * scale * .7f).sp)
                    if (s.showUpNext) Text(t("Up next: Wait"), color = text.copy(alpha = .6f), fontSize = (s.fontSize * scale * .75f).sp, maxLines = 1)
                    if (s.showHint && s.hotkeyControls.isNotBlank()) Text(t("{0} for controls", s.hotkeyControls), color = text.copy(alpha = .4f), fontSize = (s.fontSize * scale * .65f).sp)
                }
            }
        }
    }
}
