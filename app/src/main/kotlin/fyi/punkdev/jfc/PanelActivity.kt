package fyi.punkdev.jfc

import android.app.Activity
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import fyi.punkdev.jfc.cleaning.CleaningPreferences
import fyi.punkdev.jfc.cleaning.ClipboardReading
import fyi.punkdev.jfc.cleaning.ClipboardText
import fyi.punkdev.jfc.cleaning.GivenText
import fyi.punkdev.jfc.cleaning.Notice
import fyi.punkdev.jfc.cleaning.Origin
import fyi.punkdev.jfc.cleaning.SingleText
import fyi.punkdev.jfc.cleaning.SwipeAction
import fyi.punkdev.jfc.cleaning.SwipeDecision
import fyi.punkdev.jfc.cleaning.TextCleaner

/** The panel over another app, for every way in but the corner swipe. */
abstract class PanelActivity : Activity(), PanelHost {
    protected val presenter by lazy { PanelPresenter(this, this) }
    protected val clipboard by lazy { ClipboardDestination(getSystemService(ClipboardManager::class.java)) }

    override fun onCreate(savedState: Bundle?) {
        super.onCreate(savedState)
        setContentView(presenter.view)
        presenter.begin(showsReading = false)
    }

    override fun close() = finish()

    /** Once it is out of sight its text is let go of, and it would be out of date on coming back. */
    override fun onStop() {
        super.onStop()
        finish()
    }

    override fun onDestroy() {
        presenter.end()
        super.onDestroy()
    }
}

/** Cleans the clipboard, for the tile. */
class ClipboardActivity : PanelActivity() {
    /** The tile was pressed again before the panel closed. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        presenter.begin(showsReading = false)
        if (presenter.view.hasWindowFocus()) focusGained()
    }

    override fun focusGained() {
        if (presenter.isDecided) return
        val reading = clipboard.readOriginal(System.currentTimeMillis())
        presenter.decide(clipboard) { cleaner, preferences -> decide(reading, cleaner, preferences) }
    }

    private fun decide(reading: ClipboardReading?, cleaner: TextCleaner, preferences: CleaningPreferences): SwipeDecision {
        if (reading == null) return SwipeDecision(SwipeAction.NOTHING, emptyList(), emptyList())
        val source = ClipboardText(reading.text, reading.hasFormatting)
        return SingleText(cleaner).decide(source, Origin.CLIPBOARD, reading.isSensitive, preferences)
    }
}

/** Cleans text that another app shared or has selected. */
class HandedTextActivity : PanelActivity() {
    override fun focusGained() {
        if (presenter.isDecided) return
        val handed = HandedText.from(
            intent.action,
            intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false),
        ) { name -> intent.getCharSequenceExtra(name)?.toString() } ?: return finish()
        val isReplaced = handed.origin == Origin.REPLACED_SELECTION
        // What is on the clipboard is only read so that Undo can put it back.
        if (!isReplaced) clipboard.readOriginal(System.currentTimeMillis())
        presenter.decide(if (isReplaced) SelectionDestination(this) else clipboard) { cleaner, preferences ->
            if (handed.text == null) SwipeDecision(SwipeAction.NOTHING, emptyList(), listOf(Notice.TEXT_MISSING))
            else SingleText(cleaner).decide(GivenText(handed.text, isReplaced), handed.origin, isSensitive = false, preferences)
        }
    }
}

/** Puts the result in place of the selection, in the app it came from. The clipboard is left alone. */
private class SelectionDestination(private val activity: Activity) : TextDestination {
    override val closesPanel = true

    override fun deliver(text: String, isSensitive: Boolean) {
        activity.setResult(Activity.RESULT_OK, Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, text))
        Journal.note("replaced the selection, length ${text.length}")
        activity.finish()
    }

    override fun restoreOriginal(): Boolean = false
}
