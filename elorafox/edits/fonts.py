# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.
"""Poppins in the few places that ask for Android's font themselves. The rest is in theme/apply_theme.py."""

from paths import FENIX

EDITS = {
    FENIX + "addons/AddonsManagementFragment.kt": [
        ("""        val sectionsTypeFace =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Typeface.create(Typeface.DEFAULT, FONT_WEIGHT_MEDIUM, false)
            } else {
                Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
""", """        // ELORAFOX: in Poppins
        val poppins =
            androidx.core.content.res.ResourcesCompat.getFont(
                context,
                mozilla.components.compose.base.R.font.elora_poppins,
            )
        val sectionsTypeFace =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Typeface.create(poppins, FONT_WEIGHT_MEDIUM, false)
            } else {
                Typeface.create(poppins, Typeface.BOLD)
            }
"""),
    ],
    FENIX + "trackingprotection/TrackersBlockedCard.kt": [
        ("""            fontFamily = FontFamily.Default,
""", """            fontFamily = mozilla.components.compose.base.theme.EloraFontFamily, // ELORAFOX
"""),
    ],
}
