package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.CleaningOption
import fyi.punkdev.jfc.cleaning.CleaningPreferences
import java.util.Locale

/** Where choices are kept between runs. */
interface StoredChoices {
    fun read(key: String): String?
    fun write(key: String, choice: String)
    fun remove(key: String)
}

/** [restoredOptions] had a saved choice that could not be read, so each is back at its default. */
data class LoadedSettings(val preferences: CleaningPreferences, val restoredOptions: List<CleaningOption>)

class SettingsStore(
    private val storedChoices: StoredChoices,
    private val options: List<CleaningOption>,
    private val phoneRegion: () -> String?,
    private val log: (String) -> Unit,
    private val phoneLocale: () -> Locale = Locale::getDefault,
) {
    private val defaults get() = CleaningPreferences(phoneRegion(), phoneLocale = phoneLocale())

    /** A choice that cannot be read is removed, so the notice about it is given once. */
    fun load(): LoadedSettings {
        val restoredOptions = mutableListOf<CleaningOption>()
        val choices = options.mapNotNull { option ->
            val choice = storedChoices.read(option.identifier) ?: return@mapNotNull null
            if (choice in option.choices) return@mapNotNull option to choice
            restoredOptions += option
            storedChoices.remove(option.identifier)
            log("unreadable setting returned to its default: ${option.identifier}")
            null
        }
        return LoadedSettings(CleaningPreferences(phoneRegion(), choices.toMap(), phoneLocale()), restoredOptions)
    }

    fun choose(option: CleaningOption, choice: String) {
        defaults.with(option, choice) // Refuses a choice the option does not offer.
        storedChoices.write(option.identifier, choice)
    }

    fun reset() = options.forEach { option -> storedChoices.remove(option.identifier) }
}
