/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.random.Random

private const val GRAIN_SIZE = 96
private const val GRAIN_ALPHA = 10

/** ELORAFOX: the fine grain of frosted glass, drawn over a blurred picture. It also hides color steps in it. */
internal val EloraGrain: ShaderBrush by lazy {
    val random = Random(GRAIN_SIZE)
    val pixels =
        IntArray(GRAIN_SIZE * GRAIN_SIZE) {
            val shade = if (random.nextBoolean()) AndroidColor.WHITE else AndroidColor.BLACK
            shade and 0x00FFFFFF or (random.nextInt(GRAIN_ALPHA) shl 24)
        }
    val bitmap = Bitmap.createBitmap(pixels, GRAIN_SIZE, GRAIN_SIZE, Bitmap.Config.ARGB_8888)
    ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}
