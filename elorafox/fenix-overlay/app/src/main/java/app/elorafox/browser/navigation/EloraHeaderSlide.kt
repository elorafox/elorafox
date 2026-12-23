/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.navigation

import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.annotation.AnimRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ancestors
import androidx.core.view.children
import androidx.core.view.doOnPreDraw
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import org.mozilla.fenix.R

/** Longer than any slide. */
private const val AFTER_SLIDE_MS = 400L

/** Above the pages, also those that are drawn after the header. */
private const val ABOVE_PAGES = 100f

/**
 * ELORAFOX: lets Firefox's header slide together with the page that it belongs to. Firefox has a single header above all
 * pages, which appears and disappears at once, and moves the page below it.
 */
internal class EloraHeaderSlide(private val activity: AppCompatActivity) {
    /** Call this when [page] is shown and the header is already as it wants it. */
    fun onPageShown(page: Fragment) {
        val header = activity.findViewById<View>(R.id.navigationToolbar) ?: return
        val space = activity.findViewById<View>(R.id.container) ?: return
        val pages = page.view?.parent as? ViewGroup ?: return
        val leaving = pages.children.filter { it !== page.view }.toList()
        // The space for the pages only changes with the next layout, so it still tells how it was
        val wasShown = space.top > (space.parent as View).paddingTop
        val isShown = activity.supportActionBar?.isShowing == true
        if (leaving.isEmpty() || isShown == wasShown) return

        if (isShown) {
            header.slide(R.anim.elora_page_in)
        } else {
            val isPage = page.findNavController().currentDestination?.id?.let(::isPage) == true
            header.slide(if (isPage) R.anim.slide_out_right else R.anim.elora_page_back_out)
        }
        keepInPlace(leaving, space)
    }

    /** A header that is gone is still drawn as long as it slides. */
    private fun View.slide(@AnimRes slide: Int) {
        translationZ = ABOVE_PAGES
        startAnimation(AnimationUtils.loadAnimation(context, slide))
        postDelayed({ translationZ = 0f }, AFTER_SLIDE_MS)
    }

    /** The [space] for the pages just became smaller or bigger. The [leaving] ones stay where they were. */
    private fun keepInPlace(leaving: List<View>, space: View) {
        val top = space.top
        val root = space.parent as ViewGroup
        val around = leaving.first().ancestors.takeWhile { it !== root }.filterIsInstance<ViewGroup>().toList() + root
        val clipping = around.filter { it.clipChildren }
        clipping.forEach { it.clipChildren = false }
        space.doOnPreDraw {
            leaving.forEach { it.translationY = (top - space.top).toFloat() }
        }
        space.postDelayed(
            {
                leaving.forEach { it.translationY = 0f }
                clipping.forEach { it.clipChildren = true }
            },
            AFTER_SLIDE_MS,
        )
    }
}
