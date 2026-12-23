/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import app.elorafox.browser.EloraDarkPages
import app.elorafox.browser.theme.EloraAccents
import app.elorafox.browser.ui.EloraBehind
import app.elorafox.browser.withInsetsInsideWindowPadding
import mozilla.components.compose.base.theme.EloraAccent
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.HomeActivity
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.hideToolbar
import org.mozilla.fenix.ext.requireComponents
import org.mozilla.fenix.theme.FirefoxTheme
import org.mozilla.fenix.utils.Settings

/** ELORAFOX: Settings > Appearance, which also leads to the homepage settings. */
class EloraAppearanceFragment : Fragment() {

    override fun onResume() {
        super.onResume()
        hideToolbar()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        content {
            FirefoxTheme { Screen() }
        }.withInsetsInsideWindowPadding()

    private fun open(destination: Int) = openEloraPage(R.id.eloraAppearanceFragment, destination)

    @Composable
    private fun Screen() {
        val settings = requireComponents.settings
        val palette = eloraPalette()
        EloraPage(
            title = stringResource(R.string.elora_settings_appearance),
            palette = palette,
            onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() },
        ) {
            EloraSectionTitle(stringResource(R.string.preferences_theme), palette.accent)
            ThemeCard(settings, palette)

            EloraSectionTitle(stringResource(R.string.elora_accent), palette.accent)
            AccentCard(settings, palette) { EloraAccents.choose(requireActivity() as HomeActivity, it) }

            Spacer(Modifier.height(10.dp))
            BlurCard(settings, palette)

            EloraSectionTitle(stringResource(R.string.elora_toolbar_position), palette.accent)
            ToolbarPositionCard(settings, palette)

            EloraSectionTitle(stringResource(R.string.elora_toolbar_buttons), palette.accent)
            ToolbarButtonsCard(settings, palette)

            EloraSectionTitle(stringResource(R.string.elora_tab_bar), palette.accent)
            TabBarCard(settings, palette)

            EloraSectionTitle(stringResource(R.string.elora_settings_homepage), palette.accent)
            EloraCard {
                EloraLinkRow(
                    title = stringResource(R.string.elora_appearance_homepage),
                    summary = stringResource(R.string.elora_appearance_homepage_summary),
                    icon = iconsR.drawable.mozac_ic_home_24,
                    palette = palette,
                    onClick = { open(R.id.homeSettingsFragment) },
                )
                EloraLinkRow(
                    title = stringResource(R.string.elora_appearance_background),
                    summary = stringResource(R.string.elora_appearance_background_summary),
                    icon = iconsR.drawable.mozac_ic_image_24,
                    palette = palette,
                    onClick = { open(R.id.wallpaperSettingsFragment) },
                )
            }

            EloraSectionTitle(stringResource(R.string.elora_appearance_more), palette.accent)
            EloraCard {
                EloraLinkRow(
                    title = stringResource(R.string.elora_font_size),
                    summary = stringResource(R.string.elora_font_size_summary),
                    palette = palette,
                    onClick = { open(R.id.accessibilityFragment) },
                )
                EloraLinkRow(
                    title = stringResource(R.string.elora_appearance_gestures),
                    summary = stringResource(R.string.elora_appearance_gestures_summary),
                    palette = palette,
                    onClick = { open(R.id.customizationFragment) },
                )
            }
        }
    }

    @Composable
    private fun ThemeCard(settings: Settings, palette: EloraPalette) {
        var current by remember { mutableStateOf(Theme.current(settings)) }
        EloraCard {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(palette.card).padding(14.dp)) {
                EloraSegments(
                    choices = Theme.entries.map { it to stringResource(it.title) },
                    selected = current,
                    palette = palette,
                    onSelect = {
                        if (it != current) {
                            current = it
                            setTheme(it, isBlack = false)
                        }
                    },
                )
            }
            if (current == Theme.Dark && settings.enableOledTheme) {
                EloraSwitchRow(
                    title = stringResource(R.string.elora_theme_black),
                    summary = stringResource(R.string.elora_theme_black_summary),
                    checked = settings.shouldUseOledTheme,
                    palette = palette,
                    onChange = { setTheme(Theme.Dark, it) },
                )
            }
            if (current != Theme.Light) DarkPagesSwitch(settings, palette)
        }
    }

    @Composable
    private fun DarkPagesSwitch(settings: Settings, palette: EloraPalette) {
        val isInstalling = EloraDarkPages.isInstalling
        var isOn by remember(isInstalling) { mutableStateOf(settings.eloraDarkPages) }
        EloraSwitchRow(
            title = stringResource(R.string.elora_dark_pages),
            summary =
                stringResource(
                    if (isInstalling) R.string.elora_dark_pages_installing else R.string.elora_dark_pages_summary
                ),
            checked = isOn,
            palette = palette,
            onChange = {
                isOn = it
                EloraDarkPages.choose(requireActivity(), it)
            },
        )
    }

    /**
     * Saves the theme like Firefox's radio buttons do, then redraws the app and the open page if they will look
     * different. Without a visible change, such as from light to system on a light phone, nothing should flicker.
     */
    private fun setTheme(theme: Theme, isBlack: Boolean) {
        val settings = requireComponents.settings
        val wasBlack = settings.shouldUseOledTheme
        val wasDark = resources.configuration.isNight
        val isDark = theme == Theme.Dark || (theme == Theme.System && Resources.getSystem().configuration.isNight)
        settings.preferences.edit {
            putBoolean(getString(R.string.pref_key_follow_device_theme), theme == Theme.System)
            putBoolean(getString(R.string.pref_key_light_theme), theme == Theme.Light)
            putBoolean(getString(R.string.pref_key_dark_theme), theme == Theme.Dark && !isBlack)
            putBoolean(getString(R.string.pref_key_oled_theme), theme == Theme.Dark && isBlack)
            putBoolean(getString(R.string.pref_key_auto_battery_theme), false)
        }
        // This redraws the app by itself when it changes between light and dark
        AppCompatDelegate.setDefaultNightMode(theme.nightMode)
        if (isDark == wasDark) {
            if (isBlack != wasBlack) requireActivity().recreate()
            return
        }
        with(requireComponents.core) { engine.settings.preferredColorScheme = getPreferredColorScheme() }
        requireComponents.useCases.sessionUseCases.reload.invoke()
        EloraDarkPages.follow(requireContext().applicationContext, isDark, isUserWaiting = true)
    }

    private val Configuration.isNight
        get() = uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    private enum class Theme(@StringRes val title: Int, val nightMode: Int) {
        System(R.string.elora_theme_system, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
        Light(R.string.elora_theme_light, AppCompatDelegate.MODE_NIGHT_NO),
        Dark(R.string.elora_theme_dark, AppCompatDelegate.MODE_NIGHT_YES);

        companion object {
            fun current(settings: Settings) =
                when {
                    settings.shouldUseLightTheme -> Light
                    settings.shouldUseDarkTheme || settings.shouldUseOledTheme -> Dark
                    else -> System
                }
        }
    }
}

/** A dot for each accent color; the chosen one has a ring around it. Below them is the user's own color. */
@Composable
private fun AccentCard(settings: Settings, palette: EloraPalette, onChoose: (EloraAccent) -> Unit) {
    EloraCard {
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(palette.card)
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .selectableGroup(),
        ) {
            EloraAccent.entries.forEach { accent ->
                val isSelected = accent == EloraAccent.current
                val name = stringResource(accent.title)
                val ring by animateDpAsState(if (isSelected) 2.dp else 0.dp, label = "ring")
                val dot by
                    animateDpAsState(
                        if (isSelected) 32.dp else 38.dp,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "dot",
                    )
                Box(
                    Modifier.weight(1f) // seven of them have to fit on a narrow phone
                        .height(48.dp)
                        .clip(CircleShape)
                        .selectable(isSelected, role = Role.RadioButton, onClick = { onChoose(accent) })
                        .semantics { contentDescription = name },
                    contentAlignment = Alignment.Center,
                ) {
                    if (ring > 0.dp) Box(Modifier.size(44.dp).border(ring, accent.dot, CircleShape))
                    Box(Modifier.size(dot).background(accent.dot, CircleShape))
                }
            }
        }
        EloraOwnColor(settings, palette, onChoose)
    }
}

@get:StringRes
private val EloraAccent.title: Int
    get() =
        when (this) {
            EloraAccent.Purple -> R.string.elora_accent_purple
            EloraAccent.Blue -> R.string.elora_accent_blue
            EloraAccent.Green -> R.string.elora_accent_green
            EloraAccent.Orange -> R.string.elora_accent_orange
            EloraAccent.Pink -> R.string.elora_accent_pink
            EloraAccent.Beige -> R.string.elora_accent_beige
            EloraAccent.Gray -> R.string.elora_accent_gray
            else -> R.string.elora_accent_own
        }

@Composable
private fun ToolbarPositionCard(settings: Settings, palette: EloraPalette) {
    val context = LocalContext.current
    var isAtBottom by remember { mutableStateOf(settings.shouldUseBottomToolbar) }
    fun select(bottom: Boolean) {
        isAtBottom = bottom
        settings.shouldUseBottomToolbar = bottom
        settings.preferences.edit {
            putBoolean(context.getString(R.string.pref_key_toolbar_top), !bottom)
        }
    }
    EloraCard {
        Row(
            Modifier.fillMaxWidth().background(palette.card).padding(14.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PositionChoice(false, !isAtBottom, palette, onClick = { select(false) }, Modifier.weight(1f))
            PositionChoice(true, isAtBottom, palette, onClick = { select(true) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PositionChoice(
    isBottom: Boolean,
    isSelected: Boolean,
    palette: EloraPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (isSelected) palette.highlight else palette.cardSheet)
            .border(2.dp, if (isSelected) palette.accent else palette.divider, shape)
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PhonePicture(isBottom, palette)
        Row(verticalAlignment = Alignment.CenterVertically) {
            EloraRowText(
                title = stringResource(if (isBottom) R.string.elora_toolbar_bottom else R.string.elora_toolbar_top),
                summary =
                    stringResource(
                        if (isBottom) R.string.elora_toolbar_bottom_summary else R.string.elora_toolbar_top_summary
                    ),
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier.size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) palette.accent else palette.iconCircle),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        painterResource(iconsR.drawable.mozac_ic_checkmark_24),
                        contentDescription = null,
                        Modifier.size(16.dp),
                        tint = palette.onAccent,
                    )
                }
            }
        }
    }
}

/** A tiny browser window with its toolbar at the top or the bottom. */
@Composable
private fun PhonePicture(isBottom: Boolean, palette: EloraPalette) {
    Column(
        Modifier.fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, palette.divider, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        if (!isBottom) PictureToolbar(palette)
        Column(
            Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            listOf(0.6f, 1f, 0.85f, 0.95f).forEach { share ->
                Spacer(Modifier.fillMaxWidth(share).height(6.dp).clip(CircleShape).background(palette.divider))
            }
        }
        if (isBottom) PictureToolbar(palette)
    }
}

@Composable
private fun PictureToolbar(palette: EloraPalette) {
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(palette.logoCircle).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Spacer(Modifier.size(8.dp).clip(CircleShape).background(palette.accent))
        Spacer(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface))
        Spacer(Modifier.width(8.dp).height(8.dp).clip(CircleShape).background(palette.accent))
    }
}

@Composable
private fun ToolbarButtonsCard(settings: Settings, palette: EloraPalette) {
    EloraCard {
        ButtonSwitch(R.string.elora_toolbar_home, settings.eloraToolbarHome, palette) { settings.eloraToolbarHome = it }
        ButtonSwitch(R.string.elora_toolbar_back, settings.eloraToolbarBack, palette) { settings.eloraToolbarBack = it }
        ButtonSwitch(R.string.elora_toolbar_forward, settings.eloraToolbarForward, palette) {
            settings.eloraToolbarForward = it
        }
        ButtonSwitch(R.string.elora_toolbar_reload, settings.eloraToolbarReload, palette) {
            settings.eloraToolbarReload = it
        }
    }
}

@Composable
private fun BlurCard(settings: Settings, palette: EloraPalette) {
    var isBlurred by remember { mutableStateOf(settings.eloraBlur) }
    EloraCard {
        EloraSwitchRow(
            title = stringResource(R.string.elora_blur),
            summary = stringResource(R.string.elora_blur_summary),
            checked = isBlurred,
            palette = palette,
            onChange = {
                isBlurred = it
                settings.eloraBlur = it
                if (!it) EloraBehind.backdrop = null // it comes back with the next menu
            },
        )
    }
}

@Composable
private fun TabBarCard(settings: Settings, palette: EloraPalette) {
    var isShown by remember { mutableStateOf(settings.isTabStripEnabled) }
    EloraCard {
        EloraSwitchRow(
            title = stringResource(R.string.elora_tab_bar_show),
            summary = stringResource(R.string.elora_tab_bar_show_summary),
            checked = isShown,
            palette = palette,
            onChange = {
                isShown = it
                settings.isTabStripEnabled = it
            },
        )
    }
}

@Composable
private fun ButtonSwitch(@StringRes title: Int, isShown: Boolean, palette: EloraPalette, onChange: (Boolean) -> Unit) {
    var checked by remember { mutableStateOf(isShown) }
    EloraSwitchRow(
        title = stringResource(title),
        checked = checked,
        palette = palette,
        onChange = {
            checked = it
            onChange(it)
        },
    )
}
