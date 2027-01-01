package fyi.punkdev.jfc.cleaning

/** What a piece of text is. Each recogniser declares its own, so a new kind changes nothing here. */
@JvmInline
value class ContentKind(val identifier: String)

/** One way of writing a cleaned result, with the identifier of its format. */
data class CleanedForm(val identifier: String, val text: String)

data class Recognition(
    val kind: ContentKind,
    val original: String, // As it was written, to show beside the result.
    val forms: List<CleanedForm>, // The user's default comes first.
    val isCertain: Boolean,
    val isSensitive: Boolean,
)

/** Recognises one kind of content, writes it in every format and declares the options that choose between them. */
interface Recogniser {
    val kind: ContentKind
    val options: List<CleaningOption>

    fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition>

    /** A sample on which the choices of [option] differ. It also serves this kind's handling option. */
    fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String
}
