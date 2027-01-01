package fyi.punkdev.jfc.cleaning

/** Removes what only separates characters for reading. Shared by every kind. */
object SeparatorRemover {
    private val whitespace = Regex("\\s+")
    private val anythingButDigits = Regex("[^0-9]")
    private val anythingButLettersAndDigits = Regex("[^0-9A-Za-z]")

    fun withoutSpaces(text: String): String = text.replace(whitespace, "")

    fun digitsOnly(text: String): String = text.replace(anythingButDigits, "")

    fun lettersAndDigitsOnly(text: String): String = text.replace(anythingButLettersAndDigits, "")
}
