"""Item textures for the Silent Crossroads alloy ingots: each one a fusion of its parent metals.

An alloy ingot is painted whole in the ingot shape (REGIONS). Along the bar, it flows from one parent metal into
the next (the first, main metal takes the most room), with a wavy fused seam between them. Every pixel is shaded
with the parents' own color ramps (alloy_palettes.py, sampled from their item textures), so each part keeps the
hue shifts of the metal it came from: darkest on the outline, darker down the side, a bright ridge along the front
edge of the top face. Each parent's signature shows in its part of the bar: starmetal's stars, enderite's veins, a
crystal's facets, ignitium's glowing rim, and so on. The painting is layer 1 of the item model and covers the
whole ingot; layer 0 is the vanilla iron ingot, tinted, which only shows if a resource pack removes ours.

Run on its own to write the textures:  python3 tools/alloy_art.py
With a path, it also renders a preview sheet:  python3 tools/alloy_art.py preview.png
"""
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from alloy_palettes import PARENTS  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")

# Where the vanilla ingot's parts are, so the details land on the bar: o outline, t top face, s side.
REGIONS = [
    "................",
    "................",
    "..........oo....",
    ".......ooosss...",
    "....ooosttttss..",
    ".ooosttttttttss.",
    "otttttttttttttts",
    "ostttttttttttsso",
    "osstttttttssssso",
    "ossstttsssssssso",
    "ossstssssssssoo.",
    ".osstsssssooo...",
    "..ossssooo......",
    "...oooo.........",
    "................",
    "................",
]


def region(x, y):
    return REGIONS[y][x] if 0 <= x < 16 and 0 <= y < 16 else "."


def hexrgb(h):
    h = h.lstrip("#")[-6:]
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def blend(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


WHITE, NIGHT = (255, 255, 255), (8, 6, 18)
CELLS = [(x, y) for y in range(16) for x in range(16) if region(x, y) != "."]


def column(x):
    return [y for y in range(16) if region(x, y) != "."]


def top(x):
    """The top-face pixels of column x, from the back edge to the front edge."""
    return [y for y in column(x) if region(x, y) == "t"]


def side(x):
    """The side-face pixels of column x, below the top face."""
    t = top(x)
    return [y for y in column(x) if region(x, y) == "s" and (not t or y > t[-1])]


# ---- the parents' ramps ----

def ramp(parent):
    """Six shades, dark to light, spread out enough to shade an ingot even when the metal itself is flat."""
    shades = [hexrgb(c) for c in PARENTS[parent][0]]
    out = [shades[0]]
    for c in shades[1:]:
        prev = out[-1]
        if lum(c) < lum(prev) + 14:                  # too close to the shade below: lift it
            c = blend(c, WHITE, min(0.5, (lum(prev) + 14 - lum(c)) / 255 + 0.06))
        out.append(c)
    if lum(out[0]) > 70:                             # an outline needs to be dark
        out[0] = blend(out[0], NIGHT, 0.55)
    return out


def accent(parent):
    return hexrgb(PARENTS[parent][1])


# ---- where each parent sits on the bar ----

_T = {}


def along(x, y):
    """0 at the bar's left end, 1 at its right end (the bar runs up and to the right)."""
    if not _T:
        raw = {(cx, cy): cx - 0.4 * cy for cx, cy in CELLS}
        lo, hi = min(raw.values()), max(raw.values())
        _T.update({k: (v - lo) / (hi - lo) for k, v in raw.items()})
    return _T[(x, y)]


def weights(alloy, x, y):
    """How much of each parent is at (x, y): one parent inside its part of the bar, two across a fused seam."""
    n = len(alloy.parents)
    widths = [1.35] + [1.0] * (n - 1)
    edges, acc = [], 0.0
    for w in widths[:-1]:
        acc += w
        edges.append(acc / sum(widths))
    seed = sum(map(ord, alloy.id)) % 11
    # a wavy, flame-like seam where the metals run into each other, not a straight cut
    t = along(x, y) + 0.06 * math.sin(y * 1.7 + x * 0.6 + seed) + 0.03 * math.sin(y * 3.1 - x * 0.9 + seed)
    w = [0.0] * n
    i = sum(1 for e in edges if t >= e)
    w[i] = 1.0
    for j, e in enumerate(edges):                     # soften across each seam
        d = (t - e) / 0.11
        if -1 < d < 1:
            k = (d + 1) / 2
            # pixel-art fusion: across the seam each pixel is one metal or the other, interleaved in an ordered
            # pattern (more of the next metal the further along), with a half-blend right at the middle
            bayer = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))[y % 4][x % 4] / 16 + 1 / 32
            w = [0.0] * n
            if abs(k - 0.5) < 0.12:
                w[j], w[j + 1] = 0.5, 0.5
            elif k > bayer:
                w[j + 1] = 1.0
            else:
                w[j] = 1.0
    return w


def shade_index(x, y):
    """Which shade of the ramp a pixel takes, from its place on the ingot (0 darkest .. 5 lightest)."""
    r = region(x, y)
    if r == "o":
        return 0
    if r == "t":
        t = top(x)
        if y == t[-1]:
            return 4.6                                # the front ridge
        return 3.0 if y == t[0] else 3.4
    sd = side(x)
    k = sd.index(y) if y in sd else 0
    return (2.2, 1.5, 1.1, 0.8)[min(k, 3)]


def shade(rmp, i):
    lo = min(int(i), 5)
    hi = min(lo + 1, 5)
    return blend(rmp[lo], rmp[hi], i - lo)


# ---- each parent's signature, drawn inside its part of the bar ----

def own_cells(alloy, k, w_min=0.85):
    return [(x, y) for x, y in CELLS if weights(alloy, x, y)[k] >= w_min]


def feature(o, alloy, k, rng):
    parent = alloy.parents[k]
    kind = PARENTS[parent][2]
    cells = own_cells(alloy, k)
    tops = [c for c in cells if region(*c) == "t"]
    rmp, acc = ramp(parent), accent(parent)
    if not cells or not kind:
        return
    if kind == "stars":                               # a few bright stars on the top face
        for x, y in rng.sample(tops, min(3, len(tops))):
            o[(x, y)] = blend(rmp[5], WHITE, 0.5)
    elif kind == "sparkle":
        if tops:
            x, y = rng.choice(tops)
            o[(x, y)] = blend(acc, WHITE, 0.7)
    elif kind == "veins":                             # a glowing crack running down across the bar
        x = rng.choice(sorted({c[0] for c in tops})) if tops else cells[0][0]
        y = min(column(x))
        while region(x, y) != "." and (x, y) in cells:
            if region(x, y) != "o":
                o[(x, y)] = acc
            y += 1
            x += rng.choice((-1, 0, 0, 1))
            if region(x, y) == ".":
                break
    elif kind == "crystal":                           # a cut facet: a light line with a dark edge under it
        for x, y in tops:
            if (x + y) % 4 == 0:
                o[(x, y)] = blend(acc, WHITE, 0.45)
                if region(x, y + 1) == "t":
                    o[(x, y + 1)] = blend(acc, NIGHT, 0.25)
    elif kind == "glow":                              # the metal's outline glows
        for x, y in cells:
            if region(x, y) == "o":
                o[(x, y)] = blend(acc, rmp[1], 0.5)
    elif kind == "sheen":                             # a diagonal shine across the top face
        for x, y in tops:
            if (x - y) % 7 == 0:
                o[(x, y)] = blend(o[(x, y)], WHITE, 0.45)
    elif kind == "frost":
        for x, y in rng.sample(cells, min(4, len(cells))):
            if region(x, y) != "o":
                o[(x, y)] = blend(acc, WHITE, 0.3)
    elif kind == "spark":                             # a little bolt
        if tops:
            x, y = rng.choice(tops)
            for dx, dy in ((0, 0), (1, -1), (0, 1), (1, 0)):
                if (x + dx, y + dy) in cells and region(x + dx, y + dy) != "o":
                    o[(x + dx, y + dy)] = blend(acc, WHITE, 0.4)
    elif kind == "speckle":                           # grain in the metal
        for x, y in cells:
            if region(x, y) != "o" and rng.random() < 0.18:
                o[(x, y)] = blend(o[(x, y)], rmp[1] if rng.random() < 0.5 else rmp[4], 0.6)
    elif kind == "orb":                               # a matter orb set into the bar
        if tops:
            x, y = tops[len(tops) // 2]
            o[(x, y)] = blend(acc, WHITE, 0.25)
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if (x + dx, y + dy) in cells and region(x + dx, y + dy) == "t":
                    o[(x + dx, y + dy)] = blend(acc, NIGHT, 0.2)


# ---- the ingot ----

def paint(alloy):
    ramps = [ramp(p) for p in alloy.parents]
    o = {}
    for x, y in CELLS:
        w = weights(alloy, x, y)
        mixed = [tuple(round(sum(w[k] * ramps[k][i][c] for k in range(len(w)))) for c in range(3)) for i in range(6)]
        o[(x, y)] = shade(mixed, shade_index(x, y))
    rng = random.Random(alloy.id)
    for k in range(len(alloy.parents)):
        feature(o, alloy, k, rng)
    # the shine: a glint at the right end of the front ridge and one on the left of the top face
    for x in range(15, -1, -1):
        t = top(x)
        if t:
            o[(x, t[-1])] = blend(o[(x, t[-1])], WHITE, 0.6)
            break
    return o


def alloys():
    from alloy_defs import ALLOYS
    return {a.id: a for a in ALLOYS}


def tint(alloy_id):
    """The color layer 0 (the vanilla ingot, only seen if our texture is missing) is tinted: the fused top face."""
    a = alloys()[alloy_id]
    cs = [ramp(p)[3] for p in a.parents]
    return "%02X%02X%02X" % tuple(sum(c[i] for c in cs) // len(cs) for i in range(3))


def overlay(alloy_id):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y), c in paint(alloys()[alloy_id]).items():
        img.putpixel((x, y), tuple(c) + (255,))
    return img


def write_all(ns="silentcrossroads"):
    out = os.path.join(ROOT, f"assets/{ns}/textures/item/alloy")
    os.makedirs(out, exist_ok=True)
    for alloy_id in alloys():
        overlay(alloy_id).save(os.path.join(out, f"{alloy_id}.png"))


def preview(path, ids=None, scale_=10, cols=6):
    """A sheet of the ingots as they look in game, enlarged, on the inventory gray."""
    ids = ids or list(alloys())
    cols = min(cols, len(ids))
    sheet = Image.new("RGBA", (cols * 18 * scale_, ((len(ids) + cols - 1) // cols) * 18 * scale_), (139, 139, 139, 255))
    for n, alloy_id in enumerate(ids):
        sheet.alpha_composite(overlay(alloy_id).resize((16 * scale_, 16 * scale_), Image.NEAREST),
                              ((n % cols) * 18 * scale_ + scale_, (n // cols) * 18 * scale_ + scale_))
    sheet.save(path)


if __name__ == "__main__":
    write_all()
    if len(sys.argv) > 1:
        preview(sys.argv[1])
