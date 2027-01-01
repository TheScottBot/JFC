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
    fun `a link alone explains the numbers in it`() {
        assertApplies(LinkRecogniser.KIND, "https://example.com/4111111111111111", "https://example.com/4111111111111111?gclid=x")
    }

    @Test
    fun `a price is not one of the numbers it looks like`() {
        assertApplies(PriceRecogniser.KIND, "1234567.89", "€ 1 234 567,89")
        assertApplies(PriceRecogniser.KIND, "4111111111111111.00", "£4,111,111,111,111,111.00")
    }

    @Test
    fun `a price that reads two ways offers both, and the text as it was`() {
        val outcome = clean("1.234 €")
        assertTrue(outcome is CleaningOutcome.Ask)
        assertEquals(listOf("1.234 €", "1234", "1.234"), outcome.recognitions.map { found -> found.forms.first().text }.sortedBy { text -> listOf("1.234 €", "1234", "1.234").indexOf(text) })
    }

    @Test
    fun `a message with a code and a link is still a code`() {
        assertApplies(OneTimeCodeRecogniser.KIND, "123456", "Your code is 123456. See https://example.com/?gclid=x")
    }

    @Test
    fun `a link explains nothing about the text around it`() {
        val outcome = clean("Call 07400 123456 or see https://example.com/?gclid=x")
        assertTrue(outcome is CleaningOutcome.Ask)
        assertEquals(
            listOf("Call 07400 123456 or see https://example.com/", "07400123456"),
            outcome.recognitions.map { found -> found.forms.first().text },
        )
    }

    @Test
    fun `links left alone still lose their tracking, and only their own settings are skipped`() {
        val preferences = CleaningPreferences(
            "GB",
            mapOf(
                KindHandling.optionFor(LinkRecogniser.KIND) to KindHandling.LEAVE_ALONE.choice,
                LinkRecogniser.content to LinkRecogniser.LINK_ONLY,
                PlainTextRecogniser.brackets to PlainTextRecogniser.REMOVE,
            ),
        )
        val outcome = cleaner.clean(ClipboardText("(See) https://example.com/a_(b)?gclid=x"), preferences)
        assertTrue(outcome is CleaningOutcome.Apply)
        assertEquals("See https://example.com/a_(b)", outcome.recognitions.single().forms.first().text)
    }

    @Test
    fun `text with a link is as guarded as a card number beside it`() {
        val text = clean("Card 4111 1111 1111 1111 at https://example.com/").recognitions
            .single { found -> found.kind == LinkRecogniser.KIND }
        assertEquals(true to Disclosure.HIDDEN, text.isSensitive to text.disclosure)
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

    private fun swipeOver(vararg texts: String, clipboard: String = ""): SwipeDecision {
        val recentCopy = ClipboardReading(clipboard, hasFormatting = false, isSensitive = false, ageInMilliseconds = 0)
        return CornerSwipe(cleaner).decide(ScreenReading.Texts(texts.toList()), recentCopy, CleaningPreferences("GB"))
    }

    private fun resultsOf(decision: SwipeDecision) =
        decision.action to decision.readings.map { reading -> reading.recognition.forms.first().text }

    @Test
    fun `a code in a message on screen is copied, and is sensitive`() {
        val decision = swipeOver("Invented Shop", "16:50", "Your 2FA Verification Code is 123456 Inbox ", "Reply")
        assertEquals(SwipeAction.COPY to listOf("123456"), resultsOf(decision))
        assertEquals(Origin.SCREEN to true, decision.readings.single().let { found -> found.origin to found.recognition.isSensitive })
    }

    @Test
    fun `a code that stands alone is read with the text before it, as emails print it in bold`() {
        val email = arrayOf(
            "Someone signed in from AB (2001:1234:5678:9999:a999:",
            "1ab2:cd34:5ef6). If it was you, use the code below.",
            "Your verification code is ",
            "123456",
            ", please use this to finish signing in",
            "16:50",
        )
        val decision = swipeOver(*email)
        assertEquals(SwipeAction.COPY to listOf("123456"), resultsOf(decision))
        assertEquals("Your verification code is 123456", decision.readings.single().recognition.original)
    }

    @Test
    fun `a number that stands alone is no code without a word for one just before it`() {
        for (texts in listOf(arrayOf("Your code is on its way", "Order", "123456"), arrayOf("Sort code", "123456"), arrayOf("123456"))) {
            assertEquals(SwipeAction.NOTHING, swipeOver(*texts).action, texts.joinToString())
        }
    }

    @Test
    fun `one code written in two places is one result`() {
        val once = SwipeAction.COPY to listOf("123456")
        assertEquals(once, resultsOf(swipeOver("Your code is 123456", "Hello. Use code 123456 to sign in.")))
        assertEquals(once, resultsOf(swipeOver("Your code is 123456", clipboard = "Hello. Use code 123456 to sign in.")))
    }

    @Test
    fun `several codes on screen, or a code and a phone number, cause a question`() {
        assertEquals(
            SwipeAction.ASK to listOf("123456", "654321"),
            resultsOf(swipeOver("Your code is 123456", "Your code is 654321")),
        )
        assertEquals(
            SwipeAction.ASK to listOf("123456", "01212345678"),
            resultsOf(swipeOver("Your code is 123456. Call 0121 234 5678")),
        )
    }

    @Test
    fun `a code on screen that is not certain does not get in the way of a phone number`() {
        val longText = "Your code is 123456. " + "Invented words. ".repeat(40)
        val decision = swipeOver("I wrote this code in 2019", longText, "0121 234 5678")
        assertEquals(SwipeAction.COPY to listOf("01212345678"), resultsOf(decision))
    }

    @Test
    fun `cards, bank details and email addresses do not come from the screen`() {
        val screen = ScreenText(
            listOf("4111 1111 1111 1111", "GB82 WEST 1234 5698 7654 32", "12-34-56", "person@example.com"),
        )
        assertEquals(CleaningOutcome.NothingToClean(null), cleaner.clean(screen, CleaningPreferences("GB")))
    }

    @Test
    fun `text at the limit does not hold anything up`() {
        val shapes = listOf(
            "4", "41 ", "4111 1111 1111 1112 ", "GB82 ", "GB82 WEST ", "12-34-", "code 1234 ", "a@", "a@b.", "@", "a.", "<a@b.com",
            "https://", "https://a.b/?c ", "https://a.b/?utm_source=c&",
            "1,", "1 234 ", "£", "£1 ", "-£1,234.", "EUR 1 ",
        )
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
