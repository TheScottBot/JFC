package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.SwipeDecision

/** What came of trying to decide. Work on another thread would otherwise fail without a word. */
sealed interface DecisionAttempt {
    data class Made(val decision: SwipeDecision) : DecisionAttempt

    data object Failed : DecisionAttempt

    /** The panel closed before there was a decision, so nobody is waiting for it. */
    data object Stopped : DecisionAttempt

    companion object {
        /** Logs only the kind of failure, as its message could hold the text. */
        fun of(log: (String) -> Unit, makeDecision: () -> SwipeDecision): DecisionAttempt = try {
            Made(makeDecision())
        } catch (_: InterruptedException) {
            log("stopped: the panel closed first")
            Stopped
        } catch (failure: Throwable) { // A pattern that runs out of stack is an Error, not an Exception.
            log("cleaning failed: ${failure.javaClass.simpleName}")
            Failed
        }
    }
}
