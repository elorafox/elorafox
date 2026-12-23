/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.ui

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.createBitmap
import kotlin.math.abs

/** The picture is made this much smaller, which already blurs it and makes the rest fast. */
private const val SHRINK = 8

/** Three passes of this radius on the small picture look like a 24dp blur on the screen. */
private const val BLUR_RADIUS_DP = 24f
private const val BLUR_PASSES = 3
private const val RADIUS_TO_BOX = 0.58f

/** Blurring makes colors dull. This brings them back, as in colored glass. */
private const val COLOR_BOOST = 1.35f

private const val SAMPLE_STEP = 17
private const val IGNORED_SHARE = 0.08f
private const val HARDLY_COLORFUL = 0.05

/** Colors that differ by no more than this, out of 255, look the same. */
private const val SAME_COLOR = 6

/** Hues that differ by no more than this, in degrees, look the same. */
private const val SAME_HUE = 10f
private const val FULL_TURN = 360f

private const val OPAQUE_BLACK = 0xFF000000.toInt()

/**
 * ELORAFOX: a blurred picture of everything a window shows, web page included, to draw behind frosted panels.
 *
 * Android can blur behind a window itself, but phones often have that switched off. This works on all of them.
 *
 * @property picture The blurred picture, smaller than the window.
 * @property origin Where the window starts on the screen, in pixels.
 * @property size The size of the window, in pixels.
 * @property pageHue The hue of all colors on the page together, in degrees, or null if there is hardly any color. The
 *   picture itself may show only a part of the page.
 */
class EloraBackdrop
private constructor(internal val picture: Bitmap, val origin: IntOffset, val size: IntSize, val pageHue: Float?) {
    val image: ImageBitmap = picture.asImageBitmap()

    /**
     * What the colors in a part of the picture are like.
     *
     * @property darkest The darkest color, and [lightest] the lightest one. The outermost few percent don't count.
     * @property average All colors mixed.
     */
    class Tones(val darkest: Color, val lightest: Color, val average: Color)

    /** The colors in [area], which is in pixels of the screen, or null outside of the picture. */
    fun tones(area: IntRect): Tones? {
        val place = area.translate(-origin)
        val left = (place.left / SHRINK).coerceIn(0, picture.width)
        val top = (place.top / SHRINK).coerceIn(0, picture.height)
        val right = (place.right / SHRINK).coerceIn(left, picture.width)
        val bottom = (place.bottom / SHRINK).coerceIn(top, picture.height)
        return if (left == right || top == bottom) null else tonesIn(left, top, right - left, bottom - top)
    }

    /** Whether [other] looks nearly the same, so that changing to it isn't worth it. */
    internal fun isLike(other: EloraBackdrop): Boolean {
        if (picture.width != other.picture.width || picture.height != other.picture.height) return false
        val mine = picture.pixels()
        val theirs = other.picture.pixels()
        return mine.indices.step(SAMPLE_STEP).all { mine[it].isLike(theirs[it]) }
    }

    /** The colors in the whole picture. */
    fun tones(): Tones = tonesIn(0, 0, picture.width, picture.height)

    private fun tonesIn(left: Int, top: Int, width: Int, height: Int): Tones {
        val pixels = IntArray(width * height)
        picture.getPixels(pixels, 0, width, left, top, width, height)
        // The picture is blurred, so a few of its pixels say enough
        val colors = pixels.someColors()
        val fromDark = colors.sortedBy { it.luminance() }
        val skipped = (fromDark.size * IGNORED_SHARE).toInt()
        return Tones(
            darkest = fromDark[skipped],
            lightest = fromDark[fromDark.lastIndex - skipped],
            average = colors.mixed { 1f },
        )
    }

    companion object {
        private val worker by lazy { Handler(HandlerThread("EloraBackdrop").apply { start() }.looper) }
        private val main by lazy { Handler(Looper.getMainLooper()) }

        /** Takes the picture of [window] and gives it to [onReady] on the main thread, or never if it can't be taken. */
        fun capture(window: Window, onReady: (EloraBackdrop) -> Unit) {
            val view = window.decorView
            val size = IntSize(view.width, view.height)
            if (size.width < SHRINK || size.height < SHRINK) return

            val origin = IntArray(2).also(view::getLocationOnScreen)
            val density = view.resources.displayMetrics.density
            val pages = view.findSurfaces().map { surface ->
                // Web pages are drawn on a surface of their own, which is a hole in the window's picture
                val place = IntArray(2).also(surface::getLocationInWindow)
                PagePicture(
                    place = Rect(place[0], place[1], place[0] + surface.width, place[1] + surface.height),
                    bitmap = createBitmap(surface.width / SHRINK, surface.height / SHRINK),
                    surface = surface,
                )
            }

            fun finish(windowPicture: Bitmap) {
                val pixels = windowPicture.pixels()
                pages.filter { it.isTaken }.forEach { it.fillHole(pixels, windowPicture.width, windowPicture.height) }
                // The same as for the bar, if there is a web page
                val page = pages.filter { it.isTaken }.maxByOrNull { it.bitmap.height }
                val hue = (page?.bitmap?.pixels() ?: pixels).hue()
                val blurred = frosted(pixels, windowPicture.width, windowPicture.height, density)
                val backdrop = EloraBackdrop(blurred, IntOffset(origin[0], origin[1]), size, hue)
                main.post { onReady(backdrop) }
            }

            fun takeWindow() {
                val picture = createBitmap(size.width / SHRINK, size.height / SHRINK)
                copy({ PixelCopy.request(window, picture, it, worker) }) { isTaken -> if (isTaken) finish(picture) }
            }

            fun takePage(index: Int) {
                val page = pages.getOrNull(index) ?: return takeWindow()
                copy({ PixelCopy.request(page.surface, page.bitmap, it, worker) }) { isTaken ->
                    page.isTaken = isTaken
                    takePage(index + 1)
                }
            }
            takePage(0)
        }

        /**
         * Takes a picture of the web page in [engineView], from [edge] on and [height] high, for a bar next to it. It
         * is mirrored, so that the bar has the page's colors right where they meet.
         *
         * @param edge Where the bar ends and the page begins, in pixels from the top of the window.
         * @param isAtBottom Whether the bar is below the page.
         * @param onDone Gets the picture on the main thread, or null if it can't be taken.
         */
        fun captureEdge(
            engineView: View,
            edge: Int,
            height: Int,
            isAtBottom: Boolean,
            onDone: (EloraBackdrop?) -> Unit,
        ) {
            val surface = engineView.findSurfaces().firstOrNull() ?: return onDone(null)
            val start = edge - IntArray(2).also(surface::getLocationInWindow)[1] - if (isAtBottom) height else 0
            val area = Rect(0, start, surface.width, start + height)
            if (!area.intersect(0, 0, surface.width, surface.height) || area.height() < 2 * SHRINK) return onDone(null)

            val density = engineView.resources.displayMetrics.density
            // All of the page, for its hue
            val page = createBitmap(surface.width / SHRINK, surface.height / SHRINK)
            copy({ PixelCopy.request(surface, page, it, worker) }) { isTaken ->
                val backdrop =
                    if (isTaken) {
                        val pagePixels = page.pixels()
                        val rows = area.height() / SHRINK
                        val first = (area.top / SHRINK).coerceAtMost(page.height - rows) * page.width
                        val pixels = pagePixels.copyOfRange(first, first + rows * page.width).mirrored(page.width)
                        val blurred = frosted(pixels, page.width, rows, density)
                        EloraBackdrop(blurred, IntOffset.Zero, IntSize(area.width(), area.height()), pagePixels.hue())
                    } else {
                        null
                    }
                main.post { onDone(backdrop) }
            }
        }

        private fun copy(request: (PixelCopy.OnPixelCopyFinishedListener) -> Unit, onDone: (Boolean) -> Unit) {
            try {
                request { result -> onDone(result == PixelCopy.SUCCESS) }
            } catch (_: IllegalArgumentException) {
                onDone(false) // its surface is already gone
            }
        }

        private fun View.findSurfaces(): List<SurfaceView> =
            when {
                !isShown -> emptyList()
                this is SurfaceView -> listOfNotNull(takeIf { width >= SHRINK && height >= SHRINK && holder.surface.isValid })
                this is ViewGroup -> (0 until childCount).flatMap { getChildAt(it).findSurfaces() }
                else -> emptyList()
            }
    }
}

/** A few of these pixels, enough to tell what the picture is like. */
private fun IntArray.someColors(): List<Color> = filterIndexed { i, _ -> i % SAMPLE_STEP == 0 }.map { Color(it) }

/** The hue of the colorful ones of these pixels together, in degrees, or null if there is hardly any color. */
private fun IntArray.hue(): Float? {
    val colors = someColors()
    val colorfulness = colors.map { maxOf(it.red, it.green, it.blue) - minOf(it.red, it.green, it.blue) }
    return if (colorfulness.average() < HARDLY_COLORFUL) null else colors.mixed { colorfulness[it] }.hue()
}

/** Whether these hues, in degrees, look the same. Null is no color at all. */
internal fun Float?.isLikeHue(other: Float?): Boolean {
    if (this == null || other == null) return this == other
    val difference = abs(this - other)
    return minOf(difference, FULL_TURN - difference) <= SAME_HUE
}

/** The average of these colors, where [weight] says how much the color at an index counts. */
private fun List<Color>.mixed(weight: (Int) -> Float): Color {
    var red = 0f
    var green = 0f
    var blue = 0f
    var sum = 0f
    forEachIndexed { index, color ->
        val share = weight(index)
        red += color.red * share
        green += color.green * share
        blue += color.blue * share
        sum += share
    }
    return Color(red / sum, green / sum, blue / sum)
}

private class PagePicture(val place: Rect, val bitmap: Bitmap, val surface: SurfaceView) {
    @Volatile var isTaken = false

    /** Puts the page where [pixels], a picture of the window, has nothing. */
    fun fillHole(pixels: IntArray, width: Int, height: Int) {
        val page = bitmap.pixels()
        val left = place.left / SHRINK
        val top = place.top / SHRINK
        for (y in maxOf(0, top) until minOf(height, top + bitmap.height)) {
            for (x in maxOf(0, left) until minOf(width, left + bitmap.width)) {
                val index = y * width + x
                if (pixels[index] == 0 || pixels[index] == OPAQUE_BLACK) {
                    pixels[index] = page[(y - top) * bitmap.width + x - left]
                }
            }
        }
    }
}

private fun Bitmap.pixels() = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }

/** The same picture upside down. */
private fun IntArray.mirrored(width: Int) = IntArray(size) { this[size - width - it / width * width + it % width] }

/** Blurs [pixels], which is a picture made [SHRINK] times smaller, and brings its colors out. */
private fun frosted(pixels: IntArray, width: Int, height: Int, density: Float): Bitmap {
    val radius = BLUR_RADIUS_DP * density / SHRINK * RADIUS_TO_BOX
    blur(pixels, width, height, radius.toInt().coerceAtLeast(1))
    for (i in pixels.indices) pixels[i] = pixels[i].boosted()
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun blur(pixels: IntArray, width: Int, height: Int, radius: Int) {
    val other = IntArray(pixels.size)
    repeat(BLUR_PASSES) {
        // Each step also swaps rows and columns, so two of them blur both ways and turn the picture back
        blurRows(pixels, other, width, height, radius)
        blurRows(other, pixels, height, width, radius)
    }
}

/** Averages every pixel of [from] with its neighbours in the row and writes the result to [to], turned on its side. */
@Suppress("MagicNumber")
private fun blurRows(from: IntArray, to: IntArray, width: Int, height: Int, radius: Int) {
    val count = 2 * radius + 1
    for (y in 0 until height) {
        val row = y * width
        var red = 0
        var green = 0
        var blue = 0
        fun add(x: Int, sign: Int) {
            val pixel = from[row + x.coerceIn(0, width - 1)]
            red += sign * (pixel shr 16 and 0xFF)
            green += sign * (pixel shr 8 and 0xFF)
            blue += sign * (pixel and 0xFF)
        }
        for (x in -radius..radius) add(x, 1)
        for (x in 0 until width) {
            to[x * height + y] =
                OPAQUE_BLACK or (red / count shl 16) or (green / count shl 8) or (blue / count)
            add(x + radius + 1, 1)
            add(x - radius, -1)
        }
    }
}

@Suppress("MagicNumber")
private fun Int.isLike(other: Int): Boolean =
    listOf(16, 8, 0).all { abs((this shr it and 0xFF) - (other shr it and 0xFF)) <= SAME_COLOR }

@Suppress("MagicNumber")
private fun Int.boosted(): Int {
    val red = this shr 16 and 0xFF
    val green = this shr 8 and 0xFF
    val blue = this and 0xFF
    val gray = (red * 3 + green * 6 + blue) / 10
    fun boost(channel: Int) = (gray + (channel - gray) * COLOR_BOOST).toInt().coerceIn(0, 0xFF)
    return OPAQUE_BLACK or (boost(red) shl 16) or (boost(green) shl 8) or boost(blue)
}
