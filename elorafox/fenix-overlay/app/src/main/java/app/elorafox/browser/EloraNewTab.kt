/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser

import android.os.SystemClock
import androidx.navigation.NavController
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mozilla.components.browser.state.state.BrowserState
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.lib.state.helpers.AbstractBinding
import org.mozilla.fenix.NavGraphDirections
import org.mozilla.fenix.R
import org.mozilla.fenix.utils.Settings

/**
 * ELORAFOX: new tabs that open the user's own homepage address.
 *
 * Firefox shows its homepage screen after opening a new tab. When that tab holds a web page instead,
 * [EloraNewTabBinding] moves on to the browser.
 */
object EloraNewTab {
    internal class Opened(val tabId: String, val time: Long)

    internal val opened = MutableStateFlow<Opened?>(null)

    /** The address new tabs open, or null for EloraFox's homepage. */
    fun url(settings: Settings): String? =
        settings.eloraHomepageUrl.takeIf {
            it.isNotBlank() && settings.eloraToolbarHome && settings.eloraHomepageInNewTabs
        }

    fun onOpened(tabId: String) {
        opened.value = Opened(tabId, SystemClock.elapsedRealtime())
    }
}

/** Shows the web page of a tab from [EloraNewTab] when the app lands on the homepage screen right after opening it. */
class EloraNewTabBinding(
    browserStore: BrowserStore,
    private val navController: NavController,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) : AbstractBinding<BrowserState>(browserStore, mainDispatcher) {

    override suspend fun onState(flow: Flow<BrowserState>) {
        combine(
                flow.map { it.selectedTabId }.distinctUntilChanged(),
                navController.currentBackStackEntryFlow.map { it.destination.id },
                EloraNewTab.opened,
            ) { selectedTabId, destinationId, opened ->
                opened?.takeIf { it.tabId == selectedTabId && destinationId == R.id.homeFragment }
            }
            .collect { opened ->
                if (opened == null || navController.currentDestination?.id != R.id.homeFragment) return@collect
                EloraNewTab.opened.value = null
                // Later visits to the homepage screen are the user's own
                if (SystemClock.elapsedRealtime() - opened.time < MAX_AGE_MS) {
                    navController.navigate(NavGraphDirections.actionGlobalBrowser())
                }
            }
    }

    private companion object {
        const val MAX_AGE_MS = 5000L
    }
}
