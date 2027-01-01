package fyi.punkdev.jfc.cleaning

import java.time.Month

/** A sort code has no check digit, so its shape is all there is to go by. */
class SortCodeRecogniser : Recogniser {
    override val kind = KIND
    override val options = listOf(format)

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        val candidateText = capturedText.text.trim()
        return threePairs.findAll(candidateText)
            .mapNotNull { match -> recognitionFrom(match, candidateText, preferences) }
            .distinctBy { recognition -> recognition.forms }
            .toList()
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String = "12-34-56"

    private fun recognitionFrom(match: MatchResult, text: String, preferences: CleaningPreferences): Recognition? {
        val pairs = listOf(match.groupValues[1], match.groupValues[3], match.groupValues[4])
        val isPart = match.value != text
        val couldBeDate = couldBeDate(pairs.map { pair -> pair.toInt() })
        // Sentences hold many dates and few sort codes.
        if (isPart && couldBeDate) return null
        val forms = listOf(CleanedForm(DIGITS, pairs.joinToString("")), CleanedForm(HYPHENS, pairs.joinToString("-")))
        return Recognition(
            kind,
            original = match.value,
            forms = forms.sortedByDescending { form -> form.identifier == preferences.choiceFor(format) },
            isCertain = !isPart && !couldBeDate,
            isSensitive = true,
            isPart = isPart,
        )
    }

    /** With the day, the month or the year first. Every two digits make a year. */
    private fun couldBeDate(pairs: List<Int>): Boolean {
        val (first, second, third) = pairs
        return isDayOfMonth(first, second) || isDayOfMonth(second, first) || isDayOfMonth(third, second)
    }

    private fun isDayOfMonth(day: Int, month: Int): Boolean =
        month in 1..Month.entries.size && day in 1..Month.of(month).maxLength()

    companion object {
        val KIND = ContentKind("sort-code")

        const val DIGITS = "digits"
        const val HYPHENS = "hyphens"

        val format = CleaningOption("sort-code-format", listOf(DIGITS, HYPHENS))

        // A fourth pair makes it something else, such as a French phone number. An account number may follow.
        private val threePairs = Regex(
            "(?<![0-9])(?<![0-9][- ])([0-9]{2})([- ])([0-9]{2})\\2([0-9]{2})(?![0-9])(?![- ][0-9]{1,2}(?![0-9]))",
        )
    }
}
