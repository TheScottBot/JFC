package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.TextCleaner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SettingsLayoutTest {
    private fun layoutOf(sections: List<SettingsSection>) =
        sections.map { section -> section.identifier to section.options.map { option -> option.identifier } }

    @Test
    fun `an invented kind appears with its handling and its options`() {
        val expected = listOf(
            "invented-kind" to listOf("invented-kind-handling", "invented-colour"),
            "panel" to listOf("panel-closing"),
        )
        assertEquals(expected, layoutOf(SettingsLayout.sectionsFor(listOf(InventedRecogniser()))))
    }

    @Test
    fun `no two options share an identifier, because that is what they are saved under`() {
        val identifiers = layoutOf(SettingsLayout.sectionsFor(TextCleaner.withEveryKind().everyRecogniser))
            .flatMap { (_, options) -> options }
        assertEquals(19, identifiers.size)
        assertEquals(identifiers.distinct(), identifiers)
    }
}
