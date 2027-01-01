package fyi.punkdev.jfc.cleaning

import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory

class LinkRecogniserTest {
    private val recogniser = LinkRecogniser()
    private val linkOnly = mapOf(LinkRecogniser.content to LinkRecogniser.LINK_ONLY)

    private fun nothing(name: String, captured: String) = RecogniserCase(name, captured, emptyList())

    private fun case(name: String, captured: String, vararg texts: String, choices: Map<CleaningOption, String> = emptyMap()) =
        RecogniserCase(name, captured, listOf(Expected(*texts)), choices)

    @TestFactory
    fun links(): List<DynamicTest> = testsFor(
        recogniser,
        isSensitive = false,
        listOf(
            case("a link alone", " https://example.com/?utm_source=x ", "https://example.com/"),
            case("a clean link", "http://example.com/a", "http://example.com/a"),
            case("text around it", "See https://example.com/?fbclid=x now", "See https://example.com/ now", "https://example.com/"),
            case(
                "link only",
                "See https://example.com/?fbclid=x now",
                "https://example.com/",
                "See https://example.com/ now",
                choices = linkOnly,
            ),
            case("a full stop after it", "See https://example.com/?gclid=x.", "See https://example.com/.", "https://example.com/"),
            case("brackets around it", "(https://example.com/a)", "(https://example.com/a)", "https://example.com/a"),
            case("brackets in it", "https://example.com/a_(b)", "https://example.com/a_(b)"),
            case(
                "several links",
                "https://example.com/?gclid=x and https://example.org/?gclid=y",
                "https://example.com/ and https://example.org/",
                "https://example.com/\nhttps://example.org/",
            ),
            case(
                "one link twice",
                "https://example.com/ or https://example.com/?gclid=x",
                "https://example.com/ or https://example.com/",
                "https://example.com/",
            ),
            case(
                "the text around it follows the plain text settings, and the link does not",
                "(\u201cA\u201d)\nhttps://example.com/(b)\nhttps://example.org/",
                "\"A\" https://example.com/(b) https://example.org/",
                "https://example.com/(b)\nhttps://example.org/",
                choices = mapOf(
                    PlainTextRecogniser.brackets to PlainTextRecogniser.REMOVE,
                    PlainTextRecogniser.quotes to PlainTextRecogniser.STRAIGHTEN,
                    PlainTextRecogniser.lineBreaks to PlainTextRecogniser.JOIN,
                ),
            ),
            nothing("no scheme", "www.example.com"),
            nothing("another scheme", "ftp://example.com"),
            nothing("a scheme alone", "https://"),
            nothing("no host", "https:///a"),
            nothing("a host longer than any can be", "https://${"a.".repeat(127)}com/"),
            nothing("a scheme inside a word", "xhttps://example.com"),
        ),
    )
}
