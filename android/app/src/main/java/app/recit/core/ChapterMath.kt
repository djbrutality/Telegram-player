package app.recit.core

/**
 * Calculs de la ligne de temps d'un livre découpé en chapitres.
 * Aucune dépendance Android : testé par des tests unitaires JVM.
 */
object ChapterMath {

    /** Seuil du bouton « chapitre précédent » : au-delà, on revient au début du chapitre en cours. */
    const val PREVIOUS_THRESHOLD_MS = 3_000L

    /** Part d'un chapitre à atteindre pour qu'il soit marqué « écouté ». */
    const val LISTENED_RATIO = 0.95

    data class Target(val index: Int, val positionMs: Long)

    /** Début de chaque chapitre dans le livre, à partir des durées. */
    fun startOffsets(durations: List<Long>): List<Long> {
        val starts = ArrayList<Long>(durations.size)
        var acc = 0L
        for (d in durations) {
            starts += acc
            acc += d.coerceAtLeast(0)
        }
        return starts
    }

    fun globalPosition(starts: List<Long>, index: Int, positionInChapterMs: Long): Long =
        (starts.getOrElse(index) { 0L } + positionInChapterMs.coerceAtLeast(0)).coerceAtLeast(0)

    /**
     * Saut de [deltaMs] (négatif = arrière) qui traverse les limites de chapitre :
     * −10 s à 3 s du début ramène 7 s avant la fin du chapitre précédent.
     * Une durée inconnue (≤ 0) bloque le passage à travers ce chapitre.
     */
    fun skip(durations: List<Long>, index: Int, positionMs: Long, deltaMs: Long): Target {
        if (durations.isEmpty()) return Target(0, 0)
        val last = durations.lastIndex
        var i = index.coerceIn(0, last)
        var p = positionMs.coerceAtLeast(0) + deltaMs

        while (p < 0 && i > 0 && durations[i - 1] > 0) {
            i--
            p += durations[i]
        }
        if (p < 0) p = 0

        while (i < last && durations[i] > 0 && p >= durations[i]) {
            p -= durations[i]
            i++
        }
        if (i == last && durations[last] > 0 && p > durations[last]) p = durations[last]
        return Target(i, p)
    }

    /** Bouton « chapitre précédent ». */
    fun previous(index: Int, positionMs: Long, thresholdMs: Long = PREVIOUS_THRESHOLD_MS): Target =
        when {
            positionMs > thresholdMs -> Target(index, 0)
            index > 0 -> Target(index - 1, 0)
            else -> Target(0, 0)
        }

    /** Bouton « chapitre suivant » : sur le dernier chapitre, aller à la fin du livre. */
    fun next(durations: List<Long>, index: Int): Target {
        if (durations.isEmpty()) return Target(0, 0)
        val last = durations.lastIndex
        return if (index < last) Target(index + 1, 0)
        else Target(last, durations[last].coerceAtLeast(0))
    }

    /** Temps réel restant, en tenant compte de la vitesse de lecture. */
    fun remaining(totalMs: Long, globalPositionMs: Long, speed: Float = 1f): Long {
        val left = (totalMs - globalPositionMs).coerceAtLeast(0)
        val s = if (speed > 0f) speed else 1f
        return (left / s).toLong()
    }

    fun isListened(positionMs: Long, durationMs: Long): Boolean =
        durationMs > 0 && positionMs >= durationMs * LISTENED_RATIO
}
