package fyi.punkdev.jfc

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.PersistableBundle
import android.text.Spanned
import android.text.style.CharacterStyle
import android.text.style.ParagraphStyle
import fyi.punkdev.jfc.cleaning.ClipboardReading

/** Reads the clipboard once, takes the cleaned text, and can put back what it read. */
class ClipboardDestination(private val clipboard: ClipboardManager) : TextDestination {
    private var original: ClipData? = null
    private var isRead = false
    override val hasOriginal get() = isRead

    /** Needs the panel to have focus: without it Android says the clipboard is empty. */
    fun readOriginal(now: Long): ClipboardReading? {
        val clip = clipboard.primaryClip
        original = clip
        isRead = true
        if (clip == null) return null
        val texts = List(clip.itemCount) { index ->
            clip.getItemAt(index).let { item -> ClipText.from(item.text, item.uri?.toString()) }
        }
        // An image or a file has no text to clean. Undo still puts it back.
        if (texts.any { text -> text == null }) return null
        return ClipboardReading(
            text = texts.joinToString("\n"),
            hasFormatting = clip.description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) || texts.any(::isFormatted),
            isSensitive = clip.description.extras?.getBoolean(SENSITIVE) == true,
            ageInMilliseconds = now - clip.description.timestamp,
        )
    }

    override fun deliver(text: String, isSensitive: Boolean) {
        val clip = ClipData.newPlainText("", text)
        if (isSensitive) clip.description.extras = PersistableBundle().apply { putBoolean(SENSITIVE, true) }
        clipboard.setPrimaryClip(clip)
        Journal.note("copied, length ${text.length}")
    }

    override fun restoreOriginal(): Boolean {
        if (!isRead) return refused("the clipboard was never read")
        return try {
            original?.let(clipboard::setPrimaryClip) ?: clipboard.clearPrimaryClip()
            Journal.note("original put back")
            true
        } catch (refusal: SecurityException) {
            // Android lets only some apps pass on another app's file or image.
            refused(refusal.javaClass.simpleName)
        }
    }

    private fun refused(reason: String): Boolean {
        Journal.warn("original not put back: $reason")
        return false
    }

    private fun isFormatted(text: CharSequence?): Boolean =
        text is Spanned && text.getSpans(0, text.length, Any::class.java)
            .any { span -> span is CharacterStyle || span is ParagraphStyle }

    private companion object {
        /** ClipDescription.EXTRA_IS_SENSITIVE, which has a name only from Android 13. Older keyboards use it too. */
        const val SENSITIVE = "android.content.extra.IS_SENSITIVE"
    }
}
