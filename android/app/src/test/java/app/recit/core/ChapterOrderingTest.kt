package app.recit.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ChapterOrderingTest {

    data class F(val name: String, val track: Int?, val sent: Long)

    private fun order(items: List<F>) =
        ChapterOrdering.order(items, { it.track }, { it.name }, { it.sent }).map { it.name }

    @Test fun trackNumberFirst() {
        val items = listOf(F("b", 2, 1), F("a", 1, 2), F("c", 3, 0))
        assertEquals(listOf("a", "b", "c"), order(items))
    }

    @Test fun leadingNumberWhenTracksMissingOrDuplicated() {
        val items = listOf(F("10 fin.mp3", 1, 0), F("2 milieu.mp3", 1, 1), F("01 début.mp3", null, 2))
        assertEquals(listOf("01 début.mp3", "2 milieu.mp3", "10 fin.mp3"), order(items))
    }

    @Test fun sendOrderAsLastResort() {
        val items = listOf(F("x.mp3", null, 2), F("y.mp3", null, 1))
        assertEquals(listOf("y.mp3", "x.mp3"), order(items))
    }

    @Test fun parseTrack() {
        assertEquals(3, ChapterOrdering.parseTrackNumber("3/55"))
        assertEquals(12, ChapterOrdering.parseTrackNumber(" 12 "))
        assertEquals(null, ChapterOrdering.parseTrackNumber("abc"))
    }

    @Test fun naturalOrder() {
        val names = listOf("Piste 10.mp3", "Piste 2.mp3", "piste 1.mp3")
        assertEquals(listOf("piste 1.mp3", "Piste 2.mp3", "Piste 10.mp3"), names.sortedWith(ChapterOrdering.naturalOrder))
    }
}
