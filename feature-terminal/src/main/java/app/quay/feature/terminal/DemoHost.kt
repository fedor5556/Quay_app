package app.quay.feature.terminal

import app.quay.client.core.ssh.SshAuth
import app.quay.client.core.ssh.SshTarget

/**
 * Hardcoded connection for the M1 demo terminal (per the roadmap: "Hardcode one
 * host, get an interactive shell"). Replaced by the host list in M2.
 *
 * `10.0.2.2` is the host machine as seen from the Android emulator, so this
 * targets an SSH server running on the developer's PC. Bring one up with:
 *
 * ```
 * docker run -d --name quay-sshd -p 2222:2222 \
 *   -e USER_NAME=quay -e USER_PASSWORD=quay -e PASSWORD_ACCESS=true \
 *   -e SUDO_ACCESS=true linuxserver/openssh-server
 * ```
 */
object DemoHost {
    val target = SshTarget(host = "10.0.2.2", port = 2222, username = "quay")
    val auth: SshAuth get() = SshAuth.Password("quay".toCharArray())
}
