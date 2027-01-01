package fyi.punkdev.jfc.cleaning

import com.google.i18n.phonenumbers.PhoneNumberMatch
import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat
import com.google.i18n.phonenumbers.Phonenumber.PhoneNumber

/** Every dialling rule comes from libphonenumber. This only strips punctuation and swaps the plus for 00. */
class PhoneNumberRecogniser : Recogniser {
    override val kind = KIND
    override val options = listOf(format, homeCountry, foreignFormat)

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        val candidateText = capturedText.text.trim()
        val homeRegion = homeRegionFrom(preferences)
        val matches = library.findNumbers(candidateText, homeRegion).toList()
        return matches
            .distinctBy { match -> internationalForm(match.number()) }
            .map { match ->
                Recognition(
                    kind,
                    original = match.rawString(),
                    forms = formsOf(match.number(), homeRegion, preferences),
                    // No format can hold an extension, so losing one is for the user to accept.
                    isCertain = (capturedText.isExcerpt || match.covers(candidateText)) && !match.number().hasExtension(),
                    isSensitive = false,
                    isPart = !match.covers(candidateText),
                )
            }
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String {
        val homeRegion = homeRegionFrom(preferences)
        if (option != foreignFormat) {
            library.getExampleNumber(homeRegion)?.let { homeNumber ->
                return library.format(homeNumber, PhoneNumberFormat.NATIONAL)
            }
        }
        val isAmericanHome = library.getCountryCodeForRegion(homeRegion) == library.getCountryCodeForRegion("US")
        val foreignNumber = library.getExampleNumber(if (isAmericanHome) "GB" else "US")
        return library.format(foreignNumber, PhoneNumberFormat.INTERNATIONAL)
    }

    private fun homeRegionFrom(preferences: CleaningPreferences): String? {
        val chosenCountry = preferences.choiceFor(homeCountry)
        return if (chosenCountry == FROM_PHONE) preferences.phoneRegion else chosenCountry
    }

    private fun formsOf(number: PhoneNumber, homeRegion: String?, preferences: CleaningPreferences): List<CleanedForm> {
        val internationalForm = internationalForm(number)
        val fullForms = listOf(
            CleanedForm(PLUS, internationalForm),
            CleanedForm(DOUBLE_ZERO, internationalForm.replaceFirst("+", "00")),
        )
        // Places that share a country code, such as Jersey and the United Kingdom, also share the 0 form.
        // Anywhere else, dropping the country code would make it a different number.
        val isHomeNumber = homeRegion != null && number.countryCode == library.getCountryCodeForRegion(homeRegion)
        val forms = if (isHomeNumber) listOf(CleanedForm(ZERO, nationalForm(number))) + fullForms else fullForms

        val chosenFormat = preferences.choiceFor(format)
        val defaultFormat =
            if (chosenFormat == ZERO && !isHomeNumber) preferences.choiceFor(foreignFormat) else chosenFormat
        return forms.sortedByDescending { form -> form.identifier == defaultFormat }
    }

    private fun internationalForm(number: PhoneNumber): String = library.format(number, PhoneNumberFormat.E164)

    private fun nationalForm(number: PhoneNumber): String {
        val numberWithoutExtension = PhoneNumber().mergeFrom(number).clearExtension()
        return SeparatorRemover.digitsOnly(library.format(numberWithoutExtension, PhoneNumberFormat.NATIONAL))
    }

    private fun PhoneNumberMatch.covers(text: String): Boolean = start() == 0 && end() == text.length

    companion object {
        val KIND = ContentKind("phone-number")

        const val ZERO = "0"
        const val PLUS = "+"
        const val DOUBLE_ZERO = "00"
        const val FROM_PHONE = "from-phone"

        private val library = PhoneNumberUtil.getInstance()

        val format = CleaningOption("phone-number-format", listOf(ZERO, PLUS, DOUBLE_ZERO))
        val homeCountry =
            CleaningOption("phone-number-home-country", listOf(FROM_PHONE) + library.supportedRegions.sorted())
        val foreignFormat = CleaningOption("phone-number-foreign-format", listOf(PLUS, DOUBLE_ZERO))
    }
}
