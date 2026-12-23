/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.theme

import android.app.Activity
import android.content.Context
import androidx.core.graphics.drawable.toDrawable
import kotlin.math.roundToInt
import mozilla.components.compose.base.theme.EloraAccent
import mozilla.components.compose.base.theme.Theme
import mozilla.components.compose.base.theme.hueAndStrength
import mozilla.components.support.ktx.android.content.getColorFromAttr
import org.mozilla.fenix.HomeActivity
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components

/** How the overlays in elora_custom_accents.xml are made, see CUSTOM_HUES and CUSTOM_STRENGTHS in accents.py. */
private const val HUES = 24
private const val STRENGTHS = 2
private const val GRAY_BELOW = 0.29
private const val STRONG_FROM = 0.8
private const val FULL_CIRCLE = 360

/**
 * ELORAFOX: the accent color chosen in Settings > Appearance.
 *
 * Screens made with Compose follow [EloraAccent.current] at once. The older ones take their colors from the activity's
 * theme when they open, so the accent is laid over that theme too. Private tabs keep their own colors.
 */
object EloraAccents {

    /** Reads the saved accent. */
    fun load(context: Context) {
        EloraAccent.current = EloraAccent.of(context.components.settings.eloraAccent)
    }

    /** Lays the accent over the theme of [activity]. */
    fun applyTo(activity: Activity, theme: Theme) {
        val isBlack = theme == Theme.Oled
        if (theme != Theme.Private) activity.theme.applyStyle(EloraAccent.current.style(activity, isBlack), true)
    }

    /** Saves [accent] and recolors the app, without opening the screen again. */
    fun choose(activity: HomeActivity, accent: EloraAccent) {
        activity.components.settings.eloraAccent = accent.id
        EloraAccent.current = accent
        applyTo(activity, activity.themeManager.currentTheme)
        activity.window.setBackgroundDrawable(activity.getColorFromAttr(android.R.attr.windowBackground).toDrawable())
    }

    private fun EloraAccent.style(context: Context, isBlack: Boolean): Int =
        when (this) {
            EloraAccent.Purple -> if (isBlack) R.style.EloraAccent_Purple_Black else R.style.EloraAccent_Purple
            EloraAccent.Blue -> if (isBlack) R.style.EloraAccent_Blue_Black else R.style.EloraAccent_Blue
            EloraAccent.Green -> if (isBlack) R.style.EloraAccent_Green_Black else R.style.EloraAccent_Green
            EloraAccent.Orange -> if (isBlack) R.style.EloraAccent_Orange_Black else R.style.EloraAccent_Orange
            EloraAccent.Pink -> if (isBlack) R.style.EloraAccent_Pink_Black else R.style.EloraAccent_Pink
            EloraAccent.Beige -> if (isBlack) R.style.EloraAccent_Beige_Black else R.style.EloraAccent_Beige
            EloraAccent.Gray -> if (isBlack) R.style.EloraAccent_Gray_Black else R.style.EloraAccent_Gray
            else -> nearestStyle(context, isBlack)
        }

    /** Themes can't have colors made on the phone. For the user's own color, accents.py made some to choose from. */
    private fun EloraAccent.nearestStyle(context: Context, isBlack: Boolean): Int {
        val (hue, strength) = hueAndStrength()
        val index =
            if (strength < GRAY_BELOW) {
                0
            } else {
                val step = (hue / FULL_CIRCLE * HUES).roundToInt() % HUES
                1 + step * STRENGTHS + if (strength < STRONG_FROM) 0 else 1
            }
        val styles =
            context.resources.obtainTypedArray(
                if (isBlack) R.array.elora_custom_accents_black else R.array.elora_custom_accents
            )
        return styles.getResourceId(index, 0).also { styles.recycle() }
    }
}
