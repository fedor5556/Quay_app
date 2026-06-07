package app.quay.client.core.model

/** How a host authenticates. */
enum class AuthType { PASSWORD, KEY, AGENT }

/** Key algorithm for a [KEY][AuthType.KEY] identity. */
enum class KeyAlgorithm { ED25519, ECDSA_P256, RSA }

/**
 * Where a key identity's private material lives.
 *
 * - [VAULT]: the private key is stored (encrypted) in the local vault and is
 *   portable — it can be exported and moved to another device.
 * - [HARDWARE]: the private key was generated inside the Android Keystore
 *   (StrongBox where available) and is non-exportable; only [Identity.keystoreAlias]
 *   references it. Android Keystore cannot hardware-back ed25519, so hardware
 *   identities are [ECDSA_P256][KeyAlgorithm.ECDSA_P256] (or RSA).
 */
enum class KeyStorage { VAULT, HARDWARE }

/**
 * A reusable credential: a key, a password, or an agent reference. Secrets
 * ([privateKeyPem], [password], [passphrase]) are only ever persisted inside the
 * encrypted vault.
 */
data class Identity(
    val id: Long = 0,
    val label: String,
    val authType: AuthType,
    /** Default login user for hosts that reference this identity. */
    val username: String,
    val keyAlgorithm: KeyAlgorithm? = null,
    val storage: KeyStorage = KeyStorage.VAULT,
    /** OpenSSH-format public key line; safe to display/share. */
    val publicKey: String? = null,
    /** PEM private key — present only when [storage] is [KeyStorage.VAULT]. */
    val privateKeyPem: String? = null,
    /** Optional passphrase protecting [privateKeyPem]. */
    val passphrase: String? = null,
    /** Keystore alias — present only when [storage] is [KeyStorage.HARDWARE]. */
    val keystoreAlias: String? = null,
    /** Present only when [authType] is [AuthType.PASSWORD]. */
    val password: String? = null,
)
