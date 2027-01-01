package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.CleaningOption
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

private class StoredChoicesDouble(val choices: MutableMap<String, String> = mutableMapOf()) : StoredChoices {
    override fun read(key: String): String? = choices[key]
    override fun write(key: String, choice: String) = choices.set(key, choice)
    override fun remove(key: String) {
        choices.remove(key)
    }
}

class SettingsStoreTest {
    private val colour = CleaningOption("colour", listOf("red", "green"))
    private val size = CleaningOption("size", listOf("small", "large"))
    private val storage = StoredChoicesDouble()
    private val logged = mutableListOf<String>()

    /** A store made afresh, as after a restart. */
    private fun restartedStore() = SettingsStore(storage, listOf(colour, size), { "GB" }, logged::add)

    private fun loadedChoices() = restartedStore().load().preferences.let { preferences ->
        listOf(preferences.choiceFor(colour), preferences.choiceFor(size))
    }

    @Test
    fun `nothing saved gives every default and the phone's region`() {
        assertEquals(listOf("red", "small"), loadedChoices())
        assertEquals("GB", restartedStore().load().preferences.phoneRegion)
    }

    @Test
    fun `the phone's language and place come with the choices`() {
        val store = SettingsStore(storage, listOf(colour), { "GB" }, logged::add) { Locale.GERMANY }
        assertEquals(Locale.GERMANY, store.load().preferences.phoneLocale)
    }

    @Test
    fun `a choice is still there after a restart`() {
        restartedStore().choose(colour, "green")
        assertEquals(listOf("green", "small"), loadedChoices())
    }

    @Test
    fun `a choice the option does not offer is never saved`() {
        assertThrows(IllegalArgumentException::class.java) { restartedStore().choose(colour, "blue") }
        assertEquals(emptyMap<String, String>(), storage.choices)
    }

    @Test
    fun `an unreadable choice returns to its default, is reported once and is logged without its value`() {
        storage.choices += mapOf("colour" to "nonsense", "size" to "large")
        val loaded = restartedStore().load()
        assertEquals(listOf(colour), loaded.restoredOptions)
        assertEquals(listOf("red", "large"), listOf(loaded.preferences.choiceFor(colour), loaded.preferences.choiceFor(size)))
        assertEquals(listOf("unreadable setting returned to its default: colour"), logged)
        assertEquals(emptyList<CleaningOption>(), restartedStore().load().restoredOptions)
    }

    @Test
    fun `reset restores every default and leaves other stored things alone`() {
        storage.choices += mapOf("colour" to "green", "size" to "large", "setup-seen" to "yes")
        restartedStore().reset()
        assertEquals(listOf("red", "small"), loadedChoices())
        assertEquals(mapOf("setup-seen" to "yes"), storage.choices)
    }
}
