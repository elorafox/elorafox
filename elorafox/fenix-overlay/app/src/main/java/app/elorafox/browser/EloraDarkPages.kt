/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mozilla.components.concept.engine.Engine
import mozilla.components.concept.engine.webextension.WebExtension
import mozilla.components.feature.addons.Addon
import mozilla.components.support.base.log.logger.Logger
import mozilla.components.support.webextensions.WebExtensionSupport
import org.ironfoxoss.ironfox.utils.GeckoSettingsBridge
import org.ironfoxoss.ironfox.utils.setDefaultPref
import org.mozilla.fenix.R
import org.mozilla.fenix.components.Components
import org.mozilla.fenix.ext.components

private const val DARK_READER_ID = "addon@darkreader.org"
private const val INSTALL_PREF = "xpinstall.enabled"

/**
 * ELORAFOX: "Dark websites" in Settings > Appearance: darkens pages that have no dark look of their own.
 *
 * The add-on Dark Reader does the work. It is installed from addons.mozilla.org the first time it is needed, and is only
 * switched on while the app is dark. It is a normal add-on, so websites can be left out in its own menu.
 */
object EloraDarkPages {
    private val logger = Logger("EloraDarkPages")
    private val darkReader =
        Addon(
            id = DARK_READER_ID,
            downloadUrl = "https://addons.mozilla.org/firefox/downloads/latest/$DARK_READER_ID/latest.xpi",
        )
    private val oneByOne = Mutex()

    /** Whether Dark Reader is being installed. */
    var isInstalling by mutableStateOf(false)
        private set

    /** Saves the user's choice and applies it. */
    fun choose(activity: Activity, isOn: Boolean) {
        val settings = activity.components.settings
        settings.eloraDarkPages = isOn
        // If the user had removed Dark Reader, they want it back now
        if (isOn && !WebExtensionSupport.installedExtensions.containsKey(DARK_READER_ID)) {
            settings.eloraDarkReaderInstalled = false
            settings.eloraDarkPagesActive = false
        }
        follow(activity, isUserWaiting = true)
    }

    /**
     * Switches Dark Reader on or off, to go with the theme of [activity].
     *
     * @param isUserWaiting Whether the user just changed something, so that the open page should change too.
     */
    fun follow(activity: Activity, isUserWaiting: Boolean = false) {
        val isDark =
            activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        follow(activity.applicationContext, isDark, isUserWaiting)
    }

    /** The same for an app that is about to become dark or light. */
    fun follow(context: Context, isDark: Boolean, isUserWaiting: Boolean) {
        val components = context.components
        if (!components.settings.eloraDarkPages && !components.settings.eloraDarkPagesActive) return
        components.applicationScope.launch(Dispatchers.Main) {
            WebExtensionSupport.awaitInitialization()
            oneByOne.withLock { update(context, components, isDark, isUserWaiting) }
        }
    }

    private suspend fun update(context: Context, components: Components, isDark: Boolean, isUserWaiting: Boolean) {
        val settings = components.settings
        val extension = WebExtensionSupport.installedExtensions[DARK_READER_ID]
        if (extension == null && settings.eloraDarkReaderInstalled) {
            // The user removed it in the list of add-ons
            settings.eloraDarkPages = false
            settings.eloraDarkPagesActive = false
            settings.eloraDarkReaderInstalled = false
            return
        }

        val isWanted = settings.eloraDarkPages && isDark
        if (isWanted == settings.eloraDarkPagesActive) return

        fun onChanged() {
            settings.eloraDarkPagesActive = isWanted
            if (isUserWaiting) components.useCases.sessionUseCases.reload()
        }

        if (extension != null) {
            settings.eloraDarkReaderInstalled = true
            if (components.core.engine.setEnabled(extension, isWanted)) onChanged()
            return
        }

        isInstalling = true
        // Works even if the user turned off the installation of add-ons. This is only for this one install
        setDefaultPref(components.core.engine, INSTALL_PREF, true)
        EloraAddons.install(components, darkReader) { result ->
            GeckoSettingsBridge.setXPInstallEnabled(context, components.core.engine)
            result
                .onSuccess {
                    settings.eloraDarkReaderInstalled = true
                    onChanged()
                }
                .onFailure {
                    logger.error("Could not install Dark Reader", it)
                    if (isUserWaiting) {
                        settings.eloraDarkPages = false
                        Toast.makeText(context, R.string.elora_dark_pages_failed, Toast.LENGTH_LONG).show()
                    }
                }
            isInstalling = false
        }
    }

    /** Returns whether it worked. */
    private suspend fun Engine.setEnabled(extension: WebExtension, isEnabled: Boolean): Boolean =
        suspendCancellableCoroutine { waiting ->
            val onError = { error: Throwable ->
                logger.error("Could not switch Dark Reader", error)
                waiting.resume(false)
            }
            if (isEnabled) {
                enableWebExtension(extension, onSuccess = { waiting.resume(true) }, onError = onError)
            } else {
                disableWebExtension(extension, onSuccess = { waiting.resume(true) }, onError = onError)
            }
        }
}
