package fyi.punkdev.jfc

/** What one item of the clipboard says. Some apps copy a link as an address, which has no text of its own. */
object ClipText {
    /** Returns null for an item with nothing to clean, such as an image or a file. */
    fun from(text: CharSequence?, address: String?): CharSequence? =
        text ?: address?.takeIf { written -> webAddress.matchesAt(written, 0) }

    private val webAddress = Regex("https?://", RegexOption.IGNORE_CASE)
}
