package fyi.punkdev.jfc

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import fyi.punkdev.jfc.ThymeViews.Companion.keepClearOfSystemBars
import fyi.punkdev.jfc.cleaning.CleanedForm
import fyi.punkdev.jfc.cleaning.CleaningPreferences
import fyi.punkdev.jfc.cleaning.ClipboardText
import fyi.punkdev.jfc.cleaning.Notice
import fyi.punkdev.jfc.cleaning.Origin
import fyi.punkdev.jfc.cleaning.Reading
import fyi.punkdev.jfc.cleaning.TextCleaner

/**
 * A made up screen for test/phone.sh to swipe on. In the debug app only, and only adb may open it.
 * Takes screen texts split by a bar, a text to put on the clipboard, and whether to show a keyboard or the clipboard.
 * The clipboard can hold a web address in place of a text. With a keyboard it can have a text typed already. It can also select a text for JFC to replace, or open what the tile opens.
 */
class InventedScreenActivity : Activity() {
    private val clipboard by lazy { getSystemService(ClipboardManager::class.java) }
    private val page by lazy { LinearLayout(this).apply { orientation = LinearLayout.VERTICAL } }

    override fun onCreate(savedState: Bundle?) {
        super.onCreate(savedState)
        intent.getStringExtra("clipboard")?.let { text ->
            ClipboardDestination(clipboard).deliver(text, isSensitive = intent.hasExtra("sensitive"))
        }
        intent.getStringExtra("address")?.let { address ->
            clipboard.setPrimaryClip(ClipData.newRawUri("", Uri.parse(address)))
        }
        for (line in intent.getStringExtra("texts").orEmpty().split("|")) {
            page.addView(TextView(this).apply { text = line })
        }
        if (intent.hasExtra("keyboard")) {
            page.addView(EditText(this).apply {
                id = View.generateViewId() // Android offers "Clean with JFC" only where there is one.
                setText(intent.getStringExtra("typed"))
                post { requestFocus() }
            })
        }
        intent.getStringExtra("selection")?.let { text ->
            val request = Intent(Intent.ACTION_PROCESS_TEXT).setClass(this, HandedTextActivity::class.java)
            startActivityForResult(request.putExtra(Intent.EXTRA_PROCESS_TEXT, text), 0)
        }
        if (intent.hasExtra("tile")) {
            startActivity(Intent(this, ClipboardActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        setContentView(
            if (intent.hasExtra("large-text")) largePanel()
            else ScrollView(this).apply {
                keepClearOfSystemBars()
                addView(page)
            },
        )
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val replacement = data?.getStringExtra(Intent.EXTRA_PROCESS_TEXT) ?: getString(R.string.nothing)
        page.addView(TextView(this).apply { text = getString(R.string.replaced, replacement) })
    }

    /** The panel with text at twice the size, without changing the phone's own setting. */
    private fun largePanel(): PanelView {
        val large = createConfigurationContext(Configuration(resources.configuration).apply { fontScale = 2f })
        val unused = object : PanelActions {
            override fun choose(reading: Reading, form: CleanedForm) = Unit
            override fun undo() = Unit
            override fun openSettings() = Unit
            override fun close() = finish()
            override fun touched() = Unit
            override fun usedWithoutTouch() = Unit
            override fun focusGained() = Unit
        }
        val recognitions = TextCleaner.withEveryKind()
            .clean(ClipboardText("07400 123456"), CleaningPreferences("GB")).recognitions
        val reading = Reading(recognitions.single(), Origin.SCREEN)
        return PanelView(ContextThemeWrapper(large, R.style.Thyme), unused).apply {
            val state = PanelState(
                PanelStatus.COPIED,
                listOf(reading),
                reading.recognition.forms.first(),
                notices = Notice.entries,
                canUndo = true,
            )
            render(state, restoredSettings = null)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || !intent.hasExtra("paste")) return
        page.removeAllViews()
        val pasted = ClipboardDestination(clipboard).readOriginal(System.currentTimeMillis())
        val pattern = if (pasted?.isSensitive == true) R.string.pasted_sensitive else R.string.pasted
        page.addView(TextView(this).apply { text = getString(pattern, pasted?.text) })
    }
}
