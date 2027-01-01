package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.Origin
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HandedTextTest {
    private fun handed(action: String?, isReadOnly: Boolean = false, vararg extras: Pair<String, String>) =
        HandedText.from(action, isReadOnly, mapOf(*extras)::get)

    private val shared = "android.intent.extra.TEXT" to "shared"
    private val selected = "android.intent.extra.PROCESS_TEXT" to "selected"

    @Test
    fun `shared text goes to the clipboard`() {
        assertEquals(HandedText("shared", Origin.SHARED), handed("android.intent.action.SEND", false, shared, selected))
    }

    @Test
    fun `selected text is replaced only where it can be edited`() {
        val action = "android.intent.action.PROCESS_TEXT"
        assertEquals(HandedText("selected", Origin.REPLACED_SELECTION), handed(action, false, shared, selected))
        assertEquals(HandedText("selected", Origin.SELECTION), handed(action, true, shared, selected))
    }

    @Test
    fun `an app that hands over no text is noticed`() {
        assertEquals(HandedText(null, Origin.SHARED), handed("android.intent.action.SEND"))
    }

    @Test
    fun `any other request is refused`() {
        assertNull(handed("android.intent.action.VIEW", false, shared))
        assertNull(handed(null, false, shared))
    }
}
