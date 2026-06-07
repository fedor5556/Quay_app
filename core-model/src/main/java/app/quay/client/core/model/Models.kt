package app.quay.client.core.model

/**
 * A pinned server host key (trust-on-first-use record). A connection is allowed
 * only if the presented key matches the stored [fingerprint] for the
 * ([host], [port]) pair; a mismatch is a blocking warning.
 */
data class KnownHost(
    val id: Long = 0,
    val host: String,
    val port: Int = 22,
    /** e.g. "ssh-ed25519", "ecdsa-sha2-nistp256". */
    val keyType: String,
    /** Human-readable fingerprint (e.g. SHA256 base64). */
    val fingerprint: String,
)

/** A saved command the user can paste/run quickly. */
data class Snippet(
    val id: Long = 0,
    val name: String,
    val command: String,
)

/** App-wide preferences. Persisted as a single row in the vault. */
data class AppSettings(
    val biometricLockEnabled: Boolean = true,
    val lockTimeoutSeconds: Int = 300,
    val theme: AppTheme = AppTheme.SYSTEM,
)

enum class AppTheme { SYSTEM, LIGHT, DARK }
