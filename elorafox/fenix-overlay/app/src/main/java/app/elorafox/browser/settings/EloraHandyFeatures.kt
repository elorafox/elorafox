/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import org.ironfoxoss.ironfox.utils.GeckoSettingsBridge
import org.ironfoxoss.ironfox.utils.IronFoxPreferences
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.ext.getPreferenceKey

/**
 * ELORAFOX: features most people expect from a browser that cost some privacy. They are on by default (see IFPrefs.kt
 * and IronFoxSettings.kt) and can be turned off one by one, or all together.
 */
internal enum class EloraHandyFeature(@StringRes val title: Int, @StringRes val summary: Int) {
    ProtectedMedia(R.string.elora_handy_media, R.string.elora_handy_media_summary) {
        override fun isOn(context: Context) = IronFoxPreferences.isEMEEnabled(context)

        override fun set(context: Context, isOn: Boolean) {
            IronFoxPreferences.setEMEEnabled(context, isOn)
            GeckoSettingsBridge.setEMEEnabled(context, context.components.core.engine)
        }
    },
    Passwords(R.string.elora_handy_passwords, R.string.elora_handy_passwords_summary) {
        override fun isOn(context: Context) =
            with(context.components.settings) { shouldPromptToSaveLogins || shouldAutofillLogins }

        override fun set(context: Context, isOn: Boolean) {
            val settings = context.components.settings
            val engine = context.components.core.engine
            settings.shouldPromptToSaveLogins = isOn
            // The other half of the two choices in "Save passwords"
            settings.preferences.edit { putBoolean(context.getPreferenceKey(R.string.pref_key_never_save_logins), !isOn) }
            settings.shouldAutofillLogins = isOn
            engine.settings.loginAutofillEnabled = isOn
            GeckoSettingsBridge.setPasswordManagerEnabled(context, engine)
        }
    },
    Addresses(R.string.elora_handy_addresses, R.string.elora_handy_addresses_summary) {
        override fun isAvailable(context: Context) = super.isAvailable(context) && context.components.settings.addressFeature

        override fun isOn(context: Context) = context.components.settings.shouldAutofillAddressDetails

        override fun set(context: Context, isOn: Boolean) {
            context.components.settings.shouldAutofillAddressDetails = isOn
            GeckoSettingsBridge.setAddressAutofillEnabled(context, context.components.core.engine)
        }
    },
    Cards(R.string.elora_handy_cards, R.string.elora_handy_cards_summary) {
        override fun isOn(context: Context) = context.components.settings.shouldAutofillCreditCardDetails

        override fun set(context: Context, isOn: Boolean) {
            context.components.settings.shouldAutofillCreditCardDetails = isOn
            GeckoSettingsBridge.setCardAutofillEnabled(context, context.components.core.engine)
        }
    };

    /** Firefox can fill in addresses in some countries only, and cars can lack all of it. */
    open fun isAvailable(context: Context): Boolean =
        this == ProtectedMedia || context.components.settings.isAutofillSupported

    abstract fun isOn(context: Context): Boolean

    abstract fun set(context: Context, isOn: Boolean)
}

/** One switch for all handy features, and one for each with what it does and why someone would turn it off. */
@Composable
internal fun EloraHandyFeatures(palette: EloraPalette) {
    val context = LocalContext.current
    val features = remember { EloraHandyFeature.entries.filter { it.isAvailable(context) } }
    var on by remember { mutableStateOf(features.filter { it.isOn(context) }.toSet()) }

    fun change(changed: List<EloraHandyFeature>, isOn: Boolean) {
        changed.forEach { it.set(context, isOn) }
        on = features.filter { it.isOn(context) }.toSet()
        context.components.useCases.sessionUseCases.reload.invoke()
    }

    EloraSectionTitle(stringResource(R.string.elora_handy), palette.accent)
    EloraCard {
        EloraSwitchRow(
            title = stringResource(R.string.elora_handy_all),
            summary =
                stringResource(
                    when (on.size) {
                        0 -> R.string.elora_handy_all_off
                        features.size -> R.string.elora_handy_all_on
                        else -> R.string.elora_handy_all_some
                    }
                ),
            checked = on.isNotEmpty(),
            palette = palette,
            onChange = { change(features, it) },
        )
        features.forEach { feature ->
            EloraSwitchRow(
                title = stringResource(feature.title),
                summary = stringResource(feature.summary),
                checked = feature in on,
                palette = palette,
                onChange = { change(listOf(feature), it) },
            )
        }
    }
}
