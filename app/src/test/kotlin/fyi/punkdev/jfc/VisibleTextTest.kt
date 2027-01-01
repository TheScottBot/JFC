package fyi.punkdev.jfc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VisibleTextTest {
    @Test
    fun `line breaks and spaces at the ends can be seen`() {
        assertEquals("␣a b↵c␣␣", VisibleText.of(" a b\nc  "))
    }

    @Test
    fun `ordinary text is unchanged`() = assertEquals("0121 234 5678", VisibleText.of("0121 234 5678"))
}
