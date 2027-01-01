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

enum class Origin { SCREEN, CLIPBOARD }

/** One result the user can have, and where it came from. */
data class Reading(val recognition: Recognition, val origin: Origin)

enum class SwipeAction { COPY, ASK, NOTHING }

/** Something the user has to be told, because the result alone would mislead. */
enum class Notice { SCREEN_WITHHELD, SCREEN_TURNED_OFF, SCREEN_TOO_LONG, CLIPBOARD_TOO_LONG, CLIPBOARD_UNREAD }

data class SwipeDecision(val action: SwipeAction, val readings: List<Reading>, val notices: List<Notice>)

/** Decides what a corner swipe does with the screen and the clipboard. */
class CornerSwipe(private val cleaner: TextCleaner) {
    fun decide(screen: ScreenReading, clipboard: ClipboardReading?, preferences: CleaningPreferences): SwipeDecision {
        val texts = (screen as? ScreenReading.Texts)?.texts.orEmpty()
        val screenOutcome = cleaner.clean(ScreenText(texts), preferences)
        val clipboardOutcome = clipboard?.let { reading ->
            cleaner.clean(ClipboardText(reading.text, reading.hasFormatting), preferences)
        }
        val screenReadings = screenOutcome.recognitions.map { recognition -> Reading(recognition, Origin.SCREEN) }
        val clipboardReadings = clipboardOutcome?.recognitions.orEmpty().map { recognition ->
            Reading(if (clipboard?.isSensitive == true) recognition.hidden() else recognition, Origin.CLIPBOARD)
        }

        if (screenReadings.isEmpty()) {
            val notices = listOfNotNull(
                noticeFor(screen, screenOutcome),
                Notice.CLIPBOARD_TOO_LONG.takeIf { clipboardOutcome == CleaningOutcome.TooLong },
            )
            return SwipeDecision(clipboardOutcome.action(), clipboardReadings, notices)
        }

        val isClipboardOffered = clipboard != null &&
            clipboard.ageInMilliseconds in 0..RECENT_CLIPBOARD_MILLISECONDS &&
            clipboardOutcome.action() != SwipeAction.NOTHING &&
            clipboardReadings.none { reading -> reading.isAmong(screenReadings) }
        return if (isClipboardOffered) {
            SwipeDecision(SwipeAction.ASK, screenReadings + clipboardReadings, emptyList())
        } else {
            SwipeDecision(screenOutcome.action(), screenReadings, emptyList())
        }
    }

    /** Another app marked the text as sensitive, so it is not for JFC to show more than it otherwise would. */
    private fun Recognition.hidden(): Recognition = copy(
        isSensitive = true,
        disclosure = if (disclosure == Disclosure.FULL) Disclosure.HIDDEN else disclosure,
    )

    private fun noticeFor(screen: ScreenReading, outcome: CleaningOutcome): Notice? = when {
        outcome == CleaningOutcome.TooLong -> Notice.SCREEN_TOO_LONG
        screen is ScreenReading.TurnedOff -> Notice.SCREEN_TURNED_OFF
        // An app that keeps its text back can look the same as one with no text at all.
        screen !is ScreenReading.Texts || screen.texts.isEmpty() -> Notice.SCREEN_WITHHELD
        else -> null
    }

    private fun Reading.isAmong(others: List<Reading>): Boolean =
        others.any { other -> other.recognition.result == recognition.result }

    private fun CleaningOutcome?.action(): SwipeAction = when (this) {
        is CleaningOutcome.Apply -> SwipeAction.COPY
        is CleaningOutcome.Ask -> SwipeAction.ASK
        is CleaningOutcome.NothingToClean, is CleaningOutcome.TooLong, null -> SwipeAction.NOTHING
    }

    companion object {
        const val RECENT_CLIPBOARD_MILLISECONDS = 60_000L
    }
}
