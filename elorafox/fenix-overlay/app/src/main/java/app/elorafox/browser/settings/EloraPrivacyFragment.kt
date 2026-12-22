/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import kotlin.system.exitProcess
import mozilla.components.feature.addons.Addon
import mozilla.components.support.webextensions.WebExtensionSupport
import mozilla.components.ui.icons.R as iconsR
import org.ironfoxoss.ironfox.utils.IFAddonUtils
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.hideToolbar
import org.mozilla.fenix.ext.requireComponents
import org.mozilla.fenix.theme.FirefoxTheme

/** ELORAFOX: Settings > Privacy & Security. Advanced mode adds IronFox's own settings, grouped. */
class EloraPrivacyFragment : Fragment() {

    override fun onResume() {
        super.onResume()
        hideToolbar()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        content {
            FirefoxTheme { Screen() }
        }

    private fun open(destination: Int, sectionId: String? = null) =
        openEloraPage(R.id.eloraPrivacyFragment, destination, sectionId)

    @Composable
    private fun Screen() {
        val settings = requireComponents.settings
        val palette = eloraPalette()
        var isAdvanced by remember { mutableStateOf(settings.eloraAdvancedMode) }
        var level by remember { mutableStateOf(EloraProtectionLevel.current(requireContext())) }
        var needsRestart by remember { mutableStateOf(false) }

        EloraPage(
            title = stringResource(R.string.elora_settings_privacy),
            palette = palette,
            onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() },
        ) {
            EloraSectionTitle(stringResource(R.string.elora_privacy_level), palette.accent)
            LevelCards(level, palette) {
                if (it.apply(requireContext())) needsRestart = true
                level = it
            }

            EloraSectionTitle(stringResource(R.string.elora_settings_everyday), palette.accent)
            EloraCard {
                UblockRow(palette)
                EloraLinkRow(
                    title = stringResource(R.string.elora_privacy_forget),
                    summary =
                        stringResource(
                            if (settings.shouldDeleteBrowsingDataOnQuit) {
                                R.string.elora_privacy_forget_on
                            } else {
                                R.string.elora_privacy_forget_off
                            }
                        ),
                    palette = palette,
                    onClick = { open(R.id.deleteBrowsingDataOnQuitFragment) },
                )
                EloraLinkRow(
                    title = stringResource(R.string.elora_privacy_dns),
                    summary = stringResource(R.string.elora_privacy_dns_summary),
                    palette = palette,
                    onClick = { open(R.id.dohSettingsFragment) },
                )
            }

            EloraSectionTitle(stringResource(R.string.elora_privacy_data), palette.accent)
            DataCard(palette)

            if (isAdvanced) {
                EloraSectionTitle(stringResource(R.string.elora_privacy_finer), MaterialTheme.colorScheme.tertiary)
                FinerCard(palette)
            } else {
                TextButton(
                    onClick = {
                        settings.eloraAdvancedMode = true
                        isAdvanced = true
                    },
                    modifier = Modifier.padding(start = 12.dp, top = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.elora_privacy_go_advanced),
                        color = palette.accent,
                        fontSize = 13.5.sp,
                        style = FirefoxTheme.typography.button,
                    )
                }
            }
        }

        if (needsRestart) RestartDialog(onDismiss = { needsRestart = false })
    }

    @Composable
    private fun DataCard(palette: EloraPalette) {
        val settings = requireComponents.settings
        EloraCard {
            if (settings.isAutofillSupported) {
                EloraLinkRow(
                    title = stringResource(R.string.preferences_passwords_logins_and_passwords_2),
                    icon = iconsR.drawable.mozac_ic_login_24,
                    palette = palette,
                    onClick = { open(R.id.savedLoginsAuthFragment) },
                )
                EloraLinkRow(
                    title = stringResource(R.string.preferences_credit_cards_2),
                    icon = iconsR.drawable.mozac_ic_credit_card_24,
                    palette = palette,
                    onClick = { open(R.id.autofill_graph) },
                )
            }
            EloraLinkRow(
                title = stringResource(R.string.preferences_site_settings),
                icon = iconsR.drawable.mozac_ic_permission_24,
                palette = palette,
                onClick = { open(R.id.sitePermissionsFragment) },
            )
            EloraLinkRow(
                title = stringResource(R.string.preferences_private_browsing_options),
                icon = iconsR.drawable.mozac_ic_private_mode_24,
                palette = palette,
                onClick = { open(R.id.privateBrowsingFragment) },
            )
            EloraLinkRow(
                title = stringResource(R.string.preferences_delete_browsing_data),
                icon = iconsR.drawable.mozac_ic_delete_24,
                palette = palette,
                onClick = { open(R.id.deleteBrowsingDataFragment) },
            )
            EloraLinkRow(
                title = stringResource(R.string.elora_privacy_more),
                summary = stringResource(R.string.elora_privacy_more_summary),
                icon = iconsR.drawable.mozac_ic_shield_24,
                palette = palette,
                onClick = { open(R.id.settingsFragment, EloraSettingsSection.Privacy.id) },
            )
        }
    }

    @Composable
    private fun FinerCard(palette: EloraPalette) {
        EloraCard {
            listOf(
                    EloraAdvancedSection.JavaScript to R.string.elora_advanced_javascript_summary,
                    EloraAdvancedSection.Fingerprinting to R.string.elora_advanced_fingerprinting_summary,
                    EloraAdvancedSection.BrowserSecurity to R.string.elora_advanced_security_summary,
                )
                .forEach { (section, summary) ->
                    EloraLinkRow(
                        title = stringResource(section.title),
                        summary = stringResource(summary),
                        palette = palette,
                        onClick = { open(R.id.ironFoxSettingsFragment, section.id) },
                    )
                }
        }
    }

    /** A switch for uBlock Origin or, if the user removed it, a link to the add-ons page. */
    @Composable
    private fun UblockRow(palette: EloraPalette) {
        var addon by remember { mutableStateOf<Addon?>(null) }
        val addonManager = requireComponents.addonManager
        LaunchedEffect(Unit) {
            WebExtensionSupport.awaitInitialization()
            addon =
                WebExtensionSupport.installedExtensions[IFAddonUtils.UBLOCK_ORIGIN.id]?.let {
                    Addon.newFromWebExtension(it, addonManager.toInstalledState(it))
                }
        }
        val ublock = addon
        if (ublock == null) {
            EloraLinkRow(
                title = stringResource(R.string.elora_privacy_ublock),
                summary = stringResource(R.string.elora_privacy_ublock_missing),
                palette = palette,
                onClick = { open(R.id.addons_management_graph) },
            )
        } else {
            EloraSwitchRow(
                title = stringResource(R.string.elora_privacy_ublock),
                summary = stringResource(R.string.elora_privacy_ublock_summary),
                checked = ublock.isEnabled(),
                palette = palette,
                onChange = { enable ->
                    if (enable) {
                        addonManager.enableAddon(ublock, onSuccess = { addon = it })
                    } else {
                        addonManager.disableAddon(ublock, onSuccess = { addon = it })
                    }
                },
            )
        }
    }
}

@Composable
private fun LevelCards(
    current: EloraProtectionLevel?,
    palette: EloraPalette,
    onSelect: (EloraProtectionLevel) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.padding(horizontal = 14.dp).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (current == null) {
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.tertiaryContainer)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                LevelText(stringResource(R.string.elora_level_custom), 16, colors.onTertiaryContainer, FontWeight.SemiBold)
                LevelText(stringResource(R.string.elora_level_custom_summary), 12, colors.onTertiaryContainer)
            }
        }
        EloraProtectionLevel.entries.forEach { level ->
            val isSelected = level == current
            val shape = RoundedCornerShape(if (isSelected) 28.dp else 20.dp)
            Column(
                Modifier.fillMaxWidth()
                    .clip(shape)
                    .background(if (isSelected) palette.highlight else palette.card)
                    .border(2.dp, if (isSelected) palette.accent else Color.Transparent, shape)
                    .selectable(isSelected, role = Role.RadioButton, onClick = { if (!isSelected) onSelect(level) })
                    .animateContentSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LevelText(stringResource(level.title), 16, colors.onSurface, FontWeight.SemiBold)
                    if (level == EloraProtectionLevel.Balanced) DefaultTag(palette)
                }
                LevelText(stringResource(level.summary), 12, colors.onSurfaceVariant)
                AnimatedVisibility(visible = isSelected) {
                    LevelText(stringResource(level.details), 12, colors.onSurface, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun LevelText(
    text: String,
    size: Int,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight = (size + LINE_SPACE).sp,
        style = FirefoxTheme.typography.body2,
    )
}

private const val LINE_SPACE = 7

@Composable
private fun DefaultTag(palette: EloraPalette) {
    Text(
        text = stringResource(R.string.elora_level_default),
        modifier =
            Modifier.clip(RoundedCornerShape(8.dp)).background(palette.accent).padding(horizontal = 8.dp),
        color = palette.onAccent,
        fontSize = 11.sp,
        style = FirefoxTheme.typography.caption,
    )
}

/** Fast JavaScript and the language sites see are only read when the browser engine starts. */
@Composable
private fun RestartDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.elora_restart_title)) },
        text = { Text(stringResource(R.string.elora_restart_text)) },
        confirmButton = {
            TextButton(onClick = { exitProcess(0) }) { Text(stringResource(R.string.elora_restart_now)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.elora_restart_later)) }
        },
    )
}
