package app.quay.client.core.vault.db

import app.quay.client.core.model.AppSettings
import app.quay.client.core.model.AppTheme
import app.quay.client.core.model.AuthType
import app.quay.client.core.model.Host
import app.quay.client.core.model.Identity
import app.quay.client.core.model.KeyAlgorithm
import app.quay.client.core.model.KeyStorage
import app.quay.client.core.model.KnownHost
import app.quay.client.core.model.Snippet

internal fun HostEntity.toDomain() = Host(
    id = id,
    alias = alias,
    hostname = hostname,
    port = port,
    username = username,
    identityId = identityId,
    jumpHostId = jumpHostId,
)

internal fun Host.toEntity() = HostEntity(
    id = id,
    alias = alias,
    hostname = hostname,
    port = port,
    username = username,
    identityId = identityId,
    jumpHostId = jumpHostId,
)

internal fun IdentityEntity.toDomain() = Identity(
    id = id,
    label = label,
    authType = AuthType.valueOf(authType),
    username = username,
    keyAlgorithm = keyAlgorithm?.let { KeyAlgorithm.valueOf(it) },
    storage = KeyStorage.valueOf(storage),
    publicKey = publicKey,
    privateKeyPem = privateKeyPem,
    passphrase = passphrase,
    keystoreAlias = keystoreAlias,
    password = password,
)

internal fun Identity.toEntity() = IdentityEntity(
    id = id,
    label = label,
    authType = authType.name,
    username = username,
    keyAlgorithm = keyAlgorithm?.name,
    storage = storage.name,
    publicKey = publicKey,
    privateKeyPem = privateKeyPem,
    passphrase = passphrase,
    keystoreAlias = keystoreAlias,
    password = password,
)

internal fun KnownHostEntity.toDomain() = KnownHost(
    id = id,
    host = host,
    port = port,
    keyType = keyType,
    fingerprint = fingerprint,
)

internal fun KnownHost.toEntity() = KnownHostEntity(
    id = id,
    host = host,
    port = port,
    keyType = keyType,
    fingerprint = fingerprint,
)

internal fun SnippetEntity.toDomain() = Snippet(id = id, name = name, command = command)

internal fun Snippet.toEntity() = SnippetEntity(id = id, name = name, command = command)

internal fun SettingsEntity.toDomain() = AppSettings(
    biometricLockEnabled = biometricLockEnabled,
    lockTimeoutSeconds = lockTimeoutSeconds,
    theme = AppTheme.valueOf(theme),
)

internal fun AppSettings.toEntity() = SettingsEntity(
    id = 0,
    biometricLockEnabled = biometricLockEnabled,
    lockTimeoutSeconds = lockTimeoutSeconds,
    theme = theme.name,
)
