package app.quay.client.core.terminal

import android.os.Handler
import android.os.HandlerThread
import app.quay.client.core.terminal.emulator.TermSession
import java.io.InputStream
import java.io.OutputStream

/**
 * A terminal session driven by a pair of byte streams (e.g. an SSH shell
 * channel). Keeps the vendored emulator classes encapsulated inside
 * `:core-terminal` — callers only deal with streams and callbacks.
 *
 * Construct on the main thread (the underlying session installs a [android.os.Handler]).
 *
 * @param onResize invoked whenever the view recomputes its rows/cols, so the
 *        transport can resize the remote PTY.
 * @param onFinish invoked when the session ends, so the transport can be closed.
 */
open class StreamTermSession(
    input: InputStream,
    output: OutputStream,
    private val onResize: ((cols: Int, rows: Int) -> Unit)? = null,
    private val onFinish: (() -> Unit)? = null,
) : TermSession() {

    private var lastCols = -1
    private var lastRows = -1
    // Resize is debounced AND dispatched off the Android main thread: window-change
    // requests issued from main corrupt sshj's outbound stream on some servers,
    // while the same request from a background thread (as sshj uses for setup) is
    // clean. A dedicated single-thread looper gives both behaviours.
    private val resizeThread = HandlerThread("quay-resize").apply { start() }
    private val resizeHandler = Handler(resizeThread.looper)
    private var pendingResize: Runnable? = null

    init {
        setTermIn(input)
        setTermOut(output)
        setDefaultUTF8Mode(true)
    }

    override fun updateSize(columns: Int, rows: Int) {
        super.updateSize(columns, rows)
        // EmulatorView.onDraw calls updateSize every frame; during the screen's
        // enter transition and soft-keyboard animations the view sweeps through
        // many intermediate sizes. Each distinct rows/cols would otherwise emit a
        // window-change packet, and that burst of channel requests (racing the
        // reader/writer threads) corrupts sshj's outbound stream — the server
        // then aborts with "bad packet length / MAC incorrect". Debounce so we
        // send exactly one window-change once the size settles.
        val cb = onResize ?: return
        if (columns == lastCols && rows == lastRows) return
        lastCols = columns
        lastRows = rows
        pendingResize?.let { resizeHandler.removeCallbacks(it) }
        val runnable = Runnable { cb(columns, rows) }
        pendingResize = runnable
        resizeHandler.postDelayed(runnable, RESIZE_DEBOUNCE_MS)
    }

    private companion object {
        const val RESIZE_DEBOUNCE_MS = 400L
    }

    override fun finish() {
        super.finish()
        resizeThread.quitSafely()
        onFinish?.invoke()
    }
}
