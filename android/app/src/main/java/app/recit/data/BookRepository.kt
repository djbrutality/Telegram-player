package app.recit.data

import app.recit.core.ChapterMath
import app.recit.data.db.BookDao
import app.recit.data.db.BookEntity
import app.recit.data.db.ChapterEntity
import app.recit.data.db.ProgressEntity
import app.recit.data.local.CoverStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookRepository @Inject constructor(
    private val dao: BookDao,
    private val covers: CoverStore,
) {

    fun observeLibrary(): Flow<List<LibraryBook>> =
        combine(dao.observeBooks(), dao.observeAllProgress()) { books, progress ->
            val byBook = progress.associateBy { it.bookId }
            books.map { LibraryBook(it, byBook[it.id]) }
        }

    fun observeDetail(bookId: Long): Flow<BookDetail?> =
        combine(dao.observeBook(bookId), dao.observeChapters(bookId), dao.observeProgress(bookId)) { book, chapters, progress ->
            book?.let { BookDetail(it, chapters, progress) }
        }

    suspend fun getDetail(bookId: Long): BookDetail? {
        val book = dao.getBook(bookId) ?: return null
        return BookDetail(book, dao.getChapters(bookId), dao.getProgress(bookId))
    }

    suspend fun getBooks(): List<BookEntity> = dao.getBooks()

    suspend fun getLastPlayedBook(): BookEntity? = dao.getLastPlayedBook()

    suspend fun addBook(draft: BookDraft): Long {
        val starts = ChapterMath.startOffsets(draft.chapters.map { it.durationMs })
        val book = BookEntity(
            title = draft.title.trim(),
            author = draft.author.trim(),
            narrator = draft.narrator.trim(),
            coverPath = draft.coverPath?.let { covers.commit(it) },
            totalDurationMs = draft.totalDurationMs,
            addedAt = System.currentTimeMillis(),
            sourceUri = draft.sourceUri,
        )
        val chapters = draft.chapters.mapIndexed { i, c ->
            ChapterEntity(
                bookId = 0,
                chapterIndex = i,
                title = c.title.trim().ifEmpty { "Chapitre ${i + 1}" },
                startMs = starts[i],
                durationMs = c.durationMs,
                localUri = c.localUri,
                sizeBytes = c.sizeBytes,
            )
        }
        return dao.insertBookWithChapters(book, chapters)
    }

    suspend fun updateInfo(bookId: Long, title: String, author: String, narrator: String, chapterTitles: List<String>) {
        val book = dao.getBook(bookId) ?: return
        dao.updateInfo(
            book.copy(title = title.trim(), author = author.trim(), narrator = narrator.trim()),
            chapterTitles.mapIndexed { i, t -> t.trim().ifEmpty { "Chapitre ${i + 1}" } },
        )
    }

    suspend fun deleteBook(bookId: Long) {
        val book = dao.getBook(bookId) ?: return
        dao.deleteBook(bookId)
        book.coverPath?.let { covers.delete(it) }
    }

    /** Marquer terminé (tous les chapitres écoutés) ou non commencé (progression effacée). */
    suspend fun setFinished(bookId: Long, finished: Boolean) {
        dao.setFinished(bookId, finished)
        dao.setAllListened(bookId, finished)
        if (!finished) dao.deleteProgress(bookId)
    }

    /** Fin du livre atteinte en lecture. */
    suspend fun markBookEnded(bookId: Long) {
        dao.setFinished(bookId, true)
    }

    /** Relance un livre terminé depuis le début. */
    suspend fun restart(bookId: Long) {
        dao.setFinished(bookId, false)
        saveProgress(bookId, 0, 0)
    }

    suspend fun saveProgress(bookId: Long, chapterIndex: Int, positionInChapterMs: Long) {
        val start = dao.getChapterStart(bookId, chapterIndex) ?: return
        val pos = positionInChapterMs.coerceAtLeast(0)
        dao.upsertProgress(
            ProgressEntity(
                bookId = bookId,
                chapterIndex = chapterIndex,
                positionInChapterMs = pos,
                globalPositionMs = start + pos,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun markListened(bookId: Long, chapterIndex: Int) = dao.markListened(bookId, chapterIndex)

    suspend fun touchLastPlayed(bookId: Long) = dao.setLastPlayed(bookId, System.currentTimeMillis())

    suspend fun applyChapterDuration(bookId: Long, chapterIndex: Int, durationMs: Long) =
        dao.applyChapterDuration(bookId, chapterIndex, durationMs)
}
