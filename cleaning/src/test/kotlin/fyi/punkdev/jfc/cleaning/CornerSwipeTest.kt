package fyi.punkdev.jfc.cleaning

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Every row of the table in section 4.1, and what surrounds it. */
class CornerSwipeTest {
    private val mobile = "07400123456"
    private val landline = "01212345678"
    private val preferences = CleaningPreferences("GB")

    private fun clipboard(
        text: String,
        ageInMilliseconds: Long = 1_000,
        isSensitive: Boolean = false,
        hasFormatting: Boolean = false,
    ) = ClipboardReading(text, hasFormatting, isSensitive, ageInMilliseconds)

    private fun decide(screen: ScreenReading, clipboard: ClipboardReading? = null, using: CleaningPreferences = preferences) =
        CornerSwipe(TextCleaner.withEveryKind()).decide(screen, clipboard, using)

    private fun screen(vararg texts: String) = ScreenReading.Texts(texts.toList())

    private fun assertDecision(
        decision: SwipeDecision,
        action: SwipeAction,
        vararg results: Pair<Origin, String>,
        notices: List<Notice> = emptyList(),
    ) {
        val actualResults = decision.readings.map { reading -> reading.origin to reading.recognition.forms.first().text }
        assertEquals(Triple(action, results.toList(), notices), Triple(decision.action, actualResults, decision.notices))
    }

    @Test
    fun `one number on screen is copied, even written cleanly or inside other text`() {
        for (text in listOf("07400 123456", mobile, "Message +44 7400 123456")) {
            assertDecision(decide(screen("Invented Person", text)), SwipeAction.COPY, Origin.SCREEN to mobile)
        }
    }

    @Test
    fun `the same number written differently counts as one`() {
        val decision = decide(screen("07400 123456", "Message +44 (0)7400 123456"))
        assertDecision(decision, SwipeAction.COPY, Origin.SCREEN to mobile)
    }

    @Test
    fun `several numbers on screen are listed in order`() {
        val decision = decide(screen("07400 123456", "Work", "0121 234 5678"))
        assertDecision(decision, SwipeAction.ASK, Origin.SCREEN to mobile, Origin.SCREEN to landline)
    }

    @Test
    fun `an extension on screen causes a question`() {
        assertDecision(decide(screen("0121 234 5678 ext. 89")), SwipeAction.ASK, Origin.SCREEN to landline)
    }

    @Test
    fun `a clipboard changed in the last minute that needs cleaning is offered beside the number`() {
        for (age in listOf(0L, 60_000L)) {
            assertDecision(
                decide(screen("07400 123456"), clipboard("0121 234 5678", age)),
                SwipeAction.ASK,
                Origin.SCREEN to mobile,
                Origin.CLIPBOARD to landline,
            )
        }
    }

    @Test
    fun `a clipboard that is old, clean, or the same number leaves the screen alone`() {
        val ignoredClipboards = listOf(
            clipboard("0121 234 5678", ageInMilliseconds = 60_001),
            clipboard("0121 234 5678", ageInMilliseconds = -1),
            clipboard(landline),
            clipboard("+44 7400 123456"),
            clipboard("Call 07400 123456"),
            clipboard("a".repeat(NormalisedText.MAXIMUM_LENGTH + 1)),
            clipboard(" "),
            null,
        )
        for (ignored in ignoredClipboards) {
            assertDecision(decide(screen("07400 123456"), ignored), SwipeAction.COPY, Origin.SCREEN to mobile)
        }
    }

    @Test
    fun `with no number on screen the clipboard is cleaned, however old`() {
        val decision = decide(screen("No number here"), clipboard("0121 234 5678", ageInMilliseconds = 9_999_999))
        assertDecision(decision, SwipeAction.COPY, Origin.CLIPBOARD to landline)
    }

    @Test
    fun `only phone numbers are read from the screen`() {
        assertDecision(decide(screen(" spaced out text ")), SwipeAction.NOTHING)
    }

    @Test
    fun `nothing to clean says so`() {
        assertDecision(decide(screen("None"), clipboard(landline)), SwipeAction.NOTHING, Origin.CLIPBOARD to landline)
        assertDecision(decide(screen("None")), SwipeAction.NOTHING)
    }

    @Test
    fun `an unclear clipboard causes a question`() {
        assertDecision(
            decide(screen("None"), clipboard("Call 07400 123456")),
            SwipeAction.ASK,
            Origin.CLIPBOARD to mobile,
            Origin.CLIPBOARD to "Call 07400 123456",
        )
    }

    @Test
    fun `a screen that gives no text says why and the clipboard is cleaned instead`() {
        val screensAndNotices = mapOf(
            ScreenReading.Withheld to Notice.SCREEN_WITHHELD,
            screen() to Notice.SCREEN_WITHHELD,
            ScreenReading.TurnedOff to Notice.SCREEN_TURNED_OFF,
            screen("a".repeat(NormalisedText.MAXIMUM_LENGTH + 1), "07400 123456") to Notice.SCREEN_TOO_LONG,
            ScreenReading.Texts(List(TextSource.MAXIMUM_TEXTS + 1) { "07400 123456" }) to Notice.SCREEN_TOO_LONG,
        )
        for ((screen, notice) in screensAndNotices) {
            val decision = decide(screen, clipboard("0121 234 5678"))
            assertDecision(decision, SwipeAction.COPY, Origin.CLIPBOARD to landline, notices = listOf(notice))
        }
    }

    @Test
    fun `a screen at its limits is still read`() {
        val texts = List(TextSource.MAXIMUM_TEXTS - 1) { "text" } + "07400 123456"
        assertDecision(decide(ScreenReading.Texts(texts)), SwipeAction.COPY, Origin.SCREEN to mobile)
    }

    @Test
    fun `a clipboard over the limit is left alone and said to be too long`() {
        val decision = decide(screen("None"), clipboard("a".repeat(NormalisedText.MAXIMUM_LENGTH + 1)))
        assertDecision(decision, SwipeAction.NOTHING, notices = listOf(Notice.CLIPBOARD_TOO_LONG))
    }

    @Test
    fun `a sensitive clipboard stays sensitive`() {
        val decision = decide(screen("None"), clipboard(" invented secret ", isSensitive = true))
        assertTrue(decision.readings.single().recognition.isSensitive)
    }

    @Test
    fun `formatting alone is worth cleaning`() {
        val decision = decide(screen("None"), clipboard("words", hasFormatting = true))
        assertDecision(decision, SwipeAction.COPY, Origin.CLIPBOARD to "words")
    }

    @Test
    fun `a number set to ask first is not copied until chosen`() {
        val askFirst = CleaningPreferences(
            "GB",
            mapOf(KindHandling.optionFor(PhoneNumberRecogniser.KIND) to KindHandling.ASK_FIRST.choice),
        )
        assertDecision(decide(screen("07400 123456"), using = askFirst), SwipeAction.ASK, Origin.SCREEN to mobile)
    }

    @Test
    fun `the number is shown as it was written`() {
        val decision = decide(screen("Message +44 7400 123456"))
        assertEquals("+44 7400 123456", decision.readings.single().recognition.original)
    }
}
