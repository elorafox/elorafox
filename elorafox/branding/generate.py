#!/usr/bin/env python3
"""Generate every EloraFox icon and logo from the two fox drawings.

Reads:
  elorafox/branding/icon_fox.svg          the launcher icon's fox, crescent, moon and stars, without the sky
  elorafox/branding/icon_monochrome.txt   its outline for themed icons
  elorafox/branding/about.svg             the picture of the homepage and the About page

Writes:
  elorafox/branding/icon.svg                       the launcher icon with its sky (vector)
  elorafox/fenix-overlay/app/src/release/...       Android launcher icons, wordmarks, banner (and src/main: the pictures in the app)
  patches/gecko-overlay/ironfox/branding/elorafox{,-nightly}/content/...   Gecko icons

Each raster output takes its size from the IronFox file it replaces, so sizes
always match upstream. Needs: inkscape, ImageMagick (with WebP), and the
Poppins font (default: the copy in the sibling ArchiveTune checkout; override
with --font).

Usage:  python3 elorafox/branding/generate.py [--font /path/to/poppins.ttf]
"""
import argparse, colorsys, math, os, re, shutil, subprocess, tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))           # IronFox checkout
IF_REL = os.path.join(ROOT, 'patches/fenix-overlay/app/src/release')
OUT_REL = os.path.join(ROOT, 'elorafox/fenix-overlay/app/src/release')
GECKO = os.path.join(ROOT, 'patches/gecko-overlay/ironfox/branding')
DEFAULT_FONT = os.path.abspath(os.path.join(ROOT, '..', 'ArchiveTune/app/src/main/res/font/poppins.ttf'))

# ---- The drawings are blue. The app shows them in the purple of its theme; EloraFoxColors.kt makes the other colors of that
BLUE_HUE, HUE, STRENGTH = 215, 258, .74
def purple(text):
    def change(match):
        r, g, b = (int(match[1][i:i + 2], 16) / 255 for i in (0, 2, 4))
        h, l, s = colorsys.rgb_to_hls(r, g, b)
        if s < .04:
            return match[0]
        # The differences between the blues stay, a bit smaller
        off = (h * 360 - BLUE_HUE + 180) % 360 - 180
        rgb = colorsys.hls_to_rgb((HUE + off * .6) / 360 % 1, l, s * STRENGTH)
        return '#' + ''.join(f'{round(c * 255):02X}' for c in rgb)
    return re.sub(r'#([0-9a-fA-F]{6})\b', change, text)

# ---- icon_fox.svg (the launcher icon without its sky) and about.svg (homepage and About page)
NAVY = purple('#02154F')          # behind the launcher icon where Android only takes a plain color
SKY = tuple(purple(c) for c in ('#010E3C', '#02185A', '#0B3A86', '#2766C0', '#2A86D8'))          # start, middle, end, lower glow, moon glow
PRIVATE_SKY = ('#050409', '#0B0813', '#1B1430', '#3A2C66', '#4A3A80')          # nearly black
GLOWS = ((108, 100, 58, 3, .6), (73.4, 33.7, 27, 4, .75))              # x, y, radius, color, strength
DENSITIES = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}

def drawing(name):
    return purple(open(os.path.join(HERE, name)).read())
def fox():
    text = drawing('icon_fox.svg')
    return text[text.index('>', text.index('<svg')) + 1:text.rindex('</svg>')]

def icon_svg(size, shape='full', private=False):
    """The launcher icon: 108 units with all of its sky, or what a launcher shows of it."""
    c = PRIVATE_SKY if private else SKY
    glows = ''.join(f'<radialGradient id="glow{n}"><stop offset="0" stop-color="{c[k]}" stop-opacity="{o}"/>'
                    f'<stop offset=".35" stop-color="{c[k]}" stop-opacity="{o / 2:.2f}"/>'
                    f'<stop offset="1" stop-color="{c[k]}" stop-opacity="0"/></radialGradient>'
                    for n, (_, _, _, k, o) in enumerate(GLOWS))
    clip = {'full': '<rect width="108" height="108"/>', 'circle': '<circle cx="54" cy="54" r="36"/>',
            'rounded': '<rect x="18" y="18" width="72" height="72" rx="16"/>'}[shape]
    box = '0 0 108 108' if shape == 'full' else '18 18 72 72'
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="{box}"><defs>'
            f'<linearGradient id="night" x2="1" y2="1"><stop offset="0" stop-color="{c[0]}"/><stop offset=".55" stop-color="{c[1]}"/>'
            f'<stop offset="1" stop-color="{c[2]}"/></linearGradient>{glows}<clipPath id="shape">{clip}</clipPath></defs>'
            '<g clip-path="url(#shape)"><rect width="108" height="108" fill="url(#night)"/>'
            + ''.join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="url(#glow{n})"/>' for n, (x, y, r, _, _) in enumerate(GLOWS))
            + fox() + '</g></svg>')

# ---- The round picture of the homepage
CX, CY, R = 790, 1055, 860          # the circle, in the units of about.svg
def crescent(cx, cy, r, width, start, end, n=80):
    """An arc along the edge, thick in its middle and thin at its ends. Degrees, clockwise from the right."""
    outer, inner = [], []
    for i in range(n + 1):
        t = i / n; a = math.radians(start + (end - start) * t)
        w = width * math.sin(math.pi * t) ** .7
        outer.append((cx + r * math.cos(a), cy + r * math.sin(a)))
        inner.append((cx + (r - w) * math.cos(a), cy + (r - w) * math.sin(a)))
    return 'M' + 'L'.join(f'{x:.1f},{y:.1f}' for x, y in outer + inner[::-1]) + 'Z'
def home_svg():
    """about.svg as a circle: the arc around the fox goes along the edge, and the mountain moves so that it still ends there."""
    t = drawing('about.svg')
    group = '<g transform="translate(-28 -32)">'
    i = t.rindex('</defs>'); a = t.index('<g clip-path="url(#fox)">', i); b = t.index('</g>', a) + 4
    fox, moon = t[a:b], t[b:t.rindex('</g></g>')]
    first = t.index('<g clip-path="url(#tile)">'); start = t.index(group, first)
    sky = t[t.index('>', first) + 1:start].replace('<rect width="1540" height="1814"', f'<rect x="{CX-R}" y="{CY-R}" width="{2*R}" height="{2*R}"')
    p = math.radians
    ox, oy, r = 755 + 28, 785 + 32, 674
    e0, e1 = p(5), p(134.5)
    ring = f'M{ox + r * math.cos(e0):.1f},{oy + r * math.sin(e0):.1f}A{r},{r} 0 1 0 {ox + r * math.cos(e1):.1f},{oy + r * math.sin(e1):.1f}'
    defs = (f'<clipPath id="round"><circle cx="{CX}" cy="{CY}" r="{R}"/></clipPath>'
            '<mask id="noarc" maskUnits="userSpaceOnUse" x="0" y="0" width="1600" height="1900"><rect width="1600" height="1900" fill="#fff"/>'
            f'<path d="{ring}" fill="none" stroke="#000" stroke-width="64"/><path d="M783,143A690,690 0 0 1 1473,900" fill="none" stroke="#000" stroke-width="130"/>'
            '<path d="M900,1255V890H1700V1330H1400L1330,1255Z" transform="translate(28 32)" fill="#000"/><path d="M260,1236L286,1250L287,1284L260,1284Z" transform="translate(28 32)" fill="#000"/></mask>'
            '<clipPath id="ridge"><path d="M900,1240V890H1545V1264L1527,1249L1449,1204L1420,1199L1370,1226L1330,1240Z" transform="translate(28 32)"/></clipPath>')
    arc = f'<path d="{crescent(CX, CY, R - 34, 30, 128, 350)}" fill="#A98BEA"/>'
    head = t[t.index('<defs>'):first]
    inner = t[start + len(group):a].replace('<path d="M880 1240L', '<path transform="translate(96 14)" d="M700 1400L').replace('V1500H880Z', 'V1500H700Z')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{2*R}" height="{2*R}" viewBox="{CX-R} {CY-R} {2*R} {2*R}">'
            + head + f'<defs>{defs}</defs><g clip-path="url(#round)">' + sky + group + moon + '</g>' + arc + group + inner
            + '<path d="M309,1222L298,1244L290,1284L304,1290L330,1240Z" transform="translate(28 32)" fill="#9F85DC"/>'
            + f'<g mask="url(#noarc)">{fox}</g><g transform="translate(96 14)"><g clip-path="url(#ridge)">{fox}</g></g></g></g></svg>')

# ---- Android drawables
XML = '<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by elorafox/branding/generate.py: do not edit by hand -->\n'
def vector(paths):
    return (XML + '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    xmlns:aapt="http://schemas.android.com/aapt"\n'
            '    android:width="108dp"\n    android:height="108dp"\n    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
            + paths + '</vector>\n')
def alpha(color, o):
    return f'#{round(o * 255):02X}{color[1:]}'
def vsky(private=False):
    c = PRIVATE_SKY if private else SKY
    def item(offset, color):
        return f'          <item android:offset="{offset}" android:color="{color}"/>\n'
    def path(d, gradient, items):
        return (f'  <path android:pathData="{d}">\n    <aapt:attr name="android:fillColor">\n        <gradient {gradient}>\n'
                + items + '        </gradient>\n    </aapt:attr>\n  </path>\n')
    p = path('M0,0h108v108h-108z', 'android:type="linear" android:startX="0" android:startY="0" android:endX="108" android:endY="108"',
             item(0, c[0]) + item(.55, c[1]) + item(1, c[2]))
    for x, y, r, k, o in GLOWS:
        p += path(f'M{x - r:g},{y}a{r},{r} 0,1 0,{2 * r} 0a{r},{r} 0,1 0,-{2 * r} 0',
                  f'android:type="radial" android:centerX="{x}" android:centerY="{y}" android:gradientRadius="{r}"',
                  item(0, alpha(c[k], o)) + item(.35, alpha(c[k], o / 2)) + item(1, alpha(c[k], 0)))
    return vector(p)
def vmonochrome():
    # One color, for themed icons: the whole figure, with its light parts stronger. Lines: strength, path
    p = ''
    for line in open(os.path.join(HERE, 'icon_monochrome.txt')).read().splitlines():
        strength, transform, d = line.split('|')
        scale, x, y = transform.split()
        p += (f'  <group android:scaleX="{scale}" android:scaleY="{scale}" android:translateX="{x}" android:translateY="{y}">\n'
              f'    <path android:pathData="{d}" android:fillColor="#FFFFFFFF" android:fillAlpha="{strength}" android:fillType="evenOdd"/>\n  </group>\n')
    return vector(p)
def vstatus():
    # For notifications: Android only keeps the outline, so all in full white and as large as fits
    lines = open(os.path.join(HERE, 'icon_monochrome.txt')).read().splitlines()
    paths = ''.join(f'    <path android:pathData="{lines[i].split("|")[2]}" android:fillColor="#FFFFFFFF" android:fillType="evenOdd"/>\n'
                    for i in (0, 2))  # the figure and the moon; the second line is only its light parts
    return (XML + '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="24dp"\n    android:height="24dp"\n'
            '    android:viewportWidth="24"\n    android:viewportHeight="24">\n'
            '  <group android:scaleX="0.0156" android:scaleY="0.0156" android:translateX="-0.62" android:translateY="-1.59">\n'
            + paths + '  </group>\n</vector>\n')
def adaptive(sky):
    return (XML + '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            f'  <background android:drawable="@drawable/{sky}"/>\n  <foreground android:drawable="@drawable/elora_icon_fox"/>\n'
            '  <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>\n</adaptive-icon>\n')

# ---- Rendering helpers
def run(*a):
    subprocess.run(a, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
def size_of(path):
    return tuple(int(x) for x in subprocess.check_output(['identify', '-format', '%w %h', path]).split())
def render_svg(svg, w, h, out_png, tmp):
    src = os.path.join(tmp, 'in.svg'); open(src, 'w').write(svg)
    run('inkscape', src, '--export-type=png', f'--export-filename={out_png}', f'--export-width={w}', f'--export-height={h}')
def save(png, dest):
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    if dest.endswith('.webp'):
        run('convert', png, '-define', 'webp:lossless=true', dest)
    else:
        shutil.copy(png, dest)
def text_png(text, w, h, color, font, tmp, name):
    out = os.path.join(tmp, name)
    run('convert', '-background', 'none', '-fill', color, '-font', font, '-size', f'{w}x{h}', '-gravity', 'west', f'label:{text}', out)
    return out

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--font', default=DEFAULT_FONT)
    a = ap.parse_args()
    if not os.path.isfile(a.font):
        raise SystemExit(f'Poppins font not found at {a.font}; pass --font')
    for tool in ('inkscape', 'convert', 'identify'):
        if not shutil.which(tool):
            raise SystemExit(f'{tool} is required')
    tmp = tempfile.mkdtemp()
    written = []
    def out(rel, data=None, png=None):
        dest = os.path.join(OUT_REL, rel)
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        if data is not None:
            open(dest, 'w').write(data)
        else:
            save(png, dest)
        written.append(dest)

    # Launcher icon. The fox has too many shapes for a vector drawable, so Android gets it as pictures
    fox_svg = drawing('icon_fox.svg')
    about_svg = drawing('about.svg')
    png = os.path.join(tmp, 'o.png')
    for name, factor in DENSITIES.items():
        render_svg(fox_svg, round(108 * factor), round(108 * factor), png, tmp)
        out(f'res/drawable-{name}/elora_icon_fox.webp', png=png)
    out('res/drawable/elora_icon_sky.xml', vsky())
    out('res/drawable/elora_icon_private_sky.xml', vsky(private=True))
    out('res/drawable/ic_launcher_monochrome.xml', vmonochrome())
    for name in ('ic_status_logo', 'ic_ironfox_status_logo'):  # in place of Firefox's and IronFox's
        out(f'../main/res/drawable/{name}.xml', vstatus())
    for name in ('ic_launcher', 'ic_launcher_round'):
        out(f'res/mipmap-anydpi-v26/{name}.xml', adaptive('elora_icon_sky'))
    for name in ('ic_launcher_private', 'ic_launcher_private_round'):
        out(f'res/mipmap-anydpi-v26/{name}.xml', adaptive('elora_icon_private_sky'))
    for name in ('ic_launcher_foreground', 'ic_launcher_private_foreground', 'animated_splash_screen'):
        out(f'res/drawable/{name}.xml', XML + '<bitmap xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:gravity="fill"\n    android:src="@drawable/elora_icon_fox"/>\n')
    # Inside the app: the round icon in lists and settings, the icon on the welcome page, and the big pictures of the About page and the homepage
    render_svg(icon_svg(288, 'circle'), 288, 288, png, tmp)
    out('../main/res/drawable-nodpi/elora_logo.webp', png=png)
    render_svg(icon_svg(640, 'circle'), 640, 640, png, tmp)          # the setup's pages
    out('../main/res/drawable-nodpi/elora_welcome.webp', png=png)
    render_svg(about_svg, 560, 660, png, tmp)
    out('../main/res/drawable-nodpi/elora_about.webp', png=png)
    render_svg(home_svg(), 720, 720, png, tmp)
    out('../main/res/drawable-nodpi/elora_home.webp', png=png)
    # While the app starts: Android shows a circle of two thirds of this picture's width
    render_svg(icon_svg(536, 'circle'), 536, 536, png, tmp)
    run('convert', png, '-background', 'none', '-gravity', 'center', '-extent', '864x864', png)
    out('../main/res/drawable-nodpi/elora_splash.webp', png=png)
    out('../main/res/drawable/ic_splash_logo.xml', XML + '<bitmap xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:gravity="fill"\n    android:src="@drawable/elora_splash"/>\n')
    open(os.path.join(HERE, 'icon.svg'), 'w').write(icon_svg(1024) + '\n')
    out('res/values/ic_launcher_background.xml', f'<?xml version="1.0" encoding="utf-8"?>\n<resources>\n  <color name="ic_launcher_background">{NAVY}</color>\n</resources>\n')
    out('res/values/ic_launcher_private_background.xml', f'<?xml version="1.0" encoding="utf-8"?>\n<resources>\n  <color name="ic_launcher_private_background">{PRIVATE_SKY[1]}</color>\n</resources>\n')

    # Raster files: one per IronFox file, same size
    for dirpath, _, files in os.walk(IF_REL):
        for f in sorted(files):
            src = os.path.join(dirpath, f)
            rel = os.path.relpath(src, IF_REL)
            if not f.endswith(('.webp', '.png')):
                continue
            w, h = size_of(src)
            png = os.path.join(tmp, 'o.png')
            private = 'private' in f
            if f.startswith('ic_launcher'):
                shape = 'circle' if 'round' in f else 'rounded'
                render_svg(icon_svg(w, shape, private), w, h, png, tmp)
            elif f.startswith('ic_wordmark_logo'):
                render_svg(icon_svg(w, 'circle'), w, h, png, tmp)
            elif f.startswith(('ic_logo_wordmark', 'ic_wordmark_text')):
                png = text_png('EloraFox', w, int(h * 0.8), '#FFFFFF' if private else '#191C22', a.font, tmp, 't.png')
                run('convert', png, '-background', 'none', '-gravity', 'west', '-extent', f'{w}x{h}', png)
            elif f == 'banner.png':
                logo = os.path.join(tmp, 'l.png'); render_svg(icon_svg(int(h * 0.5), 'circle'), int(h * 0.5), int(h * 0.5), logo, tmp)
                txt = text_png('EloraFox', int(w * 0.5), int(h * 0.22), '#F0F3FA', a.font, tmp, 't.png')
                run('convert', '-size', f'{w}x{h}', f'xc:{NAVY}', logo, '-geometry', f'+{int(w*0.11)}+{int(h*0.25)}', '-composite',
                    txt, '-geometry', f'+{int(w*0.11 + h*0.5 + w*0.04)}+{int(h*0.39)}', '-composite', png)
            elif f == 'fenix_search_widget.webp':
                logo = os.path.join(tmp, 'l.png'); render_svg(icon_svg(int(h * 0.62), 'circle'), int(h * 0.62), int(h * 0.62), logo, tmp)
                txt = text_png('Search the web', int(w * 0.55), int(h * 0.34), '#5E6573', a.font, tmp, 't.png')
                run('convert', '-size', f'{w}x{h}', 'xc:none', '-fill', '#FFFFFF', '-draw', f'roundrectangle 0,0 {w-1},{h-1} {h//2},{h//2}',
                    logo, '-geometry', f'+{int(h*0.25)}+{int(h*0.19)}', '-composite', txt, '-geometry', f'+{int(h*1.15)}+{int(h*0.33)}', '-composite', png)
            else:
                print('skipped (no rule):', rel); continue
            out(rel, png=png)

    # Gecko branding (about pages, favicons)
    for chan in ('elorafox', 'elorafox-nightly'):
        content = os.path.join(GECKO, chan, 'content')
        for f in ('icon16.png', 'icon32.png', 'icon64.png', 'about-logo.png', 'about-logo@2x.png', 'about-if.png'):
            dest = os.path.join(content, f)
            w, h = size_of(os.path.join(GECKO, 'ironfox', 'content', f))
            png = os.path.join(tmp, 'g.png')
            if f == 'about-if.png':
                logo = os.path.join(tmp, 'l.png'); render_svg(icon_svg(h, 'circle'), h, h, logo, tmp)
                txt = text_png('EloraFox', w - h - 6, int(h * 0.42), '#191C22', a.font, tmp, 't.png')
                run('convert', '-size', f'{w}x{h}', 'xc:none', logo, '-geometry', '+0+0', '-composite', txt, '-geometry', f'+{h+6}+{int(h*0.29)}', '-composite', png)
            else:
                render_svg(icon_svg(w, 'circle'), w, h, png, tmp)
            save(png, dest); written.append(dest)
        svg_dest = os.path.join(content, 'about-logo.svg')
        open(svg_dest, 'w').write(icon_svg(512, 'circle') + '\n'); written.append(svg_dest)

    shutil.rmtree(tmp)
    print(f'wrote {len(written)} files')

if __name__ == '__main__':
    main()
