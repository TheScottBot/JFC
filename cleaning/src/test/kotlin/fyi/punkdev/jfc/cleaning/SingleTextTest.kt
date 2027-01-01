package fyi.punkdev.jfc.cleaning

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Every way in but the corner swipe has one text and no screen. */
class SingleTextTest {
    private val singleText = SingleText(TextCleaner.withEveryKind())
    private val preferences = CleaningPreferences("GB")

    private fun decide(source: TextSource, origin: Origin, isSensitive: Boolean = false) =
        singleText.decide(source, origin, isSensitive, preferences)

    private fun summaryOf(decision: SwipeDecision) =
        decision.action to decision.readings.map { reading -> reading.recognition.forms.first().text }

    @Test
    fun `one certain match is copied, and says where it came from`() {
        val decision = decide(GivenText("0121 234 5678", isReplaced = false), Origin.SHARED)
        assertEquals(SwipeAction.COPY to listOf("01212345678"), summaryOf(decision))
        assertEquals(Origin.SHARED, decision.readings.single().origin)
        assertEquals(emptyList<Notice>(), decision.notices)
    }

    @Test
    fun `clean text is still copied when it was shared, as it is not on the clipboard yet`() {
        assertEquals(SwipeAction.COPY to listOf("clean"), summaryOf(decide(GivenText("clean", isReplaced = false), Origin.SHARED)))
    }

    @Test
    fun `clean text has nothing to replace it with`() {
        assertEquals(SwipeAction.NOTHING, decide(GivenText("clean", isReplaced = true), Origin.REPLACED_SELECTION).action)
        assertEquals(SwipeAction.NOTHING, decide(ClipboardText("clean"), Origin.CLIPBOARD).action)
    }

    @Test
    fun `text that reads several ways causes a question`() {
        assertEquals(SwipeAction.ASK, decide(GivenText("1.234 €", isReplaced = true), Origin.REPLACED_SELECTION).action)
    }

    @Test
    fun `text marked as sensitive stays so, and is hidden`() {
        val recognition = decide(ClipboardText(" secret "), Origin.CLIPBOARD, isSensitive = true).readings.single().recognition
        assertEquals(true to Disclosure.HIDDEN, recognition.isSensitive to recognition.disclosure)
    }

    @Test
    fun `text over the limit is left alone, and the notice fits where it came from`() {
        val longText = "a".repeat(NormalisedText.MAXIMUM_LENGTH + 1)
        val notices = listOf(
            decide(ClipboardText(longText), Origin.CLIPBOARD),
            decide(GivenText(longText, isReplaced = false), Origin.SELECTION),
        ).map { decision -> decision.action to decision.notices }
        assertEquals(
            listOf(Notice.CLIPBOARD_TOO_LONG, Notice.TEXT_TOO_LONG).map { notice -> SwipeAction.NOTHING to listOf(notice) },
            notices,
        )
    }
}
