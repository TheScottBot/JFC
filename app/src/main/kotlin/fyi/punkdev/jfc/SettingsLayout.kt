package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.CleaningOption
import fyi.punkdev.jfc.cleaning.KindHandling
import fyi.punkdev.jfc.cleaning.Recogniser

data class SettingsSection(val identifier: String, val options: List<CleaningOption>)

/** Builds the settings screen from the recognisers, so a new kind needs no change to it. */
object SettingsLayout {
    const val STAYS_OPEN = "stays-open"

    val panelClosing = CleaningOption("panel-closing", listOf("by-itself", STAYS_OPEN))

    fun sectionsFor(recognisers: List<Recogniser>): List<SettingsSection> =
        recognisers.map { recogniser ->
            SettingsSection(
                recogniser.kind.identifier,
                listOf(KindHandling.optionFor(recogniser.kind)) + recogniser.options,
            )
        } + SettingsSection("panel", listOf(panelClosing))
}
