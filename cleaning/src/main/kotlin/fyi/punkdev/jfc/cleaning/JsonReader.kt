package fyi.punkdev.jfc.cleaning

/**
 * Reads the JSON that the ClearURLs file uses: objects, lists, strings, true and false. Anything else is refused.
 * Java has no reader of its own, and Android's cannot be used here.
 */
internal class JsonReader private constructor(private val text: String) {
    private var position = 0

    private fun value(): Any = when (next()) {
        '{' -> buildMap {
            forEachUntil('}') {
                require(next() == '"') { "a name was expected at $position" }
                val name = string()
                require(next() == ':') { "a colon was expected at $position" }
                put(name, value())
            }
        }
        '[' -> buildList { forEachUntil(']') { add(value()) } }
        '"' -> string()
        't' -> true.also { expect("rue") }
        'f' -> false.also { expect("alse") }
        else -> throw IllegalArgumentException("not understood at $position")
    }

    private fun forEachUntil(end: Char, readItem: () -> Unit) {
        if (peek() == end) {
            position++
            return
        }
        while (true) {
            readItem()
            val separator = next()
            if (separator == end) return
            require(separator == ',') { "a comma was expected at $position" }
        }
    }

    private fun string(): String = buildString {
        while (true) {
            when (val character = take()) {
                '"' -> return@buildString
                '\\' -> append(escaped(take()))
                else -> append(character)
            }
        }
    }

    private fun escaped(character: Char): Char = when (character) {
        '"', '\\', '/' -> character
        'n' -> '\n'
        't' -> '\t'
        'r' -> '\r'
        'b' -> '\b'
        'f' -> '\u000C'
        'u' -> String(CharArray(4) { take() }).toInt(16).toChar()
        else -> throw IllegalArgumentException("unknown escape at $position")
    }

    private fun expect(rest: String) {
        for (character in rest) require(take() == character) { "not understood at $position" }
    }

    private fun next(): Char {
        peek()
        return take()
    }

    private fun peek(): Char? {
        while (position < text.length && text[position].isWhitespace()) position++
        return text.getOrNull(position)
    }

    private fun take(): Char {
        require(position < text.length) { "the text ends too soon" }
        return text[position++]
    }

    companion object {
        /** Throws [IllegalArgumentException] for anything it does not understand, including text after the end. */
        fun read(text: String): Any {
            val reader = JsonReader(text)
            return reader.value().also { require(reader.peek() == null) { "more text at ${reader.position}" } }
        }
    }
}
