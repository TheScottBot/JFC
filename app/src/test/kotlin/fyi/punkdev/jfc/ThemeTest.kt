package fyi.punkdev.jfc

import java.io.File
import kotlin.math.pow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** WCAG AA contrast for every pairing the panel and settings use. */
class ThemeTest {
    private val theme = File("theme/thyme.json").readText()

    private fun luminanceOf(token: String): Double {
        val colour = checkNotNull(Regex("\"$token\": \"#([0-9a-f]{6})\"").find(theme)) { token }.groupValues[1]
        val channels = colour.chunked(2).map { hexadecimal -> hexadecimal.toInt(16) / 255.0 }
            .map { channel -> if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2]
    }

    private fun contrastBetween(one: String, other: String): Double {
        val (darker, lighter) = listOf(luminanceOf(one), luminanceOf(other)).sorted()
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun `text has a contrast of at least four and a half`() {
        val pairings = listOf("primary_text", "secondary_text", "dim_text").map { text -> text to "panel_fill" } +
            ("selection_text" to "selection_fill")
        for ((text, background) in pairings) assertTrue(contrastBetween(text, background) >= 4.5, "$text on $background")
    }

    @Test
    fun `borders and dividers have a contrast of at least three`() {
        for (line in listOf("outline_colour", "divider_colour")) assertTrue(contrastBetween(line, "panel_fill") >= 3.0, line)
    }

    @Test
    fun `the sum itself is right`() = assertEquals(1.0, contrastBetween("panel_fill", "selection_text"), 0.0001)
}
