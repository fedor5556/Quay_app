package app.quay.client.core.vault.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        HostEntity::class,
        IdentityEntity::class,
        KnownHostEntity::class,
        SnippetEntity::class,
        SettingsEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
internal abstract class VaultDatabase : RoomDatabase() {
    abstract fun hostDao(): HostDao
    abstract fun identityDao(): IdentityDao
    abstract fun knownHostDao(): KnownHostDao
    abstract fun snippetDao(): SnippetDao
    abstract fun settingsDao(): SettingsDao
}
