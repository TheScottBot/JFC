package fyi.punkdev.jfc

/** Android reads a slow screen on a thread of its own, so one can arrive after the swipe it was for has ended. */
object ScreenArrival {
    /** Both times are since the phone started. [readAt] is 0 where Android does not give it. */
    fun isFromEarlierSwipe(readAt: Long, lastClosedAt: Long?): Boolean =
        readAt != 0L && lastClosedAt != null && readAt <= lastClosedAt
}
