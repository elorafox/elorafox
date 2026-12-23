/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import app.elorafox.browser.ui.EloraBehind
import app.elorafox.browser.ui.EloraPageGlass
import app.elorafox.browser.ui.eloraPageGlass
import mozilla.components.compose.base.theme.EloraAccent
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.theme.FirefoxTheme

private const val LIGHT_LUMINANCE = 0.5f
private val HEADER_HEIGHT = 72.dp

/** How strong the header's color is from the top of the screen to the header's lower edge. */
internal val HEADER_FADE = listOf(0.95f, 0.85f, 0.6f, 0f)

/** On glass, these are the shares of the theme's colors that lie over the blurred picture. */
internal const val GLASS_SHEET_ALPHA = 0.2f
internal const val GLASS_CARD_ALPHA_DARK = 0.07f
internal const val GLASS_CARD_ALPHA_LIGHT = 0.4f
private const val GLASS_LINE_ALPHA = 0.14f

/** The light colors belong to the chosen accent; the dark, private and black ones follow the theme. */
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
    val glass: EloraPageGlass? = null,
)

@Composable
internal fun eloraPalette(): EloraPalette {
    val scheme = MaterialTheme.colorScheme
    val isLight = scheme.surface.luminance() > LIGHT_LUMINANCE
    val backdrop = EloraBehind.backdrop
    if (backdrop != null) {
        val glass = remember(backdrop, scheme) { EloraPageGlass(backdrop, scheme.surface, scheme.onSurface) }
        val card = if (isLight) Color.White.copy(GLASS_CARD_ALPHA_LIGHT) else Color.White.copy(GLASS_CARD_ALPHA_DARK)
        return EloraPalette(
            header = glass.average,
            sheet = scheme.surface.copy(alpha = GLASS_SHEET_ALPHA),
            cardSheet = scheme.surface.copy(alpha = GLASS_SHEET_ALPHA),
            card = card,
            highlight = scheme.primaryContainer.copy(alpha = 0.4f),
            logoCircle = scheme.primaryContainer.copy(alpha = 0.7f),
            iconCircle = scheme.primaryContainer.copy(alpha = 0.5f),
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            divider = scheme.onSurface.copy(alpha = GLASS_LINE_ALPHA),
            glass = glass,
        )
    }
    if (isLight) {
        val page = EloraAccent.current.page
        return EloraPalette(
            header = page.header,
            sheet = page.sheet,
            cardSheet = page.cardSheet,
            card = Color.White,
            highlight = page.highlight,
            logoCircle = page.logoCircle,
            iconCircle = page.iconCircle,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            divider = page.divider,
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
                enter = R.anim.elora_page_in
                exit = R.anim.elora_page_out
                popEnter = R.anim.slide_in_left
                popExit = R.anim.slide_out_right
            }
        },
    )
}

/**
 * ELORAFOX: a settings page: a colored header with the title, and a rounded sheet with the settings.
 *
 * The header slides away with the page and comes back as soon as the page is scrolled up. A soft fade in the header's
 * color stays behind the status bar.
 */
@Composable
internal fun EloraPage(
    title: String,
    palette: EloraPalette,
    onBack: () -> Unit,
    sheet: Color = palette.cardSheet,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val statusBar = WindowInsets.safeDrawing.getTop(density)
    val headerHeight = with(density) { HEADER_HEIGHT.toPx() }
    val scroll = rememberScrollState()
    var headerOffset by remember { mutableFloatStateOf(0f) }
    val slideHeader = remember(statusBar, headerHeight) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val moved = headerOffset + consumed.y + available.y.coerceAtLeast(0f)
                headerOffset = moved.coerceIn(-(headerHeight + statusBar), 0f)
                return Offset.Zero
            }
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .then(palette.glass?.let { Modifier.eloraPageGlass(it) } ?: Modifier.background(palette.header))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .nestedScroll(slideHeader)
    ) {
        val top = HEADER_HEIGHT + with(density) { statusBar.toDp() }
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Spacer(Modifier.height(top))
            Column(
                Modifier.fillMaxWidth()
                    .heightIn(min = this@BoxWithConstraints.maxHeight - top)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(sheet)
            ) {
                content()
                Spacer(Modifier.height(16.dp))
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }

        // The fade stops at the status bar; it is only needed once something is scrolled under it
        Box(
            Modifier.fillMaxWidth()
                .height(top)
                .graphicsLayer {
                    translationY = headerOffset.coerceAtLeast(-headerHeight)
                    alpha = (scroll.value / headerHeight).coerceIn(0f, 1f)
                }
                .background(Brush.verticalGradient(HEADER_FADE.map { palette.header.copy(alpha = it) }))
        )
        Row(
            Modifier.fillMaxWidth()
                .graphicsLayer { translationY = headerOffset }
                .padding(top = top - HEADER_HEIGHT)
                .height(HEADER_HEIGHT)
                .padding(start = 8.dp, end = 16.dp),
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

/** Springs for things that move and for things that only fade or change color, as in Material 3 Expressive. */
internal fun <T> eloraMoveSpring() = spring<T>(dampingRatio = 0.8f, stiffness = 380f)

internal fun <T> eloraFadeSpring() = spring<T>(stiffness = 1600f)

/** A few choices next to each other in one pill. The selected one has a smaller pill behind it, which glides over. */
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
    val index = choices.indexOfFirst { it.first == selected }
    val position = animateFloatAsState(index.coerceAtLeast(0).toFloat(), eloraMoveSpring(), label = "position")
    val pillColor =
        animateColorAsState(if (index < 0) Color.Transparent else selectedColor, eloraFadeSpring(), label = "pill")
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(palette.iconCircle)
            .padding(4.dp)
            .drawBehind {
                val gap = 4.dp.toPx()
                val width = (size.width + gap) / choices.size - gap
                val start = position.value * (width + gap)
                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - width - start else start
                drawRoundRect(
                    color = pillColor.value,
                    topLeft = Offset(left, 0f),
                    size = Size(width, size.height),
                    cornerRadius = CornerRadius(size.height / 2),
                )
            }
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        choices.forEach { (value, label) ->
            val isSelected = value == selected
            val textColor by
                animateColorAsState(
                    if (isSelected) onSelectedColor else MaterialTheme.colorScheme.onSurface,
                    eloraFadeSpring(),
                    label = "text",
                )
            Box(
                Modifier.weight(1f)
                    .clip(CircleShape)
                    .selectable(isSelected, role = Role.RadioButton, onClick = { onSelect(value) })
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    style = FirefoxTheme.typography.subtitle2,
                )
            }
        }
    }
}
