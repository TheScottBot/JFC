package fyi.punkdev.jfc.cleaning

import fyi.punkdev.jfc.cleaning.PlainTextRecogniser.Companion.JOIN
import fyi.punkdev.jfc.cleaning.PlainTextRecogniser.Companion.REMOVE
import fyi.punkdev.jfc.cleaning.PlainTextRecogniser.Companion.STRAIGHTEN
import fyi.punkdev.jfc.cleaning.PlainTextRecogniser.Companion.brackets
import fyi.punkdev.jfc.cleaning.PlainTextRecogniser.Companion.lineBreaks
import fyi.punkdev.jfc.cleaning.PlainTextRecogniser.Companion.quotes
import org.junit.jupiter.api.TestFactory

class PlainTextRecogniserTest {
    private fun case(
        name: String,
        captured: String,
        vararg texts: String,
        choices: Map<CleaningOption, String> = emptyMap(),
    ) = RecogniserCase(name, captured, listOf(Expected(*texts)), choices)

    private val quoted = "\u201cIt\u2019s (here)\u201d"

    @TestFactory
    fun `plain text`() = testsFor(
        PlainTextRecogniser(),
        isSensitive = false,
        listOf(
            case("the ends are trimmed and inner spaces stay", " \n two  words\t", "two  words", "twowords"),
            case("one word needs no second form", " word ", "word"),
            case("a number invalid at home is offered without spaces", "01632 960123", "01632 960123", "01632960123"),
            RecogniserCase("only whitespace is nothing", " \n\t ", emptyList()),
            RecogniserCase("empty is nothing", "", emptyList()),
            case("everything optional is kept by default", "$quoted\nend", "$quoted\nend", "\u201cIt\u2019s(here)\u201dend"),
            case("brackets go, and what they held stays", "a (b) [c] {d}", "a b c d", "abcd", choices = mapOf(brackets to REMOVE)),
            case(
                "brackets at the ends leave no space behind",
                "( a )",
                "a",
                choices = mapOf(brackets to REMOVE),
            ),
            case(
                "smart quotes are straightened",
                "\u2018a\u2019 \u201cb\u201d \u201ec\u201f \u201ad\u201b",
                "'a' \"b\" \"c\" 'd'",
                "'a'\"b\"\"c\"'d'",
                choices = mapOf(quotes to STRAIGHTEN),
            ),
            case(
                "line breaks of every sort join with one space",
                "one \r\n two\n\n\nthree\u2028four",
                "one two three four",
                "onetwothreefour",
                choices = mapOf(lineBreaks to JOIN),
            ),
            RecogniserCase(
                "only brackets is nothing once they are removed",
                "( )",
                emptyList(),
                mapOf(brackets to REMOVE),
            ),
        ),
    )
}
