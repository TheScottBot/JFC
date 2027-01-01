package fyi.punkdev.jfc.cleaning

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class OptionExamplesTest {
    private val cleaner = TextCleaner.withEveryKind()

    private fun example(option: CleaningOption, choice: String, region: String? = "GB", vararg chosen: Pair<CleaningOption, String>) =
        OptionExamples(cleaner).exampleOf(option, choice, CleaningPreferences(region, mapOf(*chosen)))

    @Test
    fun `the phone format is shown on a home number`() {
        assertEquals("01212345678", example(PhoneNumberRecogniser.format, "0").after)
        assertEquals("00441212345678", example(PhoneNumberRecogniser.format, "00").after)
        assertEquals("+12015550123", example(PhoneNumberRecogniser.format, "+", region = "US").after)
        assertEquals("2015550123", example(PhoneNumberRecogniser.format, "0", region = "US").after)
    }

    @Test
    fun `the foreign format is shown on a number that is foreign at home`() {
        for (region in listOf("GB", "US", null)) {
            val plus = example(PhoneNumberRecogniser.foreignFormat, "+", region).after
            assertEquals("+", plus.take(1), "from $region")
            assertEquals("00" + plus.drop(1), example(PhoneNumberRecogniser.foreignFormat, "00", region).after)
        }
    }

    @Test
    fun `the home country is shown on a number of that country`() {
        assertEquals("01212345678", example(PhoneNumberRecogniser.homeCountry, "GB", region = "US").after)
        assertEquals("2015550123", example(PhoneNumberRecogniser.homeCountry, "US").after)
    }

    @Test
    fun `handling shows copying, asking and leaving alone`() {
        val handling = KindHandling.optionFor(PhoneNumberRecogniser.KIND)
        assertEquals(OptionExample("0121 234 5678", "01212345678", isAsked = false), example(handling, "automatic"))
        assertEquals(OptionExample("0121 234 5678", "01212345678", isAsked = true), example(handling, "ask-first"))
        assertEquals(OptionExample("0121 234 5678", "0121 234 5678", isAsked = false), example(handling, "leave-alone"))
    }

    @Test
    fun `an example shows its own option even when the kind is left alone`() {
        val leftAlone = KindHandling.optionFor(PhoneNumberRecogniser.KIND) to "leave-alone"
        assertEquals("+441212345678", example(PhoneNumberRecogniser.format, "+", "GB", leftAlone).after)
    }

    @Test
    fun `a place is shown writing a price its own way`() {
        assertEquals("1234,50", example(PriceRecogniser.locale, "de-DE").after)
        assertEquals("1234.50", example(PriceRecogniser.locale, "en-IE").after)
    }

    @Test
    fun `every choice of every option changes its example`() {
        for (recogniser in cleaner.everyRecogniser) {
            for (option in recogniser.options.filter { option -> option.choices.size < 10 }) {
                // Matching the locale always gives what one of the two fixed marks gives.
                val choices = option.choices - PriceRecogniser.MATCH_LOCALE
                val examples = choices.map { choice -> example(option, choice) }
                assertEquals(examples.distinct(), examples, option.identifier)
                for (example in examples) assertNotEquals("", example.after)
            }
        }
    }
}
