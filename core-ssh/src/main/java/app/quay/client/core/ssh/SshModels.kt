package app.quay.client.core.ssh

/** Where and as whom to connect. */
data class SshTarget(
    val host: String,
    val port: Int = 22,
    val username: String,
)

/** How to authenticate. Credentials are held only as long as a connection needs them. */
sealed interface SshAuth {
    /** Password authentication. */
    data class Password(val password: CharArray) : SshAuth {
        override fun equals(other: Any?) =
            this === other || (other is Password && password.contentEquals(other.password))
        override fun hashCode() = password.contentHashCode()
    }

    /** Private-key authentication from an OpenSSH/PEM private key string. */
    data class PrivateKey(val pem: String, val passphrase: CharArray? = null) : SshAuth {
        override fun equals(other: Any?) = this === other ||
            (other is PrivateKey && pem == other.pem && passphraseEquals(other.passphrase))
        private fun passphraseEquals(o: CharArray?) =
            (passphrase == null && o == null) || (passphrase != null && o != null && passphrase.contentEquals(o))
        override fun hashCode() = 31 * pem.hashCode() + (passphrase?.contentHashCode() ?: 0)
    }
}

/**
 * Decision point for trusting a server's host key.
 *
 * M1 uses a simple accepting/TOFU implementation that surfaces the fingerprint;
 * M2 replaces it with persistent known-hosts pinning + change detection.
 */
fun interface ServerHostKeyVerifier {
    /**
     * @param keyType e.g. "ssh-ed25519", "ecdsa-sha2-nistp256", "ssh-rsa".
     * @param fingerprint a human-readable fingerprint of the key.
     * @return true to accept and continue connecting.
     */
    fun verify(host: String, port: Int, keyType: String, fingerprint: String): Boolean
}

/** Initial PTY geometry; the view corrects this on first layout. */
data class PtyGeometry(
    val cols: Int = 80,
    val rows: Int = 24,
    val term: String = "xterm-256color",
)
