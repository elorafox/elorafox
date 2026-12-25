/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.setup

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.elorafox.browser.home.LocalEloraDusk
import app.elorafox.browser.home.eloraGlass
import app.elorafox.browser.home.eloraNameColor
import app.elorafox.browser.ui.eloraFoxFilter
import kotlin.math.cos
import kotlin.math.sin
import mozilla.components.compose.base.button.FilledButton
import mozilla.components.compose.base.button.TextButton
import mozilla.components.compose.base.utils.parseHtml
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.onboarding.view.OnboardingPageState
import org.mozilla.fenix.onboarding.view.hapticOnClick
import org.mozilla.fenix.theme.FirefoxTheme

/** Enough of the card's own color over the lake to read a text on it. */
private const val CARD_COVER = 0.6f
private const val CARD_CORNER_DP = 28
private const val FOX_DP = 176
private const val SMALL_FOX_DP = 128
private const val BUTTON_MAX_WIDTH_DP = 400
private const val WORDMARK_WIDTH_DP = 240
private const val WORDMARK_HEIGHT_DP = 74

private const val ORBIT_RADIUS_DP = 88
private const val ORBIT_FOX_DP = 112
private const val MOON_DP = 44
private const val ORBIT_ALPHA = 0.35f

/** What opens in the browser, and where it is on the orbit around the fox: degrees, clockwise from the right. */
private val MOONS =
    listOf(
        iconsR.drawable.mozac_ic_link_24 to 215.0,
        iconsR.drawable.mozac_ic_globe_24 to 325.0,
        iconsR.drawable.mozac_ic_external_link_24 to 75.0,
    )

/** ELORAFOX: the first page after installing: the fox, a welcome and the tagline. */
@Composable
fun EloraWelcomePage(state: OnboardingPageState) {
    EloraSetupCard(
        state = state,
        picture = { Fox(if (state.isSmallDevice) SMALL_FOX_DP else FOX_DP) },
        title = { WelcomeTitle(state.title) },
        text = {
            Text(
                text = stringResource(R.string.elora_settings_tagline),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                style = FirefoxTheme.typography.subtitle1,
            )
        },
    )
}

/** ELORAFOX: any other page of the setup, such as the one about the default browser. */
@Composable
fun EloraSetupPage(state: OnboardingPageState) {
    EloraSetupCard(
        state = state,
        picture = {
            if (state.imageRes == R.drawable.elora_welcome) {
                FoxWithMoons()
            } else {
                Image(painterResource(state.imageRes), contentDescription = null, Modifier.heightIn(max = FOX_DP.dp))
            }
        },
        text = {
            Text(
                text = remember(state.description) { parseHtml(state.description) },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = FirefoxTheme.typography.subtitle1,
            )
        },
    )
    LaunchedEffect(Unit) { state.onRecordImpressionEvent() }
}

@Composable
private fun Title(text: String) {
    Text(
        text = text,
        modifier = Modifier.semantics { heading() },
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineMedium,
    )
}

/** "Welcome to", and under it the name as lettering. A screen reader reads [spoken] instead. */
@Composable
private fun WelcomeTitle(spoken: String) {
    Column(
        modifier =
            Modifier.clearAndSetSemantics {
                heading()
                contentDescription = spoken
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.elora_setup_welcome),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(8.dp))
        Icon(
            painter = painterResource(R.drawable.elora_wordmark),
            contentDescription = null,
            modifier = Modifier.size(WORDMARK_WIDTH_DP.dp, WORDMARK_HEIGHT_DP.dp),
            // The same as on the homescreen
            tint = eloraNameColor(null),
        )
    }
}

/** A frosted card over the lake: a picture, the title, a text, and the buttons at the bottom. */
@Composable
private fun EloraSetupCard(
    state: OnboardingPageState,
    picture: @Composable () -> Unit,
    text: @Composable () -> Unit,
    title: @Composable () -> Unit = { Title(state.title) },
) {
    val shape = RoundedCornerShape(if (state.isSmallDevice) 0.dp else CARD_CORNER_DP.dp)
    CompositionLocalProvider(LocalEloraDusk provides true) {
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .eloraGlass(shape, MaterialTheme.colorScheme.surface, CARD_COVER)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                picture()
                Spacer(Modifier.height(28.dp))
                title()
                Spacer(Modifier.height(12.dp))
                text()
            }

            Spacer(Modifier.height(16.dp))
            FilledButton(
                text = state.primaryButton.text,
                modifier =
                    Modifier.widthIn(max = BUTTON_MAX_WIDTH_DP.dp).fillMaxWidth().heightIn(min = 52.dp).semantics {
                        testTag = state.title + "onboarding_card.positive_button"
                    },
                icon = state.primaryButton.leadingIconRes?.let { painterResource(it) },
                onClick = hapticOnClick(state.primaryButton.onClick),
            )
            state.secondaryButton?.let {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    text = it.text,
                    onClick = hapticOnClick(it.onClick),
                    modifier =
                        Modifier.heightIn(min = 48.dp).semantics {
                            testTag = state.title + "onboarding_card.negative_button"
                        },
                )
            }
        }
    }
}

@Composable
private fun Fox(sizeDp: Int) {
    Image(
        painter = painterResource(R.drawable.elora_welcome),
        contentDescription = null,
        modifier = Modifier.size(sizeDp.dp),
        colorFilter = eloraFoxFilter(),
    )
}

/** The fox with links and websites around it, like moons. */
@Composable
private fun FoxWithMoons() {
    Box(Modifier.size((2 * ORBIT_RADIUS_DP + MOON_DP).dp), contentAlignment = Alignment.Center) {
        val color = MaterialTheme.colorScheme.primary
        Box(Modifier.size((2 * ORBIT_RADIUS_DP).dp).border(1.5.dp, color.copy(alpha = ORBIT_ALPHA), CircleShape))
        Fox(ORBIT_FOX_DP)
        MOONS.forEach { (icon, degrees) -> Moon(icon, Math.toRadians(degrees)) }
    }
}

@Composable
private fun Moon(@DrawableRes icon: Int, angle: Double) {
    Box(
        modifier =
            Modifier.offset((ORBIT_RADIUS_DP * cos(angle)).dp, (ORBIT_RADIUS_DP * sin(angle)).dp)
                .size(MOON_DP.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
    }
}
