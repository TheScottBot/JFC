package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.Disclosure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DisclosureTest {
    private fun shown(text: String, disclosure: Disclosure) = Masking.shown(text, isSensitive = true, disclosure)

    @Test
    fun `a card shows its last four digits, however it is grouped`() {
        for (card in listOf("4111111111111234", "4111 1111 1111 1234", "4111-1111-1111-1234")) {
            assertEquals("•••• 1234", shown(card, Disclosure.LAST_FOUR))
        }
    }

    @Test
    fun `a short last group is filled from the one before it`() {
        assertEquals("•••• 5432", shown("GB82 WEST 1234 5698 7654 32", Disclosure.LAST_FOUR))
    }

    @Test
    fun `a text with little more than four characters shows none of them`() {
        assertEquals("••••", shown("1234567", Disclosure.LAST_FOUR))
    }

    @Test
    fun `a code is shown, because its reader needs to check it`() {
        assertEquals("123456", shown("123456", Disclosure.FULL))
    }

    @Test
    fun `hidden text stays hidden`() = assertEquals("••••", shown("4111111111111234", Disclosure.HIDDEN))
}
