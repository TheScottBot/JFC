package fyi.punkdev.jfc

import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.service.voice.VoiceInteractionSession
import android.view.ContextThemeWrapper
import android.view.View
import fyi.punkdev.jfc.PanelPresenter.Companion.LONGEST_WAIT_MILLISECONDS
import fyi.punkdev.jfc.cleaning.ClipboardReading
import fyi.punkdev.jfc.cleaning.CornerSwipe
import fyi.punkdev.jfc.cleaning.Notice
import fyi.punkdev.jfc.cleaning.ScreenReading

/** One swipe at a time: waits for the screen and the clipboard, then shows what came of them. */
class SwipeSession(context: Context) : VoiceInteractionSession(context), PanelHost {
    /** What has arrived for one swipe. Dropping it lets go of everything that was read. */
    private class PendingSwipe(val destination: ClipboardDestination) {
        var screen: ScreenReading? = null
        var isClipboardSettled = false
        var clipboard: ClipboardReading? = null
        var wasClipboardRead = false
    }

    private val presenter = PanelPresenter(ContextThemeWrapper(context, R.style.Thyme), this)
    private var swipe: PendingSwipe? = null
    private var lastClosedAt: Long? = null

    override fun onCreateContentView(): View = presenter.view

    override fun onShow(arguments: Bundle?, showFlags: Int) {
        super.onShow(arguments, showFlags)
        val newSwipe = PendingSwipe(ClipboardDestination(context.getSystemService(ClipboardManager::class.java)))
        swipe = newSwipe
        presenter.begin(showsReading = true)
        if (userDisabledShowContext and SHOW_WITH_ASSIST != 0) newSwipe.screen = ScreenReading.TurnedOff
        presenter.after(LONGEST_WAIT_MILLISECONDS) { stopWaiting(newSwipe) }
        if (presenter.view.hasWindowFocus()) focusGained()
    }

    override fun onHandleAssist(state: AssistState) {
        val currentSwipe = swipe ?: return
        if (!state.isFocused || currentSwipe.screen != null) return
        if (ScreenArrival.isFromEarlierSwipe(state.assistStructure?.acquisitionStartTime ?: 0, lastClosedAt)) {
            Journal.warn("screen text of an earlier swipe arrived late and was dropped")
            return
        }
        val windows = state.assistStructure?.windowParts()
        currentSwipe.screen = if (windows == null) ScreenReading.Withheld else ScreenReading.Texts(ScreenTexts.readFrom(windows))
        decideWhenReady(currentSwipe)
    }

    override fun focusGained() {
        val currentSwipe = swipe ?: return
        if (currentSwipe.isClipboardSettled) return
        currentSwipe.clipboard = currentSwipe.destination.readOriginal(System.currentTimeMillis())
        currentSwipe.isClipboardSettled = true
        currentSwipe.wasClipboardRead = true
        decideWhenReady(currentSwipe)
    }

    /** Android sometimes sends no screen at all, and says nothing about it. */
    private fun stopWaiting(waitingSwipe: PendingSwipe) {
        if (waitingSwipe !== swipe || presenter.isDecided) return
        if (waitingSwipe.screen == null) {
            Journal.warn("no screen text within $LONGEST_WAIT_MILLISECONDS ms")
            waitingSwipe.screen = ScreenReading.Withheld
        }
        if (!waitingSwipe.isClipboardSettled) Journal.warn("no focus within $LONGEST_WAIT_MILLISECONDS ms, clipboard not read")
        waitingSwipe.isClipboardSettled = true
        decideWhenReady(waitingSwipe)
    }

    private fun decideWhenReady(readySwipe: PendingSwipe) {
        val screen = readySwipe.screen ?: return
        if (!readySwipe.isClipboardSettled || presenter.isDecided) return
        val clipboard = readySwipe.clipboard
        val unread = listOfNotNull(Notice.CLIPBOARD_UNREAD.takeIf { !readySwipe.wasClipboardRead })
        presenter.decide(readySwipe.destination) { cleaner, preferences ->
            val decision = CornerSwipe(cleaner).decide(screen, clipboard, preferences)
            decision.copy(notices = decision.notices + unread)
        }
        // Nothing else needs these.
        readySwipe.screen = null
        readySwipe.clipboard = null
    }

    override fun close() = hide()

    override fun onHide() {
        lastClosedAt = SystemClock.uptimeMillis()
        forgetSwipe()
        super.onHide()
    }

    override fun onDestroy() {
        swipe = null
        presenter.end()
        super.onDestroy()
    }

    private fun forgetSwipe() {
        swipe = null
        presenter.forget()
    }
}
