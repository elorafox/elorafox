/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.content.Context
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.RadioButton
import androidx.core.widget.addTextChangedListener
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import mozilla.components.support.ktx.android.view.hideKeyboard
import mozilla.components.support.ktx.android.view.showKeyboard
import mozilla.components.support.ktx.kotlin.isUrl
import mozilla.components.support.ktx.kotlin.toNormalizedUrl
import org.mozilla.fenix.R

/** ELORAFOX: "Open this page": EloraFox's homepage, or an address typed right on the settings page. */
class EloraHomepageAddressPreference(context: Context, attrs: AttributeSet?) :
    Preference(context, attrs), EloraPlainPreference {

    private var isCustom = false
    private var address = ""
    private var watcher: TextWatcher? = null

    /**
     * Called when the choice or the address changes, with the page to open (empty for EloraFox's homepage) and the
     * typed address, which is kept while EloraFox's homepage is chosen.
     */
    var onChanged: (page: String, address: String) -> Unit = { _, _ -> }

    init {
        layoutResource = R.layout.elora_homepage_address
        isSelectable = false
        isPersistent = false
    }

    fun setPage(page: String, lastAddress: String) {
        isCustom = page.isNotEmpty()
        address = page.ifEmpty { lastAddress }
        notifyChanged()
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val default = holder.findViewById(R.id.elora_homepage_default) as RadioButton
        val custom = holder.findViewById(R.id.elora_homepage_custom) as RadioButton
        val input = holder.findViewById(R.id.elora_homepage_address) as EditText

        fun choose(useCustom: Boolean) {
            isCustom = useCustom
            default.isChecked = !useCustom
            custom.isChecked = useCustom
            save()
        }

        watcher?.let(input::removeTextChangedListener)
        if (input.text.toString() != address) {
            input.setText(address)
        }
        default.isChecked = !isCustom
        custom.isChecked = isCustom

        default.setOnClickListener {
            input.error = null
            input.clearFocus()
            input.hideKeyboard()
            choose(useCustom = false)
        }
        custom.setOnClickListener {
            choose(useCustom = true)
            if (!address.isAddress()) {
                input.requestFocus()
                input.showKeyboard()
            }
        }
        input.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) choose(useCustom = true) }
        input.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) {
                if (address.isAddress()) {
                    input.clearFocus()
                    input.hideKeyboard()
                } else {
                    input.error = context.getString(R.string.elora_homepage_invalid)
                }
            }
            true
        }
        watcher =
            input.addTextChangedListener(
                afterTextChanged = { text ->
                    address = text?.toString().orEmpty().trim()
                    save()
                }
            )
    }

    /** Until the address is complete, the homepage stays EloraFox's own. */
    private fun save() {
        val page = if (isCustom && address.isAddress()) address.toNormalizedUrl() else ""
        onChanged(page, address)
    }

    private fun String.isAddress() = isNotBlank() && isUrl()
}
