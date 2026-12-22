/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import androidx.annotation.StringRes
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import org.mozilla.fenix.R

/**
 * ELORAFOX: the parts of Firefox's long settings list (preferences.xml) that open from EloraFox's main settings screen.
 *
 * @property id The value of the [ARGUMENT] argument.
 * @property title The title of the page.
 * @property hidden The preferences and categories that belong to another part, or have their own row on the main screen.
 */
enum class EloraSettingsSection(val id: String, @StringRes val title: Int, private val hidden: List<Int>) {
    General(
        "general",
        R.string.elora_settings_general,
        listOf(
            R.string.pref_key_privacy_security_category,
            R.string.pref_key_elora_category_ironfox,
            R.string.pref_key_search_settings,
            R.string.pref_key_home,
            R.string.pref_key_customize,
            R.string.pref_key_about,
        ),
    ),
    Privacy(
        "privacy",
        R.string.elora_settings_privacy,
        listOf(
            R.string.pref_key_account_category,
            R.string.pref_key_sync_debug,
            R.string.pref_key_elora_category_general,
            R.string.pref_key_advanced,
            R.string.pref_key_elora_category_about,
        ),
    );

    /** Leaves only this section on the screen, plus the preference with the key [keep], if any. */
    fun applyTo(fragment: PreferenceFragmentCompat, keep: String?, showDebugTools: Boolean) {
        val keys = hidden.map { fragment.getString(it) }.toMutableList()
        if (this == General && !showDebugTools) {
            // Without the debugging tools, the About category would be an empty title
            keys += fragment.getString(R.string.pref_key_elora_category_about)
        }
        keys.filter { it != keep }.forEach { fragment.findPreference<Preference>(it)?.isVisible = false }
        if (this == Privacy) {
            // The page already has this title
            fragment
                .findPreference<Preference>(fragment.getString(R.string.pref_key_privacy_security_category))
                ?.layoutResource = R.layout.preference_category_empty
        }
    }

    companion object {
        const val ARGUMENT = "elora_section"

        fun find(id: String?) = entries.find { it.id == id }
    }
}
