/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser

import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.Window
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnDetach
import java.lang.ref.WeakReference

/*
 * ELORAFOX: Firefox keeps most pages clear of the status bar by giving the whole window a padding, which it takes away
 * for the pages that draw behind the status bar. While one page slides over another both are visible, so the page that
 * leaves would jump by the height of the status bar. What is here keeps it in place.
 */

/** Remembers the page that is shown, to hold on to it when the next one changes the window's padding. */
class EloraPageHolder {
    private var shown = WeakReference<View>(null)

    /**
     * To be called right before [window] loses its padding for [next]. The page that leaves isn't laid out anymore, so
     * it is moved by the size of the padding instead.
     */
    fun beforeClearing(window: Window, next: View) {
        val root = window.decorView.findViewById<View>(android.R.id.content)
        val leaving = shown.get()
        if (leaving == null || leaving === next || !leaving.isAttachedToWindow) return
        leaving.translationX += root.paddingLeft
        leaving.translationY += root.paddingTop
    }

    /**
     * To be called right before [window] gets its padding back for [next]. The padding only arrives with the next
     * insets, so the page that leaves is moved right before the first frame that has it.
     */
    fun beforeSetting(window: Window, next: View) {
        val root = window.decorView.findViewById<ViewGroup>(android.R.id.content)
        val leaving = shown.get()
        if (leaving == null || leaving === next || !leaving.isAttachedToWindow || root.paddingTop != 0) return
        root.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    val isSet = root.paddingTop != 0
                    if (isSet && leaving.isAttachedToWindow) {
                        leaving.translationX -= root.paddingLeft
                        leaving.translationY -= root.paddingTop
                        leaving.drawOverPaddingOf(root)
                    }
                    if (isSet || !leaving.isAttachedToWindow) root.viewTreeObserver.removeOnPreDrawListener(this)
                    return true
                }
            },
        )
    }

    /** Lets this page draw behind the status bar until it is gone, even though [root] has a padding there. */
    private fun View.drawOverPaddingOf(root: ViewGroup) {
        val parents = generateSequence(parent as? ViewGroup) { if (it === root) null else it.parent as? ViewGroup }
        val clipping = parents.filter { it.clipChildren }.toList()
        val clippedToPadding = root.clipToPadding
        clipping.forEach { it.clipChildren = false }
        root.clipToPadding = false
        doOnDetach {
            clipping.forEach { it.clipChildren = true }
            root.clipToPadding = clippedToPadding
        }
    }

    /** To be called once the window's padding is right for [page]. */
    fun onShown(page: View) {
        shown = WeakReference(page)
    }
}

/** What is left of [insets] for this view after the padding that the window already has. */
internal fun View.insetsInsideWindowPadding(insets: WindowInsetsCompat): WindowInsetsCompat {
    val root = rootView.findViewById<View>(android.R.id.content) ?: return insets
    return insets.inset(root.paddingLeft, root.paddingTop, root.paddingRight, root.paddingBottom)
}

/** For pages in Compose that draw behind the status bar: keeps them in place while they leave. */
internal fun View.withInsetsInsideWindowPadding(): View = apply {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets -> view.insetsInsideWindowPadding(insets) }
}
