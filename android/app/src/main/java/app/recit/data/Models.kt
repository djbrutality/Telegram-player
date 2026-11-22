package app.recit.data

import app.recit.core.ChapterMath
import app.recit.data.db.BookEntity
import app.recit.data.db.ChapterEntity
import app.recit.data.db.ProgressEntity

enum class BookStatus { NOT_STARTED, IN_PROGRESS, FINISHED }

data class LibraryBook(
    val book: BookEntity,
    val progress: ProgressEntity?,
) {
    val globalPositionMs: Long get() = if (book.finished) book.totalDurationMs else progress?.globalPositionMs ?: 0L

    val fraction: Float
        get() = if (book.totalDurationMs <= 0) 0f
        else (globalPositionMs.toFloat() / book.totalDurationMs).coerceIn(0f, 1f)

    val status: BookStatus
        get() = when {
            book.finished -> BookStatus.FINISHED
            (progress?.globalPositionMs ?: 0L) > 0L -> BookStatus.IN_PROGRESS
            else -> BookStatus.NOT_STARTED
        }

    fun remainingMs(speed: Float): Long =
        ChapterMath.remaining(book.totalDurationMs, globalPositionMs, speed)
}

data class BookDetail(
    val book: BookEntity,
    val chapters: List<ChapterEntity>,
    val progress: ProgressEntity?,
)

/** Livre en cours d'import ou de modification, avant enregistrement. */
data class BookDraft(
    val title: String,
    val author: String,
    val narrator: String,
    val coverPath: String?,
    val chapters: List<DraftChapter>,
    val sourceUri: String? = null,
) {
    val totalDurationMs: Long get() = chapters.sumOf { it.durationMs }
}

data class DraftChapter(
    val title: String,
    val durationMs: Long,
    val fileName: String,
    val localUri: String? = null,
    val sizeBytes: Long = 0,
)
