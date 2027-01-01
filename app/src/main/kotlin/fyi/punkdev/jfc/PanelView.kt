package fyi.punkdev.jfc

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import fyi.punkdev.jfc.ThymeViews.Companion.keepClearOfSystemBars
import fyi.punkdev.jfc.ThymeViews.Companion.shortened
import fyi.punkdev.jfc.cleaning.CleanedForm
import fyi.punkdev.jfc.cleaning.NormalisedText
import fyi.punkdev.jfc.cleaning.Notice
import fyi.punkdev.jfc.cleaning.Origin
import fyi.punkdev.jfc.cleaning.Reading

/** What someone can do in the panel. */
interface PanelActions {
    fun choose(reading: Reading, form: CleanedForm)
    fun undo()
    fun openSettings()
    fun close()

    fun touched()

    /** A screen reader or a keyboard is moving through the panel. */
    fun usedWithoutTouch()

    fun focusGained()
}

/** Draws a [PanelState] at the bottom of the screen. Decides nothing. */
@SuppressLint("ViewConstructor") // Only ever made in code.
class PanelView(context: Context, private val actions: PanelActions) : FrameLayout(context) {
    private val views = ThymeViews(context)
    private val wording = Wording(context)
    private val panel: View
    private val status: TextView
    private val contents: LinearLayout
    private val undo: View

    init {
        LayoutInflater.from(context).inflate(R.layout.panel, this)
        panel = findViewById(R.id.panel)
        status = findViewById(R.id.status)
        contents = findViewById(R.id.contents)
        undo = findViewById(R.id.undo)
        undo.setOnClickListener { actions.undo() }
        findViewById<View>(R.id.settings).setOnClickListener { actions.openSettings() }
        findViewById<View>(R.id.close).setOnClickListener { actions.close() }
        setOnClickListener { actions.close() }
        // Close is there for a screen reader. The space around the panel would only be an unnamed button.
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        keepClearOfSystemBars()
        if (resources.configuration.fontScale >= LARGE_TEXT) stackButtons()
    }

    /** Side by side, large text would break in the middle of a word. */
    private fun stackButtons() {
        val buttons = findViewById<LinearLayout>(R.id.buttons)
        buttons.orientation = LinearLayout.VERTICAL
        for (index in 0 until buttons.childCount) {
            buttons.getChildAt(index).layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = resources.getDimensionPixelSize(R.dimen.spacing) }
        }
    }

    fun render(state: PanelState, restoredSettings: String?) {
        status.text = context.getString(statusOf(state))
        undo.visibility = if (state.canUndo) VISIBLE else GONE
        contents.removeAllViews()
        for (notice in state.notices) contents.addView(views.text(R.style.ThymeDescription, wordsFor(notice)))
        restoredSettings?.let { names ->
            contents.addView(views.text(R.style.ThymeDescription, context.getString(R.string.notice_restored, names)))
        }
        if (state.status == PanelStatus.CHOOSE) state.readings.forEach(::addReading)
        else state.readings.forEach { reading -> addForms(reading, state.chosenForm) }
    }

    /** Does nothing where animations are turned off: the panel would be gone at once, yet still take touches. */
    fun fadeOut(milliseconds: Long) {
        if (ValueAnimator.areAnimatorsEnabled()) panel.animate().alpha(0f).setDuration(milliseconds).withLayer()
    }

    fun showFully() {
        panel.animate().cancel()
        panel.alpha = 1f
    }

    /** Lets go of everything that was read. */
    fun clear() {
        status.text = null
        contents.removeAllViews()
    }

    private fun addReading(reading: Reading) {
        val recognition = reading.recognition
        val form = recognition.forms.first()
        val detail = wording.origin(reading) + "\n" + before(reading)
        val words = views.twoLines(shown(form.text, reading), detail, isSelected = false)
        contents.addView(views.detailedButton(words) { actions.choose(reading, form) }.shortened())
    }

    private fun addForms(reading: Reading, chosenForm: CleanedForm?) {
        contents.addView(views.text(R.style.ThymeLabel, wording.origin(reading)))
        contents.addView(views.text(R.style.ThymeLabel, before(reading)).shortened())
        val group = RadioGroup(context)
        for (form in reading.recognition.forms) {
            val isChosen = form == chosenForm
            val choice = views.choice()
            val label = wording.form(reading.recognition.kind.identifier, form.identifier)
            choice.text = views.twoLines(shown(form.text, reading), label, isChosen)
            choice.shortened()
            group.addView(choice)
            if (isChosen) group.check(choice.id)
            choice.setOnClickListener { if (!isChosen) actions.choose(reading, form) }
        }
        contents.addView(group)
    }

    private fun before(reading: Reading): String =
        context.getString(R.string.before, shown(reading.recognition.original, reading))

    private fun shown(text: String, reading: Reading): String =
        VisibleText.of(Masking.shown(text, reading.recognition.isSensitive, reading.recognition.disclosure))

    private fun statusOf(state: PanelState): Int = when (state.status) {
        PanelStatus.READING -> R.string.status_reading
        PanelStatus.COPIED -> when (state.readings.single().origin) {
            Origin.SCREEN -> R.string.status_copied_from_screen
            Origin.CLIPBOARD -> R.string.status_copied_from_clipboard
            Origin.SHARED -> R.string.status_copied_from_shared
            Origin.SELECTION, Origin.REPLACED_SELECTION -> R.string.status_copied_from_selection
        }
        PanelStatus.CHOOSE ->
            if (state.readings.all { reading -> reading.origin == Origin.REPLACED_SELECTION }) R.string.status_choose_replacement
            else R.string.status_choose
        PanelStatus.NOTHING_TO_CLEAN -> R.string.status_nothing_to_clean
        PanelStatus.UNDONE -> R.string.status_undone
        PanelStatus.UNDO_FAILED -> R.string.status_undo_failed
        PanelStatus.FAILED -> R.string.status_failed
    }

    private fun wordsFor(notice: Notice): String = when (notice) {
        Notice.SCREEN_WITHHELD -> context.getString(R.string.notice_screen_withheld)
        Notice.SCREEN_TURNED_OFF -> context.getString(R.string.notice_screen_turned_off)
        Notice.SCREEN_TOO_LONG -> context.getString(R.string.notice_screen_too_long)
        Notice.CLIPBOARD_TOO_LONG ->
            context.getString(R.string.notice_clipboard_too_long, NormalisedText.MAXIMUM_LENGTH)
        Notice.TEXT_TOO_LONG -> context.getString(R.string.notice_text_too_long, NormalisedText.MAXIMUM_LENGTH)
        Notice.TEXT_MISSING -> context.getString(R.string.notice_text_missing)
        Notice.CLIPBOARD_UNREAD -> context.getString(R.string.notice_clipboard_unread)
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) actions.focusGained()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        actions.touched()
        return super.dispatchTouchEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Volume and the like are buttons of the phone, and say nothing about how the panel is used.
        if (!event.isSystem) actions.usedWithoutTouch()
        return super.dispatchKeyEvent(event)
    }

    override fun onRequestSendAccessibilityEvent(child: View, event: AccessibilityEvent): Boolean {
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED) actions.usedWithoutTouch()
        return super.onRequestSendAccessibilityEvent(child, event)
    }

    private companion object {
        const val LARGE_TEXT = 1.5f
    }
}
