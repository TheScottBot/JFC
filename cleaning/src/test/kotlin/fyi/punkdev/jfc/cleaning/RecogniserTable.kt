package fyi.punkdev.jfc.cleaning

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DynamicTest

/** What one recognition should hold: its texts with the default first, and whether it is certain. */
data class Expected(val texts: List<String>, val isCertain: Boolean = true) {
    constructor(vararg texts: String) : this(texts.toList())

    fun butUncertain(): Expected = copy(isCertain = false)
}

data class RecogniserCase(
    val name: String,
    val captured: String,
    val expected: List<Expected>,
    val choices: Map<CleaningOption, String> = emptyMap(),
    val phoneRegion: String? = "GB",
)

/** Turns a table of cases into tests. Every recogniser uses this, so each kind is held to the same checks. */
fun testsFor(recogniser: Recogniser, isSensitive: Boolean, cases: List<RecogniserCase>): List<DynamicTest> =
    cases.map { case ->
        DynamicTest.dynamicTest(case.name) {
            val capturedText = checkNotNull(NormalisedText.from(case.captured)) { "over the length limit" }
            val recognitions = recogniser.recognise(capturedText, CleaningPreferences(case.phoneRegion, case.choices))
            assertEquals(
                case.expected,
                recognitions.map { recognition ->
                    Expected(recognition.forms.map { form -> form.text }, recognition.isCertain)
                },
            )
            for (recognition in recognitions) {
                assertEquals(recogniser.kind, recognition.kind)
                assertEquals(isSensitive, recognition.isSensitive)
                val identifiers = recognition.forms.map { form -> form.identifier }
                assertEquals(identifiers.distinct(), identifiers, "each form has its own identifier")
            }
        }
    }
