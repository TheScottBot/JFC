package fyi.punkdev.jfc.cleaning

import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class PriceRecogniserTest {
    private val recogniser = PriceRecogniser()
    private val german = mapOf(PriceRecogniser.locale to "de-DE")
    private val irish = mapOf(PriceRecogniser.locale to "en-IE")
    private val british = mapOf(PriceRecogniser.locale to "en-GB")

    private fun nothing(name: String, captured: String) = RecogniserCase(name, captured, emptyList(), british)

    private fun case(name: String, captured: String, choices: Map<CleaningOption, String>, vararg texts: String) =
        RecogniserCase(name, captured, listOf(Expected(*texts)), choices)

    private fun asked(name: String, captured: String, choices: Map<CleaningOption, String>, vararg readings: List<String>) =
        RecogniserCase(name, captured, readings.map { texts -> Expected(texts, isCertain = false) }, choices)

    @TestFactory
    fun prices(): List<DynamicTest> = testsFor(
        recogniser,
        isSensitive = false,
        listOf(
            case("pounds", "£1,234.50", british, "1234.50", "1234,50", "£1234.50", "£1234,50"),
            case("pounds in Germany", "£1,234.50", german, "1234,50", "1234.50", "£1234,50", "£1234.50"),
            case("euros", "1.234,50 €", irish, "1234.50", "1234,50", "1234.50 €", "1234,50 €"),
            case("euros in Germany", "1.234,50 €", german, "1234,50", "1234.50", "1234,50 €", "1234.50 €"),
            case("no thousands", "10,50 €", british, "10.50", "10,50", "10.50 €", "10,50 €"),
            case("no thousands in Germany", "10,50 €", german, "10,50", "10.50", "10,50 €", "10.50 €"),
            asked(
                "one mark and three digits",
                "1.234 €",
                irish,
                listOf("1234", "1234 €"),
                listOf("1.234", "1,234", "1.234 €", "1,234 €"),
            ),
            case("one mark and three digits in Germany", "1.234 €", german, "1234", "1234 €"),
            case("the other mark and three digits", "£1,234", british, "1234", "£1234"),
            case("a whole number", "£5", british, "5", "£5"),
            case("always a comma", "£1.50", british + (PriceRecogniser.decimalMark to PriceRecogniser.COMMA), "1,50", "1.50", "£1,50", "£1.50"),
            case("always a full stop", "1,50 €", german + (PriceRecogniser.decimalMark to PriceRecogniser.STOP), "1.50", "1,50", "1.50 €", "1,50 €"),
            case("with the symbol", "£1.50", british + (PriceRecogniser.symbol to PriceRecogniser.KEEP), "£1.50", "£1,50", "1.50", "1,50"),
            case("millions", "£1,234,567.89", british, "1234567.89", "1234567,89", "£1234567.89", "£1234567,89"),
            case("millions with no pence", "1.234.567 €", british, "1234567", "1234567 €"),
            case("Indian groups", "₹12,34,567.50", british, "1234567.50", "1234567,50", "₹1234567.50", "₹1234567,50"),
            case("spaces for thousands", "1 234,50 €", british, "1234.50", "1234,50", "1234.50 €", "1234,50 €"),
            case("narrow spaces for thousands", "1\u202F234\u202F567\u00A0€", british, "1234567", "1234567 €"),
            case("apostrophes for thousands", "CHF 1’234.50", british, "1234.50", "1234,50", "CHF 1234.50", "CHF 1234,50"),
            case("yen", "¥1,234", british, "1234", "¥1234"),
            asked("yen with decimals", "¥12.50", british, listOf("12.50", "12,50", "¥12.50", "¥12,50")),
            case("three decimal places", "KWD 1.234", british, "1.234", "1,234", "KWD 1.234", "KWD 1,234"),
            asked(
                "three decimal places in Germany",
                "KWD 1.234",
                german,
                listOf("1234", "KWD 1234"),
                listOf("1,234", "1.234", "KWD 1,234", "KWD 1.234"),
            ),
            asked("more places than the currency has", "£1.2345", british, listOf("1.2345", "1,2345", "£1.2345", "£1,2345")),
            asked("nothing before the mark", "0,999 €", british, listOf("0.999", "0,999", "0.999 €", "0,999 €")),
            case("a letter before the symbol", "US$10.50", british, "10.50", "10,50", "US$10.50", "US$10,50"),
            case("a code after", "10.50 EUR", british, "10.50", "10,50", "10.50 EUR", "10,50 EUR"),
            case("the currency of the place, in letters", "1.234,50 kr", mapOf(PriceRecogniser.locale to "nb-NO"), "1234,50", "1234.50", "1234,50 kr", "1234.50 kr"),
            case("a dash for no cents", "12,- €", german, "12", "12 €"),
            case("a minus sign", "\u2212£5.25", british, "-5.25", "-5,25", "-£5.25", "-£5,25"),
            case("a minus sign after the symbol", "£-5", british, "-5", "-£5"),
            asked("a code and a whole number can be words", "TOP 10", british, listOf("10", "TOP 10")),
            asked("among other text", "Only £10.50 each", british, listOf("10.50", "10,50", "£10.50", "£10,50")),
            nothing("words among other text", "See the TOP 10"),
            nothing("two amounts", "Was £10, now £8"),
            nothing("no currency", "1,234.50"),
            nothing("letters that are no currency", "ABC 10.50"),
            nothing("a short form", "£5m"),
            nothing("groups that do not fit", "£1,23.4,5"),
            nothing("a currency alone", "£"),
        ),
    )

    @Test
    fun `the phone's own way of writing numbers is the default`() {
        val price = checkNotNull(NormalisedText.from("£1,234.50"))
        val results = listOf(Locale.UK, Locale.GERMANY, Locale.forLanguageTag("ga-IE"), Locale.forLanguageTag("ar-EG")).map { phoneLocale ->
            recogniser.recognise(price, CleaningPreferences("GB", phoneLocale = phoneLocale)).single().forms.first().text
        }
        assertEquals(listOf("1234.50", "1234,50", "1234.50", "1234.50"), results)
    }
}
