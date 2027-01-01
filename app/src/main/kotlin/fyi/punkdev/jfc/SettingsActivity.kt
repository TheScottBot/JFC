package fyi.punkdev.jfc

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import fyi.punkdev.jfc.ThymeViews.Companion.keepClearOfSystemBars
import fyi.punkdev.jfc.cleaning.CleaningOption
import fyi.punkdev.jfc.cleaning.CleaningPreferences
import fyi.punkdev.jfc.cleaning.OptionExample
import fyi.punkdev.jfc.cleaning.OptionExamples
import java.text.Collator

/** Every setting, built from what the recognisers offer. Names no kind, so a new one needs no change here. */
class SettingsActivity : Activity() {
    private val setup by lazy { CleaningSetup(this) }
    private val examples by lazy { OptionExamples(setup.cleaner) }
    private val views by lazy { ThymeViews(this) }
    private val wording by lazy { Wording(this) }
    private val refreshers = mutableListOf<(CleaningPreferences) -> Unit>()
    private lateinit var restoredNotice: TextView

    override fun onCreate(savedState: Bundle?) {
        super.onCreate(savedState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = resources.getDimensionPixelSize(R.dimen.panel_padding)
            setPadding(padding, padding, padding, padding)
        }
        page.addView(views.text(R.style.ThymeHeading, getString(R.string.app_name)))
        restoredNotice = views.text(R.style.ThymeDescription, "").apply {
            visibility = View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        page.addView(restoredNotice)
        page.addView(views.button(getString(R.string.open_setup), ::openSetup))
        for (section in setup.sections) {
            page.addView(views.sectionHeading(wording.section(section.identifier)))
            for (option in section.options) {
                page.addView(views.text(R.style.ThymeSubheading, wording.option(option)))
                page.addView(if (option.choices.size > MOST_CHOICES_SHOWN) listButtonFor(option) else groupFor(option))
            }
        }
        page.addView(views.button(getString(R.string.reset), ::askToReset))
        setContentView(ScrollView(this).apply {
            keepClearOfSystemBars()
            addView(page)
        })
        openSetupOnFirstRun()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val loaded = setup.settings.load()
        if (loaded.restoredOptions.isNotEmpty()) {
            val names = loaded.restoredOptions.joinToString(transform = wording::option)
            restoredNotice.text = getString(R.string.notice_restored, names)
            restoredNotice.visibility = View.VISIBLE
        }
        for (refresher in refreshers) refresher(loaded.preferences)
    }

    private fun save(option: CleaningOption, choice: String) {
        keep { setup.settings.choose(option, choice) }
        refresh()
    }

    /** Returns whether [change] was saved, and says so when it was not. */
    private fun keep(change: () -> Unit): Boolean = try {
        change()
        true
    } catch (failure: SettingNotSaved) {
        Journal.warn("setting not saved: ${failure.message}")
        say(R.string.not_saved)
        false
    }

    private fun say(words: Int) = Toast.makeText(this, words, Toast.LENGTH_LONG).show()

    private fun groupFor(option: CleaningOption): View {
        val group = RadioGroup(this)
        val buttons = option.choices.associateWith { choice ->
            views.choice().also { button ->
                group.addView(button)
                button.setOnClickListener { save(option, choice) }
            }
        }
        refreshers += { preferences ->
            val chosen = preferences.choiceFor(option)
            group.check(buttons.getValue(chosen).id)
            for ((choice, button) in buttons) describe(button, option, choice, preferences, isSelected = choice == chosen)
        }
        return group
    }

    /** An option with too many choices to show at once, such as a country, opens a list instead. */
    private fun listButtonFor(option: CleaningOption): View {
        var currentPreferences = CleaningPreferences(null)
        val button = views.detailedButton("") { openList(option, currentPreferences) }
        refreshers += { preferences ->
            currentPreferences = preferences
            describe(button, option, preferences.choiceFor(option), preferences, isSelected = false)
        }
        return button
    }

    private fun openList(option: CleaningOption, preferences: CleaningPreferences) {
        // The default comes first, and the rest in the order of the phone's own language.
        val names = option.choices.drop(1).associateWith { choice -> wording.choice(option, choice) }
        val choices = option.choices.take(1) + names.keys.sortedWith(compareBy(Collator.getInstance(), names::getValue))
        val chosen = choices.indexOf(preferences.choiceFor(option))
        val adapter = object : ArrayAdapter<String>(this, R.layout.list_choice, choices) {
            override fun getView(position: Int, recycledView: View?, parent: ViewGroup): View =
                super.getView(position, recycledView, parent).also { row ->
                    describe(row as TextView, option, choices[position], preferences, isSelected = position == chosen)
                }
        }
        AlertDialog.Builder(this)
            .setTitle(wording.option(option))
            .setSingleChoiceItems(adapter, chosen) { dialogue, position ->
                save(option, choices[position])
                dialogue.dismiss()
            }
            .show()
    }

    private fun describe(
        view: TextView,
        option: CleaningOption,
        choice: String,
        preferences: CleaningPreferences,
        isSelected: Boolean,
    ) {
        val name = wording.choice(option, choice)
        if (option == SettingsLayout.panelClosing) {
            view.text = name
            return
        }
        val example = examples.exampleOf(option, choice, preferences)
        view.text = views.twoLines(name, shown(example), isSelected)
        view.contentDescription = "$name. ${spoken(example)}"
    }

    private fun shown(example: OptionExample): String =
        getString(
            if (example.isAsked) R.string.example_asked else R.string.example,
            VisibleText.of(example.before),
            VisibleText.of(example.after),
        )

    private fun spoken(example: OptionExample): String =
        getString(
            if (example.isAsked) R.string.example_asked_spoken else R.string.example_spoken,
            example.before,
            example.after,
        )

    private fun askToReset() {
        AlertDialog.Builder(this)
            .setMessage(R.string.reset_question)
            .setPositiveButton(R.string.reset_confirm) { _, _ ->
                if (keep(setup.settings::reset)) say(R.string.reset_done)
                refresh()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openSetup() = startActivity(Intent(this, SetupActivity::class.java))

    private fun openSetupOnFirstRun() {
        val firstRun = getSharedPreferences("first-run", Context.MODE_PRIVATE)
        if (firstRun.getBoolean(SETUP_SEEN, false)) return
        firstRun.edit().putBoolean(SETUP_SEEN, true).apply()
        openSetup()
    }

    private companion object {
        const val MOST_CHOICES_SHOWN = 6
        const val SETUP_SEEN = "setup-seen"
    }
}
