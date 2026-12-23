/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.menu

import android.app.Activity
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager.LayoutParams
import androidx.activity.ComponentDialog
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.core.view.WindowCompat
import app.elorafox.browser.ui.EloraBackdrop
import app.elorafox.browser.ui.EloraGrain
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components

private const val CORNER_DP = 24
private const val MIN_WIDTH_DP = 244
private const val MAX_WIDTH_DP = 320
private const val SCREEN_WIDTH_SHARE = 0.6f

/** Between the panel and the edge of the screen. */
private const val MARGIN_DP = 8

/** Room on the other sides of the panel, inside its window. Without it, the window would cut off the soft shadow. */
private const val ROOM_DP = 32
private const val SHADOW_RADIUS_DP = 22
private const val SHADOW_DROP_DP = 6
private const val SHADOW_ALPHA = 0.2f

/** Keeps the toolbar, with the menu button, visible next to the open menu. */
private const val TOOLBAR_DP = 60

/** How long the menu waits for the picture behind it, so that it is frosted from the start. */
private const val BACKDROP_WAIT_MS = 100L

/** How much of the menu's color covers the blur. It goes up only where the text would be hard to read. */
private const val CLEAR_ALPHA = 0.22f
private const val MAX_ALPHA = 0.8f
private const val ALPHA_STEP = 0.02f
private const val READABLE_CONTRAST = 5f

/** How much deeper the glass is than the menu's color. Deeper glass is readable while it covers less of the blur. */
private const val GLASS_DEPTH = 0.5f

private const val SOLID_ALPHA = 1f
private const val HALF = 0.5f
private const val BORDER_ALPHA = 0.12f

private const val CLOSED_SCALE = 0.8f
private const val OPEN_DAMPING = 0.65f
private const val OPEN_STIFFNESS = 700f

/**
 * ELORAFOX: the window of the three-dots menu, a panel in the corner where the menu button is.
 *
 * @param activity The activity with the page that the menu opens over.
 * @param isAtBottom Whether the toolbar, and so the menu button, is at the bottom of the screen.
 */
class EloraMenuDialog(private val activity: Activity, val isAtBottom: Boolean) :
    ComponentDialog(activity, R.style.EloraMenuDialog) {

    /** The blurred picture of what is behind the menu, once it is ready. */
    var backdrop by mutableStateOf<EloraBackdrop?>(null)
        private set

    /** Without blur, the menu is solid. */
    val isBlurred = activity.components.settings.eloraBlur

    init {
        setCanceledOnTouchOutside(true)
    }

    override fun onStart() {
        super.onStart()
        val window = window ?: return
        val density = context.resources.displayMetrics.density
        val screenWidthDp = context.resources.configuration.screenWidthDp
        val widthDp = (screenWidthDp * SCREEN_WIDTH_SHARE).coerceIn(MIN_WIDTH_DP.toFloat(), MAX_WIDTH_DP.toFloat())

        window.setLayout(((widthDp + MARGIN_DP + ROOM_DP) * density).toInt(), LayoutParams.WRAP_CONTENT)
        window.setGravity((if (isAtBottom) Gravity.BOTTOM else Gravity.TOP) or Gravity.END)
        window.attributes = window.attributes.apply { y = ((TOOLBAR_DP - ROOM_DP) * density).toInt() }
        // The panel opens with its own animation, see EloraMenuPanel
        window.setWindowAnimations(
            if (isAtBottom) R.style.EloraMenuAnimation_Bottom else R.style.EloraMenuAnimation_Top
        )
        // Keep the status bar's icons as they are over the page
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).isAppearanceLightStatusBars
        if (isBlurred && backdrop == null) EloraBackdrop.capture(activity.window) { backdrop = it }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            // Repeats from a held down key would otherwise keep closing and reopening the menu
            if (event.repeatCount == 0) dismiss()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

/**
 * ELORAFOX: the frosted panel around the three-dots menu. It springs out of the corner with the menu button.
 *
 * @param dialog The menu's window. Without it, the panel is solid.
 */
@Composable
fun EloraMenuPanel(dialog: EloraMenuDialog?, snackbarHostState: SnackbarHostState, content: @Composable () -> Unit) {
    val scale = remember { Animatable(CLOSED_SCALE) }
    val alpha = remember { Animatable(0f) }
    var isOpening by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (dialog?.isBlurred == true) {
            withTimeoutOrNull(BACKDROP_WAIT_MS) { snapshotFlow { dialog.backdrop }.first { it != null } }
        }
        isOpening = true
        launch { scale.animateTo(1f, spring(OPEN_DAMPING, OPEN_STIFFNESS)) }
        alpha.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
    }

    val backdrop = dialog?.backdrop
    val colors = MaterialTheme.colorScheme
    var windowPlace by remember { mutableStateOf(IntRect.Zero) } // on the screen
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val panel =
        with(LocalDensity.current) {
            val room = ROOM_DP.dp.roundToPx()
            val margin = MARGIN_DP.dp.roundToPx()
            IntRect(
                left = windowPlace.left + if (isLtr) room else margin,
                top = windowPlace.top + room,
                right = windowPlace.right - if (isLtr) margin else room,
                bottom = windowPlace.bottom - room,
            )
        }
    val glass =
        remember(colors) {
            val deepest = if (colors.onSurface.luminance() > HALF) Color.Black else Color.White
            lerp(colors.surfaceContainerHigh, deepest, GLASS_DEPTH)
        }
    val tint by
        animateFloatAsState(
            targetValue =
                remember(backdrop, panel, colors, glass) {
                    val behind = backdrop?.hardestColor(panel, colors.onSurface)
                    if (behind == null) SOLID_ALPHA else glassAlpha(glass, behind, colors.onSurface)
                },
            animationSpec = if (isOpening) spring() else snap(),
            label = "frost",
        )
    val view = LocalView.current
    val shape = RoundedCornerShape(CORNER_DP.dp)
    val shadow =
        Shadow(
            radius = SHADOW_RADIUS_DP.dp,
            color = Color.Black.copy(alpha = SHADOW_ALPHA),
            offset = DpOffset(0.dp, SHADOW_DROP_DP.dp),
        )

    Box(
        Modifier.fillMaxWidth()
            .onGloballyPositioned {
                val window = IntArray(2).also(view::getLocationOnScreen)
                windowPlace = IntRect(it.positionInRoot().round() + IntOffset(window[0], window[1]), it.size)
            }
            // The room for the shadow looks like a part of the page, so touching it closes the menu too
            .pointerInput(dialog) { detectTapGestures { dialog?.cancel() } }
            // The shadow is inside of this layer, so it grows and fades together with the panel
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
                val x = MARGIN_DP.dp.toPx() / size.width
                val y = ROOM_DP.dp.toPx() / size.height
                transformOrigin =
                    TransformOrigin(if (isLtr) 1f - x else x, if (dialog?.isAtBottom == true) 1f - y else y)
            }
            .padding(start = ROOM_DP.dp, top = ROOM_DP.dp, end = MARGIN_DP.dp, bottom = ROOM_DP.dp)
    ) {
        Box(
            Modifier.fillMaxWidth()
                .dropShadow(shape, shadow)
                .clip(shape)
                .pointerInput(Unit) { detectTapGestures {} }
                .drawBehind {
                    if (backdrop != null) {
                        drawImage(backdrop.image, dstOffset = backdrop.origin - panel.topLeft, dstSize = backdrop.size)
                    }
                    drawRect(if (backdrop == null) colors.surfaceContainerHigh else glass.copy(alpha = tint))
                    if (backdrop != null) drawRect(EloraGrain)
                }
                .border(1.dp, colors.onSurface.copy(alpha = BORDER_ALPHA), shape)
        ) {
            content()
            SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** The clearest [glass] over [behind] on which [text] is still easy to read. */
private fun glassAlpha(glass: Color, behind: Color, text: Color): Float {
    var alpha = CLEAR_ALPHA
    while (alpha < MAX_ALPHA && contrast(text, glass.copy(alpha = alpha).compositeOver(behind)) < READABLE_CONTRAST) {
        alpha += ALPHA_STEP
    }
    return alpha.coerceAtMost(MAX_ALPHA)
}

@Suppress("MagicNumber") // from the WCAG definition of contrast
private fun contrast(one: Color, other: Color): Float {
    val first = one.luminance() + 0.05f
    val second = other.luminance() + 0.05f
    return maxOf(first, second) / minOf(first, second)
}
