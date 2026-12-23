"""ELORAFOX: a bar with the open tabs next to the address bar, switched on in Settings > Appearance.

Firefox has one for tablets. Here it is made for phones: it sits on the page's side of the address bar, wherever that
is, takes less room, and shows the current tab as a pill in the accent color.
"""
from paths import FENIX, FENIX_RES

EDITS = {
    FENIX_RES + "values/dimens.xml": [
        ('<dimen name="tab_strip_height">56dp</dimen>', '<dimen name="tab_strip_height">44dp</dimen>'),
    ],
    FENIX + "utils/Settings.kt": [
        ("""    val tabStripPosition: ToolbarPosition
        get() =
            if (shouldUseBottomTabStrip) {
                ToolbarPosition.BOTTOM
            } else {
                ToolbarPosition.TOP
            }
""", """    /** ELORAFOX: always next to the address bar. */
    val tabStripPosition: ToolbarPosition
        get() = toolbarPosition
"""),
        # The other key is for a Share button, which phones have no room for
        ("""        get() = if (isTabStripEnabled) toolbarTabStripShortcutKey else toolbarSimpleShortcutKey
""", """        get() = toolbarSimpleShortcutKey // ELORAFOX: with the tab bar too
"""),
    ],
    FENIX + "settings/CustomizationFragment.kt": [
        ("""        requirePreference<PreferenceCategory>(R.string.pref_key_tab_strip_location).isVisible = isTabStripEnabled
""", """        // ELORAFOX: the tab bar is always next to the address bar
        requirePreference<PreferenceCategory>(R.string.pref_key_tab_strip_location).isVisible = false
"""),
    ],
    FENIX + "browser/BaseBrowserFragment.kt": [
        ("hideWhenKeyboardShown = settings.shouldUseBottomTabStrip,",
         "hideWhenKeyboardShown = settings.shouldShowTabStripAtBottom,"),
    ],
    FENIX + "home/HomeFragment.kt": [
        ("hideWhenKeyboardShown = requireComponents.settings.shouldUseBottomTabStrip,",
         "hideWhenKeyboardShown = requireComponents.settings.shouldShowTabStripAtBottom,"),
    ],
    # --- Below the address bar instead of above it, when that is at the top ---
    FENIX + "components/toolbar/BrowserToolbarComposable.kt": [
        ("""                                    if (shouldShowTabStripAtTop) {
                                        tabStripContent()
                                    }
                                    BrowserToolbar(
                                        store = toolbarStore,
                                        cfr = toolbarCFR,
                                        useMinimalBottomToolbarWhenEnteringText =
                                            settings.shouldUseMinimalBottomToolbarWhenEnteringText,
                                    )
""", """                                    BrowserToolbar(
                                        store = toolbarStore,
                                        cfr = toolbarCFR,
                                        useMinimalBottomToolbarWhenEnteringText =
                                            settings.shouldUseMinimalBottomToolbarWhenEnteringText,
                                        showDivider = !shouldShowTabStripAtTop, // ELORAFOX: it is below the tab bar
                                    )
                                    if (shouldShowTabStripAtTop) {
                                        Box {
                                            tabStripContent()
                                            androidx.compose.material3.HorizontalDivider(
                                                Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                                            )
                                        }
                                    }
"""),
    ],
    FENIX + "home/toolbar/HomeToolbarComposable.kt": [
        ("""                if (shouldShowTabStrip) {
                    tabStripContent()
                }

                AddressBar(wallpaperTextColor = wallpaperTextColor)
""", """                // ELORAFOX: the tab bar is on the page's side of the address bar
                if (shouldShowTabStrip && shouldUseBottomToolbar) {
                    tabStripContent()
                }

                AddressBar(wallpaperTextColor = wallpaperTextColor)

                if (shouldShowTabStrip && !shouldUseBottomToolbar) {
                    tabStripContent()
                }
"""),
    ],
    # --- The look ---
    FENIX + "browser/tabstrip/TabStrip.kt": [
        ("private val minTabStripItemWidth = 130.dp", "private val minTabStripItemWidth = 152.dp"),
        ("""                imageResource = R.drawable.ic_firefox,
""", """                imageResource = R.drawable.elora_logo, // ELORAFOX
"""),
        ("private val tabItemHeight = 40.dp", "private val tabItemHeight = 34.dp"),
        ("""    val backgroundColor = colors.tabItemBackgroundColors.get(state.isSelected)
""", """    val backgroundColor by // ELORAFOX: fades from tab to tab
        androidx.compose.animation.animateColorAsState(
            colors.tabItemBackgroundColors.get(state.isSelected),
            label = "tab",
        )
"""),
        ("""        border =
            if (state.isSelected) {
                BorderStroke(
                    width = 1.dp,
                    brush = FirefoxTheme.gradients.tabOutline.brush,
                )
            } else {
                null
            },
""", """        border = null, // ELORAFOX: its color shows which tab is the current one
"""),
        ("""import androidx.compose.foundation.BorderStroke
""", ""),
    ],
    FENIX + "browser/tabstrip/TabStripColors.kt": [
        ("""                        activeColor = MaterialTheme.colorScheme.surface,
                        inactiveColor = Color.Transparent,
""", """                        activeColor = MaterialTheme.colorScheme.primaryContainer, // ELORAFOX
                        inactiveColor = Color.Transparent,
"""),
        ("""                activeColor = MaterialTheme.colorScheme.onSurface,
                inactiveColor = MaterialTheme.colorScheme.onSurface,
""", """                activeColor = MaterialTheme.colorScheme.onSurface,
                inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant, // ELORAFOX
"""),
    ],
    # --- The homepage's icon in lists of tabs ---
    FENIX + "tabstray/ui/tabitems/TabGridTabItem.kt": [
        ("painter = painterResource(id = R.drawable.ic_firefox),", "painter = painterResource(id = R.drawable.elora_logo),"),
        ("""R.drawable.elora_logo),
""", """R.drawable.elora_logo),
            colorFilter = app.elorafox.browser.ui.eloraFoxFilter(), // ELORAFOX
"""),
    ],
    FENIX + "compose/ThumbnailImage.kt": [
        ("""        } else if (tabUrl == ABOUT_HOME_URL) {
            Image(
                painter = painterResource(id = R.drawable.ic_firefox),
""", """        } else if (tabUrl == ABOUT_HOME_URL) {
            Image(
                painter = painterResource(id = R.drawable.elora_logo), // ELORAFOX
"""),
        ("""R.drawable.elora_logo), // ELORAFOX
""", """R.drawable.elora_logo), // ELORAFOX
                colorFilter = app.elorafox.browser.ui.eloraFoxFilter(), // ELORAFOX
"""),
    ],
    FENIX + "components/menu/MenuFragment.kt": [
        ("icon = MenuItemIconRes(R.drawable.ic_firefox),", "icon = MenuItemIconRes(R.drawable.elora_logo),"),
    ],
    # --- IronFox's icon elsewhere ---
    **{
        FENIX + name: [("R.drawable.ic_firefox", "R.drawable.elora_logo")]
        for name in (
            "experiments/view/ResearchSurfaceSurvey.kt", "iconpicker/AppIcon.kt", "microsurvey/ui/MicrosurveyHeader.kt",
            "microsurvey/ui/MicrosurveyRequestPrompt.kt", "termsofuse/ui/TermsOfUseBottomSheet.kt",
        )
    },
}
