package app.quay.client.core.vault.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "snippets")
internal data class SnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val command: String,
)
