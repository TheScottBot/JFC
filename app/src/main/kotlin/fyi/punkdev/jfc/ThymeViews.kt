package fyi.punkdev.jfc

import android.content.Context
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView

/** The parts that the panel and the settings screen are built from. */
class ThymeViews(private val context: Context) {
    fun text(style: Int, words: CharSequence): TextView = TextView(context, null, 0, style).apply {
        text = words
        layoutParams = spaced()
    }

    /** The heading of a new part of the page, set apart from what is above it. */
    fun sectionHeading(words: CharSequence): TextView = text(R.style.ThymeHeading, words).apply {
        (layoutParams as LinearLayout.LayoutParams).topMargin = pixels(R.dimen.panel_padding)
    }

    fun button(words: CharSequence, onPress: () -> Unit): Button = Button(context, null, 0, R.style.ThymeButton).apply {
        text = words
        layoutParams = spaced()
        setOnClickListener { onPress() }
    }

    /** A button with two lines, which reads better from the edge than centred. */
    fun detailedButton(words: CharSequence, onPress: () -> Unit): Button = button(words, onPress).apply {
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
    }

    fun choice(): RadioButton = RadioButton(context, null, 0, R.style.ThymeButton).apply {
        id = View.generateViewId()
        // Beside the text and not in Android's own place for it, which is hard against the edge.
        buttonDrawable = null
        setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.choice_mark, 0, 0, 0)
        compoundDrawablePadding = pixels(R.dimen.spacing)
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setTextColor(context.getColorStateList(R.color.choice_text))
        // The saved settings decide what is ticked, not what was ticked when the screen was last drawn.
        isSaveEnabled = false
        isClickable = true
        isFocusable = true
        layoutParams = spaced()
    }

    /** A main line with a smaller one under it, which is dimmer except on the selected fill. */
    fun twoLines(main: String, detail: String, isSelected: Boolean): CharSequence =
        SpannableStringBuilder(main).append("\n").append(detail).apply {
            val detailStart = main.length + 1
            setSpan(RelativeSizeSpan(DETAIL_SIZE), detailStart, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (!isSelected) {
                val dimmed = ForegroundColorSpan(context.getColor(R.color.dim_text))
                setSpan(dimmed, detailStart, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

    private fun spaced() = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
        topMargin = pixels(R.dimen.spacing)
    }

    private fun pixels(dimension: Int): Int = context.resources.getDimensionPixelSize(dimension)

    companion object {
        private const val DETAIL_SIZE = 0.85f
        private const val MAXIMUM_LINES = 4

        /** Keeps copied text, which can be 10,000 characters, from filling the panel. */
        fun TextView.shortened(): TextView = apply {
            maxLines = MAXIMUM_LINES
            ellipsize = TextUtils.TruncateAt.END
        }

        /** Keeps this clear of the system bars, a display cutout and the keyboard. */
        fun View.keepClearOfSystemBars() {
            setOnApplyWindowInsetsListener { view, insets ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val covered = insets.getInsets(
                        WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime(),
                    )
                    view.setPadding(covered.left, covered.top, covered.right, covered.bottom)
                } else {
                    @Suppress("DEPRECATION")
                    view.setPadding(
                        insets.systemWindowInsetLeft,
                        insets.systemWindowInsetTop,
                        insets.systemWindowInsetRight,
                        insets.systemWindowInsetBottom,
                    )
                }
                insets
            }
        }
    }
}
