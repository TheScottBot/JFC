package fyi.punkdev.jfc.cleaning

/** What a piece of text is. Each recogniser declares its own, so a new kind changes nothing here. */
@JvmInline
value class ContentKind(val identifier: String)

/** One way of writing a cleaned result, with the identifier of its format. */
data class CleanedForm(val identifier: String, val text: String)

/** How much of a result may be shown on a screen that someone else may be looking at. */
enum class Disclosure { FULL, LAST_FOUR, HIDDEN }

data class Recognition(
    val kind: ContentKind,
    val original: String, // As it was written, to show beside the result.
    val forms: List<CleanedForm>, // The user's default comes first.
    val isCertain: Boolean,
    val isSensitive: Boolean,
    val disclosure: Disclosure = Disclosure.FULL,
    val isPart: Boolean = false, // Found among other text, which a certain match of all of it explains.
    val hasOtherText: Boolean = false, // Keeps the text around it, so it explains nothing about that text.
) {
    /** What would be copied. The same result can be written differently in two places. */
    val result: Pair<ContentKind, CleanedForm> get() = kind to forms.first()
}

/** Recognises one kind of content, writes it in every format and declares the options that choose between them. */
interface Recogniser {
    val kind: ContentKind
    val options: List<CleaningOption>

    /** True for the core cleaning. Leaving such a kind alone skips its options, and nothing else. */
    val isAlwaysOn: Boolean get() = false

    fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition>

    /** A sample on which the choices of [option] differ. It also serves this kind's handling option. */
    fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String
}
