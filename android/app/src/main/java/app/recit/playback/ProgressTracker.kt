package app.recit.playback

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import app.recit.core.ChapterMath
import app.recit.data.BookRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/**
 * Suit la lecture dans le service :
 * - enregistre la position toutes les 5 s, à chaque pause, saut et à l'arrêt ;
 * - marque un chapitre « écouté » à 95 % ;
 * - corrige la durée d'un chapitre avec la valeur exacte d'ExoPlayer ;
 * - marque le livre terminé à la fin du dernier chapitre.
 */
class ProgressTracker(
    private val player: Player,
    private val repository: BookRepository,
    private val scope: CoroutineScope,
) : Player.Listener {

    private var loop: Job? = null
    private var ticks = 0
    private val listenedMarked = HashSet<Pair<Long, Int>>()
    private val durationChecked = HashSet<Pair<Long, Int>>()

    fun start() {
        player.addListener(this)
        loop = scope.launch {
            while (isActive) {
                delay(1_000)
                if (player.isPlaying) {
                    ticks++
                    checkListened()
                    if (ticks % 5 == 0) save()
                }
            }
        }
    }

    fun stop() {
        loop?.cancel()
        player.removeListener(this)
    }

    private fun current(): Pair<Long, Int>? = MediaIds.parseChapter(player.currentMediaItem?.mediaId)

    fun save() {
        val (bookId, index) = current() ?: return
        val position = player.currentPosition
        scope.launch { repository.saveProgress(bookId, index, position) }
    }

    /** Enregistrement synchrone, pour l'arrêt du service. */
    fun saveNow() {
        val (bookId, index) = current() ?: return
        val position = player.currentPosition
        runBlocking { withTimeoutOrNull(1_500) { repository.saveProgress(bookId, index, position) } }
    }

    private fun checkListened() {
        val key = current() ?: return
        if (key in listenedMarked) return
        if (ChapterMath.isListened(player.currentPosition, player.duration)) {
            listenedMarked += key
            scope.launch { repository.markListened(key.first, key.second) }
        }
    }

    private fun checkDuration() {
        val key = current() ?: return
        if (key in durationChecked) return
        val exact = player.duration
        if (exact == C.TIME_UNSET || exact <= 0) return
        durationChecked += key
        val known = player.currentMediaItem?.mediaMetadata?.durationMs ?: 0L
        if (abs(exact - known) > 250) {
            scope.launch { repository.applyChapterDuration(key.first, key.second, exact) }
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) {
            current()?.let { (bookId, _) -> scope.launch { repository.touchLastPlayed(bookId) } }
        } else {
            save()
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            current()?.let { (bookId, index) ->
                if (index > 0) {
                    listenedMarked += bookId to index - 1
                    scope.launch { repository.markListened(bookId, index - 1) }
                }
            }
        }
        save()
    }

    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK) save()
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        when (playbackState) {
            Player.STATE_READY -> checkDuration()
            Player.STATE_ENDED -> {
                val (bookId, index) = current() ?: return
                val position = player.currentPosition
                scope.launch {
                    repository.markListened(bookId, index)
                    repository.saveProgress(bookId, index, position)
                    repository.markBookEnded(bookId)
                }
            }
        }
    }
}
