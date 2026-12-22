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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.hideToolbar
import org.mozilla.fenix.theme.FirefoxTheme

/** ELORAFOX: the main settings screen. Every row opens a page with the settings of that kind. */
class EloraSettingsFragment : Fragment() {

    override fun onResume() {
        super.onResume()
        hideToolbar()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        content {
            FirefoxTheme {
                EloraSettingsScreen(
                    onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() },
                    onOpen = ::open,
                )
            }
        }

    private fun open(item: EloraSettingsItem) {
        val navController = findNavController()
        // Ignore a second tap while the first one is still opening its page
        if (navController.currentDestination?.id != R.id.eloraSettingsFragment) return
        navController.navigate(
            item.destination,
            item.section?.let { Bundle().apply { putString(EloraSettingsSection.ARGUMENT, it.id) } },
            navOptions {
                anim {
                    enter = R.anim.slide_in_right
                    exit = R.anim.slide_out_left
                    popEnter = R.anim.slide_in_left
                    popExit = R.anim.slide_out_right
                }
            },
        )
    }
}

/** The rows of the main settings screen, from top to bottom. */
internal enum class EloraSettingsItem(
    @StringRes val title: Int,
    @StringRes val summary: Int,
    @DrawableRes val icon: Int,
    @IdRes val destination: Int,
    val section: EloraSettingsSection? = null,
) {
    Homepage(
        R.string.elora_settings_homepage,
        R.string.elora_settings_homepage_summary,
        iconsR.drawable.mozac_ic_home_24,
        R.id.homeSettingsFragment,
    ),
    General(
        R.string.elora_settings_general,
        R.string.elora_settings_general_summary,
        iconsR.drawable.mozac_ic_settings_24,
        R.id.settingsFragment,
        EloraSettingsSection.General,
    ),
    Appearance(
        R.string.elora_settings_appearance,
        R.string.elora_settings_appearance_summary,
        R.drawable.elora_ic_palette_24,
        R.id.customizationFragment,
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
        R.id.settingsFragment,
        EloraSettingsSection.Privacy,
    ),
    About(
        R.string.elora_settings_about,
        R.string.elora_settings_about_summary,
        iconsR.drawable.mozac_ic_information_24,
        R.id.aboutFragment,
    ),
}

/** The light colors come from the design picture; the dark, private and black ones follow the theme. */
private class Palette(
    val header: Color,
    val sheet: Color,
    val card: Color,
    val logoCircle: Color,
    val iconCircle: Color,
    val accent: Color,
    val divider: Color,
)

@Composable
private fun palette(): Palette {
    val scheme = MaterialTheme.colorScheme
    if (scheme.surface.luminance() > 0.5f) {
        return Palette(
            header = Color(0xFFE1ECFA),
            sheet = Color(0xFFFAFBFD),
            card = Color(0xFFEAF2FD),
            logoCircle = Color(0xFFD3E4FC),
            iconCircle = Color(0xFFE6EFFC),
            accent = Color(0xFF1A5BD0),
            divider = Color(0xFFE0E3E8),
        )
    }
    fun tint(alpha: Float) = scheme.primaryContainer.copy(alpha = alpha).compositeOver(scheme.surface)
    return Palette(
        header = tint(0.7f),
        sheet = scheme.surface,
        card = tint(0.45f),
        logoCircle = scheme.primaryContainer,
        iconCircle = tint(0.65f),
        accent = scheme.primary,
        divider = scheme.outlineVariant,
    )
}

@Composable
internal fun EloraSettingsScreen(onBack: () -> Unit, onOpen: (EloraSettingsItem) -> Unit) {
    val palette = palette()
    Column(
        Modifier.fillMaxSize()
            .background(palette.header)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
        Header(palette, onBack)
        Column(
            Modifier.fillMaxSize()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(palette.sheet)
                .verticalScroll(rememberScrollState())
        ) {
            BrandCard(palette)
            Text(
                text = stringResource(R.string.elora_settings_label),
                modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
                color = palette.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                style = FirefoxTheme.typography.subtitle2,
            )
            EloraSettingsItem.entries.forEach { item ->
                SettingsRow(item, palette, onClick = { onOpen(item) })
                if (item != EloraSettingsItem.About) {
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = palette.divider)
                }
            }
            Spacer(Modifier.height(16.dp))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun Header(palette: Palette, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(start = 8.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painterResource(iconsR.drawable.mozac_ic_back_24),
                contentDescription = stringResource(androidx.appcompat.R.string.abc_action_bar_up_description),
                tint = palette.accent,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.settings_title),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 22.sp,
            style = FirefoxTheme.typography.headline5,
        )
    }
}

@Composable
private fun BrandCard(palette: Palette) {
    Row(
        Modifier.padding(start = 17.dp, end = 17.dp, top = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(Modifier.size(66.dp).background(palette.logoCircle, CircleShape), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.elora_logo), contentDescription = null, Modifier.size(46.dp))
        }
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
private fun SettingsRow(item: EloraSettingsItem, palette: Palette, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp).background(palette.iconCircle, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(item.icon), contentDescription = null, Modifier.size(25.dp), tint = palette.accent)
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
                text = stringResource(item.summary),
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
    FirefoxTheme { EloraSettingsScreen(onBack = {}, onOpen = {}) }
}
