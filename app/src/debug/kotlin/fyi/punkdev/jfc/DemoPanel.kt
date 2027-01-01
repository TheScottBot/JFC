package fyi.punkdev.jfc

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.view.ContextThemeWrapper
import android.view.View
import fyi.punkdev.jfc.cleaning.CleanedForm
import fyi.punkdev.jfc.cleaning.CleaningPreferences
import fyi.punkdev.jfc.cleaning.CornerSwipe
import fyi.punkdev.jfc.cleaning.Reading
import fyi.punkdev.jfc.cleaning.ScreenReading
import fyi.punkdev.jfc.cleaning.SwipeAction
import fyi.punkdev.jfc.cleaning.SwipeDecision
import fyi.punkdev.jfc.cleaning.TextCleaner

/**
 * JFC's own panel, drawn into a picture and never onto the phone's screen. What it copies is kept here, away from the
 * phone's clipboard.
 */
class DemoPanel(context: Context, private val width: Int, private val height: Int, density: Int) {
    var copied = ""
        private set

    private val view: PanelView
    private val controller: PanelController

    init {
        val configuration = Configuration(context.resources.configuration).apply {
            densityDpi = density
            fontScale = 1f
        }
        val themed = ContextThemeWrapper(context.createConfigurationContext(configuration), R.style.Thyme)
        view = PanelView(themed, NoActions)
        controller = PanelController(Kept(), staysOpen = false, NoTimer) { state -> view.render(state, restoredSettings = null) }
        view.render(PanelState(PanelStatus.READING), restoredSettings = null)
    }

    fun decide() = controller.begin(decisionForDrama())

    fun draw(canvas: Canvas, opacity: Float) {
        view.findViewById<View>(R.id.panel).alpha = opacity
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, width, height)
        view.draw(canvas)
    }

    /**
     * JFC passes over the numbers Ofcom keeps for drama, as nobody can be reached on them. So it decides on a number
     * it accepts, and then the digits are changed.
     */
    private fun decisionForDrama(): SwipeDecision {
        check(decide(NUMBER).action == SwipeAction.NOTHING) { "JFC now takes this number, so nothing has to be changed" }
        val accepted = decide(ACCEPTED_NUMBER)
        check(accepted.action == SwipeAction.COPY) { "JFC no longer takes the number behind the demonstration" }
        return accepted.copy(readings = accepted.readings.map(::withDramaDigits))
    }

    private fun decide(number: String): SwipeDecision = CornerSwipe(TextCleaner.withEveryKind())
        .decide(ScreenReading.Texts(listOf(number)), clipboard = null, CleaningPreferences("GB"))

    private fun withDramaDigits(reading: Reading): Reading {
        val recognition = reading.recognition
        return reading.copy(
            recognition = recognition.copy(
                original = changed(recognition.original),
                forms = recognition.forms.map { form -> form.copy(text = changed(form.text)) },
            ),
        )
    }

    /** Changes only the digits that every format has, with or without the space between them. */
    private fun changed(text: String): String = text
        .replace(ACCEPTED_DIGITS, DIGITS)
        .replace(ACCEPTED_DIGITS.replace(" ", ""), DIGITS.replace(" ", ""))

    private inner class Kept : TextDestination {
        override val hasOriginal = true

        override fun deliver(text: String, isSensitive: Boolean) {
            copied = text
        }

        override fun restoreOriginal() = true
    }

    private object NoTimer : ClosingTimer {
        override fun restart() = Unit
        override fun stop() = Unit
    }

    private object NoActions : PanelActions {
        override fun choose(reading: Reading, form: CleanedForm) = Unit
        override fun undo() = Unit
        override fun openSettings() = Unit
        override fun close() = Unit
        override fun touched() = Unit
        override fun usedWithoutTouch() = Unit
        override fun focusGained() = Unit
    }

    companion object {
        /** From the range Ofcom keeps for drama. */
        private const val DIGITS = "7700 900123"
        private const val ACCEPTED_DIGITS = "7400 123456"
        const val NUMBER = "+44 $DIGITS"
        private const val ACCEPTED_NUMBER = "+44 $ACCEPTED_DIGITS"
    }
}
