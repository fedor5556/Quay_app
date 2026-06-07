package app.quay.client.core.vault

import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Manages the vault's master secret without ever writing it in the clear.
 *
 * A random 32-byte SQLCipher passphrase is generated once and stored encrypted
 * by an AES-256-GCM key that lives in the Android Keystore (StrongBox where the
 * device supports it). The Keystore key is non-exportable and — when the device
 * has a secure lock — released only after the user authenticates, so the vault
 * passphrase is unavailable until biometric/credential unlock.
 *
 * Note: the auth validity window is fixed at vault creation ([AUTH_VALIDITY_SECONDS]);
 * the app enforces its own configurable lock timeout on top of this.
 */
class VaultKeyManager(private val context: Context) {

    private val blobFile: File get() = File(context.filesDir, BLOB_NAME)

    /** True once a vault passphrase has been created and wrapped. */
    fun isInitialized(): Boolean = blobFile.exists() && keystoreKey() != null

    /** Whether the device can gate the key behind a biometric/credential prompt. */
    fun deviceCanAuthenticate(): Boolean {
        val km = context.getSystemService(KeyguardManager::class.java)
        return km?.isDeviceSecure == true
    }

    /**
     * First-run setup: create the Keystore key and a fresh random passphrase,
     * wrap it, and return the raw passphrase for opening the DB.
     *
     * @param requireAuth gate the key behind device authentication. Ignored
     *        (forced false) if the device has no secure lock.
     */
    fun createVault(requireAuth: Boolean): ByteArray {
        require(!blobFile.exists()) { "Vault already initialized" }
        val gateBehindAuth = requireAuth && deviceCanAuthenticate()
        val key = generateKeystoreKey(gateBehindAuth)

        val passphrase = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key) }
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(passphrase)

        // [iv.size:1][iv][ciphertext]
        blobFile.outputStream().use { out ->
            out.write(iv.size)
            out.write(iv)
            out.write(ciphertext)
        }
        return passphrase
    }

    /**
     * Decrypt and return the DB passphrase. If the Keystore key requires
     * authentication, the caller must have authenticated within the validity
     * window or this throws [android.security.keystore.UserNotAuthenticatedException].
     */
    fun loadPassphrase(): ByteArray {
        val key = keystoreKey() ?: error("Vault not initialized")
        val bytes = blobFile.readBytes()
        val ivLen = bytes[0].toInt()
        val iv = bytes.copyOfRange(1, 1 + ivLen)
        val ciphertext = bytes.copyOfRange(1 + ivLen, bytes.size)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        }
        return cipher.doFinal(ciphertext)
    }

    /** Permanently destroy the wrapping key and the wrapped passphrase. */
    fun reset() {
        runCatching { keyStore().deleteEntry(KEY_ALIAS) }
        blobFile.delete()
    }

    private fun generateKeystoreKey(requireAuth: Boolean): SecretKey {
        fun build(strongBox: Boolean): SecretKey {
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            ).apply {
                setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                setKeySize(256)
                if (requireAuth) {
                    setUserAuthenticationRequired(true)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        setUserAuthenticationParameters(
                            AUTH_VALIDITY_SECONDS,
                            KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL,
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        setUserAuthenticationValidityDurationSeconds(AUTH_VALIDITY_SECONDS)
                    }
                }
                if (strongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    setIsStrongBoxBacked(true)
                }
            }.build()
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            generator.init(spec)
            return generator.generateKey()
        }

        val hasStrongBox = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)
        return try {
            build(strongBox = hasStrongBox)
        } catch (_: Exception) {
            // StrongBox can refuse (size/availability); fall back to TEE.
            build(strongBox = false)
        }
    }

    private fun keystoreKey(): SecretKey? =
        (keyStore().getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey

    private fun keyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "quay_vault_kek"
        const val BLOB_NAME = "quay-vault.kek"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
        const val PASSPHRASE_BYTES = 32
        const val AUTH_VALIDITY_SECONDS = 300
    }
}
