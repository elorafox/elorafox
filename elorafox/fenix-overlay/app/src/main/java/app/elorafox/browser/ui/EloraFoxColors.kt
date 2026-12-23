/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.ui

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asComposeColorFilter
import kotlin.math.cos
import kotlin.math.sin
import mozilla.components.compose.base.theme.EloraAccent
import mozilla.components.compose.base.theme.hueAndStrength

private const val MAX_STRENGTH = 1.15f

/**
 * ELORAFOX: turns the purple pictures of the fox (elora_logo, elora_home and elora_about) into the color of this
 * accent, or null if they have it already.
 */
fun EloraAccent.foxFilter(): ColorMatrixColorFilter? {
    if (this == EloraAccent.Purple) return null
    val turn = Math.toRadians((dot.hue() - EloraAccent.Purple.dot.hue()).toDouble())
    val strength = (hueAndStrength().second / EloraAccent.Purple.hueAndStrength().second).toFloat()
    val matrix = ColorMatrix().apply { setSaturation(strength.coerceAtMost(MAX_STRENGTH)) }
    matrix.preConcat(hueRotation(cos(turn).toFloat(), sin(turn).toFloat()))
    return ColorMatrixColorFilter(matrix)
}

/** [foxFilter] of the current accent, for pictures in Compose. */
@Composable
fun eloraFoxFilter(): ColorFilter? {
    val accent = EloraAccent.current
    return remember(accent) { accent.foxFilter()?.asComposeColorFilter() }
}

/** The same as hue-rotate in CSS: it changes the hue, and keeps how bright a color looks. */
@Suppress("MagicNumber")
private fun hueRotation(cos: Float, sin: Float): ColorMatrix {
    val red = 0.213f
    val green = 0.715f
    val blue = 0.072f
    return ColorMatrix(
        floatArrayOf(
            red + cos * (1 - red) - sin * red,
            green - cos * green - sin * green,
            blue - cos * blue + sin * (1 - blue),
            0f,
            0f,
            red - cos * red + sin * 0.143f,
            green + cos * (1 - green) + sin * 0.140f,
            blue - cos * blue - sin * 0.283f,
            0f,
            0f,
            red - cos * red - sin * (1 - red),
            green - cos * green + sin * green,
            blue + cos * (1 - blue) + sin * blue,
            0f,
            0f,
            0f,
            0f,
            0f,
            1f,
            0f,
        )
    )
}
