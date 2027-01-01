package fyi.punkdev.jfc.cleaning

import java.net.URLDecoder

/** The `%20` style of encoding that links use. */
object PercentCodes {
    private const val UNREADABLE = '\uFFFD'

    /** Returns null when [text] is not correctly encoded. A plus stands for itself, where the decoder would make it a space. */
    fun decoded(text: String): String? = try {
        URLDecoder.decode(text.replace("+", "%2B"), "UTF-8").takeUnless { decodedText -> UNREADABLE in decodedText }
    } catch (_: IllegalArgumentException) {
        null
    }
}
