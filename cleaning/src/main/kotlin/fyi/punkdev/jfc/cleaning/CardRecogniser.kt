package fyi.punkdev.jfc.cleaning

import org.apache.commons.validator.routines.CreditCardValidator

/** The check digit comes from Commons Validator. This finds the digits and writes them out. */
class CardRecogniser : Recogniser {
    override val kind = KIND
    override val options = listOf(format)

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        val candidateText = capturedText.text.trim()
        if (aloneInAnyGroups.matches(candidateText) && isCard(candidateText)) {
            return listOf(recognitionOf(candidateText, preferences, isPart = false))
        }
        return cardsWithin(candidateText)
            .distinctBy(SeparatorRemover::digitsOnly)
            .map { written -> recognitionOf(written, preferences, isPart = true) }
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String = "4111 1111 1111 1111"

    private fun recognitionOf(written: String, preferences: CleaningPreferences, isPart: Boolean): Recognition {
        val digits = SeparatorRemover.digitsOnly(written)
        val forms = listOf(CleanedForm(DIGITS, digits), CleanedForm(GROUPS, GroupsOfFour.of(digits)))
        return Recognition(
            kind,
            original = written,
            forms = forms.sortedByDescending { form -> form.identifier == preferences.choiceFor(format) },
            isCertain = !isPart,
            isSensitive = true,
            disclosure = Disclosure.LAST_FOUR,
            isPart = isPart,
        )
    }

    private fun cardsWithin(text: String): List<String> = printedGroups.flatMap { pattern ->
        val cards = mutableListOf<String>()
        var match = pattern.find(text)
        while (match != null) {
            val card = cardFrom(match)
            if (card != null) cards += card
            // A group before the card can be mistaken for its first, so a failure moves on by one character only.
            val nextStart = if (card == null) match.range.first + 1 else match.range.first + card.length
            match = pattern.find(text, nextStart)
        }
        cards
    }

    /** The last short group may belong to the card, or be a security code or a date beside it. */
    private fun cardFrom(match: MatchResult): String? {
        val isGrouped = match.groupValues[1].isNotEmpty()
        val lastGroup = match.groups[2]
        val withoutLastGroup =
            if (isGrouped && lastGroup != null) match.value.dropLast(lastGroup.value.length) else null
        return listOfNotNull(match.value, withoutLastGroup).firstOrNull(::isCard)
    }

    private fun isCard(written: String): Boolean {
        val digits = SeparatorRemover.digitsOnly(written)
        // No card network uses a leading 0. Phone numbers dialled from abroad do, and one in ten passes the check.
        return !digits.startsWith("0") && validator.isValid(digits)
    }

    companion object {
        val KIND = ContentKind("card")

        const val DIGITS = "digits"
        const val GROUPS = "groups"

        val format = CleaningOption("card-format", listOf(DIGITS, GROUPS))

        private const val FEWEST_DIGITS = 13
        private const val MOST_DIGITS = 19

        // Any network, as its list of known ones leaves several out.
        private val validator = CreditCardValidator.genericCreditCardValidator(FEWEST_DIGITS, MOST_DIGITS)

        private val aloneInAnyGroups = Regex("[0-9](?:[ -]?[0-9]){${FEWEST_DIGITS - 1},${MOST_DIGITS - 1}}")

        // Among other text only the groups that cards are printed in count, or any run of digits would do.
        // The first group is the separator and the second is a last short group.
        private val printedGroups = listOf(
            Regex("(?<![0-9+])[0-9]{4}([ -]?)[0-9]{4}\\1[0-9]{4}\\1[0-9]{1,4}(\\1[0-9]{1,3})?(?![0-9])"),
            Regex("(?<![0-9+])[0-9]{4}([ -])[0-9]{6}\\1[0-9]{4,5}()(?![0-9])"),
        )
    }
}
