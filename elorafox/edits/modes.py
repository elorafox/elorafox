"""ELORAFOX: Basic and Advanced mode, and EloraFox's own Appearance and Privacy & Security pages.

The pages are in fenix-overlay (app/elorafox/browser/settings). IronFox's settings fragment is changed in its own file
(patches/fenix-overlay), marked ELORAFOX.
"""
from paths import FENIX, FENIX_RES

EDITS = {
    FENIX_RES + "navigation/nav_graph.xml": [
        ("""    <fragment
        android:id="@+id/accessibilityFragment"
""", """    <!-- ELORAFOX -->
    <fragment
        android:id="@+id/eloraAppearanceFragment"
        android:name="app.elorafox.browser.settings.EloraAppearanceFragment"
        android:label="@string/elora_settings_appearance" />
    <fragment
        android:id="@+id/eloraPrivacyFragment"
        android:name="app.elorafox.browser.settings.EloraPrivacyFragment"
        android:label="@string/elora_settings_privacy" />

    <fragment
        android:id="@+id/accessibilityFragment"
"""),
    ],
    FENIX + "utils/Settings.kt": [
        ("""    val shouldUseAutoBatteryTheme by
""", """    /** ELORAFOX: whether Settings also shows the pages of the Advanced mode. */
    var eloraAdvancedMode by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_advanced_mode), default = false)

    /** ELORAFOX: whether websites without a dark look are darkened when the app is dark, see EloraDarkPages. */
    var eloraDarkPages by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_dark_pages), default = false)

    /** ELORAFOX: whether Dark Reader is switched on for that at the moment. */
    var eloraDarkPagesActive by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_dark_pages_active), default = false)

    /** ELORAFOX: set once Dark Reader was installed, so it does not come back after the user removes it. */
    var eloraDarkReaderInstalled by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_dark_reader_installed), default = false)

    /** ELORAFOX: the accent color, see EloraAccents. */
    var eloraAccent by stringPreference(appContext.getPreferenceKey(R.string.pref_key_elora_accent), default = "purple")

    /** ELORAFOX: the last accent color of the user's own, as RRGGBB. */
    var eloraOwnColor by stringPreference(appContext.getPreferenceKey(R.string.pref_key_elora_own_color), default = "1E9E9E")

    val shouldUseAutoBatteryTheme by
"""),
        ("""    var isDynamicToolbarEnabled by
""", """    /** ELORAFOX: whether menus show a blurred picture of the page. Off at first on phones with little memory. */
    var eloraBlur by
        booleanPreference(
            appContext.getPreferenceKey(R.string.pref_key_elora_blur),
            default = { !app.elorafox.browser.EloraPhone.hasLittleMemory(appContext) },
        )

    var isDynamicToolbarEnabled by
"""),
    ],
    FENIX + "HomeActivity.kt": [
        ("""        themeManager = createThemeManager()
""", """        themeManager = createThemeManager()
        app.elorafox.browser.theme.EloraAccents.load(this) // ELORAFOX
        app.elorafox.browser.EloraDarkPages.follow(this) // ELORAFOX
"""),
    ],
    FENIX + "theme/ThemeManager.kt": [
        ("""        activity.setTheme(currentThemeResource)
""", """        activity.setTheme(currentThemeResource)
        app.elorafox.browser.theme.EloraAccents.applyTo(activity, currentTheme) // ELORAFOX
"""),
    ],
    FENIX + "settings/CustomizationFragment.kt": [
        ("""        FenixSettingsVisibilityManager.CustomizationSettingsFragment(requireContext(), this)
    }
""", """        FenixSettingsVisibilityManager.CustomizationSettingsFragment(requireContext(), this)
        if (args.preferenceToScrollTo == null) hideEloraAppearanceSettings()
    }

    // ELORAFOX: these are on EloraFox's Appearance page. Settings search can still open them here.
    private fun hideEloraAppearanceSettings() {
        radioLightTheme.parent?.isVisible = false
        requirePreference<Preference>(R.string.pref_key_elora_font_size).isVisible = false
        requirePreference<Preference>(R.string.pref_key_elora_toolbar_buttons).isVisible = false
        requirePreference<Preference>(R.string.pref_key_toolbar_top).isVisible = false
        requirePreference<Preference>(R.string.pref_key_toolbar_bottom).isVisible = false
        requirePreference<Preference>(R.string.pref_key_customization_category_toolbar).isVisible =
            requirePreference<Preference>(R.string.pref_key_homepage_search_location_header).isVisible
    }
"""),
    ],
    FENIX + "addons/AddonInternalSettingsFragment.kt": [
        ("""        // When the options page was opened from the details screen, that screen is still
""", """        // ELORAFOX: the filter lists open from the settings, so going back leads there
        if (provideNavController().previousBackStackEntry?.destination?.id == R.id.eloraSettingsFragment) {
            return provideNavController().popBackStack()
        }
        // When the options page was opened from the details screen, that screen is still
"""),
    ],
}
