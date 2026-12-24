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
                        (!isPrivateMode &&
                            currentWallpaper.name == Wallpaper.EDGE_TO_EDGE &&
                            !app.elorafox.browser.ui.isPureBlackTheme()),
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
""", """// ELORAFOX: a big logo above the name, and a smaller one on a phone held sideways
private val LOGO_HEIGHT = 160.dp
private val LOW_LOGO_HEIGHT = 72.dp
private const val LOW_SCREEN_DP = 480
internal val WORDMARK_SIZE = DpSize(208.dp, 64.dp)
"""),
        ("""    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
""", """    androidx.compose.foundation.layout.Column( // ELORAFOX
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
"""),
        ("""            Modifier.height(LOGO_HEIGHT)
""", """            Modifier.height(height)
"""),
        ("""                .padding(end = LOGO_PADDING),
""", """                .padding(bottom = LOGO_PADDING),
"""),
        ("""@Composable
internal fun Logo() {
""", """/** ELORAFOX: how high the logo is on this screen. */
@Composable
internal fun logoHeight(): Dp {
    val screenHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    return if (screenHeight < LOW_SCREEN_DP) LOW_LOGO_HEIGHT else LOGO_HEIGHT
}

@Composable
internal fun Logo(height: Dp = logoHeight()) {
"""),
        ("""import androidx.compose.foundation.layout.Row
""", ""),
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
""", """    androidx.compose.material3.Icon( // ELORAFOX: the name as lettering
        painter = painterResource(R.drawable.elora_wordmark),
        contentDescription = stringResource(R.string.app_name),
        modifier =
            Modifier.size(WORDMARK_SIZE).semantics {
                testTagsAsResourceId = true
                testTag = HOMEPAGE_WORDMARK_TEXT
            },
        tint = app.elorafox.browser.home.eloraNameColor(color),
    )
"""),
        ("""        painter = painterResource(getAttr(R.attr.fenixWordmarkLogo)),
""", """        painter = painterResource(R.drawable.elora_home), // ELORAFOX: the fox and the moon
"""),
        ("""// ELORAFOX: the fox and the moon
""", """// ELORAFOX: the fox and the moon
        colorFilter = app.elorafox.browser.ui.eloraFoxFilter(), // ELORAFOX: in the accent color
"""),
        ("""import androidx.compose.ui.unit.dp
""", """import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
"""),
    ],
    TOP_SITES + "TopSiteState.kt": [
        ("""                .takeIf { settings.showTopSitesFeature && it.isNotEmpty() }
""", """                .takeIf { settings.showTopSitesFeature } // ELORAFOX: without shortcuts, show the Add tile
"""),
    ],
    TOP_SITES + "TopSites.kt": [
        ("""            color = topSiteColors.titleTextColor,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            maxLines = maxTitleLines,
            style = FirefoxTheme.typography.caption.copy(fontWeight = FontWeight.W700),
""", """            color = app.elorafox.browser.home.eloraLabelColor(topSiteColors.titleTextColor), // ELORAFOX
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            maxLines = maxTitleLines,
            style =
                FirefoxTheme.typography.caption.copy(
                    fontWeight = FontWeight.W700,
                    shadow = app.elorafox.browser.home.eloraLabelShadow(), // ELORAFOX
                ),
"""),
        ("""            maxLines = maxTitleLines,
""", """            maxLines = app.elorafox.browser.home.eloraLabelLines(title, maxTitleLines), // ELORAFOX
            autoSize = app.elorafox.browser.home.eloraLabelSize(title), // ELORAFOX
"""),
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
        ("""                    color = topSiteColors.titleTextColor,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    style = FirefoxTheme.typography.caption.copy(fontWeight = FontWeight.W700),
""", """                    color = eloraLabelColor(topSiteColors.titleTextColor), // ELORAFOX
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    style =
                        FirefoxTheme.typography.caption.copy(
                            fontWeight = FontWeight.W700,
                            shadow = eloraLabelShadow(), // ELORAFOX
                        ),
"""),
        ("""import org.mozilla.fenix.home.topsites.TopSiteItemLayout
""", """import app.elorafox.browser.home.eloraLabelColor
import app.elorafox.browser.home.eloraLabelShadow
import org.mozilla.fenix.home.topsites.TopSiteItemLayout
"""),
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
    # --- "Add to homepage" suggests EloraFox's own sites, with bundled icons (see EloraPopularSites.kt) ---
    FENIX + "home/ui/Homepage.kt": [
        ("""private const val POPULAR_SITES_TO_SHOW = 8
""", ""),
        ("""private fun observePopularSites(topSites: List<TopSite>?): List<PopularSite> {
    val merinoManifestProvider = components.core.merinoManifestProvider
    val popularSites by
        produceState(
            initialValue = emptyList(),
            key1 = merinoManifestProvider,
            key2 = topSites,
        ) {
            value =
                withContext(Dispatchers.IO) {
                    merinoManifestProvider
                        .getTopDomains(
                            limit = POPULAR_SITES_TO_SHOW,
                            excludedDomains =
                                topSites.orEmpty().mapNotNullTo(mutableSetOf()) {
                                    it.url.toUri().hostWithoutCommonPrefixes
                                },
                        )
                        .map { it.toPopularSite() }
                }
        }
    return popularSites
}
""", """private fun observePopularSites(topSites: List<TopSite>?): List<PopularSite> =
    remember(topSites) { // ELORAFOX
        EloraPopularSites.suggestions(
            excludedHosts = topSites.orEmpty().mapNotNullTo(mutableSetOf()) { it.url.toUri().hostWithoutCommonPrefixes }
        )
    }
"""),
        ("""import androidx.core.net.toUri
""", """import androidx.core.net.toUri
import app.elorafox.browser.home.EloraPopularSites
"""),
    ],
    TOP_SITES + "middleware/ShortcutsMiddleware.kt": [
        ("""                        withContext(ioDispatcher) {
                            merinoManifestProvider
                                .getTopDomains(
                                    limit = POPULAR_SITES_LIMIT,
                                    excludedDomains =
                                        topSites.mapNotNullTo(mutableSetOf()) {
                                            it.url.toUri().hostWithoutCommonPrefixes
                                        },
                                )
                                .map { it.toPopularSite() }
                        }
""", """                        EloraPopularSites.suggestions( // ELORAFOX
                            excludedHosts =
                                topSites.mapNotNullTo(mutableSetOf()) { it.url.toUri().hostWithoutCommonPrefixes }
                        )
"""),
        ("""import androidx.core.net.toUri
""", """import androidx.core.net.toUri
import app.elorafox.browser.home.EloraPopularSites
"""),
    ],
    TOP_SITES + "TopSitesFavicon.kt": [
        ("""        else -> TopSitesFavicon.ImageUrl(imageUrl = null)
""", """        else -> // ELORAFOX
            EloraPopularSites.iconFor(topSite.url)?.let { TopSitesFavicon.Drawable(it) }
                ?: TopSitesFavicon.ImageUrl(imageUrl = null)
"""),
        ("""import androidx.annotation.DrawableRes
""", """import androidx.annotation.DrawableRes
import app.elorafox.browser.home.EloraPopularSites
"""),
    ],
    TOP_SITES + "ui/PopularSites.kt": [
        ("""            maxLines = 2,
""", """            maxLines = eloraLabelLines(site.title, 2), // ELORAFOX
            autoSize = eloraLabelSize(site.title),
"""),
        ("""                Favicon(
                    url = url,
                    size = TOP_SITES_FAVICON_SIZE.dp,
                    imageUrl = imageUrl,
                )
""", """                val eloraIcon = remember(url) { EloraPopularSites.iconFor(url) } // ELORAFOX
                if (eloraIcon != null) {
                    Favicon(imageResource = eloraIcon, size = TOP_SITES_FAVICON_SIZE.dp)
                } else {
                    Favicon(
                        url = url,
                        size = TOP_SITES_FAVICON_SIZE.dp,
                        imageUrl = imageUrl,
                    )
                }
"""),
        ("""import mozilla.components.compose.base.annotation.FlexibleWindowLightDarkPreview
""", """import app.elorafox.browser.home.EloraPopularSites
import app.elorafox.browser.home.eloraLabelLines
import app.elorafox.browser.home.eloraLabelSize
import mozilla.components.compose.base.annotation.FlexibleWindowLightDarkPreview
"""),
    ],
}
