package app.recit.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import app.recit.data.db.BookEntity
import app.recit.data.db.ChapterEntity
import java.io.File

object MediaItemFactory {

    fun root(): MediaItem = MediaItem.Builder()
        .setMediaId(MediaIds.ROOT)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle("Récit")
                .setIsBrowsable(true)
                .setIsPlayable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_AUDIO_BOOKS)
                .build(),
        )
        .build()

    fun book(book: BookEntity): MediaItem = MediaItem.Builder()
        .setMediaId(MediaIds.book(book.id))
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(book.title)
                .setArtist(book.author)
                .setAlbumTitle(book.title)
                .setArtworkUri(coverUri(book))
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK)
                .build(),
        )
        .build()

    /**
     * Un élément de playlist par chapitre. Les métadonnées suivent ce qu'attend un autoradio :
     * titre = chapitre, artiste = auteur, album = livre, piste = n° / total.
     */
    fun chapter(book: BookEntity, chapter: ChapterEntity, count: Int): MediaItem {
        val builder = MediaItem.Builder()
            .setMediaId(MediaIds.chapter(book.id, chapter.chapterIndex))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(chapter.title)
                    .setDisplayTitle(chapter.title)
                    .setSubtitle(book.title)
                    .setArtist(book.author)
                    .setAlbumArtist(book.author)
                    .setAlbumTitle(book.title)
                    .setTrackNumber(chapter.chapterIndex + 1)
                    .setTotalTrackCount(count)
                    .setDurationMs(chapter.durationMs.takeIf { it > 0 })
                    .setArtworkUri(coverUri(book))
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER)
                    .build(),
            )
        chapter.localUri?.let { builder.setUri(it) }
        if (chapter.offsetMs > 0) {
            builder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(chapter.offsetMs)
                    .setEndPositionMs(chapter.offsetMs + chapter.durationMs)
                    .build(),
            )
        }
        return builder.build()
    }

    private fun coverUri(book: BookEntity): Uri? = book.coverPath?.let { Uri.fromFile(File(it)) }
}
