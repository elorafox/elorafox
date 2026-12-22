"""ELORAFOX: the homepage is a real page in the tab, and Home can open a custom address."""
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
    FENIX_RES + "xml/home_preferences.xml": [
        ("""    <androidx.preference.Preference
        android:key="@string/pref_key_wallpapers"
""", """    <!-- ELORAFOX: what the Home button opens -->
    <androidx.preference.EditTextPreference
        android:dialogTitle="@string/elora_homepage_dialog_title"
        android:key="@string/pref_key_elora_homepage_url"
        android:persistent="false"
        android:title="@string/elora_homepage_title" />

    <androidx.preference.Preference
        android:key="@string/pref_key_wallpapers"
"""),
    ],
    FENIX + "settings/HomeSettingsFragment.kt": [
        ("""import androidx.preference.CheckBoxPreference
""", """import androidx.preference.CheckBoxPreference
import androidx.preference.EditTextPreference
"""),
        ("""import androidx.preference.SwitchPreferenceCompat
""", """import androidx.preference.SwitchPreferenceCompat
import mozilla.components.support.ktx.kotlin.isUrl
import mozilla.components.support.ktx.kotlin.toNormalizedUrl
"""),
        ("""    private fun setupPreferences() {
""", """    // ELORAFOX: what the Home button opens
    private fun setupEloraHomepage() {
        requirePreference<EditTextPreference>(R.string.pref_key_elora_homepage_url).apply {
            text = fenixSettings.eloraHomepageUrl
            summary = eloraHomepageSummary(fenixSettings.eloraHomepageUrl)
            onPreferenceChangeListener = Preference.OnPreferenceChangeListener { preference, newValue ->
                val address = (newValue as? String).orEmpty().trim()
                fenixSettings.eloraHomepageUrl = if (address.isEmpty()) "" else address.toNormalizedUrl()
                preference.summary = eloraHomepageSummary(fenixSettings.eloraHomepageUrl)
                true
            }
        }
    }

    private fun eloraHomepageSummary(url: String) = url.ifEmpty { getString(R.string.elora_homepage_default) }

    override fun onDisplayPreferenceDialog(preference: Preference) {
        val handled =
            showCustomEditTextPreferenceDialog(
                preference = preference,
                errorMessage = { address ->
                    if (address.isBlank() || address.trim().isUrl()) null else R.string.elora_homepage_invalid
                },
            )
        if (!handled) {
            super.onDisplayPreferenceDialog(preference)
        }
    }

    private fun setupPreferences() {
        setupEloraHomepage() // ELORAFOX

"""),
    ],
}
