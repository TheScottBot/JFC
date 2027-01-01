package fyi.punkdev.jfc.cleaning

import org.apache.commons.validator.routines.IBANValidator

/** Countries, lengths and check digits come from Commons Validator. */
class IbanRecogniser : Recogniser {
    override val kind = KIND
    override val options = listOf(format)

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        val candidateText = capturedText.text.trim()
        return start.findAll(candidateText)
            .mapNotNull { match -> ibanFrom(candidateText, match.range.first) }
            .distinctBy(::compact)
            .map { written ->
                val isPart = written != candidateText
                val iban = compact(written)
                val forms = listOf(CleanedForm(NO_SPACES, iban), CleanedForm(GROUPS, GroupsOfFour.of(iban)))
                Recognition(
                    kind,
                    original = written,
                    forms = forms.sortedByDescending { form -> form.identifier == preferences.choiceFor(format) },
                    isCertain = !isPart,
                    isSensitive = true,
                    disclosure = Disclosure.LAST_FOUR,
                    isPart = isPart,
                )
            }
            .toList()
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String =
        "GB82 WEST 1234 5698 7654 32"

    /** Reads as many characters as the country uses, because the words after an IBAN look like more of it. */
    private fun ibanFrom(text: String, startIndex: Int): String? {
        val country = text.substring(startIndex, startIndex + COUNTRY_LENGTH).uppercase()
        val length = validator.getValidator(country)?.ibanLength ?: return null
        var characterCount = 0
        var index = startIndex
        while (index < text.length && characterCount < length) {
            val isSeparator = text[index] == ' ' || text[index] == '-'
            if (isSeparator && text[index - 1].isAsciiLetterOrDigit()) index++
            if (index == text.length || !text[index].isAsciiLetterOrDigit()) return null
            characterCount++
            index++
        }
        val isCutShort = index < text.length && text[index].isLetterOrDigit()
        val written = text.substring(startIndex, index)
        return written.takeIf { !isCutShort && validator.isValid(compact(written)) }
    }

    private fun compact(written: String): String = SeparatorRemover.lettersAndDigitsOnly(written).uppercase()

    private fun Char.isAsciiLetterOrDigit(): Boolean = this in '0'..'9' || this in 'A'..'Z' || this in 'a'..'z'

    companion object {
        val KIND = ContentKind("iban")

        const val NO_SPACES = "no-spaces"
        const val GROUPS = "groups"

        val format = CleaningOption("iban-format", listOf(NO_SPACES, GROUPS))

        private const val COUNTRY_LENGTH = 2
        private val validator = IBANValidator.getInstance()
        private val start = Regex("(?<![\\p{L}\\p{N}])[A-Za-z]{2}[0-9]{2}")
    }
}
