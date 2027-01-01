package fyi.punkdev.jfc.cleaning

/** Finds the code in a message that says it holds one. English only, as other languages risk more wrong matches. */
class OneTimeCodeRecogniser : Recogniser {
    override val kind = KIND
    override val options = listOf(content)

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        val message = messageFrom(capturedText)
        if (!codeWord.containsMatchIn(message)) return emptyList()
        val code = candidate.findAll(message)
            .map { match -> SeparatorRemover.lettersAndDigitsOnly(match.value) }
            .distinct()
            .take(2) // Two are enough to know that it is not one.
            .toList()
            .singleOrNull() ?: return emptyList()
        // Anything else would be lost, so an article that mentions a code and a year has to be asked about.
        val isCertain = message.length <= LONGEST_MESSAGE && !year.matches(code)
        // A screen is full of other text, and asking about each guess would get in the way.
        if (capturedText.isExcerpt && !isCertain) return emptyList()
        val forms = listOf(CleanedForm(CODE, code), CleanedForm(MESSAGE, message))
        return listOf(
            Recognition(
                kind,
                original = message,
                forms = forms.sortedByDescending { form -> form.identifier == preferences.choiceFor(content) },
                isCertain = isCertain,
                isSensitive = true,
            ),
        )
    }

    /** An email often has its code in bold, which makes the code a text of its own on the screen. */
    private fun messageFrom(capturedText: NormalisedText): String {
        val text = capturedText.text.trim()
        val precedingText = capturedText.precedingText ?: return text
        return if (candidate.matches(text)) "${precedingText.trim()} $text" else text
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String = "Your code is 123456"

    companion object {
        val KIND = ContentKind("one-time-code")

        const val CODE = "code"
        const val MESSAGE = "message"

        val content = CleaningOption("one-time-code-content", listOf(CODE, MESSAGE))

        // About three text messages joined together.
        private const val LONGEST_MESSAGE = 500

        private val codeWord = Regex(
            "\\b(?:otp|passcode|pin|one[- ]time password|" +
                "(?<!\\b(?:sort|area|post|postal|zip|country|dialling|promo|promotional|discount|voucher|coupon|gift|" +
                "offer|referral|error|status|product|bar|qr|source|colour|dress) )code)\\b",
            RegexOption.IGNORE_CASE,
        )

        /**
         * Four to ten capitals and digits with at least one digit, which is what Android itself looks for, or two
         * groups of three digits. Prices, dates, links, phone numbers, network addresses and the end of a card
         * number are passed over.
         */
        private val candidate = Regex(
            "(?<![\\p{L}\\p{N}\\u00A3$\\u20AC.,/@+_=?&%])(?<![0-9][ -])(?<!:[0-9A-Fa-f]{1,4}:)(?<!(?i:ending|ending in|ending with) )" +
                "(?:[0-9]{3}[ -][0-9]{3}|(?=[A-Z]{0,9}[0-9])[A-Z0-9]{4,10})" +
                "(?![\\p{L}\\p{N}/@_=%])(?![.,][0-9a-z])(?![ -][0-9])(?!:[0-9A-Fa-f])",
        )

        private val year = Regex("(?:19|20)[0-9]{2}")
    }
}
