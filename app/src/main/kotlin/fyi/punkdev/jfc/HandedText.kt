package fyi.punkdev.jfc

import android.content.Intent
import fyi.punkdev.jfc.cleaning.Origin

/** What another app handed to JFC. [text] is null when it sent none, such as a file. */
data class HandedText(val text: String?, val origin: Origin) {
    companion object {
        /** Returns null for a request that JFC does not offer to take. */
        fun from(action: String?, isReadOnly: Boolean, extra: (String) -> String?): HandedText? = when (action) {
            Intent.ACTION_SEND -> HandedText(extra(Intent.EXTRA_TEXT), Origin.SHARED)
            Intent.ACTION_PROCESS_TEXT -> HandedText(
                extra(Intent.EXTRA_PROCESS_TEXT),
                if (isReadOnly) Origin.SELECTION else Origin.REPLACED_SELECTION,
            )
            else -> null
        }
    }
}
