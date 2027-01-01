package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.SwipeAction
import fyi.punkdev.jfc.cleaning.SwipeDecision
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DecisionAttemptTest {
    private val logged = mutableListOf<String>()

    private fun attempt(makeDecision: () -> SwipeDecision) = DecisionAttempt.of(logged::add, makeDecision)

    @Test
    fun `a decision is passed on and nothing is logged`() {
        val decision = SwipeDecision(SwipeAction.NOTHING, emptyList(), emptyList())
        assertEquals(DecisionAttempt.Made(decision), attempt { decision })
        assertEquals(emptyList<String>(), logged)
    }

    @Test
    fun `any failure is reported, and logged without its message, which could hold the text`() {
        val failures = mapOf(
            IllegalStateException("07400 123456") to "IllegalStateException",
            StackOverflowError("07400 123456") to "StackOverflowError",
        )
        for ((failure, name) in failures) {
            logged.clear()
            assertEquals(DecisionAttempt.Failed, attempt { throw failure })
            assertEquals(listOf("cleaning failed: $name"), logged)
        }
    }

    @Test
    fun `closing the panel first is not a failure`() {
        assertEquals(DecisionAttempt.Stopped, attempt { throw InterruptedException() })
        assertEquals(listOf("stopped: the panel closed first"), logged)
    }
}
