"""ELORAFOX: two crashes that come from Android or the device.

1. A rare crash of Android itself, a few seconds after the start. Before Android 12L, a phone may still draw with a website's surface that the app has let go of. When the memory was
cleaned up at that very moment, the surface was gone and Android closed the app. EloraFox keeps such a view for half a
minute longer, until nothing draws with it any more. Test: start the app on Android 11 and force a cleanup with
`kill -10 <pid>` every 0.3 seconds. Without this it crashed in `SurfaceView.positionLost` in 3 of 17 starts. Crashes in
the thread "Profile Saver" come from the test itself.

2. A crash at every start on devices whose key storage is broken (found on a 32-bit TV box, an X96 X4 Pro, where making
a key fails with "Keystore operation failed"). Firefox encrypts the sign-in for sync with such a key, and asks for it
even if sync is never used. There, EloraFox uses Firefox's own unencrypted storage for it, inside the app's private
folder, which other apps can't read. Firefox does the same for the key of saved passwords, on every device.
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
    FENIX + "components/BackgroundServices.kt": [
        ("""                    add(DeviceCapability.CLOSE_TABS)
                },
        )
""", """                    add(DeviceCapability.CLOSE_TABS)
                },
            // ELORAFOX: see stability.py
            secureStateAtRest = app.elorafox.browser.components.canEncryptAccount(context),
        )
"""),
    ],
}
