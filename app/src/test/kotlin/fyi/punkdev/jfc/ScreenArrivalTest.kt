package fyi.punkdev.jfc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScreenArrivalTest {
    private fun isLate(readAt: Long, lastClosedAt: Long?) = ScreenArrival.isFromEarlierSwipe(readAt, lastClosedAt)

    @Test
    fun `a screen read before the panel last closed belongs to an earlier swipe`() {
        assertEquals(listOf(true, true), listOf(isLate(999, 1_000), isLate(1_000, 1_000)))
    }

    @Test
    fun `a screen read since then, or for the first swipe, belongs to this one`() {
        assertEquals(listOf(false, false), listOf(isLate(1_001, 1_000), isLate(5, null)))
    }

    @Test
    fun `a screen that does not say when it was read is used`() {
        assertEquals(false, isLate(0, 1_000))
    }
}
