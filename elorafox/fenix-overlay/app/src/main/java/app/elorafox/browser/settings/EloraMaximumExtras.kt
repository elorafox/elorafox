/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.ironfoxoss.ironfox.utils.GeckoSettingsBridge
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.settings.deletebrowsingdata.DeleteBrowsingDataOnQuitType

/** What the protection level leaves alone, and someone who picks Maximum may want too. Only done if they say so. */
internal enum class EloraMaximumExtra(val title: Int, val summary: Int) {
    NoHandyFeatures(R.string.elora_maximum_handy, R.string.elora_maximum_handy_summary) {
        override fun isDone(context: Context) =
            EloraHandyFeature.entries.none { it.isAvailable(context) && it.isOn(context) }

        override fun apply(context: Context) =
            EloraHandyFeature.entries.filter { it.isAvailable(context) }.forEach { it.set(context, false) }
    },
    ForgetOnClose(R.string.elora_maximum_forget, R.string.elora_maximum_forget_summary) {
        override fun isDone(context: Context) = context.components.settings.shouldDeleteBrowsingDataOnQuit

        /** The same as the switch in "Forget everything on close" does. */
        override fun apply(context: Context) {
            val settings = context.components.settings
            DeleteBrowsingDataOnQuitType.entries.forEach { settings.setDeleteDataOnQuit(it, true) }
            settings.shouldDeleteBrowsingDataOnQuit = true
            GeckoSettingsBridge.setSanitizeOnShutdown(context, context.components.core.engine)
            GeckoSettingsBridge.setSanitizeCacheOnShutdown(context, context.components.core.engine)
        }
    };

    abstract fun isDone(context: Context): Boolean

    abstract fun apply(context: Context)

    companion object {
        fun left(context: Context): List<EloraMaximumExtra> = entries.filterNot { it.isDone(context) }
    }
}

/** Asked after picking Maximum. [onAnswer] gets what to do, which is nothing if the user says no. */
@Composable
internal fun EloraMaximumDialog(extras: List<EloraMaximumExtra>, onAnswer: (Set<EloraMaximumExtra>) -> Unit) {
    var chosen by remember { mutableStateOf(extras.toSet()) }
    AlertDialog(
        onDismissRequest = { onAnswer(emptySet()) },
        title = { Text(stringResource(R.string.elora_maximum_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.elora_maximum_text))
                extras.forEach { extra ->
                    val isChosen = extra in chosen
                    Row(
                        Modifier.fillMaxWidth()
                            .toggleable(isChosen, role = Role.Checkbox) { chosen = if (it) chosen + extra else chosen - extra }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = isChosen, onCheckedChange = null)
                        Column {
                            Text(stringResource(extra.title), color = MaterialTheme.colorScheme.onSurface)
                            Text(stringResource(extra.summary), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAnswer(chosen) }, enabled = chosen.isNotEmpty()) {
                Text(stringResource(R.string.elora_maximum_yes))
            }
        },
        dismissButton = {
            TextButton(onClick = { onAnswer(emptySet()) }) { Text(stringResource(R.string.elora_maximum_no)) }
        },
    )
}
