package app.recit.core

import java.util.Locale
import kotlin.math.ceil

/** Affichage des durées, en français. */
object TimeFormat {

    /** 12:34 ou 1:02:03. */
    fun clock(ms: Long): String {
        val total = (ms.coerceAtLeast(0) / 1000)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.ROOT, "%d:%02d", m, s)
    }

    /** « 5 h 12 min restantes », « 1 min restante », « moins d'une minute restante ». */
    fun bookRemaining(ms: Long): String {
        if (ms <= 0) return "Terminé"
        val minutes = ceil(ms / 60_000.0).toLong()
        if (ms < 60_000) return "moins d'une minute restante"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "$h h $m min restantes"
            h > 0 -> "$h h restantes"
            m == 1L -> "1 min restante"
            else -> "$m min restantes"
        }
    }

    /** « 8 h 58 min », « 12 min », « 45 s ». */
    fun duration(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0) + 500) / 1000
        if (totalSec < 60) return "$totalSec s"
        val minutes = totalSec / 60
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "$h h $m min"
            h > 0 -> "$h h"
            else -> "$m min"
        }
    }

    /** « Chapitre 7 – 12:34 ». */
    fun chapterPosition(chapterTitle: String, positionMs: Long): String =
        "$chapterTitle – ${clock(positionMs)}"
}
