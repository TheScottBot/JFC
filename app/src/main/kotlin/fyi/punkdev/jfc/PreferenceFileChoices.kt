package fyi.punkdev.jfc

import android.content.SharedPreferences

class PreferenceFileChoices(private val preferences: SharedPreferences) : StoredChoices {
    /** Something other than text under the key reads as a choice no option offers, so it is reported. */
    override fun read(key: String): String? = preferences.all[key]?.toString()

    override fun write(key: String, choice: String) = save(key) { putString(key, choice) }

    override fun remove(key: String) = save(key) { remove(key) }

    /** Waits for the disk, as apply would not say that a change was lost. */
    private fun save(key: String, change: SharedPreferences.Editor.() -> Unit) {
        if (!preferences.edit().apply(change).commit()) throw SettingNotSaved(key)
    }
}
