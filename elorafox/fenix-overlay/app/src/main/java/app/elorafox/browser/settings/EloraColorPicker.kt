/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.theme.EloraAccent
import mozilla.components.compose.base.theme.colorFromHex
import mozilla.components.compose.base.theme.customEloraAccent
import mozilla.components.compose.base.theme.isCustom
import mozilla.components.compose.base.theme.toHex
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.utils.Settings

private const val FULL_CIRCLE = 360f
private const val HUE_STEP = 60
private const val HALF_TURN = 180f
private const val CODE_LENGTH = 7 // with the #

/** A color by hue in degrees, saturation and brightness. The hue stays when the color is gray for a while. */
private data class Hsv(val hue: Float, val saturation: Float, val brightness: Float) {
    val color: Color
        get() = Color.hsv(hue, saturation, brightness)

    companion object {
        fun of(color: Color): Hsv {
            val parts = FloatArray(3)
            android.graphics.Color.colorToHSV(color.toArgb(), parts)
            return Hsv(parts[0], parts[1], parts[2])
        }
    }
}

/** ELORAFOX: a row that uses the user's own accent color, and opens to change it. */
@Composable
internal fun EloraOwnColor(settings: Settings, palette: EloraPalette, onChoose: (EloraAccent) -> Unit) {
    val isSelected = EloraAccent.current.isCustom
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var hsv by remember { mutableStateOf(Hsv.of(colorFromHex(settings.eloraOwnColor) ?: Color.Gray)) }
    var code by remember { mutableStateOf("#" + hsv.color.toHex()) }

    fun change(new: Hsv) {
        hsv = new
        code = "#" + new.color.toHex()
    }
    fun use() {
        settings.eloraOwnColor = hsv.color.toHex()
        onChoose(customEloraAccent(hsv.color))
    }

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(palette.card)) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button) {
                    if (isSelected) {
                        isOpen = !isOpen
                    } else {
                        isOpen = true
                        use()
                    }
                }
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                if (isSelected) Box(Modifier.size(40.dp).border(2.dp, hsv.color, CircleShape))
                Box(Modifier.size(if (isSelected) 30.dp else 36.dp).background(hsv.color, CircleShape))
            }
            EloraRowText(
                stringResource(R.string.elora_accent_own),
                stringResource(R.string.elora_accent_own_summary),
                Modifier.weight(1f),
            )
            val turned by animateFloatAsState(if (isOpen) HALF_TURN else 0f, eloraMoveSpring(), label = "arrow")
            Icon(
                painterResource(iconsR.drawable.mozac_ic_chevron_down_24),
                contentDescription = null,
                Modifier.rotate(turned),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(isOpen) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                ColorSlider(
                    name = stringResource(R.string.elora_accent_hue),
                    value = hsv.hue,
                    end = FULL_CIRCLE,
                    track = (0..FULL_CIRCLE.toInt() step HUE_STEP).map { Color.hsv(it.toFloat(), 1f, 1f) },
                    thumb = Color.hsv(hsv.hue, 1f, 1f),
                    onChange = { change(hsv.copy(hue = it)) },
                    onDone = ::use,
                )
                ColorSlider(
                    name = stringResource(R.string.elora_accent_saturation),
                    value = hsv.saturation,
                    end = 1f,
                    track = listOf(hsv.copy(saturation = 0f).color, hsv.copy(saturation = 1f).color),
                    thumb = hsv.color,
                    onChange = { change(hsv.copy(saturation = it)) },
                    onDone = ::use,
                )
                ColorSlider(
                    name = stringResource(R.string.elora_accent_brightness),
                    value = hsv.brightness,
                    end = 1f,
                    track = listOf(Color.Black, hsv.copy(brightness = 1f).color),
                    thumb = hsv.color,
                    onChange = { change(hsv.copy(brightness = it)) },
                    onDone = ::use,
                )
                val focus = LocalFocusManager.current
                OutlinedTextField(
                    value = code,
                    onValueChange = { typed ->
                        code = typed.trim().take(CODE_LENGTH)
                        colorFromHex(code)?.let {
                            hsv = Hsv.of(it)
                            use()
                        }
                    },
                    modifier =
                        Modifier.fillMaxWidth().padding(top = 8.dp).onFocusChanged {
                            // A code that is no color goes back to the color in use
                            if (!it.isFocused && colorFromHex(code) == null) code = "#" + hsv.color.toHex()
                        },
                    label = { Text(stringResource(R.string.elora_accent_code)) },
                    isError = colorFromHex(code) == null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                )
            }
        }
    }
}

/** A slider over the colors it can give. The app is only recolored when it is let go, see [onDone]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorSlider(
    name: String,
    value: Float,
    end: Float,
    track: List<Color>,
    thumb: Color,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
) {
    Text(
        text = name,
        modifier = Modifier.padding(top = 8.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
    Slider(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.semantics { contentDescription = name },
        onValueChangeFinished = onDone,
        valueRange = 0f..end,
        thumb = {
            Box(
                Modifier.size(28.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .padding(1.dp)
                    .background(Color.White, CircleShape)
                    .padding(3.dp)
                    .background(thumb, CircleShape)
            )
        },
        track = {
            // The slider starts on the right in languages written from right to left
            val colors = if (LocalLayoutDirection.current == LayoutDirection.Rtl) track.reversed() else track
            Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(Brush.horizontalGradient(colors)))
        },
    )
}
