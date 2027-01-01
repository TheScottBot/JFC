package fyi.punkdev.jfc.cleaning

/** Decides what to do with one text, whichever way it came in. */
class SingleText(private val cleaner: TextCleaner) {
    fun decide(source: TextSource, origin: Origin, isSensitive: Boolean, preferences: CleaningPreferences): SwipeDecision {
        val outcome = cleaner.clean(source, preferences)
        val readings = outcome.recognitions.map { recognition ->
            Reading(if (isSensitive) recognition.hidden() else recognition, origin)
        }
        val tooLong = if (origin == Origin.CLIPBOARD) Notice.CLIPBOARD_TOO_LONG else Notice.TEXT_TOO_LONG
        return SwipeDecision(outcome.action(), readings, listOfNotNull(tooLong.takeIf { outcome == CleaningOutcome.TooLong }))
    }

    /** Another app marked the text as sensitive, so it is not for JFC to show more than it otherwise would. */
    private fun Recognition.hidden(): Recognition = copy(
        isSensitive = true,
        disclosure = if (disclosure == Disclosure.FULL) Disclosure.HIDDEN else disclosure,
    )
}

internal fun CleaningOutcome.action(): SwipeAction = when (this) {
    is CleaningOutcome.Apply -> SwipeAction.COPY
    is CleaningOutcome.Ask -> SwipeAction.ASK
    is CleaningOutcome.NothingToClean, is CleaningOutcome.TooLong -> SwipeAction.NOTHING
}
