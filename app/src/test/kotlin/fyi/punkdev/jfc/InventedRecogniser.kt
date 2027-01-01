package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.CleaningOption
import fyi.punkdev.jfc.cleaning.CleaningPreferences
import fyi.punkdev.jfc.cleaning.ContentKind
import fyi.punkdev.jfc.cleaning.NormalisedText
import fyi.punkdev.jfc.cleaning.Recogniser
import fyi.punkdev.jfc.cleaning.Recognition

/** A kind that no screen knows about. */
class InventedRecogniser : Recogniser {
    override val kind = ContentKind("invented-kind")
    override val options = listOf(CleaningOption("invented-colour", listOf("red", "green")))

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> = emptyList()

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String = "sample"
}
