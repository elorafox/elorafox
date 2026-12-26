"""ELORAFOX: put Home, Back, Forward and Reload on the phone toolbar.

Firefox only shows Back, Forward and Reload on screens wider than 600dp. This
shows them on phones too, adds Home, and adds a switch for each of them under
Settings > Customize. The switches' text and keys are in the Fenix overlay
(res/values/elorafox_toolbar.xml).
"""
from paths import COMPOSE_TOOLBAR as COMPOSE, FENIX

EDITS = {
    # --- The buttons on web pages ---
    FENIX + "components/toolbar/BrowserToolbarMiddleware.kt": [
        ("""                ToolbarActionConfig(ToolbarAction.Back) { isWideScreen },
                ToolbarActionConfig(ToolbarAction.Forward) { isWideScreen },
                ToolbarActionConfig(ToolbarAction.RefreshOrStop) { isWideScreen },
""", """                // ELORAFOX: also on phones, each with its own switch
                ToolbarActionConfig(ToolbarAction.Homepage) { settings.eloraToolbarHome },
                ToolbarActionConfig(ToolbarAction.Back) { settings.eloraToolbarBack },
                ToolbarActionConfig(ToolbarAction.Forward) { settings.eloraToolbarForward },
                ToolbarActionConfig(ToolbarAction.RefreshOrStop) { isWideScreen && settings.eloraToolbarReload },
"""),
        ("""                    isWideScreen && !tabStripEnabled && !shareShortcutEnabled
                },
""", """                    isWideScreen && !tabStripEnabled && !shareShortcutEnabled
                },
                // ELORAFOX: on phones, Reload sits at the end of the address bar
                ToolbarActionConfig(ToolbarAction.RefreshOrStop) { !isWideScreen && settings.eloraToolbarReload },
"""),
        ("""                .collect { updateStartBrowserActions(store) }
        }
    }

    private fun observePageTrackingProtectionUpdates(""", """                .collect {
                    updateStartBrowserActions(store)
                    updateEndPageActions(store) // ELORAFOX: Reload/Stop on phones
                }
        }
    }

    private fun observePageTrackingProtectionUpdates("""),
        # Firefox opens its homepage to edit an address, and stays on the page only after a search. Always stay
        ("""                val searchTerms = selectedTab.content.searchTerms
                if (searchTerms.isBlank()) {
                    navController.navigate(
                        BrowserFragmentDirections.actionGlobalHome(
                            focusOnAddressBar = true,
                            sessionToStartSearchFor = selectedTab.id,
                        )
                    )
                } else {
                    if (!settings.showAddressBarInFocusMode) {
                        store.dispatch(SearchQueryUpdated(BrowserToolbarQuery(searchTerms), true))
                    }
                    appStore.dispatch(SearchStarted(selectedTab.id))
                }
""", """                // ELORAFOX: type in the toolbar, over the page
                val text =
                    selectedTab.content.searchTerms.ifBlank {
                        URLStringUtils.toLosslessEditableUrl(selectedTab.getUrl().orEmpty())
                    }
                if (!settings.showAddressBarInFocusMode) {
                    store.dispatch(SearchQueryUpdated(BrowserToolbarQuery(text), true))
                }
                appStore.dispatch(SearchStarted(selectedTab.id))
"""),
        ("""import mozilla.components.browser.state.selector.getNormalOrPrivateTabs
""", """import mozilla.components.browser.state.ext.getUrl
import mozilla.components.browser.state.selector.getNormalOrPrivateTabs
"""),
        # ... until another tab takes its place, such as a link from another app
        ("""                observePageOriginUpdates(store)
""", """                observePageOriginUpdates(store)
                eloraEndSearchOfOtherTabs() // ELORAFOX
"""),
        ("""    private fun observePageOriginUpdates(""", """    /** ELORAFOX: the address being typed belongs to the tab it was started in. */
    private fun eloraEndSearchOfOtherTabs() {
        browserStore.observeWhileActive {
            distinctUntilChangedBy { it.selectedTabId }
                .collect {
                    val search = appStore.state.searchState
                    if (search.isSearchActive && search.sourceTabId != null && search.sourceTabId != it.selectedTabId) {
                        appStore.dispatch(SearchEnded)
                    }
                }
        }
    }

    private fun observePageOriginUpdates("""),
        # The optional shortcut slot must not repeat a button that is already shown
        ("""                    ToolbarActionConfig(it, true) {
                        !shouldUseExpandedToolbar || !isTallWindow || isWideWindow
                    }
""", """                    ToolbarActionConfig(it, true) {
                        val alreadyShown = // ELORAFOX
                            (it == ToolbarAction.Homepage && settings.eloraToolbarHome) ||
                                (it == ToolbarAction.Back && settings.eloraToolbarBack)
                        !alreadyShown && (!shouldUseExpandedToolbar || !isTallWindow || isWideWindow)
                    }
"""),
    ],
    # --- The buttons on the homepage (Back and Forward need it to be a tab: see homepage.py) ---
    FENIX + "home/toolbar/BrowserToolbarMiddleware.kt": [
        ("""    data class PrivateModeClicked(override val source: Source) : DisplayActions()
""", """    data class PrivateModeClicked(override val source: Source) : DisplayActions()

    data class EloraHomeClicked(override val source: Source) : DisplayActions() // ELORAFOX
"""),
        ("""            is OriginClicked -> {
                Events.searchBarTapped.record(Events.SearchBarTappedExtra("HOME"))
""", """            is DisplayActions.EloraHomeClicked -> { // ELORAFOX: open the custom homepage, if there is one
                val url = settings.eloraHomepageUrl
                if (url.isNotBlank()) {
                    fenixBrowserUseCases.loadUrlOrSearch(
                        searchTermOrURL = url,
                        newTab = !settings.enableHomepageAsNewTab || browserStore.state.selectedTab == null,
                        private = browsingModeManager.mode == Private,
                    )
                    navController.navigate(R.id.browserFragment)
                }
                next(action)
            }

            is OriginClicked -> {
                Events.searchBarTapped.record(Events.SearchBarTappedExtra("HOME"))
"""),
        ("""        Forward,
        FakeSummarize,
    }
""", """        Forward,
        FakeSummarize,
        EloraHome, // ELORAFOX
    }
"""),
        ("""            HomeToolbarAction.Forward -> createForwardActionButtonRes(source)
        }
""", """            HomeToolbarAction.Forward -> createForwardActionButtonRes(source)

            HomeToolbarAction.EloraHome -> // ELORAFOX
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_home_24,
                    contentDescription = R.string.browser_menu_homepage,
                    onClick = DisplayActions.EloraHomeClicked(source),
                )
        }
"""),
        ("""                HomeToolbarActionConfig(HomeToolbarAction.Back) {
                    isWideScreen() && settings.enableHomepageAsNewTab
                },
                HomeToolbarActionConfig(HomeToolbarAction.Forward) {
                    isWideScreen() && settings.enableHomepageAsNewTab
                },
""", """                HomeToolbarActionConfig(HomeToolbarAction.EloraHome) { settings.eloraToolbarHome }, // ELORAFOX
                HomeToolbarActionConfig(HomeToolbarAction.Back) {
                    settings.eloraToolbarBack && settings.enableHomepageAsNewTab // ELORAFOX
                },
                HomeToolbarActionConfig(HomeToolbarAction.Forward) {
                    settings.eloraToolbarForward && settings.enableHomepageAsNewTab // ELORAFOX
                },
"""),
    ],
    # --- Settings ---
    FENIX + "utils/Settings.kt": [
        ("""            default = { ShortcutType.NEW_TAB.value },
""", """            // ELORAFOX: off by default, the room goes to Home, Back, Forward and Reload
            default = { ShortcutType.NONE.value },
"""),
        ("""    val toolbarPosition: ToolbarPosition
        get() =
""", """    // ELORAFOX: which buttons the toolbar shows
    var eloraToolbarHome by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_toolbar_home), default = true)
    var eloraToolbarBack by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_toolbar_back), default = true)
    var eloraToolbarForward by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_toolbar_forward), default = true)
    var eloraToolbarReload by
        booleanPreference(appContext.getPreferenceKey(R.string.pref_key_elora_toolbar_reload), default = true)

    val toolbarPosition: ToolbarPosition
        get() =
"""),
    ],
    FENIX + "settings/CustomizationFragment.kt": [
        ("""        setupToolbarLayout()
        setupMenuCategory()
""", """        setupToolbarLayout()
        setupEloraToolbarButtons() // ELORAFOX
        setupMenuCategory()
"""),
        ("""    private fun setupMenuCategory() {
""", """    // ELORAFOX: a switch for each toolbar button
    private fun setupEloraToolbarButtons() {
        val settings = requireComponents.settings
        listOf(
                R.string.pref_key_elora_toolbar_home to settings.eloraToolbarHome,
                R.string.pref_key_elora_toolbar_back to settings.eloraToolbarBack,
                R.string.pref_key_elora_toolbar_forward to settings.eloraToolbarForward,
                R.string.pref_key_elora_toolbar_reload to settings.eloraToolbarReload,
            )
            .forEach { (key, isShown) ->
                requirePreference<SwitchPreferenceCompat>(key).apply {
                    isChecked = isShown
                    onPreferenceChangeListener = SharedPreferenceUpdater()
                }
            }
    }

    private fun setupMenuCategory() {
"""),
    ],
    "fenix/app/src/main/res/xml/customization_preferences.xml": [
        ("""    <!-- Toolbar shortcut picker -->
""", """    <!-- ELORAFOX: toolbar buttons -->
    <androidx.preference.PreferenceCategory
        android:key="@string/pref_key_elora_toolbar_buttons"
        android:layout="@layout/preference_cat_style"
        android:title="@string/elora_toolbar_buttons"
        app:iconSpaceReserved="false">
        <androidx.preference.SwitchPreferenceCompat
            android:defaultValue="true"
            android:key="@string/pref_key_elora_toolbar_home"
            android:title="@string/elora_toolbar_home" />
        <androidx.preference.SwitchPreferenceCompat
            android:defaultValue="true"
            android:key="@string/pref_key_elora_toolbar_back"
            android:title="@string/elora_toolbar_back" />
        <androidx.preference.SwitchPreferenceCompat
            android:defaultValue="true"
            android:key="@string/pref_key_elora_toolbar_forward"
            android:title="@string/elora_toolbar_forward" />
        <androidx.preference.SwitchPreferenceCompat
            android:defaultValue="true"
            android:key="@string/pref_key_elora_toolbar_reload"
            android:title="@string/elora_toolbar_reload" />
    </androidx.preference.PreferenceCategory>

    <!-- Toolbar shortcut picker -->
"""),
    ],
    # --- Slimmer buttons when many of them share a phone's width ---
    COMPOSE + "ui/FullDisplayToolbar.kt": [
        # A loading bar that glides
        ("""import mozilla.components.compose.base.progressbar.AnimatedProgressBar
""", """import mozilla.components.compose.base.progressbar.EloraProgressBar
"""),
        ("""                AnimatedProgressBar(
                    progress = progressBarConfig.progress,
                    color = progressBarConfig.color,
                    trackColor = Color.Transparent,
""", """                EloraProgressBar( // ELORAFOX
                    progress = progressBarConfig.progress,
                    color = progressBarConfig.color,
"""),
        ("""import androidx.compose.material3.HorizontalDivider
""", """import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
"""),
        ("""import androidx.compose.runtime.Composable
""", """import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
"""),
        ("""import androidx.compose.ui.platform.testTag
""", """import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
"""),
        ("""private const val LARGE_TOOLBAR_PADDING_DP = 24
""", """private const val LARGE_TOOLBAR_PADDING_DP = 24

// ELORAFOX: from this many buttons around the address bar, a phone's toolbar uses slimmer buttons.
private const val COMPACT_MIN_BUTTONS = 4
private const val COMPACT_BUTTON_DP = 40
private const val COMPACT_PAGE_BUTTON_DP = 36
private const val REGULAR_BUTTON_DP = 48

/** ELORAFOX: the color behind the address, where it isn't the one of the theme. */
val LocalEloraAddressColor = compositionLocalOf<Color?> { null }
"""),
        ("""                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
""", """                                color = LocalEloraAddressColor.current ?: MaterialTheme.colorScheme.surfaceContainerHighest,
"""),
        ("""    Surface(color = backgroundColor) {
        Box(modifier = modifier.semantics { testTagsAsResourceId = true }) {
""", """    // ELORAFOX: leave more room for the address on phones
    val isCompact =
        LocalConfiguration.current.screenWidthDp < WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND &&
            browserActionsStart.size + browserActionsEnd.size >= COMPACT_MIN_BUTTONS
    val buttonSize = if (isCompact) COMPACT_BUTTON_DP.dp else REGULAR_BUTTON_DP.dp
    val pageButtonSize = if (isCompact) COMPACT_PAGE_BUTTON_DP.dp else REGULAR_BUTTON_DP.dp

    Surface(color = backgroundColor) {
        Box(modifier = modifier.semantics { testTagsAsResourceId = true }) {
"""),
        ("""                    BrowserActionsColorScheme(browserActionsColor) {
                        ActionContainer(
                            actions = browserActionsStart,
""", """                    BrowserActionsColorScheme(browserActionsColor, buttonSize) {
                        ActionContainer(
                            actions = browserActionsStart,
"""),
        ("""                    BrowserActionsColorScheme(browserActionsColor) {
                        ActionContainer(
                            actions = browserActionsEnd,
""", """                    BrowserActionsColorScheme(browserActionsColor, buttonSize) {
                        ActionContainer(
                            actions = browserActionsEnd,
"""),
        ("""                        ActionContainer(
                            actions = pageActionsStart,
                            onInteraction = onInteraction,
                            modifier = pageActionsStartModifier,
                        )
""", """                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides pageButtonSize) {
                            ActionContainer(
                                actions = pageActionsStart,
                                onInteraction = onInteraction,
                                modifier = pageActionsStartModifier,
                            )
                        }
"""),
        ("""                        ActionContainer(
                            actions = pageActionsEnd,
                            onInteraction = onInteraction,
                            modifier = pageActionsEndModifier,
                        )
""", """                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides pageButtonSize) {
                            ActionContainer(
                                actions = pageActionsEnd,
                                onInteraction = onInteraction,
                                modifier = pageActionsEndModifier,
                            )
                        }
"""),
        ("""    color: Color?,
    content: @Composable () -> Unit,
) {
    if (color == null) {
        content()
    } else {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(onSurface = color),
            content = content,
        )
    }
}
""", """    color: Color?,
    buttonSize: Dp,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides buttonSize) {
        if (color == null) {
            content()
        } else {
            MaterialTheme(
                colorScheme = MaterialTheme.colorScheme.copy(onSurface = color),
                content = content,
            )
        }
    }
}
"""),
        ("""import androidx.compose.ui.unit.Constraints
""", """import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
"""),
    ],
    # --- The same glass as the menu, see EloraBar.kt ---
    FENIX + "components/toolbar/BrowserToolbarComposable.kt": [
        ("""                    MaterialTheme(colorScheme = colorScheme) {
                        when (!shouldUseBottomToolbar) {
""", """                    // ELORAFOX: frosted, with the colors of the page
                    val isBlurred = remember { settings.eloraBlur }
                    EloraBar(
                        colors = colorScheme,
                        window = activity.window,
                        store = browserStore,
                        engineView = { container.findViewInHierarchy { it is EngineView } as? EngineView },
                        isGlass = isBlurred && customTabSession == null && !isSearching && !isSearchActive,
                        isAtBottom = shouldUseBottomToolbar,
                        coversSystemBar =
                            !shouldUseBottomToolbar || toolbarState.displayState.navigationActions.isEmpty(),
                    ) {
                        when (!shouldUseBottomToolbar) {
"""),
        ("""import androidx.core.view.isVisible
""", """import androidx.core.view.isVisible
import app.elorafox.browser.ui.EloraBar
"""),
    ],
    FENIX + "browser/BaseBrowserFragment.kt": [
        ("""        FirefoxTheme {
            TabStrip(
""", """        app.elorafox.browser.ui.EloraBarTheme { // ELORAFOX: on the bar's glass
            TabStrip(
"""),
    ],
}
