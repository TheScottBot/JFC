package fyi.punkdev.jfc.cleaning

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NormalisedTextTest {
    private fun normalise(capturedText: String): String? = NormalisedText.from(capturedText)?.text

    @Test
    fun `text at the limit is accepted and one character more is refused`() {
        assertNotNull(normalise("a".repeat(NormalisedText.MAXIMUM_LENGTH)))
        assertNull(normalise("a".repeat(NormalisedText.MAXIMUM_LENGTH + 1)))
    }

    @Test
    fun `the limit applies before anything is removed`() {
        assertNull(normalise("\u200b".repeat(NormalisedText.MAXIMUM_LENGTH + 1)))
    }

    @Test
    fun `invisible characters are removed`() {
        val invisibleCharacters = listOf(
            "\u0000", "\u001b", "\u00ad", "\u061c", "\u180e", "\u200b", "\u200e", "\u200f", "\u202a", "\u202c", "\u2060",
            "\u2066", "\u2069", "\ufeff", "\ufff9", "\udb40\udc41",
        )
        for (invisibleCharacter in invisibleCharacters) {
            val codePoint = "U+%04X".format(invisibleCharacter.codePointAt(0))
            assertEquals("before after", normalise("before$invisibleCharacter after"), codePoint)
        }
    }

    @Test
    fun `unusual spaces become ordinary ones`() {
        for (unusualSpace in listOf("\u00a0", "\u2007", "\u2009", "\u202f", "\u3000")) {
            assertEquals("before after", normalise("before${unusualSpace}after"))
        }
    }

    @Test
    fun `line breaks and tabs stay`() {
        assertEquals("one\ntwo\r\nthree\tfour", normalise("one\ntwo\r\nthree\tfour"))
    }

    @Test
    fun `an emoji built from several parts stays whole`() {
        val family = "\ud83d\udc68\u200d\ud83d\udc69\u200d\ud83d\udc67"
        val scottishFlag = "\ud83c\udff4\udb40\udc67\udb40\udc62\udb40\udc73\udb40\udc63\udb40\udc74\udb40\udc7f"
        assertEquals("$family $scottishFlag", normalise("$family $scottishFlag"))
    }

    @Test
    fun `a joiner stays where a script needs it and goes from between plain letters and digits`() {
        val persianWord = "\u0645\u06cc\u200c\u062e\u0648\u0627\u0647\u0645"
        assertEquals(persianWord, normalise(persianWord))
        assertEquals("0740", normalise("07\u200d40"))
        assertEquals("ab", normalise("a\u200cb"))
    }
}
