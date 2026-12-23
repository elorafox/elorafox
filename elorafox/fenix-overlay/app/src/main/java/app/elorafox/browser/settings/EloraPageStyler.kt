/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.app.Activity
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.navigation.fragment.NavHostFragment
import androidx.preference.PreferenceFragmentCompat
import app.elorafox.browser.navigation.EloraHeaderSlide
import app.elorafox.browser.ui.EloraPageGlassDrawable
import com.google.android.material.R as materialR
import mozilla.components.support.ktx.android.content.getColorFromAttr
import org.mozilla.fenix.R
import org.mozilla.fenix.e2e.SystemInsetsPaddedFragment

// Firefox's header, see navigation_toolbar.xml
private const val HEADER_ELEVATION_DP = 8
private const val HEADER_HEIGHT_DP = 56
private const val HEADER_TITLE_MARGIN_DP = 16

private const val ROWS_STILL_MS = 1000L

/** Where Firefox keeps its pages, apart from the homepage and the ones that show websites. */
private val PAGE_PACKAGES =
    listOf(
            "settings",
            "addons",
            "translations",
            "exceptions",
            "iconpicker",
            "nimbus",
            "components.menu.compose.customize",
            "library",
            "bookmarks",
            "downloads.listscreen",
            "home.topsites",
            "home.pocket",
            "trackingprotection",
            "share",
            "crashes",
            "webcompat",
        )
        .map { "org.mozilla.fenix.$it." }

/**
 * ELORAFOX: a page of Firefox that isn't a plain list of settings, such as the history, the bookmarks, the extensions
 * and the ones made in Compose. They keep their own layout and Firefox's header, and get EloraFox's background from [EloraPageStyler].
 */
private val Fragment.isStyledPage: Boolean
    get() = this is SystemInsetsPaddedFragment && PAGE_PACKAGES.any { javaClass.name.startsWith(it) }

/** Puts EloraFox's frosted background behind Firefox's own pages and their header. */
class EloraPageStyler(private val activity: AppCompatActivity) : FragmentManager.FragmentLifecycleCallbacks() {
    private val headerSlide = EloraHeaderSlide(activity)

    override fun onFragmentViewCreated(fm: FragmentManager, f: Fragment, v: View, savedInstanceState: Bundle?) {
        if (f.parentFragment !is NavHostFragment) return
        if (f is PreferenceFragmentCompat) f.keepRowsStillAtFirst()
        if (!f.isStyledPage) return
        val colors = EloraPageColors(v.context)
        v.background = EloraPageBackground(v, colors) { activity.supportActionBar?.isShowing == true }
        val list = (f as? PreferenceFragmentCompat)?.listView ?: return
        f.setDivider(null)
        list.isVerticalScrollBarEnabled = false
        f.dropEmptyIconSpace()
        list.addItemDecoration(EloraCardDecoration(v.context, colors.card))
    }

    override fun onFragmentResumed(fm: FragmentManager, f: Fragment) {
        if (f.parentFragment !is NavHostFragment) return
        f.styleEloraHeader()
        headerSlide.onPageShown(f)
    }
}

/** Firefox hides some rows right after a page opens. The others move up at once then, not one after the other. */
private fun PreferenceFragmentCompat.keepRowsStillAtFirst() {
    val list = listView ?: return
    val animator = list.itemAnimator ?: return
    list.itemAnimator = null
    list.postDelayed({ list.itemAnimator = animator }, ROWS_STILL_MS)
}

/** The same for the page that is open now. The history colors the header itself when its rows change. */
fun Activity.styleEloraHeader() {
    val pages = (this as? AppCompatActivity)?.supportFragmentManager?.findFragmentById(R.id.container) as? NavHostFragment
    pages?.childFragmentManager?.primaryNavigationFragment?.styleEloraHeader()
}

/** Makes Firefox's header and the space of the status bar a part of the page, or as they were for other pages. */
fun Fragment.styleEloraHeader() {
    val activity = activity as? AppCompatActivity ?: return
    val window = activity.findViewById<View>(android.R.id.content)
    val header = activity.findViewById<Toolbar>(R.id.navigationToolbar)
    val density = activity.resources.displayMetrics.density
    if (isStyledPage) {
        val colors = EloraPageColors(activity)
        val hasHeader = activity.supportActionBar?.isShowing == true
        window.background = colors.behind(window, if (hasHeader) colors.header else colors.page)
        header?.background = colors.behind(header, colors.header)
        header?.elevation = 0f
        header?.minimumHeight = (TOOLBAR_HEIGHT_DP * density).toInt()
        header?.titleMarginStart = 0
        view?.invalidate()
    } else {
        window.background = null
        // A hidden header may still slide away, with its own look
        if (activity.supportActionBar?.isShowing != true) return
        header?.setBackgroundColor(activity.getColorFromAttr(materialR.attr.colorSurface))
        header?.elevation = HEADER_ELEVATION_DP * density
        header?.minimumHeight = (HEADER_HEIGHT_DP * density).toInt()
        header?.titleMarginStart = (HEADER_TITLE_MARGIN_DP * density).toInt()
    }
}

private fun EloraPageColors.behind(view: View, color: Int): Drawable =
    glass?.let { EloraGlassPart(view, EloraPageGlassDrawable(it)) } ?: color.toDrawable()

/** The part of the window's [glass] that is behind [view], so that views next to each other look like one page. */
private class EloraGlassPart(private val view: View, private val glass: Drawable) : EloraDrawable() {
    override fun draw(canvas: Canvas) {
        val window = view.rootView
        // Where the view is laid out: while a page slides, its background slides with it
        val parents = generateSequence(view) { it.parent as? View }
        val x = parents.sumOf { it.left }
        val y = parents.sumOf { it.top }
        glass.setBounds(-x, -y, window.width - x, window.height - y)
        canvas.save()
        canvas.clipRect(bounds)
        glass.draw(canvas)
        canvas.restore()
    }
}

/** The background of a page below Firefox's header: the same sheet with rounded corners as on EloraFox's own pages. */
private class EloraPageBackground(view: View, private val colors: EloraPageColors, private val hasHeader: () -> Boolean) :
    EloraDrawable() {
    private val behind = colors.behind(view, colors.header)
    private val corner = SHEET_CORNER_DP * view.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.page }

    override fun draw(canvas: Canvas) {
        behind.bounds = bounds
        behind.draw(canvas)
        val right = bounds.right.toFloat()
        val bottom = bounds.bottom.toFloat()
        if (hasHeader()) {
            canvas.save()
            canvas.clipRect(bounds)
            canvas.drawRoundRect(0f, 0f, right, bottom + corner, corner, corner, paint)
            canvas.restore()
        } else if (colors.glass == null) {
            canvas.drawRect(0f, 0f, right, bottom, paint)
        }
    }
}

private abstract class EloraDrawable : Drawable() {
    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}

/** Lets EloraFox's background show through what Firefox draws in Compose on its pages. */
@Composable
fun EloraPageTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    val isOnPage = remember(view) { view.isOnStyledPage() }
    if (!isOnPage) {
        content()
        return
    }
    val scheme = MaterialTheme.colorScheme
    val selection = LocalTextSelectionColors.current
    MaterialTheme(
        colorScheme =
            remember(scheme) {
                scheme.copy(surface = scheme.surface.copy(alpha = 0f), background = scheme.background.copy(alpha = 0f))
            },
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography,
    ) {
        // MaterialTheme replaces these with its own
        CompositionLocalProvider(LocalTextSelectionColors provides selection, content = content)
    }
}

private fun View.isOnStyledPage(): Boolean {
    val fragment =
        generateSequence(this) { it.parent as? View }
            .firstNotNullOfOrNull { it.getTag(androidx.fragment.R.id.fragment_container_view_tag) as? Fragment }
    return fragment is EloraPreferencePage || fragment?.isStyledPage == true
}
