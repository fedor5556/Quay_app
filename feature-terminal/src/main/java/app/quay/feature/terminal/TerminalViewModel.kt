package app.quay.feature.terminal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.quay.client.core.ssh.ServerHostKeyVerifier
import app.quay.client.core.ssh.SshAuth
import app.quay.client.core.ssh.SshConnector
import app.quay.client.core.ssh.SshTarget
import app.quay.client.core.terminal.StreamTermSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the terminal screen should show. */
sealed interface TerminalUiState {
    data object Connecting : TerminalUiState

    /** Connected; [session] drives the [app.quay.client.core.terminal.TerminalView]. */
    data class Connected(
        val session: StreamTermSession,
        val title: String,
        val hostKey: String,
    ) : TerminalUiState

    data class Failed(val message: String) : TerminalUiState

    data object Disconnected : TerminalUiState
}

/**
 * Owns the lifecycle of a single SSH shell session for M1's demo terminal.
 *
 * The session is created on the main thread (the emulator installs a Handler);
 * [SshConnector.open] does the blocking connect on IO and returns to the main
 * dispatcher before we build the [StreamTermSession].
 */
class TerminalViewModel : ViewModel() {

    private val _state = MutableStateFlow<TerminalUiState>(TerminalUiState.Connecting)
    val state: StateFlow<TerminalUiState> = _state.asStateFlow()

    private var session: StreamTermSession? = null

    fun connect(target: SshTarget, auth: SshAuth) {
        finishSession()
        _state.value = TerminalUiState.Connecting
        viewModelScope.launch {
            try {
                var hostKey = ""
                // M1: trust-on-first-use and surface the fingerprint. M2 replaces
                // this with persistent known-hosts pinning + change detection.
                val verifier = ServerHostKeyVerifier { _, _, keyType, fingerprint ->
                    hostKey = "$keyType $fingerprint"
                    true
                }
                val shell = SshConnector.open(target, auth, verifier)
                // Back on the main dispatcher here — safe to build the session.
                val s = StreamTermSession(
                    input = shell.input,
                    output = shell.output,
                    onResize = shell::resize,
                    onFinish = shell::close,
                )
                session = s
                _state.value = TerminalUiState.Connected(
                    session = s,
                    title = "${target.username}@${target.host}:${target.port}",
                    hostKey = hostKey,
                )
            } catch (t: Throwable) {
                _state.value = TerminalUiState.Failed(t.message ?: t.javaClass.simpleName)
            }
        }
    }

    fun disconnect() {
        finishSession()
        _state.value = TerminalUiState.Disconnected
    }

    private fun finishSession() {
        session?.let { runCatching { it.finish() } }
        session = null
    }

    override fun onCleared() {
        finishSession()
    }
}
