/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.ColorUtils

private const val HALF = 0.5f

/** How much of the glass's color covers the blur. It goes up only where the text would be hard to read. */
private const val CLEAR_ALPHA = 0.14f
private const val MAX_ALPHA = 0.8f
private const val ALPHA_STEP = 0.02f
private const val READABLE_CONTRAST = 4.6f

private val LIGHT_SHADES = listOf(0.74f, 0.8f, 0.86f, 0.9f)
private val DARK_SHADES = listOf(0.42f, 0.32f, 0.26f, 0.19f)
private const val TEXT_SATURATION = 0.7f
private const val QUIET_ALPHA = 0.84f
private const val LINE_ALPHA = 0.16f
private const val BUTTON_ALPHA = 0.1f

/** Pages with a lot of text get a bit more cover, and their glass is a bit deeper than the theme's background. */
private const val PAGE_CLEAR_ALPHA = 0.3f
private const val PAGE_CONTRAST = 5.5f
private const val PAGE_DEPTH = 0.3f

private val WARNING_ON_DARK = Color(0xFFFFB4AB)
private val WARNING_ON_LIGHT = Color(0xFF9C1C16)

/**
 * ELORAFOX: the colors of a frosted panel, made from what is behind it: the text takes on the hue of the page. It is
 * light in the dark theme and dark in the light one.
 *
 * @property hasLightText Whether the text is light and the glass dark, or the other way around.
 * @property text The color of the text.
 * @property film The color over the blurred picture, partly transparent.
 */
internal class EloraGlass
private constructor(private val hue: Float, val hasLightText: Boolean, behind: EloraBackdrop.Tones) {
    private val hardest = if (hasLightText) behind.lightest else behind.darkest

    @Suppress("MagicNumber") // saturation and lightness
    private val color = if (hasLightText) Color.hsl(hue, 0.4f, 0.05f) else Color.hsl(hue, 0.6f, 0.95f)

    /** The lightness from the most to the least colorful text. The last one is always good enough. */
    private val shades = if (hasLightText) LIGHT_SHADES else DARK_SHADES
    val text = shade(shades.drop(1))

    val film = clearestFilm(color, hardest, text, READABLE_CONTRAST, CLEAR_ALPHA)

    /** For icons and explanations: more colorful than [text] where that is readable, or else a bit fainter. */
    private val quietText =
        shades.first().let { Color.hsl(hue, TEXT_SATURATION, it) }.takeIf { it.isReadable() }
            ?: text.copy(alpha = QUIET_ALPHA)

    private fun shade(lightness: List<Float>): Color {
        val choices = lightness.map { Color.hsl(hue, TEXT_SATURATION, it) }
        return choices.firstOrNull { it.isReadable() } ?: choices.last()
    }

    private fun Color.isReadable() =
        contrastOf(this, color.copy(alpha = CLEAR_ALPHA).compositeOver(hardest), hasLightText) >= READABLE_CONTRAST

    /** The colors of [scheme], changed to go with this glass. */
    @Suppress("MagicNumber") // saturation and lightness
    fun colorsFrom(scheme: ColorScheme): ColorScheme {
        val accent = if (hasLightText) Color.hsl(hue, 0.85f, 0.82f) else Color.hsl(hue, 0.7f, 0.3f)
        val onAccent = if (hasLightText) Color.hsl(hue, 0.5f, 0.12f) else Color.White
        val button = text.copy(alpha = BUTTON_ALPHA)
        return scheme.copy(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent,
            onSecondary = onAccent,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = button,
            onTertiaryContainer = text,
            onSurface = text,
            onSurfaceVariant = quietText,
            surface = Color.Transparent,
            surfaceBright = button,
            surfaceContainer = button,
            surfaceContainerHigh = button,
            surfaceContainerHighest = button,
            outlineVariant = text.copy(alpha = LINE_ALPHA),
            error = if (hasLightText) WARNING_ON_DARK else WARNING_ON_LIGHT,
        )
    }

    companion object {
        /**
         * The clearest readable glass over [behind], in the [pageHue]. A page without any color gets the hue of the
         * accent.
         */
        fun over(behind: EloraBackdrop.Tones, pageHue: Float?, scheme: ColorScheme): EloraGlass {
            val hue = pageHue ?: scheme.primary.hue()
            return EloraGlass(hue, hasLightText = scheme.onSurface.luminance() > HALF, behind)
        }
    }
}

/**
 * ELORAFOX: a whole page of frosted glass over what was on the screen before it. It stays light or dark, as the theme.
 *
 * @property film The color over the blurred picture, partly transparent.
 * @property average How the glass looks on average, without transparency.
 */
internal class EloraPageGlass(val backdrop: EloraBackdrop, surface: Color, text: Color) {
    private val behind = backdrop.tones()
    private val isDark = text.luminance() > HALF

    val film: Color =
        clearestFilm(
            color = lerp(surface, if (isDark) Color.Black else Color.White, PAGE_DEPTH),
            behind = if (isDark) behind.lightest else behind.darkest,
            text = text,
            contrast = PAGE_CONTRAST,
            clear = PAGE_CLEAR_ALPHA,
        )
    val average: Color = film.compositeOver(behind.average)
}

/** ELORAFOX: what was on the screen when the menu was opened, for the pages that open from it. Null without blur. */
internal object EloraBehind {
    var backdrop: EloraBackdrop? by mutableStateOf(null)
}

/**
 * ELORAFOX: the color of the page on the screen. The bar with the address and the menu are both in this one, although
 * they are over different parts of the page. Whichever looked at the page last sets it.
 */
internal object EloraPageHue {
    /** In degrees, or null if there is hardly any color. */
    var value: Float? by mutableStateOf(null)
        private set

    /** Takes the hue of [page]. A tiny difference isn't worth a change. */
    fun follow(page: EloraBackdrop) {
        if (!value.isLikeHue(page.pageHue)) value = page.pageHue
    }
}

/**
 * ELORAFOX: whether this is the "Pure black" theme. It saves battery on OLED screens, where black pixels are off, so
 * nothing large may cover the black: no lake, and no glass on pages and the toolbar. Only the menu keeps its glass.
 */
val ColorScheme.isPureBlack: Boolean
    get() = surface == Color.Black

@Composable fun isPureBlackTheme(): Boolean = MaterialTheme.colorScheme.isPureBlack

/** Draws [glass] as the background of a whole page. */
internal fun Modifier.eloraPageGlass(glass: EloraPageGlass): Modifier = drawBehind {
    val picture = glass.backdrop.size
    val scale = maxOf(size.width / picture.width, size.height / picture.height)
    drawImage(
        glass.backdrop.image,
        dstSize = IntSize((picture.width * scale).toInt(), (picture.height * scale).toInt()),
    )
    drawRect(glass.film)
    drawRect(EloraGrain)
}

/** The same as [eloraPageGlass], for pages made of views. */
internal class EloraPageGlassDrawable(private val glass: EloraPageGlass) : Drawable() {
    private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
    private val place = RectF()

    override fun draw(canvas: Canvas) {
        val picture = glass.backdrop.size
        val scale = maxOf(bounds.width() / picture.width.toFloat(), bounds.height() / picture.height.toFloat())
        place.set(0f, 0f, picture.width * scale, picture.height * scale)
        place.offset(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.save()
        canvas.clipRect(bounds)
        canvas.drawBitmap(glass.backdrop.picture, null, place, smooth)
        canvas.drawColor(glass.film.toArgb())
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}

/** [color] with just enough cover over [behind] to make [text] easy to read. */
private fun clearestFilm(color: Color, behind: Color, text: Color, contrast: Float, clear: Float): Color {
    val isLight = text.luminance() > color.luminance()
    var alpha = clear
    while (alpha < MAX_ALPHA && contrastOf(text, color.copy(alpha = alpha).compositeOver(behind), isLight) < contrast) {
        alpha += ALPHA_STEP
    }
    return color.copy(alpha = alpha.coerceAtMost(MAX_ALPHA))
}

/** The contrast of [text], below 1 where a light text is on something even lighter, or a dark one on something darker. */
@Suppress("MagicNumber") // from the WCAG definition of contrast
private fun contrastOf(text: Color, behind: Color, isTextLight: Boolean): Float {
    val ofText = text.luminance() + 0.05f
    val ofBehind = behind.luminance() + 0.05f
    return if (isTextLight) ofText / ofBehind else ofBehind / ofText
}

/** The hue in degrees. */
internal fun Color.hue(): Float = FloatArray(3).also { ColorUtils.colorToHSL(toArgb(), it) }[0]
