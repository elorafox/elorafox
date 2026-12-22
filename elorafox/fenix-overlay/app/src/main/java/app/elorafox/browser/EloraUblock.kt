/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mozilla.components.support.base.log.logger.Logger
import mozilla.components.support.webextensions.WebExtensionSupport
import org.ironfoxoss.ironfox.utils.IFAddonUtils
import org.ironfoxoss.ironfox.utils.setDefaultPref
import org.mozilla.fenix.components.Components

/** IronFox's Gecko code only lets uBlock Origin install while this pref is false. */
private const val ONBOARDING_COMPLETED_PREF = "browser.ironfox.onboardingCompleted"

/** How long to keep ignoring prompts from our own install after it ended: they can arrive a moment later. */
private const val PROMPT_GRACE_MS = 3_000L

/**
 * Installs uBlock Origin from addons.mozilla.org the first time EloraFox runs, without asking. If that fails, for
 * example without internet, it tries again the next time the app starts. Once installed it is a normal add-on: if the
 * user removes it, it stays removed.
 */
object EloraUblock {
    private val logger = Logger("EloraUblock")

    /** Whether the preset install is running. */
    @Volatile
    var isInstalling = false
        private set

    /** Whether a prompt about the add-on [id] comes from the preset install. */
    fun owns(id: String) = isInstalling && id == IFAddonUtils.UBLOCK_ORIGIN.id

    /** Installs uBlock Origin unless that has already been done. */
    fun installOnce(components: Components) {
        val settings = components.settings
        if (isInstalling || settings.eloraUblockInstalled) return
        isInstalling = true

        components.applicationScope.launch(Dispatchers.Main) {
            try {
                WebExtensionSupport.awaitInitialization()
                if (WebExtensionSupport.installedExtensions.containsKey(IFAddonUtils.UBLOCK_ORIGIN.id)) {
                    settings.eloraUblockInstalled = true
                    return@launch
                }

                val engine = components.core.engine
                setDefaultPref(engine, ONBOARDING_COMPLETED_PREF, false)
                val result = IFAddonUtils.installAddon(components, IFAddonUtils.UBLOCK_ORIGIN)
                setDefaultPref(engine, ONBOARDING_COMPLETED_PREF, settings.ironfox.ironFoxOnboardingCompleted)

                result
                    .onSuccess { settings.eloraUblockInstalled = true }
                    .onFailure { logger.error("Could not install uBlock Origin, will retry on next start", it) }
                delay(PROMPT_GRACE_MS)
            } finally {
                isInstalling = false
            }
        }
    }
}
