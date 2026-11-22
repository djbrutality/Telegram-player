package app.recit.core

import app.recit.core.ChapterMath.Target
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterMathTest {

    private val durations = listOf(199_000L, 1_221_000L, 600_000L)

    @Test fun startOffsets() {
        assertEquals(listOf(0L, 199_000L, 1_420_000L), ChapterMath.startOffsets(durations))
    }

    @Test fun globalPosition() {
        val starts = ChapterMath.startOffsets(durations)
        assertEquals(199_000L + 5_000L, ChapterMath.globalPosition(starts, 1, 5_000))
    }

    @Test fun skipBackInsideChapter() {
        assertEquals(Target(1, 20_000), ChapterMath.skip(durations, 1, 30_000, -10_000))
    }

    @Test fun skipBackCrossesIntoPreviousChapter() {
        // −10 s à 3 s du début : 7 s avant la fin du chapitre précédent.
        assertEquals(Target(0, 199_000 - 7_000), ChapterMath.skip(durations, 1, 3_000, -10_000))
    }

    @Test fun skipBackAtBookStartClampsToZero() {
        assertEquals(Target(0, 0), ChapterMath.skip(durations, 0, 3_000, -10_000))
    }

    @Test fun skipForwardCrossesIntoNextChapter() {
        assertEquals(Target(1, 5_000), ChapterMath.skip(durations, 0, 194_000, 10_000))
    }

    @Test fun skipForwardExactlyAtBoundaryGoesToNextStart() {
        assertEquals(Target(1, 0), ChapterMath.skip(durations, 0, 189_000, 10_000))
    }

    @Test fun skipForwardOnLastChapterClampsToEnd() {
        assertEquals(Target(2, 600_000), ChapterMath.skip(durations, 2, 595_000, 30_000))
    }

    @Test fun skipDoesNotCrossUnknownDuration() {
        val d = listOf(0L, 100_000L)
        assertEquals(Target(1, 0), ChapterMath.skip(d, 1, 3_000, -10_000))
    }

    @Test fun previousRule() {
        assertEquals(Target(4, 0), ChapterMath.previous(4, 3_001))
        assertEquals(Target(3, 0), ChapterMath.previous(4, 3_000))
        assertEquals(Target(0, 0), ChapterMath.previous(0, 1_000))
    }

    @Test fun nextRule() {
        assertEquals(Target(1, 0), ChapterMath.next(durations, 0))
        assertEquals(Target(2, 600_000), ChapterMath.next(durations, 2))
    }

    @Test fun remainingUsesSpeed() {
        assertEquals(60_000L, ChapterMath.remaining(180_000, 60_000, 2f))
        assertEquals(0L, ChapterMath.remaining(100, 200, 1f))
    }

    @Test fun listenedAt95Percent() {
        assertTrue(ChapterMath.isListened(95_000, 100_000))
        assertFalse(ChapterMath.isListened(94_999, 100_000))
        assertFalse(ChapterMath.isListened(10, 0))
    }
}
