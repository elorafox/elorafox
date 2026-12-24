/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mozilla.components.concept.engine.Engine
import mozilla.components.support.base.log.logger.Logger
import mozilla.components.support.webextensions.WebExtensionSupport
import org.ironfoxoss.ironfox.utils.IFAddonUtils
import org.ironfoxoss.ironfox.utils.getPref
import org.ironfoxoss.ironfox.utils.setDefaultPref
import org.mozilla.fenix.components.Components

/** IronFox's Gecko code only lets uBlock Origin install while this pref is false. */
private const val ONBOARDING_COMPLETED_PREF = "browser.ironfox.onboardingCompleted"

/** Where uBlock Origin gets the list of its filter lists from, and which of them are on at first. */
private const val LISTS_PREF = "browser.ironfox.uBO.assetsBootstrapLocation"

/** uBlock Origin's own choice of filter lists, which is part of the add-on. IronFox would turn on many more. */
private const val OWN_LISTS = "assets/assets.json"

/** The tab of uBlock Origin's settings page with all filter lists, also those that are off at first. */
private const val LISTS_TAB = "#3p-filters.html"

/**
 * Installs uBlock Origin from addons.mozilla.org the first time EloraFox runs, without asking. If that fails, for
 * example without internet, it tries again the next time the app starts. Once installed it is a normal add-on: if the
 * user removes it, it stays removed.
 */
object EloraUblock {
    private val logger = Logger("EloraUblock")

    @Volatile private var isInstalling = false

    /** The address of the page where the user picks filter lists, or null if uBlock Origin isn't there or is off. */
    fun listsPage(): String? =
        WebExtensionSupport.installedExtensions[IFAddonUtils.UBLOCK_ORIGIN.id]
            ?.takeIf { it.isEnabled() }
            ?.getMetadata()
            ?.optionsPageUrl
            ?.let { it + LISTS_TAB }

    /**
     * uBlock Origin starts with its own default filter lists. The user can turn on more, see [listsPage]. IronFox's 27
     * lists are more than a phone with 2 GB can prepare: Android closes the whole browser there.
     */
    private suspend fun useOwnLists(engine: Engine) {
        // IronFox's bridge always writes the default value, so this has to be done on every start
        setDefaultPref(engine, LISTS_PREF, OWN_LISTS)
        if (getPref(engine, LISTS_PREF) != OWN_LISTS) logger.error("uBlock Origin still uses IronFox's filter lists")
    }

    /** Installs uBlock Origin unless that has already been done. */
    fun installOnce(components: Components) {
        val settings = components.settings
        if (isInstalling) return
        if (settings.eloraUblockInstalled) {
            components.applicationScope.launch(Dispatchers.Main) {
                // Before that, the engine doesn't take settings yet
                WebExtensionSupport.awaitInitialization()
                useOwnLists(components.core.engine)
            }
            return
        }
        isInstalling = true

        components.applicationScope.launch(Dispatchers.Main) {
            try {
                WebExtensionSupport.awaitInitialization()
                useOwnLists(components.core.engine)
                if (WebExtensionSupport.installedExtensions.containsKey(IFAddonUtils.UBLOCK_ORIGIN.id)) {
                    settings.eloraUblockInstalled = true
                    return@launch
                }

                val engine = components.core.engine
                setDefaultPref(engine, ONBOARDING_COMPLETED_PREF, false)
                EloraAddons.install(components, IFAddonUtils.UBLOCK_ORIGIN) { result ->
                    setDefaultPref(engine, ONBOARDING_COMPLETED_PREF, settings.ironfox.ironFoxOnboardingCompleted)
                    result
                        .onSuccess { settings.eloraUblockInstalled = true }
                        .onFailure { logger.error("Could not install uBlock Origin, will retry on next start", it) }
                }
            } finally {
                isInstalling = false
            }
        }
    }
}
