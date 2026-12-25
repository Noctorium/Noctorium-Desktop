package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.noctorium.ui.icons.Icon
import kotlinx.coroutines.launch

/**
 * A row of cards wider than the page. A mouse's wheel goes up and down, which is the page's, so the row has a button
 * at each end there is more behind, and can be dragged; Shift and the wheel, or a touchpad, work as ever.
 */
@Composable
internal fun Shelf(gap: Dp, content: LazyListScope.() -> Unit) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val moving = LocalMotion.current
    fun page(way: Int) {
        // Not quite a whole row, so the card that was cut off at the edge is seen whole after it.
        val by = list.layoutInfo.viewportSize.width * .8f * way
        scope.launch { if (moving) list.animateScrollBy(by) else list.scrollBy(by) }
    }
    Box(Modifier.fillMaxWidth()) {
        LazyRow(Modifier.fillMaxWidth().dragSideways(list), state = list, horizontalArrangement = Arrangement.spacedBy(gap), content = content)
        if (list.canScrollBackward) ShelfArrow(Icons.Default.ChevronLeft, t("Scroll back"), Modifier.align(Alignment.CenterStart)) { page(-1) }
        if (list.canScrollForward) ShelfArrow(Icons.Default.ChevronRight, t("Scroll on"), Modifier.align(Alignment.CenterEnd)) { page(1) }
    }
}

@Composable
private fun ShelfArrow(icon: ImageVector, does: String, modifier: Modifier, press: () -> Unit) {
    Box(
        modifier.padding(4.dp).shadow(6.dp, CircleShape).clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClickLabel = does, onClick = press)
            .size(38.dp),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, does, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurface) }
}

/** Dragged with the mouse, as a finger would: Compose scrolls a row by touch and by wheel, never by a mouse's drag. */
@Composable
internal fun Modifier.dragSideways(row: ScrollableState): Modifier =
    draggable(rememberDraggableState { row.dispatchRawDelta(-it) }, Orientation.Horizontal)
