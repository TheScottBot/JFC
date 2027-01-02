package fyi.punkdev.jfc.cleaning

/**
 * Reads the ClearURLs file, and JFC's own additions to it, and applies them to a link. Its rules that block whole sites are ignored, and so are the
 * referral tags it lists. What no rule removes stays byte for byte.
 */
class TrackingRules private constructor(private val sites: List<Site>) {
    /** The rules of one site, or of every site. The patterns are only built when they are first needed. */
    private class Site(
        address: String,
        exceptions: List<String>,
        redirects: List<String>,
        rawRules: List<String>,
        parameterRules: List<String>,
    ) {
        private val address by lazy { patternOf(address) }
        private val exceptions by lazy { exceptions.map(::patternOf) }
        private val redirects by lazy { redirects.map(::patternOf) }
        private val rawRules by lazy { rawRules.map(::patternOf) }
        private val parameterRules by lazy { parameterRules.map(::patternOf) }

        fun covers(link: String): Boolean =
            address.containsMatchIn(link) && exceptions.none { exception -> exception.containsMatchIn(link) }

        fun targetOf(link: String): String? = redirects.firstNotNullOfOrNull { redirect ->
            redirect.find(link)?.groups?.get(1)?.let { captured ->
                // What follows an equals sign is a parameter, which is encoded once more than a link is.
                targetFrom(captured.value, isParameter = link.getOrNull(captured.range.first - 1) == '=')
            }
        }

        fun withoutTracking(link: String): String {
            val shortened = rawRules.fold(link) { text, rule -> text.replace(rule, "") }
            val beforeFragment = shortened.substringBefore('#')
            val address = beforeFragment.substringBefore('?')
            return address +
                withoutTracking(beforeFragment.substring(address.length), ::isTracking) +
                // A name alone is a place on the page.
                withoutTracking(shortened.substring(beforeFragment.length)) { part -> '=' in part && isTracking(part) }
        }

        /** [section] begins with its question mark or hash, which goes when nothing is left after it. */
        private fun withoutTracking(section: String, isTracking: (String) -> Boolean): String {
            val parts = section.drop(1).split('&')
            val keptParts = parts.filterNot(isTracking)
            return when (keptParts.size) {
                parts.size -> section
                0 -> ""
                else -> section.take(1) + keptParts.joinToString("&")
            }
        }

        private fun isTracking(part: String): Boolean {
            val name = part.substringBefore('=')
            if (name.isEmpty() || name.length > LONGEST_NAME) return false
            val names = listOfNotNull(name, PercentCodes.decoded(name))
            return parameterRules.any { rule -> names.any { written -> rule.matches(written) } }
        }
    }

    /** Applies the rules until none has anything left to do, as the target of a redirect has rules of its own. */
    fun cleaned(link: String): String {
        var currentLink = link
        repeat(MOST_STEPS) {
            currentLink = sites.firstNotNullOfOrNull { site -> changedBy(site, currentLink) } ?: return currentLink
        }
        return currentLink
    }

    private fun changedBy(site: Site, link: String): String? {
        if (!site.covers(link)) return null
        return (site.targetOf(link) ?: site.withoutTracking(link)).takeIf { result -> result != link }
    }

    companion object {
        // The second is laid out like the first, and holds what ClearURLs does not know yet.
        private val files = listOf("/clearurls/data.min.json", "/tracking/extra.json")
        private const val MOST_STEPS = 50
        private const val MOST_ENCODINGS = 5

        // Longer than any name a rule is meant for, and short enough that no rule is slow on it.
        private const val LONGEST_NAME = 200

        private val scheme = Regex("https?://", RegexOption.IGNORE_CASE)
        private val bareHost = Regex("[\\p{L}\\p{N}-]+(?:\\.[\\p{L}\\p{N}-]+)+(?=[/?#:]|$)")
        private val control = Regex("\\p{Cntrl}")

        /** The files inside the app. Read once, when the first link is cleaned. */
        val bundled: TrackingRules by lazy { TrackingRules(files.flatMap { file -> sitesIn(textOf(file)) }) }

        private fun textOf(file: String): String {
            val stream = checkNotNull(TrackingRules::class.java.getResourceAsStream(file)) { "no $file" }
            return stream.bufferedReader().use { reader -> reader.readText() }
        }

        /** Throws [IllegalArgumentException] when [file] is not laid out as the ClearURLs file is. */
        fun from(file: String): TrackingRules = TrackingRules(sitesIn(file))

        private fun sitesIn(file: String): List<Site> {
            val providers = (JsonReader.read(file) as? Map<*, *>)?.get("providers") as? Map<*, *>
            requireNotNull(providers) { "no providers" }
            return providers.map { (name, provider) ->
                require(provider is Map<*, *>) { "$name is not an object" }
                Site(
                    address = requireNotNull(provider["urlPattern"] as? String) { "$name has no address" },
                    exceptions = provider.patterns("exceptions"),
                    redirects = provider.patterns("redirections"),
                    rawRules = provider.patterns("rawRules"),
                    parameterRules = provider.patterns("rules"),
                )
            }
        }

        private fun Map<*, *>.patterns(name: String): List<String> {
            val list = requireNotNull(this[name] as? List<*>) { "no $name" }
            return list.map { pattern -> requireNotNull(pattern as? String) { "$name holds something else" } }
        }

        private fun patternOf(pattern: String): Regex = Regex(pattern, RegexOption.IGNORE_CASE)

        /** Undoes only the encoding the redirect added, as the target may have encoding of its own. */
        private fun targetFrom(captured: String, isParameter: Boolean): String? {
            var target = if (isParameter) PercentCodes.decoded(captured) ?: return null else captured
            repeat(MOST_ENCODINGS) {
                if (!isAddress(target)) target = PercentCodes.decoded(target) ?: return null
            }
            if (!isAddress(target) || control.containsMatchIn(target)) return null
            val link = if (scheme.matchesAt(target, 0)) target else "https://$target"
            return link.replace(" ", "%20")
        }

        private fun isAddress(text: String): Boolean {
            val hostStart = scheme.matchAt(text, 0)?.value?.length ?: 0
            return bareHost.matchesAt(text, hostStart)
        }
    }
}
