package fyi.punkdev.jfc

/** Makes what cleaning changes visible, since a removed space or line break looks like nothing. */
object VisibleText {
    private val spacesAtTheEnds = Regex("^ +| +$")

    fun of(text: String): String =
        spacesAtTheEnds.replace(text) { spaces -> "\u2423".repeat(spaces.value.length) }.replace('\n', '\u21b5')
}
