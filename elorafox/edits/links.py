"""ELORAFOX: no question about opening a link in EloraFox itself.

With several browsers on the phone and none of them the default, Firefox looks at the first app that can open the link.
Browsers are skipped, but the list of browsers leaves out the app itself: Mozilla's own apps are only in it because
their names are written there. If EloraFox came first, it asked "Open this link in EloraFox app?" for every link from
another app, and the page didn't load until that was answered. Found on a TV box with EloraFox, Via and Fennec.
"""
from paths import APP_LINKS

EDITS = {
    APP_LINKS + "AppLinksUseCases.kt": [
        ("""                    installedBrowsers().isInstalled(packageName)
""", """                    // ELORAFOX: see links.py
                    packageName == context.packageName || installedBrowsers().isInstalled(packageName)
"""),
    ],
}
