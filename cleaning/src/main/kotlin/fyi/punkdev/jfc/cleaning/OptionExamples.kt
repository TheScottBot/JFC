package fyi.punkdev.jfc.cleaning

/** What one choice would do to a sample. [isAsked] is true where it would ask before doing it. */
data class OptionExample(val before: String, val after: String, val isAsked: Boolean)

/** Runs the real cleaning on a sample for each choice, so an example can never disagree with what JFC does. */
class OptionExamples(private val cleaner: TextCleaner) {
    fun exampleOf(option: CleaningOption, choice: String, preferences: CleaningPreferences): OptionExample {
        val recogniser = cleaner.everyRecogniser.single { candidate ->
            option in candidate.options || option == KindHandling.optionFor(candidate.kind)
        }
        // A kind left alone would show none of its other options doing anything.
        val examplePreferences =
            preferences.withDefaultsFor(listOf(KindHandling.optionFor(recogniser.kind))).with(option, choice)
        val sample = recogniser.exampleFor(option, examplePreferences)
        val outcome = cleaner.clean(ClipboardText(sample), examplePreferences)
        val after = outcome.recognitions.firstOrNull()?.forms?.first()?.text ?: sample
        return OptionExample(sample, after, outcome is CleaningOutcome.Ask)
    }
}
