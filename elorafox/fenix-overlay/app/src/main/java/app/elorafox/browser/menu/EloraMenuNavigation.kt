/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.menu

import androidx.navigation.NavController
import androidx.navigation.NavDirections
import androidx.navigation.NavOptions
import org.mozilla.fenix.R

/** Not pages of their own: these switch between the homepage, tabs and the tab overview. */
private val notPages =
    setOf(R.id.homeFragment, R.id.browserFragment, R.id.externalAppBrowserFragment, R.id.tabManagementFragment)

/**
 * ELORAFOX: lets the page that the menu opens, such as Settings, slide in from the side, and out again on the way back.
 *
 * The homepage moves along. A web page can't: it is drawn on a surface of its own, which doesn't take part in
 * animations, so it stays where it is and the page slides over it.
 */
internal fun NavOptions.Builder.slideToPage(navController: NavController, directions: NavDirections): NavOptions.Builder {
    val destination = navController.graph.getAction(directions.actionId)?.destinationId
    if (destination == null || destination in notPages) return this
    val isOverHomepage = navController.previousBackStackEntry?.destination?.id == R.id.homeFragment
    return setEnterAnim(R.anim.elora_page_in)
        .setExitAnim(if (isOverHomepage) R.anim.elora_page_out else R.anim.elora_page_hold)
        .setPopEnterAnim(if (isOverHomepage) R.anim.elora_page_back_in else R.anim.elora_page_hold)
        .setPopExitAnim(R.anim.elora_page_back_out)
}
