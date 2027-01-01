package fyi.punkdev.jfc

import android.content.Context
import android.telephony.TelephonyManager
import fyi.punkdev.jfc.cleaning.TextCleaner
import java.util.Locale

/** The cleaning and its settings, as the panel and the settings screen both use them. */
class CleaningSetup(private val context: Context) {
    val cleaner = TextCleaner.withEveryKind()
    val sections = SettingsLayout.sectionsFor(cleaner.everyRecogniser)
    val settings = SettingsStore(
        PreferenceFileChoices(context.getSharedPreferences("settings", Context.MODE_PRIVATE)),
        sections.flatMap { section -> section.options },
        ::phoneRegion,
        Journal::warn,
    )

    /** The country of the SIM card, or else of the phone's language. Neither needs a permission. */
    private fun phoneRegion(): String? {
        val simRegion = context.getSystemService(TelephonyManager::class.java)?.simCountryIso.orEmpty()
        return simRegion.ifEmpty { context.resources.configuration.locales[0].country }
            .uppercase(Locale.ROOT).ifEmpty { null }
    }
}
