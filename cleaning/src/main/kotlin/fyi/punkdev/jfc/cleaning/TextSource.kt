package fyi.punkdev.jfc.cleaning

/** Text from one way in, and what may be made of it. */
interface TextSource {
    val texts: List<String>

    /** The kinds to look for, or null for every kind. */
    val acceptedKinds: Set<ContentKind>?

    /** True where a match is expected to sit among other text, so that alone does not make it uncertain. */
    val isExcerpt: Boolean

    /** True where the result takes the place of this very text, so an unchanged result leaves nothing to do. */
    val isReplaced: Boolean

    companion object {
        const val MAXIMUM_TEXTS = 2_000
    }
}

/** The text of the screen being viewed. Only what people read off a screen to type elsewhere is looked for. */
class ScreenText(override val texts: List<String>) : TextSource {
    override val acceptedKinds = setOf(PhoneNumberRecogniser.KIND, OneTimeCodeRecogniser.KIND)
    override val isExcerpt = true
    override val isReplaced = false
}

/** The text on the clipboard. Formatting is something to clean, even where the words stay the same. */
class ClipboardText(text: String, hasFormatting: Boolean = false) : TextSource {
    override val texts = listOf(text)
    override val acceptedKinds: Set<ContentKind>? = null
    override val isExcerpt = false
    override val isReplaced = !hasFormatting
}

/** Text that another app handed over. It is only [isReplaced] where the result goes back into that app. */
class GivenText(text: String, override val isReplaced: Boolean) : TextSource {
    override val texts = listOf(text)
    override val acceptedKinds: Set<ContentKind>? = null
    override val isExcerpt = false
}
