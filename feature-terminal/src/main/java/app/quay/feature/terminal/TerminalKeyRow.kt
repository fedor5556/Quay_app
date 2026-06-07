package app.quay.feature.terminal

import android.view.KeyEvent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.quay.client.core.terminal.TerminalController

private sealed interface KeyAction {
    data class Code(val keyCode: Int) : KeyAction
    data object Ctrl : KeyAction
    data class Text(val s: String) : KeyAction
}

private data class TermKey(val label: String, val action: KeyAction)

private val ESC = 27.toChar().toString() // ASCII ESC (0x1B)

// Esc/Tab/Ctrl/Alt/arrows/pipe and friends -- the keys a phone keyboard hides
// but an SSH session needs constantly. All route through the emulator's key
// listener so they honor application-cursor mode etc.
private val KEYS = listOf(
    TermKey("Esc", KeyAction.Code(KeyEvent.KEYCODE_ESCAPE)),
    TermKey("Tab", KeyAction.Code(KeyEvent.KEYCODE_TAB)),
    TermKey("Ctrl", KeyAction.Ctrl),
    // Sends ESC; followed by the next key this forms a Meta/Alt chord (e.g. Alt-b).
    TermKey("Alt", KeyAction.Text(ESC)),
    TermKey("<", KeyAction.Code(KeyEvent.KEYCODE_DPAD_LEFT)),
    TermKey("^", KeyAction.Code(KeyEvent.KEYCODE_DPAD_UP)),
    TermKey("v", KeyAction.Code(KeyEvent.KEYCODE_DPAD_DOWN)),
    TermKey(">", KeyAction.Code(KeyEvent.KEYCODE_DPAD_RIGHT)),
    TermKey("|", KeyAction.Text("|")),
    TermKey("/", KeyAction.Text("/")),
    TermKey("-", KeyAction.Text("-")),
    TermKey("~", KeyAction.Text("~")),
    TermKey("Home", KeyAction.Code(KeyEvent.KEYCODE_MOVE_HOME)),
    TermKey("End", KeyAction.Code(KeyEvent.KEYCODE_MOVE_END)),
    TermKey("PgUp", KeyAction.Code(KeyEvent.KEYCODE_PAGE_UP)),
    TermKey("PgDn", KeyAction.Code(KeyEvent.KEYCODE_PAGE_DOWN)),
    TermKey("Del", KeyAction.Code(KeyEvent.KEYCODE_FORWARD_DEL)),
)

/** Horizontally scrollable accessory key row shown above the soft keyboard. */
@Composable
fun TerminalKeyRow(controller: TerminalController, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            KEYS.forEach { key ->
                KeyCap(label = key.label) { dispatch(key.action, controller) }
            }
        }
    }
}

private fun dispatch(action: KeyAction, controller: TerminalController) {
    when (action) {
        is KeyAction.Code -> controller.sendKey(action.keyCode)
        KeyAction.Ctrl -> controller.toggleCtrl()
        is KeyAction.Text -> controller.sendText(action.s)
    }
}

@Composable
private fun KeyCap(label: String, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .widthIn(min = 44.dp),
    ) {
        Text(label, maxLines = 1)
    }
}
