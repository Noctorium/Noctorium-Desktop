package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import java.awt.event.MouseEvent

/**
 * The title bar of a window without the system's frame: Noctorium's window on Linux, unless Settings asks for the
 * desktop's own title bar, and always the Glass theme's there -- see SeeThroughWindow.
 *
 * Only what a title bar has to do -- dragging the window by it, a double-click to maximise and back, and the three
 * buttons -- drawn on the page or the glass rather than on a strip of another colour. The name is in the sidebar right
 * under it. The edges to resize by are Compose's own, which it gives any window without a frame.
 *
 * [colours] are a Windows skin's title bar and its writing, for the skins that have one.
 */
@Composable
fun FrameWindowScope.FramelessTitleBar(state: WindowState, colours: Pair<Int, Int>?, close: () -> Unit) {
    val maximised = state.placement == WindowPlacement.Maximized
    val toggleMaximised = {
        state.placement = if (maximised) WindowPlacement.Floating else WindowPlacement.Maximized
    }
    var managed by remember { mutableStateOf(WindowManagerMove.possible) }
    val bar = Modifier.fillMaxWidth().height(TITLE_BAR_HEIGHT.dp).then(if (colours == null) Modifier else Modifier.background(Color(colours.first)))
        // Listened for outside the dragging, so the dragging sees a press first and moves the window.
        .pointerInput(maximised) { detectTapGestures(onDoubleTap = { toggleMaximised() }) }
    val dragged: @Composable (@Composable () -> Unit) -> Unit = { content ->
        if (managed) {
            Box(bar.pointerInput(Unit) {
                detectDragGestures(onDragStart = {
                    if (WindowManagerMove.start(window)) releaseMouse(window) else managed = false
                }) { change, _ -> change.consume() }
            }) { content() }
        } else {
            WindowDraggableArea(bar) { content() }
        }
    }
    val ink = colours?.let { Color(it.second) } ?: MaterialTheme.colorScheme.onSurface
    dragged {
        Row(
            Modifier.fillMaxWidth().fillMaxHeight(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CaptionButton(t("Minimise"), ink, onClick = { state.isMinimized = true }) { colour ->
                drawLine(colour, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 1.dp.toPx())
            }
            CaptionButton(if (maximised) t("Restore") else t("Maximise"), ink, onClick = toggleMaximised) { colour ->
                val stroke = Stroke(1.dp.toPx())
                if (maximised) {
                    val inset = size.width * .25f
                    drawRect(colour, Offset(inset, 0f), size.copy(size.width - inset, size.height - inset), style = stroke)
                    drawRect(colour, Offset(0f, inset), size.copy(size.width - inset, size.height - inset), style = stroke)
                } else {
                    drawRect(colour, style = stroke)
                }
            }
            CaptionButton(t("Close"), ink, hover = CLOSE_RED, onClick = close) { colour ->
                val width = 1.dp.toPx()
                drawLine(colour, Offset.Zero, Offset(size.width, size.height), strokeWidth = width)
                drawLine(colour, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = width)
            }
        }
    }
}

/**
 * The button's release, which the window manager keeps to itself once it moves the window: without it the pages would
 * go on as if the mouse were held down.
 */
private fun releaseMouse(window: java.awt.Window) = java.awt.EventQueue.invokeLater {
    val at = window.mousePosition ?: java.awt.Point(0, 0)
    val under = javax.swing.SwingUtilities.getDeepestComponentAt(window, at.x, at.y) ?: return@invokeLater
    val there = javax.swing.SwingUtilities.convertPoint(window, at, under)
    under.dispatchEvent(MouseEvent(under, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(), 0, there.x, there.y, 1, false, MouseEvent.BUTTON1))
}

/** One of the three buttons at the right of the title bar: a glyph drawn in [draw], lit when pointed at. */
@Composable
private fun CaptionButton(
    label: String,
    ink: Color,
    onClick: () -> Unit,
    hover: Color? = null,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.(Color) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val lit = hover ?: ink.copy(alpha = .1f)
    val glyph = if (hovered && hover != null) Color.White else ink.copy(alpha = .86f)
    Box(
        Modifier
            .width(46.dp)
            .fillMaxHeight()
            .background(if (hovered) lit else Color.Transparent)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(10.dp).padding(0.dp)) { draw(glyph) }
    }
}

/** As tall as the title bars the desktops draw themselves. */
private const val TITLE_BAR_HEIGHT = 32

private val CLOSE_RED = Color(0xFFC42B1C)
