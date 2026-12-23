/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.base.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val CUSTOM = "custom:"
private const val HEX_LENGTH = 6
private const val HEX = 16
private const val OPAQUE = 0xFF000000
private const val RGB = 0xFFFFFF

/** The same as in accents.py: how colorful the primary color is where the strength is 1. */
private const val FULL_CHROMA = 0.19
private const val MAX_STRENGTH = 1.25

private const val READABLE_CONTRAST = 4.5f
private const val LIGHTNESS_STEP = 0.01

/** The tertiary colors, which mark Advanced mode. They stay as far from the accent as they are from blue. */
private val plum = setOf(0x6E4F7E, 0xF3DAFF, 0x3B2148, 0xE3BFF5, 0x3A2A45, 0xCDA5E8)

/** ELORAFOX: an accent in a color of the user's own, worked out in the same way as the ones in accents.py. */
fun customEloraAccent(color: Color): EloraAccent {
    val blue = EloraAccent.Blue
    val blueHue = Oklch.of(blue.light.primary).hue
    val chosen = Oklch.of(color)
    val strength = (chosen.chroma / FULL_CHROMA).coerceAtMost(MAX_STRENGTH)

    fun turn(old: Color): Color {
        val tone = Oklch.of(old)
        val shift = if (old.toArgb() and RGB in plum) tone.hue - blueHue else 0.0
        return Oklch(tone.lightness, tone.chroma * strength, chosen.hue + shift).toColor(old.alpha)
    }

    // The color itself, or the lightest shade of it that is readable on the page and below white text
    val behind = turn(blue.light.surfaceContainerHigh)
    var primary = color
    var lightness = chosen.lightness
    while (contrast(primary, behind) < READABLE_CONTRAST && lightness > 0) {
        lightness -= LIGHTNESS_STEP
        primary = Oklch(lightness, chosen.chroma, chosen.hue).toColor()
    }

    return EloraAccent(
        id = CUSTOM + color.toHex(),
        dot = color,
        page = blue.page.mapped(::turn),
        light = blue.light.mapped(::turn, primary),
        dark = blue.dark.mapped(::turn),
        gradients = blue.gradients.mapValues { turn(it.value) },
    )
}

/** The accent that was saved as [id], or null if that isn't a color of the user's own. */
internal fun customEloraAccent(id: String): EloraAccent? =
    if (id.startsWith(CUSTOM)) colorFromHex(id.removePrefix(CUSTOM))?.let { customEloraAccent(it) } else null

/** Whether this is a color of the user's own. */
val EloraAccent.isCustom: Boolean
    get() = id.startsWith(CUSTOM)

/** The color as RRGGBB. */
fun Color.toHex(): String = (toArgb() and RGB).toString(HEX).padStart(HEX_LENGTH, '0').uppercase()

/** The color written as RRGGBB, with or without # before it, or null if it isn't one. */
fun colorFromHex(text: String): Color? =
    text
        .removePrefix("#")
        .takeIf { code -> code.length == HEX_LENGTH && code.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' } }
        ?.let { Color(OPAQUE or it.toLong(HEX)) }

/** The hue in degrees and the strength, as accents.py counts them. */
fun EloraAccent.hueAndStrength(): Pair<Double, Double> {
    val color = Oklch.of(dot)
    val degrees = Math.toDegrees(color.hue)
    return (if (degrees < 0) degrees + FULL_CIRCLE else degrees) to color.chroma / FULL_CHROMA
}

private const val FULL_CIRCLE = 360.0

private fun contrast(one: Color, other: Color): Float {
    val first = one.luminance() + 0.05f
    val second = other.luminance() + 0.05f
    return maxOf(first, second) / minOf(first, second)
}

/** A color by lightness, colorfulness and hue, all as the eye sees them. The same formulas as in accents.py. */
@Suppress("MagicNumber")
private class Oklch(val lightness: Double, val chroma: Double, val hue: Double) {

    /** The color, with less chroma if the screen can't show it. */
    fun toColor(alpha: Float = 1f): Color {
        var rest = chroma
        while (true) {
            val a = rest * cos(hue)
            val b = rest * sin(hue)
            val l = cube(lightness + .3963377774 * a + .2158037573 * b)
            val m = cube(lightness - .1055613458 * a - .0638541728 * b)
            val s = cube(lightness - .0894841775 * a - 1.2914855480 * b)
            val rgb =
                listOf(
                    4.0767416621 * l - 3.3077115913 * m + .2309699292 * s,
                    -1.2684380046 * l + 2.6097574011 * m - .3413193965 * s,
                    -.0041960863 * l - .7034186147 * m + 1.7076147010 * s,
                )
            if (rest < .001 || rgb.all { it in -.0005..1.0005 }) {
                val (red, green, blue) = rgb.map { encoded(it.coerceIn(0.0, 1.0)).toFloat().coerceIn(0f, 1f) }
                return Color(red, green, blue, alpha)
            }
            rest *= .97
        }
    }

    companion object {
        fun of(color: Color): Oklch {
            val r = linear(color.red)
            val g = linear(color.green)
            val b = linear(color.blue)
            val l = cbrt(.4122214708 * r + .5363325363 * g + .0514459929 * b)
            val m = cbrt(.2119034982 * r + .6806995451 * g + .1073969566 * b)
            val s = cbrt(.0883024619 * r + .2817188376 * g + .6299787005 * b)
            val x = 1.9779984951 * l - 2.4285922050 * m + .4505937099 * s
            val y = .0259040371 * l + .7827717662 * m - .8086757660 * s
            return Oklch(.2104542553 * l + .7936177850 * m - .0040720468 * s, hypot(x, y), atan2(y, x))
        }

        private fun cube(value: Double) = value * value * value

        private fun linear(value: Float): Double =
            if (value <= .04045f) value / 12.92 else Math.pow((value + .055) / 1.055, 2.4)

        private fun encoded(value: Double): Double =
            if (value <= .0031308) 12.92 * value else 1.055 * Math.pow(value, 1 / 2.4) - .055
    }
}
