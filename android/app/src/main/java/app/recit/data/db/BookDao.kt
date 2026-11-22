package app.recit.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import app.recit.core.ChapterMath
import kotlinx.coroutines.flow.Flow

@Dao
abstract class BookDao {

    // Livres

    @Query("SELECT * FROM books")
    abstract fun observeBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books")
    abstract suspend fun getBooks(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :id")
    abstract fun observeBook(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :id")
    abstract suspend fun getBook(id: Long): BookEntity?

    @Query("SELECT * FROM books WHERE lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT 1")
    abstract suspend fun getLastPlayedBook(): BookEntity?

    @Insert
    abstract suspend fun insertBook(book: BookEntity): Long

    @Update
    abstract suspend fun updateBook(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :id")
    abstract suspend fun deleteBook(id: Long)

    @Query("UPDATE books SET lastPlayedAt = :time WHERE id = :id")
    abstract suspend fun setLastPlayed(id: Long, time: Long)

    @Query("UPDATE books SET finished = :finished WHERE id = :id")
    abstract suspend fun setFinished(id: Long, finished: Boolean)

    @Query("UPDATE books SET totalDurationMs = :total WHERE id = :id")
    abstract suspend fun setTotalDuration(id: Long, total: Long)

    // Chapitres

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY chapterIndex")
    abstract fun observeChapters(bookId: Long): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY chapterIndex")
    abstract suspend fun getChapters(bookId: Long): List<ChapterEntity>

    @Query("SELECT startMs FROM chapters WHERE bookId = :bookId AND chapterIndex = :index")
    abstract suspend fun getChapterStart(bookId: Long, index: Int): Long?

    @Insert
    abstract suspend fun insertChapters(chapters: List<ChapterEntity>)

    @Update
    abstract suspend fun updateChapters(chapters: List<ChapterEntity>)

    @Query("UPDATE chapters SET listened = 1 WHERE bookId = :bookId AND chapterIndex = :index")
    abstract suspend fun markListened(bookId: Long, index: Int)

    @Query("UPDATE chapters SET listened = :listened WHERE bookId = :bookId")
    abstract suspend fun setAllListened(bookId: Long, listened: Boolean)

    // Progression

    @Query("SELECT * FROM progress")
    abstract fun observeAllProgress(): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM progress WHERE bookId = :bookId")
    abstract fun observeProgress(bookId: Long): Flow<ProgressEntity?>

    @Query("SELECT * FROM progress WHERE bookId = :bookId")
    abstract suspend fun getProgress(bookId: Long): ProgressEntity?

    @Upsert
    abstract suspend fun upsertProgress(progress: ProgressEntity)

    @Query("DELETE FROM progress WHERE bookId = :bookId")
    abstract suspend fun deleteProgress(bookId: Long)

    // Transactions

    @Transaction
    open suspend fun insertBookWithChapters(book: BookEntity, chapters: List<ChapterEntity>): Long {
        val id = insertBook(book)
        insertChapters(chapters.map { it.copy(bookId = id) })
        return id
    }

    /**
     * Remplace la durée d'un chapitre (durée exacte lue par ExoPlayer) et recalcule le début
     * des chapitres suivants, la durée totale et la position globale enregistrée.
     */
    @Transaction
    open suspend fun applyChapterDuration(bookId: Long, index: Int, durationMs: Long) {
        val chapters = getChapters(bookId)
        if (index !in chapters.indices) return
        val durations = chapters.map { it.durationMs }.toMutableList()
        durations[index] = durationMs
        val starts = ChapterMath.startOffsets(durations)
        updateChapters(chapters.mapIndexed { i, c -> c.copy(durationMs = durations[i], startMs = starts[i]) })
        setTotalDuration(bookId, durations.sum())
        getProgress(bookId)?.let { p ->
            upsertProgress(p.copy(globalPositionMs = ChapterMath.globalPosition(starts, p.chapterIndex, p.positionInChapterMs)))
        }
    }

    @Transaction
    open suspend fun updateInfo(book: BookEntity, chapterTitles: List<String>) {
        updateBook(book)
        val chapters = getChapters(book.id)
        updateChapters(chapters.mapIndexed { i, c -> c.copy(title = chapterTitles.getOrElse(i) { c.title }) })
    }
}
