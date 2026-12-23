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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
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

private const val CORNER_DP = 24
private const val MIN_WIDTH_DP = 244
private const val MAX_WIDTH_DP = 320
private const val SCREEN_WIDTH_SHARE = 0.6f

/** Room around the panel, inside its window, for the shadow and for the little bounce when it opens. */
private const val MARGIN_DP = 8
private const val SHADOW_MARGIN_DP = 20
private const val SHADOW_DP = 8

/** Keeps the toolbar, with the menu button, visible next to the open menu. */
private const val TOOLBAR_DP = 52

/** How long the menu waits for the picture behind it, so that it is frosted from the start. */
private const val BACKDROP_WAIT_MS = 100L

/** How much of the menu's color covers the blur. It goes up only where the text would be hard to read. */
private const val CLEAR_ALPHA = 0.35f
private const val MAX_ALPHA = 0.8f
private const val ALPHA_STEP = 0.05f
private const val READABLE_CONTRAST = 5.5f
private const val SOLID_ALPHA = 1f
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

    init {
        setCanceledOnTouchOutside(true)
    }

    override fun onStart() {
        super.onStart()
        val window = window ?: return
        val density = context.resources.displayMetrics.density
        val screenWidthDp = context.resources.configuration.screenWidthDp
        val widthDp = (screenWidthDp * SCREEN_WIDTH_SHARE).coerceIn(MIN_WIDTH_DP.toFloat(), MAX_WIDTH_DP.toFloat())

        window.setLayout(((widthDp + 2 * MARGIN_DP) * density).toInt(), LayoutParams.WRAP_CONTENT)
        window.setGravity((if (isAtBottom) Gravity.BOTTOM else Gravity.TOP) or Gravity.END)
        window.attributes = window.attributes.apply { y = (TOOLBAR_DP * density).toInt() }
        // The panel opens with its own animation, see EloraMenuPanel
        window.setWindowAnimations(
            if (isAtBottom) R.style.EloraMenuAnimation_Bottom else R.style.EloraMenuAnimation_Top
        )
        // Keep the status bar's icons as they are over the page
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).isAppearanceLightStatusBars
        if (backdrop == null) EloraBackdrop.capture(activity.window) { backdrop = it }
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
        if (dialog != null) {
            withTimeoutOrNull(BACKDROP_WAIT_MS) { snapshotFlow { dialog.backdrop }.first { it != null } }
        }
        isOpening = true
        launch { scale.animateTo(1f, spring(OPEN_DAMPING, OPEN_STIFFNESS)) }
        alpha.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
    }

    val backdrop = dialog?.backdrop
    val colors = MaterialTheme.colorScheme
    var place by remember { mutableStateOf(IntOffset.Zero) } // of the panel, on the screen
    var panelSize by remember { mutableStateOf(IntSize.Zero) }
    val tint by
        animateFloatAsState(
            targetValue =
                remember(backdrop, place, panelSize, colors) {
                    val behind = backdrop?.hardestColor(IntRect(place, panelSize), colors.onSurface)
                    if (behind == null) SOLID_ALPHA else glassAlpha(colors.surfaceContainerHigh, behind, colors.onSurface)
                },
            animationSpec = if (isOpening) spring() else snap(),
            label = "frost",
        )
    val view = LocalView.current
    val shape = RoundedCornerShape(CORNER_DP.dp)
    val corner =
        TransformOrigin(
            pivotFractionX = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else 0f,
            pivotFractionY = if (dialog?.isAtBottom == true) 1f else 0f,
        )

    Box(
        Modifier.padding(horizontal = MARGIN_DP.dp)
            .padding(top = MARGIN_DP.dp, bottom = if (dialog?.isAtBottom == true) MARGIN_DP.dp else SHADOW_MARGIN_DP.dp)
            .fillMaxWidth()
            .onGloballyPositioned {
            val window = IntArray(2).also(view::getLocationOnScreen)
            panelSize = it.size
            place = it.positionInRoot().round() + IntOffset(window[0], window[1])
        }
    ) {
        Box(
            Modifier.fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                    transformOrigin = corner
                }
                .shadow(SHADOW_DP.dp, shape)
                .clip(shape)
                .drawBehind {
                    if (backdrop != null) {
                        drawImage(backdrop.image, dstOffset = backdrop.origin - place, dstSize = backdrop.size)
                    }
                    drawRect(colors.surfaceContainerHigh.copy(alpha = tint))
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
