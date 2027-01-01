package fyi.punkdev.jfc.cleaning

import java.text.DecimalFormatSymbols
import java.util.Currency
import java.util.Locale

/** Finds one amount with a currency beside it. Which marks a place writes comes from Java. */
class PriceRecogniser : Recogniser {
    override val kind = KIND
    override val options = listOf(locale, decimalMark, symbol)

    private class Price(val written: String, val minus: String, val before: String, val number: String, val after: String) {
        val currency = before.ifEmpty { after }.trim()

        /** "TOP 10" and "ALL 5" are words, but they are written just as "EUR 10" is. */
        val couldBeWords = before.trim() in currencies && number.all(Char::isDigit)
    }

    override fun recognise(capturedText: NormalisedText, preferences: CleaningPreferences): List<Recognition> {
        val text = capturedText.text.trim()
        val placeLocale = localeFrom(preferences)
        val localMark = localMarkOf(placeLocale)
        val price = pricesIn(text, placeLocale).take(2).toList().singleOrNull() ?: return emptyList()
        val isPart = price.written != text
        if (isPart && price.couldBeWords) return emptyList()
        val reading = AmountReader.read(price.number, localMark, placesOf(price.currency)) ?: return emptyList()
        val isCertain = reading.isCertain && !isPart && !price.couldBeWords
        return reading.amounts.map { amount ->
            Recognition(
                kind,
                original = price.written,
                forms = formsOf(amount, price, preferences, localMark),
                isCertain = isCertain,
                isSensitive = false,
                isPart = isPart,
            )
        }
    }

    override fun exampleFor(option: CleaningOption, preferences: CleaningPreferences): String = "\u00A31,234.50"

    /** The chosen mark and symbol first, then the rest. A whole number has no mark, so it has half as many. */
    private fun formsOf(amount: Amount, price: Price, preferences: CleaningPreferences, localMark: Char): List<CleanedForm> {
        val mark = when (preferences.choiceFor(decimalMark)) {
            STOP -> '.'
            COMMA -> ','
            else -> localMark
        }
        val isWhole = amount.fraction.isEmpty()
        val forms = listOf(false, true).flatMap { hasSymbol ->
            listOf('.' to STOP, ',' to COMMA).sortedByDescending { (character, _) -> character == mark }
                .map { (character, name) ->
                    val number = amount.written(character)
                    if (hasSymbol) CleanedForm(if (isWhole) WITH_SYMBOL else "$name-$WITH_SYMBOL", price.minus + price.before + number + price.after)
                    else CleanedForm(if (isWhole) NUMBER else name, price.minus + number)
                }
        }.distinct()
        val isSymbolKept = preferences.choiceFor(symbol) == KEEP
        return forms.sortedByDescending { form -> form.identifier.endsWith(WITH_SYMBOL) == isSymbolKept }
    }

    private fun pricesIn(text: String, placeLocale: Locale): Sequence<Price> {
        // A place can write its own currency in letters, such as kr.
        val localSymbol = localSymbolOf(placeLocale)
        val currency = "(?:[A-Z]{0,3}\\p{Sc}|[A-Z]{3}" + (localSymbol?.let { name -> "|${Regex.escape(name)}" } ?: "") + ")"
        val pattern = Regex(
            "(?<![\\p{L}\\p{N}.,])($MINUS ?)?(?:($currency ?)($MINUS)?($DIGITS)$NO_CENTS|($DIGITS)$NO_CENTS( ?$currency))(?![\\p{L}\\p{N}])",
        )
        return pattern.findAll(text).mapNotNull { match ->
            val (firstMinus, before, laterMinus, numberAfter, numberBefore, after) = match.destructured
            val price = Price(
                match.value,
                minus = if ((firstMinus + laterMinus).isEmpty()) "" else "-",
                before,
                number = numberAfter + numberBefore,
                after,
            )
            price.takeIf { found -> isCurrency(found.currency, localSymbol) }
        }
    }

    private fun isCurrency(written: String, localSymbol: String?): Boolean =
        written in currencies || written == localSymbol || written.any { character -> character.category == CharCategory.CURRENCY_SYMBOL }

    private fun placesOf(currency: String): Int =
        currencies[codesOfSymbols[currency] ?: currency]?.defaultFractionDigits?.takeIf { places -> places >= 0 } ?: USUAL_PLACES

    private fun localeFrom(preferences: CleaningPreferences): Locale {
        val choice = preferences.choiceFor(locale)
        return if (choice == FROM_PHONE) preferences.phoneLocale else Locale.forLanguageTag(choice)
    }

    /** Some places have a mark of their own, which only belongs among digits of their own. */
    private fun localMarkOf(placeLocale: Locale): Char =
        if (DecimalFormatSymbols.getInstance(placeLocale).decimalSeparator == ',') ',' else '.'

    private fun localSymbolOf(placeLocale: Locale): String? = try {
        Currency.getInstance(placeLocale)?.getSymbol(placeLocale)?.takeIf { name -> name.isNotBlank() }
    } catch (_: IllegalArgumentException) {
        null // Not a country, or one with no currency.
    }

    companion object {
        val KIND = ContentKind("price")

        const val FROM_PHONE = "from-phone"
        const val MATCH_LOCALE = "match-locale"
        const val STOP = "full-stop"
        const val COMMA = "comma"
        const val REMOVE = "remove"
        const val KEEP = "keep"
        const val NUMBER = "number"
        const val WITH_SYMBOL = "with-symbol"

        private const val USUAL_PLACES = 2
        private val currencies = Currency.getAvailableCurrencies().associateBy { currency -> currency.currencyCode }

        // The symbols of currencies that have no decimal places. Java has no list to look a symbol up in.
        private val codesOfSymbols = mapOf("\u00A5" to "JPY", "\uFFE5" to "JPY", "\u20A9" to "KRW", "\u20AB" to "VND")

        private const val MINUS = "[-\u2212]"
        private const val NO_CENTS = "(?:[.,][-\u2013\u2014]{1,2})?"

        // A space or an apostrophe only counts before three digits, as it can also end the number.
        private const val DIGITS = "[0-9]++(?:(?:[.,]|[ '\u2019](?=[0-9]{3}(?![0-9])))[0-9]++)*+"

        /** Every place Java knows, without the script some are listed with, as that does not change the marks. */
        val locale = CleaningOption(
            "price-locale",
            listOf(FROM_PHONE) + Locale.getAvailableLocales()
                .filter { place -> place.language.isNotEmpty() && place.country.isNotEmpty() }
                .map { place -> "${place.language}-${place.country}" }
                .distinct().sorted(),
        )
        val decimalMark = CleaningOption("price-decimal-mark", listOf(MATCH_LOCALE, STOP, COMMA))
        val symbol = CleaningOption("price-symbol", listOf(REMOVE, KEEP))
    }
}
