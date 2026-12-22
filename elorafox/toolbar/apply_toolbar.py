#!/usr/bin/env python3
"""ELORAFOX: put Home, Back, Forward and Reload on the phone toolbar.

Usage: apply_toolbar.py <gecko>/mobile/android

Firefox only shows Back, Forward and Reload on screens wider than 600dp. This
shows them on phones too, adds Home, and adds a switch for each of them under
Settings > Customize. The switches' text and keys are in the Fenix overlay
(res/values/elorafox_toolbar.xml).

Each edit looks for an exact piece of Firefox's code. If one is gone, nothing
is written and the script stops with an error. Running it twice is harmless.
"""
import sys
from pathlib import Path

FENIX = "fenix/app/src/main/java/org/mozilla/fenix/"
COMPOSE = "android-components/components/compose/browser-toolbar/src/main/java/mozilla/components/compose/browser/toolbar/"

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
    # --- The buttons on the homepage (only useful when it is part of a tab's history) ---
    FENIX + "home/toolbar/BrowserToolbarMiddleware.kt": [
        ("""                HomeToolbarActionConfig(HomeToolbarAction.Back) {
                    isWideScreen() && settings.enableHomepageAsNewTab
                },
                HomeToolbarActionConfig(HomeToolbarAction.Forward) {
                    isWideScreen() && settings.enableHomepageAsNewTab
                },
""", """                HomeToolbarActionConfig(HomeToolbarAction.Back) {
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
        ("""import androidx.compose.material3.HorizontalDivider
""", """import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
"""),
        ("""import androidx.compose.runtime.Composable
""", """import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
}


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    android = Path(sys.argv[1])
    results = {}
    for name, edits in EDITS.items():
        path = android / name
        text = path.read_text(encoding="utf-8")
        for old, new in edits:
            if text.count(new) == 1:
                continue  # already applied
            if text.count(old) != 1:
                sys.exit(f"ERROR: apply_toolbar.py: expected 1 match in {path.name}, "
                         f"found {text.count(old)}, for:\n{old}")
            text = text.replace(old, new)
        results[path] = text
    for path, text in results.items():
        if text != path.read_text(encoding="utf-8"):
            path.write_text(text, encoding="utf-8")
            print(f"Toolbar: changed {path.name}")


if __name__ == "__main__":
    main()
