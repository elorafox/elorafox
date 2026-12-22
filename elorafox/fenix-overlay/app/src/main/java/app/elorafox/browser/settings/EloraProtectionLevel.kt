/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.content.Context
import androidx.annotation.StringRes
import org.ironfoxoss.ironfox.utils.GeckoSettingsBridge
import org.ironfoxoss.ironfox.utils.IronFoxPreferences
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components

/**
 * ELORAFOX: presets for the IronFox settings that trade working websites for privacy.
 *
 * Tracking protection, IronFox's fingerprinting protection and uBlock Origin do not depend on the level.
 *
 * @property fastJavaScript JavaScript's just-in-time compiler. When off, extensions keep it so uBlock Origin stays fast.
 * @property hidesIdentity Whether sites are asked for English pages and see the UTC time zone.
 * @property limitsReferrer Whether other sites are no longer told which page a link was on.
 */
internal enum class EloraProtectionLevel(
    @StringRes val title: Int,
    @StringRes val summary: Int,
    @StringRes val details: Int,
    private val fastJavaScript: Boolean,
    private val webGl: Boolean,
    private val webAssembly: Boolean,
    private val hidesIdentity: Boolean,
    private val limitsReferrer: Boolean,
) {
    Balanced(
        R.string.elora_level_balanced,
        R.string.elora_level_balanced_summary,
        R.string.elora_level_balanced_details,
        fastJavaScript = true,
        webGl = true,
        webAssembly = true,
        hidesIdentity = false,
        limitsReferrer = false,
    ),
    Strict(
        R.string.elora_level_strict,
        R.string.elora_level_strict_summary,
        R.string.elora_level_strict_details,
        fastJavaScript = false,
        webGl = true,
        webAssembly = true,
        hidesIdentity = false,
        limitsReferrer = true,
    ),
    Maximum(
        R.string.elora_level_maximum,
        R.string.elora_level_maximum_summary,
        R.string.elora_level_maximum_details,
        fastJavaScript = false,
        webGl = false,
        webAssembly = false,
        hidesIdentity = true,
        limitsReferrer = true,
    );

    private fun isActive(context: Context): Boolean =
        with(IronFoxPreferences) {
            isJITEnabled(context) == fastJavaScript &&
                (fastJavaScript || isJITTrustedPrincipalsEnabled(context)) &&
                isWebGLDisabled(context) != webGl &&
                isWASMEnabled(context) == webAssembly &&
                isSpoofEnglishEnabled(context) == hidesIdentity &&
                isSpoofTimezoneEnabled(context) == hidesIdentity &&
                isRefererXOriginBaseDomainsMatch(context) == limitsReferrer &&
                !isRefererXOriginHostsMatch(context)
        }

    /** Switches to this level. Returns whether EloraFox has to be closed and opened again to finish. */
    fun apply(context: Context): Boolean {
        val needsRestart =
            IronFoxPreferences.isJITEnabled(context) != fastJavaScript ||
                IronFoxPreferences.isSpoofEnglishEnabled(context) != hidesIdentity
        with(IronFoxPreferences) {
            setJITEnabled(context, fastJavaScript)
            setJITTrustedPrincipalsEnabled(context, !fastJavaScript)
            setWebGLDisabled(context, !webGl)
            setWASMEnabled(context, webAssembly)
            setSpoofEnglishEnabled(context, hidesIdentity)
            setSpoofTimezoneEnabled(context, hidesIdentity)
            setRefererXOriginAlways(context, !limitsReferrer)
            setRefererXOriginBaseDomainsMatch(context, limitsReferrer)
            setRefererXOriginHostsMatch(context, false)
        }
        val engine = context.components.core.engine
        with(GeckoSettingsBridge) {
            setJITEnabled(context, engine)
            setJITTrustedPrincipalsEnabled(context, engine)
            setWebGLDisabled(context, engine)
            setWASMEnabled(context, engine)
            setSpoofEnglishEnabled(context, engine)
            setSpoofTimezoneEnabled(context, engine)
            setRefererXOriginPolicy(context, engine)
        }
        context.components.useCases.sessionUseCases.reload.invoke()
        return needsRestart
    }

    companion object {
        /** The level the settings match, or null if the user changed some of them. */
        fun current(context: Context): EloraProtectionLevel? = entries.find { it.isActive(context) }

        @StringRes fun titleOfCurrent(context: Context): Int = current(context)?.title ?: R.string.elora_level_custom
    }
}
