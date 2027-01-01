package fyi.punkdev.jfc.cleaning

sealed interface CleaningOutcome {
    /** Everything there is to offer, the best first. */
    val recognitions: List<Recognition>

    /** One certain match, to be delivered in its first form. */
    data class Apply(val recognition: Recognition) : CleaningOutcome {
        override val recognitions get() = listOf(recognition)
    }

    /** More than one plausible reading, or a kind set to ask first. Nothing changes until the user chooses. */
    data class Ask(override val recognitions: List<Recognition>) : CleaningOutcome

    /** The text is clean already. [recognition] still offers its other forms, and is null for blank text. */
    data class NothingToClean(val recognition: Recognition?) : CleaningOutcome {
        override val recognitions get() = listOfNotNull(recognition)
    }

    /** Refused whole, because cleaning part of a text would lose the rest. */
    data object TooLong : CleaningOutcome {
        override val recognitions get() = emptyList<Recognition>()
    }
}

/** Turns every match into one outcome. [fallback] speaks only when no recogniser is certain. */
class TextCleaner(private val recognisers: List<Recogniser>, private val fallback: Recogniser) {
    val everyRecogniser: List<Recogniser> = recognisers + fallback

    init {
        val kinds = everyRecogniser.map { recogniser -> recogniser.kind }
        require(kinds.distinct() == kinds) { "two recognisers claim one kind" }
    }

    fun clean(source: TextSource, preferences: CleaningPreferences): CleaningOutcome {
        if (source.texts.size > TextSource.MAXIMUM_TEXTS) return CleaningOutcome.TooLong
        // One text over the limit refuses them all. It may hold another match, so the rest would look certain.
        val separateTexts = source.texts.map { text ->
            NormalisedText.from(text, source.isExcerpt) ?: return CleaningOutcome.TooLong
        }
        val normalisedTexts = separateTexts.mapIndexed { index, text ->
            if (index == 0) text else text.shownAfter(separateTexts[index - 1])
        }
        val recognitions = recognisers
            .filter { recogniser -> source.accepts(recogniser) }
            .filter { recogniser -> recogniser.isAlwaysOn || !isLeftAlone(recogniser, preferences) }
            .flatMap { recogniser ->
                val ownPreferences = preferencesFor(recogniser, preferences)
                normalisedTexts.flatMap { text ->
                    // A screen can hold a lot of text, and it has to be let go of when the panel closes.
                    if (Thread.interrupted()) throw InterruptedException()
                    recogniser.recognise(text, ownPreferences)
                }
            }
            .sortedWith(mostCertainFirst)
            .distinctBy { recognition -> recognition.result }
            .let { found -> if (source.isExcerpt) found else withWholesGuarded(found) }
        val candidates =
            if (recognitions.any { recognition -> recognition.isCertain }) withoutExplainedParts(source, recognitions)
            else recognitions + fallbackRecognitions(source, normalisedTexts, preferences)
                .map { whole -> whole.asGuardedAs(recognitions) }

        val onlyCandidate = candidates.singleOrNull()
        return when {
            candidates.isEmpty() -> CleaningOutcome.NothingToClean(null)
            onlyCandidate == null || needsQuestion(onlyCandidate, preferences) -> CleaningOutcome.Ask(candidates)
            source.isReplaced && source.texts == listOf(onlyCandidate.forms.first().text) ->
                CleaningOutcome.NothingToClean(onlyCandidate)
            else -> CleaningOutcome.Apply(onlyCandidate)
        }
    }

    /** The digits of an IBAN can look like a card. Once the whole text is certain to be one thing, they are not. */
    private fun withoutExplainedParts(source: TextSource, recognitions: List<Recognition>): List<Recognition> {
        val isWholeTextCertain = recognitions.any { recognition ->
            recognition.isCertain && !recognition.isPart && !recognition.hasOtherText
        }
        // An excerpt has many texts, and one of them explains nothing about the others.
        if (source.isExcerpt || !isWholeTextCertain) return recognitions
        return recognitions.filter { recognition ->
            !recognition.hasOtherText && (recognition.isCertain || !recognition.isPart)
        }
    }

    /** A message can hold a card number as well as its code, and would show it. */
    private fun withWholesGuarded(recognitions: List<Recognition>): List<Recognition> {
        val parts = recognitions.filter { recognition -> recognition.isPart }
        return recognitions.map { found ->
            if (found.isPart || found.disclosure != Disclosure.FULL) found else found.asGuardedAs(parts)
        }
    }

    /** A whole text holds whatever was found in it, so it needs as much care. */
    private fun Recognition.asGuardedAs(parts: List<Recognition>): Recognition = copy(
        isSensitive = isSensitive || parts.any { part -> part.isSensitive },
        disclosure = if (parts.all { part -> part.disclosure == Disclosure.FULL }) disclosure else Disclosure.HIDDEN,
    )

    private fun needsQuestion(recognition: Recognition, preferences: CleaningPreferences): Boolean =
        !recognition.isCertain || preferences.handlingOf(recognition.kind) == KindHandling.ASK_FIRST

    private fun isLeftAlone(recogniser: Recogniser, preferences: CleaningPreferences): Boolean =
        preferences.handlingOf(recogniser.kind) == KindHandling.LEAVE_ALONE

    /** Leaving a kind alone skips its options. What is left is the core cleaning, which is always on. */
    private fun preferencesFor(recogniser: Recogniser, preferences: CleaningPreferences): CleaningPreferences =
        if (isLeftAlone(recogniser, preferences)) preferences.withDefaultsFor(recogniser.options) else preferences

    private fun fallbackRecognitions(
        source: TextSource,
        texts: List<NormalisedText>,
        preferences: CleaningPreferences,
    ): List<Recognition> {
        if (!source.accepts(fallback)) return emptyList()
        val fallbackPreferences = preferencesFor(fallback, preferences)
        return texts.flatMap { text -> fallback.recognise(text, fallbackPreferences) }
    }

    private fun TextSource.accepts(recogniser: Recogniser): Boolean =
        acceptedKinds?.contains(recogniser.kind) ?: true

    companion object {
        // By kind as well, so the order the recognisers were registered in never shows.
        private val mostCertainFirst = compareByDescending<Recognition> { recognition -> recognition.isCertain }
            .thenBy { recognition -> recognition.kind.identifier }

        /** Registers every kind. A new one is added here and nowhere else. */
        fun withEveryKind(): TextCleaner = TextCleaner(
            listOf(
                PhoneNumberRecogniser(),
                CardRecogniser(),
                IbanRecogniser(),
                SortCodeRecogniser(),
                OneTimeCodeRecogniser(),
                EmailRecogniser(),
                LinkRecogniser(),
                PriceRecogniser(),
            ),
            fallback = PlainTextRecogniser(),
        )
    }
}
