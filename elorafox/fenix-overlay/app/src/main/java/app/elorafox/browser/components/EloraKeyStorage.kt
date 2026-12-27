/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.components

import android.content.Context
import mozilla.components.lib.dataprotect.Keystore
import mozilla.components.support.base.log.logger.Logger

// Where SecureAbove22AccountStorage keeps the encrypted sign-in for sync
private const val ENCRYPTED_ACCOUNT = "fxaStateAC_kp_post_m"

/**
 * Whether the sign-in for sync can be encrypted with a key from Android's key storage. On some devices, mostly TV
 * boxes, that storage is broken and asking it for a key closes the app (elorafox/edits/stability.py).
 *
 * An encrypted sign-in that is already there always stays with the encrypted storage, so a passing fault never
 * replaces it.
 */
@Suppress("TooGenericExceptionCaught") // Android reports the fault with exceptions of several unrelated kinds
fun canEncryptAccount(context: Context): Boolean {
    if (context.getSharedPreferences(ENCRYPTED_ACCOUNT, Context.MODE_PRIVATE).all.isNotEmpty()) return true
    return try {
        Keystore(context.packageName).encryptBytes(byteArrayOf(1))
        true
    } catch (e: Exception) {
        Logger("EloraKeyStorage").error("Android's key storage doesn't work, using the app's private storage", e)
        false
    }
}
