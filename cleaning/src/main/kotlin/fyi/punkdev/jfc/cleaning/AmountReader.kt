package fyi.punkdev.jfc.cleaning

/** An amount without thousands separators. [fraction] is empty for a whole number. */
data class Amount(val whole: String, val fraction: String) {
    fun written(decimalMark: Char): String = if (fraction.isEmpty()) whole else "$whole$decimalMark$fraction"
}

/** What a written number can mean. Two amounts, or one that is not certain, have to be asked about. */
data class AmountReading(val amounts: List<Amount>, val isCertain: Boolean)

/** Tells thousands separators from decimal marks. A wrong guess is an error of a thousand times. */
object AmountReader {
    private const val GROUP = 3
    private val spaceOrApostrophe = Regex("[ '\u2019]")
    private val groupSizes = 2..GROUP // India writes groups of two before the last one.

    /**
     * Reads [written] as someone would who writes [localMark] before decimals, in a currency that has
     * [currencyPlaces] of them. Returns null for what is not a number.
     */
    fun read(written: String, localMark: Char, currencyPlaces: Int): AmountReading? {
        val number = written.replace(spaceOrApostrophe, "")
        val marks = number.filterNot(Char::isDigit)
        val lastMark = marks.lastOrNull() ?: return AmountReading(listOf(Amount(number, "")), isCertain = true)
        if (marks.length > 1 && marks.all { mark -> mark == lastMark }) {
            return wholeFrom(number.split(lastMark))?.let { whole -> AmountReading(listOf(Amount(whole, "")), isCertain = true) }
        }

        val fraction = number.substringAfterLast(lastMark)
        val beforeMark = number.substringBeforeLast(lastMark)
        // With both marks present, the last is the decimal mark, so it cannot be a thousands separator too.
        if (lastMark in beforeMark) return null
        val whole = wholeFrom(beforeMark.split('.', ',')) ?: return null
        val decimal = Amount(whole, fraction)

        val couldBeThousands = marks.length == 1 && number == written && fraction.length == GROUP &&
            whole.length <= GROUP && !whole.startsWith('0')
        val thousands = Amount(whole + fraction, "")
        return when {
            couldBeThousands && lastMark != localMark && currencyPlaces < GROUP ->
                AmountReading(listOf(thousands), isCertain = true)
            couldBeThousands && (lastMark != localMark || fraction.length > currencyPlaces) ->
                AmountReading(listOf(thousands, decimal), isCertain = false)
            else -> AmountReading(listOf(decimal), isCertain = fraction.length <= currencyPlaces)
        }
    }

    private fun wholeFrom(groups: List<String>): String? {
        val laterGroups = groups.drop(1)
        val isGrouped = laterGroups.isEmpty() ||
            (groups.first().length in 1..GROUP && laterGroups.last().length == GROUP &&
                laterGroups.all { group -> group.length in groupSizes })
        return if (isGrouped) groups.joinToString("") else null
    }
}
