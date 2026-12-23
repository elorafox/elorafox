"""ELORAFOX: the accent colors of Settings > Appearance. Used by apply_theme.py.

Each accent is EloraFox's normal (blue) palette turned to another hue. Lightness stays the same, so text stays as
readable as it was. The result is written twice, like the rest of the theme:
  - EloraAccent.kt in android-components, for Compose
  - elora_accents.xml in Fenix, colors and theme overlays for the older XML screens

A color of the user's own gets its palette in EloraCustomAccent.kt, in the same way. XML screens can't have colors that
are worked out on the phone, so elora_custom_accents.xml has overlays all around the color wheel to choose the nearest.
"""
import math
import re
import textwrap

# name -> (dot in Settings, primary color in the light theme, how colorful the rest is)
ACCENTS = {
    "Purple": ("6B45B5", "6B45B5", 1.25),
    "Blue": ("5589DE", "1A5BD0", 1.0),
    "Green": ("5F8B63", "3A6E42", 1.0),
    "Orange": ("FB8037", "A34A0C", 1.0),
    "Pink": ("EC6387", "B02F5C", 1.1),
    "Beige": ("C79A8D", "904A42", 1.0),
    "Gray": ("85808F", "5E5A67", 0.25),
}

PLUM = {"6E4F7E", "F3DAFF", "3B2148", "E3BFF5", "3A2A45", "CDA5E8"}  # the tertiary colors in apply_theme.py

# Light colors that are given instead of worked out. Beige: as measured in ArchiveTune.
EXACT_LIGHT = {
    "Beige": dict(background="FFF8F7", surface="FFF8F7", onBackground="231918", onSurface="231918",
                  surfaceContainerLow="FFF0EE", surfaceContainer="FCEAE7", surfaceContainerHigh="F7E4E1",
                  surfaceContainerHighest="F1DEDC", surfaceVariant="F1DEDC", surfaceDimVariant="F7E4E1",
                  primaryContainer="FFDAD5", surfaceContainerSelected="FFDAD5"),
}
EXACT_PAGE = {"Beige": dict(header="F7E4E1", sheet="FFF8F7", cardSheet="FFF0EE", highlight="FCEAE7",
                            logoCircle="FFDAD5", iconCircle="FCEAE7")}

# The overlays for a color of the user's own. EloraAccents.kt counts on this order: gray, then for each hue all strengths.
CUSTOM_HUES = 24
CUSTOM_STRENGTHS = (0.5, 1.1)
CUSTOM_GRAY = 0.08
FULL_CHROMA = 0.19  # of the primary color where the strength is 1

ACCENT_ROLES = ("primary onPrimary primaryContainer onPrimaryContainer inversePrimary secondary onSecondary "
                "secondaryContainer onSecondaryContainer tertiary onTertiary tertiaryContainer onTertiaryContainer surfaceTint surfaceContainerSelected autofillText "
                "selectedText").split()
SURFACE_ROLES = ("background onBackground surface onSurface surfaceVariant onSurfaceVariant inverseSurface "
                 "inverseOnSurface outline outlineVariant surfaceBright surfaceDim surfaceContainer "
                 "surfaceContainerHigh surfaceContainerHighest surfaceContainerLow surfaceContainerLowest "
                 "surfaceDimVariant sheetOutline").split()
NOT_IN_COLOR_SCHEME = {"surfaceContainerSelected", "autofillText", "selectedText", "surfaceDimVariant", "sheetOutline"}

# EloraFox's own settings pages in the light theme
PAGE = dict(header="E1ECFA", sheet="FAFBFD", cardSheet="F1F5FC", highlight="EAF2FD", logoCircle="D3E4FC",
            iconCircle="E6EFFC", divider="E0E3E8")

# Compose name -> theme attribute, where it isn't just color + Name. None: the XML theme has no such attribute.
ATTRIBUTES = {"inversePrimary": "colorPrimaryInverse", "inverseSurface": "colorSurfaceInverse",
              "inverseOnSurface": "colorOnSurfaceInverse", "background": "android:colorBackground",
              "surfaceTint": None, "surfaceDimVariant": None}

# Older theme attributes, for switches, text fields and the glow at the end of a list
USES_PRIMARY = ("colorControlActivated", "android:colorControlActivated", "android:colorEdgeEffect")


def to_oklch(code):
    channels = [int(code[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    r, g, b = (c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4 for c in channels)
    l = (.4122214708 * r + .5363325363 * g + .0514459929 * b) ** (1 / 3)
    m = (.2119034982 * r + .6806995451 * g + .1073969566 * b) ** (1 / 3)
    s = (.0883024619 * r + .2817188376 * g + .6299787005 * b) ** (1 / 3)
    a = 1.9779984951 * l - 2.4285922050 * m + .4505937099 * s
    b = .0259040371 * l + .7827717662 * m - .8086757660 * s
    return .2104542553 * l + .7936177850 * m - .0040720468 * s, math.hypot(a, b), math.atan2(b, a)


def from_oklch(lightness, chroma, hue):
    """The color as RRGGBB, with less chroma if the screen can't show it."""
    while True:
        a, b = chroma * math.cos(hue), chroma * math.sin(hue)
        l = (lightness + .3963377774 * a + .2158037573 * b) ** 3
        m = (lightness - .1055613458 * a - .0638541728 * b) ** 3
        s = (lightness - .0894841775 * a - 1.2914855480 * b) ** 3
        rgb = (4.0767416621 * l - 3.3077115913 * m + .2309699292 * s,
               -1.2684380046 * l + 2.6097574011 * m - .3413193965 * s,
               -.0041960863 * l - .7034186147 * m + 1.7076147010 * s)
        if chroma < .001 or all(-.0005 <= c <= 1.0005 for c in rgb):
            break
        chroma *= .97
    rgb = [min(1, max(0, c)) for c in rgb]
    return "".join(f"{round(255 * (12.92 * c if c <= .0031308 else 1.055 * c ** (1 / 2.4) - .055)):02X}" for c in rgb)


def turn_to(code, hue, strength):
    """[code] (RRGGBB or AARRGGBB) in another hue. Plum, which marks Advanced mode, stays as far from it."""
    lightness, chroma, own = to_oklch(code[-6:])
    shift = own - to_oklch(ACCENTS["Blue"][1])[2] if code[-6:] in PLUM else 0
    return code[:-6] + from_oklch(lightness, chroma * strength, hue + shift)


def turn(code, accent):
    _, primary, strength = ACCENTS[accent]
    return code if accent == "Blue" else turn_to(code, to_oklch(primary)[2], strength)


def palettes(accent, light, dark):
    roles = ACCENT_ROLES + SURFACE_ROLES
    day = {role: turn(light[role], accent) for role in roles}
    day |= primary_in_use(ACCENTS[accent][1]) | EXACT_LIGHT.get(accent, {})
    return day, {role: turn(dark[role], accent) for role in roles}


def custom_palettes(light, dark):
    """The palettes around the color wheel: name -> (light, dark)."""
    choices = [("gray", 0, CUSTOM_GRAY)]
    choices += [(f"{step}_{number}", 2 * math.pi * step / CUSTOM_HUES, strength)
                for step in range(CUSTOM_HUES) for number, strength in enumerate(CUSTOM_STRENGTHS)]
    result = {}
    for name, hue, strength in choices:
        day, night = ({role: turn_to(palette[role], hue, strength) for role in ACCENT_ROLES + SURFACE_ROLES}
                      for palette in (light, dark))
        lightness = 1
        while True:  # the lightest one that is readable on the page and below white text
            primary = from_oklch(lightness, FULL_CHROMA * strength, hue)
            if min(contrast(primary, day[role]) for role in ("onPrimary", "surfaceContainerHigh")) >= 4.5:
                break
            lightness -= .01
        day |= primary_in_use(primary)
        check(name, day)
        check(name, night)
        result[name] = (day, night)
    return result


def primary_in_use(primary):
    return {"primary": primary, "surfaceTint": primary, "autofillText": "8C" + primary}


def contrast(one, other):
    def luminance(code):
        r, g, b = (int(code[i:i + 2], 16) / 255 for i in (0, 2, 4))
        return sum(w * (c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4)
                   for w, c in ((.2126, r), (.7152, g), (.0722, b)))
    high, low = sorted((luminance(one), luminance(other)), reverse=True)
    return (high + .05) / (low + .05)


def check(accent, palette):
    """Stops if text would be hard to read."""
    for text, behind in (("onPrimary", "primary"), ("primary", "surface"), ("primary", "surfaceContainerHigh"),
                         ("onPrimaryContainer", "primaryContainer"), ("onSecondaryContainer", "secondaryContainer"),
                         ("onTertiary", "tertiary"), ("onTertiaryContainer", "tertiaryContainer"),
                         ("tertiary", "surface"),
                         ("onSurface", "surfaceContainerHighest"), ("onSurfaceVariant", "surfaceContainerHigh")):
        ratio = contrast(palette[text], palette[behind])
        if ratio < 4.5:
            raise SystemExit(f"ERROR: accents.py: {accent}: {text} on {behind} has a contrast of only {ratio:.1f}")


def color(code):
    return f"Color(0x{code if len(code) == 8 else 'FF' + code})"


def kotlin(light, dark, oled, gradient):
    roles = ACCENT_ROLES + SURFACE_ROLES
    entries = []
    for accent, (dot, _, _) in ACCENTS.items():
        day, night = palettes(accent, light, dark)
        check(accent, day)
        check(accent, night)

        def tones(palette):
            return "".join(f"                {role} = {color(palette[role])},\n" for role in roles)
        pages = {name: turn(code, accent) for name, code in PAGE.items()} | EXACT_PAGE.get(accent, {})
        page = "".join(f"                {name} = {color(code)},\n" for name, code in pages.items())
        blends = "".join(f"                {color(code)} to {color(turn(code, accent))},\n"
                         for code in sorted(set(gradient)))
        entries.append(textwrap.indent(f'''val {accent} =
    EloraAccent(
        id = "{accent.lower()}",
        dot = {color(dot)},
        page =
            EloraPageTones(
{page}            ),
        light =
            EloraTones(
{tones(day)}            ),
        dark =
            EloraTones(
{tones(night)}            ),
        gradients =
            mapOf(
{blends}            ),
    )
''', "        "))

    def copies(names):
        return "".join(f"            {role} = tones.{role},\n" for role in names if role not in NOT_IN_COLOR_SCHEME)
    mapped = {role: f"change({role})" for role in roles}
    mapped |= {"primary": "primary", "surfaceTint": "primary", "autofillText": "primary.copy(alpha = autofillText.alpha)"}
    extras = ("information onInformation informationContainer onInformationContainer success onSuccess successContainer "
              "onSuccessContainer warning onWarning warningContainer onWarningContainer iconPrivate").split()
    return f'''/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

// ELORAFOX: written by elorafox/theme/accents.py. Change the colors there.

package mozilla.components.compose.base.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import mozilla.components.compose.base.utils.ColorStop

/** The colors of an accent in the light or the dark theme, named like the roles of Material 3. */
class EloraTones(
{"".join(f"    val {role}: Color,{chr(10)}" for role in roles)})

/** These colors, each changed by [change]. */
internal fun EloraTones.mapped(change: (Color) -> Color, primary: Color = change(this.primary)): EloraTones =
    EloraTones(
{"".join(f"        {role} = {mapped[role]},{chr(10)}" for role in roles)}    )

/** The colors of EloraFox's own settings pages in the light theme. */
class EloraPageTones(
{"".join(f"    val {name}: Color,{chr(10)}" for name in PAGE)})

internal fun EloraPageTones.mapped(change: (Color) -> Color): EloraPageTones =
    EloraPageTones(
{"".join(f"        {name} = change({name}),{chr(10)}" for name in PAGE)}    )

/**
 * An accent color that can be chosen in Settings: one of [entries], or one of the user's own, see [customEloraAccent].
 * [dot] is how it looks there; [id] is how it is saved.
 * [gradients] has the accent's color for each color of EloraFox's normal gradients.
 */
class EloraAccent
internal constructor(
    val id: String,
    val dot: Color,
    val page: EloraPageTones,
    val light: EloraTones,
    val dark: EloraTones,
    val gradients: Map<Color, Color>,
) {{
    companion object {{
{chr(10).join(entries)}
        val entries = listOf({", ".join(ACCENTS)})

        /** The accent the app uses now. Everything drawn with Compose follows it at once. */
        var current by mutableStateOf(Purple)

        fun of(id: String): EloraAccent = entries.find {{ it.id == id }} ?: customEloraAccent(id) ?: Purple
    }}
}}

private val lightSurface = {color(light["surface"])}
private val darkSurface = {color(dark["surface"])}
private val blackSurface = {color(oled["surface"])}

/** The current accent's colors for this scheme, or null if it keeps its own, like the one of private tabs. */
private fun ColorScheme.accentTones(): EloraTones? =
    when (surface) {{
        lightSurface -> EloraAccent.current.light
        darkSurface,
        blackSurface -> EloraAccent.current.dark
        else -> null
    }}

internal fun ColorScheme.withEloraAccent(): ColorScheme {{
    val tones = accentTones() ?: return this
    val accented =
        copy(
{copies(ACCENT_ROLES)}        )
    // Pure black stays black
    if (surface == blackSurface) return accented
    return accented.copy(
{copies(SURFACE_ROLES)}        )
}}

/** Used by the page loading bar, the outline of the current tab and tips. */
internal fun AcornGradientScheme.withEloraAccent(scheme: ColorScheme): AcornGradientScheme {{
    if (scheme.accentTones() == null) return this
    val blends = EloraAccent.current.gradients
    fun AcornGradient.recolored() =
        copy(colorStops = colorStops.map {{ ColorStop(it.position, blends[it.color] ?: it.color) }})
    return AcornGradientScheme(
        cfr = cfr.recolored(),
        accent = accent.recolored(),
        accentSubtle = accentSubtle.recolored(),
        tabOutline = tabOutline.recolored(),
        privacyMask = privacyMask.recolored(),
    )
}}

internal fun AcornColors.withEloraAccent(scheme: ColorScheme): AcornColors {{
    val tones = scheme.accentTones() ?: return this
    val isBlack = scheme.surface == blackSurface
    return AcornColors(
{"".join(f"        {name} = {name},{chr(10)}" for name in extras)}        surfaceContainerSelected = tones.surfaceContainerSelected,
        autofillText = tones.autofillText,
        selectedText = tones.selectedText,
        surfaceDimVariant = if (isBlack) surfaceDimVariant else tones.surfaceDimVariant,
        sheetOutline = if (isBlack) sheetOutline else tones.sheetOutline,
    )
}}
'''


def snake(name):
    return re.sub(r"([A-Z])", r"_\1", name).lower()


def attribute(role):
    return ATTRIBUTES.get(role, "color" + role[0].upper() + role[1:])


def overlay(style, names, prefix, is_black):
    lines = [f'    <style name="{style}" parent="">']
    lines += [f'        <item name="{attribute(role)}">@color/{prefix}_{snake(role)}</item>' for role in names]
    lines += [f'        <item name="{name}">@color/{prefix}_primary</item>' for name in USES_PRIMARY]
    if not is_black:  # pure black stays black
        # Behind the status bar on web pages
        lines.append(f'        <item name="android:windowBackground">@color/{prefix}_surface</item>')
    return lines + ["    </style>"]


def xml(accents, night, arrays=False):
    """Colors and overlays. accents: name -> (light, dark). Its styles are EloraAccent.Name and EloraAccent.Name.Black."""
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             "<!-- ELORAFOX: written by elorafox/theme/accents.py. Change the colors there. -->", "<resources>"]
    roles = [role for role in ACCENT_ROLES + SURFACE_ROLES if attribute(role)]
    for accent, both in accents.items():
        for role in roles:
            code = both[night][role]
            lines.append(f'    <color name="elora_{accent.lower()}_{snake(role)}">'
                         f'#{code if len(code) == 8 else "FF" + code}</color>')
    if not night:
        for accent in accents:
            prefix = f"elora_{accent.lower()}"
            lines += overlay(f"EloraAccent.{accent}", roles, prefix, False)
            lines += overlay(f"EloraAccent.{accent}.Black", [r for r in roles if r in ACCENT_ROLES], prefix, True)
        if arrays:
            for array, end in (("elora_custom_accents", ""), ("elora_custom_accents_black", ".Black")):
                lines.append(f'    <array name="{array}">')
                lines += [f"        <item>@style/EloraAccent.{accent}{end}</item>" for accent in accents]
                lines.append("    </array>")
    return "\n".join(lines + ["</resources>", ""])


def write(compose_theme, res, light, dark, oled, gradient):
    (compose_theme / "EloraAccent.kt").write_text(kotlin(light, dark, oled, gradient), encoding="utf-8")
    own = {accent: palettes(accent, light, dark) for accent in ACCENTS}
    custom = {f"Custom_{name}": both for name, both in custom_palettes(light, dark).items()}
    for folder, night in (("values", False), ("values-night", True)):
        (res / folder / "elora_accents.xml").write_text(xml(own, night), encoding="utf-8")
        (res / folder / "elora_custom_accents.xml").write_text(xml(custom, night, arrays=True), encoding="utf-8")
    print("Added accent colors")
