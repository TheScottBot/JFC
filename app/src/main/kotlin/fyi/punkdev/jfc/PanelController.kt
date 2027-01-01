package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.CleanedForm
import fyi.punkdev.jfc.cleaning.Notice
import fyi.punkdev.jfc.cleaning.Reading
import fyi.punkdev.jfc.cleaning.SwipeAction
import fyi.punkdev.jfc.cleaning.SwipeDecision

/** Takes the result, and can put back what was there before. */
interface TextDestination {
    /** True where taking the result ends everything, as Undo then belongs to the app it went to. */
    val closesPanel: Boolean get() = false

    /** False until the original has been read, as there is nothing to put back before that. */
    val hasOriginal: Boolean

    fun deliver(text: String, isSensitive: Boolean)

    /** Returns false when Android refuses to put the original back. */
    fun restoreOriginal(): Boolean
}

/** The countdown to the panel closing by itself. */
interface ClosingTimer {
    fun restart()
    fun stop()
}

enum class PanelStatus { READING, COPIED, CHOOSE, NOTHING_TO_CLEAN, UNDONE, UNDO_FAILED, FAILED }

data class PanelState(
    val status: PanelStatus,
    val readings: List<Reading> = emptyList(),
    val chosenForm: CleanedForm? = null,
    val notices: List<Notice> = emptyList(),
    val canUndo: Boolean = false,
    val closesByItself: Boolean = false,
)

/** Everything the panel does, apart from drawing it. */
class PanelController(
    private val destination: TextDestination,
    private val staysOpen: Boolean,
    private val closingTimer: ClosingTimer,
    private val show: (PanelState) -> Unit,
) {
    private var state = PanelState(PanelStatus.READING)

    fun begin(decision: SwipeDecision) {
        state = PanelState(PanelStatus.CHOOSE, decision.readings, notices = decision.notices)
        when (decision.action) {
            SwipeAction.COPY -> {
                val reading = decision.readings.single()
                choose(reading, reading.recognition.forms.first())
            }
            SwipeAction.ASK -> update(state)
            SwipeAction.NOTHING ->
                update(state.copy(status = PanelStatus.NOTHING_TO_CLEAN, closesByItself = !staysOpen))
        }
    }

    /** Cleaning went wrong, so there is nothing to offer and nothing was changed. */
    fun fail() = update(PanelState(PanelStatus.FAILED, closesByItself = !staysOpen))

    fun choose(reading: Reading, form: CleanedForm) {
        destination.deliver(form.text, reading.recognition.isSensitive)
        if (destination.closesPanel) return
        update(
            state.copy(
                status = PanelStatus.COPIED,
                readings = listOf(reading),
                chosenForm = form,
                canUndo = destination.hasOriginal,
                closesByItself = !staysOpen,
            ),
        )
    }

    fun undo() {
        val counting = state.copy(closesByItself = !staysOpen)
        if (destination.restoreOriginal()) {
            update(counting.copy(status = PanelStatus.UNDONE, chosenForm = null, canUndo = false))
        } else {
            update(counting.copy(status = PanelStatus.UNDO_FAILED))
        }
    }

    /**
     * Gives a finger the full time again. Draws nothing, because a button replaced while it is being pressed loses
     * the press.
     */
    fun touched() {
        if (state.closesByItself) closingTimer.restart()
    }

    /** Reading or moving through the panel has no set length, so it waits for the next action or for Close. */
    fun usedWithoutTouch() {
        if (!state.closesByItself) return
        state = state.copy(closesByItself = false)
        closingTimer.stop()
    }

    private fun update(newState: PanelState) {
        state = newState
        show(newState)
        if (newState.closesByItself) closingTimer.restart() else closingTimer.stop()
    }
}
