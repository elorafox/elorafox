/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.ui

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import java.util.Collections
import java.util.IdentityHashMap

private const val KEEP_MILLIS = 30_000L

private val kept = Collections.newSetFromMap(IdentityHashMap<View, Boolean>())

/**
 * Keeps [view], which shows websites, in memory for a while after it left the screen. Before Android 12L the phone may
 * still draw with its surface then, and crashes if a memory cleanup took it away (elorafox/edits/stability.py).
 */
fun keepAfterDetach(view: View) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) return
    val handler = Handler(Looper.getMainLooper())
    view.addOnAttachStateChangeListener(
        object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                kept.remove(v)
            }

            override fun onViewDetachedFromWindow(v: View) {
                kept.add(v)
                handler.postDelayed({ if (!v.isAttachedToWindow) kept.remove(v) }, KEEP_MILLIS)
            }
        }
    )
}
