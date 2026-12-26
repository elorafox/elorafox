"""ELORAFOX: a rare crash of Android itself, a few seconds after the start.

Before Android 12L, a phone may still draw with a website's surface that the app has let go of. When the memory was
cleaned up at that very moment, the surface was gone and Android closed the app. EloraFox keeps such a view for half a
minute longer, until nothing draws with it any more. Test: start the app on Android 11 and force a cleanup with
`kill -10 <pid>` every 0.3 seconds. Without this it crashed in `SurfaceView.positionLost` in 3 of 17 starts. Crashes in
the thread "Profile Saver" come from the test itself.
"""
from paths import FENIX

EDITS = {
    FENIX + "HomeActivity.kt": [
        ("""                                actionSorter = ::actionSorter,
                            )
                    }
                    .asView()
""", """                                actionSorter = ::actionSorter,
                            )
                    }
                    .asView()
                    .also { app.elorafox.browser.ui.keepAfterDetach(it) } // ELORAFOX: see stability.py
"""),
    ],
}
