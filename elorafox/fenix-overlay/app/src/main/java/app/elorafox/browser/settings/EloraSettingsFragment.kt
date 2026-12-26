/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import androidx.navigation.fragment.findNavController
import app.elorafox.browser.EloraUblock
import app.elorafox.browser.ui.eloraFoxFilter
import app.elorafox.browser.withInsetsInsideWindowPadding
import mozilla.components.ui.icons.R as iconsR
import org.ironfoxoss.ironfox.utils.IFAddonUtils
import org.mozilla.fenix.R
import org.mozilla.fenix.addons.AddonInternalSettingsFragmentArgs
import org.mozilla.fenix.ext.hideToolbar
import org.mozilla.fenix.ext.requireComponents
import org.mozilla.fenix.theme.FirefoxTheme

/**
 * ELORAFOX: the main settings screen. Every row opens a page with the settings of that kind. Basic mode shows what most
 * people need; Advanced mode shows the pages with IronFox's own settings instead.
 */
class EloraSettingsFragment : Fragment() {

    override fun onResume() {
        super.onResume()
        hideToolbar()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        content {
            val settings = requireComponents.settings
            var isAdvanced by remember { mutableStateOf(settings.eloraAdvancedMode) }
            FirefoxTheme {
                EloraSettingsScreen(
                    isAdvanced = isAdvanced,
                    protection = stringResource(EloraProtectionLevel.titleOfCurrent(requireContext())),
                    onModeChange = {
                        isAdvanced = it
                        settings.eloraAdvancedMode = it
                    },
                    onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() },
                    onOpen = {
                        if (it == EloraSettingsItem.Filters) {
                            openFilterLists()
                        } else {
                            openEloraPage(R.id.eloraSettingsFragment, it.destination, it.sectionId)
                        }
                    },
                )
            }
        }.withInsetsInsideWindowPadding()

    /** Opens uBlock Origin's own page with the filter lists or, if it isn't there or is off, the add-ons page. */
    private fun openFilterLists() {
        val page = EloraUblock.listsPage()
        if (page == null) {
            openEloraPage(R.id.eloraSettingsFragment, R.id.addons_management_graph)
            return
        }
        val navController = findNavController()
        if (navController.currentDestination?.id != R.id.eloraSettingsFragment) return
        val title = getString(R.string.elora_advanced_filters)
        val arguments = AddonInternalSettingsFragmentArgs(page, title, IFAddonUtils.UBLOCK_ORIGIN.id)
        navController.navigate(R.id.addonInternalSettingsFragment, arguments.toBundle())
    }
}

private const val SLIDE_SHARE = 8 // of the width

/** The rows of the main settings screen, from top to bottom. Each one is in Basic or in Advanced mode, never in both. */
internal enum class EloraSettingsItem(
    @StringRes val title: Int,
    @StringRes val summary: Int,
    @DrawableRes val icon: Int,
    @IdRes val destination: Int,
    val sectionId: String? = null,
    val isAdvanced: Boolean = false,
) {
    Appearance(
        R.string.elora_settings_appearance,
        R.string.elora_settings_appearance_summary,
        R.drawable.elora_ic_palette_24,
        R.id.eloraAppearanceFragment,
    ),
    General(
        R.string.elora_settings_general,
        R.string.elora_settings_general_summary,
        iconsR.drawable.mozac_ic_settings_24,
        R.id.settingsFragment,
        EloraSettingsSection.General.id,
    ),
    Search(
        R.string.elora_settings_search,
        R.string.elora_settings_search_summary,
        iconsR.drawable.mozac_ic_search_24,
        R.id.search_engine_graph,
    ),
    Privacy(
        R.string.elora_settings_privacy,
        R.string.elora_settings_privacy_summary,
        iconsR.drawable.mozac_ic_shield_24,
        R.id.eloraPrivacyFragment,
    ),
    BrowserSecurity(
        R.string.elora_advanced_security,
        R.string.elora_advanced_security_summary,
        iconsR.drawable.mozac_ic_lock_24,
        R.id.ironFoxSettingsFragment,
        EloraAdvancedSection.BrowserSecurity.id,
        isAdvanced = true,
    ),
    Data(
        R.string.elora_settings_data,
        R.string.elora_settings_data_summary,
        iconsR.drawable.mozac_ic_storage_24,
        R.id.ironFoxSettingsFragment,
        EloraAdvancedSection.Data.id,
        isAdvanced = true,
    ),
    SitePermissions(
        R.string.elora_settings_sites,
        R.string.elora_settings_sites_summary,
        iconsR.drawable.mozac_ic_permission_24,
        R.id.ironFoxSettingsFragment,
        EloraAdvancedSection.SitePermissions.id,
        isAdvanced = true,
    ),
    Network(
        R.string.elora_settings_network,
        R.string.elora_settings_network_summary,
        iconsR.drawable.mozac_ic_globe_24,
        R.id.ironFoxSettingsFragment,
        EloraAdvancedSection.Network.id,
        isAdvanced = true,
    ),
    JavaScript(
        R.string.elora_advanced_javascript,
        R.string.elora_advanced_javascript_summary,
        R.drawable.elora_ic_code_24,
        R.id.ironFoxSettingsFragment,
        EloraAdvancedSection.JavaScript.id,
        isAdvanced = true,
    ),
    Fingerprinting(
        R.string.elora_advanced_fingerprinting,
        R.string.elora_advanced_fingerprinting_summary,
        iconsR.drawable.mozac_ic_fingerprinter_24,
        R.id.ironFoxSettingsFragment,
        EloraAdvancedSection.Fingerprinting.id,
        isAdvanced = true,
    ),
    Filters(
        R.string.elora_advanced_filters,
        R.string.elora_advanced_filters_summary,
        iconsR.drawable.mozac_ic_shield_checkmark_24,
        R.id.addonInternalSettingsFragment,
        isAdvanced = true,
    ),
    Developer(
        R.string.elora_settings_developer,
        R.string.elora_settings_developer_summary,
        iconsR.drawable.mozac_ic_tool_24,
        R.id.settingsFragment,
        EloraSettingsSection.Developer.id,
        isAdvanced = true,
    ),
    Updates(
        R.string.updater_title,
        R.string.elora_settings_updates_summary,
        iconsR.drawable.mozac_ic_update_circle_24,
        R.id.ironFoxSettingsFragment,
        EloraAdvancedSection.Updates.id,
    ),
    About(
        R.string.elora_settings_about,
        R.string.elora_settings_about_summary,
        iconsR.drawable.mozac_ic_information_24,
        R.id.aboutFragment,
    ),
}

@Composable
internal fun EloraSettingsScreen(
    isAdvanced: Boolean,
    protection: String,
    onModeChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpen: (EloraSettingsItem) -> Unit,
) {
    val palette = eloraPalette()
    val scheme = MaterialTheme.colorScheme
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    EloraPage(stringResource(R.string.settings_title), palette, onBack, sheet = palette.sheet) {
        BrandCard(palette)
        EloraSegments(
            choices =
                listOf(
                    false to stringResource(R.string.elora_mode_basic),
                    true to stringResource(R.string.elora_mode_advanced),
                ),
            selected = isAdvanced,
            palette = palette,
            onSelect = onModeChange,
            modifier = Modifier.padding(start = 17.dp, end = 17.dp, top = 14.dp),
            selectedColor = if (isAdvanced) scheme.tertiary else palette.accent,
            onSelectedColor = if (isAdvanced) scheme.onTertiary else palette.onAccent,
        )
        AnimatedContent(
            targetState = isAdvanced,
            transitionSpec = { modeChange(isForward = targetState != isRtl) },
            label = "mode",
        ) { showsAdvanced ->
            Mode(showsAdvanced, palette, protection, onOpen)
        }
    }
}

/** The new list slides in a little from the side of its button while the old one leaves on the other side. */
private fun AnimatedContentTransitionScope<Boolean>.modeChange(isForward: Boolean): ContentTransform {
    val direction = if (isForward) 1 else -1
    val enter = slideInHorizontally(eloraMoveSpring()) { direction * it / SLIDE_SHARE } + fadeIn(eloraFadeSpring())
    val exit = slideOutHorizontally(eloraMoveSpring()) { -direction * it / SLIDE_SHARE } + fadeOut(eloraFadeSpring())
    return enter togetherWith exit using SizeTransform(clip = false) { _, _ -> eloraMoveSpring() }
}

/** What Basic or Advanced mode shows below the two buttons. */
@Composable
private fun Mode(
    isAdvanced: Boolean,
    palette: EloraPalette,
    protection: String,
    onOpen: (EloraSettingsItem) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Text(
            text =
                stringResource(
                    if (isAdvanced) R.string.elora_mode_advanced_summary else R.string.elora_mode_basic_summary
                ),
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp),
            color = scheme.onSurfaceVariant,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            style = FirefoxTheme.typography.body2,
        )

        EloraSectionTitle(
            stringResource(if (isAdvanced) R.string.elora_mode_advanced else R.string.settings_title),
            if (isAdvanced) scheme.tertiary else palette.accent,
        )
        Rows(
            items = EloraSettingsItem.entries.filter { it.isAdvanced == isAdvanced },
            palette = palette,
            circle = if (isAdvanced) scheme.tertiaryContainer else palette.iconCircle,
            tint = if (isAdvanced) scheme.onTertiaryContainer else palette.accent,
            privacySummary = stringResource(R.string.elora_settings_privacy_level, protection),
            onOpen = onOpen,
        )
    }
}

@Composable
private fun BrandCard(palette: EloraPalette) {
    Row(
        Modifier.padding(start = 17.dp, end = 17.dp, top = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.highlight)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Image(
            painterResource(R.drawable.elora_logo),
            contentDescription = null,
            Modifier.size(66.dp),
            colorFilter = eloraFoxFilter(),
        )
        Column {
            Text(
                text = stringResource(R.string.elora_settings_brand),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                style = FirefoxTheme.typography.headline6,
            )
            Text(
                text = stringResource(R.string.elora_settings_tagline),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                style = FirefoxTheme.typography.body2,
            )
        }
    }
}

@Composable
private fun Rows(
    items: List<EloraSettingsItem>,
    palette: EloraPalette,
    circle: Color,
    tint: Color,
    privacySummary: String,
    onOpen: (EloraSettingsItem) -> Unit,
) {
    items.forEachIndexed { index, item ->
        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = palette.divider)
        val summary = if (item == EloraSettingsItem.Privacy) privacySummary else stringResource(item.summary)
        SettingsRow(item, summary, circle, tint, onClick = { onOpen(item) })
    }
}

@Composable
private fun SettingsRow(item: EloraSettingsItem, summary: String, circle: Color, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp).background(circle, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(item.icon), contentDescription = null, Modifier.size(25.dp), tint = tint)
        }
        Column(Modifier.weight(1f).padding(start = 18.dp, end = 8.dp)) {
            Text(
                text = stringResource(item.title),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                style = FirefoxTheme.typography.subtitle1,
            )
            Text(
                text = summary,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                style = FirefoxTheme.typography.body2,
            )
        }
        if (item != EloraSettingsItem.About) {
            Icon(
                painterResource(iconsR.drawable.mozac_ic_chevron_right_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun EloraSettingsScreenPreview() {
    FirefoxTheme {
        EloraSettingsScreen(
            isAdvanced = true,
            protection = stringResource(R.string.elora_level_balanced),
            onModeChange = {},
            onBack = {},
            onOpen = {},
        )
    }
}
