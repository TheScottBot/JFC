package fyi.punkdev.jfc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MaskingTest {
    @Test
    fun `ordinary text is shown`() = assertEquals("07400123456", Masking.shown("07400123456", isSensitive = false))

    @Test
    fun `a long sensitive text shows its last four characters`() {
        assertEquals("•••• 7890", Masking.shown("1234 5678 9012 7890", isSensitive = true))
    }

    @Test
    fun `a short sensitive text, such as a password or a code, shows nothing`() {
        for (text in listOf("123456", "hunter2hunt")) assertEquals("••••", Masking.shown(text, isSensitive = true))
    }
}
