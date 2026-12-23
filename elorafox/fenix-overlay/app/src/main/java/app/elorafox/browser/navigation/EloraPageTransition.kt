/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.navigation

import androidx.annotation.IdRes
import androidx.navigation.NavOptions
import org.mozilla.fenix.R

/** Web pages, and the homepage: going between these is no opening of a page. */
private val webPages = setOf(R.id.browserFragment, R.id.externalAppBrowserFragment)
private val notPages =
    webPages +
        setOf(
            R.id.homeFragment,
            R.id.tabManagementFragment,
            R.id.startupFragment,
            R.id.onboardingFragment,
            R.id.unlockPrivateTabsFragment,
        )

/** Whether a destination is a page that slides, and not a web page, the homepage and the like. */
internal fun isPage(@IdRes destination: Int) = destination !in notPages

/**
 * ELORAFOX: lets every page, such as Settings and all of its pages, slide in from the side, and out again on the way
 * back, whatever opens it.
 *
 * What was there before moves along. A web page can't: it is drawn on a surface of its own, which doesn't take part in
 * animations, so it stays where it is and the page slides over it.
 *
 * @param options The options that the page is opened with, if any.
 * @param from What is shown now, or null when the app only starts.
 * @param to The page to open.
 */
internal fun withPageTransition(options: NavOptions?, @IdRes from: Int?, @IdRes to: Int): NavOptions? {
    if (from == null || !isPage(to)) return options
    val builder = NavOptions.Builder()
    if (options != null) {
        builder
            .setLaunchSingleTop(options.shouldLaunchSingleTop())
            .setRestoreState(options.shouldRestoreState())
            .setPopUpTo(options.popUpToId, options.isPopUpToInclusive(), options.shouldPopUpToSaveState())
    }
    builder.setEnterAnim(R.anim.elora_page_in)
    when (from) {
        in webPages ->
            builder
                .setExitAnim(R.anim.elora_page_hold)
                .setPopEnterAnim(R.anim.elora_page_hold)
                .setPopExitAnim(R.anim.elora_page_back_out)
        R.id.homeFragment ->
            builder
                .setExitAnim(R.anim.elora_page_out)
                .setPopEnterAnim(R.anim.elora_page_back_in)
                .setPopExitAnim(R.anim.elora_page_back_out)
        else ->
            builder
                .setExitAnim(R.anim.elora_page_out)
                .setPopEnterAnim(R.anim.slide_in_left)
                .setPopExitAnim(R.anim.slide_out_right)
    }
    return builder.build()
}
