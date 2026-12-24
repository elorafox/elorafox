/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.home

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import app.elorafox.browser.ui.EloraGrain
import app.elorafox.browser.ui.hue
import app.elorafox.browser.ui.isPureBlack
import java.lang.ref.SoftReference
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mozilla.fenix.R

private const val GLASS_ALPHA = 0.16f
private const val GLASS_BORDER_ALPHA = 0.28f
private const val BACKDROP_TINT = 0.32f
private const val LABEL_SHADOW_ALPHA = 0.7f

/** The lake's purple, as the menu sees it. */
private const val DUSK_HUE = 281f
private const val NAME_SATURATION = 0.7f
private const val NAME_ON_DARK = 0.86f
private const val NAME_ON_LIGHT = 0.19f
private const val HALF = 0.5f
private const val QUIET_ALPHA = 0.84f

/** ELORAFOX: the shape of the homepage's shortcut tiles. */
val EloraTileShape = RoundedCornerShape(18.dp)

/** ELORAFOX: whether the mountain lake is behind the content, so that panels on it can be frosted glass. */
val LocalEloraDusk = compositionLocalOf { false }

/** The size of the picture elora_dusk. */
private const val DUSK_WIDTH = 1080f
private const val DUSK_HEIGHT = 2376f

/** The last big picture, so coming back to the homepage doesn't load it again. */
private object DuskPicture {
    private var key = 0
    private var picture = SoftReference<ImageBitmap>(null)

    fun cached(newKey: Int): ImageBitmap? = picture.get()?.takeIf { key == newKey }

    suspend fun load(resources: Resources, newKey: Int): ImageBitmap? =
        withContext(Dispatchers.IO) {
                BitmapFactory.decodeResource(resources, R.drawable.elora_dusk, options(resources))?.asImageBitmap()
            }
            ?.also {
                key = newKey
                picture = SoftReference(it)
            }

    /** Makes the picture only as big as this screen needs: in full it takes 10 MB of memory. */
    private fun options(resources: Resources): BitmapFactory.Options {
        val screen = resources.displayMetrics
        val scale = maxOf(screen.widthPixels / DUSK_WIDTH, screen.heightPixels / DUSK_HEIGHT)
        return BitmapFactory.Options().apply {
            if (scale < 1f) {
                inDensity = DUSK_WIDTH.toInt()
                inTargetDensity = ceil(DUSK_WIDTH * scale).toInt()
            }
        }
    }
}

private const val BLUR_MS = 350

/** How much the lake is blurred, from 0 to 1. */
private var duskBlur by mutableFloatStateOf(0f)

/** ELORAFOX: blurs the lake behind the homepage while [isTyping], so that the text is all there is to look at. */
@Composable
fun EloraBlurDusk(isTyping: Boolean) {
    val blur by animateFloatAsState(if (isTyping) 1f else 0f, tween(BLUR_MS), label = "blur")
    LaunchedEffect(Unit) { snapshotFlow { blur }.collect { duskBlur = it } }
    DisposableEffect(Unit) { onDispose { duskBlur = 0f } }
}

/** How high the screen is without a keyboard, for each width. The keyboard can shrink the window. */
private object DuskArea {
    private val heights = mutableMapOf<Float, Float>()

    /** The place for the picture in a window of the size [window], so that the keyboard doesn't move it. */
    fun of(window: Size): Size {
        val height = maxOf(window.height, heights[window.width] ?: 0f)
        heights[window.width] = height
        return Size(window.width, height)
    }
}

/**
 * ELORAFOX: the homepage's background, a mountain lake at dusk, or just black in the pure black theme.
 * Until the picture is loaded, its tiny blurred copy shows.
 */
@Composable
fun EloraDuskBackground(modifier: Modifier = Modifier) {
    if (MaterialTheme.colorScheme.isPureBlack) {
        Box(modifier.fillMaxSize().background(Color.Black))
        return
    }
    val resources = LocalResources.current
    val configuration = LocalConfiguration.current
    val key = 31 * configuration.uiMode + configuration.orientation
    val blurred = ImageBitmap.imageResource(R.drawable.elora_dusk_blurred)
    val cached = remember(key) { DuskPicture.cached(key) }
    val picture by produceState(cached, key) { if (value == null) value = DuskPicture.load(resources, key) }
    val fade by animateFloatAsState(if (picture == null) 0f else 1f, label = "dusk")

    Box(
        modifier.fillMaxSize().clipToBounds().drawBehind {
            val area = DuskArea.of(size)
            if (fade < 1f) drawDusk(blurred, area)
            if (duskBlur < 1f) picture?.let { drawDusk(it, area, alpha = fade) }
            if (duskBlur > 0f) drawDusk(blurred, area, alpha = duskBlur)
        }
    )
}

/**
 * ELORAFOX: frosted glass: shows the blurred background behind this element.
 *
 * @param color The color of the glass. Where the lake isn't behind it, this is simply the background.
 * @param cover How much of the lake the color hides, from 0 to 1.
 */
@Composable
fun Modifier.eloraGlass(shape: Shape, color: Color, cover: Float = GLASS_ALPHA): Modifier {
    if (!LocalEloraDusk.current) return clip(shape).background(color)

    val blurred = ImageBitmap.imageResource(R.drawable.elora_dusk_blurred)
    var place by remember { mutableStateOf(Offset.Zero) }
    var screen by remember { mutableStateOf(Size.Zero) }
    return onGloballyPositioned {
            place = it.positionInRoot()
            screen = DuskArea.of(it.findRootCoordinates().size.toSize())
        }
        .clip(shape)
        .drawBehind {
            drawDusk(blurred, screen, -place)
            drawRect(color.copy(alpha = cover))
            drawRect(EloraGrain)
        }
        .border(1.dp, Color.White.copy(alpha = GLASS_BORDER_ALPHA), shape)
}

/** ELORAFOX: the color of a small text right on the lake, which has light and dark parts, or else just [color]. */
@Composable
fun eloraLabelColor(color: Color): Color = if (LocalEloraDusk.current) Color.White else color

/**
 * ELORAFOX: the color of the name on the homepage: the same as the words of the menu there, see EloraGlass. On a
 * background that isn't EloraFox's own, it is [color].
 */
@Composable
fun eloraNameColor(color: Color?): Color {
    val scheme = MaterialTheme.colorScheme
    val lightness = if (scheme.onSurface.luminance() > HALF) NAME_ON_DARK else NAME_ON_LIGHT
    return when {
        scheme.isPureBlack -> Color.hsl(scheme.primary.hue(), NAME_SATURATION, lightness)
        LocalEloraDusk.current -> Color.hsl(DUSK_HUE, NAME_SATURATION, lightness)
        else -> color ?: scheme.onSurface
    }
}

/** ELORAFOX: the theme's colors with the words of the menu, for frosted glass on the lake. */
@Composable
fun eloraDuskScheme(): ColorScheme {
    val scheme = MaterialTheme.colorScheme
    if (!LocalEloraDusk.current) return scheme
    val text = eloraNameColor(null)
    return scheme.copy(onSurface = text, onBackground = text, onSurfaceVariant = text.copy(alpha = QUIET_ALPHA))
}

/** ELORAFOX: goes with [eloraLabelColor]: makes the text readable on the light parts of the lake, too. */
@Composable
fun eloraLabelShadow(): Shadow? =
    if (LocalEloraDusk.current) {
        Shadow(Color.Black.copy(alpha = LABEL_SHADOW_ALPHA), blurRadius = with(LocalDensity.current) { 4.dp.toPx() })
    } else {
        null
    }

/** ELORAFOX: a one-word name ("OpenStreetMap") stays on one line instead of being cut in the middle of the word. */
fun eloraLabelLines(title: String, lines: Int): Int = if (' ' in title.trim()) lines else 1

/** ELORAFOX: goes with [eloraLabelLines]: a one-word name gets a little smaller when it is too wide. */
fun eloraLabelSize(title: String): TextAutoSize? =
    if (' ' in title.trim()) null else TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp, stepSize = 0.5.sp)

/** ELORAFOX: the blurred lake as the background of a whole screen, calm enough to put anything on. */
@Composable
fun Modifier.eloraDuskBackdrop(color: Color): Modifier {
    if (MaterialTheme.colorScheme.isPureBlack) return background(Color.Black)
    val blurred = ImageBitmap.imageResource(R.drawable.elora_dusk_blurred)
    return drawBehind {
        drawDusk(blurred, DuskArea.of(size))
        drawRect(color.copy(alpha = BACKDROP_TINT))
        drawRect(EloraGrain)
    }
}

/** Fills [area] with [image] like a wallpaper: centered, on the bottom edge, and cropped where it doesn't fit. */
private fun DrawScope.drawDusk(image: ImageBitmap, area: Size, offset: Offset = Offset.Zero, alpha: Float = 1f) {
    val scale = maxOf(area.width / image.width, area.height / image.height)
    val width = image.width * scale
    val height = image.height * scale
    drawImage(
        image,
        dstOffset =
            IntOffset(
                ((area.width - width) / 2 + offset.x).roundToInt(),
                (area.height - height + offset.y).roundToInt(),
            ),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        alpha = alpha,
    )
}
