"""ELORAFOX: protections are preset instead of asked about, and uBlock Origin comes installed.

The installer itself is app/elorafox/browser/EloraUblock.kt in the Fenix overlay.
The changed defaults are in IronFoxSettings.kt (marked ELORAFOX).
"""
from paths import ENGINE_GECKO, FENIX, IRONFOX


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
""", """        app.elorafox.browser.EloraUblock.installOnce(applicationContext, components) // ELORAFOX

        if (!shouldShowOnboarding) {
            lifecycleScope.launch(IO) {
                showFullscreenMessageIfNeeded(applicationContext)
"""),
    ],
    # Fixes for IronFox: the browser engine was given the old value of these switches, as it was told before the new one
    # was saved, or not at all
    FENIX + "settings/logins/fragment/SavedLoginsSettingFragment.kt": [
        ("""                    GeckoSettingsBridge.setPasswordManagerEnabled(requireContext(), requireComponents.core.engine)
                    // We want to reload the current session here so we can try to fill the current page
                    context?.components?.useCases?.sessionUseCases?.reload?.invoke()
                    return super.onPreferenceChange(preference, newValue)
""", """                    // ELORAFOX: saved before the engine reads it
                    requireComponents.settings.shouldPromptToSaveLogins = newValue == true
                    GeckoSettingsBridge.setPasswordManagerEnabled(requireContext(), requireComponents.core.engine)
                    // We want to reload the current session here so we can try to fill the current page
                    context?.components?.useCases?.sessionUseCases?.reload?.invoke()
                    return super.onPreferenceChange(preference, newValue)
"""),
        ("""                    GeckoSettingsBridge.setPasswordManagerEnabled(requireContext(), requireComponents.core.engine)
                    // We want to reload the current session here so we don't save any currently inserted login
""", """                    // ELORAFOX: saved before the engine reads it
                    if (newValue == true) requireComponents.settings.shouldPromptToSaveLogins = false
                    GeckoSettingsBridge.setPasswordManagerEnabled(requireContext(), requireComponents.core.engine)
                    // We want to reload the current session here so we don't save any currently inserted login
"""),
    ],
    FENIX + "settings/autofill/AutofillSettingFragment.kt": [
        ("""        if (requireComponents.settings.addressFeature) {
            showToolbar(getString(R.string.preferences_autofill))
        } else {
            showToolbar(getString(R.string.preferences_credit_cards_2))
        }
""", """        showToolbar(getString(R.string.elora_addresses_cards)) // ELORAFOX: says what is in there
"""),
        ("""                    GeckoSettingsBridge.setAddressAutofillEnabled(context, requireComponents.core.engine)
                    return super.onPreferenceChange(preference, newValue)
""", """                    // ELORAFOX: saved before the engine reads it
                    val changed = super.onPreferenceChange(preference, newValue)
                    GeckoSettingsBridge.setAddressAutofillEnabled(context, requireComponents.core.engine)
                    return changed
"""),
        ("""                requireComponents.settings.shouldAutofillAddressDetails = newValue
""", """                requireComponents.settings.shouldAutofillAddressDetails = newValue
                // ELORAFOX
                GeckoSettingsBridge.setAddressAutofillEnabled(requireContext(), requireComponents.core.engine)
"""),
        ("""                requireComponents.settings.shouldAutofillCreditCardDetails = newValue
""", """                requireComponents.settings.shouldAutofillCreditCardDetails = newValue
                // ELORAFOX
                GeckoSettingsBridge.setCardAutofillEnabled(requireContext(), requireComponents.core.engine)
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
    # Let EloraFox's own installs through, but nothing else
    IRONFOX + "utils/IFAddonUtils.kt": [
        ("""    // If the add-on is built-in, allow it
    if (isAddonBuiltIn(addon)) {
""", """    // ELORAFOX: allow the add-ons that EloraFox offers itself
    if (app.elorafox.browser.EloraAddons.owns(addon.id)) {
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
    # No questions, "added" message or welcome page for these installs
    # Firefox writes the whole address someone saves (street, phone number and all) to the phone's log. It stays out here.
    ENGINE_GECKO + "prompt/GeckoPromptDelegate.kt": [
        ("""        Logger("GeckoPromptDelegate").info("onAddressSave: received from Gecko: $incoming")
""", """        Logger("GeckoPromptDelegate").info("onAddressSave: received from Gecko") // ELORAFOX: without the address
"""),
    ],
    ENGINE_GECKO + "webextension/GeckoWebExtension.kt": [
        ("""/** Gecko-based implementation of [WebExtension], wrapping""", """/** ELORAFOX: says for which add-ons, by their ID, new tabs are not opened. */
object EloraNewTabs {
    @Volatile var isBlocked: (String) -> Boolean = { false }
}

/** Gecko-based implementation of [WebExtension], wrapping"""),
        ("""                    // TODO bug 1372178: extensions cannot set (non-)privateness.
                    val isPrivate = tabHandler.isInPrivateBrowsing()
""", """                    if (EloraNewTabs.isBlocked(ext.id)) return null // ELORAFOX

                    // TODO bug 1372178: extensions cannot set (non-)privateness.
                    val isPrivate = tabHandler.isInPrivateBrowsing()
"""),
    ],
    FENIX + "extension/WebExtensionPromptFeature.kt": [
        ("""        val installedState = addonManager.toInstalledState(promptRequest.extension)
        val addon = Addon.newFromWebExtension(promptRequest.extension, installedState)
        when (promptRequest) {
""", """        if (handleEloraRequest(promptRequest)) return // ELORAFOX

        val installedState = addonManager.toInstalledState(promptRequest.extension)
        val addon = Addon.newFromWebExtension(promptRequest.extension, installedState)
        when (promptRequest) {
"""),
        ("""    @VisibleForTesting
    internal fun handleAfterInstallationRequest(""", """    // ELORAFOX: returns true if the request belongs to an install by EloraFox and was handled
    private fun handleEloraRequest(promptRequest: WebExtensionPromptRequest.AfterInstallation): Boolean {
        if (!app.elorafox.browser.EloraAddons.owns(promptRequest.extension.id)) return false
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
""", """                                // ELORAFOX: EloraFox's own installs deal with errors themselves
                                if (app.elorafox.browser.EloraAddons.isInstalling) {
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
