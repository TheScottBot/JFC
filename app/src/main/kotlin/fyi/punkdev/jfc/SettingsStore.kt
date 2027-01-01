package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.CleaningOption
import fyi.punkdev.jfc.cleaning.CleaningPreferences
import java.io.IOException
import java.util.Locale

/** The phone did not keep a change to the setting called [key], so it may be lost. */
class SettingNotSaved(key: String) : IOException(key)

/** Where choices are kept between runs. A change that is not kept throws [SettingNotSaved]. */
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

    /** For a screen that shows the notice about an unreadable choice at once. It is given once. */
    fun load(): LoadedSettings = read().also { loaded -> markShown(loaded.restoredOptions) }

    /** Leaves an unreadable choice in place, to be reported again until [markShown]. */
    fun read(): LoadedSettings {
        val restoredOptions = mutableListOf<CleaningOption>()
        val choices = options.mapNotNull { option ->
            val choice = storedChoices.read(option.identifier) ?: return@mapNotNull null
            if (choice in option.choices) return@mapNotNull option to choice
            restoredOptions += option
            null
        }
        return LoadedSettings(CleaningPreferences(phoneRegion(), choices.toMap(), phoneLocale()), restoredOptions)
    }

    /** Removes the unreadable choices of [restoredOptions], now that the notice about them has been seen. */
    fun markShown(restoredOptions: List<CleaningOption>) {
        for (option in restoredOptions) {
            val choice = storedChoices.read(option.identifier)
            if (choice == null || choice in option.choices) continue
            try {
                storedChoices.remove(option.identifier)
                log("unreadable setting returned to its default: ${option.identifier}")
            } catch (_: SettingNotSaved) {
                log("unreadable setting could not be removed: ${option.identifier}")
            }
        }
    }

    /** Throws [SettingNotSaved]. */
    fun choose(option: CleaningOption, choice: String) {
        defaults.with(option, choice) // Refuses a choice the option does not offer.
        storedChoices.write(option.identifier, choice)
    }

    /** Resets as many as it can, then throws [SettingNotSaved] if any is left. */
    fun reset() {
        val failures = options.mapNotNull { option ->
            try {
                storedChoices.remove(option.identifier)
                null
            } catch (failure: SettingNotSaved) {
                failure
            }
        }
        failures.firstOrNull()?.let { failure -> throw failure }
    }
}
