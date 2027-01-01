package fyi.punkdev.jfc

/** Keeps sensitive text off the screen, where someone else may be looking. */
object Masking {
    private const val SHOWN_CHARACTERS = 4

    // Four characters of a card number or an IBAN say little. Four of a password or a code say too much.
    private const val SHORTEST_PARTLY_SHOWN = 12
    private const val HIDDEN = "\u2022\u2022\u2022\u2022"

    fun shown(text: String, isSensitive: Boolean): String = when {
        !isSensitive -> text
        text.length < SHORTEST_PARTLY_SHOWN -> HIDDEN
        else -> "$HIDDEN ${text.takeLast(SHOWN_CHARACTERS)}"
    }
}
