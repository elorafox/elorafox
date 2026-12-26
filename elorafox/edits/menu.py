"""ELORAFOX: the three-dots menu is a frosted panel on the right instead of a sheet from the bottom.

The panel itself is app/elorafox/browser/menu/EloraMenu.kt in the Fenix overlay.
"""
from paths import COMPOSE_MENU, FENIX

MENU_FRAGMENT = FENIX + "components/menu/MenuFragment.kt"
CONFIGURATION = FENIX + "components/menu/configuration/"


EDITS = {
    MENU_FRAGMENT: [
        ("""import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import androidx.activity.compose.BackHandler
""", """import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
"""),
        ("""import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
""", """import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
"""),
        ("""import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat.Type.systemBars
import androidx.fragment.compose.content
""", """import androidx.compose.ui.platform.testTag
import androidx.core.view.ViewCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.compose.content
"""),
        ("""import com.google.android.material.R as materialR
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlin.getValue
""", """import app.elorafox.browser.menu.EloraMenuDialog
import app.elorafox.browser.menu.EloraMenuPanel
import kotlin.getValue
"""),
        ("""import mozilla.components.support.ktx.android.util.dpToPx
import mozilla.components.support.utils.ext.getWindowInsets
import mozilla.components.support.utils.ext.isLandscape
import mozilla.components.support.utils.ext.pixelSizeFor
import mozilla.components.support.utils.ext.top
import mozilla.telemetry.glean.private.NoExtras
""", """import mozilla.telemetry.glean.private.NoExtras
"""),
        ("""import org.mozilla.fenix.components.menu.compose.MenuDialogBottomSheet
import org.mozilla.fenix.components.menu.compose.MenuHandleState
import org.mozilla.fenix.components.menu.configuration.BrowserMenuConfiguration
""", """import org.mozilla.fenix.components.menu.configuration.BrowserMenuConfiguration
"""),
        ("""private const val EXPANDED_OFFSET = 56
private const val HIDING_FRICTION = 0.9f
private const val MENU_ANIMATION_DURATION = 300L
private const val MENU_ANIMATION_START_OFFSET_RATIO = 0.2f
private const val PRIVATE_HOME_MENU_BACKGROUND_ALPHA = 100

/** A bottom sheet fragment hosting the customizable menu. */
class MenuFragment : BottomSheetDialogFragment() {
""", """/** A fragment hosting the customizable menu. ELORAFOX: a panel at the toolbar's end, not a bottom sheet. */
class MenuFragment : DialogFragment() {
"""),
        ("""    private val snackbarHostState = SnackbarHostState()
    private var bottomSheetBehavior: BottomSheetBehavior<View>? = null
""", """    private val snackbarHostState = SnackbarHostState()
"""),
        ("""        return MenuBottomSheetDialog(requireContext(), theme).apply {
            setOnShowListener { setupBottomSheet(this) }
        }
    }

    private fun setupBottomSheet(dialog: BottomSheetDialog) {
        val safeActivity = activity ?: return
        val isPrivate = safeActivity.components.appStore.state.mode.isPrivate

        if (isPrivate && args.accessPoint == MenuAccessPoint.Home) {
            dialog.window?.setBackgroundDrawable(
                Color.BLACK.toDrawable().mutate().apply {
                    alpha = PRIVATE_HOME_MENU_BACKGROUND_ALPHA
                }
            )
        }

        val bottomSheet = dialog.findViewById<View?>(materialR.id.design_bottom_sheet) ?: return

        ViewCompat.setOnApplyWindowInsetsListener(bottomSheet) { view, insets ->
            val systemBarInsets = insets.getInsets(systemBars())
            view.setPadding(0, systemBarInsets.top, 0, systemBarInsets.bottom)
            insets
        }
        bottomSheet.setBackgroundResource(R.drawable.bottom_sheet_with_top_rounded_corners)

        // https://bugzilla.mozilla.org/show_bug.cgi?id=1982004
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            bottomSheet.translationY = bottomSheet.height * MENU_ANIMATION_START_OFFSET_RATIO
            bottomSheet
                .animate()
                .translationY(0f)
                .setInterpolator(OvershootInterpolator())
                .setDuration(MENU_ANIMATION_DURATION)
                .start()
        }

        bottomSheetBehavior =
            BottomSheetBehavior.from(bottomSheet).apply {
                maxWidth = calculateMenuSheetWidth()
                peekHeight = resources.displayMetrics.heightPixels
                maxHeight = calculateMenuSheetHeight()
                skipCollapsed = true
                state = BottomSheetBehavior.STATE_EXPANDED
                hideFriction = HIDING_FRICTION
            }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        bottomSheetBehavior?.apply {
            maxWidth = calculateMenuSheetWidth()
            maxHeight = calculateMenuSheetHeight()
        }
    }
""", """        return EloraMenuDialog(requireActivity(), isAtBottom = requireContext().isToolbarAtBottom())
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // The panel is sized for the screen it was opened on
        dismissAllowingStateLoss()
    }
"""),
        ("""            var isHeaderDark by remember { mutableStateOf(false) }
            var showCustomizeMenuPopup""", """            var showCustomizeMenuPopup"""),
        ("""                MenuDialogBottomSheet(
                    modifier =
                        Modifier.padding(vertical = FirefoxTheme.layout.space.static200)
                            .width(FirefoxTheme.layout.space.static400),
                    onRequestDismiss = ::dismiss,
                    menuHandleState =
                        MenuHandleState(
                            contentDescription =
                                stringResource(
                                    when (args.accessPoint) {
                                        MenuAccessPoint.External ->
                                            R.string.browser_custom_tab_menu_handlebar_content_description
                                        else -> R.string.browser_close_main_menu_handlebar_content_description
                                    }
                                ),
                            useDarkBackground = isHeaderDark,
                        ),
                    snackbarHostState = snackbarHostState,
                    cornerShape =
                        MaterialTheme.shapes.extraLarge.copy(
                            bottomStart = CornerSize(0.dp),
                            bottomEnd = CornerSize(0.dp),
                        ),
                ) {
                    Menu(
                        store = menuStore,
                        modifier = Modifier.testTag(MenuTestTag.MAIN_MENU),
                        onHeaderDarkBackgroundChanged = { isHeaderDark = it },
                    )
                }
""", """                EloraMenuPanel(
                    dialog = dialog as? EloraMenuDialog,
                    snackbarHostState = snackbarHostState,
                ) {
                    Menu(
                        store = menuStore,
                        modifier = Modifier.testTag(MenuTestTag.MAIN_MENU),
                    )
                }
"""),
        ("""    private fun calculateMenuSheetWidth(): Int {
        val isLandscape = requireContext().isLandscape()
        val screenWidthPx = requireContext().resources.configuration.screenWidthDp.dpToPx(resources.displayMetrics)
        val totalHorizontalPadding = 2 * pixelSizeFor(R.dimen.browser_menu_padding)
        val minScreenWidth = pixelSizeFor(R.dimen.browser_menu_max_width) + totalHorizontalPadding

        // We only want to restrict the width of the menu if the device is in landscape mode AND the
        // device's screen width is smaller than the menu's max width and total horizontal padding combined.
        // Otherwise, the menu being at max width would still leave sufficient padding on each side in landscape mode.
        return if (isLandscape && screenWidthPx < minScreenWidth) {
            screenWidthPx - totalHorizontalPadding
        } else {
            pixelSizeFor(R.dimen.browser_menu_max_width)
        }
    }

    private fun calculateMenuSheetHeight(): Int {
        val bottomSheet = dialog?.findViewById<View?>(materialR.id.design_bottom_sheet)
        val topBarHeight = bottomSheet?.getWindowInsets()?.top() ?: 0

        val orientationMaxHeight =
            if (requireContext().isLandscape()) {
                resources.displayMetrics.heightPixels
            } else {
                resources.displayMetrics.heightPixels - EXPANDED_OFFSET.dpToPx(resources.displayMetrics)
            }

        return orientationMaxHeight - topBarHeight
    }

    private fun buildMenuItemProvidersFactory(): MenuItemProvidersFactory {
""", """    private fun buildMenuItemProvidersFactory(): MenuItemProvidersFactory {
"""),
        ("""    } while (event.changes.any { it.pressed })
}

private class MenuBottomSheetDialog(
    context: Context,
    theme: Int,
) : BottomSheetDialog(context, theme) {
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_MENU) {
            // Repeats from a held down hardware key would otherwise keep dismissing and reopening the menu.
            if (event.repeatCount == 0) {
                dismiss()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
""", """    } while (event.changes.any { it.pressed })
}
"""),
        # Back and Forward are in the toolbar already: here only while they are switched off there
        ("""import org.mozilla.fenix.components.menu.configuration.CustomTabMenuConfiguration
""", """import org.mozilla.fenix.components.menu.configuration.CustomTabMenuConfiguration
import org.mozilla.fenix.components.menu.configuration.FenixMenuItem
"""),
        ("""                    customizationInfo = readMenuCustomization(),
                )
            MenuAccessPoint.Home""", """                    customizationInfo = readMenuCustomization(),
                ).map { section -> // ELORAFOX: no Back or Forward that the toolbar already shows
                    val settings = requireComponents.settings
                    section.copy(
                        items = section.items.filterNot {
                            (it == FenixMenuItem.Back && settings.eloraToolbarBack) ||
                                (it == FenixMenuItem.Forward && settings.eloraToolbarForward)
                        }
                    )
                }
            MenuAccessPoint.Home"""),
    ],
    # Round buttons on top, then one item per line
    CONFIGURATION + "BrowserMenuConfiguration.kt": [
        ("""    val HIDDEN_BY_DEFAULT_SECTION_IDS = setOf(TABS_CONTROLS_GROUP_ID)
""", """    val HIDDEN_BY_DEFAULT_SECTION_IDS = emptySet<String>() // ELORAFOX: new tab is shown too
"""),
        ("""                items = listOf(Back, Forward, Share, Refresh),
                isSticky = true,
                name = R.string.browser_menu_section_page_controls,
            )
        val rest =
            listOf(
""", """                items = listOf(Back, Forward, Bookmark, Share, Refresh), // ELORAFOX: with Bookmark
                isSticky = true,
                name = R.string.browser_menu_section_page_controls,
            )
        // ELORAFOX: one item per line, new tabs and the library first
        val rest =
            listOf(
                MenuSectionConfiguration(
                    id = TABS_CONTROLS_GROUP_ID,
                    presentationMode = Row,
                    items = listOf(NewTab, NewPrivateTab),
                    name = R.string.browser_menu_section_new_tab,
                ),
                MenuSectionConfiguration(
                    id = LIBRARY_GROUP_ID,
                    presentationMode = Row,
                    items = listOf(History, Bookmarks, Downloads, Passwords),
                    name = R.string.browser_menu_section_library,
                ),
"""),
        ("""                        listOf(
                            Bookmark,
                            FindInPage,
""", """                        listOf(
                            FindInPage,
"""),
        ("""                    name = R.string.browser_menu_section_tools,
                ),
                MenuSectionConfiguration(
                    id = LIBRARY_GROUP_ID,
                    presentationMode = Grid,
                    items = listOf(History, Bookmarks, Downloads, Passwords),
                    name = R.string.browser_menu_section_library,
                ),
""", """                    name = R.string.browser_menu_section_tools,
                ),
"""),
        ("""                    items = listOf(Quit),
                ),
                MenuSectionConfiguration(
                    id = TABS_CONTROLS_GROUP_ID,
                    presentationMode = Row,
                    items = listOf(NewTab, NewPrivateTab),
                    name = R.string.browser_menu_section_new_tab,
                ),
""", """                    items = listOf(Quit),
                ),
"""),
    ],
    CONFIGURATION + "HomeMenuConfiguration.kt": [
        ("""                id = LIBRARY_GROUP_ID,
                presentationMode = Grid,
""", """                id = LIBRARY_GROUP_ID,
                presentationMode = Row, // ELORAFOX
"""),
    ],
    COMPOSE_MENU + "Menu.kt": [
        ("""        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
""", """        modifier = modifier,
        // ELORAFOX: the panel around the menu draws the background
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
"""),
        ("""        val stickyBackgroundColor =
            if (isScrollable) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
""", """        val stickyBackgroundColor = Color.Transparent // ELORAFOX
"""),
        ("""                    if (headerGroup != null) {
                        AcornTheme.layout.space.static150
                    } else {
                        AcornTheme.layout.space.static100
                    },
""", """                    if (headerGroup != null) {
                        AcornTheme.layout.space.static50
                    } else {
                        AcornTheme.layout.space.static100
                    },
"""),
        ("""        verticalArrangement = Arrangement.spacedBy(AcornTheme.layout.space.static150),
    ) {
        scrollableGroups.forEach { group ->
            item(key = group.id) {
                MenuGroupContent(
                    group,
                    onInteraction,
                    Modifier.padding(horizontal = AcornTheme.layout.space.static100),
                )
            }
        }
""", """        verticalArrangement = Arrangement.spacedBy(AcornTheme.layout.space.static50),
    ) {
        // ELORAFOX: a thin line between the groups, instead of a card for each
        scrollableGroups.forEachIndexed { index, group ->
            item(key = group.id) {
                Column(verticalArrangement = Arrangement.spacedBy(AcornTheme.layout.space.static50)) {
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    MenuGroupContent(group, onInteraction)
                }
            }
        }
"""),
    ],
    COMPOSE_MENU + "ui/MenuGridContainer.kt": [
        ("""        horizontalArrangement =
            Arrangement.spacedBy(if (isSticky) AcornTheme.layout.space.static50 else AcornTheme.layout.space.static25),
""", """        // ELORAFOX: the sticky group is a row of round buttons
        horizontalArrangement =
            if (isSticky) Arrangement.SpaceEvenly else Arrangement.spacedBy(AcornTheme.layout.space.static25),
"""),
        ("""            if (isSticky) {
                RectangleShape
            } else {
""", """            if (isSticky) {
                CircleShape // ELORAFOX
            } else {
"""),
        ("""            title = item.title.text,
            contentDescription = item.contentDescription,
            onClickEvent = item.onClickEvent,
            onInteraction = onInteraction,
            modifier = Modifier.weight(1f).fillMaxHeight(),
""", """            title = if (isSticky) Text.String("") else item.title.text, // ELORAFOX
            contentDescription = item.contentDescription ?: item.title.text,
            onClickEvent = item.onClickEvent,
            onInteraction = onInteraction,
            modifier = if (isSticky) Modifier.size(40.dp) else Modifier.weight(1f).fillMaxHeight(),
"""),
        ("""import androidx.compose.foundation.layout.padding
""", """import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
"""),
    ],
    COMPOSE_MENU + "ui/MenuGridItem.kt": [
        ("""            MaterialTheme.colorScheme.surfaceBright
        } else {
            Color.Transparent
        }
""", """            MaterialTheme.colorScheme.surfaceBright
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) // ELORAFOX: a round button
        }
"""),
    ],
    COMPOSE_MENU + "ui/MenuListItemGroup.kt": [
        ("""        modifier = modifier.clip(shape = MaterialTheme.shapes.extraLarge).menuListGroupSemantics(items.size),
        verticalArrangement = Arrangement.spacedBy(AcornTheme.layout.space.static25),
    ) {
        items.forEachIndexed { index, it ->
            val shape = getListItemShape(itemIndex = index, totalItems = items.size)
            val itemModifier = Modifier.clip(shape)
""", """        // ELORAFOX: plain rows, no card
        modifier = modifier.menuListGroupSemantics(items.size),
    ) {
        items.forEachIndexed { index, it ->
            val itemModifier = Modifier
"""),
    ],
    COMPOSE_MENU + "ui/MenuListItem.kt": [
        ("""        modifier = modifier.background(MaterialTheme.colorScheme.surfaceBright).height(IntrinsicSize.Min),
""", """        modifier = modifier.height(IntrinsicSize.Min), // ELORAFOX: no background
"""),
    ],
    COMPOSE_MENU + "ui/ExpandableHeaderItem.kt": [
        ("""                    .onSizeChanged { headerHeight = it.height }
                    .background(MaterialTheme.colorScheme.surfaceBright)
""", """                    .onSizeChanged { headerHeight = it.height } // ELORAFOX: no background
"""),
        ("""                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.large,
""", """                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), // ELORAFOX
                    shape = MaterialTheme.shapes.large,
"""),
    ],
    # The counter an add-on puts behind its name, "uBlock Origin (12)", left no room for the name itself
    FENIX + "addons/ExtensionsMenuItemProvider.kt": [
        ("""            actions.isNotEmpty() -> MenuItemSummary(text = Text.String(actions.joinToString { it.label }))
""", """            actions.isNotEmpty() -> // ELORAFOX: names without their counters, those show in the list
                MenuItemSummary(
                    text = Text.String(actions.joinToString { it.label.replace(Regex("\\\\s*\\\\(\\\\d[^)]*\\\\)$"), "") })
                )
"""),
    ],
}
