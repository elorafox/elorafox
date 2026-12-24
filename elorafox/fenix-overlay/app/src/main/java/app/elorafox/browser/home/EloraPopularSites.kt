/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.home

import androidx.annotation.DrawableRes
import androidx.core.net.toUri
import mozilla.components.support.ktx.android.net.hostWithoutCommonPrefixes
import org.mozilla.fenix.R
import org.mozilla.fenix.home.topsites.store.PopularSite

/**
 * The sites suggested in "Add to homepage", in the order they are shown. Nobody pays to be here.
 *
 * The icons are part of the app, so neither the panel nor the homepage has to fetch them. To add a site, add its icon
 * as `drawable/elora_site_<name>.xml` and a line here.
 */
object EloraPopularSites {
    private class Site(val title: String, val url: String, val host: String, @param:DrawableRes val icon: Int)

    private val sites =
        listOf(
            Site("Wikipedia", "https://www.wikipedia.org/", "wikipedia.org", R.drawable.elora_site_wikipedia),
            Site("DuckDuckGo", "https://duckduckgo.com/", "duckduckgo.com", R.drawable.elora_site_duckduckgo),
            Site("Proton", "https://proton.me/", "proton.me", R.drawable.elora_site_proton),
            Site("GitHub", "https://github.com/", "github.com", R.drawable.elora_site_github),
            Site("Reddit", "https://www.reddit.com/", "reddit.com", R.drawable.elora_site_reddit),
            Site("YouTube", "https://www.youtube.com/", "youtube.com", R.drawable.elora_site_youtube),
            Site("Mastodon", "https://joinmastodon.org/", "joinmastodon.org", R.drawable.elora_site_mastodon),
            Site(
                "OpenStreetMap",
                "https://www.openstreetmap.org/",
                "openstreetmap.org",
                R.drawable.elora_site_openstreetmap,
            ),
        )

    /** The suggested sites, without those whose host is in [excludedHosts]. */
    fun suggestions(excludedHosts: Set<String>): List<PopularSite> =
        sites.filterNot { it.host in excludedHosts }.map { PopularSite(title = it.title, url = it.url, iconUrl = null) }

    /** The bundled icon for [url], or null if it isn't one of the suggested sites. */
    @DrawableRes
    fun iconFor(url: String): Int? {
        val host = url.toUri().hostWithoutCommonPrefixes ?: return null
        return sites.firstOrNull { it.host == host }?.icon
    }
}
