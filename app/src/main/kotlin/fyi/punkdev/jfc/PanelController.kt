package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.CleanedForm
import fyi.punkdev.jfc.cleaning.Notice
import fyi.punkdev.jfc.cleaning.Reading
import fyi.punkdev.jfc.cleaning.SwipeAction
import fyi.punkdev.jfc.cleaning.SwipeDecision

/** Takes the result, and can put back what was there before. */
interface TextDestination {
    fun deliver(text: String, isSensitive: Boolean)

    /** Returns false when Android refuses to put the original back. */
    fun restoreOriginal(): Boolean
}

enum class PanelStatus { READING, COPIED, CHOOSE, NOTHING_TO_CLEAN, UNDONE, UNDO_FAILED }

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
            SwipeAction.ASK -> show(state)
            SwipeAction.NOTHING ->
                update(state.copy(status = PanelStatus.NOTHING_TO_CLEAN, closesByItself = !staysOpen))
        }
    }

    fun choose(reading: Reading, form: CleanedForm) {
        destination.deliver(form.text, reading.recognition.isSensitive)
        update(
            state.copy(
                status = PanelStatus.COPIED,
                readings = listOf(reading),
                chosenForm = form,
                canUndo = true,
                closesByItself = !staysOpen,
            ),
        )
    }

    fun undo() {
        if (destination.restoreOriginal()) {
            update(state.copy(status = PanelStatus.UNDONE, chosenForm = null, canUndo = false))
        } else {
            update(state.copy(status = PanelStatus.UNDO_FAILED))
        }
    }

    /** Someone is using the panel, so it must not close under their finger. */
    fun touched() {
        if (state.closesByItself) update(state.copy(closesByItself = false))
    }

    private fun update(newState: PanelState) {
        state = newState
        show(newState)
    }
}
