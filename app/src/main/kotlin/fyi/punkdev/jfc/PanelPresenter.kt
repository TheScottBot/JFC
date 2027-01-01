package fyi.punkdev.jfc

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.accessibility.AccessibilityManager
import fyi.punkdev.jfc.cleaning.CleanedForm
import fyi.punkdev.jfc.cleaning.CleaningOption
import fyi.punkdev.jfc.cleaning.CleaningPreferences
import fyi.punkdev.jfc.cleaning.Reading
import fyi.punkdev.jfc.cleaning.SwipeDecision
import fyi.punkdev.jfc.cleaning.TextCleaner
import java.util.concurrent.Executors
import java.util.concurrent.Future

/** The window the panel is in. */
interface PanelHost {
    /** From now on the clipboard can be read. Without focus Android says that it is empty. */
    fun focusGained()

    fun close()
}

/** Runs the panel for every way in: decides away from the main thread, shows the result and closes in time. */
class PanelPresenter(private val themedContext: Context, private val host: PanelHost) : PanelActions {
    val view by lazy { PanelView(themedContext, this) }
    private val mainThread = Handler(Looper.getMainLooper())
    private val cleaningThread = Executors.newSingleThreadExecutor()
    private val setup = CleaningSetup(themedContext)
    private val fadingPanel = object : FadingPanel {
        override fun after(milliseconds: Long, work: Runnable) {
            mainThread.postDelayed(work, milliseconds)
        }

        override fun cancel(work: Runnable) = mainThread.removeCallbacks(work)
        override fun fadeOut(milliseconds: Long) = view.fadeOut(milliseconds)
        override fun showFully() = view.showFully()
        override fun close() = host.close()
    }
    private val closingTimer = FadingClosingTimer(fadingPanel, ::timeShown)
    private var startedAt = 0L
    private var decision: Future<*>? = null
    private var controller: PanelController? = null
    private var restoredOptions = emptyList<CleaningOption>()

    /** True from the moment there is enough to decide on. */
    val isDecided get() = decision != null

    /**
     * Gets ready for [decide]. Where there is nothing to wait for, the panel stays out of sight until it has a result,
     * and a selection replaced at once never shows it.
     */
    fun begin(showsReading: Boolean) {
        forget()
        view.visibility = if (showsReading) View.VISIBLE else View.INVISIBLE
        // Not when it closes, or a faded panel would flash as it goes.
        view.showFully()
        startedAt = SystemClock.elapsedRealtime()
        render(PanelState(PanelStatus.READING))
    }

    fun after(milliseconds: Long, work: () -> Unit) {
        mainThread.postDelayed(work, milliseconds)
    }

    /** [makeDecision] runs on another thread, which has its own hold on what was read until it ends. */
    fun decide(destination: TextDestination, makeDecision: (TextCleaner, CleaningPreferences) -> SwipeDecision) {
        val loaded = setup.settings.read()
        restoredOptions = loaded.restoredOptions
        val staysOpen = loaded.preferences.choiceFor(SettingsLayout.panelClosing) == SettingsLayout.STAYS_OPEN
        val newController = PanelController(destination, staysOpen, closingTimer, ::render)
        controller = newController
        decision = cleaningThread.submit {
            val attempt = DecisionAttempt.of(Journal::warn) { makeDecision(setup.cleaner, loaded.preferences) }
            mainThread.post { show(attempt, newController) }
        }
    }

    private fun show(attempt: DecisionAttempt, decidedController: PanelController) {
        if (decidedController !== controller) return
        when (attempt) {
            is DecisionAttempt.Made -> show(attempt.decision, decidedController)
            DecisionAttempt.Failed -> decidedController.fail()
            DecisionAttempt.Stopped -> Unit
        }
    }

    private fun show(made: SwipeDecision, decidedController: PanelController) {
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        val origins = made.readings.groupingBy { reading -> reading.origin }.eachCount()
        Journal.note("decided ${made.action} in $elapsed ms, found $origins, notices ${made.notices}")
        decidedController.begin(made)
    }

    private fun render(state: PanelState) {
        val restoredSettings = restoredOptions.joinToString(transform = Wording(themedContext)::option)
        view.render(state, restoredSettings.ifEmpty { null })
        if (state.status == PanelStatus.READING) return
        view.visibility = View.VISIBLE
        // Only now, as a selection replaced at once closes the panel before it is ever seen.
        setup.settings.markShown(restoredOptions)
    }

    /** As long as the person has asked Android to give them, in its accessibility settings. */
    private fun timeShown(): Long =
        themedContext.getSystemService(AccessibilityManager::class.java).getRecommendedTimeoutMillis(
            USUAL_TIME_SHOWN_MILLISECONDS,
            AccessibilityManager.FLAG_CONTENT_TEXT or AccessibilityManager.FLAG_CONTENT_CONTROLS,
        ).toLong()

    override fun choose(reading: Reading, form: CleanedForm) {
        controller?.choose(reading, form)
    }

    override fun undo() {
        controller?.undo()
    }

    override fun touched() {
        controller?.touched()
    }

    override fun usedWithoutTouch() {
        controller?.usedWithoutTouch()
    }

    override fun openSettings() {
        themedContext.startActivity(
            Intent(themedContext, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        host.close()
    }

    override fun close() = host.close()

    override fun focusGained() = host.focusGained()

    /** Lets go of everything that was read. */
    fun forget() {
        mainThread.removeCallbacksAndMessages(null)
        decision?.cancel(true)
        decision = null
        controller = null
        restoredOptions = emptyList()
        view.clear()
    }

    /** For good, as the thread does not start again. */
    fun end() {
        forget()
        cleaningThread.shutdownNow()
    }

    companion object {
        /** How long to wait for focus or for the screen. Android does not say when neither is coming. */
        const val LONGEST_WAIT_MILLISECONDS = 1_500L
        private const val USUAL_TIME_SHOWN_MILLISECONDS = 3_000
    }
}
