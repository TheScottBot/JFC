package fyi.punkdev.jfc.cleaning

import fyi.punkdev.jfc.cleaning.CardRecogniser.Companion.GROUPS
import fyi.punkdev.jfc.cleaning.CardRecogniser.Companion.format
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/** The numbers are the ones card networks publish for testing, or made up with a correct check digit. */
class CardRecogniserTest {
    private val recogniser = CardRecogniser()
    private val visa = Expected("4111111111111111", "4111 1111 1111 1111")

    @TestFactory
    fun `a card number on its own is cleaned, however it is grouped`() = testsFor(
        recogniser,
        isSensitive = true,
        listOf("4111 1111 1111 1111", "4111111111111111", " 4111-1111-1111-1111\n", "4111\u00a01111 1111 1111")
            .map { written -> RecogniserCase(written, written, listOf(visa)) } +
            listOf(
                RecogniserCase("15 digits", "3782 822463 10005", listOf(Expected("378282246310005", "3782 8224 6310 005"))),
                RecogniserCase("13 digits, the fewest", "4222222222222", listOf(Expected("4222222222222", "4222 2222 2222 2"))),
                RecogniserCase(
                    "19 digits, the most",
                    "4000 0000 0000 0000 006",
                    listOf(Expected("4000000000000000006", "4000 0000 0000 0000 006")),
                ),
                RecogniserCase(
                    "groups as the default",
                    "4111111111111111",
                    listOf(Expected("4111 1111 1111 1111", "4111111111111111")),
                    mapOf(format to GROUPS),
                ),
            ),
    )

    @TestFactory
    fun `a card number among other text is not certain`() = testsFor(
        recogniser,
        isSensitive = true,
        listOf(
            "Card: 4111 1111 1111 1111",
            "4111 1111 1111 1111 12/27",
            "4111 1111 1111 1111 123",
            "Pay with 4111111111111111, please",
            "4111111111111111 and again 4111 1111 1111 1111",
        ).map { written -> RecogniserCase(written, written, listOf(visa.butUncertain())) },
    )

    @TestFactory
    fun `what is not a card number is left alone`() = testsFor(
        recogniser,
        isSensitive = true,
        mapOf(
            "a failed checksum" to "4111 1111 1111 1112",
            "12 digits" to "400000000002",
            "20 digits" to "40000000000000000002",
            "a phone number with 00, which no card starts with" to "00447400123454",
            "a phone number with a plus" to "+4111111111111111",
            "a longer number with a card inside" to "9941111111111111119",
            "nothing" to "",
        ).map { (name, written) -> RecogniserCase(name, written, emptyList()) },
    )

    @Test
    fun `only the last four digits may be shown`() {
        val recognition = recogniser.recognise(checkNotNull(NormalisedText.from("4111 1111 1111 1111")), CleaningPreferences("GB"))
        assertEquals(Disclosure.LAST_FOUR, recognition.single().disclosure)
    }
}
