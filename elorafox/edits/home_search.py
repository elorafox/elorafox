"""ELORAFOX: searching from the homepage's own search box, in front of the same lake.

Firefox moves the text to the toolbar and covers the page. Here the box is typed into where it is, and the
suggestions come below it on frosted glass: app/elorafox/browser/home/EloraHomeSearch.kt in the Fenix overlay.
With the search box in the toolbar (Settings > Customize), only the glass is new.
"""
from paths import FENIX

EDITS = {
    FENIX + "home/toolbar/FenixHomeToolbar.kt": [
        ("""    /** Renders the toolbar content. */
    @Composable fun Content()
""", """    /** Renders the toolbar content. */
    @Composable fun Content()

    /** ELORAFOX: Renders [homepage], or in its place the search that was started from its search box. */
    @Composable fun HomeOrSearch(homepage: @Composable () -> Unit) = homepage()
"""),
    ],
    FENIX + "home/HomeFragment.kt": [
        ("""            Homepage(
                state =
                    HomepageState.build(
""", """            toolbarView.HomeOrSearch { // ELORAFOX
            Homepage(
                state =
                    HomepageState.build(
"""),
        ("""                    Modifier.thenConditional(Modifier.verticalFadingEdges(HOMEPAGE_EDGE_FADE_LENGTH)) {
                        fadeContentEdges
                    },
            )
""", """                    Modifier.thenConditional(Modifier.verticalFadingEdges(HOMEPAGE_EDGE_FADE_LENGTH)) {
                        fadeContentEdges
                    },
            )
            }
"""),
    ],
    FENIX + "home/toolbar/HomeToolbarComposable.kt": [
        # The lake stays behind the search
        ("""        val isSearchActive = appStore.observeAsComposableState { it.searchState.isSearchActive }.value
        val isPrivateMode = browsingModeManager.mode.isPrivate
""", """        val isPrivateMode = browsingModeManager.mode.isPrivate
"""),
        ("MaterialTheme(colorScheme = toolbarColors(isSearching = isSearchActive)) {",
         "MaterialTheme(colorScheme = toolbarColors()) {"),
        ("""    private fun toolbarColors(isSearching: Boolean): ColorScheme {
        val queryWasPrefilled =
            toolbarStore
                .observeAsComposableState {
                    it.editState.queryWasPrefilled
                }
                .value
        val currentQuery = toolbarStore.observeAsComposableState { it.editState.query.current }.value
        return homepageToolbarColors(
            isPrivateMode = browsingModeManager.mode.isPrivate,
            shouldUseEdgeToEdgeColors =
                if (settings.enableHomepageTrendingRecentSearch) {
                    !isSearching
                } else {
                    !isSearching || (currentQuery.isEmpty() && !queryWasPrefilled)
                },
        )
    }
""", """    private fun toolbarColors(): ColorScheme =
        homepageToolbarColors(
            isPrivateMode = browsingModeManager.mode.isPrivate,
            shouldUseEdgeToEdgeColors = true, // ELORAFOX: the lake stays behind the search
        )

    /** ELORAFOX: the homepage, or the search in its search box. */
    @Composable
    override fun HomeOrSearch(homepage: @Composable () -> Unit) {
        val isSearching = appStore.observeAsComposableState { it.searchState.isSearchActive }.value
        EloraBlurDusk(isSearching)
        if (settings.isHomepageMiddleSearchEnabled) {
            EloraHomeSearch(
                toolbarStore = toolbarStore,
                isSearching = isSearching,
                isPrivate = browsingModeManager.mode.isPrivate,
                onDismiss = ::endSearch,
                suggestions = { searchSuggestionsContent(Modifier) },
                homepage = homepage,
            )
        } else {
            homepage()
        }
    }

    private fun endSearch() {
        appStore.dispatch(SearchEnded)
        browserStore.dispatch(AwesomeBarAction.EngagementFinished(abandoned = true))
    }
"""),
        ("""if (isSearchActive) toolbarColors(isSearching = true).surface else null""",
         """if (isSearchActive) toolbarColors().surface else null"""),
        ("""            if (shouldUseBottomToolbar) {
                searchSuggestionsContent(Modifier.weight(1f))
            }
""", """            if (shouldUseBottomToolbar) {
                EloraSearchPanel(isSearchActive, ::endSearch, Modifier.weight(1f), Alignment.BottomCenter) { // ELORAFOX
                    searchSuggestionsContent(Modifier)
                }
            }
"""),
        ("""            if (!shouldUseBottomToolbar) {
                searchSuggestionsContent(Modifier.weight(1f))
            }
""", """            if (!shouldUseBottomToolbar && !settings.isHomepageMiddleSearchEnabled) { // ELORAFOX
                EloraSearchPanel(isSearchActive, ::endSearch, Modifier.weight(1f)) {
                    searchSuggestionsContent(Modifier)
                }
            }
"""),
        # Its buttons can be used during a search. That ends it, so that nothing typed in private mode is left behind
        ("""                BrowserSimpleToolbar(toolbarStore, appStore)
""", """                Box(Modifier.eloraEndSearchOnTouch({ appStore.state.searchState.isSearchActive }, ::endSearch)) { // ELORAFOX
                    BrowserSimpleToolbar(toolbarStore, appStore)
                }
"""),
        ("""                visible = isAddressBarVisible.value || appStore.state.searchState.isSearchActive,
""", """                visible =
                    !settings.isHomepageMiddleSearchEnabled && // ELORAFOX: the homepage has the search box
                        (isAddressBarVisible.value || appStore.state.searchState.isSearchActive),
"""),
        ("""import androidx.compose.ui.Modifier
""", """import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
"""),
        ("""import androidx.navigation.NavController
""", """import androidx.navigation.NavController
import app.elorafox.browser.home.EloraBlurDusk
import app.elorafox.browser.home.EloraHomeSearch
import app.elorafox.browser.home.EloraSearchPanel
import app.elorafox.browser.home.eloraEndSearchOnTouch
"""),
    ],
    FENIX + "search/awesomebar/AwesomeBarComposable.kt": [
        ("""        val clipboardBarBackground = MaterialTheme.colorScheme.surface
""", """        val isOnGlass = LocalEloraSearchPanel.current // ELORAFOX: the panel is the background, as high as it has to be
        val clipboardBarBackground = if (isOnGlass) Color.Transparent else MaterialTheme.colorScheme.surface
"""),
        ("""                        modifier.background(MaterialTheme.colorScheme.surface).fillMaxSize().pointerInput(
                            WindowInsets.isImeVisible
                        ) {
""", """                        (if (isOnGlass) {
                                modifier.fillMaxWidth()
                            } else {
                                modifier.background(MaterialTheme.colorScheme.surface).fillMaxSize()
                            })
                            .pointerInput(WindowInsets.isImeVisible) {
"""),
        ("""                            currentTabData = currentTabDetailsToShow,
""", """                            currentTabData = currentTabDetailsToShow,
                            colors =
                                if (isOnGlass) {
                                    AwesomeBarDefaults.colors(background = Color.Transparent)
                                } else {
                                    AwesomeBarDefaults.colors()
                                },
"""),
        ("""import mozilla.components.compose.browser.awesomebar.AwesomeBarOrientation
""", """import mozilla.components.compose.browser.awesomebar.AwesomeBarDefaults
import mozilla.components.compose.browser.awesomebar.AwesomeBarOrientation
"""),
        ("""import androidx.navigation.NavController
""", """import androidx.navigation.NavController
import app.elorafox.browser.home.LocalEloraSearchPanel
"""),
    ],
}
