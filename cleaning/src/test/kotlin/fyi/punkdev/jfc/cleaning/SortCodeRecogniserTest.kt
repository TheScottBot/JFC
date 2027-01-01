package fyi.punkdev.jfc.cleaning

import fyi.punkdev.jfc.cleaning.SortCodeRecogniser.Companion.HYPHENS
import fyi.punkdev.jfc.cleaning.SortCodeRecogniser.Companion.format
import org.junit.jupiter.api.TestFactory

class SortCodeRecogniserTest {
    private val recogniser = SortCodeRecogniser()
    private val sortCode = Expected("123456", "12-34-56")

    @TestFactory
    fun `three pairs that cannot be a date are a sort code`() = testsFor(
        recogniser,
        isSensitive = true,
        listOf("12-34-56", "12 34 56", " 12-34-56\n").map { written -> RecogniserCase(written, written, listOf(sortCode)) } +
            RecogniserCase("hyphens as the default", "12 34 56", listOf(Expected("12-34-56", "123456")), mapOf(format to HYPHENS)) +
            listOf("30-02-31" to "300231", "31-04-31" to "310431", "00-12-34" to "001234").map { (written, digits) ->
                RecogniserCase("no month has that day: $written", written, listOf(Expected(digits, written)))
            },
    )

    @TestFactory
    fun `one that could be a date is not certain`() = testsFor(
        recogniser,
        isSensitive = true,
        mapOf("day first" to "20-12-25", "month first" to "12-25-40", "year first" to "40-12-25", "a leap day" to "29-02-28")
            .map { (name, written) ->
                RecogniserCase(name, written, listOf(Expected(written.replace("-", ""), written).butUncertain()))
            },
    )

    @TestFactory
    fun `one among other text is not certain`() = testsFor(
        recogniser,
        isSensitive = true,
        listOf("Sort code: 12-34-56", "Sort code 12-34-56 Account 12345678", "12-34-56 12345678", "12-34-56, or 12 34 56").map { written ->
            RecogniserCase(written, written, listOf(sortCode.butUncertain()))
        },
    )

    @TestFactory
    fun `what is not a sort code is left alone`() = testsFor(
        recogniser,
        isSensitive = true,
        mapOf(
            "no pairs" to "123456",
            "mixed separators" to "12-34 56",
            "four pairs" to "12-34-56-78",
            "a French phone number" to "01 23 45 67 89",
            "a date in a sentence" to "We met on 20-12-25 at noon",
            "part of a longer number" to "112-34-567",
            "nothing" to "",
        ).map { (name, written) -> RecogniserCase(name, written, emptyList()) },
    )
}
