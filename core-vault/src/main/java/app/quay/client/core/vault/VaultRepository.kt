package app.quay.client.core.vault

import app.quay.client.core.model.AppSettings
import app.quay.client.core.model.Host
import app.quay.client.core.model.Identity
import app.quay.client.core.model.KnownHost
import app.quay.client.core.model.Snippet
import app.quay.client.core.vault.db.VaultDatabase
import app.quay.client.core.vault.db.toDomain
import app.quay.client.core.vault.db.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Domain-level access to the unlocked vault. All reads are reactive [Flow]s of
 * [core-model][app.quay.client.core.model] types; entities never escape this module.
 * Obtained from [VaultManager] once the vault is unlocked.
 */
class VaultRepository internal constructor(private val db: VaultDatabase) {

    val hosts: Flow<List<Host>> = db.hostDao().observeAll().map { it.map { e -> e.toDomain() } }
    val identities: Flow<List<Identity>> =
        db.identityDao().observeAll().map { it.map { e -> e.toDomain() } }
    val knownHosts: Flow<List<KnownHost>> =
        db.knownHostDao().observeAll().map { it.map { e -> e.toDomain() } }
    val snippets: Flow<List<Snippet>> =
        db.snippetDao().observeAll().map { it.map { e -> e.toDomain() } }
    val settings: Flow<AppSettings> =
        db.settingsDao().observe().map { it?.toDomain() ?: AppSettings() }

    suspend fun getHost(id: Long): Host? = db.hostDao().get(id)?.toDomain()
    suspend fun upsertHost(host: Host): Long = db.hostDao().upsert(host.toEntity())
    suspend fun deleteHost(id: Long) = db.hostDao().delete(id)

    suspend fun getIdentity(id: Long): Identity? = db.identityDao().get(id)?.toDomain()
    suspend fun upsertIdentity(identity: Identity): Long = db.identityDao().upsert(identity.toEntity())
    suspend fun deleteIdentity(id: Long) = db.identityDao().delete(id)

    /** The pinned key for a destination, or null if first contact. */
    suspend fun findKnownHost(host: String, port: Int): KnownHost? =
        db.knownHostDao().find(host, port)?.toDomain()
    suspend fun upsertKnownHost(knownHost: KnownHost): Long =
        db.knownHostDao().upsert(knownHost.toEntity())
    suspend fun deleteKnownHost(id: Long) = db.knownHostDao().delete(id)

    suspend fun upsertSnippet(snippet: Snippet): Long = db.snippetDao().upsert(snippet.toEntity())
    suspend fun deleteSnippet(id: Long) = db.snippetDao().delete(id)

    suspend fun getSettings(): AppSettings = db.settingsDao().get()?.toDomain() ?: AppSettings()
    suspend fun upsertSettings(settings: AppSettings) = db.settingsDao().upsert(settings.toEntity())

    internal fun close() = db.close()
}
