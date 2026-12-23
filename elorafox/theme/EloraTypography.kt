/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.base.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import mozilla.components.compose.base.R

/**
 * Poppins, EloraFox's typeface. Scripts it lacks fall back to the system font. There is no medium weight on purpose:
 * such text is set in the regular one, as in ArchiveTune.
 */
val EloraFontFamily =
    FontFamily(
        Font(R.font.elora_poppins_regular, FontWeight.Normal),
        Font(R.font.elora_poppins_semibold, FontWeight.SemiBold),
        Font(R.font.elora_poppins_bold, FontWeight.Bold),
    )

/** Material 3's default type scale, set in [EloraFontFamily]. */
internal val eloraTypography =
    Typography().run {
        copy(
            displayLarge = displayLarge.copy(fontFamily = EloraFontFamily),
            displayMedium = displayMedium.copy(fontFamily = EloraFontFamily),
            displaySmall = displaySmall.copy(fontFamily = EloraFontFamily),
            headlineLarge = headlineLarge.copy(fontFamily = EloraFontFamily),
            headlineMedium = headlineMedium.copy(fontFamily = EloraFontFamily),
            headlineSmall = headlineSmall.copy(fontFamily = EloraFontFamily),
            titleLarge = titleLarge.copy(fontFamily = EloraFontFamily),
            titleMedium = titleMedium.copy(fontFamily = EloraFontFamily),
            titleSmall = titleSmall.copy(fontFamily = EloraFontFamily),
            bodyLarge = bodyLarge.copy(fontFamily = EloraFontFamily),
            bodyMedium = bodyMedium.copy(fontFamily = EloraFontFamily),
            bodySmall = bodySmall.copy(fontFamily = EloraFontFamily),
            labelLarge = labelLarge.copy(fontFamily = EloraFontFamily),
            labelMedium = labelMedium.copy(fontFamily = EloraFontFamily),
            labelSmall = labelSmall.copy(fontFamily = EloraFontFamily),
        )
    }
