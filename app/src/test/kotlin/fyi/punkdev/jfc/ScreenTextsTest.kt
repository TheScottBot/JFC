package fyi.punkdev.jfc

import fyi.punkdev.jfc.cleaning.TextSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScreenTextsTest {
    private class PartDouble(
        override val text: CharSequence?,
        override val parts: List<ScreenPart> = emptyList(),
        override val isVisible: Boolean = true,
    ) : ScreenPart

    @Test
    fun `text is read in the order it is drawn, window by window`() {
        val nested = PartDouble("first", listOf(PartDouble("second", listOf(PartDouble("third"))), PartDouble("fourth")))
        assertEquals(listOf("first", "second", "third", "fourth", "fifth"), ScreenTexts.readFrom(listOf(nested, PartDouble("fifth"))))
    }

    @Test
    fun `hidden parts, everything inside them, and blank text are left out`() {
        val hidden = PartDouble("hidden", listOf(PartDouble("inside hidden")), isVisible = false)
        val screen = PartDouble(null, listOf(hidden, PartDouble(" \n"), PartDouble("shown")))
        assertEquals(listOf("shown"), ScreenTexts.readFrom(listOf(screen)))
    }

    @Test
    fun `reading stops one past the limit, so that the screen is refused and not cut short`() {
        val screen = PartDouble(null, List(TextSource.MAXIMUM_TEXTS * 2) { PartDouble("text") })
        assertEquals(TextSource.MAXIMUM_TEXTS + 1, ScreenTexts.readFrom(listOf(screen)).size)
    }

    @Test
    fun `a very deep screen does not run out of stack`() {
        val deep = (1..100_000).fold(PartDouble("deepest")) { inner, _ -> PartDouble(null, listOf(inner)) }
        assertEquals(listOf("deepest"), ScreenTexts.readFrom(listOf(deep)))
    }
}
