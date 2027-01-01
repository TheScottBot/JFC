package fyi.punkdev.jfc.cleaning

import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberType
import fyi.punkdev.jfc.cleaning.PhoneNumberRecogniser.Companion.DOUBLE_ZERO
import fyi.punkdev.jfc.cleaning.PhoneNumberRecogniser.Companion.PLUS
import fyi.punkdev.jfc.cleaning.PhoneNumberRecogniser.Companion.foreignFormat
import fyi.punkdev.jfc.cleaning.PhoneNumberRecogniser.Companion.format
import fyi.punkdev.jfc.cleaning.PhoneNumberRecogniser.Companion.homeCountry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class PhoneNumberRecogniserTest {
    private val recogniser = PhoneNumberRecogniser()
    private val britishMobile = Expected("07400123456", "+447400123456", "00447400123456")
    private val britishLandline = Expected("01212345678", "+441212345678", "00441212345678")
    private val americanFromAbroad = Expected("+12015550123", "0012015550123")

    @Test
    fun `the numbers in these tests are the library's own examples`() {
        val library = PhoneNumberUtil.getInstance()
        val examples = mapOf(
            "+447400123456" to library.getExampleNumberForType("GB", PhoneNumberType.MOBILE),
            "+441212345678" to library.getExampleNumberForType("GB", PhoneNumberType.FIXED_LINE),
            "+12015550123" to library.getExampleNumberForType("US", PhoneNumberType.FIXED_LINE),
            "+447797712345" to library.getExampleNumberForType("JE", PhoneNumberType.MOBILE),
            "+390212345678" to library.getExampleNumberForType("IT", PhoneNumberType.FIXED_LINE),
        )
        for ((number, example) in examples) assertEquals(number, library.format(example, PhoneNumberFormat.E164))
    }

    @TestFactory
    fun `every way of writing a home number is cleaned`() = testsFor(
        recogniser,
        isSensitive = false,
        listOf(
            "07400 123456", "07400123456", " 07400\u00a0123\u2009456\n", "07400-123-456", "(07400) 123456", "+44 7400 123456",
            "+44 (0)7400 123456", "+44 (0) 7400 123 456", "0044 7400 123456", "\u202a+44 7400 123456\u202c",
        ).map { captured -> RecogniserCase(captured.trim(), captured, listOf(britishMobile)) },
    )

    @TestFactory
    fun `formats and countries`() = testsFor(
        recogniser,
        isSensitive = false,
        listOf(
            RecogniserCase(
                "the plus format",
                "07400 123456",
                listOf(Expected("+447400123456", "07400123456", "00447400123456")),
                mapOf(format to PLUS),
            ),
            RecogniserCase(
                "the double zero format",
                "07400 123456",
                listOf(Expected("00447400123456", "07400123456", "+447400123456")),
                mapOf(format to DOUBLE_ZERO),
            ),
            RecogniserCase("a foreign number never loses its country code", "+1 201-555-0123", listOf(americanFromAbroad)),
            RecogniserCase(
                "a foreign number in the double zero format",
                "+1 201-555-0123",
                listOf(Expected("0012015550123", "+12015550123")),
                mapOf(foreignFormat to DOUBLE_ZERO),
            ),
            RecogniserCase(
                "the main format applies to foreign numbers too unless it is the home one",
                "+1 201-555-0123",
                listOf(Expected("0012015550123", "+12015550123")),
                mapOf(format to DOUBLE_ZERO, foreignFormat to PLUS),
            ),
            RecogniserCase(
                "the chosen home country wins over the phone's",
                "(201) 555-0123",
                listOf(Expected("2015550123", "+12015550123", "0012015550123")),
                mapOf(homeCountry to "US"),
            ),
            RecogniserCase(
                "a Jersey number shares the British country code, so it is not foreign",
                "+44 7797 712345",
                listOf(Expected("07797712345", "+447797712345", "00447797712345")),
            ),
            RecogniserCase(
                "an Italian number keeps the zero that belongs to it",
                "+39 02 1234 5678",
                listOf(Expected("+390212345678", "00390212345678")),
            ),
            RecogniserCase("no known home country leaves only full numbers", "07400 123456", emptyList(), phoneRegion = null),
            RecogniserCase(
                "a full number needs no home country",
                "+1 201-555-0123",
                listOf(americanFromAbroad),
                phoneRegion = null,
            ),
        ),
    )

    @TestFactory
    fun `numbers that need a question`() = testsFor(
        recogniser,
        isSensitive = false,
        listOf(
            RecogniserCase("an extension", "0121 234 5678 ext. 89", listOf(britishLandline.butUncertain())),
            RecogniserCase("a number in a sentence", "Call 07400 123456 today", listOf(britishMobile.butUncertain())),
            RecogniserCase(
                "two numbers",
                "07400 123456 or 0121 234 5678",
                listOf(britishMobile.butUncertain(), britishLandline.butUncertain()),
            ),
            RecogniserCase(
                "the same number twice counts once",
                "07400 123456 or +44 7400 123456",
                listOf(britishMobile.butUncertain()),
            ),
        ),
    )

    @TestFactory
    fun `text that is not a phone number`() = testsFor(
        recogniser,
        isSensitive = false,
        listOf("01632 960123", "12/03/1984", "14:30", "1,234.50", "hello", "").map { captured ->
            RecogniserCase("'$captured'", captured, emptyList())
        },
    )

    @Test
    fun `any country the library supports can be home`() {
        assertTrue(homeCountry.choices.containsAll(listOf("GB", "IE", "DE", "US", "JP")))
        assertEquals(homeCountry.choices.drop(1).sorted(), homeCountry.choices.drop(1))
    }
}
