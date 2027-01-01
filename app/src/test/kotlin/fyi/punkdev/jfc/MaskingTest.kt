package fyi.punkdev.jfc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MaskingTest {
    @Test
    fun `ordinary text is shown`() = assertEquals("07400123456", Masking.shown("07400123456", isSensitive = false))

    @Test
    fun `sensitive text shows neither its characters nor how many there are`() {
        for (text in listOf("1234", "an invented long password")) {
            assertEquals("••••", Masking.shown(text, isSensitive = true))
        }
    }
}
