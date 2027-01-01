package fyi.punkdev.jfc.cleaning

import fyi.punkdev.jfc.cleaning.IbanRecogniser.Companion.GROUPS
import fyi.punkdev.jfc.cleaning.IbanRecogniser.Companion.format
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/** The numbers are the published examples for each country. */
class IbanRecogniserTest {
    private val recogniser = IbanRecogniser()
    private val british = Expected("GB82WEST12345698765432", "GB82 WEST 1234 5698 7654 32")

    @TestFactory
    fun `an IBAN on its own is cleaned, however it is written`() = testsFor(
        recogniser,
        isSensitive = true,
        listOf("GB82 WEST 1234 5698 7654 32", "GB82WEST12345698765432", "gb82 west 1234 5698 7654 32", "GB82-WEST-1234-5698-7654-32")
            .map { written -> RecogniserCase(written, written, listOf(british)) } +
            listOf(
                RecogniserCase("Norway, the shortest", "NO93 8601 1117 947", listOf(Expected("NO9386011117947", "NO93 8601 1117 947"))),
                RecogniserCase(
                    "Malta, among the longest",
                    "MT84MALT011000012345MTLCAST001S",
                    listOf(Expected("MT84MALT011000012345MTLCAST001S", "MT84 MALT 0110 0001 2345 MTLC AST0 01S")),
                ),
                RecogniserCase(
                    "groups as the default",
                    "GB82WEST12345698765432",
                    listOf(Expected("GB82 WEST 1234 5698 7654 32", "GB82WEST12345698765432")),
                    mapOf(format to GROUPS),
                ),
            ),
    )

    @TestFactory
    fun `an IBAN among other text is not certain`() = testsFor(
        recogniser,
        isSensitive = true,
        listOf(
            "IBAN: GB82 WEST 1234 5698 7654 32",
            "GB82 WEST 1234 5698 7654 32 please",
            "Pay GB82WEST12345698765432. Then GB82 WEST 1234 5698 7654 32.",
        ).map { written -> RecogniserCase(written, written, listOf(british.butUncertain())) },
    )

    @TestFactory
    fun `what is not an IBAN is left alone`() = testsFor(
        recogniser,
        isSensitive = true,
        mapOf(
            "a failed checksum" to "GB83 WEST 1234 5698 7654 32",
            "one character short" to "GB82 WEST 1234 5698 7654 3",
            "one character long" to "GB82 WEST 1234 5698 7654 321",
            "no such country" to "ZZ82 WEST 1234 5698 7654 32",
            "inside a longer word" to "XGB82WEST12345698765432",
            "nothing" to "",
        ).map { (name, written) -> RecogniserCase(name, written, emptyList()) },
    )

    @Test
    fun `only the last four characters may be shown`() {
        val recognition = recogniser.recognise(checkNotNull(NormalisedText.from("GB82WEST12345698765432")), CleaningPreferences("GB"))
        assertEquals(Disclosure.LAST_FOUR, recognition.single().disclosure)
    }
}
