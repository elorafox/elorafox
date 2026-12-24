/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mozilla.components.concept.engine.Engine
import mozilla.components.support.base.log.logger.Logger
import mozilla.components.support.webextensions.WebExtensionSupport
import org.ironfoxoss.ironfox.utils.IFAddonUtils
import org.ironfoxoss.ironfox.utils.getPref
import org.ironfoxoss.ironfox.utils.setDefaultPref
import org.mozilla.fenix.R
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
     * uBlock Origin starts with its own default filter lists and its phishing list. The user can turn on more, see
     * [listsPage]. IronFox's 27 lists are more than a phone with 2 GB can prepare: Android closes the whole browser.
     *
     * @param location Where uBlock Origin finds the list of its filter lists, see [firstLists] and [OWN_LISTS].
     */
    private suspend fun useLists(engine: Engine, location: String) {
        // IronFox's bridge always writes the default value, so this has to be done on every start
        setDefaultPref(engine, LISTS_PREF, location)
        if (getPref(engine, LISTS_PREF) != location) logger.error("uBlock Origin still uses IronFox's filter lists")
    }

    /**
     * What uBlock Origin reads when it starts for the first time: `res/raw/elora_ublock_lists.json`, a copy of its own
     * assets.json with `"off": false` for the phishing list ("curben-phishing"). From then on uBlock Origin remembers which
     * lists are on, so the user can turn it off, and updates its assets.json itself. Without the "off", that update would
     * turn the list off again: uBlock Origin follows changes in its own defaults, which are the lists without an "off".
     *
     * uBlock Origin takes text with "://" for a full address and adds "?_=..." to it, which the "#" keeps out of the file.
     */
    private suspend fun firstLists(context: Context): String =
        withContext(Dispatchers.IO) {
            val lists = context.resources.openRawResource(R.raw.elora_ublock_lists).bufferedReader().use { it.readText() }
            "data://," + Uri.encode(lists) + "#"
        }

    /** Installs uBlock Origin unless that has already been done. */
    fun installOnce(context: Context, components: Components) {
        val settings = components.settings
        if (isInstalling) return
        if (settings.eloraUblockInstalled) {
            components.applicationScope.launch(Dispatchers.Main) {
                // Before that, the engine doesn't take settings yet
                WebExtensionSupport.awaitInitialization()
                useLists(components.core.engine, OWN_LISTS)
            }
            return
        }
        isInstalling = true

        components.applicationScope.launch(Dispatchers.Main) {
            try {
                WebExtensionSupport.awaitInitialization()
                useLists(components.core.engine, firstLists(context))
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
