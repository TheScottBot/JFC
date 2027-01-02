package fyi.punkdev.jfc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ClipTextTest {
    @Test
    fun `text is read as it is, whatever address comes with it`() {
        assertEquals("text", ClipText.from("text", address = null))
        assertEquals("text", ClipText.from("text", address = "https://example.com/"))
        assertEquals("", ClipText.from("", address = "https://example.com/"))
    }

    @Test
    fun `a web address with no text is read as a link`() {
        for (address in listOf("https://example.com/?si=x", "http://example.com/", "HTTPS://example.com/")) {
            assertEquals(address, ClipText.from(null, address))
        }
    }

    @Test
    fun `a file, an image or nothing at all has no text`() {
        for (address in listOf("content://media/1", "file:///a", "httpsomething://a", "intent://https://example.com", "", null)) {
            assertNull(ClipText.from(null, address), address)
        }
    }
}
