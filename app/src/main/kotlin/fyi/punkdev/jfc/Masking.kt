package fyi.punkdev.jfc

/** Keeps sensitive text off the screen, where someone else may be looking. */
object Masking {
    private const val HIDDEN = "••••"

    fun shown(text: String, isSensitive: Boolean): String = if (isSensitive) HIDDEN else text
}
