package app.quay.client.core.vault

import android.content.Context
import android.security.keystore.UserNotAuthenticatedException
import androidx.fragment.app.FragmentActivity
import app.quay.client.core.model.AppSettings
import app.quay.client.core.vault.db.VaultDatabaseFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Entry point to the encrypted vault. Owns the [VaultKeyManager] and exposes the
 * unlocked [VaultRepository] reactively. A single instance should live for the
 * app's lifetime (construct with the application context).
 */
class VaultManager(private val context: Context) {

    private val keyManager = VaultKeyManager(context)

    private val _repository = MutableStateFlow<VaultRepository?>(null)

    /** Non-null exactly while the vault is unlocked. */
    val repository: StateFlow<VaultRepository?> = _repository.asStateFlow()

    val isUnlocked: Boolean get() = _repository.value != null

    /** True once a vault exists; false on a fresh install. */
    fun isInitialized(): Boolean = keyManager.isInitialized()

    /** Whether the device has a secure lock we can gate the vault behind. */
    fun deviceCanAuthenticate(): Boolean = keyManager.deviceCanAuthenticate()

    /**
     * First-run setup. Creates the hardware-wrapped passphrase, opens the DB, and
     * seeds default settings. Pass [requireAuth]=true to gate the vault behind
     * biometric/credential unlock when the device supports it.
     */
    suspend fun initialize(requireAuth: Boolean) = withContext(Dispatchers.IO) {
        val passphrase = keyManager.createVault(requireAuth)
        openWith(passphrase)
        val gated = requireAuth && keyManager.deviceCanAuthenticate()
        _repository.value?.upsertSettings(AppSettings(biometricLockEnabled = gated))
    }

    /**
     * Unlock an existing vault. If the wrapping key needs authentication, shows a
     * biometric/credential prompt first. Returns the outcome; on [UnlockResult.Success]
     * the [repository] flow emits a non-null value.
     */
    suspend fun unlock(activity: FragmentActivity): UnlockResult {
        // The key may still be authorized within its validity window.
        loadAndOpen()?.let { return it }
        return when (
            val auth = BiometricUnlock.authenticate(
                activity,
                title = "Unlock Quay",
                subtitle = "Authenticate to access your hosts and keys",
            )
        ) {
            is BiometricUnlock.Result.Success ->
                loadAndOpen() ?: UnlockResult.Error("Vault unlock failed after authentication")
            is BiometricUnlock.Result.Cancelled -> UnlockResult.Cancelled
            is BiometricUnlock.Result.Error -> UnlockResult.Error(auth.message)
        }
    }

    /** Close the DB and drop the repository; the passphrase must be re-derived to reopen. */
    fun lock() {
        _repository.value?.close()
        _repository.value = null
    }

    /** Destroy the vault entirely (key + encrypted DB). Irreversible. */
    suspend fun reset() = withContext(Dispatchers.IO) {
        lock()
        keyManager.reset()
        context.getDatabasePath("quay-vault.db").delete()
    }

    /** @return [UnlockResult.Success], an error, or null when authentication is required. */
    private suspend fun loadAndOpen(): UnlockResult? = withContext(Dispatchers.IO) {
        try {
            openWith(keyManager.loadPassphrase())
            UnlockResult.Success
        } catch (_: UserNotAuthenticatedException) {
            null
        } catch (t: Throwable) {
            UnlockResult.Error(t.message ?: "Vault unlock failed")
        }
    }

    private fun openWith(passphrase: ByteArray) {
        val db = VaultDatabaseFactory.open(context, passphrase)
        passphrase.fill(0)
        _repository.value = VaultRepository(db)
    }
}

sealed interface UnlockResult {
    data object Success : UnlockResult
    data object Cancelled : UnlockResult
    data class Error(val message: String) : UnlockResult
}
