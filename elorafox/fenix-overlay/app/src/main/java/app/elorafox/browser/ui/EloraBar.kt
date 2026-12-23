/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import android.view.Window
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.createBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.coroutines.resume
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.compose.browser.toolbar.ui.LocalEloraAddressColor
import mozilla.components.concept.engine.EngineView
import mozilla.components.support.ktx.android.content.isEdgeToEdgeDisabled
import org.mozilla.fenix.theme.FirefoxTheme

/** Nearly as long as the time between two looks while scrolling, so that the colors flow. */
private const val FADE_MS = 500

/** A page is looked at this long after it changed, again and again, as it may still be loading or moving. */
private val AFTER_CHANGE_MS = listOf(60L, 300L, 700L, 1500L, 3000L)
private const val AFTER_SCROLLING_MS = 140L
private const val WHILE_SCROLLING_MS = 600L
private const val PICTURE_WAIT_MS = 1000L

private const val OPAQUE = 255

private val LocalBarColors = compositionLocalOf<ColorScheme?> { null }

/**
 * ELORAFOX: gives the bar with the address and the buttons the same glass as the menu: frosted, showing the web page next
 * to it, with text in the color of the whole page. Both follow the page when it is scrolled. The system's bar next to it,
 * with the clock or the navigation buttons, looks the same.
 *
 * @param colors The colors of the bar without glass.
 * @param window The window that the bar is in.
 * @param store Tells when another page is shown.
 * @param engineView Finds the web page.
 * @param isGlass Whether there is glass now. Otherwise the bar is solid.
 * @param isAtBottom Whether the bar is at the bottom of the screen.
 * @param coversSystemBar Whether the bar is right next to the system's bar.
 */
@Suppress("LongParameterList")
@Composable
fun EloraBar(
    colors: ColorScheme,
    window: Window,
    store: BrowserStore,
    engineView: () -> EngineView?,
    isGlass: Boolean,
    isAtBottom: Boolean,
    coversSystemBar: Boolean,
    content: @Composable () -> Unit,
) {
    @Suppress("NAME_SHADOWING") val isGlass = isGlass && !colors.isPureBlack
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val painter = remember { BarPainter() }
    var backdrop by remember { mutableStateOf(LastPage.pictureFor(store)?.also(EloraPageHue::follow)) }
    val isRemembered = remember { backdrop != null }

    if (isGlass) {
        LaunchedEffect(view, isAtBottom) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                followPage(store, engineView) { page ->
                    val new = view.takeEdgeOf(page, window, isAtBottom)
                    if (new != null) EloraPageHue.follow(new)
                    if (new != null && backdrop?.isLike(new) != true) {
                        backdrop = new
                        LastPage.remember(store, new)
                    }
                }
            }
        }
    }

    val hue = EloraPageHue.value
    val glass =
        remember(backdrop, hue, colors, isGlass) {
            backdrop?.takeIf { isGlass }?.let { it to EloraGlass.over(it.tones(), hue, colors) }
        }
    val systemBar = remember(window, isAtBottom) { SystemBarGlass(window, painter, view, isAtBottom) }
    if (glass != null && coversSystemBar) {
        DisposableEffect(systemBar) {
            systemBar.show()
            onDispose { systemBar.hide() }
        }
    }
    LaunchedEffect(glass) {
        if (glass == null) return@LaunchedEffect
        val isBack = painter.isEmpty && isRemembered
        painter.show(glass.first, glass.second.film.toArgb())
        if (coversSystemBar) systemBar.setColor(glass.second.film.compositeOver(glass.first.tones().average))
        animate(if (isBack) 1f else 0f, 1f, animationSpec = tween(FADE_MS)) { value, _ ->
            painter.progress = value
            systemBar.invalidateSelf()
        }
    }

    val barColors = remember(glass, colors) { glass?.second?.barColorsFrom(colors) ?: colors }
    val text by animateColorAsState(barColors.onSurface, tween(FADE_MS), label = "text")
    val quietText by animateColorAsState(barColors.onSurfaceVariant, tween(FADE_MS), label = "quiet text")
    val shownColors = if (glass == null) colors else barColors.copy(onSurface = text, onSurfaceVariant = quietText)
    MaterialTheme(colorScheme = shownColors) {
        CompositionLocalProvider(
            LocalContentColor provides shownColors.onSurface,
            LocalBarColors provides shownColors.takeIf { glass != null },
            LocalEloraAddressColor provides glass?.second?.colorsFrom(colors)?.surfaceContainerHighest,
        ) {
            Box(
                Modifier.drawBehind {
                    if (glass != null) {
                        drawIntoCanvas {
                            val system = if (coversSystemBar) systemBar.height else 0
                            val top = if (isAtBottom) 0 else -system
                            painter.draw(
                                it.nativeCanvas,
                                Rect(0, top, size.width.toInt(), top + size.height.toInt() + system),
                                colors.surface.toArgb(),
                            )
                        }
                    }
                }
            ) {
                content()
            }
        }
    }
}

/** [FirefoxTheme] for what is inside of an [EloraBar], such as the tabs: with the colors of its glass, if any. */
@Composable
fun EloraBarTheme(content: @Composable () -> Unit) {
    val colors = LocalBarColors.current
    FirefoxTheme {
        if (colors == null) content() else MaterialTheme(colorScheme = colors, content = content)
    }
}

/** Only what is on the glass itself changes. The menus that open from the bar stay solid. */
private fun EloraGlass.barColorsFrom(colors: ColorScheme): ColorScheme {
    val onGlass = colorsFrom(colors)
    return colors.copy(
        surface = Color.Transparent,
        onSurface = onGlass.onSurface,
        onSurfaceVariant = onGlass.onSurfaceVariant,
        outlineVariant = onGlass.outlineVariant,
    )
}

/** Calls [look] whenever the page may look different, as long as this isn't cancelled. */
@OptIn(FlowPreview::class)
private suspend fun followPage(
    store: BrowserStore,
    engineView: () -> EngineView?,
    look: suspend (View) -> Unit,
) = coroutineScope {
    launch {
        store.stateFlow
            .map { state ->
                state.selectedTab?.let {
                    listOf(it.id, it.content.url, it.content.loading, it.content.firstContentfulPaint)
                }
            }
            .distinctUntilChanged()
            .collectLatest {
                for (wait in AFTER_CHANGE_MS) {
                    delay(wait)
                    engineView()?.let { page -> look(page.asView()) }
                }
            }
    }
    val scrolling = engineView()?.verticalScrollPosition?.drop(1) ?: return@coroutineScope
    merge(scrolling.debounce(AFTER_SCROLLING_MS), scrolling.sample(WHILE_SCROLLING_MS)).collect {
        engineView()?.let { page -> look(page.asView()) }
    }
}

/** A picture of the edge of [page] next to this bar, as high as the bar and the system's bar together. */
private suspend fun View.takeEdgeOf(page: View, window: Window, isAtBottom: Boolean): EloraBackdrop? {
    if (!isShown || height == 0) return null
    val root = window.decorView.findViewById<View>(android.R.id.content)
    val top = IntArray(2).also(::getLocationInWindow)[1]
    // The bar moves out of the screen while the page is scrolled, but the system's bar stays
    val edge =
        if (isAtBottom) {
            top.coerceAtMost(root.height - root.paddingBottom)
        } else {
            (top + height).coerceAtLeast(root.paddingTop)
        }
    val size = height + if (isAtBottom) root.paddingBottom else root.paddingTop
    return withTimeoutOrNull(PICTURE_WAIT_MS) {
        suspendCancellableCoroutine { waiting ->
            EloraBackdrop.captureEdge(page, edge, size, isAtBottom) { if (waiting.isActive) waiting.resume(it) }
        }
    }
}

/** The last picture, to have glass right away when coming back to the same page. */
private object LastPage {
    private var tab: Pair<String, String>? = null
    private var picture: EloraBackdrop? = null

    private fun tabIn(store: BrowserStore) = store.state.selectedTab?.let { it.id to it.content.url }

    fun pictureFor(store: BrowserStore): EloraBackdrop? = picture.takeIf { tab != null && tab == tabIn(store) }

    fun remember(store: BrowserStore, new: EloraBackdrop) {
        tab = tabIn(store)
        picture = new
    }
}

/** Draws the glass, and fades from one picture to the next. */
private class BarPainter {
    private class Layer(val picture: Bitmap, val film: Int)

    private var before: Layer? = null
    private var now: Layer? = null
    private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
    private val grain = Paint().apply { shader = EloraGrain.createShader(Size.Unspecified) }

    /** How far the fade is, from 0 to 1. */
    var progress by mutableFloatStateOf(0f)

    val isEmpty
        get() = now == null

    fun show(backdrop: EloraBackdrop, film: Int) {
        before = shown()
        now = Layer(backdrop.picture, film)
        progress = 0f
    }

    /** What is on the screen now. In the middle of a fade, that is a mix of two pictures. */
    private fun shown(): Layer? {
        val from = before
        val to = now
        if (from == null || to == null || progress >= 1f) return to
        val mix = createBitmap(to.picture.width, to.picture.height)
        val place = Rect(0, 0, mix.width, mix.height)
        val canvas = Canvas(mix)
        from.draw(canvas, place, 1f)
        to.draw(canvas, place, progress)
        return Layer(mix, android.graphics.Color.TRANSPARENT)
    }

    /** Draws in [place], over the color [base]. */
    fun draw(canvas: Canvas, place: Rect, base: Int) {
        val share = progress // read even when there is nothing yet, so that this is drawn again once there is
        canvas.save()
        canvas.clipRect(place)
        canvas.drawColor(base)
        if (share < 1f) before?.draw(canvas, place, 1f)
        now?.draw(canvas, place, share)
        if (now != null) canvas.drawRect(place, grain)
        canvas.restore()
    }

    private fun Layer.draw(canvas: Canvas, place: Rect, share: Float) {
        // The picture and its film fade as one. One after the other, a light page would shine through halfway
        val bounds = RectF(place)
        val saved = if (share < 1f) canvas.saveLayerAlpha(bounds, (share * OPAQUE).toInt()) else canvas.save()
        canvas.drawBitmap(picture, null, bounds, smooth)
        canvas.clipRect(place)
        canvas.drawColor(film)
        canvas.restoreToCount(saved)
    }
}

/**
 * Draws the part of the glass that is behind the clock or the navigation buttons. Firefox keeps that part of the window
 * free with a padding. Before Android 15 the system paints over it, so there it only gets one color.
 */
private class SystemBarGlass(
    private val window: Window,
    private val painter: BarPainter,
    private val bar: View,
    private val isAtBottom: Boolean,
) : Drawable() {
    private val root: View = window.decorView.findViewById(android.R.id.content)
    private val hasPaintedBars = window.context.isEdgeToEdgeDisabled()
    private var colorBefore: Int? = null
    private var ownColor: Int? = null

    /** The height of the system's bar, if this draws there. */
    val height: Int
        get() =
            when {
                hasPaintedBars -> 0
                isAtBottom -> root.paddingBottom
                else -> root.paddingTop
            }

    @Suppress("DEPRECATION")
    private var systemColor: Int
        get() = if (isAtBottom) window.navigationBarColor else window.statusBarColor
        set(value) = if (isAtBottom) window.navigationBarColor = value else window.statusBarColor = value

    fun show() {
        setBounds(0, 0, root.width, root.height) // only for invalidateSelf
        root.overlay.add(this)
    }

    fun setColor(color: Color) {
        if (!hasPaintedBars) return
        if (ownColor == null || systemColor != ownColor) colorBefore = systemColor
        ownColor = color.toArgb()
        systemColor = color.toArgb()
    }

    fun hide() {
        root.overlay.remove(this)
        // Another page may have set its own color already
        if (ownColor != null && systemColor == ownColor) colorBefore?.let { systemColor = it }
        ownColor = null
    }

    override fun draw(canvas: Canvas) {
        val space = height
        if (space == 0 || !bar.isShown) return
        val whole = space + bar.height
        val top = if (isAtBottom) root.height - whole else 0
        canvas.save()
        if (isAtBottom) {
            canvas.clipRect(0, root.height - space, root.width, root.height)
        } else {
            canvas.clipRect(0, 0, root.width, space)
        }
        painter.draw(canvas, Rect(0, top, root.width, top + whole), android.graphics.Color.TRANSPARENT)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
