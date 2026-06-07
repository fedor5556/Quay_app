package app.quay.client.core.terminal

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

    init {
        setTermIn(input)
        setTermOut(output)
        setDefaultUTF8Mode(true)
    }

    override fun updateSize(columns: Int, rows: Int) {
        super.updateSize(columns, rows)
        onResize?.invoke(columns, rows)
    }

    override fun finish() {
        super.finish()
        onFinish?.invoke()
    }
}
