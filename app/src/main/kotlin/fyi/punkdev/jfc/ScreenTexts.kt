package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.TextSource

/** One part of a screen, as far as reading it goes. */
interface ScreenPart {
    val isVisible: Boolean
    val text: CharSequence?
    val parts: List<ScreenPart>
}

object ScreenTexts {
    /**
     * The visible text in the order it is drawn. Stops one past the limit, which is enough for the cleaning to
     * refuse the screen: one cut short could hide a second number and make the first look certain.
     */
    fun readFrom(windows: List<ScreenPart>): List<String> {
        val texts = mutableListOf<String>()
        val partsToVisit = ArrayDeque(windows.asReversed())
        while (partsToVisit.isNotEmpty() && texts.size <= TextSource.MAXIMUM_TEXTS) {
            val part = partsToVisit.removeLast()
            if (!part.isVisible) continue
            part.text?.takeIf { text -> text.isNotBlank() }?.let { text -> texts += text.toString() }
            partsToVisit.addAll(part.parts.asReversed())
        }
        return texts
    }
}
