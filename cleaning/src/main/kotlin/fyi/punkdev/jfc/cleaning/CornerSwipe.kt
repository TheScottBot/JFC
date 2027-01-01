package fyi.punkdev.jfc.cleaning

/** What the phone gave for the screen being viewed. */
sealed interface ScreenReading {
    data class Texts(val texts: List<String>) : ScreenReading

    /** The app being viewed kept its text back. */
    data object Withheld : ScreenReading

    /** The user has turned screen text off for the assistant. */
    data object TurnedOff : ScreenReading
}

data class ClipboardReading(
    val text: String,
    val hasFormatting: Boolean,
    val isSensitive: Boolean,
    val ageInMilliseconds: Long,
)

enum class Origin { SCREEN, CLIPBOARD, SHARED, SELECTION, REPLACED_SELECTION }

/** One result the user can have, and where it came from. */
data class Reading(val recognition: Recognition, val origin: Origin)

enum class SwipeAction { COPY, ASK, NOTHING }

/** Something the user has to be told, because the result alone would mislead. */
enum class Notice {
    SCREEN_WITHHELD,
    SCREEN_TURNED_OFF,
    SCREEN_TOO_LONG,
    CLIPBOARD_TOO_LONG,
    CLIPBOARD_UNREAD,
    TEXT_TOO_LONG,
    TEXT_MISSING,
}

data class SwipeDecision(val action: SwipeAction, val readings: List<Reading>, val notices: List<Notice>)

/** Decides what a corner swipe does with the screen and the clipboard. */
class CornerSwipe(private val cleaner: TextCleaner) {
    private val singleText = SingleText(cleaner)

    fun decide(screen: ScreenReading, clipboard: ClipboardReading?, preferences: CleaningPreferences): SwipeDecision {
        val texts = (screen as? ScreenReading.Texts)?.texts.orEmpty()
        val screenOutcome = cleaner.clean(ScreenText(texts), preferences)
        val clipboardDecision = clipboard?.let { reading ->
            singleText.decide(ClipboardText(reading.text, reading.hasFormatting), Origin.CLIPBOARD, reading.isSensitive, preferences)
        } ?: SwipeDecision(SwipeAction.NOTHING, emptyList(), emptyList())
        val screenReadings = screenOutcome.recognitions.map { recognition -> Reading(recognition, Origin.SCREEN) }

        if (screenReadings.isEmpty()) {
            val screenNotices = listOfNotNull(noticeFor(screen, screenOutcome))
            return clipboardDecision.copy(notices = screenNotices + clipboardDecision.notices)
        }

        val isClipboardOffered = clipboard != null &&
            clipboard.ageInMilliseconds in 0..RECENT_CLIPBOARD_MILLISECONDS &&
            clipboardDecision.action != SwipeAction.NOTHING &&
            clipboardDecision.readings.none { reading -> reading.isAmong(screenReadings) }
        return if (isClipboardOffered) {
            SwipeDecision(SwipeAction.ASK, screenReadings + clipboardDecision.readings, emptyList())
        } else {
            SwipeDecision(screenOutcome.action(), screenReadings, emptyList())
        }
    }

    private fun noticeFor(screen: ScreenReading, outcome: CleaningOutcome): Notice? = when {
        outcome == CleaningOutcome.TooLong -> Notice.SCREEN_TOO_LONG
        screen is ScreenReading.TurnedOff -> Notice.SCREEN_TURNED_OFF
        // An app that keeps its text back can look the same as one with no text at all.
        screen !is ScreenReading.Texts || screen.texts.isEmpty() -> Notice.SCREEN_WITHHELD
        else -> null
    }

    private fun Reading.isAmong(others: List<Reading>): Boolean =
        others.any { other -> other.recognition.result == recognition.result }

    companion object {
        const val RECENT_CLIPBOARD_MILLISECONDS = 60_000L
    }
}
