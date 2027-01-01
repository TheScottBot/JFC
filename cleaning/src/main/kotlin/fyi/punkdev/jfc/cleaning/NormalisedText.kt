package fyi.punkdev.jfc.cleaning

/**
 * Captured text within the length limit, without invisible characters or unusual spaces. [isExcerpt] is true where
 * a match is expected to sit among other text. [precedingText] is what the screen shows just before it, if anything.
 */
class NormalisedText private constructor(
    val text: String,
    val isExcerpt: Boolean,
    val precedingText: String? = null,
) {
    fun shownAfter(preceding: NormalisedText): NormalisedText = NormalisedText(text, isExcerpt, preceding.text)

    companion object {
        const val MAXIMUM_LENGTH = 10_000

        /** Returns null, rather than part of the text, when it is over [MAXIMUM_LENGTH]. */
        fun from(capturedText: String, isExcerpt: Boolean = false): NormalisedText? {
            if (capturedText.length > MAXIMUM_LENGTH) return null
            return NormalisedText(
                capturedText
                    .replace(flagOrEmojiTag) { match -> match.groups[1]?.value.orEmpty() }
                    .replace(strayJoiner, "")
                    .replace(invisibleCharacter, "")
                    .replace(unusualSpace, " "),
                isExcerpt,
            )
        }

        // Controls other than tab and line breaks, soft hyphens, direction marks and zero width characters.
        // Listed rather than matched by category, because that category also holds visible Arabic signs.
        private val invisibleCharacter = Regex(
            "[\\x00-\\x08\\x0E-\\x1F\\x7F-\\x84\\x86-\\x9F\\u00AD\\u061C\\u180E\\u200B\\u200E\\u200F" +
                "\\u202A-\\u202E\\u2060-\\u2064\\u2066-\\u206F\\uFEFF\\uFFF9-\\uFFFB]",
        )

        // Persian, Hindi and compound emoji need their joiners. Nothing in ASCII does.
        private val strayJoiner = Regex("(?<=^|\\p{ASCII})[\\u200C\\u200D]+|[\\u200C\\u200D]+(?=\\p{ASCII}|$)")

        // Tags spell out the flags of England, Scotland and Wales after a black flag, and hide text anywhere else.
        // The first group is such a flag, which is kept.
        private val flagOrEmojiTag = Regex("(\\x{1F3F4}[\\x{E0020}-\\x{E007F}]+)|[\\x{E0000}-\\x{E007F}]")

        private val unusualSpace = Regex("[\\p{Zs}&&[^ ]]")
    }
}
