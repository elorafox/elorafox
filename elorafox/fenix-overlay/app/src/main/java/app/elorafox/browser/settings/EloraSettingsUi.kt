/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.theme.FirefoxTheme

private const val LIGHT_LUMINANCE = 0.5f

/** The light colors come from the design pictures; the dark, private and black ones follow the theme. */
internal class EloraPalette(
    val header: Color,
    val sheet: Color,
    val cardSheet: Color,
    val card: Color,
    val highlight: Color,
    val logoCircle: Color,
    val iconCircle: Color,
    val accent: Color,
    val onAccent: Color,
    val divider: Color,
)

@Composable
internal fun eloraPalette(): EloraPalette {
    val scheme = MaterialTheme.colorScheme
    if (scheme.surface.luminance() > LIGHT_LUMINANCE) {
        return EloraPalette(
            header = Color(0xFFE1ECFA),
            sheet = Color(0xFFFAFBFD),
            cardSheet = Color(0xFFF1F5FC),
            card = Color.White,
            highlight = Color(0xFFEAF2FD),
            logoCircle = Color(0xFFD3E4FC),
            iconCircle = Color(0xFFE6EFFC),
            accent = Color(0xFF1A5BD0),
            onAccent = Color.White,
            divider = Color(0xFFE0E3E8),
        )
    }
    fun tint(alpha: Float) = scheme.primaryContainer.copy(alpha = alpha).compositeOver(scheme.surface)
    return EloraPalette(
        header = tint(0.7f),
        sheet = scheme.surface,
        cardSheet = scheme.surface,
        card = scheme.surfaceContainer,
        highlight = tint(0.45f),
        logoCircle = scheme.primaryContainer,
        iconCircle = tint(0.65f),
        accent = scheme.primary,
        onAccent = scheme.onPrimary,
        divider = scheme.outlineVariant,
    )
}

/** Opens [destination] from the page [from]. A second tap while the first is still opening its page does nothing. */
internal fun Fragment.openEloraPage(@IdRes from: Int, @IdRes destination: Int, sectionId: String? = null) {
    val navController = findNavController()
    if (navController.currentDestination?.id != from) return
    navController.navigate(
        destination,
        sectionId?.let { Bundle().apply { putString(EloraSettingsSection.ARGUMENT, it) } },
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

/** ELORAFOX: a settings page: a colored header with the title, and a rounded sheet with the settings. */
@Composable
internal fun EloraPage(
    title: String,
    palette: EloraPalette,
    onBack: () -> Unit,
    sheet: Color = palette.cardSheet,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize()
            .background(palette.header)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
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
                text = title,
                modifier = Modifier.semantics { heading() },
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 22.sp,
                style = FirefoxTheme.typography.headline5,
            )
        }
        Column(
            Modifier.fillMaxSize()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(sheet)
                .verticalScroll(rememberScrollState())
        ) {
            content()
            Spacer(Modifier.height(16.dp))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

/** The title above a group of settings. */
@Composable
internal fun EloraSectionTitle(text: String, color: Color) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp).semantics { heading() },
        color = color,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        style = FirefoxTheme.typography.subtitle2,
    )
}

/** Rows that belong together: one rounded card, split by thin gaps. */
@Composable
internal fun EloraCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

/** Title and explanation of a setting. */
@Composable
internal fun EloraRowText(title: String, summary: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp,
            style = FirefoxTheme.typography.subtitle1,
        )
        if (summary != null) {
            Text(
                text = summary,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                style = FirefoxTheme.typography.body2,
            )
        }
    }
}

/** The colored circle with an icon at the start of a row. */
@Composable
internal fun EloraRowIcon(@DrawableRes icon: Int, circle: Color, tint: Color) {
    Box(Modifier.size(40.dp).background(circle, CircleShape), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp), tint = tint)
    }
}

/** A row that opens another page. */
@Composable
internal fun EloraLinkRow(
    title: String,
    palette: EloraPalette,
    onClick: () -> Unit,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(palette.card)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) EloraRowIcon(icon, palette.iconCircle, palette.accent)
        EloraRowText(title, summary, Modifier.weight(1f))
        Icon(
            painterResource(iconsR.drawable.mozac_ic_chevron_right_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A row with a switch. */
@Composable
internal fun EloraSwitchRow(
    title: String,
    checked: Boolean,
    palette: EloraPalette,
    onChange: (Boolean) -> Unit,
    summary: String? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(palette.card)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EloraRowText(title, summary, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A few choices next to each other in one pill, of which one is selected. */
@Composable
internal fun <T> EloraSegments(
    choices: List<Pair<T, String>>,
    selected: T?,
    palette: EloraPalette,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = palette.accent,
    onSelectedColor: Color = palette.onAccent,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(palette.iconCircle)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        choices.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                Modifier.weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) selectedColor else Color.Transparent)
                    .selectable(isSelected, role = Role.RadioButton, onClick = { onSelect(value) })
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (isSelected) onSelectedColor else MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    style = FirefoxTheme.typography.subtitle2,
                )
            }
        }
    }
}
