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
        ) + DEVELOPER_SETTINGS,
    ),
    Developer(
        "developer",
        R.string.elora_settings_developer,
        listOf(
            R.string.pref_key_account_category,
            R.string.pref_key_sync_debug,
            R.string.pref_key_elora_category_general,
            R.string.pref_key_privacy_security_category,
            R.string.pref_key_elora_category_ironfox,
            R.string.pref_key_addons,
            R.string.pref_key_link_sharing,
            R.string.pref_key_open_links_in_apps,
            R.string.pref_key_downloads,
            R.string.pref_key_rate,
            R.string.pref_key_about,
        ),
    ),
    Privacy(
        "privacy",
        R.string.elora_privacy_more,
        listOf(
            R.string.pref_key_account_category,
            R.string.pref_key_sync_debug,
            R.string.pref_key_elora_category_general,
            R.string.pref_key_advanced,
            R.string.pref_key_elora_category_about,
            // Advanced mode opens IronFox's settings in parts, see EloraAdvancedSection
            R.string.pref_key_elora_category_ironfox,
            // These have their own row on EloraFox's Privacy & Security page
            R.string.pref_key_private_browsing,
            R.string.pref_key_doh_settings,
            R.string.pref_key_passwords,
            R.string.pref_key_credit_cards,
            R.string.pref_key_site_permissions,
            R.string.pref_key_delete_browsing_data,
            R.string.pref_key_delete_browsing_data_on_quit_preference,
        ),
    );

    /** Leaves only this section on the screen, plus the preference with the key [keep], if any. */
    fun applyTo(fragment: PreferenceFragmentCompat, keep: String?, showDebugTools: Boolean) {
        val keys = hidden.map { fragment.getString(it) }.toMutableList()
        if ((this == General || this == Developer) && !showDebugTools) {
            // Without Mozilla's secret settings, which a few taps on the logo in About unlock until the app restarts,
            // the About category would be an empty title
            keys += fragment.getString(R.string.pref_key_elora_category_about)
        }
        keys.filter { it != keep }.forEach { fragment.findPreference<Preference>(it)?.isVisible = false }
        if (this == Developer) {
            // Firefox hides this until a few taps on the logo in About. It is harmless
            fragment.findPreference<Preference>(fragment.getString(R.string.pref_key_enable_gecko_logs))?.isVisible =
                true
        }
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

/** Settings for people who build or test the browser, or fine-tune add-ons: only in Advanced mode. */
private val DEVELOPER_SETTINGS =
    listOf(
        R.string.pref_key_install_local_addon,
        R.string.pref_key_override_amo_collection,
        R.string.pref_key_firefox_labs,
        R.string.pref_key_leakcanary,
        R.string.pref_key_remote_improvements,
        R.string.pref_key_remote_debugging,
        R.string.pref_key_enable_gecko_logs,
        R.string.pref_key_local_network_access,
    )
