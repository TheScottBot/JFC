package fyi.punkdev.jfc.cleaning

import java.net.URLDecoder
import org.apache.commons.validator.routines.EmailValidator

/** What counts as an address comes from Commons Validator. This takes off what is wrapped around it. */
class EmailRecogniser : Recogniser {
    override val kind = KIND
    override val options = listOf(content)

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        val candidateText = capturedText.text.trim()
        if (isAddress(candidateText)) return listOf(recognitionOf(candidateText, candidateText, "", preferences))

        val link = mailLink.matchEntire(candidateText)
        if (link != null) {
            val address = decoded(link.groupValues[1])?.takeIf(::isAddress) ?: return emptyList()
            return listOf(recognitionOf(candidateText, address, "", preferences))
        }

        val address = addressesWithin(candidateText).singleOrNull() ?: return emptyList()
        val name = candidateText.removeSuffix("<$address>").trim().removeSurrounding("\"")
        val isNamed = candidateText.endsWith("<$address>") && name.none { character -> character in NOT_IN_A_NAME }
        return listOf(
            if (isNamed) recognitionOf(candidateText, address, name, preferences)
            else recognitionOf(address, address, "", preferences).copy(isCertain = false, isPart = true),
        )
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String =
        "Person <person@example.com>"

    private fun recognitionOf(written: String, address: String, name: String, preferences: CleaningPreferences): Recognition {
        val namedForm = if (name.isEmpty()) null else CleanedForm(WITH_NAME, "$name <$address>")
        return Recognition(
            kind,
            original = written,
            forms = listOfNotNull(CleanedForm(ADDRESS, address), namedForm)
                .sortedByDescending { form -> form.identifier == preferences.choiceFor(content) },
            isCertain = true,
            isSensitive = false,
        )
    }

    private fun addressesWithin(text: String): List<String> =
        text.split(notInAnAddress)
            .filter { piece -> '@' in piece }
            .map { piece -> piece.trim('.', '\'', '!', '?') }
            .filter(::isAddress)
            .distinctBy { address -> address.lowercase() }

    /** A slash is allowed before the at sign, but in practice it means a link. */
    private fun isAddress(text: String): Boolean =
        text.length <= LONGEST_ADDRESS && '/' !in text && validator.isValid(text)

    /** In a link a plus stands for itself, where the decoder would make it a space. */
    private fun decoded(address: String): String? = try {
        URLDecoder.decode(address.replace("+", "%2B"), "UTF-8")
    } catch (_: IllegalArgumentException) {
        null
    }

    companion object {
        val KIND = ContentKind("email")

        const val ADDRESS = "address"
        const val WITH_NAME = "with-name"

        val content = CleaningOption("email-content", listOf(ADDRESS, WITH_NAME))

        // The most that mail servers accept, from RFC 5321.
        private const val LONGEST_ADDRESS = 254
        private const val NOT_IN_A_NAME = "<>@\n\r"

        private val validator = EmailValidator.getInstance()
        private val mailLink = Regex("mailto:([^?\\s]*)(?:\\?\\S*)?", RegexOption.IGNORE_CASE)
        private val notInAnAddress = Regex("[\\s<>()\\[\\],;:\"]+")
    }
}
