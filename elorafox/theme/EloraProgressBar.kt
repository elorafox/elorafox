/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.base.progressbar

import android.view.View
import androidx.annotation.IntRange
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.exp
import mozilla.components.compose.base.R

private const val DONE = 100
private const val HEIGHT_DP = 3

/** How fast the bar follows the page, and how fast it runs to the end once the page is there. Per second. */
private const val FOLLOW_SPEED = 5f
private const val FINISH_SPEED = 14f

/** While the page says nothing new, the bar slowly goes on, by at most this much and never up to the end. */
private const val CREEP_SHARE = 0.25f
private const val CREEP_LIMIT = 0.94f
private const val CREEP_SECONDS = 2.5f

private const val FADE_SECONDS = 0.25f
private const val NEARLY_FULL = 0.995f
private const val NANOS = 1_000_000_000f
private const val LONGEST_FRAME = 0.05f

/**
 * ELORAFOX: the bar that shows how far a page has loaded.
 *
 * Pages report their progress in a few big steps. This bar glides from one to the next, runs to the end when the page
 * is there, and then fades out.
 *
 * @param progress How far the page is, from 0 to 100. Nothing is loading at 0 and at 100.
 * @param modifier The modifier for the bar.
 * @param color Colors to use from the start of the bar to its tip, or `null` for the ones of the theme.
 */
@Composable
fun EloraProgressBar(
    @IntRange(from = 0, to = 100) progress: Int,
    modifier: Modifier = Modifier,
    color: List<Color>? = null,
) {
    val isLoading = progress in 1 until DONE
    val target by rememberUpdatedState(progress.toFloat() / DONE)
    var shown by remember { mutableFloatStateOf(0f) }
    var alpha by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isLoading) {
        if (isLoading) {
            if (alpha < 1f) shown = 0f // the last page is done, this is a new one
            alpha = 1f
            var step = target
            var waited = 0f
            eachFrame { seconds ->
                if (target != step) {
                    if (target < step) shown = 0f // another page started before this one was there
                    step = target
                    waited = 0f
                }
                waited += seconds
                val creep = (CREEP_LIMIT - step).coerceIn(0f, CREEP_SHARE) * (1f - exp(-waited / CREEP_SECONDS))
                shown += (step + creep - shown).coerceAtLeast(0f) * (1f - exp(-FOLLOW_SPEED * seconds))
                true
            }
        } else if (alpha > 0f) {
            eachFrame { seconds ->
                shown += (1f - shown) * (1f - exp(-FINISH_SPEED * seconds))
                shown < NEARLY_FULL
            }
            shown = 1f
            eachFrame { seconds ->
                alpha = (alpha - seconds / FADE_SECONDS).coerceAtLeast(0f)
                alpha > 0f
            }
        }
    }

    val view = LocalView.current
    LaunchedEffect(isLoading) { if (isLoading) view.announceLoading() }

    val scheme = MaterialTheme.colorScheme
    val colors = remember(color, scheme) { color ?: listOf(scheme.inversePrimary, scheme.primary) }
    Canvas(
        modifier.fillMaxWidth().height(HEIGHT_DP.dp).semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(progress.toFloat(), 0f..DONE.toFloat(), DONE)
        }
    ) {
        val width = size.width * shown
        if (alpha == 0f || width <= 0f) return@Canvas
        val isLtr = layoutDirection == LayoutDirection.Ltr
        val start = if (isLtr) 0f else size.width
        val tip = if (isLtr) width else size.width - width
        val solid = if (colors.size == 1) colors + colors else colors
        // The round end at the start is outside of the screen
        val hidden = size.height
        drawRoundRect(
            brush = Brush.horizontalGradient(solid, startX = start, endX = tip),
            topLeft = Offset(if (isLtr) -hidden else tip, 0f),
            size = Size(width + hidden, size.height),
            cornerRadius = CornerRadius(size.height / 2),
            alpha = alpha,
        )
    }
}

/** Calls [draw] with the seconds since the last frame, for every frame until it returns false. */
private suspend fun eachFrame(draw: (Float) -> Boolean) {
    var last = withFrameNanos { it }
    var goesOn = true
    while (goesOn) {
        withFrameNanos { now ->
            goesOn = draw(((now - last) / NANOS).coerceAtMost(LONGEST_FRAME))
            last = now
        }
    }
}

@Suppress("DEPRECATION")
private fun View.announceLoading() {
    announceForAccessibility(context.getString(R.string.mozac_compose_base_progress_loading))
}
