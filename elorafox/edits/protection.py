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
        # What the page about the default browser says
        ("              title: nova_onboarding_set_to_default_title_2\n",
         "              title: elora_setup_default_title # ELORAFOX\n"),
        ("              body: nova_onboarding_set_to_default_subtitle\n",
         "              body: elora_setup_default_text # ELORAFOX\n"),
        ("              image-res: nova_onboarding_set_to_default\n",
         "              image-res: elora_welcome # ELORAFOX: EloraSetupCard.kt draws more around it\n"),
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
    # The setup's pages are frosted cards over the homepage's lake, see EloraSetupCard.kt
    FENIX + "onboarding/view/OnboardingScreen.kt": [
        ("""    val backgroundModifier =
        if (isSolidBackground) {
            Modifier.background(color = MaterialTheme.colorScheme.surfaceBright)
        } else {
            Modifier.paint(
                painter = painterResource(R.drawable.nova_onboarding_background),
                contentScale = ContentScale.Crop,
            )
        }

    Box(modifier = Modifier.fillMaxSize().then(backgroundModifier))
""", """    app.elorafox.browser.home.EloraDuskBackground() // ELORAFOX
"""),
        ("""private fun OnboardingBackground(isVisible: Boolean, isSolidBackground: Boolean) {
""", """private fun OnboardingBackground(isVisible: Boolean) { // ELORAFOX
"""),
        ("""                ),
            isSolidBackground = layout.isSmall,
        )
""", """                )
        )
"""),
        ("""                    activeColor = MaterialTheme.colorScheme.primary,
                    inactiveColor = MaterialTheme.colorScheme.outlineVariant,
""", """                    activeColor = androidx.compose.ui.graphics.Color.White, // ELORAFOX
                    inactiveColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.4f), // ELORAFOX
"""),
        ("""        OnboardingPageUiData.Type.SYNC_SIGN_IN -> OnboardingPage(state)
""", """        OnboardingPageUiData.Type.SYNC_SIGN_IN -> app.elorafox.browser.setup.EloraSetupPage(state) // ELORAFOX
"""),
        ("""        OnboardingPageUiData.Type.TERMS_OF_SERVICE ->
            TermsOfServiceOnboardingPage(
                state,
                termsOfServiceEventHandler,
            )
""", """        OnboardingPageUiData.Type.TERMS_OF_SERVICE ->
            app.elorafox.browser.setup.EloraWelcomePage(state) // ELORAFOX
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
