package app.quay.feature.terminal

import androidx.compose.runtime.Composable

/**
 * Entry point composable for the terminal feature.
 *
 * M1: connects to a single hardcoded [DemoHost] and opens an interactive shell
 * through sshj + the vendored VT/ANSI emulator. M2 will pass a real [SshTarget]
 * selected from the host list.
 */
@Composable
fun TerminalRoute(onBack: () -> Unit) {
    TerminalScreen(
        target = DemoHost.target,
        auth = DemoHost.auth,
        onBack = onBack,
    )
}
