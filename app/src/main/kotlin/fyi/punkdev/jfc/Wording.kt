package fyi.punkdev.jfc

import android.annotation.SuppressLint
import android.content.Context
import fyi.punkdev.jfc.cleaning.CleaningOption
import fyi.punkdev.jfc.cleaning.Reading
import fyi.punkdev.jfc.cleaning.Origin
import java.util.Locale

/** Finds the words for the identifiers that recognisers give their kinds, options, choices and forms. */
class Wording(private val context: Context) {
    fun section(identifier: String): String = find(WordingNames.forSection(identifier), identifier)

    fun option(option: CleaningOption): String = find(WordingNames.forOption(option.identifier), option.identifier)

    fun choice(option: CleaningOption, choice: String): String = when {
        choice.matches(countryCode) -> Locale.Builder().setRegion(choice).build().displayCountry
        choice.matches(languageAndPlace) -> Locale.forLanguageTag(choice).let { place ->
            context.getString(R.string.place_and_language, place.displayCountry, place.displayLanguage)
        }
        else -> find(WordingNames.forChoice(option.identifier, choice), choice)
    }

    fun form(kindIdentifier: String, formIdentifier: String): String =
        find(WordingNames.forForm(kindIdentifier, formIdentifier), formIdentifier)

    fun origin(reading: Reading): String {
        val pattern = when (reading.origin) {
            Origin.SCREEN -> R.string.origin_screen
            Origin.CLIPBOARD -> R.string.origin_clipboard
            Origin.SHARED -> R.string.origin_shared
            Origin.SELECTION, Origin.REPLACED_SELECTION -> R.string.origin_selection
        }
        return context.getString(pattern, section(reading.recognition.kind.identifier))
    }

    // By name, so that a new kind needs no list of its words here. res/raw/keep.xml keeps them in the app.
    @SuppressLint("DiscouragedApi")
    private fun find(names: List<String>, identifier: String): String {
        val resource = names.map { name -> context.resources.getIdentifier(name, "string", context.packageName) }
            .firstOrNull { resource -> resource != 0 }
        return resource?.let(context::getString) ?: WordingNames.fallbackFor(identifier)
    }

    private companion object {
        val countryCode = Regex("[A-Z]{2}")
        val languageAndPlace = Regex("[a-z]{2,3}-([A-Z]{2}|[0-9]{3})")
    }
}
