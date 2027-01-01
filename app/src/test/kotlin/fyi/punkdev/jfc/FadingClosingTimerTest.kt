package fyi.punkdev.jfc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** A clock that moves only when told to, and writes down when everything happened. */
private class PanelDouble : FadingPanel {
    val calls = mutableListOf<String>()
    private val waiting = mutableMapOf<Runnable, Long>()
    private var now = 0L

    override fun after(milliseconds: Long, work: Runnable) {
        waiting[work] = now + milliseconds
    }

    override fun cancel(work: Runnable) {
        waiting.remove(work)
    }

    override fun fadeOut(milliseconds: Long) {
        calls += "$now: fade for $milliseconds"
    }

    override fun showFully() {
        calls += "$now: show fully"
    }

    override fun close() {
        calls += "$now: close"
    }

    fun waitUntil(time: Long) {
        while (true) {
            val (work, due) = waiting.minByOrNull { (_, due) -> due }?.takeIf { (_, due) -> due <= time } ?: break
            now = due
            waiting.remove(work)
            work.run()
        }
        now = time
    }
}

class FadingClosingTimerTest {
    private val panel = PanelDouble()
    private val timer = FadingClosingTimer(panel) { 3_000 }

    @Test
    fun `the panel fades for the last half second and is then closed`() {
        timer.restart()
        panel.waitUntil(10_000)
        assertEquals(listOf("0: show fully", "2500: fade for 500", "3000: close"), panel.calls)
    }

    @Test
    fun `starting again during the fade brings the panel back for the full time`() {
        timer.restart()
        panel.waitUntil(2_800)
        timer.restart()
        panel.waitUntil(10_000)
        val expected = listOf(
            "0: show fully", "2500: fade for 500", "2800: show fully", "5300: fade for 500", "5800: close",
        )
        assertEquals(expected, panel.calls)
    }

    @Test
    fun `stopping during the fade brings the panel back to stay`() {
        timer.restart()
        panel.waitUntil(2_800)
        timer.stop()
        panel.waitUntil(10_000)
        assertEquals(listOf("0: show fully", "2500: fade for 500", "2800: show fully"), panel.calls)
    }
}
