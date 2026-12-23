"""ELORAFOX: protections are preset instead of asked about, and uBlock Origin comes installed.

The installer itself is app/elorafox/browser/EloraUblock.kt in the Fenix overlay.
The changed defaults are in IronFoxSettings.kt (marked ELORAFOX).
"""
from paths import FENIX, IRONFOX


def hide_card(name):
    line = f"            {name}:\n              card-type: {name}\n              enabled: "
    return line + "true\n", line + "false # ELORAFOX: preset\n"


EDITS = {
    "fenix/app/onboarding.fml.yaml": [
        hide_card("if-preference-doh"),
        hide_card("if-preferences"),
        hide_card("if-preference-updater"),
        # The welcome page shows the app's icon
        ("              image-res: nova_onboarding_tou\n", "              image-res: elora_welcome # ELORAFOX\n"),
    ],
    FENIX + "HomeActivity.kt": [
        ("""        if (!shouldShowOnboarding) {
            lifecycleScope.launch(IO) {
                showFullscreenMessageIfNeeded(applicationContext)
""", """        app.elorafox.browser.EloraUblock.installOnce(this, components) // ELORAFOX

        if (!shouldShowOnboarding) {
            lifecycleScope.launch(IO) {
                showFullscreenMessageIfNeeded(applicationContext)
"""),
    ],
    # A page that leaves keeps its distance to the status bar, see EloraInsets.kt
    FENIX + "e2e/EdgeToEdgeFragmentLifecycleCallbacks.kt": [
        ("""class EdgeToEdgeFragmentLifecycleCallbacks : FragmentLifecycleCallbacks() {
""", """class EdgeToEdgeFragmentLifecycleCallbacks : FragmentLifecycleCallbacks() {
    private val eloraPages = app.elorafox.browser.EloraPageHolder() // ELORAFOX
"""),
        ("""            fragment.view?.doOnAttach {
                when (fragment is SystemInsetsPaddedFragment) {
                    true -> setupPersistentInsets()
                    else -> clearPersistentInsets()
                }
            }
""", """            fragment.view?.doOnAttach { page ->
                val isPage = fragment.parentFragment is NavHostFragment // ELORAFOX
                when (fragment is SystemInsetsPaddedFragment) {
                    true -> {
                        if (isPage) eloraPages.beforeSetting(this, page) // ELORAFOX
                        setupPersistentInsets()
                    }
                    else -> {
                        if (isPage) eloraPages.beforeClearing(this, page) // ELORAFOX
                        clearPersistentInsets()
                    }
                }
                if (isPage) eloraPages.onShown(page) // ELORAFOX
            }
"""),
    ],
    # Let the preset install through, but nothing else
    IRONFOX + "utils/IFAddonUtils.kt": [
        ("""    // If the add-on is built-in, allow it
    if (isAddonBuiltIn(addon)) {
""", """    // ELORAFOX: allow the preset uBlock Origin install
    if (app.elorafox.browser.EloraUblock.isInstalling && isUBlockOrigin(addon)) {
      return true
    }

    // If the add-on is built-in, allow it
    if (isAddonBuiltIn(addon)) {
"""),
    ],
    FENIX + "utils/Settings.kt": [
        ("""    /** ELORAFOX: the page the Home button opens. Empty means EloraFox's own homepage. */
""", """    /** ELORAFOX: set once uBlock Origin was installed, so it does not come back after the user removes it. */
    var eloraUblockInstalled by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_ublock_installed), default = false)

    /** ELORAFOX: the page the Home button opens. Empty means EloraFox's own homepage. */
"""),
    ],
    # No questions or "added" message for the preset install
    FENIX + "extension/WebExtensionPromptFeature.kt": [
        ("""        val installedState = addonManager.toInstalledState(promptRequest.extension)
        val addon = Addon.newFromWebExtension(promptRequest.extension, installedState)
        when (promptRequest) {
""", """        if (handleEloraUblockRequest(promptRequest)) return // ELORAFOX

        val installedState = addonManager.toInstalledState(promptRequest.extension)
        val addon = Addon.newFromWebExtension(promptRequest.extension, installedState)
        when (promptRequest) {
"""),
        ("""    @VisibleForTesting
    internal fun handleAfterInstallationRequest(""", """    // ELORAFOX: returns true if the request belongs to the preset uBlock Origin install and was handled
    private fun handleEloraUblockRequest(promptRequest: WebExtensionPromptRequest.AfterInstallation): Boolean {
        if (!app.elorafox.browser.EloraUblock.owns(promptRequest.extension.id)) return false
        when (promptRequest) {
            is WebExtensionPromptRequest.AfterInstallation.Permissions.Required ->
                handlePermissions(
                    promptRequest,
                    granted = true,
                    privateBrowsingAllowed = true,
                    technicalAndInteractionDataGranted = false,
                )

            is WebExtensionPromptRequest.AfterInstallation.PostInstallation -> consumePromptRequest()

            else -> return false
        }
        return true
    }

    @VisibleForTesting
    internal fun handleAfterInstallationRequest("""),
        ("""                                guardPromptActionWithDownloadDialogDelay {
                                    handleBeforeInstallationRequest(promptRequest)
                                    consumePromptRequest()
                                }
""", """                                // ELORAFOX: if the preset install fails (no internet), retry quietly next start
                                if (app.elorafox.browser.EloraUblock.isInstalling) {
                                    consumePromptRequest()
                                    return@collect
                                }
                                guardPromptActionWithDownloadDialogDelay {
                                    handleBeforeInstallationRequest(promptRequest)
                                    consumePromptRequest()
                                }
"""),
    ],
}
