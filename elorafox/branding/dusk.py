"""ELORAFOX: draws the homepage background, a mountain lake at dusk (original art, made only by this script).

Usage: python3 dusk.py <res folder>
Writes elora_dusk (sharp) and elora_dusk_blurred (tiny, for frosted panels) as webp, for the light and the dark
theme, upright and sideways. Needs numpy, scipy and Pillow.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter, gaussian_filter1d

THEMES = {
    "light": dict(
        sky=[(0, "#8f8fc6"), (.16, "#a9a0cf"), (.30, "#cdb0cf"), (.41, "#ecc3c0"), (.50, "#fbd3b4")],
        glow="#ffe3bd",
        hills=["#c3a5c6", "#9d8cb9", "#7a74a6", "#5f5f92"],
        mist="#e9c6cc",
        lake=("#cdb3cd", "#5b5c92"),
        trees="#34345f",
        reflection=.55,
    ),
    "dark": dict(
        sky=[(0, "#14142e"), (.16, "#262451"), (.30, "#453a70"), (.41, "#75548a"), (.50, "#b07a8c")],
        glow="#dba088",
        hills=["#5d4a78", "#433a68", "#2d2a52", "#1f1f41"],
        mist="#6d5580",
        lake=("#58476f", "#0f1027"),
        trees="#0b0c1f",
        reflection=.5,
    ),
}


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (1, 3, 5)], float)


def ridge(rng, width, roughness, octaves):
    x = np.linspace(0, 1, width)
    line = np.zeros(width)
    for octave in range(octaves):
        points = 3 * 2 ** octave + 1
        line += np.interp(x, np.linspace(0, 1, points), rng.uniform(-1, 1, points)) * roughness ** octave
    return gaussian_filter1d(line / np.abs(line).max(), width / 500)


def pine(draw, rng, x, base, height):
    draw.rectangle([x - height * .012, base - height * .3, x + height * .012, base + 4], fill=255)
    layers = int(16 + height / 30)
    for i in range(layers):
        t = i / layers
        y = base - height * (1 - t * .9)
        reach = height * (.015 + .19 * t ** .85)
        for side in (-1, 1):
            length = reach * rng.uniform(.65, 1.1)
            draw.polygon(
                [(x, y - height * .05), (x + side * length, y + height * rng.uniform(.03, .055)), (x, y + height * .03)],
                fill=255,
            )


def draw_scene(theme, width, height, seed=11):
    rng = np.random.default_rng(seed)
    size = min(width, height)
    is_wide = width > height
    ys = np.linspace(0, 1, height)[:, None]
    stops = theme["sky"]
    image = np.stack(
        [np.interp(ys[:, 0], [s[0] for s in stops], [rgb(s[1])[c] for s in stops]) for c in range(3)], -1
    )[:, None, :].repeat(width, 1)

    def blend(color, alpha):
        nonlocal image
        alpha = np.clip(alpha, 0, 1)[..., None]
        image = image * (1 - alpha) + rgb(color) * alpha if isinstance(color, str) else image * (1 - alpha) + color * alpha

    yy, xx = np.mgrid[0:height, 0:width]
    water = int(height * .69)
    horizon = height * .5
    blend(theme["glow"], .75 * np.exp(-(((xx - width * .62) / (width * .5)) ** 2 + ((yy - horizon) / (height * .1)) ** 2)))
    # Thin, wide clouds
    clouds = gaussian_filter(rng.normal(size=(height, width)), (height * .006, width * .16))
    clouds = clouds / clouds.std()
    blend(theme["glow"], .13 * np.clip(clouds, 0, 2) * np.exp(-((yy / height - .36) / .13) ** 2))

    # Hills, far to near: higher at the sides, open in the middle
    valley = np.linspace(-1, 1, width)
    shapes = [(.515, .022, .02, .5), (.55, .03, .045, .52), (.60, .032, .06, .55), (.655, .022, .05, .6)]
    for i, (top, bumps, sides, rough) in enumerate(shapes):
        lean = (.1, -.2, .22, -.12)[i]
        line = height * (top - bumps * ridge(rng, width, rough, 8) - sides * np.abs(valley - lean) ** 1.6)
        mask = np.clip(yy - line[None, :], 0, 1)
        blend(theme["hills"][i], mask)
        # Mist gathers at the foot of each hill
        depth = (yy - line[None, :]) / (height * .09)
        blend(theme["mist"], mask * np.clip(depth, 0, 1) ** 1.5 * (.6 - .1 * i))
    blend(theme["mist"], .5 * np.exp(-((yy - water) / (height * .012)) ** 2))

    # The lake mirrors what is above it, stretched, soft and rippled
    rows = np.arange(height - water)
    source = np.clip(water - (rows * .95).astype(int) - 1, 0, height - 1)
    mirror = gaussian_filter(image[source], (height * .004, size * .02, 0))
    tint_top, tint_bottom = (rgb(c) for c in theme["lake"])
    depth = (rows / len(rows))[:, None, None]
    tint = tint_top * (1 - depth) + tint_bottom * depth
    share = theme["reflection"] * (1 - .55 * depth)
    ripples = gaussian_filter(rng.normal(size=(len(rows), width)), (1.6, size * .05))
    ripples = (ripples / ripples.std())[..., None] * (2 + 5 * depth)
    image[water:] = mirror * share + tint * (1 - share) + ripples
    shine = np.exp(-(((xx - width * .62) / (width * .2)) ** 2 + ((yy - water) / (height * .1)) ** 2)) * (yy >= water)
    blend(theme["glow"], .45 * shine)

    # Pines on two shores, drawn at twice the size for clean edges
    def shore(points, trees, color, strength, fade):
        mask = Image.new("L", (width * 2, height * 2))
        draw = ImageDraw.Draw(mask)
        draw.polygon([(x * width * 2, y * height * 2) for x, y in points], fill=255)
        for x, y, tall in trees:
            pine(draw, rng, x * width * 2, y * height * 2, tall * size * 2)
        alpha = np.asarray(mask.resize((width, height), Image.LANCZOS), float) / 255
        blend(color, alpha * strength)
        # A soft reflection below the shore
        edge = int(fade * height)
        reflected = np.zeros_like(alpha)
        count = min(height - edge, edge)
        reflected[edge:edge + count] = alpha[edge - count:edge][::-1]
        reflected = gaussian_filter(reflected, (height * .004, size * .006))
        blend(color, reflected * .42 * np.clip(1 - (yy - edge) / (height * .16), 0, 1) * (alpha < .5))

    far = "#%02x%02x%02x" % tuple(int(v) for v in (rgb(theme["trees"]) * .55 + rgb(theme["hills"][2]) * .45))
    start = .72 if is_wide else .64
    xs = np.linspace(start, 1.02, 34 if is_wide else 22)
    shore(
        [(start - .1, .692), (start + .06, .684), (1, .672), (1, .700), (start, .696)],
        [(x, .690 - .016 * (x - start), (.035 + .075 * (x - start) / .36) * rng.uniform(.7, 1.15)) for x in xs],
        far, 1, .698,
    )
    if is_wide:
        near = [(-.01, .80, .40), (.03, .80, .52), (.07, .80, .44), (.105, .80, .56), (.15, .80, .36), (.19, .80, .40),
                (.225, .80, .24), (.26, .80, .28), (.295, .80, .15), (.33, .80, .11)]
        land = [(0, .765), (.14, .775), (.28, .788), (.42, .806), (.28, .815), (0, .83)]
        edge = .815
    else:
        near = [(-.02, .795, .36), (.045, .796, .50), (.11, .797, .33), (.165, .798, .44), (.225, .799, .26), (.285, .80, .34),
                (.345, .80, .18), (.40, .802, .24), (.46, .803, .13), (.52, .804, .08)]
        land = [(0, .770), (.25, .782), (.45, .793), (.72, .805), (.45, .811), (0, .82)]
        edge = .812
    shore(land, near, theme["trees"], 1, edge)

    image += rng.normal(scale=1.1, size=(height, width, 1))  # hides color steps in the sky
    return Image.fromarray(np.clip(image, 0, 255).astype("uint8"))


def main(res):
    for name, theme in THEMES.items():
        for wide in (False, True):
            folder = "drawable" + ("-land" if wide else "") + ("-night" if name == "dark" else "") + "-nodpi"
            target = Path(res) / folder
            target.mkdir(parents=True, exist_ok=True)
            image = draw_scene(theme, *((2376, 1080) if wide else (1080, 2376)))
            image.save(target / "elora_dusk.webp", quality=88, method=6)
            small = image.resize((image.width // 12, image.height // 12), Image.LANCZOS)
            pixels = np.asarray(small, float)
            blurred = gaussian_filter(pixels, (6, 6, 0), mode="nearest")
            Image.fromarray(blurred.astype("uint8")).save(target / "elora_dusk_blurred.webp", quality=95, method=6)


if __name__ == "__main__":
    main(sys.argv[1])
