package app.recit.core

/**
 * Ordre des chapitres, par priorité : numéro de piste ID3, numéro en tête du nom de
 * fichier, puis ordre d'envoi (ou ordre naturel des noms pour un dossier local).
 * Un critère n'est retenu que s'il est présent et distinct pour tous les fichiers.
 */
object ChapterOrdering {

    fun <T> order(
        items: List<T>,
        trackNumber: (T) -> Int?,
        fileName: (T) -> String,
        sendOrder: (T) -> Long,
    ): List<T> {
        if (items.size < 2) return items
        val tracks = items.map(trackNumber)
        if (tracks.all { it != null } && tracks.toSet().size == items.size) {
            return items.sortedBy { trackNumber(it) }
        }
        val leading = items.map { leadingNumber(fileName(it)) }
        if (leading.all { it != null } && leading.toSet().size == items.size) {
            return items.sortedBy { leadingNumber(fileName(it)) }
        }
        return items.sortedBy(sendOrder)
    }

    /** « 03 - Titre.mp3 » → 3. */
    fun leadingNumber(name: String): Long? =
        Regex("^\\s*(\\d{1,9})").find(name)?.groupValues?.get(1)?.toLongOrNull()

    /** « 3/55 » ou « 3 » → 3. */
    fun parseTrackNumber(raw: String?): Int? =
        raw?.trim()?.substringBefore('/')?.trim()?.toIntOrNull()?.takeIf { it >= 0 }

    /** Tri « naturel » : « 2.mp3 » avant « 10.mp3 ». */
    val naturalOrder: Comparator<String> = Comparator { a, b ->
        val ta = tokens(a)
        val tb = tokens(b)
        for (i in 0 until minOf(ta.size, tb.size)) {
            val x = ta[i]
            val y = tb[i]
            val nx = x.toBigIntegerOrNull()
            val ny = y.toBigIntegerOrNull()
            val c = if (nx != null && ny != null) nx.compareTo(ny) else x.compareTo(y, ignoreCase = true)
            if (c != 0) return@Comparator c
        }
        ta.size.compareTo(tb.size)
    }

    private fun tokens(s: String): List<String> =
        Regex("\\d+|\\D+").findAll(s).map { it.value }.toList()
}
