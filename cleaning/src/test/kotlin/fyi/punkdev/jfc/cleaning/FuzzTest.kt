package fyi.punkdev.jfc.cleaning

import java.time.Duration
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.ThrowingSupplier

/**
 * A short run of made up text through every recogniser. The texts change each time, and a failure gives the seed that
 * brings its text back: put it in place of the random one.
 */
class FuzzTest {
    private val cleaner = TextCleaner.withEveryKind()

    private val fragments = listOf(
        "https://", "http://", "example.com", "www.google.com/url?q=", "l.facebook.com/l.php?u=", "https%3A%2F%2F", "%25", "%2", "%FF",
        "?", "&", "=", "#", "/", "utm_source=", "gclid", "fbclid=x", "ref=", "_a", ".", ",", "-", "'", "\u2019", " ", "\n", "\t", "\u00A0", "\u202F",
        "£", "€", "US$", "¥", "EUR ", " KWD", "1", "12", "123", "1.234,50", "1,234", "0", "07400 123456", "+44", "(0)", "4111 1111 1111 1111",
        "GB82 WEST 1234 5698 7654 32", "12-34-56", "your code is ", "a@b.com", "mailto:", "<", ">", "(", ")", "[", "]", "\"", "\u201C",
        "\uFDD0", "\u200D", "\uD83D", "\uDE00", "\u0661", "é", "word",
    )

    private fun textFrom(random: Random): String = buildString {
        repeat(random.nextInt(1, 25)) {
            val fragment = fragments.random(random)
            repeat(if (random.nextInt(20) == 0) random.nextInt(1, 200) else 1) { append(fragment) }
        }
    }.take(NormalisedText.MAXIMUM_LENGTH)

    private fun preferencesFrom(random: Random): CleaningPreferences {
        val options = cleaner.everyRecogniser.flatMap { recogniser -> recogniser.options }
        return CleaningPreferences("GB", options.associateWith { option -> option.choices.random(random) })
    }

    @Test
    fun `no text breaks the cleaning, holds it up or loses its way`() {
        val firstSeed = System.nanoTime()
        for (seed in firstSeed until firstSeed + RUNS) {
            val random = Random(seed)
            val text = textFrom(random)
            val preferences = preferencesFrom(random)
            val outcome = assertTimeoutPreemptively(
                Duration.ofSeconds(2),
                ThrowingSupplier { cleaner.clean(ClipboardText(text), preferences) },
                "seed $seed",
            )
            for (recognition in outcome.recognitions) {
                assertTrue(recognition.forms.isNotEmpty() && recognition.forms.all { form -> form.text.isNotBlank() }, "seed $seed: $recognition")
                val identifiers = recognition.forms.map { form -> form.identifier }
                assertEquals(identifiers.distinct(), identifiers, "seed $seed")
            }
            assertLinksSettle(text, seed)
        }
    }

    /** A cleaned link has nothing left to clean, and is still a link. */
    private fun assertLinksSettle(text: String, seed: Long) {
        val captured = checkNotNull(NormalisedText.from(text))
        val link = LinkRecogniser().recognise(captured, CleaningPreferences("GB")).singleOrNull()?.forms?.last()?.text ?: return
        for (line in link.lines()) {
            assertTrue(line.startsWith("http", ignoreCase = true), "seed $seed: $line")
            assertEquals(line, TrackingRules.bundled.cleaned(line), "seed $seed")
        }
    }

    private companion object {
        const val RUNS = 5_000
    }
}
