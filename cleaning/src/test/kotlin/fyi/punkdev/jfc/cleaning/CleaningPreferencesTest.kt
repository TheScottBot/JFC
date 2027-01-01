package fyi.punkdev.jfc.cleaning

import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class CleaningPreferencesTest {
    private val colour = CleaningOption("colour", listOf("red", "green"))
    private val size = CleaningOption("size", listOf("small", "large"))

    @Test
    fun `a choice never made is the option's first`() {
        assertEquals("red", CleaningPreferences(null).choiceFor(colour))
    }

    @Test
    fun `a choice the option does not offer is refused`() {
        assertThrows(IllegalArgumentException::class.java) { CleaningPreferences(null, mapOf(colour to "blue")) }
    }

    @Test
    fun `options return to their defaults without touching others`() {
        val preferences = CleaningPreferences("GB", mapOf(colour to "green", size to "large")).withDefaultsFor(listOf(colour))
        assertEquals(listOf("red", "large", "GB"), listOf(preferences.choiceFor(colour), preferences.choiceFor(size), preferences.phoneRegion))
    }

    @Test
    fun `a choice leaves the phone's language and place as they were`() {
        val preferences = CleaningPreferences("DE", phoneLocale = Locale.GERMANY).with(colour, "green")
        assertEquals(listOf(Locale.GERMANY, Locale.GERMANY), listOf(preferences, preferences.withDefaultsFor(listOf(colour))).map { changed -> changed.phoneLocale })
    }

    @Test
    fun `every kind is cleaned automatically unless told otherwise`() {
        val kind = ContentKind("invented")
        assertEquals(KindHandling.AUTOMATIC, CleaningPreferences(null).handlingOf(kind))
    }
}
