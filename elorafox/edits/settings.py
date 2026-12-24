"""ELORAFOX: the main settings screen, with Firefox's long settings list split into the sections it opens.

The screens themselves are in fenix-overlay (app/elorafox/browser/settings).
"""
from paths import FENIX, FENIX_RES

EDITS = {
    FENIX_RES + "color/material_switch_track_tint.xml": [
        ("""    <item android:color="?attr/colorTertiary" android:state_checked="true" />
""", """    <item android:color="?attr/colorPrimary" android:state_checked="true" /> <!-- ELORAFOX: the accent color -->
"""),
    ],
    FENIX_RES + "color/account_settings_switch_track_tint.xml": [
        ("""    <item android:color="?attr/colorTertiary" android:state_checked="true" />
""", """    <item android:color="?attr/colorPrimary" android:state_checked="true" /> <!-- ELORAFOX: the accent color -->
"""),
    ],
    FENIX_RES + "values/styles.xml": [
        ("""    <style name="PreferenceSectionHeader" parent="AcornHeadline8">
        <item name="android:textColor">?colorOnSurface</item>
""", """    <style name="PreferenceSectionHeader" parent="AcornHeadline8">
        <item name="android:textColor">?colorPrimary</item> <!-- ELORAFOX: like the other settings pages -->
"""),
    ],
    FENIX_RES + "navigation/nav_graph.xml": [
        ("""        android:id="@+id/action_global_settingsFragment"
        app:destination="@id/settingsFragment" />
""", """        android:id="@+id/action_global_settingsFragment"
        app:destination="@id/eloraSettingsFragment" />
"""),
        ("""    <fragment
        android:id="@+id/settingsFragment"
""", """    <!-- ELORAFOX: the main settings screen; settingsFragment shows the sections with many settings -->
    <fragment
        android:id="@+id/eloraSettingsFragment"
        android:name="app.elorafox.browser.settings.EloraSettingsFragment"
        android:label="@string/settings_title" />

    <fragment
        android:id="@+id/settingsFragment"
"""),
    ],
    FENIX + "GlobalDirections.kt": [
        ("""        NavGraphDirections.actionGlobalSettingsFragment(),
        R.id.settingsFragment,
""", """        NavGraphDirections.actionGlobalSettingsFragment(),
        R.id.eloraSettingsFragment, // ELORAFOX
"""),
    ],
    FENIX_RES + "xml/preferences.xml": [
        ("""        <androidx.preference.Preference
            android:key="@string/pref_key_passwords"
            app:iconSpaceReserved="false"
            android:title="@string/preferences_passwords_logins_and_passwords_2" />

        <androidx.preference.Preference
            android:key="@string/pref_key_email_masks"
            android:title="@string/preferences_email_masks"
            app:iconSpaceReserved="false"
            app:isPreferenceVisible="false" />

        <androidx.preference.Preference
            app:iconSpaceReserved="false"
            android:key="@string/pref_key_credit_cards"
            android:title="@string/preferences_credit_cards_2" />

""", """        <!-- ELORAFOX: passwords, email masks and payment methods moved to Privacy & Security -->
"""),
        ("""        <androidx.preference.Preference
            android:key="@string/pref_key_site_permissions"
""", """        <!-- ELORAFOX: moved here from General -->
        <androidx.preference.Preference
            android:key="@string/pref_key_passwords"
            app:iconSpaceReserved="false"
            android:title="@string/preferences_passwords_logins_and_passwords_2" />

        <androidx.preference.Preference
            android:key="@string/pref_key_email_masks"
            android:title="@string/preferences_email_masks"
            app:iconSpaceReserved="false"
            app:isPreferenceVisible="false" />

        <androidx.preference.Preference
            app:iconSpaceReserved="false"
            android:key="@string/pref_key_credit_cards"
            android:title="@string/preferences_credit_cards_2" />

        <androidx.preference.Preference
            android:key="@string/pref_key_site_permissions"
"""),
        ("""        android:title="@string/preferences_category_general"
""", """        android:key="@string/pref_key_elora_category_general"
        android:title="@string/preferences_category_general"
"""),
        ("""        android:title="@string/if_title"
""", """        android:key="@string/pref_key_elora_category_ironfox"
        android:title="@string/if_title"
"""),
        ("""        android:title="@string/preferences_category_about"
""", """        android:key="@string/pref_key_elora_category_about"
        android:title="@string/preferences_category_about"
"""),
    ],
    FENIX + "settings/SettingsFragment.kt": [
        ("""            if (settings.addressFeature) {
                getString(R.string.preferences_autofill)
            } else {
                getString(R.string.preferences_credit_cards_2)
            }
""", """            getString(R.string.elora_addresses_cards) // ELORAFOX: says what is in there
"""),
        ("""import android.view.View
import android.widget.Toast
""", """import android.view.View
import android.view.ViewGroup
import android.widget.Toast
"""),
        ("""import mozilla.components.ui.icons.R as iconsR
import mozilla.components.ui.widgets.withCenterAlignedButtons
""", """import mozilla.components.ui.widgets.withCenterAlignedButtons
"""),
        ("""import org.mozilla.fenix.e2e.SystemInsetsPaddedFragment
""", """// ELORAFOX: no SystemInsetsPaddedFragment, EloraFox's settings page draws behind the system bars
"""),
        ("""import org.mozilla.fenix.ext.showToolbar
import org.mozilla.fenix.ext.showToolbarWithIconButton
""", """import org.mozilla.fenix.ext.hideToolbar
"""),
        ("""import org.mozilla.fenix.databinding.AmoCollectionOverrideDialogBinding
""", """import app.elorafox.browser.settings.EloraSettingsSection
import app.elorafox.browser.settings.eloraSettingsPage
import org.mozilla.fenix.databinding.AmoCollectionOverrideDialogBinding
"""),
        ("""class SettingsFragment : PreferenceFragmentCompat(), SystemInsetsPaddedFragment {
""", """class SettingsFragment : PreferenceFragmentCompat() {
"""),
        ("""                    )
                }
            }

            override fun onAuthenticated(""", """                    )
                    applyEloraSection() // ELORAFOX
                }
            }

            override fun onAuthenticated("""),
        ("""    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
""", """    // ELORAFOX: this screen shows one section of the settings, picked on EloraFox's main settings screen. Links to a
    // single setting (from settings search, for example) open the section that holds it.
    private val eloraSection: EloraSettingsSection? by lazy {
        EloraSettingsSection.find(arguments?.getString(EloraSettingsSection.ARGUMENT))
            ?: args.preferenceToScrollTo?.let { key ->
                val category = findPreference<Preference>(key)?.parent?.key
                val isPrivacy =
                    category == getString(R.string.pref_key_privacy_security_category) ||
                        category == getString(R.string.pref_key_elora_category_ironfox)
                if (isPrivacy) EloraSettingsSection.Privacy else EloraSettingsSection.General
            }
    }

    private fun applyEloraSection() {
        eloraSection?.applyTo(
            fragment = this,
            keep = args.preferenceToScrollTo,
            showDebugTools = requireComponents.settings.showSecretDebugMenuThisSession,
        )
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val openSearch = {
            SettingsSearch.opened.record()
            findNavController().navigate(R.id.action_settingsFragment_to_settingsSearchFragment)
        }
        return eloraSettingsPage(
            content = super.onCreateView(inflater, container, savedInstanceState),
            title = getString(eloraSection?.title ?: R.string.settings_title),
            onSearch = openSearch.takeUnless { args.searchInProgress },
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
"""),
        ("""        val title = getString(R.string.settings_title)
        val suffix = ""
        val toolbarTitle = "$title$suffix"

        val showSearch = !args.searchInProgress

        if (showSearch) {
            showToolbarWithIconButton(
                title = toolbarTitle,
                contentDescription = getString(R.string.settings_search_button_content_description),
                iconResId = iconsR.drawable.mozac_ic_search_24,
                onClick = {
                    SettingsSearch.opened.record()
                    findNavController().navigate(R.id.action_settingsFragment_to_settingsSearchFragment)
                },
            )
        } else {
            showToolbar(toolbarTitle)
        }
""", """        hideToolbar() // ELORAFOX: the page has its own, see onCreateView
"""),
        ("""                requireContext(),
                requireComponents.backgroundServices.accountManager.accountProfile(),
            )
        }
    }

    @Suppress("LongMethod", "CyclomaticComplexMethod")
""", """                requireContext(),
                requireComponents.backgroundServices.accountManager.accountProfile(),
            )
        }
        applyEloraSection() // ELORAFOX
    }

    @Suppress("LongMethod", "CyclomaticComplexMethod")
"""),
    ],
    FENIX_RES + "xml/customization_preferences.xml": [
        ("""    <androidx.preference.PreferenceCategory
        android:layout="@layout/preference_cat_style"
        android:title="@string/preferences_toolbar_2"
""", """    <!-- ELORAFOX: opens the accessibility settings, which hold the font size -->
    <androidx.preference.Preference
        android:key="@string/pref_key_elora_font_size"
        android:title="@string/elora_font_size" />

    <androidx.preference.PreferenceCategory
        android:layout="@layout/preference_cat_style"
        android:title="@string/preferences_toolbar_2"
"""),
    ],
    FENIX + "settings/CustomizationFragment.kt": [
        ("""import androidx.navigation.fragment.navArgs
""", """import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
"""),
        ("""        bindFollowDeviceTheme()
        bindDarkTheme()
""", """        requirePreference<Preference>(R.string.pref_key_elora_font_size).setOnPreferenceClickListener { // ELORAFOX
            findNavController().navigate(R.id.accessibilityFragment)
            true
        }
        bindFollowDeviceTheme()
        bindDarkTheme()
"""),
    ],
}
