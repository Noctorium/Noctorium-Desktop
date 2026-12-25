package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.settings.ButtonShape
import app.noctorium.settings.LikeIcon
import app.noctorium.settings.NoctoriumPreferences
import app.noctorium.settings.PageBackdrop
import app.noctorium.settings.PlayerButton
import app.noctorium.settings.SavedTheme
import app.noctorium.settings.ShadowPicture
import app.noctorium.settings.ThemeCode
import app.noctorium.settings.ThemeMode
import app.noctorium.settings.ThemePreset
import app.noctorium.settings.VolumeLook
import app.noctorium.settings.VolumeOpens
import app.noctorium.settings.VolumeShape
import app.noctorium.settings.VolumeStyle
import app.noctorium.settings.WholeLook
import app.noctorium.settings.hardToRead
import app.noctorium.settings.inOrder
import app.noctorium.settings.movedButton
import app.noctorium.settings.offeredThemes
import app.noctorium.settings.themeColours
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.IconButton
import app.noctorium.ui.skins.Slider
import app.noctorium.ui.skins.Surface
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.TextButton
import app.noctorium.ui.skins.skinShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * What came with 0.50: the volume's own look, day and night, the listener's themes, picture and whole looks, and the
 * player's buttons. Each is one card here, called from the page it belongs to.
 */

// --- The picture behind the pages ---

/** The listener's picture, already blurred, and how much of the page's colour lies over it. */
internal class PagePicture(val image: ImageBitmap, val dim: Float)

/** The picture behind the pages while there is one. See [pageGlow], which draws it. */
internal val LocalPagePicture = compositionLocalOf<PagePicture?> { null }

/** The longest side it is kept at: it is drawn behind everything, so it need be no sharper than a window. */
private const val PICTURE_LONGEST = 1920f

@Composable
internal fun rememberPagePicture(backdrop: PageBackdrop): PagePicture? {
    val image by produceState<ImageBitmap?>(null, backdrop.picture, backdrop.stamp, backdrop.blur) {
        value = if (!backdrop.shown) null else withContext(Dispatchers.IO) {
            runCatching { blurredPicture(File(backdrop.picture).readBytes(), backdrop.blur) }.getOrNull()
        }
    }
    return image?.let { PagePicture(it, backdrop.dim / 100f) }
}

internal fun blurredPicture(bytes: ByteArray, blur: Int): ImageBitmap {
    val image = org.jetbrains.skia.Image.makeFromEncoded(bytes)
    val scale = (PICTURE_LONGEST / max(image.width, image.height)).coerceAtMost(1f)
    val width = (image.width * scale).roundToInt().coerceAtLeast(1)
    val height = (image.height * scale).roundToInt().coerceAtLeast(1)
    val surface = org.jetbrains.skia.Surface.makeRasterN32Premul(width, height)
    val paint = org.jetbrains.skia.Paint()
    if (blur > 0) paint.imageFilter = org.jetbrains.skia.ImageFilter.makeBlur(blur * .6f, blur * .6f, org.jetbrains.skia.FilterTileMode.CLAMP)
    surface.canvas.drawImageRect(
        image,
        org.jetbrains.skia.Rect.makeWH(image.width.toFloat(), image.height.toFloat()),
        org.jetbrains.skia.Rect.makeWH(width.toFloat(), height.toFloat()),
        org.jetbrains.skia.SamplingMode.LINEAR,
        paint,
        true,
    )
    return surface.makeImageSnapshot().toComposeImageBitmap()
}

/** [picture] filling a [window]-sized page, cropped rather than squashed, with [page] over it. */
internal fun DrawScope.drawPagePicture(picture: PagePicture, window: Size, page: Color) {
    if (window.width <= 0f || window.height <= 0f) return
    val image = picture.image
    val scale = max(window.width / image.width, window.height / image.height)
    val shown = IntSize((image.width * scale).roundToInt(), (image.height * scale).roundToInt())
    drawImage(
        image,
        dstOffset = IntOffset(((window.width - shown.width) / 2).roundToInt(), ((window.height - shown.height) / 2).roundToInt()),
        dstSize = shown,
    )
    drawRect(page.copy(alpha = picture.dim), Offset.Zero, window)
}

/** Follows the system's light and dark for as long as it is on screen. */
@Composable
internal fun FollowSystemTheme(state: AppState) {
    LaunchedEffect(state) {
        while (true) {
            val system = withContext(Dispatchers.IO) { runCatching { org.jetbrains.skiko.currentSystemTheme }.getOrNull() }
            state.setSystemDark(
                when (system) {
                    org.jetbrains.skiko.SystemTheme.DARK -> true
                    org.jetbrains.skiko.SystemTheme.LIGHT -> false
                    else -> null
                },
            )
            delay(5_000)
        }
    }
}

// --- The player's buttons ---

/** The shape behind the player's main buttons, what likes a song, and the order the tools are in. */
internal val LocalButtonShape = staticCompositionLocalOf { ButtonShape.ROUND }
internal val LocalLikeIcon = staticCompositionLocalOf { LikeIcon.HEART }
internal val LocalButtonOrder = staticCompositionLocalOf<List<PlayerButton>> { emptyList() }

/** A bar's tools in the listener's order. */
@Composable
internal fun ToolsInOrder(group: List<PlayerButton>, draw: @Composable (PlayerButton) -> Unit) {
    group.inOrder(LocalButtonOrder.current).forEach { button -> key(button) { draw(button) } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ButtonsCard(preferences: NoctoriumPreferences, state: AppState) {
    SettingsPanelCard {
        CardHeading(Icons.Default.FavoriteBorder, t("Buttons"))
        Spacer(Modifier.height(12.dp))
        ChoiceRow(t("Like icon"), LikeIcon.entries, preferences.likeIcon, { it.displayName }, state::setLikeIcon)
        Spacer(Modifier.height(15.dp))
        ChoiceRow(t("Button shape"), ButtonShape.entries, preferences.buttonShape, { it.displayName }, state::setButtonShape)
        Spacer(Modifier.height(6.dp))
        Text(preferences.buttonShape.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(15.dp))
        SettingAnchor(t("Button order")) {
            Column {
                Text(t("Button order"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    t("Which comes first among the tools in the player bar. A layout keeps its own groups; the order within them is yours."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val shown = BAR_TOOLS.inOrder(preferences.playerButtonOrder)
                    shown.forEachIndexed { i, button ->
                        Surface(shape = RoundedCornerShape(12.dp), color = ink(.05f), border = BorderStroke(1.dp, ink(.1f))) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton({ state.movePlayerButton(button, -placesTo(shown, i, -1, preferences.playerButtonOrder), shown) }, Modifier.size(30.dp), enabled = i > 0) {
                                    Icon(Icons.Default.ChevronLeft, t("{0} earlier", button.displayName), Modifier.size(16.dp))
                                }
                                Text(button.displayName, fontSize = 12.sp)
                                IconButton({ state.movePlayerButton(button, placesTo(shown, i, 1, preferences.playerButtonOrder), shown) }, Modifier.size(30.dp), enabled = i < shown.lastIndex) {
                                    Icon(Icons.Default.ChevronRight, t("{0} later", button.displayName), Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                TextButton({ state.resetPlayerButtonOrder() }, enabled = preferences.playerButtonOrder.isNotEmpty()) { Text(t("As they were"), fontSize = 12.sp) }
            }
        }
    }
}

/** How many places in the whole order it takes to pass the next button of [shown] on that side: others may lie between. */
internal fun placesTo(shown: List<PlayerButton>, index: Int, way: Int, order: List<PlayerButton>): Int {
    // With no order yet the bar's own stands, which is not the order the buttons are listed in.
    val all = if (order.isEmpty()) movedButton(shown, shown[index], 0) else movedButton(order, shown[index], 0)
    val next = shown.getOrNull(index + way) ?: return 0
    return abs(all.indexOf(next) - all.indexOf(shown[index]))
}

// --- The volume ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VolumeLookCard(preferences: NoctoriumPreferences, state: AppState) {
    val look = preferences.volumeLook
    SettingsPanelCard {
        CardHeading(Icons.AutoMirrored.Filled.VolumeUp, t("Volume pop-out"))
        Spacer(Modifier.height(6.dp))
        Text(
            t("What the speaker in the player bar opens: its shape, its own theme, and what is in it."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(12.dp))
        VolumePreview(look, preferences)
        Spacer(Modifier.height(14.dp))
        ChoiceRow(t("Volume shape"), VolumeShape.entries, look.shape, { it.displayName }) { shape -> state.updateVolumeLook { copy(shape = shape) } }
        Spacer(Modifier.height(6.dp))
        Text(look.shape.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))
        ChoiceRow(t("Volume theme"), VolumeStyle.entries, look.style, { it.displayName }) { style -> state.updateVolumeLook { copy(style = style) } }
        Spacer(Modifier.height(6.dp))
        Text(look.style.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))
        ChoiceRow(t("Opens"), VolumeOpens.entries, look.opens, { it.displayName }) { opens -> state.updateVolumeLook { copy(opens = opens) } }
        Spacer(Modifier.height(6.dp))
        Text(look.opens.description + t(" A right click always opens it."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))
        ToggleRow(t("Percentage"), t("The volume as a figure."), look.percentage) { on -> state.updateVolumeLook { copy(percentage = on) } }
        Spacer(Modifier.height(10.dp))
        ToggleRow(t("Mute button"), t("Shown while muted even when off here."), look.mute) { on -> state.updateVolumeLook { copy(mute = on) } }
        Spacer(Modifier.height(10.dp))
        ToggleRow(t("Booster button"), t("Shown while boosted even when off here."), look.boost) { on -> state.updateVolumeLook { copy(boost = on) } }
        Spacer(Modifier.height(10.dp))
        ToggleRow(t("Speed with the volume"), t("The playback speed under the volume, as well as on its own button."), look.speed) { on -> state.updateVolumeLook { copy(speed = on) } }
        Spacer(Modifier.height(10.dp))
        ToggleRow(t("Quick levels"), t("25, 50, 75 and 100% as buttons."), look.quickLevels) { on -> state.updateVolumeLook { copy(quickLevels = on) } }
        Spacer(Modifier.height(10.dp))
        ToggleRow(t("Scroll over the speaker"), t("Turns the volume up and down without opening anything."), look.scroll) { on -> state.updateVolumeLook { copy(scroll = on) } }
        Spacer(Modifier.height(14.dp))
        ChoiceRow(t("Volume step"), VolumeLook.STEPS, look.step, { "$it%" }) { step -> state.updateVolumeLook { copy(step = step) } }
    }
}

/** The pop-out as it will be, at a level of its own: moving it here changes nothing. */
@Composable
internal fun VolumePreview(look: VolumeLook, preferences: NoctoriumPreferences) {
    var level by remember { mutableFloatStateOf(.62f) }
    val colours = volumeColours(look, preferences)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(skinShape(RoundedCornerShape(14.dp)))
            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .35f), MaterialTheme.colorScheme.surfaceVariant)))
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        VolumeFrame(look, colours, inGlass = true) {
            Column(Modifier.width(230.dp).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (look.percentage && look.shape != VolumeShape.NUMBER && look.shape != VolumeShape.DIAL) {
                    Text("${(level * 100).roundToInt()}%", color = Color(colours.text), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                }
                VolumeFace(look, colours, level, false, { level = it })
            }
        }
    }
}

// --- Day and night ---

@Composable
internal fun DayAndNightCard(preferences: NoctoriumPreferences, state: AppState) {
    val both = preferences.dayAndNight
    SettingsPanelCard {
        CardHeading(Icons.Default.Schedule, t("Day and night"))
        Spacer(Modifier.height(12.dp))
        ChoiceRow(t("When each is on"), ThemeMode.entries, both.mode, { it.displayName }) { mode -> state.updateDayAndNight { copy(mode = mode) } }
        Spacer(Modifier.height(6.dp))
        Text(both.mode.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        if (both.mode != ThemeMode.ONE) {
            Spacer(Modifier.height(14.dp))
            ChoiceRow(t("By day"), offeredThemes, both.day, { it.displayName }) { theme -> state.updateDayAndNight { copy(day = theme) } }
            Spacer(Modifier.height(14.dp))
            ChoiceRow(t("By night"), offeredThemes, both.night, { it.displayName }) { theme -> state.updateDayAndNight { copy(night = theme) } }
        }
        if (both.mode == ThemeMode.CLOCK) {
            Spacer(Modifier.height(14.dp))
            HourRow(t("Day starts"), both.dayStarts) { at -> state.updateDayAndNight { copy(dayStarts = at) } }
            Spacer(Modifier.height(10.dp))
            HourRow(t("Night starts"), both.nightStarts) { at -> state.updateDayAndNight { copy(nightStarts = at) } }
        }
    }
}

@Composable
private fun HourRow(name: String, minutes: Int, change: (Int) -> Unit) = SettingAnchor(name) {
    var dragging by remember(minutes) { mutableFloatStateOf(minutes.toFloat()) }
    fun quarter() = ((dragging / 15f).roundToInt() * 15).coerceIn(0, 24 * 60 - 15)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, fontSize = 13.sp, modifier = Modifier.width(96.dp))
        Slider(dragging, { dragging = it }, Modifier.weight(1f), valueRange = 0f..(24f * 60f - 15f), onValueChangeFinished = { change(quarter()) })
        Spacer(Modifier.width(10.dp))
        Text("%02d:%02d".format(quarter() / 60, quarter() % 60), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// --- The listener's own themes ---

@Composable
internal fun OwnThemesCard(preferences: NoctoriumPreferences, state: AppState) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var said by remember { mutableStateOf<String?>(null) }
    SettingsPanelCard {
        CardHeading(Icons.Default.Palette, t("Your themes"))
        Spacer(Modifier.height(6.dp))
        Text(
            t("Keep any theme's colours under a name of your own, and send one to somebody as a short code."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(12.dp))
        preferences.savedThemes.forEach { theme ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                val active = preferences.theme == ThemePreset.CUSTOM && preferences.customTheme == theme.colours
                listOf(theme.colours.background, theme.colours.card, theme.colours.text, theme.colours.accent).forEach {
                    Box(Modifier.size(16.dp).background(Color(it), CircleShape).border(1.dp, ink(.2f), CircleShape))
                    Spacer(Modifier.width(3.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(theme.name, fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton({ state.wearSavedTheme(theme) }, enabled = !active) { Text(t("Use"), fontSize = 12.sp) }
                TextButton({ copyToClipboard(ThemeCode.write(theme)); said = t("The code for {0} is on the clipboard.", theme.name) }) { Text(t("Copy code"), fontSize = 12.sp) }
                IconButton({ state.forgetTheme(theme.name) }, Modifier.size(30.dp)) { Icon(Icons.Default.Close, t("Forget {0}", theme.name), Modifier.size(15.dp)) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                name, { name = it.take(SavedTheme.LONGEST_NAME) },
                label = { Text(t("Keep the theme in use as"), fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f).tracksTyping(),
            )
            Button({ state.saveTheme(name, preferences.themeColours()); name = "" }, enabled = name.isNotBlank()) { Text(t("Keep")) }
        }
        Spacer(Modifier.height(8.dp))
        val read = remember(code) { ThemeCode.read(code) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                code, { code = it.take(240) },
                label = { Text(t("Paste a theme code"), fontSize = 11.sp) }, singleLine = true, isError = code.isNotBlank() && read == null, modifier = Modifier.weight(1f).tracksTyping(),
            )
            Button({ state.takeThemeCode(code)?.let { said = t("{0} is yours now.", it.name); code = "" } }, enabled = read != null) { Text(t("Use it")) }
        }
        if (code.isNotBlank() && read == null) {
            Text(t("That is not a whole theme code. One starts with {0}", ThemeCode.PREFIX), color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        }
        read?.let { theme ->
            Box(
                Modifier.padding(top = 6.dp).background(Color(theme.colours.background), RoundedCornerShape(8.dp))
                    .border(1.dp, ink(.2f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Column {
                    Text(theme.name, color = Color(theme.colours.text), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(t("Quieter writing"), color = Color(theme.colours.subtext), fontSize = 11.sp)
                    Box(Modifier.padding(top = 4.dp).width(64.dp).height(5.dp).background(Color(theme.colours.accent), CircleShape))
                }
            }
            theme.colours.hardToRead().forEach { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
        }
        said?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp)) }
    }
}

internal fun copyToClipboard(text: String) {
    runCatching { java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(java.awt.datatransfer.StringSelection(text), null) }
}

// --- The picture ---

@Composable
internal fun PagePictureCard(preferences: NoctoriumPreferences, state: AppState) {
    val backdrop = preferences.pageBackdrop
    var problem by remember { mutableStateOf<String?>(null) }
    SettingsPanelCard {
        CardHeading(Icons.Default.Image, t("Background picture"))
        Spacer(Modifier.height(6.dp))
        Text(
            t("Your own picture behind the pages, with any theme. A copy is kept on this computer and goes nowhere else."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({
                val kinds = listOf("png", "jpg", "jpeg", "webp", "gif")
                chooseFile(t("Choose a background picture"), kinds.joinToString(";") { "*.$it" }) { name -> kinds.any { name.endsWith(".$it", ignoreCase = true) } }?.let { file ->
                    val kept = runCatching { file.length() <= ShadowPicture.LARGEST && state.setPagePicture(file.readBytes()) }.getOrDefault(false)
                    problem = if (kept) null else t("That file is no picture Noctorium can use: a PNG, JPEG, WebP or GIF of up to 25 MB.")
                }
            }) { Text(if (backdrop.shown) t("Change picture") else t("Choose picture")) }
            if (backdrop.shown) TextButton({ state.forgetPagePicture() }) { Text(t("Remove")) }
        }
        problem?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
        if (backdrop.shown) {
            Spacer(Modifier.height(8.dp))
            AmountRow(t("Picture blur"), backdrop.blur, 0..PageBackdrop.MOST_BLUR) { blur -> state.updatePageBackdrop { copy(blur = blur) } }
            AmountRow(t("Picture darkness"), backdrop.dim, PageBackdrop.LEAST_DIM..95) { dim -> state.updatePageBackdrop { copy(dim = dim) } }
        }
    }
}

@Composable
private fun AmountRow(name: String, value: Int, range: IntRange, change: (Int) -> Unit) = SettingAnchor(name) {
    var dragging by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, fontSize = 13.sp, modifier = Modifier.width(120.dp))
        Slider(dragging, { dragging = it }, Modifier.weight(1f), valueRange = range.first.toFloat()..range.last.toFloat(), onValueChangeFinished = { change(dragging.roundToInt()) })
        Spacer(Modifier.width(10.dp))
        Text("${dragging.roundToInt()}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// --- Whole looks ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WholeLooksCard(preferences: NoctoriumPreferences, state: AppState) {
    var name by remember { mutableStateOf("") }
    var said by remember { mutableStateOf<String?>(null) }
    SettingsPanelCard {
        CardHeading(Icons.Default.AutoAwesome, t("Looks"))
        Spacer(Modifier.height(6.dp))
        Text(
            t("The theme, bars, seek bar, font, volume and lyrics together, in one click. Only how Noctorium looks: never your accounts or folders."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WholeLook.BUILT_IN.forEach { look ->
                val colours = look.theme?.colours ?: preferences.themeColours()
                Surface(
                    onClick = { state.wearLook(look); said = null },
                    shape = skinShape(RoundedCornerShape(12.dp)),
                    color = Color(colours.background),
                    border = BorderStroke(1.dp, Color(colours.accent).copy(alpha = .6f)),
                ) {
                    Column(Modifier.width(112.dp).padding(12.dp)) {
                        Text(look.name, color = Color(colours.text), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.width(60.dp).height(6.dp).background(Color(colours.accent), CircleShape))
                    }
                }
            }
        }
        if (preferences.lookBefore != null) {
            Spacer(Modifier.height(8.dp))
            TextButton({ state.undoLook() }) { Text(t("Undo the last look"), fontSize = 12.sp) }
        }
        Spacer(Modifier.height(8.dp))
        preferences.savedLooks.forEach { look ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(look.name, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton({ state.wearLook(look) }) { Text(t("Use"), fontSize = 12.sp) }
                TextButton({
                    val file = look.name.filter { it.isLetterOrDigit() || it in " -_" }.ifBlank { "look" }
                    saveTextFile(t("Save the look"), "$file.noctoriumlook.json", WholeLook.write(look))?.let { said = it }
                }) { Text(t("Export"), fontSize = 12.sp) }
                IconButton({ state.forgetLook(look.name) }, Modifier.size(30.dp)) { Icon(Icons.Default.Close, t("Forget {0}", look.name), Modifier.size(15.dp)) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                name, { name = it.take(SavedTheme.LONGEST_NAME) },
                label = { Text(t("Keep how it looks now as"), fontSize = 11.sp) }, singleLine = true, modifier = Modifier.weight(1f).tracksTyping(),
            )
            Button({ state.saveLook(name); name = "" }, enabled = name.isNotBlank()) { Text(t("Keep")) }
            TextButton({
                chooseFile(t("Open a look"), "*.json") { it.endsWith(".json", ignoreCase = true) }?.let { file ->
                    val look = runCatching { if (file.length() > 64 * 1024) null else state.takeLookFile(file.readText()) }.getOrNull()
                    said = if (look == null) t("That file is not a Noctorium look.") else t("{0} is kept with your looks.", look.name)
                }
            }) { Text(t("Import"), fontSize = 12.sp) }
        }
        said?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp) }
    }
}

/** Writes [text] where the listener says; what to tell them of it, or null when they closed the dialog. */
internal fun saveTextFile(title: String, name: String, text: String): String? {
    val dialog = java.awt.FileDialog(null as java.awt.Frame?, title, java.awt.FileDialog.SAVE)
    dialog.file = name
    dialog.isVisible = true
    val folder = dialog.directory ?: return null
    val file = dialog.file ?: return null
    return runCatching { File(folder, file).writeText(text); t("Saved as {0}.", file) }.getOrElse { t("It could not be saved: {0}", it.message) }
}

// --- Home's other layouts ---

private const val HOME_LIST_MOST = 5

/** A row of Home as a short list, in two columns where there is room. */
@Composable
internal fun HomeList(count: Int, row: @Composable (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 720.dp) 2 else 1
        val shown = minOf(count, HOME_LIST_MOST * columns)
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            for (column in 0 until columns) {
                Column(Modifier.weight(1f)) {
                    for (index in column until shown step columns) row(index)
                }
            }
        }
    }
}

/** One line of it: a song that plays or a playlist that opens. */
@Composable
internal fun HomeListRow(title: String, line: String?, cover: @Composable (Modifier) -> Unit, open: () -> Unit, menu: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(skinShape(RoundedCornerShape(10.dp))).clickable(onClick = open).padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cover(Modifier.size(44.dp).clip(skinShape(RoundedCornerShape(8.dp))))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            if (!line.isNullOrBlank()) Text(line, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        menu()
    }
}
