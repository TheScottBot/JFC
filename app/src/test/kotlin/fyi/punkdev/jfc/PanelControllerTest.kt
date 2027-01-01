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

private class DestinationDouble(private val canRestore: Boolean) : TextDestination {
    val calls = mutableListOf<String>()

    override fun deliver(text: String, isSensitive: Boolean) {
        calls += if (isSensitive) "deliver $text, sensitive" else "deliver $text"
    }

    override fun restoreOriginal(): Boolean {
        calls += "restore"
        return canRestore
    }
}

class PanelControllerTest {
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
    ) = PanelController(destination, staysOpen, states::add).apply {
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
    fun `touching the panel keeps it open, and so does the setting`() {
        controllerFor(SwipeAction.COPY, first).touched()
        assertFalse(states.last().closesByItself)
        controllerFor(SwipeAction.COPY, first, staysOpen = true)
        assertFalse(states.last().closesByItself)
    }

    @Test
    fun `a touch that changes nothing draws nothing`() {
        val controller = controllerFor(SwipeAction.COPY, first)
        controller.touched()
        val drawnBefore = states.size
        controller.touched()
        assertEquals(drawnBefore, states.size)
    }
}
