package fyi.punkdev.jfc

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.voice.VoiceInteractionSession
import android.view.ContextThemeWrapper
import android.view.View
import android.view.accessibility.AccessibilityManager
import fyi.punkdev.jfc.cleaning.CleanedForm
import fyi.punkdev.jfc.cleaning.CleaningPreferences
import fyi.punkdev.jfc.cleaning.ClipboardReading
import fyi.punkdev.jfc.cleaning.CornerSwipe
import fyi.punkdev.jfc.cleaning.Notice
import fyi.punkdev.jfc.cleaning.Reading
import fyi.punkdev.jfc.cleaning.ScreenReading
import fyi.punkdev.jfc.cleaning.SwipeDecision
import java.util.concurrent.Executors
import java.util.concurrent.Future

/** One swipe at a time: waits for the screen and the clipboard, then shows what came of them. */
class SwipeSession(context: Context) : VoiceInteractionSession(context), PanelActions {
    /** What has arrived for one swipe. Dropping it lets go of everything that was read. */
    private class PendingSwipe(val destination: ClipboardDestination) {
        val startedAt = SystemClock.elapsedRealtime()
        var screen: ScreenReading? = null
        var isClipboardSettled = false
        var clipboard: ClipboardReading? = null
        var wasClipboardRead = false
        var decision: Future<*>? = null
        var controller: PanelController? = null
        var restoredSettings: String? = null
    }

    private val themedContext = ContextThemeWrapper(context, R.style.Thyme)
    private val mainThread = Handler(Looper.getMainLooper())
    private val cleaningThread = Executors.newSingleThreadExecutor()
    private val setup = CleaningSetup(context)
    private val panel by lazy { PanelView(themedContext, this) }
    private val fadingPanel = object : FadingPanel {
        override fun after(milliseconds: Long, work: Runnable) {
            mainThread.postDelayed(work, milliseconds)
        }

        override fun cancel(work: Runnable) = mainThread.removeCallbacks(work)
        override fun fadeOut(milliseconds: Long) = panel.fadeOut(milliseconds)
        override fun showFully() = panel.showFully()
        override fun close() = this@SwipeSession.close()
    }
    private val closingTimer = FadingClosingTimer(fadingPanel, ::timeShown)
    private var swipe: PendingSwipe? = null

    override fun onCreateContentView(): View = panel

    override fun onShow(arguments: Bundle?, showFlags: Int) {
        super.onShow(arguments, showFlags)
        forgetSwipe()
        // Not when it hides, or a faded panel would flash as it goes.
        panel.showFully()
        val newSwipe = PendingSwipe(ClipboardDestination(context.getSystemService(ClipboardManager::class.java)))
        swipe = newSwipe
        panel.render(PanelState(PanelStatus.READING), restoredSettings = null)
        if (userDisabledShowContext and SHOW_WITH_ASSIST != 0) newSwipe.screen = ScreenReading.TurnedOff
        mainThread.postDelayed({ stopWaiting(newSwipe) }, LONGEST_WAIT_MILLISECONDS)
        if (panel.hasWindowFocus()) focusGained()
    }

    override fun onHandleAssist(state: AssistState) {
        val currentSwipe = swipe ?: return
        if (!state.isFocused || currentSwipe.screen != null) return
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
        if (waitingSwipe !== swipe || waitingSwipe.decision != null) return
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
        if (!readySwipe.isClipboardSettled || readySwipe.decision != null) return
        val loaded = setup.settings.load()
        if (loaded.restoredOptions.isNotEmpty()) {
            readySwipe.restoredSettings = loaded.restoredOptions.joinToString(transform = Wording(themedContext)::option)
        }
        val clipboard = readySwipe.clipboard
        readySwipe.decision = cleaningThread.submit {
            try {
                val decision = CornerSwipe(setup.cleaner).decide(screen, clipboard, loaded.preferences)
                mainThread.post { show(readySwipe, decision, loaded.preferences) }
            } catch (_: InterruptedException) {
                Journal.note("stopped: the panel closed first")
            }
        }
        // The thread has its own hold on these until it ends, and nothing else needs them.
        readySwipe.screen = null
        readySwipe.clipboard = null
    }

    private fun show(decidedSwipe: PendingSwipe, decision: SwipeDecision, preferences: CleaningPreferences) {
        if (decidedSwipe !== swipe) return
        val elapsed = SystemClock.elapsedRealtime() - decidedSwipe.startedAt
        val origins = decision.readings.groupingBy { reading -> reading.origin }.eachCount()
        Journal.note("decided ${decision.action} in $elapsed ms, found $origins, notices ${decision.notices}")
        val staysOpen = preferences.choiceFor(SettingsLayout.panelClosing) == SettingsLayout.STAYS_OPEN
        val controller = PanelController(decidedSwipe.destination, staysOpen, closingTimer, ::render)
        decidedSwipe.controller = controller
        val unread = listOfNotNull(Notice.CLIPBOARD_UNREAD.takeIf { !decidedSwipe.wasClipboardRead })
        controller.begin(decision.copy(notices = decision.notices + unread))
    }

    private fun render(state: PanelState) = panel.render(state, swipe?.restoredSettings)

    /** As long as the person has asked Android to give them, in its accessibility settings. */
    private fun timeShown(): Long =
        context.getSystemService(AccessibilityManager::class.java).getRecommendedTimeoutMillis(
            USUAL_TIME_SHOWN_MILLISECONDS,
            AccessibilityManager.FLAG_CONTENT_TEXT or AccessibilityManager.FLAG_CONTENT_CONTROLS,
        ).toLong()

    override fun choose(reading: Reading, form: CleanedForm) {
        swipe?.controller?.choose(reading, form)
    }

    override fun undo() {
        swipe?.controller?.undo()
    }

    override fun touched() {
        swipe?.controller?.touched()
    }

    override fun usedWithoutTouch() {
        swipe?.controller?.usedWithoutTouch()
    }

    override fun openSettings() {
        context.startActivity(
            Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        close()
    }

    override fun close() = hide()

    override fun onHide() {
        forgetSwipe()
        super.onHide()
    }

    override fun onDestroy() {
        forgetSwipe()
        cleaningThread.shutdownNow()
        super.onDestroy()
    }

    private fun forgetSwipe() {
        mainThread.removeCallbacksAndMessages(null)
        swipe?.decision?.cancel(true)
        swipe = null
        panel.clear()
    }

    private companion object {
        const val LONGEST_WAIT_MILLISECONDS = 1_500L
        const val USUAL_TIME_SHOWN_MILLISECONDS = 3_000
    }
}
