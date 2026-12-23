#!/usr/bin/env python3
"""ELORAFOX: put EloraFox's colors, font and corners into the Firefox source.

Usage: apply_theme.py <gecko>/mobile/android

One palette (below) is written to both places Firefox keeps its colors:
  - Compose: the Material 3 schemes in android-components' AcornColors.kt
  - older XML screens: Fenix's fx_mobile_* colors
Values are replaced by role name, so it keeps working when Firefox changes the
old values. If something it needs is gone, it stops with an error instead of
building a half-themed app. Running it twice is harmless.
"""
import re
import shutil
import sys
from pathlib import Path

sys.dont_write_bytecode = True
import accents  # noqa: E402

HERE = Path(__file__).resolve().parent

# --- Palette: Material 3 roles, plus Firefox's own extra roles ----------------

DARK = dict(
    primary="A8C8FF", onPrimary="0B2B52", primaryContainer="1F3554", onPrimaryContainer="D6E3FF",
    inversePrimary="3A5F94",
    secondary="BBC7DC", onSecondary="253142", secondaryContainer="2B3B52", onSecondaryContainer="D7E3F8",
    tertiary="E3BFF5", onTertiary="3B2148", tertiaryContainer="3A2A45", onTertiaryContainer="F3DAFF",
    background="0D111A", onBackground="E6E9F0", surface="0D111A", onSurface="E6E9F0",
    surfaceVariant="232A37", onSurfaceVariant="A9B1C0", surfaceTint="A8C8FF",
    inverseSurface="E6E9F0", inverseOnSurface="2A303B",
    error="FFB4AB", onError="690005", errorContainer="5C1F1F", onErrorContainer="FFDAD6",
    outline="8B93A1", outlineVariant="2F3745", scrim="80000000",
    surfaceBright="333B4A", surfaceDim="090C13",
    surfaceContainer="171C27", surfaceContainerHigh="1D2330", surfaceContainerHighest="232A37",
    surfaceContainerLow="121722", surfaceContainerLowest="090C13",
    # Firefox extras
    information="A8C8FF", onInformation="0B2B52", informationContainer="1F3554", onInformationContainer="D6E3FF",
    success="9FD8B8", onSuccess="0B3823", successContainer="1D4633", onSuccessContainer="C6F2D9",
    warning="F2CF7A", onWarning="3D2E00", warningContainer="4A3B12", onWarningContainer="FFE6AE",
    surfaceDimVariant="121722", surfaceContainerSelected="2B3B52", autofillText="8CA8C8FF",
    selectedText="803F6197", iconPrivate="C9A2E6", sheetOutline="2F3745",
)

LIGHT = dict(
    primary="3A5F94", onPrimary="FFFFFF", primaryContainer="D6E3FF", onPrimaryContainer="0B2B52",
    inversePrimary="A8C8FF",
    secondary="535F73", onSecondary="FFFFFF", secondaryContainer="D7E3F8", onSecondaryContainer="101C2D",
    tertiary="6E4F7E", onTertiary="FFFFFF", tertiaryContainer="F3DAFF", onTertiaryContainer="3B2148",
    background="F7F9FF", onBackground="191C22", surface="F7F9FF", onSurface="191C22",
    surfaceVariant="DFE3EC", onSurfaceVariant="474D58", surfaceTint="3A5F94",
    inverseSurface="2E3138", inverseOnSurface="EFF0F7",
    error="BA1A1A", onError="FFFFFF", errorContainer="FFDAD6", onErrorContainer="410002",
    outline="737A86", outlineVariant="C9CEDA", scrim="80000000",
    surfaceBright="FFFFFF", surfaceDim="D8DCE6",
    surfaceContainer="ECEFF6", surfaceContainerHigh="E6E9F1", surfaceContainerHighest="DFE3EC",
    surfaceContainerLow="F2F4FB", surfaceContainerLowest="FFFFFF",
    information="3A5F94", onInformation="FFFFFF", informationContainer="D6E3FF", onInformationContainer="0B2B52",
    success="1F6B4A", onSuccess="FFFFFF", successContainer="C6F2D9", onSuccessContainer="002113",
    warning="7A5A00", onWarning="FFFFFF", warningContainer="FFE6AE", onWarningContainer="261A00",
    surfaceDimVariant="E6E9F1", surfaceContainerSelected="D6E3FF", autofillText="8C3A5F94",
    selectedText="80A8C8FF", iconPrivate="6E4F7E", sheetOutline="C9CEDA",
)

# Private tabs: the same design on plum, so the mode is obvious at a glance
PRIVATE = DARK | dict(
    primary="E3BFF5", onPrimary="3B2148", primaryContainer="4A3A63", onPrimaryContainer="F3DAFF",
    inversePrimary="6E4F7E",
    secondary="D3C1DC", onSecondary="382D40", secondaryContainer="4A3A5C", onSecondaryContainer="F0DCF9",
    tertiary="A8C8FF", onTertiary="0B2B52", tertiaryContainer="1F3554", onTertiaryContainer="D6E3FF",
    background="150F20", onBackground="ECE6F0", surface="150F20", onSurface="ECE6F0",
    surfaceVariant="31273F", onSurfaceVariant="BDB0C8", surfaceTint="E3BFF5",
    inverseSurface="ECE6F0", inverseOnSurface="332C3B",
    outline="998CA5", outlineVariant="3D324C",
    surfaceBright="423554", surfaceDim="0F0A18",
    surfaceContainer="20182D", surfaceContainerHigh="281F37", surfaceContainerHighest="31273F",
    surfaceContainerLow="1A1327", surfaceContainerLowest="0F0A18",
    surfaceDimVariant="1A1327", surfaceContainerSelected="4A3A5C", autofillText="8CE3BFF5",
    selectedText="807A5A92", sheetOutline="3D324C",
)

# "Pure black", with plain grays that go with every accent
OLED = DARK | dict(
    background="000000", surface="000000", surfaceDim="000000", surfaceContainerLowest="000000",
    surfaceContainerLow="0B0B0D", surfaceContainer="121214", surfaceContainerHigh="1A1A1D",
    surfaceContainerHighest="222226", surfaceBright="2C2C31", surfaceDimVariant="0B0B0D",
    outlineVariant="2C2C31", sheetOutline="2C2C31",
)

# Purple used by Firefox's gradients, by lightness
GRADIENT = {
    "Violet10A50": "80D6E3FF", "Violet20": "A8C8FF", "Violet30": "8FB4F5", "Violet40": "7DA3E8",
    "Violet50": "5F86CC", "Violet60": "3A5F94", "Violet70": "2F4F7F",
    "VioletDesaturated80": "31273F", "VioletDesaturated90A40": "66171C27", "VioletDesaturated90A50": "80171C27",
    "Orange10A50": "80F3DAFF", "Orange30": "CDA5E8", "Orange70A50": "803A2A45", "Orange70": "3A2A45",
}

# Single XML colors that are not Material roles: name -> (light, night)
XML_EXTRA = {
    "fx_mobile_splashscreen_background": ("F8F5FF", "140C28"),
    "accent_normal_theme": ("3A5F94", "A8C8FF"),
    "prompt_login_edit_text_cursor_color_normal_theme": ("3A5F94", "A8C8FF"),
    "protections_dashboard_chip_text": ("1F3554", "D6E3FF"),
    "protections_dashboard_chip_background": ("66FFFFFF", "2B3B52"),
    "protections_dashboard_progress_bar": ("3A5F94", "A8C8FF"),
    "protections_dashboard_gradient_start": ("D3E2FF", "1C3A5E"),
    "protections_dashboard_gradient_end": ("F3DAFF", "3A2A45"),
    # Older menus, cards and dialogs; disabled buttons
    "fx_mobile_layer_color_2": ("FFFFFF", "1D2330"),
    "fx_mobile_action_color_primary_disabled": ("333A5F94", "33A8C8FF"),
    # The glow at the top of the homepage
    "homepage_edge_to_edge_gradient_start": ("D3E2FF", "1C3A5E"),
    "homepage_edge_to_edge_gradient_end": ("F7F9FF", "0D111A"),
}
XML_EXTRA_LIGHT_ONLY = {  # no night variant: used by private mode
    "fx_mobile_private_layer_color_2": "281F37",
    "fx_mobile_private_layer_color_3": "20182D",
    "accent_private_theme": "E3BFF5",
    "prompt_login_edit_text_cursor_color_private_theme": "E3BFF5",
    "protections_dashboard_progress_bar_private": "E3BFF5",
    "protections_dashboard_gradient_start_private": "4A3A63",
    "protections_dashboard_gradient_end_private": "20182D",
    "homepage_tab_edge_to_edge_private_toolbar_outline": "3D324C",
}

CORNERS = {"extraSmall": 8, "small": 12, "medium": 18, "large": 24, "extraLarge": 32}
FONT_WEIGHTS = {"regular": ("Normal", 400), "semibold": ("SemiBold", 600), "bold": ("Bold", 700)}

# ------------------------------------------------------------------------------


def argb(value):
    return value if len(value) == 8 else "FF" + value


def kt_color(value):
    return f"androidx.compose.ui.graphics.Color(0x{argb(value)})"


def sub1(pattern, repl, text, what, flags=0):
    """Replace exactly one match, or stop."""
    out, count = re.subn(pattern, repl, text, flags=flags)
    if count != 1:
        sys.exit(f"ERROR: apply_theme.py: expected 1 match for {what}, found {count}")
    return out


def edit(path, func):
    text = path.read_text(encoding="utf-8")
    new = func(text)
    if new != text:
        path.write_text(new, encoding="utf-8")
        print(f"Themed {path.name}")


def set_kotlin_roles(text, start, palette):
    """Set every `role = value,` line of the call that begins at `start`."""
    begin = re.search(start, text)
    if not begin:
        sys.exit(f"ERROR: apply_theme.py: not found: {start}")
    end = re.search(r"^ {4,8}\)$", text[begin.end():], re.M)
    if not end:
        sys.exit(f"ERROR: apply_theme.py: no end of block: {start}")
    block = text[begin.end():begin.end() + end.start()]

    def role(match):
        name = match.group(2)
        if name not in palette:
            sys.exit(f"ERROR: apply_theme.py: no EloraFox color for new role '{name}'")
        return f"{match.group(1)}{name} = {kt_color(palette[name])},"

    block, count = re.subn(r"^( +)(\w+) = .+,$", role, block, flags=re.M)
    if not count:
        sys.exit(f"ERROR: apply_theme.py: no colors in block: {start}")
    return text[:begin.end()] + block + text[begin.end() + end.start():]


def drop_unused_import(text):
    if len(re.findall(r"\bNovaColors\b", text)) == 1:
        text = re.sub(r"^import mozilla\.components\.ui\.colors\.NovaColors\n", "", text, flags=re.M)
    return text


def acorn_colors(text):
    schemes = {"Dark": DARK, "Light": LIGHT, "Private": PRIVATE, "Oled": OLED}
    for name, palette in schemes.items():
        text = set_kotlin_roles(text, rf"fun acorn{name}ColorScheme\(\): ColorScheme =\n", palette)
        text = set_kotlin_roles(text, rf"val {name.lower()}ColorPalette =\n", palette)
    return drop_unused_import(text)


def typography(text):
    if "EloraFontFamily" in text:
        return text
    return sub1(r"TextStyle\.Default\.copy\(\n", "TextStyle.Default.copy(\n        fontFamily = EloraFontFamily,\n",
                text, "default text style")


def acorn_theme(text):
    if "eloraTypography" not in text:
        text = sub1(r"( +)shapes = AcornShapes,\n", r"\1shapes = AcornShapes,\n\1typography = eloraTypography,\n",
                    text, "MaterialTheme shapes")
    if "withEloraAccent" not in text:
        # The accent color chosen in Settings, see accents.py
        text = sub1(r"    ProvideAcornTokens\(\n        colors = colors,\n",
                    "    val accentScheme = colorScheme.withEloraAccent()\n    ProvideAcornTokens(\n"
                    "        colors = colors.withEloraAccent(colorScheme),\n", text, "AcornTheme colors")
        text = sub1(r"            colorScheme = colorScheme,\n            shapes",
                    "            colorScheme = accentScheme,\n            shapes", text, "MaterialTheme colors")
        text = sub1(r"handleColor = colorScheme\.primary", "handleColor = accentScheme.primary", text, "handle color")
    if "accentColors" not in text:
        text = sub1(r"        colors = colors\.withEloraAccent\(colorScheme\),\n        gradients = gradients,\n",
                    "        colors = accentColors,\n        gradients = accentGradients,\n", text, "AcornTheme gradients")
        text = sub1(r"    val accentScheme = colorScheme\.withEloraAccent\(\)\n",
                    r"\g<0>    val accentColors = colors.withEloraAccent(colorScheme)\n"
                    "    val accentGradients =\n        remember(gradients, colorScheme.surface, EloraAccent.current) {\n"
                    "            gradients.withEloraAccent(colorScheme)\n        }\n", text, "accent scheme")
        text = sub1(r"backgroundColor = colors\.selectedText", "backgroundColor = accentColors.selectedText", text,
                    "selected text")
        if "import androidx.compose.runtime.remember\n" not in text:
            text = sub1(r"import androidx\.compose\.runtime\.staticCompositionLocalOf\n|"
                        r"import androidx\.compose\.runtime\.ReadOnlyComposable\n",
                        r"\g<0>import androidx.compose.runtime.remember\n", text, "imports")
    return text


def gradients(text):
    def color(match):
        if match.group(1) not in GRADIENT:
            return match.group(0)
        return kt_color(GRADIENT[match.group(1)])
    text = re.sub(r"\bNovaColors\.(\w+)\b", color, text)
    left = re.findall(r"NovaColors\.(?:Violet|Orange)\w*", text)
    if left:
        sys.exit(f"ERROR: apply_theme.py: gradient colors without an EloraFox value: {sorted(set(left))}")
    return drop_unused_import(text)


def corners(text):
    for name, size in CORNERS.items():
        text = sub1(rf"val {name}: Dp = \d+\.dp", f"val {name}: Dp = {size}.dp", text, f"corner {name}")
    return text


def camel(role):
    """on_surface_inverse -> inverseOnSurface, as Compose names it."""
    role = {"primary_inverse": "inverse_primary", "surface_inverse": "inverse_surface",
            "on_surface_inverse": "inverse_on_surface"}.get(role, role)
    head, *rest = role.split("_")
    return head + "".join(part.capitalize() for part in rest)


def xml_colors(night):
    def run(text):
        done = set()

        def color(match):
            name = match.group(2)
            value = None
            for prefix, palette in (("fx_mobile_private_", PRIVATE), ("fx_mobile_oled_", OLED),
                                    ("fx_mobile_", DARK if night else LIGHT)):
                if name.startswith(prefix):
                    value = palette.get(camel(name[len(prefix):]))
                    break
            if name in XML_EXTRA:
                value = XML_EXTRA[name][night]
            elif not night and name in XML_EXTRA_LIGHT_ONLY:
                value = XML_EXTRA_LIGHT_ONLY[name]
            if value is None:
                return match.group(0)
            done.add(name)
            return f"{match.group(1)}#{argb(value)}{match.group(4)}"

        text = re.sub(r'(<color name="(\w+)"[^>]*>)([^<]*)(</color>)', color, text)
        needed = {"fx_mobile_primary", "fx_mobile_surface", "fx_mobile_on_surface"} | set(XML_EXTRA)
        if not night:
            needed |= {"fx_mobile_private_surface", "fx_mobile_oled_surface"} | set(XML_EXTRA_LIGHT_ONLY)
        if needed - done:
            sys.exit(f"ERROR: apply_theme.py: XML colors not found: {sorted(needed - done)}")
        return text
    return run


MATERIAL_TEXT = "TextAppearance.MaterialComponents."
LAYOUT_TEXTS = ("Body1", "Body2", "Button", "Caption", "Subtitle1")
FONT_ITEMS = ('        <item name="android:fontFamily">@font/elora_poppins</item>\n'
              '        <item name="fontFamily">@font/elora_poppins</item>\n')


def xml_layout(text):
    return text.replace("@style/" + MATERIAL_TEXT, "@style/EloraText.")


def xml_styles(text):
    text = re.sub(r">sans-serif-medium<", ">@font/elora_poppins<", text)
    text = re.sub(r">sans-serif<", ">@font/elora_poppins<", text)
    # Material's text styles name Android's font themselves, so the theme's font doesn't reach them
    text = re.sub(rf'(<style name="[^"]+" parent="{MATERIAL_TEXT}[A-Za-z0-9]+"[^>]*>\n)(?!(?:(?!</style>)[\s\S])*fontFamily">)',
                  r"\1" + FONT_ITEMS, text)
    if "EloraText." not in text:
        styles = "".join(f'    <style name="EloraText.{name}" parent="{MATERIAL_TEXT}{name}">\n{FONT_ITEMS}    </style>\n'
                         for name in LAYOUT_TEXTS)
        text = sub1(r"(\n</resources>)", "\n\n    <!-- ELORAFOX: Material's text styles in Poppins -->\n    "
                    + '<style name="EloraText" />\n' + styles.rstrip("\n") + r"\1", text, "end of styles")
    for theme in ("NormalThemeBase", "PrivateThemeBase"):
        head = rf'(<style name="{theme}" parent="[^"]+">\n)'
        if not re.search(head + r' +<item name="android:fontFamily">', text):
            text = sub1(head, r"\1"
                        '        <item name="android:fontFamily">@font/elora_poppins</item>\n'
                        '        <item name="fontFamily">@font/elora_poppins</item>\n', text, theme)
    return text


def nimbus(text):
    """Offer the pure black theme in release builds too."""
    return sub1(r"(\n  oled-theme:\n(?:    .*\n)*?        default: )(?:false|true)\n", r"\1true\n", text, "oled-theme default")


def fonts(base):
    font_dir = base / "res/font"
    font_dir.mkdir(parents=True, exist_ok=True)
    family = ['<?xml version="1.0" encoding="utf-8"?>',
              '<font-family xmlns:android="http://schemas.android.com/apk/res/android">']
    for name, (_, weight) in FONT_WEIGHTS.items():
        shutil.copyfile(HERE / f"fonts/elora_poppins_{name}.ttf", font_dir / f"elora_poppins_{name}.ttf")
        family.append(f'    <font android:font="@font/elora_poppins_{name}" android:fontStyle="normal" '
                      f'android:fontWeight="{weight}" />')
    family.append("</font-family>\n")
    (font_dir / "elora_poppins.xml").write_text("\n".join(family), encoding="utf-8")
    shutil.copyfile(HERE / "EloraTypography.kt",
                    base / "java/mozilla/components/compose/base/theme/EloraTypography.kt")
    print("Added Poppins")


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    android = Path(sys.argv[1])
    base = android / "android-components/components/compose/base/src/main"
    theme = base / "java/mozilla/components/compose/base/theme"
    res = android / "fenix/app/src/main/res"
    edit(theme / "AcornColors.kt", acorn_colors)
    edit(theme / "AcornTypography.kt", typography)
    edit(theme / "AcornTheme.kt", acorn_theme)
    edit(theme / "AcornGradientScheme.kt", gradients)
    edit(theme / "AcornCorners.kt", corners)
    edit(res / "values/colors.xml", xml_colors(night=False))
    edit(res / "values-night/colors.xml", xml_colors(night=True))
    edit(res / "values/styles.xml", xml_styles)
    for layout in sorted(res.glob("layout*/*.xml")):
        if MATERIAL_TEXT in layout.read_text(encoding="utf-8"):
            edit(layout, xml_layout)
    edit(android / "fenix/app/nimbus.fml.yaml", nimbus)
    fonts(base)
    shutil.copy(HERE / "EloraCustomAccent.kt", theme)
    shutil.copy(HERE / "EloraProgressBar.kt", base / "java/mozilla/components/compose/base/progressbar")
    accents.write(theme, res, LIGHT, DARK, OLED, GRADIENT.values())


if __name__ == "__main__":
    main()
