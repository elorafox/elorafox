# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.
"""Firefox's own settings pages in EloraFox's design.

Plain lists become an EloraPreferencePage, with EloraFox's header and cards. The others keep their layout and get
EloraFox's background from EloraPageStyler.
"""
from paths import COMPOSE_BASE, ENGINE_GECKO, FENIX, FENIX_RES, LICENSES

LISTS = (
    "AccessibilityFragment", "CustomizationFragment", "LinkSharingFragment", "OpenLinksInAppsFragment",
    "PrivateBrowsingFragment", "RemoteImprovementsFragment", "RemoteSettingsServerFragment", "SyncDebugFragment",
    "TabsSettingsFragment", "TrackingProtectionFragment", "account/AccountSettingsFragment",
    "deletebrowsingdata/DeleteBrowsingDataOnQuitFragment", "downloads/DownloadsSettingsFragment",
    "logins/fragment/SavedLoginsAuthFragment", "logins/fragment/SavedLoginsSettingFragment",
    "search/DefaultSearchEngineFragment", "search/SearchEngineFragment",
    "sitepermissions/SitePermissionsDetailsExceptionsFragment", "sitepermissions/SiteSettingsFragment",
)
OLD = "PreferenceFragmentCompat(), SystemInsetsPaddedFragment {\n"
PAGE = "app.elorafox.browser.settings.EloraPreferencePage()"
NEW = PAGE + " { // ELORAFOX: draws behind the system bars\n"

EDITS = {FENIX + f"settings/{name}.kt": [(OLD, NEW)] for name in LISTS}
EDITS |= {
    FENIX + "settings/account/AccountProblemFragment.kt": [
        ("PreferenceFragmentCompat(), AccountObserver, SystemInsetsPaddedFragment {\n",
         PAGE + ", AccountObserver { // ELORAFOX: draws behind the system bars\n"),
    ],
    FENIX + "ext/Fragment.kt": [
        ("""fun Fragment.showToolbar(title: String) {
    (requireActivity() as AppCompatActivity).title = title
    activity?.setNavigationIcon(iconsR.drawable.mozac_ic_back_24)
    (activity as? NavHostActivity)?.getSupportActionBarAndInflateIfNecessary()?.show()
""", """fun Fragment.showToolbar(title: String) {
    if (showEloraTitle(title)) return // ELORAFOX: the page has its own header
    (requireActivity() as AppCompatActivity).title = title
    activity?.setNavigationIcon(iconsR.drawable.mozac_ic_back_24)
    (activity as? NavHostActivity)?.getSupportActionBarAndInflateIfNecessary()?.show()
    styleEloraHeader() // ELORAFOX
"""),
        ("""import androidx.activity.result.ActivityResult
""", """import androidx.activity.result.ActivityResult
import app.elorafox.browser.settings.showEloraTitle
import app.elorafox.browser.settings.styleEloraHeader
"""),
    ],
    FENIX + "ext/Activity.kt": [
        ("""                setTint(getColorFromAttr(materialR.attr.colorOnSurface))
            }
        it.setHomeAsUpIndicator(navigationIcon)
""", """                setTint(getColorFromAttr(androidx.appcompat.R.attr.colorPrimary)) // ELORAFOX: the accent color
            }
        it.setHomeAsUpIndicator(navigationIcon)
"""),
    ],
    FENIX + "HomeActivity.kt": [
        ("""        EdgeToEdgeFragmentLifecycleCallbacks.register(supportFragmentManager, window)
""", """        EdgeToEdgeFragmentLifecycleCallbacks.register(supportFragmentManager, window)
        // ELORAFOX: the frosted background of Firefox's settings pages
        supportFragmentManager.registerFragmentLifecycleCallbacks(
            app.elorafox.browser.settings.EloraPageStyler(this),
            true,
        )
"""),
    ],
    FENIX + "theme/FirefoxTheme.kt": [
        ("""            gradients = gradients,
            content = content,
""", """            gradients = gradients,
            content = { EloraPageTheme(content) }, // ELORAFOX
"""),
        ("""import androidx.compose.runtime.Composable
""", """import androidx.compose.runtime.Composable
import app.elorafox.browser.settings.EloraPageTheme
"""),
    ],
    # The accent color, where Firefox has a second one that EloraFox keeps for Advanced mode
    COMPOSE_BASE + "Switch.kt": [
        ("SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.tertiary)",
         "SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)"),
    ],
    COMPOSE_BASE + "button/Button.kt": [
        ("    containerColor: Color = MaterialTheme.colorScheme.tertiary,\n",
         "    containerColor: Color = MaterialTheme.colorScheme.primary, // ELORAFOX: the accent color\n"),
    ],
    COMPOSE_BASE + "LinkText.kt": [
        ("linkTextColor: Color = MaterialTheme.colorScheme.tertiary", "linkTextColor: Color = MaterialTheme.colorScheme.primary"),
    ],
    FENIX_RES + "values/styles.xml": [
        ("""    <style name="AboutItemText" parent="TextAppearance.MaterialComponents.Body2">
        <item name="android:textColor">?attr/colorTertiary</item>
""", """    <style name="AboutItemText" parent="TextAppearance.MaterialComponents.Body2">
        <item name="android:textColor">?attr/colorPrimary</item> <!-- ELORAFOX: the accent color -->
"""),
    ],
    FENIX + "settings/about/AboutFragment.kt": [
        ("""        setupDebugMenu(binding.wordmark, """, """        // ELORAFOX: the fox in the accent color
        binding.wordmark.colorFilter = mozilla.components.compose.base.theme.EloraAccent.current.foxFilter()
        setupDebugMenu(binding.wordmark, """),
        ("""import org.mozilla.fenix.databinding.FragmentAboutBinding
""", """import org.mozilla.fenix.databinding.FragmentAboutBinding
import app.elorafox.browser.ui.foxFilter
"""),
        ("""        val content = getString(R.string.about_content, appName)
""", """        val content = getString(R.string.elora_about_maker, appName) // ELORAFOX: who makes it and what it is built on
"""),
        ("""        binding.aboutContent.text = content
""", """        // ELORAFOX: thanks to the app whose design it follows, and where the real EloraFox is
        binding.aboutContent.text = content + "\\n\\n" + getString(R.string.elora_about_credit) +
            "\\n\\n" + getString(R.string.elora_about_genuine)
"""),
        ("""/*            AboutPageItem(
                AboutItem.Crashes,
""", """            // ELORAFOX: EloraFox's own privacy policy
            AboutPageItem(
                AboutItem.ExternalLink(
                    PRIVACY_NOTICE,
                    IFConstants.IRONFOX_URL + "privacy.html",
                ),
                getString(R.string.about_privacy_notice),
            ),
/*            AboutPageItem(
                AboutItem.Crashes,
"""),
    ],
    FENIX_RES + "values/ironfox_updater_strings.xml": [
        ("""Learn more at https://ironfoxoss.org<""", """Learn more at https://elorafox.app<"""),
        ("""EloraFox checks the EloraFox release server for new versions and asks before installing them.<""",
         """Once a day, when you open EloraFox, it asks elorafox.app for the newest version. Nothing is downloaded or installed before you say so.<"""),
        ("""downloads it right away on any connection, including mobile data. Updates are up to about 200 MB.<""",
         """downloads it right away, on mobile data too. That is about 150 MB each time.<"""),
        ("""will download it right away on any connection, including mobile data. Updates are up to about 200 MB. You still choose when to install.<""",
         """will download it right away, on mobile data too. That is about 150 MB each time. You still choose when to install.<"""),
        ("""<string name="updater_dialog_message">EloraFox %1$s is available.<""",
         """<string name="updater_dialog_message">EloraFox %1$s is here. The download is about 150 MB and comes from GitHub. Your tabs and settings stay.<"""),
        (""">Release notes<""", """>What’s new<"""),
    ],
    # Fix for Firefox: the address of a page opened in a new tab could stay "about:blank". A tab starts with an empty page,
    # and on slow phones the engine can report that one again just after the real page. That message is skipped once, and
    # only until the page is loaded or another one starts, so a page that really goes to about:blank is still shown as that.
    ENGINE_GECKO + "GeckoEngineSession.kt": [
        ("""    internal var initialLoad = true

    init {
""", """    internal var initialLoad = true

    /** ELORAFOX: whether the engine may still report the empty first page after the real one. */
    private var mayReportEmptyPageLate = false

    /** ELORAFOX: whether it did, so what it says about that page's security is skipped too. */
    private var skippedEmptyPage = false

    init {
"""),
        ("""                this@GeckoEngineSession.geckoPermissions = geckoPermissions
                if (url == null) {
                    return // ¯\\_(ツ)_/¯
                }
""", """                // ELORAFOX
                if (mayReportEmptyPageLate && url == ABOUT_BLANK && !hasUserGesture) {
                    mayReportEmptyPageLate = false
                    skippedEmptyPage = true
                    return
                }

                this@GeckoEngineSession.geckoPermissions = geckoPermissions
                if (url == null) {
                    return // ¯\\_(ツ)_/¯
                }
"""),
        ("""                currentUrl = url
                initialLoad = false
                initialLoadRequest = null
""", """                currentUrl = url
                mayReportEmptyPageLate = initialLoad // ELORAFOX
                initialLoad = false
                initialLoadRequest = null
"""),
        ("""                if (initialLoad && securityInfo.origin?.startsWith(MOZ_NULL_PRINCIPAL) == true) {
""", """                // ELORAFOX: or skippedEmptyPage
                if ((initialLoad || skippedEmptyPage) && securityInfo.origin?.startsWith(MOZ_NULL_PRINCIPAL) == true) {
"""),
        ("""                pageLoadingUrl = url

                // Ignore initial load of about:blank (see
""", """                pageLoadingUrl = url
                // ELORAFOX
                mayReportEmptyPageLate = false
                skippedEmptyPage = false

                // Ignore initial load of about:blank (see
"""),
        ("""                fnprmsLogger.info("handleMessage GeckoView:PageStop uri=null") // uri intentionally hard-coded to null
""", """                fnprmsLogger.info("handleMessage GeckoView:PageStop uri=null") // uri intentionally hard-coded to null
                // ELORAFOX
                mayReportEmptyPageLate = false
                skippedEmptyPage = false
"""),
    ],
    # What the list of libraries leaves out, as it only knows the ones that Gradle downloads
    LICENSES + "LibrariesListFragment.kt": [
        ("""    abstract val licenseData: LicenseData
""", """    abstract val licenseData: LicenseData

    /** ELORAFOX: more names for the list, with the resource that holds their license. */
    protected open val moreLicenses: Map<String, Int> = emptyMap()
"""),
        ("""        return parseLibraries(licensesData, metadataLines)
""", """        // ELORAFOX
        val more =
            moreLicenses.map { (name, text) ->
                LibraryItem(name, resources.openRawResource(text).bufferedReader().use { it.readText() })
            }
        return (more + parseLibraries(licensesData, metadataLines)).sortedBy { it.name.lowercase(Locale.ROOT) }
"""),
    ],
    FENIX + "settings/about/AboutLibrariesFragment.kt": [
        ("""            metadata = R.raw.third_party_license_metadata,
        )
""", """            metadata = R.raw.third_party_license_metadata,
        )

    // ELORAFOX
    override val moreLicenses =
        mapOf(
            "IronFox" to R.raw.elora_license_ironfox,
            "Phoenix" to R.raw.elora_license_phoenix,
            "Poppins" to R.raw.elora_license_poppins,
            "uBlock Origin" to R.raw.elora_license_ublock,
        )
"""),
    ],
    FENIX_RES + "layout/fragment_about.xml": [
        ("""            android:layout_height="@dimen/about_header_fenix_logo_height"
""", """            android:layout_height="180dp"
"""),
        ("""            app:srcCompat="?fenixLogo"
""", """            app:srcCompat="@drawable/elora_about"
"""),
    ],
    FENIX_RES + "layout/checkbox_left_preference.xml": [
        ("""    android:layout_marginBottom="8dp"
    android:background="?android:selectableItemBackground"
""", """    android:background="?android:selectableItemBackground"
"""),
    ],
    # The history's pages color the header themselves
    FENIX + "library/LibraryPageView.kt": [
        ("""            backgroundColor = context.getColorFromAttr(materialR.attr.colorSurface),
        )
""", """            backgroundColor = context.getColorFromAttr(materialR.attr.colorSurface),
        )
        // ELORAFOX: glass instead, and the arrow in the accent color
        activity?.styleEloraHeader()
        activity
            ?.findViewById<Toolbar>(R.id.navigationToolbar)
            ?.navigationIcon
            ?.colorFilter =
            createBlendModeColorFilterCompat(context.getColorFromAttr(appcompatR.attr.colorPrimary), SRC_IN)
"""),
        ("""import androidx.appcompat.widget.Toolbar
""", """import androidx.appcompat.widget.Toolbar
import androidx.core.graphics.BlendModeColorFilterCompat.createBlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat.SRC_IN
"""),
        ("""import mozilla.components.ui.icons.R as iconsR
""", """import app.elorafox.browser.settings.styleEloraHeader
import mozilla.components.ui.icons.R as iconsR
"""),
    ],
    FENIX + "library/LibraryPageFragment.kt": [
        ("""                    it.getColorFromAttr(materialR.attr.colorSurface),
                )
""", """                    it.getColorFromAttr(materialR.attr.colorSurface),
                )
            activity?.styleEloraHeader() // ELORAFOX: the next page is already there
"""),
        ("""import org.mozilla.fenix.HomeActivity
""", """import app.elorafox.browser.settings.styleEloraHeader
import org.mozilla.fenix.HomeActivity
"""),
    ],
    # The results are on clear glass, so the list below them has to go
    FENIX + "library/history/HistoryFragment.kt": [
        ("""                            LaunchedEffect(historyState.isSearching) {
""", """                            // ELORAFOX
                            LaunchedEffect(historyState.isSearching, searchState.query.isEmpty()) {
                                binding.historyLayout.isInvisible =
                                    historyState.isSearching && searchState.query.isNotEmpty()
                            }

                            LaunchedEffect(historyState.isSearching) {
"""),
        ("""import androidx.core.view.isVisible
""", """import androidx.core.view.isInvisible
import androidx.core.view.isVisible
"""),
    ],
    # Every page slides in, whatever opens it
    FENIX + "navigation/compat/MotionAwareFragmentNavigator.kt": [
        ("""                navOptions
            }

        super.navigate(""", """                // ELORAFOX: every page slides in
                withPageTransition(
                    navOptions,
                    from = state.backStack.value.lastOrNull()?.destination?.id,
                    to = entries.last().destination.id,
                )
            }

        super.navigate("""),
        ("""import androidx.navigation.fragment.FragmentNavigator
""", """import androidx.navigation.fragment.FragmentNavigator
import app.elorafox.browser.navigation.withPageTransition
"""),
    ],
}
