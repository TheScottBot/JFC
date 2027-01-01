package fyi.punkdev.jfc.cleaning

import fyi.punkdev.jfc.cleaning.OneTimeCodeRecogniser.Companion.MESSAGE
import fyi.punkdev.jfc.cleaning.OneTimeCodeRecogniser.Companion.content
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory

/** The messages are invented, in the layouts that the record for CP3 lists. */
class OneTimeCodeRecogniserTest {
    private val recogniser = OneTimeCodeRecogniser()

    private fun found(code: String, message: String) =
        RecogniserCase(message, message, listOf(Expected(code, message)))

    @TestFactory
    fun `the one code in a message is found`() = testsFor(
        recogniser,
        isSensitive = true,
        listOf(
            found("123456", "Your verification code is 123456."),
            found("123456", "123456 is your Invented Shop code"),
            found("123456", "G-123456 is your verification code."),
            found("123456", "Use OTP 123456 to log in. Do not share it. It expires in 10 minutes."),
            found("123456", "Your one-time passcode: 123 456"),
            found("123456", "Your code is 123-456"),
            found("1234", "Your PIN is 1234"),
            found("AB12CD", "Your security code is AB12CD"),
            found("1234567890", "One time password 1234567890"),
            found("123456", "Your code is 123456.\n\n@example.com #123456"),
            found("123456", "<#> Your code is 123456\nFA+9qCX9VSu"),
            found("123456", "Your code is 123456. Questions? Call 0121 234 5678 or see https://example.com/help2030"),
            found("123456", "Your code is 123456. Asked for from 2001:1234:5678:9999:a999:1111:2222:3333"),
            found("1234", "Code:1234"),
            found("123456", "Passcode 123456 to pay £1,250.00 at 12:45 on 01/12/2027 with the card ending 9876"),
        ),
    )

    @TestFactory
    fun `the whole message can be the default`() = testsFor(
        recogniser,
        isSensitive = true,
        listOf(
            RecogniserCase(
                "whole message",
                " Your code is 123456 ",
                listOf(Expected("Your code is 123456", "123456")),
                mapOf(content to MESSAGE),
            ),
        ),
    )

    @TestFactory
    fun `a likely mistake is not certain`(): List<DynamicTest> {
        val longText = "Your code is 123456. " + "Invented words. ".repeat(40).trim()
        return testsFor(
            recogniser,
            isSensitive = true,
            listOf(
                RecogniserCase("a year", "I wrote this code in 2019", listOf(Expected("2019", "I wrote this code in 2019").butUncertain())),
                RecogniserCase("a text too long for a message", longText, listOf(Expected("123456", longText).butUncertain())),
            ),
        )
    }

    @TestFactory
    fun `what is not one code is left alone`() = testsFor(
        recogniser,
        isSensitive = true,
        mapOf(
            "two candidates" to "Your code is 123456 or 654321",
            "no code word" to "Your table is 123456",
            "no number" to "Your code is on its way",
            "a bare number" to "123456",
            "three digits" to "Your code is 123",
            "eleven digits" to "Your code is 12345678901",
            "a sort code" to "Sort code 123456",
            "a postcode" to "Postcode 90210",
            "a discount code" to "Discount code SAVE20",
            "a word that only contains one" to "Decoder 123456",
            "nothing" to "",
        ).map { (name, written) -> RecogniserCase(name, written, emptyList()) },
    )
}
