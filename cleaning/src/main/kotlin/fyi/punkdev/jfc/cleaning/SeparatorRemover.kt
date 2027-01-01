package fyi.punkdev.jfc.cleaning

/** Removes what only separates characters for reading. Shared by every kind. */
object SeparatorRemover {
    private val whitespace = Regex("\\s+")
    private val anythingButDigits = Regex("[^0-9]")

    fun withoutSpaces(text: String): String = text.replace(whitespace, "")

    fun digitsOnly(text: String): String = text.replace(anythingButDigits, "")
}
