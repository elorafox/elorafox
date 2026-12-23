/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser

import android.app.ActivityManager
import android.content.Context

/** ELORAFOX: what the phone can handle. */
object EloraPhone {
    /** Phones sold with 2 GB have a bit less for Android. */
    private const val LITTLE_MEMORY_BYTES = 2_500_000_000L

    /** Whether this is a phone with 2 GB of memory or less. Most of them don't say so through isLowRamDevice. */
    fun hasLittleMemory(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
        return manager.isLowRamDevice || memory.totalMem < LITTLE_MEMORY_BYTES
    }
}
