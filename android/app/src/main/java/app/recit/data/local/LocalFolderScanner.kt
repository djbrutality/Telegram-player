package app.recit.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import app.recit.core.ChapterNaming
import app.recit.core.ChapterOrdering
import app.recit.data.BookDraft
import app.recit.data.DraftChapter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lit un dossier de fichiers audio choisi par l'utilisateur (Storage Access Framework)
 * et prépare un livre : ordre des chapitres, durées, tags, couverture.
 */
@Singleton
class LocalFolderScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val covers: CoverStore,
) {

    private data class Scanned(
        val uri: Uri,
        val name: String,
        val size: Long,
        val durationMs: Long,
        val track: Int?,
        val title: String?,
        val artist: String?,
        val albumArtist: String?,
        val album: String?,
        val composer: String?,
        val naturalIndex: Int,
    )

    class EmptyFolderException : Exception("Aucun fichier audio dans ce dossier.")

    suspend fun scan(treeUri: Uri, onProgress: (done: Int, total: Int) -> Unit): BookDraft = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: throw EmptyFolderException()
        val files = root.listFiles().filter { it.isFile }
        val audio = files.filter { isAudio(it) }.sortedWith(compareBy(ChapterOrdering.naturalOrder) { it.name.orEmpty() })
        if (audio.isEmpty()) throw EmptyFolderException()

        val scanned = ArrayList<Scanned>(audio.size)
        var embeddedPicture: ByteArray? = null
        audio.forEachIndexed { i, file ->
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, file.uri)
                fun meta(key: Int) = mmr.extractMetadata(key)?.trim()?.takeIf { it.isNotEmpty() }
                scanned += Scanned(
                    uri = file.uri,
                    name = file.name.orEmpty(),
                    size = file.length(),
                    durationMs = meta(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                    track = ChapterOrdering.parseTrackNumber(meta(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)),
                    title = meta(MediaMetadataRetriever.METADATA_KEY_TITLE),
                    artist = meta(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                    albumArtist = meta(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST),
                    album = meta(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                    composer = meta(MediaMetadataRetriever.METADATA_KEY_COMPOSER),
                    naturalIndex = i,
                )
                if (embeddedPicture == null) embeddedPicture = runCatching { mmr.embeddedPicture }.getOrNull()
            } catch (e: Exception) {
                scanned += Scanned(file.uri, file.name.orEmpty(), file.length(), 0L, null, null, null, null, null, null, i)
            } finally {
                runCatching { mmr.release() }
            }
            onProgress(i + 1, audio.size)
        }

        val ordered = ChapterOrdering.order(
            scanned,
            trackNumber = { it.track },
            fileName = { it.name },
            sendOrder = { it.naturalIndex.toLong() },
        )

        val title = mostCommon(ordered.map { it.album }) ?: root.name ?: "Livre sans titre"
        val author = mostCommon(ordered.map { it.albumArtist }) ?: mostCommon(ordered.map { it.artist }) ?: ""
        val narrator = mostCommon(ordered.map { it.composer })?.takeIf { it != author } ?: ""
        val titles = ChapterNaming.autoTitles(ordered.map { it.title }, author, title)

        val image = files.filter { it.type?.startsWith("image/") == true }
            .sortedByDescending { coverScore(it.name.orEmpty()) }
            .firstOrNull()
        val cover = image?.let { covers.fromUri(it.uri) }
            ?: embeddedPicture?.let { covers.fromBytes(it) }
            ?: covers.generate(title, author)

        BookDraft(
            title = title,
            author = author,
            narrator = narrator,
            coverPath = cover,
            chapters = ordered.mapIndexed { i, s ->
                DraftChapter(
                    title = titles[i],
                    durationMs = s.durationMs,
                    fileName = s.name,
                    localUri = s.uri.toString(),
                    sizeBytes = s.size,
                )
            },
            sourceUri = treeUri.toString(),
        )
    }

    private fun isAudio(file: DocumentFile): Boolean {
        if (file.type?.startsWith("audio/") == true) return true
        val ext = file.name?.substringAfterLast('.', "")?.lowercase()
        return ext in AUDIO_EXTENSIONS
    }

    private fun coverScore(name: String): Int {
        val n = name.lowercase()
        return when {
            n.startsWith("cover") || n.startsWith("couverture") -> 3
            n.startsWith("folder") || n.startsWith("front") -> 2
            else -> 1
        }
    }

    private fun mostCommon(values: List<String?>): String? =
        values.filterNotNull().groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

    private companion object {
        val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "m4b", "aac", "ogg", "opus", "flac", "wav")
    }
}
