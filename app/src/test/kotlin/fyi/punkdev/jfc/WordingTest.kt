package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.CleaningPreferences
import fyi.punkdev.jfc.cleaning.ClipboardText
import fyi.punkdev.jfc.cleaning.PhoneNumberRecogniser
import fyi.punkdev.jfc.cleaning.PriceRecogniser
import fyi.punkdev.jfc.cleaning.TextCleaner
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Every identifier a person can see has proper wording. */
class WordingTest {
    private val cleaner = TextCleaner.withEveryKind()
    private val stringNames = Regex("<string name=\"([a-z0-9_]+)\"")
        .findAll(File("src/main/res/values/strings.xml").readText())
        .map { match -> match.groupValues[1] }.toSet()

    private fun assertWorded(names: List<String>) = assertTrue(names.any { name -> name in stringNames }, "$names")

    @Test
    fun `every section, option and choice is worded`() {
        for (section in SettingsLayout.sectionsFor(cleaner.everyRecogniser).ifEmpty { error("no sections") }) {
            assertWorded(WordingNames.forSection(section.identifier))
            for (option in section.options) {
                assertWorded(WordingNames.forOption(option.identifier))
                // Countries and languages are named by Android, in the phone's own language.
                val choices = option.choices.filter { choice -> !choice.matches(Regex("([a-z]{2,3}-)?([A-Z]{2}|\\d{3})")) }
                for (choice in choices) assertWorded(WordingNames.forChoice(option.identifier, choice))
            }
        }
    }

    @Test
    fun `every form of every kind is worded`() {
        val recognitions = listOf("07400 123456", " two words ").flatMap { text ->
            cleaner.clean(ClipboardText(text), CleaningPreferences("GB")).recognitions
        }
        assertEquals(2, recognitions.size)
        for (recognition in recognitions) {
            for (form in recognition.forms) assertWorded(WordingNames.forForm(recognition.kind.identifier, form.identifier))
        }
    }

    @Test
    fun `every form of the later kinds is worded`() {
        val samples = listOf(
            "4111 1111 1111 1111",
            "GB82 WEST 1234 5698 7654 32",
            "12-34-56",
            "Your code is 123456",
            "Person <person@example.com>",
            "See https://example.com/",
        )
        val recognitions = samples.map { text ->
            cleaner.clean(ClipboardText(text), CleaningPreferences("GB")).recognitions.single()
        }
        assertEquals(samples.size, recognitions.distinctBy { recognition -> recognition.kind }.size)
        for (recognition in recognitions) {
            assertEquals(2, recognition.forms.size)
            for (form in recognition.forms) assertWorded(WordingNames.forForm(recognition.kind.identifier, form.identifier))
        }
    }

    @Test
    fun `every form of a price is worded`() {
        val forms = listOf("£1,234.50", "£5").flatMap { text ->
            cleaner.clean(ClipboardText(text), CleaningPreferences("GB")).recognitions.single().forms
        }
        assertEquals(6, forms.size)
        for (form in forms) assertWorded(WordingNames.forForm(PriceRecogniser.KIND.identifier, form.identifier))
    }

    @Test
    fun `names are ones Android accepts`() {
        val names = WordingNames.forChoice(PhoneNumberRecogniser.format.identifier, PhoneNumberRecogniser.PLUS)
        assertEquals(listOf("choice_phone_number_format_plus", "choice_plus"), names)
    }

    @Test
    fun `an identifier with no wording is still readable`() {
        assertEquals("Invented colour", WordingNames.fallbackFor("invented-colour"))
    }
}
