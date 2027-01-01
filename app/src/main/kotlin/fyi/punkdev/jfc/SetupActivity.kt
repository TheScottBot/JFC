package fyi.punkdev.jfc

import android.app.Activity
import android.app.role.RoleManager
import android.app.voiceinteraction.VoiceInteractionManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import fyi.punkdev.jfc.ThymeViews.Companion.keepClearOfSystemBars

/** Says what the corner swipe does and opens the settings that only the phone's owner can change. */
class SetupActivity : Activity() {
    override fun onCreate(savedState: Bundle?) {
        super.onCreate(savedState)
        setContentView(R.layout.setup)
        findViewById<View>(R.id.setup_page).keepClearOfSystemBars()
        onPress(R.id.setup_assistant_button) { openFirstOf(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)) }
        onPress(R.id.setup_text_button, ::openScreenTextSetting)
        // Neither action is a documented part of Android, so a phone may lack them. Settings itself is the way back.
        onPress(R.id.setup_swipe_button) { openFirstOf(Intent("com.android.settings.GESTURE_NAVIGATION_SETTINGS")) }
        onPress(R.id.setup_power_button) { openFirstOf(Intent("android.settings.ACTION_POWER_MENU_SETTINGS")) }
        onPress(R.id.setup_finish, ::finish)
    }

    override fun onResume() {
        super.onResume()
        val isAssistant = isAssistant()
        say(R.id.setup_assistant_state, if (isAssistant) R.string.setup_assistant_done else R.string.setup_assistant_needed)
        say(
            R.id.setup_text_state,
            when {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN -> R.string.setup_text_unknown
                isAssistant && canReadScreenText() -> R.string.setup_text_done
                else -> R.string.setup_text_needed
            },
        )
    }

    private fun isAssistant(): Boolean = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_ASSISTANT)

    /** From Android 17 an assistant may ask for this itself. Otherwise it is on the page that chooses the assistant. */
    private fun openScreenTextSetting() =
        openFirstOf(screenTextRequest(), Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))

    private fun canReadScreenText(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            getSystemService(VoiceInteractionManager::class.java).canReadScreenContext()

    /** The page that asks for screen text, where Android has one and would show it. */
    private fun screenTextRequest(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN || !isAssistant()) return null
        val voiceInteraction = getSystemService(VoiceInteractionManager::class.java)
        val canAsk = voiceInteraction.readScreenContextRequestState ==
            VoiceInteractionManager.READ_SCREEN_CONTEXT_REQUEST_STATE_REQUESTABLE
        return if (canAsk) voiceInteraction.createRequestReadScreenContextIntent() else null
    }

    private fun openFirstOf(vararg intents: Intent?) {
        for (intent in intents.filterNotNull() + Intent(Settings.ACTION_SETTINGS)) {
            try {
                // For a result because Android refuses the screen text request otherwise. onResume shows the new state.
                @Suppress("DEPRECATION")
                startActivityForResult(intent, 0)
                return
            } catch (refusal: ActivityNotFoundException) {
                Journal.warn("no page for ${intent.action}: ${refusal.javaClass.simpleName}")
            } catch (refusal: SecurityException) {
                Journal.warn("page refused for ${intent.action}: ${refusal.javaClass.simpleName}")
            }
        }
    }

    private fun onPress(identifier: Int, action: () -> Unit) =
        findViewById<View>(identifier).setOnClickListener { action() }

    private fun say(identifier: Int, words: Int) = findViewById<TextView>(identifier).setText(words)
}
