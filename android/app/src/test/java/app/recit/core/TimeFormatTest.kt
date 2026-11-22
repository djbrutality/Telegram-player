package app.recit.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test fun clock() {
        assertEquals("0:00", TimeFormat.clock(0))
        assertEquals("12:34", TimeFormat.clock(754_000))
        assertEquals("1:02:03", TimeFormat.clock(3_723_000))
    }

    @Test fun bookRemaining() {
        assertEquals("5 h 12 min restantes", TimeFormat.bookRemaining((5 * 60 + 12) * 60_000L))
        assertEquals("2 h restantes", TimeFormat.bookRemaining(120 * 60_000L))
        assertEquals("1 min restante", TimeFormat.bookRemaining(45_000 + 15_000))
        assertEquals("moins d'une minute restante", TimeFormat.bookRemaining(30_000))
        assertEquals("Terminé", TimeFormat.bookRemaining(0))
    }

    @Test fun duration() {
        assertEquals("8 h 58 min", TimeFormat.duration(32_323_000))
        assertEquals("3 min", TimeFormat.duration(199_000))
        assertEquals("45 s", TimeFormat.duration(45_000))
    }
}
