"""ELORAFOX: the homepage and the tab tray in front of a mountain lake at dusk, with frosted glass panels.

The picture and the glass are app/elorafox/browser/home/EloraDusk.kt in the Fenix overlay; branding/dusk.py draws it.
"""
from paths import FENIX

TOP_SITES = FENIX + "home/topsites/"

EDITS = {
    FENIX + "home/ui/WallpaperBackground.kt": [
        ("""    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(
                    brush =
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    colorResource(R.color.homepage_edge_to_edge_gradient_start),
                                    colorResource(R.color.homepage_edge_to_edge_gradient_end),
                                )
                        )
                )
                .testTag(HomepageTestTag.HOMEPAGE_EDGE_TO_EDGE_GRADIENT)
    )
""", """    app.elorafox.browser.home.EloraDuskBackground( // ELORAFOX
        Modifier.testTag(HomepageTestTag.HOMEPAGE_EDGE_TO_EDGE_GRADIENT)
    )
"""),
    ],
    FENIX + "home/HomeFragment.kt": [
        ("""                CompositionLocalProvider(LocalWallpaperState provides appState.value.wallpaperState) {
""", """                CompositionLocalProvider(
                    LocalWallpaperState provides appState.value.wallpaperState,
                    app.elorafox.browser.home.LocalEloraDusk provides // ELORAFOX
                        (!isPrivateMode && currentWallpaper.name == Wallpaper.EDGE_TO_EDGE),
                ) {
"""),
    ],
    # The search bar has its own place under the logo; the toolbar keeps the buttons
    FENIX + "utils/Settings.kt": [
        ("""            key = appContext.getPreferenceKey(R.string.pref_key_enable_homepage_searchbar2),
            default = false,
""", """            key = appContext.getPreferenceKey(R.string.pref_key_enable_homepage_searchbar2),
            default = true, // ELORAFOX
"""),
        # No title above the shortcuts; "Show all" comes under them when there are many
        ("""            default = { FxNimbus.features.showMoreShortcuts.value().enabled },
""", """            default = true, // ELORAFOX: more shortcuts
"""),
    ],
    FENIX + "home/ui/SearchBar.kt": [
        ("""                .clip(shape = searchBarShape)
                .background(color = MaterialTheme.colorScheme.surfaceBright)
""", """                .eloraGlass(searchBarShape, MaterialTheme.colorScheme.surfaceBright) // ELORAFOX
"""),
        ("""import androidx.compose.ui.unit.dp
""", """import androidx.compose.ui.unit.dp
import app.elorafox.browser.home.eloraGlass
"""),
    ],
    FENIX + "home/ui/WordmarkAndLogo.kt": [
        ("""private val LOGO_HEIGHT = 40.dp
""", """private val LOGO_HEIGHT = 56.dp // ELORAFOX: bigger logo and name
private val WORDMARK_SIZE = 28.sp
"""),
        ("""    Image(
        modifier =
            Modifier.semantics {
                    testTagsAsResourceId = true
                    testTag = HOMEPAGE_WORDMARK_TEXT
                }
                .height(dimensionResource(R.dimen.wordmark_text_height)),
        painter = painterResource(getAttr(R.attr.fenixWordmarkText)),
        colorFilter = color?.let { ColorFilter.tint(it) },
        contentDescription = stringResource(R.string.app_name),
    )
""", """    androidx.compose.material3.Text( // ELORAFOX: real text, in the app's font
        text = "EloraFox",
        modifier =
            Modifier.semantics {
                testTagsAsResourceId = true
                testTag = HOMEPAGE_WORDMARK_TEXT
            },
        color = color ?: androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        fontSize = WORDMARK_SIZE,
        maxLines = 1,
        style = org.mozilla.fenix.theme.FirefoxTheme.typography.headline5,
    )
"""),
        ("""import androidx.compose.ui.unit.dp
""", """import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
"""),
    ],
    TOP_SITES + "TopSiteState.kt": [
        ("""                .takeIf { settings.showTopSitesFeature && it.isNotEmpty() }
""", """                .takeIf { settings.showTopSitesFeature } // ELORAFOX: without shortcuts, show the Add tile
"""),
    ],
    TOP_SITES + "TopSites.kt": [
        ("""                .size(faviconCardSize),
        shape = CircleShape,
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
""", """                .size(faviconCardSize)
                .eloraGlass(EloraTileShape, backgroundColor), // ELORAFOX
        shape = EloraTileShape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
"""),
        ("""                color = backgroundColor,
                shape = MaterialTheme.shapes.extraSmall,
""", """                color = Color.Transparent, // ELORAFOX
                shape = MaterialTheme.shapes.extraSmall,
"""),
        ("""import androidx.compose.ui.unit.sp
""", """import androidx.compose.ui.unit.sp
import app.elorafox.browser.home.EloraTileShape
import app.elorafox.browser.home.eloraGlass
"""),
    ],
    TOP_SITES + "ui/AddShortcutItem.kt": [
        ("""                    text = stringResource(R.string.homepage_shortcuts_add_shortcut),
""", """                    text = stringResource(R.string.elora_home_add), // ELORAFOX: the full text is cut off
"""),
        ("""                modifier = Modifier.size(itemLayout.faviconCardSize),
                shape = CircleShape,
                colors = CardDefaults.cardColors(containerColor = topSiteColors.faviconCardBackgroundColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
""", """                modifier =
                    Modifier.size(itemLayout.faviconCardSize)
                        .eloraGlass(EloraTileShape, topSiteColors.faviconCardBackgroundColor), // ELORAFOX
                shape = EloraTileShape,
                colors =
                    CardDefaults.cardColors(
                        containerColor = Color.Transparent,
                        contentColor = topSiteColors.titleTextColor,
                    ),
"""),
        ("""import androidx.compose.ui.unit.dp
""", """import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.elorafox.browser.home.EloraTileShape
import app.elorafox.browser.home.eloraGlass
"""),
    ],
    # --- The tab tray ---
    FENIX + "tabstray/ui/tabstray/TabsTray.kt": [
        ("""import androidx.compose.ui.platform.testTag
""", """import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
"""),
        ("""import mozilla.components.browser.storage.sync.Tab as SyncTab
""", """import app.elorafox.browser.home.eloraDuskBackdrop
import mozilla.components.browser.storage.sync.Tab as SyncTab
"""),
        ("""    Scaffold(
        modifier = modifier.testTag(TabsTrayTestTag.TABS_TRAY),
""", """    val isDusk = state.selectedPage != Page.PrivateTabs // ELORAFOX: private tabs keep their own dark colors
    val trayColor = MaterialTheme.colorScheme.surface

    Scaffold(
        modifier =
            modifier
                .testTag(TabsTrayTestTag.TABS_TRAY)
                .then(if (isDusk) Modifier.eloraDuskBackdrop(trayColor) else Modifier),
        containerColor = if (isDusk) Color.Transparent else MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
"""),
    ],
    FENIX + "tabstray/ui/banner/TabsTrayBanner.kt": [
        ("""    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        PrimaryTabRow(
""", """    val isDusk = selectedPage != Page.PrivateTabs // ELORAFOX
    Surface(color = if (isDusk) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh) {
        PrimaryTabRow(
"""),
    ],
}
