package fyi.punkdev.jfc

/** What the countdown needs from the panel and its clock. */
interface FadingPanel {
    fun after(milliseconds: Long, work: Runnable)
    fun cancel(work: Runnable)
    fun fadeOut(milliseconds: Long)
    fun showFully()
    fun close()
}

/** Closes the panel once [timeShown] has passed, which includes the fade. */
class FadingClosingTimer(private val panel: FadingPanel, private val timeShown: () -> Long) : ClosingTimer {
    private val close = Runnable { panel.close() }

    // Closing has a time of its own, as Android skips the fade where animations are turned off.
    private val fade = Runnable {
        panel.fadeOut(FADE_MILLISECONDS)
        panel.after(FADE_MILLISECONDS, close)
    }

    override fun restart() {
        stop()
        panel.after(timeShown() - FADE_MILLISECONDS, fade)
    }

    override fun stop() {
        panel.cancel(fade)
        panel.cancel(close)
        panel.showFully()
    }

    private companion object {
        const val FADE_MILLISECONDS = 500L
    }
}
