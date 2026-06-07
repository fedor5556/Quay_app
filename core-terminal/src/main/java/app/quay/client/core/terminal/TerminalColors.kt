package app.quay.client.core.terminal

import androidx.compose.runtime.Immutable
import app.quay.client.core.terminal.emulator.ColorScheme

/**
 * Default foreground/background/cursor colors for the terminal.
 *
 * Only the *defaults* are configurable here; the 16- and 256-color ANSI palette
 * is the standard xterm palette baked into the vendored renderer, so colored
 * programs (tmux, vim, htop) render with familiar colors regardless of theme.
 *
 * Colors are ARGB ints (e.g. `0xFF101414.toInt()`).
 */
@Immutable
data class TerminalColors(
    val foreground: Int,
    val background: Int,
    val cursorForeground: Int = background,
    val cursorBackground: Int = foreground,
) {
    internal fun toEmulator(): ColorScheme =
        ColorScheme(foreground, background, cursorForeground, cursorBackground)

    companion object {
        /** Calm near-black background with soft off-white text. */
        val Dark = TerminalColors(
            foreground = 0xFFE6E6E6.toInt(),
            background = 0xFF0E1414.toInt(),
            cursorForeground = 0xFF0E1414.toInt(),
            cursorBackground = 0xFF7FE0D4.toInt(),
        )

        /** Paper-white background for bright environments. */
        val Light = TerminalColors(
            foreground = 0xFF1B1B1B.toInt(),
            background = 0xFFFBFBFB.toInt(),
            cursorForeground = 0xFFFBFBFB.toInt(),
            cursorBackground = 0xFF1F6F66.toInt(),
        )
    }
}
