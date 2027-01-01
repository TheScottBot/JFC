package fyi.punkdev.jfc.cleaning

/** Recognises any text at all, so it only speaks for text that nothing else claims. */
class PlainTextRecogniser : Recogniser {
    override val kind = KIND
    override val options = listOf(brackets, quotes, lineBreaks)

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        var cleanedText = capturedText.text
        if (preferences.choiceFor(brackets) == REMOVE) cleanedText = cleanedText.replace(bracket, "")
        if (preferences.choiceFor(quotes) == STRAIGHTEN) {
            cleanedText = cleanedText.replace(smartSingleQuote, "'").replace(smartDoubleQuote, "\"")
        }
        if (preferences.choiceFor(lineBreaks) == JOIN) cleanedText = joinLines(cleanedText)
        cleanedText = cleanedText.trim()
        if (cleanedText.isEmpty()) return emptyList()

        val forms = listOf(
            CleanedForm(CLEANED, cleanedText),
            CleanedForm(NO_SPACES, SeparatorRemover.withoutSpaces(cleanedText)),
        )
        return listOf(
            Recognition(
                kind,
                original = capturedText.text,
                forms = forms.distinctBy { form -> form.text },
                isCertain = true,
                isSensitive = false,
            ),
        )
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String = when (option) {
        brackets -> "a (b)"
        quotes -> "\u201ca\u201d"
        lineBreaks -> "a\nb"
        else -> " a "
    }

    // Splitting stays quick on a long run of spaces, where one pattern for a break and its spaces does not.
    private fun joinLines(text: String): String =
        text.split(lineBreak).map { line -> line.trim() }.filter { line -> line.isNotEmpty() }.joinToString(" ")

    companion object {
        val KIND = ContentKind("plain-text")

        const val CLEANED = "cleaned"
        const val NO_SPACES = "no-spaces"

        const val KEEP = "keep"
        const val REMOVE = "remove"
        const val STRAIGHTEN = "straighten"
        const val JOIN = "join"
        val brackets = CleaningOption("plain-text-brackets", listOf(KEEP, REMOVE))
        val quotes = CleaningOption("plain-text-quotes", listOf(KEEP, STRAIGHTEN))
        val lineBreaks = CleaningOption("plain-text-line-breaks", listOf(KEEP, JOIN))

        // Only the marks go. What they hold may be content.
        private val bracket = Regex("[\\[\\](){}]")
        private val smartSingleQuote = Regex("[\\u2018-\\u201B]")
        private val smartDoubleQuote = Regex("[\\u201C-\\u201F]")
        private val lineBreak = Regex("[\\n\\r\\x0B\\f\\u0085\\u2028\\u2029]")
    }
}
