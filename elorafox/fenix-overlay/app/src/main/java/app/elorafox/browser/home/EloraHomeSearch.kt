/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import mozilla.components.compose.browser.toolbar.BrowserEditToolbar
import mozilla.components.compose.browser.toolbar.store.BrowserEditToolbarAction.SearchQueryUpdated
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarAction.CommitUrl
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarStore
import mozilla.components.lib.state.ext.observeAsComposableState
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.home.ui.Logo
import org.mozilla.fenix.home.ui.SearchBar
import org.mozilla.fenix.home.ui.WORDMARK_SIZE
import org.mozilla.fenix.home.ui.Wordmark
import org.mozilla.fenix.home.ui.horizontalMargin
import org.mozilla.fenix.home.ui.logoHeight
import org.mozilla.fenix.theme.FirefoxTheme
import org.mozilla.fenix.wallpapers.WallpaperTheme

private const val MOVE_MS = 250

/** Enough of the panel's own color over the lake to read the suggestions on it. */
private const val PANEL_COVER = 0.42f
private const val PANEL_CORNER_DP = 24
private const val PANEL_MAX_WIDTH_DP = 600

/** While typing, a high screen has room for a small fox, a low one not even for the name. */
private const val HIGH_SCREEN_DP = 760
private const val LOW_SCREEN_DP = 480
private const val TYPING_LOGO_DP = 88
private const val TYPING_GAP_DP = 20

private const val BOX_HEIGHT_DP = 56
private const val TOOLBAR_HEIGHT_DP = 64
private const val TOOLBAR_OUTSET_DP = 4

/** ELORAFOX: whether the suggestions are on an [EloraSearchPanel], which is their background. */
val LocalEloraSearchPanel = compositionLocalOf { false }

/**
 * ELORAFOX: the homepage. While searching, its search box becomes a text field right where it is, and the
 * suggestions take the place of what is below it. The fox gets smaller to make room for them.
 *
 * @param toolbarStore Has the text and the buttons of the search box, as if it were the toolbar.
 * @param onDismiss Invoked when tapping next to the box and the suggestions.
 */
@Composable
fun EloraHomeSearch(
    toolbarStore: BrowserToolbarStore,
    isSearching: Boolean,
    isPrivate: Boolean,
    onDismiss: () -> Unit,
    suggestions: @Composable () -> Unit,
    homepage: @Composable () -> Unit,
) {
    val typing by animateFloatAsState(if (isSearching) 1f else 0f, tween(MOVE_MS), label = "search")
    if (!isSearching && typing == 0f) {
        homepage()
        suggestions() // Shows nothing, but is ready
        return
    }

    Column(Modifier.fillMaxSize().dismissOnTap(onDismiss), horizontalAlignment = Alignment.CenterHorizontally) {
        // The same places as in Homepage and HomepageHeader, to begin with
        Spacer(Modifier.height(FirefoxTheme.layout.space.static100))
        if (isPrivate) {
            Image(
                painter = painterResource(iconsR.drawable.mozac_ic_private_mode_circle_fill_72),
                contentDescription = null,
                modifier = Modifier.padding(vertical = FirefoxTheme.layout.space.static50).size(40.dp),
            )
            Spacer(Modifier.height(lerp(FirefoxTheme.layout.space.static400, TYPING_GAP_DP.dp, typing)))
        } else {
            Header(typing)
            Spacer(Modifier.height(lerp(FirefoxTheme.layout.space.static500, TYPING_GAP_DP.dp, typing)))
        }

        val boxModifier = Modifier.padding(horizontal = horizontalMargin)
        val isEditing = toolbarStore.observeAsComposableState { it.isEditMode() }.value
        if (isSearching && isEditing) {
            SearchField(toolbarStore, boxModifier)
        } else {
            SearchBar(boxModifier, onClick = {})
        }
        EloraSearchPanel(isActive = true, onDismiss, Modifier.weight(1f), content = suggestions)
    }
}

/** The fox and the name. [typing] goes from 0, as on the homepage, to 1. */
@Composable
private fun Header(typing: Float) {
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val fullLogo = logoHeight()
    val typingLogo = if (screenHeight >= HIGH_SCREEN_DP) TYPING_LOGO_DP.dp else 0.dp
    val logo = lerp(fullLogo, typingLogo, typing)
    if (logo > 0.dp) {
        Box(Modifier.alpha(if (typingLogo > 0.dp) 1f else 1f - typing)) { Logo(logo) }
    }
    val name = if (screenHeight < LOW_SCREEN_DP) 1f - typing else 1f
    Box(Modifier.height(WORDMARK_SIZE.height * name).alpha(name).clipToBounds()) {
        Wordmark(WallpaperTheme.onWallpaper)
    }
}

/** Firefox's own text field for addresses and searches, made to look like the homepage's search box. */
@Composable
private fun SearchField(store: BrowserToolbarStore, modifier: Modifier) {
    val state by store.observeAsComposableState { it.editState }
    val colors = eloraDuskScheme()
    Box(
        modifier
            .width(FirefoxTheme.layout.size.containerMaxWidth)
            .height(BOX_HEIGHT_DP.dp)
            .eloraGlass(MaterialTheme.shapes.extraLarge, colors.surfaceBright)
    ) {
        MaterialTheme(
            colorScheme = colors.copy(surface = Color.Transparent, surfaceContainerHighest = Color.Transparent)
        ) {
            Box(Modifier.outset(TOOLBAR_OUTSET_DP.dp, TOOLBAR_HEIGHT_DP.dp)) {
                BrowserEditToolbar(
                    query = state.query.current,
                    hint = stringResource(state.hint),
                    suggestion = state.suggestion,
                    isQueryPrefilled = state.isQueryPrefilled,
                    usePrivateModeQueries = state.isQueryPrivate,
                    showDivider = false,
                    editActionsStart = state.editActionsStart,
                    editActionsEnd = state.editActionsEnd,
                    onUrlEdit = { store.dispatch(SearchQueryUpdated(it)) },
                    onUrlCommitted = { store.dispatch(CommitUrl(it)) },
                    onInteraction = { store.dispatch(it) },
                )
            }
        }
    }
}

/**
 * ELORAFOX: a panel of frosted glass for the search suggestions, only as high as they are.
 *
 * @param isActive Whether there is a search. Otherwise [content] is on its own.
 * @param onDismiss Invoked when tapping next to the panel.
 */
@Composable
fun EloraSearchPanel(
    isActive: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopCenter,
    content: @Composable () -> Unit,
) {
    if (!isActive) {
        content()
        return
    }
    FirefoxTheme { // Inside the homepage's toolbar, the colors are transparent
        CompositionLocalProvider(LocalEloraSearchPanel provides true) {
            Box(
                modifier.fillMaxSize().dismissOnTap(onDismiss).padding(12.dp),
                contentAlignment = alignment,
            ) {
                Column(
                    Modifier.widthIn(max = PANEL_MAX_WIDTH_DP.dp)
                        // Without suggestions there is nothing but a line
                        .drawWithContent { if (size.height > PANEL_CORNER_DP.dp.toPx()) drawContent() }
                        .eloraGlass(
                            RoundedCornerShape(PANEL_CORNER_DP.dp),
                            MaterialTheme.colorScheme.surface,
                            PANEL_COVER,
                        )
                ) {
                    MaterialTheme(colorScheme = eloraDuskScheme(), content = content)
                }
            }
        }
    }
}

@Composable
private fun Modifier.dismissOnTap(onDismiss: () -> Unit): Modifier {
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    return pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
}

/** ELORAFOX: ends the search as soon as something here is touched, which still gets the touch. */
@Composable
fun Modifier.eloraEndSearchOnTouch(isSearching: () -> Boolean, onEnd: () -> Unit): Modifier {
    val currentIsSearching by rememberUpdatedState(isSearching)
    val currentOnEnd by rememberUpdatedState(onEnd)
    return pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (currentIsSearching()) currentOnEnd()
        }
    }
}

/** Makes the content [height] high and [sides] wider on both sides than the place it has, and centers it there. */
private fun Modifier.outset(sides: Dp, height: Dp) = layout { measurable, constraints ->
    val content =
        measurable.measure(
            constraints.copy(
                minWidth = constraints.maxWidth + 2 * sides.roundToPx(),
                maxWidth = constraints.maxWidth + 2 * sides.roundToPx(),
                minHeight = height.roundToPx(),
                maxHeight = height.roundToPx(),
            )
        )
    layout(constraints.maxWidth, constraints.maxHeight) {
        content.place((constraints.maxWidth - content.width) / 2, (constraints.maxHeight - content.height) / 2)
    }
}
