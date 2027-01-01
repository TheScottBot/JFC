package fyi.punkdev.jfc

import android.content.SharedPreferences

class PreferenceFileChoices(private val preferences: SharedPreferences) : StoredChoices {
    /** Something other than text under the key reads as a choice no option offers, so it is reported. */
    override fun read(key: String): String? = preferences.all[key]?.toString()

    override fun write(key: String, choice: String) = preferences.edit().putString(key, choice).apply()

    override fun remove(key: String) = preferences.edit().remove(key).apply()
}
