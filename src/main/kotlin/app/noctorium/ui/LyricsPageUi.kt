@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)

package app.noctorium.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.scene.ComposeSceneContext
import androidx.compose.ui.scene.ComposeSceneLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.unit.sp
import app.noctorium.auth.BrowserFence
import app.noctorium.auth.EmbeddedBrowserSession
import app.noctorium.core.AppState
import app.noctorium.language.t
import app.noctorium.lyrics.isLyricsPage
import app.noctorium.lyrics.TIDY_LYRICS_PAGE
import app.noctorium.lyrics.isPartOfLyricsPage
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.FilledTonalButton
import app.noctorium.ui.skins.IconButton
import app.noctorium.ui.skins.TextButton
import kotlin.math.ln

/** The menus, dialogs and tooltips open over a window, kept by [WatchLayers]. */
internal class OpenLayers {
    private val open = mutableStateListOf<WatchedLayer>()

    /** Whether one is open over [area], in the window's pixels. One that takes the keyboard covers all of it: a dialog dims the whole window. */
    fun cover(area: IntRect): Boolean = open.any { it.takesFocus || it.area.overlaps(area) }

    fun watch(context: ComposeSceneContext): ComposeSceneContext = object : ComposeSceneContext by context {
        override fun createLayer(density: Density, layoutDirection: LayoutDirection, focusable: Boolean, compositionContext: CompositionContext) =
            WatchedLayer(context.createLayer(density, layoutDirection, focusable, compositionContext)) { open -= it }.also { open += it }
    }
}

internal class WatchedLayer(private val layer: ComposeSceneLayer, private val closed: (WatchedLayer) -> Unit) : ComposeSceneLayer by layer {
    var area by mutableStateOf(layer.boundsInWindow)
        private set
    var takesFocus by mutableStateOf(layer.focusable)
        private set

    override var boundsInWindow: IntRect
        get() = layer.boundsInWindow
        set(value) { layer.boundsInWindow = value; area = value }

    override var focusable: Boolean
        get() = layer.focusable
        set(value) { layer.focusable = value; takesFocus = value }

    override fun close() { closed(this); layer.close() }
}

internal val LocalOpenLayers = staticCompositionLocalOf { OpenLayers() }

/** Lets what is in [content] ask whether a menu or a dialog is open over it. */
@Composable
internal fun WatchLayers(content: @Composable () -> Unit) {
    val context = SceneContext.LOCAL.current ?: return content()
    val layers = remember { OpenLayers() }
    CompositionLocalProvider(LocalOpenLayers provides layers, SceneContext.LOCAL provides remember(context) { layers.watch(context) }, content = content)
}

/** How much smaller a page is drawn in a panel [width] dp wide, so that one made for a screen still fits; in the browser's steps. */
internal fun pageZoom(width: Float): Double = (ln((width / 640.0).coerceIn(.75, 1.0)) / ln(1.2))

/**
 * The page a source keeps its lyrics on, in the lyrics panel: the real one, in the browser signing in uses too.
 *
 * That browser is a window of its own, drawn over everything Noctorium draws, so it steps aside while a menu or a
 * dialog is open. It is moved rather than taken out, which would load the page from the start.
 */
@Composable
internal fun LyricsPageHere(url: String?, source: String, state: AppState) {
    val scheme = MaterialTheme.colorScheme
    val session = remember { state.dataDirectory()?.let { EmbeddedBrowserSession(it.resolve("chromium")) } }
    var component by remember { mutableStateOf<java.awt.Component?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var area by remember { mutableStateOf(IntRect.Zero) }
    val covered = LocalOpenLayers.current.cover(area)
    val density = LocalDensity.current
    val zoom = pageZoom(area.width / density.density)
    val wanted by rememberUpdatedState(url)
    val atZoom by rememberUpdatedState(zoom)

    DisposableEffect(session) { onDispose { session?.dispose() } }
    LaunchedEffect(url, session) {
        if (url == null) return@LaunchedEffect
        problem = null
        if (session == null) {
            problem = t("Noctorium has nowhere to store the browser on this system.")
        } else if (component != null) {
            session.navigate(url)
        } else {
            runCatching {
                session.start(
                    url = url,
                    onProgress = {},
                    onPageLoaded = { session.zoom(atZoom); session.run(TIDY_LYRICS_PAGE) },
                    fence = BrowserFence(::isLyricsPage, ::isPartOfLyricsPage, state::openExternalUrl) { problem = t("The page could not be opened.") },
                )
            }.onSuccess { component = it; if (wanted != url) wanted?.let(session::navigate) }
                .onFailure { problem = t("Could not start the embedded browser: {0}", it.message?.take(180)) }
        }
    }
    LaunchedEffect(zoom) { if (component != null) session?.zoom(zoom) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(source, Modifier.weight(1f), color = scheme.onSurfaceVariant, fontSize = 11.sp)
            TextButton({ (session?.currentUrl()?.takeIf(::isLyricsPage) ?: url)?.let(state::openExternalUrl) }) { Text(t("Open in browser"), fontSize = 11.sp) }
            IconButton({ state.showLyricsPageHere(false) }, Modifier.size(34.dp)) { Icon(Icons.Default.Close, t("Close"), Modifier.size(18.dp)) }
        }
        Box(
            Modifier.weight(1f).fillMaxWidth().clipToBounds().onGloballyPositioned { area = it.boundsInWindow().roundToIntRect() },
            contentAlignment = Alignment.Center,
        ) {
            val page = component
            val said = problem
            when {
                said != null -> Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(said, color = scheme.onSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    FilledTonalButton({ problem = null; url?.let { session?.navigate(it) } }) { Text(t("Try again")) }
                }
                page == null || url == null -> CircularProgressIndicator(Modifier.size(34.dp), strokeWidth = 3.dp)
            }
            if (page != null) {
                val aside = covered || said != null || url == null
                SwingPanel(
                    background = scheme.surface,
                    factory = { page },
                    modifier = Modifier.fillMaxSize().offset(x = if (aside) (-20_000).dp else 0.dp),
                )
            }
        }
    }
}