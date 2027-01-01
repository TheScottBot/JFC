package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.Disclosure

/** Keeps sensitive text off the screen, where someone else may be looking. */
object Masking {
    private const val HIDDEN = "••••"
    private const val SHOWN_AT_THE_END = 4
    private const val SHORTEST_PARTLY_SHOWN = 2 * SHOWN_AT_THE_END

    /** Sensitive text is hidden unless its kind says how much may be seen. */
    fun shown(
        text: String,
        isSensitive: Boolean,
        disclosure: Disclosure = if (isSensitive) Disclosure.HIDDEN else Disclosure.FULL,
    ): String = when (disclosure) {
        Disclosure.FULL -> text
        Disclosure.LAST_FOUR -> lastFourOf(text)
        Disclosure.HIDDEN -> HIDDEN
    }

    private fun lastFourOf(text: String): String {
        val characters = text.filter(Char::isLetterOrDigit)
        return if (characters.length < SHORTEST_PARTLY_SHOWN) HIDDEN else "$HIDDEN ${characters.takeLast(SHOWN_AT_THE_END)}"
    }
}
