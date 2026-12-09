package moe.antimony.hoshi.features.reader

import kotlin.math.abs

/**
 * Counts quick taps on one spot of the reader. The first is an ordinary tap; when it looked up a
 * word, the second selects the sentence there and the third the paragraph. A tap continues the
 * series when its finger comes down within [timeoutMillis] of the tap before and no further than
 * [slop] from it.
 */
internal class ReaderMultiTapTracker(
    private val slop: Float,
    private val timeoutMillis: Long,
) {
    private var count = 0
    private var tapX = 0f
    private var tapY = 0f
    private var tapTime = 0L
    private var continuingDownTime = NO_TOUCH
    private var selectingDownTime = NO_TOUCH

    /** Whether a tap that ends the latest touch would continue the series. */
    val continuing: Boolean get() = continuingDownTime != NO_TOUCH

    /** A finger came down. An [eligible] touch is one the reader would take a tap from. */
    fun onDown(x: Float, y: Float, downTime: Long, eligible: Boolean) {
        val continues = eligible && count in 1 until MAX_TAPS &&
            downTime - tapTime in 0..timeoutMillis &&
            abs(x - tapX) <= slop && abs(y - tapY) <= slop
        continuingDownTime = if (continues) downTime else NO_TOUCH
    }

    /** Whether the touch that came down at [downTime] continues the series. */
    fun continues(downTime: Long): Boolean = downTime == continuingDownTime

    /** Whether the touch that came down at [downTime] ended as the second or third tap of a series. */
    fun selects(downTime: Long): Boolean = downTime == selectingDownTime

    /** The latest touch ended as a tap. Returns its place in the series, from 1 to [MAX_TAPS]. */
    fun onTap(x: Float, y: Float, eventTime: Long): Int {
        count = if (continuing) count + 1 else 1
        selectingDownTime = if (count > 1) continuingDownTime else NO_TOUCH
        tapX = x
        tapY = y
        tapTime = eventTime
        return count
    }

    /** The latest tap looked up no word, so the next tap is a first tap again. */
    fun endSeries() {
        count = 0
    }

    companion object {
        const val MAX_TAPS = 3
        private const val NO_TOUCH = -1L
    }
}
