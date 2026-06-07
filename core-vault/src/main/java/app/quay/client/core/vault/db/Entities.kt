package app.quay.client.core.vault.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room rows. Enum-like columns are stored as their [Enum.name] strings and
 * converted in the mappers, so the schema stays free of Room TypeConverters.
 * The whole database file is SQLCipher-encrypted, so secret columns
 * ([IdentityEntity.privateKeyPem], [IdentityEntity.password], …) are protected
 * at rest by the DB key, not by per-field encryption.
 */
@Entity(tableName = "hosts")
internal data class HostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alias: String,
    val hostname: String,
    val port: Int,
    val username: String?,
    val identityId: Long?,
    val jumpHostId: Long?,
)

@Entity(tableName = "identities")
internal data class IdentityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val authType: String,
    val username: String,
    val keyAlgorithm: String?,
    val storage: String,
    val publicKey: String?,
    val privateKeyPem: String?,
    val passphrase: String?,
    val keystoreAlias: String?,
    val password: String?,
)

@Entity(
    tableName = "known_hosts",
    indices = [Index(value = ["host", "port"], unique = true)],
)
internal data class KnownHostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val host: String,
    val port: Int,
    val keyType: String,
    val fingerprint: String,
)

@Entity(tableName = "settings")
internal data class SettingsEntity(
    @PrimaryKey val id: Int = 0,
    val biometricLockEnabled: Boolean,
    val lockTimeoutSeconds: Int,
    val theme: String,
)
