package app.quay.client.core.vault.db

import android.content.Context
import androidx.room.Room
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Opens the Room database on top of a SQLCipher-encrypted file. */
internal object VaultDatabaseFactory {
    private const val DB_NAME = "quay-vault.db"

    init {
        System.loadLibrary("sqlcipher")
    }

    /**
     * @param passphrase the raw DB key (released from hardware-backed storage
     *        after unlock). SQLCipher zeroes its copy after opening.
     */
    fun open(context: Context, passphrase: ByteArray): VaultDatabase {
        val factory = SupportOpenHelperFactory(passphrase)
        return Room.databaseBuilder(context, VaultDatabase::class.java, DB_NAME)
            .openHelperFactory(factory)
            .build()
    }
}
