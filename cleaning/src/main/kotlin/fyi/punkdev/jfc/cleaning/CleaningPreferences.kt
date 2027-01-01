package fyi.punkdev.jfc.cleaning

import java.util.Locale

/** One setting. The identifiers are what gets stored, and what the app finds its wording by. */
data class CleaningOption(val identifier: String, val choices: List<String>) {
    val defaultChoice: String = choices.first()
}

/** What to do with a kind once it is recognised. Every kind offers this beside its own options. */
enum class KindHandling(val choice: String) {
    AUTOMATIC("automatic"),
    ASK_FIRST("ask-first"),
    LEAVE_ALONE("leave-alone"),
    ;

    companion object {
        fun optionFor(kind: ContentKind): CleaningOption =
            CleaningOption("${kind.identifier}-handling", entries.map { handling -> handling.choice })
    }
}

/**
 * The user's choices, holding only those that differ from the defaults. [phoneRegion] is the country the phone
 * reports, as two capital letters, or null when it reports none. [phoneLocale] is the phone's language and place, which decide how it writes numbers.
 */
class CleaningPreferences(
    val phoneRegion: String?,
    private val choices: Map<CleaningOption, String> = emptyMap(),
    val phoneLocale: Locale = Locale.ROOT,
) {
    init {
        // Whoever reads stored settings has to notice a bad one and say so, so none is replaced quietly here.
        for ((option, choice) in choices) {
            require(choice in option.choices) { "not a choice for ${option.identifier}" }
        }
    }

    fun choiceFor(option: CleaningOption): String = choices[option] ?: option.defaultChoice

    fun handlingOf(kind: ContentKind): KindHandling {
        val handlingChoice = choiceFor(KindHandling.optionFor(kind))
        return KindHandling.entries.single { handling -> handling.choice == handlingChoice }
    }

    fun with(option: CleaningOption, choice: String): CleaningPreferences =
        CleaningPreferences(phoneRegion, choices + (option to choice), phoneLocale)

    fun withDefaultsFor(options: List<CleaningOption>): CleaningPreferences =
        CleaningPreferences(phoneRegion, choices - options.toSet(), phoneLocale)
}
