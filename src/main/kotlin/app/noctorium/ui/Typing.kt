package app.noctorium.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import java.awt.Component
import java.awt.Container
import java.awt.KeyboardFocusManager
import java.awt.Window
import java.beans.PropertyChangeListener
import java.util.concurrent.atomic.AtomicBoolean
import javax.swing.SwingUtilities

/**
 * Whether the caret is in a box somewhere, which is the one thing the keyboard shortcuts must know.
 *
 * The obvious assumption is wrong and was worth finding out the hard way: a focused text field does not
 * swallow an ordinary letter on its way past. The character goes into the box *and* the key event carries
 * on to the window, so typing "no surprises" into the search box put the text in and also toggled shuffle
 * three times and cycled repeat twice. Nothing about that is visible from reading either piece of code.
 *
 * So focus is tracked rather than assumed. Every text field says when it has the caret; the shortcut
 * handler ignores the unmodified bindings while one of them does.
 */
val LocalTyping = compositionLocalOf { mutableStateOf(false) }

/**
 * Marks a text field as one that takes the keyboard while it has focus.
 *
 * Losing focus clears the flag, including when the window does -- a field cannot be typed in while it is
 * not focused, so there is no state to leak between screens.
 */
@Composable
fun Modifier.tracksTyping(): Modifier {
    val typing = LocalTyping.current
    return onFocusChanged { typing.value = it.isFocused }
}

/** Gives [window]'s keyboard to what is drawn in it. Asked of the window itself, its frame takes it, and no key arrives. */
internal fun giveKeyboard(window: Window) {
    fun listening(component: Component): Component? =
        component.takeIf { it !== window && it.isFocusable && it.keyListeners.isNotEmpty() }
            ?: (component as? Container)?.components?.firstNotNullOfOrNull(::listening)
    (listening(window) ?: window).requestFocus()
}

/**
 * Where the shortcuts listen. A [window] that goes away -- into the tray, or behind another -- can come back with
 * nothing in it holding the keyboard, and then no shortcut works until something is clicked. Whatever still holds it
 * keeps it. AWT's word for it rather than Compose's: nothing is composed while it is away, so that misses it.
 */
@Composable
internal fun Modifier.keepsKeyboard(keyboard: FocusRequester, window: Window?): Modifier {
    val held = remember { AtomicBoolean() }
    DisposableEffect(window) {
        val manager = KeyboardFocusManager.getCurrentKeyboardFocusManager()
        val moved = PropertyChangeListener {
            // Once everything else that listens for the same has had its turn.
            SwingUtilities.invokeLater {
                val owner = manager.focusOwner
                when {
                    window == null || manager.focusedWindow !== window -> Unit
                    owner == null || owner === window -> giveKeyboard(window)
                    !held.get() -> runCatching { keyboard.requestFocus() }
                }
            }
        }
        MOVES.forEach { manager.addPropertyChangeListener(it, moved) }
        onDispose { MOVES.forEach { manager.removePropertyChangeListener(it, moved) } }
    }
    return onFocusChanged { held.set(it.hasFocus) }.focusRequester(keyboard)
}

/** What of the keyboard's whereabouts [keepsKeyboard] is told about. */
private val MOVES = listOf("focusOwner", "focusedWindow")
