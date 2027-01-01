package fyi.punkdev.jfc

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class PreferenceFileChoicesTest {
    private val calls = mutableListOf<String>()

    /** Android's file of settings, which says through commit alone whether it reached the disk. */
    private fun choicesWhere(isSaved: Boolean): PreferenceFileChoices {
        lateinit var editor: SharedPreferences.Editor
        editor = double { name ->
            calls += name
            if (name == "commit") isSaved else editor
        }
        return PreferenceFileChoices(double { editor })
    }

    private inline fun <reified Type> double(crossinline answer: (String) -> Any?): Type =
        Proxy.newProxyInstance(Type::class.java.classLoader, arrayOf(Type::class.java)) { _, method, _ ->
            answer(method.name)
        } as Type

    @Test
    fun `a change that reaches the disk is saved`() {
        val choices = choicesWhere(isSaved = true)
        assertDoesNotThrow { choices.write("colour", "red") }
        assertDoesNotThrow { choices.remove("colour") }
        assertEquals(listOf("putString", "commit", "remove", "commit"), calls)
    }

    @Test
    fun `a change that does not reach the disk is refused`() {
        val choices = choicesWhere(isSaved = false)
        assertThrows(SettingNotSaved::class.java) { choices.write("colour", "red") }
        assertThrows(SettingNotSaved::class.java) { choices.remove("colour") }
    }
}
