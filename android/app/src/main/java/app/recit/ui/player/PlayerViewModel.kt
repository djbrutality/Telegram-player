package app.recit.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.recit.core.ChapterMath
import app.recit.data.BookDetail
import app.recit.data.BookRepository
import app.recit.data.Settings
import app.recit.data.SettingsRepository
import app.recit.data.db.ChapterEntity
import app.recit.playback.PlaybackSnapshot
import app.recit.playback.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NowPlayingUi(
    val bookId: Long,
    val bookTitle: String,
    val author: String,
    val narrator: String,
    val coverPath: String?,
    val chapters: List<ChapterEntity>,
    val chapterIndex: Int,
    val chapterTitle: String,
    val chapterPositionMs: Long,
    val chapterDurationMs: Long,
    val bookRemainingMs: Long,
    val isPlaying: Boolean,
    val ended: Boolean,
    val bookFinished: Boolean,
    val speed: Float,
    val skipBackSec: Int,
    val skipForwardSec: Int,
) {
    val chapterCount: Int get() = chapters.size
    val chapterRemainingMs: Long get() = (chapterDurationMs - chapterPositionMs).coerceAtLeast(0)
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val connection: PlayerConnection,
    private val repository: BookRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val detail = connection.state
        .map { it.bookId }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeDetail(id) }

    val ui: StateFlow<NowPlayingUi?> =
        combine(connection.state, detail, settingsRepository.settings) { snap, d, s -> build(snap, d, s) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun build(snap: PlaybackSnapshot, detail: BookDetail?, settings: Settings): NowPlayingUi? {
        if (detail == null || snap.bookId != detail.book.id || detail.chapters.isEmpty()) return null
        val index = snap.chapterIndex.coerceIn(0, detail.chapters.lastIndex)
        val chapter = detail.chapters[index]
        val chapterDuration = if (snap.durationMs > 0) snap.durationMs else chapter.durationMs
        val position = snap.positionMs.coerceIn(0, chapterDuration.coerceAtLeast(0))
        val global = chapter.startMs + position
        return NowPlayingUi(
            bookId = detail.book.id,
            bookTitle = detail.book.title,
            author = detail.book.author,
            narrator = detail.book.narrator,
            coverPath = detail.book.coverPath,
            chapters = detail.chapters,
            chapterIndex = index,
            chapterTitle = chapter.title,
            chapterPositionMs = position,
            chapterDurationMs = chapterDuration,
            bookRemainingMs = ChapterMath.remaining(detail.book.totalDurationMs, global, snap.speed),
            isPlaying = snap.isPlaying,
            ended = snap.ended,
            bookFinished = detail.book.finished,
            speed = snap.speed,
            skipBackSec = settings.skipBackSec,
            skipForwardSec = settings.skipForwardSec,
        )
    }

    fun togglePlayPause() = connection.togglePlayPause()
    fun skipBack() = connection.skipBack()
    fun skipForward() = connection.skipForward()
    fun previousChapter() = connection.previousChapter()
    fun nextChapter() = connection.nextChapter()
    fun seekInChapter(positionMs: Long) = connection.seekInChapter(positionMs)

    fun playChapter(index: Int) {
        val id = ui.value?.bookId ?: return
        connection.playChapter(id, index)
    }

    fun restartBook() {
        val id = ui.value?.bookId ?: return
        viewModelScope.launch {
            repository.restart(id)
            connection.restartBook()
        }
    }

    fun stop() = connection.stop()
}
