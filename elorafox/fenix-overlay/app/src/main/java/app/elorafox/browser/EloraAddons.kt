/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.delay
import mozilla.components.browser.engine.gecko.webextension.EloraNewTabs
import mozilla.components.feature.addons.Addon
import org.ironfoxoss.ironfox.utils.IFAddonUtils
import org.mozilla.fenix.components.Components

/** How long to keep ignoring prompts and tabs from our own install after it ended: they can arrive a moment later. */
private const val GRACE_MS = 8_000L

/** ELORAFOX: installs the add-ons that EloraFox offers itself, without questions, messages or welcome pages. */
object EloraAddons {
    private val installing = ConcurrentHashMap.newKeySet<String>()

    /** Whether any of these installs is running. */
    val isInstalling
        get() = installing.isNotEmpty()

    /** Whether a prompt about the add-on [id] comes from one of these installs. */
    fun owns(id: String) = id in installing

    /** Installs [addon]. [onDone] is called as soon as that worked or failed. */
    suspend fun install(components: Components, addon: Addon, onDone: suspend (Result<Addon>) -> Unit) {
        EloraNewTabs.isBlocked = ::owns
        installing += addon.id
        try {
            onDone(IFAddonUtils.installAddon(components, addon))
            delay(GRACE_MS)
        } finally {
            installing -= addon.id
        }
    }
}
