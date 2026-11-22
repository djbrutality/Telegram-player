package app.recit.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import app.recit.MainActivity
import app.recit.data.BookRepository
import app.recit.data.SettingsRepository
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class PlaybackService : MediaLibraryService() {

    @Inject lateinit var repository: BookRepository
    @Inject lateinit var settings: SettingsRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var exoPlayer: ExoPlayer
    private lateinit var player: ChapterPlayer
    private lateinit var tracker: ProgressTracker
    private var session: MediaLibrarySession? = null

    override fun onCreate() {
        super.onCreate()
        exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    // « Musique » plutôt que « parole » : avec AUDIO_CONTENT_TYPE_SPEECH, ExoPlayer
                    // met en pause pendant une indication GPS au lieu de baisser le volume.
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player = ChapterPlayer(exoPlayer)

        scope.launch {
            settings.settings.collect {
                player.skipBackMs = it.skipBackSec * 1000L
                player.skipForwardMs = it.skipForwardSec * 1000L
            }
        }

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaLibrarySession.Builder(this, player, LibraryCallback())
            .setSessionActivity(openApp)
            .build()

        tracker = ProgressTracker(exoPlayer, repository, scope).also { it.start() }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        tracker.saveNow()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        tracker.saveNow()
        tracker.stop()
        session?.release()
        session = null
        exoPlayer.release()
        scope.cancel()
        super.onDestroy()
    }

    /** Construit la playlist d'un livre, positionnée sur la reprise (ou sur un chapitre donné). */
    private suspend fun playlistFor(bookId: Long, chapterIndex: Int?): MediaSession.MediaItemsWithStartPosition? {
        val detail = repository.getDetail(bookId) ?: return null
        if (detail.chapters.isEmpty()) return null
        val count = detail.chapters.size
        val items = detail.chapters.map { MediaItemFactory.chapter(detail.book, it, count) }
        val (index, position) = when {
            chapterIndex != null -> chapterIndex.coerceIn(0, count - 1) to 0L
            detail.book.finished -> {
                repository.restart(bookId)
                0 to 0L
            }
            else -> detail.progress?.let { it.chapterIndex.coerceIn(0, count - 1) to it.positionInChapterMs } ?: (0 to 0L)
        }
        return MediaSession.MediaItemsWithStartPosition(items, index, position)
    }

    private suspend fun resolve(item: MediaItem): List<MediaItem> {
        MediaIds.parseBook(item.mediaId)?.let { bookId ->
            return playlistFor(bookId, null)?.mediaItems ?: emptyList()
        }
        MediaIds.parseChapter(item.mediaId)?.let { (bookId, index) ->
            val detail = repository.getDetail(bookId) ?: return emptyList()
            val chapter = detail.chapters.getOrNull(index) ?: return emptyList()
            return listOf(MediaItemFactory.chapter(detail.book, chapter, detail.chapters.size))
        }
        return emptyList()
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> =
            scope.future { LibraryResult.ofItem(MediaItemFactory.root(), params) }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = scope.future {
            val items: List<MediaItem> = when {
                parentId == MediaIds.ROOT -> repository.getBooks()
                    .sortedByDescending { it.lastPlayedAt ?: it.addedAt }
                    .map { MediaItemFactory.book(it) }
                MediaIds.parseBook(parentId) != null -> {
                    val detail = repository.getDetail(MediaIds.parseBook(parentId)!!)
                    detail?.chapters?.map { MediaItemFactory.chapter(detail.book, it, detail.chapters.size) } ?: emptyList()
                }
                else -> emptyList()
            }
            LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> = scope.future {
            val item = when {
                mediaId == MediaIds.ROOT -> MediaItemFactory.root()
                MediaIds.parseBook(mediaId) != null ->
                    repository.getDetail(MediaIds.parseBook(mediaId)!!)?.let { MediaItemFactory.book(it.book) }
                else -> resolve(MediaItem.Builder().setMediaId(mediaId).build()).firstOrNull()
            }
            if (item != null) LibraryResult.ofItem(item, null)
            else LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = scope.future {
            mediaItems.flatMap { resolve(it) }.toMutableList()
        }

        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = scope.future {
            val single = mediaItems.singleOrNull()
            val bookId = single?.let { MediaIds.parseBook(it.mediaId) }
            val chapter = single?.let { MediaIds.parseChapter(it.mediaId) }
            when {
                bookId != null -> playlistFor(bookId, null)
                chapter != null -> playlistFor(chapter.first, chapter.second)
                else -> null
            } ?: MediaSession.MediaItemsWithStartPosition(
                mediaItems.flatMap { resolve(it) },
                startIndex,
                startPositionMs,
            )
        }
    }
}
