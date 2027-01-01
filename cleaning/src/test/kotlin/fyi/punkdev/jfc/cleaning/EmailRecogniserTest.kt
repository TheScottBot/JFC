package fyi.punkdev.jfc.cleaning

import fyi.punkdev.jfc.cleaning.EmailRecogniser.Companion.WITH_NAME
import fyi.punkdev.jfc.cleaning.EmailRecogniser.Companion.content
import org.junit.jupiter.api.TestFactory

class EmailRecogniserTest {
    private val recogniser = EmailRecogniser()
    private val address = Expected("person@example.com")
    private val addressAndName = Expected("person@example.com", "Invented Person <person@example.com>")

    @TestFactory
    fun `one address is cleaned`() = testsFor(
        recogniser,
        isSensitive = false,
        listOf(
            "person@example.com", " person@example.com\n", "mailto:person@example.com", "MAILTO:person@example.com",
            "mailto:person@example.com?subject=Hello%20there", "<person@example.com>",
        ).map { written -> RecogniserCase(written, written, listOf(address)) } +
            listOf("Invented Person <person@example.com>", "\"Invented Person\" <person@example.com>").map { written ->
                RecogniserCase(written, written, listOf(addressAndName))
            } +
            listOf(
                RecogniserCase(
                    "the name kept by default",
                    "Invented Person <person@example.com>",
                    listOf(Expected("Invented Person <person@example.com>", "person@example.com")),
                    mapOf(content to WITH_NAME),
                ),
                RecogniserCase("no name to keep", "person@example.com", listOf(address), mapOf(content to WITH_NAME)),
                RecogniserCase("a tag", "person+tag@example.co.uk", listOf(Expected("person+tag@example.co.uk"))),
                RecogniserCase("a tag in a link", "mailto:person+tag@example.com", listOf(Expected("person+tag@example.com"))),
                RecogniserCase("an escape in a link", "mailto:person%2Btag@example.com", listOf(Expected("person+tag@example.com"))),
            ),
    )

    @TestFactory
    fun `an address among other text is not certain`() = testsFor(
        recogniser,
        isSensitive = false,
        listOf(
            "Write to person@example.com.",
            "Email: person@example.com",
            "person@example.com (or person@example.com)",
        ).map { written -> RecogniserCase(written, written, listOf(address.butUncertain())) },
    )

    @TestFactory
    fun `what is not one address is left alone`() = testsFor(
        recogniser,
        isSensitive = false,
        mapOf(
            "two addresses" to "person@example.com, someone@example.com",
            "no such top level" to "person@example.invalid",
            "no dot" to "person@example",
            "a link with an at sign" to "https://example.com/@person.name",
            "a broken escape" to "mailto:person%ZZ@example.com",
            "a handle" to "@person",
            "nothing" to "",
        ).map { (name, written) -> RecogniserCase(name, written, emptyList()) },
    )
}
