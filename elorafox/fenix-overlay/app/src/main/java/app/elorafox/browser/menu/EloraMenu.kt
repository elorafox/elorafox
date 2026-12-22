/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.menu

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager.LayoutParams
import androidx.activity.ComponentDialog
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import java.util.function.Consumer
import org.mozilla.fenix.R

private const val CORNER_DP = 24
private const val MARGIN_DP = 4
private const val MIN_WIDTH_DP = 244
private const val MAX_WIDTH_DP = 320
private const val SCREEN_WIDTH_SHARE = 0.6f
private const val BLUR_DP = 24

private const val FROSTED_ALPHA = 0.72f
private const val SOLID_ALPHA = 1f
private const val BORDER_ALPHA = 0.08f

/**
 * ELORAFOX: the window of the three-dots menu, a panel in the corner where the menu button is.
 *
 * The window is exactly as big as the panel, so on Android 12 and later the system can blur whatever is behind it, web
 * pages included. Phones may not support that or switch it off, to save battery for example.
 *
 * @param isAtBottom Whether the toolbar, and so the menu button, is at the bottom of the screen.
 */
class EloraMenuDialog(context: Context, private val isAtBottom: Boolean) :
    ComponentDialog(context, R.style.EloraMenuDialog) {

    /** Whether the system is blurring what is behind the menu right now. */
    var isBlurred by mutableStateOf(false)
        private set

    private var blurListener: Consumer<Boolean>? = null

    init {
        setCanceledOnTouchOutside(true)
    }

    override fun onStart() {
        super.onStart()
        val window = window ?: return
        val density = context.resources.displayMetrics.density
        val screenWidthDp = context.resources.configuration.screenWidthDp
        val widthDp = (screenWidthDp * SCREEN_WIDTH_SHARE).coerceIn(MIN_WIDTH_DP.toFloat(), MAX_WIDTH_DP.toFloat())

        window.setLayout((widthDp * density).toInt(), LayoutParams.WRAP_CONTENT)
        window.setGravity((if (isAtBottom) Gravity.BOTTOM else Gravity.TOP) or Gravity.END)
        window.setWindowAnimations(
            if (isAtBottom) R.style.EloraMenuAnimation_Bottom else R.style.EloraMenuAnimation_Top
        )
        window.attributes =
            window.attributes.apply {
                x = (MARGIN_DP * density).toInt()
                y = (MARGIN_DP * density).toInt()
            }
        // Invisible, but the system takes the corners of the blurred area from it
        window.setBackgroundDrawable(
            GradientDrawable().apply {
                setColor(AndroidColor.TRANSPARENT)
                cornerRadius = CORNER_DP * density
            }
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.setBackgroundBlurRadius((BLUR_DP * density).toInt())
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) watchBlur()
    }

    override fun onDetachedFromWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) stopWatchingBlur()
        super.onDetachedFromWindow()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun watchBlur() {
        val listener = Consumer<Boolean> { isBlurred = it }
        blurListener = listener
        window?.windowManager?.addCrossWindowBlurEnabledListener(listener)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun stopWatchingBlur() {
        blurListener?.let { window?.windowManager?.removeCrossWindowBlurEnabledListener(it) }
        blurListener = null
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
 * ELORAFOX: the frosted panel around the three-dots menu.
 *
 * @param isBlurred Whether the page behind is blurred. If not, the panel is solid to stay readable.
 */
@Composable
fun EloraMenuPanel(isBlurred: Boolean, snackbarHostState: SnackbarHostState, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(CORNER_DP.dp)
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerHigh.copy(alpha = if (isBlurred) FROSTED_ALPHA else SOLID_ALPHA))
            .border(1.dp, colors.onSurface.copy(alpha = BORDER_ALPHA), shape)
    ) {
        content()
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}
