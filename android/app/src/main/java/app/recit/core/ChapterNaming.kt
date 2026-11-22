package app.recit.core

/** Noms de chapitres lisibles à partir des titres de pistes (souvent inutilisables). */
object ChapterNaming {

    fun defaultTitle(index: Int): String = "Chapitre ${index + 1}"

    /**
     * Un titre de piste est gardé seulement s'il est non vide, différent de l'auteur et du
     * titre du livre, et unique dans le lot. Sinon : « Chapitre N », la première piste étant
     * toujours « Chapitre 1 ».
     */
    fun autoTitles(rawTitles: List<String?>, author: String?, bookTitle: String?): List<String> {
        val cleaned = rawTitles.map { it?.trim().orEmpty() }
        val keys = cleaned.map { normalize(it) }
        val counts = keys.groupingBy { it }.eachCount()
        val authorKey = normalize(author.orEmpty())
        val bookKey = normalize(bookTitle.orEmpty())
        return cleaned.mapIndexed { i, title ->
            val key = keys[i]
            val unusable = key.isEmpty() ||
                (authorKey.isNotEmpty() && key == authorKey) ||
                (bookKey.isNotEmpty() && key == bookKey) ||
                (counts[key] ?: 0) > 1
            if (unusable) defaultTitle(i) else title
        }
    }

    /** Compare des titres sans tenir compte des numéros de piste, de la casse ni de la ponctuation. */
    internal fun normalize(s: String): String =
        s.lowercase()
            .replace(Regex("^[\\s\\d._\\-–—:()\\[\\]]+"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
}
