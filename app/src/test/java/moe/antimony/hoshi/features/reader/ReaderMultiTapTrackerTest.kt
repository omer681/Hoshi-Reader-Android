package moe.antimony.hoshi.features.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderMultiTapTrackerTest {
    private val tracker = ReaderMultiTapTracker(slop = 64f, timeoutMillis = 300L)

    private fun tap(x: Float, y: Float, downTime: Long, eligible: Boolean = true): Int {
        tracker.onDown(x, y, downTime, eligible)
        return tracker.onTap(x, y, downTime + 60L)
    }

    @Test
    fun quickTapsOnOneSpotCountToThreeAndThenStartAgain() {
        assertEquals(1, tap(500f, 500f, downTime = 1_000L))
        assertFalse(tracker.selects(1_000L))
        assertEquals(2, tap(520f, 490f, downTime = 1_260L))
        assertTrue(tracker.selects(1_260L))
        assertEquals(3, tap(510f, 505f, downTime = 1_500L))
        assertTrue(tracker.selects(1_500L))
        assertEquals(1, tap(510f, 505f, downTime = 1_700L))
        assertFalse(tracker.selects(1_700L))
    }

    @Test
    fun aLateOrDistantTapStartsANewSeries() {
        assertEquals(1, tap(500f, 500f, downTime = 1_000L))
        // 301 ms after the first tap ended.
        assertEquals(1, tap(500f, 500f, downTime = 1_361L))
        assertEquals(1, tap(570f, 500f, downTime = 1_500L))
        assertEquals(2, tap(570f, 500f, downTime = 1_700L))
    }

    @Test
    fun aTouchTheReaderWouldNotTakeATapFromDoesNotContinue() {
        assertEquals(1, tap(500f, 500f, downTime = 1_000L))
        tracker.onDown(500f, 500f, downTime = 1_200L, eligible = false)
        assertFalse(tracker.continuing)
        assertFalse(tracker.continues(1_200L))
    }

    @Test
    fun aTapThatLookedUpNoWordIsNotContinued() {
        assertEquals(1, tap(500f, 500f, downTime = 1_000L))
        tracker.endSeries()
        assertEquals(1, tap(500f, 500f, downTime = 1_200L))
        assertEquals(2, tap(500f, 500f, downTime = 1_400L))
    }

    @Test
    fun aSeriesEndedWhileTheNextFingerIsDownMakesThatTapAFirstTap() {
        assertEquals(1, tap(500f, 500f, downTime = 1_000L))
        tracker.onDown(500f, 500f, downTime = 1_200L, eligible = true)
        tracker.endSeries()
        assertTrue(tracker.continues(1_200L))
        assertEquals(1, tracker.onTap(500f, 500f, 1_260L))
        assertFalse(tracker.selects(1_200L))
    }

    @Test
    fun theTouchThatContinuesIsKnownByItsDownTime() {
        assertEquals(1, tap(500f, 500f, downTime = 1_000L))
        tracker.onDown(500f, 500f, downTime = 1_200L, eligible = true)
        assertTrue(tracker.continuing)
        assertTrue(tracker.continues(1_200L))
        assertFalse(tracker.continues(1_000L))
        // A touch that ends without a tap leaves the next one to start again.
        tracker.onDown(500f, 500f, downTime = 2_000L, eligible = true)
        assertFalse(tracker.continuing)
        assertEquals(1, tracker.onTap(500f, 500f, 2_050L))
    }
}
