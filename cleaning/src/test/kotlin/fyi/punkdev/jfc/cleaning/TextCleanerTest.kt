package fyi.punkdev.jfc.cleaning

import fyi.punkdev.jfc.cleaning.CleaningOutcome.Apply
import fyi.punkdev.jfc.cleaning.CleaningOutcome.Ask
import fyi.punkdev.jfc.cleaning.CleaningOutcome.NothingToClean
import fyi.punkdev.jfc.cleaning.CleaningOutcome.TooLong
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/** Gives the same recognitions whatever the text, and remembers whether it was asked. */
private class InventedRecogniser(identifier: String, vararg certainties: Boolean) : Recogniser {
    override val kind = ContentKind(identifier)
    override val options = emptyList<CleaningOption>()
    val recognitions = certainties.mapIndexed { index, isCertain ->
        Recognition(kind, original = "", listOf(CleanedForm("only", "$identifier $index")), isCertain, isSensitive = false)
    }
    var wasAsked = false

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        wasAsked = true
        return recognitions
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String = "sample"
}

class TextCleanerTest {
    private val certain = InventedRecogniser("certain", true)
    private val alsoCertain = InventedRecogniser("also-certain", true)
    private val uncertain = InventedRecogniser("uncertain", false, false)
    private val silent = InventedRecogniser("silent")
    private val plainText = PlainTextRecogniser()

    private fun preferencesWith(vararg choices: Pair<CleaningOption, String>) = CleaningPreferences("GB", mapOf(*choices))

    private fun handling(recogniser: Recogniser, handling: KindHandling) =
        KindHandling.optionFor(recogniser.kind) to handling.choice

    private fun clean(
        vararg recognisers: Recogniser,
        text: String = " some text ",
        preferences: CleaningPreferences = preferencesWith(),
        source: TextSource = ClipboardText(text),
    ) = withoutOriginals(TextCleaner(recognisers.toList(), plainText).clean(source, preferences))

    /** These tests are about the outcome, so the text as it was written is left out of the comparison. */
    private fun withoutOriginals(outcome: CleaningOutcome): CleaningOutcome = when (outcome) {
        is Apply -> Apply(outcome.recognition.copy(original = ""))
        is Ask -> Ask(outcome.recognitions.map { recognition -> recognition.copy(original = "") })
        is NothingToClean -> NothingToClean(outcome.recognition?.copy(original = ""))
        is TooLong -> TooLong
    }

    private fun plainRecognitionOf(text: String) =
        plainText.recognise(checkNotNull(NormalisedText.from(text)), preferencesWith()).single().copy(original = "")

    @Test
    fun `one certain match is applied`() {
        assertEquals(Apply(certain.recognitions.single()), clean(silent, certain))
    }

    @Test
    fun `two certain matches cause a question`() {
        assertEquals(Ask(alsoCertain.recognitions + certain.recognitions), clean(certain, alsoCertain))
    }

    @Test
    fun `a certain match beside an uncertain one causes a question, the certain one first`() {
        assertEquals(Ask(certain.recognitions + uncertain.recognitions), clean(uncertain, certain))
    }

    @Test
    fun `uncertain matches are offered with the plain text last`() {
        assertEquals(Ask(uncertain.recognitions + plainRecognitionOf(" some text ")), clean(uncertain))
    }

    @Test
    fun `an uncertain match is never applied, even with nothing beside it`() {
        val unsure = InventedRecogniser("unsure", false)
        val outcome = TextCleaner(listOf(unsure), fallback = silent).clean(ClipboardText("some text"), preferencesWith())
        assertEquals(Ask(unsure.recognitions), outcome)
    }

    @Test
    fun `text that nothing recognises is cleaned as plain text`() {
        assertEquals(Apply(plainRecognitionOf("some text")), clean(silent))
    }

    @Test
    fun `the order of recognisers changes nothing`() {
        val recognisers = listOf(certain, alsoCertain, uncertain)
        val outcomes = recognisers.flatMap { first ->
            (recognisers - first).flatMap { second ->
                (recognisers - first - second).map { third -> clean(first, second, third) }
            }
        }
        assertEquals(6, outcomes.size)
        assertEquals(setOf(Ask(alsoCertain.recognitions + certain.recognitions + uncertain.recognitions)), outcomes.toSet())
    }

    @Test
    fun `a kind set to ask first causes a question even when certain`() {
        val preferences = preferencesWith(handling(certain, KindHandling.ASK_FIRST))
        assertEquals(Ask(certain.recognitions), clean(certain, preferences = preferences))
    }

    @Test
    fun `plain text set to ask first causes a question`() {
        val preferences = preferencesWith(handling(plainText, KindHandling.ASK_FIRST))
        assertEquals(Ask(listOf(plainRecognitionOf("some text"))), clean(silent, preferences = preferences))
    }

    @Test
    fun `a kind left alone still gets the core cleaning`() {
        val preferences = preferencesWith(handling(certain, KindHandling.LEAVE_ALONE))
        assertEquals(Apply(plainRecognitionOf("some text")), clean(certain, preferences = preferences))
    }

    @Test
    fun `plain text left alone is trimmed and its options are not applied`() {
        val removeBrackets = PlainTextRecogniser.brackets to PlainTextRecogniser.REMOVE
        val leftAlone = preferencesWith(removeBrackets, handling(plainText, KindHandling.LEAVE_ALONE))
        assertEquals(Apply(plainRecognitionOf("(a)")), clean(text = " (a) ", preferences = leftAlone))
        assertEquals(Apply(plainRecognitionOf("a")), clean(text = " (a) ", preferences = preferencesWith(removeBrackets)))
    }

    @Test
    fun `text that is clean already is still delivered when it came from elsewhere or had formatting`() {
        val formatted = ClipboardText("some text", hasFormatting = true)
        assertEquals(Apply(plainRecognitionOf("some text")), clean(silent, source = formatted))
    }

    @Test
    fun `an interrupted cleaning stops, so that a closed window does not leave screen text in use`() {
        Thread.currentThread().interrupt()
        assertThrows(InterruptedException::class.java) { clean(silent) }
        assertFalse(Thread.interrupted())
    }

    @Test
    fun `text that is clean already says so and keeps its other forms`() {
        assertEquals(NothingToClean(plainRecognitionOf("some text")), clean(silent, text = "some text"))
    }

    @Test
    fun `blank text has nothing to offer`() {
        assertEquals(NothingToClean(null), clean(silent, text = " \n "))
    }

    @Test
    fun `text over the limit is refused before anything reads it`() {
        assertEquals(TooLong, clean(silent, text = "a".repeat(NormalisedText.MAXIMUM_LENGTH + 1)))
        assertFalse(silent.wasAsked)
    }

    @Test
    fun `two recognisers cannot claim one kind`() {
        assertThrows(IllegalArgumentException::class.java) { clean(certain, InventedRecogniser("certain")) }
    }

    @Test
    fun `every kind together cleans a number, asks about a sentence and leaves an invalid number as text`() {
        fun defaultsOf(text: String): Pair<String?, List<String>> {
            val outcome = TextCleaner.withEveryKind().clean(ClipboardText(text), preferencesWith())
            val recognitions = when (outcome) {
                is Apply -> listOf(outcome.recognition)
                is Ask -> outcome.recognitions
                is NothingToClean -> listOfNotNull(outcome.recognition)
                is TooLong -> emptyList()
            }
            return outcome::class.simpleName to recognitions.map { recognition -> recognition.forms.first().text }
        }
        assertEquals("Apply" to listOf("07400123456"), defaultsOf("+44 (0)7400 123456"))
        assertEquals("NothingToClean" to listOf("07400123456"), defaultsOf("07400123456"))
        assertEquals("Ask" to listOf("07400123456", "Call 07400 123456"), defaultsOf("Call 07400 123456"))
        assertEquals("NothingToClean" to listOf("01632 960123"), defaultsOf("01632 960123"))
        assertEquals("Apply" to listOf("01632 960123"), defaultsOf(" 01632\u00a0960123"))
    }
}
