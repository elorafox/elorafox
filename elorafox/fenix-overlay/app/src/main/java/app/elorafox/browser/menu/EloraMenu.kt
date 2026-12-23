/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.menu

import android.app.Activity
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager.LayoutParams
import androidx.activity.ComponentDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.graphicsLayer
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
import app.elorafox.browser.ui.EloraBehind
import app.elorafox.browser.ui.EloraGlass
import app.elorafox.browser.ui.EloraPageHue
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
        // Not Gravity.END: that follows the phone's language, which may not be the one chosen in the app
        val isLtr = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_LTR
        window.setGravity(
            (if (isAtBottom) Gravity.BOTTOM else Gravity.TOP) or (if (isLtr) Gravity.RIGHT else Gravity.LEFT)
        )
        window.attributes = window.attributes.apply { y = ((TOOLBAR_DP - ROOM_DP) * density).toInt() }
        // The panel opens with its own animation, see EloraMenuPanel
        window.setWindowAnimations(
            when {
                isAtBottom && isLtr -> R.style.EloraMenuAnimation_Bottom
                isAtBottom -> R.style.EloraMenuAnimation_BottomLeft
                isLtr -> R.style.EloraMenuAnimation_Top
                else -> R.style.EloraMenuAnimation_TopLeft
            }
        )
        // Keep the status bar's icons as they are over the page
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).isAppearanceLightStatusBars
        when {
            !isBlurred -> EloraBehind.backdrop = null
            backdrop == null ->
                EloraBackdrop.capture(activity.window) {
                    EloraPageHue.follow(it)
                    backdrop = it
                    EloraBehind.backdrop = it
                }
        }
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
    val hue = EloraPageHue.value
    val glass =
        remember(backdrop, panel, hue, colors) { backdrop?.tones(panel)?.let { EloraGlass.over(it, hue, colors) } }
    val glassColors = remember(glass, colors) { glass?.colorsFrom(colors) ?: colors }
    val film by
        animateColorAsState(
            targetValue = glass?.film ?: colors.surfaceContainerHigh,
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
                    drawRect(film)
                    if (backdrop != null) drawRect(EloraGrain)
                }
                .border(1.dp, glassColors.onSurface.copy(alpha = BORDER_ALPHA), shape)
        ) {
            MaterialTheme(colorScheme = glassColors) {
                CompositionLocalProvider(LocalContentColor provides glassColors.onSurface, content = content)
            }
            SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
        }
    }
}
