"""ELORAFOX: the homepage is a real page in the tab, Home and new tabs can open a custom address, and Settings > Homepage."""
from paths import FENIX, FENIX_RES

EDITS = {
    # Firefox already ships this in Nightly. It gives the homepage working Back and Forward buttons.
    "fenix/app/nimbus.fml.yaml": [
        ("""          Whether or not to enable homepage as a new tab
        type: Boolean
        default: false
""", """          Whether or not to enable homepage as a new tab
        type: Boolean
        default: true
"""),
    ],
    FENIX + "utils/Settings.kt": [
        ("""    /** Indicates if the Homepage Search Bar is enabled. */
""", """    /** ELORAFOX: the page the Home button opens. Empty means EloraFox's own homepage. */
    var eloraHomepageUrl by
        stringPreference(
            key = appContext.getPreferenceKey(R.string.pref_key_elora_homepage_url),
            default = "",
        )

    /** ELORAFOX: the last address typed in Settings > Homepage, kept while EloraFox's homepage is chosen. */
    var eloraHomepageLastAddress by
        stringPreference(
            key = appContext.getPreferenceKey(R.string.pref_key_elora_homepage_last_address),
            default = "",
        )

    /** ELORAFOX: whether new tabs open [eloraHomepageUrl] too. */
    var eloraHomepageInNewTabs by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_homepage_new_tabs), default = true)

    /** Indicates if the Homepage Search Bar is enabled. */
"""),
    ],
    FENIX + "components/toolbar/BrowserToolbarMiddleware.kt": [
        ("""            is HomepageClicked -> {
                if (settings.enableHomepageAsNewTab) {
""", """            is HomepageClicked -> {
                if (settings.eloraHomepageUrl.isNotBlank()) { // ELORAFOX: custom homepage
                    useCases.fenixBrowserUseCases.loadUrlOrSearch(
                        searchTermOrURL = settings.eloraHomepageUrl,
                        newTab = false,
                    )
                } else if (settings.enableHomepageAsNewTab) {
"""),
    ],
    # --- New tabs can open the custom homepage too (see EloraNewTab.kt) ---
    FENIX + "components/usecases/FenixBrowserUseCases.kt": [
        ("""    private val profiler: Profiler?,
) {
""", """    private val profiler: Profiler?,
    private val eloraNewTabUrl: () -> String? = { null }, // ELORAFOX
) {
"""),
        ("""    ): String {
        return tabsUseCases.addTab.invoke(
            url = ABOUT_HOME_URL,
""", """    ): String {
        // ELORAFOX: open the custom homepage; private tabs keep their own start page
        val customUrl = if (private || !startLoading || !selectTab) null else eloraNewTabUrl()
        if (customUrl != null) {
            return tabsUseCases.addTab.invoke(url = customUrl, private = false).also(app.elorafox.browser.EloraNewTab::onOpened)
        }

        return tabsUseCases.addTab.invoke(
            url = ABOUT_HOME_URL,
"""),
    ],
    FENIX + "components/UseCases.kt": [
        ("""            homepageTitle = context.getString(R.string.tab_tray_homepage_tab),
            profiler = engine.value.profiler,
""", """            homepageTitle = context.getString(R.string.tab_tray_homepage_tab),
            profiler = engine.value.profiler,
            eloraNewTabUrl = { app.elorafox.browser.EloraNewTab.url(context.components.settings) }, // ELORAFOX
"""),
    ],
    FENIX + "HomeActivity.kt": [
        ("""        lifecycle.addObserver(aboutHomeBinding)
""", """        lifecycle.addObserver(aboutHomeBinding)
        lifecycle.addObserver( // ELORAFOX
            app.elorafox.browser.EloraNewTabBinding(components.core.store, navHost.navController)
        )
"""),
    ],
    FENIX_RES + "xml/home_preferences.xml": [
        ("""    <androidx.preference.Preference
        android:key="@string/pref_key_wallpapers"
""", """    <!-- ELORAFOX: the homepage itself -->
    <androidx.preference.SwitchPreferenceCompat
        android:key="@string/pref_key_elora_toolbar_home"
        android:summary="@string/elora_homepage_on_summary"
        android:title="@string/elora_homepage_on" />

    <androidx.preference.SwitchPreferenceCompat
        android:key="@string/pref_key_elora_homepage_new_tabs"
        android:title="@string/elora_homepage_new_tabs" />

    <androidx.preference.SwitchPreferenceCompat
        android:key="@string/pref_key_elora_start_on_homepage"
        android:summary="@string/elora_homepage_startup_summary"
        android:title="@string/elora_homepage_startup" />

    <androidx.preference.SwitchPreferenceCompat
        android:key="@string/pref_key_elora_start_after_break"
        android:summary="@string/elora_homepage_after_break_summary"
        android:title="@string/elora_homepage_after_break" />

    <androidx.preference.PreferenceCategory
        android:layout="@layout/preference_category_no_icon_style"
        android:title="@string/elora_homepage_address_title">
        <app.elorafox.browser.settings.EloraHomepageAddressPreference
            android:key="@string/pref_key_elora_homepage_url" />
    </androidx.preference.PreferenceCategory>

    <!-- ELORAFOX: a title only; the settings below stay outside, so Firefox's own code still finds them in place -->
    <androidx.preference.PreferenceCategory
        android:layout="@layout/preference_category_no_icon_style"
        android:title="@string/elora_homepage_content" />

    <androidx.preference.Preference
        android:key="@string/pref_key_wallpapers"
"""),
        ("""    <androidx.preference.PreferenceCategory
        android:layout="@layout/preference_cat_style"
        android:title="@string/preferences_opening_screen"
        app:allowDividerAbove="true"
        app:iconSpaceReserved="false">

        <org.mozilla.fenix.settings.RadioButtonPreference
            android:key="@string/pref_key_start_on_home_always"
            android:title="@string/opening_screen_homepage" />

        <org.mozilla.fenix.settings.RadioButtonPreference
            android:key="@string/pref_key_start_on_home_never"
            android:title="@string/opening_screen_last_tab" />

        <org.mozilla.fenix.settings.RadioButtonPreference
            android:key="@string/pref_key_start_on_home_after_four_hours"
            android:title="@string/opening_screen_after_four_hours_of_inactivity" />

    </androidx.preference.PreferenceCategory>
""", """    <!-- ELORAFOX: the opening screen choices are switches at the top -->
"""),
    ],
    FENIX + "settings/HomeSettingsFragment.kt": [
        ("""import androidx.preference.CheckBoxPreference
""", """import androidx.preference.CheckBoxPreference
import app.elorafox.browser.settings.EloraHomepageAddressPreference
import app.elorafox.browser.settings.eloraSettingsPage
"""),
        ("""import android.os.Bundle
""", """import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
"""),
        ("""import org.mozilla.fenix.e2e.SystemInsetsPaddedFragment
""", """// ELORAFOX: no SystemInsetsPaddedFragment, EloraFox's settings page draws behind the system bars
"""),
        ("""import org.mozilla.fenix.ext.showToolbar
""", """import org.mozilla.fenix.ext.hideToolbar
"""),
        ("""import org.mozilla.fenix.utils.view.addToRadioGroup
""", """// ELORAFOX: the opening screen has switches, see setupEloraHomepage
"""),
        ("""class HomeSettingsFragment : PreferenceFragmentCompat(), SystemInsetsPaddedFragment {
""", """class HomeSettingsFragment : PreferenceFragmentCompat() {
"""),
        ("""        showToolbar(getString(R.string.preferences_home_2))
""", """        hideToolbar() // ELORAFOX: the page has its own
"""),
        ("""    private fun setupPreferences() {
""", """    // ELORAFOX: EloraFox's settings page
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        eloraSettingsPage(
            content = super.onCreateView(inflater, container, savedInstanceState),
            title = getString(R.string.elora_settings_homepage),
        )

    // ELORAFOX: the Home button, and what it and new tabs open
    private fun setupEloraHomepage() {
        for (index in 0 until preferenceScreen.preferenceCount) {
            preferenceScreen.getPreference(index).isIconSpaceReserved = false
        }

        val newTabs = requirePreference<SwitchPreferenceCompat>(R.string.pref_key_elora_homepage_new_tabs)
        val address = requirePreference<EloraHomepageAddressPreference>(R.string.pref_key_elora_homepage_url)
        fun updateEnabled() {
            newTabs.isEnabled = fenixSettings.eloraToolbarHome
            address.isEnabled = fenixSettings.eloraToolbarHome
        }

        eloraSwitch(R.string.pref_key_elora_toolbar_home, fenixSettings.eloraToolbarHome) {
            fenixSettings.eloraToolbarHome = it
            updateEnabled()
        }
        eloraSwitch(R.string.pref_key_elora_homepage_new_tabs, fenixSettings.eloraHomepageInNewTabs) {
            fenixSettings.eloraHomepageInNewTabs = it
        }
        address.setPage(fenixSettings.eloraHomepageUrl, fenixSettings.eloraHomepageLastAddress)
        address.onChanged = { page, lastAddress ->
            fenixSettings.eloraHomepageUrl = page
            fenixSettings.eloraHomepageLastAddress = lastAddress
        }
        updateEnabled()
    }

    // ELORAFOX: Firefox's three opening screen choices as two switches
    private fun setupEloraStartup() {
        val afterBreak = requirePreference<SwitchPreferenceCompat>(R.string.pref_key_elora_start_after_break)
        fun save(homepage: Boolean, onlyAfterBreak: Boolean) {
            fenixSettings.alwaysOpenTheHomepageWhenOpeningTheApp = homepage && !onlyAfterBreak
            fenixSettings.openHomepageAfterFourHoursOfInactivity = homepage && onlyAfterBreak
            fenixSettings.alwaysOpenTheLastTabWhenOpeningTheApp = !homepage
            afterBreak.isVisible = homepage
        }

        val startsOnHomepage = !fenixSettings.alwaysOpenTheLastTabWhenOpeningTheApp
        eloraSwitch(R.string.pref_key_elora_start_on_homepage, startsOnHomepage) { save(it, afterBreak.isChecked) }
        eloraSwitch(
            R.string.pref_key_elora_start_after_break,
            fenixSettings.openHomepageAfterFourHoursOfInactivity,
        ) {
            save(homepage = true, onlyAfterBreak = it)
        }
        afterBreak.isVisible = startsOnHomepage
    }

    private fun eloraSwitch(key: Int, isOn: Boolean, onChange: (Boolean) -> Unit) {
        requirePreference<SwitchPreferenceCompat>(key).apply {
            isPersistent = false // saved through Settings
            isChecked = isOn
            onPreferenceChangeListener = Preference.OnPreferenceChangeListener { _, newValue ->
                onChange(newValue as Boolean)
                true
            }
        }
    }

    private fun setupPreferences() {
        setupEloraHomepage() // ELORAFOX

"""),
        ("""        setupOpeningScreenPreferences()
""", """        setupEloraStartup() // ELORAFOX
"""),
        ("""    private fun setupOpeningScreenPreferences() {
        val openingScreenRadioHomepage =
            requirePreference<RadioButtonPreference>(R.string.pref_key_start_on_home_always).apply {
                setDefaultValue(fenixSettings.alwaysOpenTheHomepageWhenOpeningTheApp)
            }
        val openingScreenLastTab =
            requirePreference<RadioButtonPreference>(R.string.pref_key_start_on_home_never).apply {
                setDefaultValue(fenixSettings.alwaysOpenTheLastTabWhenOpeningTheApp)
            }
        val openingScreenAfterFourHours =
            requirePreference<RadioButtonPreference>(R.string.pref_key_start_on_home_after_four_hours).apply {
                setDefaultValue(fenixSettings.openHomepageAfterFourHoursOfInactivity)
            }

        addToRadioGroup(
            openingScreenRadioHomepage,
            openingScreenLastTab,
            openingScreenAfterFourHours,
        )
    }

""", """    // ELORAFOX: setupOpeningScreenPreferences was replaced by setupEloraStartup

"""),
    ],
}
