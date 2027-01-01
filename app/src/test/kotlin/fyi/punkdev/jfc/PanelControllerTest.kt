package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.CleanedForm
import fyi.punkdev.jfc.cleaning.ContentKind
import fyi.punkdev.jfc.cleaning.Notice
import fyi.punkdev.jfc.cleaning.Origin
import fyi.punkdev.jfc.cleaning.Reading
import fyi.punkdev.jfc.cleaning.Recognition
import fyi.punkdev.jfc.cleaning.SwipeAction
import fyi.punkdev.jfc.cleaning.SwipeDecision
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private class DestinationDouble(
    private val canRestore: Boolean,
    override val closesPanel: Boolean = false,
    override val hasOriginal: Boolean = true,
) : TextDestination {
    val calls = mutableListOf<String>()

    override fun deliver(text: String, isSensitive: Boolean) {
        calls += if (isSensitive) "deliver $text, sensitive" else "deliver $text"
    }

    override fun restoreOriginal(): Boolean {
        calls += "restore"
        return canRestore
    }
}

private class ClosingTimerDouble : ClosingTimer {
    val calls = mutableListOf<String>()

    override fun restart() {
        calls += "restart"
    }

    override fun stop() {
        calls += "stop"
    }
}

class PanelControllerTest {
    private val closingTimer = ClosingTimerDouble()
    private val destination = DestinationDouble(canRestore = true)
    private val states = mutableListOf<PanelState>()
    private val first = reading("first", isSensitive = false)
    private val second = reading("second", isSensitive = true)

    private fun reading(name: String, isSensitive: Boolean) = Reading(
        Recognition(
            ContentKind("invented"),
            original = name,
            forms = listOf(CleanedForm("short", name), CleanedForm("long", "$name, long")),
            isCertain = true,
            isSensitive = isSensitive,
        ),
        Origin.SCREEN,
    )

    private fun controllerFor(
        action: SwipeAction,
        vararg readings: Reading,
        staysOpen: Boolean = false,
        destination: TextDestination = this.destination,
        notices: List<Notice> = emptyList(),
    ) = PanelController(destination, staysOpen, closingTimer, states::add).apply {
        begin(SwipeDecision(action, readings.toList(), notices))
    }

    @Test
    fun `one certain match is copied at once, can be undone and closes by itself`() {
        controllerFor(SwipeAction.COPY, first)
        assertEquals(listOf("deliver first"), destination.calls)
        val expected = PanelState(
            PanelStatus.COPIED,
            listOf(first),
            first.recognition.forms.first(),
            canUndo = true,
            closesByItself = true,
        )
        assertEquals(expected, states.last())
    }

    @Test
    fun `a question changes nothing and waits`() {
        controllerFor(SwipeAction.ASK, first, second)
        assertEquals(emptyList<String>(), destination.calls)
        assertEquals(PanelState(PanelStatus.CHOOSE, listOf(first, second)), states.last())
    }

    @Test
    fun `choosing copies that one, shows its other forms and then closes by itself`() {
        controllerFor(SwipeAction.ASK, first, second).choose(second, second.recognition.forms.first())
        assertEquals(listOf("deliver second, sensitive"), destination.calls)
        assertEquals(listOf(second), states.last().readings)
        assertTrue(states.last().closesByItself)
    }

    @Test
    fun `another form replaces the copy, and Undo still restores the original`() {
        val controller = controllerFor(SwipeAction.COPY, first)
        controller.touched()
        controller.choose(first, first.recognition.forms.last())
        controller.undo()
        assertEquals(listOf("deliver first", "deliver first, long", "restore"), destination.calls)
        assertEquals(PanelStatus.UNDONE, states.last().status)
        assertEquals(null, states.last().chosenForm)
        assertFalse(states.last().canUndo)
    }

    @Test
    fun `a form can be chosen again after Undo`() {
        val controller = controllerFor(SwipeAction.COPY, first)
        controller.undo()
        controller.choose(first, first.recognition.forms.first())
        assertEquals(PanelStatus.COPIED, states.last().status)
        assertTrue(states.last().canUndo)
    }

    @Test
    fun `an Undo that Android refuses says so and keeps the copy`() {
        controllerFor(SwipeAction.COPY, first, destination = DestinationDouble(canRestore = false)).undo()
        assertEquals(PanelStatus.UNDO_FAILED, states.last().status)
        assertEquals(first.recognition.forms.first(), states.last().chosenForm)
    }

    @Test
    fun `nothing to clean says so, offers the other forms and closes`() {
        controllerFor(SwipeAction.NOTHING, first, notices = listOf(Notice.SCREEN_WITHHELD))
        assertEquals(emptyList<String>(), destination.calls)
        val expected = PanelState(
            PanelStatus.NOTHING_TO_CLEAN,
            listOf(first),
            notices = listOf(Notice.SCREEN_WITHHELD),
            closesByItself = true,
        )
        assertEquals(expected, states.last())
    }

    @Test
    fun `touching the panel starts the countdown again, and draws nothing under the finger`() {
        val controller = controllerFor(SwipeAction.COPY, first)
        val drawnBefore = states.size
        controller.touched()
        controller.touched()
        assertEquals(listOf("restart", "restart", "restart"), closingTimer.calls)
        assertEquals(drawnBefore, states.size)
    }

    @Test
    fun `a screen reader or a keyboard stops the countdown until something else is done`() {
        val controller = controllerFor(SwipeAction.COPY, first)
        controller.usedWithoutTouch()
        controller.touched()
        assertEquals(listOf("restart", "stop"), closingTimer.calls)
        controller.undo()
        assertEquals("restart", closingTimer.calls.last())
    }

    @Test
    fun `nothing counts down while there is a question, or when the panel is set to stay open`() {
        controllerFor(SwipeAction.ASK, first, second).touched()
        controllerFor(SwipeAction.COPY, first, staysOpen = true).touched()
        assertFalse(states.last().closesByItself)
        assertEquals(listOf("stop", "stop"), closingTimer.calls)
    }

    @Test
    fun `a replaced selection closes the panel, so nothing is shown and nothing counts down`() {
        val selection = DestinationDouble(canRestore = false, closesPanel = true)
        PanelController(selection, staysOpen = true, closingTimer, states::add)
            .begin(SwipeDecision(SwipeAction.COPY, listOf(first), emptyList()))
        assertEquals(listOf("deliver first"), selection.calls)
        assertEquals(emptyList<PanelState>() to emptyList<String>(), states to closingTimer.calls)
    }

    @Test
    fun `Undo is not offered where the original was never read`() {
        controllerFor(SwipeAction.COPY, first, destination = DestinationDouble(canRestore = false, hasOriginal = false))
        assertEquals(PanelStatus.COPIED to false, states.last().status to states.last().canUndo)
    }

    @Test
    fun `cleaning that fails says so, copies nothing and closes by itself`() {
        PanelController(destination, staysOpen = false, closingTimer, states::add).fail()
        assertEquals(emptyList<String>(), destination.calls)
        assertEquals(PanelState(PanelStatus.FAILED, closesByItself = true), states.last())
        assertEquals(listOf("restart"), closingTimer.calls)
    }

    @Test
    fun `cleaning that fails stays on show when the panel is set to stay open`() {
        PanelController(destination, staysOpen = true, closingTimer, states::add).fail()
        assertEquals(PanelState(PanelStatus.FAILED), states.last())
    }
}
