package app.recit.playback

import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import app.recit.core.ChapterMath

/**
 * Lecteur exposé à la MediaSession : applique la logique de chapitres « à la Audible » pour
 * toutes les sources de commandes (application, notification, Bluetooth, Android Auto).
 * - −N s / +N s traversent les limites de chapitre ;
 * - « précédent » revient au début du chapitre au-delà de 3 s ;
 * - « suivant » sur le dernier chapitre va à la fin du livre.
 */
class ChapterPlayer(player: Player) : ForwardingPlayer(player) {

    var skipBackMs: Long = 10_000
    var skipForwardMs: Long = 10_000

    private val window = Timeline.Window()

    /** Durée de chaque chapitre : celle mesurée par le lecteur si connue, sinon celle de la base. */
    fun chapterDurations(): List<Long> {
        val timeline = currentTimeline
        return List(mediaItemCount) { i ->
            val fromTimeline = if (i < timeline.windowCount) timeline.getWindow(i, window).durationMs else C.TIME_UNSET
            if (fromTimeline != C.TIME_UNSET && fromTimeline > 0) fromTimeline
            else getMediaItemAt(i).mediaMetadata.durationMs ?: 0L
        }
    }

    private fun goTo(target: ChapterMath.Target) {
        if (target.index == currentMediaItemIndex) seekTo(target.positionMs)
        else seekTo(target.index, target.positionMs)
    }

    override fun seekBack() {
        if (mediaItemCount == 0) return
        goTo(ChapterMath.skip(chapterDurations(), currentMediaItemIndex, currentPosition, -skipBackMs))
    }

    override fun seekForward() {
        if (mediaItemCount == 0) return
        goTo(ChapterMath.skip(chapterDurations(), currentMediaItemIndex, currentPosition, skipForwardMs))
    }

    override fun getSeekBackIncrement(): Long = skipBackMs

    override fun getSeekForwardIncrement(): Long = skipForwardMs

    override fun seekToPrevious() {
        if (mediaItemCount == 0) return
        goTo(ChapterMath.previous(currentMediaItemIndex, currentPosition))
    }

    override fun seekToNext() {
        if (mediaItemCount == 0) return
        goTo(ChapterMath.next(chapterDurations(), currentMediaItemIndex))
    }

    override fun getAvailableCommands(): Player.Commands {
        val base = super.getAvailableCommands()
        if (mediaItemCount == 0) return base
        return base.buildUpon()
            .addAll(
                Player.COMMAND_SEEK_BACK,
                Player.COMMAND_SEEK_FORWARD,
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_NEXT,
            )
            .build()
    }

    override fun isCommandAvailable(command: Int): Boolean = availableCommands.contains(command)
}
