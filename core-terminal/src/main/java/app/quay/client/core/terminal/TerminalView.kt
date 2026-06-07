package app.quay.client.core.terminal

import android.content.Context
import android.os.SystemClock
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.quay.client.core.terminal.emulator.EmulatorView
import app.quay.client.core.terminal.emulator.TermSession

/**
 * Imperative handle for driving the terminal from Compose UI (e.g. the
 * programmer key row). Obtain one with [rememberTerminalController] and pass it
 * to [TerminalView].
 */
@Stable
class TerminalController {
    internal var view: EmulatorView? = null

    private fun dispatch(keyCode: Int, meta: Int) {
        val v = view ?: return
        val t = SystemClock.uptimeMillis()
        v.onKeyDown(keyCode, KeyEvent(t, t, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        v.onKeyUp(keyCode, KeyEvent(t, t, KeyEvent.ACTION_UP, keyCode, 0, meta))
    }

    /**
     * Send a key by Android keycode. Arrow keys, Esc, Tab, Home/End, etc. are
     * encoded correctly for the terminal (including application-cursor mode)
     * because they route through the emulator's key listener.
     */
    fun sendKey(keyCode: Int, ctrl: Boolean = false, alt: Boolean = false, shift: Boolean = false) {
        var meta = 0
        if (ctrl) meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (alt) meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        if (shift) meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        dispatch(keyCode, meta)
    }

    /**
     * Toggle a sticky Ctrl modifier that applies to the NEXT key pressed —
     * including text committed by the soft keyboard (IME-safe). Tap, then type
     * "c" for Ctrl-C.
     */
    fun toggleCtrl() = view?.sendControlKey() ?: Unit

    /** Toggle a sticky Fn modifier applied to the next key. */
    fun toggleFn() = view?.sendFnKey() ?: Unit

    /** Write text straight to the remote shell (used for symbol keys like '|'). */
    fun sendText(text: String) {
        view?.termSession?.write(text)
    }

    /** Give the terminal focus and raise the soft keyboard. */
    fun focusAndShowKeyboard() {
        val v = view ?: return
        v.requestFocus()
        val imm = v.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT)
    }
}

@Composable
fun rememberTerminalController(): TerminalController = remember { TerminalController() }

/**
 * Renders a [TermSession] using the vendored Apache-2.0 emulator engine, hosted
 * in a Compose [AndroidView]. The view self-sizes to its bounds and reports the
 * resulting rows/cols back to the session (which drives a remote PTY resize when
 * the session forwards it).
 */
@Composable
fun TerminalView(
    session: TermSession,
    modifier: Modifier = Modifier,
    controller: TerminalController = rememberTerminalController(),
    textSizeSp: Int = 14,
    colors: TerminalColors = TerminalColors.Dark,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val view = remember(session) {
        EmulatorView(context, session, context.resources.displayMetrics).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            setTextSize(textSizeSp)
            setColorScheme(colors.toEmulator())
            // Grab focus once laid out so the IME binds to this view.
            post { requestFocus() }
        }
    }

    DisposableEffect(view) {
        controller.view = view
        onDispose { if (controller.view === view) controller.view = null }
    }

    DisposableEffect(lifecycleOwner, view) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            view.onPause()
        }
    }

    LaunchedEffect(view, textSizeSp) { view.setTextSize(textSizeSp) }
    LaunchedEffect(view, colors) { view.setColorScheme(colors.toEmulator()) }

    AndroidView(
        factory = { view },
        modifier = modifier,
        onRelease = { it.onPause() },
    )
}
