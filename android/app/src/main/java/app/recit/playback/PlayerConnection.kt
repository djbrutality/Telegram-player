package app.recit.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** État de lecture vu par l'interface. */
data class PlaybackSnapshot(
    val connected: Boolean = false,
    val bookId: Long? = null,
    val chapterIndex: Int = 0,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val isPlaying: Boolean = false,
    val playWhenReady: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val speed: Float = 1f,
) {
    val ended: Boolean get() = playbackState == Player.STATE_ENDED
}

/**
 * Lien entre l'interface et le service de lecture (MediaController).
 * Toutes les commandes passent par la MediaSession, donc par la même logique de chapitres
 * que la notification, le Bluetooth et Android Auto.
 */
@Singleton
class PlayerConnection @Inject constructor(@ApplicationContext private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val pending = ArrayList<(MediaController) -> Unit>()
    private var ticker: Job? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = refresh()
    }

    fun connect() {
        if (future != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val f = MediaController.Builder(context, token).buildAsync()
        future = f
        f.addListener({
            val c = runCatching { f.get() }.getOrNull()
            if (c == null) {
                future = null
                return@addListener
            }
            controller = c
            c.addListener(listener)
            pending.forEach { it(c) }
            pending.clear()
            refresh()
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        ticker?.cancel()
        ticker = null
        controller?.removeListener(listener)
        future?.let { MediaController.releaseFuture(it) }
        future = null
        controller = null
        _state.value = _state.value.copy(connected = false, isPlaying = false)
    }

    private fun withController(action: (MediaController) -> Unit) {
        val c = controller
        if (c != null) action(c) else {
            pending += action
            connect()
        }
    }

    private fun refresh() {
        val c = controller ?: return
        val chapter = MediaIds.parseChapter(c.currentMediaItem?.mediaId)
        _state.value = PlaybackSnapshot(
            connected = true,
            bookId = chapter?.first,
            chapterIndex = chapter?.second ?: 0,
            positionMs = c.currentPosition.coerceAtLeast(0),
            durationMs = c.duration.takeIf { it > 0 } ?: 0L,
            isPlaying = c.isPlaying,
            playWhenReady = c.playWhenReady,
            playbackState = c.playbackState,
            speed = c.playbackParameters.speed,
        )
        // Mise à jour de la position deux fois par seconde pendant la lecture seulement.
        if (c.isPlaying && ticker?.isActive != true) {
            ticker = scope.launch {
                while (isActive) {
                    delay(500)
                    refresh()
                }
            }
        } else if (!c.isPlaying) {
            ticker?.cancel()
            ticker = null
        }
    }

    /** Lance un livre à sa position de reprise (ou reprend s'il est déjà chargé). */
    fun playBook(bookId: Long) = withController { c ->
        val current = MediaIds.parseChapter(c.currentMediaItem?.mediaId)?.first
        if (current == bookId && c.playbackState != Player.STATE_IDLE && c.playbackState != Player.STATE_ENDED) {
            c.play()
        } else {
            c.setMediaItem(MediaItem.Builder().setMediaId(MediaIds.book(bookId)).build())
            c.prepare()
            c.play()
        }
    }

    /** Lance la lecture d'un chapitre depuis son début. */
    fun playChapter(bookId: Long, index: Int) = withController { c ->
        val current = MediaIds.parseChapter(c.currentMediaItem?.mediaId)?.first
        if (current == bookId && index < c.mediaItemCount) {
            c.seekTo(index, 0)
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
        } else {
            c.setMediaItem(MediaItem.Builder().setMediaId(MediaIds.chapter(bookId, index)).build())
            c.prepare()
        }
        c.play()
    }

    fun togglePlayPause() = withController { c ->
        if (c.isPlaying) c.pause()
        else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
    }

    fun skipBack() = withController { it.seekBack() }
    fun skipForward() = withController { it.seekForward() }
    fun previousChapter() = withController { it.seekToPrevious() }
    fun nextChapter() = withController { it.seekToNext() }
    fun seekInChapter(positionMs: Long) = withController { it.seekTo(positionMs.coerceAtLeast(0)) }

    fun restartBook() = withController { c ->
        c.seekTo(0, 0)
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
        c.play()
    }

    fun stop() = withController { c ->
        c.pause()
        c.stop()
        c.clearMediaItems()
    }
}
