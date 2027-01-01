package fyi.punkdev.jfc

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface

/** One picture of the demonstration, and how long it stays. Positions are on the drawn phone's screen. */
data class DemoShot(
    val caption: String,
    val milliseconds: Int,
    val showsForm: Boolean = false,
    /** From 0 to 1, where there is a panel. */
    val panelOpacity: Float? = null,
    /** Where a finger has been. It is now at the last place. */
    val finger: List<Pair<Float, Float>> = emptyList(),
    val isPhoneFieldChosen: Boolean = false,
    val offersPaste: Boolean = false,
    val pasted: String = "",
    val showsCopy: Boolean = false,
)

/** The phone, the contact, the finger and the form around JFC's panel. All of it is drawn here and invented. */
class DemoScene(private val panel: DemoPanel) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(shot: DemoShot): Bitmap {
        val picture = Bitmap.createBitmap((WIDTH * SCALE).toInt(), (HEIGHT * SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        canvas.scale(SCALE, SCALE)
        canvas.drawColor(BACKDROP)
        canvas.box(0f, 0f, WIDTH, HEIGHT - CAPTION_HEIGHT, 44f, BEZEL)
        canvas.save()
        canvas.translate(BORDER, BORDER)
        canvas.clipPath(Path().apply { addRoundRect(0f, 0f, SCREEN_WIDTH, SCREEN_HEIGHT, 34f, 34f, Path.Direction.CW) })
        canvas.drawColor(PAPER)
        if (shot.showsForm) form(canvas, shot) else contact(canvas)
        statusBar(canvas)
        if (shot.showsCopy) copyPreview(canvas)
        shot.panelOpacity?.let { opacity ->
            canvas.save()
            canvas.scale(1 / SCALE, 1 / SCALE) // The panel is laid out in pixels.
            panel.draw(canvas, opacity)
            canvas.restore()
        }
        canvas.box(SCREEN_WIDTH / 2 - 54, SCREEN_HEIGHT - 12, 108f, 4f, 2f, INK)
        finger(canvas, shot.finger)
        canvas.restore()
        canvas.words(shot.caption, WIDTH / 2, HEIGHT - 21, 21f, CAPTION, isBold = true, align = Paint.Align.CENTER)
        return picture
    }

    private fun statusBar(canvas: Canvas) {
        canvas.words("09:41", 26f, 31f, 14f, INK, isBold = true)
        canvas.box(SCREEN_WIDTH - 50, 20f, 24f, 12f, 3f, INK)
    }

    private fun contact(canvas: Canvas) {
        circle(canvas, 62f, 92f, 32f, ACCENT)
        canvas.words("R", 62f, 103f, 30f, Color.WHITE, align = Paint.Align.CENTER)
        canvas.words(NAME, 112f, 102f, 27f, INK)
        canvas.box(16f, 144f, SCREEN_WIDTH - 32, 78f, 18f, CARD)
        canvas.words(DemoPanel.NUMBER, 36f, 181f, 23f, INK)
        canvas.words("Mobile", 36f, 205f, 15f, FAINT)
        for ((row, line) in listOf("Message", "Video call", "Share contact", "Add to favourites").withIndex()) {
            val top = 238f + row * 66
            canvas.box(16f, top, SCREEN_WIDTH - 32, 56f, 18f, CARD)
            circle(canvas, 46f, top + 28, 9f, ACCENT)
            canvas.words(line, 72f, top + 34, 17f, INK)
        }
    }

    private fun form(canvas: Canvas, shot: DemoShot) {
        canvas.words("Book a table", 24f, 102f, 29f, INK, isBold = true)
        canvas.words("Saturday, 7 pm, two people", 24f, 130f, 17f, FAINT)
        field(canvas, 166f, "Name", NAME, isChosen = false)
        field(canvas, 282f, "Phone number, starting with 0", shot.pasted, shot.isPhoneFieldChosen)
        if (shot.pasted.isNotEmpty()) tick(canvas, SCREEN_WIDTH - 52, FIELD_MIDDLE)
        val isReady = shot.pasted.isNotEmpty()
        canvas.box(24f, 392f, SCREEN_WIDTH - 48, 54f, 27f, if (isReady) ACCENT else DISABLED)
        canvas.words("Book", SCREEN_WIDTH / 2, 426f, 19f, Color.WHITE, isBold = true, align = Paint.Align.CENTER)
        if (shot.offersPaste) {
            canvas.box(262f, 254f, 92f, 44f, 22f, BEZEL)
            canvas.words("Paste", 308f, 282f, 18f, Color.WHITE, align = Paint.Align.CENTER)
        }
    }

    private fun field(canvas: Canvas, top: Float, label: String, value: String, isChosen: Boolean) {
        canvas.words(label, 24f, top + 14, 15f, if (isChosen) ACCENT else FAINT)
        canvas.box(24f, top + 24, SCREEN_WIDTH - 48, 54f, 12f, if (isChosen) ACCENT else LINE)
        canvas.box(26f, top + 26, SCREEN_WIDTH - 52, 50f, 10f, Color.WHITE)
        canvas.words(value, 40f, top + 59, 22f, INK)
        if (isChosen && value.isEmpty()) canvas.box(40f, top + 38, 2f, 27f, 1f, ACCENT)
    }

    private fun tick(canvas: Canvas, x: Float, y: Float) {
        circle(canvas, x, y, 12f, GOOD)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.6f
        paint.color = Color.WHITE
        canvas.drawPath(Path().apply { moveTo(x - 5.5f, y); lineTo(x - 1.5f, y + 4.5f); lineTo(x + 6, y - 4.5f) }, paint)
        paint.style = Paint.Style.FILL
    }

    /** Android's own preview of a copy, which JFC's panel leaves room for. */
    private fun copyPreview(canvas: Canvas) {
        canvas.box(16f, SCREEN_HEIGHT - 94, 168f, 58f, 16f, BEZEL)
        canvas.words(panel.copied, 32f, SCREEN_HEIGHT - 59, 18f, Color.WHITE)
    }

    private fun finger(canvas: Canvas, places: List<Pair<Float, Float>>) {
        for ((index, place) in places.withIndex()) {
            val isNow = index == places.lastIndex
            val colour = if (isNow) 0xE6F894F8.toInt() else 0x59F894F8
            circle(canvas, place.first, place.second, if (isNow) 24f else 13f, colour)
        }
    }

    private fun circle(canvas: Canvas, x: Float, y: Float, radius: Float, colour: Int) {
        paint.color = colour
        canvas.drawCircle(x, y, radius, paint)
    }

    private fun Canvas.box(left: Float, top: Float, width: Float, height: Float, radius: Float, colour: Int) {
        paint.color = colour
        drawRoundRect(left, top, left + width, top + height, radius, radius, paint)
    }

    private fun Canvas.words(
        words: String,
        x: Float,
        baseline: Float,
        size: Float,
        colour: Int,
        isBold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT,
    ) {
        paint.color = colour
        paint.textSize = size
        paint.textAlign = align
        paint.typeface = if (isBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        drawText(words, x, baseline, paint)
    }

    companion object {
        const val SCALE = 1.5f
        const val SCREEN_WIDTH = 412f
        const val SCREEN_HEIGHT = 776f
        const val NAME = "Robin Example"
        const val FIELD_MIDDLE = 333f
        private const val BORDER = 10f
        private const val CAPTION_HEIGHT = 58f
        private const val WIDTH = SCREEN_WIDTH + 2 * BORDER
        private const val HEIGHT = SCREEN_HEIGHT + 2 * BORDER + CAPTION_HEIGHT

        private const val BACKDROP = 0xFF12131C.toInt()
        private const val CAPTION = 0xFFF894F8.toInt()
        private const val BEZEL = 0xFF2C2F4B.toInt()
        private const val PAPER = 0xFFF4F5FB.toInt()
        private const val CARD = 0xFFE4E6F3.toInt()
        private const val INK = 0xFF20222E.toInt()
        private const val FAINT = 0xFF5D6072.toInt()
        private const val LINE = 0xFF9A9DB2.toInt()
        private const val DISABLED = 0xFFA9ACC0.toInt()
        private const val ACCENT = 0xFF4A5BC4.toInt()
        private const val GOOD = 0xFF2E8B57.toInt()
    }
}
