/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import androidx.annotation.StringRes
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import org.mozilla.fenix.R

/**
 * ELORAFOX: the parts of IronFox's long settings list (ironfox_preferences.xml) that open from the Advanced mode, and
 * the updates, which open from the Basic mode.
 *
 * @property id The value of the [EloraSettingsSection.ARGUMENT] argument.
 * @property title The title of the page.
 * @property shown The settings on the page. Everything else is hidden.
 */
enum class EloraAdvancedSection(
    val id: String,
    @StringRes val title: Int,
    private val shown: List<Int>,
) {
    JavaScript(
        "javascript",
        R.string.elora_advanced_javascript,
        listOf(
            R.string.pref_key_javascript_enabled,
            R.string.pref_key_jit_enabled,
            R.string.pref_key_jit_trusted_principals_enabled,
            R.string.pref_key_wasm_enabled,
            R.string.pref_key_webgl_disabled,
            R.string.pref_key_svg_enabled,
        ),
    ),
    Fingerprinting(
        "fingerprinting",
        R.string.elora_advanced_fingerprinting,
        listOf(
            R.string.pref_key_fpp_overrides_ironfox_enabled,
            R.string.pref_key_fpp_overrides_mozilla_enabled,
            R.string.pref_key_fpp_overrides_ironfox_timezone_enabled,
            R.string.pref_key_fpp_overrides_ironfox_webgl_enabled,
            R.string.pref_key_spoof_english,
            R.string.pref_key_spoof_timezone,
            R.string.pref_key_referer_policy,
            R.string.pref_key_referer_policy_always,
            R.string.pref_key_referer_policy_base_domains_match,
            R.string.pref_key_referer_policy_hosts_match,
            R.string.pref_key_website_appearance_description,
            R.string.pref_key_prefers_light_color_scheme,
            R.string.pref_key_prefers_dark_color_scheme,
            R.string.pref_key_prefers_browser_color_scheme,
        ),
    ),
    BrowserSecurity(
        "security",
        R.string.elora_advanced_security,
        listOf(
            R.string.pref_key_xpinstall_enabled,
            R.string.pref_key_accessibility_enabled,
            R.string.pref_key_print_enabled,
            R.string.pref_key_pdfjs_disabled,
        ),
    ),
    Network(
        "network",
        R.string.elora_settings_network,
        listOf(
            R.string.pref_key_webrtc_enabled,
            R.string.pref_key_ipv6_enabled,
            R.string.pref_key_ironfox_ip_protection_enabled,
            R.string.pref_key_use_unifiedpush,
            R.string.pref_key_enable_unifiedpush,
        ),
    ),
    SitePermissions(
        "sites",
        R.string.elora_settings_sites,
        listOf(
            R.string.pref_key_ironfox_geo_provider_android_enabled,
            R.string.pref_key_ironfox_geo_provider_network_enabled,
            R.string.pref_key_media_autoplay_description,
            R.string.pref_key_autoplay_policy_sticky,
            R.string.pref_key_autoplay_policy_transient,
            R.string.pref_key_autoplay_policy_click_to_play,
        ),
    ),
    Data(
        "data",
        R.string.elora_settings_data,
        listOf(
            R.string.pref_key_ironfox_history_enabled,
            R.string.pref_key_cache_enabled,
            R.string.pref_key_always_use_private_browsing,
            R.string.pref_key_ironfox_fxa_enabled,
            R.string.pref_key_translations_enabled,
        ),
    ),
    Updates(
        "updates",
        R.string.updater_title,
        // How often it looks isn't shown: once a day is right for nearly everyone
        listOf(
            R.string.pref_key_updater_enabled,
            R.string.pref_key_updater_direct_downloads,
            R.string.pref_key_updater_auto_download,
            R.string.pref_key_updater_allow_insecure_http,
            R.string.pref_key_updater_status,
            R.string.pref_key_updater_check_now,
        ),
    );

    /** Hides the settings that belong to another section, and the category titles left with nothing below them. */
    fun applyTo(fragment: PreferenceFragmentCompat) {
        val keys = shown.map { fragment.getString(it) }.toSet()
        fragment.preferenceScreen.rows().filterIsInstance<PreferenceCategory>().forEach { category ->
            category.rows().filter { it.key !in keys }.forEach { it.isVisible = false }
            category.isVisible = category.rows().any { it.isVisible }
        }
    }

    private fun PreferenceGroup.rows(): List<Preference> = List(preferenceCount) { getPreference(it) }

    companion object {
        fun find(id: String?) = entries.find { it.id == id }
    }
}
