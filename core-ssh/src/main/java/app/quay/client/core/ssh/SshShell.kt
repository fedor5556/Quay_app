package app.quay.client.core.ssh

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.common.SecurityUtils
import net.schmizz.sshj.common.KeyType
import net.schmizz.sshj.connection.channel.direct.Session
import net.schmizz.sshj.connection.channel.direct.SessionChannel
import net.schmizz.sshj.transport.verification.HostKeyVerifier
import net.schmizz.sshj.userauth.password.PasswordFinder
import net.schmizz.sshj.userauth.password.Resource
import java.io.InputStream
import java.io.OutputStream
import java.security.PublicKey

/**
 * A live interactive SSH shell: the byte streams to feed the terminal emulator,
 * plus window-resize and teardown. Created by [SshConnector].
 */
class SshShellSession internal constructor(
    private val client: SSHClient,
    private val session: Session,
    private val shell: Session.Shell,
) {
    // Serializes every packet we send on this channel. Terminal data is written
    // from the emulator's writer thread while window-change requests come from
    // the UI thread; letting those hit sshj's transport concurrently corrupts
    // the outbound packet stream (server reports "bad packet length / message
    // authentication code incorrect"). One lock makes each outbound send atomic.
    private val sendLock = Any()

    /** Bytes coming *from* the server (stdout/stderr of the remote shell). */
    val input: InputStream get() = shell.inputStream

    /** Bytes going *to* the server (the remote shell's stdin), serialized against [resize]. */
    val output: OutputStream = object : OutputStream() {
        private val raw = shell.outputStream
        override fun write(b: Int) = synchronized(sendLock) { raw.write(b) }
        override fun write(b: ByteArray, off: Int, len: Int) = synchronized(sendLock) { raw.write(b, off, len) }
        override fun write(b: ByteArray) = synchronized(sendLock) { raw.write(b) }
        override fun flush() = synchronized(sendLock) { raw.flush() }
        override fun close() = synchronized(sendLock) { raw.close() }
    }

    val isConnected: Boolean get() = client.isConnected

    /** Tell the remote PTY the window changed so curses apps (tmux/vim) reflow. */
    fun resize(cols: Int, rows: Int) {
        if (cols <= 0 || rows <= 0) return
        synchronized(sendLock) {
            runCatching { (session as SessionChannel).changeWindowDimensions(cols, rows, 0, 0) }
        }
    }

    /** Close the channel and disconnect. Safe to call more than once. */
    fun close() {
        runCatching { shell.close() }
        runCatching { session.close() }
        runCatching { client.disconnect() }
    }
}

/** Opens [SshShellSession]s. */
object SshConnector {

    /** Connect, authenticate, allocate a PTY and start an interactive shell. Blocking work runs on IO. */
    suspend fun open(
        target: SshTarget,
        auth: SshAuth,
        verifier: ServerHostKeyVerifier,
        geometry: PtyGeometry = PtyGeometry(),
        connectTimeoutMs: Int = 15_000,
    ): SshShellSession = withContext(Dispatchers.IO) {
        SshSecurity.ensureInstalled()

        // Default config negotiates modern AEAD crypto (chacha20-poly1305,
        // aes*-gcm) with the server. Earlier "bad packet length / MAC incorrect"
        // aborts were NOT a cipher problem — they came from issuing PTY
        // window-change requests on the Android main thread (see
        // StreamTermSession's debounced, background-thread resize).
        val client = SSHClient()
        client.connectTimeout = connectTimeoutMs
        client.addHostKeyVerifier(verifier.toSshj())

        client.connect(target.host, target.port)
        try {
            authenticate(client, target, auth)

            val session = client.startSession()
            session.allocatePTY(geometry.term, geometry.cols, geometry.rows, 0, 0, emptyMap())
            val shell = session.startShell()
            SshShellSession(client, session, shell)
        } catch (t: Throwable) {
            runCatching { client.disconnect() }
            throw t
        }
    }

    private fun authenticate(client: SSHClient, target: SshTarget, auth: SshAuth) {
        when (auth) {
            is SshAuth.Password -> client.authPassword(target.username, auth.password)
            is SshAuth.PrivateKey -> {
                val finder = auth.passphrase?.let { pass ->
                    object : PasswordFinder {
                        override fun reqPassword(resource: Resource<*>?): CharArray = pass.copyOf()
                        override fun shouldRetry(resource: Resource<*>?): Boolean = false
                    }
                }
                val keys = client.loadKeys(auth.pem, null, finder)
                client.authPublickey(target.username, keys)
            }
        }
    }
}

/** Adapt Quay's [ServerHostKeyVerifier] to sshj's interface. */
private fun ServerHostKeyVerifier.toSshj(): HostKeyVerifier = object : HostKeyVerifier {
    override fun verify(hostname: String, port: Int, key: PublicKey): Boolean {
        val keyType = runCatching { KeyType.fromKey(key).toString() }.getOrDefault("unknown")
        val fingerprint = runCatching { SecurityUtils.getFingerprint(key) }.getOrDefault("(unavailable)")
        return this@toSshj.verify(hostname, port, keyType, fingerprint)
    }

    // Host-key algorithm negotiation hint; empty until known-hosts lands in M2.
    override fun findExistingAlgorithms(hostname: String, port: Int): List<String> = emptyList()
}
