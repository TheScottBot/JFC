package fyi.punkdev.jfc.cleaning

/** How cards and IBANs are printed, so that they can be read aloud or checked by eye. */
object GroupsOfFour {
    fun of(text: String): String = text.chunked(4).joinToString(" ")
}
