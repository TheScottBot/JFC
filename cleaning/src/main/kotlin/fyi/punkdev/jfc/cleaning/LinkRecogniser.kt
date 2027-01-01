package fyi.punkdev.jfc.cleaning

/** Takes the tracking out of links, and leaves the text around them or drops it. */
class LinkRecogniser(private val rules: TrackingRules = TrackingRules.bundled) : Recogniser {
    override val kind = KIND
    override val options = listOf(content)
    override val isAlwaysOn = true

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        val text = capturedText.text.trim()
        val links = linksIn(text)
        if (links.isEmpty()) return emptyList()
        val cleanedLinks = links.map { link -> rules.cleaned(link.value) }
        val isAlone = links.first().value == text

        val linksOnly = CleanedForm(LINK_ONLY, cleanedLinks.distinct().joinToString("\n"))
        val withText = if (isAlone) null else CleanedForm(WITH_TEXT, withTextAround(text, links, cleanedLinks, preferences))
        return listOf(
            Recognition(
                kind,
                original = capturedText.text,
                forms = listOfNotNull(withText, linksOnly)
                    .sortedByDescending { form -> form.identifier == preferences.choiceFor(content) },
                isCertain = true,
                isSensitive = false,
                hasOtherText = !isAlone,
            ),
        )
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String =
        "See https://example.com/?gclid=1"

    private fun linksIn(text: String): List<MatchResult> = link.findAll(text)
        .mapNotNull { match -> link.matchAt(text.take(match.range.first + withoutClosing(match.value).length), match.range.first) }
        .toList()

    /** Punctuation at the end belongs to the sentence, and so does a bracket that was not opened in the link. */
    private fun withoutClosing(written: String): String {
        val unopened = brackets.associateWith { (opening, closing) ->
            written.count { character -> character == closing } - written.count { character -> character == opening }
        }.toMutableMap()
        var end = written.length
        while (end > 0) {
            val last = written[end - 1]
            val bracket = brackets.find { (_, closing) -> closing == last }
            when {
                last in SENTENCE_MARKS -> end--
                bracket != null && unopened.getValue(bracket) > 0 -> {
                    unopened[bracket] = unopened.getValue(bracket) - 1
                    end--
                }
                else -> break
            }
        }
        return written.take(end)
    }

    /** The plain text settings apply to what is around the links, which are held out of their way. */
    private fun withTextAround(
        text: String,
        links: List<MatchResult>,
        cleanedLinks: List<String>,
        preferences: CleaningPreferences,
    ): String {
        var position = 0
        val marked = buildString {
            for (link in links) {
                append(text.substring(position, link.range.first).replace(LINK_MARK, "")).append(LINK_MARK)
                position = link.range.last + 1
            }
            append(text.substring(position).replace(LINK_MARK, ""))
        }
        val pieces = PlainTextRecogniser.cleaned(marked, preferences).split(LINK_MARK)
        return pieces.first() + cleanedLinks.zip(pieces.drop(1)) { link, piece -> link + piece }.joinToString("")
    }

    companion object {
        val KIND = ContentKind("link")

        const val WITH_TEXT = "with-text"
        const val LINK_ONLY = "link-only"

        val content = CleaningOption("link-content", listOf(WITH_TEXT, LINK_ONLY))

        // Unicode promises that this never stands for anything.
        private const val LINK_MARK = "\uFDD0"
        private const val SENTENCE_MARKS = ".,;:!?'\u2019\u2026"
        private val brackets = listOf('(' to ')', '[' to ']', '{' to '}')

        // No host name is longer than 253 characters.
        private val link = Regex(
            "(?<![\\p{L}\\p{N}])https?://[^\\s/?#<>\"\u201C\u201D]{1,253}(?![^\\s/?#<>\"\u201C\u201D])[^\\s<>\"\u201C\u201D]*",
            RegexOption.IGNORE_CASE,
        )
    }
}
