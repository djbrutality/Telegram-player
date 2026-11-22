package app.recit.playback

/** Identifiants des éléments Media3 (partagés par l'application, la notification et Android Auto). */
object MediaIds {
    const val ROOT = "root"

    fun book(bookId: Long) = "book/$bookId"
    fun chapter(bookId: Long, index: Int) = "chapter/$bookId/$index"

    fun parseBook(mediaId: String): Long? =
        if (mediaId.startsWith("book/")) mediaId.removePrefix("book/").toLongOrNull() else null

    fun parseChapter(mediaId: String?): Pair<Long, Int>? {
        if (mediaId == null || !mediaId.startsWith("chapter/")) return null
        val parts = mediaId.split('/')
        if (parts.size != 3) return null
        val book = parts[1].toLongOrNull() ?: return null
        val index = parts[2].toIntOrNull() ?: return null
        return book to index
    }
}
