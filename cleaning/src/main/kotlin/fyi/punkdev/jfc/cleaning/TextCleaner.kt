package fyi.punkdev.jfc.cleaning

sealed interface CleaningOutcome {
    /** One certain match, to be delivered in its first form. */
    data class Apply(val recognition: Recognition) : CleaningOutcome

    /** More than one plausible reading, or a kind set to ask first. Nothing changes until the user chooses. */
    data class Ask(val recognitions: List<Recognition>) : CleaningOutcome

    /** The text is clean already. [recognition] still offers its other forms, and is null for blank text. */
    data class NothingToClean(val recognition: Recognition?) : CleaningOutcome

    /** Refused whole, because cleaning part of a text would lose the rest. */
    data object TooLong : CleaningOutcome
}

/** Turns every match into one outcome. [fallback] speaks only when no recogniser is certain. */
class TextCleaner(private val recognisers: List<Recogniser>, private val fallback: Recogniser) {
    init {
        val kinds = (recognisers + fallback).map { recogniser -> recogniser.kind }
        require(kinds.distinct() == kinds) { "two recognisers claim one kind" }
    }

    fun clean(capturedText: String, preferences: CleaningPreferences): CleaningOutcome {
        val normalisedText = NormalisedText.from(capturedText) ?: return CleaningOutcome.TooLong
        val recognitions = recognisers
            .filter { recogniser -> preferences.handlingOf(recogniser.kind) != KindHandling.LEAVE_ALONE }
            .flatMap { recogniser -> recogniser.recognise(normalisedText, preferences) }
            .sortedWith(mostCertainFirst)
        val candidates =
            if (recognitions.any { recognition -> recognition.isCertain }) recognitions
            else recognitions + fallbackRecognitions(normalisedText, preferences)

        val onlyCandidate = candidates.singleOrNull()
        return when {
            candidates.isEmpty() -> CleaningOutcome.NothingToClean(null)
            onlyCandidate == null || needsQuestion(onlyCandidate, preferences) -> CleaningOutcome.Ask(candidates)
            onlyCandidate.forms.first().text == capturedText -> CleaningOutcome.NothingToClean(onlyCandidate)
            else -> CleaningOutcome.Apply(onlyCandidate)
        }
    }

    private fun needsQuestion(recognition: Recognition, preferences: CleaningPreferences): Boolean =
        !recognition.isCertain || preferences.handlingOf(recognition.kind) == KindHandling.ASK_FIRST

    /** Leaving the fallback alone skips its options. What is left is the core cleaning, which is always on. */
    private fun fallbackRecognitions(text: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        val isLeftAlone = preferences.handlingOf(fallback.kind) == KindHandling.LEAVE_ALONE
        return fallback.recognise(text, if (isLeftAlone) preferences.withDefaultsFor(fallback.options) else preferences)
    }

    companion object {
        // By kind as well, so the order the recognisers were registered in never shows.
        private val mostCertainFirst = compareByDescending<Recognition> { recognition -> recognition.isCertain }
            .thenBy { recognition -> recognition.kind.identifier }

        /** Registers every kind. A new one is added here and nowhere else. */
        fun withEveryKind(): TextCleaner = TextCleaner(listOf(PhoneNumberRecogniser()), fallback = PlainTextRecogniser())
    }
}
