package fyi.punkdev.jfc.cleaning

import kotlin.system.measureTimeMillis
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The kinds together, where one text can look like several. */
class EveryKindTest {
    private val cleaner = TextCleaner.withEveryKind()

    private fun clean(text: String, region: String = "GB") = cleaner.clean(ClipboardText(text), CleaningPreferences(region))

    private fun assertApplies(kind: ContentKind, result: String, text: String) {
        val outcome = clean(text)
        assertTrue(outcome is CleaningOutcome.Apply, "$text gives $outcome")
        assertEquals(kind to result, outcome.recognitions.single().let { found -> found.kind to found.forms.first().text })
    }

    @Test
    fun `a certain match of the whole text explains what is found inside it`() {
        // The digits of this IBAN hold a correct card number, and the address and the message hold a phone number.
        assertApplies(IbanRecogniser.KIND, "DE51411111111111111116", "DE51 4111 1111 1111 1111 16")
        assertApplies(EmailRecogniser.KIND, "07400123456@example.com", "mailto:07400123456@example.com")
        assertApplies(OneTimeCodeRecogniser.KIND, "123456", "Your code is 123456. Call 0121 234 5678")
    }

    @Test
    fun `each kind is cleaned at once when nothing else fits`() {
        assertApplies(CardRecogniser.KIND, "4111111111111111", "4111 1111 1111 1111")
        assertApplies(SortCodeRecogniser.KIND, "123456", "12-34-56")
        assertApplies(PhoneNumberRecogniser.KIND, "07400123456", "0044 7400 123456")
    }

    @Test
    fun `a number that is both a card and a phone number causes a question`() {
        // From Russia, 810 dials abroad, so these digits are also a British mobile number.
        val outcome = clean(BOTH_CARD_AND_PHONE, region = "RU")
        assertTrue(outcome is CleaningOutcome.Ask)
        assertEquals(
            listOf(CardRecogniser.KIND, PhoneNumberRecogniser.KIND),
            outcome.recognitions.map { recognition -> recognition.kind },
        )
    }

    @Test
    fun `a text offered whole is as sensitive as what is inside it, and hidden where that is`() {
        val recognitions = clean("My card is 4111 1111 1111 1111").recognitions
        val whole = recognitions.single { recognition -> recognition.kind == PlainTextRecogniser.KIND }
        assertEquals(true to Disclosure.HIDDEN, whole.isSensitive to whole.disclosure)
    }

    @Test
    fun `a message is as guarded as a card number inside it`() {
        val certainMessage = "Your code is 123456. It is for card 4111-1111-1111-1111"
        for (text in listOf(certainMessage, certainMessage.replace("123456", "2019"))) {
            val message = clean(text).recognitions.single { found -> found.kind == OneTimeCodeRecogniser.KIND }
            assertEquals(Disclosure.HIDDEN, message.disclosure, text)
        }
    }

    @Test
    fun `an IBAN shows its last four characters, whatever its digits look like`() {
        assertEquals(Disclosure.LAST_FOUR, clean("DE51 4111 1111 1111 1111 16").recognitions.single().disclosure)
    }

    @Test
    fun `an ordinary text stays ordinary`() {
        val recognitions = clean("Call 07400 123456").recognitions
        assertEquals(listOf(false, false), recognitions.map { recognition -> recognition.isSensitive })
    }

    @Test
    fun `a clipboard marked as sensitive hides what would be shown in full`() {
        val disclosures = listOf("07400 123456", "4111 1111 1111 1111").map { text ->
            val clipboard = ClipboardReading(text, hasFormatting = false, isSensitive = true, ageInMilliseconds = 0)
            val decision = CornerSwipe(cleaner).decide(ScreenReading.Texts(listOf("None")), clipboard, CleaningPreferences("GB"))
            decision.readings.single().recognition.disclosure
        }
        assertEquals(listOf(Disclosure.HIDDEN, Disclosure.LAST_FOUR), disclosures)
    }

    @Test
    fun `only phone numbers come from the screen`() {
        val screen = ScreenText(listOf("4111 1111 1111 1111", "12-34-56", "person@example.com", "Your code is 123456"))
        assertEquals(CleaningOutcome.NothingToClean(null), cleaner.clean(screen, CleaningPreferences("GB")))
    }

    @Test
    fun `text at the limit does not hold anything up`() {
        val shapes = listOf("4", "41 ", "4111 1111 1111 1112 ", "GB82 ", "GB82 WEST ", "12-34-", "code 1234 ", "a@", "a@b.", "@", "a.", "<a@b.com")
        for (shape in shapes) {
            val text = shape.repeat(NormalisedText.MAXIMUM_LENGTH / shape.length)
            val elapsed = measureTimeMillis { clean(text) }
            assertTrue(elapsed < 2_000, "$elapsed ms for $shape")
        }
    }

    private companion object {
        const val BOTH_CARD_AND_PHONE = "810447400123454"
    }
}
