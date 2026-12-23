/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.children
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import org.mozilla.fenix.R

/**
 * ELORAFOX: Firefox's own settings lists extend this instead of [PreferenceFragmentCompat], which makes them an
 * [eloraSettingsPage]. They still call showToolbar for their title, which comes here, see [showEloraTitle].
 */
abstract class EloraPreferencePage : PreferenceFragmentCompat() {
    private val header: Toolbar?
        get() = (view as? ViewGroup)?.children?.firstOrNull { it is Toolbar } as? Toolbar

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        dropEmptyIconSpace()
        return eloraSettingsPage(
            content = super.onCreateView(inflater, container, savedInstanceState),
            title = "",
        )
    }

    internal fun showTitle(title: String) {
        val activity = requireActivity() as AppCompatActivity
        activity.title = title
        activity.supportActionBar?.hide()
        header?.title = title
    }
}

/** Many of Firefox's rows leave room for an icon that they don't have. It stays where a row of the same card has one. */
internal fun PreferenceFragmentCompat.dropEmptyIconSpace() {
    val screen: PreferenceGroup? = preferenceScreen
    screen?.dropEmptyIconSpace()
}

private fun PreferenceGroup.dropEmptyIconSpace() {
    val rows = List(preferenceCount) { getPreference(it) }
    val hasIcons = rows.any { it !is PreferenceGroup && it.icon != null }
    rows.forEach { row ->
        if (row is PreferenceGroup) row.dropEmptyIconSpace()
        if (row.layoutResource == R.layout.preference_cat_style) {
            row.layoutResource = R.layout.preference_category_no_icon_style
        }
        if (!hasIcons) row.isIconSpaceReserved = false
    }
}

/** Shows [title] in the page's own header, if it has one. */
fun Fragment.showEloraTitle(title: String): Boolean {
    val page = this as? EloraPreferencePage ?: return false
    page.showTitle(title)
    return true
}
