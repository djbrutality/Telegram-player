package app.recit.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val narrator: String,
    /** Couverture copiée dans le stockage privé de l'application. */
    val coverPath: String?,
    /** Message Telegram de la couverture (étape 3). */
    val coverChatId: Long? = null,
    val coverMessageId: Long? = null,
    val totalDurationMs: Long,
    val addedAt: Long,
    val lastPlayedAt: Long? = null,
    val finished: Boolean = false,
    val downloaded: Boolean = false,
    /** Vitesse propre au livre ; null = vitesse par défaut des réglages. */
    val speed: Float? = null,
    /** Dossier local d'origine (import local). */
    val sourceUri: String? = null,
)

@Entity(
    tableName = "chapters",
    indices = [Index(value = ["bookId", "chapterIndex"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val chapterIndex: Int,
    val title: String,
    /** Début du chapitre dans le livre. */
    val startMs: Long,
    val durationMs: Long,
    /** Décalage dans le fichier (M4B découpé en chapitres). */
    val offsetMs: Long = 0,
    /** Fichier local (content://) pour l'import depuis un dossier. */
    val localUri: String? = null,
    /** Message Telegram du fichier (étape 3). */
    val chatId: Long? = null,
    val messageId: Long? = null,
    val fileId: Int? = null,
    val sizeBytes: Long = 0,
    val listened: Boolean = false,
)

@Entity(
    tableName = "progress",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ProgressEntity(
    @PrimaryKey val bookId: Long,
    val chapterIndex: Int,
    val positionInChapterMs: Long,
    val globalPositionMs: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "bookmarks",
    indices = [Index("bookId")],
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val chapterIndex: Int,
    val positionInChapterMs: Long,
    val globalPositionMs: Long,
    val note: String,
    val createdAt: Long,
)
