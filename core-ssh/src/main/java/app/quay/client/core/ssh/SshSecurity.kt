package app.quay.client.core.ssh

import net.schmizz.sshj.common.SecurityUtils
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.security.Security

/**
 * Installs the full BouncyCastle provider for SSH crypto.
 *
 * Android ships a deliberately stripped-down provider also named "BC"
 * (`com.android.org.bouncycastle.*`) that is missing algorithms sshj needs
 * (e.g. several KEX/cipher/signature combinations). We remove it and insert the
 * complete BouncyCastle from `bcprov-jdk18on`, then point sshj at it.
 *
 * Must be called once before opening any SSH connection. It is idempotent and
 * thread-safe.
 */
object SshSecurity {
    @Volatile
    private var installed = false

    @Synchronized
    fun ensureInstalled() {
        if (installed) return

        // Replace Android's limited "BC" with the full BouncyCastle provider.
        Security.removeProvider(BouncyCastleProvider.PROVIDER_NAME)
        Security.insertProviderAt(BouncyCastleProvider(), 1)

        // Tell sshj to source crypto from the provider we just installed and not
        // to attempt registering a different one.
        SecurityUtils.setRegisterBouncyCastle(true)
        SecurityUtils.setSecurityProvider(BouncyCastleProvider.PROVIDER_NAME)

        installed = true
    }
}
