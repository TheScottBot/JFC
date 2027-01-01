package fyi.punkdev.jfc

import java.util.Locale

/** The names of the string resources that word an identifier, the most particular first. */
object WordingNames {
    private const val HANDLING_ENDING = "-handling"

    fun forSection(identifier: String): List<String> = listOf(nameOf("section", identifier))

    fun forOption(identifier: String): List<String> =
        listOfNotNull(nameOf("option", identifier), "option_handling".takeIf { identifier.endsWith(HANDLING_ENDING) })

    fun forChoice(optionIdentifier: String, choice: String): List<String> =
        listOf(nameOf("choice", optionIdentifier, choice), nameOf("choice", choice))

    fun forForm(kindIdentifier: String, formIdentifier: String): List<String> =
        listOf(nameOf("form", kindIdentifier, formIdentifier), nameOf("form", formIdentifier))

    /** What to show for an identifier that has no wording yet, so a new kind is usable from the start. */
    fun fallbackFor(identifier: String): String =
        identifier.replace('-', ' ').replaceFirstChar { first -> first.titlecase(Locale.ROOT) }

    private fun nameOf(vararg parts: String): String =
        parts.joinToString("_") { part -> part.replace("+", "plus").replace('-', '_').lowercase(Locale.ROOT) }
}
